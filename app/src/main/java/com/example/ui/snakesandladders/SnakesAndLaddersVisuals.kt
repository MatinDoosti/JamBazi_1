package com.example.ui.snakesandladders

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.snakesandladders.NormalizedTilePoint
import com.example.game.snakesandladders.SnakesAndLaddersBoard
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersMode
import com.example.game.snakesandladders.SnakesAndLaddersPlayerState
import com.example.game.snakesandladders.SnakesAndLaddersSpecialTile
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.governance.PlayerId
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.motion.TileImpactRipple
import com.example.ui.motion.drawTurnedPawn3D
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * پالت رنگ اصیل «مار و پله» ایرانی:
 * چوب گردوی منبت، زه برنجی، مخمل زمردی سینی تاس، کاشی‌های عاج/نعنایی/کهربایی کهنه
 * و نشان‌های طلایی شروع (۱) و تاج پایان (۱۰۰).
 */
internal object SnakesPalette {
    val WalnutDeep = Color(0xFF1D0F07)
    val WalnutMid = Color(0xFF472713)
    val WalnutHighlight = Color(0xFF754524)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    val FeltCenter = Color(0xFF1A5E44)
    val FeltMid = Color(0xFF0E3D2C)
    val FeltDeep = Color(0xFF061E15)

    val TileIvory = Color(0xFFFAF1DB)
    val TileMint = Color(0xFFD6E9D2)
    val TileHoney = Color(0xFFF4DFA9)
    val TileParchment = Color(0xFFEBD9B4)
    val TileGoal = Color(0xFFF2B632)
    val TileStart = Color(0xFFC95A36)
    val TileInk = Color(0xFF2B1C0E)

    val ObsidianSurface = Color(0xE00C131E)
    val ObsidianActive = Color(0xF0132231)
    val EmeraldClimb = Color(0xFF10B981)
    val CrimsonBite = Color(0xFFE05263)
    val AmberBonus = Color(0xFFF59E0B)
    val SkyShield = Color(0xFF38BDF8)
    val VioletSwap = Color(0xFFA78BFA)
}

/** ایزوله‌سازی BiDi برای نمایش درست اعداد و نشان‌های ترکیبی مثل `42/100` یا `×2` داخل متن فارسی RTL. */
internal fun snakesBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val SnakesTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

internal fun snakesTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = SnakesTightLineHeightStyle
)

private val SnakesPlayerPalette: List<Color> = listOf(
    Color(0xFFE11D48), // یاقوتی
    Color(0xFF2563EB), // آبی سلطنتی
    Color(0xFFF59E0B), // طلایی
    Color(0xFF10B981)  // زمردی
)

fun snakesPlayerColor(colorIndex: Int): Color =
    SnakesPlayerPalette[colorIndex.floorMod(SnakesPlayerPalette.size)]

private fun Int.floorMod(modulus: Int): Int {
    val r = this % modulus
    return if (r < 0) r + modulus else r
}

fun snakesSpecialTileColor(tile: SnakesAndLaddersSpecialTile): Color = when (tile) {
    SnakesAndLaddersSpecialTile.SHIELD -> Color(0xFF0284C7)
    SnakesAndLaddersSpecialTile.BONUS_ROLL -> Color(0xFFD97706)
    SnakesAndLaddersSpecialTile.SWAP_CHOICE -> Color(0xFF7C3AED)
    SnakesAndLaddersSpecialTile.FREEZE_TURN -> Color(0xFF0D9488)
}

/**
 * وضعیت بصری متحرک هر مهره روی صفحه ۱۰×۱۰ مار و پله (نرمال‌شده ۰..۱).
 */
data class SnakesPawnVisualState(
    val xNorm: Float,
    val yNorm: Float,
    val liftNorm: Float = 0f,
    val scaleMultiplier: Float = 1f,
    val shakeOffsetXNorm: Float = 0f
)

/**
 * موج دایره‌ای فرود مهره در خانه مقصد.
 */
data class SnakesBoardRipple(
    val xNorm: Float,
    val yNorm: Float,
    val color: Color,
    val triggerSeq: Int
)

/**
 * افکت جرقه/برخورد روی پایه پله یا سر مار.
 */
data class SnakesBoardBurst(
    val xNorm: Float,
    val yNorm: Float,
    val style: ImpactBurstStyle,
    val triggerSeq: Int
)

/**
 * نقاط کنترل منحنی مکعبی بزیه مشترک بین رسم بدنه مار و انیمیشن سر خوردن مهره روی آن.
 */
data class SnakesCubicCurve(
    val p0: Offset,
    val c1: Offset,
    val c2: Offset,
    val p3: Offset
)

/**
 * محاسبه منحنی مکعبی بزیه یک مار در فضای نرمال‌شده (`0..1`) یا پیکسل (`side`).
 * تضمین می‌کند مهره دقیقاً روی خط بدنه مار سر می‌خورد.
 */
internal fun snakeCubicCurveFor(
    headTile: Int,
    tailTile: Int,
    side: Float = 1f
): SnakesCubicCurve {
    val pHeadNorm = SnakesAndLaddersBoard.tileCenterNormalized(headTile)
    val pTailNorm = SnakesAndLaddersBoard.tileCenterNormalized(tailTile)
    val head = Offset(pHeadNorm.xNorm * side, pHeadNorm.yNorm * side)
    val tail = Offset(pTailNorm.xNorm * side, pTailNorm.yNorm * side)
    val cell = side / SnakesAndLaddersConstants.GRID_DIM.toFloat()

    val idx = SnakesAndLaddersBoard.SNAKES.keys.indexOf(headTile).coerceAtLeast(0)
    val flipCurve = idx % 2 == 0

    val dx = tail.x - head.x
    val dy = tail.y - head.y
    val dist = hypot(dx, dy).coerceAtLeast(1e-4f)
    val nx = -dy / dist
    val ny = dx / dist
    val bendSign = if (flipCurve) 1f else -1f
    val amp = (cell * 0.78f).coerceAtMost(dist * 0.36f) * bendSign

    val c1 = Offset(head.x + dx * 0.30f + nx * amp, head.y + dy * 0.30f + ny * amp)
    val c2 = Offset(head.x + dx * 0.70f - nx * amp, head.y + dy * 0.70f - ny * amp)
    return SnakesCubicCurve(p0 = head, c1 = c1, c2 = c2, p3 = tail)
}

