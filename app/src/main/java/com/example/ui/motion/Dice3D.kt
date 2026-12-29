package com.example.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * تاس سه‌بعدی پرسپکتیو واقعی روی Canvas (الهام‌گرفته از Ludo King و Monopoly GO):
 * - مکعب پرسپکتیو با نمایش هم‌زمان رویه عاجی براق و دیواره‌های جانبی سایه‌خورده بر اساس زوایای چرخش
 * - نقاط گود و براق پرسپکتیو‌شده (قرمز یاقوتی برای ۱ و ۴ به‌صورت پیش‌فرض، ذغالی عمیق برای سایرین)
 * - سایه زمینی پویا و مستقل روی میز که با بالا رفتن تاس کوچک‌تر، نرم‌تر و جابه‌جا می‌شود
 * - فیزیک پرتاب واقعی شامل ۳ پرش میراشونده (بلند -> متوسط -> لرزش ظریف نشیمن) و کاهش تدریجی سرعت چرخش
 */
@Composable
fun Dice3D(
    value: Int,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    rollTrigger: Any? = value,
    animateOnMount: Boolean = false,
    bodyColor: Color = Color(0xFFFFFAF0),
    edgeColor: Color = Color(0xFFD6C5A7),
    crimsonPipColor: Color = Color(0xFFC62828),
    darkPipColor: Color = Color(0xFF1E293B),
    crimsonFaces: Set<Int> = setOf(1, 4),
    hapticsEnabled: Boolean = true,
    spinSeed: Int = 0,
    isometricBlackPipStyle: Boolean = false,
    restPitchRad: Float? = null,
    restYawRad: Float? = null,
    restRollRad: Float? = null,
    onRollFinished: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val safeValue = value.coerceIn(1, 6)
    val density = LocalDensity.current.density
    val haptics = LocalHapticFeedback.current
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current

    val rollProgress = remember { Animatable(1f) }
    var isFirstComposition by remember { mutableIntStateOf(1) }

    val spinDirX = remember(spinSeed) { if (spinSeed % 2 == 0) 1f else -1f }
    val spinDirY = remember(spinSeed) { if (spinSeed % 3 == 0) -1f else 1f }
    val spinDirZ = remember(spinSeed) { if (spinSeed % 2 == 0) -1f else 1f }

    LaunchedEffect(rollTrigger, safeValue) {
        if (isFirstComposition == 1 && !animateOnMount) {
            isFirstComposition = 0
            rollProgress.snapTo(1f)
            return@LaunchedEffect
        }
        isFirstComposition = 0

        if (!animationsEnabled || GamePacingConfig.instantForTests || rollTrigger == null) {
            rollProgress.snapTo(1f)
            onRollFinished?.invoke()
            return@LaunchedEffect
        }

        if (hapticsEnabled) {
            runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }

        val durationMs = GamePacingConfig.diceRollDurationMs(animationSpeed)
        rollProgress.snapTo(0f)
        var bounceOneTicked = false
        var bounceTwoTicked = false
        rollProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        ) {
            if (hapticsEnabled) {
                if (!bounceOneTicked && this.value >= 0.52f) {
                    bounceOneTicked = true
                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                }
                if (!bounceTwoTicked && this.value >= 0.80f) {
                    bounceTwoTicked = true
                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                }
            }
        }

        if (hapticsEnabled) {
            runCatching { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
        }
        onRollFinished?.invoke()
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    val resolvedBody = if (isometricBlackPipStyle) Color(0xFFF8FAFC) else bodyColor
    val resolvedEdge = if (isometricBlackPipStyle) Color(0xFFBAC3CE) else edgeColor
    val resolvedDarkPip = if (isometricBlackPipStyle) Color(0xFF101318) else darkPipColor
    val resolvedCrimsonFaces = if (isometricBlackPipStyle) emptySet() else crimsonFaces

    Box(
        modifier = modifier
            .size(size)
            .then(clickableModifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val t = rollProgress.value.coerceIn(0f, 1f)
            val isResting = t >= 0.999f

            // ۳ پرش میراشونده فیزیکی (بلند -> متوسط -> نشیمن ریز)
            val airHeight = if (isResting) 0f else computeDampedBounceHeight(t)
            val driftAmp = if (isometricBlackPipStyle) 0.075f else 0.14f
            val driftX = if (isResting) 0f else {
                val damp = (1f - t).pow(1.6f)
                sin(t * 2.5f * PI).toFloat() * this.size.width * driftAmp * damp * spinDirY
            }

            // کاهش تدریجی سرعت چرخش حول سه محور + تکان ظریف در پرش سوم
            val rotEase = 1f - (1f - t).pow(3.2f)
            val wobbleEnv = if (isResting) 0f else if (t > 0.72f) {
                val u = (t - 0.72f) / 0.28f
                sin(u * 3f * PI).toFloat() * (1f - u) * 0.18f
            } else {
                0f
            }

            // زاویه سه‌بعدی در حالت سکون تا سه وجه سایه‌خورده مکعب دیده شوند
            val restPitch = restPitchRad ?: if (isometricBlackPipStyle) -0.44f else -0.22f
            val restYaw = restYawRad ?: if (isometricBlackPipStyle) 0.56f else 0.18f
            val restRoll = restRollRad ?: if (isometricBlackPipStyle) -0.10f else 0.03f

            val pitch = restPitch + spinDirX * (4f * PI.toFloat()) * (1f - rotEase) + wobbleEnv * 0.8f
            val yaw = restYaw + spinDirY * (4f * PI.toFloat()) * (1f - rotEase) - wobbleEnv * 0.5f
            val roll = restRoll + spinDirZ * (2f * PI.toFloat()) * (1f - rotEase) + wobbleEnv * 0.35f

            val maxLiftPx = if (isometricBlackPipStyle) {
                minOf(this.size.height * 0.19f, 15f * density)
            } else {
                this.size.height * 0.52f
            }
            val dieLiftPx = airHeight * maxLiftPx
            val dieScale = 1f + airHeight * (if (isometricBlackPipStyle) 0.10f else 0.18f)

            // ۱. سایه زمینی مستقل روی سطح میز (با اوج گرفتن تاس کوچک‌تر، محوتر و کمی به راست-پایین می‌رود)
            drawDynamicDieGroundShadow(
                dieSize = this.size.minDimension,
                airHeight = airHeight,
                driftX = driftX,
                density = density
            )

            // ۲. مکعب سه‌بعدی پرسپکتیو معلق در هوا
            val cubeCenter = Offset(
                x = this.size.width / 2f + driftX,
                y = this.size.height / 2f - dieLiftPx
            )
            drawPerspectiveDieCube(
                center = cubeCenter,
                halfExtent = this.size.minDimension * (if (isometricBlackPipStyle) 0.31f else 0.31f) * dieScale,
                frontFaceValue = safeValue,
                pitchRad = pitch,
                yawRad = yaw,
                rollRad = roll,
                bodyColor = resolvedBody,
                edgeColor = resolvedEdge,
                crimsonPipColor = crimsonPipColor,
                darkPipColor = resolvedDarkPip,
                crimsonFaces = resolvedCrimsonFaces,
                isometricMetallicStyle = isometricBlackPipStyle
            )
        }
    }
}

/**
 * قاب مخملی-چوبی لمسی (Felt Dice Tray) برای نگه‌داری تاس‌های بازی‌های رومیزی.
 */
@Composable
fun FeltDiceTray(
    modifier: Modifier = Modifier,
    feltCenterColor: Color = Color(0xFF14532D),
    feltEdgeColor: Color = Color(0xFF0A2E1A),
    woodLightColor: Color = Color(0xFF7A4824),
    woodDarkColor: Color = Color(0xFF3E200C),
    accentGoldColor: Color = Color(0xFFD9A441),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = woodDarkColor,
        border = BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                listOf(accentGoldColor.copy(alpha = 0.85f), woodLightColor, accentGoldColor.copy(alpha = 0.65f))
            )
        ),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(woodLightColor, Color(0xFF5A3116), woodDarkColor)
                    )
                )
                .padding(5.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(feltCenterColor, feltEdgeColor)
                    )
                )
                .border(
                    width = 1.dp,
                    color = accentGoldColor.copy(alpha = 0.38f),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * مجموعه دوتایی تاس سه‌بعدی برای مونوپولی و بازی‌های دو تاسی با جهت چرخش مستقل برای هر تاس.
 */
@Composable
fun DualDice3D(
    dieOne: Int,
    dieTwo: Int,
    modifier: Modifier = Modifier,
    dieSize: Dp = 58.dp,
    spacing: Dp = 12.dp,
    rollTrigger: Any? = Pair(dieOne, dieTwo),
    animateOnMount: Boolean = false,
    hapticsEnabled: Boolean = true,
    isometricBlackPipStyle: Boolean = false,
    onRollFinished: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.testTag("dual_dice_3d"),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dice3D(
            value = dieOne,
            size = dieSize,
            rollTrigger = rollTrigger,
            animateOnMount = animateOnMount,
            hapticsEnabled = hapticsEnabled,
            spinSeed = 0,
            isometricBlackPipStyle = isometricBlackPipStyle,
            restPitchRad = if (isometricBlackPipStyle) -0.46f else null,
            restYawRad = if (isometricBlackPipStyle) 0.56f else null,
            restRollRad = if (isometricBlackPipStyle) -0.14f else null,
            onRollFinished = onRollFinished,
            onClick = onClick,
            modifier = Modifier.testTag("die_3d_first")
        )
        Dice3D(
            value = dieTwo,
            size = dieSize,
            rollTrigger = rollTrigger,
            animateOnMount = animateOnMount,
            hapticsEnabled = false,
            spinSeed = 1,
            isometricBlackPipStyle = isometricBlackPipStyle,
            restPitchRad = if (isometricBlackPipStyle) -0.38f else null,
            restYawRad = if (isometricBlackPipStyle) -0.52f else null,
            restRollRad = if (isometricBlackPipStyle) 0.16f else null,
            onClick = onClick,
            modifier = Modifier.testTag("die_3d_second")
        )
    }
}

