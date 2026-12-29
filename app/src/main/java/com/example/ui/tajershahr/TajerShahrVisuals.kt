package com.example.ui.tajershahr

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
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

    val BoardFrame = Color(0xFF231308)
    val BoardGridLine = Color(0xFF1A120A)
    val Parchment = Color(0xFFE3C891)
    val ParchmentBright = Color(0xFFEED9A8)
    val ParchmentDeep = Color(0xFFD5B677)
    val ParchmentMortgaged = Color(0xFFC2B79E)

    val InkDark = Color(0xFF191008)
    val InkMuted = Color(0xFF4B3A28)
    val PriceGreen = Color(0xFF134B27)
    val DangerRed = Color(0xFFB91C1C)
    val EmeraldBtnTop = Color(0xFF22C55E)
    val EmeraldBtnBottom = Color(0xFF15803D)

    val ChanceCardBg = Color(0xFFCAD39B)
    val ChanceCardAccent = Color(0xFF3E6B1E)
    val ChestCardBg = Color(0xFFBCC98E)
    val ChestCardAccent = Color(0xFF2C5B19)

    val StartRed = Color(0xFFD9261C)
    val StartBg = Color(0xFFE9CFA0)
    val CornerBg = Color(0xFFE2C68F)
    val StationBg = Color(0xFFE1C994)
    val UtilityBg = Color(0xFFE3CC98)
    val TaxBg = Color(0xFFE5C98E)

    // Matches the 6 realistic 3D pawn sprites in exact order: Blue, Purple, Green, Yellow, Red, Cyan
    val playerPawnColors: List<Color> = listOf(
        Color(0xFF2563EB), // آبی
        Color(0xFFA855F7), // بنفش
        Color(0xFF16A34A), // سبز
        Color(0xFFEAB308), // زرد
        Color(0xFFDC2626), // قرمز
        Color(0xFF06B6D4)  // فیروزه‌ای
    )

    fun pawnDrawableForIndex(playerIndex: Int): Int = when (playerIndex.mod(6)) {
        0 -> R.drawable.ic_mp_token_blue
        1 -> R.drawable.ic_mp_token_purple
        2 -> R.drawable.ic_mp_token_green
        3 -> R.drawable.ic_mp_token_yellow
        4 -> R.drawable.ic_mp_token_red
        else -> R.drawable.ic_mp_token_cyan
    }

    fun colorForGroup(group: TajerColorGroup?): Color = when (group) {
        TajerColorGroup.ROYAL_BLUE -> Color(0xFF3B28CC)
        TajerColorGroup.BROWN -> Color(0xFF8D5524)
        TajerColorGroup.SKY -> Color(0xFF18A5DF)
        TajerColorGroup.EMERALD -> Color(0xFF179E43)
        TajerColorGroup.YELLOW -> Color(0xFFF3D314)
        TajerColorGroup.MAGENTA -> Color(0xFFEC1897)
        TajerColorGroup.ORANGE -> Color(0xFFF77414)
        TajerColorGroup.RED -> Color(0xFFEC1C24)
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
    size: Dp = 50.dp,
    tint: Color = Color(0xFF351B09),
    content: @Composable () -> Unit
) {
    val touchSize = size.coerceAtLeast(48.dp)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 0.dp,
        modifier = modifier.size(touchSize)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFD1935A),
                            Color(0xFFB36E38),
                            Color(0xFF83481D)
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.verticalGradient(listOf(Color(0xFFEAC28B), Color(0xFF562B0E))),
                    shape = CircleShape
                )
                .padding(2.dp)
                .border(
                    width = 0.8.dp,
                    color = Color(0x552E1506),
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
    showBoardCenterDice: Boolean = true,
    canEndTurn: Boolean = false,
    onEndTurnClick: (() -> Unit)? = null,
    perspectiveEnabled: Boolean = true,
    boardAspectRatio: Float = 1f,
    isSelectionModeActive: Boolean = false,
    highlightedTileBadges: Map<Int, String> = emptyMap()
) {
    val playerIndexById = remember(state.players) {
        state.players.mapIndexed { idx, p -> p.playerId to idx }.toMap()
    }
    val densityLocal = LocalDensity.current

    // Pulsing golden halo for direct-on-board glowing selection mode (Build/Sell/Mortgage/Redeem)
    // Kept as State<Float> (never read .value in TajerShahrBoardGrid composition) so all 40 tiles don't recompose at 60fps.
    val animationsEnabled = com.example.ui.components.LocalTabletopAnimationsEnabled.current
    val glowPulseState: androidx.compose.runtime.State<Float>? = if (isSelectionModeActive && animationsEnabled && !com.example.ui.motion.GamePacingConfig.instantForTests) {
        val pulseTransition = rememberInfiniteTransition(label = "mp_tile_glow")
        pulseTransition.animateFloat(
            initialValue = 0.62f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mp_tile_glow_alpha"
        )
    } else {
        null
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

    Box(
        modifier = modifier
            .aspectRatio(boardAspectRatio.coerceIn(0.95f, 1.85f))
            .graphicsLayer {
                if (perspectiveEnabled) {
                    rotationX = if (boardAspectRatio > 1.15f) 14f else 12f
                    cameraDistance = 17f * densityLocal.density
                }
            }
            .testTag("tajer_board_grid")
    ) {
        // Subtle 3D warm dark-walnut lip strictly OUTSIDE/BELOW the bottom edge (never overlaps bottom prices!)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.996f)
                .height(3.dp)
                .offset(y = 3.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF4A2811), Color(0xFF231105))
                    ),
                    RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp)
                )
        )

        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(4.dp),
            color = TajerShahrPalette.BoardGridLine,
            border = BorderStroke(1.2.dp, Color(0xFF1A1007)),
            shadowElevation = 0.dp
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(0.8.dp)
                        .background(TajerShahrPalette.BoardGridLine, RoundedCornerShape(3.dp))
                ) {
                val density = LocalDensity.current
                val boardW = maxWidth
                val boardH = maxHeight
                val boardPxW = with(density) { boardW.toPx() }
                val boardPxH = with(density) { boardH.toPx() }
                val normalCellPxW = boardPxW / MP_TOTAL_WEIGHT
                val normalCellPxH = boardPxH / MP_TOTAL_WEIGHT
                val normalCellPx = minOf(normalCellPxW, normalCellPxH)
                val cornerCellPx = minOf(normalCellPxW, normalCellPxH) * MP_CORNER_WEIGHT

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(0.8.dp)
                ) {
                    // Top row: 20 (Free Parking) .. 30 (Go to Jail)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(MP_CORNER_WEIGHT),
                        horizontalArrangement = Arrangement.spacedBy(0.8.dp)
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
                                selectionModeActive = isSelectionModeActive,
                                highlightBadgeText = highlightedTileBadges[idx],
                                glowPulseState = glowPulseState,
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
                            verticalArrangement = Arrangement.spacedBy(0.8.dp)
                        ) {
                            for (idx in 19 downTo 11) {
                                TajerBoardTileCell(
                                    tile = TajerShahrBoardAndDecks.tileAt(idx),
                                    orientation = TileEdgeOrientation.LEFT_COL,
                                    state = state,
                                    playerIndexById = playerIndexById,
                                    cellWidthDp = boardW * (MP_CORNER_WEIGHT / MP_TOTAL_WEIGHT),
                                    cellHeightDp = boardH * (1f / MP_TOTAL_WEIGHT),
                                    selectionModeActive = isSelectionModeActive,
                                    highlightBadgeText = highlightedTileBadges[idx],
                                    glowPulseState = glowPulseState,
                                    onClick = { onTileClick(idx) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            }
                        }

                        // Vintage parchment Iran map center
                        val centerStageW = boardW * (9f / MP_TOTAL_WEIGHT)
                        val centerStageH = boardH * (9f / MP_TOTAL_WEIGHT)
                        MonopolyVintageCenterStage(
                            state = state,
                            playerIndexById = playerIndexById,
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
                            canEndTurn = canEndTurn,
                            onEndTurnClick = onEndTurnClick,
                            stageWidthDp = centerStageW,
                            stageHeightDp = centerStageH,
                            modifier = Modifier
                                .weight(9f)
                                .fillMaxHeight()
                        )

                        // Right column: 31..39
                        Column(
                            modifier = Modifier
                                .weight(MP_CORNER_WEIGHT)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(0.8.dp)
                        ) {
                            for (idx in 31..39) {
                                TajerBoardTileCell(
                                    tile = TajerShahrBoardAndDecks.tileAt(idx),
                                    orientation = TileEdgeOrientation.RIGHT_COL,
                                    state = state,
                                    playerIndexById = playerIndexById,
                                    cellWidthDp = boardW * (MP_CORNER_WEIGHT / MP_TOTAL_WEIGHT),
                                    cellHeightDp = boardH * (1f / MP_TOTAL_WEIGHT),
                                    selectionModeActive = isSelectionModeActive,
                                    highlightBadgeText = highlightedTileBadges[idx],
                                    glowPulseState = glowPulseState,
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
                        horizontalArrangement = Arrangement.spacedBy(0.8.dp)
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
                                selectionModeActive = isSelectionModeActive,
                                highlightBadgeText = highlightedTileBadges[idx],
                                glowPulseState = glowPulseState,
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
                    val isStartCorner = tileIdx == 0 && !isHopping
                    val startClusterOffsets = listOf(
                        Offset(-0.26f, 0.22f),
                        Offset(0.08f, 0.22f),
                        Offset(-0.08f, 0.36f),
                        Offset(0.24f, 0.36f)
                    )
                    val off = when {
                        isHopping || siblings.size <= 1 -> if (isStartCorner) Offset(0f, 0.22f) else Offset.Zero
                        isStartCorner -> startClusterOffsets[order % startClusterOffsets.size]
                        else -> clusterOffsets[order % clusterOffsets.size]
                    }

                    val cx = (nx + off.x * (normalCellPx / boardPxW)) * boardPxW
                    val yBias = if (isStartCorner) 0.10f else 0.08f
                    val cy = (ny + (off.y + yBias) * (normalCellPx / boardPxH)) * boardPxH
                    val liftPx = if (isHopping) hopLiftNorm * normalCellPx * 0.62f else 0f
                    val baseSizePx = when {
                        isHopping -> normalCellPx * 0.88f
                        isStartCorner && siblings.size >= 3 -> normalCellPx * 0.50f
                        isStartCorner && siblings.size == 2 -> normalCellPx * 0.58f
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
                        painter = painterResource(R.drawable.ic_mp_jail_cage_3d),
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
}

@Composable
private fun MonopolyVintageCenterStage(
    state: TajerShahrState,
    playerIndexById: Map<String, Int>,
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
    canEndTurn: Boolean = false,
    onEndTurnClick: (() -> Unit)? = null,
    stageWidthDp: Dp = 240.dp,
    stageHeightDp: Dp = 180.dp,
    modifier: Modifier = Modifier
) {
    val activePlayer = state.activePlayer
    val dice = state.lastDice ?: Pair(1, 1)

    Box(
        modifier = modifier
            .background(Color(0xFFEBDDB6))
            .clip(RoundedCornerShape(1.dp))
    ) {
        // Vintage parchment Iran map center background
        Image(
            painter = painterResource(R.drawable.bg_mp_iran_board_center),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle inner edge vignette matching the reference (lightweight vertical tint instead of radial shader)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x225A3B19), Color.Transparent, Color(0x285A3B19))
                    )
                )
        )

        // Inner-rim miniature ownership tokens hugging owned properties (matches reference 1000031122.jpg)
        InnerRimOwnershipMarkers(
            state = state,
            playerIndexById = playerIndexById,
            stageWidthDp = stageWidthDp,
            stageHeightDp = stageHeightDp,
            modifier = Modifier.fillMaxSize()
        )

        // Two large horizontal stacked 3D olive-cream decks (top = Chance clover, bottom = Chest treasure)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            HorizontalPhysicalDeckStack(
                iconRes = R.drawable.ic_mp_chance_clover,
                bgTop = Color(0xFFD2DA9E),
                bgBottom = Color(0xFFBAC47F),
                accentColor = Color(0xFF5A752A),
                iconBottomAligned = false,
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .weight(1f)
                    .padding(vertical = 4.dp)
                    .testTag("monopoly_chance_deck")
            )

            Spacer(modifier = Modifier.height(10.dp))

            HorizontalPhysicalDeckStack(
                iconRes = R.drawable.ic_mp_chest_treasure,
                bgTop = Color(0xFFC2CE91),
                bgBottom = Color(0xFF9DB06B),
                accentColor = Color(0xFF476424),
                iconBottomAligned = true,
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .weight(1f)
                    .padding(vertical = 4.dp)
                    .testTag("monopoly_treasury_deck")
            )
        }

        // Sculpted rounded-corner 3D pearl-ivory twin dice (30% smaller, proportional between decks) — direct tap to roll!
        if (showBoardCenterDice) {
            val dieDp = (minOf(stageWidthDp, stageHeightDp) * 0.25f).coerceIn(38.dp, 56.dp)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Outer transparent container owns tajer_dice_row exclusively; inner wrapper owns tajer_roll_dice_button when active.
                    Box(
                        modifier = Modifier.testTag("tajer_dice_row"),
                        contentAlignment = Alignment.Center
                    ) {
                        val rollTargetModifier = if (canRollDice) {
                            Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = "تاس ریختن",
                                    onClick = onRollDiceClick
                                )
                                .testTag("tajer_roll_dice_button")
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        } else {
                            Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        }
                        Box(
                            modifier = rollTargetModifier,
                            contentAlignment = Alignment.Center
                        ) {
                            IdleDicePulseBox(active = canRollDice && !isAnimatingBoardMove) {
                                DualDice3D(
                                    dieOne = dice.first,
                                    dieTwo = dice.second,
                                    dieSize = dieDp,
                                    spacing = 6.dp,
                                    rollTrigger = diceTrigger,
                                    hapticsEnabled = hapticsEnabled,
                                    isometricBlackPipStyle = true,
                                    onClick = null
                                )
                            }
                        }
                    }

                    if (canEndTurn && onEndTurnClick != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Surface(
                                onClick = onEndTurnClick,
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Transparent,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .testTag("tajer_end_turn_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFF9EBC6), Color(0xFFD9BE87))
                                            )
                                        )
                                        .border(
                                            width = 2.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(Color(0xFF9C6634), Color(0xFF4A2B12))
                                            ),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "✓ پایان نوبت",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF2B180A),
                                        maxLines = 1,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                    )
                                }
                            }
                        }
                    } else if (isAnimatingBoardMove || centerStatusText != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xCC3B2514))
                                    .border(0.8.dp, TajerShahrPalette.BrassGold.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (isAnimatingBoardMove) "در حال حرکت مهره..." else centerStatusText.orEmpty(),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFEF3C7),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Jail exit controls at bottom center only when active player is jailed on their roll
        if (showBoardCenterDice && canRollDice && activePlayer?.inJail == true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                ) {
                    if (onPayJailFine != null) {
                        val canFine = activePlayer.cash >= TajerShahrConstants.JAIL_FINE
                        Surface(
                            onClick = onPayJailFine,
                            enabled = canFine,
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFD97706),
                            border = BorderStroke(1.2.dp, Color(0xFFFDE68A)),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .alpha(if (canFine) 1f else 0.45f)
                                .testTag("tajer_pay_jail_fine_button")
                        ) {
                            Text(
                                text = "جریمه ${formatDollarFa(TajerShahrConstants.JAIL_FINE)}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF1E1106),
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (onUseJailFreeCard != null && activePlayer.jailFreeCards > 0) {
                        Surface(
                            onClick = onUseJailFreeCard,
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF2563EB),
                            border = BorderStroke(1.2.dp, Color.White),
                            shadowElevation = 0.dp,
                            modifier = Modifier.testTag("tajer_use_jail_card_button")
                        ) {
                            Text(
                                text = "کارت آزادی",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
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
                .fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99120A04))
                    .clickable { onDismissCard() },
                contentAlignment = Alignment.Center
            ) {
                drawnCard?.let { card ->
                    val isChance = card.deck == TajerCardDeckType.CHANCE
                    val bg = if (isChance) Color(0xFFFFF6DC) else Color(0xFFE7F0DA)
                    val accent = if (isChance) Color(0xFF3E6B1E) else Color(0xFF8B5A12)
                    val iconRes = if (isChance) R.drawable.ic_mp_chance_clover else R.drawable.ic_mp_chest_treasure

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Card3DFlip(
                            isFaceUp = isCardFaceUp,
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .clickable { onDismissCard() }
                                .testTag("monopoly_drawn_card_flip"),
                            backContent = {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = bg,
                                    border = BorderStroke(2.5.dp, accent),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(132.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Image(
                                            painter = painterResource(iconRes),
                                            contentDescription = null,
                                            modifier = Modifier.size(50.dp)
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
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(132.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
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
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = card.deck.labelFa,
                                                color = accent,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = card.titleFa,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            color = TajerShahrPalette.InkDark,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = card.descriptionFa,
                                            fontSize = 10.sp,
                                            lineHeight = 13.sp,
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
}

@Composable
private fun HorizontalPhysicalDeckStack(
    iconRes: Int,
    bgTop: Color,
    bgBottom: Color,
    accentColor: Color,
    iconBottomAligned: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Thick 3D deck cast shadow + stacked parchment card edges
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 6.dp)
                .background(Color(0x5A160B02), RoundedCornerShape(10.dp))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 4.dp)
                .background(Color(0xFF9C916F), RoundedCornerShape(9.dp))
                .border(0.6.dp, Color(0xFF3E3520), RoundedCornerShape(9.dp))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 2.dp)
                .background(Color(0xFFDDD5B3), RoundedCornerShape(9.dp))
                .border(0.5.dp, Color(0xFF6B6145), RoundedCornerShape(9.dp))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                .border(1.4.dp, Color(0xFFECE6CB), RoundedCornerShape(9.dp))
                .padding(5.dp)
                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
            contentAlignment = if (iconBottomAligned) Alignment.BottomCenter else Alignment.Center
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxHeight(if (iconBottomAligned) 0.56f else 0.72f)
                    .padding(bottom = if (iconBottomAligned) 4.dp else 0.dp)
            )
        }
    }
}

@Composable
private fun IdleDicePulseBox(
    active: Boolean,
    content: @Composable () -> Unit
) {
    val animationsEnabled = com.example.ui.components.LocalTabletopAnimationsEnabled.current
    val pulseState: androidx.compose.runtime.State<Float>? =
        if (active && animationsEnabled && !com.example.ui.motion.GamePacingConfig.instantForTests) {
            val t = rememberInfiniteTransition(label = "mp_dice_idle_pulse")
            t.animateFloat(
                initialValue = 1.0f,
                targetValue = 1.045f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "mp_dice_idle_scale"
            )
        } else {
            null
        }
    // Read pulseState.value strictly inside graphicsLayer so DualDice3D and parent never recompose per frame.
    Box(
        modifier = Modifier.graphicsLayer {
            val s = pulseState?.value ?: 1.0f
            scaleX = s
            scaleY = s
        },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun InnerRimOwnershipMarkers(
    state: TajerShahrState,
    playerIndexById: Map<String, Int>,
    stageWidthDp: Dp,
    stageHeightDp: Dp,
    modifier: Modifier = Modifier
) {
    if (state.properties.isEmpty()) return
    Box(modifier = modifier) {
        val w = stageWidthDp
        val h = stageHeightDp
        val pinSize = 8.dp
        val margin = 3.dp
        state.properties.forEach { (tileIdx, ownership) ->
            val pIdx = playerIndexById[ownership.ownerId] ?: return@forEach
            val color = TajerShahrPalette.pawnColorForIndex(pIdx)
            val xFrac: Float
            val yFrac: Float
            when (tileIdx) {
                in 21..29 -> {
                    xFrac = (tileIdx - 20.5f) / 9f
                    yFrac = 0.025f
                }
                in 1..9 -> {
                    xFrac = (9.5f - tileIdx) / 9f
                    yFrac = 0.975f
                }
                in 11..19 -> {
                    xFrac = 0.015f
                    yFrac = (19.5f - tileIdx) / 9f
                }
                in 31..39 -> {
                    xFrac = 0.985f
                    yFrac = (tileIdx - 30.5f) / 9f
                }
                else -> return@forEach
            }
            val cx = (w * xFrac - pinSize / 2).coerceIn(margin, (w - pinSize - margin).coerceAtLeast(margin))
            val cy = (h * yFrac - pinSize / 2).coerceIn(margin, (h - pinSize - margin).coerceAtLeast(margin))
            Box(
                modifier = Modifier
                    .offset(x = cx, y = cy)
                    .size(pinSize)
                    .clip(CircleShape)
                    .background(if (ownership.isMortgaged) color.copy(alpha = 0.45f) else color)
                    .border(1.dp, Color.White.copy(alpha = 0.9f), CircleShape)
            )
        }
    }
}

private val CompactTileTextStyle = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

@Composable
private fun TajerBoardTileCell(
    tile: TajerBoardTile,
    orientation: TileEdgeOrientation,
    state: TajerShahrState,
    playerIndexById: Map<String, Int>,
    cellWidthDp: Dp,
    cellHeightDp: Dp,
    selectionModeActive: Boolean = false,
    highlightBadgeText: String? = null,
    glowPulseState: androidx.compose.runtime.State<Float>? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ownership = state.properties[tile.index]
    val ownerIndex = ownership?.let { playerIndexById[it.ownerId] }
    val ownerColor = ownerIndex?.let { TajerShahrPalette.pawnColorForIndex(it) }
    val isPendingBuy = state.pendingBuyTileIndex == tile.index
    val groupColor = TajerShahrPalette.colorForGroup(tile.colorGroup)
    val isMortgaged = ownership?.isMortgaged == true
    val isHighlighted = highlightBadgeText != null

    val bgColor = when {
        isMortgaged -> TajerShahrPalette.ParchmentMortgaged
        tile.type == TajerTileType.START -> TajerShahrPalette.StartBg
        tile.type == TajerTileType.JAIL || tile.type == TajerTileType.FREE_PARKING || tile.type == TajerTileType.GO_TO_JAIL -> TajerShahrPalette.CornerBg
        tile.type == TajerTileType.STATION -> TajerShahrPalette.StationBg
        tile.type == TajerTileType.UTILITY -> TajerShahrPalette.UtilityBg
        tile.type == TajerTileType.TAX -> TajerShahrPalette.TaxBg
        else -> TajerShahrPalette.Parchment
    }

    val staticBorderColor = when {
        isPendingBuy -> TajerShahrPalette.ActiveGlow
        ownerColor != null -> ownerColor
        else -> TajerShahrPalette.BoardGridLine
    }

    val isHorizontalStrip = orientation == TileEdgeOrientation.TOP_ROW || orientation == TileEdgeOrientation.BOTTOM_ROW
    val minSide = minOf(cellWidthDp, cellHeightDp)
    val nameFontSp = computeTileLabelSize(tile.nameFa, isHorizontal = isHorizontalStrip, cellW = cellWidthDp.value, cellH = cellHeightDp.value)
    val priceFontSp = (minSide.value * (if (isHorizontalStrip) 0.215f else 0.245f)).coerceIn(5.8f, 8.8f).sp
    val tileAlpha = if (selectionModeActive && !isHighlighted) 0.42f else 1f

    val tileBrush = remember(bgColor, isMortgaged, isHighlighted) {
        if (isHighlighted) {
            Brush.verticalGradient(listOf(Color(0xFFFFF8C5), Color(0xFFF6D97A)))
        } else if (isMortgaged) {
            Brush.verticalGradient(listOf(bgColor, bgColor))
        } else {
            Brush.verticalGradient(
                listOf(
                    androidx.compose.ui.graphics.lerp(bgColor, TajerShahrPalette.ParchmentBright, 0.28f),
                    bgColor,
                    androidx.compose.ui.graphics.lerp(bgColor, TajerShahrPalette.ParchmentDeep, 0.36f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .alpha(tileAlpha)
            .background(tileBrush)
            .then(
                if (isHighlighted) {
                    Modifier.drawWithContent {
                        drawContent()
                        val pulseAlpha = glowPulseState?.value ?: 1f
                        val strokePx = 2.4.dp.toPx()
                        drawRect(
                            color = Color(0xFFFDE047).copy(alpha = pulseAlpha),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
                        )
                    }
                } else {
                    Modifier.border(
                        width = when {
                            isPendingBuy -> 2.0.dp
                            ownerColor != null -> 1.5.dp
                            else -> 0.9.dp
                        },
                        color = staticBorderColor
                    )
                }
            )
            .clickable(onClick = onClick)
            .testTag("tajer_tile_${tile.index}")
    ) {
        if (tile.type == TajerTileType.PROPERTY) {
            val stripThickness = if (isHorizontalStrip) {
                (cellHeightDp * 0.20f).coerceIn(4.8.dp, 8.2.dp)
            } else {
                (cellWidthDp * 0.16f).coerceIn(5.0.dp, 8.2.dp)
            }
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
                    .background(groupColor.copy(alpha = if (isMortgaged) 0.5f else 1f))
                    .border(0.5.dp, TajerShahrPalette.BoardGridLine),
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
                            .padding(0.8.dp)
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
                        .padding(horizontal = 1.dp, vertical = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text(
                        text = tile.nameFa,
                        fontSize = nameFontSp,
                        lineHeight = (nameFontSp.value + 0.6f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isMortgaged) Color(0xFF5A5449) else TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        style = CompactTileTextStyle
                    )
                    if (!isMortgaged) {
                        Text(
                            text = formatDollarFa(tile.price),
                            fontSize = priceFontSp,
                            lineHeight = (priceFontSp.value + 0.4f).sp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.PriceGreen,
                            maxLines = 1,
                            softWrap = false,
                            style = CompactTileTextStyle
                        )
                    }
                }
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpecialOrCornerTileContent(
                    tile = tile,
                    cellWidthDp = cellWidthDp.value,
                    cellHeightDp = cellHeightDp.value,
                    isHorizontal = isHorizontalStrip,
                    ownerColor = ownerColor,
                    isMortgaged = isMortgaged
                )
            }
        }

        // Floating golden action badge when in Direct-on-Board Selection Mode
        if (highlightBadgeText != null) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color(0xEE1A1107), RoundedCornerShape(4.dp))
                        .border(0.9.dp, Color(0xFFFDE047), RoundedCornerShape(4.dp))
                        .padding(horizontal = 2.5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = highlightBadgeText,
                        fontSize = 5.2.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFEF08A),
                        maxLines = 1,
                        softWrap = false,
                        style = CompactTileTextStyle
                    )
                }
            }
        } else if (isMortgaged) {
            // Diagonal red stamp on mortgaged tiles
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
                        fontSize = 5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        style = CompactTileTextStyle
                    )
                }
            }
        }
    }
}

