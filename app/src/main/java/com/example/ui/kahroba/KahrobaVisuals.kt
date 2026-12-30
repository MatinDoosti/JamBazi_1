package com.example.ui.kahroba

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.domain.model.GameAnimationSpeed
import com.example.game.kahroba.KahrobaCard
import com.example.game.kahroba.KahrobaCity
import com.example.game.kahroba.KahrobaGem
import com.example.game.kahroba.KahrobaNoble
import com.example.game.kahroba.KahrobaPaymentBreakdown
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.VazirmatnFontFamily

/**
 * سبک فشرده و دقیق متون/اعداد درون بج‌ها و کارت‌های «کهربا».
 */
internal fun kahrobaTightTextStyle(
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.Black,
    textAlign: TextAlign = TextAlign.Center,
    lineHeightMultiplier: Float = 1.05f,
    shadow: Shadow? = null
): TextStyle = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontSize = fontSize,
    lineHeight = fontSize * lineHeightMultiplier,
    fontWeight = fontWeight,
    color = color,
    textAlign = textAlign,
    shadow = shadow,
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
    val chipSide: Color,
    val ribbonTint: Color
)

fun kahrobaGemColors(gem: KahrobaGem): KahrobaGemColors = when (gem) {
    KahrobaGem.DIAMOND -> KahrobaGemColors(
        highlight = Color(0xFFFFFFFF),
        primary = Color(0xFFE2E8F0),
        deep = Color(0xFF94A3B8),
        rimLight = Color(0xFFF8FAFC),
        badgeBg = Color(0xFFF1F5F9),
        badgeText = Color(0xFF0F172A),
        chipSide = Color(0xFF94A3B8),
        ribbonTint = Color(0xCCEFF6FF)
    )
    KahrobaGem.SAPPHIRE -> KahrobaGemColors(
        highlight = Color(0xFF93C5FD),
        primary = Color(0xFF2563EB),
        deep = Color(0xFF1E3A8A),
        rimLight = Color(0xFFBFDBFE),
        badgeBg = Color(0xFF1D4ED8),
        badgeText = Color.White,
        chipSide = Color(0xFF1E40AF),
        ribbonTint = Color(0xCC1D4ED8)
    )
    KahrobaGem.EMERALD -> KahrobaGemColors(
        highlight = Color(0xFF6EE7B7),
        primary = Color(0xFF059669),
        deep = Color(0xFF065F46),
        rimLight = Color(0xFFA7F3D0),
        badgeBg = Color(0xFF047857),
        badgeText = Color.White,
        chipSide = Color(0xFF065F46),
        ribbonTint = Color(0xCC047857)
    )
    KahrobaGem.RUBY -> KahrobaGemColors(
        highlight = Color(0xFFFCA5A5),
        primary = Color(0xFFDC2626),
        deep = Color(0xFF991B1B),
        rimLight = Color(0xFFFECACA),
        badgeBg = Color(0xFFB91C1C),
        badgeText = Color.White,
        chipSide = Color(0xFF991B1B),
        ribbonTint = Color(0xCCB91C1C)
    )
    KahrobaGem.ONYX -> KahrobaGemColors(
        highlight = Color(0xFF94A3B8),
        primary = Color(0xFF475569),
        deep = Color(0xFF1E293B),
        rimLight = Color(0xFFE2E8F0),
        badgeBg = Color(0xFF1E293B),
        badgeText = Color(0xFFF8FAFC),
        chipSide = Color(0xFF334155),
        ribbonTint = Color(0xCC1E293B)
    )
    KahrobaGem.GOLD -> KahrobaGemColors(
        highlight = Color(0xFFFEF08A),
        primary = Color(0xFFF59E0B),
        deep = Color(0xFFB45309),
        rimLight = Color(0xFFFDE68A),
        badgeBg = Color(0xFFD97706),
        badgeText = Color(0xFF451A03),
        chipSide = Color(0xFFB45309),
        ribbonTint = Color(0xCCD97706)
    )
}

/**
 * قالب‌بندی فارسی پیش‌نمایش پرداخت با حذف کامل مقادیر صفر (`amount > 0`).
 */
fun formatKahrobaPaymentFa(payment: KahrobaPaymentBreakdown): String {
    val parts = buildList {
        KahrobaGem.STANDARD_GEMS.forEach { gem ->
            val paid = payment.directGemPaid[gem] ?: 0
            if (paid > 0) add("$paid ${gem.shortTitleFa}")
        }
        if (payment.goldPaid > 0) {
            add("${payment.goldPaid} طلا")
        }
    }
    return if (parts.isEmpty()) "رایگان!" else parts.joinToString("، ")
}

/**
 * قالب‌بندی فارسی کسری جواهرهای کارت غیرقابل خرید با حذف کامل مقادیر صفر.
 */
fun formatKahrobaMissingGemsFa(missingByGem: Map<KahrobaGem, Int>): String {
    val parts = KahrobaGem.STANDARD_GEMS.mapNotNull { gem ->
        val qty = missingByGem[gem] ?: 0
        if (qty > 0) "$qty ${gem.shortTitleFa}" else null
    }
    return if (parts.isEmpty()) "قابل خرید" else parts.joinToString("، ")
}

