package com.example.ui.codenames

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.codenames.CodenamesCardColor
import com.example.game.codenames.CodenamesCardState
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesMatchFinishReason
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesMode
import com.example.game.codenames.CodenamesPhase
import com.example.game.codenames.CodenamesPrivateKeycard
import com.example.game.codenames.CodenamesTeam
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.playableCardLift
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopImpactShakePx
import kotlinx.coroutines.delay
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.session.ErrorMessageCard
import com.example.ui.theme.CodenamesAssassinDarkFill
import com.example.ui.theme.CodenamesAssassinDarkOnFill
import com.example.ui.theme.CodenamesAssassinDarkTint
import com.example.ui.theme.CodenamesAssassinLightFill
import com.example.ui.theme.CodenamesAssassinLightOnFill
import com.example.ui.theme.CodenamesAssassinLightTint
import com.example.ui.theme.CodenamesBlueDarkAccent
import com.example.ui.theme.CodenamesBlueDarkFill
import com.example.ui.theme.CodenamesBlueDarkTint
import com.example.ui.theme.CodenamesBlueLightAccent
import com.example.ui.theme.CodenamesBlueLightFill
import com.example.ui.theme.CodenamesBlueLightTint
import com.example.ui.theme.CodenamesCardOnSolid
import com.example.ui.theme.CodenamesGreenDarkAccent
import com.example.ui.theme.CodenamesGreenDarkFill
import com.example.ui.theme.CodenamesGreenDarkTint
import com.example.ui.theme.CodenamesGreenLightAccent
import com.example.ui.theme.CodenamesGreenLightFill
import com.example.ui.theme.CodenamesGreenLightTint
import com.example.ui.theme.CodenamesNeutralDarkFill
import com.example.ui.theme.CodenamesNeutralDarkOnFill
import com.example.ui.theme.CodenamesNeutralDarkTint
import com.example.ui.theme.CodenamesNeutralLightFill
import com.example.ui.theme.CodenamesNeutralLightOnFill
import com.example.ui.theme.CodenamesNeutralLightTint
import com.example.ui.theme.CodenamesRedDarkAccent
import com.example.ui.theme.CodenamesRedDarkFill
import com.example.ui.theme.CodenamesRedDarkTint
import com.example.ui.theme.CodenamesRedLightAccent
import com.example.ui.theme.CodenamesRedLightFill
import com.example.ui.theme.CodenamesRedLightTint

internal data class CodenamesCardPalette(
    val redFill: Color,
    val redOnFill: Color,
    val redTint: Color,
    val redAccent: Color,
    val blueFill: Color,
    val blueOnFill: Color,
    val blueTint: Color,
    val blueAccent: Color,
    val greenFill: Color,
    val greenOnFill: Color,
    val greenTint: Color,
    val greenAccent: Color,
    val neutralFill: Color,
    val neutralOnFill: Color,
    val neutralTint: Color,
    val assassinFill: Color,
    val assassinOnFill: Color,
    val assassinTint: Color
)

@Composable
internal fun codenamesCardPalette(): CodenamesCardPalette {
    val isDark = LocalJamBaziIsDarkTheme.current
    val cs = MaterialTheme.colorScheme
    return remember(isDark, cs) {
        if (isDark) {
            CodenamesCardPalette(
                redFill = CodenamesRedDarkFill,
                redOnFill = CodenamesCardOnSolid,
                redTint = CodenamesRedDarkTint,
                redAccent = CodenamesRedDarkAccent,
                blueFill = CodenamesBlueDarkFill,
                blueOnFill = CodenamesCardOnSolid,
                blueTint = CodenamesBlueDarkTint,
                blueAccent = CodenamesBlueDarkAccent,
                greenFill = CodenamesGreenDarkFill,
                greenOnFill = CodenamesCardOnSolid,
                greenTint = CodenamesGreenDarkTint,
                greenAccent = CodenamesGreenDarkAccent,
                neutralFill = CodenamesNeutralDarkFill,
                neutralOnFill = CodenamesNeutralDarkOnFill,
                neutralTint = CodenamesNeutralDarkTint,
                assassinFill = CodenamesAssassinDarkFill,
                assassinOnFill = CodenamesAssassinDarkOnFill,
                assassinTint = CodenamesAssassinDarkTint
            )
        } else {
            CodenamesCardPalette(
                redFill = CodenamesRedLightFill,
                redOnFill = CodenamesCardOnSolid,
                redTint = CodenamesRedLightTint,
                redAccent = CodenamesRedLightAccent,
                blueFill = CodenamesBlueLightFill,
                blueOnFill = CodenamesCardOnSolid,
                blueTint = CodenamesBlueLightTint,
                blueAccent = CodenamesBlueLightAccent,
                greenFill = CodenamesGreenLightFill,
                greenOnFill = CodenamesCardOnSolid,
                greenTint = CodenamesGreenLightTint,
                greenAccent = CodenamesGreenLightAccent,
                neutralFill = CodenamesNeutralLightFill,
                neutralOnFill = CodenamesNeutralLightOnFill,
                neutralTint = CodenamesNeutralLightTint,
                assassinFill = CodenamesAssassinLightFill,
                assassinOnFill = CodenamesAssassinLightOnFill,
                assassinTint = CodenamesAssassinLightTint
            )
        }
    }
}

