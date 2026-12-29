package com.example.ui.tajershahr

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.tajershahr.TajerBoardTile
import com.example.game.tajershahr.TajerCard
import com.example.game.tajershahr.TajerDrawnCardEvent
import com.example.game.tajershahr.TajerPlayerState
import com.example.game.tajershahr.TajerRentTransferEvent
import com.example.game.tajershahr.TajerShahrBoardAndDecks
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.tajershahr.TajerShahrState
import com.example.game.tajershahr.TajerShahrStateMachine
import com.example.game.tajershahr.TajerTileType
import com.example.game.tajershahr.TajerTurnPhase
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalGameSpeedPercent
import com.example.ui.components.LocalOnGameSpeedPercentChange
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * ردیابی یکنوای شناسه توالی (`sequenceId`) کارت شانس/خزانه تا کارت قبلی در نوبت‌های بعدی دوباره نمایش داده نشود.
 */
internal fun resolveNextDrawnCardEvent(
    drawnEvent: TajerDrawnCardEvent?,
    lastSeenSequenceId: Int,
    fallbackCardId: String? = null
): Pair<Int, String?> {
    if (drawnEvent == null) return 0 to null
    return when {
        drawnEvent.sequenceId < lastSeenSequenceId -> drawnEvent.sequenceId to null
        drawnEvent.sequenceId > lastSeenSequenceId -> {
            val resolvedId = drawnEvent.cardId.ifBlank { fallbackCardId.orEmpty() }.takeIf { it.isNotBlank() }
            drawnEvent.sequenceId to resolvedId
        }
        else -> lastSeenSequenceId to null
    }
}

/**
 * کلید همگام حرکت بصری برای جلوگیری کامل از پرش (flicker) کارت مقصد در فریم صفر پیش از شروع انیمیشن تاس و مهره.
 */
internal data class TajerVisualMoveKey(
    val diceTurnKey: Int,
    val lastDice: Pair<Int, Int>?,
    val drawnCardSeq: Int,
    val rentTransferSeq: Int,
    val jailEventSeq: Int,
    val playerPositions: List<Pair<String, Int>>
)

internal fun computeTajerVisualMoveKey(state: TajerShahrState): TajerVisualMoveKey =
    TajerVisualMoveKey(
        diceTurnKey = if (state.lastDice != null) state.turnNumber else 0,
        lastDice = state.lastDice,
        drawnCardSeq = state.lastDrawnCard?.sequenceId ?: 0,
        rentTransferSeq = state.lastRentTransfer?.sequenceId ?: 0,
        jailEventSeq = state.lastJailEvent?.sequenceId ?: 0,
        playerPositions = state.players.map { it.playerId to it.position }
    )

internal fun shouldGateTajerDestinationOverlays(
    pendingAnimationCount: Int,
    latestMoveKey: TajerVisualMoveKey,
    completedVisualMoveKey: TajerVisualMoveKey,
    optimisticRollPending: Boolean,
    animationsEnabled: Boolean,
    instantForTests: Boolean
): Boolean {
    if (!animationsEnabled || instantForTests) return false
    return pendingAnimationCount > 0 ||
        optimisticRollPending ||
        latestMoveKey != completedVisualMoveKey
}

private enum class TajerDockActionMode(val titleFa: String) {
    ALL("مدیریت املاک"),
    BUILD("ساختن خانه و هتل"),
    SELL("فروختن خانه و هتل"),
    MORTGAGE("رهن دادن"),
    UNMORTGAGE("از رهن خارج کردن")
}

