package com.example.ui.carddeck

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.governance.PlayerId
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.activeTurnGlow
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.UnoCardOnColor
import com.example.ui.theme.PersianCarpetCrimsonDeep
import com.example.ui.theme.PersianCarpetCrimsonLight
import com.example.ui.theme.PersianCarpetGoldThread
import com.example.ui.theme.PersianCarpetIndigoSpandrel
import com.example.ui.theme.PersianCarpetIndigoToranj
import com.example.ui.theme.PersianCarpetIvoryThread
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBackIndigo
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.UnoCardIvoryRim
import com.example.ui.theme.UnoFlipDarkArenaBack
import com.example.ui.theme.UnoFlipDarkArenaRim
import com.example.ui.theme.UnoObsidianBack
import com.example.ui.theme.UnoPurpleVivid
import com.example.ui.theme.UnoRedVivid
import com.example.ui.theme.UnoYellowVivid
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * سطح میز بازی با طرح اصیل فرش ایرانی (لاکی و لاجوردی با ترنج مرکزی، لچک‌های گوشه و حاشیه سنتی)
 * و حجاب کنتراست ملایم در مرکز برای خوانایی کامل کارت‌های عاجی در هر دو تم روشن و تاریک.
 */
@Composable
fun PersianCarpetTableSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val glassFill = if (isDark) Color(0x520E1422) else Color(0x47FFFDF7)
    val goldThread = PersianCarpetGoldThread
    val ivoryThread = PersianCarpetIvoryThread

    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, goldThread.copy(alpha = 0.52f)),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@drawBehind

                    // حجاب شیشه‌ای نیمه‌شفاف تا تصویر تمام‌صفحه بازی به‌وضوح زیر میز دیده شود
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glassFill,
                                if (isDark) Color(0x70090D18) else Color(0x5EF6F1E6)
                            ),
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = maxOf(w, h) * 0.72f
                        )
                    )

                    val innerInset = 10.dp.toPx()
                    drawRoundRect(
                        color = goldThread.copy(alpha = 0.38f),
                        topLeft = Offset(innerInset, innerInset),
                        size = Size((w - innerInset * 2).coerceAtLeast(0f), (h - innerInset * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 1.1.dp.toPx())
                    )
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    drawCircle(
                        color = ivoryThread.copy(alpha = if (isDark) 0.16f else 0.24f),
                        radius = minOf(w, h) * 0.24f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )
                },
            content = content
        )
    }
}

/**
 * میز دایره‌ای/شعاعی پرانرژی برای «اونو» با تغییر رنگ نرم بر اساس رنگ فعال،
 * حالت شب UNO Flip و کمان‌های برجسته جهت گردش ساعت‌گرد / پادساعت‌گرد.
 */
