package com.example.ui.yogi

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.yogi.YogiCardColor
import com.example.game.yogi.YogiPhase
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * حالات اتمسفر میز فیزیکی بازی «یوگی» متناسب با فاز جاری مسابقه و رنگ کارت‌های فعال.
 */
internal enum class YogiSalonMood {
    TURN_DRAW,
    POSE_GREEN,
    POSE_ORANGE,
    VIOLATION_REVIEW,
    SUDDEN_DEATH,
    VICTORY,
    LOSS_OBSIDIAN,
}

/**
 * پالت میز فیزیکی چوب گردو، زه برنجی دوبل، مخمل زمردی-چایخانه‌ای و کارت‌های کتان-عاجی «یوگی».
 */
internal object YogiSalonPalette {
    val WalnutDeep = Color(0xFF140D09)
    val WalnutCard = Color(0xF51E1510)
    val WalnutHud = Color(0xEC1B130E)
    val WalnutInner = Color(0xEC140E0A)
    val LightCard = Color(0xFAF7F4EE)
    val LightInk = Color(0xFF1E1A14)
    val LightMuted = Color(0xFF5D5446)
    val LightAccent = Color(0xFF8C631E)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF7A5319)

    // Turn draw: warm botanical sage-emerald parlor velvet
    val DrawCenter = Color(0xFF1F4035)
    val DrawMid = Color(0xFF122720)
    val DrawEdge = Color(0xFF081410)
    val DrawGlow = Color(0x40FDE68A)

    // Green pose constraint: vivid emerald-jade zen velvet
    val GreenFeltCenter = Color(0xFF194B38)
    val GreenFeltMid = Color(0xFF0F2E22)
    val GreenFeltEdge = Color(0xFF061711)
    val GreenFeltGlow = Color(0x4834D399)

    // Orange pose constraint: warm terracotta-amber velvet
    val OrangeFeltCenter = Color(0xFF4F2B16)
    val OrangeFeltMid = Color(0xFF2E180C)
    val OrangeFeltEdge = Color(0xFF150A05)
    val OrangeFeltGlow = Color(0x4AFB923C)

    // Violation review: deep crimson-mahogany parlor velvet
    val ReviewCenter = Color(0xFF4E1B20)
    val ReviewMid = Color(0xFF2B0F13)
    val ReviewEdge = Color(0xFF140608)
    val ReviewGlow = Color(0x4CF87171)

    // Sudden death: royal bronze-plum tension velvet
    val SuddenCenter = Color(0xFF3E2440)
    val SuddenMid = Color(0xFF211325)
    val SuddenEdge = Color(0xFF0E0810)
    val SuddenGlow = Color(0x4CFBBF24)

    // Victory podium: warm sunlit walnut-gold
    val VictoryCenter = Color(0xFF4A3413)
    val VictoryMid = Color(0xFF291C09)
    val VictoryEdge = Color(0xFF110B04)
    val VictoryGlow = Color(0x5CFDE68A)

    // Local eliminated / loss obsidian accent
    val LossCenter = Color(0xFF38161C)
    val LossMid = Color(0xFF1D0B0E)
    val LossEdge = Color(0xFF0B0406)
    val LossGlow = Color(0x44EF4444)

    val IvoryCream = Color(0xFFFFF8EB)
    val ParchmentRim = Color(0xFFFAF2DF)
    val ParchmentWellGreen = Color(0xFFEAF7EF)
    val ParchmentWellOrange = Color(0xFFFFF2E2)
    val TextMuted = Color(0xFFD6CEBE)
    val InkOnParchment = Color(0xFF1C201C)
    val InkMutedParchment = Color(0xFF454E48)

    val EmeraldTop = Color(0xFF189D60)
    val EmeraldLip = Color(0xFF0B5C36)
    val OrangeTop = Color(0xFFE67A22)
    val OrangeLip = Color(0xFF9C420A)
    val CrimsonTop = Color(0xFFDC2626)
    val CrimsonLip = Color(0xFF7F1D1D)
    val GoldTop = Color(0xFFE6B54F)
    val GoldLip = Color(0xFF8A5E14)
    val SlateTop = Color(0xFF4B5563)
    val SlateLip = Color(0xFF1F2937)

    val MedalGold = Color(0xFFF5C451)
    val MedalSilver = Color(0xFFCBD5E1)
    val MedalBronze = Color(0xFFD99058)
}

