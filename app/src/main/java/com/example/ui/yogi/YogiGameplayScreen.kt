package com.example.ui.yogi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.yogi.YogiMatchState
import com.example.game.yogi.YogiPhase
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.SyncedCountdownPill
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.SyncedCountdownProgressBar
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.session.ErrorMessageCard
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.R
import com.example.ui.theme.YogiCardOnVivid
import com.example.ui.theme.YogiGreenBorderDark
import com.example.ui.theme.YogiGreenDeep
import com.example.ui.theme.YogiGreenVivid
import com.example.ui.theme.YogiOrangeVivid
import com.example.ui.theme.YogiPhysicalBadgeIndigo
import com.example.ui.theme.YogiViolationCrimson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YogiGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    ygState: YogiMatchState,
    errorFa: String?,
    onDrawCard: () -> Unit,
    onConfirmPoseAdopted: () -> Unit,
    onForfeitPose: () -> Unit,
    onReportViolation: (PlayerId) -> Unit,
    onConfirmViolation: () -> Unit,
    onDismissViolation: () -> Unit,
    onDeclareSharedVictory: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val isMyTurn = ygState.currentTurnPlayerId == localId
    val turnPlayerName = ygState.currentTurnPlayerId?.let { id ->
        ygState.participants[id]?.displayName ?: id.value
    } ?: "—"

    var showMenu by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var inspectedPlayerId by remember { mutableStateOf<PlayerId?>(null) }

    BackHandler { showLeaveDialog = true }

    val isPoseTimerActive = ygState.phase == YogiPhase.POSE_ADOPT && ygState.config.poseAdoptTimerMs != null
    val totalTimerMs = ygState.config.poseAdoptTimerMs
    val baseRemainingMs = if (isPoseTimerActive) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.YOGI_POSE]
            ?: ygState.remainingPoseAdoptTimeMs(snapshot.currentMonotonicMs)
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "yg:${ygState.matchId}:${ygState.turnSequenceNumber}:${ygState.phaseStartedAtLogicalMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = isPoseTimerActive
    )

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    var skipInitialPoseFlip by remember { mutableStateOf(ygState.phase == YogiPhase.POSE_ADOPT) }
    LaunchedEffect(ygState.phase) {
        if (ygState.phase != YogiPhase.POSE_ADOPT) {
            skipInitialPoseFlip = false
        }
    }

    GameTableBackground(
        theme = GameSurfaceTheme.PARTY_STAGE,
        backdropDrawableRes = R.drawable.bg_game_yogi,
        backdropScrimAlpha = 0.22f,
        modifier = modifier
    ) {
    ConfettiCannonOverlay(
        active = ygState.phase == YogiPhase.MATCH_FINISHED && animationsEnabled && !GamePacingConfig.instantForTests
    )
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("yogi_gameplay_screen"),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                ),
                title = {
                    Column {
                        Text(
                            text = "یوگی",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${ygState.config.mode.titleFa} • ${PersianDigits.format(ygState.deckRemaining.size)} کارت باقی‌مانده",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("yg_deck_counter")
                        )
                    }
                },
                actions = {
                    LocalSessionChatAction.current?.invoke()
                    if (liveRemainingMs != null && ygState.phase == YogiPhase.POSE_ADOPT) {
                        SyncedCountdownPill(
                            remainingMs = liveRemainingMs,
                            urgentThresholdSec = 3,
                            normalContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            normalContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            unitSuffix = " ث",
                            textStyle = MaterialTheme.typography.labelLarge,
                            testTag = "yg_pose_timer_chip",
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("yg_more_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "گزینه‌های بیشتر"
                            )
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
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("خروج امن از اتاق") },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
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
                    .testTag("yogi_gameplay_list"),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (room.activeVote?.isOpen == true) {
                    item(key = "yg_early_vote") {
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
                    item(key = "yg_error") {
                        ErrorMessageCard(
                            message = errorFa,
                            testTag = "yg_error_card"
                        )
                    }
                }

                if (liveRemainingMs != null && totalTimerMs != null && ygState.phase == YogiPhase.POSE_ADOPT) {
                    item(key = "yg_pulsing_timer_bar") {
                        val remSec = ((liveRemainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
                        val totSec = ((totalTimerMs + 999L) / 1_000L).toInt().coerceAtLeast(1)
                        PulsingUrgentTimerBar(
                            remainingSeconds = remSec,
                            totalSeconds = maxOf(totSec, remSec),
                            barHeight = 8.dp
                        )
                    }
                }

                // نوار بالای وضعیت بازیکنان بدون اسکرول افقی (۱ ردیف ۲–۳ نفره، شبکه ۲×۲ برای ۴ نفر، ردیف‌های ۳تایی برای ۵+ نفر)
                item(key = "yg_players_strip_item") {
                    YogiPlayersStripGrid(
                        ygState = ygState,
                        localPlayerId = localId,
                        participantAvatars = snapshot.participantAvatars,
                        onInspectPlayer = { pid -> inspectedPlayerId = pid }
                    )
                }

                // کارت‌های وضعیت فعلی مرکز صفحه بر اساس فاز بازی
                when (ygState.phase) {
                    YogiPhase.TURN_DRAW -> {
                        item(key = "yg_turn_draw_stage") {
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("yg_turn_draw_card"),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isMyTurn) {
                                                "نوبت شماست! کارت حرکتی بکشید"
                                            } else {
                                                "نوبت $turnPlayerName"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (ygState.config.includePhysicalCardChallenges) {
                                            Surface(
                                                shape = CircleShape,
                                                color = YogiPhysicalBadgeIndigo
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Style,
                                                        contentDescription = null,
                                                        tint = YogiCardOnVivid,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "با کارت واقعی",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = YogiCardOnVivid
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        YogiDeckStackCard(remainingCount = ygState.deckRemaining.size)
                                        Text(
                                            text = if (isMyTurn) {
                                                "با کشیدن کارت (${PersianDigits.format(ygState.config.mode.cardsPerTurn)} کارت)، باید هم‌زمان تمام محدودیت‌های قبلی‌تان را هم حفظ کنید!"
                                            } else {
                                                "$turnPlayerName در حال کشیدن کارت حرکتی جدید است. مراقب وضعیت بازیکنان باشید!"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (isMyTurn) {
                                        Button(
                                            onClick = onDrawCard,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 56.dp)
                                                .testTag("yg_draw_card_button")
                                        ) {
                                            Icon(Icons.Filled.Style, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (ygState.config.mode.cardsPerTurn > 1) {
                                                    "کشیدن ۲ کارت حرکتی"
                                                } else {
                                                    "کشیدن کارت حرکتی"
                                                },
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    YogiPhase.POSE_ADOPT -> {
                        item(key = "yg_pose_adopt_header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("yg_pose_adopt_card"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GameMomentBanner(
                                    titleFa = if (isMyTurn) {
                                        "حرکت جدید را انجام بده و همه قبلی‌ها را نگه دار!"
                                    } else {
                                        "$turnPlayerName باید این کارت${if (ygState.pendingDrawnCards.size > 1) "‌ها" else ""} را اجرا کند:"
                                    },
                                    subtitleFa = if (isMyTurn) "پس از اجرای حرکت، دکمه «انجام دادم!» را لمس کنید." else "در صورت شکستن حرکت، گزارش خطا دهید.",
                                    icon = Icons.Filled.Style,
                                    accentColor = if (isMyTurn) YogiGreenVivid else YogiOrangeVivid
                                )
                                if (liveRemainingMs != null && totalTimerMs != null && totalTimerMs > 0L) {
                                    SyncedCountdownProgressBar(
                                        remainingMs = liveRemainingMs,
                                        totalDurationMs = totalTimerMs,
                                        urgentThresholdSec = 3,
                                        normalColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("yg_pose_timer_progress_bar")
                                    )
                                }
                            }
                        }

                        items(
                            items = ygState.pendingDrawnCards,
                            key = { "yg_pending_${it.id}" }
                        ) { card ->
                            var cardRevealed by remember(ygState.turnSequenceNumber, card.id) {
                                mutableStateOf(skipInitialPoseFlip || !animationsEnabled || GamePacingConfig.instantForTests)
                            }
                            LaunchedEffect(ygState.turnSequenceNumber, card.id, animationsEnabled) {
                                if (!cardRevealed) {
                                    cardRevealed = true
                                }
                            }
                            Card3DFlip(
                                isFaceUp = cardRevealed,
                                flipDurationMs = if (GamePacingConfig.instantForTests || !animationsEnabled) 0 else 520,
                                backContent = {
                                    Surface(
                                        shape = MaterialTheme.shapes.extraLarge,
                                        color = androidx.compose.ui.graphics.Color(0xFF281242),
                                        border = BorderStroke(2.dp, YogiOrangeVivid),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 140.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Style,
                                                contentDescription = null,
                                                tint = YogiOrangeVivid,
                                                modifier = Modifier.size(44.dp)
                                            )
                                        }
                                    }
                                },
                                frontContent = {
                                    YogiIllustratedCard(card = card)
                                }
                            )
                        }

                        item(key = "yg_pose_adopt_actions") {
                            if (isMyTurn) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BeveledGameButton(
                                        text = "درست! (انجام دادم)",
                                        onClick = {
                                            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                                            onConfirmPoseAdopted()
                                        },
                                        icon = Icons.Filled.CheckCircle,
                                        topColor = YogiGreenVivid,
                                        bottomLipColor = YogiGreenDeep,
                                        contentColor = YogiCardOnVivid,
                                        cornerRadius = 16.dp,
                                        lipDepth = 5.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("yg_confirm_pose_button")
                                    )
                                    BeveledGameButton(
                                        text = "نتونستم نگه دارم",
                                        onClick = {
                                            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                                            onForfeitPose()
                                        },
                                        icon = Icons.Filled.Close,
                                        topColor = Color(0xFFEF4444),
                                        bottomLipColor = Color(0xFF991B1B),
                                        contentColor = Color.White,
                                        cornerRadius = 16.dp,
                                        lipDepth = 5.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("yg_forfeit_pose_button")
                                    )
                                }
                            } else {
                                val turnTarget = ygState.currentTurnPlayerId
                                if (turnTarget != null && ygState.hasAnyReportableConstraint(turnTarget)) {
                                    BeveledGameButton(
                                        text = "خطا! وضعیتش شکست",
                                        onClick = {
                                            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                                            onReportViolation(turnTarget)
                                        },
                                        icon = Icons.Filled.PanTool,
                                        topColor = YogiViolationCrimson,
                                        bottomLipColor = Color(0xFF7F1D1D),
                                        contentColor = YogiCardOnVivid,
                                        cornerRadius = 16.dp,
                                        lipDepth = 5.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("yg_report_active_violation_button")
                                    )
                                }
                            }
                        }
                    }

                    YogiPhase.VIOLATION_REVIEW -> {
                        val pending = ygState.pendingViolation
                        val targetId = pending?.targetPlayerId
                        val targetName = targetId?.let {
                            ygState.participants[it]?.displayName ?: it.value
                        } ?: "—"
                        val targetConstraints = targetId?.let { ygState.constraintsFor(it) }.orEmpty()
                        val pendingCardsForTarget = if (targetId != null && targetId == ygState.currentTurnPlayerId) {
                            ygState.pendingDrawnCards
                        } else {
                            emptyList()
                        }
                        val allCardsToInspect = targetConstraints + pendingCardsForTarget

                        item(key = "yg_violation_review_header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("yg_violation_review_card"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GameMomentBanner(
                                    titleFa = "داوری وضعیت $targetName",
                                    subtitleFa = "علت: ${pending?.reason?.titleFa ?: "شکستن وضعیت حرکتی"}",
                                    icon = Icons.Filled.Gavel,
                                    accentColor = YogiViolationCrimson
                                )
                                Text(
                                    text = "تمام محدودیت‌های فعلی $targetName (${PersianDigits.format(allCardsToInspect.size)} کارت):",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = androidx.compose.ui.graphics.Color(0xFFF6F1E6),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }

                        items(
                            items = allCardsToInspect,
                            key = { "yg_inspect_${it.id}" }
                        ) { card ->
                            YogiIllustratedCard(card = card, compact = true)
                        }

                        item(key = "yg_violation_review_actions") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onConfirmViolation,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = YogiViolationCrimson,
                                        contentColor = YogiCardOnVivid
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("yg_confirm_violation_button")
                                ) {
                                    Text("تأیید خطا", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                FilledTonalButton(
                                    onClick = onDismissViolation,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("yg_dismiss_violation_button")
                                ) {
                                    Text("خطا نبود! ادامه بده", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    YogiPhase.SUDDEN_DEATH_HOLD -> {
                        item(key = "yg_sudden_death_item") {
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("yg_sudden_death_card"),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = YogiOrangeVivid
                                        )
                                        Text(
                                            text = "چالش پایداری نهایی (دسته‌کارت تمام شد!)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${PersianDigits.format(ygState.livingPlayerIds.size)} بازیکن هنوز وضعیت‌هایشان را نگه داشته‌اند! اگر وضعیت کسی شکست گزارش دهید یا پیروزی مشترک را ثبت کنید.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Button(
                                        onClick = onDeclareSharedVictory,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = YogiGreenVivid,
                                            contentColor = YogiCardOnVivid
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("yg_shared_victory_button")
                                    ) {
                                        Text("ثبت پیروزی مشترک بازماندگان")
                                    }
                                }
                            }
                        }
                    }

                    YogiPhase.MATCH_FINISHED -> Unit
                }

                // نمایش تمام محدودیت‌های فعال بازیکن محلی تا هیچ حرکتی را فراموش نکند
                val myConstraints = ygState.constraintsFor(localId)
                item(key = "yg_my_constraints") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yg_my_constraints_section"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "محدودیت‌های فعال شما (${PersianDigits.format(myConstraints.size)} کارت)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (myConstraints.isEmpty()) {
                                Text(
                                    text = "هنوز محدودیت حرکتی فعالی ندارید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                myConstraints.forEach { card ->
                                    YogiIllustratedCard(card = card, compact = true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    // پنجره بازبینی کارت‌های یک بازیکن و گزارش فوری خطا
    val targetInspect = inspectedPlayerId
    if (targetInspect != null && ygState.phase != YogiPhase.VIOLATION_REVIEW) {
        val targetName = ygState.participants[targetInspect]?.displayName ?: targetInspect.value
        val targetCards = ygState.constraintsFor(targetInspect)
        val canReportTarget = ygState.hasAnyReportableConstraint(targetInspect)
        AlertDialog(
            onDismissRequest = { inspectedPlayerId = null },
            title = { Text("وضعیت‌های $targetName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (targetCards.isEmpty()) {
                        Text("این بازیکن هنوز کارت ثبت‌شده‌ای ندارد.")
                    } else {
                        targetCards.forEach { card ->
                            YogiIllustratedCard(card = card, compact = true)
                        }
                    }
                }
            },
            confirmButton = {
                if (canReportTarget) {
                    Button(
                        onClick = {
                            inspectedPlayerId = null
                            onReportViolation(targetInspect)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = YogiViolationCrimson,
                            contentColor = YogiCardOnVivid
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("yg_dialog_report_violation_button")
                    ) {
                        Text("خطا! وضعیتش شکست")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { inspectedPlayerId = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("بستن")
                }
            }
        )
    }

    if (showLeaveDialog) {
        YogiLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

/**
 * نوار وضعیت بازیکنان یوگی بدون نیاز به اسکرول افقی:
 * - ۲ یا ۳ بازیکن: یک ردیف هم‌عرض
 * - ۴ بازیکن: شبکه ۲×۲ متوازن
 * - ۵ بازیکن به بالا: ردیف‌های ۳تایی فشرده
 */
@Composable
private fun YogiPlayersStripGrid(
    ygState: YogiMatchState,
    localPlayerId: PlayerId,
    participantAvatars: Map<PlayerId, String>,
    onInspectPlayer: (PlayerId) -> Unit
) {
    val players = ygState.turnOrder
    if (players.isEmpty()) return

    val columns = when {
        players.size <= 3 -> players.size
        players.size == 4 -> 2
        else -> 3
    }
    val compactGrid = players.size >= 4
    val rows = remember(players, columns) { players.chunked(columns) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("yg_players_strip"),
        verticalArrangement = Arrangement.spacedBy(if (compactGrid) 6.dp else 8.dp)
    ) {
        rows.forEach { rowPlayers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactGrid) 6.dp else 8.dp)
            ) {
                rowPlayers.forEach { pid ->
                    YogiPlayerStripPill(
                        ygState = ygState,
                        pid = pid,
                        localPlayerId = localPlayerId,
                        avatarToken = participantAvatars[pid],
                        compact = compactGrid,
                        onInspect = { onInspectPlayer(pid) },
                        modifier = Modifier.weight(1f)
                    )
                }
                val emptySlots = columns - rowPlayers.size
                repeat(emptySlots) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun YogiPlayerStripPill(
    ygState: YogiMatchState,
    pid: PlayerId,
    localPlayerId: PlayerId,
    avatarToken: String?,
    compact: Boolean,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val participant = ygState.participants[pid]
    val name = participant?.displayName ?: pid.value
    val lives = ygState.livesRemainingByPlayer[pid] ?: 0
    val eliminated = ygState.isPlayerEliminated(pid)
    val constraints = ygState.constraintsFor(pid)
    val isTurn = ygState.currentTurnPlayerId == pid &&
        (ygState.phase == YogiPhase.TURN_DRAW || ygState.phase == YogiPhase.POSE_ADOPT)
    val canReport = ygState.hasAnyReportableConstraint(pid) &&
        ygState.phase != YogiPhase.VIOLATION_REVIEW

    val activeConstraintContainer = if (isDark) {
        YogiGreenVivid.copy(alpha = 0.24f)
    } else {
        YogiGreenVivid.copy(alpha = 0.14f)
    }
    val activeConstraintContent = if (isDark) YogiGreenBorderDark else YogiGreenDeep

    Surface(
        shape = MaterialTheme.shapes.large,
        color = when {
            eliminated -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            isTurn -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isTurn) 2.dp else 1.dp,
            color = when {
                eliminated -> MaterialTheme.colorScheme.outlineVariant
                isTurn -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .activeTurnGlow(isTurn = isTurn, glowColor = MaterialTheme.colorScheme.primary, cornerRadius = 16.dp)
            .clickable(enabled = !eliminated, onClick = onInspect)
            .testTag("yg_player_card_${pid.value}")
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 6.dp else 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PlayerAvatarBadge(
                    avatarToken = avatarToken,
                    displayName = name,
                    fallbackSeed = pid.value,
                    size = if (compact) 20.dp else 24.dp,
                    isTurn = isTurn
                )
                Text(
                    text = if (pid == localPlayerId) "$name (شما)" else name,
                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                    fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Medium,
                    color = if (isTurn) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!eliminated && ygState.config.livesPerPlayer > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = YogiViolationCrimson,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = PersianDigits.format(lives),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (eliminated) {
                Text(
                    text = "حذف‌شده",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (constraints.isEmpty()) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            activeConstraintContainer
                        },
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = if (compact) {
                                "${PersianDigits.format(constraints.size)} محدودیت"
                            } else {
                                "${PersianDigits.format(constraints.size)} محدودیت فعال"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (constraints.isEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                activeConstraintContent
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (canReport && compact) {
                        Icon(
                            imageVector = Icons.Filled.ReportProblem,
                            contentDescription = "گزارش خطا",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(14.dp)
                        )
                    }
                }
                if (canReport && !compact) {
                    Text(
                        text = "لمس برای بررسی / خطا",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
