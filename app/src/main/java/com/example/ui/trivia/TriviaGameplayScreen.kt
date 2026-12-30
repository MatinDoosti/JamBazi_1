package com.example.ui.trivia

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.components.LocalGameAnimationSpeed
import kotlin.math.sin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaLifeline
import com.example.game.trivia.TriviaMatchState
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaPlayMode
import com.example.game.trivia.TriviaQuestion
import com.example.governance.PlayerId
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import kotlinx.coroutines.delay

/**
 * صفحه اصلی و بدون اسکرول مسابقه «اطلاعات عمومی» با میز چوب گردو، زه برنجی دوبل و مخمل استودیویی،
 * چیدمان تطبیقی دو-ستونه در لندسکیپ (`844×390dp`)، شبکه ۲×۲ فشرده در پرتره کوچک (`320×470dp`)،
 * لمس-لرزش (`TabletopHaptics`) و سکوی قهرمانی با دکمه‌های کنار هم «دست دوباره» و «خروج».
 */
@Composable
fun TriviaGameplayScreen(
    state: TriviaMatchState,
    viewerPlayerId: PlayerId?,
    answeredPlayerCount: Int = state.currentAnswers.size,
    answeredPlayerIds: Set<PlayerId> = state.currentAnswers.keys,
    onSubmitAnswer: (questionIndex: Int, optionIndex: Int, elapsedMs: Long) -> Unit,
    onUseLifeline: (TriviaLifeline) -> Unit,
    onPickCategory: (TriviaCategory) -> Unit,
    onAdvanceRound: () -> Unit,
    onTimeout: (questionIndex: Int) -> Unit,
    onRematch: (() -> Unit)? = null,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val actingPlayerId = if (state.config.playMode == TriviaPlayMode.HOTSEAT_TURN_BASED) {
        state.activePlayerId
    } else {
        viewerPlayerId ?: state.seatOrder.firstOrNull()
    }
    val actingPlayer = actingPlayerId?.let { state.playersById[it] }
    val myAnswer = actingPlayerId?.let { state.currentAnswers[it] }
    val myEliminatedOptions = actingPlayerId?.let { state.eliminatedOptionIndicesByPlayer[it] }.orEmpty()
    val viewerReveal = if (state.phase == TriviaPhase.ANSWER_REVEAL) {
        actingPlayerId?.let { state.lastReveal?.answersByPlayer?.get(it) }
    } else {
        null
    }
    val tableMood = resolveTriviaTableMood(
        phase = state.phase,
        viewerIsCorrect = viewerReveal?.isCorrect
    )

    val effectiveTotalSeconds = state.effectiveTimerSecondsFor(actingPlayerId)
    val questionKey = "${state.currentQuestionIndex}:${state.currentQuestion?.id.orEmpty()}"

    var elapsedMs by remember(questionKey) { mutableLongStateOf(0L) }
    var remainingSeconds by remember(questionKey, effectiveTotalSeconds) {
        mutableIntStateOf((effectiveTotalSeconds - (elapsedMs / 1000L).toInt()).coerceAtLeast(0))
    }
    var cardFaceUp by remember(questionKey) {
        mutableStateOf(GamePacingConfig.instantForTests || !animationsEnabled)
    }
    var popupTrigger by remember { mutableIntStateOf(0) }
    var popupText by remember { mutableStateOf("") }
    var popupPositive by remember { mutableStateOf(true) }
    var ceremonyBanner by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var ceremonyCounter by remember { mutableIntStateOf(0) }
    val shakeProgress = remember { Animatable(0f) }
    val animSpeed = LocalGameAnimationSpeed.current

    LaunchedEffect(questionKey, animationsEnabled) {
        if (state.currentQuestion != null) {
            if (!GamePacingConfig.instantForTests && animationsEnabled) {
                cardFaceUp = false
                delay(60L)
                cardFaceUp = true
                GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
            } else {
                cardFaceUp = true
            }
        }
        if (state.phase == TriviaPhase.QUESTION_ACTIVE && state.isDoublePointsQuestion && !GamePacingConfig.instantForTests && animationsEnabled) {
            val id = ++ceremonyCounter
            ceremonyBanner = id to "امتیاز دوبرابر!"
        }
    }

    LaunchedEffect(ceremonyBanner?.first, animSpeed) {
        val currentId = ceremonyBanner?.first ?: return@LaunchedEffect
        if (GamePacingConfig.instantForTests || !animationsEnabled) {
            ceremonyBanner = null
            return@LaunchedEffect
        }
        delay(animSpeed.scaleDurationMs(1400).toLong().coerceAtLeast(400L))
        if (ceremonyBanner?.first == currentId) {
            ceremonyBanner = null
        }
    }

    LaunchedEffect(questionKey, state.phase, effectiveTotalSeconds, myAnswer != null) {
        if (state.phase != TriviaPhase.QUESTION_ACTIVE || state.currentQuestion == null) return@LaunchedEffect
        if (GamePacingConfig.instantForTests) return@LaunchedEffect
        val startElapsed = elapsedMs
        val startWall = System.currentTimeMillis()
        while (true) {
            val totalElapsed = startElapsed + (System.currentTimeMillis() - startWall)
            elapsedMs = totalElapsed
            val rem = (effectiveTotalSeconds - (totalElapsed / 1000L).toInt()).coerceAtLeast(0)
            remainingSeconds = rem
            if (rem <= 0) {
                if (myAnswer == null) {
                    onTimeout(state.currentQuestionIndex)
                }
                break
            }
            delay(180L)
        }
    }

    LaunchedEffect(state.phase, state.lastReveal?.questionId) {
        val reveal = state.lastReveal
        if (state.phase == TriviaPhase.ANSWER_REVEAL && reveal != null) {
            val viewerAns = actingPlayerId?.let { reveal.answersByPlayer[it] }
            if (viewerAns != null) {
                if (viewerAns.isCorrect) {
                    popupText = "${tvBidiIsolate("+${PersianDigits.format(viewerAns.pointsAwarded)}")} امتیاز!"
                    popupPositive = true
                    popupTrigger++
                    if (!GamePacingConfig.instantForTests && animationsEnabled) {
                        val currentStreak = actingPlayer?.currentStreak ?: 0
                        val bannerMsg = when {
                            currentStreak >= 3 -> "سری پاسخ درست!"
                            state.isDoublePointsQuestion -> "امتیاز دوبرابر!"
                            else -> "پاسخ صحیح!"
                        }
                        ceremonyBanner = (++ceremonyCounter) to bannerMsg
                    }
                    haptics.accentPulse()
                    GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                } else {
                    popupText = if (viewerAns.optionIndex == -1) "زمان تمام شد!" else "اشتباه!"
                    popupPositive = false
                    popupTrigger++
                    haptics.accentPulse()
                    GameSfxSynthesizer.play(GameSfxCue.COIN_PAY)
                    if (!GamePacingConfig.instantForTests && animationsEnabled) {
                        shakeProgress.snapTo(0f)
                        shakeProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = animSpeed.scaleDurationMs(320).coerceAtLeast(120))
                        )
                        shakeProgress.snapTo(0f)
                    }
                }
            }
        } else if (state.phase == TriviaPhase.MATCH_FINISHED) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    val isSimultaneous = state.config.playMode == TriviaPlayMode.SIMULTANEOUS
    val isMyTurnToPick = actingPlayerId == state.categoryPickerPlayerId
    val canAnswer = state.phase == TriviaPhase.QUESTION_ACTIVE &&
        myAnswer == null &&
        actingPlayer?.isEliminated != true
    val turnBannerFa = if (!isSimultaneous) {
        "نوبت ${actingPlayer?.displayName.orEmpty()}"
    } else {
        null
    }
    val revealEnter = if (GamePacingConfig.instantForTests || !animationsEnabled) {
        EnterTransition.None
    } else {
        fadeIn() + slideInVertically { it / 2 }
    }
    val revealExit = if (GamePacingConfig.instantForTests || !animationsEnabled) {
        ExitTransition.None
    } else {
        fadeOut()
    }

    TriviaTableShell(
        mood = tableMood,
        modifier = modifier.fillMaxSize()
    ) {
        TriviaSpotlightOverlay()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .graphicsLayer {
                    val t = shakeProgress.value
                    if (t > 0f && t < 1f) {
                        translationX = sin(t * 28f) * (1f - t) * 3.dp.toPx()
                    }
                }
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val isCompact = isLandscape || isCompactPortrait

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isCompactPortrait) 10.dp else 14.dp,
                        vertical = if (isCompact) 5.dp else 8.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp)
            ) {
                TriviaMarqueeHeader(
                    currentQuestionNumber = (state.currentQuestionIndex + 1).coerceAtMost(state.totalPlannedQuestions),
                    totalQuestions = state.totalPlannedQuestions,
                    variant = state.config.variant,
                    isDoublePoints = state.isDoublePointsQuestion,
                    modeTagFa = if (isSimultaneous) "هم‌زمان" else "نوبتی",
                    compact = isCompact,
                    onExit = {
                        haptics.lightTap()
                        onExit()
                    }
                )

                when (state.phase) {
                    TriviaPhase.CATEGORY_SELECTION -> {
                        TriviaScoreboardStrip(
                            players = state.activePlayers,
                            variant = state.config.variant,
                            highlightPlayerId = actingPlayerId,
                            answeredPlayerIds = answeredPlayerIds,
                            showAnsweredBadges = false,
                            compact = isCompact
                        )
                        Spacer(modifier = Modifier.weight(0.35f))
                        TriviaCategoryPickerView(
                            pickerName = state.playersById[state.categoryPickerPlayerId]?.displayName.orEmpty(),
                            isMyTurnToPick = isMyTurnToPick,
                            categories = state.offeredCategories,
                            horizontal = isLandscape,
                            compact = isCompact,
                            onPickCategory = { cat ->
                                haptics.lightTap()
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                onPickCategory(cat)
                            }
                        )
                        Spacer(modifier = Modifier.weight(0.65f))
                    }

                    TriviaPhase.MATCH_FINISHED -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            TriviaVictoryPodium(
                                standings = state.standings,
                                compact = isCompact,
                                landscape = isLandscape,
                                onRematch = onRematch?.let { rematch ->
                                    {
                                        haptics.lightTap()
                                        rematch()
                                    }
                                },
                                onExit = {
                                    haptics.lightTap()
                                    onExit()
                                }
                            )
                        }
                    }

                    TriviaPhase.QUESTION_ACTIVE,
                    TriviaPhase.ANSWER_REVEAL -> {
                        val question = state.currentQuestion
                        if (question != null) {
                            if (isLandscape) {
                                // چیدمان دو-ستونه بدون اسکرول استودیوی کوییز در حالت افقی
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(0.46f)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TriviaScoreboardStrip(
                                            players = state.activePlayers,
                                            variant = state.config.variant,
                                            highlightPlayerId = actingPlayerId,
                                            answeredPlayerIds = answeredPlayerIds,
                                            showAnsweredBadges = isSimultaneous && state.phase == TriviaPhase.QUESTION_ACTIVE,
                                            compact = true
                                        )
                                        TriviaTimerRow(
                                            isReveal = state.phase == TriviaPhase.ANSWER_REVEAL,
                                            remainingSeconds = remainingSeconds,
                                            totalSeconds = effectiveTotalSeconds,
                                            compact = true
                                        )
                                        TriviaQuestionCard(
                                            question = question,
                                            isFaceUp = cardFaceUp,
                                            turnBannerFa = turnBannerFa,
                                            compact = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(0.54f)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                                    ) {
                                        TriviaLifelineDock(
                                            playerState = actingPlayer,
                                            enabled = canAnswer,
                                            compact = true,
                                            onUseLifeline = { lifeline ->
                                                haptics.lightTap()
                                                GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                                onUseLifeline(lifeline)
                                            }
                                        )

                                        if (state.phase == TriviaPhase.QUESTION_ACTIVE && myAnswer != null) {
                                            TriviaWaitingPill(
                                                answeredPlayerCount = answeredPlayerCount,
                                                totalAlive = state.alivePlayerIds.size,
                                                compact = true
                                            )
                                        }

                                        TriviaAnswerGrid2x2(
                                            question = question,
                                            eliminatedOptions = myEliminatedOptions,
                                            selectedOptionIndex = myAnswer?.optionIndex,
                                            isRevealed = state.phase == TriviaPhase.ANSWER_REVEAL,
                                            enabled = canAnswer,
                                            compact = true,
                                            onSelectOption = { idx ->
                                                haptics.lightTap()
                                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                                onSubmitAnswer(state.currentQuestionIndex, idx, elapsedMs)
                                            }
                                        )

                                        AnimatedVisibility(
                                            visible = state.phase == TriviaPhase.ANSWER_REVEAL && state.lastReveal != null,
                                            enter = revealEnter,
                                            exit = revealExit
                                        ) {
                                            val reveal = state.lastReveal
                                            if (reveal != null) {
                                                val myRev = actingPlayerId?.let { reveal.answersByPlayer[it] }
                                                val isLast = (state.currentQuestionIndex + 1) >= state.totalPlannedQuestions
                                                TriviaFunFactBanner(
                                                    funFact = reveal.funFact,
                                                    isCorrect = myRev?.isCorrect,
                                                    pointsDelta = myRev?.pointsAwarded,
                                                    showNextButton = true,
                                                    nextButtonLabel = if (isLast) "نتایج نهایی" else "سوال بعدی",
                                                    compact = true,
                                                    onNext = {
                                                        haptics.lightTap()
                                                        GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP)
                                                        onAdvanceRound()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // چیدمان عمودی: شبکه ۲×۲ روی صفحه‌های کوچک، ۴ ردیف کشیده روی گوشی‌های استاندارد
                                TriviaScoreboardStrip(
                                    players = state.activePlayers,
                                    variant = state.config.variant,
                                    highlightPlayerId = actingPlayerId,
                                    answeredPlayerIds = answeredPlayerIds,
                                    showAnsweredBadges = isSimultaneous && state.phase == TriviaPhase.QUESTION_ACTIVE,
                                    compact = isCompactPortrait
                                )

                                TriviaTimerRow(
                                    isReveal = state.phase == TriviaPhase.ANSWER_REVEAL,
                                    remainingSeconds = remainingSeconds,
                                    totalSeconds = effectiveTotalSeconds,
                                    compact = isCompactPortrait
                                )

                                TriviaQuestionCard(
                                    question = question,
                                    isFaceUp = cardFaceUp,
                                    turnBannerFa = turnBannerFa,
                                    compact = isCompactPortrait,
                                    modifier = Modifier.weight(1f)
                                )

                                TriviaLifelineDock(
                                    playerState = actingPlayer,
                                    enabled = canAnswer,
                                    compact = isCompactPortrait,
                                    onUseLifeline = { lifeline ->
                                        haptics.lightTap()
                                        GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                        onUseLifeline(lifeline)
                                    }
                                )

                                if (state.phase == TriviaPhase.QUESTION_ACTIVE && myAnswer != null) {
                                    TriviaWaitingPill(
                                        answeredPlayerCount = answeredPlayerCount,
                                        totalAlive = state.alivePlayerIds.size,
                                        compact = isCompactPortrait
                                    )
                                }

                                if (isCompactPortrait) {
                                    TriviaAnswerGrid2x2(
                                        question = question,
                                        eliminatedOptions = myEliminatedOptions,
                                        selectedOptionIndex = myAnswer?.optionIndex,
                                        isRevealed = state.phase == TriviaPhase.ANSWER_REVEAL,
                                        enabled = canAnswer,
                                        compact = true,
                                        onSelectOption = { idx ->
                                            haptics.lightTap()
                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                            onSubmitAnswer(state.currentQuestionIndex, idx, elapsedMs)
                                        }
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        question.options.forEachIndexed { idx, optText ->
                                            TriviaOptionButton(
                                                optionIndex = idx,
                                                text = optText,
                                                isEliminated = idx in myEliminatedOptions,
                                                isSelected = myAnswer?.optionIndex == idx,
                                                isRevealed = state.phase == TriviaPhase.ANSWER_REVEAL,
                                                isCorrectOption = idx == question.correctIndex,
                                                enabled = canAnswer,
                                                compact = false,
                                                onClick = {
                                                    haptics.lightTap()
                                                    GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                                    onSubmitAnswer(state.currentQuestionIndex, idx, elapsedMs)
                                                }
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = state.phase == TriviaPhase.ANSWER_REVEAL && state.lastReveal != null,
                                    enter = revealEnter,
                                    exit = revealExit
                                ) {
                                    val reveal = state.lastReveal
                                    if (reveal != null) {
                                        val myRev = actingPlayerId?.let { reveal.answersByPlayer[it] }
                                        val isLast = (state.currentQuestionIndex + 1) >= state.totalPlannedQuestions
                                        TriviaFunFactBanner(
                                            funFact = reveal.funFact,
                                            isCorrect = myRev?.isCorrect,
                                            pointsDelta = myRev?.pointsAwarded,
                                            showNextButton = true,
                                            nextButtonLabel = if (isLast) "نتایج نهایی" else "سوال بعدی",
                                            compact = isCompactPortrait,
                                            onNext = {
                                                haptics.lightTap()
                                                GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP)
                                                onAdvanceRound()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = ceremonyBanner != null && !GamePacingConfig.instantForTests && animationsEnabled,
                enter = revealEnter,
                exit = revealExit,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = TriviaTablePalette.WalnutCard,
                    border = BorderStroke(1.6.dp, tvBrassBorderBrush()),
                    modifier = Modifier.testTag("trivia_ceremony_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_trivia_spotlight_trophy),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = ceremonyBanner?.second.orEmpty(),
                            style = tvTightTextStyle(MaterialTheme.typography.titleSmall, 14.sp, 18.sp),
                            fontWeight = FontWeight.Black,
                            color = TriviaTablePalette.BrassBright
                        )
                    }
                }
            }

            FloatingDeltaPopup(
                text = popupText,
                trigger = if (popupTrigger > 0) popupTrigger else null,
                positive = popupPositive,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 64.dp)
            )

            ConfettiCannonOverlay(
                active = state.phase == TriviaPhase.MATCH_FINISHED &&
                    animationsEnabled &&
                    !GamePacingConfig.instantForTests
            )
        }
    }
}

@Composable
private fun TriviaTimerRow(
    isReveal: Boolean,
    remainingSeconds: Int,
    totalSeconds: Int,
    compact: Boolean
) {
    val shownSeconds = if (isReveal) 0 else remainingSeconds
    val isUrgent = remainingSeconds in 1..5 && !isReveal
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        PulsingUrgentTimerBar(
            remainingSeconds = shownSeconds,
            totalSeconds = totalSeconds,
            barHeight = if (compact) 9.dp else 11.dp,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isUrgent) TriviaTablePalette.RubyAccent else TriviaTablePalette.ObsidianPlaque,
            border = BorderStroke(
                width = 1.2.dp,
                color = if (isUrgent) TriviaTablePalette.RubyBright else TriviaTablePalette.BrassMid.copy(alpha = 0.72f)
            )
        ) {
            Text(
                text = "${tvBidiIsolate(PersianDigits.format(shownSeconds))} ث",
                style = tvTightTextStyle(
                    base = MaterialTheme.typography.labelMedium,
                    fontSize = if (compact) 11.sp else 12.5.sp,
                    lineHeight = if (compact) 14.sp else 16.sp,
                    tabularNums = true
                ),
                fontWeight = FontWeight.Black,
                color = TriviaTablePalette.IvoryCream,
                modifier = Modifier
                    .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 3.dp)
                    .testTag("trivia_timer_seconds")
            )
        }
    }
}

@Composable
private fun TriviaWaitingPill(
    answeredPlayerCount: Int,
    totalAlive: Int,
    compact: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = TriviaTablePalette.StageCenter.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, TriviaTablePalette.BrassMid.copy(alpha = 0.60f))
    ) {
        Text(
            text = "پاسخ ثبت شد! در انتظار بقیه (${tvBidiIsolate(PersianDigits.format(answeredPlayerCount))} از ${tvBidiIsolate(PersianDigits.format(totalAlive))})",
            style = tvTightTextStyle(
                base = MaterialTheme.typography.labelMedium,
                fontSize = if (compact) 11.sp else 12.sp,
                lineHeight = if (compact) 14.sp else 16.sp,
                tabularNums = true
            ),
            fontWeight = FontWeight.Bold,
            color = TriviaTablePalette.IvoryCream,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(vertical = if (compact) 5.dp else 6.dp, horizontal = 8.dp)
        )
    }
}

@Composable
private fun TriviaAnswerGrid2x2(
    question: TriviaQuestion,
    eliminatedOptions: Set<Int>,
    selectedOptionIndex: Int?,
    isRevealed: Boolean,
    enabled: Boolean,
    compact: Boolean,
    onSelectOption: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
    ) {
        question.options.chunked(2).forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
            ) {
                pair.forEachIndexed { colIdx, optText ->
                    val optionIdx = rowIdx * 2 + colIdx
                    TriviaOptionButton(
                        optionIndex = optionIdx,
                        text = optText,
                        isEliminated = optionIdx in eliminatedOptions,
                        isSelected = selectedOptionIndex == optionIdx,
                        isRevealed = isRevealed,
                        isCorrectOption = optionIdx == question.correctIndex,
                        enabled = enabled,
                        compact = compact,
                        onClick = { onSelectOption(optionIdx) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
