package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiDifficulty
import com.example.game.khafashi.KhafashiFinishReason
import com.example.game.khafashi.KhafashiMistakeReason
import com.example.game.khafashi.KhafashiPhase
import com.example.game.khafashi.KhafashiScoringMode
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.RaftClock
import com.example.raft.core.RaftTimingConfig
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه ۳ گره واقعی [LiveSessionRuntimeController] روی سوکت‌های TCP `127.0.0.1` برای بازی «خفاشی»:
 * - تغییر بازی اتاق به `khafashi` در لابی با تنظیمات دلخواه و شروع با Ready-Lock
 * - همگرایی کارت جابه‌جایی اولیه، تکمیل دور اول ۱ تا ۲۰ میان ۳ دستگاه واقعی
 * - آزمایش چالش حافظه (`NEW_RULE_REVEAL` و مخفی شدن قانون قبلی)
 * - آزمایش تایمر ۳ ثانیه‌ای از طریق ساعت منطقی کنترل‌پذیر (`ExpireStepTimer`)، داوری و تأیید خطا، و خروج امن میان بازی
 */
class KhafashiLoopbackTcpIntegrationTest {

    private class OffsettableSessionClock : RaftClock {
        private val base = MonotonicSessionClock()
        private val offsetMs = AtomicLong(0L)
        override fun nowMs(): Long = base.nowMs() + offsetMs.get()
        fun advanceBy(deltaMs: Long) {
            offsetMs.addAndGet(deltaMs)
        }
    }

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private fun createLiveNode(
        alias: String,
        clock: RaftClock = MonotonicSessionClock()
    ): LiveSessionRuntimeController {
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
            clock = clock,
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
    fun threeLiveNodesOverTcp_runsFullKhafashiMatch_timerTimeoutRefereeingAndLobbyReturn() = runBlocking {
        val sharedClock = OffsettableSessionClock()
        val node1 = createLiveNode("kh-tcp-1", sharedClock)
        val node2 = createLiveNode("kh-tcp-2", sharedClock)
        val node3 = createLiveNode("kh-tcp-3", sharedClock)
        val allNodes = listOf(node1, node2, node3)

        try {
            val roomId = RoomId("room-kh-tcp-p14")
            val initialLobby = LobbySettings(
                selectedGameId = "esm_famil",
                maxPlayers = 6,
                minPlayersToStart = 2
            )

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

            for (i in allNodes.indices) {
                for (j in (i + 1) until allNodes.size) {
                    confirmPairwiseSas(allNodes[i], allNodes[j])
                }
            }

            awaitCondition(description = "all 3 nodes see 3 active participants in lobby") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.activeParticipants.size == 3
                }
            }

            val khConfig = KhafashiConfig(
                difficulty = KhafashiDifficulty.BACHE_SHODI,
                scoringMode = KhafashiScoringMode.FRIENDLY,
                mistakeLimit = 3,
                turnTimerSeconds = 3,
                customMissions = listOf("با حالت خفاش بگو جیک!")
            )
            node1.updateLobbySettings(
                initialLobby.copy(
                    selectedGameId = KhafashiConstants.GAME_ID,
                    customOptions = khConfig.toRawConfigMap()
                )
            ).getOrThrow()
            awaitCondition(description = "all 3 nodes switch to khafashi") {
                allNodes.all { it.uiState.value.roomState.settings?.selectedGameId == KhafashiConstants.GAME_ID }
            }

            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 nodes ready") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            awaitCondition(description = "all 3 nodes reach INITIAL_SWAP_PREVIEW") {
                allNodes.all { it.uiState.value.activeKhafashiState?.phase == KhafashiPhase.INITIAL_SWAP_PREVIEW }
            }

            // Start counting round
            node1.startKhafashiCountingRound().getOrThrow()
            awaitCondition(description = "all 3 nodes reach COUNTING step 1") {
                allNodes.all {
                    val kh = it.uiState.value.activeKhafashiState
                    kh?.phase == KhafashiPhase.COUNTING && kh.currentStep == 1
                }
            }

            val byPlayerId = allNodes.associateBy { it.localPlayerId }

            // Complete full 1..20 counting run across the 3 TCP devices
            for (step in 1..KhafashiConstants.MAX_COUNT_STEP) {
                awaitCondition(description = "all nodes advance to step $step") {
                    val leaderTurn = node1.uiState.value.activeKhafashiState?.currentTurnPlayerId
                    leaderTurn != null && allNodes.all {
                        val kh = it.uiState.value.activeKhafashiState
                        kh?.phase == KhafashiPhase.COUNTING &&
                            kh.currentStep == step &&
                            kh.currentTurnPlayerId == leaderTurn
                    }
                }
                val expectedTurn = requireNotNull(node1.uiState.value.activeKhafashiState?.currentTurnPlayerId)
                byPlayerId.getValue(expectedTurn).completeKhafashiCountStep(step).getOrThrow()
            }

            awaitCondition(description = "all nodes reach NEW_RULE_REVEAL with 1 face-down rule") {
                allNodes.all {
                    val kh = it.uiState.value.activeKhafashiState
                    kh?.phase == KhafashiPhase.NEW_RULE_REVEAL &&
                        kh.unlockedMissionsCount == 1 &&
                        kh.faceDownRuleCount == 1 &&
                        !kh.isInitialSwapVisible
                }
            }

