package com.example.ui.bluff

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.CardBackStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.TableThemeOverride
import com.example.game.bluff.BluffMatchState
import com.example.game.bluff.BluffPhase
import com.example.game.bluff.BluffRevealOutcome
import com.example.game.bluff.BluffRulesEngine
import com.example.game.bluff.BluffSpeechBubble
import com.example.game.bluff.BluffSpeechKind
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.PlayingRank
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId
import com.example.ui.carddeck.CardBackPatternCanvas
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.carddeck.shortTabletopPlayerName
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight
import kotlinx.coroutines.delay

/**
 * پالت رنگ میز مخملی اصیل بلوف (چوب گردوی صیقلی، نوار برنجی، مخمل سبز/زرشکی، موم لاکی و عاج برجسته).
 */
internal object BluffPalette {
    val WalnutDeep = Color(0xFF1F1008)
    val WalnutMid = Color(0xFF3E2212)
    val WalnutHighlight = Color(0xFF6B3E23)

    val FeltCenter = Color(0xCC6B1424)
    val FeltMid = Color(0xB8470B18)
    val FeltDeep = Color(0xC822050B)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    val WaxCrimsonTop = Color(0xFFB91C3C)
    val WaxCrimsonDeep = Color(0xFF6B0F22)
    val WaxRim = Color(0xFFFCA5A5)

    val IvoryTop = Color(0xFFFFFDF7)
    val IvoryMid = Color(0xFFF6EBD2)
    val IvoryBottom = Color(0xFFE3CEA0)
    val IvoryInk = Color(0xFF2B1B0C)

    val TruthEmerald = Color(0xFF10B981)
    val TruthEmeraldDeep = Color(0xFF047857)
    val BluffCrimson = Color(0xFFEF4444)
    val BluffCrimsonDeep = Color(0xFF991B1B)

    val TensionAmber = Color(0xFFF59E0B)
    val SeatSurface = Color(0xEB220B12)
    val SeatSurfaceActive = Color(0xF53A111D)
    val SlateCard = Color(0xFF1E293B)
    val SlateBorder = Color(0xFF64748B)
}

/**
 * ایزوله‌سازی عددی/ترکیبی BiDi تا متن‌هایی مثل `۱ کارت` یا `۱۲ برگ` در چیدمان راست‌به‌چپ جابه‌جا نشوند.
 */
internal fun bluffBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val BluffTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

internal fun bluffTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = BluffTightLineHeightStyle
)

internal fun bluffScaledDuration(baseMs: Int, speed: GameAnimationSpeed): Int = when (speed) {
    GameAnimationSpeed.SLOW -> (baseMs * 1.35f).toInt()
    GameAnimationSpeed.NORMAL -> baseMs
    GameAnimationSpeed.FAST -> (baseMs * 0.65f).toInt().coerceAtLeast(120)
}

private fun bluffCardBackStyleResolved(
    localStyle: CardBackStyle,
    theme: GlobalCardBackTheme
): CardBackStyle = when {
    localStyle != CardBackStyle.CLASSIC_RED -> localStyle
    theme == GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> CardBackStyle.PERSIAN_ROYAL_EMERALD
    theme == GlobalCardBackTheme.ROYAL_GOLD -> CardBackStyle.ROYAL_GOLD
    theme == GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> CardBackStyle.NAVY_SHAMSEH
    theme == GlobalCardBackTheme.CRIMSON_VELVET -> CardBackStyle.PERSIAN_TURQUOISE
    else -> localStyle
}

/**
 * قاب و سطح میز مخملی بلوف با نوار چوب گردو، زه برنجی دوگانه، پرچ گوشه‌ها و دوخت بیضی طلایی.
 * - در حالت پیش‌فرض (`AUTO`): میز مخمل سبز با قاب چوب گردوی واقعی (`bg_mp_wood_table.webp`) و زه برنجی.
 * - در حالت تغییر تم میز توسط کاربر: هماهنگی کامل با `GameTableBackground(respectTableThemeOverride = true)`.
 */
