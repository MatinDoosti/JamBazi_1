package com.example.ui.dotsandboxes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.domain.model.TableThemeOverride
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground

/**
 * پالت میز استراتژی چوب گردو، زه برنجی دوبل و تخته کاغذ کتان-عاجی برای «نقطه و خط».
 */
internal object DotsAndBoxesTablePalette {
    val WalnutDeep = Color(0xFF160C07)
    val WalnutCard = Color(0xF61B120C)
    val WalnutCardInner = Color(0xEE130C08)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF7D5317)

    val BaizeCenter = Color(0xFF1F382F)
    val BaizeMid = Color(0xFF12231D)
    val BaizeEdge = Color(0xFF08110E)

    val VictoryCenter = Color(0xFF3E2A14)
    val VictoryMid = Color(0xFF211509)
    val VictoryEdge = Color(0xFF0C0804)

    val LinenLight = Color(0xFFF8F1E1)
    val LinenLightEdge = Color(0xFFECE0C8)
    val LinenDark = Color(0xFF171E24)
    val LinenDarkEdge = Color(0xFF0E1318)

    val InkDark = Color(0xFF1E293B)
    val InkLight = Color(0xFFF5EFE3)

    val ObsidianPanel = Color(0xEE11161E)
    val ObsidianPlaque = Color(0xEC0C1016)
    val IvoryCream = Color(0xFFFFF6E3)
    val TextMutedWarm = Color(0xFFD6CCBE)

    val EmeraldAccent = Color(0xFF10B981)
    val EmeraldDeep = Color(0xFF047857)
    val RubyAccent = Color(0xFFDC2626)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد، ابعاد شبکه (۵×۵)، امتیاز و تایمر درون متن فارسی RTL. */
internal fun dbBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val DotsAndBoxesTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun dbTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = DotsAndBoxesTightLineHeightStyle,
)

internal fun dbBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        DotsAndBoxesTablePalette.BrassBright,
        DotsAndBoxesTablePalette.BrassMid,
        DotsAndBoxesTablePalette.BrassDeep,
        DotsAndBoxesTablePalette.BrassMid,
    )
)

/**
 * قاب میز چوب گردو و مخمل سبز-یشمی با زه برنجی دوبل و میخ‌های گوشه (`drawWithCache`).
 * احترام کامل به `LocalJamBaziTableVisualPrefs.current.tableThemeOverride`.
 */
