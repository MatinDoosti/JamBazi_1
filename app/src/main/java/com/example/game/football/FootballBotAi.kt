package com.example.game.football

import com.example.domain.model.BotDifficulty
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * خروجی انتخاب هوشمند ضربه توسط هوش مصنوعی.
 */
data class FootballBotShot(
    val capIndex: Int,
    val quantizedVx: Int,
    val quantizedVy: Int,
    val estimatedScore: Double
)

/**
 * هوش مصنوعی مبتنی بر شبیه‌سازی پیش‌رو (Headless Physics Rollouts) روی `FootballPhysicsEngine`.
 *
 * ویژگی‌ها:
 * - ارزیابی ضربات مستقیم با روش Ghost-Ball به نقاط مختلف دروازه حریف
 * - ارزیابی شوت‌های بانکی (Bank Shots) از دیوارهای چپ و راست (به‌ویژه در سطح سخت)
 * - دفع هوشمند توپ هنگام نزدیک بودن خطر به دروازه خودی
 * - احترام کامل به قانون «عدم گل مستقیم از ضربه شروع» (Kickoff Foul)
 * - محدودیت زمانی ایمن (`<= 450ms`) تا هرگز باعث لگ نشود
 */
object FootballBotAi {

    private const val DEFAULT_TIME_BUDGET_MS = 420L

