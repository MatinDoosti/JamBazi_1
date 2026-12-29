package com.example.ui.mensch

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.bot.BotPlayerCatalog
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschMatchState
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.carddeck.shortTabletopPlayerName
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Dice3D
import com.example.ui.motion.FeltDiceTray
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.SaffronGold

/**
 * پالت رنگ میز اصیل منچ ایرانی (چوب گردوی منبت، زه برنجی، مخمل زمردی، عاج کهنه و چهار لاک یاقوت/کبود/زمرد/کهربا).
 */
internal object MenschPalette {
    val WalnutDeep = Color(0xFF1B0E07)
    val WalnutMid = Color(0xFF3E2212)
    val WalnutHighlight = Color(0xFF6B3E23)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    val FeltCenter = Color(0xFF1A5E44)
    val FeltMid = Color(0xFF0E3D2C)
    val FeltDeep = Color(0xFF051C14)

    val IvoryTop = Color(0xFFFFFDF7)
    val IvoryMid = Color(0xFFF5E8CB)
    val IvoryBottom = Color(0xFFE3CCA0)
    val IvoryInk = Color(0xFF281A0D)

    val ObsidianSurface = Color(0xE00B111C)
    val ObsidianActive = Color(0xF0111E2E)
    val CrimsonAlert = Color(0xFFE05263)
    val AmberAlert = Color(0xFFF59E0B)
    val EmeraldWin = Color(0xFF10B981)
    val EmeraldWinDeep = Color(0xFF047857)
    val SlateCard = Color(0xFF1E293B)
    val SlateBorder = Color(0xFF64748B)
}

/** ایزوله‌سازی BiDi برای نمایش درست اعداد و نشان‌های ترکیبی مثل `2/4` یا `×2` داخل متن فارسی RTL. */
internal fun menschBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val MenschTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

internal fun menschTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = MenschTightLineHeightStyle
)

/**
 * قاب میز چوب گردوی واقعی (`bg_mp_wood_table.webp`) با نورپردازی سقفی گرم، سایه گوشه‌ها،
 * حاشیه برنجی دوبل و پرچ‌های گوشه — کاملاً کش‌شده در `drawWithCache` (بدون تخصیص حافظه در هر فریم).
 */
@Composable
fun MenschWoodTableShell(
    modifier: Modifier = Modifier,
    victoryGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = if (victoryGlow) GameSurfaceTheme.WOOD_BOARD else GameSurfaceTheme.CASINO_FELT_GREEN,
            respectTableThemeOverride = true,
            showInnerTrim = true,
            modifier = modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val inset = 8.dp.toPx()
                        val corner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                        val brassStroke = Stroke(width = 1.dp.toPx())
                        val brassColor = if (victoryGlow) {
                            MenschPalette.BrassBright.copy(alpha = 0.65f)
                        } else {
                            MenschPalette.BrassMid.copy(alpha = 0.45f)
                        }
                        onDrawBehind {
                            drawRoundRect(
                                color = brassColor,
                                topLeft = Offset(inset, inset),
                                size = Size(
                                    (size.width - inset * 2f).coerceAtLeast(1f),
                                    (size.height - inset * 2f).coerceAtLeast(1f)
                                ),
                                cornerRadius = corner,
                                style = brassStroke
                            )
                        }
                    },
                content = content
            )
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MenschPalette.WalnutDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_mensch_walnut_table),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val minDim = minOf(w, h)
                    val maxDim = maxOf(w, h)

                    val warmLampBrush = Brush.radialGradient(
                        colors = if (victoryGlow) {
                            listOf(
                                Color(0x46FDE68A),
                                Color(0x1EE5A408),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                Color(0x30FFF3CC),
                                Color(0x0EFFF3CC),
                                Color.Transparent
                            )
                        },
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = minDim * 0.75f
                    )
                    val vignetteBrush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x8A120803)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxDim * 0.72f
                    )
                    val railPad = (minDim * 0.016f).coerceIn(4.dp.toPx(), 8.dp.toPx())
                    val railCorner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    val railStroke = Stroke(width = 1.2.dp.toPx())
                    val railBrush = Brush.linearGradient(
                        colors = listOf(
                            MenschPalette.BrassDeep.copy(alpha = 0.75f),
                            MenschPalette.BrassBright.copy(alpha = 0.85f),
                            MenschPalette.BrassMid.copy(alpha = 0.75f),
                            MenschPalette.BrassDeep.copy(alpha = 0.75f)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    val innerTrimInset = railPad + 3.dp.toPx()
                    val innerTrimStroke = Stroke(width = 0.7.dp.toPx())
                    val rivetR = 2.6.dp.toPx()
                    val rivetOff = railPad + 8.dp.toPx()
                    val rivetCenters = listOf(
                        Offset(rivetOff, rivetOff),
                        Offset(w - rivetOff, rivetOff),
                        Offset(rivetOff, h - rivetOff),
                        Offset(w - rivetOff, h - rivetOff)
                    )
                    val rivetBrush = Brush.radialGradient(
                        colors = listOf(MenschPalette.BrassBright, MenschPalette.BrassMid, MenschPalette.BrassDeep)
                    )

                    onDrawBehind {
                        drawRect(brush = warmLampBrush)
                        drawRect(brush = vignetteBrush)
                        drawRoundRect(
                            brush = railBrush,
                            topLeft = Offset(railPad, railPad),
                            size = Size(
                                (w - railPad * 2f).coerceAtLeast(1f),
                                (h - railPad * 2f).coerceAtLeast(1f)
                            ),
                            cornerRadius = railCorner,
                            style = railStroke
                        )
                        drawRoundRect(
                            color = MenschPalette.BrassBright.copy(alpha = 0.22f),
                            topLeft = Offset(innerTrimInset, innerTrimInset),
                            size = Size(
                                (w - innerTrimInset * 2f).coerceAtLeast(1f),
                                (h - innerTrimInset * 2f).coerceAtLeast(1f)
                            ),
                            cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                            style = innerTrimStroke
                        )
                        rivetCenters.forEach { pt ->
                            drawCircle(
                                color = Color(0x66000000),
                                radius = rivetR * 1.15f,
                                center = Offset(pt.x + 0.6f, pt.y + 0.9f)
                            )
                            drawCircle(brush = rivetBrush, radius = rivetR, center = pt)
                        }
                    }
                },
            content = content
        )
    }
}

