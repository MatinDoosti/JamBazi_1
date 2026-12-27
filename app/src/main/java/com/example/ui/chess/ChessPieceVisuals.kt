package com.example.ui.chess

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.chess.ChessColor
import com.example.game.chess.ChessPiece
import com.example.game.chess.ChessPieceType

/**
 * رندر سه‌بعدی و برداری مهره‌های کلاسیک **استانتون (Staunton)** با سایه‌زنی حجمی
 * روی Compose `Canvas` — بدون هیچ ایموجی یا گلیف متنی.
 *
 * - سفید: عاج گرم براق (Ivory) با لبه برنزی
 * - سیاه: ابسیدین-اسلیت عمیق (Obsidian-Slate) با درخشش لبه طلایی (Gold Rim)
 */
@Composable
fun ChessPieceVector(
    piece: ChessPiece,
    modifier: Modifier = Modifier,
    showShadow: Boolean = true
) {
    Canvas(modifier = modifier) {
        drawStauntonPiece(
            piece = piece,
            width = size.width,
            height = size.height,
            showShadow = showShadow
        )
    }
}

@Composable
fun ChessPieceIcon(
    type: ChessPieceType,
    color: ChessColor,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    ChessPieceVector(
        piece = ChessPiece(color, type),
        modifier = modifier.size(size),
        showShadow = false
    )
}

internal fun DrawScope.drawStauntonPiece(
    piece: ChessPiece,
    width: Float,
    height: Float,
    showShadow: Boolean = true
) {
    val s = minOf(width, height)
    if (s <= 2f) return
    val scale = s / 100f
    val tx = (width - s) / 2f
    val ty = (height - s) / 2f

    val isWhite = piece.color == ChessColor.WHITE
    val bodyBrush = if (isWhite) {
        Brush.linearGradient(
            colors = listOf(Color(0xFFFFFEF8), Color(0xFFF3E2BE), Color(0xFFC5A672)),
            start = Offset(22f, 10f),
            end = Offset(80f, 92f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFF474E5A), Color(0xFF232730), Color(0xFF0E1116)),
            start = Offset(22f, 10f),
            end = Offset(80f, 92f)
        )
    }
    val baseBrush = if (isWhite) {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFFC9AC78), Color(0xFFFFF8E6), Color(0xFFBA965F)),
            startX = 18f,
            endX = 82f
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF141820), Color(0xFF465060), Color(0xFF0D1016)),
            startX = 18f,
            endX = 82f
        )
    }
    val outlineColor = if (isWhite) Color(0xFF472D14) else Color(0xFFF1D084)
    val detailColor = if (isWhite) Color(0xFF7D5629) else Color(0xFFF7DC99)
    val highlightColor = if (isWhite) Color(0xBAFFFFFF) else Color(0x6CEEF4FF)
    val strokeW = when {
        s < 24f -> 3.8f
        s < 38f -> 3.1f
        else -> 2.7f
    }

    withTransform({
        translate(tx, ty)
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        if (showShadow) {
            drawOval(
                color = Color(0x55000000),
                topLeft = Offset(18f, 83f),
                size = Size(66f, 13f)
            )
            drawOval(
                color = Color(0x28000000),
                topLeft = Offset(14f, 81f),
                size = Size(74f, 16f)
            )
        }

        when (piece.type) {
            ChessPieceType.PAWN -> drawPawn(bodyBrush, baseBrush, outlineColor, detailColor, highlightColor, strokeW)
            ChessPieceType.ROOK -> drawRook(bodyBrush, baseBrush, outlineColor, detailColor, highlightColor, strokeW)
            ChessPieceType.KNIGHT -> drawKnight(bodyBrush, baseBrush, outlineColor, detailColor, highlightColor, strokeW, isWhite)
            ChessPieceType.BISHOP -> drawBishop(bodyBrush, baseBrush, outlineColor, detailColor, highlightColor, strokeW)
            ChessPieceType.QUEEN -> drawQueen(bodyBrush, baseBrush, outlineColor, detailColor, highlightColor, strokeW, isWhite)
            ChessPieceType.KING -> drawKing(bodyBrush, baseBrush, outlineColor, detailColor, highlightColor, strokeW, isWhite)
        }
    }
}

