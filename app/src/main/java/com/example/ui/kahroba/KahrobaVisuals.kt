package com.example.ui.kahroba

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.kahroba.KahrobaArtMotif
import com.example.game.kahroba.KahrobaCard
import com.example.game.kahroba.KahrobaCity
import com.example.game.kahroba.KahrobaGem
import com.example.game.kahroba.KahrobaNoble
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * سبک فشرده و دقیق متون/اعداد درون بج‌های «کهربا».
 * جلوگیری از ارث‌بری `lineHeight = 25.sp` از `bodyLarge` در `Surface` تا بج‌ها به‌صورت دایره‌ای/قرصی تمیز رندر شوند.
 */
internal fun kahrobaTightTextStyle(
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.Black,
    textAlign: TextAlign = TextAlign.Center,
    lineHeightMultiplier: Float = 1.05f
): TextStyle = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontSize = fontSize,
    lineHeight = fontSize * lineHeightMultiplier,
    fontWeight = fontWeight,
    color = color,
    textAlign = textAlign,
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)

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
 * نگاشت منابع تصویری واقعی (فیزیکی) برای ژتون‌ها، پشت کارت‌ها، کارت‌های توسعه و اشراف‌زادگان.
 */
fun kahrobaChipDrawableRes(gem: KahrobaGem): Int = when (gem) {
    KahrobaGem.EMERALD -> R.drawable.ic_kh_chip_emerald
    KahrobaGem.DIAMOND -> R.drawable.ic_kh_chip_diamond
    KahrobaGem.SAPPHIRE -> R.drawable.ic_kh_chip_sapphire
    KahrobaGem.ONYX -> R.drawable.ic_kh_chip_onyx
    KahrobaGem.RUBY -> R.drawable.ic_kh_chip_ruby
    KahrobaGem.GOLD -> R.drawable.ic_kh_chip_gold
}

fun kahrobaCardBackDrawableRes(tier: Int): Int = when (tier) {
    1 -> R.drawable.ic_kh_card_back_t1
    2 -> R.drawable.ic_kh_card_back_t2
    else -> R.drawable.ic_kh_card_back_t3
}

fun kahrobaCardArtDrawableRes(card: KahrobaCard): Int {
    val variant = ((card.id.hashCode() and 0x7fffffff) % 6) + 1
    return when (card.tier) {
        1 -> when (variant) {
            1 -> R.drawable.img_kh_card_t1_1
            2 -> R.drawable.img_kh_card_t1_2
            3 -> R.drawable.img_kh_card_t1_3
            4 -> R.drawable.img_kh_card_t1_4
            5 -> R.drawable.img_kh_card_t1_5
            else -> R.drawable.img_kh_card_t1_6
        }
        2 -> when (variant) {
            1 -> R.drawable.img_kh_card_t2_1
            2 -> R.drawable.img_kh_card_t2_2
            3 -> R.drawable.img_kh_card_t2_3
            4 -> R.drawable.img_kh_card_t2_4
            5 -> R.drawable.img_kh_card_t2_5
            else -> R.drawable.img_kh_card_t2_6
        }
        else -> when (variant) {
            1 -> R.drawable.img_kh_card_t3_1
            2 -> R.drawable.img_kh_card_t3_2
            3 -> R.drawable.img_kh_card_t3_3
            4 -> R.drawable.img_kh_card_t3_4
            5 -> R.drawable.img_kh_card_t3_5
            else -> R.drawable.img_kh_card_t3_6
        }
    }
}

fun kahrobaNobleDrawableRes(noble: KahrobaNoble): Int {
    val idx = ((noble.emblemIndex.coerceAtLeast(0)) % 10) + 1
    return when (idx) {
        1 -> R.drawable.img_kh_noble_1
        2 -> R.drawable.img_kh_noble_2
        3 -> R.drawable.img_kh_noble_3
        4 -> R.drawable.img_kh_noble_4
        5 -> R.drawable.img_kh_noble_5
        6 -> R.drawable.img_kh_noble_6
        7 -> R.drawable.img_kh_noble_7
        8 -> R.drawable.img_kh_noble_8
        9 -> R.drawable.img_kh_noble_9
        else -> R.drawable.img_kh_noble_10
    }
}