    fun chooseShot(
        world: FootballPhysicsWorld,
        botTeam: FootballTeam,
        capsPerTeam: Int,
        isKickoffTurn: Boolean,
        difficulty: BotDifficulty,
        rng: Random = Random(0L),
        timeBudgetMs: Long = DEFAULT_TIME_BUDGET_MS
    ): FootballBotShot {
        val startNs = System.nanoTime()
        val deadlineNs = startNs + (timeBudgetMs.coerceIn(80L, 450L) * 1_000_000L)

        val capIndices = if (botTeam == FootballTeam.BOTTOM_ONE) {
            (0 until capsPerTeam).toList()
        } else {
            (capsPerTeam until (capsPerTeam * 2)).toList()
        }

        val attackGoalY = if (botTeam == FootballTeam.BOTTOM_ONE) {
            FootballConstants.TOP_GOAL_LINE.toFloat() - 20f
        } else {
            FootballConstants.BOTTOM_GOAL_LINE.toFloat() + 20f
        }
        val ownGoalY = if (botTeam == FootballTeam.BOTTOM_ONE) {
            FootballConstants.BOTTOM_GOAL_LINE.toFloat()
        } else {
            FootballConstants.TOP_GOAL_LINE.toFloat()
        }

        val bx = world.ball.x
        val by = world.ball.y
        val contactDist = (FootballConstants.CAP_RADIUS + FootballConstants.BALL_RADIUS).toFloat()
        val candidates = ArrayList<Triple<Int, Int, Int>>(64)

        val targetXs = when {
            isKickoffTurn -> listOf(120f, 880f, 180f, 820f) // wing setup passes, not direct center shots!
            difficulty == BotDifficulty.HARD -> listOf(375f, 435f, 500f, 565f, 625f)
            else -> listOf(395f, 500f, 605f)
        }
        val powers = when (difficulty) {
            BotDifficulty.EASY -> listOf(0.82f)
            BotDifficulty.MEDIUM -> listOf(0.98f, 0.72f)
            BotDifficulty.HARD -> listOf(1.0f, 0.78f, 0.56f)
        }

        val attackTargetY = if (isKickoffTurn) {
            // Aim into opponent's corner/flank so kickoff sets up an attacking angle without fouling
            if (botTeam == FootballTeam.BOTTOM_ONE) 340f else 1180f
        } else {
            attackGoalY
        }

        // 1. Direct ghost-ball shots aimed at opponent goal (or safe wing on kickoff)
        for (idx in capIndices) {
            val cap = world.caps.getOrNull(idx) ?: continue
            for (tx in targetXs) {
                val gb = computeGhostBallVector(
                    capX = cap.x,
                    capY = cap.y,
                    ballX = bx,
                    ballY = by,
                    targetX = tx,
                    targetY = attackTargetY,
                    contactDist = contactDist
                ) ?: continue
                for (p in powers) {
                    val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(
                        gb.first * FootballConstants.MAX_SHOT_SPEED * p,
                        gb.second * FootballConstants.MAX_SHOT_SPEED * p
                    )
                    if (FootballPhysicsEngine.isValidShotMagnitude(qx, qy)) {
                        candidates.add(Triple(idx, qx, qy))
                    }
                }
            }
        }

        // 2. Bank shots off left & right walls (HARD + kickoff setup)
        if (!isKickoffTurn && difficulty != BotDifficulty.EASY) {
            val bankTargets = listOf(
                -500f to attackGoalY,                       // mirror across left wall
                (FootballConstants.PITCH_WIDTH + 500f) to attackGoalY // mirror across right wall
            )
            for (idx in capIndices) {
                val cap = world.caps.getOrNull(idx) ?: continue
                for ((btx, bty) in bankTargets) {
                    val gb = computeGhostBallVector(
                        capX = cap.x,
                        capY = cap.y,
                        ballX = bx,
                        ballY = by,
                        targetX = btx,
                        targetY = bty,
                        contactDist = contactDist
                    ) ?: continue
                    val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(
                        gb.first * FootballConstants.MAX_SHOT_SPEED * 0.96f,
                        gb.second * FootballConstants.MAX_SHOT_SPEED * 0.96f
                    )
                    if (FootballPhysicsEngine.isValidShotMagnitude(qx, qy)) {
                        candidates.add(Triple(idx, qx, qy))
                    }
                }
            }
        }

        // 3. Defensive clear shots when the ball is close to bot's own goal
        val ballDistToOwnGoal = abs(by - ownGoalY)
        if (ballDistToOwnGoal < 560f) {
            val clearTargets = listOf(
                140f to FootballConstants.CENTER_Y.toFloat(),
                860f to FootballConstants.CENTER_Y.toFloat(),
                500f to FootballConstants.CENTER_Y.toFloat() - if (botTeam == FootballTeam.BOTTOM_ONE) 180f else -180f
            )
            for (idx in capIndices) {
                val cap = world.caps.getOrNull(idx) ?: continue
                for ((ctx, cty) in clearTargets) {
                    val gb = computeGhostBallVector(
                        capX = cap.x,
                        capY = cap.y,
                        ballX = bx,
                        ballY = by,
                        targetX = ctx,
                        targetY = cty,
                        contactDist = contactDist
                    ) ?: continue
                    val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(
                        gb.first * FootballConstants.MAX_SHOT_SPEED,
                        gb.second * FootballConstants.MAX_SHOT_SPEED
                    )
                    if (FootballPhysicsEngine.isValidShotMagnitude(qx, qy)) {
                        candidates.add(Triple(idx, qx, qy))
                    }
                }
            }
        }

        // 4. Fallback direct-to-ball shots so there is always a valid candidate
        for (idx in capIndices) {
            val cap = world.caps.getOrNull(idx) ?: continue
            val dx = bx - cap.x
            val dy = by - cap.y
            val d = hypot(dx, dy)
            if (d > 1f) {
                val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(
                    (dx / d) * FootballConstants.MAX_SHOT_SPEED * (if (isKickoffTurn) 0.55f else 0.85f),
                    (dy / d) * FootballConstants.MAX_SHOT_SPEED * (if (isKickoffTurn) 0.55f else 0.85f)
                )
                if (FootballPhysicsEngine.isValidShotMagnitude(qx, qy)) {
                    candidates.add(Triple(idx, qx, qy))
                }
            }
        }

        // Evaluate candidates with headless physics rollouts
        val scored = ArrayList<FootballBotShot>(candidates.size)
        val maxTicks = if (difficulty == BotDifficulty.HARD) 290 else 210

        for ((idx, qx, qy) in candidates) {
            if (scored.isNotEmpty() && System.nanoTime() >= deadlineNs) break
            val sim = FootballPhysicsEngine.simulateShotFast(
                initialWorld = world,
                capIndex = idx,
                quantizedVx = qx,
                quantizedVy = qy,
                shooterTeam = botTeam,
                isKickoffTurn = isKickoffTurn,
                maxTicks = maxTicks
            )
            val s = evaluateResult(sim, botTeam, isKickoffTurn)
            scored.add(FootballBotShot(idx, qx, qy, s))
            // Early exit on guaranteed legal goal for instant response!
            if (s >= 90_000.0 && difficulty != BotDifficulty.EASY) {
                break
            }
        }

        if (scored.isEmpty()) {
            val fallbackCap = capIndices.first()
            val dirY = if (botTeam == FootballTeam.BOTTOM_ONE) -1f else 1f
            val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(320f, dirY * 600f)
            return FootballBotShot(fallbackCap, qx, qy, 0.0)
        }

        val sorted = scored.sortedByDescending { it.estimatedScore }
        val legalSorted = sorted.filter { it.estimatedScore > -20_000.0 }.ifEmpty { sorted }

        val chosen = when (difficulty) {
            BotDifficulty.EASY -> {
                val pickPool = legalSorted.take(3)
                val base = pickPool[rng.nextInt(pickPool.size)]
                applySafeJitter(
                    world = world,
                    base = base,
                    botTeam = botTeam,
                    isKickoffTurn = isKickoffTurn,
                    maxAngleDeg = 14.0,
                    powerJitter = 0.16,
                    rng = rng
                )
            }
            BotDifficulty.MEDIUM -> {
                val pickPool = if (legalSorted.first().estimatedScore >= 90_000.0) {
                    legalSorted.take(1)
                } else {
                    legalSorted.take(2)
                }
                val base = pickPool[rng.nextInt(pickPool.size)]
                applySafeJitter(
                    world = world,
                    base = base,
                    botTeam = botTeam,
                    isKickoffTurn = isKickoffTurn,
                    maxAngleDeg = 5.0,
                    powerJitter = 0.06,
                    rng = rng
                )
            }
            BotDifficulty.HARD -> legalSorted.first()
        }

        // Final strict safety guard: never accidentally trigger a direct kickoff foul in Easy/Medium jitter
        if (isKickoffTurn) {
            val check = FootballPhysicsEngine.simulateShotFast(
                initialWorld = world,
                capIndex = chosen.capIndex,
                quantizedVx = chosen.quantizedVx,
                quantizedVy = chosen.quantizedVy,
                shooterTeam = botTeam,
                isKickoffTurn = true
            )
            if (check.isKickoffFoul) {
                val safeAlt = legalSorted.firstOrNull { cand ->
                    !FootballPhysicsEngine.simulateShotFast(
                        world, cand.capIndex, cand.quantizedVx, cand.quantizedVy, botTeam, isKickoffTurn = true
                    ).isKickoffFoul
                }
                if (safeAlt != null) return safeAlt
                // Absolute safe kickoff tap sideways away from direct goal line
                val dirX = if (rng.nextBoolean()) 1f else -1f
                val dirY = if (botTeam == FootballTeam.BOTTOM_ONE) -0.45f else 0.45f
                val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(dirX * 520f, dirY * 520f)
                return FootballBotShot(chosen.capIndex, qx, qy, 0.0)
            }
        }

        return chosen
    }

