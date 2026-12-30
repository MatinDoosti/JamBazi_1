package com.example.ui.khafashi

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import kotlinx.coroutines.delay
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiPhase
import com.example.game.khafashi.KhafashiStepExpectation
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.SyncedCountdownPill
import com.example.ui.components.SyncedCountdownProgressBar
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopImpactShakePx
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
import com.example.ui.theme.KhafashiAmberAccent
import com.example.ui.theme.KhafashiCrimsonMistake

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
    modifier: Modifier = Modifier,
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val isMyTurn = khState.phase == KhafashiPhase.COUNTING && khState.currentTurnPlayerId == localId
    val turnPlayerName = khState.currentTurnPlayerId?.let { id ->
        khState.participants[id]?.displayName ?: id.value
    } ?: "—"

    var showMenu by remember { mutableStateOf(false) }
    var showRulesModal by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var expandRefereeRules by remember(khState.phase, khState.turnSequenceNumber) {
        mutableStateOf(false)
    }

    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests

    BackHandler {
        when {
            showRulesModal -> showRulesModal = false
            else -> showLeaveDialog = true
        }
    }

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
        isActive = khState.phase == KhafashiPhase.COUNTING && totalTurnTimerMs != null,
    )
    val urgentThresholdSec = if ((totalTurnTimerMs ?: 0L) <= 5_000L) 1 else 3

    val totalMistakes = remember(khState.mistakesByPlayer) { khState.mistakesByPlayer.values.sum() }
    val stepPopScale = remember { Animatable(1f) }
    LaunchedEffect(khState.currentStep, khState.turnSequenceNumber, animationsEnabled) {
        if (animationsEnabled && khState.phase == KhafashiPhase.COUNTING) {
            stepPopScale.snapTo(1.14f)
            stepPopScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        } else {
            stepPopScale.snapTo(1f)
        }
    }
    val animSpeed = LocalGameAnimationSpeed.current
    var ruleCeremonyBanner by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var ruleCeremonySeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(khState.phase, khState.unlockedMissionsCount, animationsEnabled) {
        if (animationsEnabled && (khState.phase == KhafashiPhase.NEW_RULE_REVEAL || khState.phase == KhafashiPhase.MISTAKE_REVIEW)) {
            haptics.accentPulse()
        }
        if (animationsEnabled && khState.phase == KhafashiPhase.NEW_RULE_REVEAL) {
            ruleCeremonyBanner = (++ruleCeremonySeq) to "قانون جدید اضافه شد!"
        }
    }
    LaunchedEffect(ruleCeremonyBanner?.first, animSpeed) {
        val id = ruleCeremonyBanner?.first ?: return@LaunchedEffect
        if (GamePacingConfig.instantForTests || !animationsEnabled) {
            ruleCeremonyBanner = null
            return@LaunchedEffect
        }
        delay(animSpeed.scaleDurationMs(1400).toLong().coerceAtLeast(400L))
        if (ruleCeremonyBanner?.first == id) {
            ruleCeremonyBanner = null
        }
    }
    val mistakeTrigger = if (totalMistakes > 0) "kh_mistake:$totalMistakes" else null
    val mistakeShakePx = rememberTabletopImpactShakePx(triggerKey = mistakeTrigger)
    LaunchedEffect(mistakeTrigger, animationsEnabled) {
        if (mistakeTrigger != null && animationsEnabled) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
        }
    }

    val salonMood = resolveKhafashiSalonMood(khState.phase)

    KhafashiSalonTableShell(
        mood = salonMood,
        modifier = modifier
            .graphicsLayer { translationX = mistakeShakePx }
            .testTag("khafashi_gameplay_screen"),
    ) {
        ConfettiCannonOverlay(
            active = khState.phase == KhafashiPhase.MATCH_FINISHED && animationsEnabled,
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
            val isCompact = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val hPad = if (isCompact) 10.dp else 14.dp
            val vPad = if (isCompact) 6.dp else 8.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad, vertical = vPad),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp),
            ) {
                // Single-row compact brass/walnut Top HUD Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_khafashi_bat_crest),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (isCompact) 24.dp else 28.dp),
                        )
                        KhafashiSalonPill(
                            text = if (isCompact) "خفاشی" else "خفاشی (۱ تا ۲۰)",
                            accentColor = KhafashiSalonPalette.BrassBright,
                            compact = isCompact,
                        )
                        KhafashiSalonPill(
                            text = if (isCompact) {
                                khBidiIsolate("${PersianDigits.format(khState.unlockedMissionsCount)}/${PersianDigits.format(khState.config.difficulty.missionCount)}")
                            } else {
                                "مأموریت: ${khBidiIsolate("${PersianDigits.format(khState.unlockedMissionsCount)} / ${PersianDigits.format(khState.config.difficulty.missionCount)}")} • ${khState.config.difficulty.titleFa}"
                            },
                            accentColor = KhafashiSalonPalette.MoonCyan,
                            compact = isCompact,
                            tabularNums = true,
                            modifier = Modifier.testTag("kh_mission_progress"),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        LocalSessionChatAction.current?.invoke()
                        if (liveRemainingMs != null && khState.phase == KhafashiPhase.COUNTING) {
                            SyncedCountdownPill(
                                remainingMs = liveRemainingMs,
                                urgentThresholdSec = urgentThresholdSec,
                                normalContainerColor = KhafashiSalonPalette.WalnutHud,
                                normalContentColor = KhafashiSalonPalette.BrassBright,
                                unitSuffix = " ث",
                                textStyle = khTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 15.sp, tabularNums = true),
                                testTag = "kh_turn_timer_chip",
                                modifier = Modifier.padding(end = 2.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.lightTap()
                                showRulesModal = true
                            },
                            modifier = Modifier.testTag("khafashi_rules_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "راهنمای خفاشی",
                                tint = KhafashiSalonPalette.BrassBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box {
                            IconButton(
                                onClick = {
                                    haptics.lightTap()
                                    showMenu = true
                                },
                                modifier = Modifier.testTag("kh_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "گزینه‌های مسابقه",
                                    tint = KhafashiSalonPalette.IvoryCream,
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
                                    modifier = Modifier.testTag("kh_propose_early_termination_item"),
                                )
                                DropdownMenuItem(
                                    text = { Text("خروج امن از اتاق") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ExitToApp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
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

                // Shared reusable UI blocks (so both Landscape two-zone and Portrait live inside khafashi_gameplay_list)
                val playersStrip: @Composable () -> Unit = {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kh_players_strip"),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp, Alignment.CenterHorizontally),
                    ) {
                        items(khState.turnOrder, key = { it.value }) { pid ->
                            val participant = khState.participants[pid] ?: return@items
                            val mistakes = khState.mistakesByPlayer[pid] ?: 0
                            val isTurn = khState.currentTurnPlayerId == pid && khState.phase == KhafashiPhase.COUNTING
                            val isLocal = pid == localId
                            val remainingLives = (khState.config.mistakeLimit - mistakes).coerceAtLeast(0)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isTurn) {
                                    Color(0xF0352814)
                                } else {
                                    KhafashiSalonPalette.WalnutCard
                                },
                                border = BorderStroke(
                                    width = if (isTurn) 1.8.dp else 1.dp,
                                    color = if (isTurn) {
                                        KhafashiSalonPalette.BrassBright
                                    } else {
                                        KhafashiSalonPalette.BrassMid.copy(alpha = 0.35f)
                                    },
                                ),
                                modifier = Modifier
                                    .activeTurnGlow(isTurn = isTurn, glowColor = KhafashiAmberAccent, cornerRadius = 14.dp)
                                    .testTag("kh_player_pill_${pid.value}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = if (isCompact) 8.dp else 10.dp,
                                        vertical = if (isCompact) 4.dp else 6.dp,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        PlayerAvatarBadge(
                                            avatarToken = snapshot.participantAvatars[pid]
                                                ?: if (isLocal) snapshot.localAvatarToken else null,
                                            displayName = participant.displayName,
                                            fallbackSeed = pid.value,
                                            size = if (isCompact) 20.dp else 24.dp,
                                            isTurn = isTurn,
                                        )
                                        Text(
                                            text = if (isLocal) "${participant.displayName} (شما)" else participant.displayName,
                                            style = khTightTextStyle(
                                                MaterialTheme.typography.labelLarge,
                                                if (isCompact) 11.sp else 12.sp,
                                                15.sp,
                                            ),
                                            fontWeight = if (isTurn) FontWeight.Black else FontWeight.SemiBold,
                                            color = if (isTurn) KhafashiSalonPalette.BrassBright else KhafashiSalonPalette.IvoryCream,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 104.dp),
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        repeat(khState.config.mistakeLimit) { idx ->
                                            val hasLife = idx < remainingLives
                                            Icon(
                                                imageVector = if (hasLife) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                                contentDescription = null,
                                                modifier = Modifier.size(if (isCompact) 10.dp else 12.dp),
                                                tint = if (hasLife) {
                                                    KhafashiCrimsonMistake
                                                } else {
                                                    KhafashiSalonPalette.TextMuted.copy(alpha = 0.38f)
                                                },
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = khBidiIsolate("${PersianDigits.format(mistakes)}/${PersianDigits.format(khState.config.mistakeLimit)}"),
                                            style = khTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 13.sp, tabularNums = true),
                                            color = KhafashiSalonPalette.TextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val latestRuleCard: @Composable () -> Unit = {
                    val latest = khState.latestVisibleRule
                    KhafashiCardFrame(
                        highlighted = false,
                        accentColor = KhafashiNocturnalPalette.MoonCyan,
                        contentPadding = if (isCompact || isLandscape) 10.dp else 14.dp,
                        compactHeader = isCompact || isLandscape,
                        modifier = Modifier.testTag("kh_latest_rule_card"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 7.dp),
                        ) {
                            Text(
                                text = "آخرین قانون آشکار (قوانین قبلی پنهان‌اند)",
                                style = khTightTextStyle(
                                    MaterialTheme.typography.labelLarge,
                                    if (isCompact) 11.sp else 12.sp,
                                    15.sp,
                                ),
                                color = KhafashiNocturnalPalette.MoonCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            if (latest != null) {
                                if (latest.isInitialSwap) {
                                    Text(
                                        text = "جابه‌جایی دائمی: ${PersianDigits.format(khState.swapNumberA)} ⇄ ${PersianDigits.format(khState.swapNumberB)}",
                                        style = khTightTextStyle(
                                            MaterialTheme.typography.titleMedium,
                                            if (isCompact) 13.sp else 15.sp,
                                            18.sp,
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = KhafashiNocturnalPalette.TextPrimary,
                                    )
                                } else {
                                    // Preserve exact substring: "عدد ۱۵ → ${mission.titleFa}"
                                    Text(
                                        text = "عدد ${PersianDigits.format(latest.targetNumber)} → ${latest.mission?.titleFa.orEmpty()}",
                                        style = khTightTextStyle(
                                            MaterialTheme.typography.titleMedium,
                                            if (isCompact) 13.sp else 15.sp,
                                            18.sp,
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = KhafashiNocturnalPalette.TextPrimary,
                                    )
                                    if (!latest.mission?.instructionFa.isNullOrBlank()) {
                                        Text(
                                            text = latest.mission.instructionFa,
                                            style = khTightTextStyle(
                                                MaterialTheme.typography.bodySmall,
                                                if (isCompact) 11.sp else 12.sp,
                                                16.sp,
                                            ),
                                            color = KhafashiNocturnalPalette.TextMuted,
                                        )
                                    }
                                }
                            }
                            FaceDownMemoryBadge(
                                faceDownCount = khState.faceDownRuleCount,
                                compact = isCompact || isLandscape,
                                modifier = Modifier.testTag("kh_face_down_badge"),
                            )
                        }
                    }
                }

                val countingActionButtons: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BeveledGameButton(
                            text = if (khState.currentStep == KhafashiConstants.MAX_COUNT_STEP) {
                                "ثبت ۲۰!"
                            } else {
                                "درست! / بعدی"
                            },
                            onClick = {
                                haptics.accentPulse()
                                GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                                onCompleteStep(khState.currentStep)
                            },
                            enabled = isMyTurn,
                            icon = Icons.Filled.CheckCircle,
                            topColor = KhafashiSalonPalette.EmeraldTop,
                            bottomLipColor = KhafashiSalonPalette.EmeraldLip,
                            contentColor = Color.White,
                            cornerRadius = 16.dp,
                            lipDepth = if (isCompact) 4.dp else 5.dp,
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 48.dp)
                                .testTag("kh_step_done_button"),
                        )

                        BeveledGameButton(
                            text = "خطا!",
                            onClick = {
                                haptics.accentPulse()
                                GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                                onReportMistake(khState.currentTurnPlayerId)
                            },
                            icon = Icons.Filled.PanTool,
                            topColor = KhafashiSalonPalette.CrimsonTop,
                            bottomLipColor = KhafashiSalonPalette.CrimsonLip,
                            contentColor = Color.White,
                            cornerRadius = 16.dp,
                            lipDepth = if (isCompact) 4.dp else 5.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("kh_report_mistake_button"),
                        )
                    }
                }

                val stepArenaCard: @Composable (includeActions: Boolean) -> Unit = { includeActions ->
                    KhafashiCardFrame(
                        highlighted = isMyTurn,
                        accentColor = if (isMyTurn) KhafashiNocturnalPalette.MoonGold else KhafashiNocturnalPalette.MoonCyan,
                        contentPadding = if (isCompact) 10.dp else if (isLandscape) 12.dp else 16.dp,
                        compactHeader = isCompact || isLandscape,
                        modifier = Modifier.testTag("kh_step_arena_card"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp),
                        ) {
                            Text(
                                text = if (isMyTurn) {
                                    "نوبت شماست! اجرا کن و بزن:"
                                } else {
                                    "نوبت $turnPlayerName — حواست باشه!"
                                },
                                style = khTightTextStyle(
                                    MaterialTheme.typography.titleSmall,
                                    if (isCompact) 12.5.sp else 14.sp,
                                    17.sp,
                                ),
                                color = if (isMyTurn) KhafashiNocturnalPalette.MoonGold else KhafashiNocturnalPalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("kh_turn_banner"),
                            )

                            KhafashiStepMedallion(
                                isMyTurn = isMyTurn,
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = stepPopScale.value
                                        scaleY = stepPopScale.value
                                    }
                                    .testTag("kh_current_step_badge"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = if (isCompact) 22.dp else 32.dp,
                                        vertical = if (isCompact) 8.dp else if (isLandscape) 10.dp else 14.dp,
                                    ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "شماره فعلی",
                                        style = khTightTextStyle(MaterialTheme.typography.labelMedium, 11.sp, 14.sp),
                                        color = KhafashiNocturnalPalette.TextMuted,
                                    )
                                    Text(
                                        text = "${PersianDigits.format(khState.currentStep)} از ${PersianDigits.format(KhafashiConstants.MAX_COUNT_STEP)}",
                                        style = khTightTextStyle(
                                            MaterialTheme.typography.headlineLarge,
                                            if (isCompact) 24.sp else if (isLandscape) 26.sp else 32.sp,
                                            if (isCompact) 28.sp else if (isLandscape) 30.sp else 36.sp,
                                            tabularNums = true,
                                        ),
                                        color = if (isMyTurn) KhafashiNocturnalPalette.MoonGold else KhafashiNocturnalPalette.TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }

                            if (totalTurnTimerMs != null && liveRemainingMs != null) {
                                SyncedCountdownProgressBar(
                                    remainingMs = liveRemainingMs,
                                    totalDurationMs = totalTurnTimerMs,
                                    urgentThresholdSec = urgentThresholdSec,
                                    normalColor = KhafashiNocturnalPalette.MoonGold,
                                    modifier = Modifier.testTag("kh_timer_progress_bar"),
                                )
                            }

                            if (includeActions) {
                                countingActionButtons()
                            }
                        }
                    }
                }

                // Keep khafashi_gameplay_list as the LazyColumn ancestor in BOTH landscape & portrait
                // so every existing performScrollToNode(...) assertion works identically!
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .widthIn(max = if (isLandscape) 1000.dp else 720.dp)
                        .align(Alignment.CenterHorizontally)
                        .testTag("khafashi_gameplay_list"),
                    contentPadding = PaddingValues(bottom = if (isCompact) 6.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp),
                ) {
                    if (room.activeVote?.isOpen == true) {
                        item(key = "kh_early_vote") {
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
                                barHeight = if (isCompact) 5.dp else 7.dp,
                            )
                        }
                    }

                    if (isLandscape && khState.phase == KhafashiPhase.COUNTING) {
                        // Zero-scroll two-zone nocturnal salon desk inside khafashi_gameplay_list
                        item(key = "kh_landscape_counting_desk") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(0.55f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    playersStrip()
                                    stepArenaCard(false)
                                }
                                Column(
                                    modifier = Modifier.weight(0.45f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    latestRuleCard()
                                    countingActionButtons()
                                }
                            }
                        }
                    } else {
                        item(key = "kh_players_strip") {
                            playersStrip()
                        }

                        when (khState.phase) {
                            KhafashiPhase.INITIAL_SWAP_PREVIEW -> {
                                item(key = "kh_initial_swap") {
                                    KhafashiCardFrame(
                                        highlighted = true,
                                        accentColor = KhafashiNocturnalPalette.MoonGold,
                                        contentPadding = if (isCompact) 12.dp else 16.dp,
                                        compactHeader = isCompact || isLandscape,
                                        modifier = Modifier.testTag("kh_initial_swap_card"),
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.SwapHoriz,
                                                    contentDescription = null,
                                                    tint = KhafashiNocturnalPalette.MoonGold,
                                                )
                                                Text(
                                                    text = "جابه‌جایی دائمی اعداد اولیه",
                                                    style = khTightTextStyle(MaterialTheme.typography.titleMedium, if (isCompact) 14.sp else 16.sp, 20.sp),
                                                    fontWeight = FontWeight.Black,
                                                    color = KhafashiNocturnalPalette.TextPrimary,
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.16f),
                                                border = BorderStroke(1.4.dp, khBrassBorderBrush()),
                                            ) {
                                                Text(
                                                    text = khBidiIsolate("${PersianDigits.format(khState.swapNumberA)}  ⇄  ${PersianDigits.format(khState.swapNumberB)}"),
                                                    style = khTightTextStyle(
                                                        MaterialTheme.typography.headlineMedium,
                                                        if (isCompact) 22.sp else 28.sp,
                                                        if (isCompact) 26.sp else 32.sp,
                                                        tabularNums = true,
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = KhafashiNocturnalPalette.MoonGold,
                                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = if (isCompact) 8.dp else 12.dp),
                                                )
                                            }
                                            Text(
                                                text = "به یاد بسپارید: از ابتدا تا پایان بازی، به‌جای عدد ${PersianDigits.format(khState.swapNumberA)} باید بگویید «${PersianDigits.format(khState.swapNumberB)}» و به‌جای ${PersianDigits.format(khState.swapNumberB)} بگویید «${PersianDigits.format(khState.swapNumberA)}»!",
                                                style = khTightTextStyle(MaterialTheme.typography.bodyMedium, if (isCompact) 12.sp else 13.5.sp, 19.sp),
                                                color = KhafashiNocturnalPalette.TextMuted,
                                                textAlign = TextAlign.Center,
                                            )
                                            Text(
                                                text = "شروع‌کننده دور اول: $turnPlayerName",
                                                style = khTightTextStyle(MaterialTheme.typography.labelLarge, 12.5.sp, 16.sp),
                                                color = KhafashiNocturnalPalette.MoonCyan,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            BeveledGameButton(
                                                text = "به خاطر سپردم — شروع شمارش از ۱",
                                                onClick = {
                                                    haptics.accentPulse()
                                                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                                                    onStartCountingRound()
                                                },
                                                icon = Icons.Filled.PlayArrow,
                                                topColor = KhafashiSalonPalette.GoldTop,
                                                bottomLipColor = KhafashiSalonPalette.GoldLip,
                                                contentColor = Color(0xFF1A1107),
                                                cornerRadius = 16.dp,
                                                lipDepth = 5.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 50.dp)
                                                    .testTag("kh_start_counting_button"),
                                            )
                                        }
                                    }
                                }
                            }

                            KhafashiPhase.NEW_RULE_REVEAL -> {
                                val newestMission = khState.latestVisibleRule
                                item(key = "kh_new_rule_reveal") {
                                    var ruleFlipped by remember(newestMission?.targetNumber, khState.unlockedMissionsCount) {
                                        mutableStateOf(!animationsEnabled)
                                    }
                                    LaunchedEffect(newestMission?.targetNumber, khState.unlockedMissionsCount, animationsEnabled) {
                                        if (!ruleFlipped) ruleFlipped = true
                                    }
                                    Card3DFlip(
                                        isFaceUp = ruleFlipped,
                                        flipDurationMs = if (!animationsEnabled) 0 else 520,
                                        backContent = {
                                            KhafashiCardFrame(
                                                highlighted = true,
                                                accentColor = KhafashiNocturnalPalette.MoonGold,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 120.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.ic_khafashi_bat_crest),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.size(64.dp),
                                                    )
                                                }
                                            }
                                        },
                                        frontContent = {
                                            KhafashiCardFrame(
                                                highlighted = true,
                                                accentColor = KhafashiNocturnalPalette.MoonGold,
                                                contentPadding = if (isCompact) 12.dp else 16.dp,
                                                compactHeader = isCompact || isLandscape,
                                                modifier = Modifier.testTag("kh_new_rule_card"),
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                                                ) {
                                                    GameMomentBanner(
                                                        titleFa = "آفرین! یک جنگولک تازه باز شد",
                                                        subtitleFa = "قانون جدید را به حافظه بسپارید.",
                                                        icon = Icons.Filled.AutoAwesome,
                                                        accentColor = KhafashiNocturnalPalette.MoonGold,
                                                    )
                                                    if (newestMission != null) {
                                                        Surface(
                                                            shape = RoundedCornerShape(16.dp),
                                                            color = KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.14f),
                                                            border = BorderStroke(1.2.dp, khBrassBorderBrush()),
                                                            modifier = Modifier.fillMaxWidth(),
                                                        ) {
                                                            Column(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(12.dp),
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                            ) {
                                                                Text(
                                                                    text = "روی عدد ${PersianDigits.format(newestMission.targetNumber)}:",
                                                                    style = khTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 16.sp),
                                                                    color = KhafashiNocturnalPalette.MoonGold,
                                                                )
                                                                Text(
                                                                    text = newestMission.mission?.titleFa.orEmpty(),
                                                                    style = khTightTextStyle(MaterialTheme.typography.headlineSmall, 18.sp, 23.sp),
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = KhafashiNocturnalPalette.TextPrimary,
                                                                    textAlign = TextAlign.Center,
                                                                )
                                                                Text(
                                                                    text = newestMission.mission?.instructionFa.orEmpty(),
                                                                    style = khTightTextStyle(MaterialTheme.typography.bodyMedium, 12.5.sp, 18.sp),
                                                                    color = KhafashiNocturnalPalette.TextMuted,
                                                                    textAlign = TextAlign.Center,
                                                                )
                                                            }
                                                        }
                                                    }
                                                    FaceDownMemoryBadge(
                                                        faceDownCount = khState.faceDownRuleCount,
                                                        compact = isCompact,
                                                        modifier = Modifier.testTag("kh_face_down_badge"),
                                                    )
                                                    Text(
                                                        text = "شروع‌کننده دور بعدی: $turnPlayerName",
                                                        style = khTightTextStyle(MaterialTheme.typography.labelLarge, 12.5.sp, 16.sp),
                                                        color = KhafashiNocturnalPalette.MoonCyan,
                                                    )
                                                    BeveledGameButton(
                                                        text = "آغاز شمارش جدید (از ۱)",
                                                        onClick = {
                                                            haptics.accentPulse()
                                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                                            onAcknowledgeNewRule()
                                                        },
                                                        icon = Icons.Filled.PlayArrow,
                                                        topColor = KhafashiSalonPalette.EmeraldTop,
                                                        bottomLipColor = KhafashiSalonPalette.EmeraldLip,
                                                        contentColor = Color.White,
                                                        cornerRadius = 16.dp,
                                                        lipDepth = 5.dp,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 50.dp)
                                                            .testTag("kh_ack_new_rule_button"),
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }
                            }

                            KhafashiPhase.COUNTING -> {
                                item(key = "kh_step_arena") {
                                    stepArenaCard(true)
                                }
                                item(key = "kh_latest_visible_rule") {
                                    latestRuleCard()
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
                                        contentPadding = if (isCompact) 10.dp else 12.dp,
                                        compactHeader = isCompact || isLandscape,
                                        modifier = Modifier.testTag("kh_mistake_review_card"),
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            GameMomentBanner(
                                                titleFa = "داوری خطا در شماره ${PersianDigits.format(step)}",
                                                subtitleFa = "بررسی صحت اجرای قانون",
                                                icon = Icons.Filled.Gavel,
                                                accentColor = KhafashiCrimsonMistake,
                                            )
                                            Text(
                                                text = "بازیکن: $accusedName • ${pending?.reason?.titleFa.orEmpty()}" +
                                                    if (reporterName != null) " (گزارش: $reporterName)" else "",
                                                style = khTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 18.sp),
                                                color = KhafashiNocturnalPalette.TextPrimary,
                                                modifier = Modifier.testTag("kh_accused_player_text"),
                                            )

                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("kh_expected_rule_box"),
                                                shape = RoundedCornerShape(14.dp),
                                                color = KhafashiNocturnalPalette.SlateBottom.copy(alpha = 0.88f),
                                                border = BorderStroke(1.dp, KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.45f)),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Text(
                                                        text = "پاسخ دقیق مورد انتظار در شماره ${PersianDigits.format(step)}:",
                                                        style = khTightTextStyle(MaterialTheme.typography.labelMedium, 11.5.sp, 15.sp),
                                                        color = KhafashiNocturnalPalette.MoonGold,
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
                                                        style = khTightTextStyle(MaterialTheme.typography.titleSmall, 13.5.sp, 19.sp),
                                                        fontWeight = FontWeight.Bold,
                                                        color = KhafashiNocturnalPalette.TextPrimary,
                                                    )
                                                }
                                            }

                                            Surface(
                                                onClick = {
                                                    haptics.lightTap()
                                                    expandRefereeRules = !expandRefereeRules
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = KhafashiSalonPalette.WalnutInner,
                                                border = BorderStroke(1.dp, KhafashiSalonPalette.BrassMid.copy(alpha = 0.42f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("kh_referee_rules_toggle"),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                ) {
                                                    Text(
                                                        text = "فهرست همه قوانین فعال (برای داوری)",
                                                        style = khTightTextStyle(MaterialTheme.typography.labelLarge, 12.5.sp, 16.sp),
                                                        fontWeight = FontWeight.Bold,
                                                        color = KhafashiSalonPalette.BrassBright,
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(
                                                        imageVector = if (expandRefereeRules) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                                        contentDescription = null,
                                                        tint = KhafashiSalonPalette.BrassBright,
                                                    )
                                                }
                                            }

                                            if (expandRefereeRules) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("kh_referee_rules_list"),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Text(
                                                        text = "• جابه‌جایی دائمی: ${PersianDigits.format(khState.swapNumberA)} ⇄ ${PersianDigits.format(khState.swapNumberB)}",
                                                        style = khTightTextStyle(MaterialTheme.typography.bodySmall, 12.sp, 16.sp),
                                                        color = KhafashiNocturnalPalette.TextMuted,
                                                    )
                                                    khState.unlockedMissionRules.forEach { rule ->
                                                        Text(
                                                            text = "• عدد ${PersianDigits.format(rule.targetNumber)} → ${rule.mission?.titleFa.orEmpty()}",
                                                            style = khTightTextStyle(MaterialTheme.typography.bodySmall, 12.sp, 16.sp),
                                                            color = KhafashiNocturnalPalette.TextMuted,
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
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        BeveledGameButton(
                                            text = "تأیید اشتباه (+۱ خطا)",
                                            onClick = {
                                                haptics.accentPulse()
                                                GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                                                onConfirmMistake()
                                            },
                                            topColor = KhafashiSalonPalette.CrimsonTop,
                                            bottomLipColor = KhafashiSalonPalette.CrimsonLip,
                                            contentColor = Color.White,
                                            cornerRadius = 14.dp,
                                            lipDepth = 4.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("kh_confirm_mistake_button"),
                                        )
                                        BeveledGameButton(
                                            text = "درست بود! ادامه",
                                            onClick = {
                                                haptics.lightTap()
                                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                                onDismissMistake()
                                            },
                                            topColor = KhafashiSalonPalette.EmeraldTop,
                                            bottomLipColor = KhafashiSalonPalette.EmeraldLip,
                                            contentColor = Color.White,
                                            cornerRadius = 14.dp,
                                            lipDepth = 4.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("kh_dismiss_mistake_button"),
                                        )
                                    }
                                }
                            }

                            KhafashiPhase.MATCH_FINISHED -> Unit
                        }
                    }

                    item(key = "kh_bottom_pad") {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }

            if (showRulesModal) {
                KhafashiRulesModal(onDismiss = { showRulesModal = false })
            }

            if (showLeaveDialog) {
                KhafashiLeaveConfirmOverlay(
                    onConfirm = {
                        showLeaveDialog = false
                        onRequestLeaveRoom()
                    },
                    onDismiss = { showLeaveDialog = false },
                )
            }
        }
        AnimatedVisibility(
            visible = ruleCeremonyBanner != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                .zIndex(18f),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = KhafashiSalonPalette.RevealMid.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, KhafashiSalonPalette.BrassBright),
                modifier = Modifier.testTag("khafashi_ceremony_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_khafashi_bat_crest),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = ruleCeremonyBanner?.second.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = KhafashiSalonPalette.BrassBright,
                        maxLines = 1,
                    )
                }
            }
        }
        RadialBurstEffectOverlay(
            triggerKey = mistakeTrigger,
            colors = listOf(KhafashiCrimsonMistake, KhafashiAmberAccent),
        )
    }
}

@Composable
private fun FaceDownMemoryBadge(
    faceDownCount: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = KhafashiNocturnalPalette.SlateBottom.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, KhafashiNocturnalPalette.MoonCyan.copy(alpha = 0.34f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (faceDownCount > 0) {
                KhafashiFaceDownCardStack(faceDownCount = faceDownCount)
            } else {
                Icon(
                    imageVector = Icons.Filled.VisibilityOff,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = KhafashiNocturnalPalette.MoonCyan,
                )
            }
            Text(
                text = if (faceDownCount > 0) {
                    "${PersianDigits.format(faceDownCount)} قانون قبلی پنهان (رو به پایین) شده‌اند — با حافظه به یاد بیار!"
                } else {
                    "هنوز قانون پنهانی وجود ندارد — با پیشرفت دورها قوانین قبلی پنهان می‌شوند."
                },
                style = khTightTextStyle(
                    MaterialTheme.typography.bodySmall,
                    if (compact) 11.sp else 12.sp,
                    if (compact) 15.sp else 16.sp,
                ),
                color = KhafashiNocturnalPalette.TextMuted,
            )
        }
    }
}
