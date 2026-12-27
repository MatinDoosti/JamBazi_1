package com.example.ui.haftkhabis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight

/**
 * پالت میز ورق چوب گردو و مخمل فیروزه‌ای-یَشمی «هفت خبیث»:
 * قاب گردوی کهنه، زه برنجی دوبل، مخمل عمیق، پلاک ابسیدین، قرمز جریمه ۷ و عاج گرم.
 */
internal object HkPalette {
    val WalnutDeep = Color(0xFF1A0E07)
    val WalnutCard = Color(0xFA1E120B)
    val WalnutCardInner = Color(0xE8140C08)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    val TealFeltCenter = Color(0xFF165B54)
    val TealFeltMid = Color(0xFF0C3E3A)
    val TealFeltEdge = Color(0xFF051D1C)

    val BurgundyCore = Color(0xFF6F1624)
    val BurgundyEdge = Color(0xFF340911)

    val PenaltyRed = Color(0xFFC81E2B)
    val PenaltyRedDeep = Color(0xFF6D0B14)

    val EmeraldAccent = Color(0xFF0E7A56)
    val EmeraldBright = Color(0xFF6EE7B7)

    val ObsidianPlaque = Color(0xDE0E1514)
    val IvoryCream = Color(0xFFFFF4DC)
    val IvoryButton = Color(0xFFF8EED8)
    val TextMutedWarm = Color(0xFFD8CCB4)

    val SuitCrimson = Color(0xFFC81E2B)
    val SuitCrimsonBright = Color(0xFFFF8282)
    val SuitEbony = Color(0xFF161B24)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد و نسبت‌ها (مثل `+۴` یا `۱۲/۱۰۰`) درون متن فارسی RTL. */
internal fun hkBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val HkTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

internal fun hkTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = HkTightLineHeightStyle
)

/**
 * قاب میز ورق اصیل ایرانی هفت خبیث:
 * - حاشیه چوب گردوی واقعی (`bg_mp_wood_table.webp`)
 * - صفحه مخمل فیروزه‌ای-یَشمی درونی با نور سقفی گرم، سایه گوشه، زه برنجی دوبل و پرچ‌های گوشه
 * - همه گرادیان‌ها و مسیرها در `drawWithCache` کش می‌شوند (صفر تخصیص حافظه در هر فریم)
 * - در صورت انتخاب تم دلخواه کاربر، از [GameTableBackground] با رعایت override استفاده می‌کند.
 */