@Composable
fun BluffCardTableShell(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.PERSIAN_CARPET_CRIMSON,
            respectTableThemeOverride = true,
            showInnerTrim = true,
            modifier = modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val inset = 9.dp.toPx()
                        val rivetOffset = 14.dp.toPx()
                        val rivetR = 2.6.dp.toPx()
                        val brassStroke = Stroke(width = 1.dp.toPx())
                        val brassBrush = Brush.radialGradient(
                            colors = listOf(BluffPalette.BrassBright, BluffPalette.BrassDeep)
                        )
                        onDrawBehind {
                            drawRoundRect(
                                color = BluffPalette.BrassMid.copy(alpha = 0.45f),
                                topLeft = Offset(inset, inset),
                                size = Size(
                                    (size.width - inset * 2).coerceAtLeast(1f),
                                    (size.height - inset * 2).coerceAtLeast(1f)
                                ),
                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                style = brassStroke
                            )
                            val corners = listOf(
                                Offset(rivetOffset, rivetOffset),
                                Offset(size.width - rivetOffset, rivetOffset),
                                Offset(rivetOffset, size.height - rivetOffset),
                                Offset(size.width - rivetOffset, size.height - rivetOffset)
                            )
                            corners.forEach { c ->
                                drawCircle(brush = brassBrush, radius = rivetR, center = c)
                            }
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
            .background(BluffPalette.WalnutDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_chahar_barg_crimson_carpet),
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
                    val railPad = (minOf(w, h) * 0.022f).coerceIn(7.dp.toPx(), 11.dp.toPx())
                    val feltCorner = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                    val outerRimCorner = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                    val feltRectTopLeft = Offset(railPad, railPad)
                    val feltRectSize = Size((w - railPad * 2).coerceAtLeast(1f), (h - railPad * 2).coerceAtLeast(1f))

                    val woodVignette = Brush.radialGradient(
                        colors = listOf(Color(0x18000000), Color(0x6E180B04)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxOf(w, h) * 0.78f
                    )
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            BluffPalette.FeltCenter,
                            BluffPalette.FeltMid,
                            BluffPalette.FeltDeep
                        ),
                        center = Offset(w * 0.5f, h * 0.44f),
                        radius = maxOf(w, h) * 0.62f
                    )
                    val lampHighlight = Brush.radialGradient(
                        colors = listOf(Color(0x28FFF2CC), Color(0x0AFFF2CC), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.40f),
                        radius = minOf(w, h) * 0.52f
                    )
                    val edgeShade = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x52020F0B)),
                        center = Offset(w * 0.5f, h * 0.48f),
                        radius = maxOf(w, h) * 0.58f
                    )
                    val brassRailBrush = Brush.linearGradient(
                        colors = listOf(
                            BluffPalette.BrassDeep,
                            BluffPalette.BrassBright,
                            BluffPalette.BrassMid,
                            BluffPalette.BrassDeep
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    val rivetBrush = Brush.radialGradient(
                        colors = listOf(BluffPalette.BrassBright, BluffPalette.BrassMid, BluffPalette.BrassDeep)
                    )
                    val stitchInset = railPad + 10.dp.toPx()
                    val stitchCorner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    val stitchStroke = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                    val ovalW = (feltRectSize.width * 0.76f).coerceAtLeast(10f)
                    val ovalH = (feltRectSize.height * 0.62f).coerceAtLeast(10f)
                    val ovalTopLeft = Offset((w - ovalW) * 0.5f, (h - ovalH) * 0.46f)
                    val outerRimStroke = Stroke(width = 2.4.dp.toPx())
                    val innerShadowStroke = Stroke(width = 5.dp.toPx())
                    val rivetOffset = (railPad * 0.52f).coerceAtLeast(4.dp.toPx())
                    val rivetR = 2.4.dp.toPx()
                    val cornerRivets = listOf(
                        Offset(rivetOffset, rivetOffset),
                        Offset(w - rivetOffset, rivetOffset),
                        Offset(rivetOffset, h - rivetOffset),
                        Offset(w - rivetOffset, h - rivetOffset)
                    )

                    onDrawBehind {
                        drawRect(brush = woodVignette)
                        drawRoundRect(
                            color = Color(0x88000000),
                            topLeft = Offset(railPad - 1.5f, railPad + 2f),
                            size = Size(feltRectSize.width + 3f, feltRectSize.height + 2f),
                            cornerRadius = outerRimCorner
                        )
                        drawRoundRect(
                            brush = feltBrush,
                            topLeft = feltRectTopLeft,
                            size = feltRectSize,
                            cornerRadius = feltCorner
                        )
                        drawRoundRect(
                            brush = lampHighlight,
                            topLeft = feltRectTopLeft,
                            size = feltRectSize,
                            cornerRadius = feltCorner
                        )
                        // Subtle recessed velvet rail shadow
                        drawRoundRect(
                            color = Color(0x5503110C),
                            topLeft = feltRectTopLeft,
                            size = feltRectSize,
                            cornerRadius = feltCorner,
                            style = innerShadowStroke
                        )
                        // Gold-stitched parlor oval
                        drawOval(
                            color = BluffPalette.BrassBright.copy(alpha = 0.16f),
                            topLeft = ovalTopLeft,
                            size = Size(ovalW, ovalH),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        drawRoundRect(
                            color = BluffPalette.BrassBright.copy(alpha = 0.24f),
                            topLeft = Offset(stitchInset, stitchInset),
                            size = Size(
                                (w - stitchInset * 2).coerceAtLeast(1f),
                                (h - stitchInset * 2).coerceAtLeast(1f)
                            ),
                            cornerRadius = stitchCorner,
                            style = stitchStroke
                        )
                        // Inlaid double brass bezel separating wood rail & felt
                        drawRoundRect(
                            brush = brassRailBrush,
                            topLeft = feltRectTopLeft,
                            size = feltRectSize,
                            cornerRadius = feltCorner,
                            style = outerRimStroke
                        )
                        drawRoundRect(
                            brush = edgeShade,
                            topLeft = feltRectTopLeft,
                            size = feltRectSize,
                            cornerRadius = feltCorner
                        )
                        cornerRivets.forEach { center ->
                            drawCircle(brush = rivetBrush, radius = rivetR, center = center)
                        }
                    }
                },
            content = content
        )
    }
}

/**
 * حباب گفتگوی انیمیشنی کنار/بالای صندلی بازیکنان (مثلاً: «۲ تا سرباز»، «پاس»، «بلوف!»).
 */
@Composable
fun BluffSpeechBubbleChip(
    bubble: BluffSpeechBubble,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgColor = when (bubble.kind) {
        BluffSpeechKind.CLAIM -> Color(0xF5113C2E)
        BluffSpeechKind.PASS -> Color(0xEB334155)
        BluffSpeechKind.CALL_BLUFF -> Color(0xF7B91C1C)
        BluffSpeechKind.CAUGHT_BLUFF -> Color(0xF7991B1B)
        BluffSpeechKind.TRUTH_PROVEN -> Color(0xF7047857)
        BluffSpeechKind.BURN_PILE -> Color(0xF5B45309)
        BluffSpeechKind.WON -> Color(0xF7CA8A04)
    }
    val rimColor = when (bubble.kind) {
        BluffSpeechKind.CLAIM -> BluffPalette.BrassMid.copy(alpha = 0.85f)
        BluffSpeechKind.CALL_BLUFF, BluffSpeechKind.CAUGHT_BLUFF -> Color(0xFFFCA5A5)
        BluffSpeechKind.TRUTH_PROVEN -> Color(0xFF6EE7B7)
        BluffSpeechKind.WON -> Color(0xFFFEF08A)
        else -> Color(0x88FFFFFF)
    }
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = bgColor,
        border = BorderStroke(1.dp, rimColor),
        modifier = if (compact) modifier.heightIn(max = 18.dp) else modifier
    ) {
        Text(
            text = bubble.textFa,
            style = bluffTightTextStyle(
                MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 8.5.sp else 9.5.sp,
                lineHeight = if (compact) 11.sp else 12.sp
            ),
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = if (compact) 1.5.dp else 2.5.dp
            )
        )
    }
}

