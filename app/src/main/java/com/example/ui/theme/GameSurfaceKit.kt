package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.activeTurnGlow
import com.example.ui.motion.GamePacingConfig
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared game-art surface themes transforming JamBazi from flat utility UI
 * into a lush, tactile Persian Tabletop Game Suite.
 */
enum class GameSurfaceTheme {
    /** Warm deep-emerald & royal-indigo parlor with Persian 8-point star watermark (Home & Lobbies). */
    ROYAL_PARLOR,
    /** Rich woven emerald velvet tabletop with stitched gold trim and mahogany rail (Card Games). */
    CASINO_FELT_GREEN,
    /** Rich woven burgundy velvet tabletop with stitched gold trim and mahogany rail (Uno & Royal Tables). */
    CASINO_FELT_BURGUNDY,
    /** Warm oak/walnut wood-grain tabletop framing (Board Games). */
    WOOD_BOARD,
    /** Warm parchment ruled notebook surface (Word & Paper Games — Phase 53 ready). */
    PAPER_NOTEBOOK,
    /** Deep moonlit noir night table with subtle crimson-gold rim (Social Deduction — Phase 53 ready). */
    NOIR_NIGHT,
    /** Festive plum-and-gold spotlight party stage (Party & Music Games — Phase 53 ready). */
    PARTY_STAGE
}

private fun TableThemeOverride.resolveSurfaceTheme(default: GameSurfaceTheme): GameSurfaceTheme {
    return when (this) {
        TableThemeOverride.AUTO -> default
        TableThemeOverride.EMERALD_FELT -> GameSurfaceTheme.CASINO_FELT_GREEN
        TableThemeOverride.ROYAL_BURGUNDY -> GameSurfaceTheme.CASINO_FELT_BURGUNDY
        TableThemeOverride.MIDNIGHT_TABLE -> GameSurfaceTheme.ROYAL_PARLOR
        TableThemeOverride.NOCTURNAL_DARK -> GameSurfaceTheme.NOIR_NIGHT
    }
}

/**
 * Full-screen game-art backdrop with procedural woven textures, Persian geometric motifs,
 * warm corner vignettes, mahogany wooden rails, and stitched gold inner trim.
 * Pure Compose Canvas — zero raster dependencies and 60fps.
 */
@Composable
fun GameTableBackground(
    theme: GameSurfaceTheme,
    modifier: Modifier = Modifier,
    respectTableThemeOverride: Boolean = false,
    showInnerTrim: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (respectTableThemeOverride && overridePref != TableThemeOverride.AUTO) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@drawBehind
                    // ALWAYS preserve the mahogany wooden rail & warm spotlight depth across ALL card themes
                    val (center, mid, edge) = when (overridePref) {
                        TableThemeOverride.EMERALD_FELT -> Triple(Color(0xFF8C1C2B), Color(0xFF5A0F1A), Color(0xFF2E070D))
                        TableThemeOverride.ROYAL_BURGUNDY -> Triple(Color(0xFF7A1D35), Color(0xFF4D1122), Color(0xFF280712))
                        TableThemeOverride.MIDNIGHT_TABLE -> Triple(Color(0xFF1D4178), Color(0xFF10284F), Color(0xFF07142C))
                        TableThemeOverride.NOCTURNAL_DARK -> Triple(Color(0xFF1F2B47), Color(0xFF121A30), Color(0xFF080D1A))
                        TableThemeOverride.AUTO -> Triple(Color(0xFF1D6B4F), Color(0xFF104734), Color(0xFF07261C))
                    }
                    drawCasinoFeltSurface(
                        w = w,
                        h = h,
                        feltCenter = center,
                        feltMid = mid,
                        feltEdge = edge,
                        showInnerTrim = showInnerTrim
                    )
                },
            content = content
        )
        return
    }

    val effectiveTheme = if (respectTableThemeOverride) {
        overridePref.resolveSurfaceTheme(theme)
    } else {
        theme
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind
                when (effectiveTheme) {
                    GameSurfaceTheme.ROYAL_PARLOR -> drawRoyalParlorSurface(w, h)
                    GameSurfaceTheme.CASINO_FELT_GREEN -> drawCasinoFeltSurface(
                        w = w,
                        h = h,
                        feltCenter = Color(0xFF1D6B4F),
                        feltMid = Color(0xFF104734),
                        feltEdge = Color(0xFF07261C),
                        showInnerTrim = showInnerTrim
                    )
                    GameSurfaceTheme.CASINO_FELT_BURGUNDY -> drawCasinoFeltSurface(
                        w = w,
                        h = h,
                        feltCenter = Color(0xFF7A1D35),
                        feltMid = Color(0xFF4D1122),
                        feltEdge = Color(0xFF280712),
                        showInnerTrim = showInnerTrim
                    )
                    GameSurfaceTheme.WOOD_BOARD -> drawWoodBoardSurface(w, h, showInnerTrim)
                    GameSurfaceTheme.PAPER_NOTEBOOK -> drawPaperNotebookSurface(w, h)
                    GameSurfaceTheme.NOIR_NIGHT -> drawNoirNightSurface(w, h, showInnerTrim)
                    GameSurfaceTheme.PARTY_STAGE -> drawPartyStageSurface(w, h, showInnerTrim)
                }
            },
        content = content
    )
}

