package com.example.ui.battleship

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.battleship.BattleshipMatchState
import com.example.game.battleship.BattleshipShipType
import com.example.game.battleship.CellShotState
import com.example.game.battleship.PlacedShip
import com.example.game.battleship.ShipOrientation
import com.example.governance.PlayerId
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.motion.BeveledGameButton
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * بسته‌ی تصاویر سبک‌وزن WebP برای میز رادار دریایی و افکت‌های اصابت/خطا.
 */
data class BattleshipSpriteAssets(
    val hitExplosion: ImageBitmap? = null,
    val missSplash: ImageBitmap? = null,
    val radarPing: ImageBitmap? = null,
)

/**
 * ایزوله‌سازی متن‌های عددی/ترکیبی (مانند 3/5 یا 68% یا A10) در چیدمان راست‌به‌چپ فارسی.
 */
internal fun battleshipBidiIsolate(text: String): String = "\u2066$text\u2069"

/**
 * پالت تاکتیکی و فیزیکی نسخه «میز فرماندهی دریایی» (Phase 70).
 */
object BattleshipPalette {
    // Deep bathymetric ocean tones
    val DeepOceanTop = Color(0xFF031320)
    val DeepOceanMid = Color(0xFF062840)
    val DeepOceanBottom = Color(0xFF031523)
    val ChartWaterTop = Color(0xFF072B47)
    val ChartWaterMid = Color(0xFF0B3F64)
    val ChartWaterBottom = Color(0xFF05233A)
    val GridLine = Color(0x4267E8F9)
    val GridMajorLine = Color(0x6E38BDF8)
    val GridBorder = Color(0xFF38BDF8)
    val SonarRing = Color(0x2038BDF8)

    // Brushed gunmetal / slate-navy console frame & inlaid brass rivets
    val FrameGunmetalTop = Color(0xFF2B3A4A)
    val FrameGunmetalMid = Color(0xFF1A2532)
    val FrameGunmetalBottom = Color(0xFF0E1621)
    val FrameBevelLight = Color(0x66CBD5E1)
    val FrameRecessDark = Color(0xAA020B13)
    val BrassLight = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDark = Color(0xFF8C621F)
    val GoldAccent = Color(0xFFF5C453)

    // Warship steel plating & sunk charred state
    val SteelDeck = Color(0xFF64748B)
    val SteelHull = Color(0xFF475569)
    val SteelHullLight = Color(0xFF94A3B8)
    val SteelHullDark = Color(0xFF1E293B)
    val SteelHighlight = Color(0xFFE2E8F0)
    val SteelDark = Color(0xFF0F172A)
    val SunkHull = Color(0xFF29171A)
    val SunkDeck = Color(0xFF3E1F24)
    val SunkOutline = Color(0xFFEF4444)
    val WakeFoam = Color(0x66BAE6FD)

    // 3D Pegs: Hit (crimson-orange ember) & Miss (ivory pearl)
    val HitFlame = Color(0xFFF97316)
    val HitCore = Color(0xFFFEF08A)
    val HitCrimson = Color(0xFFDC2626)
    val HitScorch = Color(0xFF450A0A)
    val MissIvoryTop = Color(0xFFF8FAFC)
    val MissIvoryMid = Color(0xFFCBD5E1)
    val MissIvoryBottom = Color(0xFF64748B)
    val MissRipple = Color(0xFFE0F2FE)
    val MissRing = Color(0xFF38BDF8)

    // Tactical telemetry accents
    val SonarEmerald = Color(0xFF22D3EE)
    val SonarGreen = Color(0xFF10B981)
    val SonarGreenDeep = Color(0xFF047857)
    val ValidGreen = Color(0x8810B981)
    val InvalidRed = Color(0x99EF4444)
    val SlateCard = Color(0xFF1E293B)
    val SlateBorder = Color(0xFF475569)
    val TextIce = Color(0xFFE0F2FE)
    val TextMist = Color(0xFFBAE6FD)
    val TextCyan = Color(0xFF7DD3FC)
}

/**
 * حافظه موقت قابل استفاده مجدد برای جلوگیری از تخصیص `Path` در هر فریم داخل `Canvas`.
 */
class BattleshipDrawScratch {
    val hullPath = Path()
}

/**
 * پس‌زمینه میز فرماندهی دریایی با گرید نقشه‌برداری ظریف، حلقه‌های سونار و قطب‌نما (کاملاً کش‌شده).
 */
fun Modifier.navalTableBackdrop(): Modifier = this.drawWithCache {
    val bgBrush = Brush.radialGradient(
        colors = listOf(
            Color(0xFF0A3352),
            BattleshipPalette.DeepOceanMid,
            BattleshipPalette.DeepOceanTop
        ),
        center = Offset(size.width * 0.5f, size.height * 0.42f),
        radius = size.maxDimension * 0.78f
    )
    val step = 36.dp.toPx().coerceAtLeast(24f)
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val maxR = size.minDimension * 0.62f

    val vignetteBrush = Brush.radialGradient(
        colors = listOf(Color.Transparent, Color(0x99020B13)),
        center = Offset(cx, cy),
        radius = size.maxDimension * 0.72f
    )

    onDrawBehind {
        drawRect(brush = bgBrush)

        // Subtle nautical chart grid
        var x = step
        while (x < size.width) {
            drawLine(
                color = Color(0x0D7DD3FC),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += step
        }
        var y = step
        while (y < size.height) {
            drawLine(
                color = Color(0x0D7DD3FC),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += step
        }

        // Ambient concentric sonar rings centered behind command deck
        for (ring in 1..3) {
            drawCircle(
                color = Color(0x1038BDF8),
                radius = maxR * (ring / 3f),
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f)
            )
        }

        // Subtle compass cardinal crosshairs
        drawLine(
            color = Color(0x107DD3FC),
            start = Offset(cx - maxR, cy),
            end = Offset(cx + maxR, cy),
            strokeWidth = 1f
        )
        drawLine(
            color = Color(0x107DD3FC),
            start = Offset(cx, cy - maxR),
            end = Offset(cx, cy + maxR),
            strokeWidth = 1f
        )

        drawRect(brush = vignetteBrush)
    }
}

/**
 * قاب و پس‌زمینه‌ی فرماندهی دریایی (`bg_battleship_naval_table.webp`) با احترام به `tableThemeOverride`.
 */
@Composable
fun BattleshipTableShell(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.PERSIAN_TERMEH_NAVY,
            respectTableThemeOverride = true,
            showInnerTrim = true,
            modifier = modifier.fillMaxSize(),
            content = content,
        )
        return
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BattleshipPalette.DeepOceanTop)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_battleship_naval_table),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.92f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val inset = 6.dp.toPx()
                    val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    val rimBrush = Brush.linearGradient(
                        listOf(
                            BattleshipPalette.BrassLight.copy(alpha = 0.72f),
                            BattleshipPalette.BrassMid.copy(alpha = 0.56f),
                            BattleshipPalette.BrassDark.copy(alpha = 0.65f),
                        )
                    )
                    val rimStroke = Stroke(width = 1.6.dp.toPx())
                    val vignette = Brush.radialGradient(
                        colors = listOf(Color(0x140A3352), Color(0x7A020B13)),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.maxDimension * 0.74f
                    )
                    onDrawBehind {
                        drawRect(brush = vignette)
                        drawRoundRect(
                            brush = rimBrush,
                            topLeft = Offset(inset, inset),
                            size = Size(
                                (size.width - inset * 2f).coerceAtLeast(1f),
                                (size.height - inset * 2f).coerceAtLeast(1f)
                            ),
                            cornerRadius = corner,
                            style = rimStroke
                        )
                    }
                },
            content = content
        )
    }
}