    private fun computeGhostBallVector(
        capX: Float,
        capY: Float,
        ballX: Float,
        ballY: Float,
        targetX: Float,
        targetY: Float,
        contactDist: Float
    ): Pair<Float, Float>? {
        val tdx = targetX - ballX
        val tdy = targetY - ballY
        val tLen = hypot(tdx, tdy)
        if (tLen < 1f) return null
        val gtx = tdx / tLen
        val gty = tdy / tLen
        // Ghost-ball impact center sits behind the ball opposite to desired ball direction
        val ghostX = ballX - gtx * contactDist
        val ghostY = ballY - gty * contactDist
        val sx = ghostX - capX
        val sy = ghostY - capY
        val sLen = hypot(sx, sy)
        if (sLen < 2f) return null
        val dirX = sx / sLen
        val dirY = sy / sLen
        // Reject impossible back-side hits where cap would drive the ball backward
        val dot = dirX * gtx + dirY * gty
        if (dot < 0.20f) return null
        return dirX to dirY
    }

    private fun evaluateResult(
        sim: FootballSimulationResult,
        botTeam: FootballTeam,
        isKickoffTurn: Boolean
    ): Double {
        if (sim.isKickoffFoul) return -60_000.0
        val opponent = botTeam.opponent()
        if (sim.goalScoredBy == botTeam) return 100_000.0 - sim.ticksElapsed
        if (sim.goalScoredBy == opponent) return -120_000.0

        val b = sim.finalWorld.ball
        val bx = b.x
        val by = b.y

        // Progress toward opponent goal (0.0 at own goal -> 1520.0 at opponent goal)
        val progress = if (botTeam == FootballTeam.BOTTOM_ONE) {
            (FootballConstants.PITCH_HEIGHT - by).toDouble()
        } else {
            by.toDouble()
        }
        var score = progress * 1.4

        // Bonus for centering the ball when in attacking half
        val distFromCenterX = abs(bx - FootballConstants.CENTER_X).toDouble()
        if (progress > FootballConstants.HALF_HEIGHT) {
            score += (350.0 - distFromCenterX).coerceAtLeast(0.0) * 0.45
        }

        // Kickoff setup bonus: push ball wide onto opponent flank, stay safe
        if (isKickoffTurn && progress > FootballConstants.HALF_HEIGHT + 90.0) {
            score += 260.0
        }

        // Danger penalty: never leave ball directly centered right in front of own goal
        val ownGoalY = if (botTeam == FootballTeam.BOTTOM_ONE) FootballConstants.PITCH_HEIGHT.toFloat() else 0f
        if (abs(by - ownGoalY) < 280f && distFromCenterX < 200.0) {
            score -= 650.0
        }

        // Positional shielding bonus: reward caps resting between ball and own goal
        val myCaps = sim.finalWorld.capsOfTeam(botTeam)
        var shieldCount = 0
        for (c in myCaps) {
            val isBehindBall = if (botTeam == FootballTeam.BOTTOM_ONE) {
                c.y > by + 20f
            } else {
                c.y < by - 20f
            }
            if (isBehindBall && abs(c.x - bx) < 210f) {
                shieldCount++
            }
        }
        score += shieldCount * 95.0

        return score
    }

