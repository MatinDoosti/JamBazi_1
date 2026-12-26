package com.example.session.games.lifecycle

import com.example.game.bluff.BluffBotAi
import com.example.game.bluff.BluffBotDecision
import com.example.game.bluff.BluffCommand
import com.example.game.bluff.BluffMatchState
import com.example.game.bluff.BluffPhase
import com.example.game.bluff.BluffWireCodec
import com.example.game.bot.BotPlayerCatalog
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig
import kotlin.random.Random

/**
 * درایور چرخه حیات «بلوف» برای هماهنگی حرکات ربات‌ها و تایید خودکار پس از انیمیشن رو شدن کارت‌ها در LAN.
 */
internal class BluffLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: BluffMatchState?,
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
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == BluffPhase.MATCH_FINISHED) {
            return
        }
        if (!isLeaderWithCommittedNoOp) return

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey

        // در فاز نمایش رو شدن کارت‌ها، میزبان پس از مکث دراماتیک، انیمیشن را می‌بندد.
        if (state.phase == BluffPhase.CHALLENGE_REVEAL) {
            val revealKey = "bluff-ack:$matchKey:s${state.sequenceNumber}"
            if (!botCoordinator.isTurnReady(revealKey, nowMs) {
                    if (GamePacingConfig.instantForTests) 0L else 2_900L
                }
            ) return
            val leaderBotOrHost = state.seatOrder.firstOrNull() ?: return
            val actionId = ActionId(
                "bluff-ack-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${leaderBotOrHost.value}|"
            )
            if (isActionPendingOrApplied(actionId)) return
            val cmd = BluffCommand.AcknowledgeReveal(nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs))
            enqueueCommand(actionId, BluffWireCodec.encodeToEnvelope(cmd))
            return
        }

        val actingBotId = state.activePlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: return

        val turnKey = "bluff:$matchKey:s${state.sequenceNumber}:b${actingBotId.value}"
        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
            }
        ) return

        val actionId = ActionId(
            "bluff-turn-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${actingBotId.value}|"
        )
        if (isActionPendingOrApplied(actionId)) return

        // امنیت و عدم تقلب ربات: حتماً فقط نمای سانسورشده خودش را دریافت می‌کند.
        val redacted = state.redactedForViewer(actingBotId)
        val decision = BluffBotAi.chooseMove(
            redactedState = redacted,
            botPlayerId = actingBotId,
            difficulty = botCoordinator.currentBotDifficulty(),
            rng = Random(turnKey.hashCode().toLong())
        )
        val logicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
        val cmd: BluffCommand = when (decision) {
            is BluffBotDecision.PlayClaim -> BluffCommand.PlayClaim(decision.cardIds, decision.claimedRank, logicalMs)
            BluffBotDecision.CallBluff -> {
                onBotEmoteEvent("bluff-emote:$matchKey:s${state.sequenceNumber}", actingBotId, listOf("fire", "shock"), nowMs)
                BluffCommand.CallBluff(logicalMs)
            }
            BluffBotDecision.PassTurn -> BluffCommand.PassTurn(logicalMs)
        }
        enqueueCommand(actionId, BluffWireCodec.encodeToEnvelope(cmd))
    }

    fun reset() {
        lastObservedMatchKey = null
    }
}
