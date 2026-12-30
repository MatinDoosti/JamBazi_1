package com.example.ui.football

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.core.util.PersianDigits
import com.example.game.football.FootballBodyState
import com.example.game.football.FootballConstants
import com.example.game.football.FootballPhysicsEngine
import com.example.game.football.FootballPhysicsWorld
import com.example.game.football.FootballTeam
import com.example.game.football.FootballTeamColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * بسته‌ی تصاویر سبک‌وزن WebP برای مهره‌های فلزی-مینایی و توپ فوتبال شبانه.
 */
internal data class FootballSpriteAssets(
    val ballBitmap: ImageBitmap? = null,
    val discBlueBitmap: ImageBitmap? = null,
    val discRedBitmap: ImageBitmap? = null,
)

/**
 * نگاشت دقیق مختصات منطقی زمین (`1000 × 1520` + جیب دروازه‌ها و حاشیه استادیوم) به پیکسل‌های صفحه.
 */
data class FootballPitchViewport(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float
) {
    companion object {
        // Full logical bounds including both goal pockets & outer aluminum frame
        const val VIEW_LEFT: Float = -46f
        const val VIEW_RIGHT: Float = 1046f
        const val VIEW_TOP: Float = -112f
        const val VIEW_BOTTOM: Float = 1632f
        const val VIEW_WIDTH: Float = VIEW_RIGHT - VIEW_LEFT   // 1092
        const val VIEW_HEIGHT: Float = VIEW_BOTTOM - VIEW_TOP  // 1744

        fun compute(canvasWidth: Float, canvasHeight: Float): FootballPitchViewport {
            if (canvasWidth <= 1f || canvasHeight <= 1f) {
                return FootballPitchViewport(1f, 0f, 0f)
            }
            val scale = min(canvasWidth / VIEW_WIDTH, canvasHeight / VIEW_HEIGHT)
            val drawnW = VIEW_WIDTH * scale
            val drawnH = VIEW_HEIGHT * scale
            val ox = (canvasWidth - drawnW) / 2f - VIEW_LEFT * scale
            val oy = (canvasHeight - drawnH) / 2f - VIEW_TOP * scale
            return FootballPitchViewport(scale, ox, oy)
        }
    }

    fun toScreen(lx: Float, ly: Float): Offset =
        Offset(offsetX + lx * scale, offsetY + ly * scale)

    fun toLogical(screenPos: Offset): Offset =
        Offset((screenPos.x - offsetX) / scale, (screenPos.y - offsetY) / scale)

    fun len(logicalLength: Float): Float = logicalLength * scale
}

/**
 * اطلاعات جرقه برخورد لحظه‌ای برای نمایش افکت بصری پویا حین بازپخش ضربه.
 */
data class ImpactSparkFx(
    val id: Long,
    val x: Float,
    val y: Float,
    val intensity: Float,
    val color: Color,
    val createdAtNs: Long
)

/**
 * وضعیت لحظه‌ای نشانه‌گیری کششی تیروکمانی (Pull-back slingshot).
 */
data class FootballAimPreview(
    val capIndex: Int,
    val capX: Float,
    val capY: Float,
    val pullDx: Float,     // logical pull-back vector (finger - capCenter)
    val pullDy: Float,
    val powerFraction: Float, // 0..1
    val isCancelled: Boolean
)

/**
 * رسم استادیوم کامل «فوتبال انگشتی»: چمن راه‌راه یا زمین یخی درخشان،
 * خطوط گچی دقیق، گوشه‌های پخ‌دار، تور دروازه سه‌بعدی مواج، مهره‌های سه‌بعدی براق،
 * توپ فوتبال چرخان، حلقه‌های نوبت، نشانه‌گیر تیروکمانی و جرقه‌های برخورد!
 */
internal fun DrawScope.drawFootballStadium(
    viewport: FootballPitchViewport,
    world: FootballPhysicsWorld,
    colorP1: FootballTeamColor,
    colorP2: FootballTeamColor,
    activeTeam: FootballTeam,
    highlightTurnRings: Boolean,
    turnPulsePhase: Float, // 0..1
    aimPreview: FootballAimPreview?,
    sparks: List<ImpactSparkFx>,
    nowNs: Long,
    goalNetRippleSide: FootballTeam?, // null if calm
    goalNetRippleStrength: Float      // 0..1 decaying
) {
    val isIce = world.isIcePitch

    // 1. Outer stadium rail & warm metallic apron
    drawStadiumApron(viewport, isIce)

    // 2. Playing surface (mowed emerald stripes or crystalline ice rink)
    drawPitchSurface(viewport, isIce)

    // 3. Crisp white chalk markings matching physics geometry
    drawPitchMarkings(viewport, isIce)

    // 4. Goal pocket deep interior & rippling woven nets
    drawGoalPocket(
        viewport = viewport,
        isTop = true,
        isIce = isIce,
        rippleStrength = if (goalNetRippleSide == FootballTeam.BOTTOM_ONE) goalNetRippleStrength else 0f,
        nowNs = nowNs
    )
    drawGoalPocket(
        viewport = viewport,
        isTop = false,
        isIce = isIce,
        rippleStrength = if (goalNetRippleSide == FootballTeam.TOP_TWO) goalNetRippleStrength else 0f,
        nowNs = nowNs
    )

    // 5. Metallic goal frames & circular bumper goalposts
    drawGoalposts(viewport, isIce)

    val jerseyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    drawFootballDynamicLayer(
        viewport = viewport,
        world = world,
        colorP1 = colorP1,
        colorP2 = colorP2,
        activeTeam = activeTeam,
        highlightTurnRings = highlightTurnRings,
        turnPulsePhase = turnPulsePhase,
        aimPreview = aimPreview,
        sparks = sparks,
        nowNs = nowNs,
        goalNetRippleSide = goalNetRippleSide,
        goalNetRippleStrength = goalNetRippleStrength,
        jerseyPaint = jerseyPaint,
        drawGoalRippleOverlay = false
    )
}

