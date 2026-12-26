package com.example.ui.kahroba

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.kahroba.KahrobaArtMotif
import com.example.game.kahroba.KahrobaCard
import com.example.game.kahroba.KahrobaCity
import com.example.game.kahroba.KahrobaGem
import com.example.game.kahroba.KahrobaNoble
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * پالت رنگی واقعی و درخشان گوهرهای سه‌بعدی «کهربا» (Splendor).
 */
data class KahrobaGemColors(
    val highlight: Color,
    val primary: Color,
    val deep: Color,
    val rimLight: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val chipSide: Color
)

fun kahrobaGemColors(gem: KahrobaGem): KahrobaGemColors = when (gem) {
    KahrobaGem.DIAMOND -> KahrobaGemColors(
        highlight = Color(0xFFFFFFFF),
        primary = Color(0xFFCBD5E1),
        deep = Color(0xFF64748B),
        rimLight = Color(0xFFE0F2FE),
        badgeBg = Color(0xFFF1F5F9),
        badgeText = Color(0xFF0F172A),
        chipSide = Color(0xFF94A3B8)
    )
    KahrobaGem.SAPPHIRE -> KahrobaGemColors(
        highlight = Color(0xFFBFDBFE),
        primary = Color(0xFF2563EB),
        deep = Color(0xFF1E3A8A),
        rimLight = Color(0xFF93C5FD),
        badgeBg = Color(0xFF1D4ED8),
        badgeText = Color.White,
        chipSide = Color(0xFF172554)
    )
    KahrobaGem.EMERALD -> KahrobaGemColors(
        highlight = Color(0xFFA7F3D0),
        primary = Color(0xFF059669),
        deep = Color(0xFF064E3B),
        rimLight = Color(0xFF6EE7B7),
        badgeBg = Color(0xFF047857),
        badgeText = Color.White,
        chipSide = Color(0xFF022C22)
    )
    KahrobaGem.RUBY -> KahrobaGemColors(
        highlight = Color(0xFFFECACA),
        primary = Color(0xFFDC2626),
        deep = Color(0xFF7F1D1D),
        rimLight = Color(0xFFFCA5A5),
        badgeBg = Color(0xFFB91C1C),
        badgeText = Color.White,
        chipSide = Color(0xFF450A0A)
    )
    KahrobaGem.ONYX -> KahrobaGemColors(
        highlight = Color(0xFF94A3B8),
        primary = Color(0xFF334155),
        deep = Color(0xFF0F172A),
        rimLight = Color(0xFFCBD5E1),
        badgeBg = Color(0xFF1E293B),
        badgeText = Color(0xFFF8FAFC),
        chipSide = Color(0xFF020617)
    )
    KahrobaGem.GOLD -> KahrobaGemColors(
        highlight = Color(0xFFFFFBEB),
        primary = Color(0xFFF59E0B),
        deep = Color(0xFFB45309),
        rimLight = Color(0xFFFDE68A),
        badgeBg = Color(0xFFD97706),
        badgeText = Color(0xFF451A03),
        chipSide = Color(0xFF78350F)
    )
}

/**
 * ترسیم گوهر تراش‌خورده سه‌بعدی با انعکاس نور داخلی، وجه‌های سایه‌دار و درخشش سطحی.
 */