/**
 * کارت صندلی فیزیکی حریف روی لبه میز مخملی:
 * - بادبزن مینیاتوری پشت کارت‌های متناسب با تعداد برگ دست حریف
 * - هاله طلایی نوبت فعال
 * - نشان اضطراری «۱ کارت مانده!» / «۲ کارت مانده!»
 * - حباب آخرین حرکت
 */
@Composable
fun BluffRivalSeatCard(
    state: BluffMatchState,
    playerId: PlayerId,
    compact: Boolean,
    landscapeCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val rawName = state.displayNameOf(playerId)
    val (shortName, isBot) = shortTabletopPlayerName(rawName, playerId)
    val cardCount = state.handCountOf(playerId)
    val isTurn = state.activePlayerId == playerId &&
        (state.phase == BluffPhase.PLAYING || state.phase == BluffPhase.FINAL_CHALLENGE)
    val isPassed = playerId in state.passedPlayerIds
    val isBotSeat = isBot || BotPlayerCatalog.isBotPlayerId(playerId)
    val bubble = state.lastSpeechBubbles[playerId]
    val isUrgentOne = cardCount == 1
    val isUrgentTwo = cardCount == 2

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val speed = LocalGameAnimationSpeed.current
    val pulseScaleState = if ((isUrgentOne || isTurn) && animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "bluffSeatPulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = if (isUrgentOne) 1.05f else 1.022f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = bluffScaledDuration(if (isUrgentOne) 540 else 900, speed),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bluffSeatPulseVal"
        )
    } else null

    val borderColor = when {
        isUrgentOne -> BluffPalette.BluffCrimson
        isTurn -> BluffPalette.BrassBright
        isPassed -> Color(0x6694A3B8)
        else -> BluffPalette.BrassMid.copy(alpha = 0.52f)
    }

    val cardBackStyle = bluffCardBackStyleResolved(
        localStyle = LocalCardBackStyle.current,
        theme = LocalJamBaziTableVisualPrefs.current.cardBackTheme
    )

    Column(
        modifier = modifier.testTag("bluff_seat_${playerId.value}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (landscapeCompact) 1.dp else 2.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(if (landscapeCompact) 10.dp else 12.dp),
            color = if (isTurn) BluffPalette.SeatSurfaceActive else BluffPalette.SeatSurface,
            border = BorderStroke(
                width = if (isTurn || isUrgentOne) 1.8.dp else 1.dp,
                color = borderColor
            ),
            modifier = Modifier
                .then(if (compact || landscapeCompact) Modifier.heightIn(max = 44.dp) else Modifier)
                .graphicsLayer {
                    if (isTurn && pulseScaleState != null) {
                        val s = pulseScaleState.value
                        scaleX = s
                        scaleY = s
                    }
                }
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (landscapeCompact) 6.dp else if (compact) 6.dp else 8.dp,
                    vertical = if (landscapeCompact) 3.dp else if (compact) 4.dp else 5.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (landscapeCompact || compact) 5.dp else 7.dp)
            ) {
                // Avatar chip
                Box(
                    modifier = Modifier
                        .size(if (landscapeCompact) 22.dp else if (compact) 24.dp else 28.dp)
                        .clip(CircleShape)
                        .background(
                            if (isTurn) BluffPalette.BrassMid.copy(alpha = 0.30f)
                            else Color(0x44FFFFFF)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isTurn) BluffPalette.BrassBright else BluffPalette.BrassMid.copy(alpha = 0.55f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBotSeat) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = if (isTurn) BluffPalette.BrassBright else Color(0xFFE2E8F0),
                            modifier = Modifier.size(if (landscapeCompact) 13.dp else 15.dp)
                        )
                    } else {
                        Text(
                            text = shortName.take(1),
                            fontSize = if (landscapeCompact) 10.sp else 11.5.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isTurn) BluffPalette.BrassBright else Color.White
                        )
                    }
                }

                // Name + status + mini fanned card backs
                Column(
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = shortName,
                            style = bluffTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = if (landscapeCompact) 9.5.sp else if (compact) 10.sp else 11.sp,
                                lineHeight = if (landscapeCompact) 12.sp else if (compact) 12.5.sp else 14.sp
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isTurn) BluffPalette.BrassBright else Color(0xFFF3EFE2),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = if (landscapeCompact) 66.dp else if (compact) 52.dp else 82.dp)
                        )
                        if (isPassed) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = Color(0xFF475569)
                            ) {
                                Text(
                                    text = "پاس",
                                    style = bluffTightTextStyle(
                                        MaterialTheme.typography.labelSmall,
                                        fontSize = 8.sp,
                                        lineHeight = 10.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MiniFannedCardBacks(
                            cardCount = cardCount,
                            backStyle = cardBackStyle,
                            compact = compact || landscapeCompact
                        )
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (isUrgentOne) BluffPalette.BluffCrimsonDeep else Color(0xCC061611),
                            border = BorderStroke(
                                0.7.dp,
                                if (isUrgentOne) Color(0xFFFCA5A5) else BluffPalette.BrassMid.copy(alpha = 0.5f)
                            ),
                            modifier = if (compact || landscapeCompact) Modifier.heightIn(max = 18.dp) else Modifier
                        ) {
                            Text(
                                text = bluffBidiIsolate(PersianDigits.format(cardCount)),
                                style = bluffTightTextStyle(
                                    MaterialTheme.typography.labelSmall,
                                    fontSize = if (landscapeCompact) 8.5.sp else 9.sp,
                                    lineHeight = 11.sp
                                ),
                                fontWeight = FontWeight.Black,
                                color = if (isUrgentOne) Color.White else BluffPalette.BrassBright,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Urgent low-card warning OR speech bubble
        when {
            isUrgentOne || isUrgentTwo -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isUrgentOne) BluffPalette.BluffCrimson else BluffPalette.TensionAmber,
                        border = BorderStroke(
                            0.9.dp,
                            if (isUrgentOne) Color(0xFFFECACA) else Color(0xFFFEF08A)
                        ),
                        modifier = Modifier
                            .then(if (compact || landscapeCompact) Modifier.heightIn(max = 18.dp) else Modifier)
                            .graphicsLayer {
                                if (isUrgentOne && pulseScaleState != null) {
                                    val s = pulseScaleState.value
                                    scaleX = s
                                    scaleY = s
                                }
                            }
                            .testTag("bluff_danger_badge_${playerId.value}")
                    ) {
                        Text(
                            text = if (isUrgentOne) {
                                "${bluffBidiIsolate("۱")} کارت مانده!"
                            } else {
                                "${bluffBidiIsolate("۲")} کارت مانده!"
                            },
                            style = bluffTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = if (landscapeCompact) 7.5.sp else 8.5.sp,
                                lineHeight = 11.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = if (isUrgentOne) Color.White else Color(0xFF281600),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    if (bubble != null && !compact) {
                        BluffSpeechBubbleChip(bubble = bubble, compact = true)
                    }
                }
            }
            bubble != null -> {
                BluffSpeechBubbleChip(bubble = bubble, compact = compact || landscapeCompact)
            }
        }
    }
}

