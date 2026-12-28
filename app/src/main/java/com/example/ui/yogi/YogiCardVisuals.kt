package com.example.ui.yogi

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.yogi.YogiCard
import com.example.game.yogi.YogiCardColor
import com.example.game.yogi.YogiPoseGraphic
import com.example.ui.theme.YogiCardOnVivid
import com.example.ui.theme.YogiGreenBorderDark
import com.example.ui.theme.YogiGreenDeep
import com.example.ui.theme.YogiGreenVivid
import com.example.ui.theme.YogiOrangeBorderDark
import com.example.ui.theme.YogiOrangeDeep
import com.example.ui.theme.YogiOrangeVivid
import com.example.ui.theme.YogiPhysicalBadgeGold
import com.example.ui.theme.YogiPhysicalBadgeIndigo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private object YogiDeckPalette {
    val CardRimIvory = Color(0xFFFAF2DF)
    val CardRimEdge = Color(0xFFD8C9AA)
    val GreenTop = Color(0xFF23A466)
    val GreenBottom = Color(0xFF0E643B)
    val OrangeTop = Color(0xFFE97F22)
    val OrangeBottom = Color(0xFFB5470B)
    val InkOnCard = Color(0xFF18201C)
    val InkMuted = Color(0xFF3E4A43)
    val BackDeep = Color(0xFF1B2446)
    val BackMid = Color(0xFF2A3B6E)
    val BackGold = Color(0xFFF6CF6B)
}