/**
 * لایه پویای سبک‌وزن برای رندر روی `FootballPitchStaticLayer` (`drawWithCache`).
 * هیچ شیء `Paint` در هر فریم ساخته نمی‌شود تا بازپخش ۶۰ فریم بر ثانیه کاملاً روان بماند.
 */
internal fun DrawScope.drawFootballDynamicLayer(
    viewport: FootballPitchViewport,
    world: FootballPhysicsWorld,
    colorP1: FootballTeamColor,
    colorP2: FootballTeamColor,
    activeTeam: FootballTeam,
    highlightTurnRings: Boolean,
    turnPulsePhase: Float,
    aimPreview: FootballAimPreview?,
    sparks: List<ImpactSparkFx>,
    nowNs: Long,
    goalNetRippleSide: FootballTeam?,
    goalNetRippleStrength: Float,
    jerseyPaint: Paint,
    drawGoalRippleOverlay: Boolean = true,
    sprites: FootballSpriteAssets = FootballSpriteAssets()
) {
    // 1. Optional rippling woven goal net overlay during a goal celebration
    if (drawGoalRippleOverlay && goalNetRippleSide != null && goalNetRippleStrength > 0.02f) {
        drawRipplingGoalNetOverlay(
            viewport = viewport,
            isTop = goalNetRippleSide == FootballTeam.BOTTOM_ONE,
            rippleStrength = goalNetRippleStrength,
            nowNs = nowNs
        )
    }

    // 2. Slingshot aiming guide line (drawn beneath caps/ball for razor clarity)
    if (aimPreview != null) {
        drawAimingSlingshotUnderlay(viewport, aimPreview)
    }

    // 3. Glossy 3D enameled team caps with color-blind geometric crest rings & WebP sprites
    for (cap in world.caps) {
        val team = cap.team ?: continue
        val colorSpec = if (team == FootballTeam.BOTTOM_ONE) colorP1 else colorP2
        val isActiveTeam = team == activeTeam && highlightTurnRings
        val isBeingDragged = aimPreview?.capIndex == cap.id
        drawGlossyTeamCap(
            viewport = viewport,
            cap = cap,
            teamColor = colorSpec,
            isBottomTeam = team == FootballTeam.BOTTOM_ONE,
            isActiveTurn = isActiveTeam,
            isDragged = isBeingDragged,
            turnPulse = turnPulsePhase,
            textPaint = jerseyPaint,
            sprites = sprites
        )
    }

    // 4. Classic spinning soccer ball
    drawSoccerBall(viewport, world.ball, sprites.ballBitmap)

    // 5. Slingshot elastic handle arrow on top of cap
    if (aimPreview != null) {
        drawAimingSlingshotOverlay(viewport, aimPreview)
    }

    // 6. High-speed collision spark rings
    for (spark in sparks) {
        val ageSec = (nowNs - spark.createdAtNs).coerceAtLeast(0L) / 1_000_000_000f
        val progress = (ageSec / 0.34f).coerceIn(0f, 1f)
        if (progress >= 1f) continue
        val alpha = (1f - progress) * (0.55f + 0.45f * spark.intensity)
        val center = viewport.toScreen(spark.x, spark.y)
        val ringR = viewport.len(16f + progress * (44f + spark.intensity * 30f))
        drawCircle(
            color = spark.color.copy(alpha = alpha),
            radius = ringR,
            center = center,
            style = Stroke(width = viewport.len(6f * (1f - progress) + 1.5f))
        )
        for (k in 0 until 6) {
            val angle = k * (PI.toFloat() / 3f) + spark.id * 0.4f
            val dist = viewport.len(12f + progress * (48f + spark.intensity * 26f))
            val p1 = Offset(center.x + cos(angle) * dist * 0.65f, center.y + sin(angle) * dist * 0.65f)
            val p2 = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
            drawLine(
                color = Color.White.copy(alpha = alpha * 0.9f),
                start = p1,
                end = p2,
                strokeWidth = viewport.len(3.5f * (1f - progress * 0.6f)),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawRipplingGoalNetOverlay(
    viewport: FootballPitchViewport,
    isTop: Boolean,
    rippleStrength: Float,
    nowNs: Long
) {
    val gLeft = FootballConstants.GOAL_LEFT.toFloat()
    val gRight = FootballConstants.GOAL_RIGHT.toFloat()
    val y0 = if (isTop) -FootballConstants.GOAL_DEPTH.toFloat() else FootballConstants.PITCH_HEIGHT.toFloat()
    val y1 = if (isTop) 0f else (FootballConstants.PITCH_HEIGHT + FootballConstants.GOAL_DEPTH).toFloat()

    val timeSec = nowNs / 1_000_000_000f
    val ripplePx = viewport.len(11f * rippleStrength)
    val glowAlpha = (0.34f * rippleStrength).coerceIn(0f, 0.34f)
    val tl = viewport.toScreen(gLeft, y0)
    val br = viewport.toScreen(gRight, y1)
    drawRect(
        color = FootballTablePalette.BrassBright.copy(alpha = glowAlpha),
        topLeft = tl,
        size = Size(br.x - tl.x, br.y - tl.y)
    )
    val netColor = Color.White.copy(alpha = (0.55f + 0.35f * rippleStrength).coerceIn(0f, 0.9f))
    val cols = 12
    val rows = 4
    for (c in 0..cols) {
        val frac = c.toFloat() / cols
        val lx = gLeft + frac * FootballConstants.GOAL_WIDTH
        val wave = sin(frac * PI.toFloat() * 3f + timeSec * 24f) * ripplePx
        val topPt = viewport.toScreen(lx, y0)
        drawLine(
            color = netColor,
            start = Offset(topPt.x + wave * 0.4f, topPt.y),
            end = viewport.toScreen(lx, y1),
            strokeWidth = viewport.len(2.8f)
        )
    }
    for (r in 0..rows) {
        val frac = r.toFloat() / rows
        val ly = y0 + frac * FootballConstants.GOAL_DEPTH
        val wave = sin(frac * PI.toFloat() + timeSec * 26f) * ripplePx
        val yShift = if (isTop) -wave else wave
        val sPt = viewport.toScreen(gLeft, ly)
        val ePt = viewport.toScreen(gRight, ly)
        drawLine(
            color = netColor,
            start = Offset(sPt.x, sPt.y + yShift),
            end = Offset(ePt.x, ePt.y + yShift),
            strokeWidth = viewport.len(2.8f)
        )
    }
}

private fun DrawScope.drawStadiumApron(
    viewport: FootballPitchViewport,
    isIce: Boolean
) {
    val tl = viewport.toScreen(-36f, -100f)
    val br = viewport.toScreen(1036f, 1620f)
    val sz = Size(br.x - tl.x, br.y - tl.y)
    // Outer frame bevel shadow
    drawRoundRect(
        color = Color(0x66000000),
        topLeft = Offset(tl.x + viewport.len(6f), tl.y + viewport.len(10f)),
        size = sz,
        cornerRadius = CornerRadius(viewport.len(42f))
    )
    // Warm stadium rail / icy rink dasher board
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = if (isIce) {
                listOf(Color(0xFF0C4A6E), Color(0xFF082F49), Color(0xFF0C4A6E))
            } else {
                listOf(Color(0xFF1F2937), Color(0xFF111827), Color(0xFF1F2937))
            }
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = CornerRadius(viewport.len(40f))
    )
    drawRoundRect(
        color = if (isIce) Color(0xFF7DD3FC).copy(alpha = 0.55f) else Color(0xFFD97706).copy(alpha = 0.35f),
        topLeft = tl,
        size = sz,
        cornerRadius = CornerRadius(viewport.len(40f)),
        style = Stroke(width = viewport.len(6f))
    )
}

private fun DrawScope.drawPitchSurface(
    viewport: FootballPitchViewport,
    isIce: Boolean
) {
    val tl = viewport.toScreen(0f, 0f)
    val br = viewport.toScreen(
        FootballConstants.PITCH_WIDTH.toFloat(),
        FootballConstants.PITCH_HEIGHT.toFloat()
    )
    val w = br.x - tl.x
    val h = br.y - tl.y

    val bevel = FootballConstants.CORNER_BEVEL.toFloat()
    val fieldPath = Path().apply {
        val p0 = viewport.toScreen(bevel, 0f)
        val p1 = viewport.toScreen(FootballConstants.PITCH_WIDTH - bevel, 0f)
        val p2 = viewport.toScreen(FootballConstants.PITCH_WIDTH.toFloat(), bevel)
        val p3 = viewport.toScreen(FootballConstants.PITCH_WIDTH.toFloat(), FootballConstants.PITCH_HEIGHT - bevel)
        val p4 = viewport.toScreen(FootballConstants.PITCH_WIDTH - bevel, FootballConstants.PITCH_HEIGHT.toFloat())
        val p5 = viewport.toScreen(bevel, FootballConstants.PITCH_HEIGHT.toFloat())
        val p6 = viewport.toScreen(0f, FootballConstants.PITCH_HEIGHT - bevel)
        val p7 = viewport.toScreen(0f, bevel)
        moveTo(p0.x, p0.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        lineTo(p4.x, p4.y)
        lineTo(p5.x, p5.y)
        lineTo(p6.x, p6.y)
        lineTo(p7.x, p7.y)
        close()
    }

    // Fill outer rectangular area behind bevels with darker perimeter track
    drawRoundRect(
        color = if (isIce) Color(0xFF075985) else Color(0xFF064E3B),
        topLeft = Offset(tl.x - viewport.len(14f), tl.y - viewport.len(14f)),
        size = Size(w + viewport.len(28f), h + viewport.len(28f)),
        cornerRadius = CornerRadius(viewport.len(24f))
    )

    // Base surface
    drawPath(
        path = fieldPath,
        brush = Brush.verticalGradient(
            colors = if (isIce) {
                listOf(Color(0xFFBAE6FD), Color(0xFFE0F2FE), Color(0xFFBAE6FD))
            } else {
                listOf(Color(0xFF15803D), Color(0xFF16A34A), Color(0xFF15803D))
            }
        )
    )

    // Alternating stripes clipped smoothly to beveled pitch boundary
    val stripeCount = 10
    val stripeH = FootballConstants.PITCH_HEIGHT.toFloat() / stripeCount
    for (i in 0 until stripeCount) {
        if (i % 2 == 1) continue
        val sy0 = i * stripeH
        val sy1 = (i + 1) * stripeH
        val sTl = viewport.toScreen(0f, sy0)
        val sBr = viewport.toScreen(FootballConstants.PITCH_WIDTH.toFloat(), sy1)
        val stripeColor = if (isIce) {
            Color(0xFF7DD3FC).copy(alpha = 0.28f)
        } else {
            Color(0xFF0B5D2E).copy(alpha = 0.34f)
        }
        drawRect(
            color = stripeColor,
            topLeft = sTl,
            size = Size(sBr.x - sTl.x, sBr.y - sTl.y)
        )
    }

    // Subtle specular sheen for Ice Pitch or warm floodlight halo for Grass
    val center = viewport.toScreen(FootballConstants.CENTER_X.toFloat(), FootballConstants.CENTER_Y.toFloat())
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (isIce) {
                listOf(Color.White.copy(alpha = 0.38f), Color.Transparent)
            } else {
                listOf(Color(0xFFFEF08A).copy(alpha = 0.14f), Color.Transparent)
            },
            center = center,
            radius = viewport.len(560f)
        ),
        center = center,
        radius = viewport.len(560f)
    )

    // Diagonal crystalline streaks on Ice Pitch
    if (isIce) {
        val streakAlpha = 0.22f
        drawLine(
            color = Color.White.copy(alpha = streakAlpha),
            start = viewport.toScreen(80f, 360f),
            end = viewport.toScreen(480f, 120f),
            strokeWidth = viewport.len(18f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = streakAlpha * 0.8f),
            start = viewport.toScreen(540f, 1340f),
            end = viewport.toScreen(930f, 1080f),
            strokeWidth = viewport.len(22f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawPitchMarkings(
    viewport: FootballPitchViewport,
    isIce: Boolean
) {
    val lineCol = if (isIce) Color(0xFF0284C7).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.86f)
    val accentCol = if (isIce) Color(0xFFDC2626).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.86f)
    val sw = viewport.len(7f)
    val bevel = FootballConstants.CORNER_BEVEL.toFloat()

    // Outer beveled boundary chalk path
    val borderPath = Path().apply {
        val pts = listOf(
            bevel to 0f,
            FootballConstants.GOAL_LEFT.toFloat() to 0f
        )
        moveTo(viewport.toScreen(pts[0].first, pts[0].second).x, viewport.toScreen(pts[0].first, pts[0].second).y)
        lineTo(viewport.toScreen(pts[1].first, pts[1].second).x, viewport.toScreen(pts[1].first, pts[1].second).y)

        // Top right to bottom left to top left
        val rStart = viewport.toScreen(FootballConstants.GOAL_RIGHT.toFloat(), 0f)
        moveTo(rStart.x, rStart.y)
        val seq = listOf(
            (FootballConstants.PITCH_WIDTH - bevel) to 0f,
            FootballConstants.PITCH_WIDTH.toFloat() to bevel,
            FootballConstants.PITCH_WIDTH.toFloat() to (FootballConstants.PITCH_HEIGHT - bevel),
            (FootballConstants.PITCH_WIDTH - bevel) to FootballConstants.PITCH_HEIGHT.toFloat(),
            FootballConstants.GOAL_RIGHT.toFloat() to FootballConstants.PITCH_HEIGHT.toFloat()
        )
        for ((x, y) in seq) {
            val s = viewport.toScreen(x, y)
            lineTo(s.x, s.y)
        }
        val bStart = viewport.toScreen(FootballConstants.GOAL_LEFT.toFloat(), FootballConstants.PITCH_HEIGHT.toFloat())
        moveTo(bStart.x, bStart.y)
        val seq2 = listOf(
            bevel to FootballConstants.PITCH_HEIGHT.toFloat(),
            0f to (FootballConstants.PITCH_HEIGHT - bevel),
            0f to bevel,
            bevel to 0f
        )
        for ((x, y) in seq2) {
            val s = viewport.toScreen(x, y)
            lineTo(s.x, s.y)
        }
    }
    drawPath(path = borderPath, color = lineCol, style = Stroke(width = sw, cap = StrokeCap.Round))

    // Halfway line
    drawLine(
        color = accentCol,
        start = viewport.toScreen(0f, FootballConstants.HALF_HEIGHT.toFloat()),
        end = viewport.toScreen(FootballConstants.PITCH_WIDTH.toFloat(), FootballConstants.HALF_HEIGHT.toFloat()),
        strokeWidth = sw
    )

    // Center circle & spot
    val center = viewport.toScreen(FootballConstants.CENTER_X.toFloat(), FootballConstants.CENTER_Y.toFloat())
    drawCircle(
        color = lineCol,
        radius = viewport.len(FootballConstants.CENTER_CIRCLE_RADIUS.toFloat()),
        center = center,
        style = Stroke(width = sw)
    )
    drawCircle(
        color = accentCol,
        radius = viewport.len(13f),
        center = center
    )

    // Penalty boxes (top & bottom)
    val penW = 600f
    val penH = 230f
    val goalBoxW = 360f
    val goalBoxH = 92f
    val penLeft = (FootballConstants.PITCH_WIDTH - penW) / 2f
    val gbLeft = (FootballConstants.PITCH_WIDTH - goalBoxW) / 2f

    // Top penalty box
    drawRect(
        color = lineCol,
        topLeft = viewport.toScreen(penLeft, 0f),
        size = Size(viewport.len(penW), viewport.len(penH)),
        style = Stroke(width = sw * 0.9f)
    )
    drawRect(
        color = lineCol,
        topLeft = viewport.toScreen(gbLeft, 0f),
        size = Size(viewport.len(goalBoxW), viewport.len(goalBoxH)),
        style = Stroke(width = sw * 0.85f)
    )
    drawCircle(
        color = lineCol,
        radius = viewport.len(9f),
        center = viewport.toScreen(500f, 175f)
    )

    // Bottom penalty box
    drawRect(
        color = lineCol,
        topLeft = viewport.toScreen(penLeft, FootballConstants.PITCH_HEIGHT - penH),
        size = Size(viewport.len(penW), viewport.len(penH)),
        style = Stroke(width = sw * 0.9f)
    )
    drawRect(
        color = lineCol,
        topLeft = viewport.toScreen(gbLeft, FootballConstants.PITCH_HEIGHT - goalBoxH),
        size = Size(viewport.len(goalBoxW), viewport.len(goalBoxH)),
        style = Stroke(width = sw * 0.85f)
    )
    drawCircle(
        color = lineCol,
        radius = viewport.len(9f),
        center = viewport.toScreen(500f, FootballConstants.PITCH_HEIGHT - 175f)
    )

    // Faint goal line chalk markers
    drawLine(
        color = lineCol.copy(alpha = 0.65f),
        start = viewport.toScreen(FootballConstants.GOAL_LEFT.toFloat(), 0f),
        end = viewport.toScreen(FootballConstants.GOAL_RIGHT.toFloat(), 0f),
        strokeWidth = sw * 0.7f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(viewport.len(14f), viewport.len(10f)))
    )
    drawLine(
        color = lineCol.copy(alpha = 0.65f),
        start = viewport.toScreen(FootballConstants.GOAL_LEFT.toFloat(), FootballConstants.PITCH_HEIGHT.toFloat()),
        end = viewport.toScreen(FootballConstants.GOAL_RIGHT.toFloat(), FootballConstants.PITCH_HEIGHT.toFloat()),
        strokeWidth = sw * 0.7f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(viewport.len(14f), viewport.len(10f)))
    )
}

private fun DrawScope.drawGoalPocket(
    viewport: FootballPitchViewport,
    isTop: Boolean,
    isIce: Boolean,
    rippleStrength: Float,
    nowNs: Long
) {
    val gLeft = FootballConstants.GOAL_LEFT.toFloat()
    val gRight = FootballConstants.GOAL_RIGHT.toFloat()
    val y0 = if (isTop) -FootballConstants.GOAL_DEPTH.toFloat() else FootballConstants.PITCH_HEIGHT.toFloat()
    val y1 = if (isTop) 0f else (FootballConstants.PITCH_HEIGHT + FootballConstants.GOAL_DEPTH).toFloat()

    val tl = viewport.toScreen(gLeft, y0)
    val br = viewport.toScreen(gRight, y1)
    val w = br.x - tl.x
    val h = br.y - tl.y

    // Recessed net shadow backdrop
    drawRect(
        brush = Brush.verticalGradient(
            colors = if (isTop) {
                listOf(Color(0xDD020617), if (isIce) Color(0x88075985) else Color(0x88052E16))
            } else {
                listOf(if (isIce) Color(0x88075985) else Color(0x88052E16), Color(0xDD020617))
            }
        ),
        topLeft = tl,
        size = Size(w, h)
    )

    // Woven diamond mesh net with optional dynamic goal ripple!
    val timeSec = nowNs / 1_000_000_000f
    val ripplePx = viewport.len(10f * rippleStrength)
    val netColor = Color.White.copy(alpha = if (rippleStrength > 0.05f) 0.78f else 0.44f)
    val cols = 12
    val rows = 4
    for (c in 0..cols) {
        val frac = c.toFloat() / cols
        val lx = gLeft + frac * FootballConstants.GOAL_WIDTH
        val wave = if (ripplePx > 0f) sin(frac * PI.toFloat() * 3f + timeSec * 24f) * ripplePx else 0f
        drawLine(
            color = netColor,
            start = viewport.toScreen(lx, y0).copy(x = viewport.toScreen(lx, y0).x + wave * 0.4f),
            end = viewport.toScreen(lx, y1),
            strokeWidth = viewport.len(2.4f)
        )
    }
    for (r in 0..rows) {
        val frac = r.toFloat() / rows
        val ly = y0 + frac * FootballConstants.GOAL_DEPTH
        val wave = if (ripplePx > 0f) sin(frac * PI.toFloat() + timeSec * 26f) * ripplePx else 0f
        val yShift = if (isTop) -wave else wave
        drawLine(
            color = netColor,
            start = viewport.toScreen(gLeft, ly).copy(y = viewport.toScreen(gLeft, ly).y + yShift),
            end = viewport.toScreen(gRight, ly).copy(y = viewport.toScreen(gRight, ly).y + yShift),
            strokeWidth = viewport.len(2.4f)
        )
    }

    // Thick white goal back/side frame bars
    val frameStroke = Stroke(width = viewport.len(10f), cap = StrokeCap.Round)
    val framePath = Path().apply {
        if (isTop) {
            val s0 = viewport.toScreen(gLeft, 0f)
            val s1 = viewport.toScreen(gLeft, y0)
            val s2 = viewport.toScreen(gRight, y0)
            val s3 = viewport.toScreen(gRight, 0f)
            moveTo(s0.x, s0.y); lineTo(s1.x, s1.y); lineTo(s2.x, s2.y); lineTo(s3.x, s3.y)
        } else {
            val s0 = viewport.toScreen(gLeft, FootballConstants.PITCH_HEIGHT.toFloat())
            val s1 = viewport.toScreen(gLeft, y1)
            val s2 = viewport.toScreen(gRight, y1)
            val s3 = viewport.toScreen(gRight, FootballConstants.PITCH_HEIGHT.toFloat())
            moveTo(s0.x, s0.y); lineTo(s1.x, s1.y); lineTo(s2.x, s2.y); lineTo(s3.x, s3.y)
        }
    }
    drawPath(framePath, color = Color(0xFFF1F5F9), style = frameStroke)
}

private fun DrawScope.drawGoalposts(
    viewport: FootballPitchViewport,
    isIce: Boolean
) {
    val pr = viewport.len(FootballConstants.GOALPOST_RADIUS.toFloat())
    for ((lx, ly) in FootballPhysicsEngine.goalpostsLogical) {
        val c = viewport.toScreen(lx, ly)
        drawCircle(
            color = Color(0x66000000),
            radius = pr * 1.12f,
            center = Offset(c.x + viewport.len(3f), c.y + viewport.len(5f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFCBD5E1), if (isIce) Color(0xFF0369A1) else Color(0xFF475569)),
                center = Offset(c.x - pr * 0.3f, c.y - pr * 0.3f),
                radius = pr * 1.4f
            ),
            radius = pr,
            center = c
        )
        drawCircle(
            color = Color(0xFF0F172A).copy(alpha = 0.45f),
            radius = pr,
            center = c,
            style = Stroke(width = viewport.len(2.5f))
        )
    }
}

private fun DrawScope.drawGlossyTeamCap(
    viewport: FootballPitchViewport,
    cap: FootballBodyState,
    teamColor: FootballTeamColor,
    isBottomTeam: Boolean,
    isActiveTurn: Boolean,
    isDragged: Boolean,
    turnPulse: Float,
    textPaint: Paint,
    sprites: FootballSpriteAssets = FootballSpriteAssets()
) {
    val center = viewport.toScreen(cap.x, cap.y)
    val rad = viewport.len(cap.radius)
    val primary = Color(teamColor.primaryArgb)
    val highlight = Color(teamColor.highlightArgb)
    val deep = Color(teamColor.deepArgb)

    // Gentle pulsing golden turn ring around active player's selectable caps (draw phase only)
    if (isActiveTurn || isDragged) {
        val ringExtra = if (isDragged) 14f else (7f + turnPulse * 8f)
        val ringAlpha = if (isDragged) 0.94f else (0.42f + (1f - turnPulse) * 0.44f)
        drawCircle(
            color = if (isDragged) FootballTablePalette.BrassBright.copy(alpha = ringAlpha) else Color(0xFFFDE047).copy(alpha = ringAlpha),
            radius = rad + viewport.len(ringExtra),
            center = center,
            style = Stroke(width = viewport.len(if (isDragged) 6.5f else 4.5f))
        )
    }

    // Grounded soft oval turf shadow
    drawOval(
        color = Color(0x6E000000),
        topLeft = Offset(center.x - rad * 0.94f + viewport.len(2f), center.y - rad * 0.56f + viewport.len(9f)),
        size = Size(rad * 1.92f, rad * 1.54f)
    )

    val discSprite = when (teamColor) {
        FootballTeamColor.BLUE -> sprites.discBlueBitmap
        FootballTeamColor.RED -> sprites.discRedBitmap
        else -> null
    }

    if (discSprite != null) {
        val diameterPx = (rad * 2.04f).roundToInt().coerceAtLeast(2)
        val dstTopLeft = IntOffset(
            x = (center.x - diameterPx / 2f).roundToInt(),
            y = (center.y - diameterPx / 2f).roundToInt()
        )
        drawImage(
            image = discSprite,
            dstOffset = dstTopLeft,
            dstSize = IntSize(diameterPx, diameterPx),
            filterQuality = FilterQuality.Medium
        )
    } else {
        // Outer bevelled metallic/enamel rim for GREEN / GOLD teams (or fallback)
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.88f), deep),
                startY = center.y - rad,
                endY = center.y + rad
            ),
            radius = rad,
            center = center
        )

        // Inner glossy domed enamel surface
        val innerR = rad * 0.88f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(highlight, primary, deep),
                center = Offset(center.x - innerR * 0.28f, center.y - innerR * 0.30f),
                radius = innerR * 1.45f
            ),
            radius = innerR,
            center = center
        )

        // Glossy specular top-left arc shine
        drawArc(
            color = Color.White.copy(alpha = 0.46f),
            startAngle = 205f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(center.x - innerR * 0.78f, center.y - innerR * 0.78f),
            size = Size(innerR * 1.56f, innerR * 1.56f),
            style = Stroke(width = viewport.len(5.5f), cap = StrokeCap.Round)
        )
    }

    // Distinct geometric inner crest ring for color-blind team clarity:
    // Bottom team (P1): solid ivory/gold crest ring
    // Top team (P2): crisp segmented/dashed ivory ring + outer hairline
    if (isBottomTeam) {
        drawCircle(
            color = Color.White.copy(alpha = if (discSprite != null) 0.72f else 0.92f),
            radius = rad * 0.67f,
            center = center,
            style = Stroke(width = viewport.len(if (discSprite != null) 3.4f else 4.4f))
        )
    } else {
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = rad * 0.74f,
            center = center,
            style = Stroke(width = viewport.len(2.2f))
        )
        drawCircle(
            color = Color.White.copy(alpha = if (discSprite != null) 0.86f else 0.94f),
            radius = rad * 0.65f,
            center = center,
            style = Stroke(
                width = viewport.len(if (discSprite != null) 3.8f else 4.2f),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(viewport.len(14f), viewport.len(9f)))
            )
        )
    }

    // Subtle dark enamel core medallion behind jersey digit so number pops over glossy ridges
    if (discSprite != null) {
        drawCircle(
            color = deep.copy(alpha = 0.58f),
            radius = rad * 0.40f,
            center = center
        )
    }

    // Crisp Persian jersey number emblem
    textPaint.textSize = rad * 0.70f
    textPaint.color = android.graphics.Color.WHITE
    textPaint.setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(175, 0, 0, 0))
    val label = PersianDigits.format(cap.jerseyNumber)
    val baseline = center.y - (textPaint.descent() + textPaint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(label, center.x, baseline, textPaint)
}

