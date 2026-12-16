package com.example.game.esmfamil

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.raft.model.ActionId
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * ماشین وضعیت کاملاً خالص و قطعی بازی «اسم فامیل» (Name-Family-City).
 *
 * ضمانت‌ها:
 * - بدون وابستگی به Android، UI، ساعت سیستم یا تصادفی‌ساز غیرقطعی.
 * - انتخاب حرف فارسی هر دور کاملاً قطعی و غیرتکراری از روی [matchSeed] (برگرفته از لاگ تعهدشده Raft).
 * - آستانه استاپ پویا (`min(config.stopThreshold, activePlayers.size)`) جهت جلوگیری از بن‌بست در قطع اتصال.
 * - پنجره مهلت محدود منطقی (`lockFlushGraceMs`) برای ارسال پاسخ بازیکنان غیرمتوقف‌کننده تا گره کرش‌کرده دور را قفل نکند.
 * - اعتبارسنجی صریح و سخت‌گیرانه امتیازها در مجموعه مجاز `{0, 5, 10, 20}` و پشتیبانی از هر دو حالت
 *   `PLAYER_HOST` و `HOSTLESS_READY_LOCK` (تأیید اکثریت قاطع در حالت بدون میزبان).
 */
class EsmFamilStateMachine(
    config: EsmFamilConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray
) : GameSessionStateMachine<EsmFamilMatchState, EsmFamilCommand> {

    private val seedCopy: ByteArray = matchSeed.copyOf()
    private val appliedActionIds = LinkedHashSet<ActionId>()

    override val gameId: String = EsmFamilConstants.GAME_ID

    override var state: EsmFamilMatchState
        private set

    init {
        require(matchSeed.isNotEmpty()) { "matchSeed must not be empty" }
        val participantsMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>()
        val initialCumulative = LinkedHashMap<PlayerId, Int>()
        for (p in initialParticipants.sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))) {
            participantsMap[p.playerId] = p
            initialCumulative[p.playerId] = 0
        }
        state = EsmFamilMatchState(
            config = config,
            phase = EsmFamilRoundPhase.READY_TO_START,
            participants = participantsMap,
            usedLetters = emptyList(),
            currentRound = null,
            completedRounds = emptyList(),
            cumulativeScores = initialCumulative,
            standings = computeCompetitionStandings(initialCumulative),
            terminatedEarly = false
        )
    }

    override val isMatchFinished: Boolean
        get() = state.phase == EsmFamilRoundPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: EsmFamilCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_IGNORED")
        }
        val synced = syncParticipants(state, context.participants)
        val (nextState, outcome) = when (command) {
            is EsmFamilCommand.StartRound -> handleStartRound(synced, command)
            is EsmFamilCommand.PressStop -> handlePressStop(synced, command)
            is EsmFamilCommand.SubmitLockFlushAnswers -> handleSubmitLockFlush(synced, command)
            is EsmFamilCommand.ExpireRoundTimer -> handleExpireRoundTimer(synced, command)
            is EsmFamilCommand.ExpireLockFlushGrace -> handleExpireLockFlushGrace(synced, command)
            is EsmFamilCommand.SetWordScore -> handleSetWordScore(synced, context, command)
            is EsmFamilCommand.ApproveRoundScores -> handleApproveRoundScores(synced, context, command)
            is EsmFamilCommand.AdvanceAfterRoundResults -> handleAdvanceAfterRoundResults(synced, context, command)
        }
        state = nextState
        return outcome
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        if (state.phase == EsmFamilRoundPhase.MATCH_FINISHED) return null
        val synced = syncParticipants(state, context.participants)
        val round = synced.currentRound
        if (round == null) {
            state = synced
            return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED:${playerId.value}=$newStatus")
        }

        val activeIds = synced.activePlayerIds
        val (nextState, summary) = when (synced.phase) {
            EsmFamilRoundPhase.WRITING -> {
                val effectiveThreshold = computeEffectiveStopThreshold(synced.config.stopThreshold, activeIds.size)
                val activeStopVotes = round.stopVotes.filter { it in activeIds }.toSet()
                val updatedRound = round.copy(effectiveStopThreshold = effectiveThreshold)
                if (activeIds.isNotEmpty() && activeStopVotes.size >= effectiveThreshold) {
                    transitionWritingToLockedOrReview(
                        baseState = synced.copy(currentRound = updatedRound),
                        round = updatedRound,
                        lockLogicalMs = updatedRound.lastEventLogicalMs,
                        summaryPrefix = "PARTICIPANT_${newStatus}:${playerId.value}:STOP_THRESHOLD_MET"
                    )
                } else {
                    synced.copy(currentRound = updatedRound) to
                        "PARTICIPANT_${newStatus}:${playerId.value}:THRESHOLD=$effectiveThreshold"
                }
            }
            EsmFamilRoundPhase.LOCKED_COLLECTING -> {
                if (activeIds.all { it in round.flushedPlayers }) {
                    val reviewed = enterReviewAndScoring(synced, round)
                    reviewed to "PARTICIPANT_${newStatus}:${playerId.value}:LOCK_COLLECTION_COMPLETED"
                } else {
                    synced to "PARTICIPANT_${newStatus}:${playerId.value}"
                }
            }
            EsmFamilRoundPhase.REVIEW_AND_SCORING -> {
                if (context.governanceMode == RoomGovernanceMode.HOSTLESS_READY_LOCK && activeIds.isNotEmpty()) {
                    val activeApprovals = round.scoreApprovals.count { it in activeIds }
                    val required = strictMajority(activeIds.size)
                    if (activeApprovals >= required) {
                        val finalized = finalizeRoundScores(synced, round)
                        finalized to "PARTICIPANT_${newStatus}:${playerId.value}:SCORES_AUTO_FINALIZED"
                    } else {
                        synced to "PARTICIPANT_${newStatus}:${playerId.value}"
                    }
                } else {
                    synced to "PARTICIPANT_${newStatus}:${playerId.value}"
                }
            }
            else -> synced to "PARTICIPANT_${newStatus}:${playerId.value}"
        }
        state = nextState
        return GameTransitionOutcome.Applied(summary)
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val synced = syncParticipants(state, context.participants)
        val finalized = synced.copy(
            phase = EsmFamilRoundPhase.MATCH_FINISHED,
            terminatedEarly = true,
            standings = computeCompetitionStandings(synced.cumulativeScores)
        )
        state = finalized
        return GameTransitionOutcome.Applied(
            "MATCH_EARLY_TERMINATED:completedRounds=${finalized.completedRounds.size}"
        )
    }

    private fun handleStartRound(
        current: EsmFamilMatchState,
        cmd: EsmFamilCommand.StartRound
    ): Pair<EsmFamilMatchState, GameTransitionOutcome> {
        if (current.phase != EsmFamilRoundPhase.READY_TO_START) {
            return current to GameTransitionOutcome.Rejected("START_ROUND_ONLY_FROM_READY_TO_START")
        }
        if (cmd.roundIndex != 1) {
            return current to GameTransitionOutcome.Rejected("FIRST_ROUND_INDEX_MUST_BE_1")
        }
        if (current.activePlayerIds.isEmpty()) {
            return current to GameTransitionOutcome.Rejected("NO_ACTIVE_PLAYERS")
        }
        val started = openNewWritingRound(current, roundIndex = 1, nowLogicalMs = cmd.nowLogicalMs)
        return started to GameTransitionOutcome.Applied(
            "ROUND_STARTED:1:letter=${started.currentRound?.letter}"
        )
    }

    private fun handlePressStop(
        current: EsmFamilMatchState,
        cmd: EsmFamilCommand.PressStop
    ): Pair<EsmFamilMatchState, GameTransitionOutcome> {
        if (current.phase != EsmFamilRoundPhase.WRITING) {
            return current to GameTransitionOutcome.Rejected("ROUND_ALREADY_LOCKED")
        }
        val round = current.currentRound
            ?: return current to GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return current to GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (cmd.playerId !in current.activePlayerIds) {
            return current to GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.playerId in round.stopVotes) {
            return current to GameTransitionOutcome.Rejected("DUPLICATE_STOP_VOTE")
        }

        val sanitizedAnswers = sanitizeAnswers(cmd.answersSnapshot, current.config.categories)
        val nextAnswers = LinkedHashMap(round.answersByPlayer)
        nextAnswers[cmd.playerId] = sanitizedAnswers

        val nextStopVotes = round.stopVotes + cmd.playerId
        val nextFlushed = round.flushedPlayers + cmd.playerId
        val activeIds = current.activePlayerIds
        val effectiveThreshold = computeEffectiveStopThreshold(current.config.stopThreshold, activeIds.size)
        val logicalTime = maxOf(round.lastEventLogicalMs, cmd.nowLogicalMs)

        val updatedRound = round.copy(
            lastEventLogicalMs = logicalTime,
            effectiveStopThreshold = effectiveThreshold,
            stopVotes = nextStopVotes,
            flushedPlayers = nextFlushed,
            answersByPlayer = nextAnswers
        )

        val activeStopCount = nextStopVotes.count { it in activeIds }
        return if (activeStopCount >= effectiveThreshold) {
            val (nextState, summary) = transitionWritingToLockedOrReview(
                baseState = current.copy(currentRound = updatedRound),
                round = updatedRound,
                lockLogicalMs = logicalTime,
                summaryPrefix = "STOP_LOCK_TRIGGERED:${cmd.playerId.value}"
            )
            nextState to GameTransitionOutcome.Applied(summary)
        } else {
            current.copy(currentRound = updatedRound) to GameTransitionOutcome.Applied(
                "STOP_RECORDED:${cmd.playerId.value}($activeStopCount/$effectiveThreshold)"
            )
        }
    }

    private fun handleSubmitLockFlush(
        current: EsmFamilMatchState,
        cmd: EsmFamilCommand.SubmitLockFlushAnswers
    ): Pair<EsmFamilMatchState, GameTransitionOutcome> {
        if (current.phase != EsmFamilRoundPhase.LOCKED_COLLECTING) {
            return current to GameTransitionOutcome.Rejected("ROUND_NOT_ACCEPTING_LOCK_FLUSH")
        }
        val round = current.currentRound
            ?: return current to GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return current to GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (cmd.playerId !in current.activePlayerIds) {
            return current to GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.playerId in round.flushedPlayers) {
            return current to GameTransitionOutcome.Rejected("PLAYER_ALREADY_FLUSHED")
        }

        val sanitizedAnswers = sanitizeAnswers(cmd.answersSnapshot, current.config.categories)
        val nextAnswers = LinkedHashMap(round.answersByPlayer)
        nextAnswers[cmd.playerId] = sanitizedAnswers
        val nextFlushed = round.flushedPlayers + cmd.playerId

        val updatedRound = round.copy(
            lastEventLogicalMs = maxOf(round.lastEventLogicalMs, cmd.nowLogicalMs),
            flushedPlayers = nextFlushed,
            answersByPlayer = nextAnswers
        )

        val allActiveFlushed = current.activePlayerIds.all { it in nextFlushed }
        return if (allActiveFlushed) {
            val reviewed = enterReviewAndScoring(current, updatedRound)
            reviewed to GameTransitionOutcome.Applied("LOCK_FLUSH_COMPLETE:${cmd.playerId.value}")
        } else {
            current.copy(currentRound = updatedRound) to GameTransitionOutcome.Applied(
                "LOCK_FLUSH_SUBMITTED:${cmd.playerId.value}"
            )
        }
    }

    private fun handleExpireRoundTimer(
        current: EsmFamilMatchState,
        cmd: EsmFamilCommand.ExpireRoundTimer
    ): Pair<EsmFamilMatchState, GameTransitionOutcome> {
        if (current.phase != EsmFamilRoundPhase.WRITING) {
            return current to GameTransitionOutcome.Rejected("ROUND_NOT_IN_WRITING")
        }
        val round = current.currentRound
            ?: return current to GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return current to GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        val timeLimitMs = current.config.roundTimeLimitMs
            ?: return current to GameTransitionOutcome.Rejected("NO_ROUND_TIME_LIMIT_CONFIGURED")
        val deadline = round.startedAtLogicalMs + timeLimitMs
        if (cmd.nowLogicalMs < deadline) {
            return current to GameTransitionOutcome.Rejected("ROUND_TIMER_NOT_YET_EXPIRED")
        }

        val (nextState, summary) = transitionWritingToLockedOrReview(
            baseState = current,
            round = round.copy(lastEventLogicalMs = maxOf(round.lastEventLogicalMs, cmd.nowLogicalMs)),
            lockLogicalMs = cmd.nowLogicalMs,
            summaryPrefix = "ROUND_TIMER_EXPIRED:${round.roundIndex}"
        )
        return nextState to GameTransitionOutcome.Applied(summary)
    }

    private fun handleExpireLockFlushGrace(
        current: EsmFamilMatchState,
        cmd: EsmFamilCommand.ExpireLockFlushGrace
    ): Pair<EsmFamilMatchState, GameTransitionOutcome> {
        if (current.phase != EsmFamilRoundPhase.LOCKED_COLLECTING) {
            return current to GameTransitionOutcome.Rejected("ROUND_NOT_IN_LOCKED_COLLECTING")
        }
        val round = current.currentRound
            ?: return current to GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return current to GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        val deadline = round.lockFlushDeadlineLogicalMs
            ?: return current to GameTransitionOutcome.Rejected("MISSING_LOCK_FLUSH_DEADLINE")
        if (cmd.nowLogicalMs < deadline) {
            return current to GameTransitionOutcome.Rejected("LOCK_FLUSH_GRACE_NOT_YET_EXPIRED")
        }

        val reviewed = enterReviewAndScoring(
            current,
            round.copy(lastEventLogicalMs = maxOf(round.lastEventLogicalMs, cmd.nowLogicalMs))
        )
        return reviewed to GameTransitionOutcome.Applied("LOCK_FLUSH_GRACE_EXPIRED:${round.roundIndex}")
    }

    private fun handleSetWordScore(
        current: EsmFamilMatchState,
        context: GameSessionContext,
        cmd: EsmFamilCommand.SetWordScore
    ): Pair<EsmFamilMatchState, GameTransitionOutcome> {
        if (current.phase != EsmFamilRoundPhase.REVIEW_AND_SCORING) {
            return current to GameTransitionOutcome.Rejected("SCORING_ONLY_IN_REVIEW_PHASE")
        }
        val round = current.currentRound
            ?: return current to GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return current to GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (cmd.score !in EsmFamilConstants.ALLOWED_SCORES) {
            return current to GameTransitionOutcome.Rejected("INVALID_SCORE_VALUE:${cmd.score}")
        }
        if (cmd.actorPlayerId !in current.activePlayerIds) {
            return current to GameTransitionOutcome.Rejected("ACTOR_NOT_ACTIVE")
        }
        if (context.governanceMode == RoomGovernanceMode.PLAYER_HOST &&
            context.humanHostPlayerId != cmd.actorPlayerId
        ) {
            return current to GameTransitionOutcome.Rejected("ONLY_HUMAN_HOST_CAN_EDIT_SCORES")
        }
        if (cmd.targetPlayerId !in current.participants) {
            return current to GameTransitionOutcome.Rejected("UNKNOWN_TARGET_PLAYER")
        }
        if (cmd.category !in current.config.categories) {
            return current to GameTransitionOutcome.Rejected("UNKNOWN_CATEGORY")
        }

        val nextAssigned = LinkedHashMap<PlayerId, Map<String, Int>>(round.assignedScores.size)
        for ((pid, catMap) in round.assignedScores) {
            if (pid == cmd.targetPlayerId) {
                val updatedMap = LinkedHashMap(catMap)
                updatedMap[cmd.category] = cmd.score
                nextAssigned[pid] = updatedMap
            } else {
                nextAssigned[pid] = catMap
            }
        }
        if (cmd.targetPlayerId !in nextAssigned) {
            val baseMap = LinkedHashMap<String, Int>()
            for (cat in current.config.categories) {
                baseMap[cat] = if (cat == cmd.category) cmd.score else EsmFamilConstants.SCORE_INVALID
            }
            nextAssigned[cmd.targetPlayerId] = baseMap
        }

        // در حالت بدون میزبان، هر تغییر امتیاز اجماع قبلی را بازنشانی می‌کند تا هیچ بازیکنی بدون تأیید جمعی امتیاز را دستکاری نکند
        val nextApprovals = when (context.governanceMode) {
            RoomGovernanceMode.PLAYER_HOST -> round.scoreApprovals
            RoomGovernanceMode.HOSTLESS_READY_LOCK -> setOf(cmd.actorPlayerId)
        }

        val updatedRound = round.copy(
            assignedScores = nextAssigned,
            scoreApprovals = nextApprovals
        )
        return current.copy(currentRound = updatedRound) to GameTransitionOutcome.Applied(
            "WORD_SCORE_SET:${cmd.targetPlayerId.value}:${cmd.category}=${cmd.score}"
        )
    }

    private fun handleApproveRoundScores(
        current: EsmFamilMatchState,
        context: GameSessionContext,
        cmd: EsmFamilCommand.ApproveRoundScores
    ): Pair<EsmFamilMatchState, GameTransitionOutcome> {
        if (current.phase != EsmFamilRoundPhase.REVIEW_AND_SCORING) {
            return current to GameTransitionOutcome.Rejected("APPROVAL_ONLY_IN_REVIEW_PHASE")
        }
        val round = current.currentRound
            ?: return current to GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return current to GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (cmd.playerId !in current.activePlayerIds) {
            return current to GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }

        return when (context.governanceMode) {
            RoomGovernanceMode.PLAYER_HOST -> {
                if (context.humanHostPlayerId != cmd.playerId) {
                    current to GameTransitionOutcome.Rejected("ONLY_HUMAN_HOST_CAN_FINALIZE_SCORES")
                } else {
                    val finalized = finalizeRoundScores(
                        current,
                        round.copy(scoreApprovals = round.scoreApprovals + cmd.playerId)
                    )
                    finalized to GameTransitionOutcome.Applied("ROUND_SCORES_FINALIZED_BY_HOST:${round.roundIndex}")
                }
            }
            RoomGovernanceMode.HOSTLESS_READY_LOCK -> {
                val nextApprovals = round.scoreApprovals + cmd.playerId
                val activeIds = current.activePlayerIds
                val activeApprovalCount = nextApprovals.count { it in activeIds }
                val required = strictMajority(activeIds.size)
                if (activeApprovalCount >= required) {
                    val finalized = finalizeRoundScores(current, round.copy(scoreApprovals = nextApprovals))
                    finalized to GameTransitionOutcome.Applied(
                        "ROUND_SCORES_FINALIZED_CONSENSUS:${round.roundIndex}($activeApprovalCount/$required)"
                    )
                } else {
                    current.copy(currentRound = round.copy(scoreApprovals = nextApprovals)) to
                        GameTransitionOutcome.Applied(
                            "SCORE_APPROVAL_RECORDED:${cmd.playerId.value}($activeApprovalCount/$required)"
                        )
                }
            }
        }
    }

    private fun handleAdvanceAfterRoundResults(
        current: EsmFamilMatchState,
        context: GameSessionContext,
        cmd: EsmFamilCommand.AdvanceAfterRoundResults
    ): Pair<EsmFamilMatchState, GameTransitionOutcome> {
        if (current.phase != EsmFamilRoundPhase.ROUND_RESULTS) {
            return current to GameTransitionOutcome.Rejected("ADVANCE_ONLY_FROM_ROUND_RESULTS")
        }
        val round = current.currentRound
            ?: return current to GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return current to GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (cmd.actorPlayerId !in current.activePlayerIds) {
            return current to GameTransitionOutcome.Rejected("ACTOR_NOT_ACTIVE")
        }
        if (context.governanceMode == RoomGovernanceMode.PLAYER_HOST &&
            context.humanHostPlayerId != cmd.actorPlayerId
        ) {
            return current to GameTransitionOutcome.Rejected("ONLY_HUMAN_HOST_CAN_ADVANCE")
        }

        return if (round.roundIndex >= current.config.totalRounds) {
            val finished = current.copy(
                phase = EsmFamilRoundPhase.MATCH_FINISHED,
                currentRound = null,
                standings = computeCompetitionStandings(current.cumulativeScores)
            )
            finished to GameTransitionOutcome.Applied("MATCH_FINISHED:rounds=${current.config.totalRounds}")
        } else {
            val nextRoundIndex = round.roundIndex + 1
            val started = openNewWritingRound(current, nextRoundIndex, cmd.nowLogicalMs)
            started to GameTransitionOutcome.Applied(
                "ROUND_STARTED:$nextRoundIndex:letter=${started.currentRound?.letter}"
            )
        }
    }

    private fun openNewWritingRound(
        current: EsmFamilMatchState,
        roundIndex: Int,
        nowLogicalMs: Long
    ): EsmFamilMatchState {
        val letter = selectDeterministicLetter(
            seed = seedCopy,
            roundIndex = roundIndex,
            usedLetters = current.usedLetters,
            nonRepeating = current.config.nonRepeatingLetters
        )
        val effectiveThreshold = computeEffectiveStopThreshold(
            configuredThreshold = current.config.stopThreshold,
            activePlayerCount = current.activePlayerIds.size
        )
        val round = EsmFamilRoundState(
            roundIndex = roundIndex,
            letter = letter,
            startedAtLogicalMs = nowLogicalMs,
            lastEventLogicalMs = nowLogicalMs,
            effectiveStopThreshold = effectiveThreshold
        )
        return current.copy(
            phase = EsmFamilRoundPhase.WRITING,
            usedLetters = current.usedLetters + letter,
            currentRound = round
        )
    }

    private fun transitionWritingToLockedOrReview(
        baseState: EsmFamilMatchState,
        round: EsmFamilRoundState,
        lockLogicalMs: Long,
        summaryPrefix: String
    ): Pair<EsmFamilMatchState, String> {
        val lockedRound = round.copy(
            lockedAtLogicalMs = lockLogicalMs,
            lockFlushDeadlineLogicalMs = lockLogicalMs + baseState.config.lockFlushGraceMs
        )
        val allActiveFlushed = baseState.activePlayerIds.all { it in lockedRound.flushedPlayers }
        return if (allActiveFlushed) {
            enterReviewAndScoring(baseState, lockedRound) to "$summaryPrefix:DIRECT_TO_REVIEW"
        } else {
            baseState.copy(
                phase = EsmFamilRoundPhase.LOCKED_COLLECTING,
                currentRound = lockedRound
            ) to "$summaryPrefix:LOCKED_COLLECTING"
        }
    }

    private fun enterReviewAndScoring(
        current: EsmFamilMatchState,
        round: EsmFamilRoundState
    ): EsmFamilMatchState {
        val completeAnswers = LinkedHashMap<PlayerId, Map<String, String>>(current.participants.size)
        for (pid in current.participants.keys) {
            val existing = round.answersByPlayer[pid]
            completeAnswers[pid] = sanitizeAnswers(existing.orEmpty(), current.config.categories)
        }

        val suggestedByPlayer = LinkedHashMap<PlayerId, LinkedHashMap<String, Int>>(current.participants.size)
        for (pid in current.participants.keys) {
            suggestedByPlayer[pid] = LinkedHashMap(current.config.categories.size)
        }

        for (category in current.config.categories) {
            val answersForCategory = LinkedHashMap<PlayerId, String>(current.participants.size)
            for (pid in current.participants.keys) {
                answersForCategory[pid] = completeAnswers[pid]?.get(category).orEmpty()
            }
            val catScores = PersianWordNormalizer.suggestCategoryScores(round.letter, answersForCategory)
            for ((pid, score) in catScores) {
                suggestedByPlayer[pid]?.put(category, score)
            }
        }

        val immutableSuggested: Map<PlayerId, Map<String, Int>> =
            suggestedByPlayer.mapValues { (_, m) -> m.toMap() }
        val initialAssigned: Map<PlayerId, Map<String, Int>> =
            suggestedByPlayer.mapValues { (_, m) -> m.toMap() }

        val reviewRound = round.copy(
            answersByPlayer = completeAnswers,
            suggestedScores = immutableSuggested,
            assignedScores = initialAssigned,
            scoreApprovals = emptySet()
        )
        return current.copy(
            phase = EsmFamilRoundPhase.REVIEW_AND_SCORING,
            currentRound = reviewRound
        )
    }

    private fun finalizeRoundScores(
        current: EsmFamilMatchState,
        round: EsmFamilRoundState
    ): EsmFamilMatchState {
        val roundTotals = LinkedHashMap<PlayerId, Int>(current.participants.size)
        val nextCumulative = LinkedHashMap<PlayerId, Int>(current.participants.size)

        for (pid in current.participants.keys) {
            val perCat = round.assignedScores[pid].orEmpty()
            val roundSum = current.config.categories.sumOf { cat -> perCat[cat] ?: 0 }
            roundTotals[pid] = roundSum
            nextCumulative[pid] = (current.cumulativeScores[pid] ?: 0) + roundSum
        }

        val completed = EsmFamilCompletedRound(
            roundIndex = round.roundIndex,
            letter = round.letter,
            answersByPlayer = round.answersByPlayer,
            finalScores = round.assignedScores,
            roundTotals = roundTotals
        )
        val updatedRound = round.copy(roundTotals = roundTotals)
        return current.copy(
            phase = EsmFamilRoundPhase.ROUND_RESULTS,
            currentRound = updatedRound,
            completedRounds = current.completedRounds + completed,
            cumulativeScores = nextCumulative,
            standings = computeCompetitionStandings(nextCumulative)
        )
    }

    private fun syncParticipants(
        current: EsmFamilMatchState,
        latestParticipants: Map<PlayerId, GameParticipantSnapshot>
    ): EsmFamilMatchState {
        if (latestParticipants.isEmpty()) return current
        val merged = LinkedHashMap<PlayerId, GameParticipantSnapshot>(current.participants)
        val mergedCumulative = LinkedHashMap(current.cumulativeScores)
        for ((pid, snap) in latestParticipants) {
            merged[pid] = snap
            mergedCumulative.putIfAbsent(pid, 0)
        }
        return current.copy(
            participants = merged,
            cumulativeScores = mergedCumulative
        )
    }

    private fun sanitizeAnswers(
        rawAnswers: Map<String, String>,
        categories: List<String>
    ): Map<String, String> {
        val clean = LinkedHashMap<String, String>(categories.size)
        for (cat in categories) {
            clean[cat] = rawAnswers[cat]?.trim().orEmpty()
        }
        return clean
    }

    companion object {
        private val LETTER_DOMAIN = "JAMBAZI-ESMFAMIL-LETTER-V1".toByteArray(Charsets.UTF_8)

        fun computeEffectiveStopThreshold(configuredThreshold: Int, activePlayerCount: Int): Int {
            if (activePlayerCount <= 1) return 1
            return minOf(configuredThreshold.coerceAtLeast(1), activePlayerCount)
        }

        fun strictMajority(eligibleCount: Int): Int = (eligibleCount / 2) + 1

        /**
         * انتخاب قطعی و یکسان حرف فارسی در تمام گره‌ها بر پایه بذر تعهدشده Raft و شماره دور.
         */
        fun selectDeterministicLetter(
            seed: ByteArray,
            roundIndex: Int,
            usedLetters: List<String>,
            nonRepeating: Boolean
        ): String {
            val fullPool = PersianWordNormalizer.STANDARD_PERSIAN_ALPHABET
            val pool = if (nonRepeating) {
                val remaining = fullPool.filterNot { it in usedLetters }
                remaining.ifEmpty { fullPool }
            } else {
                fullPool
            }

            val baos = ByteArrayOutputStream()
            DataOutputStream(baos).use { out ->
                out.write(LETTER_DOMAIN)
                out.writeInt(seed.size)
                out.write(seed)
                out.writeInt(roundIndex)
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(baos.toByteArray())
            val rawLong = ByteBuffer.wrap(digest, 0, 8).order(ByteOrder.BIG_ENDIAN).long
            val nonNegative = rawLong and Long.MAX_VALUE
            val index = (nonNegative % pool.size.toLong()).toInt()
            return pool[index]
        }
    }
}