/**
 * کارت حرکتی دست‌ساز بازی «یوگی» با لبه‌ی کتان-عاجی برجسته، قاب برنجی دوبل،
 * بدنه‌ی لاکی براق کش‌شده در `drawWithCache` و نشانگر هندسی سازگار با کوررنگی
 * (سبز: مثلث وضعیت ثابت، نارنجی: لوزی تماس و تعادل).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YogiIllustratedCard(
    card: YogiCard,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isGreen = card.color == YogiCardColor.GREEN
    val outerCr = if (compact) 15.dp else 22.dp
    val rimWidth = if (compact) 3.5.dp else 5.5.dp
    val topColor = if (isGreen) YogiDeckPalette.GreenTop else YogiDeckPalette.OrangeTop
    val bottomColor = if (isGreen) YogiDeckPalette.GreenBottom else YogiDeckPalette.OrangeBottom
    val deepBorder = if (isGreen) YogiGreenDeep else YogiOrangeDeep
    val brassTrim = YogiSalonPalette.BrassBright

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = if (compact) 3.dp else 8.dp, shape = RoundedCornerShape(outerCr))
            .clip(RoundedCornerShape(outerCr))
            .drawWithCache {
                val w = size.width
                val h = size.height
                val crPx = outerCr.toPx()
                val rimPx = rimWidth.toPx()
                val innerCr = (outerCr - rimWidth / 1.5f).coerceAtLeast(8.dp).toPx()
                val inset = rimPx + 2.8.dp.toPx()
                val innerPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = rimPx,
                            top = rimPx,
                            right = (w - rimPx).coerceAtLeast(rimPx + 1f),
                            bottom = (h - rimPx).coerceAtLeast(rimPx + 1f),
                            cornerRadius = CornerRadius(innerCr, innerCr),
                        )
                    )
                }
                val bodyGrad = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor),
                    startY = rimPx,
                    endY = (h - rimPx).coerceAtLeast(rimPx + 1f),
                )
                val sheen = Path().apply {
                    moveTo(0f, h * 0.24f)
                    lineTo(w * 0.62f, 0f)
                    lineTo(w * 0.90f, 0f)
                    lineTo(0f, h * 0.54f)
                    close()
                }
                val rimStroke = Stroke(width = 1.1.dp.toPx())
                val brassStroke = Stroke(width = 0.9.dp.toPx())
                val cornerLen = if (compact) 8.dp.toPx() else 12.dp.toPx()
                val cornerPad = inset + 4.dp.toPx()
                val cornerColor = brassTrim.copy(alpha = 0.58f)
                val tickStroke = Stroke(width = 1.1.dp.toPx())
                onDrawBehind {
                    // Outer embossed linen-ivory rim
                    drawRoundRect(
                        color = YogiDeckPalette.CardRimIvory,
                        cornerRadius = CornerRadius(crPx, crPx),
                    )
                    // Lacquered category face
                    clipPath(innerPath) {
                        drawRect(brush = bodyGrad)
                        drawPath(path = sheen, color = Color.White.copy(alpha = 0.13f))
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = h * 0.42f,
                            center = Offset(w * 0.92f, h * 0.96f),
                        )
                        drawCircle(
                            color = brassTrim.copy(alpha = 0.09f),
                            radius = h * 0.22f,
                            center = Offset(w * 0.08f, h * 0.12f),
                        )
                        // Subtle brass inner hairline
                        drawRoundRect(
                            color = brassTrim.copy(alpha = 0.48f),
                            topLeft = Offset(inset, inset),
                            size = Size(
                                (w - inset * 2f).coerceAtLeast(1f),
                                (h - inset * 2f).coerceAtLeast(1f),
                            ),
                            cornerRadius = CornerRadius(
                                (innerCr - 2.5.dp.toPx()).coerceAtLeast(4f),
                                (innerCr - 2.5.dp.toPx()).coerceAtLeast(4f),
                            ),
                            style = brassStroke,
                        )
                        if (!compact) {
                            // Subtle corner registration ticks
                            drawLine(cornerColor, Offset(cornerPad, cornerPad + cornerLen), Offset(cornerPad, cornerPad), tickStroke.width)
                            drawLine(cornerColor, Offset(cornerPad, cornerPad), Offset(cornerPad + cornerLen, cornerPad), tickStroke.width)
                            drawLine(cornerColor, Offset(w - cornerPad - cornerLen, cornerPad), Offset(w - cornerPad, cornerPad), tickStroke.width)
                            drawLine(cornerColor, Offset(w - cornerPad, cornerPad), Offset(w - cornerPad, cornerPad + cornerLen), tickStroke.width)
                        }
                    }
                    // Outer inlaid edge
                    drawRoundRect(
                        color = deepBorder.copy(alpha = 0.55f),
                        cornerRadius = CornerRadius(crPx, crPx),
                        style = rimStroke,
                    )
                    drawRoundRect(
                        color = YogiDeckPalette.CardRimEdge.copy(alpha = 0.45f),
                        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                        size = Size((w - 2.dp.toPx()).coerceAtLeast(1f), (h - 2.dp.toPx()).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius((crPx - 1.dp.toPx()).coerceAtLeast(2f), (crPx - 1.dp.toPx()).coerceAtLeast(2f)),
                        style = Stroke(width = 0.7.dp.toPx()),
                    )
                }
            }
            .testTag("yogi_card_${card.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(rimWidth + if (compact) 4.dp else 7.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        ) {
            // Header strip: color-blind geometric glyph + category title + body zone pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 3.dp else 5.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    YogiCategoryGlyphBadge(
                        color = card.color,
                        badgeSize = if (compact) 19.dp else 23.dp,
                        tint = YogiCardOnVivid,
                        containerColor = deepBorder.copy(alpha = 0.52f),
                        borderColor = brassTrim.copy(alpha = 0.78f),
                        modifier = Modifier.testTag("yogi_card_emblem_${card.id}"),
                    )
                    Text(
                        text = "${card.color.subtitleFa} • ${card.color.titleFa}",
                        style = ygTightTextStyle(
                            if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                            if (compact) 10.5.sp else 12.sp,
                            if (compact) 14.sp else 16.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = YogiCardOnVivid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = deepBorder.copy(alpha = 0.44f),
                    border = BorderStroke(0.9.dp, brassTrim.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = card.bodyZone.titleFa,
                        style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 13.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = YogiSalonPalette.IvoryCream,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }

            if (compact) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = YogiDeckPalette.CardRimIvory.copy(alpha = 0.98f),
                    border = BorderStroke(0.8.dp, brassTrim.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isGreen) YogiSalonPalette.ParchmentWellGreen else YogiSalonPalette.ParchmentWellOrange,
                            border = BorderStroke(1.2.dp, deepBorder.copy(alpha = 0.38f)),
                            modifier = Modifier.size(48.dp),
                        ) {
                            YogiPoseIllustration(
                                poseIconType = card.poseIconType,
                                color = card.color,
                                onLightWell = true,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = card.titleFa,
                                style = ygTightTextStyle(MaterialTheme.typography.titleSmall, 12.5.sp, 16.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = YogiDeckPalette.InkOnCard,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (card.requiresPhysicalCard) {
                                YogiPhysicalCardBadge(cardId = card.id)
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(17.dp),
                    color = YogiDeckPalette.CardRimIvory.copy(alpha = 0.98f),
                    border = BorderStroke(1.dp, brassTrim.copy(alpha = 0.50f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        if (card.requiresPhysicalCard || card.isCustom) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (card.requiresPhysicalCard) {
                                    YogiPhysicalCardBadge(cardId = card.id)
                                }
                                if (card.isCustom) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = "کارت سفارشی",
                                            style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 13.sp),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isGreen) YogiSalonPalette.ParchmentWellGreen else YogiSalonPalette.ParchmentWellOrange,
                            border = BorderStroke(1.8.dp, deepBorder.copy(alpha = 0.45f)),
                            modifier = Modifier.size(110.dp),
                        ) {
                            YogiPoseIllustration(
                                poseIconType = card.poseIconType,
                                color = card.color,
                                onLightWell = true,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                            )
                        }

                        Text(
                            text = card.titleFa,
                            style = ygTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 20.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = YogiDeckPalette.InkOnCard,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = card.instructionFa,
                            style = ygTightTextStyle(MaterialTheme.typography.bodyMedium, 12.sp, 17.sp),
                            color = YogiDeckPalette.InkMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * دسته‌کارت سه‌بعدی پشت‌رو با زه برنجی و مدالیون نیلوفر کش‌شده در `drawWithCache`
 * برای بخش کشیدن کارت در «یوگی».
 */
