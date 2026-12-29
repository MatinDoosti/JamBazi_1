package com.example.game.mensch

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
 * ماشین وضعیت ۱۰۰٪ قطعی و خالص Kotlin برای بازی «منچ» (Mensch).
 *
 * ضمانت‌ها:
 * - ترتیب نوبت از `matchSeed` با Fisher-Yates قطعی ساخته می‌شود و رنگ‌های ۴ گوشه به‌طور متقارن اختصاص می‌یابند.
 * - نتیجه تاس (۱ تا ۶) کاملاً قطعی از `matchSeed + rollCounter` در درون ماشین وضعیت محاسبه می‌شود.
 * - قواعد اصیل منچ ایرانی: خروج با ۶، تا ۳ تلاش در صورت خالی بودن زمین، جایزه تاس ۶،
 *   سوختن نوبت پس از ۳ تا ۶ پیاپی، زدن مهره حریف و بازگشت به خانه مبدا، و خانه امن اختیاری.
 */
class MenschStateMachine(
    config: MenschConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    private val matchSeed: ByteArray
) : GameSessionStateMachine<MenschMatchState, MenschCommand> {

    override val gameId: String = MenschConstants.GAME_ID

    private val appliedActionIds = LinkedHashSet<ActionId>()
    private var _state: MenschMatchState

    init {
        val sortedParticipants = initialParticipants
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        val participantMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>(sortedParticipants.size)
        for (p in sortedParticipants) {
            participantMap[p.playerId] = p
        }

        val turnOrder = deterministicShufflePlayerIds(
            playerIds = sortedParticipants.map { it.playerId },
            matchSeed = matchSeed
        )
        val colorByPlayer = MenschColor.assignColorsForTurnOrder(turnOrder)
        val pawnsByPlayer = LinkedHashMap<PlayerId, List<PawnPosition>>(turnOrder.size)
        val capturesByPlayer = LinkedHashMap<PlayerId, Int>(turnOrder.size)
        for (pid in turnOrder) {
            pawnsByPlayer[pid] = List(MenschConstants.PAWNS_PER_PLAYER) { idx ->
                if (config.fastStartOnePawnOut && idx == 0) PawnPosition.Track(0) else PawnPosition.HomeBase
            }
            capturesByPlayer[pid] = 0
        }

        val firstActive = turnOrder.firstOrNull { participantMap[it]?.isActive == true }
        val activeCount = participantMap.values.count { it.isActive }
        val initialPhase = if (activeCount < MenschConstants.MIN_PLAYERS) {
            MenschPhase.MATCH_OVER
        } else {
            MenschPhase.AWAITING_ROLL
        }
        val initialReason = if (initialPhase == MenschPhase.MATCH_OVER) {
            MenschFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
        } else {
            null
        }

        _state = MenschMatchState(
            config = config,
            phase = initialPhase,
            participants = participantMap,
            turnOrder = turnOrder,
            colorByPlayer = colorByPlayer,
            pawnsByPlayer = pawnsByPlayer,
            currentTurnPlayerId = if (initialPhase == MenschPhase.AWAITING_ROLL) firstActive else null,
            capturesByPlayer = capturesByPlayer,
            standings = computeStandings(pawnsByPlayer, capturesByPlayer, participantMap),
            finishReason = initialReason
        )
    }

    override val state: MenschMatchState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == MenschPhase.MATCH_OVER

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: MenschCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_IDEMPOTENT")
        }
        val outcome = when (command) {
            is MenschCommand.StartTurnClock -> handleStartTurnClock(command)
            is MenschCommand.RollDice -> handleRollDice(command)
            is MenschCommand.MovePawn -> handleMovePawn(command)
            is MenschCommand.ExpireTurnTimer -> handleExpireTurnTimer(command)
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

        if (current.phase == MenschPhase.MATCH_OVER) {
            _state = current.copy(participants = updatedParticipants)
            return GameTransitionOutcome.Applied("MENSCH_PARTICIPANT_UPDATED_POST_MATCH")
        }

        val permanentlyLeft = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED
        val remainingEligibleCount = updatedParticipants.values.count {
            it.status != ParticipantStatus.LEFT && it.status != ParticipantStatus.KICKED
        }
        if (permanentlyLeft && remainingEligibleCount < MenschConstants.MIN_PLAYERS) {
            val standings = computeStandings(current.pawnsByPlayer, current.capturesByPlayer, updatedParticipants)
            _state = current.copy(
                phase = MenschPhase.MATCH_OVER,
                participants = updatedParticipants,
                currentTurnPlayerId = null,
                currentRoll = null,
                legalPawnIndices = emptyList(),
                consecutiveSixes = 0,
                emptyRollAttemptsUsed = 0,
                winnerPlayerId = standings.firstOrNull { it.rank == 1 }?.playerId,
                standings = standings,
                finishReason = MenschFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
            )
            return GameTransitionOutcome.Applied("MENSCH_FINISHED_INSUFFICIENT_PLAYERS")
        }

        if (permanentlyLeft && current.currentTurnPlayerId == playerId) {
            val nextPlayer = nextActivePlayerAfter(current.turnOrder, updatedParticipants, playerId)
            _state = current.copy(
                phase = MenschPhase.AWAITING_ROLL,
                participants = updatedParticipants,
                currentTurnPlayerId = nextPlayer,
                currentRoll = null,
                legalPawnIndices = emptyList(),
                consecutiveSixes = 0,
                emptyRollAttemptsUsed = 0,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                turnStartedAtLogicalMs = current.lastEventLogicalMs.takeIf { current.turnStartedAtLogicalMs != null }
            )
            return GameTransitionOutcome.Applied("MENSCH_TURN_HANDOFF_ON_LEAVE")
        }

        _state = current.copy(participants = updatedParticipants)
        return GameTransitionOutcome.Applied("MENSCH_PARTICIPANT_UPDATED")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == MenschPhase.MATCH_OVER) {
            return GameTransitionOutcome.Applied("MENSCH_ALREADY_FINISHED")
        }
        val standings = computeStandings(current.pawnsByPlayer, current.capturesByPlayer, current.participants)
        _state = current.copy(
            phase = MenschPhase.MATCH_OVER,
            currentTurnPlayerId = null,
            currentRoll = null,
            legalPawnIndices = emptyList(),
            consecutiveSixes = 0,
            emptyRollAttemptsUsed = 0,
            winnerPlayerId = standings.firstOrNull { it.rank == 1 }?.playerId,
            standings = standings,
            endedEarly = true,
            finishReason = MenschFinishReason.EARLY_TERMINATION
        )
        return GameTransitionOutcome.Applied("MENSCH_EARLY_TERMINATED")
    }

    private fun handleStartTurnClock(cmd: MenschCommand.StartTurnClock): GameTransitionOutcome {
        val current = _state
        if (current.phase == MenschPhase.MATCH_OVER) {
            return GameTransitionOutcome.Rejected("MENSCH_ALREADY_FINISHED")
        }
        if (current.turnStartedAtLogicalMs != null) {
            return GameTransitionOutcome.Rejected("MENSCH_CLOCK_ALREADY_STARTED")
        }
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        _state = current.copy(
            turnStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("MENSCH_TURN_CLOCK_STARTED")
    }

    private fun handleRollDice(cmd: MenschCommand.RollDice): GameTransitionOutcome {
        val current = _state
        if (current.phase != MenschPhase.AWAITING_ROLL) {
            return GameTransitionOutcome.Rejected("MENSCH_NOT_AWAITING_ROLL")
        }
        val actor = current.participants[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("MENSCH_UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("MENSCH_PLAYER_NOT_ACTIVE")
        }
        if (current.currentTurnPlayerId != cmd.playerId) {
            return GameTransitionOutcome.Rejected("MENSCH_NOT_YOUR_TURN")
        }

        val actorPawns = current.pawnsByPlayer[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("MENSCH_MISSING_PAWNS")

        val rolled = deterministicDiceRoll(matchSeed, current.rollCounter)
        val nextRollCounter = current.rollCounter + 1L
        val nextConsecutiveSixes = if (rolled == 6) current.consecutiveSixes + 1 else 0
        val legal = MenschRules.legalPawnIndices(actorPawns, rolled)
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val nextTurnSeq = current.turnSequenceNumber + 1L

        if (legal.isNotEmpty()) {
            val event = MenschMoveEvent(
                eventSeq = nextTurnSeq,
                actorPlayerId = cmd.playerId,
                rolledValue = rolled
            )
            _state = current.copy(
                phase = MenschPhase.AWAITING_MOVE,
                currentRoll = rolled,
                legalPawnIndices = legal,
                consecutiveSixes = nextConsecutiveSixes,
                emptyRollAttemptsUsed = 0,
                rollCounter = nextRollCounter,
                turnSequenceNumber = nextTurnSeq,
                turnStartedAtLogicalMs = effectiveNow,
                lastEventLogicalMs = effectiveNow,
                lastMoveEvent = event
            )
            return GameTransitionOutcome.Applied("MENSCH_ROLLED:$rolled")
        }

        // هیچ حرکت مجازی با این تاس وجود ندارد
        val canRetryWhenEmpty = current.config.threeRollsWhenEmpty &&
            MenschRules.hasOnlyHomeBasePawns(actorPawns) &&
            rolled != 6 &&
            current.emptyRollAttemptsUsed < MenschConstants.MAX_EMPTY_ROLL_ATTEMPTS

        val nextAttempt = current.emptyRollAttemptsUsed + 1
        if (canRetryWhenEmpty && nextAttempt < MenschConstants.MAX_EMPTY_ROLL_ATTEMPTS) {
            val event = MenschMoveEvent(
                eventSeq = nextTurnSeq,
                actorPlayerId = cmd.playerId,
                rolledValue = rolled,
                noLegalMoves = true,
                emptyAttemptNumber = nextAttempt,
                emptyMaxAttempts = MenschConstants.MAX_EMPTY_ROLL_ATTEMPTS
            )
            _state = current.copy(
                phase = MenschPhase.AWAITING_ROLL,
                currentRoll = rolled,
                legalPawnIndices = emptyList(),
                consecutiveSixes = 0,
                emptyRollAttemptsUsed = nextAttempt,
                rollCounter = nextRollCounter,
                turnSequenceNumber = nextTurnSeq,
                turnStartedAtLogicalMs = effectiveNow,
                lastEventLogicalMs = effectiveNow,
                lastMoveEvent = event
            )
            return GameTransitionOutcome.Applied("MENSCH_EMPTY_ROLL_RETRY:$nextAttempt")
        }

        val nextPlayer = nextActivePlayerAfter(current.turnOrder, current.participants, cmd.playerId)
        val exhaustedEmpty = canRetryWhenEmpty && nextAttempt >= MenschConstants.MAX_EMPTY_ROLL_ATTEMPTS
        val event = MenschMoveEvent(
            eventSeq = nextTurnSeq,
            actorPlayerId = cmd.playerId,
            rolledValue = rolled,
            noLegalMoves = true,
            emptyAttemptNumber = if (exhaustedEmpty) MenschConstants.MAX_EMPTY_ROLL_ATTEMPTS else 0,
            emptyMaxAttempts = if (exhaustedEmpty) MenschConstants.MAX_EMPTY_ROLL_ATTEMPTS else 0
        )
        _state = current.copy(
            phase = MenschPhase.AWAITING_ROLL,
            currentTurnPlayerId = nextPlayer,
            currentRoll = rolled,
            legalPawnIndices = emptyList(),
            consecutiveSixes = 0,
            emptyRollAttemptsUsed = 0,
            rollCounter = nextRollCounter,
            turnSequenceNumber = nextTurnSeq,
            turnStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow,
            lastMoveEvent = event
        )
        return GameTransitionOutcome.Applied("MENSCH_NO_LEGAL_MOVE_PASS:$rolled")
    }

    private fun handleMovePawn(cmd: MenschCommand.MovePawn): GameTransitionOutcome {
        val current = _state
        if (current.phase != MenschPhase.AWAITING_MOVE) {
            return GameTransitionOutcome.Rejected("MENSCH_NOT_AWAITING_MOVE")
        }
        val actor = current.participants[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("MENSCH_UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("MENSCH_PLAYER_NOT_ACTIVE")
        }
        if (current.currentTurnPlayerId != cmd.playerId) {
            return GameTransitionOutcome.Rejected("MENSCH_NOT_YOUR_TURN")
        }
        val rolled = current.currentRoll
            ?: return GameTransitionOutcome.Rejected("MENSCH_MISSING_ROLL")
        if (cmd.pawnIndex !in 0 until MenschConstants.PAWNS_PER_PLAYER) {
            return GameTransitionOutcome.Rejected("MENSCH_PAWN_INDEX_OOB")
        }
        if (cmd.pawnIndex !in current.legalPawnIndices) {
            return GameTransitionOutcome.Rejected("MENSCH_ILLEGAL_PAWN_MOVE")
        }

        val actorColor = current.colorByPlayer[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("MENSCH_MISSING_COLOR")
        val actorPawns = current.pawnsByPlayer[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("MENSCH_MISSING_PAWNS")
        val fromPos = actorPawns[cmd.pawnIndex]
        val toPos = MenschRules.targetPositionForMove(fromPos, rolled)
            ?: return GameTransitionOutcome.Rejected("MENSCH_INVALID_TARGET_POSITION")

        val updatedPawnsMap = LinkedHashMap<PlayerId, List<PawnPosition>>(current.pawnsByPlayer.size)
        for ((pid, list) in current.pawnsByPlayer) {
            updatedPawnsMap[pid] = list
        }
        val updatedActorPawns = actorPawns.toMutableList()
        updatedActorPawns[cmd.pawnIndex] = toPos
        updatedPawnsMap[cmd.playerId] = updatedActorPawns.toList()

        val updatedCaptures = LinkedHashMap(current.capturesByPlayer)
        var capturedPlayerId: PlayerId? = null
        var capturedPawnIndex: Int? = null

        if (toPos is PawnPosition.Track) {
            val targetGlobalIdx = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, toPos.stepsFromEntry)
            for (oppId in current.turnOrder) {
                if (oppId == cmd.playerId) continue
                val oppColor = current.colorByPlayer[oppId] ?: continue
                val oppPawns = updatedPawnsMap[oppId] ?: continue
                var oppChanged = false
                val mutableOpp = oppPawns.toMutableList()
                for (oppPawnIdx in mutableOpp.indices) {
                    val oppPos = mutableOpp[oppPawnIdx]
                    if (oppPos is PawnPosition.Track) {
                        val oppGlobal = MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry)
                        if (oppGlobal == targetGlobalIdx &&
                            !MenschRules.isTrackCellSafeForDefender(oppPos, current.config)
                        ) {
                            mutableOpp[oppPawnIdx] = PawnPosition.HomeBase
                            oppChanged = true
                            if (capturedPlayerId == null) {
                                capturedPlayerId = oppId
                                capturedPawnIndex = oppPawnIdx
                            }
                            updatedCaptures[cmd.playerId] = (updatedCaptures[cmd.playerId] ?: 0) + 1
                        }
                    }
                }
                if (oppChanged) {
                    updatedPawnsMap[oppId] = mutableOpp.toList()
                }
            }
        }

        val actorWon = updatedActorPawns.all { it is PawnPosition.FinishLane }
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val nextTurnSeq = current.turnSequenceNumber + 1L

        val captureBonusGranted = !actorWon &&
            capturedPlayerId != null &&
            current.config.bonusRollOnCapture

        val isTripleSixForfeit = !actorWon &&
            rolled == 6 &&
            !captureBonusGranted &&
            current.config.tripleSixForfeitsTurn &&
            current.consecutiveSixes >= MenschConstants.MAX_CONSECUTIVE_SIXES

        val bonusRollGranted = !actorWon && ((rolled == 6 && !isTripleSixForfeit) || captureBonusGranted)

        val nextPhase: MenschPhase
        val nextTurnPlayer: PlayerId?
        val nextConsecutiveSixes: Int
        when {
            actorWon -> {
                nextPhase = MenschPhase.MATCH_OVER
                nextTurnPlayer = null
                nextConsecutiveSixes = 0
            }
            bonusRollGranted -> {
                nextPhase = MenschPhase.AWAITING_ROLL
                nextTurnPlayer = cmd.playerId
                nextConsecutiveSixes = if (captureBonusGranted) 0 else current.consecutiveSixes
            }
            else -> {
                nextPhase = MenschPhase.AWAITING_ROLL
                nextTurnPlayer = nextActivePlayerAfter(current.turnOrder, current.participants, cmd.playerId)
                nextConsecutiveSixes = 0
            }
        }

        val updatedStandings = computeStandings(updatedPawnsMap, updatedCaptures, current.participants)
        val moveEvent = MenschMoveEvent(
            eventSeq = nextTurnSeq,
            actorPlayerId = cmd.playerId,
            pawnIndex = cmd.pawnIndex,
            fromPos = fromPos,
            toPos = toPos,
            rolledValue = rolled,
            capturedPlayerId = capturedPlayerId,
            capturedPawnIndex = capturedPawnIndex,
            bonusRollGranted = bonusRollGranted,
            bonusRollFromCapture = captureBonusGranted,
            forfeitedTripleSix = isTripleSixForfeit,
            enteredFinishLane = fromPos !is PawnPosition.FinishLane && toPos is PawnPosition.FinishLane
        )

        _state = current.copy(
            phase = nextPhase,
            pawnsByPlayer = updatedPawnsMap,
            currentTurnPlayerId = nextTurnPlayer,
            currentRoll = if (actorWon) rolled else null,
            legalPawnIndices = emptyList(),
            consecutiveSixes = nextConsecutiveSixes,
            emptyRollAttemptsUsed = 0,
            turnSequenceNumber = nextTurnSeq,
            turnStartedAtLogicalMs = if (actorWon) null else effectiveNow,
            lastEventLogicalMs = effectiveNow,
            capturesByPlayer = updatedCaptures,
            lastMoveEvent = moveEvent,
            winnerPlayerId = if (actorWon) cmd.playerId else null,
            standings = updatedStandings,
            finishReason = if (actorWon) MenschFinishReason.ALL_PAWNS_FINISHED else null
        )

        val detail = when {
            actorWon -> "MENSCH_WIN:${cmd.playerId.value}"
            capturedPlayerId != null -> "MENSCH_CAPTURE:${capturedPlayerId.value}"
            bonusRollGranted -> "MENSCH_BONUS_SIX"
            isTripleSixForfeit -> "MENSCH_TRIPLE_SIX_FORFEIT"
            else -> "MENSCH_MOVED"
        }
        return GameTransitionOutcome.Applied(detail)
    }

    private fun handleExpireTurnTimer(cmd: MenschCommand.ExpireTurnTimer): GameTransitionOutcome {
        val current = _state
        if (current.phase == MenschPhase.MATCH_OVER) {
            return GameTransitionOutcome.Rejected("MENSCH_ALREADY_FINISHED")
        }
        val limitMs = current.config.turnTimeLimitMs
            ?: return GameTransitionOutcome.Rejected("MENSCH_TIMER_DISABLED")
        val startedMs = current.turnStartedAtLogicalMs
            ?: return GameTransitionOutcome.Rejected("MENSCH_CLOCK_NOT_STARTED")
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("MENSCH_STALE_TURN_SEQ")
        }
        if (cmd.nowLogicalMs < startedMs + limitMs) {
            return GameTransitionOutcome.Rejected("MENSCH_TIMER_NOT_EXPIRED")
        }
        val timedOutPlayer = current.currentTurnPlayerId
            ?: return GameTransitionOutcome.Rejected("MENSCH_NO_ACTIVE_TURN")
        val nextPlayer = nextActivePlayerAfter(current.turnOrder, current.participants, timedOutPlayer)
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val nextTurnSeq = current.turnSequenceNumber + 1L

        _state = current.copy(
            phase = MenschPhase.AWAITING_ROLL,
            currentTurnPlayerId = nextPlayer,
            currentRoll = null,
            legalPawnIndices = emptyList(),
            consecutiveSixes = 0,
            emptyRollAttemptsUsed = 0,
            turnSequenceNumber = nextTurnSeq,
            turnStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow,
            lastMoveEvent = MenschMoveEvent(
                eventSeq = nextTurnSeq,
                actorPlayerId = timedOutPlayer,
                rolledValue = current.currentRoll ?: 0,
                timedOutAutoPass = true
            )
        )
        return GameTransitionOutcome.Applied("MENSCH_TIMER_EXPIRED_AUTO_PASS")
    }

    companion object {
        private val TURN_ORDER_DOMAIN = "JAMBAZI-MENSCH-TURNORDER-V1".toByteArray(Charsets.UTF_8)
        private val DICE_DOMAIN = "JAMBAZI-MENSCH-DICE-V1".toByteArray(Charsets.UTF_8)

        /**
         * محاسبه ۱۰۰٪ قطعی و بدون سوگیری (Unbiased Rejection Sampling) عدد تاس ۱..۶ از بذر مسابقه و شمارنده تاس.
         */
        fun deterministicDiceRoll(matchSeed: ByteArray, rollCounter: Long): Int {
            var attempt = 0
            val maxUnbiased = (0x1_0000_0000L / 6L) * 6L
            while (true) {
                val baos = ByteArrayOutputStream()
                DataOutputStream(baos).use { out ->
                    out.write(DICE_DOMAIN)
                    out.writeInt(matchSeed.size)
                    out.write(matchSeed)
                    out.writeLong(rollCounter)
                    out.writeInt(attempt)
                }
                val digest = MessageDigest.getInstance("SHA-256").digest(baos.toByteArray())
                val unsigned = ((digest[0].toInt() and 0xFF).toLong() shl 24) or
                    ((digest[1].toInt() and 0xFF).toLong() shl 16) or
                    ((digest[2].toInt() and 0xFF).toLong() shl 8) or
                    (digest[3].toInt() and 0xFF).toLong()
                if (unsigned < maxUnbiased || attempt >= 16) {
                    return (unsigned % 6L).toInt() + 1
                }
                attempt++
            }
        }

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

        fun deterministicShufflePlayerIds(
            playerIds: List<PlayerId>,
            matchSeed: ByteArray
        ): List<PlayerId> {
            val list = playerIds.toMutableList()
            if (list.size <= 1) return list
            for (i in list.size - 1 downTo 1) {
                val j = deterministicIndex(matchSeed, i, i + 1)
                if (i != j) {
                    val tmp = list[i]
                    list[i] = list[j]
                    list[j] = tmp
                }
            }
            return list.toList()
        }

        private fun deterministicIndex(seed: ByteArray, step: Int, boundExclusive: Int): Int {
            val baos = ByteArrayOutputStream()
            DataOutputStream(baos).use { out ->
                out.write(TURN_ORDER_DOMAIN)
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
            pawnsByPlayer: Map<PlayerId, List<PawnPosition>>,
            capturesByPlayer: Map<PlayerId, Int>,
            participants: Map<PlayerId, GameParticipantSnapshot>
        ): List<PlayerMatchStanding> {
            data class PlayerMetrics(
                val snapshot: GameParticipantSnapshot,
                val finished: Int,
                val totalProgress: Int,
                val captures: Int,
                val compositeScore: Int
            )

            val metrics = participants.values.map { p ->
                val pawns = pawnsByPlayer[p.playerId].orEmpty()
                val fin = MenschRules.finishedCount(pawns)
                val prog = MenschRules.totalProgressScore(pawns)
                val caps = capturesByPlayer[p.playerId] ?: 0
                val score = fin * 100 + prog
                PlayerMetrics(p, fin, prog, caps, score)
            }.sortedWith(
                compareByDescending<PlayerMetrics> { it.snapshot.isActive }
                    .thenByDescending { it.finished }
                    .thenByDescending { it.totalProgress }
                    .thenByDescending { it.captures }
                    .thenBy { it.snapshot.joinOrder }
                    .thenBy { it.snapshot.playerId.value }
            )

            data class RankKey(
                val isActive: Boolean,
                val finished: Int,
                val totalProgress: Int,
                val captures: Int
            )

            val standings = ArrayList<PlayerMatchStanding>(metrics.size)
            var currentRank = 1
            var prevKey: RankKey? = null
            metrics.forEachIndexed { index, m ->
                val key = RankKey(m.snapshot.isActive, m.finished, m.totalProgress, m.captures)
                if (prevKey != null && key != prevKey) {
                    currentRank = index + 1
                }
                standings += PlayerMatchStanding(
                    playerId = m.snapshot.playerId,
                    totalScore = m.compositeScore,
                    rank = currentRank
                )
                prevKey = key
            }
            return standings
        }
    }
}
