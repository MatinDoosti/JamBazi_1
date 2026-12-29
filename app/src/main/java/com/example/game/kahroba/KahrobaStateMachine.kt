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
        if (command is KahrobaCommand.SelectVariant) {
            val hostId = context.humanHostPlayerId ?: initialParticipants.firstOrNull()?.playerId
            if (hostId != null && actor != hostId) {
                return GameTransitionOutcome.Rejected("فقط میزبان می‌تواند گونه بازی را تغییر دهد.")
            }
        }
        return applyCommandForActor(actor, command)
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        val current = internalState
        if (!current.isParticipant(playerId)) return null
        val updatedParticipants = current.participants.map { p ->
            if (p.playerId == playerId) p.copy(status = newStatus) else p
        }
        val updatedState = current.copy(participants = updatedParticipants)
        val isPermanentLeave = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED
        if (!isPermanentLeave || current.phase == KahrobaPhase.MATCH_FINISHED) {
            internalState = updatedState
            return null
        }

        val activeIndices = updatedState.players.indices.filter { idx ->
            val pid = updatedState.players[idx].playerId
            val status = updatedState.participants.firstOrNull { it.playerId == pid }?.status
            status != ParticipantStatus.LEFT && status != ParticipantStatus.KICKED
        }
        if (activeIndices.size < 2) {
            val standings = KahrobaRulesEngine.buildStandings(updatedState.players, updatedState.variant.usesCities)
            val winner = activeIndices.firstOrNull()?.let { updatedState.players[it].playerId }
                ?: standings.firstOrNull()?.playerId
            internalState = updatedState.copy(
                phase = KahrobaPhase.MATCH_FINISHED,
                subPhase = KahrobaSubPhase.NORMAL_TURN,
                eligibleNobleIds = emptyList(),
                winnerPlayerId = winner,
                standings = standings,
                sequenceNumber = current.sequenceNumber + 1L,
                lastEventLogicalMs = current.lastEventLogicalMs + 1L,
                lastActionEventFa = "تعداد بازیکنان کافی نیست؛ مسابقه «کهربا» به پایان رسید."
            )
            return GameTransitionOutcome.Applied(summary = "match_finished_insufficient_players")
        }

        if (current.activePlayerId == playerId) {
            val departedIdx = current.activeSeatIndex
            val lastActiveIdx = activeIndices.last()
            if (current.isFinalRound && departedIdx >= lastActiveIdx) {
                val standings = KahrobaRulesEngine.buildStandings(updatedState.players, updatedState.variant.usesCities)
                val winner = standings.firstOrNull()?.playerId
                internalState = updatedState.copy(
                    phase = KahrobaPhase.MATCH_FINISHED,
                    subPhase = KahrobaSubPhase.NORMAL_TURN,
                    eligibleNobleIds = emptyList(),
                    winnerPlayerId = winner,
                    standings = standings,
                    sequenceNumber = current.sequenceNumber + 1L,
                    lastEventLogicalMs = current.lastEventLogicalMs + 1L,
                    lastActionEventFa = "پایان بازی «کهربا» پس از خروج بازیکن."
                )
                return GameTransitionOutcome.Applied(summary = "match_finished_on_leave")
            }
            var nextSeat = (departedIdx + 1) % updatedState.players.size
            var nextTurn = if (nextSeat == 0) current.turnNumber + 1 else current.turnNumber
            while (nextSeat !in activeIndices) {
                nextSeat = (nextSeat + 1) % updatedState.players.size
                if (nextSeat == 0) nextTurn += 1
            }
            internalState = updatedState.copy(
                activeSeatIndex = nextSeat,
                turnNumber = nextTurn,
                subPhase = KahrobaSubPhase.NORMAL_TURN,
                eligibleNobleIds = emptyList(),
                sequenceNumber = current.sequenceNumber + 1L,
                lastEventLogicalMs = current.lastEventLogicalMs + 1L
            )
            return GameTransitionOutcome.Applied(summary = "participant_left_turn_advanced")
        }

        internalState = updatedState
        return GameTransitionOutcome.Applied(summary = "participant_left")
    }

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
            if (candidate.isNotEmpty()) {
                val playerId = PlayerId(candidate)
                if (playerId in context.participants && internalState.isParticipant(playerId)) {
                    return playerId
                }
            }
        }
        return null
    }
}
