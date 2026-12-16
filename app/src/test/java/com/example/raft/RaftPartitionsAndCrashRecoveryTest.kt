package com.example.raft

import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.FaultDeliveryAction
import com.example.raft.testing.RaftSafetyInvariantChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * سناریوهای قطعی جداسازی شبکه، کرش و بازیابی، یکتایی‌سازی و خطاهای حمل‌ونقل (سناریوهای ۱۷ تا ۳۰).
 */
class RaftPartitionsAndCrashRecoveryTest {

    @Test
    fun scenarios17To20_minorityCannotCommit_majorityElectsAndCommits_oldLeaderBlocked_reconnectionConverges() {
        val cluster = DeterministicRaftCluster.create(voterCount = 5, seed = 301L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val oldLeaderId = cluster.findLeader()!!.nodeId
        val others = cluster.clusterConfig.voters.filter { it != oldLeaderId }
        val minority = setOf(oldLeaderId, others[0])
        val majority = setOf(others[1], others[2], others[3])

        // Commit baseline command before partition
        assertTrue(cluster.proposeToLeader(ActionId("base-cmd"), "پایه") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(6_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(ActionId("base-cmd")) }
        })
        val commitBeforePartition = cluster.node(oldLeaderId).commitIndex

        // Partition into minority (2 nodes with old leader) and majority (3 nodes)
        cluster.transport.partition(minority, majority)

        // Scenario 17 & 19: Minority / old leader after losing quorum CANNOT commit new entries
        val minorityProp = cluster.node(oldLeaderId).proposeCommand(
            ActionId("minority-uncommitted"),
            VersionedPayloadEnvelope.utf8Command("اقلیت-نامتعهد")
        )
        assertTrue(minorityProp is ProposalResult.Accepted)

        // Scenario 18: Majority partition elects a new leader and commits new entries
        assertTrue(cluster.runUntil(20_000L) {
            majority.any { cluster.node(it).role == RaftRole.LEADER && cluster.node(it).noOpCommittedInCurrentTerm }
        })
        val majorityLeaderId = majority.first { cluster.node(it).role == RaftRole.LEADER }
        assertNotEquals(oldLeaderId, majorityLeaderId)

        val majorityProp = cluster.node(majorityLeaderId).proposeCommand(
            ActionId("majority-committed"),
            VersionedPayloadEnvelope.utf8Command("اکثریت-متعهد")
        )
        assertTrue(majorityProp is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(8_000L) {
            majority.all { cluster.node(it).stateMachine.isActionApplied(ActionId("majority-committed")) }
        })

        // Verify old leader in minority STILL did not commit anything after losing quorum
        assertEquals(commitBeforePartition, cluster.node(oldLeaderId).commitIndex)
        assertFalse(cluster.node(oldLeaderId).stateMachine.isActionApplied(ActionId("minority-uncommitted")))

        // Scenario 20: Heal partition and verify safe convergence across all 5 nodes
        cluster.transport.healAll()
        assertTrue(cluster.runUntil(15_000L) {
            cluster.liveNodesSnapshot().values.all {
                it.stateMachine.isActionApplied(ActionId("majority-committed"))
            }
        })
        assertEquals(RaftRole.FOLLOWER, cluster.node(oldLeaderId).role)
        for (node in cluster.liveNodesSnapshot().values) {
            assertFalse(node.stateMachine.isActionApplied(ActionId("minority-uncommitted")))
            assertEquals(
                cluster.node(majorityLeaderId).stateMachine.executedCommandsSnapshot(),
                node.stateMachine.executedCommandsSnapshot()
            )
        }
        checker.verify(cluster)
    }

    @Test
    fun scenario21_crashAfterVotePersistenceBeforeVoteResponsePreservesSingleVoteRule() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 302L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        val n1 = RaftNodeId("n1")
        val n2 = RaftNodeId("n2")
        val n3 = RaftNodeId("n3")

        // Inject crash on n3 right AFTER persisting its vote and BEFORE sending RequestVoteResponse
        cluster.storage(n3).crashAfterNextVoteSave = true