fun DrawScope.drawFacetedGem3D(
    gem: KahrobaGem,
    center: Offset,
    radius: Float
) {
    val c = kahrobaGemColors(gem)
    when (gem) {
        KahrobaGem.DIAMOND -> {
            // Brilliant octagonal white-ice crystal
            val outer = polygonPath(center, radius, sides = 8, startAngleDeg = 22.5)
            val crown = polygonPath(center, radius * 0.56f, sides = 8, startAngleDeg = 22.5)
            drawPath(
                outer,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White, Color(0xFFE0F2FE), c.primary, c.deep),
                    start = Offset(center.x - radius, center.y - radius),
                    end = Offset(center.x + radius, center.y + radius)
                )
            )
            // Facet spokes
            for (i in 0 until 8) {
                val a = Math.toRadians(22.5 + i * 45.0)
                val ox = center.x + (cos(a) * radius).toFloat()
                val oy = center.y + (sin(a) * radius).toFloat()
                val ix = center.x + (cos(a) * radius * 0.56f).toFloat()
                val iy = center.y + (sin(a) * radius * 0.56f).toFloat()
                drawLine(Color.White.copy(alpha = 0.72f), Offset(ix, iy), Offset(ox, oy), strokeWidth = (radius * 0.09f).coerceAtLeast(0.8f))
            }
            drawPath(
                crown,
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFE0F2FE), Color(0xFF93C5FD).copy(alpha = 0.6f)),
                    center = Offset(center.x - radius * 0.16f, center.y - radius * 0.16f),
                    radius = radius * 0.7f
                )
            )
            drawPath(outer, color = Color(0xFF475569).copy(alpha = 0.75f), style = Stroke(width = (radius * 0.1f).coerceAtLeast(0.9f)))
            drawCircle(Color.White, radius = radius * 0.16f, center = Offset(center.x - radius * 0.2f, center.y - radius * 0.24f))
        }
        KahrobaGem.SAPPHIRE -> {
            // Royal blue cushion cut
            val rectSize = Size(radius * 1.72f, radius * 1.62f)
            val tl = Offset(center.x - rectSize.width / 2f, center.y - rectSize.height / 2f)
            val cr = CornerRadius(radius * 0.52f, radius * 0.52f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(c.highlight, c.primary, c.deep),
                    start = tl,
                    end = Offset(tl.x + rectSize.width, tl.y + rectSize.height)
                ),
                topLeft = tl,
                size = rectSize,
                cornerRadius = cr
            )
            // Table facet
            val innerSize = Size(rectSize.width * 0.58f, rectSize.height * 0.58f)
            val itl = Offset(center.x - innerSize.width / 2f, center.y - innerSize.height / 2f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFDBEAFE), c.primary),
                    start = itl,
                    end = Offset(itl.x + innerSize.width, itl.y + innerSize.height)
                ),
                topLeft = itl,
                size = innerSize,
                cornerRadius = CornerRadius(radius * 0.24f, radius * 0.24f)
            )
            drawLine(c.highlight.copy(alpha = 0.75f), Offset(tl.x + radius * 0.18f, tl.y + radius * 0.18f), itl, strokeWidth = (radius * 0.08f).coerceAtLeast(0.8f))
            drawLine(c.deep.copy(alpha = 0.7f), Offset(tl.x + rectSize.width - radius * 0.18f, tl.y + rectSize.height - radius * 0.18f), Offset(itl.x + innerSize.width, itl.y + innerSize.height), strokeWidth = (radius * 0.08f).coerceAtLeast(0.8f))
            drawRoundRect(Color(0xFF0F172A).copy(alpha = 0.55f), topLeft = tl, size = rectSize, cornerRadius = cr, style = Stroke(width = (radius * 0.1f).coerceAtLeast(0.9f)))
            drawCircle(Color.White.copy(alpha = 0.9f), radius = radius * 0.15f, center = Offset(center.x - radius * 0.24f, center.y - radius * 0.24f))
        }
        KahrobaGem.EMERALD -> {
            // Vivid green step-cut emerald octagon
            val w = radius * 1.48f
            val h = radius * 1.82f
            val cut = radius * 0.38f
            val outer = emeraldCutPath(center, w, h, cut)
            val inner = emeraldCutPath(center, w * 0.62f, h * 0.62f, cut * 0.6f)
            drawPath(
                outer,
                brush = Brush.linearGradient(
                    colors = listOf(c.highlight, c.primary, c.deep),
                    start = Offset(center.x - w / 2f, center.y - h / 2f),
                    end = Offset(center.x + w / 2f, center.y + h / 2f)
                )
            )
            drawPath(
                inner,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFD1FAE5), c.primary, Color(0xFF047857)),
                    start = Offset(center.x - w * 0.3f, center.y - h * 0.3f),
                    end = Offset(center.x + w * 0.3f, center.y + h * 0.3f)
                )
            )
            drawPath(outer, color = Color(0xFF022C22), style = Stroke(width = (radius * 0.1f).coerceAtLeast(0.9f)))
            drawPath(inner, color = Color.White.copy(alpha = 0.6f), style = Stroke(width = (radius * 0.07f).coerceAtLeast(0.7f)))
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(center.x - w * 0.2f, center.y - h * 0.22f),
                end = Offset(center.x - w * 0.04f, center.y - h * 0.08f),
                strokeWidth = (radius * 0.13f).coerceAtLeast(1.1f)
            )
        }
        KahrobaGem.RUBY -> {
            // Deep crimson faceted marquise / oval drop
            val outer = Path().apply {
                moveTo(center.x, center.y - radius * 0.98f)
                cubicTo(center.x + radius * 0.85f, center.y - radius * 0.42f, center.x + radius * 0.85f, center.y + radius * 0.42f, center.x, center.y + radius * 0.98f)
                cubicTo(center.x - radius * 0.85f, center.y + radius * 0.42f, center.x - radius * 0.85f, center.y - radius * 0.42f, center.x, center.y - radius * 0.98f)
                close()
            }
            val inner = Path().apply {
                moveTo(center.x, center.y - radius * 0.56f)
                lineTo(center.x + radius * 0.42f, center.y)
                lineTo(center.x, center.y + radius * 0.56f)
                lineTo(center.x - radius * 0.42f, center.y)
                close()
            }
            drawPath(
                outer,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFCA5A5), c.primary, c.deep),
                    center = Offset(center.x - radius * 0.2f, center.y - radius * 0.28f),
                    radius = radius * 1.4f
                )
            )
            drawPath(inner, color = Color(0xFFFEE2E2).copy(alpha = 0.42f))
            drawPath(outer, color = Color(0xFF450A0A), style = Stroke(width = (radius * 0.1f).coerceAtLeast(0.9f)))
            drawPath(inner, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = (radius * 0.06f).coerceAtLeast(0.7f)))
            drawCircle(Color.White.copy(alpha = 0.9f), radius = radius * 0.15f, center = Offset(center.x - radius * 0.18f, center.y - radius * 0.30f))
        }
        KahrobaGem.ONYX -> {
            // Jet-black beveled hexagon with metallic sheen
            val outer = polygonPath(center, radius * 0.96f, sides = 6, startAngleDeg = -90.0)
            val inner = polygonPath(center, radius * 0.56f, sides = 6, startAngleDeg = -90.0)
            drawPath(
                outer,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF64748B), Color(0xFF1E293B), Color(0xFF020617)),
                    start = Offset(center.x - radius, center.y - radius),
                    end = Offset(center.x + radius, center.y + radius)
                )
            )
            drawPath(
                inner,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF475569), Color(0xFF0F172A)),
                    start = Offset(center.x - radius * 0.5f, center.y - radius * 0.5f),
                    end = Offset(center.x + radius * 0.5f, center.y + radius * 0.5f)
                )
            )
            drawPath(outer, color = Color(0xFFE2E8F0).copy(alpha = 0.72f), style = Stroke(width = (radius * 0.1f).coerceAtLeast(0.9f)))
            drawLine(
                color = Color.White.copy(alpha = 0.68f),
                start = Offset(center.x - radius * 0.42f, center.y - radius * 0.28f),
                end = Offset(center.x + radius * 0.06f, center.y - radius * 0.58f),
                strokeWidth = (radius * 0.14f).coerceAtLeast(1.0f)
            )
        }
        KahrobaGem.GOLD -> {
            // Luminous stacked gold/amber ingots
            val barW = radius * 1.15f
            val barH = radius * 0.52f
            fun drawBar(cx: Float, cy: Float) {
                val tl = Offset(cx - barW / 2f, cy - barH / 2f)
                val barPath = Path().apply {
                    moveTo(tl.x + barW * 0.12f, tl.y)
                    lineTo(tl.x + barW * 0.88f, tl.y)
                    lineTo(tl.x + barW, tl.y + barH)
                    lineTo(tl.x, tl.y + barH)
                    close()
                }
                drawPath(
                    barPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFACC15), Color(0xFFD97706), Color(0xFF92400E)),
                        start = tl,
                        end = Offset(tl.x + barW, tl.y + barH)
                    )
                )
                drawPath(barPath, color = Color(0xFF78350F), style = Stroke(width = (radius * 0.08f).coerceAtLeast(0.8f)))
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(tl.x + barW * 0.18f, tl.y + barH * 0.28f),
                    end = Offset(tl.x + barW * 0.65f, tl.y + barH * 0.28f),
                    strokeWidth = (radius * 0.09f).coerceAtLeast(0.8f)
                )
            }
            drawBar(center.x - radius * 0.34f, center.y + radius * 0.30f)
            drawBar(center.x + radius * 0.34f, center.y + radius * 0.30f)
            drawBar(center.x, center.y - radius * 0.22f)
        }
    }
}

