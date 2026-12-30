package com.example.ui.mafia

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaRole
import com.example.game.mafia.MafiaWinnerTeam
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import kotlinx.coroutines.delay

/**
 * حالات اتمسفر میز نوآر مافیا متناسب با فاز فعال بازی.
 */
internal enum class MafiaNoirMood {
    NIGHT,
    DAY,
    TRIAL,
    VICTORY,
}

/**
 * پالت میز فیزیکی چوب گردوی کهنه، زه برنجی دوبل و مخمل نوآر ایرانی برای بازی مافیا.
 */
internal object MafiaNoirPalette {
    val WalnutDeep = Color(0xFF150C07)
    val WalnutCard = Color(0xF71A110C)
    val WalnutCardInner = Color(0xEA120C09)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    // شب: مخمل midnight obsidian-indigo با نور مهتاب
    val NightCenter = Color(0xFF1C2747)
    val NightMid = Color(0xFF0E1529)
    val NightEdge = Color(0xFF050812)
    val MoonlightGlow = Color(0x3B7BA0FF)

    // روز: مخمل amber-mahogany گرم شمع‌افروخته
    val DayCenter = Color(0xFF422819)
    val DayMid = Color(0xFF25160E)
    val DayEdge = Color(0xFF0E0805)
    val CandleGlow = Color(0x45F2B052)

    // رأی‌گیری / دفاعیه: مخمل crimson-burgundy پرتنش
    val TrialCenter = Color(0xFF471822)
    val TrialMid = Color(0xFF260C12)
    val TrialEdge = Color(0xFF0E0406)
    val TensionGlow = Color(0x42E04356)

    // پیروزی
    val VictoryGlow = Color(0x52FDE68A)

    val EmeraldAccent = Color(0xFF0F7A57)
    val EmeraldBright = Color(0xFF6EE7B7)
    val CrimsonAccent = Color(0xFFB42336)
    val CrimsonBright = Color(0xFFFF8C9A)

    val ObsidianDossier = Color(0xE6121622)
    val ObsidianPlaque = Color(0xE80D111B)
    val IvoryCream = Color(0xFFFFF5DF)
    val TextMutedWarm = Color(0xFFD6C9B4)
    val SepiaDead = Color(0xFF9E8D7B)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد، شمارنده‌ها و آرای ثبت‌شده درون متن فارسی RTL. */
internal fun mafiaBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val MafiaTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun mafiaTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = MafiaTightLineHeightStyle,
)

internal fun mafiaBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        MafiaNoirPalette.BrassBright,
        MafiaNoirPalette.BrassMid,
        MafiaNoirPalette.BrassDeep,
        MafiaNoirPalette.BrassMid,
    )
)

/**
 * قاب میز نوآر چوب گردو و مخمل سه‌حالته (شب / روز / رأی‌گیری و دفاعیه / پیروزی) برای بازی مافیا.
 * - حاشیه چوب گردوی واقعی (`bg_mp_wood_table.webp`)
 * - تغییر نرم رنگ مخمل و نورپردازی سقفی (مهتابی / شمعی / زرشکی) کش‌شده با `drawWithCache`
 * - زه برنجی دوبل و چهار پرچ برنجی در گوشه‌ها
 * - رعایت کامل تنظیمات تم میز کاربر در صورت غیر از `AUTO`
 */
