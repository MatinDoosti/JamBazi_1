package com.example.ui.uno

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.DrawableRes
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.uno.UnoCardColor
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.UnoBlueVivid
import com.example.ui.theme.UnoGreenVivid
import com.example.ui.theme.UnoPenaltyCrimson
import com.example.ui.theme.UnoRedVivid
import com.example.ui.theme.UnoYellowVivid

/**
 * پالت میز فیزیکی مخمل آبی-نیلی نیمه‌شب و برنج برس‌خورده برای آرنای مدرن «اونو» و «هفت خبیث».
 */
internal object UnoPalette {
    val WalnutDeep = Color(0xFF0A0D18)
    val WalnutCard = Color(0xFA12172A)
    val WalnutCardInner = Color(0xEB0B1020)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    val RoyalFeltCenter = Color(0xFF213358)
    val RoyalFeltMid = Color(0xFF13203C)
    val RoyalFeltEdge = Color(0xFF070D1D)

    val FlipFeltCenter = Color(0xFF331A4A)
    val FlipFeltMid = Color(0xFF1B0E2A)
    val FlipFeltEdge = Color(0xFF090412)

    val EmeraldAccent = Color(0xFF0E7A56)
    val EmeraldBright = Color(0xFF6EE7B7)

    val PenaltyRed = UnoPenaltyCrimson
    val PenaltyRedDeep = Color(0xFF6E0B14)

    val ObsidianPlaque = Color(0xE00A1020)
    val IvoryCream = Color(0xFFFFF5DF)
    val TextMutedWarm = Color(0xFFD9CEB8)
    val BurgundyButton = Color(0xFF7D1628)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد و نشانه‌ها (مثل `+2` یا `+۴`) درون متن فارسی RTL. */
internal fun unoBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val UnoTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

internal fun unoTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = UnoTightLineHeightStyle
)

internal fun unoBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(UnoPalette.BrassBright, UnoPalette.BrassMid, UnoPalette.BrassDeep, UnoPalette.BrassMid)
)

/**
 * افکت درخشش ضربان‌دار طلایی در فاز ترسیم (بدون تخصیص مجدد Layout و بدون `shadowElevation` سنگین)
 * برای کارت‌های قابل بازی/انباشت روی میز آرنا.
 */
