package com.example.ui.chess

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.chess.ChessColor
import com.example.game.chess.ChessPiece
import com.example.game.chess.ChessPieceType

/**
 * نگاشت مهره‌های شطرنج به اسپرایت‌های سه‌بعدی استانتون (`144×144` با شفافیت تمیز و بدون هاله سفید).
 * - سفید: عاج گرم صیقل‌خورده با زه طلایی مات
 * - سیاه: آبنوس ابسیدین براق با زه برنجی کهنه
 */
@DrawableRes
fun chessPieceDrawableRes(color: ChessColor, type: ChessPieceType): Int {
    return if (color == ChessColor.WHITE) {
        when (type) {
            ChessPieceType.KING -> R.drawable.ic_chess_w_king
            ChessPieceType.QUEEN -> R.drawable.ic_chess_w_queen
            ChessPieceType.ROOK -> R.drawable.ic_chess_w_rook
            ChessPieceType.BISHOP -> R.drawable.ic_chess_w_bishop
            ChessPieceType.KNIGHT -> R.drawable.ic_chess_w_knight
            ChessPieceType.PAWN -> R.drawable.ic_chess_w_pawn
        }
    } else {
        when (type) {
            ChessPieceType.KING -> R.drawable.ic_chess_b_king
            ChessPieceType.QUEEN -> R.drawable.ic_chess_b_queen
            ChessPieceType.ROOK -> R.drawable.ic_chess_b_rook
            ChessPieceType.BISHOP -> R.drawable.ic_chess_b_bishop
            ChessPieceType.KNIGHT -> R.drawable.ic_chess_b_knight
            ChessPieceType.PAWN -> R.drawable.ic_chess_b_pawn
        }
    }
}

/**
 * فهرست کامل تمام ۱۳ دارایی گرافیکی شطرنج سلطنتی (فاز ۱۰۸) برای تست‌های رگرسیون.
 */
internal val CHESS_ROYAL_STAUNTON_DRAWABLES: List<Int> = listOf(
    R.drawable.bg_chess_royal_table,
    R.drawable.ic_chess_w_king,
    R.drawable.ic_chess_w_queen,
    R.drawable.ic_chess_w_rook,
    R.drawable.ic_chess_w_bishop,
    R.drawable.ic_chess_w_knight,
    R.drawable.ic_chess_w_pawn,
    R.drawable.ic_chess_b_king,
    R.drawable.ic_chess_b_queen,
    R.drawable.ic_chess_b_rook,
    R.drawable.ic_chess_b_bishop,
    R.drawable.ic_chess_b_knight,
    R.drawable.ic_chess_b_pawn
)

/**
 * رندر مهره مجسمه‌ای استانتون با سایه بیضی نرم روی سطح خانه و پشتیبانی از پرش کمانی اسب
 * (`hopLiftFraction` در لایه `graphicsLayer` بدون ایجاد `shadowElevation` نرم‌افزاری).
 */
@Composable
fun ChessPieceVector(
    piece: ChessPiece,
    modifier: Modifier = Modifier,
    showShadow: Boolean = true,
    hopLiftFraction: Float = 0f,
    scaleMultiplier: Float = 1f
) {
    val drawableRes = chessPieceDrawableRes(piece.color, piece.type)
    val clampedHop = hopLiftFraction.coerceIn(0f, 1f)
    val isWhite = piece.color == ChessColor.WHITE

    Box(
        modifier = modifier.drawBehind {
            if (!showShadow) return@drawBehind
            val w = size.width
            val h = size.height
            if (w <= 4f || h <= 4f) return@drawBehind

            val shadowShrink = 1f - clampedHop * 0.24f
            val shadowAlpha = (if (isWhite) 0.44f else 0.50f) * (1f - clampedHop * 0.38f)
            val ovalW = w * 0.62f * shadowShrink
            val ovalH = h * 0.16f * shadowShrink
            val left = (w - ovalW) / 2f + w * 0.015f
            val top = h * 0.80f + (1f - shadowShrink) * h * 0.03f

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = shadowAlpha),
                        Color.Black.copy(alpha = shadowAlpha * 0.38f),
                        Color.Transparent
                    ),
                    center = Offset(left + ovalW * 0.5f, top + ovalH * 0.5f),
                    radius = ovalW * 0.56f
                ),
                topLeft = Offset(left, top),
                size = Size(ovalW, ovalH)
            )
            // هاله بسیار ظریف پای مهره‌های سیاه تا روی خانه‌های گردوی تیره به‌وضوح جدا دیده شوند
            if (!isWhite && clampedHop < 0.1f) {
                val rimW = w * 0.56f
                val rimH = h * 0.09f
                drawOval(
                    color = Color(0x28F6D585),
                    topLeft = Offset((w - rimW) / 2f, h * 0.835f),
                    size = Size(rimW, rimH)
                )
            }
        },
        contentAlignment = Alignment.BottomCenter
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 1.dp)
                .graphicsLayer {
                    val s = scaleMultiplier * (1f + clampedHop * 0.14f)
                    scaleX = s
                    scaleY = s
                    translationY = -clampedHop * size.height * 0.42f
                }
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
    Image(
        painter = painterResource(id = chessPieceDrawableRes(color, type)),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