private fun computeTileLabelSize(name: String, isHorizontal: Boolean, cellW: Float, cellH: Float): TextUnit {
    val len = name.length
    val baseW = if (isHorizontal) cellW * 0.21f else cellW * 0.16f
    val baseH = if (isHorizontal) cellH * 0.19f else cellH * 0.26f
    val raw = minOf(baseW, baseH)
    val scaled = when {
        len >= 12 -> raw * 0.72f
        len >= 9 -> raw * 0.80f
        len >= 7 -> raw * 0.90f
        else -> raw
    }
    return scaled.coerceIn(4.8f, 7.8f).sp
}

@Composable
private fun BuildingSprites(level: Int, horizontal: Boolean) {
    val isHotel = level >= TajerShahrConstants.MAX_BUILDING_LEVEL
    if (isHotel) {
        Image(
            painter = painterResource(R.drawable.ic_mp_hotel_3d),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(if (horizontal) 9.5.dp else 8.5.dp)
        )
    } else if (horizontal) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(level.coerceAtMost(4)) {
                Image(
                    painter = painterResource(R.drawable.ic_mp_house_3d),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(7.2.dp)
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
                    painter = painterResource(R.drawable.ic_mp_house_3d),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(7.2.dp)
                )
            }
        }
    }
}

@Composable
private fun SpecialOrCornerTileContent(
    tile: TajerBoardTile,
    cellWidthDp: Float,
    cellHeightDp: Float,
    isHorizontal: Boolean,
    ownerColor: Color?,
    isMortgaged: Boolean
) {
    val cellMinDp = minOf(cellWidthDp, cellHeightDp)
    val labelSp = computeTileLabelSize(tile.nameFa, isHorizontal = isHorizontal, cellW = cellWidthDp, cellH = cellHeightDp)
    val priceSp = (cellMinDp * (if (isHorizontal) 0.18f else 0.21f)).coerceIn(4.8f, 7.6f).sp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 1.dp, vertical = 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            when (tile.type) {
                TajerTileType.START -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(top = 1.dp, bottom = 1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        Text(
                            text = tile.nameFa,
                            fontSize = (cellMinDp * 0.20f).coerceIn(6.2f, 8.6f).sp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.StartRed,
                            maxLines = 1,
                            softWrap = false,
                            style = CompactTileTextStyle
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = TajerShahrPalette.StartRed,
                                modifier = Modifier.size((cellMinDp * 0.21f).coerceIn(7.5f, 12f).dp)
                            )
                            Text(
                                text = "+$${PersianDigits.format(TajerShahrConstants.GO_SALARY)}",
                                fontSize = (cellMinDp * 0.19f).coerceIn(5.5f, 8.0f).sp,
                                fontWeight = FontWeight.Black,
                                color = TajerShahrPalette.PriceGreen,
                                maxLines = 1,
                                softWrap = false,
                                style = CompactTileTextStyle
                            )
                        }
                    }
                }
                TajerTileType.JAIL -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_jail_prisoner),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.82f)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.17f).coerceIn(5.2f, 7.6f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.InkDark,
                        maxLines = 1,
                        softWrap = false,
                        style = CompactTileTextStyle
                    )
                }
                TajerTileType.FREE_PARKING -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_free_parking),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.80f)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.145f).coerceIn(4.6f, 6.4f).sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF1D4ED8),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        style = CompactTileTextStyle
                    )
                }
                TajerTileType.GO_TO_JAIL -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_go_to_jail_police),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.82f)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.14f).coerceIn(4.6f, 6.2f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.DangerRed,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        style = CompactTileTextStyle
                    )
                }
                TajerTileType.CHANCE -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_chance_clover),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.76f)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = labelSp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.ChanceCardAccent,
                        maxLines = 1,
                        softWrap = false,
                        style = CompactTileTextStyle
                    )
                }
                TajerTileType.TREASURY -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_chest_treasure),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.76f)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = labelSp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.ChestCardAccent,
                        maxLines = 1,
                        softWrap = false,
                        style = CompactTileTextStyle
                    )
                }
                TajerTileType.TAX -> {
                    val taxIconRes = if (tile.nameFa.contains("ویژه") || tile.index >= 30) {
                        R.drawable.ic_mp_tax_luxury
                    } else {
                        R.drawable.ic_mp_tax_income
                    }
                    Image(
                        painter = painterResource(taxIconRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.72f)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.135f).coerceIn(4.4f, 5.8f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = CompactTileTextStyle
                    )
                    Text(
                        text = formatDollarFa(tile.taxAmount),
                        fontSize = priceSp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.DangerRed,
                        maxLines = 1,
                        softWrap = false,
                        style = CompactTileTextStyle
                    )
                }
                TajerTileType.STATION -> {
                    Image(
                        painter = painterResource(R.drawable.ic_mp_station_train),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.78f)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.135f).coerceIn(4.4f, 5.8f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = CompactTileTextStyle
                    )
                    if (!isMortgaged) {
                        Text(
                            text = formatDollarFa(tile.price),
                            fontSize = priceSp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.PriceGreen,
                            maxLines = 1,
                            softWrap = false,
                            style = CompactTileTextStyle
                        )
                    }
                }
                TajerTileType.UTILITY -> {
                    Image(
                        painter = painterResource(
                            if (tile.nameFa.contains("برق")) R.drawable.ic_mp_utility_electric else R.drawable.ic_mp_utility_water
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.72f)
                    )
                    Text(
                        text = tile.nameFa,
                        fontSize = (cellMinDp * 0.135f).coerceIn(4.4f, 5.8f).sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = CompactTileTextStyle
                    )
                    if (!isMortgaged) {
                        Text(
                            text = formatDollarFa(tile.price),
                            fontSize = priceSp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.PriceGreen,
                            maxLines = 1,
                            softWrap = false,
                            style = CompactTileTextStyle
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
                    .size(4.dp)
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
                                iconRes = R.drawable.ic_mp_house_3d,
                                iconCount = lvl,
                                compact = compact
                            )
                        }
                        DeedRentRow(
                            label = "با هتل",
                            amount = rents.getOrElse(5) { 0 },
                            iconRes = R.drawable.ic_mp_hotel_3d,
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
                            painter = painterResource(R.drawable.ic_mp_station_train),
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
                            painter = painterResource(if (tile.nameFa.contains("برق")) R.drawable.ic_mp_utility_electric else R.drawable.ic_mp_utility_water),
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
            Box(modifier = Modifier.fillMaxWidth()) {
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
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF16A34A))
                            .border(1.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "انتخاب شده برای معامله",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}
