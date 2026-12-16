package com.example.raft

import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftTimingConfig
import com.example.raft.model.ActionId
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.FaultDeliveryAction
import com.example.raft.testing.RaftSafetyInvariantChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * سناریوهای قطعی تکرار لاگ، تعارض و قانون تعهد §5.4.2 (سناریوهای ۹ تا ۱۶).
 */
class RaftReplicationAndCommitTest {

    @Test
    fun scenario09_replicateEntriesAcrossAllFollowers() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 201L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })

        for (i in 1..5) {
            val res = cluster.proposeToLeader(ActionId("s9-cmd-$i"), "فرمان-$i")
            assertTrue(res is ProposalResult.Accepted)
        }

        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all { node ->
                node.stateMachine.executedCommandsSnapshot().size == 5
            }
        })

        val expectedIds = (1..5).map { ActionId("s9-cmd-$it") }
        for (node in cluster.liveNodesSnapshot().values) {
            assertEquals(expectedIds, node.stateMachine.executedCommandsSnapshot().map { it.actionId })
        }
        checker.verify(cluster)
    }

    @Test
    fun scenario10_laggingDisconnectedFollowerCatchesUp() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 202L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val laggingFollower = cluster.clusterConfig.voters.first { it != leaderId }

        cluster.transport.disconnectNode(laggingFollower)
        for (i in 1..6) {
            val res = cluster.proposeToLeader(ActionId("s10-cmd-$i"), "داده-$i")
            assertTrue(res is ProposalResult.Accepted)
        }
        assertTrue(cluster.runUntil(8_000L) {
            cluster.node(leaderId).stateMachine.executedCommandsSnapshot().size == 6
        })
        assertEquals(0, cluster.node(laggingFollower).stateMachine.executedCommandsSnapshot().size)

        // Reconnect and verify complete catch-up
        cluster.transport.reconnectNode(laggingFollower)
        assertTrue(cluster.runUntil(12_000L) {
            cluster.node(laggingFollower).stateMachine.executedCommandsSnapshot().size == 6
        })
        assertEquals(
            cluster.node(leaderId).stateMachine.executedCommandsSnapshot(),
            cluster.node(laggingFollower).stateMachine.executedCommandsSnapshot()
        )
        checker.verify(cluster)
    }

    @Test
    fun scenario11_replicationUnderMessageLossAndRetry() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 203L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })

        // Drop the first 4 AppendEntries requests to force retries
        var dropped = 0
        cluster.transport.messageInterceptor = { queued ->
            if (queued.message is RaftMessage.AppendEntriesRequest && dropped < 4) {
                dropped += 1
                FaultDeliveryAction.DROP
            } else {
                FaultDeliveryAction.DELIVER
            }
        }

        val res = cluster.proposeToLeader(ActionId("s11-cmd-1"), "پیام-مقاوم")
        assertTrue(res is ProposalResult.Accepted)

        assertTrue(cluster.runUntil(15_000L) {
            cluster.liveNodesSnapshot().values.all {
                it.stateMachine.isActionApplied(ActionId("s11-cmd-1"))
            }
        })
        assertEquals(4, dropped)
        checker.verify(cluster)
    }

    @Test
    fun scenario12_duplicateAppendEntriesAreIdempotent() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 204L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })

        cluster.transport.messageInterceptor = { queued ->
            if (queued.message is RaftMessage.AppendEntriesRequest) {
                FaultDeliveryAction.DUPLICATE
            } else {
                FaultDeliveryAction.DELIVER
            }
        }

        for (i in 1..3) {
            assertTrue(cluster.proposeToLeader(ActionId("s12-cmd-$i"), "تکرار-$i") is ProposalResult.Accepted)
        }
        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.executedCommandsSnapshot().size == 3 }
        })
        assertTrue(cluster.transport.totalDuplicatedCount > 0L)
        for (node in cluster.liveNodesSnapshot().values) {
            assertEquals(3, node.stateMachine.executedCommandsSnapshot().size)
        }
        checker.verify(cluster)
    }

    @Test
    fun scenario13_reorderedAppendEntriesNeverTruncateMatchedSuffix() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 205L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leader = cluster.findLeader()!!
        val followerId = cluster.clusterConfig.voters.first { it != leader.nodeId }

        // Pause delivery by stepping 0ms while queuing multiple proposals, then reverse queue order
        assertTrue(cluster.proposeToLeader(ActionId("s13-1"), "اول") is ProposalResult.Accepted)
        assertTrue(cluster.proposeToLeader(ActionId("s13-2"), "دوم") is ProposalResult.Accepted)
        assertTrue(cluster.proposeToLeader(ActionId("s13-3"), "سوم") is ProposalResult.Accepted)

        cluster.transport.reversePendingDeliveryOrder()
        assertTrue(cluster.runUntil(12_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.executedCommandsSnapshot().size == 3 }
        })

        // Explicitly replay an older AppendEntriesRequest (shorter prefix) to followerId and assert suffix stays intact
        val oldPrefixEntries = cluster.storage(leader.nodeId).loadLogRange(1L, 2L)
        val lastBeforeReplay = cluster.node(followerId).lastLogIndexAndTerm().first
        cluster.node(followerId).onMessage(
            from = leader.nodeId,
            message = RaftMessage.AppendEntriesRequest(
                term = leader.currentTerm,
                leaderId = leader.nodeId,
                prevLogIndex = 0L,
                prevLogTerm = 0L,
                entries = oldPrefixEntries,
                leaderCommit = leader.commitIndex
            )
        )
        assertEquals(lastBeforeReplay, cluster.node(followerId).lastLogIndexAndTerm().first)
        checker.verify(cluster)
    }

    @Test
    fun scenario14_conflictingUncommittedSuffixIsReplacedAtomically() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 206L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val oldLeaderId = cluster.findLeader()!!.nodeId
        val majority = cluster.clusterConfig.voters.filter { it != oldLeaderId }.toSet()

        // Commit one shared entry before partition
        assertTrue(cluster.proposeToLeader(ActionId("shared-1"), "مشترک") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(6_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(ActionId("shared-1")) }
        })

        // Partition oldLeaderId away; propose uncommitted conflicting entries on oldLeaderId
        cluster.transport.partition(setOf(oldLeaderId), majority)
        assertTrue(cluster.node(oldLeaderId).proposeCommand(ActionId("stale-uncommitted-1"), com.example.raft.model.VersionedPayloadEnvelope.utf8Command("تعارض-۱")) is ProposalResult.Accepted)
        assertTrue(cluster.node(oldLeaderId).proposeCommand(ActionId("stale-uncommitted-2"), com.example.raft.model.VersionedPayloadEnvelope.utf8Command("تعارض-۲")) is ProposalResult.Accepted)
        val oldLeaderStaleLastIndex = cluster.node(oldLeaderId).lastLogIndexAndTerm().first

        // Elect a new leader in majority and commit new entries at the same indices
        assertTrue(cluster.runUntil(20_000L) {
            majority.any { cluster.node(it).role == RaftRole.LEADER && cluster.node(it).noOpCommittedInCurrentTerm }
        })
        val newLeaderId = majority.first { cluster.node(it).role == RaftRole.LEADER }
        assertTrue(cluster.node(newLeaderId).proposeCommand(ActionId("majority-cmd-1"), com.example.raft.model.VersionedPayloadEnvelope.utf8Command("اکثریت-۱")) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(8_000L) {
            majority.all { cluster.node(it).stateMachine.isActionApplied(ActionId("majority-cmd-1")) }
        })

        // Heal partition: oldLeaderId must step down and atomically replace its conflicting uncommitted suffix
        cluster.transport.healAll()
        assertTrue(cluster.runUntil(12_000L) {
            cluster.node(oldLeaderId).role == RaftRole.FOLLOWER &&
                cluster.node(oldLeaderId).stateMachine.isActionApplied(ActionId("majority-cmd-1"))
        })
        assertFalse(cluster.node(oldLeaderId).stateMachine.isActionApplied(ActionId("stale-uncommitted-1")))
        assertFalse(cluster.node(oldLeaderId).stateMachine.isActionApplied(ActionId("stale-uncommitted-2")))
        assertTrue(cluster.node(oldLeaderId).lastLogIndexAndTerm().first >= oldLeaderStaleLastIndex)
        assertEquals(
            cluster.storage(newLeaderId).allPersistedEntries(),
            cluster.storage(oldLeaderId).allPersistedEntries()
        )
        checker.verify(cluster)
    }

    /**
     * سناریوهای ۱۵ و ۱۶ (§5.4.2 مقاله Raft):
     * - سناریو ۱۵: مدخل دوره قبلی که روی اکثریت تکرار شده، صرفاً با شمارش نسخه نباید تعهد (commit) شود.
     * - سناریو ۱۶: پس از تکرار NO_OP دوره جاری روی اکثریت، پیشوند قبلی به‌طور غیرمستقیم و ایمن تعهد می‌شود.
     */
    @Test
    fun scenarios15And16_priorTermMajorityReplicaIsNotCommittedUntilCurrentTermNoOpReplicates() {
        val timing = RaftTimingConfig(
            heartbeatIntervalMs = 1_000L,
            minElectionTimeoutMs = 4_000L,
            maxElectionTimeoutMs = 6_500L,
            maxEntriesPerAppend = 1, // ارسال یک مدخل در هر RPC برای کنترل دقیق ترتیب بدون هیچ درِ پشتی
            enablePreVote = false // اجازه افزایش دوره گره جداشده صرفاً برای ساخت سناریوی مصنوعی شکل ۸ (§5.4.2)
        )
        val cluster = DeterministicRaftCluster.create(voterCount = 3, timingConfig = timing, seed = 207L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        // 1. Elect initial leader L in term 1 and commit NO_OP at index 1 across all 3 nodes
        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val term1 = cluster.node(leaderId).currentTerm
        val peers = cluster.clusterConfig.voters.filter { it != leaderId }
        val peerA = peers[0]
        val peerB = peers[1]
        assertTrue(cluster.runUntil(5_000L) {
            cluster.liveNodesSnapshot().values.all { it.commitIndex == 1L }
        })

        // 2. Isolate leaderId and append a term-1 command at index 2 ONLY on leaderId (uncommitted!)
        cluster.transport.disconnectNode(leaderId)
        val prop = cluster.node(leaderId).proposeCommand(
            ActionId("prior-term-cmd"),
            com.example.raft.model.VersionedPayloadEnvelope.utf8Command("فرمان-دوره-قبل")
        )
        assertTrue(prop is ProposalResult.Accepted)
        assertEquals(2L, cluster.node(leaderId).lastLogIndexAndTerm().first)
        assertEquals(term1, cluster.storage(leaderId).loadEntry(2L)!!.term)
        assertEquals(1L, cluster.node(leaderId).commitIndex)

        // 3. Keep peerA <-> peerB blocked so peerA and peerB cannot elect each other without leaderId;
        //    let peerA time out and advance to term1 + 1.
        cluster.transport.blockLink(peerA, peerB)
        cluster.transport.blockLink(peerB, peerA)
        assertTrue(cluster.runUntil(12_000L) { cluster.node(peerA).currentTerm > term1 })
        val higherTerm = cluster.node(peerA).currentTerm

        // 4. Reconnect leaderId (keeping peerA <-> peerB blocked until leaderId wins the new term):
        //    peerA's higher-term RequestVote forces leaderId to step down, while leaderId denies vote
        //    because leaderId's log (idx=2, term=1) is strictly more up-to-date than peerA's (idx=1, term=1).
        cluster.transport.reconnectNode(leaderId)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.node(leaderId).role == RaftRole.FOLLOWER && cluster.node(leaderId).currentTerm >= higherTerm
        })

        // 5. Intercept AppendEntries containing the new-term NO_OP (index 3) so ONLY index 2 (term 1) replicates first!
        var blockedNoOpDelivery = false
        cluster.transport.messageInterceptor = { queued ->
            val msg = queued.message
            if (msg is RaftMessage.AppendEntriesRequest &&
                msg.entries.any { it.index >= 3L }
            ) {
                blockedNoOpDelivery = true
                FaultDeliveryAction.DROP
            } else {
                FaultDeliveryAction.DELIVER
            }
        }

        // Wait until leaderId wins election in a new term (> term1)
        assertTrue(cluster.runUntil(25_000L) {
            val l = cluster.findLeader()
            l != null && l.nodeId == leaderId && l.currentTerm > term1
        })
        cluster.transport.healAll()
        val newLeader = cluster.node(leaderId)
        val newTerm = newLeader.currentTerm
        assertNotEquals(term1, newTerm)
        assertEquals(3L, newLeader.noOpEntryIndexInCurrentTerm)

        // Wait until prior-term entry at index 2 (term = term1) is durably replicated to a MAJORITY (leaderId + peerA or peerB)
        assertTrue(cluster.runUntil(12_000L) {
            val votersWithIndex2 = cluster.clusterConfig.voters.count { v ->
                cluster.storage(v).loadEntry(2L)?.term == term1
            }
            votersWithIndex2 >= 2 && newLeader.matchIndexSnapshot().values.count { it >= 2L } >= 2
        })
        // Advance one heartbeat interval while NO_OP (index 3) is still intercepted
        cluster.step(1_200L)

        // === SCENARIO 15 ASSERTION (§5.4.2) ===
        // Index 2 (term = term1 < newTerm) is now on a majority of voters AND leader knows matchIndex >= 2 on majority,
        // YET commitIndex MUST STILL BE 1 because NO current-term entry has been replicated to a majority!
        assertTrue(blockedNoOpDelivery)
        assertEquals(1L, newLeader.commitIndex)
        assertFalse(newLeader.noOpCommittedInCurrentTerm)
        assertFalse(newLeader.stateMachine.isActionApplied(ActionId("prior-term-cmd")))
        checker.verify(cluster)

        // === SCENARIO 16 ASSERTION (NO_OP commits prior-term prefix) ===
        // Allow current-term NO_OP (index 3, term = newTerm) to replicate normally
        cluster.transport.messageInterceptor = null
        assertTrue(cluster.runUntil(10_000L) {
            newLeader.noOpCommittedInCurrentTerm &&
                cluster.liveNodesSnapshot().values.all {
                    it.commitIndex >= 3L && it.stateMachine.isActionApplied(ActionId("prior-term-cmd"))
                }
        })
        assertEquals(3L, newLeader.commitIndex)
        checker.verify(cluster)
    }
}
