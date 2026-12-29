package com.example.ui.mensch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschConstants
import com.example.ui.motion.drawTurnedPawn3D
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * پالت رنگ غنی و گرم رومیزی منچ (یاقوتی، یاقوت کبود، زمردی، کهربایی).
 */
internal fun menschRichPrimary(color: MenschColor): Color = when (color) {
    MenschColor.RED -> Color(0xFFD62839)
    MenschColor.BLUE -> Color(0xFF2058D6)
    MenschColor.GREEN -> Color(0xFF159447)
    MenschColor.YELLOW -> Color(0xFFE5A408)
}

internal fun menschRichDark(color: MenschColor): Color = when (color) {
    MenschColor.RED -> Color(0xFF7D111C)
    MenschColor.BLUE -> Color(0xFF103080)
    MenschColor.GREEN -> Color(0xFF0A5226)
    MenschColor.YELLOW -> Color(0xFF8A5D03)
}

internal fun menschRichHighlight(color: MenschColor): Color = when (color) {
    MenschColor.RED -> Color(0xFFFF7A85)
    MenschColor.BLUE -> Color(0xFF78A9FF)
    MenschColor.GREEN -> Color(0xFF63E69A)
    MenschColor.YELLOW -> Color(0xFFFFE57F)
}

/**
 * کش سبک ۴ اسپرایت مهره سه‌بعدی، تاج مرکزی، ستاره امن و انفجار ضربه منچ.
 */
internal class MenschSpritePack(
    val pawnByColor: Map<MenschColor, ImageBitmap>,
    val centerCrown: ImageBitmap,
    val safeStar: ImageBitmap,
    val captureBurst: ImageBitmap
)

@Composable
internal fun rememberMenschSpritePack(): MenschSpritePack {
    val resources = LocalContext.current.resources
    return remember(resources) {
        MenschSpritePack(
            pawnByColor = mapOf(
                MenschColor.RED to ImageBitmap.imageResource(resources, R.drawable.ic_mensch_pawn_red),
                MenschColor.BLUE to ImageBitmap.imageResource(resources, R.drawable.ic_mensch_pawn_blue),
                MenschColor.GREEN to ImageBitmap.imageResource(resources, R.drawable.ic_mensch_pawn_green),
                MenschColor.YELLOW to ImageBitmap.imageResource(resources, R.drawable.ic_mensch_pawn_yellow)
            ),
            centerCrown = ImageBitmap.imageResource(resources, R.drawable.ic_mensch_center_crown),
            safeStar = ImageBitmap.imageResource(resources, R.drawable.ic_mensch_safe_star),
            captureBurst = ImageBitmap.imageResource(resources, R.drawable.ic_mensch_capture_burst)
        )
    }
}

/**
 * لایه ایستا و تماماً کش‌شده‌ی صفحه چوب گردو و لاکی منچ ایرانی (`drawWithCache`).
 * صفر تخصیص حافظه هنگام انیمیشن پرش مهره‌ها و چرخش تاس!
 */
