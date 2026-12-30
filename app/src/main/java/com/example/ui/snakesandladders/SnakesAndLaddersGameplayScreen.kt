package com.example.ui.snakesandladders

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.snakesandladders.SnakesAndLaddersPlayerState
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.game.snakesandladders.SnakesAndLaddersTurnEvent
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.theme.SaffronGold
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * صفحه گیم‌پلی تمام‌صفحه «مار و پله» نسخه میز چوبی اصیل ایرانی — کاملاً RTL،
 * سازگار با حالت افقی (Landscape) بدون اسکرول و صفحه‌های کوچک `320×470dp` بدون بریدگی،
 * با انیمیشن سه‌مرحله‌ای تاس/پرش/پله-مار، لرزش‌های لمسی تفکیک‌شده و پنجره پایان مسابقه فشرده.
 */
@Composable
fun SnakesAndLaddersGameplayScreen(
    state: SnakesAndLaddersState,
    localPlayerId: PlayerId,
    isSharedDevice: Boolean,
    onRollDice: () -> Unit,
    onChooseSwapTarget: (targetPlayerId: String?) -> Unit,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    botPlayerIds: Set<PlayerId> = emptySet(),
    errorFa: String? = null,
    onAnimationBusyChanged: (Boolean) -> Unit = {}
) {
    val activePlayer = state.activePlayer
    val canActNow = activePlayer != null &&
        (isSharedDevice || activePlayer.playerId == localPlayerId) &&
        activePlayer.playerId !in botPlayerIds
    val isAwaitingRoll = state.phase == SnakesAndLaddersPhase.AWAITING_ROLL
    val isAwaitingSwap = state.phase == SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE
    val isFinished = state.phase == SnakesAndLaddersPhase.MATCH_FINISHED
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current
    val haptics = rememberTabletopHaptics()

    val currentSpeed by rememberUpdatedState(animationSpeed)
    val currentAnimationsEnabled by rememberUpdatedState(animationsEnabled)
    val currentBusyCallback by rememberUpdatedState(onAnimationBusyChanged)
    val currentPlayers by rememberUpdatedState(state.players)

    // صف بدون لغو برای انیمیشن ۳ مرحله‌ای: تاس سه‌بعدی -> پرش خانه‌به‌خانه -> پله/مار/سپر
    data class QueuedSnakesTurn(
        val event: SnakesAndLaddersTurnEvent,
        val waitDiceRoll: Boolean,
        val actorColor: Color
    )

    val visualOverrides = remember { mutableStateMapOf<PlayerId, SnakesPawnVisualState>() }
    var landingRipple by remember { mutableStateOf<SnakesBoardRipple?>(null) }
    var activeBurst by remember { mutableStateOf<SnakesBoardBurst?>(null) }
    var effectSeq by remember { mutableIntStateOf(0) }
    var popupText by remember { mutableStateOf("") }
    var popupPositive by remember { mutableStateOf(true) }
    var popupTrigger by remember { mutableIntStateOf(0) }
    var diceTriggerCounter by remember { mutableIntStateOf(0) }
    var pendingAnimCount by remember { mutableIntStateOf(0) }
    val isAnimatingBoardMove = pendingAnimCount > 0
    val boardShakeX = remember { Animatable(0f) }
    val shakeAmpPx = with(LocalDensity.current) { 4.dp.toPx() }
    var ceremonyBanner by remember { mutableStateOf<Triple<String, Int, Color>?>(null) }

    var lastEnqueuedEventKey by remember {
        mutableStateOf(Triple(state.rngStep, state.eventHistory.size, state.lastEvent?.summaryFa))
    }
    var lastEnqueuedDiceStep by remember { mutableIntStateOf(state.rngStep) }
    val animChannel = remember { Channel<QueuedSnakesTurn>(Channel.UNLIMITED) }

    LaunchedEffect(animChannel) {
        val anim = Animatable(0f)
        for (item in animChannel) {
            try {
                val evt = item.event
                if (!currentAnimationsEnabled || GamePacingConfig.instantForTests) {
                    if (item.waitDiceRoll) diceTriggerCounter += 1
                    visualOverrides.clear()
                    continue
                }

                // نگه داشتن مهره در موقعیت شروع تا چرخش تاس تمام شود
                val startNorm = snakesTileCenterNormWithStartOffset(evt.fromPosition)
                visualOverrides[evt.actorId] = SnakesPawnVisualState(startNorm.xNorm, startNorm.yNorm)

                // مرحله ۱: چرخش سه‌بعدی تاس + مکث کوتاه روی عدد نهایی
                if (item.waitDiceRoll) {
                    diceTriggerCounter += 1
                    GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL)
                    delay(GamePacingConfig.diceRollDurationMs(currentSpeed).toLong() + GamePacingConfig.diceSettleHoldMs())
                }

                // حالت جابه‌جایی تاکتیکی بین دو بازیکن
                val swapTargetId = evt.swappedWithPlayerId?.let { PlayerId(it) }
                if (swapTargetId != null) {
                    val fromNormA = snakesTileCenterNormWithStartOffset(evt.fromPosition)
                    val fromNormB = snakesTileCenterNormWithStartOffset(evt.finalPosition)
                    anim.snapTo(0f)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = GamePacingConfig.captureArcMs(currentSpeed), easing = FastOutSlowInEasing)
                    ) {
                        val t = value
                        val lift = sin(PI * t).toFloat() * 0.08f
                        visualOverrides[evt.actorId] = SnakesPawnVisualState(
                            xNorm = fromNormA.xNorm + (fromNormB.xNorm - fromNormA.xNorm) * t,
                            yNorm = fromNormA.yNorm + (fromNormB.yNorm - fromNormA.yNorm) * t,
                            liftNorm = lift
                        )
                        visualOverrides[swapTargetId] = SnakesPawnVisualState(
                            xNorm = fromNormB.xNorm + (fromNormA.xNorm - fromNormB.xNorm) * t,
                            yNorm = fromNormB.yNorm + (fromNormA.yNorm - fromNormB.yNorm) * t,
                            liftNorm = lift * 0.8f
                        )
                    }
                    haptics.accentPulse()
                    visualOverrides.remove(evt.actorId)
                    visualOverrides.remove(swapTargetId)
                    continue
                }

                // مرحله ۲: پرش خانه‌به‌خانه (شامل رفت به ۱۰۰ و برگشت در حالت Bounce Back)
                val hopSteps = buildList {
                    if (evt.skippedFrozenTurn || evt.tripleSixForfeited) {
                        // بدون حرکت
                    } else if (evt.bouncedBack) {
                        for (t in (evt.fromPosition + 1)..SnakesAndLaddersConstants.BOARD_SIZE) add(t)
                        for (t in (SnakesAndLaddersConstants.BOARD_SIZE - 1) downTo evt.landedPosition) add(t)
                    } else if (evt.landedPosition > evt.fromPosition) {
                        for (t in (evt.fromPosition + 1)..evt.landedPosition) add(t)
                    }
                }

                var curNorm = startNorm
                val perTileMs = GamePacingConfig.pawnHopPerTileMs(currentSpeed)
                if (hopSteps.isEmpty() && !evt.skippedFrozenTurn && !evt.tripleSixForfeited && evt.fromPosition > 0) {
                    // توقف برای عدد دقیق (EXACT_STAY): لرزش کوتاه در جا
                    anim.snapTo(0f)
                    anim.animateTo(1f, tween(durationMillis = if (GamePacingConfig.instantForTests) 0 else 280)) {
                        val shake = sin(value * 4f * PI).toFloat() * 0.014f
                        visualOverrides[evt.actorId] = SnakesPawnVisualState(
                            xNorm = curNorm.xNorm,
                            yNorm = curNorm.yNorm,
                            shakeOffsetXNorm = shake
                        )
                    }
                } else {
                    hopSteps.forEachIndexed { stepIdx, nextTile ->
                        val nextNorm = snakesTileCenterNormWithStartOffset(nextTile)
                        anim.snapTo(0f)
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = perTileMs, easing = LinearEasing)
                        ) {
                            val t = value
                            visualOverrides[evt.actorId] = SnakesPawnVisualState(
                                xNorm = curNorm.xNorm + (nextNorm.xNorm - curNorm.xNorm) * t,
                                yNorm = curNorm.yNorm + (nextNorm.yNorm - curNorm.yNorm) * t,
                                liftNorm = sin(PI * t).toFloat() * 0.056f,
                                scaleMultiplier = 1f + sin(PI * t).toFloat() * 0.08f
                            )
                        }
                        effectSeq += 1
                        landingRipple = SnakesBoardRipple(nextNorm.xNorm, nextNorm.yNorm, item.actorColor, effectSeq)
                        GameSfxSynthesizer.play(GameSfxCue.PAWN_HOP)
                        haptics.lightTap()
                        curNorm = nextNorm
                        if (evt.bouncedBack && nextTile == SnakesAndLaddersConstants.BOARD_SIZE && stepIdx < hopSteps.lastIndex) {
                            delay(if (GamePacingConfig.instantForTests) 0L else 180L)
                        }
                    }
                }

                // مرحله ۳: صعود از پله، سر خوردن روی مار، یا دفاع سپر
                val ladder = evt.climbedLadder
                val snake = evt.bittenBySnake
                if (ladder != null) {
                    val baseNorm = snakesTileCenterNormWithStartOffset(ladder.first)
                    val topNorm = snakesTileCenterNormWithStartOffset(ladder.second)
                    effectSeq += 1
                    activeBurst = SnakesBoardBurst(baseNorm.xNorm, baseNorm.yNorm, ImpactBurstStyle.STARBURST, effectSeq)
                    popupPositive = true
                    popupText = "پله!"
                    popupTrigger += 1
                    ceremonyBanner = Triple("صعود از نردبان!", R.drawable.ic_sal_ladder_emblem, SnakesPalette.EmeraldClimb)
                    GameSfxSynthesizer.play(GameSfxCue.LADDER_CLIMB)
                    haptics.accentPulse()
                    delay(GamePacingConfig.boardSpecialCuePauseMs())

                    val climbMs = GamePacingConfig.ladderClimbMs(currentSpeed)
                    val rungSteps = 6f
                    anim.snapTo(0f)
                    anim.animateTo(1f, tween(durationMillis = climbMs, easing = FastOutSlowInEasing)) {
                        val t = value
                        val stepBob = abs(sin(t * rungSteps * PI)).toFloat() * 0.014f
                        visualOverrides[evt.actorId] = SnakesPawnVisualState(
                            xNorm = baseNorm.xNorm + (topNorm.xNorm - baseNorm.xNorm) * t,
                            yNorm = baseNorm.yNorm + (topNorm.yNorm - baseNorm.yNorm) * t,
                            liftNorm = 0.018f + stepBob,
                            scaleMultiplier = 1.06f
                        )
                    }
                    effectSeq += 1
                    landingRipple = SnakesBoardRipple(topNorm.xNorm, topNorm.yNorm, Color(0xFFFACC15), effectSeq)
                } else if (snake != null) {
                    val headNorm = snakesTileCenterNormWithStartOffset(snake.first)
                    val tailNorm = snakesTileCenterNormWithStartOffset(snake.second)
                    effectSeq += 1
                    activeBurst = SnakesBoardBurst(headNorm.xNorm, headNorm.yNorm, ImpactBurstStyle.EXPLOSION, effectSeq)
                    popupPositive = false
                    popupText = "مار!"
                    popupTrigger += 1
                    ceremonyBanner = Triple("نیش مار!", R.drawable.ic_sal_snake_emblem, SnakesPalette.CrimsonBite)
                    GameSfxSynthesizer.play(GameSfxCue.SNAKE_SLIDE)
                    haptics.accentPulse()

                    val pauseMs = GamePacingConfig.boardSpecialCuePauseMs().toInt()
                    if (pauseMs > 0) {
                        val shakeDur = (pauseMs / 5).coerceIn(32, 65)
                        val shakeOffsets = listOf(-shakeAmpPx, shakeAmpPx, -shakeAmpPx * 0.6f, shakeAmpPx * 0.6f, 0f)
                        shakeOffsets.forEach { target ->
                            boardShakeX.animateTo(target, tween(durationMillis = shakeDur, easing = LinearEasing))
                        }
                        anim.snapTo(0f)
                        anim.animateTo(1f, tween(durationMillis = pauseMs, easing = LinearEasing)) {
                            val shake = sin(value * 6f * PI).toFloat() * 0.018f
                            visualOverrides[evt.actorId] = SnakesPawnVisualState(
                                xNorm = headNorm.xNorm,
                                yNorm = headNorm.yNorm,
                                liftNorm = 0.016f,
                                shakeOffsetXNorm = shake
                            )
                        }
                    }

                    val curveNorm = snakeCubicCurveFor(snake.first, snake.second, side = 1f)
                    val slideMs = GamePacingConfig.snakeSlideMs(currentSpeed)
                    anim.snapTo(0f)
                    anim.animateTo(1f, tween(durationMillis = slideMs, easing = FastOutSlowInEasing)) {
                        val t = value
                        val pos = evalCubicBezier(curveNorm, t)
                        val wiggle = sin(t * 5f * PI).toFloat() * 0.008f * (1f - t)
                        visualOverrides[evt.actorId] = SnakesPawnVisualState(
                            xNorm = pos.x + wiggle,
                            yNorm = pos.y,
                            liftNorm = 0.012f,
                            scaleMultiplier = 0.96f
                        )
                    }
                    effectSeq += 1
                    landingRipple = SnakesBoardRipple(tailNorm.xNorm, tailNorm.yNorm, Color(0xFFEF4444), effectSeq)
                } else if (evt.blockedByShield) {
                    val shieldNorm = snakesTileCenterNormWithStartOffset(evt.landedPosition)
                    effectSeq += 1
                    activeBurst = SnakesBoardBurst(shieldNorm.xNorm, shieldNorm.yNorm, ImpactBurstStyle.WATER_SPLASH, effectSeq)
                    popupPositive = true
                    popupText = "سپر!"
                    popupTrigger += 1
                    ceremonyBanner = Triple("سپر دفاعی!", R.drawable.ic_sal_shield_charm, SnakesPalette.SkyShield)
                    GameSfxSynthesizer.play(GameSfxCue.WATER_SPLASH)
                    haptics.accentPulse()
                    delay(GamePacingConfig.boardSpecialCuePauseMs())
                }

                if (ceremonyBanner != null) {
                    delay(if (GamePacingConfig.instantForTests) 0L else 420L)
                    ceremonyBanner = null
                }
                visualOverrides.remove(evt.actorId)
            } finally {
                boardShakeX.snapTo(0f)
                ceremonyBanner = null
                visualOverrides.clear()
                pendingAnimCount = (pendingAnimCount - 1).coerceAtLeast(0)
                if (pendingAnimCount == 0) {
                    currentBusyCallback(false)
                }
            }
        }
    }

    // تولیدکننده سبک (بدون delay) — در صورت شروع مجدد بازی فوراً همگام می‌شود
    LaunchedEffect(state.rngStep, state.eventHistory.size, state.lastEvent?.summaryFa) {
        if (state.turnNumber <= 1 && state.lastEvent == null && state.lastDiceValue == null) {
            visualOverrides.clear()
            lastEnqueuedEventKey = Triple(state.rngStep, state.eventHistory.size, null)
            lastEnqueuedDiceStep = state.rngStep
            return@LaunchedEffect
        }
        val key = Triple(state.rngStep, state.eventHistory.size, state.lastEvent?.summaryFa)
        val evt = state.lastEvent
        val diceChanged = state.rngStep > lastEnqueuedDiceStep
        if (evt != null && key != lastEnqueuedEventKey) {
            lastEnqueuedEventKey = key
            lastEnqueuedDiceStep = state.rngStep
            val actorColor = currentPlayers.firstOrNull { it.playerId == evt.actorId }?.let { snakesPlayerColor(it.colorIndex) }
                ?: Color(0xFFFACC15)
            pendingAnimCount += 1
            currentBusyCallback(true)
            animChannel.trySend(
                QueuedSnakesTurn(
                    event = evt,
                    waitDiceRoll = diceChanged && !evt.skippedFrozenTurn && evt.swappedWithPlayerId == null,
                    actorColor = actorColor
                )
            )
        }
    }

    LaunchedEffect(isFinished, isAnimatingBoardMove) {
        if (isFinished && !isAnimatingBoardMove) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    val lastSummary = state.lastEvent?.summaryFa?.takeIf { it.isNotBlank() }
    val canRollNow = canActNow && isAwaitingRoll && !isAnimatingBoardMove
    val isBotTurn = activePlayer != null && activePlayer.playerId in botPlayerIds
    val rollAction = {
        haptics.lightTap()
        onRollDice()
    }

    SnakesWoodTableShell(
        victoryGlow = isFinished,
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("snakes_gameplay_screen")
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val isCompactModal = isLandscape || maxHeight < 560.dp || maxWidth < 360.dp
            val modalMaxHeight = (maxHeight - 16.dp).coerceAtLeast(220.dp)

            if (isLandscape) {
                // ───────────────────────────────────────────────────────────────
                // چیدمان افقی (Landscape) کاملاً بدون اسکرول:
                // صفحه بزرگ مربعی ۱۰×۱۰ + ستون تاکتیکی راست (نشان‌ها، تنش، سینی تاس)
                // ───────────────────────────────────────────────────────────────
                val panelWidth = (maxWidth * 0.34f).coerceIn(228.dp, 304.dp)

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // صفحه بزرگ مربعی ۱۰×۱۰ با بیشترین ارتفاع ممکن
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        SnakesAndLaddersBoardView(
                            state = state,
                            visualOverrides = visualOverrides,
                            landingRipple = landingRipple,
                            activeBurst = activeBurst,
                            modifier = Modifier
                                .fillMaxHeight()
                                .graphicsLayer { translationX = boardShakeX.value }
                        )

                        if (animationsEnabled && popupTrigger > 0 && !isFinished) {
                            FloatingDeltaPopup(
                                text = popupText,
                                trigger = popupTrigger,
                                positive = popupPositive,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(bottom = 36.dp)
                                    .zIndex(11f)
                            )
                        }
                    }

                    // ستون تاکتیکی کناری بدون اسکرول
                    Column(
                        modifier = Modifier
                            .widthIn(min = 220.dp, max = panelWidth)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // ۱. نوار فشرده حالت بازی و قانون خانه ۱۰۰
                        SnakesHudPillsRow(
                            state = state,
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // ۲. شبکه نشان بازیکنان (تا ۴ نفر در حداکثر ۲ ردیف)
                        SnakesSeatBadgeGrid(
                            players = state.players,
                            activePlayerId = if (!isFinished) activePlayer?.playerId else null,
                            botPlayerIds = botPlayerIds,
                            compact = state.players.size > 2,
                            showStats = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("snakes_player_strip")
                        )

                        if (!errorFa.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorFa,
                                    style = snakesTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // ۳. بنر وضعیت/رویداد زنده در ستون کناری (بدون پوشاندن صفحه)
                        if (lastSummary != null && !isFinished && !isAwaitingSwap) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SnakesPalette.ObsidianSurface,
                                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("snakes_event_banner")
                            ) {
                                Text(
                                    text = lastSummary,
                                    style = snakesTightTextStyle(
                                        base = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFFFBF0),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // ۴. سینی تاس مخملی + دکمه برنجی برجسته
                        if (!isFinished) {
                            SnakesLandscapeDiceTrayPanel(
                                state = state,
                                activePlayerName = activePlayer?.displayName.orEmpty(),
                                isBotTurn = isBotTurn,
                                isAwaitingSwap = isAwaitingSwap,
                                canRoll = canRollNow,
                                diceTriggerCounter = diceTriggerCounter,
                                onRollClick = rollAction
                            )
                        }
                    }
                }
            } else {
                // ───────────────────────────────────────────────────────────────
                // چیدمان عمودی (Portrait & Compact 320×470dp) کاملاً بدون اسکرول
                // ───────────────────────────────────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                        .align(Alignment.TopCenter)
                        .padding(
                            horizontal = if (isCompactPortrait) 7.dp else 10.dp,
                            vertical = if (isCompactPortrait) 4.dp else 7.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 4.dp else 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // ۱. نوار فشرده حالت بازی و قانون پایان
                    SnakesHudPillsRow(
                        state = state,
                        compact = isCompactPortrait,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // ۲. نوار نشان بازیکنان (تک‌ردیف برای ۲ نفر، شبکه ۲×۲ برای ۳–۴ نفر)
                    SnakesSeatBadgeGrid(
                        players = state.players,
                        activePlayerId = if (!isFinished) activePlayer?.playerId else null,
                        botPlayerIds = botPlayerIds,
                        compact = isCompactPortrait,
                        showStats = !isCompactPortrait,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("snakes_player_strip")
                    )

                    if (!errorFa.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorFa,
                                style = snakesTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // ۳. صفحه اصلی ۱۰×۱۰ با بنر شناور رویداد (بدون پرش عمودی)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        SnakesAndLaddersBoardView(
                            state = state,
                            visualOverrides = visualOverrides,
                            landingRipple = landingRipple,
                            activeBurst = activeBurst,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { translationX = boardShakeX.value }
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = lastSummary != null && !isFinished && !isAwaitingSwap && !isAnimatingBoardMove,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(150)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = if (isCompactPortrait) 6.dp else 10.dp, start = 10.dp, end = 10.dp)
                                .zIndex(8f)
                        ) {
                            if (lastSummary != null) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xE0101B18),
                                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.72f)),
                                    modifier = Modifier.testTag("snakes_event_banner")
                                ) {
                                    Text(
                                        text = lastSummary,
                                        style = snakesTightTextStyle(
                                            base = MaterialTheme.typography.labelSmall,
                                            fontSize = if (isCompactPortrait) 10.sp else 11.5.sp,
                                            lineHeight = if (isCompactPortrait) 12.sp else 14.sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFFFFBF0),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        if (animationsEnabled && popupTrigger > 0 && !isFinished) {
                            FloatingDeltaPopup(
                                text = popupText,
                                trigger = popupTrigger,
                                positive = popupPositive,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(bottom = 36.dp)
                                    .zIndex(11f)
                            )
                        }
                    }

                    // ۴. نوار سینی تاس مخملی فشرده پایین
                    if (!isFinished) {
                        SnakesCompactDiceTrayBar(
                            state = state,
                            activePlayerName = activePlayer?.displayName.orEmpty(),
                            isBotTurn = isBotTurn,
                            isAwaitingSwap = isAwaitingSwap,
                            canRoll = canRollNow,
                            diceTriggerCounter = diceTriggerCounter,
                            compact = isCompactPortrait,
                            onRollClick = rollAction
                        )
                    }
                }
            }

            // ───────────────────────────────────────────────────────────────
            // پوشش جابه‌جایی تاکتیکی با scrim خواهر/برادر مجزا (بدون ادغام semantics)
            // ───────────────────────────────────────────────────────────────
            if (isAwaitingSwap && !isAnimatingBoardMove && activePlayer != null) {
                val targets = state.eligibleSwapTargets(activePlayer.playerId)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(14f)
                        .background(Color(0x990A0502))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .zIndex(15f),
                    contentAlignment = Alignment.Center
                ) {
                    SnakesSwapChoiceDialog(
                        actorName = activePlayer.displayName,
                        targets = targets,
                        enabled = canActNow,
                        onChooseTarget = { targetId -> onChooseSwapTarget(targetId) },
                        modifier = Modifier.heightIn(max = modalMaxHeight)
                    )
                }
            }

            // ───────────────────────────────────────────────────────────────
            // پنجره پایان مسابقه با scrim خواهر/برادر مجزا (سازگار با Landscape و 320×470dp)
            // ───────────────────────────────────────────────────────────────
            if (isFinished && !isAnimatingBoardMove) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(16f)
                        .background(Color(0xA6080402))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .zIndex(17f),
                    contentAlignment = Alignment.Center
                ) {
                    SnakesVictoryDialog(
                        state = state,
                        compact = isCompactModal,
                        onRematch = onRematch,
                        onExit = onExit,
                        modifier = Modifier.heightIn(max = modalMaxHeight)
                    )
                }
            }

            ceremonyBanner?.let { (label, iconRes, accent) ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xF015110A),
                    border = BorderStroke(1.6.dp, accent),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 42.dp)
                        .zIndex(19f)
                        .testTag("snakes_ceremony_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = iconRes),
                            contentDescription = label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = accent,
                            maxLines = 1
                        )
                    }
                }
            }

            ConfettiCannonOverlay(
                active = isFinished && animationsEnabled,
                modifier = Modifier.zIndex(20f)
            )
        }
    }
}

