package com.example.ui.carddeck

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBackIndigo
import com.example.ui.theme.PlayingCardBackIndigoInner
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardGoldHighlight
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardIvoryRim
import com.example.ui.theme.PlayingCardRedSuit

/**
 * نمایش لمسی و خوانای روی کارت استاندارد ۵۲ برگی (مشترک برای «هفت خبیث» و «چهاربرگ»).
 */
@Composable
fun StandardPlayingCardFace(
    card: StandardPlayingCard,
    modifier: Modifier = Modifier,
    isPlayable: Boolean = false,
    isDimmed: Boolean = false,
    isSelected: Boolean = false,
    specialTagFa: String? = null,
    cardWidth: Dp = 76.dp,
    cardHeight: Dp = 112.dp,
    onClick: (() -> Unit)? = null
) {
    val suitColor = if (card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
    val liftOffset = if (isPlayable || isSelected) (-8).dp else 0.dp
    val cardAlpha = if (isDimmed) 0.54f else 1f
    val borderStroke = when {
        isSelected || isPlayable -> BorderStroke(2.5.dp, PlayingCardGoldHighlight)
        else -> BorderStroke(1.5.dp, PlayingCardIvoryRim)
    }

    val rankLabel = card.rank.faceBadge
    val cornerFontSize = if (rankLabel.length >= 2) 11.sp else 13.sp
    val centerSuitSize = when (card.rank) {
        PlayingRank.ACE, PlayingRank.JACK, PlayingRank.QUEEN, PlayingRank.KING -> 26.sp
        else -> 28.sp
    }

    val innerContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PlayingCardIvoryFace)
                .padding(5.dp)
        ) {
            // شاخص گوشه بالا
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = rankLabel,
                    fontSize = cornerFontSize,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = suitColor,
                    maxLines = 1
                )
                Text(
                    text = card.suit.symbol,
                    fontSize = 11.sp,
                    lineHeight = 11.sp,
                    color = suitColor
                )
            }

            // برچسب کارت ویژه (مانند «خبیث» یا «تغییر خال» در صورت نیاز)
            if (specialTagFa != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = suitColor.copy(alpha = 0.12f),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = specialTagFa,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = suitColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            // نماد و رتبه مرکزی کارت
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = card.suit.symbol,
                    fontSize = centerSuitSize,
                    lineHeight = centerSuitSize,
                    color = suitColor,
                    textAlign = TextAlign.Center
                )
                if (card.rank in setOf(PlayingRank.ACE, PlayingRank.JACK, PlayingRank.QUEEN, PlayingRank.KING)) {
                    Text(
                        text = card.rank.titleFa,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = suitColor,
                        maxLines = 1
                    )
                }
            }

            // شاخص گوشه پایین
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                Text(
                    text = card.suit.symbol,
                    fontSize = 11.sp,
                    lineHeight = 11.sp,
                    color = suitColor
                )
                Text(
                    text = rankLabel,
                    fontSize = cornerFontSize,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = suitColor,
                    maxLines = 1
                )
            }
        }
    }

    val a11yDesc = card.displayTitleFa()
    val cardModifier = modifier
        .size(width = cardWidth, height = cardHeight)
        .offset(y = liftOffset)
        .alpha(cardAlpha)
        .semantics(mergeDescendants = true) {
            contentDescription = a11yDesc
        }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = PlayingCardIvoryFace,
            border = borderStroke,
            shadowElevation = if (isPlayable || isSelected) 8.dp else 3.dp,
            modifier = cardModifier
        ) {
            innerContent()
        }
    } else {
        ElevatedCard(
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isPlayable) 6.dp else 3.dp),
            modifier = cardModifier.border(borderStroke, RoundedCornerShape(14.dp))
        ) {
            innerContent()
        }
    }
}

/**
 * پشت کارت با قاب لاجوردی و حاشیه زعفرانی برای دسته کشیدن و دست حریفان.
 */
@Composable
fun StandardPlayingCardBack(
    modifier: Modifier = Modifier,
    cardWidth: Dp = 74.dp,
    cardHeight: Dp = 108.dp,
    remainingCount: Int? = null,
    badgeText: String? = null,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PlayingCardBackIndigo)
                .padding(5.dp)
                .border(
                    width = 1.5.dp,
                    color = PlayingCardBackGoldTrim.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayingCardBackIndigoInner, RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("♠", color = PlayingCardBackGoldTrim, fontSize = 11.sp)
                        Text("♥", color = PlayingCardBackGoldTrim, fontSize = 11.sp)
                    }
                    Text(
                        text = badgeText ?: "جمع‌بازی",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PlayingCardBackGoldTrim,
                        maxLines = 1
                    )
                    if (remainingCount != null) {
                        Text(
                            text = "${PersianDigits.format(remainingCount)} برگ",
                            style = MaterialTheme.typography.labelSmall,
                            color = PlayingCardIvoryFace,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    val backModifier = modifier
        .size(width = cardWidth, height = cardHeight)
        .semantics(mergeDescendants = true) {
            contentDescription = if (remainingCount != null) {
                "دسته کشیدن با ${PersianDigits.format(remainingCount)} برگ"
            } else {
                "پشت کارت"
            }
        }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = PlayingCardBackIndigo,
            border = BorderStroke(1.5.dp, PlayingCardBackGoldTrim),
            shadowElevation = 5.dp,
            modifier = backModifier
        ) {
            content()
        }
    } else {
        ElevatedCard(
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
            modifier = backModifier.border(
                BorderStroke(1.5.dp, PlayingCardBackGoldTrim),
                RoundedCornerShape(14.dp)
            )
        ) {
            content()
        }
    }
}

/**
 * نشانگر کوچک خال فعال برای میز بازی.
 */
@Composable
fun PlayingSuitChipBadge(
    suit: PlayingSuit,
    modifier: Modifier = Modifier,
    prefixFa: String = "خال فعال"
) {
    val suitColor = if (suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
    Surface(
        shape = RoundedCornerShape(50),
        color = PlayingCardIvoryFace,
        border = BorderStroke(1.5.dp, suitColor.copy(alpha = 0.6f)),
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .testTag("playing_suit_badge_${suit.wireCode}")
    ) {
        Text(
            text = "$prefixFa: ${suit.titleFa} ${suit.symbol}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = suitColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
