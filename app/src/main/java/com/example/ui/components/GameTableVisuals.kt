package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.TableThemeOverride
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GamePacingConfig
import kotlinx.coroutines.delay

/**
 * Reusable table atmospheres for JamBazi tabletop and social-deduction games.
 * Drawn procedurally with multi-stop gradients so no extra raster assets are required.
 */
enum class GameTableAtmosphere(
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val spotlightColor: Color,
    val rimColor: Color,
) {
    NOCTURNAL_MAFIA(
        topColor = Color(0xFF0A0D18),
        midColor = Color(0xFF13182B),
        bottomColor = Color(0xFF080A12),
        spotlightColor = Color(0x3D6E233A),
        rimColor = Color(0x28D4A657),
    ),
    DAYLIGHT_COUNCIL(
        topColor = Color(0xFF2B2219),
        midColor = Color(0xFF3E2F21),
        bottomColor = Color(0xFF1D1712),
        spotlightColor = Color(0x47E6A853),
        rimColor = Color(0x33F2CB8B),
    ),
    EMERALD_FELT(
        topColor = Color(0xFF0E2920),
        midColor = Color(0xFF144233),
        bottomColor = Color(0xFF091B15),
        spotlightColor = Color(0x3838B085),
        rimColor = Color(0x33D8B46C),
    ),
    ROYAL_BURGUNDY(
        topColor = Color(0xFF210D16),
        midColor = Color(0xFF3B1526),
        bottomColor = Color(0xFF16080E),
        spotlightColor = Color(0x3DC74667),
        rimColor = Color(0x33E3BE7A),
    ),
    MIDNIGHT_TABLE(
        topColor = Color(0xFF0E1322),
        midColor = Color(0xFF1A2540),
        bottomColor = Color(0xFF090C16),
        spotlightColor = Color(0x384B7BE5),
        rimColor = Color(0x2E8EB2FF),
    ),
    VICTORY_GOLD(
        topColor = Color(0xFF1F170B),
        midColor = Color(0xFF342410),
        bottomColor = Color(0xFF130E06),
        spotlightColor = Color(0x52F0B849),
        rimColor = Color(0x47FFD97D),
    ),
}

/**
 * Live visual table customization preferences provided at the app root.
 * Safe defaults preserve per-game artwork and test snapshots when mounted standalone.
 */
data class JamBaziTableVisualPrefs(
    val tableThemeOverride: TableThemeOverride = TableThemeOverride.AUTO,
    val cardBackTheme: GlobalCardBackTheme = GlobalCardBackTheme.CLASSIC_PERSIAN,
    val largeCardMode: Boolean = false
)

val LocalJamBaziTableVisualPrefs = compositionLocalOf { JamBaziTableVisualPrefs() }

/**
 * Resolves a user's table theme override while always preserving celebratory
 * [GameTableAtmosphere.VICTORY_GOLD] on results screens.
 */
fun TableThemeOverride.resolve(default: GameTableAtmosphere): GameTableAtmosphere {
    if (default == GameTableAtmosphere.VICTORY_GOLD) return default
    return when (this) {
        TableThemeOverride.AUTO -> default
        TableThemeOverride.EMERALD_FELT -> GameTableAtmosphere.EMERALD_FELT
        TableThemeOverride.ROYAL_BURGUNDY -> GameTableAtmosphere.ROYAL_BURGUNDY
        TableThemeOverride.MIDNIGHT_TABLE -> GameTableAtmosphere.MIDNIGHT_TABLE
        TableThemeOverride.NOCTURNAL_DARK -> GameTableAtmosphere.NOCTURNAL_MAFIA
    }
}

/**
 * Full-screen atmospheric tabletop backdrop with subtle vignette and recessed table rim.
 */
@Composable
fun GameAtmosphericBackdrop(
    atmosphere: GameTableAtmosphere,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val effectiveAtmosphere = LocalJamBaziTableVisualPrefs.current.tableThemeOverride.resolve(atmosphere)
    val topColor by animateColorAsState(
        targetValue = effectiveAtmosphere.topColor,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "backdrop_top",
    )
    val midColor by animateColorAsState(
        targetValue = effectiveAtmosphere.midColor,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "backdrop_mid",
    )
    val bottomColor by animateColorAsState(
        targetValue = effectiveAtmosphere.bottomColor,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "backdrop_bottom",
    )
    val spotlightColor by animateColorAsState(
        targetValue = effectiveAtmosphere.spotlightColor,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "backdrop_spotlight",
    )
    val rimColor by animateColorAsState(
        targetValue = effectiveAtmosphere.rimColor,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "backdrop_rim",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topColor, midColor, bottomColor),
                    ),
                )
                val topCenter = Offset(x = size.width * 0.5f, y = size.height * 0.16f)
                val spotRadius = maxOf(size.width, size.height) * 0.68f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(spotlightColor, Color.Transparent),
                        center = topCenter,
                        radius = spotRadius,
                    ),
                    radius = spotRadius,
                    center = topCenter,
                )
                // Soft edge vignette to keep focus on the active play table.
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x66000000)),
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = maxOf(size.width, size.height) * 0.85f,
                    ),
                )
                // Subtle recessed tabletop border rim.
                val inset = 12.dp.toPx()
                val corner = 26.dp.toPx()
                drawRoundRect(
                    color = rimColor,
                    topLeft = Offset(inset, inset),
                    size = Size(
                        width = (size.width - inset * 2f).coerceAtLeast(0f),
                        height = (size.height - inset * 2f).coerceAtLeast(0f),
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 1.dp.toPx()),
                )
            },
        content = content,
    )
}

