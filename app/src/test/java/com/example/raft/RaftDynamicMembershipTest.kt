package com.example.raft

import com.example.raft.core.MembershipChange
import com.example.raft.core.MembershipChangeResult
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftTimingConfig
import com.example.raft.model.ActionId
import com.example.raft.model.ClusterConfigCodec
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftLogEntryType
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
import org.junit.Assert.fail
import org.junit.Test

/**
 * آزمون‌های جامع تغییر عضویت تک‌سروری Raft (§4.1–4.2 Ongaro):
 * - کدگذار باینری پیکربندی (`JBC1`)
 * - افزودن غیررأی‌دهنده -> همگام‌سازی -> ارتقا به رأی‌دهنده (3 -> 4 -> 5)
 * - حذف پیرو (5 -> 4 -> 3) و تطبیق اکثریت
 * - حذف ایمن خود رهبر (§4.2.2) و مهار رأی‌خواهی مزاحم (§4.2.3)
 * - رد تغییر عضویت هم‌زمان دوم پیش از تعهد اولی
 * - رد تغییر عضویت پیش از تعهد NO_OP دوره جاری
 * - بازگشت دقیق (rollback) پیکربندی تعهدنشده پس از کوتاه‌سازی در پارتیشن
 * - کرش حین تغییر عضویت و بازیابی دقیق
 * - اعمال سقف ۱۲ گره
 */
class RaftDynamicMembershipTest {

    @Test
    fun clusterConfigCodec_roundTripsBinaryAndCanonicalStringAndRejectsCorruptFrames() {
        val original = RaftClusterConfig.withNonVoters(
            voters = listOf(RaftNodeId("n3"), RaftNodeId("n1"), RaftNodeId("n2")),
            nonVoters = listOf(RaftNodeId("learner-فارسی"))
        )
        val env = ClusterConfigCodec.encodeToEnvelope(original)
        assertEquals(VersionedPayloadEnvelope.CONTENT_TYPE_CONFIGURATION, env.contentType)
        assertEquals(original, ClusterConfigCodec.decodeFromEnvelope(env))

        val canonical = ClusterConfigCodec.encodeCanonicalString(original)
        assertEquals(original, ClusterConfigCodec.decodeCanonicalStringOrNull(canonical))

        // Corrupt magic
        val raw = env.payload.copyOf()
        raw[0] = 0x00
        try {
            ClusterConfigCodec.decodePayload(raw)
            fail("Expected corrupt magic to throw PayloadEnvelopeCodecException")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }

        // Trailing garbage
        try {
            ClusterConfigCodec.decodePayload(env.payload + byteArrayOf(0x7F))
            fail("Expected trailing garbage to throw PayloadEnvelopeCodecException")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }
    }

    @Test
    fun addVoter_3To4To5_withLearnerCatchUpFirst_andVerifyQuorumAdjusts() {
        val cluster = DeterministicRaftCluster.create(
            voterCount = 3,
            timingConfig = RaftTimingConfig(maxEntriesPerAppend = 2, learnerCatchUpMaxLagEntries = 0L),
            seed = 401L
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        // Commit 5 commands so the joining learner actually has a log to catch up on
        for (i in 1..5) {
            assertTrue(cluster.proposeToLeader(ActionId("pre-join-$i"), "داده-$i") is ProposalResult.Accepted)
        }
        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all { it.commitIndex >= 6L }
        })

        // Register n4 physically, initially partitioned so it cannot catch up yet
        val n4 = RaftNodeId("n4")
        cluster.addNode(n4)
        cluster.transport.disconnectNode(n4)

