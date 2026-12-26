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
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig
import kotlin.random.Random

/**
 * درایور چرخه حیات «نبرد دریایی» برای هماهنگی چیدمان هوشمند و شلیک‌های ربات در اتاق‌های شبکه محلی.
 *
 * تمام تصمیمات ربات فقط از روی نمای سانسورشده صفحه بازیکن (`redactedForOpponent(false)`) گرفته می‌شوند.
 */
internal class BattleshipLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null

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
        ) -> Unit
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == BattleshipPhase.MATCH_FINISHED) {
            return
        }
        if (!isLeaderWithCommittedNoOp) return

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey

        when (state.phase) {
            BattleshipPhase.PLACEMENT -> {
                val botToPlace = listOf(state.playerOneId, state.playerTwoId)
                    .firstOrNull { BotPlayerCatalog.isBotPlayerId(it) && !state.boardOf(it).isReady }
                    ?: return
                val actionId = ActionId("bs-place-${roomId.value}-m$completedMatchCount-actor:${botToPlace.value}|")
                if (isActionPendingOrApplied(actionId)) return
                val rng = Random((matchKey + botToPlace.value).hashCode().toLong())
                val fleet = BattleshipBotAi.placeFleetSmart(state.config, rng)
                val cmd = BattleshipCommand.SubmitPlacement(
                    ships = fleet,
                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                )
                enqueueCommand(actionId, BattleshipWireCodec.encodeToEnvelope(cmd))
            }

            BattleshipPhase.BATTLE -> {
                val actingBotId = state.activePlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: return
                val opponentId = state.opponentOf(actingBotId) ?: return
                val turnKey = "bs:$matchKey:s${state.sequenceNumber}:b${actingBotId.value}"
                if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                        GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
                    }
                ) return

                val difficulty = botCoordinator.currentBotDifficulty()
                val rng = Random(turnKey.hashCode().toLong())
                val safeEnemyView = state.boardOf(opponentId).redactedForOpponent(revealAll = false)
                val ownCharges = state.boardOf(actingBotId).sonarChargesRemaining

                // Optional smart Radar Sonar scan before firing
                val sonarTarget = BattleshipBotAi.chooseSonarTarget(
                    config = state.config,
                    enemyView = safeEnemyView,
                    ownSonarCharges = ownCharges,
                    difficulty = difficulty,
                    rng = rng
                )
                if (sonarTarget != null) {
                    val sonarActionId = ActionId(
                        "bs-sonar-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${actingBotId.value}|"
                    )
                    if (!isActionPendingOrApplied(sonarActionId)) {
                        enqueueCommand(
                            sonarActionId,
                            BattleshipWireCodec.encodeToEnvelope(
                                BattleshipCommand.UseSonar(
                                    centerRow = sonarTarget.row,
                                    centerCol = sonarTarget.col,
                                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                                )
                            )
                        )
                    }
                    return
                }

                // Trigger playful emote if bot just landed a sinking blow
                val lastEv = state.lastEvent
                if (lastEv != null && lastEv.actorPlayerId == actingBotId &&
                    lastEv.shots.any { it.outcome == BattleshipShotOutcome.SUNK }
                ) {
                    onBotEmoteEvent(
                        "bs-emote:$matchKey:s${state.sequenceNumber}",
                        actingBotId,
                        listOf("fire", "cool"),
                        nowMs
                    )
                }

                if (state.config.variant.isSalvo) {
                    val count = state.currentSalvoCount(actingBotId)
                    val targets = BattleshipBotAi.chooseSalvoTargets(
                        config = state.config,
                        enemyView = safeEnemyView,
                        shotCount = count,
                        difficulty = difficulty,
                        rng = rng
                    )
                    if (targets.isEmpty()) return
                    val actionId = ActionId(
                        "bs-salvo-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${actingBotId.value}|"
                    )
                    if (!isActionPendingOrApplied(actionId)) {
                        enqueueCommand(
                            actionId,
                            BattleshipWireCodec.encodeToEnvelope(
                                BattleshipCommand.FireSalvo(
                                    targets = targets,
                                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                                )
                            )
                        )
                    }
                } else {
                    val shot = BattleshipBotAi.chooseShot(
                        config = state.config,
                        enemyView = safeEnemyView,
                        difficulty = difficulty,
                        rng = rng
                    ) ?: return
                    val actionId = ActionId(
                        "bs-shot-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${actingBotId.value}|"
                    )
                    if (!isActionPendingOrApplied(actionId)) {
                        enqueueCommand(
                            actionId,
                            BattleshipWireCodec.encodeToEnvelope(
                                BattleshipCommand.FireShot(
                                    row = shot.row,
                                    col = shot.col,
                                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                                )
                            )
                        )
                    }
                }
            }

            BattleshipPhase.MATCH_FINISHED -> Unit
        }
    }

    fun reset() {
        lastObservedMatchKey = null
    }
}