/**
 * Compact countdown pill with an animated progress bar that shifts calmly toward amber/crimson.
 */
@Composable
fun GamePhaseTimerPill(
    remainingMs: Long?,
    totalDurationSec: Int,
    labelFa: String,
    modifier: Modifier = Modifier,
) {
    val safeTotalMs = (totalDurationSec.coerceAtLeast(1) * 1000L)
    val clampedRemainingMs = remainingMs?.coerceAtLeast(0L)
    val remainingSec = clampedRemainingMs?.let { ((it + 999L) / 1000L).toInt() }
    val rawFraction = if (clampedRemainingMs != null) {
        (clampedRemainingMs.toFloat() / safeTotalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val progress by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = 280),
        label = "phase_timer_progress",
    )

    val targetAccent = when {
        remainingSec == null -> MaterialTheme.colorScheme.secondary
        remainingSec <= 7 -> Color(0xFFE05263)
        remainingSec <= 15 -> Color(0xFFF0A83C)
        else -> Color(0xFF56C29B)
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 320),
        label = "phase_timer_accent",
    )

    val formattedTime = if (remainingSec != null) {
        val mins = remainingSec / 60
        val secs = remainingSec % 60
        if (mins > 0) {
            "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
        } else {
            "$secs ثانیه"
        }
    } else {
        "$totalDurationSec ثانیه"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "$labelFa: $formattedTime"
            },
        shape = RoundedCornerShape(18.dp),
        color = Color(0xCC121622),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = labelFa,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFF4EFE6),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color(0x33FFFFFF)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
    }
}

/**
 * High-contrast cinematic banner for pivotal game events (morning report, round twist, penalty).
 */
@Composable
fun GameMomentBanner(
    titleFa: String,
    subtitleFa: String?,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xE0141926),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.18f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.22f))
                    .border(1.dp, accentColor.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = titleFa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF9F4EC),
                )
                if (!subtitleFa.isNullOrBlank()) {
                    Text(
                        text = subtitleFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD9D0C1),
                    )
                }
            }
        }
    }
}

/**
 * Privacy-first secret card that masks sensitive info until held or toggled via accessible button.
 */
