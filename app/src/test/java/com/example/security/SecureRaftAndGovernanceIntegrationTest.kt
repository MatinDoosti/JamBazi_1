package com.example.security

import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceCoordinator
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomGovernanceStateMachine
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.governance.VoteResolution
import com.example.raft.core.LeadershipTransferResult
import com.example.raft.core.MembershipChangeResult
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftTimingConfig
import com.example.raft.model.ActionId
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.RaftSafetyInvariantChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecureRaftAndGovernanceIntegrationTest {

    private fun waitForLeader(cluster: DeterministicRaftCluster, maxDurationMs: Long = 10_000L): RaftNodeId {
        val ok = cluster.runUntil(maxDurationMs = maxDurationMs, stepMs = 25L) {
            cluster.findLeader() != null
        }
        assertTrue("Encrypted cluster must elect a leader within ${maxDurationMs}ms", ok)
        return requireNotNull(cluster.findLeader()).nodeId
    }

    private fun waitUntilAllLiveConverged(
        cluster: DeterministicRaftCluster,
        targetNodes: Collection<RaftNodeId>,
        minLogIndex: Long = 1L,
        maxDurationMs: Long = 15_000L
    ) {
        val ok = cluster.runUntil(maxDurationMs = maxDurationMs, stepMs = 25L) {
            val leader = cluster.findLeader() ?: return@runUntil false
            val targetIdx = maxOf(minLogIndex, cluster.storage(leader.nodeId).lastLogIndexAndTerm().first)
            targetIdx > 0L && leader.commitIndex >= targetIdx && targetNodes.all { id ->
                val n = cluster.nodeOrNull(id) ?: return@all false
                n.lastApplied >= targetIdx && n.commitIndex >= targetIdx
            }
        }
        assertTrue("Live nodes did not converge to leader lastLogIndex within ${maxDurationMs}ms", ok)
    }

    @Test
    fun unverifiedAndRejectedPeers_cannotInjectRaftRpcsIntoVerifiedCluster() {
        val n1 = RaftNodeId("node-1")
        val n2 = RaftNodeId("node-2")
        val n3 = RaftNodeId("node-3")
        val rogue = RaftNodeId("node-rogue")

        val cluster = DeterministicRaftCluster(
            clusterConfig = RaftClusterConfig.withNonVoters(listOf(n1, n2, n3), emptyList()),
            timingConfig = RaftTimingConfig(heartbeatIntervalMs = 50L, minElectionTimeoutMs = 200L, maxElectionTimeoutMs = 400L),
            seed = 7701L
        )
        val bridge = SecureFaultyTransportBridge(RoomId("room-sec-gate"), cluster)
        bridge.establishFullMesh(setOf(n1, n2, n3))

        // Rogue node completes key exchange with n1, but SAS is NOT confirmed (SAS_PENDING)
        bridge.registerEndpoint(rogue)
        bridge.establishPairwiseSession(rogue, n1, confirmSas = false)

        val leader = waitForLeader(cluster)
        val termBefore = cluster.node(leader).currentTerm
        val logIndexBefore = cluster.storage(leader).lastLogIndexAndTerm().first

        // Rogue attempts to hijack leadership via high-term RequestVote, AppendEntries, and TimeoutNow
        val rvAttempt = bridge.attemptUnverifiedRaftMessageDelivery(
            unverifiedFrom = rogue,
            to = n1,
            message = RaftMessage.RequestVoteRequest(
                term = termBefore + 99L,
                candidateId = rogue,
                lastLogIndex = 999L,
                lastLogTerm = termBefore + 99L,
                isLeadershipTransfer = true
            )
        )
        assertTrue(rvAttempt is FrameOpenResult.Rejected)
        assertEquals(SecurityRejectionReason.PEER_UNVERIFIED, (rvAttempt as FrameOpenResult.Rejected).reason)

        val aeAttempt = bridge.attemptUnverifiedRaftMessageDelivery(
            unverifiedFrom = rogue,
            to = n1,
            message = RaftMessage.AppendEntriesRequest(
                term = termBefore + 99L,
                leaderId = rogue,
                prevLogIndex = 0L,
                prevLogTerm = 0L,
                entries = emptyList(),
                leaderCommit = 0L
            )
        )
        assertTrue(aeAttempt is FrameOpenResult.Rejected)

        val tnAttempt = bridge.attemptUnverifiedRaftMessageDelivery(
            unverifiedFrom = rogue,
            to = n1,
            message = RaftMessage.TimeoutNowRequest(term = termBefore + 99L, leaderId = rogue)
        )
        assertTrue(tnAttempt is FrameOpenResult.Rejected)

        // Cluster leader term, role, and log MUST be 100% unaffected by unverified peer
        assertEquals(leader, cluster.findLeader()?.nodeId)
        assertEquals(termBefore, cluster.node(leader).currentTerm)
        assertEquals(logIndexBefore, cluster.storage(leader).lastLogIndexAndTerm().first)
        assertTrue(bridge.inboundRejections(SecurityRejectionReason.PEER_UNVERIFIED) >= 3L)

        // Admission gate on n1 also denies rogue from joining cluster or governance
        val gateResult = bridge.endpoint(n1).admissionGate.checkPeerEligibleForClusterAndGovernance(
            bridge.endpoint(rogue).publicIdentity
        )
        assertTrue(gateResult is AdmissionSecurityGateResult.Denied)
        assertEquals(SecurityRejectionReason.PEER_UNVERIFIED, (gateResult as AdmissionSecurityGateResult.Denied).reason)

        // Now test a SAS-REJECTED peer: rejectedRogue completes key exchange, then n1 explicitly rejects SAS mismatch
        val rejectedRogue = RaftNodeId("node-sas-rejected")
        bridge.registerEndpoint(rejectedRogue)
        bridge.establishPairwiseSession(rejectedRogue, n1, confirmSas = false)
        bridge.endpoint(n1).trustStore.markSasRejected(bridge.endpoint(rejectedRogue).publicIdentity.peerId)
        bridge.endpoint(rejectedRogue).trustStore.markSasRejected(bridge.endpoint(n1).publicIdentity.peerId)

        val rejRv = bridge.attemptUnverifiedRaftMessageDelivery(
            unverifiedFrom = rejectedRogue,
            to = n1,
            message = RaftMessage.RequestVoteRequest(
                term = termBefore + 150L,
                candidateId = rejectedRogue,
                lastLogIndex = 1000L,
                lastLogTerm = termBefore + 150L,
                isLeadershipTransfer = true
            )
        ) as FrameOpenResult.Rejected
        assertEquals(SecurityRejectionReason.PEER_REJECTED, rejRv.reason)

        val rejAe = bridge.attemptUnverifiedRaftMessageDelivery(
            unverifiedFrom = rejectedRogue,
            to = n1,
            message = RaftMessage.AppendEntriesRequest(
                term = termBefore + 150L,
                leaderId = rejectedRogue,
                prevLogIndex = 0L,
                prevLogTerm = 0L,
                entries = emptyList(),
                leaderCommit = 0L
            )
        ) as FrameOpenResult.Rejected
        assertEquals(SecurityRejectionReason.PEER_REJECTED, rejAe.reason)

        val rejGate = bridge.endpoint(n1).admissionGate.checkPeerEligibleForClusterAndGovernance(
            bridge.endpoint(rejectedRogue).publicIdentity
        ) as AdmissionSecurityGateResult.Denied
        assertEquals(SecurityRejectionReason.PEER_REJECTED, rejGate.reason)
        assertEquals(PeerVerificationStatus.REJECTED, rejGate.status)

        // Completely unknown peer injecting raw wire bytes -> NO_ACTIVE_SESSION
        val unknownPeer = RaftNodeId("node-unknown")
        val rawReject = bridge.injectRawWireFrameAtReceiver(unknownPeer, n1, ByteArray(64)) as FrameOpenResult.Rejected
        assertEquals(SecurityRejectionReason.NO_ACTIVE_SESSION, rawReject.reason)

        // Cluster leader term, role, and log STILL 100% unaffected after all rogue attempts
        assertEquals(leader, cluster.findLeader()?.nodeId)
        assertEquals(termBefore, cluster.node(leader).currentTerm)
        assertEquals(logIndexBefore, cluster.storage(leader).lastLogIndexAndTerm().first)
        assertTrue(bridge.inboundRejections(SecurityRejectionReason.PEER_REJECTED) >= 2L)
    }

    @Test
    fun encryptedRaftAndGovernanceChaos_dynamicMembershipTransferCrashRestartAndActiveAttacker_preservesAllInvariants() {
        val n1 = RaftNodeId("node-1")
        val n2 = RaftNodeId("node-2")
        val n3 = RaftNodeId("node-3")
        val n4 = RaftNodeId("node-4")
        val n5 = RaftNodeId("node-5")
        val roomId = RoomId("room-encrypted-chaos")

        val stateMachines = linkedMapOf<RaftNodeId, RoomGovernanceStateMachine>()
        val cluster = DeterministicRaftCluster(
            clusterConfig = RaftClusterConfig.withNonVoters(listOf(n1, n2, n3), emptyList()),
            timingConfig = RaftTimingConfig(heartbeatIntervalMs = 60L, minElectionTimeoutMs = 240L, maxElectionTimeoutMs = 460L),
            seed = 8805L,
            stateMachineDelegateFactory = { id ->
                RoomGovernanceStateMachine().also { stateMachines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        // Faulty transport with real packet loss, reordering, and duplication (duplicates trigger REPLAY_DETECTED!)
        cluster.transport.apply {
            baseDelayMs = 10L
            maxJitterMs = 20L
            dropRate = 0.04
            duplicateRate = 0.12
            reorderRate = 0.15
            reorderExtraDelayMaxMs = 60L
        }

        val bridge = SecureFaultyTransportBridge(
            roomId = roomId,
            cluster = cluster,
            identityAlgorithm = IdentityKeyAlgorithm.ED25519
        )
        bridge.establishFullMesh(setOf(n1, n2, n3))

        // Active attacker corrupts every 25th wire frame in transit -> AEAD must reject without destabilizing consensus
        var seenWireCount = 0L
        bridge.activeWireAttacker = { _, _, frame ->
            seenWireCount += 1L
            if (seenWireCount % 25L == 0L && frame.size > 16) {
                frame[frame.lastIndex] = (frame[frame.lastIndex].toInt() xor 0xFF).toByte()
            }
            frame
        }

        fun leaderCoordinator(): RoomGovernanceCoordinator {
            val lid = cluster.findLeader()?.nodeId ?: waitForLeader(cluster)
            return RoomGovernanceCoordinator(cluster.node(lid), requireNotNull(stateMachines[lid]))
        }

        // 1. Elect leader over encrypted AEAD transport and create Mode A room
        val initialLeader = waitForLeader(cluster)
        val p1 = PlayerId("player-1")
        val p2 = PlayerId("player-2")
        val p3 = PlayerId("player-3")
        val p4 = PlayerId("player-4")
        val p5 = PlayerId("player-5")

        assertTrue(
            leaderCoordinator().createRoom(
                actionId = ActionId("create-room"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = n1,
                creatorDisplayName = "علی",
                settings = LobbySettings(selectedGameId = "echo_test_game", maxPlayers = 8, minPlayersToStart = 2)
            ) is ProposalResult.Accepted
        )
        waitUntilAllLiveConverged(cluster, listOf(n1, n2, n3))

        assertTrue(leaderCoordinator().joinRoom(ActionId("join-p2"), p2, n2, "سارا") is ProposalResult.Accepted)
        assertTrue(leaderCoordinator().joinRoom(ActionId("join-p3"), p3, n3, "رضا") is ProposalResult.Accepted)
        waitUntilAllLiveConverged(cluster, listOf(n1, n2, n3))

        // 2. Dynamic membership §4.1: verify n4 & n5 via SAS, admit as Learners -> catch up -> PromoteToVoter
        val activeNodes = mutableListOf(n1, n2, n3)
        for ((joinerNode, joinerPlayer) in listOf(n4 to p4, n5 to p5)) {
            cluster.addNode(joinerNode)
            bridge.registerEndpoint(joinerNode)
            for (existing in activeNodes) {
                bridge.establishPairwiseSession(existing, joinerNode, confirmSas = true)
            }
            activeNodes += joinerNode

            // Verify Phase 5 admission gate passes before Raft membership change
            val leaderId = cluster.findLeader()?.nodeId ?: waitForLeader(cluster)
            assertTrue(
                bridge.endpoint(leaderId).admissionGate.checkPeerEligibleForClusterAndGovernance(
                    bridge.endpoint(joinerNode).publicIdentity
                ) is AdmissionSecurityGateResult.Admitted
            )

            assertTrue(
                leaderCoordinator().admitJoinerAsNonVoter(joinerNode, ActionId("add-${joinerNode.value}")) is MembershipChangeResult.Accepted
            )
            // Wait until learner catches up and AddNonVoter is committed
            assertTrue(
                "Learner ${joinerNode.value} must catch up over encrypted transport",
                cluster.runUntil(maxDurationMs = 15_000L, stepMs = 25L) {
                    val l = cluster.findLeader() ?: return@runUntil false
                    l.committedClusterConfig.isNonVoter(joinerNode) &&
                        l.learnerCatchUpStatus(joinerNode).caughtUp
                }
            )

            assertTrue(
                leaderCoordinator().promoteCaughtUpJoinerToVoter(joinerNode, ActionId("promote-${joinerNode.value}")) is MembershipChangeResult.Accepted
            )
            assertTrue(
                "Promoted voter ${joinerNode.value} must be committed",
                cluster.runUntil(maxDurationMs = 15_000L, stepMs = 25L) {
                    val l = cluster.findLeader() ?: return@runUntil false
                    l.committedClusterConfig.isVoter(joinerNode)
                }
            )

            assertTrue(
                leaderCoordinator().joinRoom(ActionId("join-${joinerPlayer.value}"), joinerPlayer, joinerNode, "بازیکن-${joinerNode.value}") is ProposalResult.Accepted
            )
            waitUntilAllLiveConverged(cluster, activeNodes)
        }

        // 3. Ready-Lock invariant (lobby setting change resets all ready flags) + StartMatch over encrypted links
        assertTrue(leaderCoordinator().setPlayerReady(ActionId("ready-pre-p1"), p1, true) is ProposalResult.Accepted)
        assertTrue(leaderCoordinator().setPlayerReady(ActionId("ready-pre-p2"), p2, true) is ProposalResult.Accepted)
        waitUntilAllLiveConverged(cluster, activeNodes)
        assertTrue(leaderCoordinator().roomState.participants.getValue(p1).isReady)

        // Updating lobby settings MUST reset ready flags across all players (Mode A Ready-Lock)
        assertTrue(
            leaderCoordinator().updateLobbySettings(
                actionId = ActionId("update-settings-reset-ready"),
                actorPlayerId = p2,
                newSettings = LobbySettings(selectedGameId = "echo_test_game", maxPlayers = 8, minPlayersToStart = 2, customOptions = mapOf("rounds" to "5"))
            ) is ProposalResult.Accepted
        )
        waitUntilAllLiveConverged(cluster, activeNodes)
        for (pid in listOf(p1, p2, p3, p4, p5)) {
            assertFalse("Ready-Lock must reset ready flag for ${pid.value}", leaderCoordinator().roomState.participants.getValue(pid).isReady)
        }

        for (pid in listOf(p1, p2, p3, p4, p5)) {
            assertTrue(leaderCoordinator().setPlayerReady(ActionId("ready-${pid.value}"), pid, true) is ProposalResult.Accepted)
        }
        waitUntilAllLiveConverged(cluster, activeNodes)
        assertTrue(leaderCoordinator().startMatch(ActionId("start-match"), p1) is ProposalResult.Accepted)
        waitUntilAllLiveConverged(cluster, activeNodes)
        assertEquals(RoomPhase.IN_MATCH, leaderCoordinator().roomState.phase)

        // 4. Active attacker replays captured historical frame AND injects reflected frame -> rejected cleanly
        val captured = bridge.capturedFramesSnapshot().first { frame ->
            val rxChannel = bridge.endpoint(frame.to).channelTo(frame.from)
            rxChannel != null && rxChannel.highestAcceptedInboundSequence >= frame.sequenceNumber
        }
        val replayResult = bridge.injectRawWireFrameAtReceiver(captured.from, captured.to, captured.frameBytes)
        assertTrue(replayResult is FrameOpenResult.Rejected)
        val reflectionResult = bridge.injectRawWireFrameAtReceiver(captured.to, captured.from, captured.frameBytes)
        assertTrue(reflectionResult is FrameOpenResult.Rejected)
        assertEquals(SecurityRejectionReason.INVALID_DIRECTION, (reflectionResult as FrameOpenResult.Rejected).reason)

        // 5. Leadership transfer (§3.10) over encrypted AEAD channel
        val leaderBeforeTransfer = cluster.findLeader()?.nodeId ?: waitForLeader(cluster)
        val targetLeader = activeNodes.first { it != leaderBeforeTransfer }
        assertTrue(cluster.transferLeadershipFromLeader(targetLeader) is LeadershipTransferResult.Started)
        assertTrue(
            "Leadership transfer must complete over encrypted transport",
            cluster.runUntil(maxDurationMs = 10_000L, stepMs = 25L) {
                cluster.findLeader()?.nodeId == targetLeader
            }
        )

        // 6. Crash a follower, continue encrypted governance (Early Termination vote), then restart with fresh X25519 sessions!
        val currentLeader = requireNotNull(cluster.findLeader()).nodeId
        val crashVictim = activeNodes.first { it != currentLeader }
        val survivingNodes = activeNodes.filter { it != crashVictim }
        cluster.crashNode(crashVictim)

        val voteStartMs = cluster.clock.nowMs()
        assertTrue(
            leaderCoordinator().proposeEarlyTermination(ActionId("vote-prop"), p1, "v-1", voteStartMs) is ProposalResult.Accepted
        )
        waitUntilAllLiveConverged(cluster, survivingNodes)
        assertTrue(
            leaderCoordinator().castEarlyTerminationVote(ActionId("vote-p2"), p2, "v-1", true, voteStartMs + 500L) is ProposalResult.Accepted
        )
        assertTrue(
            leaderCoordinator().castEarlyTerminationVote(ActionId("vote-p3"), p3, "v-1", true, voteStartMs + 600L) is ProposalResult.Accepted
        )
        waitUntilAllLiveConverged(cluster, survivingNodes)

        // Restart crashed node with persisted identity and fresh forward-secret X25519 sessions
        cluster.restartNode(crashVictim)
        bridge.restartNodeWithFreshSessions(crashVictim)

        // Remove temporary active wire corruption to let final catch-up converge smoothly
        bridge.activeWireAttacker = null
        cluster.transport.dropRate = 0.0
        cluster.transport.duplicateRate = 0.05
        cluster.transport.reorderRate = 0.05
        waitUntilAllLiveConverged(cluster, activeNodes)

        // 7. Dynamic Leave (§4.1–4.2): p5/n5 leaves the room and is removed from Raft voters over encrypted transport
        val leaderBeforeLeave = cluster.findLeader()?.nodeId ?: waitForLeader(cluster)
        val leavingNode = if (leaderBeforeLeave == n5) n4 else n5
        val leavingPlayer = if (leavingNode == n5) p5 else p4
        assertTrue(
            leaderCoordinator().leaveRoom(ActionId("leave-${leavingPlayer.value}"), leavingPlayer) is ProposalResult.Accepted
        )
        waitUntilAllLiveConverged(cluster, activeNodes)

        assertTrue(
            leaderCoordinator().removeNodeFromCluster(leavingNode, ActionId("remove-${leavingNode.value}")) is MembershipChangeResult.Accepted
        )
        val remainingNodes = activeNodes.filter { it != leavingNode }
        assertTrue(
            "Removal of ${leavingNode.value} must commit over encrypted transport",
            cluster.runUntil(maxDurationMs = 15_000L, stepMs = 25L) {
                val l = cluster.findLeader() ?: return@runUntil false
                !l.committedClusterConfig.isVoter(leavingNode) &&
                    !l.committedClusterConfig.isNonVoter(leavingNode)
            }
        )
        waitUntilAllLiveConverged(cluster, remainingNodes)

        // Verify all 10 Raft safety invariants + identical RoomState & governance invariants across all remaining live nodes!
        checker.verify(cluster)
        val expectedRoomState = requireNotNull(stateMachines[remainingNodes.first()]).state
        assertEquals(RoomGovernanceMode.HOSTLESS_READY_LOCK, expectedRoomState.mode)
        assertNull(expectedRoomState.humanHostPlayerId)
        assertEquals(RoomPhase.LOBBY, expectedRoomState.phase)
        assertEquals(VoteResolution.PASSED_EARLY_TERMINATION, expectedRoomState.lastCompletedVote?.resolution)
        assertEquals(1, expectedRoomState.completedMatchCount)
        assertTrue("Room seated player count must stay <= 12", expectedRoomState.seatedParticipants.size <= 12)
        assertEquals(ParticipantStatus.LEFT, expectedRoomState.participants.getValue(leavingPlayer).status)
        assertEquals(4, expectedRoomState.activeParticipants.size)

        val expectedVoters = remainingNodes.toSet()
        for (nodeId in remainingNodes) {
            assertEquals("RoomState diverged on ${nodeId.value}", expectedRoomState, stateMachines[nodeId]?.state)
            assertEquals("Committed voters diverged on ${nodeId.value}", expectedVoters, cluster.node(nodeId).committedClusterConfig.voters)
        }

        // Verify cryptographic traffic actually flowed and attacks/duplicates were actively rejected!
        assertTrue("Expected encrypted frames sent > 100, got ${bridge.encryptedFramesSentCount}", bridge.encryptedFramesSentCount > 100L)
        assertTrue("Expected decrypted frames delivered > 50, got ${bridge.decryptedFramesDeliveredCount}", bridge.decryptedFramesDeliveredCount > 50L)
        assertTrue(
            "Expected AEAD tag rejections from active wire attacker, got ${bridge.inboundRejections(SecurityRejectionReason.AUTHENTICATION_TAG_FAILED)}",
            bridge.inboundRejections(SecurityRejectionReason.AUTHENTICATION_TAG_FAILED) > 0L
        )
        assertTrue(
            "Expected replay rejections from duplicateRate + attacker replay, got ${bridge.inboundRejections(SecurityRejectionReason.REPLAY_DETECTED)}",
            bridge.inboundRejections(SecurityRejectionReason.REPLAY_DETECTED) > 0L
        )
        assertTrue(
            "Expected reflection rejection, got ${bridge.inboundRejections(SecurityRejectionReason.INVALID_DIRECTION)}",
            bridge.inboundRejections(SecurityRejectionReason.INVALID_DIRECTION) >= 1L
        )
        assertNotNull(initialLeader)
    }
}
