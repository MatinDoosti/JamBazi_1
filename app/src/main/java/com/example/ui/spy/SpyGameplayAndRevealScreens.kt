package com.example.ui.spy

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.spy.SpyLocation
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyMatchTerminationReason
import com.example.game.spy.SpyPrivateRoleCard
import com.example.game.spy.SpyRoundRevealedOutcome
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpyRoundResolutionReason
import com.example.game.spy.SpyRoundWinnerSide
import com.example.game.spy.SpySecretRole
import com.example.game.spy.SpyVariantMode
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar

/**
 * صفحه انتظار توزیع مهروموم‌شده نقش‌ها در شروع راند (`DEALING_PENDING`).
 */
@Composable
fun SpyDealingPendingScreen(
    snapshot: LiveSessionUiSnapshot,
    spyState: SpyMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    SpyNoirTableShell(
        mood = SpyNoirMood.BRIEFING,
        modifier = modifier.testTag("spy_dealing_pending_screen")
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
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SpyNoirPalette.WalnutCard,
                border = BorderStroke(1.5.dp, spyBrassBorderBrush())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpyTopSecretStamp(textFa = "محرمانه • در حال آماده‌سازی")
                    CircularProgressIndicator(
                        color = SpyNoirPalette.BrassBright,
                        trackColor = SpyNoirPalette.WalnutCardInner
                    )
                    val roundStr = spyBidiIsolate(PersianDigits.format(spyState.currentRoundIndex))
                    Text(
                        text = "در حال آماده‌سازی نقش‌های راند $roundStr...",
                        style = spyTightTextStyle(
                            MaterialTheme.typography.titleMedium,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = SpyNoirPalette.IvoryCream,
                        textAlign = TextAlign.Center
                    )
                    val playerCountStr = spyBidiIsolate(PersianDigits.format(spyState.activePlayerIds.size))
                    Text(
                        text = "توزیع پرونده نقش برای $playerCountStr بازیکن حاضر...",
                        style = spyTightTextStyle(
                            MaterialTheme.typography.bodySmall,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = SpyNoirPalette.TextMutedWarm,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(
                        onClick = onRequestLeaveRoom,
                        border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = SpyNoirPalette.IvoryCream
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("خروج امن از اتاق")
                    }
                }
            }
        }
    }
}

/**
 * صفحه مشاهده خصوصی نقش (`ROLE_REVEAL`):
 * - کارت نقش به‌صورت پیش‌فرض کاملاً پنهان است (Anti-Shoulder-Surfing).
 * - در افقی (`landscape`) به‌صورت میز عملیات دو-بخشی بدون اسکرول اجباری نمایش داده می‌شود.
 * - ناوردای بی‌طرفی کامل در حالت جاسوس کور حفظ می‌شود (`spy_card_neutral_word_title`).
 */
