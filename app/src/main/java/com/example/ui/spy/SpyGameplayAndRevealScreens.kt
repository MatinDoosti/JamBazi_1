package com.example.ui.spy

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.spy.SpyLocation
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyMatchTerminationReason
import com.example.game.spy.SpyPrivateRoleCard
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpyRoundResolutionReason
import com.example.game.spy.SpyRoundWinnerSide
import com.example.game.spy.SpySecretRole
import com.example.game.spy.SpyVariantMode
import com.example.ui.session.LocalSessionChatAction
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.GameAtmosphereOverlay
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.MatchVictoryHeader
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.R
import com.example.ui.theme.SaffronGold

/**
 * Top-secret intelligence radar-sweep backdrop built on [GameTableBackground] (`NOIR_NIGHT`).
 * Pure procedural Canvas — zero infinite animations so Robolectric tests settle deterministically.
 */
@Composable
private fun SpyBriefingRadarBackdrop(
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF10B981),
    content: @Composable BoxScope.() -> Unit
) {
    GameTableBackground(
        theme = GameSurfaceTheme.NOIR_NIGHT,
        backdropDrawableRes = R.drawable.bg_game_spy,
        backdropScrimAlpha = 0.28f,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.36f
            val maxR = minOf(w, h) * 0.46f
            val ringColor = accentColor.copy(alpha = 0.14f)
            for (step in 1..4) {
                drawCircle(
                    color = ringColor,
                    radius = maxR * (step / 4f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            // Radar crosshair lines
            drawLine(
                color = ringColor,
                start = Offset(cx - maxR, cy),
                end = Offset(cx + maxR, cy),
                strokeWidth = 0.9.dp.toPx()
            )
            drawLine(
                color = ringColor,
                start = Offset(cx, cy - maxR),
                end = Offset(cx, cy + maxR),
                strokeWidth = 0.9.dp.toPx()
            )
            // Subtle radar sweep sector
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(cx, cy)
                ),
                startAngle = -55f,
                sweepAngle = 60f,
                useCenter = true,
                topLeft = Offset(cx - maxR, cy - maxR),
                size = androidx.compose.ui.geometry.Size(maxR * 2f, maxR * 2f)
            )
            // Subtle top intelligence-folder tab glow
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x280D2B24), Color.Transparent, Color(0x38050912))
                )
            )
        }
        content()
    }
}

/**
 * صفحه انتظار توزیع رمزنگاری‌شده HPKE (در بازه کوتاه شروع راند تا تعهد بسته‌های مهروموم‌شده در Raft).
 */
@Composable
fun SpyDealingPendingScreen(
    snapshot: LiveSessionUiSnapshot,
    spyState: SpyMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    SpyBriefingRadarBackdrop(
        modifier = modifier
    ) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("spy_dealing_pending_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            ElevatedCard(
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "در حال آماده‌سازی نقش‌های راند ${PersianDigits.format(spyState.currentRoundIndex)}...",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "توزیع کارت نقش برای ${PersianDigits.format(spyState.activePlayerIds.size)} بازیکن حاضر...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(
                        onClick = onRequestLeaveRoom,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("خروج امن از اتاق")
                    }
                }
            }
        }
    }
    }
}

