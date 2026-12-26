package com.example.ui.tajershahr

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.tajershahr.TajerBoardTile
import com.example.game.tajershahr.TajerCard
import com.example.game.tajershahr.TajerCardDeckType
import com.example.game.tajershahr.TajerCardEffect
import com.example.game.tajershahr.TajerColorGroup
import com.example.game.tajershahr.TajerShahrBoardAndDecks
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.tajershahr.TajerShahrState
import com.example.game.tajershahr.TajerTileType
import com.example.game.tajershahr.TajerTurnPhase
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.DualDice3D
import com.example.ui.motion.TileImpactRipple
import kotlin.math.roundToInt

/**
 * پالت اصیل نسخه فیزیکی چوبی «مونوپولی» (چوب بلوط و گردو، کاغذ کهنه، برنج آنتیک و نوارهای کلاسیک محله‌ها).
 */
object TajerShahrPalette {
    val WoodDark = Color(0xFF2B180B)
    val WoodMid = Color(0xFF4F2F18)
    val WoodLight = Color(0xFF7B4A26)
    val WoodHighlight = Color(0xFFA76A38)
    val WoodBorder = Color(0xFF231308)

    val BrassGold = Color(0xFFF59E0B)
    val SoftGold = Color(0xFFFDE68A)
    val ActiveGlow = Color(0xFFFACC15)

    val BoardFrame = Color(0xFF2D1B0F)
    val BoardGridLine = Color(0xFF4C3928)
    val Parchment = Color(0xFFEFE5C6)
    val ParchmentBright = Color(0xFFF8F2DF)
    val ParchmentDeep = Color(0xFFE3D5AC)
    val ParchmentMortgaged = Color(0xFFC8BFA9)

    val InkDark = Color(0xFF1F160E)
    val InkMuted = Color(0xFF554636)
    val PriceGreen = Color(0xFF166534)
    val DangerRed = Color(0xFFB91C1C)
    val EmeraldBtnTop = Color(0xFF22C55E)
    val EmeraldBtnBottom = Color(0xFF15803D)

    val ChanceCardBg = Color(0xFFFFF3C4)
    val ChanceCardAccent = Color(0xFFB45309)
    val ChestCardBg = Color(0xFFDCE8D2)
    val ChestCardAccent = Color(0xFF1E5631)

    val StartRed = Color(0xFFDC2626)
    val StartBg = Color(0xFFF4E6BF)
    val CornerBg = Color(0xFFECE0BD)
    val StationBg = Color(0xFFEDE4C9)
    val UtilityBg = Color(0xFFEDE5CD)
    val TaxBg = Color(0xFFF0E2BA)

    // Matches the 4 realistic 3D pawn sprites in exact order: Blue, Purple, Green, Gold
    val playerPawnColors: List<Color> = listOf(
        Color(0xFF2563EB), // آبی
        Color(0xFFA855F7), // بنفش
        Color(0xFF16A34A), // سبز
        Color(0xFFEAB308), // طلایی
        Color(0xFF0EA5E9), // آبی آسمانی (نفر ۵)
        Color(0xFFE11D48)  // زرشکی (نفر ۶)
    )

    fun pawnDrawableForIndex(playerIndex: Int): Int = when (playerIndex.mod(4)) {
        0 -> R.drawable.ic_mp_pawn_blue
        1 -> R.drawable.ic_mp_pawn_purple
        2 -> R.drawable.ic_mp_pawn_green
        else -> R.drawable.ic_mp_pawn_gold
    }

    fun colorForGroup(group: TajerColorGroup?): Color = when (group) {
        TajerColorGroup.BROWN -> Color(0xFF7C3F19)
        TajerColorGroup.SKY -> Color(0xFF38BDF8)
        TajerColorGroup.MAGENTA -> Color(0xFFC0267D)
        TajerColorGroup.ORANGE -> Color(0xFFEA7612)
        TajerColorGroup.RED -> Color(0xFFDC2626)
        TajerColorGroup.YELLOW -> Color(0xFFEAB308)
        TajerColorGroup.EMERALD -> Color(0xFF15803D)
        TajerColorGroup.ROYAL_BLUE -> Color(0xFF1E3A8A)
        null -> Color(0xFF475569)
    }

    fun pawnColorForIndex(playerIndex: Int): Color =
        playerPawnColors[playerIndex.mod(playerPawnColors.size)]
}

/**
 * جهت لبه رنگی هر خانه ملک روی تخته ۱۱×۱۱ تا نوار رنگی همیشه رو به مرکز تخته باشد.
 */
enum class TileEdgeOrientation {
    CORNER,
    TOP_ROW,    // نوار در پایین (رو به مرکز)
    RIGHT_COL,  // نوار در چپ (رو به مرکز)
    BOTTOM_ROW, // نوار در بالا (رو به مرکز)
    LEFT_COL    // نوار در راست (رو به مرکز)
}

/** نسبت عرض/ارتفاع گوشه‌ها نسبت به خانه‌های معمولی در صفحه استاندارد مونوپولی. */
internal const val MP_CORNER_WEIGHT: Float = 1.38f
internal const val MP_TOTAL_WEIGHT: Float = 9f + 2f * MP_CORNER_WEIGHT // 11.76f

/**
 * نام تمیز بازیکن بدون تکرار پسوند `(ربات)`.
 */
fun cleanPlayerDisplayName(rawName: String): String =
    rawName
        .replace(Regex("\\s*\\(ربات\\)\\s*"), " ")
        .trim()
        .ifEmpty { rawName.trim() }

/** فرمت دلار با ارقام فارسی طبق سبک نسخه فیزیکی مونوپولی (ایزوله چپ‌به‌راست تا علامت $ در RTL جابه‌جا نشود). */
internal fun formatDollarFa(amount: Int): String = "\u2066$${PersianDigits.format(amount)}\u2069"

/**
 * رویداد موج فرود مهره روی یک خانه مشخص مونوپولی.
 */
data class TajerLandingRipple(
    val tileIndex: Int,
    val color: Color,
    val triggerSeq: Int
)

/**
 * گام حرکت پیوسته (خانه‌به‌خانه) مهره روی محیط ۴۰ خانه‌ای مونوپولی.
 */
data class TajerMoveLeg(
    val fromTile: Int,
    val toTile: Int,
    val stepCount: Int,
    val stepDirection: Int,
    val triggersCardFlipAfter: Boolean = false
)

