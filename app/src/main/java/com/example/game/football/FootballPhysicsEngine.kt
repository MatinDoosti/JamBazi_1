package com.example.game.football

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * موتور فیزیک دوبعدی ۱۰۰٪ قطعی (Deterministic Fixed-Point) بازی «فوتبال انگشتی».
 *
 * تمام محاسبات برخورد دایره-دایره، دیوارها، گوشه‌های پخ‌دار، تیرک‌های دروازه و اصطکاک
 * با اعداد صحیح ۶۴ بیتی (`Long`, مقیاس `FP_SCALE = 1000`) و جذر صحیح دقیق (`isqrt`) انجام می‌شوند
 * تا روی تمام گوشی‌ها، پردازنده‌ها و نسخه‌های Android/JVM خروجی دقیقاً بیت‌به‌بیت یکسان باشد!
 */
object FootballPhysicsEngine {

    private val FP = FootballConstants.FP_SCALE
    private val PITCH_W = FootballConstants.PITCH_WIDTH * FP
    private val PITCH_H = FootballConstants.PITCH_HEIGHT * FP
    private val GOAL_LEFT = FootballConstants.GOAL_LEFT * FP
    private val GOAL_RIGHT = FootballConstants.GOAL_RIGHT * FP
    private val GOAL_DEPTH = FootballConstants.GOAL_DEPTH * FP
    private val TOP_LINE = FootballConstants.TOP_GOAL_LINE * FP
    private val BOTTOM_LINE = FootballConstants.BOTTOM_GOAL_LINE * FP
    private val CORNER_BEVEL = FootballConstants.CORNER_BEVEL * FP
    private val POST_R = FootballConstants.GOALPOST_RADIUS * FP
    private val CAP_R = FootballConstants.CAP_RADIUS * FP
    private val BALL_R = FootballConstants.BALL_RADIUS * FP

    // Restitution coefficients in permille (0..1000)
    private const val E_CAP_CAP = 820L
    private const val E_CAP_BALL = 910L
    private const val E_WALL_BALL = 840L
    private const val E_WALL_CAP = 720L
    private const val E_POST = 880L
    private const val E_NET = 260L

    // Per-tick (60 Hz) damping multipliers (permille) & linear drag (logical units/sec per tick)
    private const val GRASS_CAP_DAMP = 968L
    private const val GRASS_BALL_DAMP = 984L
    private const val GRASS_CAP_DRAG_FP = 2_600L   // 2.6 u/s/tick
    private const val GRASS_BALL_DRAG_FP = 1_800L  // 1.8 u/s/tick

    private const val ICE_CAP_DAMP = 986L
    private const val ICE_BALL_DAMP = 992L
    private const val ICE_CAP_DRAG_FP = 1_100L     // 1.1 u/s/tick
    private const val ICE_BALL_DRAG_FP = 700L      // 0.7 u/s/tick

    private const val SQRT2_PERMILLE = 1414L

    /**
     * چهار تیرک استوانه‌ای در گوشه‌های دروازه بالا و پایین.
     */
    val goalpostsLogical: List<Pair<Float, Float>> = listOf(
        FootballConstants.GOAL_LEFT.toFloat() to FootballConstants.TOP_GOAL_LINE.toFloat(),
        FootballConstants.GOAL_RIGHT.toFloat() to FootballConstants.TOP_GOAL_LINE.toFloat(),
        FootballConstants.GOAL_LEFT.toFloat() to FootballConstants.BOTTOM_GOAL_LINE.toFloat(),
        FootballConstants.GOAL_RIGHT.toFloat() to FootballConstants.BOTTOM_GOAL_LINE.toFloat()
    )

    private val goalpostsFp: LongArray = longArrayOf(
        GOAL_LEFT, TOP_LINE,
        GOAL_RIGHT, TOP_LINE,
        GOAL_LEFT, BOTTOM_LINE,
        GOAL_RIGHT, BOTTOM_LINE
    )

