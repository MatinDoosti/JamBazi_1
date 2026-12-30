package com.example.ui.bluff

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffMatchState
import com.example.game.bluff.BluffPhase
import com.example.game.bluff.BluffRulesEngine
import com.example.game.carddeck.PlayingRank
import com.example.governance.PlayerId
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.carddeck.partitionPeripheralOpponents
import com.example.ui.carddeck.rotateOpponentsFromLocal
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.SaffronGoldLight

/**
 * صفحه اصلی و بدون اسکرول بازی #۲۰: «بلوف» — نسخه میز مخملی فیزیکی (Phase 71)
 * - چیدمان تطبیقی واقعی Landscape (`maxWidth >= maxHeight`) و Portrait فشرده (`maxHeight < 560.dp || maxWidth < 360.dp`)
 * - قاب چوب گردو + زه برنجی + هماهنگی زنده با تم میز و طرح پشت کارت و حالت کارت بزرگ
 * - پشته کارت‌های رو‌به‌پایین وسط میز با هاله تنش، پلاک موم و برنج ادعا، نمایش دراماتیک بلوف
 * - صندلی‌های فیزیکی حریفان با بادبزن پشت کارت و هشدار «۱ کارت مانده!»
 * - پنجره پیروزی سازگار با Landscape هم‌تراز با کهربا ۶۷، دبرنا ۶۹ و نبرد دریایی ۷۰
 */