/**
 * صفحه مشاهده خصوصی نقش (ROLE_REVEAL):
 * - کارت نقش به‌صورت پیش‌فرض کاملاً پنهان است تا از دید افراد کناری (Anti-Shoulder-Surfing) محافظت شود.
 * - با ضربه کاربر کارت آشکار/پنهان می‌شود.
 * - تمایز بصری آشکار بین «شهروند» (نام مکان + نقش تخصصی در حالت کلاسیک) و «جاسوس» (هشدار مأموریت جاسوسی + هم‌تیمی‌ها در صورت فعال بودن).
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    BackHandler { showLeaveConfirm = true }

    val alreadyAcked = round != null && snapshot.localPlayerId in round.acknowledgedPlayers
    val ackCount = round?.acknowledgedPlayers?.size ?: 0
    val totalActive = spyState.activePlayerIds.size

    SpyBriefingRadarBackdrop(
        modifier = modifier
    ) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("spy_role_reveal_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            SpyMatchTopBar(
                title = "جاسوس • راند ${PersianDigits.format(spyState.currentRoundIndex)} از ${PersianDigits.format(spyState.config.totalRounds)}",
                subtitle = "مشاهده محرمانه کارت نقش",
                onProposeEarlyTermination = onProposeEarlyTermination,
                onRequestLeaveRoom = { showLeaveConfirm = true }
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
                    .testTag("spy_role_reveal_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "early_term_banner") {
                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = snapshot.localPlayerId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote,
                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                    )
                }

                // کارت نقش پنهان/آشکار
                item(key = "privacy_role_card") {
                    SpyPrivateCardSurface(
                        roleCard = roleCard,
                        isRevealed = isCardRevealed,
                        onToggleReveal = {
                            GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                            isCardRevealed = !isCardRevealed
                            if (isCardRevealed) hasPeekedOnce = true
                        },
                        toggleButtonTestTag = "spy_toggle_role_reveal_button"
                    )
                }

                // دکمه تأیید مشاهده نقش
                item(key = "ack_section") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "آمادگی بازیکنان برای شروع پرسش‌وپاسخ",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${PersianDigits.format(ackCount)} از ${PersianDigits.format(totalActive)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("spy_role_ack_progress")
                                )
                            }

                            Button(
                                onClick = {
                                    isCardRevealed = false
                                    onAcknowledgeRoleSeen()
                                },
                                enabled = !alreadyAcked && roleCard != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .testTag("spy_ack_role_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (alreadyAcked) {
                                        "تأیید شد • در انتظار سایر بازیکنان..."
                                    } else if (hasPeekedOnce) {
                                        "نقشم را دیدم • آماده شروع گفت‌وگو"
                                    } else {
                                        "آماده‌ام (ابتدا کارت را ببینید یا ادامه دهید)"
                                    }
                                )
                            }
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

/**
 * صفحه پرسش‌وپاسخ و گفت‌وگوی حضوری (DISCUSSION):
 * - تایمر شمارش معکوس هماهنگ با Raft
 * - نمایش پرسشگر آغازین
 * - دکمه مشاهده سریع و امن نقش (در صورت فراموشی، دوباره پنهان می‌شود)
 * - جدول تعاملی مکان‌های بازی با قابلیت خط زدن محلی (صرفاً روی گوشی خود بازیکن)
 * - دکمه شروع رأی‌گیری اتهام + دیالوگ انتخاب مظنون
 * - دکمه اختصاصی جاسوس برای حدس داوطلبانه مکان (فقط برای بازیکنی که کارت محلی‌اش جاسوس است!)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    BackHandler { showLeaveConfirm = true }

    val baseRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.SPY_DISCUSSION]
        ?: round.currentDiscussionRemainingMs(snapshot.currentMonotonicMs)
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "spy_disc:${spyState.matchId}:${round.roundIndex}:${round.discussionResumedAtLogicalMs}:${round.discussionRemainingMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = spyState.phase == SpyRoundPhase.DISCUSSION && !round.awaitingReveal && round.discussionResumedAtLogicalMs != null
    ) ?: baseRemainingMs
    val totalSec = ((liveRemainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val formattedTimer = "${PersianDigits.format(mins)}:${PersianDigits.format(secs).padStart(2, '۰')}"

    val startingAskerName = spyState.participants[round.startingAskerPlayerId]?.displayName
        ?: round.startingAskerPlayerId.value

    val lastAccusedAt = round.lastAccusationAtByPlayer[snapshot.localPlayerId]
    val cooldownRemainingSec = if (lastAccusedAt != null) {
        val elapsed = (snapshot.currentMonotonicMs - lastAccusedAt).coerceAtLeast(0L)
        val remain = (spyState.config.accusationCooldownMs - elapsed).coerceAtLeast(0L)
        ((remain + 999L) / 1_000L).toInt()
    } else 0
    val canAccuseNow = cooldownRemainingSec == 0

    SpyBriefingRadarBackdrop(
        accentColor = if (totalSec <= 30) Color(0xFFEF4444) else Color(0xFF10B981),
        modifier = modifier
    ) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("spy_discussion_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            SpyMatchTopBar(
                title = "گفت‌وگو • راند ${PersianDigits.format(spyState.currentRoundIndex)} از ${PersianDigits.format(spyState.config.totalRounds)}",
                subtitle = "پرسش‌وپاسخ حضوری برای یافتن جاسوس",
                onProposeEarlyTermination = onProposeEarlyTermination,
                onRequestLeaveRoom = { showLeaveConfirm = true }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            RadialBurstEffectOverlay(
                triggerKey = "spy_discuss_${spyState.currentRoundIndex}_${round.eliminatedHistory.size}",
                colors = listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.secondary
                )
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding()
                    .testTag("spy_discussion_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "early_term") {
                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = snapshot.localPlayerId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote,
                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                    )
                }

                if (round.eliminatedHistory.isNotEmpty() || isLocalEliminated) {
                    item(key = "eliminated_banner") {
                        SpyEliminatedPlayersBanner(
                            spyState = spyState,
                            eliminatedHistory = round.eliminatedHistory,
                            localPlayerId = snapshot.localPlayerId
                        )
                    }
                }

                // کارت تایمر + پرسشگر آغازین
                item(key = "timer_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (totalSec <= 30) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = "زمان باقی‌مانده راند",
                                    tint = if (totalSec <= 30) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Text(
                                    text = formattedTimer,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("spy_discussion_timer")
                                )
                            }

                            CompactGamePhaseTimerPill(
                                remainingMs = liveRemainingMs,
                                urgentThresholdSec = 30,
                                warningThresholdSec = 60,
                                unitSuffix = "ث",
                                testTag = "spy_discussion_timer_pill"
                            )

                            val spyTotalSec = spyState.config.roundDurationSeconds.coerceAtLeast(1)
                            PulsingUrgentTimerBar(
                                remainingSeconds = totalSec,
                                totalSeconds = maxOf(spyTotalSec, totalSec),
                                barHeight = 8.dp
                            )

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "شروع‌کننده پرسش: $startingAskerName",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.testTag("spy_starting_asker_label")
                                    )
                                }
                            }
                        }
                    }
                }

                // دکمه‌های عملیاتی: یادآوری مخفی نقش، شروع اتهام، و (فقط برای جاسوس) حدس داوطلبانه مکان
                item(key = "actions_card") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showPeekRole = !showPeekRole },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("spy_discussion_peek_role_button")
                        ) {
                            Icon(
                                imageVector = if (showPeekRole) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (showPeekRole) "پنهان کردن دوباره کارت نقش" else "نگاه سریع و محرمانه به نقشم")
                        }

                        if (showPeekRole) {
                            SpyPrivateCardSurface(
                                roleCard = roleCard,
                                isRevealed = true,
                                onToggleReveal = { showPeekRole = false },
                                toggleButtonTestTag = "spy_discussion_hide_peek_button"
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BeveledGameButton(
                                text = when {
                                    isLocalEliminated -> "حذف‌شده (فقط مشاهده)"
                                    canAccuseNow -> "شروع رأی‌گیری اتهام"
                                    else -> "صبر (${PersianDigits.format(cooldownRemainingSec)} ثانیه)"
                                },
                                onClick = { showAccuseDialog = true },
                                enabled = canAccuseNow && !isLocalEliminated,
                                icon = Icons.Filled.HowToVote,
                                topColor = Color(0xFFE11D48),
                                bottomLipColor = Color(0xFF9F1239),
                                contentColor = Color.White,
                                cornerRadius = 16.dp,
                                lipDepth = 5.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("spy_start_accusation_button")
                            )
                        }

                        if (isLocalSheriff && !isLocalEliminated) {
                            BeveledGameButton(
                                text = "شلیک کلانتر (تیر مستقیم یک‌بار در راند)",
                                onClick = { showSheriffDialog = true },
                                icon = Icons.Filled.Gavel,
                                topColor = Color(0xFFDC2626),
                                bottomLipColor = Color(0xFF7F1D1D),
                                contentColor = Color.White,
                                cornerRadius = 16.dp,
                                lipDepth = 5.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("spy_sheriff_shoot_button")
                            )
                        }

                        if (isLocalTrueSpy && !isLocalEliminated) {
                            FilledTonalButton(
                                onClick = { showVoluntaryGuessDialog = true },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("spy_voluntary_guess_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("حدس مکان مخفی (ویژه جاسوس)")
                            }
                        }
                    }
                }

                // جدول مرجع مکان‌ها یا راهنمای حالت کلمات مشابه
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
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "فهرست مکان‌های احتمالی",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (crossedOutLocationIds.isNotEmpty()) {
                                        TextButton(
                                            onClick = { crossedOutLocationIds = emptySet() },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("پاک کردن خط‌خوردگی‌ها")
                                        }
                                    }
                                }
                                Text(
                                    text = "برای یادداشت شخصی خودتان، با ضربه روی هر مکان آن را خط بزنید (فقط روی گوشی شما دیده می‌شود).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    spyState.enabledLocations.forEach { loc ->
                                        val isCrossed = loc.id in crossedOutLocationIds
                                        FilterChip(
                                            selected = isCrossed,
                                            onClick = {
                                                crossedOutLocationIds = if (isCrossed) {
                                                    crossedOutLocationIds - loc.id
                                                } else {
                                                    crossedOutLocationIds + loc.id
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = loc.nameFa,
                                                    textDecoration = if (isCrossed) {
                                                        TextDecoration.LineThrough
                                                    } else {
                                                        TextDecoration.None
                                                    }
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("spy_location_chip_${loc.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_space") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showAccuseDialog) {
        val suspectCandidates = spyState.participants.values
            .filter { it.playerId in remainingActiveIds && it.playerId != snapshot.localPlayerId }
            .sortedBy { it.joinOrder }
        AlertDialog(
            onDismissRequest = { showAccuseDialog = false },
            modifier = Modifier.testTag("spy_accuse_picker_dialog"),
            title = { Text("چه کسی را به جاسوسی متهم می‌کنید؟") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "با انتخاب مظنون، تایمر متوقف شده و رأی‌گیری برای همه بازیکنان آغاز می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    suspectCandidates.forEach { candidate ->
                        OutlinedButton(
                            onClick = {
                                showAccuseDialog = false
                                onStartAccusationVote(candidate.playerId)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("spy_accuse_candidate_${candidate.playerId.value}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonSearch,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(candidate.displayName)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showAccuseDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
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
                showSheriffDialog = false
                onSheriffShoot(targetId)
            },
            onDismiss = { showSheriffDialog = false }
        )
    }

    if (showVoluntaryGuessDialog) {
        SpyLocationPickerDialog(
            title = "حدس داوطلبانه مکان مخفی",
            subtitle = "اگر مکان را درست حدس بزنید، بلافاصله برنده این راند می‌شوید؛ اگر اشتباه باشد، شهروندان برنده می‌شوند!",
            locations = spyState.enabledLocations,
            onSelectLocation = { locId ->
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

/**
 * صفحات رأی‌گیری میان‌راند (`VOTING`)، رأی‌گیری نهایی پایان زمان (`FINAL_VOTING`) و حدس شانس آخر جاسوس/مستر وایت (`SPY_GUESS`).
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    BackHandler { showLeaveConfirm = true }

    val screenTitle = when (spyState.phase) {
        SpyRoundPhase.VOTING -> "رأی‌گیری اتهام"
        SpyRoundPhase.FINAL_VOTING -> "رأی‌گیری نهایی پایان زمان"
        SpyRoundPhase.SPY_GUESS -> if (round.pendingMrWhiteGuessMode) "حدس کلمه مستر وایت" else "شانس آخر جاسوس"
        else -> "جاسوس"
    }

    SpyBriefingRadarBackdrop(
        modifier = modifier
    ) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag(
                when (spyState.phase) {
                    SpyRoundPhase.VOTING -> "spy_voting_screen"
                    SpyRoundPhase.FINAL_VOTING -> "spy_final_voting_screen"
                    SpyRoundPhase.SPY_GUESS -> "spy_guess_screen"
                    else -> "spy_voting_screen"
                }
            ),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            SpyMatchTopBar(
                title = "$screenTitle • راند ${PersianDigits.format(spyState.currentRoundIndex)}",
                subtitle = "تصمیم‌گیری اجماعی بازیکنان",
                onProposeEarlyTermination = onProposeEarlyTermination,
                onRequestLeaveRoom = { showLeaveConfirm = true }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            RadialBurstEffectOverlay(
                triggerKey = "spy_vote_${spyState.currentRoundIndex}_${spyState.phase}_${round.voteSeqCounter}_${round.activeVote?.votesByVoter?.size ?: 0}",
                colors = listOf(
                    MaterialTheme.colorScheme.error,
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.primary
                )
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "early_term") {
                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = snapshot.localPlayerId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote,
                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                    )
                }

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
                        item(key = "mid_vote_card") {
                            val liveVoteRemainingMs = rememberSyncedCountdownRemainingMs(
                                phaseInstanceKey = "spy_vote_timer:${spyState.matchId}:${round.roundIndex}:${vote?.voteSeq}",
                                baseRemainingMs = voteRemainingMs,
                                isActive = vote != null && voteRemainingMs != null
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GameMomentBanner(
                                    titleFa = "$accuserName بازیکن «$accusedName» را متهم کرد!",
                                    subtitleFa = "آیا موافق هستید که «$accusedName» جاسوس است؟ برای تأیید، اکثریت قاطع بازیکنان (به جز متهم) لازم است.",
                                    icon = Icons.Filled.Gavel,
                                    accentColor = MaterialTheme.colorScheme.error
                                )
                                ElevatedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = CardDefaults.elevatedCardColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "موافق: ${PersianDigits.format(yesCount)} • مخالف: ${PersianDigits.format(noCount)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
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
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surface
                                        ) {
                                            Text(
                                                text = if (isAccusedLocal) {
                                                    "شما متهم این رأی‌گیری هستید و در انتظار نتیجه رأی سایر بازیکنان می‌مانید."
                                                } else {
                                                    "شما قبلاً حذف شده‌اید و در این رأی‌گیری شرکت نمی‌کنید."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(12.dp),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = { if (accusedId != null) onCastVote(accusedId) },
                                                enabled = !myVoteRecorded && accusedId != null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 52.dp)
                                                    .testTag("spy_vote_confirm_accused")
                                            ) {
                                                Text("بله، جاسوس است")
                                            }
                                            OutlinedButton(
                                                onClick = { onCastVote(null) },
                                                enabled = !myVoteRecorded,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 52.dp)
                                                    .testTag("spy_vote_reject_accusation")
                                            ) {
                                                Text("خیر، ادامه بازی")
                                            }
                                        }
                                        if (myVoteRecorded) {
                                            Text(
                                                text = "رأی شما ثبت شد. در انتظار سایر بازیکنان...",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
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

                        item(key = "final_vote_header") {
                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.extraLarge
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "زمان گفت‌وگو به پایان رسید!",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "به فردی که بیشترین شک را به او دارید رأی دهید. در صورت تساوی آرا، جاسوس‌ها برنده می‌شوند.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val castCount = vote?.votesByVoter?.size ?: 0
                                    Text(
                                        text = "آرای ثبت‌شده: ${PersianDigits.format(castCount)} از ${PersianDigits.format(remainingActiveIds.size)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        items(
                            items = candidates,
                            key = { it.playerId.value }
                        ) { candidate ->
                            val votesForCandidate = vote?.countVotesFor(candidate.playerId) ?: 0
                            OutlinedCard(
                                onClick = { if (!myVoteRecorded && !isLocalEliminated) onCastVote(candidate.playerId) },
                                enabled = !myVoteRecorded && !isLocalEliminated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("spy_final_vote_target_${candidate.playerId.value}"),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = candidate.displayName,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${PersianDigits.format(votesForCandidate)} رأی",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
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
                            if (isLocalCaughtSpy) {
                                item(key = "mr_white_guess_card") {
                                    MrWhiteWordGuessCard(
                                        onSubmitWordGuess = onSubmitMrWhiteWordGuess
                                    )
                                }
                            } else {
                                item(key = "waiting_mr_white_guess_card") {
                                    ElevatedCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("spy_waiting_mr_white_guess_card"),
                                        shape = MaterialTheme.shapes.extraLarge
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CircularProgressIndicator()
                                            Text(
                                                text = "مستر وایت ($caughtSpyName) شناسایی شد!",
                                                style = MaterialTheme.typography.titleLarge,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "در حال انتظار برای حدس متنی کلمه شهروندان توسط $caughtSpyName...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (isLocalCaughtSpy) {
                            val filteredLocations = spyState.enabledLocations.filter { loc ->
                                searchQuery.isBlank() || loc.nameFa.contains(searchQuery.trim(), ignoreCase = true)
                            }
                            item(key = "caught_spy_header") {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GameMomentBanner(
                                        titleFa = "شناسایی شدید — فرصت آخر برای حدس مکان!",
                                        subtitleFa = "اگر مکان مخفی این راند را درست انتخاب کنید، برد به نام جاسوس‌ها ثبت می‌شود.",
                                        icon = Icons.Filled.Shield,
                                        accentColor = MaterialTheme.colorScheme.error
                                    )
                                    ElevatedCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.large,
                                        colors = CardDefaults.elevatedCardColors(
                                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                        )
                                    ) {
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            label = { Text("جست‌وجوی مکان...") },
                                            leadingIcon = {
                                                Icon(Icons.Filled.Search, contentDescription = null)
                                            },
                                            singleLine = true,
                                            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp)
                                                .testTag("spy_last_chance_search_input")
                                        )
                                    }
                                }
                            }

                            items(
                                items = filteredLocations,
                                key = { it.id }
                            ) { loc ->
                                OutlinedCard(
                                    onClick = { onSubmitLastChanceGuess(loc.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("spy_last_chance_location_${loc.id}"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = loc.nameFa, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = loc.categoryFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            item(key = "waiting_spy_guess_card") {
                                ElevatedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("spy_waiting_last_chance_card"),
                                    shape = MaterialTheme.shapes.extraLarge
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator()
                                        Text(
                                            text = "جاسوس ($caughtSpyName) شناسایی شد!",
                                            style = MaterialTheme.typography.titleLarge,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "در حال انتظار برای حدس شانس آخر مکان توسط $caughtSpyName...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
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

/**
 * صفحه افشای رسمی پایان راند و جدول رتبه‌بندی مسابقه (`ROUND_REVEAL` و `MATCH_FINISHED`):
 * - نمایش مکان واقعی، فهرست جاسوس‌ها، نشان تأیید رمزنگاری‌شده تعهد SHA-256
 * - خلاصه دلیل برد/باخت، حدس جاسوس و آرای ثبت‌شده
 * - جدول امتیاز راند و رتبه‌بندی تجمیعی رقابتی (`۱، ۱، ۳`)
 * - دکمه شروع راند بعدی یا بازگشت به لابی همین اتاق
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    BackHandler { showLeaveConfirm = true }

    val outcome = spyState.currentRound?.revealedOutcome ?: spyState.completedRounds.lastOrNull()
    val isMatchFinished = spyState.phase == SpyRoundPhase.MATCH_FINISHED

    SpyBriefingRadarBackdrop(
        accentColor = SaffronGold,
        modifier = modifier
    ) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag(if (isMatchFinished) "spy_match_results_screen" else "spy_round_reveal_screen"),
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
                            text = if (isMatchFinished) {
                                "پایان مسابقه جاسوس"
                            } else {
                                "نتیجه راند ${PersianDigits.format(spyState.currentRoundIndex)} از ${PersianDigits.format(spyState.config.totalRounds)}"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "افشای رسمی و جدول امتیازات",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    LocalSessionChatAction.current?.invoke()
                    IconButton(
                        onClick = { showLeaveConfirm = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("spy_results_leave_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج امن از اتاق",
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
            if (outcome != null) {
                RadialBurstEffectOverlay(
                    triggerKey = "spy_reveal_${spyState.currentRoundIndex}_${outcome.winnerSide}",
                    colors = listOf(
                        MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.tertiary,
                        MaterialTheme.colorScheme.primary
                    )
                )
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "early_term") {
                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = snapshot.localPlayerId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote,
                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                    )
                }

                if (outcome != null) {
                    item(key = "reveal_outcome_card") {
                        val winnerBannerColor = when (outcome.winnerSide) {
                            SpyRoundWinnerSide.CITIZENS -> MaterialTheme.colorScheme.secondaryContainer
                            SpyRoundWinnerSide.SPIES -> MaterialTheme.colorScheme.tertiaryContainer
                            SpyRoundWinnerSide.NONE_CANCELLED -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val winnerBannerOnColor = when (outcome.winnerSide) {
                            SpyRoundWinnerSide.CITIZENS -> MaterialTheme.colorScheme.onSecondaryContainer
                            SpyRoundWinnerSide.SPIES -> MaterialTheme.colorScheme.onTertiaryContainer
                            SpyRoundWinnerSide.NONE_CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val revealBorder = if (outcome.winnerSide == SpyRoundWinnerSide.SPIES) {
                            BorderStroke(2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.75f))
                        } else {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                        }
                        val heroAccent = when (outcome.winnerSide) {
                            SpyRoundWinnerSide.CITIZENS -> SaffronGold
                            SpyRoundWinnerSide.SPIES -> Color(0xFFE05263)
                            SpyRoundWinnerSide.NONE_CANCELLED -> MaterialTheme.colorScheme.outline
                        }
                        val winnerTitleFa = when (outcome.winnerSide) {
                            SpyRoundWinnerSide.CITIZENS -> "پیروزی شهروندان!"
                            SpyRoundWinnerSide.SPIES -> "پیروزی جاسوس‌ها!"
                            SpyRoundWinnerSide.NONE_CANCELLED -> "لغو بدون امتیاز راند"
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MatchVictoryHeader(
                                titleFa = winnerTitleFa,
                                subtitleFa = resolutionReasonLabelFa(outcome.reason),
                                accentColor = heroAccent,
                                icon = if (outcome.winnerSide == SpyRoundWinnerSide.SPIES) {
                                    Icons.Filled.Shield
                                } else {
                                    Icons.Filled.EmojiEvents
                                },
                                modifier = Modifier.testTag("spy_reveal_winner_title")
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = winnerBannerColor,
                                border = revealBorder,
                                tonalElevation = 4.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {

                                if (outcome.winnerSide != SpyRoundWinnerSide.NONE_CANCELLED) {
                                    if (outcome.revealPayload.variantMode.usesSimilarWordCatalog) {
                                        val citizenWord = outcome.revealPayload.citizenWordFa ?: outcome.revealPayload.locationNameFa
                                        val spyWord = outcome.revealPayload.spyWordFa
                                        Text(
                                            text = if (spyWord != null) {
                                                "کلمه شهروندان: «$citizenWord» • کلمه مشابه: «$spyWord»"
                                            } else {
                                                "کلمه مخفی شهروندان: «$citizenWord»"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = winnerBannerOnColor,
                                            modifier = Modifier.testTag("spy_reveal_true_location")
                                        )
                                    } else {
                                        Text(
                                            text = "مکان واقعی این راند: ${outcome.revealPayload.locationNameFa} (${outcome.revealPayload.locationCategoryFa})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = winnerBannerOnColor,
                                            modifier = Modifier.testTag("spy_reveal_true_location")
                                        )
                                    }

                                    val spyNames = outcome.revealPayload.spyPlayerIds.joinToString("، ") { id ->
                                        spyState.participants[id]?.displayName ?: id.value
                                    }
                                    Text(
                                        text = if (outcome.revealPayload.variantMode == SpyVariantMode.MR_WHITE) {
                                            "تیم نفوذی / مستر وایت: $spyNames"
                                        } else {
                                            "جاسوس(ها): $spyNames"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = winnerBannerOnColor,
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
                                            style = MaterialTheme.typography.bodySmall,
                                            color = winnerBannerOnColor
                                        )
                                    }

                                    outcome.mrWhiteGuess?.let { mwGuess ->
                                        val guesserName = spyState.participants[mwGuess.guesserPlayerId]?.displayName
                                            ?: mwGuess.guesserPlayerId.value
                                        Text(
                                            text = "حدس متنی مستر وایت ($guesserName): «${mwGuess.guessedWordFa}»",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = winnerBannerOnColor,
                                            modifier = Modifier.testTag("spy_reveal_mr_white_guess")
                                        )
                                    }

                                    outcome.sheriffShot?.let { shot ->
                                        val shooterName = spyState.participants[shot.shooterPlayerId]?.displayName ?: shot.shooterPlayerId.value
                                        val targetName = spyState.participants[shot.targetPlayerId]?.displayName ?: shot.targetPlayerId.value
                                        Text(
                                            text = "تیر کلانتر: $shooterName ← $targetName",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = winnerBannerOnColor,
                                            modifier = Modifier.testTag("spy_reveal_sheriff_shot")
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }

                    if (outcome.revealPayload.trueRoleByPlayerId.isNotEmpty() || outcome.revealPayload.variantMode != SpyVariantMode.SIMPLE_LOCATION) {
                        item(key = "roles_breakdown") {
                            SpyRevealRolesBreakdownCard(
                                spyState = spyState,
                                outcome = outcome
                            )
                        }
                    }

                    // جزئیات آرا (در صورت وجود)
                    if (outcome.finalVotesSnapshot.isNotEmpty()) {
                        item(key = "vote_breakdown") {
                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "تفکیک آرای راند",
                                        style = MaterialTheme.typography.titleSmall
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isMatchFinished && spyState.terminationReason != null &&
                    spyState.terminationReason != SpyMatchTerminationReason.ALL_ROUNDS_COMPLETED
                ) {
                    item(key = "termination_note") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = when (spyState.terminationReason) {
                                    SpyMatchTerminationReason.INSUFFICIENT_ACTIVE_PLAYERS ->
                                        "مسابقه به دلیل کاهش تعداد بازیکنان فعال به کمتر از ۳ نفر به پایان رسید."
                                    SpyMatchTerminationReason.EARLY_TERMINATION ->
                                        "مسابقه با رأی موافق بازیکنان زودتر از موعد پایان یافت."
                                    SpyMatchTerminationReason.ALL_ROUNDS_COMPLETED -> ""
                                },
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // جدول رتبه‌بندی تجمیعی رقابتی (1, 1, 3)
                item(key = "scoreboard_card") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spy_scoreboard_card"),
                        shape = MaterialTheme.shapes.large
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
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "جدول امتیازات مسابقه",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            spyState.standings.forEach { standing ->
                                val roundDelta = outcome?.roundScoreDeltas?.get(standing.playerId) ?: 0
                                val isYou = standing.playerId == snapshot.localPlayerId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("spy_standing_row_${standing.playerId.value}"),
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isYou) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = PersianDigits.format(standing.rank),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            val displayName = spyState.participants[standing.playerId]?.displayName
                                                ?: standing.playerId.value
                                            Text(
                                                text = if (isYou) "$displayName (شما)" else displayName,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (roundDelta > 0) {
                                                Text(
                                                    text = "+${PersianDigits.format(roundDelta)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                            Text(
                                                text = "${PersianDigits.format(standing.totalScore)} امتیاز",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // دکمه ادامه راند بعدی یا بازگشت به لابی همین اتاق
                item(key = "next_or_lobby_action") {
                    if (isMatchFinished) {
                        Button(
                            onClick = onReturnToLobby,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("spy_return_to_lobby_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("بازگشت به لابی همین اتاق")
                        }
                    } else {
                        Button(
                            onClick = onNextRound,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("spy_next_round_button")
                        ) {
                            Text("ادامه و شروع راند بعدی")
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
private fun SpyPrivateCardSurface(
    roleCard: SpyPrivateRoleCard?,
    isRevealed: Boolean,
    onToggleReveal: () -> Unit,
    toggleButtonTestTag: String
) {
    // ناوردای ضدافشا: در حالت جاسوس کور/مستر وایت، رنگ شهروند و جاسوس کور کاملاً یکسان (primaryContainer) است.
    val isAlertStyledCard = roleCard?.secretRole == SpySecretRole.SPY ||
        roleCard?.secretRole == SpySecretRole.MR_WHITE
    val isJokerStyledCard = roleCard?.secretRole == SpySecretRole.JOKER

    val containerColor = when {
        !isRevealed -> MaterialTheme.colorScheme.surfaceVariant
        isAlertStyledCard -> MaterialTheme.colorScheme.errorContainer
        isJokerStyledCard -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = when {
        !isRevealed -> MaterialTheme.colorScheme.onSurfaceVariant
        isAlertStyledCard -> MaterialTheme.colorScheme.onErrorContainer
        isJokerStyledCard -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val effectiveFlipMs = if (GamePacingConfig.instantForTests || !animationsEnabled) 0 else 650

    val animatedBorderColor by animateColorAsState(
        targetValue = when {
            !isRevealed -> Color(0xFFB91C1C).copy(alpha = 0.62f)
            isAlertStyledCard -> MaterialTheme.colorScheme.error.copy(alpha = 0.72f)
            isJokerStyledCard -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.68f)
        },
        animationSpec = tween(durationMillis = 260),
        label = "spy_role_card_border"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_private_role_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card3DFlip(
            isFaceUp = isRevealed,
            flipDurationMs = effectiveFlipMs,
            modifier = Modifier.fillMaxWidth(),
            backContent = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = Color(0xF51A222E),
                    border = BorderStroke(1.8.dp, Color(0x99DC2626)),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = Color(0x28DC2626),
                            border = BorderStroke(1.6.dp, Color(0xCCEF4444)),
                            modifier = Modifier.graphicsLayer { rotationZ = -6f }
                        ) {
                            Text(
                                text = "محرمانه • طبقه یک",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFCA5A5),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.VisibilityOff,
                            contentDescription = "کارت مخفی است",
                            modifier = Modifier.size(48.dp),
                            tint = Color(0xFFE2E8F0)
                        )
                        Text(
                            text = "کارت نقش شما پنهان است",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC),
                            modifier = Modifier.testTag("spy_card_hidden_label")
                        )
                        Text(
                            text = "برای جلوگیری از دیده شدن توسط اطرافیان، فقط زمانی که مطمئن هستید دکمه زیر را لمس کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            frontContent = {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = containerColor
                    )
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, animatedBorderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (roleCard == null) {
                                CircularProgressIndicator()
                                Text(
                                    text = "در حال آماده‌سازی کارت...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = contentColor
                                )
                            } else if (roleCard.variantMode.usesSimilarWordCatalog) {
                // حالت‌های کلمه‌محور: جاسوس کور / مستر وایت
                when (roleCard.secretRole) {
                    SpySecretRole.MR_WHITE -> {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "نقش مستر وایت",
                            modifier = Modifier.size(52.dp),
                            tint = contentColor
                        )
                        Text(
                            text = "شما مستر وایت هستید!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            modifier = Modifier.testTag("spy_card_mr_white_title")
                        )
                        Text(
                            text = "هیچ کلمه‌ای ندارید! با گوش دادن به توصیف بقیه وانمود کنید کلمه را می‌دانید و لو نروید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor,
                            textAlign = TextAlign.Center
                        )
                    }
                    else -> {
                        // شهروند، خبرچین و جاسوس کور/نفوذی — هسته کارت کاملاً خنثی و یکسان بدون هیچ برچسب جاسوس!
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "کلمه مخفی",
                            modifier = Modifier.size(52.dp),
                            tint = contentColor
                        )
                        Text(
                            text = "کلمه مخفی شما:",
                            style = MaterialTheme.typography.titleMedium,
                            color = contentColor,
                            modifier = Modifier.testTag("spy_card_neutral_word_title")
                        )
                        Text(
                            text = roleCard.locationNameFa.orEmpty(),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            modifier = Modifier.testTag("spy_card_citizen_location")
                        )
                        if (!roleCard.locationCategoryFa.isNullOrBlank()) {
                            Text(
                                text = "دسته: ${roleCard.locationCategoryFa}",
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor.copy(alpha = 0.85f)
                            )
                        }
                        if (roleCard.secretRole == SpySecretRole.INFORMANT) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                            ) {
                                val targets = if (roleCard.knownSpyNamesFa.isEmpty()) {
                                    "—"
                                } else {
                                    roleCard.knownSpyNamesFa.joinToString("، ")
                                }
                                Text(
                                    text = "نقش خبرچین • جاسوس‌های کور: $targets",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("spy_card_informant_badge")
                                )
                            }
                        }
                    }
                }
            } else if (roleCard.secretRole == SpySecretRole.SPY) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = "نقش جاسوس",
                    modifier = Modifier.size(52.dp),
                    tint = contentColor
                )
                Text(
                    text = "شما جاسوس هستید!",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    modifier = Modifier.testTag("spy_card_spy_title")
                )
                Text(
                    text = "مکان مخفی را نمی‌دانید! با گوش دادن هوشمندانه به پرسش‌وپاسخ‌ها، مکان را حدس بزنید و لو نروید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                    textAlign = TextAlign.Center
                )
                if (!roleCard.hintCategoryFa.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "راهنمای دسته مکان: ${roleCard.hintCategoryFa}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("spy_card_spy_hint")
                        )
                    }
                }
                if (roleCard.fellowSpyNamesFa.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "هم‌تیمی‌های جاسوس شما: ${roleCard.fellowSpyNamesFa.joinToString("، ")}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("spy_card_fellow_spies")
                        )
                    }
                }
            } else if (roleCard.secretRole == SpySecretRole.JOKER) {
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = "نقش جوکر",
                    modifier = Modifier.size(52.dp),
                    tint = contentColor
                )
                Text(
                    text = "شما جوکر هستید!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    modifier = Modifier.testTag("spy_card_joker_title")
                )
                Text(
                    text = roleCard.locationNameFa.orEmpty(),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    modifier = Modifier.testTag("spy_card_citizen_location")
                )
                Text(
                    text = "مکان را می‌دانید اما در تیم جاسوس هستید! طوری رفتار کنید که به شما شک کنند و با رأی‌گیری یا تیر کلانتر حذف شوید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor,
                    textAlign = TextAlign.Center
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = "نقش شهروند",
                    modifier = Modifier.size(52.dp),
                    tint = contentColor
                )
                Text(
                    text = if (roleCard.secretRole == SpySecretRole.SHERIFF) "شما کلانتر هستید" else "شما شهروند هستید",
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    modifier = Modifier.testTag("spy_card_citizen_title")
                )
                Text(
                    text = roleCard.locationNameFa.orEmpty(),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    modifier = Modifier.testTag("spy_card_citizen_location")
                )
                if (!roleCard.locationCategoryFa.isNullOrBlank()) {
                    Text(
                        text = "دسته: ${roleCard.locationCategoryFa}",
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.85f)
                    )
                }
                if (roleCard.secretRole == SpySecretRole.SHERIFF) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "نقش کلانتر • یک بار در گفت‌وگو امکان شلیک مستقیم دارید",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("spy_card_sheriff_badge")
                        )
                    }
                } else if (!roleCard.roleNameFa.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "نقش تخصصی شما: ${roleCard.roleNameFa}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("spy_card_citizen_role")
                        )
                    }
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
            topColor = if (isRevealed) Color(0xFF475569) else Color(0xFF0E7490),
            bottomLipColor = if (isRevealed) Color(0xFF1E293B) else Color(0xFF155E75),
            contentColor = Color.White,
            cornerRadius = 16.dp,
            lipDepth = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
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
        modifier = Modifier.testTag("spy_voluntary_guess_dialog"),
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("جست‌وجوی مکان...") },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items = filtered, key = { it.id }) { loc ->
                        OutlinedButton(
                            onClick = { onSelectLocation(loc.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("spy_voluntary_location_${loc.id}")
                        ) {
                            Text(loc.nameFa)
                        }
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
                Text("انصراف")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpyMatchTopBar(
    title: String,
    subtitle: String,
    onProposeEarlyTermination: () -> Unit,
    onRequestLeaveRoom: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
        ),
        title = {
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        actions = {
            LocalSessionChatAction.current?.invoke()
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("spy_match_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "گزینه‌های مسابقه"
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("پیشنهاد پایان زودهنگام مسابقه") },
                        leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onProposeEarlyTermination()
                        }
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
                            menuExpanded = false
                            onRequestLeaveRoom()
                        }
                    )
                }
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
        title = { Text("خروج امن از اتاق") },
        text = {
            Text("آیا مطمئن هستید می‌خواهید در حین بازی «جاسوس» از اتاق خارج شوید؟")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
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
                Text("ادامه بازی")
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