@Composable
internal fun DotsAndBoxesTableShell(
    isVictory: Boolean = false,
    accentGlowColor: Color = DotsAndBoxesTablePalette.BrassMid,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.WOOD_BOARD,
            respectTableThemeOverride = true,
            showInnerTrim = true,
            modifier = modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val inset = 7.dp.toPx()
                        val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        val stroke = Stroke(width = 1.dp.toPx())
                        val rimColor = if (isVictory) {
                            DotsAndBoxesTablePalette.BrassBright.copy(alpha = 0.85f)
                        } else {
                            DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.56f)
                        }
                        onDrawBehind {
                            drawRoundRect(
                                color = rimColor,
                                topLeft = Offset(inset, inset),
                                size = Size(
                                    (size.width - inset * 2f).coerceAtLeast(1f),
                                    (size.height - inset * 2f).coerceAtLeast(1f),
                                ),
                                cornerRadius = corner,
                                style = stroke,
                            )
                        }
                    },
                content = content,
            )
        }
        return
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animDuration = if (animationsEnabled && !GamePacingConfig.instantForTests) 380 else 0

    val targetCenter = if (isVictory) DotsAndBoxesTablePalette.VictoryCenter else DotsAndBoxesTablePalette.BaizeCenter
    val targetMid = if (isVictory) DotsAndBoxesTablePalette.VictoryMid else DotsAndBoxesTablePalette.BaizeMid
    val targetEdge = if (isVictory) DotsAndBoxesTablePalette.VictoryEdge else DotsAndBoxesTablePalette.BaizeEdge

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "db_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "db_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "db_felt_e")
    val animatedGlow by animateColorAsState(
        accentGlowColor.copy(alpha = if (isVictory) 0.24f else 0.14f),
        tween(animDuration, easing = FastOutSlowInEasing),
        label = "db_felt_glow",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DotsAndBoxesTablePalette.WalnutDeep),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_dots_architect_desk),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.96f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val railPad = 5.dp.toPx()
                    val innerRailPad = 9.dp.toPx()
                    val outerCorner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val innerCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    val brassGrad = Brush.linearGradient(
                        listOf(
                            DotsAndBoxesTablePalette.BrassBright.copy(alpha = 0.88f),
                            DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.72f),
                            DotsAndBoxesTablePalette.BrassDeep.copy(alpha = 0.82f),
                            DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.74f),
                        )
                    )
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val rivetRadius = 2.3.dp.toPx()
                    val rivetInset = 12.dp.toPx()

                    val feltTopLeft = Offset(railPad, railPad)
                    val feltSize = Size(
                        (size.width - railPad * 2f).coerceAtLeast(1f),
                        (size.height - railPad * 2f).coerceAtLeast(1f),
                    )
                    val innerTopLeft = Offset(innerRailPad, innerRailPad)
                    val innerSize = Size(
                        (size.width - innerRailPad * 2f).coerceAtLeast(1f),
                        (size.height - innerRailPad * 2f).coerceAtLeast(1f),
                    )
                    val center = Offset(size.width * 0.5f, size.height * 0.44f)
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = if (isVictory) 0.44f else 0.24f),
                            feltMid.copy(alpha = if (isVictory) 0.50f else 0.32f),
                            feltEdge.copy(alpha = if (isVictory) 0.62f else 0.46f),
                        ),
                        center = center,
                        radius = maxOf(size.width, size.height) * 0.82f,
                    )
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(animatedGlow, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.30f),
                        radius = maxOf(size.width, size.height) * 0.55f,
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(Color(0x3D000000), Color.Transparent, Color(0x52000000)),
                    )
                    val rivets = listOf(
                        Offset(rivetInset, rivetInset),
                        Offset(size.width - rivetInset, rivetInset),
                        Offset(rivetInset, size.height - rivetInset),
                        Offset(size.width - rivetInset, size.height - rivetInset),
                    )
                    onDrawBehind {
                        drawRect(brush = vignetteBrush)
                        drawRoundRect(
                            brush = feltBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                        )
                        drawRoundRect(
                            brush = glowBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                        )
                        drawRoundRect(
                            brush = brassGrad,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                            style = outerStroke,
                        )
                        drawRoundRect(
                            color = DotsAndBoxesTablePalette.BrassBright.copy(alpha = 0.28f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { pos ->
                            drawCircle(
                                color = DotsAndBoxesTablePalette.BrassDeep,
                                radius = rivetRadius + 0.8f,
                                center = pos,
                            )
                            drawCircle(
                                color = DotsAndBoxesTablePalette.BrassBright,
                                radius = rivetRadius,
                                center = pos,
                            )
                        }
                    }
                },
            content = content,
        )
    }
}

/**
 * لایه پس‌زمینه استاتیک کاغذ کتان-عاجی و خطوط شطرنجی تخته بازی (کش‌شده با `drawWithCache` بدون تخصیص در هر فریم).
 */
