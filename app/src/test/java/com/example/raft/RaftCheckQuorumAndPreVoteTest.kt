package com.example.raft

import com.example.raft.core.IdempotentActionExecutor
import com.example.raft.core.LogicalClock
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftNode
import com.example.raft.core.RaftStateMachine
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.ActionId
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.raft.storage.InMemoryRaftStorage
import com.example.raft.storage.SimulatedNodeCrashException
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.RaftSafetyInvariantChecker
import com.example.raft.transport.RaftTransport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * آزمون‌های سخت‌سازی فاز ۳.۱:
 * - CheckQuorum (§6.2): عقب‌نشینی رهبر منزوی در اقلیت بدون انتظار برای پیام دوره بالاتر
 * - PreVote (§9.6): جلوگیری از اختلال رهبر سالم هنگام بازگشت گره جداشده و تداوم انتخابات عادی
 * - پنجره کرش بین پایدارسازی durableCommitIndex، اعمال فرمان و پیشروی lastApplied
 */
class RaftCheckQuorumAndPreVoteTest {

    @Test
    fun checkQuorum_isolatedLeaderStepsDownWithinMinElectionTimeoutAndRejectsProposals() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 401L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val initialTerm = cluster.node(leaderId).currentTerm
        val majority = cluster.clusterConfig.voters.filter { it != leaderId }.toSet()

        // Healthy leader remains leader across multiple CheckQuorum windows (12s)
        cluster.runUntil(12_000L, stepMs = 100L) { false }
        assertEquals(RaftRole.LEADER, cluster.node(leaderId).role)
        assertEquals(initialTerm, cluster.node(leaderId).currentTerm)

        // Isolate leader into minority partition; it must step down within minElectionTimeoutMs (4s)
        cluster.transport.partition(setOf(leaderId), majority)
        assertTrue(cluster.runUntil(4_500L, stepMs = 50L) {
            cluster.node(leaderId).role != RaftRole.LEADER
        })
        assertNotEquals(RaftRole.LEADER, cluster.node(leaderId).role)