@Composable
fun CodenamesDealingPendingScreen(
    snapshot: LiveSessionUiSnapshot,
    cnState: CodenamesMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    CodenamesTableShell(
        mood = CodenamesTableMood.BLUE_TURN,
        modifier = modifier.testTag("codenames_dealing_pending_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = CodenamesTablePalette.WalnutCard,
                border = BorderStroke(1.5.dp, cnBrassBorderBrush()),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = CodenamesTablePalette.BrassBright,
                        trackColor = CodenamesTablePalette.ObsidianPlaque
                    )
                    Text(
                        text = "در حال چیدن کارت‌های عملیات...",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CodenamesTablePalette.IvoryCream,
                        textAlign = TextAlign.Center
                    )
                    val pCount = cnBidiIsolate(PersianDigits.format(cnState.participants.size))
                    val cCount = cnBidiIsolate(PersianDigits.format(CodenamesConstants.BOARD_SIZE))
                    Text(
                        text = "بازیکنان حاضر: $pCount نفر • کارت‌ها: $cCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = CodenamesTablePalette.TextMutedWarm,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(
                        onClick = { showLeaveDialog = true },
                        border = BorderStroke(1.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = CodenamesTablePalette.IvoryCream
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("خروج از اتاق")
                    }
                }
            }
        }

        if (showLeaveDialog) {
            CodenamesLeaveConfirmDialog(
                onConfirm = {
                    showLeaveDialog = false
                    onRequestLeaveRoom()
                },
                onDismiss = { showLeaveDialog = false }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodenamesBoardScreen(
    snapshot: LiveSessionUiSnapshot,
    cnState: CodenamesMatchState,
    errorFa: String?,
    onSubmitClue: (String, Int) -> Unit,
    onToggleSuggestion: (Int) -> Unit,
    onConfirmGuess: (Int) -> Unit,
    onEndGuessTurn: () -> Unit,
    onReturnToLobby: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    var hideKeycardOverlay by remember { mutableStateOf(false) }
    var showDuetInfoTip by remember(cnState.matchId, cnState.config.mode) {
        mutableStateOf(cnState.config.mode == CodenamesMode.DUET_COOP)
    }
    var selectedCardIndex by remember { mutableStateOf<Int?>(null) }
    var clueWordInput by remember { mutableStateOf("") }
    var selectedClueCount by remember { mutableIntStateOf(2) }
    var showClueHistory by remember { mutableStateOf(false) }
    val haptics = rememberTabletopHaptics()

    BackHandler { showLeaveDialog = true }

    LaunchedEffect(cnState.turnCounter, cnState.pendingRevealCardIndex, cnState.phase) {
        if (cnState.phase != CodenamesPhase.OPERATIVE_GUESS || cnState.pendingRevealCardIndex != null) {
            selectedCardIndex = null
        }
    }
    LaunchedEffect(cnState.turnCounter) {
        clueWordInput = ""
    }

    val palette = codenamesCardPalette()
    val localKeycard: CodenamesPrivateKeycard? = snapshot.localCodenamesKeycard
    val canLocalSubmitClue = cnState.isActiveSpymasterForCurrentTurn(snapshot.localPlayerId)
    val canLocalGuess = cnState.isActiveGuesserForCurrentTurn(snapshot.localPlayerId) &&
        cnState.pendingRevealCardIndex == null
    val localRole = cnState.roleAssignments[snapshot.localPlayerId]
    val isMatchFinished = cnState.phase == CodenamesPhase.MATCH_FINISHED
    // CRITICAL CONFIDENTIALITY: keycard colors ONLY when localKeycard != null (Spymaster) and not hidden
    val showKeycardColors = localKeycard != null && !hideKeycardOverlay && !isMatchFinished
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val canAnimate = animationsEnabled && !GamePacingConfig.instantForTests
    val assassinShakeAmplitudePx = with(LocalDensity.current) { 4.dp.toPx() }
    val assassinRevealed = cnState.cards.any {
        it.revealedColor == CodenamesCardColor.ASSASSIN || it.isDuetAssassinRevealed
    }
    val assassinTriggeredEnd = isMatchFinished && (
        assassinRevealed ||
            cnState.finishReason == CodenamesMatchFinishReason.CLASSIC_ASSASSIN_HIT ||
            cnState.finishReason == CodenamesMatchFinishReason.DUET_ASSASSIN_HIT
        )

    val assassinShakePx = rememberTabletopImpactShakePx(
        triggerKey = if (assassinRevealed) "cn_assassin_${cnState.matchId}" else null,
        amplitudePx = assassinShakeAmplitudePx,
        enabled = canAnimate
    )
    val assassinVignetteAlpha = remember(cnState.matchId) { Animatable(0f) }
    var seenInitialAssassin by remember(cnState.matchId) { mutableStateOf(false) }
    LaunchedEffect(assassinRevealed, canAnimate) {
        if (!seenInitialAssassin) {
            seenInitialAssassin = true
            return@LaunchedEffect
        }
        if (assassinRevealed && canAnimate) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
            assassinVignetteAlpha.snapTo(0.36f)
            assassinVignetteAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = animSpeed.scaleDurationMs(760), easing = FastOutSlowInEasing)
            )
        } else {
            assassinVignetteAlpha.snapTo(0f)
        }
    }

    // Brief non-blocking ceremonial banner (clue submission / assassin hit / victory)
    var ceremonyTitle by remember(cnState.matchId) { mutableStateOf<String?>(null) }
    var ceremonySubtitle by remember(cnState.matchId) { mutableStateOf<String?>(null) }
    var ceremonyAccent by remember(cnState.matchId) { mutableStateOf(CodenamesTablePalette.BrassBright) }
    var ceremonyCrest by remember(cnState.matchId) { mutableStateOf<Int?>(null) }
    var initialClueCountSeen by remember(cnState.matchId) { mutableIntStateOf(cnState.clueHistory.size) }
    var ceremonyNonce by remember(cnState.matchId) { mutableIntStateOf(0) }

    LaunchedEffect(cnState.clueHistory.size, cnState.phase, canAnimate) {
        if (cnState.clueHistory.size > initialClueCountSeen && cnState.phase == CodenamesPhase.OPERATIVE_GUESS) {
            initialClueCountSeen = cnState.clueHistory.size
            val latest = cnState.currentClue
            if (canAnimate && latest != null) {
                haptics.lightTap()
                ceremonyTitle = "سرنخ جدید!"
                ceremonySubtitle = "«${latest.wordFa}» — ${cnBidiIsolate(latest.displayCountFa)}"
                ceremonyAccent = when (cnState.currentTeam) {
                    CodenamesTeam.RED -> CodenamesTablePalette.RubyBright
                    CodenamesTeam.BLUE -> CodenamesTablePalette.SapphireBright
                    null -> CodenamesTablePalette.EmeraldBright
                }
                ceremonyCrest = when (cnState.currentTeam) {
                    CodenamesTeam.RED -> R.drawable.ic_cn_agent_red
                    CodenamesTeam.BLUE -> R.drawable.ic_cn_agent_blue
                    null -> null
                }
                ceremonyNonce++
            }
        }
    }

    LaunchedEffect(isMatchFinished, assassinTriggeredEnd, canAnimate) {
        if (isMatchFinished) {
            haptics.accentPulse()
            if (assassinTriggeredEnd) {
                GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
            } else {
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
            }
            if (canAnimate) {
                if (assassinTriggeredEnd) {
                    ceremonyTitle = "کارت قاتل! — پایان بازی"
                    ceremonySubtitle = cnState.finishReason?.titleFa
                    ceremonyAccent = CodenamesTablePalette.RubyBright
                    ceremonyCrest = R.drawable.ic_cn_assassin_skull
                } else {
                    ceremonyTitle = when {
                        cnState.winningTeam == CodenamesTeam.RED -> "پیروزی تیم قرمز!"
                        cnState.winningTeam == CodenamesTeam.BLUE -> "پیروزی تیم آبی!"
                        cnState.duetVictory == true -> "پیروزی مشترک دوئت!"
                        else -> "پایان مسابقه"
                    }
                    ceremonySubtitle = cnState.finishReason?.titleFa
                    ceremonyAccent = when {
                        cnState.winningTeam == CodenamesTeam.RED -> CodenamesTablePalette.RubyBright
                        cnState.winningTeam == CodenamesTeam.BLUE -> CodenamesTablePalette.SapphireBright
                        cnState.duetVictory == true -> CodenamesTablePalette.EmeraldBright
                        else -> CodenamesTablePalette.BrassBright
                    }
                    ceremonyCrest = when (cnState.winningTeam) {
                        CodenamesTeam.RED -> R.drawable.ic_cn_agent_red
                        CodenamesTeam.BLUE -> R.drawable.ic_cn_agent_blue
                        null -> null
                    }
                }
                ceremonyNonce++
            }
        }
    }

    LaunchedEffect(ceremonyNonce, canAnimate) {
        if (ceremonyNonce > 0 && ceremonyTitle != null) {
            val holdMs = if (!canAnimate) 0L else animSpeed.scaleDurationMs(1350).toLong()
            if (holdMs > 0L) delay(holdMs)
            ceremonyTitle = null
            ceremonySubtitle = null
        }
    }

    val tableMood = resolveCodenamesTableMood(
        mode = cnState.config.mode,
        currentTeam = cnState.currentTeam,
        isMatchFinished = isMatchFinished,
        winningTeam = cnState.winningTeam,
        duetVictory = cnState.duetVictory,
        assassinTriggered = assassinTriggeredEnd
    )

    val baseRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.CODENAMES_TURN]
        ?: cnState.turnTimeRemainingMs(snapshot.currentMonotonicMs)
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "cn:${cnState.matchId}:${cnState.turnCounter}:${cnState.phase}:${cnState.turnPhaseStartedAtLogicalMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = baseRemainingMs != null && !isMatchFinished
    )

    CodenamesTableShell(
        mood = tableMood,
        modifier = modifier.testTag("codenames_board_screen")
    ) {
        ConfettiCannonOverlay(
            active = isMatchFinished && !assassinTriggeredEnd && animationsEnabled && !GamePacingConfig.instantForTests,
            modifier = Modifier.zIndex(20f)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 5.dp)
                .graphicsLayer { translationX = assassinShakePx }
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val compact = isLandscape || isCompactPortrait

            val tileMinHeight = when {
                isLandscape -> 42.dp
                isCompactPortrait -> 36.dp
                else -> 54.dp
            }
            val gridSpacing = when {
                isLandscape -> 4.dp
                isCompactPortrait -> 3.dp
                else -> 5.dp
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 1080.dp else 720.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
            ) {
                CodenamesCompactHudBar(
                    roleTitleFa = localRole?.titleFa ?: "تماشاگر",
                    compact = compact,
                    showDuetInfoButton = cnState.config.mode == CodenamesMode.DUET_COOP,
                    onToggleDuetInfo = {
                        haptics.lightTap()
                        showDuetInfoTip = !showDuetInfoTip
                    },
                    showKeycardToggle = localKeycard != null && !isMatchFinished,
                    hideKeycardOverlay = hideKeycardOverlay,
                    onToggleKeycard = {
                        haptics.lightTap()
                        hideKeycardOverlay = !hideKeycardOverlay
                    },
                    showEarlyTermButton = !isMatchFinished,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onRequestLeave = { showLeaveDialog = true },
                    scoreContent = {
                        if (isLandscape) {
                            CodenamesInlineScorePlaques(
                                cnState = cnState,
                                liveRemainingMs = liveRemainingMs,
                                compact = true,
                                palette = palette
                            )
                        }
                    }
                )

                snapshot.roomState.activeVote?.takeIf { it.isOpen }?.let { vote ->
                    CodenamesEarlyTerminationBanner(
                        vote = vote,
                        localPlayerId = snapshot.localPlayerId,
                        onVote = onCastEarlyTerminationVote
                    )
                }

                if (cnState.config.mode == CodenamesMode.DUET_COOP && showDuetInfoTip && !isMatchFinished) {
                    CodenamesDuetTipStrip(
                        onDismiss = { showDuetInfoTip = false }
                    )
                }

                if (isLandscape) {
                    // میز عملیات دو-بخشی در افقی (Zero-Scroll Operations Desk)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            CodenamesFiveByFiveGrid(
                                cnState = cnState,
                                localKeycard = if (showKeycardColors) localKeycard else null,
                                selectedCardIndex = selectedCardIndex,
                                canInteractWithBoard = canLocalGuess,
                                palette = palette,
                                tileMinHeight = tileMinHeight,
                                spacing = gridSpacing,
                                compact = true,
                                onCardTapped = { idx ->
                                    haptics.lightTap()
                                    selectedCardIndex = if (selectedCardIndex == idx) null else idx
                                }
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.38f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isMatchFinished) {
                                CodenamesMatchFinishedCard(
                                    cnState = cnState,
                                    palette = palette,
                                    compact = true
                                )
                                CodenamesResultsActionRow(
                                    onPlayAgain = {
                                        haptics.accentPulse()
                                        onReturnToLobby()
                                    },
                                    onExit = { showLeaveDialog = true },
                                    compact = true
                                )
                            } else {
                                CodenamesTurnAndClueBanner(
                                    cnState = cnState,
                                    localPlayerId = snapshot.localPlayerId,
                                    localKeycard = localKeycard,
                                    hideKeycardOverlay = hideKeycardOverlay,
                                    palette = palette,
                                    compact = true
                                )
                            }

                            if (!errorFa.isNullOrBlank()) {
                                ErrorMessageCard(message = errorFa, testTag = "cn_board_error_banner")
                            }

                            if (canLocalSubmitClue) {
                                SpymasterClueInputCard(
                                    clueWord = clueWordInput,
                                    selectedCount = selectedClueCount,
                                    compact = true,
                                    onClueWordChanged = { clueWordInput = it.take(24) },
                                    onSelectCount = {
                                        haptics.lightTap()
                                        selectedClueCount = it
                                    },
                                    onSubmit = {
                                        haptics.accentPulse()
                                        onSubmitClue(clueWordInput, selectedClueCount)
                                    }
                                )
                            }

                            if (canLocalGuess) {
                                val selectedCard = selectedCardIndex?.let { cnState.cards.getOrNull(it) }
                                OperativeActionBar(
                                    selectedCard = selectedCard,
                                    guessesRemaining = cnState.guessesRemaining,
                                    guessesMadeThisTurn = cnState.guessesMadeThisTurn,
                                    localPlayerId = snapshot.localPlayerId,
                                    compact = true,
                                    onToggleSuggestion = {
                                        haptics.lightTap()
                                        selectedCard?.let { onToggleSuggestion(it.index) }
                                    },
                                    onConfirmGuess = {
                                        selectedCard?.let {
                                            haptics.accentPulse()
                                            GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                            onConfirmGuess(it.index)
                                            selectedCardIndex = null
                                        }
                                    },
                                    onEndGuessTurn = {
                                        haptics.accentPulse()
                                        onEndGuessTurn()
                                    }
                                )
                            }

                            if (cnState.clueHistory.isNotEmpty()) {
                                CodenamesClueHistoryCard(
                                    cnState = cnState,
                                    expanded = showClueHistory,
                                    onToggle = {
                                        haptics.lightTap()
                                        showClueHistory = !showClueHistory
                                    },
                                    compact = true
                                )
                            }
                        }
                    }
                } else {
                    // پرتره و پرتره فشرده (حفظ testTag("codenames_board_list") برای سازگاری تست‌ها)
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .testTag("codenames_board_list"),
                        contentPadding = PaddingValues(bottom = if (compact) 4.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
                    ) {
                        if (isMatchFinished) {
                            // در پایان بازی، کارت پیروزی و دکمه‌های «دست دوباره / خروج» بالای صفحه و بدون نیاز به اسکرول قرار می‌گیرند
                            item(key = "match_finished") {
                                CodenamesMatchFinishedCard(
                                    cnState = cnState,
                                    palette = palette,
                                    compact = compact
                                )
                            }
                            item(key = "match_finished_return_cta") {
                                CodenamesResultsActionRow(
                                    onPlayAgain = {
                                        haptics.accentPulse()
                                        onReturnToLobby()
                                    },
                                    onExit = { showLeaveDialog = true },
                                    compact = compact
                                )
                            }
                        }

                        item(key = "scoreboard_bar") {
                            CodenamesScoreboardBar(
                                cnState = cnState,
                                liveRemainingMs = liveRemainingMs,
                                palette = palette,
                                compact = compact
                            )
                        }

                        if (!isMatchFinished) {
                            item(key = "turn_banner") {
                                CodenamesTurnAndClueBanner(
                                    cnState = cnState,
                                    localPlayerId = snapshot.localPlayerId,
                                    localKeycard = localKeycard,
                                    hideKeycardOverlay = hideKeycardOverlay,
                                    palette = palette,
                                    compact = compact
                                )
                            }
                        }

                        if (!errorFa.isNullOrBlank()) {
                            item(key = "err_banner") {
                                ErrorMessageCard(message = errorFa, testTag = "cn_board_error_banner")
                            }
                        }

                        item(key = "board_grid") {
                            CodenamesFiveByFiveGrid(
                                cnState = cnState,
                                localKeycard = if (showKeycardColors) localKeycard else null,
                                selectedCardIndex = selectedCardIndex,
                                canInteractWithBoard = canLocalGuess,
                                palette = palette,
                                tileMinHeight = tileMinHeight,
                                spacing = gridSpacing,
                                compact = compact,
                                onCardTapped = { idx ->
                                    haptics.lightTap()
                                    selectedCardIndex = if (selectedCardIndex == idx) null else idx
                                }
                            )
                        }

                        if (canLocalSubmitClue) {
                            item(key = "spymaster_clue_panel") {
                                SpymasterClueInputCard(
                                    clueWord = clueWordInput,
                                    selectedCount = selectedClueCount,
                                    compact = compact,
                                    onClueWordChanged = { clueWordInput = it.take(24) },
                                    onSelectCount = {
                                        haptics.lightTap()
                                        selectedClueCount = it
                                    },
                                    onSubmit = {
                                        haptics.accentPulse()
                                        onSubmitClue(clueWordInput, selectedClueCount)
                                    }
                                )
                            }
                        }

                        if (canLocalGuess) {
                            item(key = "operative_actions") {
                                val selectedCard = selectedCardIndex?.let { cnState.cards.getOrNull(it) }
                                OperativeActionBar(
                                    selectedCard = selectedCard,
                                    guessesRemaining = cnState.guessesRemaining,
                                    guessesMadeThisTurn = cnState.guessesMadeThisTurn,
                                    localPlayerId = snapshot.localPlayerId,
                                    compact = compact,
                                    onToggleSuggestion = {
                                        haptics.lightTap()
                                        selectedCard?.let { onToggleSuggestion(it.index) }
                                    },
                                    onConfirmGuess = {
                                        selectedCard?.let {
                                            haptics.accentPulse()
                                            GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                            onConfirmGuess(it.index)
                                            selectedCardIndex = null
                                        }
                                    },
                                    onEndGuessTurn = {
                                        haptics.accentPulse()
                                        onEndGuessTurn()
                                    }
                                )
                            }
                        }

                        if (cnState.clueHistory.isNotEmpty()) {
                            item(key = "clue_history") {
                                CodenamesClueHistoryCard(
                                    cnState = cnState,
                                    expanded = showClueHistory,
                                    onToggle = {
                                        haptics.lightTap()
                                        showClueHistory = !showClueHistory
                                    },
                                    compact = compact
                                )
                            }
                        }
                    }
                }
            }
        }

        if (assassinVignetteAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CodenamesTablePalette.RubyAccent.copy(alpha = assassinVignetteAlpha.value))
            )
        }

        AnimatedVisibility(
            visible = ceremonyTitle != null && canAnimate,
            enter = fadeIn(tween(animSpeed.scaleDurationMs(180))) + scaleIn(
                initialScale = 0.88f,
                animationSpec = tween(animSpeed.scaleDurationMs(220), easing = FastOutSlowInEasing)
            ),
            exit = fadeOut(tween(animSpeed.scaleDurationMs(200))),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                .zIndex(24f),
        ) {
            ceremonyTitle?.let { title ->
                CodenamesCeremonialBanner(
                    titleFa = title,
                    subtitleFa = ceremonySubtitle,
                    accentColor = ceremonyAccent,
                    crestRes = ceremonyCrest,
                )
            }
        }

        if (showLeaveDialog) {
            CodenamesLeaveConfirmDialog(
                onConfirm = {
                    showLeaveDialog = false
                    onRequestLeaveRoom()
                },
                onDismiss = { showLeaveDialog = false }
            )
        }
    }
}

