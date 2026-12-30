package com.example.ui.esmfamil

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopImpactShakePx
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import com.example.ui.session.LocalSessionChatAction
import kotlinx.coroutines.delay

private val PERSIAN_ALPHABET_WHEEL_LETTERS = listOf(
    "ا", "ب", "پ", "ت", "ج", "چ", "د", "ر", "س", "ش", "ع", "ف", "ک", "گ", "ل", "م", "ن", "و", "ه", "ی"
)

/**
 * صفحه نوشتن پاسخ‌ها (`WRITING`) و حالت قفل هم‌زمان و جمع‌آوری (`LOCKED_COLLECTING`) بازی «اسم فامیل»
 * با پوسته میز تحریر چوب گردو، زه برنجی دوبل و برگه‌های دفترچه خط‌دار فارسی.
 * تمام پاسخ‌ها تا لحظه استاپ/قفل به‌طور محلی در `LocalPrivateDraftController` نگهداری می‌شوند.
 */
@Composable
fun EsmFamilWritingScreen(
    snapshot: LiveSessionUiSnapshot,
    esmState: EsmFamilMatchState,
    onDraftChanged: (category: String, value: String) -> Unit,
    onPressStop: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val round = esmState.currentRound ?: return
    val isLockedCollecting = esmState.phase == EsmFamilRoundPhase.LOCKED_COLLECTING
    val hasLocalPressedStop = snapshot.localPlayerId in round.stopVotes ||
        snapshot.localPlayerId in round.flushedPlayers
    val inputsEnabled = !isLockedCollecting && !hasLocalPressedStop
    val draftEntries = snapshot.localDraftSnapshot?.entries.orEmpty()
    val categories = esmState.config.categories
    val filledCount = remember(categories, draftEntries) {
        categories.count { !draftEntries[it].isNullOrBlank() }
    }

    var showMenu by remember { mutableStateOf(false) }
    var showRulesModal by remember { mutableStateOf(false) }

    val haptics = rememberTabletopHaptics()
    val tabletopAnimationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val canAnimate = tabletopAnimationsEnabled && !GamePacingConfig.instantForTests

    val roundTimeLimitMs = esmState.config.roundTimeLimitMs
    val fallbackRemainingMs = roundTimeLimitMs?.let { limitMs ->
        val elapsed = (snapshot.currentMonotonicMs - round.startedAtLogicalMs).coerceAtLeast(0L)
        (limitMs - elapsed).coerceAtLeast(0L)
    }
    val baseRoundRemainingMs = if (esmState.phase == EsmFamilRoundPhase.WRITING && roundTimeLimitMs != null) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.ESMFAMIL_ROUND] ?: fallbackRemainingMs
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "esm:${snapshot.roomState.roomId?.value}:${snapshot.roomState.completedMatchCount}:${round.roundIndex}:${round.startedAtLogicalMs}",
        baseRemainingMs = baseRoundRemainingMs,
        isActive = esmState.phase == EsmFamilRoundPhase.WRITING && roundTimeLimitMs != null,
    )
    val remainingSec = liveRemainingMs?.let { ((it + 999L) / 1_000L).toInt().coerceAtLeast(0) }
    val totalSec = roundTimeLimitMs?.let { ((it + 999L) / 1_000L).toInt().coerceAtLeast(1) }

    // Low-time & stop-bell lock transition haptics/SFX/banner/shake
    val stopShakeAmplitudePx = with(LocalDensity.current) { 3.dp.toPx() }
    val stopShakePx = rememberTabletopImpactShakePx(
        triggerKey = if (isLockedCollecting) "ef_stop_${round.roundIndex}_${round.startedAtLogicalMs}" else null,
        amplitudePx = stopShakeAmplitudePx,
        enabled = canAnimate,
    )
    var showStopStampBanner by remember(round.roundIndex, round.startedAtLogicalMs) { mutableStateOf(false) }
    var urgentTriggeredForRound by remember(round.roundIndex, round.startedAtLogicalMs) { mutableStateOf(false) }
    LaunchedEffect(remainingSec, isLockedCollecting, canAnimate) {
        if (canAnimate && !isLockedCollecting && remainingSec != null && remainingSec in 1..5 && !urgentTriggeredForRound) {
            urgentTriggeredForRound = true
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.CHESS_CHECK)
        }
    }
    LaunchedEffect(isLockedCollecting, canAnimate) {
        if (canAnimate && isLockedCollecting) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
            showStopStampBanner = true
            delay(animSpeed.scaleDurationMs(1200).toLong())
            showStopStampBanner = false
        } else {
            showStopStampBanner = false
        }
    }

    // Letter seal spin + flip animation (tap to skip)
    var wheelSkipped by remember(round.roundIndex, round.startedAtLogicalMs) { mutableStateOf(false) }
    val wheelProgress = remember(round.roundIndex, round.startedAtLogicalMs) { Animatable(0f) }
    val badgePopScale = remember(round.roundIndex, round.startedAtLogicalMs) { Animatable(1f) }
    val sealFlipAngle = remember(round.roundIndex, round.startedAtLogicalMs) {
        Animatable(if (canAnimate && !isLockedCollecting && !hasLocalPressedStop) 90f else 0f)
    }
    LaunchedEffect(round.roundIndex, round.startedAtLogicalMs, canAnimate, wheelSkipped, isLockedCollecting, hasLocalPressedStop) {
        if (!canAnimate || wheelSkipped || isLockedCollecting || hasLocalPressedStop) {
            wheelProgress.snapTo(12f)
            badgePopScale.snapTo(1f)
            sealFlipAngle.snapTo(0f)
        } else {
            sealFlipAngle.snapTo(90f)
            sealFlipAngle.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = animSpeed.scaleDurationMs(280), easing = FastOutSlowInEasing),
            )
            wheelProgress.snapTo(0f)
            wheelProgress.animateTo(
                targetValue = 12f,
                animationSpec = tween(
                    durationMillis = animSpeed.scaleDurationMs(760),
                    easing = FastOutSlowInEasing,
                ),
            )
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
            badgePopScale.snapTo(1.16f)
            badgePopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }
    val wheelStep = wheelProgress.value.toInt().coerceIn(0, 12)
    val wheelSpinning = canAnimate && !wheelSkipped && wheelStep < 12 && !isLockedCollecting && !hasLocalPressedStop
    val wheelSpinLetter = PERSIAN_ALPHABET_WHEEL_LETTERS[
        (round.roundIndex * 3 + wheelStep) % PERSIAN_ALPHABET_WHEEL_LETTERS.size
    ]
    val wheelRingRotation = if (wheelSpinning) (wheelProgress.value / 12f) * 360f else 0f

    val deskMood = resolveEsmFamilDeskMood(esmState.phase)
    val stopBtnLabel = when {
        isLockedCollecting -> "قفل شد! در حال جمع‌آوری..."
        hasLocalPressedStop -> "استپ شما ثبت شد"
        else -> "استپ!"
    }

    EsmFamilWritingDeskShell(
        mood = deskMood,
        modifier = modifier.testTag("esm_famil_writing_screen"),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
            val isCompact = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val horizontalPad = if (isCompact) 10.dp else 14.dp
            val verticalPad = if (isCompact) 6.dp else 10.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPad, vertical = verticalPad)
                    .graphicsLayer { translationX = stopShakePx },
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
            ) {
                // Single-row compact brass/walnut top HUD bar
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
                            painter = painterResource(id = R.drawable.ic_ef_fountain_pen),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (isCompact) 20.dp else 24.dp),
                        )
                        EsmFamilDeskPill(
                            text = if (isCompact) {
                                efBidiIsolate("${PersianDigits.format(round.roundIndex)}/${PersianDigits.format(esmState.config.totalRounds)}")
                            } else {
                                "راند ${efBidiIsolate("${PersianDigits.format(round.roundIndex)} / ${PersianDigits.format(esmState.config.totalRounds)}")}"
                            },
                            accentColor = EsmFamilDeskPalette.BrassBright,
                            compact = isCompact,
                            tabularNums = true,
                            modifier = Modifier.testTag("writing_round_indicator"),
                        )
                        EsmFamilDeskPill(
                            text = if (isCompact) {
                                efBidiIsolate("${PersianDigits.format(filledCount)}/${PersianDigits.format(categories.size)}")
                            } else {
                                "پر شده: ${efBidiIsolate("${PersianDigits.format(filledCount)} / ${PersianDigits.format(categories.size)}")}"
                            },
                            accentColor = if (filledCount == categories.size && categories.isNotEmpty()) {
                                EsmFamilDeskPalette.EmeraldTop
                            } else {
                                EsmFamilDeskPalette.IvoryCream
                            },
                            compact = isCompact,
                            tabularNums = true,
                            modifier = Modifier.testTag("writing_filled_count_chip"),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        LocalSessionChatAction.current?.invoke()
                        if (liveRemainingMs != null) {
                            CompactGamePhaseTimerPill(
                                remainingMs = liveRemainingMs,
                                urgentThresholdSec = 5,
                                warningThresholdSec = 15,
                                unitSuffix = "ث",
                                testTag = "round_timer_chip",
                                modifier = Modifier.padding(end = 2.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.lightTap()
                                showRulesModal = true
                            },
                            modifier = Modifier.testTag("esmfamil_rules_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "راهنمای اسم فامیل",
                                tint = EsmFamilDeskPalette.BrassBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box {
                            IconButton(
                                onClick = {
                                    haptics.lightTap()
                                    showMenu = true
                                },
                                modifier = Modifier.testTag("in_game_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "گزینه‌های مسابقه",
                                    tint = EsmFamilDeskPalette.IvoryCream,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("درخواست پایان زودهنگام بازی") },
                                    leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onProposeEarlyTermination()
                                    },
                                    modifier = Modifier.testTag("early_termination_menu_button"),
                                )
                                DropdownMenuItem(
                                    text = { Text("خروج امن از اتاق") },
                                    onClick = {
                                        showMenu = false
                                        onRequestLeaveRoom()
                                    },
                                    modifier = Modifier.testTag("in_game_leave_menu_button"),
                                )
                            }
                        }
                    }
                }

                // Active Early Termination Vote / Cooldown Banner (always visible when open)
                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = snapshot.localPlayerId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote,
                    syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                    syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN],
                )

                val stopButton: @Composable () -> Unit = {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        BeveledGameButton(
                            text = stopBtnLabel,
                            onClick = {
                                haptics.accentPulse()
                                GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                                onPressStop()
                            },
                            enabled = inputsEnabled,
                            icon = if (isLockedCollecting) Icons.Filled.Lock else Icons.Filled.PanTool,
                            topColor = EsmFamilDeskPalette.StopCrimsonTop,
                            bottomLipColor = EsmFamilDeskPalette.StopCrimsonLip,
                            contentColor = Color.White,
                            cornerRadius = 16.dp,
                            lipDepth = if (isCompact) 4.dp else 5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("press_stop_button"),
                        )
                        Image(
                            painter = painterResource(id = R.drawable.ic_ef_stop_bell),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 14.dp, bottom = 3.dp)
                                .size(if (isCompact) 26.dp else 30.dp)
                                .alpha(if (inputsEnabled) 1f else 0.55f),
                        )
                    }
                }

                if (isLandscape) {
                    // Two-zone classic writing desk (844×390dp): 2-col notebook sheet + tactical seal/action panel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Primary zone: scrollable 2-column ruled notebook inputs
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.64f)
                                .fillMaxHeight()
                                .testTag("writing_category_list"),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isLockedCollecting) {
                                item(key = "locked_banner") {
                                    EsmFamilLockedCollectingBanner(
                                        flushedCount = round.flushedPlayers.size,
                                        activeCount = esmState.activePlayerIds.size,
                                        compact = true,
                                    )
                                }
                            }
                            val chunkedCategories = categories.withIndex().chunked(2)
                            itemsIndexed(
                                items = chunkedCategories,
                                key = { rowIdx, _ -> "row-${round.roundIndex}-$rowIdx" },
                            ) { _, pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { indexedCat ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            EsmFamilCategoryNotebookInput(
                                                roomKey = snapshot.roomState.roomId?.value,
                                                roundIndex = round.roundIndex,
                                                startedAtLogicalMs = round.startedAtLogicalMs,
                                                index = indexedCat.index,
                                                isLast = indexedCat.index == categories.lastIndex,
                                                category = indexedCat.value,
                                                targetLetter = round.letter,
                                                draftValue = draftEntries[indexedCat.value].orEmpty(),
                                                inputsEnabled = inputsEnabled,
                                                compact = true,
                                                onDraftChanged = onDraftChanged,
                                            )
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // Tactical zone: permanently visible letter wax/brass medallion, status & Stop button
                        Surface(
                            modifier = Modifier
                                .weight(0.36f)
                                .fillMaxHeight()
                                .testTag("writing_tactical_panel"),
                            shape = RoundedCornerShape(18.dp),
                            color = EsmFamilDeskPalette.WalnutCard,
                            border = BorderStroke(1.5.dp, efBrassBorderBrush()),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.pointerInput(wheelSpinning) {
                                        if (wheelSpinning) {
                                            detectTapGestures {
                                                haptics.lightTap()
                                                wheelSkipped = true
                                            }
                                        }
                                    },
                                ) {
                                    EsmFamilStampedLetterSeal(
                                        letter = round.letter,
                                        scale = if (wheelSpinning) 0.94f else badgePopScale.value,
                                        rotationDegrees = if (wheelSpinning) (wheelRingRotation - 360f) else -4f,
                                        rotationYDegrees = sealFlipAngle.value,
                                        wheelSpinning = wheelSpinning,
                                        sealSize = 80.dp,
                                    )
                                    Text(
                                        text = "حرف «${round.letter}»",
                                        style = efTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 18.sp),
                                        fontWeight = FontWeight.Black,
                                        color = EsmFamilDeskPalette.BrassBright,
                                    )
                                    if (wheelSpinning) {
                                        Surface(
                                            shape = CircleShape,
                                            color = EsmFamilNotebookPalette.PenAmberSoft,
                                            border = BorderStroke(1.dp, EsmFamilNotebookPalette.PenAmber),
                                        ) {
                                            Text(
                                                text = wheelSpinLetter,
                                                style = efTightTextStyle(MaterialTheme.typography.labelMedium, 12.sp, 14.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = EsmFamilDeskPalette.BrassBright,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    if (remainingSec != null && totalSec != null && esmState.phase == EsmFamilRoundPhase.WRITING) {
                                        PulsingUrgentTimerBar(
                                            remainingSeconds = remainingSec,
                                            totalSeconds = totalSec,
                                            barHeight = 6.dp,
                                        )
                                    }
                                    EsmFamilStopProgressChip(
                                        stopVotesCount = round.stopVotes.size,
                                        threshold = round.effectiveStopThreshold,
                                        darkSurface = true,
                                    )
                                    Text(
                                        text = "ثبت‌شده: ${efBidiIsolate("${PersianDigits.format(round.flushedPlayers.size)} / ${PersianDigits.format(esmState.activePlayerIds.size)}")} نفر",
                                        style = efTightTextStyle(
                                            MaterialTheme.typography.labelSmall,
                                            11.sp,
                                            14.sp,
                                            tabularNums = true,
                                        ),
                                        color = EsmFamilDeskPalette.TextMutedWarm,
                                        maxLines = 1,
                                    )
                                }

                                stopButton()
                            }
                        }
                    }
                } else {
                    // Portrait & Compact Portrait (320×470dp): tight header + bounded notebook list + pinned Stop button
                    EsmFamilNotebookSheetSurface(
                        showSpiralBinding = !isCompact,
                        showMarginLine = true,
                        lineSpacingDp = 22.dp,
                        cornerRadius = if (isCompact) 14.dp else 18.dp,
                        contentPaddingTop = if (isCompact) 6.dp else 22.dp,
                        contentPaddingBottom = if (isCompact) 6.dp else 12.dp,
                        contentPaddingStart = if (isCompact) 18.dp else 22.dp,
                        contentPaddingEnd = 10.dp,
                        modifier = Modifier.pointerInput(wheelSpinning) {
                            if (wheelSpinning) {
                                detectTapGestures {
                                    haptics.lightTap()
                                    wheelSkipped = true
                                }
                            }
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                EsmFamilStampedLetterSeal(
                                    letter = round.letter,
                                    scale = if (wheelSpinning) 0.94f else badgePopScale.value,
                                    rotationDegrees = if (wheelSpinning) (wheelRingRotation - 360f) else -4f,
                                    rotationYDegrees = sealFlipAngle.value,
                                    wheelSpinning = wheelSpinning,
                                    sealSize = if (isCompact) 52.dp else 74.dp,
                                )
                                Spacer(modifier = Modifier.width(if (isCompact) 8.dp else 12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "حرف این راند: «${round.letter}»",
                                            style = efTightTextStyle(
                                                MaterialTheme.typography.titleLarge,
                                                if (isCompact) 15.sp else 19.sp,
                                                if (isCompact) 18.sp else 23.sp,
                                            ),
                                            fontWeight = FontWeight.Black,
                                            color = EsmFamilNotebookPalette.InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (wheelSpinning) {
                                            Surface(
                                                shape = CircleShape,
                                                color = EsmFamilNotebookPalette.PenAmberSoft,
                                                border = BorderStroke(1.dp, EsmFamilNotebookPalette.PenAmber),
                                            ) {
                                                Text(
                                                    text = wheelSpinLetter,
                                                    style = efTightTextStyle(MaterialTheme.typography.labelMedium, 11.sp, 14.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = EsmFamilNotebookPalette.PenAmber,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    EsmFamilStopProgressChip(
                                        stopVotesCount = round.stopVotes.size,
                                        threshold = round.effectiveStopThreshold,
                                        darkSurface = false,
                                        compact = isCompact,
                                    )
                                }
                            }
                            if (remainingSec != null && totalSec != null && esmState.phase == EsmFamilRoundPhase.WRITING) {
                                PulsingUrgentTimerBar(
                                    remainingSeconds = remainingSec,
                                    totalSeconds = totalSec,
                                    barHeight = if (isCompact) 5.dp else 7.dp,
                                )
                            }
                        }
                    }

                    if (isLockedCollecting) {
                        EsmFamilLockedCollectingBanner(
                            flushedCount = round.flushedPlayers.size,
                            activeCount = esmState.activePlayerIds.size,
                            compact = isCompact,
                        )
                    }

                    // Bounded scrollable notebook sheet (zero nested scroll traps)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .widthIn(max = 720.dp)
                            .align(Alignment.CenterHorizontally)
                            .testTag("writing_category_list"),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp),
                    ) {
                        itemsIndexed(
                            items = categories,
                            key = { index, category -> "${snapshot.roomState.roomId?.value}-${round.roundIndex}-${round.startedAtLogicalMs}-$index-$category" },
                        ) { index, category ->
                            EsmFamilCategoryNotebookInput(
                                roomKey = snapshot.roomState.roomId?.value,
                                roundIndex = round.roundIndex,
                                startedAtLogicalMs = round.startedAtLogicalMs,
                                index = index,
                                isLast = index == categories.lastIndex,
                                category = category,
                                targetLetter = round.letter,
                                draftValue = draftEntries[category].orEmpty(),
                                inputsEnabled = inputsEnabled,
                                compact = isCompact,
                                onDraftChanged = onDraftChanged,
                            )
                        }
                        item(key = "bottom_pad") {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }

                    // Pinned bottom Stop action dock
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 2.dp),
                    ) {
                        stopButton()
                    }
                }
            }

            AnimatedVisibility(
                visible = showStopStampBanner && canAnimate,
                enter = fadeIn(tween(animSpeed.scaleDurationMs(160))) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = tween(animSpeed.scaleDurationMs(220), easing = FastOutSlowInEasing),
                ),
                exit = fadeOut(tween(animSpeed.scaleDurationMs(200))),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                    .zIndex(28f),
            ) {
                EsmFamilStopStampBanner()
            }

            if (showRulesModal) {
                EsmFamilRulesModal(onDismiss = { showRulesModal = false })
            }
        }
    }
}

