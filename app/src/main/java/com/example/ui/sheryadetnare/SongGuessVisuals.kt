package com.example.ui.sheryadetnare

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.sheryadetnare.audio.SongStructureAnalysis
import com.example.game.sheryadetnare.audio.SongTrackItem
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GamePacingConfig
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ── TV Music Game Show Stage Palette ──────────────────────────────────────────
internal val StageVoid = Color(0xFF0C071E)
internal val StageIndigo = Color(0xFF171347)
internal val StageRoyal = Color(0xFF2E1263)
internal val StageSpotlight = Color(0xFF5B21B6)
internal val StageGlassCard = Color(0xFF1C1140)
internal val StageGlassCardAlt = Color(0xFF261754)

internal val VinylDark = Color(0xFF0D0920)
internal val VinylTurquoise = Color(0xFF22D3EE)
internal val VinylGold = Color(0xFFFFC83D)
internal val VinylGoldDeep = Color(0xFFD9820B)
internal val VinylGoldLight = Color(0xFFFFEB99)
internal val VinylCrimson = Color(0xFFF43F5E)
internal val VinylCrimsonDeep = Color(0xFFBE123C)
internal val VinylEmerald = Color(0xFF10B981)
internal val VinylEmeraldDeep = Color(0xFF047857)
internal val StageMagenta = Color(0xFFEC4899)
internal val StageMagentaDeep = Color(0xFFBE185D)
internal val StageViolet = Color(0xFF8B5CF6)
internal val StageSapphire = Color(0xFF3B82F6)
internal val StageSapphireDeep = Color(0xFF1D4ED8)
internal val StageTextPrimary = Color(0xFFF8FAFC)
internal val StageTextSecondary = Color(0xFFD1D5EE)

private data class ArcadeOptionStyle(
    val topColor: Color,
    val lipColor: Color,
    val letterFa: String,
    val shapeGlyph: String
)

private val ARCADE_OPTION_STYLES = listOf(
    ArcadeOptionStyle(VinylCrimson, VinylCrimsonDeep, "الف", "▲"),
    ArcadeOptionStyle(StageSapphire, StageSapphireDeep, "ب", "◆"),
    ArcadeOptionStyle(Color(0xFFF59E0B), Color(0xFFB45309), "ج", "●"),
    ArcadeOptionStyle(VinylEmerald, VinylEmeraldDeep, "د", "■")
)

/**
 * پس‌زمینه صحنه کنسرت و مسابقه تلویزیونی با نورهای مخروطی بنفش-طلایی و حلقه‌های بوکه درخشان.
 */
@Composable
internal fun StageSpotlightBackdrop(
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animationSpeed = LocalGameAnimationSpeed.current
    val sway: Float
    val shimmer: Float
    if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "stage_lights")
        val animatedSway by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = animationSpeed.scaleDurationMs(if (isPlaying) 3200 else 6500).coerceAtLeast(80),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "spotlight_sway"
        )
        val animatedShimmer by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = animationSpeed.scaleDurationMs(5200).coerceAtLeast(80),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "bokeh_shimmer"
        )
        sway = animatedSway
        shimmer = animatedShimmer
    } else {
        sway = 0f
        shimmer = 0.6f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(StageRoyal, StageIndigo, StageVoid)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Overhead radial concert spotlight halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        StageSpotlight.copy(alpha = if (isPlaying) 0.62f else 0.44f),
                        StageMagenta.copy(alpha = if (isPlaying) 0.16f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.5f + sway * 0.08f), h * 0.12f),
                    radius = w * 0.95f
                ),
                center = Offset(w * (0.5f + sway * 0.08f), h * 0.12f),
                radius = w * 0.95f
            )

            // Diagonal stage light cones
            val leftCone = Path().apply {
                moveTo(w * 0.08f, 0f)
                lineTo(w * 0.22f, 0f)
                lineTo(w * (0.52f + sway * 0.09f), h * 0.65f)
                lineTo(w * (0.20f + sway * 0.09f), h * 0.65f)
                close()
            }
            drawPath(
                path = leftCone,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        VinylTurquoise.copy(alpha = if (isPlaying) 0.16f else 0.08f),
                        Color.Transparent
                    ),
                    endY = h * 0.65f
                )
            )

            val rightCone = Path().apply {
                moveTo(w * 0.78f, 0f)
                lineTo(w * 0.92f, 0f)
                lineTo(w * (0.80f - sway * 0.09f), h * 0.65f)
                lineTo(w * (0.48f - sway * 0.09f), h * 0.65f)
                close()
            }
            drawPath(
                path = rightCone,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        VinylGold.copy(alpha = if (isPlaying) 0.17f else 0.08f),
                        Color.Transparent
                    ),
                    endY = h * 0.65f
                )
            )

            // Soft glowing bokeh rings
            val bokehSpecs = listOf(
                Triple(0.14f, 0.22f, 0.085f) to VinylGold,
                Triple(0.86f, 0.19f, 0.07f) to VinylTurquoise,
                Triple(0.20f, 0.52f, 0.095f) to StageMagenta,
                Triple(0.82f, 0.48f, 0.11f) to StageViolet,
                Triple(0.12f, 0.80f, 0.08f) to VinylTurquoise,
                Triple(0.88f, 0.78f, 0.09f) to VinylGold
            )
            bokehSpecs.forEachIndexed { idx, (pos, color) ->
                val pulse = 0.055f + 0.045f * abs(sin(shimmer + idx * 1.1f))
                val cx = w * pos.first
                val cy = h * (pos.second + 0.01f * sin(shimmer + idx))
                val r = w * pos.third
                drawCircle(
                    color = color.copy(alpha = pulse),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = color.copy(alpha = pulse * 1.35f),
                    radius = r * 1.18f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        content()
    }
}