/**
 * منحنی فیزیکی ۳ پرش میراشونده:
 * - پرش ۱ (بلند): 0.00..0.52 با اوج 1.00
 * - پرش ۲ (متوسط): 0.52..0.80 با اوج 0.42
 * - پرش ۳ (نشیمن ظریف): 0.80..1.00 با اوج 0.13
 */
internal fun computeDampedBounceHeight(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    return when {
        clamped < 0.52f -> {
            val u = clamped / 0.52f
            4f * u * (1f - u)
        }
        clamped < 0.80f -> {
            val u = (clamped - 0.52f) / 0.28f
            4f * u * (1f - u) * 0.42f
        }
        else -> {
            val u = (clamped - 0.80f) / 0.20f
            4f * u * (1f - u) * 0.13f
        }
    }
}

private data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vec3(x * scalar, y * scalar, z * scalar)
    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z
    fun normalized(): Vec3 {
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f)
        return Vec3(x / len, y / len, z / len)
    }
}

private fun rotateVec3(v: Vec3, pitch: Float, yaw: Float, roll: Float): Vec3 {
    // Rotate around X (pitch)
    val cp = cos(pitch)
    val sp = sin(pitch)
    val x1 = v.x
    val y1 = v.y * cp - v.z * sp
    val z1 = v.y * sp + v.z * cp

    // Rotate around Y (yaw)
    val cy = cos(yaw)
    val sy = sin(yaw)
    val x2 = x1 * cy + z1 * sy
    val y2 = y1
    val z2 = -x1 * sy + z1 * cy

    // Rotate around Z (roll)
    val cr = cos(roll)
    val sr = sin(roll)
    val x3 = x2 * cr - y2 * sr
    val y3 = x2 * sr + y2 * cr
    val z3 = z2

    return Vec3(x3, y3, z3)
}

