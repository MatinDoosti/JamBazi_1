package com.example.transport.relay

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNarePhase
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
import com.example.session.LiveSessionRuntimeController
import com.example.transport.DiscoveredRoom
import com.example.transport.PeerEndpointAddress
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه واقعی `LiveSessionRuntimeController` روی سرور رله بدون دانش [JamBaziRelayServer]:
 * ۱. ۲ گره (میزبان + مهمان) برای بازی «تاجرشهر» با دست‌دادن کامل `Ed25519/X25519 + SAS + AEAD JBS1 + Raft`
 *    و اجرای یک نوبت کامل و همگرایی دقیق وضعیت.
 * ۲. ۳ گره (میزبان + ۲ مهمان) برای بازی «شعر یادت نره» با تأیید مسیریابی چندمهمانه و اعلان قطع مهمان ۲.
 */
class OnlineRelaySessionIntegrationTest {

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 55L,
        minElectionTimeoutMs = 180L,
        maxElectionTimeoutMs = 340L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private fun createRelayNode(alias: String, relayPort: Int): LiveSessionRuntimeController {
        val keyStore = InMemoryIdentityStore()
        val identityHandle = keyStore.getOrCreateIdentity(alias, IdentityKeyAlgorithm.ED25519)
        val transport = OnlineRelayPeerTransport(
            config = RelayEndpointConfig(
                host = "127.0.0.1",
                port = relayPort,
                useTls = false,
                connectTimeoutMs = 4_000,
                heartbeatIntervalMs = 10_000L,
                readTimeoutMs = 20_000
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
        timeoutMs: Long = 12_000L,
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

    private fun assertTajerConverged(a: TajerShahrState, b: TajerShahrState) {
        assertEquals(a.players, b.players)
        assertEquals(a.properties, b.properties)
        assertEquals(a.activePlayerIndex, b.activePlayerIndex)
        assertEquals(a.phase, b.phase)
        assertEquals(a.turnNumber, b.turnNumber)
        assertEquals(a.rngState, b.rngState)
        assertEquals(a.chanceDeckOrder, b.chanceDeckOrder)
        assertEquals(a.treasuryDeckOrder, b.treasuryDeckOrder)
    }

    @Test
    fun twoLiveNodesOverZeroKnowledgeRelay_fullTajerShahrTurnConvergesIdentically() = runBlocking {
        val server = JamBaziRelayServer(bindHost = "127.0.0.1", port = 0, maxRooms = 10, maxPeersPerRoom = 6)
        val boundPort = server.start()
        val host = createRelayNode("relay-ts-host", boundPort)
        val guest = createRelayNode("relay-ts-guest", boundPort)
        val allNodes = listOf(host, guest)

        try {
            val rules = TajerRulesConfig(startingCash = 1500, maxRounds = 15, goSalary = 200)
            val roomId = RoomId("online-ts-45a")

            host.createRoom(
                roomId = roomId,
                displayName = "میزبان",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(
                    selectedGameId = TajerShahrConstants.GAME_ID,
                    customOptions = rules.toRawConfigMap()
                )
            ).getOrThrow()

            awaitCondition(description = "host initializes LOBBY as leader over relay") {
                val st = host.uiState.value
                st.roomState.phase == RoomPhase.LOBBY &&
                    st.technicalRaftLeaderId == host.localNodeId &&
                    RelayProtocolCodec.normalizeRoomCode(st.compactJoinCode.orEmpty()) != null
            }

            val roomCode = host.uiState.value.compactJoinCode!!
            assertNotNull("Host must obtain 6-digit relay room code", RelayProtocolCodec.normalizeRoomCode(roomCode))

            val relayAddr = PeerEndpointAddress.RelayRoomAddress(
                relayHost = "127.0.0.1",
                relayPort = boundPort,
                roomCode = roomCode,
                useTls = false
            )
            guest.joinDiscoveredRoom(
                room = DiscoveredRoom(
                    roomId = roomId,
                    roomDisplayName = "اتاق آنلاین",
                    endpointAddress = relayAddr,
                    protocolVersion = 1,
                    discoveredAtMs = 0L
                ),
                displayName = "مهمان"
            ).getOrThrow()

            confirmPairwiseSas(host, guest)

            awaitCondition(description = "both nodes see 2 participants over relay") {
                allNodes.all { n ->
                    n.uiState.value.roomState.participants.size == 2 &&
                        n.uiState.value.verifiedPeers.size == 1
                }
            }

            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "both players ready") {
                allNodes.all { n -> n.uiState.value.roomState.participants.values.all { it.isReady } }
            }
            host.startGame().getOrThrow()

            awaitCondition(description = "both nodes enter TajerShahr AWAITING_ROLL") {
                allNodes.all { n ->
                    val ts = n.uiState.value.activeTajerShahrState
                    ts != null && ts.phase == TajerTurnPhase.AWAITING_ROLL && ts.players.size == 2
                }
            }

            val initHost = host.uiState.value.activeTajerShahrState!!
            val initGuest = guest.uiState.value.activeTajerShahrState!!
            assertTajerConverged(initHost, initGuest)

            // Execute first full turn over the zero-knowledge relay
            val firstActorId = initHost.activePlayer!!.playerId
            var steps = 0
            while (steps < 20) {
                val cur = host.uiState.value.activeTajerShahrState!!
                if (cur.phase == TajerTurnPhase.MATCH_FINISHED || cur.activePlayer!!.playerId != firstActorId) break
                val actor = allNodes.first { it.localPlayerId.value == firstActorId }
                val prevPhase = cur.phase
                val prevTurn = cur.turnNumber
                val prevRng = cur.rngState
                val prevEvent = cur.lastEvent

                when (cur.phase) {
                    TajerTurnPhase.AWAITING_ROLL -> actor.rollTajerShahrDice().getOrThrow()
                    TajerTurnPhase.AWAITING_BUY_DECISION -> actor.skipBuyTajerShahrProperty().getOrThrow()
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
                    TajerTurnPhase.AWAITING_DEBT_RESOLUTION -> {
                        val debt = cur.pendingDebt!!
                        if (cur.activePlayer!!.cash >= debt.amount) {
                            actor.payTajerShahrDebt().getOrThrow()
                        } else {
                            actor.declareTajerShahrBankruptcy().getOrThrow()
                        }
                    }
                    TajerTurnPhase.AWAITING_END_TURN -> actor.endTajerShahrTurn().getOrThrow()
                    TajerTurnPhase.MATCH_FINISHED -> break
                }
                awaitCondition(description = "relay step $steps replicates") {
                    allNodes.all { n ->
                        val ts = n.uiState.value.activeTajerShahrState ?: return@all false
                        ts.phase != prevPhase || ts.turnNumber != prevTurn || ts.rngState != prevRng || ts.lastEvent != prevEvent
                    }
                }
                steps++
            }

            val afterHost = host.uiState.value.activeTajerShahrState!!
            val afterGuest = guest.uiState.value.activeTajerShahrState!!
            assertTajerConverged(afterHost, afterGuest)
            assertTrue("Turn must advance after first relay turn", afterHost.turnNumber >= 2)
        } finally {
            allNodes.forEach { runCatching { it.shutdown() } }
            server.stop()
        }
    }

    @Test
    fun threeLiveNodesOverZeroKnowledgeRelay_multiGuestRoutingAndDisconnectPropagation() = runBlocking {
        val server = JamBaziRelayServer(bindHost = "127.0.0.1", port = 0, maxRooms = 10, maxPeersPerRoom = 6)
        val boundPort = server.start()
        val host = createRelayNode("relay-3p-host", boundPort)
        val guest1 = createRelayNode("relay-3p-g1", boundPort)
        val guest2 = createRelayNode("relay-3p-g2", boundPort)
        val allNodes = listOf(host, guest1, guest2)

        try {
            val roomId = RoomId("online-3p-syn-45a")
            host.createRoom(
                roomId = roomId,
                displayName = "میزبان",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(selectedGameId = SherYadetNareConstants.GAME_ID)
            ).getOrThrow()

            awaitCondition(description = "host creates 3-player online room") {
                val st = host.uiState.value
                st.roomState.phase == RoomPhase.LOBBY &&
                    RelayProtocolCodec.normalizeRoomCode(st.compactJoinCode.orEmpty()) != null
            }

            val roomCode = host.uiState.value.compactJoinCode!!
            val relayAddr = PeerEndpointAddress.RelayRoomAddress(
                relayHost = "127.0.0.1",
                relayPort = boundPort,
                roomCode = roomCode,
                useTls = false
            )

            guest1.joinDiscoveredRoom(
                DiscoveredRoom(roomId, "اتاق ۳نفره", relayAddr, 1, 0L),
                displayName = "مهمان۱"
            ).getOrThrow()
            confirmPairwiseSas(host, guest1)

            guest2.joinDiscoveredRoom(
                DiscoveredRoom(roomId, "اتاق ۳نفره", relayAddr, 1, 0L),
                displayName = "مهمان۲"
            ).getOrThrow()
            confirmPairwiseSas(host, guest2)

            awaitCondition(description = "host sees 2 verified guests in 3-node room") {
                host.uiState.value.verifiedPeers.size == 2 &&
                    host.uiState.value.roomState.participants.size == 3
            }

            // All 3 ready -> start Sher Yadet Nare over the star relay
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 players marked ready") {
                host.uiState.value.roomState.participants.values.all { it.isReady }
            }
            host.startGame().getOrThrow()

            awaitCondition(description = "host and both guests enter SherYadetNare AWAITING_ANSWER") {
                allNodes.all { n ->
                    n.uiState.value.activeSherYadetNareState?.phase == SherYadetNarePhase.AWAITING_ANSWER
                }
            }

            // Disconnect guest2 -> host must observe peer removal cleanly
            guest2.shutdown()
            awaitCondition(description = "host observes guest2 disconnect via relay PeerLeft") {
                host.uiState.value.verifiedPeers.size == 1
            }
        } finally {
            allNodes.forEach { runCatching { it.shutdown() } }
            server.stop()
        }
    }
}
