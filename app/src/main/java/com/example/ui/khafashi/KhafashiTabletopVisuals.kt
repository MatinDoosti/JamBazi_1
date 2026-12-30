package com.example.ui.khafashi

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.game.khafashi.KhafashiPhase
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.LocalJamBaziIsDarkTheme

/**
 * حالات اتمسفر سالن شبانه‌ی بازی «خفاشی» متناسب با فاز جاری بازی.
 */
internal enum class KhafashiSalonMood {
    STEALTH_MIDNIGHT,
    COUNTING_ACTIVE,
    TENSION_REVIEW,
    REVEAL_GOLD,
    VICTORY,
    LOSS_OBSIDIAN,
}

/**
 * پالت میز فیزیکی چوب گردو، زه برنجی دوبل و مخمل نیلی-شبانه‌ی سالن «خفاشی».
 */
internal object KhafashiSalonPalette {
    val WalnutDeep = Color(0xFF100C0B)
    val WalnutCard = Color(0xF416131C)
    val WalnutHud = Color(0xE814121C)
    val WalnutInner = Color(0xEC0E0C14)
    val LightCard = Color(0xFAF6F4FA)
    val LightInk = Color(0xFF1D1826)
    val LightMuted = Color(0xFF59526A)
    val LightAccent = Color(0xFF8C631E)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF7A5319)

    // Stealth / Initial swap preview / waiting: deep midnight-indigo velvet with cool silver-cyan glow
    val MidnightCenter = Color(0xFF1C2444)
    val MidnightMid = Color(0xFF10152B)
    val MidnightEdge = Color(0xFF070914)
    val MidnightGlow = Color(0x3E7DD3FC)

    // Active counting: rich royal-indigo with warm moonlight-gold overhead cone
    val CountingCenter = Color(0xFF212B4A)
    val CountingMid = Color(0xFF12182E)
    val CountingEdge = Color(0xFF080A15)
    val CountingGlow = Color(0x42FBBF24)

    // Mistake review / accusation tension: deep plum-crimson velvet with warm amber lamp glow
    val TensionCenter = Color(0xFF471A2E)
    val TensionMid = Color(0xFF260D1A)
    val TensionEdge = Color(0xFF10050C)
    val TensionGlow = Color(0x4AF87171)

    // New rule reveal: twilight violet-gold
    val RevealCenter = Color(0xFF2F234A)
    val RevealMid = Color(0xFF191229)
    val RevealEdge = Color(0xFF0A0712)
    val RevealGlow = Color(0x4CFDE68A)

    // Victory podium: gilded walnut-gold
    val VictoryCenter = Color(0xFF432F14)
    val VictoryMid = Color(0xFF24180A)
    val VictoryEdge = Color(0xFF0D0804)
    val VictoryGlow = Color(0x58FDE68A)

    // Elimination / loss accent: crimson-obsidian
    val LossCenter = Color(0xFF3E141C)
    val LossMid = Color(0xFF1E090E)
    val LossEdge = Color(0xFF0B0406)
    val LossGlow = Color(0x44EF4444)

    val IvoryCream = Color(0xFFFFF7E6)
    val TextMuted = Color(0xFFC8CEE0)

    val EmeraldTop = Color(0xFF10B981)
    val EmeraldLip = Color(0xFF047857)
    val CrimsonTop = Color(0xFFDC2626)
    val CrimsonLip = Color(0xFF7F1D1D)
    val GoldTop = Color(0xFFE7B95D)
    val GoldLip = Color(0xFF8A5E14)
    val SlateTop = Color(0xFF475569)
    val SlateLip = Color(0xFF1E293B)

    val MoonCyan = Color(0xFF7DD3FC)
    val MedalGold = Color(0xFFF5C451)
    val MedalSilver = Color(0xFFCBD5E1)
    val MedalBronze = Color(0xFFD99058)
}

/** ایزوله‌سازی BiDi برای اعداد، شمارنده‌ها و امتیازها درون متن فارسی RTL. */
internal fun khBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val KhafashiTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun khTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = KhafashiTightLineHeightStyle,
)

