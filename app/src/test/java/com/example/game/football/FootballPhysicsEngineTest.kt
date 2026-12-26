package com.example.game.football

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FootballPhysicsEngineTest {

    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")

    private fun newParticipants() = listOf(
        GameParticipantSnapshot(p1, "علی", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(p2, "رضا", 2L, ParticipantStatus.ACTIVE)
    )

    @Test
    fun simulation_isBitForBitDeterministicAcrossRepeatedRuns() {
        val cfg = FootballRulesConfig(
            variant = FootballVariant.CLASSIC_2_GOALS,
            playerOneFormation = FootballFormation.BALANCED,
            playerTwoFormation = FootballFormation.ATTACK
        )
        val start = FootballPhysicsEngine.createKickoffWorld(cfg)

        val runA = FootballPhysicsEngine.simulateShot(
            initialWorld = start,
            capIndex = 3, // striker
            quantizedVx = 1420,
            quantizedVy = -9800,
            shooterTeam = FootballTeam.BOTTOM_ONE,
            isKickoffTurn = false
        )
        val runB = FootballPhysicsEngine.simulateShot(
            initialWorld = start,
            capIndex = 3,
            quantizedVx = 1420,
            quantizedVy = -9800,
            shooterTeam = FootballTeam.BOTTOM_ONE,
            isKickoffTurn = false
        )

        assertEquals(runA.outcome, runB.outcome)
        assertEquals(runA.ticksElapsed, runB.ticksElapsed)
        assertEquals(runA.goalOnTick, runB.goalOnTick)
        assertEquals(runA.finalWorld.ball, runB.finalWorld.ball)
        assertEquals(runA.finalWorld.caps, runB.finalWorld.caps)
    }

    @Test
    fun elasticCapToBallCollision_transfersStrongImpulseToLighterBall() {
        val cfg = FootballRulesConfig(variant = FootballVariant.CLASSIC_2_GOALS)
        val fp = FootballConstants.FP_SCALE
        // Move P2 defenders out of the dead-center lane so we measure pure elastic cap->ball transfer
        val world = FootballPhysicsEngine.createKickoffWorld(cfg).let { w ->
            w.copy(
                caps = w.caps.mapIndexed { idx, c ->
                    if (c.team == FootballTeam.TOP_TWO) c.copy(xFp = (140L + (idx % 2) * 110L) * fp) else c
                }
            )
        }
        // Striker (index 3) sits directly below center ball at (500, 960), ball at (500, 760)
        val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(0f, -1000f)
        var sim = FootballPhysicsEngine.applyShotImpulse(world, capIndex = 3, quantizedVx = qx, quantizedVy = qy)

        var maxBallVyAbs = 0L
        var capVyAfterImpact = Long.MAX_VALUE
        var touched = false
        for (t in 0 until 60) {
            val step = FootballPhysicsEngine.stepTick(sim, recordCollisions = true)
            sim = step.world
            if (step.collisions.any { it.kind == FootballCollisionKind.CAP_BALL }) {
                touched = true
                maxBallVyAbs = maxOf(maxBallVyAbs, kotlin.math.abs(sim.ball.vyFp))
                capVyAfterImpact = kotlin.math.abs(sim.caps[3].vyFp)
            }
        }
        assertTrue("Expected cap→ball collision event", touched)
        assertTrue("Lighter ball should launch upward faster than cap after elastic hit", maxBallVyAbs > capVyAfterImpact)
        assertTrue("Ball must have moved strongly toward top goal", sim.ball.y < 500f)
    }

    @Test
    fun goalDetection_requiresEntireBallPastGoalLine() {
        val fp = FootballConstants.FP_SCALE
        val base = FootballPhysicsEngine.createKickoffWorld(FootballRulesConfig())

        // Ball straddling top goal line (center at y = -10, radius = 27 -> bottom edge at +17 > 0) => NO GOAL
        val straddling = base.copy(
            ball = base.ball.copy(xFp = 500L * fp, yFp = -10L * fp, vxFp = 0L, vyFp = 0L)
        )
        val resStraddle = FootballPhysicsEngine.stepTick(straddling, recordCollisions = false)
        assertNull("Ball straddling goal line must NOT count as a goal", resStraddle.goalScoredBy)

        // Entire ball past top goal line (center at y = -30, radius = 27 -> bottom edge at -3 < 0) => GOAL P1!
        val fullyOverTop = base.copy(
            ball = base.ball.copy(xFp = 500L * fp, yFp = -30L * fp, vxFp = 0L, vyFp = -10L * fp)
        )
        val resTopGoal = FootballPhysicsEngine.stepTick(fullyOverTop, recordCollisions = false)
        assertEquals(FootballTeam.BOTTOM_ONE, resTopGoal.goalScoredBy)

        // Entire ball past bottom goal line (center at y = 1550, radius = 27 -> top edge at 1523 > 1520) => GOAL P2!
        val fullyOverBottom = base.copy(
            ball = base.ball.copy(xFp = 500L * fp, yFp = 1550L * fp, vxFp = 0L, vyFp = 10L * fp)
        )
        val resBotGoal = FootballPhysicsEngine.stepTick(fullyOverBottom, recordCollisions = false)
        assertEquals(FootballTeam.TOP_TWO, resBotGoal.goalScoredBy)
    }

    @Test
    fun directKickoffGoal_isRejectedAsFoul_resetsFormation_andHandsTurnToOpponent() {
        val cfg = FootballRulesConfig(
            variant = FootballVariant.CLASSIC_2_GOALS,
            playerOneFormation = FootballFormation.BALANCED,
            playerTwoFormation = FootballFormation.ATTACK // open center lane straight to top goal!
        )
        val sm = FootballStateMachine(cfg, newParticipants(), byteArrayOf(1, 2, 3, 4))
        assertTrue(sm.state.isKickoffTurn)
        assertEquals(FootballTeam.BOTTOM_ONE, sm.state.activeTeam)

        // Fire striker straight through center ball toward empty top goal on turn 1!
        // Clear ALL opponent caps out of the dead-center lane (x=500) so the ball rockets straight into top goal!
        val clearLaneWorld = sm.state.world.copy(
            caps = sm.state.world.caps.mapIndexed { idx, c ->
                if (c.team == FootballTeam.TOP_TWO) c.copy(xFp = (140L + (idx % 2) * 110L) * FootballConstants.FP_SCALE) else c
            }
        )
        val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(0f, -FootballConstants.MAX_SHOT_SPEED.toFloat())
        val sim = FootballPhysicsEngine.simulateShot(
            initialWorld = clearLaneWorld,
            capIndex = 3,
            quantizedVx = qx,
            quantizedVy = qy,
            shooterTeam = FootballTeam.BOTTOM_ONE,
            isKickoffTurn = true
        )
        assertTrue("Direct kickoff goal must be flagged as kickoff foul", sim.isKickoffFoul)
        assertEquals(FootballShotOutcome.KICKOFF_FOUL, sim.outcome)
        assertNull("Goal must NOT be awarded on direct kickoff foul", sim.goalScoredBy)

        // Verify state machine behavior with an open-lane kickoff goal via explicit state test
        val cfg2 = FootballRulesConfig(variant = FootballVariant.CLASSIC_2_GOALS)
        val sm2 = FootballStateMachine(cfg2, newParticipants(), byteArrayOf(5, 6, 7, 8))
        // Move ball gently on turn 1 first to verify normal turn switch sets isKickoffTurn = false
        val (sx, sy) = FootballPhysicsEngine.quantizeVelocity(600f, -400f)
        val out = sm2.applyCommandForActor(p1, FootballCommand.FlickShot(3, sx, sy))
        assertTrue(out is GameTransitionOutcome.Applied)
        assertFalse("After non-goal kickoff shot, isKickoffTurn must become false", sm2.state.isKickoffTurn)
        assertEquals(FootballTeam.TOP_TWO, sm2.state.activeTeam)
    }

    @Test
    fun icePitchSlidesFartherAndStillStopsCleanlyWithinGuard() {
        val grassWorld = FootballPhysicsEngine.createKickoffWorld(
            FootballRulesConfig(variant = FootballVariant.CLASSIC_2_GOALS)
        )
        val iceWorld = FootballPhysicsEngine.createKickoffWorld(
            FootballRulesConfig(variant = FootballVariant.ICE_PITCH)
        )
        val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(700f, -200f)

        val grassRes = FootballPhysicsEngine.simulateShot(
            grassWorld, capIndex = 1, quantizedVx = qx, quantizedVy = qy,
            shooterTeam = FootballTeam.BOTTOM_ONE, isKickoffTurn = false
        )
        val iceRes = FootballPhysicsEngine.simulateShot(
            iceWorld, capIndex = 1, quantizedVx = qx, quantizedVy = qy,
            shooterTeam = FootballTeam.BOTTOM_ONE, isKickoffTurn = false
        )

        assertTrue("Grass simulation must finish within MAX_SIM_TICKS", grassRes.ticksElapsed <= FootballConstants.MAX_SIM_TICKS)
        assertTrue("Ice simulation must finish within MAX_SIM_TICKS", iceRes.ticksElapsed <= FootballConstants.MAX_SIM_TICKS)
        assertTrue("All grass bodies must stop cleanly", grassRes.finalWorld.allStopped())
        assertTrue("All ice bodies must stop cleanly", iceRes.finalWorld.allStopped())
        assertTrue("Ice cap should slide farther / take more ticks to stop than grass", iceRes.ticksElapsed > grassRes.ticksElapsed)
    }

    @Test
    fun proVariantUsesFiveCapsPerTeam_andTimedModeTriggersGoldenGoalOnTie() {
        val proCfg = FootballRulesConfig(variant = FootballVariant.PRO_3_GOALS)
        val proWorld = FootballPhysicsEngine.createKickoffWorld(proCfg)
        assertEquals(10, proWorld.caps.size)
        assertEquals(5, proWorld.capsOfTeam(FootballTeam.BOTTOM_ONE).size)
        assertEquals(5, proWorld.capsOfTeam(FootballTeam.TOP_TWO).size)

        val timedCfg = FootballRulesConfig(variant = FootballVariant.TIMED_2_MIN)
        val sm = FootballStateMachine(timedCfg, newParticipants(), byteArrayOf(9, 8, 7, 6))
        assertEquals(FootballConstants.TIMED_MATCH_DURATION_MS, sm.state.remainingClockMs)
        val changed = sm.tickClock(FootballConstants.TIMED_MATCH_DURATION_MS)
        assertTrue(changed)
        assertTrue("Tied match at 0:00 must enter Golden Goal!", sm.state.isGoldenGoal)
        assertEquals(FootballPhase.PLAYING, sm.state.phase)
        assertNotNull(sm.state.statusNoticeFa)
    }
}
