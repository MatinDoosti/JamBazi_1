package com.example.game.kahroba

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * ماشین وضعیت قطعی بازی «کهربا» منطبق بر قرارداد `GameSessionStateMachine`.
 */
class KahrobaStateMachine(
    private val config: KahrobaRulesConfig = KahrobaRulesConfig(),
    private val initialParticipants: List<GameParticipantSnapshot>,
    private val matchSeed: ByteArray,
    private val matchId: String = KahrobaConstants.GAME_ID
) : GameSessionStateMachine<KahrobaMatchState, KahrobaCommand> {

    private var internalState: KahrobaMatchState = KahrobaRulesEngine.createInitialState(
        config = config,
        participants = initialParticipants,
        matchSeed = matchSeed,
        matchId = matchId
    )

    override val gameId: String = KahrobaConstants.GAME_ID

    override val state: KahrobaMatchState
        get() = internalState

    override val isMatchFinished: Boolean
        get() = internalState.phase == KahrobaPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = internalState.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: KahrobaCommand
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
        if (current.phase == KahrobaPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied(summary = "already_finished")
        }
        val standings = KahrobaRulesEngine.buildStandings(current.players, current.variant.usesCities)
        val winner = standings.firstOrNull()?.playerId
        internalState = current.copy(
            phase = KahrobaPhase.MATCH_FINISHED,
            winnerPlayerId = winner,
            standings = standings,
            lastActionEventFa = "مسابقه «کهربا» زودتر از موعد به پایان رسید.",
            sequenceNumber = current.sequenceNumber + 1L
        )
        return GameTransitionOutcome.Applied(summary = "early_termination")
    }

    fun applyCommandForActor(
        actorPlayerId: PlayerId,
        command: KahrobaCommand
    ): GameTransitionOutcome {
        val current = internalState
        val logicalMs = maxOf(current.lastEventLogicalMs + 1L, command.nowLogicalMs)
        val result = when (command) {
            is KahrobaCommand.TakeDifferentGems ->
                KahrobaRulesEngine.takeDifferentGems(current, actorPlayerId, command.gems, logicalMs)
            is KahrobaCommand.TakeTwoSameGem ->
                KahrobaRulesEngine.takeTwoSameGem(current, actorPlayerId, command.gem, logicalMs)
            is KahrobaCommand.ReserveBoardCard ->
                KahrobaRulesEngine.reserveBoardCard(current, actorPlayerId, command.tier, command.slot, logicalMs)
            is KahrobaCommand.ReserveDeckTop ->
                KahrobaRulesEngine.reserveDeckTop(current, actorPlayerId, command.tier, logicalMs)
            is KahrobaCommand.PurchaseBoardCard ->
                KahrobaRulesEngine.purchaseBoardCard(current, actorPlayerId, command.tier, command.slot, logicalMs)
            is KahrobaCommand.PurchaseReservedCard ->
                KahrobaRulesEngine.purchaseReservedCard(current, actorPlayerId, command.cardId, logicalMs)
            is KahrobaCommand.DiscardTokens ->
                KahrobaRulesEngine.discardTokens(current, actorPlayerId, command.tokens, logicalMs)
            is KahrobaCommand.SelectNoble ->
                KahrobaRulesEngine.selectNoble(current, actorPlayerId, command.nobleId, logicalMs)
            is KahrobaCommand.SelectVariant ->
                KahrobaRulesEngine.selectVariant(current, command.variant, matchSeed, logicalMs)
        }

        return when (result) {
            is KahrobaRulesEngine.TransitionResult.Ok -> {
                internalState = result.newState
                GameTransitionOutcome.Applied(summary = result.eventSummaryFa)
            }
            is KahrobaRulesEngine.TransitionResult.Rejected ->
                GameTransitionOutcome.Rejected(reason = result.reasonFa)
        }
    }

    fun reset() {
        internalState = KahrobaRulesEngine.createInitialState(
            config = config,
            participants = initialParticipants,
            matchSeed = matchSeed,
            matchId = matchId
        )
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
