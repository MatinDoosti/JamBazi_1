package com.example.game.kahroba

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KahrobaLanCodecAndConfidentialityTest {

    @Test
    fun wireCodecRoundTripsAllCommandsWithJbkhMagic() {
        val commands = listOf(
            KahrobaCommand.TakeDifferentGems(
                setOf(KahrobaGem.DIAMOND, KahrobaGem.EMERALD, KahrobaGem.ONYX),
                nowLogicalMs = 101L
            ),
            KahrobaCommand.TakeTwoSameGem(KahrobaGem.RUBY, nowLogicalMs = 102L),
            KahrobaCommand.ReserveBoardCard(tier = 2, slot = 3, nowLogicalMs = 103L),
            KahrobaCommand.ReserveDeckTop(tier = 3, nowLogicalMs = 104L),
            KahrobaCommand.PurchaseBoardCard(tier = 1, slot = 0, nowLogicalMs = 105L),
            KahrobaCommand.PurchaseReservedCard(cardId = 77, nowLogicalMs = 106L),
            KahrobaCommand.DiscardTokens(
                mapOf(KahrobaGem.SAPPHIRE to 1, KahrobaGem.RUBY to 2),
                nowLogicalMs = 107L
            ),
            KahrobaCommand.SelectNoble(nobleId = 9, nowLogicalMs = 108L),
            KahrobaCommand.SelectVariant(KahrobaVariant.CITIES_OF_KAHROBA, nowLogicalMs = 109L),
            KahrobaCommand.SelectVariant(KahrobaVariant.MARKET_EXHAUSTION, nowLogicalMs = 110L)
        )

        // Verify backwards-compatible ordinals (0..3 unchanged, MARKET_EXHAUSTION == 4)
        assertEquals(0, KahrobaVariant.CLASSIC_15.ordinal)
        assertEquals(1, KahrobaVariant.QUICK_12.ordinal)
        assertEquals(2, KahrobaVariant.GRAND_18.ordinal)
        assertEquals(3, KahrobaVariant.CITIES_OF_KAHROBA.ordinal)
        assertEquals(4, KahrobaVariant.MARKET_EXHAUSTION.ordinal)

        for (cmd in commands) {
            val encoded = KahrobaWireCodec.encodePayload(cmd)
            assertEquals('J'.code.toByte(), encoded[0])
            assertEquals('B'.code.toByte(), encoded[1])
            assertEquals('K'.code.toByte(), encoded[2])
            assertEquals('H'.code.toByte(), encoded[3])
            val decoded = KahrobaWireCodec.decodePayload(encoded)
            assertEquals(cmd, decoded)
        }
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun wireCodecRejectsWrongMagicHeader() {
        val bytes = KahrobaWireCodec.encodePayload(KahrobaCommand.ReserveDeckTop(1, 1L))
        bytes[0] = 'X'.code.toByte()
        KahrobaWireCodec.decodePayload(bytes)
    }

    @Test
    fun redactedForViewerHidesOnlyBlindReservedCardsAndDeckOrder() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val ps = listOf(
            GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
        )
        val sm = KahrobaStateMachine(initialParticipants = ps, matchSeed = byteArrayOf(12, 34, 56, 78))

        // p1 reserves a board card (PUBLIC)
        val publicCardId = sm.state.boardCard(1, 0)!!.id
        assertTrue(sm.applyCommandForActor(p1, KahrobaCommand.ReserveBoardCard(1, 0)) is GameTransitionOutcome.Applied)

        // Blind deck reserve command is rejected across the engine
        val blindTopCard = sm.state.decksByTier[3]!!.first()
        assertTrue(sm.applyCommandForActor(p2, KahrobaCommand.ReserveDeckTop(3)) is GameTransitionOutcome.Rejected)

        // Legacy/model redaction still hides blind-reserved entries and deck order if present in state
        val stateWithBlind = sm.state.copy(
            players = sm.state.players.map { pl ->
                if (pl.playerId == p2) {
                    pl.copy(reservedCards = listOf(KahrobaReservedCard(blindTopCard, isBlindReserved = true)))
                } else pl
            }
        )
        val blindTopCardId = blindTopCard.id

        // Viewer p1 sees their own public reserve AND p2's blind card MUST be redacted!
        val viewForP1 = stateWithBlind.redactedForViewer(p1)
        assertEquals(publicCardId, viewForP1.playerState(p1)!!.reservedCards[0].card.id)
        val p2CardSeenByP1 = viewForP1.playerState(p2)!!.reservedCards[0]
        assertTrue(p2CardSeenByP1.card.isRedacted)
        assertEquals(3, p2CardSeenByP1.tier)
        assertEquals(KahrobaArtMotif.BLIND_BACK, p2CardSeenByP1.card.artMotif)
        assertTrue(viewForP1.decksByTier[3].orEmpty().isEmpty())
        assertEquals(stateWithBlind.deckCount(3), viewForP1.deckCount(3))

        // Viewer p2 sees p1's PUBLIC reserve face-up AND sees their OWN blind reserve!
        val viewForP2 = stateWithBlind.redactedForViewer(p2)
        val p1CardSeenByP2 = viewForP2.playerState(p1)!!.reservedCards[0]
        assertFalse(p1CardSeenByP2.card.isRedacted)
        assertEquals(publicCardId, p1CardSeenByP2.card.id)
        val p2OwnBlind = viewForP2.playerState(p2)!!.reservedCards[0]
        assertFalse(p2OwnBlind.card.isRedacted)
        assertEquals(blindTopCardId, p2OwnBlind.card.id)
    }
}