/**
 * سربرگ طلایی مسابقه‌ای (TV Marquee Banner) با لامپ‌های درخشان دور قاب.
 */
@Composable
internal fun GameShowMarqueeHeader(
    roundNumber: Int,
    totalRounds: Int,
    challengeTitleFa: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animationSpeed = LocalGameAnimationSpeed.current
    val bulbPhase: Float
    if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "marquee")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = animationSpeed.scaleDurationMs(if (isPlaying) 650 else 1400).coerceAtLeast(80),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "marquee_bulbs"
        )
        bulbPhase = animatedPhase
    } else {
        bulbPhase = 0f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SherSalonPalette.WalnutCard.copy(alpha = 0.94f),
        border = BorderStroke(2.dp, synBrassBorderBrush()),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top marquee lights strip
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .padding(horizontal = 10.dp)
            ) {
                val bulbCount = 12
                val step = size.width / (bulbCount - 1).coerceAtLeast(1)
                for (i in 0 until bulbCount) {
                    val lit = ((i + (bulbPhase * 4f).toInt()) % 2) == 0
                    drawCircle(
                        color = if (lit) VinylGoldLight else VinylGoldDeep.copy(alpha = 0.45f),
                        radius = if (lit) 3.2.dp.toPx() else 2.2.dp.toPx(),
                        center = Offset(i * step, size.height / 2f)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = VinylGold,
                    contentColor = StageVoid
                ) {
                    Text(
                        text = "دور ${PersianDigits.format(roundNumber)} از ${PersianDigits.format(totalRounds)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = VinylGoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = challengeTitleFa,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = StageTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * صفحه وینیل چرخان سه‌بعدی بزرگ‌تر با هاله نئونی، سوزن گرامافون متحرک و نشانگر دریافت آهنگ.
 */
@Composable
internal fun SpinningVinylDiscCard(
    track: SongTrackItem,
    isPlaying: Boolean,
    revealAlbumArt: Boolean,
    modifier: Modifier = Modifier,
    isBuffering: Boolean = false,
    discSize: Dp = 176.dp
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animationSpeed = LocalGameAnimationSpeed.current
    val spinAngle: Float
    val glowPulse: Float
    if (animationsEnabled && isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
        val animatedSpin by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = animationSpeed.scaleDurationMs(4200).coerceAtLeast(80),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "vinyl_rotation"
        )
        val animatedGlow by infiniteTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = animationSpeed.scaleDurationMs(900).coerceAtLeast(80),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vinyl_glow"
        )
        spinAngle = animatedSpin
        glowPulse = animatedGlow
    } else {
        spinAngle = 0f
        glowPulse = 0.96f
    }
    val effectiveAngle = if (isPlaying) spinAngle else 0f

    val decodedBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = track.id,
        key2 = track.artworkBytes
    ) {
        val bytes = track.artworkBytes
        value = if (bytes != null && bytes.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                decodeSampledArtwork(bytes, maxDimPx = 512)
            }
        } else {
            null
        }
    }

    Box(
        modifier = modifier.size(discSize),
        contentAlignment = Alignment.Center
    ) {
        // Multi-layered neon concert halo
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = if (isPlaying) glowPulse else 0.96f
                    scaleX = s
                    scaleY = s
                }
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isPlaying) StageMagenta else StageViolet).copy(alpha = if (isPlaying) 0.42f else 0.24f),
                        (if (isPlaying) VinylTurquoise else VinylGold).copy(alpha = if (isPlaying) 0.24f else 0.12f),
                        Color.Transparent
                    )
                ),
                radius = size.minDimension * 0.5f
            )
            // Outer neon rim ring
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(VinylTurquoise, StageMagenta, VinylGold, VinylTurquoise)
                ),
                radius = size.minDimension * 0.455f,
                style = Stroke(width = 3.dp.toPx()),
                alpha = if (isPlaying) 0.9f else 0.45f
            )
        }

        // Rotating 3D glossy vinyl disc
        Box(
            modifier = Modifier
                .size(discSize * 0.87f)
                .graphicsLayer {
                    rotationZ = effectiveAngle
                    shadowElevation = if (isPlaying) 24f else 12f
                    shape = CircleShape
                    clip = true
                }
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF211B36), VinylDark, Color(0xFF060410))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f
                        val grooveFractions = listOf(0.94f, 0.88f, 0.82f, 0.76f, 0.70f, 0.64f, 0.58f, 0.52f)
                        val sheenBrush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent,
                                StageMagenta.copy(alpha = 0.14f),
                                VinylTurquoise.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center
                        )
                        val grooveStroke = Stroke(width = 1.5f)
                        onDrawBehind {
                            for (rFraction in grooveFractions) {
                                drawCircle(
                                    color = Color.White.copy(
                                        alpha = if (rFraction == 0.76f || rFraction == 0.64f) 0.16f else 0.07f
                                    ),
                                    radius = maxR * rFraction,
                                    center = center,
                                    style = grooveStroke
                                )
                            }
                            drawArc(
                                brush = sheenBrush,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = true
                            )
                        }
                    }
            )

            // Center album art / vibrant game-show label
            Box(
                modifier = Modifier
                    .size(discSize * 0.40f)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(StageMagenta, VinylGold, VinylTurquoise)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                val albumBitmap = decodedBitmap
                if (revealAlbumArt && albumBitmap != null) {
                    Image(
                        bitmap = albumBitmap,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(discSize * 0.19f)
                    )
                }
                // Spindle hole with gold ring
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(VinylGold)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(VinylDark)
                )
            }
        }

        // Subtle turntable tonearm hint
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.89f, size.height * 0.14f)
            val tip = if (isPlaying) {
                Offset(size.width * 0.72f, size.height * 0.56f)
            } else {
                Offset(size.width * 0.90f, size.height * 0.52f)
            }
            drawLine(
                color = VinylGoldLight.copy(alpha = 0.85f),
                start = pivot,
                end = tip,
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = VinylGold,
                radius = 7.dp.toPx(),
                center = pivot
            )
            drawCircle(
                color = VinylDark,
                radius = 3.dp.toPx(),
                center = pivot
            )
        }

        // Loading / buffering overlay badge
        if (isBuffering) {
            Box(
                modifier = Modifier
                    .size(discSize * 0.44f)
                    .clip(CircleShape)
                    .background(StageVoid.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = VinylGold,
                    trackColor = VinylTurquoise.copy(alpha = 0.25f),
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
    }
}

/**
 * اکولایزر نئونی ۲۰ میله‌ای متحرک که زیر صفحه وینیل همگام با پخش آهنگ می‌رقصد.
 */
@Composable
internal fun NeonEqualizerVisualizer(
    isPlaying: Boolean,
    waveformPeaks: List<Float>,
    modifier: Modifier = Modifier,
    barCount: Int = 20
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animationSpeed = LocalGameAnimationSpeed.current
    val phaseState = if (animationsEnabled && isPlaying) {
        val transition = rememberInfiniteTransition(label = "neon_eq")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = animationSpeed.scaleDurationMs(820).coerceAtLeast(80),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "neon_eq_phase"
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .drawWithCache {
                val barGradient = Brush.horizontalGradient(
                    colors = listOf(VinylTurquoise, SherSalonPalette.BrassMid, StageMagenta, VinylGold)
                )
                onDrawBehind {
                    val step = size.width / barCount
                    val barWidth = (step * 0.56f).coerceAtLeast(3.dp.toPx())
                    val centerY = size.height / 2f
                    val phase = phaseState?.value ?: 0f

                    for (i in 0 until barCount) {
                        val peakIdx = ((i.toFloat() / barCount) * waveformPeaks.size.coerceAtLeast(1))
                            .toInt()
                            .coerceIn(0, (waveformPeaks.size - 1).coerceAtLeast(0))
                        val basePeak = waveformPeaks.getOrNull(peakIdx) ?: 0.45f
                        val hFrac = if (isPlaying) {
                            (0.28f + basePeak * 0.48f + 0.34f * abs(sin(phase * 1.4f + i * 0.75f))).coerceIn(0.18f, 1f)
                        } else {
                            (0.14f + 0.14f * abs(cos(i * 0.65f))).coerceIn(0.12f, 0.34f)
                        }
                        val barH = size.height * hFrac
                        val x = i * step + (step - barWidth) / 2f
                        drawRoundRect(
                            brush = barGradient,
                            topLeft = Offset(x, centerY - barH / 2f),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                            alpha = if (isPlaying) 0.96f else 0.45f
                        )
                    }
                }
            }
    )
}

/**
 * حلقه شمارش معکوس دراماتیک تا لحظه توقف هوشمند (Cutoff).
 */
@Composable
internal fun CutoffCountdownRing(
    remainingToCutoffMs: Long,
    clipDurationMs: Long,
    isPlaying: Boolean,
    isPausedAtCutoff: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 70.dp
) {
    val safeTotal = clipDurationMs.coerceAtLeast(1_000L)
    val fraction = (remainingToCutoffMs.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val remainingSec = ((remainingToCutoffMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val ringColor = when {
        isPausedAtCutoff -> VinylGold
        remainingSec <= 3 && isPlaying -> VinylCrimson
        else -> VinylTurquoise
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.5.dp.toPx()
            drawCircle(
                color = StageVoid.copy(alpha = 0.6f),
                radius = (this.size.minDimension - strokePx) / 2f
            )
            drawArc(
                color = ringColor.copy(alpha = 0.25f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = if (isPausedAtCutoff) 360f else 360f * fraction,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isPausedAtCutoff) "توقف!" else PersianDigits.format(remainingSec),
                style = if (isPausedAtCutoff) {
                    MaterialTheme.typography.labelSmall
                } else {
                    MaterialTheme.typography.titleLarge
                },
                fontWeight = FontWeight.ExtraBold,
                color = ringColor
            )
            if (!isPausedAtCutoff) {
                Text(
                    text = "ثانیه",
                    style = MaterialTheme.typography.labelSmall,
                    color = StageTextSecondary
                )
            }
        }
    }
}

/**
 * دکمه‌های پخش درخشان سبک آرکید با نشانگر در حال دریافت (`isBuffering`).
 */
@Composable
internal fun PlaybackControlChipRow(
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    onPlayPause: () -> Unit,
    onReplayClip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Bold glowing Play / Pause arcade disc button with 3D bottom lip
        Box(
            modifier = Modifier
                .size(64.dp)
                .testTag("song_play_pause_button")
                .clip(CircleShape)
                .background(if (isPlaying) StageMagentaDeep else Color(0xFF0E7490))
                .clickable(enabled = true, onClick = onPlayPause),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .offset(y = (-2).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = if (isPlaying) {
                                listOf(Color(0xFFF472B6), StageMagenta)
                            } else {
                                listOf(Color(0xFF67E8F9), VinylTurquoise)
                            }
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "توقف" else "پخش",
                        tint = if (isPlaying) Color.White else StageVoid,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        Surface(
            onClick = onReplayClip,
            shape = RoundedCornerShape(16.dp),
            color = StageGlassCardAlt.copy(alpha = 0.94f),
            border = BorderStroke(1.5.dp, VinylGold.copy(alpha = 0.72f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("song_replay_clip_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Replay,
                    contentDescription = null,
                    tint = VinylGoldLight,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "پخش مجدد",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = StageTextPrimary
                )
            }
        }
    }
}

/**
 * ۴ دکمه درشت و براق سه‌بعدی آرکید (الهام از Kahoot و SongPop) با نشان حرف/شکل (`الف`، `ب`، `ج`، `د`)،
 * افکت فشردگی سه‌بعدی و انیمیشن جشن سبز / لرزش قرمز هنگام آشکارسازی جواب.
 */
@Composable
internal fun ArcadeAnswerOptionList(
    options: List<String>,
    correctOptionIndex: Int,
    selectedOptionIndex: Int?,
    isRevealed: Boolean,
    onSelectOption: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val style = ARCADE_OPTION_STYLES[idx % ARCADE_OPTION_STYLES.size]
            val isSelected = selectedOptionIndex == idx
            val isCorrect = idx == correctOptionIndex

            val resolvedTop = when {
                !isRevealed -> style.topColor
                isCorrect -> VinylEmerald
                isSelected -> VinylCrimson
                else -> Color(0xFF312652)
            }
            val resolvedLip = when {
                !isRevealed -> style.lipColor
                isCorrect -> VinylEmeraldDeep
                isSelected -> VinylCrimsonDeep
                else -> Color(0xFF1C1436)
            }
            val resolvedAlpha = if (isRevealed && !isCorrect && !isSelected) 0.58f else 1f

            val shakeOffset = remember(isRevealed, isSelected) { Animatable(0f) }
            LaunchedEffect(isRevealed, isSelected, isCorrect) {
                if (isRevealed && isSelected && !isCorrect) {
                    repeat(3) {
                        shakeOffset.animateTo(12f, tween(45))
                        shakeOffset.animateTo(-12f, tween(45))
                    }
                    shakeOffset.animateTo(0f, tween(60))
                }
            }

            ArcadeChoiceTile(
                text = label,
                badgeLetter = style.letterFa,
                badgeShape = style.shapeGlyph,
                topColor = resolvedTop,
                lipColor = resolvedLip,
                enabled = !isRevealed,
                trailingStatus = when {
                    isRevealed && isCorrect -> true
                    isRevealed && isSelected && !isCorrect -> false
                    else -> null
                },
                alpha = resolvedAlpha,
                onClick = { onSelectOption(idx) },
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = shakeOffset.value }
                    .testTag("song_option_$idx")
            )
        }
    }
}

@Composable
private fun ArcadeChoiceTile(
    text: String,
    badgeLetter: String,
    badgeShape: String,
    topColor: Color,
    lipColor: Color,
    enabled: Boolean,
    trailingStatus: Boolean?,
    alpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lipDepth = 5.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) lipDepth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 55),
        label = "arcade_tile_press"
    )
    val highlightTop = remember(topColor) {
        Color(
            red = (topColor.red + (1f - topColor.red) * 0.25f).coerceIn(0f, 1f),
            green = (topColor.green + (1f - topColor.green) * 0.25f).coerceIn(0f, 1f),
            blue = (topColor.blue + (1f - topColor.blue) * 0.25f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .height(56.dp + lipDepth)
            .graphicsLayer { this.alpha = alpha }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // Bottom 3D lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .align(Alignment.BottomCenter)
                .background(lipColor, shape)
        )
        // Top glossy face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .offset(y = pressOffset)
                .background(
                    Brush.verticalGradient(listOf(highlightTop, topColor)),
                    shape
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            // Gloss rim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                        ),
                        RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Distinct shape + Persian letter badge
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = StageVoid.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = badgeShape,
                            fontSize = 11.sp,
                            color = Color.White
                        )
                        Text(
                            text = badgeLetter,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (trailingStatus != null) {
                    Icon(
                        imageVector = if (trailingStatus) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * کشوی جمع‌شونده تنظیم دستی میزبان (`-۲ ثانیه / +۲ ثانیه` + نمودار موج ۴۸ میله‌ای).
 * به‌صورت پیش‌فرض بسته است تا صحنه بازی خلوت، جذاب و سرگرم‌کننده بماند.
 */
@Composable
internal fun CollapsibleHostTrimDrawer(
    expanded: Boolean,
    onToggle: () -> Unit,
    analysis: SongStructureAnalysis,
    currentPositionMs: Long,
    clipStartMs: Long,
    cutoffMs: Long,
    isPlaying: Boolean,
    onNudgeCutoffMs: (Long) -> Unit,
    onSetCutoffFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(999.dp),
            color = SherSalonPalette.WalnutCard.copy(alpha = 0.92f),
            border = BorderStroke(
                1.dp,
                if (expanded) SherSalonPalette.BrassBright else SherSalonPalette.BrassMid.copy(alpha = 0.48f)
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("song_host_trim_toggle")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = if (expanded) VinylGoldLight else StageTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "تنظیم دستی میزبان",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (expanded) VinylGoldLight else StageTextSecondary
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = if (expanded) VinylGoldLight else StageTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            InteractiveWaveformTrimBar(
                analysis = analysis,
                currentPositionMs = currentPositionMs,
                clipStartMs = clipStartMs,
                cutoffMs = cutoffMs,
                isPlaying = isPlaying,
                onNudgeCutoffMs = onNudgeCutoffMs,
                onSetCutoffFraction = onSetCutoffFraction
            )
        }
    }
}

/**
 * نمودار موج ۴۸ میله‌ای تعاملی با نشانگر نقطه توقف هوشمند، کنترل دی‌جی (`-۲ ثانیه` / `+۲ ثانیه`).
 */
@Composable
internal fun InteractiveWaveformTrimBar(
    analysis: SongStructureAnalysis,
    currentPositionMs: Long,
    clipStartMs: Long,
    cutoffMs: Long,
    isPlaying: Boolean,
    onNudgeCutoffMs: (Long) -> Unit,
    onSetCutoffFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = max(1_000L, analysis.durationMs)
    val startFraction = (clipStartMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    val cutoffFraction = (cutoffMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    val progressFraction = (currentPositionMs.toFloat() / safeDuration).coerceIn(0f, 1f)

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animationSpeed = LocalGameAnimationSpeed.current
    val eqPhase: Float
    if (animationsEnabled && isPlaying) {
        val waveTransition = rememberInfiniteTransition(label = "eq_pulse")
        val animatedEqPhase by waveTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = animationSpeed.scaleDurationMs(1100).coerceAtLeast(80),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "eq_phase"
        )
        eqPhase = animatedEqPhase
    } else {
        eqPhase = 0f
    }

    val peaks = remember(analysis.waveformPeaks) {
        if (analysis.waveformPeaks.size == SongStructureAnalysis.WAVEFORM_BAR_COUNT) {
            analysis.waveformPeaks
        } else {
            SongStructureAnalysis.fallback(safeDuration).waveformPeaks
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SherSalonPalette.WalnutCard.copy(alpha = 0.94f),
        border = BorderStroke(1.25.dp, SherSalonPalette.BrassMid.copy(alpha = 0.72f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (analysis.usedLrcTiming) Icons.Filled.Lyrics else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (analysis.usedLrcTiming) VinylEmerald else VinylGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (analysis.usedLrcTiming) {
                            "نقطه توقف هوشمند (LRC)"
                        } else {
                            "نقطه توقف هوشمند (تحلیل صوتی)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = StageTextPrimary
                    )
                }
                Text(
                    text = "${formatTimeMsFa(clipStartMs)} تا ${formatTimeMsFa(cutoffMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = VinylTurquoise
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StageVoid.copy(alpha = 0.92f))
                    .pointerInput(safeDuration) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.96f)
                            onSetCutoffFraction(frac)
                        }
                    }
                    .pointerInput(safeDuration) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.96f)
                            onSetCutoffFraction(frac)
                        }
                    }
                    .testTag("song_waveform_trim_bar")
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    val count = peaks.size
                    val barStep = size.width / count
                    val barWidth = (barStep * 0.62f).coerceAtLeast(2f)
                    val centerY = size.height / 2f

                    drawRect(
                        color = VinylTurquoise.copy(alpha = 0.22f),
                        topLeft = Offset(startFraction * size.width, 0f),
                        size = Size(
                            width = ((cutoffFraction - startFraction).coerceAtLeast(0.01f)) * size.width,
                            height = size.height
                        )
                    )

                    for (i in 0 until count) {
                        val barFrac = i.toFloat() / (count - 1).coerceAtLeast(1)
                        val basePeak = peaks[i]
                        val animatedBoost = if (isPlaying && barFrac in startFraction..cutoffFraction) {
                            0.78f + 0.30f * abs(sin(eqPhase + i * 0.55f))
                        } else {
                            1f
                        }
                        val barH = (basePeak * animatedBoost * size.height * 0.88f)
                            .coerceIn(6f, size.height)
                        val x = i * barStep + (barStep - barWidth) / 2f
                        val color = when {
                            barFrac <= progressFraction && barFrac >= startFraction -> VinylGoldLight
                            barFrac in startFraction..cutoffFraction -> VinylTurquoise
                            else -> Color.White.copy(alpha = 0.24f)
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, centerY - barH / 2f),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }

                    val cutoffX = cutoffFraction * size.width
                    drawLine(
                        color = VinylCrimson,
                        start = Offset(cutoffX, 0f),
                        end = Offset(cutoffX, size.height),
                        strokeWidth = 3.dp.toPx()
                    )
                    drawCircle(
                        color = VinylCrimson,
                        radius = 5.dp.toPx(),
                        center = Offset(cutoffX, 5.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onNudgeCutoffMs(-2_000L) },
                    shape = RoundedCornerShape(10.dp),
                    color = StageGlassCardAlt,
                    border = BorderStroke(1.dp, VinylTurquoise.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("song_cutoff_nudge_minus")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "-۲ ثانیه",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = StageTextPrimary
                        )
                    }
                }
                Text(
                    text = "جابه‌جایی توقف",
                    style = MaterialTheme.typography.labelSmall,
                    color = StageTextSecondary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    onClick = { onNudgeCutoffMs(2_000L) },
                    shape = RoundedCornerShape(10.dp),
                    color = StageGlassCardAlt,
                    border = BorderStroke(1.dp, VinylGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("song_cutoff_nudge_plus")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+۲ ثانیه",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = StageTextPrimary
                        )
                    }
                }
            }
        }
    }
}

