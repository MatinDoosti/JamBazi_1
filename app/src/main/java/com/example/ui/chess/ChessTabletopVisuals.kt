package com.example.ui.chess

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.chess.ChessBoardPalette
import com.example.game.chess.ChessColor
import com.example.game.chess.ChessEndReason
import com.example.game.chess.ChessMatchState
import com.example.game.chess.ChessPieceType
import com.example.game.chess.ChessSquare
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight
import kotlinx.coroutines.delay

/**
 * پالت میز تورنمنت چوب گردوی «شطرنج»:
 * قاب گردوی عمیق، زه برنجی کهنه، روشنایی گرم سقفی، نشان‌های کیش و آخرین حرکت.
 */
internal object ChessPalette {
    val WalnutDeep = Color(0xFF1A0E07)
    val WalnutMid = Color(0xFF3E2212)
    val WalnutHighlight = Color(0xFF6B3D22)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    val ObsidianSurface = Color(0xDF140D09)
    val ObsidianActive = Color(0xF028180E)
    val AmberLastMove = Color(0x66F5C445)
    val AmberLastMoveEdge = Color(0x88E5A528)
    val SelectHaloFill = Color(0x5CEAB308)
    val SelectHaloStroke = Color(0xFFFDE68A)
    val CrimsonCheck = Color(0xFFEF4444)
    val CrimsonCheckDeep = Color(0xFFB91C1C)
    val LegalDotOuter = Color(0x6B043A28)
    val LegalDotInner = Color(0xE834D399)
    val CaptureRing = Color(0xE0DC2626)
    val CaptureRingBright = Color(0xFFFDE68A)
}

/** ایزوله‌سازی BiDi برای نمایش درست اعداد و نشان‌های ترکیبی مثل `+3` یا `12` داخل متن فارسی RTL. */
internal fun chessBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val ChessTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

internal fun chessTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = ChessTightLineHeightStyle
)

internal fun formatChessClockFa(ms: Long): String {
    val totalSec = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val raw = "%02d:%02d".format(mins, secs)
    return chessBidiIsolate(PersianDigits.toPersianDigits(raw))
}

/**
 * قاب میز چوب گردوی واقعی (`bg_mp_wood_table.webp`) با نور سقفی گرم، سایه گوشه‌ها،
 * حاشیه برنجی دوبل و پرچ‌های گوشه — کاملاً کش‌شده در `drawWithCache`.
 * در صورت انتخاب تم دلخواه کاربر، از [GameTableBackground] با رعایت override استفاده می‌کند.
 */
