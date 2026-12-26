package com.example.ui.tajershahr

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.tajershahr.TajerBoardTile
import com.example.game.tajershahr.TajerCard
import com.example.game.tajershahr.TajerPlayerState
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
import com.example.ui.motion.DualDice3D
import com.example.ui.motion.FeltDiceTray
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.Pawn3D
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * صفحه گیم‌پلی غیرقابل اسکرول، ۳D و پرنشاط «مونوپولی» با چیدمان متوازن برای صفحه‌های موبایل.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var showPortfolioSheet by remember { mutableStateOf(false) }

    val activePlayer = state.activePlayer
    val activeIsBot = activePlayer != null && activePlayer.playerId in botPlayerIds

    // صف بدون لغو (FIFO) برای انیمیشن کامل و گام‌به‌گام تاس -> پرش خانه‌به‌خانه -> کارت/پاپ‌آپ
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

    val playerIndexById = remember(state.players) {
        state.players.mapIndexed { idx, p -> p.playerId to idx }.toMap()
    }
    val visualTilePositions = remember {
        mutableStateMapOf<String, Float>().apply {
            state.players.forEach { put(it.playerId, it.position.toFloat()) }
        }
    }
    val visualHopLifts = remember { mutableStateMapOf<String, Float>() }
    var activeHopPlayerId by remember { mutableStateOf<String?>(null) }
    var landingRipple by remember { mutableStateOf<TajerLandingRipple?>(null) }
    var rippleSeq by remember { mutableIntStateOf(0) }

    // کارت شانس/خزانه سه‌بعدی (فقط پس از فرود کامل مهره نمایش داده می‌شود)
    var displayedCard by remember { mutableStateOf<TajerCard?>(null) }
    var isCardFaceUp by remember { mutableStateOf(false) }

    // شمارنده صف حرکت‌های معلق برای قفل کردن پاپ‌آپ‌های خرید/بدهی و نوبت بعدی ربات
    var pendingAnimationCount by remember { mutableIntStateOf(0) }
    val isAnimatingBoardMove = pendingAnimationCount > 0

    // ردیاب آخرین وضعیت‌های صف‌شده (کاملاً جدا از مصرف‌کننده صف تا بازسازی UI انیمیشن را لغو نکند)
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
    var lastEnqueuedCardKey by remember { mutableStateOf(Pair(state.turnNumber, state.lastEvent?.drawnCardId)) }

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

    // مصرف‌کننده پایدار صف انیمیشن‌ها (هرگز توسط recomposition لغو نمی‌شود!)
    LaunchedEffect(animationChannel) {
        val stepAnim = Animatable(0f)

        suspend fun playCardFlip(cardId: String) {
            val card = TajerShahrBoardAndDecks.cardById(cardId) ?: return
            displayedCard = card
            isCardFaceUp = false
            GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, enabled = currentSoundEnabled)
            delay(if (GamePacingConfig.instantForTests) 0L else 140L)
            isCardFaceUp = true
            delay(GamePacingConfig.chanceCardDisplayMs(currentSpeed))
            isCardFaceUp = false
            delay(if (GamePacingConfig.instantForTests) 0L else 280L)
            displayedCard = null
        }

        for (step in animationChannel) {
            try {
                if (!currentAnimationsEnabled || GamePacingConfig.instantForTests) {
                    if (step.rollDice) diceTriggerCount += 1
                    step.moves.forEach { move ->
                        val finalTile = move.legs.lastOrNull()?.toTile
                        if (finalTile != null) {
                            visualTilePositions[move.playerId] = finalTile.toFloat()
                        }
                        visualHopLifts[move.playerId] = 0f
                    }
                    step.cashSnapshot.forEach { (pid, cash) -> displayedCashMap[pid] = cash }
                    if (step.cashDelta != null && step.cashDelta != 0) {
                        deltaPopupPositive = step.cashDelta > 0
                        val absVal = PersianDigits.format(kotlin.math.abs(step.cashDelta))
                        deltaPopupText = if (step.cashDelta > 0) "+$absVal سکه" else "-$absVal سکه"
                        deltaPopupTrigger += 1
                    }
                    continue
                }

                // مرحله ۱: پرتاب و توقف کامل تاس سه‌بعدی (پیش از حرکت مهره!)
                if (step.rollDice) {
                    diceTriggerCount += 1
                    GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL, enabled = currentSoundEnabled)
                    delay(GamePacingConfig.diceRollDurationMs(currentSpeed).toLong() + GamePacingConfig.diceSettleHoldMs())
                }

                // مرحله ۲: پرش سهمی خانه‌به‌خانه بدون هیچ پرش ناگهانی یا تلپورت
                var cardAlreadyFlipped = false
                for (move in step.moves) {
                    activeHopPlayerId = move.playerId
                    for (leg in move.legs) {
                        var curTile = leg.fromTile
                        val perHopMs = GamePacingConfig.pawnHopPerTileMs(currentSpeed)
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

                // مرحله ۳: کارت شانس/خزانه در صورت عدم نمایش در میان مسیر
                if (step.drawnCardId != null && !cardAlreadyFlipped) {
                    playCardFlip(step.drawnCardId)
                }

                // مرحله ۴: نمایش تغییر موجودی، موج سکه و افکت صوتی پس از فرود کامل مهره
                step.cashSnapshot.forEach { (pid, cash) -> displayedCashMap[pid] = cash }
                if (step.cashDelta != null && step.cashDelta != 0) {
                    deltaPopupPositive = step.cashDelta > 0
                    val absVal = PersianDigits.format(kotlin.math.abs(step.cashDelta))
                    deltaPopupText = if (step.cashDelta > 0) "+$absVal سکه" else "-$absVal سکه"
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

    // تولیدکننده سبک (بدون هیچ delay): تغییرات موتور بازی را بدون لغو انیمیشن جاری در صف می‌گذارد
    LaunchedEffect(
        state.turnNumber,
        state.lastDice,
        state.lastEvent?.drawnCardId,
        state.players.map { Triple(it.playerId, it.position, it.cash) }
    ) {
        val currentIds = state.players.map { it.playerId }.toSet()
        // در صورت شروع مجدد بازی (Rematch)، فوراً مهره‌ها را بدون حرکت اضافه به خانه شروع برگردان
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
        if (diceChanged) {
            lastEnqueuedDiceKey = diceKey
        }

        val cardKey = Pair(state.turnNumber, state.lastEvent?.drawnCardId)
        val newCardId = if (state.lastEvent?.drawnCardId != null && cardKey != lastEnqueuedCardKey) {
            lastEnqueuedCardKey = cardKey
            state.lastEvent.drawnCardId
        } else {
            null
        }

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
            val absVal = PersianDigits.format(kotlin.math.abs(cashDelta))
            deltaPopupText = if (cashDelta > 0) "+$absVal سکه" else "-$absVal سکه"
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

    // Victory fanfare SFX
    LaunchedEffect(state.phase, isAnimatingBoardMove) {
        if (state.phase == TajerTurnPhase.MATCH_FINISHED && !isAnimatingBoardMove) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, enabled = soundEnabled)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B1F3A), Color(0xFF103052), Color(0xFF082038))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Compact Header + Event Ticker
            MonopolyHeaderTickerBar(state = state)

            // Optional error feedback
            if (!errorFa.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF7F1D1D),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // 2. Full-Width Square 3D Board + Floating Cash Delta Popup
            Box(modifier = Modifier.fillMaxWidth()) {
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
                    onTileClick = { idx -> inspectedTileIndex = idx }
                )
                if (deltaPopupTrigger > 0) {
                    FloatingDeltaPopup(
                        text = deltaPopupText,
                        trigger = deltaPopupTrigger,
                        positive = deltaPopupPositive,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 48.dp)
                    )
                }
            }

            // 3. Contextual High-Contrast Banner (held back until pawn lands!)
            if (isAnimatingBoardMove && state.phase != TajerTurnPhase.MATCH_FINISHED) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF15385A),
                    border = BorderStroke(1.dp, TajerShahrPalette.AntiqueGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "در حال حرکت مهره روی صفحه...",
                        style = MaterialTheme.typography.bodySmall,
                        color = TajerShahrPalette.SoftGold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    )
                }
            } else {
                when (state.phase) {
                    TajerTurnPhase.AWAITING_BUY_DECISION -> {
                        MonopolyBuyOfferCard(
                            state = state,
                            activePlayer = activePlayer,
                            canActNow = canActNow,
                            activeIsBot = activeIsBot,
                            soundEnabled = soundEnabled,
                            onBuyProperty = onBuyProperty,
                            onSkipBuyProperty = onSkipBuyProperty,
                            onStartAuction = onStartAuction
                        )
                    }
                    TajerTurnPhase.AWAITING_AUCTION -> {
                        MonopolyAuctionBanner(
                            state = state,
                            canActNow = canActNow,
                            soundEnabled = soundEnabled,
                            onPlaceAuctionBid = onPlaceAuctionBid,
                            onPassAuction = onPassAuction
                        )
                    }
                    TajerTurnPhase.AWAITING_TRADE_RESPONSE -> {
                        MonopolyTradeBanner(
                            state = state,
                            canActNow = canActNow,
                            soundEnabled = soundEnabled,
                            onAcceptTrade = onAcceptTrade,
                            onRejectTrade = onRejectTrade,
                            onCancelTrade = onCancelTrade
                        )
                    }
                    TajerTurnPhase.AWAITING_DEBT_RESOLUTION -> {
                        MonopolyDebtCard(
                            state = state,
                            activePlayer = activePlayer,
                            canActNow = canActNow,
                            activeIsBot = activeIsBot,
                            soundEnabled = soundEnabled,
                            onPayDebt = onPayDebt,
                            onOpenPortfolio = { showPortfolioSheet = true },
                            onDeclareBankruptcy = onDeclareBankruptcy
                        )
                    }
                    TajerTurnPhase.MATCH_FINISHED -> {
                        MonopolyMatchFinishedCard(
                            state = state,
                            botPlayerIds = botPlayerIds,
                            onRematch = onRematch,
                            onExit = onExit
                        )
                    }
                    else -> Unit
                }
            }

            // 4. Full-Width Glossy 3D Beveled Action Bar (for Roll & End Turn states, after movement finishes)
            if (!isAnimatingBoardMove && (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN)) {
                MonopolyBeveledActionBar(
                    state = state,
                    activePlayer = activePlayer,
                    canActNow = canActNow,
                    activeIsBot = activeIsBot,
                    soundEnabled = soundEnabled,
                    onRollDice = {
                        onRollDice()
                    },
                    onPayJailFine = onPayJailFine,
                    onUseJailFreeCard = onUseJailFreeCard,
                    onOpenPortfolio = { showPortfolioSheet = true },
                    onEndTurn = onEndTurn
                )
            }

            // 5. Full-Width Balanced 2-Column Player Dashboard + Centered 3D Dice Tray (fills remaining height!)
            if (state.phase != TajerTurnPhase.MATCH_FINISHED) {
                MonopolyPlayerDashboard(
                    state = state,
                    botPlayerIds = botPlayerIds,
                    displayedCashMap = displayedCashMap,
                    diceTrigger = diceTriggerCount,
                    hapticsEnabled = hapticsEnabled,
                    onDiceClick = {
                        if (!isAnimatingBoardMove && state.phase == TajerTurnPhase.AWAITING_ROLL && canActNow && !activeIsBot) {
                            onRollDice()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("tajer_player_strip")
                )
            }
        }

        // Celebratory Confetti Overlay on game win
        ConfettiCannonOverlay(
            active = state.phase == TajerTurnPhase.MATCH_FINISHED,
            modifier = Modifier.fillMaxSize()
        )
    }

    // Tile inspector bottom sheet
    inspectedTileIndex?.let { tileIdx ->
        val tile = TajerShahrBoardAndDecks.tileAt(tileIdx)
        TajerTileInspectorSheet(
            tile = tile,
            state = state,
            canActNow = canActNow,
            onBuildHouse = onBuildHouse,
            onSellHouse = onSellHouse,
            onMortgageProperty = onMortgageProperty,
            onUnmortgageProperty = onUnmortgageProperty,
            onDismiss = { inspectedTileIndex = null }
        )
    }

    // Portfolio manager bottom sheet
    if (showPortfolioSheet && activePlayer != null) {
        TajerPortfolioSheet(
            player = activePlayer,
            state = state,
            canActNow = canActNow,
            onBuildHouse = onBuildHouse,
            onSellHouse = onSellHouse,
            onMortgageProperty = onMortgageProperty,
            onUnmortgageProperty = onUnmortgageProperty,
            onDismiss = { showPortfolioSheet = false }
        )
    }
}

