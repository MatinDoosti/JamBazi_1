package com.example.ui.pantomime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimePhase
import com.example.game.pantomime.PantomimeState
import com.example.game.pantomime.PantomimeTurnOutcome
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer

/**
 * صفحه جامع ۶ مرحله‌ای بازی «پانتومیم» — نسخه صحنه تئاتر چوب گردو و مخمل زرشکی،
 * ضد-افشای واژه (Pass-and-Play و LAN)، و سازگار با نمایشگرهای افقی ۸۴۴×۳۹۰ و فشرده ۳۲۰×۴۷۰ در جهت RTL.
 */
@Composable
fun PantomimeGameplayScreen(
    state: PantomimeState,
    localPlayerId: PlayerId,
    isSharedDevice: Boolean,
    logicalNowMs: Long,
    onAssignTeam: (PlayerId, String) -> Unit = { _, _ -> },
    onChangeTeamCount: (Int) -> Unit = {},
    onStartMatch: () -> Unit = {},
    onSelectCategoryAndDifficulty: (PantomimeCategory, PantomimeDifficulty) -> Unit = { _, _ -> },
    onSwapWord: () -> Unit = {},
    onStartActingTimer: () -> Unit = {},
    onMarkGuessed: () -> Unit = {},
    onRecordFoul: () -> Unit = {},
    onSkipTurn: () -> Unit = {},
    onNextTurn: () -> Unit = {},
    onRematch: () -> Unit = {},
    onExit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animSpeed = LocalGameAnimationSpeed.current

    val isLocalActor = isSharedDevice || (state.activeActorPlayerId != null && state.activeActorPlayerId == localPlayerId)
    val actorName = state.activeActorPlayerId?.let { state.seats[it]?.displayName } ?: "اجراکننده"
    val remainingSec = state.remainingTurnSeconds(logicalNowMs)
    val isFinished = state.phase == PantomimePhase.MATCH_FINISHED
    var showRulesModal by remember { mutableStateOf(false) }

    val mood = resolvePantomimeStageMood(
        phase = state.phase,
        remainingSeconds = remainingSec,
        lastOutcome = state.lastTurnRecord?.outcome
    )

    val scope = rememberCoroutineScope()
    val foulShake = remember { Animatable(0f) }
    var ceremonyBanner by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var ceremonySeq by remember { mutableIntStateOf(0) }

    fun triggerFoulShake() {
        if (!animationsEnabled || GamePacingConfig.instantForTests) return
        scope.launch {
            foulShake.snapTo(0f)
            foulShake.animateTo(
                targetValue = 1f,
                animationSpec = tween(animSpeed.scaleDurationMs(320).coerceAtLeast(90))
            )
            foulShake.snapTo(0f)
        }
    }

    // Haptics + SFX on major state transitions
    LaunchedEffect(state.phase, state.turnNumber) {
        when (state.phase) {
            PantomimePhase.MATCH_FINISHED -> {
                haptics.accentPulse()
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
            }
            PantomimePhase.TURN_SUMMARY -> {
                haptics.accentPulse()
                val rec = state.lastTurnRecord
                when (rec?.outcome) {
                    PantomimeTurnOutcome.GUESSED_CORRECT -> {
                        if (!GamePacingConfig.instantForTests && animationsEnabled) {
                            ceremonyBanner = (++ceremonySeq) to "حدس درست! +${PersianDigits.format(rec.pointsAwarded)} امتیاز"
                        }
                    }
                    PantomimeTurnOutcome.FAILED_FOULS,
                    PantomimeTurnOutcome.TIME_EXPIRED -> triggerFoulShake()
                    else -> Unit
                }
            }
            else -> Unit
        }
    }

    LaunchedEffect(ceremonyBanner?.first, animSpeed) {
        val id = ceremonyBanner?.first ?: return@LaunchedEffect
        if (GamePacingConfig.instantForTests || !animationsEnabled) {
            ceremonyBanner = null
            return@LaunchedEffect
        }
        delay(animSpeed.scaleDurationMs(1400).toLong().coerceAtLeast(400L))
        if (ceremonyBanner?.first == id) {
            ceremonyBanner = null
        }
    }

    // Low-time warning pulse at 10s mark
    var warnedLowTimeTurn by remember { mutableStateOf(-1) }
    LaunchedEffect(state.phase, state.turnNumber, remainingSec) {
        if (state.phase == PantomimePhase.ACTING_LIVE &&
            remainingSec != null &&
            remainingSec <= 10 &&
            remainingSec > 0 &&
            warnedLowTimeTurn != state.turnNumber
        ) {
            warnedLowTimeTurn = state.turnNumber
            haptics.accentPulse()
        }
    }

    PantomimeStageTableShell(
        mood = mood,
        modifier = modifier.testTag("pantomime_gameplay_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = foulShake.value
                    translationX = if (t > 0f && t < 1f) {
                        sin(t * 28f) * (1f - t) * 3.dp.toPx()
                    } else {
                        0f
                    }
                }
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val useCompactChrome = isLandscape || isCompactPortrait

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (useCompactChrome) 4.dp else 8.dp)
            ) {
                if (state.phase != PantomimePhase.MATCH_FINISHED) {
                    PantomimeTopHudBar(
                        state = state,
                        actorName = actorName,
                        remainingSec = remainingSec,
                        isCompact = useCompactChrome,
                        onOpenRules = {
                            haptics.lightTap()
                            showRulesModal = true
                        },
                        onExit = {
                            haptics.lightTap()
                            onExit()
                        }
                    )
                }

                when (state.phase) {
                    PantomimePhase.TEAM_SETUP -> PantomimeTeamSetupSection(
                        state = state,
                        isLandscape = isLandscape,
                        isCompact = isCompactPortrait,
                        onAssignTeam = { pid, teamId ->
                            haptics.lightTap()
                            onAssignTeam(pid, teamId)
                        },
                        onChangeTeamCount = { count ->
                            haptics.lightTap()
                            onChangeTeamCount(count)
                        },
                        onStartMatch = {
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            onStartMatch()
                        }
                    )

                    PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY -> PantomimePickSection(
                        state = state,
                        actorName = actorName,
                        isLocalActor = isLocalActor,
                        isLandscape = isLandscape,
                        isCompact = isCompactPortrait,
                        onLightTap = { haptics.lightTap() },
                        onSelectCategoryAndDifficulty = { cat, diff ->
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            onSelectCategoryAndDifficulty(cat, diff)
                        }
                    )

                    PantomimePhase.ACTOR_PREVIEW -> PantomimeActorPreviewSection(
                        state = state,
                        actorName = actorName,
                        isLocalActor = isLocalActor,
                        isLandscape = isLandscape,
                        isCompact = isCompactPortrait,
                        onSwapWord = {
                            haptics.lightTap()
                            onSwapWord()
                        },
                        onStartActingTimer = {
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            onStartActingTimer()
                        }
                    )

                    PantomimePhase.ACTING_LIVE -> PantomimeActingLiveSection(
                        state = state,
                        actorName = actorName,
                        isSharedDevice = isSharedDevice,
                        isLocalActor = isLocalActor,
                        logicalNowMs = logicalNowMs,
                        isLandscape = isLandscape,
                        isCompact = isCompactPortrait,
                        animationsEnabled = animationsEnabled,
                        flipDurationMs = if (!animationsEnabled) 0 else animSpeed.scaleDurationMs(480),
                        onPeekToggle = { haptics.lightTap() },
                        onMarkGuessed = {
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                            onMarkGuessed()
                        },
                        onRecordFoul = {
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                            triggerFoulShake()
                            onRecordFoul()
                        },
                        onSkipTurn = {
                            haptics.lightTap()
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            onSkipTurn()
                        }
                    )

                    PantomimePhase.TURN_SUMMARY -> PantomimeTurnSummarySection(
                        state = state,
                        isLandscape = isLandscape,
                        isCompact = isCompactPortrait,
                        animationsEnabled = animationsEnabled,
                        onNextTurn = {
                            haptics.lightTap()
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            onNextTurn()
                        }
                    )

                    PantomimePhase.MATCH_FINISHED -> PantomimeFinishedSection(
                        state = state,
                        isLandscape = isLandscape,
                        isCompact = isCompactPortrait,
                        onRematch = {
                            haptics.lightTap()
                            onRematch()
                        },
                        onExit = {
                            haptics.lightTap()
                            onExit()
                        }
                    )
                }
            }
        }

        if (showRulesModal) {
            PantomimeRulesModal(
                state = state,
                onDismiss = {
                    haptics.lightTap()
                    showRulesModal = false
                }
            )
        }

        AnimatedVisibility(
            visible = ceremonyBanner != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                .zIndex(18f)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = PantomimeStagePalette.EmeraldDeep.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, PantomimeStagePalette.BrassBright),
                modifier = Modifier.testTag("pantomime_ceremony_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_pantomime_clap_burst),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = ceremonyBanner?.second.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }

        if (isFinished && animationsEnabled) {
            ConfettiCannonOverlay(
                active = true,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(20f)
            )
        }
    }
}