internal fun evalCubicBezier(curve: SnakesCubicCurve, t: Float): Offset {
    val tt = t.coerceIn(0f, 1f)
    val u = 1f - tt
    val b0 = u * u * u
    val b1 = 3f * u * u * tt
    val b2 = 3f * u * tt * tt
    val b3 = tt * tt * tt
    return Offset(
        x = b0 * curve.p0.x + b1 * curve.c1.x + b2 * curve.c2.x + b3 * curve.p3.x,
        y = b0 * curve.p0.y + b1 * curve.c1.y + b2 * curve.c2.y + b3 * curve.p3.y
    )
}

internal fun snakesTileCenterNormWithStartOffset(tile: Int): NormalizedTilePoint {
    if (tile <= 0) {
        val base = SnakesAndLaddersBoard.tileCenterNormalized(1)
        return NormalizedTilePoint(base.xNorm - 0.015f, base.yNorm + 0.022f)
    }
    return SnakesAndLaddersBoard.tileCenterNormalized(tile.coerceIn(1, SnakesAndLaddersConstants.BOARD_SIZE))
}

/**
 * قاب میز چوب گردوی واقعی (`bg_mp_wood_table.webp`) با نورپردازی سقفی گرم، سایه گوشه‌ها،
 * حاشیه برنجی دوبل و پرچ‌های گوشه — کاملاً کش‌شده در `drawWithCache`.
 * در صورت انتخاب تم دلخواه کاربر، از [GameTableBackground] با رعایت override استفاده می‌کند.
 */
@Composable
fun SnakesWoodTableShell(
    modifier: Modifier = Modifier,
    victoryGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = if (victoryGlow) GameSurfaceTheme.WOOD_BOARD else GameSurfaceTheme.CASINO_FELT_GREEN,
            respectTableThemeOverride = true,
            showInnerTrim = true,
            modifier = modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val inset = 8.dp.toPx()
                        val corner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                        val brassStroke = Stroke(width = 1.dp.toPx())
                        val brassColor = if (victoryGlow) {
                            SnakesPalette.BrassBright.copy(alpha = 0.65f)
                        } else {
                            SnakesPalette.BrassMid.copy(alpha = 0.45f)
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
            .background(SnakesPalette.WalnutDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_snakes_garden_table),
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
                            listOf(
                                Color(0x48FDE68A),
                                Color(0x20E5A408),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                Color(0x32FFF3CC),
                                Color(0x0EFFF3CC),
                                Color.Transparent
                            )
                        },
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = minDim * 0.78f
                    )
                    val vignetteBrush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x8C120803)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxDim * 0.72f
                    )
                    val railPad = (minDim * 0.014f).coerceIn(4.dp.toPx(), 8.dp.toPx())
                    val railCorner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    val railStroke = Stroke(width = 1.2.dp.toPx())
                    val railBrush = Brush.linearGradient(
                        colors = listOf(
                            SnakesPalette.BrassDeep.copy(alpha = 0.78f),
                            SnakesPalette.BrassBright.copy(alpha = 0.88f),
                            SnakesPalette.BrassMid.copy(alpha = 0.78f),
                            SnakesPalette.BrassDeep.copy(alpha = 0.78f)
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
                        colors = listOf(SnakesPalette.BrassBright, SnakesPalette.BrassMid, SnakesPalette.BrassDeep)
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
                            color = SnakesPalette.BrassBright.copy(alpha = 0.24f),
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
 * نشان تعداد مهره‌های هم‌خانه (`×2`، `×3`، `×4`) با ایزوله‌سازی BiDi.
 */
@Composable
internal fun SnakesStackCountBadge(
    count: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color(0xEE0F172A),
        border = BorderStroke(1.2.dp, accentColor),
        modifier = modifier
    ) {
        Text(
            text = snakesBidiIsolate("×${PersianDigits.format(count)}"),
            style = snakesTightTextStyle(
                base = MaterialTheme.typography.labelSmall,
                fontSize = 8.5.sp,
                lineHeight = 9.5.sp
            ),
            fontWeight = FontWeight.Black,
            color = SnakesPalette.BrassBright,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 1.dp)
        )
    }
}

/**
 * صفحه ۱۰×۱۰ مارپیچی سه‌بعدی «مار و پله» با تفکیک کامل لایه استاتیک کش‌شده (`drawWithCache`)
 * و لایه داینامیک مهره‌ها + نشانگرهای تجمع (`×N`)، همیشه در فضای مختصات LTR.
 */