private fun DrawScope.drawSoccerBall(
    viewport: FootballPitchViewport,
    ball: FootballBodyState,
    ballBitmap: ImageBitmap? = null
) {
    val center = viewport.toScreen(ball.x, ball.y)
    val rad = viewport.len(ball.radius)

    // Grounded soft oval turf shadow
    drawOval(
        color = Color(0x6E000000),
        topLeft = Offset(center.x - rad * 0.92f + viewport.len(2f), center.y - rad * 0.54f + viewport.len(7f)),
        size = Size(rad * 1.90f, rad * 1.48f)
    )

    val spinDeg = (ball.spinRad * 180f / PI.toFloat())
    if (ballBitmap != null) {
        val diameterPx = (rad * 2.04f).roundToInt().coerceAtLeast(2)
        val dstTopLeft = IntOffset(
            x = (center.x - diameterPx / 2f).roundToInt(),
            y = (center.y - diameterPx / 2f).roundToInt()
        )
        rotate(degrees = spinDeg, pivot = center) {
            drawImage(
                image = ballBitmap,
                dstOffset = dstTopLeft,
                dstSize = IntSize(diameterPx, diameterPx),
                filterQuality = FilterQuality.Medium
            )
        }
        return
    }

    // Spherical white leather body fallback
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFF1F5F9), Color(0xFF94A3B8)),
            center = Offset(center.x - rad * 0.3f, center.y - rad * 0.3f),
            radius = rad * 1.38f
        ),
        radius = rad,
        center = center
    )

    // Rotating classic black pentagon pattern proportional to ball spin
    rotate(degrees = spinDeg, pivot = center) {
        val pR = rad * 0.42f
        val pentPath = Path()
        for (i in 0 until 5) {
            val ang = -PI.toFloat() / 2f + i * (2f * PI.toFloat() / 5f)
            val px = center.x + cos(ang) * pR
            val py = center.y + sin(ang) * pR
            if (i == 0) pentPath.moveTo(px, py) else pentPath.lineTo(px, py)
        }
        pentPath.close()
        drawPath(pentPath, color = Color(0xFF1E293B))

        // Radiating seams to outer edge
        for (i in 0 until 5) {
            val ang = -PI.toFloat() / 2f + i * (2f * PI.toFloat() / 5f)
            drawLine(
                color = Color(0xFF334155),
                start = Offset(center.x + cos(ang) * pR, center.y + sin(ang) * pR),
                end = Offset(center.x + cos(ang) * rad * 0.96f, center.y + sin(ang) * rad * 0.96f),
                strokeWidth = viewport.len(2.8f)
            )
            // Outer rim mini-patch hints
            val patchC = Offset(center.x + cos(ang) * rad * 0.94f, center.y + sin(ang) * rad * 0.94f)
            drawCircle(
                color = Color(0xFF1E293B),
                radius = rad * 0.16f,
                center = patchC
            )
        }
    }

    // Crisp rim outline & glossy highlight dot
    drawCircle(
        color = Color(0xFF0F172A).copy(alpha = 0.72f),
        radius = rad,
        center = center,
        style = Stroke(width = viewport.len(2.5f))
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = rad * 0.22f,
        center = Offset(center.x - rad * 0.34f, center.y - rad * 0.36f)
    )
}

