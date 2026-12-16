package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.dotsandboxes.EdgeOrientation
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilRoundPhase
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه چندبازی روی سوکت‌های TCP واقعی `127.0.0.1` با ۳ گره زنده [LiveSessionRuntimeController]:
 * ۱. ساخت اتاق با Phase 5 (X25519 + تأیید SAS ۶ رقمی فارسی + AEAD `JBS1`)
 * ۲. اجرای کامل یک مسابقه «اسم فامیل» (۱ راند) و بازگشت به لابی (`completedMatchCount == 1`)
 * ۳. تغییر بازی در همان اتاق به «نقطه و خط» (`۴×۴`) بدون قطع اتصال، بدون عضویت مجدد Raft و بدون SAS مجدد
 * ۴. اجرای کامل مسابقه «نقطه و خط» (تمام ۲۴ خط / ۹ خانه) توسط بازیکن صاحب نوبت روی هر گره واقعی
 * ۵. تأیید همگرایی بایت‌به‌بایت صفحه، امتیازها و رتبه‌بندی روی هر ۳ گره و بازگشت مجدد به لابی (`completedMatchCount == 2`)
 */
class MultiGameLoopbackTcpIntegrationTest {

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
        val sasA = a.uiState.value.pendingSasVerifications.first { it.peerId == b.localPeerId }
        val sasB = b.uiState.value.pendingSasVerifications.first { it.peerId == a.localPeerId }
        assertEquals(sasA.sasCode, sasB.sasCode)
        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    @Test
    fun threeLiveNodesSameOfflineRoom_playEsmFamilThenSwitchToDotsAndBoxesWithoutReconnectOrReSas() = runBlocking {
        val node1 = createLiveNode("mg-node-1")
        val node2 = createLiveNode("mg-node-2")
        val node3 = createLiveNode("mg-node-3")
        val allNodes = listOf(node1, node2, node3)
        val byPlayerId = allNodes.associateBy { it.localPlayerId }

        try {
            val roomId = RoomId("room-multigame-phase8")
            val esmConfig = EsmFamilConfig(
                categories = listOf("اسم"),
                totalRounds = 1,
                stopThreshold = 1,
                roundTimeLimitMs = null
            )

            // 1. Create room and join 2 peers over real 127.0.0.1 TCP + Phase 5 X25519/SAS/AEAD
            node1.createRoom(
                roomId = roomId,
                displayName = "علی",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = esmConfig.toRawConfigMap()
                )
            ).getOrThrow()

            awaitCondition(description = "node1 becomes leader in LOBBY") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = requireNotNull(node1.uiState.value.compactJoinCode)

            node2.joinByAddressOrCode(joinCode, "سارا").getOrThrow()
            node3.joinByAddressOrCode(joinCode, "رضا").getOrThrow()

            confirmPairwiseSas(node1, node2)
            confirmPairwiseSas(node1, node3)
            confirmPairwiseSas(node2, node3)

            awaitCondition(description = "all 3 nodes seated in LOBBY") {
                allNodes.all { n ->
                    n.uiState.value.roomState.phase == RoomPhase.LOBBY &&
                        n.uiState.value.roomState.activeParticipants.size == 3
                }
            }

            // 2. Play 1-round EsmFamil to completion
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 players ready for EsmFamil") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            awaitCondition(description = "all 3 nodes enter EsmFamil WRITING round 1") {
                allNodes.all { n ->
                    n.uiState.value.activeGameId == EsmFamilConstants.GAME_ID &&
                        n.uiState.value.activeEsmFamilState?.phase == EsmFamilRoundPhase.WRITING
                }
            }
            val letter = node1.uiState.value.activeEsmFamilState!!.currentRound!!.letter
            node1.updateLocalDraft("اسم", "${letter}مین")
            node2.updateLocalDraft("اسم", "${letter}ریا")
            node3.updateLocalDraft("اسم", "${letter}مید")
            node1.pressStop().getOrThrow()

            awaitCondition(description = "all 3 nodes reach EsmFamil REVIEW_AND_SCORING") {
                allNodes.all { n ->
                    n.uiState.value.activeEsmFamilState?.phase == EsmFamilRoundPhase.REVIEW_AND_SCORING
                }
            }
            allNodes.forEach { it.approveScores().getOrThrow() }
            awaitCondition(description = "all 3 nodes reach EsmFamil ROUND_RESULTS") {
                allNodes.all { n ->
                    n.uiState.value.activeEsmFamilState?.phase == EsmFamilRoundPhase.ROUND_RESULTS
                }
            }
            node1.advanceAfterRoundResults().getOrThrow()
            awaitCondition(description = "all 3 nodes reach EsmFamil MATCH_FINISHED") {
                allNodes.all { n ->
                    n.uiState.value.activeEsmFamilState?.phase == EsmFamilRoundPhase.MATCH_FINISHED
                }
            }

            // Return to lobby in same room
            node1.completeMatchReturnToLobby().getOrThrow()
            awaitCondition(description = "all 3 nodes back in LOBBY after EsmFamil") {
                allNodes.all { n ->
                    n.uiState.value.roomState.phase == RoomPhase.LOBBY &&
                        n.uiState.value.roomState.completedMatchCount == 1 &&
                        n.uiState.value.activeGameId == null
                }
            }

