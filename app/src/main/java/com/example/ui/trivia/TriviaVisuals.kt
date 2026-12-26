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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaLifeline
import com.example.game.trivia.TriviaPlayerState
import com.example.game.trivia.TriviaQuestion
import com.example.game.trivia.TriviaStanding
import com.example.game.trivia.TriviaVariant
import com.example.governance.PlayerId
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GamePacingConfig
import kotlin.math.sin

internal data class TriviaOptionPalette(
    val shapeGlyph: String,
    val letterFa: String,
    val topColor: Color,
    val bottomLipColor: Color
)

internal val TRIVIA_OPTION_PALETTES: List<TriviaOptionPalette> = listOf(
    TriviaOptionPalette("▲", "الف", Color(0xFFE11D48), Color(0xFF9F1239)), // Ruby
    TriviaOptionPalette("◆", "ب", Color(0xFF2563EB), Color(0xFF1E40AF)),   // Sapphire
    TriviaOptionPalette("●", "ج", Color(0xFFD97706), Color(0xFF92400E)),   // Golden Amber
    TriviaOptionPalette("■", "د", Color(0xFF059669), Color(0xFF065F46))    // Emerald
)

/**
 * پرتوهای نورانی طلایی استیج مسابقه تلویزیونی (الهام‌گرفته از «برنده باش»).
 */
@Composable
fun TriviaSpotlightOverlay(modifier: Modifier = Modifier) {
    val swayTransition = rememberInfiniteTransition(label = "trivia_spotlight_sway")
    val sway by swayTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trivia_sway_phase"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shift = sway * w * 0.08f

        val leftBeam = Path().apply {
            moveTo(w * 0.15f, 0f)
            lineTo(w * 0.42f + shift, h)
            lineTo(w * 0.02f + shift, h)
            close()
        }
        drawPath(
            path = leftBeam,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFBBF24).copy(alpha = 0.14f),
                    Color(0xFFFBBF24).copy(alpha = 0.01f)
                )
            )
        )
        val rightBeam = Path().apply {
            moveTo(w * 0.85f, 0f)
            lineTo(w * 0.98f - shift, h)
            lineTo(w * 0.58f - shift, h)
            close()
        }
        drawPath(
            path = rightBeam,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFDE68A).copy(alpha = 0.12f),
                    Color(0xFFFDE68A).copy(alpha = 0.01f)
                )
            )
        )
        // Subtle warm center radial halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF59E0B).copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.36f),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(w * 0.5f, h * 0.36f)
        )
    }
}

/**
 * نوار بالای مارکی استیج: شماره سوال، گونه بازی، بج امتیاز دوبرابر و دکمه خروج.
 */
@Composable
fun TriviaMarqueeHeader(
    currentQuestionNumber: Int,
    totalQuestions: Int,
    variant: TriviaVariant,
    isDoublePoints: Boolean,
    modeTagFa: String?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onExit,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.32f))
                .testTag("trivia_exit_btn")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "خروج",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.85f),
            border = BorderStroke(1.5.dp, Color(0xFFFBBF24))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "سوال ${PersianDigits.format(currentQuestionNumber)} از ${PersianDigits.format(totalQuestions)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFDE68A),
                    maxLines = 1
                )
                if (isDoublePoints) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFEF4444)
                    ) {
                        Text(
                            text = "۲× امتیاز!",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                } else if (!modeTagFa.isNullOrBlank()) {
                    Text(
                        text = "• $modeTagFa",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFF312E81).copy(alpha = 0.8f),
            border = BorderStroke(1.dp, Color(0xFF818CF8).copy(alpha = 0.5f))
        ) {
            Text(
                text = when (variant) {
                    TriviaVariant.CLASSIC_10 -> "کلاسیک"
                    TriviaVariant.SURVIVAL_3_LIVES -> "بقا"
                    TriviaVariant.SPEED_BLITZ -> "سرعتی"
                    TriviaVariant.CATEGORY_PICK -> "موضوعی"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE0E7FF),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                maxLines = 1
            )
        }
    }
}