@Composable
internal fun DotsAndBoxesBoardStaticBackground(
    dotsCols: Int,
    edgePaddingDp: Dp,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val side = minOf(size.width, size.height)
                val pad = edgePaddingDp.toPx().coerceAtMost(side * 0.14f)
                val step = ((side - 2f * pad) / (dotsCols - 1).coerceAtLeast(1)).coerceAtLeast(1f)
                val fineStep = (step / 4f).coerceAtLeast(8f)
                val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                val innerInset = 2.dp.toPx()

                val parchmentBrush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(DotsAndBoxesTablePalette.LinenDark, DotsAndBoxesTablePalette.LinenDarkEdge)
                    } else {
                        listOf(DotsAndBoxesTablePalette.LinenLight, DotsAndBoxesTablePalette.LinenLightEdge)
                    },
                    center = Offset(size.width * 0.38f, size.height * 0.32f),
                    radius = side * 0.92f,
                )
                val fineColor = if (isDark) {
                    Color.White.copy(alpha = 0.048f)
                } else {
                    Color(0xFF7D5D33).copy(alpha = 0.09f)
                }
                val innerBorderColor = if (isDark) {
                    DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.28f)
                } else {
                    DotsAndBoxesTablePalette.BrassDeep.copy(alpha = 0.26f)
                }
                val rivetInset = 8.dp.toPx()
                val rivetR = 2.2.dp.toPx()
                val corners = listOf(
                    Offset(rivetInset, rivetInset),
                    Offset(size.width - rivetInset, rivetInset),
                    Offset(rivetInset, size.height - rivetInset),
                    Offset(size.width - rivetInset, size.height - rivetInset),
                )
                val innerBorderStroke = Stroke(width = 1.dp.toPx())

                onDrawBehind {
                    drawRoundRect(brush = parchmentBrush, cornerRadius = corner)
                    // خطوط کاغذ گراف ظریف زیر شبکه نقاط
                    var gx = pad
                    while (gx <= side - pad + 1f) {
                        drawLine(
                            color = fineColor,
                            start = Offset(gx, pad),
                            end = Offset(gx, side - pad),
                            strokeWidth = 0.8f,
                        )
                        gx += fineStep
                    }
                    var gy = pad
                    while (gy <= side - pad + 1f) {
                        drawLine(
                            color = fineColor,
                            start = Offset(pad, gy),
                            end = Offset(side - pad, gy),
                            strokeWidth = 0.8f,
                        )
                        gy += fineStep
                    }
                    drawRoundRect(
                        color = innerBorderColor,
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(
                            (size.width - innerInset * 2f).coerceAtLeast(1f),
                            (size.height - innerInset * 2f).coerceAtLeast(1f),
                        ),
                        cornerRadius = corner,
                        style = innerBorderStroke,
                    )
                    corners.forEach { pt ->
                        drawCircle(color = DotsAndBoxesTablePalette.BrassDeep.copy(alpha = 0.72f), radius = rivetR + 0.6f, center = pt)
                        drawCircle(color = DotsAndBoxesTablePalette.BrassBright.copy(alpha = 0.85f), radius = rivetR, center = pt)
                    }
                }
            },
    )
}

/**
 * الگوی هندسی ظریف برای تمایز کوررنگی خانه‌های تصاحب‌شده توسط ۶ بازیکن مختلف.
 */
internal fun DrawScope.drawCapturedBoxPattern(
    playerIndex: Int,
    left: Float,
    top: Float,
    boxSize: Float,
    patternColor: Color,
) {
    val gap = (boxSize * 0.28f).coerceAtLeast(8f)
    val strokeW = 1.15f
    val pad = boxSize * 0.14f
    val x0 = left + pad
    val y0 = top + pad
    val x1 = left + boxSize - pad
    val y1 = top + boxSize - pad
    if (x1 <= x0 || y1 <= y0) return

    when (playerIndex % 6) {
        0 -> { // مورب /
            var d = pad
            while (d < boxSize - pad) {
                drawLine(patternColor, Offset(left + d, y1), Offset(x1, top + d), strokeWidth = strokeW)
                drawLine(patternColor, Offset(x0, top + d), Offset(left + d, y0), strokeWidth = strokeW)
                d += gap
            }
        }
        1 -> { // مورب \
            var d = pad
            while (d < boxSize - pad) {
                drawLine(patternColor, Offset(left + d, y0), Offset(x1, top + boxSize - d), strokeWidth = strokeW)
                drawLine(patternColor, Offset(x0, top + boxSize - d), Offset(left + d, y1), strokeWidth = strokeW)
                d += gap
            }
        }
        2 -> { // شبکه‌ای ظریف +
            var p = pad + gap * 0.5f
            while (p < boxSize - pad) {
                drawLine(patternColor, Offset(left + p, y0), Offset(left + p, y1), strokeWidth = strokeW)
                drawLine(patternColor, Offset(x0, top + p), Offset(x1, top + p), strokeWidth = strokeW)
                p += gap
            }
        }
        3 -> { // نقطه‌چین گوشه
            val r = (boxSize * 0.045f).coerceIn(1.3f, 2.6f)
            var px = x0 + r
            while (px <= x1 - r) {
                drawCircle(patternColor, radius = r, center = Offset(px, y0 + r))
                drawCircle(patternColor, radius = r, center = Offset(px, y1 - r))
                px += gap * 0.9f
            }
        }
        4 -> { // خطوط افقی
            var py = y0 + gap * 0.45f
            while (py < y1) {
                drawLine(patternColor, Offset(x0, py), Offset(x1, py), strokeWidth = strokeW)
                py += gap
            }
        }
        else -> { // خطوط عمودی
            var px = x0 + gap * 0.45f
            while (px < x1) {
                drawLine(patternColor, Offset(px, y0), Offset(px, y1), strokeWidth = strokeW)
                px += gap
            }
        }
    }
}

