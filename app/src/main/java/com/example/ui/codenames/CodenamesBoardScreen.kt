package com.example.ui.codenames

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("codenames_dealing_pending_screen"),
        containerColor = MaterialTheme.colorScheme.background,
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
                    text = "در حال مهروموم‌کردن نقشه کلید با HPKE...",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "کلیدهای تأییدشده هم‌اتاقی‌ها: ${PersianDigits.format(snapshot.verifiedHpkeKeyCount)} نفر • واژه‌های کارت: ${PersianDigits.format(CodenamesConstants.BOARD_SIZE)}",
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

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("codenames_board_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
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
                .padding(innerPadding),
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
                        palette = palette
                    )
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

@Composable
private fun CodenamesScoreboardBar(
    cnState: CodenamesMatchState,
    nowLogicalMs: Long,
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

            val remainingMs = cnState.turnTimeRemainingMs(nowLogicalMs)
            if (remainingMs != null && cnState.phase != CodenamesPhase.MATCH_FINISHED) {
                val secs = ((remainingMs + 999L) / 1_000L).toInt()
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.testTag("codenames_timer_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = "تایمر نوبت",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "${PersianDigits.format(secs)} ثانیه",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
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
                "در حال راستی‌آزمایی SHA-256 و افشای کارت..."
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
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("codenames_active_clue_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "سرنخ فعال: ${clue.wordFa}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = clue.displayCountFa,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (localKeycard != null && cnState.phase != CodenamesPhase.MATCH_FINISHED) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (!hideKeycardOverlay) Modifier.testTag("codenames_keycard_secret_banner")
                            else Modifier.testTag("codenames_keycard_hidden_banner")
                        )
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
                            text = if (hideKeycardOverlay) {
                                "نقشه کلید محرمانه موقتاً مخفی است (ضد نگاه)."
                            } else if (cnState.config.mode == CodenamesMode.CLASSIC_TEAMS) {
                                "نمای سرگروه فعال: رنگ‌های کلید با HPKE فقط روی گوشی شما بازگشایی شده‌اند."
                            } else {
                                "نقشه کلید ${localKeycard.viewerRole.titleFa} با HPKE بازگشایی شده است."
                            },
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
                        CodenamesBoardCard(
                            card = card,
                            mode = cnState.config.mode,
                            keycardHintColor = keycardHintColor,
                            isSelected = selectedCardIndex == idx,
                            isPendingReveal = cnState.pendingRevealCardIndex == idx,
                            canTap = guessable,
                            palette = palette,
                            onTap = { onCardTapped(idx) },
                            modifier = Modifier.weight(1f)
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

    val (bgColor, textColor, borderStroke) = when {
        revealedEffective == CodenamesCardColor.RED -> Triple(
            palette.redFill,
            palette.redOnFill,
            BorderStroke(1.5.dp, palette.redFill)
        )
        revealedEffective == CodenamesCardColor.BLUE -> Triple(
            palette.blueFill,
            palette.blueOnFill,
            BorderStroke(1.5.dp, palette.blueFill)
        )
        revealedEffective == CodenamesCardColor.GREEN_AGENT -> Triple(
            palette.greenFill,
            palette.greenOnFill,
            BorderStroke(1.5.dp, palette.greenFill)
        )
        revealedEffective == CodenamesCardColor.NEUTRAL -> Triple(
            palette.neutralFill,
            palette.neutralOnFill,
            BorderStroke(1.5.dp, palette.neutralFill)
        )
        revealedEffective == CodenamesCardColor.ASSASSIN -> Triple(
            palette.assassinFill,
            palette.assassinOnFill,
            BorderStroke(2.dp, MaterialTheme.colorScheme.error)
        )
        keycardHintColor != null -> {
            val (tint, borderColor) = when (keycardHintColor) {
                CodenamesCardColor.RED -> palette.redTint to palette.redFill
                CodenamesCardColor.BLUE -> palette.blueTint to palette.blueFill
                CodenamesCardColor.GREEN_AGENT -> palette.greenTint to palette.greenFill
                CodenamesCardColor.NEUTRAL -> palette.neutralTint to palette.neutralFill
                CodenamesCardColor.ASSASSIN -> palette.assassinTint to palette.assassinFill
            }
            Triple(
                tint,
                MaterialTheme.colorScheme.onSurface,
                BorderStroke(2.dp, borderColor)
            )
        }
        isSelected -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
        )
        else -> Triple(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.onSurface,
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        )
    }

    OutlinedCard(
        onClick = onTap,
        enabled = canTap,
        modifier = modifier
            .heightIn(min = 60.dp)
            .testTag("cn_card_${card.index}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = bgColor,
            contentColor = textColor,
            disabledContainerColor = bgColor,
            disabledContentColor = textColor
        ),
        border = borderStroke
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
                    fontWeight = if (isSelected || revealedEffective != null) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (isPendingReveal) {
                    Text(
                        text = "...",
                        style = MaterialTheme.typography.labelSmall
                    )
                } else if (revealedEffective == CodenamesCardColor.ASSASSIN) {
                    Text(
                        text = "قاتل",
                        style = MaterialTheme.typography.labelSmall
                    )
                } else if (keycardHintColor == CodenamesCardColor.ASSASSIN && revealedEffective == null) {
                    Text(
                        text = "☠ قاتل",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.redAccent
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
            Text(
                text = winnerText,
                style = MaterialTheme.typography.headlineSmall,
                color = when (cnState.winningTeam) {
                    CodenamesTeam.RED -> palette.redAccent
                    CodenamesTeam.BLUE -> palette.blueAccent
                    null -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.testTag("cn_match_winner_banner")
            )
            cnState.finishReason?.let { reason ->
                Text(
                    text = reason.titleFa,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (cnState.fullRevealCommitmentVerified) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("cn_full_commitment_verified_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "تمام ۲۵ کارت کلید با تعهد SHA-256 تأیید و افشا شدند ✓",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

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