@Composable
fun HoldToRevealSecretCard(
    hiddenTitleFa: String,
    hiddenHintFa: String = "برای دیدن نقش، لمس کنید و نگه دارید",
    accentColor: Color,
    modifier: Modifier = Modifier,
    toggleButtonTag: String = "secret_card_toggle_button",
    cardTag: String = "secret_card_surface",
    initialRevealed: Boolean = false,
    useWaxSealBack: Boolean = false,
    flipDurationMs: Int = 650,
    onRevealStateChanged: ((Boolean) -> Unit)? = null,
    revealedContent: @Composable ColumnScope.() -> Unit,
) {
    var isHolding by remember { mutableStateOf(false) }
    var isPinnedRevealed by remember { mutableStateOf(initialRevealed) }
    val isRevealed = isHolding || isPinnedRevealed

    val borderColor by animateColorAsState(
        targetValue = if (isRevealed) accentColor else Color(0x88D4A657),
        animationSpec = tween(durationMillis = 220),
        label = "secret_card_border",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val touchModifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 192.dp)
            .testTag(cardTag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        onRevealStateChanged?.invoke(true)
                        tryAwaitRelease()
                        isHolding = false
                        if (!isPinnedRevealed) {
                            onRevealStateChanged?.invoke(false)
                        }
                    },
                )
            }

        val backFace: @Composable () -> Unit = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 192.dp),
                shape = RoundedCornerShape(26.dp),
                color = Color(0xEB101420),
                border = BorderStroke(1.6.dp, if (useWaxSealBack) Color(0xB3D4A657) else borderColor),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 192.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = if (useWaxSealBack) {
                                    listOf(Color(0xFF211728), Color(0xFF121526), Color(0xFF0A0C16))
                                } else {
                                    listOf(Color(0xFF1A2033), Color(0xFF0E121E))
                                },
                            ),
                        )
                        .padding(22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (useWaxSealBack) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val inset = 8.dp.toPx()
                            drawRoundRect(
                                color = Color(0x55D4A657),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (useWaxSealBack) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_noir_sealed_envelope),
                                contentDescription = "کارت محرمانه پنهان است",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(116.dp),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color(0x38D4A657), Color(0x1FD4A657))
                                        )
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        color = Color(0xB8E5C07B),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "کارت محرمانه پنهان است",
                                    tint = Color(0xFFF0CB7E),
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        Text(
                            text = hiddenTitleFa,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF7F1E6),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = hiddenHintFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC9C0B1),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        val frontFace: @Composable () -> Unit = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 192.dp),
                shape = RoundedCornerShape(26.dp),
                color = Color(0xF2171D2E),
                border = BorderStroke(1.8.dp, borderColor),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.24f),
                                    Color(0x00000000),
                                ),
                            ),
                        )
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = revealedContent,
                )
            }
        }

        val animationsEnabled = LocalTabletopAnimationsEnabled.current
        val effectiveFlipMs = if (GamePacingConfig.instantForTests || !animationsEnabled) 0 else flipDurationMs
        if (useWaxSealBack) {
            Card3DFlip(
                isFaceUp = isRevealed,
                flipDurationMs = effectiveFlipMs,
                modifier = touchModifier,
                backContent = { backFace() },
                frontContent = { frontFace() },
            )
        } else {
            Surface(
                modifier = touchModifier,
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
            ) {
                AnimatedContent(
                    targetState = isRevealed,
                    transitionSpec = {
                        (fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                            .togetherWith(fadeOut(tween(150)))
                    },
                    label = "secret_card_content",
                ) { revealed ->
                    if (!revealed) backFace() else frontFace()
                }
            }
        }

        // Accessible tap toggle for screen-reader users and one-handed play.
        TextButton(
            onClick = {
                isPinnedRevealed = !isPinnedRevealed
                onRevealStateChanged?.invoke(isPinnedRevealed)
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(toggleButtonTag),
        ) {
            Icon(
                imageVector = if (isPinnedRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = null,
                tint = Color(0xFFF0CB7E),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isPinnedRevealed) "پنهان کردن نقش" else "نمایش / مخفی کردن نقش",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFF0CB7E),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Celebratory header card for end-of-match results screens.
 */
@Composable
fun MatchVictoryHeader(
    titleFa: String,
    subtitleFa: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xEB1A1610),
        border = BorderStroke(1.6.dp, accentColor.copy(alpha = 0.72f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.28f),
                            Color(0x00000000),
                        ),
                    ),
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.24f))
                    .border(1.5.dp, accentColor.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = titleFa,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFFF7E8),
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitleFa,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE3D5BC),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Translucent atmospheric tabletop overlay designed to layer over existing
 * [GameBackdropScaffold] artwork or user-selected felt/carpet presets.
 */
@Composable
fun GameAtmosphereOverlay(
    atmosphere: GameTableAtmosphere,
    modifier: Modifier = Modifier,
    overlayAlpha: Float = 0.42f,
    spotlightOverride: Color? = null,
) {
    val tablePrefs = LocalJamBaziTableVisualPrefs.current
    val effectiveAtmosphere = tablePrefs.tableThemeOverride.resolve(atmosphere)
    val isOverridden = effectiveAtmosphere != atmosphere
    val alphaClamped = (if (isOverridden) maxOf(overlayAlpha, 0.72f) else overlayAlpha).coerceIn(0f, 1f)
    val topColor by animateColorAsState(
        targetValue = effectiveAtmosphere.topColor.copy(alpha = alphaClamped * 0.85f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "overlay_top",
    )
    val midColor by animateColorAsState(
        targetValue = effectiveAtmosphere.midColor.copy(alpha = alphaClamped * 0.55f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "overlay_mid",
    )
    val bottomColor by animateColorAsState(
        targetValue = effectiveAtmosphere.bottomColor.copy(alpha = alphaClamped * 0.90f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "overlay_bottom",
    )
    val spotlightColor by animateColorAsState(
        targetValue = (spotlightOverride?.copy(alpha = 0.24f) ?: effectiveAtmosphere.spotlightColor),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "overlay_spotlight",
    )
    val rimColor by animateColorAsState(
        targetValue = effectiveAtmosphere.rimColor.copy(alpha = (effectiveAtmosphere.rimColor.alpha * 1.15f).coerceAtMost(0.55f)),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "overlay_rim",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topColor, midColor, bottomColor),
                    ),
                )
                val center = Offset(x = size.width * 0.5f, y = size.height * 0.42f)
                val spotRadius = maxOf(size.width, size.height) * 0.56f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(spotlightColor, Color.Transparent),
                        center = center,
                        radius = spotRadius,
                    ),
                    radius = spotRadius,
                    center = center,
                )
                val inset = 8.dp.toPx()
                val corner = 20.dp.toPx()
                drawRoundRect(
                    color = rimColor,
                    topLeft = Offset(inset, inset),
                    size = Size(
                        width = (size.width - inset * 2f).coerceAtLeast(0f),
                        height = (size.height - inset * 2f).coerceAtLeast(0f),
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 1.dp.toPx()),
                )
            },
    )
}

