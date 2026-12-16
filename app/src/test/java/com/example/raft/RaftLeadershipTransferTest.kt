package com.example.raft

import com.example.raft.core.LeadershipTransferResult
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftTimingConfig
import com.example.raft.model.ActionId
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.RaftSafetyInvariantChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های انتقال رهبری Raft (§3.10 Ongaro):
 * - انتقال تمیز به رأی‌دهنده همگام در حالت فعال بودن PreVote
 * - انتقال به رأی‌دهنده جامانده (همگام‌سازی سریع پیش از ارسال TimeoutNow)
 * - انصراف تمیز در صورت پارتیشن یا کرش هدف و ازسرگیری پذیرش پیشنهادها
 * - رد هدف غیررأی‌دهنده، ناشناس یا خود رهبر
 */
class RaftLeadershipTransferTest {

    @Test
    fun cleanHandoffToCaughtUpVoter_whilePreVoteIsEnabled_completesImmediately() {
        val cluster = DeterministicRaftCluster.create(
            voterCount = 3,
            timingConfig = RaftTimingConfig(enablePreVote = true, enableCheckQuorum = true),
            seed = 501L
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val oldLeaderId = cluster.findLeader()!!.nodeId
        val oldTerm = cluster.node(oldLeaderId).currentTerm
        val targetId = cluster.clusterConfig.voters.first { it != oldLeaderId }

        // Ensure target is fully caught up
        assertTrue(cluster.proposeToLeader(ActionId("lt-pre-1"), "قبل-انتقال") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            cluster.node(targetId).stateMachine.isActionApplied(ActionId("lt-pre-1"))
        })

        val transferStartMs = cluster.clock.nowMs()
        val result = cluster.transferLeadershipFromLeader(targetId)
        assertTrue(result is LeadershipTransferResult.Started)

        // While transfer is in progress, leader MUST reject new proposals
        val blockedProposal = cluster.proposeToLeader(ActionId("lt-blocked"), "مسدود")
        assertTrue(blockedProposal is ProposalResult.LeadershipTransferInProgress)

        // Transfer MUST complete rapidly (well under minElectionTimeoutMs = 4000ms) despite PreVote being enabled!
        assertTrue(cluster.runUntil(1_500L) {
            val l = cluster.findLeader()
            l != null && l.nodeId == targetId && l.noOpCommittedInCurrentTerm
        })
        val elapsedMs = cluster.clock.nowMs() - transferStartMs
        assertTrue("Expected fast handoff < 1500ms, took ${elapsedMs}ms", elapsedMs < 1_500L)
        assertEquals(oldTerm + 1L, cluster.node(targetId).currentTerm)
        assertEquals(RaftRole.FOLLOWER, cluster.node(oldLeaderId).role)

        // Verify TimeoutNowRequest was actually sent and PreVote was bypassed
        val timeoutNowAudits = cluster.transport.sentMessageAuditSnapshot()
            .filter { it.from == oldLeaderId && it.to == targetId && it.message is RaftMessage.TimeoutNowRequest }
        assertTrue(timeoutNowAudits.isNotEmpty())

        // New leader immediately commits new proposals
        val postTransfer = cluster.proposeToLeader(ActionId("lt-post-1"), "بعد-انتقال")
        assertTrue(postTransfer is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(ActionId("lt-post-1")) }
        })
        checker.verify(cluster)
    }

    @Test
    fun handoffToLaggingVoter_catchesUpLogFirstThenSendsTimeoutNow() {
        val cluster = DeterministicRaftCluster.create(
            voterCount = 3,
            timingConfig = RaftTimingConfig(
                maxEntriesPerAppend = 1,
                enablePreVote = true,
                enableCheckQuorum = true
            ),
            seed = 502L
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val oldLeaderId = cluster.findLeader()!!.nodeId
        val laggingTarget = cluster.clusterConfig.voters.first { it != oldLeaderId }

        // Disconnect laggingTarget while leader commits 6 entries on majority (leader + third voter)
        cluster.transport.disconnectNode(laggingTarget)
        for (i in 1..6) {
            assertTrue(cluster.proposeToLeader(ActionId("lag-cmd-$i"), "عقب‌افتاده-$i") is ProposalResult.Accepted)
        }
        assertTrue(cluster.runUntil(10_000L) {
            cluster.node(oldLeaderId).commitIndex >= 7L
        })
        assertTrue(cluster.node(laggingTarget).lastLogIndexAndTerm().first < 7L)

        // Reconnect laggingTarget and immediately initiate leadership transfer
        cluster.transport.reconnectNode(laggingTarget)
        val res = cluster.transferLeadershipFromLeader(laggingTarget)
        assertTrue(res is LeadershipTransferResult.Started)

        // TimeoutNow must NOT be sent before laggingTarget is caught up
        val earlyTimeoutNow = cluster.transport.sentMessageAuditSnapshot()
            .filter { it.message is RaftMessage.TimeoutNowRequest }
        assertTrue(earlyTimeoutNow.isEmpty())

        // Leader fast-tracks catch-up, sends TimeoutNow once caught up, and target becomes leader!
        assertTrue(cluster.runUntil(4_000L) {
            val l = cluster.findLeader()
            l != null && l.nodeId == laggingTarget && l.noOpCommittedInCurrentTerm
        })
        assertEquals(RaftRole.LEADER, cluster.node(laggingTarget).role)
        assertTrue(cluster.node(laggingTarget).stateMachine.isActionApplied(ActionId("lag-cmd-6")))
        checker.verify(cluster)
    }

    @Test
    fun transferAbortedCleanlyWhenTargetPartitionedOrCrashed_andLeaderResumesProposals() {
        val cluster = DeterministicRaftCluster.create(
            voterCount = 3,
            timingConfig = RaftTimingConfig(
                minElectionTimeoutMs = 4_000L,
                leadershipTransferTimeoutMs = 2_000L
            ),
            seed = 503L
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val crashedTarget = cluster.clusterConfig.voters.first { it != leaderId }

        // Crash target, then initiate transfer
        cluster.crashNode(crashedTarget)
        val start = cluster.transferLeadershipFromLeader(crashedTarget)
        assertTrue(start is LeadershipTransferResult.Started)
        assertEquals(crashedTarget, cluster.node(leaderId).leadershipTransferTarget)

        // Proposals rejected during active transfer window
        assertTrue(cluster.proposeToLeader(ActionId("blocked-during-abort"), "x") is ProposalResult.LeadershipTransferInProgress)

        // Advance past leadershipTransferTimeoutMs (2_000ms) -> leader aborts transfer cleanly and resumes!
        assertTrue(cluster.runUntil(3_000L) {
            cluster.node(leaderId).role == RaftRole.LEADER &&
                cluster.node(leaderId).leadershipTransferTarget == null
        })
        assertNull(cluster.node(leaderId).leadershipTransferTarget)

        val resumed = cluster.proposeToLeader(ActionId("resumed-after-abort"), "ادامه-عادی")
        assertTrue(resumed is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            cluster.node(leaderId).stateMachine.isActionApplied(ActionId("resumed-after-abort"))
        })
        checker.verify(cluster)
    }

    @Test
    fun rejectTransferToNonVoterUnknownNodeOrSelf() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, nonVoterCount = 1, seed = 504L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leader = cluster.findLeader()!!
        val nonVoter = RaftNodeId("nv1")
        val unknown = RaftNodeId("ghost-node")

        assertEquals(LeadershipTransferResult.TargetIsSelf, leader.transferLeadership(leader.nodeId))
        assertEquals(LeadershipTransferResult.TargetNotVoter(nonVoter), leader.transferLeadership(nonVoter))
        assertEquals(LeadershipTransferResult.TargetNotVoter(unknown), leader.transferLeadership(unknown))

        // Follower also rejects transfer request with NotLeader
        val follower = cluster.liveNodesSnapshot().values.first { it.nodeId != leader.nodeId && it.role == RaftRole.FOLLOWER }
        assertTrue(follower.transferLeadership(leader.nodeId) is LeadershipTransferResult.NotLeader)
        checker.verify(cluster)
    }

    @Test
    fun requestVoteWithLeadershipTransferTrue_rejectsRemovedServerNonVoterAndStaleLogWithoutDisruptingCluster() {
        val cluster = DeterministicRaftCluster.create(
            voterCount = 4,
            nonVoterCount = 1,
            timingConfig = RaftTimingConfig(enablePreVote = true, enableCheckQuorum = true),
            seed = 505L
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leader = cluster.findLeader()!!
        val nonVoterId = RaftNodeId("nv1")
        val followerVoters = leader.clusterConfig.voters.filter { it != leader.nodeId }.sortedBy { it.value }
        val removedServerId = followerVoters[0]
        val healthyFollower = cluster.node(followerVoters[1])
        val thirdVoterId = followerVoters[2]

        // Remove removedServerId from the cluster and commit some commands so active voters have a non-empty log
        val rmRes = cluster.proposeMembershipChangeToLeader(
            com.example.raft.core.MembershipChange.RemoveServer(removedServerId),
            actionId = ActionId("lt-guard-rm")
        )
        assertTrue(rmRes is com.example.raft.core.MembershipChangeResult.Accepted)
        val rmIdx = (rmRes as com.example.raft.core.MembershipChangeResult.Accepted).index
        assertTrue(cluster.proposeToLeader(ActionId("lt-guard-cmd"), "لاگ-جدید") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(10_000L) {
            leader.committedConfigLogIndex >= rmIdx &&
                healthyFollower.committedConfigLogIndex >= rmIdx &&
                healthyFollower.stateMachine.isActionApplied(ActionId("lt-guard-cmd"))
        })

        val healthyTerm = leader.currentTerm
        val (leaderLastIdx, leaderLastTerm) = leader.lastLogIndexAndTerm()

        // 1. Removed server sends RequestVote(term = healthyTerm + 10, isLeadershipTransfer = true) to leader AND follower:
        //    MUST be rejected with voteGranted = false, ZERO term bump, and ZERO leader disruption!
        val beforeRemovedAuditSize = cluster.transport.sentMessageAuditSnapshot().size
        leader.onMessage(
            from = removedServerId,
            message = RaftMessage.RequestVoteRequest(
                term = healthyTerm + 10L,
                candidateId = removedServerId,
                lastLogIndex = leaderLastIdx,
                lastLogTerm = leaderLastTerm,
                isLeadershipTransfer = true
            )
        )
        healthyFollower.onMessage(
            from = removedServerId,
            message = RaftMessage.RequestVoteRequest(
                term = healthyTerm + 10L,
                candidateId = removedServerId,
                lastLogIndex = leaderLastIdx,
                lastLogTerm = leaderLastTerm,
                isLeadershipTransfer = true
            )
        )
        assertEquals(RaftRole.LEADER, leader.role)
        assertEquals(healthyTerm, leader.currentTerm)
        assertEquals(healthyTerm, healthyFollower.currentTerm)
        val removedResponses = cluster.transport.sentMessageAuditSnapshot()
            .drop(beforeRemovedAuditSize)
            .map { it.message }
            .filterIsInstance<RaftMessage.RequestVoteResponse>()
        assertEquals(2, removedResponses.size)
        assertTrue(removedResponses.all { !it.voteGranted && it.term == healthyTerm })

        // 1b. Removed server sending TimeoutNowRequest(term = healthyTerm + 10) is also rejected without term bump!
        healthyFollower.onMessage(
            from = removedServerId,
            message = RaftMessage.TimeoutNowRequest(
                term = healthyTerm + 10L,
                leaderId = removedServerId
            )
        )
        assertEquals(RaftRole.FOLLOWER, healthyFollower.role)
        assertEquals(healthyTerm, healthyFollower.currentTerm)

        // 2. Non-voting learner sends RequestVote(term = healthyTerm + 10, isLeadershipTransfer = true):
        //    MUST be rejected with voteGranted = false, ZERO term bump, and ZERO leader disruption!
        val beforeNonVoterAuditSize = cluster.transport.sentMessageAuditSnapshot().size
        leader.onMessage(
            from = nonVoterId,
            message = RaftMessage.RequestVoteRequest(
                term = healthyTerm + 10L,
                candidateId = nonVoterId,
                lastLogIndex = leaderLastIdx,
                lastLogTerm = leaderLastTerm,
                isLeadershipTransfer = true
            )
        )
        healthyFollower.onMessage(
            from = nonVoterId,
            message = RaftMessage.RequestVoteRequest(
                term = healthyTerm + 10L,
                candidateId = nonVoterId,
                lastLogIndex = leaderLastIdx,
                lastLogTerm = leaderLastTerm,
                isLeadershipTransfer = true
            )
        )
        assertEquals(RaftRole.LEADER, leader.role)
        assertEquals(healthyTerm, leader.currentTerm)
        assertEquals(healthyTerm, healthyFollower.currentTerm)
        val nonVoterResponses = cluster.transport.sentMessageAuditSnapshot()
            .drop(beforeNonVoterAuditSize)
            .map { it.message }
            .filterIsInstance<RaftMessage.RequestVoteResponse>()
        assertEquals(2, nonVoterResponses.size)
        assertTrue(nonVoterResponses.all { !it.voteGranted && it.term == healthyTerm })

        // 3. Even a legitimate current voter sending isLeadershipTransfer = true MUST still satisfy term and §5.4.1 log up-to-dateness!
        val beforeStaleTermSize = cluster.transport.sentMessageAuditSnapshot().size
        healthyFollower.onMessage(
            from = thirdVoterId,
            message = RaftMessage.RequestVoteRequest(
                term = healthyTerm - 1L,
                candidateId = thirdVoterId,
                lastLogIndex = leaderLastIdx,
                lastLogTerm = leaderLastTerm,
                isLeadershipTransfer = true
            )
        )
        val staleTermResp = cluster.transport.sentMessageAuditSnapshot()
            .drop(beforeStaleTermSize)
            .map { it.message }
            .filterIsInstance<RaftMessage.RequestVoteResponse>()
            .single()
        assertEquals(false, staleTermResp.voteGranted)

        val beforeStaleLogSize = cluster.transport.sentMessageAuditSnapshot().size
        healthyFollower.onMessage(
            from = thirdVoterId,
            message = RaftMessage.RequestVoteRequest(
                term = healthyTerm + 1L,
                candidateId = thirdVoterId,
                lastLogIndex = 0L,
                lastLogTerm = 0L,
                isLeadershipTransfer = true
            )
        )
        val staleLogResp = cluster.transport.sentMessageAuditSnapshot()
            .drop(beforeStaleLogSize)
            .map { it.message }
            .filterIsInstance<RaftMessage.RequestVoteResponse>()
            .single()
        assertEquals(false, staleLogResp.voteGranted)
        checker.verify(cluster)
    }
}