        // Deliver RequestVote(term=1, candidate=n1) to n3 -> n3 persists vote for n1, then crashes before replying!
        cluster.transport.send(
            from = n1,
            to = n3,
            message = RaftMessage.RequestVoteRequest(term = 1L, candidateId = n1, lastLogIndex = 0L, lastLogTerm = 0L)
        )
        cluster.step(20L)

        assertTrue(cluster.isCrashed(n3))
        // Verify vote was durably persisted before crash and NO RequestVoteResponse was sent by n3
        assertEquals(1L, cluster.storage(n3).loadHardState().currentTerm)
        assertEquals(n1, cluster.storage(n3).loadHardState().votedFor)
        assertTrue(
            cluster.transport.sentMessageAuditSnapshot()
                .none { it.from == n3 && it.message is RaftMessage.RequestVoteResponse }
        )

        // Restart n3 and deliver RequestVote(term=1, candidate=n2): n3 MUST refuse to double-vote in term 1!
        val restartedN3 = cluster.restartNode(n3)
        assertEquals(1L, restartedN3.currentTerm)
        assertEquals(n1, restartedN3.votedFor)

        restartedN3.onMessage(
            from = n2,
            message = RaftMessage.RequestVoteRequest(term = 1L, candidateId = n2, lastLogIndex = 0L, lastLogTerm = 0L)
        )
        val respToN2 = cluster.transport.sentMessageAuditSnapshot()
            .filter { it.from == n3 && it.to == n2 && it.message is RaftMessage.RequestVoteResponse }
            .last().message as RaftMessage.RequestVoteResponse
        assertFalse(respToN2.voteGranted)

