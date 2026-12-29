package com.example.game.yogi

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.MessageDigest

/**
 * ماشین وضعیت ۱۰۰٪ قطعی و خالص Kotlin برای بازی «یوگی» (Yogi).
 *
 * ضمانت‌ها:
 * - ترتیب نوبت و بُر زدن دسته‌کارت کاملاً از `matchSeed` با Fisher-Yates مبتنی بر `SHA-256` مشتق می‌شوند.
 * - گزینه‌های کارت فیزیکی در صورت `includePhysicalCardChallenges = false` به‌صورت کامل از دسته‌کارت فیلتر می‌شوند.
 * - داوری خطا (`VIOLATION_REVIEW`) تایمر منطقی را متوقف می‌کند و تمام محدودیت‌های انباشته‌شده متهم را برای تصمیم جمع نمایش می‌دهد.
 * - هنگام اتمام دسته‌کارت با ۲+ بازمانده، بازی به‌صورت تمیز وارد `SUDDEN_DEATH_HOLD` می‌شود.
 */
class YogiStateMachine(
    config: YogiConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    private val matchSeed: ByteArray
) : GameSessionStateMachine<YogiMatchState, YogiCommand> {

    override val gameId: String = YogiConstants.GAME_ID

    private var _state: YogiMatchState
    private val appliedActionIds = LinkedHashSet<ActionId>()
    private val sharedTieVotes = LinkedHashSet<PlayerId>()
    private var pausedPoseElapsedMs: Long? = null

    init {
        val sortedParticipants = initialParticipants
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        val participantMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>(sortedParticipants.size)
        for (p in sortedParticipants) {
            participantMap[p.playerId] = p
        }

        val matchId = deriveMatchId(matchSeed)
        val turnOrder = deterministicShuffle(
            items = sortedParticipants.map { it.playerId },
            matchSeed = matchSeed,
            domain = "JAMBAZI-YOGI-TURN-V1"
        )
        val resolvedDeck = YogiCardCatalog.resolveDeck(
            includePhysicalCardChallenges = config.includePhysicalCardChallenges,
            customCards = config.sanitizedCustomCards()
        )
        val shuffledDeck = deterministicShuffle(
            items = resolvedDeck,
            matchSeed = matchSeed,
            domain = "JAMBAZI-YOGI-DECK-V1"
        )

        val initialConstraints = LinkedHashMap<PlayerId, List<YogiCard>>(sortedParticipants.size)
        val initialLives = LinkedHashMap<PlayerId, Int>(sortedParticipants.size)
        val initialMaxHeld = LinkedHashMap<PlayerId, Int>(sortedParticipants.size)
        val initialTurnsSurvived = LinkedHashMap<PlayerId, Int>(sortedParticipants.size)
        for (p in sortedParticipants) {
            initialConstraints[p.playerId] = emptyList()
            initialLives[p.playerId] = config.livesPerPlayer
            initialMaxHeld[p.playerId] = 0
            initialTurnsSurvived[p.playerId] = 0
        }

        val activeCount = participantMap.values.count { it.isActive }
        val firstActive = turnOrder.firstOrNull { participantMap[it]?.isActive == true }
        val initialPhase = if (activeCount < YogiConstants.MIN_PLAYERS) {
            YogiPhase.MATCH_FINISHED
        } else {
            YogiPhase.TURN_DRAW
        }
        val initialFinishReason = if (initialPhase == YogiPhase.MATCH_FINISHED) {
            YogiFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
        } else {
            null
        }

        _state = YogiMatchState(
            matchId = matchId,
            config = config,
            phase = initialPhase,
            participants = participantMap,
            turnOrder = turnOrder,
            currentTurnPlayerId = if (initialPhase == YogiPhase.MATCH_FINISHED) null else firstActive,
            deckRemaining = shuffledDeck,
            pendingDrawnCards = emptyList(),
            activeConstraintsByPlayer = initialConstraints,
            livesRemainingByPlayer = initialLives,
            eliminatedOrder = emptyList(),
            maxConstraintsHeldByPlayer = initialMaxHeld,
            turnsSurvivedByPlayer = initialTurnsSurvived,
            pendingViolation = null,
            standings = computeStandings(
                participants = participantMap,
                livesRemainingByPlayer = initialLives,
                eliminatedOrder = emptyList(),
                maxConstraintsHeldByPlayer = initialMaxHeld,
                turnsSurvivedByPlayer = initialTurnsSurvived
            ),
            finishReason = initialFinishReason
        )
    }

    override val state: YogiMatchState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == YogiPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: YogiCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_IGNORED")
        }
        val outcome = when (command) {
            is YogiCommand.DrawConstraintCard -> handleDrawConstraintCard(command)
            is YogiCommand.ConfirmPoseAdopted -> handleConfirmPoseAdopted(command)
            is YogiCommand.ForfeitPose -> handleForfeitPose(command)
            is YogiCommand.ExpirePoseTimer -> handleExpirePoseTimer(command)
            is YogiCommand.ReportViolation -> handleReportViolation(command)
            is YogiCommand.ConfirmViolation -> handleConfirmViolation(command)
            is YogiCommand.DismissViolation -> handleDismissViolation(command)
            is YogiCommand.DeclareSharedTieVictory -> handleDeclareSharedTieVictory(context, command)
        }
        if (outcome is GameTransitionOutcome.Rejected) {
            appliedActionIds.remove(actionId)
        }
        return outcome
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        val current = _state
        val existing = current.participants[playerId] ?: return null
        if (existing.status == newStatus) return null

        val updatedParticipants = LinkedHashMap(current.participants)
        updatedParticipants[playerId] = existing.copy(status = newStatus)

        if (current.phase == YogiPhase.MATCH_FINISHED) {
            _state = current.copy(participants = updatedParticipants)
            return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED_POST_MATCH")
        }

        val updatedLives = LinkedHashMap(current.livesRemainingByPlayer)
        val updatedConstraints = LinkedHashMap(current.activeConstraintsByPlayer)
        val updatedEliminatedOrder = current.eliminatedOrder.toMutableList()
        val isPermanentExit = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED
        if (isPermanentExit && !current.isPlayerEliminated(playerId)) {
            updatedLives[playerId] = 0
            updatedConstraints[playerId] = emptyList()
            if (playerId !in updatedEliminatedOrder) {
                updatedEliminatedOrder += playerId
            }
            sharedTieVotes.remove(playerId)
        }

        val nonDepartedCount = updatedParticipants.values.count {
            it.status != ParticipantStatus.LEFT && it.status != ParticipantStatus.KICKED
        }
        val nonDepartedLiving = current.turnOrder.filter { pid ->
            val status = updatedParticipants[pid]?.status
            status != null &&
                status != ParticipantStatus.LEFT &&
                status != ParticipantStatus.KICKED &&
                (updatedLives[pid] ?: 0) > 0 &&
                pid !in updatedEliminatedOrder
        }
        val activeLiving = current.turnOrder.filter { pid ->
            updatedParticipants[pid]?.isActive == true &&
                (updatedLives[pid] ?: 0) > 0 &&
                pid !in updatedEliminatedOrder
        }

        if (nonDepartedCount < YogiConstants.MIN_PLAYERS || nonDepartedLiving.size <= 1) {
            val finishReason = if (nonDepartedLiving.size == 1 && nonDepartedCount >= YogiConstants.MIN_PLAYERS) {
                YogiFinishReason.LAST_SURVIVOR
            } else {
                YogiFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
            }
            sharedTieVotes.clear()
            pausedPoseElapsedMs = null
            _state = current.copy(
                phase = YogiPhase.MATCH_FINISHED,
                participants = updatedParticipants,
                currentTurnPlayerId = null,
                pendingDrawnCards = emptyList(),
                activeConstraintsByPlayer = updatedConstraints,
                livesRemainingByPlayer = updatedLives,
                eliminatedOrder = updatedEliminatedOrder,
                pendingViolation = null,
                phaseStartedAtLogicalMs = null,
                standings = computeStandings(
                    participants = updatedParticipants,
                    livesRemainingByPlayer = updatedLives,
                    eliminatedOrder = updatedEliminatedOrder,
                    maxConstraintsHeldByPlayer = current.maxConstraintsHeldByPlayer,
                    turnsSurvivedByPlayer = current.turnsSurvivedByPlayer
                ),
                finishReason = finishReason
            )
            return GameTransitionOutcome.Applied("MATCH_FINISHED_ON_PARTICIPANT_LEAVE")
        }

        val shouldHandoff = isPermanentExit || (newStatus != ParticipantStatus.ACTIVE && activeLiving.size >= 2)
        val targetLeftDuringReview = current.phase == YogiPhase.VIOLATION_REVIEW &&
            current.pendingViolation?.targetPlayerId == playerId &&
            shouldHandoff

        if (targetLeftDuringReview) {
            pausedPoseElapsedMs = null
            val nextPlayer = nextLivingActivePlayerAfter(current.turnOrder, updatedParticipants, updatedLives, updatedEliminatedOrder, playerId)
            val resumePhase = if (current.deckRemaining.isEmpty()) YogiPhase.SUDDEN_DEATH_HOLD else YogiPhase.TURN_DRAW
            _state = current.copy(
                phase = resumePhase,
                participants = updatedParticipants,
                currentTurnPlayerId = if (resumePhase == YogiPhase.SUDDEN_DEATH_HOLD) null else nextPlayer,
                pendingDrawnCards = emptyList(),
                activeConstraintsByPlayer = updatedConstraints,
                livesRemainingByPlayer = updatedLives,
                eliminatedOrder = updatedEliminatedOrder,
                pendingViolation = null,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                phaseStartedAtLogicalMs = null
            )
            return GameTransitionOutcome.Applied("VIOLATION_CLEARED_ON_TARGET_LEAVE")
        }

        if (current.currentTurnPlayerId == playerId && shouldHandoff) {
            pausedPoseElapsedMs = null
            val nextPlayer = nextLivingActivePlayerAfter(current.turnOrder, updatedParticipants, updatedLives, updatedEliminatedOrder, playerId)
            val nextPhase = when {
                current.phase == YogiPhase.SUDDEN_DEATH_HOLD -> YogiPhase.SUDDEN_DEATH_HOLD
                current.deckRemaining.isEmpty() -> YogiPhase.SUDDEN_DEATH_HOLD
                else -> YogiPhase.TURN_DRAW
            }
            _state = current.copy(
                phase = nextPhase,
                participants = updatedParticipants,
                currentTurnPlayerId = if (nextPhase == YogiPhase.SUDDEN_DEATH_HOLD) null else nextPlayer,
                pendingDrawnCards = emptyList(),
                activeConstraintsByPlayer = updatedConstraints,
                livesRemainingByPlayer = updatedLives,
                eliminatedOrder = updatedEliminatedOrder,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                phaseStartedAtLogicalMs = null
            )
            return GameTransitionOutcome.Applied("TURN_HANDOFF_ON_PLAYER_LEAVE")
        }

        _state = current.copy(
            participants = updatedParticipants,
            activeConstraintsByPlayer = updatedConstraints,
            livesRemainingByPlayer = updatedLives,
            eliminatedOrder = updatedEliminatedOrder
        )
        return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == YogiPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("ALREADY_FINISHED")
        }
        _state = current.copy(
            phase = YogiPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            pendingDrawnCards = emptyList(),
            pendingViolation = null,
            phaseStartedAtLogicalMs = null,
            standings = computeStandings(
                participants = current.participants,
                livesRemainingByPlayer = current.livesRemainingByPlayer,
                eliminatedOrder = current.eliminatedOrder,
                maxConstraintsHeldByPlayer = current.maxConstraintsHeldByPlayer,
                turnsSurvivedByPlayer = current.turnsSurvivedByPlayer
            ),
            endedEarly = true,
            finishReason = YogiFinishReason.EARLY_TERMINATION
        )
        return GameTransitionOutcome.Applied("MATCH_EARLY_TERMINATED")
    }

    private fun handleDrawConstraintCard(cmd: YogiCommand.DrawConstraintCard): GameTransitionOutcome {
        val current = _state
        if (current.phase != YogiPhase.TURN_DRAW) {
            return GameTransitionOutcome.Rejected("NOT_IN_TURN_DRAW")
        }
        val actor = current.participants[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive || current.isPlayerEliminated(cmd.playerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_LIVING_ACTIVE")
        }
        if (current.currentTurnPlayerId != cmd.playerId) {
            return GameTransitionOutcome.Rejected("NOT_YOUR_TURN")
        }
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_TURN_SEQUENCE")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        if (current.deckRemaining.isEmpty()) {
            _state = current.copy(
                phase = YogiPhase.SUDDEN_DEATH_HOLD,
                currentTurnPlayerId = null,
                pendingDrawnCards = emptyList(),
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                phaseStartedAtLogicalMs = null,
                lastEventLogicalMs = effectiveNow
            )
            return GameTransitionOutcome.Applied("DECK_EMPTY_ENTER_SUDDEN_DEATH")
        }

        val drawCount = minOf(current.config.mode.cardsPerTurn, current.deckRemaining.size)
        val drawn = current.deckRemaining.take(drawCount)
        val remaining = current.deckRemaining.drop(drawCount)

        _state = current.copy(
            phase = YogiPhase.POSE_ADOPT,
            deckRemaining = remaining,
            pendingDrawnCards = drawn,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            phaseStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("DREW_${drawn.size}_YOGI_CARDS")
    }

    private fun handleConfirmPoseAdopted(cmd: YogiCommand.ConfirmPoseAdopted): GameTransitionOutcome {
        val current = _state
        if (current.phase != YogiPhase.POSE_ADOPT) {
            return GameTransitionOutcome.Rejected("NOT_IN_POSE_ADOPT")
        }
        val actor = current.participants[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive || current.isPlayerEliminated(cmd.playerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_LIVING_ACTIVE")
        }
        if (current.currentTurnPlayerId != cmd.playerId) {
            return GameTransitionOutcome.Rejected("NOT_YOUR_TURN")
        }
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_TURN_SEQUENCE")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val updatedConstraints = LinkedHashMap(current.activeConstraintsByPlayer)
        val newPlayerStack = updatedConstraints[cmd.playerId].orEmpty() + current.pendingDrawnCards
        updatedConstraints[cmd.playerId] = newPlayerStack

        val updatedMaxHeld = LinkedHashMap(current.maxConstraintsHeldByPlayer)
        updatedMaxHeld[cmd.playerId] = maxOf(updatedMaxHeld[cmd.playerId] ?: 0, newPlayerStack.size)

        val updatedTurnsSurvived = LinkedHashMap(current.turnsSurvivedByPlayer)
        updatedTurnsSurvived[cmd.playerId] = (updatedTurnsSurvived[cmd.playerId] ?: 0) + 1

        val living = current.livingPlayerIds
        if (current.deckRemaining.isEmpty() && living.size >= 2) {
            _state = current.copy(
                phase = YogiPhase.SUDDEN_DEATH_HOLD,
                currentTurnPlayerId = null,
                pendingDrawnCards = emptyList(),
                activeConstraintsByPlayer = updatedConstraints,
                maxConstraintsHeldByPlayer = updatedMaxHeld,
                turnsSurvivedByPlayer = updatedTurnsSurvived,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                phaseStartedAtLogicalMs = null,
                lastEventLogicalMs = effectiveNow
            )
            return GameTransitionOutcome.Applied("POSE_ADOPTED_ENTER_SUDDEN_DEATH")
        }

        val nextPlayer = nextLivingActivePlayerAfter(
            turnOrder = current.turnOrder,
            participants = current.participants,
            livesRemainingByPlayer = current.livesRemainingByPlayer,
            eliminatedOrder = current.eliminatedOrder,
            currentPlayerId = cmd.playerId
        )

        _state = current.copy(
            phase = YogiPhase.TURN_DRAW,
            currentTurnPlayerId = nextPlayer,
            pendingDrawnCards = emptyList(),
            activeConstraintsByPlayer = updatedConstraints,
            maxConstraintsHeldByPlayer = updatedMaxHeld,
            turnsSurvivedByPlayer = updatedTurnsSurvived,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            phaseStartedAtLogicalMs = null,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("POSE_ADOPTED")
    }

    private fun handleForfeitPose(cmd: YogiCommand.ForfeitPose): GameTransitionOutcome {
        val current = _state
        if (current.phase != YogiPhase.POSE_ADOPT) {
            return GameTransitionOutcome.Rejected("NOT_IN_POSE_ADOPT")
        }
        val actor = current.participants[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive || current.isPlayerEliminated(cmd.playerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_LIVING_ACTIVE")
        }
        if (current.currentTurnPlayerId != cmd.playerId) {
            return GameTransitionOutcome.Rejected("NOT_YOUR_TURN")
        }
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_TURN_SEQUENCE")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        pausedPoseElapsedMs = current.phaseStartedAtLogicalMs?.let { (effectiveNow - it).coerceAtLeast(0L) }
        _state = current.copy(
            phase = YogiPhase.VIOLATION_REVIEW,
            pendingViolation = YogiPendingViolation(
                targetPlayerId = cmd.playerId,
                reporterPlayerId = cmd.playerId,
                reason = YogiViolationReason.SELF_FORFEIT,
                returnPhase = YogiPhase.POSE_ADOPT,
                reportedAtLogicalMs = effectiveNow
            ),
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            phaseStartedAtLogicalMs = null,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("POSE_SELF_FORFEITED")
    }

    private fun handleExpirePoseTimer(cmd: YogiCommand.ExpirePoseTimer): GameTransitionOutcome {
        val current = _state
        if (current.phase != YogiPhase.POSE_ADOPT) {
            return GameTransitionOutcome.Rejected("NOT_IN_POSE_ADOPT")
        }
        val limitMs = current.config.poseAdoptTimerMs
            ?: return GameTransitionOutcome.Rejected("POSE_TIMER_DISABLED")
        val startedAt = current.phaseStartedAtLogicalMs
            ?: return GameTransitionOutcome.Rejected("POSE_CLOCK_NOT_STARTED")
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_POSE_TIMEOUT")
        }
        if (cmd.nowLogicalMs < startedAt + limitMs) {
            return GameTransitionOutcome.Rejected("POSE_TIMER_NOT_EXPIRED")
        }
        val timedOutPlayer = current.currentTurnPlayerId
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_TURN_PLAYER")

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        pausedPoseElapsedMs = null
        _state = current.copy(
            phase = YogiPhase.VIOLATION_REVIEW,
            pendingViolation = YogiPendingViolation(
                targetPlayerId = timedOutPlayer,
                reporterPlayerId = null,
                reason = YogiViolationReason.TIMER_EXPIRED,
                returnPhase = YogiPhase.POSE_ADOPT,
                reportedAtLogicalMs = effectiveNow
            ),
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            phaseStartedAtLogicalMs = null,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("POSE_TIMER_EXPIRED")
    }

    private fun handleReportViolation(cmd: YogiCommand.ReportViolation): GameTransitionOutcome {
        val current = _state
        if (current.phase != YogiPhase.TURN_DRAW &&
            current.phase != YogiPhase.POSE_ADOPT &&
            current.phase != YogiPhase.SUDDEN_DEATH_HOLD
        ) {
            return GameTransitionOutcome.Rejected("CANNOT_REPORT_IN_CURRENT_PHASE")
        }
        val reporter = current.participants[cmd.reporterPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_REPORTER")
        if (!reporter.isActive || current.isPlayerEliminated(cmd.reporterPlayerId)) {
            return GameTransitionOutcome.Rejected("REPORTER_NOT_LIVING_ACTIVE")
        }
        if (cmd.reporterPlayerId == cmd.targetPlayerId) {
            return GameTransitionOutcome.Rejected("CANNOT_SELF_REPORT")
        }
        val target = current.participants[cmd.targetPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_TARGET")
        if (!target.isActive || current.isPlayerEliminated(cmd.targetPlayerId)) {
            return GameTransitionOutcome.Rejected("TARGET_NOT_LIVING_ACTIVE")
        }
        if (!current.hasAnyReportableConstraint(cmd.targetPlayerId)) {
            return GameTransitionOutcome.Rejected("TARGET_HAS_NO_CONSTRAINTS")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        pausedPoseElapsedMs = if (current.phase == YogiPhase.POSE_ADOPT) {
            current.phaseStartedAtLogicalMs?.let { (effectiveNow - it).coerceAtLeast(0L) }
        } else {
            null
        }
        _state = current.copy(
            phase = YogiPhase.VIOLATION_REVIEW,
            pendingViolation = YogiPendingViolation(
                targetPlayerId = cmd.targetPlayerId,
                reporterPlayerId = cmd.reporterPlayerId,
                reason = YogiViolationReason.POSE_BROKEN,
                returnPhase = current.phase,
                reportedAtLogicalMs = effectiveNow
            ),
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            phaseStartedAtLogicalMs = null,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("VIOLATION_REPORTED")
    }

    private fun handleConfirmViolation(cmd: YogiCommand.ConfirmViolation): GameTransitionOutcome {
        val current = _state
        if (current.phase != YogiPhase.VIOLATION_REVIEW) {
            return GameTransitionOutcome.Rejected("NOT_IN_VIOLATION_REVIEW")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive || current.isPlayerEliminated(cmd.actorPlayerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_LIVING_ACTIVE")
        }
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_VIOLATION_DECISION")
        }
        val pending = current.pendingViolation
            ?: return GameTransitionOutcome.Rejected("NO_PENDING_VIOLATION")
        pausedPoseElapsedMs = null

        val target = pending.targetPlayerId
        val updatedLives = LinkedHashMap(current.livesRemainingByPlayer)
        val newLives = ((updatedLives[target] ?: 0) - 1).coerceAtLeast(0)
        updatedLives[target] = newLives

        val updatedConstraints = LinkedHashMap(current.activeConstraintsByPlayer)
        val updatedEliminatedOrder = current.eliminatedOrder.toMutableList()
        var nextPendingDrawn = current.pendingDrawnCards
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)

        val wasTargetCurrentTurn = current.currentTurnPlayerId == target

        if (newLives == 0) {
            updatedConstraints[target] = emptyList()
            if (target !in updatedEliminatedOrder) {
                updatedEliminatedOrder += target
            }
            if (wasTargetCurrentTurn) {
                nextPendingDrawn = emptyList()
            }

            val livingAfter = current.turnOrder.filter { pid ->
                current.participants[pid]?.isActive == true &&
                    (updatedLives[pid] ?: 0) > 0 &&
                    pid !in updatedEliminatedOrder
            }
            if (livingAfter.size <= 1) {
                val standings = computeStandings(
                    participants = current.participants,
                    livesRemainingByPlayer = updatedLives,
                    eliminatedOrder = updatedEliminatedOrder,
                    maxConstraintsHeldByPlayer = current.maxConstraintsHeldByPlayer,
                    turnsSurvivedByPlayer = current.turnsSurvivedByPlayer
                )
                _state = current.copy(
                    phase = YogiPhase.MATCH_FINISHED,
                    currentTurnPlayerId = null,
                    pendingDrawnCards = emptyList(),
                    activeConstraintsByPlayer = updatedConstraints,
                    livesRemainingByPlayer = updatedLives,
                    eliminatedOrder = updatedEliminatedOrder,
                    pendingViolation = null,
                    turnSequenceNumber = current.turnSequenceNumber + 1L,
                    phaseStartedAtLogicalMs = null,
                    lastEventLogicalMs = effectiveNow,
                    standings = standings,
                    finishReason = YogiFinishReason.LAST_SURVIVOR
                )
                return GameTransitionOutcome.Applied("VIOLATION_CONFIRMED_LAST_SURVIVOR")
            }

            val canResumePoseAdopt = pending.returnPhase == YogiPhase.POSE_ADOPT &&
                !wasTargetCurrentTurn &&
                nextPendingDrawn.isNotEmpty() &&
                current.currentTurnPlayerId != null &&
                (updatedLives[current.currentTurnPlayerId] ?: 0) > 0

            val nextPhase = when {
                canResumePoseAdopt -> YogiPhase.POSE_ADOPT
                pending.returnPhase == YogiPhase.SUDDEN_DEATH_HOLD || current.deckRemaining.isEmpty() ->
                    YogiPhase.SUDDEN_DEATH_HOLD
                else -> YogiPhase.TURN_DRAW
            }
            val nextTurnPlayer = when (nextPhase) {
                YogiPhase.POSE_ADOPT -> current.currentTurnPlayerId
                YogiPhase.SUDDEN_DEATH_HOLD -> null
                YogiPhase.TURN_DRAW -> {
                    val existing = current.currentTurnPlayerId
                    if (!wasTargetCurrentTurn && existing != null &&
                        current.participants[existing]?.isActive == true &&
                        (updatedLives[existing] ?: 0) > 0
                    ) {
                        existing
                    } else {
                        nextLivingActivePlayerAfter(
                            turnOrder = current.turnOrder,
                            participants = current.participants,
                            livesRemainingByPlayer = updatedLives,
                            eliminatedOrder = updatedEliminatedOrder,
                            currentPlayerId = target
                        )
                    }
                }
                else -> null
            }

            _state = current.copy(
                phase = nextPhase,
                currentTurnPlayerId = nextTurnPlayer,
                pendingDrawnCards = if (nextPhase == YogiPhase.POSE_ADOPT) nextPendingDrawn else emptyList(),
                activeConstraintsByPlayer = updatedConstraints,
                livesRemainingByPlayer = updatedLives,
                eliminatedOrder = updatedEliminatedOrder,
                pendingViolation = null,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                phaseStartedAtLogicalMs = if (nextPhase == YogiPhase.POSE_ADOPT) effectiveNow else null,
                lastEventLogicalMs = effectiveNow
            )
            return GameTransitionOutcome.Applied("VIOLATION_CONFIRMED_PLAYER_ELIMINATED")
        }

        // بازیکن هنوز جان دارد (PARTY_LIVES): صرفاً جدیدترین کارت (یا کارت در حال اجرا) کنار گذاشته می‌شود
        val failedPendingCards = pending.returnPhase == YogiPhase.POSE_ADOPT &&
            wasTargetCurrentTurn &&
            current.pendingDrawnCards.isNotEmpty()

        if (failedPendingCards) {
            nextPendingDrawn = emptyList()
            val nextPhase = if (current.deckRemaining.isEmpty()) YogiPhase.SUDDEN_DEATH_HOLD else YogiPhase.TURN_DRAW
            val nextTurnPlayer = if (nextPhase == YogiPhase.SUDDEN_DEATH_HOLD) {
                null
            } else {
                nextLivingActivePlayerAfter(
                    turnOrder = current.turnOrder,
                    participants = current.participants,
                    livesRemainingByPlayer = updatedLives,
                    eliminatedOrder = updatedEliminatedOrder,
                    currentPlayerId = target
                )
            }
            _state = current.copy(
                phase = nextPhase,
                currentTurnPlayerId = nextTurnPlayer,
                pendingDrawnCards = emptyList(),
                activeConstraintsByPlayer = updatedConstraints,
                livesRemainingByPlayer = updatedLives,
                pendingViolation = null,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                phaseStartedAtLogicalMs = null,
                lastEventLogicalMs = effectiveNow
            )
            return GameTransitionOutcome.Applied("VIOLATION_CONFIRMED_LIFE_LOST_PENDING_DROPPED")
        }

        val currentStack = updatedConstraints[target].orEmpty()
        if (currentStack.isNotEmpty()) {
            updatedConstraints[target] = currentStack.dropLast(1)
        }

        val canResumePoseAdopt = pending.returnPhase == YogiPhase.POSE_ADOPT &&
            !wasTargetCurrentTurn &&
            nextPendingDrawn.isNotEmpty()
        val nextPhase = when {
            canResumePoseAdopt -> YogiPhase.POSE_ADOPT
            pending.returnPhase == YogiPhase.SUDDEN_DEATH_HOLD || current.deckRemaining.isEmpty() ->
                YogiPhase.SUDDEN_DEATH_HOLD
            else -> YogiPhase.TURN_DRAW
        }
        val nextTurnPlayer = when (nextPhase) {
            YogiPhase.POSE_ADOPT -> current.currentTurnPlayerId
            YogiPhase.SUDDEN_DEATH_HOLD -> null
            else -> current.currentTurnPlayerId ?: nextLivingActivePlayerAfter(
                turnOrder = current.turnOrder,
                participants = current.participants,
                livesRemainingByPlayer = updatedLives,
                eliminatedOrder = updatedEliminatedOrder,
                currentPlayerId = target
            )
        }

        _state = current.copy(
            phase = nextPhase,
            currentTurnPlayerId = nextTurnPlayer,
            pendingDrawnCards = if (nextPhase == YogiPhase.POSE_ADOPT) nextPendingDrawn else emptyList(),
            activeConstraintsByPlayer = updatedConstraints,
            livesRemainingByPlayer = updatedLives,
            pendingViolation = null,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            phaseStartedAtLogicalMs = if (nextPhase == YogiPhase.POSE_ADOPT) effectiveNow else null,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("VIOLATION_CONFIRMED_LIFE_LOST_NEWEST_CARD_REMOVED")
    }

    private fun handleDismissViolation(cmd: YogiCommand.DismissViolation): GameTransitionOutcome {
        val current = _state
        if (current.phase != YogiPhase.VIOLATION_REVIEW) {
            return GameTransitionOutcome.Rejected("NOT_IN_VIOLATION_REVIEW")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive || current.isPlayerEliminated(cmd.actorPlayerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_LIVING_ACTIVE")
        }
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_VIOLATION_DECISION")
        }
        val pending = current.pendingViolation
            ?: return GameTransitionOutcome.Rejected("NO_PENDING_VIOLATION")
        if (pending.targetPlayerId == cmd.actorPlayerId) {
            return GameTransitionOutcome.Rejected("TARGET_CANNOT_DISMISS_SELF")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val resumePhase = pending.returnPhase
        val savedElapsed = pausedPoseElapsedMs
        pausedPoseElapsedMs = null
        val resumedStartMs = when {
            resumePhase != YogiPhase.POSE_ADOPT -> null
            pending.reason == YogiViolationReason.TIMER_EXPIRED -> effectiveNow
            savedElapsed != null -> (effectiveNow - savedElapsed).coerceAtLeast(0L)
            else -> effectiveNow
        }
        _state = current.copy(
            phase = resumePhase,
            pendingViolation = null,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            phaseStartedAtLogicalMs = resumedStartMs,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("VIOLATION_DISMISSED")
    }

    private fun handleDeclareSharedTieVictory(
        context: GameSessionContext,
        cmd: YogiCommand.DeclareSharedTieVictory
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != YogiPhase.SUDDEN_DEATH_HOLD) {
            return GameTransitionOutcome.Rejected("NOT_IN_SUDDEN_DEATH_HOLD")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive || current.isPlayerEliminated(cmd.actorPlayerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_LIVING_ACTIVE")
        }
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_TURN_SEQUENCE")
        }

        val hostId = context.humanHostPlayerId
        if (hostId != null) {
            if (cmd.actorPlayerId != hostId) {
                return GameTransitionOutcome.Rejected("ONLY_HOST_CAN_DECLARE_SHARED_VICTORY")
            }
        } else {
            val livingActive = current.turnOrder.filter { pid ->
                current.participants[pid]?.isActive == true &&
                    (current.livesRemainingByPlayer[pid] ?: 0) > 0 &&
                    pid !in current.eliminatedOrder
            }.toSet()
            sharedTieVotes.add(cmd.actorPlayerId)
            if (!sharedTieVotes.containsAll(livingActive)) {
                return GameTransitionOutcome.Applied("SHARED_VICTORY_VOTE_RECORDED")
            }
        }

        sharedTieVotes.clear()
        pausedPoseElapsedMs = null
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val standings = computeStandings(
            participants = current.participants,
            livesRemainingByPlayer = current.livesRemainingByPlayer,
            eliminatedOrder = current.eliminatedOrder,
            maxConstraintsHeldByPlayer = current.maxConstraintsHeldByPlayer,
            turnsSurvivedByPlayer = current.turnsSurvivedByPlayer
        )
        _state = current.copy(
            phase = YogiPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            pendingDrawnCards = emptyList(),
            pendingViolation = null,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            phaseStartedAtLogicalMs = null,
            lastEventLogicalMs = effectiveNow,
            standings = standings,
            finishReason = YogiFinishReason.SHARED_ENDURANCE_VICTORY
        )
        return GameTransitionOutcome.Applied("SHARED_ENDURANCE_VICTORY_DECLARED")
    }

    companion object {
        fun nextLivingActivePlayerAfter(
            turnOrder: List<PlayerId>,
            participants: Map<PlayerId, GameParticipantSnapshot>,
            livesRemainingByPlayer: Map<PlayerId, Int>,
            eliminatedOrder: List<PlayerId>,
            currentPlayerId: PlayerId
        ): PlayerId? {
            if (turnOrder.isEmpty()) return null
            val currentIdx = turnOrder.indexOf(currentPlayerId)
            val startIdx = if (currentIdx >= 0) currentIdx else 0
            for (offset in 1..turnOrder.size) {
                val candidate = turnOrder[(startIdx + offset) % turnOrder.size]
                if (participants[candidate]?.isActive == true &&
                    (livesRemainingByPlayer[candidate] ?: 0) > 0 &&
                    candidate !in eliminatedOrder
                ) {
                    return candidate
                }
            }
            return null
        }

        private fun deriveMatchId(matchSeed: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(matchSeed)
            val hex = digest.take(6).joinToString("") { b -> "%02x".format(b.toInt() and 0xFF) }
            return "yg-$hex"
        }

        fun <T> deterministicShuffle(
            items: List<T>,
            matchSeed: ByteArray,
            domain: String
        ): List<T> {
            val list = items.toMutableList()
            if (list.size <= 1) return list
            val domainBytes = domain.toByteArray(Charsets.UTF_8)
            for (i in list.size - 1 downTo 1) {
                val j = deterministicIndex(matchSeed, domainBytes, i, i + 1)
                if (i != j) {
                    val tmp = list[i]
                    list[i] = list[j]
                    list[j] = tmp
                }
            }
            return list.toList()
        }

        private fun deterministicIndex(
            seed: ByteArray,
            domainBytes: ByteArray,
            step: Int,
            boundExclusive: Int
        ): Int {
            val baos = ByteArrayOutputStream()
            DataOutputStream(baos).use { out ->
                out.write(domainBytes)
                out.writeInt(seed.size)
                out.write(seed)
                out.writeInt(step)
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(baos.toByteArray())
            val unsigned = ((digest[0].toInt() and 0xFF).toLong() shl 24) or
                ((digest[1].toInt() and 0xFF).toLong() shl 16) or
                ((digest[2].toInt() and 0xFF).toLong() shl 8) or
                (digest[3].toInt() and 0xFF).toLong()
            return (unsigned % boundExclusive.toLong()).toInt()
        }

        fun computeStandings(
            participants: Map<PlayerId, GameParticipantSnapshot>,
            livesRemainingByPlayer: Map<PlayerId, Int>,
            eliminatedOrder: List<PlayerId>,
            maxConstraintsHeldByPlayer: Map<PlayerId, Int>,
            turnsSurvivedByPlayer: Map<PlayerId, Int>
        ): List<PlayerMatchStanding> {
            fun survivalTier(pid: PlayerId): Int {
                val status = participants[pid]?.status
                val isDeparted = status == ParticipantStatus.LEFT || status == ParticipantStatus.KICKED
                val isLiving = status != null && !isDeparted &&
                    (livesRemainingByPlayer[pid] ?: 0) > 0 &&
                    pid !in eliminatedOrder
                if (isLiving) return Int.MAX_VALUE
                val elimIdx = eliminatedOrder.indexOf(pid)
                return if (elimIdx >= 0) elimIdx + 1 else 0
            }

            val sorted = participants.values.sortedWith(
                compareByDescending<GameParticipantSnapshot> { survivalTier(it.playerId) }
                    .thenByDescending { maxConstraintsHeldByPlayer[it.playerId] ?: 0 }
                    .thenByDescending { turnsSurvivedByPlayer[it.playerId] ?: 0 }
                    .thenBy { it.joinOrder }
                    .thenBy { it.playerId.value }
            )

            val standings = ArrayList<PlayerMatchStanding>(sorted.size)
            var currentRank = 1
            var prevTier: Int? = null
            sorted.forEachIndexed { idx, p ->
                val tier = survivalTier(p.playerId)
                // تمام بازماندگان زنده مشترکاً رتبه ۱ دارند؛ حذف‌شده‌ها به‌ترتیب معکوس حذف رتبه‌بندی می‌شوند
                if (prevTier != null && tier < prevTier) {
                    currentRank = idx + 1
                }
                val maxHeld = maxConstraintsHeldByPlayer[p.playerId] ?: 0
                val turns = turnsSurvivedByPlayer[p.playerId] ?: 0
                val livingBonus = if (tier == Int.MAX_VALUE) 100 else tier * 10
                val score = livingBonus + maxHeld * 3 + turns
                standings += PlayerMatchStanding(
                    playerId = p.playerId,
                    totalScore = score,
                    rank = currentRank
                )
                prevTier = tier
            }
            return standings
        }
    }
}
