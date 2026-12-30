package com.example.ui.uno

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.height
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.util.PersianDigits
import com.example.domain.model.GlobalCardBackTheme
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoWildDrawFourChallengeState
import com.example.governance.PlayerId
import com.example.governance.RoomParticipant
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.CardSelectionGold
import com.example.ui.theme.UnoBlueDeep
import com.example.ui.theme.UnoBlueTintDark
import com.example.ui.theme.UnoBlueTintLight
import com.example.ui.theme.UnoBlueVivid
import com.example.ui.theme.UnoCardIvoryRim
import com.example.ui.theme.UnoCardOnColor
import com.example.ui.theme.UnoFlipDarkArenaBack
import com.example.ui.theme.UnoGreenDeep
import com.example.ui.theme.UnoGreenTintDark
import com.example.ui.theme.UnoGreenTintLight
import com.example.ui.theme.UnoGreenVivid
import com.example.ui.theme.UnoObsidianBack
import com.example.ui.theme.UnoObsidianCard
import com.example.ui.theme.UnoOrangeDeep
import com.example.ui.theme.UnoOrangeTintDark
import com.example.ui.theme.UnoOrangeTintLight
import com.example.ui.theme.UnoOrangeVivid
import com.example.ui.theme.UnoPenaltyCrimson
import com.example.ui.theme.UnoPinkDeep
import com.example.ui.theme.UnoPinkTintDark
import com.example.ui.theme.UnoPinkTintLight
import com.example.ui.theme.UnoPinkVivid
import com.example.ui.theme.UnoPurpleDeep
import com.example.ui.theme.UnoPurpleTintDark
import com.example.ui.theme.UnoPurpleTintLight
import com.example.ui.theme.UnoPurpleVivid
import com.example.ui.theme.UnoRedDeep
import com.example.ui.theme.UnoRedTintDark
import com.example.ui.theme.UnoRedTintLight
import com.example.ui.theme.UnoRedVivid
import com.example.ui.theme.UnoTealDeep
import com.example.ui.theme.UnoTealTintDark
import com.example.ui.theme.UnoTealTintLight
import com.example.ui.theme.UnoTealVivid
import com.example.ui.theme.UnoYellowDeep
import com.example.ui.theme.UnoYellowInk
import com.example.ui.theme.UnoYellowTintDark
import com.example.ui.theme.UnoYellowTintLight
import com.example.ui.theme.UnoYellowVivid

internal data class UnoVisualStyle(
    val fill: Color,
    val deepBorder: Color,
    val onFill: Color,
    val softTint: Color
)