@Composable
fun UnoRadialPartyTable(
    activeRingColor: Color,
    isClockwise: Boolean,
    isDarkFlipSide: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val animatedCore by animateColorAsState(
        targetValue = if (isDarkFlipSide) UnoFlipDarkArenaBack else activeRingColor,
        animationSpec = tween(durationMillis = 320),
        label = "unoTableCore"
    )
    val animatedRim by animateColorAsState(
        targetValue = activeRingColor,
        animationSpec = tween(durationMillis = 320),
        label = "unoTableRim"
    )

    val centerColor = if (isDarkFlipSide) {
        UnoFlipDarkArenaBack.copy(alpha = 0.48f)
    } else if (isDark) {
        animatedCore.copy(alpha = 0.22f)
    } else {
        animatedCore.copy(alpha = 0.16f)
    }
    val edgeColor = if (isDarkFlipSide) {
        Color(0x550E081B)
    } else if (isDark) {
        Color(0x450E1422)
    } else {
        Color(0x35FFFDF7)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind
                val cx = w * 0.5f
                val cy = h * 0.5f
                val radius = maxOf(w, h) * 0.62f

                // هاله نوری شعاعی باز بدون کادر مستطیلی سخت
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedRim.copy(alpha = if (isDarkFlipSide) 0.34f else 0.24f),
                            centerColor.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )

                // حلقه مرکزی و کمان‌های جهت چرخش ساعت‌گرد / پادساعت‌گرد پیرامون کارت‌های وسط
                val orbitDiameter = minOf(w * 0.78f, h * 0.86f).coerceAtLeast(136.dp.toPx())
                val orbitLeft = cx - orbitDiameter / 2f
                val orbitTop = cy - orbitDiameter / 2f
                val arrowColor = if (isDarkFlipSide) UnoFlipDarkArenaRim.copy(alpha = 0.88f) else animatedRim.copy(alpha = 0.86f)
                val strokeW = 3.2.dp.toPx()

                drawCircle(
                    color = arrowColor.copy(alpha = 0.18f),
                    radius = orbitDiameter / 2f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // دو کمان متقارن دور دسته وسط با سرپیکان واضح
                val arcConfigs = listOf(-42f to 84f, 138f to 84f)
                arcConfigs.forEach { (startDeg, sweepDeg) ->
                    drawArc(
                        color = arrowColor,
                        startAngle = startDeg,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = Offset(orbitLeft, orbitTop),
                        size = Size(orbitDiameter, orbitDiameter),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    val tipDeg = if (isClockwise) startDeg + sweepDeg else startDeg
                    val tangentSign = if (isClockwise) 1.0 else -1.0
                    val rad = tipDeg * (PI / 180.0)
                    val r = orbitDiameter / 2f
                    val tx = cx + (cos(rad) * r).toFloat()
                    val ty = cy + (sin(rad) * r).toFloat()
                    val tangentAngle = rad + tangentSign * (PI / 2.0)
                    val arrowLen = 9.dp.toPx()
                    val spread = 0.55
                    val p1x = tx - (cos(tangentAngle - spread) * arrowLen).toFloat()
                    val p1y = ty - (sin(tangentAngle - spread) * arrowLen).toFloat()
                    val p2x = tx - (cos(tangentAngle + spread) * arrowLen).toFloat()
                    val p2y = ty - (sin(tangentAngle + spread) * arrowLen).toFloat()
                    val headPath = Path().apply {
                        moveTo(tx, ty)
                        lineTo(p1x, p1y)
                        lineTo(p2x, p2y)
                        close()
                    }
                    drawPath(headPath, arrowColor)
                }
                },
        content = content
    )
}

/**
 * چیدمان بادبزنی و هم‌پوشان کارت‌های دست بازیکن بدون اسکرول افقی برای دست‌های معمول.
 * کارت انتخاب‌شده با zIndex بالاتر روی همسایه‌ها می‌آید تا لمس و دید آن کاملاً بی‌نقص باشد.
 */