@Composable
fun ChessWoodTableShell(
    modifier: Modifier = Modifier,
    victoryGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.WOOD_BOARD,
            respectTableThemeOverride = true,
            showInnerTrim = true,
            modifier = modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val inset = 8.dp.toPx()
                        val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        val brassStroke = Stroke(width = 1.dp.toPx())
                        val brassColor = if (victoryGlow) {
                            ChessPalette.BrassBright.copy(alpha = 0.65f)
                        } else {
                            ChessPalette.BrassMid.copy(alpha = 0.45f)
                        }
                        onDrawBehind {
                            drawRoundRect(
                                color = brassColor,
                                topLeft = Offset(inset, inset),
                                size = Size(
                                    (size.width - inset * 2f).coerceAtLeast(1f),
                                    (size.height - inset * 2f).coerceAtLeast(1f)
                                ),
                                cornerRadius = corner,
                                style = brassStroke
                            )
                        }
                    },
                content = content
            )
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ChessPalette.WalnutDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_chess_royal_table),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val minDim = minOf(w, h)
                    val maxDim = maxOf(w, h)

                    val warmLampBrush = Brush.radialGradient(
                        colors = if (victoryGlow) {
                            listOf(Color(0x4AFDE68A), Color(0x22E5A408), Color.Transparent)
                        } else {
                            listOf(Color(0x34FFF3CC), Color(0x10FFF3CC), Color.Transparent)
                        },
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = minDim * 0.78f
                    )
                    val vignetteBrush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x90100703)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxDim * 0.72f
                    )
                    val railPad = (minDim * 0.014f).coerceIn(4.dp.toPx(), 8.dp.toPx())
                    val railCorner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    val railStroke = Stroke(width = 1.2.dp.toPx())
                    val railBrush = Brush.linearGradient(
                        colors = listOf(
                            ChessPalette.BrassDeep.copy(alpha = 0.78f),
                            ChessPalette.BrassBright.copy(alpha = 0.88f),
                            ChessPalette.BrassMid.copy(alpha = 0.78f),
                            ChessPalette.BrassDeep.copy(alpha = 0.78f)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    val innerTrimInset = railPad + 3.dp.toPx()
                    val innerTrimCorner = CornerRadius(11.dp.toPx(), 11.dp.toPx())
                    val innerTrimStroke = Stroke(width = 0.7.dp.toPx())
                    val rivetR = 2.6.dp.toPx()
                    val rivetOff = railPad + 8.dp.toPx()
                    val rivetCenters = listOf(
                        Offset(rivetOff, rivetOff),
                        Offset(w - rivetOff, rivetOff),
                        Offset(rivetOff, h - rivetOff),
                        Offset(w - rivetOff, h - rivetOff)
                    )
                    val rivetBrush = Brush.radialGradient(
                        colors = listOf(ChessPalette.BrassBright, ChessPalette.BrassMid, ChessPalette.BrassDeep)
                    )

                    onDrawBehind {
                        drawRect(brush = warmLampBrush)
                        drawRect(brush = vignetteBrush)
                        drawRoundRect(
                            brush = railBrush,
                            topLeft = Offset(railPad, railPad),
                            size = Size(
                                (w - railPad * 2f).coerceAtLeast(1f),
                                (h - railPad * 2f).coerceAtLeast(1f)
                            ),
                            cornerRadius = railCorner,
                            style = railStroke
                        )
                        drawRoundRect(
                            color = ChessPalette.BrassBright.copy(alpha = 0.24f),
                            topLeft = Offset(innerTrimInset, innerTrimInset),
                            size = Size(
                                (w - innerTrimInset * 2f).coerceAtLeast(1f),
                                (h - innerTrimInset * 2f).coerceAtLeast(1f)
                            ),
                            cornerRadius = innerTrimCorner,
                            style = innerTrimStroke
                        )
                        rivetCenters.forEach { pt ->
                            drawCircle(
                                color = Color(0x66000000),
                                radius = rivetR * 1.18f,
                                center = Offset(pt.x + 0.6f, pt.y + 0.9f)
                            )
                            drawCircle(brush = rivetBrush, radius = rivetR, center = pt)
                        }
                    }
                },
            content = content
        )
    }
}

/**
 * لایه ایستا و کش‌شده تخته ۸×۸ شطرنج با بافت رگه چوب/مرمر و سایه داخلی (`drawWithCache`).
 * هیچ تخصیص حافظه‌ای در هر فریم انجام نمی‌شود و کاملاً از لایه داینامیک هایلایت و مهره‌ها جداست.
 */