private fun DrawScope.drawRoyalParlorSurface(w: Float, h: Float) {
    // Rich deep emerald-to-royal-indigo base
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0E292E),
                Color(0xFF102038),
                Color(0xFF0A1426)
            )
        )
    )
    // Warm parlor center-top emerald + golden spotlight glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0x4A1FA385),
                Color(0x20184E5A),
                Color.Transparent
            ),
            center = Offset(w * 0.50f, h * 0.18f),
            radius = maxOf(w, h) * 0.72f
        ),
        radius = maxOf(w, h) * 0.72f,
        center = Offset(w * 0.50f, h * 0.18f)
    )
    // Secondary saffron parlor warmth along top corners
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x28F0B44C), Color.Transparent),
            center = Offset(w * 0.85f, h * 0.08f),
            radius = w * 0.65f
        ),
        radius = w * 0.65f,
        center = Offset(w * 0.85f, h * 0.08f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x22E09A2E), Color.Transparent),
            center = Offset(w * 0.15f, h * 0.88f),
            radius = w * 0.65f
        ),
        radius = w * 0.65f,
        center = Offset(w * 0.15f, h * 0.88f)
    )

    // Subtle Persian 8-point star (Rub el Hizb) geometric watermark lattice
    val cell = 64.dp.toPx()
    val starRadius = 15.dp.toPx()
    val cols = (w / cell).toInt() + 2
    val rows = (h / cell).toInt() + 2
    val starColor = Color(0x13FFD27D)
    for (r in 0..rows) {
        for (c in 0..cols) {
            val cx = c * cell + (if (r % 2 == 1) cell * 0.5f else 0f)
            val cy = r * cell
            drawPersianEightPointStar(
                center = Offset(cx, cy),
                radius = starRadius,
                color = starColor,
                strokeWidth = 0.85.dp.toPx()
            )
        }
    }

    // Soft golden corner vignette
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color(0x4A050A14)
            ),
            center = Offset(w * 0.5f, h * 0.45f),
            radius = maxOf(w, h) * 0.82f
        )
    )

    // Subtle parlor brass inner frame
    val inset = 8.dp.toPx()
    drawRoundRect(
        color = Color(0x2ED9A648),
        topLeft = Offset(inset, inset),
        size = Size((w - inset * 2f).coerceAtLeast(0f), (h - inset * 2f).coerceAtLeast(0f)),
        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )
}