    private fun applySafeJitter(
        world: FootballPhysicsWorld,
        base: FootballBotShot,
        botTeam: FootballTeam,
        isKickoffTurn: Boolean,
        maxAngleDeg: Double,
        powerJitter: Double,
        rng: Random
    ): FootballBotShot {
        val baseAngle = atan2(base.quantizedVy.toDouble(), base.quantizedVx.toDouble())
        val baseMag = hypot(base.quantizedVx.toDouble(), base.quantizedVy.toDouble())
        val deltaRad = Math.toRadians((rng.nextDouble() * 2.0 - 1.0) * maxAngleDeg)
        val powerScale = (1.0 + (rng.nextDouble() * 2.0 - 1.0) * powerJitter).coerceIn(0.45, 1.0)
        val targetAngle = baseAngle + deltaRad
        val targetMag = (baseMag * powerScale).coerceIn(
            FootballConstants.MIN_SHOT_QUANT.toDouble() + 50.0,
            FootballConstants.MAX_SHOT_QUANT.toDouble()
        )
        val (qx, qy) = FootballPhysicsEngine.clampQuantizedVector(
            (cos(targetAngle) * targetMag).toInt(),
            (sin(targetAngle) * targetMag).toInt()
        )
        if (!FootballPhysicsEngine.isValidShotMagnitude(qx, qy)) return base
        val sim = FootballPhysicsEngine.simulateShotFast(world, base.capIndex, qx, qy, botTeam, isKickoffTurn)
        if (sim.isKickoffFoul || sim.goalScoredBy == botTeam.opponent()) return base
        return FootballBotShot(base.capIndex, qx, qy, base.estimatedScore)
    }
}