@Composable
fun <T> FannedCardsRow(
    items: List<T>,
    cardWidth: Dp,
    cardHeight: Dp,
    isSelected: (T) -> Boolean,
    modifier: Modifier = Modifier,
    isPlayable: (T) -> Boolean = { false },
    liftHeadroom: Dp = 18.dp,
    maxFanAngleDeg: Float = 7.5f,
    maxStepFraction: Float = 1.08f,
    forceLtrFan: Boolean = false,
    preserveLtrNaturalZOrder: Boolean = false,
    minStep: Dp = 14.dp,
    itemKey: ((T) -> Any)? = null,
    cardContent: @Composable (index: Int, item: T) -> Unit
) {
    if (items.isEmpty()) return

    val fanBody: @Composable () -> Unit = {
        BoxWithConstraints(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val count = items.size
            val availableWidth = maxWidth - 8.dp
            val maxStep = (cardWidth * maxStepFraction).coerceAtLeast(24.dp)
            val step = if (count <= 1) {
                0.dp
            } else {
                val rawFitStep = (availableWidth - cardWidth) / (count - 1)
                rawFitStep.coerceIn(minStep, maxStep)
            }
            val totalSpanWidth = cardWidth + step * (count - 1).coerceAtLeast(0)
            val containerWidth = totalSpanWidth.coerceAtMost(availableWidth)
            val midIndex = (count - 1) / 2f
            val fanStepDeg = if (count <= 1) 0f else (maxFanAngleDeg * 2f / (count - 1).coerceAtLeast(1)).coerceAtMost(4.5f)
            val arcDropMax = if (count <= 2) 0.dp else 5.dp

            val bottomHeadroom = 4.dp

            Box(
                modifier = Modifier
                    .size(width = containerWidth, height = cardHeight + liftHeadroom + arcDropMax + bottomHeadroom),
                contentAlignment = Alignment.BottomStart
            ) {
                items.forEachIndexed { idx, item ->
                    val stableKey = itemKey?.invoke(item) ?: idx
                    key(stableKey) {
                        val selected = isSelected(item)
                        val playable = isPlayable(item)
                        val delta = idx - midIndex
                        val normalized = if (midIndex <= 0f) 0f else delta / midIndex
                        val fanAngle = if (selected) 0f else delta * fanStepDeg
                        val arcOffsetY = if (selected) 0.dp else (arcDropMax * (abs(normalized) * abs(normalized)))
                        val extraSelectedLift = if (selected && preserveLtrNaturalZOrder) (liftHeadroom * 0.45f) else 0.dp
                        val xOffset = if (count == 1) {
                            ((containerWidth - cardWidth) / 2f).coerceAtLeast(0.dp)
                        } else {
                            step * idx
                        }
                        val cardZIndex = when {
                            preserveLtrNaturalZOrder -> idx.toFloat()
                            selected -> (count * 2 + 40).toFloat()
                            playable -> (count + 10 + idx).toFloat()
                            else -> idx.toFloat()
                        }

                        Box(
                            modifier = Modifier
                                .offset(x = xOffset, y = -(arcDropMax - arcOffsetY) - bottomHeadroom - extraSelectedLift)
                                .zIndex(cardZIndex)
                                .graphicsLayer {
                                    rotationZ = fanAngle
                                }
                        ) {
                            cardContent(idx, item)
                        }
                    }
                }
            }
        }
    }

    if (forceLtrFan) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            fanBody()
        }
    } else {
        fanBody()
    }
}

/**
 * نمایش مینیاتوری پشت‌کارت‌های بادبزنی حریفان (بدون افشای هیچ کارتی).
 */
@Composable
fun FannedMiniatureCardBacks(
    cardCount: Int,
    isUnoStyle: Boolean = false,
    isDarkFlipSide: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visibleCount = cardCount.coerceIn(0, 4)
    if (visibleCount == 0) {
        Text(
            text = "۰",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    val backColor = when {
        isUnoStyle && isDarkFlipSide -> UnoFlipDarkArenaBack
        isUnoStyle -> UnoObsidianBack
        else -> PlayingCardBackIndigo
    }
    val borderColor = when {
        isUnoStyle && isDarkFlipSide -> UnoFlipDarkArenaRim
        isUnoStyle -> UnoCardIvoryRim
        else -> PlayingCardBackGoldTrim
    }
    val accentColor = when {
        isUnoStyle && isDarkFlipSide -> UnoPurpleVivid
        isUnoStyle -> UnoRedVivid
        else -> PlayingCardBackGoldTrim
    }

    val cardBackStyle = LocalCardBackStyle.current
    val miniW = 14.dp
    val miniH = 20.dp
    val step = 6.dp
    val totalW = miniW + step * (visibleCount - 1)
    val mid = (visibleCount - 1) / 2f

    Box(
        modifier = modifier.size(width = totalW + 4.dp, height = miniH + 3.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        for (i in 0 until visibleCount) {
            val angle = (i - mid) * 7f
            if (!isUnoStyle) {
                Box(
                    modifier = Modifier
                        .offset(x = step * i + 2.dp, y = (-1).dp)
                        .zIndex(i.toFloat())
                        .graphicsLayer { rotationZ = angle }
                        .size(width = miniW, height = miniH)
                        .clip(RoundedCornerShape(3.dp))
                        .background(PlayingCardIvoryFace)
                        .border(0.8.dp, Color(0xFFD0C5B0), RoundedCornerShape(3.dp))
                        .padding(1.2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(2.dp))
                    ) {
                        CardBackPatternCanvas(style = cardBackStyle)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .offset(x = step * i + 2.dp, y = (-1).dp)
                        .zIndex(i.toFloat())
                        .graphicsLayer { rotationZ = angle }
                        .size(width = miniW, height = miniH)
                        .clip(RoundedCornerShape(3.dp))
                        .background(backColor)
                        .border(1.dp, borderColor.copy(alpha = 0.85f), RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 7.dp, height = 4.dp)
                            .graphicsLayer { rotationZ = -20f }
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.9f))
                            .border(0.6.dp, if (!isDarkFlipSide) UnoYellowVivid else borderColor, CircleShape)
                    )
                }
            }
        }
    }
}