private fun DrawScope.drawCasinoFeltSurface(
    w: Float,
    h: Float,
    feltCenter: Color,
    feltMid: Color,
    feltEdge: Color,
    showInnerTrim: Boolean
) {
    // 1. Mahogany wooden tabletop outer rail
    val railThickness = 11.dp.toPx()
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF4A2511),
                Color(0xFF6B3A1E),
                Color(0xFF3A1B0B),
                Color(0xFF5C2F16)
            ),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    )
    // Subtle wood-grain sheen along the outer mahogany rail
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0x22FFD7A3),
                Color.Transparent,
                Color(0x33000000)
            )
        )
    )

    // 2. Inset woven velvet felt play surface
    val feltCorner = 24.dp.toPx()
    val feltW = (w - railThickness * 2f).coerceAtLeast(0f)
    val feltH = (h - railThickness * 2f).coerceAtLeast(0f)

    // Dark recessed lip shadow between mahogany rail and felt
    drawRoundRect(
        color = Color(0xAA000000),
        topLeft = Offset(railThickness - 2.dp.toPx(), railThickness - 2.dp.toPx()),
        size = Size(feltW + 4.dp.toPx(), feltH + 4.dp.toPx()),
        cornerRadius = CornerRadius(feltCorner + 2.dp.toPx(), feltCorner + 2.dp.toPx()),
        style = Stroke(width = 3.dp.toPx())
    )

    // Rich radial velvet spotlight gradient
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(feltCenter, feltMid, feltEdge),
            center = Offset(w * 0.5f, h * 0.44f),
            radius = maxOf(w, h) * 0.68f
        ),
        topLeft = Offset(railThickness, railThickness),
        size = Size(feltW, feltH),
        cornerRadius = CornerRadius(feltCorner, feltCorner)
    )

    // Subtle woven felt diagonal cross-hatch texture
    val step = 18.dp.toPx()
    val weaveColor = Color(0x0AFFFFFF)
    var x = -h
    while (x < w + h) {
        drawLine(
            color = weaveColor,
            start = Offset(x, railThickness),
            end = Offset(x + feltH * 0.45f, h - railThickness),
            strokeWidth = 0.7.dp.toPx()
        )
        x += step
    }

    // Subtle warm center lamp glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x1EFFF3C4), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.44f),
            radius = minOf(w, h) * 0.52f
        ),
        radius = minOf(w, h) * 0.52f,
        center = Offset(w * 0.5f, h * 0.44f)
    )

    // Decorative gold rail rim
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xB8F3C669),
                Color(0x66A8762B),
                Color(0xCCF7D98C)
            )
        ),
        topLeft = Offset(railThickness, railThickness),
        size = Size(feltW, feltH),
        cornerRadius = CornerRadius(feltCorner, feltCorner),
        style = Stroke(width = 1.6.dp.toPx())
    )

    if (showInnerTrim) {
        // Stitched gold inner casino oval/rectangle trim
        val stitchInset = railThickness + 10.dp.toPx()
        val stitchW = (w - stitchInset * 2f).coerceAtLeast(0f)
        val stitchH = (h - stitchInset * 2f).coerceAtLeast(0f)
        drawRoundRect(
            color = Color(0x52E6BC63),
            topLeft = Offset(stitchInset, stitchInset),
            size = Size(stitchW, stitchH),
            cornerRadius = CornerRadius(feltCorner - 4.dp.toPx(), feltCorner - 4.dp.toPx()),
            style = Stroke(
                width = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )
        )

        // Subtle center oval table medallion line
        val ovalW = minOf(w * 0.72f, 320.dp.toPx())
        val ovalH = minOf(h * 0.36f, 250.dp.toPx())
        drawOval(
            color = Color(0x28F2CF7E),
            topLeft = Offset(w * 0.5f - ovalW * 0.5f, h * 0.44f - ovalH * 0.5f),
            size = Size(ovalW, ovalH),
            style = Stroke(width = 1.1.dp.toPx())
        )
        // Subtle Persian star emblem in very center of felt
        drawPersianEightPointStar(
            center = Offset(w * 0.5f, h * 0.44f),
            radius = 22.dp.toPx(),
            color = Color(0x16FFD886),
            strokeWidth = 1.dp.toPx()
        )
    }

    // Brass corner studs on mahogany rail
    val studOffset = railThickness * 0.5f
    val studR = 2.dp.toPx()
    val studColor = Color(0x99F3C669)
    listOf(
        Offset(studOffset + 12.dp.toPx(), studOffset),
        Offset(w - studOffset - 12.dp.toPx(), studOffset),
        Offset(studOffset + 12.dp.toPx(), h - studOffset),
        Offset(w - studOffset - 12.dp.toPx(), h - studOffset)
    ).forEach { pos ->
        drawCircle(color = studColor, radius = studR, center = pos)
    }
}

