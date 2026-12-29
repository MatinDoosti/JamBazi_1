package com.example.session.games.lifecycle

import com.example.game.battleship.BattleshipBotAi
import com.example.game.battleship.BattleshipCommand
import com.example.game.battleship.BattleshipMatchState
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.BattleshipShotOutcome
import com.example.game.battleship.BattleshipWireCodec
import com.example.game.bot.BotPlayerCatalog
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
import kotlin.random.Random

/**
 * درایور چرخه حیات «نبرد دریایی» برای هماهنگی چیدمان هوشمند و شلیک‌های ربات در اتاق‌های شبکه محلی.
 *
 * تمام تصمیمات ربات فقط از روی نمای سانسورشده صفحه بازیکن (`redactedForOpponent(false)`) گرفته می‌شوند.
 * محاسبات AI روی [computeDispatcher] اجرا می‌شوند تا actor و تایمرهای Raft مسدود نشوند.
 */
internal class BattleshipLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private var lastObservedMatchKey: String? = null
    private val moveTask = OffloadedBotTask<Pair<ActionId, BattleshipCommand>?>(computeDispatcher)

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: BattleshipMatchState?,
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
        liveContextProvider: (() -> Triple<RoomPhase, Int, BattleshipMatchState?>)? = null,
        isStillLeaderWithNoOp: (() -> Boolean)? = null,
        liveNowMsProvider: (() -> Long)? = null
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == BattleshipPhase.MATCH_FINISHED) {
            moveTask.cancel()
            return
        }
        if (!isLeaderWithCommittedNoOp) {
            moveTask.cancel()
            return
        }

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey

        when (state.phase) {
            BattleshipPhase.PLACEMENT -> {
                val botToPlace = listOf(state.playerOneId, state.playerTwoId)
                    .firstOrNull { BotPlayerCatalog.isBotPlayerId(it) && !state.boardOf(it).isReady }
                    ?: run {
                        moveTask.cancel()
                        return
                    }
                val actionId = ActionId("bs-place-${roomId.value}-m$completedMatchCount-actor:${botToPlace.value}|")
                if (isActionPendingOrApplied(actionId)) return
                val seed = (matchKey + botToPlace.value).hashCode().toLong()
                val configSnapshot = state.config
                val lastEvMs = state.lastEventLogicalMs
                moveTask.launchOrRun(
                    key = "bs-place:$matchKey:${botToPlace.value}",
                    actorScope = computeScope,
                    compute = {
                        val fleet = BattleshipBotAi.placeFleetSmart(configSnapshot, Random(seed))
                        actionId to BattleshipCommand.SubmitPlacement(
                            ships = fleet,
                            nowLogicalMs = maxOf(lastEvMs + 1L, nowMs)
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
                            liveState.phase == BattleshipPhase.PLACEMENT &&
                            !liveState.boardOf(botToPlace).isReady &&
                            !isActionPendingOrApplied(actionId)
                    },
                    onResult = { pair ->
                        if (pair == null) return@launchOrRun
                        val commitNowMs = liveNowMsProvider?.invoke() ?: nowMs
                        val cmd = pair.second
                        val adjusted = if (cmd is BattleshipCommand.SubmitPlacement) {
                            cmd.copy(nowLogicalMs = maxOf(lastEvMs + 1L, commitNowMs))
                        } else cmd
                        enqueueCommand(pair.first, BattleshipWireCodec.encodeToEnvelope(adjusted))
                    }
                )
            }

            BattleshipPhase.BATTLE -> {
                val actingBotId = state.activePlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: run {
                    moveTask.cancel()
                    return
                }
                val opponentId = state.opponentOf(actingBotId) ?: return
                val expectedSeq = state.sequenceNumber
                val turnKey = "bs:$matchKey:s$expectedSeq:b${actingBotId.value}"
                if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                        GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
                    }
                ) return

                // Trigger playful emote if bot just landed a sinking blow
                val lastEv = state.lastEvent
                if (lastEv != null && lastEv.actorPlayerId == actingBotId &&
                    lastEv.shots.any { it.outcome == BattleshipShotOutcome.SUNK }
                ) {
                    onBotEmoteEvent(
                        "bs-emote:$matchKey:s$expectedSeq",
                        actingBotId,
                        listOf("fire", "cool"),
                        nowMs
                    )
                }

                val difficulty = botCoordinator.currentBotDifficulty()
                val seed = turnKey.hashCode().toLong()
                val configSnapshot = state.config
                val safeEnemyView = state.boardOf(opponentId).redactedForOpponent(revealAll = false)
                val ownCharges = state.boardOf(actingBotId).sonarChargesRemaining
                val salvoCount = if (configSnapshot.variant.isSalvo) state.currentSalvoCount(actingBotId) else 0
                val lastEvMs = state.lastEventLogicalMs

                moveTask.launchOrRun(
                    key = turnKey,
                    actorScope = computeScope,
                    compute = {
                        val rng = Random(seed)
                        val sonarTarget = BattleshipBotAi.chooseSonarTarget(
                            config = configSnapshot,
                            enemyView = safeEnemyView,
                            ownSonarCharges = ownCharges,
                            difficulty = difficulty,
                            rng = rng
                        )
                        if (sonarTarget != null) {
                            val sonarActionId = ActionId(
                                "bs-sonar-${roomId.value}-m$completedMatchCount-s$expectedSeq-actor:${actingBotId.value}|"
                            )
                            return@launchOrRun sonarActionId to BattleshipCommand.UseSonar(
                                centerRow = sonarTarget.row,
                                centerCol = sonarTarget.col,
                                nowLogicalMs = maxOf(lastEvMs + 1L, nowMs)
                            )
                        }
                        if (configSnapshot.variant.isSalvo) {
                            val targets = BattleshipBotAi.chooseSalvoTargets(
                                config = configSnapshot,
                                enemyView = safeEnemyView,
                                shotCount = salvoCount,
                                difficulty = difficulty,
                                rng = rng
                            )
                            if (targets.isEmpty()) return@launchOrRun null
                            val actionId = ActionId(
                                "bs-salvo-${roomId.value}-m$completedMatchCount-s$expectedSeq-actor:${actingBotId.value}|"
                            )
                            actionId to BattleshipCommand.FireSalvo(
                                targets = targets,
                                nowLogicalMs = maxOf(lastEvMs + 1L, nowMs)
                            )
                        } else {
                            val shot = BattleshipBotAi.chooseShot(
                                config = configSnapshot,
                                enemyView = safeEnemyView,
                                difficulty = difficulty,
                                rng = rng
                            ) ?: return@launchOrRun null
                            val actionId = ActionId(
                                "bs-shot-${roomId.value}-m$completedMatchCount-s$expectedSeq-actor:${actingBotId.value}|"
                            )
                            actionId to BattleshipCommand.FireShot(
                                row = shot.row,
                                col = shot.col,
                                nowLogicalMs = maxOf(lastEvMs + 1L, nowMs)
                            )
                        }
                    },
                    isStillValid = {
                        if (isStillLeaderWithNoOp != null && !isStillLeaderWithNoOp()) return@launchOrRun false
                        val live = liveContextProvider?.invoke()
                        val livePhase = live?.first ?: roomPhase
                        val liveMatchCount = live?.second ?: completedMatchCount
                        val liveState = live?.third ?: state
                        livePhase == RoomPhase.IN_MATCH &&
                            liveMatchCount == completedMatchCount &&
                            liveState.phase == BattleshipPhase.BATTLE &&
                            liveState.sequenceNumber == expectedSeq &&
                            liveState.activePlayerId == actingBotId
                    },
                    onResult = { pair ->
                        if (pair == null) return@launchOrRun
                        if (isActionPendingOrApplied(pair.first)) return@launchOrRun
                        val liveState = liveContextProvider?.invoke()?.third ?: state
                        val commitNowMs = liveNowMsProvider?.invoke() ?: nowMs
                        val minTs = maxOf(liveState.lastEventLogicalMs + 1L, commitNowMs)
                        val adjusted = when (val c = pair.second) {
                            is BattleshipCommand.UseSonar -> c.copy(nowLogicalMs = minTs)
                            is BattleshipCommand.FireSalvo -> c.copy(nowLogicalMs = minTs)
                            is BattleshipCommand.FireShot -> c.copy(nowLogicalMs = minTs)
                            else -> c
                        }
                        enqueueCommand(pair.first, BattleshipWireCodec.encodeToEnvelope(adjusted))
                    }
                )
            }

            BattleshipPhase.MATCH_FINISHED -> Unit
        }
    }

    fun reset() {
        lastObservedMatchKey = null
        moveTask.cancel()
    }
}