@Composable
private fun MiniFannedCardBacks(
    cardCount: Int,
    backStyle: CardBackStyle,
    compact: Boolean
) {
    val visible = cardCount.coerceIn(0, 5)
    if (visible == 0) {
        Text(
            text = "خالی",
            fontSize = 8.sp,
            color = Color(0xFF6EE7B7),
            fontWeight = FontWeight.Bold
        )
        return
    }
    val w = if (compact) 11.dp else 13.dp
    val h = if (compact) 16.dp else 19.dp
    val step = if (compact) 5.dp else 6.dp
    val totalW = w + step * (visible - 1)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier.size(width = totalW, height = h + 2.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            val mid = (visible - 1) * 0.5f
            for (i in 0 until visible) {
                val angle = (i - mid) * 7f
                Box(
                    modifier = Modifier
                        .offset(x = step * i, y = (-if (i == visible / 2) 1.dp else 0.dp))
                        .size(width = w, height = h)
                        .graphicsLayer { rotationZ = angle }
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(Color.White)
                        .border(0.6.dp, Color(0xFF2B2B2B), RoundedCornerShape(2.5.dp))
                        .padding(0.8.dp)
                ) {
                    CardBackPatternCanvas(style = backStyle)
                }
            }
        }
    }
}

/**
 * عرصه وسط میز مخملی: پلاک موم و برنج رتبه ادعاشده + پشته کارت‌های رو‌به‌پایین نامنظم + هاله تنش.
 */