private fun powerColor(fraction: Float): Color = when {
    fraction < 0.5f -> androidx.compose.ui.graphics.lerp(
        Color(0xFF10B981), Color(0xFFF59E0B), fraction * 2f
    )
    else -> androidx.compose.ui.graphics.lerp(
        Color(0xFFF59E0B), Color(0xFFEF4444), (fraction - 0.5f) * 2f
    )
}

private fun DrawScope.drawAimingSlingshotUnderlay(
    viewport: FootballPitchViewport,
    aim: FootballAimPreview
) {
    val capCenter = viewport.toScreen(aim.capX, aim.capY)
    val baseR = viewport.len(FootballConstants.CAP_RADIUS.toFloat())

    if (aim.isCancelled) {
        drawCircle(
            color = Color(0xFFCBD5E1).copy(alpha = 0.65f),
            radius = baseR * 1.18f,
            center = capCenter,
            style = Stroke(
                width = viewport.len(5f),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(viewport.len(10f), viewport.len(8f)))
            )
        )
        return
    }

    val pColor = powerColor(aim.powerFraction)
    val dist = hypot(aim.pullDx, aim.pullDy).coerceAtLeast(1f)
    val dirX = -aim.pullDx / dist
    val dirY = -aim.pullDy / dist

    // Expanding power ring + directional power arc around cap (Emerald -> Amber -> Crimson)
    val powerRingR = baseR * (1.22f + aim.powerFraction * 0.65f)
    drawCircle(
        color = pColor.copy(alpha = 0.20f),
        radius = powerRingR,
        center = capCenter
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.22f),
        radius = powerRingR,
        center = capCenter,
        style = Stroke(width = viewport.len(4.5f))
    )
    val aimAngleDeg = (atan2(dirY, dirX) * 180f / PI.toFloat())
    val sweepDeg = 40f + aim.powerFraction * 260f
    drawArc(
        color = pColor.copy(alpha = 0.96f),
        startAngle = aimAngleDeg - sweepDeg / 2f,
        sweepAngle = sweepDeg,
        useCenter = false,
        topLeft = Offset(capCenter.x - powerRingR, capCenter.y - powerRingR),
        size = Size(powerRingR * 2f, powerRingR * 2f),
        style = Stroke(width = viewport.len(8f), cap = StrokeCap.Round)
    )

    // Crisp dotted forward aim guide line (exact launch direction!)
    val guideLength = 120f + aim.powerFraction * 360f
    val startLogicalX = aim.capX + dirX * (FootballConstants.CAP_RADIUS + 14f)
    val startLogicalY = aim.capY + dirY * (FootballConstants.CAP_RADIUS + 14f)
    val endLogicalX = startLogicalX + dirX * guideLength
    val endLogicalY = startLogicalY + dirY * guideLength

    val guideStart = viewport.toScreen(startLogicalX, startLogicalY)
    val guideEnd = viewport.toScreen(endLogicalX, endLogicalY)

    // Faint glowing backbone
    drawLine(
        color = pColor.copy(alpha = 0.35f),
        start = guideStart,
        end = guideEnd,
        strokeWidth = viewport.len(11f),
        cap = StrokeCap.Round
    )

    // Tapering crisp white aim dots
    val dotCount = (6 + (aim.powerFraction * 6).toInt())
    for (i in 0..dotCount) {
        val t = i.toFloat() / dotCount
        val dx = guideStart.x + (guideEnd.x - guideStart.x) * t
        val dy = guideStart.y + (guideEnd.y - guideStart.y) * t
        drawCircle(
            color = Color.White.copy(alpha = (1f - t * 0.65f)),
            radius = viewport.len(6.5f * (1f - t * 0.38f)),
            center = Offset(dx, dy)
        )
    }

    // Sharp arrowhead tip at end of forward guide
    val angle = atan2(dirY, dirX)
    val arrowLen = viewport.len(26f)
    val wingLeft = Offset(
        guideEnd.x - cos(angle - 0.55f) * arrowLen,
        guideEnd.y - sin(angle - 0.55f) * arrowLen
    )
    val wingRight = Offset(
        guideEnd.x - cos(angle + 0.55f) * arrowLen,
        guideEnd.y - sin(angle + 0.55f) * arrowLen
    )
    val arrowPath = Path().apply {
        moveTo(guideEnd.x, guideEnd.y)
        lineTo(wingLeft.x, wingLeft.y)
        lineTo(wingRight.x, wingRight.y)
        close()
    }
    drawPath(arrowPath, color = pColor)
    drawPath(arrowPath, color = Color.White, style = Stroke(width = viewport.len(2.5f)))
}

