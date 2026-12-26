package com.example.ui.battleship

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
import com.example.game.battleship.BattleshipShipType
import com.example.game.battleship.PlacedShip
import com.example.game.battleship.ShipOrientation
import kotlin.math.sin

/**
 * رنگ‌های تاکتیکی و دریایی «نبرد دریایی».
 */
object BattleshipPalette {
    val DeepOceanTop = Color(0xFF041727)
    val DeepOceanMid = Color(0xFF082E49)
    val DeepOceanBottom = Color(0xFF041928)
    val GridLine = Color(0x4567E8F9)
    val GridBorder = Color(0xFF38BDF8)
    val SteelDeck = Color(0xFF64748B)
    val SteelHull = Color(0xFF475569)
    val SteelHighlight = Color(0xFFCBD5E1)
    val SteelDark = Color(0xFF1E293B)
    val SunkHull = Color(0xFF2B1C1E)
    val SunkOutline = Color(0xFFEF4444)
    val WakeFoam = Color(0x66BAE6FD)
    val HitFlame = Color(0xFFF97316)
    val HitCore = Color(0xFFFDE047)
    val HitCrimson = Color(0xFFEF4444)
    val MissRipple = Color(0xFFE0F2FE)
    val MissRing = Color(0xFF38BDF8)
    val SonarEmerald = Color(0xFF22D3EE)
    val SonarGreen = Color(0xFF10B981)
    val ValidGreen = Color(0x8810B981)
    val InvalidRed = Color(0x99EF4444)
    val GoldAccent = Color(0xFFF5C453)
}

/**
 * ترسیم پس‌زمینه اقیانوسی عمق‌دار با خطوط موج متحرک ملایم و قاب قطب‌نمای فولادی.
 */
fun DrawScope.drawOceanGridBackdrop(
    wavePhase: Float,
    gridSize: Int,
    highlightRadar: Boolean = false
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF082B47),
                Color(0xFF0B3C61),
                Color(0xFF062640)
            )
        )
    )

    // Subtle moving wave shimmer bands
    val bandCount = 6
    for (i in 0 until bandCount) {
        val baseY = (size.height / bandCount) * (i + 0.5f)
        val path = Path()
        val steps = 16
        for (s in 0..steps) {
            val x = (size.width / steps) * s
            val y = baseY + sin((s * 0.65f + wavePhase * 6.28318f + i * 1.1f).toDouble()).toFloat() * 4.5f
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = if (highlightRadar) Color(0x1E22D3EE) else Color(0x18BAE6FD),
            style = Stroke(width = 1.6f, cap = StrokeCap.Round)
        )
    }

    // Subtle sonar glow radial highlight
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (highlightRadar) Color(0x3610B981) else Color(0x2838BDF8),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.45f),
            radius = size.minDimension * 0.65f
        ),
        radius = size.minDimension * 0.65f,
        center = Offset(size.width * 0.5f, size.height * 0.45f)
    )

    // Crisp grid lines
    val cellW = size.width / gridSize
    val cellH = size.height / gridSize
    for (i in 0..gridSize) {
        val x = i * cellW
        val y = i * cellH
        drawLine(
            color = BattleshipPalette.GridLine,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = if (i == 0 || i == gridSize) 2.2f else 1f
        )
        drawLine(
            color = BattleshipPalette.GridLine,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = if (i == 0 || i == gridSize) 2.2f else 1f
        )
    }
}

/**
 * ترسیم بدنه فولادی و باجزئیات کشتی جنگی از نمای بالا (Top-Down Vector Warship).
 */