private fun projectVec3(v: Vec3, center: Offset, scale: Float, focal: Float = 4.6f): Offset {
    val persp = focal / (focal - v.z).coerceAtLeast(1.2f)
    return Offset(
        x = center.x + v.x * scale * persp,
        y = center.y + v.y * scale * persp
    )
}

private data class CubeFaceDef(
    val value: Int,
    val normal: Vec3,
    val uAxis: Vec3,
    val vAxis: Vec3
)

/**
 * چیدمان استاندارد مکعب تاس طوری که وجوه روبه‌رو همیشه جمعشان ۷ باشد
 * و وجه روبه‌روی دوربین در پایان پرتاب دقیقاً [frontValue] باشد.
 */
private fun buildStandardDieFaces(frontValue: Int): List<CubeFaceDef> {
    val front = frontValue.coerceIn(1, 6)
    val (right, top) = when (front) {
        1 -> 2 to 3
        2 -> 3 to 1
        3 -> 1 to 2
        4 -> 6 to 2
        5 -> 6 to 3
        else -> 5 to 4
    }
    val back = 7 - front
    val left = 7 - right
    val bottom = 7 - top
    return listOf(
        CubeFaceDef(front, Vec3(0f, 0f, 1f), Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f)),
        CubeFaceDef(back, Vec3(0f, 0f, -1f), Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f)),
        CubeFaceDef(right, Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f)),
        CubeFaceDef(left, Vec3(-1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f)),
        CubeFaceDef(top, Vec3(0f, -1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f)),
        CubeFaceDef(bottom, Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f))
    )
}

