package com.example.game.golyapooch

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GolYaPoochRulesEngineTest {

    private fun duelParticipants(): List<GameParticipantSnapshot> = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "سارا", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "علی", 2L, ParticipantStatus.ACTIVE)
    )

    private fun team2v2Participants(): List<GameParticipantSnapshot> = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "سارا", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "علی", 2L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p3"), "مریم", 3L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p4"), "رضا", 4L, ParticipantStatus.ACTIVE)
    )

    @Test
    fun classicDuel_correctGuessAwardsGuesser_wrongAwardsHider_andSwapsRolesEveryGuess() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.CLASSIC_DUEL_4),
            initialParticipants = duelParticipants(),
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )
        assertEquals(GolYaPoochPhase.HIDING, sm.state.phase)
        assertEquals(4, sm.state.targetScore)

        val hider1 = sm.state.hiderPlayerId
        val guesser1 = sm.state.guesserPlayerId
        assertNotEquals(hider1, guesser1)

        // Round 1: Correct guess -> +1 for guesser1
        assertTrue(sm.applyCommandForActor(hider1, GolYaPoochCommand.HideGol(handIndex = 0)) is GameTransitionOutcome.Applied)
        assertEquals(GolYaPoochPhase.GUESSING, sm.state.phase)
        assertTrue(sm.applyCommandForActor(guesser1, GolYaPoochCommand.GuessGol(handIndex = 0)) is GameTransitionOutcome.Applied)
        assertEquals(GolYaPoochPhase.REVEAL, sm.state.phase)
        assertEquals(1, sm.state.scoreForPlayer(guesser1))
        assertEquals(0, sm.state.scoreForPlayer(hider1))
        assertTrue(sm.state.lastReveal?.swappedRolesAfterReveal == true)

        // Next round swaps roles!
        assertTrue(sm.applyCommandForActor(hider1, GolYaPoochCommand.NextRound()) is GameTransitionOutcome.Applied)
        assertEquals(GolYaPoochPhase.HIDING, sm.state.phase)
        assertEquals(guesser1, sm.state.hiderPlayerId)
        assertEquals(hider1, sm.state.guesserPlayerId)

        // Round 2: Wrong guess -> +1 for new hider (guesser1)
        val hider2 = sm.state.hiderPlayerId
        val guesser2 = sm.state.guesserPlayerId
        assertTrue(sm.applyCommandForActor(hider2, GolYaPoochCommand.HideGol(handIndex = 1)) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommandForActor(guesser2, GolYaPoochCommand.GuessGol(handIndex = 0)) is GameTransitionOutcome.Applied)
        assertEquals(2, sm.state.scoreForPlayer(hider2))
        assertEquals(0, sm.state.scoreForPlayer(guesser2))

        // Next round swaps back!
        assertTrue(sm.applyCommandForActor(hider2, GolYaPoochCommand.NextRound()) is GameTransitionOutcome.Applied)
        assertEquals(hider1, sm.state.hiderPlayerId)
        assertEquals(guesser1, sm.state.guesserPlayerId)
    }

    @Test
    fun classicDuel_firstToFourPointsWinsMatch() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.CLASSIC_DUEL_4),
            initialParticipants = duelParticipants(),
            matchSeed = byteArrayOf(9, 8, 7, 6, 5, 4, 3, 2)
        )
        val targetWinner = sm.state.guesserPlayerId
        var guard = 0
        while (sm.state.phase != GolYaPoochPhase.MATCH_FINISHED && guard++ < 20) {
            val h = sm.state.hiderPlayerId
            val g = sm.state.guesserPlayerId
            sm.applyCommandForActor(h, GolYaPoochCommand.HideGol(handIndex = 0))
            if (g == targetWinner) {
                sm.applyCommandForActor(g, GolYaPoochCommand.GuessGol(handIndex = 0))
            } else {
                sm.applyCommandForActor(g, GolYaPoochCommand.GuessGol(handIndex = 0))
            }
            if (sm.state.phase == GolYaPoochPhase.REVEAL) {
                sm.applyCommandForActor(h, GolYaPoochCommand.NextRound())
            }
        }
        assertEquals(GolYaPoochPhase.MATCH_FINISHED, sm.state.phase)
        assertEquals(4, sm.state.scoreForTeam(sm.state.winnerTeam!!))
        assertEquals(1, sm.state.standings.first().rank)
    }

    @Test
    fun proDuel_takZarbAwardsDoublePointsAndConsumesCharge() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.PRO_DUEL_7),
            initialParticipants = duelParticipants(),
            matchSeed = byteArrayOf(42, 0, 0, 0, 0, 0, 0, 1)
        )
        assertEquals(7, sm.state.targetScore)
        val h1 = sm.state.hiderPlayerId
        val g1 = sm.state.guesserPlayerId
        val g1Team = sm.state.teamOf(g1)!!
        val h1Team = sm.state.teamOf(h1)!!

        // Correct Tak-Zarb -> +2 for guesser, charge consumed
        sm.applyCommandForActor(h1, GolYaPoochCommand.HideGol(1))
        assertTrue(sm.state.canUseTakZarb(g1Team))
        val hitOutcome = sm.applyCommandForActor(g1, GolYaPoochCommand.GuessGol(1, useTakZarb = true))
        assertTrue(hitOutcome is GameTransitionOutcome.Applied)
        assertEquals(2, sm.state.scoreForTeam(g1Team))
        assertFalse(sm.state.canUseTakZarb(g1Team))
        assertTrue(sm.state.lastReveal?.wasTakZarb == true)

        // Round 2: h1 now guesses and uses Tak-Zarb WRONGLY -> +2 for g1 (now hider)!
        sm.applyCommandForActor(h1, GolYaPoochCommand.NextRound())
        val h2 = sm.state.hiderPlayerId
        val g2 = sm.state.guesserPlayerId
        sm.applyCommandForActor(h2, GolYaPoochCommand.HideGol(0))
        val missOutcome = sm.applyCommandForActor(g2, GolYaPoochCommand.GuessGol(1, useTakZarb = true))
        assertTrue(missOutcome is GameTransitionOutcome.Applied)
        assertEquals(4, sm.state.scoreForTeam(g1Team))
        assertEquals(0, sm.state.scoreForTeam(h1Team))
        assertFalse(sm.state.canUseTakZarb(h1Team))

        // Consumed charge cannot be reused
        sm.applyCommandForActor(h2, GolYaPoochCommand.NextRound())
        val h3 = sm.state.hiderPlayerId
        val g3 = sm.state.guesserPlayerId
        sm.applyCommandForActor(h3, GolYaPoochCommand.HideGol(0))
        assertTrue(sm.applyCommandForActor(g3, GolYaPoochCommand.GuessGol(0, useTakZarb = true)) is GameTransitionOutcome.Rejected)
    }

    @Test
    fun iranianTeamMode_poochKoniElimination_blunder_andShahGolRule() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.IRANIAN_TEAM_PARTY, teamSize = 2),
            initialParticipants = team2v2Participants(),
            matchSeed = byteArrayOf(11, 22, 33, 44, 55, 66, 77, 88)
        )
        assertEquals(4, sm.state.hidingHands.size)
        val initialHidingTeam = sm.state.hidingTeam
        val initialGuessingTeam = sm.state.guessingTeam

        // Hide Gol in hand 2
        assertTrue(sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(2)) is GameTransitionOutcome.Applied)

        // Safe Pooch-koni on hand 0 (empty) -> eliminated, stays in GUESSING!
        val poochOk = sm.applyCommandForActor(sm.state.guesserPlayerId, GolYaPoochCommand.EliminatePooch(0))
        assertTrue(poochOk is GameTransitionOutcome.Applied)
        assertEquals(GolYaPoochPhase.GUESSING, sm.state.phase)
        assertTrue(0 in sm.state.eliminatedHandIndices)
        assertEquals(0, sm.state.scoreForTeam(initialHidingTeam))

        // Blunder Pooch-koni on hand 2 (holds Gol!) -> hiding team scores +1 and keeps possession
        val blunder = sm.applyCommandForActor(sm.state.guesserPlayerId, GolYaPoochCommand.EliminatePooch(2))
        assertTrue(blunder is GameTransitionOutcome.Applied)
        assertEquals(GolYaPoochPhase.REVEAL, sm.state.phase)
        assertEquals(1, sm.state.scoreForTeam(initialHidingTeam))
        assertFalse(sm.state.lastReveal?.swappedRolesAfterReveal ?: true)
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.NextRound())
        assertEquals(initialHidingTeam, sm.state.hidingTeam)

        // Reach 6 points (Shah-Gol) for hiding team via wrong direct guesses
        while (sm.state.scoreForTeam(initialHidingTeam) < 6) {
            sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(1))
            sm.applyCommandForActor(sm.state.guesserPlayerId, GolYaPoochCommand.GuessGol(0))
            sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.NextRound())
        }
        assertTrue(sm.state.isShahGolSituation)

        // At Shah-Gol (6 pts), a Pooch-koni blunder must NOT award the 7th winning point!
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(3))
        sm.applyCommandForActor(sm.state.guesserPlayerId, GolYaPoochCommand.EliminatePooch(3))
        assertEquals(GolYaPoochRoundOutcomeKind.SHAH_GOL_BLOCKED, sm.state.lastReveal?.outcomeKind)
        assertEquals(6, sm.state.scoreForTeam(initialHidingTeam))
        assertNull(sm.state.winnerTeam)
        assertEquals(GolYaPoochPhase.REVEAL, sm.state.phase)

        // Direct defense wins the Shah-Gol 7th point!
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.NextRound())
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(3))
        sm.applyCommandForActor(sm.state.guesserPlayerId, GolYaPoochCommand.GuessGol(0))
        assertEquals(GolYaPoochPhase.MATCH_FINISHED, sm.state.phase)
        assertEquals(initialHidingTeam, sm.state.winnerTeam)
        assertEquals(7, sm.state.scoreForTeam(initialHidingTeam))
        assertEquals(0, sm.state.scoreForTeam(initialGuessingTeam))
    }
}
