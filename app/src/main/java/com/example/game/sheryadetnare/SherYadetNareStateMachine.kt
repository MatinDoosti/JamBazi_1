package com.example.game.sheryadetnare

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * ماشین وضعیت ۱۰۰٪ قطعی و خالص Kotlin برای بازی «شعر یادت نره».
 *
 * ضمانت‌ها:
 * - بدون وابستگی به `System.currentTimeMillis()` — تمام زمان‌بندی‌ها صرفاً با ساعت منطقی ورودی.
 * - پیشروی هوشمند سختی ابیات در طول دورها (دور ۱: ساده، دور ۲: متوسط، دور ۳+: چالشی).
 * - درهم‌سازی قطعی گزینه‌ها و حذف قطعی ۲ گزینه نادرست (۵۰/۵۰) در زمان استفاده از راهنما.
 * - محاسبه دقیق امتیاز، کسر ۳۰٪ برای استفاده از راهنما، پاداش زنجیره (+۵ از ۲ پاسخ درست پیاپی)
 *   و رتبه‌بندی رقابتی با تساوی مشترک (۱، ۱، ۳).
 */
class SherYadetNareStateMachine(
    config: SherYadetNareRulesConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray
) : GameSessionStateMachine<SherYadetNareState, SherYadetNareCommand> {

    override val gameId: String = SherYadetNareConstants.GAME_ID

    private val effectiveSeed: ByteArray = if (matchSeed.isNotEmpty()) {
        matchSeed.copyOf()
    } else {
        ByteArray(32).also { SecureRandom().nextBytes(it) }
    }

    private var _state: SherYadetNareState
    private val appliedActionIds = LinkedHashSet<ActionId>()

    init {
        val sortedParticipants = initialParticipants
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        val participantMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>(sortedParticipants.size)
        for (p in sortedParticipants) {
            participantMap[p.playerId] = p
        }

        val matchId = deriveMatchId(effectiveSeed)
        val rngSeed = deriveLongSeed(effectiveSeed, "JAMBAZI-SHERYADETNARE-RNG-V1")
        val safeConfig = config.copy(
            roundsPerPlayer = config.roundsPerPlayer.coerceIn(
                SherYadetNareConstants.MIN_ROUNDS_PER_PLAYER,
                SherYadetNareConstants.MAX_ROUNDS_PER_PLAYER
            ),
            turnDurationSec = config.turnDurationSec.coerceIn(
                SherYadetNareConstants.MIN_TURN_DURATION_SEC,
                SherYadetNareConstants.MAX_TURN_DURATION_SEC
            ),
            hintsPerPlayer = config.hintsPerPlayer.coerceIn(
                SherYadetNareConstants.MIN_HINTS_PER_PLAYER,
                SherYadetNareConstants.MAX_HINTS_PER_PLAYER
            ),
            enabledCollections = config.enabledCollections.ifEmpty { PoetryCollection.entries.toSet() }
        )

        val activeParticipants = sortedParticipants.filter { it.isActive }
        val playersMap = LinkedHashMap<PlayerId, SherYadetNarePlayerState>(sortedParticipants.size)
        for (p in sortedParticipants) {
            playersMap[p.playerId] = SherYadetNarePlayerState(
                playerId = p.playerId,
                displayName = p.displayName,
                isActive = p.isActive,
                hintsRemaining = safeConfig.hintsPerPlayer
            )
        }

        if (activeParticipants.size < SherYadetNareConstants.MIN_PLAYERS) {
            val base = SherYadetNareState(
                matchId = matchId,
                config = safeConfig,
                phase = SherYadetNarePhase.MATCH_FINISHED,
                participants = participantMap,
                turnOrder = emptyList(),
                players = playersMap,
                rngSeed = rngSeed,
                finishReason = SherYadetNareFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
            )
            _state = finalizeMatch(
                base = base,
                reason = SherYadetNareFinishReason.INSUFFICIENT_ACTIVE_PLAYERS,
                endedEarly = false
            )
        } else {
            val turnOrder = activeParticipants.map { it.playerId }
            val firstPlayer = turnOrder.first()
            val promptAndStep = drawNextPrompt(
                config = safeConfig,
                roundNumber = 1,
                usedCoupletIds = emptySet(),
                rngSeed = rngSeed,
                rngStep = 0
            )
            val startedAt = 0L
            val deadline = startedAt + safeConfig.turnDurationSec * 1_000L

            _state = SherYadetNareState(
                matchId = matchId,
                config = safeConfig,
                phase = SherYadetNarePhase.AWAITING_ANSWER,
                participants = participantMap,
                turnOrder = turnOrder,
                players = playersMap,
                roundNumber = 1,
                turnNumber = 1,
                activeTurnOrderIndex = 0,
                activePlayerId = firstPlayer,
                currentPrompt = promptAndStep.first,
                turnStartedAtLogicalMs = startedAt,
                turnDeadlineLogicalMs = deadline,
                usedCoupletIds = setOf(promptAndStep.first.couplet.id),
                rngSeed = rngSeed,
                rngStep = promptAndStep.second,
                lastEventLogicalMs = startedAt
            )
        }
    }

    override val state: SherYadetNareState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == SherYadetNarePhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: SherYadetNareCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_IGNORED")
        }
        val outcome = when (command) {
            is SherYadetNareCommand.UseHint -> handleUseHint(command)
            is SherYadetNareCommand.SubmitChoice -> handleSubmitChoice(command)
            is SherYadetNareCommand.JudgeReciteOutcome -> handleJudgeReciteOutcome(command)
            is SherYadetNareCommand.ExpireTurnTimer -> handleExpireTurnTimer(command)
            is SherYadetNareCommand.AdvanceNextTurn -> handleAdvanceNextTurn(command)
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

        val isActive = newStatus == ParticipantStatus.ACTIVE
        val isPermanentLeave = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED
        val updatedParticipants = LinkedHashMap(current.participants)
        updatedParticipants[playerId] = existing.copy(status = newStatus)

        val updatedPlayers = LinkedHashMap(current.players)
        updatedPlayers[playerId]?.let { ps ->
            updatedPlayers[playerId] = ps.copy(isActive = isActive)
        }

        if (current.phase == SherYadetNarePhase.MATCH_FINISHED) {
            _state = current.copy(participants = updatedParticipants, players = updatedPlayers)
            return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED_POST_MATCH")
        }

        val nonDepartedCount = updatedParticipants.values.count {
            it.status != ParticipantStatus.LEFT && it.status != ParticipantStatus.KICKED
        }
        if (nonDepartedCount < SherYadetNareConstants.MIN_PLAYERS) {
            _state = finalizeMatch(
                base = current.copy(participants = updatedParticipants, players = updatedPlayers),
                reason = SherYadetNareFinishReason.INSUFFICIENT_ACTIVE_PLAYERS,
                endedEarly = false
            )
            return GameTransitionOutcome.Applied("MATCH_FINISHED_INSUFFICIENT_PLAYERS")
        }

        val activeCount = updatedParticipants.values.count { it.isActive }
        val shouldHandoff = isPermanentLeave || (!isActive && activeCount >= SherYadetNareConstants.MIN_PLAYERS)
        if (shouldHandoff && current.activePlayerId == playerId && current.phase == SherYadetNarePhase.AWAITING_ANSWER) {
            val replacementIndex = nextActiveTurnIndex(
                turnOrder = current.turnOrder,
                participants = updatedParticipants,
                startIndex = (current.activeTurnOrderIndex + 1) % current.turnOrder.size
            ) ?: return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED")
            val replacementPlayer = current.turnOrder[replacementIndex]
            val resetStart = current.lastEventLogicalMs
            _state = current.copy(
                participants = updatedParticipants,
                players = updatedPlayers,
                activeTurnOrderIndex = replacementIndex,
                activePlayerId = replacementPlayer,
                usedHintThisTurn = false,
                eliminatedOptionIndices = emptySet(),
                revealedHintTextFa = null,
                revealedFirstLetterFa = null,
                turnStartedAtLogicalMs = resetStart,
                turnDeadlineLogicalMs = resetStart + current.config.turnDurationSec * 1_000L
            )
            return GameTransitionOutcome.Applied("ACTIVE_PLAYER_HANDOFF_ON_LEAVE")
        }

        _state = current.copy(participants = updatedParticipants, players = updatedPlayers)
        return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == SherYadetNarePhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("ALREADY_FINISHED")
        }
        _state = finalizeMatch(
            base = current,
            reason = SherYadetNareFinishReason.EARLY_TERMINATION,
            endedEarly = true
        )
        return GameTransitionOutcome.Applied("MATCH_EARLY_TERMINATED")
    }

    private fun handleUseHint(cmd: SherYadetNareCommand.UseHint): GameTransitionOutcome {
        val current = _state
        if (current.phase != SherYadetNarePhase.AWAITING_ANSWER) {
            return GameTransitionOutcome.Rejected("NOT_AWAITING_ANSWER")
        }
        if (cmd.actorPlayerId != current.activePlayerId) {
            return GameTransitionOutcome.Rejected("ONLY_ACTIVE_PLAYER_CAN_USE_HINT")
        }
        if (current.usedHintThisTurn) {
            return GameTransitionOutcome.Rejected("HINT_ALREADY_USED_THIS_TURN")
        }
        val player = current.players[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!player.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (player.hintsRemaining <= 0) {
            return GameTransitionOutcome.Rejected("NO_HINTS_REMAINING")
        }
        val prompt = current.currentPrompt
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_PROMPT")

        val updatedPlayers = LinkedHashMap(current.players)
        updatedPlayers[cmd.actorPlayerId] = player.copy(
            hintsRemaining = player.hintsRemaining - 1,
            hintsUsed = player.hintsUsed + 1
        )
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)

        return if (current.config.mode == SherYadetNareMode.MISSING_WORD_CHOICE) {
            val wrongIndices = prompt.optionsFa.indices.filter { it != prompt.correctOptionIndex }
            val shuffledWrong = deterministicShuffle(
                items = wrongIndices,
                seed = mixSeed(current.rngSeed, current.rngStep)
            )
            val eliminated = shuffledWrong.take(2).toSet()
            _state = current.copy(
                players = updatedPlayers,
                usedHintThisTurn = true,
                eliminatedOptionIndices = eliminated,
                rngStep = current.rngStep + 1,
                lastEventLogicalMs = effectiveNow
            )
            GameTransitionOutcome.Applied("HINT_USED_50_50")
        } else {
            _state = current.copy(
                players = updatedPlayers,
                usedHintThisTurn = true,
                revealedHintTextFa = prompt.couplet.hintTextFa,
                revealedFirstLetterFa = prompt.couplet.firstLetterHintFa,
                lastEventLogicalMs = effectiveNow
            )
            GameTransitionOutcome.Applied("HINT_USED_RECITE_CLUE")
        }
    }

    private fun handleSubmitChoice(cmd: SherYadetNareCommand.SubmitChoice): GameTransitionOutcome {
        val current = _state
        if (current.config.mode != SherYadetNareMode.MISSING_WORD_CHOICE) {
            return GameTransitionOutcome.Rejected("WRONG_MODE_FOR_CHOICE")
        }
        if (current.phase != SherYadetNarePhase.AWAITING_ANSWER) {
            return GameTransitionOutcome.Rejected("NOT_AWAITING_ANSWER")
        }
        if (cmd.actorPlayerId != current.activePlayerId) {
            return GameTransitionOutcome.Rejected("ONLY_ACTIVE_PLAYER_CAN_ANSWER")
        }
        val prompt = current.currentPrompt
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_PROMPT")
        if (cmd.optionIndex !in prompt.optionsFa.indices) {
            return GameTransitionOutcome.Rejected("OPTION_INDEX_OUT_OF_RANGE")
        }
        if (cmd.optionIndex in current.eliminatedOptionIndices) {
            return GameTransitionOutcome.Rejected("OPTION_ELIMINATED_BY_HINT")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val isCorrect = cmd.optionIndex == prompt.correctOptionIndex
        val outcome = when {
            isCorrect && current.usedHintThisTurn -> SherYadetNareOutcome.CORRECT_WITH_HINT
            isCorrect -> SherYadetNareOutcome.CORRECT
            else -> SherYadetNareOutcome.WRONG_ANSWER
        }
        return completeTurn(
            current = current,
            outcome = outcome,
            selectedOptionIndex = cmd.optionIndex,
            effectiveNow = effectiveNow,
            appliedSummary = "CHOICE_${outcome.wireCode.uppercase()}"
        )
    }

    private fun handleJudgeReciteOutcome(
        cmd: SherYadetNareCommand.JudgeReciteOutcome
    ): GameTransitionOutcome {
        val current = _state
        if (current.config.mode != SherYadetNareMode.PARTY_RECITE) {
            return GameTransitionOutcome.Rejected("WRONG_MODE_FOR_JUDGE")
        }
        if (current.phase != SherYadetNarePhase.AWAITING_ANSWER) {
            return GameTransitionOutcome.Rejected("NOT_AWAITING_ANSWER")
        }
        val judge = current.participants[cmd.judgePlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!judge.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.judgePlayerId == current.activePlayerId) {
            return GameTransitionOutcome.Rejected("ACTIVE_PLAYER_CANNOT_JUDGE_SELF")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val outcome = when (cmd.outcome) {
            ReciteJudgeOutcome.CORRECT -> if (current.usedHintThisTurn) {
                SherYadetNareOutcome.CORRECT_WITH_HINT
            } else {
                SherYadetNareOutcome.CORRECT
            }

            ReciteJudgeOutcome.FORGOT -> SherYadetNareOutcome.SKIPPED
        }
        return completeTurn(
            current = current,
            outcome = outcome,
            selectedOptionIndex = null,
            effectiveNow = effectiveNow,
            appliedSummary = "RECITE_${outcome.wireCode.uppercase()}"
        )
    }

    private fun handleExpireTurnTimer(
        cmd: SherYadetNareCommand.ExpireTurnTimer
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != SherYadetNarePhase.AWAITING_ANSWER) {
            return GameTransitionOutcome.Rejected("NOT_AWAITING_ANSWER")
        }
        if (cmd.expectedTurnNumber != current.turnNumber) {
            return GameTransitionOutcome.Rejected("STALE_TURN_NUMBER")
        }
        val deadline = current.turnDeadlineLogicalMs
            ?: return GameTransitionOutcome.Rejected("TURN_TIMER_NOT_STARTED")
        if (cmd.logicalNowMs < deadline) {
            return GameTransitionOutcome.Rejected("TURN_TIMER_NOT_EXPIRED")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.logicalNowMs)
        return completeTurn(
            current = current,
            outcome = SherYadetNareOutcome.TIME_EXPIRED,
            selectedOptionIndex = null,
            effectiveNow = effectiveNow,
            appliedSummary = "TURN_TIMER_EXPIRED"
        )
    }

    private fun handleAdvanceNextTurn(
        cmd: SherYadetNareCommand.AdvanceNextTurn
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != SherYadetNarePhase.TURN_REVEAL) {
            return GameTransitionOutcome.Rejected("NOT_IN_TURN_REVEAL")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val activePlayers = current.turnOrder.mapNotNull { pid ->
            current.players[pid]?.takeIf { it.isActive }
        }
        val allFinished = activePlayers.all { it.turnsCompleted >= current.config.roundsPerPlayer }
        if (allFinished) {
            _state = finalizeMatch(
                base = current.copy(lastEventLogicalMs = effectiveNow),
                reason = SherYadetNareFinishReason.ROUNDS_COMPLETED,
                endedEarly = false
            )
            return GameTransitionOutcome.Applied("MATCH_FINISHED")
        }

        val nextTurnIndex = nextEligibleTurnIndex(
            turnOrder = current.turnOrder,
            players = current.players,
            startIndex = (current.activeTurnOrderIndex + 1) % current.turnOrder.size,
            roundsPerPlayer = current.config.roundsPerPlayer
        ) ?: run {
            _state = finalizeMatch(
                base = current.copy(lastEventLogicalMs = effectiveNow),
                reason = SherYadetNareFinishReason.ROUNDS_COMPLETED,
                endedEarly = false
            )
            return GameTransitionOutcome.Applied("MATCH_FINISHED")
        }

        val nextPlayerId = current.turnOrder[nextTurnIndex]
        val nextRound = (current.players[nextPlayerId]?.turnsCompleted ?: 0) + 1
        val promptAndStep = drawNextPrompt(
            config = current.config,
            roundNumber = nextRound,
            usedCoupletIds = current.usedCoupletIds,
            rngSeed = current.rngSeed,
            rngStep = current.rngStep
        )
        val deadline = effectiveNow + current.config.turnDurationSec * 1_000L

        _state = current.copy(
            phase = SherYadetNarePhase.AWAITING_ANSWER,
            roundNumber = nextRound,
            turnNumber = current.turnNumber + 1,
            activeTurnOrderIndex = nextTurnIndex,
            activePlayerId = nextPlayerId,
            currentPrompt = promptAndStep.first,
            usedHintThisTurn = false,
            eliminatedOptionIndices = emptySet(),
            revealedHintTextFa = null,
            revealedFirstLetterFa = null,
            turnStartedAtLogicalMs = effectiveNow,
            turnDeadlineLogicalMs = deadline,
            usedCoupletIds = current.usedCoupletIds + promptAndStep.first.couplet.id,
            rngStep = promptAndStep.second,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("ADVANCED_TO_TURN_${current.turnNumber + 1}")
    }

    private fun completeTurn(
        current: SherYadetNareState,
        outcome: SherYadetNareOutcome,
        selectedOptionIndex: Int?,
        effectiveNow: Long,
        appliedSummary: String
    ): GameTransitionOutcome {
        val actorId = current.activePlayerId
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_PLAYER")
        val prompt = current.currentPrompt
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_PROMPT")
        val player = current.players[actorId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")

        val basePoints = prompt.couplet.difficulty.basePoints
        val pointsAwarded = when (outcome) {
            SherYadetNareOutcome.CORRECT -> basePoints
            SherYadetNareOutcome.CORRECT_WITH_HINT ->
                (basePoints * SherYadetNareConstants.HINT_SCORE_PERCENT) / 100
            SherYadetNareOutcome.WRONG_ANSWER,
            SherYadetNareOutcome.TIME_EXPIRED,
            SherYadetNareOutcome.SKIPPED -> 0
        }

        val newStreak = if (outcome.isCorrect) player.currentStreak + 1 else 0
        val streakBonus = if (
            outcome.isCorrect && newStreak >= SherYadetNareConstants.STREAK_BONUS_THRESHOLD
        ) {
            SherYadetNareConstants.STREAK_BONUS_POINTS
        } else {
            0
        }

        val updatedPlayers = LinkedHashMap(current.players)
        updatedPlayers[actorId] = player.copy(
            score = player.score + pointsAwarded + streakBonus,
            correctCount = player.correctCount + if (outcome.isCorrect) 1 else 0,
            wrongCount = player.wrongCount + if (!outcome.isCorrect) 1 else 0,
            turnsCompleted = player.turnsCompleted + 1,
            currentStreak = newStreak,
            bestStreak = maxOf(player.bestStreak, newStreak)
        )

        val record = SherYadetNareTurnRecord(
            turnNumber = current.turnNumber,
            roundNumber = current.roundNumber,
            actorPlayerId = actorId,
            couplet = prompt.couplet,
            outcome = outcome,
            pointsAwarded = pointsAwarded,
            streakBonusAwarded = streakBonus,
            usedHint = current.usedHintThisTurn,
            selectedOptionIndex = selectedOptionIndex,
            correctOptionIndex = prompt.correctOptionIndex,
            finishedAtLogicalMs = effectiveNow
        )

        _state = current.copy(
            phase = SherYadetNarePhase.TURN_REVEAL,
            players = updatedPlayers,
            turnStartedAtLogicalMs = null,
            turnDeadlineLogicalMs = null,
            lastTurnRecord = record,
            turnHistory = current.turnHistory + record,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied(appliedSummary)
    }

    private fun finalizeMatch(
        base: SherYadetNareState,
        reason: SherYadetNareFinishReason,
        endedEarly: Boolean
    ): SherYadetNareState {
        val departedIds = base.participants.values
            .filter { it.status == ParticipantStatus.LEFT || it.status == ParticipantStatus.KICKED }
            .mapTo(HashSet()) { it.playerId }
        val sortedParticipants = base.participants.values.sortedWith(
            compareBy<GameParticipantSnapshot> { it.playerId in departedIds }
                .thenByDescending { base.players[it.playerId]?.score ?: 0 }
                .thenByDescending { base.players[it.playerId]?.correctCount ?: 0 }
                .thenByDescending { base.players[it.playerId]?.bestStreak ?: 0 }
                .thenBy { it.joinOrder }
                .thenBy { it.playerId.value }
        )

        val standings = ArrayList<PlayerMatchStanding>(sortedParticipants.size)
        var currentRank = 1
        var prevKey: Pair<Boolean, Int>? = null
        sortedParticipants.forEachIndexed { index, snap ->
            val score = base.players[snap.playerId]?.score ?: 0
            val key = (snap.playerId in departedIds) to score
            if (prevKey != null && key != prevKey) {
                currentRank = index + 1
            }
            standings += PlayerMatchStanding(
                playerId = snap.playerId,
                totalScore = score,
                rank = currentRank
            )
            prevKey = key
        }

        val winningPlayerIds = standings
            .filter { it.rank == 1 }
            .mapTo(LinkedHashSet()) { it.playerId }

        return base.copy(
            phase = SherYadetNarePhase.MATCH_FINISHED,
            activePlayerId = null,
            turnStartedAtLogicalMs = null,
            turnDeadlineLogicalMs = null,
            winningPlayerIds = winningPlayerIds,
            isTie = winningPlayerIds.size > 1,
            standings = standings,
            endedEarly = endedEarly,
            finishReason = reason
        )
    }

    companion object {
        fun preferredDifficultyForRound(roundNumber: Int): PoetryDifficulty = when (roundNumber) {
            1 -> PoetryDifficulty.EASY
            2 -> PoetryDifficulty.MEDIUM
            else -> PoetryDifficulty.HARD
        }

        private fun drawNextPrompt(
            config: SherYadetNareRulesConfig,
            roundNumber: Int,
            usedCoupletIds: Set<String>,
            rngSeed: Long,
            rngStep: Int
        ): Pair<SherYadetNarePrompt, Int> {
            val difficulty = preferredDifficultyForRound(roundNumber)
            val coupletSeed = mixSeed(rngSeed, rngStep)
            val couplet = PersianPoetryBank.drawCouplet(
                enabledCollections = config.enabledCollections,
                preferredDifficulty = difficulty,
                usedCoupletIds = usedCoupletIds,
                seed = coupletSeed
            )
            val optionsSeed = mixSeed(rngSeed, rngStep + 1)
            val rawOptions = listOf(couplet.missingPhraseFa) + couplet.distractorsFa
            val shuffledOptions = deterministicShuffle(rawOptions, optionsSeed)
            val correctIndex = shuffledOptions.indexOf(couplet.missingPhraseFa)

            val prompt = SherYadetNarePrompt(
                couplet = couplet,
                maskedFirstHemistichFa = couplet.maskedFirstHemistichFa,
                maskedSecondHemistichFa = couplet.maskedSecondHemistichFa,
                optionsFa = shuffledOptions,
                correctOptionIndex = correctIndex
            )
            return prompt to (rngStep + 2)
        }

        private fun nextActiveTurnIndex(
            turnOrder: List<PlayerId>,
            participants: Map<PlayerId, GameParticipantSnapshot>,
            startIndex: Int
        ): Int? {
            if (turnOrder.isEmpty()) return null
            val safeStart = ((startIndex % turnOrder.size) + turnOrder.size) % turnOrder.size
            for (offset in turnOrder.indices) {
                val idx = (safeStart + offset) % turnOrder.size
                if (participants[turnOrder[idx]]?.isActive == true) {
                    return idx
                }
            }
            return null
        }

        private fun nextEligibleTurnIndex(
            turnOrder: List<PlayerId>,
            players: Map<PlayerId, SherYadetNarePlayerState>,
            startIndex: Int,
            roundsPerPlayer: Int
        ): Int? {
            if (turnOrder.isEmpty()) return null
            val safeStart = ((startIndex % turnOrder.size) + turnOrder.size) % turnOrder.size
            for (offset in turnOrder.indices) {
                val idx = (safeStart + offset) % turnOrder.size
                val ps = players[turnOrder[idx]] ?: continue
                if (ps.isActive && ps.turnsCompleted < roundsPerPlayer) {
                    return idx
                }
            }
            return null
        }

        private fun deriveMatchId(seed: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(seed)
            val hex = digest.take(6).joinToString("") { b -> "%02x".format(b.toInt() and 0xFF) }
            return "syn-$hex"
        }

        private fun deriveLongSeed(seed: ByteArray, domain: String): Long {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(domain.toByteArray(Charsets.UTF_8))
            digest.update(seed)
            return ByteBuffer.wrap(digest.digest()).order(ByteOrder.BIG_ENDIAN).long
        }

        internal fun mixSeed(baseSeed: Long, step: Int): Long {
            var z = baseSeed xor (step.toLong() * -7046029254386353131L)
            z = (z xor (z ushr 30)) * -4658895280553007687L
            z = (z xor (z ushr 27)) * -7723592293110705685L
            return z xor (z ushr 31)
        }

        private fun <T> deterministicShuffle(items: List<T>, seed: Long): List<T> {
            val list = items.toMutableList()
            var state = seed
            for (i in list.size - 1 downTo 1) {
                state = mixSeed(state, i)
                val j = ((state ushr 1) % (i + 1).toLong()).toInt()
                if (i != j) {
                    val tmp = list[i]
                    list[i] = list[j]
                    list[j] = tmp
                }
            }
            return list
        }
    }
}