@Composable
internal fun MenschStaticBoardCanvas(
    trackCoords: List<Pair<Float, Float>>,
    homeYardSlots: Map<MenschColor, List<Pair<Float, Float>>>,
    finishLaneCoords: Map<MenschColor, List<Pair<Float, Float>>>,
    safeStartSquares: Boolean,
    spritePack: MenschSpritePack,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val side = minOf(size.width, size.height).coerceAtLeast(1f)
                val cell = side / 11f
                val outerCorner = CornerRadius(cell * 0.68f, cell * 0.68f)
                val framePad = cell * 0.24f
                val innerCorner = CornerRadius(cell * 0.48f, cell * 0.48f)
                val boardTopLeft = Offset(framePad, framePad)
                val boardSize = Size(side - framePad * 2f, side - framePad * 2f)
                val center = Offset(side / 2f, side / 2f)

                val woodPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = 0f,
                            right = side,
                            bottom = side,
                            cornerRadius = outerCorner
                        )
                    )
                }
                val woodBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF834F29), Color(0xFF542E15), Color(0xFF2B1509)),
                    start = Offset.Zero,
                    end = Offset(side, side)
                )
                val brassBorderBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFDE68A), Color(0xFFA87828), Color(0xFFD9AA4D), Color(0xFF7D5315)),
                    start = Offset.Zero,
                    end = Offset(side, side)
                )
                val ivoryFieldBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFDF4), Color(0xFFF4E7CA), Color(0xFFE4CFA8)),
                    center = center,
                    radius = side * 0.70f
                )
                val cornerInsetStroke = Stroke(width = (cell * 0.065f).coerceIn(1.8f, 3.8f))
                val fineBrassStroke = Stroke(width = (cell * 0.025f).coerceIn(0.8f, 1.5f))

                // Cache brass corner rivets
                val rivetOff = framePad * 0.56f
                val rivetR = (cell * 0.062f).coerceIn(2f, 4.4f)
                val rivets = listOf(
                    Offset(rivetOff, rivetOff),
                    Offset(side - rivetOff, rivetOff),
                    Offset(rivetOff, side - rivetOff),
                    Offset(side - rivetOff, side - rivetOff)
                ).map { pt ->
                    pt to Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF3B0), Color(0xFFD9A441), Color(0xFF7A4D10)),
                        center = Offset(pt.x - rivetR * 0.25f, pt.y - rivetR * 0.25f),
                        radius = rivetR * 1.45f
                    )
                }

                // Cache Persian Shamseh center hub paths & brushes
                val hubLeft = 4.66f * cell
                val hubTop = 4.66f * cell
                val hubRight = 6.34f * cell
                val hubBottom = 6.34f * cell
                val hubCorner = CornerRadius(cell * 0.24f, cell * 0.24f)
                val hubPath = Path().apply {
                    addRoundRect(RoundRect(hubLeft, hubTop, hubRight, hubBottom, hubCorner))
                }
                val hubTriangles = listOf(
                    Triple(
                        Path().apply {
                            moveTo(hubLeft, hubTop); lineTo(hubLeft, hubBottom); lineTo(center.x, center.y); close()
                        },
                        Brush.linearGradient(
                            colors = listOf(menschRichPrimary(MenschColor.RED), menschRichDark(MenschColor.RED)),
                            start = Offset(hubLeft, hubTop),
                            end = center
                        ),
                        MenschColor.RED
                    ),
                    Triple(
                        Path().apply {
                            moveTo(hubLeft, hubTop); lineTo(hubRight, hubTop); lineTo(center.x, center.y); close()
                        },
                        Brush.linearGradient(
                            colors = listOf(menschRichPrimary(MenschColor.BLUE), menschRichDark(MenschColor.BLUE)),
                            start = Offset(hubLeft, hubTop),
                            end = center
                        ),
                        MenschColor.BLUE
                    ),
                    Triple(
                        Path().apply {
                            moveTo(hubRight, hubTop); lineTo(hubRight, hubBottom); lineTo(center.x, center.y); close()
                        },
                        Brush.linearGradient(
                            colors = listOf(menschRichPrimary(MenschColor.GREEN), menschRichDark(MenschColor.GREEN)),
                            start = Offset(hubRight, hubTop),
                            end = center
                        ),
                        MenschColor.GREEN
                    ),
                    Triple(
                        Path().apply {
                            moveTo(hubLeft, hubBottom); lineTo(hubRight, hubBottom); lineTo(center.x, center.y); close()
                        },
                        Brush.linearGradient(
                            colors = listOf(menschRichPrimary(MenschColor.YELLOW), menschRichDark(MenschColor.YELLOW)),
                            start = Offset(hubLeft, hubBottom),
                            end = center
                        ),
                        MenschColor.YELLOW
                    )
                )
                val medallionR = cell * 0.44f
                val medallionBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF7C2), Color(0xFFF0BE45), Color(0xFF8F5E0E)),
                    center = Offset(center.x - medallionR * 0.25f, center.y - medallionR * 0.25f),
                    radius = medallionR * 1.4f
                )

                // Cache yard data
                val yards = listOf(
                    YardCache(MenschColor.RED, 0f, 0f, cell, homeYardSlots.getValue(MenschColor.RED)),
                    YardCache(MenschColor.BLUE, 7f, 0f, cell, homeYardSlots.getValue(MenschColor.BLUE)),
                    YardCache(MenschColor.GREEN, 7f, 7f, cell, homeYardSlots.getValue(MenschColor.GREEN)),
                    YardCache(MenschColor.YELLOW, 0f, 7f, cell, homeYardSlots.getValue(MenschColor.YELLOW))
                )

                // Cache track nodes
                val entryColors = mapOf(
                    MenschColor.RED.entryTrackIndex to MenschColor.RED,
                    MenschColor.BLUE.entryTrackIndex to MenschColor.BLUE,
                    MenschColor.GREEN.entryTrackIndex to MenschColor.GREEN,
                    MenschColor.YELLOW.entryTrackIndex to MenschColor.YELLOW
                )
                val finishEntryPointers = mapOf(
                    39 to MenschColor.RED,
                    9 to MenschColor.BLUE,
                    19 to MenschColor.GREEN,
                    29 to MenschColor.YELLOW
                )
                val tileRadius = cell * 0.385f
                val trackNodes = trackCoords.mapIndexed { idx, (gx, gy) ->
                    val c = Offset(gx * cell, gy * cell)
                    val entryColor = entryColors[idx]
                    val pointerColor = finishEntryPointers[idx]
                    val isSafeStar = safeStartSquares && entryColor == null && idx % 10 == 5
                    val fillBrush = if (entryColor != null) {
                        val fill = menschRichPrimary(entryColor)
                        val dark = menschRichDark(entryColor)
                        Brush.radialGradient(
                            colors = listOf(lerp(fill, Color.White, 0.24f), fill, dark),
                            center = Offset(c.x - tileRadius * 0.25f, c.y - tileRadius * 0.25f),
                            radius = tileRadius * 1.48f
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6EEE0), Color(0xFFE2D3B8)),
                            center = Offset(c.x - tileRadius * 0.22f, c.y - tileRadius * 0.25f),
                            radius = tileRadius * 1.38f
                        )
                    }
                    TrackNodeCache(
                        center = c,
                        fillBrush = fillBrush,
                        entryColor = entryColor,
                        pointerColor = pointerColor,
                        isSafeStar = isSafeStar,
                        arrowPath = when {
                            entryColor != null -> buildArrowPath(c, tileRadius * 0.56f, entryColor)
                            pointerColor != null -> buildArrowPath(c, tileRadius * 0.48f, pointerColor)
                            else -> null
                        },
                        shieldPath = if (entryColor != null && safeStartSquares) {
                            buildShieldPath(c, tileRadius * 0.58f)
                        } else null,
                        starPath = if (isSafeStar) buildStarPath(c, tileRadius * 0.47f, tileRadius * 0.24f, 8) else null,
                        starShadowPath = if (isSafeStar) {
                            buildStarPath(Offset(c.x + 0.7f, c.y + 1.0f), tileRadius * 0.47f, tileRadius * 0.24f, 8)
                        } else null
                    )
                }

                // Cache finish lane nodes
                val finishLanes = finishLaneCoords.map { (mColor, coords) ->
                    val fill = menschRichPrimary(mColor)
                    val dark = menschRichDark(mColor)
                    val laneR = cell * 0.345f
                    val nodes = coords.mapIndexed { slotIdx, (gx, gy) ->
                        val c = Offset(gx * cell, gy * cell)
                        val progressMix = 0.48f - slotIdx * 0.12f
                        FinishNodeCache(
                            center = c,
                            fillBrush = Brush.radialGradient(
                                colors = listOf(
                                    lerp(fill, Color.White, progressMix.coerceIn(0.12f, 0.52f)),
                                    fill.copy(alpha = 0.92f),
                                    dark
                                ),
                                center = Offset(c.x - laneR * 0.2f, c.y - laneR * 0.25f),
                                radius = laneR * 1.4f
                            )
                        )
                    }
                    FinishLaneCache(
                        color = fill,
                        start = Offset(coords.first().first * cell, coords.first().second * cell),
                        end = Offset(coords.last().first * cell, coords.last().second * cell),
                        nodes = nodes
                    )
                }

                onDrawBehind {
                    // ۱. لبه حجمی سه‌بعدی چوب گردوی پایین صفحه (تخته‌بازی واقعی روی میز)
                    val slabDepth = cell * 0.16f
                    drawRoundRect(
                        color = Color(0x66000000),
                        topLeft = Offset(cell * 0.02f, slabDepth + cell * 0.06f),
                        size = Size(side - cell * 0.04f, side - cell * 0.02f),
                        cornerRadius = outerCorner
                    )
                    drawRoundRect(
                        color = Color(0xFF231107),
                        topLeft = Offset(0f, slabDepth * 0.72f),
                        size = Size(side, side),
                        cornerRadius = outerCorner
                    )

                    // ۲. قاب چوب گردوی صیقلی با رگه‌های چوب
                    drawRoundRect(
                        brush = woodBrush,
                        topLeft = Offset.Zero,
                        size = Size(side, side),
                        cornerRadius = outerCorner
                    )
                    clipPath(woodPath) {
                        for (i in 0 until 16) {
                            val y = side * (i / 16f)
                            drawLine(
                                color = if (i % 2 == 0) Color(0x16FFFFFF) else Color(0x20000000),
                                start = Offset(0f, y),
                                end = Offset(side, y + cell * 0.22f),
                                strokeWidth = cell * 0.042f
                            )
                        }
                    }

                    // لبه‌تراشی روشن و پرچ‌های برنجی چهار گوشه
                    drawRoundRect(
                        color = Color(0x6BFFE2B2),
                        topLeft = Offset(1.5f, 1.5f),
                        size = Size(side - 3f, side - 3f),
                        cornerRadius = outerCorner,
                        style = Stroke(width = 2.0f)
                    )
                    rivets.forEach { (pt, brush) ->
                        drawCircle(
                            color = Color(0x5A000000),
                            radius = rivetR * 1.18f,
                            center = Offset(pt.x + 0.6f, pt.y + 0.9f)
                        )
                        drawCircle(brush = brush, radius = rivetR, center = pt)
                    }

                    // ۳. صفحه عاجی/پارچمنت گرم با نوار برنجی دوبل
                    drawRoundRect(
                        brush = ivoryFieldBrush,
                        topLeft = boardTopLeft,
                        size = boardSize,
                        cornerRadius = innerCorner
                    )
                    drawRoundRect(
                        brush = brassBorderBrush,
                        topLeft = boardTopLeft,
                        size = boardSize,
                        cornerRadius = innerCorner,
                        style = cornerInsetStroke
                    )
                    val innerTrimOff = framePad + cell * 0.08f
                    drawRoundRect(
                        color = Color(0x458A5E1A),
                        topLeft = Offset(innerTrimOff, innerTrimOff),
                        size = Size(side - innerTrimOff * 2f, side - innerTrimOff * 2f),
                        cornerRadius = CornerRadius(cell * 0.42f, cell * 0.42f),
                        style = fineBrassStroke
                    )

                    // ۴. چهار حیاط شروع لاکی و فرورفته
                    yards.forEach { yard -> drawCachedYard(yard, cell) }

                    // ۵. ریل‌های اتصال ظریف بین ۴۰ خانه مسیر
                    for (i in 0 until MenschConstants.TRACK_SIZE) {
                        val (ax, ay) = trackCoords[i]
                        val (bx, by) = trackCoords[(i + 1) % MenschConstants.TRACK_SIZE]
                        val s = Offset(ax * cell, ay * cell)
                        val e = Offset(bx * cell, by * cell)
                        drawLine(
                            color = Color(0xFF7D5D36).copy(alpha = 0.44f),
                            start = s,
                            end = e,
                            strokeWidth = cell * 0.145f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFE0CAA2).copy(alpha = 0.78f),
                            start = s,
                            end = e,
                            strokeWidth = cell * 0.06f,
                            cap = StrokeCap.Round
                        )
                    }

                    // ۶. ۴۰ خانه دایره‌ای مسیر با نشان‌های شروع، سپر امن و ستاره‌های طلایی
                    val nodeStrokeW = (cell * 0.045f).coerceAtLeast(1.4f)
                    val entryStrokeW = (cell * 0.056f).coerceAtLeast(1.7f)
                    trackNodes.forEach { node ->
                        drawCircle(
                            color = Color(0x2C472E14),
                            radius = tileRadius,
                            center = Offset(node.center.x, node.center.y + cell * 0.036f)
                        )
                        drawCircle(brush = node.fillBrush, radius = tileRadius, center = node.center)
                        if (node.entryColor != null) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.90f),
                                radius = tileRadius,
                                center = node.center,
                                style = Stroke(width = entryStrokeW)
                            )
                            if (node.shieldPath != null) {
                                val starPx = (tileRadius * 1.48f).roundToInt().coerceAtLeast(8)
                                drawImage(
                                    image = spritePack.safeStar,
                                    dstOffset = IntOffset(
                                        (node.center.x - starPx / 2f).roundToInt(),
                                        (node.center.y - starPx / 2f).roundToInt()
                                    ),
                                    dstSize = IntSize(starPx, starPx),
                                    alpha = 0.36f
                                )
                                drawPath(
                                    path = node.shieldPath,
                                    color = Color.White.copy(alpha = 0.56f),
                                    style = Stroke(width = 1.4f, join = StrokeJoin.Round)
                                )
                            }
                            node.arrowPath?.let {
                                drawPath(path = it, color = Color.White.copy(alpha = 0.94f))
                            }
                        } else {
                            drawCircle(
                                color = Color(0xFF4E341C),
                                radius = tileRadius,
                                center = node.center,
                                style = Stroke(width = nodeStrokeW)
                            )
                            if (node.pointerColor != null && node.arrowPath != null) {
                                drawPath(path = node.arrowPath, color = menschRichPrimary(node.pointerColor))
                            } else if (node.isSafeStar) {
                                val starPx = (tileRadius * 1.56f).roundToInt().coerceAtLeast(8)
                                drawImage(
                                    image = spritePack.safeStar,
                                    dstOffset = IntOffset(
                                        (node.center.x - starPx / 2f).roundToInt(),
                                        (node.center.y - starPx / 2f).roundToInt()
                                    ),
                                    dstSize = IntSize(starPx, starPx)
                                )
                            }
                        }
                    }

                    // ۷. چهار نردبان/ستون رنگی پایان با کانال فرورفته و پدهای همگرا
                    val laneR = cell * 0.345f
                    finishLanes.forEach { lane ->
                        drawLine(
                            color = lane.color.copy(alpha = 0.28f),
                            start = lane.start,
                            end = lane.end,
                            strokeWidth = cell * 0.64f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.56f),
                            start = lane.start,
                            end = lane.end,
                            strokeWidth = cell * 0.06f,
                            cap = StrokeCap.Round
                        )
                        lane.nodes.forEach { node ->
                            drawCircle(
                                color = Color(0x28000000),
                                radius = laneR,
                                center = Offset(node.center.x, node.center.y + cell * 0.025f)
                            )
                            drawCircle(brush = node.fillBrush, radius = laneR, center = node.center)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f),
                                radius = laneR,
                                center = node.center,
                                style = Stroke(width = nodeStrokeW)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.30f),
                                radius = laneR * 0.30f,
                                center = Offset(node.center.x - laneR * 0.15f, node.center.y - laneR * 0.16f)
                            )
                        }
                    }

                    // ۸. مرکز ۴ مثلثی همگرا + مدال شمسه ایرانی ۸‌پر برنجی و تاج زرین
                    drawRoundRect(
                        color = Color(0x38000000),
                        topLeft = Offset(hubLeft + 1.5f, hubTop + 2.5f),
                        size = Size(hubRight - hubLeft, hubBottom - hubTop),
                        cornerRadius = hubCorner
                    )
                    clipPath(hubPath) {
                        hubTriangles.forEach { (triPath, triBrush, _) ->
                            drawPath(path = triPath, brush = triBrush)
                            drawPath(
                                path = triPath,
                                color = Color.White.copy(alpha = 0.82f),
                                style = Stroke(width = 1.5f, join = StrokeJoin.Round)
                            )
                        }
                    }
                    drawRoundRect(
                        color = Color(0xFF6B4812),
                        topLeft = Offset(hubLeft, hubTop),
                        size = Size(hubRight - hubLeft, hubBottom - hubTop),
                        cornerRadius = hubCorner,
                        style = Stroke(width = 2.0f)
                    )
                    drawCircle(
                        color = Color(0xFF4A2E08),
                        radius = medallionR * 1.18f,
                        center = Offset(center.x + 1f, center.y + 2f)
                    )
                    drawCircle(
                        brush = medallionBrush,
                        radius = medallionR * 1.06f,
                        center = center,
                        alpha = 0.35f
                    )
                    val crownPx = (cell * 1.44f).roundToInt().coerceAtLeast(16)
                    drawImage(
                        image = spritePack.centerCrown,
                        dstOffset = IntOffset(
                            (center.x - crownPx / 2f).roundToInt(),
                            (center.y - crownPx / 2f).roundToInt()
                        ),
                        dstSize = IntSize(crownPx, crownPx)
                    )
                }
            }
    )
}

