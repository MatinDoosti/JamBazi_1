package com.example.ui.trivia

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaLifeline
import com.example.game.trivia.TriviaPlayerState
import com.example.game.trivia.TriviaQuestion
import com.example.game.trivia.TriviaStanding
import com.example.game.trivia.TriviaVariant
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GamePacingConfig
import com.example.ui.session.LocalSessionChatAction
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class TriviaOptionPalette(
    val shapeGlyph: String,
    val letterFa: String,
    val topColor: Color,
    val bottomLipColor: Color
)

internal val TRIVIA_OPTION_PALETTES: List<TriviaOptionPalette> = listOf(
    TriviaOptionPalette("▲", "الف", Color(0xFFD62246), Color(0xFF8C142D)), // Ruby
    TriviaOptionPalette("◆", "ب", Color(0xFF1D4ED8), Color(0xFF15348F)),   // Sapphire
    TriviaOptionPalette("●", "ج", Color(0xFFC96F06), Color(0xFF824305)),   // Brass Amber
    TriviaOptionPalette("■", "د", Color(0xFF04875D), Color(0xFF04553B))    // Emerald
)

/**
 * پرتوهای نورانی برنجی-طلایی استودیوی کوییز؛ وقتی انیمیشن خاموش یا در حالت تست باشد ثابت رسم می‌شود.
 */
@Composable
fun TriviaSpotlightOverlay(modifier: Modifier = Modifier) {
    val animateBeams = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val sway: Float = if (animateBeams) {
        val speedMultiplier = LocalGameAnimationSpeed.current.durationMultiplier
        val durationMs = (5200f * speedMultiplier).roundToInt().coerceAtLeast(1800)
        val swayTransition = rememberInfiniteTransition(label = "trivia_spotlight_sway")
        val animated by swayTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "trivia_sway_phase"
        )
        animated
    } else {
        0.15f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shift = sway * w * 0.08f

        val leftBeam = Path().apply {
            moveTo(w * 0.14f, 0f)
            lineTo(w * 0.42f + shift, h)
            lineTo(w * 0.02f + shift, h)
            close()
        }
        drawPath(
            path = leftBeam,
            brush = Brush.verticalGradient(
                colors = listOf(
                    TriviaTablePalette.BrassBright.copy(alpha = 0.11f),
                    TriviaTablePalette.BrassMid.copy(alpha = 0.01f)
                )
            )
        )
        val rightBeam = Path().apply {
            moveTo(w * 0.86f, 0f)
            lineTo(w * 0.98f - shift, h)
            lineTo(w * 0.58f - shift, h)
            close()
        }
        drawPath(
            path = rightBeam,
            brush = Brush.verticalGradient(
                colors = listOf(
                    TriviaTablePalette.BrassBright.copy(alpha = 0.095f),
                    TriviaTablePalette.BrassMid.copy(alpha = 0.01f)
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    TriviaTablePalette.BrassMid.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.34f),
                radius = maxOf(w, h) * 0.48f
            ),
            radius = maxOf(w, h) * 0.48f,
            center = Offset(w * 0.5f, h * 0.34f)
        )
    }
}

/**
 * نوار بالای مارکی استودیو با قاب چوب گردو و برنج دوبل، دکمه خروج ۴۸dp، شمارنده BiDi و دکمه چت اختیاری.
 */