@Composable
fun SnakesAndLaddersBoardView(
    state: SnakesAndLaddersState,
    modifier: Modifier = Modifier,
    visualOverrides: Map<PlayerId, SnakesPawnVisualState> = emptyMap(),
    landingRipple: SnakesBoardRipple? = null,
    activeBurst: SnakesBoardBurst? = null
) {
    val isPartyMode = state.rulesConfig.mode == SnakesAndLaddersMode.PARTY_CHALLENGE
    val activePlayerId = state.activePlayer?.playerId

    val persianLabels = remember {
        Array(SnakesAndLaddersConstants.BOARD_SIZE + 1) { tile ->
            if (tile == 0) "" else PersianDigits.format(tile)
        }
    }

    // محاسبه گروه‌های مهره‌های هم‌خانه برای نمایش نشان `×N`
    val crowdedStacks = remember(state.players, visualOverrides.keys.toSet()) {
        state.players
            .filter { it.playerId !in visualOverrides }
            .groupBy { if (it.position <= 0) 1 else it.position.coerceIn(1, SnakesAndLaddersConstants.BOARD_SIZE) }
            .filterValues { it.size >= 2 }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SnakesPalette.WalnutDeep,
            border = BorderStroke(
                width = 2.5.dp,
                brush = Brush.linearGradient(
                    listOf(
                        SnakesPalette.BrassBright,
                        SnakesPalette.BrassMid,
                        SnakesPalette.BrassDeep,
                        SnakesPalette.BrassMid
                    )
                )
            ),
            modifier = modifier
                .aspectRatio(1f)
                .testTag("snakes_board_canvas")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val bezelBrush = Brush.linearGradient(
                            colors = listOf(
                                SnakesPalette.WalnutHighlight,
                                SnakesPalette.WalnutMid,
                                SnakesPalette.WalnutDeep
                            ),
                            start = Offset.Zero,
                            end = Offset(w, h)
                        )
                        val rivetR = 2.4.dp.toPx()
                        val rivetOff = 4.6.dp.toPx()
                        val rivets = listOf(
                            Offset(rivetOff, rivetOff),
                            Offset(w - rivetOff, rivetOff),
                            Offset(rivetOff, h - rivetOff),
                            Offset(w - rivetOff, h - rivetOff)
                        )
                        val rivetBrush = Brush.radialGradient(
                            colors = listOf(SnakesPalette.BrassBright, SnakesPalette.BrassMid, SnakesPalette.BrassDeep)
                        )
                        onDrawBehind {
                            drawRect(brush = bezelBrush)
                            // Subtle 3D carved wood slab lip along bottom edge
                            drawRect(
                                color = Color(0xFF130903),
                                topLeft = Offset(0f, h - 3.5.dp.toPx()),
                                size = Size(w, 3.5.dp.toPx())
                            )
                            rivets.forEach { pt ->
                                drawCircle(
                                    color = Color(0x66000000),
                                    radius = rivetR * 1.2f,
                                    center = Offset(pt.x + 0.5f, pt.y + 0.8f)
                                )
                                drawCircle(brush = rivetBrush, radius = rivetR, center = pt)
                            }
                        }
                    }
                    .padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 10.dp)
            ) {
                val density = LocalDensity.current
                val sidePx = with(density) { minOf(maxWidth, maxHeight).toPx() }

                // لایه ۱: صفحه ۱۰×۱۰، مدالیون شروع/پایان، پله‌های چوبی و مارهای مصور (Zero-Allocation)
                SnakesStaticBoardCanvas(
                    isPartyMode = isPartyMode,
                    persianLabels = persianLabels,
                    modifier = Modifier.fillMaxSize()
                )

                // نشان تاج زرین سه‌بعدی روی خانه ۱۰۰
                val goalTileCoord = remember {
                    SnakesAndLaddersBoard.tileToGridCoord(SnakesAndLaddersConstants.BOARD_SIZE)
                }
                val cellPx = sidePx / SnakesAndLaddersConstants.GRID_DIM.toFloat()
                val crownSizeDp = with(density) { (cellPx * 0.62f).toDp().coerceIn(14.dp, 28.dp) }
                val crownSizePx = with(density) { crownSizeDp.toPx() }
                Image(
                    painter = painterResource(id = R.drawable.ic_sal_crown_finish),
                    contentDescription = "خانه پایان ۱۰۰",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(crownSizeDp)
                        .offset {
                            IntOffset(
                                x = ((goalTileCoord.colFromLeft + 0.5f) * cellPx - crownSizePx / 2f).roundToInt(),
                                y = ((goalTileCoord.rowFromTop + 0.62f) * cellPx - crownSizePx / 2f).roundToInt()
                            )
                        }
                )

                // لایه ۲: مهره‌های سه‌بعدی خراطی‌شده و نشانگرهای سپر/یخ (Dynamic)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val side = minOf(size.width, size.height)
                    if (side <= 4f) return@Canvas
                    val cell = side / SnakesAndLaddersConstants.GRID_DIM.toFloat()
                    drawTurnedPlayersOnBoard(
                        players = state.players,
                        activePlayerId = activePlayerId,
                        visualOverrides = visualOverrides,
                        side = side,
                        cell = cell
                    )
                }

                // نشان BiDi تعداد مهره‌های هم‌خانه (`×2` .. `×4`) بالای خوشه
                crowdedStacks.forEach { (tile, group) ->
                    val centerNorm = if (group.all { it.position <= 0 }) {
                        snakesTileCenterNormWithStartOffset(0)
                    } else {
                        SnakesAndLaddersBoard.tileCenterNormalized(tile)
                    }
                    val badgeAccent = snakesPlayerColor(group.first().colorIndex)
                    val offsetX = (centerNorm.xNorm * sidePx - with(density) { 10.dp.toPx() }).roundToInt()
                    val offsetY = (centerNorm.yNorm * sidePx - sidePx / 10f * 0.62f).roundToInt()
                        .coerceAtLeast(2)
                    SnakesStackCountBadge(
                        count = group.size,
                        accentColor = badgeAccent,
                        modifier = Modifier.offset { IntOffset(offsetX, offsetY) }
                    )
                }

                // موج فرود روی خانه مقصد
                landingRipple?.let { ripple ->
                    TileImpactRipple(
                        center = Offset(ripple.xNorm * sidePx, ripple.yNorm * sidePx),
                        color = ripple.color,
                        trigger = ripple.triggerSeq,
                        maxRadiusPx = sidePx / 10f * 0.72f,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // انفجار/جرقه روی پایه پله یا سر مار
                activeBurst?.let { burst ->
                    val burstSizeDp = with(density) { (sidePx / 10f * 2.2f).toDp() }
                    val burstHalfPx = with(density) { burstSizeDp.toPx() / 2f }
                    ImpactBurstEffect(
                        trigger = burst.triggerSeq,
                        style = burst.style,
                        size = burstSizeDp,
                        modifier = Modifier.offset {
                            IntOffset(
                                x = (burst.xNorm * sidePx - burstHalfPx).roundToInt(),
                                y = (burst.yNorm * sidePx - burstHalfPx).roundToInt()
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * لایه ایستا و کش‌شده صفحه مار و پله با `Modifier.drawWithCache`:
 * تمام گرادیان‌ها، مختصات نردبان‌ها، نقاط بزیه مارها، فونت‌ها و تاج خانه ۱۰۰ فقط یک بار محاسبه می‌شوند.
 */
@Composable
private fun SnakesStaticBoardCanvas(
    isPartyMode: Boolean,
    persianLabels: Array<String>,
    modifier: Modifier = Modifier
) {
    val numberPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val badgePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Box(
        modifier = modifier.drawWithCache {
            val side = minOf(size.width, size.height)
            if (side <= 4f) {
                return@drawWithCache onDrawBehind {}
            }
            val dim = SnakesAndLaddersConstants.GRID_DIM
            val cell = side / dim.toFloat()

            numberPaint.textSize = (cell * 0.27f).coerceAtLeast(8f)
            badgePaint.textSize = (cell * 0.28f).coerceAtLeast(9f)

            val trimStroke = Stroke(width = 1.9.dp.toPx())
            val innerShadowStroke = Stroke(width = 1.dp.toPx())
            val woodBaseBrush = Brush.linearGradient(
                colors = listOf(
                    SnakesPalette.WalnutHighlight,
                    SnakesPalette.WalnutMid,
                    SnakesPalette.WalnutDeep
                ),
                start = Offset.Zero,
                end = Offset(side, side)
            )

            // پیش‌محاسبه نقاط منحنی مارها برای حذف کامل تخصیص حافظه در رسم
            data class CachedSnake(
                val curve: SnakesCubicCurve,
                val points: Array<Offset>,
                val paletteIndex: Int
            )
            val cachedSnakes = SnakesAndLaddersBoard.SNAKES.entries.mapIndexed { idx, (head, tail) ->
                val curve = snakeCubicCurveFor(head, tail, side)
                val segments = 30
                val pts = Array(segments + 1) { i ->
                    evalCubicBezier(curve, i.toFloat() / segments.toFloat())
                }
                CachedSnake(curve = curve, points = pts, paletteIndex = idx % 4)
            }

            // پیش‌محاسبه مسیر تاج زرین و هاله خانه ۱۰۰
            val goalCoord = SnakesAndLaddersBoard.tileToGridCoord(SnakesAndLaddersConstants.BOARD_SIZE)
            val goalTopLeft = Offset(goalCoord.colFromLeft * cell, goalCoord.rowFromTop * cell)
            val goalCenter = Offset(goalTopLeft.x + cell * 0.5f, goalTopLeft.y + cell * 0.62f)
            val crownW = cell * 0.28f
            val crownH = cell * 0.17f
            val crownPath = Path().apply {
                moveTo(goalCenter.x - crownW, goalCenter.y + crownH * 0.62f)
                lineTo(goalCenter.x - crownW * 0.90f, goalCenter.y - crownH * 0.62f)
                lineTo(goalCenter.x - crownW * 0.34f, goalCenter.y)
                lineTo(goalCenter.x, goalCenter.y - crownH * 1.10f)
                lineTo(goalCenter.x + crownW * 0.34f, goalCenter.y)
                lineTo(goalCenter.x + crownW * 0.90f, goalCenter.y - crownH * 0.62f)
                lineTo(goalCenter.x + crownW, goalCenter.y + crownH * 0.62f)
                close()
            }

            // پیش‌محاسبه مدالیون شروع (خانه ۱)
            val startCoord = SnakesAndLaddersBoard.tileToGridCoord(1)
            val startTopLeft = Offset(startCoord.colFromLeft * cell, startCoord.rowFromTop * cell)
            val startMedallionCenter = Offset(startTopLeft.x + cell * 0.44f, startTopLeft.y + cell * 0.66f)
            val startStarPath = buildStarPath(startMedallionCenter, cell * 0.18f, cell * 0.085f, 8)

            // پیش‌محاسبه روکش گرم نور سقفی روی صفحه چاپی
            val parchmentGlaze = Brush.radialGradient(
                colors = listOf(Color(0x1CFFF6D8), Color.Transparent, Color(0x282A1405)),
                center = Offset(side * 0.5f, side * 0.46f),
                radius = side * 0.72f
            )

            onDrawBehind {
                drawRect(brush = woodBaseBrush, size = Size(side, side))

                // ۱. کاشی‌های ۱۰×۱۰ مارپیچی با تم کلاسیک عاج/نعنایی/کهربایی
                drawSerpentineTiles(
                    cell = cell,
                    isPartyMode = isPartyMode,
                    persianLabels = persianLabels,
                    numberPaint = numberPaint,
                    badgePaint = badgePaint,
                    goalCenter = goalCenter,
                    crownPath = crownPath,
                    startMedallionCenter = startMedallionCenter,
                    startStarPath = startStarPath
                )

                // ۲. روکش نرم نورانی روی صفحه
                drawRect(brush = parchmentGlaze, size = Size(side, side))

                // ۳. نردبان‌های چوبی سه‌بعدی با سایه افتاده، پله‌ها و پرچ‌های برنجی
                for ((bottom, top) in SnakesAndLaddersBoard.LADDERS) {
                    val pStart = SnakesAndLaddersBoard.tileCenterNormalized(bottom)
                    val pEnd = SnakesAndLaddersBoard.tileCenterNormalized(top)
                    drawWoodenLadder3D(
                        start = Offset(pStart.xNorm * side, pStart.yNorm * side),
                        end = Offset(pEnd.xNorm * side, pEnd.yNorm * side),
                        cell = cell
                    )
                }

                // ۴. مارهای مصور سه‌بعدی با ۴ پالت متمایز، پولک‌های بدن، چشم‌های درخشان و زبان دوشاخه
                cachedSnakes.forEach { snake ->
                    drawIllustratedSnake3D(
                        curve = snake.curve,
                        pts = snake.points,
                        cell = cell,
                        paletteIndex = snake.paletteIndex
                    )
                }

                // ۵. زه برنجی زرین و سایه داخلی دور صفحه
                drawRect(
                    color = SnakesPalette.BrassMid.copy(alpha = 0.92f),
                    topLeft = Offset.Zero,
                    size = Size(side, side),
                    style = trimStroke
                )
                drawRect(
                    color = Color(0x40000000),
                    topLeft = Offset(1.5f, 1.5f),
                    size = Size((side - 3f).coerceAtLeast(1f), (side - 3f).coerceAtLeast(1f)),
                    style = innerShadowStroke
                )
            }
        }
    )
}

private fun buildStarPath(center: Offset, outerR: Float, innerR: Float, points: Int): Path {
    val path = Path()
    val step = PI / points.toDouble()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = i * step - PI / 2.0
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawSerpentineTiles(
    cell: Float,
    isPartyMode: Boolean,
    persianLabels: Array<String>,
    numberPaint: Paint,
    badgePaint: Paint,
    goalCenter: Offset,
    crownPath: Path,
    startMedallionCenter: Offset,
    startStarPath: Path
) {
    val dim = SnakesAndLaddersConstants.GRID_DIM

    for (row in 0 until dim) {
        for (col in 0 until dim) {
            val tile = SnakesAndLaddersBoard.gridCoordToTile(rowFromTop = row, colFromLeft = col)
            val special = if (isPartyMode) {
                SnakesAndLaddersBoard.specialTileAt(tile, SnakesAndLaddersMode.PARTY_CHALLENGE)
            } else {
                null
            }
            val topLeft = Offset(col * cell, row * cell)
            val baseFill = when {
                tile == SnakesAndLaddersConstants.BOARD_SIZE -> SnakesPalette.TileGoal
                tile == 1 -> SnakesPalette.TileStart
                special != null -> lerp(SnakesPalette.TileIvory, snakesSpecialTileColor(special), 0.24f)
                (row + col) % 2 == 0 -> SnakesPalette.TileIvory
                tile % 5 == 0 -> SnakesPalette.TileHoney
                (row % 2 == 0) -> SnakesPalette.TileMint
                else -> SnakesPalette.TileParchment
            }

            // گرادیان کهنه گرم برای حس کاشی چاپی اصیل
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lerp(baseFill, Color.White, 0.26f),
                        baseFill,
                        lerp(baseFill, Color(0xFF6B4E2E), 0.10f)
                    ),
                    startY = topLeft.y,
                    endY = topLeft.y + cell
                ),
                topLeft = topLeft,
                size = Size(cell, cell)
            )

            // لبه روشن بالا و خط مرزی ظریف چاپی
            drawLine(
                color = Color.White.copy(alpha = 0.52f),
                start = topLeft + Offset(1f, 1f),
                end = topLeft + Offset(cell - 1f, 1f),
                strokeWidth = 0.9f
            )
            drawRect(
                color = Color(0x364A2E14),
                topLeft = topLeft,
                size = Size(cell, cell),
                style = Stroke(width = 0.8f)
            )

            // مدالیون طلایی شروع روی خانه ۱
            if (tile == 1) {
                drawCircle(
                    color = Color(0x45000000),
                    radius = cell * 0.22f,
                    center = startMedallionCenter + Offset(0.7f, 1.2f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SnakesPalette.BrassBright, SnakesPalette.BrassMid, SnakesPalette.BrassDeep),
                        center = startMedallionCenter - Offset(cell * 0.05f, cell * 0.05f),
                        radius = cell * 0.34f
                    ),
                    radius = cell * 0.21f,
                    center = startMedallionCenter
                )
                drawPath(path = startStarPath, color = Color(0xFF7C2D12))
            }

            // مدالیون تاجدار زرین روی خانه ۱۰۰
            if (tile == SnakesAndLaddersConstants.BOARD_SIZE) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF8DC), SnakesPalette.BrassMid.copy(alpha = 0.55f), Color.Transparent),
                        center = goalCenter,
                        radius = cell * 0.44f
                    ),
                    radius = cell * 0.42f,
                    center = goalCenter
                )
                drawCircle(
                    color = Color(0xFF92400E).copy(alpha = 0.25f),
                    radius = cell * 0.32f,
                    center = goalCenter,
                    style = Stroke(width = 1.2f)
                )
                drawPath(path = crownPath, color = Color(0xFFFFFBEB))
                drawPath(
                    path = crownPath,
                    color = Color(0xFF92400E),
                    style = Stroke(width = 1.25f, join = StrokeJoin.Round)
                )
            }

            // شماره فارسی خوانا
            numberPaint.color = when {
                tile == 1 -> Color.White.toArgb()
                tile == SnakesAndLaddersConstants.BOARD_SIZE -> Color(0xFF451A03).toArgb()
                else -> SnakesPalette.TileInk.toArgb()
            }
            drawContext.canvas.nativeCanvas.drawText(
                persianLabels[tile],
                topLeft.x + cell - cell * 0.11f,
                topLeft.y + cell * 0.30f,
                numberPaint
            )

            // نشان برجسته خانه‌های ویژه حالت دورهمی
            if (special != null) {
                val badgeColor = snakesSpecialTileColor(special)
                val center = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.65f)
                val r = cell * 0.25f
                drawCircle(color = Color(0x38000000), radius = r, center = center + Offset(0.8f, 1.4f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(lerp(badgeColor, Color.White, 0.28f), badgeColor, lerp(badgeColor, Color.Black, 0.18f)),
                        center = center - Offset(r * 0.25f, r * 0.25f),
                        radius = r * 1.4f
                    ),
                    radius = r,
                    center = center
                )
                drawCircle(
                    color = SnakesPalette.BrassBright.copy(alpha = 0.90f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.2f)
                )
                val symbol = when (special) {
                    SnakesAndLaddersSpecialTile.SHIELD -> "س"
                    SnakesAndLaddersSpecialTile.BONUS_ROLL -> "+"
                    SnakesAndLaddersSpecialTile.SWAP_CHOICE -> "⇄"
                    SnakesAndLaddersSpecialTile.FREEZE_TURN -> "❄"
                }
                badgePaint.color = Color.White.toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    symbol,
                    center.x,
                    center.y + badgePaint.textSize * 0.36f,
                    badgePaint
                )
            }
        }
    }
}

