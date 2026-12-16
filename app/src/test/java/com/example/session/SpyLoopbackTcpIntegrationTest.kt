package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyRoundDealGenerator
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpyRoundWinnerSide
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
 * آزمون یکپارچه ۳ گره واقعی [LiveSessionRuntimeController] روی سوکت‌های TCP `127.0.0.1`:
 * - کانال رمزنگاری‌شده فاز ۵ (X25519 + تأیید SAS ۶ رقمی فارسی + AEAD `JBS1`)
 * - تبادل احراز هویت‌شده کلیدهای عمومی HPKE (امضا و راستی‌آزمایی Fail-Closed در برابر هویت‌های VERIFIED)
 * - اجرای کامل بازی «جاسوس» از توزیع مهروموم‌شده HPKE تا مشاهده نقش، گفت‌وگو، رأی‌گیری اتهام،
 *   شانس آخر حدس جاسوس، افشای رسمی با تعهد SHA-256، همگرایی کامل جدول امتیازها و بازگشت به لابی.
 */
class SpyLoopbackTcpIntegrationTest {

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
        timeoutMs: Long = 12_000L,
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
    fun threeLiveNodesOverTcp_playFullEncryptedHpkeSpyMatchAndConverge() = runBlocking {
        val node1 = createLiveNode("spy-tcp-1")
        val node2 = createLiveNode("spy-tcp-2")
        val node3 = createLiveNode("spy-tcp-3")
        val allNodes = listOf(node1, node2, node3)

        try {
            val roomId = RoomId("room-spy-tcp-phase9")
            val spyConfig = SpyConfig(
                spyCount = 1,
                totalRounds = 1,
                roundDurationSeconds = 300,
                showLocationRoles = true,
                allowSpyLastChanceGuess = true
            )

            // 1. Create room with Spy selected and join 2 peers over real 127.0.0.1 TCP
            node1.createRoom(
                roomId = roomId,
                displayName = "علی",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(
                    selectedGameId = SpyConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 3,
                    customOptions = spyConfig.toRawConfigMap()
                )
            ).getOrThrow()

            awaitCondition(description = "node1 becomes Raft leader in LOBBY") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = requireNotNull(node1.uiState.value.compactJoinCode)

            node2.joinByAddressOrCode(joinCode, "سارا").getOrThrow()
            node3.joinByAddressOrCode(joinCode, "رضا").getOrThrow()

            confirmPairwiseSas(node1, node2)
            confirmPairwiseSas(node1, node3)
            confirmPairwiseSas(node2, node3)

            // Wait for all 3 seated in lobby AND all 3 verified HPKE keys exchanged on every node
            awaitCondition(description = "all 3 nodes see 3 active participants and 3 verified HPKE keys") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.activeParticipants.size == 3 &&
                        st.verifiedHpkeKeyCount == 3
                }
            }