@Composable
fun BluffGameplayScreen(
    state: BluffMatchState,
    viewerPlayerId: PlayerId,
    onPlayClaim: (cardIds: List<String>, claimedRank: PlayingRank) -> Unit,
    onCallBluff: () -> Unit,
    onPassTurn: () -> Unit,
    onAcknowledgeReveal: () -> Unit,
    onOpenGuide: (() -> Unit)? = null,
    onOpenQuickSettings: (() -> Unit)? = null,
    onRematch: (() -> Unit)? = null,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soundEnabled = LocalJamBaziFeedback.current?.soundEnabled != false
    val haptics = rememberTabletopHaptics()
    val largeCardMode = LocalJamBaziTableVisualPrefs.current.largeCardMode

    // Defense-in-depth redaction: never expose opponents' hands or center pile cards in UI.
    val safeState = remember(state, viewerPlayerId) {
        if (state.isRedacted) state else state.redactedForViewer(viewerPlayerId)
    }
    val myHand = safeState.handOf(viewerPlayerId)
    val isMyTurn = safeState.activePlayerId == viewerPlayerId &&
        (safeState.phase == BluffPhase.PLAYING || safeState.phase == BluffPhase.FINAL_CHALLENGE)
    val canChooseRank = safeState.canChooseRankFreely() && isMyTurn
    val canCallBluff = safeState.canCallBluff(viewerPlayerId)
    val canPass = safeState.canPass(viewerPlayerId)

    val availableRanks = remember(safeState.config.variant) {
        val sorted = PlayingRank.entries.sortedBy { BluffRulesEngine.rankOrderForDisplay(it) }
        if (safeState.config.variant.usesFast32Deck) {
            sorted.filter {
                it in setOf(
                    PlayingRank.SEVEN, PlayingRank.EIGHT, PlayingRank.NINE,
                    PlayingRank.TEN, PlayingRank.JACK, PlayingRank.QUEEN,
                    PlayingRank.KING, PlayingRank.ACE
                )
            }
        } else sorted
    }

    val selectedCardIds = remember(safeState.sequenceNumber, viewerPlayerId) {
        mutableStateListOf<String>()
    }
    var chosenRank by remember(safeState.roundNumber, safeState.config.variant, myHand.firstOrNull()?.rank) {
        mutableStateOf(
            safeState.activeClaimRankForPlay()
                ?: myHand.firstOrNull()?.rank
                ?: availableRanks.first()
        )
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animSpeed = LocalGameAnimationSpeed.current
    val density = LocalDensity.current
    val revealShakeX = remember { Animatable(0f) }

    // SFX + Haptics + damped ±4.dp micro shake on state transitions (never firing on initial mount sequence 0).
    LaunchedEffect(safeState.sequenceNumber) {
        if (safeState.sequenceNumber <= 0L) return@LaunchedEffect
        when (safeState.phase) {
            BluffPhase.MATCH_FINISHED -> {
                if (safeState.winnerPlayerId == viewerPlayerId) haptics.accentPulse()
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, enabled = soundEnabled)
            }
            BluffPhase.CHALLENGE_REVEAL -> {
                haptics.accentPulse()
                GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, enabled = soundEnabled)
                if (safeState.revealOutcome?.wasBluff == true) {
                    GameSfxSynthesizer.play(GameSfxCue.CHESS_CHECK, enabled = soundEnabled)
                    if (animationsEnabled) {
                        val amp = with(density) { 4.dp.toPx() }
                        val stepMs = bluffScaledDuration(48, animSpeed)
                        revealShakeX.animateTo(amp, tween(stepMs))
                        revealShakeX.animateTo(-amp * 0.85f, tween(stepMs))
                        revealShakeX.animateTo(amp * 0.55f, tween(stepMs))
                        revealShakeX.animateTo(-amp * 0.25f, tween(stepMs))
                        revealShakeX.animateTo(0f, tween(stepMs))
                    }
                }
            }
            else -> GameSfxSynthesizer.play(GameSfxCue.CARD_DEAL_SOFT, enabled = soundEnabled)
        }
    }

    val opponents = remember(safeState.seatOrder, viewerPlayerId) {
        rotateOpponentsFromLocal(safeState.seatOrder, viewerPlayerId)
    }
    val seatPartition = remember(opponents) { partitionPeripheralOpponents(opponents) }

    val effectiveClaimRank = safeState.activeClaimRankForPlay() ?: chosenRank
    val canSubmitClaim = isMyTurn &&
        safeState.phase == BluffPhase.PLAYING &&
        selectedCardIds.size in BluffConstants.MIN_BATCH_SIZE..BluffConstants.MAX_BATCH_SIZE

    val toggleCardSelection: (String) -> Unit = { code ->
        if (isMyTurn && safeState.phase == BluffPhase.PLAYING) {
            if (code in selectedCardIds) {
                selectedCardIds.remove(code)
                haptics.lightTap()
            } else if (selectedCardIds.size < BluffConstants.MAX_BATCH_SIZE) {
                selectedCardIds.add(code)
                haptics.lightTap()
                GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
            }
        }
    }

    val submitClaimAction: () -> Unit = {
        if (canSubmitClaim) {
            haptics.lightTap()
            onPlayClaim(selectedCardIds.toList(), effectiveClaimRank)
            selectedCardIds.clear()
        }
    }

    val callBluffAction: () -> Unit = {
        if (canCallBluff) {
            haptics.accentPulse()
            selectedCardIds.clear()
            onCallBluff()
        }
    }

    val passAction: () -> Unit = {
        if (canPass) {
            haptics.lightTap()
            selectedCardIds.clear()
            onPassTurn()
        }
    }

    BluffCardTableShell(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationX = revealShakeX.value }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val screenMaxWidth = maxWidth
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val isNarrowPortrait = !isLandscape && maxWidth < 360.dp
            val isShortLandscape = isLandscape && maxHeight < 460.dp

            if (isLandscape) {
                // =========================================================
                // چیدمان افقی بدون اسکرول (Landscape Zero-Scroll Card Table)
                // =========================================================
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("bluff_landscape_table"),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BluffTopBar(
                        state = safeState,
                        compact = true,
                        onOpenGuide = onOpenGuide,
                        onOpenQuickSettings = onOpenQuickSettings,
                        onExit = onExit
                    )

                    if (seatPartition.topArcSeats.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 1.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.Top
                        ) {
                            seatPartition.topArcSeats.forEach { pid ->
                                BluffRivalSeatCard(
                                    state = safeState,
                                    playerId = pid,
                                    compact = true,
                                    landscapeCompact = isShortLandscape,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }

                    // Middle Arena: Left seat + Felt pile & claim plaque + Right seat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (seatPartition.leftSeat != null) {
                            BluffRivalSeatCard(
                                state = safeState,
                                playerId = seatPartition.leftSeat,
                                compact = true,
                                landscapeCompact = true,
                                modifier = Modifier.widthIn(max = 136.dp)
                            )
                        } else {
                            Spacer(Modifier.width(8.dp))
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                        ) {
                            BluffCenterPileArena(
                                state = safeState,
                                compact = true,
                                landscapeCompact = isShortLandscape
                            )

                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.widthIn(max = 220.dp)
                            ) {
                                BluffLiveEventPill(
                                    text = safeState.lastEventTextFa,
                                    compact = true
                                )
                                if (safeState.phase == BluffPhase.FINAL_CHALLENGE && isMyTurn) {
                                    BluffFinalChallengeBanner(compact = true)
                                }
                            }
                        }

                        if (seatPartition.rightSeat != null) {
                            BluffRivalSeatCard(
                                state = safeState,
                                playerId = seatPartition.rightSeat,
                                compact = true,
                                landscapeCompact = true,
                                modifier = Modifier.widthIn(max = 136.dp)
                            )
                        } else {
                            Spacer(Modifier.width(8.dp))
                        }
                    }

                    // Bottom Cockpit: Fanned Hand + optional Rank Strip | Side-Anchored Action Dock
                    val handCardW = when {
                        largeCardMode && !isShortLandscape -> 62.dp
                        largeCardMode -> 56.dp
                        isShortLandscape -> 50.dp
                        else -> 58.dp
                    }
                    val handCardH = when {
                        largeCardMode && !isShortLandscape -> 88.dp
                        largeCardMode -> 79.dp
                        isShortLandscape -> 72.dp
                        else -> 84.dp
                    }
                    val btnH = if (isShortLandscape) 33.dp else 38.dp

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 1.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (canChooseRank) {
                                BluffRankSelectorStrip(
                                    availableRanks = availableRanks,
                                    selectedRank = chosenRank,
                                    onSelectRank = {
                                        chosenRank = it
                                        haptics.lightTap()
                                    },
                                    landscapeCompact = true
                                )
                            }
                            BluffLocalPlayerStatusBar(
                                playerName = safeState.displayNameOf(viewerPlayerId),
                                handCount = myHand.size,
                                isMyTurn = isMyTurn,
                                activePlayerName = safeState.displayNameOf(safeState.activePlayerId),
                                compact = true
                            )
                            BluffPlayerHandFan(
                                myHand = myHand,
                                selectedCardIds = selectedCardIds,
                                canPlayCards = isMyTurn && safeState.phase == BluffPhase.PLAYING,
                                cardW = handCardW,
                                cardH = handCardH,
                                liftHeadroom = if (isShortLandscape) 12.dp else 15.dp,
                                onToggleCard = toggleCardSelection
                            )
                        }

                        // Side-anchored vertical Action Dock
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCC061712),
                            border = BorderStroke(1.dp, BluffPalette.BrassMid.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .width(if (screenMaxWidth < 700.dp) 114.dp else 132.dp)
                                .padding(bottom = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BluffTactileButton(
                                    text = if (selectedCardIds.isNotEmpty()) {
                                        "ارسال (${bluffBidiIsolate(PersianDigits.format(selectedCardIds.size))})"
                                    } else {
                                        "ثبت ادعا"
                                    },
                                    icon = Icons.Filled.Check,
                                    enabled = canSubmitClaim,
                                    height = btnH,
                                    lipDepth = 2.5.dp,
                                    topColor = BluffPalette.TruthEmerald,
                                    bottomLipColor = BluffPalette.TruthEmeraldDeep,
                                    fontSize = 11.5.sp,
                                    onClick = submitClaimAction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bluff_submit_claim_btn")
                                )

                                BluffAlertPulseWrapper(isPulsing = canCallBluff) { pulseMod ->
                                    BluffTactileButton(
                                        text = "بلوف زدی!",
                                        icon = Icons.Filled.Warning,
                                        enabled = canCallBluff,
                                        height = btnH,
                                        lipDepth = 2.5.dp,
                                        topColor = BluffPalette.BluffCrimson,
                                        bottomLipColor = BluffPalette.BluffCrimsonDeep,
                                        rimColor = BluffPalette.BrassBright,
                                        fontSize = 11.5.sp,
                                        onClick = callBluffAction,
                                        modifier = pulseMod
                                            .fillMaxWidth()
                                            .testTag("bluff_call_btn")
                                    )
                                }

                                BluffTactileButton(
                                    text = if (safeState.phase == BluffPhase.FINAL_CHALLENGE) "قبول" else "پاس",
                                    enabled = canPass,
                                    height = btnH - 2.dp,
                                    lipDepth = 2.dp,
                                    topColor = Color(0xFF64748B),
                                    bottomLipColor = Color(0xFF334155),
                                    fontSize = 11.sp,
                                    onClick = passAction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bluff_pass_btn")
                                )
                            }
                        }
                    }
                }
            } else {
                // =========================================================
                // چیدمان عمودی و فشرده بدون اسکرول (Portrait & Compact)
                // =========================================================
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("bluff_portrait_table"),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BluffTopBar(
                        state = safeState,
                        compact = isCompactPortrait,
                        onOpenGuide = onOpenGuide,
                        onOpenQuickSettings = onOpenQuickSettings,
                        onExit = onExit
                    )

                    if (seatPartition.topArcSeats.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(
                                if (isCompactPortrait) 4.dp else 6.dp,
                                Alignment.CenterHorizontally
                            ),
                            verticalAlignment = Alignment.Top
                        ) {
                            seatPartition.topArcSeats.forEach { pid ->
                                BluffRivalSeatCard(
                                    state = safeState,
                                    playerId = pid,
                                    compact = isCompactPortrait || seatPartition.topArcSeats.size >= 3,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (seatPartition.leftSeat != null) {
                            BluffRivalSeatCard(
                                state = safeState,
                                playerId = seatPartition.leftSeat,
                                compact = true,
                                modifier = Modifier.widthIn(max = if (isNarrowPortrait) 82.dp else 104.dp)
                            )
                        } else {
                            Spacer(Modifier.size(2.dp))
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            BluffCenterPileArena(
                                state = safeState,
                                compact = isCompactPortrait
                            )
                            Spacer(Modifier.height(if (isCompactPortrait) 3.dp else 6.dp))
                            BluffLiveEventPill(
                                text = safeState.lastEventTextFa,
                                compact = isCompactPortrait
                            )
                            if (safeState.phase == BluffPhase.FINAL_CHALLENGE && isMyTurn) {
                                Spacer(Modifier.height(3.dp))
                                BluffFinalChallengeBanner(compact = isCompactPortrait)
                            }
                        }

                        if (seatPartition.rightSeat != null) {
                            BluffRivalSeatCard(
                                state = safeState,
                                playerId = seatPartition.rightSeat,
                                compact = true,
                                modifier = Modifier.widthIn(max = if (isNarrowPortrait) 82.dp else 104.dp)
                            )
                        } else {
                            Spacer(Modifier.size(2.dp))
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 2.5.dp else 6.dp)
                    ) {
                        if (canChooseRank) {
                            BluffRankSelectorStrip(
                                availableRanks = availableRanks,
                                selectedRank = chosenRank,
                                onSelectRank = {
                                    chosenRank = it
                                    haptics.lightTap()
                                },
                                compactTwoRow = isNarrowPortrait
                            )
                        }

                        val actionBtnH = if (isCompactPortrait) 34.dp else 44.dp
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 5.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BluffTactileButton(
                                text = if (selectedCardIds.isNotEmpty()) {
                                    "ثبت (${bluffBidiIsolate(PersianDigits.format(selectedCardIds.size))})"
                                } else {
                                    "ثبت ادعا"
                                },
                                icon = Icons.Filled.Check,
                                enabled = canSubmitClaim,
                                height = actionBtnH,
                                topColor = BluffPalette.TruthEmerald,
                                bottomLipColor = BluffPalette.TruthEmeraldDeep,
                                fontSize = if (isCompactPortrait) 11.sp else 12.5.sp,
                                onClick = submitClaimAction,
                                modifier = Modifier
                                    .weight(1.22f)
                                    .testTag("bluff_submit_claim_btn")
                            )

                            BluffAlertPulseWrapper(isPulsing = canCallBluff) { pulseMod ->
                                BluffTactileButton(
                                    text = "بلوف زدی!",
                                    icon = Icons.Filled.Warning,
                                    enabled = canCallBluff,
                                    height = actionBtnH,
                                    topColor = BluffPalette.BluffCrimson,
                                    bottomLipColor = BluffPalette.BluffCrimsonDeep,
                                    rimColor = BluffPalette.BrassBright,
                                    fontSize = if (isCompactPortrait) 11.sp else 12.5.sp,
                                    onClick = callBluffAction,
                                    modifier = pulseMod
                                        .weight(1.12f)
                                        .testTag("bluff_call_btn")
                                )
                            }

                            BluffTactileButton(
                                text = if (safeState.phase == BluffPhase.FINAL_CHALLENGE) "قبول" else "پاس",
                                enabled = canPass,
                                height = actionBtnH,
                                topColor = Color(0xFF64748B),
                                bottomLipColor = Color(0xFF334155),
                                fontSize = if (isCompactPortrait) 11.sp else 12.sp,
                                onClick = passAction,
                                modifier = Modifier
                                    .weight(0.76f)
                                    .testTag("bluff_pass_btn")
                            )
                        }

                        BluffLocalPlayerStatusBar(
                            playerName = safeState.displayNameOf(viewerPlayerId),
                            handCount = myHand.size,
                            isMyTurn = isMyTurn,
                            activePlayerName = safeState.displayNameOf(safeState.activePlayerId),
                            compact = isCompactPortrait
                        )

                        val cardW = when {
                            largeCardMode && !isCompactPortrait -> 72.dp
                            largeCardMode -> 56.dp
                            isCompactPortrait -> 50.dp
                            else -> 66.dp
                        }
                        val cardH = when {
                            largeCardMode && !isCompactPortrait -> 104.dp
                            largeCardMode -> 80.dp
                            isCompactPortrait -> 72.dp
                            else -> 96.dp
                        }
                        BluffPlayerHandFan(
                            myHand = myHand,
                            selectedCardIds = selectedCardIds,
                            canPlayCards = isMyTurn && safeState.phase == BluffPhase.PLAYING,
                            cardW = cardW,
                            cardH = cardH,
                            liftHeadroom = if (isCompactPortrait) 13.dp else 18.dp,
                            onToggleCard = toggleCardSelection
                        )
                    }
                }
            }

            // نمایش دراماتیک رو شدن کارت‌ها هنگام «بلوف!»
            AnimatedVisibility(
                visible = safeState.phase == BluffPhase.CHALLENGE_REVEAL && safeState.revealOutcome != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.zIndex(50f)
            ) {
                safeState.revealOutcome?.let { outcome ->
                    BluffRevealOverlay(
                        outcome = outcome,
                        challengerName = safeState.displayNameOf(outcome.challengerId),
                        accusedName = safeState.displayNameOf(outcome.accusedId),
                        compactLandscape = isShortLandscape,
                        onContinueClick = {
                            haptics.lightTap()
                            onAcknowledgeReveal()
                        }
                    )
                }
            }
        }

        // پنجره پایان بازی سازگار با Landscape + باران کاغذرنگی
        if (safeState.phase == BluffPhase.MATCH_FINISHED) {
            BluffVictoryDialog(
                state = safeState,
                viewerPlayerId = viewerPlayerId,
                onRematch = onRematch,
                onExit = onExit
            )
            ConfettiCannonOverlay(
                active = !GamePacingConfig.instantForTests && safeState.winnerPlayerId == viewerPlayerId,
                modifier = Modifier.zIndex(65f)
            )
        }
    }
}

