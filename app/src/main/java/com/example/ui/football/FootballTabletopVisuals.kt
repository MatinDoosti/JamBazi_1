package com.example.ui.football

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.domain.model.TableThemeOverride
import com.example.game.football.FootballConstants
import com.example.game.football.FootballPhysicsEngine
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground

/**
 * پالت استادیوم چوب گردو، زه برنجی دوبل و چمن مخملی (یا پیست یخی) برای «فوتبال انگشتی».
 */
internal object FootballTablePalette {
    val WalnutDeep = Color(0xFF140B06)
    val WalnutCard = Color(0xF61B120C)
    val WalnutCardInner = Color(0xEE130C08)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF7D5317)

    // چمن استادیومی مخملی
    val TurfCenter = Color(0xFF16422E)
    val TurfMid = Color(0xFF0C261B)
    val TurfEdge = Color(0xFF05110C)

    // زمین یخی
    val IceCenter = Color(0xFF15446B)
    val IceMid = Color(0xFF0B253E)
    val IceEdge = Color(0xFF05111E)

    // قهرمانی
    val VictoryCenter = Color(0xFF3E2A14)
    val VictoryMid = Color(0xFF211509)
    val VictoryEdge = Color(0xFF0C0804)

    val ObsidianPanel = Color(0xEE0C1310)
    val ObsidianPlaque = Color(0xEC090E0C)
    val IvoryCream = Color(0xFFFFF6E3)
    val TextMutedWarm = Color(0xFFD6CCBE)

    val EmeraldAccent = Color(0xFF10B981)
    val EmeraldDeep = Color(0xFF047857)
    val EmeraldBright = Color(0xFF6EE7B7)
    val RubyAccent = Color(0xFFDC2626)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد، درصد قدرت شوت، زمان و نتیجه درون متن فارسی RTL. */
internal fun fbBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val FootballTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun fbTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = FootballTightLineHeightStyle,
)

internal fun fbBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        FootballTablePalette.BrassBright,
        FootballTablePalette.BrassMid,
        FootballTablePalette.BrassDeep,
        FootballTablePalette.BrassMid,
    )
)

/**
 * قاب استادیوم چوب گردو و زه برنجی دوبل (`drawWithCache`) با احترام کامل به `tableThemeOverride`.
 */
