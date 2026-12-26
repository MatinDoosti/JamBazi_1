package com.example.game.golyapooch

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId
import java.nio.ByteBuffer
import kotlin.random.Random

/**
 * ماشین وضعیت قطعی و امن بازی #۲۲: «گل یا پوچ» (Gol ya Pooch).
 */
class GolYaPoochStateMachine(
    config: GolYaPoochRulesConfig = GolYaPoochRulesConfig(),
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    matchId: String = "gol-ya-pooch-match"
) : GameSessionStateMachine<GolYaPoochMatchState, GolYaPoochCommand> {

    private val seedLong: Long = if (matchSeed.size >= 8) {
        ByteBuffer.wrap(matchSeed).long
    } else {
        matchSeed.fold(47L) { acc, b -> acc * 31L + (b.toInt() and 0xFF) }
    }

    private var internalState: GolYaPoochMatchState = createInitialState(
        matchId = matchId,
        config = config,
        participants = initialParticipants,
        seedLong = seedLong
    )

    override val gameId: String = GolYaPoochConstants.GAME_ID

    override val state: GolYaPoochMatchState
        get() = internalState

    override val isMatchFinished: Boolean
        get() = internalState.phase == GolYaPoochPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = internalState.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: GolYaPoochCommand
    ): GameTransitionOutcome {
        val actor = resolveActorFromActionId(actionId, context)
            ?: return GameTransitionOutcome.Rejected("فرستنده فرمان مشخص نیست.")
        return applyCommandForActor(actor, command)
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? = null

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = internalState
        if (current.phase == GolYaPoochPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied(summary = "already_finished")
        }
        val scoreA = current.scoreForTeam(GolYaPoochTeam.TEAM_A)
        val scoreB = current.scoreForTeam(GolYaPoochTeam.TEAM_B)
        val winnerTeam = when {
            scoreA > scoreB -> GolYaPoochTeam.TEAM_A
            scoreB > scoreA -> GolYaPoochTeam.TEAM_B
            else -> current.hidingTeam
        }
        val winners = current.seatOrder.filter { current.teamByPlayerId[it] == winnerTeam }.toSet()
        val draft = current.copy(
            phase = GolYaPoochPhase.MATCH_FINISHED,
            winnerTeam = winnerTeam,
            winnerPlayerIds = winners,
            sequenceNumber = current.sequenceNumber + 1L
        )
        internalState = draft.copy(standings = GolYaPoochRulesEngine.computeStandings(draft))
        return GameTransitionOutcome.Applied(summary = "early_termination")
    }

    private fun resolveActorFromActionId(actionId: ActionId, context: GameSessionContext): PlayerId? {
        val raw = actionId.value
        val marker = "-actor:"
        val idx = raw.lastIndexOf(marker)
        if (idx >= 0) {
            val tail = raw.substring(idx + marker.length)
            val idStr = tail.substringBefore('|').trim()
            if (idStr.isNotEmpty()) {
                val candidate = PlayerId(idStr)
                if (internalState.isParticipant(candidate) || candidate in context.participants) {
                    return candidate
                }
            }
        }
        return context.humanHostPlayerId ?: internalState.seatOrder.firstOrNull()
    }

    fun applyCommandForActor(
        actorPlayerId: PlayerId,
        command: GolYaPoochCommand
    ): GameTransitionOutcome {
        val current = internalState
        if (!current.isParticipant(actorPlayerId)) {
            return GameTransitionOutcome.Rejected("شما عضو این مسابقه «گل یا پوچ» نیستید.")
        }
        val nextLogicalMs = maxOf(current.lastEventLogicalMs + 1L, command.nowLogicalMs)

        return when (command) {
            is GolYaPoochCommand.HideGol -> handleHideGol(current, actorPlayerId, command.handIndex, nextLogicalMs)
            is GolYaPoochCommand.GuessGol -> handleGuessGol(current, actorPlayerId, command.handIndex, command.useTakZarb, nextLogicalMs)
            is GolYaPoochCommand.EliminatePooch -> handleEliminatePooch(current, actorPlayerId, command.handIndex, nextLogicalMs)
            is GolYaPoochCommand.NextRound -> handleNextRound(current, nextLogicalMs)
            is GolYaPoochCommand.SelectVariant -> handleSelectVariant(current, command.variant, command.teamSize, nextLogicalMs)
        }
    }

    private fun handleHideGol(
        current: GolYaPoochMatchState,
        actorPlayerId: PlayerId,
        handIndex: Int,
        logicalMs: Long
    ): GameTransitionOutcome {
        val err = GolYaPoochRulesEngine.validateHide(current, actorPlayerId, handIndex)
        if (err != null) return GameTransitionOutcome.Rejected(err)

        internalState = current.copy(
            phase = GolYaPoochPhase.GUESSING,
            hiddenGolHandIndex = handIndex,
            eliminatedHandIndices = emptySet(),
            lastReveal = null,
            sequenceNumber = current.sequenceNumber + 1L,
            lastEventLogicalMs = logicalMs
        )
        return GameTransitionOutcome.Applied(summary = "gol_hidden")
    }

    private fun handleGuessGol(
        current: GolYaPoochMatchState,
        actorPlayerId: PlayerId,
        handIndex: Int,
        useTakZarb: Boolean,
        logicalMs: Long
    ): GameTransitionOutcome {
        val err = GolYaPoochRulesEngine.validateDirectGuess(current, actorPlayerId, handIndex, useTakZarb)
        if (err != null) return GameTransitionOutcome.Rejected(err)

        val actualGol = current.hiddenGolHandIndex ?: return GameTransitionOutcome.Rejected("گُل هنوز پنهان نشده است.")
        val res = GolYaPoochRulesEngine.resolveDirectGuess(current, handIndex, useTakZarb)

        val entry = GolYaPoochGuessHistoryEntry(
            roundNumber = current.roundNumber,
            hiderPlayerId = current.hiderPlayerId,
            guesserPlayerId = actorPlayerId,
            hidingTeam = current.hidingTeam,
            actualGolHandIndex = actualGol,
            guessedHandIndex = handIndex,
            totalHands = current.hidingHands.size,
            wasCorrect = res.outcomeKind == GolYaPoochRoundOutcomeKind.GUESSER_FOUND_GOL,
            wasTakZarb = useTakZarb && current.canUseTakZarb(current.guessingTeam),
            wasPoochKoni = false
        )
        val newHistory = (current.history + entry).takeLast(GolYaPoochConstants.MAX_HISTORY_ENTRIES)

        val winnerTeam = res.winnerTeam
        val winners = if (winnerTeam != null) {
            current.seatOrder.filter { current.teamByPlayerId[it] == winnerTeam }.toSet()
        } else {
            emptySet()
        }
        val nextPhase = if (winnerTeam != null) GolYaPoochPhase.MATCH_FINISHED else GolYaPoochPhase.REVEAL

        val revealSummary = GolYaPoochRevealSummary(
            selectedHandIndex = handIndex,
            actualGolHandIndex = actualGol,
            outcomeKind = res.outcomeKind,
            scoringTeam = res.scoringTeam,
            pointsAwarded = res.pointsAwarded,
            wasTakZarb = entry.wasTakZarb,
            swappedRolesAfterReveal = winnerTeam == null && res.swappedRolesNextRound,
            messageFa = res.messageFa,
            messageEn = res.messageEn,
            isShahGolBlocked = res.isShahGolBlocked
        )

        val updatedHands = current.hidingHands.map { h ->
            h.copy(revealedContainsGol = h.handIndex == actualGol)
        }

        val draft = current.copy(
            phase = nextPhase,
            scoreByTeam = res.updatedScoreByTeam,
            takZarbAvailableByTeam = res.updatedTakZarbByTeam,
            hidingHands = updatedHands,
            lastReveal = revealSummary,
            history = newHistory,
            winnerTeam = winnerTeam,
            winnerPlayerIds = winners,
            sequenceNumber = current.sequenceNumber + 1L,
            lastEventLogicalMs = logicalMs
        )
        internalState = draft.copy(standings = GolYaPoochRulesEngine.computeStandings(draft))
        return GameTransitionOutcome.Applied(summary = "gol_guessed:${res.outcomeKind.name}")
    }

    private fun handleEliminatePooch(
        current: GolYaPoochMatchState,
        actorPlayerId: PlayerId,
        handIndex: Int,
        logicalMs: Long
    ): GameTransitionOutcome {
        val err = GolYaPoochRulesEngine.validatePoochElimination(current, actorPlayerId, handIndex)
        if (err != null) return GameTransitionOutcome.Rejected(err)

        val actualGol = current.hiddenGolHandIndex ?: return GameTransitionOutcome.Rejected("گُل هنوز پنهان نشده است.")
        val res = GolYaPoochRulesEngine.resolvePoochElimination(current, handIndex)

        if (!res.hitGolByMistake) {
            val updatedHands = current.hidingHands.map { h ->
                if (h.handIndex == handIndex) h.copy(isEliminated = true, revealedContainsGol = false) else h
            }
            val revealSummary = GolYaPoochRevealSummary(
                selectedHandIndex = handIndex,
                actualGolHandIndex = actualGol,
                outcomeKind = res.outcomeKind,
                scoringTeam = null,
                pointsAwarded = 0,
                wasTakZarb = false,
                swappedRolesAfterReveal = false,
                messageFa = res.messageFa,
                messageEn = res.messageEn,
                isShahGolBlocked = false
            )
            internalState = current.copy(
                hidingHands = updatedHands,
                eliminatedHandIndices = res.updatedEliminatedHands,
                lastReveal = revealSummary,
                sequenceNumber = current.sequenceNumber + 1L,
                lastEventLogicalMs = logicalMs
            )
            return GameTransitionOutcome.Applied(summary = "pooch_eliminated")
        }

        // اشتباه در پوچ‌کنی → دست دارای گُل لو می‌رود و راند به پایان می‌رسد.
        val entry = GolYaPoochGuessHistoryEntry(
            roundNumber = current.roundNumber,
            hiderPlayerId = current.hiderPlayerId,
            guesserPlayerId = actorPlayerId,
            hidingTeam = current.hidingTeam,
            actualGolHandIndex = actualGol,
            guessedHandIndex = handIndex,
            totalHands = current.hidingHands.size,
            wasCorrect = false,
            wasTakZarb = false,
            wasPoochKoni = true
        )
        val newHistory = (current.history + entry).takeLast(GolYaPoochConstants.MAX_HISTORY_ENTRIES)
        val updatedHands = current.hidingHands.map { h ->
            h.copy(revealedContainsGol = h.handIndex == actualGol)
        }
        val revealSummary = GolYaPoochRevealSummary(
            selectedHandIndex = handIndex,
            actualGolHandIndex = actualGol,
            outcomeKind = res.outcomeKind,
            scoringTeam = res.scoringTeam,
            pointsAwarded = res.pointsAwarded,
            wasTakZarb = false,
            swappedRolesAfterReveal = false,
            messageFa = res.messageFa,
            messageEn = res.messageEn,
            isShahGolBlocked = res.isShahGolBlocked
        )
        val draft = current.copy(
            phase = GolYaPoochPhase.REVEAL,
            scoreByTeam = res.updatedScoreByTeam,
            hidingHands = updatedHands,
            lastReveal = revealSummary,
            history = newHistory,
            sequenceNumber = current.sequenceNumber + 1L,
            lastEventLogicalMs = logicalMs
        )
        internalState = draft.copy(standings = GolYaPoochRulesEngine.computeStandings(draft))
        return GameTransitionOutcome.Applied(summary = "pooch_hit_gol:${res.outcomeKind.name}")
    }

    private fun handleNextRound(
        current: GolYaPoochMatchState,
        logicalMs: Long
    ): GameTransitionOutcome {
        if (current.phase != GolYaPoochPhase.REVEAL) {
            return GameTransitionOutcome.Rejected("ابتدا باید نتیجه راند فعلی مشخص شود.")
        }
        val shouldSwap = current.lastReveal?.swappedRolesAfterReveal ?: !current.config.variant.isTeamMode
        val nextHidingTeam = if (shouldSwap) current.hidingTeam.opposite() else current.hidingTeam
        val nextGuessingTeam = nextHidingTeam.opposite()
        val nextHidingMembers = current.participants.filter { current.teamByPlayerId[it.playerId] == nextHidingTeam }
        val nextGuessingMembers = current.participants.filter { current.teamByPlayerId[it.playerId] == nextGuessingTeam }

        val nextHider = nextHidingMembers.getOrNull(current.roundNumber % nextHidingMembers.size.coerceAtLeast(1))?.playerId
            ?: current.guesserPlayerId
        val nextGuesser = nextGuessingMembers.getOrNull(current.roundNumber % nextGuessingMembers.size.coerceAtLeast(1))?.playerId
            ?: current.hiderPlayerId

        val nextHands = GolYaPoochRulesEngine.buildHidingHands(
            participants = current.participants,
            teamByPlayerId = current.teamByPlayerId,
            hidingTeam = nextHidingTeam
        )

        val draft = current.copy(
            phase = GolYaPoochPhase.HIDING,
            roundNumber = current.roundNumber + 1,
            hidingTeam = nextHidingTeam,
            guessingTeam = nextGuessingTeam,
            hiderPlayerId = nextHider,
            guesserPlayerId = nextGuesser,
            hidingHands = nextHands,
            eliminatedHandIndices = emptySet(),
            hiddenGolHandIndex = null,
            lastReveal = null,
            sequenceNumber = current.sequenceNumber + 1L,
            lastEventLogicalMs = logicalMs
        )
        internalState = draft.copy(standings = GolYaPoochRulesEngine.computeStandings(draft))
        return GameTransitionOutcome.Applied(summary = "next_round:${draft.roundNumber}")
    }

    private fun handleSelectVariant(
        current: GolYaPoochMatchState,
        variant: GolYaPoochVariant,
        teamSize: Int,
        logicalMs: Long
    ): GameTransitionOutcome {
        if (current.phase != GolYaPoochPhase.HIDING || current.roundNumber > 1 || current.history.isNotEmpty()) {
            return GameTransitionOutcome.Rejected("تغییر گونه بازی فقط در شروع مسابقه مجاز است.")
        }
        val newConfig = GolYaPoochRulesConfig(variant = variant, teamSize = if (teamSize >= 3) 3 else 2)
        val validation = newConfig.validate(current.participants.size)
        if (validation is com.example.core.gameapi.ConfigValidationResult.Invalid) {
            return GameTransitionOutcome.Rejected(validation.errorsFa.firstOrNull() ?: "تعداد بازیکنان با این گونه همخوانی ندارد.")
        }
        val takZarbMap = mapOf(
            GolYaPoochTeam.TEAM_A to variant.hasTakZarb,
            GolYaPoochTeam.TEAM_B to variant.hasTakZarb
        )
        val draft = current.copy(
            config = newConfig,
            takZarbAvailableByTeam = takZarbMap,
            sequenceNumber = current.sequenceNumber + 1L,
            lastEventLogicalMs = logicalMs
        )
        internalState = draft.copy(standings = GolYaPoochRulesEngine.computeStandings(draft))
        return GameTransitionOutcome.Applied(summary = "variant:${variant.wireCode}")
    }

    companion object {
        internal fun createInitialState(
            matchId: String,
            config: GolYaPoochRulesConfig,
            participants: List<GameParticipantSnapshot>,
            seedLong: Long
        ): GolYaPoochMatchState {
            require(participants.size >= 2) { "Gol ya Pooch requires at least 2 participants." }
            val orderedParticipants = participants.sortedWith(compareBy<GameParticipantSnapshot> { it.joinOrder }.thenBy { it.playerId.value })
            val seatOrder = orderedParticipants.map { it.playerId }

            val effectiveVariant = when {
                config.variant.isTeamMode && seatOrder.size in listOf(4, 6) -> config.variant
                config.variant.isTeamMode && seatOrder.size == 2 -> GolYaPoochVariant.PRO_DUEL_7
                !config.variant.isTeamMode && seatOrder.size >= 4 -> GolYaPoochVariant.IRANIAN_TEAM_PARTY
                else -> config.variant
            }
            val effectiveTeamSize = if (effectiveVariant.isTeamMode) (seatOrder.size / 2).coerceIn(2, 3) else 1
            val effectiveConfig = config.copy(variant = effectiveVariant, teamSize = effectiveTeamSize)

            val teamByPlayer = LinkedHashMap<PlayerId, GolYaPoochTeam>()
            seatOrder.forEachIndexed { idx, pid ->
                teamByPlayer[pid] = if (idx % 2 == 0) GolYaPoochTeam.TEAM_A else GolYaPoochTeam.TEAM_B
            }

            val rng = Random(seedLong)
            val startingTeam = if (rng.nextBoolean()) GolYaPoochTeam.TEAM_A else GolYaPoochTeam.TEAM_B
            val guessingTeam = startingTeam.opposite()
            val hiderId = orderedParticipants.first { teamByPlayer[it.playerId] == startingTeam }.playerId
            val guesserId = orderedParticipants.first { teamByPlayer[it.playerId] == guessingTeam }.playerId

            val initialHands = GolYaPoochRulesEngine.buildHidingHands(
                participants = orderedParticipants,
                teamByPlayerId = teamByPlayer,
                hidingTeam = startingTeam
            )
            val initialScores = mapOf(
                GolYaPoochTeam.TEAM_A to 0,
                GolYaPoochTeam.TEAM_B to 0
            )
            val initialTakZarb = mapOf(
                GolYaPoochTeam.TEAM_A to effectiveVariant.hasTakZarb,
                GolYaPoochTeam.TEAM_B to effectiveVariant.hasTakZarb
            )

            val draft = GolYaPoochMatchState(
                matchId = matchId,
                config = effectiveConfig,
                participants = orderedParticipants,
                seatOrder = seatOrder,
                teamByPlayerId = teamByPlayer,
                phase = GolYaPoochPhase.HIDING,
                roundNumber = 1,
                sequenceNumber = 0L,
                hidingTeam = startingTeam,
                guessingTeam = guessingTeam,
                hiderPlayerId = hiderId,
                guesserPlayerId = guesserId,
                scoreByTeam = initialScores,
                takZarbAvailableByTeam = initialTakZarb,
                hidingHands = initialHands,
                eliminatedHandIndices = emptySet(),
                hiddenGolHandIndex = null,
                lastReveal = null,
                history = emptyList(),
                winnerTeam = null,
                winnerPlayerIds = emptySet(),
                standings = emptyList(),
                lastEventLogicalMs = 0L
            )
            return draft.copy(standings = GolYaPoochRulesEngine.computeStandings(draft))
        }
    }
}