@Composable
private fun PantomimeTopHudBar(
    state: PantomimeState,
    actorName: String,
    remainingSec: Int?,
    isCompact: Boolean,
    onOpenRules: () -> Unit,
    onExit: () -> Unit,
) {
    val activeTeam = state.activeTeam
    val teamAccent = PantomimePalette.teamColor(activeTeam?.colorToken ?: "gold")
    val roundLabel = if (state.phase == PantomimePhase.TEAM_SETUP) {
        "چیدمان"
    } else {
        pmBidiIsolate("${PersianDigits.format(state.roundNumber.coerceAtMost(state.config.roundsPerTeam))} / ${PersianDigits.format(state.config.roundsPerTeam)}")
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PantomimeStagePalette.WalnutCard,
        border = BorderStroke(1.2.dp, pmBrassBorderBrush()),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Unsized M3 IconButton (>= 48.dp touch target)
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("pantomime_exit_top_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "خروج",
                    tint = PantomimeStagePalette.BrassBright,
                    modifier = Modifier.size(if (isCompact) 20.dp else 22.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PantomimeStagePalette.CurtainCenter,
                border = BorderStroke(1.dp, PantomimeStagePalette.BrassMid.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_pantomime_stage_mask),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = roundLabel,
                        style = pmTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 13.sp, tabularNums = true),
                        fontWeight = FontWeight.ExtraBold,
                        color = PantomimeStagePalette.BrassBright
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (activeTeam != null && state.phase != PantomimePhase.TEAM_SETUP) {
                    Text(
                        text = pmTeamCrestGlyph(activeTeam.colorToken),
                        style = pmTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 13.sp),
                        color = teamAccent
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = if (state.phase == PantomimePhase.TEAM_SETUP) {
                        "پانتومیم تیمی"
                    } else {
                        "${activeTeam?.nameFa.orEmpty()} • $actorName"
                    },
                    style = pmTightTextStyle(
                        MaterialTheme.typography.labelMedium,
                        if (isCompact) 11.sp else 12.5.sp,
                        15.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = PantomimeStagePalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            if (remainingSec != null) {
                val urgent = remainingSec <= 10
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (urgent) PantomimeStagePalette.RubyDeep else PantomimeStagePalette.ObsidianDeck,
                    border = BorderStroke(
                        1.dp,
                        if (urgent) PantomimeStagePalette.RubyBright else PantomimeStagePalette.BrassBright.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = pmBidiIsolate("${PersianDigits.format(remainingSec)}ث"),
                        style = pmTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 13.sp, tabularNums = true),
                        fontWeight = FontWeight.Black,
                        color = if (urgent) PantomimeStagePalette.IvoryCream else PantomimeStagePalette.BrassBright,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Unsized M3 IconButton (>= 48.dp touch target)
            IconButton(
                onClick = onOpenRules,
                modifier = Modifier.testTag("pantomime_rules_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = "راهنمای قوانین پانتومیم",
                    tint = PantomimeStagePalette.BrassBright,
                    modifier = Modifier.size(if (isCompact) 20.dp else 22.dp)
                )
            }
        }
    }
}

@Composable
private fun PantomimeRulesModal(
    state: PantomimeState,
    onDismiss: () -> Unit,
) {
    PantomimeSiblingModalOverlay(
        onDismiss = onDismiss,
        maxWidth = 420.dp,
        maxHeight = 320.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("pantomime_rules_modal"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "قوانین اجرای پانتومیم",
                    style = pmTightTextStyle(MaterialTheme.typography.titleMedium, 16.sp, 20.sp),
                    fontWeight = FontWeight.Black,
                    color = PantomimeStagePalette.BrassBright
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "بستن",
                        tint = PantomimeStagePalette.IvoryCream
                    )
                }
            }
            Text(
                text = "• اجراکننده فقط با زبان بدن و اشاره کلمه را نشان می‌دهد؛ صحبت کردن، لب‌زدن یا اشاره به حروف خطا است.",
                style = pmTightTextStyle(MaterialTheme.typography.bodySmall, 12.5.sp, 18.sp),
                color = PantomimeStagePalette.IvoryCream
            )
            Text(
                text = "• سقف خطا در هر نوبت: ${pmBidiIsolate(PersianDigits.format(state.config.maxFoulsPerTurn))} خطا.",
                style = pmTightTextStyle(MaterialTheme.typography.bodySmall, 12.5.sp, 18.sp, tabularNums = true),
                color = PantomimeStagePalette.TextMutedWarm
            )
            Text(
                text = "• تعویض کلمه قبل از شروع تایمر: ${if (state.config.allowOneWordSwap) "۱ فرصت در هر نوبت" else "غیرفعال"}.",
                style = pmTightTextStyle(MaterialTheme.typography.bodySmall, 12.5.sp, 18.sp),
                color = PantomimeStagePalette.TextMutedWarm
            )
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PantomimeStagePalette.BrassBright,
                    contentColor = PantomimeStagePalette.WalnutDeep
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("متوجه شدم", fontWeight = FontWeight.Black)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantomimeTeamSetupSection(
    state: PantomimeState,
    isLandscape: Boolean,
    isCompact: Boolean,
    onAssignTeam: (PlayerId, String) -> Unit,
    onChangeTeamCount: (Int) -> Unit,
    onStartMatch: () -> Unit
) {
    val activePlayersCount = state.seats.values.count { it.isActive }
    val allTeamsHaveTwo = state.teams.size >= PantomimeConstants.MIN_TEAMS &&
        state.teams.all { team -> team.memberPlayerIds.count { state.seats[it]?.isActive == true } >= 2 }

    val setupHeader: @Composable () -> Unit = {
        TheaterSpotlightCard(compact = isLandscape || isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 6.dp else 10.dp)) {
                Text(
                    text = "چیدمان تیم‌های پانتومیم",
                    style = pmTightTextStyle(
                        MaterialTheme.typography.headlineSmall,
                        if (isLandscape || isCompact) 16.sp else 20.sp,
                        if (isLandscape || isCompact) 20.sp else 25.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = PantomimeStagePalette.IvoryCream
                )
                Text(
                    text = "هر تیم حداقل ۲ بازیکن دارد. روی نام هر بازیکن بزنید تا به تیم بعدی منتقل شود.",
                    style = pmTightTextStyle(
                        MaterialTheme.typography.bodySmall,
                        if (isLandscape || isCompact) 11.sp else 12.5.sp,
                        if (isLandscape || isCompact) 15.sp else 18.sp
                    ),
                    color = PantomimeStagePalette.TextMutedWarm
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "تعداد تیم:",
                        style = pmTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 15.sp),
                        color = PantomimeStagePalette.BrassBright
                    )
                    (PantomimeConstants.MIN_TEAMS..PantomimeConstants.MAX_TEAMS).forEach { count ->
                        val supported = activePlayersCount >= count * 2
                        FilterChip(
                            selected = state.teams.size == count,
                            onClick = { if (supported) onChangeTeamCount(count) },
                            enabled = supported,
                            label = {
                                Text(
                                    text = "${pmBidiIsolate(PersianDigits.format(count))} تیم",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PantomimeStagePalette.BrassBright,
                                selectedLabelColor = PantomimeStagePalette.WalnutDeep,
                                labelColor = PantomimeStagePalette.IvoryCream
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pantomime_team_count_$count")
                        )
                    }
                }
            }
        }
    }

    val startButton: @Composable () -> Unit = {
        BeveledGameButton(
            text = "شروع مسابقه پانتومیم",
            onClick = onStartMatch,
            enabled = allTeamsHaveTwo,
            icon = Icons.Filled.PlayArrow,
            topColor = PantomimeStagePalette.BrassBright,
            bottomLipColor = PantomimeStagePalette.BrassDeep,
            contentColor = PantomimeStagePalette.WalnutDeep,
            cornerRadius = 16.dp,
            lipDepth = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("pantomime_start_match_button")
        )
    }

    val teamCards: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 6.dp else 10.dp)) {
            state.teams.forEachIndexed { idx, team ->
                val accent = PantomimePalette.teamColor(team.colorToken)
                val nextTeam = state.teams[(idx + 1) % state.teams.size]
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = PantomimeStagePalette.WalnutCard,
                    border = BorderStroke(1.3.dp, accent.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(if (isLandscape || isCompact) 8.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                Text(
                                    text = pmTeamCrestGlyph(team.colorToken),
                                    style = pmTightTextStyle(MaterialTheme.typography.labelMedium, 12.sp, 14.sp),
                                    color = accent
                                )
                                Text(
                                    text = team.nameFa,
                                    style = pmTightTextStyle(
                                        MaterialTheme.typography.titleSmall,
                                        if (isLandscape || isCompact) 13.sp else 15.sp,
                                        18.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = PantomimeStagePalette.IvoryCream
                                )
                            }
                            Text(
                                text = "${pmBidiIsolate(PersianDigits.format(team.memberPlayerIds.size))} نفر",
                                style = pmTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 14.sp, tabularNums = true),
                                color = if (team.memberPlayerIds.size >= 2) {
                                    PantomimeStagePalette.TextMutedWarm
                                } else {
                                    PantomimeStagePalette.RubyBright
                                }
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            team.memberPlayerIds.forEach { pid ->
                                val seat = state.seats[pid] ?: return@forEach
                                Surface(
                                    onClick = { onAssignTeam(pid, nextTeam.teamId) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = accent.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pantomime_player_chip_${pid.value}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = seat.displayName,
                                            style = pmTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 15.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = PantomimeStagePalette.IvoryCream
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = "انتقال به تیم دیگر",
                                            tint = PantomimeStagePalette.TextMutedWarm,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(0.46f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                setupHeader()
                startButton()
            }
            Column(modifier = Modifier.weight(0.54f)) {
                teamCards()
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)) {
            setupHeader()
            teamCards()
            startButton()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantomimePickSection(
    state: PantomimeState,
    actorName: String,
    isLocalActor: Boolean,
    isLandscape: Boolean,
    isCompact: Boolean,
    onLightTap: () -> Unit,
    onSelectCategoryAndDifficulty: (PantomimeCategory, PantomimeDifficulty) -> Unit
) {
    val enabledCategories = remember(state.config.enabledCategories) {
        PantomimeCategory.entries.filter { it in state.config.enabledCategories }
    }
    var selectedCategory by remember(state.turnNumber) {
        mutableStateOf(state.selectedCategory ?: enabledCategories.firstOrNull() ?: PantomimeCategory.GENERAL_OBJECTS)
    }
    var selectedDifficulty by remember(state.turnNumber) {
        mutableStateOf(state.selectedDifficulty ?: PantomimeDifficulty.MEDIUM)
    }
    val activeTeam = state.activeTeam
    val teamAccent = PantomimePalette.teamColor(activeTeam?.colorToken ?: "gold")

    val stageBanner: @Composable () -> Unit = {
        TheaterSpotlightCard(highlightColor = teamAccent, compact = isLandscape || isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 4.dp else 6.dp)) {
                Text(
                    text = "نوبت ${activeTeam?.nameFa ?: "تیم فعال"} • اجراکننده: $actorName",
                    style = pmTightTextStyle(
                        MaterialTheme.typography.titleMedium,
                        if (isLandscape || isCompact) 13.5.sp else 16.sp,
                        if (isLandscape || isCompact) 17.sp else 21.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = PantomimeStagePalette.IvoryCream
                )
                Text(
                    text = if (isLocalActor) {
                        "دسته‌بندی و سطح امتیاز واژه این نوبت را انتخاب کنید."
                    } else {
                        "منتظر بمانید تا $actorName دسته و سطح سختی را انتخاب کند..."
                    },
                    style = pmTightTextStyle(
                        MaterialTheme.typography.bodySmall,
                        if (isLandscape || isCompact) 11.sp else 12.5.sp,
                        if (isLandscape || isCompact) 14.sp else 17.sp
                    ),
                    color = PantomimeStagePalette.TextMutedWarm
                )
            }
        }
    }

    val categoryPanel: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = PantomimeStagePalette.WalnutCard,
            border = BorderStroke(1.2.dp, PantomimePalette.VelvetBorder)
        ) {
            Column(
                modifier = Modifier.padding(if (isLandscape || isCompact) 8.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 4.dp else 8.dp)
            ) {
                Text(
                    text = "۱. انتخاب دسته‌بندی",
                    style = pmTightTextStyle(MaterialTheme.typography.titleSmall, if (isCompact) 11.5.sp else 13.sp, 16.sp),
                    fontWeight = FontWeight.Bold,
                    color = PantomimeStagePalette.BrassBright
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    enabledCategories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onLightTap()
                                selectedCategory = cat
                            },
                            label = {
                                Text(
                                    text = cat.labelFa,
                                    style = pmTightTextStyle(
                                        MaterialTheme.typography.labelMedium,
                                        if (isCompact) 10.sp else 11.5.sp,
                                        14.sp
                                    ),
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PantomimeStagePalette.BrassBright,
                                selectedLabelColor = PantomimeStagePalette.WalnutDeep,
                                labelColor = PantomimeStagePalette.IvoryCream
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pantomime_category_${cat.wireCode}")
                        )
                    }
                }
            }
        }
    }

    val difficultyPanel: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = PantomimeStagePalette.WalnutCard,
            border = BorderStroke(1.2.dp, PantomimePalette.VelvetBorder)
        ) {
            Column(
                modifier = Modifier.padding(if (isLandscape || isCompact) 8.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 4.dp else 8.dp)
            ) {
                Text(
                    text = "۲. انتخاب سختی و امتیاز",
                    style = pmTightTextStyle(MaterialTheme.typography.titleSmall, if (isCompact) 11.5.sp else 13.sp, 16.sp),
                    fontWeight = FontWeight.Bold,
                    color = PantomimeStagePalette.BrassBright
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PantomimeDifficulty.entries.forEach { diff ->
                        val isSelected = selectedDifficulty == diff
                        val accent = PantomimePalette.difficultyColor(diff)
                        val durationSec = state.config.durationSecFor(diff)
                        Surface(
                            onClick = {
                                onLightTap()
                                selectedDifficulty = diff
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) accent.copy(alpha = 0.28f) else PantomimeStagePalette.ObsidianDeck,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) accent else PantomimeStagePalette.BrassMid.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (isLandscape || isCompact) 58.dp else 72.dp)
                                .testTag("pantomime_difficulty_${diff.wireCode}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = if (isCompact) 5.dp else 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                            ) {
                                Text(
                                    text = diff.labelFa,
                                    style = pmTightTextStyle(
                                        MaterialTheme.typography.titleSmall,
                                        if (isCompact) 12.sp else 13.5.sp,
                                        16.sp
                                    ),
                                    fontWeight = FontWeight.Black,
                                    color = PantomimeStagePalette.IvoryCream
                                )
                                Text(
                                    text = "${pmBidiIsolate("+${PersianDigits.format(diff.points)}")} امتیاز",
                                    style = pmTightTextStyle(
                                        MaterialTheme.typography.labelLarge,
                                        if (isCompact) 10.5.sp else 12.sp,
                                        14.sp,
                                        tabularNums = true
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = "${pmBidiIsolate(PersianDigits.format(durationSec))}ث",
                                    style = pmTightTextStyle(
                                        MaterialTheme.typography.labelSmall,
                                        10.sp,
                                        12.sp,
                                        tabularNums = true
                                    ),
                                    color = PantomimeStagePalette.TextMutedWarm
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val confirmButton: @Composable () -> Unit = {
        BeveledGameButton(
            text = "دریافت واژه مخفی",
            onClick = { onSelectCategoryAndDifficulty(selectedCategory, selectedDifficulty) },
            icon = Icons.Filled.Visibility,
            topColor = PantomimeStagePalette.BrassBright,
            bottomLipColor = PantomimeStagePalette.BrassDeep,
            contentColor = PantomimeStagePalette.WalnutDeep,
            cornerRadius = 16.dp,
            lipDepth = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("pantomime_confirm_pick_button")
        )
    }

    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(0.50f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stageBanner()
                if (isLocalActor) {
                    categoryPanel()
                }
            }
            Column(
                modifier = Modifier.weight(0.50f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PantomimeScoreboardBar(
                    teams = state.teams,
                    activeTeamIndex = state.activeTeamIndex,
                    roundNumber = state.roundNumber,
                    totalRounds = state.config.roundsPerTeam,
                    compact = true,
                    showRoundHeader = false
                )
                if (isLocalActor) {
                    difficultyPanel()
                    confirmButton()
                } else {
                    TheaterMaskedWordCard(
                        subtitleFa = "$actorName در حال انتخاب موضوع و امتیاز است...",
                        category = null,
                        difficulty = selectedDifficulty,
                        compact = true
                    )
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 10.dp)) {
            PantomimeScoreboardBar(
                teams = state.teams,
                activeTeamIndex = state.activeTeamIndex,
                roundNumber = state.roundNumber,
                totalRounds = state.config.roundsPerTeam,
                compact = isCompact,
                showRoundHeader = !isCompact
            )
            stageBanner()
            if (isLocalActor) {
                categoryPanel()
                difficultyPanel()
                confirmButton()
            }
        }
    }
}

@Composable
private fun PantomimeActorPreviewSection(
    state: PantomimeState,
    actorName: String,
    isLocalActor: Boolean,
    isLandscape: Boolean,
    isCompact: Boolean,
    onSwapWord: () -> Unit,
    onStartActingTimer: () -> Unit
) {
    val word = state.currentWord
    val difficulty = state.selectedDifficulty ?: word?.difficulty ?: PantomimeDifficulty.MEDIUM
    val category = state.selectedCategory ?: word?.category

    if (!isLocalActor) {
        // CRITICAL CONFIDENTIALITY: non-actors NEVER emit currentWord.textFa or hintTagFa anywhere!
        val maskedCard: @Composable () -> Unit = {
            TheaterMaskedWordCard(
                subtitleFa = "واژه فقط برای $actorName نمایش داده می‌شود. پس از شروع تایمر آماده حدس‌زدن باشید!",
                category = category,
                difficulty = difficulty,
                compact = isLandscape || isCompact
            )
        }
        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(0.55f)) { maskedCard() }
                Column(
                    modifier = Modifier.weight(0.45f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PantomimeScoreboardBar(
                        teams = state.teams,
                        activeTeamIndex = state.activeTeamIndex,
                        roundNumber = state.roundNumber,
                        totalRounds = state.config.roundsPerTeam,
                        compact = true,
                        showRoundHeader = false
                    )
                    TheaterSpotlightCard(compact = true) {
                        Text(
                            text = "$actorName در حال آماده شدن است...",
                            style = pmTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 18.sp),
                            fontWeight = FontWeight.Bold,
                            color = PantomimeStagePalette.IvoryCream,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)) {
                PantomimeScoreboardBar(
                    teams = state.teams,
                    activeTeamIndex = state.activeTeamIndex,
                    roundNumber = state.roundNumber,
                    totalRounds = state.config.roundsPerTeam,
                    compact = isCompact,
                    showRoundHeader = !isCompact
                )
                maskedCard()
            }
        }
        return
    }

    val canSwap = state.config.allowOneWordSwap && !state.usedSwapThisTurn
    val cueCardStage: @Composable () -> Unit = {
        TheaterSpotlightCard(
            highlightColor = PantomimeStagePalette.BrassBright,
            compact = isLandscape || isCompact
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 6.dp else 10.dp)
            ) {
                Text(
                    text = "فقط برای شما — $actorName",
                    style = pmTightTextStyle(MaterialTheme.typography.labelLarge, if (isCompact) 11.sp else 12.5.sp, 15.sp),
                    color = PantomimeStagePalette.BrassBright,
                    fontWeight = FontWeight.Bold
                )
                TheaterCueCard(
                    wordText = word?.textFa.orEmpty(),
                    hintTag = word?.hintTagFa,
                    category = category,
                    difficulty = difficulty,
                    compact = isLandscape || isCompact
                )
                Text(
                    text = "زمان اجرا: ${pmBidiIsolate(PersianDigits.format(state.turnDurationSec))} ثانیه • سقف خطا: ${pmBidiIsolate(PersianDigits.format(state.config.maxFoulsPerTurn))}",
                    style = pmTightTextStyle(
                        MaterialTheme.typography.labelMedium,
                        if (isCompact) 10.5.sp else 12.sp,
                        15.sp,
                        tabularNums = true
                    ),
                    color = PantomimeStagePalette.TextMutedWarm
                )
            }
        }
    }

    val previewActions: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 6.dp else 8.dp)) {
            if (canSwap) {
                OutlinedButton(
                    onClick = onSwapWord,
                    border = BorderStroke(1.3.dp, PantomimeStagePalette.BrassBright),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pantomime_swap_word_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = PantomimeStagePalette.BrassBright
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "تعویض واژه (۱ فرصت)",
                        style = pmTightTextStyle(MaterialTheme.typography.labelLarge, 12.5.sp, 16.sp),
                        color = PantomimeStagePalette.BrassBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            BeveledGameButton(
                text = "شروع تایمر اجرا",
                onClick = onStartActingTimer,
                icon = Icons.Filled.PlayArrow,
                topColor = PantomimeStagePalette.EmeraldAccent,
                bottomLipColor = PantomimeStagePalette.EmeraldDeep,
                contentColor = Color(0xFF042014),
                cornerRadius = 16.dp,
                lipDepth = 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pantomime_start_timer_button")
            )
        }
    }

    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(0.52f)) { cueCardStage() }
            Column(
                modifier = Modifier.weight(0.48f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PantomimeScoreboardBar(
                    teams = state.teams,
                    activeTeamIndex = state.activeTeamIndex,
                    roundNumber = state.roundNumber,
                    totalRounds = state.config.roundsPerTeam,
                    compact = true,
                    showRoundHeader = false
                )
                previewActions()
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)) {
            PantomimeScoreboardBar(
                teams = state.teams,
                activeTeamIndex = state.activeTeamIndex,
                roundNumber = state.roundNumber,
                totalRounds = state.config.roundsPerTeam,
                compact = isCompact,
                showRoundHeader = !isCompact
            )
            cueCardStage()
            previewActions()
        }
    }
}

@Composable
private fun PantomimeActingLiveSection(
    state: PantomimeState,
    actorName: String,
    isSharedDevice: Boolean,
    isLocalActor: Boolean,
    logicalNowMs: Long,
    isLandscape: Boolean,
    isCompact: Boolean,
    animationsEnabled: Boolean,
    flipDurationMs: Int,
    onPeekToggle: () -> Unit,
    onMarkGuessed: () -> Unit,
    onRecordFoul: () -> Unit,
    onSkipTurn: () -> Unit
) {
    // On Pass-and-Play (shared device), conceal the word by default behind an explicit peek toggle.
    var isWordRevealedForActor by remember(state.turnNumber) { mutableStateOf(false) }
    val remainingSec = state.remainingTurnSeconds(logicalNowMs) ?: 0
    val word = state.currentWord
    val difficulty = state.selectedDifficulty ?: word?.difficulty ?: PantomimeDifficulty.MEDIUM
    val category = state.selectedCategory ?: word?.category
    val activeTeam = state.activeTeam
    val teamAccent = PantomimePalette.teamColor(activeTeam?.colorToken ?: "gold")
    val ringSize = when {
        isLandscape -> 88.dp
        isCompact -> 62.dp
        else -> 108.dp
    }

    val stageCard: @Composable () -> Unit = {
        TheaterSpotlightCard(highlightColor = teamAccent, compact = isLandscape || isCompact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(
                    when {
                        isCompact -> 4.dp
                        isLandscape -> 6.dp
                        else -> 10.dp
                    }
                )
            ) {
                if (!isCompact) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "اجرای $actorName",
                            style = pmTightTextStyle(
                                MaterialTheme.typography.titleMedium,
                                if (isLandscape) 13.sp else 15.5.sp,
                                18.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = PantomimeStagePalette.IvoryCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        PantomimeDifficultyBadge(difficulty = difficulty, compact = isLandscape)
                    }
                }

                if (isLandscape || isCompact) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PantomimeCountdownRing(
                            remainingSec = remainingSec,
                            totalSec = state.turnDurationSec,
                            ringSize = ringSize
                        )
                        PantomimeFoulPipsRow(
                            foulsCount = state.foulsThisTurn,
                            maxFouls = state.config.maxFoulsPerTurn,
                            compact = true
                        )
                    }
                } else {
                    PantomimeCountdownRing(
                        remainingSec = remainingSec,
                        totalSec = state.turnDurationSec,
                        ringSize = ringSize
                    )
                    PantomimeFoulPipsRow(
                        foulsCount = state.foulsThisTurn,
                        maxFouls = state.config.maxFoulsPerTurn,
                        compact = false
                    )
                }

                if (isSharedDevice) {
                    Card3DFlip(
                        isFaceUp = isWordRevealedForActor,
                        flipDurationMs = if (!animationsEnabled) 0 else flipDurationMs,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pantomime_peek_word_button"),
                        backContent = {
                            Surface(
                                onClick = {
                                    onPeekToggle()
                                    isWordRevealedForActor = true
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = PantomimeStagePalette.ObsidianDeck,
                                border = BorderStroke(1.5.dp, PantomimeStagePalette.BrassBright.copy(alpha = 0.80f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = if (isCompact) 10.dp else 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Visibility,
                                        contentDescription = "نمایش موقت واژه",
                                        tint = PantomimeStagePalette.BrassBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "واژه پنهان است — برای یادآوری بزنید",
                                        style = pmTightTextStyle(
                                            MaterialTheme.typography.labelLarge,
                                            if (isCompact) 11.sp else 12.5.sp,
                                            15.sp
                                        ),
                                        fontWeight = FontWeight.Black,
                                        color = PantomimeStagePalette.BrassBright,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        },
                        frontContent = {
                            Surface(
                                onClick = {
                                    onPeekToggle()
                                    isWordRevealedForActor = false
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = PantomimeStagePalette.ParchmentBg,
                                border = BorderStroke(2.dp, pmBrassBorderBrush()),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = if (isCompact) 10.dp else 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VisibilityOff,
                                        contentDescription = "پنهان‌کردن واژه",
                                        tint = PantomimeStagePalette.InkOnParchment,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = word?.textFa.orEmpty(),
                                        style = pmTightTextStyle(
                                            MaterialTheme.typography.titleLarge,
                                            if (isCompact) 16.sp else 20.sp,
                                            if (isCompact) 20.sp else 24.sp
                                        ),
                                        fontWeight = FontWeight.Black,
                                        color = PantomimeStagePalette.InkOnParchment,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    )
                } else if (isLocalActor) {
                    TheaterCueCard(
                        wordText = word?.textFa.orEmpty(),
                        hintTag = word?.hintTagFa,
                        category = category,
                        difficulty = difficulty,
                        compact = isLandscape || isCompact
                    )
                } else {
                    // CRITICAL CONFIDENTIALITY: LAN non-actor NEVER emits word text or hint!
                    TheaterMaskedWordCard(
                        subtitleFa = "دسته: ${category?.labelFa.orEmpty()} — سریع حدس بزنید!",
                        category = category,
                        difficulty = difficulty,
                        compact = true
                    )
                }
            }
        }
    }

    val actionDock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 6.dp else 8.dp)) {
            BeveledGameButton(
                text = "حدس درست! (${pmBidiIsolate("+${PersianDigits.format(difficulty.points)}")} امتیاز)",
                onClick = onMarkGuessed,
                icon = Icons.Filled.CheckCircle,
                topColor = PantomimeStagePalette.EmeraldAccent,
                bottomLipColor = PantomimeStagePalette.EmeraldDeep,
                contentColor = Color.White,
                cornerRadius = 16.dp,
                lipDepth = if (isCompact) 4.dp else 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pantomime_guessed_button")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BeveledGameButton(
                    text = "خطا!",
                    onClick = onRecordFoul,
                    icon = Icons.Filled.Warning,
                    topColor = Color(0xFFEF4444),
                    bottomLipColor = PantomimeStagePalette.RubyDeep,
                    contentColor = Color.White,
                    cornerRadius = 14.dp,
                    lipDepth = if (isCompact) 4.dp else 5.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pantomime_foul_button")
                )
                BeveledGameButton(
                    text = "پاس",
                    onClick = onSkipTurn,
                    icon = Icons.Filled.SkipNext,
                    topColor = PantomimeStagePalette.SkipIndigo,
                    bottomLipColor = PantomimeStagePalette.SkipIndigoDeep,
                    contentColor = Color.White,
                    cornerRadius = 14.dp,
                    lipDepth = if (isCompact) 4.dp else 5.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pantomime_skip_button")
                )
            }
        }
    }

    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(0.52f)) { stageCard() }
            Column(
                modifier = Modifier.weight(0.48f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PantomimeScoreboardBar(
                    teams = state.teams,
                    activeTeamIndex = state.activeTeamIndex,
                    roundNumber = state.roundNumber,
                    totalRounds = state.config.roundsPerTeam,
                    compact = true,
                    showRoundHeader = false
                )
                actionDock()
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 10.dp)) {
            PantomimeScoreboardBar(
                teams = state.teams,
                activeTeamIndex = state.activeTeamIndex,
                roundNumber = state.roundNumber,
                totalRounds = state.config.roundsPerTeam,
                compact = isCompact,
                showRoundHeader = !isCompact
            )
            stageCard()
            actionDock()
        }
    }
}