@Composable
fun YogiDeckStackCard(
    remainingCount: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(76.dp)
            .height(98.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val layerOffsets = listOf(6.dp.toPx(), 3.dp.toPx(), 0f)
                val rectW = (w - 8.dp.toPx()).coerceAtLeast(10f)
                val rectH = (h - 8.dp.toPx()).coerceAtLeast(10f)
                val outerCr = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                val innerCr = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                val edgeStroke = Stroke(width = 1.dp.toPx())
                val pad = 4.dp.toPx()
                val backGrad = Brush.verticalGradient(
                    colors = listOf(YogiDeckPalette.BackMid, YogiDeckPalette.BackDeep),
                )
                val cx = rectW / 2f
                val cy = (layerOffsets.size - 1) * 0f + rectH / 2f
                val petalPath = Path().apply {
                    val r = 20.dp.toPx()
                    val petals = 8
                    for (i in 0 until petals) {
                        val a = i * 2.0 * PI / petals
                        val tx = cx + (cos(a) * r).toFloat()
                        val ty = cy + (sin(a) * r).toFloat()
                        val cr = r * 0.55f
                        moveTo(cx, cy)
                        quadraticTo(
                            cx + (cos(a - 0.30) * cr).toFloat(),
                            cy + (sin(a - 0.30) * cr).toFloat(),
                            tx,
                            ty,
                        )
                        quadraticTo(
                            cx + (cos(a + 0.30) * cr).toFloat(),
                            cy + (sin(a + 0.30) * cr).toFloat(),
                            cx,
                            cy,
                        )
                    }
                }
                val brassRimStroke = Stroke(width = 1.1.dp.toPx())
                onDrawBehind {
                    layerOffsets.forEachIndexed { idx, offset ->
                        val isTop = idx == layerOffsets.lastIndex
                        val left = offset
                        val top = (layerOffsets.size - 1 - idx) * 2.5.dp.toPx()
                        drawRoundRect(
                            color = if (isTop) YogiDeckPalette.CardRimIvory else YogiDeckPalette.CardRimEdge,
                            topLeft = Offset(left, top),
                            size = Size(rectW, rectH),
                            cornerRadius = outerCr,
                        )
                        drawRoundRect(
                            color = Color(0x52000000),
                            topLeft = Offset(left, top),
                            size = Size(rectW, rectH),
                            cornerRadius = outerCr,
                            style = edgeStroke,
                        )
                        if (isTop) {
                            drawRoundRect(
                                brush = backGrad,
                                topLeft = Offset(left + pad, top + pad),
                                size = Size(
                                    (rectW - pad * 2f).coerceAtLeast(1f),
                                    (rectH - pad * 2f).coerceAtLeast(1f),
                                ),
                                cornerRadius = innerCr,
                            )
                            drawRoundRect(
                                color = YogiDeckPalette.BackGold.copy(alpha = 0.52f),
                                topLeft = Offset(left + pad + 2.dp.toPx(), top + pad + 2.dp.toPx()),
                                size = Size(
                                    (rectW - (pad + 2.dp.toPx()) * 2f).coerceAtLeast(1f),
                                    (rectH - (pad + 2.dp.toPx()) * 2f).coerceAtLeast(1f),
                                ),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = brassRimStroke,
                            )
                            drawPath(
                                path = petalPath,
                                color = YogiDeckPalette.BackGold.copy(alpha = 0.22f),
                            )
                            drawCircle(
                                color = YogiDeckPalette.BackGold.copy(alpha = 0.34f),
                                radius = 19.dp.toPx(),
                                center = Offset(left + cx, top + cy),
                                style = Stroke(width = 1.2.dp.toPx()),
                            )
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(end = 7.dp, bottom = 4.dp),
        ) {
            Text(
                text = ygBidiIsolate(PersianDigits.format(remainingCount)),
                style = ygTightTextStyle(MaterialTheme.typography.titleMedium, 17.sp, 20.sp, tabularNums = true),
                fontWeight = FontWeight.Black,
                color = YogiDeckPalette.BackGold,
            )
            Text(
                text = "کارت",
                style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 13.sp),
                color = YogiSalonPalette.IvoryCream.copy(alpha = 0.92f),
            )
        }
    }
}

@Composable
fun YogiPhysicalCardBadge(
    cardId: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("yogi_physical_badge_$cardId"),
        shape = RoundedCornerShape(999.dp),
        color = YogiPhysicalBadgeIndigo,
        border = BorderStroke(0.9.dp, YogiPhysicalBadgeGold.copy(alpha = 0.62f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Style,
                contentDescription = null,
                tint = YogiPhysicalBadgeGold,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "نیاز به کارت واقعی \uD83C\uDCCF",
                style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 14.sp),
                fontWeight = FontWeight.Bold,
                color = YogiCardOnVivid,
            )
        }
    }
}