@Composable
internal fun FootballTableShell(
    isIce: Boolean,
    isVictory: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.CASINO_FELT_GREEN,
            respectTableThemeOverride = true,
            showInnerTrim = true,
            modifier = modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val inset = 7.dp.toPx()
                        val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        val stroke = Stroke(width = 1.dp.toPx())
                        val rimColor = if (isVictory) {
                            FootballTablePalette.BrassBright.copy(alpha = 0.86f)
                        } else if (isIce) {
                            Color(0xFF7DD3FC).copy(alpha = 0.65f)
                        } else {
                            FootballTablePalette.BrassMid.copy(alpha = 0.56f)
                        }
                        onDrawBehind {
                            drawRoundRect(
                                color = rimColor,
                                topLeft = Offset(inset, inset),
                                size = Size(
                                    (size.width - inset * 2f).coerceAtLeast(1f),
                                    (size.height - inset * 2f).coerceAtLeast(1f),
                                ),
                                cornerRadius = corner,
                                style = stroke,
                            )
                        }
                    },
                content = content,
            )
        }
        return
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animDuration = if (animationsEnabled && !GamePacingConfig.instantForTests) 380 else 0

    val targetCenter = when {
        isVictory -> FootballTablePalette.VictoryCenter
        isIce -> FootballTablePalette.IceCenter
        else -> FootballTablePalette.TurfCenter
    }
    val targetMid = when {
        isVictory -> FootballTablePalette.VictoryMid
        isIce -> FootballTablePalette.IceMid
        else -> FootballTablePalette.TurfMid
    }
    val targetEdge = when {
        isVictory -> FootballTablePalette.VictoryEdge
        isIce -> FootballTablePalette.IceEdge
        else -> FootballTablePalette.TurfEdge
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "fb_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "fb_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "fb_felt_e")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FootballTablePalette.WalnutDeep),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_football_stadium_pitch),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isIce) 0.56f else 0.90f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val railPad = 5.dp.toPx()
                    val innerRailPad = 9.dp.toPx()
                    val outerCorner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val innerCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    val brassGrad = Brush.linearGradient(
                        listOf(
                            FootballTablePalette.BrassBright.copy(alpha = 0.88f),
                            FootballTablePalette.BrassMid.copy(alpha = 0.72f),
                            FootballTablePalette.BrassDeep.copy(alpha = 0.82f),
                            FootballTablePalette.BrassMid.copy(alpha = 0.74f),
                        )
                    )
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val rivetRadius = 2.2.dp.toPx()
                    val rivetInset = 12.dp.toPx()

                    val feltTopLeft = Offset(railPad, railPad)
                    val feltSize = Size(
                        (size.width - railPad * 2f).coerceAtLeast(1f),
                        (size.height - railPad * 2f).coerceAtLeast(1f),
                    )
                    val innerTopLeft = Offset(innerRailPad, innerRailPad)
                    val innerSize = Size(
                        (size.width - innerRailPad * 2f).coerceAtLeast(1f),
                        (size.height - innerRailPad * 2f).coerceAtLeast(1f),
                    )
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = if (isIce) 0.62f else 0.26f),
                            feltMid.copy(alpha = if (isIce) 0.72f else 0.48f),
                            feltEdge.copy(alpha = if (isIce) 0.84f else 0.78f),
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.48f),
                        radius = maxOf(size.width, size.height) * 0.82f,
                    )
                    val cornerGlowColor = if (isIce) Color(0x30BAE6FD) else Color(0x30FDE68A)
                    val glowTL = Brush.radialGradient(listOf(cornerGlowColor, Color.Transparent), Offset(0f, 0f), size.minDimension * 0.65f)
                    val glowTR = Brush.radialGradient(listOf(cornerGlowColor, Color.Transparent), Offset(size.width, 0f), size.minDimension * 0.65f)
                    val glowBL = Brush.radialGradient(listOf(cornerGlowColor, Color.Transparent), Offset(0f, size.height), size.minDimension * 0.55f)
                    val glowBR = Brush.radialGradient(listOf(cornerGlowColor, Color.Transparent), Offset(size.width, size.height), size.minDimension * 0.55f)
                    val rivets = listOf(
                        Offset(rivetInset, rivetInset),
                        Offset(size.width - rivetInset, rivetInset),
                        Offset(rivetInset, size.height - rivetInset),
                        Offset(size.width - rivetInset, size.height - rivetInset),
                    )
                    onDrawBehind {
                        drawRoundRect(brush = feltBrush, topLeft = feltTopLeft, size = feltSize, cornerRadius = outerCorner)
                        // نورافکن‌های گرم گوشه‌های استادیوم شبانه
                        drawRect(brush = glowTL)
                        drawRect(brush = glowTR)
                        drawRect(brush = glowBL)
                        drawRect(brush = glowBR)
                        drawRoundRect(brush = brassGrad, topLeft = feltTopLeft, size = feltSize, cornerRadius = outerCorner, style = outerStroke)
                        drawRoundRect(
                            color = FootballTablePalette.BrassBright.copy(alpha = 0.25f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { pos ->
                            drawCircle(color = FootballTablePalette.BrassDeep, radius = rivetRadius + 0.8f, center = pos)
                            drawCircle(color = FootballTablePalette.BrassBright, radius = rivetRadius, center = pos)
                        }
                    }
                },
            content = content,
        )
    }
}

