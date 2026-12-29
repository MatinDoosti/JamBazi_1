package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.chess.ChessBotAi
import com.example.game.chess.ChessMove
import com.example.game.chess.ChessCommand
import com.example.game.chess.ChessMatchState
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessWireCodec
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.OffloadedBotTask
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/**
 * درایور چرخه حیات شطرنج برای هماهنگی نوبت ربات و ساعت در اتاق‌های شبکه محلی.
 * محاسبات سنگین AI روی [computeDispatcher] اجرا می‌شوند تا actor و تایمرهای Raft مسدود نشوند.
 */
internal class ChessLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private var lastObservedMatchKey: String? = null
    private val moveTask = OffloadedBotTask<ChessMove?>(computeDispatcher)

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: ChessMatchState?,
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
        liveContextProvider: (() -> Triple<RoomPhase, Int, ChessMatchState?>)? = null,
        isStillLeaderWithNoOp: (() -> Boolean)? = null,
        liveNowMsProvider: (() -> Long)? = null
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase != ChessPhase.PLAYING) {
            moveTask.cancel()
            return
        }
        if (!isLeaderWithCommittedNoOp) {
            moveTask.cancel()
            return
        }

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey

        // If a human offered a draw to a bot, bot evaluates material & gracefully accepts only when losing or equal
        val drawOfferer = state.pendingDrawOfferBy
        if (drawOfferer != null) {
            moveTask.cancel()
            val responder = if (drawOfferer == state.whitePlayerId) state.blackPlayerId else state.whitePlayerId
            if (BotPlayerCatalog.isBotPlayerId(responder)) {
                val responderColor = state.colorOf(responder)
                val advantage = responderColor?.let { state.board.materialAdvantageFor(it) } ?: 0
                val actionId = ActionId("ch-bot-draw-${roomId.value}-m$completedMatchCount-s${state.moveSequenceNumber}")
                if (!isActionPendingOrApplied(actionId)) {
                    val cmd = if (advantage <= -2) {
                        ChessCommand.AcceptDraw(nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs))
                    } else {
                        ChessCommand.DeclineDraw(nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs))
                    }
                    enqueueCommand(actionId, ChessWireCodec.encodeToEnvelope(cmd))
                }
                return
            }
        }

        val actingBotId = state.activePlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: run {
            moveTask.cancel()
            return
        }
        val expectedSeq = state.moveSequenceNumber
        val turnKey = "ch:$matchKey:m$expectedSeq:b${actingBotId.value}"
        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
            }
        ) return

        val boardSnapshot = state.board
        val difficulty = botCoordinator.currentBotDifficulty()
        val seed = turnKey.hashCode().toLong()

        moveTask.launchOrRun(
            key = turnKey,
            actorScope = computeScope,
            compute = {
                ChessBotAi.chooseBestMove(
                    state = boardSnapshot,
                    difficulty = difficulty,
                    maxTimeMs = 950L,
                    seed = seed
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
                    liveState.phase == ChessPhase.PLAYING &&
                    liveState.pendingDrawOfferBy == null &&
                    liveState.moveSequenceNumber == expectedSeq &&
                    liveState.activePlayerId == actingBotId
            },
            onResult = { bestMove ->
                if (bestMove == null) return@launchOrRun
                val liveState = liveContextProvider?.invoke()?.third ?: state
                val commitNowMs = liveNowMsProvider?.invoke() ?: nowMs
                if (bestMove.isCheck) {
                    onBotEmoteEvent(
                        "ch-emote:$matchKey:m$expectedSeq",
                        actingBotId,
                        listOf("cool", "fire"),
                        commitNowMs
                    )
                }

                val elapsed = if (liveState.config.variant.hasClock && liveState.moveSequenceNumber > 0) {
                    (commitNowMs - liveState.lastClockUpdateMs).coerceIn(0L, 120_000L)
                } else 0L
                val cmd = ChessCommand.MakeMove(
                    from = bestMove.from,
                    to = bestMove.to,
                    promotion = bestMove.promotion,
                    elapsedMs = elapsed,
                    nowLogicalMs = maxOf(liveState.lastEventLogicalMs + 1L, commitNowMs)
                )
                val actionId = ActionId(
                    "ch-bot-${roomId.value}-m$completedMatchCount-s$expectedSeq-${bestMove.uci}"
                )
                if (!isActionPendingOrApplied(actionId)) {
                    enqueueCommand(actionId, ChessWireCodec.encodeToEnvelope(cmd))
                }
            }
        )
    }

    fun reset() {
        lastObservedMatchKey = null
        moveTask.cancel()
    }
}
