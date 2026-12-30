package com.example.ui.mafia

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.HoldToRevealSecretCard
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.feedback.JamBaziSoundEffect
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import com.example.ui.session.LocalSessionChatAction

/**
 * صفحه اصلی و تمام‌فاز بازی «مافیا بدون راوی» با اتمسفر نوآر سه‌حالته (شب / روز / رأی‌گیری)،
 * میز دو‌منطقه‌ای لندسکیپ، چیدمان فشرده پرتره، کارت نقش محرمانه و بازخورد لمسی/صوتی.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MafiaGameplayAndResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    mafiaState: MafiaMatchState,
    onAcknowledgeRoleSeen: () -> Unit,
    onAdvanceDiscussion: () -> Unit,
    onCastDayVote: (PlayerId?) -> Unit,
    onFinishDefense: () -> Unit,
    onCastEliminationVote: (Boolean) -> Unit,
    onSubmitNightAction: (MafiaNightActionType, PlayerId?) -> Unit,
    onAdvanceMorningReport: () -> Unit,
    onReturnToLobby: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalJamBaziFeedback.current
    val haptics = rememberTabletopHaptics()
    val view = LocalView.current
    var showRolePeekDialog by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    BackHandler {
        when {
            showRolePeekDialog -> showRolePeekDialog = false
            else -> showLeaveConfirm = true
        }
    }

    LaunchedEffect(mafiaState.phase, mafiaState.dayRound) {
        val effect = when (mafiaState.phase) {
            MafiaPhase.FINISHED -> JamBaziSoundEffect.MATCH_VICTORY
            MafiaPhase.DEALING_PENDING -> JamBaziSoundEffect.CARD_DEAL_FLICK
            MafiaPhase.ROLE_REVEAL,
            MafiaPhase.MORNING_REPORT,
            MafiaPhase.DAY_DISCUSSION,
            MafiaPhase.NIGHT_ACTIONS -> JamBaziSoundEffect.TURN_CHIME
            else -> null
        }
        if (effect != null) {
            feedback?.playCue(effect, view, strongHaptic = mafiaState.phase == MafiaPhase.FINISHED)
        }
        when (mafiaState.phase) {
            MafiaPhase.FINISHED -> {
                haptics.accentPulse()
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
            }
            MafiaPhase.NIGHT_ACTIONS,
            MafiaPhase.DAY_DISCUSSION,
            MafiaPhase.DAY_VOTING,
            MafiaPhase.ELIMINATION_VOTE,
            MafiaPhase.MORNING_REPORT -> haptics.accentPulse()
            else -> Unit
        }
    }

    val mood = when (mafiaState.phase) {
        MafiaPhase.DEALING_PENDING,
        MafiaPhase.ROLE_REVEAL,
        MafiaPhase.NIGHT_ACTIONS,
        MafiaPhase.NIGHT_RESOLVE_PENDING -> MafiaNoirMood.NIGHT
        MafiaPhase.DAY_DISCUSSION,
        MafiaPhase.MORNING_REPORT -> MafiaNoirMood.DAY
        MafiaPhase.DAY_VOTING,
        MafiaPhase.DEFENSE,
        MafiaPhase.ELIMINATION_VOTE -> MafiaNoirMood.TRIAL
        MafiaPhase.FINISHED -> MafiaNoirMood.VICTORY
    }

    val phaseLabelFa = when (mafiaState.phase) {
        MafiaPhase.DEALING_PENDING -> "توزیع نقش"
        MafiaPhase.ROLE_REVEAL -> "مشاهده نقش"
        MafiaPhase.DAY_DISCUSSION -> "گفت‌وگو"
        MafiaPhase.DAY_VOTING -> "رأی‌گیری"
        MafiaPhase.DEFENSE -> "دفاعیه"
        MafiaPhase.ELIMINATION_VOTE -> "رأی حذف"
        MafiaPhase.NIGHT_ACTIONS -> "عملیات شب"
        MafiaPhase.NIGHT_RESOLVE_PENDING -> "پردازش"
        MafiaPhase.MORNING_REPORT -> "گزارش صبح"
        MafiaPhase.FINISHED -> "پایان بازی"
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val remainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]
    val showRolePeekPill = mafiaState.phase != MafiaPhase.FINISHED &&
        mafiaState.phase != MafiaPhase.DEALING_PENDING &&
        snapshot.localMafiaRoleCard != null
    val aliveCount = mafiaState.alivePlayerIds.size
    val deadCount = (mafiaState.participants.size - aliveCount).coerceAtLeast(0)
    val renderPendingResolve = mafiaState.phase == MafiaPhase.NIGHT_RESOLVE_PENDING ||
        mafiaState.pendingDayEliminationPlayerId != null

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(modifier = modifier.fillMaxSize()) {
            MafiaNoirTableShell(
                mood = mood,
                winnerTeam = mafiaState.winnerTeam,
                modifier = Modifier.testTag("mafia_gameplay_screen"),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    val isLandscape = maxWidth >= maxHeight
                    val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
                    val isCompactViewport = isLandscape || isCompactPortrait
                    val showAlivePillInHud = isLandscape || maxWidth >= 340.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = if (isCompactViewport) 10.dp else 14.dp,
                                vertical = if (isCompactViewport) 4.dp else 8.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 5.dp else 8.dp),
                    ) {
                        // نوار HUD تک‌ردیفه جمع‌وجور (بدون اشغال ارتفاع اضافه TopAppBar)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 5.dp else 8.dp),
                        ) {
                            MafiaPhaseMedallion(
                                mood = mood,
                                dayRound = mafiaState.dayRound,
                                phaseLabelFa = phaseLabelFa,
                                compact = isCompactPortrait,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .testTag("mafia_phase_medallion"),
                            )
                            if (showAlivePillInHud && mafiaState.phase != MafiaPhase.FINISHED) {
                                MafiaAliveCountPill(
                                    aliveCount = aliveCount,
                                    deadCount = deadCount,
                                    compact = isCompactViewport,
                                    modifier = Modifier.testTag("mafia_alive_count_pill"),
                                )
                            }
                            if (remainingMs != null && mafiaState.phase != MafiaPhase.FINISHED) {
                                MafiaTimerPlaque(
                                    remainingMs = remainingMs,
                                    compact = isCompactViewport,
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            if (showRolePeekPill) {
                                Surface(
                                    onClick = {
                                        haptics.lightTap()
                                        showRolePeekDialog = true
                                    },
                                    shape = CircleShape,
                                    color = MafiaNoirPalette.ObsidianPlaque,
                                    border = BorderStroke(1.dp, MafiaNoirPalette.BrassMid.copy(alpha = 0.72f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 34.dp)
                                        .testTag("mafia_role_peek_pill"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (isCompactPortrait) 8.dp else 11.dp,
                                            vertical = 5.dp,
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Badge,
                                            contentDescription = "کارت نقش من",
                                            tint = MafiaNoirPalette.BrassBright,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        if (!isCompactPortrait) {
                                            Text(
                                                text = "نقش من",
                                                style = mafiaTightTextStyle(MaterialTheme.typography.labelMedium, 11.sp, 13.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = MafiaNoirPalette.IvoryCream,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            LocalSessionChatAction.current?.invoke()
                            Box {
                                IconButton(
                                    onClick = {
                                        haptics.lightTap()
                                        showMenu = true
                                    },
                                    modifier = Modifier.testTag("mafia_top_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "منوی بازی",
                                        tint = MafiaNoirPalette.IvoryCream,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                ) {
                                    if (mafiaState.phase != MafiaPhase.FINISHED) {
                                        DropdownMenuItem(
                                            text = { Text("پیشنهاد پایان زودهنگام") },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.StopCircle, contentDescription = null)
                                            },
                                            onClick = {
                                                showMenu = false
                                                onProposeEarlyTermination()
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("خروج از اتاق") },
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
                                        },
                                        onClick = {
                                            showMenu = false
                                            showLeaveConfirm = true
                                        },
                                    )
                                }
                            }
                        }

                        if (remainingMs != null && mafiaState.phase != MafiaPhase.FINISHED) {
                            val remSec = ((remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
                            val totSec = maxOf(remSec, 60)
                            PulsingUrgentTimerBar(
                                remainingSeconds = remSec,
                                totalSeconds = totSec,
                                barHeight = if (isCompactViewport) 4.dp else 6.dp,
                            )
                        }

                        if (mafiaState.phase == MafiaPhase.FINISHED) {
                            // صفحه نتایج پایان بازی: کارت پیروزی + دکمه‌های هم‌ردیف بدون اسکرول در لندسکیپ و پرتره فشرده
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 760.dp)
                                        .verticalScroll(rememberScrollState())
                                        .navigationBarsPadding(),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 8.dp else 12.dp),
                                ) {
                                    MafiaFinishedResultsPanel(
                                        mafiaState = mafiaState,
                                        onReturnToLobby = onReturnToLobby,
                                        onRequestLeaveRoom = onRequestLeaveRoom,
                                        compact = isCompactViewport,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                            }
                        } else if (isLandscape) {
                            // میز دو‌منطقه‌ای لندسکیپ بدون اسکرول: شورای بازیکنان در یک سو و پنل اقدام/فاز در سوی دیگر
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .navigationBarsPadding(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                // منطقه شورای بازیکنان (۵ تا ۱۲ نفر)
                                val allPlayers = remember(mafiaState.participants) {
                                    mafiaState.participants.keys.toList()
                                }
                                val voteCounts = remember(mafiaState.dayVotesByVoter) {
                                    mafiaState.dayVotesByVoter.values.filterNotNull().groupingBy { it }.eachCount()
                                }
                                val accusedId = mafiaState.defenseSpeakerPlayerId ?: mafiaState.nominatedPlayerId

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MafiaNoirPalette.WalnutCard.copy(alpha = 0.86f),
                                    border = BorderStroke(1.1.dp, MafiaNoirPalette.BrassMid.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(0.47f)
                                        .fillMaxHeight()
                                        .testTag("mafia_council_zone"),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        MafiaCouncilZoneHeader(
                                            titleFa = "شورای شهر",
                                            badgeFa = mafiaBidiIsolate("${PersianDigits.format(aliveCount)} زنده • ${PersianDigits.format(deadCount)} حذف"),
                                            accent = MafiaNoirPalette.BrassBright,
                                        )
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            allPlayers.forEach { pid ->
                                                val isAlive = pid in mafiaState.alivePlayerIds
                                                MafiaCouncilSeatDossier(
                                                    displayName = mafiaDisplayName(mafiaState, pid),
                                                    isAlive = isAlive,
                                                    voteCount = voteCounts[pid] ?: 0,
                                                    isAccusedOrSpeaker = accusedId == pid,
                                                    isLocalPlayer = pid == snapshot.localPlayerId,
                                                    publiclyRevealedRole = mafiaPublicRevealedRole(mafiaState, pid),
                                                    compact = true,
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.485f)
                                                        .testTag("mafia_council_seat_$pid"),
                                                )
                                            }
                                        }
                                    }
                                }

                                // منطقه اقدام و وضعیت فاز
                                Column(
                                    modifier = Modifier
                                        .weight(0.53f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState())
                                        .testTag("mafia_action_zone"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    EarlyTerminationVoteBanner(
                                        roomState = snapshot.roomState,
                                        localPlayerId = snapshot.localPlayerId,
                                        nowMonotonicMs = snapshot.currentMonotonicMs,
                                        onCastVote = onCastEarlyTerminationVote,
                                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN],
                                    )
                                    MafiaActivePhaseContent(
                                        renderPendingResolve = renderPendingResolve,
                                        snapshot = snapshot,
                                        mafiaState = mafiaState,
                                        remainingMs = remainingMs,
                                        compact = true,
                                        showRosterInDiscussion = false,
                                        onAcknowledgeRoleSeen = {
                                            haptics.accentPulse()
                                            feedback?.playCue(JamBaziSoundEffect.CARD_PLAY_DROP, view)
                                            onAcknowledgeRoleSeen()
                                        },
                                        onAdvanceDiscussion = {
                                            haptics.lightTap()
                                            feedback?.playCue(JamBaziSoundEffect.LINE_DRAW_TICK, view)
                                            onAdvanceDiscussion()
                                        },
                                        onCastDayVote = { target ->
                                            haptics.lightTap()
                                            feedback?.playCue(JamBaziSoundEffect.BOX_CLAIM_POP, view)
                                            onCastDayVote(target)
                                        },
                                        onFinishDefense = {
                                            haptics.lightTap()
                                            feedback?.playCue(JamBaziSoundEffect.LINE_DRAW_TICK, view)
                                            onFinishDefense()
                                        },
                                        onCastEliminationVote = { eliminate ->
                                            haptics.accentPulse()
                                            feedback?.playCue(JamBaziSoundEffect.BOX_CLAIM_POP, view)
                                            onCastEliminationVote(eliminate)
                                        },
                                        onSubmitNightAction = { actionType, targetId ->
                                            haptics.accentPulse()
                                            feedback?.playCue(JamBaziSoundEffect.CARD_PLAY_DROP, view, strongHaptic = true)
                                            onSubmitNightAction(actionType, targetId)
                                        },
                                        onAdvanceMorningReport = {
                                            haptics.accentPulse()
                                            feedback?.playCue(JamBaziSoundEffect.TURN_CHIME, view)
                                            onAdvanceMorningReport()
                                        },
                                        onReturnToLobby = onReturnToLobby,
                                        onRequestLeaveRoom = onRequestLeaveRoom,
                                    )
                                }
                            }
                        } else {
                            // چیدمان پرتره (استاندارد و فشرده ۳۲۰×۴۷۰dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 720.dp)
                                        .verticalScroll(rememberScrollState())
                                        .navigationBarsPadding(),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 8.dp else 12.dp),
                                ) {
                                    EarlyTerminationVoteBanner(
                                        roomState = snapshot.roomState,
                                        localPlayerId = snapshot.localPlayerId,
                                        nowMonotonicMs = snapshot.currentMonotonicMs,
                                        onCastVote = onCastEarlyTerminationVote,
                                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN],
                                    )
                                    MafiaActivePhaseContent(
                                        renderPendingResolve = renderPendingResolve,
                                        snapshot = snapshot,
                                        mafiaState = mafiaState,
                                        remainingMs = remainingMs,
                                        compact = isCompactPortrait,
                                        showRosterInDiscussion = true,
                                        onAcknowledgeRoleSeen = {
                                            haptics.accentPulse()
                                            feedback?.playCue(JamBaziSoundEffect.CARD_PLAY_DROP, view)
                                            onAcknowledgeRoleSeen()
                                        },
                                        onAdvanceDiscussion = {
                                            haptics.lightTap()
                                            feedback?.playCue(JamBaziSoundEffect.LINE_DRAW_TICK, view)
                                            onAdvanceDiscussion()
                                        },
                                        onCastDayVote = { target ->
                                            haptics.lightTap()
                                            feedback?.playCue(JamBaziSoundEffect.BOX_CLAIM_POP, view)
                                            onCastDayVote(target)
                                        },
                                        onFinishDefense = {
                                            haptics.lightTap()
                                            feedback?.playCue(JamBaziSoundEffect.LINE_DRAW_TICK, view)
                                            onFinishDefense()
                                        },
                                        onCastEliminationVote = { eliminate ->
                                            haptics.accentPulse()
                                            feedback?.playCue(JamBaziSoundEffect.BOX_CLAIM_POP, view)
                                            onCastEliminationVote(eliminate)
                                        },
                                        onSubmitNightAction = { actionType, targetId ->
                                            haptics.accentPulse()
                                            feedback?.playCue(JamBaziSoundEffect.CARD_PLAY_DROP, view, strongHaptic = true)
                                            onSubmitNightAction(actionType, targetId)
                                        },
                                        onAdvanceMorningReport = {
                                            haptics.accentPulse()
                                            feedback?.playCue(JamBaziSoundEffect.TURN_CHIME, view)
                                            onAdvanceMorningReport()
                                        },
                                        onReturnToLobby = onReturnToLobby,
                                        onRequestLeaveRoom = onRequestLeaveRoom,
                                    )
                                    Spacer(modifier = Modifier.height(if (isCompactPortrait) 10.dp else 18.dp))
                                }
                            }
                        }
                    }
                }
            }

            MafiaNoirTransitionBanner(
                phase = mafiaState.phase,
                dayRound = mafiaState.dayRound,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .zIndex(18f),
            )

            ConfettiCannonOverlay(
                active = mafiaState.phase == MafiaPhase.FINISHED && animationsEnabled,
                modifier = Modifier.zIndex(20f),
            )

            // پرده تاریک مجزا + کارت نقش محرمانه در درخت اصلی (بدون ادغام معنایی Compose)
            if (showRolePeekDialog) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xB8060403))
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { showRolePeekDialog = false })
                        }
                        .zIndex(30f),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .zIndex(31f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 460.dp)
                            .fillMaxWidth()
                            .testTag("mafia_role_peek_dialog"),
                        shape = RoundedCornerShape(24.dp),
                        color = MafiaNoirPalette.WalnutCard,
                        border = BorderStroke(1.6.dp, mafiaBrassBorderBrush()),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "کارت نقش من",
                                    style = mafiaTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 19.sp),
                                    fontWeight = FontWeight.Black,
                                    color = MafiaNoirPalette.BrassBright,
                                )
                                IconButton(
                                    onClick = {
                                        haptics.lightTap()
                                        showRolePeekDialog = false
                                    },
                                    modifier = Modifier.testTag("mafia_role_peek_close_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "بستن کارت نقش",
                                        tint = MafiaNoirPalette.IvoryCream,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            HoldToRevealSecretCard(
                                hiddenTitleFa = "کارت محرمانه شما",
                                hiddenHintFa = "برای دیدن نقش، لمس کنید و نگه دارید",
                                accentColor = mafiaRoleVisual(snapshot.localMafiaRoleCard?.role).accent,
                                toggleButtonTag = "mafia_role_peek_toggle",
                                cardTag = "mafia_role_peek_secret_card",
                                useWaxSealBack = true,
                                flipDurationMs = 650,
                            ) {
                                MafiaRoleSecretBody(
                                    mafiaState = mafiaState,
                                    roleCard = snapshot.localMafiaRoleCard,
                                    detectiveReports = snapshot.localMafiaDetectiveReports,
                                )
                            }
                        }
                    }
                }
            }

            if (showLeaveConfirm) {
                AlertDialog(
                    onDismissRequest = { showLeaveConfirm = false },
                    containerColor = MafiaNoirPalette.WalnutCard,
                    titleContentColor = MafiaNoirPalette.BrassBright,
                    textContentColor = MafiaNoirPalette.IvoryCream,
                    title = { Text("خروج از بازی؟", fontWeight = FontWeight.Black) },
                    text = { Text("آیا مطمئن هستید که می‌خواهید اتاق بازی مافیا را ترک کنید؟") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showLeaveConfirm = false
                                onRequestLeaveRoom()
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("خروج", color = MafiaNoirPalette.CrimsonBright, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showLeaveConfirm = false },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("انصراف", color = MafiaNoirPalette.IvoryCream)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun MafiaActivePhaseContent(
    renderPendingResolve: Boolean,
    snapshot: LiveSessionUiSnapshot,
    mafiaState: MafiaMatchState,
    remainingMs: Long?,
    compact: Boolean,
    showRosterInDiscussion: Boolean,
    onAcknowledgeRoleSeen: () -> Unit,
    onAdvanceDiscussion: () -> Unit,
    onCastDayVote: (PlayerId?) -> Unit,
    onFinishDefense: () -> Unit,
    onCastEliminationVote: (Boolean) -> Unit,
    onSubmitNightAction: (MafiaNightActionType, PlayerId?) -> Unit,
    onAdvanceMorningReport: () -> Unit,
    onReturnToLobby: () -> Unit,
    onRequestLeaveRoom: () -> Unit,
) {
    AnimatedContent(
        targetState = if (renderPendingResolve) MafiaPhase.NIGHT_RESOLVE_PENDING else mafiaState.phase,
        transitionSpec = {
            fadeIn(tween(220)).togetherWith(fadeOut(tween(150)))
        },
        label = "mafia_phase_content",
    ) { phase ->
        when (phase) {
            MafiaPhase.DEALING_PENDING -> MafiaDealingPendingPanel(compact = compact)
            MafiaPhase.ROLE_REVEAL -> MafiaRoleRevealPanel(
                mafiaState = mafiaState,
                localPlayerId = snapshot.localPlayerId,
                roleCard = snapshot.localMafiaRoleCard,
                detectiveReports = snapshot.localMafiaDetectiveReports,
                compact = compact,
                onAcknowledgeRoleSeen = onAcknowledgeRoleSeen,
            )
            MafiaPhase.DAY_DISCUSSION -> MafiaDayDiscussionPanel(
                mafiaState = mafiaState,
                localPlayerId = snapshot.localPlayerId,
                remainingMs = remainingMs,
                compact = compact,
                showRoster = showRosterInDiscussion,
                onAdvanceDiscussion = onAdvanceDiscussion,
            )
            MafiaPhase.DAY_VOTING -> MafiaDayVotingPanel(
                mafiaState = mafiaState,
                localPlayerId = snapshot.localPlayerId,
                remainingMs = remainingMs,
                compact = compact,
                onCastDayVote = onCastDayVote,
            )
            MafiaPhase.DEFENSE -> MafiaDefensePanel(
                mafiaState = mafiaState,
                localPlayerId = snapshot.localPlayerId,
                remainingMs = remainingMs,
                compact = compact,
                onFinishDefense = onFinishDefense,
            )
            MafiaPhase.ELIMINATION_VOTE -> MafiaEliminationVotePanel(
                mafiaState = mafiaState,
                localPlayerId = snapshot.localPlayerId,
                remainingMs = remainingMs,
                compact = compact,
                onCastEliminationVote = onCastEliminationVote,
            )
            MafiaPhase.NIGHT_ACTIONS -> MafiaNightActionsPanel(
                mafiaState = mafiaState,
                localPlayerId = snapshot.localPlayerId,
                roleCard = snapshot.localMafiaRoleCard,
                detectiveReports = snapshot.localMafiaDetectiveReports,
                remainingMs = remainingMs,
                compact = compact,
                onSubmitNightAction = onSubmitNightAction,
            )
            MafiaPhase.NIGHT_RESOLVE_PENDING -> MafiaPendingResolvePanel(compact = compact)
            MafiaPhase.MORNING_REPORT -> MafiaMorningReportPanel(
                mafiaState = mafiaState,
                remainingMs = remainingMs,
                compact = compact,
                onAdvanceMorningReport = onAdvanceMorningReport,
            )
            MafiaPhase.FINISHED -> MafiaFinishedResultsPanel(
                mafiaState = mafiaState,
                onReturnToLobby = onReturnToLobby,
                onRequestLeaveRoom = onRequestLeaveRoom,
                compact = compact,
            )
        }
    }
}