/**
 * نوار فشرده امتیازها، قلب‌های بقا، شعله زنجیره (`🔥×۳`) و تیک ثبت پاسخ.
 */
@Composable
fun TriviaScoreboardStrip(
    players: List<TriviaPlayerState>,
    variant: TriviaVariant,
    highlightPlayerId: PlayerId?,
    answeredPlayerIds: Set<PlayerId>,
    showAnsweredBadges: Boolean,
    modifier: Modifier = Modifier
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
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        sorted.forEach { p ->
            val isHighlighted = p.playerId == highlightPlayerId
            val hasAnswered = p.playerId in answeredPlayerIds
            val borderColor = when {
                p.isEliminated -> Color(0xFF64748B).copy(alpha = 0.4f)
                isHighlighted -> Color(0xFFFBBF24)
                hasAnswered && showAnsweredBadges -> Color(0xFF10B981)
                else -> Color.White.copy(alpha = 0.16f)
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (p.isEliminated) 0.50f else 1f),
                shape = RoundedCornerShape(12.dp),
                color = if (isHighlighted) Color(0xFF1E1B4B).copy(alpha = 0.92f) else Color(0xFF0F172A).copy(alpha = 0.72f),
                border = BorderStroke(if (isHighlighted) 1.6.dp else 1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = p.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isHighlighted) Color(0xFFFDE68A) else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showAnsweredBadges && hasAnswered) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "پاسخ داد",
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = PersianDigits.format(p.score),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1
                        )
                        if (p.currentStreak >= 2) {
                            Text(
                                text = "🔥×${PersianDigits.format(p.currentStreak)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFB923C),
                                fontSize = 10.sp,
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
                                    modifier = Modifier.size(10.dp)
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
 * کارت سه‌بعدی براق سوال با انیمیشن `Card3DFlip` برای هر سوال جدید.
 */
@Composable
fun TriviaQuestionCard(
    question: TriviaQuestion,
    isFaceUp: Boolean,
    turnBannerFa: String?,
    modifier: Modifier = Modifier
) {
    val accent = Color(question.category.accentColorHex)
    val flipMs = if (GamePacingConfig.instantForTests) 0 else 380
    Card3DFlip(
        isFaceUp = isFaceUp,
        flipDurationMs = flipMs,
        modifier = modifier.fillMaxWidth(),
        backContent = {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1E1B4B),
                border = BorderStroke(2.dp, Color(0xFFFBBF24).copy(alpha = 0.8f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "؟",
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFDE68A)
                    )
                }
            }
        },
        frontContent = {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0F172A).copy(alpha = 0.90f),
                border = BorderStroke(2.dp, Brush.linearGradient(listOf(Color(0xFFFBBF24), accent, Color(0xFFFDE68A)))),
                shadowElevation = 10.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.22f),
                                    Color(0xFF0F172A).copy(alpha = 0.15f),
                                    Color(0xFF1E1B4B).copy(alpha = 0.35f)
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Category ribbon + Difficulty stars
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.85f))
                            ) {
                                Text(
                                    text = "${question.category.emoji} ${question.category.titleFa}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                                        tint = if (idx < question.difficulty.stars) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.22f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        // Optional hotseat turn banner
                        if (!turnBannerFa.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFFFBBF24).copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = turnBannerFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFDE68A),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                    maxLines = 1
                                )
                            }
                        }

                        // Question text
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = question.prompt,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    lineHeight = 27.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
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
 * نوار ۳ دکمه راهنمای کلاسیک مسابقه: `۵۰/۵۰`، `+۱۰ ثانیه`، `تعویض`.
 */