internal fun khBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        KhafashiSalonPalette.BrassBright,
        KhafashiSalonPalette.BrassMid,
        KhafashiSalonPalette.BrassDeep,
        KhafashiSalonPalette.BrassMid,
    )
)

internal fun resolveKhafashiSalonMood(
    phase: KhafashiPhase,
    isLocalLoser: Boolean = false,
): KhafashiSalonMood = when (phase) {
    KhafashiPhase.INITIAL_SWAP_PREVIEW -> KhafashiSalonMood.STEALTH_MIDNIGHT
    KhafashiPhase.COUNTING -> KhafashiSalonMood.COUNTING_ACTIVE
    KhafashiPhase.MISTAKE_REVIEW -> KhafashiSalonMood.TENSION_REVIEW
    KhafashiPhase.NEW_RULE_REVEAL -> KhafashiSalonMood.REVEAL_GOLD
    KhafashiPhase.MATCH_FINISHED -> if (isLocalLoser) {
        KhafashiSalonMood.LOSS_OBSIDIAN
    } else {
        KhafashiSalonMood.VICTORY
    }
}

/**
 * پوسته سالن شبانه‌ی فیزیکی با چوب گردو، زه برنجی دوبل، مخمل نیلی-زرشکی پویا
 * و مدالیون هلال ماه/بال خفاش محو در پس‌زمینه (کش‌شده در `drawWithCache`).
 */
