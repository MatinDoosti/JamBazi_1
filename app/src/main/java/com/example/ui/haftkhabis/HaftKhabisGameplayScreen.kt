package com.example.ui.haftkhabis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.haftkhabis.HaftKhabisPlayDirection
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.PlayingCardAssetCatalog
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.uno.ArenaActionImpactOverlay
import com.example.ui.uno.ArenaImpactEvent
import com.example.ui.carddeck.TabletopOpponentsPerimeter
import com.example.ui.carddeck.TabletopSidePeripheralSeat
import com.example.ui.carddeck.TabletopTopPeripheralSeat
import com.example.ui.carddeck.partitionPeripheralOpponents
import com.example.ui.carddeck.peripheralSeatAnchorNorm
import com.example.ui.carddeck.rotateOpponentsFromLocal
import com.example.ui.carddeck.shortTabletopPlayerName
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.LastMoveBadgeChip
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.TabletopDealingOverlay
import com.example.ui.components.TabletopDealingPlanner
import com.example.ui.components.TabletopEmoteOverlayLayer
import com.example.ui.components.TabletopEmoteTriggerButton
import com.example.ui.components.playableCardLift
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopDealController
import com.example.ui.components.rememberTabletopImpactShakePx
import com.example.ui.feedback.JamBaziFeedbackController
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.SaffronGoldLight
import com.example.ui.theme.TurnAnnouncementRibbon
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalInGameUtilityHudActions
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.ChaharBargSurEmerald
import com.example.ui.theme.HaftKhabisPenaltyRed
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardRedSuit
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback
import kotlin.math.roundToInt

private sealed interface HaftKhabisFlightEvent {
    val id: Int

    data class PlayToDiscard(
        override val id: Int,
        val actorId: PlayerId,
        val card: StandardPlayingCard
    ) : HaftKhabisFlightEvent

    data class DrawFromDeck(
        override val id: Int,
        val receiverId: PlayerId,
        val drawCount: Int
    ) : HaftKhabisFlightEvent
}