@Composable
fun BluffCenterPileArena(
    state: BluffMatchState,
    compact: Boolean = false,
    landscapeCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cardBackStyle = LocalCardBackStyle.current
    val pileCount = state.centerPileCount
    val visibleCards = pileCount.coerceIn(0, 8)
    val claimedRank = state.lastBatchClaimedRank
    val lastCount = state.lastBatchCount
    val requiredRank = state.requiredSequenceRank
    val isHighTension = pileCount >= 6
    val isCriticalTension = pileCount >= 10

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val speed = LocalGameAnimationSpeed.current
    val glowPulse = if (isHighTension && animationsEnabled) {
        val inf = rememberInfiniteTransition(label = "bluffPileTension")
        val a by inf.animateFloat(
            initialValue = 0.25f,
            targetValue = if (isCriticalTension) 0.62f else 0.45f,
            animationSpec = infiniteRepeatable(
                animation = tween(bluffScaledDuration(820, speed), easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bluffPileTensionAlpha"
        )
        a
    } else if (isHighTension) 0.36f else (pileCount.coerceAtMost(6) / 6f) * 0.22f

    val tensionColor = when {
        isCriticalTension -> BluffPalette.BluffCrimson
        isHighTension -> BluffPalette.TensionAmber
        else -> BluffPalette.BrassMid
    }

    val pileBoxW = if (landscapeCompact) 144.dp else if (compact) 110.dp else 174.dp
    val pileBoxH = if (landscapeCompact) 84.dp else if (compact) 76.dp else 122.dp
    val cardW = if (landscapeCompact) 48.dp else if (compact) 46.dp else 64.dp
    val cardH = if (landscapeCompact) 69.dp else if (compact) 66.dp else 92.dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (landscapeCompact) 4.dp else if (compact) 4.dp else 8.dp)
    ) {
        // پلاک موم لاکی و برنج ادعای فعلی / رتبه اجباری
        BluffClaimSealPlaque(
            state = state,
            claimedRank = claimedRank,
            lastCount = lastCount,
            requiredRank = requiredRank,
            compact = compact || landscapeCompact
        )

        // پشته کارت‌های رو‌به‌پایین با چرخش/افست قطعی + هاله تنش گرم
        Box(
            modifier = Modifier
                .size(width = pileBoxW, height = pileBoxH)
                .drawWithCache {
                    val glowRadius = size.maxDimension * 0.56f
                    val centerPt = Offset(size.width * 0.5f, size.height * 0.5f)
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(tensionColor, Color.Transparent),
                        center = centerPt,
                        radius = glowRadius
                    )
                    val slotW = size.width * 0.86f
                    val slotH = size.height * 0.84f
                    val slotTL = Offset((size.width - slotW) * 0.5f, (size.height - slotH) * 0.5f)
                    val slotCR = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val dashed = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                    )
                    onDrawBehind {
                        if (pileCount > 0) {
                            drawCircle(
                                brush = glowBrush,
                                radius = glowRadius,
                                center = centerPt,
                                alpha = glowPulse
                            )
                        }
                        drawRoundRect(
                            color = Color(0x3203120D),
                            topLeft = slotTL,
                            size = Size(slotW, slotH),
                            cornerRadius = slotCR
                        )
                        drawRoundRect(
                            color = tensionColor.copy(alpha = if (isHighTension) 0.65f else 0.34f),
                            topLeft = slotTL,
                            size = Size(slotW, slotH),
                            cornerRadius = slotCR,
                            style = dashed
                        )
                    }
                }
                .testTag("bluff_center_pile"),
            contentAlignment = Alignment.Center
        ) {
            if (visibleCards == 0) {
                Text(
                    text = "میز خالی است",
                    style = bluffTightTextStyle(
                        MaterialTheme.typography.labelMedium,
                        fontSize = if (landscapeCompact || compact) 10.sp else 11.5.sp,
                        lineHeight = 13.sp
                    ),
                    color = Color(0xB8F6E8C6),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            } else {
                // افست‌ها و زاویه‌های قطعی بدون تصادفی‌سازی در هر فریم
                val jitterAngles = listOf(-15f, 11f, -8f, 13f, -10f, 6f, -4f, 2f)
                val jitterX = listOf(-13f, 11f, -7f, 9f, -5f, 4f, -2f, 1f)
                val jitterY = listOf(4f, -4f, 3f, -2f, 2f, -1f, 0f, -1f)
                val scaleStep = if (landscapeCompact) 0.72f else if (compact) 0.8f else 1f
                for (i in 0 until visibleCards) {
                    StandardPlayingCardBack(
                        cardWidth = cardW,
                        cardHeight = cardH,
                        backStyle = cardBackStyle,
                        modifier = Modifier
                            .offset(
                                x = (jitterX[i] * scaleStep).dp,
                                y = (jitterY[i] * scaleStep - i * 0.5f).dp
                            )
                            .graphicsLayer { rotationZ = jitterAngles[i] }
                            .zIndex(i.toFloat())
                    )
                }

                // نشان تعداد کل کارت‌های پشته با ایزوله‌سازی BiDi
                Surface(
                    shape = CircleShape,
                    color = if (isCriticalTension) BluffPalette.BluffCrimson else BluffPalette.WaxCrimsonTop,
                    border = BorderStroke(1.5.dp, BluffPalette.BrassBright),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 2.dp)
                        .zIndex(25f)
                        .testTag("bluff_pile_count_badge")
                ) {
                    Text(
                        text = bluffBidiIsolate("${PersianDigits.format(pileCount)} کارت"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (landscapeCompact) 9.sp else 10.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(
                            horizontal = if (landscapeCompact) 6.dp else 8.dp,
                            vertical = if (landscapeCompact) 2.dp else 3.dp
                        )
                    )
                }

                // برچسب تنش بالا روی پشته بزرگ
                if (isHighTension) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCriticalTension) Color(0xEB991B1B) else Color(0xEBB45309),
                        border = BorderStroke(0.9.dp, BluffPalette.BrassBright),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 2.dp)
                            .zIndex(24f)
                            .testTag("bluff_tension_badge")
                    ) {
                        Text(
                            text = if (isCriticalTension) "تنش بحرانی!" else "پشته داغ!",
                            fontSize = if (landscapeCompact) 8.sp else 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFF8E1),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                        )
                    }
                }
            }
        }

        // در گونه صعودی و هنگام داشتن ادعای فعال، نمایش رتبه بعدی
        if (state.config.variant.isAscending && requiredRank != null && claimedRank != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xD4081C16),
                border = BorderStroke(1.dp, BluffPalette.BrassMid.copy(alpha = 0.65f))
            ) {
                Text(
                    text = "رتبه بعدی: ${requiredRank.titleFa} (${bluffBidiIsolate(requiredRank.faceBadge)})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (landscapeCompact) 9.sp else 10.sp
                    ),
                    color = Color(0xFFFFE599),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun BluffClaimSealPlaque(
    state: BluffMatchState,
    claimedRank: PlayingRank?,
    lastCount: Int,
    requiredRank: PlayingRank?,
    compact: Boolean
) {
    val sealRank = when {
        claimedRank != null && lastCount > 0 -> claimedRank
        state.config.variant.isAscending && requiredRank != null -> requiredRank
        else -> null
    }
    val hasActiveClaim = claimedRank != null && lastCount > 0

    Surface(
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        color = Color(0xEE230A11),
        border = BorderStroke(
            width = if (hasActiveClaim) 1.6.dp else 1.1.dp,
            color = if (hasActiveClaim) BluffPalette.BrassBright else BluffPalette.BrassMid.copy(alpha = 0.62f)
        ),
        modifier = Modifier
            .then(if (compact) Modifier.heightIn(max = 40.dp) else Modifier)
            .testTag("bluff_claim_medallion")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 12.dp,
                vertical = if (compact) 3.dp else 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
        ) {
            if (hasActiveClaim) {
                Image(
                    painter = painterResource(id = R.drawable.ic_bluff_mask_emblem),
                    contentDescription = "نشان ادعای بلوف",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 20.dp else 26.dp)
                )
            }
            // مهر موم لاکی و برنج با رتبه کاملاً LTR
            Box(
                modifier = Modifier
                    .size(if (compact) 26.dp else 34.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (hasActiveClaim) {
                                listOf(BluffPalette.WaxCrimsonTop, BluffPalette.WaxCrimsonDeep)
                            } else {
                                listOf(BluffPalette.BrassMid, BluffPalette.BrassDeep)
                            }
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        color = if (hasActiveClaim) BluffPalette.BrassBright else Color(0xFFFFF3C4),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = sealRank?.faceBadge ?: "?",
                        style = bluffTightTextStyle(
                            MaterialTheme.typography.labelMedium,
                            fontSize = if (compact) 11.5.sp else 14.sp,
                            lineHeight = if (compact) 13.sp else 16.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFF8E1),
                        maxLines = 1
                    )
                }
            }

            Column(horizontalAlignment = Alignment.Start) {
                when {
                    claimedRank != null && lastCount > 0 -> {
                        Text(
                            text = "ادعا: ${bluffBidiIsolate(BluffRulesEngine.formatClaimFa(lastCount, claimedRank))}",
                            style = bluffTightTextStyle(
                                MaterialTheme.typography.titleSmall,
                                fontSize = if (compact) 10.5.sp else 13.sp,
                                lineHeight = if (compact) 13.sp else 16.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = SaffronGoldLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val accusedName = state.lastBatchPlayerId?.let { state.displayNameOf(it) }
                        Text(
                            text = if (accusedName != null) {
                                "$accusedName • ${bluffBidiIsolate(BluffRulesEngine.formatClaimEn(lastCount, claimedRank))}"
                            } else {
                                bluffBidiIsolate(BluffRulesEngine.formatClaimEn(lastCount, claimedRank))
                            },
                            style = bluffTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 8.5.sp else 9.5.sp,
                                lineHeight = if (compact) 11.sp else 12.sp
                            ),
                            color = Color(0xFFD6EADF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    state.config.variant.isAscending && requiredRank != null -> {
                        Text(
                            text = "رتبه اجباری: ${requiredRank.titleFa}",
                            style = bluffTightTextStyle(
                                MaterialTheme.typography.titleSmall,
                                fontSize = if (compact) 10.5.sp else 12.5.sp,
                                lineHeight = if (compact) 13.sp else 16.sp
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = SaffronGoldLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "دور صعودی (${bluffBidiIsolate(requiredRank.faceBadge)})",
                            style = bluffTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 8.5.sp else 9.5.sp,
                                lineHeight = if (compact) 11.sp else 12.sp
                            ),
                            color = Color(0xFFD6EADF),
                            maxLines = 1
                        )
                    }
                    else -> {
                        Text(
                            text = if (compact) "انتخاب رتبه آزاد" else "دور تازه — انتخاب رتبه آزاد",
                            style = bluffTightTextStyle(
                                MaterialTheme.typography.titleSmall,
                                fontSize = if (compact) 10.5.sp else 12.5.sp,
                                lineHeight = if (compact) 13.sp else 16.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE7F5EE),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (compact) "رتبه را از نوار انتخاب کنید" else "رتبه مورد ادعا را از نوار عاج انتخاب کنید",
                            style = bluffTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 8.sp else 9.sp,
                                lineHeight = if (compact) 10.5.sp else 12.sp
                            ),
                            color = Color(0xFFB5D8C9),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * نمایش دراماتیک رو شدن آخرین دسته هنگام اعلام «بلوف!» با چرخش سه‌بعدی پله‌ای (`Card3DFlip`).
 * - کارت‌های منطبق: هاله سبز زمردی + نشان ✓
 * - کارت‌های بلوف (نامنطبق): هاله قرمز درخشان تپنده + نشان «دروغ!»
 * - سازگار با هر دو حالت Portrait و Landscape (`maxHeight < 440.dp`).
 */
@Composable
fun BluffRevealOverlay(
    outcome: BluffRevealOutcome,
    challengerName: String,
    accusedName: String,
    onContinueClick: () -> Unit,
    compactLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val soundEnabled = LocalJamBaziFeedback.current?.soundEnabled != false
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val speed = LocalGameAnimationSpeed.current
    val backStyle = LocalCardBackStyle.current
    val flippedFlags = remember(outcome, animationsEnabled) {
        mutableStateListOf<Boolean>().apply {
            repeat(outcome.revealedCards.size) { add(!animationsEnabled) }
        }
    }
    val pulseScaleState = if (animationsEnabled) {
        val pulseTransition = rememberInfiniteTransition(label = "bluffRevealPulse")
        pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = bluffScaledDuration(480, speed),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bluffCardPulse"
        )
    } else null

    LaunchedEffect(outcome, animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        val stepDelay = bluffScaledDuration(210, speed).toLong()
        for (idx in outcome.revealedCards.indices) {
            delay(stepDelay)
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
    val bannerTitleFa = if (outcome.wasBluff) "دروغ گفت! بلوفش لو رفت!" else "راست گفت! ادعا درست بود!"
    val stampLabelFa = if (outcome.wasBluff) "بلوف لو رفت!" else "راست گفته بود!"
    val cardCountToken = bluffBidiIsolate("${PersianDigits.format(outcome.pickedUpCount)} کارت")
    val bannerSubFa = if (outcome.wasBluff) {
        "$accusedName کل $cardCountToken را برمی‌دارد!"
    } else {
        "$challengerName کل $cardCountToken را برمی‌دارد!"
    }
    val revealCardW = if (compactLandscape) 54.dp else 64.dp
    val revealCardH = if (compactLandscape) 78.dp else 92.dp
    val flipDuration = bluffScaledDuration(500, speed)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD1040C09))
            .testTag("bluff_reveal_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // لایه پس‌زمینه قابل‌کلیک جدا از Surface تا درخت معنایی کارت و بنر نتیجه ادغام نشود.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onContinueClick)
        )
        Surface(
            shape = RoundedCornerShape(if (compactLandscape) 18.dp else 22.dp),
            color = Color(0xF71E0910),
            border = BorderStroke(
                width = 2.dp,
                color = if (outcome.wasBluff) BluffPalette.BluffCrimson else BluffPalette.TruthEmerald
            ),
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .widthIn(min = 260.dp, max = if (compactLandscape) 540.dp else 390.dp)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (compactLandscape) 16.dp else 14.dp,
                    vertical = if (compactLandscape) 10.dp else 12.dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 10.dp)
            ) {
                // تیتر مهرشده نتیجه چالش
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(bannerBg)
                        .border(
                            width = 1.dp,
                            color = if (outcome.wasBluff) Color(0xFFFCA5A5) else Color(0xFF6EE7B7),
                            shape = RoundedCornerShape(13.dp)
                        )
                        .padding(
                            vertical = if (compactLandscape) 6.dp else 8.dp,
                            horizontal = 10.dp
                        )
                        .testTag("bluff_reveal_verdict_banner"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (outcome.wasBluff) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_bluff_caught_stamp),
                                contentDescription = stampLabelFa,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(if (compactLandscape) 26.dp else 30.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = stampLabelFa,
                                tint = Color.White,
                                modifier = Modifier.size(if (compactLandscape) 20.dp else 22.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = bannerTitleFa,
                                style = bluffTightTextStyle(
                                    MaterialTheme.typography.titleMedium,
                                    fontSize = if (compactLandscape) 14.5.sp else 15.5.sp,
                                    lineHeight = if (compactLandscape) 19.sp else 20.sp
                                ),
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ادعا: ${bluffBidiIsolate(BluffRulesEngine.formatClaimFa(outcome.revealedCards.size, outcome.claimedRank))} توسط $accusedName",
                                style = bluffTightTextStyle(
                                    MaterialTheme.typography.labelMedium,
                                    fontSize = if (compactLandscape) 10.sp else 11.sp,
                                    lineHeight = if (compactLandscape) 13.sp else 15.sp
                                ),
                                color = Color(0xFFFFF3CC),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // کارت‌های رو‌شده با قاب معنایی زمردی/قرمز
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (compactLandscape) 10.dp else 8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        outcome.revealedCards.forEachIndexed { idx, card ->
                            val isFaceUp = flippedFlags.getOrElse(idx) { false }
                            val isTruth = outcome.isCardTruthful(card)
                            val highlight = if (isTruth) BluffPalette.TruthEmerald else BluffPalette.BluffCrimson
                            Box(
                                modifier = Modifier
                                    .testTag("bluff_reveal_card_$idx")
                                    .graphicsLayer {
                                        if (isFaceUp && !isTruth && pulseScaleState != null) {
                                            val s = pulseScaleState.value
                                            scaleX = s
                                            scaleY = s
                                        }
                                    }
                            ) {
                                Card3DFlip(
                                    isFaceUp = isFaceUp,
                                    flipDurationMs = flipDuration,
                                    backContent = {
                                        StandardPlayingCardBack(
                                            cardWidth = revealCardW,
                                            cardHeight = revealCardH,
                                            backStyle = backStyle
                                        )
                                    },
                                    frontContent = {
                                        StandardPlayingCardFace(
                                            card = card,
                                            cardWidth = revealCardW,
                                            cardHeight = revealCardH,
                                            highlightTint = highlight,
                                            specialTagFa = if (isTruth) "✓ راست" else "دروغ!"
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = bannerSubFa,
                    style = bluffTightTextStyle(
                        MaterialTheme.typography.bodyMedium,
                        fontSize = if (compactLandscape) 11.5.sp else 13.sp,
                        lineHeight = if (compactLandscape) 15.sp else 17.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF3F8F5),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                BeveledGameButton(
                    text = "ادامه بازی",
                    onClick = onContinueClick,
                    topColor = if (outcome.wasBluff) Color(0xFFDC2626) else BluffPalette.TruthEmerald,
                    bottomLipColor = if (outcome.wasBluff) BluffPalette.BluffCrimsonDeep else BluffPalette.TruthEmeraldDeep,
                    contentPadding = PaddingValues(
                        horizontal = 16.dp,
                        vertical = if (compactLandscape) 6.dp else 10.dp
                    ),
                    modifier = Modifier
                        .fillMaxWidth(if (compactLandscape) 0.56f else 1f)
                        .testTag("bluff_reveal_continue_btn")
                )
            }
        }
    }
}

/**
 * نوار انتخاب رتبه (آس تا شاه) به سبک مدالیون‌های عاج و برنج برجسته برای شروع دور جدید.
 * - در عرض‌های باریک (`compactTwoRow = true`): چیدمان متوازن دو ردیفه بدون سرریز افقی.
 */
@Composable
fun BluffRankSelectorStrip(
    availableRanks: List<PlayingRank>,
    selectedRank: PlayingRank,
    onSelectRank: (PlayingRank) -> Unit,
    compactTwoRow: Boolean = false,
    landscapeCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bluff_rank_selector"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (landscapeCompact) 2.dp else 3.dp)
    ) {
        if (!landscapeCompact && !compactTwoRow) {
            Text(
                text = "رتبه ادعای دور جدید:",
                style = bluffTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp
                ),
                color = BluffPalette.BrassBright,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            if (compactTwoRow && availableRanks.size > 7) {
                val splitIdx = (availableRanks.size + 1) / 2
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RankMedallionRow(
                        ranks = availableRanks.subList(0, splitIdx),
                        selectedRank = selectedRank,
                        onSelectRank = onSelectRank,
                        compact = true
                    )
                    RankMedallionRow(
                        ranks = availableRanks.subList(splitIdx, availableRanks.size),
                        selectedRank = selectedRank,
                        onSelectRank = onSelectRank,
                        compact = true
                    )
                }
            } else {
                RankMedallionRow(
                    ranks = availableRanks,
                    selectedRank = selectedRank,
                    onSelectRank = onSelectRank,
                    compact = landscapeCompact
                )
            }
        }
    }
}

@Composable
private fun RankMedallionRow(
    ranks: List<PlayingRank>,
    selectedRank: PlayingRank,
    onSelectRank: (PlayingRank) -> Unit,
    compact: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 3.5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ranks.forEach { rank ->
            val isSelected = rank == selectedRank
            val shape = RoundedCornerShape(if (compact) 6.dp else 8.dp)
            Box(
                modifier = Modifier
                    .height(if (compact) 22.dp else 26.dp)
                    .widthIn(min = if (compact) 24.dp else 26.dp)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            if (isSelected) {
                                listOf(BluffPalette.BrassBright, SaffronGold, Color(0xFFB4781A))
                            } else {
                                listOf(BluffPalette.IvoryTop, BluffPalette.IvoryMid, BluffPalette.IvoryBottom)
                            }
                        )
                    )
                    .border(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) Color.White else BluffPalette.BrassDeep.copy(alpha = 0.85f),
                        shape = shape
                    )
                    .clickable { onSelectRank(rank) }
                    .padding(horizontal = if (compact) 5.dp else 6.5.dp)
                    .testTag("bluff_rank_${rank.wireCode}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.faceBadge,
                    style = bluffTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 10.sp else 11.sp,
                        lineHeight = if (compact) 12.sp else 13.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = if (isSelected) Color(0xFF281702) else BluffPalette.IvoryInk,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BluffAlertPulseWrapper(
    isPulsing: Boolean,
    content: @Composable (Modifier) -> Unit
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    if (!isPulsing || !animationsEnabled) {
        content(Modifier)
        return
    }
    val speed = LocalGameAnimationSpeed.current
    val inf = rememberInfiniteTransition(label = "bluffBtnPulse")
    val scale by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = bluffScaledDuration(620, speed),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bluffBtnScale"
    )
    content(Modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    })
}

/**
 * پنجره پایان بازی بلوف — فشرده، لوکس و کاملاً سازگار با Landscape (هم‌تراز با کهربا ۶۷، دبرنا ۶۹ و نبرد دریایی ۷۰).
 * - نمایش رده‌بندی کامل بازیکنان (۲ تا ۶ نفر) با ایزوله‌سازی BiDi همه اعداد
 * - نمایش خلاصه دست (گونه بازی، تعداد دورها و کارت‌های سوخته)
 * - دکمه‌های کنار هم «دست دوباره» و «خروج»
 */
@Composable
fun BluffVictoryDialog(
    state: BluffMatchState,
    viewerPlayerId: PlayerId,
    onRematch: (() -> Unit)?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWinner = state.winnerPlayerId == viewerPlayerId
    val winnerName = state.winnerPlayerId?.let { state.displayNameOf(it) } ?: "برنده"
    val borderColor = if (isWinner) BluffPalette.BrassBright else BluffPalette.BrassMid
    val standings: List<PlayerMatchStanding> = remember(state) {
        state.standings.ifEmpty {
            state.seatOrder
                .sortedBy { state.handCountOf(it) }
                .mapIndexed { idx, pid ->
                    PlayerMatchStanding(
                        playerId = pid,
                        totalScore = (52 - state.handCountOf(pid)).coerceAtLeast(0),
                        rank = idx + 1
                    )
                }
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xF71E0A11),
                border = BorderStroke(2.dp, borderColor),
                modifier = modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(min = 290.dp, max = 520.dp)
                    .testTag("bluff_results_overlay")
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header crest + winner banner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(borderColor.copy(alpha = 0.22f))
                                .border(1.dp, borderColor.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = BluffPalette.BrassBright,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = if (isWinner) "پیروزی درخشان!" else "پایان بازی بلوف",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                color = BluffPalette.BrassBright,
                                maxLines = 1
                            )
                            Text(
                                text = "قهرمان میز: $winnerName",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE7F5EE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Match telemetry strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        BluffSummaryChip(
                            label = state.config.variant.titleFa,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        BluffSummaryChip(
                            label = "دور: ${bluffBidiIsolate(PersianDigits.format(state.roundNumber))}"
                        )
                        if (state.burnedCardCount > 0) {
                            BluffSummaryChip(
                                label = "سوخته: ${bluffBidiIsolate(PersianDigits.format(state.burnedCardCount))}"
                            )
                        }
                    }

                    // Full rankings
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 210.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        standings.forEach { st ->
                            val isWinnerRow = st.playerId == state.winnerPlayerId
                            val isLocal = st.playerId == viewerPlayerId
                            val cardsLeft = state.handCountOf(st.playerId)
                            val medal = when (st.rank) {
                                1 -> "🥇"
                                2 -> "🥈"
                                3 -> "🥉"
                                else -> bluffBidiIsolate("${PersianDigits.format(st.rank)}.")
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isWinnerRow -> Color(0x38F59E0B)
                                    isLocal -> Color(0x2810B981)
                                    else -> Color(0x18FFFFFF)
                                },
                                border = BorderStroke(
                                    width = if (isWinnerRow || isLocal) 1.2.dp else 0.7.dp,
                                    color = when {
                                        isWinnerRow -> BluffPalette.BrassBright
                                        isLocal -> BluffPalette.TruthEmerald.copy(alpha = 0.8f)
                                        else -> Color(0x2AFFFFFF)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$medal ${state.displayNameOf(st.playerId)}",
                                        fontSize = 12.sp,
                                        fontWeight = if (isWinnerRow || isLocal) FontWeight.Black else FontWeight.SemiBold,
                                        color = if (isWinnerRow) BluffPalette.BrassBright else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (isWinnerRow) {
                                            "قهرمان بلوف!"
                                        } else {
                                            "${bluffBidiIsolate("${PersianDigits.format(cardsLeft)} کارت")} مانده"
                                        },
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isWinnerRow) BluffPalette.BrassBright else Color(0xFFCDE2D8),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Side-by-side "دست دوباره" + "خروج" buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onRematch != null) {
                            BeveledGameButton(
                                text = "دست دوباره",
                                icon = Icons.Filled.Refresh,
                                onClick = onRematch,
                                topColor = BluffPalette.TruthEmerald,
                                bottomLipColor = BluffPalette.TruthEmeraldDeep,
                                cornerRadius = 11.dp,
                                lipDepth = 4.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("bluff_victory_rematch_btn")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = BluffPalette.SlateCard,
                            border = BorderStroke(1.2.dp, BluffPalette.SlateBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable(onClick = onExit)
                                .testTag("bluff_victory_exit_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "خروج",
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BluffTactileButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    lipDepth: Dp = 3.5.dp,
    topColor: Color = BluffPalette.TruthEmerald,
    bottomLipColor: Color = BluffPalette.TruthEmeraldDeep,
    rimColor: Color? = null,
    contentColor: Color = Color.White,
    icon: ImageVector? = null,
    fontSize: TextUnit = 12.5.sp
) {
    val shape = RoundedCornerShape(11.dp)
    val effectiveTop = if (enabled) topColor else Color(0xFF475569)
    val effectiveLip = if (enabled) bottomLipColor else Color(0xFF283342)
    val effectiveRim = if (enabled) (rimColor ?: Color.White.copy(alpha = 0.25f)) else Color(0x28FFFFFF)
    val effectiveText = if (enabled) contentColor else Color.White.copy(alpha = 0.62f)
    val faceBrush = remember(effectiveTop) {
        val hi = Color(
            red = (effectiveTop.red + (1f - effectiveTop.red) * 0.22f).coerceIn(0f, 1f),
            green = (effectiveTop.green + (1f - effectiveTop.green) * 0.22f).coerceIn(0f, 1f),
            blue = (effectiveTop.blue + (1f - effectiveTop.blue) * 0.22f).coerceIn(0f, 1f),
            alpha = 1f
        )
        Brush.verticalGradient(listOf(hi, effectiveTop))
    }

    Box(
        modifier = modifier
            .height(height + lipDepth)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .background(effectiveLip, shape)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.TopCenter)
                .background(faceBrush, shape)
                .border(BorderStroke(if (rimColor != null && enabled) 1.3.dp else 0.8.dp, effectiveRim), shape),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = effectiveText,
                        modifier = Modifier.size(if (height <= 36.dp) 14.dp else 16.dp)
                    )
                }
                Text(
                    text = text,
                    color = effectiveText,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BluffSummaryChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xAA06140F),
        border = BorderStroke(0.8.dp, BluffPalette.BrassMid.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFECC2),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