    /**
     * ایجاد چیدمان شروع (Kickoff) متقارن بر اساس گونه و آرایش هر تیم.
     */
    fun createKickoffWorld(config: FootballRulesConfig): FootballPhysicsWorld {
        val count = config.variant.capsPerTeam
        val p1Coords = formationCoordsForBottom(config.playerOneFormation, count)
        val p2Coords = formationCoordsForBottom(config.playerTwoFormation, count)
            .map { (x, y) -> x to (FootballConstants.PITCH_HEIGHT - y) }

        val caps = ArrayList<FootballBodyState>(count * 2)
        for (i in 0 until count) {
            val (x, y) = p1Coords[i]
            caps.add(
                FootballBodyState(
                    id = i,
                    team = FootballTeam.BOTTOM_ONE,
                    jerseyNumber = i + 1,
                    xFp = x * FP,
                    yFp = y * FP,
                    radiusFp = CAP_R,
                    mass = FootballConstants.CAP_MASS
                )
            )
        }
        for (i in 0 until count) {
            val (x, y) = p2Coords[i]
            caps.add(
                FootballBodyState(
                    id = count + i,
                    team = FootballTeam.TOP_TWO,
                    jerseyNumber = i + 1,
                    xFp = x * FP,
                    yFp = y * FP,
                    radiusFp = CAP_R,
                    mass = FootballConstants.CAP_MASS
                )
            )
        }
        val ball = FootballBodyState(
            id = 99,
            team = null,
            jerseyNumber = 0,
            xFp = FootballConstants.CENTER_X * FP,
            yFp = FootballConstants.CENTER_Y * FP,
            radiusFp = BALL_R,
            mass = FootballConstants.BALL_MASS
        )
        return FootballPhysicsWorld(
            caps = caps,
            ball = ball,
            isIcePitch = config.variant.isIcePitch
        )
    }

    /**
     * مختصات منطقی آرایش‌های ۴ و ۵ نفره برای تیم پایین (در حال حمله به سمت بالا).
     */
    fun formationCoordsForBottom(formation: FootballFormation, count: Int): List<Pair<Int, Int>> {
        return if (count >= 5) {
            when (formation) {
                FootballFormation.BALANCED -> listOf(
                    500 to 1420,
                    300 to 1275,
                    700 to 1275,
                    255 to 985,
                    745 to 985
                )
                FootballFormation.ATTACK -> listOf(
                    500 to 1420,
                    500 to 1225,
                    225 to 970,
                    500 to 915,
                    775 to 970
                )
                FootballFormation.DEFENSE -> listOf(
                    335 to 1395,
                    665 to 1395,
                    225 to 1170,
                    775 to 1170,
                    500 to 965
                )
            }
        } else {
            when (formation) {
                FootballFormation.BALANCED -> listOf(
                    500 to 1410,
                    245 to 1180,
                    755 to 1180,
                    500 to 960
                )
                FootballFormation.ATTACK -> listOf(
                    500 to 1415,
                    500 to 1190,
                    290 to 945,
                    710 to 945
                )
                FootballFormation.DEFENSE -> listOf(
                    335 to 1385,
                    665 to 1385,
                    500 to 1140,
                    500 to 955
                )
            }
        }
    }

    /**
     * تبدیل بردار کشش/پرتاب به ضربه کوانتیزه‌شده قطعی برای ارسال روی LAN و شبیه‌سازی یکسان.
     */
    fun quantizeVelocity(vxLogical: Float, vyLogical: Float): Pair<Int, Int> {
        val speed = hypot(vxLogical, vyLogical)
        if (speed <= 0f) return 0 to 0
        val clampedSpeed = speed.coerceAtMost(FootballConstants.MAX_SHOT_SPEED.toFloat())
        val scale = clampedSpeed / speed
        val qx = (vxLogical * scale * FootballConstants.SHOT_QUANT_SCALE).roundToInt()
        val qy = (vyLogical * scale * FootballConstants.SHOT_QUANT_SCALE).roundToInt()
        return clampQuantizedVector(qx, qy)
    }

    fun clampQuantizedVector(qx: Int, qy: Int): Pair<Int, Int> {
        val maxQ = FootballConstants.MAX_SHOT_QUANT.toLong()
        val magSq = qx.toLong() * qx.toLong() + qy.toLong() * qy.toLong()
        if (magSq <= maxQ * maxQ) return qx to qy
        val mag = isqrt(magSq).coerceAtLeast(1L)
        val cx = ((qx.toLong() * maxQ) / mag).toInt()
        val cy = ((qy.toLong() * maxQ) / mag).toInt()
        return cx to cy
    }

    fun isValidShotMagnitude(qx: Int, qy: Int): Boolean {
        val magSq = qx.toLong() * qx.toLong() + qy.toLong() * qy.toLong()
        val minQ = FootballConstants.MIN_SHOT_QUANT.toLong()
        val maxQ = (FootballConstants.MAX_SHOT_QUANT + 4L) // tiny rounding guard
        return magSq in (minQ * minQ)..(maxQ * maxQ)
    }