/** ایزوله‌سازی BiDi برای اعداد، شمارنده‌ها و امتیازها درون متن فارسی RTL. */
internal fun ygBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val YogiTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun ygTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = YogiTightLineHeightStyle,
)

internal fun ygBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        YogiSalonPalette.BrassBright,
        YogiSalonPalette.BrassMid,
        YogiSalonPalette.BrassDeep,
        YogiSalonPalette.BrassMid,
    )
)

internal fun resolveYogiSalonMood(
    phase: YogiPhase,
    hasOrangePendingCard: Boolean = false,
    isLocalEliminated: Boolean = false,
): YogiSalonMood = when (phase) {
    YogiPhase.TURN_DRAW -> YogiSalonMood.TURN_DRAW
    YogiPhase.POSE_ADOPT -> if (hasOrangePendingCard) YogiSalonMood.POSE_ORANGE else YogiSalonMood.POSE_GREEN
    YogiPhase.VIOLATION_REVIEW -> YogiSalonMood.VIOLATION_REVIEW
    YogiPhase.SUDDEN_DEATH_HOLD -> YogiSalonMood.SUDDEN_DEATH
    YogiPhase.MATCH_FINISHED -> if (isLocalEliminated) YogiSalonMood.LOSS_OBSIDIAN else YogiSalonMood.VICTORY
}

/**
 * پوسته میز فیزیکی چوب گردو، زه برنجی دوبل، مخمل پویا و مدالیون نیلوفر هندسی «یوگی»
 * (کاملاً کش‌شده در `drawWithCache` بدون تخصیص تکراری در هر فریم).
 */