/**
 * نشان صندلی بازیکن با قاب لاکی رنگ، هاله طلایی نوبت فعال، نشانگر ربات و پیشرفت مهره‌های داخل خانه (`2/4`).
 */
@Composable
internal fun MenschSeatBadgeCard(
    color: MenschColor,
    playerId: PlayerId?,
    snapshot: LiveSessionUiSnapshot,
    menschState: MenschMatchState,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    if (playerId == null) {
        Spacer(modifier = modifier)
        return
    }
    val participant = menschState.participants[playerId]
    val rawName = participant?.displayName ?: playerId.value
    val (shortName, isBot) = shortTabletopPlayerName(rawName, playerId)
    val isTurn = menschState.currentTurnPlayerId == playerId
    val isYou = playerId == snapshot.localPlayerId
    val finished = menschState.finishedCountFor(playerId)
    val captures = menschState.capturesByPlayer[playerId] ?: 0
    val accent = menschRichPrimary(color)
    val avatarToken = snapshot.participantAvatars[playerId]
        ?: BotPlayerCatalog.avatarTokenFor(playerId)
        ?: if (isYou) snapshot.localAvatarToken else null

    val seatBg by animateColorAsState(
        targetValue = if (isTurn) MenschPalette.ObsidianActive else MenschPalette.ObsidianSurface,
        animationSpec = tween(durationMillis = 220),
        label = "mensch_seat_bg"
    )
    val seatBorder by animateColorAsState(
        targetValue = if (isTurn) SaffronGold else accent.copy(alpha = 0.78f),
        animationSpec = tween(durationMillis = 220),
        label = "mensch_seat_border"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(if (compact) 9.dp else 12.dp),
            color = seatBg,
            border = BorderStroke(
                width = if (isTurn) 1.7.dp else 1.dp,
                color = seatBorder
            ),
            shadowElevation = if (isTurn) 6.dp else 2.dp,
            modifier = modifier
                .heightIn(max = if (compact) 38.dp else 54.dp)
                .testTag("mensch_seat_badge_${color.name.lowercase()}")
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 6.dp else 8.dp,
                    vertical = if (compact) 2.5.dp else 4.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 22.dp else 28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.28f))
                        .border(if (isTurn) 2.dp else 1.5.dp, if (isTurn) SaffronGold else accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    PlayerAvatarBadge(
                        avatarToken = avatarToken,
                        displayName = shortName,
                        size = if (compact) 19.dp else 25.dp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isYou) "شما" else shortName,
                            style = menschTightTextStyle(
                                base = MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 9.5.sp else 11.sp,
                                lineHeight = if (compact) 11.sp else 13.sp
                            ),
                            fontWeight = if (isTurn) FontWeight.Black else FontWeight.SemiBold,
                            color = if (isTurn) MenschPalette.BrassBright else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isBot) {
                            Icon(
                                imageVector = Icons.Filled.SmartToy,
                                contentDescription = "ربات",
                                tint = Color(0xFF93C5FD),
                                modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        repeat(MenschConstants.PAWNS_PER_PLAYER) { idx ->
                            val done = idx < finished
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 5.5.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(if (done) accent else Color.Transparent)
                                    .border(1.dp, accent.copy(alpha = if (done) 1f else 0.6f), CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = menschBidiIsolate("${PersianDigits.format(finished)}/۴"),
                            style = menschTightTextStyle(
                                base = MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 8.5.sp else 9.5.sp,
                                lineHeight = if (compact) 10.sp else 11.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (isTurn) SaffronGold else Color(0xFFD6DEEC),
                            maxLines = 1
                        )
                        if (!compact && captures > 0) {
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = menschBidiIsolate("⚔${PersianDigits.format(captures)}"),
                                style = menschTightTextStyle(
                                    base = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFCA5A5),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * نشان تعداد مهره‌های هم‌خانه (`×2`، `×3`، `×4`) با ایزوله‌سازی BiDi تا هیچ مهره‌ای پنهان نشود.
 */
@Composable
internal fun MenschStackCountBadge(
    count: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color(0xEE0F172A),
        border = BorderStroke(1.2.dp, accentColor),
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Text(
            text = menschBidiIsolate("×${PersianDigits.format(count)}"),
            style = menschTightTextStyle(
                base = MaterialTheme.typography.labelSmall,
                fontSize = 8.5.sp,
                lineHeight = 9.5.sp
            ),
            fontWeight = FontWeight.Black,
            color = MenschPalette.BrassBright,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 1.dp)
        )
    }
}

/**
 * پنل سینی تاس مخملی فشرده (برای نوار پایین Portrait و Compact).
 */
@Composable
internal fun MenschCompactDiceTrayButton(
    rollValue: Int,
    rollCounter: Long,
    enabled: Boolean,
    isLocalTurn: Boolean,
    isAwaitingMove: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dieSize = if (compact) 34.dp else 44.dp
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val idleBreath = if (enabled && animationsEnabled && !com.example.ui.motion.GamePacingConfig.instantForTests) {
        val infinite = rememberInfiniteTransition(label = "mensch_die_idle_breath")
        infinite.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mensch_die_idle_scale"
        )
    } else {
        null
    }
    val tactileScale by animateFloatAsState(
        targetValue = when {
            enabled -> 1.02f
            isLocalTurn && isAwaitingMove -> 1.0f
            else -> 0.97f
        },
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "mensch_dice_scale"
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(if (compact) 12.dp else 15.dp),
        color = when {
            enabled -> SaffronGold
            isLocalTurn && isAwaitingMove -> Color(0xFF1A2A42)
            else -> Color(0xD9121A2B)
        },
        border = BorderStroke(
            width = if (enabled) 1.5.dp else 1.dp,
            color = if (enabled) Color(0xFFFFF3C4) else Color(0x45FFFFFF)
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .graphicsLayer {
                val s = tactileScale * (idleBreath?.value ?: 1f)
                scaleX = s
                scaleY = s
            }
            .heightIn(min = 48.dp, max = if (compact) 50.dp else 58.dp)
            .testTag("mensch_roll_dice_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
        ) {
            FeltDiceTray(
                feltCenterColor = MenschPalette.FeltCenter,
                feltEdgeColor = MenschPalette.FeltDeep,
                accentGoldColor = if (enabled) Color(0xFFFFF3C4) else SaffronGold.copy(alpha = 0.72f)
            ) {
                Box(modifier = Modifier.padding(if (compact) 1.dp else 2.dp)) {
                    Dice3D(
                        value = rollValue,
                        size = dieSize,
                        rollTrigger = if (animationsEnabled) rollCounter else null,
                        crimsonFaces = setOf(1),
                        hapticsEnabled = false,
                        isometricBlackPipStyle = true
                    )
                }
            }
            Text(
                text = when {
                    enabled -> "تاس بینداز"
                    isAwaitingMove && isLocalTurn -> "انتخاب مهره"
                    else -> "تاس ${menschBidiIsolate(PersianDigits.format(rollValue))}"
                },
                style = menschTightTextStyle(
                    base = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                    fontSize = if (compact) 11.sp else 12.5.sp,
                    lineHeight = if (compact) 13.sp else 15.sp
                ),
                fontWeight = FontWeight.Black,
                color = if (enabled) Color(0xFF1B1404) else Color.White,
                maxLines = 1
            )
        }
    }
}

/**
 * سینی تاس بزرگ و تاکتیکال با دکمه برنجی برجسته برای ستون کنترلی حالت افقی (Landscape).
 */
@Composable
internal fun MenschLandscapeDiceTrayPanel(
    rollValue: Int,
    rollCounter: Long,
    enabled: Boolean,
    isLocalTurn: Boolean,
    isAwaitingMove: Boolean,
    tensionLabel: String?,
    tensionAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val idleBreath = if (enabled && animationsEnabled && !com.example.ui.motion.GamePacingConfig.instantForTests) {
        val infinite = rememberInfiniteTransition(label = "mensch_land_die_idle")
        infinite.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mensch_land_die_scale"
        )
    } else {
        null
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MenschPalette.ObsidianSurface,
        border = BorderStroke(
            width = if (enabled) 1.5.dp else 1.dp,
            color = if (enabled) SaffronGold.copy(alpha = 0.9f) else MenschPalette.BrassMid.copy(alpha = 0.45f)
        ),
        shadowElevation = 0.dp,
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
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                FeltDiceTray(
                    feltCenterColor = MenschPalette.FeltCenter,
                    feltEdgeColor = MenschPalette.FeltDeep,
                    accentGoldColor = if (enabled) MenschPalette.BrassBright else MenschPalette.BrassMid.copy(alpha = 0.6f)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .graphicsLayer {
                                val s = idleBreath?.value ?: 1f
                                scaleX = s
                                scaleY = s
                            }
                    ) {
                        Dice3D(
                            value = rollValue,
                            size = 56.dp,
                            rollTrigger = if (animationsEnabled) rollCounter else null,
                            crimsonFaces = setOf(1),
                            hapticsEnabled = false,
                            isometricBlackPipStyle = true
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isAwaitingMove && isLocalTurn) {
                            "عدد تاس: ${menschBidiIsolate(PersianDigits.format(rollValue))}"
                        } else if (enabled) {
                            "آماده پرتاب"
                        } else {
                            "آخرین تاس: ${menschBidiIsolate(PersianDigits.format(rollValue))}"
                        },
                        style = menschTightTextStyle(
                            base = MaterialTheme.typography.titleSmall,
                            fontSize = 13.sp,
                            lineHeight = 16.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = if (enabled) MenschPalette.BrassBright else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tensionLabel != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tensionAccent.copy(alpha = 0.22f),
                            border = BorderStroke(0.9.dp, tensionAccent.copy(alpha = 0.85f))
                        ) {
                            Text(
                                text = tensionLabel,
                                style = menschTightTextStyle(
                                    base = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp
                                ),
                                fontWeight = FontWeight.Black,
                                color = MenschPalette.BrassBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                        }
                    } else {
                        Text(
                            text = if (isAwaitingMove && isLocalTurn) "مهره درخشان را انتخاب کنید" else "تاس عاجی سه‌بعدی",
                            style = menschTightTextStyle(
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
                text = when {
                    enabled -> "تاس بینداز"
                    isAwaitingMove && isLocalTurn -> "انتخاب مهره"
                    else -> "تاس ${menschBidiIsolate(PersianDigits.format(rollValue))}"
                },
                onClick = onClick,
                enabled = enabled,
                topColor = if (enabled) Color(0xFFF5B724) else Color(0xFF334155),
                bottomLipColor = if (enabled) Color(0xFFB4730A) else Color(0xFF1E293B),
                contentColor = if (enabled) Color(0xFF1F1202) else Color(0xFFE2E8F0),
                cornerRadius = 12.dp,
                lipDepth = 4.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("mensch_roll_dice_button")
            )
        }
    }
}

/** نشانگر فشرده بونوس/اخطار برای نوار بالایی یا حالت Portrait فشرده. */
@Composable
internal fun MenschTensionPill(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    heightCap: Dp = 24.dp
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = 0.24f),
        border = BorderStroke(1.dp, accentColor),
        modifier = modifier.heightIn(max = heightCap)
    ) {
        Text(
            text = label,
            style = menschTightTextStyle(
                base = MaterialTheme.typography.labelSmall,
                fontSize = 9.5.sp,
                lineHeight = 11.sp
            ),
            fontWeight = FontWeight.Black,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