@Composable
private fun EsmFamilStopProgressChip(
    stopVotesCount: Int,
    threshold: Int,
    darkSurface: Boolean,
    compact: Boolean = false,
) {
    val bg = if (darkSurface) Color(0x2EFF6B6B) else EsmFamilNotebookPalette.SealCrimsonFill
    val border = if (darkSurface) Color(0x88FCA5A5) else EsmFamilNotebookPalette.SealCrimson.copy(alpha = 0.55f)
    val fg = if (darkSurface) Color(0xFFFECACA) else EsmFamilNotebookPalette.SealCrimson
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Text(
            text = "استپ: ${efBidiIsolate(PersianDigits.format(stopVotesCount))} از ${efBidiIsolate(PersianDigits.format(threshold))} نفر",
            style = efTightTextStyle(
                MaterialTheme.typography.labelLarge,
                if (compact) 11.sp else 12.sp,
                if (compact) 14.sp else 16.sp,
                tabularNums = true,
            ),
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            modifier = Modifier
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 3.dp else 4.dp)
                .testTag("stop_progress_chip"),
        )
    }
}

@Composable
private fun EsmFamilLockedCollectingBanner(
    flushedCount: Int,
    activeCount: Int,
    compact: Boolean,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("locked_collecting_banner"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xF04D1919),
        border = BorderStroke(1.4.dp, Color(0xFFF87171)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 7.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_ef_stop_bell),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (compact) 22.dp else 26.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "قفل شد! در حال جمع‌آوری پاسخ‌ها...",
                    style = efTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        if (compact) 12.sp else 13.5.sp,
                        if (compact) 15.sp else 17.sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFE4E6),
                )
                Text(
                    text = "پاسخ ثبت‌شده: ${efBidiIsolate("${PersianDigits.format(flushedCount)} از ${PersianDigits.format(activeCount)}")} بازیکن",
                    style = efTightTextStyle(
                        MaterialTheme.typography.bodySmall,
                        if (compact) 10.5.sp else 11.5.sp,
                        14.sp,
                        tabularNums = true,
                    ),
                    color = Color(0xFFFECDD3),
                )
            }
        }
    }
}

