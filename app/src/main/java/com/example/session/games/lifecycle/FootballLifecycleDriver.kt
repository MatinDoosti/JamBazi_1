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
import com.example.game.football.FootballBotShot
import com.example.session.games.OffloadedBotTask
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.random.Random

/**
 * درایور چرخه حیات «فوتبال انگشتی» برای هماهنگی شوت‌های هوشمند ربات در اتاق‌های شبکه محلی.
 * محاسبات شبیه‌سازی روی [computeDispatcher] اجرا می‌شوند تا actor و تایمرهای Raft مسدود نشوند.
 */
internal class FootballLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private var lastObservedMatchKey: String? = null
    private val moveTask = OffloadedBotTask<FootballBotShot>(computeDispatcher)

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
        ) -> Unit,
        computeScope: CoroutineScope? = null,
        liveContextProvider: (() -> Triple<RoomPhase, Int, FootballMatchState?>)? = null,
        isStillLeaderWithNoOp: (() -> Boolean)? = null,
        liveNowMsProvider: (() -> Long)? = null
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == FootballPhase.MATCH_FINISHED) {
            moveTask.cancel()
            return
        }
        if (!isLeaderWithCommittedNoOp) {
            moveTask.cancel()
            return
        }

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey

        val actingBotId = state.activePlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: run {
            moveTask.cancel()
            return
        }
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

        val expectedSeq = state.sequenceNumber
        val turnKey = "fb:$matchKey:s$expectedSeq:b${actingBotId.value}"
        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
            }
        ) return

        val actionId = ActionId(
            "fb-shot-${roomId.value}-m$completedMatchCount-s$expectedSeq-actor:${actingBotId.value}|"
        )
        if (isActionPendingOrApplied(actionId)) return

        val worldSnapshot = state.world
        val capsPerTeam = state.config.variant.capsPerTeam
        val isKickoffTurn = state.isKickoffTurn
        val difficulty = botCoordinator.currentBotDifficulty()
        val seed = turnKey.hashCode().toLong()

        moveTask.launchOrRun(
            key = turnKey,
            actorScope = computeScope,
            compute = {
                FootballBotAi.chooseShot(
                    world = worldSnapshot,
                    botTeam = botTeam,
                    capsPerTeam = capsPerTeam,
                    isKickoffTurn = isKickoffTurn,
                    difficulty = difficulty,
                    rng = Random(seed)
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
                    liveState.phase != FootballPhase.MATCH_FINISHED &&
                    liveState.sequenceNumber == expectedSeq &&
                    liveState.activePlayerId == actingBotId &&
                    !isActionPendingOrApplied(actionId)
            },
            onResult = { shot ->
                val liveState = liveContextProvider?.invoke()?.third ?: state
                val commitNowMs = liveNowMsProvider?.invoke() ?: nowMs
                val cmd = FootballCommand.FlickShot(
                    capIndex = shot.capIndex,
                    quantizedVx = shot.quantizedVx,
                    quantizedVy = shot.quantizedVy,
                    nowLogicalMs = maxOf(liveState.lastEventLogicalMs + 1L, commitNowMs)
                )
                enqueueCommand(actionId, FootballWireCodec.encodeToEnvelope(cmd))
            }
        )
    }

    fun reset() {
        lastObservedMatchKey = null
        moveTask.cancel()
    }
}