    /**
     * اعمال ضربه اولیه روی مهره انتخاب‌شده.
     */
    fun applyShotImpulse(
        world: FootballPhysicsWorld,
        capIndex: Int,
        quantizedVx: Int,
        quantizedVy: Int
    ): FootballPhysicsWorld {
        val (cx, cy) = clampQuantizedVector(quantizedVx, quantizedVy)
        val vxFp = cx.toLong() * FootballConstants.FP_PER_SHOT_QUANT
        val vyFp = cy.toLong() * FootballConstants.FP_PER_SHOT_QUANT
        val updatedCaps = world.caps.mapIndexed { idx, body ->
            if (idx == capIndex) body.copy(vxFp = vxFp, vyFp = vyFp) else body
        }
        return world.copy(caps = updatedCaps)
    }

    /**
     * پیشبرد دقیقاً یک تیک ۶۰ هرتز (با ۳ زیرگام برخورد قطعی).
     */
    private class DeflectionTracker(
        var hitOpponentCap: Boolean = false,
        var hitWall: Boolean = false
    )

    fun stepTick(
        world: FootballPhysicsWorld,
        recordCollisions: Boolean = true
    ): FootballSimStepResult = stepTickInternal(world, recordCollisions, shooterTeam = null, tracker = null)

    private fun stepTickInternal(
        world: FootballPhysicsWorld,
        recordCollisions: Boolean,
        shooterTeam: FootballTeam?,
        tracker: DeflectionTracker?
    ): FootballSimStepResult {
        val nCaps = world.caps.size
        val nBodies = nCaps + 1 // last slot is ball
        val ballIdx = nCaps

        val x = LongArray(nBodies)
        val y = LongArray(nBodies)
        val vx = LongArray(nBodies)
        val vy = LongArray(nBodies)
        val r = LongArray(nBodies)
        val m = LongArray(nBodies)
        var ballSpin = world.ball.spinMillirad

        for (i in 0 until nCaps) {
            val c = world.caps[i]
            x[i] = c.xFp
            y[i] = c.yFp
            vx[i] = c.vxFp
            vy[i] = c.vyFp
            r[i] = c.radiusFp
            m[i] = c.mass
        }
        val b = world.ball
        x[ballIdx] = b.xFp
        y[ballIdx] = b.yFp
        vx[ballIdx] = b.vxFp
        vy[ballIdx] = b.vyFp
        r[ballIdx] = b.radiusFp
        m[ballIdx] = b.mass

        val events = if (recordCollisions) ArrayList<FootballCollisionEvent>(4) else null
        var goalBy: FootballTeam? = null
        val subDivisor = (FootballConstants.FIXED_DT_HZ * FootballConstants.SUB_STEPS_PER_TICK).toLong() // 180

        for (sub in 0 until FootballConstants.SUB_STEPS_PER_TICK) {
            // 1. Integrate positions
            for (i in 0 until nBodies) {
                x[i] += vx[i] / subDivisor
                y[i] += vy[i] / subDivisor
            }

            // 2. Circle-circle collisions (deterministic index order)
            for (i in 0 until nBodies) {
                for (j in i + 1 until nBodies) {
                    val impactIntensity = resolveCirclePair(i, j, x, y, vx, vy, r, m, ballIdx)
                    if (impactIntensity >= 0f && j == ballIdx && tracker != null && shooterTeam != null) {
                        if (world.caps[i].team != shooterTeam) {
                            tracker.hitOpponentCap = true
                        }
                    }
                    if (impactIntensity >= 0f && events != null && impactIntensity > 0.06f) {
                        val isBallPair = (j == ballIdx)
                        val midX = ((x[i] + x[j]) / 2L).toFloat() / FP
                        val midY = ((y[i] + y[j]) / 2L).toFloat() / FP
                        events.add(
                            FootballCollisionEvent(
                                kind = if (isBallPair) FootballCollisionKind.CAP_BALL else FootballCollisionKind.CAP_CAP,
                                x = midX,
                                y = midY,
                                intensity = impactIntensity
                            )
                        )
                    }
                }
            }

            // 3. Goalpost bumper collisions (static infinite-mass circles)
            for (i in 0 until nBodies) {
                var p = 0
                while (p < goalpostsFp.size) {
                    val px = goalpostsFp[p]
                    val py = goalpostsFp[p + 1]
                    val impact = resolveStaticPost(i, px, py, x, y, vx, vy, r)
                    if (impact >= 0f && events != null && impact > 0.08f) {
                        events.add(
                            FootballCollisionEvent(
                                kind = FootballCollisionKind.GOALPOST_CLANG,
                                x = px.toFloat() / FP,
                                y = py.toFloat() / FP,
                                intensity = impact
                            )
                        )
                    }
                    p += 2
                }
            }

            // 4. Pitch walls, corner bevels & goal pocket nets
            for (i in 0 until nBodies) {
                val isBall = (i == ballIdx)
                val wallHit = resolveWallsAndCorners(i, isBall, x, y, vx, vy, r)
                if (isBall && wallHit != null && tracker != null && wallHit.kind == FootballCollisionKind.WALL_BOUNCE) {
                    tracker.hitWall = true
                }
                if (wallHit != null && events != null && wallHit.intensity > 0.08f) {
                    events.add(wallHit)
                }
            }

            // 5. Clamp max body speed to prevent tunneling
            for (i in 0 until nBodies) {
                val spdSq = vx[i] * vx[i] + vy[i] * vy[i]
                val maxS = FootballConstants.MAX_BODY_SPEED
                if (spdSq > maxS * maxS) {
                    val spd = isqrt(spdSq).coerceAtLeast(1L)
                    vx[i] = (vx[i] * maxS) / spd
                    vy[i] = (vy[i] * maxS) / spd
                }
            }

            // 6. Full-ball-over-the-goal-line check
            if (goalBy == null) {
                val bx = x[ballIdx]
                val by = y[ballIdx]
                val br = r[ballIdx]
                if (bx >= GOAL_LEFT && bx <= GOAL_RIGHT) {
                    if (by + br < TOP_LINE) {
                        goalBy = FootballTeam.BOTTOM_ONE
                    } else if (by - br > BOTTOM_LINE) {
                        goalBy = FootballTeam.TOP_TWO
                    }
                }
            }
        }

        // 7. Apply tick-level friction damping & clean sleep snap
        val capDamp = if (world.isIcePitch) ICE_CAP_DAMP else GRASS_CAP_DAMP
        val ballDamp = if (world.isIcePitch) ICE_BALL_DAMP else GRASS_BALL_DAMP
        val capDrag = if (world.isIcePitch) ICE_CAP_DRAG_FP else GRASS_CAP_DRAG_FP
        val ballDrag = if (world.isIcePitch) ICE_BALL_DRAG_FP else GRASS_BALL_DRAG_FP
        val sleepSq = FootballConstants.SLEEP_SPEED_FP * FootballConstants.SLEEP_SPEED_FP

        for (i in 0 until nBodies) {
            val isBall = (i == ballIdx)
            val damp = if (isBall) ballDamp else capDamp
            val drag = if (isBall) ballDrag else capDrag
            var nvx = (vx[i] * damp) / 1000L
            var nvy = (vy[i] * damp) / 1000L
            val spdSq = nvx * nvx + nvy * nvy
            if (spdSq <= sleepSq) {
                nvx = 0L
                nvy = 0L
            } else {
                val spd = isqrt(spdSq)
                val reduced = (spd - drag).coerceAtLeast(0L)
                if (reduced * reduced <= sleepSq) {
                    nvx = 0L
                    nvy = 0L
                } else {
                    nvx = (nvx * reduced) / spd
                    nvy = (nvy * reduced) / spd
                }
            }
            vx[i] = nvx
            vy[i] = nvy
        }

        // Deterministic ball rotation visual angle proportional to speed & movement direction
        val ballSpeed = isqrt(vx[ballIdx] * vx[ballIdx] + vy[ballIdx] * vy[ballIdx])
        if (ballSpeed > 0L) {
            val sign = if (vx[ballIdx] >= 0L) 1L else -1L
            ballSpin += (sign * ballSpeed) / (FootballConstants.BALL_RADIUS * 60L * 8L)
            if (ballSpin > 6283L) ballSpin -= 6283L
            if (ballSpin < -6283L) ballSpin += 6283L
        }

        val newCaps = List(nCaps) { i ->
            world.caps[i].copy(
                xFp = x[i],
                yFp = y[i],
                vxFp = vx[i],
                vyFp = vy[i]
            )
        }
        val newBall = world.ball.copy(
            xFp = x[ballIdx],
            yFp = y[ballIdx],
            vxFp = vx[ballIdx],
            vyFp = vy[ballIdx],
            spinMillirad = ballSpin
        )
        val nextWorld = world.copy(caps = newCaps, ball = newBall)
        return FootballSimStepResult(
            world = nextWorld,
            goalScoredBy = goalBy,
            collisions = events ?: emptyList(),
            allStopped = nextWorld.allStopped()
        )
    }