private class YardCache(
    val color: MenschColor,
    startCol: Float,
    startRow: Float,
    cell: Float,
    slots: List<Pair<Float, Float>>
) {
    val primary = menschRichPrimary(color)
    val dark = menschRichDark(color)
    val highlight = menschRichHighlight(color)
    val inset = cell * 0.26f
    val topLeft = Offset(startCol * cell + inset, startRow * cell + inset)
    val boxSize = Size(4f * cell - inset * 2f, 4f * cell - inset * 2f)
    val corner = CornerRadius(cell * 0.48f, cell * 0.48f)
    val outerBrush = Brush.linearGradient(
        colors = listOf(lerp(primary, highlight, 0.28f), primary, dark),
        start = topLeft,
        end = Offset(topLeft.x + boxSize.width, topLeft.y + boxSize.height)
    )
    val sheenBrush = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
        startY = topLeft.y,
        endY = topLeft.y + boxSize.height * 0.36f
    )
    val innerPad = cell * 0.34f
    val innerTopLeft = Offset(topLeft.x + innerPad, topLeft.y + innerPad)
    val innerSize = Size(boxSize.width - innerPad * 2f, boxSize.height - innerPad * 2f)
    val innerCorner = CornerRadius(cell * 0.34f, cell * 0.34f)
    val innerBrush = Brush.radialGradient(
        colors = listOf(Color(0xFFFFFDF7), Color(0xFFF3E9D2)),
        center = Offset(innerTopLeft.x + innerSize.width / 2f, innerTopLeft.y + innerSize.height / 2f),
        radius = innerSize.width * 0.72f
    )
    val slotRadius = cell * 0.42f
    val slotCenters = slots.map { (gx, gy) ->
        val c = Offset(gx * cell, gy * cell)
        c to Brush.radialGradient(
            colors = listOf(Color(0xFFD3C5AA), Color(0xFFF7F0E0)),
            center = Offset(c.x + slotRadius * 0.14f, c.y + slotRadius * 0.18f),
            radius = slotRadius * 1.15f
        )
    }
}