@Composable
internal fun ChessStaticBoardCanvas(
    palette: ChessBoardPalette,
    filesOrder: List<Int>,
    ranksOrder: List<Int>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            if (w <= 4f || h <= 4f) {
                return@drawWithCache onDrawBehind {}
            }
            val sqW = w / 8f
            val sqH = h / 8f
            val lightBase = Color(palette.lightSquareHex)
            val darkBase = Color(palette.darkSquareHex)
            val isWood = palette == ChessBoardPalette.WALNUT_CLASSIC

            data class CachedSquare(
                val topLeft: Offset,
                val brush: Brush,
                val grainColor: Color,
                val seed: Int
            )

            val squares = ArrayList<CachedSquare>(64)
            for (row in 0..7) {
                val rank = ranksOrder[row]
                for (col in 0..7) {
                    val file = filesOrder[col]
                    val sq = ChessSquare.of(file, rank)
                    val isLight = ChessSquare.isLightSquare(sq)
                    val base = if (isLight) lightBase else darkBase
                    val topLeft = Offset(col * sqW, row * sqH)
                    val brush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(base, Color.White, if (isLight) 0.14f else 0.08f),
                            base,
                            lerp(base, Color.Black, if (isLight) 0.06f else 0.12f)
                        ),
                        startY = topLeft.y,
                        endY = topLeft.y + sqH
                    )
                    val grainColor = if (isLight) {
                        Color(0x146B421E)
                    } else {
                        if (isWood) Color(0x1F1E0E05) else Color(0x14000000)
                    }
                    squares += CachedSquare(
                        topLeft = topLeft,
                        brush = brush,
                        grainColor = grainColor,
                        seed = (file * 7 + rank * 13) and 7
                    )
                }
            }

            val edgeGlaze = Brush.radialGradient(
                colors = listOf(Color(0x14FFF8E1), Color.Transparent, Color(0x281A0D05)),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = maxOf(w, h) * 0.72f
            )
            val borderStroke = Stroke(width = 1.dp.toPx())

            onDrawBehind {
                squares.forEach { cs ->
                    drawRect(brush = cs.brush, topLeft = cs.topLeft, size = Size(sqW, sqH))
                    // بافت ظریف رگه‌های چوب/سنگ با خطوط کش‌شده بدون تخصیص جدید
                    val lines = if (isWood) 3 else 2
                    for (i in 0 until lines) {
                        val frac = ((i + 1) / (lines + 1f)) + (cs.seed - 3.5f) * 0.02f
                        val y = cs.topLeft.y + sqH * frac.coerceIn(0.14f, 0.86f)
                        drawLine(
                            color = cs.grainColor,
                            start = Offset(cs.topLeft.x + 1f, y),
                            end = Offset(cs.topLeft.x + sqW - 1f, y + (if (i % 2 == 0) 0.7f else -0.6f)),
                            strokeWidth = if (isWood) 1.1f else 0.8f
                        )
                    }
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f),
                        start = cs.topLeft,
                        end = Offset(cs.topLeft.x + sqW, cs.topLeft.y),
                        strokeWidth = 0.7f
                    )
                }
                drawRect(brush = edgeGlaze, topLeft = Offset.Zero, size = Size(w, h))
                drawRect(
                    color = Color(0x45000000),
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    style = borderStroke
                )
            }
        }
    )
}

/**
 * لایه سبک و داینامیک هایلایت‌های تاکتیکی روی صفحه شطرنج:
 * - کهربایی گرم برای مبدا/مقصد آخرین حرکت
 * - هاله طلایی/برنجی برای خانه انتخاب‌شده
 * - نقطه شفاف مرکزی برای خانه‌های خالی مجاز
 * - حلقه و گوشه‌های بولد برای خانه‌های قابل زدن (شامل آنپاسان)
 * - هاله قرمز ضربان‌دار زیر شاه کیش‌شده
 */
