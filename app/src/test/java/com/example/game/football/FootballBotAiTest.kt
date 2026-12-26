package com.example.game.football

import com.example.domain.model.BotDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FootballBotAiTest {

    @Test
    fun botProducesLegalBoundedShots_acrossAllDifficulties() {
        val world = FootballPhysicsEngine.createKickoffWorld(FootballRulesConfig())
        for (diff in BotDifficulty.entries) {
            val shot = FootballBotAi.chooseShot(
                world = world,
                botTeam = FootballTeam.TOP_TWO,
                capsPerTeam = 4,
                isKickoffTurn = true,
                difficulty = diff,
                rng = Random(diff.ordinal.toLong() + 10L)
            )
            assertTrue("capIndex ${shot.capIndex} must belong to TOP_TWO (4..7)", shot.capIndex in 4..7)
            assertTrue(
                "Bot shot vector must be within legal magnitude bounds",
                FootballPhysicsEngine.isValidShotMagnitude(shot.quantizedVx, shot.quantizedVy)
            )
        }
    }

    @Test
    fun botStrictlyAvoidsDirectKickoffFoul_evenWithOpenGoalLane() {
        val base = FootballPhysicsEngine.createKickoffWorld(FootballRulesConfig())
        val fp = FootballConstants.FP_SCALE
        // Open the bottom goalkeeper lane completely so a naive straight kickoff shot WOULD foul!
        val openLaneWorld = base.copy(
            caps = base.caps.mapIndexed { idx, c ->
                if (idx == 0) c.copy(xFp = 180L * fp) else c
            }
        )

        for (diff in BotDifficulty.entries) {
            for (seed in 1L..3L) {
                val shot = FootballBotAi.chooseShot(
                    world = openLaneWorld,
                    botTeam = FootballTeam.TOP_TWO,
                    capsPerTeam = 4,
                    isKickoffTurn = true,
                    difficulty = diff,
                    rng = Random(seed * 31L)
                )
                val check = FootballPhysicsEngine.simulateShot(
                    initialWorld = openLaneWorld,
                    capIndex = shot.capIndex,
                    quantizedVx = shot.quantizedVx,
                    quantizedVy = shot.quantizedVy,
                    shooterTeam = FootballTeam.TOP_TWO,
                    isKickoffTurn = true
                )
                assertFalse(
                    "Bot ($diff, seed=$seed) must NEVER score an illegal direct kickoff goal",
                    check.isKickoffFoul
                )
            }
        }
    }

    @Test
    fun hardBotScoresOpenTapInGoal_whenNotKickoff() {
        val fp = FootballConstants.FP_SCALE
        val base = FootballPhysicsEngine.createKickoffWorld(FootballRulesConfig())
        // Put ball right in front of open bottom goal & bot striker lined up directly behind it
        val openTapIn = base.copy(
            caps = base.caps.mapIndexed { idx, c ->
                when (idx) {
                    0 -> c.copy(xFp = 140L * fp, yFp = 1420L * fp) // move P1 GK away
                    7 -> c.copy(xFp = 500L * fp, yFp = 1150L * fp) // bot striker directly behind ball
                    else -> c
                }
            },
            ball = base.ball.copy(xFp = 500L * fp, yFp = 1280L * fp)
        )

        val shot = FootballBotAi.chooseShot(
            world = openTapIn,
            botTeam = FootballTeam.TOP_TWO,
            capsPerTeam = 4,
            isKickoffTurn = false,
            difficulty = BotDifficulty.HARD,
            rng = Random(7L)
        )
        val sim = FootballPhysicsEngine.simulateShot(
            initialWorld = openTapIn,
            capIndex = shot.capIndex,
            quantizedVx = shot.quantizedVx,
            quantizedVy = shot.quantizedVy,
            shooterTeam = FootballTeam.TOP_TWO,
            isKickoffTurn = false
        )
        assertEquals("HARD bot should sink an open tap-in goal", FootballTeam.TOP_TWO, sim.goalScoredBy)
    }
}
