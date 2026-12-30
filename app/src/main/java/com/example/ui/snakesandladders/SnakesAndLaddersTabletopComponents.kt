package com.example.ui.snakesandladders

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersPlayerState
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Dice3D
import com.example.ui.motion.FeltDiceTray
import com.example.ui.theme.SaffronGold

/**
 * نشان صندلی بازیکن روی میز چوبی «مار و پله» با هاله طلایی نوبت فعال،
 * نوار پیشرفت، تعداد خانه ایزوله‌شده BiDi (`42/100`) و آمار پله/مار.
 */
@Composable
internal fun SnakesSeatBadgeCard(
    player: SnakesAndLaddersPlayerState,
    isActive: Boolean,
    isBot: Boolean,
    compact: Boolean,
    showStats: Boolean = !compact,
    modifier: Modifier = Modifier
) {
    val accent = snakesPlayerColor(player.colorIndex)
    val bg by animateColorAsState(
        targetValue = if (isActive) SnakesPalette.ObsidianActive else SnakesPalette.ObsidianSurface,
        animationSpec = tween(durationMillis = 200),
        label = "snakes_seat_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) SaffronGold else accent.copy(alpha = 0.72f),
        animationSpec = tween(durationMillis = 200),
        label = "snakes_seat_border"
    )
    val progress = (player.position.coerceIn(0, SnakesAndLaddersConstants.BOARD_SIZE).toFloat() /
        SnakesAndLaddersConstants.BOARD_SIZE.toFloat())

    Surface(
        shape = RoundedCornerShape(if (compact) 9.dp else 12.dp),
        color = bg,
        border = BorderStroke(if (isActive) 1.6.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(max = if (compact) 36.dp else 52.dp)
            .testTag("snakes_player_chip_${player.playerId.value}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 3.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 9.dp else 11.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .border(if (isActive) 1.5.dp else 1.dp, if (isActive) SaffronGold else Color.White, CircleShape)
                )
                Text(
                    text = player.displayName,
                    style = snakesTightTextStyle(
                        base = MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 9.5.sp else 11.sp,
                        lineHeight = if (compact) 11.sp else 13.sp
                    ),
                    fontWeight = if (isActive) FontWeight.Black else FontWeight.SemiBold,
                    color = if (isActive) SnakesPalette.BrassBright else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isBot) {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = "ربات",
                        tint = Color(0xFF93C5FD),
                        modifier = Modifier.size(if (compact) 10.dp else 11.dp)
                    )
                }
                if (player.shields > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_sal_shield_charm),
                            contentDescription = "سپر",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                        )
                        Text(
                            text = snakesBidiIsolate(PersianDigits.format(player.shields)),
                            style = snakesTightTextStyle(
                                base = MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 8.5.sp else 9.sp,
                                lineHeight = 10.sp
                            ),
                            color = SnakesPalette.SkyShield,
                            maxLines = 1
                        )
                    }
                }
                if (player.frozenTurns > 0) {
                    Text(
                        text = "❄",
                        style = snakesTightTextStyle(
                            base = MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 8.5.sp else 9.sp,
                            lineHeight = 10.sp
                        ),
                        color = Color(0xFF5EEAD4),
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compact) 3.5.dp else 4.5.dp)
                        .clip(CircleShape)
                        .background(Color(0x38FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceAtLeast(if (player.position > 0) 0.04f else 0f))
                            .clip(CircleShape)
                            .background(if (isActive) SaffronGold else accent)
                    )
                }
                Text(
                    text = snakesBidiIsolate("${PersianDigits.format(player.position)}/۱۰۰"),
                    style = snakesTightTextStyle(
                        base = MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 8.5.sp else 9.5.sp,
                        lineHeight = if (compact) 10.sp else 11.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) SaffronGold else Color(0xFFD6DEEC),
                    maxLines = 1
                )
                if (showStats && (player.laddersClimbed > 0 || player.snakesBitten > 0)) {
                    Text(
                        text = snakesBidiIsolate("↑${PersianDigits.format(player.laddersClimbed)} ↓${PersianDigits.format(player.snakesBitten)}"),
                        style = snakesTightTextStyle(
                            base = MaterialTheme.typography.labelSmall,
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * نشانگر فشرده تنش و رویداد زنده (صعود پله، نیش مار، سه ۶ متوالی، سپر دفاعی یا جایزه).
 */
@Composable
internal fun SnakesTensionPill(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    heightCap: Dp = 24.dp,
    iconResId: Int? = null
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = 0.24f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.90f)),
        modifier = modifier.heightIn(max = heightCap)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            if (iconResId != null) {
                Image(
                    painter = painterResource(id = iconResId),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size((heightCap - 6.dp).coerceIn(11.dp, 16.dp))
                )
            }
            Text(
                text = label,
                style = snakesTightTextStyle(
                    base = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp
                ),
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal data class SnakesTensionCue(
    val label: String,
    val color: Color,
    val iconResId: Int? = null
)

internal fun resolveSnakesTensionCue(state: SnakesAndLaddersState): SnakesTensionCue? {
    val lastEvt = state.lastEvent
    return when {
        state.consecutiveSixes >= 2 ->
            SnakesTensionCue("هشدار: ${PersianDigits.format(state.consecutiveSixes)} شش پیاپی!", SnakesPalette.CrimsonBite)
        lastEvt?.climbedLadder != null ->
            SnakesTensionCue("صعود پله! ${snakesBidiIsolate("${PersianDigits.format(lastEvt.climbedLadder.first)}→${PersianDigits.format(lastEvt.climbedLadder.second)}")}", SnakesPalette.EmeraldClimb, R.drawable.ic_sal_ladder_emblem)
        lastEvt?.bittenBySnake != null ->
            SnakesTensionCue("نیش مار! ${snakesBidiIsolate("${PersianDigits.format(lastEvt.bittenBySnake.first)}→${PersianDigits.format(lastEvt.bittenBySnake.second)}")}", SnakesPalette.CrimsonBite, R.drawable.ic_sal_snake_emblem)
        lastEvt?.blockedByShield == true ->
            SnakesTensionCue("سپر دفاعی فعال شد!", SnakesPalette.SkyShield, R.drawable.ic_sal_shield_charm)
        lastEvt?.tripleSixForfeited == true ->
            SnakesTensionCue("سه ۶ متوالی — نوبت سوخت!", SnakesPalette.CrimsonBite)
        lastEvt?.bouncedBack == true ->
            SnakesTensionCue("برگشت از ۱۰۰!", SnakesPalette.AmberBonus, R.drawable.ic_sal_crown_finish)
        lastEvt?.extraTurnGranted == true ->
            SnakesTensionCue("پرتاب اضافه!", SnakesPalette.AmberBonus)
        state.consecutiveSixes == 1 ->
            SnakesTensionCue("جایزه شش: نوبت دوباره", SnakesPalette.AmberBonus)
        else -> null
    }
}

/**
 * نوار سینی تاس مخملی فشرده برای حالت عمودی (Portrait) و صفحه‌های کوچک `320×470dp`.
 */
@Composable
internal fun SnakesCompactDiceTrayBar(
    state: SnakesAndLaddersState,
    activePlayerName: String,
    isBotTurn: Boolean,
    isAwaitingSwap: Boolean,
    canRoll: Boolean,
    diceTriggerCounter: Int,
    compact: Boolean,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val tension = resolveSnakesTensionCue(state)

    Surface(
        shape = RoundedCornerShape(if (compact) 12.dp else 16.dp),
        color = SnakesPalette.ObsidianSurface,
        border = BorderStroke(
            width = if (canRoll) 1.5.dp else 1.dp,
            color = if (canRoll) SaffronGold else SnakesPalette.BrassMid.copy(alpha = 0.42f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 4.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
        ) {
            FeltDiceTray(
                feltCenterColor = SnakesPalette.FeltCenter,
                feltEdgeColor = SnakesPalette.FeltDeep,
                accentGoldColor = if (canRoll) SnakesPalette.BrassBright else SnakesPalette.BrassMid.copy(alpha = 0.65f)
            ) {
                Box(modifier = Modifier.padding(if (compact) 1.dp else 2.dp)) {
                    Dice3D(
                        value = state.lastDiceValue ?: 6,
                        size = if (compact) 34.dp else 46.dp,
                        rollTrigger = if (animationsEnabled) diceTriggerCounter else null,
                        crimsonFaces = setOf(1),
                        hapticsEnabled = false,
                        modifier = Modifier.testTag("snakes_dice_face")
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = when {
                        isAwaitingSwap -> "جابه‌جایی: $activePlayerName"
                        isBotTurn -> "نوبت ربات: $activePlayerName..."
                        activePlayerName.isNotEmpty() -> "نوبت $activePlayerName"
                        else -> "در انتظار نوبت"
                    },
                    style = snakesTightTextStyle(
                        base = MaterialTheme.typography.labelLarge,
                        fontSize = if (compact) 11.sp else 12.5.sp,
                        lineHeight = if (compact) 13.sp else 15.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = if (canRoll) SnakesPalette.BrassBright else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tension != null) {
                    SnakesTensionPill(
                        label = tension.label,
                        accentColor = tension.color,
                        iconResId = tension.iconResId,
                        heightCap = if (compact) 18.dp else 21.dp
                    )
                } else {
                    Text(
                        text = if (state.lastDiceValue != null) {
                            "آخرین تاس: ${snakesBidiIsolate(PersianDigits.format(state.lastDiceValue))}"
                        } else {
                            "برای شروع تاس بیندازید"
                        },
                        style = snakesTightTextStyle(
                            base = MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 9.5.sp else 11.sp,
                            lineHeight = if (compact) 11.sp else 13.sp
                        ),
                        color = Color(0xFFD1D5DB),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = onRollClick,
                enabled = canRoll,
                shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
                contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 14.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SaffronGold,
                    contentColor = Color(0xFF1F1304),
                    disabledContainerColor = Color(0xFF334155),
                    disabledContentColor = Color(0xFFCBD5E1)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp, max = if (compact) 48.dp else 50.dp)
                    .testTag("snakes_roll_dice_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Casino,
                    contentDescription = null,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
                Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
                Text(
                    text = "تاس بینداز",
                    style = snakesTightTextStyle(
                        base = MaterialTheme.typography.labelLarge,
                        fontSize = if (compact) 11.sp else 12.5.sp,
                        lineHeight = if (compact) 13.sp else 15.sp
                    ),
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * سینی تاس بزرگ مخملی با دکمه برنجی برجسته برای ستون کنترلی حالت افقی (Landscape).
 */
@Composable
internal fun SnakesLandscapeDiceTrayPanel(
    state: SnakesAndLaddersState,
    activePlayerName: String,
    isBotTurn: Boolean,
    isAwaitingSwap: Boolean,
    canRoll: Boolean,
    diceTriggerCounter: Int,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val tension = resolveSnakesTensionCue(state)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SnakesPalette.ObsidianSurface,
        border = BorderStroke(
            width = if (canRoll) 1.5.dp else 1.dp,
            color = if (canRoll) SaffronGold.copy(alpha = 0.92f) else SnakesPalette.BrassMid.copy(alpha = 0.45f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FeltDiceTray(
                    feltCenterColor = SnakesPalette.FeltCenter,
                    feltEdgeColor = SnakesPalette.FeltDeep,
                    accentGoldColor = if (canRoll) SnakesPalette.BrassBright else SnakesPalette.BrassMid.copy(alpha = 0.62f)
                ) {
                    Box(modifier = Modifier.padding(4.dp)) {
                        Dice3D(
                            value = state.lastDiceValue ?: 6,
                            size = 50.dp,
                            rollTrigger = if (animationsEnabled) diceTriggerCounter else null,
                            crimsonFaces = setOf(1),
                            hapticsEnabled = false,
                            modifier = Modifier.testTag("snakes_dice_face")
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = when {
                            isAwaitingSwap -> "انتخاب جابه‌جایی"
                            isBotTurn -> "ربات: $activePlayerName..."
                            activePlayerName.isNotEmpty() -> "نوبت $activePlayerName"
                            else -> "در انتظار نوبت"
                        },
                        style = snakesTightTextStyle(
                            base = MaterialTheme.typography.titleSmall,
                            fontSize = 12.sp,
                            lineHeight = 14.5.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = if (canRoll) SnakesPalette.BrassBright else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tension != null) {
                        SnakesTensionPill(
                            label = tension.label,
                            accentColor = tension.color,
                            iconResId = tension.iconResId,
                            heightCap = 22.dp
                        )
                    } else {
                        Text(
                            text = if (state.lastDiceValue != null) {
                                "آخرین تاس: ${snakesBidiIsolate(PersianDigits.format(state.lastDiceValue))}"
                            } else {
                                "تاس عاجی آماده پرتاب"
                            },
                            style = snakesTightTextStyle(
                                base = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                lineHeight = 12.sp
                            ),
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            BeveledGameButton(
                text = "تاس بینداز",
                icon = Icons.Filled.Casino,
                onClick = onRollClick,
                enabled = canRoll,
                topColor = if (canRoll) Color(0xFFF5B724) else Color(0xFF334155),
                bottomLipColor = if (canRoll) Color(0xFFB4730A) else Color(0xFF1E293B),
                contentColor = if (canRoll) Color(0xFF1F1202) else Color(0xFFE2E8F0),
                cornerRadius = 12.dp,
                lipDepth = 4.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("snakes_roll_dice_button")
            )
        }
    }
}

/**
 * پنل انتخاب هدف جابه‌جایی تاکتیکی با قاب چوب گردو و زه برنجی.
 */
@Composable
internal fun SnakesSwapChoiceDialog(
    actorName: String,
    targets: List<SnakesAndLaddersPlayerState>,
    enabled: Boolean,
    onChooseTarget: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFA1E120A),
        border = BorderStroke(
            width = 1.8.dp,
            brush = Brush.linearGradient(listOf(SnakesPalette.BrassBright, SnakesPalette.BrassMid, SnakesPalette.BrassDeep))
        ),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 340.dp)
            .testTag("snakes_swap_choice_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = null,
                    tint = SnakesPalette.BrassBright,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "جابه‌جایی تاکتیکی",
                    style = snakesTightTextStyle(
                        base = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        lineHeight = 18.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = SnakesPalette.BrassBright
                )
            }
            Text(
                text = "$actorName، می‌توانید جای مهره خود را با یکی از حریفان عوض کنید:",
                style = snakesTightTextStyle(
                    base = MaterialTheme.typography.bodySmall,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp
                ),
                color = Color(0xFFE7DFD0),
                textAlign = TextAlign.Center
            )
            targets.forEach { target ->
                val accent = snakesPlayerColor(target.colorIndex)
                Surface(
                    onClick = { onChooseTarget(target.playerId.value) },
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    color = SnakesPalette.ObsidianActive,
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("snakes_swap_target_${target.playerId.value}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                            Text(
                                text = target.displayName,
                                style = snakesTightTextStyle(
                                    base = MaterialTheme.typography.titleSmall,
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = snakesBidiIsolate("${PersianDigits.format(target.position)}/۱۰۰"),
                            style = snakesTightTextStyle(
                                base = MaterialTheme.typography.labelLarge,
                                fontSize = 12.sp,
                                lineHeight = 14.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = SnakesPalette.BrassBright
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { onChooseTarget(null) },
                enabled = enabled,
                border = BorderStroke(1.dp, SnakesPalette.BrassMid.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE7DFD0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("snakes_swap_skip_button")
            ) {
                Text(
                    text = "رد کردن جابه‌جایی",
                    style = snakesTightTextStyle(
                        base = MaterialTheme.typography.labelLarge,
                        fontSize = 12.5.sp,
                        lineHeight = 15.sp
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * پنجره پایان مسابقه با قاب چوب گردو و زه برنجی، کاملاً سازگار با Landscape و `320×470dp`.
 * برای جلوگیری از ادغام semantics، پس‌زمینه تیره (scrim) به‌صورت خواهر/برادر خارج از این کارت رندر می‌شود.
 */
@Composable
internal fun SnakesVictoryDialog(
    state: SnakesAndLaddersState,
    compact: Boolean,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winner = state.winnerPlayerId?.let { state.playerById(it) }
    val rankedPlayers = if (state.rankedPlayerIds.isNotEmpty()) {
        state.rankedPlayerIds.mapNotNull { state.playerById(it) }
    } else {
        state.players.sortedByDescending { it.position }
    }

    Surface(
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = Color(0xFA1B110A),
        border = BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                listOf(SnakesPalette.BrassBright, SnakesPalette.BrassMid, SnakesPalette.BrassDeep, SnakesPalette.BrassMid)
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = if (compact) 312.dp else 390.dp)
            .testTag("snakes_finished_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // هدر فشرده جام قهرمانی
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = if (compact) 46.dp else 54.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SaffronGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.2.dp, SnakesPalette.BrassBright.copy(alpha = 0.85f)),
                    modifier = Modifier.size(if (compact) 38.dp else 46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_sal_crown_finish),
                            contentDescription = "تاج قهرمانی",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (compact) 28.dp else 34.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (winner != null) "برنده: ${winner.displayName}!" else "پایان مسابقه",
                        style = snakesTightTextStyle(
                            base = MaterialTheme.typography.titleMedium,
                            fontSize = if (compact) 15.sp else 17.sp,
                            lineHeight = if (compact) 18.sp else 20.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = SnakesPalette.BrassBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    state.finishReason?.let { reason ->
                        Text(
                            text = reason.titleFa,
                            style = snakesTightTextStyle(
                                base = MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 10.sp else 11.sp,
                                lineHeight = if (compact) 12.sp else 13.sp
                            ),
                            color = Color(0xFFD6C9B4),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // جدول رده‌بندی فشرده و بدون سرریز عمودی
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
            ) {
                rankedPlayers.forEachIndexed { idx, p ->
                    val accent = snakesPlayerColor(p.colorIndex)
                    Surface(
                        shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
                        color = if (idx == 0) Color(0x45F59E0B) else Color(0x28FFFFFF),
                        border = BorderStroke(
                            width = if (idx == 0) 1.2.dp else 0.8.dp,
                            color = if (idx == 0) SaffronGold.copy(alpha = 0.85f) else Color(0x33FFFFFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (compact) 44.dp else 52.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (compact) 9.dp else 11.dp, vertical = if (compact) 5.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = snakesBidiIsolate("${PersianDigits.format(idx + 1)}."),
                                style = snakesTightTextStyle(
                                    base = MaterialTheme.typography.labelLarge,
                                    fontSize = if (compact) 12.sp else 13.sp,
                                    lineHeight = 14.sp
                                ),
                                fontWeight = FontWeight.Black,
                                color = if (idx == 0) SnakesPalette.BrassBright else Color(0xFFD1D5DB)
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 10.dp else 11.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.5.dp)
                            ) {
                                Text(
                                    text = p.displayName,
                                    style = snakesTightTextStyle(
                                        base = MaterialTheme.typography.titleSmall,
                                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                                        lineHeight = if (compact) 13.sp else 15.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "پله: ${snakesBidiIsolate(PersianDigits.format(p.laddersClimbed))} • مار: ${snakesBidiIsolate(PersianDigits.format(p.snakesBitten))}",
                                    style = snakesTightTextStyle(
                                        base = MaterialTheme.typography.labelSmall,
                                        fontSize = if (compact) 9.sp else 10.sp,
                                        lineHeight = if (compact) 11.sp else 12.sp
                                    ),
                                    color = Color(0xFFD6C9B4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = snakesBidiIsolate("${PersianDigits.format(p.position)}/۱۰۰"),
                                style = snakesTightTextStyle(
                                    base = MaterialTheme.typography.labelLarge,
                                    fontSize = if (compact) 11.sp else 12.sp,
                                    lineHeight = 13.sp
                                ),
                                fontWeight = FontWeight.Black,
                                color = if (idx == 0) SnakesPalette.BrassBright else Color(0xFFE5E7EB),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // دکمه‌های کنارهم «دست دوباره» و «خروج»
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (compact) 2.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRematch,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SaffronGold,
                        contentColor = Color(0xFF1F1202)
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp, max = 48.dp)
                        .testTag("snakes_rematch_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "دست دوباره",
                        style = snakesTightTextStyle(
                            base = MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            lineHeight = 14.sp
                        ),
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, SnakesPalette.BrassMid.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFF8E1)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp, max = 48.dp)
                        .testTag("snakes_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "خروج",
                        style = snakesTightTextStyle(
                            base = MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            lineHeight = 14.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