@Composable
internal fun YogiTabletopShell(
    mood: YogiSalonMood,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = if (mood == YogiSalonMood.VICTORY) {
                GameSurfaceTheme.ROYAL_PARLOR
            } else {
                GameSurfaceTheme.PARTY_STAGE
            },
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
                        val stroke = Stroke(width = 1.1.dp.toPx())
                        val trimColor = when (mood) {
                            YogiSalonMood.TURN_DRAW,
                            YogiSalonMood.POSE_GREEN -> Color(0xFF6EE7B7).copy(alpha = 0.68f)
                            YogiSalonMood.POSE_ORANGE -> Color(0xFFFDBA74).copy(alpha = 0.72f)
                            YogiSalonMood.VIOLATION_REVIEW,
                            YogiSalonMood.LOSS_OBSIDIAN -> Color(0xFFFCA5A5).copy(alpha = 0.78f)
                            YogiSalonMood.SUDDEN_DEATH,
                            YogiSalonMood.VICTORY -> YogiSalonPalette.BrassBright.copy(alpha = 0.88f)
                        }
                        onDrawBehind {
                            drawRoundRect(
                                color = trimColor,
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

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animSpeed = LocalGameAnimationSpeed.current
    val animDuration = if (animationsEnabled) animSpeed.scaleDurationMs(420) else 0

    val targetCenter = when (mood) {
        YogiSalonMood.TURN_DRAW -> YogiSalonPalette.DrawCenter
        YogiSalonMood.POSE_GREEN -> YogiSalonPalette.GreenFeltCenter
        YogiSalonMood.POSE_ORANGE -> YogiSalonPalette.OrangeFeltCenter
        YogiSalonMood.VIOLATION_REVIEW -> YogiSalonPalette.ReviewCenter
        YogiSalonMood.SUDDEN_DEATH -> YogiSalonPalette.SuddenCenter
        YogiSalonMood.VICTORY -> YogiSalonPalette.VictoryCenter
        YogiSalonMood.LOSS_OBSIDIAN -> YogiSalonPalette.LossCenter
    }
    val targetMid = when (mood) {
        YogiSalonMood.TURN_DRAW -> YogiSalonPalette.DrawMid
        YogiSalonMood.POSE_GREEN -> YogiSalonPalette.GreenFeltMid
        YogiSalonMood.POSE_ORANGE -> YogiSalonPalette.OrangeFeltMid
        YogiSalonMood.VIOLATION_REVIEW -> YogiSalonPalette.ReviewMid
        YogiSalonMood.SUDDEN_DEATH -> YogiSalonPalette.SuddenMid
        YogiSalonMood.VICTORY -> YogiSalonPalette.VictoryMid
        YogiSalonMood.LOSS_OBSIDIAN -> YogiSalonPalette.LossMid
    }
    val targetEdge = when (mood) {
        YogiSalonMood.TURN_DRAW -> YogiSalonPalette.DrawEdge
        YogiSalonMood.POSE_GREEN -> YogiSalonPalette.GreenFeltEdge
        YogiSalonMood.POSE_ORANGE -> YogiSalonPalette.OrangeFeltEdge
        YogiSalonMood.VIOLATION_REVIEW -> YogiSalonPalette.ReviewEdge
        YogiSalonMood.SUDDEN_DEATH -> YogiSalonPalette.SuddenEdge
        YogiSalonMood.VICTORY -> YogiSalonPalette.VictoryEdge
        YogiSalonMood.LOSS_OBSIDIAN -> YogiSalonPalette.LossEdge
    }
    val targetGlow = when (mood) {
        YogiSalonMood.TURN_DRAW -> YogiSalonPalette.DrawGlow
        YogiSalonMood.POSE_GREEN -> YogiSalonPalette.GreenFeltGlow
        YogiSalonMood.POSE_ORANGE -> YogiSalonPalette.OrangeFeltGlow
        YogiSalonMood.VIOLATION_REVIEW -> YogiSalonPalette.ReviewGlow
        YogiSalonMood.SUDDEN_DEATH -> YogiSalonPalette.SuddenGlow
        YogiSalonMood.VICTORY -> YogiSalonPalette.VictoryGlow
        YogiSalonMood.LOSS_OBSIDIAN -> YogiSalonPalette.LossGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "yg_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "yg_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "yg_felt_e")
    val overheadGlowColor by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "yg_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(YogiSalonPalette.WalnutDeep),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_party_circle_table),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.92f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val railPad = 5.dp.toPx()
                    val innerPad = 9.dp.toPx()
                    val outerCorner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val innerCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val rivetRadius = 2.2.dp.toPx()
                    val rivetInset = 12.dp.toPx()

                    val brassGrad = Brush.linearGradient(
                        listOf(
                            YogiSalonPalette.BrassBright.copy(alpha = 0.92f),
                            YogiSalonPalette.BrassMid.copy(alpha = 0.74f),
                            YogiSalonPalette.BrassDeep.copy(alpha = 0.86f),
                            YogiSalonPalette.BrassMid.copy(alpha = 0.78f),
                        )
                    )
                    val feltTopLeft = Offset(railPad, railPad)
                    val feltSize = Size(
                        (size.width - railPad * 2f).coerceAtLeast(1f),
                        (size.height - railPad * 2f).coerceAtLeast(1f),
                    )
                    val innerTopLeft = Offset(innerPad, innerPad)
                    val innerSize = Size(
                        (size.width - innerPad * 2f).coerceAtLeast(1f),
                        (size.height - innerPad * 2f).coerceAtLeast(1f),
                    )
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = 0.34f),
                            feltMid.copy(alpha = 0.44f),
                            feltEdge.copy(alpha = 0.56f),
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.44f),
                        radius = maxOf(size.width, size.height) * 0.86f,
                    )
                    val overheadGlow = Brush.radialGradient(
                        colors = listOf(overheadGlowColor, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.10f),
                        radius = maxOf(size.width, size.height) * 0.62f,
                    )

                    // Subtle lotus-mandala balance watermark (8 petals)
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val medallionR = minOf(size.width, size.height) * 0.25f
                    val lotusPath = Path().apply {
                        val petals = 8
                        for (i in 0 until petals) {
                            val angle = (i * 2.0 * PI / petals)
                            val tipX = cx + (cos(angle) * medallionR * 0.92f).toFloat()
                            val tipY = cy + (sin(angle) * medallionR * 0.92f).toFloat()
                            val leftAngle = angle - 0.26
                            val rightAngle = angle + 0.26
                            val ctrlR = medallionR * 0.52f
                            moveTo(cx, cy)
                            quadraticTo(
                                cx + (cos(leftAngle) * ctrlR).toFloat(),
                                cy + (sin(leftAngle) * ctrlR).toFloat(),
                                tipX,
                                tipY,
                            )
                            quadraticTo(
                                cx + (cos(rightAngle) * ctrlR).toFloat(),
                                cy + (sin(rightAngle) * ctrlR).toFloat(),
                                cx,
                                cy,
                            )
                        }
                    }

                    // Brass corner filigree brackets
                    val filigreeLen = 20.dp.toPx()
                    val filigreeStroke = Stroke(width = 1.3.dp.toPx())
                    val filigreeColor = YogiSalonPalette.BrassMid.copy(alpha = 0.28f)
                    val bracketInset = 17.dp.toPx()
                    val brackets = listOf(
                        Path().apply {
                            moveTo(bracketInset, bracketInset + filigreeLen)
                            lineTo(bracketInset, bracketInset)
                            lineTo(bracketInset + filigreeLen, bracketInset)
                        },
                        Path().apply {
                            moveTo(size.width - bracketInset - filigreeLen, bracketInset)
                            lineTo(size.width - bracketInset, bracketInset)
                            lineTo(size.width - bracketInset, bracketInset + filigreeLen)
                        },
                        Path().apply {
                            moveTo(bracketInset, size.height - bracketInset - filigreeLen)
                            lineTo(bracketInset, size.height - bracketInset)
                            lineTo(bracketInset + filigreeLen, size.height - bracketInset)
                        },
                        Path().apply {
                            moveTo(size.width - bracketInset - filigreeLen, size.height - bracketInset)
                            lineTo(size.width - bracketInset, size.height - bracketInset)
                            lineTo(size.width - bracketInset, size.height - bracketInset - filigreeLen)
                        },
                    )
                    val rivets = listOf(
                        Offset(rivetInset, rivetInset),
                        Offset(size.width - rivetInset, rivetInset),
                        Offset(rivetInset, size.height - rivetInset),
                        Offset(size.width - rivetInset, size.height - rivetInset),
                    )
                    onDrawBehind {
                        drawRoundRect(
                            brush = feltBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                        )
                        drawRect(brush = overheadGlow)
                        drawCircle(
                            color = YogiSalonPalette.BrassBright.copy(alpha = 0.055f),
                            radius = medallionR,
                            center = Offset(cx, cy),
                            style = innerStroke,
                        )
                        drawCircle(
                            color = YogiSalonPalette.BrassBright.copy(alpha = 0.045f),
                            radius = medallionR * 0.62f,
                            center = Offset(cx, cy),
                            style = innerStroke,
                        )
                        drawPath(
                            path = lotusPath,
                            color = YogiSalonPalette.BrassBright.copy(alpha = 0.048f),
                            style = innerStroke,
                        )
                        brackets.forEach { drawPath(it, color = filigreeColor, style = filigreeStroke) }
                        drawRoundRect(
                            brush = brassGrad,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                            style = outerStroke,
                        )
                        drawRoundRect(
                            color = YogiSalonPalette.BrassBright.copy(alpha = 0.30f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { center ->
                            drawCircle(color = YogiSalonPalette.BrassDeep, radius = rivetRadius, center = center)
                            drawCircle(
                                color = YogiSalonPalette.BrassBright.copy(alpha = 0.85f),
                                radius = rivetRadius * 0.45f,
                                center = Offset(center.x - 0.5f, center.y - 0.5f),
                            )
                        }
                    }
                },
            content = content,
        )
    }
}