/**
 * نشان امتیاز بازیکن با تاج طلایی برای صدرنشین جدول و هاله نور برای بازیکن فعال.
 */
@Composable
internal fun GameShowScoreRibbon(
    displayName: String,
    score: Int,
    streak: Int,
    isActive: Boolean,
    isLeader: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) StageGlassCardAlt else StageGlassCard.copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = when {
                isActive -> VinylGold
                isLeader -> VinylGold.copy(alpha = 0.6f)
                else -> Color.White.copy(alpha = 0.16f)
            }
        ),
        shadowElevation = if (isActive) 8.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isLeader) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "صدرنشین",
                    tint = VinylGold,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = StageTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${PersianDigits.format(score)} امتیاز",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) VinylGoldLight else VinylTurquoise
                    )
                    if (streak >= 2) {
                        Text(
                            text = "🔥${PersianDigits.format(streak)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VinylGoldLight
                        )
                    }
                }
            }
        }
    }
}

/**
 * کارت پاسخ با انیمیشن چرخش سه‌بعدی `Card3DFlip` برای نمایش نام خواننده، عنوان آهنگ و خط شعر `.lrc`.
 */
@Composable
internal fun SongAnswerRevealFlipCard(
    isRevealed: Boolean,
    track: SongTrackItem,
    promptLineFa: String,
    revealLyricLine: String?,
    modifier: Modifier = Modifier
) {
    Card3DFlip(
        isFaceUp = isRevealed,
        modifier = modifier.fillMaxWidth(),
        backContent = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = StageGlassCard.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, VinylTurquoise.copy(alpha = 0.55f)),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = promptLineFa,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = StageTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "خوب گوش کن! جواب روی کارت پنهان است 🎵",
                        style = MaterialTheme.typography.labelSmall,
                        color = StageTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        frontContent = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = StageGlassCardAlt,
                border = BorderStroke(2.5.dp, VinylGold),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(StageRoyal, StageGlassCard)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = VinylGoldLight,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "خواننده: ${track.artist}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = StageTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (!revealLyricLine.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StageVoid.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, VinylTurquoise.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "«$revealLyricLine»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = VinylTurquoise,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    )
}

internal fun decodeSampledArtwork(bytes: ByteArray, maxDimPx: Int = 512): ImageBitmap? {
    if (bytes.isEmpty()) return null
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        val outW = boundsOpts.outWidth
        val outH = boundsOpts.outHeight
        if (outW <= 0 || outH <= 0) return null
        var sampleSize = 1
        while ((outW / sampleSize) > maxDimPx || (outH / sampleSize) > maxDimPx) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

internal fun formatTimeMsFa(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1_000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    val mm = min.toString().padStart(2, '0')
    val ss = sec.toString().padStart(2, '0')
    return PersianDigits.toPersianDigits("$mm:$ss")
}