@Composable
internal fun Modifier.arenaPlayableGlow(
    active: Boolean,
    cornerRadius: Dp,
    glowColor: Color = UnoPalette.BrassBright
): Modifier {
    if (!active) return this
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val pulseAlpha = if (animationsEnabled && !GamePacingConfig.instantForTests) {
        val transition = rememberInfiniteTransition(label = "arenaPlayableGlow")
        val v by transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "arenaPlayableGlowAlpha"
        )
        v
    } else {
        0.52f
    }
    return this.drawWithContent {
        val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
        val pad = 2.dp.toPx()
        drawRoundRect(
            color = glowColor.copy(alpha = pulseAlpha * 0.45f),
            topLeft = Offset(-pad, -pad),
            size = Size(size.width + pad * 2f, size.height + pad * 2f),
            cornerRadius = cr,
            style = Stroke(width = 3.2.dp.toPx())
        )
        drawContent()
        drawRoundRect(
            color = glowColor.copy(alpha = pulseAlpha),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = cr,
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
}

/**
 * نوع رویداد اکشن برای نمایش نشان ضربه‌ای غیراشغال‌کننده (draw/layer-phase) روی میز آرنا.
 */
internal data class ArenaImpactEvent(
    val key: String,
    @DrawableRes val iconRes: Int,
    val labelFa: String,
    val accentColor: Color,
    val spinIcon: Boolean = false,
    val flipHorizontal: Boolean = false
)

/**
 * نشان انیمیشنی سبک و غیرمسدودکننده برای رویدادهای ویژه (برگشت، پرش، تغییر رنگ/خال، جریمه انباشتی، فلیپ و ۷-۰).
 * کاملاً مقیاس‌پذیر با `LocalGameAnimationSpeed` و خاموش در `GamePacingConfig.instantForTests = true`.
 */
@Composable
internal fun ArenaActionImpactOverlay(
    event: ArenaImpactEvent?,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    if (event == null) return
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    if (!animationsEnabled || GamePacingConfig.instantForTests) return

    val progress = remember(event.key) { Animatable(0f) }
    val popScale = remember(event.key) { Animatable(0.6f) }
    LaunchedEffect(event.key, animSpeed) {
        val totalMs = animSpeed.scaleDurationMs(760).coerceAtLeast(320)
        progress.snapTo(0f)
        popScale.snapTo(0.55f)
        popScale.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = totalMs, easing = FastOutSlowInEasing)
        )
    }

    val t = progress.value
    if (t >= 0.99f) return
    val alpha = when {
        t < 0.72f -> 1f
        else -> ((1f - t) / 0.28f).coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                scaleX = popScale.value
                scaleY = popScale.value
                if (event.flipHorizontal) {
                    rotationY = (1f - (t * 2.2f).coerceAtMost(1f)) * 180f
                    cameraDistance = 12f * density
                }
                translationY = -(t * 18f * density)
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = UnoPalette.ObsidianPlaque,
            border = BorderStroke(1.5.dp, event.accentColor.copy(alpha = 0.92f))
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 11.dp else 15.dp,
                    vertical = if (compact) 5.dp else 7.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Image(
                    painter = painterResource(id = event.iconRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(if (compact) 26.dp else 34.dp)
                        .graphicsLayer {
                            if (event.spinIcon) {
                                rotationZ = t * 540f
                            }
                        }
                )
                Text(
                    text = event.labelFa,
                    style = unoTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        if (compact) 12.sp else 14.5.sp,
                        if (compact) 14.sp else 17.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = UnoPalette.IvoryCream,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * قاب میز آرنای مدرن مخمل آبی-نیلی نیمه‌شب (`bg_uno_arena_table.webp`) برای بازی اونو:
 * - در سمت تاریک Uno Flip، پوشش بنفش-ابسیدین غنی می‌گیرد
 * - نور شعاعی رنگ فعال میز / هشدار جریمه / درخشش پیروزی و زه برنجی دوگانه در `drawWithCache`
 * - در صورت انتخاب تم دلخواه کاربر، از [GameTableBackground] با رعایت override استفاده می‌کند.
 */
@Composable
fun UnoWoodFeltTableShell(
    modifier: Modifier = Modifier,
    victoryGlow: Boolean = false,
    penaltyActive: Boolean = false,
    isDarkFlipSide: Boolean = false,
    activeColorTint: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.CASINO_FELT_BURGUNDY,
            respectTableThemeOverride = true,
            showInnerTrim = true,
            modifier = modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val inset = 7.dp.toPx()
                        val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        val brassStroke = Stroke(width = 1.dp.toPx())
                        val brassColor = when {
                            penaltyActive -> UnoPalette.PenaltyRed.copy(alpha = 0.78f)
                            victoryGlow -> UnoPalette.BrassBright.copy(alpha = 0.72f)
                            else -> UnoPalette.BrassMid.copy(alpha = 0.50f)
                        }
                        onDrawBehind {
                            drawRoundRect(
                                color = brassColor,
                                topLeft = Offset(inset, inset),
                                size = Size(
                                    (size.width - inset * 2f).coerceAtLeast(1f),
                                    (size.height - inset * 2f).coerceAtLeast(1f)
                                ),
                                cornerRadius = corner,
                                style = brassStroke
                            )
                        }
                    },
                content = content
            )
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UnoPalette.WalnutDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_uno_arena_table),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val minDim = minOf(w, h)
                    val maxDim = maxOf(w, h)
                    val outerRail = (minDim * 0.020f).coerceIn(5.dp.toPx(), 10.dp.toPx())
                    val feltTopLeft = Offset(outerRail, outerRail)
                    val feltSize = Size(
                        (w - outerRail * 2f).coerceAtLeast(1f),
                        (h - outerRail * 2f).coerceAtLeast(1f)
                    )
                    val feltCorner = CornerRadius(
                        (minDim * 0.045f).coerceIn(12.dp.toPx(), 24.dp.toPx())
                    )
                    val flipOverlayBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x523B1759),
                            Color(0x881A0B2B),
                            Color(0xB8080312)
                        ),
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = maxDim * 0.68f
                    )
                    val lampBrush = Brush.radialGradient(
                        colors = when {
                            victoryGlow -> listOf(Color(0x56FDE68A), Color(0x22E5A408), Color.Transparent)
                            penaltyActive -> listOf(Color(0x4EC81E2B), Color(0x1AC81E2B), Color.Transparent)
                            activeColorTint != Color.Transparent -> listOf(activeColorTint.copy(alpha = 0.22f), Color.Transparent)
                            else -> listOf(Color(0x22FFF3CC), Color.Transparent)
                        },
                        center = Offset(w * 0.5f, h * 0.44f),
                        radius = minDim * 0.82f
                    )
                    val vignetteBrush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x6B020510)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxDim * 0.70f
                    )
                    val railBrush = Brush.linearGradient(
                        colors = if (penaltyActive) {
                            listOf(
                                UnoPalette.PenaltyRed.copy(alpha = 0.90f),
                                UnoPalette.BrassBright.copy(alpha = 0.90f),
                                UnoPalette.PenaltyRed.copy(alpha = 0.90f)
                            )
                        } else {
                            listOf(
                                UnoPalette.BrassDeep.copy(alpha = 0.78f),
                                UnoPalette.BrassBright.copy(alpha = 0.88f),
                                UnoPalette.BrassMid.copy(alpha = 0.76f),
                                UnoPalette.BrassDeep.copy(alpha = 0.78f)
                            )
                        },
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    val innerStroke = Stroke(width = 1.2.dp.toPx())

                    onDrawBehind {
                        if (isDarkFlipSide) {
                            drawRect(brush = flipOverlayBrush)
                        }
                        drawRect(brush = vignetteBrush)
                        drawRect(brush = lampBrush)
                        drawRoundRect(
                            brush = railBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                            style = innerStroke
                        )
                    }
                },
            content = content
        )
    }
}

