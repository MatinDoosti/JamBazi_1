package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.tajershahr.TajerShahrState
import com.example.game.tajershahr.TajerTurnPhase
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.RaftTimingConfig
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه واقعی LAN برای «تاجرشهر» روی ۲ گره زنده [LiveSessionRuntimeController] با TCP واقعی:
 * - ساخت اتاق `tajer_shahr`، اتصال مهمان، تأیید متقابل SAS و شروع مسابقه
 * - همگرایی اولیه دقیق روی هر دو گره (بازیکنان، نقدینگی، ترتیب کارت‌ها، `rngState` و `activePlayerIndex`)
 * - رد صریح دستور خارج از نوبت (`rollTajerShahrDice`) بدون تغییر وضعیت
 * - اجرای کامل نوبت اول (با پشتیبانی از جفت، خرید/رد ملک، یا تسویه بدهی) و تحویل نوبت به بازیکن دوم
 * - اجرای کامل نوبت دوم و همگرایی دوطرفه کامل روی هر دو گره
 */
class TajerShahrLanIntegrationTest {

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private fun createLiveNode(alias: String): LiveSessionRuntimeController {
        val keyStore = InMemoryIdentityStore()
        val identityHandle = keyStore.getOrCreateIdentity(alias, IdentityKeyAlgorithm.ED25519)
        val transport = TcpLocalPeerTransport(
            TcpTransportConfig(
                bindHost = "127.0.0.1",
                preferredPort = 0,
                advertisedHostOverride = "127.0.0.1",
                connectTimeoutMs = 3_000,
                readTimeoutMs = 10_000
            )
        )
        return LiveSessionRuntimeController(
            transport = transport,
            gameRegistry = DefaultGameRegistry.create(),
            localIdentityHandle = identityHandle,
            timingConfig = fastTiming,
            tickIntervalMs = 20L
        )
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 10_000L,
        pollMs: Long = 20L,
        description: String,
        predicate: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(pollMs)
        }
        throw AssertionError("Timed out after ${timeoutMs}ms waiting for: $description")
    }

    private suspend fun confirmPairwiseSas(
        a: LiveSessionRuntimeController,
        b: LiveSessionRuntimeController
    ) {
        awaitCondition(description = "pending SAS on ${a.localPeerId.value} for ${b.localPeerId.value}") {
            a.uiState.value.pendingSasVerifications.any { it.peerId == b.localPeerId }
        }
        awaitCondition(description = "pending SAS on ${b.localPeerId.value} for ${a.localPeerId.value}") {
            b.uiState.value.pendingSasVerifications.any { it.peerId == a.localPeerId }
        }
        val sasOnA = a.uiState.value.pendingSasVerifications.first { it.peerId == b.localPeerId }
        val sasOnB = b.uiState.value.pendingSasVerifications.first { it.peerId == a.localPeerId }
        assertEquals(sasOnA.sasCode, sasOnB.sasCode)
        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    private suspend fun completeCurrentPlayerTurnOverLan(
        allNodes: List<LiveSessionRuntimeController>,
        expectedActorPlayerId: String
    ) {
        var safetySteps = 0
        while (safetySteps < 20) {
            val cur = allNodes.first().uiState.value.activeTajerShahrState!!
            if (cur.phase == TajerTurnPhase.MATCH_FINISHED) return
            val activeId = cur.activePlayer!!.playerId
            if (activeId != expectedActorPlayerId) return

            val actorNode = allNodes.first { it.localPlayerId.value == activeId }
            val prevPhase = cur.phase
            val prevTurn = cur.turnNumber
            val prevRng = cur.rngState
            val prevProps = cur.properties
            val prevEvent = cur.lastEvent

            when (cur.phase) {
                TajerTurnPhase.AWAITING_ROLL -> {
                    actorNode.rollTajerShahrDice().getOrThrow()
                }
                TajerTurnPhase.AWAITING_BUY_DECISION -> {
                    val price = cur.pendingBuyTileIndex?.let {
                        com.example.game.tajershahr.TajerShahrBoardAndDecks.tileAt(it).price
                    } ?: Int.MAX_VALUE
                    if (cur.activePlayer!!.cash >= price) {
                        actorNode.buyTajerShahrProperty().getOrThrow()
                    } else {
                        actorNode.skipBuyTajerShahrProperty().getOrThrow()
                    }
                }
                TajerTurnPhase.AWAITING_DEBT_RESOLUTION -> {
                    val debt = cur.pendingDebt!!
                    if (cur.activePlayer!!.cash >= debt.amount) {
                        actorNode.payTajerShahrDebt().getOrThrow()
                    } else {
                        actorNode.declareTajerShahrBankruptcy().getOrThrow()
                    }
                }
                TajerTurnPhase.AWAITING_AUCTION -> {
                    val bidderId = cur.pendingAuction!!.currentBidderId!!
                    val bidderNode = allNodes.first { it.localPlayerId.value == bidderId }
                    bidderNode.passTajerShahrAuction().getOrThrow()
                }
                TajerTurnPhase.AWAITING_TRADE_RESPONSE -> {
                    val targetId = cur.pendingTrade!!.targetPlayerId
                    val targetNode = allNodes.first { it.localPlayerId.value == targetId }
                    targetNode.rejectTajerShahrTrade().getOrThrow()
                }
                TajerTurnPhase.AWAITING_END_TURN -> {
                    actorNode.endTajerShahrTurn().getOrThrow()
                }
                TajerTurnPhase.MATCH_FINISHED -> return
            }

            awaitCondition(description = "step $safetySteps replicates identically across both nodes") {
                allNodes.all { n ->
                    val ts = n.uiState.value.activeTajerShahrState ?: return@all false
                    ts.phase != prevPhase ||
                        ts.turnNumber != prevTurn ||
                        ts.rngState != prevRng ||
                        ts.properties != prevProps ||
                        ts.lastEvent != prevEvent
                }
            }
            safetySteps++
        }
        throw AssertionError("Turn for $expectedActorPlayerId did not hand off within 20 steps")
    }

    private fun assertStatesConverged(a: TajerShahrState, b: TajerShahrState) {
        assertEquals(a.players, b.players)
        assertEquals(a.properties, b.properties)
        assertEquals(a.activePlayerIndex, b.activePlayerIndex)
        assertEquals(a.phase, b.phase)
        assertEquals(a.roundNumber, b.roundNumber)
        assertEquals(a.turnNumber, b.turnNumber)
        assertEquals(a.chanceDeckOrder, b.chanceDeckOrder)
        assertEquals(a.treasuryDeckOrder, b.treasuryDeckOrder)
        assertEquals(a.rngState, b.rngState)
        assertEquals(a.lastEvent, b.lastEvent)
    }

    @Test
    fun twoLiveNodesOverLoopbackTcp_convergeEnforceTurnOrderAndReplicateBothTurns() = runBlocking {
        val node1 = createLiveNode("ts-node-1")
        val node2 = createLiveNode("ts-node-2")
        val allNodes = listOf(node1, node2)

        try {
            val rules = TajerRulesConfig(startingCash = 1500, maxRounds = 15, goSalary = 200)
            val lobbySettings = LobbySettings(
                selectedGameId = TajerShahrConstants.GAME_ID,
                customOptions = rules.toRawConfigMap()
            )
            val roomId = RoomId("room-tajer-shahr-44c")

            node1.createRoom(
                roomId = roomId,
                displayName = "سارا",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = lobbySettings
            ).getOrThrow()

            awaitCondition(description = "node1 initializes LOBBY as leader") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }

            val joinCode = node1.uiState.value.compactJoinCode
            assertNotNull("Compact join code must be generated", joinCode)

            node2.joinByAddressOrCode(joinCode!!, "علی").getOrThrow()
            confirmPairwiseSas(node1, node2)

            awaitCondition(description = "both nodes see 2 participants and 1 verified peer") {
                allNodes.all { n ->
                    n.uiState.value.roomState.participants.size == 2 &&
                        n.uiState.value.verifiedPeers.size == 1
                }
            }

            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "both players marked ready") {
                allNodes.all { n -> n.uiState.value.roomState.participants.values.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            awaitCondition(description = "both nodes enter TajerShahr AWAITING_ROLL") {
                allNodes.all { n ->
                    val ts = n.uiState.value.activeTajerShahrState
                    ts != null && ts.phase == TajerTurnPhase.AWAITING_ROLL && ts.players.size == 2
                }
            }

            val initial1 = node1.uiState.value.activeTajerShahrState!!
            val initial2 = node2.uiState.value.activeTajerShahrState!!
            assertStatesConverged(initial1, initial2)

            val firstActorId = initial1.activePlayer!!.playerId
            val outOfTurnNode = allNodes.first { it.localPlayerId.value != firstActorId }

            // Out-of-turn peer command MUST be rejected without mutating state
            val rejected = outOfTurnNode.rollTajerShahrDice()
            assertTrue("Out-of-turn RollDice must be rejected", rejected.isFailure)
            delay(120L)
            assertStatesConverged(initial1, node1.uiState.value.activeTajerShahrState!!)
            assertStatesConverged(initial1, node2.uiState.value.activeTajerShahrState!!)

            // First peer completes full turn (including doubles / buy / debt if triggered)
            completeCurrentPlayerTurnOverLan(allNodes, firstActorId)
            val afterTurn1A = node1.uiState.value.activeTajerShahrState!!
            val afterTurn1B = node2.uiState.value.activeTajerShahrState!!
            assertStatesConverged(afterTurn1A, afterTurn1B)
            assertTrue("Turn number must advance after first peer turn", afterTurn1A.turnNumber >= 2)

            val secondActorId = afterTurn1A.activePlayer!!.playerId
            assertTrue("Active player must hand off to the other peer", secondActorId != firstActorId)

            // Second peer completes full turn back over TCP
            completeCurrentPlayerTurnOverLan(allNodes, secondActorId)
            val afterTurn2A = node1.uiState.value.activeTajerShahrState!!
            val afterTurn2B = node2.uiState.value.activeTajerShahrState!!
            assertStatesConverged(afterTurn2A, afterTurn2B)
            assertTrue("Turn number must advance after second peer turn", afterTurn2A.turnNumber >= 3)
            // Verify second peer's state also matches round 2 and clean teardown runs in finally
            assertEquals("Round 2 must begin after both players finish", 2, afterTurn2A.roundNumber)
            assertEquals(afterTurn2A.roundNumber, afterTurn2B.roundNumber)
        } finally {
            allNodes.forEach { runCatching { it.shutdown() } }
        }
    }
}
