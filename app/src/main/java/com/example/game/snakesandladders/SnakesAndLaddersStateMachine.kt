package com.example.game.snakesandladders

import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId
import java.nio.ByteBuffer

/**
 * ماشین وضعیت ۱۰۰٪ قطعی و خالص Kotlin برای بازی «مار و پله» (Snakes & Ladders).
 *
 * ترتیب دقیق اعمال حرکت:
 * ۱. در صورت `tripleSixForfeitsTurn` و آوردن سومین ۶ پیاپی، نوبت بدون حرکت می‌سوزد.
 * ۲. محاسبه خانه هدف با قانون `BOUNCE_BACK` یا `EXACT_STAY`.
 * ۳. بررسی پله (صعود) یا مار (در صورت داشتن سپر در حالت چالشی، سپر مصرف و نیش مار خنثی می‌شود).
 * ۴. در صورت رسیدن به خانه ۱۰۰، پایان فوری مسابقه (`MATCH_FINISHED`) و رتبه‌بندی نهایی.
 * ۵. در حالت `PARTY_CHALLENGE`: اعمال خانه ویژه (`SHIELD`، `BONUS_ROLL`، `FREEZE_TURN` یا ورود به `AWAITING_SWAP_CHOICE`).
 * ۶. هنگام تحویل نوبت، بازیکنان یخ‌زده به‌صورت خودکار و ایمن رد می‌شوند بدون هیچ ریسک بن‌بست.
 */
