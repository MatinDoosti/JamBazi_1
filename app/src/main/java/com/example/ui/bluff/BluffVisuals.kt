package com.example.ui.bluff

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bluff.BluffMatchState
import com.example.game.bluff.BluffRevealOutcome
import com.example.game.bluff.BluffRulesEngine
import com.example.game.bluff.BluffSpeechBubble
import com.example.game.bluff.BluffSpeechKind
import com.example.game.carddeck.PlayingRank
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight
import kotlinx.coroutines.delay

/**
 * حباب گفتگوی انیمیشنی بالای/کنار صندلی بازیکنان (مثلاً: «۳ تا آس گذاشتم!» یا «پاس دادم»).
 */
@Composable
fun BluffSpeechBubbleChip(
    bubble: BluffSpeechBubble,
    modifier: Modifier = Modifier
) {
    val bgColor = when (bubble.kind) {
        BluffSpeechKind.CLAIM -> Color(0xF2123B2D)
        BluffSpeechKind.PASS -> Color(0xE8334155)
        BluffSpeechKind.CALL_BLUFF -> Color(0xF5B91C1C)
        BluffSpeechKind.CAUGHT_BLUFF -> Color(0xF5991B1B)
        BluffSpeechKind.TRUTH_PROVEN -> Color(0xF5047857)
        BluffSpeechKind.BURN_PILE -> Color(0xF2B45309)
        BluffSpeechKind.WON -> Color(0xF5CA8A04)
    }
    val rimColor = when (bubble.kind) {
        BluffSpeechKind.CLAIM -> Color(0xB8F5D076)
        BluffSpeechKind.CALL_BLUFF, BluffSpeechKind.CAUGHT_BLUFF -> Color(0xFFFCA5A5)
        BluffSpeechKind.TRUTH_PROVEN -> Color(0xFF6EE7B7)
        BluffSpeechKind.WON -> Color(0xFFFEF08A)
        else -> Color(0x88FFFFFF)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, rimColor),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Text(
            text = bubble.textFa,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
        )
    }
}

/**
 * دسته کارت‌های رو‌به‌پایین وسط میز با چرخش نامنظم طبیعی + نشانگر طلایی ادعای فعلی.
 */