private fun DrawScope.drawCachedYard(yard: YardCache, cell: Float) {
    drawRoundRect(
        color = Color(0x3A000000),
        topLeft = Offset(yard.topLeft.x + 1.5f, yard.topLeft.y + 3f),
        size = yard.boxSize,
        cornerRadius = yard.corner
    )
    drawRoundRect(
        brush = yard.outerBrush,
        topLeft = yard.topLeft,
        size = yard.boxSize,
        cornerRadius = yard.corner
    )
    drawRoundRect(
        brush = yard.sheenBrush,
        topLeft = Offset(yard.topLeft.x + 2f, yard.topLeft.y + 2f),
        size = Size(yard.boxSize.width - 4f, yard.boxSize.height * 0.34f),
        cornerRadius = yard.corner
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.72f),
        topLeft = yard.topLeft,
        size = yard.boxSize,
        cornerRadius = yard.corner,
        style = Stroke(width = 1.9f)
    )
    drawRoundRect(
        brush = yard.innerBrush,
        topLeft = yard.innerTopLeft,
        size = yard.innerSize,
        cornerRadius = yard.innerCorner
    )
    drawRoundRect(
        color = yard.dark.copy(alpha = 0.48f),
        topLeft = yard.innerTopLeft,
        size = yard.innerSize,
        cornerRadius = yard.innerCorner,
        style = Stroke(width = 1.5f)
    )
    val rimW = (cell * 0.06f).coerceAtLeast(1.8f)
    yard.slotCenters.forEach { (c, brush) ->
        drawCircle(brush = brush, radius = yard.slotRadius, center = c)
        drawCircle(
            color = yard.primary.copy(alpha = 0.80f),
            radius = yard.slotRadius,
            center = c,
            style = Stroke(width = rimW)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = yard.slotRadius * 0.72f,
            center = Offset(c.x - yard.slotRadius * 0.06f, c.y - yard.slotRadius * 0.06f),
            style = Stroke(width = 1.1f)
        )
    }
}

