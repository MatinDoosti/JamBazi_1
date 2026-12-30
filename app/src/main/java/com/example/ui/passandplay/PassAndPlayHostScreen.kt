package com.example.ui.passandplay

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.TableThemeOverride
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipPhase
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffPhase
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaPhase
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.daberna.DabernaBotAi
import com.example.game.daberna.DabernaConstants
import com.example.game.daberna.DabernaPhase
import com.example.game.kahroba.KahrobaBotAi
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaPhase
import com.example.game.football.FootballConstants
import com.example.game.football.FootballPhase
import com.example.game.chess.ChessConstants
import com.example.game.chess.ChessPhase
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesPhase
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mafia.MafiaConstants
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschPhase
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimePhase
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyRoundPhase
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.tajershahr.TajerTurnPhase
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoPhase
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiPhase
import com.example.session.MatchAwardResolver
import com.example.ui.chaharbarg.ChaharBargDealingPendingScreen
import com.example.ui.chaharbarg.ChaharBargGameplayScreen
import com.example.ui.chaharbarg.ChaharBargResultsScreen
import com.example.ui.components.UnifiedPodiumFloatingTrigger
import com.example.ui.components.UnifiedVictoryPodiumOverlayModal
import com.example.ui.codenames.CodenamesBoardScreen
import com.example.ui.codenames.CodenamesDealingPendingScreen
import com.example.ui.codenames.CodenamesTeamSetupScreen
import com.example.ui.components.AppShellSalonMood
import com.example.ui.components.AppShellSalonPalette
import com.example.ui.components.AppShellSiblingModalOverlay
import com.example.ui.components.AppShellTabletopSurface
import com.example.ui.components.GameQuickGuideSheet
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.shellAccentColor
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellBrassBorderColor
import com.example.ui.components.shellInnerColor
import com.example.ui.components.shellOverlayColor
import com.example.ui.components.shellPanelColor
import com.example.ui.components.shellPrimaryTextColor
import com.example.ui.components.shellSecondaryTextColor
import com.example.ui.components.shellTightTextStyle
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.dotsandboxes.DotsAndBoxesGameplayScreen
import com.example.ui.dotsandboxes.DotsAndBoxesResultsScreen
import com.example.ui.sheryadetnare.SherYadetNareGameplayScreen
import com.example.ui.tajershahr.TajerShahrGameplayScreen
import com.example.ui.battleship.BattleshipGameplayScreen
import com.example.ui.bluff.BluffGameplayScreen
import com.example.ui.trivia.TriviaGameplayScreen
import com.example.ui.golyapooch.GolYaPoochGameplayScreen
import com.example.ui.daberna.DabernaGameplayScreen
import com.example.ui.kahroba.KahrobaGameplayScreen
import com.example.ui.football.FootballGameplayScreen
import com.example.ui.chess.ChessGameplayScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.ui.haftkhabis.HaftKhabisDealingPendingScreen
import com.example.ui.haftkhabis.HaftKhabisGameplayScreen
import com.example.ui.haftkhabis.HaftKhabisResultsScreen
import com.example.ui.home.PASS_AND_PLAY_GAME_OPTIONS
import com.example.ui.khafashi.KhafashiGameplayScreen
import com.example.ui.khafashi.KhafashiResultsScreen
import com.example.ui.mafia.MafiaGameplayAndResultsScreen
import com.example.ui.mafia.narrator.MafiaNarratorScreen
import com.example.game.mafia.narrator.NarratorPhase
import com.example.ui.mensch.MenschGameplayScreen
import com.example.ui.mensch.MenschResultsScreen
import com.example.ui.motion.GamePacingConfig
import com.example.ui.pantomime.PantomimeGameplayScreen
import com.example.ui.snakesandladders.SnakesAndLaddersGameplayScreen
import com.example.ui.session.InGamePreferencesUiState
import com.example.ui.session.InGameQuickSettingsSheet
import com.example.ui.spy.SpyDealingPendingScreen
import com.example.ui.spy.SpyDiscussionScreen
import com.example.ui.spy.SpyRoleRevealScreen
import com.example.ui.spy.SpyRoundRevealAndResultsScreen
import com.example.ui.spy.SpyVotingAndGuessScreen
import com.example.ui.uno.UnoDealingPendingScreen
import com.example.ui.uno.UnoGameplayScreen
import com.example.ui.uno.UnoResultsScreen
import com.example.ui.yogi.YogiGameplayScreen
import com.example.ui.yogi.YogiResultsScreen

/**
 * پرده تمام‌صفحه حفظ حریم خصوصی در حالت «بازی روی یک گوشی» به‌سبک پاکت مُهروموم‌شده
 * چوب گردو و برنج کهنه؛ از دیده‌شدن نقش‌ها و کارت‌های محرمانه جلوگیری می‌کند.
 */