@Composable
internal fun ChessDynamicHighlightsCanvas(
    state: ChessMatchState,
    filesOrder: List<Int>,
    ranksOrder: List<Int>,
    selectedSquare: Int?,
    legalTargets: Set<Int>,
    inCheckKingSq: Int,
    checkPulseProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val checkPulseAlpha = checkPulseProvider()
        val sqW = size.width / 8f
        val sqH = size.height / 8f
        val lastFrom = state.lastMove?.from ?: ChessSquare.NONE
        val lastTo = state.lastMove?.to ?: ChessSquare.NONE

        // ۱. آخرین حرکت (کهربایی گرم)
        listOf(lastFrom, lastTo).forEach { sq ->
            if (sq != ChessSquare.NONE) {
                val row = ranksOrder.indexOf(ChessSquare.rank(sq))
                val col = filesOrder.indexOf(ChessSquare.file(sq))
                if (row in 0..7 && col in 0..7) {
                    val topLeft = Offset(col * sqW, row * sqH)
                    drawRect(color = ChessPalette.AmberLastMove, topLeft = topLeft, size = Size(sqW, sqH))
                    drawRect(
                        color = ChessPalette.AmberLastMoveEdge,
                        topLeft = topLeft + Offset(1f, 1f),
                        size = Size((sqW - 2f).coerceAtLeast(1f), (sqH - 2f).coerceAtLeast(1f)),
                        style = Stroke(width = (sqW * 0.045f).coerceAtLeast(1f))
                    )
                }
            }
        }

        // ۲. خانه انتخاب‌شده (هاله برنجی نرم)
        if (selectedSquare != null) {
            val row = ranksOrder.indexOf(ChessSquare.rank(selectedSquare))
            val col = filesOrder.indexOf(ChessSquare.file(selectedSquare))
            if (row in 0..7 && col in 0..7) {
                val topLeft = Offset(col * sqW, row * sqH)
                drawRect(color = ChessPalette.SelectHaloFill, topLeft = topLeft, size = Size(sqW, sqH))
                drawRect(
                    color = ChessPalette.SelectHaloStroke,
                    topLeft = topLeft + Offset(1.5f, 1.5f),
                    size = Size((sqW - 3f).coerceAtLeast(1f), (sqH - 3f).coerceAtLeast(1f)),
                    style = Stroke(width = (sqW * 0.075f).coerceAtLeast(1.8f))
                )
            }
        }

        // ۳. هشدار قرمز ضربان‌دار زیر شاه کیش‌شده
        if (inCheckKingSq != ChessSquare.NONE && checkPulseAlpha > 0f) {
            val row = ranksOrder.indexOf(ChessSquare.rank(inCheckKingSq))
            val col = filesOrder.indexOf(ChessSquare.file(inCheckKingSq))
            if (row in 0..7 && col in 0..7) {
                val topLeft = Offset(col * sqW, row * sqH)
                val center = Offset(topLeft.x + sqW / 2f, topLeft.y + sqH / 2f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ChessPalette.CrimsonCheck.copy(alpha = checkPulseAlpha),
                            ChessPalette.CrimsonCheckDeep.copy(alpha = checkPulseAlpha * 0.62f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = sqW * 0.72f
                    ),
                    topLeft = topLeft,
                    size = Size(sqW, sqH)
                )
                drawRect(
                    color = ChessPalette.CrimsonCheck.copy(alpha = (checkPulseAlpha + 0.12f).coerceAtMost(1f)),
                    topLeft = topLeft + Offset(1f, 1f),
                    size = Size((sqW - 2f).coerceAtLeast(1f), (sqH - 2f).coerceAtLeast(1f)),
                    style = Stroke(width = (sqW * 0.06f).coerceAtLeast(1.5f))
                )
            }
        }

        // ۴. نشانگر حرکات مجاز (نقطه مرکزی برای خانه خالی / حلقه و گوشه بولد برای زدن)
        val selectedIsPawn = selectedSquare?.let { state.board.pieceAt(it)?.type } == ChessPieceType.PAWN
        legalTargets.forEach { targetSq ->
            val row = ranksOrder.indexOf(ChessSquare.rank(targetSq))
            val col = filesOrder.indexOf(ChessSquare.file(targetSq))
            if (row in 0..7 && col in 0..7) {
                val topLeft = Offset(col * sqW, row * sqH)
                val center = Offset(topLeft.x + sqW / 2f, topLeft.y + sqH / 2f)
                val isCapture = state.board.pieceAt(targetSq) != null ||
                    (targetSq == state.board.enPassantSquare && selectedIsPawn)

                if (isCapture) {
                    drawCircle(
                        color = ChessPalette.CaptureRing,
                        radius = sqW * 0.43f,
                        center = center,
                        style = Stroke(width = (sqW * 0.095f).coerceAtLeast(2f))
                    )
                    drawCircle(
                        color = ChessPalette.CaptureRingBright.copy(alpha = 0.8f),
                        radius = sqW * 0.46f,
                        center = center,
                        style = Stroke(width = (sqW * 0.025f).coerceAtLeast(0.8f))
                    )
                    // گوشه‌های کوچک تاکتیکی برای خوانایی فوری روی موبایل کوچک
                    val cornerLen = sqW * 0.18f
                    val inset = sqW * 0.05f
                    val cs = (sqW * 0.045f).coerceAtLeast(1.1f)
                    listOf(
                        Offset(topLeft.x + inset, topLeft.y + inset) to Pair(Offset(cornerLen, 0f), Offset(0f, cornerLen)),
                        Offset(topLeft.x + sqW - inset, topLeft.y + inset) to Pair(Offset(-cornerLen, 0f), Offset(0f, cornerLen)),
                        Offset(topLeft.x + inset, topLeft.y + sqH - inset) to Pair(Offset(cornerLen, 0f), Offset(0f, -cornerLen)),
                        Offset(topLeft.x + sqW - inset, topLeft.y + sqH - inset) to Pair(Offset(-cornerLen, 0f), Offset(0f, -cornerLen))
                    ).forEach { (origin, dirs) ->
                        drawLine(ChessPalette.CaptureRingBright, origin, origin + dirs.first, cs, StrokeCap.Round)
                        drawLine(ChessPalette.CaptureRingBright, origin, origin + dirs.second, cs, StrokeCap.Round)
                    }
                } else {
                    drawCircle(color = ChessPalette.LegalDotOuter, radius = sqW * 0.165f, center = center)
                    drawCircle(color = ChessPalette.LegalDotInner, radius = sqW * 0.105f, center = center)
                }
            }
        }
    }
}