    /**
     * شبیه‌سازی کامل و قطعی یک ضربه از آغاز تا توقف کامل (یا تشخیص گل / خطای ضربه شروع).
     * دقیقاً همان تابعی است که هم ماشین وضعیت، هم هوش مصنوعی و هم آزمون‌های قطعیت از آن استفاده می‌کنند!
     */
    fun simulateShot(
        initialWorld: FootballPhysicsWorld,
        capIndex: Int,
        quantizedVx: Int,
        quantizedVy: Int,
        shooterTeam: FootballTeam,
        isKickoffTurn: Boolean,
        recordFlags: Boolean = true
    ): FootballSimulationResult {
        var world = applyShotImpulse(initialWorld, capIndex, quantizedVx, quantizedVy)
        var goalBy: FootballTeam? = null
        var goalOnTick: Int? = null
        var hitPost = false
        var hitWall = false
        var capTouchedBall = false
        var ticks = 0

        val tracker = if (isKickoffTurn) DeflectionTracker() else null

        while (ticks < FootballConstants.MAX_SIM_TICKS) {
            ticks++
            val res = stepTickInternal(world, recordCollisions = recordFlags, shooterTeam = shooterTeam, tracker = tracker)
            world = res.world
            if (recordFlags) {
                for (ev in res.collisions) {
                    when (ev.kind) {
                        FootballCollisionKind.GOALPOST_CLANG -> hitPost = true
                        FootballCollisionKind.WALL_BOUNCE -> hitWall = true
                        FootballCollisionKind.CAP_BALL -> capTouchedBall = true
                        else -> Unit
                    }
                }
            }
            if (goalBy == null && res.goalScoredBy != null) {
                goalBy = res.goalScoredBy
                goalOnTick = ticks
                // Coast briefly into the net so final settled ball visibly rests inside the pocket
                var coast = 0
                while (coast < FootballConstants.POST_GOAL_COAST_TICKS && !world.allStopped()) {
                    coast++
                    ticks++
                    world = stepTick(world, recordCollisions = false).world
                }
                break
            }
            if (res.allStopped) {
                break
            }
        }

        // Force exact zero velocities at settlement guard so both peers end identically
        val settledWorld = freezeAllBodies(world)

        val deflected = tracker != null && (tracker.hitOpponentCap || tracker.hitWall)
        val isKickoffFoul = isKickoffTurn && goalBy == shooterTeam && !deflected
        val outcome = when {
            isKickoffFoul -> FootballShotOutcome.KICKOFF_FOUL
            goalBy == FootballTeam.BOTTOM_ONE -> FootballShotOutcome.GOAL_P1
            goalBy == FootballTeam.TOP_TWO -> FootballShotOutcome.GOAL_P2
            else -> FootballShotOutcome.NORMAL_STOP
        }

        return FootballSimulationResult(
            finalWorld = settledWorld,
            outcome = outcome,
            goalScoredBy = if (isKickoffFoul) null else goalBy,
            isKickoffFoul = isKickoffFoul,
            ticksElapsed = ticks,
            goalOnTick = goalOnTick,
            hitGoalpost = hitPost,
            hitWall = hitWall,
            capTouchedBall = capTouchedBall
        )
    }

