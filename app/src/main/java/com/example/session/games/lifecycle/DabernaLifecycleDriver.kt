package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.daberna.DabernaBotAi
import com.example.game.daberna.DabernaCommand
import com.example.game.daberna.DabernaMatchState
import com.example.game.daberna.DabernaPhase
import com.example.game.daberna.DabernaWireCodec
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import kotlin.random.Random

/**
 * درایور چرخه حیات «دبرنا» روی شبکه محلی (LAN).
 * میزبان (Leader) به صورت قطعی کیسه مهره‌های چوبی `JBDB` را هدایت می‌کند و
 * اقدامات ربات‌ها را (در صورت حضور ربات) زمان‌بندی می‌نماید.
 */
internal class DabernaLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: DabernaMatchState?,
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
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == DabernaPhase.MATCH_FINISHED) {
            return
        }
        if (!isLeaderWithCommittedNoOp) return

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey
        val logicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
        val speed = botCoordinator.currentAnimationSpeed()
        val difficulty = botCoordinator.currentBotDifficulty()

        // ۱) بررسی تصمیم ربات‌ها (مهره‌گذاری یا ادعای تک‌خط/دوخط/دبرنا)
        if (state.phase == DabernaPhase.PLAYING) {
            val departedIds = state.participants
                .filter { it.status == ParticipantStatus.LEFT || it.status == ParticipantStatus.KICKED }
                .map { it.playerId }
                .toSet()
            for (player in state.players) {
                if (player.playerId in departedIds) continue
                if (!BotPlayerCatalog.isBotPlayerId(player.playerId)) continue
                val botKey = "db-bot:$matchKey:${player.playerId.value}:s${state.sequenceNumber}"
                val cmd = DabernaBotAi.chooseNextAction(
                    state = state,
                    botPlayerId = player.playerId,
                    difficulty = difficulty,
                    isPaused = !state.autoDrawEnabled,
                    rng = Random(botKey.hashCode().toLong())
                ) ?: continue
                if (!botCoordinator.isTurnReady(botKey, nowMs) {
                        DabernaBotAi.markReactionDelayMs(difficulty, speed)
                    }
                ) continue
                val actionId = ActionId(
                    "db-bot-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${player.playerId.value}|"
                )
                if (isActionPendingOrApplied(actionId)) continue
                if (cmd is DabernaCommand.ClaimPrize) {
                    onBotEmoteEvent(
                        "db-emote:$matchKey:s${state.sequenceNumber}",
                        player.playerId,
                        listOf("star", "fire"),
                        nowMs
                    )
                }
                enqueueCommand(actionId, DabernaWireCodec.encodeToEnvelope(cmd))
                return
            }
        }

        // ۲) کشیدن مهره بعدی از کیسه وقتی مهره‌کشی خودکار فعال است
        if (state.autoDrawEnabled && state.remainingTilesCount > 0) {
            val drawKey = "db-draw:$matchKey:d${state.drawnNumbers.size}"
            val interval = if (state.drawnNumbers.isEmpty()) 600L else DabernaBotAi.drawIntervalMs(speed)
            if (!botCoordinator.isTurnReady(drawKey, nowMs) { interval }) return
            val leaderActor = state.participants.firstOrNull {
                it.status != ParticipantStatus.LEFT && it.status != ParticipantStatus.KICKED
            }?.playerId ?: return
            val actionId = ActionId(
                "db-draw-${roomId.value}-m$completedMatchCount-d${state.drawnNumbers.size}-actor:${leaderActor.value}|"
            )
            if (isActionPendingOrApplied(actionId)) return
            enqueueCommand(
                actionId,
                DabernaWireCodec.encodeToEnvelope(DabernaCommand.DrawNextTile(logicalMs))
            )
        }
    }

    fun reset() {
        lastObservedMatchKey = null
    }
}
