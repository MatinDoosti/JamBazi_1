package com.example.game.khafashi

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
 * ماشین وضعیت ۱۰۰٪ قطعی و خالص Kotlin برای بازی «خفاشی» (Biss 20).
 *
 * ضمانت‌ها:
 * - تمام قرعه‌کشی‌ها (ترتیب نوبت، چینش تصادفی اعداد ۱ تا ۲۰ و ترتیب مأموریت‌های جنگولک) صرفاً از `matchSeed` با Fisher-Yates مبتنی بر SHA-256 ساخته می‌شوند.
 * - جابه‌جایی اولیه ۲ عدد متمایز مصرف می‌کند و ۱۸ عدد باقی‌مانده دقیقاً با سقف ۱۸ مأموریت حالت «مرد افکن» هم‌خوانی دارد (صفر تداخل).
 * - فقط تازه‌ترین قانون/جنگولک آشکار می‌ماند و قوانین قبلی در طول شمارش برای به چالش کشیدن حافظه بازیکنان مخفی (رو به پایین) می‌شوند.
 * - انقضای تایمر منطقی فقط به اندازه ساعت Raft عمل می‌کند و هرگز به `System.currentTimeMillis()` متکی نیست.
 */
class KhafashiStateMachine(
    config: KhafashiConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    private val matchSeed: ByteArray
) : GameSessionStateMachine<KhafashiMatchState, KhafashiCommand> {

    override val gameId: String = KhafashiConstants.GAME_ID

    private var _state: KhafashiMatchState
    private val appliedActionIds = LinkedHashSet<ActionId>()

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
            domain = "JAMBAZI-KHAFASHI-TURN-V1"
        )
        val shuffledNumbers = deterministicShuffle(
            items = (1..KhafashiConstants.MAX_COUNT_STEP).toList(),
            matchSeed = matchSeed,
            domain = "JAMBAZI-KHAFASHI-NUMS-V1"
        )
        val swapA = shuffledNumbers[0]
        val swapB = shuffledNumbers[1]
        val remainingNumbers = shuffledNumbers.drop(KhafashiConstants.INITIAL_SWAP_PAIR_COUNT)

        val missionPool = KhafashiMissionCatalog.resolvePool(config.customMissions)
        val shuffledMissions = deterministicShuffle(
            items = missionPool,
            matchSeed = matchSeed,
            domain = "JAMBAZI-KHAFASHI-MISSIONS-V1"
        )

        val initialSwapRules = listOf(
            KhafashiActiveRule(
                targetNumber = swapA,
                replacementNumber = swapB,
                mission = null,
                unlockOrder = 0,
                isInitialSwap = true,
                isLatestVisibleRule = true
            ),
            KhafashiActiveRule(
                targetNumber = swapB,
                replacementNumber = swapA,
                mission = null,
                unlockOrder = 0,
                isInitialSwap = true,
                isLatestVisibleRule = true
            )
        )

        val initialMistakes = LinkedHashMap<PlayerId, Int>(sortedParticipants.size)
        for (p in sortedParticipants) {
            initialMistakes[p.playerId] = 0
        }

        val activeCount = participantMap.values.count { it.isActive }
        val firstActive = turnOrder.firstOrNull { participantMap[it]?.isActive == true }
        val initialPhase = if (activeCount < KhafashiConstants.MIN_PLAYERS) {
            KhafashiPhase.MATCH_FINISHED
        } else {
            KhafashiPhase.INITIAL_SWAP_PREVIEW
        }
        val initialFinishReason = if (initialPhase == KhafashiPhase.MATCH_FINISHED) {
            KhafashiFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
        } else {
            null
        }

        _state = KhafashiMatchState(
            matchId = matchId,
            config = config,
            phase = initialPhase,
            participants = participantMap,
            turnOrder = turnOrder,
            currentTurnPlayerId = if (initialPhase == KhafashiPhase.MATCH_FINISHED) null else firstActive,
            currentStep = 1,
            swapNumberA = swapA,
            swapNumberB = swapB,
            activeRules = initialSwapRules,
            remainingNumberPool = remainingNumbers,
            remainingMissionPool = shuffledMissions,
            mistakesByPlayer = initialMistakes,
            standings = computeStandings(
                scoringMode = config.scoringMode,
                mistakesByPlayer = initialMistakes,
                participants = participantMap,
                soleLoserPlayerId = null,
                completedRunsCount = 0,
                mistakeLimit = config.mistakeLimit
            ),
            finishReason = initialFinishReason
        )
    }

    override val state: KhafashiMatchState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == KhafashiPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: KhafashiCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_IGNORED")
        }
        val outcome = when (command) {
            is KhafashiCommand.StartCountingRound -> handleStartCountingRound(context, command)
            is KhafashiCommand.CompleteCountStep -> handleCompleteCountStep(command)
            is KhafashiCommand.ReportMistake -> handleReportMistake(command)
            is KhafashiCommand.ExpireStepTimer -> handleExpireStepTimer(command)
            is KhafashiCommand.ConfirmMistake -> handleConfirmMistake(command)
            is KhafashiCommand.DismissMistake -> handleDismissMistake(command)
            is KhafashiCommand.AcknowledgeNewRule -> handleAcknowledgeNewRule(context, command)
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

        val isPermanentLeave = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED
        val updatedParticipants = LinkedHashMap(current.participants)
        updatedParticipants[playerId] = existing.copy(status = newStatus)
        val departedIds = departedIds(updatedParticipants)

        if (current.phase == KhafashiPhase.MATCH_FINISHED) {
            _state = current.copy(participants = updatedParticipants)
            return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED_POST_MATCH")
        }

        val nonDepartedCount = updatedParticipants.size - departedIds.size
        if (nonDepartedCount < KhafashiConstants.MIN_PLAYERS) {
            _state = current.copy(
                phase = KhafashiPhase.MATCH_FINISHED,
                participants = updatedParticipants,
                currentTurnPlayerId = null,
                pendingMistake = null,
                turnStartedAtLogicalMs = null,
                standings = computeStandings(
                    scoringMode = current.config.scoringMode,
                    mistakesByPlayer = current.mistakesByPlayer,
                    participants = updatedParticipants,
                    soleLoserPlayerId = current.soleLoserPlayerId,
                    completedRunsCount = current.completedRunsCount,
                    mistakeLimit = current.config.mistakeLimit,
                    departedPlayerIds = departedIds
                ),
                finishReason = KhafashiFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
            )
            return GameTransitionOutcome.Applied("MATCH_FINISHED_INSUFFICIENT_PLAYERS")
        }

        val activeCount = updatedParticipants.values.count { it.isActive }
        if (current.currentTurnPlayerId == playerId &&
            (isPermanentLeave || (newStatus != ParticipantStatus.ACTIVE && activeCount >= KhafashiConstants.MIN_PLAYERS))
        ) {
            val nextPlayer = nextActivePlayerAfter(current.turnOrder, updatedParticipants, playerId)
            _state = current.copy(
                participants = updatedParticipants,
                currentTurnPlayerId = nextPlayer,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                turnStartedAtLogicalMs = null
            )
            return GameTransitionOutcome.Applied("TURN_HANDOFF_ON_PLAYER_LEAVE")
        }

        _state = current.copy(participants = updatedParticipants)
        return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == KhafashiPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("ALREADY_FINISHED")
        }
        _state = current.copy(
            phase = KhafashiPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            pendingMistake = null,
            turnStartedAtLogicalMs = null,
            standings = computeStandings(
                scoringMode = current.config.scoringMode,
                mistakesByPlayer = current.mistakesByPlayer,
                participants = current.participants,
                soleLoserPlayerId = current.soleLoserPlayerId,
                completedRunsCount = current.completedRunsCount,
                mistakeLimit = current.config.mistakeLimit,
                departedPlayerIds = departedIds(current.participants)
            ),
            endedEarly = true,
            finishReason = KhafashiFinishReason.EARLY_TERMINATION
        )
        return GameTransitionOutcome.Applied("MATCH_EARLY_TERMINATED")
    }

    private fun handleStartCountingRound(
        context: GameSessionContext,
        cmd: KhafashiCommand.StartCountingRound
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != KhafashiPhase.INITIAL_SWAP_PREVIEW) {
            return GameTransitionOutcome.Rejected("NOT_IN_INITIAL_SWAP_PREVIEW")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        val hostId = context.humanHostPlayerId
        if (hostId != null && cmd.actorPlayerId != hostId && cmd.actorPlayerId != current.currentTurnPlayerId) {
            return GameTransitionOutcome.Rejected("ONLY_HOST_OR_FIRST_PLAYER_CAN_START")
        }
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val activeTurnPlayer = current.currentTurnPlayerId?.takeIf {
            current.participants[it]?.isActive == true
        } ?: nextActivePlayerAfter(current.turnOrder, current.participants, cmd.actorPlayerId)

        _state = current.copy(
            phase = KhafashiPhase.COUNTING,
            currentTurnPlayerId = activeTurnPlayer,
            currentStep = 1,
            roundAttemptSeq = current.roundAttemptSeq + 1,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            turnStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("COUNTING_ROUND_STARTED")
    }

    private fun handleCompleteCountStep(cmd: KhafashiCommand.CompleteCountStep): GameTransitionOutcome {
        val current = _state
        if (current.phase != KhafashiPhase.COUNTING) {
            return GameTransitionOutcome.Rejected("NOT_IN_COUNTING_PHASE")
        }
        val actor = current.participants[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (current.currentTurnPlayerId != cmd.playerId) {
            return GameTransitionOutcome.Rejected("NOT_YOUR_TURN")
        }
        if (cmd.expectedStep != current.currentStep) {
            return GameTransitionOutcome.Rejected("STALE_OR_DUPLICATE_STEP")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val nextPlayer = nextActivePlayerAfter(current.turnOrder, current.participants, cmd.playerId)

        if (current.currentStep < KhafashiConstants.MAX_COUNT_STEP) {
            _state = current.copy(
                currentStep = current.currentStep + 1,
                currentTurnPlayerId = nextPlayer,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                turnStartedAtLogicalMs = effectiveNow,
                lastEventLogicalMs = effectiveNow
            )
            return GameTransitionOutcome.Applied("STEP_${current.currentStep}_COMPLETED")
        }

        // تکمیل بی‌نقص شماره ۲۰!
        val nextCompletedRuns = current.completedRunsCount + 1
        if (current.unlockedMissionsCount >= current.config.difficulty.missionCount ||
            current.remainingNumberPool.isEmpty() ||
            current.remainingMissionPool.isEmpty()
        ) {
            val standings = computeStandings(
                scoringMode = current.config.scoringMode,
                mistakesByPlayer = current.mistakesByPlayer,
                participants = current.participants,
                soleLoserPlayerId = null,
                completedRunsCount = nextCompletedRuns,
                mistakeLimit = current.config.mistakeLimit,
                departedPlayerIds = departedIds(current.participants)
            )
            _state = current.copy(
                phase = KhafashiPhase.MATCH_FINISHED,
                currentTurnPlayerId = null,
                completedRunsCount = nextCompletedRuns,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                turnStartedAtLogicalMs = null,
                lastEventLogicalMs = effectiveNow,
                standings = standings,
                soleLoserPlayerId = null,
                finishReason = KhafashiFinishReason.ALL_MISSIONS_COMPLETED
            )
            return GameTransitionOutcome.Applied("ALL_MISSIONS_COMPLETED")
        }

        // کشیدن شماره بعدی و مأموریت جدید و مخفی کردن قانون قبلی (چالش حافظه)
        val nextNumber = current.remainingNumberPool.first()
        val nextMission = current.remainingMissionPool.first()
        val nextUnlockOrder = current.unlockedMissionsCount + 1
        val flippedRules = current.activeRules.map { it.copy(isLatestVisibleRule = false) } +
            KhafashiActiveRule(
                targetNumber = nextNumber,
                replacementNumber = null,
                mission = nextMission,
                unlockOrder = nextUnlockOrder,
                isInitialSwap = false,
                isLatestVisibleRule = true
            )

        _state = current.copy(
            phase = KhafashiPhase.NEW_RULE_REVEAL,
            currentStep = 1,
            currentTurnPlayerId = nextPlayer,
            activeRules = flippedRules,
            remainingNumberPool = current.remainingNumberPool.drop(1),
            remainingMissionPool = current.remainingMissionPool.drop(1),
            completedRunsCount = nextCompletedRuns,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            turnStartedAtLogicalMs = null,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("NEW_RULE_UNLOCKED_$nextUnlockOrder")
    }

    private fun handleAcknowledgeNewRule(
        context: GameSessionContext,
        cmd: KhafashiCommand.AcknowledgeNewRule
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != KhafashiPhase.NEW_RULE_REVEAL) {
            return GameTransitionOutcome.Rejected("NOT_IN_NEW_RULE_REVEAL")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        val hostId = context.humanHostPlayerId
        if (hostId != null && cmd.actorPlayerId != hostId && cmd.actorPlayerId != current.currentTurnPlayerId) {
            return GameTransitionOutcome.Rejected("ONLY_HOST_OR_ACTIVE_PLAYER_CAN_ACK")
        }
        if (cmd.completedRunIndex != current.completedRunsCount) {
            return GameTransitionOutcome.Rejected("STALE_RUN_ACKNOWLEDGEMENT")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val starter = current.currentTurnPlayerId?.takeIf {
            current.participants[it]?.isActive == true
        } ?: nextActivePlayerAfter(current.turnOrder, current.participants, cmd.actorPlayerId)

        _state = current.copy(
            phase = KhafashiPhase.COUNTING,
            currentStep = 1,
            currentTurnPlayerId = starter,
            roundAttemptSeq = current.roundAttemptSeq + 1,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            turnStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("NEW_RULE_ACKNOWLEDGED")
    }

    private fun handleReportMistake(cmd: KhafashiCommand.ReportMistake): GameTransitionOutcome {
        val current = _state
        if (current.phase != KhafashiPhase.COUNTING) {
            return GameTransitionOutcome.Rejected("NOT_IN_COUNTING_PHASE")
        }
        val reporter = current.participants[cmd.reporterPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_REPORTER")
        if (!reporter.isActive) {
            return GameTransitionOutcome.Rejected("REPORTER_NOT_ACTIVE")
        }
        if (cmd.stepIndex != current.currentStep) {
            return GameTransitionOutcome.Rejected("STALE_STEP_REPORT")
        }
        val targetAccused = cmd.accusedPlayerId ?: current.currentTurnPlayerId
            ?: return GameTransitionOutcome.Rejected("NO_ACCUSED_PLAYER")
        if (targetAccused !in current.participants) {
            return GameTransitionOutcome.Rejected("UNKNOWN_ACCUSED_PLAYER")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        _state = current.copy(
            phase = KhafashiPhase.MISTAKE_REVIEW,
            pendingMistake = KhafashiPendingMistake(
                accusedPlayerId = targetAccused,
                reporterPlayerId = cmd.reporterPlayerId,
                stepAtMistake = current.currentStep,
                reason = cmd.reason,
                reportedAtLogicalMs = effectiveNow
            ),
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            turnStartedAtLogicalMs = null,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("MISTAKE_REPORTED")
    }

    private fun handleExpireStepTimer(cmd: KhafashiCommand.ExpireStepTimer): GameTransitionOutcome {
        val current = _state
        if (current.phase != KhafashiPhase.COUNTING) {
            return GameTransitionOutcome.Rejected("NOT_IN_COUNTING_PHASE")
        }
        val limitMs = current.config.turnTimerMs
            ?: return GameTransitionOutcome.Rejected("STEP_TIMER_DISABLED")
        val startedAt = current.turnStartedAtLogicalMs
            ?: return GameTransitionOutcome.Rejected("STEP_CLOCK_NOT_STARTED")
        if (cmd.expectedStep != current.currentStep || cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_STEP_TIMEOUT")
        }
        if (cmd.nowLogicalMs < startedAt + limitMs) {
            return GameTransitionOutcome.Rejected("STEP_TIMER_NOT_EXPIRED")
        }
        val timedOutPlayer = current.currentTurnPlayerId
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_TURN_PLAYER")

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        _state = current.copy(
            phase = KhafashiPhase.MISTAKE_REVIEW,
            pendingMistake = KhafashiPendingMistake(
                accusedPlayerId = timedOutPlayer,
                reporterPlayerId = null,
                stepAtMistake = current.currentStep,
                reason = KhafashiMistakeReason.TIMEOUT_EXCEEDED,
                reportedAtLogicalMs = effectiveNow
            ),
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            turnStartedAtLogicalMs = null,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("STEP_TIMER_EXPIRED")
    }

    private fun handleConfirmMistake(cmd: KhafashiCommand.ConfirmMistake): GameTransitionOutcome {
        val current = _state
        if (current.phase != KhafashiPhase.MISTAKE_REVIEW) {
            return GameTransitionOutcome.Rejected("NOT_IN_MISTAKE_REVIEW")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_MISTAKE_DECISION")
        }
        val pending = current.pendingMistake
            ?: return GameTransitionOutcome.Rejected("NO_PENDING_MISTAKE")
        if (pending.accusedPlayerId == cmd.actorPlayerId) {
            return GameTransitionOutcome.Rejected("ACCUSED_CANNOT_JUDGE_SELF")
        }

        val accused = pending.accusedPlayerId
        val updatedMistakes = LinkedHashMap(current.mistakesByPlayer)
        val newMistakeCount = (updatedMistakes[accused] ?: 0) + 1
        updatedMistakes[accused] = newMistakeCount

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        if (newMistakeCount >= current.config.mistakeLimit) {
            val soleLoser = if (current.config.scoringMode == KhafashiScoringMode.FRIENDLY) accused else null
            val standings = computeStandings(
                scoringMode = current.config.scoringMode,
                mistakesByPlayer = updatedMistakes,
                participants = current.participants,
                soleLoserPlayerId = soleLoser,
                completedRunsCount = current.completedRunsCount,
                mistakeLimit = current.config.mistakeLimit,
                departedPlayerIds = departedIds(current.participants)
            )
            _state = current.copy(
                phase = KhafashiPhase.MATCH_FINISHED,
                currentTurnPlayerId = null,
                mistakesByPlayer = updatedMistakes,
                pendingMistake = null,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                turnStartedAtLogicalMs = null,
                lastEventLogicalMs = effectiveNow,
                standings = standings,
                soleLoserPlayerId = soleLoser,
                finishReason = KhafashiFinishReason.MISTAKE_LIMIT_REACHED
            )
            return GameTransitionOutcome.Applied("MISTAKE_CONFIRMED_MATCH_FINISHED")
        }

        // شروع مجدد از ۱ توسط بازیکن خطاکار بدون باز کردن مأموریت جدید
        val restartPlayer = if (current.participants[accused]?.isActive == true) {
            accused
        } else {
            nextActivePlayerAfter(current.turnOrder, current.participants, accused)
        }
        _state = current.copy(
            phase = KhafashiPhase.COUNTING,
            currentStep = 1,
            currentTurnPlayerId = restartPlayer,
            mistakesByPlayer = updatedMistakes,
            pendingMistake = null,
            roundAttemptSeq = current.roundAttemptSeq + 1,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            turnStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("MISTAKE_CONFIRMED_RESTART_STEP_1")
    }

    private fun handleDismissMistake(cmd: KhafashiCommand.DismissMistake): GameTransitionOutcome {
        val current = _state
        if (current.phase != KhafashiPhase.MISTAKE_REVIEW) {
            return GameTransitionOutcome.Rejected("NOT_IN_MISTAKE_REVIEW")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_MISTAKE_DECISION")
        }
        val pending = current.pendingMistake
            ?: return GameTransitionOutcome.Rejected("NO_PENDING_MISTAKE")
        if (pending.accusedPlayerId == cmd.actorPlayerId) {
            return GameTransitionOutcome.Rejected("ACCUSED_CANNOT_JUDGE_SELF")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val resumePlayer = current.currentTurnPlayerId?.takeIf {
            current.participants[it]?.isActive == true
        } ?: nextActivePlayerAfter(current.turnOrder, current.participants, cmd.actorPlayerId)

        _state = current.copy(
            phase = KhafashiPhase.COUNTING,
            currentTurnPlayerId = resumePlayer,
            pendingMistake = null,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            turnStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("MISTAKE_DISMISSED_RESUME")
    }

    companion object {
        fun nextActivePlayerAfter(
            turnOrder: List<PlayerId>,
            participants: Map<PlayerId, GameParticipantSnapshot>,
            currentPlayerId: PlayerId
        ): PlayerId? {
            if (turnOrder.isEmpty()) return null
            val currentIdx = turnOrder.indexOf(currentPlayerId)
            val startIdx = if (currentIdx >= 0) currentIdx else 0
            for (offset in 1..turnOrder.size) {
                val candidate = turnOrder[(startIdx + offset) % turnOrder.size]
                if (participants[candidate]?.isActive == true) {
                    return candidate
                }
            }
            return null
        }

        private fun deriveMatchId(matchSeed: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(matchSeed)
            val hex = digest.take(6).joinToString("") { b -> "%02x".format(b.toInt() and 0xFF) }
            return "kh-$hex"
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

        private fun departedIds(participants: Map<PlayerId, GameParticipantSnapshot>): Set<PlayerId> =
            participants.values
                .filter { it.status == ParticipantStatus.LEFT || it.status == ParticipantStatus.KICKED }
                .mapTo(HashSet()) { it.playerId }

        fun computeStandings(
            scoringMode: KhafashiScoringMode,
            mistakesByPlayer: Map<PlayerId, Int>,
            participants: Map<PlayerId, GameParticipantSnapshot>,
            soleLoserPlayerId: PlayerId?,
            completedRunsCount: Int,
            mistakeLimit: Int,
            departedPlayerIds: Set<PlayerId> = emptySet()
        ): List<PlayerMatchStanding> {
            if (scoringMode == KhafashiScoringMode.FRIENDLY) {
                val sorted = participants.values.sortedWith(
                    compareBy<GameParticipantSnapshot> { if (it.playerId == soleLoserPlayerId) 2 else if (it.playerId in departedPlayerIds) 1 else 0 }
                        .thenBy { mistakesByPlayer[it.playerId] ?: 0 }
                        .thenBy { it.joinOrder }
                        .thenBy { it.playerId.value }
                )
                val firstDepartedRank = (sorted.count { it.playerId != soleLoserPlayerId && it.playerId !in departedPlayerIds } + 1)
                    .coerceAtMost(participants.size.coerceAtLeast(1))
                return sorted.map { p ->
                    val mistakes = mistakesByPlayer[p.playerId] ?: 0
                    val isLoser = p.playerId == soleLoserPlayerId
                    val isDeparted = p.playerId in departedPlayerIds
                    val rank = when {
                        isLoser -> participants.size
                        isDeparted -> firstDepartedRank
                        else -> 1
                    }
                    val score = if (isLoser || isDeparted) 0 else (mistakeLimit - mistakes).coerceAtLeast(1) + completedRunsCount
                    PlayerMatchStanding(
                        playerId = p.playerId,
                        totalScore = score,
                        rank = rank
                    )
                }
            }

            // حالت رقابتی: بازیکنان باقی‌مانده بالاتر از خارج‌شده‌ها، کمترین خطا = رتبه بهتر (1, 1, 3)
            val sorted = participants.values.sortedWith(
                compareBy<GameParticipantSnapshot> { it.playerId in departedPlayerIds }
                    .thenBy { mistakesByPlayer[it.playerId] ?: 0 }
                    .thenBy { it.joinOrder }
                    .thenBy { it.playerId.value }
            )
            val standings = ArrayList<PlayerMatchStanding>(sorted.size)
            var currentRank = 1
            var prevKey: Pair<Boolean, Int>? = null
            sorted.forEachIndexed { index, p ->
                val mistakes = mistakesByPlayer[p.playerId] ?: 0
                val isDeparted = p.playerId in departedPlayerIds
                val key = isDeparted to mistakes
                if (prevKey != null && key != prevKey) {
                    currentRank = index + 1
                }
                val score = if (isDeparted) 0 else (mistakeLimit - mistakes).coerceAtLeast(0) * 10 + completedRunsCount
                standings += PlayerMatchStanding(
                    playerId = p.playerId,
                    totalScore = score,
                    rank = currentRank
                )
                prevKey = key
            }
            return standings
        }
    }
}