        // Step 1: Admit n4 as non-voter (learner)
        val addNv4 = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n4),
            actionId = ActionId("cfg-add-nv-4")
        )
        assertTrue(addNv4 is MembershipChangeResult.Accepted)
        val addNv4Index = (addNv4 as MembershipChangeResult.Accepted).index
        assertTrue(cluster.runUntil(10_000L) {
            cluster.findLeader()!!.committedConfigLogIndex >= addNv4Index
        })
        assertTrue(cluster.findLeader()!!.clusterConfig.isNonVoter(n4))
        assertEquals(3, cluster.findLeader()!!.clusterConfig.voters.size)
        assertEquals(2, cluster.findLeader()!!.clusterConfig.quorumSize)

        // Step 2: Promoting n4 BEFORE it catches up MUST be rejected with LearnerNotCaughtUp!
        val prematurePromote = cluster.proposeMembershipChangeToLeader(
            MembershipChange.PromoteToVoter(n4),
            actionId = ActionId("cfg-promote-4-early")
        )
        assertTrue(
            "Expected LearnerNotCaughtUp, got $prematurePromote",
            prematurePromote is MembershipChangeResult.LearnerNotCaughtUp
        )

        // Step 3: Reconnect n4 -> learner catches up -> now PromoteToVoter succeeds!
        cluster.transport.reconnectNode(n4)
        assertTrue(cluster.runUntil(15_000L) {
            cluster.findLeader()!!.isLearnerCaughtUp(n4)
        })
        assertEquals(RaftRole.FOLLOWER, cluster.node(n4).role)

        val promote4 = cluster.proposeMembershipChangeToLeader(
            MembershipChange.PromoteToVoter(n4),
            actionId = ActionId("cfg-promote-4")
        )
        assertTrue(promote4 is MembershipChangeResult.Accepted)
        val promote4Index = (promote4 as MembershipChangeResult.Accepted).index
        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all {
                it.committedConfigLogIndex >= promote4Index && it.committedClusterConfig.voters.size == 4
            }
        })
        assertEquals(3, cluster.findLeader()!!.committedClusterConfig.quorumSize)

        // Step 4: Add n5 as learner -> catch up -> promote to voter (4 -> 5 voters, quorum = 3)
        val n5 = RaftNodeId("n5")
        cluster.addNode(n5)
        val addNv5 = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n5),
            actionId = ActionId("cfg-add-nv-5")
        )
        assertTrue(addNv5 is MembershipChangeResult.Accepted)
        assertTrue(cluster.runUntil(15_000L) {
            val l = cluster.findLeader()!!
            l.committedConfigLogIndex >= (addNv5 as MembershipChangeResult.Accepted).index &&
                l.isLearnerCaughtUp(n5)
        })
        val promote5 = cluster.proposeMembershipChangeToLeader(
            MembershipChange.PromoteToVoter(n5),
            actionId = ActionId("cfg-promote-5")
        )
        assertTrue(promote5 is MembershipChangeResult.Accepted)
        val promote5Index = (promote5 as MembershipChangeResult.Accepted).index
        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all {
                it.committedConfigLogIndex >= promote5Index && it.committedClusterConfig.voters.size == 5
            }
        })

        // Verify post-expansion command commits across all 5 voters
        val postExpand = cluster.proposeToLeader(ActionId("post-5-cmd"), "پنج-گره")
        assertTrue(postExpand is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(ActionId("post-5-cmd")) }
        })
        checker.verify(cluster)
    }

    @Test
    fun removeFollower_5To4To3_andVerifyQuorumAdjusts() {
        val cluster = DeterministicRaftCluster.create(voterCount = 5, seed = 402L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val followers = cluster.clusterConfig.voters.filter { it != leaderId }
        val removeFirst = followers[0]
        val removeSecond = followers[1]

        // 5 -> 4
        val res1 = cluster.proposeMembershipChangeToLeader(
            MembershipChange.RemoveServer(removeFirst),
            actionId = ActionId("rm-1")
        )
        assertTrue(res1 is MembershipChangeResult.Accepted)
        val idx1 = (res1 as MembershipChangeResult.Accepted).index
        assertTrue(cluster.runUntil(10_000L) {
            cluster.findLeader()!!.committedConfigLogIndex >= idx1 &&
                cluster.findLeader()!!.committedClusterConfig.voters.size == 4
        })

        // 4 -> 3
        val res2 = cluster.proposeMembershipChangeToLeader(
            MembershipChange.RemoveServer(removeSecond),
            actionId = ActionId("rm-2")
        )
        assertTrue(res2 is MembershipChangeResult.Accepted)
        val idx2 = (res2 as MembershipChangeResult.Accepted).index
        assertTrue(cluster.runUntil(10_000L) {
            cluster.findLeader()!!.committedConfigLogIndex >= idx2 &&
                cluster.findLeader()!!.committedClusterConfig.voters.size == 3
        })
        val remainingVoters = cluster.findLeader()!!.committedClusterConfig.voters
        assertEquals(3, remainingVoters.size)
        assertEquals(2, cluster.findLeader()!!.committedClusterConfig.quorumSize)

        // Crash the 2 removed nodes + 1 of the 3 remaining followers -> 2/3 remaining voters MUST still commit!
        cluster.crashNode(removeFirst)
        cluster.crashNode(removeSecond)
        val oneRemainingFollower = remainingVoters.first { it != cluster.findLeader()!!.nodeId }
        cluster.crashNode(oneRemainingFollower)

        val prop = cluster.proposeToLeader(ActionId("cmd-on-2-of-3"), "اکثریت-جدید")
        assertTrue(prop is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.findLeader()!!.stateMachine.isActionApplied(ActionId("cmd-on-2-of-3"))
        })
        checker.verify(cluster)
    }

    @Test
    fun removeActiveLeader_commitsNotifiesFollowersStepsDownAndClusterContinues() {
        val cluster = DeterministicRaftCluster.create(voterCount = 4, seed = 403L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val oldLeaderId = cluster.findLeader()!!.nodeId
        val remainingVoters = cluster.clusterConfig.voters - oldLeaderId

        // Leader proposes removing ITSELF (§4.2.2)
        val rmSelf = cluster.proposeMembershipChangeToLeader(
            MembershipChange.RemoveServer(oldLeaderId),
            actionId = ActionId("rm-self-leader")
        )
        assertTrue(rmSelf is MembershipChangeResult.Accepted)
        val rmIdx = (rmSelf as MembershipChangeResult.Accepted).index

        // Leader commits the removal using the NEW 3-voter quorum, notifies followers, and steps down!
        assertTrue(cluster.runUntil(15_000L) {
            cluster.node(oldLeaderId).role == RaftRole.FOLLOWER &&
                cluster.node(oldLeaderId).committedConfigLogIndex >= rmIdx &&
                remainingVoters.all { cluster.node(it).committedConfigLogIndex >= rmIdx }
        })
        assertFalse(cluster.node(oldLeaderId).committedClusterConfig.isMember(oldLeaderId))

        // Remaining 3 voters elect a new leader and keep committing
        assertTrue(cluster.runUntil(20_000L) {
            val l = cluster.findLeader()
            l != null && l.nodeId in remainingVoters && l.noOpCommittedInCurrentTerm
        })
        val newLeader = cluster.findLeader()!!
        val newLeaderTerm = newLeader.currentTerm

        // Advance time well past election timeout in normal 100ms ticks: removed old leader MUST stay FOLLOWER and NEVER disrupt new leader (§4.2.3)
        cluster.runUntil(12_000L, stepMs = 100L) { false }
        assertEquals(RaftRole.FOLLOWER, cluster.node(oldLeaderId).role)
        assertEquals(newLeader.nodeId, cluster.findLeader()!!.nodeId)
        assertEquals(newLeaderTerm, cluster.findLeader()!!.currentTerm)

        // Even if the removed server artificially sends a higher-term RequestVoteRequest, active leader ignores it (§4.2.3)
        newLeader.onMessage(
            from = oldLeaderId,
            message = RaftMessage.RequestVoteRequest(
                term = newLeaderTerm + 5L,
                candidateId = oldLeaderId,
                lastLogIndex = newLeader.lastLogIndexAndTerm().first,
                lastLogTerm = newLeaderTerm
            )
        )
        assertEquals(RaftRole.LEADER, newLeader.role)
        assertEquals(newLeaderTerm, newLeader.currentTerm)

        val postCmd = cluster.proposeToLeader(ActionId("after-leader-removal"), "ادامه-بدون-رهبر-قبلی")
        assertTrue(postCmd is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(10_000L) {
            remainingVoters.all { cluster.node(it).stateMachine.isActionApplied(ActionId("after-leader-removal")) }
        })
        checker.verify(cluster)
    }

    @Test
    fun rejectConcurrentSecondMembershipChangeWhileFirstIsUncommitted() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 404L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val n4 = RaftNodeId("n4")
        val n5 = RaftNodeId("n5")
        cluster.addNode(n4)
        cluster.addNode(n5)

        // Isolate leader briefly so first config entry stays UNCOMMITTED
        cluster.transport.disconnectNode(leaderId)
        val first = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n4),
            actionId = ActionId("cfg-1")
        )
        assertTrue(first is MembershipChangeResult.Accepted)
        val firstIndex = (first as MembershipChangeResult.Accepted).index
        assertTrue(cluster.node(leaderId).hasUncommittedConfigChange())
        assertFalse(cluster.node(leaderId).canAcceptMembershipChangeNow())

        // Second concurrent membership change MUST be rejected with ConcurrentChangeInProgress
        val second = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n5),
            actionId = ActionId("cfg-2")
        )
        assertTrue(second is MembershipChangeResult.ConcurrentChangeInProgress)
        assertEquals(firstIndex, (second as MembershipChangeResult.ConcurrentChangeInProgress).uncommittedConfigIndex)

        // Reconnect before CheckQuorum expires so first commits -> then second succeeds!
        cluster.transport.reconnectNode(leaderId)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.node(leaderId).committedConfigLogIndex >= firstIndex
        })
        assertTrue(cluster.node(leaderId).canAcceptMembershipChangeNow())
        val secondRetry = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n5),
            actionId = ActionId("cfg-2")
        )
        assertTrue(secondRetry is MembershipChangeResult.Accepted)
        checker.verify(cluster)
    }

    @Test
    fun rejectMembershipChangeBeforeCurrentTermNoOpCommitted() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 405L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        // Intercept AppendEntries so the newly elected leader cannot commit its current-term NO_OP yet
        cluster.transport.messageInterceptor = { queued ->
            if (queued.message is RaftMessage.AppendEntriesRequest) {
                FaultDeliveryAction.DROP
            } else {
                FaultDeliveryAction.DELIVER
            }
        }
        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader() != null })
        val leader = cluster.findLeader()!!
        assertFalse(leader.noOpCommittedInCurrentTerm)
        assertFalse(leader.canAcceptMembershipChangeNow())

        val n4 = RaftNodeId("n4")
        cluster.addNode(n4)
        val rejected = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n4),
            actionId = ActionId("cfg-before-noop")
        )
        assertEquals(MembershipChangeResult.CurrentTermNotCommitted, rejected)

        // Allow AppendEntries -> NO_OP commits -> membership change is now accepted
        cluster.transport.messageInterceptor = null
        assertTrue(cluster.runUntil(10_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val accepted = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n4),
            actionId = ActionId("cfg-after-noop")
        )
        assertTrue(accepted is MembershipChangeResult.Accepted)
        checker.verify(cluster)
    }

    @Test
    fun uncommittedMembershipChangeTruncatedAfterPartition_rollsBackExactlyToPriorConfig() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 406L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val oldLeaderId = cluster.findLeader()!!.nodeId
        val majority = cluster.clusterConfig.voters - oldLeaderId
        val originalConfig = cluster.node(oldLeaderId).committedClusterConfig

        val n4 = RaftNodeId("n4")
        cluster.addNode(n4)

        // Partition oldLeader away from majority
        cluster.transport.partition(setOf(oldLeaderId), majority)

        // Old leader appends uncommitted CONFIGURATION adding n4 -> IMMEDIATELY activates new config!
        val uncommittedCfg = cluster.node(oldLeaderId).proposeMembershipChange(
            MembershipChange.AddNonVoter(n4),
            actionId = ActionId("uncommitted-cfg-n4")
        )
        assertTrue(uncommittedCfg is MembershipChangeResult.Accepted)
        val uncommittedIndex = (uncommittedCfg as MembershipChangeResult.Accepted).index
        assertTrue(cluster.node(oldLeaderId).clusterConfig.isNonVoter(n4))
        assertFalse(cluster.node(oldLeaderId).committedClusterConfig.isMember(n4))

        // Majority elects a new leader and commits a different entry at uncommittedIndex
        assertTrue(cluster.runUntil(20_000L) {
            val l = cluster.findLeader()
            l != null && l.nodeId in majority && l.noOpCommittedInCurrentTerm
        })
        val majorityLeader = cluster.findLeader()!!
        val majorityCmd = majorityLeader.proposeCommand(
            ActionId("majority-override"),
            VersionedPayloadEnvelope.utf8Command("اکثریت-برنده")
        )
        assertTrue(majorityCmd is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(10_000L) {
            majority.all { cluster.node(it).stateMachine.isActionApplied(ActionId("majority-override")) }
        })

        // Heal partition -> oldLeader truncates uncommitted CONFIGURATION entry via replaceSuffix and MUST roll back!
        cluster.transport.healAll()
        assertTrue(cluster.runUntil(15_000L) {
            cluster.node(oldLeaderId).stateMachine.isActionApplied(ActionId("majority-override"))
        })
        assertEquals(originalConfig, cluster.node(oldLeaderId).clusterConfig)
        assertEquals(originalConfig, cluster.node(oldLeaderId).committedClusterConfig)
        assertFalse(cluster.node(oldLeaderId).clusterConfig.isMember(n4))
        assertNotEquals(
            RaftLogEntryType.CONFIGURATION,
            cluster.storage(oldLeaderId).loadEntry(uncommittedIndex)?.type
        )
        checker.verify(cluster)
    }

    @Test
    fun nonVoterJoiner_cannotVoteStartElectionsOrCountForQuorumUntilCommittedPromotion() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 407L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val otherVoters = (cluster.clusterConfig.voters - leaderId).toList()

        // Join n4 as non-voter and catch up
        val n4 = RaftNodeId("n4")
        cluster.addNode(n4)
        val addNv = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n4),
            actionId = ActionId("nv-join-4")
        )
        assertTrue(addNv is MembershipChangeResult.Accepted)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.liveNodesSnapshot().values.all { it.committedClusterConfig.isNonVoter(n4) }
        })

        // Disconnect 2 voters so only leader + nonVoter n4 are connected (1 voter + 1 non-voter < quorum 2)
        cluster.transport.partition(setOf(leaderId, n4), otherVoters.toSet())

        // Leader proposes command: non-voter n4 replicates it, yet it MUST NOT commit because n4 does not count toward quorum!
        val prop = cluster.node(leaderId).proposeCommand(
            ActionId("nv-no-quorum"),
            VersionedPayloadEnvelope.utf8Command("بدون-اکثریت")
        )
        assertTrue(prop is ProposalResult.Accepted)
        cluster.step(1_500L)
        assertTrue(cluster.storage(n4).loadEntry((prop as ProposalResult.Accepted).index) != null)
        assertFalse(cluster.node(leaderId).stateMachine.isActionApplied(ActionId("nv-no-quorum")))

        // Non-voter n4 cannot campaign even if left alone with leader stepping down via CheckQuorum
        cluster.step(12_000L)
        assertEquals(RaftRole.FOLLOWER, cluster.node(n4).role)
        assertEquals(
            ProposalResult.NotVotingMember,
            cluster.node(n4).proposeCommand(ActionId("nv-try"), VersionedPayloadEnvelope.utf8Command("x"))
        )
        checker.verify(cluster)
    }

    @Test
    fun crashDuringMembershipChange_beforeAndAfterCommit_recoversExactConfigOnInMemoryStorage() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 408L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val followerId = cluster.clusterConfig.voters.first { it != leaderId }

        val n4 = RaftNodeId("n4")
        cluster.addNode(n4)

        // Inject crash on follower right after persisting the CONFIGURATION entry (before replying/commit)
        cluster.storage(followerId).crashAfterNextLogAppend = true
        val res = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n4),
            actionId = ActionId("cfg-crash-test")
        )
        assertTrue(res is MembershipChangeResult.Accepted)
        val cfgIndex = (res as MembershipChangeResult.Accepted).index

        assertTrue(cluster.runUntil(10_000L) { cluster.isCrashed(followerId) })
        // Remaining 2 voters (leader + third voter) still form quorum and commit cfgIndex!
        assertTrue(cluster.runUntil(10_000L) {
            cluster.findLeader()!!.committedConfigLogIndex >= cfgIndex
        })

        // Restart crashed follower -> recovers exact active config immediately from its persisted log, then commits!
        val restarted = cluster.restartNode(followerId)
        assertTrue(restarted.clusterConfig.isNonVoter(n4))
        assertTrue(cluster.runUntil(10_000L) {
            cluster.node(followerId).committedConfigLogIndex >= cfgIndex &&
                cluster.node(followerId).committedClusterConfig.isNonVoter(n4)
        })

        // Now crash leader AFTER commit and restart it -> must recover committed config cleanly
        val currentLeaderId = cluster.findLeader()!!.nodeId
        cluster.crashNode(currentLeaderId)
        val restartedLeader = cluster.restartNode(currentLeaderId)
        assertTrue(restartedLeader.committedClusterConfig.isNonVoter(n4))
        assertNotNull(cluster.storage(currentLeaderId).loadEntry(cfgIndex))
        checker.verify(cluster)
    }

    @Test
    fun maxClusterCapacity12_enforcedOnMembershipAddition() {
        val cluster = DeterministicRaftCluster.create(voterCount = 12, seed = 409L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(20_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val n13 = RaftNodeId("n13")
        val res = cluster.proposeMembershipChangeToLeader(
            MembershipChange.AddNonVoter(n13),
            actionId = ActionId("exceed-12")
        )
        assertTrue("Expected InvalidChange at capacity 12, got $res", res is MembershipChangeResult.InvalidChange)
        checker.verify(cluster)
    }

    @Test
    fun leaderSelfRemoval_in3NodeCluster_doesNotCountSelfTowardNewQuorumAndStepsDownAfterCommit() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, seed = 410L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val oldLeaderId = cluster.findLeader()!!.nodeId
        val remaining = (cluster.clusterConfig.voters - oldLeaderId).sortedBy { it.value }
        val r1 = remaining[0]
        val r2 = remaining[1]

        // Partition r2 away: only oldLeader + r1 can communicate.
        // Removing oldLeader produces C_new = {r1, r2} (quorum = 2).
        // Per Ongaro §4.2.2, oldLeader MUST NOT count itself toward C_new's quorum!
        cluster.transport.disconnectNode(r2)
        val rmSelf = cluster.proposeMembershipChangeToLeader(
            MembershipChange.RemoveServer(oldLeaderId),
            actionId = ActionId("rm-self-3node")
        )
        assertTrue(rmSelf is MembershipChangeResult.Accepted)
        val rmIdx = (rmSelf as MembershipChangeResult.Accepted).index

        // r1 replicates rmIdx, yet commitIndex MUST NOT advance to rmIdx because only 1/2 of C_new has it!
        assertTrue(cluster.runUntil(2_000L) {
            cluster.storage(r1).loadEntry(rmIdx) != null
        })
        assertTrue(cluster.node(oldLeaderId).commitIndex < rmIdx)
        assertEquals(RaftRole.LEADER, cluster.node(oldLeaderId).role)

        // Reconnect r2 -> now BOTH r1 and r2 (2/2 of C_new) replicate rmIdx -> leader commits, notifies, and steps down!
        cluster.transport.reconnectNode(r2)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.node(oldLeaderId).role == RaftRole.FOLLOWER &&
                cluster.node(oldLeaderId).committedConfigLogIndex >= rmIdx &&
                cluster.node(r1).committedConfigLogIndex >= rmIdx &&
                cluster.node(r2).committedConfigLogIndex >= rmIdx
        })

        // Remaining 2 voters elect a leader and commit a new command cleanly
        assertTrue(cluster.runUntil(15_000L) {
            val l = cluster.findLeader()
            l != null && l.nodeId in remaining && l.noOpCommittedInCurrentTerm
        })
        assertTrue(cluster.proposeToLeader(ActionId("post-3node-self-rm"), "ادامه-دو-نفره") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            remaining.all { cluster.node(it).stateMachine.isActionApplied(ActionId("post-3node-self-rm")) }
        })
        checker.verify(cluster)
    }
}