    /**
     * نسخه سریع ویژه هوش مصنوعی برای ارزیابی تعداد زیاد ضربه در < ۴۵۰ میلی‌ثانیه.
     */
    fun simulateShotFast(
        initialWorld: FootballPhysicsWorld,
        capIndex: Int,
        quantizedVx: Int,
        quantizedVy: Int,
        shooterTeam: FootballTeam,
        isKickoffTurn: Boolean,
        maxTicks: Int = 260
    ): FootballSimulationResult {
        var world = applyShotImpulse(initialWorld, capIndex, quantizedVx, quantizedVy)
        var goalBy: FootballTeam? = null
        var goalOnTick: Int? = null
        var ticks = 0
        val tracker = if (isKickoffTurn) DeflectionTracker() else null
        while (ticks < maxTicks) {
            ticks++
            val res = stepTickInternal(world, recordCollisions = false, shooterTeam = shooterTeam, tracker = tracker)
            world = res.world
            if (res.goalScoredBy != null) {
                goalBy = res.goalScoredBy
                goalOnTick = ticks
                break
            }
            if (res.allStopped) break
        }
        val deflected = tracker != null && (tracker.hitOpponentCap || tracker.hitWall)
        val isKickoffFoul = isKickoffTurn && goalBy == shooterTeam && !deflected
        val outcome = when {
            isKickoffFoul -> FootballShotOutcome.KICKOFF_FOUL
            goalBy == FootballTeam.BOTTOM_ONE -> FootballShotOutcome.GOAL_P1
            goalBy == FootballTeam.TOP_TWO -> FootballShotOutcome.GOAL_P2
            else -> FootballShotOutcome.NORMAL_STOP
        }
        return FootballSimulationResult(
            finalWorld = freezeAllBodies(world),
            outcome = outcome,
            goalScoredBy = if (isKickoffFoul) null else goalBy,
            isKickoffFoul = isKickoffFoul,
            ticksElapsed = ticks,
            goalOnTick = goalOnTick,
            hitGoalpost = false,
            hitWall = false,
            capTouchedBall = false
        )
    }

