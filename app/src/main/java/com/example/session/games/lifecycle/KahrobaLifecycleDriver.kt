package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.kahroba.KahrobaBotAi
import com.example.game.kahroba.KahrobaCommand
import com.example.game.kahroba.KahrobaEventKind
import com.example.game.kahroba.KahrobaMatchState
import com.example.game.kahroba.KahrobaPhase
import com.example.game.kahroba.KahrobaWireCodec
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import kotlin.random.Random

/**
 * درایور چرخه حیات «کهربا» روی شبکه محلی (LAN).
 * میزبان (Leader) به صورت قطعی نوبت ربات‌های حاضر در اتاق را با کدگذاری `JBKH` پیش می‌برد.
 */
internal class KahrobaLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: KahrobaMatchState?,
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
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == KahrobaPhase.MATCH_FINISHED) {
            return
        }
        if (!isLeaderWithCommittedNoOp) return

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey
        val activeBot = state.activePlayer ?: return
        if (!BotPlayerCatalog.isBotPlayerId(activeBot.playerId)) return

        val speed = botCoordinator.currentAnimationSpeed()
        val difficulty = botCoordinator.currentBotDifficulty()
        val turnKey = "kh-bot:$matchKey:s${state.sequenceNumber}:${activeBot.playerId.value}"
        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                KahrobaBotAi.turnThinkDelayMs(difficulty, speed)
            }
        ) return

        val actionId = ActionId(
            "kh-bot-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${activeBot.playerId.value}|"
        )
        if (isActionPendingOrApplied(actionId)) return

        val cmd = KahrobaBotAi.chooseNextAction(
            state = state,
            botPlayerId = activeBot.playerId,
            difficulty = difficulty,
            isPaused = false,
            rng = Random(turnKey.hashCode().toLong())
        ) ?: return

        if (cmd is KahrobaCommand.PurchaseBoardCard || cmd is KahrobaCommand.PurchaseReservedCard) {
            if (state.lastEvent.kind == KahrobaEventKind.NOBLE_VISITED) {
                onBotEmoteEvent(
                    "kh-emote:$matchKey:s${state.sequenceNumber}",
                    activeBot.playerId,
                    listOf("star", "crown"),
                    nowMs
                )
            }
        }
        enqueueCommand(actionId, KahrobaWireCodec.encodeToEnvelope(cmd))
    }

    fun reset() {
        lastObservedMatchKey = null
    }
}