@Composable
private fun SnakesHudPillsRow(
    state: SnakesAndLaddersState,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.heightIn(max = if (compact) 24.dp else 28.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xE01A2E25),
            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.62f)),
            modifier = Modifier.testTag("snakes_mode_pill")
        ) {
            Text(
                text = state.rulesConfig.mode.titleFa,
                style = snakesTightTextStyle(
                    base = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 9.sp else 10.sp,
                    lineHeight = if (compact) 11.sp else 12.sp
                ),
                fontWeight = FontWeight.Bold,
                color = SnakesPalette.BrassBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 3.dp else 4.dp)
            )
        }
        Surface(
            shape = CircleShape,
            color = Color(0xE018202C),
            border = BorderStroke(0.9.dp, Color(0x44FFFFFF)),
            modifier = Modifier
                .weight(1f, fill = false)
                .testTag("snakes_finish_rule_pill")
        ) {
            Text(
                text = state.rulesConfig.finishRule.titleFa,
                style = snakesTightTextStyle(
                    base = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 9.sp else 10.sp,
                    lineHeight = if (compact) 11.sp else 12.sp
                ),
                color = Color(0xFFD6DEEC),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 3.dp else 4.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Surface(
            shape = CircleShape,
            color = Color(0xD9141B24),
            border = BorderStroke(0.8.dp, SnakesPalette.BrassMid.copy(alpha = 0.45f))
        ) {
            Text(
                text = "نوبت ${snakesBidiIsolate(PersianDigits.format(state.turnNumber))}",
                style = snakesTightTextStyle(
                    base = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 9.sp else 10.sp,
                    lineHeight = if (compact) 11.sp else 12.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFE5E7EB),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = if (compact) 7.dp else 8.dp, vertical = if (compact) 3.dp else 4.dp)
            )
        }
    }
}

@Composable
private fun SnakesSeatBadgeGrid(
    players: List<SnakesAndLaddersPlayerState>,
    activePlayerId: PlayerId?,
    botPlayerIds: Set<PlayerId>,
    compact: Boolean,
    showStats: Boolean,
    modifier: Modifier = Modifier
) {
    val rows = remember(players) { players.chunked(2) }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
            ) {
                pair.forEach { player ->
                    SnakesSeatBadgeCard(
                        player = player,
                        isActive = player.playerId == activePlayerId,
                        isBot = player.playerId in botPlayerIds,
                        compact = compact,
                        showStats = showStats,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