@Composable
fun BluffCenterPileArena(
    state: BluffMatchState,
    modifier: Modifier = Modifier
) {
    val cardBackStyle = LocalCardBackStyle.current
    val pileCount = state.centerPileCount
    val visibleCards = pileCount.coerceIn(0, 7)
    val claimedRank = state.lastBatchClaimedRank
    val lastCount = state.lastBatchCount
    val requiredRank = state.requiredSequenceRank

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // نشانگر مدال ادعای فعلی / رتبه اجباری صعودی
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xE80A1D17),
            border = BorderStroke(1.6.dp, SaffronGold.copy(alpha = 0.85f)),
            shadowElevation = 6.dp,
            modifier = Modifier.testTag("bluff_claim_medallion")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                when {
                    claimedRank != null && lastCount > 0 -> {
                        Text(
                            text = "ادعای فعلی: ${BluffRulesEngine.formatClaimFa(lastCount, claimedRank)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SaffronGoldLight,
                            maxLines = 1
                        )
                        val accusedName = state.lastBatchPlayerId?.let { state.displayNameOf(it) }
                        Text(
                            text = if (accusedName != null) {
                                "$accusedName • ${BluffRulesEngine.formatClaimEn(lastCount, claimedRank)}"
                            } else {
                                BluffRulesEngine.formatClaimEn(lastCount, claimedRank)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color(0xFFD6EADF),
                            maxLines = 1
                        )
                    }
                    state.config.variant.isAscending && requiredRank != null -> {
                        Text(
                            text = "رتبه اجباری: ${requiredRank.titleFa} (${requiredRank.faceBadge})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SaffronGoldLight,
                            maxLines = 1
                        )
                    }
                    else -> {
                        Text(
                            text = "دور تازه — انتخاب رتبه آزاد",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE7F5EE),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // پشته کارت‌های رو‌به‌پایین نامنظم وسط میز
        Box(
            modifier = Modifier.size(width = 166.dp, height = 120.dp),
            contentAlignment = Alignment.Center
        ) {
            // هاله نرم روی مخمل زیر پشته کارت
            Box(
                modifier = Modifier
                    .size(width = 152.dp, height = 106.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.2.dp, SaffronGold.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                    .background(Color(0x2804120D))
            )

            if (visibleCards == 0) {
                Text(
                    text = "میز خالی است",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0x99F6E8C6),
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                // افست‌ها و زاویه‌های قطعی تا روی هر رندر چشمک نزند
                val jitterAngles = listOf(-14f, 9f, -6f, 12f, -10f, 5f, -3f)
                val jitterX = listOf(-12f, 10f, -6f, 8f, -4f, 3f, 0f)
                val jitterY = listOf(5f, -4f, 3f, -2f, 2f, -1f, 0f)
                for (i in 0 until visibleCards) {
                    StandardPlayingCardBack(
                        cardWidth = 64.dp,
                        cardHeight = 92.dp,
                        backStyle = cardBackStyle,
                        modifier = Modifier
                            .offset(x = jitterX[i].dp, y = jitterY[i].dp)
                            .graphicsLayer { rotationZ = jitterAngles[i] }
                            .zIndex(i.toFloat())
                    )
                }

                // نشان تعداد کل کارت‌های پشته وسط
                Surface(
                    shape = CircleShape,
                    color = Color(0xF08C1D2C),
                    border = BorderStroke(1.5.dp, SaffronGoldLight),
                    shadowElevation = 5.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-6).dp, y = 2.dp)
                        .zIndex(20f)
                        .testTag("bluff_pile_count_badge")
                ) {
                    Text(
                        text = "${PersianDigits.format(pileCount)} برگ",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // در گونه صعودی و هنگام داشتن ادعای فعال، نمایش رتبه بعدی
        if (state.config.variant.isAscending && requiredRank != null && claimedRank != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xB8081C16),
                border = BorderStroke(1.dp, Color(0x66F5D076))
            ) {
                Text(
                    text = "نوبت بعدی: ${requiredRank.titleFa} (${requiredRank.faceBadge})",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFE599),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * نمایش دراماتیک رو شدن آخرین دسته هنگام اعلام «بلوف!» با چرخش سه‌بعدی پله‌ای (`Card3DFlip` 520ms).
 * - کارت‌های منطبق: قاب سبز زمردی
 * - کارت‌های بلوف (نامنطبق): قاب قرمز درخشان تپنده
 */
@Composable
fun BluffRevealOverlay(
    outcome: BluffRevealOutcome,
    challengerName: String,
    accusedName: String,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soundEnabled = LocalJamBaziFeedback.current?.soundEnabled != false
    val backStyle = LocalCardBackStyle.current
    val flippedFlags = remember(outcome) {
        mutableStateListOf<Boolean>().apply {
            repeat(outcome.revealedCards.size) { add(GamePacingConfig.instantForTests) }
        }
    }
    val pulseTransition = rememberInfiniteTransition(label = "bluffRevealPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bluffCardPulse"
    )

    LaunchedEffect(outcome) {
        if (GamePacingConfig.instantForTests) return@LaunchedEffect
        for (idx in outcome.revealedCards.indices) {
            delay(220L)
            if (idx < flippedFlags.size) {
                flippedFlags[idx] = true
                GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, enabled = soundEnabled)
            }
        }
    }

    val bannerBg = if (outcome.wasBluff) {
        Brush.horizontalGradient(listOf(Color(0xFF7F1D1D), Color(0xFFDC2626), Color(0xFF7F1D1D)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF064E3B)))
    }
    val bannerTitleFa = if (outcome.wasBluff) "بلوفش لو رفت! 😱" else "راست گفته بود! 😅"
    val bannerSubFa = if (outcome.wasBluff) {
        "$accusedName کل ${PersianDigits.format(outcome.pickedUpCount)} کارت را برمی‌دارد!"
    } else {
        "$challengerName کل ${PersianDigits.format(outcome.pickedUpCount)} کارت را برمی‌دارد!"
    }
    val bannerEn = if (outcome.wasBluff) {
        "Bluff caught! $accusedName picks up ${outcome.pickedUpCount} cards"
    } else {
        "Honest play! $challengerName picks up ${outcome.pickedUpCount} cards"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xC9040C09))
            .clickable(onClick = onContinueClick)
            .testTag("bluff_reveal_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF50F211B),
            border = BorderStroke(2.dp, if (outcome.wasBluff) Color(0xFFEF4444) else Color(0xFF10B981)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(horizontal = 18.dp)
                .widthIn(max = 380.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // تیتر اصلی دراماتیک
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(bannerBg)
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = bannerTitleFa,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "ادعا: ${BluffRulesEngine.formatClaimFa(outcome.revealedCards.size, outcome.claimedRank)} توسط $accusedName",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFFF3CC),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // کارت‌های رو‌شده با چرخش سه‌بعدی پله‌ای
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        outcome.revealedCards.forEachIndexed { idx, card ->
                            val isFaceUp = flippedFlags.getOrElse(idx) { false }
                            val isTruth = outcome.isCardTruthful(card)
                            val highlight = if (isTruth) Color(0xFF10B981) else Color(0xFFEF4444)
                            Card3DFlip(
                                isFaceUp = isFaceUp,
                                flipDurationMs = 520,
                                modifier = Modifier.graphicsLayer {
                                    if (isFaceUp && !isTruth) {
                                        scaleX = pulseScale
                                        scaleY = pulseScale
                                    }
                                },
                                backContent = {
                                    StandardPlayingCardBack(
                                        cardWidth = 62.dp,
                                        cardHeight = 90.dp,
                                        backStyle = backStyle
                                    )
                                },
                                frontContent = {
                                    StandardPlayingCardFace(
                                        card = card,
                                        cardWidth = 62.dp,
                                        cardHeight = 90.dp,
                                        highlightTint = highlight,
                                        specialTagFa = if (isTruth) "✓" else "بلوف!"
                                    )
                                }
                            )
                        }
                    }
                }

                Text(
                    text = bannerSubFa,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF3F8F5),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = bannerEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9AC2B3),
                    textAlign = TextAlign.Center
                )

                BeveledGameButton(
                    text = "ادامه بازی",
                    onClick = onContinueClick,
                    topColor = if (outcome.wasBluff) Color(0xFFDC2626) else Color(0xFF10B981),
                    bottomLipColor = if (outcome.wasBluff) Color(0xFF991B1B) else Color(0xFF047857),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bluff_reveal_continue_btn")
                )
            }
        }
    }
}

