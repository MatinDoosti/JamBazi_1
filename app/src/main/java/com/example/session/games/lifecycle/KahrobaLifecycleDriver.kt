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
import com.example.session.games.OffloadedBotTask
import com.example.session.games.SessionBotCoordinator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.random.Random

/**
 * درایور چرخه حیات «کهربا» روی شبکه محلی (LAN).
 * محاسبات AI روی [computeDispatcher] اجرا می‌شوند تا actor و تایمرهای Raft مسدود نشوند.
 */
internal class KahrobaLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private var lastObservedMatchKey: String? = null
    private val moveTask = OffloadedBotTask<KahrobaCommand?>(computeDispatcher)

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
        ) -> Unit,
        computeScope: CoroutineScope? = null,
        liveContextProvider: (() -> Triple<RoomPhase, Int, KahrobaMatchState?>)? = null,
        isStillLeaderWithNoOp: (() -> Boolean)? = null,
        liveNowMsProvider: (() -> Long)? = null
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == KahrobaPhase.MATCH_FINISHED) {
            moveTask.cancel()
            return
        }
        if (!isLeaderWithCommittedNoOp) {
            moveTask.cancel()
            return
        }

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey

        // Any qualifying bot can claim its earned noble out-of-turn before the match ends.
        if (!state.variant.usesCities && state.availableNobles.isNotEmpty()) {
            val qualifyingBot = state.players.firstOrNull { p ->
                BotPlayerCatalog.isBotPlayerId(p.playerId) &&
                    p.visitedNobles.isEmpty() &&
                    state.availableNobles.any { p.meetsNoble(it) }
            }
            if (qualifyingBot != null) {
                val noble = state.availableNobles
                    .filter { qualifyingBot.meetsNoble(it) }
                    .maxByOrNull { it.requiredBonuses.values.sum() }
                if (noble != null) {
                    val nobleActionId = ActionId(
                        "kh-noble-${roomId.value}-m$completedMatchCount-s${state.sequenceNumber}-actor:${qualifyingBot.playerId.value}|"
                    )
                    if (!isActionPendingOrApplied(nobleActionId)) {
                        enqueueCommand(
                            nobleActionId,
                            KahrobaWireCodec.encodeToEnvelope(
                                KahrobaCommand.SelectNoble(
                                    nobleId = noble.id,
                                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                                )
                            )
                        )
                        return
                    }
                }
            }
        }

        val activeBot = state.activePlayer ?: run {
            moveTask.cancel()
            return
        }
        if (!BotPlayerCatalog.isBotPlayerId(activeBot.playerId)) {
            moveTask.cancel()
            return
        }

        val speed = botCoordinator.currentAnimationSpeed()
        val difficulty = botCoordinator.currentBotDifficulty()
        val expectedSeq = state.sequenceNumber
        val expectedBotId = activeBot.playerId
        val turnKey = "kh-bot:$matchKey:s$expectedSeq:${expectedBotId.value}"
        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                KahrobaBotAi.turnThinkDelayMs(difficulty, speed)
            }
        ) return

        val actionId = ActionId(
            "kh-bot-${roomId.value}-m$completedMatchCount-s$expectedSeq-actor:${expectedBotId.value}|"
        )
        if (isActionPendingOrApplied(actionId)) return

        val seed = turnKey.hashCode().toLong()
        moveTask.launchOrRun(
            key = turnKey,
            actorScope = computeScope,
            compute = {
                KahrobaBotAi.chooseNextAction(
                    state = state,
                    botPlayerId = expectedBotId,
                    difficulty = difficulty,
                    isPaused = false,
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
                    liveState.phase != KahrobaPhase.MATCH_FINISHED &&
                    liveState.sequenceNumber == expectedSeq &&
                    liveState.activePlayer?.playerId == expectedBotId &&
                    !isActionPendingOrApplied(actionId)
            },
            onResult = { cmd ->
                if (cmd == null) return@launchOrRun
                val liveState = liveContextProvider?.invoke()?.third ?: state
                val commitNowMs = liveNowMsProvider?.invoke() ?: nowMs
                if (cmd is KahrobaCommand.PurchaseBoardCard || cmd is KahrobaCommand.PurchaseReservedCard) {
                    if (liveState.lastEvent.kind == KahrobaEventKind.NOBLE_VISITED) {
                        onBotEmoteEvent(
                            "kh-emote:$matchKey:s$expectedSeq",
                            expectedBotId,
                            listOf("star", "crown"),
                            commitNowMs
                        )
                    }
                }
                enqueueCommand(actionId, KahrobaWireCodec.encodeToEnvelope(cmd))
            }
        )
    }

    fun reset() {
        lastObservedMatchKey = null
        moveTask.cancel()
    }
}