/**
 * صفحه گیم‌پلی نسخه فیزیکی چوبی و افقی (Landscape) بازی «مونوپولی» (`tajer_shahr`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TajerShahrGameplayScreen(
    state: TajerShahrState,
    canActNow: Boolean = true,
    botPlayerIds: Set<String> = emptySet(),
    errorFa: String? = null,
    onRollDice: () -> Unit = {},
    onBuyProperty: () -> Unit = {},
    onSkipBuyProperty: () -> Unit = {},
    onStartAuction: () -> Unit = {},
    onPlaceAuctionBid: (Int) -> Unit = {},
    onPassAuction: () -> Unit = {},
    onProposeTrade: (String, List<Int>, List<Int>, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onAcceptTrade: () -> Unit = {},
    onRejectTrade: () -> Unit = {},
    onCancelTrade: () -> Unit = {},
    onBuildHouse: (Int) -> Unit = {},
    onSellHouse: (Int) -> Unit = {},
    onMortgageProperty: (Int) -> Unit = {},
    onUnmortgageProperty: (Int) -> Unit = {},
    onPayJailFine: () -> Unit = {},
    onUseJailFreeCard: () -> Unit = {},
    onPayDebt: () -> Unit = {},
    onDeclareBankruptcy: () -> Unit = {},
    onEndTurn: () -> Unit = {},
    onRematch: () -> Unit = {},
    onExit: () -> Unit = {},
    onAnimationBusyChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // قفل خودکار به حالت افقی (Landscape) پس از ترسیم اولین فریم تا همگام‌سازی سطح صفحه مسدود نشود
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val previousOrientationToRestore = remember(activity) { mutableStateOf<Int?>(null) }
    LaunchedEffect(activity) {
        val currentActivity = activity ?: return@LaunchedEffect
        val previousOrientation = currentActivity.requestedOrientation
        if (previousOrientation != ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
            withFrameNanos { }
            withFrameNanos { }
            withFrameNanos { }
            if (!GamePacingConfig.instantForTests) {
                delay(280L)
            }
            previousOrientationToRestore.value = previousOrientation
            currentActivity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }
    DisposableEffect(activity) {
        onDispose {
            val prev = previousOrientationToRestore.value
            val currentActivity = activity
            if (prev != null && currentActivity != null) {
                currentActivity.requestedOrientation = prev
            }
        }
    }

    val feedback = LocalJamBaziFeedback.current
    val soundEnabled = feedback?.soundEnabled ?: true
    val hapticsEnabled = feedback?.hapticsEnabled ?: true
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current

    val currentSpeed by rememberUpdatedState(animationSpeed)
    val currentAnimationsEnabled by rememberUpdatedState(animationsEnabled)
    val currentSoundEnabled by rememberUpdatedState(soundEnabled)
    val currentBusyCallback by rememberUpdatedState(onAnimationBusyChanged)

    var inspectedTileIndex by remember { mutableStateOf<Int?>(null) }
    var activeDockMode by remember { mutableStateOf<TajerDockActionMode?>(null) }
    var infoToastText by remember { mutableStateOf<String?>(null) }
    var infoToastSeq by remember { mutableIntStateOf(0) }
    var showTradeComposer by remember { mutableStateOf(false) }
    var showMenuDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }

    LaunchedEffect(infoToastSeq) {
        if (infoToastText != null && !GamePacingConfig.instantForTests) {
            delay(GamePacingConfig.scaleDelayMs(2_600L))
            infoToastText = null
        }
    }

    val activePlayer = state.activePlayer
    val activeIsBot = activePlayer != null && activePlayer.playerId in botPlayerIds
    val actingIsBot = state.actingPlayerId != null && state.actingPlayerId in botPlayerIds

    val playerIndexById = remember(state.players) {
        state.players.mapIndexed { idx, p -> p.playerId to idx }.toMap()
    }

    // -------------------------------------------------------------------------
    // Eligibility calculations for the 5-button wooden dock
    // -------------------------------------------------------------------------
    val canManagePhase = state.phase == TajerTurnPhase.AWAITING_ROLL ||
        state.phase == TajerTurnPhase.AWAITING_END_TURN
    val canLiquidatePhase = canManagePhase || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION
    val canTradePhase = canManagePhase && state.pendingTrade == null && state.pendingAuction == null

    val ownedByActive = remember(state.properties, activePlayer?.playerId) {
        activePlayer?.let { state.propertiesOwnedBy(it.playerId) }.orEmpty()
    }
    val buildableTiles = remember(state, activePlayer, canActNow, activeIsBot, canManagePhase) {
        if (!canActNow || activeIsBot || activePlayer == null || !canManagePhase) emptyList()
        else ownedByActive.filter { (tile, own) ->
            val group = tile.colorGroup
            group != null &&
                state.ownsFullGroup(activePlayer.playerId, group) &&
                !state.groupHasMortgage(group) &&
                own.level < TajerShahrConstants.MAX_BUILDING_LEVEL &&
                own.level <= state.groupMinLevel(group) &&
                activePlayer.cash >= tile.houseCost
        }
    }
    val sellableTiles = remember(state, activePlayer, canActNow, activeIsBot, canLiquidatePhase) {
        if (!canActNow || activeIsBot || activePlayer == null || !canLiquidatePhase) emptyList()
        else ownedByActive.filter { (tile, own) ->
            val group = tile.colorGroup
            group != null && own.level > 0 && own.level >= state.groupMaxLevel(group)
        }
    }
    val mortgageableTiles = remember(state, activePlayer, canActNow, activeIsBot, canLiquidatePhase) {
        if (!canActNow || activeIsBot || activePlayer == null || !canLiquidatePhase) emptyList()
        else ownedByActive.filter { (tile, own) ->
            val group = tile.colorGroup
            tile.isOwnable && !own.isMortgaged && (group == null || state.groupMaxLevel(group) == 0)
        }
    }
    val unmortgageableTiles = remember(state, activePlayer, canActNow, activeIsBot, canManagePhase) {
        if (!canActNow || activeIsBot || activePlayer == null || !canManagePhase) emptyList()
        else ownedByActive.filter { (tile, own) ->
            own.isMortgaged && activePlayer.cash >= tile.unmortgageCost
        }
    }
    val tradeTargets = remember(state.players, activePlayer?.playerId) {
        if (activePlayer == null) emptyList()
        else state.players.filter { !it.isBankrupt && it.playerId != activePlayer.playerId }
    }
    val canTrade = canActNow && !activeIsBot && canTradePhase && tradeTargets.isNotEmpty()
    val canRollNow = canActNow && !activeIsBot && state.phase == TajerTurnPhase.AWAITING_ROLL
    val canEndTurnNow = canActNow && !activeIsBot && state.phase == TajerTurnPhase.AWAITING_END_TURN
    val hasDoublesRoll = activePlayer != null && !activePlayer.inJail && state.consecutiveDoubles in 1..2

    // -------------------------------------------------------------------------
    // Animation Queues: Dice -> Step-by-Step Pawn Hop -> Card Flip -> Rent Banknotes -> Jail Drop
    // -------------------------------------------------------------------------
    data class QueuedTajerPlayerMove(
        val playerId: String,
        val legs: List<TajerMoveLeg>,
        val color: Color
    )
    data class QueuedTajerStep(
        val moveKey: TajerVisualMoveKey,
        val rollDice: Boolean,
        val dice: Pair<Int, Int>?,
        val moves: List<QueuedTajerPlayerMove>,
        val drawnCardId: String?,
        val cashSnapshot: Map<String, Int>,
        val cashDelta: Int?
    )

    val visualTilePositions = remember {
        mutableStateMapOf<String, Float>().apply {
            state.players.forEach { put(it.playerId, it.position.toFloat()) }
        }
    }
    val visualHopLifts = remember { mutableStateMapOf<String, Float>() }
    var activeHopPlayerId by remember { mutableStateOf<String?>(null) }
    var landingRipple by remember { mutableStateOf<TajerLandingRipple?>(null) }
    var rippleSeq by remember { mutableIntStateOf(0) }

    var displayedCard by remember { mutableStateOf<TajerCard?>(null) }
    var isCardFaceUp by remember { mutableStateOf(false) }

    val latestMoveKey = computeTajerVisualMoveKey(state)
    var completedVisualMoveKey by remember { mutableStateOf(latestMoveKey) }
    var optimisticRollPending by remember { mutableStateOf(false) }
    var pendingAnimationCount by remember { mutableIntStateOf(0) }
    val isAnimatingBoardMove = shouldGateTajerDestinationOverlays(
        pendingAnimationCount = pendingAnimationCount,
        latestMoveKey = latestMoveKey,
        completedVisualMoveKey = completedVisualMoveKey,
        optimisticRollPending = optimisticRollPending,
        animationsEnabled = animationsEnabled,
        instantForTests = GamePacingConfig.instantForTests
    )

    // Clear optimistic roll gate promptly if a roll is rejected or no state change arrives
    LaunchedEffect(optimisticRollPending, errorFa, latestMoveKey) {
        if (optimisticRollPending) {
            if (!errorFa.isNullOrBlank()) {
                optimisticRollPending = false
            } else if (latestMoveKey != completedVisualMoveKey) {
                optimisticRollPending = false
            } else if (!GamePacingConfig.instantForTests) {
                delay(450L)
                optimisticRollPending = false
            }
        }
    }

    // Rent transfer parabolic flying banknote overlay (readable pacing scaled by user speed)
    var activeRentOverlay by remember { mutableStateOf<TajerRentTransferEvent?>(null) }
    var lastSeenRentSeq by remember { mutableIntStateOf(state.lastRentTransfer?.sequenceId ?: 0) }
    LaunchedEffect(state.lastRentTransfer?.sequenceId, isAnimatingBoardMove) {
        val ev = state.lastRentTransfer
        if (ev != null && ev.sequenceId > lastSeenRentSeq && !isAnimatingBoardMove) {
            lastSeenRentSeq = ev.sequenceId
            if (!GamePacingConfig.instantForTests && currentAnimationsEnabled) {
                activeRentOverlay = ev
                GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN, enabled = currentSoundEnabled)
                delay(GamePacingConfig.chanceCardDisplayMs(currentSpeed).coerceAtLeast(1_500L))
                if (activeRentOverlay?.sequenceId == ev.sequenceId) {
                    activeRentOverlay = null
                }
            }
        }
    }

    // Bright «ملک خریداری شد» brief trailer card whenever a property changes from unowned -> owned
    var purchasedCardInfo by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var purchasedCardSeq by remember { mutableIntStateOf(0) }
    var lastOwnedKeys by remember { mutableStateOf(state.properties.keys.toSet()) }
    LaunchedEffect(state.properties.keys, isAnimatingBoardMove) {
        if (isAnimatingBoardMove) return@LaunchedEffect
        val curKeys = state.properties.keys.toSet()
        val newlyBought = (curKeys - lastOwnedKeys).firstOrNull()
        lastOwnedKeys = curKeys
        if (newlyBought != null && !GamePacingConfig.instantForTests && currentAnimationsEnabled) {
            val ownerId = state.properties[newlyBought]?.ownerId
            if (ownerId != null) {
                purchasedCardInfo = newlyBought to ownerId
                purchasedCardSeq += 1
                GameSfxSynthesizer.play(GameSfxCue.COIN_PAY, enabled = currentSoundEnabled)
                delay(GamePacingConfig.chanceCardDisplayMs(currentSpeed).coerceAtLeast(1_600L))
                if (purchasedCardInfo?.first == newlyBought) {
                    purchasedCardInfo = null
                }
            }
        }
    }

    // Iron jail cage spring drop trigger (fires after pawn hop/animation completes)
    var jailDropTrigger by remember { mutableIntStateOf(0) }
    var lastSeenJailSeq by remember { mutableIntStateOf(state.lastJailEvent?.sequenceId ?: 0) }
    var lastInJailMap by remember { mutableStateOf(state.players.associate { it.playerId to it.inJail }) }
    LaunchedEffect(state.lastJailEvent?.sequenceId, state.players.map { it.playerId to it.inJail }, isAnimatingBoardMove) {
        if (isAnimatingBoardMove) return@LaunchedEffect
        val evSeq = state.lastJailEvent?.sequenceId ?: 0
        val newlyJailed = state.players.any { it.inJail && lastInJailMap[it.playerId] != true }
        lastInJailMap = state.players.associate { it.playerId to it.inJail }
        if (evSeq > lastSeenJailSeq || newlyJailed) {
            lastSeenJailSeq = maxOf(lastSeenJailSeq, evSeq)
            jailDropTrigger += 1
        }
    }

    val lastEnqueuedPositions = remember {
        mutableStateMapOf<String, Int>().apply {
            state.players.forEach { put(it.playerId, it.position) }
        }
    }
    val lastEnqueuedCash = remember {
        mutableStateMapOf<String, Int>().apply {
            state.players.forEach { put(it.playerId, it.cash) }
        }
    }
    var lastEnqueuedDiceKey by remember { mutableStateOf(Pair(state.turnNumber, state.lastDice)) }
    var lastEnqueuedCardSeq by remember { mutableIntStateOf(state.lastDrawnCard?.sequenceId ?: 0) }

    var diceTriggerCount by remember { mutableIntStateOf(0) }
    var deltaPopupText by remember { mutableStateOf("") }
    var deltaPopupPositive by remember { mutableStateOf(true) }
    var deltaPopupTrigger by remember { mutableIntStateOf(0) }
    var sidebarDeltaSeq by remember { mutableIntStateOf(0) }
    val sidebarCashDeltas = remember { mutableStateMapOf<String, Pair<Int, Int>>() }
    val displayedCashMap = remember {
        mutableStateMapOf<String, Int>().apply {
            state.players.forEach { put(it.playerId, it.cash) }
        }
    }

    val animationChannel = remember { Channel<QueuedTajerStep>(Channel.UNLIMITED) }

    LaunchedEffect(animationChannel) {
        val stepAnim = Animatable(0f)

        suspend fun playCardFlip(cardId: String) {
            val card = TajerShahrBoardAndDecks.cardById(cardId) ?: return
            displayedCard = card
            isCardFaceUp = false
            GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, enabled = currentSoundEnabled)
            delay(GamePacingConfig.scaleDurationMs(180).toLong())
            isCardFaceUp = true
            delay(GamePacingConfig.chanceCardDisplayMs(currentSpeed))
            isCardFaceUp = false
            delay(GamePacingConfig.scaleDurationMs(280).toLong())
            displayedCard = null
        }

        for (step in animationChannel) {
            try {
                if (!currentAnimationsEnabled || GamePacingConfig.instantForTests) {
                    if (step.rollDice) diceTriggerCount += 1
                    step.moves.forEach { move ->
                        move.legs.lastOrNull()?.toTile?.let { visualTilePositions[move.playerId] = it.toFloat() }
                        visualHopLifts[move.playerId] = 0f
                    }
                    step.cashSnapshot.forEach { (pid, cash) -> displayedCashMap[pid] = cash }
                    if (step.cashDelta != null && step.cashDelta != 0) {
                        deltaPopupPositive = step.cashDelta > 0
                        val absVal = formatDollarFa(kotlin.math.abs(step.cashDelta))
                        deltaPopupText = if (step.cashDelta > 0) "+$absVal" else "-$absVal"
                        deltaPopupTrigger += 1
                    }
                    continue
                }

                if (step.rollDice) {
                    diceTriggerCount += 1
                    GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL, enabled = currentSoundEnabled)
                    delay(GamePacingConfig.diceRollDurationMs(currentSpeed).toLong() + GamePacingConfig.diceSettleHoldMs())
                }

                var cardAlreadyFlipped = false
                for (move in step.moves) {
                    activeHopPlayerId = move.playerId
                    for (leg in move.legs) {
                        var curTile = leg.fromTile
                        val perHopMs = GamePacingConfig.pawnHopPerTileMs(currentSpeed).coerceAtLeast(110)
                        for (s in 1..leg.stepCount) {
                            val nextTile = (curTile + leg.stepDirection).mod(TajerShahrConstants.BOARD_SIZE)
                            stepAnim.snapTo(0f)
                            stepAnim.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = perHopMs, easing = LinearEasing)
                            ) {
                                val t = value
                                val interpPos = (curTile + leg.stepDirection * t).mod(TajerShahrConstants.BOARD_SIZE.toFloat())
                                visualTilePositions[move.playerId] = interpPos
                                visualHopLifts[move.playerId] = sin(PI * t).toFloat()
                            }
                            visualTilePositions[move.playerId] = nextTile.toFloat()
                            visualHopLifts[move.playerId] = 0f
                            rippleSeq += 1
                            landingRipple = TajerLandingRipple(
                                tileIndex = nextTile,
                                color = move.color,
                                triggerSeq = rippleSeq
                            )
                            GameSfxSynthesizer.play(GameSfxCue.PAWN_HOP, enabled = currentSoundEnabled)
                            curTile = nextTile
                        }
                        if (leg.triggersCardFlipAfter && step.drawnCardId != null && !cardAlreadyFlipped) {
                            cardAlreadyFlipped = true
                            activeHopPlayerId = null
                            playCardFlip(step.drawnCardId)
                            activeHopPlayerId = move.playerId
                        }
                    }
                    visualHopLifts[move.playerId] = 0f
                    activeHopPlayerId = null
                }

                if (step.drawnCardId != null && !cardAlreadyFlipped) {
                    playCardFlip(step.drawnCardId)
                }

                step.cashSnapshot.forEach { (pid, cash) -> displayedCashMap[pid] = cash }
                if (step.cashDelta != null && step.cashDelta != 0) {
                    deltaPopupPositive = step.cashDelta > 0
                    val absVal = formatDollarFa(kotlin.math.abs(step.cashDelta))
                    deltaPopupText = if (step.cashDelta > 0) "+$absVal" else "-$absVal"
                    deltaPopupTrigger += 1
                    GameSfxSynthesizer.play(
                        if (step.cashDelta > 0) GameSfxCue.COIN_GAIN else GameSfxCue.COIN_PAY,
                        enabled = currentSoundEnabled
                    )
                }
            } finally {
                activeHopPlayerId = null
                completedVisualMoveKey = step.moveKey
                optimisticRollPending = false
                pendingAnimationCount = (pendingAnimationCount - 1).coerceAtLeast(0)
                if (pendingAnimationCount == 0) {
                    currentBusyCallback(false)
                }
            }
        }
    }

    LaunchedEffect(
        state.turnNumber,
        state.lastDice,
        state.lastEvent?.drawnCardId,
        state.lastDrawnCard?.sequenceId,
        state.lastRentTransfer?.sequenceId,
        state.lastJailEvent?.sequenceId,
        state.players.map { Triple(it.playerId, it.position, it.cash) }
    ) {
        val currentIds = state.players.map { it.playerId }.toSet()
        val currentMoveKey = computeTajerVisualMoveKey(state)
        if (state.turnNumber <= 1 && state.lastDice == null && state.lastEvent == null &&
            state.players.all { it.position == 0 }
        ) {
            state.players.forEach { p ->
                lastEnqueuedPositions[p.playerId] = 0
                visualTilePositions[p.playerId] = 0f
                visualHopLifts[p.playerId] = 0f
                lastEnqueuedCash[p.playerId] = p.cash
                displayedCashMap[p.playerId] = p.cash
            }
            lastEnqueuedDiceKey = Pair(state.turnNumber, null)
            lastEnqueuedCardSeq = 0
            completedVisualMoveKey = currentMoveKey
            optimisticRollPending = false
            return@LaunchedEffect
        }
        lastEnqueuedPositions.keys.retainAll(currentIds)
        lastEnqueuedCash.keys.retainAll(currentIds)
        visualTilePositions.keys.retainAll(currentIds)
        displayedCashMap.keys.retainAll(currentIds)
        state.players.forEach { p ->
            if (p.playerId !in lastEnqueuedPositions) {
                lastEnqueuedPositions[p.playerId] = p.position
                visualTilePositions[p.playerId] = p.position.toFloat()
            }
            if (p.playerId !in lastEnqueuedCash) {
                lastEnqueuedCash[p.playerId] = p.cash
                displayedCashMap[p.playerId] = p.cash
            }
        }

        val diceKey = Pair(state.turnNumber, state.lastDice)
        val diceChanged = state.lastDice != null && diceKey != lastEnqueuedDiceKey
        if (diceChanged) lastEnqueuedDiceKey = diceKey

        val (nextCardSeq, newCardId) = resolveNextDrawnCardEvent(
            drawnEvent = state.lastDrawnCard,
            lastSeenSequenceId = lastEnqueuedCardSeq,
            fallbackCardId = state.lastEvent?.drawnCardId
        )
        lastEnqueuedCardSeq = nextCardSeq

        val playerMoves = mutableListOf<QueuedTajerPlayerMove>()
        state.players.forEach { p ->
            val oldPos = lastEnqueuedPositions[p.playerId] ?: p.position
            if (oldPos != p.position && !p.isBankrupt) {
                val legs = buildTajerMoveLegs(
                    fromTile = oldPos,
                    toTile = p.position,
                    dice = if (diceChanged && p.playerId == state.lastEvent?.actorId) state.lastDice else null,
                    drawnCardId = if (p.playerId == state.lastEvent?.actorId) newCardId else null
                )
                if (legs.isNotEmpty()) {
                    playerMoves += QueuedTajerPlayerMove(
                        playerId = p.playerId,
                        legs = legs,
                        color = TajerShahrPalette.pawnColorForIndex(playerIndexById[p.playerId] ?: 0)
                    )
                }
            }
            lastEnqueuedPositions[p.playerId] = p.position
        }

        val cashSnapshot = state.players.associate { it.playerId to it.cash }
        val allPlayerDeltas = state.players.mapNotNull { p ->
            val old = lastEnqueuedCash[p.playerId]
            if (old != null && old != p.cash) p.playerId to (p.cash - old) else null
        }
        val cashDelta = allPlayerDeltas.firstOrNull()?.second
        state.players.forEach { lastEnqueuedCash[it.playerId] = it.cash }
        if (allPlayerDeltas.isNotEmpty() && !GamePacingConfig.instantForTests) {
            sidebarDeltaSeq += 1
            val seq = sidebarDeltaSeq
            allPlayerDeltas.forEach { (pid, d) ->
                sidebarCashDeltas[pid] = d to seq
            }
        }

        if (diceChanged || playerMoves.isNotEmpty() || newCardId != null) {
            pendingAnimationCount += 1
            currentBusyCallback(true)
            animationChannel.trySend(
                QueuedTajerStep(
                    moveKey = currentMoveKey,
                    rollDice = diceChanged,
                    dice = state.lastDice,
                    moves = playerMoves,
                    drawnCardId = newCardId,
                    cashSnapshot = cashSnapshot,
                    cashDelta = cashDelta
                )
            )
        } else {
            if (pendingAnimationCount == 0) {
                completedVisualMoveKey = currentMoveKey
                optimisticRollPending = false
            }
            if (cashDelta != null && pendingAnimationCount == 0) {
                displayedCashMap.clear()
                displayedCashMap.putAll(cashSnapshot)
                deltaPopupPositive = cashDelta > 0
                val absVal = formatDollarFa(kotlin.math.abs(cashDelta))
                deltaPopupText = if (cashDelta > 0) "+$absVal" else "-$absVal"
                deltaPopupTrigger += 1
                GameSfxSynthesizer.play(
                    if (cashDelta > 0) GameSfxCue.COIN_GAIN else GameSfxCue.COIN_PAY,
                    enabled = currentSoundEnabled
                )
            } else if (pendingAnimationCount == 0) {
                displayedCashMap.clear()
                displayedCashMap.putAll(cashSnapshot)
            }
        }
    }

    LaunchedEffect(state.phase, isAnimatingBoardMove) {
        if (state.phase == TajerTurnPhase.MATCH_FINISHED && !isAnimatingBoardMove) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, enabled = soundEnabled)
        }
    }

    // -------------------------------------------------------------------------
    // Root Wooden Tabletop Surface
    // -------------------------------------------------------------------------
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TajerShahrPalette.WoodDark)
    ) {
        // Full-bleed warm honey-wood horizontal plank tabletop background
        Image(
            painter = painterResource(R.drawable.bg_mp_warm_wood_table),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle warm tabletop vignette (lightweight vertical gradient avoids full-screen radial shader stall)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x28170A03), Color(0x0A000000), Color(0x38170A03))
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 3.dp, vertical = 2.dp)
        ) {
            val isLandscape = maxWidth >= maxHeight

            // Direct-on-Board Glowing Selection Mode map (replaces dark list modal for Build/Sell/Mortgage/Redeem)
            val boardSelectionMode = activeDockMode?.takeIf { it != TajerDockActionMode.ALL }
            val highlightedTileBadges: Map<Int, String> = remember(
                boardSelectionMode,
                buildableTiles,
                sellableTiles,
                mortgageableTiles,
                unmortgageableTiles
            ) {
                when (boardSelectionMode) {
                    TajerDockActionMode.BUILD -> buildableTiles.associate { (tile, own) ->
                        val label = if (own.level >= TajerShahrConstants.MAX_BUILDING_LEVEL - 1) "هتل" else "+۱ خانه"
                        tile.index to "$label ${formatDollarFa(tile.houseCost)}"
                    }
                    TajerDockActionMode.SELL -> sellableTiles.associate { (tile, _) ->
                        tile.index to "فروش +${formatDollarFa(tile.houseCost / 2)}"
                    }
                    TajerDockActionMode.MORTGAGE -> mortgageableTiles.associate { (tile, _) ->
                        tile.index to "رهن +${formatDollarFa(tile.mortgageValue)}"
                    }
                    TajerDockActionMode.UNMORTGAGE -> unmortgageableTiles.associate { (tile, _) ->
                        tile.index to "فک -${formatDollarFa(tile.unmortgageCost)}"
                    }
                    else -> emptyMap()
                }
            }

            // Auto-close glowing mode cleanly when no eligible properties remain after executing an action
            LaunchedEffect(boardSelectionMode, highlightedTileBadges.size) {
                if (boardSelectionMode != null && highlightedTileBadges.isEmpty()) {
                    activeDockMode = null
                }
            }

            val toggleDockMode: (TajerDockActionMode) -> Unit = { mode ->
                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                if (activeDockMode == mode) {
                    activeDockMode = null
                } else {
                    val hasEligible = when (mode) {
                        TajerDockActionMode.BUILD -> buildableTiles.isNotEmpty()
                        TajerDockActionMode.SELL -> sellableTiles.isNotEmpty()
                        TajerDockActionMode.MORTGAGE -> mortgageableTiles.isNotEmpty()
                        TajerDockActionMode.UNMORTGAGE -> unmortgageableTiles.isNotEmpty()
                        TajerDockActionMode.ALL -> true
                    }
                    if (hasEligible) {
                        activeDockMode = mode
                    } else {
                        infoToastText = when (mode) {
                            TajerDockActionMode.BUILD -> "برای ساخت خانه باید همه شهرهای یک رنگ را داشته باشید و نقدینگی کافی داشته باشید."
                            TajerDockActionMode.SELL -> "فعلاً خانه یا هتلی برای فروش ندارید."
                            TajerDockActionMode.MORTGAGE -> "ملک بدون ساخت‌وساز برای رهن دادن موجود نیست."
                            TajerDockActionMode.UNMORTGAGE -> "ملک در رهن قابل فک با موجودی فعلی ندارید."
                            TajerDockActionMode.ALL -> null
                        }
                        infoToastSeq += 1
                    }
                }
            }

            val boardComposable: @Composable (Modifier, Float) -> Unit = { bMod, aspectRatio ->
                Box(modifier = bMod, contentAlignment = Alignment.Center) {
                    TajerShahrBoardGrid(
                        state = state,
                        visualTilePositions = visualTilePositions,
                        visualHopLifts = visualHopLifts,
                        activeHopPlayerId = activeHopPlayerId,
                        landingRipple = landingRipple,
                        displayedCard = displayedCard,
                        isCardFaceUp = isCardFaceUp,
                        onDismissCard = {
                            isCardFaceUp = false
                            displayedCard = null
                        },
                        diceTrigger = diceTriggerCount,
                        canRollDice = !isAnimatingBoardMove && canRollNow && boardSelectionMode == null,
                        isAnimatingBoardMove = isAnimatingBoardMove,
                        hapticsEnabled = hapticsEnabled,
                        onRollDiceClick = {
                            if (!isAnimatingBoardMove && canRollNow) {
                                if (currentAnimationsEnabled && !GamePacingConfig.instantForTests) {
                                    optimisticRollPending = true
                                }
                                onRollDice()
                            }
                        },
                        jailDropTrigger = jailDropTrigger,
                        onPayJailFine = if (canRollNow && activePlayer?.inJail == true) {
                            {
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                onPayJailFine()
                            }
                        } else null,
                        onUseJailFreeCard = if (canRollNow && activePlayer?.inJail == true) {
                            {
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                onUseJailFreeCard()
                            }
                        } else null,
                        canEndTurn = !isAnimatingBoardMove && canEndTurnNow && boardSelectionMode == null,
                        onEndTurnClick = {
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                            onEndTurn()
                        },
                        onTileClick = { idx ->
                            val mode = boardSelectionMode
                            if (mode != null) {
                                if (idx in highlightedTileBadges) {
                                    when (mode) {
                                        TajerDockActionMode.BUILD -> {
                                            GameSfxSynthesizer.play(GameSfxCue.COIN_PAY, enabled = soundEnabled)
                                            onBuildHouse(idx)
                                        }
                                        TajerDockActionMode.SELL -> {
                                            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN, enabled = soundEnabled)
                                            onSellHouse(idx)
                                        }
                                        TajerDockActionMode.MORTGAGE -> {
                                            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN, enabled = soundEnabled)
                                            onMortgageProperty(idx)
                                        }
                                        TajerDockActionMode.UNMORTGAGE -> {
                                            GameSfxSynthesizer.play(GameSfxCue.COIN_PAY, enabled = soundEnabled)
                                            onUnmortgageProperty(idx)
                                        }
                                        TajerDockActionMode.ALL -> Unit
                                    }
                                } else {
                                    activeDockMode = null
                                }
                            } else {
                                inspectedTileIndex = idx
                            }
                        },
                        boardAspectRatio = aspectRatio,
                        isSelectionModeActive = boardSelectionMode != null,
                        highlightedTileBadges = highlightedTileBadges
                    )
                    if (deltaPopupTrigger > 0) {
                        FloatingDeltaPopup(
                            text = deltaPopupText,
                            trigger = deltaPopupTrigger,
                            positive = deltaPopupPositive,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(bottom = 44.dp)
                        )
                    }
                }
            }

            val dockComposable: @Composable (Modifier) -> Unit = { dMod ->
                WoodenManagementDock(
                    canTrade = canTrade,
                    canBuild = buildableTiles.isNotEmpty(),
                    canSell = sellableTiles.isNotEmpty(),
                    canMortgage = mortgageableTiles.isNotEmpty(),
                    canUnmortgage = unmortgageableTiles.isNotEmpty(),
                    activeDockMode = boardSelectionMode,
                    canEndTurn = !isAnimatingBoardMove && canEndTurnNow,
                    hasDoublesRoll = hasDoublesRoll,
                    onTradeClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        activeDockMode = null
                        showTradeComposer = true
                    },
                    onBuildClick = { toggleDockMode(TajerDockActionMode.BUILD) },
                    onSellClick = { toggleDockMode(TajerDockActionMode.SELL) },
                    onMortgageClick = { toggleDockMode(TajerDockActionMode.MORTGAGE) },
                    onUnmortgageClick = { toggleDockMode(TajerDockActionMode.UNMORTGAGE) },
                    onEndTurnClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        onEndTurn()
                    },
                    modifier = dMod
                )
            }

            if (isLandscape) {
                // =============================================================
                // Reference-Exact Landscape Honey-Wood Tabletop Layout
                // =============================================================
                val sidebarWidth = (maxWidth * 0.20f).coerceIn(154.dp, 204.dp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Left/Center Main Stage: Full-Width Adaptive 2.5D Board + Flush-Width 5-Button Dock
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            val dockH = 48.dp
                            val vGap = 4.dp
                            val availBoardH = (maxHeight - dockH - vGap - 2.dp).coerceAtLeast(180.dp)
                            val availBoardW = (maxWidth - 2.dp).coerceAtLeast(240.dp)
                            val adaptiveRatio = (availBoardW / availBoardH).coerceIn(1.0f, 1.72f)
                            val matchedBoardW = minOf(availBoardW, availBoardH * adaptiveRatio)

                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(vGap, Alignment.CenterVertically)
                            ) {
                                boardComposable(
                                    Modifier
                                        .width(matchedBoardW)
                                        .weight(1f)
                                        .padding(top = 1.dp, bottom = 2.dp),
                                    adaptiveRatio
                                )
                                dockComposable(
                                    Modifier.width(matchedBoardW)
                                )
                            }
                        }

                        // Right-Side Caramel-Wood Sidebar (Menu left, Exit right matching 1000031122.jpg)
                        WoodenRightSidebar(
                            state = state,
                            botPlayerIds = botPlayerIds,
                            displayedCashMap = displayedCashMap,
                            sidebarCashDeltas = sidebarCashDeltas,
                            canActNow = canActNow,
                            activeIsBot = activeIsBot,
                            onOpenMenu = {
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                showMenuDialog = true
                            },
                            onExit = {
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                onExit()
                            },
                            modifier = Modifier
                                .width(sidebarWidth)
                                .fillMaxHeight()
                                .testTag("tajer_player_strip")
                        )
                    }
                }
            } else {
                // =============================================================
                // Compact Portrait / Robolectric Fallback Layout
                // =============================================================
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Compact Top Bar with Menu / Guide / Round / Exit
                    WoodenPanelCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "مونوپولی",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TajerShahrPalette.SoftGold
                                )
                                Text(
                                    text = roundLabelText(state),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDE68A),
                                    modifier = Modifier.testTag("tajer_round_label")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                WoodenCircleIconButton(onClick = { showMenuDialog = true }, size = 48.dp) {
                                    Icon(Icons.Filled.Menu, contentDescription = "منو", tint = Color(0xFF351B09), modifier = Modifier.size(22.dp))
                                }
                                WoodenCircleIconButton(onClick = onExit, size = 48.dp) {
                                    Icon(Icons.Filled.Close, contentDescription = "خروج", tint = Color(0xFF351B09), modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }

                    boardComposable(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        1f
                    )

                    dockComposable(Modifier.fillMaxWidth())

                    // Compact 2-column player cards strip
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tajer_player_strip"),
                        maxItemsInEachRow = 2,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.players.forEachIndexed { idx, player ->
                            WoodenPlayerCard(
                                player = player,
                                playerIndex = idx,
                                displayedCash = displayedCashMap[player.playerId] ?: player.cash,
                                isActive = idx == state.activePlayerIndex && state.phase != TajerTurnPhase.MATCH_FINISHED,
                                isBot = player.playerId in botPlayerIds,
                                ownedCount = state.propertiesOwnedBy(player.playerId).size,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Direct-on-Board Selection Mode Top Parchment Instruction Banner (+ × close button)
            AnimatedVisibility(
                visible = boardSelectionMode != null,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
            ) {
                boardSelectionMode?.let { mode ->
                    val instructionText = when (mode) {
                        TajerDockActionMode.BUILD -> "برای ساخت خانه یا هتل، روی زمین‌های درخشان ضربه بزنید"
                        TajerDockActionMode.SELL -> "برای فروش خانه یا هتل، روی زمین درخشان ضربه بزنید"
                        TajerDockActionMode.MORTGAGE -> "برای رهن دادن، روی ملک درخشان ضربه بزنید"
                        TajerDockActionMode.UNMORTGAGE -> "برای فک رهن، روی ملک درخشان ضربه بزنید"
                        TajerDockActionMode.ALL -> ""
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xF5F7E6BE),
                            border = BorderStroke(1.8.dp, Color(0xFFB45309)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.testTag("tajer_selection_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                            ) {
                                Text(
                                    text = instructionText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF3A1E08)
                                )
                                IconButton(
                                    onClick = { activeDockMode = null },
                                    modifier = Modifier.testTag("tajer_selection_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "بستن حالت انتخاب",
                                        tint = Color(0xFF5A2A0A),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional floating info/error toast
            val bannerToast = errorFa?.takeIf { it.isNotBlank() } ?: infoToastText
            if (bannerToast != null && boardSelectionMode == null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (!errorFa.isNullOrBlank()) Color(0xEE7F1D1D) else Color(0xF2F7E6BE),
                    border = BorderStroke(1.2.dp, if (!errorFa.isNullOrBlank()) Color(0xFFFCA5A5) else Color(0xFF92400E)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = bannerToast,
                        fontSize = 11.sp,
                        color = if (!errorFa.isNullOrBlank()) Color.White else Color(0xFF3A1E08),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Rent Transfer Parabolic Banknote Overlay
            AnimatedVisibility(
                visible = !isAnimatingBoardMove && activeRentOverlay != null,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
                exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.9f),
                modifier = Modifier.align(Alignment.Center)
            ) {
                activeRentOverlay?.let { rentEvent ->
                    RentBanknoteOverlayCard(
                        event = rentEvent,
                        state = state,
                        playerIndexById = playerIndexById,
                        onDismiss = { activeRentOverlay = null }
                    )
                }
            }

            // Bright «ملک خریداری شد» trailer overlay card (for bot & human purchases)
            AnimatedVisibility(
                visible = !isAnimatingBoardMove && purchasedCardInfo != null && activeRentOverlay == null && displayedCard == null,
                enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.86f),
                exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.92f),
                modifier = Modifier.align(Alignment.Center)
            ) {
                purchasedCardInfo?.let { (tileIdx, ownerId) ->
                    val tile = TajerShahrBoardAndDecks.tileAt(tileIdx)
                    val buyer = state.playerById(ownerId)
                    val buyerIdx = playerIndexById[ownerId] ?: 0
                    PropertyPurchasedCard(
                        tile = tile,
                        buyerName = cleanPlayerDisplayName(buyer?.displayName.orEmpty()),
                        buyerIndex = buyerIdx,
                        onDismiss = { purchasedCardInfo = null }
                    )
                }
            }

            // Unobtrusive bot thinking badge (replaces gloomy full-screen dark blocking modal during bot buy decision)
            if (!isAnimatingBoardMove && state.phase == TajerTurnPhase.AWAITING_BUY_DECISION && (!canActNow || activeIsBot)) {
                val actorName = cleanPlayerDisplayName(activePlayer?.displayName.orEmpty())
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xF2F7E6BE),
                    border = BorderStroke(1.5.dp, Color(0xFFB45309)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = "در حال بررسی خرید توسط $actorName...",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF3A1E08),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Celebratory Confetti Overlay on game win
        ConfettiCannonOverlay(
            active = state.phase == TajerTurnPhase.MATCH_FINISHED,
            modifier = Modifier.fillMaxSize()
        )

        val anyModalOpen = (!isAnimatingBoardMove && (
            (state.phase == TajerTurnPhase.AWAITING_BUY_DECISION && canActNow && !activeIsBot) ||
                (state.phase == TajerTurnPhase.AWAITING_AUCTION && state.pendingAuction != null) ||
                (state.phase == TajerTurnPhase.AWAITING_TRADE_RESPONSE && state.pendingTrade != null) ||
                (state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION && state.pendingDebt != null) ||
                state.phase == TajerTurnPhase.MATCH_FINISHED
            )) ||
            (showTradeComposer && activePlayer != null && tradeTargets.isNotEmpty() && canTrade) ||
            inspectedTileIndex != null ||
            (activeDockMode == TajerDockActionMode.ALL && activePlayer != null) ||
            showMenuDialog ||
            showGuideDialog
        if (anyModalOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xB80D0703))
                    .testTag("tajer_modal_scrim")
            )
        }
    }

    // -------------------------------------------------------------------------
    // Signature Phase 65 Modals
    // -------------------------------------------------------------------------

    // 1a. Buy Property Title Deed Modal (human turn only — bots show unobtrusive top badge + bright purchased card)
    if (!isAnimatingBoardMove && state.phase == TajerTurnPhase.AWAITING_BUY_DECISION && canActNow && !activeIsBot) {
        val tile = state.pendingBuyTileIndex?.let { TajerShahrBoardAndDecks.tileAt(it) }
        if (tile != null) {
            BuyPropertyDeedDialog(
                tile = tile,
                activePlayer = activePlayer,
                canActNow = canActNow,
                activeIsBot = activeIsBot,
                soundEnabled = soundEnabled,
                onBuyProperty = onBuyProperty,
                onStartAuction = onStartAuction,
                onSkipBuyProperty = onSkipBuyProperty
            )
        }
    }

    // 1b. Live Auction Title Deed Modal
    if (!isAnimatingBoardMove && state.phase == TajerTurnPhase.AWAITING_AUCTION && state.pendingAuction != null) {
        LiveAuctionDeedDialog(
            state = state,
            playerIndexById = playerIndexById,
            canActNow = canActNow && !actingIsBot,
            actingIsBot = actingIsBot,
            soundEnabled = soundEnabled,
            onPlaceAuctionBid = onPlaceAuctionBid,
            onPassAuction = onPassAuction
        )
    }

    // 2a. Incoming Trade Response Modal
    if (!isAnimatingBoardMove && state.phase == TajerTurnPhase.AWAITING_TRADE_RESPONSE && state.pendingTrade != null) {
        val trade = state.pendingTrade
        IncomingTradeDialog(
            state = state,
            proposer = state.playerById(trade.proposerId),
            target = state.playerById(trade.targetPlayerId),
            playerIndexById = playerIndexById,
            canAcceptOrReject = canActNow && !actingIsBot,
            soundEnabled = soundEnabled,
            onAcceptTrade = onAcceptTrade,
            onRejectTrade = onRejectTrade,
            onCancelTrade = onCancelTrade
        )
    }

    // 2b. Two-Way Trade Composer Modal
    if (showTradeComposer && activePlayer != null && tradeTargets.isNotEmpty() && canTrade) {
        TradeComposerDialog(
            state = state,
            proposer = activePlayer,
            targets = tradeTargets,
            playerIndexById = playerIndexById,
            soundEnabled = soundEnabled,
            onProposeTrade = { targetId, offeredIds, requestedIds, offeredCash, requestedCash ->
                showTradeComposer = false
                onProposeTrade(targetId, offeredIds, requestedIds, offeredCash, requestedCash)
            },
            onDismiss = { showTradeComposer = false }
        )
    }

    // 3. Debt Resolution Modal
    if (!isAnimatingBoardMove && state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION && state.pendingDebt != null) {
        DebtResolutionDialog(
            state = state,
            activePlayer = activePlayer,
            canActNow = canActNow,
            activeIsBot = activeIsBot,
            soundEnabled = soundEnabled,
            onPayDebt = onPayDebt,
            onOpenSell = { activeDockMode = TajerDockActionMode.SELL },
            onOpenMortgage = { activeDockMode = TajerDockActionMode.MORTGAGE },
            onDeclareBankruptcy = onDeclareBankruptcy
        )
    }

    // 4. Match Finished Victory Podium Modal
    if (!isAnimatingBoardMove && state.phase == TajerTurnPhase.MATCH_FINISHED) {
        MatchFinishedPodiumDialog(
            state = state,
            botPlayerIds = botPlayerIds,
            playerIndexById = playerIndexById,
            onRematch = onRematch,
            onExit = onExit
        )
    }

    // 5a. Tile Inspector Modal (tap any tile on the board)
    inspectedTileIndex?.let { idx ->
        val tile = TajerShahrBoardAndDecks.tileAt(idx)
        TileInspectorDialog(
            tile = tile,
            state = state,
            canActNow = canActNow && !activeIsBot,
            onBuildHouse = onBuildHouse,
            onSellHouse = onSellHouse,
            onMortgageProperty = onMortgageProperty,
            onUnmortgageProperty = onUnmortgageProperty,
            onDismiss = { inspectedTileIndex = null }
        )
    }

    // 5b. Portfolio Action Sheet (ONLY when opened via Menu -> Portfolio; dock buttons use direct-on-board glow mode!)
    if (activeDockMode == TajerDockActionMode.ALL && activePlayer != null) {
        PropertyActionListDialog(
            mode = TajerDockActionMode.ALL,
            player = activePlayer,
            state = state,
            canActNow = canActNow && !activeIsBot,
            onBuildHouse = onBuildHouse,
            onSellHouse = onSellHouse,
            onMortgageProperty = onMortgageProperty,
            onUnmortgageProperty = onUnmortgageProperty,
            onDismiss = { activeDockMode = null }
        )
    }

    // Menu dialog
    if (showMenuDialog) {
        MonopolyMenuDialog(
            onOpenPortfolio = {
                showMenuDialog = false
                activeDockMode = TajerDockActionMode.ALL
            },
            onOpenGuide = {
                showMenuDialog = false
                showGuideDialog = true
            },
            onRematch = {
                showMenuDialog = false
                onRematch()
            },
            onExit = {
                showMenuDialog = false
                onExit()
            },
            onDismiss = { showMenuDialog = false }
        )
    }

    // Quick Guide dialog
    if (showGuideDialog) {
        MonopolyQuickGuideDialog(onDismiss = { showGuideDialog = false })
    }
}

private fun roundLabelText(state: TajerShahrState): String =
    if (state.rules.maxRounds > 0) {
        "دور ${PersianDigits.format(state.roundNumber)} از ${PersianDigits.format(state.rules.maxRounds)}"
    } else {
        "دور ${PersianDigits.format(state.roundNumber)}"
    }

// =============================================================================
// Right-Side Carved Wooden Sidebar & Player Cards
// =============================================================================

@Composable
private fun WoodenRightSidebar(
    state: TajerShahrState,
    botPlayerIds: Set<String>,
    displayedCashMap: Map<String, Int>,
    sidebarCashDeltas: Map<String, Pair<Int, Int>>,
    canActNow: Boolean,
    activeIsBot: Boolean,
    onOpenMenu: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Reference-exact top bar: Menu (≡) on LEFT, Exit (×) on RIGHT matching 1000031122.jpg
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                ) {
                    WoodenCircleIconButton(onClick = onOpenMenu, size = 52.dp) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "منو",
                            tint = Color(0xFF351B09),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    WoodenCircleIconButton(onClick = onExit, size = 52.dp) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "خروج",
                            tint = Color(0xFF351B09),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Stacked Caramel-Wood Player Plaques with simultaneous floating -$XXX / +$XXX delta badges
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                state.players.forEachIndexed { idx, player ->
                    val isActive = idx == state.activePlayerIndex && state.phase != TajerTurnPhase.MATCH_FINISHED
                    val deltaPair = sidebarCashDeltas[player.playerId]
                    Box(modifier = Modifier.fillMaxWidth()) {
                        WoodenPlayerCard(
                            player = player,
                            playerIndex = idx,
                            displayedCash = displayedCashMap[player.playerId] ?: player.cash,
                            isActive = isActive,
                            isBot = player.playerId in botPlayerIds,
                            ownedCount = state.propertiesOwnedBy(player.playerId).size,
                            compact = state.players.size >= 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (deltaPair != null && deltaPair.first != 0) {
                            val d = deltaPair.first
                            FloatingDeltaPopup(
                                text = (if (d > 0) "+" else "-") + formatDollarFa(kotlin.math.abs(d)),
                                trigger = deltaPair.second,
                                positive = d > 0,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = 6.dp)
                            )
                        }
                    }
                }
            }

            // Subtle waiting pill when bot or remote player is acting
            if (!canActNow || activeIsBot) {
                val activeName = cleanPlayerDisplayName(state.playerById(state.actingPlayerId.orEmpty())?.displayName.orEmpty())
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xCC2A180B),
                    border = BorderStroke(1.dp, TajerShahrPalette.BrassGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (activeIsBot) "در حال بازی ربات ($activeName)..." else "نوبت $activeName",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TajerShahrPalette.SoftGold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                    )
                }
            }

            // Discreet bottom footer round label preserving tajer_round_label testTag
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0x55291507),
                modifier = Modifier.padding(bottom = 1.dp)
            ) {
                Text(
                    text = roundLabelText(state),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xDDEED9A8),
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .testTag("tajer_round_label")
                )
            }
        }
    }
}

@Composable
private fun WoodenPlayerCard(
    player: TajerPlayerState,
    playerIndex: Int,
    displayedCash: Int,
    isActive: Boolean,
    isBot: Boolean,
    ownedCount: Int,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val cleanName = remember(player.displayName) { cleanPlayerDisplayName(player.displayName) }
    val shape = RoundedCornerShape(10.dp)
    val highlighted = isActive && !player.isBankrupt

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFC88B51),
                        Color(0xFFAC6E38),
                        Color(0xFF8C5324)
                    )
                )
            )
            .border(
                width = if (highlighted) 2.6.dp else 1.4.dp,
                brush = if (highlighted) {
                    Brush.linearGradient(listOf(Color(0xFFFFF566), Color(0xFFF5B800), Color(0xFFFFF566)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFE0B17A), Color(0xFF47250C)))
                },
                shape = shape
            )
            .alpha(if (player.isBankrupt) 0.45f else 1f)
            .testTag("tajer_player_chip_${player.playerId}")
    ) {
        // Subtle horizontal wood plank highlight stripe
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = if (compact) 5.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Dark-wood inset Human / Robot portrait tile (matching reference)
            Box(
                modifier = Modifier
                    .size(if (compact) 30.dp else 36.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF6B3E1C))
                    .border(1.dp, Color(0xFF43240C), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBot) Icons.Filled.SmartToy else Icons.Filled.Person,
                    contentDescription = if (isBot) "ربات" else "بازیکن",
                    tint = Color(0xFF311808),
                    modifier = Modifier.size(if (compact) 21.dp else 25.dp)
                )
            }

            // Bold white name + large golden $ balance (no «۰ ملک» sub-badge clutter)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = cleanName,
                        fontSize = if (compact) 11.sp else 12.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (player.inJail && !player.isBankrupt) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xDD991B1B)
                        ) {
                            Text(
                                text = "زندان",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = displayedCash,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "wooden_cash"
                ) { cashVal ->
                    Text(
                        text = if (player.isBankrupt) "ورشکسته" else formatDollarFa(cashVal),
                        fontSize = if (compact) 12.5.sp else 15.sp,
                        fontWeight = FontWeight.Black,
                        color = if (player.isBankrupt) Color(0xFFFCA5A5) else Color(0xFFFFF04D),
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            // 3D Pawn Sprite on the end edge
            MonopolyPawnSprite(
                playerIndex = playerIndex,
                size = if (compact) 26.dp else 32.dp,
                dimmed = player.isBankrupt
            )
        }
    }
}

// =============================================================================
// Bottom 5-Button Carved Wooden Management Dock (+ End Turn Pill)
// =============================================================================

@Composable
private fun WoodenManagementDock(
    canTrade: Boolean,
    canBuild: Boolean,
    canSell: Boolean,
    canMortgage: Boolean,
    canUnmortgage: Boolean,
    activeDockMode: TajerDockActionMode? = null,
    canEndTurn: Boolean,
    hasDoublesRoll: Boolean,
    onTradeClick: () -> Unit,
    onBuildClick: () -> Unit,
    onSellClick: () -> Unit,
    onMortgageClick: () -> Unit,
    onUnmortgageClick: () -> Unit,
    onEndTurnClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Unified 5-button carved wooden dock aligned flush below the board (>= 48.dp touch target)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = modifier
                .height(48.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF9F6332), Color(0xFF77451D), Color(0xFF562F11))
                    )
                )
                .border(1.3.dp, Color(0xFF2D1607), RoundedCornerShape(9.dp))
                .padding(horizontal = 3.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockWoodButton(
                label = "معامله",
                icon = Icons.Filled.SwapHoriz,
                enabled = canTrade,
                selected = false,
                onClick = onTradeClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("tajer_dock_trade_button")
            )
            DockWoodButton(
                label = "ساختن",
                icon = Icons.Filled.HomeWork,
                enabled = canBuild,
                selected = activeDockMode == TajerDockActionMode.BUILD,
                onClick = onBuildClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("tajer_dock_build_button")
            )
            DockWoodButton(
                label = "فروختن",
                icon = Icons.Filled.Sell,
                enabled = canSell,
                selected = activeDockMode == TajerDockActionMode.SELL,
                onClick = onSellClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("tajer_dock_sell_button")
            )
            DockWoodButton(
                label = "رهن دادن",
                icon = Icons.Filled.AccountBalance,
                enabled = canMortgage,
                selected = activeDockMode == TajerDockActionMode.MORTGAGE,
                onClick = onMortgageClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("tajer_dock_mortgage_button")
            )
            DockWoodButton(
                label = "فک رهن",
                icon = Icons.Filled.LockOpen,
                enabled = canUnmortgage,
                selected = activeDockMode == TajerDockActionMode.UNMORTGAGE,
                onClick = onUnmortgageClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("tajer_dock_unmortgage_button")
            )
        }
    }
}

@Composable
private fun DockWoodButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(7.dp),
        color = Color.Transparent,
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled || selected) 1f else 0.56f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        when {
                            selected -> listOf(Color(0xFFF59E0B), Color(0xFFB45309))
                            enabled -> listOf(Color(0xFFBC7B43), Color(0xFF8B5224))
                            else -> listOf(Color(0xFF7D502B), Color(0xFF5D391C))
                        }
                    )
                )
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    brush = Brush.verticalGradient(
                        when {
                            selected -> listOf(Color(0xFFFEF08A), Color(0xFFFDE047))
                            else -> listOf(Color(0xFFD9A66E).copy(alpha = if (enabled) 0.85f else 0.35f), Color(0xFF3E200B))
                        }
                    ),
                    shape = RoundedCornerShape(7.dp)
                )
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color(0xFF2B1304) else if (enabled) Color(0xFFFEF3C7) else Color(0xFFCBBBA0),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (selected) Color(0xFF2B1304) else if (enabled) Color.White else Color(0xFFE0D2BF),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }
    }
}

// =============================================================================
// Modal 1a & 1b: Buy Property Title Deed Modal & Live Auction Modal
// =============================================================================

@Composable
private fun BuyPropertyDeedDialog(
    tile: TajerBoardTile,
    activePlayer: TajerPlayerState?,
    canActNow: Boolean,
    activeIsBot: Boolean,
    soundEnabled: Boolean,
    onBuyProperty: () -> Unit,
    onStartAuction: () -> Unit,
    onSkipBuyProperty: () -> Unit
) {
    val canAfford = activePlayer != null && activePlayer.cash >= tile.price

    Dialog(
        onDismissRequest = { /* Mandatory decision: Buy / Auction / Skip */ },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF7B4820),
                border = BorderStroke(2.2.dp, Color(0xFFE0B17A)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(0.9f)
                    .padding(12.dp)
                    .testTag("tajer_buy_offer_card")
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = Color(0xFFF6E7C1),
                    border = BorderStroke(1.2.dp, Color(0xFFB0844D)),
                    modifier = Modifier.padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left side: Physical Persian Title Deed Card
                        TajerTitleDeedCard(
                            tile = tile,
                            modifier = Modifier.weight(1.05f)
                        )

                        // Right side: Actions
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "پیشنهاد خرید: ${tile.nameFa}",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF3A1E08),
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFFFDF7),
                                    border = BorderStroke(1.dp, Color(0xFFC49B63))
                                ) {
                                    Text(
                                        text = "موجودی شما: ${formatDollarFa(activePlayer?.cash ?: 0)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF4A250B),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                if (!canActNow || activeIsBot) {
                                    Text(
                                        text = "در حال تصمیم‌گیری ${cleanPlayerDisplayName(activePlayer?.displayName.orEmpty())}...",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF5A2E0E),
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    BeveledGameButton(
                                        text = "خرید (${formatDollarFa(tile.price)})",
                                        icon = Icons.Filled.Add,
                                        enabled = canAfford,
                                        topColor = TajerShahrPalette.EmeraldBtnTop,
                                        bottomLipColor = TajerShahrPalette.EmeraldBtnBottom,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        onClick = {
                                            GameSfxSynthesizer.play(GameSfxCue.COIN_PAY, enabled = soundEnabled)
                                            onBuyProperty()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tajer_buy_property_button")
                                    )

                                    // Auction button with wooden gavel sprite
                                    Surface(
                                        onClick = {
                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                            onStartAuction()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFD97706),
                                        border = BorderStroke(1.5.dp, Color(0xFFFEF08A)),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("tajer_start_auction_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Image(
                                                painter = painterResource(R.drawable.ic_mp_gavel),
                                                contentDescription = null,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "مزایده",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFF1F1206)
                                            )
                                        }
                                    }

                                    TextButton(
                                        onClick = {
                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                            onSkipBuyProperty()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("tajer_skip_buy_button")
                                    ) {
                                        Text(
                                            text = "رد کردن",
                                            color = Color(0xFF5A2E0E),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveAuctionDeedDialog(
    state: TajerShahrState,
    playerIndexById: Map<String, Int>,
    canActNow: Boolean,
    actingIsBot: Boolean,
    soundEnabled: Boolean,
    onPlaceAuctionBid: (Int) -> Unit,
    onPassAuction: () -> Unit
) {
    val auction = state.pendingAuction ?: return
    val tile = TajerShahrBoardAndDecks.tileAt(auction.tileIndex)
    val bidder = auction.currentBidderId?.let { state.playerById(it) }
    val highestBidder = auction.highestBidderId?.let { state.playerById(it) }
    val highestIdx = auction.highestBidderId?.let { playerIndexById[it] } ?: 0

    val bidderCash = bidder?.cash ?: 0
    val minSliderBid = auction.currentBid + 10
    val canSlideBid = bidderCash >= minSliderBid
    var sliderBid by remember(auction.currentBid, auction.currentBidderIndex) {
        mutableIntStateOf(minSliderBid.coerceAtMost(bidderCash.coerceAtLeast(minSliderBid)))
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF7B4820),
                border = BorderStroke(2.2.dp, Color(0xFFE0B17A)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth(0.94f)
                    .padding(10.dp)
                    .testTag("tajer_auction_banner")
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = Color(0xFFF6E7C1),
                    border = BorderStroke(1.2.dp, Color(0xFFB0844D)),
                    modifier = Modifier.padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TajerTitleDeedCard(tile = tile, compact = true, modifier = Modifier.weight(0.88f))

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier.weight(1.22f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_mp_gavel),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "مزایده زنده: ${tile.nameFa}",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF3A1E08)
                                    )
                                }

                                // Highest bid bright parchment badge
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFFFDF7),
                                    border = BorderStroke(1.6.dp, Color(0xFFD97706)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (highestBidder != null) {
                                                MonopolyPawnSprite(playerIndex = highestIdx, size = 24.dp)
                                                Text(
                                                    text = cleanPlayerDisplayName(highestBidder.displayName),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color(0xFF3A1E08)
                                                )
                                            } else {
                                                Text(
                                                    text = "بدون پیشنهاد",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF78512A)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(7.dp),
                                            color = Color(0xFF15803D)
                                        ) {
                                            Text(
                                                text = formatDollarFa(auction.currentBid),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                // Active bidder queue
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    auction.activeBidderIds.forEachIndexed { idx, pid ->
                                        val isTurn = idx == auction.currentBidderIndex
                                        val pIdx = playerIndexById[pid] ?: 0
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isTurn) Color(0xFFFDE047) else Color(0xFFE7D3A3))
                                                .border(
                                                    if (isTurn) 2.dp else 1.dp,
                                                    if (isTurn) Color(0xFF92400E) else Color(0xFFB0844D),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            MonopolyPawnSprite(playerIndex = pIdx, size = 21.dp)
                                        }
                                    }
                                }

                                if (!canActNow || actingIsBot) {
                                    Text(
                                        text = "نوبت پیشنهاد: ${cleanPlayerDisplayName(bidder?.displayName.orEmpty())}...",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF5A2E0E)
                                    )
                                } else {
                                    Text(
                                        text = "نوبت شما (${formatDollarFa(bidderCash)})",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF5A2E0E)
                                    )
                                    // Interactive custom bid slider
                                    if (canSlideBid) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Slider(
                                                value = sliderBid.toFloat(),
                                                onValueChange = { raw ->
                                                    val snapped = ((raw / 10f).roundToInt() * 10)
                                                        .coerceIn(minSliderBid, bidderCash)
                                                    sliderBid = snapped
                                                },
                                                valueRange = minSliderBid.toFloat()..bidderCash.coerceAtLeast(minSliderBid + 10).toFloat(),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = Color(0xFFD97706),
                                                    activeTrackColor = Color(0xFF15803D),
                                                    inactiveTrackColor = Color(0xFFD5BE90)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(28.dp)
                                                    .testTag("tajer_auction_bid_slider")
                                            )
                                            Surface(
                                                onClick = {
                                                    GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                                    onPlaceAuctionBid(sliderBid)
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF15803D),
                                                border = BorderStroke(1.dp, Color(0xFFDCFCE7)),
                                                modifier = Modifier.testTag("tajer_auction_slider_submit_button")
                                            ) {
                                                Text(
                                                    text = formatDollarFa(sliderBid),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(10, 50, 100).forEach { step ->
                                            val nextBid = auction.currentBid + step
                                            val enabled = bidder != null && bidder.cash >= nextBid
                                            BeveledGameButton(
                                                text = "+${PersianDigits.format(step)}$",
                                                enabled = enabled,
                                                topColor = TajerShahrPalette.EmeraldBtnTop,
                                                bottomLipColor = TajerShahrPalette.EmeraldBtnBottom,
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                                onClick = {
                                                    GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                                    onPlaceAuctionBid(nextBid)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("tajer_auction_bid_${step}_button")
                                            )
                                        }
                                    }
                                    BeveledGameButton(
                                        text = "انصراف",
                                        topColor = Color(0xFFDC2626),
                                        bottomLipColor = Color(0xFF991B1B),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        onClick = {
                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                            onPassAuction()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .testTag("tajer_auction_pass_button")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// Modal 2a & 2b: Two-Way Trade Composer & Incoming Trade Response
// =============================================================================

@Composable
private fun TradeComposerDialog(
    state: TajerShahrState,
    proposer: TajerPlayerState,
    targets: List<TajerPlayerState>,
    playerIndexById: Map<String, Int>,
    soundEnabled: Boolean,
    onProposeTrade: (String, List<Int>, List<Int>, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTargetId by remember(targets) { mutableStateOf(targets.first().playerId) }
    val target = targets.firstOrNull { it.playerId == selectedTargetId } ?: targets.first()
    val offeredTiles = remember { mutableStateMapOf<Int, Boolean>() }
    val requestedTiles = remember(target.playerId) { mutableStateMapOf<Int, Boolean>() }
    var offeredCash by remember { mutableIntStateOf(0) }
    var requestedCash by remember(target.playerId) { mutableIntStateOf(0) }

    // Only allow trading properties whose color group has NO buildings (matches engine rule)
    val proposerTradable = remember(state, proposer.playerId) {
        state.propertiesOwnedBy(proposer.playerId).filter { (t, _) ->
            val g = t.colorGroup
            g == null || state.groupMaxLevel(g) == 0
        }
    }
    val targetTradable = remember(state, target.playerId) {
        state.propertiesOwnedBy(target.playerId).filter { (t, _) ->
            val g = t.colorGroup
            g == null || state.groupMaxLevel(g) == 0
        }
    }

    val chosenOfferedIds = offeredTiles.filterValues { it }.keys.sorted()
    val chosenRequestedIds = requestedTiles.filterValues { it }.keys.sorted()
    val hasAnyItem = chosenOfferedIds.isNotEmpty() || chosenRequestedIds.isNotEmpty() || offeredCash > 0 || requestedCash > 0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF7B4820),
                border = BorderStroke(2.2.dp, Color(0xFFE0B17A)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.90f)
                    .testTag("tajer_trade_composer_dialog")
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = Color(0xFFF6E7C1),
                    border = BorderStroke(1.2.dp, Color(0xFFB0844D)),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Header + target tabs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "معامله",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF3A1E08)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                targets.forEach { t ->
                                    val isSel = t.playerId == target.playerId
                                    Surface(
                                        onClick = { selectedTargetId = t.playerId },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isSel) Color(0xFFD97706) else Color(0xFFFFF8E8),
                                        border = BorderStroke(1.2.dp, if (isSel) Color(0xFF78350F) else Color(0xFFB0844D))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            MonopolyPawnSprite(playerIndex = playerIndexById[t.playerId] ?: 0, size = 16.dp)
                                            Text(
                                                text = cleanPlayerDisplayName(t.displayName),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                color = if (isSel) Color.White else Color(0xFF3A1E08)
                                            )
                                        }
                                    }
                                }
                            }
                            WoodenCircleIconButton(onClick = onDismiss, size = 48.dp) {
                                Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Color(0xFF351B09), modifier = Modifier.size(20.dp))
                            }
                        }

                        // Two balanced columns + center action buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Your side
                            val proposerClean = cleanPlayerDisplayName(proposer.displayName)
                            TradeSideColumn(
                                title = if (proposerClean == "شما") "شما" else "$proposerClean (شما)",
                                playerIndex = playerIndexById[proposer.playerId] ?: 0,
                                cashAvailable = proposer.cash,
                                tradable = proposerTradable,
                                selectedMap = offeredTiles,
                                cashOffer = offeredCash,
                                onCashOfferChange = { offeredCash = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            // Center Confirm / Cancel buttons
                            Column(
                                modifier = Modifier
                                    .width(106.dp)
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = null,
                                    tint = Color(0xFF15803D),
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                BeveledGameButton(
                                    text = "پیشنهاد دادن",
                                    enabled = hasAnyItem,
                                    topColor = TajerShahrPalette.EmeraldBtnTop,
                                    bottomLipColor = TajerShahrPalette.EmeraldBtnBottom,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
                                    onClick = {
                                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                        onProposeTrade(target.playerId, chosenOfferedIds, chosenRequestedIds, offeredCash, requestedCash)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tajer_trade_submit_button")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                BeveledGameButton(
                                    text = "لغو کردن",
                                    topColor = Color(0xFFDC2626),
                                    bottomLipColor = Color(0xFF991B1B),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tajer_trade_cancel_button")
                                )
                            }

                            // Target side
                            TradeSideColumn(
                                title = cleanPlayerDisplayName(target.displayName),
                                playerIndex = playerIndexById[target.playerId] ?: 0,
                                cashAvailable = target.cash,
                                tradable = targetTradable,
                                selectedMap = requestedTiles,
                                cashOffer = requestedCash,
                                onCashOfferChange = { requestedCash = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TradeSideColumn(
    title: String,
    playerIndex: Int,
    cashAvailable: Int,
    tradable: List<Pair<TajerBoardTile, com.example.game.tajershahr.TajerPropertyOwnership>>,
    selectedMap: MutableMap<Int, Boolean>,
    cashOffer: Int,
    onCashOfferChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFFFF8E8),
        border = BorderStroke(1.2.dp, Color(0xFFB0844D)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MonopolyPawnSprite(playerIndex = playerIndex, size = 24.dp)
                Column {
                    Text(title, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF3A1E08), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("موجودی: ${formatDollarFa(cashAvailable)}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
                }
            }

            // Scrollable grid of crisp mini deed cards with FULL Persian names
            if (tradable.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ملک قابل معامله ندارد",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF78512A),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 84.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(tradable, key = { it.first.index }) { (tile, own) ->
                        val isSelected = selectedMap[tile.index] == true
                        MiniTradeDeedCard(
                            tile = tile,
                            selected = isSelected,
                            isMortgaged = own.isMortgaged,
                            onClick = { selectedMap[tile.index] = !isSelected }
                        )
                    }
                }
            }

            // Cash transfer slider + exact badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "انتقال پول",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF4A250B)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF15803D)
                ) {
                    Text(
                        text = formatDollarFa(cashOffer),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Slider(
                value = cashOffer.toFloat(),
                onValueChange = { onCashOfferChange((it / 10f).roundToInt() * 10) },
                valueRange = 0f..cashAvailable.coerceAtLeast(0).toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFD97706),
                    activeTrackColor = Color(0xFF15803D),
                    inactiveTrackColor = Color(0xFFD5BE90)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
            )
        }
    }
}

@Composable
private fun IncomingTradeDialog(
    state: TajerShahrState,
    proposer: TajerPlayerState?,
    target: TajerPlayerState?,
    playerIndexById: Map<String, Int>,
    canAcceptOrReject: Boolean,
    soundEnabled: Boolean,
    onAcceptTrade: () -> Unit,
    onRejectTrade: () -> Unit,
    onCancelTrade: () -> Unit
) {
    val trade = state.pendingTrade ?: return
    val propName = cleanPlayerDisplayName(proposer?.displayName.orEmpty())
    val targName = cleanPlayerDisplayName(target?.displayName.orEmpty())

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF7B4820),
                border = BorderStroke(2.2.dp, Color(0xFFE0B17A)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(0.92f)
                    .padding(12.dp)
                    .testTag("tajer_trade_banner")
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = Color(0xFFF6E7C1),
                    border = BorderStroke(1.2.dp, Color(0xFFB0844D)),
                    modifier = Modifier.padding(6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "معامله: $propName ← $targName",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF3A1E08)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Offered
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFF8E8),
                                border = BorderStroke(1.dp, Color(0xFFB0844D)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        MonopolyPawnSprite(playerIndex = playerIndexById[trade.proposerId] ?: 0, size = 20.dp)
                                        Text("پیشنهاد $propName", fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = Color(0xFF3A1E08))
                                    }
                                    if (trade.offeredCash > 0) {
                                        Text(formatDollarFa(trade.offeredCash), fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF15803D))
                                    }
                                    trade.offeredTileIds.forEach { tid ->
                                        val t = TajerShahrBoardAndDecks.tileAt(tid)
                                        MiniTradeDeedCard(tile = t, selected = true, isMortgaged = state.properties[tid]?.isMortgaged == true, onClick = {})
                                    }
                                }
                            }

                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(28.dp))

                            // Requested
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFF8E8),
                                border = BorderStroke(1.dp, Color(0xFFB0844D)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        MonopolyPawnSprite(playerIndex = playerIndexById[trade.targetPlayerId] ?: 0, size = 20.dp)
                                        Text("درخواست از $targName", fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = Color(0xFF3A1E08))
                                    }
                                    if (trade.requestedCash > 0) {
                                        Text(formatDollarFa(trade.requestedCash), fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF15803D))
                                    }
                                    trade.requestedTileIds.forEach { tid ->
                                        val t = TajerShahrBoardAndDecks.tileAt(tid)
                                        MiniTradeDeedCard(tile = t, selected = true, isMortgaged = state.properties[tid]?.isMortgaged == true, onClick = {})
                                    }
                                }
                            }
                        }

                        if (canAcceptOrReject) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BeveledGameButton(
                                    text = "رد معامله ✕",
                                    topColor = Color(0xFFDC2626),
                                    bottomLipColor = Color(0xFF991B1B),
                                    onClick = {
                                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                        onRejectTrade()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tajer_trade_reject_button")
                                )
                                BeveledGameButton(
                                    text = "قبول معامله ✓",
                                    topColor = TajerShahrPalette.EmeraldBtnTop,
                                    bottomLipColor = TajerShahrPalette.EmeraldBtnBottom,
                                    onClick = {
                                        GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN, enabled = soundEnabled)
                                        onAcceptTrade()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tajer_trade_accept_button")
                                )
                            }
                        } else {
                            TextButton(onClick = onCancelTrade, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("لغو پیشنهاد", color = Color(0xFFB91C1C), fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// Overlay 3: Rent Transfer Parabolic Banknote Animation Overlay
// =============================================================================

@Composable
private fun PropertyPurchasedCard(
    tile: TajerBoardTile,
    buyerName: String,
    buyerIndex: Int,
    onDismiss: () -> Unit
) {
    Surface(
        onClick = onDismiss,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF6E7C1),
        border = BorderStroke(2.2.dp, Color(0xFF92400E)),
        shadowElevation = 0.dp,
        modifier = Modifier
            .widthIn(max = 360.dp)
            .testTag("tajer_property_purchased_card")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TajerTitleDeedCard(tile = tile, compact = true, modifier = Modifier.width(124.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ملک خریداری شد",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF4A250B)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DoubleArrow,
                                contentDescription = null,
                                tint = Color(0xFF15803D),
                                modifier = Modifier.size(22.dp)
                            )
                            MonopolyPawnSprite(playerIndex = buyerIndex, size = 34.dp)
                        }
                        Text(
                            text = buyerName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3B1E08)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFDC2626),
                            border = BorderStroke(1.2.dp, Color(0xFFFECACA)),
                            modifier = Modifier.graphicsLayer { rotationZ = -6f }
                        ) {
                            Text(
                                text = formatDollarFa(tile.price),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RentBanknoteOverlayCard(
    event: TajerRentTransferEvent,
    state: TajerShahrState,
    playerIndexById: Map<String, Int>,
    onDismiss: () -> Unit
) {
    val payer = state.playerById(event.payerId)
    val receiver = state.playerById(event.receiverId)
    val payerIdx = playerIndexById[event.payerId] ?: 0
    val receiverIdx = playerIndexById[event.receiverId] ?: 1

    val progress = remember(event.sequenceId) { Animatable(0f) }
    LaunchedEffect(event.sequenceId) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing)
        )
    }

    val billCount = 12
    val density = LocalDensity.current

    Surface(
        onClick = onDismiss,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF6F7E7C4),
        border = BorderStroke(2.2.dp, Color(0xFF92400E)),
        shadowElevation = 0.dp,
        modifier = Modifier
            .width(340.dp)
            .height(148.dp)
            .testTag("tajer_rent_overlay")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Header
                Text(
                    text = "اجاره",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF4A250B),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                )

                // Payer pawn (left) -> Receiver pawn (right)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MonopolyPawnSprite(playerIndex = payerIdx, size = 46.dp)
                        Text(
                            text = cleanPlayerDisplayName(payer?.displayName.orEmpty()),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF3B1E08),
                            maxLines = 1
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.DoubleArrow,
                            contentDescription = null,
                            tint = Color(0xFF15803D),
                            modifier = Modifier.size(30.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFEA580C),
                            border = BorderStroke(1.2.dp, Color(0xFFFEF08A))
                        ) {
                            Text(
                                text = formatDollarFa(event.amount),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MonopolyPawnSprite(playerIndex = receiverIdx, size = 46.dp)
                        Text(
                            text = cleanPlayerDisplayName(receiver?.displayName.orEmpty()),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF3B1E08),
                            maxLines = 1
                        )
                    }
                }

                // 12 Banknotes flying along curved parabolic arcs from Payer to Receiver
                val startX = with(density) { 54.dp.toPx() }
                val endX = with(density) { 258.dp.toPx() }
                val baseY = with(density) { 56.dp.toPx() }
                val arcPeak = with(density) { 52.dp.toPx() }

                for (i in 0 until billCount) {
                    val delayFrac = i * 0.045f
                    val localT = ((progress.value - delayFrac) / (1f - delayFrac * 0.65f)).coerceIn(0f, 1f)
                    if (localT in 0.01f..0.99f) {
                        val x = startX + (endX - startX) * localT
                        val y = baseY - sin(PI * localT).toFloat() * (arcPeak + (i % 3) * 14f)
                        val rot = -25f + localT * 55f + (i % 4) * 9f
                        Image(
                            painter = painterResource(R.drawable.ic_mp_cash_bill),
                            contentDescription = null,
                            modifier = Modifier
                                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                                .size(34.dp)
                                .graphicsLayer {
                                    rotationZ = rot
                                    alpha = sin(PI * localT).toFloat().coerceIn(0.25f, 1f)
                                }
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// Debt Resolution, Victory Podium, Property Inspector, Action Lists, Menu & Guide
// =============================================================================

@Composable
private fun DebtResolutionDialog(
    state: TajerShahrState,
    activePlayer: TajerPlayerState?,
    canActNow: Boolean,
    activeIsBot: Boolean,
    soundEnabled: Boolean,
    onPayDebt: () -> Unit,
    onOpenSell: () -> Unit,
    onOpenMortgage: () -> Unit,
    onDeclareBankruptcy: () -> Unit
) {
    val debt = state.pendingDebt ?: return
    val creditorName = debt.creditorId?.let { state.playerById(it)?.displayName }?.let(::cleanPlayerDisplayName) ?: "بانک"
    val canPay = activePlayer != null && activePlayer.cash >= debt.amount

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            WoodenPanelCard(
                highlighted = true,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(0.88f)
                    .testTag("tajer_debt_banner")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(22.dp))
                        Text(
                            text = "تسویه بدهی: ${formatDollarFa(debt.amount)}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "به $creditorName بابت ${debt.reasonFa} • موجودی فعلی: ${formatDollarFa(activePlayer?.cash ?: 0)}",
                        fontSize = 11.sp,
                        color = Color(0xFFE7D8C1),
                        textAlign = TextAlign.Center
                    )

                    if (!canActNow || activeIsBot) {
                        Text("در حال تسویه بدهی...", fontSize = 11.sp, color = TajerShahrPalette.SoftGold)
                    } else {
                        BeveledGameButton(
                            text = "پرداخت بدهی",
                            enabled = canPay,
                            topColor = TajerShahrPalette.EmeraldBtnTop,
                            bottomLipColor = TajerShahrPalette.EmeraldBtnBottom,
                            onClick = {
                                GameSfxSynthesizer.play(GameSfxCue.COIN_PAY, enabled = soundEnabled)
                                onPayDebt()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tajer_pay_debt_button")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BeveledGameButton(
                                text = "فروختن خانه",
                                topColor = Color(0xFFF59E0B),
                                bottomLipColor = Color(0xFFB45309),
                                contentColor = Color(0xFF1F1206),
                                onClick = onOpenSell,
                                modifier = Modifier.weight(1f)
                            )
                            BeveledGameButton(
                                text = "رهن دادن",
                                topColor = Color(0xFFD97706),
                                bottomLipColor = Color(0xFF92400E),
                                contentColor = Color(0xFF1F1206),
                                onClick = onOpenMortgage,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tajer_debt_manage_button")
                            )
                        }
                        TextButton(
                            onClick = onDeclareBankruptcy,
                            modifier = Modifier.testTag("tajer_declare_bankruptcy_button")
                        ) {
                            Text("اعلام ورشکستگی", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchFinishedPodiumDialog(
    state: TajerShahrState,
    botPlayerIds: Set<String>,
    playerIndexById: Map<String, Int>,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            WoodenPanelCard(
                highlighted = true,
                cornerRadius = 18.dp,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(0.9f)
                    .testTag("tajer_finished_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "پایان مسابقه مونوپولی",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.SoftGold
                    )
                    state.endReason?.let {
                        Text(
                            text = it.titleFa,
                            fontSize = 10.5.sp,
                            color = Color(0xFFE7D8C1),
                            textAlign = TextAlign.Center
                        )
                    }
                    state.standings.forEach { st ->
                        val isBot = st.playerId in botPlayerIds
                        val cleanName = cleanPlayerDisplayName(st.displayName)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (st.rank == 1) Color(0xFF14532D) else Color(0x55000000),
                            border = BorderStroke(1.2.dp, if (st.rank == 1) TajerShahrPalette.ActiveGlow else Color(0x44FFFFFF)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tajer_standing_${st.playerId}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MonopolyPawnSprite(playerIndex = playerIndexById[st.playerId] ?: 0, size = 24.dp, dimmed = st.isBankrupt)
                                    Text(
                                        text = "${PersianDigits.format(st.rank)}. $cleanName" + if (isBot) " (ربات)" else "",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = if (st.isBankrupt) "ورشکسته" else "${formatDollarFa(st.netWorth)} • ${PersianDigits.format(st.propertiesCount)} ملک",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (st.isBankrupt) Color(0xFFFCA5A5) else TajerShahrPalette.SoftGold
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BeveledGameButton(
                            text = "بازگشت",
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            topColor = Color(0xFF64748B),
                            bottomLipColor = Color(0xFF334155),
                            onClick = onExit,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tajer_exit_button")
                        )
                        BeveledGameButton(
                            text = "بازی مجدد",
                            icon = Icons.Filled.Replay,
                            topColor = TajerShahrPalette.EmeraldBtnTop,
                            bottomLipColor = TajerShahrPalette.EmeraldBtnBottom,
                            onClick = onRematch,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tajer_rematch_button")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TileInspectorDialog(
    tile: TajerBoardTile,
    state: TajerShahrState,
    canActNow: Boolean,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgageProperty: (Int) -> Unit,
    onUnmortgageProperty: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val ownership = state.properties[tile.index]
    val ownerName = ownership?.let { state.playerById(it.ownerId)?.displayName }?.let(::cleanPlayerDisplayName)
    val active = state.activePlayer

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            WoodenPanelCard(
                highlighted = true,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(0.9f)
                    .testTag("tajer_tile_inspector_sheet")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (tile.isOwnable) {
                        TajerTitleDeedCard(tile = tile, compact = true, modifier = Modifier.weight(1f))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(tile.nameFa, fontSize = 15.sp, fontWeight = FontWeight.Black, color = TajerShahrPalette.SoftGold)
                        if (tile.isOwnable) {
                            val curRent = ownership?.let { TajerShahrStateMachine.calculateRent(state, tile, it) }
                                ?: tile.rentLevels.firstOrNull()
                                ?: 0
                            Text("قیمت: ${formatDollarFa(tile.price)}", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("مالک: ${ownerName ?: "آزاد"}", fontSize = 11.sp, color = Color(0xFFE7D8C1))
                            Text("اجاره فعلی: ${formatDollarFa(curRent)}", fontSize = 11.sp, color = TajerShahrPalette.ActiveGlow, fontWeight = FontWeight.Black)
                            if (ownership != null) {
                                Text(
                                    text = when {
                                        ownership.isMortgaged -> "وضعیت: در رهن (فک رهن ${formatDollarFa(tile.unmortgageCost)})"
                                        ownership.level == TajerShahrConstants.MAX_BUILDING_LEVEL -> "وضعیت: هتل"
                                        else -> "وضعیت: ${PersianDigits.format(ownership.level)} خانه"
                                    },
                                    fontSize = 10.sp,
                                    color = if (ownership.isMortgaged) Color(0xFFFCA5A5) else Color(0xFFD1FAE5)
                                )
                            }
                            if (canActNow && active != null && ownership != null && ownership.ownerId == active.playerId) {
                                val group = tile.colorGroup
                                val phaseOk = state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN
                                val liqOk = phaseOk || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION
                                val canBuild = group != null && phaseOk && state.ownsFullGroup(active.playerId, group) &&
                                    !state.groupHasMortgage(group) && ownership.level < TajerShahrConstants.MAX_BUILDING_LEVEL &&
                                    ownership.level <= state.groupMinLevel(group) && active.cash >= tile.houseCost
                                val canSell = group != null && liqOk && ownership.level > 0 && ownership.level >= state.groupMaxLevel(group)
                                val canMort = liqOk && !ownership.isMortgaged && (group == null || state.groupMaxLevel(group) == 0)
                                val canUnmort = phaseOk && ownership.isMortgaged && active.cash >= tile.unmortgageCost

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (canBuild) ActionChipBtn("ساختن", Color(0xFF16A34A)) { onBuildHouse(tile.index) }
                                    if (canSell) ActionChipBtn("فروختن", Color(0xFFD97706)) { onSellHouse(tile.index) }
                                    if (canMort) ActionChipBtn("رهن دادن", Color(0xFF475569)) { onMortgageProperty(tile.index) }
                                    if (canUnmort) ActionChipBtn("از رهن خارج کردن", Color(0xFF2563EB)) { onUnmortgageProperty(tile.index) }
                                }
                            }
                        } else {
                            val info = when (tile.type) {
                                TajerTileType.START -> "با عبور یا فرود روی خانه شروع ${formatDollarFa(state.rules.goSalary)} پاداش می‌گیرید."
                                TajerTileType.JAIL -> "ملاقات آزاد است؛ زندانیان با تاس جفت، جریمه ۵۰$ یا کارت آزادی خارج می‌شوند."
                                TajerTileType.FREE_PARKING -> "توقفگاه رایگان بدون هزینه و جریمه."
                                TajerTileType.GO_TO_JAIL -> "مستقیم به خانه زندان منتقل می‌شوید."
                                TajerTileType.CHANCE -> "یک کارت تصادفی شانس می‌کشید."
                                TajerTileType.TREASURY -> "یک کارت تصادفی خزانه می‌کشید."
                                TajerTileType.TAX -> "مبلغ ${formatDollarFa(tile.taxAmount)} مالیات به بانک می‌پردازید."
                                else -> ""
                            }
                            Text(info, fontSize = 11.5.sp, color = Color(0xFFF3E7D3), lineHeight = 16.sp)
                        }
                        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                            Text("بستن", color = TajerShahrPalette.SoftGold, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionChipBtn(
    label: String,
    color: Color,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = color,
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (enabled) 0.6f else 0.25f)),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = Color.White.copy(alpha = if (enabled) 1f else 0.55f)
            )
        }
    }
}

@Composable
private fun PropertyActionListDialog(
    mode: TajerDockActionMode,
    player: TajerPlayerState,
    state: TajerShahrState,
    canActNow: Boolean,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgageProperty: (Int) -> Unit,
    onUnmortgageProperty: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val owned = state.propertiesOwnedBy(player.playerId)
    val phaseOk = state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN
    val liqOk = phaseOk || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION

    val filtered = owned.filter { (tile, own) ->
        val group = tile.colorGroup
        when (mode) {
            TajerDockActionMode.ALL -> true
            TajerDockActionMode.BUILD -> group != null && state.ownsFullGroup(player.playerId, group) && !state.groupHasMortgage(group) && own.level < TajerShahrConstants.MAX_BUILDING_LEVEL
            TajerDockActionMode.SELL -> group != null && own.level > 0
            TajerDockActionMode.MORTGAGE -> !own.isMortgaged && (group == null || state.groupMaxLevel(group) == 0)
            TajerDockActionMode.UNMORTGAGE -> own.isMortgaged
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            WoodenPanelCard(
                highlighted = true,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(0.9f)
                    .heightIn(max = 360.dp)
                    .testTag("tajer_portfolio_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(mode.titleFa, fontSize = 15.sp, fontWeight = FontWeight.Black, color = TajerShahrPalette.SoftGold)
                            Text("موجودی: ${formatDollarFa(player.cash)}", fontSize = 10.sp, color = Color(0xFFE7D8C1))
                        }
                        WoodenCircleIconButton(onClick = onDismiss, size = 48.dp) {
                            Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Color(0xFF351B09), modifier = Modifier.size(20.dp))
                        }
                    }

                    if (filtered.isEmpty()) {
                        val emptyHint = when (mode) {
                            TajerDockActionMode.BUILD -> "برای ساختن خانه باید همه زمین‌های یک گروه رنگی بدون رهن را داشته باشید."
                            TajerDockActionMode.SELL -> "هنوز خانه یا هتلی برای فروش روی املاک شما ساخته نشده است."
                            TajerDockActionMode.MORTGAGE -> "ملک بدون رهن و بدون ساختمان واجد شرایط رهن ندارید."
                            TajerDockActionMode.UNMORTGAGE -> "در حال حاضر هیچ ملکی در رهن ندارید."
                            TajerDockActionMode.ALL -> "هنوز ملکی در اختیار ندارید."
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = emptyHint,
                                fontSize = 12.sp,
                                color = Color(0xFFE7D8C1),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filtered.forEach { (tile, own) ->
                                val group = tile.colorGroup
                                val canBuild = canActNow && group != null && phaseOk && state.ownsFullGroup(player.playerId, group) &&
                                    !state.groupHasMortgage(group) && own.level < TajerShahrConstants.MAX_BUILDING_LEVEL &&
                                    own.level <= state.groupMinLevel(group) && player.cash >= tile.houseCost
                                val canSell = canActNow && group != null && liqOk && own.level > 0 && own.level >= state.groupMaxLevel(group)
                                val canMort = canActNow && liqOk && !own.isMortgaged && (group == null || state.groupMaxLevel(group) == 0)
                                val canUnmort = canActNow && phaseOk && own.isMortgaged && player.cash >= tile.unmortgageCost

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x661E1108),
                                    border = BorderStroke(1.2.dp, TajerShahrPalette.colorForGroup(group)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tajer_portfolio_item_${tile.index}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 10.dp, height = 28.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(TajerShahrPalette.colorForGroup(group))
                                            )
                                            Column {
                                                Text(tile.nameFa, fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    when {
                                                        own.isMortgaged -> Text("در رهن", fontSize = 9.5.sp, color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                                                        own.level >= TajerShahrConstants.MAX_BUILDING_LEVEL -> {
                                                            Image(painter = painterResource(R.drawable.ic_mp_hotel_3d), contentDescription = null, modifier = Modifier.size(14.dp))
                                                            Text("هتل", fontSize = 9.5.sp, color = TajerShahrPalette.SoftGold)
                                                        }
                                                        own.level > 0 -> {
                                                            repeat(own.level) {
                                                                Image(painter = painterResource(R.drawable.ic_mp_house_3d), contentDescription = null, modifier = Modifier.size(13.dp))
                                                            }
                                                        }
                                                        else -> Text("بدون خانه", fontSize = 9.5.sp, color = Color(0xFFD6C7B2))
                                                    }
                                                }
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            if (mode == TajerDockActionMode.BUILD || mode == TajerDockActionMode.ALL) {
                                                ActionChipBtn(
                                                    label = "ساخت (${formatDollarFa(tile.houseCost)})",
                                                    color = if (canBuild) Color(0xFF16A34A) else Color(0x66475569),
                                                    enabled = canBuild,
                                                    modifier = Modifier.testTag("tajer_build_btn_${tile.index}")
                                                ) { onBuildHouse(tile.index) }
                                            }
                                            if (mode == TajerDockActionMode.SELL || (mode == TajerDockActionMode.ALL && own.level > 0)) {
                                                ActionChipBtn(
                                                    label = "فروش (+${formatDollarFa(tile.houseSellValue)})",
                                                    color = if (canSell) Color(0xFFD97706) else Color(0x66475569),
                                                    enabled = canSell,
                                                    modifier = Modifier.testTag("tajer_sell_btn_${tile.index}")
                                                ) { onSellHouse(tile.index) }
                                            }
                                            if (mode == TajerDockActionMode.MORTGAGE || (mode == TajerDockActionMode.ALL && !own.isMortgaged)) {
                                                ActionChipBtn(
                                                    label = "رهن (+${formatDollarFa(tile.mortgageValue)})",
                                                    color = if (canMort) Color(0xFF64748B) else Color(0x66475569),
                                                    enabled = canMort,
                                                    modifier = Modifier.testTag("tajer_mortgage_btn_${tile.index}")
                                                ) { onMortgageProperty(tile.index) }
                                            }
                                            if (mode == TajerDockActionMode.UNMORTGAGE || (mode == TajerDockActionMode.ALL && own.isMortgaged)) {
                                                ActionChipBtn(
                                                    label = "فک رهن (-${formatDollarFa(tile.unmortgageCost)})",
                                                    color = if (canUnmort) Color(0xFF2563EB) else Color(0x66475569),
                                                    enabled = canUnmort,
                                                    modifier = Modifier.testTag("tajer_unmortgage_btn_${tile.index}")
                                                ) { onUnmortgageProperty(tile.index) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonopolyMenuDialog(
    onOpenPortfolio: () -> Unit,
    onOpenGuide: () -> Unit,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            WoodenPanelCard(highlighted = true, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("منوی مونوپولی", fontSize = 16.sp, fontWeight = FontWeight.Black, color = TajerShahrPalette.SoftGold)
                    val speedPct = LocalGameSpeedPercent.current
                    val onSpeedPctChange = LocalOnGameSpeedPercentChange.current
                    if (onSpeedPctChange != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x33000000), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "سرعت بازی: ${PersianDigits.format(speedPct)}٪ — ${GamePacingConfig.speedPresetLabelFa(speedPct)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFDE68A)
                            )
                            androidx.compose.material3.Slider(
                                value = speedPct.toFloat(),
                                onValueChange = { raw ->
                                    onSpeedPctChange(GamePacingConfig.clampSpeedPercent(raw.roundToInt()))
                                },
                                valueRange = GamePacingConfig.MIN_SPEED_PERCENT.toFloat()..GamePacingConfig.MAX_SPEED_PERCENT.toFloat(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("monopoly_menu_speed_slider")
                            )
                        }
                    }
                    BeveledGameButton(text = "مدیریت املاک", topColor = Color(0xFF2563EB), bottomLipColor = Color(0xFF1E3A8A), onClick = onOpenPortfolio, modifier = Modifier.fillMaxWidth())
                    BeveledGameButton(text = "راهنمای سریع", topColor = Color(0xFFD97706), bottomLipColor = Color(0xFF92400E), onClick = onOpenGuide, modifier = Modifier.fillMaxWidth())
                    BeveledGameButton(text = "شروع مجدد بازی", topColor = TajerShahrPalette.EmeraldBtnTop, bottomLipColor = TajerShahrPalette.EmeraldBtnBottom, onClick = onRematch, modifier = Modifier.fillMaxWidth())
                    BeveledGameButton(text = "خروج از بازی", topColor = Color(0xFFDC2626), bottomLipColor = Color(0xFF991B1B), onClick = onExit, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun MonopolyQuickGuideDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            WoodenPanelCard(highlighted = true, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("راهنمای سریع مونوپولی", fontSize = 15.sp, fontWeight = FontWeight.Black, color = TajerShahrPalette.SoftGold)
                    Text("• روی تاس وسط صفحه بزنید تا مهره شما حرکت کند.", fontSize = 11.sp, color = Color.White)
                    Text("• با خرید تمام زمین‌های هم‌رنگ می‌توانید خانه (تا ۴ عدد) و سپس هتل بسازید.", fontSize = 11.sp, color = Color.White)
                    Text("• از نوار پایین صفحه برای معامله، ساختن، فروختن، رهن دادن و فک رهن (+۱۰٪) استفاده کنید.", fontSize = 11.sp, color = Color.White)
                    Text("• در زندان می‌توانید با جفت آوردن، پرداخت ۵۰$ یا کارت آزادی آزاد شوید.", fontSize = 11.sp, color = Color.White)
                    Text("• اگر ملکی را نخرید می‌توانید آن را به مزایده زنده بگذارید.", fontSize = 11.sp, color = Color.White)
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                        Text("متوجه شدم", color = TajerShahrPalette.SoftGold, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