@Composable
private fun CodenamesInlineScorePlaques(
    cnState: CodenamesMatchState,
    liveRemainingMs: Long?,
    compact: Boolean,
    palette: CodenamesCardPalette
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.testTag("codenames_scoreboard_bar")
    ) {
        if (cnState.config.mode == CodenamesMode.CLASSIC_TEAMS) {
            CodenamesAgentCountPlaque(
                prefixFa = "قرمز",
                countText = PersianDigits.format(cnState.redRemaining),
                fillColor = palette.redFill,
                borderColor = CodenamesTablePalette.RubyBright.copy(alpha = 0.45f),
                contentColor = palette.redOnFill,
                isActiveTurn = cnState.phase != CodenamesPhase.MATCH_FINISHED && cnState.currentTeam == CodenamesTeam.RED,
                compact = compact,
                testTag = "cn_red_remaining_badge",
                crestRes = R.drawable.ic_cn_agent_red,
            )
            CodenamesAgentCountPlaque(
                prefixFa = "آبی",
                countText = PersianDigits.format(cnState.blueRemaining),
                fillColor = palette.blueFill,
                borderColor = CodenamesTablePalette.SapphireBright.copy(alpha = 0.45f),
                contentColor = palette.blueOnFill,
                isActiveTurn = cnState.phase != CodenamesPhase.MATCH_FINISHED && cnState.currentTeam == CodenamesTeam.BLUE,
                compact = compact,
                testTag = "cn_blue_remaining_badge",
                crestRes = R.drawable.ic_cn_agent_blue,
            )
        } else {
            CodenamesAgentCountPlaque(
                prefixFa = "سبز",
                countText = "${PersianDigits.format(cnState.duetAgentsFound)}/${PersianDigits.format(CodenamesConstants.DUET_TOTAL_GREEN_AGENTS)}",
                fillColor = palette.greenFill,
                borderColor = CodenamesTablePalette.EmeraldBright.copy(alpha = 0.45f),
                contentColor = palette.greenOnFill,
                isActiveTurn = cnState.phase != CodenamesPhase.MATCH_FINISHED,
                compact = compact,
                testTag = "cn_duet_progress_badge"
            )
            CodenamesAgentCountPlaque(
                prefixFa = "ژتون",
                countText = PersianDigits.format(cnState.duetTokensRemaining),
                fillColor = CodenamesTablePalette.ObsidianPlaque,
                borderColor = CodenamesTablePalette.BrassMid.copy(alpha = 0.55f),
                contentColor = CodenamesTablePalette.BrassBright,
                isActiveTurn = false,
                compact = compact,
                testTag = "cn_duet_tokens_badge"
            )
        }
        if (liveRemainingMs != null && cnState.phase != CodenamesPhase.MATCH_FINISHED) {
            CompactGamePhaseTimerPill(
                remainingMs = liveRemainingMs,
                urgentThresholdSec = 10,
                unitSuffix = "ث",
                testTag = "codenames_timer_chip"
            )
        }
    }
}

