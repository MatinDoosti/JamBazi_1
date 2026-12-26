package com.example.ui.trivia

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaLifeline
import com.example.game.trivia.TriviaMatchState
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaPlayMode
import com.example.governance.PlayerId
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.motion.PulsingUrgentTimerBar
import kotlinx.coroutines.delay

/**
 * صفحه اصلی و بدون اسکرول مسابقه «اطلاعات عمومی» با استیج طلایی `PARTY_STAGE`،
 * تایمر تپنده، کارت سه‌بعدی `Card3DFlip`، دکمه‌های آرکید چهارگانه، نوار راهنماها،
 * `FloatingDeltaPopup` و سکوی قهرمانی همراه با `ConfettiCannonOverlay`!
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
    val actingPlayerId = if (state.config.playMode == TriviaPlayMode.HOTSEAT_TURN_BASED) {
        state.activePlayerId
    } else {
        viewerPlayerId ?: state.seatOrder.firstOrNull()
    }
    val actingPlayer = actingPlayerId?.let { state.playersById[it] }
    val myAnswer = actingPlayerId?.let { state.currentAnswers[it] }
    val myEliminatedOptions = actingPlayerId?.let { state.eliminatedOptionIndicesByPlayer[it] }.orEmpty()

    val effectiveTotalSeconds = state.effectiveTimerSecondsFor(actingPlayerId)
    val questionKey = "${state.currentQuestionIndex}:${state.currentQuestion?.id.orEmpty()}"

    // زمان شروع و تایمر زنده سوال فعلی
    var elapsedMs by remember(questionKey) { mutableLongStateOf(0L) }
    var remainingSeconds by remember(questionKey, effectiveTotalSeconds) {
        mutableIntStateOf((effectiveTotalSeconds - (elapsedMs / 1000L).toInt()).coerceAtLeast(0))
    }
    var cardFaceUp by remember(questionKey) { mutableStateOf(GamePacingConfig.instantForTests) }
    var popupTrigger by remember { mutableIntStateOf(0) }
    var popupText by remember { mutableStateOf("") }
    var popupPositive by remember { mutableStateOf(true) }

    // فلیپ کارت سوال و صدای ملایم با آمدن هر سوال جدید
    LaunchedEffect(questionKey) {
        if (state.currentQuestion != null) {
            if (!GamePacingConfig.instantForTests) {
                cardFaceUp = false
                delay(60L)
                cardFaceUp = true
                GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
            } else {
                cardFaceUp = true
            }
        }
    }

    // شمارش معکوس تایمر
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

    // نمایش پاپ‌آپ امتیاز و پخش افکت صوتی پس از اعلام پاسخ
    LaunchedEffect(state.phase, state.lastReveal?.questionId) {
        val reveal = state.lastReveal
        if (state.phase == TriviaPhase.ANSWER_REVEAL && reveal != null) {
            val viewerAns = actingPlayerId?.let { reveal.answersByPlayer[it] }
            if (viewerAns != null) {
                if (viewerAns.isCorrect) {
                    popupText = "+${PersianDigits.format(viewerAns.pointsAwarded)} امتیاز!"
                    popupPositive = true
                    popupTrigger++
                    GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                } else {
                    popupText = if (viewerAns.optionIndex == -1) "زمان تمام شد!" else "اشتباه!"
                    popupPositive = false
                    popupTrigger++
                    GameSfxSynthesizer.play(GameSfxCue.COIN_PAY)
                }
            }
        } else if (state.phase == TriviaPhase.MATCH_FINISHED) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    val isSimultaneous = state.config.playMode == TriviaPlayMode.SIMULTANEOUS
    val isMyTurnToPick = actingPlayerId == state.categoryPickerPlayerId
    val canAnswer = state.phase == TriviaPhase.QUESTION_ACTIVE &&
        myAnswer == null &&
        actingPlayer?.isEliminated != true

    GameTableBackground(
        theme = GameSurfaceTheme.PARTY_STAGE,
        showInnerTrim = true,
        modifier = modifier.fillMaxSize()
    ) {
        TriviaSpotlightOverlay()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Marquee Round Header
                TriviaMarqueeHeader(
                    currentQuestionNumber = (state.currentQuestionIndex + 1).coerceAtMost(state.totalPlannedQuestions),
                    totalQuestions = state.totalPlannedQuestions,
                    variant = state.config.variant,
                    isDoublePoints = state.isDoublePointsQuestion,
                    modeTagFa = if (isSimultaneous) "هم‌زمان" else "نوبتی",
                    onExit = onExit
                )

                // 2. Live Player Scoreboard Strip
                if (state.phase != TriviaPhase.MATCH_FINISHED) {
                    TriviaScoreboardStrip(
                        players = state.activePlayers,
                        variant = state.config.variant,
                        highlightPlayerId = actingPlayerId,
                        answeredPlayerIds = answeredPlayerIds,
                        showAnsweredBadges = isSimultaneous && state.phase == TriviaPhase.QUESTION_ACTIVE
                    )
                }

                // 3. Phase Content (non-scrolling)
                when (state.phase) {
                    TriviaPhase.CATEGORY_SELECTION -> {
                        Spacer(modifier = Modifier.weight(0.4f))
                        TriviaCategoryPickerView(
                            pickerName = state.playersById[state.categoryPickerPlayerId]?.displayName.orEmpty(),
                            isMyTurnToPick = isMyTurnToPick,
                            categories = state.offeredCategories,
                            onPickCategory = { cat ->
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                onPickCategory(cat)
                            }
                        )
                        Spacer(modifier = Modifier.weight(0.6f))
                    }

                    TriviaPhase.MATCH_FINISHED -> {
                        Spacer(modifier = Modifier.weight(0.3f))
                        TriviaVictoryPodium(
                            standings = state.standings,
                            onRematch = onRematch,
                            onExit = onExit
                        )
                        Spacer(modifier = Modifier.weight(0.7f))
                    }

                    TriviaPhase.QUESTION_ACTIVE,
                    TriviaPhase.ANSWER_REVEAL -> {
                        val question = state.currentQuestion
                        if (question != null) {
                            // Urgent Timer Bar + numeric readout
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PulsingUrgentTimerBar(
                                    remainingSeconds = if (state.phase == TriviaPhase.ANSWER_REVEAL) 0 else remainingSeconds,
                                    totalSeconds = effectiveTotalSeconds,
                                    barHeight = 11.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (remainingSeconds in 1..5 && state.phase == TriviaPhase.QUESTION_ACTIVE) {
                                        Color(0xFFDC2626)
                                    } else {
                                        Color(0xFF0F172A).copy(alpha = 0.85f)
                                    },
                                    border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = "${PersianDigits.format(if (state.phase == TriviaPhase.ANSWER_REVEAL) 0 else remainingSeconds)} ث",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        modifier = Modifier
                                            .padding(horizontal = 9.dp, vertical = 3.dp)
                                            .testTag("trivia_timer_seconds")
                                    )
                                }
                            }

                            // 3D Flip Question Card
                            TriviaQuestionCard(
                                question = question,
                                isFaceUp = cardFaceUp,
                                turnBannerFa = if (!isSimultaneous) {
                                    "نوبت ${actingPlayer?.displayName.orEmpty()}"
                                } else {
                                    null
                                },
                                modifier = Modifier.weight(1f)
                            )

                            // 3-Button Lifeline Dock
                            TriviaLifelineDock(
                                playerState = actingPlayer,
                                enabled = canAnswer,
                                onUseLifeline = { lifeline ->
                                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                    onUseLifeline(lifeline)
                                }
                            )

                            // Waiting pill for simultaneous LAN/Solo after user answered
                            if (state.phase == TriviaPhase.QUESTION_ACTIVE && myAnswer != null) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF1E3A8A).copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, Color(0xFF93C5FD).copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "پاسخ ثبت شد! در انتظار بقیه (${PersianDigits.format(answeredPlayerCount)} از ${PersianDigits.format(state.alivePlayerIds.size)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }

                            // 4 Chunky Colorful Arcade Answer Buttons (non-scrolling)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                question.options.forEachIndexed { idx, optText ->
                                    val isRevealed = state.phase == TriviaPhase.ANSWER_REVEAL
                                    TriviaOptionButton(
                                        optionIndex = idx,
                                        text = optText,
                                        isEliminated = idx in myEliminatedOptions,
                                        isSelected = myAnswer?.optionIndex == idx,
                                        isRevealed = isRevealed,
                                        isCorrectOption = idx == question.correctIndex,
                                        enabled = canAnswer,
                                        onClick = {
                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                            onSubmitAnswer(state.currentQuestionIndex, idx, elapsedMs)
                                        }
                                    )
                                }
                            }

                            // Animated Fun Fact Pill on Reveal
                            AnimatedVisibility(
                                visible = state.phase == TriviaPhase.ANSWER_REVEAL && state.lastReveal != null,
                                enter = fadeIn() + slideInVertically { it / 2 },
                                exit = fadeOut()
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
                                        onNext = {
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

            // Floating +Score / Wrong Delta Popup
            FloatingDeltaPopup(
                text = popupText,
                trigger = if (popupTrigger > 0) popupTrigger else null,
                positive = popupPositive,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 80.dp)
            )

            // Victory Confetti Cannon
            ConfettiCannonOverlay(
                active = state.phase == TriviaPhase.MATCH_FINISHED && !GamePacingConfig.instantForTests
            )
        }
    }
}