            // 3. Switch game to Dots & Boxes (4x4) in SAME offline room without reconnect or re-SAS!
            val connectedPeersBeforeSwitch = allNodes.map { it.uiState.value.verifiedPeers.map { p -> p.peerId }.toSet() }
            val dbConfig = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4, turnTimeLimitMs = null)
            node2.updateLobbySettings(
                LobbySettings(
                    selectedGameId = DotsAndBoxesConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = dbConfig.toRawConfigMap()
                )
            ).getOrThrow()

            awaitCondition(description = "all 3 nodes replicate Dots & Boxes lobby settings") {
                allNodes.all { n ->
                    n.uiState.value.roomState.settings?.selectedGameId == DotsAndBoxesConstants.GAME_ID &&
                        n.uiState.value.roomState.activeParticipants.all { !it.isReady }
                }
            }
            // Verify zero new SAS prompts and identical connected peers
            allNodes.forEachIndexed { idx, n ->
                assertTrue("No re-SAS allowed on game switch", n.uiState.value.pendingSasVerifications.isEmpty())
                assertEquals(
                    "All peers must remain connected without reconnect",
                    connectedPeersBeforeSwitch[idx],
                    n.uiState.value.verifiedPeers.map { p -> p.peerId }.toSet()
                )
            }

            // 4. Re-ready all 3 players and start Dots & Boxes
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 players ready for Dots & Boxes") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node3.startGame().getOrThrow()

            awaitCondition(description = "all 3 nodes enter Dots & Boxes PLAYING") {
                allNodes.all { n ->
                    n.uiState.value.roomState.phase == RoomPhase.IN_MATCH &&
                        n.uiState.value.activeGameId == DotsAndBoxesConstants.GAME_ID &&
                        n.uiState.value.activeDotsAndBoxesState?.phase == DotsAndBoxesPhase.PLAYING
                }
            }

            // 5. Play all 24 edges of the 4x4 grid, each move submitted by the real turn-owner node!
            val allEdges = buildList {
                for (r in 0 until dbConfig.dotsRows) {
                    for (c in 0 until dbConfig.dotsCols - 1) add(BoardEdge(EdgeOrientation.HORIZONTAL, r, c))
                }
                for (r in 0 until dbConfig.dotsRows - 1) {
                    for (c in 0 until dbConfig.dotsCols) add(BoardEdge(EdgeOrientation.VERTICAL, r, c))
                }
            }
            assertEquals(24, allEdges.size)

            allEdges.forEachIndexed { idx, edge ->
                val expectedMoveCount = idx + 1
                val currentTurnPlayerId = requireNotNull(
                    node1.uiState.value.activeDotsAndBoxesState?.currentTurnPlayerId
                )
                val actorNode = requireNotNull(byPlayerId[currentTurnPlayerId])

                // Wait until the actor node itself sees it is its turn before claiming
                awaitCondition(description = "actor ${actorNode.localPlayerId.value} sees its turn for move $expectedMoveCount") {
                    actorNode.uiState.value.activeDotsAndBoxesState?.currentTurnPlayerId == currentTurnPlayerId
                }

                actorNode.claimDotsAndBoxesEdge(edge).getOrThrow()

                awaitCondition(description = "move $expectedMoveCount replicated to all 3 nodes") {
                    allNodes.all { n ->
                        (n.uiState.value.activeDotsAndBoxesState?.moveCount ?: 0) >= expectedMoveCount
                    }
                }
            }

            // 6. Verify byte-for-byte convergence of final board, scores, and standings across all 3 nodes
            awaitCondition(description = "all 3 nodes reach Dots & Boxes MATCH_FINISHED") {
                allNodes.all { n ->
                    n.uiState.value.activeDotsAndBoxesState?.phase == DotsAndBoxesPhase.MATCH_FINISHED
                }
            }

            val final1 = requireNotNull(node1.uiState.value.activeDotsAndBoxesState)
            val final2 = requireNotNull(node2.uiState.value.activeDotsAndBoxesState)
            val final3 = requireNotNull(node3.uiState.value.activeDotsAndBoxesState)

            assertEquals(9, final1.claimedBoxesCount)
            assertEquals(0, final1.remainingBoxesCount)
            assertEquals(9, final1.scores.values.sum())
            assertEquals(final1.horizontalEdges, final2.horizontalEdges)
            assertEquals(final1.horizontalEdges, final3.horizontalEdges)
            assertEquals(final1.verticalEdges, final2.verticalEdges)
            assertEquals(final1.verticalEdges, final3.verticalEdges)
            assertEquals(final1.boxOwners, final2.boxOwners)
            assertEquals(final1.boxOwners, final3.boxOwners)
            assertEquals(final1.scores, final2.scores)
            assertEquals(final1.scores, final3.scores)
            assertEquals(final1.standings, final2.standings)
            assertEquals(final1.standings, final3.standings)

            // 7. Return to lobby again -> completedMatchCount == 2, still zero re-SAS!
            node2.completeMatchReturnToLobby().getOrThrow()
            awaitCondition(description = "all 3 nodes back in LOBBY after Dots & Boxes") {
                allNodes.all { n ->
                    n.uiState.value.roomState.phase == RoomPhase.LOBBY &&
                        n.uiState.value.roomState.completedMatchCount == 2 &&
                        n.uiState.value.activeGameId == null
                }
            }
            allNodes.forEach { n ->
                assertNull(n.uiState.value.activeGameId)
                assertEquals(DotsAndBoxesPhase.MATCH_FINISHED, n.uiState.value.activeDotsAndBoxesState?.phase)
                assertNotNull(n.uiState.value.roomState.settings)
                assertTrue(n.uiState.value.pendingSasVerifications.isEmpty())
            }
        } finally {
            allNodes.forEach { runCatching { it.shutdown() } }
        }
    }
}
