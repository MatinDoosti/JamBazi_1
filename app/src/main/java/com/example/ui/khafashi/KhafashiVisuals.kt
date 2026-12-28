package com.example.ui.khafashi

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * پالت شبانه‌ی «خفاشی»: نیلی-تیره با حاشیه‌های مهتابی طلایی و فیروزه‌ای.
 */
object KhafashiNocturnalPalette {
    val SlateTop = Color(0xFF1D223B)
    val SlateMid = Color(0xFF131729)
    val SlateBottom = Color(0xFF0A0D18)
    val MoonGold = Color(0xFFEBC063)
    val MoonCyan = Color(0xFF7DD3FC)
    val DangerCrimson = Color(0xFFE24A58)
    val TextPrimary = Color(0xFFF8F3E8)
    val TextMuted = Color(0xFFC8CFE2)
}

/**
 * قاب کارت شبانه‌ی بازی «خفاشی» کش‌شده با `drawWithCache`:
 * - بدنه‌ی نیلی-ذغالی با گرادیان مهتابی
 * - حاشیه‌ی دوخطی برنجی/طلایی یا فیروزه‌ای (قابل تأکید در نوبت فعال)
 * - نشان کوچک هلال ماه و بال خفاش هندسی در گوشه‌های بالا
 */
@Composable
fun KhafashiCardFrame(
    modifier: Modifier = Modifier,
    accentColor: Color = KhafashiNocturnalPalette.MoonGold,
    secondaryColor: Color = KhafashiNocturnalPalette.MoonCyan,
    highlighted: Boolean = false,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 14.dp,
    compactHeader: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = if (highlighted) 8.dp else 4.dp, shape = shape)
            .clip(shape)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cr = cornerRadius.toPx()
                val clipRounded = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = 0f,
                            right = w,
                            bottom = h,
                            cornerRadius = CornerRadius(cr, cr),
                        )
                    )
                }
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(
                        KhafashiNocturnalPalette.SlateTop,
                        KhafashiNocturnalPalette.SlateMid,
                        KhafashiNocturnalPalette.SlateBottom,
                    )
                )
                val glowCenter = Offset(w * 0.85f, h * 0.14f)
                val glowRadius = maxOf(w, h) * 0.55f
                val glowBrush = Brush.radialGradient(
                    colors = listOf(
                        (if (highlighted) accentColor else secondaryColor).copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = glowCenter,
                    radius = glowRadius,
                )
                val wingOrigin = Offset(11.dp.toPx(), 10.dp.toPx())
                val s = if (compactHeader) 0.68f else 0.84f
                val wingPath = Path().apply {
                    moveTo(wingOrigin.x, wingOrigin.y)
                    lineTo(wingOrigin.x + 8.dp.toPx() * s, wingOrigin.y - 5.dp.toPx() * s)
                    lineTo(wingOrigin.x + 12.dp.toPx() * s, wingOrigin.y - 1.dp.toPx() * s)
                    lineTo(wingOrigin.x + 16.dp.toPx() * s, wingOrigin.y - 5.dp.toPx() * s)
                    lineTo(wingOrigin.x + 24.dp.toPx() * s, wingOrigin.y)
                    lineTo(wingOrigin.x + 16.dp.toPx() * s, wingOrigin.y + 1.5.dp.toPx() * s)
                    lineTo(wingOrigin.x + 12.dp.toPx() * s, wingOrigin.y + 4.dp.toPx() * s)
                    lineTo(wingOrigin.x + 8.dp.toPx() * s, wingOrigin.y + 1.5.dp.toPx() * s)
                    close()
                }
                val wingColor = accentColor.copy(alpha = 0.38f)
                val moonCenter = Offset(w - 15.dp.toPx(), 11.dp.toPx())
                val moonOuterR = if (compactHeader) 3.8.dp.toPx() else 4.5.dp.toPx()
                val moonInnerR = if (compactHeader) 3.2.dp.toPx() else 3.8.dp.toPx()
                val moonCutCenter = Offset(moonCenter.x - 1.8.dp.toPx(), moonCenter.y - 0.7.dp.toPx())
                val moonColor = secondaryColor.copy(alpha = 0.44f)

                val inset = 4.dp.toPx()
                val innerSize = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f))
                val innerCorner = CornerRadius((cornerRadius - 4.dp).coerceAtLeast(6.dp).toPx())
                val innerStroke = Stroke(width = 0.9.dp.toPx())
                val outerStroke = Stroke(width = if (highlighted) 2.dp.toPx() else 1.25.dp.toPx())
                val innerColor = (if (highlighted) accentColor else secondaryColor)
                    .copy(alpha = if (highlighted) 0.42f else 0.22f)
                val outerColor = accentColor.copy(alpha = if (highlighted) 0.92f else 0.50f)

                onDrawBehind {
                    clipPath(clipRounded) {
                        drawRect(brush = bgBrush)
                        drawCircle(brush = glowBrush, radius = glowRadius, center = glowCenter)
                        drawPath(path = wingPath, color = wingColor)
                        drawCircle(color = moonColor, radius = moonOuterR, center = moonCenter)
                        drawCircle(color = KhafashiNocturnalPalette.SlateTop, radius = moonInnerR, center = moonCutCenter)
                    }
                    drawRoundRect(
                        color = innerColor,
                        topLeft = Offset(inset, inset),
                        size = innerSize,
                        cornerRadius = innerCorner,
                        style = innerStroke,
                    )
                    drawRoundRect(
                        color = outerColor,
                        cornerRadius = CornerRadius(cr, cr),
                        style = outerStroke,
                    )
                }
            },
    ) {
        val topPad = if (compactHeader) maxOf(contentPadding, 16.dp) else maxOf(contentPadding + 8.dp, 22.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = contentPadding,
                    end = contentPadding,
                    top = topPad,
                    bottom = contentPadding,
                ),
            content = content,
        )
    }
}

