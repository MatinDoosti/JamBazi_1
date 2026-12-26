package com.example.ui.mafia

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.HoldToRevealSecretCard
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.feedback.JamBaziSoundEffect
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.R

/**
 * صفحه اصلی و تمام‌فاز بازی «مافیا بدون راوی» با اتمسفر پویا، کارت نقش محرمانه و بازخورد لمسی/صوتی.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
        if (mafiaState.phase == MafiaPhase.FINISHED) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    val atmosphere = when (mafiaState.phase) {
        MafiaPhase.DEALING_PENDING,
        MafiaPhase.ROLE_REVEAL,
        MafiaPhase.NIGHT_ACTIONS,
        MafiaPhase.NIGHT_RESOLVE_PENDING -> GameTableAtmosphere.NOCTURNAL_MAFIA
        MafiaPhase.DAY_DISCUSSION,
        MafiaPhase.DAY_VOTING,
        MafiaPhase.DEFENSE,
        MafiaPhase.ELIMINATION_VOTE,
        MafiaPhase.MORNING_REPORT -> GameTableAtmosphere.DAYLIGHT_COUNCIL
        MafiaPhase.FINISHED -> GameTableAtmosphere.VICTORY_GOLD
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val remainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]
    val showRolePeekPill = mafiaState.phase != MafiaPhase.FINISHED &&
        mafiaState.phase != MafiaPhase.DEALING_PENDING &&
        snapshot.localMafiaRoleCard != null

    val isNightPhase = atmosphere == GameTableAtmosphere.NOCTURNAL_MAFIA
    val isVictoryPhase = atmosphere == GameTableAtmosphere.VICTORY_GOLD
    val dawnTintTop by animateColorAsState(
        targetValue = when {
            isVictoryPhase -> Color(0x66422C0A)
            isNightPhase -> Color(0x550C1638)
            else -> Color(0x665E3314)
        },
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "mafia_sky_top"
    )
    val dawnTintBottom by animateColorAsState(
        targetValue = when {
            isVictoryPhase -> Color(0x331C1204)
            isNightPhase -> Color(0x44070B1E)
            else -> Color(0x44361C0E)
        },
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "mafia_sky_bottom"
    )
    val celestialGlow by animateColorAsState(
        targetValue = when {
            isVictoryPhase -> Color(0x5CF4C05A)
            isNightPhase -> Color(0x48607CD9)
            else -> Color(0x5AEF9B47)
        },
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "mafia_celestial_glow"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        GameTableBackground(
            theme = GameSurfaceTheme.NOIR_NIGHT,
            backdropDrawableRes = R.drawable.img_mafia_game_1797855532510,
            backdropScrimAlpha = 0.72f,
            modifier = modifier.testTag("mafia_gameplay_screen"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(dawnTintTop, Color.Transparent, dawnTintBottom)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(celestialGlow, Color.Transparent),
                            radius = 900f
                        )
                    )
            )
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = Color(0xFFFFF6E8),
                            actionIconContentColor = Color(0xFFFFF6E8),
                        ),
                        title = {
                            Text(
                                text = "مافیا بدون راوی",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        actions = {
                            LocalSessionChatAction.current?.invoke()
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("mafia_top_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "منوی بازی",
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
                        },
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        EarlyTerminationVoteBanner(
                            roomState = snapshot.roomState,
                            localPlayerId = snapshot.localPlayerId,
                            nowMonotonicMs = snapshot.currentMonotonicMs,
                            onCastVote = onCastEarlyTerminationVote,
                            syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                            syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN],
                        )

                        if (remainingMs != null && mafiaState.phase != MafiaPhase.FINISHED) {
                            val remSec = ((remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
                            val totSec = maxOf(remSec, 60)
                            PulsingUrgentTimerBar(
                                remainingSeconds = remSec,
                                totalSeconds = totSec,
                                barHeight = 7.dp
                            )
                        }

                        if (showRolePeekPill) {
                            Surface(
                                onClick = { showRolePeekDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("mafia_role_peek_pill"),
                                shape = CircleShape,
                                color = Color(0xD6182033),
                                border = BorderStroke(1.dp, Color(0x88D4A657)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Badge,
                                        contentDescription = null,
                                        tint = Color(0xFFF0CB7E),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "کارت نقش من",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF9F3E9),
                                    )
                                }
                            }
                        }

                        val renderPendingResolve = mafiaState.phase == MafiaPhase.NIGHT_RESOLVE_PENDING ||
                            mafiaState.pendingDayEliminationPlayerId != null

                        AnimatedContent(
                            targetState = if (renderPendingResolve) MafiaPhase.NIGHT_RESOLVE_PENDING else mafiaState.phase,
                            transitionSpec = {
                                fadeIn(tween(240)).togetherWith(fadeOut(tween(160)))
                            },
                            label = "mafia_phase_content",
                        ) { phase ->
                            when (phase) {
                                MafiaPhase.DEALING_PENDING -> MafiaDealingPendingPanel()
                                MafiaPhase.ROLE_REVEAL -> MafiaRoleRevealPanel(
                                    mafiaState = mafiaState,
                                    localPlayerId = snapshot.localPlayerId,
                                    roleCard = snapshot.localMafiaRoleCard,
                                    detectiveReports = snapshot.localMafiaDetectiveReports,
                                    onAcknowledgeRoleSeen = {
                                        feedback?.playCue(JamBaziSoundEffect.CARD_PLAY_DROP, view)
                                        onAcknowledgeRoleSeen()
                                    },
                                )
                                MafiaPhase.DAY_DISCUSSION -> MafiaDayDiscussionPanel(
                                    mafiaState = mafiaState,
                                    localPlayerId = snapshot.localPlayerId,
                                    remainingMs = remainingMs,
                                    onAdvanceDiscussion = {
                                        feedback?.playCue(JamBaziSoundEffect.LINE_DRAW_TICK, view)
                                        onAdvanceDiscussion()
                                    },
                                )
                                MafiaPhase.DAY_VOTING -> MafiaDayVotingPanel(
                                    mafiaState = mafiaState,
                                    localPlayerId = snapshot.localPlayerId,
                                    remainingMs = remainingMs,
                                    onCastDayVote = { target ->
                                        feedback?.playCue(JamBaziSoundEffect.BOX_CLAIM_POP, view)
                                        onCastDayVote(target)
                                    },
                                )
                                MafiaPhase.DEFENSE -> MafiaDefensePanel(
                                    mafiaState = mafiaState,
                                    localPlayerId = snapshot.localPlayerId,
                                    remainingMs = remainingMs,
                                    onFinishDefense = {
                                        feedback?.playCue(JamBaziSoundEffect.LINE_DRAW_TICK, view)
                                        onFinishDefense()
                                    },
                                )
                                MafiaPhase.ELIMINATION_VOTE -> MafiaEliminationVotePanel(
                                    mafiaState = mafiaState,
                                    localPlayerId = snapshot.localPlayerId,
                                    remainingMs = remainingMs,
                                    onCastEliminationVote = { eliminate ->
                                        feedback?.playCue(JamBaziSoundEffect.BOX_CLAIM_POP, view)
                                        onCastEliminationVote(eliminate)
                                    },
                                )
                                MafiaPhase.NIGHT_ACTIONS -> MafiaNightActionsPanel(
                                    mafiaState = mafiaState,
                                    localPlayerId = snapshot.localPlayerId,
                                    roleCard = snapshot.localMafiaRoleCard,
                                    detectiveReports = snapshot.localMafiaDetectiveReports,
                                    remainingMs = remainingMs,
                                    onSubmitNightAction = { actionType, targetId ->
                                        feedback?.playCue(JamBaziSoundEffect.CARD_PLAY_DROP, view, strongHaptic = true)
                                        onSubmitNightAction(actionType, targetId)
                                    },
                                )
                                MafiaPhase.NIGHT_RESOLVE_PENDING -> MafiaPendingResolvePanel()
                                MafiaPhase.MORNING_REPORT -> MafiaMorningReportPanel(
                                    mafiaState = mafiaState,
                                    remainingMs = remainingMs,
                                    onAdvanceMorningReport = {
                                        feedback?.playCue(JamBaziSoundEffect.TURN_CHIME, view)
                                        onAdvanceMorningReport()
                                    },
                                )
                                MafiaPhase.FINISHED -> MafiaFinishedResultsPanel(
                                    mafiaState = mafiaState,
                                    onReturnToLobby = onReturnToLobby,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }

        ConfettiCannonOverlay(
            active = mafiaState.phase == MafiaPhase.FINISHED && animationsEnabled,
            modifier = Modifier.zIndex(20f)
        )

        if (showRolePeekDialog) {
            Dialog(
                onDismissRequest = { showRolePeekDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("mafia_role_peek_dialog"),
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xF5111624),
                    border = BorderStroke(1.2.dp, Color(0x77D4A657)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "کارت نقش من",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFF5E6),
                            )
                            IconButton(
                                onClick = { showRolePeekDialog = false },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("mafia_role_peek_close_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "بستن کارت نقش",
                                    tint = Color(0xFFFFF5E6),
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
                title = { Text("خروج از بازی؟") },
                text = { Text("آیا مطمئن هستید که می‌خواهید اتاق بازی مافیا را ترک کنید؟") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLeaveConfirm = false
                            onRequestLeaveRoom()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("خروج")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showLeaveConfirm = false },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("انصراف")
                    }
                },
            )
        }
    }
}