@Composable
fun SpyRoleRevealScreen(
    snapshot: LiveSessionUiSnapshot,
    spyState: SpyMatchState,
    onAcknowledgeRoleSeen: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val round = spyState.currentRound
    val roleCard = snapshot.localSpyRoleCard
    var isCardRevealed by remember(spyState.currentRoundIndex) { mutableStateOf(false) }
    var hasPeekedOnce by remember(spyState.currentRoundIndex) { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    val haptics = rememberTabletopHaptics()

    BackHandler { showLeaveConfirm = true }

    val alreadyAcked = round != null && snapshot.localPlayerId in round.acknowledgedPlayers
    val ackCount = round?.acknowledgedPlayers?.size ?: 0
    val totalActive = spyState.activePlayerIds.size

    SpyNoirTableShell(
        mood = SpyNoirMood.BRIEFING,
        modifier = modifier.testTag("spy_role_reveal_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val compact = isLandscape || isCompactPortrait

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 960.dp else 640.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
            ) {
                SpyCompactHudBar(
                    phase = SpyRoundPhase.ROLE_REVEAL,
                    mood = SpyNoirMood.BRIEFING,
                    roundIndex = spyState.currentRoundIndex,
                    totalRounds = spyState.config.totalRounds,
                    titleFa = "مشاهده محرمانه نقش",
                    compact = compact,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onRequestLeaveRoom = { showLeaveConfirm = true }
                )

                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = snapshot.localPlayerId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote,
                    syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                    syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                )

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            SpyPrivateCardSurface(
                                roleCard = roleCard,
                                isRevealed = isCardRevealed,
                                compact = true,
                                onToggleReveal = {
                                    haptics.lightTap()
                                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                    isCardRevealed = !isCardRevealed
                                    if (isCardRevealed) hasPeekedOnce = true
                                },
                                toggleButtonTestTag = "spy_toggle_role_reveal_button"
                            )
                        }

                        SpyRoleAckPanel(
                            ackCount = ackCount,
                            totalActive = totalActive,
                            alreadyAcked = alreadyAcked,
                            hasPeekedOnce = hasPeekedOnce,
                            canAck = roleCard != null,
                            compact = true,
                            onAck = {
                                haptics.accentPulse()
                                isCardRevealed = false
                                onAcknowledgeRoleSeen()
                            },
                            modifier = Modifier.weight(0.42f)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("spy_role_reveal_list"),
                        contentPadding = PaddingValues(bottom = if (compact) 8.dp else 16.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
                    ) {
                        item(key = "privacy_role_card") {
                            SpyPrivateCardSurface(
                                roleCard = roleCard,
                                isRevealed = isCardRevealed,
                                compact = compact,
                                onToggleReveal = {
                                    haptics.lightTap()
                                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                    isCardRevealed = !isCardRevealed
                                    if (isCardRevealed) hasPeekedOnce = true
                                },
                                toggleButtonTestTag = "spy_toggle_role_reveal_button"
                            )
                        }

                        item(key = "ack_section") {
                            SpyRoleAckPanel(
                                ackCount = ackCount,
                                totalActive = totalActive,
                                alreadyAcked = alreadyAcked,
                                hasPeekedOnce = hasPeekedOnce,
                                canAck = roleCard != null,
                                compact = compact,
                                onAck = {
                                    haptics.accentPulse()
                                    isCardRevealed = false
                                    onAcknowledgeRoleSeen()
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showLeaveConfirm) {
            SpyLeaveMatchConfirmDialog(
                onConfirm = {
                    showLeaveConfirm = false
                    onRequestLeaveRoom()
                },
                onDismiss = { showLeaveConfirm = false }
            )
        }
    }
}

@Composable
private fun SpyRoleAckPanel(
    ackCount: Int,
    totalActive: Int,
    alreadyAcked: Boolean,
    hasPeekedOnce: Boolean,
    canAck: Boolean,
    compact: Boolean,
    onAck: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SpyNoirPalette.WalnutCard,
        border = BorderStroke(1.2.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.56f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "آمادگی بازیکنان برای گفت‌وگو",
                    style = spyTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        fontSize = if (compact) 12.5.sp else 14.sp,
                        lineHeight = if (compact) 16.sp else 18.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = SpyNoirPalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val progressText = spyBidiIsolate(
                    "${PersianDigits.format(ackCount)} از ${PersianDigits.format(totalActive)}"
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SpyNoirPalette.ObsidianPlaque,
                    border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = progressText,
                        style = spyTightTextStyle(
                            MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 11.sp else 12.sp,
                            lineHeight = 14.sp,
                            tabularNums = true
                        ),
                        fontWeight = FontWeight.Bold,
                        color = SpyNoirPalette.BrassBright,
                        modifier = Modifier
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("spy_role_ack_progress")
                    )
                }
            }

            BeveledGameButton(
                text = when {
                    alreadyAcked -> "تأیید شد • منتظر بقیه..."
                    hasPeekedOnce -> "نقشم را دیدم • شروع گفت‌وگو"
                    else -> "آماده‌ام • شروع گفت‌وگو"
                },
                onClick = onAck,
                enabled = !alreadyAcked && canAck,
                icon = Icons.Filled.CheckCircle,
                topColor = SpyNoirPalette.EmeraldAccent,
                bottomLipColor = Color(0xFF074732),
                contentColor = Color.White,
                cornerRadius = 14.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("spy_ack_role_button")
            )
        }
    }
}

/**
 * صفحه پرسش‌وپاسخ و گفت‌وگوی حضوری (`DISCUSSION`):
 * - افقی (`844×390dp`): میز عملیات دو-بخشی بدون اسکرول اجباری (پنل تایمر/عملیات + شبکه کاشی مکان‌ها).
 * - پرتره فشرده (`320×470dp`): فشرده‌سازی هوشمند HUD و تایمر تا تمام دکمه‌های اصلی بدون بریدگی دیده شوند.
 * - یادآوری محرمانه نقش در پوشش جداگانه (sibling scrim) نمایش داده می‌شود تا مکان مخفی فقط برای شهروندان باز شود.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpyDiscussionScreen(
    snapshot: LiveSessionUiSnapshot,
    spyState: SpyMatchState,
    onStartAccusationVote: (PlayerId) -> Unit,
    onSubmitVoluntarySpyGuess: (String) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
    onSheriffShoot: (PlayerId) -> Unit = {}
) {
    val round = spyState.currentRound ?: return
    val roleCard = snapshot.localSpyRoleCard
    val variantMode = spyState.config.resolvedVariantMode
    val isLocalTrueSpy = roleCard?.secretRole == SpySecretRole.SPY && !variantMode.usesSimilarWordCatalog
    val isLocalSheriff = roleCard?.secretRole == SpySecretRole.SHERIFF &&
        variantMode == SpyVariantMode.BLACK_SPY &&
        spyState.config.enableSheriff &&
        !round.sheriffShotUsed
    val remainingActiveIds = round.remainingActivePlayerIds(spyState.activePlayerIds)
    val isLocalEliminated = snapshot.localPlayerId !in remainingActiveIds

    var showPeekRole by remember(spyState.currentRoundIndex) { mutableStateOf(false) }
    var crossedOutLocationIds by rememberSaveable(spyState.matchId, spyState.currentRoundIndex) {
        mutableStateOf(setOf<String>())
    }
    var showAccuseDialog by remember { mutableStateOf(false) }
    var showSheriffDialog by remember { mutableStateOf(false) }
    var showVoluntaryGuessDialog by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    val haptics = rememberTabletopHaptics()

    BackHandler {
        if (showPeekRole) {
            showPeekRole = false
        } else {
            showLeaveConfirm = true
        }
    }

    val baseRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.SPY_DISCUSSION]
        ?: round.currentDiscussionRemainingMs(snapshot.currentMonotonicMs)
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "spy_disc:${spyState.matchId}:${round.roundIndex}:${round.discussionResumedAtLogicalMs}:${round.discussionRemainingMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = spyState.phase == SpyRoundPhase.DISCUSSION && !round.awaitingReveal && round.discussionResumedAtLogicalMs != null
    ) ?: baseRemainingMs
    val totalSec = ((liveRemainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val isUrgent = totalSec <= 30

    val startingAskerName = spyState.participants[round.startingAskerPlayerId]?.displayName
        ?: round.startingAskerPlayerId.value

    val lastAccusedAt = round.lastAccusationAtByPlayer[snapshot.localPlayerId]
    val cooldownRemainingSec = if (lastAccusedAt != null) {
        val elapsed = (snapshot.currentMonotonicMs - lastAccusedAt).coerceAtLeast(0L)
        val remain = (spyState.config.accusationCooldownMs - elapsed).coerceAtLeast(0L)
        ((remain + 999L) / 1_000L).toInt()
    } else 0
    val canAccuseNow = cooldownRemainingSec == 0

    val mood = if (isUrgent) SpyNoirMood.ALERT else SpyNoirMood.BRIEFING

    SpyNoirTableShell(
        mood = mood,
        modifier = modifier.testTag("spy_discussion_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val compact = isLandscape || isCompactPortrait

            RadialBurstEffectOverlay(
                triggerKey = "spy_discuss_${spyState.currentRoundIndex}_${round.eliminatedHistory.size}",
                colors = listOf(
                    SpyNoirPalette.BrassBright,
                    SpyNoirPalette.EmeraldBright,
                    SpyNoirPalette.CrimsonBright
                )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 1040.dp else 700.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                SpyCompactHudBar(
                    phase = SpyRoundPhase.DISCUSSION,
                    mood = mood,
                    roundIndex = spyState.currentRoundIndex,
                    totalRounds = spyState.config.totalRounds,
                    titleFa = "گفت‌وگو و بازجویی",
                    compact = compact,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onRequestLeaveRoom = { showLeaveConfirm = true },
                    trailingExtra = {
                        CompactGamePhaseTimerPill(
                            remainingMs = liveRemainingMs,
                            urgentThresholdSec = 30,
                            warningThresholdSec = 60,
                            unitSuffix = "ث",
                            testTag = "spy_discussion_timer_pill"
                        )
                    }
                )

                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = snapshot.localPlayerId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote,
                    syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                    syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                )

                if (isLandscape) {
                    // میز عملیات دو-بخشی در افقی (Zero-Scroll Operations Desk)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (round.eliminatedHistory.isNotEmpty() || isLocalEliminated) {
                                SpyEliminatedPlayersBanner(
                                    spyState = spyState,
                                    eliminatedHistory = round.eliminatedHistory,
                                    localPlayerId = snapshot.localPlayerId
                                )
                            }

                            SpyDiscussionTimerAndAskerCard(
                                liveRemainingMs = liveRemainingMs,
                                totalSec = totalSec,
                                roundDurationSec = spyState.config.roundDurationSeconds,
                                startingAskerName = startingAskerName,
                                isUrgent = isUrgent,
                                compact = true
                            )

                            SpyDiscussionActionsColumn(
                                showPeekRole = showPeekRole,
                                isLocalEliminated = isLocalEliminated,
                                canAccuseNow = canAccuseNow,
                                cooldownRemainingSec = cooldownRemainingSec,
                                isLocalSheriff = isLocalSheriff,
                                isLocalTrueSpy = isLocalTrueSpy,
                                compact = true,
                                onTogglePeek = {
                                    haptics.lightTap()
                                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                    showPeekRole = !showPeekRole
                                },
                                onOpenAccuse = {
                                    haptics.accentPulse()
                                    showAccuseDialog = true
                                },
                                onOpenSheriff = {
                                    haptics.accentPulse()
                                    showSheriffDialog = true
                                },
                                onOpenVoluntaryGuess = {
                                    haptics.lightTap()
                                    showVoluntaryGuessDialog = true
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                        ) {
                            if (variantMode.usesSimilarWordCatalog) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    SpyWordModeGuidanceCard(
                                        variantMode = variantMode,
                                        hasInformant = spyState.config.enableInformant,
                                        hasUndercover = spyState.config.enableUndercoverInMrWhite
                                    )
                                }
                            } else {
                                SpyLocationsReferenceDesk(
                                    locations = spyState.enabledLocations,
                                    crossedOutLocationIds = crossedOutLocationIds,
                                    compact = true,
                                    useGrid = true,
                                    onToggleLocation = { locId ->
                                        haptics.lightTap()
                                        crossedOutLocationIds = if (locId in crossedOutLocationIds) {
                                            crossedOutLocationIds - locId
                                        } else {
                                            crossedOutLocationIds + locId
                                        }
                                    },
                                    onClearCrossed = { crossedOutLocationIds = emptySet() },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                } else {
                    // پرتره و پرتره فشرده (320×470dp)
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("spy_discussion_list"),
                        contentPadding = PaddingValues(bottom = if (compact) 8.dp else 16.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 12.dp)
                    ) {
                        if (round.eliminatedHistory.isNotEmpty() || isLocalEliminated) {
                            item(key = "eliminated_banner") {
                                SpyEliminatedPlayersBanner(
                                    spyState = spyState,
                                    eliminatedHistory = round.eliminatedHistory,
                                    localPlayerId = snapshot.localPlayerId
                                )
                            }
                        }

                        item(key = "timer_card") {
                            SpyDiscussionTimerAndAskerCard(
                                liveRemainingMs = liveRemainingMs,
                                totalSec = totalSec,
                                roundDurationSec = spyState.config.roundDurationSeconds,
                                startingAskerName = startingAskerName,
                                isUrgent = isUrgent,
                                compact = compact
                            )
                        }

                        item(key = "actions_card") {
                            SpyDiscussionActionsColumn(
                                showPeekRole = showPeekRole,
                                isLocalEliminated = isLocalEliminated,
                                canAccuseNow = canAccuseNow,
                                cooldownRemainingSec = cooldownRemainingSec,
                                isLocalSheriff = isLocalSheriff,
                                isLocalTrueSpy = isLocalTrueSpy,
                                compact = compact,
                                onTogglePeek = {
                                    haptics.lightTap()
                                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                    showPeekRole = !showPeekRole
                                },
                                onOpenAccuse = {
                                    haptics.accentPulse()
                                    showAccuseDialog = true
                                },
                                onOpenSheriff = {
                                    haptics.accentPulse()
                                    showSheriffDialog = true
                                },
                                onOpenVoluntaryGuess = {
                                    haptics.lightTap()
                                    showVoluntaryGuessDialog = true
                                }
                            )
                        }

                        if (variantMode.usesSimilarWordCatalog) {
                            item(key = "word_mode_rules") {
                                SpyWordModeGuidanceCard(
                                    variantMode = variantMode,
                                    hasInformant = spyState.config.enableInformant,
                                    hasUndercover = spyState.config.enableUndercoverInMrWhite
                                )
                            }
                        } else {
                            item(key = "locations_reference_card") {
                                SpyLocationsReferenceDesk(
                                    locations = spyState.enabledLocations,
                                    crossedOutLocationIds = crossedOutLocationIds,
                                    compact = compact,
                                    useGrid = false,
                                    onToggleLocation = { locId ->
                                        haptics.lightTap()
                                        crossedOutLocationIds = if (locId in crossedOutLocationIds) {
                                            crossedOutLocationIds - locId
                                        } else {
                                            crossedOutLocationIds + locId
                                        }
                                    },
                                    onClearCrossed = { crossedOutLocationIds = emptySet() }
                                )
                            }
                        }
                    }
                }
            }
        }

        // یادآوری محرمانه نقش در پوشش جداگانه (بدون جابه‌جایی میز عملیات)
        if (showPeekRole) {
            SpyDossierModalOverlay(
                onDismiss = { showPeekRole = false },
                maxWidth = 420.dp
            ) {
                SpyPrivateCardSurface(
                    roleCard = roleCard,
                    isRevealed = true,
                    compact = true,
                    onToggleReveal = {
                        haptics.lightTap()
                        showPeekRole = false
                    },
                    toggleButtonTestTag = "spy_discussion_hide_peek_button"
                )
            }
        }

        if (showAccuseDialog) {
            val suspectCandidates = spyState.participants.values
                .filter { it.playerId in remainingActiveIds && it.playerId != snapshot.localPlayerId }
                .sortedBy { it.joinOrder }
            AlertDialog(
                onDismissRequest = { showAccuseDialog = false },
                containerColor = SpyNoirPalette.WalnutCard,
                titleContentColor = SpyNoirPalette.IvoryCream,
                textContentColor = SpyNoirPalette.TextMutedWarm,
                modifier = Modifier.testTag("spy_accuse_picker_dialog"),
                title = {
                    Text(
                        text = "چه کسی را متهم می‌کنید؟",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "با انتخاب مظنون، زمان‌سنج متوقف و رأی‌گیری آغاز می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SpyNoirPalette.TextMutedWarm
                        )
                        suspectCandidates.forEach { candidate ->
                            SpySuspectDossierCard(
                                displayName = candidate.displayName,
                                subtitle = null,
                                trailingBadge = "اتهام",
                                enabled = true,
                                compact = true,
                                testTag = "spy_accuse_candidate_${candidate.playerId.value}",
                                onClick = {
                                    haptics.accentPulse()
                                    showAccuseDialog = false
                                    onStartAccusationVote(candidate.playerId)
                                }
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(
                        onClick = { showAccuseDialog = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("انصراف", color = SpyNoirPalette.BrassBright)
                    }
                }
            )
        }

        if (showSheriffDialog) {
            val shootCandidates = spyState.participants.values
                .filter { it.playerId in remainingActiveIds && it.playerId != snapshot.localPlayerId }
                .sortedBy { it.joinOrder }
            SpySheriffShootPickerDialog(
                candidates = shootCandidates,
                onConfirmShoot = { targetId ->
                    haptics.accentPulse()
                    showSheriffDialog = false
                    onSheriffShoot(targetId)
                },
                onDismiss = { showSheriffDialog = false }
            )
        }

        if (showVoluntaryGuessDialog) {
            SpyLocationPickerDialog(
                title = "حدس داوطلبانه مکان مخفی",
                subtitle = "حدس درست = برد فوری جاسوس‌ها! حدس اشتباه = پیروزی شهروندان.",
                locations = spyState.enabledLocations,
                onSelectLocation = { locId ->
                    haptics.accentPulse()
                    showVoluntaryGuessDialog = false
                    onSubmitVoluntarySpyGuess(locId)
                },
                onDismiss = { showVoluntaryGuessDialog = false }
            )
        }

        if (showLeaveConfirm) {
            SpyLeaveMatchConfirmDialog(
                onConfirm = {
                    showLeaveConfirm = false
                    onRequestLeaveRoom()
                },
                onDismiss = { showLeaveConfirm = false }
            )
        }
    }
}

@Composable
private fun SpyDiscussionTimerAndAskerCard(
    liveRemainingMs: Long,
    totalSec: Int,
    roundDurationSec: Int,
    startingAskerName: String,
    isUrgent: Boolean,
    compact: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isUrgent) Color(0xEC38111A) else SpyNoirPalette.WalnutCard,
        border = BorderStroke(
            width = if (isUrgent) 1.5.dp else 1.2.dp,
            color = if (isUrgent) SpyNoirPalette.CrimsonBright.copy(alpha = 0.78f) else SpyNoirPalette.BrassMid.copy(alpha = 0.56f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 8.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpyTimerPlaque(
                    remainingMs = liveRemainingMs,
                    urgentThresholdSec = 30,
                    compact = compact,
                    testTag = "spy_discussion_timer"
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SpyNoirPalette.ObsidianPlaque,
                    border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 5.dp else 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = null,
                            tint = SpyNoirPalette.BrassBright,
                            modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                        )
                        Text(
                            text = "شروع‌کننده: $startingAskerName",
                            style = spyTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                fontSize = if (compact) 11.sp else 12.sp,
                                lineHeight = 15.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = SpyNoirPalette.IvoryCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("spy_starting_asker_label")
                        )
                    }
                }
            }

            val spyTotalSec = roundDurationSec.coerceAtLeast(1)
            PulsingUrgentTimerBar(
                remainingSeconds = totalSec,
                totalSeconds = maxOf(spyTotalSec, totalSec),
                barHeight = if (compact) 6.dp else 8.dp
            )
        }
    }
}

@Composable
private fun SpyDiscussionActionsColumn(
    showPeekRole: Boolean,
    isLocalEliminated: Boolean,
    canAccuseNow: Boolean,
    cooldownRemainingSec: Int,
    isLocalSheriff: Boolean,
    isLocalTrueSpy: Boolean,
    compact: Boolean,
    onTogglePeek: () -> Unit,
    onOpenAccuse: () -> Unit,
    onOpenSheriff: () -> Unit,
    onOpenVoluntaryGuess: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onTogglePeek,
                border = BorderStroke(1.2.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = SpyNoirPalette.ObsidianDossier,
                    contentColor = SpyNoirPalette.IvoryCream
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(0.46f)
                    .heightIn(min = 48.dp)
                    .testTag("spy_discussion_peek_role_button")
            ) {
                Icon(
                    imageVector = if (showPeekRole) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = null,
                    tint = SpyNoirPalette.BrassBright,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (showPeekRole) "پنهان نقش" else "مشاهده نقش",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = spyTightTextStyle(
                        MaterialTheme.typography.labelLarge,
                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                        lineHeight = 15.sp
                    )
                )
            }

            BeveledGameButton(
                text = when {
                    isLocalEliminated -> "حذف‌شده"
                    canAccuseNow -> "شروع اتهام"
                    else -> "صبر ${spyBidiIsolate("${PersianDigits.format(cooldownRemainingSec)}ث")}"
                },
                onClick = onOpenAccuse,
                enabled = canAccuseNow && !isLocalEliminated,
                icon = Icons.Filled.HowToVote,
                topColor = Color(0xFFD62848),
                bottomLipColor = Color(0xFF88132B),
                contentColor = Color.White,
                cornerRadius = 14.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .weight(0.54f)
                    .heightIn(min = 48.dp)
                    .testTag("spy_start_accusation_button")
            )
        }

        if (isLocalSheriff && !isLocalEliminated) {
            BeveledGameButton(
                text = "شلیک کلانتر (یک‌بار در راند)",
                onClick = onOpenSheriff,
                icon = Icons.Filled.Gavel,
                topColor = SpyNoirPalette.CrimsonAccent,
                bottomLipColor = Color(0xFF6B101E),
                contentColor = Color.White,
                cornerRadius = 14.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("spy_sheriff_shoot_button")
            )
        }

        if (isLocalTrueSpy && !isLocalEliminated) {
            FilledTonalButton(
                onClick = onOpenVoluntaryGuess,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF4F2E12),
                    contentColor = SpyNoirPalette.BrassBright
                ),
                border = BorderStroke(1.2.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("spy_voluntary_guess_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "حدس مکان مخفی (ویژه جاسوس)",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpyLocationsReferenceDesk(
    locations: List<SpyLocation>,
    crossedOutLocationIds: Set<String>,
    compact: Boolean,
    useGrid: Boolean,
    onToggleLocation: (String) -> Unit,
    onClearCrossed: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SpyNoirPalette.ObsidianDossier,
        border = BorderStroke(1.2.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.48f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (useGrid) Modifier.fillMaxHeight() else Modifier)
                .padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "دفترچه مکان‌های احتمالی",
                    style = spyTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        fontSize = if (compact) 12.5.sp else 14.sp,
                        lineHeight = 17.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = SpyNoirPalette.BrassBright
                )
                if (crossedOutLocationIds.isNotEmpty()) {
                    TextButton(
                        onClick = onClearCrossed,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "پاک کردن",
                            color = SpyNoirPalette.EmeraldBright,
                            style = spyTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                lineHeight = 13.sp
                            )
                        )
                    }
                }
            }
            if (!compact) {
                Text(
                    text = "برای یادداشت شخصی، روی هر مکان بزنید تا خط بخورد.",
                    style = spyTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    ),
                    color = SpyNoirPalette.TextMutedWarm
                )
            }

            if (useGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items = locations, key = { it.id }) { loc ->
                        val isCrossed = loc.id in crossedOutLocationIds
                        SpyLocationTile(
                            location = loc,
                            isCrossed = isCrossed,
                            compact = true,
                            testTag = "spy_location_chip_${loc.id}",
                            onClick = { onToggleLocation(loc.id) }
                        )
                    }
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    locations.forEach { loc ->
                        val isCrossed = loc.id in crossedOutLocationIds
                        SpyLocationTile(
                            location = loc,
                            isCrossed = isCrossed,
                            compact = compact,
                            testTag = "spy_location_chip_${loc.id}",
                            onClick = { onToggleLocation(loc.id) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * صفحات رأی‌گیری میان‌راند (`VOTING`)، رأی‌گیری نهایی (`FINAL_VOTING`) و حدس شانس آخر جاسوس/مستر وایت (`SPY_GUESS`).
 */
@Composable
fun SpyVotingAndGuessScreen(
    snapshot: LiveSessionUiSnapshot,
    spyState: SpyMatchState,
    onCastVote: (PlayerId?) -> Unit,
    onSubmitLastChanceGuess: (String) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
    onSubmitMrWhiteWordGuess: (String) -> Unit = {}
) {
    val round = spyState.currentRound ?: return
    val remainingActiveIds = round.remainingActivePlayerIds(spyState.activePlayerIds)
    val isLocalEliminated = snapshot.localPlayerId !in remainingActiveIds
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var searchQuery by remember(spyState.currentRoundIndex, spyState.phase) { mutableStateOf("") }
    val haptics = rememberTabletopHaptics()

    BackHandler { showLeaveConfirm = true }

    val screenTitle = when (spyState.phase) {
        SpyRoundPhase.VOTING -> "رأی‌گیری اتهام"
        SpyRoundPhase.FINAL_VOTING -> "رأی‌گیری نهایی"
        SpyRoundPhase.SPY_GUESS -> if (round.pendingMrWhiteGuessMode) "حدس مستر وایت" else "شانس آخر جاسوس"
        else -> "جاسوس"
    }

    val screenTestTag = when (spyState.phase) {
        SpyRoundPhase.VOTING -> "spy_voting_screen"
        SpyRoundPhase.FINAL_VOTING -> "spy_final_voting_screen"
        SpyRoundPhase.SPY_GUESS -> "spy_guess_screen"
        else -> "spy_voting_screen"
    }

    SpyNoirTableShell(
        mood = SpyNoirMood.ALERT,
        modifier = modifier.testTag(screenTestTag)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val compact = isLandscape || isCompactPortrait

            RadialBurstEffectOverlay(
                triggerKey = "spy_vote_${spyState.currentRoundIndex}_${spyState.phase}_${round.voteSeqCounter}_${round.activeVote?.votesByVoter?.size ?: 0}",
                colors = listOf(
                    SpyNoirPalette.CrimsonBright,
                    SpyNoirPalette.BrassBright,
                    SpyNoirPalette.EmeraldBright
                )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 980.dp else 680.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                SpyCompactHudBar(
                    phase = spyState.phase,
                    mood = SpyNoirMood.ALERT,
                    roundIndex = spyState.currentRoundIndex,
                    totalRounds = spyState.config.totalRounds,
                    titleFa = screenTitle,
                    compact = compact,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onRequestLeaveRoom = { showLeaveConfirm = true }
                )

                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = snapshot.localPlayerId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote,
                    syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                    syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                )

                when (spyState.phase) {
                    SpyRoundPhase.VOTING -> {
                        val vote = round.activeVote
                        val accusedId = vote?.accusedPlayerId
                        val accusedName = accusedId?.let { spyState.participants[it]?.displayName ?: it.value } ?: "—"
                        val accuserName = vote?.accuserPlayerId?.let { spyState.participants[it]?.displayName ?: it.value } ?: "—"
                        val myVoteRecorded = vote != null && snapshot.localPlayerId in vote.votesByVoter
                        val isAccusedLocal = accusedId == snapshot.localPlayerId
                        val yesCount = if (vote != null && accusedId != null) vote.countVotesFor(accusedId) else 0
                        val noCount = vote?.countRejections() ?: 0
                        val voteRemainingMs = vote?.expiresAtLogicalMs?.let { exp ->
                            (exp - snapshot.currentMonotonicMs).coerceAtLeast(0L)
                        }
                        val liveVoteRemainingMs = rememberSyncedCountdownRemainingMs(
                            phaseInstanceKey = "spy_vote_timer:${spyState.matchId}:${round.roundIndex}:${vote?.voteSeq}",
                            baseRemainingMs = voteRemainingMs,
                            isActive = vote != null && voteRemainingMs != null
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                shape = RoundedCornerShape(18.dp),
                                color = SpyNoirPalette.WalnutCard,
                                border = BorderStroke(1.5.dp, SpyNoirPalette.CrimsonBright.copy(alpha = 0.68f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(if (compact) 14.dp else 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
                                ) {
                                    SpyTopSecretStamp(textFa = "اتهام رسمی", compact = compact)
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_noir_vote_gavel),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(if (compact) 38.dp else 46.dp),
                                    )
                                    Text(
                                        text = "$accuserName بازیکن «$accusedName» را متهم کرد!",
                                        style = spyTightTextStyle(
                                            MaterialTheme.typography.titleMedium,
                                            fontSize = if (compact) 14.sp else 17.sp,
                                            lineHeight = if (compact) 19.sp else 23.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = SpyNoirPalette.IvoryCream,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "آیا «$accusedName» جاسوس است؟ اکثریت آرای سایر بازیکنان ملاک است.",
                                        style = spyTightTextStyle(
                                            MaterialTheme.typography.bodySmall,
                                            fontSize = if (compact) 11.5.sp else 13.sp,
                                            lineHeight = 17.sp
                                        ),
                                        color = SpyNoirPalette.TextMutedWarm,
                                        textAlign = TextAlign.Center
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val yesStr = spyBidiIsolate(PersianDigits.format(yesCount))
                                        val noStr = spyBidiIsolate(PersianDigits.format(noCount))
                                        Text(
                                            text = "موافق: $yesStr • مخالف: $noStr",
                                            style = spyTightTextStyle(
                                                MaterialTheme.typography.titleSmall,
                                                fontSize = if (compact) 12.5.sp else 14.sp,
                                                lineHeight = 17.sp,
                                                tabularNums = true
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = SpyNoirPalette.BrassBright,
                                            modifier = Modifier.testTag("spy_vote_tally")
                                        )
                                        if (liveVoteRemainingMs != null) {
                                            CompactGamePhaseTimerPill(
                                                remainingMs = liveVoteRemainingMs,
                                                urgentThresholdSec = 5,
                                                warningThresholdSec = 12,
                                                unitSuffix = "ث",
                                                testTag = "spy_vote_timer_pill"
                                            )
                                        }
                                    }

                                    if (isAccusedLocal || isLocalEliminated) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = SpyNoirPalette.ObsidianPlaque,
                                            border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.4f))
                                        ) {
                                            Text(
                                                text = if (isAccusedLocal) {
                                                    "شما متهم این رأی‌گیری هستید و در انتظار نتیجه سایر بازیکنان می‌مانید."
                                                } else {
                                                    "شما قبلاً حذف شده‌اید و در این رأی‌گیری شرکت نمی‌کنید."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SpyNoirPalette.TextMutedWarm,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            BeveledGameButton(
                                                text = "بله، جاسوس است",
                                                onClick = {
                                                    if (accusedId != null) {
                                                        haptics.accentPulse()
                                                        onCastVote(accusedId)
                                                    }
                                                },
                                                enabled = !myVoteRecorded && accusedId != null,
                                                topColor = SpyNoirPalette.CrimsonAccent,
                                                bottomLipColor = Color(0xFF6B101E),
                                                contentColor = Color.White,
                                                cornerRadius = 14.dp,
                                                lipDepth = 4.dp,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("spy_vote_confirm_accused")
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    haptics.lightTap()
                                                    onCastVote(null)
                                                },
                                                enabled = !myVoteRecorded,
                                                border = BorderStroke(1.2.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.65f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = SpyNoirPalette.ObsidianDossier,
                                                    contentColor = SpyNoirPalette.IvoryCream
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("spy_vote_reject_accusation")
                                            ) {
                                                Text(
                                                    text = "خیر، ادامه بازی",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (myVoteRecorded) {
                                            Text(
                                                text = "رأی شما ثبت شد. در انتظار سایر بازیکنان...",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SpyNoirPalette.EmeraldBright
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SpyRoundPhase.FINAL_VOTING -> {
                        val vote = round.activeVote
                        val myVoteRecorded = vote != null && snapshot.localPlayerId in vote.votesByVoter
                        val candidates = spyState.participants.values
                            .filter { it.playerId in remainingActiveIds && it.playerId != snapshot.localPlayerId }
                            .sortedBy { it.joinOrder }
                        val castCount = vote?.votesByVoter?.size ?: 0
                        val progressStr = spyBidiIsolate(
                            "${PersianDigits.format(castCount)}/${PersianDigits.format(remainingActiveIds.size)}"
                        )

                        val headerContent: @Composable () -> Unit = {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = SpyNoirPalette.WalnutCard,
                                border = BorderStroke(1.4.dp, SpyNoirPalette.CrimsonBright.copy(alpha = 0.65f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(if (compact) 12.dp else 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "زمان گفت‌وگو به پایان رسید!",
                                        style = spyTightTextStyle(
                                            MaterialTheme.typography.titleMedium,
                                            fontSize = if (compact) 14.sp else 17.sp,
                                            lineHeight = 20.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = SpyNoirPalette.IvoryCream
                                    )
                                    Text(
                                        text = "به مشکوک‌ترین بازیکن رأی دهید. در صورت تساوی، جاسوس‌ها پیروز می‌شوند.",
                                        style = spyTightTextStyle(
                                            MaterialTheme.typography.bodySmall,
                                            fontSize = if (compact) 11.sp else 12.5.sp,
                                            lineHeight = 16.sp
                                        ),
                                        color = SpyNoirPalette.TextMutedWarm
                                    )
                                    Text(
                                        text = "آرای ثبت‌شده: $progressStr",
                                        style = spyTightTextStyle(
                                            MaterialTheme.typography.labelLarge,
                                            fontSize = 12.sp,
                                            lineHeight = 15.sp,
                                            tabularNums = true
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = SpyNoirPalette.BrassBright
                                    )
                                }
                            }
                        }

                        if (isLandscape) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(0.38f)) { headerContent() }
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    items(items = candidates, key = { it.playerId.value }) { candidate ->
                                        val votesForCandidate = vote?.countVotesFor(candidate.playerId) ?: 0
                                        SpySuspectDossierCard(
                                            displayName = candidate.displayName,
                                            subtitle = null,
                                            trailingBadge = "${spyBidiIsolate(PersianDigits.format(votesForCandidate))} رأی",
                                            enabled = !myVoteRecorded && !isLocalEliminated,
                                            compact = true,
                                            testTag = "spy_final_vote_target_${candidate.playerId.value}",
                                            onClick = {
                                                haptics.accentPulse()
                                                onCastVote(candidate.playerId)
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "final_vote_header") { headerContent() }
                                items(items = candidates, key = { it.playerId.value }) { candidate ->
                                    val votesForCandidate = vote?.countVotesFor(candidate.playerId) ?: 0
                                    SpySuspectDossierCard(
                                        displayName = candidate.displayName,
                                        subtitle = null,
                                        trailingBadge = "${spyBidiIsolate(PersianDigits.format(votesForCandidate))} رأی",
                                        enabled = !myVoteRecorded && !isLocalEliminated,
                                        compact = compact,
                                        testTag = "spy_final_vote_target_${candidate.playerId.value}",
                                        onClick = {
                                            haptics.accentPulse()
                                            onCastVote(candidate.playerId)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    SpyRoundPhase.SPY_GUESS -> {
                        val caughtSpyId = round.caughtSpyPlayerId
                        val caughtSpyName = caughtSpyId?.let { spyState.participants[it]?.displayName ?: it.value } ?: "—"
                        val isLocalCaughtSpy = caughtSpyId == snapshot.localPlayerId

                        if (round.pendingMrWhiteGuessMode) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                if (isLocalCaughtSpy) {
                                    MrWhiteWordGuessCard(
                                        onSubmitWordGuess = onSubmitMrWhiteWordGuess
                                    )
                                } else {
                                    SpyWaitingGuessCard(
                                        titleFa = "مستر وایت ($caughtSpyName) شناسایی شد!",
                                        subtitleFa = "در حال انتظار برای حدس متنی کلمه شهروندان توسط $caughtSpyName...",
                                        testTag = "spy_waiting_mr_white_guess_card"
                                    )
                                }
                            }
                        } else if (isLocalCaughtSpy) {
                            val filteredLocations = spyState.enabledLocations.filter { loc ->
                                searchQuery.isBlank() || loc.nameFa.contains(searchQuery.trim(), ignoreCase = true)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = SpyNoirPalette.WalnutCard,
                                    border = BorderStroke(1.4.dp, SpyNoirPalette.CrimsonBright.copy(alpha = 0.72f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(if (compact) 10.dp else 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "شناسایی شدید — فرصت آخر برای حدس مکان!",
                                            style = spyTightTextStyle(
                                                MaterialTheme.typography.titleSmall,
                                                fontSize = if (compact) 13.sp else 15.sp,
                                                lineHeight = 18.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = SpyNoirPalette.BrassBright
                                        )
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            label = { Text("جست‌وجوی مکان...") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Search,
                                                    contentDescription = null,
                                                    tint = SpyNoirPalette.BrassBright
                                                )
                                            },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = SpyNoirPalette.BrassBright,
                                                unfocusedBorderColor = SpyNoirPalette.BrassMid.copy(alpha = 0.5f),
                                                focusedTextColor = SpyNoirPalette.IvoryCream,
                                                unfocusedTextColor = SpyNoirPalette.IvoryCream,
                                                focusedLabelColor = SpyNoirPalette.BrassBright,
                                                unfocusedLabelColor = SpyNoirPalette.TextMutedWarm
                                            ),
                                            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("spy_last_chance_search_input")
                                        )
                                    }
                                }

                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = if (isLandscape) 132.dp else 142.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    items(items = filteredLocations, key = { it.id }) { loc ->
                                        SpyLocationTile(
                                            location = loc,
                                            isCrossed = false,
                                            compact = compact,
                                            showCategory = true,
                                            testTag = "spy_last_chance_location_${loc.id}",
                                            onClick = {
                                                haptics.accentPulse()
                                                onSubmitLastChanceGuess(loc.id)
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                SpyWaitingGuessCard(
                                    titleFa = "جاسوس ($caughtSpyName) شناسایی شد!",
                                    subtitleFa = "در حال انتظار برای حدس شانس آخر مکان توسط $caughtSpyName...",
                                    testTag = "spy_waiting_last_chance_card"
                                )
                            }
                        }
                    }

                    else -> Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (showLeaveConfirm) {
            SpyLeaveMatchConfirmDialog(
                onConfirm = {
                    showLeaveConfirm = false
                    onRequestLeaveRoom()
                },
                onDismiss = { showLeaveConfirm = false }
            )
        }
    }
}

@Composable
private fun SpyWaitingGuessCard(
    titleFa: String,
    subtitleFa: String,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = SpyNoirPalette.WalnutCard,
        border = BorderStroke(1.4.dp, spyBrassBorderBrush())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = SpyNoirPalette.BrassBright,
                trackColor = SpyNoirPalette.ObsidianPlaque
            )
            Text(
                text = titleFa,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SpyNoirPalette.IvoryCream,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitleFa,
                style = MaterialTheme.typography.bodyMedium,
                color = SpyNoirPalette.TextMutedWarm,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * صفحه افشای رسمی پایان راند و جدول رتبه‌بندی مسابقه (`ROUND_REVEAL` و `MATCH_FINISHED`):
 * - کارت چوب گردو و برنج دوبل با افشای مکان واقعی و جاسوس(ها)
 * - دکمه‌های کنارهم «دست دوباره» (یا ادامه راند بعدی) و «خروج» بلافاصله و بدون اسکرول در افقی (`844×390dp`) و پرتره فشرده (`320×470dp`) دیده می‌شوند.
 */
@Composable
fun SpyRoundRevealAndResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    spyState: SpyMatchState,
    onNextRound: () -> Unit,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveConfirm by remember { mutableStateOf(false) }
    val haptics = rememberTabletopHaptics()
    BackHandler { showLeaveConfirm = true }

    val outcome = spyState.currentRound?.revealedOutcome ?: spyState.completedRounds.lastOrNull()
    val isMatchFinished = spyState.phase == SpyRoundPhase.MATCH_FINISHED

    LaunchedEffect(spyState.currentRoundIndex, spyState.phase) {
        haptics.accentPulse()
    }

    SpyNoirTableShell(
        mood = SpyNoirMood.VICTORY,
        winnerSide = outcome?.winnerSide,
        modifier = modifier.testTag(if (isMatchFinished) "spy_match_results_screen" else "spy_round_reveal_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val compact = isLandscape || isCompactPortrait

            if (outcome != null) {
                RadialBurstEffectOverlay(
                    triggerKey = "spy_reveal_${spyState.currentRoundIndex}_${outcome.winnerSide}",
                    colors = listOf(
                        SpyNoirPalette.BrassBright,
                        SpyNoirPalette.EmeraldBright,
                        SpyNoirPalette.CrimsonBright
                    )
                )
                SpyNoirTransitionBanner(
                    triggerKey = "spy_reveal_stamp_${spyState.currentRoundIndex}_${spyState.phase}",
                    drawableRes = R.drawable.ic_spy_classified_badge,
                    titleFa = if (outcome.winnerSide == SpyRoundWinnerSide.CITIZENS) {
                        "پرونده بسته شد • پیروزی شهروندان"
                    } else {
                        "پرونده افشا شد"
                    },
                    accent = if (outcome.winnerSide == SpyRoundWinnerSide.CITIZENS) {
                        SpyNoirPalette.EmeraldBright
                    } else {
                        SpyNoirPalette.CrimsonBright
                    },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 1020.dp else 680.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                SpyCompactHudBar(
                    phase = spyState.phase,
                    mood = SpyNoirMood.VICTORY,
                    roundIndex = spyState.currentRoundIndex,
                    totalRounds = spyState.config.totalRounds,
                    titleFa = if (isMatchFinished) "پایان مسابقه جاسوس" else "افشای نتیجه راند",
                    compact = compact,
                    onProposeEarlyTermination = null,
                    onRequestLeaveRoom = { showLeaveConfirm = true }
                )

                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = snapshot.localPlayerId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote,
                    syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                    syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                )

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (outcome != null) {
                                SpyDebriefOutcomeCard(
                                    spyState = spyState,
                                    outcome = outcome,
                                    compact = true,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            SpyResultsActionRow(
                                isMatchFinished = isMatchFinished,
                                compact = true,
                                onNextRound = {
                                    haptics.lightTap()
                                    onNextRound()
                                },
                                onPlayAgain = {
                                    haptics.accentPulse()
                                    onReturnToLobby()
                                },
                                onExit = { showLeaveConfirm = true }
                            )
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(0.50f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (outcome != null && (outcome.revealPayload.trueRoleByPlayerId.isNotEmpty() || outcome.revealPayload.variantMode != SpyVariantMode.SIMPLE_LOCATION)) {
                                item(key = "roles_breakdown") {
                                    SpyRevealRolesBreakdownCard(
                                        spyState = spyState,
                                        outcome = outcome
                                    )
                                }
                            }
                            item(key = "scoreboard_card") {
                                SpyStandingsCard(
                                    snapshot = snapshot,
                                    spyState = spyState,
                                    outcome = outcome,
                                    compact = true
                                )
                            }
                            if (outcome != null && outcome.finalVotesSnapshot.isNotEmpty()) {
                                item(key = "vote_breakdown") {
                                    SpyVoteBreakdownCard(spyState = spyState, outcome = outcome)
                                }
                            }
                        }
                    }
                } else {
                    // در پرتره و پرتره فشرده، کارت افشا و دکمه‌های دست دوباره/خروج بالای لیست ثابت می‌مانند تا بدون اسکرول در دسترس باشند
                    if (outcome != null) {
                        SpyDebriefOutcomeCard(
                            spyState = spyState,
                            outcome = outcome,
                            compact = compact
                        )
                    }

                    SpyResultsActionRow(
                        isMatchFinished = isMatchFinished,
                        compact = compact,
                        onNextRound = {
                            haptics.lightTap()
                            onNextRound()
                        },
                        onPlayAgain = {
                            haptics.accentPulse()
                            onReturnToLobby()
                        },
                        onExit = { showLeaveConfirm = true }
                    )

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
                    ) {
                        if (isMatchFinished && spyState.terminationReason != null &&
                            spyState.terminationReason != SpyMatchTerminationReason.ALL_ROUNDS_COMPLETED
                        ) {
                            item(key = "termination_note") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = SpyNoirPalette.ObsidianPlaque,
                                    border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = when (spyState.terminationReason) {
                                            SpyMatchTerminationReason.INSUFFICIENT_ACTIVE_PLAYERS ->
                                                "مسابقه به دلیل کاهش بازیکنان فعال به کمتر از ۳ نفر پایان یافت."
                                            SpyMatchTerminationReason.EARLY_TERMINATION ->
                                                "مسابقه با رأی بازیکنان زودتر از موعد پایان یافت."
                                            SpyMatchTerminationReason.ALL_ROUNDS_COMPLETED -> ""
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SpyNoirPalette.TextMutedWarm,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        if (outcome != null && (outcome.revealPayload.trueRoleByPlayerId.isNotEmpty() || outcome.revealPayload.variantMode != SpyVariantMode.SIMPLE_LOCATION)) {
                            item(key = "roles_breakdown") {
                                SpyRevealRolesBreakdownCard(
                                    spyState = spyState,
                                    outcome = outcome
                                )
                            }
                        }

                        item(key = "scoreboard_card") {
                            SpyStandingsCard(
                                snapshot = snapshot,
                                spyState = spyState,
                                outcome = outcome,
                                compact = compact
                            )
                        }

                        if (outcome != null && outcome.finalVotesSnapshot.isNotEmpty()) {
                            item(key = "vote_breakdown") {
                                SpyVoteBreakdownCard(spyState = spyState, outcome = outcome)
                            }
                        }
                    }
                }
            }
        }

        if (showLeaveConfirm) {
            SpyLeaveMatchConfirmDialog(
                onConfirm = {
                    showLeaveConfirm = false
                    onRequestLeaveRoom()
                },
                onDismiss = { showLeaveConfirm = false }
            )
        }
    }
}

@Composable
private fun SpyDebriefOutcomeCard(
    spyState: SpyMatchState,
    outcome: SpyRoundRevealedOutcome,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val accentColor = when (outcome.winnerSide) {
        SpyRoundWinnerSide.CITIZENS -> SpyNoirPalette.EmeraldBright
        SpyRoundWinnerSide.SPIES -> SpyNoirPalette.CrimsonBright
        SpyRoundWinnerSide.NONE_CANCELLED -> SpyNoirPalette.BrassMid
    }
    val winnerTitleFa = when (outcome.winnerSide) {
        SpyRoundWinnerSide.CITIZENS -> "پیروزی شهروندان!"
        SpyRoundWinnerSide.SPIES -> "پیروزی جاسوس‌ها!"
        SpyRoundWinnerSide.NONE_CANCELLED -> "لغو بدون امتیاز راند"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SpyNoirPalette.WalnutCard,
        border = BorderStroke(1.6.dp, spyBrassBorderBrush())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 9.dp else 13.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("spy_reveal_winner_title")
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.7f)),
                    modifier = Modifier.size(if (compact) 30.dp else 36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (outcome.winnerSide == SpyRoundWinnerSide.SPIES) {
                                Icons.Filled.Shield
                            } else {
                                Icons.Filled.EmojiEvents
                            },
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(if (compact) 17.dp else 20.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = winnerTitleFa,
                        style = spyTightTextStyle(
                            MaterialTheme.typography.titleMedium,
                            fontSize = if (compact) 14.sp else 17.sp,
                            lineHeight = if (compact) 18.sp else 21.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                    Text(
                        text = resolutionReasonLabelFa(outcome.reason),
                        style = spyTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 10.5.sp else 12.sp,
                            lineHeight = if (compact) 13.5.sp else 16.sp
                        ),
                        color = SpyNoirPalette.TextMutedWarm,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (outcome.winnerSide != SpyRoundWinnerSide.NONE_CANCELLED) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = SpyNoirPalette.ObsidianPlaque,
                    border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.42f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (outcome.revealPayload.variantMode.usesSimilarWordCatalog) {
                            val citizenWord = outcome.revealPayload.citizenWordFa ?: outcome.revealPayload.locationNameFa
                            val spyWord = outcome.revealPayload.spyWordFa
                            Text(
                                text = if (spyWord != null) {
                                    "کلمه شهروندان: «$citizenWord» • مشابه: «$spyWord»"
                                } else {
                                    "کلمه شهروندان: «$citizenWord»"
                                },
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.titleSmall,
                                    fontSize = if (compact) 12.sp else 13.5.sp,
                                    lineHeight = 16.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = SpyNoirPalette.BrassBright,
                                modifier = Modifier.testTag("spy_reveal_true_location")
                            )
                        } else {
                            Text(
                                text = "مکان واقعی: ${outcome.revealPayload.locationNameFa} (${outcome.revealPayload.locationCategoryFa})",
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.titleSmall,
                                    fontSize = if (compact) 12.sp else 13.5.sp,
                                    lineHeight = 16.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = SpyNoirPalette.BrassBright,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("spy_reveal_true_location")
                            )
                        }

                        val spyNames = outcome.revealPayload.spyPlayerIds.joinToString("، ") { id ->
                            spyState.participants[id]?.displayName ?: id.value
                        }
                        Text(
                            text = if (outcome.revealPayload.variantMode == SpyVariantMode.MR_WHITE) {
                                "نفوذی / مستر وایت: $spyNames"
                            } else {
                                "جاسوس(ها): $spyNames"
                            },
                            style = spyTightTextStyle(
                                MaterialTheme.typography.labelLarge,
                                fontSize = if (compact) 11.5.sp else 12.5.sp,
                                lineHeight = 15.sp
                            ),
                            color = SpyNoirPalette.IvoryCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("spy_reveal_spy_names")
                        )

                        outcome.spyGuess?.let { guess ->
                            val guessedLocName = spyState.enabledLocations
                                .firstOrNull { it.id == guess.guessedLocationId }
                                ?.nameFa ?: guess.guessedLocationId
                            val guesserName = spyState.participants[guess.guesserPlayerId]?.displayName
                                ?: guess.guesserPlayerId.value
                            Text(
                                text = "حدس $guesserName: «$guessedLocName»",
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.5.sp
                                ),
                                color = SpyNoirPalette.TextMutedWarm
                            )
                        }

                        outcome.mrWhiteGuess?.let { mwGuess ->
                            val guesserName = spyState.participants[mwGuess.guesserPlayerId]?.displayName
                                ?: mwGuess.guesserPlayerId.value
                            Text(
                                text = "حدس متنی مستر وایت ($guesserName): «${mwGuess.guessedWordFa}»",
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.5.sp
                                ),
                                color = SpyNoirPalette.TextMutedWarm,
                                modifier = Modifier.testTag("spy_reveal_mr_white_guess")
                            )
                        }

                        outcome.sheriffShot?.let { shot ->
                            val shooterName = spyState.participants[shot.shooterPlayerId]?.displayName ?: shot.shooterPlayerId.value
                            val targetName = spyState.participants[shot.targetPlayerId]?.displayName ?: shot.targetPlayerId.value
                            Text(
                                text = "تیر کلانتر: $shooterName ← $targetName",
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.5.sp
                                ),
                                color = SpyNoirPalette.TextMutedWarm,
                                modifier = Modifier.testTag("spy_reveal_sheriff_shot")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpyResultsActionRow(
    isMatchFinished: Boolean,
    compact: Boolean,
    onNextRound: () -> Unit,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isMatchFinished) {
            BeveledGameButton(
                text = "دست دوباره",
                onClick = onPlayAgain,
                icon = Icons.Filled.Replay,
                topColor = SpyNoirPalette.EmeraldAccent,
                bottomLipColor = Color(0xFF074732),
                contentColor = Color.White,
                cornerRadius = 14.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("spy_return_to_lobby_button")
            )
        } else {
            BeveledGameButton(
                text = "راند بعدی",
                onClick = onNextRound,
                icon = Icons.Filled.Replay,
                topColor = SpyNoirPalette.EmeraldAccent,
                bottomLipColor = Color(0xFF074732),
                contentColor = Color.White,
                cornerRadius = 14.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("spy_next_round_button")
            )
        }

        OutlinedButton(
            onClick = onExit,
            border = BorderStroke(1.2.dp, SpyNoirPalette.CrimsonBright.copy(alpha = 0.72f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SpyNoirPalette.ObsidianDossier,
                contentColor = SpyNoirPalette.CrimsonBright
            ),
            contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 14.dp, vertical = 6.dp),
            modifier = Modifier
                .weight(0.45f)
                .heightIn(min = 48.dp)
                .testTag("spy_results_exit_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "خروج",
                maxLines = 1,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SpyStandingsCard(
    snapshot: LiveSessionUiSnapshot,
    spyState: SpyMatchState,
    outcome: SpyRoundRevealedOutcome?,
    compact: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_scoreboard_card"),
        shape = RoundedCornerShape(16.dp),
        color = SpyNoirPalette.ObsidianDossier,
        border = BorderStroke(1.2.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.52f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = SpyNoirPalette.BrassBright,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "جدول امتیازات مسابقه",
                    style = spyTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        fontSize = if (compact) 12.5.sp else 14.sp,
                        lineHeight = 17.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = SpyNoirPalette.BrassBright
                )
            }

            spyState.standings.forEach { standing ->
                val roundDelta = outcome?.roundScoreDeltas?.get(standing.playerId) ?: 0
                val isYou = standing.playerId == snapshot.localPlayerId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spy_standing_row_${standing.playerId.value}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isYou) Color(0xFF163D33) else SpyNoirPalette.ObsidianPlaque,
                    border = BorderStroke(
                        width = if (isYou) 1.2.dp else 0.8.dp,
                        color = if (isYou) SpyNoirPalette.EmeraldBright.copy(alpha = 0.65f) else SpyNoirPalette.BrassMid.copy(alpha = 0.28f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = if (compact) 7.dp else 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (standing.rank == 1) SpyNoirPalette.BrassMid else SpyNoirPalette.WalnutCard,
                                border = BorderStroke(1.dp, SpyNoirPalette.BrassBright.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = spyBidiIsolate(PersianDigits.format(standing.rank)),
                                    style = spyTightTextStyle(
                                        MaterialTheme.typography.labelMedium,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        tabularNums = true
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (standing.rank == 1) SpyNoirPalette.WalnutDeep else SpyNoirPalette.BrassBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            val displayName = spyState.participants[standing.playerId]?.displayName
                                ?: standing.playerId.value
                            Text(
                                text = if (isYou) "$displayName (شما)" else displayName,
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.titleSmall,
                                    fontSize = if (compact) 12.sp else 13.5.sp,
                                    lineHeight = 16.sp
                                ),
                                fontWeight = if (isYou) FontWeight.Bold else FontWeight.Medium,
                                color = SpyNoirPalette.IvoryCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (roundDelta > 0) {
                                Text(
                                    text = spyBidiIsolate("+${PersianDigits.format(roundDelta)}"),
                                    style = spyTightTextStyle(
                                        MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        tabularNums = true
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = SpyNoirPalette.EmeraldBright
                                )
                            }
                            Text(
                                text = "${spyBidiIsolate(PersianDigits.format(standing.totalScore))} امتیاز",
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.labelLarge,
                                    fontSize = if (compact) 11.5.sp else 12.5.sp,
                                    lineHeight = 15.sp,
                                    tabularNums = true
                                ),
                                fontWeight = FontWeight.Bold,
                                color = SpyNoirPalette.BrassBright
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpyVoteBreakdownCard(
    spyState: SpyMatchState,
    outcome: SpyRoundRevealedOutcome
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SpyNoirPalette.ObsidianDossier,
        border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.38f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "تفکیک آرای راند",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SpyNoirPalette.BrassBright
            )
            outcome.finalVotesSnapshot.forEach { (voterId, targetId) ->
                val voterName = spyState.participants[voterId]?.displayName ?: voterId.value
                val targetLabel = if (targetId == null) {
                    "رد اتهام"
                } else {
                    spyState.participants[targetId]?.displayName ?: targetId.value
                }
                Text(
                    text = "• $voterName ← $targetLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = SpyNoirPalette.TextMutedWarm
                )
            }
        }
    }
}

@Composable
private fun SpyPrivateCardSurface(
    roleCard: SpyPrivateRoleCard?,
    isRevealed: Boolean,
    onToggleReveal: () -> Unit,
    toggleButtonTestTag: String,
    compact: Boolean = false
) {
    // ناوردای ضدافشا: در حالت جاسوس کور/مستر وایت، ظاهر شهروند و جاسوس کور کاملاً خنثی و یکسان است!
    val isAlertStyledCard = roleCard?.secretRole == SpySecretRole.SPY ||
        roleCard?.secretRole == SpySecretRole.MR_WHITE
    val isJokerStyledCard = roleCard?.secretRole == SpySecretRole.JOKER

    val containerColor = when {
        !isRevealed -> SpyNoirPalette.ObsidianDossier
        isAlertStyledCard -> Color(0xFF42111C)
        isJokerStyledCard -> Color(0xFF3E2B0D)
        else -> SpyNoirPalette.ParchmentLight
    }
    val contentColor = when {
        !isRevealed -> SpyNoirPalette.IvoryCream
        isAlertStyledCard -> Color(0xFFFFECEF)
        isJokerStyledCard -> SpyNoirPalette.IvoryCream
        else -> SpyNoirPalette.ParchmentInk
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val effectiveFlipMs = if (GamePacingConfig.instantForTests || !animationsEnabled) 0 else 600

    val animatedBorderColor by animateColorAsState(
        targetValue = when {
            !isRevealed -> SpyNoirPalette.CrimsonBright.copy(alpha = 0.65f)
            isAlertStyledCard -> SpyNoirPalette.CrimsonBright.copy(alpha = 0.85f)
            isJokerStyledCard -> SpyNoirPalette.BrassBright.copy(alpha = 0.85f)
            else -> SpyNoirPalette.BrassMid.copy(alpha = 0.9f)
        },
        animationSpec = tween(durationMillis = if (effectiveFlipMs == 0) 0 else 240),
        label = "spy_role_card_border"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_private_role_card"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
    ) {
        Card3DFlip(
            isFaceUp = isRevealed,
            flipDurationMs = effectiveFlipMs,
            modifier = Modifier.fillMaxWidth(),
            backContent = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SpyNoirPalette.ObsidianDossier,
                    border = BorderStroke(1.8.dp, SpyNoirPalette.CrimsonBright.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (compact) 16.dp else 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 11.dp)
                    ) {
                        SpyTopSecretStamp(textFa = "محرمانه • طبقه یک", compact = compact)
                        Image(
                            painter = painterResource(id = R.drawable.ic_noir_sealed_envelope),
                            contentDescription = "کارت مخفی است",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (compact) 84.dp else 108.dp)
                        )
                        Text(
                            text = "کارت نقش شما پنهان است",
                            style = spyTightTextStyle(
                                MaterialTheme.typography.titleLarge,
                                fontSize = if (compact) 16.sp else 19.sp,
                                lineHeight = 23.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = SpyNoirPalette.IvoryCream,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("spy_card_hidden_label")
                        )
                        Text(
                            text = "فقط زمانی که اطرافیان نمی‌بینند دکمه زیر را لمس کنید.",
                            style = spyTightTextStyle(
                                MaterialTheme.typography.bodySmall,
                                fontSize = if (compact) 11.5.sp else 12.5.sp,
                                lineHeight = 16.sp
                            ),
                            color = SpyNoirPalette.TextMutedWarm,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            frontContent = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = containerColor,
                    border = BorderStroke(2.dp, animatedBorderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (compact) 16.dp else 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
                    ) {
                        if (roleCard == null) {
                            CircularProgressIndicator(color = SpyNoirPalette.BrassMid)
                            Text(
                                text = "در حال آماده‌سازی کارت...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = contentColor
                            )
                        } else if (roleCard.variantMode.usesSimilarWordCatalog) {
                            when (roleCard.secretRole) {
                                SpySecretRole.MR_WHITE -> {
                                    SpyTopSecretStamp(textFa = "مأمور بدون کلمه", accent = SpyNoirPalette.CrimsonBright, compact = compact)
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_spy_classified_badge),
                                        contentDescription = "نقش مستر وایت",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(if (compact) 52.dp else 64.dp)
                                    )
                                    Text(
                                        text = "شما مستر وایت هستید!",
                                        style = spyTightTextStyle(
                                            MaterialTheme.typography.headlineSmall,
                                            fontSize = if (compact) 17.sp else 21.sp,
                                            lineHeight = 25.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = contentColor,
                                        modifier = Modifier.testTag("spy_card_mr_white_title")
                                    )
                                    Text(
                                        text = "هیچ کلمه‌ای ندارید! با گوش دادن به توصیف بقیه وانمود کنید کلمه را می‌دانید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentColor,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                else -> {
                                    // هسته کاملاً خنثی و یکسان برای شهروند، خبرچین و جاسوس کور!
                                    SpyTopSecretStamp(textFa = "پرونده محرمانه", accent = SpyNoirPalette.BrassDeep, compact = compact)
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = "کلمه مخفی",
                                        modifier = Modifier.size(if (compact) 38.dp else 46.dp),
                                        tint = SpyNoirPalette.BrassDeep
                                    )
                                    Text(
                                        text = "کلمه مخفی شما:",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = contentColor,
                                        modifier = Modifier.testTag("spy_card_neutral_word_title")
                                    )
                                    Text(
                                        text = roleCard.locationNameFa.orEmpty(),
                                        style = spyTightTextStyle(
                                            MaterialTheme.typography.headlineLarge,
                                            fontSize = if (compact) 24.sp else 28.sp,
                                            lineHeight = 32.sp
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = contentColor,
                                        modifier = Modifier.testTag("spy_card_citizen_location")
                                    )
                                    if (!roleCard.locationCategoryFa.isNullOrBlank()) {
                                        Text(
                                            text = "دسته: ${roleCard.locationCategoryFa}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = contentColor.copy(alpha = 0.8f)
                                        )
                                    }
                                    if (roleCard.secretRole == SpySecretRole.INFORMANT) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0x20155E75),
                                            border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.5f))
                                        ) {
                                            val targets = if (roleCard.knownSpyNamesFa.isEmpty()) {
                                                "—"
                                            } else {
                                                roleCard.knownSpyNamesFa.joinToString("، ")
                                            }
                                            Text(
                                                text = "نقش خبرچین • جاسوس‌های کور: $targets",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = contentColor,
                                                modifier = Modifier
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                                    .testTag("spy_card_informant_badge")
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (roleCard.secretRole == SpySecretRole.SPY) {
                            SpyTopSecretStamp(textFa = "مأموریت نفوذ", accent = SpyNoirPalette.CrimsonBright, compact = compact)
                            Image(
                                painter = painterResource(id = R.drawable.ic_spy_classified_badge),
                                contentDescription = "نقش جاسوس",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(if (compact) 52.dp else 64.dp)
                            )
                            Text(
                                text = "شما جاسوس هستید!",
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.headlineSmall,
                                    fontSize = if (compact) 18.sp else 22.sp,
                                    lineHeight = 26.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = contentColor,
                                modifier = Modifier.testTag("spy_card_spy_title")
                            )
                            Text(
                                text = "مکان مخفی را نمی‌دانید! با گوش دادن هوشمندانه مکان را حدس بزنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center
                            )
                            if (!roleCard.hintCategoryFa.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SpyNoirPalette.ObsidianPlaque,
                                    border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "راهنمای دسته مکان: ${roleCard.hintCategoryFa}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SpyNoirPalette.BrassBright,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("spy_card_spy_hint")
                                    )
                                }
                            }
                            if (roleCard.fellowSpyNamesFa.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SpyNoirPalette.ObsidianPlaque,
                                    border = BorderStroke(1.dp, SpyNoirPalette.CrimsonBright.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "هم‌تیمی‌های جاسوس شما: ${roleCard.fellowSpyNamesFa.joinToString("، ")}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SpyNoirPalette.IvoryCream,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("spy_card_fellow_spies")
                                    )
                                }
                            }
                        } else if (roleCard.secretRole == SpySecretRole.JOKER) {
                            SpyTopSecretStamp(textFa = "تیم جاسوس • جوکر", accent = SpyNoirPalette.BrassBright, compact = compact)
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = "نقش جوکر",
                                modifier = Modifier.size(if (compact) 36.dp else 44.dp),
                                tint = SpyNoirPalette.BrassBright
                            )
                            Text(
                                text = "شما جوکر هستید!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                modifier = Modifier.testTag("spy_card_joker_title")
                            )
                            Text(
                                text = roleCard.locationNameFa.orEmpty(),
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.headlineLarge,
                                    fontSize = if (compact) 22.sp else 27.sp,
                                    lineHeight = 31.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = SpyNoirPalette.BrassBright,
                                modifier = Modifier.testTag("spy_card_citizen_location")
                            )
                            Text(
                                text = "طوری رفتار کنید که به شما شک کنند و با رأی‌گیری یا تیر کلانتر حذف شوید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center
                            )
                        } else {
                            SpyTopSecretStamp(
                                textFa = if (roleCard.secretRole == SpySecretRole.SHERIFF) "نشان کلانتر" else "مجوز شهروند",
                                accent = SpyNoirPalette.EmeraldAccent,
                                compact = compact
                            )
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = "نقش شهروند",
                                modifier = Modifier.size(if (compact) 36.dp else 44.dp),
                                tint = SpyNoirPalette.EmeraldAccent
                            )
                            Text(
                                text = if (roleCard.secretRole == SpySecretRole.SHERIFF) "شما کلانتر هستید" else "شما شهروند هستید",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                modifier = Modifier.testTag("spy_card_citizen_title")
                            )
                            Text(
                                text = roleCard.locationNameFa.orEmpty(),
                                style = spyTightTextStyle(
                                    MaterialTheme.typography.headlineLarge,
                                    fontSize = if (compact) 24.sp else 28.sp,
                                    lineHeight = 32.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = contentColor,
                                modifier = Modifier.testTag("spy_card_citizen_location")
                            )
                            if (!roleCard.locationCategoryFa.isNullOrBlank()) {
                                Text(
                                    text = "دسته: ${roleCard.locationCategoryFa}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = contentColor.copy(alpha = 0.78f)
                                )
                            }
                            if (roleCard.secretRole == SpySecretRole.SHERIFF) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x22B42336),
                                    border = BorderStroke(1.dp, SpyNoirPalette.CrimsonAccent.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "نقش کلانتر • یک بار در گفت‌وگو امکان شلیک دارید",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = contentColor,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("spy_card_sheriff_badge")
                                    )
                                }
                            } else if (!roleCard.roleNameFa.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x180E7454),
                                    border = BorderStroke(1.dp, SpyNoirPalette.EmeraldAccent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "نقش تخصصی شما: ${roleCard.roleNameFa}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = contentColor,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("spy_card_citizen_role")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        )

        BeveledGameButton(
            text = if (isRevealed) "پنهان کردن کارت" else "نمایش کارت نقش",
            onClick = onToggleReveal,
            icon = if (isRevealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
            topColor = if (isRevealed) Color(0xFF475569) else SpyNoirPalette.TealAction,
            bottomLipColor = if (isRevealed) Color(0xFF1E293B) else SpyNoirPalette.TealDeep,
            contentColor = Color.White,
            cornerRadius = 14.dp,
            lipDepth = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(toggleButtonTestTag)
        )
    }
}

@Composable
private fun SpyLocationPickerDialog(
    title: String,
    subtitle: String,
    locations: List<SpyLocation>,
    onSelectLocation: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(locations, query) {
        locations.filter { query.isBlank() || it.nameFa.contains(query.trim(), ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpyNoirPalette.WalnutCard,
        titleContentColor = SpyNoirPalette.BrassBright,
        textContentColor = SpyNoirPalette.TextMutedWarm,
        modifier = Modifier.testTag("spy_voluntary_guess_dialog"),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SpyNoirPalette.TextMutedWarm
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("جست‌وجوی مکان...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpyNoirPalette.BrassBright,
                        unfocusedBorderColor = SpyNoirPalette.BrassMid.copy(alpha = 0.5f),
                        focusedTextColor = SpyNoirPalette.IvoryCream,
                        unfocusedTextColor = SpyNoirPalette.IvoryCream,
                        focusedLabelColor = SpyNoirPalette.BrassBright,
                        unfocusedLabelColor = SpyNoirPalette.TextMutedWarm
                    ),
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items = filtered, key = { it.id }) { loc ->
                        SpyLocationTile(
                            location = loc,
                            isCrossed = false,
                            compact = true,
                            showCategory = true,
                            testTag = "spy_voluntary_location_${loc.id}",
                            onClick = { onSelectLocation(loc.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = SpyNoirPalette.BrassBright)
            }
        }
    )
}

@Composable
private fun SpyLeaveMatchConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpyNoirPalette.WalnutCard,
        titleContentColor = SpyNoirPalette.IvoryCream,
        textContentColor = SpyNoirPalette.TextMutedWarm,
        title = { Text("خروج امن از اتاق", fontWeight = FontWeight.Bold) },
        text = {
            Text("آیا مطمئن هستید می‌خواهید در حین بازی «جاسوس» از اتاق خارج شوید؟")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpyNoirPalette.CrimsonAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("خروج امن")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("ادامه بازی", color = SpyNoirPalette.BrassBright)
            }
        }
    )
}

private fun resolutionReasonLabelFa(reason: SpyRoundResolutionReason): String = when (reason) {
    SpyRoundResolutionReason.CITIZENS_WIN_CAUGHT_SPY_NO_GUESS ->
        "شهروندان با رأی‌گیری موفق شدند جاسوس را شناسایی کنند."
    SpyRoundResolutionReason.CITIZENS_WIN_SPY_WRONG_GUESS ->
        "جاسوس یا مستر وایت کلمه/مکان را اشتباه حدس زد و شهروندان برنده شدند."
    SpyRoundResolutionReason.CITIZENS_WIN_SPY_GUESS_TIMEOUT ->
        "مهلت حدس به پایان رسید و شهروندان برنده شدند."
    SpyRoundResolutionReason.CITIZENS_WIN_SHERIFF_SHOT_ALL_SPIES ->
        "کلانتر با شلیک دقیق، آخرین جاسوس را از بازی حذف کرد!"
    SpyRoundResolutionReason.CITIZENS_WIN_MR_WHITE_ALL_ELIMINATED ->
        "تمامی نفوذی‌ها و مستر وایت از بازی حذف شدند و شهروندان پیروز شدند."
    SpyRoundResolutionReason.SPIES_WIN_SPY_GUESSED_LOCATION ->
        "جاسوس با هوشمندی مکان مخفی را درست حدس زد!"
    SpyRoundResolutionReason.SPIES_WIN_MR_WHITE_GUESSED_WORD ->
        "مستر وایت پس از حذف شدن، کلمه شهروندان را درست حدس زد و پیروز شد!"
    SpyRoundResolutionReason.SPIES_WIN_WRONG_INDICTMENT ->
        "شهروندان به اشتباه یک بازیکن بی‌گناه را متهم کردند و تیم جاسوس پیروز شد."
    SpyRoundResolutionReason.SPIES_WIN_FINAL_VOTE_TIE ->
        "آرای رأی‌گیری نهایی مساوی شد و تیم جاسوس از شناسایی گریخت."
    SpyRoundResolutionReason.SPIES_WIN_NON_SPY_FALSE_CLAIM ->
        "ادعای نامعتبر ثبت شد و امتیاز راند به تیم جاسوس رسید."
    SpyRoundResolutionReason.SPIES_WIN_JOKER_EXECUTED ->
        "جوکر با رأی‌گیری یا تیر کلانتر حذف شد و تیم جاسوس پیروز گردید!"
    SpyRoundResolutionReason.SPIES_WIN_SHERIFF_SHOT_INNOCENT ->
        "تیر کلانتر به یک بازیکن بی‌گناه اصابت کرد و تیم جاسوس برنده شد!"
    SpyRoundResolutionReason.SPIES_WIN_NON_SHERIFF_FALSE_SHOT ->
        "ادعای شلیک نامعتبر ثبت شد و تیم جاسوس پیروز گردید."
    SpyRoundResolutionReason.SPIES_WIN_PARITY_REACHED ->
        "تعداد نفوذی‌ها با شهروندان برابر شد و تیم جاسوس / مستر وایت برنده شد."
    SpyRoundResolutionReason.ROUND_CANCELLED_DEALER_UNAVAILABLE ->
        "دستگاه پخش‌کننده این راند از اتاق خارج شد؛ راند بدون امتیاز لغو گردید."
}