@Composable
fun PassDeviceHandoffOverlay(
    targetPlayerName: String,
    modeLabelFa: String,
    onConfirm: () -> Unit,
    onRequestExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val handleConfirm = {
        haptics.lightTap()
        if (animationsEnabled) {
            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
        }
        onConfirm()
    }
    val titleText = if (modeLabelFa == "پنهان کردن گُل") {
        "گوشی را به $targetPlayerName بدهید تا گل را پنهان کند"
    } else {
        "گوشی را به $targetPlayerName بدهید"
    }

    AppShellTabletopSurface(
        mood = AppShellSalonMood.SEALED_DOSSIER,
        modifier = modifier
            .fillMaxSize()
            .testTag("pnp_handoff_overlay")
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
                val isCompactPortrait = !isLandscape && maxWidth <= 360.dp

                // دکمه خروج امن همواره با لمس ≥48dp در گوشه بالا
                Surface(
                    shape = CircleShape,
                    color = shellPanelColor(),
                    border = BorderStroke(1.dp, shellBrassBorderColor(0.55f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = if (isCompactPortrait) 2.dp else 4.dp)
                ) {
                    IconButton(
                        onClick = onRequestExit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pnp_handoff_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج به خانه",
                            tint = shellPrimaryTextColor().copy(alpha = 0.90f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // کارت پاکت محرمانه
                val cardShape = RoundedCornerShape(if (isCompactPortrait) 22.dp else 26.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isLandscape) 660.dp else 430.dp)
                        .padding(top = if (isLandscape) 0.dp else 52.dp)
                        .verticalScroll(rememberScrollState()),
                    shape = cardShape,
                    color = shellOverlayColor(),
                    contentColor = shellPrimaryTextColor(),
                    border = BorderStroke(1.5.dp, shellBrassBorderBrush(0.92f)),
                    shadowElevation = 18.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithCache {
                                val seamInset = 9.dp.toPx()
                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                                val seamStroke = Stroke(width = 1.dp.toPx(), pathEffect = dashEffect)
                                val topFlapBrush = Brush.verticalGradient(
                                    colors = listOf(
                                        AppShellSalonPalette.BrassMid.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                                onDrawBehind {
                                    drawRect(brush = topFlapBrush, size = Size(size.width, size.height * 0.42f))
                                    if (size.width > seamInset * 4 && size.height > seamInset * 4) {
                                        drawRoundRect(
                                            color = AppShellSalonPalette.BrassBright.copy(alpha = 0.24f),
                                            topLeft = Offset(seamInset, seamInset),
                                            size = Size(size.width - seamInset * 2f, size.height - seamInset * 2f),
                                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                            style = seamStroke
                                        )
                                    }
                                }
                            }
                            .padding(
                                horizontal = if (isCompactPortrait) 18.dp else 26.dp,
                                vertical = if (isLandscape) 22.dp else if (isCompactPortrait) 20.dp else 28.dp
                            )
                    ) {
                        if (isLandscape) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(0.42f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SealedWaxLockMedallion(sizeDp = 64)
                                    SealedModeBadge(modeLabelFa = modeLabelFa)
                                    Text(
                                        text = "مطمئن شوید کسی به صفحه نگاه نمی‌کند",
                                        style = shellTightTextStyle(
                                            MaterialTheme.typography.bodySmall,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp
                                        ),
                                        color = shellSecondaryTextColor(),
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(132.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    shellBrassBorderColor(0.55f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )

                                Column(
                                    modifier = Modifier.weight(0.58f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = titleText,
                                        style = shellTightTextStyle(
                                            MaterialTheme.typography.headlineSmall,
                                            fontSize = 21.sp,
                                            lineHeight = 29.sp
                                        ),
                                        fontWeight = FontWeight.Black,
                                        color = shellPrimaryTextColor(),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("pnp_handoff_title")
                                    )
                                    SealedRevealBrassButton(
                                        targetPlayerName = targetPlayerName,
                                        onClick = handleConfirm
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 12.dp else 16.dp)
                            ) {
                                SealedWaxLockMedallion(sizeDp = if (isCompactPortrait) 58 else 70)
                                SealedModeBadge(modeLabelFa = modeLabelFa)
                                Text(
                                    text = titleText,
                                    style = shellTightTextStyle(
                                        MaterialTheme.typography.headlineSmall,
                                        fontSize = if (isCompactPortrait) 19.sp else 22.sp,
                                        lineHeight = if (isCompactPortrait) 26.sp else 30.sp
                                    ),
                                    fontWeight = FontWeight.Black,
                                    color = shellPrimaryTextColor(),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("pnp_handoff_title")
                                )
                                Text(
                                    text = "مطمئن شوید کسی به صفحه نگاه نمی‌کند",
                                    style = shellTightTextStyle(
                                        MaterialTheme.typography.bodyMedium,
                                        fontSize = if (isCompactPortrait) 12.sp else 13.5.sp,
                                        lineHeight = if (isCompactPortrait) 18.sp else 20.sp
                                    ),
                                    color = shellSecondaryTextColor(),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(if (isCompactPortrait) 2.dp else 4.dp))
                                SealedRevealBrassButton(
                                    targetPlayerName = targetPlayerName,
                                    onClick = handleConfirm
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SealedWaxLockMedallion(sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AppShellSalonPalette.CrimsonSealTop,
                        AppShellSalonPalette.CrimsonSealDeep
                    )
                ),
                shape = CircleShape
            )
            .border(
                width = 2.dp,
                brush = shellBrassBorderBrush(0.95f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = AppShellSalonPalette.BrassBright,
            modifier = Modifier.size((sizeDp * 0.48f).dp)
        )
    }
}

@Composable
private fun SealedModeBadge(modeLabelFa: String) {
    Surface(
        shape = CircleShape,
        color = shellInnerColor(),
        border = BorderStroke(1.dp, shellBrassBorderColor(0.65f))
    ) {
        Text(
            text = modeLabelFa,
            style = shellTightTextStyle(
                MaterialTheme.typography.labelMedium,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            ),
            fontWeight = FontWeight.Bold,
            color = shellAccentColor(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun SealedRevealBrassButton(
    targetPlayerName: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("pnp_handoff_confirm_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppShellSalonPalette.BrassMid,
            contentColor = AppShellSalonPalette.WalnutDeep
        ),
        border = BorderStroke(1.dp, AppShellSalonPalette.BrassBright.copy(alpha = 0.90f)),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Visibility,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "من $targetPlayerName هستم — ادامه",
            style = shellTightTextStyle(
                MaterialTheme.typography.titleSmall,
                fontSize = 14.sp,
                lineHeight = 19.sp
            ),
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * میزبان اصلی حالت «بازی روی یک گوشی» (Pass-and-Play).
 * هنگامی که [PassAndPlayUiState.pendingPrivacyHandoffForPlayerId] مقدار دارد،
 * فقط [PassDeviceHandoffOverlay] رندر می‌شود تا هیچ اطلاعات محرمانه‌ای در درخت Compose قرار نگیرد.
 */
@Composable
fun PassAndPlayHostScreen(
    uiState: PassAndPlayUiState,
    controller: PassAndPlaySessionController,
    onExitToHome: () -> Unit,
    modifier: Modifier = Modifier,
    inGamePreferences: InGamePreferencesUiState = InGamePreferencesUiState(),
    onAnimationSpeedSelected: (GameAnimationSpeed) -> Unit = {},
    onSoundEffectsToggled: (Boolean) -> Unit = {},
    onHapticsToggled: (Boolean) -> Unit = {},
    onTabletopAnimationsToggled: (Boolean) -> Unit = {},
    onCardBackStyleSelected: (CardBackStyle) -> Unit = {},
    onChaharBargTableStyleSelected: (ChaharBargTableStyle) -> Unit = {},
    onTableThemeOverrideSelected: (TableThemeOverride) -> Unit = {},
    onCardBackThemeSelected: (GlobalCardBackTheme) -> Unit = {},
    onLargeCardModeToggled: (Boolean) -> Unit = {},
    isTournamentLeg: Boolean = false,
    tournamentLegBadgeFa: String? = null
) {
    var showExitConfirm by remember { mutableStateOf(false) }
    var isQuickSettingsOpen by remember { mutableStateOf(false) }
    var isQuickGuideOpen by remember { mutableStateOf(false) }
    var isSnakesAnimating by remember { mutableStateOf(false) }
    var isTajerAnimating by remember { mutableStateOf(false) }
    var isChessBotThinking by remember { mutableStateOf(false) }
    var isBattleshipBotThinking by remember { mutableStateOf(false) }
    var isFootballBotThinking by remember { mutableStateOf(false) }
    var isFootballAnimating by remember { mutableStateOf(false) }
    val activeAnimSpeed = inGamePreferences.animationSpeed
    val requestExit = { showExitConfirm = true }
    val gameTitleFa = remember(uiState.gameId) {
        PASS_AND_PLAY_GAME_OPTIONS.firstOrNull { it.gameId == uiState.gameId }?.titleFa ?: uiState.gameId
    }

    BackHandler { showExitConfirm = true }

    val pendingPlayerId = uiState.pendingPrivacyHandoffForPlayerId
    val isTimedPassAndPlayGame = uiState.gameId == MafiaConstants.GAME_ID ||
        uiState.gameId == SpyConstants.GAME_ID ||
        uiState.gameId == PantomimeConstants.GAME_ID ||
        uiState.gameId == SherYadetNareConstants.GAME_ID ||
        uiState.gameId == ChessConstants.GAME_ID ||
        uiState.gameId == BattleshipConstants.GAME_ID ||
        uiState.gameId == FootballConstants.GAME_ID
    val isTimerRunning = isTimedPassAndPlayGame && !uiState.isMatchFinished && pendingPlayerId == null
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, isTimerRunning, uiState.gameId, controller) {
        if (!isTimerRunning) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastTickMs = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(1_000L)
                val nowMs = SystemClock.elapsedRealtime()
                val deltaMs = (nowMs - lastTickMs).coerceAtLeast(0L)
                lastTickMs = nowMs
                if (deltaMs > 0L) {
                    controller.tickLogicalClock(deltaMs)
                }
            }
        }
    }

    val isSnakesBotTurn = uiState.gameId == SnakesAndLaddersConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !uiState.isMatchFinished &&
        !isSnakesAnimating &&
        uiState.activePlayerId in uiState.botPlayerIds
    LaunchedEffect(
        lifecycleOwner,
        isSnakesBotTurn,
        activeAnimSpeed,
        uiState.snapshot.activeSnakesAndLaddersState?.turnNumber,
        uiState.snapshot.activeSnakesAndLaddersState?.rngStep,
        uiState.snapshot.activeSnakesAndLaddersState?.phase,
        controller
    ) {
        if (!isSnakesBotTurn) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(GamePacingConfig.botBaseThinkDelayMs(activeAnimSpeed))
            controller.stepSnakesAndLaddersBotTurn()
        }
    }

    val sherStateForBot = uiState.snapshot.activeSherYadetNareState
    val isSherBotTurn = uiState.gameId == SherYadetNareConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !uiState.isMatchFinished &&
        sherStateForBot != null &&
        when (sherStateForBot.phase) {
            SherYadetNarePhase.AWAITING_ANSWER -> sherStateForBot.activePlayerId in uiState.botPlayerIds
            SherYadetNarePhase.TURN_REVEAL -> sherStateForBot.lastTurnRecord?.actorPlayerId in uiState.botPlayerIds
            SherYadetNarePhase.MATCH_FINISHED -> false
        }
    LaunchedEffect(
        lifecycleOwner,
        isSherBotTurn,
        activeAnimSpeed,
        sherStateForBot?.turnNumber,
        sherStateForBot?.phase,
        sherStateForBot?.usedHintThisTurn,
        controller
    ) {
        if (!isSherBotTurn) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(GamePacingConfig.botBaseThinkDelayMs(activeAnimSpeed))
            controller.stepSherYadetNareBotTurn()
        }
    }

    val tajerStateForBot = uiState.snapshot.activeTajerShahrState
    val isTajerBotTurn = uiState.gameId == TajerShahrConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !uiState.isMatchFinished &&
        !isTajerAnimating &&
        tajerStateForBot != null &&
        tajerStateForBot.actingPlayerId?.let { pid -> uiState.botPlayerIds.any { it.value == pid } } == true
    LaunchedEffect(
        lifecycleOwner,
        isTajerBotTurn,
        activeAnimSpeed,
        tajerStateForBot?.turnNumber,
        tajerStateForBot?.phase,
        tajerStateForBot?.actingPlayerId,
        tajerStateForBot?.pendingAuction,
        tajerStateForBot?.pendingTrade,
        tajerStateForBot?.activePlayer?.cash,
        tajerStateForBot?.activePlayer?.position,
        tajerStateForBot?.activePlayer?.inJail,
        tajerStateForBot?.pendingDebt,
        controller
    ) {
        if (!isTajerBotTurn) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val botWaitMs = if (tajerStateForBot.phase == TajerTurnPhase.AWAITING_ROLL) {
                GamePacingConfig.botBaseThinkDelayMs(activeAnimSpeed)
            } else {
                GamePacingConfig.botPostActionPauseMs(activeAnimSpeed)
            }
            delay(botWaitMs)
            controller.stepTajerShahrBotTurn()
        }
    }

    val chessStateForBot = uiState.snapshot.activeChessState
    val isChessBotTurn = uiState.gameId == ChessConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !uiState.isMatchFinished &&
        chessStateForBot != null &&
        chessStateForBot.activePlayerId in uiState.botPlayerIds
    LaunchedEffect(
        lifecycleOwner,
        isChessBotTurn,
        activeAnimSpeed,
        chessStateForBot?.moveSequenceNumber,
        chessStateForBot?.phase,
        controller
    ) {
        if (!isChessBotTurn) {
            isChessBotThinking = false
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            isChessBotThinking = true
            try {
                val startMs = SystemClock.elapsedRealtime()
                val minThinkMs = GamePacingConfig.botBaseThinkDelayMs(activeAnimSpeed)
                val botMove = withContext(Dispatchers.Default) {
                    controller.computeChessBotMove(maxTimeMs = 1_050L)
                }
                val spentMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
                if (minThinkMs > spentMs) {
                    delay(minThinkMs - spentMs)
                }
                if (botMove != null) {
                    controller.applyChessBotMove(botMove, elapsedMs = spentMs)
                }
            } finally {
                isChessBotThinking = false
            }
        }
    }

    val battleshipStateForBot = uiState.snapshot.activeBattleshipState
    val isBattleshipBotTurn = uiState.gameId == BattleshipConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !isQuickSettingsOpen &&
        battleshipStateForBot != null &&
        battleshipStateForBot.phase == BattleshipPhase.BATTLE &&
        battleshipStateForBot.activePlayerId in uiState.botPlayerIds
    LaunchedEffect(
        isBattleshipBotTurn,
        battleshipStateForBot?.sequenceNumber,
        battleshipStateForBot?.phase
    ) {
        if (!isBattleshipBotTurn) {
            isBattleshipBotThinking = false
            return@LaunchedEffect
        }
        isBattleshipBotThinking = true
        try {
            val thinkMs = GamePacingConfig.botBaseThinkDelayMs(activeAnimSpeed)
            if (thinkMs > 0L) delay(thinkMs)
            controller.stepBattleshipBotTurn()
        } finally {
            isBattleshipBotThinking = false
        }
    }

    val footballStateForBot = uiState.snapshot.activeFootballState
    val isFootballBotTurn = uiState.gameId == FootballConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !isQuickSettingsOpen &&
        !isFootballAnimating &&
        footballStateForBot != null &&
        footballStateForBot.phase == FootballPhase.PLAYING &&
        footballStateForBot.activePlayerId in uiState.botPlayerIds
    LaunchedEffect(
        isFootballBotTurn,
        footballStateForBot?.sequenceNumber,
        footballStateForBot?.phase
    ) {
        if (!isFootballBotTurn) {
            isFootballBotThinking = false
            return@LaunchedEffect
        }
        isFootballBotThinking = true
        try {
            val thinkMs = GamePacingConfig.botBaseThinkDelayMs(activeAnimSpeed)
            if (thinkMs > 0L) delay(thinkMs)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                // Compute physics rollout on Default dispatcher so UI thread stays 60fps
                controller.stepFootballBotTurn()
            }
        } finally {
            isFootballBotThinking = false
        }
    }

    val bluffStateForLoop = uiState.snapshot.activeBluffState
    val isBluffBotTurn = uiState.gameId == BluffConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !isQuickSettingsOpen &&
        !isQuickGuideOpen &&
        bluffStateForLoop != null &&
        (bluffStateForLoop.phase == BluffPhase.PLAYING || bluffStateForLoop.phase == BluffPhase.FINAL_CHALLENGE) &&
        bluffStateForLoop.activePlayerId in uiState.botPlayerIds
    val bluffAnimSpeed = com.example.ui.components.LocalGameAnimationSpeed.current
    LaunchedEffect(
        isBluffBotTurn,
        bluffStateForLoop?.sequenceNumber,
        bluffStateForLoop?.phase,
        bluffAnimSpeed
    ) {
        if (!isBluffBotTurn) return@LaunchedEffect
        val thinkDelay = com.example.ui.motion.GamePacingConfig.botBaseThinkDelayMs(bluffAnimSpeed)
        if (thinkDelay > 0L) delay(thinkDelay)
        controller.stepBluffBotTurn()
    }

    val isBluffRevealPending = uiState.gameId == BluffConstants.GAME_ID &&
        !isQuickSettingsOpen &&
        !isQuickGuideOpen &&
        bluffStateForLoop?.phase == BluffPhase.CHALLENGE_REVEAL
    LaunchedEffect(isBluffRevealPending, bluffStateForLoop?.sequenceNumber) {
        if (!isBluffRevealPending) return@LaunchedEffect
        val holdMs = if (com.example.ui.motion.GamePacingConfig.instantForTests) 0L else 2_900L
        if (holdMs > 0L) delay(holdMs)
        controller.acknowledgeBluffReveal()
    }

    val golYaPoochStateForLoop = uiState.snapshot.activeGolYaPoochState
    val isGolYaPoochBotTurn = uiState.gameId == GolYaPoochConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !isQuickSettingsOpen &&
        !isQuickGuideOpen &&
        golYaPoochStateForLoop != null &&
        ((golYaPoochStateForLoop.phase == GolYaPoochPhase.HIDING && golYaPoochStateForLoop.hiderPlayerId in uiState.botPlayerIds) ||
            (golYaPoochStateForLoop.phase == GolYaPoochPhase.GUESSING && golYaPoochStateForLoop.guesserPlayerId in uiState.botPlayerIds))
    val golYaPoochAnimSpeed = com.example.ui.components.LocalGameAnimationSpeed.current
    LaunchedEffect(
        isGolYaPoochBotTurn,
        golYaPoochStateForLoop?.sequenceNumber,
        golYaPoochStateForLoop?.phase,
        golYaPoochAnimSpeed
    ) {
        if (!isGolYaPoochBotTurn) return@LaunchedEffect
        val thinkDelay = com.example.ui.motion.GamePacingConfig.botBaseThinkDelayMs(golYaPoochAnimSpeed)
        if (thinkDelay > 0L) delay(thinkDelay)
        controller.stepGolYaPoochBotTurn()
    }

    val dabernaStateForLoop = uiState.snapshot.activeDabernaState
    val isDabernaAutoRunning = uiState.gameId == DabernaConstants.GAME_ID &&
        !isQuickSettingsOpen &&
        !isQuickGuideOpen &&
        dabernaStateForLoop != null &&
        dabernaStateForLoop.phase != DabernaPhase.MATCH_FINISHED &&
        dabernaStateForLoop.autoDrawEnabled &&
        dabernaStateForLoop.remainingTilesCount > 0
    val dabernaAnimSpeed = com.example.ui.components.LocalGameAnimationSpeed.current
    LaunchedEffect(
        isDabernaAutoRunning,
        dabernaStateForLoop?.drawnNumbers?.size,
        dabernaAnimSpeed
    ) {
        if (!isDabernaAutoRunning) return@LaunchedEffect
        val interval = if (dabernaStateForLoop.drawnNumbers.isEmpty()) {
            if (com.example.ui.motion.GamePacingConfig.instantForTests) 0L else 900L
        } else {
            DabernaBotAi.drawIntervalMs(dabernaAnimSpeed)
        }
        if (interval > 0L) delay(interval)
        controller.drawDabernaTile()
    }

    val isDabernaBotActive = uiState.gameId == DabernaConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !isQuickSettingsOpen &&
        !isQuickGuideOpen &&
        dabernaStateForLoop != null &&
        dabernaStateForLoop.phase == DabernaPhase.PLAYING &&
        dabernaStateForLoop.autoDrawEnabled
    LaunchedEffect(
        isDabernaBotActive,
        dabernaStateForLoop?.sequenceNumber,
        dabernaAnimSpeed
    ) {
        if (!isDabernaBotActive) return@LaunchedEffect
        val delayMs = DabernaBotAi.markReactionDelayMs(
            difficulty = com.example.domain.model.BotDifficulty.MEDIUM,
            speed = dabernaAnimSpeed
        )
        if (delayMs > 0L) delay(delayMs)
        controller.stepDabernaBotActions()
    }

    val kahrobaStateForLoop = uiState.snapshot.activeKahrobaState
    val isKahrobaBotTurn = uiState.gameId == KahrobaConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !isQuickSettingsOpen &&
        !isQuickGuideOpen &&
        kahrobaStateForLoop != null &&
        kahrobaStateForLoop.phase == KahrobaPhase.PLAYING &&
        kahrobaStateForLoop.activePlayerId != null &&
        kahrobaStateForLoop.activePlayerId in uiState.botPlayerIds
    val kahrobaAnimSpeed = com.example.ui.components.LocalGameAnimationSpeed.current
    LaunchedEffect(
        isKahrobaBotTurn,
        kahrobaStateForLoop?.sequenceNumber,
        kahrobaStateForLoop?.subPhase,
        kahrobaStateForLoop?.activePlayerId,
        kahrobaAnimSpeed
    ) {
        if (!isKahrobaBotTurn) return@LaunchedEffect
        val delayMs = KahrobaBotAi.turnThinkDelayMs(
            difficulty = com.example.domain.model.BotDifficulty.MEDIUM,
            speed = kahrobaAnimSpeed
        )
        if (delayMs > 0L) delay(delayMs)
        controller.stepKahrobaBotTurn()
    }

    val triviaStateForLoop = uiState.snapshot.activeTriviaState
    val isTriviaBotCategoryTurn = uiState.gameId == TriviaConstants.GAME_ID &&
        uiState.isSoloAiMode &&
        !isQuickSettingsOpen &&
        !isQuickGuideOpen &&
        triviaStateForLoop?.phase == TriviaPhase.CATEGORY_SELECTION &&
        triviaStateForLoop.categoryPickerPlayerId in uiState.botPlayerIds
    LaunchedEffect(isTriviaBotCategoryTurn, triviaStateForLoop?.currentQuestionIndex) {
        if (!isTriviaBotCategoryTurn) return@LaunchedEffect
        val delayMs = if (com.example.ui.motion.GamePacingConfig.instantForTests) 0L else 950L
        if (delayMs > 0L) delay(delayMs)
        controller.stepTriviaBotCategoryIfNeeded()
    }

    AnimatedContent(
        targetState = pendingPlayerId != null,
        transitionSpec = {
            if (targetState) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn() togetherWith fadeOut()
            }
        },
        label = "pnp_privacy_switch",
        modifier = modifier.fillMaxSize()
    ) { isPrivacyLocked ->
        if (isPrivacyLocked) {
            PassDeviceHandoffOverlay(
                targetPlayerName = uiState.pendingPrivacyPlayerName ?: uiState.activePlayerName,
                modeLabelFa = uiState.modeLabelFa,
                onConfirm = controller::confirmPrivacyHandoff,
                onRequestExit = requestExit
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("pnp_host_screen")
            ) {
                if (uiState.gameId != ChessConstants.GAME_ID && uiState.gameId != BattleshipConstants.GAME_ID && uiState.gameId != FootballConstants.GAME_ID && uiState.gameId != BluffConstants.GAME_ID && uiState.gameId != TriviaConstants.GAME_ID && uiState.gameId != GolYaPoochConstants.GAME_ID && uiState.gameId != DabernaConstants.GAME_ID && uiState.gameId != KahrobaConstants.GAME_ID && uiState.gameId != TajerShahrConstants.GAME_ID) {
                    PassAndPlayTurnStrip(
                        gameTitleFa = gameTitleFa,
                        activePlayerName = uiState.activePlayerName,
                        modeLabelFa = uiState.modeLabelFa,
                        showsQuickSwitcher = uiState.showsQuickPlayerSwitcher,
                        switchablePlayerIds = uiState.switchablePlayerIds,
                        activePlayerId = uiState.activePlayerId,
                        playerNames = uiState.playerNames,
                        onSelectPlayer = controller::selectActivePlayer,
                        onOpenQuickSettings = { isQuickSettingsOpen = true },
                        onRequestExit = requestExit,
                        tournamentLegBadgeFa = if (isTournamentLeg) tournamentLegBadgeFa else null
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val pnpPodiumPayload = remember(uiState.snapshot, uiState.isMatchFinished, uiState.playerNames) {
                        if (uiState.isMatchFinished) {
                            MatchAwardResolver.extractPodiumPayload(uiState.snapshot, uiState.playerNames)
                        } else {
                            null
                        }
                    }
                    var showPnpPodium by remember(uiState.gameId, uiState.isMatchFinished) { mutableStateOf(false) }

                    PassAndPlayGameContent(
                        uiState = uiState,
                        controller = controller,
                        onExitToHome = onExitToHome,
                        onRequestExit = requestExit,
                        onSnakesAnimationBusyChanged = { isSnakesAnimating = it },
                        onTajerAnimationBusyChanged = { isTajerAnimating = it },
                        isChessBotThinking = isChessBotThinking,
                        isBattleshipBotThinking = isBattleshipBotThinking,
                        isFootballBotThinking = isFootballBotThinking,
                        onFootballAnimationBusyChanged = { isFootballAnimating = it },
                        onOpenGuide = { isQuickGuideOpen = true },
                        onOpenQuickSettings = { isQuickSettingsOpen = true },
                        soundEffectsEnabled = inGamePreferences.soundEffectsEnabled,
                        onToggleSound = { onSoundEffectsToggled(!inGamePreferences.soundEffectsEnabled) }
                    )

                    UnifiedPodiumFloatingTrigger(
                        visible = pnpPodiumPayload != null && !showPnpPodium,
                        onClick = { showPnpPodium = true }
                    )

                    if (showPnpPodium && pnpPodiumPayload != null) {
                        UnifiedVictoryPodiumOverlayModal(
                            payload = pnpPodiumPayload,
                            returnButtonLabelFa = if (isTournamentLeg) "بازگشت به جدول جام" else "بازگشت به خانه",
                            onRematch = null,
                            onReturnToLobby = onExitToHome,
                            onDismiss = { showPnpPodium = false }
                        )
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AppShellSiblingModalOverlay(
            onDismiss = { showExitConfirm = false },
            testTag = "pnp_exit_dialog"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isTournamentLeg) "بازگشت به جدول جام؟" else "خروج از دورهمی تک‌گوشی؟",
                    style = shellTightTextStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Black,
                    color = shellPrimaryTextColor()
                )
                Text(
                    text = if (isTournamentLeg && uiState.isMatchFinished) {
                        "برای ثبت نتیجه این مرحله در جدول «جام دورهمی»، بازگردید."
                    } else if (isTournamentLeg) {
                        "با خروج پیش از پایان بازی، این مرحله بدون تغییر در جدول جام باقی می‌ماند."
                    } else {
                        "با خروج، پیشرفت این دست ذخیره نمی‌شود و به صفحه خانه بازمی‌گردید."
                    },
                    style = shellTightTextStyle(MaterialTheme.typography.bodyMedium, lineHeight = 20.sp),
                    color = shellSecondaryTextColor()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = { showExitConfirm = false },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = shellSecondaryTextColor()
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("ادامه بازی", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            showExitConfirm = false
                            onExitToHome()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTournamentLeg && uiState.isMatchFinished) {
                                AppShellSalonPalette.BrassMid
                            } else {
                                AppShellSalonPalette.CrimsonSealTop
                            },
                            contentColor = if (isTournamentLeg && uiState.isMatchFinished) {
                                AppShellSalonPalette.WalnutDeep
                            } else {
                                AppShellSalonPalette.IvoryText
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pnp_exit_confirm_button")
                    ) {
                        Text(
                            text = if (isTournamentLeg) "بازگشت به جدول جام" else "خروج به خانه",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (isQuickSettingsOpen) {
        InGameQuickSettingsSheet(
            gameId = uiState.gameId,
            prefs = inGamePreferences,
            showBotDifficulty = false,
            onAnimationSpeedSelected = onAnimationSpeedSelected,
            onSoundEffectsToggled = onSoundEffectsToggled,
            onHapticsToggled = onHapticsToggled,
            onTabletopAnimationsToggled = onTabletopAnimationsToggled,
            onCardBackStyleSelected = onCardBackStyleSelected,
            onChaharBargTableStyleSelected = onChaharBargTableStyleSelected,
            onTableThemeOverrideSelected = onTableThemeOverrideSelected,
            onCardBackThemeSelected = onCardBackThemeSelected,
            onLargeCardModeToggled = onLargeCardModeToggled,
            onOpenQuickGuide = {
                isQuickSettingsOpen = false
                isQuickGuideOpen = true
            },
            onDismiss = { isQuickSettingsOpen = false }
        )
    }

    if (isQuickGuideOpen) {
        GameQuickGuideSheet(
            gameId = uiState.gameId,
            onDismiss = { isQuickGuideOpen = false }
        )
    }
}

@Composable
private fun PassAndPlayTurnStrip(
    gameTitleFa: String,
    activePlayerName: String,
    modeLabelFa: String,
    showsQuickSwitcher: Boolean,
    switchablePlayerIds: List<com.example.governance.PlayerId>,
    activePlayerId: com.example.governance.PlayerId,
    playerNames: Map<com.example.governance.PlayerId, String>,
    onSelectPlayer: (com.example.governance.PlayerId) -> Unit,
    onOpenQuickSettings: () -> Unit,
    onRequestExit: () -> Unit,
    tournamentLegBadgeFa: String? = null
) {
    val isDarkStrip = LocalJamBaziIsDarkTheme.current
    val panelColor = shellPanelColor()
    val innerColor = shellInnerColor()
    val primaryText = shellPrimaryTextColor()
    val secondaryText = shellSecondaryTextColor()
    val accentColor = shellAccentColor()
    Surface(
        color = panelColor,
        contentColor = primaryText,
        border = BorderStroke(1.dp, shellBrassBorderColor(0.35f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pnp_turn_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    Surface(
                        shape = CircleShape,
                        color = innerColor,
                        border = BorderStroke(1.dp, shellBrassBorderColor(0.55f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhoneAndroid,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(16.dp)
                        )
                    }
                    Text(
                        text = gameTitleFa,
                        style = shellTightTextStyle(MaterialTheme.typography.titleSmall),
                        fontWeight = FontWeight.Black,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = innerColor,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = accentColor
                            )
                            Text(
                                text = "$modeLabelFa: $activePlayerName",
                                style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("pnp_active_player_chip")
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenQuickSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("in_game_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "تنظیمات سریع بازی",
                            tint = primaryText.copy(alpha = 0.9f)
                        )
                    }
                    IconButton(
                        onClick = onRequestExit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pnp_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج از بازی",
                            tint = if (isDarkStrip) AppShellSalonPalette.CrimsonAccent else Color(0xFFB3261E)
                        )
                    }
                }
            }

            if (showsQuickSwitcher && switchablePlayerIds.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    switchablePlayerIds.forEach { pid ->
                        val label = playerNames[pid] ?: pid.value
                        val isSelected = pid == activePlayerId
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectPlayer(pid) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = innerColor,
                                labelColor = secondaryText,
                                selectedContainerColor = if (isDarkStrip) AppShellSalonPalette.BrassMid else Color(0xFFB37D16),
                                selectedLabelColor = if (isDarkStrip) AppShellSalonPalette.WalnutDeep else Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = shellBrassBorderColor(0.35f),
                                selectedBorderColor = accentColor
                            ),
                            label = {
                                Text(
                                    text = label,
                                    style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pnp_switch_player_${pid.value}")
                        )
                    }
                }
            }

            if (!tournamentLegBadgeFa.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = innerColor,
                    border = BorderStroke(1.dp, shellBrassBorderColor(0.55f)),
                    modifier = Modifier.testTag("pnp_tournament_leg_badge")
                ) {
                    Text(
                        text = tournamentLegBadgeFa,
                        style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PassAndPlayGameContent(
    uiState: PassAndPlayUiState,
    controller: PassAndPlaySessionController,
    onExitToHome: () -> Unit,
    onRequestExit: () -> Unit,
    onSnakesAnimationBusyChanged: (Boolean) -> Unit = {},
    onTajerAnimationBusyChanged: (Boolean) -> Unit = {},
    isChessBotThinking: Boolean = false,
    isBattleshipBotThinking: Boolean = false,
    isFootballBotThinking: Boolean = false,
    onFootballAnimationBusyChanged: (Boolean) -> Unit = {},
    onOpenGuide: (() -> Unit)? = null,
    onOpenQuickSettings: (() -> Unit)? = null,
    soundEffectsEnabled: Boolean = true,
    onToggleSound: (() -> Unit)? = null
) {
    val snapshot = uiState.snapshot
    val noopBool: (Boolean) -> Unit = {}
    val noop: () -> Unit = {}

    when (uiState.gameId) {
        MenschConstants.GAME_ID -> {
            val state = snapshot.activeMenschState ?: return
            if (state.phase == MenschPhase.MATCH_OVER) {
                MenschResultsScreen(
                    snapshot = snapshot,
                    menschState = state,
                    onReturnToLobby = controller::rematch,
                    onReplaySoloMatch = controller::rematch,
                    onRequestLeaveRoom = onExitToHome
                )
            } else {
                MenschGameplayScreen(
                    snapshot = snapshot,
                    menschState = state,
                    onRollDice = controller::rollMenschDice,
                    onMovePawn = controller::moveMenschPawn,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
            }
        }
        DotsAndBoxesConstants.GAME_ID -> {
            val state = snapshot.activeDotsAndBoxesState ?: return
            if (state.phase == DotsAndBoxesPhase.MATCH_FINISHED) {
                DotsAndBoxesResultsScreen(
                    snapshot = snapshot,
                    dbState = state,
                    onReturnToLobby = controller::rematch,
                    onReplaySoloMatch = controller::rematch,
                    onRequestLeaveRoom = onExitToHome
                )
            } else {
                DotsAndBoxesGameplayScreen(
                    snapshot = snapshot,
                    dbState = state,
                    onClaimEdge = controller::claimDotsAndBoxesEdge,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
            }
        }
        MafiaConstants.GAME_ID -> {
            val narratorState = uiState.activeMafiaNarratorState
            if (narratorState != null) {
                val isFinished = narratorState.phase == NarratorPhase.MATCH_FINISHED
                MafiaNarratorScreen(
                    state = narratorState,
                    timerRemainingSec = uiState.narratorTimerRemainingSec,
                    isTimerRunning = uiState.narratorTimerRunning,
                    errorFa = uiState.errorFa,
                    onConfirmCurrentPlayerSawRole = controller::confirmNarratorCurrentPlayerSawRole,
                    onRecordMafiaTarget = controller::recordNarratorMafiaTarget,
                    onRecordDoctorSave = controller::recordNarratorDoctorSave,
                    onRecordDetectiveQuery = controller::recordNarratorDetectiveQuery,
                    onAdvanceAfterDetective = controller::advanceNarratorAfterDetective,
                    onRecordSniperAction = controller::recordNarratorSniperAction,
                    onProceedFromMorningToDay = controller::proceedNarratorFromMorningToDay,
                    onToggleDiscussionTimer = controller::toggleNarratorDiscussionTimer,
                    onStartDefenseTimerPreset = controller::startNarratorDefenseTimerPreset,
                    onResetDiscussionTimer = controller::resetNarratorDiscussionTimer,
                    onStartDayVoting = controller::startNarratorDayVoting,
                    onAdjustDayVote = controller::adjustNarratorDayVote,
                    onResolveDayElimination = controller::resolveNarratorDayElimination,
                    onRematch = controller::rematch,
                    onExit = if (isFinished) onExitToHome else onRequestExit
                )
            } else {
                val state = snapshot.activeMafiaState ?: return
                MafiaGameplayAndResultsScreen(
                    snapshot = snapshot,
                    mafiaState = state,
                    onAcknowledgeRoleSeen = controller::acknowledgeMafiaRoleSeen,
                    onAdvanceDiscussion = controller::advanceMafiaDiscussion,
                    onCastDayVote = controller::castMafiaDayVote,
                    onFinishDefense = controller::finishMafiaDefense,
                    onCastEliminationVote = controller::castMafiaEliminationVote,
                    onSubmitNightAction = controller::submitMafiaNightAction,
                    onAdvanceMorningReport = controller::advanceMafiaMorningReport,
                    onReturnToLobby = controller::rematch,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
            }
        }
        SpyConstants.GAME_ID -> {
            val state = snapshot.activeSpyState ?: return
            when (state.phase) {
                SpyRoundPhase.DEALING_PENDING -> SpyDealingPendingScreen(
                    snapshot = snapshot,
                    spyState = state,
                    onRequestLeaveRoom = onRequestExit
                )
                SpyRoundPhase.ROLE_REVEAL -> SpyRoleRevealScreen(
                    snapshot = snapshot,
                    spyState = state,
                    onAcknowledgeRoleSeen = controller::acknowledgeSpyRoleSeen,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
                SpyRoundPhase.DISCUSSION -> SpyDiscussionScreen(
                    snapshot = snapshot,
                    spyState = state,
                    onStartAccusationVote = controller::startSpyAccusationVote,
                    onSubmitVoluntarySpyGuess = controller::submitSpyLocationGuess,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit,
                    onSheriffShoot = controller::sheriffShootSpy
                )
                SpyRoundPhase.VOTING, SpyRoundPhase.FINAL_VOTING, SpyRoundPhase.SPY_GUESS -> SpyVotingAndGuessScreen(
                    snapshot = snapshot,
                    spyState = state,
                    onCastVote = controller::castSpyVote,
                    onSubmitLastChanceGuess = controller::submitSpyLocationGuess,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit,
                    onSubmitMrWhiteWordGuess = controller::submitMrWhiteWordGuess
                )
                SpyRoundPhase.ROUND_REVEAL, SpyRoundPhase.MATCH_FINISHED -> SpyRoundRevealAndResultsScreen(
                    snapshot = snapshot,
                    spyState = state,
                    onNextRound = controller::advanceSpyAfterRoundReveal,
                    onReturnToLobby = controller::rematch,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
            }
        }
        KhafashiConstants.GAME_ID -> {
            val state = snapshot.activeKhafashiState ?: return
            if (state.phase == KhafashiPhase.MATCH_FINISHED) {
                KhafashiResultsScreen(
                    snapshot = snapshot,
                    khState = state,
                    onReturnToLobby = controller::rematch,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onExitToHome
                )
            } else {
                KhafashiGameplayScreen(
                    snapshot = snapshot,
                    khState = state,
                    errorFa = uiState.errorFa,
                    onStartCountingRound = controller::startKhafashiCountingRound,
                    onCompleteStep = controller::completeKhafashiCountStep,
                    onReportMistake = controller::reportKhafashiMistake,
                    onConfirmMistake = controller::confirmKhafashiMistake,
                    onDismissMistake = controller::dismissKhafashiMistake,
                    onAcknowledgeNewRule = controller::acknowledgeKhafashiNewRule,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
            }
        }
        YogiConstants.GAME_ID -> {
            val state = snapshot.activeYogiState ?: return
            if (state.phase == YogiPhase.MATCH_FINISHED) {
                YogiResultsScreen(
                    snapshot = snapshot,
                    ygState = state,
                    onReturnToLobby = controller::rematch,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onExitToHome
                )
            } else {
                YogiGameplayScreen(
                    snapshot = snapshot,
                    ygState = state,
                    errorFa = uiState.errorFa,
                    onDrawCard = controller::drawYogiCard,
                    onConfirmPoseAdopted = controller::confirmYogiPoseAdopted,
                    onForfeitPose = controller::forfeitYogiPose,
                    onReportViolation = controller::reportYogiViolation,
                    onConfirmViolation = controller::confirmYogiViolation,
                    onDismissViolation = controller::dismissYogiViolation,
                    onDeclareSharedVictory = controller::declareYogiSharedVictory,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
            }
        }
        CodenamesConstants.GAME_ID -> {
            val state = snapshot.activeCodenamesState ?: return
            when (state.phase) {
                CodenamesPhase.TEAM_SETUP -> CodenamesTeamSetupScreen(
                    snapshot = snapshot,
                    cnState = state,
                    errorFa = uiState.errorFa,
                    onAssignRole = controller::assignCodenamesRole,
                    onAutoAssignTeams = controller::autoAssignCodenamesTeams,
                    onLockTeamsAndDeal = controller::lockCodenamesTeamsAndDeal,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
                CodenamesPhase.DEALING_PENDING -> CodenamesDealingPendingScreen(
                    snapshot = snapshot,
                    cnState = state,
                    onRequestLeaveRoom = onRequestExit
                )
                CodenamesPhase.SPYMASTER_CLUE,
                CodenamesPhase.OPERATIVE_GUESS,
                CodenamesPhase.MATCH_FINISHED -> CodenamesBoardScreen(
                    snapshot = snapshot,
                    cnState = state,
                    errorFa = uiState.errorFa,
                    onSubmitClue = controller::submitCodenamesClue,
                    onToggleSuggestion = controller::toggleCodenamesSuggestion,
                    onConfirmGuess = controller::confirmCodenamesGuess,
                    onEndGuessTurn = controller::endCodenamesGuessTurn,
                    onReturnToLobby = controller::rematch,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = if (state.phase == CodenamesPhase.MATCH_FINISHED) onExitToHome else onRequestExit
                )
            }
        }
        UnoConstants.GAME_ID -> {
            val state = snapshot.activeUnoState ?: return
            when (state.phase) {
                UnoPhase.DEALING_PENDING -> UnoDealingPendingScreen(
                    unoState = state,
                    onRequestLeaveRoom = onRequestExit
                )
                UnoPhase.ROUND_REVEAL_PENDING,
                UnoPhase.ROUND_RESULTS,
                UnoPhase.MATCH_FINISHED -> UnoResultsScreen(
                    snapshot = snapshot,
                    unoState = state,
                    onAdvanceNextRound = controller::advanceUnoNextRound,
                    onReturnToLobby = controller::rematch,
                    onReplaySoloMatch = controller::rematch,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onExitToHome
                )
                UnoPhase.OPENING_WILD_COLOR,
                UnoPhase.PLAYING -> UnoGameplayScreen(
                    snapshot = snapshot,
                    unoState = state,
                    errorFa = uiState.errorFa,
                    onChooseOpeningWildColor = controller::chooseUnoOpeningWildColor,
                    onPlayCard = controller::playUnoCard,
                    onDrawCard = controller::drawUnoCard,
                    onPlayDrawnCard = controller::playUnoDrawnCard,
                    onPassAfterDraw = controller::passUnoAfterDraw,
                    onAcceptPenalty = controller::acceptUnoPenalty,
                    onCallUno = controller::callUno,
                    onCatchForgotUno = controller::catchUnoForgot,
                    onChallengeWildDrawFour = controller::challengeUnoWildDrawFour,
                    onDeclineWildDrawFourChallenge = controller::declineUnoWildDrawFourChallenge,
                    onPlayDiscardAll = controller::playUnoDiscardAll,
                    onChooseColorRouletteColor = controller::chooseUnoColorRouletteColor,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
            }
        }
        HaftKhabisConstants.GAME_ID -> {
            val state = snapshot.activeHaftKhabisState ?: return
            when (state.phase) {
                HaftKhabisPhase.DEALING_PENDING -> HaftKhabisDealingPendingScreen(
                    hkState = state,
                    onRequestLeaveRoom = onRequestExit
                )
                HaftKhabisPhase.ROUND_REVEAL_PENDING,
                HaftKhabisPhase.ROUND_RESULTS,
                HaftKhabisPhase.MATCH_FINISHED -> HaftKhabisResultsScreen(
                    snapshot = snapshot,
                    hkState = state,
                    onAdvanceNextRound = controller::advanceHaftKhabisNextRound,
                    onReturnToLobby = controller::rematch,
                    onReplaySoloMatch = controller::rematch,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onExitToHome
                )
                HaftKhabisPhase.OPENING_SUIT_PICK,
                HaftKhabisPhase.PLAYING -> HaftKhabisGameplayScreen(
                    snapshot = snapshot,
                    hkState = state,
                    errorFa = uiState.errorFa,
                    onChooseOpeningSuit = controller::chooseHaftKhabisOpeningSuit,
                    onPlayCard = controller::playHaftKhabisCard,
                    onDrawCard = controller::drawHaftKhabisCard,
                    onPlayDrawnCard = controller::playHaftKhabisDrawnCard,
                    onPassAfterDraw = controller::passHaftKhabisAfterDraw,
                    onAcceptPenalty = controller::acceptHaftKhabisPenalty,
                    onCallSingleCard = controller::callHaftKhabisSingleCard,
                    onCatchForgotSingleCard = controller::catchHaftKhabisForgotSingleCard,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
            }
        }
        ChaharBargConstants.GAME_ID -> {
            val state = snapshot.activeChaharBargState ?: return
            when (state.phase) {
                ChaharBargPhase.HAND_DEAL_PENDING -> ChaharBargDealingPendingScreen(
                    cbState = state,
                    onRequestLeaveRoom = onRequestExit
                )
                ChaharBargPhase.HAND_RESULTS,
                ChaharBargPhase.MATCH_FINISHED -> ChaharBargResultsScreen(
                    snapshot = snapshot,
                    cbState = state,
                    onAdvanceNextHand = controller::advanceChaharBargNextHand,
                    onReturnToLobby = controller::rematch,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onExitToHome,
                    onReplaySoloMatch = controller::rematch
                )
                ChaharBargPhase.WAVE_DEAL_PENDING,
                ChaharBargPhase.WAVE_ROUBAZ_EXPOSE,
                ChaharBargPhase.PLAYING -> ChaharBargGameplayScreen(
                    snapshot = snapshot,
                    cbState = state,
                    errorFa = uiState.errorFa,
                    onExposeRoubazCard = controller::exposeChaharBargRoubazCard,
                    onPlayCard = controller::playChaharBargCard,
                    onProposeEarlyTermination = noop,
                    onCastEarlyTerminationVote = noopBool,
                    onRequestLeaveRoom = onRequestExit
                )
            }
        }
        PantomimeConstants.GAME_ID -> {
            val state = snapshot.activePantomimeState ?: return
            val isFinished = state.phase == PantomimePhase.MATCH_FINISHED
            PantomimeGameplayScreen(
                state = state,
                localPlayerId = uiState.activePlayerId,
                isSharedDevice = true,
                logicalNowMs = snapshot.currentMonotonicMs,
                onAssignTeam = controller::assignPantomimePlayerToTeam,
                onChangeTeamCount = controller::changePantomimeTeamCount,
                onStartMatch = controller::startPantomimeMatch,
                onSelectCategoryAndDifficulty = controller::selectPantomimeCategoryAndDifficulty,
                onSwapWord = controller::swapPantomimeWord,
                onStartActingTimer = controller::startPantomimeActingTimer,
                onMarkGuessed = controller::markPantomimeWordGuessed,
                onRecordFoul = { controller.recordPantomimeFoul() },
                onSkipTurn = controller::skipPantomimeTurn,
                onNextTurn = controller::advancePantomimeNextTurn,
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit
            )
        }
        SnakesAndLaddersConstants.GAME_ID -> {
            val state = snapshot.activeSnakesAndLaddersState ?: return
            val isFinished = state.phase == SnakesAndLaddersPhase.MATCH_FINISHED
            SnakesAndLaddersGameplayScreen(
                state = state,
                localPlayerId = uiState.playerIds.firstOrNull() ?: uiState.activePlayerId,
                isSharedDevice = !uiState.isSoloAiMode,
                botPlayerIds = uiState.botPlayerIds,
                errorFa = uiState.errorFa,
                onRollDice = controller::rollSnakesAndLaddersDice,
                onChooseSwapTarget = controller::chooseSnakesAndLaddersSwapTarget,
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit,
                onAnimationBusyChanged = onSnakesAnimationBusyChanged
            )
        }
        SherYadetNareConstants.GAME_ID -> {
            val state = snapshot.activeSherYadetNareState ?: return
            val isFinished = state.phase == SherYadetNarePhase.MATCH_FINISHED
            val canAct = !uiState.isSoloAiMode || state.activePlayerId !in uiState.botPlayerIds
            SherYadetNareGameplayScreen(
                state = state,
                logicalNowMs = snapshot.currentMonotonicMs,
                localPlayerId = uiState.playerIds.firstOrNull() ?: uiState.activePlayerId,
                canActThisTurn = canAct,
                botPlayerIds = uiState.botPlayerIds,
                onUseHint = controller::useSherYadetNareHint,
                onSubmitChoice = controller::submitSherYadetNareChoice,
                onJudgeRecite = controller::judgeSherYadetNareRecite,
                onNextTurn = controller::advanceSherYadetNareNextTurn,
                onPlayAgain = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit
            )
        }
        TajerShahrConstants.GAME_ID -> {
            val state = snapshot.activeTajerShahrState ?: return
            val isFinished = state.phase == TajerTurnPhase.MATCH_FINISHED
            val botIdsStr = uiState.botPlayerIds.mapTo(HashSet()) { it.value }
            val canAct = !uiState.isSoloAiMode || state.actingPlayerId !in botIdsStr
            TajerShahrGameplayScreen(
                state = state,
                canActNow = canAct,
                botPlayerIds = botIdsStr,
                errorFa = uiState.errorFa,
                onRollDice = controller::rollTajerShahrDice,
                onBuyProperty = controller::buyTajerShahrProperty,
                onSkipBuyProperty = controller::skipBuyTajerShahrProperty,
                onStartAuction = controller::startTajerShahrAuction,
                onPlaceAuctionBid = controller::placeTajerShahrAuctionBid,
                onPassAuction = controller::passTajerShahrAuction,
                onProposeTrade = controller::proposeTajerShahrTrade,
                onAcceptTrade = controller::acceptTajerShahrTrade,
                onRejectTrade = controller::rejectTajerShahrTrade,
                onCancelTrade = controller::cancelTajerShahrTrade,
                onBuildHouse = controller::buildTajerShahrHouse,
                onSellHouse = controller::sellTajerShahrHouse,
                onMortgageProperty = controller::mortgageTajerShahrProperty,
                onUnmortgageProperty = controller::unmortgageTajerShahrProperty,
                onPayJailFine = controller::payTajerShahrJailFine,
                onUseJailFreeCard = controller::useTajerShahrJailFreeCard,
                onPayDebt = controller::payTajerShahrDebt,
                onDeclareBankruptcy = controller::declareTajerShahrBankruptcy,
                onEndTurn = controller::endTajerShahrTurn,
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit,
                onAnimationBusyChanged = onTajerAnimationBusyChanged
            )
        }
        ChessConstants.GAME_ID -> {
            val state = snapshot.activeChessState ?: return
            val isFinished = state.phase == ChessPhase.MATCH_FINISHED
            val humanId = if (uiState.isSoloAiMode) {
                uiState.playerIds.firstOrNull { it !in uiState.botPlayerIds }
            } else {
                state.activePlayerId
            }
            ChessGameplayScreen(
                state = state,
                localPlayerId = humanId,
                isPassAndPlay = !uiState.isSoloAiMode,
                isSoloAi = uiState.isSoloAiMode,
                isBotThinking = isChessBotThinking,
                canUndo = controller.canUndoChessMove(),
                autoRotateBoard = controller.isChessAutoRotateEnabled,
                onMove = { from, to, promo -> controller.makeChessMove(from, to, promo) },
                onUndo = controller::undoChessMove,
                onResign = controller::resignChess,
                onOfferDraw = controller::offerChessDraw,
                onAcceptDraw = controller::acceptChessDraw,
                onDeclineDraw = controller::declineChessDraw,
                onToggleAutoRotate = controller::toggleChessAutoRotate,
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit
            )
        }
        BattleshipConstants.GAME_ID -> {
            val state = snapshot.activeBattleshipState ?: return
            val isFinished = state.phase == BattleshipPhase.MATCH_FINISHED
            val viewerId = if (uiState.isSoloAiMode) {
                uiState.playerIds.firstOrNull { it !in uiState.botPlayerIds }
            } else {
                uiState.activePlayerId
            }
            BattleshipGameplayScreen(
                state = state,
                localPlayerId = viewerId,
                isPassAndPlay = !uiState.isSoloAiMode,
                isSoloAi = uiState.isSoloAiMode,
                isBotThinking = isBattleshipBotThinking,
                onSubmitPlacement = controller::submitBattleshipPlacement,
                onFireShot = controller::fireBattleshipShot,
                onFireSalvo = controller::fireBattleshipSalvo,
                onUseSonar = controller::useBattleshipSonar,
                onResign = controller::resignBattleship,
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit
            )
        }
        FootballConstants.GAME_ID -> {
            val state = snapshot.activeFootballState ?: return
            val isFinished = state.phase == FootballPhase.MATCH_FINISHED
            val viewerId = if (uiState.isSoloAiMode) {
                uiState.playerIds.firstOrNull { it !in uiState.botPlayerIds }
            } else {
                uiState.activePlayerId
            }
            FootballGameplayScreen(
                state = state,
                localPlayerId = viewerId,
                isPassAndPlay = !uiState.isSoloAiMode,
                isSoloAi = uiState.isSoloAiMode,
                isBotThinking = isFootballBotThinking,
                onFlickShot = { capIdx, qx, qy ->
                    controller.flickFootballShot(capIdx, qx, qy)
                },
                onResign = controller::resignFootball,
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit,
                onPlaybackBusyChanged = onFootballAnimationBusyChanged
            )
        }
        GolYaPoochConstants.GAME_ID -> {
            val state = snapshot.activeGolYaPoochState ?: return
            val isFinished = state.phase == GolYaPoochPhase.MATCH_FINISHED
            val viewerId = if (uiState.isSoloAiMode) {
                uiState.playerIds.firstOrNull { it !in uiState.botPlayerIds } ?: uiState.activePlayerId
            } else {
                when (state.phase) {
                    GolYaPoochPhase.HIDING -> state.hiderPlayerId
                    GolYaPoochPhase.GUESSING -> state.guesserPlayerId
                    GolYaPoochPhase.REVEAL, GolYaPoochPhase.MATCH_FINISHED -> state.guesserPlayerId
                }
            }
            GolYaPoochGameplayScreen(
                state = state.redactedForViewer(viewerId),
                viewerPlayerId = viewerId,
                onHideGol = { controller.hideGolYaPooch(it) },
                onGuessGol = { idx, useTak -> controller.guessGolYaPooch(idx, useTak) },
                onEliminatePooch = { controller.eliminatePoochGolYaPooch(it) },
                onNextRound = { controller.nextRoundGolYaPooch() },
                onOpenGuide = { onOpenGuide?.invoke() },
                onOpenQuickSettings = { onOpenQuickSettings?.invoke() },
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit
            )
        }
        DabernaConstants.GAME_ID -> {
            val state = snapshot.activeDabernaState ?: return
            val isFinished = state.phase == DabernaPhase.MATCH_FINISHED
            val viewerId = if (uiState.isSoloAiMode) {
                uiState.playerIds.firstOrNull { it !in uiState.botPlayerIds } ?: uiState.activePlayerId
            } else {
                uiState.activePlayerId
            }
            DabernaGameplayScreen(
                state = state,
                viewerPlayerId = viewerId,
                isHotseatMultiPlayer = !uiState.isSoloAiMode && !state.config.partyCallerMode && state.players.size > 1,
                canControlDraw = true,
                onDrawNextTile = { controller.drawDabernaTile() },
                onToggleAutoDraw = { controller.toggleDabernaAutoDraw(it) },
                onMarkCell = { actorId, cardIdx, r, c ->
                    controller.markDabernaCell(actorId, cardIdx, r, c)
                },
                onClaimPrize = { actorId, prize ->
                    controller.claimDabernaPrize(actorId, prize)
                },
                onOpenGuide = { onOpenGuide?.invoke() },
                onOpenQuickSettings = { onOpenQuickSettings?.invoke() },
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit
            )
        }
        KahrobaConstants.GAME_ID -> {
            val state = snapshot.activeKahrobaState ?: return
            val isFinished = state.phase == KahrobaPhase.MATCH_FINISHED
            val viewerId = if (uiState.isSoloAiMode) {
                uiState.playerIds.firstOrNull { it !in uiState.botPlayerIds } ?: uiState.activePlayerId
            } else {
                state.activePlayerId ?: uiState.activePlayerId
            }
            KahrobaGameplayScreen(
                state = state,
                viewerPlayerId = viewerId,
                isHotseatMultiPlayer = !uiState.isSoloAiMode && state.players.size > 1,
                soundEffectsEnabled = soundEffectsEnabled,
                onToggleSound = onToggleSound,
                onTakeDifferentGems = { controller.takeKahrobaDifferentGems(it) },
                onTakeTwoSameGem = { controller.takeKahrobaTwoSameGem(it) },
                onReserveBoardCard = { t, s -> controller.reserveKahrobaBoardCard(t, s) },
                onReserveDeckTop = { t -> controller.reserveKahrobaDeckTop(t) },
                onPurchaseBoardCard = { t, s -> controller.purchaseKahrobaBoardCard(t, s) },
                onPurchaseReservedCard = { id -> controller.purchaseKahrobaReservedCard(id) },
                onDiscardTokens = { controller.discardKahrobaTokens(it) },
                onSelectNoble = { controller.selectKahrobaNoble(it) },
                onOpenGuide = { onOpenGuide?.invoke() },
                onOpenQuickSettings = { onOpenQuickSettings?.invoke() },
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit
            )
        }
        BluffConstants.GAME_ID -> {
            val state = snapshot.activeBluffState ?: return
            val isFinished = state.phase == BluffPhase.MATCH_FINISHED
            val viewerId = if (uiState.isSoloAiMode) {
                uiState.playerIds.firstOrNull { it !in uiState.botPlayerIds } ?: uiState.activePlayerId
            } else {
                uiState.activePlayerId
            }
            BluffGameplayScreen(
                state = state,
                viewerPlayerId = viewerId,
                onPlayClaim = { cardIds, rank ->
                    controller.playBluffClaim(cardIds, rank)
                },
                onCallBluff = { controller.callBluff() },
                onPassTurn = { controller.passBluffTurn() },
                onAcknowledgeReveal = { controller.acknowledgeBluffReveal() },
                onOpenGuide = { onOpenGuide?.invoke() },
                onOpenQuickSettings = { onOpenQuickSettings?.invoke() },
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit
            )
        }
        TriviaConstants.GAME_ID -> {
            val state = snapshot.activeTriviaState ?: return
            val isFinished = state.phase == TriviaPhase.MATCH_FINISHED
            val viewerId = if (uiState.isSoloAiMode) {
                uiState.playerIds.firstOrNull { it !in uiState.botPlayerIds } ?: uiState.activePlayerId
            } else {
                state.activePlayerId
            }
            TriviaGameplayScreen(
                state = state,
                viewerPlayerId = viewerId,
                answeredPlayerCount = state.submittedPlayerIds.size.coerceAtLeast(state.currentAnswers.size),
                answeredPlayerIds = state.submittedPlayerIds.ifEmpty { state.currentAnswers.keys },
                onSubmitAnswer = { qIdx, optIdx, elapsed ->
                    controller.submitTriviaAnswer(qIdx, optIdx, elapsed)
                },
                onUseLifeline = { controller.useTriviaLifeline(it) },
                onPickCategory = { controller.pickTriviaCategory(it) },
                onAdvanceRound = { controller.advanceTriviaRound() },
                onTimeout = { controller.timeoutTriviaQuestion(it) },
                onRematch = controller::rematch,
                onExit = if (isFinished) onExitToHome else onRequestExit
            )
        }
    }
}
