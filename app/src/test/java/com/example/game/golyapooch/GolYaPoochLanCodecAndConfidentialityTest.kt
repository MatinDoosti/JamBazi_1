package com.example.game.golyapooch

import com.example.game.core.GameParticipantSnapshot
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GolYaPoochLanCodecAndConfidentialityTest {

    @Test
    fun jbgpWireCodec_roundTripsAllCommands() {
        val commands = listOf(
            GolYaPoochCommand.HideGol(handIndex = 3, nowLogicalMs = 1234L),
            GolYaPoochCommand.GuessGol(handIndex = 1, useTakZarb = true, nowLogicalMs = 5678L),
            GolYaPoochCommand.EliminatePooch(handIndex = 5, nowLogicalMs = 9999L),
            GolYaPoochCommand.NextRound(nowLogicalMs = 11111L),
            GolYaPoochCommand.SelectVariant(GolYaPoochVariant.IRANIAN_TEAM_PARTY, teamSize = 3, nowLogicalMs = 22222L)
        )
        for (cmd in commands) {
            val encoded = GolYaPoochWireCodec.encodePayload(cmd)
            val decoded = GolYaPoochWireCodec.decodePayload(encoded)
            assertEquals(cmd, decoded)
        }
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun jbgpWireCodec_rejectsCorruptedMagicHeader() {
        val bytes = GolYaPoochWireCodec.encodePayload(GolYaPoochCommand.NextRound(1L))
        bytes[0] = 0x00
        GolYaPoochWireCodec.decodePayload(bytes)
    }

    @Test
    fun strictConfidentiality_hiddenGolHandIndexIsNeverLeakedBeforeReveal() {
        val participants = listOf(
            GameParticipantSnapshot(PlayerId("p1"), "سارا", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(PlayerId("p2"), "علی", 2L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(PlayerId("p3"), "مریم", 3L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(PlayerId("p4"), "رضا", 4L, ParticipantStatus.ACTIVE)
        )
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.IRANIAN_TEAM_PARTY, teamSize = 2),
            initialParticipants = participants,
            matchSeed = byteArrayOf(5, 4, 3, 2, 1, 0, 9, 8)
        )
        val hider = sm.state.hiderPlayerId
        val guesser = sm.state.guesserPlayerId

        // Hider hides Gol in hand #2
        sm.applyCommandForActor(hider, GolYaPoochCommand.HideGol(handIndex = 2))

        // Hider side can see their own secret hand
        val hiderView = sm.state.redactedForViewer(hider)
        assertEquals(2, hiderView.hiddenGolHandIndex)

        // Guesser MUST NEVER see hiddenGolHandIndex before reveal!
        val guesserView = sm.state.redactedForViewer(guesser)
        assertNull(guesserView.hiddenGolHandIndex)
        assertTrue(guesserView.hidingHands.none { it.revealedContainsGol })

        // Anonymous/null viewer MUST NEVER see hiddenGolHandIndex before reveal!
        val anonView = sm.state.redactedForViewer(null)
        assertNull(anonView.hiddenGolHandIndex)

        // Even after a successful Pooch-koni elimination, lastReveal.actualGolHandIndex stays null for guesser!
        sm.applyCommandForActor(guesser, GolYaPoochCommand.EliminatePooch(handIndex = 0))
        val guesserAfterPooch = sm.state.redactedForViewer(guesser)
        assertNull(guesserAfterPooch.hiddenGolHandIndex)
        assertNull(guesserAfterPooch.lastReveal?.actualGolHandIndex)
        assertFalse(guesserAfterPooch.hidingHands.any { it.revealedContainsGol })

        // After direct guess commits -> REVEAL phase exposes actual Gol hand to everyone
        sm.applyCommandForActor(guesser, GolYaPoochCommand.GuessGol(handIndex = 1))
        assertEquals(GolYaPoochPhase.REVEAL, sm.state.phase)
        val revealedForGuesser = sm.state.redactedForViewer(guesser)
        assertEquals(2, revealedForGuesser.hiddenGolHandIndex)
        assertTrue(revealedForGuesser.hidingHands[2].revealedContainsGol)
    }
}