@Composable
fun HaftKhabisWoodFeltTableShell(
    modifier: Modifier = Modifier,
    victoryGlow: Boolean = false,
    penaltyActive: Boolean = false,
    suitTint: Color = Color.Transparent,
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
                            penaltyActive -> HkPalette.PenaltyRed.copy(alpha = 0.72f)
                            victoryGlow -> HkPalette.BrassBright.copy(alpha = 0.70f)
                            else -> HkPalette.BrassMid.copy(alpha = 0.48f)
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
            .background(HkPalette.WalnutDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_mp_wood_table),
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
                    val outerRail = (minDim * 0.022f).coerceIn(6.dp.toPx(), 12.dp.toPx())
                    val feltTopLeft = Offset(outerRail, outerRail)
                    val feltSize = Size(
                        (w - outerRail * 2f).coerceAtLeast(1f),
                        (h - outerRail * 2f).coerceAtLeast(1f)
                    )
                    val feltCorner = CornerRadius(
                        (minDim * 0.048f).coerceIn(14.dp.toPx(), 28.dp.toPx())
                    )
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            HkPalette.TealFeltCenter,
                            HkPalette.TealFeltMid,
                            HkPalette.TealFeltEdge
                        ),
                        center = Offset(w * 0.5f, h * 0.46f),
                        radius = maxDim * 0.62f
                    )
                    val lampBrush = Brush.radialGradient(
                        colors = when {
                            victoryGlow -> listOf(Color(0x52FDE68A), Color(0x20E5A408), Color.Transparent)
                            penaltyActive -> listOf(Color(0x3DC81E2B), Color(0x14C81E2B), Color.Transparent)
                            suitTint != Color.Transparent -> listOf(suitTint.copy(alpha = 0.14f), Color.Transparent)
                            else -> listOf(Color(0x28FFF3CC), Color(0x0DFFF3CC), Color.Transparent)
                        },
                        center = Offset(w * 0.5f, h * 0.44f),
                        radius = minDim * 0.78f
                    )
                    val railBrush = Brush.linearGradient(
                        colors = if (penaltyActive) {
                            listOf(
                                HkPalette.PenaltyRed.copy(alpha = 0.85f),
                                HkPalette.BrassBright.copy(alpha = 0.90f),
                                HkPalette.PenaltyRed.copy(alpha = 0.85f)
                            )
                        } else {
                            listOf(
                                HkPalette.BrassDeep.copy(alpha = 0.88f),
                                HkPalette.BrassBright.copy(alpha = 0.94f),
                                HkPalette.BrassMid.copy(alpha = 0.84f),
                                HkPalette.BrassDeep.copy(alpha = 0.88f)
                            )
                        },
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    val innerInset = outerRail + 3.5.dp.toPx()
                    val innerSize = Size(
                        (w - innerInset * 2f).coerceAtLeast(1f),
                        (h - innerInset * 2f).coerceAtLeast(1f)
                    )
                    val innerCorner = CornerRadius(
                        (feltCorner.x - 3.dp.toPx()).coerceAtLeast(10.dp.toPx())
                    )
                    val outerStroke = Stroke(width = 1.6.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val recessShadowStroke = Stroke(width = 4.dp.toPx())
                    val feltVignette = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x66021110)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxDim * 0.68f
                    )
                    val rivetR = 2.4.dp.toPx()
                    val rivetOff = outerRail + 11.dp.toPx()
                    val rivets = listOf(
                        Offset(rivetOff, rivetOff),
                        Offset(w - rivetOff, rivetOff),
                        Offset(rivetOff, h - rivetOff),
                        Offset(w - rivetOff, h - rivetOff)
                    )
                    val rivetBrush = Brush.radialGradient(
                        colors = listOf(HkPalette.BrassBright, HkPalette.BrassMid, HkPalette.BrassDeep)
                    )
                    val weaveColor = Color.White.copy(alpha = 0.018f)
                    val weaveStep = 24.dp.toPx()

                    onDrawBehind {
                        drawRoundRect(
                            brush = feltBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner
                        )
                        var x = feltTopLeft.x
                        while (x < feltTopLeft.x + feltSize.width) {
                            drawLine(
                                color = weaveColor,
                                start = Offset(x, feltTopLeft.y),
                                end = Offset(x, feltTopLeft.y + feltSize.height),
                                strokeWidth = 0.6f
                            )
                            x += weaveStep
                        }
                        drawRoundRect(
                            brush = feltVignette,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner
                        )
                        drawRoundRect(
                            brush = lampBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner
                        )
                        drawRoundRect(
                            color = Color(0x66000000),
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                            style = recessShadowStroke
                        )
                        drawRoundRect(
                            brush = railBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                            style = outerStroke
                        )
                        drawRoundRect(
                            color = HkPalette.BrassBright.copy(alpha = 0.28f),
                            topLeft = Offset(innerInset, innerInset),
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke
                        )
                        rivets.forEach { pt ->
                            drawCircle(
                                color = Color(0x66000000),
                                radius = rivetR * 1.2f,
                                center = Offset(pt.x + 0.5f, pt.y + 0.8f)
                            )
                            drawCircle(brush = rivetBrush, radius = rivetR, center = pt)
                        }
                    }
                },
            content = content
        )
    }
}

/**
 * کمان برنجی جهت چرخش بازی در اطراف دسته کشیدن و کارت رویی میز.
 */
@Composable
internal fun HaftKhabisDirectionArcRing(
    diameter: Dp,
    clockwise: Boolean,
    penaltyActive: Boolean,
    modifier: Modifier = Modifier
) {
    val arcColor = if (penaltyActive) {
        HkPalette.PenaltyRed.copy(alpha = 0.34f)
    } else {
        HkPalette.BrassBright.copy(alpha = 0.20f)
    }
    val subColor = if (penaltyActive) {
        HkPalette.BrassBright.copy(alpha = 0.26f)
    } else {
        HkPalette.BrassMid.copy(alpha = 0.11f)
    }
    Canvas(modifier = modifier.size(diameter)) {
        val r = size.minDimension * 0.47f
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val topLeft = Offset(cx - r, cy - r)
        val arcSize = Size(r * 2f, r * 2f)
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)

        drawCircle(
            color = subColor,
            radius = r * 0.88f,
            center = Offset(cx, cy),
            style = Stroke(width = 0.7.dp.toPx())
        )
        // دو کمان روبه‌روی هم با پیکان جهت‌دار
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
            drawPath(path = p, color = arcColor.copy(alpha = (arcColor.alpha + 0.16f).coerceAtMost(0.85f)))
        }

        val tip1 = if (clockwise) startA + sweepA else startA
        val tip2 = if (clockwise) startA + 180f + sweepA else startA + 180f
        drawArrowHead(tip1)
        drawArrowHead(tip2)
    }
}

/**
 * مدالیون برجسته برنجی/میناکاری برای نمایش خال فعال میز هفت خبیث.
 */