private fun polygonPath(
    center: Offset,
    radius: Float,
    sides: Int,
    startAngleDeg: Double
): Path = Path().apply {
    for (i in 0 until sides) {
        val a = Math.toRadians(startAngleDeg + i * (360.0 / sides))
        val x = center.x + (cos(a) * radius).toFloat()
        val y = center.y + (sin(a) * radius).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun emeraldCutPath(center: Offset, width: Float, height: Float, cut: Float): Path {
    val l = center.x - width / 2f
    val r = center.x + width / 2f
    val t = center.y - height / 2f
    val b = center.y + height / 2f
    return Path().apply {
        moveTo(l + cut, t)
        lineTo(r - cut, t)
        lineTo(r, t + cut)
        lineTo(r, b - cut)
        lineTo(r - cut, b)
        lineTo(l + cut, b)
        lineTo(l, b - cut)
        lineTo(l, t + cut)
        close()
    }
}

/**
 * ژتون پوکری سه‌بعدی با دیواره استوانه‌ای برجسته، نوارهای عاجی دور لبه و گوهر تراش‌خورده در مرکز.
 */
@Composable
fun KahrobaTokenChip3D(
    gem: KahrobaGem,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
    thicknessFraction: Float = 0.16f
) {
    val c = kahrobaGemColors(gem)
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension * 0.44f
        val cx = this.size.width / 2f
        val thickness = (r * 2f * thicknessFraction).coerceAtLeast(3f)
        val topCy = this.size.height / 2f - thickness * 0.45f
        val botCy = topCy + thickness

        // Soft cast shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.36f),
            radius = r * 1.03f,
            center = Offset(cx, botCy + 2.5f)
        )

        // Extruded 3D side wall
        drawCircle(color = c.chipSide, radius = r, center = Offset(cx, botCy))
        drawRect(
            color = c.chipSide,
            topLeft = Offset(cx - r, topCy),
            size = Size(r * 2f, thickness)
        )
        // Side ivory inlay stripes
        for (i in -2..2) {
            val sx = cx + i * r * 0.36f
            drawLine(
                color = Color(0xFFFDF8EE).copy(alpha = 0.72f),
                start = Offset(sx, topCy + r * 0.76f),
                end = Offset(sx, botCy + r * 0.76f),
                strokeWidth = (r * 0.16f).coerceAtLeast(1.8f)
            )
        }

        // Top glossy poker chip face
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c.highlight, c.primary, c.deep),
                center = Offset(cx - r * 0.25f, topCy - r * 0.25f),
                radius = r * 1.35f
            ),
            radius = r,
            center = Offset(cx, topCy)
        )

        // 8 alternating cream rim inlays
        val stripeStroke = (r * 0.17f).coerceAtLeast(2.2f)
        for (i in 0 until 8) {
            rotate(degrees = i * 45f, pivot = Offset(cx, topCy)) {
                drawLine(
                    color = Color(0xFFFFFBF0).copy(alpha = 0.92f),
                    start = Offset(cx, topCy - r + stripeStroke * 0.45f),
                    end = Offset(cx, topCy - r * 0.74f),
                    strokeWidth = stripeStroke
                )
            }
        }

        // Outer metallic bezel ring
        drawCircle(
            color = if (gem == KahrobaGem.GOLD) Color(0xFFFEF08A) else Color(0xFFFDF8EE).copy(alpha = 0.85f),
            radius = r * 0.96f,
            center = Offset(cx, topCy),
            style = Stroke(width = (r * 0.06f).coerceAtLeast(0.8f))
        )

        // Recessed center medallion
        val medR = r * 0.68f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFDF7), Color(0xFFEDE6D6)),
                center = Offset(cx, topCy),
                radius = medR * 1.15f
            ),
            radius = medR,
            center = Offset(cx, topCy)
        )
        drawCircle(
            color = c.deep.copy(alpha = 0.65f),
            radius = medR,
            center = Offset(cx, topCy),
            style = Stroke(width = (r * 0.07f).coerceAtLeast(0.9f))
        )

        // Center sculpted 3D gemstone
        drawFacetedGem3D(gem = gem, center = Offset(cx, topCy), radius = medR * 0.76f)
    }
}