/**
 * ژتون پوکری سه‌بعدی واقعی با تصویر فیزیکی برش‌خورده، سایه دایره‌ای طبیعی و لبه برجسته.
 */
@Composable
fun KahrobaTokenChip3D(
    gem: KahrobaGem,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
    thicknessFraction: Float = 0.16f
) {
    val c = kahrobaGemColors(gem)
    val chipRes = kahrobaChipDrawableRes(gem)
    val thicknessDp = (size * thicknessFraction * 0.55f).coerceAtLeast(2.dp)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Soft circular cast shadow + subtle extruded edge under chip
        Box(
            modifier = Modifier
                .size(size * 0.94f)
                .offset(y = thicknessDp + 1.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f))
        )
        Box(
            modifier = Modifier
                .size(size * 0.95f)
                .offset(y = thicknessDp * 0.65f)
                .clip(CircleShape)
                .background(c.chipSide)
                .border(0.7.dp, Color(0x55FFFBEB), CircleShape)
        )
        Image(
            painter = painterResource(id = chipRes),
            contentDescription = gem.titleFa,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .offset(y = -thicknessDp * 0.2f)
                .shadow(2.dp, CircleShape, clip = false)
        )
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
    val liftY = if (isSelected) (-3).dp else 0.dp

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
            .padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(width = chipSize + 10.dp, height = chipSize + 14.dp)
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
                // Render visible physical chip stack layers under the top real chip
                val lowerEdges = (stackLayers - 1).coerceAtMost(4)
                val chipRes = kahrobaChipDrawableRes(gem)
                for (layer in 0 until lowerEdges) {
                    val layerY = -(layer * 2.2f).dp
                    Box(
                        modifier = Modifier
                            .size(chipSize * 0.95f)
                            .offset(y = layerY + 1.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.32f))
                    )
                    Image(
                        painter = painterResource(id = chipRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(chipSize)
                            .offset(y = layerY)
                    )
                }
                KahrobaTokenChip3D(
                    gem = gem,
                    size = chipSize,
                    modifier = Modifier.offset(y = -(lowerEdges * 2.2f).dp)
                )
            }

            // Crisp circular Persian count badge tucked cleanly at corner without obscuring the gem
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(if (count == 0) Color(0xFF475569) else Color(0xFF0F172A))
                    .border(1.2.dp, if (isSelected) Color(0xFFFDE047) else Color(0xFFFDF8EE), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = PersianDigits.format(count),
                    style = kahrobaTightTextStyle(
                        fontSize = 11.sp,
                        color = if (count == 0) Color(0xFF94A3B8) else Color.White,
                        fontWeight = FontWeight.Black
                    )
                )
            }

            if (stagedCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 2.dp)
                        .height(17.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF59E0B))
                        .border(1.dp, Color(0xFF451A03), RoundedCornerShape(999.dp))
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+${PersianDigits.format(stagedCount)}",
                        style = kahrobaTightTextStyle(
                            fontSize = 10.sp,
                            color = Color(0xFF451A03),
                            fontWeight = FontWeight.Black
                        )
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = gem.shortTitleFa,
            style = kahrobaTightTextStyle(
                fontSize = 10.sp,
                color = if (count > 0) Color(0xFFFFFBEB) else Color(0xFF94A3B8),
                fontWeight = FontWeight.Bold,
                lineHeightMultiplier = 1.25f
            ),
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

    BoxWithConstraints(
        modifier = modifier
            .shadow(if (isAffordable) 6.dp else 3.dp, RoundedCornerShape(corner))
            .clip(RoundedCornerShape(corner))
            .background(Color(0xFF1E293B))
            .border(borderWidth, borderColor, RoundedCornerShape(corner))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        val headerH = if (isCompact) 24.dp else 46.dp
        val bodyAvail = (maxHeight - headerH - 8.dp).coerceAtLeast(48.dp)
        val badgeSpacing = if (isCompact) 2.dp else 4.dp
        val costBadgeSize = if (isCompact) {
            ((bodyAvail - badgeSpacing * 4) / 4.2f).coerceIn(13.dp, 20.dp)
        } else {
            28.dp
        }
        val costFontSp = if (isCompact) (costBadgeSize.value * 0.62f).sp else 15.sp

        // Full-bleed physical card illustration
        Image(
            painter = painterResource(id = kahrobaCardArtDrawableRes(card)),
            contentDescription = "${card.bonusGem.titleFa} سطح ${card.tier}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle inner vignette so cost circles & top strip always pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.16f),
                        0.32f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.38f)
                    )
                )
        )

        // Top frosted glass strip: Prestige (white/gold engraved) + 3D gem circle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerH)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xB8F8F4EC),
                            Color(0x94EAE2D3),
                            Color(0xB0F8F4EC)
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 4.dp else 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Engraved Prestige Points (1..5) with crisp dark ink + subtle gold/white highlight
                if (card.prestigePoints > 0) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = PersianDigits.format(card.prestigePoints),
                            style = kahrobaTightTextStyle(
                                fontSize = if (isCompact) 15.sp else 30.sp,
                                color = Color(0xCCFFFBEB),
                                fontWeight = FontWeight.Black
                            ),
                            modifier = Modifier.offset(x = 0.8.dp, y = 0.8.dp)
                        )
                        Text(
                            text = PersianDigits.format(card.prestigePoints),
                            style = kahrobaTightTextStyle(
                                fontSize = if (isCompact) 15.sp else 30.sp,
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Black
                            )
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(1.dp))
                }
                // Permanent gem bonus icon inside a 3D circular medallion
                val gemBoxDp = if (isCompact) 18.dp else 34.dp
                val gemDp = if (isCompact) 13.dp else 25.dp
                Box(
                    modifier = Modifier
                        .size(gemBoxDp)
                        .shadow(1.5.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFFFFFDF7), Color(0xFFD6CBB8))
                            )
                        )
                        .border(0.9.dp, Color(0xFFFDE68A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(gemDp)) {
                        drawFacetedGem3D(
                            gem = card.bonusGem,
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.46f
                        )
                    }
                }
            }
            // Crisp hairline gold divider along the bottom edge of frosted header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.BottomCenter)
                    .background(Color(0xCCF59E0B))
            )
        }

        // Bottom-Start vertical Gem Cost Circles (in RTL sits at bottom-right; artwork focal point is shifted left)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = if (isCompact) 4.dp else 8.dp, bottom = if (isCompact) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(badgeSpacing)
        ) {
            costEntries.forEach { (gem, qty) ->
                val gc = kahrobaGemColors(gem)
                Box(
                    modifier = Modifier
                        .size(costBadgeSize)
                        .shadow(1.5.dp, CircleShape)
                        .clip(CircleShape)
                        .background(gc.badgeBg)
                        .border(if (isCompact) 1.2.dp else 2.dp, Color.White.copy(alpha = 0.94f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.format(qty),
                        style = kahrobaTightTextStyle(
                            fontSize = costFontSp,
                            color = gc.badgeText,
                            fontWeight = FontWeight.Black
                        )
                    )
                }
            }
        }

        // Crisp emerald affordable corner badge
        if (isAffordable) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(if (isCompact) 4.dp else 8.dp)
                    .size(if (isCompact) 17.dp else 26.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color(0xFF059669))
                    .border(1.2.dp, Color(0xFFECFDF5), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✓",
                    style = kahrobaTightTextStyle(
                        fontSize = if (isCompact) 11.sp else 15.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Black
                    )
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
            // Lantern glow shifted left so it stays clear of RTL bottom-right cost badges
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x88FBBF24), Color(0x28D97706), Color.Transparent),
                    center = Offset(size.width * 0.36f, size.height * 0.42f),
                    radius = size.maxDimension * 0.52f
                ),
                center = Offset(size.width * 0.36f, size.height * 0.42f),
                radius = size.maxDimension * 0.52f
            )
            // Timber support beams
            val beamColor = Color(0xFF5C3A21)
            drawRect(beamColor, topLeft = Offset(size.width * 0.14f, size.height * 0.18f), size = Size(size.width * 0.08f, size.height * 0.82f))
            drawRect(beamColor, topLeft = Offset(size.width * 0.78f, size.height * 0.18f), size = Size(size.width * 0.08f, size.height * 0.82f))
            drawRect(beamColor, topLeft = Offset(0f, size.height * 0.30f), size = Size(size.width, size.height * 0.065f))
            // Raw sparkling gem ore veins in rock (shifted left-center)
            val veins = listOf(
                Offset(size.width * 0.34f, size.height * 0.60f) to size.minDimension * 0.12f,
                Offset(size.width * 0.48f, size.height * 0.72f) to size.minDimension * 0.10f,
                Offset(size.width * 0.30f, size.height * 0.80f) to size.minDimension * 0.09f
            )
            veins.forEach { (pt, r) ->
                drawFacetedGem3D(bonusGem, pt, r)
            }
            if (motif == KahrobaArtMotif.MINE_LANTERN) {
                val lx = size.width * 0.36f
                val ly = size.height * 0.43f
                drawLine(Color(0xFF78350F), Offset(lx, size.height * 0.33f), Offset(lx, ly - size.minDimension * 0.05f), strokeWidth = 2f)
                drawRoundRect(
                    color = Color(0xFFFEF08A),
                    topLeft = Offset(lx - size.minDimension * 0.055f, ly - size.minDimension * 0.06f),
                    size = Size(size.minDimension * 0.11f, size.minDimension * 0.14f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        2 -> {
            // Amber sunset caravan / coastal merchant horizon
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF78350F), Color(0xFFD97706), Color(0xFF1E3A8A).copy(alpha = 0.75f))
                )
            )
            // Warm sun disk shifted left-center
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xCCFEF08A), Color(0x33F59E0B), Color.Transparent),
                    center = Offset(size.width * 0.38f, size.height * 0.40f),
                    radius = size.minDimension * 0.48f
                ),
                center = Offset(size.width * 0.38f, size.height * 0.40f),
                radius = size.minDimension * 0.48f
            )
            when (motif) {
                KahrobaArtMotif.MERCHANT_SHIP -> {
                    // Sea waves
                    drawRect(Color(0xFF0F3D6E), topLeft = Offset(0f, size.height * 0.66f), size = Size(size.width, size.height * 0.36f))
                    // Hull & sail shifted left away from cost stack
                    val hull = Path().apply {
                        moveTo(size.width * 0.10f, size.height * 0.68f)
                        lineTo(size.width * 0.66f, size.height * 0.68f)
                        lineTo(size.width * 0.56f, size.height * 0.81f)
                        lineTo(size.width * 0.20f, size.height * 0.81f)
                        close()
                    }
                    drawPath(hull, Color(0xFF451A03))
                    val sail = Path().apply {
                        moveTo(size.width * 0.38f, size.height * 0.32f)
                        quadraticTo(size.width * 0.60f, size.height * 0.50f, size.width * 0.40f, size.height * 0.66f)
                        close()
                    }
                    drawPath(sail, Color(0xFFFFFBEB).copy(alpha = 0.92f))
                }
                else -> {
                    // Rolling Persian sand dunes & arched caravan pavilion on the left
                    val dune1 = Path().apply {
                        moveTo(0f, size.height * 0.72f)
                        quadraticTo(size.width * 0.52f, size.height * 0.52f, size.width, size.height * 0.76f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(dune1, Color(0xFF451A03).copy(alpha = 0.88f))
                    // Caravan arch pavilion tinted cleanly with bonus gem
                    val archX = size.width * 0.38f
                    drawRoundRect(
                        color = Color(0xFF78350F),
                        topLeft = Offset(archX - size.width * 0.18f, size.height * 0.50f),
                        size = Size(size.width * 0.36f, size.height * 0.28f),
                        cornerRadius = CornerRadius(size.width * 0.18f, size.width * 0.18f)
                    )
                    drawRoundRect(
                        color = gemAccent.copy(alpha = 0.88f),
                        topLeft = Offset(archX - size.width * 0.09f, size.height * 0.58f),
                        size = Size(size.width * 0.18f, size.height * 0.20f),
                        cornerRadius = CornerRadius(size.width * 0.09f, size.width * 0.09f)
                    )
                    drawLine(
                        color = Color(0xFFFDE68A).copy(alpha = 0.65f),
                        start = Offset(archX, size.height * 0.42f),
                        end = Offset(archX, size.height * 0.50f),
                        strokeWidth = 2f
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
            // Radiant golden palace halo shifted left away from RTL cost badges
            val cx = size.width * 0.40f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x80FDE047), Color(0x22F59E0B), Color.Transparent),
                    center = Offset(cx, size.height * 0.48f),
                    radius = size.maxDimension * 0.56f
                ),
                center = Offset(cx, size.height * 0.48f),
                radius = size.maxDimension * 0.56f
            )
            // Central Persian dome + flanking minarets
            val domeColor = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFD97706), Color(0xFF78350F)))
            drawRect(Color(0xFF1E1B4B), topLeft = Offset(0f, size.height * 0.72f), size = Size(size.width, size.height * 0.30f))
            // Dome
            drawCircle(brush = domeColor, radius = size.width * 0.20f, center = Offset(cx, size.height * 0.56f))
            drawRect(color = Color(0xFFB45309), topLeft = Offset(cx - size.width * 0.22f, size.height * 0.56f), size = Size(size.width * 0.44f, size.height * 0.28f))
            // Minarets
            drawRect(color = Color(0xFFD97706), topLeft = Offset(cx - size.width * 0.28f, size.height * 0.36f), size = Size(size.width * 0.06f, size.height * 0.48f))
            drawRect(color = Color(0xFFD97706), topLeft = Offset(cx + size.width * 0.22f, size.height * 0.36f), size = Size(size.width * 0.06f, size.height * 0.48f))
            // Glowing arched portal tinted with card bonus gem
            drawRoundRect(
                color = gemAccent.copy(alpha = 0.88f),
                topLeft = Offset(cx - size.width * 0.08f, size.height * 0.64f),
                size = Size(size.width * 0.16f, size.height * 0.20f),
                cornerRadius = CornerRadius(size.width * 0.08f, size.width * 0.08f)
            )
            // Gold finial spire
            drawLine(Color(0xFFFEF08A), Offset(cx, size.height * 0.28f), Offset(cx, size.height * 0.40f), strokeWidth = 2f)
        }
    }
}

