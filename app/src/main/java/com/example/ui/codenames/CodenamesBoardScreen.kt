package com.example.ui.codenames

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.codenames.CodenamesCardColor
import com.example.game.codenames.CodenamesCardState
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesDuetSide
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
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.MatchVictoryHeader
import com.example.ui.components.playableCardLift
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopImpactShakePx
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.R
import com.example.ui.theme.SaffronGold
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalSessionChatAction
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
    val isDark = isSystemInDarkTheme()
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

    GameTableBackground(
        theme = GameSurfaceTheme.WOOD_BOARD,
        backdropDrawableRes = R.drawable.bg_game_codenames,
        backdropScrimAlpha = 0.28f,
        modifier = modifier
    ) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("codenames_dealing_pending_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text(
                    text = "در حال آماده‌سازی نقشه بازی...",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "بازیکنان حاضر: ${PersianDigits.format(cnState.participants.size)} نفر • واژه‌های کارت: ${PersianDigits.format(CodenamesConstants.BOARD_SIZE)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = { showLeaveDialog = true },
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    BackHandler { showLeaveDialog = true }

    // پاک کردن انتخاب موقت هر زمان کارت کشف یا نوبت عوض شد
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
    val showKeycardColors = localKeycard != null && !hideKeycardOverlay && cnState.phase != CodenamesPhase.MATCH_FINISHED
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val assassinRevealed = cnState.cards.any {
        it.revealedColor == CodenamesCardColor.ASSASSIN || it.isDuetAssassinRevealed
    }
    val assassinShakePx = rememberTabletopImpactShakePx(
        triggerKey = if (assassinRevealed) "cn_assassin_${cnState.matchId}" else null,
        amplitudePx = 18f,
        enabled = animationsEnabled
    )
    val assassinVignetteAlpha = remember(cnState.matchId) { Animatable(0f) }
    var seenInitialAssassin by remember(cnState.matchId) { mutableStateOf(false) }
    LaunchedEffect(assassinRevealed, animationsEnabled) {
        if (!seenInitialAssassin) {
            seenInitialAssassin = true
            return@LaunchedEffect
        }
        if (assassinRevealed && animationsEnabled) {
            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
            assassinVignetteAlpha.snapTo(0.42f)
            assassinVignetteAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        } else {
            assassinVignetteAlpha.snapTo(0f)
        }
    }

    val isMatchFinished = cnState.phase == CodenamesPhase.MATCH_FINISHED
    LaunchedEffect(isMatchFinished) {
        if (isMatchFinished) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }
    val targetSpotlightColor = when {
        isMatchFinished -> SaffronGold
        cnState.config.mode == CodenamesMode.CLASSIC_TEAMS && cnState.currentTeam == CodenamesTeam.RED -> palette.redAccent
        cnState.config.mode == CodenamesMode.CLASSIC_TEAMS && cnState.currentTeam == CodenamesTeam.BLUE -> palette.blueAccent
        cnState.config.mode == CodenamesMode.DUET_COOP -> palette.greenAccent
        else -> palette.blueAccent
    }
    val animatedSpotlightColor by animateColorAsState(
        targetValue = targetSpotlightColor,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "cn_team_spotlight"
    )

    GameTableBackground(
        theme = GameSurfaceTheme.WOOD_BOARD,
        backdropDrawableRes = R.drawable.bg_game_codenames,
        backdropScrimAlpha = 0.28f,
        modifier = modifier
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(
                        (if (isMatchFinished) SaffronGold else animatedSpotlightColor).copy(alpha = if (isMatchFinished) 0.24f else 0.16f),
                        Color.Transparent
                    ),
                    radius = 950f
                )
            )
    )
    ConfettiCannonOverlay(
        active = isMatchFinished && animationsEnabled && !GamePacingConfig.instantForTests,
        modifier = Modifier.zIndex(20f)
    )
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("codenames_board_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
                ),
                title = {
                    Column {
                        Text(
                            text = "کدنیمز",
                            style = MaterialTheme.typography.titleLarge
                        )
                        val roleTitle = localRole?.titleFa ?: "تماشاگر"
                        Text(
                            text = "نقش شما: $roleTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    LocalSessionChatAction.current?.invoke()
                    if (cnState.config.mode == CodenamesMode.DUET_COOP) {
                        IconButton(
                            onClick = { showDuetInfoTip = !showDuetInfoTip },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("cn_duet_info_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "راهنمای حالت دوئت",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (localKeycard != null && cnState.phase != CodenamesPhase.MATCH_FINISHED) {
                        IconButton(
                            onClick = { hideKeycardOverlay = !hideKeycardOverlay },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("codenames_toggle_keycard_button")
                        ) {
                            Icon(
                                imageVector = if (hideKeycardOverlay) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = if (hideKeycardOverlay) "نمایش نقشه کلید" else "مخفی کردن نقشه کلید",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (cnState.phase != CodenamesPhase.MATCH_FINISHED) {
                        IconButton(
                            onClick = onProposeEarlyTermination,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("cn_early_term_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = "پیشنهاد پایان زودهنگام"
                            )
                        }
                    }
                    IconButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("cn_leave_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج از اتاق",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .graphicsLayer { translationX = assassinShakePx },
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .navigationBarsPadding()
                    .testTag("codenames_board_list"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                snapshot.roomState.activeVote?.takeIf { it.isOpen }?.let { vote ->
                    item(key = "early_vote") {
                        CodenamesEarlyTerminationBanner(
                            vote = vote,
                            localPlayerId = snapshot.localPlayerId,
                            onVote = onCastEarlyTerminationVote
                        )
                    }
                }

                // ۱. نوار امتیاز / وضعیت مأموران + تایمر
                item(key = "scoreboard_bar") {
                    CodenamesScoreboardBar(
                        cnState = cnState,
                        nowLogicalMs = snapshot.currentMonotonicMs,
                        syncedTurnRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.CODENAMES_TURN],
                        palette = palette
                    )
                }

                if (cnState.config.mode == CodenamesMode.DUET_COOP && showDuetInfoTip && cnState.phase != CodenamesPhase.MATCH_FINISHED) {
                    item(key = "duet_info_tip") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cn_duet_info_tip")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "حالت دوئت: نقشه هر طرف متفاوت است (۹ سبز و ۳ قاتل)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { showDuetInfoTip = false },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("cn_duet_info_dismiss_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "بستن راهنما",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // ۲. بنر وضعیت نوبت و سرنخ فعال
                item(key = "turn_banner") {
                    CodenamesTurnAndClueBanner(
                        cnState = cnState,
                        localPlayerId = snapshot.localPlayerId,
                        localKeycard = localKeycard,
                        hideKeycardOverlay = hideKeycardOverlay,
                        palette = palette
                    )
                }

                if (!errorFa.isNullOrBlank()) {
                    item(key = "err_banner") {
                        ErrorMessageCard(message = errorFa, testTag = "cn_board_error_banner")
                    }
                }

                // ۳. شبکه ۵×۵ کارت‌های فارسی
                item(key = "board_grid") {
                    CodenamesFiveByFiveGrid(
                        cnState = cnState,
                        localKeycard = if (showKeycardColors) localKeycard else null,
                        selectedCardIndex = selectedCardIndex,
                        canInteractWithBoard = canLocalGuess,
                        palette = palette,
                        onCardTapped = { idx ->
                            selectedCardIndex = if (selectedCardIndex == idx) null else idx
                        }
                    )
                }

                // ۴. پنل سرنخ‌دادن سرگروه (فقط برای سرگروه نوبت فعلی)
                if (canLocalSubmitClue) {
                    item(key = "spymaster_clue_panel") {
                        SpymasterClueInputCard(
                            clueWord = clueWordInput,
                            selectedCount = selectedClueCount,
                            onClueWordChanged = { clueWordInput = it.take(24) },
                            onSelectCount = { selectedClueCount = it },
                            onSubmit = { onSubmitClue(clueWordInput, selectedClueCount) }
                        )
                    }
                }

                // ۵. پنل عمل هم‌تیمی‌ها برای پیشنهاد یا تأیید نهایی کارت + پایان نوبت
                if (canLocalGuess) {
                    item(key = "operative_actions") {
                        val selectedCard = selectedCardIndex?.let { cnState.cards.getOrNull(it) }
                        OperativeActionBar(
                            selectedCard = selectedCard,
                            guessesRemaining = cnState.guessesRemaining,
                            guessesMadeThisTurn = cnState.guessesMadeThisTurn,
                            localPlayerId = snapshot.localPlayerId,
                            onToggleSuggestion = {
                                selectedCard?.let { onToggleSuggestion(it.index) }
                            },
                            onConfirmGuess = {
                                selectedCard?.let {
                                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                    onConfirmGuess(it.index)
                                    selectedCardIndex = null
                                }
                            },
                            onEndGuessTurn = onEndGuessTurn
                        )
                    }
                }

                // ۶. کارت پایان بازی و جدول رده‌بندی
                if (cnState.phase == CodenamesPhase.MATCH_FINISHED) {
                    item(key = "match_finished") {
                        CodenamesMatchFinishedCard(
                            cnState = cnState,
                            palette = palette
                        )
                    }
                    item(key = "match_finished_return_cta") {
                        Button(
                            onClick = onReturnToLobby,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("cn_return_to_lobby_button")
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("بازگشت به لابی اتاق")
                        }
                    }
                }

                // ۷. تاریخچه سرنخ‌ها (بازشو)
                if (cnState.clueHistory.isNotEmpty()) {
                    item(key = "clue_history") {
                        OutlinedCard(
                            onClick = { showClueHistory = !showClueHistory },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cn_clue_history_toggle"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.History,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "تاریخچه سرنخ‌ها (${PersianDigits.format(cnState.clueHistory.size)})",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showClueHistory) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                                if (showClueHistory) {
                                    Column(
                                        modifier = Modifier.testTag("cn_clue_history_list"),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        cnState.clueHistory.asReversed().forEach { entry ->
                                            val sideLabel = when {
                                                entry.team != null -> entry.team.titleFa
                                                entry.duetSide != null -> entry.duetSide.titleFa
                                                else -> ""
                                            }
                                            Text(
                                                text = "نوبت ${PersianDigits.format(entry.turnNumber)} ($sideLabel): «${entry.wordFa}» — ${entry.displayCountFa}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }

    if (assassinVignetteAlpha.value > 0.01f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.error.copy(alpha = assassinVignetteAlpha.value))
        )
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
private fun CodenamesScoreboardBar(
    cnState: CodenamesMatchState,
    nowLogicalMs: Long,
    syncedTurnRemainingMs: Long?,
    palette: CodenamesCardPalette
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codenames_scoreboard_bar"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (cnState.config.mode == CodenamesMode.CLASSIC_TEAMS) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScorePill(
                        label = "قرمز: ${PersianDigits.format(cnState.redRemaining)}",
                        container = palette.redFill,
                        content = palette.redOnFill,
                        tag = "cn_red_remaining_badge"
                    )
                    ScorePill(
                        label = "آبی: ${PersianDigits.format(cnState.blueRemaining)}",
                        container = palette.blueFill,
                        content = palette.blueOnFill,
                        tag = "cn_blue_remaining_badge"
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScorePill(
                        label = "مأمور سبز: ${PersianDigits.format(cnState.duetAgentsFound)}/${PersianDigits.format(CodenamesConstants.DUET_TOTAL_GREEN_AGENTS)}",
                        container = palette.greenFill,
                        content = palette.greenOnFill,
                        tag = "cn_duet_progress_badge"
                    )
                    ScorePill(
                        label = "ژتون: ${PersianDigits.format(cnState.duetTokensRemaining)}",
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                        tag = "cn_duet_tokens_badge"
                    )
                }
            }

            val baseRemainingMs = syncedTurnRemainingMs ?: cnState.turnTimeRemainingMs(nowLogicalMs)
            val liveRemainingMs = rememberSyncedCountdownRemainingMs(
                phaseInstanceKey = "cn:${cnState.matchId}:${cnState.turnCounter}:${cnState.phase}:${cnState.turnPhaseStartedAtLogicalMs}",
                baseRemainingMs = baseRemainingMs,
                isActive = baseRemainingMs != null && cnState.phase != CodenamesPhase.MATCH_FINISHED
            )
            if (liveRemainingMs != null && cnState.phase != CodenamesPhase.MATCH_FINISHED) {
                CompactGamePhaseTimerPill(
                    remainingMs = liveRemainingMs,
                    urgentThresholdSec = 3,
                    unitSuffix = " ثانیه",
                    testTag = "codenames_timer_chip"
                )
            }
        }
    }
}

@Composable
private fun ScorePill(
    label: String,
    container: Color,
    content: Color,
    tag: String
) {
    Surface(
        shape = CircleShape,
        color = container,
        modifier = Modifier.testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CodenamesTurnAndClueBanner(
    cnState: CodenamesMatchState,
    localPlayerId: PlayerId,
    localKeycard: CodenamesPrivateKeycard?,
    hideKeycardOverlay: Boolean,
    palette: CodenamesCardPalette
) {
    val activeTeamColor = when {
        cnState.config.mode == CodenamesMode.CLASSIC_TEAMS && cnState.currentTeam == CodenamesTeam.RED -> palette.redTint
        cnState.config.mode == CodenamesMode.CLASSIC_TEAMS && cnState.currentTeam == CodenamesTeam.BLUE -> palette.blueTint
        cnState.config.mode == CodenamesMode.DUET_COOP -> palette.greenTint
        else -> MaterialTheme.colorScheme.surfaceVariant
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
                    "نوبت شما ($sideLabel): برای همکار خود سرنخ بفرستید"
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
                    "حدس نامحدود"
                } else {
                    "باقی‌مانده: ${PersianDigits.format(cnState.guessesRemaining)} حدس"
                }
                if (cnState.isActiveGuesserForCurrentTurn(localPlayerId)) {
                    "نوبت حدس $teamLabel ($remText)"
                } else {
                    "بازیکنان $teamLabel در حال حدس زدن هستند ($remText)"
                }
            } else {
                val guesserSide = cnState.duetClueGiverSide?.opposite()?.titleFa ?: ""
                val remText = if (cnState.guessesRemaining == CodenamesConstants.GUESSES_UNLIMITED) {
                    "حدس نامحدود"
                } else {
                    "باقی‌مانده: ${PersianDigits.format(cnState.guessesRemaining)} حدس"
                }
                if (cnState.isActiveGuesserForCurrentTurn(localPlayerId)) {
                    "نوبت حدس شما ($guesserSide • $remText)"
                } else {
                    "$guesserSide در حال حدس زدن است ($remText)"
                }
            }
        }
        CodenamesPhase.MATCH_FINISHED -> "مسابقه به پایان رسید"
        else -> "آماده‌سازی بازی..."
    }

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codenames_turn_banner"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = activeTeamColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = turnText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            val clue = cnState.currentClue
            if (clue != null && cnState.phase == CodenamesPhase.OPERATIVE_GUESS) {
                val clueAccent = when {
                    cnState.config.mode == CodenamesMode.CLASSIC_TEAMS && cnState.currentTeam == CodenamesTeam.RED -> palette.redAccent
                    cnState.config.mode == CodenamesMode.CLASSIC_TEAMS && cnState.currentTeam == CodenamesTeam.BLUE -> palette.blueAccent
                    cnState.config.mode == CodenamesMode.DUET_COOP -> palette.greenAccent
                    else -> MaterialTheme.colorScheme.primary
                }
                GameMomentBanner(
                    titleFa = "سرنخ فعال: ${clue.wordFa}",
                    subtitleFa = "تعداد کارت: ${clue.displayCountFa}",
                    icon = Icons.Filled.TouchApp,
                    accentColor = clueAccent,
                    modifier = Modifier.testTag("codenames_active_clue_banner")
                )
            }

            if (localKeycard != null && hideKeycardOverlay && cnState.phase != CodenamesPhase.MATCH_FINISHED) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("codenames_keycard_hidden_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "نقشه کلید موقتاً مخفی است (ضد نگاه).",
                            style = MaterialTheme.typography.labelSmall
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
    onCardTapped: (Int) -> Unit
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val boardDealProgress = remember(cnState.matchId) { Animatable(if (animationsEnabled) 0f else 1f) }
    LaunchedEffect(cnState.matchId, animationsEnabled) {
        if (!animationsEnabled) {
            boardDealProgress.snapTo(1f)
        } else {
            boardDealProgress.snapTo(0f)
            boardDealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codenames_grid"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (row in 0 until CodenamesConstants.GRID_DIMENSION) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (col in 0 until CodenamesConstants.GRID_DIMENSION) {
                    val idx = row * CodenamesConstants.GRID_DIMENSION + col
                    val card = cnState.cards.getOrNull(idx)
                    if (card != null) {
                        val keycardHintColor = localKeycard?.colors?.getOrNull(idx)
                        val guessable = canInteractWithBoard &&
                            card.isGuessableFor(cnState.config.mode, cnState.duetClueGiverSide)
                        val staggerFraction = if (!animationsEnabled) {
                            1f
                        } else {
                            ((boardDealProgress.value - idx * 0.018f) / 0.38f).coerceIn(0f, 1f)
                        }
                        CodenamesBoardCard(
                            card = card,
                            mode = cnState.config.mode,
                            keycardHintColor = keycardHintColor,
                            isSelected = selectedCardIndex == idx,
                            isPendingReveal = cnState.pendingRevealCardIndex == idx,
                            canTap = guessable,
                            palette = palette,
                            onTap = { onCardTapped(idx) },
                            modifier = Modifier
                                .weight(1f)
                                .playableCardLift(
                                    isPlayable = guessable,
                                    isSelected = selectedCardIndex == idx,
                                    playableLift = 2.dp,
                                    selectedLift = 5.dp
                                )
                                .graphicsLayer {
                                    val s = 0.88f + 0.12f * staggerFraction
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - staggerFraction) * 14f
                                    alpha = 0.3f + 0.7f * staggerFraction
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
    val effectiveFlipMs = if (GamePacingConfig.instantForTests || !animationsEnabled) 0 else 550

    val tileContent: @Composable () -> Unit = {
        CodenamesDossierTileSurface(
            cardIndex = card.index,
            revealedEffective = revealedEffective,
            keycardHintColor = if (revealedEffective == null) keycardHintColor else null,
            isSelected = isSelected,
            canTap = canTap,
            palette = palette,
            onTap = onTap
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = card.wordFa,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected || revealedEffective != null) FontWeight.Bold else FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (isPendingReveal) {
                        Text(
                            text = "...",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.85f)
                        )
                    } else if (revealedEffective == CodenamesCardColor.ASSASSIN) {
                        Text(
                            text = "☠ قاتل",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = CodenamesDossierColors.AssassinCrimson
                        )
                    } else if (keycardHintColor == CodenamesCardColor.ASSASSIN && revealedEffective == null) {
                        Text(
                            text = "☠ قاتل",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CodenamesDossierColors.AssassinCrimson
                        )
                    }
                }

                if (card.suggestedByPlayerIds.isNotEmpty() && revealedEffective == null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("cn_card_suggest_badge_${card.index}")
                    ) {
                        Text(
                            text = PersianDigits.format(card.suggestedByPlayerIds.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

            // در حالت دوئت، نشانگر کوچک شهروند بررسی‌شده برای سمت الف یا ب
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
                                .size(7.dp)
                                .background(palette.neutralFill, CircleShape)
                        )
                    }
                    if (card.revealedSideBColor == CodenamesCardColor.NEUTRAL) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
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
    onClueWordChanged: (String) -> Unit,
    onSelectCount: (Int) -> Unit,
    onSubmit: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_spymaster_clue_panel"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ارسال سرنخ سرگروه (تک‌کلمه‌ای)",
                style = MaterialTheme.typography.titleSmall
            )
            OutlinedTextField(
                value = clueWord,
                onValueChange = onClueWordChanged,
                label = { Text("واژه سرنخ (بدون فاصله)") },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cn_clue_word_input")
            )
            Text(
                text = "تعداد کارت‌های مرتبط (تیم شما تا تعداد + ۱ فرصت حدس خواهد داشت):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (0..9).forEach { n ->
                    FilterChip(
                        selected = selectedCount == n,
                        onClick = { onSelectCount(n) },
                        label = { Text(PersianDigits.format(n)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cn_clue_count_chip_$n")
                    )
                }
                FilterChip(
                    selected = selectedCount == CodenamesConstants.CLUE_COUNT_UNLIMITED,
                    onClick = { onSelectCount(CodenamesConstants.CLUE_COUNT_UNLIMITED) },
                    label = { Text("∞ نامحدود") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cn_clue_count_chip_unlimited")
                )
            }
            Button(
                onClick = onSubmit,
                enabled = clueWord.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("cn_submit_clue_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("ارسال سرنخ")
            }
        }
    }
}

@Composable
private fun OperativeActionBar(
    selectedCard: CodenamesCardState?,
    guessesRemaining: Int,
    guessesMadeThisTurn: Int,
    localPlayerId: PlayerId,
    onToggleSuggestion: () -> Unit,
    onConfirmGuess: () -> Unit,
    onEndGuessTurn: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_operative_action_bar"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedCard != null) {
                val alreadySuggestedByMe = localPlayerId in selectedCard.suggestedByPlayerIds
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onToggleSuggestion,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cn_toggle_suggest_button")
                    ) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (alreadySuggestedByMe) "برداشتن پیشنهاد" else "پیشنهاد «${selectedCard.wordFa}»")
                    }
                    Button(
                        onClick = onConfirmGuess,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cn_confirm_guess_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تأیید انتخاب: ${selectedCard.wordFa}")
                    }
                }
            } else {
                Text(
                    text = "برای پیشنهاد یا انتخاب نهایی، روی یکی از کارت‌های روی صفحه بزنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onEndGuessTurn,
                enabled = guessesMadeThisTurn >= 1,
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
                    "پایان نوبت حدس (${PersianDigits.format(guessesRemaining)} حدس باقی)"
                }
                Text(remLabel)
            }
        }
    }
}

@Composable
private fun CodenamesMatchFinishedCard(
    cnState: CodenamesMatchState,
    palette: CodenamesCardPalette
) {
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

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_match_finished_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val winnerAccent = when (cnState.winningTeam) {
                CodenamesTeam.RED -> palette.redAccent
                CodenamesTeam.BLUE -> palette.blueAccent
                null -> if (cnState.duetVictory == true) palette.greenAccent else SaffronGold
            }
            MatchVictoryHeader(
                titleFa = winnerText,
                subtitleFa = cnState.finishReason?.titleFa ?: "پایان بازی کدنیمز",
                accentColor = winnerAccent,
                icon = Icons.Filled.EmojiEvents,
                modifier = Modifier.testTag("cn_match_winner_banner")
            )

            cnState.standings.forEach { st ->
                val name = cnState.participants[st.playerId]?.displayName ?: st.playerId.value
                val roleTitle = cnState.roleAssignments[st.playerId]?.titleFa ?: ""
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cn_standing_${st.playerId.value}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "رتبه ${PersianDigits.format(st.rank)}: $name ($roleTitle)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${PersianDigits.format(st.totalScore)} امتیاز",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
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
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cn_early_term_banner"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "رأی‌گیری پایان زودهنگام بازی فعال است",
                style = MaterialTheme.typography.titleSmall
            )
            if (myVote == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onVote(true) },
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
                    style = MaterialTheme.typography.labelMedium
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
        title = { Text("خروج امن از اتاق") },
        text = { Text("آیا مطمئن هستید که می‌خواهید از بازی کدنیمز و اتاق خارج شوید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("خروج")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف")
            }
        }
    )
}