/**
 * پشته سه‌بعدی واقعی ژتون‌های پوکری بانک (`۱..۷` ژتون چیده‌شده روی هم)
 * با بج تعداد فارسی و حلقه انتخاب درخشان.
 */
@Composable
fun KahrobaTokenStack3D(
    gem: KahrobaGem,
    count: Int,
    stagedCount: Int = 0,
    isDoubleEligible: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    chipSize: Dp = 44.dp
) {
    val c = kahrobaGemColors(gem)
    val stackLayers = count.coerceIn(0, 7)
    val isSelected = stagedCount > 0
    val liftY = if (isSelected) (-6).dp else 0.dp

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isSelected -> Color(0x44FBBF24)
                    isDoubleEligible && enabled -> Color(0x18FDE68A)
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (isSelected) 2.dp else if (isDoubleEligible && enabled) 1.dp else 0.dp,
                color = when {
                    isSelected -> Color(0xFFFDE047)
                    isDoubleEligible && enabled -> Color(0x66FDE68A)
                    else -> Color.Transparent
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = enabled && count > 0, onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(width = chipSize, height = chipSize + 10.dp)
                .offset(y = liftY),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (stackLayers == 0) {
                // Empty socket ring
                Canvas(modifier = Modifier.size(chipSize * 0.86f).align(Alignment.Center)) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = size.minDimension * 0.42f,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            } else {
                // Render visible physical chip edges under the top chip
                val lowerEdges = (stackLayers - 1).coerceAtMost(5)
                Canvas(
                    modifier = Modifier
                        .size(width = chipSize, height = chipSize + 10.dp)
                ) {
                    val r = chipSize.toPx() * 0.44f
                    val cx = size.width / 2f
                    val baseCy = size.height - r - 2.dp.toPx()
                    val step = 2.4.dp.toPx()
                    for (layer in 0 until lowerEdges) {
                        val y = baseCy - layer * step
                        drawCircle(color = c.chipSide, radius = r, center = Offset(cx, y))
                        drawCircle(
                            color = Color(0xFFFDF8EE).copy(alpha = 0.35f),
                            radius = r,
                            center = Offset(cx, y),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
                KahrobaTokenChip3D(
                    gem = gem,
                    size = chipSize,
                    modifier = Modifier.offset(y = -(lowerEdges * 2.2f).dp)
                )
            }

            // Crisp Persian count pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-1).dp),
                shape = CircleShape,
                color = if (count == 0) Color(0xFF475569) else Color(0xFF0F172A),
                border = BorderStroke(1.2.dp, if (isSelected) Color(0xFFFDE047) else Color(0xFFFDF8EE))
            ) {
                Text(
                    text = PersianDigits.format(count),
                    color = if (count == 0) Color(0xFF94A3B8) else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }

            if (stagedCount > 0) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFF59E0B),
                    border = BorderStroke(1.dp, Color(0xFF451A03))
                ) {
                    Text(
                        text = "+${PersianDigits.format(stagedCount)}",
                        color = Color(0xFF451A03),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                    )
                }
            }
        }
        Text(
            text = gem.shortTitleFa,
            color = if (count > 0) Color(0xFFFFFBEB) else Color(0xFF94A3B8),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * کارت توسعه اصیل «کهربا» (Splendor) با قاب طلایی سه‌بعدی:
 * - نوار عاجی نیمه‌شفاف بالایی: امتیاز پرستیژ برجسته (چپ) + گوهر سه‌بعدی دائمی (راست)
 * - تصویرگری رویه‌ای متناسب با سطح کارت (معدن، کاروان/کشتی، کاخ/بازار طلایی)
 * - دایره‌های رنگی هزینه در پایین چپ با اعداد فارسی پرکنتراست
 * - هاله زمردی لطیف برای کارت‌های قابل خرید در نوبت بازیکن فعال
 */
@Composable
fun KahrobaDevelopmentCardView(
    card: KahrobaCard,
    isAffordable: Boolean = false,
    isCompact: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (card.isRedacted) {
        KahrobaDeckBackView(
            tier = card.tier,
            remainingCount = null,
            labelOverride = "محرمانه",
            onClick = onClick,
            modifier = modifier
        )
        return
    }

    val pulseAlpha by rememberInfiniteTransition(label = "card_afford_glow").animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "card_afford_alpha"
    )

    val corner = if (isCompact) 8.dp else 16.dp
    val borderColor = if (isAffordable) {
        Color(0xFF34D399).copy(alpha = pulseAlpha)
    } else {
        Color(0xFFD97706).copy(alpha = 0.85f)
    }
    val borderWidth = if (isAffordable) (if (isCompact) 2.2.dp else 3.dp) else 1.3.dp

    val costEntries = KahrobaGem.STANDARD_GEMS
        .mapNotNull { g -> card.cost[g]?.takeIf { it > 0 }?.let { g to it } }

    Box(
        modifier = modifier
            .shadow(if (isAffordable) 6.dp else 3.dp, RoundedCornerShape(corner))
            .clip(RoundedCornerShape(corner))
            .background(Color(0xFF1E293B))
            .border(borderWidth, borderColor, RoundedCornerShape(corner))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        // Tier-themed procedural background illustration
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTierArtMotif(tier = card.tier, motif = card.artMotif, bonusGem = card.bonusGem)
        }

        // Top translucent ivory frosted strip: Prestige (left) + Bonus Gem (right)
        val headerH = if (isCompact) 19.dp else 44.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerH)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xEBFDFBF5),
                            Color(0xC8F8F1E1),
                            Color(0xDCFDFBF5)
                        )
                    )
                )
                .border(0.5.dp, Color(0x88B45309))
                .padding(horizontal = if (isCompact) 3.dp else 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Bold Engraved Prestige Points (1..5)
            Text(
                text = if (card.prestigePoints > 0) PersianDigits.format(card.prestigePoints) else "",
                color = Color(0xFF1E293B),
                fontSize = if (isCompact) 13.sp else 28.sp,
                fontWeight = FontWeight.Black,
                lineHeight = if (isCompact) 14.sp else 30.sp
            )
            // Right: Sculpted 3D Gem Bonus Icon
            val gemDp = if (isCompact) 14.dp else 30.dp
            Canvas(modifier = Modifier.size(gemDp)) {
                drawFacetedGem3D(
                    gem = card.bonusGem,
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension * 0.44f
                )
            }
        }

        // Bottom-left vertical Gem Cost Circles
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = if (isCompact) 2.5.dp else 8.dp, bottom = if (isCompact) 2.5.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 1.2.dp else 4.dp)
        ) {
            costEntries.forEach { (gem, qty) ->
                val gc = kahrobaGemColors(gem)
                val badgeSize = if (isCompact) 12.5.dp else 28.dp
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(CircleShape)
                        .background(gc.badgeBg)
                        .border(if (isCompact) 1.dp else 2.dp, Color.White.copy(alpha = 0.92f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.format(qty),
                        color = gc.badgeText,
                        fontSize = if (isCompact) 8.sp else 14.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = if (isCompact) 8.sp else 14.sp
                    )
                }
            }
        }

        // Subtle emerald affordable corner dot
        if (isAffordable) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(if (isCompact) 2.5.dp else 8.dp)
                    .size(if (isCompact) 10.dp else 22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF059669))
                    .border(1.dp, Color(0xFFECFDF5), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✓",
                    color = Color.White,
                    fontSize = if (isCompact) 6.5.sp else 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

/**
 * تصویرگری رویه‌ای دقیق سطوح ۱ (معدن)، ۲ (کاروان و کوره) و ۳ (کاخ و خزانه).
 */
private fun DrawScope.drawTierArtMotif(
    tier: Int,
    motif: KahrobaArtMotif,
    bonusGem: KahrobaGem
) {
    val gemAccent = kahrobaGemColors(bonusGem).primary
    when (tier) {
        1 -> {
            // Warm subterranean mine cavern backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF271F19), Color(0xFF433022), Color(0xFF1A1410))
                )
            )
            // Lantern glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x88FBBF24), Color(0x28D97706), Color.Transparent),
                    center = Offset(size.width * 0.68f, size.height * 0.42f),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(size.width * 0.68f, size.height * 0.42f),
                radius = size.maxDimension * 0.55f
            )
            // Timber support beams
            val beamColor = Color(0xFF5C3A21)
            drawRect(beamColor, topLeft = Offset(size.width * 0.16f, size.height * 0.18f), size = Size(size.width * 0.08f, size.height * 0.82f))
            drawRect(beamColor, topLeft = Offset(size.width * 0.78f, size.height * 0.18f), size = Size(size.width * 0.08f, size.height * 0.82f))
            drawRect(beamColor, topLeft = Offset(0f, size.height * 0.30f), size = Size(size.width, size.height * 0.07f))
            // Raw sparkling gem ore veins in rock
            val veins = listOf(
                Offset(size.width * 0.56f, size.height * 0.62f) to size.minDimension * 0.11f,
                Offset(size.width * 0.68f, size.height * 0.72f) to size.minDimension * 0.09f,
                Offset(size.width * 0.48f, size.height * 0.78f) to size.minDimension * 0.08f
            )
            veins.forEach { (pt, r) ->
                drawFacetedGem3D(bonusGem, pt, r)
            }
            if (motif == KahrobaArtMotif.MINE_LANTERN) {
                drawCircle(Color(0xFFFEF08A), radius = size.minDimension * 0.06f, center = Offset(size.width * 0.68f, size.height * 0.44f))
            }
        }
        2 -> {
            // Amber sunset caravan / coastal merchant horizon
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF78350F), Color(0xFFD97706), Color(0xFF1E3A8A).copy(alpha = 0.75f))
                )
            )
            // Warm sun disk
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xCCFEF08A), Color(0x33F59E0B), Color.Transparent),
                    center = Offset(size.width * 0.72f, size.height * 0.42f),
                    radius = size.minDimension * 0.48f
                ),
                center = Offset(size.width * 0.72f, size.height * 0.42f),
                radius = size.minDimension * 0.48f
            )
            when (motif) {
                KahrobaArtMotif.MERCHANT_SHIP -> {
                    // Sea waves
                    drawRect(Color(0xFF0F3D6E), topLeft = Offset(0f, size.height * 0.68f), size = Size(size.width, size.height * 0.34f))
                    // Hull & sail
                    val hull = Path().apply {
                        moveTo(size.width * 0.34f, size.height * 0.70f)
                        lineTo(size.width * 0.88f, size.height * 0.70f)
                        lineTo(size.width * 0.78f, size.height * 0.83f)
                        lineTo(size.width * 0.44f, size.height * 0.83f)
                        close()
                    }
                    drawPath(hull, Color(0xFF451A03))
                    val sail = Path().apply {
                        moveTo(size.width * 0.60f, size.height * 0.34f)
                        quadraticTo(size.width * 0.82f, size.height * 0.52f, size.width * 0.62f, size.height * 0.68f)
                        close()
                    }
                    drawPath(sail, Color(0xFFFFFBEB).copy(alpha = 0.9f))
                }
                else -> {
                    // Rolling Persian sand dunes & arched caravan dome
                    val dune1 = Path().apply {
                        moveTo(0f, size.height * 0.74f)
                        quadraticTo(size.width * 0.45f, size.height * 0.52f, size.width, size.height * 0.76f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(dune1, Color(0xFF451A03).copy(alpha = 0.85f))
                    // Silhouette caravan tent / furnace arch tinted with gem
                    drawCircle(gemAccent.copy(alpha = 0.55f), radius = size.minDimension * 0.16f, center = Offset(size.width * 0.66f, size.height * 0.66f))
                    drawRoundRect(
                        color = Color(0xFFFDE68A).copy(alpha = 0.45f),
                        topLeft = Offset(size.width * 0.58f, size.height * 0.56f),
                        size = Size(size.width * 0.18f, size.height * 0.22f),
                        cornerRadius = CornerRadius(size.minDimension * 0.1f, size.minDimension * 0.1f)
                    )
                }
            }
        }
        else -> {
            // Tier 3: Royal Sapphire & Gilded Palace / Grand Bazaar
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF312E81))
                )
            )
            // Radiant golden palace halo
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x80FDE047), Color(0x22F59E0B), Color.Transparent),
                    center = Offset(size.width * 0.64f, size.height * 0.48f),
                    radius = size.maxDimension * 0.58f
                ),
                center = Offset(size.width * 0.64f, size.height * 0.48f),
                radius = size.maxDimension * 0.58f
            )
            // Central Persian dome + flanking minarets
            val domeColor = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFD97706), Color(0xFF78350F)))
            val cx = size.width * 0.64f
            drawRect(Color(0xFF1E1B4B), topLeft = Offset(0f, size.height * 0.72f), size = Size(size.width, size.height * 0.30f))
            // Dome
            drawCircle(brush = domeColor, radius = size.width * 0.20f, center = Offset(cx, size.height * 0.58f))
            drawRect(color = Color(0xFFB45309), topLeft = Offset(cx - size.width * 0.22f, size.height * 0.58f), size = Size(size.width * 0.44f, size.height * 0.28f))
            // Minarets
            drawRect(color = Color(0xFFD97706), topLeft = Offset(cx - size.width * 0.28f, size.height * 0.38f), size = Size(size.width * 0.06f, size.height * 0.46f))
            drawRect(color = Color(0xFFD97706), topLeft = Offset(cx + size.width * 0.22f, size.height * 0.38f), size = Size(size.width * 0.06f, size.height * 0.46f))
            // Glowing arched portal tinted with card bonus gem
            drawRoundRect(
                color = gemAccent.copy(alpha = 0.85f),
                topLeft = Offset(cx - size.width * 0.08f, size.height * 0.66f),
                size = Size(size.width * 0.16f, size.height * 0.20f),
                cornerRadius = CornerRadius(size.width * 0.08f, size.width * 0.08f)
            )
            // Gold finial spire
            drawLine(Color(0xFFFEF08A), Offset(cx, size.height * 0.30f), Offset(cx, size.height * 0.42f), strokeWidth = 2f)
        }
    }
}