private fun DrawScope.drawDynamicDieGroundShadow(
    dieSize: Float,
    airHeight: Float,
    driftX: Float,
    density: Float
) {
    val baseW = dieSize * 0.78f
    val baseH = dieSize * 0.30f
    val scale = 1f - 0.34f * airHeight
    val w = baseW * scale
    val h = baseH * scale
    val alpha = (0.44f - 0.24f * airHeight).coerceIn(0.10f, 0.48f)
    val shadowCenter = Offset(
        x = size.width / 2f + driftX * 0.55f + airHeight * dieSize * 0.22f + 1.5f * density,
        y = size.height * 0.80f + airHeight * dieSize * 0.10f
    )
    val outerAlpha = (alpha * 0.42f).coerceIn(0.05f, 0.24f)
    drawOval(
        color = Color.Black.copy(alpha = outerAlpha),
        topLeft = Offset(shadowCenter.x - w / 2f, shadowCenter.y - h / 2f),
        size = Size(w, h)
    )
    drawOval(
        color = Color.Black.copy(alpha = (alpha * 0.72f).coerceIn(0.08f, 0.36f)),
        topLeft = Offset(shadowCenter.x - w * 0.34f, shadowCenter.y - h * 0.34f),
        size = Size(w * 0.68f, h * 0.68f)
    )
}