@Composable
internal fun unoColorStyle(color: UnoCardColor?): UnoVisualStyle {
    val isDark = LocalJamBaziIsDarkTheme.current
    return remember(color, isDark) {
        when (color) {
            UnoCardColor.RED -> UnoVisualStyle(
                fill = UnoRedVivid,
                deepBorder = UnoRedDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoRedTintDark else UnoRedTintLight
            )
            UnoCardColor.BLUE -> UnoVisualStyle(
                fill = UnoBlueVivid,
                deepBorder = UnoBlueDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoBlueTintDark else UnoBlueTintLight
            )
            UnoCardColor.YELLOW -> UnoVisualStyle(
                fill = UnoYellowVivid,
                deepBorder = UnoYellowDeep,
                onFill = UnoYellowInk,
                softTint = if (isDark) UnoYellowTintDark else UnoYellowTintLight
            )
            UnoCardColor.GREEN -> UnoVisualStyle(
                fill = UnoGreenVivid,
                deepBorder = UnoGreenDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoGreenTintDark else UnoGreenTintLight
            )
            UnoCardColor.PINK -> UnoVisualStyle(
                fill = UnoPinkVivid,
                deepBorder = UnoPinkDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoPinkTintDark else UnoPinkTintLight
            )
            UnoCardColor.TEAL -> UnoVisualStyle(
                fill = UnoTealVivid,
                deepBorder = UnoTealDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoTealTintDark else UnoTealTintLight
            )
            UnoCardColor.ORANGE -> UnoVisualStyle(
                fill = UnoOrangeVivid,
                deepBorder = UnoOrangeDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoOrangeTintDark else UnoOrangeTintLight
            )
            UnoCardColor.PURPLE -> UnoVisualStyle(
                fill = UnoPurpleVivid,
                deepBorder = UnoPurpleDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoPurpleTintDark else UnoPurpleTintLight
            )
            UnoCardColor.WILD, null -> UnoVisualStyle(
                fill = UnoObsidianCard,
                deepBorder = UnoObsidianBack,
                onFill = UnoCardOnColor,
                softTint = UnoObsidianCard.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
internal fun MattelUnoCardFace(
    card: UnoCard,
    isPlayable: Boolean = false,
    isSelected: Boolean = false,
    isDimmed: Boolean = false,
    cardWidth: Dp = 78.dp,
    cardHeight: Dp = 114.dp,
    oppositeSideCard: UnoCard? = null,
    isDarkFlipSide: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val style = unoColorStyle(card.color)
    // حفظ رنگ‌های اصیل و زنده Mattel؛ کم‌نورکردن فقط با پوشش نیمه‌شفاف تیره ملایم روی کارت انجام می‌شود
    val cardFill = style.fill
    val cardOnFill = style.onFill
    val outerWhiteFrame = when {
        isDarkFlipSide -> Color(0xFFE4E8F0)
        else -> Color.White
    }
    val cornerRadius = if (cardHeight < 76.dp) 6.dp else 9.dp
    val innerCornerRadius = if (cardHeight < 76.dp) 4.dp else 6.dp
    val whiteMargin = if (cardWidth < 54.dp) 2.5.dp else 3.5.dp
    val ovalFillColor = when {
        card.value.isWild -> UnoObsidianBack
        isDarkFlipSide -> Color(0xFF141824)
        else -> Color.White
    }
    val centerInkColor = when {
        card.value.isWild -> cardOnFill
        isDarkFlipSide -> cardFill
        card.color == UnoCardColor.YELLOW -> UnoYellowDeep
        else -> cardFill
    }
    val ovalRimColor = when {
        card.value.isWild -> Color.White
        isDarkFlipSide -> cardFill
        else -> style.deepBorder
    }

    val targetLift = when {
        isSelected -> (-14).dp
        isPlayable -> (-5).dp
        else -> 0.dp
    }
    val liftOffset by animateDpAsState(
        targetValue = targetLift,
        animationSpec = spring(),
        label = "unoCardLift"
    )
    val outerBorder = when {
        isSelected -> BorderStroke(2.5.dp, CardSelectionGold)
        isPlayable -> BorderStroke(1.8.dp, Color(0xFFFDF8E7))
        isDimmed -> BorderStroke(1.dp, Color(0x99343946))
        else -> BorderStroke(1.dp, Color(0xFF23262E))
    }

    val badgeText = card.value.shortBadge
    val largeCardMode = LocalJamBaziTableVisualPrefs.current.largeCardMode
    val compactScale = (cardHeight.value / 114f).coerceIn(0.56f, 1.15f) * if (largeCardMode) 1.10f else 1.0f
    val centerFontSize = (
        when {
            badgeText.length >= 4 -> 13f
            badgeText.length == 3 -> 15.5f
            badgeText.length == 2 -> 20f
            else -> 29f
        } * compactScale
    ).coerceAtLeast(10f).sp
    val cornerFontSize = ((if (badgeText.length >= 3) 9.5f else if (badgeText.length == 2) 11f else 12.5f) * compactScale).coerceAtLeast(7.5f).sp
    val a11yDescription = card.displayTitleFa()

    val useCanvasGlyph = hasUnoCanvasGlyph(card.value)
    val needsSixNineUnderline = card.value == UnoCardValue.SIX || card.value == UnoCardValue.NINE
    val cornerShadow = Shadow(
        color = if (card.color == UnoCardColor.YELLOW && !isDarkFlipSide) {
            Color.Black.copy(alpha = 0.28f)
        } else {
            Color.Black.copy(alpha = 0.55f)
        },
        offset = Offset(0.9f, 1.1f),
        blurRadius = 1.8f
    )
    val centerShadow = Shadow(
        color = Color.Black.copy(alpha = 0.34f),
        offset = Offset(1.5f, 2.2f),
        blurRadius = 2.8f
    )

    val cardContent: @Composable () -> Unit = {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(outerWhiteFrame)
                    .padding(whiteMargin)
                    .clip(RoundedCornerShape(innerCornerRadius))
            ) {
                // لایه پس‌زمینه گرادیانی + درخشش لمینت + بیضی کج کلاسیک روی Canvas
                UnoCardLayeredBackdropCanvas(
                    cardFill = cardFill,
                    deepBorder = style.deepBorder,
                    ovalFill = ovalFillColor,
                    ovalRim = ovalRimColor,
                    isWild = card.value.isWild,
                    isDarkFlipSide = isDarkFlipSide || card.color.isDarkColor,
                    isDimmed = isDimmed,
                    modifier = Modifier.fillMaxSize()
                )

                // نشانگر گوشه بالا-چپ (صاف در حالت LTR، بدون برش +۴ / +۲)
                Text(
                    text = badgeText,
                    style = TextStyle(
                        fontSize = cornerFontSize,
                        lineHeight = cornerFontSize,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        color = cardOnFill,
                        shadow = cornerShadow
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 3.5.dp, top = 2.5.dp, end = 2.dp)
                )

                // نشان تیک واضح در صورت انتخاب کارت
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = CardSelectionEmerald,
                        border = BorderStroke(1.5.dp, Color.White),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .align(if (oppositeSideCard != null) Alignment.BottomStart else Alignment.TopEnd)
                            .padding(3.dp)
                            .size(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "انتخاب‌شده",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }

                // پیش‌نمایش سمت مقابل کارت در حالت فلیپ
                if (oppositeSideCard != null) {
                    val oppStyle = unoColorStyle(oppositeSideCard.color)
                    val oppFill = oppStyle.fill
                    val oppOnFill = oppStyle.onFill
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = oppFill,
                        border = BorderStroke(1.dp, outerWhiteFrame),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 3.dp, end = 3.dp)
                    ) {
                        Text(
                            text = oppositeSideCard.value.shortBadge,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = oppOnFill,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }

                // نماد برداری یا عدد کلاسیک در مرکز بیضی
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    if (useCanvasGlyph) {
                        UnoCardCenterVectorGlyph(
                            value = card.value,
                            inkColor = centerInkColor,
                            cardColor = card.color,
                            isDarkFlipSide = isDarkFlipSide || card.color.isDarkColor,
                            isDimmed = isDimmed,
                            modifier = Modifier.size(
                                width = cardWidth * 0.66f,
                                height = cardHeight * 0.46f
                            )
                        )
                        // برچسب کوتاه زیر/روی گلیف برای کارت‌های کشیدنی و ویژه (+۲، +۴، +۶، +۱۰ و...)
                        val overlayTag = when (card.value) {
                            UnoCardValue.DRAW_ONE,
                            UnoCardValue.DRAW_TWO,
                            UnoCardValue.DRAW_FOUR,
                            UnoCardValue.DRAW_FIVE,
                            UnoCardValue.WILD_DRAW_TWO,
                            UnoCardValue.WILD_DRAW_FOUR,
                            UnoCardValue.WILD_DRAW_SIX,
                            UnoCardValue.WILD_DRAW_TEN,
                            UnoCardValue.WILD_REVERSE_DRAW_FOUR,
                            UnoCardValue.WILD_TARGETED_DRAW_TWO,
                            UnoCardValue.WILD_DRAW_COLOR,
                            UnoCardValue.WILD_COLOR_ROULETTE -> badgeText
                            else -> null
                        }
                        if (overlayTag != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (card.value.isWild) Color(0xDD11151F)
                                        else Color.White.copy(alpha = 0.88f)
                                    )
                                    .border(
                                        width = 0.9.dp,
                                        color = if (card.value.isWild) Color.White.copy(alpha = 0.85f) else style.deepBorder,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = overlayTag,
                                    style = TextStyle(
                                        fontSize = ((if (overlayTag.length >= 3) 10.5f else 12.5f) * compactScale).coerceAtLeast(8.5f).sp,
                                        lineHeight = ((if (overlayTag.length >= 3) 11.5f else 13.5f) * compactScale).coerceAtLeast(9.5f).sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (card.value.isWild) Color.White else centerInkColor
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (card.value.isWild) {
                                        Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isDimmed) Color(0xCC282B36) else Color(0xE614161D))
                                            .border(1.1.dp, Color.White, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    } else {
                                        Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = badgeText,
                                    style = TextStyle(
                                        fontSize = if (card.value.isWild) {
                                            (centerFontSize.value * 0.86f).coerceAtLeast(10f).sp
                                        } else {
                                            (centerFontSize.value * 1.18f).coerceAtLeast(12f).sp
                                        },
                                        lineHeight = (centerFontSize.value * 1.18f).coerceAtLeast(12f).sp,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = if (card.value.isWild) FontStyle.Normal else FontStyle.Italic,
                                        color = centerInkColor,
                                        textAlign = TextAlign.Center,
                                        shadow = centerShadow
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (needsSixNineUnderline) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .width(cardWidth * 0.24f)
                                            .height(if (cardHeight < 80.dp) 1.8.dp else 2.6.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(centerInkColor)
                                    )
                                }
                            }
                        }
                    }

                    if (card.value.isActionOrWild && cardHeight >= 96.dp && !card.value.isWild) {
                        Text(
                            text = card.value.titleFa,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 7.5.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = centerInkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .offset(y = cardHeight * 0.22f)
                        )
                    }
                }

                // نشانگر گوشه پایین-راست (معکوس ۱۸۰ درجه مشابه کارت واقعی اونو)
                Text(
                    text = badgeText,
                    style = TextStyle(
                        fontSize = cornerFontSize,
                        lineHeight = cornerFontSize,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        color = cardOnFill,
                        shadow = cornerShadow
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 3.5.dp, bottom = 2.5.dp, start = 2.dp)
                        .rotate(180f)
                )

                // پوشش نیمه‌شفاف بسیار ملایم فقط برای کارت‌های غیرقابل‌بازی (بدون تغییر ته رنگ اصلی کارت)
                if (isDimmed) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x450B1020))
                    )
                }
            }
        }
    }

    val glowActive = (isPlayable || isSelected) && !isDimmed
    val glowColor = if (isSelected) CardSelectionGold else UnoPalette.BrassBright
    val scaleBoost = if (isSelected) 1.03f else 1f
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(cornerRadius),
            color = outerWhiteFrame,
            border = outerBorder,
            shadowElevation = 0.dp,
            modifier = modifier
                .semantics { contentDescription = a11yDescription }
                .offset(y = liftOffset)
                .graphicsLayer {
                    scaleX = scaleBoost
                    scaleY = scaleBoost
                }
                .arenaPlayableGlow(
                    active = glowActive,
                    cornerRadius = cornerRadius,
                    glowColor = glowColor
                )
                .size(width = cardWidth, height = cardHeight)
        ) {
            cardContent()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = outerWhiteFrame,
            border = outerBorder,
            shadowElevation = 0.dp,
            modifier = modifier
                .semantics { contentDescription = a11yDescription }
                .arenaPlayableGlow(
                    active = glowActive,
                    cornerRadius = cornerRadius,
                    glowColor = glowColor
                )
                .size(width = cardWidth, height = cardHeight)
        ) {
            cardContent()
        }
    }
}