/**
 * پشت کارت اصیل دسته‌های سه‌گانه (`•` زمردی، `••` کهربایی، `•••` لاجوردی).
 */
@Composable
fun KahrobaDeckBackView(
    tier: Int,
    remainingCount: Int?,
    labelOverride: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (topCol, botCol, pipCol) = when (tier) {
        1 -> Triple(Color(0xFF065F46), Color(0xFF022C22), Color(0xFF6EE7B7))
        2 -> Triple(Color(0xFFB45309), Color(0xFF451A03), Color(0xFFFDE68A))
        else -> Triple(Color(0xFF1E40AF), Color(0xFF172554), Color(0xFF93C5FD))
    }

    Box(
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(topCol, botCol)))
            .border(1.5.dp, Color(0xFFD97706), RoundedCornerShape(8.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 4.dp.toPx()
            drawRoundRect(
                color = Color(0x55FDE68A),
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2f, size.height - pad * 2f),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
            // Filigree diamond
            val cx = size.width / 2f
            val cy = size.height / 2f
            val d = Path().apply {
                moveTo(cx, cy - size.height * 0.28f)
                lineTo(cx + size.width * 0.26f, cy)
                lineTo(cx, cy + size.height * 0.28f)
                lineTo(cx - size.width * 0.26f, cy)
                close()
            }
            drawPath(d, color = Color(0x28FDE68A))
            drawPath(d, color = Color(0x66FDE68A), style = Stroke(1.dp.toPx()))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (remainingCount != null) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(0.8.dp, Color(0x99FDE68A))
                ) {
                    Text(
                        text = PersianDigits.format(remainingCount),
                        color = Color(0xFFFFFBEB),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            if (labelOverride != null) {
                Text(
                    text = labelOverride,
                    color = Color(0xFFFEF3C7),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                repeat(tier.coerceIn(1, 3)) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(pipCol)
                            .border(0.6.dp, Color.White, CircleShape)
                    )
                }
            }
        }
    }
}