/**
 * نشان هندسی سازگار با کوررنگی برای تفکیک قطعی دو دسته کارت‌های «یوگی»:
 * - سبز (وضعیت ثابت): مثلث متعادل با قوس برگ درونی (`مثلث وضعیت ثابت`).
 * - نارنجی (تماس و تعادل): لوزی دوتایی تماس (`لوزی تماس و تعادل`).
 */
@Composable
internal fun YogiCategoryGlyphBadge(
    color: YogiCardColor,
    badgeSize: Dp = 22.dp,
    tint: Color = Color.White,
    containerColor: Color = Color.White.copy(alpha = 0.24f),
    borderColor: Color = Color.White.copy(alpha = 0.55f),
    modifier: Modifier = Modifier,
) {
    val isGreen = color == YogiCardColor.GREEN
    val semanticLabel = if (isGreen) "مثلث وضعیت ثابت" else "لوزی تماس و تعادل"
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(badgeSize)
            .semantics { contentDescription = semanticLabel },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(badgeSize * 0.22f),
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            if (isGreen) {
                // Upward stability triangle (distinct silhouette for GREEN posture cards)
                val triangle = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.94f, h * 0.90f)
                    lineTo(w * 0.06f, h * 0.90f)
                    close()
                }
                drawPath(path = triangle, color = tint)
                drawCircle(
                    color = containerColor.copy(alpha = 0.95f),
                    radius = minOf(w, h) * 0.13f,
                    center = Offset(cx, h * 0.64f),
                )
            } else {
                // Double diamond (distinct silhouette for ORANGE touch/balance cards)
                val outer = Path().apply {
                    moveTo(cx, h * 0.04f)
                    lineTo(w * 0.96f, cy)
                    lineTo(cx, h * 0.96f)
                    lineTo(w * 0.04f, cy)
                    close()
                }
                drawPath(
                    path = outer,
                    color = tint,
                    style = Stroke(
                        width = maxOf(1.6f, minOf(w, h) * 0.15f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                val inner = Path().apply {
                    moveTo(cx, h * 0.30f)
                    lineTo(w * 0.70f, cy)
                    lineTo(cx, h * 0.70f)
                    lineTo(w * 0.30f, cy)
                    close()
                }
                drawPath(path = inner, color = tint)
            }
        }
    }
}