private fun DrawScope.drawStauntonBase(
    baseBrush: Brush,
    outlineColor: Color,
    detailColor: Color,
    strokeW: Float,
    halfWidth: Float = 28f
) {
    val left = 50f - halfWidth
    val right = 50f + halfWidth
    val plinth = Path().apply {
        moveTo(left, 88f)
        lineTo(right, 88f)
        cubicTo(right, 82f, right - 3f, 79f, right - 6f, 78f)
        lineTo(left + 6f, 78f)
        cubicTo(left + 3f, 79f, left, 82f, left, 88f)
        close()
    }
    drawPath(plinth, brush = baseBrush)
    drawPath(plinth, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))
    drawLine(
        color = detailColor.copy(alpha = 0.7f),
        start = Offset(left + 6f, 83.5f),
        end = Offset(right - 6f, 83.5f),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawPawn(
    bodyBrush: Brush,
    baseBrush: Brush,
    outlineColor: Color,
    detailColor: Color,
    highlightColor: Color,
    strokeW: Float
) {
    val shaft = Path().apply {
        moveTo(30f, 78f)
        cubicTo(32f, 65f, 40f, 54f, 42f, 46f)
        lineTo(58f, 46f)
        cubicTo(60f, 54f, 68f, 65f, 70f, 78f)
        close()
    }
    drawPath(shaft, brush = bodyBrush)
    drawPath(shaft, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Collar ring
    drawRoundRect(
        brush = baseBrush,
        topLeft = Offset(34f, 41f),
        size = Size(32f, 7.5f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = outlineColor,
        topLeft = Offset(34f, 41f),
        size = Size(32f, 7.5f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = strokeW * 0.9f)
    )

    // Spherical head
    drawCircle(brush = bodyBrush, radius = 14.5f, center = Offset(50f, 28f))
    drawCircle(color = outlineColor, radius = 14.5f, center = Offset(50f, 28f), style = Stroke(width = strokeW))

    // Specular shine
    drawOval(
        color = highlightColor,
        topLeft = Offset(40f, 18.5f),
        size = Size(10f, 7f)
    )
    drawLine(
        color = highlightColor.copy(alpha = highlightColor.alpha * 0.7f),
        start = Offset(40f, 68f),
        end = Offset(44f, 53f),
        strokeWidth = 3f,
        cap = StrokeCap.Round
    )
    drawStauntonBase(baseBrush, outlineColor, detailColor, strokeW, halfWidth = 26f)
}

private fun DrawScope.drawRook(
    bodyBrush: Brush,
    baseBrush: Brush,
    outlineColor: Color,
    detailColor: Color,
    highlightColor: Color,
    strokeW: Float
) {
    // Tower body
    val body = Path().apply {
        moveTo(27f, 78f)
        lineTo(31f, 68f)
        lineTo(34f, 38f)
        lineTo(66f, 38f)
        lineTo(69f, 68f)
        lineTo(73f, 78f)
        close()
    }
    drawPath(body, brush = bodyBrush)
    drawPath(body, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Crenellated battlement head
    val crown = Path().apply {
        moveTo(26f, 39f)
        lineTo(26f, 20f)
        lineTo(35f, 20f)
        lineTo(35f, 28f)
        lineTo(44f, 28f)
        lineTo(44f, 20f)
        lineTo(56f, 20f)
        lineTo(56f, 28f)
        lineTo(65f, 28f)
        lineTo(65f, 20f)
        lineTo(74f, 20f)
        lineTo(74f, 39f)
        close()
    }
    drawPath(crown, brush = baseBrush)
    drawPath(crown, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Subtle stone masonry grooves & specular sheen
    drawLine(detailColor.copy(alpha = 0.55f), Offset(32f, 44f), Offset(68f, 44f), strokeWidth = 2f)
    drawLine(detailColor.copy(alpha = 0.45f), Offset(30f, 67f), Offset(70f, 67f), strokeWidth = 1.8f)
    drawLine(highlightColor, Offset(39f, 46f), Offset(38f, 65f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawStauntonBase(baseBrush, outlineColor, detailColor, strokeW, halfWidth = 28f)
}

private fun DrawScope.drawKnight(
    bodyBrush: Brush,
    baseBrush: Brush,
    outlineColor: Color,
    detailColor: Color,
    highlightColor: Color,
    strokeW: Float,
    isWhite: Boolean
) {
    // Sculpted Staunton horse head + arched mane + defined muzzle
    val horse = Path().apply {
        moveTo(27f, 78f)
        lineTo(30f, 66f)
        // Chest curving forward
        cubicTo(32f, 56f, 44f, 50f, 44f, 42f)
        // Jaw & chin tucked toward muzzle
        lineTo(32f, 47f)
        cubicTo(24f, 49f, 20f, 43f, 23f, 37f)
        // Nose & bridge
        lineTo(36f, 25f)
        // Forehead & front ear
        lineTo(38f, 15f)
        lineTo(44f, 20f)
        // Second ear & crown
        lineTo(49f, 13f)
        lineTo(54f, 20f)
        // Flowing arched mane sweeping down to back
        cubicTo(69f, 24f, 76f, 40f, 74f, 61f)
        lineTo(75f, 78f)
        close()
    }
    drawPath(horse, brush = bodyBrush)
    drawPath(horse, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round))

    // Mane crest sculptural groove
    val mane = Path().apply {
        moveTo(52f, 22f)
        cubicTo(64f, 28f, 69f, 43f, 67f, 66f)
    }
    drawPath(mane, color = detailColor.copy(alpha = 0.72f), style = Stroke(width = 2.6f, cap = StrokeCap.Round))

    // Eye & nostril detail
    val eyeColor = if (isWhite) Color(0xFF472D14) else Color(0xFFF5D582)
    drawCircle(color = eyeColor, radius = 2.6f, center = Offset(40f, 29f))
    drawCircle(color = eyeColor.copy(alpha = 0.75f), radius = 1.6f, center = Offset(26.5f, 40.5f))

    // Subtle specular crest line along nose & neck
    drawLine(highlightColor, Offset(38f, 26f), Offset(28f, 35f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    drawLine(highlightColor.copy(alpha = highlightColor.alpha * 0.65f), Offset(52f, 28f), Offset(60f, 48f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawStauntonBase(baseBrush, outlineColor, detailColor, strokeW, halfWidth = 28f)
}

private fun DrawScope.drawBishop(
    bodyBrush: Brush,
    baseBrush: Brush,
    outlineColor: Color,
    detailColor: Color,
    highlightColor: Color,
    strokeW: Float
) {
    // Tapered column body
    val body = Path().apply {
        moveTo(29f, 78f)
        cubicTo(33f, 64f, 40f, 54f, 42f, 45f)
        lineTo(58f, 45f)
        cubicTo(60f, 54f, 67f, 64f, 71f, 78f)
        close()
    }
    drawPath(body, brush = bodyBrush)
    drawPath(body, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Mitre head (classic almond dome)
    val mitre = Path().apply {
        moveTo(39f, 43f)
        cubicTo(33f, 33f, 37f, 21f, 50f, 15f)
        cubicTo(63f, 21f, 67f, 33f, 61f, 43f)
        close()
    }
    drawPath(mitre, brush = bodyBrush)
    drawPath(mitre, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Diagonal bishop slit cut
    drawLine(
        color = outlineColor,
        start = Offset(49f, 24f),
        end = Offset(60f, 34f),
        strokeWidth = strokeW * 1.15f,
        cap = StrokeCap.Round
    )

    // Collar rings
    drawRoundRect(
        brush = baseBrush,
        topLeft = Offset(33f, 41f),
        size = Size(34f, 7f),
        cornerRadius = CornerRadius(3.5f, 3.5f)
    )
    drawRoundRect(
        color = outlineColor,
        topLeft = Offset(33f, 41f),
        size = Size(34f, 7f),
        cornerRadius = CornerRadius(3.5f, 3.5f),
        style = Stroke(width = strokeW * 0.85f)
    )

    // Finial sphere at tip
    drawCircle(brush = baseBrush, radius = 5f, center = Offset(50f, 12.5f))
    drawCircle(color = outlineColor, radius = 5f, center = Offset(50f, 12.5f), style = Stroke(width = strokeW * 0.85f))

    // Specular curve on left of mitre
    drawOval(color = highlightColor, topLeft = Offset(41f, 21f), size = Size(6.5f, 13f))
    drawStauntonBase(baseBrush, outlineColor, detailColor, strokeW, halfWidth = 27f)
}

private fun DrawScope.drawQueen(
    bodyBrush: Brush,
    baseBrush: Brush,
    outlineColor: Color,
    detailColor: Color,
    highlightColor: Color,
    strokeW: Float,
    isWhite: Boolean
) {
    // Graceful flared torso
    val body = Path().apply {
        moveTo(25f, 78f)
        cubicTo(30f, 64f, 36f, 54f, 39f, 44f)
        lineTo(61f, 44f)
        cubicTo(64f, 54f, 70f, 64f, 75f, 78f)
        close()
    }
    drawPath(body, brush = bodyBrush)
    drawPath(body, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // 5-point royal coronet
    val crown = Path().apply {
        moveTo(35f, 44f)
        lineTo(22f, 22f)
        lineTo(38f, 33f)
        lineTo(35f, 15f)
        lineTo(46f, 31f)
        lineTo(50f, 12f)
        lineTo(54f, 31f)
        lineTo(65f, 15f)
        lineTo(62f, 33f)
        lineTo(78f, 22f)
        lineTo(65f, 44f)
        close()
    }
    drawPath(crown, brush = baseBrush)
    drawPath(crown, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Jewel orbs atop crown points
    val jewelColor = if (isWhite) Color(0xFFFFF8E4) else Color(0xFFF3C65E)
    val jewelPoints = listOf(
        Offset(22f, 21f) to 3.8f,
        Offset(35f, 14.5f) to 4.0f,
        Offset(50f, 11.5f) to 4.4f,
        Offset(65f, 14.5f) to 4.0f,
        Offset(78f, 21f) to 3.8f
    )
    jewelPoints.forEach { (pt, r) ->
        drawCircle(color = jewelColor, radius = r, center = pt)
        drawCircle(color = outlineColor, radius = r, center = pt, style = Stroke(width = strokeW * 0.7f))
    }

    // Neck collar band
    drawRoundRect(
        brush = baseBrush,
        topLeft = Offset(33f, 41.5f),
        size = Size(34f, 6.5f),
        cornerRadius = CornerRadius(3.5f, 3.5f)
    )
    drawRoundRect(
        color = outlineColor,
        topLeft = Offset(33f, 41.5f),
        size = Size(34f, 6.5f),
        cornerRadius = CornerRadius(3.5f, 3.5f),
        style = Stroke(width = strokeW * 0.85f)
    )
    drawLine(highlightColor, Offset(38f, 52f), Offset(33f, 70f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawStauntonBase(baseBrush, outlineColor, detailColor, strokeW, halfWidth = 29f)
}

private fun DrawScope.drawKing(
    bodyBrush: Brush,
    baseBrush: Brush,
    outlineColor: Color,
    detailColor: Color,
    highlightColor: Color,
    strokeW: Float,
    isWhite: Boolean
) {
    // Imperial cross on top
    val crossFill = if (isWhite) Color(0xFFF2C864) else Color(0xFFF2C864)
    val crossStroke = if (isWhite) Color(0xFF6B471C) else Color(0xFF2B1C08)
    val cross = Path().apply {
        moveTo(46.8f, 6f)
        lineTo(53.2f, 6f)
        lineTo(53.2f, 12.2f)
        lineTo(60f, 12.2f)
        lineTo(60f, 18.2f)
        lineTo(53.2f, 18.2f)
        lineTo(53.2f, 26f)
        lineTo(46.8f, 26f)
        lineTo(46.8f, 18.2f)
        lineTo(40f, 18.2f)
        lineTo(40f, 12.2f)
        lineTo(46.8f, 12.2f)
        close()
    }
    drawPath(cross, color = crossFill)
    drawPath(cross, color = crossStroke, style = Stroke(width = 2.0f, join = StrokeJoin.Round))

    // Sovereign double-lobed crown
    val crown = Path().apply {
        moveTo(35f, 44f)
        cubicTo(24f, 34f, 26f, 21f, 42f, 22f)
        lineTo(50f, 26f)
        lineTo(58f, 22f)
        cubicTo(74f, 21f, 76f, 34f, 65f, 44f)
        close()
    }
    drawPath(crown, brush = baseBrush)
    drawPath(crown, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))
    drawLine(detailColor.copy(alpha = 0.7f), Offset(50f, 26f), Offset(50f, 41f), strokeWidth = 2.2f, cap = StrokeCap.Round)

    // Majestic body shaft
    val body = Path().apply {
        moveTo(25f, 78f)
        cubicTo(29f, 63f, 36f, 54f, 38f, 44f)
        lineTo(62f, 44f)
        cubicTo(64f, 54f, 71f, 63f, 75f, 78f)
        close()
    }
    drawPath(body, brush = bodyBrush)
    drawPath(body, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Broad royal collar
    drawRoundRect(
        brush = baseBrush,
        topLeft = Offset(32f, 41f),
        size = Size(36f, 7.5f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = outlineColor,
        topLeft = Offset(32f, 41f),
        size = Size(36f, 7.5f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = strokeW * 0.85f)
    )

    // Subtle crown highlights
    drawOval(color = highlightColor, topLeft = Offset(33f, 25f), size = Size(9f, 9f))
    drawLine(highlightColor, Offset(38f, 53f), Offset(33f, 70f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawStauntonBase(baseBrush, outlineColor, detailColor, strokeW, halfWidth = 29f)
}
