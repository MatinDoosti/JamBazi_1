package com.example.game.golyapooch

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GolYaPoochBotAiTest {

    private fun duelParticipants() = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "سارا", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("bot"), "ربات ذهن‌خوان", 2L, ParticipantStatus.ACTIVE)
    )

    private fun teamParticipants() = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "سارا", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("bot1"), "ربات ۱", 2L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "مریم", 3L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("bot2"), "ربات ۲", 4L, ParticipantStatus.ACTIVE)
    )

    @Test
    fun hideAndGuess_alwaysProduceValidActiveHandIndices() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.PRO_DUEL_7),
            initialParticipants = duelParticipants(),
            matchSeed = byteArrayOf(7, 7, 7, 7, 7, 7, 7, 7)
        )
        val rng = Random(1234L)
        for (diff in BotDifficulty.entries) {
            val hideIdx = GolYaPoochBotAi.chooseHideHand(sm.state.redactedForViewer(sm.state.hiderPlayerId), sm.state.hiderPlayerId, diff, rng)
            assertTrue(hideIdx in sm.state.hidingHands.indices)
        }
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(1))
        val guesserSafe = sm.state.redactedForViewer(sm.state.guesserPlayerId)
        for (diff in BotDifficulty.entries) {
            val action = GolYaPoochBotAi.chooseGuessAction(guesserSafe, sm.state.guesserPlayerId, diff, rng)
            assertTrue(action is GolYaPoochBotGuessAction.GuessGol)
            val guess = action as GolYaPoochBotGuessAction.GuessGol
            assertTrue(guess.handIndex in guesserSafe.remainingActiveHandIndices())
        }
    }

    @Test
    fun psychologicalEstimator_detectsStrongLeftHandHabitAndPredictsIt() {
        val biasedHistory = (1..8).map { round ->
            GolYaPoochGuessHistoryEntry(
                roundNumber = round,
                hiderPlayerId = PlayerId("p1"),
                guesserPlayerId = PlayerId("bot"),
                hidingTeam = GolYaPoochTeam.TEAM_A,
                actualGolHandIndex = 0, // always Left!
                guessedHandIndex = 1,
                totalHands = 2,
                wasCorrect = false,
                wasTakZarb = false,
                wasPoochKoni = false
            )
        }
        val probs = GolYaPoochBotAi.estimateOpponentHideProbabilities(
            history = biasedHistory,
            hidingTeam = GolYaPoochTeam.TEAM_A,
            numHands = 2,
            useMarkov = true
        )
        assertTrue("Expected AI to detect strong hand-0 bias, got ${probs[0]}", probs[0] > 0.75)
        assertTrue(probs[1] < 0.25)
    }

    @Test
    fun hardBot_inTeamMode_usesPoochKoniWhenMultipleHandsRemain() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.IRANIAN_TEAM_PARTY, teamSize = 2),
            initialParticipants = teamParticipants(),
            matchSeed = byteArrayOf(3, 1, 4, 1, 5, 9, 2, 6)
        )
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(2))
        val safe = sm.state.redactedForViewer(sm.state.guesserPlayerId)
        assertEquals(4, safe.remainingActiveHandIndices().size)

        val action = GolYaPoochBotAi.chooseGuessAction(safe, sm.state.guesserPlayerId, BotDifficulty.HARD, Random(99L))
        assertTrue(
            "Expected HARD bot in 2v2 with 4 hands left to perform Pooch-koni, got $action",
            action is GolYaPoochBotGuessAction.EliminatePooch
        )
    }
}
