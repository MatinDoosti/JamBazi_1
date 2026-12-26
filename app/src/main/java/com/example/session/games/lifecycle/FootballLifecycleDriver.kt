package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.football.FootballBotAi
import com.example.game.football.FootballCommand
import com.example.game.football.FootballMatchState
import com.example.game.football.FootballPhase
import com.example.game.football.FootballWireCodec
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig
import kotlin.random.Random

/**
 * درایور چرخه حیات «فوتبال انگشتی» برای هماهنگی شوت‌های هوشمند ربات در اتاق‌های شبکه محلی.
 */
internal class FootballLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: FootballMatchState?,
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
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == FootballPhase.MATCH_FINISHED) {
            return
        }
        if (!isLeaderWithCommittedNoOp) return

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey

        val actingBotId = state.activePlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: return
        val botTeam = state.teamOf(actingBotId) ?: return

        val lastShot = state.lastShotEvent
        if (lastShot != null && lastShot.shooterPlayerId == actingBotId && lastShot.goalScoredBy == botTeam) {
            onBotEmoteEvent(
                "fb-emote:$matchKey:s${state.sequenceNumber}",
                actingBotId,
                listOf("fire", "trophy"),
                nowMs
            )
        }

        val turnKey = "fb:$matchKey:s${state.sequenceNumber}:b${actingBotId.value}"
        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
            }
        ) return

        val actionId = ActionId(
            "fb-shot-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${actingBotId.value}|"
        )
        if (isActionPendingOrApplied(actionId)) return

        val shot = FootballBotAi.chooseShot(
            world = state.world,
            botTeam = botTeam,
            capsPerTeam = state.config.variant.capsPerTeam,
            isKickoffTurn = state.isKickoffTurn,
            difficulty = botCoordinator.currentBotDifficulty(),
            rng = Random(turnKey.hashCode().toLong())
        )
        val cmd = FootballCommand.FlickShot(
            capIndex = shot.capIndex,
            quantizedVx = shot.quantizedVx,
            quantizedVy = shot.quantizedVy,
            nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
        )
        enqueueCommand(actionId, FootballWireCodec.encodeToEnvelope(cmd))
    }

    fun reset() {
        lastObservedMatchKey = null
    }
}
