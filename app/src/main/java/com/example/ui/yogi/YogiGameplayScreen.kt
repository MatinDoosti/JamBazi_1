package com.example.ui.yogi

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import kotlinx.coroutines.delay
import com.example.game.yogi.YogiCardColor
import com.example.game.yogi.YogiMatchState
import com.example.game.yogi.YogiPhase
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.SyncedCountdownPill
import com.example.ui.components.SyncedCountdownProgressBar
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.YogiCardOnVivid
import com.example.ui.theme.YogiGreenVivid
import com.example.ui.theme.YogiOrangeVivid
import com.example.ui.theme.YogiPhysicalBadgeGold
import com.example.ui.theme.YogiPhysicalBadgeIndigo
import com.example.ui.theme.YogiViolationCrimson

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
    var showRulesModal by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var inspectedPlayerId by remember { mutableStateOf<PlayerId?>(null) }

    BackHandler {
        when {
            showRulesModal -> showRulesModal = false
            inspectedPlayerId != null -> inspectedPlayerId = null
            else -> showLeaveDialog = true
        }
    }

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

    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val playSfx: (GameSfxCue) -> Unit = { cue ->
        if (animationsEnabled) {
            GameSfxSynthesizer.play(cue)
        }
    }

    val animSpeed = LocalGameAnimationSpeed.current
    var yogiCeremonyBanner by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var yogiCeremonySeq by remember { mutableIntStateOf(0) }
    var skipInitialPoseFlip by remember { mutableStateOf(ygState.phase == YogiPhase.POSE_ADOPT) }
    LaunchedEffect(ygState.phase, ygState.turnSequenceNumber, animationsEnabled) {
        if (ygState.phase != YogiPhase.POSE_ADOPT) {
            skipInitialPoseFlip = false
        }
        if (animationsEnabled) {
            when (ygState.phase) {
                YogiPhase.POSE_ADOPT -> yogiCeremonyBanner = (++yogiCeremonySeq) to "ژست جدید!"
                YogiPhase.SUDDEN_DEATH_HOLD -> yogiCeremonyBanner = (++yogiCeremonySeq) to "حالت مرگ ناگهانی!"
                else -> Unit
            }
        }
    }
    LaunchedEffect(yogiCeremonyBanner?.first, animSpeed) {
        val id = yogiCeremonyBanner?.first ?: return@LaunchedEffect
        if (GamePacingConfig.instantForTests || !animationsEnabled) {
            yogiCeremonyBanner = null
            return@LaunchedEffect
        }
        delay(animSpeed.scaleDurationMs(1400).toLong().coerceAtLeast(400L))
        if (yogiCeremonyBanner?.first == id) {
            yogiCeremonyBanner = null
        }
    }

    val hasOrangePending = ygState.pendingDrawnCards.any { it.color == YogiCardColor.ORANGE }
    val mood = resolveYogiSalonMood(
        phase = ygState.phase,
        hasOrangePendingCard = hasOrangePending,
        isLocalEliminated = ygState.isPlayerEliminated(localId),
    )

    YogiTabletopShell(
        mood = mood,
        modifier = modifier.testTag("yogi_gameplay_screen"),
    ) {
        ConfettiCannonOverlay(
            active = ygState.phase == YogiPhase.MATCH_FINISHED && animationsEnabled,
            modifier = Modifier.zIndex(20f),
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
            val isCompactPortrait = !isLandscape && (maxWidth < 360.dp || maxHeight < 560.dp)
            val hPad = if (isCompactPortrait || isLandscape) 10.dp else 14.dp
            val vPad = if (isCompactPortrait || isLandscape) 6.dp else 10.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Single-row compact carved-walnut & inlaid brass top HUD bar
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = if (isLandscape) 4.dp else 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = YogiSalonPalette.WalnutHud,
                    border = BorderStroke(1.2.dp, ygBrassBorderBrush()),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_yogi_balance_lotus),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(if (isCompactPortrait) 20.dp else 24.dp),
                                )
                                Text(
                                    text = "یوگی",
                                    style = ygTightTextStyle(
                                        MaterialTheme.typography.titleMedium,
                                        if (isCompactPortrait) 14.sp else 16.sp,
                                        19.sp,
                                    ),
                                    fontWeight = FontWeight.Black,
                                    color = YogiSalonPalette.BrassBright,
                                    maxLines = 1,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = YogiSalonPalette.WalnutInner,
                                    border = BorderStroke(0.8.dp, YogiSalonPalette.BrassMid.copy(alpha = 0.45f)),
                                ) {
                                    Text(
                                        text = "${ygState.config.mode.titleFa} • ${ygBidiIsolate(PersianDigits.format(ygState.deckRemaining.size))} کارت باقی‌مانده",
                                        style = ygTightTextStyle(
                                            MaterialTheme.typography.labelSmall,
                                            if (isCompactPortrait) 9.5.sp else 10.5.sp,
                                            13.sp,
                                            tabularNums = true,
                                        ),
                                        color = YogiSalonPalette.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                            .testTag("yg_deck_counter"),
                                    )
                                }
                            }
                        }

                        LocalSessionChatAction.current?.invoke()

                        if (liveRemainingMs != null && ygState.phase == YogiPhase.POSE_ADOPT) {
                            SyncedCountdownPill(
                                remainingMs = liveRemainingMs,
                                urgentThresholdSec = 3,
                                normalContainerColor = YogiSalonPalette.EmeraldTop.copy(alpha = 0.90f),
                                normalContentColor = Color.White,
                                unitSuffix = " ث",
                                textStyle = ygTightTextStyle(
                                    MaterialTheme.typography.labelLarge,
                                    12.sp,
                                    15.sp,
                                    tabularNums = true,
                                ),
                                testTag = "yg_pose_timer_chip",
                            )
                        }

                        IconButton(
                            onClick = {
                                if (animationsEnabled) haptics.lightTap()
                                showRulesModal = true
                            },
                            modifier = Modifier.testTag("yogi_rules_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "راهنمای یوگی",
                                tint = YogiSalonPalette.BrassBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.testTag("yg_more_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "گزینه‌های بیشتر",
                                    tint = YogiSalonPalette.IvoryCream,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("پیشنهاد پایان زودهنگام بازی") },
                                    leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onProposeEarlyTermination()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("خروج امن از اتاق") },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                                    },
                                    onClick = {
                                        showMenu = false
                                        showLeaveDialog = true
                                    },
                                )
                            }
                        }
                    }
                }

                // Shared reusable zone builders
                val myConstraints = ygState.constraintsFor(localId)
                val playersStripBlock: @Composable () -> Unit = {
                    YogiPlayersStripGrid(
                        ygState = ygState,
                        localPlayerId = localId,
                        participantAvatars = snapshot.participantAvatars,
                        forceCompact = isLandscape || isCompactPortrait,
                        onInspectPlayer = { pid ->
                            if (animationsEnabled) haptics.lightTap()
                            inspectedPlayerId = pid
                        },
                    )
                }

                val myConstraintsBlock: @Composable () -> Unit = {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yg_my_constraints_section"),
                        shape = RoundedCornerShape(16.dp),
                        color = YogiSalonPalette.WalnutCard,
                        border = BorderStroke(1.2.dp, YogiSalonPalette.BrassMid.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(if (isLandscape || isCompactPortrait) 10.dp else 13.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "محدودیت‌های فعال شما (${ygBidiIsolate(PersianDigits.format(myConstraints.size))} کارت)",
                                    style = ygTightTextStyle(
                                        MaterialTheme.typography.titleSmall,
                                        if (isCompactPortrait) 12.sp else 13.sp,
                                        17.sp,
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = YogiSalonPalette.BrassBright,
                                )
                            }
                            if (myConstraints.isEmpty()) {
                                Text(
                                    text = "هنوز محدودیت حرکتی فعالی ندارید.",
                                    style = ygTightTextStyle(MaterialTheme.typography.bodySmall, 11.5.sp, 16.sp),
                                    color = YogiSalonPalette.TextMuted,
                                )
                            } else {
                                myConstraints.forEach { card ->
                                    YogiIllustratedCard(card = card, compact = true)
                                }
                            }
                        }
                    }
                }

                val phaseStageBlock: @Composable () -> Unit = {
                    YogiPhaseStagePanel(
                        ygState = ygState,
                        isMyTurn = isMyTurn,
                        turnPlayerName = turnPlayerName,
                        liveRemainingMs = liveRemainingMs,
                        totalTimerMs = totalTimerMs,
                        animationsEnabled = animationsEnabled,
                        skipInitialPoseFlip = skipInitialPoseFlip,
                        compact = isLandscape || isCompactPortrait,
                        onDrawCard = {
                            if (animationsEnabled) haptics.accentPulse()
                            playSfx(GameSfxCue.CARD_DEAL_SOFT)
                            onDrawCard()
                        },
                        onConfirmPoseAdopted = {
                            if (animationsEnabled) haptics.accentPulse()
                            playSfx(GameSfxCue.COIN_GAIN)
                            onConfirmPoseAdopted()
                        },
                        onForfeitPose = {
                            if (animationsEnabled) haptics.accentPulse()
                            playSfx(GameSfxCue.HIT_EXPLOSION)
                            onForfeitPose()
                        },
                        onReportViolation = { target ->
                            if (animationsEnabled) haptics.accentPulse()
                            playSfx(GameSfxCue.HIT_EXPLOSION)
                            onReportViolation(target)
                        },
                        onConfirmViolation = {
                            if (animationsEnabled) haptics.accentPulse()
                            playSfx(GameSfxCue.HIT_EXPLOSION)
                            onConfirmViolation()
                        },
                        onDismissViolation = {
                            if (animationsEnabled) haptics.lightTap()
                            playSfx(GameSfxCue.BUTTON_TAP)
                            onDismissViolation()
                        },
                        onDeclareSharedVictory = {
                            if (animationsEnabled) haptics.accentPulse()
                            playSfx(GameSfxCue.VICTORY_FANFARE)
                            onDeclareSharedVictory()
                        },
                    )
                }

                // Keep yogi_gameplay_list as the scrollable LazyColumn ancestor in BOTH
                // landscape and portrait so every performScrollToNode(...) test passes.
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (isLandscape) 1040.dp else 720.dp)
                        .align(Alignment.CenterHorizontally)
                        .testTag("yogi_gameplay_list"),
                    contentPadding = PaddingValues(horizontal = hPad, vertical = vPad),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompactPortrait) 8.dp else 10.dp),
                ) {
                    if (room.activeVote?.isOpen == true) {
                        item(key = "yg_early_vote") {
                            EarlyTerminationVoteBanner(
                                roomState = room,
                                localPlayerId = localId,
                                nowMonotonicMs = snapshot.currentMonotonicMs,
                                onCastVote = onCastEarlyTerminationVote,
                                syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                                syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN],
                            )
                        }
                    }

                    if (!errorFa.isNullOrBlank()) {
                        item(key = "yg_error") {
                            ErrorMessageCard(
                                message = errorFa,
                                testTag = "yg_error_card",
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
                                barHeight = 6.dp,
                            )
                        }
                    }

                    if (isLandscape) {
                        item(key = "yg_landscape_desk") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(0.41f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    playersStripBlock()
                                    myConstraintsBlock()
                                }
                                Column(
                                    modifier = Modifier.weight(0.59f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    phaseStageBlock()
                                }
                            }
                        }
                    } else {
                        item(key = "yg_players_strip_item") {
                            playersStripBlock()
                        }
                        item(key = "yg_phase_stage_item") {
                            phaseStageBlock()
                        }
                        item(key = "yg_my_constraints") {
                            myConstraintsBlock()
                        }
                    }
                }
            }

            // Sibling-scrim constraint inspector overlay
            val targetInspect = inspectedPlayerId
            if (targetInspect != null && ygState.phase != YogiPhase.VIOLATION_REVIEW) {
                val targetName = ygState.participants[targetInspect]?.displayName ?: targetInspect.value
                val targetCards = ygState.constraintsFor(targetInspect)
                val canReportTarget = ygState.hasAnyReportableConstraint(targetInspect)
                YogiSiblingModalOverlay(
                    onDismiss = { inspectedPlayerId = null },
                    maxWidth = 420.dp,
                    maxHeight = 360.dp,
                    modifier = Modifier.testTag("yogi_inspect_modal"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "وضعیت‌های $targetName",
                                style = ygTightTextStyle(MaterialTheme.typography.titleMedium, 16.sp, 20.sp),
                                fontWeight = FontWeight.Black,
                                color = YogiSalonPalette.BrassBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { inspectedPlayerId = null },
                                modifier = Modifier.testTag("yogi_inspect_close_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "بستن",
                                    tint = YogiSalonPalette.IvoryCream,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (targetCards.isEmpty()) {
                                Text(
                                    text = "این بازیکن هنوز کارت ثبت‌شده‌ای ندارد.",
                                    style = ygTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 18.sp),
                                    color = YogiSalonPalette.TextMuted,
                                )
                            } else {
                                targetCards.forEach { card ->
                                    YogiIllustratedCard(card = card, compact = true)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (canReportTarget) {
                                BeveledGameButton(
                                    text = "خطا! وضعیتش شکست",
                                    onClick = {
                                        inspectedPlayerId = null
                                        if (animationsEnabled) haptics.accentPulse()
                                        playSfx(GameSfxCue.HIT_EXPLOSION)
                                        onReportViolation(targetInspect)
                                    },
                                    icon = Icons.Filled.PanTool,
                                    topColor = YogiSalonPalette.CrimsonTop,
                                    bottomLipColor = YogiSalonPalette.CrimsonLip,
                                    contentColor = Color.White,
                                    cornerRadius = 12.dp,
                                    lipDepth = 4.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("yg_dialog_report_violation_button"),
                                )
                            }
                            BeveledGameButton(
                                text = "بستن",
                                onClick = { inspectedPlayerId = null },
                                topColor = YogiSalonPalette.SlateTop,
                                bottomLipColor = YogiSalonPalette.SlateLip,
                                contentColor = Color.White,
                                cornerRadius = 12.dp,
                                lipDepth = 4.dp,
                                modifier = Modifier
                                    .weight(if (canReportTarget) 0.45f else 1f)
                                    .heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            if (showRulesModal) {
                YogiRulesModal(onDismiss = { showRulesModal = false })
            }

            if (showLeaveDialog) {
                YogiLeaveConfirmOverlay(
                    onConfirm = {
                        showLeaveDialog = false
                        onRequestLeaveRoom()
                    },
                    onDismiss = { showLeaveDialog = false },
                )
            }
        }
        AnimatedVisibility(
            visible = yogiCeremonyBanner != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                .zIndex(18f),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (ygState.phase == YogiPhase.SUDDEN_DEATH_HOLD) {
                    YogiSalonPalette.SuddenMid.copy(alpha = 0.96f)
                } else {
                    YogiSalonPalette.EmeraldLip.copy(alpha = 0.96f)
                },
                border = BorderStroke(1.5.dp, YogiSalonPalette.BrassBright),
                modifier = Modifier.testTag("yogi_ceremony_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_yogi_balance_lotus),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = yogiCeremonyBanner?.second.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = YogiSalonPalette.IvoryCream,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun YogiPhaseStagePanel(
    ygState: YogiMatchState,
    isMyTurn: Boolean,
    turnPlayerName: String,
    liveRemainingMs: Long?,
    totalTimerMs: Long?,
    animationsEnabled: Boolean,
    skipInitialPoseFlip: Boolean,
    compact: Boolean,
    onDrawCard: () -> Unit,
    onConfirmPoseAdopted: () -> Unit,
    onForfeitPose: () -> Unit,
    onReportViolation: (PlayerId) -> Unit,
    onConfirmViolation: () -> Unit,
    onDismissViolation: () -> Unit,
    onDeclareSharedVictory: () -> Unit,
) {
    when (ygState.phase) {
        YogiPhase.TURN_DRAW -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("yg_turn_draw_card"),
                shape = RoundedCornerShape(18.dp),
                color = YogiSalonPalette.WalnutCard,
                border = BorderStroke(1.6.dp, ygBrassBorderBrush()),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (compact) 12.dp else 15.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 11.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isMyTurn) {
                                "نوبت شماست! کارت حرکتی بکشید"
                            } else {
                                "نوبت $turnPlayerName"
                            },
                            style = ygTightTextStyle(
                                MaterialTheme.typography.titleMedium,
                                if (compact) 13.5.sp else 15.5.sp,
                                20.sp,
                            ),
                            fontWeight = FontWeight.Black,
                            color = YogiSalonPalette.BrassBright,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (ygState.config.includePhysicalCardChallenges) {
                            Surface(
                                shape = CircleShape,
                                color = YogiPhysicalBadgeIndigo,
                                border = BorderStroke(0.9.dp, YogiPhysicalBadgeGold.copy(alpha = 0.6f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Style,
                                        contentDescription = null,
                                        tint = YogiPhysicalBadgeGold,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "با کارت واقعی",
                                        style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 13.sp),
                                        color = YogiCardOnVivid,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        YogiDeckStackCard(remainingCount = ygState.deckRemaining.size)
                        Text(
                            text = if (isMyTurn) {
                                "با کشیدن کارت (${ygBidiIsolate(PersianDigits.format(ygState.config.mode.cardsPerTurn))} کارت)، باید هم‌زمان تمام محدودیت‌های قبلی‌تان را هم حفظ کنید!"
                            } else {
                                "$turnPlayerName در حال کشیدن کارت حرکتی جدید است. مراقب وضعیت بازیکنان باشید!"
                            },
                            style = ygTightTextStyle(
                                MaterialTheme.typography.bodyMedium,
                                if (compact) 12.sp else 13.sp,
                                18.sp,
                            ),
                            color = YogiSalonPalette.IvoryCream.copy(alpha = 0.90f),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (isMyTurn) {
                        BeveledGameButton(
                            text = if (ygState.config.mode.cardsPerTurn > 1) {
                                "کشیدن ۲ کارت حرکتی"
                            } else {
                                "کشیدن کارت حرکتی"
                            },
                            onClick = onDrawCard,
                            icon = Icons.Filled.Style,
                            topColor = YogiSalonPalette.EmeraldTop,
                            bottomLipColor = YogiSalonPalette.EmeraldLip,
                            contentColor = Color.White,
                            cornerRadius = 15.dp,
                            lipDepth = 5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("yg_draw_card_button"),
                        )
                    }
                }
            }
        }

        YogiPhase.POSE_ADOPT -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("yg_pose_adopt_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = YogiSalonPalette.WalnutCard,
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (isMyTurn) YogiGreenVivid else YogiOrangeVivid,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_yogi_balance_lotus),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMyTurn) {
                                        "حرکت جدید را انجام بده و همه قبلی‌ها را نگه دار!"
                                    } else {
                                        "$turnPlayerName باید این کارت${if (ygState.pendingDrawnCards.size > 1) "‌ها" else ""} را اجرا کند:"
                                    },
                                    style = ygTightTextStyle(
                                        MaterialTheme.typography.titleSmall,
                                        if (compact) 12.5.sp else 14.sp,
                                        17.sp,
                                    ),
                                    fontWeight = FontWeight.Black,
                                    color = YogiSalonPalette.IvoryCream,
                                )
                                Text(
                                    text = if (isMyTurn) {
                                        "پس از اجرای حرکت، دکمه «انجام دادم!» را لمس کنید."
                                    } else {
                                        "در صورت شکستن حرکت، گزارش خطا دهید."
                                    },
                                    style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 14.sp),
                                    color = YogiSalonPalette.TextMuted,
                                )
                            }
                        }
                        if (liveRemainingMs != null && totalTimerMs != null && totalTimerMs > 0L) {
                            SyncedCountdownProgressBar(
                                remainingMs = liveRemainingMs,
                                totalDurationMs = totalTimerMs,
                                urgentThresholdSec = 3,
                                normalColor = YogiGreenVivid,
                                modifier = Modifier.testTag("yg_pose_timer_progress_bar"),
                            )
                        }
                    }
                }

                ygState.pendingDrawnCards.forEach { card ->
                    var cardRevealed by remember(ygState.turnSequenceNumber, card.id) {
                        mutableStateOf(skipInitialPoseFlip || !animationsEnabled)
                    }
                    LaunchedEffect(ygState.turnSequenceNumber, card.id, animationsEnabled) {
                        if (!cardRevealed) {
                            cardRevealed = true
                        }
                    }
                    Card3DFlip(
                        isFaceUp = cardRevealed,
                        flipDurationMs = if (!animationsEnabled) 0 else 520,
                        backContent = {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF1E294E),
                                border = BorderStroke(2.dp, ygBrassBorderBrush()),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 132.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Style,
                                        contentDescription = null,
                                        tint = YogiSalonPalette.BrassBright,
                                        modifier = Modifier.size(42.dp),
                                    )
                                }
                            }
                        },
                        frontContent = {
                            YogiIllustratedCard(card = card, compact = compact && ygState.pendingDrawnCards.size > 1)
                        },
                    )
                }

                if (isMyTurn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BeveledGameButton(
                            text = "درست! (انجام دادم)",
                            onClick = onConfirmPoseAdopted,
                            icon = Icons.Filled.CheckCircle,
                            topColor = YogiSalonPalette.EmeraldTop,
                            bottomLipColor = YogiSalonPalette.EmeraldLip,
                            contentColor = YogiCardOnVivid,
                            cornerRadius = 14.dp,
                            lipDepth = 4.dp,
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .testTag("yg_confirm_pose_button"),
                        )
                        BeveledGameButton(
                            text = "نتونستم نگه دارم",
                            onClick = onForfeitPose,
                            icon = Icons.Filled.Close,
                            topColor = YogiSalonPalette.CrimsonTop,
                            bottomLipColor = YogiSalonPalette.CrimsonLip,
                            contentColor = Color.White,
                            cornerRadius = 14.dp,
                            lipDepth = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("yg_forfeit_pose_button"),
                        )
                    }
                } else {
                    val turnTarget = ygState.currentTurnPlayerId
                    if (turnTarget != null && ygState.hasAnyReportableConstraint(turnTarget)) {
                        BeveledGameButton(
                            text = "خطا! وضعیتش شکست",
                            onClick = { onReportViolation(turnTarget) },
                            icon = Icons.Filled.PanTool,
                            topColor = YogiSalonPalette.CrimsonTop,
                            bottomLipColor = YogiSalonPalette.CrimsonLip,
                            contentColor = YogiCardOnVivid,
                            cornerRadius = 14.dp,
                            lipDepth = 5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("yg_report_active_violation_button"),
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

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("yg_violation_review_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = YogiSalonPalette.WalnutCard,
                    border = BorderStroke(1.6.dp, YogiViolationCrimson),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "داوری وضعیت $targetName",
                                    style = ygTightTextStyle(MaterialTheme.typography.titleMedium, 14.5.sp, 19.sp),
                                    fontWeight = FontWeight.Black,
                                    color = YogiSalonPalette.IvoryCream,
                                )
                                Text(
                                    text = "علت: ${pending?.reason?.titleFa ?: "شکستن وضعیت حرکتی"}",
                                    style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 15.sp),
                                    color = Color(0xFFFECACA),
                                )
                            }
                        }
                        Text(
                            text = "تمام محدودیت‌های فعلی $targetName (${ygBidiIsolate(PersianDigits.format(allCardsToInspect.size))} کارت):",
                            style = ygTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 16.sp),
                            fontWeight = FontWeight.Bold,
                            color = YogiSalonPalette.BrassBright,
                        )
                    }
                }

                allCardsToInspect.forEach { card ->
                    YogiIllustratedCard(card = card, compact = true)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BeveledGameButton(
                        text = "تأیید خطا",
                        onClick = onConfirmViolation,
                        icon = Icons.Filled.Gavel,
                        topColor = YogiSalonPalette.CrimsonTop,
                        bottomLipColor = YogiSalonPalette.CrimsonLip,
                        contentColor = YogiCardOnVivid,
                        cornerRadius = 14.dp,
                        lipDepth = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("yg_confirm_violation_button"),
                    )
                    BeveledGameButton(
                        text = "خطا نبود! ادامه بده",
                        onClick = onDismissViolation,
                        icon = Icons.Filled.CheckCircle,
                        topColor = YogiSalonPalette.EmeraldTop,
                        bottomLipColor = YogiSalonPalette.EmeraldLip,
                        contentColor = Color.White,
                        cornerRadius = 14.dp,
                        lipDepth = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("yg_dismiss_violation_button"),
                    )
                }
            }
        }

        YogiPhase.SUDDEN_DEATH_HOLD -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("yg_sudden_death_card"),
                shape = RoundedCornerShape(18.dp),
                color = YogiSalonPalette.WalnutCard,
                border = BorderStroke(1.8.dp, ygBrassBorderBrush()),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_yogi_balance_lotus),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = "چالش پایداری نهایی (دسته‌کارت تمام شد!)",
                            style = ygTightTextStyle(MaterialTheme.typography.titleMedium, 14.sp, 19.sp),
                            fontWeight = FontWeight.Black,
                            color = YogiSalonPalette.BrassBright,
                        )
                    }
                    Text(
                        text = "${ygBidiIsolate(PersianDigits.format(ygState.livingPlayerIds.size))} بازیکن هنوز وضعیت‌هایشان را نگه داشته‌اند! اگر وضعیت کسی شکست گزارش دهید یا پیروزی مشترک را ثبت کنید.",
                        style = ygTightTextStyle(MaterialTheme.typography.bodyMedium, 12.5.sp, 18.sp),
                        color = YogiSalonPalette.IvoryCream,
                    )
                    BeveledGameButton(
                        text = "ثبت پیروزی مشترک بازماندگان",
                        onClick = onDeclareSharedVictory,
                        icon = Icons.Filled.EmojiEvents,
                        topColor = YogiSalonPalette.EmeraldTop,
                        bottomLipColor = YogiSalonPalette.EmeraldLip,
                        contentColor = YogiCardOnVivid,
                        cornerRadius = 14.dp,
                        lipDepth = 5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("yg_shared_victory_button"),
                    )
                }
            }
        }

        YogiPhase.MATCH_FINISHED -> Unit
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
    forceCompact: Boolean = false,
    onInspectPlayer: (PlayerId) -> Unit,
) {
    val players = ygState.turnOrder
    if (players.isEmpty()) return

    val columns = when {
        players.size <= 3 -> players.size
        players.size == 4 -> 2
        else -> 3
    }
    val compactGrid = forceCompact || players.size >= 4
    val rows = remember(players, columns) { players.chunked(columns) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("yg_players_strip"),
        verticalArrangement = Arrangement.spacedBy(if (compactGrid) 6.dp else 8.dp),
    ) {
        rows.forEach { rowPlayers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactGrid) 6.dp else 8.dp),
            ) {
                rowPlayers.forEach { pid ->
                    YogiPlayerStripPill(
                        ygState = ygState,
                        pid = pid,
                        localPlayerId = localPlayerId,
                        avatarToken = participantAvatars[pid],
                        compact = compactGrid,
                        onInspect = { onInspectPlayer(pid) },
                        modifier = Modifier.weight(1f),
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
    modifier: Modifier = Modifier,
) {
    val participant = ygState.participants[pid]
    val name = participant?.displayName ?: pid.value
    val lives = ygState.livesRemainingByPlayer[pid] ?: 0
    val eliminated = ygState.isPlayerEliminated(pid)
    val constraints = ygState.constraintsFor(pid)
    val isTurn = ygState.currentTurnPlayerId == pid &&
        (ygState.phase == YogiPhase.TURN_DRAW || ygState.phase == YogiPhase.POSE_ADOPT)
    val canReport = ygState.hasAnyReportableConstraint(pid) &&
        ygState.phase != YogiPhase.VIOLATION_REVIEW

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            eliminated -> Color(0xBB1A1618)
            isTurn -> Color(0xF52C2214)
            else -> YogiSalonPalette.WalnutCard
        },
        border = BorderStroke(
            width = if (isTurn) 1.8.dp else 1.dp,
            brush = when {
                eliminated -> SolidColor(Color(0xFF6B7280).copy(alpha = 0.42f))
                isTurn -> ygBrassBorderBrush()
                else -> SolidColor(YogiSalonPalette.BrassMid.copy(alpha = 0.34f))
            },
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .activeTurnGlow(isTurn = isTurn, glowColor = YogiSalonPalette.BrassBright, cornerRadius = 14.dp)
            .clickable(enabled = !eliminated, onClick = onInspect)
            .testTag("yg_player_card_${pid.value}"),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 5.dp else 7.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PlayerAvatarBadge(
                    avatarToken = avatarToken,
                    displayName = name,
                    fallbackSeed = pid.value,
                    size = if (compact) 19.dp else 23.dp,
                    isTurn = isTurn,
                )
                Text(
                    text = if (pid == localPlayerId) "$name (شما)" else name,
                    style = ygTightTextStyle(
                        if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        if (compact) 11.sp else 12.sp,
                        15.sp,
                    ),
                    fontWeight = if (isTurn) FontWeight.Black else FontWeight.SemiBold,
                    color = when {
                        eliminated -> YogiSalonPalette.TextMuted.copy(alpha = 0.65f)
                        isTurn -> YogiSalonPalette.BrassBright
                        else -> YogiSalonPalette.IvoryCream
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!eliminated && ygState.config.livesPerPlayer > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = ygBidiIsolate(PersianDigits.format(lives)),
                            style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 13.sp, tabularNums = true),
                            fontWeight = FontWeight.Bold,
                            color = YogiSalonPalette.IvoryCream,
                        )
                    }
                }
            }
            if (eliminated) {
                Surface(
                    shape = CircleShape,
                    color = YogiSalonPalette.CrimsonLip.copy(alpha = 0.48f),
                    border = BorderStroke(0.7.dp, Color(0xFFFCA5A5).copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "حذف‌شده",
                        style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 12.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFECACA),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (constraints.isEmpty()) {
                            YogiSalonPalette.WalnutInner
                        } else {
                            YogiSalonPalette.EmeraldTop.copy(alpha = 0.28f)
                        },
                        border = BorderStroke(
                            0.7.dp,
                            if (constraints.isEmpty()) {
                                YogiSalonPalette.BrassMid.copy(alpha = 0.24f)
                            } else {
                                Color(0xFF6EE7B7).copy(alpha = 0.62f)
                            },
                        ),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        Text(
                            text = if (compact) {
                                "${ygBidiIsolate(PersianDigits.format(constraints.size))} محدودیت"
                            } else {
                                "${ygBidiIsolate(PersianDigits.format(constraints.size))} محدودیت فعال"
                            },
                            style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 12.sp, tabularNums = true),
                            color = if (constraints.isEmpty()) {
                                YogiSalonPalette.TextMuted
                            } else {
                                Color(0xFFA7F3D0)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (canReport && compact) {
                        Icon(
                            imageVector = Icons.Filled.ReportProblem,
                            contentDescription = "گزارش خطا",
                            tint = Color(0xFFFDBA74),
                            modifier = Modifier
                                .padding(start = 3.dp)
                                .size(13.dp),
                        )
                    }
                }
                if (canReport && !compact) {
                    Text(
                        text = "لمس برای بررسی / خطا",
                        style = ygTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 12.sp),
                        color = Color(0xFFFDBA74),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