/**
 * چیدمان پیرامونی صندلی حریفان در بالای میز (متناسب با تعداد بازیکنان و صفحه‌های فشرده).
 */
@Composable
fun TabletopOpponentsPerimeter(
    opponentCount: Int,
    modifier: Modifier = Modifier,
    itemContent: @Composable (index: Int, modifier: Modifier) -> Unit
) {
    if (opponentCount <= 0) return

    when {
        opponentCount == 1 -> {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                itemContent(0, Modifier)
            }
        }
        opponentCount <= 3 -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top
            ) {
                for (i in 0 until opponentCount) {
                    itemContent(i, Modifier.weight(1f, fill = false))
                }
            }
        }
        else -> {
            val rows = (0 until opponentCount).toList().chunked(3)
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { rowIndices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Top
                    ) {
                    rowIndices.forEach { idx ->
                            itemContent(idx, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

data class PeripheralSeatPartition<T>(
    val rightSeat: T?,
    val topArcSeats: List<T>,
    val leftSeat: T?
)

fun shortTabletopPlayerName(rawName: String, playerId: PlayerId): Pair<String, Boolean> {
    val isBot = BotPlayerCatalog.isBotPlayerId(playerId) || rawName.contains("(ربات)")
    val cleaned = rawName
        .replace("(ربات)", "")
        .trim()
        .ifEmpty { playerId.value.take(6) }
    return cleaned to isBot
}

fun rotateOpponentsFromLocal(seatOrder: List<PlayerId>, localId: PlayerId): List<PlayerId> {
    val idx = seatOrder.indexOf(localId)
    return if (idx >= 0) {
        (1 until seatOrder.size).map { offset ->
            seatOrder[(idx + offset) % seatOrder.size]
        }
    } else {
        seatOrder.filter { it != localId }
    }
}

/**
 * توزیع متوازن ۲ تا ۱۰ بازیکن در لبه‌های صفحه بدون شلوغی:
 * - ۲ نفر: ۱ حریف در بالا
 * - ۳ نفر: ۲ حریف در کمان بالا
 * - ۴ نفر: راست، بالا، چپ
 * - ۵ تا ۱۰ نفر: راست، چپ و بقیه در قوس بالای میز
 */
fun <T> partitionPeripheralOpponents(opponents: List<T>): PeripheralSeatPartition<T> = when (opponents.size) {
    0 -> PeripheralSeatPartition(null, emptyList(), null)
    1 -> PeripheralSeatPartition(null, listOf(opponents[0]), null)
    2 -> PeripheralSeatPartition(null, listOf(opponents[1], opponents[0]), null)
    3 -> PeripheralSeatPartition(opponents[0], listOf(opponents[1]), opponents[2])
    else -> PeripheralSeatPartition(
        rightSeat = opponents.first(),
        topArcSeats = opponents.subList(1, opponents.lastIndex),
        leftSeat = opponents.last()
    )
}

fun peripheralSeatAnchorNorm(
    actorId: PlayerId,
    localId: PlayerId,
    opponents: List<PlayerId>
): Offset {
    if (actorId == localId) return Offset(0.50f, 0.86f)
    val part = partitionPeripheralOpponents(opponents)
    if (part.rightSeat == actorId) return Offset(0.95f, 0.45f)
    if (part.leftSeat == actorId) return Offset(0.05f, 0.45f)
    val topIdx = part.topArcSeats.indexOf(actorId)
    if (topIdx >= 0) {
        val frac = (topIdx + 0.5f) / part.topArcSeats.size.coerceAtLeast(1)
        return Offset(0.18f + 0.64f * frac, 0.06f)
    }
    return Offset(0.50f, 0.06f)
}

fun Modifier.rotatedSeatBoundsLayout(degrees: Float): Modifier =
    this.layout { measurable, constraints ->
        val placeable = measurable.measure(
            Constraints(
                minWidth = 0,
                maxWidth = constraints.maxHeight,
                minHeight = 0,
                maxHeight = constraints.maxWidth
            )
        )
        layout(placeable.height, placeable.width) {
            placeable.placeWithLayer(
                x = (placeable.height - placeable.width) / 2,
                y = (placeable.width - placeable.height) / 2
            ) {
                rotationZ = degrees
            }
        }
    }

@Composable
fun ClassicUnoMiniBackCard(
    cardWidth: Dp,
    cardHeight: Dp,
    isDarkFlipSide: Boolean,
    modifier: Modifier = Modifier
) {
    val backColor = if (isDarkFlipSide) UnoFlipDarkArenaBack else UnoObsidianBack
    val ovalColor = if (isDarkFlipSide) UnoPurpleVivid else UnoRedVivid
    val rimAccent = if (isDarkFlipSide) UnoFlipDarkArenaRim else UnoYellowVivid
    val shape = RoundedCornerShape(5.dp)

    Box(
        modifier = modifier
            .size(width = cardWidth, height = cardHeight)
            .clip(shape)
            .background(Color.White)
            .border(0.8.dp, Color(0xFF282B33), shape)
            .padding(2.dp)
            .clip(RoundedCornerShape(3.5.dp))
            .background(backColor),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = cardWidth * 0.72f, height = cardHeight * 0.44f)
                .graphicsLayer { rotationZ = -22f }
                .clip(CircleShape)
                .background(ovalColor)
                .border(0.8.dp, rimAccent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (cardWidth >= 26.dp) {
                Text(
                    text = "UNO",
                    fontSize = (cardWidth.value * 0.22f).coerceIn(6f, 10f).sp,
                    fontWeight = FontWeight.Black,
                    color = rimAccent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun TabletopTopPeripheralSeat(
    playerId: PlayerId,
    rawName: String,
    avatarToken: String?,
    cardCount: Int,
    isTurn: Boolean,
    isUnoStyle: Boolean,
    isDarkFlipSide: Boolean,
    compactMode: Boolean,
    denseArc: Boolean,
    seatTag: String,
    modifier: Modifier = Modifier,
    scoreSuffix: String? = null,
    statusBadgeText: String? = null,
    statusBadgeColor: Color = Color(0xFFD32F2F),
    isEliminated: Boolean = false,
    eliminatedTag: String? = null,
    catchButtonTag: String? = null,
    catchButtonLabel: String? = null,
    onCatchClick: (() -> Unit)? = null
) {
    val (shortName, isBot) = shortTabletopPlayerName(rawName, playerId)
    val backStyle = LocalCardBackStyle.current
    val visibleBacks = if (isEliminated) 0 else cardCount.coerceIn(0, if (denseArc) 3 else 4)
    val cardW = when {
        denseArc && compactMode -> 24.dp
        denseArc -> 28.dp
        compactMode -> 32.dp
        else -> 42.dp
    }
    val cardH = (cardW.value * 1.42f).dp

    Column(
        modifier = modifier.padding(top = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            if (visibleBacks > 0) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-cardW.value * 0.34f).dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        repeat(visibleBacks) {
                            if (isUnoStyle) {
                                ClassicUnoMiniBackCard(
                                    cardWidth = cardW,
                                    cardHeight = cardH,
                                    isDarkFlipSide = isDarkFlipSide
                                )
                            } else {
                                StandardPlayingCardBack(
                                    cardWidth = cardW,
                                    cardHeight = cardH,
                                    backStyle = backStyle
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    isEliminated -> Color(0xA6262A34)
                    isTurn -> Color(0xF02E2108)
                    else -> Color(0xDF0B1B20)
                },
                border = BorderStroke(
                    width = if (isTurn && !isEliminated) 1.8.dp else 1.dp,
                    color = if (isTurn && !isEliminated) SaffronGold else Color(0x70E6B95E)
                ),
                shadowElevation = if (isTurn && !isEliminated) 7.dp else 3.dp,
                modifier = Modifier
                    .activeTurnGlow(isTurn = isTurn && !isEliminated, glowColor = SaffronGold, cornerRadius = 10.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$shortName، ${PersianDigits.format(cardCount)} برگ" +
                            if (isTurn) "، نوبت" else ""
                    }
                    .testTag(seatTag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(
                        horizontal = if (denseArc) 5.dp else 7.dp,
                        vertical = if (compactMode || denseArc) 2.5.dp else 3.5.dp
                    )
                ) {
                    if (isBot) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = if (isTurn) SaffronGold else Color(0xFFB8C4D8),
                            modifier = Modifier.size(10.dp)
                        )
                    } else if (!denseArc) {
                        PlayerAvatarBadge(
                            avatarToken = avatarToken,
                            displayName = shortName,
                            fallbackSeed = playerId.value,
                            size = if (compactMode) 14.dp else 16.dp,
                            isTurn = isTurn && !isEliminated
                        )
                    }
                    Text(
                        text = shortName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (denseArc || compactMode) 9.5.sp else 11.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (isTurn && !isEliminated) SaffronGold else Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isEliminated) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0x3DFFFFFF)
                        ) {
                            Text(
                                text = PersianDigits.format(cardCount),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFF6E7C1),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!scoreSuffix.isNullOrBlank()) {
            Text(
                text = scoreSuffix,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color(0xFFE0E6F2),
                maxLines = 1,
                softWrap = false
            )
        }

        if (isEliminated && eliminatedTag != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xC8B71C1C),
                modifier = Modifier
                    .semantics(mergeDescendants = true) {}
                    .testTag(eliminatedTag)
            ) {
                Text(
                    text = "حذف شد",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }

        if (!statusBadgeText.isNullOrBlank() && !isEliminated) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = statusBadgeColor
            ) {
                Text(
                    text = statusBadgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }

        if (catchButtonTag != null && catchButtonLabel != null && onCatchClick != null && !isEliminated) {
            Button(
                onClick = onCatchClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC62828),
                    contentColor = UnoCardOnColor
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier
                    .heightIn(min = 32.dp)
                    .testTag(catchButtonTag)
            ) {
                Text(
                    text = catchButtonLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun TabletopSidePeripheralSeat(
    playerId: PlayerId,
    rawName: String,
    cardCount: Int,
    isTurn: Boolean,
    isLeftEdge: Boolean,
    isUnoStyle: Boolean,
    isDarkFlipSide: Boolean,
    compactMode: Boolean,
    seatTag: String,
    modifier: Modifier = Modifier,
    scoreSuffix: String? = null,
    statusBadgeText: String? = null,
    statusBadgeColor: Color = Color(0xFFD32F2F),
    isEliminated: Boolean = false,
    eliminatedTag: String? = null,
    catchButtonTag: String? = null,
    catchButtonLabel: String? = null,
    onCatchClick: (() -> Unit)? = null
) {
    val (shortName, isBot) = shortTabletopPlayerName(rawName, playerId)
    val backStyle = LocalCardBackStyle.current
    val visibleCount = if (isEliminated) 0 else cardCount.coerceIn(0, 4)

    val cardShort = if (compactMode) 24.dp else 34.dp
    val cardLong = if (compactMode) 36.dp else 48.dp
    val cardEdgeHide = if (compactMode) 14.dp else 18.dp
    val cardRot = if (isLeftEdge) 90f else -90f
    val containerW = (cardLong - cardEdgeHide + 8.dp).coerceAtLeast(24.dp)

    Column(
        modifier = modifier,
        horizontalAlignment = if (isLeftEdge) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = containerW)
                .clipToBounds(),
            contentAlignment = if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            if (visibleCount > 0) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (compactMode) (-14).dp else (-20).dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .wrapContentWidth(
                            align = if (isLeftEdge) Alignment.Start else Alignment.End,
                            unbounded = true
                        )
                        .offset(x = if (isLeftEdge) -cardEdgeHide else cardEdgeHide)
                ) {
                    repeat(visibleCount) {
                        Box(modifier = Modifier.rotatedSeatBoundsLayout(cardRot)) {
                            if (isUnoStyle) {
                                ClassicUnoMiniBackCard(
                                    cardWidth = cardShort,
                                    cardHeight = cardLong,
                                    isDarkFlipSide = isDarkFlipSide
                                )
                            } else {
                                StandardPlayingCardBack(
                                    cardWidth = cardShort,
                                    cardHeight = cardLong,
                                    backStyle = backStyle
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(
                    topStart = if (isLeftEdge) 0.dp else 9.dp,
                    bottomStart = if (isLeftEdge) 0.dp else 9.dp,
                    topEnd = if (isLeftEdge) 9.dp else 0.dp,
                    bottomEnd = if (isLeftEdge) 9.dp else 0.dp
                ),
                color = when {
                    isEliminated -> Color(0xA6262A34)
                    isTurn -> Color(0xF02E2108)
                    else -> Color(0xDF0B1B20)
                },
                border = BorderStroke(
                    width = if (isTurn && !isEliminated) 1.8.dp else 1.dp,
                    color = if (isTurn && !isEliminated) SaffronGold else Color(0x70E6B95E)
                ),
                shadowElevation = if (isTurn && !isEliminated) 7.dp else 3.dp,
                modifier = Modifier
                    .align(if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd)
                    .activeTurnGlow(isTurn = isTurn && !isEliminated, glowColor = SaffronGold, cornerRadius = 9.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$shortName، ${PersianDigits.format(cardCount)} برگ" +
                            if (isTurn) "، نوبت" else ""
                    }
                    .testTag(seatTag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .padding(horizontal = 3.dp, vertical = 6.dp)
                        .rotatedSeatBoundsLayout(if (isLeftEdge) -90f else 90f)
                ) {
                    if (isBot) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = if (isTurn) SaffronGold else Color(0xFFB8C4D8),
                            modifier = Modifier.size(10.dp)
                        )
                    }
                    Text(
                        text = shortName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compactMode) 9.5.sp else 10.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (isTurn && !isEliminated) SaffronGold else Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (!isEliminated) {
                        Text(
                            text = PersianDigits.format(cardCount),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFF6E7C1),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (!scoreSuffix.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = Color(0x9E070B14),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Text(
                    text = scoreSuffix,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = Color(0xFFE0E6F2),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        if (isEliminated && eliminatedTag != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xC8B71C1C),
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag(eliminatedTag)
            ) {
                Text(
                    text = "حذف شد",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        if (!statusBadgeText.isNullOrBlank() && !isEliminated) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = statusBadgeColor,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Text(
                    text = statusBadgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        if (catchButtonTag != null && catchButtonLabel != null && onCatchClick != null && !isEliminated) {
            Button(
                onClick = onCatchClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC62828),
                    contentColor = UnoCardOnColor
                ),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .heightIn(min = 30.dp)
                    .testTag(catchButtonTag)
            ) {
                Text(
                    text = catchButtonLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