@Composable
internal fun MattelUnoCardBack(
    remainingSlots: Int,
    pendingDrawCount: Int,
    pendingSkipPassActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 96.dp,
    cardHeight: Dp = 136.dp,
    isDarkFlipSide: Boolean = false
) {
    val globalBackTheme = LocalJamBaziTableVisualPrefs.current.cardBackTheme
    val outerWhiteFrame = when {
        isDarkFlipSide -> Color(0xFFDDE2EC)
        globalBackTheme == GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> Color(0xFFF3F7EE)
        globalBackTheme == GlobalCardBackTheme.ROYAL_GOLD -> Color(0xFFFFF3D4)
        globalBackTheme == GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> Color(0xFFE6EEFF)
        globalBackTheme == GlobalCardBackTheme.CRIMSON_VELVET -> Color(0xFFFDECEF)
        else -> Color.White
    }
    val backBg = when {
        isDarkFlipSide -> UnoFlipDarkArenaBack
        globalBackTheme == GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> Color(0xFF0A3125)
        globalBackTheme == GlobalCardBackTheme.ROYAL_GOLD -> Color(0xFF1D1810)
        globalBackTheme == GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> Color(0xFF0E1730)
        globalBackTheme == GlobalCardBackTheme.CRIMSON_VELVET -> Color(0xFF2B0B17)
        else -> Color(0xFF14161D)
    }
    val ovalBg = when {
        isDarkFlipSide -> UnoPurpleVivid
        globalBackTheme == GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> Color(0xFF0E5A43)
        globalBackTheme == GlobalCardBackTheme.ROYAL_GOLD -> Color(0xFF8C6214)
        globalBackTheme == GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> Color(0xFF1E3E7A)
        globalBackTheme == GlobalCardBackTheme.CRIMSON_VELVET -> Color(0xFF8F162E)
        else -> UnoRedVivid
    }
    val ovalBorder = when {
        isDarkFlipSide -> UnoTealVivid
        globalBackTheme == GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> Color(0xFFE9C46A)
        globalBackTheme == GlobalCardBackTheme.ROYAL_GOLD -> Color(0xFFFFD873)
        globalBackTheme == GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> Color(0xFF8EB8FF)
        globalBackTheme == GlobalCardBackTheme.CRIMSON_VELVET -> Color(0xFFE6B767)
        else -> UnoYellowVivid
    }
    val cornerRadius = if (cardHeight < 76.dp) 6.dp else 8.dp
    val innerCornerRadius = if (cardHeight < 76.dp) 4.dp else 6.dp
    val whiteMargin = if (cardWidth < 60.dp) 2.dp else 3.dp
    val stackLayers = when {
        remainingSlots >= 12 -> 2
        remainingSlots >= 3 -> 1
        else -> 0
    }
    Box(modifier = Modifier.size(width = cardWidth + (stackLayers * 3).dp, height = cardHeight + (stackLayers * 3).dp)) {
        // لایه‌های پشت‌سرهم دسته کارت برای حس واقعی پشته فیزیکی
        for (layer in stackLayers downTo 1) {
            Surface(
                shape = RoundedCornerShape(cornerRadius),
                color = outerWhiteFrame.copy(alpha = if (layer == 2) 0.78f else 0.90f),
                border = BorderStroke(0.8.dp, Color(0xFF282B36)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(width = cardWidth, height = cardHeight)
                    .offset(x = (layer * 3).dp, y = (layer * 2.5f).dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(whiteMargin)
                        .clip(RoundedCornerShape(innerCornerRadius))
                        .background(backBg.copy(alpha = if (layer == 2) 0.78f else 0.88f))
                )
            }
        }

        val useArenaBackArt = globalBackTheme == GlobalCardBackTheme.CLASSIC_PERSIAN && !isDarkFlipSide

        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(cornerRadius),
            color = outerWhiteFrame,
            border = BorderStroke(
                width = if (enabled) 1.6.dp else 1.dp,
                color = if (enabled) ovalBorder else Color(0xFF282B36)
            ),
            shadowElevation = 0.dp,
            modifier = modifier
                .arenaPlayableGlow(
                    active = enabled && (pendingDrawCount > 0 || pendingSkipPassActive),
                    cornerRadius = cornerRadius,
                    glowColor = UnoPalette.PenaltyRed
                )
                .size(width = cardWidth, height = cardHeight)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(outerWhiteFrame)
                        .padding(if (useArenaBackArt) 1.5.dp else whiteMargin)
                        .clip(RoundedCornerShape(innerCornerRadius))
                ) {
                    if (useArenaBackArt) {
                        Image(
                            painter = painterResource(id = R.drawable.card_back_uno_arena),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        UnoCardBackCanvas(
                            backBg = backBg,
                            ovalBg = ovalBg,
                            ovalBorder = ovalBorder,
                            isDarkFlipSide = isDarkFlipSide,
                            modifier = Modifier.fillMaxSize()
                        )

                        Text(
                            text = if (isDarkFlipSide) "FLIP" else "UNO",
                            style = TextStyle(
                                fontSize = if (cardHeight < 104.dp) 13.sp else 18.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                                color = if (isDarkFlipSide) UnoCardOnColor else UnoYellowVivid,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    offset = Offset(1.5f, 1.8f),
                                    blurRadius = 2.4f
                                )
                            ),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(y = (-cardHeight * 0.02f))
                                .rotate(-22f)
                        )
                    }

                    if (pendingDrawCount <= 0 && pendingSkipPassActive) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = UnoYellowVivid,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                        ) {
                            Text(
                                text = "پرش ⊘",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = UnoYellowInk,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (useArenaBackArt) UnoPalette.ObsidianPlaque.copy(alpha = 0.86f) else Color.Transparent,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 3.dp)
                        ) {
                            Text(
                                text = if (pendingDrawCount > 0 || pendingSkipPassActive) {
                                    "پذیرش جریمه"
                                } else {
                                    "${PersianDigits.format(remainingSlots)} کارت"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = if (cardHeight < 96.dp) 8.sp else 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = UnoCardIvoryRim,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        if (pendingDrawCount > 0) {
            Surface(
                shape = CircleShape,
                color = UnoPenaltyCrimson,
                border = BorderStroke(1.5.dp, UnoPalette.BrassBright),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .testTag("uno_pending_penalty_badge")
            ) {
                Text(
                    text = unoBidiIsolate("+${PersianDigits.format(pendingDrawCount)}"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = UnoCardOnColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
internal fun UnoWildQuadrantsMiniBadge(
    isDarkSide: Boolean = false,
    isMuted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val raw1 = if (isDarkSide) UnoPinkVivid else UnoRedVivid
    val raw2 = if (isDarkSide) UnoTealVivid else UnoBlueVivid
    val raw3 = if (isDarkSide) UnoOrangeVivid else UnoYellowVivid
    val raw4 = if (isDarkSide) UnoPurpleVivid else UnoGreenVivid
    val c1 = if (isMuted) lerp(raw1, UnoObsidianBack, 0.65f) else raw1
    val c2 = if (isMuted) lerp(raw2, UnoObsidianBack, 0.65f) else raw2
    val c3 = if (isMuted) lerp(raw3, UnoObsidianBack, 0.65f) else raw3
    val c4 = if (isMuted) lerp(raw4, UnoObsidianBack, 0.65f) else raw4
    Column(modifier = modifier) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f).fillMaxSize().background(c1))
            Box(modifier = Modifier.weight(1f).fillMaxSize().background(c2))
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f).fillMaxSize().background(c3))
            Box(modifier = Modifier.weight(1f).fillMaxSize().background(c4))
        }
    }
}

@Composable
internal fun UnoWildColorPickerCard(
    title: String,
    subtitle: String,
    colors: List<UnoCardColor> = UnoCardColor.PLAYABLE_COLORS,
    compact: Boolean = false,
    landscape: Boolean = false,
    onSelectColor: (UnoCardColor) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val hubSpin = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (!animationsEnabled || GamePacingConfig.instantForTests) {
            hubSpin.snapTo(360f)
        } else {
            hubSpin.snapTo(0f)
            hubSpin.animateTo(
                targetValue = 360f,
                animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing)
            )
        }
    }

    val wheelSize = when {
        landscape -> 154.dp
        compact -> 174.dp
        else -> 212.dp
    }
    val hubSize = when {
        landscape -> 36.dp
        compact -> 42.dp
        else -> 48.dp
    }
    val cardWidthMax = when {
        landscape -> 292.dp
        compact -> 278.dp
        else -> 328.dp
    }
    val fourColors = remember(colors) {
        if (colors.size >= 4) colors.take(4) else UnoCardColor.PLAYABLE_COLORS
    }

    Surface(
        shape = RoundedCornerShape(if (compact || landscape) 22.dp else 26.dp),
        color = UnoPalette.WalnutCard,
        border = BorderStroke(width = 1.8.dp, brush = unoBrassBorderBrush()),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = cardWidthMax)
            .testTag("uno_wild_color_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact || landscape) 14.dp else 20.dp,
                    vertical = if (landscape) 10.dp else if (compact) 12.dp else 18.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (landscape) 7.dp else if (compact) 9.dp else 13.dp)
        ) {
            Text(
                text = title,
                style = unoTightTextStyle(
                    MaterialTheme.typography.titleMedium,
                    if (compact || landscape) 14.5.sp else 18.sp,
                    if (compact || landscape) 17.5.sp else 22.sp
                ),
                fontWeight = FontWeight.Black,
                color = UnoPalette.BrassBright,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!landscape) {
                Text(
                    text = subtitle,
                    style = unoTightTextStyle(
                        MaterialTheme.typography.bodySmall,
                        if (compact) 10.sp else 12.sp,
                        if (compact) 13.sp else 16.sp
                    ),
                    color = UnoPalette.TextMutedWarm,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }

            // چرخ ۴ربعی سلطنتی انتخاب رنگ وحشی با قاب گردو و برنج + نشانه هندسی کوررنگی
            Box(
                modifier = Modifier
                    .size(wheelSize)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF2B3E66), UnoPalette.WalnutDeep)
                        )
                    )
                    .padding(if (landscape) 6.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        UnoColorWheelQuadrant(
                            color = fourColors[0],
                            cornerShape = RoundedCornerShape(topStart = 100.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                            compact = compact || landscape,
                            onClick = { onSelectColor(fourColors[0]) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                        UnoColorWheelQuadrant(
                            color = fourColors[1],
                            cornerShape = RoundedCornerShape(topStart = 10.dp, topEnd = 100.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                            compact = compact || landscape,
                            onClick = { onSelectColor(fourColors[1]) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        UnoColorWheelQuadrant(
                            color = fourColors[2],
                            cornerShape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 100.dp, bottomEnd = 10.dp),
                            compact = compact || landscape,
                            onClick = { onSelectColor(fourColors[2]) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                        UnoColorWheelQuadrant(
                            color = fourColors[3],
                            cornerShape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 100.dp),
                            compact = compact || landscape,
                            onClick = { onSelectColor(fourColors[3]) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                }

                // مرکز طلایی چرخ رنگ با منشور وحشی (`ic_uno_wild_prism.webp`)
                Surface(
                    shape = CircleShape,
                    color = UnoPalette.WalnutCardInner,
                    border = BorderStroke(2.dp, UnoPalette.BrassBright),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(hubSize)
                        .graphicsLayer { rotationZ = hubSpin.value }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_uno_wild_prism),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (landscape) 26.dp else if (compact) 30.dp else 36.dp)
                        )
                    }
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "انصراف",
                    fontWeight = FontWeight.Bold,
                    color = UnoPalette.IvoryCream
                )
            }
        }
    }
}