private fun DrawScope.drawPerspectiveDieCube(
    center: Offset,
    halfExtent: Float,
    frontFaceValue: Int,
    pitchRad: Float,
    yawRad: Float,
    rollRad: Float,
    bodyColor: Color,
    edgeColor: Color,
    crimsonPipColor: Color,
    darkPipColor: Color,
    crimsonFaces: Set<Int>,
    isometricMetallicStyle: Boolean = false
) {
    val lightDir = if (isometricMetallicStyle) {
        Vec3(-0.30f, -0.78f, 0.55f).normalized()
    } else {
        Vec3(-0.44f, -0.58f, 0.68f).normalized()
    }
    val focalLen = if (isometricMetallicStyle) 5.4f else 4.6f
    val faces = buildStandardDieFaces(frontFaceValue)

    data class VisibleFace(
        val def: CubeFaceDef,
        val rotNormal: Vec3,
        val rotCenter: Vec3,
        val rotU: Vec3,
        val rotV: Vec3
    )

    val visible = faces.mapNotNull { def ->
        val rn = rotateVec3(def.normal, pitchRad, yawRad, rollRad)
        if (rn.z <= 0.01f) return@mapNotNull null
        VisibleFace(
            def = def,
            rotNormal = rn,
            rotCenter = rotateVec3(def.normal, pitchRad, yawRad, rollRad),
            rotU = rotateVec3(def.uAxis, pitchRad, yawRad, rollRad),
            rotV = rotateVec3(def.vAxis, pitchRad, yawRad, rollRad)
        )
    }.sortedBy { it.rotCenter.z }

    val bevelStrokePx = (halfExtent * if (isometricMetallicStyle) 0.44f else 0.24f).coerceAtLeast(2.6f)
    val rimColor = if (isometricMetallicStyle) {
        Color(0xFF9EA8B5)
    } else {
        lerp(edgeColor, Color(0xFF7B6548), 0.55f)
    }

    val scratchCavityPath = Path()
    val scratchPipPath = Path()

    visible.forEach { vf ->
        val diffuse = vf.rotNormal.dot(lightDir).coerceIn(0f, 1f)
        val aoShade = if (isometricMetallicStyle) {
            (0.32f + 0.68f * diffuse)
        } else {
            (0.35f + 0.65f * diffuse)
        }
        val topLit = if (isometricMetallicStyle) {
            lerp(Color(0xFFE5EAF0), Color.White, 0.64f + 0.36f * aoShade)
        } else {
            lerp(edgeColor, Color.White, 0.52f + 0.36f * aoShade)
        }
        val baseFace = if (isometricMetallicStyle) {
            lerp(Color(0xFFB4BDC9), Color(0xFFF6F8FA), aoShade)
        } else {
            lerp(lerp(edgeColor, Color(0xFF9C8664), 0.40f), bodyColor, aoShade)
        }
        val shadowCorner = if (isometricMetallicStyle) {
            lerp(Color(0xFF7B8594), Color(0xFFC5CDD8), aoShade * 0.88f)
        } else {
            lerp(lerp(edgeColor, Color(0xFF7E684A), 0.55f), edgeColor, aoShade * 0.85f)
        }

        // ۴ گوشه بیرونی وجه برای بدنه گرد لبه‌تراش‌شده
        val outerCorners = listOf(
            projectVec3(vf.rotCenter - vf.rotU - vf.rotV, center, halfExtent, focalLen),
            projectVec3(vf.rotCenter + vf.rotU - vf.rotV, center, halfExtent, focalLen),
            projectVec3(vf.rotCenter + vf.rotU + vf.rotV, center, halfExtent, focalLen),
            projectVec3(vf.rotCenter - vf.rotU + vf.rotV, center, halfExtent, focalLen)
        )
        val outerPath = if (isometricMetallicStyle) {
            buildRoundedQuadPath(outerCorners, cornerRadiusFraction = 0.24f)
        } else {
            Path().apply {
                moveTo(outerCorners[0].x, outerCorners[0].y)
                lineTo(outerCorners[1].x, outerCorners[1].y)
                lineTo(outerCorners[2].x, outerCorners[2].y)
                lineTo(outerCorners[3].x, outerCorners[3].y)
                close()
            }
        }

        // دیواره لبه‌تراش گرد (Rounded Bevel) مرواریدی-نقره‌ای برای عمق پف‌دار سه‌بعدی
        val bevelColor = if (isometricMetallicStyle) {
            lerp(Color(0xFF9AA3B0), Color(0xFFE7ECF2), aoShade * 0.78f)
        } else {
            lerp(rimColor, edgeColor, aoShade * 0.72f)
        }
        drawPath(
            path = outerPath,
            color = bevelColor,
            style = Stroke(width = bevelStrokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
        drawPath(path = outerPath, color = bevelColor)

        // سطح براق داخلی وجه با انحنای گوشه‌ها
        val inset = if (isometricMetallicStyle) 0.90f else 0.90f
        val innerCorners = listOf(
            projectVec3(vf.rotCenter - vf.rotU * inset - vf.rotV * inset, center, halfExtent, focalLen),
            projectVec3(vf.rotCenter + vf.rotU * inset - vf.rotV * inset, center, halfExtent, focalLen),
            projectVec3(vf.rotCenter + vf.rotU * inset + vf.rotV * inset, center, halfExtent, focalLen),
            projectVec3(vf.rotCenter - vf.rotU * inset + vf.rotV * inset, center, halfExtent, focalLen)
        )
        val innerPath = if (isometricMetallicStyle) {
            buildRoundedQuadPath(innerCorners, cornerRadiusFraction = 0.30f)
        } else {
            Path().apply {
                moveTo(innerCorners[0].x, innerCorners[0].y)
                lineTo(innerCorners[1].x, innerCorners[1].y)
                lineTo(innerCorners[2].x, innerCorners[2].y)
                lineTo(innerCorners[3].x, innerCorners[3].y)
                close()
            }
        }

        if (isometricMetallicStyle) {
            drawPath(
                path = innerPath,
                brush = Brush.linearGradient(
                    colors = listOf(topLit, baseFace, shadowCorner),
                    start = innerCorners[0],
                    end = innerCorners[2]
                )
            )
        } else {
            drawPath(
                path = innerPath,
                brush = Brush.linearGradient(
                    colors = listOf(topLit, baseFace, shadowCorner),
                    start = innerCorners[0],
                    end = innerCorners[2]
                )
            )
        }

        // نوار ظریف انعکاس نور بالا-چپ روی وجه روبه‌رو
        if (vf.rotNormal.z > 0.18f) {
            drawPath(
                path = innerPath,
                color = Color.White.copy(alpha = (if (isometricMetallicStyle) 0.58f else 0.38f) * diffuse.coerceIn(0.25f, 1f)),
                style = Stroke(width = (halfExtent * if (isometricMetallicStyle) 0.10f else 0.085f).coerceAtLeast(1.0f), join = StrokeJoin.Round)
            )
        }

        // نقاط گود پرسپکتیو‌شده با رندر سبک و پرسرعت (بدون تخصیص شیدر radialGradient برای هر نقطه)
        val minPipNormalZ = if (isometricMetallicStyle) 0.06f else 0.14f
        if (vf.rotNormal.z > minPipNormalZ) {
            val pipColor = if (vf.def.value in crimsonFaces) crimsonPipColor else darkPipColor
            val pipRadiusFactor = if (vf.def.value == 1) {
                if (isometricMetallicStyle) 0.23f else 0.255f
            } else {
                if (isometricMetallicStyle) 0.175f else 0.18f
            }
            val pipOffsets = dieFacePipUvOffsets(vf.def.value)
            val solidPipFill = lerp(pipColor, Color.Black, if (isometricMetallicStyle) 0.28f else 0.18f)

            pipOffsets.forEach { (pu, pv) ->
                val pipCenter3 = vf.rotCenter + vf.rotU * pu + vf.rotV * pv

                // حلقه سایه گودی
                fillProjectedDiscPath(
                    target = scratchCavityPath,
                    center3 = pipCenter3,
                    uAxis = vf.rotU,
                    vAxis = vf.rotV,
                    radius = pipRadiusFactor * 1.15f,
                    screenCenter = center,
                    scale = halfExtent,
                    focal = focalLen
                )
                drawPath(
                    path = scratchCavityPath,
                    color = Color.Black.copy(alpha = (if (isometricMetallicStyle) 0.32f else 0.22f) * vf.rotNormal.z.coerceIn(0.35f, 1f))
                )

                // بدنه اصلی نقطه با رنگ ذغالی براق
                fillProjectedDiscPath(
                    target = scratchPipPath,
                    center3 = pipCenter3,
                    uAxis = vf.rotU,
                    vAxis = vf.rotV,
                    radius = pipRadiusFactor,
                    screenCenter = center,
                    scale = halfExtent,
                    focal = focalLen
                )
                drawPath(path = scratchPipPath, color = solidPipFill)

                // نقطه برق ظریف داخل حفره پایین-راست
                if (vf.rotNormal.z > 0.36f) {
                    val catch3 = pipCenter3 + vf.rotU * (pipRadiusFactor * 0.28f) + vf.rotV * (pipRadiusFactor * 0.28f)
                    val catchPx = projectVec3(catch3, center, halfExtent, focalLen)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f * vf.rotNormal.z),
                        radius = (halfExtent * pipRadiusFactor * 0.22f).coerceAtLeast(0.8f),
                        center = catchPx
                    )
                }
            }
        }
    }
}

