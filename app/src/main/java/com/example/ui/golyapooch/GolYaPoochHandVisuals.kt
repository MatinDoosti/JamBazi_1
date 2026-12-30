package com.example.ui.golyapooch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.GameAnimationSpeed
import com.example.game.golyapooch.GolYaPoochHandInfo
import com.example.game.golyapooch.GolYaPoochTeam
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object GolYaPoochPalette {
    val GoldBright = Color(0xFFFDE68A)
    val GoldRich = Color(0xFFD4A24C)
    val GoldDeep = Color(0xFF8A5E1A)
    val Ruby = Color(0xFFE11D48)
    val RubyDark = Color(0xFF881337)
    val Turquoise = Color(0xFF14B8A6)
    val TurquoiseDark = Color(0xFF0F766E)
    val ParlorDark = Color(0xFF140B06)
    val ParlorRibbon = Color(0xF01E130D)
    val IvoryText = Color(0xFFFFF5DF)
    val MutedCream = Color(0xFFD9C9B3)
    val SkinLight = Color(0xFFF7CAA5)
    val SkinMid = Color(0xFFE3A676)
    val SkinShadow = Color(0xFFC27F52)
    val SkinOutline = Color(0xFF6E3F22)
}

/**
 * دست انیمیشنی دست‌ساز (`Compose Canvas`) روی زیرلیوانی حکاکی‌شده ابسیدین و برنج:
 * - از **مشت بسته** با سایه‌روشن گرم و آستین مخملی ایرانی به **کف دست باز** مورف می‌شود.
 * - در صورت نمایش «گُل»، گوی مروارید‌طلایی درخشان با هاله نورانی و `ImpactBurstEffect` نمایان می‌گردد.
 * - در صورت «پوچ»، حالت خاموش/بازشده با ابر غبار ملایم نمایش داده می‌شود.
 * - احترام کامل به `LocalTabletopAnimationsEnabled`، `LocalGameAnimationSpeed` و `GamePacingConfig.instantForTests`.
 */