private fun DrawScope.drawWoodBoardSurface(w: Float, h: Float, showInnerTrim: Boolean) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF5D3A21), Color(0xFF472A16), Color(0xFF311B0D))
        )
    )
    // Subtle horizontal oak/walnut wood grain bands
    val bandStep = 14.dp.toPx()
    var y = 0f
    var idx = 0
    while (y < h) {
        drawLine(
            color = if (idx % 2 == 0) Color(0x14FFDDB8) else Color(0x18190A02),
            start = Offset(0f, y),
            end = Offset(w, y + sin(idx * 0.7f) * 4.dp.toPx()),
            strokeWidth = (2 + (idx % 3)).dp.toPx()
        )
        y += bandStep
        idx++
    }
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x30FFD89E), Color(0x5A0A0401)),
            center = Offset(w * 0.5f, h * 0.42f),
            radius = maxOf(w, h) * 0.75f
        )
    )
    if (showInnerTrim) {
        val inset = 10.dp.toPx()
        drawRoundRect(
            color = Color(0x47E6B664),
            topLeft = Offset(inset, inset),
            size = Size((w - inset * 2f).coerceAtLeast(0f), (h - inset * 2f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
}

private fun DrawScope.drawPaperNotebookSurface(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFDF8EC), Color(0xFFF5ECD6))
        )
    )
    val lineStep = 28.dp.toPx()
    var y = 40.dp.toPx()
    while (y < h) {
        drawLine(
            color = Color(0x337EA4C7),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 0.9.dp.toPx()
        )
        y += lineStep
    }
    val marginX = w - 34.dp.toPx()
    drawLine(
        color = Color(0x4AD45A5A),
        start = Offset(marginX, 0f),
        end = Offset(marginX, h),
        strokeWidth = 1.2.dp.toPx()
    )
}