@Composable
private fun CodenamesScoreboardBar(
    cnState: CodenamesMatchState,
    liveRemainingMs: Long?,
    palette: CodenamesCardPalette,
    compact: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codenames_scoreboard_bar"),
        shape = RoundedCornerShape(12.dp),
        color = CodenamesTablePalette.WalnutCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.46f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 8.dp else 11.dp, vertical = if (compact) 4.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (cnState.config.mode == CodenamesMode.CLASSIC_TEAMS) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CodenamesAgentCountPlaque(
                        prefixFa = "قرمز",
                        countText = PersianDigits.format(cnState.redRemaining),
                        fillColor = palette.redFill,
                        borderColor = CodenamesTablePalette.RubyBright.copy(alpha = 0.45f),
                        contentColor = palette.redOnFill,
                        isActiveTurn = cnState.phase != CodenamesPhase.MATCH_FINISHED && cnState.currentTeam == CodenamesTeam.RED,
                        compact = compact,
                        testTag = "cn_red_remaining_badge",
                        crestRes = R.drawable.ic_cn_agent_red,
                    )
                    CodenamesAgentCountPlaque(
                        prefixFa = "آبی",
                        countText = PersianDigits.format(cnState.blueRemaining),
                        fillColor = palette.blueFill,
                        borderColor = CodenamesTablePalette.SapphireBright.copy(alpha = 0.45f),
                        contentColor = palette.blueOnFill,
                        isActiveTurn = cnState.phase != CodenamesPhase.MATCH_FINISHED && cnState.currentTeam == CodenamesTeam.BLUE,
                        compact = compact,
                        testTag = "cn_blue_remaining_badge",
                        crestRes = R.drawable.ic_cn_agent_blue,
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CodenamesAgentCountPlaque(
                        prefixFa = "مأمور سبز",
                        countText = "${PersianDigits.format(cnState.duetAgentsFound)}/${PersianDigits.format(CodenamesConstants.DUET_TOTAL_GREEN_AGENTS)}",
                        fillColor = palette.greenFill,
                        borderColor = CodenamesTablePalette.EmeraldBright.copy(alpha = 0.45f),
                        contentColor = palette.greenOnFill,
                        isActiveTurn = cnState.phase != CodenamesPhase.MATCH_FINISHED,
                        compact = compact,
                        testTag = "cn_duet_progress_badge"
                    )
                    CodenamesAgentCountPlaque(
                        prefixFa = "ژتون",
                        countText = PersianDigits.format(cnState.duetTokensRemaining),
                        fillColor = CodenamesTablePalette.ObsidianPlaque,
                        borderColor = CodenamesTablePalette.BrassMid.copy(alpha = 0.55f),
                        contentColor = CodenamesTablePalette.BrassBright,
                        isActiveTurn = false,
                        compact = compact,
                        testTag = "cn_duet_tokens_badge"
                    )
                }
            }

            if (liveRemainingMs != null && cnState.phase != CodenamesPhase.MATCH_FINISHED) {
                CompactGamePhaseTimerPill(
                    remainingMs = liveRemainingMs,
                    urgentThresholdSec = 10,
                    unitSuffix = "ث",
                    testTag = "codenames_timer_chip"
                )
            }
        }
    }
}