@Composable
internal fun HaftKhabisActiveSuitMedallion(
    suit: PlayingSuit?,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val brassRim = Brush.linearGradient(
        listOf(HkPalette.BrassBright, HkPalette.BrassMid, HkPalette.BrassDeep, HkPalette.BrassBright)
    )
    val enamelBrush = when {
        suit == null -> Brush.radialGradient(listOf(Color(0xFF28373C), Color(0xFF10191B)))
        suit.isRed -> Brush.radialGradient(listOf(HkPalette.BurgundyCore, HkPalette.BurgundyEdge))
        else -> Brush.radialGradient(listOf(Color(0xFF1A4338), Color(0xFF0A1F1A)))
    }
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(if (compact) 1.3.dp else 1.6.dp, brassRim),
        shadowElevation = 5.dp,
        modifier = modifier
            .heightIn(max = if (compact) 26.dp else 32.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = if (suit != null) "خال فعال: ${suit.titleFa}" else "انتخاب خال آغازین"
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 3.5.dp else 5.dp),
            modifier = Modifier
                .background(enamelBrush)
                .padding(
                    horizontal = if (compact) 8.dp else 11.dp,
                    vertical = if (compact) 2.5.dp else 3.5.dp
                )
        ) {
            if (suit != null) {
                val suitInk = if (suit.isRed) HkPalette.SuitCrimsonBright else HkPalette.IvoryCream
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(if (compact) 16.dp else 19.dp)
                            .background(Color.Black.copy(alpha = 0.28f), CircleShape)
                    ) {
                        Text(
                            text = "${suit.symbol}\uFE0E",
                            style = hkTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                if (compact) 11.sp else 13.sp,
                                if (compact) 12.sp else 14.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = suitInk,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = suit.titleFa,
                    style = hkTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        if (compact) 9.5.sp else 11.sp,
                        if (compact) 11.sp else 13.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = HkPalette.IvoryCream,
                    maxLines = 1
                )
            } else {
                Text(
                    text = "انتخاب خال آغازین",
                    style = hkTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        if (compact) 9.5.sp else 10.5.sp,
                        if (compact) 11.sp else 12.5.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = HkPalette.BrassBright,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * نشانگر قرمز ضربان‌دار جریمه انباشته‌شده ۷ (مثلاً `+۲`، `+۴`).
 */
@Composable
internal fun HaftKhabisPenaltyStackPill(
    pendingCount: Int,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val pulseScale = if (animationsEnabled && !GamePacingConfig.instantForTests) {
        val transition = rememberInfiniteTransition(label = "hkPenaltyPulse")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 560, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hkPenaltyScale"
        )
        value
    } else {
        1f
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = HkPalette.PenaltyRed,
        border = BorderStroke(1.3.dp, HkPalette.BrassBright),
        shadowElevation = 6.dp,
        modifier = modifier
            .heightIn(max = if (compact) 26.dp else 30.dp)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .semantics(mergeDescendants = true) {
                contentDescription = "جریمه انباشته ${PersianDigits.format(pendingCount)} کارت"
            }
    ) {
        Row(
            modifier = Modifier
                .background(Brush.horizontalGradient(listOf(HkPalette.PenaltyRedDeep, HkPalette.PenaltyRed)))
                .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 2.5.dp else 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = HkPalette.BrassBright,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = "${hkBidiIsolate("+${PersianDigits.format(pendingCount)}")} کارت",
                style = hkTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    if (compact) 9.5.sp else 11.sp,
                    if (compact) 11.sp else 13.sp
                ),
                fontWeight = FontWeight.Black,
                color = HkPalette.IvoryCream,
                maxLines = 1
            )
        }
    }
}

/**
 * نشانگر جهت حرکت نوبت (ساعت‌گرد / پادساعت‌گرد) در پلاک ابسیدین با قاب برنجی.
 */
@Composable
internal fun HaftKhabisDirectionPill(
    clockwise: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = HkPalette.ObsidianPlaque,
        border = BorderStroke(0.85.dp, HkPalette.BrassMid.copy(alpha = 0.56f)),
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
                    tint = HkPalette.BrassBright,
                    modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                )
            }
            Text(
                text = if (clockwise) "ساعت‌گرد" else "پادساعت‌گرد",
                style = hkTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    if (compact) 9.sp else 10.5.sp,
                    if (compact) 11.sp else 12.5.sp
                ),
                fontWeight = FontWeight.Bold,
                color = HkPalette.IvoryCream,
                maxLines = 1
            )
        }
    }
}

/**
 * پلاک جمع‌وجور راند و امتیاز منفی بالای میز با ارتفاع کنترل‌شده و BiDi ایمن.
 */