@Composable
private fun BluffPlayerHandFan(
    myHand: List<com.example.game.carddeck.StandardPlayingCard>,
    selectedCardIds: List<String>,
    canPlayCards: Boolean,
    cardW: Dp,
    cardH: Dp,
    liftHeadroom: Dp,
    onToggleCard: (String) -> Unit
) {
    FannedCardsRow(
        items = myHand,
        cardWidth = cardW,
        cardHeight = cardH,
        liftHeadroom = liftHeadroom,
        maxFanAngleDeg = 5.5f,
        minStep = if (myHand.size > 12) 13.dp else 19.dp,
        forceLtrFan = true,
        isSelected = { it.toCode() in selectedCardIds },
        isPlayable = { canPlayCards },
        itemKey = { it.toCode() },
        modifier = Modifier
            .padding(bottom = 2.dp)
            .testTag("bluff_hand_fan")
    ) { _, card ->
        val code = card.toCode()
        val isSelected = code in selectedCardIds
        StandardPlayingCardFace(
            card = card,
            cardWidth = cardW,
            cardHeight = cardH,
            isSelected = isSelected,
            isPlayable = canPlayCards,
            onClick = if (canPlayCards) {
                { onToggleCard(code) }
            } else null,
            modifier = Modifier.testTag("bluff_card_$code")
        )
    }
}