            // 2. Ready up all 3 players and start Spy match
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 ready") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            // 3. Wait for automatic HPKE dealing & local unsealing on all 3 nodes (ROLE_REVEAL)
            awaitCondition(description = "all 3 nodes reach ROLE_REVEAL with unsealed localSpyRoleCard") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.IN_MATCH &&
                        st.activeSpyState?.phase == SpyRoundPhase.ROLE_REVEAL &&
                        st.localSpyRoleCard != null
                }
            }

            // Verify confidentiality: exactly 1 spy, 2 citizens sharing identical location, and cross-node decrypt fails!
            val spyNodes = allNodes.filter { it.uiState.value.localSpyRoleCard!!.isSpy }
            val citizenNodes = allNodes.filter { !it.uiState.value.localSpyRoleCard!!.isSpy }
            assertEquals("Exactly 1 node must be the Spy", 1, spyNodes.size)
            assertEquals("Exactly 2 nodes must be Citizens", 2, citizenNodes.size)

            val spyNode = spyNodes.first()
            val citizenLocationId = requireNotNull(citizenNodes[0].uiState.value.localSpyRoleCard!!.locationId)
            val citizenLocationName = requireNotNull(citizenNodes[0].uiState.value.localSpyRoleCard!!.locationNameFa)
            assertEquals(citizenLocationId, citizenNodes[1].uiState.value.localSpyRoleCard!!.locationId)
            assertEquals(citizenLocationName, citizenNodes[1].uiState.value.localSpyRoleCard!!.locationNameFa)
            assertNull(spyNode.uiState.value.localSpyRoleCard!!.locationNameFa)

            val roundStateOnSpy = requireNotNull(spyNode.uiState.value.activeSpyState?.currentRound)
            assertNull("revealedOutcome must be null prior to ROUND_REVEAL", roundStateOnSpy.revealedOutcome)
            // Spy node attempts to decrypt citizen's HPKE ciphertext using Spy's own private key -> MUST FAIL
            val spyMatch = spyNode.uiState.value.activeSpyState!!
            val spyHpkeKeyPair = spyNode.localHpkeKeyPairForTesting()
            val unauthorizedDecrypt = SpyRoundDealGenerator.openLocalRoleCard(
                roomId = roomId,
                matchState = spyMatch,
                localPlayerId = citizenNodes[0].localPlayerId,
                localHpkeKeyPair = spyHpkeKeyPair
            )
            assertTrue("Spy node must NOT be able to decrypt a citizen's HPKE ciphertext", unauthorizedDecrypt.isFailure)

            // 4. All 3 acknowledge role -> DISCUSSION
            allNodes.forEach { it.acknowledgeSpyRoleSeen().getOrThrow() }
            awaitCondition(description = "all 3 nodes transition to DISCUSSION") {
                allNodes.all { it.uiState.value.activeSpyState?.phase == SpyRoundPhase.DISCUSSION }
            }

            // 5. Citizen 0 accuses the actual Spy -> VOTING -> both citizens confirm
            val accuserNode = citizenNodes[0]
            accuserNode.startSpyAccusationVote(spyNode.localPlayerId).getOrThrow()
            awaitCondition(description = "all 3 nodes enter VOTING") {
                allNodes.all { it.uiState.value.activeSpyState?.phase == SpyRoundPhase.VOTING }
            }
            citizenNodes[1].castSpyVote(spyNode.localPlayerId).getOrThrow()

            // 6. Dealer automatically opens SPY_GUESS for caught spy
            awaitCondition(
                description = "all 3 nodes enter SPY_GUESS",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val st = n.uiState.value
                        val sp = st.activeSpyState
                        val r = sp?.currentRound
                        "${n.localPlayerId.value.take(8)}:phase=${sp?.phase},indicted=${r?.indictedPlayerId?.value?.take(8)},awaitInd=${r?.awaitingIndictmentResolution},unavail=${r?.dealerUnavailable}"
                    }
                }
            ) {
                allNodes.all { it.uiState.value.activeSpyState?.phase == SpyRoundPhase.SPY_GUESS }
            }

            // 7. Caught spy submits a WRONG guess -> dealer automatically commits SHA-256 verified reveal -> ROUND_REVEAL -> MATCH_FINISHED
            val wrongLocationId = spyNode.uiState.value.activeSpyState!!.enabledLocations
                .first { it.id != citizenLocationId }
                .id
            spyNode.submitSpyLocationGuess(wrongLocationId).getOrThrow()

            awaitCondition(
                description = "all 3 nodes converge on ROUND_REVEAL with verified reveal",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val sp = n.uiState.value.activeSpyState
                        "${n.localPlayerId.value.take(8)}:phase=${sp?.phase},completed=${sp?.completedRounds?.size}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val sp = n.uiState.value.activeSpyState
                    sp?.phase == SpyRoundPhase.ROUND_REVEAL &&
                        sp.completedRounds.size == 1 &&
                        sp.completedRounds.first().commitmentVerified
                }
            }

            node1.advanceSpyAfterRoundReveal().getOrThrow()
            awaitCondition(description = "all 3 nodes advance to MATCH_FINISHED") {
                allNodes.all { n ->
                    n.uiState.value.activeSpyState?.phase == SpyRoundPhase.MATCH_FINISHED
                }
            }

            // Verify byte-exact convergence of revealed outcome & standings across all 3 nodes
            val expectedStandings = node1.uiState.value.activeSpyState!!.standings
            val expectedOutcome = node1.uiState.value.activeSpyState!!.completedRounds.first()
            assertEquals(SpyRoundWinnerSide.CITIZENS, expectedOutcome.winnerSide)
            assertEquals(citizenLocationName, expectedOutcome.revealPayload.locationNameFa)
            assertEquals(listOf(spyNode.localPlayerId), expectedOutcome.revealPayload.spyPlayerIds)
            assertEquals(3, expectedOutcome.roundScoreDeltas[accuserNode.localPlayerId])
            assertEquals(2, expectedOutcome.roundScoreDeltas[citizenNodes[1].localPlayerId])
            assertEquals(0, expectedOutcome.roundScoreDeltas[spyNode.localPlayerId])

            for (n in allNodes) {
                val sp = requireNotNull(n.uiState.value.activeSpyState)
                assertEquals(expectedStandings, sp.standings)
                assertEquals(expectedOutcome, sp.completedRounds.first())
            }

            // 8. Return cleanly to LOBBY without disconnecting or re-doing SAS
            node1.completeMatchReturnToLobby().getOrThrow()
            awaitCondition(description = "all 3 nodes return to LOBBY with completedMatchCount == 1") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.completedMatchCount == 1 &&
                        st.activeGameId == null &&
                        st.localSpyRoleCard == null
                }
            }
            assertNotNull(node1.uiState.value.compactJoinCode)
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }
}
