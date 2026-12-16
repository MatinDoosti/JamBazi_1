package com.example.ui.uno

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoWildDrawFourChallengeState
import com.example.governance.PlayerId
import com.example.governance.RoomParticipant
import com.example.ui.theme.UnoBlueDeep
import com.example.ui.theme.UnoBlueTintDark
import com.example.ui.theme.UnoBlueTintLight
import com.example.ui.theme.UnoBlueVivid
import com.example.ui.theme.UnoCardIvoryRim
import com.example.ui.theme.UnoCardOnColor
import com.example.ui.theme.UnoFlipDarkArenaBack
import com.example.ui.theme.UnoFlipDarkArenaRim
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
    val isDark = isSystemInDarkTheme()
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
    isDimmed: Boolean = false,
    cardWidth: Dp = 78.dp,
    cardHeight: Dp = 114.dp,
    oppositeSideCard: UnoCard? = null,
    isDarkFlipSide: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val style = unoColorStyle(card.color)
    val liftOffset = if (isPlayable) (-8).dp else 0.dp
    val cardAlpha = if (isDimmed) 0.56f else 1f
    val outerBorder = if (isPlayable) {
        BorderStroke(2.5.dp, UnoCardIvoryRim)
    } else if (isDarkFlipSide) {
        BorderStroke(1.5.dp, UnoFlipDarkArenaRim.copy(alpha = 0.7f))
    } else {
        BorderStroke(1.5.dp, style.deepBorder)
    }

    val badgeText = card.value.shortBadge
    val centerFontSize = when {
        badgeText.length >= 4 -> 15.sp
        badgeText.length == 3 -> 17.sp
        badgeText.length == 2 -> 22.sp
        else -> 26.sp
    }
    val cornerFontSize = if (badgeText.length >= 3) 9.sp else 11.sp

    val cardContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(style.fill)
                .padding(5.dp)
                .border(
                    width = 1.5.dp,
                    color = if (isDarkFlipSide) UnoFlipDarkArenaRim.copy(alpha = 0.85f) else UnoCardIvoryRim.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(5.dp)
        ) {
            // نشانگر گوشه بالا
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                fontSize = cornerFontSize,
                fontWeight = FontWeight.ExtraBold,
                color = style.onFill,
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopStart)
            )

            // پیش‌نمایش سمت مقابل کارت در حالت فلیپ (فقط برای دست خود بازیکن)
            if (oppositeSideCard != null) {
                val oppStyle = unoColorStyle(oppositeSideCard.color)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = oppStyle.fill,
                    border = BorderStroke(1.dp, UnoCardIvoryRim.copy(alpha = 0.9f)),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = oppositeSideCard.value.shortBadge,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = oppStyle.onFill,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            }

            // مدال بیضی مرکزی الهام‌گرفته از Mattel UNO
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = cardWidth * 0.72f, height = cardHeight * 0.56f)
                    .rotate(-18f)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (card.value.isWild) {
                            UnoObsidianBack
                        } else if (isDarkFlipSide) {
                            UnoFlipDarkArenaBack.copy(alpha = 0.35f)
                        } else {
                            UnoCardIvoryRim.copy(alpha = 0.24f)
                        }
                    )
                    .border(
                        width = 1.5.dp,
                        color = UnoCardIvoryRim.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (card.value.isWild) {
                    UnoWildQuadrantsMiniBadge(
                        isDarkSide = isDarkFlipSide || card.color.isDarkColor,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.35f)
                    )
                }
                Column(
                    modifier = Modifier.rotate(18f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = badgeText,
                        fontSize = centerFontSize,
                        fontWeight = FontWeight.Black,
                        color = style.onFill,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    if (card.value.isActionOrWild) {
                        Text(
                            text = card.value.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = style.onFill,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // نشانگر گوشه پایین
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                fontSize = cornerFontSize,
                fontWeight = FontWeight.ExtraBold,
                color = style.onFill,
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            enabled = isPlayable,
            shape = RoundedCornerShape(16.dp),
            color = style.fill,
            border = outerBorder,
            shadowElevation = if (isPlayable) 8.dp else 2.dp,
            modifier = modifier
                .offset(y = liftOffset)
                .size(width = cardWidth, height = cardHeight)
                .alpha(cardAlpha)
        ) {
            cardContent()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = style.fill,
            border = outerBorder,
            shadowElevation = 4.dp,
            modifier = modifier
                .size(width = cardWidth, height = cardHeight)
                .alpha(cardAlpha)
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
    val backBg = if (isDarkFlipSide) UnoFlipDarkArenaBack else UnoObsidianBack
    val rimColor = if (isDarkFlipSide) UnoFlipDarkArenaRim else UnoCardIvoryRim
    val ovalBg = if (isDarkFlipSide) UnoPurpleVivid else UnoRedVivid
    val ovalBorder = if (isDarkFlipSide) UnoTealVivid else UnoYellowVivid
    Box(modifier = Modifier.size(width = cardWidth, height = cardHeight)) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(16.dp),
            color = backBg,
            border = BorderStroke(
                width = if (enabled) 2.5.dp else 1.5.dp,
                color = if (enabled) ovalBorder else rimColor.copy(alpha = 0.6f)
            ),
            shadowElevation = if (enabled) 6.dp else 2.dp,
            modifier = modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .border(
                        width = 1.5.dp,
                        color = rimColor.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = cardWidth * 0.75f, height = cardHeight * 0.37f)
                        .rotate(-18f)
                        .clip(RoundedCornerShape(50))
                        .background(ovalBg)
                        .border(1.5.dp, ovalBorder, RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isDarkFlipSide) "تاریک" else "اونو",
                        style = if (cardHeight < 110.dp) {
                            MaterialTheme.typography.titleSmall
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = FontWeight.Black,
                        color = if (isDarkFlipSide) UnoCardOnColor else UnoYellowVivid,
                        modifier = Modifier.rotate(18f)
                    )
                }

                if (pendingDrawCount <= 0 && pendingSkipPassActive) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = UnoYellowVivid,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "پرش ⊘",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = UnoYellowInk,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = if (pendingDrawCount > 0 || pendingSkipPassActive) {
                        "پذیرش جریمه"
                    } else {
                        "${PersianDigits.format(remainingSlots)} کارت"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = UnoCardIvoryRim,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp)
                )
            }
        }

        if (pendingDrawCount > 0) {
            Surface(
                shape = CircleShape,
                color = UnoPenaltyCrimson,
                border = BorderStroke(1.5.dp, UnoCardIvoryRim),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .testTag("uno_pending_penalty_badge")
            ) {
                Text(
                    text = "+${PersianDigits.format(pendingDrawCount)}",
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
    modifier: Modifier = Modifier
) {
    val c1 = if (isDarkSide) UnoPinkVivid else UnoRedVivid
    val c2 = if (isDarkSide) UnoTealVivid else UnoBlueVivid
    val c3 = if (isDarkSide) UnoOrangeVivid else UnoYellowVivid
    val c4 = if (isDarkSide) UnoPurpleVivid else UnoGreenVivid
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
internal fun UnoWildColorPickerDialog(
    title: String,
    subtitle: String,
    colors: List<UnoCardColor> = UnoCardColor.PLAYABLE_COLORS,
    onSelectColor: (UnoCardColor) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("uno_wild_color_dialog"),
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
                UnoColorGridSelector(
                    testTagPrefix = "uno_wild_color",
                    colors = colors,
                    onSelectColor = onSelectColor
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف")
            }
        }
    )
}

@Composable
internal fun UnoColorGridSelector(
    testTagPrefix: String,
    colors: List<UnoCardColor> = UnoCardColor.PLAYABLE_COLORS,
    onSelectColor: (UnoCardColor) -> Unit
) {
    val rows = remember(colors) { colors.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { color ->
                    val style = unoColorStyle(color)
                    Button(
                        onClick = { onSelectColor(color) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = style.fill,
                            contentColor = style.onFill
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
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
        modifier = Modifier.testTag(dialogTestTag),
        icon = { Icon(icon, contentDescription = null) },
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall
                )
                candidates.forEach { p ->
                    val count = handCountsByPlayer[p.playerId] ?: 0
                    ElevatedCard(
                        onClick = { onSelectTarget(p.playerId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("${itemTagPrefix}_${p.playerId.value}"),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = p.displayName,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${PersianDigits.format(count)} کارت",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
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
                Text("انصراف")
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
    AlertDialog(
        onDismissRequest = { if (canStackPlus4) onDismissToStack() else onDecline() },
        modifier = Modifier.testTag("uno_wd4_challenge_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.Gavel,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "چالش بلوف +۴ وحشی",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "بازیکن «$offenderName» کارت +۴ وحشی بازی کرد (رنگ قبلی میز: ${challenge.priorActiveColor.titleFa}).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "اگر کارت هم‌رنگ ${challenge.priorActiveColor.titleFa} در دست داشت (بلوف)، او +${PersianDigits.format(offenderPenalty)} کارت جریمه می‌کشد؛ در غیر این صورت شما +۶ کارت می‌کشید!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onChallenge,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("uno_wd4_challenge_button")
            ) {
                Text("به چالش کشیدن (+۴ بلوف!)")
            }
        },
        dismissButton = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("uno_wd4_decline_button")
                ) {
                    Text("پذیرش جریمه (+۴)")
                }
                if (canStackPlus4) {
                    TextButton(
                        onClick = onDismissToStack,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("uno_wd4_dismiss_to_stack_button")
                    ) {
                        Text("یا انباشتن +۴ از دست")
                    }
                }
            }
        }
    )
}
