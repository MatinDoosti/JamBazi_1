package com.example.ui.sheryadetnare

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import kotlinx.coroutines.delay
import com.example.game.sheryadetnare.ReciteJudgeOutcome
import com.example.game.sheryadetnare.SherYadetNareMode
import com.example.game.sheryadetnare.SherYadetNareOutcome
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.game.sheryadetnare.SherYadetNareState
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar

/**
 * صفحه تمام‌صفحه، تطبیقی و بدون اسکرول بازی «شعر یادت نره» — نسخه تالار موسیقی چوب گردو و برنج.
 * تمامی قواعد، امتیازدهی و زمان‌بندی‌ها از [SherYadetNareState] خوانده می‌شوند.
 */
@Composable
fun SherYadetNareGameplayScreen(
    state: SherYadetNareState,
    logicalNowMs: Long,
    localPlayerId: PlayerId?,
    canActThisTurn: Boolean,
    botPlayerIds: Set<PlayerId> = emptySet(),
    onUseHint: () -> Unit,
    onSubmitChoice: (Int) -> Unit,
    onJudgeRecite: (ReciteJudgeOutcome) -> Unit,
    onNextTurn: () -> Unit,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current

    val activePlayer = state.activePlayerId?.let { state.players[it] }
    val isActiveBot = state.activePlayerId in botPlayerIds
    val remainingSec = state.remainingTurnSeconds(logicalNowMs) ?: state.config.turnDurationSec
    val isFinished = state.phase == SherYadetNarePhase.MATCH_FINISHED
    val totalTurns = (state.turnOrder.size * state.config.roundsPerPlayer).coerceAtLeast(1)

    val mood = resolveSherSalonMood(
        phase = state.phase,
        remainingSeconds = remainingSec,
        lastOutcome = state.lastTurnRecord?.outcome
    )

    var revealBannerText by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var revealBannerSeq by remember { androidx.compose.runtime.mutableIntStateOf(0) }

    LaunchedEffect(state.phase, state.turnNumber) {
        when (state.phase) {
            SherYadetNarePhase.TURN_REVEAL -> {
                val ok = state.lastTurnRecord?.outcome?.isCorrect == true
                if (ok) {
                    GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                    haptics.accentPulse()
                    if (!GamePacingConfig.instantForTests && animationsEnabled) {
                        revealBannerText = (++revealBannerSeq) to "بیت کامل شد!"
                    }
                } else {
                    GameSfxSynthesizer.play(GameSfxCue.COIN_PAY)
                    haptics.accentPulse()
                }
            }
            SherYadetNarePhase.MATCH_FINISHED -> {
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
                haptics.accentPulse()
            }
            SherYadetNarePhase.AWAITING_ANSWER -> Unit
        }
    }

    LaunchedEffect(revealBannerText?.first, animationSpeed) {
        val id = revealBannerText?.first ?: return@LaunchedEffect
        if (GamePacingConfig.instantForTests || !animationsEnabled) {
            revealBannerText = null
            return@LaunchedEffect
        }
        delay(animationSpeed.scaleDurationMs(1400).toLong().coerceAtLeast(400L))
        if (revealBannerText?.first == id) {
            revealBannerText = null
        }
    }

    SherSalonTableShell(
        mood = mood,
        modifier = modifier.testTag("sher_gameplay_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .navigationBarsPadding()
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)

            when (state.phase) {
                SherYadetNarePhase.AWAITING_ANSWER -> {
                    val prompt = state.currentPrompt ?: return@BoxWithConstraints
                    val hintsRemaining = activePlayer?.hintsRemaining ?: 0
                    val canUseHint = canActThisTurn && !isActiveBot && hintsRemaining > 0 && !state.usedHintThisTurn
                    val turnTitle = if (isActiveBot) {
                        "نوبت ربات: ${activePlayer?.displayName.orEmpty()}"
                    } else {
                        "نوبت: ${activePlayer?.displayName.orEmpty()}"
                    }

                    if (isLandscape) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SherSalonTopHudBar(
                                turnNumber = state.turnNumber,
                                totalTurns = totalTurns,
                                modeLabel = state.config.mode.labelFa,
                                turnTitle = turnTitle,
                                remainingSec = remainingSec,
                                isCompact = true,
                                onExit = {
                                    haptics.lightTap()
                                    onExit()
                                }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 290.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Left zone: lyric stage plaque + timer + mini scoreboard
                                Column(
                                    modifier = Modifier.weight(0.48f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SherYadetNareScoreboardStrip(
                                        turnOrder = state.turnOrder,
                                        players = state.players,
                                        activePlayerId = state.activePlayerId,
                                        botPlayerIds = botPlayerIds,
                                        compact = true
                                    )
                                    SherYadetNareTimerBar(
                                        remainingSeconds = remainingSec,
                                        totalSeconds = state.config.turnDurationSec,
                                        compact = true
                                    )
                                    if (animationsEnabled && !GamePacingConfig.instantForTests && remainingSec <= 10) {
                                        PulsingUrgentTimerBar(
                                            remainingSeconds = remainingSec,
                                            totalSeconds = state.config.turnDurationSec,
                                            barHeight = 5.dp
                                        )
                                    }
                                    IlluminatedCoupletCard(
                                        couplet = prompt.couplet,
                                        firstHemistich = prompt.maskedFirstHemistichFa,
                                        secondHemistich = prompt.maskedSecondHemistichFa,
                                        isRevealed = false,
                                        roundNumber = state.roundNumber,
                                        compact = true
                                    )
                                }

                                // Right zone: hint + options / party recite controls
                                Column(
                                    modifier = Modifier.weight(0.52f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SherAnswerControlsSection(
                                        state = state,
                                        prompt = prompt,
                                        localPlayerId = localPlayerId,
                                        canActThisTurn = canActThisTurn,
                                        isActiveBot = isActiveBot,
                                        hintsRemaining = hintsRemaining,
                                        canUseHint = canUseHint,
                                        useGridLayout = true,
                                        compact = true,
                                        onUseHint = {
                                            haptics.lightTap()
                                            onUseHint()
                                        },
                                        onSubmitChoice = { idx ->
                                            haptics.lightTap()
                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                            onSubmitChoice(idx)
                                        },
                                        onJudgeRecite = { outcome ->
                                            haptics.lightTap()
                                            onJudgeRecite(outcome)
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 4.dp else 10.dp)
                        ) {
                            SherSalonTopHudBar(
                                turnNumber = state.turnNumber,
                                totalTurns = totalTurns,
                                modeLabel = state.config.mode.labelFa,
                                turnTitle = turnTitle,
                                remainingSec = remainingSec,
                                isCompact = isCompactPortrait,
                                onExit = {
                                    haptics.lightTap()
                                    onExit()
                                }
                            )
                            SherYadetNareScoreboardStrip(
                                turnOrder = state.turnOrder,
                                players = state.players,
                                activePlayerId = state.activePlayerId,
                                botPlayerIds = botPlayerIds,
                                compact = isCompactPortrait
                            )
                            SherYadetNareTimerBar(
                                remainingSeconds = remainingSec,
                                totalSeconds = state.config.turnDurationSec,
                                compact = isCompactPortrait
                            )
                            if (!isCompactPortrait) {
                                PulsingUrgentTimerBar(
                                    remainingSeconds = remainingSec,
                                    totalSeconds = state.config.turnDurationSec,
                                    barHeight = 6.dp
                                )
                            }
                            IlluminatedCoupletCard(
                                couplet = prompt.couplet,
                                firstHemistich = prompt.maskedFirstHemistichFa,
                                secondHemistich = prompt.maskedSecondHemistichFa,
                                isRevealed = false,
                                roundNumber = state.roundNumber,
                                compact = isCompactPortrait
                            )
                            SherAnswerControlsSection(
                                state = state,
                                prompt = prompt,
                                localPlayerId = localPlayerId,
                                canActThisTurn = canActThisTurn,
                                isActiveBot = isActiveBot,
                                hintsRemaining = hintsRemaining,
                                canUseHint = canUseHint,
                                useGridLayout = isCompactPortrait,
                                compact = isCompactPortrait,
                                onUseHint = {
                                    haptics.lightTap()
                                    onUseHint()
                                },
                                onSubmitChoice = { idx ->
                                    haptics.lightTap()
                                    GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                    onSubmitChoice(idx)
                                },
                                onJudgeRecite = { outcome ->
                                    haptics.lightTap()
                                    onJudgeRecite(outcome)
                                }
                            )
                        }
                    }
                }

                SherYadetNarePhase.TURN_REVEAL -> {
                    val record = state.lastTurnRecord ?: return@BoxWithConstraints
                    val totalEarned = record.pointsAwarded + record.streakBonusAwarded
                    val (bannerTitle, bannerColor) = when (record.outcome) {
                        SherYadetNareOutcome.CORRECT -> "آفرین! درست بود" to SherSalonPalette.EmeraldAccent
                        SherYadetNareOutcome.CORRECT_WITH_HINT -> "درست با راهنمایی" to SherSalonPalette.TurquoiseAccent
                        SherYadetNareOutcome.WRONG_ANSWER -> "پاسخ نادرست" to SherSalonPalette.RubyAccent
                        SherYadetNareOutcome.TIME_EXPIRED -> "پایان زمان" to SherSalonPalette.AmberUrgent
                        SherYadetNareOutcome.SKIPPED -> "یادت رفت!" to SherSalonPalette.RubyAccent
                    }
                    val isPositive = record.outcome.isCorrect

                    var coupletFlipped by remember(record.turnNumber) {
                        mutableStateOf(!animationsEnabled || GamePacingConfig.instantForTests)
                    }
                    LaunchedEffect(record.turnNumber, animationsEnabled) {
                        if (!coupletFlipped) coupletFlipped = true
                    }

                    val revealCard: @Composable (Boolean) -> Unit = { compactCard ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Card3DFlip(
                                isFaceUp = coupletFlipped,
                                flipDurationMs = animationSpeed.scaleDurationMs(480),
                                backContent = {
                                    IlluminatedCoupletCard(
                                        couplet = record.couplet,
                                        firstHemistich = record.couplet.firstHemistichFa,
                                        secondHemistich = record.couplet.secondHemistichFa,
                                        isRevealed = false,
                                        roundNumber = record.roundNumber,
                                        compact = compactCard
                                    )
                                },
                                frontContent = {
                                    IlluminatedCoupletCard(
                                        couplet = record.couplet,
                                        firstHemistich = record.couplet.firstHemistichFa,
                                        secondHemistich = record.couplet.secondHemistichFa,
                                        isRevealed = true,
                                        roundNumber = record.roundNumber,
                                        compact = compactCard
                                    )
                                }
                            )
                            if (totalEarned > 0 && animationsEnabled && !GamePacingConfig.instantForTests) {
                                FloatingDeltaPopup(
                                    text = "+${synBidiIsolate(PersianDigits.format(totalEarned))} امتیاز!",
                                    trigger = "sher_pts_${record.turnNumber}_$totalEarned",
                                    positive = true,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .zIndex(10f)
                                )
                            }
                        }
                    }

                    val revealOutcomePanel: @Composable (Boolean) -> Unit = { compactPanel ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(if (compactPanel) 6.dp else 10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = bannerColor.copy(alpha = 0.20f),
                                border = BorderStroke(1.6.dp, bannerColor),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = if (compactPanel) 8.dp else 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPositive) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = bannerColor,
                                        modifier = Modifier.size(if (compactPanel) 22.dp else 26.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bannerTitle,
                                            style = synTightTextStyle(
                                                MaterialTheme.typography.titleMedium,
                                                if (compactPanel) 14.sp else 16.sp,
                                                20.sp
                                            ),
                                            fontWeight = FontWeight.Black,
                                            color = SherSalonPalette.IvoryCream
                                        )
                                        Text(
                                            text = if (totalEarned > 0) {
                                                "${synBidiIsolate("+${PersianDigits.format(totalEarned)}")} امتیاز" +
                                                    if (record.streakBonusAwarded > 0) {
                                                        " (شامل ${synBidiIsolate("+${PersianDigits.format(record.streakBonusAwarded)}")} زنجیره)"
                                                    } else {
                                                        ""
                                                    }
                                            } else {
                                                "بدون امتیاز در این نوبت"
                                            },
                                            style = synTightTextStyle(
                                                MaterialTheme.typography.bodySmall,
                                                if (compactPanel) 11.sp else 12.5.sp,
                                                16.sp,
                                                tabularNums = true
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = SherSalonPalette.BrassBright
                                        )
                                    }
                                }
                            }

                            if (record.couplet.hintTextFa.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SherSalonPalette.WalnutCardInner,
                                    border = BorderStroke(1.dp, SherSalonPalette.BrassMid.copy(alpha = 0.42f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = record.couplet.hintTextFa,
                                        style = synTightTextStyle(
                                            MaterialTheme.typography.bodySmall,
                                            if (compactPanel) 11.sp else 12.sp,
                                            16.sp
                                        ),
                                        color = SherSalonPalette.TextMutedWarm,
                                        textAlign = TextAlign.Center,
                                        maxLines = if (compactPanel) 2 else 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = if (compactPanel) 7.dp else 10.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    haptics.lightTap()
                                    onNextTurn()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SherSalonPalette.EmeraldAccent,
                                    contentColor = SherSalonPalette.WalnutDeep
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("sher_next_turn_button")
                            ) {
                                Text(
                                    text = "نوبت بعدی",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (isLandscape) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SherSalonTopHudBar(
                                turnNumber = state.turnNumber,
                                totalTurns = totalTurns,
                                modeLabel = state.config.mode.labelFa,
                                turnTitle = "نتیجه نوبت",
                                remainingSec = null,
                                isCompact = true,
                                onExit = {
                                    haptics.lightTap()
                                    onExit()
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(0.50f)) { revealCard(true) }
                                Box(modifier = Modifier.weight(0.50f)) { revealOutcomePanel(true) }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 8.dp else 12.dp)
                        ) {
                            SherSalonTopHudBar(
                                turnNumber = state.turnNumber,
                                totalTurns = totalTurns,
                                modeLabel = state.config.mode.labelFa,
                                turnTitle = "نتیجه نوبت",
                                remainingSec = null,
                                isCompact = isCompactPortrait,
                                onExit = {
                                    haptics.lightTap()
                                    onExit()
                                }
                            )
                            SherYadetNareScoreboardStrip(
                                turnOrder = state.turnOrder,
                                players = state.players,
                                activePlayerId = state.activePlayerId,
                                botPlayerIds = botPlayerIds,
                                compact = isCompactPortrait
                            )
                            revealCard(isCompactPortrait)
                            revealOutcomePanel(isCompactPortrait)
                        }
                    }
                }

                SherYadetNarePhase.MATCH_FINISHED -> {
                    SherSalonVictoryView(
                        state = state,
                        isLandscape = isLandscape,
                        isCompact = isCompactPortrait,
                        onPlayAgain = {
                            haptics.lightTap()
                            onPlayAgain()
                        },
                        onExit = {
                            haptics.lightTap()
                            onExit()
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = revealBannerText != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                .zIndex(18f)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SherSalonPalette.VictoryMid.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, SherSalonPalette.BrassBright),
                modifier = Modifier.testTag("sher_reveal_ceremony_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_poetry_divan_feather),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = revealBannerText?.second.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SherSalonPalette.IvoryCream,
                        maxLines = 1
                    )
                }
            }
        }

        ConfettiCannonOverlay(
            active = isFinished && animationsEnabled && !GamePacingConfig.instantForTests,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(20f)
        )
    }
}

@Composable
private fun SherSalonTopHudBar(
    turnNumber: Int,
    totalTurns: Int,
    modeLabel: String,
    turnTitle: String,
    remainingSec: Int?,
    isCompact: Boolean,
    onExit: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SherSalonPalette.WalnutCard,
        border = BorderStroke(1.2.dp, synBrassBorderBrush()),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = if (isCompact) 0.dp else 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Unsized M3 IconButton (>= 48.dp touch target)
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("sher_exit_top_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "خروج",
                    tint = SherSalonPalette.BrassBright,
                    modifier = Modifier.size(if (isCompact) 20.dp else 22.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SherSalonPalette.PlumCenter,
                border = BorderStroke(1.dp, SherSalonPalette.BrassMid.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = SherSalonPalette.BrassBright,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = synBidiIsolate("${PersianDigits.format(turnNumber)} / ${PersianDigits.format(totalTurns)}"),
                        style = synTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 13.sp, tabularNums = true),
                        fontWeight = FontWeight.ExtraBold,
                        color = SherSalonPalette.BrassBright
                    )
                }
            }

            Text(
                text = turnTitle,
                style = synTightTextStyle(
                    MaterialTheme.typography.labelMedium,
                    if (isCompact) 11.sp else 12.5.sp,
                    15.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = SherSalonPalette.IvoryCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                textAlign = TextAlign.Center
            )

            if (remainingSec != null) {
                val urgent = remainingSec <= 7
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (urgent) SherSalonPalette.RubyDeep else SherSalonPalette.ObsidianDeck,
                    border = BorderStroke(
                        1.dp,
                        if (urgent) SherSalonPalette.RubyBright else SherSalonPalette.TurquoiseAccent.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = synBidiIsolate("${PersianDigits.format(remainingSec)}ث"),
                        style = synTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 13.sp, tabularNums = true),
                        fontWeight = FontWeight.Black,
                        color = if (urgent) SherSalonPalette.IvoryCream else SherSalonPalette.TurquoiseAccent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SherSalonPalette.BrassMid.copy(alpha = 0.14f),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = modeLabel,
                        style = synTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 12.sp),
                        color = SherSalonPalette.BrassBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SherAnswerControlsSection(
    state: SherYadetNareState,
    prompt: com.example.game.sheryadetnare.SherYadetNarePrompt,
    localPlayerId: PlayerId?,
    canActThisTurn: Boolean,
    isActiveBot: Boolean,
    hintsRemaining: Int,
    canUseHint: Boolean,
    useGridLayout: Boolean,
    compact: Boolean,
    onUseHint: () -> Unit,
    onSubmitChoice: (Int) -> Unit,
    onJudgeRecite: (ReciteJudgeOutcome) -> Unit,
) {
    if (state.config.mode == SherYadetNareMode.MISSING_WORD_CHOICE) {
        OutlinedButton(
            onClick = onUseHint,
            enabled = canUseHint,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("sher_use_hint_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.3.dp,
                if (canUseHint) SherSalonPalette.BrassBright else SherSalonPalette.BrassMid.copy(alpha = 0.28f)
            )
        ) {
            Icon(
                imageVector = Icons.Filled.TipsAndUpdates,
                contentDescription = null,
                tint = if (canUseHint) SherSalonPalette.BrassBright else SherSalonPalette.TextMutedWarm.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (state.usedHintThisTurn) {
                    "راهنمایی ۵۰/۵۰ فعال شد (${synBidiIsolate("۷۰٪")} امتیاز)"
                } else {
                    "راهنمایی ۵۰/۵۰ (${synBidiIsolate(PersianDigits.format(hintsRemaining))})"
                },
                style = synTightTextStyle(
                    MaterialTheme.typography.labelLarge,
                    if (compact) 11.5.sp else 13.sp,
                    16.sp
                ),
                fontWeight = FontWeight.Bold,
                color = if (canUseHint) SherSalonPalette.BrassBright else SherSalonPalette.TextMutedWarm.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (useGridLayout) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                prompt.optionsFa.chunked(2).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEachIndexed { colIdx, optionText ->
                            val idx = rowIdx * 2 + colIdx
                            val isEliminated = idx in state.eliminatedOptionIndices
                            val enabled = canActThisTurn && !isActiveBot && !isEliminated
                            SherOptionPlate(
                                index = idx,
                                text = optionText,
                                isEliminated = isEliminated,
                                enabled = enabled,
                                compact = true,
                                onClick = { onSubmitChoice(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sher_option_$idx")
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                prompt.optionsFa.forEachIndexed { idx, optionText ->
                    val isEliminated = idx in state.eliminatedOptionIndices
                    val enabled = canActThisTurn && !isActiveBot && !isEliminated
                    SherOptionPlate(
                        index = idx,
                        text = optionText,
                        isEliminated = isEliminated,
                        enabled = enabled,
                        compact = compact,
                        onClick = { onSubmitChoice(idx) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sher_option_$idx")
                    )
                }
            }
        }
    } else {
        // PARTY_RECITE mode
        var showJudgePeek by remember(state.turnNumber) { mutableStateOf(false) }

        OutlinedButton(
            onClick = onUseHint,
            enabled = canUseHint,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("sher_use_hint_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.2.dp,
                if (canUseHint) SherSalonPalette.BrassBright else SherSalonPalette.BrassMid.copy(alpha = 0.28f)
            )
        ) {
            Icon(
                Icons.Filled.TipsAndUpdates,
                contentDescription = null,
                tint = if (canUseHint) SherSalonPalette.BrassBright else SherSalonPalette.TextMutedWarm.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (state.usedHintThisTurn) {
                    "سرنخ ادبی نمایش داده شد (${synBidiIsolate("۷۰٪")} امتیاز)"
                } else {
                    "راهنمایی (${synBidiIsolate(PersianDigits.format(hintsRemaining))})"
                },
                style = synTightTextStyle(MaterialTheme.typography.labelLarge, if (compact) 11.5.sp else 13.sp, 16.sp),
                fontWeight = FontWeight.Bold,
                color = if (canUseHint) SherSalonPalette.BrassBright else SherSalonPalette.TextMutedWarm.copy(alpha = 0.6f)
            )
        }

        if (state.revealedHintTextFa != null || state.revealedFirstLetterFa != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SherSalonPalette.BrassMid.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SherSalonPalette.BrassBright),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    state.revealedFirstLetterFa?.takeIf { it.isNotBlank() }?.let { letter ->
                        Text(
                            text = "حرف نخست: «$letter»",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SherSalonPalette.BrassBright
                        )
                    }
                    state.revealedHintTextFa?.takeIf { it.isNotBlank() }?.let { hint ->
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = SherSalonPalette.IvoryCream
                        )
                    }
                }
            }
        }

        // Collapsed-by-default answer peek for judge/group
        Surface(
            onClick = { showJudgePeek = !showJudgePeek },
            shape = RoundedCornerShape(12.dp),
            color = SherSalonPalette.ObsidianDeck,
            border = BorderStroke(1.2.dp, SherSalonPalette.BrassMid.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("sher_judge_peek_toggle")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (showJudgePeek) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = SherSalonPalette.BrassBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (showJudgePeek) "پنهان‌کردن پاسخ داور" else "نمایش پاسخ برای داور",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SherSalonPalette.BrassBright
                    )
                }
                if (showJudgePeek) {
                    Text(
                        text = "پاسخ درست: «${prompt.couplet.missingPhraseFa}»",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SherSalonPalette.EmeraldBright
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val judgeEnabled = canActThisTurn || (localPlayerId != null && localPlayerId != state.activePlayerId)
            BeveledGameButton(
                text = "درست!",
                onClick = { onJudgeRecite(ReciteJudgeOutcome.CORRECT) },
                enabled = judgeEnabled,
                icon = Icons.Filled.CheckCircle,
                topColor = SherSalonPalette.EmeraldAccent,
                bottomLipColor = SherSalonPalette.EmeraldDeep,
                contentColor = SherSalonPalette.WalnutDeep,
                cornerRadius = 14.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag("sher_judge_correct_button")
            )

            BeveledGameButton(
                text = "خطا! (یادت رفت)",
                onClick = { onJudgeRecite(ReciteJudgeOutcome.FORGOT) },
                enabled = judgeEnabled,
                icon = Icons.Filled.ErrorOutline,
                topColor = SherSalonPalette.RubyAccent,
                bottomLipColor = SherSalonPalette.RubyDeep,
                contentColor = Color.White,
                cornerRadius = 14.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag("sher_judge_forgot_button")
            )
        }
    }
}

@Composable
private fun SherOptionPlate(
    index: Int,
    text: String,
    isEliminated: Boolean,
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
        color = if (isEliminated) {
            SherSalonPalette.WalnutCardInner.copy(alpha = 0.50f)
        } else {
            SherSalonPalette.ObsidianDeck
        },
        border = BorderStroke(
            width = 1.3.dp,
            color = if (isEliminated) {
                Color.White.copy(alpha = 0.14f)
            } else {
                SherSalonPalette.BrassMid.copy(alpha = 0.72f)
            }
        ),
        modifier = modifier.heightIn(min = if (compact) 48.dp else 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 7.dp else 12.dp, vertical = if (compact) 4.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isEliminated) {
                    Color.White.copy(alpha = 0.08f)
                } else {
                    SherSalonPalette.PlumCenter
                },
                border = BorderStroke(
                    1.dp,
                    if (isEliminated) Color.Transparent else SherSalonPalette.BrassBright.copy(alpha = 0.6f)
                )
            ) {
                Text(
                    text = PersianDigits.format(index + 1),
                    style = synTightTextStyle(
                        MaterialTheme.typography.labelLarge,
                        if (compact) 11.sp else 12.5.sp,
                        15.sp,
                        tabularNums = true
                    ),
                    fontWeight = FontWeight.Black,
                    color = if (isEliminated) {
                        SherSalonPalette.TextMutedWarm.copy(alpha = 0.4f)
                    } else {
                        SherSalonPalette.BrassBright
                    },
                    modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 3.dp)
                )
            }
            Text(
                text = text,
                style = synTightTextStyle(
                    MaterialTheme.typography.bodyMedium,
                    if (compact) 11.5.sp else 14.sp,
                    if (compact) 15.sp else 19.sp
                ),
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None,
                color = if (isEliminated) {
                    SherSalonPalette.TextMutedWarm.copy(alpha = 0.40f)
                } else {
                    SherSalonPalette.IvoryCream
                },
                modifier = Modifier.weight(1f)
            )
            if (isEliminated) {
                Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = null,
                    tint = SherSalonPalette.RubyBright.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SherSalonVictoryView(
    state: SherYadetNareState,
    isLandscape: Boolean,
    isCompact: Boolean,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    val winnerNames = state.winningPlayerIds
        .mapNotNull { state.players[it]?.displayName }
        .distinct()
        .joinToString(" و ")
        .ifBlank { "—" }

    val heroCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SherSalonPalette.WalnutCard,
            border = BorderStroke(2.dp, synBrassBorderBrush()),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isCompact || isLandscape) 12.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompact || isLandscape) 6.dp else 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompact || isLandscape) 48.dp else 58.dp)
                        .clip(CircleShape)
                        .background(SherSalonPalette.BrassMid.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = SherSalonPalette.BrassBright,
                        modifier = Modifier.size(if (isCompact || isLandscape) 30.dp else 36.dp)
                    )
                }
                Text(
                    text = if (state.isTie) "مسابقه مساوی شد!" else "قهرمان شب شعر!",
                    style = synTightTextStyle(
                        MaterialTheme.typography.titleMedium,
                        if (isCompact) 14.sp else 16.sp,
                        20.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = SherSalonPalette.EmeraldBright
                )
                Text(
                    text = winnerNames,
                    style = synTightTextStyle(
                        MaterialTheme.typography.headlineSmall,
                        if (isCompact) 18.sp else 22.sp,
                        27.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = SherSalonPalette.BrassBright,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    val actionButtons: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onExit,
                border = BorderStroke(1.4.dp, SherSalonPalette.BrassMid),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("sher_exit_button")
            ) {
                Text(
                    text = "خروج",
                    color = SherSalonPalette.BrassBright,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Button(
                onClick = onPlayAgain,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SherSalonPalette.EmeraldAccent,
                    contentColor = SherSalonPalette.WalnutDeep
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("sher_play_again_button")
            ) {
                Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "دست دوباره",
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }

    val standingsList: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (isCompact || isLandscape) 6.dp else 8.dp)
        ) {
            state.standings.forEach { st ->
                val ps = state.players[st.playerId]
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (st.rank == 1) SherSalonPalette.ObsidianDeck else SherSalonPalette.WalnutCardInner,
                    border = BorderStroke(
                        width = if (st.rank == 1) 1.6.dp else 1.dp,
                        color = if (st.rank == 1) SherSalonPalette.BrassBright else SherSalonPalette.BrassMid.copy(alpha = 0.34f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = if (isCompact || isLandscape) 8.dp else 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = synBidiIsolate("#${PersianDigits.format(st.rank)}"),
                                style = synTightTextStyle(MaterialTheme.typography.titleMedium, 14.sp, 18.sp, tabularNums = true),
                                fontWeight = FontWeight.Black,
                                color = if (st.rank == 1) SherSalonPalette.BrassBright else SherSalonPalette.TextMutedWarm
                            )
                            Column {
                                Text(
                                    text = ps?.displayName ?: st.playerId.value,
                                    style = synTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 17.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = SherSalonPalette.IvoryCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ps != null) {
                                    Text(
                                        text = "درست: ${synBidiIsolate(PersianDigits.format(ps.correctCount))} • زنجیره: ${synBidiIsolate(PersianDigits.format(ps.bestStreak))}",
                                        style = synTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 13.sp, tabularNums = true),
                                        color = SherSalonPalette.TextMutedWarm
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${synBidiIsolate(PersianDigits.format(st.totalScore))} امتیاز",
                            style = synTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 17.sp, tabularNums = true),
                            fontWeight = FontWeight.Black,
                            color = if (st.rank == 1) SherSalonPalette.BrassBright else SherSalonPalette.TurquoiseAccent
                        )
                    }
                }
            }
        }
    }

    if (isLandscape) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .testTag("sher_finished_section"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                heroCard()
                actionButtons()
            }
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
            ) {
                standingsList()
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sher_finished_section"),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                heroCard()
                standingsList()
                Spacer(modifier = Modifier.height(2.dp))
                actionButtons()
            }
        }
    }
}