/**
 * نشانه هندسی متمایز برای تشخیص راحت رنگ‌ها (مناسب افراد دچار کوررنگی).
 */
@Composable
internal fun UnoColorBlindShapeGlyph(
    color: UnoCardColor?,
    tint: Color,
    sizeDp: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = minOf(w, h) * 0.42f
        val stroke = Stroke(width = (r * 0.30f).coerceAtLeast(1.1f), cap = StrokeCap.Round)

        when (color) {
            UnoCardColor.RED -> {
                val path = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(path = path, color = tint)
            }
            UnoCardColor.BLUE -> {
                drawCircle(color = tint, radius = r * 0.88f, center = Offset(cx, cy))
            }
            UnoCardColor.YELLOW -> {
                val path = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy + r * 0.82f)
                    lineTo(cx - r, cy + r * 0.82f)
                    close()
                }
                drawPath(path = path, color = tint)
            }
            UnoCardColor.GREEN -> {
                val sq = r * 1.52f
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - sq * 0.5f, cy - sq * 0.5f),
                    size = Size(sq, sq),
                    cornerRadius = CornerRadius(r * 0.28f, r * 0.28f)
                )
            }
            UnoCardColor.PINK -> {
                val path = Path().apply {
                    moveTo(cx, cy + r * 0.9f)
                    cubicTo(cx - r * 1.25f, cy + r * 0.05f, cx - r * 0.75f, cy - r * 1.0f, cx, cy - r * 0.28f)
                    cubicTo(cx + r * 0.75f, cy - r * 1.0f, cx + r * 1.25f, cy + r * 0.05f, cx, cy + r * 0.9f)
                    close()
                }
                drawPath(path = path, color = tint)
            }
            UnoCardColor.TEAL -> {
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.9f, cy - r * 0.55f),
                    size = Size(r * 1.8f, r * 0.9f),
                    style = stroke
                )
                drawArc(
                    color = tint,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.9f, cy - r * 0.25f),
                    size = Size(r * 1.8f, r * 0.9f),
                    style = stroke
                )
            }
            UnoCardColor.ORANGE -> {
                val path = Path().apply {
                    for (i in 0 until 6) {
                        val rad = Math.toRadians((i * 60 - 30).toDouble())
                        val px = cx + kotlin.math.cos(rad).toFloat() * r
                        val py = cy + kotlin.math.sin(rad).toFloat() * r
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(path = path, color = tint)
            }
            UnoCardColor.PURPLE -> {
                drawCircle(color = tint, radius = r * 0.88f, center = Offset(cx, cy), style = stroke)
                drawCircle(color = tint, radius = r * 0.34f, center = Offset(cx, cy))
            }
            UnoCardColor.WILD, null -> {
                val rect = Rect(cx - r, cy - r, cx + r, cy + r)
                val colors = listOf(UnoRedVivid, UnoBlueVivid, UnoYellowVivid, UnoGreenVivid)
                colors.forEachIndexed { idx, fill ->
                    drawArc(
                        color = fill,
                        startAngle = idx * 90f,
                        sweepAngle = 90f,
                        useCenter = true,
                        topLeft = rect.topLeft,
                        size = rect.size
                    )
                }
                drawCircle(color = Color.White, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
            }
        }
    }
}