/**
 * نگاشت منابع تصویری واقعی (فیزیکی) ژتون‌های پوکری، گوهرهای تراش‌خورده مرکزی، پشت کارت‌ها، کارت‌های توسعه و اشراف‌زادگان.
 */
fun kahrobaChipDrawableRes(gem: KahrobaGem): Int = when (gem) {
    KahrobaGem.EMERALD -> R.drawable.ic_kh_chip_emerald
    KahrobaGem.DIAMOND -> R.drawable.ic_kh_chip_diamond
    KahrobaGem.SAPPHIRE -> R.drawable.ic_kh_chip_sapphire
    KahrobaGem.ONYX -> R.drawable.ic_kh_chip_onyx
    KahrobaGem.RUBY -> R.drawable.ic_kh_chip_ruby
    KahrobaGem.GOLD -> R.drawable.ic_kh_chip_gold
}

fun kahrobaGemMedallionDrawableRes(gem: KahrobaGem): Int = when (gem) {
    KahrobaGem.EMERALD -> R.drawable.ic_kh_gem_emerald
    KahrobaGem.DIAMOND -> R.drawable.ic_kh_gem_diamond
    KahrobaGem.SAPPHIRE -> R.drawable.ic_kh_gem_sapphire
    KahrobaGem.ONYX -> R.drawable.ic_kh_gem_onyx
    KahrobaGem.RUBY -> R.drawable.ic_kh_gem_ruby
    KahrobaGem.GOLD -> R.drawable.ic_kh_gem_gold
}

fun kahrobaCardBackDrawableRes(tier: Int): Int = when (tier) {
    1 -> R.drawable.ic_kh_card_back_t1
    2 -> R.drawable.ic_kh_card_back_t2
    else -> R.drawable.ic_kh_card_back_t3
}

/**
 * تعیین اندیس نقاشی یکتا (۱..۶) برای ۴ کارت هم‌ردیف تا هرگز ۲ نقاشی تکراری کنار هم ظاهر نشوند.
 */
fun resolveTierRowArtIndices(rowCards: List<KahrobaCard?>): Map<Int, Int> {
    val used = HashSet<Int>()
    val result = HashMap<Int, Int>()
    rowCards.forEach { card ->
        if (card == null || card.isRedacted) return@forEach
        var candidate = (((card.id * 11) + (card.bonusGem.ordinal * 5) + (card.tier * 3)) and 0x7fffffff) % 6 + 1
        var guard = 0
        while (candidate in used && guard < 6) {
            candidate = (candidate % 6) + 1
            guard++
        }
        used.add(candidate)
        result[card.id] = candidate
    }
    return result
}

fun kahrobaCardArtDrawableRes(tier: Int, variantIndex: Int): Int {
    val variant = ((variantIndex - 1).mod(6)) + 1
    return when (tier) {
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

fun kahrobaCardArtDrawableRes(card: KahrobaCard, artIndexOverride: Int? = null): Int {
    val idx = artIndexOverride ?: ((((card.id * 11) + (card.bonusGem.ordinal * 5) + (card.tier * 3)) and 0x7fffffff) % 6 + 1)
    return kahrobaCardArtDrawableRes(card.tier, idx)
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
 * مدالیون گوهر واقعی (استخراج‌شده از chips.jpg) داخل قاب دایره‌ای براق هم‌رنگ چیپ.
 */
@Composable
fun KahrobaChipGemMedallion(
    gem: KahrobaGem,
    size: Dp,
    modifier: Modifier = Modifier,
    ringWidth: Dp = 1.1.dp
) {
    val gc = kahrobaGemColors(gem)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(gc.badgeBg)
            .border(ringWidth, gc.rimLight, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = kahrobaGemMedallionDrawableRes(gem)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(ringWidth)
                .clip(CircleShape)
        )
    }
}

/**
 * ژتون پوکری سه‌بعدی واقعی — بدون هیچ لایه تاریک‌کننده یا Modifier.shadow مشکل‌ساز روی Image!
 * همیشه در روشنایی و شفافیت کامل رندر می‌شود.
 */
@Composable
fun KahrobaTokenChip3D(
    gem: KahrobaGem,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier,
    thicknessFraction: Float = 0.14f,
    dimmedAlpha: Float = 1f
) {
    val c = kahrobaGemColors(gem)
    val chipRes = kahrobaChipDrawableRes(gem)
    val thicknessDp = (size * thicknessFraction * 0.5f).coerceAtLeast(1.5.dp)

    Box(
        modifier = modifier
            .size(size)
            .alpha(dimmedAlpha),
        contentAlignment = Alignment.Center
    ) {
        // Soft ground shadow rendered cleanly strictly underneath via Canvas (never blackens chip face!)
        Canvas(
            modifier = Modifier
                .size(size)
                .offset(y = thicknessDp + 1.5.dp)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(this.size.width / 2f, this.size.height / 2f),
                    radius = this.size.minDimension * 0.50f
                ),
                radius = this.size.minDimension * 0.50f
            )
        }
        // Subtle extruded colored plastic rim edge strictly underneath top chip
        Box(
            modifier = Modifier
                .size(size * 0.94f)
                .offset(y = thicknessDp * 0.72f)
                .clip(CircleShape)
                .background(c.chipSide)
                .border(0.6.dp, c.rimLight.copy(alpha = 0.45f), CircleShape)
        )
        // Vivid full-brightness poker chip top face (NO .shadow(), NO colorFilter, NO overlay!)
        Image(
            painter = painterResource(id = chipRes),
            contentDescription = gem.titleFa,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .offset(y = -thicknessDp * 0.18f)
                .clip(CircleShape)
        )
    }
}