/**
 * لایه استاتیک کش‌شده (`drawWithCache`) زمین فوتبال انگشتی:
 * قاب چوب گردو و زه برنجی دور زمین، چمن راه‌راه مخملی (یا پیست یخی)، خطوط گچی، محوطه جریمه،
 * ربع‌دایره‌های کرنر، جیب دروازه و تیرک‌های برنجی با صفر تخصیص حافظه در حین شوت ۶۰ فریم بر ثانیه!
 */
@Composable
internal fun FootballPitchStaticLayer(
    viewport: FootballPitchViewport,
    isIce: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val frameTl = viewport.toScreen(-38f, -102f)
                val frameBr = viewport.toScreen(1038f, 1622f)
                val frameSize = Size(frameBr.x - frameTl.x, frameBr.y - frameTl.y)
                val frameCorner = CornerRadius(viewport.len(42f))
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
                    moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y)
                    lineTo(p4.x, p4.y); lineTo(p5.x, p5.y); lineTo(p6.x, p6.y); lineTo(p7.x, p7.y)
                    close()
                }

                val apronBrush = Brush.verticalGradient(
                    colors = if (isIce) {
                        listOf(Color(0xFF0C4A6E), Color(0xFF082F49), Color(0xFF0C4A6E))
                    } else {
                        listOf(Color(0xFF3A2313), Color(0xFF21130A), Color(0xFF3A2313))
                    }
                )
                val brassTrimBrush = Brush.linearGradient(
                    colors = if (isIce) {
                        listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0284C7))
                    } else {
                        listOf(FootballTablePalette.BrassBright, FootballTablePalette.BrassMid, FootballTablePalette.BrassDeep, FootballTablePalette.BrassMid)
                    }
                )
                val pitchBaseBrush = Brush.verticalGradient(
                    colors = if (isIce) {
                        listOf(Color(0xFFBAE6FD), Color(0xFFE0F2FE), Color(0xFFBAE6FD))
                    } else {
                        listOf(Color(0xFF157B3A), Color(0xFF199E49), Color(0xFF157B3A))
                    }
                )
                val center = viewport.toScreen(FootballConstants.CENTER_X.toFloat(), FootballConstants.CENTER_Y.toFloat())
                val floodlightBrush = Brush.radialGradient(
                    colors = if (isIce) {
                        listOf(Color.White.copy(alpha = 0.40f), Color.Transparent)
                    } else {
                        listOf(Color(0xFFFEF08A).copy(alpha = 0.14f), Color.Transparent)
                    },
                    center = center,
                    radius = viewport.len(560f),
                )

                val borderPath = Path().apply {
                    val p0 = viewport.toScreen(bevel, 0f)
                    val p1 = viewport.toScreen(FootballConstants.GOAL_LEFT.toFloat(), 0f)
                    moveTo(p0.x, p0.y); lineTo(p1.x, p1.y)
                    val rStart = viewport.toScreen(FootballConstants.GOAL_RIGHT.toFloat(), 0f)
                    moveTo(rStart.x, rStart.y)
                    listOf(
                        (FootballConstants.PITCH_WIDTH - bevel) to 0f,
                        FootballConstants.PITCH_WIDTH.toFloat() to bevel,
                        FootballConstants.PITCH_WIDTH.toFloat() to (FootballConstants.PITCH_HEIGHT - bevel),
                        (FootballConstants.PITCH_WIDTH - bevel) to FootballConstants.PITCH_HEIGHT.toFloat(),
                        FootballConstants.GOAL_RIGHT.toFloat() to FootballConstants.PITCH_HEIGHT.toFloat()
                    ).forEach { (x, y) ->
                        val s = viewport.toScreen(x, y)
                        lineTo(s.x, s.y)
                    }
                    val bStart = viewport.toScreen(FootballConstants.GOAL_LEFT.toFloat(), FootballConstants.PITCH_HEIGHT.toFloat())
                    moveTo(bStart.x, bStart.y)
                    listOf(
                        bevel to FootballConstants.PITCH_HEIGHT.toFloat(),
                        0f to (FootballConstants.PITCH_HEIGHT - bevel),
                        0f to bevel,
                        bevel to 0f
                    ).forEach { (x, y) ->
                        val s = viewport.toScreen(x, y)
                        lineTo(s.x, s.y)
                    }
                }

                val goalLineDash = PathEffect.dashPathEffect(floatArrayOf(viewport.len(14f), viewport.len(10f)))
                val borderStroke = Stroke(width = viewport.len(7f), cap = StrokeCap.Round)
                val lineCol = if (isIce) Color(0xFF0284C7).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.88f)
                val accentCol = if (isIce) Color(0xFFDC2626).copy(alpha = 0.56f) else Color.White.copy(alpha = 0.88f)
                val sw = viewport.len(7f)

                val topPocketPath = buildGoalFramePath(viewport, isTop = true)
                val bottomPocketPath = buildGoalFramePath(viewport, isTop = false)
                val frameStroke = Stroke(width = viewport.len(10f), cap = StrokeCap.Round)
                val postRimStroke = Stroke(width = viewport.len(2.8f))

                onDrawBehind {
                    // ۱) قاب بیرونی چوب گردو و زه برنجی استادیوم
                    drawRoundRect(
                        color = Color(0x70000000),
                        topLeft = Offset(frameTl.x + viewport.len(6f), frameTl.y + viewport.len(10f)),
                        size = frameSize,
                        cornerRadius = frameCorner,
                    )
                    drawRoundRect(brush = apronBrush, topLeft = frameTl, size = frameSize, cornerRadius = frameCorner)
                    drawRoundRect(
                        brush = brassTrimBrush,
                        topLeft = frameTl,
                        size = frameSize,
                        cornerRadius = frameCorner,
                        style = Stroke(width = viewport.len(6.5f)),
                    )

                    // ۲) حاشیه تیره زمین و چمن مخملی راه‌راه
                    val pTl = viewport.toScreen(0f, 0f)
                    val pBr = viewport.toScreen(FootballConstants.PITCH_WIDTH.toFloat(), FootballConstants.PITCH_HEIGHT.toFloat())
                    drawRoundRect(
                        color = if (isIce) Color(0xFF075985) else Color(0xFF064E3B),
                        topLeft = Offset(pTl.x - viewport.len(14f), pTl.y - viewport.len(14f)),
                        size = Size((pBr.x - pTl.x) + viewport.len(28f), (pBr.y - pTl.y) + viewport.len(28f)),
                        cornerRadius = CornerRadius(viewport.len(24f)),
                    )
                    drawPath(path = fieldPath, brush = pitchBaseBrush)

                    val stripeCount = 10
                    val stripeH = FootballConstants.PITCH_HEIGHT.toFloat() / stripeCount
                    val stripeColor = if (isIce) Color(0xFF7DD3FC).copy(alpha = 0.28f) else Color(0xFF0B5A2C).copy(alpha = 0.34f)
                    for (i in 0 until stripeCount step 2) {
                        val sTl = viewport.toScreen(0f, i * stripeH)
                        val sBr = viewport.toScreen(FootballConstants.PITCH_WIDTH.toFloat(), (i + 1) * stripeH)
                        drawRect(color = stripeColor, topLeft = sTl, size = Size(sBr.x - sTl.x, sBr.y - sTl.y))
                    }
                    drawCircle(brush = floodlightBrush, center = center, radius = viewport.len(560f))

                    if (isIce) {
                        val streakCol = Color.White.copy(alpha = 0.22f)
                        drawLine(streakCol, viewport.toScreen(80f, 360f), viewport.toScreen(480f, 120f), viewport.len(18f), StrokeCap.Round)
                        drawLine(streakCol, viewport.toScreen(540f, 1340f), viewport.toScreen(930f, 1080f), viewport.len(22f), StrokeCap.Round)
                    }

                    // ۳) خطوط گچی استادیوم (دایره میانه، محوطه جریمه، نقطه پنالتی، خط دروازه)
                    drawPath(path = borderPath, color = lineCol, style = borderStroke)
                    drawLine(accentCol, viewport.toScreen(0f, FootballConstants.HALF_HEIGHT.toFloat()), viewport.toScreen(FootballConstants.PITCH_WIDTH.toFloat(), FootballConstants.HALF_HEIGHT.toFloat()), sw)
                    drawCircle(lineCol, viewport.len(FootballConstants.CENTER_CIRCLE_RADIUS.toFloat()), center, style = Stroke(width = sw))
                    drawCircle(accentCol, viewport.len(13f), center)

                    val penW = 600f
                    val penH = 230f
                    val goalBoxW = 360f
                    val goalBoxH = 92f
                    val penLeft = (FootballConstants.PITCH_WIDTH - penW) / 2f
                    val gbLeft = (FootballConstants.PITCH_WIDTH - goalBoxW) / 2f

                    drawRect(lineCol, viewport.toScreen(penLeft, 0f), Size(viewport.len(penW), viewport.len(penH)), style = Stroke(width = sw * 0.9f))
                    drawRect(lineCol, viewport.toScreen(gbLeft, 0f), Size(viewport.len(goalBoxW), viewport.len(goalBoxH)), style = Stroke(width = sw * 0.85f))
                    drawCircle(lineCol, viewport.len(9f), viewport.toScreen(500f, 175f))

                    drawRect(lineCol, viewport.toScreen(penLeft, FootballConstants.PITCH_HEIGHT - penH), Size(viewport.len(penW), viewport.len(penH)), style = Stroke(width = sw * 0.9f))
                    drawRect(lineCol, viewport.toScreen(gbLeft, FootballConstants.PITCH_HEIGHT - goalBoxH), Size(viewport.len(goalBoxW), viewport.len(goalBoxH)), style = Stroke(width = sw * 0.85f))
                    drawCircle(lineCol, viewport.len(9f), viewport.toScreen(500f, FootballConstants.PITCH_HEIGHT - 175f))

                    drawLine(lineCol.copy(alpha = 0.65f), viewport.toScreen(FootballConstants.GOAL_LEFT.toFloat(), 0f), viewport.toScreen(FootballConstants.GOAL_RIGHT.toFloat(), 0f), sw * 0.7f, pathEffect = goalLineDash)
                    drawLine(lineCol.copy(alpha = 0.65f), viewport.toScreen(FootballConstants.GOAL_LEFT.toFloat(), FootballConstants.PITCH_HEIGHT.toFloat()), viewport.toScreen(FootballConstants.GOAL_RIGHT.toFloat(), FootballConstants.PITCH_HEIGHT.toFloat()), sw * 0.7f, pathEffect = goalLineDash)

                    // ۴) جیب دروازه و قاب فلزی-برنجی
                    drawGoalPocketBackdrop(viewport, isTop = true, isIce = isIce)
                    drawGoalPocketBackdrop(viewport, isTop = false, isIce = isIce)
                    drawPath(topPocketPath, color = if (isIce) Color(0xFFE0F2FE) else Color(0xFFF5E6C4), style = frameStroke)
                    drawPath(bottomPocketPath, color = if (isIce) Color(0xFFE0F2FE) else Color(0xFFF5E6C4), style = frameStroke)

                    // ۵) تیرک‌های دروازه برنجی-فلزی سه‌بعدی
                    val pr = viewport.len(FootballConstants.GOALPOST_RADIUS.toFloat())
                    for ((lx, ly) in FootballPhysicsEngine.goalpostsLogical) {
                        val c = viewport.toScreen(lx, ly)
                        drawCircle(Color(0x66000000), pr * 1.12f, Offset(c.x + viewport.len(3f), c.y + viewport.len(5f)))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = if (isIce) {
                                    listOf(Color.White, Color(0xFFBAE6FD), Color(0xFF0369A1))
                                } else {
                                    listOf(Color(0xFFFFF8DC), FootballTablePalette.BrassBright, FootballTablePalette.BrassDeep)
                                },
                                center = Offset(c.x - pr * 0.3f, c.y - pr * 0.3f),
                                radius = pr * 1.4f,
                            ),
                            radius = pr,
                            center = c,
                        )
                        drawCircle(Color(0xFF0F172A).copy(alpha = 0.45f), pr, c, style = postRimStroke)
                    }
                }
            },
    )
}