/**
 * پلاک فشرده‌ی اطلاعاتی روی نوار بالای میز «یوگی».
 */
@Composable
internal fun YogiDeskPill(
    text: String,
    accentColor: Color = YogiSalonPalette.BrassBright,
    containerColor: Color = YogiSalonPalette.WalnutHud,
    borderColor: Color = accentColor.copy(alpha = 0.50f),
    compact: Boolean = false,
    tabularNums: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Text(
            text = text,
            style = ygTightTextStyle(
                MaterialTheme.typography.labelMedium,
                if (compact) 11.sp else 12.sp,
                if (compact) 14.sp else 16.sp,
                tabularNums = tabularNums,
            ),
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 4.dp else 5.dp,
            ),
        )
    }
}

/**
 * نشان مدال رتبه بازیکن با تطابق کوررنگی (طلا، نقره، برنز، حذف‌شده).
 */
@Composable
internal fun YogiRankCrest(
    rank: Int,
    isEliminated: Boolean = false,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        rank == 1 -> YogiSalonPalette.MedalGold
        rank == 2 -> YogiSalonPalette.MedalSilver
        rank == 3 -> YogiSalonPalette.MedalBronze
        isEliminated -> Color(0xFF5A1D24)
        else -> YogiSalonPalette.WalnutInner
    }
    val fgColor = when {
        rank in 1..3 -> Color(0xFF1A1208)
        else -> YogiSalonPalette.IvoryCream
    }
    val borderColor = when {
        rank in 1..3 -> YogiSalonPalette.BrassBright
        isEliminated -> Color(0xFFFCA5A5).copy(alpha = 0.72f)
        else -> YogiSalonPalette.BrassMid.copy(alpha = 0.45f)
    }
    Surface(
        modifier = modifier.heightIn(min = size),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.3.dp, borderColor),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = ygBidiIsolate(PersianDigits.format(rank)),
                style = ygTightTextStyle(
                    MaterialTheme.typography.labelMedium,
                    if (size <= 30.dp) 11.5.sp else 13.sp,
                    16.sp,
                    tabularNums = true,
                ),
                fontWeight = FontWeight.Black,
                color = fgColor,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * پوشش مودال با scrim مجزا (برادر و نه والد) جهت حفظ تمیزی معنایی Compose Semantics.
 */