private fun DrawScope.drawWoodenLadder3D(
    start: Offset,
    end: Offset,
    cell: Float
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx, dy)
    if (dist < 1f) return
    val nx = -dy / dist
    val ny = dx / dist
    val halfWidth = cell * 0.19f

    val sLeft = Offset(start.x + nx * halfWidth, start.y + ny * halfWidth)
    val sRight = Offset(start.x - nx * halfWidth, start.y - ny * halfWidth)
    val eLeft = Offset(end.x + nx * halfWidth, end.y + ny * halfWidth)
    val eRight = Offset(end.x - nx * halfWidth, end.y - ny * halfWidth)
    val shadowShift = Offset(cell * 0.085f, cell * 0.115f)

    // سایه نرم افتاده زیر نردبان
    drawLine(Color(0x3D000000), sLeft + shadowShift, eLeft + shadowShift, cell * 0.135f, StrokeCap.Round)
    drawLine(Color(0x3D000000), sRight + shadowShift, eRight + shadowShift, cell * 0.135f, StrokeCap.Round)

    // پله‌های چوبی استوانه‌ای با سایه زیرین
    val rungCount = (dist / (cell * 0.41f)).toInt().coerceIn(3, 14)
    for (i in 1 until rungCount) {
        val t = i.toFloat() / rungCount.toFloat()
        val rStart = Offset(sLeft.x + (eLeft.x - sLeft.x) * t, sLeft.y + (eLeft.y - sLeft.y) * t)
        val rEnd = Offset(sRight.x + (eRight.x - sRight.x) * t, sRight.y + (eRight.y - sRight.y) * t)
        drawLine(Color(0x34000000), rStart + Offset(0f, cell * 0.05f), rEnd + Offset(0f, cell * 0.05f), cell * 0.095f, StrokeCap.Round)
        drawLine(Color(0xFF4F280D), rStart, rEnd, cell * 0.115f, StrokeCap.Round)
        drawLine(Color(0xFFD69838), rStart, rEnd, cell * 0.072f, StrokeCap.Round)
        drawLine(Color(0xFFFFEBB8), rStart, rEnd, cell * 0.026f, StrokeCap.Round)
    }

    // ریل‌های موازی چوبی سه‌بعدی با درخشش لبه نورانی
    listOf(sLeft to eLeft, sRight to eRight).forEach { (a, b) ->
        drawLine(Color(0xFF3E1F09), a, b, cell * 0.14f, StrokeCap.Round)
        drawLine(Color(0xFFB77422), a, b, cell * 0.092f, StrokeCap.Round)
        drawLine(Color(0xFFFDE5A6), a - Offset(nx * 0.9f, ny * 0.9f), b - Offset(nx * 0.9f, ny * 0.9f), cell * 0.032f, StrokeCap.Round)
    }

    // سرپوش و اتصال برنجی سر و ته نردبان
    listOf(sLeft, sRight, eLeft, eRight).forEach { cap ->
        drawCircle(color = SnakesPalette.BrassDeep, radius = cell * 0.068f, center = cap)
        drawCircle(color = SnakesPalette.BrassBright, radius = cell * 0.034f, center = cap)
    }

    // پرچ‌های برنجی محل اتصال پله‌ها به ریل
    for (i in 1 until rungCount) {
        val t = i.toFloat() / rungCount.toFloat()
        val rStart = Offset(sLeft.x + (eLeft.x - sLeft.x) * t, sLeft.y + (eLeft.y - sLeft.y) * t)
        val rEnd = Offset(sRight.x + (eRight.x - sRight.x) * t, sRight.y + (eRight.y - sRight.y) * t)
        drawCircle(color = Color(0xFF3B1D09), radius = cell * 0.032f, center = rStart)
        drawCircle(color = SnakesPalette.BrassMid, radius = cell * 0.017f, center = rStart)
        drawCircle(color = Color(0xFF3B1D09), radius = cell * 0.032f, center = rEnd)
        drawCircle(color = SnakesPalette.BrassMid, radius = cell * 0.017f, center = rEnd)
    }
}