/**
 * پشته عمودی/فشرده سه‌بعدی ژتون‌های بانک (ستون راست Landscape).
 * حل مشکل تاریک‌شدن چیپ‌های انتخاب‌نشده:
 * هیچ لایه سیاه روی چیپ‌های پایینی یا `shadow(clip = false)` روی `Image` وجود ندارد!
 * فقط وقتی `count == 0` باشد آلفا `0.38f` می‌شود.
 */
@Composable
fun KahrobaBankChipSlot(
    gem: KahrobaGem,
    count: Int,
    stagedCount: Int = 0,
    isDoubleEligible: Boolean = false,
    isReserveModeActive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    chipSize: Dp = 40.dp
) {
    val c = kahrobaGemColors(gem)
    val isSelected = stagedCount > 0 || (gem.isWild && isReserveModeActive)
    val liftY = if (isSelected) (-2).dp else 0.dp
    val effectiveAlpha = if (count <= 0) 0.38f else 1f
    val stackEdges = (count - 1).coerceIn(0, 3)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isSelected -> Color(0x38FBBF24)
                    gem.isWild && enabled && count > 0 -> Color(0x18F59E0B)
                    else -> Color(0x1FFFFFFF)
                }
            )
            .border(
                width = if (isSelected) 2.dp else if (isDoubleEligible && enabled) 1.dp else 0.7.dp,
                color = when {
                    isSelected -> Color(0xFFFDE047)
                    gem.isWild && enabled && count > 0 -> Color(0x88FDE68A)
                    isDoubleEligible && enabled -> Color(0x55FDE68A)
                    else -> Color(0x28FFFFFF)
                },
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled && (count > 0 || gem.isWild), onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = chipSize + 8.dp, height = chipSize + 6.dp)
                .offset(y = liftY),
            contentAlignment = Alignment.Center
        ) {
            if (count <= 0) {
                // Empty socket ring with dimmed chip ghost
                Canvas(modifier = Modifier.size(chipSize * 0.88f)) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = size.minDimension * 0.44f,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )
                    )
                }
                Image(
                    painter = painterResource(id = kahrobaChipDrawableRes(gem)),
                    contentDescription = gem.titleFa,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(chipSize * 0.86f)
                        .alpha(effectiveAlpha)
                        .clip(CircleShape)
                )
            } else {
                // Subtle clean colored side-edge ridges strictly below the vibrant face chip (no black discs!)
                for (layer in 0 until stackEdges) {
                    val yOff = ((stackEdges - layer) * 1.5f).dp
                    Box(
                        modifier = Modifier
                            .size(chipSize * 0.90f)
                            .offset(y = yOff)
                            .clip(CircleShape)
                            .background(if (layer % 2 == 0) c.chipSide else c.deep)
                            .border(0.6.dp, c.rimLight.copy(alpha = 0.5f), CircleShape)
                    )
                }
                // Crisp full-brightness top chip face — zero dark overlays, zero shadow artifacts!
                Image(
                    painter = painterResource(id = kahrobaChipDrawableRes(gem)),
                    contentDescription = gem.titleFa,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(chipSize)
                        .offset(y = -(stackEdges * 0.4f).dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isSelected) 1.8.dp else 0.6.dp,
                            color = if (isSelected) Color(0xFFFDE047) else Color.White.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                )
            }

            // Crisp 19.dp circular English count badge tucked neatly at top-right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(if (count == 0) Color(0xFF334155) else Color(0xE80F172A))
                    .border(
                        width = 1.2.dp,
                        color = if (isSelected) Color(0xFFFDE047) else Color(0xFFFDF8EE),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toString(),
                    style = kahrobaTightTextStyle(
                        fontSize = 10.5.sp,
                        color = if (count == 0) Color(0xFF94A3B8) else Color.White,
                        fontWeight = FontWeight.Black
                    )
                )
            }

            // Staged +1 / +2 pill or Reserve badge
            if (stagedCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 2.dp)
                        .height(15.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF59E0B))
                        .border(1.dp, Color(0xFF451A03), RoundedCornerShape(999.dp))
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+$stagedCount",
                        style = kahrobaTightTextStyle(
                            fontSize = 9.5.sp,
                            color = Color(0xFF451A03),
                            fontWeight = FontWeight.Black
                        )
                    )
                }
            } else if (gem.isWild && isReserveModeActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 2.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFFDE047))
                        .border(1.dp, Color(0xFF451A03), RoundedCornerShape(999.dp))
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "رزرو",
                        style = kahrobaTightTextStyle(
                            fontSize = 8.5.sp,
                            color = Color(0xFF451A03),
                            fontWeight = FontWeight.Black
                        )
                    )
                }
            }
        }
    }
}