/**
 * ساخت مسیر دقیق و بدون جهش برای حرکت عادی تاس و حرکت‌های ترکیبی (تاس + کارت شانس/خزانه).
 */
internal fun buildTajerMoveLegs(
    fromTile: Int,
    toTile: Int,
    dice: Pair<Int, Int>?,
    drawnCardId: String?
): List<TajerMoveLeg> {
    val size = TajerShahrConstants.BOARD_SIZE
    val safeFrom = fromTile.mod(size)
    val safeTo = toTile.mod(size)
    if (safeFrom == safeTo && dice == null) return emptyList()

    val card = drawnCardId?.let { TajerShahrBoardAndDecks.cardById(it) }
    val cardEffect = card?.effect
    if (dice != null && cardEffect != null) {
        val diceSum = (dice.first + dice.second).coerceAtLeast(1)
        val midTile = (safeFrom + diceSum).mod(size)
        val midType = TajerShahrBoardAndDecks.tileAt(midTile).type
        val cardMovesPlayer = cardEffect is TajerCardEffect.AdvanceToTile ||
            cardEffect is TajerCardEffect.MoveRelative ||
            cardEffect is TajerCardEffect.GoToJail
        if (cardMovesPlayer && (midType == TajerTileType.CHANCE || midType == TajerTileType.TREASURY) && midTile != safeTo) {
            val leg1 = TajerMoveLeg(
                fromTile = safeFrom,
                toTile = midTile,
                stepCount = diceSum,
                stepDirection = 1,
                triggersCardFlipAfter = true
            )
            val leg2 = if (cardEffect is TajerCardEffect.MoveRelative && cardEffect.delta < 0) {
                val backSteps = (midTile - safeTo).mod(size).coerceAtLeast(1)
                TajerMoveLeg(fromTile = midTile, toTile = safeTo, stepCount = backSteps, stepDirection = -1)
            } else {
                val fwdSteps = (safeTo - midTile).mod(size).coerceAtLeast(1)
                TajerMoveLeg(fromTile = midTile, toTile = safeTo, stepCount = fwdSteps, stepDirection = 1)
            }
            return listOf(leg1, leg2)
        }
    }

    val forwardSteps = (safeTo - safeFrom).mod(size)
    if (forwardSteps == 0) return emptyList()
    return listOf(
        TajerMoveLeg(
            fromTile = safeFrom,
            toTile = safeTo,
            stepCount = forwardSteps,
            stepDirection = 1,
            triggersCardFlipAfter = card != null
        )
    )
}

/** مختصات منطقی (col, row) در شبکه ۱۱×۱۱ از ۰..۳۹ ساعتگرد از گوشه پایین-راست (شروع). */
internal fun tileGridCoords(index: Int): Pair<Int, Int> {
    val i = index.mod(TajerShahrConstants.BOARD_SIZE)
    return when (i) {
        in 0..10 -> (10 - i) to 10
        in 11..19 -> 0 to (20 - i)
        in 20..30 -> (i - 20) to 0
        in 31..39 -> 10 to (i - 30)
        else -> 10 to 10
    }
}

/**
 * بازه نرمال‌شده `[centerX, centerY, width, height]` در محدوده `0..1` برای هر خانه با در نظر گرفتن عرض بزرگ‌تر گوشه‌ها.
 */
internal fun tileNormalizedBounds(index: Int): FloatArray {
    val (col, row) = tileGridCoords(index)
    val cW = MP_CORNER_WEIGHT / MP_TOTAL_WEIGHT
    val nW = 1f / MP_TOTAL_WEIGHT

    val x0 = when (col) {
        0 -> 0f
        10 -> cW + 9f * nW
        else -> cW + (col - 1) * nW
    }
    val w = if (col == 0 || col == 10) cW else nW

    val y0 = when (row) {
        0 -> 0f
        10 -> cW + 9f * nW
        else -> cW + (row - 1) * nW
    }
    val h = if (row == 0 || row == 10) cW else nW

    return floatArrayOf(x0 + w * 0.5f, y0 + h * 0.5f, w, h)
}

/** مرکز نرمال‌شده اعشاری برای انیمیشن پیوسته و روان پرش مهره روی صفحه. */
internal fun tileNormalizedCenterFloat(tilePos: Float): Pair<Float, Float> {
    val n = TajerShahrConstants.BOARD_SIZE
    val wrapped = ((tilePos % n) + n) % n
    val floorIdx = wrapped.toInt() % n
    val nextIdx = (floorIdx + 1) % n
    val frac = wrapped - wrapped.toInt()
    val b0 = tileNormalizedBounds(floorIdx)
    val b1 = tileNormalizedBounds(nextIdx)
    return (b0[0] + (b1[0] - b0[0]) * frac) to (b0[1] + (b1[1] - b0[1]) * frac)
}

/**
 * نمایش مهره سه‌بعدی واقعی (WebP) برای بازیکنان روی تخته، کارت‌ها، معامله و مزایده.
 */
@Composable
fun MonopolyPawnSprite(
    playerIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    dimmed: Boolean = false
) {
    val resId = TajerShahrPalette.pawnDrawableForIndex(playerIndex)
    val colorFilter = remember(dimmed) {
        if (dimmed) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.15f) }) else null
    }
    Image(
        painter = painterResource(resId),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        colorFilter = colorFilter,
        modifier = modifier
            .size(size)
            .alpha(if (dimmed) 0.55f else 1f)
    )
}

/**
 * پنل چوبی برجسته و تراش‌خورده با لبه برنجی یا هاله طلایی برای نوبت فعال.
 */
@Composable
fun WoodenPanelCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    cornerRadius: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (highlighted) {
        Brush.linearGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFFEF08A)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF8A5831), Color(0xFF231308)))
    }
    Box(
        modifier = modifier
            .shadow(if (highlighted) 8.dp else 4.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF6A3F20),
                        Color(0xFF4B2B14),
                        Color(0xFF361D0D)
                    )
                )
            )
            .border(if (highlighted) 2.2.dp else 1.4.dp, borderBrush, shape)
            .alpha(if (enabled) 1f else 0.48f)
            .then(
                if (onClick != null && enabled) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        content()
    }
}

/**
 * دکمه دایره‌ای چوبی برای منو، راهنما (`?`) و خروج (`×`).
 */