private fun DrawScope.drawIllustratedSnake3D(
    curve: SnakesCubicCurve,
    pts: Array<Offset>,
    cell: Float,
    paletteIndex: Int
) {
    val (bodyColor, scaleColor, darkOutline, highlightColor) = when (paletteIndex) {
        0 -> listOf(Color(0xFF15803D), Color(0xFFFEF08A), Color(0xFF052E16), Color(0xFF4ADE80)) // زمردی و طلایی
        1 -> listOf(Color(0xFFDC5415), Color(0xFFFDE68A), Color(0xFF6B220B), Color(0xFFFB923C)) // سفالی و کهربایی
        2 -> listOf(Color(0xFF6D28D9), Color(0xFFF5D0FE), Color(0xFF3B0764), Color(0xFFA78BFA)) // بنفش ایرانی
        else -> listOf(Color(0xFF0F766E), Color(0xFFA7F3D0), Color(0xFF042F2E), Color(0xFF2DD4BF)) // فیروزه‌ای تیره
    }

    val segments = pts.lastIndex
    val shadowOff = Offset(cell * 0.055f, cell * 0.085f)

    // ۱. سایه نرم زیر بدن مار
    for (i in 0 until segments) {
        val t = i.toFloat() / segments.toFloat()
        val width = cell * (0.29f * (1f - t * 0.74f))
        drawLine(
            color = Color(0x38000000),
            start = pts[i] + shadowOff,
            end = pts[i + 1] + shadowOff,
            strokeWidth = width * 1.06f,
            cap = StrokeCap.Round
        )
    }

    // ۲. حاشیه تیره بیرونی
    for (i in 0 until segments) {
        val t = i.toFloat() / segments.toFloat()
        val width = cell * (0.265f * (1f - t * 0.74f))
        drawLine(
            color = darkOutline,
            start = pts[i],
            end = pts[i + 1],
            strokeWidth = width,
            cap = StrokeCap.Round
        )
    }

    // ۳. بدنه اصلی + پولک‌های لوزی/بیضی متناوب + برق استوانه‌ای
    for (i in 0 until segments) {
        val t = i.toFloat() / segments.toFloat()
        val width = cell * (0.205f * (1f - t * 0.74f))
        drawLine(
            color = bodyColor,
            start = pts[i],
            end = pts[i + 1],
            strokeWidth = width,
            cap = StrokeCap.Round
        )
        if (i in 2 until segments - 2 && i % 2 == 0) {
            drawCircle(
                color = scaleColor.copy(alpha = 0.86f),
                radius = width * 0.34f,
                center = (pts[i] + pts[i + 1]) * 0.5f
            )
            drawCircle(
                color = darkOutline.copy(alpha = 0.35f),
                radius = width * 0.14f,
                center = (pts[i] + pts[i + 1]) * 0.5f
            )
        }
        if (i < segments - 4) {
            drawLine(
                color = highlightColor.copy(alpha = 0.48f),
                start = pts[i] - Offset(0f, width * 0.18f),
                end = pts[i + 1] - Offset(0f, width * 0.18f),
                strokeWidth = (width * 0.21f).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
        }
    }

    // ۴. سر بانمک و گوشتی مار با چشمان طلایی و زبان دوشاخه
    val head = curve.p0
    val angle = atan2(head.y - curve.c1.y, head.x - curve.c1.x)
    val headR = cell * 0.25f

    drawCircle(color = Color(0x42000000), radius = headR * 1.10f, center = head + shadowOff)

    val tongueStart = head + Offset(cos(angle) * headR * 0.82f, sin(angle) * headR * 0.82f)
    val tongueTip = head + Offset(cos(angle) * headR * 1.72f, sin(angle) * headR * 1.72f)
    val fork1 = tongueTip + Offset(cos(angle + 0.55f) * headR * 0.44f, sin(angle + 0.55f) * headR * 0.44f)
    val fork2 = tongueTip + Offset(cos(angle - 0.55f) * headR * 0.44f, sin(angle - 0.55f) * headR * 0.44f)
    drawLine(Color(0xFFEF4444), tongueStart, tongueTip, (cell * 0.044f).coerceAtLeast(1.8f), StrokeCap.Round)
    drawLine(Color(0xFFEF4444), tongueTip, fork1, (cell * 0.032f).coerceAtLeast(1.4f), StrokeCap.Round)
    drawLine(Color(0xFFEF4444), tongueTip, fork2, (cell * 0.032f).coerceAtLeast(1.4f), StrokeCap.Round)

    drawCircle(color = darkOutline, radius = headR * 1.13f, center = head)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlightColor, bodyColor, darkOutline),
            center = head - Offset(headR * 0.28f, headR * 0.28f),
            radius = headR * 1.6f
        ),
        radius = headR,
        center = head
    )

    // دو چشم درشت با مردمک و نقطه نور
    val eyeOffset = headR * 0.48f
    listOf(angle + 0.58f, angle - 0.58f).forEach { eyeAngle ->
        val eye = Offset(head.x + cos(eyeAngle) * eyeOffset, head.y + sin(eyeAngle) * eyeOffset)
        drawCircle(color = Color.White, radius = headR * 0.30f, center = eye)
        drawCircle(
            color = Color(0xFF0F172A),
            radius = headR * 0.16f,
            center = eye + Offset(cos(angle) * headR * 0.06f, sin(angle) * headR * 0.06f)
        )
        drawCircle(color = Color.White, radius = headR * 0.07f, center = eye - Offset(headR * 0.08f, headR * 0.08f))
    }
}

