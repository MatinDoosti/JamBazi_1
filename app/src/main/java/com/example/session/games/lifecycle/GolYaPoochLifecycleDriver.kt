package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.golyapooch.GolYaPoochBotAi
import com.example.game.golyapooch.GolYaPoochBotGuessAction
import com.example.game.golyapooch.GolYaPoochCommand
import com.example.game.golyapooch.GolYaPoochMatchState
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochWireCodec
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig
import kotlin.random.Random

/**
 * درایور چرخه حیات «گل یا پوچ» برای هماهنگی حرکات ربات‌ها و پیشرفت روان راندها در شبکه محلی (LAN).
 */
internal class GolYaPoochLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: GolYaPoochMatchState?,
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
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == GolYaPoochPhase.MATCH_FINISHED) {
            return
        }
        if (!isLeaderWithCommittedNoOp) return

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey
        val logicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)

        when (state.phase) {
            GolYaPoochPhase.HIDING -> {
                val botHider = state.hiderPlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: return
                val turnKey = "gp-hide:$matchKey:r${state.roundNumber}:s${state.sequenceNumber}"
                if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                        GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
                    }
                ) return
                val actionId = ActionId(
                    "gp-hide-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${botHider.value}|"
                )
                if (isActionPendingOrApplied(actionId)) return
                val safe = state.redactedForViewer(botHider)
                val handIdx = GolYaPoochBotAi.chooseHideHand(
                    redactedState = safe,
                    botPlayerId = botHider,
                    difficulty = botCoordinator.currentBotDifficulty(),
                    rng = Random(turnKey.hashCode().toLong())
                )
                enqueueCommand(actionId, GolYaPoochWireCodec.encodeToEnvelope(GolYaPoochCommand.HideGol(handIdx, logicalMs)))
            }

            GolYaPoochPhase.GUESSING -> {
                val botGuesser = state.guesserPlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: return
                val turnKey = "gp-guess:$matchKey:r${state.roundNumber}:s${state.sequenceNumber}"
                if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                        GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
                    }
                ) return
                val actionId = ActionId(
                    "gp-guess-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${botGuesser.value}|"
                )
                if (isActionPendingOrApplied(actionId)) return
                // امنیت ضدتقلب: ربات حدس‌زننده صرفاً نمای سانسورشده بدون `hiddenGolHandIndex` دریافت می‌کند!
                val safe = state.redactedForViewer(botGuesser)
                val cmd = when (
                    val action = GolYaPoochBotAi.chooseGuessAction(
                        redactedState = safe,
                        botPlayerId = botGuesser,
                        difficulty = botCoordinator.currentBotDifficulty(),
                        rng = Random(turnKey.hashCode().toLong())
                    )
                ) {
                    is GolYaPoochBotGuessAction.GuessGol -> {
                        if (action.useTakZarb) {
                            onBotEmoteEvent("gp-emote:$matchKey:s${state.sequenceNumber}", botGuesser, listOf("fire", "star"), nowMs)
                        }
                        GolYaPoochCommand.GuessGol(action.handIndex, action.useTakZarb, logicalMs)
                    }
                    is GolYaPoochBotGuessAction.EliminatePooch ->
                        GolYaPoochCommand.EliminatePooch(action.handIndex, logicalMs)
                }
                enqueueCommand(actionId, GolYaPoochWireCodec.encodeToEnvelope(cmd))
            }

            GolYaPoochPhase.REVEAL -> {
                val revealKey = "gp-next:$matchKey:s${state.sequenceNumber}"
                if (!botCoordinator.isTurnReady(revealKey, nowMs) {
                        if (GamePacingConfig.instantForTests) 0L else 2_400L
                    }
                ) return
                val leaderActor = state.seatOrder.firstOrNull() ?: return
                val actionId = ActionId(
                    "gp-next-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${leaderActor.value}|"
                )
                if (isActionPendingOrApplied(actionId)) return
                enqueueCommand(actionId, GolYaPoochWireCodec.encodeToEnvelope(GolYaPoochCommand.NextRound(logicalMs)))
            }

            GolYaPoochPhase.MATCH_FINISHED -> Unit
        }
    }

    fun reset() {
        lastObservedMatchKey = null
    }
}