/**
 * کارت توسعه اصیل فیزیکی «کهربا» (Splendor):
 * - قاب سفید نازک فیزیکی (`1.2.dp`) دور نقاشی تمام‌کادر `img_kh_card_t[1..3]_[1..6].webp`
 * - نوار شیشه‌ای بالایی (`~27%` ارتفاع):
 *   - چپ: عدد انگلیسی امتیاز پرستیژ (`1..5`) سفید با سایه تیره برجسته
 *   - راست: مدالیون چیپ-گوهر واقعی (`ic_kh_gem_*.webp`)
 * - ستون عمودی هزینه‌ها در پایین-چپ: عدد انگلیسی (`1..7`) + آیکون مینیاتوری چیپ-گوهر دقیقاً کنارش!
 * - تمام اعداد روی کارت‌ها به صورت انگلیسی (`0-9`) طبق طراحی نسخه فیزیکی.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KahrobaDevelopmentCardView(
    card: KahrobaCard,
    isAffordable: Boolean = false,
    isSelected: Boolean = false,
    isReserveTarget: Boolean = false,
    artIndexOverride: Int? = null,
    isCompact: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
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

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animSpeed = LocalGameAnimationSpeed.current
    val pulseDurMs = when (animSpeed) {
        GameAnimationSpeed.SLOW -> 1150
        GameAnimationSpeed.NORMAL -> 900
        GameAnimationSpeed.FAST -> 600
    }
    val shouldPulse = animationsEnabled && (isReserveTarget || isAffordable) && !isSelected
    val pulseAlphaState = if (shouldPulse) {
        rememberInfiniteTransition(label = "card_pulse").animateFloat(
            initialValue = 0.42f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = pulseDurMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "card_pulse_alpha"
        )
    } else null

    val corner = if (isCompact) 7.dp else 14.dp
    val baseBorderColor = when {
        isSelected -> Color(0xFFFDE047)
        isReserveTarget -> Color(0xFFFBBF24).copy(alpha = 0.55f)
        isAffordable -> Color(0xFF34D399).copy(alpha = 0.45f)
        else -> Color(0xFFF8FAFC).copy(alpha = 0.90f)
    }
    val borderWidth = when {
        isSelected -> 2.4.dp
        isReserveTarget -> 2.0.dp
        isAffordable -> 1.9.dp
        else -> 1.2.dp
    }
    val rimPulseColor = when {
        isReserveTarget -> Color(0xFFFBBF24)
        isAffordable -> Color(0xFFFDE047)
        else -> Color.Transparent
    }

    val costEntries = KahrobaGem.STANDARD_GEMS
        .mapNotNull { g -> card.cost[g]?.takeIf { it > 0 }?.let { g to it } }
    val gc = kahrobaGemColors(card.bonusGem)

    val interactionModifier = when {
        onClick != null && onLongClick != null ->
            Modifier.combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
        onClick != null ->
            Modifier.clickable(onClick = onClick)
        else -> Modifier
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .offset(y = if (isSelected) (-2).dp else 0.dp)
                .clip(RoundedCornerShape(corner))
                .background(Color(0xFF0F172A))
                .border(borderWidth, baseBorderColor, RoundedCornerShape(corner))
                .drawWithContent {
                    drawContent()
                    if (shouldPulse && pulseAlphaState != null) {
                        val cr = CornerRadius(corner.toPx(), corner.toPx())
                        drawRoundRect(
                            color = rimPulseColor.copy(alpha = pulseAlphaState.value * 0.85f),
                            cornerRadius = cr,
                            style = Stroke(width = borderWidth.toPx())
                        )
                    }
                }
                .then(interactionModifier)
        ) {
            val totalH = maxHeight
            val isMini = totalH < 72.dp
            val headerH = if (isCompact) (totalH * 0.27f).coerceIn(14.dp, 22.dp) else 42.dp
            val costAvail = (totalH - headerH - 5.dp).coerceAtLeast(22.dp)
            val entryCount = costEntries.size.coerceAtLeast(1)
            val costSpacing = when {
                !isCompact -> 4.dp
                entryCount >= 4 -> 0.8.dp
                isMini -> 1.dp
                else -> 1.4.dp
            }
            val costRowH = if (isCompact) {
                val raw = (costAvail - costSpacing * (entryCount - 1).coerceAtLeast(0)) / entryCount.toFloat()
                raw.coerceIn(7.5.dp, if (entryCount >= 4) 11.2.dp else 14.dp)
            } else {
                24.dp
            }
            val costIconDp = if (isCompact) (costRowH - 1.5.dp).coerceIn(6.dp, 12.dp) else 19.dp
            val costFontSp = if (isCompact) (costRowH.value * 0.74f).coerceIn(6.5f, 10.sp.value).sp else 14.sp
            val prestigeSp = if (isCompact) (headerH.value * 0.74f).coerceIn(9.5f, 15.5f).sp else 28.sp
            val gemMedallionDp = if (isCompact) (headerH - 4.dp).coerceIn(10.dp, 18.dp) else 32.dp

            // Full-bleed oil painting illustration (never duplicated on the same tier row!)
            Image(
                painter = painterResource(id = kahrobaCardArtDrawableRes(card, artIndexOverride)),
                contentDescription = "${card.bonusGem.titleFa} سطح ${card.tier}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle gradient vignette so English numerals & chip icons stay razor sharp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.28f),
                            0.32f to Color.Transparent,
                            0.70f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.42f)
                        )
                    )
            )

            // Top Frosted Ribbon Band (~27% height): English prestige (left) + chip-style gem medallion (right)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerH)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xA8111827),
                                gc.ribbonTint.copy(alpha = 0.56f),
                                Color(0xA8111827)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isCompact) 3.dp else 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (card.prestigePoints > 0) {
                        Text(
                            text = card.prestigePoints.toString(),
                            style = kahrobaTightTextStyle(
                                fontSize = prestigeSp,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.92f),
                                    offset = Offset(1.2f, 1.4f),
                                    blurRadius = 3f
                                )
                            )
                        )
                    } else {
                        Spacer(modifier = Modifier.size(1.dp))
                    }
                    KahrobaChipGemMedallion(
                        gem = card.bonusGem,
                        size = gemMedallionDp,
                        ringWidth = if (isCompact) 1.dp else 1.8.dp
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.52f))
                )
            }

            // Bottom-Left Vertical Cost Column strictly constrained BELOW the top frosted strip!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = headerH + if (isCompact) 2.dp else 6.dp,
                        start = if (isCompact) 2.dp else 7.dp,
                        bottom = if (isCompact) 2.dp else 7.dp
                    )
            ) {
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalArrangement = Arrangement.spacedBy(costSpacing)
                ) {
                    costEntries.forEach { (gem, qty) ->
                        val cGem = kahrobaGemColors(gem)
                        Row(
                            modifier = Modifier
                                .height(costRowH)
                                .clip(RoundedCornerShape(999.dp))
                                .background(cGem.badgeBg.copy(alpha = 0.96f))
                                .border(
                                    width = if (isCompact) 0.85.dp else 1.4.dp,
                                    color = Color.White.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(start = if (isCompact) 2.5.dp else 6.dp, end = if (isCompact) 1.2.dp else 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 1.2.dp else 3.dp)
                        ) {
                            Text(
                                text = qty.toString(),
                                style = kahrobaTightTextStyle(
                                    fontSize = costFontSp,
                                    color = cGem.badgeText,
                                    fontWeight = FontWeight.Black
                                )
                            )
                            Image(
                                painter = painterResource(id = kahrobaGemMedallionDrawableRes(gem)),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(costIconDp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }

            // Small glowing corner check when affordable & not in mini reserve strip
            if (isAffordable && !isMini) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(if (isCompact) 2.5.dp else 7.dp)
                        .size(if (isCompact) 13.dp else 24.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF059669))
                        .border(1.dp, Color(0xFFECFDF5), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓",
                        style = kahrobaTightTextStyle(
                            fontSize = if (isCompact) 8.5.sp else 14.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    )
                }
            }
        }
    }
}

/**
 * پشت کارت اصیل دسته‌های سه‌گانه با تصویر فیزیکی واقعی.
 * **رفع باگ #۴:** وقتی `remainingCount == 0` است، به جای پشت کارت یک کادر خط‌چین خالی با عدد انگلیسی `0` نمایش می‌دهد!
 */
