package com.example.raft

import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftTimingConfig
import com.example.raft.model.ActionId
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftLogEntryType
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.RaftSafetyInvariantChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * سناریوهای قطعی انتخابات (سناریوهای ۱ تا ۸).
 */
class RaftElectionSafetyTest {

    @Test
    fun scenario01_singleNodeElectionAndCommit() {
        val cluster = DeterministicRaftCluster.create(voterCount = 1, seed = 101L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(10_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leader = cluster.findLeader()!!
        assertEquals(RaftNodeId("n1"), leader.nodeId)
        assertEquals(1L, leader.currentTerm)
        assertEquals(1L, leader.commitIndex)

        val res = cluster.proposeToLeader(ActionId("s1-a1"), "cmd-1")
        assertTrue(res is ProposalResult.Accepted)
        assertEquals(2L, leader.commitIndex)
        assertTrue(leader.stateMachine.isActionApplied(ActionId("s1-a1")))
        checker.verify(cluster)
    }

    @Test
    fun scenario02_threeNodeElection() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 102L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaders = cluster.leaders()
        assertEquals(1, leaders.size)
        val leader = leaders.single()

        assertTrue(cluster.runUntil(5_000L) {
            cluster.liveNodesSnapshot().values.all { it.commitIndex >= 1L && it.leaderId == leader.nodeId }
        })
        checker.verify(cluster)
    }

    @Test
    fun scenario03_fiveNodeElection() {
        val cluster = DeterministicRaftCluster.create(voterCount = 5, seed = 103L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        assertEquals(1, cluster.leaders().size)
        val leader = cluster.findLeader()!!

        assertTrue(cluster.runUntil(5_000L) {
            cluster.liveNodesSnapshot().values.all { it.commitIndex >= 1L && it.leaderId == leader.nodeId }
        })
        checker.verify(cluster)
    }

    @Test
    fun scenario04_simultaneousElectionsResolveCleanlyOnLaterTerm() {
        // Use a narrow election timeout window initially to encourage split votes, then verify deterministic resolution
        val timing = RaftTimingConfig(
            heartbeatIntervalMs = 500L,
            minElectionTimeoutMs = 2_000L,
            maxElectionTimeoutMs = 2_600L
        )
        val cluster = DeterministicRaftCluster.create(voterCount = 4, timingConfig = timing, seed = 104L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        // Advance time so multiple nodes can timeout concurrently in the 4-node cluster (split vote 2-2 possible)
        assertTrue(cluster.runUntil(30_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        assertEquals(1, cluster.leaders().size)
        assertTrue(checker.leadersObservedByTerm().values.all { it.size <= 1 })
        checker.verify(cluster)
    }

    @Test
    fun scenario05_staleLogCandidateIsRejectedByUpToDateVoters() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 105L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        val n1 = RaftNodeId("n1")
        val n2 = RaftNodeId("n2")
        val n3 = RaftNodeId("n3")

        // Pre-populate n1 and n2 with a newer log term than n3 (simulating prior replication where n3 lagged)
        val entry1 = RaftLogEntry(1L, 2L, RaftLogEntryType.NO_OP, null, VersionedPayloadEnvelope.noOp())
        val entry2 = RaftLogEntry(2L, 2L, RaftLogEntryType.COMMAND, ActionId("a-up"), VersionedPayloadEnvelope.utf8Command("x"))
        cluster.storage(n1).appendEntries(listOf(entry1, entry2))
        cluster.storage(n2).appendEntries(listOf(entry1, entry2))
        cluster.storage(n3).appendEntries(listOf(RaftLogEntry(1L, 1L, RaftLogEntryType.NO_OP, null, VersionedPayloadEnvelope.noOp())))

        // Directly deliver a higher-term RequestVote from stale candidate n3 (lastLogIndex=1, lastLogTerm=1) to n1 and n2
        cluster.node(n1).onMessage(
            from = n3,
            message = RaftMessage.RequestVoteRequest(
                term = 3L,
                candidateId = n3,
                lastLogIndex = 1L,
                lastLogTerm = 1L
            )
        )
        cluster.node(n2).onMessage(
            from = n3,
            message = RaftMessage.RequestVoteRequest(
                term = 3L,
                candidateId = n3,
                lastLogIndex = 1L,
                lastLogTerm = 1L
            )
        )

        val responses = cluster.transport.sentMessageAuditSnapshot()
            .map { it.message }
            .filterIsInstance<RaftMessage.RequestVoteResponse>()
        assertEquals(2, responses.size)
        assertTrue(responses.all { !it.voteGranted })
        checker.verify(cluster)
    }

    @Test
    fun scenario06_twoCandidatesSameTermAtMostOneLeader() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 106L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        val n1 = RaftNodeId("n1")
        val n2 = RaftNodeId("n2")
        val n3 = RaftNodeId("n3")

        // Force both n1 and n2 to send RequestVote in term 1 to n3
        cluster.node(n3).onMessage(
            from = n1,
            message = RaftMessage.RequestVoteRequest(term = 1L, candidateId = n1, lastLogIndex = 0L, lastLogTerm = 0L)
        )
        cluster.node(n3).onMessage(
            from = n2,
            message = RaftMessage.RequestVoteRequest(term = 1L, candidateId = n2, lastLogIndex = 0L, lastLogTerm = 0L)
        )

        val responses = cluster.transport.sentMessageAuditSnapshot()
            .filter { it.from == n3 && it.message is RaftMessage.RequestVoteResponse }
            .map { it.to to (it.message as RaftMessage.RequestVoteResponse) }
        assertEquals(2, responses.size)
        assertTrue(responses[0].second.voteGranted)
        assertEquals(n1, responses[0].first)
        assertFalse(responses[1].second.voteGranted)
        assertEquals(n2, responses[1].first)
        assertEquals(n1, cluster.storage(n3).loadHardState().votedFor)
        checker.verify(cluster)
    }

    @Test
    fun scenario07_higherTermForcesLeaderToStepDown() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 107L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val oldLeader = cluster.findLeader()!!
        val oldTerm = oldLeader.currentTerm
        val peer = cluster.clusterConfig.voters.first { it != oldLeader.nodeId }

        oldLeader.onMessage(
            from = peer,
            message = RaftMessage.AppendEntriesRequest(
                term = oldTerm + 5L,
                leaderId = peer,
                prevLogIndex = 0L,
                prevLogTerm = 0L,
                entries = emptyList(),
                leaderCommit = 0L
            )
        )

        assertEquals(RaftRole.FOLLOWER, oldLeader.role)
        assertEquals(oldTerm + 5L, oldLeader.currentTerm)
        assertEquals(peer, oldLeader.leaderId)
        assertEquals(null, oldLeader.votedFor)
        assertEquals(oldTerm + 5L, cluster.storage(oldLeader.nodeId).loadHardState().currentTerm)
        checker.verify(cluster)
    }

    @Test
    fun scenario08_leaderHeartbeatsSuppressFollowerElections() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 108L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val electedLeader = cluster.findLeader()!!
        val electedTerm = electedLeader.currentTerm

        // Advance across > 5x maxElectionTimeout (35 seconds): heartbeats must keep the same leader and term
        cluster.runUntil(35_000L, stepMs = 100L) { false }

        val currentLeader = cluster.findLeader()
        assertNotNull(currentLeader)
        assertEquals(electedLeader.nodeId, currentLeader!!.nodeId)
        assertEquals(electedTerm, currentLeader.currentTerm)
        assertTrue(cluster.liveNodesSnapshot().values.all { it.currentTerm == electedTerm })
        checker.verify(cluster)
    }
}