/**
 * حلقه جهت چرخش آرنا (`ic_uno_reverse_ring.webp`) با چرخش روان فاز لایه در جهت واقعی بازی
 * + کمان رنگی مطابق رنگ فعال میز.
 */
@Composable
internal fun UnoDirectionArcRing(
    diameter: Dp,
    clockwise: Boolean,
    penaltyActive: Boolean,
    activeColorTint: Color,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val spinDeg = if (animationsEnabled && !GamePacingConfig.instantForTests) {
        val periodMs = animSpeed.scaleDurationMs(if (penaltyActive) 9000 else 16000)
            .coerceAtLeast(3000)
        val transition = rememberInfiniteTransition(label = "unoArenaRingSpin")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = periodMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "unoArenaRingAngle"
        )
        if (clockwise) value else -value
    } else {
        0f
    }

    val arcColor = when {
        penaltyActive -> UnoPalette.PenaltyRed.copy(alpha = 0.56f)
        activeColorTint != Color.Transparent -> activeColorTint.copy(alpha = 0.40f)
        else -> UnoPalette.BrassBright.copy(alpha = 0.30f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(diameter)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_uno_reverse_ring),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            alpha = if (penaltyActive) 0.30f else 0.22f,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = spinDeg
                    scaleX = if (clockwise) 1f else -1f
                }
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.47f
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val topLeft = Offset(cx - r, cy - r)
            val arcSize = Size(r * 2f, r * 2f)
            val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            val startA = -125f
            val sweepA = 70f
            drawArc(
                color = arcColor,
                startAngle = startA,
                sweepAngle = sweepA,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            drawArc(
                color = arcColor,
                startAngle = startA + 180f,
                sweepAngle = sweepA,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )

            fun drawArrowHead(angleDeg: Float) {
                val rad = Math.toRadians(angleDeg.toDouble())
                val tx = cx + kotlin.math.cos(rad).toFloat() * r
                val ty = cy + kotlin.math.sin(rad).toFloat() * r
                val sign = if (clockwise) 1f else -1f
                val tangentX = -kotlin.math.sin(rad).toFloat() * sign
                val tangentY = kotlin.math.cos(rad).toFloat() * sign
                val normalX = kotlin.math.cos(rad).toFloat()
                val normalY = kotlin.math.sin(rad).toFloat()
                val headLen = 5.5.dp.toPx()
                val headWing = 3.dp.toPx()
                val p = Path().apply {
                    moveTo(tx + tangentX * headLen * 0.6f, ty + tangentY * headLen * 0.6f)
                    lineTo(tx - tangentX * headLen * 0.5f + normalX * headWing, ty - tangentY * headLen * 0.5f + normalY * headWing)
                    lineTo(tx - tangentX * headLen * 0.5f - normalX * headWing, ty - tangentY * headLen * 0.5f - normalY * headWing)
                    close()
                }
                drawPath(path = p, color = arcColor.copy(alpha = (arcColor.alpha + 0.28f).coerceAtMost(0.95f)))
            }

            drawArrowHead(if (clockwise) startA + sweepA else startA)
            drawArrowHead(if (clockwise) startA + 180f + sweepA else startA + 180f)
        }
    }
}

