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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.golyapooch.GolYaPoochHandInfo
import com.example.game.golyapooch.GolYaPoochTeam
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object GolYaPoochPalette {
    val GoldBright = Color(0xFFFDE047)
    val GoldRich = Color(0xFFF59E0B)
    val GoldDeep = Color(0xFFB45309)
    val Ruby = Color(0xFFE11D48)
    val RubyDark = Color(0xFF881337)
    val Turquoise = Color(0xFF14B8A6)
    val TurquoiseDark = Color(0xFF0F766E)
    val ParlorDark = Color(0xFF2B0A14)
    val ParlorRibbon = Color(0xFF3E101E)
    val IvoryText = Color(0xFFFFFBEB)
    val MutedCream = Color(0xFFE9D5C4)
    val SkinLight = Color(0xFFF7CAA5)
    val SkinMid = Color(0xFFE3A676)
    val SkinShadow = Color(0xFFC27F52)
    val SkinOutline = Color(0xFF6E3F22)
}

/**
 * دست انیمیشنی دست‌ساز (`Compose Canvas`) که از **مشت بسته** با سایه‌روشن گرم و آستین مخملی
 * به **کف دست باز** (مورف نرم ۴۲۰ میلی‌ثانیه) باز می‌شود؛ اگر حاوی «گُل» باشد یک گوی مروارید‌طلایی
 * درخشان نمایش می‌دهد و اگر «پوچ» باشد ابر غبار ملایم پخش می‌کند!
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
    modifier: Modifier = Modifier
) {
    val targetOpen = if (isOpen) 1f else 0f
    val openProgress by animateFloatAsState(
        targetValue = targetOpen,
        animationSpec = tween(
            durationMillis = if (GamePacingConfig.instantForTests) 0 else 420,
            easing = FastOutSlowInEasing
        ),
        label = "hand_open_morph"
    )

    val dustProgress = remember { Animatable(1f) }
    LaunchedEffect(isOpen, showsGol) {
        if (isOpen && !showsGol && !GamePacingConfig.instantForTests) {
            dustProgress.snapTo(0f)
            dustProgress.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
        } else {
            dustProgress.snapTo(1f)
        }
    }

    val infinite = rememberInfiniteTransition(label = "hand_idle")
    val swayPhase by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isShaking) 95 else 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hand_sway"
    )

    val translationX = when {
        GamePacingConfig.instantForTests -> 0f
        isShaking -> swayPhase * 10f
        isAmbientSway -> swayPhase * if (hand.isLeftHand) 4.5f else -4.5f
        else -> 0f
    }
    val translationY = when {
        GamePacingConfig.instantForTests -> 0f
        isShaking -> -kotlin.math.abs(swayPhase) * 4f
        isAmbientSway -> kotlin.math.abs(swayPhase) * -5f
        else -> 0f
    }
    val rotationDeg = when {
        GamePacingConfig.instantForTests -> 0f
        isShaking -> swayPhase * 4.5f
        isAmbientSway -> swayPhase * if (hand.isLeftHand) 2.2f else -2.2f
        else -> 0f
    }

    val cuffPrimary = if (team == GolYaPoochTeam.TEAM_A) GolYaPoochPalette.RubyDark else GolYaPoochPalette.TurquoiseDark
    val cuffAccent = if (team == GolYaPoochTeam.TEAM_A) GolYaPoochPalette.Ruby else GolYaPoochPalette.Turquoise
    val borderColor = when {
        showsGol && isOpen -> GolYaPoochPalette.GoldBright
        isSelected -> GolYaPoochPalette.GoldBright
        showsSecretHiderMarker -> GolYaPoochPalette.GoldRich
        isPoochTargetMode && isInteractive -> Color(0xFF93C5FD)
        isOpen && hand.isEliminated -> Color(0x55FFFFFF)
        else -> Color(0x44FDE68A)
    }

    val cardBgAlpha = if (hand.isEliminated && !showsGol) 0.55f else 0.92f

    Column(
        modifier = modifier
            .graphicsLayer {
                this.translationX = translationX
                this.translationY = translationY
                rotationZ = rotationDeg
                scaleX = if (isSelected) 1.05f else 1f
                scaleY = if (isSelected) 1.05f else 1f
            }
            .testTag("golyapooch_hand_${hand.handIndex}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(handSize)
                .shadow(
                    elevation = if (isSelected || (showsGol && isOpen)) 14.dp else 6.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = GolYaPoochPalette.GoldRich,
                    spotColor = if (showsGol && isOpen) GolYaPoochPalette.GoldBright else Color.Black
                )
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF6B1A2D).copy(alpha = cardBgAlpha),
                            GolYaPoochPalette.ParlorDark.copy(alpha = cardBgAlpha)
                        )
                    )
                )
                .border(
                    width = if (isSelected || (showsGol && isOpen)) 2.5.dp else 1.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(24.dp)
                )
                .clickable(enabled = isInteractive, onClick = onClick)
                .semantics {
                    contentDescription = "${hand.ownerDisplayName} ${hand.sideLabelFa}"
                },
            contentAlignment = Alignment.Center
        ) {
            // هاله طلایی پشت دست برنده یا منتخب
            if (isSelected || showsSecretHiderMarker || (showsGol && isOpen)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GolYaPoochPalette.GoldBright.copy(alpha = if (showsGol && isOpen) 0.42f else 0.24f),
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
                    .padding(6.dp)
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

            // انفجار نور طلایی روی «گُل» هنگام رو شدن
            if (showsGol && isOpen && revealBurstTrigger != null) {
                ImpactBurstEffect(
                    trigger = revealBurstTrigger,
                    style = ImpactBurstStyle.STARBURST,
                    size = handSize * 0.92f
                )
            }

            // برچسب کوچک وضعیت روی دست باز یا دست دارای علامت مخفی پنهان‌کننده
            if (isOpen && showsGol) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GolYaPoochPalette.GoldRich,
                    border = BorderStroke(1.dp, GolYaPoochPalette.IvoryText),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = "گُل!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = GolYaPoochPalette.ParlorDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else if (isOpen && !showsGol) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC334155),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = "پوچ!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else if (showsSecretHiderMarker) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GolYaPoochPalette.GoldBright,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = "گُل اینجاست",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = GolYaPoochPalette.ParlorDark,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = hand.sideLabelFa,
            style = MaterialTheme.typography.labelMedium,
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
    // نوار طلایی تزئینی روی آستین
    drawLine(
        color = GolYaPoochPalette.GoldBright.copy(alpha = 0.85f),
        start = Offset(cx - w * 0.21f, h * 0.81f),
        end = Offset(cx + w * 0.21f, h * 0.81f),
        strokeWidth = w * 0.016f,
        cap = StrokeCap.Round
    )
    // لوزی نگین‌دار وسط آستین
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
        // انگشت‌های سه‌بندی بازشونده (اشاره، وسط، حلقه، کوچک)
        val fingerSpecs = listOf(
            Triple(-0.155f, 0.28f, 0.064f), // اشاره
            Triple(-0.045f, 0.21f, 0.068f), // وسط
            Triple(0.068f, 0.24f, 0.064f),  // حلقه
            Triple(0.168f, 0.34f, 0.054f)   // کوچک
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
        // شست بازشده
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

    // جزئیات مشت بسته (هنگام openProgress < 0.7)
    if (openProgress < 0.75f) {
        val fistAlpha = (1f - openProgress / 0.75f).coerceIn(0f, 1f)
        // قوس بند انگشتان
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
        // خط انگشتان خم‌شده
        drawLine(
            color = GolYaPoochPalette.SkinOutline.copy(alpha = 0.55f * fistAlpha),
            start = Offset(cx - w * 0.18f, palmTop + palmHeight * 0.50f),
            end = Offset(cx + w * 0.18f, palmTop + palmHeight * 0.50f),
            strokeWidth = w * 0.014f,
            cap = StrokeCap.Round
        )
        // شست جمع‌شده جلوی مشت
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

        // اگر پنهان‌کننده به دست خودش نگاه می‌کند، درخشش کوچک مخفی نشان می‌دهد
        if (showSecretDot) {
            drawCircle(
                color = GolYaPoochPalette.GoldBright.copy(alpha = 0.9f),
                radius = w * 0.055f,
                center = Offset(cx, palmTop + palmHeight * 0.44f)
            )
            drawCircle(
                color = GolYaPoochPalette.IvoryText,
                radius = w * 0.022f,
                center = Offset(cx - w * 0.015f, palmTop + palmHeight * 0.425f)
            )
        }
    }

    // خطوط نرم کف دست باز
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

    // ۴) گوی «گُل» درخشان مرواریدی‌طلایی وسط کف دست باز!
    if (showsGol && openProgress > 0.32f) {
        val orbScale = ((openProgress - 0.32f) / 0.68f).coerceIn(0f, 1f)
        val orbCenter = Offset(cx, h * 0.62f)
        val orbR = w * 0.105f * orbScale

        // هاله بیرونی
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GolYaPoochPalette.GoldBright.copy(alpha = 0.72f * orbScale),
                    GolYaPoochPalette.GoldRich.copy(alpha = 0.25f * orbScale),
                    Color.Transparent
                ),
                center = orbCenter,
                radius = orbR * 2.1f
            ),
            center = orbCenter,
            radius = orbR * 2.1f
        )
        // گوی اصلی
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFBEB),
                    GolYaPoochPalette.GoldBright,
                    GolYaPoochPalette.GoldRich,
                    GolYaPoochPalette.GoldDeep
                ),
                center = Offset(orbCenter.x - orbR * 0.30f, orbCenter.y - orbR * 0.30f),
                radius = orbR * 1.45f
            ),
            center = orbCenter,
            radius = orbR
        )
        // درخشش سفید روی مروارید
        drawCircle(
            color = Color.White.copy(alpha = 0.9f * orbScale),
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
 * نشانگر دایره‌ای پیشرفت امتیاز (تعداد نقطه‌های پرشده به نسبت امتیاز هدف).
 */