@Composable
internal fun YogiSiblingModalOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 440.dp,
    maxHeight: Dp = 360.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val cardColor = if (isDark) YogiSalonPalette.WalnutCard else YogiSalonPalette.LightCard
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.72f else 0.48f))
                .pointerInput(onDismiss) {
                    detectTapGestures(onTap = { onDismiss() })
                },
        )
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = maxWidth)
                .heightIn(max = maxHeight)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = BorderStroke(1.8.dp, ygBrassBorderBrush()),
        ) {
            Box(content = content)
        }
    }
}

/**
 * راهنمای سریع قوانین بازی «یوگی» در مودال برنجی-گردویی با scrim مجزا.
 */
@Composable
internal fun YogiRulesModal(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val headingColor = if (isDark) YogiSalonPalette.BrassBright else YogiSalonPalette.LightAccent
    val bodyColor = if (isDark) YogiSalonPalette.IvoryCream else YogiSalonPalette.LightInk
    val greenBody = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
    val orangeBody = if (isDark) Color(0xFFFED7AA) else Color(0xFF9A3412)
    val mutedColor = if (isDark) YogiSalonPalette.TextMuted else YogiSalonPalette.LightMuted
    YogiSiblingModalOverlay(
        onDismiss = onDismiss,
        modifier = modifier.testTag("yogi_rules_modal"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = headingColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "راهنمای یوگی",
                        style = ygTightTextStyle(MaterialTheme.typography.titleMedium, 16.sp, 20.sp),
                        fontWeight = FontWeight.Black,
                        color = headingColor,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("yogi_rules_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "بستن راهنما",
                        tint = bodyColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "۱. در نوبت خود کارت حرکتی بکشید و تمام محدودیت‌های قبلی‌تان را هم‌زمان حفظ کنید.",
                    style = ygTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    color = bodyColor,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    YogiCategoryGlyphBadge(
                        color = YogiCardColor.GREEN,
                        badgeSize = 22.dp,
                        tint = Color(0xFFECFDF5),
                        containerColor = YogiSalonPalette.EmeraldTop.copy(alpha = 0.85f),
                        borderColor = Color(0xFF6EE7B7),
                    )
                    Text(
                        text = "کارت سبز (مثلث): وضعیت ثابت دست یا بدن بدون نیاز به کارت واقعی.",
                        style = ygTightTextStyle(MaterialTheme.typography.bodyMedium, 12.5.sp, 18.sp),
                        color = greenBody,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    YogiCategoryGlyphBadge(
                        color = YogiCardColor.ORANGE,
                        badgeSize = 22.dp,
                        tint = Color(0xFFFFF7ED),
                        containerColor = YogiSalonPalette.OrangeTop.copy(alpha = 0.88f),
                        borderColor = Color(0xFFFDBA74),
                    )
                    Text(
                        text = "کارت نارنجی (لوزی): تماس دو عضو بدن یا نگه داشتن تعادل کارت فیزیکی.",
                        style = ygTightTextStyle(MaterialTheme.typography.bodyMedium, 12.5.sp, 18.sp),
                        color = orangeBody,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "۳. اگر بازیکنی حرکتش را شکست، کارت او را لمس کنید و «خطا! وضعیتش شکست» را بزنید تا داوری باز شود.",
                    style = ygTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    color = mutedColor,
                )
                Text(
                    text = "۴. با پایان دسته‌کارت، بازماندگان وارد چالش پایداری نهایی می‌شوند و می‌توانند پیروزی مشترک ثبت کنند.",
                    style = ygTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    color = mutedColor,
                )
            }
        }
    }
}