@Composable
internal fun MafiaNoirTableShell(
    mood: MafiaNoirMood,
    winnerTeam: MafiaWinnerTeam? = null,
    backdropDrawableRes: Int? = R.drawable.bg_noir_mystery_desk,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.NOIR_NIGHT,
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
                        val color = when (mood) {
                            MafiaNoirMood.VICTORY -> MafiaNoirPalette.BrassBright.copy(alpha = 0.78f)
                            MafiaNoirMood.TRIAL -> MafiaNoirPalette.CrimsonBright.copy(alpha = 0.65f)
                            MafiaNoirMood.DAY -> MafiaNoirPalette.BrassMid.copy(alpha = 0.62f)
                            MafiaNoirMood.NIGHT -> MafiaNoirPalette.BrassMid.copy(alpha = 0.44f)
                        }
                        onDrawBehind {
                            drawRoundRect(
                                color = color,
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
    val animDuration = if (animationsEnabled && !GamePacingConfig.instantForTests) 560 else 0

    val targetCenter = when (mood) {
        MafiaNoirMood.NIGHT -> MafiaNoirPalette.NightCenter
        MafiaNoirMood.DAY -> MafiaNoirPalette.DayCenter
        MafiaNoirMood.TRIAL -> MafiaNoirPalette.TrialCenter
        MafiaNoirMood.VICTORY -> when (winnerTeam) {
            MafiaWinnerTeam.CITIZENS -> Color(0xFF153B2E)
            MafiaWinnerTeam.MAFIA -> Color(0xFF47151E)
            null -> Color(0xFF3A2914)
        }
    }
    val targetMid = when (mood) {
        MafiaNoirMood.NIGHT -> MafiaNoirPalette.NightMid
        MafiaNoirMood.DAY -> MafiaNoirPalette.DayMid
        MafiaNoirMood.TRIAL -> MafiaNoirPalette.TrialMid
        MafiaNoirMood.VICTORY -> when (winnerTeam) {
            MafiaWinnerTeam.CITIZENS -> Color(0xFF0A211A)
            MafiaWinnerTeam.MAFIA -> Color(0xFF260A10)
            null -> Color(0xFF21160A)
        }
    }
    val targetEdge = when (mood) {
        MafiaNoirMood.NIGHT -> MafiaNoirPalette.NightEdge
        MafiaNoirMood.DAY -> MafiaNoirPalette.DayEdge
        MafiaNoirMood.TRIAL -> MafiaNoirPalette.TrialEdge
        MafiaNoirMood.VICTORY -> Color(0xFF090605)
    }
    val targetGlow = when (mood) {
        MafiaNoirMood.NIGHT -> MafiaNoirPalette.MoonlightGlow
        MafiaNoirMood.DAY -> MafiaNoirPalette.CandleGlow
        MafiaNoirMood.TRIAL -> MafiaNoirPalette.TensionGlow
        MafiaNoirMood.VICTORY -> MafiaNoirPalette.VictoryGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "mafia_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "mafia_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "mafia_felt_e")
    val spotlightColor by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "mafia_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1015)),
    ) {
        if (backdropDrawableRes != null) {
            Image(
                painter = painterResource(id = backdropDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(
                        when (mood) {
                            MafiaNoirMood.NIGHT -> 0.52f
                            MafiaNoirMood.DAY -> 0.68f
                            MafiaNoirMood.TRIAL -> 0.46f
                            MafiaNoirMood.VICTORY -> 0.58f
                        }
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val minDim = minOf(w, h)
                    val maxDim = maxOf(w, h)
                    val outerRail = (minDim * 0.022f).coerceIn(5.dp.toPx(), 11.dp.toPx())
                    val feltTopLeft = Offset(outerRail, outerRail)
                    val feltSize = Size(
                        (w - outerRail * 2f).coerceAtLeast(1f),
                        (h - outerRail * 2f).coerceAtLeast(1f),
                    )
                    val feltCorner = CornerRadius((minDim * 0.044f).coerceIn(13.dp.toPx(), 26.dp.toPx()))
                    val innerInset = outerRail + 3.2.dp.toPx()
                    val innerSize = Size(
                        (w - innerInset * 2f).coerceAtLeast(1f),
                        (h - innerInset * 2f).coerceAtLeast(1f),
                    )
                    val innerCorner = CornerRadius((feltCorner.x - 3.dp.toPx()).coerceAtLeast(9.dp.toPx()))
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = when (mood) {
                                MafiaNoirMood.DAY -> 0.42f
                                MafiaNoirMood.NIGHT -> 0.62f
                                MafiaNoirMood.TRIAL -> 0.58f
                                MafiaNoirMood.VICTORY -> 0.50f
                            }),
                            feltMid.copy(alpha = when (mood) {
                                MafiaNoirMood.DAY -> 0.58f
                                MafiaNoirMood.NIGHT -> 0.78f
                                MafiaNoirMood.TRIAL -> 0.76f
                                MafiaNoirMood.VICTORY -> 0.66f
                            }),
                            feltEdge.copy(alpha = 0.88f),
                        ),
                        center = Offset(w * 0.5f, h * 0.34f),
                        radius = maxDim * 0.74f,
                    )
                    val lampBrush = Brush.radialGradient(
                        colors = listOf(spotlightColor, spotlightColor.copy(alpha = spotlightColor.alpha * 0.28f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.22f),
                        radius = minDim * 0.96f,
                    )
                    val vignetteBrush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x99030408)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxDim * 0.70f,
                    )
                    val railBrush = Brush.linearGradient(
                        colors = if (mood == MafiaNoirMood.TRIAL) {
                            listOf(
                                MafiaNoirPalette.CrimsonAccent.copy(alpha = 0.90f),
                                MafiaNoirPalette.BrassBright.copy(alpha = 0.88f),
                                MafiaNoirPalette.CrimsonAccent.copy(alpha = 0.90f),
                            )
                        } else {
                            listOf(
                                MafiaNoirPalette.BrassDeep.copy(alpha = 0.90f),
                                MafiaNoirPalette.BrassBright.copy(alpha = 0.94f),
                                MafiaNoirPalette.BrassMid.copy(alpha = 0.86f),
                                MafiaNoirPalette.BrassDeep.copy(alpha = 0.90f),
                            )
                        },
                        start = Offset.Zero,
                        end = Offset(w, h),
                    )
                    val outerStroke = Stroke(width = 1.6.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val recessShadow = Stroke(width = 4.dp.toPx())
                    val rivetR = 2.4.dp.toPx()
                    val rivetOff = outerRail + 10.dp.toPx()
                    val rivets = listOf(
                        Offset(rivetOff, rivetOff),
                        Offset(w - rivetOff, rivetOff),
                        Offset(rivetOff, h - rivetOff),
                        Offset(w - rivetOff, h - rivetOff),
                    )
                    val rivetBrush = Brush.radialGradient(
                        listOf(MafiaNoirPalette.BrassBright, MafiaNoirPalette.BrassMid, MafiaNoirPalette.BrassDeep)
                    )
                    val weaveColor = Color.White.copy(alpha = 0.016f)
                    val weaveStep = 24.dp.toPx()

                    onDrawBehind {
                        drawRoundRect(
                            brush = feltBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                        )
                        var x = feltTopLeft.x
                        while (x < feltTopLeft.x + feltSize.width) {
                            drawLine(
                                color = weaveColor,
                                start = Offset(x, feltTopLeft.y),
                                end = Offset(x, feltTopLeft.y + feltSize.height),
                                strokeWidth = 0.6f,
                            )
                            x += weaveStep
                        }
                        drawRoundRect(
                            brush = vignetteBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                        )
                        drawRoundRect(
                            brush = lampBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                        )
                        drawRoundRect(
                            color = Color(0x70000000),
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                            style = recessShadow,
                        )
                        drawRoundRect(
                            brush = railBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                            style = outerStroke,
                        )
                        drawRoundRect(
                            color = MafiaNoirPalette.BrassBright.copy(alpha = 0.25f),
                            topLeft = Offset(innerInset, innerInset),
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { pt ->
                            drawCircle(
                                color = Color(0x66000000),
                                radius = rivetR * 1.25f,
                                center = Offset(pt.x + 0.5f, pt.y + 0.8f),
                            )
                            drawCircle(brush = rivetBrush, radius = rivetR, center = pt)
                        }
                    }
                },
            content = content,
        )
    }
}

/**
 * مدالیون برنجی فاز (هلال ماه برای شب / خورشید طلایی برای روز / ترازو-چکش برای رأی‌گیری / جام برای پیروزی).
 */
@Composable
internal fun MafiaPhaseMedallion(
    mood: MafiaNoirMood,
    dayRound: Int,
    phaseLabelFa: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = when (mood) {
        MafiaNoirMood.NIGHT -> Color(0xFF9AB8FF)
        MafiaNoirMood.DAY -> Color(0xFFF6C25B)
        MafiaNoirMood.TRIAL -> Color(0xFFFF7A8A)
        MafiaNoirMood.VICTORY -> MafiaNoirPalette.BrassBright
    }
    val container = when (mood) {
        MafiaNoirMood.NIGHT -> Color(0xE0111932)
        MafiaNoirMood.DAY -> Color(0xE02A1A0E)
        MafiaNoirMood.TRIAL -> Color(0xE0320E16)
        MafiaNoirMood.VICTORY -> Color(0xE02B1F0A)
    }
    val roundLabel = if (mood == MafiaNoirMood.NIGHT) {
        "شب ${PersianDigits.format(dayRound)}"
    } else {
        "روز ${PersianDigits.format(dayRound)}"
    }
    val pillText = if (compact) {
        mafiaBidiIsolate(roundLabel)
    } else {
        "${mafiaBidiIsolate(roundLabel)} • $phaseLabelFa"
    }
    Surface(
        shape = CircleShape,
        color = container,
        border = BorderStroke(if (compact) 1.dp else 1.2.dp, accent.copy(alpha = 0.72f)),
        modifier = modifier
            .heightIn(max = if (compact) 28.dp else 34.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$roundLabel $phaseLabelFa"
            },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 2.5.dp else 4.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
        ) {
            MafiaCelestialEmblem(
                mood = mood,
                tint = accent,
                sizeDp = if (compact) 14.dp else 17.dp,
            )
            Text(
                text = pillText,
                style = mafiaTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    if (compact) 9.5.sp else 11.sp,
                    if (compact) 11.5.sp else 13.5.sp,
                    tabularNums = true,
                ),
                fontWeight = FontWeight.Black,
                color = MafiaNoirPalette.IvoryCream,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MafiaCelestialEmblem(
    mood: MafiaNoirMood,
    tint: Color,
    sizeDp: Dp,
) {
    when (mood) {
        MafiaNoirMood.NIGHT -> Image(
            painter = painterResource(id = R.drawable.ic_noir_night_moon),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(sizeDp + 2.dp),
        )
        MafiaNoirMood.DAY -> Image(
            painter = painterResource(id = R.drawable.ic_noir_day_sun),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(sizeDp + 2.dp),
        )
        MafiaNoirMood.TRIAL -> Image(
            painter = painterResource(id = R.drawable.ic_noir_vote_gavel),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(sizeDp + 2.dp),
        )
        MafiaNoirMood.VICTORY -> Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(sizeDp),
        )
    }
}

/**
 * شمارنده فشرده زنده / حذف‌شده با ایزوله‌سازی BiDi و ارقام هم‌عرض.
 */
@Composable
internal fun MafiaAliveCountPill(
    aliveCount: Int,
    deadCount: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = MafiaNoirPalette.ObsidianPlaque,
        border = BorderStroke(0.9.dp, MafiaNoirPalette.BrassMid.copy(alpha = 0.52f)),
        modifier = modifier
            .heightIn(max = if (compact) 26.dp else 30.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${PersianDigits.format(aliveCount)} زنده و ${PersianDigits.format(deadCount)} حذف‌شده"
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 9.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MafiaNoirPalette.EmeraldBright,
                    modifier = Modifier.size(if (compact) 11.dp else 13.dp),
                )
                Text(
                    text = mafiaBidiIsolate(PersianDigits.format(aliveCount)),
                    style = mafiaTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        if (compact) 9.5.sp else 11.sp,
                        if (compact) 11.sp else 13.sp,
                        tabularNums = true,
                    ),
                    fontWeight = FontWeight.Black,
                    color = MafiaNoirPalette.EmeraldBright,
                    maxLines = 1,
                )
            }
            if (deadCount > 0) {
                Text(
                    text = "•",
                    style = mafiaTightTextStyle(MaterialTheme.typography.labelSmall, 9.sp, 11.sp),
                    color = MafiaNoirPalette.TextMutedWarm.copy(alpha = 0.5f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOff,
                        contentDescription = null,
                        tint = MafiaNoirPalette.CrimsonBright,
                        modifier = Modifier.size(if (compact) 11.dp else 13.dp),
                    )
                    Text(
                        text = mafiaBidiIsolate(PersianDigits.format(deadCount)),
                        style = mafiaTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            if (compact) 9.5.sp else 11.sp,
                            if (compact) 11.sp else 13.sp,
                            tabularNums = true,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MafiaNoirPalette.CrimsonBright,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * تایمر برنجی فشرده با ارقام هم‌عرض `tnum` و هشدار قرمز زیر ۱۰ ثانیه.
 */
@Composable
internal fun MafiaTimerPlaque(
    remainingMs: Long,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val totalSec = ((remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val formatted = "${PersianDigits.format(mins).padStart(2, '۰')}:${PersianDigits.format(secs).padStart(2, '۰')}"
    val isUrgent = totalSec <= 10
    val accent = if (isUrgent) MafiaNoirPalette.CrimsonBright else MafiaNoirPalette.BrassBright

    Surface(
        shape = CircleShape,
        color = if (isUrgent) Color(0xE83D0D16) else MafiaNoirPalette.ObsidianPlaque,
        border = BorderStroke(
            if (isUrgent) 1.2.dp else 0.9.dp,
            if (isUrgent) MafiaNoirPalette.CrimsonBright else MafiaNoirPalette.BrassMid.copy(alpha = 0.6f),
        ),
        modifier = modifier
            .heightIn(max = if (compact) 26.dp else 30.dp)
            .testTag("mafia_hud_timer_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp),
            )
            Text(
                text = mafiaBidiIsolate(formatted),
                style = mafiaTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    if (compact) 9.5.sp else 11.sp,
                    if (compact) 11.sp else 13.sp,
                    tabularNums = true,
                ),
                fontWeight = FontWeight.Black,
                color = accent,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * پرونده صندلی بازیکن در شورای شهر (Dossier) با تم ابسیدین و برنج.
 *
 * **تضمین محرمانگی:** فیلد [publiclyRevealedRole] صرفاً زمانی مقداردهی می‌شود که نقش بازیکن
 * به‌صورت عمومی در وضعیت بازی افشا شده باشد (مثل پایان بازی یا تاریخچه حذف‌شده‌ها هنگام فعال بودن افشای نقش).
 */
@Composable
internal fun MafiaCouncilSeatDossier(
    displayName: String,
    isAlive: Boolean,
    voteCount: Int = 0,
    isAccusedOrSpeaker: Boolean = false,
    isSelected: Boolean = false,
    isLocalPlayer: Boolean = false,
    publiclyRevealedRole: MafiaRole? = null,
    compact: Boolean = false,
    enabled: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val roleVisual = publiclyRevealedRole?.let { mafiaRoleVisual(it) }
    val borderColor = when {
        isSelected -> MafiaNoirPalette.BrassBright
        isAccusedOrSpeaker -> Color(0xFFF6C25B)
        !isAlive -> MafiaNoirPalette.CrimsonAccent.copy(alpha = 0.45f)
        roleVisual != null -> roleVisual.accent.copy(alpha = 0.58f)
        isLocalPlayer -> MafiaNoirPalette.EmeraldBright.copy(alpha = 0.55f)
        else -> MafiaNoirPalette.BrassMid.copy(alpha = 0.34f)
    }
    val containerColor = when {
        isSelected -> Color(0xF0352512)
        isAccusedOrSpeaker -> Color(0xEE2C1E0F)
        !isAlive -> Color(0xB8140E0F)
        else -> MafiaNoirPalette.ObsidianDossier
    }
    val borderWidth = if (isSelected || isAccusedOrSpeaker) 1.5.dp else 1.dp
    val initial = displayName.trim().firstOrNull()?.toString() ?: "ب"

    val innerContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 8.dp else 11.dp,
                    vertical = if (compact) 6.dp else 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp),
        ) {
            // نشان آواتار / حلقه انتخاب / مهر نقش افشاشده
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (compact) 28.dp else 34.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSelected -> MafiaNoirPalette.BrassMid.copy(alpha = 0.32f)
                            !isAlive -> Color(0x407A1C26)
                            roleVisual != null -> roleVisual.teamBg
                            else -> Color(0x28D4A24C)
                        }
                    )
                    .border(1.dp, borderColor, CircleShape),
            ) {
                when {
                    isSelected -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MafiaNoirPalette.BrassBright,
                        modifier = Modifier.size(if (compact) 16.dp else 19.dp),
                    )
                    roleVisual != null -> Icon(
                        imageVector = roleVisual.icon,
                        contentDescription = publiclyRevealedRole.titleFa,
                        tint = roleVisual.accent,
                        modifier = Modifier.size(if (compact) 15.dp else 18.dp),
                    )
                    !isAlive -> Icon(
                        imageVector = Icons.Rounded.PersonOff,
                        contentDescription = "حذف‌شده",
                        tint = MafiaNoirPalette.CrimsonBright.copy(alpha = 0.85f),
                        modifier = Modifier.size(if (compact) 14.dp else 17.dp),
                    )
                    else -> Text(
                        text = initial,
                        style = mafiaTightTextStyle(
                            MaterialTheme.typography.labelLarge,
                            if (compact) 11.sp else 13.sp,
                            if (compact) 12.sp else 14.sp,
                        ),
                        fontWeight = FontWeight.Black,
                        color = MafiaNoirPalette.BrassBright,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (isLocalPlayer) "$displayName (شما)" else displayName,
                    style = mafiaTightTextStyle(
                        MaterialTheme.typography.bodySmall,
                        if (compact) 10.5.sp else 12.5.sp,
                        if (compact) 13.sp else 15.sp,
                    ),
                    fontWeight = if (isSelected || isAccusedOrSpeaker || isLocalPlayer) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isAlive) MafiaNoirPalette.IvoryCream else MafiaNoirPalette.SepiaDead,
                    textDecoration = if (isAlive) null else TextDecoration.LineThrough,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val statusText = when {
                    publiclyRevealedRole != null -> publiclyRevealedRole.titleFa
                    !isAlive -> "حذف‌شده"
                    isAccusedOrSpeaker -> "متهم / دفاعیه"
                    else -> null
                }
                if (statusText != null) {
                    Text(
                        text = statusText,
                        style = mafiaTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            if (compact) 8.5.sp else 10.sp,
                            if (compact) 10.5.sp else 12.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = when {
                            roleVisual != null -> roleVisual.accent
                            !isAlive -> MafiaNoirPalette.CrimsonBright.copy(alpha = 0.88f)
                            else -> Color(0xFFF6C25B)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (voteCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MafiaNoirPalette.CrimsonAccent.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, MafiaNoirPalette.BrassBright),
                ) {
                    Text(
                        text = mafiaBidiIsolate("${PersianDigits.format(voteCount)} رأی"),
                        style = mafiaTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            if (compact) 8.5.sp else 10.sp,
                            if (compact) 10.5.sp else 12.sp,
                            tabularNums = true,
                        ),
                        fontWeight = FontWeight.Black,
                        color = MafiaNoirPalette.IvoryCream,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(if (compact) 11.dp else 14.dp),
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            modifier = modifier.heightIn(min = 48.dp),
            content = innerContent,
        )
    } else {
        Surface(
            shape = RoundedCornerShape(if (compact) 11.dp else 14.dp),
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            modifier = modifier,
            content = innerContent,
        )
    }
}

/**
 * سربرگ فشرده بخش شورای بازیکنان (لندسکیپ و پرتره).
 */
@Composable
internal fun MafiaCouncilZoneHeader(
    titleFa: String,
    badgeFa: String? = null,
    accent: Color = MafiaNoirPalette.BrassBright,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = titleFa,
            style = mafiaTightTextStyle(
                MaterialTheme.typography.labelLarge,
                11.5.sp,
                14.sp,
            ),
            fontWeight = FontWeight.Black,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!badgeFa.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = MafiaNoirPalette.ObsidianPlaque,
                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = badgeFa,
                    style = mafiaTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 11.5.sp, tabularNums = true),
                    fontWeight = FontWeight.Bold,
                    color = MafiaNoirPalette.IvoryCream,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/**
 * مهر/نورپردازی غیرمسدودکننده گذار فاز نوآر در مافیا (شب / طلوع صبح / محاکمه و رأی‌گیری).
 * - کاملاً تابع سرعت انیمیشن سراسری ([LocalGameAnimationSpeed]) و تنظیم انیمیشن کاربر
 * - کاملاً آنی در تست‌ها (`GamePacingConfig.instantForTests = true`)
 * - بدون هیچ‌گونه `shadowElevation` سنگین نرم‌افزاری
 */
@Composable
internal fun MafiaNoirTransitionBanner(
    phase: MafiaPhase,
    dayRound: Int,
    modifier: Modifier = Modifier,
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val spec = remember(phase, dayRound) {
        when (phase) {
            MafiaPhase.NIGHT_ACTIONS -> Triple(
                R.drawable.ic_noir_night_moon,
                "شب ${mafiaBidiIsolate(PersianDigits.format(dayRound))} آغاز شد",
                Color(0xFF9AB8FF),
            )
            MafiaPhase.MORNING_REPORT -> Triple(
                R.drawable.ic_noir_day_sun,
                "طلوع صبح روز ${mafiaBidiIsolate(PersianDigits.format(dayRound))}",
                Color(0xFFF6C25B),
            )
            MafiaPhase.DEFENSE -> Triple(
                R.drawable.ic_noir_vote_gavel,
                "جلسه دفاعیه",
                Color(0xFFF6C25B),
            )
            MafiaPhase.ELIMINATION_VOTE -> Triple(
                R.drawable.ic_noir_vote_gavel,
                "رأی نهایی خروج",
                MafiaNoirPalette.CrimsonBright,
            )
            else -> null
        }
    }

    var visible by remember(phase, dayRound) { mutableStateOf(false) }
    LaunchedEffect(phase, dayRound, animationsEnabled, animSpeed) {
        if (spec == null || !animationsEnabled || GamePacingConfig.instantForTests) {
            visible = false
            return@LaunchedEffect
        }
        visible = true
        val holdMs = animSpeed.scaleDurationMs(1350).coerceIn(350, 2600).toLong()
        delay(holdMs)
        visible = false
    }

    val enterMs = animSpeed.scaleDurationMs(240).coerceIn(100, 480)
    val exitMs = animSpeed.scaleDurationMs(260).coerceIn(100, 520)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = visible && spec != null,
            enter = fadeIn(tween(enterMs)) + scaleIn(initialScale = 0.88f, animationSpec = tween(enterMs, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(exitMs)) + scaleOut(targetScale = 0.94f, animationSpec = tween(exitMs)),
        ) {
            val (drawableRes, titleFa, accent) = spec ?: return@AnimatedVisibility
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xF011141C),
                border = BorderStroke(1.4.dp, accent.copy(alpha = 0.82f)),
                modifier = Modifier
                    .padding(top = 56.dp, start = 20.dp, end = 20.dp)
                    .testTag("mafia_noir_transition_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = titleFa,
                        style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 13.5.sp, 17.sp),
                        fontWeight = FontWeight.Black,
                        color = MafiaNoirPalette.IvoryCream,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