/**
 * رسم خط برآمده لعاب‌دار (Beveled Enamel Edge) با سایه تماس، درخشش بالایی و هاله طلایی برای آخرین حرکت.
 */
internal fun DrawScope.drawBeveledEdgeBar(
    start: Offset,
    end: Offset,
    edgeColor: Color,
    strokeWidth: Float,
    isLastEdge: Boolean,
    lastEdgePulseAlpha: Float,
) {
    if (isLastEdge) {
        drawLine(
            color = DotsAndBoxesTablePalette.BrassBright.copy(alpha = (0.42f * lastEdgePulseAlpha).coerceIn(0.18f, 0.62f)),
            start = start,
            end = end,
            strokeWidth = strokeWidth * 2.35f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = edgeColor.copy(alpha = 0.38f),
            start = start,
            end = end,
            strokeWidth = strokeWidth * 1.75f,
            cap = StrokeCap.Round,
        )
    }
    // سایه تماس ملایم پایین خط
    drawLine(
        color = Color.Black.copy(alpha = 0.24f),
        start = start.copy(y = start.y + 1.8f),
        end = end.copy(y = end.y + 1.8f),
        strokeWidth = strokeWidth * 1.06f,
        cap = StrokeCap.Round,
    )
    // بدنه اصلی خط رنگی
    drawLine(
        color = edgeColor,
        start = start,
        end = end,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )
    // هایلایت لعابی باریک روی خط
    drawLine(
        color = Color.White.copy(alpha = if (isLastEdge) 0.45f else 0.26f),
        start = start,
        end = end,
        strokeWidth = (strokeWidth * 0.26f).coerceAtLeast(1.4f),
        cap = StrokeCap.Round,
    )
}

/**
 * رسم پین برنجی گنبدی سه‌بعدی (3D Domed Brass Peg) با سایه تماس، لبه برنز و بازتاب نور فلزی.
 */
internal fun DrawScope.drawBrassDomedPeg(
    center: Offset,
    radius: Float,
    isActivePeg: Boolean,
    activeColor: Color,
) {
    if (isActivePeg) {
        drawCircle(
            color = activeColor.copy(alpha = 0.34f),
            radius = radius * 1.78f,
            center = center,
        )
        drawCircle(
            color = DotsAndBoxesTablePalette.BrassBright.copy(alpha = 0.40f),
            radius = radius * 1.40f,
            center = center,
        )
    } else {
        drawCircle(
            color = DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.14f),
            radius = radius * 1.32f,
            center = center,
        )
    }

    // سایه تماس
    drawCircle(
        color = Color.Black.copy(alpha = 0.34f),
        radius = radius * 1.02f,
        center = Offset(center.x + radius * 0.18f, center.y + radius * 0.24f),
    )

    // لبه بیرونی برنز تیره
    drawCircle(
        color = if (isActivePeg) Color(0xFF4A2E07) else Color(0xFF5A3B12),
        radius = radius,
        center = center,
    )

    // گنبد فلزی برنجی با هایلایت شعاعی
    val domeBrush = Brush.radialGradient(
        colors = listOf(
            Color(0xFFFFF8DC),
            if (isActivePeg) DotsAndBoxesTablePalette.BrassBright else Color(0xFFE9BF6A),
            DotsAndBoxesTablePalette.BrassMid,
            DotsAndBoxesTablePalette.BrassDeep,
        ),
        center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f),
        radius = radius * 1.35f,
    )
    drawCircle(
        brush = domeBrush,
        radius = radius * 0.86f,
        center = center,
    )

    // نقطه برق اسپکولار گوشه بالا-چپ
    drawCircle(
        color = Color.White.copy(alpha = 0.80f),
        radius = radius * 0.24f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
    )
}

/**
 * لایه تیره مستقل (sibling) برای مودال خروج تا Semantics درخت Compose ادغام نشود.
 */
@Composable
internal fun DotsAndBoxesSiblingModalOverlay(
    onDismiss: () -> Unit,
    maxWidth: Dp = 400.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    // Separate sibling scrim to preserve unmerged Compose semantics
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(30f)
            .background(Color(0xBC060403))
            .pointerInput(onDismiss) {
                detectTapGestures { onDismiss() }
            },
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(31f)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            shape = RoundedCornerShape(20.dp),
            color = DotsAndBoxesTablePalette.WalnutCard,
            border = BorderStroke(1.6.dp, dbBrassBorderBrush()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                content = content,
            )
        }
    }
}