private fun DrawScope.drawNoirNightSurface(w: Float, h: Float, showInnerTrim: Boolean) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A0E1B), Color(0xFF141A30), Color(0xFF070910))
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x427B233C), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.20f),
            radius = maxOf(w, h) * 0.68f
        ),
        radius = maxOf(w, h) * 0.68f,
        center = Offset(w * 0.5f, h * 0.20f)
    )
    if (showInnerTrim) {
        val inset = 10.dp.toPx()
        drawRoundRect(
            color = Color(0x33D4A657),
            topLeft = Offset(inset, inset),
            size = Size((w - inset * 2f).coerceAtLeast(0f), (h - inset * 2f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

private fun DrawScope.drawPartyStageSurface(w: Float, h: Float, showInnerTrim: Boolean) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF281242), Color(0xFF1A153C), Color(0xFF0E1028))
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x44FF6B9E), Color.Transparent),
            center = Offset(w * 0.22f, h * 0.16f),
            radius = w * 0.72f
        ),
        radius = w * 0.72f,
        center = Offset(w * 0.22f, h * 0.16f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x44FFD166), Color.Transparent),
            center = Offset(w * 0.80f, h * 0.22f),
            radius = w * 0.68f
        ),
        radius = w * 0.68f,
        center = Offset(w * 0.80f, h * 0.22f)
    )
    if (showInnerTrim) {
        val inset = 10.dp.toPx()
        drawRoundRect(
            color = Color(0x3BF7C96B),
            topLeft = Offset(inset, inset),
            size = Size((w - inset * 2f).coerceAtLeast(0f), (h - inset * 2f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

private fun DrawScope.drawPersianEightPointStar(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    val side = radius * 1.414f
    val topLeft = Offset(center.x - side * 0.5f, center.y - side * 0.5f)
    val rectSize = Size(side, side)
    val stroke = Stroke(width = strokeWidth)
    drawRect(color = color, topLeft = topLeft, size = rectSize, style = stroke)
    rotate(degrees = 45f, pivot = center) {
        drawRect(color = color, topLeft = topLeft, size = rectSize, style = stroke)
    }
}

/**
 * Glossy game-style HUD ribbon/pill with subtle top shine, golden/colored metallic rim,
 * optional icon medallion, and crisp high-contrast typography.
 */
@Composable
fun GameHudBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    valueText: String? = null,
    accentColor: Color = SaffronGoldLight,
    backgroundColor: Color = Color(0xDB0E1E1B),
    contentColor: Color = Color(0xFFFFF8E8),
    isHighlighted: Boolean = false,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val animatedBorder by animateColorAsState(
        targetValue = if (isHighlighted) SaffronGoldLight else accentColor.copy(alpha = 0.72f),
        animationSpec = tween(durationMillis = 220),
        label = "hud_badge_border"
    )
    val shape = RoundedCornerShape(50)
    Surface(
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(if (isHighlighted) 1.5.dp else 1.dp, animatedBorder),
        shadowElevation = if (isHighlighted) 6.dp else 3.dp,
        modifier = modifier
            .clip(shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        Box {
            // Subtle glossy top specular rim
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.18f)
                            )
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
                modifier = Modifier.padding(
                    horizontal = if (compact) 8.dp else 11.dp,
                    vertical = if (compact) 3.dp else 5.dp
                )
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 16.dp else 20.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                        )
                    }
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 10.sp else 11.5.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!valueText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compact) 9.5.sp else 11.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = accentColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact glossy player seat medallion with avatar badge/bot icon, mini card count pill,
 * optional crown/partner/score badges, and golden active-turn halo.
 */
@Composable
fun PlayerSeatPlate(
    name: String,
    cardCount: Int,
    isTurn: Boolean,
    modifier: Modifier = Modifier,
    isBot: Boolean = false,
    isHakem: Boolean = false,
    isPartner: Boolean = false,
    isEliminated: Boolean = false,
    avatarToken: String? = null,
    fallbackSeed: String = name,
    scoreText: String? = null,
    statusBadgeText: String? = null,
    statusBadgeColor: Color = Color(0xFFD32F2F),
    compact: Boolean = false,
    accentColor: Color = SaffronGoldLight
) {
    val bgColor = when {
        isEliminated -> Color(0x9E262A34)
        isTurn -> Color(0xF02B2009)
        isPartner -> Color(0xE00C2B27)
        else -> Color(0xDE0B171D)
    }
    val rimColor = when {
        isEliminated -> Color(0x44FFFFFF)
        isTurn -> accentColor
        isPartner -> Color(0x994CD49A)
        else -> Color(0x66F3C669)
    }

    Surface(
        shape = RoundedCornerShape(if (compact) 10.dp else 13.dp),
        color = bgColor,
        border = BorderStroke(if (isTurn && !isEliminated) 1.8.dp else 1.dp, rimColor),
        shadowElevation = if (isTurn && !isEliminated) 8.dp else 3.dp,
        modifier = modifier
            .activeTurnGlow(
                isTurn = isTurn && !isEliminated,
                glowColor = accentColor,
                cornerRadius = if (compact) 10.dp else 13.dp
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "$name، ${PersianDigits.format(cardCount)} برگ" +
                    if (isTurn) "، نوبت" else ""
            }
    ) {
        Box {
            // Subtle metallic top gloss
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isTurn) 0.18f else 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
                modifier = Modifier.padding(
                    horizontal = if (compact) 6.dp else 9.dp,
                    vertical = if (compact) 3.dp else 5.dp
                )
            ) {
                if (isHakem) {
                    Text(text = "👑", fontSize = if (compact) 10.sp else 12.sp)
                }
                if (isBot) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 16.dp else 20.dp)
                            .clip(CircleShape)
                            .background(if (isTurn) accentColor.copy(alpha = 0.25f) else Color(0x28FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = if (isTurn) accentColor else Color(0xFFD0DCEB),
                            modifier = Modifier.size(if (compact) 10.dp else 12.dp)
                        )
                    }
                } else {
                    PlayerAvatarBadge(
                        avatarToken = avatarToken,
                        displayName = name,
                        fallbackSeed = fallbackSeed,
                        size = if (compact) 16.dp else 20.dp,
                        isTurn = isTurn && !isEliminated
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text(
                        text = if (isPartner) "$name (یار)" else name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 9.5.sp else 11.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isTurn && !isEliminated) accentColor else Color(0xFFFFF8EE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!scoreText.isNullOrBlank()) {
                        Text(
                            text = scoreText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compact) 8.sp else 9.sp
                            ),
                            color = Color(0xFFCDE0D8),
                            maxLines = 1
                        )
                    }
                }

                if (!isEliminated) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isTurn) accentColor.copy(alpha = 0.26f) else Color(0x36FFFFFF),
                        border = BorderStroke(0.6.dp, Color(0x55FFFFFF))
                    ) {
                        Text(
                            text = PersianDigits.format(cardCount),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compact) 9.sp else 10.5.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFEFC8),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                if (!statusBadgeText.isNullOrBlank() && !isEliminated) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = statusBadgeColor
                    ) {
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Animated translucent golden/emerald ribbon that smoothly sweeps across on turn changes
 * or major game events (`نوبت شما!`, `حکم: دل`, `سور!`).
 * Uses a strictly finite [Animatable] so Robolectric Compose tests never stall.
 */
@Composable
fun TurnAnnouncementRibbon(
    text: String,
    triggerKey: Any?,
    modifier: Modifier = Modifier,
    accentColor: Color = SaffronGoldLight,
    backgroundColor: Color = Color(0xE8102A22),
    icon: ImageVector? = null,
    durationMs: Long = 1_450L
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val progress = remember { Animatable(1f) }
    val activeText = remember(triggerKey, text) { text }

    LaunchedEffect(triggerKey, animationsEnabled) {
        if (triggerKey == null || text.isBlank() || GamePacingConfig.instantForTests || !animationsEnabled) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 0.25f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
        delay((durationMs - 560L).coerceAtLeast(200L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        )
    }

    val p = progress.value
    if (p >= 0.99f || activeText.isBlank()) return

    val alpha = when {
        p < 0.25f -> (p / 0.25f).coerceIn(0f, 1f)
        p > 0.72f -> ((1f - p) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }
    val slideOffsetPx = when {
        p < 0.25f -> (1f - p / 0.25f) * 80f
        p > 0.72f -> -((p - 0.72f) / 0.28f) * 80f
        else -> 0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha
                translationX = slideOffsetPx
                scaleX = if (p < 0.25f) 0.90f + 0.10f * (p / 0.25f) else 1f
                scaleY = scaleX
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = backgroundColor,
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.9f)),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                accentColor.copy(alpha = 0.22f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = activeText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFF8E8),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Warm dark game-parlor card with golden trim for dialogs, mode pickers, and setup sheets.
 */
@Composable
fun GameParlorCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderColor: Color = Color(0x78E6B95E),
    containerTopColor: Color = Color(0xF5162E36),
    containerBottomColor: Color = Color(0xF70E1A2A),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, borderColor),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(containerTopColor, containerBottomColor)
                    )
                )
                .padding(16.dp),
            content = content
        )
    }
}

/**
 * Vibrant category ribbon badge (`کارتی`, `تخته‌ای`, `دورهمی`, `موسیقی و شعر`).
 */
fun gameCategoryBadgeColors(categoryTitleFa: String): Pair<Color, Color> = when {
    categoryTitleFa.contains("کارت") -> Color(0xFFD9384E) to Color(0xFFFFFFFF)
    categoryTitleFa.contains("تخته") || categoryTitleFa.contains("رومیزی") -> Color(0xFFD98218) to Color(0xFFFFFFFF)
    categoryTitleFa.contains("موسیقی") || categoryTitleFa.contains("شعر") -> Color(0xFF7B3FE4) to Color(0xFFFFFFFF)
    categoryTitleFa.contains("کلمه") || categoryTitleFa.contains("حدس") -> Color(0xFF0E8F8C) to Color(0xFFFFFFFF)
    else -> Color(0xFF1E8E5A) to Color(0xFFFFFFFF)
}

@Composable
fun GameCategoryRibbonBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = gameCategoryBadgeColors(label)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
