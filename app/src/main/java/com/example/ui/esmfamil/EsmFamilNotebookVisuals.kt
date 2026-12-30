package com.example.ui.esmfamil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.esmfamil.EsmFamilConstants

/**
 * پالت رنگی دفترچه‌ی کلاسیک خط‌دار فارسی و جوهر خودکار با کنتراست بالا در هر دو تم روشن و تاریک.
 */
object EsmFamilNotebookPalette {
    val PaperTop = Color(0xFFFDF8EB)
    val PaperMid = Color(0xFFF8F0DC)
    val PaperBottom = Color(0xFFEFE3C8)
    val PaperEdge = Color(0xFFD2BA8B)
    val BrassTick = Color(0xFF9E7022)
    val RuledLine = Color(0x52658DB8)
    val MarginCrimson = Color(0x99C43D3D)
    val SpiralMetalLight = Color(0xFFE5EAF0)
    val SpiralMetalDark = Color(0xFF6B7280)
    val HoleShadow = Color(0xFF3E3529)
    val InkPrimary = Color(0xFF1F2430)
    val InkSecondary = Color(0xFF515868)
    val InkPlaceholder = Color(0xFF7B7364)
    val SealCrimson = Color(0xFFA82824)
    val SealCrimsonFill = Color(0x1EA82824)
    val PenGreen = Color(0xFF136F41)
    val PenGreenSoft = Color(0x22136F41)
    val PenAmber = Color(0xFFA85E08)
    val PenAmberSoft = Color(0x26A85E08)
    val PenCrimson = Color(0xFFAE2434)
    val PenCrimsonSoft = Color(0x20AE2434)
    val PenSoloGold = Color(0xFF0B6E5C)
    val PenSoloSoft = Color(0x240B6E5C)
}

/**
 * برگه‌ی دفترچه‌ی خط‌دار فارسی کش‌شده با `drawWithCache`:
 * - کاغذ کرم گرم با سایه و لبه‌ی پشته‌ای برنجی
 * - خطوط افقی آبی‌سربی کمرنگ
 * - حاشیه‌ی قرمز عمودی در سمت راست (شروع RTL)
 * - حلقه‌های فنری بالای برگه در حالت `showSpiralBinding = true`
 */
@Composable
fun EsmFamilNotebookSheetSurface(
    modifier: Modifier = Modifier,
    showSpiralBinding: Boolean = true,
    showMarginLine: Boolean = true,
    lineSpacingDp: Dp = 28.dp,
    cornerRadius: Dp = 18.dp,
    contentPaddingTop: Dp = if (showSpiralBinding) 22.dp else 12.dp,
    contentPaddingBottom: Dp = 12.dp,
    contentPaddingStart: Dp = 22.dp,
    contentPaddingEnd: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .drawWithCache {
                val cr = cornerRadius.toPx()
                val edgeH = 3.dp.toPx()
                val spacing = lineSpacingDp.toPx().coerceAtLeast(18f)
                val startY = if (showSpiralBinding) 24.dp.toPx() else 20.dp.toPx()
                val lineStroke = 0.85.dp.toPx()
                val linePadX = 10.dp.toPx()
                val bottomStop = size.height - 8.dp.toPx()
                val marginX = size.width - 15.dp.toPx()
                val paperBrush = Brush.verticalGradient(
                    colors = listOf(
                        EsmFamilNotebookPalette.PaperTop,
                        EsmFamilNotebookPalette.PaperMid,
                        EsmFamilNotebookPalette.PaperBottom,
                    )
                )
                val brassBorderStroke = Stroke(width = 1.25.dp.toPx())
                val brassBorderBrush = Brush.linearGradient(
                    listOf(
                        EsmFamilDeskPalette.BrassBright.copy(alpha = 0.82f),
                        EsmFamilNotebookPalette.PaperEdge,
                        EsmFamilNotebookPalette.BrassTick.copy(alpha = 0.65f),
                    )
                )
                val ringSpacing = 28.dp.toPx()
                val ringCount = ((size.width - 40.dp.toPx()) / ringSpacing).toInt().coerceIn(4, 18)
                val usedSpan = (ringCount - 1) * ringSpacing
                val firstX = (size.width - usedSpan) / 2f
                val holeY = 11.dp.toPx()
                val holeR = 3.dp.toPx()
                val metalDarkStroke = 2.5.dp.toPx()
                val metalLightStroke = 1.4.dp.toPx()
                val marginMainStroke = 1.15.dp.toPx()
                val marginSubStroke = 0.7.dp.toPx()
                val marginSubOffset = 3.dp.toPx()

                onDrawBehind {
                    drawRoundRect(
                        brush = paperBrush,
                        cornerRadius = CornerRadius(cr, cr),
                    )

                    // خطوط افقی دفترچه
                    var y = startY
                    while (y < bottomStop) {
                        drawLine(
                            color = EsmFamilNotebookPalette.RuledLine,
                            start = Offset(linePadX, y),
                            end = Offset(size.width - linePadX, y),
                            strokeWidth = lineStroke,
                        )
                        y += spacing
                    }

                    // خط حاشیه‌ی قرمز عمودی در لبه‌ی راست (سمت شروع نوشتار فارسی / RTL)
                    if (showMarginLine) {
                        drawLine(
                            color = EsmFamilNotebookPalette.MarginCrimson,
                            start = Offset(marginX, 0f),
                            end = Offset(marginX, size.height),
                            strokeWidth = marginMainStroke,
                        )
                        drawLine(
                            color = EsmFamilNotebookPalette.MarginCrimson.copy(alpha = 0.36f),
                            start = Offset(marginX - marginSubOffset, 0f),
                            end = Offset(marginX - marginSubOffset, size.height),
                            strokeWidth = marginSubStroke,
                        )
                    }

                    // حلقه‌های فنری بالای دفترچه
                    if (showSpiralBinding) {
                        for (i in 0 until ringCount) {
                            val cx = firstX + i * ringSpacing
                            drawCircle(
                                color = EsmFamilNotebookPalette.HoleShadow.copy(alpha = 0.42f),
                                radius = holeR,
                                center = Offset(cx, holeY),
                            )
                            drawLine(
                                color = EsmFamilNotebookPalette.SpiralMetalDark.copy(alpha = 0.65f),
                                start = Offset(cx - 1.2f, 0f),
                                end = Offset(cx - 1.2f, holeY + 1f),
                                strokeWidth = metalDarkStroke,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = EsmFamilNotebookPalette.SpiralMetalLight,
                                start = Offset(cx + 0.6f, 0f),
                                end = Offset(cx + 0.6f, holeY + 0.5f),
                                strokeWidth = metalLightStroke,
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    // لبه‌ی ضخیم پایین برگه (احساس پشته‌ی صفحات)
                    drawRect(
                        color = EsmFamilNotebookPalette.PaperEdge.copy(alpha = 0.58f),
                        topLeft = Offset(0f, size.height - edgeH),
                        size = Size(size.width, edgeH),
                    )
                    drawRoundRect(
                        brush = brassBorderBrush,
                        cornerRadius = CornerRadius(cr, cr),
                        style = brassBorderStroke,
                    )
                }
            },
    ) {
        // با توجه به RTL بودن محیط، paddingStart سمت راست (کنار خط قرمز حاشیه) است
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = contentPaddingTop,
                    bottom = contentPaddingBottom,
                    start = contentPaddingStart,
                    end = contentPaddingEnd,
                ),
            content = content,
        )
    }
}