private fun DrawScope.drawAimingSlingshotOverlay(
    viewport: FootballPitchViewport,
    aim: FootballAimPreview
) {
    if (aim.isCancelled) return
    val capCenter = viewport.toScreen(aim.capX, aim.capY)
    val pullLen = hypot(aim.pullDx, aim.pullDy).coerceAtMost(FootballConstants.MAX_DRAG_PULL_LOGICAL)
    if (pullLen < 1f) return
    val nx = aim.pullDx / hypot(aim.pullDx, aim.pullDy).coerceAtLeast(1f)
    val ny = aim.pullDy / hypot(aim.pullDx, aim.pullDy).coerceAtLeast(1f)
    val pullEnd = viewport.toScreen(aim.capX + nx * pullLen, aim.capY + ny * pullLen)
    val pColor = powerColor(aim.powerFraction)

    // Stretched elastic slingshot tension triangle behind the cap
    val perpX = -ny
    val perpY = nx
    val sideR = FootballConstants.CAP_RADIUS * 0.62f
    val leftAnchor = viewport.toScreen(aim.capX + perpX * sideR, aim.capY + perpY * sideR)
    val rightAnchor = viewport.toScreen(aim.capX - perpX * sideR, aim.capY - perpY * sideR)

    val slingPath = Path().apply {
        moveTo(leftAnchor.x, leftAnchor.y)
        lineTo(pullEnd.x, pullEnd.y)
        lineTo(rightAnchor.x, rightAnchor.y)
    }
    drawPath(
        path = slingPath,
        color = pColor.copy(alpha = 0.85f),
        style = Stroke(width = viewport.len(7f), cap = StrokeCap.Round)
    )
    drawCircle(
        color = pColor,
        radius = viewport.len(16f),
        center = pullEnd
    )
    drawCircle(
        color = Color.White,
        radius = viewport.len(8f),
        center = pullEnd
    )
}