        // But retrying RequestVote(term=1, candidate=n1) safely succeeds idempotently!
        restartedN3.onMessage(
            from = n1,
            message = RaftMessage.RequestVoteRequest(term = 1L, candidateId = n1, lastLogIndex = 0L, lastLogTerm = 0L)
        )
        val respToN1 = cluster.transport.sentMessageAuditSnapshot()
            .filter { it.from == n3 && it.to == n1 && it.message is RaftMessage.RequestVoteResponse }
            .last().message as RaftMessage.RequestVoteResponse
        assertTrue(respToN1.voteGranted)
        checker.verify(cluster)
    }

    @Test
    fun scenario22_crashAfterLogPersistenceBeforeAckRecoversCleanly() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 303L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val victimFollower = cluster.clusterConfig.voters.first { it != leaderId }

        // Inject crash on victimFollower right after persisting the next log append, before sending ack
        cluster.storage(victimFollower).crashAfterNextLogAppend = true

        val res = cluster.proposeToLeader(ActionId("s22-cmd"), "ذخیره-پیش-از-کرش")
        assertTrue(res is ProposalResult.Accepted)
        val expectedIndex = (res as ProposalResult.Accepted).index

        cluster.step(50L)
        assertTrue(cluster.isCrashed(victimFollower))
        // Entry MUST already exist durably in victimFollower's storage!
        assertNotNull(cluster.storage(victimFollower).loadEntry(expectedIndex))
        assertEquals(ActionId("s22-cmd"), cluster.storage(victimFollower).loadEntry(expectedIndex)!!.actionId)

        // Restart victimFollower and verify it converges cleanly with zero corruption
        cluster.restartNode(victimFollower)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all {
                it.stateMachine.isActionApplied(ActionId("s22-cmd"))
            }
        })
        checker.verify(cluster)
    }

    @Test
    fun scenario23_leaderCrashAfterMajorityCommitBeforeFollowersLearnCommitIndex() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 304L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val followers = cluster.clusterConfig.voters.filter { it != leaderId }

        assertTrue(cluster.runUntil(5_000L) {
            cluster.liveNodesSnapshot().values.all { it.commitIndex >= 1L }
        })

        // Crash leaderId immediately after persisting its new durableCommitIndex (before sending commit heartbeat!)
        cluster.storage(leaderId).crashAfterNextCommitSave = true

        val prop = cluster.proposeToLeader(ActionId("s23-committed-before-crash"), "تعهد-پیش-از-سقوط-رهبر")
        assertTrue(prop is ProposalResult.Accepted)
        val cmdIndex = (prop as ProposalResult.Accepted).index

        assertTrue(cluster.runUntil(5_000L) { cluster.isCrashed(leaderId) })
        // Leader persisted durableCommitIndex >= cmdIndex before crashing, while followers haven't learned it yet
        assertTrue(cluster.storage(leaderId).loadHardState().durableCommitIndex >= cmdIndex)
        assertTrue(followers.all { cluster.node(it).commitIndex < cmdIndex })

        // Surviving 2 followers MUST elect a new leader that still has cmdIndex (Leader Completeness) and commit it!
        assertTrue(cluster.runUntil(20_000L) {
            followers.all { cluster.node(it).stateMachine.isActionApplied(ActionId("s23-committed-before-crash")) }
        })
        assertNotNull(cluster.findLeader())
        checker.verify(cluster)
    }

    @Test
    fun scenario24_restartPreservesHardStateAndLogAndReplaysCommittedEntries() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 305L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val targetId = cluster.clusterConfig.voters.first { it != leaderId }

        for (i in 1..4) {
            assertTrue(cluster.proposeToLeader(ActionId("s24-cmd-$i"), "پایدار-$i") is ProposalResult.Accepted)
        }
        assertTrue(cluster.runUntil(8_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.executedCommandsSnapshot().size == 4 }
        })

        val termBefore = cluster.node(targetId).currentTerm
        val commitBefore = cluster.node(targetId).commitIndex
        val logBefore = cluster.storage(targetId).allPersistedEntries()

        cluster.crashNode(targetId)
        val restarted = cluster.restartNode(targetId)

        assertEquals(termBefore, restarted.currentTerm)
        assertEquals(commitBefore, restarted.commitIndex)
        assertEquals(commitBefore, restarted.lastApplied)
        assertEquals(logBefore, cluster.storage(targetId).allPersistedEntries())
        assertEquals(4, restarted.stateMachine.executedCommandsSnapshot().size)
        checker.verify(cluster)
    }

    @Test
    fun scenario25_duplicateActionIdNeverAppliesTwiceEvenAcrossLeaderFailover() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 306L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val firstLeaderId = cluster.findLeader()!!.nodeId

        val dupAction = ActionId("unique-action-42")
        val first = cluster.proposeToLeader(dupAction, "انتخاب-کارت-۱")
        assertTrue(first is ProposalResult.Accepted)

        // Immediate retry on same leader returns DuplicateActionId
        val retrySameLeader = cluster.proposeToLeader(dupAction, "انتخاب-کارت-۱")
        assertTrue(retrySameLeader is ProposalResult.DuplicateActionId)

        assertTrue(cluster.runUntil(8_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(dupAction) }
        })

        // Crash old leader and elect a new leader; retrying the same ActionId must STILL never apply twice!
        cluster.crashNode(firstLeaderId)
        assertTrue(cluster.runUntil(20_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val retryNewLeader = cluster.proposeToLeader(dupAction, "انتخاب-کارت-۱")
        assertTrue(retryNewLeader is ProposalResult.DuplicateActionId)

        // Restart old leader too and verify EVERY node executed unique-action-42 strictly once
        cluster.restartNode(firstLeaderId)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all { it.commitIndex >= cluster.findLeader()!!.commitIndex }
        })
        for (node in cluster.liveNodesSnapshot().values) {
            val count = node.stateMachine.executedCommandsSnapshot().count { it.actionId == dupAction }
            assertEquals(1, count)
        }
        checker.verify(cluster)
    }

    @Test
    fun scenario26_transportFault_heavyMessageDuplication() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 307L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        cluster.transport.duplicateRate = 0.65
        assertTrue(cluster.runUntil(20_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })

        for (i in 1..4) {
            assertTrue(cluster.proposeToLeader(ActionId("s26-$i"), "دوبل-$i") is ProposalResult.Accepted)
        }
        assertTrue(cluster.runUntil(15_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.executedCommandsSnapshot().size == 4 }
        })
        assertTrue(cluster.transport.totalDuplicatedCount >= 5L)
        checker.verify(cluster)
    }

    @Test
    fun scenario27_transportFault_heavyMessageReordering() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 308L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        cluster.transport.reorderRate = 0.7
        cluster.transport.reorderExtraDelayMaxMs = 250L
        assertTrue(cluster.runUntil(25_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })

        for (i in 1..4) {
            assertTrue(cluster.proposeToLeader(ActionId("s27-$i"), "نامرتب-$i") is ProposalResult.Accepted)
            cluster.step(150L)
        }
        assertTrue(cluster.runUntil(15_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.executedCommandsSnapshot().size == 4 }
        })
        checker.verify(cluster)
    }

    @Test
    fun scenario28_transportFault_highVariableDelayAndJitter() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 309L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        cluster.transport.baseDelayMs = 80L
        cluster.transport.maxJitterMs = 220L
        assertTrue(cluster.runUntil(25_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })

        for (i in 1..3) {
            assertTrue(cluster.proposeToLeader(ActionId("s28-$i"), "تاخیر-$i") is ProposalResult.Accepted)
        }
        assertTrue(cluster.runUntil(20_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.executedCommandsSnapshot().size == 3 }
        })
        checker.verify(cluster)
    }

    @Test
    fun scenario29_transportFault_directedAsymmetricPartitionAndRecovery() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 310L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val peers = cluster.clusterConfig.voters.filter { it != leaderId }
        val peerA = peers[0]
        val peerB = peers[1]

        // Directed partition: leaderId can send to peerA, but peerA cannot send back to leaderId;
        // peerB can communicate with both.
        cluster.transport.blockLink(peerA, leaderId)
        assertTrue(cluster.proposeToLeader(ActionId("s29-asym"), "نامتقارن") is ProposalResult.Accepted)

        // Even under asymmetric link failure, leaderId + peerB form a quorum and commit safely
        assertTrue(cluster.runUntil(12_000L) {
            cluster.node(leaderId).stateMachine.isActionApplied(ActionId("s29-asym")) &&
                cluster.node(peerB).stateMachine.isActionApplied(ActionId("s29-asym"))
        })

        // Heal asymmetric link; peerA catches up cleanly
        cluster.transport.healLink(peerA, leaderId)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(ActionId("s29-asym")) }
        })
        checker.verify(cluster)
    }

    @Test
    fun scenario30_transportFault_fullNodeDisconnectionAndFullRecovery() {
        val cluster = DeterministicRaftCluster.create(voterCount = 5, seed = 311L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val isolated = cluster.clusterConfig.voters.first { it != leaderId }

        cluster.transport.disconnectNode(isolated)

        // Commit 5 entries while isolated node is completely offline
        for (i in 1..5) {
            assertTrue(cluster.proposeToLeader(ActionId("s30-$i"), "آفلاین-$i") is ProposalResult.Accepted)
        }
        assertTrue(cluster.runUntil(12_000L) {
            cluster.clusterConfig.voters
                .filter { it != isolated }
                .all { cluster.node(it).stateMachine.executedCommandsSnapshot().size == 5 }
        })
        assertEquals(0, cluster.node(isolated).stateMachine.executedCommandsSnapshot().size)

        // Reconnect isolated node; even if it timed out to a higher term while disconnected, cluster must recover safely!
        cluster.transport.reconnectNode(isolated)
        assertTrue(cluster.runUntil(25_000L) {
            cluster.findLeader()?.noOpCommittedInCurrentTerm == true &&
                cluster.liveNodesSnapshot().values.all { it.stateMachine.executedCommandsSnapshot().size == 5 }
        })
        val leaderExec = cluster.findLeader()!!.stateMachine.executedCommandsSnapshot()
        for (node in cluster.liveNodesSnapshot().values) {
            assertEquals(leaderExec, node.stateMachine.executedCommandsSnapshot())
        }
        checker.verify(cluster)
    }
}