    private fun freezeAllBodies(world: FootballPhysicsWorld): FootballPhysicsWorld =
        world.copy(
            caps = world.caps.map { if (it.vxFp == 0L && it.vyFp == 0L) it else it.copy(vxFp = 0L, vyFp = 0L) },
            ball = if (world.ball.vxFp == 0L && world.ball.vyFp == 0L) world.ball else world.ball.copy(vxFp = 0L, vyFp = 0L)
        )

    private fun resolveCirclePair(
        i: Int,
        j: Int,
        x: LongArray,
        y: LongArray,
        vx: LongArray,
        vy: LongArray,
        r: LongArray,
        m: LongArray,
        ballIdx: Int
    ): Float {
        var dx = x[j] - x[i]
        var dy = y[j] - y[i]
        val minDist = r[i] + r[j]
        val distSq = dx * dx + dy * dy
        if (distSq >= minDist * minDist) return -1f

        val dist = if (distSq == 0L) {
            dx = 0L
            dy = -FP
            FP
        } else {
            isqrt(distSq).coerceAtLeast(1L)
        }

        // Mass-weighted positional separation
        val overlap = minDist - dist
        val mI = m[i]
        val mJ = m[j]
        val mSum = mI + mJ
        val sepI = (overlap * mJ) / mSum
        val sepJ = overlap - sepI
        x[i] -= (dx * sepI) / dist
        y[i] -= (dy * sepI) / dist
        x[j] += (dx * sepJ) / dist
        y[j] += (dy * sepJ) / dist

        // Relative velocity along contact normal
        val rvx = vx[j] - vx[i]
        val rvy = vy[j] - vy[i]
        val velAlongNormal = (rvx * dx + rvy * dy) / dist
        if (velAlongNormal >= 0L) return -1f

        val e = if (j == ballIdx || i == ballIdx) E_CAP_BALL else E_CAP_CAP
        val dvI = ((1000L + e) * velAlongNormal * mJ) / (1000L * mSum)
        val dvJ = -((1000L + e) * velAlongNormal * mI) / (1000L * mSum)
        vx[i] += (dvI * dx) / dist
        vy[i] += (dvI * dy) / dist
        vx[j] += (dvJ * dx) / dist
        vy[j] += (dvJ * dy) / dist

        val absVn = abs(velAlongNormal).toFloat() / FP
        return (absVn / 950f).coerceIn(0f, 1f)
    }

    private fun resolveStaticPost(
        i: Int,
        px: Long,
        py: Long,
        x: LongArray,
        y: LongArray,
        vx: LongArray,
        vy: LongArray,
        r: LongArray
    ): Float {
        var dx = px - x[i]
        var dy = py - y[i]
        val minDist = r[i] + POST_R
        val distSq = dx * dx + dy * dy
        if (distSq >= minDist * minDist) return -1f

        val dist = if (distSq == 0L) {
            dx = 0L
            dy = -FP
            FP
        } else {
            isqrt(distSq).coerceAtLeast(1L)
        }

        val overlap = minDist - dist
        x[i] -= (dx * overlap) / dist
        y[i] -= (dy * overlap) / dist

        val velAlongNormal = ((-vx[i]) * dx + (-vy[i]) * dy) / dist
        if (velAlongNormal >= 0L) return -1f

        val dv = ((1000L + E_POST) * velAlongNormal) / 1000L
        vx[i] += (dv * dx) / dist
        vy[i] += (dv * dy) / dist

        val absVn = abs(velAlongNormal).toFloat() / FP
        return (absVn / 900f).coerceIn(0f, 1f)
    }