private class TrackNodeCache(
    val center: Offset,
    val fillBrush: Brush,
    val entryColor: MenschColor?,
    val pointerColor: MenschColor?,
    val isSafeStar: Boolean,
    val arrowPath: Path?,
    val shieldPath: Path?,
    val starPath: Path?,
    val starShadowPath: Path?
)

private class FinishNodeCache(
    val center: Offset,
    val fillBrush: Brush
)

private class FinishLaneCache(
    val color: Color,
    val start: Offset,
    val end: Offset,
    val nodes: List<FinishNodeCache>
)

private fun buildArrowPath(center: Offset, radius: Float, color: MenschColor): Path {
    val (dx, dy) = when (color) {
        MenschColor.RED -> 1f to 0f
        MenschColor.BLUE -> 0f to 1f
        MenschColor.GREEN -> -1f to 0f
        MenschColor.YELLOW -> 0f to -1f
    }
    val px = -dy
    val py = dx
    return Path().apply {
        moveTo(center.x + dx * radius, center.y + dy * radius)
        lineTo(center.x - dx * radius * 0.55f + px * radius * 0.65f, center.y - dy * radius * 0.55f + py * radius * 0.65f)
        lineTo(center.x - dx * radius * 0.28f, center.y - dy * radius * 0.28f)
        lineTo(center.x - dx * radius * 0.55f - px * radius * 0.65f, center.y - dy * radius * 0.55f - py * radius * 0.65f)
        close()
    }
}