@Composable
private fun CodenamesDuetTipStrip(
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CodenamesTablePalette.ObsidianDossier,
        border = BorderStroke(1.dp, CodenamesTablePalette.EmeraldBright.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_duet_info_tip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = CodenamesTablePalette.EmeraldBright
                )
                Text(
                    text = "دوئت: نقشه هر طرف متفاوت است (۹ سبز و ۳ قاتل)",
                    style = cnTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp
                    ),
                    color = CodenamesTablePalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cn_duet_info_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "بستن راهنما",
                    modifier = Modifier.size(16.dp),
                    tint = CodenamesTablePalette.TextMutedWarm
                )
            }
        }
    }
}

@Composable
private fun CodenamesTurnAndClueBanner(
    cnState: CodenamesMatchState,
    localPlayerId: PlayerId,
    localKeycard: CodenamesPrivateKeycard?,
    hideKeycardOverlay: Boolean,
    palette: CodenamesCardPalette,
    compact: Boolean
) {
    val activeAccent = when {
        cnState.config.mode == CodenamesMode.CLASSIC_TEAMS && cnState.currentTeam == CodenamesTeam.RED -> CodenamesTablePalette.RubyBright
        cnState.config.mode == CodenamesMode.CLASSIC_TEAMS && cnState.currentTeam == CodenamesTeam.BLUE -> CodenamesTablePalette.SapphireBright
        cnState.config.mode == CodenamesMode.DUET_COOP -> CodenamesTablePalette.EmeraldBright
        else -> CodenamesTablePalette.BrassBright
    }

    val turnText = when (cnState.phase) {
        CodenamesPhase.SPYMASTER_CLUE -> {
            if (cnState.config.mode == CodenamesMode.CLASSIC_TEAMS) {
                val teamLabel = cnState.currentTeam?.titleFa ?: ""
                if (cnState.isActiveSpymasterForCurrentTurn(localPlayerId)) {
                    "نوبت شما (سرگروه $teamLabel): سرنخ بفرستید"
                } else {
                    "در انتظار سرنخ سرگروه $teamLabel..."
                }
            } else {
                val sideLabel = cnState.duetClueGiverSide?.titleFa ?: ""
                if (cnState.isActiveSpymasterForCurrentTurn(localPlayerId)) {
                    "نوبت شما ($sideLabel): سرنخ بفرستید"
                } else {
                    "در انتظار سرنخ از $sideLabel..."
                }
            }
        }
        CodenamesPhase.OPERATIVE_GUESS -> {
            if (cnState.pendingRevealCardIndex != null) {
                "در حال افشای کارت..."
            } else if (cnState.config.mode == CodenamesMode.CLASSIC_TEAMS) {
                val teamLabel = cnState.currentTeam?.titleFa ?: ""
                val remText = if (cnState.guessesRemaining == CodenamesConstants.GUESSES_UNLIMITED) {
                    "نامحدود"
                } else {
                    "${cnBidiIsolate(PersianDigits.format(cnState.guessesRemaining))} حدس"
                }
                if (cnState.isActiveGuesserForCurrentTurn(localPlayerId)) {
                    "نوبت حدس $teamLabel ($remText)"
                } else {
                    "حدس تیم $teamLabel ($remText)"
                }
            } else {
                val guesserSide = cnState.duetClueGiverSide?.opposite()?.titleFa ?: ""
                val remText = if (cnState.guessesRemaining == CodenamesConstants.GUESSES_UNLIMITED) {
                    "نامحدود"
                } else {
                    "${cnBidiIsolate(PersianDigits.format(cnState.guessesRemaining))} حدس"
                }
                if (cnState.isActiveGuesserForCurrentTurn(localPlayerId)) {
                    "نوبت حدس شما ($guesserSide • $remText)"
                } else {
                    "$guesserSide در حال حدس ($remText)"
                }
            }
        }
        CodenamesPhase.MATCH_FINISHED -> "مسابقه به پایان رسید"
        else -> "آماده‌سازی بازی..."
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codenames_turn_banner"),
        shape = RoundedCornerShape(12.dp),
        color = CodenamesTablePalette.ObsidianDossier,
        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = if (compact) 5.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = turnText,
                style = cnTightTextStyle(
                    MaterialTheme.typography.titleSmall,
                    fontSize = if (compact) 11.5.sp else 13.sp,
                    lineHeight = if (compact) 14.5.sp else 17.sp
                ),
                fontWeight = FontWeight.Bold,
                color = CodenamesTablePalette.IvoryCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val clue = cnState.currentClue
            if (clue != null && cnState.phase == CodenamesPhase.OPERATIVE_GUESS) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = CodenamesTablePalette.WalnutCardInner,
                    border = BorderStroke(1.2.dp, activeAccent.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("codenames_active_clue_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = if (compact) 4.dp else 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "سرنخ فعال: ${clue.wordFa}",
                                style = cnTightTextStyle(
                                    MaterialTheme.typography.labelLarge,
                                    fontSize = if (compact) 11.5.sp else 13.sp,
                                    lineHeight = 16.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = CodenamesTablePalette.BrassBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = activeAccent.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = cnBidiIsolate(clue.displayCountFa),
                                style = cnTightTextStyle(
                                    MaterialTheme.typography.labelMedium,
                                    fontSize = if (compact) 11.sp else 12.sp,
                                    lineHeight = 14.sp,
                                    tabularNums = true
                                ),
                                fontWeight = FontWeight.Black,
                                color = activeAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (localKeycard != null && hideKeycardOverlay && cnState.phase != CodenamesPhase.MATCH_FINISHED) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CodenamesTablePalette.WalnutCardInner,
                    border = BorderStroke(0.9.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("codenames_keycard_hidden_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = CodenamesTablePalette.BrassBright
                        )
                        Text(
                            text = "نقشه کلید موقتاً مخفی است (ضد نگاه).",
                            style = cnTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            ),
                            color = CodenamesTablePalette.TextMutedWarm
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CodenamesFiveByFiveGrid(
    cnState: CodenamesMatchState,
    localKeycard: CodenamesPrivateKeycard?,
    selectedCardIndex: Int?,
    canInteractWithBoard: Boolean,
    palette: CodenamesCardPalette,
    tileMinHeight: Dp,
    spacing: Dp,
    compact: Boolean,
    onCardTapped: (Int) -> Unit
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val boardDealProgress = remember(cnState.matchId) {
        Animatable(if (animationsEnabled && !GamePacingConfig.instantForTests) 0f else 1f)
    }
    LaunchedEffect(cnState.matchId, animationsEnabled) {
        if (!animationsEnabled || GamePacingConfig.instantForTests) {
            boardDealProgress.snapTo(1f)
        } else {
            boardDealProgress.snapTo(0f)
            boardDealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codenames_grid"),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        for (row in 0 until CodenamesConstants.GRID_DIMENSION) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                for (col in 0 until CodenamesConstants.GRID_DIMENSION) {
                    val idx = row * CodenamesConstants.GRID_DIMENSION + col
                    val card = cnState.cards.getOrNull(idx)
                    if (card != null) {
                        val keycardHintColor = localKeycard?.colors?.getOrNull(idx)
                        val guessable = canInteractWithBoard &&
                            card.isGuessableFor(cnState.config.mode, cnState.duetClueGiverSide)
                        val staggerFraction = if (!animationsEnabled || GamePacingConfig.instantForTests) {
                            1f
                        } else {
                            ((boardDealProgress.value - idx * 0.016f) / 0.36f).coerceIn(0f, 1f)
                        }
                        CodenamesBoardCard(
                            card = card,
                            mode = cnState.config.mode,
                            keycardHintColor = keycardHintColor,
                            isSelected = selectedCardIndex == idx,
                            isPendingReveal = cnState.pendingRevealCardIndex == idx,
                            canTap = guessable,
                            palette = palette,
                            minHeight = tileMinHeight,
                            compact = compact,
                            onTap = { onCardTapped(idx) },
                            modifier = Modifier
                                .weight(1f)
                                .playableCardLift(
                                    isPlayable = guessable,
                                    isSelected = selectedCardIndex == idx,
                                    playableLift = 1.5.dp,
                                    selectedLift = 4.dp
                                )
                                .graphicsLayer {
                                    val s = 0.9f + 0.1f * staggerFraction
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - staggerFraction) * 10f
                                    alpha = 0.35f + 0.65f * staggerFraction
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CodenamesBoardCard(
    card: CodenamesCardState,
    mode: CodenamesMode,
    keycardHintColor: CodenamesCardColor?,
    isSelected: Boolean,
    isPendingReveal: Boolean,
    canTap: Boolean,
    palette: CodenamesCardPalette,
    minHeight: Dp,
    compact: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val revealedEffective: CodenamesCardColor? = when (mode) {
        CodenamesMode.CLASSIC_TEAMS -> card.revealedColor
        CodenamesMode.DUET_COOP -> when {
            card.isDuetAssassinRevealed -> CodenamesCardColor.ASSASSIN
            card.isDuetGreenSolved -> CodenamesCardColor.GREEN_AGENT
            else -> card.revealedColor
        }
    }

    val textColor = when (revealedEffective) {
        CodenamesCardColor.RED,
        CodenamesCardColor.BLUE,
        CodenamesCardColor.GREEN_AGENT -> Color(0xFFFFFCF7)
        CodenamesCardColor.NEUTRAL -> CodenamesDossierColors.NeutralInk
        CodenamesCardColor.ASSASSIN -> Color(0xFFFFECEC)
        null -> CodenamesDossierColors.ParchmentInk
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val effectiveFlipMs = if (GamePacingConfig.instantForTests || !animationsEnabled) 0 else animSpeed.scaleDurationMs(440)

    val tileContent: @Composable () -> Unit = {
        CodenamesDossierTileSurface(
            cardIndex = card.index,
            revealedEffective = revealedEffective,
            keycardHintColor = if (revealedEffective == null) keycardHintColor else null,
            isSelected = isSelected,
            canTap = canTap,
            palette = palette,
            minHeight = minHeight,
            onTap = onTap
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .padding(horizontal = if (compact) 2.dp else 4.dp, vertical = if (compact) 3.dp else 5.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = card.wordFa,
                        style = cnTightTextStyle(
                            MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 10.sp else 12.sp,
                            lineHeight = if (compact) 12.sp else 14.5.sp
                        ),
                        fontWeight = if (isSelected || revealedEffective != null) FontWeight.ExtraBold else FontWeight.Bold,
                        color = textColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (isPendingReveal) {
                        Text(
                            text = "...",
                            style = cnTightTextStyle(MaterialTheme.typography.labelSmall, 9.sp, 10.sp),
                            color = textColor.copy(alpha = 0.85f)
                        )
                    } else if (revealedEffective == CodenamesCardColor.ASSASSIN ||
                        (keycardHintColor == CodenamesCardColor.ASSASSIN && revealedEffective == null)
                    ) {
                        Text(
                            text = "☠ قاتل",
                            style = cnTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 8.sp else 9.5.sp,
                                lineHeight = 10.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = CodenamesDossierColors.AssassinCrimson
                        )
                    }
                }

                if (card.suggestedByPlayerIds.isNotEmpty() && revealedEffective == null) {
                    Surface(
                        shape = CircleShape,
                        color = CodenamesTablePalette.BrassMid,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("cn_card_suggest_badge_${card.index}")
                    ) {
                        Text(
                            text = cnBidiIsolate(PersianDigits.format(card.suggestedByPlayerIds.size)),
                            style = cnTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                tabularNums = true
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = CodenamesTablePalette.WalnutDeep,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                if (mode == CodenamesMode.DUET_COOP &&
                    revealedEffective == null &&
                    (card.revealedSideAColor == CodenamesCardColor.NEUTRAL || card.revealedSideBColor == CodenamesCardColor.NEUTRAL)
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (card.revealedSideAColor == CodenamesCardColor.NEUTRAL) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(palette.neutralFill, CircleShape)
                            )
                        }
                        if (card.revealedSideBColor == CodenamesCardColor.NEUTRAL) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(palette.blueAccent, CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }

    Card3DFlip(
        isFaceUp = revealedEffective != null,
        flipDurationMs = effectiveFlipMs,
        modifier = modifier,
        backContent = { tileContent() },
        frontContent = { tileContent() }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpymasterClueInputCard(
    clueWord: String,
    selectedCount: Int,
    compact: Boolean,
    onClueWordChanged: (String) -> Unit,
    onSelectCount: (Int) -> Unit,
    onSubmit: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_spymaster_clue_panel"),
        shape = RoundedCornerShape(14.dp),
        color = CodenamesTablePalette.WalnutCard,
        border = BorderStroke(1.2.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
        ) {
            Text(
                text = "ارسال سرنخ سرگروه (تک‌کلمه‌ای)",
                style = cnTightTextStyle(
                    MaterialTheme.typography.titleSmall,
                    fontSize = if (compact) 11.5.sp else 13.sp,
                    lineHeight = 15.sp
                ),
                fontWeight = FontWeight.Bold,
                color = CodenamesTablePalette.BrassBright
            )
            OutlinedTextField(
                value = clueWord,
                onValueChange = onClueWordChanged,
                label = { Text("واژه سرنخ (بدون فاصله)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CodenamesTablePalette.BrassBright,
                    unfocusedBorderColor = CodenamesTablePalette.BrassMid.copy(alpha = 0.5f),
                    focusedTextColor = CodenamesTablePalette.IvoryCream,
                    unfocusedTextColor = CodenamesTablePalette.IvoryCream,
                    focusedLabelColor = CodenamesTablePalette.BrassBright,
                    unfocusedLabelColor = CodenamesTablePalette.TextMutedWarm
                ),
                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cn_clue_word_input")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                (0..9).forEach { n ->
                    FilterChip(
                        selected = selectedCount == n,
                        onClick = { onSelectCount(n) },
                        label = {
                            Text(
                                text = cnBidiIsolate(PersianDigits.format(n)),
                                style = cnTightTextStyle(MaterialTheme.typography.labelMedium, 11.sp, 13.sp, tabularNums = true)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CodenamesTablePalette.BrassMid,
                            selectedLabelColor = CodenamesTablePalette.WalnutDeep,
                            containerColor = CodenamesTablePalette.ObsidianPlaque,
                            labelColor = CodenamesTablePalette.IvoryCream
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cn_clue_count_chip_$n")
                    )
                }
                FilterChip(
                    selected = selectedCount == CodenamesConstants.CLUE_COUNT_UNLIMITED,
                    onClick = { onSelectCount(CodenamesConstants.CLUE_COUNT_UNLIMITED) },
                    label = { Text("∞") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CodenamesTablePalette.BrassMid,
                        selectedLabelColor = CodenamesTablePalette.WalnutDeep,
                        containerColor = CodenamesTablePalette.ObsidianPlaque,
                        labelColor = CodenamesTablePalette.IvoryCream
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cn_clue_count_chip_unlimited")
                )
            }
            BeveledGameButton(
                text = "ارسال سرنخ",
                onClick = onSubmit,
                enabled = clueWord.trim().isNotEmpty(),
                icon = Icons.AutoMirrored.Filled.Send,
                topColor = CodenamesTablePalette.EmeraldAccent,
                bottomLipColor = Color(0xFF0A4E33),
                contentColor = Color.White,
                cornerRadius = 12.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("cn_submit_clue_button")
            )
        }
    }
}

@Composable
private fun OperativeActionBar(
    selectedCard: CodenamesCardState?,
    guessesRemaining: Int,
    guessesMadeThisTurn: Int,
    localPlayerId: PlayerId,
    compact: Boolean,
    onToggleSuggestion: () -> Unit,
    onConfirmGuess: () -> Unit,
    onEndGuessTurn: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_operative_action_bar"),
        shape = RoundedCornerShape(14.dp),
        color = CodenamesTablePalette.WalnutCard,
        border = BorderStroke(1.2.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.56f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 7.dp else 11.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
        ) {
            if (selectedCard != null) {
                val alreadySuggestedByMe = localPlayerId in selectedCard.suggestedByPlayerIds
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = onToggleSuggestion,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CodenamesTablePalette.ObsidianDossier,
                            contentColor = CodenamesTablePalette.BrassBright
                        ),
                        border = BorderStroke(1.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cn_toggle_suggest_button")
                    ) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (alreadySuggestedByMe) "برداشتن" else "پیشنهاد «${selectedCard.wordFa}»",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BeveledGameButton(
                        text = "تأیید: ${selectedCard.wordFa}",
                        onClick = onConfirmGuess,
                        icon = Icons.Filled.Check,
                        topColor = CodenamesTablePalette.EmeraldAccent,
                        bottomLipColor = Color(0xFF0A4E33),
                        contentColor = Color.White,
                        cornerRadius = 12.dp,
                        lipDepth = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cn_confirm_guess_button")
                    )
                }
            } else {
                Text(
                    text = "برای پیشنهاد یا حدس نهایی، روی یکی از کارت‌ها بزنید.",
                    style = cnTightTextStyle(
                        MaterialTheme.typography.bodySmall,
                        fontSize = if (compact) 10.5.sp else 12.sp,
                        lineHeight = 14.sp
                    ),
                    color = CodenamesTablePalette.TextMutedWarm
                )
            }

            OutlinedButton(
                onClick = onEndGuessTurn,
                enabled = guessesMadeThisTurn >= 1,
                border = BorderStroke(
                    1.dp,
                    if (guessesMadeThisTurn >= 1) CodenamesTablePalette.BrassBright.copy(alpha = 0.72f)
                    else CodenamesTablePalette.TextMutedWarm.copy(alpha = 0.25f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = CodenamesTablePalette.IvoryCream,
                    disabledContentColor = CodenamesTablePalette.TextMutedWarm.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("cn_end_turn_button")
            ) {
                val remLabel = if (guessesMadeThisTurn < 1) {
                    "پایان نوبت (حداقل ۱ حدس لازم است)"
                } else if (guessesRemaining == CodenamesConstants.GUESSES_UNLIMITED) {
                    "پایان نوبت حدس"
                } else {
                    "پایان نوبت (${cnBidiIsolate(PersianDigits.format(guessesRemaining))} حدس باقی)"
                }
                Text(text = remLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CodenamesMatchFinishedCard(
    cnState: CodenamesMatchState,
    palette: CodenamesCardPalette,
    compact: Boolean
) {
    val assassinLoss = cnState.finishReason == CodenamesMatchFinishReason.CLASSIC_ASSASSIN_HIT ||
        cnState.finishReason == CodenamesMatchFinishReason.DUET_ASSASSIN_HIT

    val winnerText = when (cnState.config.mode) {
        CodenamesMode.CLASSIC_TEAMS -> when (cnState.winningTeam) {
            CodenamesTeam.RED -> "پیروزی تیم قرمز!"
            CodenamesTeam.BLUE -> "پیروزی تیم آبی!"
            null -> "پایان مسابقه"
        }
        CodenamesMode.DUET_COOP -> if (cnState.duetVictory == true) {
            "پیروزی مشترک در مأموریت دوئت!"
        } else {
            "شکست تیم در مأموریت دوئت"
        }
    }

    val winnerAccent = when {
        assassinLoss -> CodenamesTablePalette.RubyBright
        cnState.winningTeam == CodenamesTeam.RED -> CodenamesTablePalette.RubyBright
        cnState.winningTeam == CodenamesTeam.BLUE -> CodenamesTablePalette.SapphireBright
        cnState.duetVictory == true -> CodenamesTablePalette.EmeraldBright
        else -> CodenamesTablePalette.BrassBright
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_match_finished_card"),
        shape = RoundedCornerShape(16.dp),
        color = CodenamesTablePalette.WalnutCard,
        border = BorderStroke(1.6.dp, cnBrassBorderBrush()),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 7.dp else 11.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
        ) {
            val finishCrestRes: Int? = when {
                assassinLoss -> R.drawable.ic_cn_assassin_skull
                cnState.winningTeam == CodenamesTeam.RED -> R.drawable.ic_cn_agent_red
                cnState.winningTeam == CodenamesTeam.BLUE -> R.drawable.ic_cn_agent_blue
                else -> null
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("cn_match_winner_banner")
            ) {
                Surface(
                    shape = CircleShape,
                    color = winnerAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.2.dp, winnerAccent.copy(alpha = 0.7f)),
                    modifier = Modifier.size(if (compact) 30.dp else 38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (finishCrestRes != null) {
                            Image(
                                painter = painterResource(id = finishCrestRes),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(if (compact) 24.dp else 30.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (assassinLoss) Icons.Filled.Warning else Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = winnerAccent,
                                modifier = Modifier.size(if (compact) 16.dp else 19.dp)
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = winnerText,
                        style = cnTightTextStyle(
                            MaterialTheme.typography.titleMedium,
                            fontSize = if (compact) 13.5.sp else 16.sp,
                            lineHeight = if (compact) 16.5.sp else 20.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = winnerAccent
                    )
                    Text(
                        text = cnState.finishReason?.titleFa ?: "پایان بازی کدنیمز",
                        style = cnTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 10.sp else 11.5.sp,
                            lineHeight = 13.5.sp
                        ),
                        color = CodenamesTablePalette.TextMutedWarm,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            cnState.standings.take(4).forEach { st ->
                val name = cnState.participants[st.playerId]?.displayName ?: st.playerId.value
                val roleTitle = cnState.roleAssignments[st.playerId]?.titleFa ?: ""
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CodenamesTablePalette.ObsidianPlaque,
                    border = BorderStroke(0.8.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cn_standing_${st.playerId.value}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = if (compact) 4.dp else 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${cnBidiIsolate(PersianDigits.format(st.rank))}. $name ($roleTitle)",
                            style = cnTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                fontSize = if (compact) 10.5.sp else 12.sp,
                                lineHeight = 14.sp
                            ),
                            color = CodenamesTablePalette.IvoryCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${cnBidiIsolate(PersianDigits.format(st.totalScore))} امتیاز",
                            style = cnTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                fontSize = if (compact) 10.5.sp else 11.5.sp,
                                lineHeight = 14.sp,
                                tabularNums = true
                            ),
                            fontWeight = FontWeight.Bold,
                            color = CodenamesTablePalette.BrassBright
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CodenamesResultsActionRow(
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
    compact: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BeveledGameButton(
            text = "دست دوباره",
            onClick = onPlayAgain,
            icon = Icons.Filled.Replay,
            topColor = CodenamesTablePalette.EmeraldAccent,
            bottomLipColor = Color(0xFF0A4E33),
            contentColor = Color.White,
            cornerRadius = 12.dp,
            lipDepth = 4.dp,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("cn_return_to_lobby_button")
        )
        OutlinedButton(
            onClick = onExit,
            border = BorderStroke(1.2.dp, CodenamesTablePalette.RubyBright.copy(alpha = 0.72f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CodenamesTablePalette.ObsidianDossier,
                contentColor = CodenamesTablePalette.RubyBright
            ),
            contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 14.dp, vertical = 6.dp),
            modifier = Modifier
                .weight(0.45f)
                .heightIn(min = 48.dp)
                .testTag("cn_results_exit_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(text = "خروج", maxLines = 1, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CodenamesClueHistoryCard(
    cnState: CodenamesMatchState,
    expanded: Boolean,
    onToggle: () -> Unit,
    compact: Boolean
) {
    Surface(
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_clue_history_toggle"),
        shape = RoundedCornerShape(12.dp),
        color = CodenamesTablePalette.ObsidianDossier,
        border = BorderStroke(1.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 8.dp else 11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = CodenamesTablePalette.BrassBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "تاریخچه سرنخ‌ها (${cnBidiIsolate(PersianDigits.format(cnState.clueHistory.size))})",
                        style = cnTightTextStyle(
                            MaterialTheme.typography.titleSmall,
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            lineHeight = 15.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = CodenamesTablePalette.IvoryCream
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = CodenamesTablePalette.BrassBright
                )
            }
            if (expanded) {
                Column(
                    modifier = Modifier.testTag("cn_clue_history_list"),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    cnState.clueHistory.asReversed().forEach { entry ->
                        val sideLabel = when {
                            entry.team != null -> entry.team.titleFa
                            entry.duetSide != null -> entry.duetSide.titleFa
                            else -> ""
                        }
                        Text(
                            text = "نوبت ${cnBidiIsolate(PersianDigits.format(entry.turnNumber))} ($sideLabel): «${entry.wordFa}» — ${cnBidiIsolate(entry.displayCountFa)}",
                            style = cnTightTextStyle(
                                MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            ),
                            color = CodenamesTablePalette.TextMutedWarm
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CodenamesEarlyTerminationBanner(
    vote: EarlyTerminationVoteState,
    localPlayerId: PlayerId,
    onVote: (Boolean) -> Unit
) {
    val myVote = vote.votes[localPlayerId]
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_early_term_banner"),
        shape = RoundedCornerShape(12.dp),
        color = CodenamesTablePalette.WalnutCard,
        border = BorderStroke(1.2.dp, CodenamesTablePalette.BrassBright.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "رأی‌گیری پایان زودهنگام بازی فعال است",
                style = MaterialTheme.typography.titleSmall,
                color = CodenamesTablePalette.BrassBright
            )
            if (myVote == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onVote(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = CodenamesTablePalette.RubyAccent),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("موافق پایان")
                    }
                    OutlinedButton(
                        onClick = { onVote(false) },
                        border = BorderStroke(1.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CodenamesTablePalette.IvoryCream),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ادامه بازی")
                    }
                }
            } else {
                Text(
                    text = if (myVote) "رأی شما ثبت شد: موافق پایان" else "رأی شما ثبت شد: ادامه بازی",
                    style = MaterialTheme.typography.labelMedium,
                    color = CodenamesTablePalette.TextMutedWarm
                )
            }
        }
    }
}

@Composable
internal fun CodenamesLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CodenamesTablePalette.WalnutCard,
        titleContentColor = CodenamesTablePalette.IvoryCream,
        textContentColor = CodenamesTablePalette.TextMutedWarm,
        title = { Text("خروج امن از اتاق", fontWeight = FontWeight.Bold) },
        text = { Text("آیا مطمئن هستید که می‌خواهید از بازی کدنیمز و اتاق خارج شوید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CodenamesTablePalette.RubyAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cn_leave_confirm_button")
            ) {
                Text("خروج")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = CodenamesTablePalette.BrassBright)
            }
        }
    )
}