private fun buildGoalFramePath(viewport: FootballPitchViewport, isTop: Boolean): Path {
    val gLeft = FootballConstants.GOAL_LEFT.toFloat()
    val gRight = FootballConstants.GOAL_RIGHT.toFloat()
    val y0 = if (isTop) -FootballConstants.GOAL_DEPTH.toFloat() else FootballConstants.PITCH_HEIGHT.toFloat()
    val y1 = if (isTop) 0f else (FootballConstants.PITCH_HEIGHT + FootballConstants.GOAL_DEPTH).toFloat()
    return Path().apply {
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
}

private fun DrawScope.drawGoalPocketBackdrop(
    viewport: FootballPitchViewport,
    isTop: Boolean,
    isIce: Boolean,
) {
    val gLeft = FootballConstants.GOAL_LEFT.toFloat()
    val gRight = FootballConstants.GOAL_RIGHT.toFloat()
    val y0 = if (isTop) -FootballConstants.GOAL_DEPTH.toFloat() else FootballConstants.PITCH_HEIGHT.toFloat()
    val y1 = if (isTop) 0f else (FootballConstants.PITCH_HEIGHT + FootballConstants.GOAL_DEPTH).toFloat()
    val tl = viewport.toScreen(gLeft, y0)
    val br = viewport.toScreen(gRight, y1)
    drawRect(
        brush = Brush.verticalGradient(
            colors = if (isTop) {
                listOf(Color(0xDD020617), if (isIce) Color(0x88075985) else Color(0x88052E16))
            } else {
                listOf(if (isIce) Color(0x88075985) else Color(0x88052E16), Color(0xDD020617))
            }
        ),
        topLeft = tl,
        size = Size(br.x - tl.x, br.y - tl.y),
    )
    // تور بافته ظریف استاتیک (حالت آرام)
    val netColor = Color.White.copy(alpha = 0.42f)
    val cols = 12
    val rows = 4
    for (c in 0..cols) {
        val lx = gLeft + (c.toFloat() / cols) * FootballConstants.GOAL_WIDTH
        drawLine(netColor, viewport.toScreen(lx, y0), viewport.toScreen(lx, y1), viewport.len(2.2f))
    }
    for (r in 0..rows) {
        val ly = y0 + (r.toFloat() / rows) * FootballConstants.GOAL_DEPTH
        drawLine(netColor, viewport.toScreen(gLeft, ly), viewport.toScreen(gRight, ly), viewport.len(2.2f))
    }
}

/**
 * لایه تیره مستقل (sibling) برای پنجره‌های کمکی درون‌درختی بدون ادغام Semantics.
 */
@Composable
internal fun FootballSiblingModalOverlay(
    onDismiss: () -> Unit,
    maxWidth: Dp = 620.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    // Separate sibling scrim to preserve unmerged Compose semantics
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(30f)
            .background(Color(0xBC060403))
            .pointerInput(onDismiss) {
                detectTapGestures { onDismiss() }
            },
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(31f)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .heightIn(max = 380.dp),
            shape = RoundedCornerShape(22.dp),
            color = FootballTablePalette.WalnutCard,
            border = BorderStroke(2.dp, fbBrassBorderBrush()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                content = content,
            )
        }
    }
}