/**
 * مدالیون شماره‌ی فعلی بازی خفاشی (۱ تا ۲۰) کش‌شده با `drawWithCache`.
 */
@Composable
fun KhafashiStepMedallion(
    isMyTurn: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val ringColor = if (isMyTurn) KhafashiNocturnalPalette.MoonGold else KhafashiNocturnalPalette.MoonCyan
    Box(
        modifier = modifier.drawWithCache {
            val cr = 20.dp.toPx()
            val inset = 5.dp.toPx()
            val fillBrush = Brush.verticalGradient(
                colors = listOf(
                    ringColor.copy(alpha = if (isMyTurn) 0.28f else 0.14f),
                    KhafashiNocturnalPalette.SlateBottom.copy(alpha = 0.88f),
                )
            )
            val innerSize = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f))
            val innerCorner = CornerRadius(15.dp.toPx(), 15.dp.toPx())
            val innerStroke = Stroke(width = 1.dp.toPx())
            val outerStroke = Stroke(width = if (isMyTurn) 2.2.dp.toPx() else 1.5.dp.toPx())
            val innerColor = ringColor.copy(alpha = 0.36f)
            val outerColor = ringColor.copy(alpha = if (isMyTurn) 0.96f else 0.66f)
            onDrawBehind {
                drawRoundRect(brush = fillBrush, cornerRadius = CornerRadius(cr, cr))
                drawRoundRect(
                    color = innerColor,
                    topLeft = Offset(inset, inset),
                    size = innerSize,
                    cornerRadius = innerCorner,
                    style = innerStroke,
                )
                drawRoundRect(
                    color = outerColor,
                    cornerRadius = CornerRadius(cr, cr),
                    style = outerStroke,
                )
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * پشته‌ی کوچک کارت‌های رو به پایین برای نمایش تعداد قوانین پنهان در حافظه (`drawWithCache`).
 */
@Composable
fun KhafashiFaceDownCardStack(
    faceDownCount: Int,
    modifier: Modifier = Modifier,
) {
    val visibleLayers = faceDownCount.coerceIn(1, 3)
    Box(
        modifier = modifier
            .width(34.dp)
            .height(26.dp)
            .drawWithCache {
                val cardW = 19.dp.toPx()
                val cardH = 21.dp.toPx()
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val stroke = Stroke(width = 1.dp.toPx())
                val dxStep = 4.dp.toPx()
                val dyStep = 2.dp.toPx()
                val xPad = 4.dp.toPx()
                val yPad = 5.dp.toPx()
                onDrawBehind {
                    for (i in 0 until visibleLayers) {
                        val dx = i * dxStep
                        val dy = (visibleLayers - 1 - i) * dyStep
                        drawRoundRect(
                            color = KhafashiNocturnalPalette.SlateTop,
                            topLeft = Offset(dx, dy),
                            size = Size(cardW, cardH),
                            cornerRadius = corner,
                        )
                        drawRoundRect(
                            color = if (i == visibleLayers - 1) {
                                KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.86f)
                            } else {
                                KhafashiNocturnalPalette.MoonCyan.copy(alpha = 0.45f)
                            },
                            topLeft = Offset(dx, dy),
                            size = Size(cardW, cardH),
                            cornerRadius = corner,
                            style = stroke,
                        )
                        if (i == visibleLayers - 1) {
                            drawLine(
                                color = KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.45f),
                                start = Offset(dx + xPad, dy + yPad),
                                end = Offset(dx + cardW - xPad, dy + cardH - yPad),
                                strokeWidth = 1.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.45f),
                                start = Offset(dx + cardW - xPad, dy + yPad),
                                end = Offset(dx + xPad, dy + cardH - yPad),
                                strokeWidth = 1.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            },
    )
}