@Composable
fun HaftKhabisDealingPendingScreen(
    hkState: HaftKhabisMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    HaftKhabisWoodFeltTableShell {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("haft_khabis_dealing_screen"),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 420.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = HkPalette.WalnutCard,
                    border = BorderStroke(1.5.dp, hkBrassBorderBrush()),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(color = HkPalette.BrassBright)
                        Text(
                            text = "بُر زدن دسته‌کارت هفت خبیث",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = HkPalette.BrassBright
                        )
                        Text(
                            text = "در حال پخش دست ۷ کارتی راند ${hkBidiIsolate(PersianDigits.format(hkState.roundIndex))}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = HkPalette.TextMutedWarm,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = { showLeaveDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HkPalette.IvoryCream),
                            border = BorderStroke(1.dp, HkPalette.BrassMid.copy(alpha = 0.65f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("خروج از اتاق")
                        }
                    }
                }
            }
        }
    }

    if (showLeaveDialog) {
        HaftKhabisLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaftKhabisGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    hkState: HaftKhabisMatchState,
    errorFa: String?,
    onChooseOpeningSuit: (PlayingSuit) -> Unit,
    onPlayCard: (DeckSlotRef, PlayingSuit?, PlayerId?) -> Unit,
    onDrawCard: () -> Unit,
    onPlayDrawnCard: (PlayingSuit?, PlayerId?) -> Unit,
    onPassAfterDraw: () -> Unit,
    onAcceptPenalty: () -> Unit,
    onCallSingleCard: () -> Unit,
    onCatchForgotSingleCard: (PlayerId) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val localHand = snapshot.localHaftKhabisHand
    val isMyTurn = hkState.currentTurnPlayerId == localId
    val hasPendingDealOp = hkState.pendingDrawRequest != null

    var showLeaveDialog by remember { mutableStateOf(false) }
    var selectedHandSlotRef by remember { mutableStateOf<DeckSlotRef?>(null) }
    var pendingJackEntry by remember { mutableStateOf<HaftKhabisLocalCardEntry?>(null) }
    var pendingJackIsDrawn by remember { mutableStateOf(false) }
    var pendingTwoEntry by remember { mutableStateOf<HaftKhabisLocalCardEntry?>(null) }
    var pendingTwoIsDrawn by remember { mutableStateOf(false) }

    BackHandler { showLeaveDialog = true }

    val drawnChoice = hkState.drawnPlayableChoice?.takeIf { it.playerId == localId }
    val drawnEntry = remember(drawnChoice, localHand) {
        drawnChoice?.let { ch -> localHand.firstOrNull { it.slotRef == ch.drawnSlotRef } }
    }

    LaunchedEffect(hkState.phase, hkState.roundIndex, hkState.turnCounter, localHand, isMyTurn, drawnChoice) {
        if (selectedHandSlotRef != null &&
            (localHand.none { it.slotRef == selectedHandSlotRef } || !isMyTurn || drawnChoice != null)
        ) {
            selectedHandSlotRef = null
        }
    }

    val turnTimerMs = hkState.config.turnTimerMs
    val isTimerPhase = hkState.phase == HaftKhabisPhase.PLAYING || hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK
    val isTimerActive = turnTimerMs != null && isTimerPhase
    val baseRemainingMs = if (turnTimerMs != null && isTimerPhase) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.HAFT_KHABIS_TURN] ?: run {
            val elapsed = (snapshot.currentMonotonicMs - hkState.turnStartedAtLogicalMs).coerceAtLeast(0L)
            (turnTimerMs - elapsed).coerceAtLeast(0L)
        }
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "hk:${hkState.matchId}:${hkState.roundIndex}:${hkState.turnCounter}:${hkState.phase}:${hkState.turnStartedAtLogicalMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = isTimerActive
    )

    val opponents = remember(hkState.seatOrder, localId) {
        rotateOpponentsFromLocal(hkState.seatOrder, localId)
    }
    val seatPartition = remember(opponents) {
        partitionPeripheralOpponents(opponents)
    }

    val hasPlayableInHand = remember(
        localHand,
        hkState.phase,
        hkState.topDiscardCard,
        hkState.activeSuit,
        hkState.pendingDrawCount,
        hkState.eightBonusActiveForPlayerId,
        hkState.config
    ) {
        localHand.any { hkState.isCardPlayable(it.card) }
    }

    val selectedHandEntry = remember(selectedHandSlotRef, localHand) {
        selectedHandSlotRef?.let { ref -> localHand.firstOrNull { it.slotRef == ref } }
    }
    val canPlaySelectedEntry = selectedHandEntry != null &&
        isMyTurn &&
        hkState.phase == HaftKhabisPhase.PLAYING &&
        !hasPendingDealOp &&
        drawnChoice == null &&
        hkState.isCardPlayable(selectedHandEntry.card)

    val triggerPlayEntry: (HaftKhabisLocalCardEntry, Boolean) -> Unit = { entry, isDrawn ->
        selectedHandSlotRef = null
        val isWinningCard = localHand.size <= 1
        when {
            !isWinningCard && entry.card.rank == PlayingRank.JACK -> {
                pendingJackEntry = entry
                pendingJackIsDrawn = isDrawn
            }
            !isWinningCard && entry.card.rank == PlayingRank.TWO &&
                hkState.config.enableTwoTargetPenalty &&
                opponents.isNotEmpty() -> {
                pendingTwoEntry = entry
                pendingTwoIsDrawn = isDrawn
            }
            isDrawn -> onPlayDrawnCard(null, null)
            else -> onPlayCard(entry.slotRef, null, null)
        }
    }

    val showCallSingleFab = hkState.phase == HaftKhabisPhase.PLAYING &&
        hkState.config.enforceSingleCardCallout &&
        isMyTurn &&
        !hasPendingDealOp &&
        drawnChoice == null &&
        hkState.pendingDrawCount == 0 &&
        localHand.size == 2 &&
        hasPlayableInHand &&
        localId !in hkState.singleCardCalledPlayers

    val dealKey = "hk:${hkState.matchId}:${hkState.roundIndex}"
    val dealPlan = remember(dealKey, localHand.isNotEmpty(), opponents.size) {
        TabletopDealingPlanner.buildRoundRobinDealPlan(
            dealKey = dealKey,
            localHandCount = localHand.size,
            opponentHandCounts = opponents.map { hkState.handCountsByPlayer[it] ?: 7 },
            includeStarterTableCard = true
        )
    }
    val dealController = rememberTabletopDealController(dealKey = dealKey, plan = dealPlan)

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current
    val feedback: JamBaziFeedbackController? = LocalJamBaziFeedback.current
    val haptics = rememberTabletopHaptics()
    val view = LocalView.current
    var isEmoteStripOpen by remember { mutableStateOf(false) }

    val topCard = hkState.topDiscardCard
    val topRank = topCard?.rank
    val isEvilCardActive = topRank == PlayingRank.SEVEN || topRank == PlayingRank.ACE || topRank == PlayingRank.JACK
    val evilTriggerKey = if (topCard != null && isEvilCardActive && hkState.turnCounter > 0) {
        "hk_evil:${hkState.roundIndex}:${hkState.turnCounter}:${topCard.toCode()}"
    } else null
    val shakeOffsetPx = rememberTabletopImpactShakePx(triggerKey = evilTriggerKey)

    val targetSuitTint = when (hkState.activeSuit) {
        PlayingSuit.HEARTS, PlayingSuit.DIAMONDS -> PlayingCardRedSuit
        PlayingSuit.SPADES, PlayingSuit.CLUBS -> SaffronGold
        null -> Color.Transparent
    }
    val animatedSuitTint by animateColorAsState(
        targetValue = targetSuitTint,
        animationSpec = tween(durationMillis = 360),
        label = "hkSuitAmbientTint"
    )

    // موتور انیمیشن پرواز کارت + گزارش زنده وضعیت بازی
    var previousHkState by remember(hkState.matchId, hkState.roundIndex) {
        mutableStateOf<HaftKhabisMatchState?>(null)
    }
    var lastTurnReportFa by remember(hkState.matchId, hkState.roundIndex) {
        mutableStateOf<String?>(null)
    }
    var activeFlight by remember(hkState.matchId, hkState.roundIndex) {
        mutableStateOf<HaftKhabisFlightEvent?>(null)
    }
    // Retain the previously settled discard card underneath while the new card is mid-flight
    // so the player NEVER sees two copies of the same card simultaneously (double-card ghosting).
    var lastSettledTopDiscardCard by remember(hkState.matchId, hkState.roundIndex) {
        mutableStateOf<StandardPlayingCard?>(hkState.topDiscardCard)
    }
    var arenaImpactEvent by remember(hkState.matchId, hkState.roundIndex) {
        mutableStateOf<ArenaImpactEvent?>(null)
    }
    val flightProgress = remember { Animatable(1f) }

    LaunchedEffect(
        hkState.turnCounter,
        hkState.discardPileSlots.size,
        hkState.handCountsByPlayer,
        animationsEnabled,
        animationSpeed
    ) {
        val prev = previousHkState
        previousHkState = hkState
        if (prev == null) {
            activeFlight = null
            lastSettledTopDiscardCard = hkState.topDiscardCard
            flightProgress.snapTo(1f)
            return@LaunchedEffect
        }

        val increasedSeat = hkState.handCountsByPlayer.entries.firstOrNull { (pid, newCnt) ->
            newCnt > (prev.handCountsByPlayer[pid] ?: 0)
        }
        val discardChanged = hkState.discardPileSlots.size > prev.discardPileSlots.size && hkState.topDiscardCard != null

        if (discardChanged) {
            val actorId = prev.currentTurnPlayerId ?: localId
            val actorRaw = room.participants[actorId]?.displayName ?: actorId.value.take(6)
            val actorShort = if (actorId == localId) "شما" else shortTabletopPlayerName(actorRaw, actorId).first
            val played = hkState.topDiscardCard
            lastTurnReportFa = when {
                played.rank == PlayingRank.JACK && hkState.activeSuit != null ->
                    "$actorShort سرباز بازی کرد — خال به ${hkState.activeSuit.titleFa} تغییر یافت"
                played.rank == PlayingRank.SEVEN ->
                    "$actorShort ${played.displayTitleFa()} انداخت (+${PersianDigits.format(hkState.pendingDrawCount)} جریمه)"
                played.rank == PlayingRank.ACE ->
                    "$actorShort آس پرش بازی کرد"
                played.rank == PlayingRank.TEN ->
                    "$actorShort ۱۰ برگشت بازی کرد"
                played.rank == PlayingRank.EIGHT && hkState.config.enableEightExtraTurn ->
                    "$actorShort ۸ جایزه انداخت (نوبت اضافه)"
                played.rank == PlayingRank.TWO && hkState.config.enableTwoTargetPenalty ->
                    "$actorShort ۲ خبیث انداخت (+۱ جریمه)"
                actorId == localId ->
                    "شما ${played.displayTitleFa()} انداختید"
                else ->
                    "$actorShort ${played.displayTitleFa()} انداخت"
            }

            arenaImpactEvent = when (played.rank) {
                PlayingRank.SEVEN -> ArenaImpactEvent(
                    key = "hk_7:${hkState.roundIndex}:${hkState.turnCounter}:${hkState.pendingDrawCount}",
                    iconRes = R.drawable.ic_uno_penalty_burst,
                    labelFa = "+${PersianDigits.format(hkState.pendingDrawCount.coerceAtLeast(2))} جریمه!",
                    accentColor = HaftKhabisPenaltyRed
                )
                PlayingRank.TWO -> if (hkState.config.enableTwoTargetPenalty) {
                    ArenaImpactEvent(
                        key = "hk_2:${hkState.roundIndex}:${hkState.turnCounter}",
                        iconRes = R.drawable.ic_uno_penalty_burst,
                        labelFa = "+۱ جریمه!",
                        accentColor = HaftKhabisPenaltyRed
                    )
                } else null
                PlayingRank.ACE -> ArenaImpactEvent(
                    key = "hk_A:${hkState.roundIndex}:${hkState.turnCounter}",
                    iconRes = R.drawable.ic_uno_skip_shield,
                    labelFa = "آس پرش!",
                    accentColor = HkPalette.BrassBright
                )
                PlayingRank.TEN -> ArenaImpactEvent(
                    key = "hk_10:${hkState.roundIndex}:${hkState.turnCounter}",
                    iconRes = R.drawable.ic_uno_reverse_ring,
                    labelFa = "برگشت جهت!",
                    accentColor = HkPalette.BrassBright,
                    spinIcon = true
                )
                PlayingRank.JACK -> ArenaImpactEvent(
                    key = "hk_J:${hkState.roundIndex}:${hkState.turnCounter}:${hkState.activeSuit}",
                    iconRes = hkState.activeSuit?.let { PlayingCardAssetCatalog.suitEmblemDrawableRes(it) }
                        ?: R.drawable.ic_uno_wild_prism,
                    labelFa = "تغییر خال!",
                    accentColor = HkPalette.BrassBright
                )
                PlayingRank.EIGHT -> if (hkState.config.enableEightExtraTurn) {
                    ArenaImpactEvent(
                        key = "hk_8:${hkState.roundIndex}:${hkState.turnCounter}",
                        iconRes = R.drawable.ic_uno_wild_prism,
                        labelFa = "نوبت اضافه!",
                        accentColor = SaffronGoldLight
                    )
                } else null
                else -> null
            }

            val isSpecialMove = played.rank == PlayingRank.SEVEN ||
                played.rank == PlayingRank.TWO ||
                played.rank == PlayingRank.ACE ||
                played.rank == PlayingRank.TEN ||
                played.rank == PlayingRank.JACK
            if (isSpecialMove) {
                haptics.accentPulse()
            } else {
                haptics.lightTap()
            }

            if (animationsEnabled) {
                // Keep previous discard card visible underneath during flight; swap cleanly on landing.
                lastSettledTopDiscardCard = prev.topDiscardCard
                GameSfxSynthesizer.play(
                    if (played.rank == PlayingRank.SEVEN || played.rank == PlayingRank.TWO) {
                        GameSfxCue.HIT_EXPLOSION
                    } else {
                        GameSfxCue.CARD_FLIP
                    },
                    enabled = feedback?.soundEnabled != false
                )
                activeFlight = HaftKhabisFlightEvent.PlayToDiscard(
                    id = hkState.turnCounter * 10 + 1,
                    actorId = actorId,
                    card = played
                )
                flightProgress.snapTo(0f)
                flightProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = GamePacingConfig.cardFlyMs(animationSpeed),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            lastSettledTopDiscardCard = hkState.topDiscardCard
        } else if (increasedSeat != null) {
            val receiverId = increasedSeat.key
            val delta = increasedSeat.value - (prev.handCountsByPlayer[receiverId] ?: 0)
            val recRaw = room.participants[receiverId]?.displayName ?: receiverId.value.take(6)
            val recShort = if (receiverId == localId) "شما" else shortTabletopPlayerName(recRaw, receiverId).first
            lastTurnReportFa = "$recShort ${PersianDigits.format(delta)} کارت از دسته کشید"
            if (delta >= 2) {
                haptics.accentPulse()
            } else {
                haptics.lightTap()
            }

            if (animationsEnabled) {
                GameSfxSynthesizer.play(GameSfxCue.CARD_DEAL_SOFT, enabled = feedback?.soundEnabled != false)
                activeFlight = HaftKhabisFlightEvent.DrawFromDeck(
                    id = hkState.turnCounter * 10 + hkState.handCountsByPlayer.values.sum(),
                    receiverId = receiverId,
                    drawCount = delta
                )
                flightProgress.snapTo(0f)
                flightProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = GamePacingConfig.cardFlyMs(animationSpeed),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            lastSettledTopDiscardCard = hkState.topDiscardCard
        } else {
            lastSettledTopDiscardCard = hkState.topDiscardCard
        }
        activeFlight = null
    }

    val liveStatusPillText = remember(
        lastTurnReportFa,
        hkState.phase,
        hkState.currentTurnPlayerId,
        hasPendingDealOp,
        room.participants,
        localId
    ) {
        val turnId = hkState.currentTurnPlayerId
        val turnPart = when {
            hasPendingDealOp -> "در حال کشیدن کارت..."
            hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK && isMyTurn -> "خال آغازین میز را انتخاب کنید"
            turnId == localId -> "نوبت شماست — کارت هم‌خال یا هم‌عدد بازی کنید"
            turnId != null -> {
                val raw = room.participants[turnId]?.displayName ?: turnId.value.take(6)
                "نوبت ${shortTabletopPlayerName(raw, turnId).first}..."
            }
            else -> ""
        }
        val move = lastTurnReportFa
        when {
            move != null && turnPart.isNotBlank() && turnId == localId -> "$move • نوبت شماست"
            move != null && turnPart.isNotBlank() -> "$move • $turnPart"
            move != null -> move
            else -> turnPart
        }
    }

    HaftKhabisWoodFeltTableShell(
        penaltyActive = hkState.pendingDrawCount > 0,
        suitTint = animatedSuitTint
    ) {
        // چیدمان قفل‌شده تمام‌صفحه بدون اسکرول عمودی برای تمام بازی‌های ۲ تا ۸+ نفره
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { translationX = shakeOffsetPx }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            if (activeFlight != null && ev.changes.any { it.pressed && !it.previousPressed }) {
                                activeFlight = null
                            }
                        }
                    }
                }
                .testTag("haft_khabis_gameplay_screen")
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val isCompactViewport = isLandscape || isCompactPortrait
            val isTwoRowHand = localHand.size > 11
            val hasSideSeats = seatPartition.leftSeat != null || seatPartition.rightSeat != null
            val hasBottomBar = (drawnChoice != null && isMyTurn) || (selectedHandEntry != null && canPlaySelectedEntry)
            val isTightBudget = isCompactViewport || maxHeight < 660.dp || hasBottomBar || isTwoRowHand

            val centerCardWidth = when {
                isLandscape -> 58.dp
                isCompactPortrait -> 52.dp
                isTightBudget -> 66.dp
                else -> 78.dp
            }
            val centerCardHeight = (centerCardWidth.value * 1.42f).roundToInt().dp

            val handCardWidth = when {
                isTwoRowHand && isCompactViewport -> 44.dp
                isTwoRowHand -> 54.dp
                isLandscape -> 56.dp
                isCompactPortrait -> 50.dp
                else -> 68.dp
            }
            val handCardHeight = (handCardWidth.value * 1.42f).roundToInt().dp

            @Composable
            fun RenderTopOpponentsStrip() {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val topList = seatPartition.topArcSeats
                    TabletopOpponentsPerimeter(
                        opponentCount = topList.size,
                        modifier = Modifier.testTag("hk_opponents_strip")
                    ) { idx, seatMod ->
                        val oppId = topList[idx]
                        val oppRawName = room.participants[oppId]?.displayName ?: oppId.value.take(10)
                        val count = hkState.handCountsByPlayer[oppId] ?: 0
                        val cumPts = hkState.cumulativePenaltyScores[oppId] ?: 0
                        val isTurn = hkState.currentTurnPlayerId == oppId
                        val calledSingle = oppId in hkState.singleCardCalledPlayers
                        val isVulnerable = hkState.singleCardVulnerablePlayerId == oppId &&
                            count == 1 &&
                            !calledSingle &&
                            hkState.config.enforceSingleCardCallout &&
                            !hasPendingDealOp

                        TabletopTopPeripheralSeat(
                            playerId = oppId,
                            rawName = oppRawName,
                            avatarToken = snapshot.participantAvatars[oppId],
                            cardCount = count,
                            isTurn = isTurn,
                            isUnoStyle = false,
                            isDarkFlipSide = false,
                            compactMode = isCompactViewport,
                            denseArc = topList.size >= 3,
                            seatTag = "hk_opponent_badge_${oppId.value}",
                            modifier = seatMod,
                            scoreSuffix = if (hkState.config.isMultiRound && !isCompactViewport) {
                                "${hkBidiIsolate(PersianDigits.format(cumPts))} منفی"
                            } else null,
                            statusBadgeText = when {
                                calledSingle -> "تک کارت!"
                                count == 1 -> "۱ کارت!"
                                else -> null
                            },
                            statusBadgeColor = HkPalette.PenaltyRed,
                            catchButtonTag = if (isVulnerable) "hk_catch_single_${oppId.value}" else null,
                            catchButtonLabel = if (isVulnerable) "مچ‌گیری!" else null,
                            onCatchClick = if (isVulnerable) {
                                {
                                    haptics.accentPulse()
                                    onCatchForgotSingleCard(oppId)
                                }
                            } else null
                        )
                    }
                }
            }

            @Composable
            fun RenderUtilityButtons() {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 3.dp else 4.dp)
                ) {
                    LocalInGameUtilityHudActions.current?.invoke()
                    Surface(
                        shape = CircleShape,
                        color = HkPalette.ObsidianPlaque,
                        border = BorderStroke(0.8.dp, HkPalette.BrassMid.copy(alpha = 0.45f)),
                        modifier = Modifier.size(if (isCompactViewport) 28.dp else 32.dp)
                    ) {
                        IconButton(
                            onClick = onProposeEarlyTermination,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("hk_propose_early_term_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = "پیشنهاد پایان زودهنگام بازی",
                                tint = HkPalette.IvoryCream,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = HkPalette.ObsidianPlaque,
                        border = BorderStroke(0.8.dp, HkPalette.BrassMid.copy(alpha = 0.45f)),
                        modifier = Modifier.size(if (isCompactViewport) 28.dp else 32.dp)
                    ) {
                        IconButton(
                            onClick = { showLeaveDialog = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("hk_leave_room_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "خروج امن از اتاق",
                                tint = Color(0xFFFF8A80),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ۱. نوار گوشه‌های بالا + حریفان بالایی (تطبیقی برای Landscape تک‌خطی و موبایل کوچک دوخطی)
                when {
                    isLandscape -> {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        HaftKhabisCompactRoundPlaque(
                                            roundIndex = hkState.roundIndex,
                                            penaltyScore = hkState.cumulativePenaltyScores[localId] ?: 0,
                                            penaltyLimit = hkState.config.penaltyLimit,
                                            isMultiRound = hkState.config.isMultiRound,
                                            compact = true,
                                            landscape = true
                                        )
                                        if (liveRemainingMs != null) {
                                            CompactGamePhaseTimerPill(
                                                remainingMs = liveRemainingMs,
                                                urgentThresholdSec = 3,
                                                warningThresholdSec = 10,
                                                unitSuffix = "ث",
                                                testTag = "hk_turn_timer_chip"
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    RenderTopOpponentsStrip()
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    LocalSessionChatAction.current?.let { chatTrigger ->
                                        Box(
                                            modifier = Modifier.size(28.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            chatTrigger()
                                        }
                                    }
                                    RenderUtilityButtons()
                                }
                            }
                        }
                    }

                    isCompactPortrait -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            HaftKhabisCompactRoundPlaque(
                                                roundIndex = hkState.roundIndex,
                                                penaltyScore = hkState.cumulativePenaltyScores[localId] ?: 0,
                                                penaltyLimit = hkState.config.penaltyLimit,
                                                isMultiRound = hkState.config.isMultiRound,
                                                compact = true,
                                                landscape = false
                                            )
                                        }
                                        LocalSessionChatAction.current?.let { chatTrigger ->
                                            Box(
                                                modifier = Modifier.size(28.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                chatTrigger()
                                            }
                                        }
                                        if (liveRemainingMs != null) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                CompactGamePhaseTimerPill(
                                                    remainingMs = liveRemainingMs,
                                                    urgentThresholdSec = 3,
                                                    warningThresholdSec = 10,
                                                    unitSuffix = "ث",
                                                    testTag = "hk_turn_timer_chip"
                                                )
                                            }
                                        }
                                    }
                                    RenderUtilityButtons()
                                }
                            }
                            RenderTopOpponentsStrip()
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.align(Alignment.TopStart),
                                        horizontalAlignment = Alignment.Start,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            HaftKhabisCompactRoundPlaque(
                                                roundIndex = hkState.roundIndex,
                                                penaltyScore = hkState.cumulativePenaltyScores[localId] ?: 0,
                                                penaltyLimit = hkState.config.penaltyLimit,
                                                isMultiRound = hkState.config.isMultiRound,
                                                compact = false,
                                                landscape = false
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            LocalSessionChatAction.current?.let { chatTrigger ->
                                                Box(
                                                    modifier = Modifier.size(32.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    chatTrigger()
                                                }
                                            }
                                            if (liveRemainingMs != null) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                    CompactGamePhaseTimerPill(
                                                        remainingMs = liveRemainingMs,
                                                        urgentThresholdSec = 3,
                                                        warningThresholdSec = 10,
                                                        unitSuffix = "ث",
                                                        testTag = "hk_turn_timer_chip"
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = if (seatPartition.topArcSeats.size >= 2) 44.dp else 36.dp)
                                    ) {
                                        RenderTopOpponentsStrip()
                                    }

                                    Box(modifier = Modifier.align(Alignment.TopEnd)) {
                                        RenderUtilityButtons()
                                    }
                                }
                            }
                        }
                    }
                }

                if (room.activeVote?.isOpen == true) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                        HaftKhabisEarlyTerminationBanner(
                            vote = room.activeVote,
                            localPlayerId = localId,
                            onVote = onCastEarlyTerminationVote
                        )
                    }
                }

                if (hkState.dealerUnavailable) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = "پخش‌کننده کارت‌ها از اتاق خارج شده است؛ بازی با امتیازهای قبلی بسته می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (!errorFa.isNullOrBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                        ErrorMessageCard(message = errorFa, testTag = "hk_error_banner")
                    }
                }

                // ۲. عرصه باز مرکزی روی میز تمام‌صفحه + صندلی‌های کناری چپ و راست
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("hk_center_arena")
                ) {
                    if (animationsEnabled && evilTriggerKey != null && hkState.pendingDrawCount > 0) {
                        FloatingDeltaPopup(
                            text = "+${PersianDigits.format(hkState.pendingDrawCount)} جریمه!",
                            trigger = evilTriggerKey,
                            positive = false,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 18.dp)
                                .zIndex(12f)
                        )
                    }
                    if (hasSideSeats) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(2f)
                            ) {
                                seatPartition.leftSeat?.let { oppId ->
                                    val oppRawName = room.participants[oppId]?.displayName ?: oppId.value.take(10)
                                    val count = hkState.handCountsByPlayer[oppId] ?: 0
                                    val cumPts = hkState.cumulativePenaltyScores[oppId] ?: 0
                                    val isTurn = hkState.currentTurnPlayerId == oppId
                                    val calledSingle = oppId in hkState.singleCardCalledPlayers
                                    val isVulnerable = hkState.singleCardVulnerablePlayerId == oppId &&
                                        count == 1 &&
                                        !calledSingle &&
                                        hkState.config.enforceSingleCardCallout &&
                                        !hasPendingDealOp

                                    TabletopSidePeripheralSeat(
                                        playerId = oppId,
                                        rawName = oppRawName,
                                        cardCount = count,
                                        isTurn = isTurn,
                                        isLeftEdge = true,
                                        isUnoStyle = false,
                                        isDarkFlipSide = false,
                                        compactMode = isCompactViewport,
                                        seatTag = "hk_opponent_badge_${oppId.value}",
                                        scoreSuffix = if (hkState.config.isMultiRound) "${PersianDigits.format(cumPts)}-" else null,
                                        statusBadgeText = when {
                                            calledSingle -> "تک!"
                                            count == 1 -> "۱!"
                                            else -> null
                                        },
                                        statusBadgeColor = HaftKhabisPenaltyRed,
                                        catchButtonTag = if (isVulnerable) "hk_catch_single_${oppId.value}" else null,
                                        catchButtonLabel = if (isVulnerable) "مچ‌گیری!" else null,
                                        onCatchClick = if (isVulnerable) {
                                            {
                                                haptics.accentPulse()
                                                onCatchForgotSingleCard(oppId)
                                            }
                                        } else null,
                                        modifier = Modifier.align(Alignment.CenterStart)
                                    )
                                }

                                seatPartition.rightSeat?.let { oppId ->
                                    val oppRawName = room.participants[oppId]?.displayName ?: oppId.value.take(10)
                                    val count = hkState.handCountsByPlayer[oppId] ?: 0
                                    val cumPts = hkState.cumulativePenaltyScores[oppId] ?: 0
                                    val isTurn = hkState.currentTurnPlayerId == oppId
                                    val calledSingle = oppId in hkState.singleCardCalledPlayers
                                    val isVulnerable = hkState.singleCardVulnerablePlayerId == oppId &&
                                        count == 1 &&
                                        !calledSingle &&
                                        hkState.config.enforceSingleCardCallout &&
                                        !hasPendingDealOp

                                    TabletopSidePeripheralSeat(
                                        playerId = oppId,
                                        rawName = oppRawName,
                                        cardCount = count,
                                        isTurn = isTurn,
                                        isLeftEdge = false,
                                        isUnoStyle = false,
                                        isDarkFlipSide = false,
                                        compactMode = isCompactViewport,
                                        seatTag = "hk_opponent_badge_${oppId.value}",
                                        scoreSuffix = if (hkState.config.isMultiRound) "${PersianDigits.format(cumPts)}-" else null,
                                        statusBadgeText = when {
                                            calledSingle -> "تک!"
                                            count == 1 -> "۱!"
                                            else -> null
                                        },
                                        statusBadgeColor = HaftKhabisPenaltyRed,
                                        catchButtonTag = if (isVulnerable) "hk_catch_single_${oppId.value}" else null,
                                        catchButtonLabel = if (isVulnerable) "مچ‌گیری!" else null,
                                        onCatchClick = if (isVulnerable) {
                                            {
                                                haptics.accentPulse()
                                                onCatchForgotSingleCard(oppId)
                                            }
                                        } else null,
                                        modifier = Modifier.align(Alignment.CenterEnd)
                                    )
                                }
                            }
                        }
                    }

                    // کمان برنجی جهت چرخش بازی در مرکز میز
                    HaftKhabisDirectionArcRing(
                        diameter = when {
                            isLandscape -> 178.dp
                            isCompactPortrait -> 160.dp
                            else -> 228.dp
                        },
                        clockwise = hkState.playDirection == HaftKhabisPlayDirection.CLOCKWISE,
                        penaltyActive = hkState.pendingDrawCount > 0,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    // محتوای میانی میز: خال فعال، جهت، دسته کشیدن و کارت رویی + پنل نوبت/خال آغازین
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (hasSideSeats) {
                                    if (isCompactViewport) 42.dp else 54.dp
                                } else {
                                    14.dp
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 4.dp else 7.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 5.dp else 6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HaftKhabisActiveSuitMedallion(
                                suit = hkState.activeSuit,
                                compact = isCompactViewport,
                                modifier = Modifier.testTag("hk_active_suit_badge")
                            )

                            if (hkState.pendingDrawCount > 0) {
                                HaftKhabisPenaltyStackPill(
                                    pendingCount = hkState.pendingDrawCount,
                                    compact = isCompactViewport,
                                    modifier = Modifier.testTag("hk_pending_penalty_badge")
                                )
                            }

                            HaftKhabisDirectionPill(
                                clockwise = hkState.playDirection == HaftKhabisPlayDirection.CLOCKWISE,
                                compact = isCompactViewport,
                                modifier = Modifier.testTag("hk_direction_badge")
                            )
                        }

                        if (hkState.eightBonusActiveForPlayerId != null &&
                            hkState.eightBonusActiveForPlayerId == hkState.currentTurnPlayerId
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SaffronGold,
                                modifier = Modifier.testTag("hk_eight_bonus_badge")
                            ) {
                                Text(
                                    text = "نوبت جایزه کارت ۸ فعال است!",
                                    style = hkTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                                    fontWeight = FontWeight.Black,
                                    color = SaffronGoldInkFallback,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val hasOpeningPrompt = hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK && isMyTurn
                        val drawBlockedByPlayable = isMyTurn &&
                            hkState.phase == HaftKhabisPhase.PLAYING &&
                            !hasPendingDealOp &&
                            drawnChoice == null &&
                            hkState.pendingDrawCount == 0 &&
                            hasPlayableInHand

                        val drawClickable = isMyTurn &&
                            hkState.phase == HaftKhabisPhase.PLAYING &&
                            !hasPendingDealOp &&
                            drawnChoice == null &&
                            (hkState.pendingDrawCount > 0 || !hasPlayableInHand)

                        val renderCenterPiles: @Composable () -> Unit = {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 14.dp else 20.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HaftKhabisLayeredDrawDeck(
                                        cardWidth = centerCardWidth,
                                        cardHeight = centerCardHeight,
                                        remainingCount = hkState.remainingDrawPileCount(),
                                        pendingPenaltyCount = hkState.pendingDrawCount,
                                        isDimmed = drawBlockedByPlayable,
                                        onClick = if (drawClickable) {
                                            {
                                                if (hkState.pendingDrawCount > 0) {
                                                    haptics.accentPulse()
                                                    onAcceptPenalty()
                                                } else {
                                                    haptics.lightTap()
                                                    onDrawCard()
                                                }
                                            }
                                        } else null,
                                        modifier = Modifier.testTag("hk_draw_pile_button")
                                    )

                                    val isCardFlyingToDiscard = activeFlight is HaftKhabisFlightEvent.PlayToDiscard
                                    val visibleDiscardCard = if (isCardFlyingToDiscard) {
                                        lastSettledTopDiscardCard
                                    } else {
                                        topCard
                                    }
                                    if (visibleDiscardCard != null) {
                                        val highlightTop = !isCardFlyingToDiscard && (
                                            lastTurnReportFa != null ||
                                                hkState.phase == HaftKhabisPhase.ROUND_RESULTS ||
                                                hkState.phase == HaftKhabisPhase.MATCH_FINISHED
                                            )
                                        HaftKhabisDiscardPileStack(
                                            card = visibleDiscardCard,
                                            specialTagFa = HaftKhabisMatchState.specialCardBadgeFa(visibleDiscardCard, hkState.config),
                                            discardCount = hkState.discardPileSlots.size.coerceAtLeast(1),
                                            cardWidth = centerCardWidth,
                                            cardHeight = centerCardHeight,
                                            isHighlighted = highlightTop,
                                            highlightTint = if (highlightTop) SaffronGold.copy(alpha = 0.78f) else null,
                                            modifier = Modifier.testTag("hk_top_discard_card")
                                        )
                                    }
                                }
                            }
                        }

                        if (!hasOpeningPrompt) {
                            renderCenterPiles()
                        }

                        if (drawBlockedByPlayable) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HkPalette.ObsidianPlaque,
                                border = BorderStroke(0.9.dp, CardSelectionEmerald.copy(alpha = 0.72f)),
                                modifier = Modifier.testTag("hk_draw_blocked_hint")
                            ) {
                                Text(
                                    text = "کارت قابل بازی دارید — کارت روشن را لمس کنید",
                                    style = hkTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 11.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = HkPalette.EmeraldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK) {
                            if (isMyTurn) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = HkPalette.WalnutCard,
                                    border = BorderStroke(1.4.dp, hkBrassBorderBrush()),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 360.dp)
                                        .testTag("hk_opening_suit_picker")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(if (isCompactViewport) 8.dp else 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "کارت آغازین سرباز است — خال میز را برگزینید:",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = HkPalette.BrassBright,
                                            textAlign = TextAlign.Center
                                        )
                                        PlayingSuitGridSelector(
                                            testTagPrefix = "hk_opening_suit",
                                            onSelectSuit = { suit ->
                                                haptics.accentPulse()
                                                onChooseOpeningSuit(suit)
                                            }
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xBA070B14)
                                ) {
                                    Text(
                                        text = "در انتظار انتخاب خال آغازین توسط بازیکن اول...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        } else if (isMyTurn &&
                            hkState.phase == HaftKhabisPhase.PLAYING &&
                            hkState.pendingDrawCount > 0 &&
                            !hasPendingDealOp &&
                            drawnChoice == null
                        ) {
                            Button(
                                onClick = onAcceptPenalty,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HaftKhabisPenaltyRed,
                                    contentColor = PlayingCardIvoryFace
                                ),
                                modifier = Modifier
                                    .heightIn(min = if (isCompactViewport) 36.dp else 44.dp)
                                    .testTag("hk_accept_penalty_button")
                            ) {
                                Text(
                                    text = "پذیرش جریمه (+${PersianDigits.format(hkState.pendingDrawCount)} کارت)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val turnOwnerName = hkState.currentTurnPlayerId?.let { pid ->
                                    if (pid == localId) {
                                        "نوبت شماست!"
                                    } else {
                                        val raw = room.participants[pid]?.displayName ?: pid.value.take(8)
                                        "نوبت ${shortTabletopPlayerName(raw, pid).first}"
                                    }
                                } ?: ""
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isMyTurn) Color(0xEB0B4F4A) else Color(0xBA070B14),
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (isMyTurn) CardSelectionEmerald else Color(0x3DFFFFFF)
                                    ),
                                    modifier = Modifier.testTag("hk_turn_banner")
                                ) {
                                    Text(
                                        text = if (hasPendingDealOp) "در حال پخش کارت..." else turnOwnerName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                if (localId in hkState.singleCardCalledPlayers) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SaffronGold
                                    ) {
                                        Text(
                                            text = "تک کارت اعلام شد ✓",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SaffronGoldInkFallback,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (hasOpeningPrompt) {
                            renderCenterPiles()
                        }
                    }

                    // روبان نوبت داخل ناحیه باز بالایی میز (بدون هم‌پوشانی با حریفان بالا)
                    TurnAnnouncementRibbon(
                        text = "نوبت شما!",
                        triggerKey = if (isMyTurn && hkState.phase == HaftKhabisPhase.PLAYING) {
                            "hk_turn:${hkState.roundIndex}:${hkState.turnCounter}"
                        } else null,
                        accentColor = SaffronGoldLight,
                        backgroundColor = Color(0xE80A291F),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (isCompactViewport) 6.dp else 12.dp)
                            .zIndex(24f)
                    )
                }

                // ۳. بخش پایینی قفل‌شده: نوار گزارش زنده وضعیت + دکمه تک کارت + نوار تأیید/تصمیم + بادبزن دست
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 2.dp else 4.dp)
                ) {
                    if (drawnChoice != null && isMyTurn) {
                        val drawnCard = drawnEntry?.card
                        val canPlayDrawn = drawnCard != null && hkState.isCardPlayable(drawnCard)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = HkPalette.WalnutCard.copy(alpha = 0.94f),
                            border = BorderStroke(1.1.dp, CardSelectionEmerald.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .testTag("hk_drawn_choice_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = if (isCompactViewport) 4.dp else 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (drawnCard != null) {
                                        "کارت کشیده‌شده: ${drawnCard.displayTitleFa()}"
                                    } else {
                                        "در حال آماده‌سازی..."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = HkPalette.IvoryCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val entry = drawnEntry ?: return@Button
                                        haptics.lightTap()
                                        triggerPlayEntry(entry, true)
                                    },
                                    enabled = canPlayDrawn,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HkPalette.EmeraldAccent,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(if (isCompactViewport) 32.dp else 38.dp)
                                        .testTag("hk_play_drawn_button")
                                ) {
                                    Text("بازی کردن", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.lightTap()
                                        onPassAfterDraw()
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HkPalette.IvoryCream),
                                    border = BorderStroke(0.9.dp, HkPalette.BrassMid.copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(if (isCompactViewport) 32.dp else 38.dp)
                                        .testTag("hk_pass_after_draw_button")
                                ) {
                                    Text("رد کردن", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    } else if (selectedHandEntry != null && canPlaySelectedEntry) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = HkPalette.WalnutCard.copy(alpha = 0.94f),
                            border = BorderStroke(1.2.dp, CardSelectionEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .testTag("hk_selected_card_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = if (isCompactViewport) 4.dp else 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "انتخاب: ${selectedHandEntry.card.displayTitleFa()} (برای بازی دوباره لمس کنید)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { triggerPlayEntry(selectedHandEntry, false) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChaharBargSurEmerald,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(if (isCompactViewport) 34.dp else 38.dp)
                                        .testTag("hk_play_selected_button")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("بازی کردن", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (liveStatusPillText.isNotBlank()) {
                                val hasLastMove = lastTurnReportFa != null
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (hasLastMove) Color(0xD90A101E) else Color(0xBA070B14),
                                    border = BorderStroke(
                                        if (hasLastMove) 1.dp else 0.8.dp,
                                        if (hasLastMove) SaffronGold.copy(alpha = 0.72f) else Color(0x44D9B25F)
                                    ),
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .widthIn(max = 330.dp)
                                        .testTag("hk_live_status_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (hasLastMove) {
                                            LastMoveBadgeChip(accentColor = SaffronGold)
                                        }
                                        Text(
                                            text = liveStatusPillText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = if (isCompactViewport) 9.5.sp else 11.sp
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFF3F6FC),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .testTag("hk_action_banner")
                                        )
                                    }
                                }
                            }
                            if (showCallSingleFab) {
                                Button(
                                    onClick = {
                                        haptics.accentPulse()
                                        onCallSingleCard()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HaftKhabisPenaltyRed,
                                        contentColor = PlayingCardIvoryFace
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(if (isCompactViewport) 30.dp else 34.dp)
                                        .testTag("hk_call_single_card_button")
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_uno_callout_megaphone),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "تک کارت!",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            TabletopEmoteTriggerButton(
                                isOpen = isEmoteStripOpen,
                                onToggle = { isEmoteStripOpen = !isEmoteStripOpen },
                                compact = isCompactViewport
                            )
                        }
                    }

                    // دست بادبزنی کارت‌های بازیکن در پایین با ترتیب Z طبیعی (چپ‌به‌راست بدون پوشاندن گوشه همسایه)
                    val drawnCanBePlayed = drawnEntry?.card?.let { hkState.isCardPlayable(it) } == true
                    val renderHandItem: @Composable (Int, HaftKhabisLocalCardEntry) -> Unit = { idx, entry ->
                        val isDrawnEntry = isMyTurn && drawnChoice?.drawnSlotRef == entry.slotRef
                        val canPlayCard = isMyTurn &&
                            hkState.phase == HaftKhabisPhase.PLAYING &&
                            !hasPendingDealOp &&
                            drawnChoice == null &&
                            hkState.isCardPlayable(entry.card)
                        val isSelected = selectedHandSlotRef == entry.slotRef
                        val isCardRevealed = dealController.isLocalCardRevealed(idx, localHand.size)
                        StandardPlayingCardFace(
                            card = entry.card,
                            isSelected = isSelected || isDrawnEntry,
                            isPlayable = (canPlayCard && !isSelected) || (isDrawnEntry && drawnCanBePlayed),
                            isDimmed = (isMyTurn && drawnChoice != null && !isDrawnEntry) ||
                                (isMyTurn && !canPlayCard && drawnChoice == null) ||
                                (selectedHandSlotRef != null && !isSelected),
                            specialTagFa = HaftKhabisMatchState.specialCardBadgeFa(entry.card, hkState.config),
                            cardWidth = handCardWidth,
                            cardHeight = handCardHeight,
                            onClick = if (canPlayCard) {
                                {
                                    if (isSelected) {
                                        haptics.lightTap()
                                        triggerPlayEntry(entry, false)
                                    } else {
                                        haptics.lightTap()
                                        selectedHandSlotRef = entry.slotRef
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .playableCardLift(
                                    isPlayable = (canPlayCard && !isSelected) || (isDrawnEntry && drawnCanBePlayed),
                                    isSelected = isSelected || isDrawnEntry,
                                    playableLift = if (isCompactViewport) 4.dp else 6.dp,
                                    selectedLift = if (isCompactViewport) 7.dp else 10.dp
                                )
                                .graphicsLayer { alpha = if (isCardRevealed) 1f else 0f }
                                .testTag("hk_hand_card_$idx")
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = if (drawnChoice != null && isMyTurn) 4.dp else 2.dp,
                                bottom = if (isLandscape) 4.dp else if (isCompactPortrait) 6.dp else 12.dp
                            ),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        FannedCardsRow(
                            items = localHand,
                            cardWidth = handCardWidth,
                            cardHeight = handCardHeight,
                            isSelected = {
                                selectedHandSlotRef == it.slotRef || (isMyTurn && drawnChoice?.drawnSlotRef == it.slotRef)
                            },
                            isPlayable = { entry ->
                                isMyTurn && hkState.phase == HaftKhabisPhase.PLAYING && !hasPendingDealOp && (
                                    (drawnChoice == null && hkState.isCardPlayable(entry.card)) ||
                                        (drawnChoice?.drawnSlotRef == entry.slotRef && drawnCanBePlayed)
                                    )
                            },
                            liftHeadroom = if (isLandscape) 7.dp else if (isCompactPortrait) 8.dp else 16.dp,
                            minStep = if (localHand.size > 11) 8.dp else 12.dp,
                            itemKey = { it.slotRef },
                            maxStepFraction = when {
                                localHand.size <= 4 -> 0.92f
                                localHand.size <= 7 -> 0.72f
                                localHand.size <= 11 -> 0.58f
                                else -> 0.48f
                            },
                            maxFanAngleDeg = if (localHand.size <= 4) 4.5f else 6.0f,
                            forceLtrFan = true,
                            preserveLtrNaturalZOrder = true,
                            modifier = Modifier.testTag("hk_local_hand_list"),
                            cardContent = renderHandItem
                        )
                    }
                }
            }

            HaftKhabisCardFlightOverlay(
                event = activeFlight,
                progress = flightProgress.value,
                localId = localId,
                opponents = opponents,
                centerCardWidth = centerCardWidth,
                centerCardHeight = centerCardHeight
            )
            ArenaActionImpactOverlay(
                event = arenaImpactEvent,
                compact = isCompactViewport,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isLandscape) 86.dp else if (isCompactPortrait) 108.dp else 148.dp)
                    .zIndex(28f)
            )
            RadialBurstEffectOverlay(
                triggerKey = evilTriggerKey,
                colors = listOf(HaftKhabisPenaltyRed, SaffronGold, PlayingCardIvoryFace)
            )
            TabletopEmoteOverlayLayer(
                localPlayerId = localId,
                seatOrder = hkState.seatOrder,
                isStripOpen = isEmoteStripOpen,
                onDismissStrip = { isEmoteStripOpen = false },
                peripheralSeatLayout = true,
                topClearance = if (isCompactViewport) 48.dp else 56.dp,
                bottomStripClearance = if (isCompactViewport) 118.dp else 136.dp,
                bottomBubbleClearance = if (isCompactViewport) 124.dp else 142.dp,
                compactViewport = isCompactViewport
            )
            TabletopDealingOverlay(
                controller = dealController,
                isUnoStyle = false,
                peripheralSideSeats = true
            )

            // انتخاب‌گر خال سرباز با لایه تاریک‌کننده مستقل (بدون ادغام semantics)
            val jackEntry = pendingJackEntry
            if (jackEntry != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .zIndex(30f)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    if (ev.changes.any { it.pressed && !it.previousPressed }) {
                                        pendingJackEntry = null
                                        pendingJackIsDrawn = false
                                    }
                                }
                            }
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(31f)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HaftKhabisSuitPickerCard(
                        compact = isCompactViewport,
                        landscape = isLandscape,
                        onSelectSuit = { suit ->
                            haptics.accentPulse()
                            val isDrawn = pendingJackIsDrawn
                            pendingJackEntry = null
                            pendingJackIsDrawn = false
                            if (isDrawn) {
                                onPlayDrawnCard(suit, null)
                            } else {
                                onPlayCard(jackEntry.slotRef, suit, null)
                            }
                        },
                        onDismiss = {
                            pendingJackEntry = null
                            pendingJackIsDrawn = false
                        }
                    )
                }
            }
        }
    }

    val twoEntry = pendingTwoEntry
    if (twoEntry != null) {
        val candidates = opponents.mapNotNull { room.participants[it] }
        HaftKhabisTwoTargetDialog(
            candidates = candidates,
            handCountsByPlayer = hkState.handCountsByPlayer,
            onSelectTarget = { targetId ->
                val isDrawn = pendingTwoIsDrawn
                pendingTwoEntry = null
                pendingTwoIsDrawn = false
                if (isDrawn) {
                    onPlayDrawnCard(null, targetId)
                } else {
                    onPlayCard(twoEntry.slotRef, null, targetId)
                }
            },
            onDismiss = {
                pendingTwoEntry = null
                pendingTwoIsDrawn = false
            }
        )
    }

    if (showLeaveDialog) {
        HaftKhabisLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
private fun HaftKhabisCardFlightOverlay(
    event: HaftKhabisFlightEvent?,
    progress: Float,
    localId: PlayerId,
    opponents: List<PlayerId>,
    centerCardWidth: Dp,
    centerCardHeight: Dp
) {
    if (event == null || progress >= 1f) return
    val density = LocalDensity.current
    val backStyle = LocalCardBackStyle.current
    val eased = 1f - (1f - progress) * (1f - progress)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val cardWPx = with(density) { centerCardWidth.toPx() }
        val cardHPx = with(density) { centerCardHeight.toPx() }
        val halfW = cardWPx * 0.5f
        val halfH = cardHPx * 0.5f

        when (event) {
            is HaftKhabisFlightEvent.PlayToDiscard -> {
                val startNorm = peripheralSeatAnchorNorm(event.actorId, localId, opponents)
                val endNorm = Offset(0.57f, 0.43f)
                val origin = Offset(wPx * startNorm.x, hPx * startNorm.y)
                val target = Offset(wPx * endNorm.x, hPx * endNorm.y)
                val landTiltDeg = ((event.card.suit.ordinal * 5 + event.card.rank.ordinal * 3) % 15 - 7).toFloat()
                val pos = Offset(
                    x = origin.x + (target.x - origin.x) * eased,
                    y = origin.y + (target.y - origin.y) * eased - kotlin.math.sin(eased * kotlin.math.PI).toFloat() * hPx * 0.09f
                )
                StandardPlayingCardFace(
                    card = event.card,
                    cardWidth = centerCardWidth,
                    cardHeight = centerCardHeight,
                    isPlayable = true,
                    modifier = Modifier
                        .absoluteOffset { IntOffset((pos.x - halfW).roundToInt(), (pos.y - halfH).roundToInt()) }
                        .graphicsLayer {
                            rotationZ = landTiltDeg + (1f - eased) * 14f
                            val arcBoost = kotlin.math.sin(eased * kotlin.math.PI).toFloat() * 0.12f
                            val scale = 0.94f + arcBoost
                            scaleX = scale
                            scaleY = scale
                        }
                )
            }
            is HaftKhabisFlightEvent.DrawFromDeck -> {
                val startNorm = Offset(0.43f, 0.43f)
                val endNorm = peripheralSeatAnchorNorm(event.receiverId, localId, opponents)
                val origin = Offset(wPx * startNorm.x, hPx * startNorm.y)
                val target = Offset(wPx * endNorm.x, hPx * endNorm.y)
                val count = event.drawCount.coerceIn(1, 3)
                for (i in 0 until count) {
                    val itemT = ((progress - i * 0.12f) / (1f - i * 0.12f).coerceAtLeast(0.2f)).coerceIn(0f, 1f)
                    if (itemT > 0f && itemT < 1f) {
                        val itemEased = 1f - (1f - itemT) * (1f - itemT)
                        val pos = Offset(
                            x = origin.x + (target.x - origin.x) * itemEased,
                            y = origin.y + (target.y - origin.y) * itemEased - kotlin.math.sin(itemEased * kotlin.math.PI).toFloat() * hPx * 0.06f
                        )
                        val flipW = centerCardWidth * 0.78f
                        val flipH = centerCardHeight * 0.78f
                        val isLocalDraw = event.receiverId == localId
                        if (isLocalDraw && i == 0) {
                            Card3DFlip(
                                isFaceUp = itemT > 0.55f,
                                flipDurationMs = 260,
                                backContent = {
                                    StandardPlayingCardBack(
                                        cardWidth = flipW,
                                        cardHeight = flipH,
                                        backStyle = backStyle
                                    )
                                },
                                frontContent = {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = PlayingCardIvoryFace,
                                        border = BorderStroke(1.4.dp, SaffronGoldLight),
                                        shadowElevation = 0.dp,
                                        modifier = Modifier.size(width = flipW, height = flipH)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "✦",
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Black,
                                                color = SaffronGold
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .absoluteOffset {
                                        IntOffset((pos.x - halfW * 0.78f).roundToInt(), (pos.y - halfH * 0.78f).roundToInt())
                                    }
                                    .graphicsLayer { rotationZ = (itemEased - 0.5f) * 12f }
                            )
                        } else {
                            StandardPlayingCardBack(
                                cardWidth = flipW,
                                cardHeight = flipH,
                                backStyle = backStyle,
                                modifier = Modifier
                                    .absoluteOffset {
                                        IntOffset((pos.x - halfW * 0.78f).roundToInt(), (pos.y - halfH * 0.78f).roundToInt())
                                    }
                                    .graphicsLayer {
                                        rotationZ = (itemEased - 0.5f) * 14f
                                        val arcBoost = kotlin.math.sin(itemEased * kotlin.math.PI).toFloat() * 0.10f
                                        scaleX = 1f + arcBoost
                                        scaleY = 1f + arcBoost
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayingSuitGridSelector(
    testTagPrefix: String,
    onSelectSuit: (PlayingSuit) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayingSuit.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { suit ->
                    val ink = if (suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
                    OutlinedButton(
                        onClick = { onSelectSuit(suit) },
                        border = BorderStroke(1.5.dp, ink.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PlayingCardIvoryFace,
                            contentColor = ink
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_${suit.wireCode}")
                    ) {
                        Text(
                            text = "${suit.titleFa} ${suit.symbol}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