/**
 * کاشی مربعی اصیل «اشراف‌زاده» (`+۳` امتیاز پرستیژ) با نیازمندی‌های کارتی مربعی.
 */
@Composable
fun KahrobaNobleTileView(
    noble: KahrobaNoble,
    playerBonuses: Map<KahrobaGem, Int>,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reqList = KahrobaGem.STANDARD_GEMS
        .mapNotNull { g -> noble.requiredBonuses[g]?.takeIf { it > 0 }?.let { g to it } }
    val missingCards = reqList.sumOf { (g, req) -> (req - (playerBonuses[g] ?: 0)).coerceAtLeast(0) }
    val oneAway = missingCards == 1

    val borderCol = when {
        isHighlighted || missingCards == 0 -> Color(0xFFFDE047)
        oneAway -> Color(0xFFF59E0B)
        else -> Color(0xFFB45309)
    }

    val portraitPalettes = listOf(
        Color(0xFF4C1D95) to Color(0xFF9D174D),
        Color(0xFF1E3A8A) to Color(0xFF0F766E),
        Color(0xFF7F1D1D) to Color(0xFF78350F),
        Color(0xFF064E3B) to Color(0xFF1E3A8A),
        Color(0xFF581C87) to Color(0xFF334155)
    )
    val (p1, p2) = portraitPalettes[noble.emblemIndex % portraitPalettes.size]

    Box(
        modifier = modifier
            .shadow(if (oneAway || isHighlighted) 6.dp else 3.dp, RoundedCornerShape(9.dp))
            .clip(RoundedCornerShape(9.dp))
            .background(Brush.linearGradient(listOf(p1, p2)))
            .border(if (oneAway || isHighlighted) 2.2.dp else 1.2.dp, borderCol, RoundedCornerShape(9.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        // Subtle royal crest silhouette
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.68f
            val cy = size.height * 0.56f
            // Crown
            val crown = Path().apply {
                moveTo(cx - 10.dp.toPx(), cy - 6.dp.toPx())
                lineTo(cx - 12.dp.toPx(), cy - 16.dp.toPx())
                lineTo(cx - 5.dp.toPx(), cy - 11.dp.toPx())
                lineTo(cx, cy - 19.dp.toPx())
                lineTo(cx + 5.dp.toPx(), cy - 11.dp.toPx())
                lineTo(cx + 12.dp.toPx(), cy - 16.dp.toPx())
                lineTo(cx + 10.dp.toPx(), cy - 6.dp.toPx())
                close()
            }
            drawPath(crown, Color(0x99FDE68A))
            drawCircle(Color(0x44FFFBEB), radius = 10.dp.toPx(), center = Offset(cx, cy + 4.dp.toPx()))
        }

        // Top-left frosted prestige badge (3)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xEAFDFBF5))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
            Text(
                text = PersianDigits.format(noble.prestigePoints),
                color = Color(0xFF1E293B),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 11.sp
            )
        }

        // Vertical miniature SQUARE card-bonus badges (distinct from circular token costs!)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 3.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            reqList.forEach { (gem, req) ->
                val gc = kahrobaGemColors(gem)
                val met = (playerBonuses[gem] ?: 0) >= req
                Box(
                    modifier = Modifier
                        .size(width = 13.dp, height = 15.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(gc.badgeBg)
                        .border(
                            width = if (met) 1.5.dp else 1.dp,
                            color = if (met) Color(0xFF34D399) else Color.White.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(3.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.format(req),
                        color = gc.badgeText,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 8.5.sp
                    )
                }
            }
        }
    }
}