/**
 * تصویرسازی برداری پویا روی Canvas برای نمایش واضح وضعیت بدن/دست روی کارت‌های «یوگی».
 */
@Composable
fun YogiPoseIllustration(
    poseIconType: YogiPoseGraphic,
    color: YogiCardColor,
    modifier: Modifier = Modifier,
    onLightWell: Boolean = false
) {
    val isDark = isSystemInDarkTheme()
    val accent = if (onLightWell) {
        if (color == YogiCardColor.GREEN) YogiGreenVivid else YogiOrangeVivid
    } else if (color == YogiCardColor.GREEN) {
        if (isDark) YogiGreenBorderDark else YogiGreenVivid
    } else {
        if (isDark) YogiOrangeBorderDark else YogiOrangeVivid
    }
    val secondary = if (onLightWell) {
        if (color == YogiCardColor.GREEN) YogiGreenDeep else YogiOrangeDeep
    } else if (color == YogiCardColor.GREEN) {
        if (isDark) YogiGreenVivid else YogiGreenDeep
    } else {
        if (isDark) YogiOrangeVivid else YogiOrangeDeep
    }
    val ink = if (onLightWell) YogiDeckPalette.InkOnCard else MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier) {
        drawYogiPoseGraphic(
            poseIconType = poseIconType,
            accent = accent,
            secondary = secondary,
            ink = ink,
            onCardContrast = YogiCardOnVivid,
        )
    }
}