@Composable
fun KahrobaDeckBackView(
    tier: Int,
    remainingCount: Int?,
    labelOverride: String? = null,
    isReserveTarget: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (remainingCount == 0) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0x280F172A)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(1.dp)) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }
            Text(
                text = "0",
                style = kahrobaTightTextStyle(
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.45f),
                    fontWeight = FontWeight.Black
                )
            )
        }
        return
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val shouldPulseDeck = animationsEnabled && isReserveTarget
    val pulseAlphaState = if (shouldPulseDeck) {
        rememberInfiniteTransition(label = "deck_pulse").animateFloat(
            initialValue = 0.50f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "deck_pulse_alpha"
        )
    } else null

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .border(
                width = if (isReserveTarget) 2.dp else 1.2.dp,
                color = if (isReserveTarget) Color(0xFFFDE047).copy(alpha = 0.6f) else Color(0xB8FDE68A),
                shape = RoundedCornerShape(7.dp)
            )
            .drawWithContent {
                drawContent()
                if (shouldPulseDeck && pulseAlphaState != null) {
                    drawRoundRect(
                        color = Color(0xFFFDE047).copy(alpha = pulseAlphaState.value * 0.9f),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = kahrobaCardBackDrawableRes(tier)),
            contentDescription = "دسته سطح $tier",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (remainingCount != null) {
            // Tucked neatly at top-right corner so the golden «کهربا» calligraphy stays completely unobstructed!
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .sizeIn(minWidth = 22.dp, minHeight = 16.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xE60F172A))
                    .border(1.dp, Color(0xEEFDE68A), RoundedCornerShape(999.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = remainingCount.toString(),
                    style = kahrobaTightTextStyle(
                        fontSize = 10.sp,
                        color = Color(0xFFFFFBEB),
                        fontWeight = FontWeight.Black
                    )
                )
            }
        }
        if (labelOverride != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xCC0F172A))
                    .padding(horizontal = 4.dp, vertical = 1.5.dp)
            ) {
                Text(
                    text = labelOverride,
                    style = kahrobaTightTextStyle(
                        fontSize = 8.5.sp,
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

/**
 * کاشی مربعی اصیل «اشراف‌زاده» (`3` انگلیسی + نشان‌های مربعی گرد با عدد انگلیسی و آیکون گوهر).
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

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val shouldPulseNoble = animationsEnabled && isHighlighted
    val pulseAlphaState = if (shouldPulseNoble) {
        rememberInfiniteTransition(label = "noble_pulse").animateFloat(
            initialValue = 0.50f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "noble_pulse_alpha"
        )
    } else null

    val borderCol = when {
        isHighlighted -> Color(0xFFFDE047).copy(alpha = 0.65f)
        missingCards == 0 -> Color(0xFF34D399)
        oneAway -> Color(0xFFF59E0B)
        else -> Color(0xFFE5C07B)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .border(if (isHighlighted) 2.4.dp else if (oneAway) 1.8.dp else 1.1.dp, borderCol, RoundedCornerShape(7.dp))
            .drawWithContent {
                drawContent()
                if (shouldPulseNoble && pulseAlphaState != null) {
                    drawRoundRect(
                        color = Color(0xFFFDE047).copy(alpha = pulseAlphaState.value),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        style = Stroke(width = 2.4.dp.toPx())
                    )
                }
            }
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        Image(
            painter = painterResource(id = kahrobaNobleDrawableRes(noble)),
            contentDescription = noble.titleFa,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Vertical frosted strip along left edge (English '3' + vertical rounded requirement pills with mini gem icon)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(24.dp)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xD80F172A),
                            Color(0xA61E293B),
                            Color(0x330F172A)
                        )
                    )
                )
                .padding(horizontal = 1.5.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = noble.prestigePoints.toString(),
                style = kahrobaTightTextStyle(
                    fontSize = 11.5.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    shadow = Shadow(Color.Black, Offset(0.8f, 1f), 2f)
                )
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(1.5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                reqList.forEach { (gem, req) ->
                    val gc = kahrobaGemColors(gem)
                    val met = (playerBonuses[gem] ?: 0) >= req
                    Row(
                        modifier = Modifier
                            .height(10.5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(gc.badgeBg)
                            .border(
                                width = if (met) 1.1.dp else 0.7.dp,
                                color = if (met) Color(0xFF34D399) else Color.White.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(3.dp)
                            )
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = req.toString(),
                            style = kahrobaTightTextStyle(
                                fontSize = 8.sp,
                                color = gc.badgeText,
                                fontWeight = FontWeight.Black
                            )
                        )
                        Image(
                            painter = painterResource(id = kahrobaGemMedallionDrawableRes(gem)),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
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
            .clip(RoundedCornerShape(7.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0F766E))))
            .border(
                width = if (ready) 2.dp else 1.2.dp,
                color = if (ready) Color(0xFF34D399) else Color(0xFFFBBF24),
                shape = RoundedCornerShape(7.dp)
            )
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 5.dp, vertical = 3.dp)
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
                    style = kahrobaTightTextStyle(
                        fontSize = 9.5.sp,
                        color = Color(0xFFFEF3C7),
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Start,
                        lineHeightMultiplier = 1.15f
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 18.dp, minHeight = 16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (prestigeOk) Color(0xFF059669) else Color(0xEAFDFBF5))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = city.requiredPrestige.toString(),
                        style = kahrobaTightTextStyle(
                            fontSize = 9.5.sp,
                            color = if (prestigeOk) Color.White else Color(0xFF1E293B),
                            fontWeight = FontWeight.Black
                        )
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
                    Row(
                        modifier = Modifier
                            .height(13.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(gc.badgeBg)
                            .border(0.9.dp, if (met) Color(0xFF34D399) else Color.White, RoundedCornerShape(3.dp))
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = req.toString(),
                            style = kahrobaTightTextStyle(
                                fontSize = 8.5.sp,
                                color = gc.badgeText,
                                fontWeight = FontWeight.Black
                            )
                        )
                        Image(
                            painter = painterResource(id = kahrobaGemMedallionDrawableRes(gem)),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(8.dp).clip(CircleShape)
                        )
                    }
                }
            }
        }
    }
}

/**
 * نشانگر فشرده کارت تخفیف دائمی + تعداد ژتون برای پنل حریفان.
 */
@Composable
fun KahrobaMiniBonusCard(
    gem: KahrobaGem,
    bonusCount: Int,
    tokenCount: Int? = null,
    compact: Boolean = true
) {
    val gc = kahrobaGemColors(gem)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = if (compact) 13.dp else 20.dp, height = if (compact) 15.dp else 23.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(gc.badgeBg.copy(alpha = if (bonusCount > 0) 1f else 0.42f))
                .border(
                    width = 0.9.dp,
                    color = if (bonusCount > 0) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(3.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = bonusCount.toString(),
                style = kahrobaTightTextStyle(
                    fontSize = if (compact) 8.5.sp else 11.sp,
                    color = gc.badgeText,
                    fontWeight = FontWeight.Black
                )
            )
        }
        if (tokenCount != null) {
            Box(
                modifier = Modifier
                    .size(if (compact) 12.dp else 17.dp)
                    .clip(CircleShape)
                    .background(if (tokenCount > 0) gc.primary else Color(0x331E293B))
                    .border(0.7.dp, if (tokenCount > 0) Color.White else Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tokenCount.toString(),
                    style = kahrobaTightTextStyle(
                        fontSize = if (compact) 7.5.sp else 10.sp,
                        color = if (tokenCount > 0) gc.badgeText else Color(0xFF94A3B8),
                        fontWeight = FontWeight.Black
                    )
                )
            }
        }
    }
}

/**
 * ستون آبشاری کارت‌های خریداری‌شده یک رنگ به همراه ژتون‌های سه‌بعدی چیده‌شده روی همان ستون!
 * (دقیقاً منطبق بر چیدمان فیزیکی واقعی روی میز بازیکن `میز خودت`)
 */
@Composable
fun KahrobaPlayerColorColumn(
    gem: KahrobaGem,
    cards: List<KahrobaCard>,
    tokenCount: Int,
    stagedReturnCount: Int = 0,
    isDiscardMode: Boolean = false,
    onTapChipsToReturn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val gc = kahrobaGemColors(gem)
    // Sort purchased cards descending by prestige points so highest-prestige crowns the column
    val sortedCards = cards.sortedWith(
        compareByDescending<KahrobaCard> { it.prestigePoints }
            .thenByDescending { it.tier }
            .thenBy { it.id }
    )
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val shouldPulseDiscard = animationsEnabled && isDiscardMode && tokenCount > 0 && stagedReturnCount == 0
    val pulseAlphaState = if (shouldPulseDiscard) {
        rememberInfiniteTransition(label = "discard_pulse").animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "discard_pulse_alpha"
        )
    } else null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x360F172A))
            .border(
                width = if (isDiscardMode && tokenCount > 0) 1.5.dp else 0.7.dp,
                color = when {
                    stagedReturnCount > 0 -> Color(0xFFEF4444)
                    isDiscardMode && tokenCount > 0 -> Color(0xFFFDE047).copy(alpha = 0.55f)
                    else -> gc.primary.copy(alpha = 0.40f)
                },
                shape = RoundedCornerShape(6.dp)
            )
            .drawWithContent {
                drawContent()
                if (shouldPulseDiscard && pulseAlphaState != null) {
                    drawRoundRect(
                        color = Color(0xFFFDE047).copy(alpha = pulseAlphaState.value * 0.9f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
            .let {
                if (isDiscardMode && tokenCount > 0 && onTapChipsToReturn != null) {
                    it.clickable(onClick = onTapChipsToReturn)
                } else it
            }
            .padding(2.dp)
    ) {
        val colW = maxWidth
        val colH = maxHeight
        val headerBarH = 14.dp
        val stackAreaH = (colH - headerBarH - 2.dp).coerceAtLeast(24.dp)
        val baseCardH = (stackAreaH * 0.62f).coerceIn(32.dp, 68.dp)

        val headerBg = when (gem) {
            KahrobaGem.DIAMOND -> Color(0xFF64748B) // High contrast for crisp white text!
            else -> gc.badgeBg
        }
        val headerLabel = if (sortedCards.isEmpty()) "0" else "${sortedCards.size}×"

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Fixed slim colored header strip ABOVE the card stack with high-contrast WHITE text
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerBarH)
                    .clip(RoundedCornerShape(3.5.dp))
                    .background(if (sortedCards.isEmpty()) headerBg.copy(alpha = 0.72f) else headerBg)
                    .border(
                        width = 0.7.dp,
                        color = if (sortedCards.isEmpty()) Color.White.copy(alpha = 0.30f) else Color(0xCCFDE68A),
                        shape = RoundedCornerShape(3.5.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = headerLabel,
                    style = kahrobaTightTextStyle(
                        fontSize = 8.8.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0.5f, 0.7f), 1.5f)
                    )
                )
            }

            // Card Stack Region strictly below the fixed header strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (sortedCards.isEmpty()) {
                    KahrobaChipGemMedallion(
                        gem = gem,
                        size = (colW * 0.56f).coerceIn(18.dp, 28.dp),
                        ringWidth = 1.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .alpha(0.32f)
                    )
                } else {
                    val useCompactZeroStrips = sortedCards.size >= 5
                    val prestigeCards = sortedCards.filter { it.prestigePoints > 0 }
                    val zeroCards = sortedCards.filter { it.prestigePoints == 0 }

                    if (useCompactZeroStrips) {
                        // Prestige cards (> 0) stay readable with >= 13.dp strips; 0-pt cards collapse cleanly into 4.5.dp colored edges!
                        val zeroStripStep = 4.5.dp
                        val zeroTotalH = zeroStripStep * zeroCards.size
                        val availForPrestige = (stackAreaH - zeroTotalH - baseCardH).coerceAtLeast(0.dp)
                        val prestigeStep = if (prestigeCards.isEmpty()) {
                            0.dp
                        } else {
                            (availForPrestige / prestigeCards.size.toFloat()).coerceIn(12.dp, 15.dp)
                        }
                        var curY = 0.dp

                        // Draw prestige-bearing cards first at top
                        prestigeCards.forEachIndexed { idx, card ->
                            val isOnlyAndLast = zeroCards.isEmpty() && idx == prestigeCards.lastIndex
                            val cardH = if (isOnlyAndLast) {
                                (stackAreaH - curY).coerceIn(24.dp, baseCardH)
                            } else {
                                prestigeStep + 10.dp
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(cardH)
                                    .offset(y = curY)
                                    .clip(RoundedCornerShape(4.dp))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = kahrobaCardArtDrawableRes(card)),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(13.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xD00F172A), gc.ribbonTint.copy(alpha = 0.72f), Color(0xD00F172A))
                                            )
                                        )
                                        .padding(horizontal = 2.5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = card.prestigePoints.toString(),
                                        style = kahrobaTightTextStyle(
                                            fontSize = 8.8.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            shadow = Shadow(Color.Black, Offset(0.5f, 0.7f), 1.5f)
                                        )
                                    )
                                    KahrobaChipGemMedallion(
                                        gem = card.bonusGem,
                                        size = 9.5.dp,
                                        ringWidth = 0.6.dp
                                    )
                                }
                            }
                            curY += prestigeStep
                        }

                        // Collapse 0-point cards cleanly into slim colored card-edge strips (no overlapping numbers/circles!)
                        zeroCards.forEachIndexed { idx, card ->
                            val isBottomCard = idx == zeroCards.lastIndex
                            if (isBottomCard) {
                                val remH = (stackAreaH - curY).coerceIn(22.dp, baseCardH)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(remH)
                                        .offset(y = curY)
                                        .clip(RoundedCornerShape(4.dp))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                ) {
                                    Image(
                                        painter = painterResource(id = kahrobaCardArtDrawableRes(card)),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .offset(y = curY)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (idx % 2 == 0) gc.primary else gc.deep)
                                        .border(0.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                                )
                            }
                            curY += zeroStripStep
                        }
                    } else {
                        val extraCards = (sortedCards.size - 1).coerceAtLeast(0)
                        val maxStackSpace = (stackAreaH - baseCardH).coerceAtLeast(0.dp)
                        val headerPeekDp = if (extraCards == 0) {
                            0.dp
                        } else {
                            val naturalPeek = 15.dp
                            val maxFitPeek = (maxStackSpace / extraCards.toFloat())
                            minOf(naturalPeek, maxFitPeek).coerceAtLeast(10.dp)
                        }
                        val effectiveCardH = (stackAreaH - headerPeekDp * extraCards).coerceIn(24.dp, baseCardH)

                        sortedCards.forEachIndexed { idx, card ->
                            val yOffset = headerPeekDp * idx
                            val isTopCard = idx == sortedCards.lastIndex
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isTopCard) effectiveCardH else headerPeekDp + 9.dp)
                                    .offset(y = yOffset)
                                    .clip(RoundedCornerShape(4.5.dp))
                                    .border(0.9.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(4.5.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = kahrobaCardArtDrawableRes(card)),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xC80F172A), gc.ribbonTint.copy(alpha = 0.70f), Color(0xC80F172A))
                                            )
                                        )
                                        .padding(horizontal = 2.5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (card.prestigePoints > 0) card.prestigePoints.toString() else "",
                                        style = kahrobaTightTextStyle(
                                            fontSize = 9.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            shadow = Shadow(Color.Black, Offset(0.6f, 0.8f), 2f)
                                        )
                                    )
                                    KahrobaChipGemMedallion(
                                        gem = card.bonusGem,
                                        size = 10.dp,
                                        ringWidth = 0.7.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Owned 3D WebP chips neatly stacked RIGHT ON TOP of this color's column!
        if (tokenCount > 0) {
            val chipDp = (colW * 0.56f).coerceIn(22.dp, 31.dp)
            val stackLayers = (tokenCount - 1).coerceIn(0, 3)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .size(width = chipDp + 8.dp, height = chipDp + (stackLayers * 2.5f).dp + 2.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                for (layer in 0 until stackLayers) {
                    Box(
                        modifier = Modifier
                            .size(chipDp * 0.90f)
                            .offset(y = -(layer * 2.4f).dp)
                            .clip(CircleShape)
                            .background(if (layer % 2 == 0) gc.chipSide else gc.deep)
                            .border(0.5.dp, gc.rimLight.copy(alpha = 0.5f), CircleShape)
                    )
                }
                Image(
                    painter = painterResource(id = kahrobaChipDrawableRes(gem)),
                    contentDescription = gem.titleFa,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(chipDp)
                        .offset(y = -(stackLayers * 2.4f).dp)
                        .clip(CircleShape)
                        .border(
                            width = if (stagedReturnCount > 0) 1.6.dp else 0.7.dp,
                            color = if (stagedReturnCount > 0) Color(0xFFEF4444) else Color.White.copy(alpha = 0.55f),
                            shape = CircleShape
                        )
                )
                // Crisp English count badge when > 1 (or always clearly readable!)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (stagedReturnCount > 0) Color(0xFFB91C1C) else Color(0xEE0F172A))
                        .border(0.9.dp, Color(0xFFFDE68A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tokenCount.toString(),
                        style = kahrobaTightTextStyle(
                            fontSize = 8.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    )
                }
                if (stagedReturnCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFDC2626))
                            .border(0.8.dp, Color.White, RoundedCornerShape(999.dp))
                            .padding(horizontal = 3.dp)
                    ) {
                        Text(
                            text = "-$stagedReturnCount",
                            style = kahrobaTightTextStyle(
                                fontSize = 8.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Black
                            )
                        )
                    }
                }
            }
        }
    }
}