@Composable
fun SculptedGolYaPoochHandCard(
    hand: GolYaPoochHandInfo,
    team: GolYaPoochTeam,
    isOpen: Boolean,
    showsGol: Boolean,
    showsSecretHiderMarker: Boolean,
    isSelected: Boolean,
    isShaking: Boolean,
    isAmbientSway: Boolean,
    isInteractive: Boolean,
    isPoochTargetMode: Boolean,
    handSize: Dp,
    revealBurstTrigger: Any?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    isShahGolContext: Boolean = false
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val noMotion = GamePacingConfig.instantForTests || !animationsEnabled

    val openDurationMs = if (noMotion) {
        0
    } else {
        when (animSpeed) {
            GameAnimationSpeed.SLOW -> 560
            GameAnimationSpeed.NORMAL -> 420
            GameAnimationSpeed.FAST -> 260
        }
    }

    val targetOpen = if (isOpen) 1f else 0f
    val openProgress by animateFloatAsState(
        targetValue = targetOpen,
        animationSpec = tween(durationMillis = openDurationMs, easing = FastOutSlowInEasing),
        label = "hand_open_morph"
    )

    val dustProgress = remember { Animatable(1f) }
    LaunchedEffect(isOpen, showsGol, noMotion) {
        if (isOpen && !showsGol && !noMotion) {
            dustProgress.snapTo(0f)
            dustProgress.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
        } else {
            dustProgress.snapTo(1f)
        }
    }

    val swayPhaseState = if (!noMotion && (isShaking || isAmbientSway)) {
        val infinite = rememberInfiniteTransition(label = "hand_idle")
        infinite.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isShaking) 95 else 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hand_sway"
        )
    } else null

    val cuffPrimary = if (team == GolYaPoochTeam.TEAM_A) GolYaPoochPalette.RubyDark else GolYaPoochPalette.TurquoiseDark
    val cuffAccent = if (team == GolYaPoochTeam.TEAM_A) GolYaPoochPalette.Ruby else GolYaPoochPalette.Turquoise

    val borderBrush = when {
        showsGol && isOpen -> gypBrassBorderBrush()
        isSelected -> Brush.linearGradient(listOf(GolYaPoochPalette.GoldBright, Color(0xFFF59E0B), GolYaPoochPalette.GoldBright))
        showsSecretHiderMarker -> Brush.linearGradient(listOf(GolYaPoochPalette.GoldBright, GolYaPoochPalette.GoldRich))
        isPoochTargetMode && isInteractive -> Brush.linearGradient(listOf(Color(0xFF93C5FD), Color(0xFF3B82F6)))
        isOpen && hand.isEliminated -> Brush.linearGradient(listOf(Color(0x6694A3B8), Color(0x44475569)))
        else -> Brush.linearGradient(
            listOf(
                GolYaPoochPalette.GoldBright.copy(alpha = 0.56f),
                GolYaPoochPalette.GoldRich.copy(alpha = 0.34f),
                GolYaPoochPalette.GoldDeep.copy(alpha = 0.48f)
            )
        )
    }

    val coasterCenterColor = when {
        showsGol && isOpen -> Color(0xFF3A2910)
        isOpen && !showsGol -> Color(0xCC1E242E)
        isSelected -> Color(0xFF421A24)
        team == GolYaPoochTeam.TEAM_A -> Color(0xFF34141D)
        else -> Color(0xFF102A2E)
    }
    val coasterCorner = if (compact) 16.dp else 22.dp
    val cardBgAlpha = if (hand.isEliminated && !showsGol) 0.58f else 0.96f

    Column(
        modifier = modifier
            .graphicsLayer {
                val sway = swayPhaseState?.value ?: 0f
                translationX = when {
                    noMotion -> 0f
                    isShaking -> sway * 10f
                    isAmbientSway -> sway * if (hand.isLeftHand) 4.0f else -4.0f
                    else -> 0f
                }
                translationY = when {
                    noMotion -> 0f
                    isShaking -> -kotlin.math.abs(sway) * 4f
                    isAmbientSway -> kotlin.math.abs(sway) * -4.5f
                    else -> 0f
                }
                rotationZ = when {
                    noMotion -> 0f
                    isShaking -> sway * 4.5f
                    isAmbientSway -> sway * if (hand.isLeftHand) 2.0f else -2.0f
                    else -> 0f
                }
                scaleX = if (isSelected) 1.05f else 1f
                scaleY = if (isSelected) 1.05f else 1f
            }
            .testTag("golyapooch_hand_${hand.handIndex}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(handSize)
                .clip(RoundedCornerShape(coasterCorner))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            coasterCenterColor.copy(alpha = cardBgAlpha),
                            GolYaPoochTablePalette.ObsidianCoaster.copy(alpha = cardBgAlpha)
                        )
                    )
                )
                .border(
                    width = if (isSelected || (showsGol && isOpen)) 2.4.dp else 1.4.dp,
                    brush = borderBrush,
                    shape = RoundedCornerShape(coasterCorner)
                )
                .clickable(enabled = isInteractive, onClick = onClick)
                .semantics {
                    contentDescription = "${hand.ownerDisplayName} ${hand.sideLabelFa}"
                },
            contentAlignment = Alignment.Center
        ) {
            // قاب برنجی داخلی بسیار ظریف روی زیرلیوانی
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (compact) 3.dp else 4.dp)
                    .border(
                        width = 0.75.dp,
                        color = if (isSelected || (showsGol && isOpen)) {
                            GolYaPoochPalette.GoldBright.copy(alpha = 0.45f)
                        } else {
                            GolYaPoochPalette.GoldRich.copy(alpha = 0.18f)
                        },
                        shape = RoundedCornerShape((coasterCorner - 3.dp).coerceAtLeast(8.dp))
                    )
            )

            // هاله طلایی پشت دست برنده یا منتخب یا دارای نشان مخفی پنهان‌کننده
            if (isSelected || showsSecretHiderMarker || (showsGol && isOpen)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GolYaPoochPalette.GoldBright.copy(alpha = if (showsGol && isOpen) 0.46f else 0.24f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.56f
                        ),
                        center = center,
                        radius = size.minDimension * 0.56f
                    )
                }
            }

            // رسم برداری دست (مشت ↔ کف دست باز)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (compact) 4.dp else 6.dp)
            ) {
                scale(
                    scaleX = if (hand.isLeftHand) -1f else 1f,
                    scaleY = 1f,
                    pivot = center
                ) {
                    drawSculptedHand(
                        openProgress = openProgress,
                        showsGol = showsGol,
                        dustProgress = dustProgress.value,
                        cuffColor = cuffPrimary,
                        cuffTrim = cuffAccent,
                        showSecretDot = showsSecretHiderMarker && !isOpen
                    )
                }
            }

            // نشان‌های برجسته فقط پس از باز شدن دست (isOpen == true) برای رعایت محرمانگی مطلق!
            if (isOpen) {
                val revealSpriteRes = when {
                    showsGol && isShahGolContext -> R.drawable.ic_gyp_shah_gol
                    showsGol -> R.drawable.ic_gyp_golden_gol
                    else -> R.drawable.ic_gyp_empty_pooch
                }
                val revealSpriteDesc = when {
                    showsGol && isShahGolContext -> "شاه‌گل"
                    showsGol -> "گُل طلایی"
                    else -> "پوچ"
                }
                Image(
                    painter = painterResource(id = revealSpriteRes),
                    contentDescription = revealSpriteDesc,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = if (compact) 6.dp else 8.dp)
                        .size(handSize * if (showsGol) 0.42f else 0.34f)
                )
            }

            // انفجار نور طلایی روی «گُل» هنگام رو شدن
            if (showsGol && isOpen && revealBurstTrigger != null && !noMotion) {
                ImpactBurstEffect(
                    trigger = revealBurstTrigger,
                    style = ImpactBurstStyle.STARBURST,
                    size = handSize * 0.92f
                )
            }

            // برچسب وضعیت روی دست باز یا دست دارای علامت مخفی پنهان‌کننده
            if (isOpen && showsGol) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GolYaPoochTablePalette.BrassMid,
                    border = BorderStroke(1.dp, GolYaPoochPalette.IvoryText),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (compact) 4.dp else 6.dp)
                ) {
                    Text(
                        text = "گُل!",
                        style = gypTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 9.sp else 11.sp,
                            lineHeight = if (compact) 11.sp else 13.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = GolYaPoochPalette.ParlorDark,
                        modifier = Modifier.padding(horizontal = if (compact) 6.dp else 9.dp, vertical = 2.dp)
                    )
                }
            } else if (isOpen && !showsGol) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xDD334155),
                    border = BorderStroke(0.75.dp, Color(0x66CBD5E1)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (compact) 4.dp else 6.dp)
                ) {
                    Text(
                        text = "پوچ!",
                        style = gypTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 9.sp else 10.5.sp,
                            lineHeight = if (compact) 11.sp else 12.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 2.dp)
                    )
                }
            } else if (showsSecretHiderMarker) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GolYaPoochPalette.GoldBright,
                    border = BorderStroke(0.8.dp, GolYaPoochTablePalette.WalnutDeep),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (compact) 4.dp else 6.dp)
                ) {
                    Text(
                        text = "گُل اینجاست",
                        style = gypTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 8.sp else 9.5.sp,
                            lineHeight = if (compact) 10.sp else 11.5.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = GolYaPoochPalette.ParlorDark,
                        modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))

        Text(
            text = hand.sideLabelFa,
            style = gypTightTextStyle(
                MaterialTheme.typography.labelMedium,
                fontSize = if (compact) 10.sp else 11.5.sp,
                lineHeight = if (compact) 12.sp else 14.sp
            ),
            fontWeight = FontWeight.Bold,
            color = if (isSelected || (showsGol && isOpen)) GolYaPoochPalette.GoldBright else GolYaPoochPalette.IvoryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun DrawScope.drawSculptedHand(
    openProgress: Float,
    showsGol: Boolean,
    dustProgress: Float,
    cuffColor: Color,
    cuffTrim: Color,
    showSecretDot: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f

    val palmSkinBrush = Brush.linearGradient(
        colors = listOf(
            GolYaPoochPalette.SkinLight,
            GolYaPoochPalette.SkinMid,
            GolYaPoochPalette.SkinShadow
        ),
        start = Offset(w * 0.25f, h * 0.20f),
        end = Offset(w * 0.78f, h * 0.80f)
    )

    // ۱) آستین مخملی ایرانی در پایین دست
    val cuffPath = Path().apply {
        moveTo(cx - w * 0.21f, h * 0.76f)
        lineTo(cx + w * 0.21f, h * 0.76f)
        lineTo(cx + w * 0.25f, h * 0.96f)
        lineTo(cx - w * 0.25f, h * 0.96f)
        close()
    }
    drawPath(cuffPath, color = cuffColor)
    drawPath(
        cuffPath,
        color = GolYaPoochPalette.GoldRich,
        style = Stroke(width = w * 0.018f)
    )
    drawLine(
        color = GolYaPoochPalette.GoldBright.copy(alpha = 0.88f),
        start = Offset(cx - w * 0.21f, h * 0.81f),
        end = Offset(cx + w * 0.21f, h * 0.81f),
        strokeWidth = w * 0.016f,
        cap = StrokeCap.Round
    )
    val gemPath = Path().apply {
        moveTo(cx, h * 0.85f)
        lineTo(cx + w * 0.045f, h * 0.89f)
        lineTo(cx, h * 0.93f)
        lineTo(cx - w * 0.045f, h * 0.89f)
        close()
    }
    drawPath(gemPath, color = cuffTrim)
    drawPath(gemPath, color = GolYaPoochPalette.GoldBright, style = Stroke(width = w * 0.008f))

    // ۲) مورف انگشت‌ها (در openProgress = 0 کاملاً جمع داخل مشت؛ در 1 کاملاً باز)
    if (openProgress > 0.06f) {
        val fingerAlpha = ((openProgress - 0.05f) / 0.95f).coerceIn(0f, 1f)
        val spread = openProgress
        val fingerSpecs = listOf(
            Triple(-0.155f, 0.28f, 0.064f),
            Triple(-0.045f, 0.21f, 0.068f),
            Triple(0.068f, 0.24f, 0.064f),
            Triple(0.168f, 0.34f, 0.054f)
        )
        for ((dxFrac, tipYClosed, widthFrac) in fingerSpecs) {
            val baseX = cx + w * dxFrac
            val baseY = h * 0.56f
            val tipY = h * (0.50f - (0.50f - tipYClosed) * spread)
            val tipX = baseX + w * dxFrac * 0.38f * spread
            val fw = w * widthFrac
            val angleDeg = dxFrac * 52f * spread
            rotate(degrees = angleDeg, pivot = Offset(baseX, baseY)) {
                drawRoundRect(
                    brush = palmSkinBrush,
                    topLeft = Offset(tipX - fw * 0.5f, tipY),
                    size = Size(fw, (baseY - tipY + h * 0.06f).coerceAtLeast(fw)),
                    cornerRadius = CornerRadius(fw * 0.5f, fw * 0.5f),
                    alpha = fingerAlpha
                )
                drawRoundRect(
                    color = GolYaPoochPalette.SkinOutline.copy(alpha = 0.72f * fingerAlpha),
                    topLeft = Offset(tipX - fw * 0.5f, tipY),
                    size = Size(fw, (baseY - tipY + h * 0.06f).coerceAtLeast(fw)),
                    cornerRadius = CornerRadius(fw * 0.5f, fw * 0.5f),
                    style = Stroke(width = w * 0.013f)
                )
            }
        }
        rotate(degrees = -42f * spread, pivot = Offset(cx - w * 0.18f, h * 0.66f)) {
            val thumbH = h * (0.11f + 0.14f * spread)
            drawRoundRect(
                brush = palmSkinBrush,
                topLeft = Offset(cx - w * 0.255f, h * 0.66f - thumbH),
                size = Size(w * 0.095f, thumbH),
                cornerRadius = CornerRadius(w * 0.048f, w * 0.048f),
                alpha = fingerAlpha
            )
            drawRoundRect(
                color = GolYaPoochPalette.SkinOutline.copy(alpha = 0.72f * fingerAlpha),
                topLeft = Offset(cx - w * 0.255f, h * 0.66f - thumbH),
                size = Size(w * 0.095f, thumbH),
                cornerRadius = CornerRadius(w * 0.048f, w * 0.048f),
                style = Stroke(width = w * 0.013f)
            )
        }
    }

    // ۳) بدنه اصلی کف دست / مشت
    val palmTop = h * (0.31f + 0.16f * openProgress)
    val palmHeight = h * (0.48f - 0.14f * openProgress)
    val palmWidth = w * (0.50f - 0.04f * openProgress)
    drawRoundRect(
        brush = palmSkinBrush,
        topLeft = Offset(cx - palmWidth / 2f, palmTop),
        size = Size(palmWidth, palmHeight),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
    )
    drawRoundRect(
        color = GolYaPoochPalette.SkinOutline.copy(alpha = 0.85f),
        topLeft = Offset(cx - palmWidth / 2f, palmTop),
        size = Size(palmWidth, palmHeight),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = Stroke(width = w * 0.016f)
    )

    // جزئیات مشت بسته (هنگام openProgress < 0.75)
    if (openProgress < 0.75f) {
        val fistAlpha = (1f - openProgress / 0.75f).coerceIn(0f, 1f)
        val knucklePath = Path().apply {
            moveTo(cx - w * 0.19f, palmTop + palmHeight * 0.32f)
            quadraticTo(cx - w * 0.12f, palmTop + palmHeight * 0.20f, cx - w * 0.06f, palmTop + palmHeight * 0.32f)
            quadraticTo(cx, palmTop + palmHeight * 0.20f, cx + w * 0.06f, palmTop + palmHeight * 0.32f)
            quadraticTo(cx + w * 0.13f, palmTop + palmHeight * 0.20f, cx + w * 0.19f, palmTop + palmHeight * 0.32f)
        }
        drawPath(
            knucklePath,
            color = GolYaPoochPalette.SkinOutline.copy(alpha = 0.65f * fistAlpha),
            style = Stroke(width = w * 0.016f, cap = StrokeCap.Round)
        )
        drawLine(
            color = GolYaPoochPalette.SkinOutline.copy(alpha = 0.55f * fistAlpha),
            start = Offset(cx - w * 0.18f, palmTop + palmHeight * 0.50f),
            end = Offset(cx + w * 0.18f, palmTop + palmHeight * 0.50f),
            strokeWidth = w * 0.014f,
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = GolYaPoochPalette.SkinLight.copy(alpha = fistAlpha),
            topLeft = Offset(cx - w * 0.20f, palmTop + palmHeight * 0.56f),
            size = Size(w * 0.30f, palmHeight * 0.26f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        drawRoundRect(
            color = GolYaPoochPalette.SkinOutline.copy(alpha = 0.72f * fistAlpha),
            topLeft = Offset(cx - w * 0.20f, palmTop + palmHeight * 0.56f),
            size = Size(w * 0.30f, palmHeight * 0.26f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = Stroke(width = w * 0.013f)
        )

        // فقط برای پنهان‌کننده: درخشش ظریف مروارید مخفی روی مشت
        if (showSecretDot) {
            drawCircle(
                color = GolYaPoochPalette.GoldBright.copy(alpha = 0.92f),
                radius = w * 0.056f,
                center = Offset(cx, palmTop + palmHeight * 0.44f)
            )
            drawCircle(
                color = GolYaPoochPalette.IvoryText,
                radius = w * 0.022f,
                center = Offset(cx - w * 0.015f, palmTop + palmHeight * 0.425f)
            )
        }
    }

    if (openProgress > 0.35f) {
        val palmLineAlpha = ((openProgress - 0.35f) / 0.65f).coerceIn(0f, 1f) * 0.36f
        val linePath = Path().apply {
            moveTo(cx - w * 0.14f, h * 0.61f)
            quadraticTo(cx, h * 0.54f, cx + w * 0.14f, h * 0.63f)
        }
        drawPath(
            linePath,
            color = GolYaPoochPalette.SkinOutline.copy(alpha = palmLineAlpha),
            style = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
        )
    }

    // ۴) گوی «گُل» درخشان مرواریدی‌طلایی وسط کف دست باز
    if (showsGol && openProgress > 0.32f) {
        val orbScale = ((openProgress - 0.32f) / 0.68f).coerceIn(0f, 1f)
        val orbCenter = Offset(cx, h * 0.62f)
        val orbR = w * 0.112f * orbScale

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GolYaPoochPalette.GoldBright.copy(alpha = 0.78f * orbScale),
                    GolYaPoochPalette.GoldRich.copy(alpha = 0.28f * orbScale),
                    Color.Transparent
                ),
                center = orbCenter,
                radius = orbR * 2.25f
            ),
            center = orbCenter,
            radius = orbR * 2.25f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFBEB),
                    GolYaPoochPalette.GoldBright,
                    GolYaPoochPalette.GoldRich,
                    GolYaPoochPalette.GoldDeep
                ),
                center = Offset(orbCenter.x - orbR * 0.30f, orbCenter.y - orbR * 0.30f),
                radius = orbR * 1.48f
            ),
            center = orbCenter,
            radius = orbR
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.92f * orbScale),
            radius = orbR * 0.30f,
            center = Offset(orbCenter.x - orbR * 0.30f, orbCenter.y - orbR * 0.30f)
        )
    }

    // ۵) ابر غبار ملایم برای «پوچ!»
    if (!showsGol && openProgress > 0.5f && dustProgress < 0.98f) {
        val alpha = (1f - dustProgress) * 0.65f
        val baseCenter = Offset(cx, h * 0.58f)
        for (i in 0 until 6) {
            val angle = (2.0 * PI * i) / 6.0
            val dist = w * (0.08f + 0.24f * dustProgress)
            val px = baseCenter.x + (cos(angle) * dist).toFloat()
            val py = baseCenter.y + (sin(angle) * dist * 0.7f).toFloat() - w * 0.06f * dustProgress
            drawCircle(
                color = Color(0xFFE2E8F0).copy(alpha = alpha),
                radius = w * (0.03f + 0.04f * dustProgress),
                center = Offset(px, py)
            )
        }
    }
}