        // Stepped-down isolated node must reject client proposals
        val rejected = cluster.node(leaderId).proposeCommand(
            ActionId("stale-read-write"),
            VersionedPayloadEnvelope.utf8Command("باید-رد-شود")
        )
        assertTrue(rejected is ProposalResult.NotLeader)
        checker.verify(cluster)
    }

    @Test
    fun preVote_partitionedFollowerDoesNotIncrementTermOrDisruptHealthyLeaderUponReconnection() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 402L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val healthyLeaderId = cluster.findLeader()!!.nodeId
        val healthyTerm = cluster.node(healthyLeaderId).currentTerm
        val followers = cluster.clusterConfig.voters.filter { it != healthyLeaderId }
        val isolatedFollower = followers[0]
        val connectedFollower = followers[1]

        // Wait until all 3 nodes share healthyTerm and commit NO_OP
        assertTrue(cluster.runUntil(5_000L) {
            cluster.liveNodesSnapshot().values.all { it.currentTerm == healthyTerm && it.commitIndex >= 1L }
        })

        // Disconnect isolatedFollower for 30 seconds (> 4x maxElectionTimeoutMs)
        cluster.transport.disconnectNode(isolatedFollower)
        assertTrue(cluster.proposeToLeader(ActionId("pv-cmd-1"), "پیش-از-وصل") is ProposalResult.Accepted)
        cluster.runUntil(30_000L, stepMs = 100L) { false }

        // With PreVote, isolatedFollower must NOT inflate its currentTerm!
        assertEquals(healthyTerm, cluster.node(isolatedFollower).currentTerm)
        assertEquals(RaftRole.PRE_CANDIDATE, cluster.node(isolatedFollower).role)
        assertEquals(RaftRole.LEADER, cluster.node(healthyLeaderId).role)
        assertEquals(healthyTerm, cluster.node(healthyLeaderId).currentTerm)
        assertTrue(cluster.node(connectedFollower).stateMachine.isActionApplied(ActionId("pv-cmd-1")))

        // Reconnect isolatedFollower and explicitly deliver its PreVoteRequest to BOTH healthyLeader and connectedFollower
        // before the next leader heartbeat arrives: BOTH must reject PreVote without incrementing currentTerm!
        cluster.transport.reconnectNode(isolatedFollower)
        val (isoLastIdx, isoLastTerm) = cluster.node(isolatedFollower).lastLogIndexAndTerm()
        val preVoteReq = RaftMessage.PreVoteRequest(
            term = healthyTerm + 1L,
            candidateId = isolatedFollower,
            lastLogIndex = isoLastIdx,
            lastLogTerm = isoLastTerm
        )
        cluster.node(healthyLeaderId).onMessage(isolatedFollower, preVoteReq)
        cluster.node(connectedFollower).onMessage(isolatedFollower, preVoteReq)

        assertTrue(cluster.runUntil(10_000L) {
            cluster.node(isolatedFollower).stateMachine.isActionApplied(ActionId("pv-cmd-1")) &&
                cluster.node(isolatedFollower).role == RaftRole.FOLLOWER
        })
        assertEquals(RaftRole.LEADER, cluster.node(healthyLeaderId).role)
        assertEquals(healthyTerm, cluster.node(healthyLeaderId).currentTerm)
        assertEquals(healthyTerm, cluster.node(connectedFollower).currentTerm)
        assertEquals(healthyTerm, cluster.node(isolatedFollower).currentTerm)
        val rejectedPreVotes = cluster.transport.sentMessageAuditSnapshot()
            .map { it.message }
            .filterIsInstance<RaftMessage.PreVoteResponse>()
            .filter { !it.voteGranted }
        assertTrue(rejectedPreVotes.size >= 2)
        checker.verify(cluster)
    }

    @Test
    fun preVote_normalElectionStillSucceedsAfterLeaderCrash() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 403L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val firstLeaderId = cluster.findLeader()!!.nodeId
        val firstTerm = cluster.node(firstLeaderId).currentTerm
        assertTrue(cluster.proposeToLeader(ActionId("pv-before-crash"), "قبل-کرش") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(ActionId("pv-before-crash")) }
        })

        // Crash leader; surviving 2 followers must complete PreVote -> real Candidate -> Leader
        cluster.crashNode(firstLeaderId)
        assertTrue(cluster.runUntil(20_000L) {
            val l = cluster.findLeader()
            l != null && l.nodeId != firstLeaderId && l.currentTerm > firstTerm && l.noOpCommittedInCurrentTerm
        })
        assertTrue(cluster.proposeToLeader(ActionId("pv-after-crash"), "بعد-کرش") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(8_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(ActionId("pv-after-crash")) }
        })
        checker.verify(cluster)
    }

    @Test
    fun crashBetweenCommitAndApply_replaysWithoutSkipAndPreventsDuplicateDelegateExecution() {
        val nodeId = RaftNodeId("n1")
        val config = RaftClusterConfig.fixedVoters(listOf(nodeId))
        val storage = InMemoryRaftStorage(ownerNodeId = nodeId)
        val clock = LogicalClock(0L)
        val noopTransport = object : RaftTransport {
            override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
        }
        val persistentSideEffectLog = mutableListOf<ActionId>()
        val persistentDelegate = object : RaftStateMachine {
            override fun apply(entry: RaftLogEntry) {
                entry.actionId?.let { persistentSideEffectLog += it }
            }
        }

        // Session 1: elect leader, then crash AFTER durableCommitIndex persists and BEFORE apply runs
        val node1 = RaftNode(
            nodeId = nodeId,
            clusterConfig = config,
            storage = storage,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(11L),
            stateMachine = IdempotentActionExecutor(delegate = persistentDelegate, durableStorage = storage)
        )
        clock.advanceBy(7_000L)
        node1.tick()
        assertTrue(node1.noOpCommittedInCurrentTerm)

        storage.crashAfterNextCommitSave = true
        val act1 = ActionId("window-2a-cmd")
        try {
            node1.proposeCommand(act1, VersionedPayloadEnvelope.utf8Command("اول"))
            fail("Expected crash after durableCommitIndex save")
        } catch (_: SimulatedNodeCrashException) {
            // expected
        }
        assertEquals(2L, storage.loadHardState().durableCommitIndex)
        assertEquals(0, persistentSideEffectLog.size)

        // Session 2: restart replays act1 deterministically, then crashes AFTER delegate+record and BEFORE lastApplied advances!
        val node2 = RaftNode(
            nodeId = nodeId,
            clusterConfig = config,
            storage = storage,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(12L),
            stateMachine = IdempotentActionExecutor(delegate = persistentDelegate, durableStorage = storage)
        )
        assertEquals(listOf(act1), persistentSideEffectLog)
        assertEquals(2L, node2.lastApplied)

        clock.advanceBy(7_000L)
        node2.tick()
        assertTrue(node2.noOpCommittedInCurrentTerm)

        val act2 = ActionId("window-2b-cmd")
        node2.onBeforeAdvanceLastApplied = { entry ->
            if (entry.actionId == act2) {
                throw SimulatedNodeCrashException(nodeId, "Crash after delegate apply before lastApplied advances")
            }
        }
        try {
            node2.proposeCommand(act2, VersionedPayloadEnvelope.utf8Command("دوم"))
            fail("Expected crash before lastApplied advances")
        } catch (_: SimulatedNodeCrashException) {
            // expected
        }
        assertTrue(node2.lastApplied < node2.commitIndex)
        assertEquals(listOf(act1, act2), persistentSideEffectLog)

        // Session 3: restart must NOT execute act1 or act2 a second time on persistentDelegate!
        val executor3 = IdempotentActionExecutor(delegate = persistentDelegate, durableStorage = storage)
        val node3 = RaftNode(
            nodeId = nodeId,
            clusterConfig = config,
            storage = storage,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(13L),
            stateMachine = executor3
        )
        assertEquals(node3.commitIndex, node3.lastApplied)
        assertEquals(listOf(act1, act2), persistentSideEffectLog)
        assertEquals(2, executor3.durableDuplicateSkippedCount())
    }
}