private fun buildShieldPath(center: Offset, radius: Float): Path = Path().apply {
    moveTo(center.x, center.y - radius)
    lineTo(center.x + radius * 0.78f, center.y - radius * 0.55f)
    lineTo(center.x + radius * 0.62f, center.y + radius * 0.32f)
    lineTo(center.x, center.y + radius)
    lineTo(center.x - radius * 0.62f, center.y + radius * 0.32f)
    lineTo(center.x - radius * 0.78f, center.y - radius * 0.55f)
    close()
}

private fun buildStarPath(center: Offset, outerR: Float, innerR: Float, points: Int): Path {
    val path = Path()
    val total = points * 2
    for (i in 0 until total) {
        val angle = (-Math.PI / 2.0) + (i * Math.PI / points)
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * مهره سه‌بعدی واقعی و براق منچ با اسپرایت اختصاصی WebP، سایه نرم زمینی و حلقه طلایی ضربان انتخاب.
 */
internal fun DrawScope.drawMenschPawnSprite(
    center: Offset,
    cell: Float,
    color: MenschColor,
    pawnBitmap: ImageBitmap,
    isLegal: Boolean,
    legalHaloScale: Float,
    liftPx: Float = 0f,
    scaleMultiplier: Float = 1f
) {
    val spriteSize = cell * 1.12f * scaleMultiplier
    val shadowScale = (1f - (liftPx / (cell * 2.4f)).coerceIn(0f, 0.45f))
    val shadowAlpha = (0.44f - (liftPx / (cell * 4.2f)).coerceIn(0f, 0.26f))
    val footY = center.y + cell * 0.28f

    // حلقه طلایی درخشان دور پایه مهره مجاز (فقط در فاز رسم اجرا می‌شود)
    if (isLegal) {
        val pulseR = cell * 0.42f * legalHaloScale.coerceIn(0.92f, 1.24f)
        val glowTint = lerp(Color(0xFFFDE047), menschRichPrimary(color), 0.18f)
        drawCircle(
            color = glowTint.copy(alpha = 0.30f),
            radius = pulseR * 1.08f,
            center = Offset(center.x, center.y + cell * 0.08f)
        )
        drawCircle(
            color = Color(0xFFFDE047),
            radius = pulseR,
            center = Offset(center.x, center.y + cell * 0.08f),
            style = Stroke(width = (cell * 0.075f).coerceIn(2.0f, 4.0f))
        )
    }

    // سایه بیضی نرم روی تخته که با اوج گرفتن مهره کوچک‌تر و محوتر می‌شود
    val shadowW = spriteSize * 0.60f * shadowScale
    val shadowH = spriteSize * 0.24f * shadowScale
    drawOval(
        color = Color.Black.copy(alpha = shadowAlpha),
        topLeft = Offset(center.x - shadowW / 2f + liftPx * 0.14f, footY - shadowH / 2f + liftPx * 0.06f),
        size = Size(shadowW, shadowH)
    )

    // رسم اسپرایت مهره با لنگربندی در کف پایه (ایستاده و سه‌بعدی روی تخته)
    val dstW = spriteSize.roundToInt().coerceAtLeast(8)
    val dstH = spriteSize.roundToInt().coerceAtLeast(8)
    val dstLeft = (center.x - dstW / 2f).roundToInt()
    val dstTop = (footY - liftPx - dstH * 0.89f).roundToInt()
    drawImage(
        image = pawnBitmap,
        dstOffset = IntOffset(dstLeft, dstTop),
        dstSize = IntSize(dstW, dstH)
    )
}

/**
 * مهره سه‌بعدی خراطی‌شده و براق منچ روی Canvas با استفاده از کامپوننت مشترک [drawTurnedPawn3D].
 */
internal fun DrawScope.drawTurnedTabletopPawn(
    center: Offset,
    cell: Float,
    color: MenschColor,
    isLegal: Boolean,
    legalHaloScale: Float,
    liftPx: Float = 0f,
    scaleMultiplier: Float = 1f
) {
    val pawnSize = cell * 0.88f * scaleMultiplier
    val shadowScale = (1f - (liftPx / (cell * 2.2f)).coerceIn(0f, 0.45f))
    val shadowAlpha = (0.42f - (liftPx / (cell * 4.5f)).coerceIn(0f, 0.25f))
    drawTurnedPawn3D(
        baseCenter = Offset(center.x, center.y + cell * 0.24f),
        pawnSize = pawnSize,
        color = menschRichPrimary(color),
        highlightBorder = isLegal,
        haloPulseScale = legalHaloScale,
        liftPx = liftPx,
        shadowScale = shadowScale,
        shadowAlpha = shadowAlpha
    )
}

/**
 * تاس سه‌بعدی لبه‌دار و عاجی روی میز با گودی نقطه‌ها (یاقوتی برای ۱ و آبنوس تیره برای ۲ تا ۶).
 */
@Composable
internal fun RealisticTabletopDieFace(
    value: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val depth = h * 0.11f
        val faceSize = Size(w - 2f, h - depth - 2f)
        val corner = CornerRadius(w * 0.22f, w * 0.22f)

        drawRoundRect(
            color = Color(0x45000000),
            topLeft = Offset(2f, depth + 2f),
            size = faceSize,
            cornerRadius = corner
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFCBBBA0), Color(0xFF9E8A6A)),
                startY = faceSize.height * 0.6f,
                endY = h
            ),
            topLeft = Offset(1f, depth),
            size = faceSize,
            cornerRadius = corner
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF8F2E4), Color(0xFFEAE0CA)),
                start = Offset.Zero,
                end = Offset(faceSize.width, faceSize.height)
            ),
            topLeft = Offset(1f, 1f),
            size = faceSize,
            cornerRadius = corner
        )
        drawRoundRect(
            color = Color(0xFFCCB074),
            topLeft = Offset(1f, 1f),
            size = faceSize,
            cornerRadius = corner,
            style = Stroke(width = 1.5f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.72f),
            topLeft = Offset(3.5f, 3.5f),
            size = Size(faceSize.width - 5f, faceSize.height - 5f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
            style = Stroke(width = 1f)
        )

        val pipColor = if (value == 1) Color(0xFFC62828) else Color(0xFF1A2233)
        val pipR = if (value == 1) w * 0.138f else w * 0.088f
        diePipNormalizedOffsets(value).forEach { (px, py) ->
            val center = Offset(1f + faceSize.width * px, 1f + faceSize.height * py)
            drawCircle(
                color = Color.White.copy(alpha = 0.8f),
                radius = pipR * 1.05f,
                center = Offset(center.x, center.y + 0.9f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(lerp(pipColor, Color.Black, 0.35f), pipColor),
                    center = Offset(center.x - pipR * 0.2f, center.y - pipR * 0.25f),
                    radius = pipR * 1.25f
                ),
                radius = pipR,
                center = center
            )
        }
    }
}

internal fun diePipNormalizedOffsets(value: Int): List<Pair<Float, Float>> = when (value.coerceIn(1, 6)) {
    1 -> listOf(0.5f to 0.5f)
    2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
    3 -> listOf(0.26f to 0.26f, 0.5f to 0.5f, 0.74f to 0.74f)
    4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
    5 -> listOf(0.26f to 0.26f, 0.74f to 0.26f, 0.5f to 0.5f, 0.26f to 0.74f, 0.74f to 0.74f)
    else -> listOf(
        0.28f to 0.24f, 0.72f to 0.24f,
        0.28f to 0.50f, 0.72f to 0.50f,
        0.28f to 0.76f, 0.72f to 0.76f
    )
}
