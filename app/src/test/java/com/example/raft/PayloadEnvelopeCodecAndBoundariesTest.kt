package com.example.raft

import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodec
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.model.RaftSnapshotMetadata
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.RaftSafetyInvariantChecker
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PayloadEnvelopeCodecAndBoundariesTest {

    @Test
    fun payloadEnvelopeCodec_roundTripsPersianAndBinaryPayloads() {
        val original = VersionedPayloadEnvelope(
            schemaVersion = 2,
            contentType = "jambazi/lobby-event",
            payload = "شروع بازی جدید با ۱۲ بازیکن".toByteArray(Charsets.UTF_8)
        )
        val encoded = PayloadEnvelopeCodec.encode(original)
        val decoded = PayloadEnvelopeCodec.decode(encoded)

        assertEquals(original.schemaVersion, decoded.schemaVersion)
        assertEquals(original.contentType, decoded.contentType)
        assertArrayEquals(original.payload, decoded.payload)
        assertEquals(original, decoded)
    }

    @Test
    fun payloadEnvelopeCodec_roundTripsEmptyNoOpEnvelope() {
        val noOp = VersionedPayloadEnvelope.noOp()
        val decoded = PayloadEnvelopeCodec.decode(PayloadEnvelopeCodec.encode(noOp))
        assertEquals(noOp, decoded)
        assertEquals(0, decoded.payload.size)
    }

    @Test
    fun payloadEnvelopeCodec_rejectsCorruptedTruncatedAndUnknownVersionFramesCleanly() {
        val valid = PayloadEnvelopeCodec.encode(VersionedPayloadEnvelope.utf8Command("test"))

        val truncated = valid.copyOf(valid.size - 1)
        assertTrue(PayloadEnvelopeCodec.decodeResult(truncated).isFailure)

        val trailingGarbage = valid + byteArrayOf(0x01, 0x02)
        assertTrue(PayloadEnvelopeCodec.decodeResult(trailingGarbage).isFailure)

        val badMagic = valid.copyOf().also { it[0] = 0x00 }
        assertTrue(PayloadEnvelopeCodec.decodeResult(badMagic).isFailure)

        // Unknown future schemaVersion = 99 (bytes 4..7 Big-Endian)
        val unknownFutureVersion = valid.copyOf().also {
            it[4] = 0x00
            it[5] = 0x00
            it[6] = 0x00
            it[7] = 99.toByte()
        }
        val futureResult = PayloadEnvelopeCodec.decodeResult(unknownFutureVersion)
        assertTrue(futureResult.isFailure)
        assertTrue(futureResult.exceptionOrNull() is com.example.raft.model.PayloadEnvelopeCodecException)

        // SchemaVersion = 0
        val zeroVersion = valid.copyOf().also {
            it[4] = 0x00
            it[5] = 0x00
            it[6] = 0x00
            it[7] = 0x00
        }
        assertTrue(PayloadEnvelopeCodec.decodeResult(zeroVersion).isFailure)

        // Verify a live cluster continues operating normally after rejecting malformed frames at codec boundary
        val cluster = DeterministicRaftCluster.create(voterCount = 1, seed = 88L)
        assertTrue(cluster.runUntil(10_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val decodedBad = PayloadEnvelopeCodec.decodeResult(unknownFutureVersion)
        assertTrue(decodedBad.isFailure)
        val validProp = cluster.proposeToLeader(ActionId("after-bad-frame"), "ادامه-عادی")
        assertTrue(validProp is ProposalResult.Accepted)
        assertTrue(cluster.findLeader()!!.stateMachine.isActionApplied(ActionId("after-bad-frame")))
    }

    @Test
    fun nonVoterMember_cannotCampaignOrVoteOrCountForQuorum_butReceivesReplication() {
        val cluster = DeterministicRaftCluster.create(voterCount = 3, nonVoterCount = 1, seed = 77L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        val nv1 = RaftNodeId("nv1")
        // Isolate all voters so only nv1 is active if it tried to campaign
        cluster.transport.disconnectNode(RaftNodeId("n1"))
        cluster.transport.disconnectNode(RaftNodeId("n2"))
        cluster.transport.disconnectNode(RaftNodeId("n3"))

        // Advance well past max election timeout; nv1 must NEVER become candidate or leader
        cluster.step(15_000L)
        assertEquals(RaftRole.FOLLOWER, cluster.node(nv1).role)
        assertEquals(0L, cluster.node(nv1).currentTerm)
        assertEquals(
            ProposalResult.NotVotingMember,
            cluster.node(nv1).proposeCommand(ActionId("a-nv"), VersionedPayloadEnvelope.utf8Command("blocked"))
        )

        // Reconnect everyone; a voter becomes leader and replicates to nv1 as well
        cluster.transport.healAll()
        assertTrue(cluster.runUntil(20_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leader = cluster.findLeader()!!
        assertTrue(cluster.clusterConfig.isVoter(leader.nodeId))

        val proposal = cluster.proposeToLeader(ActionId("cmd-for-all"), "سلام جمع‌بازی")
        assertTrue(proposal is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(10_000L) {
            cluster.node(nv1).stateMachine.isActionApplied(ActionId("cmd-for-all"))
        })
        assertEquals(RaftRole.FOLLOWER, cluster.node(nv1).role)
        checker.verify(cluster)
    }

    @Test
    fun membershipAndSnapshotBoundaries_enforceDeferredAndSafetyRules() {
        val cluster = DeterministicRaftCluster.create(voterCount = 1, seed = 11L)
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker
        val n1 = RaftNodeId("n1")

        assertTrue(cluster.runUntil(10_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leader = cluster.node(n1)

        // Dynamic single-server membership (§4.1) is now active in Phase 4 once NO_OP is committed
        assertTrue(leader.isDynamicMembershipSupported)
        assertTrue(leader.canAcceptMembershipChangeNow())

        // Commit a command at index 2
        val res = cluster.proposeToLeader(ActionId("snap-cmd-1"), "state-1")
        assertTrue(res is ProposalResult.Accepted)
        assertEquals(2L, leader.commitIndex)
        assertEquals(2L, leader.lastApplied)

        // Valid snapshot metadata on committed+applied index automatically persists canonical committed config
        val meta = leader.recordSnapshotMetadata(lastIncludedIndex = 2L)
        assertEquals(2L, meta.lastIncludedIndex)
        assertEquals(leader.currentTerm, meta.lastIncludedTerm)
        assertEquals(
            leader.committedClusterConfig,
            com.example.raft.model.ClusterConfigCodec.decodeCanonicalStringOrNull(meta.configurationPlaceholder)
        )

        // Reject snapshot on uncommitted future index
        try {
            leader.recordSnapshotMetadata(lastIncludedIndex = 3L)
            fail("Expected uncommitted snapshot index to be rejected")
        } catch (_: IllegalArgumentException) {
            // expected
        }

        // Reject moving snapshot index backwards
        try {
            leader.recordSnapshotMetadata(lastIncludedIndex = 1L)
            fail("Expected backward snapshot index to be rejected")
        } catch (_: IllegalArgumentException) {
            // expected
        }

        // Deferred InstallSnapshot RPC returns accepted=false and updates term on higher term
        val oldTerm = leader.currentTerm
        leader.onMessage(
            from = RaftNodeId("external-peer"),
            message = RaftMessage.InstallSnapshotRequest(
                term = oldTerm + 1L,
                leaderId = RaftNodeId("external-peer"),
                metadata = RaftSnapshotMetadata(lastIncludedIndex = 5L, lastIncludedTerm = oldTerm + 1L),
                offset = 0L,
                data = ByteArray(0),
                done = true
            )
        )
        assertEquals(oldTerm + 1L, leader.currentTerm)
        assertEquals(RaftRole.FOLLOWER, leader.role)

        val responseAudit = cluster.transport.sentMessageAuditSnapshot()
            .map { it.message }
            .filterIsInstance<RaftMessage.InstallSnapshotResponse>()
            .last()
        assertFalse(responseAudit.accepted)
        assertEquals("INSTALL_SNAPSHOT_DEFERRED_TO_FUTURE_PHASE", responseAudit.unsupportedReason)
    }
}
