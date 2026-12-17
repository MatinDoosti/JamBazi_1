package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargDealGenerator
import com.example.game.chaharbarg.ChaharBargMode
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargTeamId
import com.example.game.core.HpkeHiddenStateSealerHook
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
 * آزمون یکپارچه ۴ گره واقعی [LiveSessionRuntimeController] روی سوکت‌های TCP `127.0.0.1` برای بازی «چهاربرگ / پاسور»:
 * - تشکیل تیم‌های ۲ به ۲ ضربدری روی کانال رمزنگاری‌شده فاز ۵ (X25519 + SAS + AEAD `JBS1`)
 * - تغییر بازی به `chahar_barg` در لابی و پخش محرمانه موج ۱ بدون سرباز روی زمین
 * - اثبات انزوای HPKE بین بازیکنان، اجرای کامل تمام ۳ موج ۵۲ برگی (۴۸ حرکت واقعی روی TCP)
 *   تا همگرایی کلاستر روی `MATCH_FINISHED` با جدول امتیازات ۲۰+سور، و بازگشت تمیز به لابی با پاک‌سازی RAM.
 */
class ChaharBargLoopbackTcpIntegrationTest {

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private fun createLiveNode(alias: String): LiveSessionRuntimeController {
        val keyStore = InMemoryIdentityStore()
        val identityHandle = keyStore.getOrCreateIdentity(alias, IdentityKeyAlgorithm.ED25519)
        val hpkeKeyPair = keyStore.getOrCreateHpkeKeyPair("hpke-$alias")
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
            localHpkeKeyPair = hpkeKeyPair,
            timingConfig = fastTiming,
            tickIntervalMs = 20L
        )
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 20_000L,
        pollMs: Long = 20L,
        description: String,
        diagnostics: (() -> String)? = null,
        predicate: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(pollMs)
        }
        val extra = diagnostics?.invoke()?.let { " | state=$it" } ?: ""
        throw AssertionError("Timed out after ${timeoutMs}ms waiting for: $description$extra")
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
    fun fourLiveNodes2v2OverTcp_playsFullThreeWave52CardHand_toVerifiedResultsAndLobbyReturn() = runBlocking {
        val node1 = createLiveNode("cb-tcp-1")
        val node2 = createLiveNode("cb-tcp-2")
        val node3 = createLiveNode("cb-tcp-3")
        val node4 = createLiveNode("cb-tcp-4")
        val allNodes = listOf(node1, node2, node3, node4)

        try {
            val roomId = RoomId("room-cb-tcp-p13")
            val initialLobby = LobbySettings(
                selectedGameId = "esm_famil",
                maxPlayers = 8,
                minPlayersToStart = 2
            )

            // 1. Create room & join 3 peers over real 127.0.0.1 TCP
            node1.createRoom(
                roomId = roomId,
                displayName = "علی",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = initialLobby
            ).getOrThrow()

            awaitCondition(description = "node1 becomes Raft leader") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = requireNotNull(node1.uiState.value.compactJoinCode)

            node2.joinByAddressOrCode(joinCode, "سارا").getOrThrow()
            node3.joinByAddressOrCode(joinCode, "رضا").getOrThrow()
            node4.joinByAddressOrCode(joinCode, "نگین").getOrThrow()

            for (i in allNodes.indices) {
                for (j in (i + 1) until allNodes.size) {
                    confirmPairwiseSas(allNodes[i], allNodes[j])
                }
            }

            awaitCondition(description = "all 4 nodes see 4 active participants and 4 HPKE keys") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.activeParticipants.size == 4 &&
                        st.verifiedHpkeKeyCount == 4
                }
            }

            // 2. Switch game to Chahar Barg (single-hand 2v2 so completing 3 waves converges straight to MATCH_FINISHED)
            val cbConfig = ChaharBargConfig(
                mode = ChaharBargMode.CLASSIC_62,
                targetWinScore = 0,
                allowJackSurTenPoints = true,
                limitMaxThreeCardsPerCapture = false,
                turnTimerSeconds = 0
            )
            node1.updateLobbySettings(
                initialLobby.copy(
                    selectedGameId = ChaharBargConstants.GAME_ID,
                    customOptions = cbConfig.toRawConfigMap()
                )
            ).getOrThrow()
            awaitCondition(description = "all 4 nodes switch to chahar_barg") {
                allNodes.all { it.uiState.value.roomState.settings?.selectedGameId == ChaharBargConstants.GAME_ID }
            }

            // 3. Ready lock & start match -> leader auto-deals 4-card Wave 1 HPKE hands + 4 Jack-free table cards
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 4 ready") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            awaitCondition(
                description = "all 4 nodes open Wave 1 4-card HPKE hand",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val c = n.uiState.value.activeChaharBargState
                        "${n.localPlayerId.value.take(6)}:phase=${c?.phase},hand=${n.uiState.value.localChaharBargHand.size}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val c = n.uiState.value.activeChaharBargState
                    c != null &&
                        c.phase == ChaharBargPhase.PLAYING &&
                        n.uiState.value.localChaharBargHand.size == ChaharBargConstants.CARDS_PER_WAVE
                }
            }

            // 4. Verify 2v2 cross-table team assignments + cross-player HPKE decryption failure
            val ref0 = node1.uiState.value.activeChaharBargState!!
            assertEquals(3, ref0.totalWavesInHand)
            assertEquals(ChaharBargTeamId.TEAM_A, ref0.teamAssignmentsByPlayer[ref0.seatOrder[0]])
            assertEquals(ChaharBargTeamId.TEAM_B, ref0.teamAssignmentsByPlayer[ref0.seatOrder[1]])
            assertEquals(ChaharBargTeamId.TEAM_A, ref0.teamAssignmentsByPlayer[ref0.seatOrder[2]])
            assertEquals(ChaharBargTeamId.TEAM_B, ref0.teamAssignmentsByPlayer[ref0.seatOrder[3]])

            val crossDecrypt = ChaharBargDealGenerator.openLocalHand(
                roomId = roomId,
                matchState = ref0,
                localPlayerId = node2.localPlayerId,
                localHpkeKeyPair = node3.localHpkeKeyPairForTesting(),
                sealerHook = HpkeHiddenStateSealerHook()
            )
            assertTrue("Node3 key must fail to decrypt Node2 Chahar Barg hand", crossDecrypt.isFailure)

            // 5. Play ALL 3 waves (48 real turns over 127.0.0.1 TCP) to MATCH_FINISHED
            var playedTurns = 0
            while (playedTurns < 48) {
                awaitCondition(
                    description = "cluster ready for turn ${playedTurns + 1} (auto-dealing Wave 2/3 if pending)",
                    diagnostics = {
                        val s = node1.uiState.value.activeChaharBargState
                        "phase=${s?.phase},wave=${s?.currentWaveIndex},turn=${s?.turnCounter}"
                    }
                ) {
                    allNodes.all { n ->
                        val st = n.uiState.value.activeChaharBargState
                        st != null && st.phase == ChaharBargPhase.PLAYING && st.currentTurnPlayerId != null
                    }
                }

                val currentState = node1.uiState.value.activeChaharBargState!!
                val turnPlayerId = currentState.currentTurnPlayerId!!
                val turnNode = allNodes.first { it.localPlayerId == turnPlayerId }
                val expectedCount = currentState.handCountsByPlayer[turnPlayerId] ?: 0
                val prevCounter = currentState.turnCounter

                awaitCondition(description = "turn node opens its wave hand in RAM ($expectedCount cards)") {
                    turnNode.uiState.value.localChaharBargHand.size == expectedCount &&
                        turnNode.uiState.value.activeChaharBargState?.turnCounter == prevCounter
                }

                val hand = turnNode.uiState.value.localChaharBargHand
                val captureChoice = hand.firstNotNullOfOrNull { entry ->
                    val opts = currentState.legalCaptureOptionsFor(entry.card)
                    if (opts.isNotEmpty()) entry.slotRef to opts.first() else null
                }
                val (slotRef, captureRefs) = captureChoice ?: run {
                    val droppable = hand.first { currentState.canDropCard(it.card) }
                    droppable.slotRef to emptyList()
                }

                turnNode.playChaharBargCard(slotRef, captureRefs).getOrThrow()
                playedTurns++

                awaitCondition(description = "cluster converges after turn $playedTurns") {
                    allNodes.all { n ->
                        val st = n.uiState.value.activeChaharBargState
                        st != null && st.turnCounter > prevCounter
                    }
                }
            }

            // 6. All 4 nodes converge on MATCH_FINISHED with full 52-card verified breakdown
            awaitCondition(description = "all 4 nodes converge on Chahar Barg MATCH_FINISHED") {
                allNodes.all { it.uiState.value.activeChaharBargState?.phase == ChaharBargPhase.MATCH_FINISHED }
            }
            val finishedState = node1.uiState.value.activeChaharBargState!!
            assertEquals(1, finishedState.completedHands.size)
            val handSummary = finishedState.completedHands.single()
            assertEquals(52, handSummary.scorerBreakdowns.sumOf { it.capturedCount })
            assertNotNull(finishedState.standings)
            assertEquals(4, finishedState.standings.size)

            // 7. Return cleanly to LOBBY & clear RAM hands on all 4 nodes
            node1.completeMatchReturnToLobby(null).getOrThrow()
            awaitCondition(description = "all 4 nodes return to LOBBY with cleared Chahar Barg RAM hands") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.completedMatchCount == 1 &&
                        st.activeGameId == null &&
                        st.localChaharBargHand.isEmpty()
                }
            }
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }
}
