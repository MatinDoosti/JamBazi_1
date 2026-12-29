package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.ui.motion.GamePacingConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalTabletopAnimationsEnabled = staticCompositionLocalOf { true }
val LocalGameAnimationSpeed = staticCompositionLocalOf { GameAnimationSpeed.SLOW }
val LocalGameSpeedPercent = staticCompositionLocalOf { GamePacingConfig.DEFAULT_SPEED_PERCENT }
val LocalGameSpeedScale = staticCompositionLocalOf { GamePacingConfig.DEFAULT_SPEED_PERCENT / 100f }
val LocalOnGameSpeedPercentChange = staticCompositionLocalOf<((Int) -> Unit)?> { null }
val LocalCardBackStyle = staticCompositionLocalOf { CardBackStyle.CLASSIC_RED }
val LocalChaharBargTableStyle = staticCompositionLocalOf { ChaharBargTableStyle.CRIMSON_CARPET }

/**
 * درخشش ملایم و کم‌مصرف برای نشان‌گر نوبت فعال بازیکن بدون جابه‌جایی چیدمان.
 * وقتی `isTurn == false` باشد هیچ Transition فعالی نگه داشته نمی‌شود.
 */
fun Modifier.activeTurnGlow(
    isTurn: Boolean,
    glowColor: Color,
    cornerRadius: Dp = 14.dp
): Modifier {
    if (!isTurn) return this
    return composed {
        val glowAlpha by animateFloatAsState(
            targetValue = if (isTurn) 0.65f else 0f,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "turn_glow_alpha"
        )
        drawBehind {
            val radiusPx = cornerRadius.toPx()
            drawRoundRect(
                color = glowColor.copy(alpha = glowAlpha * 0.35f),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 6.dp.toPx())
            )
        }
    }
}

/**
 * انتقال نرم برای تغییر کارت روی میز بازی.
 */
@Composable
fun <T> AnimatedTabletopCard(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = targetState,
        transitionSpec = {
            (fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(180)))
                .togetherWith(fadeOut(animationSpec = tween(140)))
        },
        modifier = modifier,
        label = "tabletop_card_transition"
    ) { state ->
        content(state)
    }
}

private data class ConfettiParticle(
    val startXFraction: Float,
    val angleRad: Float,
    val speed: Float,
    val radiusDp: Float,
    val color: Color
)

/**
 * جشن بصری کوتاه (۲٫۵ ثانیه) در پایان مسابقه با مصرف باتری نزدیک به صفر؛
 * کاملاً غیرمسدودکننده است تا کلیک روی دکمه‌های صفحه نتایج بدون اختلال انجام شود.
 */
@Composable
fun VictoryCelebrationOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2_400, easing = FastOutSlowInEasing)
        )
    }

    val particles = remember {
        val palette = listOf(
            Color(0xFFD99B26),
            Color(0xFF0F8B8D),
            Color(0xFF1F9D55),
            Color(0xFFD94F3D),
            Color(0xFF5E35B1)
        )
        List(28) { idx ->
            val fraction = (idx + 1) / 29f
            val angle = (-1.15f + (idx % 9) * 0.28f)
            ConfettiParticle(
                startXFraction = fraction,
                angleRad = angle,
                speed = 0.55f + (idx % 5) * 0.14f,
                radiusDp = 3.5f + (idx % 3) * 1.5f,
                color = palette[idx % palette.size]
            )
        }
    }

    val t = progress.value
    if (t >= 1f) return
    val fadeAlpha = if (t > 0.72f) ((1f - t) / 0.28f).coerceIn(0f, 1f) else 1f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("victory_celebration_overlay")
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        particles.forEach { p ->
            val originX = w * p.startXFraction
            val dx = sin(p.angleRad) * w * 0.18f * t * p.speed
            val dy = (cos(p.angleRad) * 0.15f * h * t) + (h * 0.55f * t * p.speed)
            val x = originX + dx
            val y = (h * 0.08f) + dy
            if (y in 0f..h) {
                drawCircle(
                    color = p.color.copy(alpha = fadeAlpha * 0.85f),
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
    }
}

/**
 * لرزش ضربه‌ای کوتاه و میرا روی تغییر [triggerKey] بدون هیچ Transition بی‌نهایت.
 */
@Composable
fun rememberTabletopImpactShakePx(
    triggerKey: Any?,
    amplitudePx: Float = 14f,
    enabled: Boolean = LocalTabletopAnimationsEnabled.current
): Float {
    val offset = remember { Animatable(0f) }
    var seenFirst by remember { mutableStateOf(false) }
    LaunchedEffect(triggerKey, enabled) {
        if (!seenFirst) {
            seenFirst = true
            return@LaunchedEffect
        }
        if (!enabled || triggerKey == null) {
            offset.snapTo(0f)
            return@LaunchedEffect
        }
        val peaks = listOf(1f, -0.85f, 0.65f, -0.45f, 0.25f, 0f)
        for (p in peaks) {
            offset.animateTo(
                targetValue = amplitudePx * p,
                animationSpec = tween(durationMillis = 48, easing = FastOutSlowInEasing)
            )
        }
    }
    return offset.value
}

/**
 * افکت برگرداندن سه‌بعدی کارت روی محور Y هنگام تغییر [flipKey].
 */
@Composable
fun FlipRevealCardBox(
    flipKey: Any?,
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalTabletopAnimationsEnabled.current,
    backContent: (@Composable () -> Unit)? = null,
    frontContent: @Composable () -> Unit
) {
    val rotation = remember { Animatable(if (enabled && flipKey != null) 180f else 0f) }
    LaunchedEffect(flipKey, enabled) {
        if (!enabled || flipKey == null) {
            rotation.snapTo(0f)
            return@LaunchedEffect
        }
        rotation.snapTo(180f)
        rotation.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
        )
    }
    val deg = rotation.value
    Box(
        modifier = modifier.graphicsLayer {
            rotationY = deg
            cameraDistance = 14f * density
        }
    ) {
        if (deg > 90f && backContent != null) {
            Box(
                modifier = Modifier.graphicsLayer { rotationY = 180f }
            ) {
                backContent()
            }
        } else {
            frontContent()
        }
    }
}

/**
 * انفجار ذرات شعاعی رویدادمحور (برای سور چهاربرگ، Wild/+4 اونو، یا تکمیل خانه).
 */
@Composable
fun RadialBurstEffectOverlay(
    triggerKey: Any?,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalTabletopAnimationsEnabled.current
) {
    val progress = remember { Animatable(1f) }
    var seenInitial by remember { mutableStateOf(false) }
    LaunchedEffect(triggerKey, enabled) {
        if (!seenInitial) {
            seenInitial = true
            return@LaunchedEffect
        }
        if (!enabled || triggerKey == null) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing)
        )
    }

    val t = progress.value
    if (t >= 1f || colors.isEmpty()) return
    val fadeAlpha = (1f - t).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.44f
        val maxR = minOf(size.width, size.height) * 0.46f
        val count = 18
        for (i in 0 until count) {
            val angle = (2.0 * PI * i) / count
            val radius = maxR * (0.2f + 0.8f * t) * (0.75f + (i % 3) * 0.12f)
            val px = cx + (cos(angle) * radius).toFloat()
            val py = cy + (sin(angle) * radius).toFloat()
            val dotRadius = (5.5f - 2.5f * t).dp.toPx()
            drawCircle(
                color = colors[i % colors.size].copy(alpha = fadeAlpha * 0.9f),
                radius = dotRadius,
                center = Offset(px, py)
            )
        }
    }
}