private fun DrawScope.drawTurnedPlayersOnBoard(
    players: List<SnakesAndLaddersPlayerState>,
    activePlayerId: PlayerId?,
    visualOverrides: Map<PlayerId, SnakesPawnVisualState>,
    side: Float,
    cell: Float
) {
    val clusterOffsets = listOf(
        Offset(-0.20f, -0.07f),
        Offset(0.20f, -0.07f),
        Offset(-0.20f, 0.21f),
        Offset(0.20f, 0.21f)
    )

    val staticGroups = players
        .filter { it.playerId !in visualOverrides }
        .groupBy { if (it.position <= 0) 1 else it.position.coerceIn(1, SnakesAndLaddersConstants.BOARD_SIZE) }

    data class DrawCmd(
        val baseCenter: Offset,
        val pawnSizePx: Float,
        val color: Color,
        val isActive: Boolean,
        val liftPx: Float,
        val shadowScale: Float,
        val shadowAlpha: Float,
        val hasShield: Boolean,
        val isFrozen: Boolean,
        val sortY: Float
    )

    val drawList = ArrayList<DrawCmd>(players.size)

    players.forEach { player ->
        val override = visualOverrides[player.playerId]
        val isActive = player.playerId == activePlayerId
        val pawnColor = snakesPlayerColor(player.colorIndex)

        if (override != null) {
            val baseCenter = Offset(
                x = (override.xNorm + override.shakeOffsetXNorm) * side,
                y = override.yNorm * side + cell * 0.22f
            )
            val liftPx = override.liftNorm * side
            val pawnSizePx = cell * 0.72f * override.scaleMultiplier
            drawList += DrawCmd(
                baseCenter = baseCenter,
                pawnSizePx = pawnSizePx,
                color = pawnColor,
                isActive = true,
                liftPx = liftPx,
                shadowScale = (1f - override.liftNorm * 3.5f).coerceIn(0.55f, 1f),
                shadowAlpha = (0.42f - override.liftNorm * 2.2f).coerceIn(0.16f, 0.44f),
                hasShield = player.shields > 0,
                isFrozen = player.frozenTurns > 0,
                sortY = 10_000f + baseCenter.y
            )
        } else {
            val tileKey = if (player.position <= 0) 1 else player.position.coerceIn(1, SnakesAndLaddersConstants.BOARD_SIZE)
            val siblings = staticGroups[tileKey].orEmpty()
            val idx = siblings.indexOfFirst { it.playerId == player.playerId }.coerceAtLeast(0)
            val baseNorm = snakesTileCenterNormWithStartOffset(player.position)
            val off = if (siblings.size <= 1) Offset.Zero else clusterOffsets[idx % clusterOffsets.size] * cell
            val center = Offset(baseNorm.xNorm * side + off.x, baseNorm.yNorm * side + off.y + cell * 0.22f)
            val pawnSizePx = if (siblings.size <= 1) cell * 0.70f else cell * 0.56f
            drawList += DrawCmd(
                baseCenter = center,
                pawnSizePx = pawnSizePx,
                color = pawnColor,
                isActive = isActive,
                liftPx = 0f,
                shadowScale = 1f,
                shadowAlpha = 0.40f,
                hasShield = player.shields > 0,
                isFrozen = player.frozenTurns > 0,
                sortY = center.y
            )
        }
    }

    drawList.sortedBy { it.sortY }.forEach { cmd ->
        // هاله طلایی زیر مهره بازیکن فعال
        if (cmd.isActive) {
            val haloCenter = Offset(cmd.baseCenter.x, cmd.baseCenter.y + cmd.pawnSizePx * 0.04f)
            val haloR = cmd.pawnSizePx * 0.54f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SnakesPalette.BrassBright.copy(alpha = 0.58f),
                        SnakesPalette.BrassMid.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = haloCenter,
                    radius = haloR
                ),
                radius = haloR,
                center = haloCenter
            )
        }

        drawTurnedPawn3D(
            baseCenter = cmd.baseCenter,
            pawnSize = cmd.pawnSizePx,
            color = cmd.color,
            highlightBorder = cmd.isActive,
            liftPx = cmd.liftPx,
            shadowScale = cmd.shadowScale,
            shadowAlpha = cmd.shadowAlpha
        )

        // نشان کوچک سپر / یخ کنار سر مهره
        val badgeR = cmd.pawnSizePx * 0.16f
        val headY = cmd.baseCenter.y - cmd.liftPx - cmd.pawnSizePx * 0.62f
        if (cmd.hasShield) {
            val sc = Offset(cmd.baseCenter.x + cmd.pawnSizePx * 0.28f, headY)
            drawCircle(color = Color(0xFF0284C7), radius = badgeR, center = sc)
            drawCircle(color = Color.White, radius = badgeR, center = sc, style = Stroke(width = 1.2f))
        }
        if (cmd.isFrozen) {
            val fc = Offset(cmd.baseCenter.x - cmd.pawnSizePx * 0.28f, headY)
            drawCircle(color = Color(0xFF0D9488), radius = badgeR, center = fc)
            drawCircle(color = Color(0xFFCCFBF1), radius = badgeR, center = fc, style = Stroke(width = 1.2f))
        }
    }
}

