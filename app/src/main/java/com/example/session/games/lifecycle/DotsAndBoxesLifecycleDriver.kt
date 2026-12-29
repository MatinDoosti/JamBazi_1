package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.dotsandboxes.DotsAndBoxesBinaryCodec
import com.example.game.dotsandboxes.DotsAndBoxesBotAi
import com.example.game.dotsandboxes.DotsAndBoxesCommand
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig

internal object DotsAndBoxesBotPacing {
    fun delayForTurnMs(
        speed: GameAnimationSpeed,
        isChainCaptureContinuation: Boolean
    ): Long {
        val baseDelay = GamePacingConfig.botBaseThinkDelayMs(speed)
        if (!isChainCaptureContinuation || baseDelay == 0L) return baseDelay
        return (baseDelay * 0.65f).toLong().coerceAtLeast(1L)
    }
}

/**
 * Actor-confined lifecycle driver for Dots & Boxes bot turns and bot emote triggers.
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 */
internal class DotsAndBoxesLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: DotsAndBoxesMatchState?,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        isActionPendingOrApplied: (ActionId) -> Boolean,
        enqueueCommand: (ActionId, VersionedPayloadEnvelope) -> Unit,
        onBotEmoteEvent: (
            eventKey: String,
            botPlayerId: PlayerId,
            candidateEmoteIds: List<String>,
            nowMs: Long
        ) -> Unit
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase != DotsAndBoxesPhase.PLAYING) {
            return
        }
        if (!isLeaderWithCommittedNoOp) {
            return
        }

        val matchKey = "${roomId.value}:$completedMatchCount"
        if (state.lastCompletedBoxes.size >= 2) {
            val botActors = state.turnOrder.filter { BotPlayerCatalog.isBotPlayerId(it) }
            val chosenBot = state.lastClaimedBy?.takeIf { BotPlayerCatalog.isBotPlayerId(it) }
                ?: botActors.firstOrNull()
            if (chosenBot != null) {
                val emotes = if (chosenBot == state.lastClaimedBy) {
                    listOf("cool", "fire")
                } else {
                    listOf("clap", "wow")
                }
                onBotEmoteEvent(
                    "db-emote:$matchKey:t${state.turnSequenceNumber}",
                    chosenBot,
                    emotes,
                    nowMs
                )
            }
        }

        val actingBotId = state.currentTurnPlayerId?.takeIf { BotPlayerCatalog.isBotPlayerId(it) }
        if (actingBotId == null) {
            lastObservedMatchKey = matchKey
            return
        }

        val turnKey = "db:$matchKey:t${state.turnSequenceNumber}:m${state.moveCount}:b${actingBotId.value}"
        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                val isChainContinuation = lastObservedMatchKey == matchKey &&
                    state.lastMoveGrantedBonusTurn &&
                    state.lastClaimedBy == actingBotId
                lastObservedMatchKey = matchKey
                DotsAndBoxesBotPacing.delayForTurnMs(
                    speed = botCoordinator.currentAnimationSpeed(),
                    isChainCaptureContinuation = isChainContinuation
                )
            }
        ) return

        val edge = DotsAndBoxesBotAi.chooseNextMove(
            state = state,
            difficulty = botCoordinator.currentBotDifficulty()
        ) ?: return
        val eventTime = maxOf(state.lastEventLogicalMs + 1L, nowMs)
        val cmd = DotsAndBoxesCommand.ClaimEdge(
            playerId = actingBotId,
            edge = edge,
            nowLogicalMs = eventTime
        )
        val actionId = ActionId(
            "db-bot-${roomId.value}-m$completedMatchCount-t${state.turnSequenceNumber}-" +
                "${edge.orientation.wireCode}-${edge.row}-${edge.col}-${actingBotId.value}"
        )
        if (!isActionPendingOrApplied(actionId)) {
            enqueueCommand(actionId, DotsAndBoxesBinaryCodec.encodeToEnvelope(cmd))
        }
    }

    fun reset() {
        lastObservedMatchKey = null
    }
}
