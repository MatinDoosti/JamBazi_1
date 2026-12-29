package com.example.game.trivia

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TriviaRulesEngineTest {

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (0 until count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p${idx + 1}"),
                displayName = "بازیکن ${idx + 1}",
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    @Test
    fun scoringCalculatesBaseSpeedStreakAndDoublePoints() {
        // Instant correct first answer in 15s -> 100 + 50 + 0 = 150
        val first = TriviaRulesEngine.scoreAnswer(
            isCorrect = true,
            elapsedMs = 0L,
            timerDurationSeconds = 15,
            previousStreak = 0,
            isDoublePoints = false
        )
        assertEquals(150, first.pointsAwarded)
        assertEquals(50, first.speedBonus)
        assertEquals(0, first.streakBonus)
        assertEquals(1, first.newStreak)

        // Second consecutive correct answer at half time -> 100 + 25 + 20 = 145
        val second = TriviaRulesEngine.scoreAnswer(
            isCorrect = true,
            elapsedMs = 7_500L,
            timerDurationSeconds = 15,
            previousStreak = 1,
            isDoublePoints = false
        )
        assertEquals(145, second.pointsAwarded)
        assertEquals(25, second.speedBonus)
        assertEquals(20, second.streakBonus)
        assertEquals(2, second.newStreak)

        // Double points in Speed Blitz last 5 questions
        val blitzDouble = TriviaRulesEngine.scoreAnswer(
            isCorrect = true,
            elapsedMs = 4_000L,
            timerDurationSeconds = 8,
            previousStreak = 2,
            isDoublePoints = true
        )
        assertTrue(TriviaRulesEngine.isDoublePointsQuestion(TriviaVariant.SPEED_BLITZ, 10))
        assertFalse(TriviaRulesEngine.isDoublePointsQuestion(TriviaVariant.SPEED_BLITZ, 9))
        // (100 + 25 + 40) * 2 = 330
        assertEquals(330, blitzDouble.pointsAwarded)

        // Wrong answer resets streak
        val wrong = TriviaRulesEngine.scoreAnswer(
            isCorrect = false,
            elapsedMs = 2_000L,
            timerDurationSeconds = 15,
            previousStreak = 3,
            isDoublePoints = false
        )
        assertEquals(0, wrong.pointsAwarded)
        assertEquals(0, wrong.newStreak)
    }

    @Test
    fun survivalModeEliminatesPlayerAfterThreeWrongAnswers() {
        val parts = participants(2)
        val sm = TriviaStateMachine(
            config = TriviaRulesConfig(variant = TriviaVariant.SURVIVAL_3_LIVES, playMode = TriviaPlayMode.SIMULTANEOUS),
            initialParticipants = parts,
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")

        repeat(3) { round ->
            val q = requireNotNull(sm.state.currentQuestion)
            val wrongIdx = (q.correctIndex + 1) % 4
            assertTrue(sm.applyCommandForActor(p1, TriviaCommand.SubmitAnswer(round, wrongIdx, 1000L)) is GameTransitionOutcome.Applied)
            assertTrue(sm.applyCommandForActor(p2, TriviaCommand.SubmitAnswer(round, q.correctIndex, 1000L)) is GameTransitionOutcome.Applied)
            assertEquals(TriviaPhase.ANSWER_REVEAL, sm.state.phase)
            val advancer = sm.state.alivePlayerIds.first()
            assertTrue(sm.applyCommandForActor(advancer, TriviaCommand.AdvanceRound()) is GameTransitionOutcome.Applied)
        }

        assertEquals(TriviaPhase.MATCH_FINISHED, sm.state.phase)
        assertEquals(0, sm.state.playersById.getValue(p1).livesRemaining)
        assertTrue(sm.state.playersById.getValue(p1).isEliminated)
        assertEquals(3, sm.state.playersById.getValue(p2).livesRemaining)
        assertEquals(p2, sm.state.winnerPlayerId)
    }

    @Test
    fun allThreeLifelinesWorkAndEnforceSingleUse() {
        val parts = participants(1)
        val sm = TriviaStateMachine(
            config = TriviaRulesConfig(variant = TriviaVariant.CLASSIC_10, playMode = TriviaPlayMode.SIMULTANEOUS),
            initialParticipants = parts,
            matchSeed = byteArrayOf(11, 22, 33, 44, 55, 66, 77, 88)
        )
        val p1 = PlayerId("p1")
        val originalQ = requireNotNull(sm.state.currentQuestion)

        // 1. 50/50 removes 2 wrong options, keeping correct intact
        assertTrue(sm.applyCommandForActor(p1, TriviaCommand.UseLifeline(TriviaLifeline.FIFTY_FIFTY)) is GameTransitionOutcome.Applied)
        val eliminated = sm.state.eliminatedOptionIndicesByPlayer[p1].orEmpty()
        assertEquals(2, eliminated.size)
        assertFalse(originalQ.correctIndex in eliminated)

        // Single-use enforcement
        assertTrue(sm.applyCommandForActor(p1, TriviaCommand.UseLifeline(TriviaLifeline.FIFTY_FIFTY)) is GameTransitionOutcome.Rejected)

        // 2. +10s extra time increases effective timer for player
        assertEquals(15, sm.state.effectiveTimerSecondsFor(p1))
        assertTrue(sm.applyCommandForActor(p1, TriviaCommand.UseLifeline(TriviaLifeline.EXTRA_TIME)) is GameTransitionOutcome.Applied)
        assertEquals(25, sm.state.effectiveTimerSecondsFor(p1))
        assertTrue(sm.applyCommandForActor(p1, TriviaCommand.UseLifeline(TriviaLifeline.EXTRA_TIME)) is GameTransitionOutcome.Rejected)

        // 3. Skip/Swap replaces question with a new one from the same category
        assertTrue(sm.applyCommandForActor(p1, TriviaCommand.UseLifeline(TriviaLifeline.SKIP_SWAP)) is GameTransitionOutcome.Applied)
        val swappedQ = requireNotNull(sm.state.currentQuestion)
        assertNotEquals(originalQ.id, swappedQ.id)
        assertEquals(originalQ.category, swappedQ.category)
        assertTrue(sm.applyCommandForActor(p1, TriviaCommand.UseLifeline(TriviaLifeline.SKIP_SWAP)) is GameTransitionOutcome.Rejected)
    }

    @Test
    fun categoryPickFlowOffersThreeCategoriesAndRotatesPicker() {
        val parts = participants(2)
        val sm = TriviaStateMachine(
            config = TriviaRulesConfig(variant = TriviaVariant.CATEGORY_PICK, playMode = TriviaPlayMode.SIMULTANEOUS),
            initialParticipants = parts,
            matchSeed = byteArrayOf(7, 8, 9, 10, 11, 12, 13, 14)
        )
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")

        assertEquals(TriviaPhase.CATEGORY_SELECTION, sm.state.phase)
        assertEquals(3, sm.state.offeredCategories.size)
        assertEquals(p1, sm.state.categoryPickerPlayerId)

        // Wrong player rejected
        val chosen = sm.state.offeredCategories.first()
        assertTrue(sm.applyCommandForActor(p2, TriviaCommand.PickCategory(chosen)) is GameTransitionOutcome.Rejected)

        // Correct picker picks category
        assertTrue(sm.applyCommandForActor(p1, TriviaCommand.PickCategory(chosen)) is GameTransitionOutcome.Applied)
        assertEquals(TriviaPhase.QUESTION_ACTIVE, sm.state.phase)
        assertEquals(chosen, sm.state.currentQuestion?.category)

        val q = requireNotNull(sm.state.currentQuestion)
        assertTrue(sm.applyCommandForActor(p1, TriviaCommand.SubmitAnswer(0, q.correctIndex, 2000L)) is GameTransitionOutcome.Applied)
        // Before p2 answers, redaction masks p1's answer choice while keeping submittedPlayerIds count
        val redactedForP2 = sm.state.redactedForViewer(p2)
        assertTrue(redactedForP2.currentAnswers.isEmpty())
        assertTrue(p1 in redactedForP2.submittedPlayerIds)

        assertTrue(sm.applyCommandForActor(p2, TriviaCommand.SubmitAnswer(0, q.correctIndex, 3000L)) is GameTransitionOutcome.Applied)
        assertEquals(TriviaPhase.ANSWER_REVEAL, sm.state.phase)
        assertNotNull(sm.state.lastReveal)

        // Advance rotates picker to p2
        assertTrue(sm.applyCommandForActor(p1, TriviaCommand.AdvanceRound()) is GameTransitionOutcome.Applied)
        assertEquals(TriviaPhase.CATEGORY_SELECTION, sm.state.phase)
        assertEquals(p2, sm.state.categoryPickerPlayerId)
    }

    @Test
    fun botAiAccuracyCalibrationMatchesDifficultyOrder() {
        val sampleQuestions = TriviaQuestionBank.allQuestions.take(200)
        val botId = PlayerId("bot_aria")
        fun runRate(diff: BotDifficulty): Double {
            val rng = Random(1234L)
            val hits = sampleQuestions.count { q ->
                TriviaBotAi.decideAnswer(botId, q, 15, diff, emptySet(), rng).optionIndex == q.correctIndex
            }
            return hits.toDouble() / sampleQuestions.size
        }
        val easy = runRate(BotDifficulty.EASY)
        val med = runRate(BotDifficulty.MEDIUM)
        val hard = runRate(BotDifficulty.HARD)
        assertTrue("Expected easy ($easy) < med ($med) < hard ($hard)", easy < med && med < hard)
    }
}