/**
 * پشت کارت اصیل دسته‌های سه‌گانه با تصویر فیزیکی واقعی (`•` زمردی، `••` کهربایی، `•••` لاجوردی).
 */
@Composable
fun KahrobaDeckBackView(
    tier: Int,
    remainingCount: Int?,
    labelOverride: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .border(1.3.dp, Color(0xB8FDE68A), RoundedCornerShape(8.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = kahrobaCardBackDrawableRes(tier)),
            contentDescription = "دسته سطح $tier",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier.padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (remainingCount != null) {
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 28.dp, minHeight = 22.dp)
                        .shadow(2.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC0F172A))
                        .border(1.dp, Color(0xDDFDE68A), RoundedCornerShape(999.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.format(remainingCount),
                        style = kahrobaTightTextStyle(
                            fontSize = 12.sp,
                            color = Color(0xFFFFFBEB),
                            fontWeight = FontWeight.Black
                        )
                    )
                }
            }
            if (labelOverride != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xC00F172A))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = labelOverride,
                        style = kahrobaTightTextStyle(
                            fontSize = 9.5.sp,
                            color = Color(0xFFFEF3C7),
                            fontWeight = FontWeight.Bold,
                            lineHeightMultiplier = 1.2f
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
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
            .border(if (oneAway || isHighlighted) 2.2.dp else 1.4.dp, borderCol, RoundedCornerShape(9.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        // Full-bleed authentic Renaissance noble portrait
        Image(
            painter = painterResource(id = kahrobaNobleDrawableRes(noble)),
            contentDescription = noble.titleFa,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Vertical frosted glass strip along start edge (holds gold prestige '3' + requirement squares)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(22.dp)
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xB80F172A),
                            Color(0x881E293B),
                            Color(0x220F172A)
                        )
                    )
                )
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Gold Prestige '3'
            Text(
                text = PersianDigits.format(noble.prestigePoints),
                style = kahrobaTightTextStyle(
                    fontSize = 11.sp,
                    color = Color(0xFFFDE047),
                    fontWeight = FontWeight.Black
                )
            )

            // Miniature requirement bonus squares stacked vertically
            Column(
                verticalArrangement = Arrangement.spacedBy(1.5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                reqList.forEach { (gem, req) ->
                    val gc = kahrobaGemColors(gem)
                    val met = (playerBonuses[gem] ?: 0) >= req
                    Box(
                        modifier = Modifier
                            .size(width = 13.dp, height = 13.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(gc.badgeBg)
                            .border(
                                width = if (met) 1.4.dp else 0.9.dp,
                                color = if (met) Color(0xFF34D399) else Color.White.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(3.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PersianDigits.format(req),
                            style = kahrobaTightTextStyle(
                                fontSize = 9.sp,
                                color = gc.badgeText,
                                fontWeight = FontWeight.Black
                            )
                        )
                    }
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
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = city.titleFa,
                    style = kahrobaTightTextStyle(
                        fontSize = 10.sp,
                        color = Color(0xFFFEF3C7),
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Start,
                        lineHeightMultiplier = 1.2f
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 20.dp, minHeight = 18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (prestigeOk) Color(0xFF059669) else Color(0xEAFDFBF5))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.format(city.requiredPrestige),
                        style = kahrobaTightTextStyle(
                            fontSize = 10.5.sp,
                            color = if (prestigeOk) Color.White else Color(0xFF1E293B),
                            fontWeight = FontWeight.Black
                        )
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                reqList.forEach { (gem, req) ->
                    val gc = kahrobaGemColors(gem)
                    val met = (playerBonuses[gem] ?: 0) >= req
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 16.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(gc.badgeBg)
                            .border(1.dp, if (met) Color(0xFF34D399) else Color.White, RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PersianDigits.format(req),
                            style = kahrobaTightTextStyle(
                                fontSize = 10.sp,
                                color = gc.badgeText,
                                fontWeight = FontWeight.Black
                            )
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
        horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = if (compact) 13.5.dp else 22.dp, height = if (compact) 17.5.dp else 26.dp)
                .clip(RoundedCornerShape(if (compact) 3.dp else 4.dp))
                .background(gc.badgeBg.copy(alpha = if (bonusCount > 0) 1f else 0.55f))
                .border(
                    width = 1.dp,
                    color = if (bonusCount > 0) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(if (compact) 3.dp else 4.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = PersianDigits.format(bonusCount),
                style = kahrobaTightTextStyle(
                    fontSize = if (compact) 9.5.sp else 13.sp,
                    color = gc.badgeText,
                    fontWeight = FontWeight.Black
                )
            )
        }
        if (tokenCount != null) {
            Text(
                text = PersianDigits.format(tokenCount),
                style = kahrobaTightTextStyle(
                    fontSize = if (compact) 9.sp else 12.5.sp,
                    color = Color(0xFFFFFBEB).copy(alpha = if (tokenCount > 0) 1f else 0.65f),
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}