@Composable
private fun EsmFamilCategoryNotebookInput(
    roomKey: String?,
    roundIndex: Int,
    startedAtLogicalMs: Long,
    index: Int,
    isLast: Boolean,
    category: String,
    targetLetter: String,
    draftValue: String,
    inputsEnabled: Boolean,
    compact: Boolean,
    onDraftChanged: (category: String, value: String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var localFieldValue by remember(roomKey, roundIndex, startedAtLogicalMs, category) {
        mutableStateOf(
            TextFieldValue(
                text = draftValue,
                selection = TextRange(draftValue.length),
            )
        )
    }
    var hasEditedLocally by remember(roomKey, roundIndex, startedAtLogicalMs, category) {
        mutableStateOf(draftValue.isNotEmpty())
    }

    // فقط هنگام بازیابی اولیه یا پس از قفل‌شدن دور همگام‌سازی کن؛ هرگز وسط تایپ فعال بازیکن بازنویسی نکن
    LaunchedEffect(draftValue, inputsEnabled) {
        if (!inputsEnabled) {
            if (draftValue != localFieldValue.text) {
                localFieldValue = TextFieldValue(
                    text = draftValue,
                    selection = TextRange(draftValue.length),
                )
            }
        } else if (!hasEditedLocally && draftValue.isNotEmpty()) {
            localFieldValue = TextFieldValue(
                text = draftValue,
                selection = TextRange(draftValue.length),
            )
            hasEditedLocally = true
        }
    }

    val isFilled = localFieldValue.text.isNotBlank()

    EsmFamilNotebookSheetSurface(
        showSpiralBinding = false,
        showMarginLine = true,
        lineSpacingDp = if (compact) 22.dp else 26.dp,
        cornerRadius = 13.dp,
        contentPaddingTop = if (compact) 4.dp else 6.dp,
        contentPaddingBottom = if (compact) 4.dp else 6.dp,
        contentPaddingStart = if (compact) 18.dp else 22.dp,
        contentPaddingEnd = 8.dp,
    ) {
        OutlinedTextField(
            value = localFieldValue,
            onValueChange = { nextValue ->
                hasEditedLocally = true
                localFieldValue = nextValue
                onDraftChanged(category, nextValue.text)
            },
            enabled = inputsEnabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Next) },
                onDone = { focusManager.clearFocus() },
            ),
            textStyle = LocalTextStyle.current.copy(
                textDirection = TextDirection.Rtl,
                color = EsmFamilNotebookPalette.InkPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 13.5.sp else 15.sp,
            ),
            label = {
                Text(
                    text = "${PersianDigits.format(index + 1)}. $category",
                    color = EsmFamilNotebookPalette.SealCrimson,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            placeholder = {
                Text(
                    text = "با حرف «$targetLetter»...",
                    color = EsmFamilNotebookPalette.InkPlaceholder,
                    fontSize = if (compact) 12.sp else 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingIcon = if (isFilled) {
                {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "پر شده",
                        tint = EsmFamilNotebookPalette.PenGreen,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                null
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = EsmFamilNotebookPalette.InkPrimary,
                unfocusedTextColor = EsmFamilNotebookPalette.InkPrimary,
                disabledTextColor = EsmFamilNotebookPalette.InkSecondary,
                focusedBorderColor = EsmFamilNotebookPalette.SealCrimson,
                unfocusedBorderColor = if (isFilled) {
                    EsmFamilNotebookPalette.PenGreen.copy(alpha = 0.58f)
                } else {
                    EsmFamilNotebookPalette.RuledLine.copy(alpha = 0.72f)
                },
                disabledBorderColor = EsmFamilNotebookPalette.PaperEdge,
                cursorColor = EsmFamilNotebookPalette.SealCrimson,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedLabelColor = EsmFamilNotebookPalette.SealCrimson,
                unfocusedLabelColor = EsmFamilNotebookPalette.InkSecondary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("draft_input_$index"),
        )
    }
}