@Composable
fun TriviaMarqueeHeader(
    currentQuestionNumber: Int,
    totalQuestions: Int,
    variant: TriviaVariant,
    isDoublePoints: Boolean,
    modeTagFa: String?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val chatAction = LocalSessionChatAction.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
    ) {
        IconButton(
            onClick = onExit,
            modifier = Modifier.testTag("trivia_exit_btn")
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 34.dp else 38.dp)
                    .clip(CircleShape)
                    .background(TriviaTablePalette.ObsidianPlaque),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, TriviaTablePalette.BrassMid.copy(alpha = 0.72f)),
                    modifier = Modifier.fillMaxSize()
                ) {}
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "خروج",
                    tint = TriviaTablePalette.IvoryCream,
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                )
            }
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = TriviaTablePalette.ObsidianPlaque,
                border = BorderStroke(1.4.dp, tvBrassBorderBrush())
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 10.dp else 14.dp,
                        vertical = if (compact) 4.dp else 6.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_trivia_spotlight_trophy),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                    )
                    Text(
                        text = "سوال ${tvBidiIsolate(PersianDigits.format(currentQuestionNumber))} از ${tvBidiIsolate(PersianDigits.format(totalQuestions))}",
                        style = tvTightTextStyle(
                            base = MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 12.sp else 13.5.sp,
                            lineHeight = if (compact) 15.sp else 17.sp,
                            tabularNums = true
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = TriviaTablePalette.BrassBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isDoublePoints) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = TriviaTablePalette.RubyAccent,
                            border = BorderStroke(1.dp, TriviaTablePalette.BrassBright.copy(alpha = 0.75f))
                        ) {
                            Text(
                                text = tvBidiIsolate("۲× امتیاز!"),
                                style = tvTightTextStyle(
                                    base = MaterialTheme.typography.labelSmall,
                                    fontSize = if (compact) 10.sp else 11.sp,
                                    lineHeight = if (compact) 12.sp else 14.sp,
                                    tabularNums = true
                                ),
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                    } else if (!modeTagFa.isNullOrBlank() && !compact) {
                        Text(
                            text = "• $modeTagFa",
                            style = tvTightTextStyle(
                                base = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            ),
                            color = TriviaTablePalette.TextMutedWarm,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (chatAction != null) {
                chatAction()
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = TriviaTablePalette.WalnutCardInner,
                border = BorderStroke(1.1.dp, TriviaTablePalette.BrassMid.copy(alpha = 0.55f))
            ) {
                Text(
                    text = when (variant) {
                        TriviaVariant.CLASSIC_10 -> "کلاسیک"
                        TriviaVariant.SURVIVAL_3_LIVES -> "بقا"
                        TriviaVariant.SPEED_BLITZ -> "سرعتی"
                        TriviaVariant.CATEGORY_PICK -> "موضوعی"
                    },
                    style = tvTightTextStyle(
                        base = MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                        lineHeight = if (compact) 13.sp else 15.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = TriviaTablePalette.IvoryCream,
                    modifier = Modifier.padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 4.dp else 6.dp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * نوار فشرده پلاک‌های امتیاز، قلب‌های بقا، شعله زنجیره و تیک ثبت پاسخ با ارقام هم‌عرض `tnum` و ایزوله‌سازی BiDi.
 */
@Composable
fun TriviaScoreboardStrip(
    players: List<TriviaPlayerState>,
    variant: TriviaVariant,
    highlightPlayerId: PlayerId?,
    answeredPlayerIds: Set<PlayerId>,
    showAnsweredBadges: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val sorted = remember(players) {
        players.sortedWith(
            compareByDescending<TriviaPlayerState> { !it.isEliminated }
                .thenByDescending { it.score }
                .thenBy { it.seatIndex }
        )
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        sorted.forEach { p ->
            val isHighlighted = p.playerId == highlightPlayerId
            val hasAnswered = p.playerId in answeredPlayerIds
            val borderBrush = when {
                isHighlighted -> tvBrassBorderBrush()
                hasAnswered && showAnsweredBadges -> Brush.linearGradient(
                    listOf(TriviaTablePalette.EmeraldBright, TriviaTablePalette.EmeraldAccent)
                )
                else -> Brush.linearGradient(
                    listOf(
                        TriviaTablePalette.BrassMid.copy(alpha = if (p.isEliminated) 0.18f else 0.34f),
                        TriviaTablePalette.BrassDeep.copy(alpha = if (p.isEliminated) 0.14f else 0.28f)
                    )
                )
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (p.isEliminated) 0.48f else 1f),
                shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
                color = if (isHighlighted) {
                    TriviaTablePalette.WalnutCard
                } else {
                    TriviaTablePalette.ObsidianPlaque
                },
                border = BorderStroke(if (isHighlighted) 1.5.dp else 1.dp, borderBrush)
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 4.dp else 6.dp,
                        vertical = if (compact) 3.dp else 5.dp
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = p.displayName,
                            style = tvTightTextStyle(
                                base = MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 10.sp else 11.sp,
                                lineHeight = if (compact) 12.sp else 14.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (isHighlighted) TriviaTablePalette.BrassBright else TriviaTablePalette.IvoryCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showAnsweredBadges && hasAnswered) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "پاسخ داد",
                                tint = TriviaTablePalette.EmeraldBright,
                                modifier = Modifier.size(if (compact) 10.dp else 11.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = tvBidiIsolate(PersianDigits.format(p.score)),
                            style = tvTightTextStyle(
                                base = MaterialTheme.typography.labelMedium,
                                fontSize = if (compact) 11.sp else 12.5.sp,
                                lineHeight = if (compact) 13.sp else 15.sp,
                                tabularNums = true
                            ),
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1
                        )
                        if (p.currentStreak >= 2) {
                            Text(
                                text = tvBidiIsolate("×${PersianDigits.format(p.currentStreak)}🔥"),
                                style = tvTightTextStyle(
                                    base = MaterialTheme.typography.labelSmall,
                                    fontSize = if (compact) 9.sp else 10.sp,
                                    lineHeight = if (compact) 11.sp else 12.sp,
                                    tabularNums = true
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFB923C),
                                maxLines = 1
                            )
                        }
                    }
                    if (variant == TriviaVariant.SURVIVAL_3_LIVES) {
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            repeat(TriviaConstants.SURVIVAL_STARTING_LIVES) { idx ->
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = if (idx < p.livesRemaining) Color(0xFFF43F5E) else Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.size(if (compact) 9.dp else 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * کارت سه‌بعدی سوال با قاب برنجی دوبل و مخمل سورمه‌ای-گردویی.
 */
@Composable
fun TriviaQuestionCard(
    question: TriviaQuestion,
    isFaceUp: Boolean,
    turnBannerFa: String?,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = Color(question.category.accentColorHex)
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val speedMultiplier = LocalGameAnimationSpeed.current.durationMultiplier
    val flipMs = if (GamePacingConfig.instantForTests || !animationsEnabled) {
        0
    } else {
        (360f * speedMultiplier).roundToInt().coerceAtLeast(160)
    }
    val cardRadius = if (compact) 18.dp else 24.dp

    Card3DFlip(
        isFaceUp = isFaceUp,
        flipDurationMs = flipMs,
        modifier = modifier.fillMaxWidth(),
        backContent = {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(cardRadius),
                color = TriviaTablePalette.WalnutCard,
                border = BorderStroke(2.dp, tvBrassBorderBrush())
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "؟",
                        fontSize = if (compact) 46.sp else 64.sp,
                        fontWeight = FontWeight.Black,
                        color = TriviaTablePalette.BrassBright
                    )
                }
            }
        },
        frontContent = {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(cardRadius),
                color = TriviaTablePalette.ObsidianPanel,
                border = BorderStroke(
                    width = 1.8.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            TriviaTablePalette.BrassBright,
                            accent,
                            TriviaTablePalette.BrassMid,
                            TriviaTablePalette.BrassBright
                        )
                    )
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.20f),
                                    TriviaTablePalette.ObsidianPanel.copy(alpha = 0.35f),
                                    TriviaTablePalette.WalnutCardInner.copy(alpha = 0.65f)
                                )
                            )
                        )
                        .padding(
                            horizontal = if (compact) 11.dp else 16.dp,
                            vertical = if (compact) 8.dp else 14.dp
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent.copy(alpha = 0.26f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.85f))
                            ) {
                                Text(
                                    text = "${question.category.emoji} ${question.category.titleFa}",
                                    style = tvTightTextStyle(
                                        base = MaterialTheme.typography.labelMedium,
                                        fontSize = if (compact) 10.5.sp else 12.sp,
                                        lineHeight = if (compact) 13.sp else 15.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = TriviaTablePalette.IvoryCream,
                                    modifier = Modifier.padding(
                                        horizontal = if (compact) 8.dp else 10.dp,
                                        vertical = if (compact) 3.dp else 4.dp
                                    ),
                                    maxLines = 1
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (idx < question.difficulty.stars) {
                                            TriviaTablePalette.BrassBright
                                        } else {
                                            Color.White.copy(alpha = 0.20f)
                                        },
                                        modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                                    )
                                }
                            }
                        }

                        if (!turnBannerFa.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = TriviaTablePalette.BrassMid.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, TriviaTablePalette.BrassBright.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = turnBannerFa,
                                    style = tvTightTextStyle(
                                        base = MaterialTheme.typography.labelSmall,
                                        fontSize = if (compact) 10.sp else 11.sp,
                                        lineHeight = if (compact) 12.sp else 14.sp
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TriviaTablePalette.BrassBright,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                    maxLines = 1
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = question.prompt,
                                style = tvTightTextStyle(
                                    base = MaterialTheme.typography.titleMedium,
                                    fontSize = if (compact) 14.5.sp else 18.sp,
                                    lineHeight = if (compact) 21.sp else 27.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = TriviaTablePalette.IvoryCream,
                                textAlign = TextAlign.Center,
                                maxLines = if (compact) 4 else 5,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("trivia_question_prompt")
                            )
                        }
                    }
                }
            }
        }
    )
}