@Composable
private fun MonopolyHeaderTickerBar(state: TajerShahrState) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E2A47),
        border = BorderStroke(1.2.dp, TajerShahrPalette.AntiqueGold.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Brand + Round Pill
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "مونوپولی",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = TajerShahrPalette.SoftGold
                )
                val roundText = if (state.rules.maxRounds > 0) {
                    "دور ${PersianDigits.format(state.roundNumber)} از ${PersianDigits.format(state.rules.maxRounds)}"
                } else {
                    "دور ${PersianDigits.format(state.roundNumber)}"
                }
                Text(
                    text = roundText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFBAE6FD),
                    modifier = Modifier.testTag("tajer_round_label")
                )
            }

            // Vertical divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(TajerShahrPalette.AntiqueGold.copy(alpha = 0.35f))
            )

            // High-contrast event ticker
            Text(
                text = state.lastEvent?.summaryFa ?: "برای شروع مسابقه تاس بریزید!",
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tajer_event_ticker")
            )
        }
    }
}

@Composable
private fun MonopolyBeveledActionBar(
    state: TajerShahrState,
    activePlayer: TajerPlayerState?,
    canActNow: Boolean,
    activeIsBot: Boolean,
    soundEnabled: Boolean,
    onRollDice: () -> Unit,
    onPayJailFine: () -> Unit,
    onUseJailFreeCard: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onEndTurn: () -> Unit
) {
    if (!canActNow || activeIsBot) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF15385A),
            border = BorderStroke(1.dp, TajerShahrPalette.AntiqueGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            TajerWaitingLabel(activePlayer?.displayName, activeIsBot)
        }
        return
    }

    val ownedCount = activePlayer?.let { state.propertiesOwnedBy(it.playerId).size } ?: 0
    val hasDoublesRoll = activePlayer != null && !activePlayer.inJail && state.consecutiveDoubles in 1..2

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (state.phase == TajerTurnPhase.AWAITING_ROLL && activePlayer?.inJail == true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BeveledGameButton(
                    text = "جریمه ۵۰",
                    enabled = activePlayer.cash >= TajerShahrConstants.JAIL_FINE,
                    topColor = Color(0xFFF97316),
                    bottomLipColor = Color(0xFF9A3412),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    onClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        onPayJailFine()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tajer_pay_jail_fine_button")
                )
                if (activePlayer.jailFreeCards > 0) {
                    BeveledGameButton(
                        text = "کارت آزادی",
                        topColor = Color(0xFF3B82F6),
                        bottomLipColor = Color(0xFF1D4ED8),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        onClick = {
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                            onUseJailFreeCard()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tajer_use_jail_card_button")
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left button: Portfolio / Build (always visible if player owns any property)
            if (ownedCount > 0) {
                BeveledGameButton(
                    text = "املاک (${PersianDigits.format(ownedCount)})",
                    icon = Icons.Filled.HomeWork,
                    topColor = Color(0xFF2563EB),
                    bottomLipColor = Color(0xFF1E3A8A),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        onOpenPortfolio()
                    },
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("tajer_open_portfolio_button")
                )
            }

            if (state.phase == TajerTurnPhase.AWAITING_ROLL) {
                BeveledGameButton(
                    text = "تاس بریز",
                    icon = Icons.Filled.Casino,
                    topColor = Color(0xFF22C55E),
                    bottomLipColor = Color(0xFF15803D),
                    onClick = onRollDice,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("tajer_roll_dice_button")
                )
            } else {
                BeveledGameButton(
                    text = if (hasDoublesRoll) "تاس مجدد (جفت)" else "پایان نوبت",
                    icon = if (hasDoublesRoll) Icons.Filled.Casino else Icons.Filled.CheckCircle,
                    topColor = if (hasDoublesRoll) Color(0xFFF59E0B) else Color(0xFF22C55E),
                    bottomLipColor = if (hasDoublesRoll) Color(0xFFB45309) else Color(0xFF15803D),
                    contentColor = if (hasDoublesRoll) Color(0xFF1E293B) else Color.White,
                    onClick = {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        onEndTurn()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("tajer_end_turn_button")
                )
            }
        }
    }
}

@Composable
private fun MonopolyBuyOfferCard(
    state: TajerShahrState,
    activePlayer: TajerPlayerState?,
    canActNow: Boolean,
    activeIsBot: Boolean,
    soundEnabled: Boolean,
    onBuyProperty: () -> Unit,
    onSkipBuyProperty: () -> Unit,
    onStartAuction: () -> Unit = {}
) {
    val tile = state.pendingBuyTileIndex?.let { TajerShahrBoardAndDecks.tileAt(it) } ?: return
    val groupColor = TajerShahrPalette.colorForGroup(tile.colorGroup)
    val canAfford = activePlayer != null && activePlayer.cash >= tile.price
    val baseRent = tile.rentLevels.firstOrNull() ?: 0

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF102C49),
        border = BorderStroke(2.dp, TajerShahrPalette.AntiqueGold),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tajer_buy_offer_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(groupColor)
                            .border(1.5.dp, Color.White, RoundedCornerShape(6.dp))
                    )
                    Column {
                        Text(
                            text = "پیشنهاد خرید: ${tile.nameFa}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = "اجاره پایه: ${PersianDigits.format(baseRent)} • انحصاری: ${PersianDigits.format(baseRent * 2)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD1FAE5),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF59E0B)
                ) {
                    Text(
                        text = "${PersianDigits.format(tile.price)} سکه",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (!canActNow || activeIsBot) {
                TajerWaitingLabel(activePlayer?.displayName, activeIsBot)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BeveledGameButton(
                        text = "رد کردن",
                        icon = Icons.Filled.Close,
                        topColor = Color(0xFF475569),
                        bottomLipColor = Color(0xFF1E293B),
                        onClick = {
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                            onSkipBuyProperty()
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("tajer_skip_buy_button")
                    )
                    BeveledGameButton(
                        text = "مزایده",
                        topColor = Color(0xFFD97706),
                        bottomLipColor = Color(0xFF92400E),
                        onClick = {
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                            onStartAuction()
                        },
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("tajer_start_auction_button")
                    )
                    BeveledGameButton(
                        text = "خرید ملک",
                        icon = Icons.Filled.ShoppingCart,
                        enabled = canAfford,
                        topColor = Color(0xFF22C55E),
                        bottomLipColor = Color(0xFF15803D),
                        onClick = {
                            GameSfxSynthesizer.play(GameSfxCue.COIN_PAY, enabled = soundEnabled)
                            onBuyProperty()
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("tajer_buy_property_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun MonopolyAuctionBanner(
    state: TajerShahrState,
    canActNow: Boolean,
    soundEnabled: Boolean,
    onPlaceAuctionBid: (Int) -> Unit,
    onPassAuction: () -> Unit
) {
    val auction = state.pendingAuction ?: return
    val tile = TajerShahrBoardAndDecks.tileAt(auction.tileIndex)
    val bidder = auction.currentBidderId?.let { state.playerById(it) }
    val nextMinBid = if (auction.currentBid == 0) 20 else auction.currentBid + 20
    val canBid = canActNow && bidder != null && bidder.cash >= nextMinBid

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1E293B),
        border = BorderStroke(2.dp, TajerShahrPalette.AntiqueGold),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tajer_auction_banner")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "مزایده «${tile.nameFa}» • بیشترین پیشنهاد: ${PersianDigits.format(auction.currentBid)} سکه",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                color = TajerShahrPalette.SoftGold
            )
            Text(
                text = "نوبت پیشنهاد: ${bidder?.displayName?.let(::cleanPlayerDisplayName).orEmpty()}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
            if (canActNow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BeveledGameButton(
                        text = "انصراف",
                        topColor = Color(0xFF475569),
                        bottomLipColor = Color(0xFF1E293B),
                        onClick = {
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                            onPassAuction()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tajer_auction_pass_button")
                    )
                    BeveledGameButton(
                        text = "پیشنهاد ${PersianDigits.format(nextMinBid)}",
                        enabled = canBid,
                        topColor = Color(0xFF22C55E),
                        bottomLipColor = Color(0xFF15803D),
                        onClick = {
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                            onPlaceAuctionBid(nextMinBid)
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("tajer_auction_bid_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun MonopolyTradeBanner(
    state: TajerShahrState,
    canActNow: Boolean,
    soundEnabled: Boolean,
    onAcceptTrade: () -> Unit,
    onRejectTrade: () -> Unit,
    onCancelTrade: () -> Unit
) {
    val trade = state.pendingTrade ?: return
    val proposerName = state.playerById(trade.proposerId)?.displayName?.let(::cleanPlayerDisplayName).orEmpty()
    val targetName = state.playerById(trade.targetPlayerId)?.displayName?.let(::cleanPlayerDisplayName).orEmpty()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF172554),
        border = BorderStroke(2.dp, Color(0xFF60A5FA)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tajer_trade_banner")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "پیشنهاد معامله از $proposerName به $targetName",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            if (canActNow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BeveledGameButton(
                        text = "رد معامله",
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
                        text = "قبول معامله",
                        topColor = Color(0xFF22C55E),
                        bottomLipColor = Color(0xFF15803D),
                        onClick = {
                            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN, enabled = soundEnabled)
                            onAcceptTrade()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tajer_trade_accept_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun MonopolyDebtCard(
    state: TajerShahrState,
    activePlayer: TajerPlayerState?,
    canActNow: Boolean,
    activeIsBot: Boolean,
    soundEnabled: Boolean,
    onPayDebt: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onDeclareBankruptcy: () -> Unit
) {
    val debt = state.pendingDebt ?: return
    val creditorName = debt.creditorId?.let { state.playerById(it)?.displayName }?.let(::cleanPlayerDisplayName) ?: "بانک"
    val canPay = activePlayer != null && activePlayer.cash >= debt.amount

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF450A0A),
        border = BorderStroke(2.dp, Color(0xFFF87171)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tajer_debt_banner")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = Color(0xFFFCA5A5),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "بدهی ${PersianDigits.format(debt.amount)} سکه به $creditorName (${debt.reasonFa})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    maxLines = 2
                )
            }

            if (!canActNow || activeIsBot) {
                TajerWaitingLabel(activePlayer?.displayName, activeIsBot)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BeveledGameButton(
                        text = "پرداخت بدهی",
                        enabled = canPay,
                        topColor = Color(0xFF22C55E),
                        bottomLipColor = Color(0xFF15803D),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        onClick = {
                            GameSfxSynthesizer.play(GameSfxCue.COIN_PAY, enabled = soundEnabled)
                            onPayDebt()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tajer_pay_debt_button")
                    )
                    BeveledGameButton(
                        text = "رهن / فروش",
                        topColor = Color(0xFFF59E0B),
                        bottomLipColor = Color(0xFFB45309),
                        contentColor = Color(0xFF0F172A),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        onClick = {
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                            onOpenPortfolio()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tajer_debt_manage_button")
                    )
                }
                TextButton(
                    onClick = onDeclareBankruptcy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 36.dp)
                        .testTag("tajer_declare_bankruptcy_button")
                ) {
                    Text(
                        text = "اعلام ورشکستگی",
                        color = Color(0xFFFCA5A5),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MonopolyPlayerDashboard(
    state: TajerShahrState,
    botPlayerIds: Set<String>,
    displayedCashMap: Map<String, Int>,
    diceTrigger: Int,
    hapticsEnabled: Boolean,
    onDiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val players = state.players
    val leftPlayers = players.filterIndexed { i, _ -> i % 2 == 0 }
    val rightPlayers = players.filterIndexed { i, _ -> i % 2 == 1 }
    val dice = state.lastDice ?: Pair(1, 1)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0D253E),
        border = BorderStroke(1.2.dp, TajerShahrPalette.AntiqueGold.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left column of player cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
            ) {
                leftPlayers.forEach { player ->
                    val idx = players.indexOf(player)
                    MonopolyPlayerCard(
                        player = player,
                        playerIndex = idx,
                        displayedCash = displayedCashMap[player.playerId] ?: player.cash,
                        isActive = idx == state.activePlayerIndex && state.phase != TajerTurnPhase.MATCH_FINISHED,
                        isBot = player.playerId in botPlayerIds,
                        netWorth = state.netWorthOf(player.playerId),
                        ownedCount = state.propertiesOwnedBy(player.playerId).size
                    )
                }
            }

            // Centered Tactile Felt 3D Dice Tray
            FeltDiceTray(
                feltCenterColor = Color(0xFF1A5E3A),
                feltEdgeColor = Color(0xFF0A2A1C),
                accentGoldColor = TajerShahrPalette.SoftGold,
                modifier = Modifier.testTag("tajer_dice_row")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DualDice3D(
                        dieOne = dice.first,
                        dieTwo = dice.second,
                        dieSize = 38.dp,
                        spacing = 6.dp,
                        rollTrigger = diceTrigger,
                        hapticsEnabled = hapticsEnabled,
                        onClick = onDiceClick
                    )
                    Text(
                        text = if (state.lastDice != null) {
                            "جمع: ${PersianDigits.format(dice.first + dice.second)}"
                        } else {
                            "تاس"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.SoftGold
                    )
                }
            }

            // Right column of player cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
            ) {
                rightPlayers.forEach { player ->
                    val idx = players.indexOf(player)
                    MonopolyPlayerCard(
                        player = player,
                        playerIndex = idx,
                        displayedCash = displayedCashMap[player.playerId] ?: player.cash,
                        isActive = idx == state.activePlayerIndex && state.phase != TajerTurnPhase.MATCH_FINISHED,
                        isBot = player.playerId in botPlayerIds,
                        netWorth = state.netWorthOf(player.playerId),
                        ownedCount = state.propertiesOwnedBy(player.playerId).size
                    )
                }
            }
        }
    }
}

@Composable
private fun MonopolyPlayerCard(
    player: TajerPlayerState,
    playerIndex: Int,
    displayedCash: Int,
    isActive: Boolean,
    isBot: Boolean,
    netWorth: Int,
    ownedCount: Int
) {
    val pawnColor = TajerShahrPalette.pawnColorForIndex(playerIndex)
    val cleanName = remember(player.displayName) { cleanPlayerDisplayName(player.displayName) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            player.isBankrupt -> Color(0xFF1E293B).copy(alpha = 0.6f)
            isActive -> Color(0xFF14532D)
            else -> Color(0xFF173A5E)
        },
        border = BorderStroke(
            width = if (isActive) 2.2.dp else 1.dp,
            color = if (isActive) TajerShahrPalette.SoftGold else pawnColor.copy(alpha = 0.65f)
        ),
        shadowElevation = if (isActive) 5.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tajer_player_chip_${player.playerId}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Pawn3D(
                    color = if (player.isBankrupt) Color.Gray else pawnColor,
                    size = 18.dp,
                    highlightBorder = isActive
                )
                Text(
                    text = cleanName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isBot) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF334155)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = "ربات",
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier
                                .padding(2.dp)
                                .size(11.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Payments,
                        contentDescription = null,
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.size(12.dp)
                    )
                    AnimatedContent(
                        targetState = displayedCash,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "player_cash_anim"
                    ) { cashVal ->
                        Text(
                            text = PersianDigits.format(cashVal),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TajerShahrPalette.SoftGold
                        )
                    }
                }

                Text(
                    text = when {
                        player.isBankrupt -> "ورشکسته"
                        player.inJail -> "زندان"
                        else -> "کل ${PersianDigits.format(netWorth)}"
                    },
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        player.isBankrupt || player.inJail -> Color(0xFFFCA5A5)
                        else -> Color(0xFFCBD5E1)
                    },
                    maxLines = 1
                )
            }
            if (ownedCount > 0 && !player.isBankrupt) {
                Text(
                    text = "${PersianDigits.format(ownedCount)} ملک",
                    fontSize = 8.sp,
                    color = Color(0xFFBAE6FD),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MonopolyMatchFinishedCard(
    state: TajerShahrState,
    botPlayerIds: Set<String>,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0E2A47),
        border = BorderStroke(2.dp, TajerShahrPalette.AntiqueGold),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tajer_finished_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "پایان مسابقه مونوپولی",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = TajerShahrPalette.SoftGold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            state.standings.forEach { st ->
                val isBot = st.playerId in botPlayerIds
                val cleanName = cleanPlayerDisplayName(st.displayName)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (st.rank == 1) Color(0xFF14532D) else Color(0xFF173A5E),
                    border = BorderStroke(1.dp, if (st.rank == 1) TajerShahrPalette.SoftGold else Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tajer_standing_${st.playerId}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${PersianDigits.format(st.rank)}. $cleanName" + if (isBot) " (ربات)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = if (st.isBankrupt) {
                                "ورشکسته"
                            } else {
                                "کل: ${PersianDigits.format(st.netWorth)} • ${PersianDigits.format(st.propertiesCount)} ملک"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (st.isBankrupt) Color(0xFFFCA5A5) else TajerShahrPalette.SoftGold
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BeveledGameButton(
                    text = "بازگشت",
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    topColor = Color(0xFF475569),
                    bottomLipColor = Color(0xFF1E293B),
                    onClick = onExit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tajer_exit_button")
                )
                BeveledGameButton(
                    text = "بازی مجدد",
                    icon = Icons.Filled.Replay,
                    topColor = Color(0xFF22C55E),
                    bottomLipColor = Color(0xFF15803D),
                    onClick = onRematch,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tajer_rematch_button")
                )
            }
        }
    }
}

@Composable
private fun TajerWaitingLabel(displayName: String?, isBot: Boolean) {
    val cleanName = cleanPlayerDisplayName(displayName.orEmpty())
    val msg = if (isBot) {
        "در حال تصمیم‌گیری ربات ($cleanName)..."
    } else {
        "نوبت $cleanName است؛ لطفاً صبر کنید."
    }
    Text(
        text = msg,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFFE2E8F0),
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TajerTileInspectorSheet(
    tile: TajerBoardTile,
    state: TajerShahrState,
    canActNow: Boolean,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgageProperty: (Int) -> Unit,
    onUnmortgageProperty: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ownership = state.properties[tile.index]
    val ownerName = ownership?.let { state.playerById(it.ownerId)?.displayName }?.let(::cleanPlayerDisplayName)
    val active = state.activePlayer

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("tajer_tile_inspector_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tile.isOwnable) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(TajerShahrPalette.colorForGroup(tile.colorGroup))
                    )
                }
                Text(
                    text = tile.nameFa,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (tile.isOwnable) {
                val curRent = ownership?.let { TajerShahrStateMachine.calculateRent(state, tile, it) }
                    ?: tile.rentLevels.firstOrNull()
                    ?: 0
                Text(
                    text = "قیمت خرید: ${PersianDigits.format(tile.price)} سکه • هزینه ساخت خانه: ${PersianDigits.format(tile.houseCost)} سکه",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "ارزش رهن: ${PersianDigits.format(tile.mortgageValue)} • هزینه فک رهن: ${PersianDigits.format(tile.unmortgageCost)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "مالک: ${ownerName ?: "آزاد"} • اجاره فعلی: ${PersianDigits.format(curRent)} سکه",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (ownership != null) {
                    val lvlText = when {
                        ownership.isMortgaged -> "در رهن"
                        ownership.level == TajerShahrConstants.MAX_BUILDING_LEVEL -> "هتل / کاروانسرا (سطح ۵)"
                        else -> "${PersianDigits.format(ownership.level)} خانه"
                    }
                    Text(text = "وضعیت ساختمان: $lvlText", style = MaterialTheme.typography.bodySmall)
                }
                if (canActNow && active != null && ownership != null && ownership.ownerId == active.playerId) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val group = tile.colorGroup
                        val canBuild = group != null &&
                            (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN) &&
                            state.ownsFullGroup(active.playerId, group) &&
                            !state.groupHasMortgage(group) &&
                            ownership.level < TajerShahrConstants.MAX_BUILDING_LEVEL &&
                            ownership.level <= state.groupMinLevel(group) &&
                            active.cash >= tile.houseCost
                        val canSell = group != null &&
                            (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION) &&
                            ownership.level > 0 &&
                            ownership.level >= state.groupMaxLevel(group)
                        val canMortgage = tile.isOwnable &&
                            (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION) &&
                            !ownership.isMortgaged &&
                            (group == null || state.groupMaxLevel(group) == 0)
                        val canUnmortgage =
                            (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN) &&
                                ownership.isMortgaged &&
                                active.cash >= tile.unmortgageCost

                        Button(
                            onClick = { onBuildHouse(tile.index) },
                            enabled = canBuild,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("ساخت") }
                        OutlinedButton(
                            onClick = { onSellHouse(tile.index) },
                            enabled = canSell,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("فروش خانه") }
                        OutlinedButton(
                            onClick = { onMortgageProperty(tile.index) },
                            enabled = canMortgage,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("رهن ملک") }
                        OutlinedButton(
                            onClick = { onUnmortgageProperty(tile.index) },
                            enabled = canUnmortgage,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("فک رهن") }
                    }
                }
            } else {
                val info = when (tile.type) {
                    TajerTileType.START -> "با عبور یا فرود روی میدان آزادی ${PersianDigits.format(state.rules.goSalary)} سکه پاداش می‌گیرید."
                    TajerTileType.JAIL -> "ملاقات آزاد است؛ زندانیان با جفت، جریمه ۵۰ سکه‌ای یا کارت آزادی خارج می‌شوند."
                    TajerTileType.FREE_PARKING -> "توقفگاه رایگان بدون هزینه و جریمه."
                    TajerTileType.GO_TO_JAIL -> "مستقیم به خانه زندان منتقل می‌شوید."
                    TajerTileType.CHANCE -> "یک کارت تصادفی شانس می‌کشید."
                    TajerTileType.TREASURY -> "یک کارت تصادفی خزانه بازار می‌کشید."
                    TajerTileType.TAX -> "مبلغ ${PersianDigits.format(tile.taxAmount)} سکه مالیات به بانک می‌پردازید."
                    TajerTileType.STATION -> "ایستگاه راه‌آهن؛ اجاره بر اساس تعداد ایستگاه‌های مالک: ۲۵ / ۵۰ / ۱۰۰ / ۲۰۰ سکه."
                    TajerTileType.UTILITY -> "شرکت خدماتی؛ اجاره برابر ۴ برابر (یا ۱۰ برابر با مالکیت هر دو شرکت) جمع تاس است."
                    TajerTileType.PROPERTY -> ""
                }
                Text(text = info, style = MaterialTheme.typography.bodyMedium)
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp)
            ) {
                Text("بستن")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TajerPortfolioSheet(
    player: TajerPlayerState,
    state: TajerShahrState,
    canActNow: Boolean,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgageProperty: (Int) -> Unit,
    onUnmortgageProperty: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val owned = state.propertiesOwnedBy(player.playerId)
    val cleanName = cleanPlayerDisplayName(player.displayName)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("tajer_portfolio_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "مدیریت املاک $cleanName (نقد: ${PersianDigits.format(player.cash)} سکه)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (owned.isEmpty()) {
                Text(
                    text = "هنوز ملکی خریداری نکرده‌اید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                owned.forEach { (tile, own) ->
                    val group = tile.colorGroup
                    val canBuild = canActNow && group != null &&
                        (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN) &&
                        state.ownsFullGroup(player.playerId, group) &&
                        !state.groupHasMortgage(group) &&
                        own.level < TajerShahrConstants.MAX_BUILDING_LEVEL &&
                        own.level <= state.groupMinLevel(group) &&
                        player.cash >= tile.houseCost
                    val canSell = canActNow && group != null &&
                        (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION) &&
                        own.level > 0 &&
                        own.level >= state.groupMaxLevel(group)
                    val canMortgage = canActNow && tile.isOwnable &&
                        (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION) &&
                        !own.isMortgaged &&
                        (group == null || state.groupMaxLevel(group) == 0)
                    val canUnmortgage = canActNow &&
                        (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN) &&
                        own.isMortgaged &&
                        player.cash >= tile.unmortgageCost

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, TajerShahrPalette.colorForGroup(group).copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tajer_portfolio_item_${tile.index}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(TajerShahrPalette.colorForGroup(group))
                                    )
                                    Text(
                                        text = tile.nameFa,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (own.isMortgaged) {
                                        "رهن (${PersianDigits.format(tile.unmortgageCost)})"
                                    } else {
                                        "سطح ${PersianDigits.format(own.level)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (own.isMortgaged) TajerShahrPalette.DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = { onBuildHouse(tile.index) },
                                    enabled = canBuild,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("tajer_build_btn_${tile.index}")
                                ) {
                                    Text("ساخت (${PersianDigits.format(tile.houseCost)})", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onSellHouse(tile.index) },
                                    enabled = canSell,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("tajer_sell_btn_${tile.index}")
                                ) {
                                    Text("فروش (+${PersianDigits.format(tile.houseSellValue)})", style = MaterialTheme.typography.labelSmall)
                                }
                                if (own.isMortgaged) {
                                    OutlinedButton(
                                        onClick = { onUnmortgageProperty(tile.index) },
                                        enabled = canUnmortgage,
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("tajer_unmortgage_btn_${tile.index}")
                                    ) {
                                        Text("فک رهن", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onMortgageProperty(tile.index) },
                                        enabled = canMortgage,
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("tajer_mortgage_btn_${tile.index}")
                                    ) {
                                        Text("رهن (+${PersianDigits.format(tile.mortgageValue)})", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp)
            ) {
                Text("بستن")
            }
        }
    }
}