/**
 * نشانگر دایره‌ای پیشرفت امتیاز (با ایزوله‌سازی بصری امتیاز شاه‌گُل در نقطه آخر).
 */
@Composable
fun ScorePipRow(
    score: Int,
    targetScore: Int,
    activeColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..targetScore) {
            val filled = i <= score
            val isShahGolPip = targetScore >= 7 && i == targetScore
            val pipSize = when {
                compact && isShahGolPip -> 8.5.dp
                compact -> 7.dp
                isShahGolPip -> 10.5.dp
                else -> 8.5.dp
            }
            Box(
                modifier = Modifier
                    .size(pipSize)
                    .clip(CircleShape)
                    .background(
                        when {
                            filled -> activeColor
                            isShahGolPip -> GolYaPoochPalette.GoldBright.copy(alpha = 0.22f)
                            else -> Color.White.copy(alpha = 0.16f)
                        }
                    )
                    .border(
                        width = if (isShahGolPip) 1.1.dp else 0.7.dp,
                        color = if (filled) GolYaPoochPalette.IvoryText else GolYaPoochPalette.GoldBright.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
            )
        }
    }
}

/**
 * پلاک امتیاز چوب گردو و برنج برای یک تیم یا بازیکن در «گل یا پوچ» با ایزوله‌سازی BiDi و ارقام هم‌عرض.
 */
