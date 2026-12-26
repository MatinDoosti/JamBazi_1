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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.game.tajershahr.TajerPlayerState
import com.example.game.tajershahr.TajerRentTransferEvent
import com.example.game.tajershahr.TajerShahrBoardAndDecks
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.tajershahr.TajerShahrState
import com.example.game.tajershahr.TajerShahrStateMachine
import com.example.game.tajershahr.TajerTileType
import com.example.game.tajershahr.TajerTurnPhase
import com.example.ui.components.LocalGameAnimationSpeed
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
    // قفل خودکار به حالت افقی (Landscape) هنگام فعال بودن مونوپولی و بازگرداندن هنگام خروج
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity) {
        val previousOrientation = activity?.requestedOrientation
        if (activity != null) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
            if (activity != null && previousOrientation != null) {
                activity.requestedOrientation = previousOrientation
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
    var showTradeComposer by remember { mutableStateOf(false) }
    var showMenuDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }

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

    var pendingAnimationCount by remember { mutableIntStateOf(0) }
    val isAnimatingBoardMove = pendingAnimationCount > 0

    // Rent transfer parabolic flying banknote overlay
    var activeRentOverlay by remember { mutableStateOf<TajerRentTransferEvent?>(null) }
    var lastSeenRentSeq by remember { mutableIntStateOf(state.lastRentTransfer?.sequenceId ?: 0) }
    LaunchedEffect(state.lastRentTransfer?.sequenceId, isAnimatingBoardMove) {
        val ev = state.lastRentTransfer
        if (ev != null && ev.sequenceId > lastSeenRentSeq && !isAnimatingBoardMove) {
            lastSeenRentSeq = ev.sequenceId
            if (!GamePacingConfig.instantForTests && currentAnimationsEnabled) {
                activeRentOverlay = ev
                GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN, enabled = currentSoundEnabled)
                delay(1500L)
                if (activeRentOverlay?.sequenceId == ev.sequenceId) {
                    activeRentOverlay = null
                }
            }
        }
    }

    // Iron jail cage spring drop trigger
    var jailDropTrigger by remember { mutableIntStateOf(0) }
    var lastSeenJailSeq by remember { mutableIntStateOf(state.lastJailEvent?.sequenceId ?: 0) }
    var lastInJailMap by remember { mutableStateOf(state.players.associate { it.playerId to it.inJail }) }
    LaunchedEffect(state.lastJailEvent?.sequenceId, state.players.map { it.playerId to it.inJail }) {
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
    var lastEnqueuedCardKey by remember { mutableStateOf(Pair(state.turnNumber, state.lastEvent?.drawnCardId ?: state.lastDrawnCard?.cardId)) }

    var diceTriggerCount by remember { mutableIntStateOf(0) }
    var deltaPopupText by remember { mutableStateOf("") }
    var deltaPopupPositive by remember { mutableStateOf(true) }
    var deltaPopupTrigger by remember { mutableIntStateOf(0) }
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
            delay(if (GamePacingConfig.instantForTests) 0L else 140L)
            isCardFaceUp = true
            delay(if (GamePacingConfig.instantForTests) 0L else 1600L.coerceAtMost(GamePacingConfig.chanceCardDisplayMs(currentSpeed)))
            isCardFaceUp = false
            delay(if (GamePacingConfig.instantForTests) 0L else 260L)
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
                        val perHopMs = (GamePacingConfig.pawnHopPerTileMs(currentSpeed) * 0.78f).roundToInt().coerceAtLeast(110)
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
        state.players.map { Triple(it.playerId, it.position, it.cash) }
    ) {
        val currentIds = state.players.map { it.playerId }.toSet()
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
            lastEnqueuedCardKey = Pair(state.turnNumber, null)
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

        val drawnId = state.lastEvent?.drawnCardId ?: state.lastDrawnCard?.cardId
        val cardKey = Pair(state.turnNumber, drawnId)
        val newCardId = if (drawnId != null && cardKey != lastEnqueuedCardKey) {
            lastEnqueuedCardKey = cardKey
            drawnId
        } else null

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
        val cashDelta = state.players.mapNotNull { p ->
            val old = lastEnqueuedCash[p.playerId]
            if (old != null && old != p.cash) p.cash - old else null
        }.firstOrNull()
        state.players.forEach { lastEnqueuedCash[it.playerId] = it.cash }

        if (diceChanged || playerMoves.isNotEmpty() || newCardId != null) {
            pendingAnimationCount += 1
            currentBusyCallback(true)
            animationChannel.trySend(
                QueuedTajerStep(
                    rollDice = diceChanged,
                    dice = state.lastDice,
                    moves = playerMoves,
                    drawnCardId = newCardId,
                    cashSnapshot = cashSnapshot,
                    cashDelta = cashDelta
                )
            )
        } else if (cashDelta != null && !isAnimatingBoardMove) {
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
        } else if (!isAnimatingBoardMove) {
            displayedCashMap.clear()
            displayedCashMap.putAll(cashSnapshot)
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
        // Full-bleed authentic wooden tabletop background
        Image(
            painter = painterResource(R.drawable.bg_mp_wood_table),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle warm tabletop vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x0D000000), Color(0x66170A03)),
                        radius = 950f
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val isLandscape = maxWidth >= maxHeight

            val boardComposable: @Composable (Modifier) -> Unit = { bMod ->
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
                        canRollDice = !isAnimatingBoardMove && canRollNow,
                        isAnimatingBoardMove = isAnimatingBoardMove,
                        hapticsEnabled = hapticsEnabled,
                        onRollDiceClick = {
                            if (!isAnimatingBoardMove && canRollNow) {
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
                        onTileClick = { idx -> inspectedTileIndex = idx }
                    )
                    if (deltaPopupTrigger > 0) {
                        FloatingDeltaPopup(
                            text = deltaPopupText,
                            trigger = deltaPopupTrigger,
                            positive = deltaPopupPositive,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(bottom = 52.dp)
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
                    canEndTurn = !isAnimatingBoardMove && canEndTurnNow,
                    hasDoublesRoll = hasDoublesRoll,
                    onTradeClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        showTradeComposer = true
                    },
                    onBuildClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        activeDockMode = TajerDockActionMode.BUILD
                    },
                    onSellClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        activeDockMode = TajerDockActionMode.SELL
                    },
                    onMortgageClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        activeDockMode = TajerDockActionMode.MORTGAGE
                    },
                    onUnmortgageClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        activeDockMode = TajerDockActionMode.UNMORTGAGE
                    },
                    onEndTurnClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        onEndTurn()
                    },
                    modifier = dMod
                )
            }

            if (isLandscape) {
                // =============================================================
                // Primary Authentic Landscape Wooden Tabletop Layout (LTR outer: Board Left/Center, Sidebar Right)
                // =============================================================
                val sidebarWidth = (maxWidth * 0.25f).coerceIn(184.dp, 232.dp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Left/Center Main Stage: Square 40-Tile Board + Bottom 5-Button Wooden Dock
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            boardComposable(
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            dockComposable(
                                Modifier
                                    .widthIn(max = 580.dp)
                                    .fillMaxWidth()
                            )
                        }

                        // Right-Side Carved Wooden Sidebar
                        WoodenRightSidebar(
                            state = state,
                            botPlayerIds = botPlayerIds,
                            displayedCashMap = displayedCashMap,
                            canActNow = canActNow,
                            activeIsBot = activeIsBot,
                            onOpenMenu = {
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                showMenuDialog = true
                            },
                            onOpenGuide = {
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                                showGuideDialog = true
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
                                WoodenCircleIconButton(onClick = { showMenuDialog = true }, size = 30.dp) {
                                    Icon(Icons.Filled.Menu, contentDescription = "منو", tint = TajerShahrPalette.SoftGold, modifier = Modifier.size(16.dp))
                                }
                                WoodenCircleIconButton(onClick = { showGuideDialog = true }, size = 30.dp) {
                                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "راهنما", tint = TajerShahrPalette.SoftGold, modifier = Modifier.size(16.dp))
                                }
                                WoodenCircleIconButton(onClick = onExit, size = 30.dp) {
                                    Icon(Icons.Filled.Close, contentDescription = "خروج", tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    boardComposable(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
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

            // Optional floating error toast
            if (!errorFa.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xEE7F1D1D),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = errorFa,
                        fontSize = 11.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Rent Transfer Parabolic Banknote Overlay
            AnimatedVisibility(
                visible = activeRentOverlay != null,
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
        }

        // Celebratory Confetti Overlay on game win
        ConfettiCannonOverlay(
            active = state.phase == TajerTurnPhase.MATCH_FINISHED,
            modifier = Modifier.fillMaxSize()
        )
    }

    // -------------------------------------------------------------------------
    // Signature Phase 65 Modals
    // -------------------------------------------------------------------------

    // 1a. Buy Property Title Deed Modal
    if (!isAnimatingBoardMove && state.phase == TajerTurnPhase.AWAITING_BUY_DECISION) {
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

    // 5b. Focused Build / Sell / Mortgage / Unmortgage Action Sheet
    activeDockMode?.let { mode ->
        if (activePlayer != null) {
            PropertyActionListDialog(
                mode = mode,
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
    canActNow: Boolean,
    activeIsBot: Boolean,
    onOpenMenu: () -> Unit,
    onOpenGuide: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Top bar: Circular carved wooden Menu / Guide / Exit buttons + Round pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC2E1A0C),
                    border = BorderStroke(1.dp, TajerShahrPalette.BrassGold.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = roundLabelText(state),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.SoftGold,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("tajer_round_label")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    WoodenCircleIconButton(onClick = onOpenMenu, size = 32.dp) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "منو",
                            tint = TajerShahrPalette.SoftGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    WoodenCircleIconButton(onClick = onOpenGuide, size = 32.dp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "راهنما",
                            tint = TajerShahrPalette.SoftGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    WoodenCircleIconButton(onClick = onExit, size = 32.dp) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "خروج",
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Stacked Wooden Player Cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                state.players.forEachIndexed { idx, player ->
                    val isActive = idx == state.activePlayerIndex && state.phase != TajerTurnPhase.MATCH_FINISHED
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

    WoodenPanelCard(
        highlighted = isActive && !player.isBankrupt,
        enabled = !player.isBankrupt,
        cornerRadius = 10.dp,
        modifier = modifier.testTag("tajer_player_chip_${player.playerId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Glossy 3D Pawn Sprite
            Box(
                modifier = Modifier
                    .size(if (compact) 28.dp else 34.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x55FDE68A), Color(0x22000000))
                        )
                    )
                    .border(1.dp, Color(0x55FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                MonopolyPawnSprite(
                    playerIndex = playerIndex,
                    size = if (compact) 24.dp else 30.dp,
                    dimmed = player.isBankrupt
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = cleanName,
                        fontSize = if (compact) 10.5.sp else 12.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isActive) Color(0xFFFEF9C3) else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isBot) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = "ربات",
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                // Cash balance in bold golden Persian digits
                AnimatedContent(
                    targetState = displayedCash,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "wooden_cash"
                ) { cashVal ->
                    Text(
                        text = if (player.isBankrupt) "ورشکسته" else formatDollarFa(cashVal),
                        fontSize = if (compact) 11.5.sp else 14.sp,
                        fontWeight = FontWeight.Black,
                        color = if (player.isBankrupt) Color(0xFFFCA5A5) else TajerShahrPalette.ActiveGlow,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }

                // Status / property count chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!player.isBankrupt) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0x55000000),
                            border = BorderStroke(0.6.dp, Color(0x55FDE68A))
                        ) {
                            Text(
                                text = "${PersianDigits.format(ownedCount)} ملک",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFEF3C7),
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                    if (player.inJail && !player.isBankrupt) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xCC991B1B)
                        ) {
                            Text(
                                text = "زندان",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                }
            }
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
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = modifier.height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockWoodButton(
                label = "معامله",
                icon = Icons.Filled.SwapHoriz,
                enabled = canTrade,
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
                onClick = onMortgageClick,
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight()
                    .testTag("tajer_dock_mortgage_button")
            )
            DockWoodButton(
                label = "از رهن خارج کردن",
                icon = Icons.Filled.LockOpen,
                enabled = canUnmortgage,
                onClick = onUnmortgageClick,
                modifier = Modifier
                    .weight(1.38f)
                    .fillMaxHeight()
                    .testTag("tajer_dock_unmortgage_button")
            )

            if (canEndTurn) {
                Surface(
                    onClick = onEndTurnClick,
                    shape = RoundedCornerShape(9.dp),
                    color = if (hasDoublesRoll) Color(0xFFF59E0B) else Color(0xFF16A34A),
                    border = BorderStroke(1.6.dp, TajerShahrPalette.SoftGold),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .testTag("tajer_end_turn_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (hasDoublesRoll) Color(0xFF1C1005) else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (hasDoublesRoll) "تاس مجدد" else "پایان نوبت",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            color = if (hasDoublesRoll) Color(0xFF1C1005) else Color.White,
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

@Composable
private fun DockWoodButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WoodenPanelCard(
        highlighted = false,
        enabled = enabled,
        cornerRadius = 9.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) TajerShahrPalette.SoftGold else Color(0xFFCBBBA0),
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                fontSize = if (label.length > 10) 7.8.sp else 9.sp,
                fontWeight = FontWeight.Black,
                color = if (enabled) Color.White else Color(0xFFD6C7B2),
                maxLines = 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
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
            WoodenPanelCard(
                highlighted = true,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(0.9f)
                    .padding(12.dp)
                    .testTag("tajer_buy_offer_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = TajerShahrPalette.SoftGold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "موجودی شما: ${formatDollarFa(activePlayer?.cash ?: 0)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE7D8C1)
                            )

                            if (!canActNow || activeIsBot) {
                                Text(
                                    text = "در حال تصمیم‌گیری ${cleanPlayerDisplayName(activePlayer?.displayName.orEmpty())}...",
                                    fontSize = 11.sp,
                                    color = Color.White,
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
                                    shadowElevation = 5.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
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
                                        .testTag("tajer_skip_buy_button")
                                ) {
                                    Text(
                                        text = "رد کردن",
                                        color = Color(0xFFE7D8C1),
                                        fontWeight = FontWeight.Bold,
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

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            WoodenPanelCard(
                highlighted = true,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(0.92f)
                    .padding(12.dp)
                    .testTag("tajer_auction_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TajerTitleDeedCard(tile = tile, compact = true, modifier = Modifier.weight(0.92f))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier.weight(1.15f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_mp_gavel),
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "مزایده زنده: ${tile.nameFa}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TajerShahrPalette.SoftGold
                                )
                            }

                            // Highest bid badge
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x88000000),
                                border = BorderStroke(1.2.dp, TajerShahrPalette.ActiveGlow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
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
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        } else {
                                            Text(
                                                text = "بدون پیشنهاد",
                                                fontSize = 10.5.sp,
                                                color = Color(0xFFD6C7B2)
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatDollarFa(auction.currentBid),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                        color = TajerShahrPalette.ActiveGlow
                                    )
                                }
                            }

                            // Active bidder queue
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                auction.activeBidderIds.forEachIndexed { idx, pid ->
                                    val isTurn = idx == auction.currentBidderIndex
                                    val pIdx = playerIndexById[pid] ?: 0
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isTurn) Color(0x88FACC15) else Color(0x44000000))
                                            .border(if (isTurn) 1.5.dp else 0.5.dp, if (isTurn) Color.White else Color.Transparent, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MonopolyPawnSprite(playerIndex = pIdx, size = 22.dp)
                                    }
                                }
                            }

                            if (!canActNow || actingIsBot) {
                                Text(
                                    text = "نوبت پیشنهاد: ${cleanPlayerDisplayName(bidder?.displayName.orEmpty())}...",
                                    fontSize = 11.sp,
                                    color = Color(0xFFFEF3C7)
                                )
                            } else {
                                Text(
                                    text = "نوبت شما (${formatDollarFa(bidder?.cash ?: 0)})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD6C7B2)
                                )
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
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 7.dp),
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
                                    topColor = Color(0xFF64748B),
                                    bottomLipColor = Color(0xFF334155),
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
            WoodenPanelCard(
                highlighted = true,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.90f)
                    .testTag("tajer_trade_composer_dialog")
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
                            color = TajerShahrPalette.SoftGold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            targets.forEach { t ->
                                val isSel = t.playerId == target.playerId
                                Surface(
                                    onClick = { selectedTargetId = t.playerId },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSel) Color(0xFFD97706) else Color(0x55000000),
                                    border = BorderStroke(1.dp, if (isSel) TajerShahrPalette.SoftGold else Color(0x55D6C7B2))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        MonopolyPawnSprite(playerIndex = playerIndexById[t.playerId] ?: 0, size = 16.dp)
                                        Text(
                                            text = cleanPlayerDisplayName(t.displayName),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isSel) Color(0xFF1F1206) else Color.White
                                        )
                                    }
                                }
                            }
                        }
                        WoodenCircleIconButton(onClick = onDismiss, size = 28.dp) {
                            Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Color.White, modifier = Modifier.size(15.dp))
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
                                .width(104.dp)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = null,
                                tint = TajerShahrPalette.ActiveGlow,
                                modifier = Modifier.size(28.dp)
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
                                topColor = Color(0xFF64748B),
                                bottomLipColor = Color(0xFF334155),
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
        color = Color(0x551F1108),
        border = BorderStroke(1.dp, Color(0x66D6A46F)),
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
                    Text(title, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("موجودی: ${formatDollarFa(cashAvailable)}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TajerShahrPalette.SoftGold)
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
                        color = Color(0xFFD6C7B2),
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
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE7D8C1)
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
                    thumbColor = TajerShahrPalette.ActiveGlow,
                    activeTrackColor = TajerShahrPalette.EmeraldBtnTop,
                    inactiveTrackColor = Color(0x66FFFFFF)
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
            WoodenPanelCard(
                highlighted = true,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(0.92f)
                    .padding(12.dp)
                    .testTag("tajer_trade_banner")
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
                        color = TajerShahrPalette.SoftGold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Offered
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x551F1108),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    MonopolyPawnSprite(playerIndex = playerIndexById[trade.proposerId] ?: 0, size = 20.dp)
                                    Text("پیشنهاد $propName", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                if (trade.offeredCash > 0) {
                                    Text(formatDollarFa(trade.offeredCash), fontSize = 12.sp, fontWeight = FontWeight.Black, color = TajerShahrPalette.ActiveGlow)
                                }
                                trade.offeredTileIds.forEach { tid ->
                                    val t = TajerShahrBoardAndDecks.tileAt(tid)
                                    MiniTradeDeedCard(tile = t, selected = false, isMortgaged = state.properties[tid]?.isMortgaged == true, onClick = {})
                                }
                            }
                        }

                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = TajerShahrPalette.ActiveGlow, modifier = Modifier.size(26.dp))

                        // Requested
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x551F1108),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    MonopolyPawnSprite(playerIndex = playerIndexById[trade.targetPlayerId] ?: 0, size = 20.dp)
                                    Text("درخواست از $targName", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                if (trade.requestedCash > 0) {
                                    Text(formatDollarFa(trade.requestedCash), fontSize = 12.sp, fontWeight = FontWeight.Black, color = TajerShahrPalette.ActiveGlow)
                                }
                                trade.requestedTileIds.forEach { tid ->
                                    val t = TajerShahrBoardAndDecks.tileAt(tid)
                                    MiniTradeDeedCard(tile = t, selected = false, isMortgaged = state.properties[tid]?.isMortgaged == true, onClick = {})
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
                        TextButton(onClick = onCancelTrade) {
                            Text("لغو پیشنهاد", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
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
        color = Color(0xEE2B180B),
        border = BorderStroke(2.dp, TajerShahrPalette.ActiveGlow),
        shadowElevation = 14.dp,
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
                    color = TajerShahrPalette.SoftGold,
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
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.DoubleArrow,
                            contentDescription = null,
                            tint = Color(0xFF4ADE80),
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
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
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
                            painter = painterResource(R.drawable.ic_mp_banknote),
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
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = Color.White.copy(alpha = if (enabled) 1f else 0.55f),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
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
                        WoodenCircleIconButton(onClick = onDismiss, size = 28.dp) {
                            Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("مورد واجد شرایطی وجود ندارد.", fontSize = 12.sp, color = Color(0xFFE7D8C1))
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
                                                            Image(painter = painterResource(R.drawable.ic_mp_hotel), contentDescription = null, modifier = Modifier.size(13.dp))
                                                            Text("هتل", fontSize = 9.5.sp, color = TajerShahrPalette.SoftGold)
                                                        }
                                                        own.level > 0 -> {
                                                            repeat(own.level) {
                                                                Image(painter = painterResource(R.drawable.ic_mp_house), contentDescription = null, modifier = Modifier.size(12.dp))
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