/**
 * نوار فشرده انتخاب رتبه (آس تا شاه) هنگام شروع دور جدید در کلاسیک ایرانی / سریع ۳۲ کارتی.
 */
@Composable
fun BluffRankSelectorStrip(
    availableRanks: List<PlayingRank>,
    selectedRank: PlayingRank,
    onSelectRank: (PlayingRank) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "رتبه ادعای دور جدید را انتخاب کنید:",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color(0xFFFFE599),
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
        ) {
            availableRanks.forEach { rank ->
                val isSelected = rank == selectedRank
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (isSelected) SaffronGold else Color(0xCC0D231C),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.8.dp,
                        color = if (isSelected) Color.White else Color(0x66F5D076)
                    ),
                    modifier = Modifier
                        .clickable { onSelectRank(rank) }
                        .testTag("bluff_rank_${rank.wireCode}")
                ) {
                    Text(
                        text = rank.faceBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) Color(0xFF1F1605) else Color(0xFFF6ECD1),
                        modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BluffAlertPulseWrapper(
    isPulsing: Boolean,
    content: @Composable (Modifier) -> Unit
) {
    if (!isPulsing) {
        content(Modifier)
        return
    }
    val inf = rememberInfiniteTransition(label = "bluffBtnPulse")
    val scale by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 620, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bluffBtnScale"
    )
    content(Modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    })
}