@Composable
fun GolYaPoochScoreCard(
    labelFa: String,
    score: Int,
    targetScore: Int,
    isHiding: Boolean,
    isRuby: Boolean,
    takZarbAvailable: Boolean,
    isActiveRoleHighlight: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = if (isRuby) GolYaPoochTablePalette.RubyBright else GolYaPoochTablePalette.TurquoiseBright
    val dotAccent = if (isRuby) GolYaPoochPalette.Ruby else GolYaPoochPalette.Turquoise
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
        color = GolYaPoochTablePalette.ObsidianPlaque.copy(alpha = 0.94f),
        border = BorderStroke(
            width = if (isActiveRoleHighlight) 1.8.dp else 1.dp,
            color = if (isActiveRoleHighlight) GolYaPoochPalette.GoldBright else accent.copy(alpha = 0.48f)
        ),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 4.dp else 6.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 7.dp else 8.dp)
                        .clip(CircleShape)
                        .background(dotAccent)
                )
                Text(
                    text = labelFa,
                    style = gypTightTextStyle(
                        MaterialTheme.typography.labelLarge,
                        fontSize = if (compact) 10.5.sp else 12.sp,
                        lineHeight = if (compact) 12.5.sp else 14.5.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = GolYaPoochPalette.IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isHiding) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 14.dp else 16.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFFBEB), GolYaPoochPalette.GoldBright, GolYaPoochPalette.GoldRich)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "گ",
                            style = gypTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 8.sp else 9.sp,
                                lineHeight = 10.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = GolYaPoochPalette.ParlorDark
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
            ) {
                Text(
                    text = gypBidiIsolate("${PersianDigits.format(score)}/${PersianDigits.format(targetScore)}"),
                    style = gypTightTextStyle(
                        MaterialTheme.typography.titleMedium,
                        fontSize = if (compact) 12.5.sp else 14.5.sp,
                        lineHeight = if (compact) 14.5.sp else 17.sp,
                        tabularNums = true
                    ),
                    fontWeight = FontWeight.Black,
                    color = GolYaPoochPalette.GoldBright,
                    maxLines = 1
                )
                ScorePipRow(
                    score = score,
                    targetScore = targetScore,
                    activeColor = dotAccent,
                    compact = compact
                )
            }
            if (takZarbAvailable) {
                Text(
                    text = "⚡ تک‌ضرب ×${gypBidiIsolate(PersianDigits.format(2))}",
                    style = gypTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 8.5.sp else 9.5.sp,
                        lineHeight = 11.sp,
                        tabularNums = true
                    ),
                    fontWeight = FontWeight.Bold,
                    color = GolYaPoochPalette.GoldBright,
                    maxLines = 1
                )
            }
        }
    }
}