@Composable
private fun UnoColorWheelQuadrant(
    color: UnoCardColor,
    cornerShape: RoundedCornerShape,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = unoColorStyle(color)
    Surface(
        shape = cornerShape,
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, UnoPalette.BrassBright.copy(alpha = 0.78f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(cornerShape)
            .clickable(onClick = onClick)
            .testTag("uno_wild_color_${color.wireCode}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            lerp(style.fill, Color.White, 0.14f),
                            style.deepBorder
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
            ) {
                UnoColorBlindShapeGlyph(
                    color = color,
                    tint = style.onFill,
                    sizeDp = if (compact) 16.dp else 22.dp
                )
                Text(
                    text = color.titleFa,
                    style = unoTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        if (compact) 9.5.sp else 11.5.sp,
                        if (compact) 11.sp else 13.5.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = style.onFill,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun UnoWildColorPickerDialog(
    title: String,
    subtitle: String,
    colors: List<UnoCardColor> = UnoCardColor.PLAYABLE_COLORS,
    onSelectColor: (UnoCardColor) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        UnoWildColorPickerCard(
            title = title,
            subtitle = subtitle,
            colors = colors,
            compact = false,
            landscape = false,
            onSelectColor = onSelectColor,
            onDismiss = onDismiss
        )
    }
}

@Composable
internal fun UnoColorGridSelector(
    testTagPrefix: String,
    colors: List<UnoCardColor> = UnoCardColor.PLAYABLE_COLORS,
    compact: Boolean = false,
    onSelectColor: (UnoCardColor) -> Unit
) {
    val rows = remember(colors) { colors.chunked(2) }
    val gap = if (compact) 6.dp else 8.dp
    val btnHeight = if (compact) 40.dp else 54.dp
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                pair.forEach { color ->
                    val style = unoColorStyle(color)
                    Button(
                        onClick = { onSelectColor(color) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = style.fill,
                            contentColor = style.onFill
                        ),
                        shape = RoundedCornerShape(if (compact) 10.dp else 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = btnHeight)
                            .testTag("${testTagPrefix}_${color.wireCode}")
                    ) {
                        Text(
                            text = color.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun UnoTargetPlayerDialog(
    dialogTestTag: String,
    itemTagPrefix: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    candidates: List<RoomParticipant>,
    handCountsByPlayer: Map<PlayerId, Int>,
    onSelectTarget: (PlayerId) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UnoPalette.WalnutCard,
        titleContentColor = UnoPalette.BrassBright,
        textContentColor = UnoPalette.IvoryCream,
        iconContentColor = UnoPalette.BrassBright,
        modifier = Modifier.testTag(dialogTestTag),
        icon = { Icon(icon, contentDescription = null) },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = UnoPalette.TextMutedWarm
                )
                candidates.forEach { p ->
                    val count = handCountsByPlayer[p.playerId] ?: 0
                    OutlinedButton(
                        onClick = { onSelectTarget(p.playerId) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = UnoPalette.WalnutCardInner,
                            contentColor = UnoPalette.IvoryCream
                        ),
                        border = BorderStroke(1.dp, UnoPalette.BrassMid.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("${itemTagPrefix}_${p.playerId.value}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = p.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${unoBidiIsolate(PersianDigits.format(count))} کارت",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = UnoPalette.BrassBright
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = UnoPalette.IvoryCream)
            }
        }
    )
}

@Composable
internal fun UnoSevenSwapTargetDialog(
    candidates: List<RoomParticipant>,
    handCountsByPlayer: Map<PlayerId, Int>,
    onSelectTarget: (PlayerId) -> Unit,
    onDismiss: () -> Unit
) {
    UnoTargetPlayerDialog(
        dialogTestTag = "uno_seven_swap_dialog",
        itemTagPrefix = "uno_swap_target",
        title = "قانون ۷: تعویض دست",
        subtitle = "انتخاب کنید دست فعلی‌تان با کدام بازیکن جابه‌جا شود:",
        icon = Icons.Filled.SwapHoriz,
        candidates = candidates,
        handCountsByPlayer = handCountsByPlayer,
        onSelectTarget = onSelectTarget,
        onDismiss = onDismiss
    )
}

@Composable
internal fun UnoWildDrawFourChallengeDialog(
    challenge: UnoWildDrawFourChallengeState,
    offenderName: String,
    strictPartyPenalty: Boolean,
    canStackPlus4: Boolean,
    onChallenge: () -> Unit,
    onDecline: () -> Unit,
    onDismissToStack: () -> Unit
) {
    val offenderPenalty = if (strictPartyPenalty) 6 else 4
    Dialog(
        onDismissRequest = { if (canStackPlus4) onDismissToStack() else onDecline() }
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = UnoPalette.WalnutCard,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.8.dp, unoBrassBorderBrush()),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .heightIn(max = 520.dp)
                .testTag("uno_wd4_challenge_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = UnoPalette.PenaltyRed.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, UnoPalette.BrassBright.copy(alpha = 0.7f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = UnoPalette.BrassBright
                            )
                        }
                    }
                    Text(
                        text = "چالش بلوف ${unoBidiIsolate("+۴")} وحشی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = UnoPalette.BrassBright
                    )
                }

                Text(
                    text = "بازیکن «$offenderName» کارت ${unoBidiIsolate("+۴")} وحشی بازی کرد (رنگ قبلی میز: ${challenge.priorActiveColor.titleFa}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UnoPalette.IvoryCream
                )
                Text(
                    text = "اگر کارت هم‌رنگ ${challenge.priorActiveColor.titleFa} در دست داشت (بلوف)، او ${unoBidiIsolate("+${PersianDigits.format(offenderPenalty)}")} کارت جریمه می‌کشد؛ در غیر این صورت شما ${unoBidiIsolate("+۶")} کارت می‌کشید!",
                    style = MaterialTheme.typography.bodySmall,
                    color = UnoPalette.TextMutedWarm
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onChallenge,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UnoPalette.EmeraldAccent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("uno_wd4_challenge_button")
                    ) {
                        Text(
                            text = "به چالش کشیدن (${unoBidiIsolate("+۴")} بلوف!)",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onDecline,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = UnoPalette.PenaltyRed.copy(alpha = 0.24f),
                            contentColor = UnoPalette.IvoryCream
                        ),
                        border = BorderStroke(1.3.dp, UnoPalette.PenaltyRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("uno_wd4_decline_button")
                    ) {
                        Text(
                            text = "پذیرش جریمه (${unoBidiIsolate("+۴")})",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (canStackPlus4) {
                        FilledTonalButton(
                            onClick = onDismissToStack,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = UnoPalette.ObsidianPlaque,
                                contentColor = UnoPalette.BrassBright
                            ),
                            border = BorderStroke(1.dp, UnoPalette.BrassMid.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("uno_wd4_dismiss_to_stack_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "یا انباشتن ${unoBidiIsolate("+۴")} از دست",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
