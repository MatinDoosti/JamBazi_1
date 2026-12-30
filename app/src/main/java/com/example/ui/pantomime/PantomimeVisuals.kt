package com.example.ui.pantomime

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimeTeam
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig

internal object PantomimePalette {
    val VelvetDeep = PantomimeStagePalette.WalnutDeep
    val VelvetStage = PantomimeStagePalette.CurtainCenter
    val VelvetCard = PantomimeStagePalette.WalnutCard
    val VelvetBorder = PantomimeStagePalette.BrassMid.copy(alpha = 0.48f)
    val StageGold = PantomimeStagePalette.BrassBright
    val StageGoldDeep = PantomimeStagePalette.BrassDeep
    val IvoryText = PantomimeStagePalette.IvoryCream
    val IvoryMuted = PantomimeStagePalette.TextMutedWarm
    val SuccessEmerald = PantomimeStagePalette.EmeraldAccent
    val WarningAmber = PantomimeStagePalette.AmberUrgent
    val DangerCrimson = Color(0xFFEF4444)

    fun teamColor(token: String): Color = when (token) {
        "crimson" -> Color(0xFFE11D48)
        "teal" -> Color(0xFF14B8A6)
        "amber" -> Color(0xFFF59E0B)
        "indigo" -> Color(0xFF6366F1)
        "emerald" -> Color(0xFF10B981)
        "violet" -> Color(0xFF8B5CF6)
        else -> StageGold
    }

    fun difficultyColor(difficulty: PantomimeDifficulty): Color = when (difficulty) {
        PantomimeDifficulty.EASY -> Color(0xFF22C55E)
        PantomimeDifficulty.MEDIUM -> Color(0xFFF59E0B)
        PantomimeDifficulty.HARD -> Color(0xFFF43F5E)
    }
}

/**
 * قاب صحنه تئاتر با بافت چوب گردو، گوشه‌بندی برنجی کش‌شده و نورپردازی گرم.
 */
@Composable
internal fun TheaterSpotlightCard(
    modifier: Modifier = Modifier,
    highlightColor: Color = PantomimePalette.StageGold,
    compact: Boolean = false,
    content: @Composable () -> Unit
) {
    val cornerRadius = if (compact) 16.dp else 22.dp
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = PantomimeStagePalette.WalnutCard,
        border = BorderStroke(if (compact) 1.4.dp else 1.8.dp, highlightColor.copy(alpha = 0.62f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val wash = Brush.verticalGradient(
                        colors = listOf(
                            highlightColor.copy(alpha = 0.14f),
                            PantomimeStagePalette.CurtainMid.copy(alpha = 0.30f),
                            PantomimeStagePalette.WalnutCardInner.copy(alpha = 0.85f)
                        )
                    )
                    val inset = (if (compact) 5.dp else 8.dp).toPx()
                    val len = (if (compact) 11.dp else 15.dp).toPx()
                    val stroke = Stroke(width = 1.2.dp.toPx())
                    val brassCorner = highlightColor.copy(alpha = 0.45f)
                    val corners = listOf(
                        Path().apply {
                            moveTo(inset, inset + len)
                            lineTo(inset, inset)
                            lineTo(inset + len, inset)
                        },
                        Path().apply {
                            moveTo(size.width - inset - len, inset)
                            lineTo(size.width - inset, inset)
                            lineTo(size.width - inset, inset + len)
                        },
                        Path().apply {
                            moveTo(inset, size.height - inset - len)
                            lineTo(inset, size.height - inset)
                            lineTo(inset + len, size.height - inset)
                        },
                        Path().apply {
                            moveTo(size.width - inset - len, size.height - inset)
                            lineTo(size.width - inset, size.height - inset)
                            lineTo(size.width - inset, size.height - inset - len)
                        }
                    )
                    onDrawBehind {
                        drawRect(brush = wash)
                        corners.forEach { drawPath(it, color = brassCorner, style = stroke) }
                    }
                }
                .padding(if (compact) 7.dp else 14.dp)
        ) {
            content()
        }
    }
}