fun DrawScope.drawWarshipHull(
    ship: PlacedShip,
    cellSize: Float,
    isSunk: Boolean = false,
    isGhost: Boolean = false,
    ghostValid: Boolean = true,
    isMini: Boolean = false
) {
    val startX = ship.col * cellSize
    val startY = ship.row * cellSize
    val lengthPx = ship.type.length * cellSize
    val beamPx = cellSize

    val pad = (cellSize * 0.11f).coerceAtLeast(1.5f)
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

        val hullColor = when {
            isGhost -> if (ghostValid) Color(0x9910B981) else Color(0xAAEF4444)
            isSunk -> BattleshipPalette.SunkHull
            ship.type == BattleshipShipType.SUBMARINE -> Color(0xFF334155)
            else -> BattleshipPalette.SteelHull
        }
        val deckColor = when {
            isGhost -> if (ghostValid) Color(0xAA34D399) else Color(0xBBF87171)
            isSunk -> Color(0xFF432326)
            ship.type == BattleshipShipType.CARRIER -> Color(0xFF4B5563)
            ship.type == BattleshipShipType.SUBMARINE -> Color(0xFF475569)
            else -> BattleshipPalette.SteelDeck
        }
        val outlineColor = when {
            isGhost -> if (ghostValid) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
            isSunk -> BattleshipPalette.SunkOutline
            else -> BattleshipPalette.SteelHighlight.copy(alpha = 0.85f)
        }

        // Soft wake foam glow under intact vessels
        if (!isSunk && !isGhost && !isMini) {
            drawRoundRect(
                color = BattleshipPalette.WakeFoam.copy(alpha = 0.25f),
                topLeft = Offset(left - pad * 0.5f, top - pad * 0.4f),
                size = Size(w + pad, h + pad * 0.8f),
                cornerRadius = CornerRadius(h * 0.55f, h * 0.55f)
            )
        }

        // Hull silhouette tailored to ship class
        val hullPath = Path().apply {
            when (ship.type) {
                BattleshipShipType.CARRIER -> {
                    moveTo(left + w * 0.04f, top + h * 0.08f)
                    lineTo(right - w * 0.06f, top + h * 0.04f)
                    lineTo(right, top + h * 0.28f)
                    lineTo(right, bottom - h * 0.28f)
                    lineTo(right - w * 0.08f, bottom - h * 0.04f)
                    lineTo(left + w * 0.04f, bottom - h * 0.08f)
                    lineTo(left, bottom - h * 0.26f)
                    lineTo(left, top + h * 0.26f)
                    close()
                }
                BattleshipShipType.SUBMARINE -> {
                    moveTo(left + h * 0.45f, top + h * 0.1f)
                    lineTo(right - h * 0.45f, top + h * 0.1f)
                    cubicTo(right + h * 0.05f, top + h * 0.1f, right + h * 0.05f, bottom - h * 0.1f, right - h * 0.45f, bottom - h * 0.1f)
                    lineTo(left + h * 0.45f, bottom - h * 0.1f)
                    cubicTo(left - h * 0.05f, bottom - h * 0.1f, left - h * 0.05f, top + h * 0.1f, left + h * 0.45f, top + h * 0.1f)
                    close()
                }
                else -> {
                    // Pointed armored bow on right, squared stern on left
                    val bowLen = (h * 0.65f).coerceAtMost(w * 0.28f)
                    moveTo(left + h * 0.18f, top)
                    lineTo(right - bowLen, top)
                    lineTo(right, midY)
                    lineTo(right - bowLen, bottom)
                    lineTo(left + h * 0.18f, bottom)
                    lineTo(left, bottom - h * 0.22f)
                    lineTo(left, top + h * 0.22f)
                    close()
                }
            }
        }

        drawPath(path = hullPath, color = hullColor)
        drawPath(
            path = hullPath,
            color = outlineColor,
            style = Stroke(width = if (isMini) 1.1f else if (isSunk) 2.2f else 1.8f)
        )

        if (isMini) return@rotate

        // Armored inner deck strip
        val deckInset = h * 0.18f
        drawRoundRect(
            color = deckColor,
            topLeft = Offset(left + w * 0.08f, top + deckInset),
            size = Size(w * 0.78f, (h - deckInset * 2f).coerceAtLeast(2f)),
            cornerRadius = CornerRadius(h * 0.2f, h * 0.2f)
        )

        // Superstructure details per vessel type
        val accent = if (isSunk) Color(0xFF991B1B) else Color(0xFF1E293B)
        val metalLight = if (isSunk) Color(0xFF7F1D1D) else Color(0xFFE2E8F0)

        when (ship.type) {
            BattleshipShipType.CARRIER -> {
                // Runway dashed centerline
                val dashStart = left + w * 0.12f
                val dashEnd = right - w * 0.14f
                val dashCount = 7
                val step = (dashEnd - dashStart) / dashCount
                for (d in 0 until dashCount) {
                    if (d % 2 == 0) {
                        drawLine(
                            color = if (isSunk) Color(0x55EF4444) else Color(0xAAF8FAFC),
                            start = Offset(dashStart + d * step, midY),
                            end = Offset(dashStart + (d + 0.65f) * step, midY),
                            strokeWidth = 2f
                        )
                    }
                }
                // Island superstructure
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(left + w * 0.56f, top + h * 0.12f),
                    size = Size(w * 0.18f, h * 0.26f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                // Helipad circle on stern
                drawCircle(
                    color = if (isSunk) Color(0x66EF4444) else Color(0xBBFACC15),
                    radius = h * 0.18f,
                    center = Offset(left + w * 0.18f, midY),
                    style = Stroke(width = 1.6f)
                )
            }
            BattleshipShipType.BATTLESHIP -> {
                // Central armored bridge tower
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(left + w * 0.36f, top + h * 0.22f),
                    size = Size(w * 0.24f, h * 0.56f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // Forward & aft dual gun turrets
                drawTurret(center = Offset(left + w * 0.72f, midY), radius = h * 0.17f, barrelDir = 1f, turretColor = metalLight, barrelColor = accent)
                drawTurret(center = Offset(left + w * 0.22f, midY), radius = h * 0.16f, barrelDir = -1f, turretColor = metalLight, barrelColor = accent)
            }
            BattleshipShipType.CRUISER -> {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(left + w * 0.34f, top + h * 0.26f),
                    size = Size(w * 0.25f, h * 0.48f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawTurret(center = Offset(left + w * 0.71f, midY), radius = h * 0.15f, barrelDir = 1f, turretColor = metalLight, barrelColor = accent)
            }
            BattleshipShipType.SUBMARINE -> {
                // Conning tower sail + dive fins
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(left + w * 0.44f, top + h * 0.28f),
                    size = Size(w * 0.22f, h * 0.44f),
                    cornerRadius = CornerRadius(h * 0.22f, h * 0.22f)
                )
                drawCircle(
                    color = metalLight.copy(alpha = 0.7f),
                    radius = h * 0.08f,
                    center = Offset(left + w * 0.58f, midY)
                )
            }
            BattleshipShipType.DESTROYER -> {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(left + w * 0.32f, top + h * 0.28f),
                    size = Size(w * 0.26f, h * 0.44f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawTurret(center = Offset(left + w * 0.70f, midY), radius = h * 0.14f, barrelDir = 1f, turretColor = metalLight, barrelColor = accent)
            }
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
        start = Offset(center.x, center.y - radius * 0.28f),
        end = Offset(center.x + barrelDir * radius * 1.9f, center.y - radius * 0.28f),
        strokeWidth = (radius * 0.32f).coerceAtLeast(1.6f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = barrelColor,
        start = Offset(center.x, center.y + radius * 0.28f),
        end = Offset(center.x + barrelDir * radius * 1.9f, center.y + radius * 0.28f),
        strokeWidth = (radius * 0.32f).coerceAtLeast(1.6f),
        cap = StrokeCap.Round
    )
    drawCircle(color = turretColor, radius = radius, center = center)
    drawCircle(color = barrelColor, radius = radius, center = center, style = Stroke(width = 1.2f))
}

/**
 * ترسیم نشانگر شلیک به آب (Miss Ripple).
 */
fun DrawScope.drawMissMarker(center: Offset, cellSize: Float) {
    drawCircle(
        color = BattleshipPalette.MissRing.copy(alpha = 0.45f),
        radius = cellSize * 0.26f,
        center = center,
        style = Stroke(width = (cellSize * 0.055f).coerceAtLeast(1.4f))
    )
    drawCircle(
        color = BattleshipPalette.MissRipple.copy(alpha = 0.85f),
        radius = cellSize * 0.11f,
        center = center
    )
}

/**
 * ترسیم نشانگر آب پاک‌شده اطراف کشتی غرق‌شده.
 */
fun DrawScope.drawClearedWaterDot(center: Offset, cellSize: Float) {
    drawCircle(
        color = Color(0x667DD3FC),
        radius = (cellSize * 0.075f).coerceAtLeast(1.8f),
        center = center
    )
}

/**
 * ترسیم نشانگر اصابت آتشین (Hit Flame Peg).
 */
fun DrawScope.drawHitMarker(center: Offset, cellSize: Float, isSunkCell: Boolean) {
    val glowR = cellSize * if (isSunkCell) 0.30f else 0.38f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (isSunkCell) Color(0x88EF4444) else Color(0xAAFB923C),
                Color.Transparent
            ),
            center = center,
            radius = glowR
        ),
        radius = glowR,
        center = center
    )
    if (isSunkCell) {
        val d = cellSize * 0.19f
        drawLine(
            color = Color(0xFFFCA5A5),
            start = Offset(center.x - d, center.y - d),
            end = Offset(center.x + d, center.y + d),
            strokeWidth = (cellSize * 0.075f).coerceAtLeast(2f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFCA5A5),
            start = Offset(center.x + d, center.y - d),
            end = Offset(center.x - d, center.y + d),
            strokeWidth = (cellSize * 0.075f).coerceAtLeast(2f),
            cap = StrokeCap.Round
        )
    } else {
        drawCircle(
            color = BattleshipPalette.HitCrimson,
            radius = cellSize * 0.22f,
            center = center
        )
        drawCircle(
            color = BattleshipPalette.HitFlame,
            radius = cellSize * 0.15f,
            center = center
        )
        drawCircle(
            color = BattleshipPalette.HitCore,
            radius = cellSize * 0.07f,
            center = center
        )
    }
}

/**
 * ترسیم نشانگر هدف‌گیری تاکتیکی (Crosshair Reticle).
 */
fun DrawScope.drawAimingReticle(topLeft: Offset, cellSize: Float, color: Color = BattleshipPalette.GoldAccent) {
    val pad = cellSize * 0.08f
    val r = cellSize * 0.32f
    val cx = topLeft.x + cellSize / 2f
    val cy = topLeft.y + cellSize / 2f
    drawRoundRect(
        color = color.copy(alpha = 0.22f),
        topLeft = Offset(topLeft.x + pad, topLeft.y + pad),
        size = Size(cellSize - pad * 2f, cellSize - pad * 2f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(topLeft.x + pad, topLeft.y + pad),
        size = Size(cellSize - pad * 2f, cellSize - pad * 2f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 2.2f)
    )
    drawCircle(
        color = color,
        radius = r * 0.58f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.6f)
    )
}