@Composable
private fun BluffLocalPlayerStatusBar(
    playerName: String,
    handCount: Int,
    isMyTurn: Boolean,
    activePlayerName: String,
    compact: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (compact) Modifier.heightIn(max = 20.dp) else Modifier)
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$playerName • ${bluffBidiIsolate("${PersianDigits.format(handCount)} کارت")}",
            style = bluffTightTextStyle(
                MaterialTheme.typography.labelMedium,
                fontSize = if (compact) 10.sp else 11.5.sp,
                lineHeight = if (compact) 12.5.sp else 15.sp
            ),
            fontWeight = FontWeight.Bold,
            color = if (isMyTurn) SaffronGoldLight else Color(0xFFDDEEE6),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (isMyTurn) {
                "نوبت شما (حداکثر ${bluffBidiIsolate("۴")} کارت)"
            } else {
                "نوبت $activePlayerName..."
            },
            style = bluffTightTextStyle(
                MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 9.5.sp else 10.5.sp,
                lineHeight = if (compact) 12.sp else 14.sp
            ),
            fontWeight = FontWeight.Bold,
            color = if (isMyTurn) Color(0xFF6EE7B7) else Color(0xFFC8DCD3),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BluffLiveEventPill(
    text: String,
    compact: Boolean
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = Color(0xCC071813),
        border = BorderStroke(0.8.dp, BluffPalette.BrassMid.copy(alpha = 0.45f)),
        modifier = if (compact) Modifier.heightIn(max = 22.dp) else Modifier
    ) {
        Text(
            text = text,
            style = bluffTightTextStyle(
                MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 9.sp else 10.5.sp,
                lineHeight = if (compact) 11.5.sp else 14.sp
            ),
            color = Color(0xFFF3EFE2),
            textAlign = TextAlign.Center,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 2.5.dp else 4.dp)
        )
    }
}