@Composable
fun TriviaLifelineDock(
    playerState: TriviaPlayerState?,
    enabled: Boolean,
    onUseLifeline: (TriviaLifeline) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                TriviaLifeline.EXTRA_TIME -> Color(0xFFFBBF24)
                TriviaLifeline.SKIP_SWAP -> Color(0xFFA78BFA)
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .alpha(if (available) 1f else 0.36f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = canTap) { onUseLifeline(lifeline) }
                    .testTag("trivia_lifeline_${lifeline.wireCode}"),
                shape = RoundedCornerShape(12.dp),
                color = if (canTap) accent.copy(alpha = 0.22f) else Color(0xFF0F172A).copy(alpha = 0.55f),
                border = BorderStroke(1.3.dp, if (canTap) accent else Color.White.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = lifeline.titleFa,
                        tint = if (available) accent else Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = lifeline.shortLabelFa,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * دکمه گزینه‌های چهارگانه با ظاهر آرکید سه‌بعدی (`BeveledGameButton` style):
 * یاقوتی `▲ الف`، یاقوت کبود `◆ ب`، کهربایی `● ج`، زمردی `■ د`
 * با انیمیشن محو برای ۵۰/۵۰، درخشش سبز برای پاسخ درست و لرزش قرمز برای پاسخ غلط!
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
    modifier: Modifier = Modifier
) {
    val palette = TRIVIA_OPTION_PALETTES[optionIndex.coerceIn(0, 3)]
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isWrongSelection = isRevealed && isSelected && !isCorrectOption
    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(isWrongSelection) {
        if (isWrongSelection && !GamePacingConfig.instantForTests) {
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(1f, tween(durationMillis = 380))
        }
    }
    val shakeOffsetPx = if (isWrongSelection && shakeAnim.value < 1f) {
        sin(shakeAnim.value * Math.PI * 5).toFloat() * 14f * (1f - shakeAnim.value)
    } else {
        0f
    }

    val targetTopColor = when {
        isRevealed && isCorrectOption -> Color(0xFF10B981)
        isWrongSelection -> Color(0xFFDC2626)
        isRevealed && !isCorrectOption && !isSelected -> palette.topColor.copy(alpha = 0.45f)
        else -> palette.topColor
    }
    val targetLipColor = when {
        isRevealed && isCorrectOption -> Color(0xFF047857)
        isWrongSelection -> Color(0xFF991B1B)
        isRevealed && !isCorrectOption && !isSelected -> palette.bottomLipColor.copy(alpha = 0.45f)
        else -> palette.bottomLipColor
    }
    val animTop by animateColorAsState(targetTopColor, tween(220), label = "opt_top")
    val animLip by animateColorAsState(targetLipColor, tween(220), label = "opt_lip")

    val lipDepth = 4.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled && !isEliminated) lipDepth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 60),
        label = "opt_press"
    )
    val shape = RoundedCornerShape(16.dp)
    val borderStroke = when {
        isRevealed && isCorrectOption -> BorderStroke(2.2.dp, Color(0xFFA7F3D0))
        isWrongSelection -> BorderStroke(2.2.dp, Color(0xFFFECACA))
        isSelected -> BorderStroke(2.dp, Color(0xFFFDE68A))
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp + lipDepth)
            .alpha(if (isEliminated) 0.24f else 1f)
            .graphicsLayer {
                translationX = shakeOffsetPx
            }
            .clip(shape)
            .clickable(
                enabled = enabled && !isEliminated,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("trivia_option_$optionIndex")
    ) {
        // 3D Bottom Lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .align(Alignment.BottomCenter)
                .background(animLip, shape)
        )
        // Glossy Face
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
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
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.24f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = palette.shapeGlyph,
                                fontSize = 11.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = palette.letterFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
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
                            modifier = Modifier.size(22.dp)
                        )
                    } else if (isWrongSelection) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "غلط",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * بنر کوتاه «آیا می‌دانستید؟» پس از اعلام جواب صحیح.
 */