private fun buildRoundedQuadPath(
    corners: List<Offset>,
    cornerRadiusFraction: Float = 0.26f
): Path {
    val path = Path()
    val count = corners.size
    if (count < 3) return path
    val f = cornerRadiusFraction.coerceIn(0.05f, 0.45f)
    for (i in 0 until count) {
        val prev = corners[(i - 1 + count) % count]
        val curr = corners[i]
        val next = corners[(i + 1) % count]
        val start = Offset(
            curr.x + (prev.x - curr.x) * f,
            curr.y + (prev.y - curr.y) * f
        )
        val end = Offset(
            curr.x + (next.x - curr.x) * f,
            curr.y + (next.y - curr.y) * f
        )
        if (i == 0) {
            path.moveTo(start.x, start.y)
        } else {
            path.lineTo(start.x, start.y)
        }
        path.quadraticTo(curr.x, curr.y, end.x, end.y)
    }
    path.close()
    return path
}

private fun fillProjectedDiscPath(
    target: Path,
    center3: Vec3,
    uAxis: Vec3,
    vAxis: Vec3,
    radius: Float,
    screenCenter: Offset,
    scale: Float,
    segments: Int = 8,
    focal: Float = 4.6f
) {
    target.reset()
    for (i in 0 until segments) {
        val a = (2.0 * PI * i / segments).toFloat()
        val p3 = center3 + uAxis * (cos(a) * radius) + vAxis * (sin(a) * radius)
        val pt = projectVec3(p3, screenCenter, scale, focal)
        if (i == 0) target.moveTo(pt.x, pt.y) else target.lineTo(pt.x, pt.y)
    }
    target.close()
}

private fun dieFacePipUvOffsets(value: Int): List<Pair<Float, Float>> {
    val d = 0.49f
    return when (value.coerceIn(1, 6)) {
        1 -> listOf(0f to 0f)
        2 -> listOf(-d to -d, d to d)
        3 -> listOf(-d to -d, 0f to 0f, d to d)
        4 -> listOf(-d to -d, d to -d, -d to d, d to d)
        5 -> listOf(-d to -d, d to -d, 0f to 0f, -d to d, d to d)
        else -> listOf(
            -d to -d * 1.05f, d to -d * 1.05f,
            -d to 0f, d to 0f,
            -d to d * 1.05f, d to d * 1.05f
        )
    }
}
