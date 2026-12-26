package com.example.ui.khafashi

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.khafashi.KhafashiConstants
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.activeTurnGlow
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiPhase
import com.example.game.khafashi.KhafashiStepExpectation
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.SyncedCountdownPill
import com.example.ui.components.SyncedCountdownProgressBar
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopImpactShakePx
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.R
import com.example.ui.theme.KhafashiAmberAccent
import com.example.ui.theme.KhafashiAmberContainerDark
import com.example.ui.theme.KhafashiAmberContainerLight
import com.example.ui.theme.KhafashiCrimsonMistake
import com.example.ui.theme.KhafashiNightBorderDark
import com.example.ui.theme.KhafashiNightBorderLight
import com.example.ui.theme.KhafashiNightSurfaceDark
import com.example.ui.theme.KhafashiNightSurfaceLight
import com.example.ui.theme.SaffronGoldDarkContainer
import com.example.ui.theme.SaffronGoldLight

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KhafashiGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    khState: KhafashiMatchState,
    errorFa: String?,
    onStartCountingRound: () -> Unit,
    onCompleteStep: (Int) -> Unit,
    onReportMistake: (PlayerId?) -> Unit,
    onConfirmMistake: () -> Unit,
    onDismissMistake: () -> Unit,
    onAcknowledgeNewRule: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val isMyTurn = khState.phase == KhafashiPhase.COUNTING && khState.currentTurnPlayerId == localId
    val turnPlayerName = khState.currentTurnPlayerId?.let { id ->
        khState.participants[id]?.displayName ?: id.value
    } ?: "—"

    val isDark = isSystemInDarkTheme()
    val arenaSurface = if (isDark) KhafashiNightSurfaceDark else KhafashiNightSurfaceLight
    val arenaBorder = if (isDark) KhafashiNightBorderDark else KhafashiNightBorderLight
    val amberContainer = if (isDark) KhafashiAmberContainerDark else KhafashiAmberContainerLight
    val amberTextAccent = if (isDark) SaffronGoldLight else SaffronGoldDarkContainer

    var showMenu by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var expandRefereeRules by remember(khState.phase, khState.turnSequenceNumber) {
        mutableStateOf(false)
    }

    BackHandler { showLeaveDialog = true }

    val totalTurnTimerMs = khState.config.turnTimerMs
    val baseTurnRemainingMs = if (khState.phase == KhafashiPhase.COUNTING && totalTurnTimerMs != null) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.KHAFASHI_TURN]
            ?: khState.remainingTurnTimeMs(snapshot.currentMonotonicMs)
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "kh:${khState.matchId}:${khState.completedRunsCount}:${khState.roundAttemptSeq}:${khState.currentStep}:${khState.turnSequenceNumber}:${khState.turnStartedAtLogicalMs}",
        baseRemainingMs = baseTurnRemainingMs,
        isActive = khState.phase == KhafashiPhase.COUNTING && totalTurnTimerMs != null
    )
    val urgentThresholdSec = if ((totalTurnTimerMs ?: 0L) <= 5_000L) 1 else 3

    val totalMistakes = remember(khState.mistakesByPlayer) { khState.mistakesByPlayer.values.sum() }
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val stepPopScale = remember { Animatable(1f) }
    LaunchedEffect(khState.currentStep, khState.turnSequenceNumber, animationsEnabled) {
        if (animationsEnabled && khState.phase == KhafashiPhase.COUNTING) {
            stepPopScale.snapTo(1.16f)
            stepPopScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        } else {
            stepPopScale.snapTo(1f)
        }
    }
    val mistakeTrigger = if (totalMistakes > 0) "kh_mistake:$totalMistakes" else null
    val mistakeShakePx = rememberTabletopImpactShakePx(triggerKey = mistakeTrigger)
    LaunchedEffect(mistakeTrigger) {
        if (mistakeTrigger != null) {
            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
        }
    }

    GameTableBackground(
        theme = GameSurfaceTheme.PARTY_STAGE,
        backdropDrawableRes = R.drawable.bg_game_khafashi,
        backdropScrimAlpha = 0.22f,
        modifier = modifier
    ) {
    ConfettiCannonOverlay(
        active = khState.phase == KhafashiPhase.MATCH_FINISHED && animationsEnabled && !GamePacingConfig.instantForTests
    )
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { translationX = mistakeShakePx }
            .testTag("khafashi_gameplay_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                title = {
                    Column {
                        Text(
                            text = "خفاشی (۱ تا ۲۰)",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "مأموریت بازشده: ${PersianDigits.format(khState.unlockedMissionsCount)} از ${PersianDigits.format(khState.config.difficulty.missionCount)} • ${khState.config.difficulty.titleFa}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("kh_mission_progress")
                        )
                    }
                },
                actions = {
                    LocalSessionChatAction.current?.invoke()
                    if (liveRemainingMs != null && khState.phase == KhafashiPhase.COUNTING) {
                        SyncedCountdownPill(
                            remainingMs = liveRemainingMs,
                            urgentThresholdSec = urgentThresholdSec,
                            normalContainerColor = amberContainer,
                            normalContentColor = MaterialTheme.colorScheme.onSurface,
                            unitSuffix = " ث",
                            textStyle = MaterialTheme.typography.labelLarge,
                            testTag = "kh_turn_timer_chip",
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("kh_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "گزینه‌های مسابقه")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("پیشنهاد پایان زودهنگام بازی") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onProposeEarlyTermination()
                                },
                                modifier = Modifier.testTag("kh_propose_early_termination_item")
                            )
                            DropdownMenuItem(
                                text = { Text("خروج امن از اتاق") },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showLeaveDialog = true
                                }
                            )
                        }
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
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding()
                    .testTag("khafashi_gameplay_list"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (room.activeVote?.isOpen == true) {
                    item(key = "kh_early_vote") {
                        EarlyTerminationVoteBanner(
                            roomState = room,
                            localPlayerId = localId,
                            nowMonotonicMs = snapshot.currentMonotonicMs,
                            onCastVote = onCastEarlyTerminationVote,
                            syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                            syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                        )
                    }
                }

                if (!errorFa.isNullOrBlank()) {
                    item(key = "kh_error") {
                        ErrorMessageCard(message = errorFa, testTag = "kh_error_banner")
                    }
                }

                if (liveRemainingMs != null && totalTurnTimerMs != null && khState.phase == KhafashiPhase.COUNTING) {
                    item(key = "kh_pulsing_timer_bar") {
                        val remSec = ((liveRemainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
                        val totSec = ((totalTurnTimerMs + 999L) / 1_000L).toInt().coerceAtLeast(1)
                        PulsingUrgentTimerBar(
                            remainingSeconds = remSec,
                            totalSeconds = maxOf(totSec, remSec),
                            barHeight = 8.dp
                        )
                    }
                }

                // ردیف بازیکنان با قلب‌های خطا و نوبت فعال
                item(key = "kh_players_strip") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kh_players_strip"),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        items(khState.turnOrder, key = { it.value }) { pid ->
                            val participant = khState.participants[pid] ?: return@items
                            val mistakes = khState.mistakesByPlayer[pid] ?: 0
                            val isTurn = khState.currentTurnPlayerId == pid && khState.phase == KhafashiPhase.COUNTING
                            val isLocal = pid == localId
                            val remainingLives = (khState.config.mistakeLimit - mistakes).coerceAtLeast(0)
                            OutlinedCard(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = if (isTurn) {
                                        amberContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (isTurn) 2.dp else 1.dp,
                                    color = if (isTurn) {
                                        KhafashiAmberAccent
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .activeTurnGlow(isTurn = isTurn, glowColor = KhafashiAmberAccent, cornerRadius = 12.dp)
                                    .testTag("kh_player_pill_${pid.value}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PlayerAvatarBadge(
                                            avatarToken = snapshot.participantAvatars[pid]
                                                ?: if (isLocal) snapshot.localAvatarToken else null,
                                            displayName = participant.displayName,
                                            fallbackSeed = pid.value,
                                            size = 24.dp,
                                            isTurn = isTurn
                                        )
                                        Text(
                                            text = if (isLocal) "${participant.displayName} (شما)" else participant.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 112.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        repeat(khState.config.mistakeLimit) { idx ->
                                            val hasLife = idx < remainingLives
                                            Icon(
                                                imageVector = if (hasLife) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = if (hasLife) {
                                                    KhafashiCrimsonMistake
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                }
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${PersianDigits.format(mistakes)}/${PersianDigits.format(khState.config.mistakeLimit)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (khState.phase) {
                    KhafashiPhase.INITIAL_SWAP_PREVIEW -> {
                        item(key = "kh_initial_swap") {
                            KhafashiCardFrame(
                                highlighted = true,
                                accentColor = KhafashiNocturnalPalette.MoonGold,
                                modifier = Modifier.testTag("kh_initial_swap_card")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = null,
                                            tint = KhafashiNocturnalPalette.MoonGold
                                        )
                                        Text(
                                            text = "جابه‌جایی دائمی اعداد اولیه",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = KhafashiNocturnalPalette.TextPrimary
                                        )
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.16f),
                                        border = BorderStroke(1.2.dp, KhafashiNocturnalPalette.MoonGold)
                                    ) {
                                        Text(
                                            text = "${PersianDigits.format(khState.swapNumberA)}  ⇄  ${PersianDigits.format(khState.swapNumberB)}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = KhafashiNocturnalPalette.MoonGold,
                                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                                        )
                                    }
                                    Text(
                                        text = "به یاد بسپارید: از ابتدا تا پایان بازی، به‌جای عدد ${PersianDigits.format(khState.swapNumberA)} باید بگویید «${PersianDigits.format(khState.swapNumberB)}» و به‌جای ${PersianDigits.format(khState.swapNumberB)} بگویید «${PersianDigits.format(khState.swapNumberA)}»!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KhafashiNocturnalPalette.TextMuted
                                    )
                                    Text(
                                        text = "شروع‌کننده دور اول: $turnPlayerName",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = KhafashiNocturnalPalette.MoonCyan
                                    )
                                    Button(
                                        onClick = onStartCountingRound,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("kh_start_counting_button")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("به خاطر سپردم — شروع شمارش از ۱")
                                    }
                                }
                            }
                        }
                    }

                    KhafashiPhase.NEW_RULE_REVEAL -> {
                        val newestMission = khState.latestVisibleRule
                        item(key = "kh_new_rule_reveal") {
                            var ruleFlipped by remember(newestMission?.targetNumber, khState.unlockedMissionsCount) {
                                mutableStateOf(!animationsEnabled || GamePacingConfig.instantForTests)
                            }
                            LaunchedEffect(newestMission?.targetNumber, khState.unlockedMissionsCount, animationsEnabled) {
                                if (!ruleFlipped) ruleFlipped = true
                            }
                            Card3DFlip(
                                isFaceUp = ruleFlipped,
                                flipDurationMs = if (GamePacingConfig.instantForTests || !animationsEnabled) 0 else 520,
                                backContent = {
                                    KhafashiCardFrame(
                                        highlighted = true,
                                        accentColor = KhafashiNocturnalPalette.MoonGold
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 140.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = KhafashiNocturnalPalette.MoonGold,
                                                modifier = Modifier.size(44.dp)
                                            )
                                        }
                                    }
                                },
                                frontContent = {
                            KhafashiCardFrame(
                                highlighted = true,
                                accentColor = KhafashiNocturnalPalette.MoonGold,
                                modifier = Modifier.testTag("kh_new_rule_card")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    GameMomentBanner(
                                        titleFa = "آفرین! یک جنگولک تازه باز شد",
                                        subtitleFa = "قانون جدید را به حافظه بسپارید.",
                                        icon = Icons.Filled.AutoAwesome,
                                        accentColor = KhafashiNocturnalPalette.MoonGold
                                    )
                                    if (newestMission != null) {
                                        Surface(
                                            shape = MaterialTheme.shapes.large,
                                            color = KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.14f),
                                            border = BorderStroke(1.2.dp, KhafashiNocturnalPalette.MoonGold),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "روی عدد ${PersianDigits.format(newestMission.targetNumber)}:",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = KhafashiNocturnalPalette.MoonGold
                                                )
                                                Text(
                                                    text = newestMission.mission?.titleFa.orEmpty(),
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = KhafashiNocturnalPalette.TextPrimary
                                                )
                                                Text(
                                                    text = newestMission.mission?.instructionFa.orEmpty(),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = KhafashiNocturnalPalette.TextMuted
                                                )
                                            }
                                        }
                                    }
                                    FaceDownMemoryBadge(
                                        faceDownCount = khState.faceDownRuleCount,
                                        modifier = Modifier.testTag("kh_face_down_badge")
                                    )
                                    Text(
                                        text = "شروع‌کننده دور بعدی: $turnPlayerName",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = KhafashiNocturnalPalette.MoonCyan
                                    )
                                    Button(
                                        onClick = onAcknowledgeNewRule,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("kh_ack_new_rule_button")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("آغاز شمارش جدید (از ۱)")
                                    }
                                }
                            }
                                }
                            )
                        }
                    }

                    KhafashiPhase.COUNTING -> {
                        item(key = "kh_step_arena") {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val compact = maxWidth < 360.dp
                                KhafashiCardFrame(
                                    highlighted = isMyTurn,
                                    accentColor = if (isMyTurn) KhafashiNocturnalPalette.MoonGold else KhafashiNocturnalPalette.MoonCyan,
                                    contentPadding = if (compact) 12.dp else 16.dp,
                                    modifier = Modifier.testTag("kh_step_arena_card")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (isMyTurn) {
                                                "نوبت شماست! اجرا کن و بزن:"
                                            } else {
                                                "نوبت $turnPlayerName — حواست باشه!"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isMyTurn) KhafashiNocturnalPalette.MoonGold else KhafashiNocturnalPalette.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.testTag("kh_turn_banner")
                                        )

                                        KhafashiStepMedallion(
                                            isMyTurn = isMyTurn,
                                            modifier = Modifier
                                                .graphicsLayer {
                                                    scaleX = stepPopScale.value
                                                    scaleY = stepPopScale.value
                                                }
                                                .testTag("kh_current_step_badge")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(
                                                    horizontal = if (compact) 26.dp else 36.dp,
                                                    vertical = if (compact) 12.dp else 16.dp
                                                ),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "شماره فعلی",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = KhafashiNocturnalPalette.TextMuted
                                                )
                                                Text(
                                                    text = "${PersianDigits.format(khState.currentStep)} از ${PersianDigits.format(KhafashiConstants.MAX_COUNT_STEP)}",
                                                    style = if (compact) {
                                                        MaterialTheme.typography.headlineMedium
                                                    } else {
                                                        MaterialTheme.typography.headlineLarge
                                                    },
                                                    color = if (isMyTurn) KhafashiNocturnalPalette.MoonGold else KhafashiNocturnalPalette.TextPrimary,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }

                                        if (totalTurnTimerMs != null && liveRemainingMs != null) {
                                            SyncedCountdownProgressBar(
                                                remainingMs = liveRemainingMs,
                                                totalDurationMs = totalTurnTimerMs,
                                                urgentThresholdSec = urgentThresholdSec,
                                                normalColor = KhafashiNocturnalPalette.MoonGold,
                                                modifier = Modifier.testTag("kh_timer_progress_bar")
                                            )
                                        }

                                    Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BeveledGameButton(
                                                text = if (khState.currentStep == KhafashiConstants.MAX_COUNT_STEP) {
                                                    "ثبت ۲۰!"
                                                } else {
                                                    "درست! / بعدی"
                                                },
                                                onClick = {
                                                    GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                                                    onCompleteStep(khState.currentStep)
                                                },
                                                enabled = isMyTurn,
                                                icon = Icons.Filled.CheckCircle,
                                                topColor = Color(0xFF10B981),
                                                bottomLipColor = Color(0xFF047857),
                                                contentColor = Color.White,
                                                cornerRadius = 16.dp,
                                                lipDepth = 5.dp,
                                                modifier = Modifier
                                                    .weight(1.25f)
                                                    .testTag("kh_step_done_button")
                                            )

                                            BeveledGameButton(
                                                text = "خطا!",
                                                onClick = {
                                                    GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                                                    onReportMistake(khState.currentTurnPlayerId)
                                                },
                                                icon = Icons.Filled.PanTool,
                                                topColor = KhafashiCrimsonMistake,
                                                bottomLipColor = Color(0xFF7F1D1D),
                                                contentColor = Color.White,
                                                cornerRadius = 16.dp,
                                                lipDepth = 5.dp,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("kh_report_mistake_button")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // فقط تازه‌ترین قانون/جنگولک آشکار می‌ماند و قوانین قبلی مخفی هستند
                        item(key = "kh_latest_visible_rule") {
                            val latest = khState.latestVisibleRule
                            KhafashiCardFrame(
                                highlighted = false,
                                accentColor = KhafashiNocturnalPalette.MoonCyan,
                                contentPadding = 14.dp,
                                modifier = Modifier.testTag("kh_latest_rule_card")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "آخرین قانون آشکار (قوانین قبلی پنهان‌اند)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = KhafashiNocturnalPalette.MoonCyan
                                    )
                                    if (latest != null) {
                                        if (latest.isInitialSwap) {
                                            Text(
                                                text = "جابه‌جایی دائمی: ${PersianDigits.format(khState.swapNumberA)} ⇄ ${PersianDigits.format(khState.swapNumberB)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = KhafashiNocturnalPalette.TextPrimary
                                            )
                                        } else {
                                            Text(
                                                text = "عدد ${PersianDigits.format(latest.targetNumber)} → ${latest.mission?.titleFa.orEmpty()}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = KhafashiNocturnalPalette.TextPrimary
                                            )
                                            if (!latest.mission?.instructionFa.isNullOrBlank()) {
                                                Text(
                                                    text = latest.mission.instructionFa,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = KhafashiNocturnalPalette.TextMuted
                                                )
                                            }
                                        }
                                    }
                                    FaceDownMemoryBadge(
                                        faceDownCount = khState.faceDownRuleCount,
                                        modifier = Modifier.testTag("kh_face_down_badge")
                                    )
                                }
                            }
                        }
                    }

                    KhafashiPhase.MISTAKE_REVIEW -> {
                        val pending = khState.pendingMistake
                        item(key = "kh_mistake_review") {
                            val accusedName = pending?.accusedPlayerId?.let {
                                khState.participants[it]?.displayName ?: it.value
                            } ?: "—"
                            val reporterName = pending?.reporterPlayerId?.let {
                                khState.participants[it]?.displayName ?: it.value
                            }
                            val step = pending?.stepAtMistake ?: khState.currentStep
                            val expected = khState.expectedRuleForStep(step)

                            KhafashiCardFrame(
                                highlighted = true,
                                accentColor = KhafashiCrimsonMistake,
                                secondaryColor = KhafashiNocturnalPalette.MoonGold,
                                contentPadding = 12.dp,
                                modifier = Modifier.testTag("kh_mistake_review_card")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GameMomentBanner(
                                        titleFa = "داوری خطا در شماره ${PersianDigits.format(step)}",
                                        subtitleFa = "بررسی صحت اجرای قانون",
                                        icon = Icons.Filled.Gavel,
                                        accentColor = KhafashiCrimsonMistake
                                    )
                                    Text(
                                        text = "بازیکن: $accusedName • ${pending?.reason?.titleFa.orEmpty()}" +
                                            if (reporterName != null) " (گزارش: $reporterName)" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KhafashiNocturnalPalette.TextPrimary,
                                        modifier = Modifier.testTag("kh_accused_player_text")
                                    )

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("kh_expected_rule_box"),
                                        shape = MaterialTheme.shapes.large,
                                        color = KhafashiNocturnalPalette.SlateBottom.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.45f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "پاسخ دقیق مورد انتظار در شماره ${PersianDigits.format(step)}:",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = KhafashiNocturnalPalette.MoonGold
                                            )
                                            val expectedText = when (expected) {
                                                is KhafashiStepExpectation.PlainNumber ->
                                                    "بیان ساده عدد ${PersianDigits.format(expected.stepNumber)}"
                                                is KhafashiStepExpectation.SwappedNumber ->
                                                    "جابه‌جایی اولیه: به‌جای ${PersianDigits.format(expected.stepNumber)} باید گفت «${PersianDigits.format(expected.sayNumber)}»"
                                                is KhafashiStepExpectation.MissionRule ->
                                                    "جنگولک «${expected.mission.titleFa}» — ${expected.mission.instructionFa}"
                                            }
                                            Text(
                                                text = expectedText,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = KhafashiNocturnalPalette.TextPrimary
                                            )
                                        }
                                    }

                                    FilledTonalButton(
                                        onClick = { expandRefereeRules = !expandRefereeRules },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("kh_referee_rules_toggle")
                                    ) {
                                        Text("فهرست همه قوانین فعال (برای داوری)")
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (expandRefereeRules) {
                                                Icons.Filled.ExpandLess
                                            } else {
                                                Icons.Filled.ExpandMore
                                            },
                                            contentDescription = null
                                        )
                                    }

                                    if (expandRefereeRules) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("kh_referee_rules_list"),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "• جابه‌جایی دائمی: ${PersianDigits.format(khState.swapNumberA)} ⇄ ${PersianDigits.format(khState.swapNumberB)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = KhafashiNocturnalPalette.TextMuted
                                            )
                                            khState.unlockedMissionRules.forEach { rule ->
                                                Text(
                                                    text = "• عدد ${PersianDigits.format(rule.targetNumber)} → ${rule.mission?.titleFa.orEmpty()}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = KhafashiNocturnalPalette.TextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "kh_mistake_review_actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onConfirmMistake,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KhafashiCrimsonMistake,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("kh_confirm_mistake_button")
                                ) {
                                    Text("تأیید اشتباه (+۱ خطا)")
                                }
                                OutlinedButton(
                                    onClick = onDismissMistake,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("kh_dismiss_mistake_button")
                                ) {
                                    Text("درست بود! ادامه")
                                }
                            }
                        }
                    }

                    KhafashiPhase.MATCH_FINISHED -> Unit
                }

                item(key = "kh_bottom_pad") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
    RadialBurstEffectOverlay(
        triggerKey = mistakeTrigger,
        colors = listOf(KhafashiCrimsonMistake, KhafashiAmberAccent)
    )
    }

    if (showLeaveDialog) {
        KhafashiLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
private fun FaceDownMemoryBadge(
    faceDownCount: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = KhafashiNocturnalPalette.SlateBottom.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, KhafashiNocturnalPalette.MoonCyan.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (faceDownCount > 0) {
                KhafashiFaceDownCardStack(faceDownCount = faceDownCount)
            } else {
                Icon(
                    imageVector = Icons.Filled.VisibilityOff,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = KhafashiNocturnalPalette.MoonCyan
                )
            }
            Text(
                text = if (faceDownCount > 0) {
                    "${PersianDigits.format(faceDownCount)} قانون قبلی پنهان (رو به پایین) شده‌اند — با حافظه به یاد بیار!"
                } else {
                    "هنوز قانون پنهانی وجود ندارد — با پیشرفت دورها قوانین قبلی پنهان می‌شوند."
                },
                style = MaterialTheme.typography.bodySmall,
                color = KhafashiNocturnalPalette.TextMuted
            )
        }
    }
}