/**
 * کاشی شهر باستانی برای گونه «شهرهای کهربا» (`CITIES_OF_KAHROBA`).
 */
@Composable
fun KahrobaCityTileView(
    city: KahrobaCity,
    playerPrestige: Int,
    playerBonuses: Map<KahrobaGem, Int>,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reqList = KahrobaGem.STANDARD_GEMS
        .mapNotNull { g -> city.requiredBonuses[g]?.takeIf { it > 0 }?.let { g to it } }
    val prestigeOk = playerPrestige >= city.requiredPrestige
    val bonusesOk = reqList.all { (g, req) -> (playerBonuses[g] ?: 0) >= req }
    val ready = prestigeOk && bonusesOk

    Box(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(9.dp))
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF1E3A8A), Color(0xFF0F766E))
                )
            )
            .border(if (ready) 2.2.dp else 1.3.dp, if (ready) Color(0xFF34D399) else Color(0xFFFBBF24), RoundedCornerShape(9.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 5.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = city.titleFa,
                    color = Color(0xFFFEF3C7),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (prestigeOk) Color(0xFF059669) else Color(0xEAFDFBF5))
                        .padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = PersianDigits.format(city.requiredPrestige),
                        color = if (prestigeOk) Color.White else Color(0xFF1E293B),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                reqList.forEach { (gem, req) ->
                    val gc = kahrobaGemColors(gem)
                    val met = (playerBonuses[gem] ?: 0) >= req
                    Box(
                        modifier = Modifier
                            .size(width = 13.dp, height = 14.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(gc.badgeBg)
                            .border(1.dp, if (met) Color(0xFF34D399) else Color.White, RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PersianDigits.format(req),
                            color = gc.badgeText,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

/**
 * نشانگر فشرده کارت تخفیف دائمی + تعداد ژتون برای پنل بازیکن یا حریفان.
 */
@Composable
fun KahrobaMiniBonusCard(
    gem: KahrobaGem,
    bonusCount: Int,
    tokenCount: Int? = null,
    compact: Boolean = true
) {
    val gc = kahrobaGemColors(gem)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = if (compact) 14.dp else 18.dp, height = if (compact) 18.dp else 23.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(gc.badgeBg.copy(alpha = if (bonusCount > 0) 1f else 0.42f))
                .border(0.9.dp, if (bonusCount > 0) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.4f), RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = PersianDigits.format(bonusCount),
                color = gc.badgeText,
                fontSize = if (compact) 8.5.sp else 10.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
        }
        if (tokenCount != null) {
            Text(
                text = PersianDigits.format(tokenCount),
                color = Color(0xFFFFFBEB).copy(alpha = if (tokenCount > 0) 1f else 0.45f),
                fontSize = if (compact) 8.sp else 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