@Composable
private fun PantomimeTurnSummarySection(
    state: PantomimeState,
    isLandscape: Boolean,
    isCompact: Boolean,
    animationsEnabled: Boolean,
    onNextTurn: () -> Unit
) {
    val record = state.lastTurnRecord
    val outcomeColor = when (record?.outcome) {
        PantomimeTurnOutcome.GUESSED_CORRECT -> PantomimeStagePalette.EmeraldAccent
        PantomimeTurnOutcome.FAILED_FOULS,
        PantomimeTurnOutcome.TIME_EXPIRED -> PantomimePalette.DangerCrimson
        else -> PantomimeStagePalette.AmberUrgent
    }
    val actorName = record?.actorPlayerId?.let { state.seats[it]?.displayName } ?: "اجراکننده"
    val teamName = state.teams.firstOrNull { it.teamId == record?.teamId }?.nameFa ?: "تیم"
    val isLastTurn = state.completedTurnsCount >= state.totalPlannedTurns

    val summaryCard: @Composable () -> Unit = {
        Box(modifier = Modifier.fillMaxWidth()) {
            TheaterSpotlightCard(highlightColor = outcomeColor, compact = isLandscape || isCompact) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 6.dp else 10.dp)
                ) {
                    Text(
                        text = record?.outcome?.labelFa ?: "پایان نوبت",
                        style = pmTightTextStyle(
                            MaterialTheme.typography.headlineSmall,
                            if (isLandscape || isCompact) 17.sp else 21.sp,
                            24.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = outcomeColor
                    )
                    Text(
                        text = "$teamName • $actorName",
                        style = pmTightTextStyle(
                            MaterialTheme.typography.titleSmall,
                            if (isLandscape || isCompact) 12.sp else 14.sp,
                            17.sp
                        ),
                        color = PantomimeStagePalette.IvoryCream
                    )
                    if (record != null) {
                        TheaterCueCard(
                            wordText = record.word.textFa,
                            hintTag = null,
                            category = record.word.category,
                            difficulty = record.word.difficulty,
                            compact = isLandscape || isCompact
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            SummaryStatPill(
                                label = "امتیاز نوبت",
                                value = pmBidiIsolate(
                                    if (record.pointsAwarded > 0) "+${PersianDigits.format(record.pointsAwarded)}"
                                    else PersianDigits.format(record.pointsAwarded)
                                ),
                                accent = outcomeColor
                            )
                            SummaryStatPill(
                                label = "خطاها",
                                value = pmBidiIsolate(PersianDigits.format(record.foulsCount)),
                                accent = if (record.foulsCount > 0) PantomimePalette.DangerCrimson else PantomimeStagePalette.TextMutedWarm
                            )
                            SummaryStatPill(
                                label = "زمان مانده",
                                value = pmBidiIsolate("${PersianDigits.format(record.remainingSeconds)}ث"),
                                accent = PantomimeStagePalette.BrassBright
                            )
                        }
                    }
                }
            }
            if (record != null && record.pointsAwarded != 0 && animationsEnabled) {
                FloatingDeltaPopup(
                    text = if (record.pointsAwarded > 0) {
                        "+${PersianDigits.format(record.pointsAwarded)} امتیاز!"
                    } else {
                        "${PersianDigits.format(record.pointsAwarded)} امتیاز"
                    },
                    trigger = "pm_pts_${state.turnNumber}_${record.pointsAwarded}",
                    positive = record.pointsAwarded > 0,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(10f)
                )
            }
        }
    }

    val nextButton: @Composable () -> Unit = {
        BeveledGameButton(
            text = if (isLastTurn) "مشاهده نتایج نهایی" else "نوبت بعدی",
            onClick = onNextTurn,
            icon = Icons.Filled.SkipNext,
            topColor = PantomimeStagePalette.BrassBright,
            bottomLipColor = PantomimeStagePalette.BrassDeep,
            contentColor = PantomimeStagePalette.WalnutDeep,
            cornerRadius = 16.dp,
            lipDepth = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("pantomime_next_turn_button")
        )
    }

    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(0.55f)) { summaryCard() }
            Column(
                modifier = Modifier.weight(0.45f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PantomimeScoreboardBar(
                    teams = state.teams,
                    activeTeamIndex = state.activeTeamIndex,
                    roundNumber = state.roundNumber,
                    totalRounds = state.config.roundsPerTeam,
                    compact = true,
                    showRoundHeader = false
                )
                nextButton()
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)) {
            PantomimeScoreboardBar(
                teams = state.teams,
                activeTeamIndex = state.activeTeamIndex,
                roundNumber = state.roundNumber,
                totalRounds = state.config.roundsPerTeam,
                compact = isCompact,
                showRoundHeader = !isCompact
            )
            summaryCard()
            nextButton()
        }
    }
}

