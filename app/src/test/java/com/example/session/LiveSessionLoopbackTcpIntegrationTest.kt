package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.core.LocalPrivateDraftStage
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.RaftTimingConfig
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftRole
import com.example.security.HandshakeRole
import com.example.security.HandshakeSession
import com.example.security.HandshakeStepResult
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.security.InMemoryPeerTrustStore
import com.example.security.PeerId
import com.example.security.SessionId
import com.example.transport.LengthPrefixedFrameStream
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import com.example.transport.TransportWirePacket
import com.example.transport.TransportWirePacketCodec
import java.net.Socket
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه واقعی روی سوکت‌های TCP واقعی `127.0.0.1` با ۳ نمونه زنده [LiveSessionRuntimeController]:
 * - دست‌دادن واقعی فاز ۵ + تأیید SAS ۶ رقمی فارسی + رمزنگاری AEAD `JBS1` + ضدبازپخش روی سیم واقعی
 * - پذیرش دو مرحله‌ای §4.1 (Learner -> Catch-up -> Voter) و ساخت مش رمزنگاری‌شده
 * - مسدودسازی همتای چهارم تأییدنشده (بدون تأیید SAS) در مرز امنیتی پیش از ورود به Raft
 * - اجرای کامل یک دور «اسم فامیل» (`stopThreshold = 2`) با پیش‌نویس خصوصی، استاپ هم‌زمان و جدول امتیاز یکسان
 * - قطع ناگهانی سوکت واقعی گره ۳ و اتصال مجدد خودکار با دست‌دادن تازه X25519 و بدون اعمال تکراری `ActionId`
 * - خروج باوقار رهبر فعلی Raft با انتقال رهبری (§3.10) روی TCP واقعی و تداوم حیات کلاستر ۲ نفره باقی‌مانده
 */