/**
 * مدالیون برجسته برنجی/میناکاری رنگ فعال میز با نشانه هندسی متمایز برای خوانایی حداکثری.
 */
@Composable
internal fun UnoActiveColorMedallion(
    color: UnoCardColor?,
    isAllWild: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val style = unoColorStyle(color)
    val label = when {
        isAllWild || color == UnoCardColor.WILD -> "رنگ فعال: آزاد"
        color != null -> "رنگ فعال: ${color.titleFa}"
        else -> "انتخاب رنگ شروع"
    }
    Surface(
        shape = CircleShape,
        color = if (color == null || isAllWild || color == UnoCardColor.WILD) {
            UnoPalette.ObsidianPlaque
        } else {
            style.fill
        },
        border = BorderStroke(if (compact) 1.3.dp else 1.6.dp, unoBrassBorderBrush()),
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(max = if (compact) 26.dp else 32.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 2.5.dp else 3.5.dp
            )
        ) {
            val glyphTint = if (color == null || isAllWild || color == UnoCardColor.WILD) {
                UnoPalette.BrassBright
            } else {
                style.onFill
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (compact) 15.dp else 18.dp)
                    .background(
                        if (color == UnoCardColor.YELLOW) Color.Black.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.24f),
                        CircleShape
                    )
            ) {
                UnoColorBlindShapeGlyph(
                    color = if (isAllWild) UnoCardColor.WILD else color,
                    tint = glyphTint,
                    sizeDp = if (compact) 10.dp else 12.dp
                )
            }
            Text(
                text = label,
                style = unoTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    if (compact) 9.5.sp else 11.sp,
                    if (compact) 11.sp else 13.sp
                ),
                fontWeight = FontWeight.Black,
                color = glyphTint,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * نشانگر قرمز ضربان‌دار جریمه انباشته‌شده اونو با اسپرایت انفجار جریمه (`ic_uno_penalty_burst.webp`).
 */
@Composable
internal fun UnoPenaltyStackPill(
    pendingCount: Int,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val pulseScale = if (animationsEnabled && !GamePacingConfig.instantForTests) {
        val transition = rememberInfiniteTransition(label = "unoPenaltyPulse")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "unoPenaltyScale"
        )
        value
    } else {
        1f
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = UnoPalette.PenaltyRed,
        border = BorderStroke(1.3.dp, UnoPalette.BrassBright),
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(max = if (compact) 26.dp else 30.dp)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .semantics(mergeDescendants = true) {
                contentDescription = "جریمه انباشته +${PersianDigits.format(pendingCount)} کارت"
            }
    ) {
        Row(
            modifier = Modifier
                .background(Brush.horizontalGradient(listOf(UnoPalette.PenaltyRedDeep, UnoPalette.PenaltyRed)))
                .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 2.5.dp else 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_uno_penalty_burst),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (compact) 14.dp else 17.dp)
            )
            Text(
                text = "${unoBidiIsolate("+${PersianDigits.format(pendingCount)}")} کارت",
                style = unoTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    if (compact) 9.5.sp else 11.sp,
                    if (compact) 11.sp else 13.sp
                ),
                fontWeight = FontWeight.Black,
                color = UnoPalette.IvoryCream,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * نشانگر جهت چرخش نوبت (ساعت‌گرد / پادساعت‌گرد) با قاب برنجی.
 */