class SnakesAndLaddersStateMachine(
    config: SnakesAndLaddersRulesConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val fixedDiceSequence: List<Int>? = null
) : GameSessionStateMachine<SnakesAndLaddersState, SnakesAndLaddersCommand> {

    override val gameId: String = SnakesAndLaddersConstants.GAME_ID

    private var _state: SnakesAndLaddersState
    private val appliedActionIds = LinkedHashSet<ActionId>()

    init {
        val sortedParticipants = initialParticipants
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        val participantMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>(sortedParticipants.size)
        for (p in sortedParticipants) {
            participantMap[p.playerId] = p
        }

        val players = sortedParticipants.mapIndexed { index, snap ->
            SnakesAndLaddersPlayerState(
                playerId = snap.playerId,
                displayName = snap.displayName,
                seatIndex = index,
                colorIndex = index % SnakesAndLaddersConstants.MAX_PLAYERS,
                isActive = snap.isActive
            )
        }

        val activeCount = players.count { it.isActive }
        val firstActiveSeat = players.indexOfFirst { it.isActive }.coerceAtLeast(0)
        val initialSeed = deriveLongSeed(matchSeed)
        val finishedEarly = activeCount < SnakesAndLaddersConstants.MIN_PLAYERS
        val initialStandings = computeStandings(players, winnerId = null)

        _state = SnakesAndLaddersState(
            players = players,
            activeSeatIndex = firstActiveSeat,
            phase = if (finishedEarly) SnakesAndLaddersPhase.MATCH_FINISHED else SnakesAndLaddersPhase.AWAITING_ROLL,
            standings = initialStandings,
            rankedPlayerIds = initialStandings.map { it.playerId },
            participants = participantMap,
            rulesConfig = config,
            rngSeed = initialSeed,
            rngStep = 0,
            finishReason = if (finishedEarly) SnakesAndLaddersFinishReason.INSUFFICIENT_ACTIVE_PLAYERS else null
        )
    }

    override val state: SnakesAndLaddersState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == SnakesAndLaddersPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: SnakesAndLaddersCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("SL_DUPLICATE_ACTION_IGNORED")
        }
        val outcome = when (command) {
            is SnakesAndLaddersCommand.RollDice -> handleRollDice(command)
            is SnakesAndLaddersCommand.ChooseSwapTarget -> handleChooseSwapTarget(command)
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
        val updatedPlayers = current.players.map { p ->
            if (p.playerId == playerId) p.copy(isActive = newStatus == ParticipantStatus.ACTIVE) else p
        }
        val departedIds = updatedParticipants.values
            .filter { it.status == ParticipantStatus.LEFT || it.status == ParticipantStatus.KICKED }
            .mapTo(HashSet()) { it.playerId }

        if (current.phase == SnakesAndLaddersPhase.MATCH_FINISHED) {
            _state = current.copy(players = updatedPlayers, participants = updatedParticipants)
            return GameTransitionOutcome.Applied("SL_PARTICIPANT_UPDATED_POST_MATCH")
        }

        val nonDepartedCount = updatedParticipants.size - departedIds.size
        if (nonDepartedCount < SnakesAndLaddersConstants.MIN_PLAYERS) {
            val standings = computeStandings(updatedPlayers, current.winnerPlayerId, departedIds)
            _state = current.copy(
                players = updatedPlayers,
                participants = updatedParticipants,
                phase = SnakesAndLaddersPhase.MATCH_FINISHED,
                winnerPlayerId = standings.firstOrNull()?.playerId,
                rankedPlayerIds = standings.map { it.playerId },
                standings = standings,
                finishReason = SnakesAndLaddersFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
            )
            return GameTransitionOutcome.Applied("SL_FINISHED_INSUFFICIENT_PLAYERS")
        }

        val activeCount = updatedPlayers.count { it.isActive }
        if (current.activePlayer?.playerId == playerId &&
            (isPermanentLeave || (newStatus != ParticipantStatus.ACTIVE && activeCount >= SnakesAndLaddersConstants.MIN_PLAYERS))
        ) {
            val (nextSeat, afterFreezePlayers, skippedEvents) = advanceToNextPlayableSeat(
                players = updatedPlayers,
                fromSeatIndex = current.activeSeatIndex,
                lastDiceValue = current.lastDiceValue ?: 0
            )
            val standings = computeStandings(afterFreezePlayers, winnerId = null, departedPlayerIds = departedIds)
            _state = current.copy(
                players = afterFreezePlayers,
                participants = updatedParticipants,
                activeSeatIndex = nextSeat,
                phase = SnakesAndLaddersPhase.AWAITING_ROLL,
                consecutiveSixes = 0,
                turnNumber = current.turnNumber + 1,
                lastEvent = skippedEvents.lastOrNull() ?: current.lastEvent,
                eventHistory = appendEvents(current.eventHistory, skippedEvents),
                standings = standings,
                rankedPlayerIds = standings.map { it.playerId }
            )
            return GameTransitionOutcome.Applied("SL_TURN_HANDOFF_ON_LEAVE")
        }

        _state = current.copy(players = updatedPlayers, participants = updatedParticipants)
        return GameTransitionOutcome.Applied("SL_PARTICIPANT_UPDATED")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == SnakesAndLaddersPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("SL_ALREADY_FINISHED")
        }
        val departedIds = current.participants.values
            .filter { it.status == ParticipantStatus.LEFT || it.status == ParticipantStatus.KICKED }
            .mapTo(HashSet()) { it.playerId }
        val standings = computeStandings(current.players, current.winnerPlayerId, departedIds)
        _state = current.copy(
            phase = SnakesAndLaddersPhase.MATCH_FINISHED,
            winnerPlayerId = standings.firstOrNull()?.playerId,
            rankedPlayerIds = standings.map { it.playerId },
            standings = standings,
            finishReason = SnakesAndLaddersFinishReason.EARLY_TERMINATION
        )
        return GameTransitionOutcome.Applied("SL_EARLY_TERMINATION")
    }

    private fun handleRollDice(command: SnakesAndLaddersCommand.RollDice): GameTransitionOutcome {
        val current = _state
        if (current.phase != SnakesAndLaddersPhase.AWAITING_ROLL) {
            return GameTransitionOutcome.Rejected("SL_NOT_AWAITING_ROLL")
        }
        val actor = current.activePlayer
            ?: return GameTransitionOutcome.Rejected("SL_NO_ACTIVE_PLAYER")
        if (actor.playerId != command.actorPlayerId) {
            return GameTransitionOutcome.Rejected("SL_NOT_YOUR_TURN")
        }

        val dice = rollDice(current.rngSeed, current.rngStep)
        val nextRngStep = current.rngStep + 1
        val fromPos = actor.position
        val rules = current.rulesConfig

        // 1. Triple-six forfeiture rule
        if (rules.tripleSixForfeitsTurn && dice == 6 && current.consecutiveSixes >= 2) {
            val updatedActor = actor.copy(rollCount = actor.rollCount + 1)
            val updatedPlayers = replacePlayer(current.players, updatedActor)
            val forfeitEvent = SnakesAndLaddersTurnEvent(
                actorId = actor.playerId,
                diceValue = dice,
                fromPosition = fromPos,
                landedPosition = fromPos,
                finalPosition = fromPos,
                tripleSixForfeited = true,
                extraTurnGranted = false,
                summaryFa = "${actor.displayName} سه بار پیاپی ۶ آورد و نوبتش سوخت."
            )
            val (nextSeat, afterFreezePlayers, skippedEvents) = advanceToNextPlayableSeat(
                players = updatedPlayers,
                fromSeatIndex = current.activeSeatIndex,
                lastDiceValue = dice
            )
            val allNewEvents = listOf(forfeitEvent) + skippedEvents
            val standings = computeStandings(afterFreezePlayers, winnerId = null)
            _state = current.copy(
                players = afterFreezePlayers,
                activeSeatIndex = nextSeat,
                phase = SnakesAndLaddersPhase.AWAITING_ROLL,
                consecutiveSixes = 0,
                lastDiceValue = dice,
                lastEvent = forfeitEvent,
                turnNumber = current.turnNumber + 1,
                eventHistory = appendEvents(current.eventHistory, allNewEvents),
                standings = standings,
                rankedPlayerIds = standings.map { it.playerId },
                rngStep = nextRngStep
            )
            return GameTransitionOutcome.Applied("SL_TRIPLE_SIX_FORFEITED")
        }

        // 2. Tentative target position with BOUNCE_BACK or EXACT_STAY
        val (landedPos, bouncedBack) = computeTargetPosition(
            fromPosition = fromPos,
            diceValue = dice,
            finishRule = rules.finishRule
        )

        // 3. Resolve Ladder or Snake
        var finalPos = landedPos
        var climbedLadder: Pair<Int, Int>? = null
        var bittenBySnake: Pair<Int, Int>? = null
        var blockedByShield = false
        var shields = actor.shields
        var laddersClimbed = actor.laddersClimbed
        var snakesBitten = actor.snakesBitten
        var shieldsUsed = actor.shieldsUsed
        var frozenTurns = actor.frozenTurns

        val ladderDest = SnakesAndLaddersBoard.ladderDestination(landedPos)
        val snakeDest = SnakesAndLaddersBoard.snakeDestination(landedPos)

        if (ladderDest != null) {
            finalPos = ladderDest
            climbedLadder = landedPos to ladderDest
            laddersClimbed += 1
        } else if (snakeDest != null) {
            if (rules.mode == SnakesAndLaddersMode.PARTY_CHALLENGE && shields > 0) {
                shields -= 1
                shieldsUsed += 1
                blockedByShield = true
                finalPos = landedPos
            } else {
                finalPos = snakeDest
                bittenBySnake = landedPos to snakeDest
                snakesBitten += 1
            }
        }

        // 4. Victory check at tile 100
        if (finalPos == SnakesAndLaddersConstants.BOARD_SIZE) {
            val winnerActor = actor.copy(
                position = finalPos,
                shields = shields,
                laddersClimbed = laddersClimbed,
                snakesBitten = snakesBitten,
                shieldsUsed = shieldsUsed,
                rollCount = actor.rollCount + 1
            )
            val updatedPlayers = replacePlayer(current.players, winnerActor)
            val winEvent = SnakesAndLaddersTurnEvent(
                actorId = actor.playerId,
                diceValue = dice,
                fromPosition = fromPos,
                landedPosition = landedPos,
                finalPosition = finalPos,
                climbedLadder = climbedLadder,
                bittenBySnake = bittenBySnake,
                blockedByShield = blockedByShield,
                bouncedBack = bouncedBack,
                extraTurnGranted = false,
                summaryFa = buildMoveSummaryFa(
                    name = actor.displayName,
                    dice = dice,
                    finalPos = finalPos,
                    climbedLadder = climbedLadder,
                    bittenBySnake = bittenBySnake,
                    blockedByShield = blockedByShield,
                    specialTile = null,
                    bouncedBack = bouncedBack,
                    won = true
                )
            )
            val standings = computeStandings(updatedPlayers, winnerId = actor.playerId, departedPlayerIds = departedIds(current))
            _state = current.copy(
                players = updatedPlayers,
                phase = SnakesAndLaddersPhase.MATCH_FINISHED,
                consecutiveSixes = 0,
                lastDiceValue = dice,
                lastEvent = winEvent,
                turnNumber = current.turnNumber + 1,
                eventHistory = appendEvents(current.eventHistory, listOf(winEvent)),
                winnerPlayerId = actor.playerId,
                rankedPlayerIds = standings.map { it.playerId },
                standings = standings,
                rngStep = nextRngStep,
                finishReason = SnakesAndLaddersFinishReason.REACHED_GOAL
            )
            return GameTransitionOutcome.Applied("SL_MATCH_FINISHED")
        }

        // 5. Special tile resolution (PARTY_CHALLENGE only)
        val rolledSix = dice == 6
        val extraTurnFromSix = rules.extraTurnOnSix && rolledSix
        val activeSpecial = if (climbedLadder == null && bittenBySnake == null && !bouncedBack && finalPos != fromPos) {
            SnakesAndLaddersBoard.specialTileAt(finalPos, rules.mode)
        } else {
            null
        }
        var grantsBonusRollFromTile = false
        var entersSwapChoice = false

        when (activeSpecial) {
            SnakesAndLaddersSpecialTile.SHIELD -> {
                shields = (shields + 1).coerceAtMost(SnakesAndLaddersConstants.MAX_SHIELDS_PER_PLAYER)
            }
            SnakesAndLaddersSpecialTile.BONUS_ROLL -> {
                grantsBonusRollFromTile = true
            }
            SnakesAndLaddersSpecialTile.FREEZE_TURN -> {
                // Rolling 6 + landing on FREEZE_TURN forfeits the bonus roll cleanly once instead of double-penalizing.
                if (!extraTurnFromSix && current.players.count { it.isActive } > 1) {
                    frozenTurns += 1
                }
            }
            SnakesAndLaddersSpecialTile.SWAP_CHOICE -> {
                val hasDistinctOpponent = current.players.any {
                    it.isActive && it.playerId != actor.playerId && it.position != finalPos
                }
                if (hasDistinctOpponent) {
                    entersSwapChoice = true
                }
            }
            null -> Unit
        }

        val updatedActor = actor.copy(
            position = finalPos,
            shields = shields,
            frozenTurns = frozenTurns,
            laddersClimbed = laddersClimbed,
            snakesBitten = snakesBitten,
            shieldsUsed = shieldsUsed,
            rollCount = actor.rollCount + 1
        )
        val updatedPlayers = replacePlayer(current.players, updatedActor)
        val nextConsecutiveSixes = if (rolledSix) current.consecutiveSixes + 1 else 0
        val extraTurnGranted = !entersSwapChoice && activeSpecial != SnakesAndLaddersSpecialTile.FREEZE_TURN &&
            (extraTurnFromSix || grantsBonusRollFromTile)

        val event = SnakesAndLaddersTurnEvent(
            actorId = actor.playerId,
            diceValue = dice,
            fromPosition = fromPos,
            landedPosition = landedPos,
            finalPosition = finalPos,
            climbedLadder = climbedLadder,
            bittenBySnake = bittenBySnake,
            blockedByShield = blockedByShield,
            triggeredSpecial = activeSpecial,
            bouncedBack = bouncedBack,
            extraTurnGranted = extraTurnGranted,
            summaryFa = buildMoveSummaryFa(
                name = actor.displayName,
                dice = dice,
                finalPos = finalPos,
                climbedLadder = climbedLadder,
                bittenBySnake = bittenBySnake,
                blockedByShield = blockedByShield,
                specialTile = activeSpecial,
                bouncedBack = bouncedBack,
                won = false
            )
        )

        if (entersSwapChoice) {
            val standings = computeStandings(updatedPlayers, winnerId = null)
            _state = current.copy(
                players = updatedPlayers,
                phase = SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE,
                consecutiveSixes = nextConsecutiveSixes,
                lastDiceValue = dice,
                lastEvent = event,
                eventHistory = appendEvents(current.eventHistory, listOf(event)),
                standings = standings,
                rankedPlayerIds = standings.map { it.playerId },
                rngStep = nextRngStep
            )
            return GameTransitionOutcome.Applied("SL_AWAITING_SWAP_CHOICE")
        }

        val (nextSeat, afterFreezePlayers, skippedEvents) = if (extraTurnGranted) {
            Triple(current.activeSeatIndex, updatedPlayers, emptyList())
        } else {
            advanceToNextPlayableSeat(
                players = updatedPlayers,
                fromSeatIndex = current.activeSeatIndex,
                lastDiceValue = dice
            )
        }
        val standings = computeStandings(afterFreezePlayers, winnerId = null)
        _state = current.copy(
            players = afterFreezePlayers,
            activeSeatIndex = nextSeat,
            phase = SnakesAndLaddersPhase.AWAITING_ROLL,
            consecutiveSixes = if (extraTurnGranted) nextConsecutiveSixes else 0,
            lastDiceValue = dice,
            lastEvent = event,
            turnNumber = if (extraTurnGranted) current.turnNumber else current.turnNumber + 1,
            eventHistory = appendEvents(current.eventHistory, listOf(event) + skippedEvents),
            standings = standings,
            rankedPlayerIds = standings.map { it.playerId },
            rngStep = nextRngStep
        )
        return GameTransitionOutcome.Applied("SL_DICE_ROLLED")
    }

    private fun handleChooseSwapTarget(command: SnakesAndLaddersCommand.ChooseSwapTarget): GameTransitionOutcome {
        val current = _state
        if (current.phase != SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE) {
            return GameTransitionOutcome.Rejected("SL_NOT_AWAITING_SWAP_CHOICE")
        }
        val actor = current.activePlayer
            ?: return GameTransitionOutcome.Rejected("SL_NO_ACTIVE_PLAYER")
        if (actor.playerId != command.actorPlayerId) {
            return GameTransitionOutcome.Rejected("SL_NOT_YOUR_TURN")
        }

        val targetRawId = command.targetPlayerId
        var updatedPlayers = current.players
        var swappedWithId: String? = null
        val summaryFa: String

        if (targetRawId == null) {
            summaryFa = "${actor.displayName} از جابه‌جایی صرف‌نظر کرد."
        } else {
            val targetId = PlayerId(targetRawId)
            if (targetId == actor.playerId) {
                return GameTransitionOutcome.Rejected("SL_CANNOT_SWAP_WITH_SELF")
            }
            val target = current.players.firstOrNull { it.playerId == targetId && it.isActive }
                ?: return GameTransitionOutcome.Rejected("SL_INVALID_SWAP_TARGET")

            val actorAfterSwap = actor.copy(
                position = target.position,
                swapsMade = actor.swapsMade + 1
            )
            val targetAfterSwap = target.copy(position = actor.position)
            updatedPlayers = current.players.map { p ->
                when (p.playerId) {
                    actor.playerId -> actorAfterSwap
                    target.playerId -> targetAfterSwap
                    else -> p
                }
            }
            swappedWithId = target.playerId.value
            summaryFa = "${actor.displayName} جای خود را با ${target.displayName} عوض کرد (${PersianDigits.format(target.position)})."
        }

        val extraTurnGranted = current.rulesConfig.extraTurnOnSix && current.lastDiceValue == 6
        val swapEvent = SnakesAndLaddersTurnEvent(
            actorId = actor.playerId,
            diceValue = current.lastDiceValue ?: 0,
            fromPosition = actor.position,
            landedPosition = actor.position,
            finalPosition = updatedPlayers.first { it.playerId == actor.playerId }.position,
            triggeredSpecial = SnakesAndLaddersSpecialTile.SWAP_CHOICE,
            swappedWithPlayerId = swappedWithId,
            extraTurnGranted = extraTurnGranted,
            summaryFa = summaryFa
        )

        val (nextSeat, afterFreezePlayers, skippedEvents) = if (extraTurnGranted) {
            Triple(current.activeSeatIndex, updatedPlayers, emptyList())
        } else {
            advanceToNextPlayableSeat(
                players = updatedPlayers,
                fromSeatIndex = current.activeSeatIndex,
                lastDiceValue = current.lastDiceValue ?: 0
            )
        }
        val standings = computeStandings(afterFreezePlayers, winnerId = null)
        _state = current.copy(
            players = afterFreezePlayers,
            activeSeatIndex = nextSeat,
            phase = SnakesAndLaddersPhase.AWAITING_ROLL,
            consecutiveSixes = if (extraTurnGranted) current.consecutiveSixes else 0,
            lastEvent = swapEvent,
            turnNumber = if (extraTurnGranted) current.turnNumber else current.turnNumber + 1,
            eventHistory = appendEvents(current.eventHistory, listOf(swapEvent) + skippedEvents),
            standings = standings,
            rankedPlayerIds = standings.map { it.playerId }
        )
        return GameTransitionOutcome.Applied(if (swappedWithId != null) "SL_SWAP_APPLIED" else "SL_SWAP_SKIPPED")
    }

    private fun rollDice(seed: Long, step: Int): Int {
        val fixed = fixedDiceSequence
        if (fixed != null && step < fixed.size) {
            return fixed[step].coerceIn(
                SnakesAndLaddersConstants.MIN_DICE,
                SnakesAndLaddersConstants.MAX_DICE
            )
        }
        val mixed = splitMix64(seed + (step.toLong() + 1L) * -7046029254386353131L)
        val nonNegative = mixed and Long.MAX_VALUE
        return ((nonNegative % 6L).toInt()) + 1
    }

    private fun advanceToNextPlayableSeat(
        players: List<SnakesAndLaddersPlayerState>,
        fromSeatIndex: Int,
        lastDiceValue: Int
    ): Triple<Int, List<SnakesAndLaddersPlayerState>, List<SnakesAndLaddersTurnEvent>> {
        val count = players.size
        if (count == 0) return Triple(0, players, emptyList())

        val mutablePlayers = players.toMutableList()
        val skippedEvents = mutableListOf<SnakesAndLaddersTurnEvent>()
        var cursor = (fromSeatIndex + 1) % count
        val maxChecks = count * 3

        repeat(maxChecks) {
            val candidate = mutablePlayers[cursor]
            if (!candidate.isActive) {
                cursor = (cursor + 1) % count
                return@repeat
            }
            if (candidate.frozenTurns > 0) {
                mutablePlayers[cursor] = candidate.copy(frozenTurns = candidate.frozenTurns - 1)
                skippedEvents += SnakesAndLaddersTurnEvent(
                    actorId = candidate.playerId,
                    diceValue = lastDiceValue,
                    fromPosition = candidate.position,
                    landedPosition = candidate.position,
                    finalPosition = candidate.position,
                    triggeredSpecial = SnakesAndLaddersSpecialTile.FREEZE_TURN,
                    skippedFrozenTurn = true,
                    summaryFa = "نوبت ${candidate.displayName} به‌دلیل توقف یک‌نوبته رد شد."
                )
                cursor = (cursor + 1) % count
                return@repeat
            }
            return Triple(cursor, mutablePlayers, skippedEvents)
        }

        // Deadlock safeguard: if every active player somehow had frozenTurns, clear one and grant turn
        val fallbackSeat = mutablePlayers.indexOfFirst { it.isActive }.coerceAtLeast(0)
        val fallback = mutablePlayers[fallbackSeat]
        if (fallback.frozenTurns > 0) {
            mutablePlayers[fallbackSeat] = fallback.copy(frozenTurns = 0)
        }
        return Triple(fallbackSeat, mutablePlayers, skippedEvents)
    }

    private fun replacePlayer(
        players: List<SnakesAndLaddersPlayerState>,
        updated: SnakesAndLaddersPlayerState
    ): List<SnakesAndLaddersPlayerState> =
        players.map { if (it.playerId == updated.playerId) updated else it }

    private fun appendEvents(
        existing: List<SnakesAndLaddersTurnEvent>,
        added: List<SnakesAndLaddersTurnEvent>
    ): List<SnakesAndLaddersTurnEvent> {
        val combined = existing + added
        return if (combined.size > SnakesAndLaddersConstants.MAX_EVENT_HISTORY) {
            combined.takeLast(SnakesAndLaddersConstants.MAX_EVENT_HISTORY)
        } else {
            combined
        }
    }

    private fun buildMoveSummaryFa(
        name: String,
        dice: Int,
        finalPos: Int,
        climbedLadder: Pair<Int, Int>?,
        bittenBySnake: Pair<Int, Int>?,
        blockedByShield: Boolean,
        specialTile: SnakesAndLaddersSpecialTile?,
        bouncedBack: Boolean,
        won: Boolean
    ): String {
        val diceFa = PersianDigits.format(dice)
        val finalFa = PersianDigits.format(finalPos)
        return when {
            won -> "$name با تاس $diceFa به خانه ۱۰۰ رسید و برنده شد!"
            climbedLadder != null -> "$name تاس $diceFa آورد و از پله ${PersianDigits.format(climbedLadder.first)} به ${PersianDigits.format(climbedLadder.second)} صعود کرد."
            blockedByShield -> "$name با سپر ضد مار، نیش مار در خانه $finalFa را مهار کرد!"
            bittenBySnake != null -> "$name در خانه ${PersianDigits.format(bittenBySnake.first)} نیش مار خورد و به ${PersianDigits.format(bittenBySnake.second)} برگشت."
            bouncedBack -> "$name تاس $diceFa آورد و از ۱۰۰ به خانه $finalFa برگشت."
            specialTile == SnakesAndLaddersSpecialTile.SHIELD -> "$name به خانه $finalFa رفت و یک سپر ضد مار گرفت."
            specialTile == SnakesAndLaddersSpecialTile.BONUS_ROLL -> "$name به خانه $finalFa رفت و یک تاس جایزه گرفت!"
            specialTile == SnakesAndLaddersSpecialTile.SWAP_CHOICE -> "$name به خانه جابه‌جایی تاکتیکی ($finalFa) رسید."
            specialTile == SnakesAndLaddersSpecialTile.FREEZE_TURN -> "$name در خانه $finalFa متوقف شد و نوبت بعدی را از دست می‌دهد."
            else -> "$name تاس $diceFa آورد و به خانه $finalFa رفت."
        }
    }

    companion object {
        /**
         * محاسبه قطعی خانه مقصد برای `BOUNCE_BACK` و `EXACT_STAY`.
         * بازگشت: `(targetTile, didBounceBack)`.
         */
        fun computeTargetPosition(
            fromPosition: Int,
            diceValue: Int,
            finishRule: SnakesAndLaddersFinishRule
        ): Pair<Int, Boolean> {
            val rawTarget = fromPosition + diceValue
            if (rawTarget <= SnakesAndLaddersConstants.BOARD_SIZE) {
                return rawTarget to false
            }
            return when (finishRule) {
                SnakesAndLaddersFinishRule.BOUNCE_BACK -> {
                    val overshoot = rawTarget - SnakesAndLaddersConstants.BOARD_SIZE
                    val bounced = (SnakesAndLaddersConstants.BOARD_SIZE - overshoot).coerceAtLeast(1)
                    bounced to true
                }
                SnakesAndLaddersFinishRule.EXACT_STAY -> {
                    fromPosition to false
                }
            }
        }

        private fun departedIds(state: SnakesAndLaddersState): Set<PlayerId> =
            state.participants.values
                .filter { it.status == ParticipantStatus.LEFT || it.status == ParticipantStatus.KICKED }
                .mapTo(HashSet()) { it.playerId }

        fun computeStandings(
            players: List<SnakesAndLaddersPlayerState>,
            winnerId: PlayerId?,
            departedPlayerIds: Set<PlayerId> = emptySet()
        ): List<PlayerMatchStanding> {
            val sorted = players.sortedWith(
                compareByDescending<SnakesAndLaddersPlayerState> { it.playerId == winnerId }
                    .thenBy { it.playerId in departedPlayerIds }
                    .thenByDescending { it.position }
                    .thenByDescending { it.laddersClimbed }
                    .thenBy { it.seatIndex }
            )
            var currentRank = 1
            var prevKey: Triple<Boolean, Boolean, Pair<Int, Int>>? = null
            return sorted.mapIndexed { index, p ->
                val key = Triple(
                    p.playerId == winnerId,
                    p.playerId in departedPlayerIds,
                    p.position to p.laddersClimbed
                )
                if (prevKey != null && key != prevKey) {
                    currentRank = index + 1
                }
                prevKey = key
                PlayerMatchStanding(
                    playerId = p.playerId,
                    rank = currentRank,
                    totalScore = p.position
                )
            }
        }

        fun deriveLongSeed(matchSeed: ByteArray): Long {
            if (matchSeed.isEmpty()) return 0x5EED_41A0_0000_0001L
            val padded = ByteArray(8)
            val copyLen = minOf(8, matchSeed.size)
            System.arraycopy(matchSeed, 0, padded, 0, copyLen)
            var result = ByteBuffer.wrap(padded).long
            for (i in 8 until matchSeed.size) {
                result = result * 31L + (matchSeed[i].toLong() and 0xFFL)
            }
            return result
        }

        private fun splitMix64(x: Long): Long {
            var z = x + -7046029254386353131L
            z = (z xor (z ushr 30)) * -4658895280553007687L
            z = (z xor (z ushr 27)) * -7723592293110705685L
            return z xor (z ushr 31)
        }
    }
}