    private fun resolveWallsAndCorners(
        i: Int,
        isBall: Boolean,
        x: LongArray,
        y: LongArray,
        vx: LongArray,
        vy: LongArray,
        r: LongArray
    ): FootballCollisionEvent? {
        val rad = r[i]
        val wallE = if (isBall) E_WALL_BALL else E_WALL_CAP
        var hitIntensity = -1f
        var hitKind = FootballCollisionKind.WALL_BOUNCE
        var hitX = x[i]
        var hitY = y[i]

        val inTopGoalPocket = y[i] < TOP_LINE
        val inBottomGoalPocket = y[i] > BOTTOM_LINE
        val insideGoalMouthX = x[i] > GOAL_LEFT + (rad / 4L) && x[i] < GOAL_RIGHT - (rad / 4L)

        // Side walls
        if (inTopGoalPocket || inBottomGoalPocket) {
            // Goal pocket side nets
            val netLeft = GOAL_LEFT + rad
            val netRight = GOAL_RIGHT - rad
            if (x[i] < netLeft) {
                x[i] = netLeft
                if (vx[i] < 0L) {
                    val s = abs(vx[i])
                    vx[i] = (s * E_NET) / 1000L
                    hitIntensity = maxOf(hitIntensity, (s.toFloat() / FP / 800f).coerceIn(0f, 1f))
                    hitKind = FootballCollisionKind.NET_ABSORB
                    hitX = GOAL_LEFT
                    hitY = y[i]
                }
            } else if (x[i] > netRight) {
                x[i] = netRight
                if (vx[i] > 0L) {
                    val s = abs(vx[i])
                    vx[i] = -(s * E_NET) / 1000L
                    hitIntensity = maxOf(hitIntensity, (s.toFloat() / FP / 800f).coerceIn(0f, 1f))
                    hitKind = FootballCollisionKind.NET_ABSORB
                    hitX = GOAL_RIGHT
                    hitY = y[i]
                }
            }
            // Goal back net walls
            val topBackNet = -GOAL_DEPTH + rad
            val botBackNet = PITCH_H + GOAL_DEPTH - rad
            if (y[i] < topBackNet) {
                y[i] = topBackNet
                if (vy[i] < 0L) {
                    val s = abs(vy[i])
                    vy[i] = (s * E_NET) / 1000L
                    vx[i] = (vx[i] * 700L) / 1000L
                    hitIntensity = maxOf(hitIntensity, (s.toFloat() / FP / 800f).coerceIn(0f, 1f))
                    hitKind = FootballCollisionKind.NET_ABSORB
                    hitX = x[i]
                    hitY = -GOAL_DEPTH
                }
            } else if (y[i] > botBackNet) {
                y[i] = botBackNet
                if (vy[i] > 0L) {
                    val s = abs(vy[i])
                    vy[i] = -(s * E_NET) / 1000L
                    vx[i] = (vx[i] * 700L) / 1000L
                    hitIntensity = maxOf(hitIntensity, (s.toFloat() / FP / 800f).coerceIn(0f, 1f))
                    hitKind = FootballCollisionKind.NET_ABSORB
                    hitX = x[i]
                    hitY = PITCH_H + GOAL_DEPTH
                }
            }
        } else {
            // Normal left/right sidelines
            if (x[i] < rad) {
                x[i] = rad
                if (vx[i] < 0L) {
                    val s = abs(vx[i])
                    vx[i] = (s * wallE) / 1000L
                    hitIntensity = maxOf(hitIntensity, (s.toFloat() / FP / 900f).coerceIn(0f, 1f))
                    hitX = 0L
                    hitY = y[i]
                }
            } else if (x[i] > PITCH_W - rad) {
                x[i] = PITCH_W - rad
                if (vx[i] > 0L) {
                    val s = abs(vx[i])
                    vx[i] = -(s * wallE) / 1000L
                    hitIntensity = maxOf(hitIntensity, (s.toFloat() / FP / 900f).coerceIn(0f, 1f))
                    hitX = PITCH_W
                    hitY = y[i]
                }
            }

            // Top / bottom endlines (excluding goal mouths)
            if (!insideGoalMouthX) {
                if (y[i] < rad) {
                    y[i] = rad
                    if (vy[i] < 0L) {
                        val s = abs(vy[i])
                        vy[i] = (s * wallE) / 1000L
                        hitIntensity = maxOf(hitIntensity, (s.toFloat() / FP / 900f).coerceIn(0f, 1f))
                        hitX = x[i]
                        hitY = 0L
                    }
                } else if (y[i] > PITCH_H - rad) {
                    y[i] = PITCH_H - rad
                    if (vy[i] > 0L) {
                        val s = abs(vy[i])
                        vy[i] = -(s * wallE) / 1000L
                        hitIntensity = maxOf(hitIntensity, (s.toFloat() / FP / 900f).coerceIn(0f, 1f))
                        hitX = x[i]
                        hitY = PITCH_H
                    }
                }
            }

            // 45° Corner Bevels so the ball can never get trapped in a corner
            val bevelLimit = CORNER_BEVEL + (rad * SQRT2_PERMILLE) / 1000L
            // Top-left: x + y >= bevelLimit (inward normal +1/sqrt2, +1/sqrt2)
            val tl = x[i] + y[i]
            if (tl < bevelLimit) {
                val push = (bevelLimit - tl) / 2L
                x[i] += push
                y[i] += push
                val vn = (vx[i] + vy[i]) * 707L / 1000L
                if (vn < 0L) {
                    val imp = ((1000L + wallE) * vn) / 1000L
                    vx[i] -= (imp * 707L) / 1000L
                    vy[i] -= (imp * 707L) / 1000L
                    hitIntensity = maxOf(hitIntensity, (abs(vn).toFloat() / FP / 900f).coerceIn(0f, 1f))
                    hitX = x[i]
                    hitY = y[i]
                }
            }
            // Top-right: (W - x) + y >= bevelLimit (inward normal -1/sqrt2, +1/sqrt2)
            val tr = (PITCH_W - x[i]) + y[i]
            if (tr < bevelLimit) {
                val push = (bevelLimit - tr) / 2L
                x[i] -= push
                y[i] += push
                val vn = (-vx[i] + vy[i]) * 707L / 1000L
                if (vn < 0L) {
                    val imp = ((1000L + wallE) * vn) / 1000L
                    vx[i] += (imp * 707L) / 1000L
                    vy[i] -= (imp * 707L) / 1000L
                    hitIntensity = maxOf(hitIntensity, (abs(vn).toFloat() / FP / 900f).coerceIn(0f, 1f))
                    hitX = x[i]
                    hitY = y[i]
                }
            }
            // Bottom-left: x + (H - y) >= bevelLimit (inward normal +1/sqrt2, -1/sqrt2)
            val bl = x[i] + (PITCH_H - y[i])
            if (bl < bevelLimit) {
                val push = (bevelLimit - bl) / 2L
                x[i] += push
                y[i] -= push
                val vn = (vx[i] - vy[i]) * 707L / 1000L
                if (vn < 0L) {
                    val imp = ((1000L + wallE) * vn) / 1000L
                    vx[i] -= (imp * 707L) / 1000L
                    vy[i] += (imp * 707L) / 1000L
                    hitIntensity = maxOf(hitIntensity, (abs(vn).toFloat() / FP / 900f).coerceIn(0f, 1f))
                    hitX = x[i]
                    hitY = y[i]
                }
            }
            // Bottom-right: (W - x) + (H - y) >= bevelLimit (inward normal -1/sqrt2, -1/sqrt2)
            val br = (PITCH_W - x[i]) + (PITCH_H - y[i])
            if (br < bevelLimit) {
                val push = (bevelLimit - br) / 2L
                x[i] -= push
                y[i] -= push
                val vn = (-vx[i] - vy[i]) * 707L / 1000L
                if (vn < 0L) {
                    val imp = ((1000L + wallE) * vn) / 1000L
                    vx[i] += (imp * 707L) / 1000L
                    vy[i] += (imp * 707L) / 1000L
                    hitIntensity = maxOf(hitIntensity, (abs(vn).toFloat() / FP / 900f).coerceIn(0f, 1f))
                    hitX = x[i]
                    hitY = y[i]
                }
            }
        }

        return if (hitIntensity >= 0f) {
            FootballCollisionEvent(
                kind = hitKind,
                x = hitX.toFloat() / FP,
                y = hitY.toFloat() / FP,
                intensity = hitIntensity
            )
        } else {
            null
        }
    }

    /**
     * جذر صحیح دقیق و ۱۰۰٪ قطعی (بدون هیچ وابستگی به واحد ممیز شناور).
     * همواره تضمین می‌کند `r*r <= n < (r+1)*(r+1)`.
     */
    internal fun isqrt(n: Long): Long {
        if (n <= 0L) return 0L
        var bit = 1L shl 62
        while (bit > n) {
            bit = bit ushr 2
        }
        var res = 0L
        var rem = n
        while (bit != 0L) {
            if (rem >= res + bit) {
                rem -= res + bit
                res = (res ushr 1) + bit
            } else {
                res = res ushr 1
            }
            bit = bit ushr 2
        }
        return res
    }
}