@Composable
internal fun UnoDirectionPill(
    clockwise: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = UnoPalette.ObsidianPlaque,
        border = BorderStroke(0.9.dp, UnoPalette.BrassMid.copy(alpha = 0.62f)),
        modifier = modifier
            .heightIn(max = if (compact) 24.dp else 28.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = if (clockwise) "جهت ساعت‌گرد" else "جهت پادساعت‌گرد"
            }
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Icon(
                    imageVector = if (clockwise) {
                        Icons.AutoMirrored.Filled.RotateRight
                    } else {
                        Icons.AutoMirrored.Filled.RotateLeft
                    },
                    contentDescription = null,
                    tint = UnoPalette.BrassBright,
                    modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                )
            }
            if (!compact) {
                Text(
                    text = if (clockwise) "ساعت‌گرد" else "پادساعت‌گرد",
                    style = unoTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        10.5.sp,
                        12.5.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = UnoPalette.IvoryCream,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * پلاک جمع‌وجور راند و حالت بازی در بالای میز با ایزوله‌سازی BiDi.
 */
@Composable
internal fun UnoCompactRoundPlaque(
    roundIndex: Int,
    modeTitle: String,
    scoreLabel: String,
    compact: Boolean,
    landscape: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = UnoPalette.ObsidianPlaque,
        border = BorderStroke(0.9.dp, UnoPalette.BrassMid.copy(alpha = 0.62f)),
        modifier = modifier.heightIn(max = if (landscape) 30.dp else if (compact) 28.dp else 36.dp)
    ) {
        val text = if (compact) {
            "اونو • راند ${unoBidiIsolate(PersianDigits.format(roundIndex))}"
        } else {
            "اونو • راند ${unoBidiIsolate(PersianDigits.format(roundIndex))} • $modeTitle • $scoreLabel"
        }
        Text(
            text = text,
            style = unoTightTextStyle(
                MaterialTheme.typography.labelSmall,
                if (compact) 9.5.sp else 11.sp,
                if (compact) 11.5.sp else 13.5.sp
            ),
            fontWeight = FontWeight.Bold,
            color = UnoPalette.IvoryCream,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
        )
    }
}

/**
 * دکمه برجسته «اونو!» با آیکون بلندگوی سه‌بعدی (`ic_uno_callout_megaphone.webp`) و بدون `shadowElevation`.
 */
@Composable
internal fun UnoShoutBadgeButton(
    onClick: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val pulseScale = if (animationsEnabled && !GamePacingConfig.instantForTests) {
        val transition = rememberInfiniteTransition(label = "unoShoutPulse")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 580, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "unoShoutScale"
        )
        value
    } else {
        1f
    }

    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = UnoRedVivid,
            contentColor = UnoYellowVivid
        ),
        border = BorderStroke(1.5.dp, UnoYellowVivid),
        shape = RoundedCornerShape(12.dp),
        elevation = null,
        contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 12.dp, vertical = 4.dp),
        modifier = modifier
            .heightIn(min = if (compact) 36.dp else 40.dp)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_uno_callout_megaphone),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(if (compact) 18.dp else 21.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "اونو!",
            style = unoTightTextStyle(
                MaterialTheme.typography.labelMedium,
                if (compact) 11.sp else 12.5.sp,
                if (compact) 13.sp else 14.5.sp
            ),
            fontWeight = FontWeight.Black,
            color = UnoYellowVivid,
            maxLines = 1,
            softWrap = false
        )
    }
}