@Composable
internal fun KhafashiSalonTableShell(
    mood: KhafashiSalonMood,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = if (mood == KhafashiSalonMood.VICTORY) {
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
                        val stroke = Stroke(width = 1.dp.toPx())
                        val trimColor = when (mood) {
                            KhafashiSalonMood.STEALTH_MIDNIGHT -> KhafashiSalonPalette.MoonCyan.copy(alpha = 0.62f)
                            KhafashiSalonMood.COUNTING_ACTIVE -> KhafashiSalonPalette.BrassBright.copy(alpha = 0.72f)
                            KhafashiSalonMood.TENSION_REVIEW,
                            KhafashiSalonMood.LOSS_OBSIDIAN -> Color(0xFFFCA5A5).copy(alpha = 0.76f)
                            KhafashiSalonMood.REVEAL_GOLD,
                            KhafashiSalonMood.VICTORY -> KhafashiSalonPalette.BrassBright.copy(alpha = 0.90f)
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
        KhafashiSalonMood.STEALTH_MIDNIGHT -> KhafashiSalonPalette.MidnightCenter
        KhafashiSalonMood.COUNTING_ACTIVE -> KhafashiSalonPalette.CountingCenter
        KhafashiSalonMood.TENSION_REVIEW -> KhafashiSalonPalette.TensionCenter
        KhafashiSalonMood.REVEAL_GOLD -> KhafashiSalonPalette.RevealCenter
        KhafashiSalonMood.VICTORY -> KhafashiSalonPalette.VictoryCenter
        KhafashiSalonMood.LOSS_OBSIDIAN -> KhafashiSalonPalette.LossCenter
    }
    val targetMid = when (mood) {
        KhafashiSalonMood.STEALTH_MIDNIGHT -> KhafashiSalonPalette.MidnightMid
        KhafashiSalonMood.COUNTING_ACTIVE -> KhafashiSalonPalette.CountingMid
        KhafashiSalonMood.TENSION_REVIEW -> KhafashiSalonPalette.TensionMid
        KhafashiSalonMood.REVEAL_GOLD -> KhafashiSalonPalette.RevealMid
        KhafashiSalonMood.VICTORY -> KhafashiSalonPalette.VictoryMid
        KhafashiSalonMood.LOSS_OBSIDIAN -> KhafashiSalonPalette.LossMid
    }
    val targetEdge = when (mood) {
        KhafashiSalonMood.STEALTH_MIDNIGHT -> KhafashiSalonPalette.MidnightEdge
        KhafashiSalonMood.COUNTING_ACTIVE -> KhafashiSalonPalette.CountingEdge
        KhafashiSalonMood.TENSION_REVIEW -> KhafashiSalonPalette.TensionEdge
        KhafashiSalonMood.REVEAL_GOLD -> KhafashiSalonPalette.RevealEdge
        KhafashiSalonMood.VICTORY -> KhafashiSalonPalette.VictoryEdge
        KhafashiSalonMood.LOSS_OBSIDIAN -> KhafashiSalonPalette.LossEdge
    }
    val targetGlow = when (mood) {
        KhafashiSalonMood.STEALTH_MIDNIGHT -> KhafashiSalonPalette.MidnightGlow
        KhafashiSalonMood.COUNTING_ACTIVE -> KhafashiSalonPalette.CountingGlow
        KhafashiSalonMood.TENSION_REVIEW -> KhafashiSalonPalette.TensionGlow
        KhafashiSalonMood.REVEAL_GOLD -> KhafashiSalonPalette.RevealGlow
        KhafashiSalonMood.VICTORY -> KhafashiSalonPalette.VictoryGlow
        KhafashiSalonMood.LOSS_OBSIDIAN -> KhafashiSalonPalette.LossGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "kh_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "kh_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "kh_felt_e")
    val moonGlow by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "kh_moon_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KhafashiSalonPalette.WalnutDeep),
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
                            KhafashiSalonPalette.BrassBright.copy(alpha = 0.90f),
                            KhafashiSalonPalette.BrassMid.copy(alpha = 0.72f),
                            KhafashiSalonPalette.BrassDeep.copy(alpha = 0.84f),
                            KhafashiSalonPalette.BrassMid.copy(alpha = 0.76f),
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
                        colors = listOf(moonGlow, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.08f),
                        radius = maxOf(size.width, size.height) * 0.62f,
                    )
                    // Subtle nocturnal bat silhouette & crescent medallion watermark
                    val watermarkCenter = Offset(size.width * 0.5f, size.height * 0.5f)
                    val watermarkRadius = minOf(size.width, size.height) * 0.24f
                    val batPath = Path().apply {
                        val s = watermarkRadius * 0.56f
                        moveTo(watermarkCenter.x, watermarkCenter.y - s * 0.16f)
                        lineTo(watermarkCenter.x + s * 0.42f, watermarkCenter.y - s * 0.48f)
                        lineTo(watermarkCenter.x + s * 1.0f, watermarkCenter.y - s * 0.08f)
                        lineTo(watermarkCenter.x + s * 0.52f, watermarkCenter.y + s * 0.14f)
                        lineTo(watermarkCenter.x + s * 0.26f, watermarkCenter.y + s * 0.06f)
                        lineTo(watermarkCenter.x, watermarkCenter.y + s * 0.32f)
                        lineTo(watermarkCenter.x - s * 0.26f, watermarkCenter.y + s * 0.06f)
                        lineTo(watermarkCenter.x - s * 0.52f, watermarkCenter.y + s * 0.14f)
                        lineTo(watermarkCenter.x - s * 1.0f, watermarkCenter.y - s * 0.08f)
                        lineTo(watermarkCenter.x - s * 0.42f, watermarkCenter.y - s * 0.48f)
                        close()
                    }
                    // Brass corner filigree brackets
                    val filigreeLen = 20.dp.toPx()
                    val filigreeStroke = Stroke(width = 1.3.dp.toPx())
                    val filigreeColor = KhafashiSalonPalette.BrassMid.copy(alpha = 0.26f)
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
                            color = KhafashiSalonPalette.BrassBright.copy(alpha = 0.06f),
                            radius = watermarkRadius,
                            center = watermarkCenter,
                            style = innerStroke,
                        )
                        drawPath(
                            path = batPath,
                            color = KhafashiSalonPalette.BrassBright.copy(alpha = 0.055f),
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
                            color = KhafashiSalonPalette.BrassBright.copy(alpha = 0.28f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { center ->
                            drawCircle(color = KhafashiSalonPalette.BrassDeep, radius = rivetRadius, center = center)
                            drawCircle(
                                color = KhafashiSalonPalette.BrassBright.copy(alpha = 0.85f),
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
 * پلاک فشرده‌ی اطلاعاتی (مأموریت، فاز، تایمر) روی نوار بالای سالن شبانه.
 */
@Composable
internal fun KhafashiSalonPill(
    text: String,
    accentColor: Color = KhafashiSalonPalette.BrassBright,
    containerColor: Color = KhafashiSalonPalette.WalnutHud,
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
            style = khTightTextStyle(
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
 * نشان مدال رتبه/وضعیت با تطابق کوررنگی (طلا/نقره/برنز/باخت).
 */
@Composable
internal fun KhafashiRankCrest(
    rank: Int,
    isLoser: Boolean,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isLoser -> Color(0xFF991B1B)
        rank == 1 -> KhafashiSalonPalette.MedalGold
        rank == 2 -> KhafashiSalonPalette.MedalSilver
        rank == 3 -> KhafashiSalonPalette.MedalBronze
        else -> KhafashiSalonPalette.WalnutInner
    }
    val fgColor = when {
        isLoser -> Color.White
        rank in 1..3 -> Color(0xFF1A1208)
        else -> KhafashiSalonPalette.IvoryCream
    }
    val borderColor = when {
        isLoser -> Color(0xFFFCA5A5)
        rank in 1..3 -> KhafashiSalonPalette.BrassBright
        else -> KhafashiSalonPalette.BrassMid.copy(alpha = 0.45f)
    }
    Surface(
        modifier = modifier.heightIn(min = size),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.3.dp, borderColor),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = if (isLoser) 9.dp else 11.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isLoser) "✕ باخت" else khBidiIsolate(PersianDigits.format(rank)),
                style = khTightTextStyle(
                    MaterialTheme.typography.labelMedium,
                    if (size <= 30.dp) 11.sp else 12.5.sp,
                    16.sp,
                    tabularNums = !isLoser,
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
internal fun KhafashiSiblingModalOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 430.dp,
    maxHeight: Dp = 350.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val cardColor = if (isDark) KhafashiSalonPalette.WalnutCard else KhafashiSalonPalette.LightCard
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.70f else 0.48f))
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
            border = BorderStroke(1.8.dp, khBrassBorderBrush()),
        ) {
            Box(content = content)
        }
    }
}

/**
 * راهنمای سریع قوانین بازی «خفاشی» در مودال شبانه‌ی برنجی-گردویی.
 */
@Composable
internal fun KhafashiRulesModal(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val headingColor = if (isDark) KhafashiSalonPalette.BrassBright else KhafashiSalonPalette.LightAccent
    val bodyColor = if (isDark) KhafashiSalonPalette.IvoryCream else KhafashiSalonPalette.LightInk
    val accentBody = if (isDark) KhafashiSalonPalette.MoonCyan else Color(0xFF0E7490)
    val mutedColor = if (isDark) KhafashiSalonPalette.TextMuted else KhafashiSalonPalette.LightMuted
    KhafashiSiblingModalOverlay(
        onDismiss = onDismiss,
        modifier = modifier.testTag("khafashi_rules_modal"),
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
                        text = "راهنمای خفاشی (۱ تا ۲۰)",
                        style = khTightTextStyle(MaterialTheme.typography.titleMedium, 16.sp, 20.sp),
                        fontWeight = FontWeight.Black,
                        color = headingColor,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("khafashi_rules_close_button"),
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
                    text = "۱. ابتدا جای دو عدد برای کل مسابقه جابه‌جا می‌شود؛ آن‌ها را به خاطر بسپارید.",
                    style = khTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    color = bodyColor,
                )
                Text(
                    text = "۲. بازیکنان به‌نوبت از ۱ تا ۲۰ می‌شمارند. با رسیدن به ۲۰، یک جنگولک/قانون جدید باز می‌شود.",
                    style = khTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    color = bodyColor,
                )
                Text(
                    text = "۳. محرمانگی حافظه: فقط آخرین قانون آشکار می‌ماند و قوانین قبلی به‌صورت رو به پایین پنهان می‌شوند.",
                    style = khTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    color = accentBody,
                )
                Text(
                    text = "۴. اگر کسی اشتباه گفت، دکمه «خطا!» را بزنید تا داوری روی قانون همان شماره باز شود.",
                    style = khTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    color = mutedColor,
                )
            }
        }
    }
}
