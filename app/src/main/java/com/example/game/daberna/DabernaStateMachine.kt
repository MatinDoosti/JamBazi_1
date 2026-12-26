package com.example.game.daberna

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * ماشین وضعیت قطعی بازی «دبرنا» منطبق بر قرارداد `GameSessionStateMachine`.
 */
class DabernaStateMachine(
    private val config: DabernaRulesConfig = DabernaRulesConfig(),
    private val initialParticipants: List<GameParticipantSnapshot>,
    private val matchSeed: ByteArray,
    private val matchId: String = "daberna"
) : GameSessionStateMachine<DabernaMatchState, DabernaCommand> {

    private var internalState: DabernaMatchState = DabernaRulesEngine.createInitialState(
        config = config,
        participants = initialParticipants,
        matchSeed = matchSeed,
        matchId = matchId
    )

    override val gameId: String = DabernaConstants.GAME_ID

    override val state: DabernaMatchState
        get() = internalState

    override val isMatchFinished: Boolean
        get() = internalState.phase == DabernaPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = internalState.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: DabernaCommand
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
        if (current.phase == DabernaPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied(summary = "already_finished")
        }
        val topWinner = current.players.maxByOrNull { it.score }?.playerId
        internalState = current.copy(
            phase = DabernaPhase.MATCH_FINISHED,
            winnerPlayerId = topWinner,
            standings = DabernaRulesEngine.buildStandings(current.players, topWinner),
            lastActionEventFa = "مسابقه زودتر از موعد به پایان رسید.",
            sequenceNumber = current.sequenceNumber + 1L
        )
        return GameTransitionOutcome.Applied(summary = "early_termination")
    }

    fun applyCommandForActor(
        actorPlayerId: PlayerId,
        command: DabernaCommand
    ): GameTransitionOutcome {
        val current = internalState
        val logicalMs = maxOf(current.lastEventLogicalMs + 1L, command.nowLogicalMs)
        val result = when (command) {
            is DabernaCommand.DrawNextTile ->
                DabernaRulesEngine.drawNextTile(current, logicalMs)
            is DabernaCommand.MarkCell ->
                DabernaRulesEngine.markCell(
                    state = current,
                    actorPlayerId = actorPlayerId,
                    cardIndex = command.cardIndex,
                    row = command.row,
                    col = command.col,
                    logicalMs = logicalMs
                )
            is DabernaCommand.ClaimPrize ->
                DabernaRulesEngine.claimPrize(
                    state = current,
                    actorPlayerId = actorPlayerId,
                    prizeType = command.prizeType,
                    logicalMs = logicalMs
                )
            is DabernaCommand.ToggleAutoDraw ->
                DabernaRulesEngine.toggleAutoDraw(current, command.enabled, logicalMs)
            is DabernaCommand.SelectVariant ->
                DabernaRulesEngine.selectVariant(
                    state = current,
                    variant = command.variant,
                    cardsPerPlayer = command.cardsPerPlayer,
                    daubMode = command.daubMode,
                    matchSeed = matchSeed,
                    logicalMs = logicalMs
                )
        }

        return when (result) {
            is DabernaRulesEngine.TransitionResult.Ok -> {
                internalState = result.newState
                GameTransitionOutcome.Applied(summary = result.eventSummaryFa)
            }
            is DabernaRulesEngine.TransitionResult.Rejected -> {
                if (result.updatedState != null) {
                    internalState = result.updatedState
                }
                GameTransitionOutcome.Rejected(reason = result.reasonFa)
            }
        }
    }

    fun reset() {
        internalState = DabernaRulesEngine.createInitialState(
            config = config,
            participants = initialParticipants,
            matchSeed = matchSeed,
            matchId = matchId
        )
    }

    fun toDeterministicSnapshotString(): String = buildString {
        val st = internalState
        append("daberna|v=${st.variant.wireCode}")
        append("|p=${st.phase.name}")
        append("|seq=${st.sequenceNumber}")
        append("|drawn=${st.drawnNumbers.joinToString(",")}")
        append("|prizes=${st.prizes.entries.sortedBy { it.key.ordinal }.joinToString(",") { "${it.key.wireCode}:${it.value.winnerPlayerId.value}" }}")
        append("|scores=${st.players.joinToString(",") { "${it.playerId.value}=${it.score}" }}")
    }

    private fun resolveActorFromActionId(
        actionId: ActionId,
        context: GameSessionContext
    ): PlayerId? {
        val raw = actionId.value
        val marker = "-actor:"
        val idx = raw.indexOf(marker)
        if (idx >= 0) {
            val start = idx + marker.length
            val end = raw.indexOf('|', start).takeIf { it > start } ?: raw.length
            val candidate = raw.substring(start, end).trim()
            if (candidate.isNotEmpty()) return PlayerId(candidate)
        }
        return context.participants.keys.firstOrNull()
            ?: initialParticipants.firstOrNull()?.playerId
    }
}