/**
 * کارت بازیکن با مدالیون رنگ، ساعت زنده، نوار مهره‌های گرفته‌شده و اختلاف مهره ایزوله‌شده BiDi (`+3`).
 */
@Composable
internal fun ChessPlayerCard(
    playerColor: ChessColor,
    playerName: String,
    isActive: Boolean,
    isInCheck: Boolean,
    isBot: Boolean,
    capturedPieces: List<ChessPieceType>,
    materialDelta: Int,
    clockMs: Long?,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val isLowTime = clockMs != null && clockMs in 1L..20_000L
    val bg by animateColorAsState(
        targetValue = when {
            isInCheck -> Color(0xF03A1214)
            isActive -> ChessPalette.ObsidianActive
            else -> ChessPalette.ObsidianSurface
        },
        animationSpec = tween(durationMillis = 200),
        label = "chess_plate_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isInCheck -> ChessPalette.CrimsonCheck
            isActive -> SaffronGoldLight
            else -> Color(0x44D4A24C)
        },
        animationSpec = tween(durationMillis = 200),
        label = "chess_plate_border"
    )

    Surface(
        shape = RoundedCornerShape(if (compact) 10.dp else 13.dp),
        color = bg,
        border = BorderStroke(if (isActive || isInCheck) 1.6.dp else 1.dp, borderColor),
        modifier = modifier.heightIn(max = if (compact) 38.dp else 54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 3.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            // مدالیون رنگ سفید/سیاه
            Box(
                modifier = Modifier
                    .size(if (compact) 26.dp else 32.dp)
                    .clip(CircleShape)
                    .background(
                        if (playerColor == ChessColor.WHITE) {
                            Brush.radialGradient(listOf(Color(0xFFFFFCF3), Color(0xFFD6BA8A)))
                        } else {
                            Brush.radialGradient(listOf(Color(0xFF4B5563), Color(0xFF14181F)))
                        }
                    )
                    .border(
                        width = if (isActive) 1.8.dp else 1.3.dp,
                        color = if (isInCheck) ChessPalette.CrimsonCheck
                        else if (playerColor == ChessColor.WHITE) Color(0xFF7B572E)
                        else SaffronGoldLight,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isBot) {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = "ربات",
                        tint = if (playerColor == ChessColor.WHITE) Color(0xFF3E2410) else SaffronGoldLight,
                        modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                    )
                } else {
                    ChessPieceIcon(
                        type = ChessPieceType.KING,
                        color = playerColor,
                        size = if (compact) 20.dp else 24.dp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = playerName,
                        style = chessTightTextStyle(
                            base = MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 10.5.sp else 12.sp,
                            lineHeight = if (compact) 12.sp else 14.sp
                        ),
                        fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
                        color = if (isActive) ChessPalette.BrassBright else Color(0xFFFFF5E2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "(${playerColor.labelFa})",
                        style = chessTightTextStyle(
                            base = MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 9.sp else 10.sp,
                            lineHeight = if (compact) 11.sp else 12.sp
                        ),
                        color = Color(0xFFCBB69B),
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    val maxCapIcons = if (compact) 6 else 10
                    val sortedCaptured = remember(capturedPieces, maxCapIcons) {
                        capturedPieces.sortedByDescending { it.materialValue }.take(maxCapIcons)
                    }
                    sortedCaptured.forEach { capType ->
                        ChessPieceIcon(
                            type = capType,
                            color = playerColor.opposite(),
                            size = if (compact) 11.5.dp else 14.5.dp
                        )
                    }
                    if (materialDelta > 0) {
                        Surface(
                            shape = CircleShape,
                            color = SaffronGold.copy(alpha = 0.28f),
                            border = BorderStroke(0.6.dp, SaffronGoldLight.copy(alpha = 0.55f)),
                            modifier = Modifier.padding(start = 3.dp)
                        ) {
                            Text(
                                text = chessBidiIsolate("+${PersianDigits.format(materialDelta)}"),
                                style = chessTightTextStyle(
                                    base = MaterialTheme.typography.labelSmall,
                                    fontSize = if (compact) 8.5.sp else 9.5.sp,
                                    lineHeight = if (compact) 10.sp else 11.sp
                                ),
                                fontWeight = FontWeight.Black,
                                color = SaffronGoldLight,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            if (clockMs != null) {
                Surface(
                    shape = RoundedCornerShape(if (compact) 8.dp else 10.dp),
                    color = when {
                        isLowTime -> Color(0xFF991B1B)
                        isActive -> Color(0xFFF3E2BA)
                        else -> Color(0xFF2B211A)
                    },
                    border = BorderStroke(1.dp, if (isActive) SaffronGold else Color(0x38FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 3.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = when {
                                isLowTime -> Color.White
                                isActive -> Color(0xFF3E220E)
                                else -> Color(0xFFBBA892)
                            },
                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                        )
                        Text(
                            text = formatChessClockFa(clockMs),
                            style = chessTightTextStyle(
                                base = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontSize = if (compact) 10.5.sp else 12.sp,
                                lineHeight = if (compact) 12.sp else 14.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = when {
                                isLowTime -> Color.White
                                isActive -> Color(0xFF2A1608)
                                else -> Color(0xFFD5C4B0)
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * نشانگر فشرده تنش و وضعیت نوبت (کیش، کیش و مات، تفکر ربات، آخرین حرکت).
 */
@Composable
internal fun ChessTensionPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    heightCap: Dp = 26.dp
) {
    Surface(
        shape = CircleShape,
        color = accentColor.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, ChessPalette.BrassBright.copy(alpha = 0.65f)),
        modifier = modifier.heightIn(max = heightCap)
    ) {
        Text(
            text = text,
            style = chessTightTextStyle(
                base = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                lineHeight = 12.sp
            ),
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 9.dp, vertical = 3.dp)
                .testTag("chess_status_badge")
        )
    }
}

/**
 * پنجره ترفیع سرباز با ۴ مدالیون مجسمه‌ای استانتون (وزیر، رخ، فیل، اسب) روی قاب چوب گردو.
 * پس‌زمینه تیره (scrim) به‌صورت خواهر/برادر خارج از این کارت رندر می‌شود.
 */
@Composable
internal fun ChessPromotionDialog(
    color: ChessColor,
    compact: Boolean,
    onPick: (ChessPieceType) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = Color(0xFA1F130B),
        border = BorderStroke(
            width = 1.8.dp,
            brush = Brush.linearGradient(listOf(ChessPalette.BrassBright, ChessPalette.BrassMid, ChessPalette.BrassDeep))
        ),
        modifier = modifier
            .widthIn(max = if (compact) 304.dp else 360.dp)
            .testTag("chess_promotion_picker")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 10.dp else 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            Text(
                text = "ترفیع سرباز — مهره را انتخاب کنید",
                style = chessTightTextStyle(
                    base = MaterialTheme.typography.titleSmall,
                    fontSize = if (compact) 12.5.sp else 14.sp,
                    lineHeight = if (compact) 15.sp else 17.sp
                ),
                fontWeight = FontWeight.Black,
                color = SaffronGoldLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)) {
                ChessPieceType.PROMOTION_CHOICES.forEach { pieceType ->
                    Surface(
                        onClick = { onPick(pieceType) },
                        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
                        color = Color(0xFF3A2416),
                        border = BorderStroke(1.3.dp, SaffronGoldLight.copy(alpha = 0.78f)),
                        modifier = Modifier
                            .size(if (compact) 60.dp else 68.dp)
                            .testTag("chess_promo_${pieceType.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            ChessPieceIcon(
                                type = pieceType,
                                color = color,
                                size = if (compact) 36.dp else 42.dp
                            )
                            Text(
                                text = pieceType.titleFa,
                                style = chessTightTextStyle(
                                    base = MaterialTheme.typography.labelSmall,
                                    fontSize = if (compact) 9.sp else 10.sp,
                                    lineHeight = 11.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFF4DC),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            TextButton(
                onClick = onCancel,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "انصراف",
                    style = chessTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 14.sp),
                    color = Color(0xFFD9C7B0)
                )
            }
        }
    }
}

/**
 * پنجره پایان مسابقه شطرنج (کیش و مات / پات / تساوی / تسلیم) با قاب چوب گردو و زه برنجی،
 * کاملاً سازگار با Landscape و `320×470dp`، با دکمه‌های کنارهم «دست دوباره» و «خروج».
 * پس‌زمینه تیره (scrim) به‌صورت خواهر/برادر خارج از این کارت رندر می‌شود تا semantics ادغام نشود.
 */
@Composable
internal fun ChessVictoryDrawDialog(
    state: ChessMatchState,
    compact: Boolean,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winner = state.winnerColor
    val titleText = when {
        winner != null -> "پیروزی ${winner.labelFa}!"
        state.endReason == ChessEndReason.STALEMATE -> "پات (تساوی)!"
        else -> "تساوی!"
    }
    val reasonText = state.lastEventSummaryFa.ifBlank { state.endReason?.titleFa.orEmpty() }

    Surface(
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = Color(0xFA1B110A),
        border = BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                listOf(ChessPalette.BrassBright, ChessPalette.BrassMid, ChessPalette.BrassDeep, ChessPalette.BrassMid)
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = if (compact) 310.dp else 390.dp)
            .testTag("chess_result_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 10.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
        ) {
            // مدالیون نتیجه (تاج شاه برنده / آیکون تساوی)
            Surface(
                shape = CircleShape,
                color = if (winner != null) SaffronGold.copy(alpha = 0.22f) else Color(0x3364748B),
                border = BorderStroke(1.3.dp, ChessPalette.BrassBright.copy(alpha = 0.85f)),
                modifier = Modifier.size(if (compact) 46.dp else 58.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (winner != null) {
                        ChessPieceIcon(
                            type = ChessPieceType.KING,
                            color = winner,
                            size = if (compact) 34.dp else 42.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Handshake,
                            contentDescription = null,
                            tint = ChessPalette.BrassBright,
                            modifier = Modifier.size(if (compact) 26.dp else 32.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (winner != null) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = SaffronGoldLight,
                        modifier = Modifier.size(if (compact) 18.dp else 21.dp)
                    )
                }
                Text(
                    text = titleText,
                    style = chessTightTextStyle(
                        base = MaterialTheme.typography.headlineSmall,
                        fontSize = if (compact) 17.sp else 21.sp,
                        lineHeight = if (compact) 20.sp else 24.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = SaffronGoldLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (reasonText.isNotBlank()) {
                Text(
                    text = reasonText,
                    style = chessTightTextStyle(
                        base = MaterialTheme.typography.bodyMedium,
                        fontSize = if (compact) 11.5.sp else 13.sp,
                        lineHeight = if (compact) 14.sp else 16.sp
                    ),
                    color = Color(0xFFF3E7D4),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = CircleShape,
                color = Color(0x30FFFFFF),
                border = BorderStroke(0.8.dp, ChessPalette.BrassMid.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "تعداد حرکات: ${chessBidiIsolate(PersianDigits.format(state.moveSequenceNumber))}",
                    style = chessTightTextStyle(
                        base = MaterialTheme.typography.labelMedium,
                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                        lineHeight = if (compact) 12.sp else 14.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = ChessPalette.BrassBright,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            // دکمه‌های کنارهم «دست دوباره» و «خروج»
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRematch,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SaffronGold,
                        contentColor = Color(0xFF1F1202)
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp, max = 48.dp)
                        .testTag("chess_rematch_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "دست دوباره",
                        style = chessTightTextStyle(
                            base = MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            lineHeight = 14.sp
                        ),
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, ChessPalette.BrassMid.copy(alpha = 0.82f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFF8E1)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp, max = 48.dp)
                        .testTag("chess_result_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "خروج",
                        style = chessTightTextStyle(
                            base = MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            lineHeight = 14.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

internal enum class ChessCeremonialEvent(
    val titleFa: String,
    val accentHex: Long,
    val bgHex: Long,
    val baseDurationMs: Int
) {
    CHECK("کیش!", 0xFFFCA5A5L, 0xEC450A0AL, 1150),
    PROMOTION("ترفیع سرباز!", 0xFFFDE68AL, 0xEC3B2308L, 1200),
    CHECKMATE("کیش و مات!", 0xFFFDE68AL, 0xF02B1805L, 1550),
    STALEMATE("پات!", 0xFFE2E8F0L, 0xEC1E293BL, 1450)
}

/**
 * بنر تشریفاتی برنجی و پارشمنت غیرمسدودکننده برای رخدادهای مهم شطرنج
 * (کیش، کیش و مات، پات، ترفیع سرباز) — کاملاً مقیاس‌پذیر با سرعت بازی و فوری در تست‌ها.
 */
@Composable
internal fun ChessCeremonialBanner(
    event: ChessCeremonialEvent?,
    triggerSeq: Int,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val speed = LocalGameAnimationSpeed.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(triggerSeq, event, animationsEnabled) {
        if (event == null || triggerSeq <= 0 || !animationsEnabled || GamePacingConfig.instantForTests) {
            visible = false
            return@LaunchedEffect
        }
        visible = true
        val holdMs = speed.scaleDurationMs(event.baseDurationMs).coerceIn(380, 2600).toLong()
        delay(holdMs)
        visible = false
    }

    val accent = Color(event?.accentHex ?: 0xFFFDE68AL)
    val bg = Color(event?.bgHex ?: 0xEC28180BL)

    AnimatedVisibility(
        visible = visible && event != null,
        enter = fadeIn(tween(speed.scaleDurationMs(160).coerceAtLeast(60))) +
            scaleIn(tween(speed.scaleDurationMs(220).coerceAtLeast(80)), initialScale = 0.86f),
        exit = fadeOut(tween(speed.scaleDurationMs(220).coerceAtLeast(80))) +
            scaleOut(tween(speed.scaleDurationMs(180).coerceAtLeast(60)), targetScale = 1.04f),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = BorderStroke(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    listOf(ChessPalette.BrassBright, accent, ChessPalette.BrassDeep)
                )
            ),
            modifier = Modifier.testTag("chess_ceremonial_banner")
        ) {
            Text(
                text = event?.titleFa.orEmpty(),
                style = chessTightTextStyle(
                    base = MaterialTheme.typography.titleMedium,
                    fontSize = 18.sp,
                    lineHeight = 22.sp
                ),
                fontWeight = FontWeight.Black,
                color = accent,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp)
            )
        }
    }
}