/**
 * کارت کلمه/عبارت مخفی با طراحی عاجی و زه برنجی تئاتر.
 * برای کاربران غیرمجاز هرگز متن واژه را رندر نمی‌کند.
 */
@Composable
internal fun TheaterCueCard(
    wordText: String,
    hintTag: String?,
    category: PantomimeCategory?,
    difficulty: PantomimeDifficulty,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pantomime_cue_card"),
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        color = PantomimeStagePalette.ParchmentBg,
        border = BorderStroke(if (compact) 1.8.dp else 2.2.dp, pmBrassBorderBrush())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val inset = (if (compact) 5.dp else 7.dp).toPx()
                    val len = (if (compact) 10.dp else 14.dp).toPx()
                    val stroke = Stroke(width = 1.25.dp.toPx())
                    val color = PantomimeStagePalette.BrassMid.copy(alpha = 0.72f)
                    val corners = listOf(
                        Path().apply {
                            moveTo(inset, inset + len)
                            lineTo(inset, inset)
                            lineTo(inset + len, inset)
                        },
                        Path().apply {
                            moveTo(size.width - inset - len, inset)
                            lineTo(size.width - inset, inset)
                            lineTo(size.width - inset, inset + len)
                        },
                        Path().apply {
                            moveTo(inset, size.height - inset - len)
                            lineTo(inset, size.height - inset)
                            lineTo(inset + len, size.height - inset)
                        },
                        Path().apply {
                            moveTo(size.width - inset - len, size.height - inset)
                            lineTo(size.width - inset, size.height - inset)
                            lineTo(size.width - inset, size.height - inset - len)
                        }
                    )
                    onDrawBehind {
                        corners.forEach { drawPath(it, color = color, style = stroke) }
                    }
                }
                .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = if (compact) 6.dp else 16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (category != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x1C7C2D12),
                            border = BorderStroke(1.dp, Color(0x44815617))
                        ) {
                            Text(
                                text = category.labelFa,
                                style = pmTightTextStyle(
                                    MaterialTheme.typography.labelSmall,
                                    if (compact) 9.5.sp else 11.sp,
                                    13.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = PantomimeStagePalette.HintOnParchment,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PantomimePalette.difficultyColor(difficulty).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, PantomimePalette.difficultyColor(difficulty).copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "${difficulty.labelFa} ${pmBidiIsolate("+${PersianDigits.format(difficulty.points)}")}",
                            style = pmTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                if (compact) 9.5.sp else 11.sp,
                                13.sp,
                                tabularNums = true
                            ),
                            fontWeight = FontWeight.Black,
                            color = PantomimeStagePalette.InkOnParchment,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(1.dp)
                        .background(PantomimeStagePalette.BrassMid.copy(alpha = 0.45f))
                )
                Text(
                    text = wordText,
                    style = pmTightTextStyle(
                        MaterialTheme.typography.headlineMedium,
                        if (compact) 19.sp else 24.sp,
                        if (compact) 24.sp else 30.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = PantomimeStagePalette.InkOnParchment,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!hintTag.isNullOrBlank()) {
                    Text(
                        text = "راهنمای اجرا: $hintTag",
                        style = pmTightTextStyle(
                            MaterialTheme.typography.labelMedium,
                            if (compact) 10.5.sp else 12.sp,
                            if (compact) 14.sp else 16.sp
                        ),
                        color = PantomimeStagePalette.HintOnParchment,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * کارت مهروموم‌شده «کلمه مخفی» برای بینندگان غیرمجاز در حالت شبکه یا تحویل گوشی.
 */
@Composable
internal fun TheaterMaskedWordCard(
    subtitleFa: String,
    category: PantomimeCategory?,
    difficulty: PantomimeDifficulty,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pantomime_masked_word_card"),
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        color = PantomimeStagePalette.ObsidianDeck,
        border = BorderStroke(1.5.dp, PantomimeStagePalette.BrassMid.copy(alpha = 0.58f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 12.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_pantomime_stage_mask),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 30.dp else 36.dp)
                )
                Surface(
                    shape = CircleShape,
                    color = PantomimeStagePalette.CurtainCenter,
                    border = BorderStroke(1.2.dp, PantomimeStagePalette.BrassBright.copy(alpha = 0.72f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "کلمه مخفی است",
                        tint = PantomimeStagePalette.BrassBright,
                        modifier = Modifier
                            .padding(if (compact) 8.dp else 10.dp)
                            .size(if (compact) 20.dp else 24.dp)
                    )
                }
            }
            Text(
                text = "کلمه مخفی",
                style = pmTightTextStyle(
                    MaterialTheme.typography.titleMedium,
                    if (compact) 14.sp else 17.sp,
                    if (compact) 18.sp else 22.sp
                ),
                fontWeight = FontWeight.Black,
                color = PantomimeStagePalette.BrassBright
            )
            Text(
                text = subtitleFa,
                style = pmTightTextStyle(
                    MaterialTheme.typography.bodySmall,
                    if (compact) 11.sp else 12.5.sp,
                    if (compact) 15.sp else 17.sp
                ),
                color = PantomimeStagePalette.TextMutedWarm,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (category != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = category.labelFa,
                            style = pmTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 13.sp),
                            color = PantomimeStagePalette.IvoryCream,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                PantomimeDifficultyBadge(difficulty = difficulty, compact = compact)
            }
        }
    }
}

/**
 * نوار امتیازدهی افقی و جمع‌وجور تیم‌ها با نشان هندسی متمایز برای کوررنگی.
 */
@Composable
internal fun PantomimeScoreboardBar(
    teams: List<PantomimeTeam>,
    activeTeamIndex: Int,
    roundNumber: Int,
    totalRounds: Int,
    compact: Boolean = false,
    showRoundHeader: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        if (showRoundHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "دور ${pmBidiIsolate("${PersianDigits.format(roundNumber.coerceAtMost(totalRounds))} / ${PersianDigits.format(totalRounds)}")}",
                    style = pmTightTextStyle(
                        MaterialTheme.typography.labelLarge,
                        if (compact) 11.sp else 12.5.sp,
                        15.sp,
                        tabularNums = true
                    ),
                    color = PantomimeStagePalette.BrassBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "نبرد تیمی پانتومیم",
                    style = pmTightTextStyle(
                        MaterialTheme.typography.labelMedium,
                        if (compact) 10.5.sp else 11.5.sp,
                        14.sp
                    ),
                    color = PantomimeStagePalette.TextMutedWarm
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("pantomime_scoreboard_strip"),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            teams.forEachIndexed { idx, team ->
                val isActive = idx == activeTeamIndex
                val accent = PantomimePalette.teamColor(team.colorToken)
                val crest = pmTeamCrestGlyph(team.colorToken)
                Surface(
                    shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
                    color = if (isActive) {
                        PantomimeStagePalette.ObsidianDeck
                    } else {
                        PantomimeStagePalette.WalnutCardInner
                    },
                    border = BorderStroke(
                        width = if (isActive) 1.8.dp else 1.dp,
                        color = if (isActive) PantomimeStagePalette.BrassBright else accent.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.semantics(mergeDescendants = true) {}
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compact) 8.dp else 10.dp,
                            vertical = if (compact) 4.dp else 6.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = crest,
                            style = pmTightTextStyle(MaterialTheme.typography.labelSmall, if (compact) 10.sp else 11.sp, 13.sp),
                            color = accent
                        )
                        Text(
                            text = team.nameFa,
                            style = pmTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                if (compact) 10.5.sp else 12.sp,
                                15.sp
                            ),
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = PantomimeStagePalette.IvoryCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = accent.copy(alpha = 0.28f)
                        ) {
                            Text(
                                text = pmBidiIsolate(PersianDigits.format(team.score)),
                                style = pmTightTextStyle(
                                    MaterialTheme.typography.labelLarge,
                                    if (compact) 11.sp else 12.5.sp,
                                    14.sp,
                                    tabularNums = true
                                ),
                                fontWeight = FontWeight.Black,
                                color = PantomimeStagePalette.IvoryCream,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * نشانگر دایره‌ای شمارش معکوس تایمر اجرا با ارقام هم‌عرض (`tnum`) و ضربان هشدار در زمان کم.
 */
@Composable
internal fun PantomimeCountdownRing(
    remainingSec: Int,
    totalSec: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 104.dp
) {
    val safeTotal = totalSec.coerceAtLeast(1)
    val fraction = (remainingSec.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val isUrgent = remainingSec <= 10
    val ringColor = when {
        isUrgent -> PantomimePalette.DangerCrimson
        remainingSec <= 25 -> PantomimePalette.WarningAmber
        else -> PantomimePalette.StageGold
    }
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animSpeed = LocalGameAnimationSpeed.current
    val pulseScale = if (isUrgent && animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "pm_timer_pulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = animSpeed.scaleDurationMs(420).coerceAtLeast(120),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pm_timer_pulse_scale"
        ).value
    } else {
        1f
    }

    Box(
        modifier = modifier
            .size(ringSize)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .testTag("pantomime_timer_ring"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = (ringSize * 0.085f).toPx().coerceAtLeast(5.dp.toPx())
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawCircle(
                color = PantomimeStagePalette.WalnutCardInner.copy(alpha = 0.7f),
                radius = (size.minDimension - strokePx) / 2f
            )
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = pmBidiIsolate(PersianDigits.format(remainingSec)),
                style = pmTightTextStyle(
                    MaterialTheme.typography.headlineLarge,
                    if (ringSize < 84.dp) 22.sp else 30.sp,
                    if (ringSize < 84.dp) 24.sp else 32.sp,
                    tabularNums = true
                ),
                fontWeight = FontWeight.Black,
                color = ringColor
            )
            Text(
                text = "ثانیه",
                style = pmTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    if (ringSize < 84.dp) 9.sp else 11.sp,
                    12.sp
                ),
                color = PantomimeStagePalette.TextMutedWarm
            )
        }
    }
}

/**
 * نشانگر دانه‌ای خطاهای ثبت‌شده در نوبت جاری با اعداد ایزوله‌شده BiDi.
 */
@Composable
internal fun PantomimeFoulPipsRow(
    foulsCount: Int,
    maxFouls: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
    ) {
        Text(
            text = "خطا:",
            style = pmTightTextStyle(MaterialTheme.typography.labelMedium, if (compact) 10.5.sp else 11.5.sp, 14.sp),
            color = PantomimeStagePalette.TextMutedWarm
        )
        repeat(maxFouls.coerceAtLeast(1)) { idx ->
            val filled = idx < foulsCount
            Surface(
                modifier = Modifier.size(if (compact) 13.dp else 15.dp),
                shape = CircleShape,
                color = if (filled) PantomimePalette.DangerCrimson else Color.White.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (filled) PantomimeStagePalette.RubyBright else Color.White.copy(alpha = 0.30f)
                )
            ) {}
        }
        Text(
            text = pmBidiIsolate("${PersianDigits.format(foulsCount)}/${PersianDigits.format(maxFouls)}"),
            style = pmTightTextStyle(
                MaterialTheme.typography.labelMedium,
                if (compact) 10.5.sp else 11.5.sp,
                14.sp,
                tabularNums = true
            ),
            fontWeight = FontWeight.Bold,
            color = if (foulsCount > 0) PantomimeStagePalette.RubyBright else PantomimeStagePalette.TextMutedWarm
        )
    }
}

/**
 * نشان کوچک سطح سختی و امتیاز واژه.
 */
@Composable
internal fun PantomimeDifficultyBadge(
    difficulty: PantomimeDifficulty,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = PantomimePalette.difficultyColor(difficulty)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.72f))
    ) {
        Text(
            text = "${difficulty.labelFa} ${pmBidiIsolate("${PersianDigits.format(difficulty.points)}+")}",
            style = pmTightTextStyle(
                MaterialTheme.typography.labelMedium,
                if (compact) 10.sp else 11.sp,
                13.sp,
                tabularNums = true
            ),
            fontWeight = FontWeight.Bold,
            color = PantomimeStagePalette.IvoryCream,
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 2.dp else 3.dp)
        )
    }
}