@Composable
private fun PantomimeFinishedSection(
    state: PantomimeState,
    isLandscape: Boolean,
    isCompact: Boolean,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    val winnerNames = state.teamStandings
        .filter { it.teamId in state.winningTeamIds }
        .joinToString(" و ") { it.nameFa }
    val mvpNames = state.mvpPlayerIds
        .mapNotNull { state.seats[it]?.displayName }
        .joinToString("، ")

    val heroCard: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = PantomimeStagePalette.WalnutCard,
            border = BorderStroke(2.dp, pmBrassBorderBrush())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isCompact) 12.dp else 16.dp, vertical = if (isLandscape || isCompact) 10.dp else 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 5.dp else 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isLandscape || isCompact) 48.dp else 64.dp)
                        .background(PantomimeStagePalette.BrassMid.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "جام قهرمانی",
                        tint = PantomimeStagePalette.BrassBright,
                        modifier = Modifier.size(if (isLandscape || isCompact) 30.dp else 40.dp)
                    )
                }
                Text(
                    text = if (state.isTie) "تساوی هیجان‌انگیز!" else "برنده: $winnerNames",
                    style = pmTightTextStyle(
                        MaterialTheme.typography.headlineSmall,
                        if (isLandscape || isCompact) 16.sp else 21.sp,
                        if (isLandscape || isCompact) 21.sp else 26.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = PantomimeStagePalette.BrassBright,
                    textAlign = TextAlign.Center
                )
                if (mvpNames.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = PantomimeStagePalette.BrassMid.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, PantomimeStagePalette.BrassBright.copy(alpha = 0.72f))
                    ) {
                        Text(
                            text = "بهترین اجراکننده: $mvpNames",
                            style = pmTightTextStyle(
                                MaterialTheme.typography.labelLarge,
                                if (isCompact) 10.5.sp else 12.sp,
                                15.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = PantomimeStagePalette.IvoryCream,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    val standingsCard: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = PantomimeStagePalette.WalnutCard,
            border = BorderStroke(1.2.dp, PantomimePalette.VelvetBorder)
        ) {
            Column(
                modifier = Modifier.padding(if (isLandscape || isCompact) 10.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 5.dp else 7.dp)
            ) {
                Text(
                    text = "رده‌بندی نهایی تیم‌ها",
                    style = pmTightTextStyle(MaterialTheme.typography.titleSmall, if (isCompact) 12.sp else 13.5.sp, 16.sp),
                    fontWeight = FontWeight.Bold,
                    color = PantomimeStagePalette.BrassBright
                )
                state.teamStandings.forEach { standing ->
                    val token = state.teams.firstOrNull { it.teamId == standing.teamId }?.colorToken ?: "gold"
                    val teamColor = PantomimePalette.teamColor(token)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(teamColor.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = if (isLandscape || isCompact) 6.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = pmTeamCrestGlyph(token),
                                style = pmTightTextStyle(MaterialTheme.typography.labelMedium, 11.sp, 13.sp),
                                color = teamColor
                            )
                            Text(
                                text = "${pmBidiIsolate("#${PersianDigits.format(standing.rank)}")}  ${standing.nameFa}",
                                style = pmTightTextStyle(MaterialTheme.typography.titleSmall, if (isCompact) 12.sp else 13.5.sp, 16.sp),
                                fontWeight = FontWeight.Bold,
                                color = PantomimeStagePalette.IvoryCream
                            )
                        }
                        Text(
                            text = "${pmBidiIsolate(PersianDigits.format(standing.score))} امتیاز • ${pmBidiIsolate(PersianDigits.format(standing.correctGuesses))} درست",
                            style = pmTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                if (isCompact) 10.5.sp else 12.sp,
                                15.sp,
                                tabularNums = true
                            ),
                            fontWeight = FontWeight.Bold,
                            color = PantomimeStagePalette.BrassBright
                        )
                    }
                }
            }
        }
    }

    val historyCard: @Composable () -> Unit = {
        if (state.turnHistory.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = PantomimeStagePalette.WalnutCard,
                border = BorderStroke(1.dp, PantomimePalette.VelvetBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "گزارش نوبت‌ها",
                        style = pmTightTextStyle(MaterialTheme.typography.titleSmall, 12.5.sp, 16.sp),
                        fontWeight = FontWeight.Bold,
                        color = PantomimeStagePalette.BrassBright
                    )
                    state.turnHistory.forEachIndexed { idx, rec ->
                        if (idx > 0) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        }
                        val actor = state.seats[rec.actorPlayerId]?.displayName ?: "بازیکن"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.word.textFa,
                                    style = pmTightTextStyle(MaterialTheme.typography.bodySmall, 12.sp, 15.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = PantomimeStagePalette.IvoryCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$actor • ${rec.outcome.labelFa}",
                                    style = pmTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 13.sp),
                                    color = PantomimeStagePalette.TextMutedWarm
                                )
                            }
                            Text(
                                text = pmBidiIsolate(
                                    if (rec.pointsAwarded > 0) "+${PersianDigits.format(rec.pointsAwarded)}"
                                    else PersianDigits.format(rec.pointsAwarded)
                                ),
                                style = pmTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 16.sp, tabularNums = true),
                                fontWeight = FontWeight.Black,
                                color = if (rec.pointsAwarded > 0) PantomimeStagePalette.EmeraldAccent else PantomimeStagePalette.TextMutedWarm
                            )
                        }
                    }
                }
            }
        }
    }

    val actionButtons: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BeveledGameButton(
                text = "دست دوباره",
                onClick = onRematch,
                icon = Icons.Filled.Refresh,
                topColor = PantomimeStagePalette.BrassBright,
                bottomLipColor = PantomimeStagePalette.BrassDeep,
                contentColor = PantomimeStagePalette.WalnutDeep,
                cornerRadius = 14.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("pantomime_rematch_button")
            )
            OutlinedButton(
                onClick = onExit,
                border = BorderStroke(1.4.dp, PantomimeStagePalette.BrassMid.copy(alpha = 0.78f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("pantomime_exit_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = PantomimeStagePalette.IvoryCream,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "خروج",
                    style = pmTightTextStyle(MaterialTheme.typography.labelLarge, 13.sp, 16.sp),
                    color = PantomimeStagePalette.IvoryCream,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pantomime_finished_section"),
        verticalArrangement = Arrangement.spacedBy(if (isLandscape || isCompact) 8.dp else 10.dp)
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(0.46f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    heroCard()
                    actionButtons()
                }
                Column(
                    modifier = Modifier.weight(0.54f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    standingsCard()
                    historyCard()
                }
            }
        } else {
            heroCard()
            standingsCard()
            actionButtons()
            historyCard()
        }
    }
}

@Composable
private fun SummaryStatPill(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = pmTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 18.sp, tabularNums = true),
            fontWeight = FontWeight.Black,
            color = accent
        )
        Text(
            text = label,
            style = pmTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 13.sp),
            color = PantomimeStagePalette.TextMutedWarm
        )
    }
}