@Composable
fun WoodenCircleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    tint: Color = TajerShahrPalette.SoftGold,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 5.dp,
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF84522D), Color(0xFF462712), Color(0xFF2A1609))
                    )
                )
                .border(
                    width = 1.6.dp,
                    brush = Brush.verticalGradient(listOf(Color(0xFFD6A46F), Color(0xFF261408))),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/**
 * تخته ۴۰‌خانه‌ای نسخه فیزیکی «مونوپولی» روی کاغذ قدیمی با نقشه جهان، دسته‌کارت‌های واقعی،
 * تاس ۳D تعاملی در مرکز، خانه‌ها/هتل‌های سه‌بعدی، قفس آهنین زندان و مهره‌های پرشی ۳D.
 */
@Composable
fun TajerShahrBoardGrid(
    state: TajerShahrState,
    onTileClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    visualTilePositions: Map<String, Float> = emptyMap(),
    visualHopLifts: Map<String, Float> = emptyMap(),
    activeHopPlayerId: String? = null,
    landingRipple: TajerLandingRipple? = null,
    displayedCard: TajerCard? = null,
    isCardFaceUp: Boolean = false,
    onDismissCard: () -> Unit = {},
    diceTrigger: Int = 0,
    canRollDice: Boolean = false,
    isAnimatingBoardMove: Boolean = false,
    hapticsEnabled: Boolean = true,
    onRollDiceClick: () -> Unit = {},
    jailDropTrigger: Int = 0,
    centerStatusText: String? = null,
    onPayJailFine: (() -> Unit)? = null,
    onUseJailFreeCard: (() -> Unit)? = null,
    showBoardCenterDice: Boolean = true
) {
    val playerIndexById = remember(state.players) {
        state.players.mapIndexed { idx, p -> p.playerId to idx }.toMap()
    }

    // انیمیشن فرود فنری قفس آهنین زندان روی خانه ۱۰
    val jailCageDropOffset = remember { Animatable(0f) }
    LaunchedEffect(jailDropTrigger) {
        if (jailDropTrigger > 0) {
            jailCageDropOffset.snapTo(-1.8f)
            jailCageDropOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("tajer_board_grid"),
        shape = RoundedCornerShape(10.dp),
        color = TajerShahrPalette.BoardFrame,
        border = BorderStroke(2.5.dp, Brush.linearGradient(listOf(Color(0xFF9E6B3B), Color(0xFF3A2110), Color(0xFF9E6B3B)))),
        shadowElevation = 10.dp
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .background(TajerShahrPalette.BoardGridLine, RoundedCornerShape(7.dp))
                    .padding(1.dp)
            ) {
                val density = LocalDensity.current
                val boardW = maxWidth
                val boardH = maxHeight
                val boardPxW = with(density) { boardW.toPx() }
                val boardPxH = with(density) { boardH.toPx() }
                val normalCellPx = boardPxW / MP_TOTAL_WEIGHT
                val cornerCellPx = normalCellPx * MP_CORNER_WEIGHT

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    // Top row: 20 (Free Parking) .. 30 (Go to Jail)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(MP_CORNER_WEIGHT),
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        for (idx in 20..30) {
                            val isCorner = idx == 20 || idx == 30
                            val orient = if (isCorner) TileEdgeOrientation.CORNER else TileEdgeOrientation.TOP_ROW
                            TajerBoardTileCell(
                                tile = TajerShahrBoardAndDecks.tileAt(idx),
                                orientation = orient,
                                state = state,
                                playerIndexById = playerIndexById,
                                cellWidthDp = if (isCorner) boardW * (MP_CORNER_WEIGHT / MP_TOTAL_WEIGHT) else boardW * (1f / MP_TOTAL_WEIGHT),
                                cellHeightDp = boardH * (MP_CORNER_WEIGHT / MP_TOTAL_WEIGHT),
                                onClick = { onTileClick(idx) },
                                modifier = Modifier
                                    .weight(if (isCorner) MP_CORNER_WEIGHT else 1f)
                                    .fillMaxHeight()
                            )
                        }
                    }

                    // Middle 9 rows: Left col (19 downTo 11) + Center World Map + Right col (31..39)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(9f),
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        // Left column: 19 downTo 11
                        Column(
                            modifier = Modifier
                                .weight(MP_CORNER_WEIGHT)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            for (idx in 19 downTo 11) {
                                TajerBoardTileCell(
                                    tile = TajerShahrBoardAndDecks.tileAt(idx),
                                    orientation = TileEdgeOrientation.LEFT_COL,
                                    state = state,
                                    playerIndexById = playerIndexById,
                                    cellWidthDp = boardW * (MP_CORNER_WEIGHT / MP_TOTAL_WEIGHT),
                                    cellHeightDp = boardH * (1f / MP_TOTAL_WEIGHT),
                                    onClick = { onTileClick(idx) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            }
                        }

                        // Vintage parchment world map center
                        MonopolyVintageCenterStage(
                            state = state,
                            drawnCard = displayedCard,
                            isCardFaceUp = isCardFaceUp,
                            onDismissCard = onDismissCard,
                            diceTrigger = diceTrigger,
                            canRollDice = canRollDice,
                            isAnimatingBoardMove = isAnimatingBoardMove,
                            hapticsEnabled = hapticsEnabled,
                            onRollDiceClick = onRollDiceClick,
                            centerStatusText = centerStatusText,
                            onPayJailFine = onPayJailFine,
                            onUseJailFreeCard = onUseJailFreeCard,
                            showBoardCenterDice = showBoardCenterDice,
                            modifier = Modifier
                                .weight(9f)
                                .fillMaxHeight()
                        )

                        // Right column: 31..39
                        Column(
                            modifier = Modifier
                                .weight(MP_CORNER_WEIGHT)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            for (idx in 31..39) {
                                TajerBoardTileCell(
                                    tile = TajerShahrBoardAndDecks.tileAt(idx),
                                    orientation = TileEdgeOrientation.RIGHT_COL,
                                    state = state,
                                    playerIndexById = playerIndexById,
                                    cellWidthDp = boardW * (MP_CORNER_WEIGHT / MP_TOTAL_WEIGHT),
                                    cellHeightDp = boardH * (1f / MP_TOTAL_WEIGHT),
                                    onClick = { onTileClick(idx) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Bottom row: 10 (Jail) downTo 0 (GO - Bottom Right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(MP_CORNER_WEIGHT),
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        for (idx in 10 downTo 0) {
                            val isCorner = idx == 10 || idx == 0
                            val orient = if (isCorner) TileEdgeOrientation.CORNER else TileEdgeOrientation.BOTTOM_ROW
                            TajerBoardTileCell(
                                tile = TajerShahrBoardAndDecks.tileAt(idx),
                                orientation = orient,
                                state = state,
                                playerIndexById = playerIndexById,
                                cellWidthDp = if (isCorner) boardW * (MP_CORNER_WEIGHT / MP_TOTAL_WEIGHT) else boardW * (1f / MP_TOTAL_WEIGHT),
                                cellHeightDp = boardH * (MP_CORNER_WEIGHT / MP_TOTAL_WEIGHT),
                                onClick = { onTileClick(idx) },
                                modifier = Modifier
                                    .weight(if (isCorner) MP_CORNER_WEIGHT else 1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }

                // موج فرود روی خانه مقصد هر پرش
                landingRipple?.let { ripple ->
                    val bounds = tileNormalizedBounds(ripple.tileIndex)
                    TileImpactRipple(
                        center = Offset(bounds[0] * boardPxW, bounds[1] * boardPxH),
                        color = ripple.color,
                        trigger = ripple.triggerSeq,
                        maxRadiusPx = normalCellPx * 0.68f,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // لایه رندر مهره‌های سه‌بعدی واقعی (WebP) با سایه، پرش سهمی و هاله نوبت
                val alivePlayers = state.players.filter { !it.isBankrupt }
                val restingGroups = alivePlayers
                    .filter { it.playerId != activeHopPlayerId }
                    .groupBy { p ->
                        val rawPos = visualTilePositions[p.playerId] ?: p.position.toFloat()
                        rawPos.roundToInt().mod(TajerShahrConstants.BOARD_SIZE)
                    }

                val clusterOffsets = remember {
                    listOf(
                        Offset(-0.22f, -0.05f),
                        Offset(0.22f, -0.05f),
                        Offset(-0.20f, 0.22f),
                        Offset(0.20f, 0.22f),
                        Offset(0f, -0.20f),
                        Offset(0f, 0.28f)
                    )
                }

                val anyInJail = alivePlayers.any { it.inJail }

                // Draw pawns sorted by Y so lower pawns naturally overlap upper ones
                val pawnEntries = alivePlayers.map { p ->
                    val pIdx = playerIndexById[p.playerId] ?: 0
                    val isActiveTurn = pIdx == state.activePlayerIndex && state.phase != TajerTurnPhase.MATCH_FINISHED
                    val isHopping = p.playerId == activeHopPlayerId
                    val rawPos = visualTilePositions[p.playerId] ?: p.position.toFloat()
                    val hopLiftNorm = (visualHopLifts[p.playerId] ?: 0f).coerceIn(0f, 1.4f)
                    val (nx, ny) = tileNormalizedCenterFloat(rawPos)
                    val tileIdx = rawPos.roundToInt().mod(TajerShahrConstants.BOARD_SIZE)
                    val siblings = restingGroups[tileIdx].orEmpty()
                    val order = siblings.indexOfFirst { it.playerId == p.playerId }.coerceAtLeast(0)
                    val off = if (isHopping || siblings.size <= 1) Offset.Zero else clusterOffsets[order % clusterOffsets.size]

                    val cx = (nx + off.x * (normalCellPx / boardPxW)) * boardPxW
                    val cy = (ny + (off.y + 0.08f) * (normalCellPx / boardPxH)) * boardPxH
                    val liftPx = if (isHopping) hopLiftNorm * normalCellPx * 0.62f else 0f
                    val baseSizePx = when {
                        isHopping -> normalCellPx * 0.88f
                        siblings.size > 2 -> normalCellPx * 0.62f
                        siblings.size == 2 -> normalCellPx * 0.72f
                        else -> normalCellPx * 0.80f
                    }
                    Triple(p, pIdx, Triple(Offset(cx, cy), liftPx to baseSizePx, isActiveTurn to isHopping))
                }.sortedBy { (_, _, meta) ->
                    val (center, _, flags) = meta
                    center.y + if (flags.second) 1000f else 0f
                }

                pawnEntries.forEach { (player, pIdx, meta) ->
                    val (center, liftAndSize, flags) = meta
                    val (liftPx, sizePx) = liftAndSize
                    val (isActiveTurn, isHopping) = flags
                    val sizeDp = with(density) { sizePx.toDp() }
                    val shadowW = with(density) { (sizePx * 0.66f * (1f - 0.25f * (liftPx / normalCellPx.coerceAtLeast(1f))).coerceIn(0.45f, 1f)).toDp() }
                    val shadowH = with(density) { (sizePx * 0.22f).toDp() }

                    // Contact shadow (stays on board surface)
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (center.x - (sizePx * 0.33f)).roundToInt(),
                                    (center.y + sizePx * 0.14f).roundToInt()
                                )
                            }
                            .size(width = shadowW, height = shadowH)
                            .background(
                                color = if (isActiveTurn) Color(0x99FACC15) else Color(0x66000000),
                                shape = CircleShape
                            )
                            .then(
                                if (isActiveTurn) {
                                    Modifier.border(1.2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                    )

                    // 3D Pawn WebP Sprite
                    MonopolyPawnSprite(
                        playerIndex = pIdx,
                        size = sizeDp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (center.x - sizePx * 0.5f).roundToInt(),
                                    (center.y - sizePx * 0.74f - liftPx).roundToInt()
                                )
                            }
                            .testTag("tajer_pawn_${player.playerId}")
                            .graphicsLayer {
                                if (isHopping) {
                                    scaleX = 1.08f
                                    scaleY = 1.08f
                                }
                            }
                    )
                }

                // قفس آهنین زندان که با فنر روی مهره‌های داخل خانه ۱۰ (زندان) فرود می‌آید
                if (anyInJail) {
                    val jailBounds = tileNormalizedBounds(TajerShahrConstants.JAIL_TILE_INDEX)
                    val cageSizePx = cornerCellPx * 0.90f
                    val cageSizeDp = with(density) { cageSizePx.toDp() }
                    val cx = jailBounds[0] * boardPxW
                    val cy = jailBounds[1] * boardPxH
                    val dropPx = jailCageDropOffset.value * cornerCellPx
                    Image(
                        painter = painterResource(R.drawable.ic_mp_jail_cage),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (cx - cageSizePx * 0.5f).roundToInt(),
                                    (cy - cageSizePx * 0.5f + dropPx).roundToInt()
                                )
                            }
                            .size(cageSizeDp)
                            .testTag("tajer_jail_cage")
                    )
                }
            }
        }
    }
}

@Composable
private fun MonopolyVintageCenterStage(
    state: TajerShahrState,
    drawnCard: TajerCard?,
    isCardFaceUp: Boolean,
    onDismissCard: () -> Unit,
    diceTrigger: Int,
    canRollDice: Boolean,
    isAnimatingBoardMove: Boolean,
    hapticsEnabled: Boolean,
    onRollDiceClick: () -> Unit,
    centerStatusText: String?,
    onPayJailFine: (() -> Unit)?,
    onUseJailFreeCard: (() -> Unit)?,
    showBoardCenterDice: Boolean,
    modifier: Modifier = Modifier
) {
    val activePlayer = state.activePlayer
    val dice = state.lastDice ?: Pair(1, 1)

    Box(
        modifier = modifier
            .background(Color(0xFFEDE2C4))
            .clip(RoundedCornerShape(2.dp))
    ) {
        // Antique vintage parchment world map
        Image(
            painter = painterResource(R.drawable.bg_mp_board_center),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Soft recessed inner vignette along map edges
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x336B4F2B)),
                        radius = 520f
                    )
                )
        )

        // Subtle event ticker strip inside the top of the vintage map
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xD93B2514))
                    .border(0.8.dp, TajerShahrPalette.BrassGold.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = state.lastEvent?.summaryFa ?: "برای شروع مسابقه روی تاس بزنید!",
                    fontSize = 8.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFEF3C7),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    modifier = Modifier.testTag("tajer_event_ticker")
                )
            }
        }

        // Stacked physical card deck: Chance (Upper-left, clear of center dice)
        PhysicalDeckStack(
            iconRes = R.drawable.ic_mp_clover,
            labelFa = "شانس",
            bgColor = TajerShahrPalette.ChanceCardBg,
            accentColor = TajerShahrPalette.ChanceCardAccent,
            rotationDeg = -14f,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 34.dp)
                .testTag("monopoly_chance_deck")
        )

        // Stacked physical card deck: Chest (Lower-right, clear of center dice)
        PhysicalDeckStack(
            iconRes = R.drawable.ic_mp_chest,
            labelFa = "خزانه",
            bgColor = TajerShahrPalette.ChestCardBg,
            accentColor = TajerShahrPalette.ChestCardAccent,
            rotationDeg = -12f,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 12.dp)
                .testTag("monopoly_treasury_deck")
        )

        // Subtle watermark brand label diagonally across bottom-left
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = "مونوپولی",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF5A4024).copy(alpha = 0.24f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 10.dp)
            )
        }

        // Interactive 3D Twin White Dice in the heart of the board
        if (showBoardCenterDice) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (canRollDice) {
                                    Brush.radialGradient(
                                        listOf(Color(0x66FACC15), Color(0x22F59E0B), Color.Transparent)
                                    )
                                } else {
                                    Brush.radialGradient(listOf(Color(0x22000000), Color.Transparent))
                                }
                            )
                            .border(
                                width = if (canRollDice) 1.8.dp else 0.dp,
                                color = if (canRollDice) TajerShahrPalette.ActiveGlow.copy(alpha = 0.85f) else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("tajer_dice_row")
                            .then(
                                if (canRollDice) {
                                    Modifier.clickable(onClick = onRollDiceClick)
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        DualDice3D(
                            dieOne = dice.first,
                            dieTwo = dice.second,
                            dieSize = 38.dp,
                            spacing = 8.dp,
                            rollTrigger = diceTrigger,
                            hapticsEnabled = hapticsEnabled,
                            onClick = if (canRollDice) onRollDiceClick else null
                        )
                    }

                    // Contextual compact status / Roll pill
                    val statusMsg = when {
                        isAnimatingBoardMove -> "در حال حرکت مهره..."
                        centerStatusText != null -> centerStatusText
                        canRollDice && activePlayer?.inJail == true -> "در زندان: تاس جفت یا خروج"
                        canRollDice -> "نوبت شما: روی تاس بزنید"
                        state.lastDice != null -> "جمع تاس: ${PersianDigits.format(dice.first + dice.second)}"
                        else -> "نوبت ${cleanPlayerDisplayName(activePlayer?.displayName.orEmpty())}"
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (canRollDice) Color(0xEE15803D) else Color(0xCC3B2514),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (canRollDice) TajerShahrPalette.SoftGold else TajerShahrPalette.BrassGold.copy(alpha = 0.6f)
                        ),
                        shadowElevation = if (canRollDice) 5.dp else 2.dp,
                        modifier = Modifier
                            .then(
                                if (canRollDice) {
                                    Modifier
                                        .clickable(onClick = onRollDiceClick)
                                        .testTag("tajer_roll_dice_button")
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Text(
                            text = if (canRollDice) "تاس ریختن" else statusMsg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    // Quick Jail actions right underneath dice when active player is in Jail
                    if (canRollDice && activePlayer?.inJail == true) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (onPayJailFine != null) {
                                val canFine = activePlayer.cash >= TajerShahrConstants.JAIL_FINE
                                Surface(
                                    onClick = onPayJailFine,
                                    enabled = canFine,
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFD97706),
                                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                                    modifier = Modifier
                                        .alpha(if (canFine) 1f else 0.45f)
                                        .testTag("tajer_pay_jail_fine_button")
                                ) {
                                    Text(
                                        text = "جریمه ۵۰$",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF1E1106),
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (onUseJailFreeCard != null && activePlayer.jailFreeCards > 0) {
                                Surface(
                                    onClick = onUseJailFreeCard,
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF2563EB),
                                    border = BorderStroke(1.dp, Color.White),
                                    modifier = Modifier.testTag("tajer_use_jail_card_button")
                                ) {
                                    Text(
                                        text = "کارت آزادی",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3D Flip Reveal Card for Chance / Chest
        AnimatedVisibility(
            visible = drawnCard != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.6f),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.65f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 12.dp)
        ) {
            drawnCard?.let { card ->
                val isChance = card.deck == TajerCardDeckType.CHANCE
                val bg = if (isChance) TajerShahrPalette.ChanceCardBg else TajerShahrPalette.ChestCardBg
                val accent = if (isChance) TajerShahrPalette.ChanceCardAccent else TajerShahrPalette.ChestCardAccent
                val iconRes = if (isChance) R.drawable.ic_mp_clover else R.drawable.ic_mp_chest

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Card3DFlip(
                        isFaceUp = isCardFaceUp,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .clickable { onDismissCard() }
                            .testTag("monopoly_drawn_card_flip"),
                        backContent = {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                border = BorderStroke(2.5.dp, accent),
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Image(
                                        painter = painterResource(iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(46.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (isChance) "شانس" else "خزانه",
                                        color = accent,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        },
                        frontContent = {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                border = BorderStroke(2.5.dp, accent),
                                shadowElevation = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(iconRes),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = card.deck.labelFa,
                                            color = accent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = card.titleFa,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp,
                                        color = TajerShahrPalette.InkDark,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = card.descriptionFa,
                                        fontSize = 9.5.sp,
                                        lineHeight = 12.sp,
                                        color = TajerShahrPalette.InkMuted,
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhysicalDeckStack(
    iconRes: Int,
    labelFa: String,
    bgColor: Color,
    accentColor: Color,
    rotationDeg: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .rotate(rotationDeg)
            .size(width = 58.dp, height = 36.dp)
    ) {
        // Stack thickness layers
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = Color(0xFFB5A584),
            modifier = Modifier
                .fillMaxSize()
                .offset(x = 3.dp, y = 4.dp)
        ) {}
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = Color(0xFFD5C7A6),
            modifier = Modifier
                .fillMaxSize()
                .offset(x = 1.5.dp, y = 2.dp)
        ) {}
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = bgColor,
            shadowElevation = 5.dp,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .border(0.6.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Image(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = labelFa,
                            color = accentColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TajerBoardTileCell(
    tile: TajerBoardTile,
    orientation: TileEdgeOrientation,
    state: TajerShahrState,
    playerIndexById: Map<String, Int>,
    cellWidthDp: Dp,
    cellHeightDp: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ownership = state.properties[tile.index]
    val ownerIndex = ownership?.let { playerIndexById[it.ownerId] }
    val ownerColor = ownerIndex?.let { TajerShahrPalette.pawnColorForIndex(it) }
    val isPendingBuy = state.pendingBuyTileIndex == tile.index
    val groupColor = TajerShahrPalette.colorForGroup(tile.colorGroup)
    val isMortgaged = ownership?.isMortgaged == true

    val bgColor = when {
        isMortgaged -> TajerShahrPalette.ParchmentMortgaged
        tile.type == TajerTileType.START -> TajerShahrPalette.StartBg
        tile.type == TajerTileType.JAIL || tile.type == TajerTileType.FREE_PARKING || tile.type == TajerTileType.GO_TO_JAIL -> TajerShahrPalette.CornerBg
        tile.type == TajerTileType.STATION -> TajerShahrPalette.StationBg
        tile.type == TajerTileType.UTILITY -> TajerShahrPalette.UtilityBg
        tile.type == TajerTileType.TAX -> TajerShahrPalette.TaxBg
        else -> TajerShahrPalette.Parchment
    }

    val borderColor = when {
        isPendingBuy -> TajerShahrPalette.ActiveGlow
        ownerColor != null -> ownerColor
        else -> Color(0x664C3928)
    }

    val isHorizontalStrip = orientation == TileEdgeOrientation.TOP_ROW || orientation == TileEdgeOrientation.BOTTOM_ROW
    val minSide = minOf(cellWidthDp, cellHeightDp)
    val nameFontSp = computeTileLabelSize(tile.nameFa, isHorizontal = isHorizontalStrip, cellMinDp = minSide.value)
    val priceFontSp = (minSide.value * 0.21f).coerceIn(5.4f, 7.6f).sp

    Box(
        modifier = modifier
            .background(bgColor)
            .border(
                width = if (isPendingBuy) 1.8.dp else if (ownerColor != null) 1.2.dp else 0.4.dp,
                color = borderColor
            )
            .clickable(onClick = onClick)
            .testTag("tajer_tile_${tile.index}")
    ) {
        if (tile.type == TajerTileType.PROPERTY) {
            val stripThickness = (minSide * 0.21f).coerceIn(5.5.dp, 8.5.dp)
            val stripAlign = when (orientation) {
                TileEdgeOrientation.TOP_ROW -> Alignment.BottomCenter
                TileEdgeOrientation.BOTTOM_ROW -> Alignment.TopCenter
                TileEdgeOrientation.RIGHT_COL -> Alignment.CenterStart
                TileEdgeOrientation.LEFT_COL -> Alignment.CenterEnd
                TileEdgeOrientation.CORNER -> Alignment.TopCenter
            }

            // Solid color bar facing inside of board + 3D house/hotel sprites + ownership pin
            Box(
                modifier = Modifier
                    .align(stripAlign)
                    .then(
                        if (isHorizontalStrip) {
                            Modifier
                                .fillMaxWidth()
                                .height(stripThickness)
                        } else {
                            Modifier
                                .fillMaxHeight()
                                .width(stripThickness)
                        }
                    )
                    .background(groupColor.copy(alpha = if (isMortgaged) 0.5f else 1f)),
                contentAlignment = Alignment.Center
            ) {
                if (ownership != null && ownership.level > 0) {
                    BuildingSprites(level = ownership.level, horizontal = isHorizontalStrip)
                } else if (ownerColor != null) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(0.9.dp)
                            .clip(CircleShape)
                            .background(ownerColor)
                    )
                }
            }

            val contentPadding = when (orientation) {
                TileEdgeOrientation.TOP_ROW -> Modifier.padding(bottom = stripThickness)
                TileEdgeOrientation.BOTTOM_ROW -> Modifier.padding(top = stripThickness)
                TileEdgeOrientation.RIGHT_COL -> Modifier.padding(start = stripThickness)
                TileEdgeOrientation.LEFT_COL -> Modifier.padding(end = stripThickness)
                TileEdgeOrientation.CORNER -> Modifier
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(contentPadding)
                        .padding(horizontal = 0.8.dp, vertical = 0.8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = tile.nameFa,
                        fontSize = nameFontSp,
                        lineHeight = (nameFontSp.value + 1.1f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isMortgaged) Color(0xFF5A5449) else TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Visible,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    if (!isMortgaged) {
                        Spacer(modifier = Modifier.height(0.8.dp))
                        Text(
                            text = formatDollarFa(tile.price),
                            fontSize = priceFontSp,
                            lineHeight = (priceFontSp.value + 0.5f).sp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.PriceGreen,
                            maxLines = 1,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }

            // Ownership pin mark on outer corner when owned
            if (ownerColor != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(1.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(ownerColor)
                )
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpecialOrCornerTileContent(
                    tile = tile,
                    cellMinDp = minSide.value,
                    isHorizontal = isHorizontalStrip,
                    ownerColor = ownerColor,
                    isMortgaged = isMortgaged
                )
            }
        }

        // Diagonal red stamp on mortgaged tiles
        if (isMortgaged) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .rotate(-14f)
                        .background(Color(0xDD991B1B), RoundedCornerShape(2.dp))
                        .padding(horizontal = 2.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = "در رهن",
                        fontSize = 5.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
        }
    }
}

private fun computeTileLabelSize(name: String, isHorizontal: Boolean, cellMinDp: Float): TextUnit {
    val len = name.length
    val base = if (isHorizontal) {
        when {
            len >= 11 -> cellMinDp * 0.145f
            len >= 8 -> cellMinDp * 0.165f
            len >= 6 -> cellMinDp * 0.195f
            else -> cellMinDp * 0.225f
        }
    } else {
        when {
            len >= 11 -> cellMinDp * 0.165f
            len >= 8 -> cellMinDp * 0.185f
            len >= 6 -> cellMinDp * 0.215f
            else -> cellMinDp * 0.24f
        }
    }
    return base.coerceIn(4.6f, 7.6f).sp
}

@Composable
private fun BuildingSprites(level: Int, horizontal: Boolean) {
    val isHotel = level >= TajerShahrConstants.MAX_BUILDING_LEVEL
    if (isHotel) {
        Image(
            painter = painterResource(R.drawable.ic_mp_hotel),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(if (horizontal) 9.dp else 8.dp)
        )
    } else if (horizontal) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(level.coerceAtMost(4)) {
                Image(
                    painter = painterResource(R.drawable.ic_mp_house),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(6.8.dp)
                )
            }
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(0.5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            repeat(level.coerceAtMost(4)) {
                Image(
                    painter = painterResource(R.drawable.ic_mp_house),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(6.8.dp)
                )
            }
        }
    }
}

@Composable
private fun SpecialOrCornerTileContent(
    tile: TajerBoardTile,
    cellMinDp: Float,
    isHorizontal: Boolean,
    ownerColor: Color?,
    isMortgaged: Boolean
) {
    val iconSize = (cellMinDp * if (tile.type in setOf(TajerTileType.JAIL, TajerTileType.FREE_PARKING, TajerTileType.GO_TO_JAIL)) 0.56f else 0.42f)
        .coerceIn(10f, 24f).dp
    val labelSp = computeTileLabelSize(tile.nameFa, isHorizontal = isHorizontal, cellMinDp = cellMinDp)
    val priceSp = (cellMinDp * 0.19f).coerceIn(5.2f, 7.2f).sp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (tile.type) {
                TajerTileType.START -> {
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.22f).coerceIn(6.5f, 8.8f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.StartRed,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = TajerShahrPalette.StartRed,
                        modifier = Modifier.size((cellMinDp * 0.36f).coerceIn(11f, 16f).dp)
                    )
                    Text(
                        text = "+$${PersianDigits.format(TajerShahrConstants.GO_SALARY)}",
                        fontSize = priceSp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.PriceGreen,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
                TajerTileType.JAIL -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_jail_corner),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.18f).coerceIn(5.4f, 7.2f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.InkDark,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
                TajerTileType.FREE_PARKING -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_parking),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.16f).coerceIn(5.0f, 6.8f).sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF1D4ED8),
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
                TajerTileType.GO_TO_JAIL -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_judge),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size((cellMinDp * 0.44f).coerceIn(11f, 20f).dp)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.125f).coerceIn(4.4f, 5.9f).sp,
                        lineHeight = (cellMinDp * 0.145f).coerceIn(5.0f, 6.6f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.DangerRed,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
                TajerTileType.CHANCE -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_clover),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = labelSp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.ChanceCardAccent,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
                TajerTileType.TREASURY -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_chest),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = labelSp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.ChestCardAccent,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
                TajerTileType.TAX -> {
                    if (tile.index == 4) {
                        Image(
                            painter = painterResource(R.drawable.ic_mp_tax_bag),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size((cellMinDp * 0.34f).coerceIn(9f, 15f).dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size((cellMinDp * 0.34f).coerceIn(9f, 14f).dp)
                                .background(
                                    Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFD97706))),
                                    CircleShape
                                )
                                .border(0.8.dp, Color(0xFF78350F), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$",
                                fontSize = (cellMinDp * 0.22f).coerceIn(6.5f, 9.5f).sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF451A03),
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                    }
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.13f).coerceIn(4.2f, 5.6f).sp,
                        lineHeight = (cellMinDp * 0.145f).coerceIn(4.8f, 6.1f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    Text(
                        text = formatDollarFa(tile.taxAmount),
                        fontSize = priceSp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.DangerRed,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
                TajerTileType.STATION -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_train),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size((cellMinDp * 0.36f).coerceIn(9f, 16f).dp)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.135f).coerceIn(4.3f, 5.8f).sp,
                        lineHeight = (cellMinDp * 0.15f).coerceIn(4.8f, 6.3f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    if (!isMortgaged) {
                        Text(
                            text = formatDollarFa(tile.price),
                            fontSize = priceSp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.PriceGreen,
                            maxLines = 1,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
                TajerTileType.UTILITY -> {
                    Image(
                        painter = painterResource(
                            if (tile.nameFa.contains("برق")) R.drawable.ic_mp_bulb else R.drawable.ic_mp_water
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.15f).coerceIn(4.7f, 6.1f).sp,
                        lineHeight = (cellMinDp * 0.165f).coerceIn(5.2f, 6.6f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    if (!isMortgaged) {
                        Text(
                            text = formatDollarFa(tile.price),
                            fontSize = priceSp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.PriceGreen,
                            maxLines = 1,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
                TajerTileType.PROPERTY -> Unit
            }
        }

        if (ownerColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(1.dp)
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(ownerColor)
                    .border(0.5.dp, Color.White, CircleShape)
            )
        }
    }
}

/**
 * کارت سند مالکیت اصیل فارسی (Title Deed Card) برای پاپ‌آپ خرید، مزایده و بررسی خانه.
 * برای شهرها، ایستگاه‌های راه‌آهن و شرکت‌های خدماتی برنامه اجاره دقیق را نمایش می‌دهد.
 */
@Composable
fun TajerTitleDeedCard(
    tile: TajerBoardTile,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val bannerColor = TajerShahrPalette.colorForGroup(tile.colorGroup)
    val isDarkBanner = tile.colorGroup != TajerColorGroup.YELLOW && tile.colorGroup != TajerColorGroup.SKY
    val bannerTextColor = if (isDarkBanner) Color.White else TajerShahrPalette.InkDark

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFFFFDF7),
        border = BorderStroke(2.dp, Color(0xFF2B1C11)),
        shadowElevation = 8.dp,
        modifier = modifier
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 6.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (tile.type == TajerTileType.PROPERTY) bannerColor
                            else if (tile.type == TajerTileType.STATION) Color(0xFF1E293B)
                            else Color(0xFF0F4C5C)
                        )
                        .border(1.dp, Color(0xFF1F160E), RoundedCornerShape(6.dp))
                        .padding(vertical = if (compact) 5.dp else 7.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (!compact && tile.type == TajerTileType.PROPERTY) {
                            Text(
                                text = "سند مالکیت",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = bannerTextColor.copy(alpha = 0.85f),
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                        Text(
                            text = tile.nameFa,
                            fontSize = if (compact) 12.sp else 14.sp,
                            fontWeight = FontWeight.Black,
                            color = if (tile.type == TajerTileType.PROPERTY) bannerTextColor else Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))

                when (tile.type) {
                    TajerTileType.PROPERTY -> {
                        val rents = tile.rentLevels
                        Text(
                            text = "اجاره پایه: ${formatDollarFa(rents.getOrElse(0) { 0 })}",
                            fontSize = if (compact) 10.sp else 11.5.sp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.InkDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        // 1..4 houses & hotel rows
                        for (lvl in 1..4) {
                            DeedRentRow(
                                label = "با ${PersianDigits.format(lvl)} خانه",
                                amount = rents.getOrElse(lvl) { 0 },
                                iconRes = R.drawable.ic_mp_house,
                                iconCount = lvl,
                                compact = compact
                            )
                        }
                        DeedRentRow(
                            label = "با هتل",
                            amount = rents.getOrElse(5) { 0 },
                            iconRes = R.drawable.ic_mp_hotel,
                            iconCount = 1,
                            compact = compact
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0xFFD6C7AE))
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "ارزش رهن: ${formatDollarFa(tile.mortgageValue)} • هر خانه: ${formatDollarFa(tile.houseCost)}",
                            fontSize = if (compact) 8.sp else 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = TajerShahrPalette.InkMuted,
                            textAlign = TextAlign.Center,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "اگر همه زمین‌های هم‌رنگ را داشته باشید اجاره دو برابر می‌شود",
                            fontSize = if (compact) 7.sp else 8.sp,
                            lineHeight = 10.sp,
                            color = Color(0xFF6B5A42),
                            textAlign = TextAlign.Center,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }

                    TajerTileType.STATION -> {
                        Image(
                            painter = painterResource(R.drawable.ic_mp_train),
                            contentDescription = null,
                            modifier = Modifier.size(if (compact) 28.dp else 36.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        listOf("۱ ایستگاه" to 25, "۲ ایستگاه" to 50, "۳ ایستگاه" to 100, "۴ ایستگاه" to 200).forEach { (lbl, amt) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lbl, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = TajerShahrPalette.InkDark)
                                Text(formatDollarFa(amt), fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = TajerShahrPalette.PriceGreen)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ارزش رهن: ${formatDollarFa(tile.mortgageValue)}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = TajerShahrPalette.InkMuted
                        )
                    }

                    TajerTileType.UTILITY -> {
                        Image(
                            painter = painterResource(if (tile.nameFa.contains("برق")) R.drawable.ic_mp_bulb else R.drawable.ic_mp_water),
                            contentDescription = null,
                            modifier = Modifier.size(if (compact) 28.dp else 36.dp)
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "با ۱ شرکت: ۴ برابر مجموع دو تاس",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TajerShahrPalette.InkDark,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "با هر ۲ شرکت: ۱۰ برابر مجموع دو تاس",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.PriceGreen,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "ارزش رهن: ${formatDollarFa(tile.mortgageValue)}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = TajerShahrPalette.InkMuted
                        )
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun DeedRentRow(
    label: String,
    amount: Int,
    iconRes: Int,
    iconCount: Int,
    compact: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = if (compact) 0.5.dp else 1.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            repeat(iconCount.coerceAtMost(4)) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                )
            }
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                fontSize = if (compact) 8.5.sp else 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TajerShahrPalette.InkDark,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
        }
        Text(
            text = formatDollarFa(amount),
            fontSize = if (compact) 9.sp else 10.sp,
            fontWeight = FontWeight.Black,
            color = TajerShahrPalette.PriceGreen,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
        )
    }
}

/**
 * کارت کوچک سند مالکیت برای پنجره «معامله» با نام کامل فارسی خوانا و نوار رنگی شفاف.
 */
@Composable
fun MiniTradeDeedCard(
    tile: TajerBoardTile,
    selected: Boolean,
    isMortgaged: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barColor = if (tile.type == TajerTileType.PROPERTY) {
        TajerShahrPalette.colorForGroup(tile.colorGroup)
    } else if (tile.type == TajerTileType.STATION) {
        Color(0xFF334155)
    } else {
        Color(0xFF0F766E)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(7.dp),
        color = if (selected) Color(0xFFFEF9C3) else Color(0xFFFFFDF7),
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.dp,
            color = if (selected) Color(0xFF16A34A) else Color(0xFF7C664C)
        ),
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = modifier
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(barColor.copy(alpha = if (isMortgaged) 0.45f else 1f))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tile.nameFa,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Visible,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isMortgaged) "در رهن" else formatDollarFa(tile.price),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isMortgaged) TajerShahrPalette.DangerRed else TajerShahrPalette.PriceGreen,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
        }
    }
}