@Composable
fun ScorePipRow(
    score: Int,
    targetScore: Int,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..targetScore) {
            val filled = i <= score
            val isShahGolPip = targetScore >= 7 && i == targetScore
            Box(
                modifier = Modifier
                    .size(if (isShahGolPip) 11.dp else 9.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            filled -> activeColor
                            isShahGolPip -> GolYaPoochPalette.GoldBright.copy(alpha = 0.20f)
                            else -> Color.White.copy(alpha = 0.16f)
                        }
                    )
                    .border(
                        width = if (isShahGolPip) 1.2.dp else 0.7.dp,
                        color = if (filled) GolYaPoochPalette.IvoryText else GolYaPoochPalette.GoldBright.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
            )
        }
    }
}

/**
 * کارت امتیاز یک تیم یا بازیکن در نوار بالای صفحه «گل یا پوچ».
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
    modifier: Modifier = Modifier
) {
    val accent = if (isRuby) GolYaPoochPalette.Ruby else GolYaPoochPalette.Turquoise
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = GolYaPoochPalette.ParlorRibbon.copy(alpha = 0.90f),
        border = BorderStroke(
            width = if (isActiveRoleHighlight) 2.dp else 1.dp,
            color = if (isActiveRoleHighlight) GolYaPoochPalette.GoldBright else accent.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = labelFa,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = GolYaPoochPalette.IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isHiding) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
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
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Black,
                            color = GolYaPoochPalette.ParlorDark
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${PersianDigits.format(score)}/${PersianDigits.format(targetScore)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = GolYaPoochPalette.GoldBright
                )
                ScorePipRow(
                    score = score,
                    targetScore = targetScore,
                    activeColor = accent
                )
            }
            if (takZarbAvailable) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "⚡ تک‌ضرب ×۲ آماده",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = GolYaPoochPalette.GoldBright
                )
            }
        }
    }
}