/**
 * قاب فرماندهی تراش‌خورده از فولاد تیره (Gunmetal) با پرچ‌های برنجی گوشه‌ها و لبه براق.
 * تمام براش‌ها و مختصات داخل `drawWithCache` کش می‌شوند تا بازترسیم کاملاً سبک بماند.
 */
fun Modifier.navalCommandFrame(
    cornerRadius: Dp = 16.dp,
    accentBorderColor: Color = BattleshipPalette.BrassMid.copy(alpha = 0.72f),
    hitFlash: Boolean = false
): Modifier = this.drawWithCache {
    val rPx = cornerRadius.toPx()
    val strokeW = 2.dp.toPx()
    val innerInset = 3.dp.toPx()
    val rivetOffset = 7.dp.toPx()
    val rivetR = 2.7.dp.toPx()

    val frameBrush = Brush.verticalGradient(
        colors = listOf(
            BattleshipPalette.FrameGunmetalTop,
            BattleshipPalette.FrameGunmetalMid,
            BattleshipPalette.FrameGunmetalBottom
        )
    )
    val rimColor = if (hitFlash) Color(0xFFF97316) else accentBorderColor
    val brassBrush = Brush.radialGradient(
        colors = listOf(
            BattleshipPalette.BrassLight,
            BattleshipPalette.BrassMid,
            BattleshipPalette.BrassDark
        )
    )

    val corners = listOf(
        Offset(rivetOffset, rivetOffset),
        Offset(size.width - rivetOffset, rivetOffset),
        Offset(rivetOffset, size.height - rivetOffset),
        Offset(size.width - rivetOffset, size.height - rivetOffset)
    )

    onDrawBehind {
        // Outer metallic housing
        drawRoundRect(
            brush = frameBrush,
            cornerRadius = CornerRadius(rPx, rPx)
        )
        // Top bevel highlight lip
        drawRoundRect(
            color = if (hitFlash) Color(0x88FB923C) else BattleshipPalette.FrameBevelLight,
            topLeft = Offset(1f, 1f),
            size = Size((size.width - 2f).coerceAtLeast(0f), (size.height - 2f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(rPx, rPx),
            style = Stroke(width = 1.2f)
        )
        // Outer tactical brass/accent trim
        drawRoundRect(
            color = rimColor,
            topLeft = Offset(strokeW / 2f, strokeW / 2f),
            size = Size((size.width - strokeW).coerceAtLeast(0f), (size.height - strokeW).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(rPx, rPx),
            style = Stroke(width = strokeW)
        )
        // Inner recessed shadow well
        drawRoundRect(
            color = BattleshipPalette.FrameRecessDark,
            topLeft = Offset(innerInset, innerInset),
            size = Size(
                (size.width - innerInset * 2f).coerceAtLeast(0f),
                (size.height - innerInset * 2f).coerceAtLeast(0f)
            ),
            cornerRadius = CornerRadius((rPx - innerInset).coerceAtLeast(4f), (rPx - innerInset).coerceAtLeast(4f)),
            style = Stroke(width = 1.6f)
        )
        // Inlaid brushed-brass corner rivets
        if (size.minDimension >= 90f) {
            corners.forEach { c ->
                drawCircle(
                    color = Color(0x99000000),
                    radius = rivetR + 0.9f,
                    center = Offset(c.x + 0.7f, c.y + 0.8f)
                )
                drawCircle(
                    brush = brassBrush,
                    radius = rivetR,
                    center = c
                )
                drawCircle(
                    color = Color(0x66FFFFFF),
                    radius = rivetR * 0.36f,
                    center = Offset(c.x - rivetR * 0.25f, c.y - rivetR * 0.25f)
                )
            }
        }
    }
}

/**
 * ترسیم پس‌زمینه عمق‌سنج اقیانوس با حلقه‌های سونار هم‌مرکز، گرید شفاف و جاروی رادار (بدون تخصیص در فریم).
 */
fun DrawScope.drawOceanGridBackdrop(
    gridSize: Int,
    wavePhase: Float,
    highlightRadar: Boolean = false,
    showSonarSweep: Boolean = false,
    scratch: BattleshipDrawScratch? = null,
    isMini: Boolean = false
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val minDim = size.minDimension

    drawRect(
        brush = Brush.radialGradient(
            colors = if (highlightRadar) {
                listOf(Color(0xFF0E4D5D), Color(0xFF08354C), Color(0xFF041C2E))
            } else {
                listOf(BattleshipPalette.ChartWaterMid, BattleshipPalette.ChartWaterTop, BattleshipPalette.ChartWaterBottom)
            },
            center = Offset(cx, cy),
            radius = minDim * 0.78f
        )
    )

    // Concentric bathymetric & sonar rings
    if (!isMini) {
        val ringCount = 3
        for (i in 1..ringCount) {
            val baseFrac = i / (ringCount + 0.3f)
            val pulse = if (showSonarSweep && i == ringCount) 0.025f * sin(wavePhase * 2.0 * PI).toFloat() else 0f
            drawCircle(
                color = if (highlightRadar) Color(0x2822D3EE) else BattleshipPalette.SonarRing,
                radius = minDim * 0.5f * (baseFrac + pulse),
                center = Offset(cx, cy),
                style = Stroke(width = 1.1f)
            )
        }
        // Subtle axis ticks across center
        drawLine(
            color = if (highlightRadar) Color(0x1E22D3EE) else Color(0x167DD3FC),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1f
        )
        drawLine(
            color = if (highlightRadar) Color(0x1E22D3EE) else Color(0x167DD3FC),
            start = Offset(cx, 0f),
            end = Offset(cx, size.height),
            strokeWidth = 1f
        )
    }

    // Optional rotating radar sweep sector on enemy radar board
    if (showSonarSweep && !isMini) {
        val angleRad = wavePhase * 2.0 * PI
        val endX = cx + (cos(angleRad) * minDim * 0.72f).toFloat()
        val endY = cy + (sin(angleRad) * minDim * 0.72f).toFloat()
        val sweepColor = if (highlightRadar) Color(0x3822D3EE) else Color(0x2010B981)
        val trailAngleDeg = (wavePhase * 360f) - 34f
        drawArc(
            color = sweepColor,
            startAngle = trailAngleDeg,
            sweepAngle = 34f,
            useCenter = true,
            topLeft = Offset(cx - minDim * 0.72f, cy - minDim * 0.72f),
            size = Size(minDim * 1.44f, minDim * 1.44f)
        )
        drawLine(
            color = if (highlightRadar) Color(0x9922D3EE) else Color(0x5534D399),
            start = Offset(cx, cy),
            end = Offset(endX, endY),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
    }

    // Subtle shimmer wave bands (line-only, zero Path allocation)
    if (!isMini && scratch != null) {
        val bands = 4
        val phaseShift = wavePhase * 2f * PI.toFloat()
        for (b in 0 until bands) {
            val baseY = (size.height / (bands + 1)) * (b + 1)
            val waveOffset = sin((phaseShift + b * 1.3f).toDouble()).toFloat() * 3f
            drawLine(
                color = if (highlightRadar) Color(0x1622D3EE) else Color(0x12BAE6FD),
                start = Offset(0f, baseY + waveOffset),
                end = Offset(size.width, baseY - waveOffset),
                strokeWidth = 1.2f
            )
        }
    }

    // Crisp grid lines (major line every 5 cells on 10x10)
    val cellW = size.width / gridSize
    val cellH = size.height / gridSize
    val lineColor = if (highlightRadar) Color(0x5022D3EE) else BattleshipPalette.GridLine
    for (i in 0..gridSize) {
        val x = i * cellW
        val y = i * cellH
        val isBorder = i == 0 || i == gridSize
        val isMid = !isMini && gridSize >= 8 && i == gridSize / 2
        val strokeW = when {
            isBorder -> 2.1f
            isMid -> 1.35f
            else -> if (isMini) 0.6f else 0.9f
        }
        val col = if (isBorder || isMid) BattleshipPalette.GridMajorLine.copy(alpha = if (isBorder) 0.85f else 0.42f) else lineColor
        drawLine(
            color = col,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = strokeW
        )
        drawLine(
            color = col,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = strokeW
        )
    }
}

/**
 * ترسیم سایه‌دار و دقیق بدنه کشتی‌های جنگی از نمای بالا (Top-Down Shaded Naval Silhouettes).
 */
fun DrawScope.drawWarshipHull(
    ship: PlacedShip,
    cellSize: Float,
    isSunk: Boolean = false,
    isGhost: Boolean = false,
    ghostValid: Boolean = true,
    isMini: Boolean = false,
    scratch: BattleshipDrawScratch = BattleshipDrawScratch()
) {
    val startX = ship.col * cellSize
    val startY = ship.row * cellSize
    val lengthPx = ship.type.length * cellSize
    val beamPx = cellSize

    val pad = (cellSize * if (isMini) 0.08f else 0.10f).coerceAtLeast(1.2f)
    val rectW = if (ship.orientation == ShipOrientation.HORIZONTAL) lengthPx else beamPx
    val rectH = if (ship.orientation == ShipOrientation.VERTICAL) lengthPx else beamPx

    val cx = startX + rectW / 2f
    val cy = startY + rectH / 2f
    val angle = if (ship.orientation == ShipOrientation.VERTICAL) 90f else 0f

    rotate(degrees = angle, pivot = Offset(cx, cy)) {
        val left = cx - lengthPx / 2f + pad
        val top = cy - beamPx / 2f + pad
        val right = cx + lengthPx / 2f - pad
        val bottom = cy + beamPx / 2f - pad
        val w = (right - left).coerceAtLeast(4f)
        val h = (bottom - top).coerceAtLeast(4f)
        val midY = (top + bottom) / 2f

        val hullPath = buildHullSilhouettePath(
            path = scratch.hullPath,
            type = ship.type,
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            w = w,
            h = h,
            midY = midY
        )

        // Subtle wake foam + ambient contact drop shadow underneath intact ships
        if (!isSunk && !isGhost && !isMini) {
            drawRoundRect(
                color = BattleshipPalette.WakeFoam.copy(alpha = 0.22f),
                topLeft = Offset(left - pad * 0.55f, top - pad * 0.35f),
                size = Size(w + pad * 1.1f, h + pad * 0.7f),
                cornerRadius = CornerRadius(h * 0.55f, h * 0.55f)
            )
            // Soft stern wake trails
            drawLine(
                color = Color(0x45BAE6FD),
                start = Offset(left - pad * 0.15f, top + h * 0.25f),
                end = Offset(left - pad * 1.0f, top + h * 0.08f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0x45BAE6FD),
                start = Offset(left - pad * 0.15f, bottom - h * 0.25f),
                end = Offset(left - pad * 1.0f, bottom - h * 0.08f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
            // Drop shadow offset SE
            rotate(degrees = 0f) {
                drawRoundRect(
                    color = Color(0x66020810),
                    topLeft = Offset(left + 2.2f, top + 2.8f),
                    size = Size(w, h * 0.96f),
                    cornerRadius = CornerRadius(h * 0.45f, h * 0.45f)
                )
            }
        }

        val hullBrush = when {
            isGhost -> Brush.verticalGradient(
                colors = if (ghostValid) listOf(Color(0xBB34D399), Color(0x88059669))
                else listOf(Color(0xCCF87171), Color(0xAA991B1B)),
                startY = top,
                endY = bottom
            )
            isSunk -> Brush.verticalGradient(
                colors = listOf(Color(0xFF3F1D22), BattleshipPalette.SunkHull, Color(0xFF1A0D10)),
                startY = top,
                endY = bottom
            )
            ship.type == BattleshipShipType.SUBMARINE -> Brush.verticalGradient(
                colors = listOf(Color(0xFF64748B), Color(0xFF334155), Color(0xFF1E293B)),
                startY = top,
                endY = bottom
            )
            else -> Brush.verticalGradient(
                colors = listOf(BattleshipPalette.SteelHullLight, BattleshipPalette.SteelHull, BattleshipPalette.SteelHullDark),
                startY = top,
                endY = bottom
            )
        }

        val outlineColor = when {
            isGhost -> if (ghostValid) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
            isSunk -> BattleshipPalette.SunkOutline
            else -> BattleshipPalette.SteelHighlight.copy(alpha = 0.88f)
        }

        drawPath(path = hullPath, brush = hullBrush)
        drawPath(
            path = hullPath,
            color = outlineColor,
            style = Stroke(width = if (isMini) 1.0f else if (isSunk) 2.2f else 1.55f)
        )

        if (isMini) {
            if (!isSunk && !isGhost) {
                // Tiny deck glint on mini radar for unmistakable legibility
                drawLine(
                    color = Color(0x88E2E8F0),
                    start = Offset(left + w * 0.2f, midY),
                    end = Offset(right - w * 0.25f, midY),
                    strokeWidth = (h * 0.16f).coerceAtLeast(1f),
                    cap = StrokeCap.Round
                )
            }
            return@rotate
        }

        // Armored inner deck strip
        val deckInset = h * 0.18f
        val deckColor = when {
            isGhost -> if (ghostValid) Color(0x7734D399) else Color(0x88F87171)
            isSunk -> BattleshipPalette.SunkDeck
            ship.type == BattleshipShipType.CARRIER -> Color(0xFF475569)
            ship.type == BattleshipShipType.SUBMARINE -> Color(0xFF475569)
            else -> BattleshipPalette.SteelDeck
        }
        drawRoundRect(
            color = deckColor,
            topLeft = Offset(left + w * 0.08f, top + deckInset),
            size = Size(w * 0.76f, (h - deckInset * 2f).coerceAtLeast(2f)),
            cornerRadius = CornerRadius(h * 0.18f, h * 0.18f)
        )

        // Subtle hull seam highlight along upper beam edge
        if (!isSunk && !isGhost) {
            drawLine(
                color = Color(0x55FFFFFF),
                start = Offset(left + w * 0.16f, top + h * 0.16f),
                end = Offset(right - w * 0.22f, top + h * 0.16f),
                strokeWidth = 1.1f,
                cap = StrokeCap.Round
            )
        }

        val superDark = if (isSunk) Color(0xFF5C1519) else Color(0xFF1E293B)
        val metalLight = if (isSunk) Color(0xFF7F1D1D) else Color(0xFFE2E8F0)

        // Detailed class-specific superstructures
        when (ship.type) {
            BattleshipShipType.CARRIER -> {
                // Flight deck angled runway stripe
                val dashStart = left + w * 0.12f
                val dashEnd = right - w * 0.13f
                val dashCount = 7
                val step = (dashEnd - dashStart) / dashCount
                for (d in 0 until dashCount) {
                    if (d % 2 == 0) {
                        drawLine(
                            color = if (isSunk) Color(0x66EF4444) else Color(0xCCF8FAFC),
                            start = Offset(dashStart + d * step, midY),
                            end = Offset(dashStart + (d + 0.62f) * step, midY),
                            strokeWidth = 2f
                        )
                    }
                }
                // Yellow safety boundary stripes
                if (!isSunk) {
                    drawLine(
                        color = Color(0x99FACC15),
                        start = Offset(left + w * 0.14f, top + h * 0.22f),
                        end = Offset(right - w * 0.18f, top + h * 0.22f),
                        strokeWidth = 1f
                    )
                }
                // Starboard island bridge tower
                drawRoundRect(
                    color = superDark,
                    topLeft = Offset(left + w * 0.56f, top + h * 0.10f),
                    size = Size(w * 0.18f, h * 0.26f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = metalLight.copy(alpha = 0.6f),
                    topLeft = Offset(left + w * 0.60f, top + h * 0.15f),
                    size = Size(w * 0.08f, h * 0.12f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                // Stern helipad circle
                drawCircle(
                    color = if (isSunk) Color(0x66EF4444) else Color(0xCCFACC15),
                    radius = h * 0.17f,
                    center = Offset(left + w * 0.17f, midY),
                    style = Stroke(width = 1.5f)
                )
            }
            BattleshipShipType.BATTLESHIP -> {
                // Midship armored citadel & bridge tower
                drawRoundRect(
                    color = superDark,
                    topLeft = Offset(left + w * 0.34f, top + h * 0.20f),
                    size = Size(w * 0.27f, h * 0.60f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = BattleshipPalette.SteelHullLight.copy(alpha = if (isSunk) 0.25f else 0.7f),
                    topLeft = Offset(left + w * 0.41f, top + h * 0.30f),
                    size = Size(w * 0.13f, h * 0.40f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                // Forward & aft dual heavy main gun turrets
                drawTurret(Offset(left + w * 0.73f, midY), h * 0.17f, 1f, metalLight, superDark)
                drawTurret(Offset(left + w * 0.20f, midY), h * 0.16f, -1f, metalLight, superDark)
            }
            BattleshipShipType.CRUISER -> {
                // Sleek command superstructure + radar mast dot
                drawRoundRect(
                    color = superDark,
                    topLeft = Offset(left + w * 0.32f, top + h * 0.24f),
                    size = Size(w * 0.27f, h * 0.52f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawCircle(
                    color = if (isSunk) Color(0xFF7F1D1D) else Color(0xFF38BDF8),
                    radius = h * 0.08f,
                    center = Offset(left + w * 0.45f, midY)
                )
                drawTurret(Offset(left + w * 0.71f, midY), h * 0.15f, 1f, metalLight, superDark)
            }
            BattleshipShipType.SUBMARINE -> {
                // Dive planes (hydroplanes)
                drawRect(
                    color = superDark,
                    topLeft = Offset(left + w * 0.46f, top + h * 0.05f),
                    size = Size(w * 0.09f, h * 0.90f)
                )
                // Conning tower sail
                drawRoundRect(
                    color = superDark,
                    topLeft = Offset(left + w * 0.40f, top + h * 0.28f),
                    size = Size(w * 0.24f, h * 0.44f),
                    cornerRadius = CornerRadius(h * 0.22f, h * 0.22f)
                )
                drawCircle(
                    color = metalLight.copy(alpha = 0.78f),
                    radius = h * 0.08f,
                    center = Offset(left + w * 0.56f, midY)
                )
            }
            BattleshipShipType.DESTROYER -> {
                // Compact agile bridge & aft helideck pad
                drawRoundRect(
                    color = superDark,
                    topLeft = Offset(left + w * 0.32f, top + h * 0.26f),
                    size = Size(w * 0.26f, h * 0.48f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawTurret(Offset(left + w * 0.70f, midY), h * 0.14f, 1f, metalLight, superDark)
                drawLine(
                    color = if (isSunk) Color(0x55EF4444) else Color(0x88E2E8F0),
                    start = Offset(left + w * 0.13f, top + h * 0.30f),
                    end = Offset(left + w * 0.13f, bottom - h * 0.30f),
                    strokeWidth = 1.4f
                )
            }
        }

        // Scorched battle-damage diagonal striping when sunk
        if (isSunk) {
            val stripeCount = (ship.type.length * 2).coerceAtLeast(3)
            val span = (w * 0.76f) / stripeCount
            for (s in 0 until stripeCount) {
                val sx = left + w * 0.12f + s * span
                drawLine(
                    color = Color(0x55EF4444),
                    start = Offset(sx, top + h * 0.18f),
                    end = Offset(sx + span * 0.6f, bottom - h * 0.18f),
                    strokeWidth = 1.4f
                )
            }
        }
    }
}

private fun buildHullSilhouettePath(
    path: Path,
    type: BattleshipShipType,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    w: Float,
    h: Float,
    midY: Float
): Path = path.apply {
    reset()
    when (type) {
        BattleshipShipType.CARRIER -> {
            moveTo(left + w * 0.04f, top + h * 0.07f)
            lineTo(right - w * 0.07f, top + h * 0.04f)
            lineTo(right, top + h * 0.25f)
            lineTo(right, bottom - h * 0.25f)
            lineTo(right - w * 0.09f, bottom - h * 0.04f)
            lineTo(left + w * 0.04f, bottom - h * 0.07f)
            lineTo(left, bottom - h * 0.26f)
            lineTo(left, top + h * 0.26f)
            close()
        }
        BattleshipShipType.SUBMARINE -> {
            moveTo(left + h * 0.48f, top + h * 0.12f)
            lineTo(right - h * 0.48f, top + h * 0.12f)
            cubicTo(
                right + h * 0.06f, top + h * 0.12f,
                right + h * 0.06f, bottom - h * 0.12f,
                right - h * 0.48f, bottom - h * 0.12f
            )
            lineTo(left + h * 0.48f, bottom - h * 0.12f)
            cubicTo(
                left - h * 0.06f, bottom - h * 0.12f,
                left - h * 0.06f, top + h * 0.12f,
                left + h * 0.48f, top + h * 0.12f
            )
            close()
        }
        else -> {
            val bowLen = (h * 0.72f).coerceAtMost(w * 0.30f)
            moveTo(left + h * 0.18f, top)
            lineTo(right - bowLen, top + h * 0.04f)
            lineTo(right, midY)
            lineTo(right - bowLen, bottom - h * 0.04f)
            lineTo(left + h * 0.18f, bottom)
            lineTo(left, bottom - h * 0.22f)
            lineTo(left, top + h * 0.22f)
            close()
        }
    }
}

private fun DrawScope.drawTurret(
    center: Offset,
    radius: Float,
    barrelDir: Float,
    turretColor: Color,
    barrelColor: Color
) {
    drawLine(
        color = barrelColor,
        start = Offset(center.x, center.y - radius * 0.30f),
        end = Offset(center.x + barrelDir * radius * 1.95f, center.y - radius * 0.30f),
        strokeWidth = (radius * 0.34f).coerceAtLeast(1.6f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = barrelColor,
        start = Offset(center.x, center.y + radius * 0.30f),
        end = Offset(center.x + barrelDir * radius * 1.95f, center.y + radius * 0.30f),
        strokeWidth = (radius * 0.34f).coerceAtLeast(1.6f),
        cap = StrokeCap.Round
    )
    drawCircle(color = turretColor, radius = radius, center = center)
    drawCircle(color = barrelColor, radius = radius, center = center, style = Stroke(width = 1.2f))
    drawCircle(
        color = Color(0x88FFFFFF),
        radius = radius * 0.32f,
        center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f)
    )
}

/**
 * ترسیم میخ سه‌بعدی سفید/عاجی برای شلیک به آب (Miss Peg) با سایه تماسی و حلقه موج آب.
 */
fun DrawScope.drawMissMarker(
    center: Offset,
    cellSize: Float,
    isMini: Boolean = false,
    missSplash: ImageBitmap? = null
) {
    if (!isMini && missSplash != null) {
        val sidePx = (cellSize * 0.88f).roundToInt().coerceAtLeast(4)
        drawCircle(
            color = Color(0x40021526),
            radius = cellSize * 0.34f,
            center = center
        )
        drawImage(
            image = missSplash,
            dstOffset = IntOffset(
                x = (center.x - sidePx / 2f).roundToInt(),
                y = (center.y - sidePx / 2f).roundToInt()
            ),
            dstSize = IntSize(sidePx, sidePx),
            filterQuality = FilterQuality.Medium
        )
        return
    }

    val pegR = cellSize * if (isMini) 0.22f else 0.19f
    if (!isMini) {
        // Outer concentric water ripple ring
        drawCircle(
            color = BattleshipPalette.MissRing.copy(alpha = 0.42f),
            radius = cellSize * 0.33f,
            center = center,
            style = Stroke(width = (cellSize * 0.042f).coerceAtLeast(1.1f))
        )
        drawCircle(
            color = BattleshipPalette.MissRipple.copy(alpha = 0.24f),
            radius = cellSize * 0.25f,
            center = center,
            style = Stroke(width = (cellSize * 0.03f).coerceAtLeast(0.9f))
        )
        // Ground contact shadow
        drawCircle(
            color = Color(0x66020810),
            radius = pegR * 1.05f,
            center = Offset(center.x + pegR * 0.18f, center.y + pegR * 0.28f)
        )
    }

    // 3D shaded ivory plastic peg head
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                BattleshipPalette.MissIvoryTop,
                BattleshipPalette.MissIvoryMid,
                BattleshipPalette.MissIvoryBottom
            ),
            center = Offset(center.x - pegR * 0.3f, center.y - pegR * 0.3f),
            radius = pegR * 1.35f
        ),
        radius = pegR,
        center = center
    )
    if (!isMini) {
        drawCircle(
            color = Color(0x55334155),
            radius = pegR,
            center = center,
            style = Stroke(width = 1f)
        )
        // Specular pearl gleam
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = pegR * 0.34f,
            center = Offset(center.x - pegR * 0.30f, center.y - pegR * 0.30f)
        )
    }
}

/**
 * ترسیم نشانگر آب پاک‌شده اطراف کشتی غرق‌شده.
 */
fun DrawScope.drawClearedWaterDot(center: Offset, cellSize: Float) {
    drawCircle(
        color = Color(0x557DD3FC),
        radius = (cellSize * 0.075f).coerceAtLeast(1.7f),
        center = center
    )
    drawCircle(
        color = Color(0x3338BDF8),
        radius = (cellSize * 0.14f).coerceAtLeast(2.8f),
        center = center,
        style = Stroke(width = 0.9f)
    )
}

/**
 * ترسیم میخ سه‌بعدی درخشان قرمز-نارنجی برای اصابت (Hit Peg) یا نشانگر غرق‌شده (Sunk).
 */
fun DrawScope.drawHitMarker(
    center: Offset,
    cellSize: Float,
    isSunkCell: Boolean,
    isMini: Boolean = false,
    hitExplosion: ImageBitmap? = null
) {
    if (!isMini && hitExplosion != null) {
        val sidePx = (cellSize * if (isSunkCell) 0.86f else 0.96f).roundToInt().coerceAtLeast(4)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (isSunkCell) Color(0x777F1D1D) else Color(0xAAFB923C),
                    Color.Transparent
                ),
                center = center,
                radius = cellSize * 0.48f
            ),
            radius = cellSize * 0.48f,
            center = center
        )
        drawImage(
            image = hitExplosion,
            dstOffset = IntOffset(
                x = (center.x - sidePx / 2f).roundToInt(),
                y = (center.y - sidePx / 2f).roundToInt()
            ),
            dstSize = IntSize(sidePx, sidePx),
            alpha = if (isSunkCell) 0.82f else 1f,
            colorFilter = if (isSunkCell) ColorFilter.tint(Color(0xBB991B1B), androidx.compose.ui.graphics.BlendMode.SrcAtop) else null,
            filterQuality = FilterQuality.Medium
        )
        if (isSunkCell) {
            val d = cellSize * 0.16f
            drawLine(
                color = Color(0xFFFFE4E6),
                start = Offset(center.x - d, center.y - d),
                end = Offset(center.x + d, center.y + d),
                strokeWidth = (cellSize * 0.068f).coerceAtLeast(1.9f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFFE4E6),
                start = Offset(center.x + d, center.y - d),
                end = Offset(center.x - d, center.y + d),
                strokeWidth = (cellSize * 0.068f).coerceAtLeast(1.9f),
                cap = StrokeCap.Round
            )
        }
        return
    }

    val glowR = cellSize * if (isSunkCell) 0.34f else 0.42f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (isSunkCell) Color(0x88EF4444) else Color(0xBBFB923C),
                Color.Transparent
            ),
            center = center,
            radius = glowR
        ),
        radius = glowR,
        center = center
    )

    val pegR = cellSize * if (isMini) 0.25f else 0.24f
    if (!isMini) {
        // Scorched ring & contact shadow
        drawCircle(
            color = BattleshipPalette.HitScorch.copy(alpha = 0.72f),
            radius = pegR * 1.24f,
            center = center
        )
        drawCircle(
            color = Color(0x77020810),
            radius = pegR * 1.05f,
            center = Offset(center.x + pegR * 0.16f, center.y + pegR * 0.25f)
        )
    }

    if (isSunkCell) {
        // Charred crimson-capped sunk peg with crisp X cross-bolt
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFDC2626), Color(0xFF7F1D1D), Color(0xFF3F0E12)),
                center = Offset(center.x - pegR * 0.25f, center.y - pegR * 0.25f),
                radius = pegR * 1.4f
            ),
            radius = pegR * 0.96f,
            center = center
        )
        drawCircle(
            color = Color(0xFFFCA5A5).copy(alpha = 0.85f),
            radius = pegR * 0.96f,
            center = center,
            style = Stroke(width = (cellSize * 0.036f).coerceAtLeast(1f))
        )
        if (!isMini) {
            val d = cellSize * 0.13f
            drawLine(
                color = Color(0xFFFFE4E6),
                start = Offset(center.x - d, center.y - d),
                end = Offset(center.x + d, center.y + d),
                strokeWidth = (cellSize * 0.062f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFFE4E6),
                start = Offset(center.x + d, center.y - d),
                end = Offset(center.x - d, center.y + d),
                strokeWidth = (cellSize * 0.062f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
        }
    } else {
        // Metallic brass/steel collar rim
        if (!isMini) {
            drawCircle(
                color = BattleshipPalette.BrassMid.copy(alpha = 0.9f),
                radius = pegR * 1.06f,
                center = center,
                style = Stroke(width = (cellSize * 0.042f).coerceAtLeast(1.2f))
            )
        }
        // Glowing 3D crimson-orange peg dome
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    BattleshipPalette.HitCore,
                    BattleshipPalette.HitFlame,
                    BattleshipPalette.HitCrimson,
                    Color(0xFF7F1D1D)
                ),
                center = Offset(center.x - pegR * 0.28f, center.y - pegR * 0.28f),
                radius = pegR * 1.4f
            ),
            radius = pegR,
            center = center
        )
        if (!isMini) {
            drawCircle(
                color = Color(0xCCFFFFFF),
                radius = pegR * 0.28f,
                center = Offset(center.x - pegR * 0.28f, center.y - pegR * 0.28f)
            )
        }
    }
}

/**
 * ترسیم نشانگر هدف‌گیری تاکتیکی (Corner Brackets + Crosshair Reticle + Radar Ping Sprite).
 */
fun DrawScope.drawAimingReticle(
    topLeft: Offset,
    cellSize: Float,
    color: Color = BattleshipPalette.GoldAccent,
    radarPing: ImageBitmap? = null
) {
    val pad = cellSize * 0.06f
    val left = topLeft.x + pad
    val top = topLeft.y + pad
    val right = topLeft.x + cellSize - pad
    val bottom = topLeft.y + cellSize - pad
    val cx = topLeft.x + cellSize / 2f
    val cy = topLeft.y + cellSize / 2f
    val corner = (cellSize - pad * 2f) * 0.28f
    val strokeW = (cellSize * 0.065f).coerceIn(1.6f, 2.8f)

    if (radarPing != null) {
        val sidePx = (cellSize * 0.94f).roundToInt().coerceAtLeast(4)
        drawImage(
            image = radarPing,
            dstOffset = IntOffset(
                x = (cx - sidePx / 2f).roundToInt(),
                y = (cy - sidePx / 2f).roundToInt()
            ),
            dstSize = IntSize(sidePx, sidePx),
            alpha = 0.78f,
            filterQuality = FilterQuality.Medium
        )
    } else {
        drawRoundRect(
            color = color.copy(alpha = 0.16f),
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }

    // 4 crisp tactical corner brackets
    drawLine(color, Offset(left, top), Offset(left + corner, top), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, Offset(left, top), Offset(left, top + corner), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, Offset(right, top), Offset(right - corner, top), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, Offset(right, top), Offset(right, top + corner), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, Offset(left, bottom), Offset(left + corner, bottom), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, Offset(left, bottom), Offset(left, bottom - corner), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, Offset(right, bottom), Offset(right - corner, bottom), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, Offset(right, bottom), Offset(right, bottom - corner), strokeWidth = strokeW, cap = StrokeCap.Round)

    if (radarPing == null) {
        drawCircle(
            color = color.copy(alpha = 0.9f),
            radius = cellSize * 0.17f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4f)
        )
    }
}

/**
 * سیلوئت مینیاتوری کشتی برای نوار وضعیت ناوگان و داک چیدمان.
 */
@Composable
fun NavalShipSilhouette(
    type: BattleshipShipType,
    isSunk: Boolean = false,
    accentTint: Color? = null,
    modifier: Modifier = Modifier
) {
    val scratch = remember { BattleshipDrawScratch() }
    Canvas(modifier = modifier) {
        val h = size.height
        val w = size.width
        val padX = 1.5f
        val padY = 1f
        val left = padX
        val top = padY
        val right = (w - padX).coerceAtLeast(left + 4f)
        val bottom = (h - padY).coerceAtLeast(top + 3f)
        val effW = right - left
        val effH = bottom - top
        val midY = (top + bottom) * 0.5f

        val path = buildHullSilhouettePath(
            path = scratch.hullPath,
            type = type,
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            w = effW,
            h = effH,
            midY = midY
        )

        val fill = when {
            isSunk -> Color(0xFF3E181B)
            accentTint != null -> accentTint.copy(alpha = 0.85f)
            else -> BattleshipPalette.SteelHullLight
        }
        val stroke = when {
            isSunk -> BattleshipPalette.SunkOutline.copy(alpha = 0.85f)
            accentTint != null -> Color.White.copy(alpha = 0.85f)
            else -> BattleshipPalette.TextIce.copy(alpha = 0.9f)
        }

        drawPath(path = path, color = fill)
        drawPath(path = path, color = stroke, style = Stroke(width = 1.1f))

        // Tiny bridge tick
        drawRoundRect(
            color = if (isSunk) Color(0x99EF4444) else Color(0xCC0F172A),
            topLeft = Offset(left + effW * 0.40f, top + effH * 0.24f),
            size = Size(effW * 0.18f, effH * 0.52f),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )

        if (isSunk) {
            drawLine(
                color = Color(0xFFFCA5A5),
                start = Offset(left + 1f, top + 1f),
                end = Offset(right - 1f, bottom - 1f),
                strokeWidth = 1.4f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * نوار وضعیت بدنه ناوگان (Fleet Hull Status Tracker) با سیلوئت کشتی‌های باقی‌مانده/غرق‌شده
 * و شمارنده ایزوله‌شده BiDi (`\u20663/5\u2069`).
 */
@Composable
fun BattleshipFleetTracker(
    labelFa: String,
    fleetTypes: List<BattleshipShipType>,
    sunkTypes: List<BattleshipShipType>,
    aliveTint: Color,
    compact: Boolean = false,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val aliveCount = (fleetTypes.size - sunkTypes.size).coerceAtLeast(0)
    val countToken = battleshipBidiIsolate("${PersianDigits.format(aliveCount)}/${PersianDigits.format(fleetTypes.size)}")

    val shipStatuses = remember(fleetTypes, sunkTypes) {
        val remaining = sunkTypes.groupingBy { it }.eachCount().toMutableMap()
        fleetTypes.map { type ->
            val rem = remaining[type] ?: 0
            if (rem > 0) {
                remaining[type] = rem - 1
                type to true
            } else {
                type to false
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xCC061E31),
        border = BorderStroke(0.9.dp, aliveTint.copy(alpha = 0.42f)),
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (compact) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$labelFa $countToken",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = aliveTint,
                    maxLines = 1
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    shipStatuses.forEach { (type, isSunk) ->
                        val wDp = (type.length * 4.2f + 2f).dp
                        NavalShipSilhouette(
                            type = type,
                            isSunk = isSunk,
                            accentTint = if (isSunk) null else aliveTint,
                            modifier = Modifier.size(width = wDp, height = 7.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = labelFa,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = BattleshipPalette.TextIce,
                        maxLines = 1
                    )
                    Text(
                        text = countToken,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = aliveTint,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    shipStatuses.forEach { (type, isSunk) ->
                        NavalShipSilhouette(
                            type = type,
                            isSunk = isSunk,
                            accentTint = if (isSunk) null else aliveTint,
                            modifier = Modifier
                                .weight(type.length.toFloat())
                                .height(10.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class NavalCommanderStats(
    val name: String,
    val shotsFired: Int,
    val hits: Int,
    val accuracyPercent: Int,
    val shipsSunk: Int,
    val totalShips: Int,
    val isWinner: Boolean
)

private fun computeCommanderStats(state: BattleshipMatchState, playerId: PlayerId): NavalCommanderStats {
    val oppId = state.opponentOf(playerId)
    val oppBoard = oppId?.let { state.boardOf(it) }
    val shotsFired = oppBoard?.incomingShots?.values?.count {
        it == CellShotState.MISS || it == CellShotState.HIT || it == CellShotState.SUNK
    } ?: 0
    val hits = oppBoard?.incomingShots?.values?.count {
        it == CellShotState.HIT || it == CellShotState.SUNK
    } ?: 0
    val accuracy = if (shotsFired > 0) ((hits * 100) / shotsFired).coerceIn(0, 100) else 0
    return NavalCommanderStats(
        name = state.displayNameOf(playerId),
        shotsFired = shotsFired,
        hits = hits,
        accuracyPercent = accuracy,
        shipsSunk = oppBoard?.sunkShips?.size ?: 0,
        totalShips = state.config.variant.fleetTypes.size,
        isWinner = state.winnerPlayerId == playerId
    )
}

/**
 * پنجره پایان نبرد فشرده و سازگار با Landscape (هم‌تراز با کهربا فاز ۶۷ و دبرنا فاز ۶۹):
 * نمایش آمار دقیق نبرد دریایی (شلیک، اصابت، دقت٪، غرق‌شده با ایزوله‌سازی BiDi)
 * و دکمه‌های کنار هم «دست دوباره» و «خروج».
 */
@Composable
fun BattleshipVictoryDialog(
    state: BattleshipMatchState,
    ownId: PlayerId,
    isPassAndPlay: Boolean,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winnerId = state.winnerPlayerId
    val winnerName = winnerId?.let { state.displayNameOf(it) } ?: "—"
    val didWin = winnerId == ownId
    val p1Stats = remember(state) { computeCommanderStats(state, state.playerOneId) }
    val p2Stats = remember(state) { computeCommanderStats(state, state.playerTwoId) }
    val borderColor = when {
        isPassAndPlay || didWin -> BattleshipPalette.GoldAccent
        else -> Color(0xFFEF4444)
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(min = 290.dp, max = 520.dp)
                    .testTag("battleship_finished_dialog"),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xF7081C2E),
                border = BorderStroke(2.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header crest + winner banner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (didWin || isPassAndPlay) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_bs_sunk_medal),
                                contentDescription = null,
                                modifier = Modifier.size(44.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(borderColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Anchor,
                                    contentDescription = null,
                                    tint = borderColor,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = when {
                                    isPassAndPlay -> "پیروزی $winnerName!"
                                    didWin -> "پیروزی در نبرد دریایی!"
                                    else -> "شکست ناوگان"
                                },
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                color = if (didWin || isPassAndPlay) BattleshipPalette.GoldAccent else Color(0xFFFCA5A5),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.finishReasonFa ?: "نبرد به پایان رسید.",
                                fontSize = 10.sp,
                                color = BattleshipPalette.TextMist,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Side-by-side commander battle telemetry cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CommanderStatsCard(
                            stats = p1Stats,
                            modifier = Modifier.weight(1f)
                        )
                        CommanderStatsCard(
                            stats = p2Stats,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Side-by-side "دست دوباره" + "خروج" buttons matching Kahroba Phase 67 & Daberna Phase 69
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BeveledGameButton(
                            text = "دست دوباره",
                            icon = Icons.Filled.Refresh,
                            topColor = BattleshipPalette.SonarGreen,
                            bottomLipColor = BattleshipPalette.SonarGreenDeep,
                            cornerRadius = 11.dp,
                            lipDepth = 4.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("battleship_victory_rematch_btn"),
                            onClick = onRematch
                        )
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = BattleshipPalette.SlateCard,
                            border = BorderStroke(1.2.dp, BattleshipPalette.SlateBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable(onClick = onExit)
                                .testTag("battleship_victory_exit_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "خروج",
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommanderStatsCard(
    stats: NavalCommanderStats,
    modifier: Modifier = Modifier
) {
    val accent = if (stats.isWinner) BattleshipPalette.GoldAccent else BattleshipPalette.TextCyan
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (stats.isWinner) Color(0x2EF5C453) else Color(0xFF0A263E),
        border = BorderStroke(
            width = if (stats.isWinner) 1.4.dp else 0.9.dp,
            color = if (stats.isWinner) BattleshipPalette.GoldAccent.copy(alpha = 0.85f) else Color(0x387DD3FC)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = if (stats.isWinner) "🏆 ${stats.name}" else stats.name,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            StatTelemetryRow(
                label = "شلیک",
                value = battleshipBidiIsolate(PersianDigits.format(stats.shotsFired))
            )
            StatTelemetryRow(
                label = "اصابت",
                value = battleshipBidiIsolate(PersianDigits.format(stats.hits))
            )
            StatTelemetryRow(
                label = "دقت",
                value = battleshipBidiIsolate("${PersianDigits.format(stats.accuracyPercent)}%")
            )
            StatTelemetryRow(
                label = "غرق‌شده",
                value = battleshipBidiIsolate("${PersianDigits.format(stats.shipsSunk)}/${PersianDigits.format(stats.totalShips)}"),
                valueColor = if (stats.isWinner) BattleshipPalette.GoldAccent else BattleshipPalette.TextCyan
            )
        }
    }
}

@Composable
private fun StatTelemetryRow(
    label: String,
    value: String,
    valueColor: Color = BattleshipPalette.TextIce
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = BattleshipPalette.TextMist.copy(alpha = 0.86f),
            maxLines = 1
        )
        Text(
            text = value,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = valueColor,
            maxLines = 1
        )
    }
}