@Composable
internal fun HaftKhabisCompactRoundPlaque(
    roundIndex: Int,
    penaltyScore: Int,
    penaltyLimit: Int,
    isMultiRound: Boolean,
    compact: Boolean,
    landscape: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = HkPalette.ObsidianPlaque,
        border = BorderStroke(0.85.dp, HkPalette.BrassMid.copy(alpha = 0.6f)),
        modifier = modifier.heightIn(max = if (landscape) 30.dp else if (compact) 28.dp else 34.dp)
    ) {
        val text = buildString {
            append(if (compact) "راند " else "هفت خبیث • راند ")
            append(hkBidiIsolate(PersianDigits.format(roundIndex)))
            if (isMultiRound) {
                append(if (compact) " • " else " • منفی: ")
                append(hkBidiIsolate("${PersianDigits.format(penaltyScore)}/${PersianDigits.format(penaltyLimit)}"))
            }
        }
        Text(
            text = text,
            style = hkTightTextStyle(
                MaterialTheme.typography.labelSmall,
                if (compact) 9.sp else 10.5.sp,
                if (compact) 11.sp else 12.5.sp
            ),
            fontWeight = FontWeight.Bold,
            color = HkPalette.IvoryCream,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
        )
    }
}

/**
 * پشته فیزیکی دسته‌کارت کشیدن (لایه سه‌برگی با زاویه بسیار ظریف برای حس میز واقعی).
 */
@Composable
internal fun HaftKhabisLayeredDrawDeck(
    cardWidth: Dp,
    cardHeight: Dp,
    remainingCount: Int,
    pendingPenaltyCount: Int,
    isDimmed: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val backStyle = LocalCardBackStyle.current
    Box(contentAlignment = Alignment.Center) {
        if (remainingCount > 2) {
            StandardPlayingCardBack(
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                backStyle = backStyle,
                modifier = Modifier
                    .offset(x = (-4).dp, y = (-3).dp)
                    .graphicsLayer { rotationZ = -2.2f }
            )
        }
        if (remainingCount > 1) {
            StandardPlayingCardBack(
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                backStyle = backStyle,
                modifier = Modifier
                    .offset(x = (-2).dp, y = (-1.5).dp)
                    .graphicsLayer { rotationZ = -1f }
            )
        }
        StandardPlayingCardBack(
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            backStyle = backStyle,
            remainingCount = remainingCount,
            badgeText = if (pendingPenaltyCount > 0) {
                hkBidiIsolate("+${PersianDigits.format(pendingPenaltyCount)}")
            } else {
                "برداشت کارت"
            },
            isDimmed = isDimmed,
            onClick = onClick,
            modifier = modifier
        )
    }
}

/**
 * پشته فیزیکی کارت‌های انداخته‌شده روی میز با چرخش/آفست ثابت زیر کارت رویی.
 */
@Composable
internal fun HaftKhabisDiscardPileStack(
    card: StandardPlayingCard,
    specialTagFa: String?,
    discardCount: Int,
    cardWidth: Dp,
    cardHeight: Dp,
    isHighlighted: Boolean,
    highlightTint: Color?,
    modifier: Modifier = Modifier
) {
    val baseTilt = ((card.suit.ordinal * 5 + card.rank.ordinal * 3) % 9 - 4).toFloat()
    Box(contentAlignment = Alignment.Center) {
        if (discardCount >= 3) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFE9DEC7),
                border = BorderStroke(0.7.dp, Color(0xFF9C8460)),
                modifier = Modifier
                    .size(cardWidth, cardHeight)
                    .offset(x = 3.dp, y = 2.dp)
                    .graphicsLayer { rotationZ = -6f }
            ) {}
        }
        if (discardCount >= 2) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFF3EBD8),
                border = BorderStroke(0.8.dp, Color(0xFFB39B74)),
                modifier = Modifier
                    .size(cardWidth, cardHeight)
                    .offset(x = (-2).dp, y = 1.dp)
                    .graphicsLayer { rotationZ = 4.5f }
            ) {}
        }
        StandardPlayingCardFace(
            card = card,
            specialTagFa = specialTagFa,
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            isSelected = isHighlighted,
            highlightTint = highlightTint,
            modifier = modifier.graphicsLayer { rotationZ = baseTilt }
        )
    }
}

/**
 * خط کمکی برای بازسازی سریع گرادیان طلایی/برنجی حاشیه کارت‌ها.
 */
internal fun hkBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(HkPalette.BrassBright, HkPalette.BrassMid, HkPalette.BrassDeep, HkPalette.BrassMid)
)

/** رنگ کمکی تاج/نور برای کارت‌های ویژه. */
internal val HkHighlightGold: Color = SaffronGold
internal val HkHighlightGoldLight: Color = SaffronGoldLight