class LiveSessionLoopbackTcpIntegrationTest {

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private fun createLiveNode(alias: String): Pair<LiveSessionRuntimeController, TcpLocalPeerTransport> {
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
        val registry = DefaultGameRegistry.create()
        val controller = LiveSessionRuntimeController(
            transport = transport,
            gameRegistry = registry,
            localIdentityHandle = identityHandle,
            timingConfig = fastTiming,
            tickIntervalMs = 20L
        )
        return controller to transport
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 8_000L,
        pollMs: Long = 25L,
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
        assertEquals("SAS codes must match identically between peers", sasOnA.sasCode, sasOnB.sasCode)
        assertEquals("Persian SAS display must match", sasOnA.displaySasFa, sasOnB.displaySasFa)

        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    @Test
    fun threeLiveNodesOverRealLoopbackTcp_fullSecurityEsmFamilReconnectAndLeaderLeave() = runBlocking {
        val (node1, _) = createLiveNode("live-node-1")
        val (node2, _) = createLiveNode("live-node-2")
        val (node3, transport3) = createLiveNode("live-node-3")
        val allNodes = listOf(node1, node2, node3)

        try {
            val roomId = RoomId("room-loopback-7a")
            val esmConfig = EsmFamilConfig(
                categories = listOf("اسم", "شهر"),
                totalRounds = 2,
                stopThreshold = 2,
                roundTimeLimitMs = null,
                nonRepeatingLetters = true
            )
            val lobbySettings = LobbySettings(
                selectedGameId = EsmFamilConstants.GAME_ID,
                customOptions = esmConfig.toRawConfigMap()
            )

            // 1. Node 1 creates room on ephemeral 127.0.0.1:0 port
            val endpoint1 = node1.createRoom(
                roomId = roomId,
                displayName = "علی",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = lobbySettings
            ).getOrThrow()
            assertTrue(endpoint1.port in 1..65_535)

            awaitCondition(description = "node1 elects itself leader and initializes LOBBY") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = node1.uiState.value.compactJoinCode
            assertNotNull("Compact join code must be generated", joinCode)
            assertTrue(joinCode!!.startsWith("JB1-"))

            // 2. Node 2 & Node 3 join via compact join code over real TCP
            node2.joinByAddressOrCode(joinCode, "سارا").getOrThrow()
            node3.joinByAddressOrCode(joinCode, "رضا").getOrThrow()

            // Confirm SAS between host and both joiners
            confirmPairwiseSas(node1, node2)
            confirmPairwiseSas(node1, node3)

            // Confirm pairwise SAS for the gossipped mesh link between node2 <-> node3
            confirmPairwiseSas(node2, node3)

            // 3. Wait until §4.1 Learner -> Voter promotion and JoinRoom replicate across all 3 live nodes
            awaitCondition(description = "all 3 nodes become voters and see 3 participants") {
                allNodes.all { n ->
                    n.uiState.value.roomState.participants.size == 3 &&
                        n.uiState.value.verifiedPeers.size == 2
                }
            }
            val (_, config1) = node1.raftNodeSnapshotForTesting()
            assertEquals(3, config1!!.voters.size)
            assertTrue(config1.nonVoters.isEmpty())

            // 4. Adversarial 4th unverified TCP client (no SAS confirmation) must be blocked before Raft
            val rejectionsBeforeAttack = node1.uiState.value.securityRejectionsCount
            val attackerPeerId = attemptUnverifiedTcpInjection(
                host = "127.0.0.1",
                port = endpoint1.port,
                roomId = roomId
            )
            awaitCondition(description = "node1 rejects encrypted frame from unverified 4th TCP peer") {
                node1.uiState.value.securityRejectionsCount > rejectionsBeforeAttack
            }
            assertTrue(
                "Unverified 4th peer must never enter room participants",
                node1.uiState.value.roomState.participants.keys.none { it.value == attackerPeerId.value }
            )
            val (_, configAfterAttack) = node1.raftNodeSnapshotForTesting()
            assertEquals("Unverified peer must never enter Raft clusterConfig", 3, configAfterAttack!!.allNodes.size)

            // 5. Ready-Lock -> StartMatch -> EsmFamil Round 1 WRITING
            node1.setReady(true).getOrThrow()
            node2.setReady(true).getOrThrow()
            node3.setReady(true).getOrThrow()
            awaitCondition(description = "all 3 players marked ready") {
                allNodes.all { n ->
                    n.uiState.value.roomState.participants.values.all { it.isReady }
                }
            }
            node2.startGame().getOrThrow() // Follower forwards StartMatch encrypted over JBS1 to leader!

            awaitCondition(description = "all 3 nodes enter EsmFamil Round 1 WRITING") {
                allNodes.all { n ->
                    val esm = n.uiState.value.activeEsmFamilState
                    esm != null && esm.phase == EsmFamilRoundPhase.WRITING && esm.currentRound?.roundIndex == 1
                }
            }
            val roundLetter = node1.uiState.value.activeEsmFamilState!!.currentRound!!.letter
            assertEquals(roundLetter, node2.uiState.value.activeEsmFamilState!!.currentRound!!.letter)
            assertEquals(roundLetter, node3.uiState.value.activeEsmFamilState!!.currentRound!!.letter)

            // 6. All 3 players type local private drafts (never sent over wire until STOP/Lock!)
            assertTrue(node1.updateLocalDraft("اسم", "${roundLetter}مین"))
            assertTrue(node1.updateLocalDraft("شهر", "${roundLetter}بادان"))
            assertTrue(node2.updateLocalDraft("اسم", "${roundLetter}مین")) // duplicate with node1 -> 5 pts
            assertTrue(node2.updateLocalDraft("شهر", "${roundLetter}مل"))   // unique -> 10 pts
            assertTrue(node3.updateLocalDraft("اسم", "${roundLetter}رش"))   // unique -> 10 pts
            assertTrue(node3.updateLocalDraft("شهر", ""))                   // empty -> 0 pts

            assertEquals(LocalPrivateDraftStage.LOCAL_TYPING, node3.uiState.value.localDraftSnapshot?.stage)
            assertTrue(node1.uiState.value.activeEsmFamilState!!.currentRound!!.answersByPlayer.isEmpty())

            // 7. Two players press STOP (stopThreshold = 2) -> simultaneous lock & auto-flush of node3!
            node1.pressStop().getOrThrow()
            delay(150L)
            assertEquals(
                "Single stop vote must keep WRITING while stopThreshold = 2",
                EsmFamilRoundPhase.WRITING,
                node1.uiState.value.activeEsmFamilState!!.phase
            )

            node2.pressStop().getOrThrow()
            awaitCondition(description = "all 3 nodes flush answers and enter REVIEW_AND_SCORING") {
                allNodes.all { n ->
                    val esm = n.uiState.value.activeEsmFamilState
                    esm != null &&
                        esm.phase == EsmFamilRoundPhase.REVIEW_AND_SCORING &&
                        esm.currentRound?.answersByPlayer?.size == 3
                }
            }

            // 8. Approve scores on all 3 nodes -> ROUND_RESULTS with identical scoreboard!
            node1.approveScores().getOrThrow()
            node2.approveScores().getOrThrow()
            node3.approveScores().getOrThrow()

            awaitCondition(description = "all 3 nodes reach ROUND_RESULTS") {
                allNodes.all { n ->
                    n.uiState.value.activeEsmFamilState?.phase == EsmFamilRoundPhase.ROUND_RESULTS
                }
            }

            val scores1 = node1.uiState.value.activeEsmFamilState!!.cumulativeScores
            val scores2 = node2.uiState.value.activeEsmFamilState!!.cumulativeScores
            val scores3 = node3.uiState.value.activeEsmFamilState!!.cumulativeScores
            assertEquals(scores1, scores2)
            assertEquals(scores1, scores3)
            assertEquals(15, scores1[node1.localPlayerId]) // 5 + 10
            assertEquals(15, scores1[node2.localPlayerId]) // 5 + 10
            assertEquals(10, scores1[node3.localPlayerId]) // 10 + 0
            assertEquals(
                node1.uiState.value.activeEsmFamilState!!.standings,
                node3.uiState.value.activeEsmFamilState!!.standings
            )

            // 9. Real TCP socket force-close disconnect & automatic re-handshake reconnect on Node 3
            val conn3To1Before = node3.activeConnectionIdForPeerForTesting(node1.localPeerId)
            assertNotNull("Node 3 must have an active TCP connection to Node 1", conn3To1Before)
            transport3.forceCloseSocketForTesting(conn3To1Before!!)

            awaitCondition(description = "node3 automatically reconnects with fresh X25519 handshake") {
                val st3 = node3.uiState.value
                st3.successfulReconnectionsCount >= 1L &&
                    st3.verifiedPeers.any { it.peerId == node1.localPeerId }
            }

            // Advance to Round 2 after reconnect and verify all 3 live nodes converge identically
            node3.advanceAfterRoundResults().getOrThrow()
            awaitCondition(description = "all 3 nodes advance to Round 2 WRITING after socket reconnect") {
                allNodes.all { n ->
                    val esm = n.uiState.value.activeEsmFamilState
                    esm != null &&
                        esm.phase == EsmFamilRoundPhase.WRITING &&
                        esm.currentRound?.roundIndex == 2
                }
            }
            assertEquals(
                "Round 1 completed count must not duplicate after reconnect",
                1,
                node3.uiState.value.activeEsmFamilState!!.completedRounds.size
            )

            // 10. Graceful leader leave (§3.10 leadership transfer over real TCP)
            val currentLeaderNode = allNodes.first { it.raftNodeSnapshotForTesting().first == RaftRole.LEADER }
            val remainingNodes = allNodes.filter { it !== currentLeaderNode }

            currentLeaderNode.leaveRoomGracefully().getOrThrow()
            assertEquals(LiveSessionPhase.SHUTDOWN, currentLeaderNode.uiState.value.phase)

            // Remaining 2 live nodes must elect/retain a new Raft leader (not the departed node) and see LEFT status
            awaitCondition(description = "remaining 2 nodes hold a new leader and mark departed player LEFT") {
                val leaders = remainingNodes.mapNotNull { it.uiState.value.technicalRaftLeaderId }.toSet()
                leaders.size == 1 &&
                    leaders.first() != currentLeaderNode.localNodeId &&
                    remainingNodes.any { it.uiState.value.localRaftRoleName == RaftRole.LEADER.name } &&
                    remainingNodes.all { n ->
                        n.uiState.value.roomState.participants[currentLeaderNode.localPlayerId]?.status ==
                            ParticipantStatus.LEFT
                    }
            }
        } finally {
            allNodes.forEach { runCatching { it.shutdown() } }
        }
    }

    /**
     * اتصال یک کلاینت چهارم واقعی روی TCP که دست‌دادن را تا `AWAITING_SAS_CONFIRMATION` پیش می‌برد
     * اما هرگز SAS او توسط میزبان تأیید نمی‌شود، سپس تلاش می‌کند یک فریم `JBS1` حامل `RequestVote`
     * تزریق کند. باید توسط `SessionSecurityManager` / `PeerAdmissionSecurityGate` رد شود.
     */
    private fun attemptUnverifiedTcpInjection(
        host: String,
        port: Int,
        roomId: RoomId
    ): PeerId {
        val attackerStore = InMemoryIdentityStore()
        val attackerHandle = attackerStore.getOrCreateIdentity("attacker-node-4", IdentityKeyAlgorithm.ED25519)
        val attackerTrust = InMemoryPeerTrustStore()
        val clock = MonotonicSessionClock()
        val handshake = HandshakeSession(
            role = HandshakeRole.INITIATOR,
            roomId = roomId,
            sessionId = SessionId("sid-unverified-attacker-4"),
            localIdentityHandle = attackerHandle,
            trustStore = attackerTrust,
            clock = clock
        )

        Socket(host, port).use { sock ->
            sock.soTimeout = 3_000
            val out = sock.getOutputStream()
            val input = sock.getInputStream()

            // 1. Send ClientHello
            val clientHello = (handshake.createClientHello() as HandshakeStepResult.Success).value
            LengthPrefixedFrameStream.writeFrame(
                out,
                TransportWirePacketCodec.encode(TransportWirePacket.HandshakeClientHello(clientHello))
            )

            // 2. Read ServerHello
            val rawServerHello = LengthPrefixedFrameStream.readFrameOrNull(input)
                ?: throw AssertionError("Expected ServerHello from node1")
            val serverHelloPacket = TransportWirePacketCodec.decode(rawServerHello).getOrThrow()
                as TransportWirePacket.HandshakeServerHello

            // 3. Send ClientFinish (now node1 is strictly in AWAITING_SAS_CONFIRMATION, NOT verified!)
            val clientFinish = (handshake.handleServerHello(serverHelloPacket.message) as HandshakeStepResult.Success).value
            LengthPrefixedFrameStream.writeFrame(
                out,
                TransportWirePacketCodec.encode(TransportWirePacket.HandshakeClientFinish(clientFinish))
            )

            // 4. Attacker locally confirms its own side to craft a syntactically valid JBS1 frame
            //    even though node1 has NOT confirmed SAS!
            val attackerChannel = (handshake.confirmSasMatch() as HandshakeStepResult.Success).value
            val fakeVote = RaftMessage.RequestVoteRequest(
                term = 99L,
                candidateId = attackerHandle.publicIdentity.peerId.toRaftNodeId(),
                lastLogIndex = 999L,
                lastLogTerm = 99L,
                isLeadershipTransfer = false
            )
            val payload = EncryptedSessionMessageCodec.encode(EncryptedSessionMessage.RaftRpc(fakeVote))
            val sealed = attackerChannel.seal(payload) as com.example.security.FrameSealResult.Sealed
            LengthPrefixedFrameStream.writeFrame(
                out,
                TransportWirePacketCodec.encode(TransportWirePacket.EncryptedJbs1Frame(sealed.frameBytes))
            )
            attackerChannel.closeAndZeroize()
        }
        return attackerHandle.publicIdentity.peerId
    }
}