@Composable
fun TriviaFunFactBanner(
    funFact: String,
    isCorrect: Boolean?,
    pointsDelta: Int?,
    showNextButton: Boolean,
    nextButtonLabel: String,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when (isCorrect) {
        true -> Color(0xFF064E3B).copy(alpha = 0.94f)
        false -> Color(0xFF7F1D1D).copy(alpha = 0.94f)
        null -> Color(0xFF1E1B4B).copy(alpha = 0.94f)
    }
    val borderColor = when (isCorrect) {
        true -> Color(0xFF34D399)
        false -> Color(0xFFFCA5A5)
        null -> Color(0xFFFBBF24)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trivia_fun_fact_banner"),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lightbulb,
                contentDescription = null,
                tint = Color(0xFFFDE68A),
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val headline = when {
                    isCorrect == true && (pointsDelta ?: 0) > 0 ->
                        "آفرین! +${PersianDigits.format(pointsDelta ?: 0)} امتیاز"
                    isCorrect == true -> "پاسخ درست!"
                    isCorrect == false -> "پاسخ نادرست"
                    else -> "نکته جالب"
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFDE68A),
                    maxLines = 1
                )
                Text(
                    text = funFact,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showNextButton) {
                BeveledGameButton(
                    text = nextButtonLabel,
                    onClick = onNext,
                    topColor = Color(0xFFF59E0B),
                    bottomLipColor = Color(0xFFB45309),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("trivia_next_round_btn")
                )
            }
        }
    }
}

/**
 * صفحه انتخاب موضوع ۳ کارتی برای گونه «انتخاب موضوعی» (`CATEGORY_PICK`).
 */
@Composable
fun TriviaCategoryPickerView(
    pickerName: String,
    isMyTurnToPick: Boolean,
    categories: List<TriviaCategory>,
    onPickCategory: (TriviaCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.85f),
            border = BorderStroke(1.5.dp, Color(0xFFFBBF24))
        ) {
            Text(
                text = if (isMyTurnToPick) {
                    "نوبت شماست! موضوع سوال بعدی را انتخاب کنید"
                } else {
                    "در حال انتظار برای انتخاب موضوع توسط $pickerName..."
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFDE68A),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            categories.forEach { cat ->
                val accent = Color(cat.accentColorHex)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(enabled = isMyTurnToPick) { onPickCategory(cat) }
                        .testTag("trivia_pick_cat_${cat.wireCode}"),
                    shape = RoundedCornerShape(20.dp),
                    color = accent.copy(alpha = if (isMyTurnToPick) 0.90f else 0.50f),
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.55f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(text = cat.emoji, fontSize = 32.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (isMyTurnToPick) "برای انتخاب لمس کنید" else "گزینه موضوعی",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        if (isMyTurnToPick) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * سکوی قهرمانی پایان مسابقه با رده‌بندی نهایی، نشان مدال‌ها و دکمه‌های بازگشت/شروع مجدد.
 */
@Composable
fun TriviaVictoryPodium(
    standings: List<TriviaStanding>,
    onRematch: (() -> Unit)?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winner = standings.firstOrNull()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFFF59E0B).copy(alpha = 0.25f),
            border = BorderStroke(2.dp, Color(0xFFFBBF24)),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "قهرمان",
                    tint = Color(0xFFFDE68A),
                    modifier = Modifier.size(42.dp)
                )
            }
        }
        Text(
            text = winner?.let { "قهرمان مسابقه: ${it.displayName}!" } ?: "پایان مسابقه!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            color = Color(0xFFFDE68A),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("trivia_podium_title")
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.88f),
            border = BorderStroke(1.5.dp, Color(0xFFFBBF24).copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                standings.forEach { s ->
                    val medal = when (s.rank) {
                        1 -> "🥇"
                        2 -> "🥈"
                        3 -> "🥉"
                        else -> "${PersianDigits.format(s.rank)}."
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (s.rank == 1) Color(0xFFF59E0B).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, if (s.rank == 1) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.12f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = medal, fontSize = 20.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${PersianDigits.format(s.correctCount)} پاسخ درست • بهترین زنجیره: ${PersianDigits.format(s.bestStreak)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "${PersianDigits.format(s.score)} امتیاز",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFDE68A),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onRematch != null) {
                BeveledGameButton(
                    text = "مسابقه دوباره",
                    icon = Icons.Filled.Replay,
                    onClick = onRematch,
                    topColor = Color(0xFF10B981),
                    bottomLipColor = Color(0xFF047857),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trivia_rematch_btn")
                )
            }
            BeveledGameButton(
                text = "بازگشت",
                onClick = onExit,
                topColor = Color(0xFF475569),
                bottomLipColor = Color(0xFF1E293B),
                modifier = Modifier
                    .weight(1f)
                    .testTag("trivia_podium_exit_btn")
            )
        }
    }
}