/**
 * تاس عاجی خوانا با خال‌های لاکی قرمز برای ۱ و آبنوس تیره برای ۲ تا ۶.
 */
@Composable
fun SnakesDiceFace(
    value: Int,
    modifier: Modifier = Modifier
) {
    val safeVal = value.coerceIn(1, 6)
    Canvas(modifier = modifier) {
        val side = minOf(size.width, size.height)
        val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f)
        val corner = CornerRadius(side * 0.2f, side * 0.2f)
        drawRoundRect(
            color = Color(0x36000000),
            topLeft = topLeft + Offset(0f, side * 0.05f),
            size = Size(side, side),
            cornerRadius = corner
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFFDF7), Color(0xFFF3E4C6)),
                startY = topLeft.y,
                endY = topLeft.y + side
            ),
            topLeft = topLeft,
            size = Size(side, side),
            cornerRadius = corner
        )
        drawRoundRect(
            color = SnakesPalette.BrassMid,
            topLeft = topLeft,
            size = Size(side, side),
            cornerRadius = corner,
            style = Stroke(width = 1.8.dp.toPx())
        )
        val pipColor = if (safeVal == 1) Color(0xFFB91C1C) else Color(0xFF1F2937)
        val pipR = side * 0.095f
        val pips: List<Pair<Float, Float>> = when (safeVal) {
            1 -> listOf(0.5f to 0.5f)
            2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
            3 -> listOf(0.26f to 0.26f, 0.5f to 0.5f, 0.74f to 0.74f)
            4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
            5 -> listOf(0.26f to 0.26f, 0.74f to 0.26f, 0.5f to 0.5f, 0.26f to 0.74f, 0.74f to 0.74f)
            else -> listOf(
                0.28f to 0.24f, 0.72f to 0.24f,
                0.28f to 0.5f, 0.72f to 0.5f,
                0.28f to 0.76f, 0.72f to 0.76f
            )
        }
        pips.forEach { (fx, fy) ->
            drawCircle(
                color = pipColor,
                radius = pipR,
                center = Offset(topLeft.x + side * fx, topLeft.y + side * fy)
            )
        }
    }
}