/**
 * نشان شمسه‌ی فیروزه‌ای و طلایی لعاب‌دار (`ic_ef_letter_seal.webp`) برای حرف هدف راند.
 */
@Composable
fun EsmFamilStampedLetterSeal(
    letter: String,
    scale: Float = 1f,
    rotationDegrees: Float = -4f,
    rotationYDegrees: Float = 0f,
    wheelSpinning: Boolean = false,
    sealSize: Dp = 84.dp,
    modifier: Modifier = Modifier,
) {
    val fontSizeSp = when {
        sealSize <= 54.dp -> 22.sp
        sealSize <= 68.dp -> 28.sp
        else -> 36.sp
    }

    Box(
        modifier = modifier
            .size(sealSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotationDegrees
                rotationY = rotationYDegrees
                cameraDistance = 12f * density
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_ef_letter_seal),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Text(
            text = letter,
            style = efTightTextStyle(
                MaterialTheme.typography.displaySmall,
                fontSizeSp,
                fontSizeSp,
            ),
            fontWeight = FontWeight.Black,
            color = if (wheelSpinning) EsmFamilDeskPalette.BrassBright else Color(0xFFFFFCF0),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("target_letter_badge"),
        )
    }
}

/**
 * رنگ جوهر خودکار برای امتیازهای {0, 5, 10, 20} روی برگه‌ی داوری.
 */
fun esmFamilScoreInkColor(score: Int): Color = when (score) {
    EsmFamilConstants.SCORE_SOLO_UNIQUE -> EsmFamilNotebookPalette.PenSoloGold
    EsmFamilConstants.SCORE_UNIQUE -> EsmFamilNotebookPalette.PenGreen
    EsmFamilConstants.SCORE_DUPLICATE -> EsmFamilNotebookPalette.PenAmber
    else -> EsmFamilNotebookPalette.PenCrimson
}

fun esmFamilScoreInkSoftBg(score: Int): Color = when (score) {
    EsmFamilConstants.SCORE_SOLO_UNIQUE -> EsmFamilNotebookPalette.PenSoloSoft
    EsmFamilConstants.SCORE_UNIQUE -> EsmFamilNotebookPalette.PenGreenSoft
    EsmFamilConstants.SCORE_DUPLICATE -> EsmFamilNotebookPalette.PenAmberSoft
    else -> EsmFamilNotebookPalette.PenCrimsonSoft
}

/** نشان هندسی سازگار با کوررنگی در کنار هر امتیاز. */
internal fun esmFamilScoreGlyph(score: Int): String = when (score) {
    EsmFamilConstants.SCORE_SOLO_UNIQUE -> "★"
    EsmFamilConstants.SCORE_UNIQUE -> "✓"
    EsmFamilConstants.SCORE_DUPLICATE -> "◎"
    else -> "✕"
}

/**
 * نشانگر حلقه‌شده‌ی امتیاز شبیه نمره‌ی خودکار معلم با نماد سازگار با کوررنگی و BiDi.
 */
@Composable
fun EsmFamilScoreInkBadge(
    score: Int,
    labelPrefix: String? = null,
    modifier: Modifier = Modifier,
) {
    val ink = esmFamilScoreInkColor(score)
    val bg = esmFamilScoreInkSoftBg(score)
    val glyph = esmFamilScoreGlyph(score)
    val formattedScore = efBidiIsolate(PersianDigits.format(score))
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.2.dp, ink.copy(alpha = 0.72f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = glyph,
                style = efTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                fontWeight = FontWeight.Black,
                color = ink,
            )
            Text(
                text = if (labelPrefix != null) "$labelPrefix $formattedScore" else formattedScore,
                style = efTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    11.sp,
                    14.sp,
                    tabularNums = true,
                ),
                fontWeight = FontWeight.Bold,
                color = ink,
            )
        }
    }
}
