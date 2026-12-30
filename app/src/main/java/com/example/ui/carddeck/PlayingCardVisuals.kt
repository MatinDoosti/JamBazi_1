package com.example.ui.carddeck

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.domain.model.CardBackStyle
import com.example.domain.model.GlobalCardBackTheme
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.CardSelectionGold
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBackIndigo
import com.example.ui.theme.PlayingCardBackIndigoInner
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardGoldHighlight
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardRedSuit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * نمایش کارت استاندارد ۵۲ برگی با گرافیک اصیل کلاسیک CC0 (چاپ واضح `A, 2..10, J, Q, K`)
 * همیشه با چیدمان چپ‌به‌راست (`LayoutDirection.Ltr`) برای حفظ گوشه بالا-چپ و گوشه پایین-راست کارت،
 * گوشه‌های ظریف (`6.dp`)، حاشیه نازک تیره (`1.dp`) و بدون شفافیت مزاحم.
 */
@Composable
fun StandardPlayingCardFace(
    card: StandardPlayingCard,
    modifier: Modifier = Modifier,
    isPlayable: Boolean = false,
    isDimmed: Boolean = false,
    isSelected: Boolean = false,
    specialTagFa: String? = null,
    highlightTint: Color? = null,
    cardWidth: Dp = 76.dp,
    cardHeight: Dp = 112.dp,
    onClick: (() -> Unit)? = null
) {
    // NEVER wash/tint the card face with yellow or gold; keep played/highlighted faces crisp pure white
    // so every pip and rank stays 100% readable. Highlight strictly via border & soft outer rim halo.
    val cardSurfaceColor = if (isDimmed) Color(0xFFC5BEB2) else Color.White
    val targetLift = when {
        isSelected -> (-14).dp
        highlightTint != null -> (-5).dp
        isPlayable -> (-3).dp
        else -> 0.dp
    }
    val liftOffset by animateDpAsState(
        targetValue = targetLift,
        animationSpec = spring(),
        label = "playingCardLift"
    )
    val tableVisualPrefs = LocalJamBaziTableVisualPrefs.current
    val largeCardMode = tableVisualPrefs.largeCardMode
    val effectiveGlowColor: Color? = when {
        highlightTint != null -> highlightTint
        isSelected -> CardSelectionGold
        else -> null
    }
    val borderStroke = when {
        isSelected -> BorderStroke(if (largeCardMode) 2.8.dp else 2.2.dp, highlightTint ?: CardSelectionGold)
        highlightTint != null -> BorderStroke(if (largeCardMode) 2.4.dp else 2.dp, highlightTint)
        isPlayable -> BorderStroke(if (largeCardMode) 2.dp else 1.5.dp, PlayingCardGoldHighlight.copy(alpha = if (largeCardMode) 0.95f else 0.85f))
        isDimmed -> BorderStroke(1.dp, Color(0xFF9C9589))
        else -> BorderStroke(if (largeCardMode) 1.5.dp else 1.dp, if (largeCardMode) Color(0xFF202020) else Color(0xFF3E3E3E))
    }

    val context = LocalContext.current
    val cardDrawableRes = remember(card.suit, card.rank) {
        PlayingCardAssetCatalog.faceDrawableRes(card)
    }
    val hasValidAsset = remember(context, cardDrawableRes) {
        runCatching { context.resources.getResourceName(cardDrawableRes) }.isSuccess
    }
    val isMiniCard = cardWidth <= 44.dp || cardHeight <= 62.dp
    val cardShape = RoundedCornerShape(6.dp)
    // Apply multiply filter ONLY when dimming an unplayable card; never tint highlighted/last-played cards.
    val cardColorFilter = if (isDimmed) {
        ColorFilter.tint(cardSurfaceColor, BlendMode.Multiply)
    } else {
        null
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val innerContent: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cardSurfaceColor)
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 1.4.dp,
                                color = CardSelectionEmerald.copy(alpha = 0.9f),
                                shape = cardShape
                            )
                        } else Modifier
                    )
            ) {
                if (hasValidAsset) {
                    Image(
                        painter = painterResource(id = cardDrawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        colorFilter = cardColorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(1.5.dp)
                    )
                } else {
                    val ink = if (card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
                    Text(
                        text = "${card.rank.faceBadge}${card.suit.symbol}\uFE0E",
                        fontSize = if (isMiniCard) 10.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // برچسب ویژه پایین-مرکز تا هیچ‌وقت با عدد/خال گوشه کارت (مثل 10♣) یا کارت همسایه تداخل نکند
                if (specialTagFa != null && !isMiniCard) {
                    val suitColor = if (card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = if (isDimmed) Color(0xE0CFC8B9) else Color(0xF0F6EFE2),
                        border = BorderStroke(0.7.dp, suitColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                    ) {
                        Text(
                            text = specialTagFa,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = suitColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }

        val cardModifier = modifier
            .offset(y = liftOffset)
            .size(width = cardWidth, height = cardHeight)
            .then(
                if (effectiveGlowColor != null) {
                    Modifier.drawBehind {
                        val spreadOuter = 5.dp.toPx()
                        drawRoundRect(
                            color = effectiveGlowColor.copy(alpha = 0.24f),
                            topLeft = Offset(-spreadOuter, -spreadOuter),
                            size = Size(size.width + spreadOuter * 2f, size.height + spreadOuter * 2f),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                        val spreadInner = 2.5.dp.toPx()
                        drawRoundRect(
                            color = effectiveGlowColor.copy(alpha = 0.42f),
                            topLeft = Offset(-spreadInner, -spreadInner),
                            size = Size(size.width + spreadInner * 2f, size.height + spreadInner * 2f),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                } else Modifier
            )
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(card.displayTitleFa())
                    if (isSelected) append(" انتخاب‌شده")
                    else if (isPlayable) append(" قابل بازی")
                }
            }

        if (onClick != null) {
            Surface(
                onClick = onClick,
                shape = cardShape,
                color = cardSurfaceColor,
                border = borderStroke,
                shadowElevation = 0.dp,
                modifier = cardModifier
            ) {
                innerContent()
            }
        } else {
            Surface(
                shape = cardShape,
                color = cardSurfaceColor,
                border = borderStroke,
                shadowElevation = 0.dp,
                modifier = cardModifier
            ) {
                innerContent()
            }
        }
    }
}

/**
 * الگوی پشت کارت (برای طرح کلاسیک قرمز از گرافیک CC0 واقعی و برای ۳ طرح دیگر از بوم برداری استفاده می‌کند).
 */
@Composable
fun CardBackPatternCanvas(
    style: CardBackStyle,
    isDimmed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (style == CardBackStyle.PERSIAN_ROYAL_EMERALD) {
        val royalBackRes = PlayingCardAssetCatalog.persianRoyalBackDrawableRes
        val hasRoyalBackAsset = remember(context, royalBackRes) {
            runCatching { context.resources.getResourceName(royalBackRes) }.isSuccess
        }
        if (hasRoyalBackAsset) {
            Image(
                painter = painterResource(id = royalBackRes),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                colorFilter = if (isDimmed) ColorFilter.tint(Color(0xFFA09890), BlendMode.Multiply) else null,
                modifier = modifier.fillMaxSize()
            )
            return
        }
    }
    if (style == CardBackStyle.CLASSIC_RED) {
        val redBackRes = PlayingCardAssetCatalog.classicRedBackDrawableRes
        val hasClassicRedAsset = remember(context, redBackRes) {
            runCatching { context.resources.getResourceName(redBackRes) }.isSuccess
        }
        if (hasClassicRedAsset) {
            Image(
                painter = painterResource(id = redBackRes),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                colorFilter = if (isDimmed) ColorFilter.tint(Color(0xFFA09890), BlendMode.Multiply) else null,
                modifier = modifier.fillMaxSize()
            )
            return
        }
    }

    val (bg, line, accent) = when (style) {
        CardBackStyle.CLASSIC_RED -> Triple(
            if (isDimmed) Color(0xFF7D2E2E) else Color(0xFFB71C1C),
            Color(0xFFFDF7EC),
            Color(0xFFFFD580)
        )
        CardBackStyle.PERSIAN_ROYAL_EMERALD -> Triple(
            if (isDimmed) Color(0xFF10382B) else Color(0xFF0E5A43),
            Color(0xFFE9C46A),
            Color(0xFF1E7B5B)
        )
        CardBackStyle.NAVY_SHAMSEH -> Triple(
            if (isDimmed) Color(0xFF1C2436) else PlayingCardBackIndigo,
            if (isDimmed) Color(0xFFB59A5B) else PlayingCardBackGoldTrim,
            PlayingCardBackIndigoInner
        )
        CardBackStyle.PERSIAN_TURQUOISE -> Triple(
            if (isDimmed) Color(0xFF1F5456) else Color(0xFF0E7C7B),
            Color(0xFFF6F1DE),
            Color(0xFF194B50)
        )
        CardBackStyle.ROYAL_GOLD -> Triple(
            if (isDimmed) Color(0xFF2B261E) else Color(0xFF211C14),
            Color(0xFFE0B44A),
            Color(0xFF7A5618)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas
        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        drawRoundRect(color = bg, cornerRadius = corner)

        val pad = 2.5.dp.toPx()
        drawRoundRect(
            color = line.copy(alpha = 0.8f),
            topLeft = Offset(pad, pad),
            size = Size((w - pad * 2).coerceAtLeast(1f), (h - pad * 2).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        val cx = w * 0.5f
        val cy = h * 0.5f
        when (style) {
            CardBackStyle.CLASSIC_RED -> {
                val step = 6.dp.toPx().coerceAtLeast(5f)
                var d = -h
                while (d < w + h) {
                    drawLine(
                        color = line.copy(alpha = 0.28f),
                        start = Offset(d, pad),
                        end = Offset(d + h, h - pad),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    drawLine(
                        color = line.copy(alpha = 0.28f),
                        start = Offset(d + h, pad),
                        end = Offset(d, h - pad),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    d += step
                }
                val r = minOf(w, h) * 0.22f
                drawCircle(color = accent.copy(alpha = 0.9f), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.2.dp.toPx()))
                drawCircle(color = line.copy(alpha = 0.85f), radius = r * 0.45f, center = Offset(cx, cy))
            }
            CardBackStyle.PERSIAN_ROYAL_EMERALD -> {
                val innerPad = 4.5.dp.toPx()
                drawRoundRect(
                    color = accent.copy(alpha = 0.72f),
                    topLeft = Offset(innerPad, innerPad),
                    size = Size((w - innerPad * 2).coerceAtLeast(1f), (h - innerPad * 2).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                val r = minOf(w, h) * 0.28f
                val diamond = Path().apply {
                    moveTo(cx, cy - r * 1.15f)
                    lineTo(cx + r * 0.85f, cy)
                    lineTo(cx, cy + r * 1.15f)
                    lineTo(cx - r * 0.85f, cy)
                    close()
                }
                drawPath(diamond, line.copy(alpha = 0.92f), style = Stroke(width = 1.2.dp.toPx()))
                drawCircle(color = line, radius = r * 0.42f, center = Offset(cx, cy))
            }
            CardBackStyle.NAVY_SHAMSEH -> {
                val r = minOf(w, h) * 0.28f
                drawCircle(color = accent, radius = r, center = Offset(cx, cy))
                for (i in 0 until 8) {
                    val ang = i * (PI / 4.0)
                    val ex = cx + (cos(ang) * r).toFloat()
                    val ey = cy + (sin(ang) * r).toFloat()
                    drawLine(color = line.copy(alpha = 0.85f), start = Offset(cx, cy), end = Offset(ex, ey), strokeWidth = 1.1.dp.toPx())
                }
                drawCircle(color = line, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.2.dp.toPx()))
            }
            CardBackStyle.PERSIAN_TURQUOISE -> {
                val r = minOf(w, h) * 0.28f
                drawCircle(color = accent.copy(alpha = 0.7f), radius = r, center = Offset(cx, cy))
                val diamond = Path().apply {
                    moveTo(cx, cy - r * 1.1f)
                    lineTo(cx + r * 0.9f, cy)
                    lineTo(cx, cy + r * 1.1f)
                    lineTo(cx - r * 0.9f, cy)
                    close()
                }
                drawPath(diamond, line.copy(alpha = 0.9f), style = Stroke(width = 1.2.dp.toPx()))
                drawCircle(color = line.copy(alpha = 0.85f), radius = r * 0.36f, center = Offset(cx, cy))
            }
            CardBackStyle.ROYAL_GOLD -> {
                val innerPad = 5.dp.toPx()
                drawRoundRect(
                    color = accent.copy(alpha = 0.55f),
                    topLeft = Offset(innerPad, innerPad),
                    size = Size((w - innerPad * 2).coerceAtLeast(1f), (h - innerPad * 2).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                val r = minOf(w, h) * 0.22f
                drawCircle(color = line, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.4.dp.toPx()))
            }
        }
    }
}

/**
 * پشت کارت با حاشیه سفید ظریف و لبه تیره کلاسیک (چپ‌به‌راست).
 */
@Composable
fun StandardPlayingCardBack(
    modifier: Modifier = Modifier,
    cardWidth: Dp = 74.dp,
    cardHeight: Dp = 108.dp,
    remainingCount: Int? = null,
    badgeText: String? = null,
    isDimmed: Boolean = false,
    backStyle: CardBackStyle = LocalCardBackStyle.current,
    onClick: (() -> Unit)? = null
) {
    val cardBackTheme = LocalJamBaziTableVisualPrefs.current.cardBackTheme
    val labelTextColor = PlayingCardIvoryFace
    val pillScrim = Color(0xCC111827)
    val cardShape = RoundedCornerShape(6.dp)
    val hairlineRim = when (cardBackTheme) {
        GlobalCardBackTheme.CLASSIC_PERSIAN -> BorderStroke(1.dp, Color(0xFF3E3E3E))
        GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> BorderStroke(1.4.dp, Color(0xFFD9B25F))
        GlobalCardBackTheme.ROYAL_GOLD -> BorderStroke(1.6.dp, Color(0xFFE0B44A))
        GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> BorderStroke(1.4.dp, Color(0xFF6DA4FF))
        GlobalCardBackTheme.CRIMSON_VELVET -> BorderStroke(1.4.dp, Color(0xFFB3384F))
    }
    val outerFrameTint = when (cardBackTheme) {
        GlobalCardBackTheme.CLASSIC_PERSIAN -> Color.White
        GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> Color(0xFFF3F7EE)
        GlobalCardBackTheme.ROYAL_GOLD -> Color(0xFFFFF3D4)
        GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> Color(0xFFE6EEFF)
        GlobalCardBackTheme.CRIMSON_VELVET -> Color(0xFFFDECEF)
    }
    val effectiveBackStyle = when {
        backStyle != CardBackStyle.CLASSIC_RED -> backStyle
        cardBackTheme == GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> CardBackStyle.PERSIAN_ROYAL_EMERALD
        cardBackTheme == GlobalCardBackTheme.ROYAL_GOLD -> CardBackStyle.ROYAL_GOLD
        cardBackTheme == GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> CardBackStyle.NAVY_SHAMSEH
        cardBackTheme == GlobalCardBackTheme.CRIMSON_VELVET -> CardBackStyle.PERSIAN_TURQUOISE
        else -> backStyle
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val content: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(outerFrameTint)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(4.dp))
                ) {
                    CardBackPatternCanvas(style = effectiveBackStyle, isDimmed = isDimmed)
                    if (badgeText != null || remainingCount != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(pillScrim)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                if (badgeText != null) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = labelTextColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                if (remainingCount != null) {
                                    Text(
                                        text = "${PersianDigits.format(remainingCount)} برگ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFD580),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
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
                shape = cardShape,
                color = Color.White,
                border = hairlineRim,
                shadowElevation = 0.dp,
                modifier = backModifier
            ) {
                content()
            }
        } else {
            Surface(
                shape = cardShape,
                color = Color.White,
                border = hairlineRim,
                shadowElevation = 0.dp,
                modifier = backModifier
            ) {
                content()
            }
        }
    }
}

/**
 * نشانگر کوچک خال فعال برای میز بازی (هماهنگ با تم روز و شب).
 */
@Composable
fun PlayingSuitChipBadge(
    suit: PlayingSuit,
    modifier: Modifier = Modifier,
    prefixFa: String = "خال فعال"
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val suitColor = if (suit.isRed) {
        if (isDark) Color(0xFFFF7B72) else PlayingCardRedSuit
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, suitColor.copy(alpha = 0.55f)),
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .testTag("playing_suit_badge_${suit.wireCode}")
    ) {
        Text(
            text = "$prefixFa: ${suit.titleFa} ${suit.symbol}\uFE0E",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = suitColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