            node2.acknowledgeKhafashiNewRule().getOrThrow()
            awaitCondition(description = "all nodes resume COUNTING at step 1 for run 2") {
                allNodes.all {
                    val kh = it.uiState.value.activeKhafashiState
                    kh?.phase == KhafashiPhase.COUNTING && kh.currentStep == 1
                }
            }

            // Jump logical clock by 3.5 seconds so Raft leader fires ExpireStepTimer cleanly over TCP
            sharedClock.advanceBy(3_500L)
            awaitCondition(description = "leader timer expiration moves all 3 nodes to MISTAKE_REVIEW") {
                allNodes.all {
                    val kh = it.uiState.value.activeKhafashiState
                    kh?.phase == KhafashiPhase.MISTAKE_REVIEW &&
                        kh.pendingMistake?.reason == KhafashiMistakeReason.TIMEOUT_EXCEEDED
                }
            }

            val accusedPlayer = requireNotNull(node1.uiState.value.activeKhafashiState?.pendingMistake?.accusedPlayerId)

            // Confirm mistake #1 -> restarts at step 1 with accusedPlayer (non-accused referee)
            val firstReferee = allNodes.first { it.localPlayerId != accusedPlayer }
            firstReferee.confirmKhafashiMistake().getOrThrow()
            awaitCondition(description = "mistake #1 confirmed on all nodes") {
                allNodes.all {
                    val kh = it.uiState.value.activeKhafashiState
                    kh?.phase == KhafashiPhase.COUNTING &&
                        kh.currentStep == 1 &&
                        (kh.mistakesByPlayer[accusedPlayer] ?: 0) == 1
                }
            }

            // Report & confirm 2 more mistakes against accusedPlayer to reach mistakeLimit=3 in FRIENDLY mode
            for (m in 2..3) {
                val reporter = allNodes.first { it.localPlayerId != accusedPlayer }
                reporter.reportKhafashiMistake(accusedPlayer).getOrThrow()
                awaitCondition(description = "all nodes enter MISTAKE_REVIEW #$m") {
                    allNodes.all { it.uiState.value.activeKhafashiState?.phase == KhafashiPhase.MISTAKE_REVIEW }
                }
                val expectedSeq = node1.uiState.value.activeKhafashiState!!.turnSequenceNumber
                val referee = allNodes.first { it.localPlayerId != accusedPlayer }
                referee.confirmKhafashiMistake().getOrThrow()
                if (m < 3) {
                    awaitCondition(description = "mistake #$m confirmed on all nodes") {
                        allNodes.all {
                            val kh = it.uiState.value.activeKhafashiState
                            kh != null && kh.turnSequenceNumber > expectedSeq &&
                                (kh.mistakesByPlayer[accusedPlayer] ?: 0) == m
                        }
                    }
                }
            }

            awaitCondition(description = "all 3 nodes converge bit-for-bit on MATCH_FINISHED") {
                allNodes.all { it.uiState.value.activeKhafashiState?.phase == KhafashiPhase.MATCH_FINISHED }
            }

            val f1 = requireNotNull(node1.uiState.value.activeKhafashiState)
            val f2 = requireNotNull(node2.uiState.value.activeKhafashiState)
            val f3 = requireNotNull(node3.uiState.value.activeKhafashiState)
            assertEquals(f1, f2)
            assertEquals(f1, f3)
            assertEquals(KhafashiFinishReason.MISTAKE_LIMIT_REACHED, f1.finishReason)
            assertEquals(accusedPlayer, f1.soleLoserPlayerId)
            assertFalse(f1.endedEarly)
            assertNotNull(f1.standings.firstOrNull())

            // Return to lobby cleanly
            node1.completeMatchReturnToLobby(null).getOrThrow()
            awaitCondition(description = "all 3 nodes return cleanly to LOBBY") {
                allNodes.all {
                    it.uiState.value.roomState.phase == RoomPhase.LOBBY &&
                        it.uiState.value.roomState.completedMatchCount == 1 &&
                        it.uiState.value.activeGameId == null
                }
            }

            // Verify mid-match graceful leave preserves continuity when 2 remain
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all ready for second match") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()
            awaitCondition(description = "second match starts") {
                allNodes.all { it.uiState.value.activeKhafashiState?.phase == KhafashiPhase.INITIAL_SWAP_PREVIEW }
            }
            node1.startKhafashiCountingRound().getOrThrow()
            awaitCondition(description = "second match enters COUNTING") {
                allNodes.all { it.uiState.value.activeKhafashiState?.phase == KhafashiPhase.COUNTING }
            }
            node3.leaveRoomGracefully()
            awaitCondition(description = "remaining 2 nodes keep playing khafashi cleanly") {
                listOf(node1, node2).all { n ->
                    val kh = n.uiState.value.activeKhafashiState
                    kh != null && kh.phase == KhafashiPhase.COUNTING && kh.activePlayerIds.size == 2
                }
            }
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }
}
