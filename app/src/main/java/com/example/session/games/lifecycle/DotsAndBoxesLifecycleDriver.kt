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
import com.example.game.dotsandboxes.BoardEdge
import com.example.session.games.OffloadedBotTask
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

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
 * Heavy move search is offloaded onto [computeDispatcher] so Raft timers are never stalled.
 */
internal class DotsAndBoxesLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private var lastObservedMatchKey: String? = null
    private val moveTask = OffloadedBotTask<BoardEdge?>(computeDispatcher)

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
        ) -> Unit,
        computeScope: CoroutineScope? = null,
        liveContextProvider: (() -> Triple<RoomPhase, Int, DotsAndBoxesMatchState?>)? = null,
        isStillLeaderWithNoOp: (() -> Boolean)? = null,
        liveNowMsProvider: (() -> Long)? = null
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase != DotsAndBoxesPhase.PLAYING) {
            moveTask.cancel()
            return
        }
        if (!isLeaderWithCommittedNoOp) {
            moveTask.cancel()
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
            moveTask.cancel()
            return
        }

        val expectedTurnSeq = state.turnSequenceNumber
        val expectedMoveCount = state.moveCount
        val turnKey = "db:$matchKey:t$expectedTurnSeq:m$expectedMoveCount:b${actingBotId.value}"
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

        val difficulty = botCoordinator.currentBotDifficulty()
        moveTask.launchOrRun(
            key = turnKey,
            actorScope = computeScope,
            compute = {
                DotsAndBoxesBotAi.chooseNextMove(
                    state = state,
                    difficulty = difficulty
                )
            },
            isStillValid = {
                if (isStillLeaderWithNoOp != null && !isStillLeaderWithNoOp()) return@launchOrRun false
                val live = liveContextProvider?.invoke()
                val livePhase = live?.first ?: roomPhase
                val liveMatchCount = live?.second ?: completedMatchCount
                val liveState = live?.third ?: state
                livePhase == RoomPhase.IN_MATCH &&
                    liveMatchCount == completedMatchCount &&
                    liveState.phase == DotsAndBoxesPhase.PLAYING &&
                    liveState.turnSequenceNumber == expectedTurnSeq &&
                    liveState.moveCount == expectedMoveCount &&
                    liveState.currentTurnPlayerId == actingBotId
            },
            onResult = { edge ->
                if (edge == null) return@launchOrRun
                val liveState = liveContextProvider?.invoke()?.third ?: state
                val commitNowMs = liveNowMsProvider?.invoke() ?: nowMs
                val eventTime = maxOf(liveState.lastEventLogicalMs + 1L, commitNowMs)
                val cmd = DotsAndBoxesCommand.ClaimEdge(
                    playerId = actingBotId,
                    edge = edge,
                    nowLogicalMs = eventTime
                )
                val actionId = ActionId(
                    "db-bot-${roomId.value}-m$completedMatchCount-t$expectedTurnSeq-" +
                        "${edge.orientation.wireCode}-${edge.row}-${edge.col}-${actingBotId.value}"
                )
                if (!isActionPendingOrApplied(actionId)) {
                    enqueueCommand(actionId, DotsAndBoxesBinaryCodec.encodeToEnvelope(cmd))
                }
            }
        )
    }

    fun reset() {
        lastObservedMatchKey = null
        moveTask.cancel()
    }
}
