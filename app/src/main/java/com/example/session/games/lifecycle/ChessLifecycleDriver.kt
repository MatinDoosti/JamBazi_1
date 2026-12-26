package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.chess.ChessBotAi
import com.example.game.chess.ChessCommand
import com.example.game.chess.ChessMatchState
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessWireCodec
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig

/**
 * درایور چرخه حیات شطرنج برای هماهنگی نوبت ربات و ساعت در اتاق‌های شبکه محلی.
 * هیچ ترد یا دیسپچر جدیدی ایجاد نمی‌کند و کاملاً روی actor اصلی `LiveSessionRuntimeController` اجرا می‌شود.
 */
internal class ChessLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null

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
        ) -> Unit
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase != ChessPhase.PLAYING) {
            return
        }
        if (!isLeaderWithCommittedNoOp) return

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey

        // If a human offered a draw to a bot, bot evaluates material & gracefully accepts only when losing or equal
        val drawOfferer = state.pendingDrawOfferBy
        if (drawOfferer != null) {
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

        val actingBotId = state.activePlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: return
        val turnKey = "ch:$matchKey:m${state.moveSequenceNumber}:b${actingBotId.value}"
        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
            }
        ) return

        val bestMove = ChessBotAi.chooseBestMove(
            state = state.board,
            difficulty = botCoordinator.currentBotDifficulty(),
            maxTimeMs = 950L,
            seed = turnKey.hashCode().toLong()
        ) ?: return

        if (bestMove.isCheck) {
            onBotEmoteEvent(
                "ch-emote:$matchKey:m${state.moveSequenceNumber}",
                actingBotId,
                listOf("cool", "fire"),
                nowMs
            )
        }

        val elapsed = if (state.config.variant.hasClock && state.moveSequenceNumber > 0) {
            (nowMs - state.lastClockUpdateMs).coerceIn(0L, 120_000L)
        } else 0L
        val cmd = ChessCommand.MakeMove(
            from = bestMove.from,
            to = bestMove.to,
            promotion = bestMove.promotion,
            elapsedMs = elapsed,
            nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
        )
        val actionId = ActionId(
            "ch-bot-${roomId.value}-m$completedMatchCount-s${state.moveSequenceNumber}-${bestMove.uci}"
        )
        if (!isActionPendingOrApplied(actionId)) {
            enqueueCommand(actionId, ChessWireCodec.encodeToEnvelope(cmd))
        }
    }

    fun reset() {
        lastObservedMatchKey = null
    }
}
