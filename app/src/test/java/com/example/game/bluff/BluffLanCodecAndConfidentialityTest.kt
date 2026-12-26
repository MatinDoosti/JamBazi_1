package com.example.game.bluff

import com.example.game.carddeck.PlayingRank
import com.example.game.core.GameParticipantSnapshot
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BluffLanCodecAndConfidentialityTest {

    @Test
    fun wireCodec_jbblRoundTrip_allCommands() {
        val commands = listOf(
            BluffCommand.PlayClaim(listOf("H_A", "S_10", "D_K"), PlayingRank.ACE, 12345L),
            BluffCommand.CallBluff(23456L),
            BluffCommand.PassTurn(34567L),
            BluffCommand.AcknowledgeReveal(45678L),
            BluffCommand.SelectVariant(BluffVariant.FAST_32_DECK, 56789L)
        )
        for (cmd in commands) {
            val encoded = BluffWireCodec.encodePayload(cmd)
            // Verify JBBL magic bytes
            assertEquals('J'.code.toByte(), encoded[0])
            assertEquals('B'.code.toByte(), encoded[1])
            assertEquals('B'.code.toByte(), encoded[2])
            assertEquals('L'.code.toByte(), encoded[3])
            val decoded = BluffWireCodec.decodePayload(encoded)
            assertEquals(cmd, decoded)
        }
    }

    @Test
    fun redactedForViewer_hidesOpponentHands_andFaceDownPile_untilReveal() {
        val participants = listOf(
            GameParticipantSnapshot(PlayerId("p1"), "علی", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(PlayerId("p2"), "مریم", 2L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(PlayerId("p3"), "سارا", 3L, ParticipantStatus.ACTIVE)
        )
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = participants,
            matchSeed = byteArrayOf(42, 43, 44, 45)
        )
        val actor = sm.state.activePlayerId
        val cards = sm.state.handOf(actor).take(2)
        sm.applyCommandForActor(actor, BluffCommand.PlayClaim(cards.map { it.toCode() }, PlayingRank.KING, 100L))

        val viewer = sm.state.seatOrder.first { it != actor }
        val redacted = sm.state.redactedForViewer(viewer)

        // Viewer sees ONLY own hand
        assertTrue(redacted.isRedacted)
        assertTrue(redacted.handOf(viewer).isNotEmpty())
        for (other in redacted.seatOrder.filter { it != viewer }) {
            assertTrue("Opponent $other hand must be hidden", redacted.handOf(other).isEmpty())
            assertTrue("Opponent $other card count must remain visible", redacted.handCountOf(other) > 0)
        }
        // Center pile and last batch MUST be hidden before Bluff! call
        assertTrue(redacted.centerPile.isEmpty())
        assertEquals(2, redacted.centerPileCount)
        assertTrue(redacted.lastBatchCards.isEmpty())
        assertEquals(2, redacted.lastBatchCount)
        assertEquals(PlayingRank.KING, redacted.lastBatchClaimedRank)

        // After CallBluff, ONLY revealedCards in revealOutcome (and lastBatchCards) are exposed; full centerPile stays hidden!
        sm.applyCommandForActor(viewer, BluffCommand.CallBluff(200L))
        val revealedView = sm.state.redactedForViewer(viewer)
        assertEquals(BluffPhase.CHALLENGE_REVEAL, revealedView.phase)
        assertTrue(revealedView.centerPile.isEmpty())
        assertEquals(2, revealedView.lastBatchCards.size)
        assertEquals(2, revealedView.revealOutcome?.revealedCards?.size)
        assertFalse(revealedView.handOf(actor).isNotEmpty())
    }
}