/**
 * Compact countdown pill for tight card-table HUD headers (360dp-safe)
 * sharing the emerald -> amber -> crimson urgency palette of [GamePhaseTimerPill].
 */
@Composable
fun CompactGamePhaseTimerPill(
    remainingMs: Long,
    modifier: Modifier = Modifier,
    urgentThresholdSec: Int = 4,
    warningThresholdSec: Int = 10,
    unitSuffix: String = "ث",
    testTag: String? = null,
) {
    val remainingSec = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L).toInt()
    val targetAccent = when {
        remainingSec <= urgentThresholdSec -> Color(0xFFE05263)
        remainingSec <= warningThresholdSec -> Color(0xFFF0A83C)
        else -> Color(0xFF56C29B)
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 260),
        label = "compact_timer_accent",
    )
    val baseModifier = modifier
        .let { if (testTag != null) it.testTag(testTag) else it }
        .semantics(mergeDescendants = true) {
            contentDescription = "$remainingSec $unitSuffix"
        }

    Surface(
        modifier = baseModifier,
        shape = RoundedCornerShape(9.dp),
        color = Color(0xDE0E1422),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.72f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = "$remainingSec $unitSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

/**
 * Subtle tactile upward lift for playable or selected cards during active turns.
 * Uses only finite [animateDpAsState] transitions for Robolectric determinism.
 */
@Composable
fun Modifier.playableCardLift(
    isPlayable: Boolean,
    isSelected: Boolean = false,
    playableLift: Dp = 5.dp,
    selectedLift: Dp = 10.dp,
): Modifier {
    val targetY = when {
        isSelected -> -selectedLift
        isPlayable -> -playableLift
        else -> 0.dp
    }
    val animatedY by animateDpAsState(
        targetValue = targetY,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "playable_card_lift",
    )
    return this.offset(y = animatedY)
}

/**
 * Tiny compact pill label highlighting the latest move inside card-game live status strips.
 */
@Composable
fun LastMoveBadgeChip(
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFFE0B44A),
    labelFa: String = "آخرین حرکت",
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = accentColor.copy(alpha = 0.22f),
        border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.65f)),
    ) {
        Text(
            text = labelFa,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = accentColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

/**
 * Output state for [rememberPostMatchResultsHold].
 */
data class PostMatchResultsHoldState(
    val showFinalTableHold: Boolean,
    val skipHold: () -> Unit,
)

/**
 * Holds the live final card-table view for [holdDurationMs] after a live transition
 * from an active round/hand (`isFinished == false`) to a finished/results phase (`isFinished == true`).
 *
 * When mounted directly in a finished state (e.g., cold start, session restore, or UI test
 * rendering results straight away), [PostMatchResultsHoldState.showFinalTableHold] is immediately `false`.
 */
@Composable
fun rememberPostMatchResultsHold(
    matchKey: String,
    isFinished: Boolean,
    holdDurationMs: Long = 2_800L,
): PostMatchResultsHoldState {
    var hadActiveMatchInComposition by remember(matchKey) { mutableStateOf(!isFinished) }
    var holdCompleted by remember(matchKey) { mutableStateOf(false) }

    if (!isFinished) {
        hadActiveMatchInComposition = true
        holdCompleted = false
    }

    val shouldHold = isFinished && hadActiveMatchInComposition && !holdCompleted

    LaunchedEffect(matchKey, shouldHold, holdDurationMs) {
        if (shouldHold) {
            delay(holdDurationMs.coerceAtLeast(0L))
            holdCompleted = true
        }
    }

    return PostMatchResultsHoldState(
        showFinalTableHold = shouldHold,
        skipHold = { holdCompleted = true },
    )
}

/**
 * Elevated bottom overlay displayed over the frozen final card table while
 * [rememberPostMatchResultsHold] pauses before transitioning to Results.
 */
@Composable
fun PostMatchFinalCardHoldOverlay(
    onSkipHold: () -> Unit,
    modifier: Modifier = Modifier,
    messageFa: String = "کارت آخر بازی شد — نمایش نتایج...",
    skipLabelFa: String = "مشاهده نتایج",
) {
    val accent = Color(0xFFE0B44A)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("post_match_hold_overlay"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xEB0B111E),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.85f)),
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = messageFa,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFF6F1E3),
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onSkipHold,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("post_match_skip_hold_button"),
            ) {
                Text(
                    text = skipLabelFa,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }
        }
    }
}