/**
 * نوار ۳ دکمه راهنمای کلاسیک مسابقه: `۵۰/۵۰`، `+۱۰ ثانیه`، `تعویض` با هدف لمسی حداقل ۴۸dp.
 */
@Composable
fun TriviaLifelineDock(
    playerState: TriviaPlayerState?,
    enabled: Boolean,
    onUseLifeline: (TriviaLifeline) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        TriviaLifeline.entries.forEach { lifeline ->
            val available = playerState?.hasLifeline(lifeline) == true
            val canTap = enabled && available
            val icon = when (lifeline) {
                TriviaLifeline.FIFTY_FIFTY -> Icons.Filled.Percent
                TriviaLifeline.EXTRA_TIME -> Icons.Filled.AccessTime
                TriviaLifeline.SKIP_SWAP -> Icons.Filled.SwapHoriz
            }
            val accent = when (lifeline) {
                TriviaLifeline.FIFTY_FIFTY -> Color(0xFF38BDF8)
                TriviaLifeline.EXTRA_TIME -> TriviaTablePalette.BrassBright
                TriviaLifeline.SKIP_SWAP -> Color(0xFFA78BFA)
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .alpha(if (available) 1f else 0.34f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = canTap) { onUseLifeline(lifeline) }
                    .testTag("trivia_lifeline_${lifeline.wireCode}"),
                shape = RoundedCornerShape(12.dp),
                color = if (canTap) {
                    TriviaTablePalette.ObsidianPanel
                } else {
                    TriviaTablePalette.ObsidianPlaque.copy(alpha = 0.62f)
                },
                border = BorderStroke(
                    width = if (canTap) 1.4.dp else 1.dp,
                    color = if (canTap) accent.copy(alpha = 0.90f) else TriviaTablePalette.BrassMid.copy(alpha = 0.22f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (canTap) {
                                Brush.verticalGradient(
                                    listOf(accent.copy(alpha = 0.20f), Color.Transparent)
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_trivia_lifeline_orb),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (compact) 16.dp else 18.dp)
                            .alpha(if (available) 1f else 0.45f)
                    )
                    Spacer(Modifier.width(if (compact) 2.dp else 4.dp))
                    Icon(
                        imageVector = icon,
                        contentDescription = lifeline.titleFa,
                        tint = if (available) accent else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                    )
                    Spacer(Modifier.width(if (compact) 3.dp else 5.dp))
                    Text(
                        text = tvBidiIsolate(lifeline.shortLabelFa),
                        style = tvTightTextStyle(
                            base = MaterialTheme.typography.labelMedium,
                            fontSize = if (compact) 11.sp else 12.5.sp,
                            lineHeight = if (compact) 14.sp else 16.sp,
                            tabularNums = true
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = TriviaTablePalette.IvoryCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * صفحه کلید برنجی-جواهری گزینه‌های چهارگانه با هدف لمسی حداقل ۴۸dp، نمادهای مناسب کوررنگی،
 * درخشش زمردی برای پاسخ درست و لرزش یاقوتی برای پاسخ اشتباه.
 */
@Composable
fun TriviaOptionButton(
    optionIndex: Int,
    text: String,
    isEliminated: Boolean,
    isSelected: Boolean,
    isRevealed: Boolean,
    isCorrectOption: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val palette = TRIVIA_OPTION_PALETTES[optionIndex.coerceIn(0, 3)]
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val speedMultiplier = LocalGameAnimationSpeed.current.durationMultiplier

    val isWrongSelection = isRevealed && isSelected && !isCorrectOption
    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(isWrongSelection) {
        if (isWrongSelection && animationsEnabled && !GamePacingConfig.instantForTests) {
            shakeAnim.snapTo(0f)
            val shakeMs = (360f * speedMultiplier).roundToInt().coerceAtLeast(180)
            shakeAnim.animateTo(1f, tween(durationMillis = shakeMs))
        }
    }
    val shakeOffsetPx = if (isWrongSelection && animationsEnabled && !GamePacingConfig.instantForTests && shakeAnim.value < 1f) {
        sin(shakeAnim.value * Math.PI * 5).toFloat() * 14f * (1f - shakeAnim.value)
    } else {
        0f
    }

    val targetTopColor = when {
        isRevealed && isCorrectOption -> TriviaTablePalette.EmeraldAccent
        isWrongSelection -> TriviaTablePalette.RubyAccent
        isRevealed && !isCorrectOption && !isSelected -> palette.topColor.copy(alpha = 0.42f)
        else -> palette.topColor
    }
    val targetLipColor = when {
        isRevealed && isCorrectOption -> TriviaTablePalette.EmeraldDeep
        isWrongSelection -> TriviaTablePalette.RubyDeep
        isRevealed && !isCorrectOption && !isSelected -> palette.bottomLipColor.copy(alpha = 0.42f)
        else -> palette.bottomLipColor
    }
    val colorMs = if (animationsEnabled && !GamePacingConfig.instantForTests) 200 else 0
    val animTop by animateColorAsState(targetTopColor, tween(colorMs), label = "opt_top")
    val animLip by animateColorAsState(targetLipColor, tween(colorMs), label = "opt_lip")

    val lipDepth = if (compact) 3.dp else 4.dp
    val faceHeight = if (compact) 45.dp else 52.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled && !isEliminated) lipDepth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = if (animationsEnabled && !GamePacingConfig.instantForTests) 60 else 0),
        label = "opt_press"
    )
    val shape = RoundedCornerShape(if (compact) 13.dp else 16.dp)
    val borderStroke = when {
        isRevealed && isCorrectOption -> BorderStroke(2.2.dp, Color(0xFFA7F3D0))
        isWrongSelection -> BorderStroke(2.2.dp, Color(0xFFFECACA))
        isSelected -> BorderStroke(2.dp, TriviaTablePalette.BrassBright)
        else -> BorderStroke(1.dp, TriviaTablePalette.BrassBright.copy(alpha = 0.34f))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .height(faceHeight + lipDepth)
            .alpha(if (isEliminated) 0.24f else 1f)
            .graphicsLayer { translationX = shakeOffsetPx }
            .clip(shape)
            .clickable(
                enabled = enabled && !isEliminated,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("trivia_option_$optionIndex")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(faceHeight)
                .align(Alignment.BottomCenter)
                .background(animLip, shape)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(faceHeight)
                .offset(y = pressOffset),
            shape = shape,
            color = animTop,
            border = borderStroke
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = if (compact) 7.dp else 12.dp, vertical = if (compact) 4.dp else 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(if (compact) 7.dp else 10.dp),
                        color = Color.Black.copy(alpha = 0.28f),
                        border = BorderStroke(0.75.dp, TriviaTablePalette.BrassBright.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (compact) 5.dp else 8.dp,
                                vertical = if (compact) 2.dp else 4.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
                        ) {
                            Text(
                                text = palette.shapeGlyph,
                                fontSize = if (compact) 9.sp else 11.sp,
                                color = TriviaTablePalette.BrassBright,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = palette.letterFa,
                                style = tvTightTextStyle(
                                    base = MaterialTheme.typography.labelMedium,
                                    fontSize = if (compact) 10.5.sp else 12.sp,
                                    lineHeight = if (compact) 12.sp else 15.sp
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        text = text,
                        style = tvTightTextStyle(
                            base = MaterialTheme.typography.bodyLarge,
                            fontSize = if (compact) 12.sp else 15.sp,
                            lineHeight = if (compact) 15.sp else 19.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isRevealed && isCorrectOption) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "صحیح",
                            tint = Color.White,
                            modifier = Modifier.size(if (compact) 16.dp else 22.dp)
                        )
                    } else if (isWrongSelection) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "غلط",
                            tint = Color.White,
                            modifier = Modifier.size(if (compact) 16.dp else 22.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * بنر نکته جالب پس از افشای پاسخ با دکمه ۴۸dp «سوال بعدی» / «نتایج نهایی».
 */
@Composable
fun TriviaFunFactBanner(
    funFact: String,
    isCorrect: Boolean?,
    pointsDelta: Int?,
    showNextButton: Boolean,
    nextButtonLabel: String,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val bgColor = when (isCorrect) {
        true -> TriviaTablePalette.CorrectMid.copy(alpha = 0.96f)
        false -> TriviaTablePalette.WrongMid.copy(alpha = 0.96f)
        null -> TriviaTablePalette.ObsidianPanel
    }
    val borderColor = when (isCorrect) {
        true -> TriviaTablePalette.EmeraldBright
        false -> TriviaTablePalette.RubyBright
        null -> TriviaTablePalette.BrassMid
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trivia_fun_fact_banner"),
        shape = RoundedCornerShape(if (compact) 13.dp else 16.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 8.dp else 12.dp,
                    vertical = if (compact) 5.dp else 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lightbulb,
                contentDescription = null,
                tint = TriviaTablePalette.BrassBright,
                modifier = Modifier.size(if (compact) 18.dp else 22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val headline = when {
                    isCorrect == true && (pointsDelta ?: 0) > 0 ->
                        "آفرین! ${tvBidiIsolate("+${PersianDigits.format(pointsDelta ?: 0)}")} امتیاز"
                    isCorrect == true -> "پاسخ درست!"
                    isCorrect == false -> "پاسخ نادرست"
                    else -> "نکته جالب"
                }
                Text(
                    text = headline,
                    style = tvTightTextStyle(
                        base = MaterialTheme.typography.labelMedium,
                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                        lineHeight = if (compact) 14.sp else 16.sp,
                        tabularNums = true
                    ),
                    fontWeight = FontWeight.Black,
                    color = TriviaTablePalette.BrassBright,
                    maxLines = 1
                )
                Text(
                    text = funFact,
                    style = tvTightTextStyle(
                        base = MaterialTheme.typography.bodySmall,
                        fontSize = if (compact) 10.5.sp else 12.sp,
                        lineHeight = if (compact) 14.sp else 16.sp
                    ),
                    color = TriviaTablePalette.IvoryCream.copy(alpha = 0.94f),
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showNextButton) {
                BeveledGameButton(
                    text = nextButtonLabel,
                    onClick = onNext,
                    topColor = Color(0xFFF59E0B),
                    bottomLipColor = Color(0xFFB45309),
                    lipDepth = if (compact) 3.dp else 4.dp,
                    contentPadding = PaddingValues(
                        horizontal = if (compact) 10.dp else 14.dp,
                        vertical = if (compact) 8.dp else 10.dp
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("trivia_next_round_btn")
                )
            }
        }
    }
}

/**
 * نمایشگر انتخاب موضوع با قابلیت چیدمان افقی (لندسکیپ بدون اسکرول) و فشرده (پرتره کوچک).
 */
@Composable
fun TriviaCategoryPickerView(
    pickerName: String,
    isMyTurnToPick: Boolean,
    categories: List<TriviaCategory>,
    onPickCategory: (TriviaCategory) -> Unit,
    modifier: Modifier = Modifier,
    horizontal: Boolean = false,
    compact: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 4.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = TriviaTablePalette.ObsidianPanel,
            border = BorderStroke(1.5.dp, tvBrassBorderBrush())
        ) {
            Text(
                text = if (isMyTurnToPick) {
                    "نوبت شماست! موضوع سوال بعدی را انتخاب کنید"
                } else {
                    "در حال انتظار برای انتخاب موضوع توسط $pickerName..."
                },
                style = tvTightTextStyle(
                    base = MaterialTheme.typography.titleMedium,
                    fontSize = if (compact) 13.5.sp else 16.sp,
                    lineHeight = if (compact) 19.sp else 22.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = TriviaTablePalette.BrassBright,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(
                    horizontal = if (compact) 12.dp else 18.dp,
                    vertical = if (compact) 8.dp else 12.dp
                )
            )
        }

        if (horizontal) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                categories.forEach { cat ->
                    val accent = Color(cat.accentColorHex)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 112.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = isMyTurnToPick) { onPickCategory(cat) }
                            .testTag("trivia_pick_cat_${cat.wireCode}"),
                        shape = RoundedCornerShape(18.dp),
                        color = accent.copy(alpha = if (isMyTurnToPick) 0.90f else 0.50f),
                        border = BorderStroke(1.8.dp, TriviaTablePalette.BrassBright.copy(alpha = 0.72f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = cat.emoji, fontSize = 30.sp)
                            Text(
                                text = cat.titleFa,
                                style = tvTightTextStyle(
                                    base = MaterialTheme.typography.titleSmall,
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isMyTurnToPick) "انتخاب" else "گزینه",
                                style = tvTightTextStyle(
                                    base = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                ),
                                color = TriviaTablePalette.IvoryCream.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
            ) {
                categories.forEach { cat ->
                    val accent = Color(cat.accentColorHex)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (compact) 62.dp else 76.dp)
                            .clip(RoundedCornerShape(if (compact) 16.dp else 20.dp))
                            .clickable(enabled = isMyTurnToPick) { onPickCategory(cat) }
                            .testTag("trivia_pick_cat_${cat.wireCode}"),
                        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
                        color = accent.copy(alpha = if (isMyTurnToPick) 0.90f else 0.50f),
                        border = BorderStroke(1.8.dp, TriviaTablePalette.BrassBright.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (compact) 14.dp else 20.dp, vertical = if (compact) 10.dp else 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
                        ) {
                            Text(text = cat.emoji, fontSize = if (compact) 26.sp else 32.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.titleFa,
                                    style = tvTightTextStyle(
                                        base = MaterialTheme.typography.titleMedium,
                                        fontSize = if (compact) 14.5.sp else 16.sp,
                                        lineHeight = if (compact) 18.sp else 21.sp
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isMyTurnToPick) "برای انتخاب لمس کنید" else "گزینه موضوعی",
                                    style = tvTightTextStyle(
                                        base = MaterialTheme.typography.labelSmall,
                                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                                        lineHeight = if (compact) 13.sp else 15.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            if (isMyTurnToPick) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(if (compact) 22.dp else 28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * سکوی قهرمانی پایان مسابقه با قاب چوب گردو و برنج دوبل، آمار `tnum` با ایزوله‌سازی BiDi،
 * چیدمان هوشمند دو ستونه در لندسکیپ یا صفحه‌های کوچک، و دکمه‌های کنار هم «دست دوباره» و «خروج».
 */
@Composable
fun TriviaVictoryPodium(
    standings: List<TriviaStanding>,
    onRematch: (() -> Unit)?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    landscape: Boolean = false
) {
    val winner = standings.firstOrNull()
    val useTwoColumns = (landscape && standings.size >= 2) || (compact && standings.size >= 3)

    Surface(
        modifier = modifier
            .widthIn(max = if (landscape) 700.dp else 540.dp)
            .fillMaxWidth()
            .padding(horizontal = if (compact) 2.dp else 8.dp),
        shape = RoundedCornerShape(if (compact) 18.dp else 24.dp),
        color = TriviaTablePalette.WalnutCard,
        border = BorderStroke(2.dp, tvBrassBorderBrush())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 10.dp else 16.dp,
                    vertical = if (compact) 10.dp else 16.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            if (landscape) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TriviaTrophyCrest(sizeDp = 42)
                    Text(
                        text = winner?.let { "قهرمان مسابقه: ${it.displayName}!" } ?: "پایان مسابقه!",
                        style = tvTightTextStyle(
                            base = MaterialTheme.typography.titleLarge,
                            fontSize = 19.sp,
                            lineHeight = 24.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = TriviaTablePalette.BrassBright,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("trivia_podium_title")
                    )
                }
            } else {
                TriviaTrophyCrest(sizeDp = if (compact) 42 else 62)
                Text(
                    text = winner?.let { "قهرمان مسابقه: ${it.displayName}!" } ?: "پایان مسابقه!",
                    style = tvTightTextStyle(
                        base = MaterialTheme.typography.headlineSmall,
                        fontSize = if (compact) 16.5.sp else 21.sp,
                        lineHeight = if (compact) 22.sp else 27.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = TriviaTablePalette.BrassBright,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("trivia_podium_title")
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
                color = TriviaTablePalette.ObsidianPanel,
                border = BorderStroke(1.2.dp, TriviaTablePalette.BrassMid.copy(alpha = 0.50f))
            ) {
                Column(
                    modifier = Modifier.padding(if (compact) 7.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
                ) {
                    if (useTwoColumns) {
                        standings.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
                            ) {
                                pair.forEach { s ->
                                    TriviaStandingRow(
                                        standing = s,
                                        compact = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        standings.forEach { s ->
                            TriviaStandingRow(
                                standing = s,
                                compact = compact,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
            ) {
                if (onRematch != null) {
                    BeveledGameButton(
                        text = "دست دوباره",
                        icon = Icons.Filled.Replay,
                        onClick = onRematch,
                        topColor = TriviaTablePalette.EmeraldAccent,
                        bottomLipColor = TriviaTablePalette.EmeraldDeep,
                        lipDepth = if (compact) 3.dp else 4.dp,
                        contentPadding = PaddingValues(
                            horizontal = if (compact) 10.dp else 16.dp,
                            vertical = if (compact) 10.dp else 12.dp
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("trivia_rematch_btn")
                    )
                }
                BeveledGameButton(
                    text = "خروج",
                    onClick = onExit,
                    topColor = Color(0xFF4B5563),
                    bottomLipColor = Color(0xFF1F2937),
                    lipDepth = if (compact) 3.dp else 4.dp,
                    contentPadding = PaddingValues(
                        horizontal = if (compact) 10.dp else 16.dp,
                        vertical = if (compact) 10.dp else 12.dp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("trivia_podium_exit_btn")
                )
            }
        }
    }
}

@Composable
private fun TriviaTrophyCrest(sizeDp: Int) {
    Surface(
        shape = CircleShape,
        color = TriviaTablePalette.BrassMid.copy(alpha = 0.22f),
        border = BorderStroke(1.8.dp, tvBrassBorderBrush()),
        modifier = Modifier.size(sizeDp.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(id = R.drawable.ic_trivia_spotlight_trophy),
                contentDescription = "قهرمان",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size((sizeDp * 0.78f).dp)
            )
        }
    }
}

@Composable
private fun TriviaStandingRow(
    standing: TriviaStanding,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val medal = when (standing.rank) {
        1 -> "🥇"
        2 -> "🥈"
        3 -> "🥉"
        else -> tvBidiIsolate("${PersianDigits.format(standing.rank)}.")
    }
    val isChampion = standing.rank == 1
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 10.dp else 14.dp),
        color = if (isChampion) {
            TriviaTablePalette.BrassMid.copy(alpha = 0.22f)
        } else {
            Color.White.copy(alpha = 0.05f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isChampion) {
                TriviaTablePalette.BrassBright
            } else {
                TriviaTablePalette.BrassMid.copy(alpha = 0.22f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 7.dp else 12.dp,
                    vertical = if (compact) 6.dp else 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 10.dp)
        ) {
            Text(text = medal, fontSize = if (compact) 16.sp else 20.sp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = standing.displayName,
                    style = tvTightTextStyle(
                        base = MaterialTheme.typography.bodyLarge,
                        fontSize = if (compact) 12.sp else 14.5.sp,
                        lineHeight = if (compact) 15.sp else 18.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = TriviaTablePalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (compact) {
                        "${tvBidiIsolate(PersianDigits.format(standing.correctCount))} درست • ${tvBidiIsolate("×${PersianDigits.format(standing.bestStreak)}")}"
                    } else {
                        "${tvBidiIsolate(PersianDigits.format(standing.correctCount))} پاسخ درست • بهترین زنجیره: ${tvBidiIsolate(PersianDigits.format(standing.bestStreak))}"
                    },
                    style = tvTightTextStyle(
                        base = MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 9.5.sp else 11.sp,
                        lineHeight = if (compact) 12.sp else 14.sp,
                        tabularNums = true
                    ),
                    color = TriviaTablePalette.TextMutedWarm,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (compact) {
                    tvBidiIsolate(PersianDigits.format(standing.score))
                } else {
                    "${tvBidiIsolate(PersianDigits.format(standing.score))} امتیاز"
                },
                style = tvTightTextStyle(
                    base = MaterialTheme.typography.titleSmall,
                    fontSize = if (compact) 12.5.sp else 14.sp,
                    lineHeight = if (compact) 15.sp else 18.sp,
                    tabularNums = true
                ),
                fontWeight = FontWeight.Black,
                color = TriviaTablePalette.BrassBright,
                maxLines = 1
            )
        }
    }
}