@Composable
private fun BluffFinalChallengeBanner(compact: Boolean) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color(0xF0B91C1C),
        border = BorderStroke(1.dp, Color(0xFFFECACA)),
        modifier = if (compact) Modifier.heightIn(max = 20.dp) else Modifier
    ) {
        Text(
            text = "آخرین کارت حریف! «بلوف زدی!» یا «قبول»",
            style = bluffTightTextStyle(
                MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 9.sp else 10.5.sp,
                lineHeight = if (compact) 11.5.sp else 14.sp
            ),
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun BluffTopBar(
    state: BluffMatchState,
    compact: Boolean,
    onOpenGuide: (() -> Unit)?,
    onOpenQuickSettings: (() -> Unit)?,
    onExit: () -> Unit
) {
    val iconBtnSize = if (compact) 31.dp else 36.dp
    val iconSize = if (compact) 17.dp else 19.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onExit,
            modifier = Modifier
                .size(iconBtnSize)
                .background(Color(0xBB071611), RoundedCornerShape(9.dp))
                .testTag("bluff_exit_btn")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "خروج",
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }

        Surface(
            shape = RoundedCornerShape(11.dp),
            color = Color(0xD8091D16),
            border = BorderStroke(1.dp, BluffPalette.BrassMid.copy(alpha = 0.65f)),
            modifier = if (compact) Modifier.heightIn(max = 31.dp) else Modifier
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
                modifier = Modifier.padding(
                    horizontal = if (compact) 8.dp else 10.dp,
                    vertical = if (compact) 3.dp else 4.dp
                )
            ) {
                Text(
                    text = "بلوف • ${state.config.variant.titleFa}",
                    style = bluffTightTextStyle(
                        MaterialTheme.typography.labelMedium,
                        fontSize = if (compact) 10.5.sp else 12.sp,
                        lineHeight = if (compact) 13.sp else 15.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = SaffronGoldLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "دور ${bluffBidiIsolate(PersianDigits.format(state.roundNumber))}",
                    style = bluffTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 9.5.sp else 10.5.sp,
                        lineHeight = if (compact) 12.sp else 14.sp
                    ),
                    color = Color(0xFFD5E9DF),
                    maxLines = 1
                )
                if (state.burnedCardCount > 0) {
                    Text(
                        text = "سوخته ${bluffBidiIsolate(PersianDigits.format(state.burnedCardCount))}",
                        style = bluffTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 9.5.sp else 10.5.sp,
                            lineHeight = if (compact) 12.sp else 14.sp
                        ),
                        color = Color(0xFFFCD34D),
                        maxLines = 1
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (onOpenGuide != null) {
                IconButton(
                    onClick = onOpenGuide,
                    modifier = Modifier
                        .size(iconBtnSize)
                        .background(Color(0xBB071611), RoundedCornerShape(9.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "راهنما",
                        tint = SaffronGoldLight,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            if (onOpenQuickSettings != null) {
                IconButton(
                    onClick = onOpenQuickSettings,
                    modifier = Modifier
                        .size(iconBtnSize)
                        .background(Color(0xBB071611), RoundedCornerShape(9.dp))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "تنظیمات سریع",
                        tint = Color.White,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}
