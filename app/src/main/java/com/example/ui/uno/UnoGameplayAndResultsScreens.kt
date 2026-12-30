package com.example.ui.uno

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoFlipSide
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoMode
import com.example.game.uno.UnoPhase
import com.example.game.uno.UnoPlayDirection
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.ClassicUnoMiniBackCard
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.TabletopSidePeripheralSeat
import com.example.ui.carddeck.TabletopTopPeripheralSeat
import com.example.ui.carddeck.partitionPeripheralOpponents
import com.example.ui.carddeck.peripheralSeatAnchorNorm
import com.example.ui.carddeck.rotateOpponentsFromLocal
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.LastMoveBadgeChip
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
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalInGameUtilityHudActions
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight
import com.example.ui.theme.TurnAnnouncementRibbon
import com.example.ui.theme.UnoBlueVivid
import com.example.ui.theme.UnoCardOnColor
import com.example.ui.theme.UnoFlipDarkArenaBack
import com.example.ui.theme.UnoFlipDarkArenaRim
import com.example.ui.theme.UnoGreenVivid
import com.example.ui.theme.UnoPenaltyCrimson
import com.example.ui.theme.UnoRedVivid
import com.example.ui.theme.UnoYellowInk
import com.example.ui.theme.UnoYellowVivid
import kotlin.math.roundToInt

@Composable
fun UnoDealingPendingScreen(
    unoState: UnoMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    UnoWoodFeltTableShell {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("uno_dealing_pending_screen"),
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
                        .widthIn(max = 400.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = UnoPalette.WalnutCard,
                    border = BorderStroke(1.6.dp, unoBrassBorderBrush()),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(color = UnoPalette.BrassBright)
                        Text(
                            text = "بُر زدن دسته‌کارت اونو",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = UnoPalette.BrassBright
                        )
                        Text(
                            text = "در حال پخش دست ${unoBidiIsolate("۷")} کارتی راند ${unoBidiIsolate(PersianDigits.format(unoState.roundIndex))}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = UnoPalette.TextMutedWarm
                        )
                        OutlinedButton(
                            onClick = { showLeaveDialog = true },
                            border = BorderStroke(1.dp, UnoPalette.BrassMid.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = UnoPalette.ObsidianPlaque,
                                contentColor = UnoPalette.IvoryCream
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("خروج از اتاق", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showLeaveDialog) {
        UnoLeaveConfirmDialog(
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
fun UnoGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    unoState: UnoMatchState,
    errorFa: String?,
    onChooseOpeningWildColor: (UnoCardColor) -> Unit,
    onPlayCard: (DeckSlotRef, UnoCardColor?, PlayerId?) -> Unit,
    onDrawCard: () -> Unit,
    onPlayDrawnCard: (UnoCardColor?, PlayerId?) -> Unit,
    onPassAfterDraw: () -> Unit,
    onAcceptPenalty: () -> Unit,
    onCallUno: () -> Unit,
    onCatchForgotUno: (PlayerId) -> Unit,
    onChallengeWildDrawFour: () -> Unit,
    onDeclineWildDrawFourChallenge: () -> Unit,
    onPlayDiscardAll: (DeckSlotRef) -> Unit = {},
    onChooseColorRouletteColor: (UnoCardColor) -> Unit = {},
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val localHand = snapshot.localUnoHand
    val isLocalEliminated = localId in unoState.eliminatedPlayerIds
    val isMyTurn = unoState.currentTurnPlayerId == localId && !isLocalEliminated
    val hasPendingDealOp = unoState.pendingDrawRequest != null || unoState.pendingHandTransfer != null

    val isFlipMode = unoState.config.mode == UnoMode.FLIP
    val isFlipDark = isFlipMode && unoState.activeFlipSide == UnoFlipSide.DARK
    val sideColors = remember(unoState.activeFlipSide) {
        UnoCardColor.colorsForSide(unoState.activeFlipSide)
    }

    var showLeaveDialog by remember { mutableStateOf(false) }
    var selectedHandSlotRef by remember { mutableStateOf<DeckSlotRef?>(null) }
    var pendingWildCardEntry by remember { mutableStateOf<UnoLocalCardEntry?>(null) }
    var pendingWildIsDrawn by remember { mutableStateOf(false) }
    var pendingTargetCardEntry by remember { mutableStateOf<UnoLocalCardEntry?>(null) }
    var pendingTargetIsDrawn by remember { mutableStateOf(false) }
    var dismissedChallengeSeq by remember { mutableStateOf<Int?>(null) }
    var isEmoteStripOpen by remember { mutableStateOf(false) }
    val haptics = rememberTabletopHaptics()

    BackHandler {
        if (pendingWildCardEntry != null) {
            pendingWildCardEntry = null
            pendingWildIsDrawn = false
        } else {
            showLeaveDialog = true
        }
    }

    val drawnChoice = unoState.drawnPlayableChoice?.takeIf { it.playerId == localId }
    val drawnEntry = remember(drawnChoice, localHand) {
        drawnChoice?.let { ch -> localHand.firstOrNull { it.slotRef == ch.drawnSlotRef } }
    }
    val isRouletteChoiceForMe = unoState.pendingColorRouletteTargetId == localId &&
        unoState.phase == UnoPhase.PLAYING &&
        !hasPendingDealOp &&
        !isLocalEliminated
    val isRouletteWaiting = unoState.pendingColorRouletteTargetId != null &&
        !isRouletteChoiceForMe &&
        unoState.phase == UnoPhase.PLAYING

    LaunchedEffect(
        unoState.phase,
        unoState.roundIndex,
        unoState.turnCounter,
        localHand,
        isMyTurn,
        drawnChoice,
        unoState.pendingColorRouletteTargetId
    ) {
        if (selectedHandSlotRef != null && (
                localHand.none { it.slotRef == selectedHandSlotRef } ||
                    !isMyTurn ||
                    drawnChoice != null ||
                    unoState.pendingColorRouletteTargetId != null
                )
        ) {
            selectedHandSlotRef = null
        }
    }

    val activeColorStyle = unoColorStyle(unoState.activeColor)
    val animatedRingColor by animateColorAsState(
        targetValue = activeColorStyle.fill,
        label = "unoActiveColorRing"
    )

    val turnTimerMs = unoState.config.turnTimerMs
    val isTimerPhase = unoState.phase == UnoPhase.PLAYING || unoState.phase == UnoPhase.OPENING_WILD_COLOR
    val isTimerActive = turnTimerMs != null && isTimerPhase
    val baseRemainingMs = if (turnTimerMs != null && isTimerPhase) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.UNO_TURN] ?: run {
            val elapsed = (snapshot.currentMonotonicMs - unoState.turnStartedAtLogicalMs).coerceAtLeast(0L)
            (turnTimerMs - elapsed).coerceAtLeast(0L)
        }
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "uno:${unoState.matchId}:${unoState.roundIndex}:${unoState.turnCounter}:${unoState.phase}:${unoState.turnStartedAtLogicalMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = isTimerActive
    )

    val opponents = remember(unoState.seatOrder, localId) {
        rotateOpponentsFromLocal(unoState.seatOrder, localId)
    }
    val activeOpponents = remember(opponents, unoState.eliminatedPlayerIds) {
        opponents.filter { it !in unoState.eliminatedPlayerIds }
    }
    val seatPartition = remember(opponents) {
        partitionPeripheralOpponents(opponents)
    }

    val hasPlayableInHand = remember(localHand, unoState) {
        localHand.any { unoState.isPlayableCard(it.card) }
    }

    val selectedHandEntry = remember(selectedHandSlotRef, localHand) {
        selectedHandSlotRef?.let { ref -> localHand.firstOrNull { it.slotRef == ref } }
    }
    val canPlaySelectedEntry = selectedHandEntry != null &&
        isMyTurn &&
        unoState.phase == UnoPhase.PLAYING &&
        !hasPendingDealOp &&
        drawnChoice == null &&
        unoState.pendingColorRouletteTargetId == null &&
        unoState.isPlayableCard(selectedHandEntry.card)

    val isAccentCard: (UnoCard) -> Boolean = { card ->
        card.value.isWild ||
            card.value == UnoCardValue.DRAW_TWO ||
            card.value == UnoCardValue.DRAW_FOUR ||
            card.value == UnoCardValue.DRAW_FIVE ||
            card.value == UnoCardValue.SKIP ||
            card.value == UnoCardValue.SKIP_EVERYONE ||
            card.value == UnoCardValue.REVERSE ||
            card.value == UnoCardValue.FLIP ||
            card.value == UnoCardValue.DISCARD_ALL
    }

    val triggerPlayUnoEntry: (UnoLocalCardEntry, Boolean) -> Unit = { entry, isDrawn ->
        selectedHandSlotRef = null
        if (entry.card.value == UnoCardValue.DISCARD_ALL &&
            unoState.config.mode == UnoMode.NO_MERCY
        ) {
            haptics.accentPulse()
            onPlayDiscardAll(entry.slotRef)
        } else if (entry.card.value.requiresWildColorSelection(unoState.config.mode)) {
            haptics.accentPulse()
            pendingWildCardEntry = entry
            pendingWildIsDrawn = isDrawn
        } else if (entry.card.value.requiresTargetPlayer(unoState.config) &&
            activeOpponents.isNotEmpty()
        ) {
            haptics.accentPulse()
            pendingTargetCardEntry = entry
            pendingTargetIsDrawn = isDrawn
        } else {
            if (isAccentCard(entry.card)) haptics.accentPulse() else haptics.lightTap()
            if (isDrawn) {
                onPlayDrawnCard(null, null)
            } else {
                onPlayCard(entry.slotRef, null, null)
            }
        }
    }

    val showCallUnoFab = unoState.phase == UnoPhase.PLAYING &&
        unoState.config.enforceUnoCallout &&
        !isLocalEliminated &&
        isMyTurn &&
        !hasPendingDealOp &&
        drawnChoice == null &&
        unoState.pendingColorRouletteTargetId == null &&
        localHand.size == 2 &&
        hasPlayableInHand &&
        localId !in unoState.unoCalledPlayers

    val oneCardHolders = remember(unoState.handCountsByPlayer, unoState.eliminatedPlayerIds) {
        unoState.handCountsByPlayer
            .filter { (pid, c) -> c == 1 && pid !in unoState.eliminatedPlayerIds }
            .keys
    }
    var prevOneCardCount by remember(unoState.matchId, unoState.roundIndex) {
        mutableStateOf(oneCardHolders.size)
    }
    LaunchedEffect(oneCardHolders.size) {
        if (oneCardHolders.size > prevOneCardCount && unoState.phase == UnoPhase.PLAYING) {
            haptics.accentPulse()
        }
        prevOneCardCount = oneCardHolders.size
    }

    val dealKey = "uno:${unoState.matchId}:${unoState.roundIndex}"
    val dealPlan = remember(dealKey, localHand.isNotEmpty(), activeOpponents.size) {
        TabletopDealingPlanner.buildRoundRobinDealPlan(
            dealKey = dealKey,
            localHandCount = localHand.size,
            opponentHandCounts = activeOpponents.map { unoState.handCountsByPlayer[it] ?: 7 },
            includeStarterTableCard = true
        )
    }
    val dealController = rememberTabletopDealController(dealKey = dealKey, plan = dealPlan)

    val unoImpactTrigger = if (unoState.pendingDrawCount > 0 && unoState.turnCounter > 0) {
        "uno_impact:${unoState.roundIndex}:${unoState.turnCounter}:${unoState.pendingDrawCount}"
    } else null
    val unoShakePx = rememberTabletopImpactShakePx(triggerKey = unoImpactTrigger)

    val topUnoCard = unoState.topDiscardCard
    val wildBurstTrigger = if (topUnoCard != null && topUnoCard.value.isWild && unoState.turnCounter > 0) {
        "uno_wild:${unoState.roundIndex}:${unoState.turnCounter}:${topUnoCard.value}"
    } else null

    // ثبت آخرین بازیگر برای انیمیشن پرواز کارت بین جایگاه پیرامونی و وسط میز
    var prevTurnPlayer by remember(dealKey) { mutableStateOf(unoState.currentTurnPlayerId) }
    var prevTurnCounter by remember(dealKey) { mutableStateOf(unoState.turnCounter) }
    var prevHandCounts by remember(dealKey) { mutableStateOf(unoState.handCountsByPlayer) }
    var prevDiscardCount by remember(dealKey) { mutableStateOf(unoState.discardPileSlots.size) }
    var prevFlipSide by remember(dealKey) { mutableStateOf(unoState.activeFlipSide) }
    var prevPendingDrawCount by remember(dealKey) { mutableStateOf(unoState.pendingDrawCount) }
    var flightEvent by remember(dealKey) { mutableStateOf<UnoFlightEvent?>(null) }
    var arenaImpactEvent by remember(dealKey) { mutableStateOf<ArenaImpactEvent?>(null) }
    LaunchedEffect(
        unoState.turnCounter,
        unoState.topDiscardCard,
        unoState.discardPileSlots.size,
        unoState.handCountsByPlayer,
        unoState.activeFlipSide
    ) {
        val actor = prevTurnPlayer ?: localId
        val nextCounter = unoState.turnCounter
        val discardChanged = unoState.discardPileSlots.size != prevDiscardCount
        val flipChanged = unoState.activeFlipSide != prevFlipSide
        val drawnSeat = unoState.handCountsByPlayer.entries.firstOrNull { (pid, count) ->
            count > (prevHandCounts[pid] ?: 0)
        }?.key
        val top = unoState.topDiscardCard
        if (flipChanged && unoState.phase == UnoPhase.PLAYING && (nextCounter > prevTurnCounter || discardChanged)) {
            arenaImpactEvent = ArenaImpactEvent(
                key = "${dealKey}:flip:$nextCounter:${unoState.activeFlipSide}",
                iconRes = R.drawable.ic_uno_reverse_ring,
                labelFa = if (unoState.activeFlipSide == UnoFlipSide.DARK) {
                    "میز به سمت تاریک برگشت!"
                } else {
                    "میز به سمت روشن برگشت!"
                },
                accentColor = if (unoState.activeFlipSide == UnoFlipSide.DARK) UnoFlipDarkArenaRim else UnoPalette.BrassBright,
                flipHorizontal = true
            )
        } else if (nextCounter > prevTurnCounter && unoState.phase == UnoPhase.PLAYING) {
            val banner = unoState.lastActionBannerFa.orEmpty()
            arenaImpactEvent = when {
                banner.contains("تعویض") -> ArenaImpactEvent(
                    key = "${dealKey}:swap:$nextCounter",
                    iconRes = R.drawable.ic_uno_reverse_ring,
                    labelFa = "تعویض دست!",
                    accentColor = UnoPalette.BrassBright,
                    spinIcon = true
                )
                banner.contains("چرخش دست") -> ArenaImpactEvent(
                    key = "${dealKey}:rotate:$nextCounter",
                    iconRes = R.drawable.ic_uno_reverse_ring,
                    labelFa = "چرخش دست‌ها!",
                    accentColor = UnoPalette.BrassBright,
                    spinIcon = true
                )
                unoState.pendingDrawCount > 0 && unoState.pendingDrawCount > prevPendingDrawCount -> ArenaImpactEvent(
                    key = "${dealKey}:stack:$nextCounter:${unoState.pendingDrawCount}",
                    iconRes = R.drawable.ic_uno_penalty_burst,
                    labelFa = "${unoBidiIsolate("+${PersianDigits.format(unoState.pendingDrawCount)}")} کارت!",
                    accentColor = UnoPenaltyCrimson
                )
                discardChanged && top != null -> when (top.value) {
                    UnoCardValue.REVERSE,
                    UnoCardValue.WILD_REVERSE,
                    UnoCardValue.WILD_REVERSE_DRAW_FOUR -> ArenaImpactEvent(
                        key = "${dealKey}:rev:$nextCounter",
                        iconRes = R.drawable.ic_uno_reverse_ring,
                        labelFa = "تغییر جهت!",
                        accentColor = UnoPalette.BrassBright,
                        spinIcon = true
                    )
                    UnoCardValue.SKIP_EVERYONE -> ArenaImpactEvent(
                        key = "${dealKey}:skipall:$nextCounter",
                        iconRes = R.drawable.ic_uno_skip_shield,
                        labelFa = "پرش همه!",
                        accentColor = UnoPalette.BrassBright
                    )
                    UnoCardValue.SKIP,
                    UnoCardValue.SKIP_TWO,
                    UnoCardValue.WILD_SKIP -> ArenaImpactEvent(
                        key = "${dealKey}:skip:$nextCounter",
                        iconRes = R.drawable.ic_uno_skip_shield,
                        labelFa = "پرش!",
                        accentColor = UnoPalette.BrassBright
                    )
                    UnoCardValue.WILD,
                    UnoCardValue.WILD_DRAW_FOUR,
                    UnoCardValue.WILD_DRAW_TWO,
                    UnoCardValue.WILD_DRAW_COLOR,
                    UnoCardValue.WILD_DRAW_SIX,
                    UnoCardValue.WILD_DRAW_TEN,
                    UnoCardValue.WILD_COLOR_ROULETTE -> ArenaImpactEvent(
                        key = "${dealKey}:wild:$nextCounter:${top.value}",
                        iconRes = R.drawable.ic_uno_wild_prism,
                        labelFa = "تغییر رنگ!",
                        accentColor = animatedRingColor
                    )
                    else -> null
                }
                else -> null
            }
        }
        if (nextCounter > prevTurnCounter && unoState.phase == UnoPhase.PLAYING) {
            GameSfxSynthesizer.play(
                if (unoState.pendingDrawCount > 0) GameSfxCue.HIT_EXPLOSION else GameSfxCue.CARD_FLIP
            )
            if (drawnSeat != null && !discardChanged && top != null) {
                flightEvent = UnoFlightEvent(
                    key = "${dealKey}:draw:$nextCounter:${unoState.handCountsByPlayer.values.sum()}",
                    card = top,
                    startNorm = Offset(0.42f, 0.44f),
                    endNorm = peripheralSeatAnchorNorm(drawnSeat, localId, opponents),
                    isFaceDown = true
                )
            } else if (top != null) {
                val startNorm = peripheralSeatAnchorNorm(actor, localId, opponents)
                flightEvent = UnoFlightEvent(
                    key = "${dealKey}:$nextCounter:${unoState.discardPileSlots.size}",
                    card = top,
                    startNorm = startNorm,
                    endNorm = Offset(0.54f, 0.44f),
                    isFaceDown = false
                )
            }
        }
        prevTurnPlayer = unoState.currentTurnPlayerId
        prevTurnCounter = nextCounter
        prevHandCounts = unoState.handCountsByPlayer
        prevDiscardCount = unoState.discardPileSlots.size
        prevFlipSide = unoState.activeFlipSide
        prevPendingDrawCount = unoState.pendingDrawCount
    }

    UnoWoodFeltTableShell(
        penaltyActive = unoState.pendingDrawCount > 0,
        isDarkFlipSide = isFlipDark,
        activeColorTint = if (unoState.activeColor != null && unoState.activeColor != UnoCardColor.WILD) {
            animatedRingColor
        } else {
            Color.Transparent
        }
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { translationX = unoShakePx }
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("uno_gameplay_screen")
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val isCompactViewport = isLandscape || isCompactPortrait
            val isLargeHand = localHand.size > 12
            val hasSideSeats = seatPartition.leftSeat != null || seatPartition.rightSeat != null

            val centerCardWidth = when {
                isLandscape -> 52.dp
                isCompactPortrait -> 56.dp
                else -> 82.dp
            }
            val centerCardHeight = when {
                isLandscape -> 72.dp
                isCompactPortrait -> 78.dp
                else -> 116.dp
            }
            val handCardWidth = when {
                isLandscape && localHand.size > 14 -> 42.dp
                isLandscape -> 48.dp
                isCompactPortrait && localHand.size > 15 -> 48.dp
                isCompactPortrait -> 52.dp
                localHand.size > 16 -> 54.dp
                isLargeHand -> 60.dp
                else -> 70.dp
            }
            val handCardHeight = (handCardWidth.value * (if (isLandscape) 1.38f else 1.44f)).dp
            val denseTopArc = seatPartition.topArcSeats.size >= 3

            val scoreLabel = if (unoState.config.targetWinScore == 0) {
                "تک‌دستی"
            } else {
                "هدف ${unoBidiIsolate(PersianDigits.format(unoState.config.targetWinScore))}"
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 920.dp else 760.dp)
                    .align(Alignment.TopCenter)
                    .padding(
                        horizontal = if (isCompactViewport) 6.dp else 8.dp,
                        vertical = if (isCompactViewport) 2.dp else 4.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 2.dp else 5.dp)
            ) {
                // نوار HUD فشرده بالا (تک‌ردیفه در منظره و فشرده در گوشی کوچک)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    UnoCompactRoundPlaque(
                        roundIndex = unoState.roundIndex,
                        modeTitle = unoState.config.mode.titleFa,
                        scoreLabel = scoreLabel,
                        compact = isCompactViewport,
                        landscape = isLandscape,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        LocalInGameUtilityHudActions.current?.invoke()
                        LocalSessionChatAction.current?.invoke()
                        if (liveRemainingMs != null) {
                            CompactGamePhaseTimerPill(
                                remainingMs = liveRemainingMs,
                                urgentThresholdSec = 3,
                                warningThresholdSec = 10,
                                unitSuffix = "ث",
                                testTag = "uno_turn_timer_chip"
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = UnoPalette.ObsidianPlaque,
                            border = BorderStroke(0.8.dp, UnoPalette.BrassMid.copy(alpha = 0.5f))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onProposeEarlyTermination,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("uno_propose_early_term_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Flag,
                                        contentDescription = "پیشنهاد پایان زودهنگام بازی",
                                        tint = UnoPalette.IvoryCream,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { showLeaveDialog = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("uno_leave_room_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = "خروج امن از اتاق",
                                        tint = UnoPalette.IvoryCream,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (room.activeVote?.isOpen == true) {
                    UnoEarlyTerminationBanner(
                        vote = room.activeVote,
                        localPlayerId = localId,
                        onVote = onCastEarlyTerminationVote
                    )
                }

                if (unoState.dealerUnavailable) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = UnoPalette.PenaltyRedDeep,
                        border = BorderStroke(1.dp, UnoPalette.BrassBright.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = UnoPalette.BrassBright
                            )
                            Text(
                                text = "پخش‌کننده کارت‌ها از اتاق خارج شده است؛ بازی با امتیازهای قبلی بسته می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = UnoPalette.IvoryCream
                            )
                        }
                    }
                }

                if (!errorFa.isNullOrBlank()) {
                    ErrorMessageCard(message = errorFa, testTag = "uno_error_banner")
                }

                if (isLocalEliminated) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("uno_local_eliminated_banner"),
                        shape = RoundedCornerShape(10.dp),
                        color = UnoPalette.PenaltyRedDeep,
                        border = BorderStroke(1.dp, UnoPalette.BrassMid)
                    ) {
                        Text(
                            text = "شما به دلیل رسیدن به سقف ${unoBidiIsolate(PersianDigits.format(unoState.config.mercyHandLimit))} کارت از این راند حذف شدید (تماشاگر تا پایان راند).",
                            style = MaterialTheme.typography.bodySmall,
                            color = UnoPalette.IvoryCream,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                // ۱. قوس بالای حریفان با نشانگر ۱ کارت خطر
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uno_opponents_strip"),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top
                ) {
                    seatPartition.topArcSeats.forEach { oppId ->
                        val rawName = room.participants[oppId]?.displayName ?: oppId.value.take(10)
                        val count = unoState.handCountsByPlayer[oppId] ?: 0
                        val isEliminated = oppId in unoState.eliminatedPlayerIds
                        val isTurn = !isEliminated && unoState.currentTurnPlayerId == oppId
                        val calledUno = !isEliminated && oppId in unoState.unoCalledPlayers
                        val isVulnerable = !isEliminated &&
                            unoState.unoVulnerablePlayerId == oppId &&
                            count == 1 &&
                            !calledUno &&
                            unoState.config.enforceUnoCallout &&
                            !hasPendingDealOp
                        val scoreVal = unoState.cumulativeScores[oppId] ?: 0

                        TabletopTopPeripheralSeat(
                            playerId = oppId,
                            rawName = rawName,
                            avatarToken = snapshot.participantAvatars[oppId]
                                ?: BotPlayerCatalog.avatarTokenFor(oppId),
                            cardCount = count,
                            isTurn = isTurn,
                            isUnoStyle = true,
                            isDarkFlipSide = isFlipDark,
                            compactMode = isCompactViewport,
                            denseArc = denseTopArc,
                            seatTag = "uno_opponent_badge_${oppId.value}",
                            scoreSuffix = "${unoBidiIsolate(PersianDigits.format(scoreVal))} امتیاز",
                            statusBadgeText = when {
                                calledUno -> "تک کارت!"
                                !isEliminated && count == 1 -> "۱ کارت!"
                                else -> null
                            },
                            statusBadgeColor = UnoRedVivid,
                            isEliminated = isEliminated,
                            eliminatedTag = "uno_eliminated_badge_${oppId.value}",
                            catchButtonTag = if (isVulnerable) "uno_catch_button_${oppId.value}" else null,
                            catchButtonLabel = "مچ‌گیری!",
                            onCatchClick = if (isVulnerable) {
                                {
                                    haptics.accentPulse()
                                    onCatchForgotUno(oppId)
                                }
                            } else null,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }

                // ۲. میانه انعطاف‌پذیر میز: صندلی‌های راست/چپ + میدان مرکزی گردو/برنج + کمان جهت چرخش
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (LocalTabletopAnimationsEnabled.current && unoImpactTrigger != null && unoState.pendingDrawCount > 0) {
                        FloatingDeltaPopup(
                            text = "${unoBidiIsolate("+${PersianDigits.format(unoState.pendingDrawCount)}")} کارت!",
                            trigger = unoImpactTrigger,
                            positive = false,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                                .zIndex(15f)
                        )
                    }

                    seatPartition.rightSeat?.let { oppId ->
                        val rawName = room.participants[oppId]?.displayName ?: oppId.value.take(10)
                        val count = unoState.handCountsByPlayer[oppId] ?: 0
                        val isEliminated = oppId in unoState.eliminatedPlayerIds
                        val isTurn = !isEliminated && unoState.currentTurnPlayerId == oppId
                        val calledUno = !isEliminated && oppId in unoState.unoCalledPlayers
                        val isVulnerable = !isEliminated &&
                            unoState.unoVulnerablePlayerId == oppId &&
                            count == 1 &&
                            !calledUno &&
                            unoState.config.enforceUnoCallout &&
                            !hasPendingDealOp
                        TabletopSidePeripheralSeat(
                            playerId = oppId,
                            rawName = rawName,
                            cardCount = count,
                            isTurn = isTurn,
                            isLeftEdge = false,
                            isUnoStyle = true,
                            isDarkFlipSide = isFlipDark,
                            compactMode = isCompactViewport,
                            seatTag = "uno_opponent_badge_${oppId.value}",
                            scoreSuffix = "${unoBidiIsolate(PersianDigits.format(unoState.cumulativeScores[oppId] ?: 0))} امتیاز",
                            statusBadgeText = when {
                                calledUno -> "اونو!"
                                !isEliminated && count == 1 -> "۱!"
                                else -> null
                            },
                            statusBadgeColor = UnoRedVivid,
                            isEliminated = isEliminated,
                            eliminatedTag = "uno_eliminated_badge_${oppId.value}",
                            catchButtonTag = if (isVulnerable) "uno_catch_button_${oppId.value}" else null,
                            catchButtonLabel = "مچ‌گیری!",
                            onCatchClick = if (isVulnerable) {
                                {
                                    haptics.accentPulse()
                                    onCatchForgotUno(oppId)
                                }
                            } else null,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }

                    seatPartition.leftSeat?.let { oppId ->
                        val rawName = room.participants[oppId]?.displayName ?: oppId.value.take(10)
                        val count = unoState.handCountsByPlayer[oppId] ?: 0
                        val isEliminated = oppId in unoState.eliminatedPlayerIds
                        val isTurn = !isEliminated && unoState.currentTurnPlayerId == oppId
                        val calledUno = !isEliminated && oppId in unoState.unoCalledPlayers
                        val isVulnerable = !isEliminated &&
                            unoState.unoVulnerablePlayerId == oppId &&
                            count == 1 &&
                            !calledUno &&
                            unoState.config.enforceUnoCallout &&
                            !hasPendingDealOp
                        TabletopSidePeripheralSeat(
                            playerId = oppId,
                            rawName = rawName,
                            cardCount = count,
                            isTurn = isTurn,
                            isLeftEdge = true,
                            isUnoStyle = true,
                            isDarkFlipSide = isFlipDark,
                            compactMode = isCompactViewport,
                            seatTag = "uno_opponent_badge_${oppId.value}",
                            scoreSuffix = "${unoBidiIsolate(PersianDigits.format(unoState.cumulativeScores[oppId] ?: 0))} امتیاز",
                            statusBadgeText = when {
                                calledUno -> "اونو!"
                                !isEliminated && count == 1 -> "۱!"
                                else -> null
                            },
                            statusBadgeColor = UnoRedVivid,
                            isEliminated = isEliminated,
                            eliminatedTag = "uno_eliminated_badge_${oppId.value}",
                            catchButtonTag = if (isVulnerable) "uno_catch_button_${oppId.value}" else null,
                            catchButtonLabel = "مچ‌گیری!",
                            onCatchClick = if (isVulnerable) {
                                {
                                    haptics.accentPulse()
                                    onCatchForgotUno(oppId)
                                }
                            } else null,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    }

                    val sideClearance = if (hasSideSeats) (if (isCompactViewport) 44.dp else 64.dp) else 4.dp
                    val ringDiameter = when {
                        isLandscape -> 136.dp
                        isCompactPortrait -> 158.dp
                        else -> 218.dp
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = sideClearance, vertical = 2.dp)
                            .testTag("uno_center_arena")
                    ) {
                        UnoDirectionArcRing(
                            diameter = ringDiameter,
                            clockwise = unoState.playDirection == UnoPlayDirection.CLOCKWISE,
                            penaltyActive = unoState.pendingDrawCount > 0,
                            activeColorTint = if (unoState.activeColor != null && unoState.activeColor != UnoCardColor.WILD) {
                                animatedRingColor
                            } else {
                                Color.Transparent
                            }
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isCompactViewport) 4.dp else 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 3.dp else if (isCompactPortrait) 4.dp else 7.dp)
                        ) {
                            // ردیف نشانگرهای میز: مدالیون رنگ فعال + جریمه انباشته + نشان حالت + جهت چرخش
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UnoActiveColorMedallion(
                                    color = unoState.activeColor,
                                    isAllWild = unoState.config.mode == UnoMode.ALL_WILD,
                                    compact = isCompactViewport,
                                    modifier = Modifier.testTag("uno_active_color_badge")
                                )
                                if (unoState.pendingDrawCount > 0) {
                                    UnoPenaltyStackPill(
                                        pendingCount = unoState.pendingDrawCount,
                                        compact = isCompactViewport,
                                        modifier = Modifier.testTag("uno_pending_penalty_stack_pill")
                                    )
                                }
                                if (isFlipMode) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isFlipDark) UnoFlipDarkArenaBack else UnoPalette.ObsidianPlaque,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isFlipDark) UnoFlipDarkArenaRim else UnoPalette.BrassMid.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .heightIn(max = if (isCompactViewport) 24.dp else 28.dp)
                                            .semantics(mergeDescendants = true) {}
                                            .testTag("uno_flip_side_badge")
                                    ) {
                                        Text(
                                            text = unoState.activeFlipSide.titleFa,
                                            style = unoTightTextStyle(
                                                MaterialTheme.typography.labelSmall,
                                                if (isCompactViewport) 9.sp else 10.5.sp,
                                                if (isCompactViewport) 11.sp else 12.5.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFlipDark) UnoCardOnColor else UnoPalette.IvoryCream,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                } else if (unoState.config.mode == UnoMode.NO_MERCY) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = UnoPalette.PenaltyRedDeep,
                                        border = BorderStroke(0.9.dp, UnoPalette.BrassMid.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .heightIn(max = if (isCompactViewport) 24.dp else 28.dp)
                                            .semantics(mergeDescendants = true) {}
                                            .testTag("uno_mercy_limit_badge")
                                    ) {
                                        Text(
                                            text = "سقف حذف: ${unoBidiIsolate(PersianDigits.format(unoState.config.mercyHandLimit))}",
                                            style = unoTightTextStyle(
                                                MaterialTheme.typography.labelSmall,
                                                if (isCompactViewport) 9.sp else 10.5.sp,
                                                if (isCompactViewport) 11.sp else 12.5.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = UnoPalette.IvoryCream,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                UnoDirectionPill(
                                    clockwise = unoState.playDirection == UnoPlayDirection.CLOCKWISE,
                                    compact = isCompactViewport,
                                    modifier = Modifier.testTag("uno_direction_badge")
                                )
                            }

                            // دسته کشیدن و پشته کارت رویی میز
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 14.dp else 20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val drawPileClickable = isMyTurn &&
                                    unoState.phase == UnoPhase.PLAYING &&
                                    !hasPendingDealOp &&
                                    drawnChoice == null &&
                                    unoState.pendingColorRouletteTargetId == null
                                MattelUnoCardBack(
                                    remainingSlots = unoState.currentEpoch?.remainingDrawSlots ?: 0,
                                    pendingDrawCount = unoState.pendingDrawCount,
                                    pendingSkipPassActive = unoState.pendingSkipPassActive,
                                    enabled = drawPileClickable,
                                    onClick = {
                                        if (unoState.pendingDrawCount > 0 || unoState.pendingSkipPassActive) {
                                            haptics.accentPulse()
                                            onAcceptPenalty()
                                        } else {
                                            haptics.lightTap()
                                            onDrawCard()
                                        }
                                    },
                                    cardWidth = centerCardWidth,
                                    cardHeight = centerCardHeight,
                                    isDarkFlipSide = isFlipDark,
                                    modifier = Modifier.testTag("uno_draw_pile_button")
                                )

                                val topCard = unoState.topDiscardCard
                                if (topCard != null) {
                                    val topVisible = dealController.isTableCardRevealed(0)
                                    val discardCount = unoState.discardPileSlots.size
                                    val baseTilt = remember(topCard.color, topCard.value) {
                                        ((topCard.color.ordinal * 5 + topCard.value.ordinal * 3) % 9 - 4).toFloat()
                                    }
                                    val highlightTop = !unoState.lastActionBannerFa.isNullOrBlank() ||
                                        unoState.phase == UnoPhase.ROUND_RESULTS ||
                                        unoState.phase == UnoPhase.MATCH_FINISHED
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.graphicsLayer { alpha = if (topVisible) 1f else 0f }
                                    ) {
                                        // هاله رنگی مطابق رنگ فعال میز با قاب برنجی
                                        Box(
                                            modifier = Modifier
                                                .size(
                                                    width = centerCardWidth + if (isCompactViewport) 10.dp else 14.dp,
                                                    height = centerCardHeight + if (isCompactViewport) 10.dp else 14.dp
                                                )
                                                .border(
                                                    width = 2.dp,
                                                    color = animatedRingColor.copy(alpha = if (isFlipDark) 0.78f else 0.68f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .padding(2.5.dp)
                                                .then(
                                                    if (highlightTop) {
                                                        Modifier.border(
                                                            width = 1.2.dp,
                                                            color = UnoPalette.BrassBright.copy(alpha = 0.72f),
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        )
                                        if (discardCount >= 3) {
                                            Surface(
                                                shape = RoundedCornerShape(if (centerCardHeight < 76.dp) 6.dp else 8.dp),
                                                color = Color(0xFFDED6C6),
                                                border = BorderStroke(0.7.dp, Color(0xFF4A3D2E)),
                                                modifier = Modifier
                                                    .size(width = centerCardWidth, height = centerCardHeight)
                                                    .offset(x = 3.dp, y = 2.dp)
                                                    .graphicsLayer { rotationZ = 6.5f }
                                            ) {}
                                        }
                                        if (discardCount >= 2) {
                                            Surface(
                                                shape = RoundedCornerShape(if (centerCardHeight < 76.dp) 6.dp else 8.dp),
                                                color = Color(0xFFEAE4D8),
                                                border = BorderStroke(0.9.dp, Color(0xFF282B36)),
                                                shadowElevation = 0.dp,
                                                modifier = Modifier
                                                    .size(width = centerCardWidth, height = centerCardHeight)
                                                    .offset(x = (-3.5).dp, y = 2.dp)
                                                    .graphicsLayer { rotationZ = -6.5f }
                                            ) {}
                                        }
                                        MattelUnoCardFace(
                                            card = topCard,
                                            isPlayable = false,
                                            cardWidth = centerCardWidth,
                                            cardHeight = centerCardHeight,
                                            isDarkFlipSide = isFlipDark,
                                            modifier = Modifier
                                                .graphicsLayer { rotationZ = baseTilt }
                                                .testTag("uno_discard_pile_card")
                                        )
                                    }
                                }
                            }

                            // دکمه پذیرش جریمه یا نشان نوبت + هشدار تک‌کارت
                            if (unoState.phase == UnoPhase.OPENING_WILD_COLOR && !isMyTurn) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = UnoPalette.ObsidianPlaque,
                                    border = BorderStroke(0.9.dp, UnoPalette.BrassMid.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "در انتظار انتخاب رنگ شروع توسط بازیکن اول...",
                                        style = unoTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                                        color = UnoPalette.IvoryCream,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            } else if (isRouletteWaiting) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = UnoPalette.ObsidianPlaque,
                                    border = BorderStroke(0.9.dp, UnoPalette.PenaltyRed.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = "در انتظار انتخاب رنگ رولت توسط بازیکن هدف...",
                                        style = unoTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                                        color = UnoPalette.IvoryCream,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            } else if (isMyTurn &&
                                unoState.phase == UnoPhase.PLAYING &&
                                (unoState.pendingDrawCount > 0 || unoState.pendingSkipPassActive) &&
                                !hasPendingDealOp &&
                                drawnChoice == null
                            ) {
                                val penaltyText = if (unoState.pendingSkipPassActive) {
                                    "پذیرش پرش (رد شدن نوبت)"
                                } else {
                                    "پذیرش جریمه (${unoBidiIsolate("+${PersianDigits.format(unoState.pendingDrawCount)}")} کارت)"
                                }
                                Button(
                                    onClick = {
                                        haptics.accentPulse()
                                        onAcceptPenalty()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = UnoPenaltyCrimson,
                                        contentColor = UnoCardOnColor
                                    ),
                                    border = BorderStroke(1.2.dp, UnoPalette.BrassBright),
                                    modifier = Modifier
                                        .widthIn(max = 280.dp)
                                        .heightIn(min = if (isCompactViewport) 40.dp else 44.dp)
                                        .testTag("uno_accept_penalty_button")
                                ) {
                                    Text(penaltyText, fontWeight = FontWeight.Black, maxLines = 1)
                                }
                            } else {
                                val turnOwnerName = unoState.currentTurnPlayerId?.let { pid ->
                                    if (pid == localId) {
                                        "نوبت شماست!"
                                    } else {
                                        "نوبت ${room.participants[pid]?.displayName ?: pid.value.take(8)}"
                                    }
                                } ?: ""
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isMyTurn) Color(0xEB104B35) else UnoPalette.ObsidianPlaque,
                                        border = if (isMyTurn) {
                                            BorderStroke(1.1.dp, UnoPalette.BrassBright)
                                        } else {
                                            BorderStroke(0.8.dp, UnoPalette.BrassMid.copy(alpha = 0.42f))
                                        },
                                        modifier = Modifier
                                            .heightIn(max = if (isCompactViewport) 24.dp else 28.dp)
                                            .testTag("uno_turn_banner")
                                    ) {
                                        Text(
                                            text = if (hasPendingDealOp) "در حال پخش کارت..." else turnOwnerName,
                                            style = unoTightTextStyle(
                                                MaterialTheme.typography.labelSmall,
                                                if (isCompactViewport) 9.5.sp else 11.sp,
                                                if (isCompactViewport) 11.5.sp else 13.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isMyTurn) UnoPalette.BrassBright else UnoPalette.IvoryCream,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (oneCardHolders.isNotEmpty()) {
                                        val unoAlertScale = remember(oneCardHolders.size) { Animatable(1f) }
                                        val unoAnimEnabled = LocalTabletopAnimationsEnabled.current
                                        LaunchedEffect(oneCardHolders, unoAnimEnabled) {
                                            if (unoAnimEnabled && !GamePacingConfig.instantForTests) {
                                                unoAlertScale.snapTo(1.26f)
                                                unoAlertScale.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )
                                            } else {
                                                unoAlertScale.snapTo(1f)
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = UnoRedVivid,
                                            border = BorderStroke(1.dp, UnoYellowVivid),
                                            modifier = Modifier
                                                .heightIn(max = if (isCompactViewport) 24.dp else 28.dp)
                                                .graphicsLayer {
                                                    scaleX = unoAlertScale.value
                                                    scaleY = unoAlertScale.value
                                                }
                                                .testTag("uno_one_card_alert_badge")
                                        ) {
                                            Text(
                                                text = "اونو!",
                                                style = unoTightTextStyle(
                                                    MaterialTheme.typography.labelSmall,
                                                    if (isCompactViewport) 9.5.sp else 11.sp,
                                                    if (isCompactViewport) 11.5.sp else 13.sp
                                                ),
                                                color = UnoYellowVivid,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // نوار تصمیم پس از کشیدن کارت یا تأیید کارت انتخاب‌شده
                if (drawnChoice != null && isMyTurn) {
                    val drawnCard = drawnEntry?.card
                    val canPlayDrawn = drawnCard != null &&
                        unoState.isPlayableCard(drawnCard, forDrawnOnlyCheck = true)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = UnoPalette.WalnutCard,
                        border = BorderStroke(1.4.dp, CardSelectionEmerald),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("uno_drawn_choice_bar")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = if (isCompactViewport) 4.dp else 6.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 4.dp else 6.dp)
                        ) {
                            Text(
                                text = if (drawnCard != null) {
                                    "کارت کشیده‌شده: ${drawnCard.displayTitleFa()}"
                                } else {
                                    "در حال آماده‌سازی کارت کشیده‌شده..."
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = UnoPalette.IvoryCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val entry = drawnEntry ?: return@Button
                                        triggerPlayUnoEntry(entry, true)
                                    },
                                    enabled = canPlayDrawn,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = UnoPalette.EmeraldAccent,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = if (isCompactViewport) 38.dp else 44.dp)
                                        .testTag("uno_play_drawn_button")
                                ) {
                                    Text("بازی کردن کارت", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.lightTap()
                                        onPassAfterDraw()
                                    },
                                    border = BorderStroke(1.dp, UnoPalette.BrassMid.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = UnoPalette.ObsidianPlaque,
                                        contentColor = UnoPalette.IvoryCream
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = if (isCompactViewport) 38.dp else 44.dp)
                                        .testTag("uno_pass_after_draw_button")
                                ) {
                                    Text("رد کردن نوبت", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                } else if (selectedHandEntry != null && canPlaySelectedEntry) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = UnoPalette.WalnutCard,
                        border = BorderStroke(1.2.dp, UnoPalette.BrassBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("uno_selected_card_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = if (isCompactViewport) 3.dp else 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "انتخاب: ${selectedHandEntry.card.displayTitleFa()} (برای بازی دوباره لمس کنید)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = UnoPalette.IvoryCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { triggerPlayUnoEntry(selectedHandEntry, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = UnoPalette.EmeraldAccent,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = if (isCompactViewport) 34.dp else 38.dp)
                                    .testTag("uno_play_selected_button")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بازی کردن", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // نوار وضعیت زنده بالای دست + دکمه برجسته اونو! + ایموجی
                val hasActionBanner = !unoState.lastActionBannerFa.isNullOrBlank()
                val statusText = when {
                    hasPendingDealOp -> "در حال پردازش کارت‌های جدید..."
                    hasActionBanner -> unoState.lastActionBannerFa
                    isMyTurn && hasPlayableInHand -> "نوبت شماست — یک کارت مجاز را انتخاب کنید"
                    isMyTurn -> "نوبت شماست — کارت مجاز ندارید؛ از دسته بکشید"
                    else -> {
                        val activeName = unoState.currentTurnPlayerId?.let { pid ->
                            room.participants[pid]?.displayName ?: pid.value.take(8)
                        } ?: "حریف"
                        "در انتظار حرکت $activeName..."
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isSpecialCallout = hasActionBanner && (
                        statusText.contains("اونو") ||
                            statusText.contains("+") ||
                            statusText.contains("تغییر") ||
                            statusText.contains("پرش") ||
                            statusText.contains("رنگ") ||
                            statusText.contains("فلیپ")
                        )
                    val statusAccent = when {
                        unoState.pendingDrawCount > 0 -> UnoPenaltyCrimson
                        isSpecialCallout -> animatedRingColor
                        isMyTurn -> UnoPalette.BrassBright
                        else -> UnoPalette.BrassMid.copy(alpha = 0.45f)
                    }
                    Surface(
                        shape = RoundedCornerShape(if (isSpecialCallout) 12.dp else 10.dp),
                        color = UnoPalette.ObsidianPlaque,
                        border = BorderStroke(
                            width = if (isSpecialCallout || isMyTurn) 1.2.dp else 0.85.dp,
                            color = statusAccent.copy(alpha = if (isSpecialCallout) 0.9f else 0.65f)
                        ),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(max = if (isCompactViewport) 32.dp else 38.dp)
                            .testTag("uno_live_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (hasActionBanner) {
                                LastMoveBadgeChip(accentColor = if (isSpecialCallout) statusAccent else SaffronGold)
                            } else if (isSpecialCallout) {
                                Image(
                                    painter = painterResource(
                                        id = if (statusText.contains("تغییر")) {
                                            R.drawable.ic_uno_reverse_ring
                                        } else {
                                            R.drawable.ic_uno_callout_megaphone
                                        }
                                    ),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = statusText,
                                style = unoTightTextStyle(
                                    MaterialTheme.typography.bodySmall,
                                    if (isCompactViewport) 10.sp else 11.5.sp,
                                    if (isCompactViewport) 12.sp else 14.sp
                                ),
                                fontWeight = if (isSpecialCallout) FontWeight.Bold else FontWeight.Normal,
                                color = UnoPalette.IvoryCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .let { if (hasActionBanner) it.testTag("uno_action_banner") else it }
                            )
                            if (localId in unoState.unoCalledPlayers) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = UnoYellowVivid
                                ) {
                                    Text(
                                        text = "تک کارت ✓",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = UnoYellowInk,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showCallUnoFab) {
                        UnoShoutBadgeButton(
                            onClick = {
                                haptics.accentPulse()
                                onCallUno()
                            },
                            compact = isCompactViewport,
                            modifier = Modifier.testTag("uno_call_uno_button")
                        )
                    }
                    TabletopEmoteTriggerButton(
                        isOpen = isEmoteStripOpen,
                        onToggle = { isEmoteStripOpen = !isEmoteStripOpen },
                        compact = isCompactViewport
                    )
                }

                // ۳. بادبزن تک‌ردیفه و پویا برای کارت‌های بازیکن
                val drawnCanPlay = drawnEntry?.card?.let {
                    unoState.isPlayableCard(it, forDrawnOnlyCheck = true)
                } == true
                val dynamicMinStep = when {
                    localHand.size >= 20 -> 7.dp
                    localHand.size >= 15 -> 9.dp
                    else -> 12.dp
                }
                FannedCardsRow(
                    items = localHand,
                    cardWidth = handCardWidth,
                    cardHeight = handCardHeight,
                    liftHeadroom = if (isLandscape) 6.dp else if (isCompactPortrait) 8.dp else 14.dp,
                    forceLtrFan = true,
                    preserveLtrNaturalZOrder = true,
                    minStep = dynamicMinStep,
                    maxStepFraction = if (localHand.size > 12) 0.52f else 0.92f,
                    maxFanAngleDeg = if (localHand.size > 14) 5.5f else 7.5f,
                    itemKey = { it.slotRef },
                    isSelected = {
                        selectedHandSlotRef == it.slotRef || (isMyTurn && drawnChoice?.drawnSlotRef == it.slotRef)
                    },
                    isPlayable = { entry ->
                        isMyTurn &&
                            unoState.phase == UnoPhase.PLAYING &&
                            !hasPendingDealOp &&
                            unoState.pendingColorRouletteTargetId == null && (
                            (drawnChoice == null && unoState.isPlayableCard(entry.card)) ||
                                (drawnChoice?.drawnSlotRef == entry.slotRef && drawnCanPlay)
                            )
                    },
                    modifier = Modifier
                        .padding(bottom = if (isLandscape) 4.dp else if (isCompactPortrait) 6.dp else 10.dp)
                        .testTag("uno_local_hand_list")
                ) { globalIdx, entry ->
                    val isDrawnEntry = isMyTurn && drawnChoice?.drawnSlotRef == entry.slotRef
                    val canPlayCard = isMyTurn &&
                        unoState.phase == UnoPhase.PLAYING &&
                        !hasPendingDealOp &&
                        drawnChoice == null &&
                        unoState.pendingColorRouletteTargetId == null &&
                        unoState.isPlayableCard(entry.card)
                    val isSelected = selectedHandSlotRef == entry.slotRef
                    val isRevealed = dealController.isLocalCardRevealed(globalIdx, localHand.size)
                    MattelUnoCardFace(
                        card = entry.card,
                        isSelected = isSelected || isDrawnEntry,
                        isPlayable = (canPlayCard && !isSelected) || (isDrawnEntry && drawnCanPlay),
                        isDimmed = (isMyTurn && drawnChoice != null && !isDrawnEntry) ||
                            (isMyTurn && !canPlayCard && drawnChoice == null) ||
                            (selectedHandSlotRef != null && !isSelected),
                        cardWidth = handCardWidth,
                        cardHeight = handCardHeight,
                        oppositeSideCard = entry.oppositeSideCard,
                        isDarkFlipSide = isFlipDark,
                        onClick = if (canPlayCard) {
                            {
                                haptics.lightTap()
                                if (isSelected) {
                                    triggerPlayUnoEntry(entry, false)
                                } else {
                                    selectedHandSlotRef = entry.slotRef
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .playableCardLift(
                                isPlayable = (canPlayCard && !isSelected) || (isDrawnEntry && drawnCanPlay),
                                isSelected = isSelected || isDrawnEntry,
                                playableLift = if (isCompactViewport) 4.dp else 6.dp,
                                selectedLift = if (isCompactViewport) 7.dp else 10.dp
                            )
                            .graphicsLayer { alpha = if (isRevealed) 1f else 0f }
                            .testTag("uno_hand_card_$globalIdx")
                    )
                }
            }

            TurnAnnouncementRibbon(
                text = "نوبت شما!",
                triggerKey = if (isMyTurn && unoState.phase == UnoPhase.PLAYING) {
                    "uno_turn:${unoState.roundIndex}:${unoState.turnCounter}"
                } else null,
                accentColor = SaffronGoldLight,
                backgroundColor = Color(0xEB2D1B0F),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isLandscape) 86.dp else if (isCompactPortrait) 104.dp else 136.dp)
                    .zIndex(24f)
            )
            UnoCardFlightOverlay(
                flight = flightEvent,
                cardWidth = centerCardWidth * 0.85f,
                cardHeight = centerCardHeight * 0.85f,
                isDarkFlipSide = isFlipDark
            )
            ArenaActionImpactOverlay(
                event = arenaImpactEvent,
                compact = isCompactViewport,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isLandscape) 92.dp else if (isCompactPortrait) 114.dp else 156.dp)
                    .zIndex(28f)
            )
            RadialBurstEffectOverlay(
                triggerKey = wildBurstTrigger,
                colors = listOf(UnoRedVivid, UnoBlueVivid, UnoYellowVivid, UnoGreenVivid)
            )
            TabletopEmoteOverlayLayer(
                localPlayerId = localId,
                seatOrder = unoState.seatOrder,
                isStripOpen = isEmoteStripOpen,
                onDismissStrip = { isEmoteStripOpen = false },
                peripheralSeatLayout = true,
                topClearance = if (isCompactViewport) 48.dp else 56.dp,
                bottomStripClearance = if (isLandscape) 88.dp else if (isCompactPortrait) 114.dp else 136.dp,
                bottomBubbleClearance = if (isLandscape) 94.dp else if (isCompactPortrait) 120.dp else 142.dp,
                compactViewport = isCompactViewport
            )
            TabletopDealingOverlay(
                controller = dealController,
                isUnoStyle = true,
                unoAmbientTint = animatedRingColor,
                peripheralSideSeats = true
            )

            // انتخابگر رنگ آغازین در صورت رو شدن کارت تغییر رنگ
            if (unoState.phase == UnoPhase.OPENING_WILD_COLOR && isMyTurn) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .zIndex(58f)
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UnoPalette.WalnutCard,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.6.dp, unoBrassBorderBrush()),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .widthIn(max = 340.dp)
                        .padding(horizontal = 16.dp)
                        .zIndex(60f)
                        .testTag("uno_opening_color_picker")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "کارت اول تغییر رنگ است — رنگ شروع میز را انتخاب کنید:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            color = UnoPalette.BrassBright
                        )
                        UnoColorGridSelector(
                            testTagPrefix = "uno_opening_color",
                            colors = sideColors,
                            compact = true,
                            onSelectColor = { chosen ->
                                haptics.accentPulse()
                                onChooseOpeningWildColor(chosen)
                            }
                        )
                    }
                }
            } else if (isRouletteChoiceForMe) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .zIndex(58f)
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UnoPalette.WalnutCard,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.6.dp, UnoPalette.PenaltyRed),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .widthIn(max = 340.dp)
                        .padding(horizontal = 16.dp)
                        .zIndex(60f)
                        .testTag("uno_roulette_color_picker")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "رولت رنگ! یکی از رنگ‌ها را انتخاب کنید تا کارت‌ها تا رسیدن به همان رنگ کشیده شوند:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            color = UnoPalette.IvoryCream
                        )
                        UnoColorGridSelector(
                            testTagPrefix = "uno_roulette_color",
                            colors = sideColors,
                            compact = true,
                            onSelectColor = { chosen ->
                                haptics.accentPulse()
                                onChooseColorRouletteColor(chosen)
                            }
                        )
                    }
                }
            }

            // چرخ ۴ربعی انتخاب رنگ وحشی با لایه تاریک‌کننده مستقل (بدون ادغام semantics)
            val wildEntry = pendingWildCardEntry
            if (wildEntry != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(30f)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    if (ev.changes.any { it.pressed && !it.previousPressed }) {
                                        pendingWildCardEntry = null
                                        pendingWildIsDrawn = false
                                    }
                                }
                            }
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(31f)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    UnoWildColorPickerCard(
                        title = "انتخاب رنگ ${wildEntry.card.value.titleFa}",
                        subtitle = if (isFlipDark) {
                            "رنگ سمت تاریک میز پس از انداختن این کارت را مشخص کنید:"
                        } else {
                            "رنگ بعدی میز پس از انداختن این کارت را مشخص کنید:"
                        },
                        colors = sideColors,
                        compact = isCompactViewport,
                        landscape = isLandscape,
                        onSelectColor = { chosen ->
                            haptics.accentPulse()
                            val isDrawn = pendingWildIsDrawn
                            pendingWildCardEntry = null
                            pendingWildIsDrawn = false
                            if (isDrawn) {
                                onPlayDrawnCard(chosen, null)
                            } else {
                                onPlayCard(wildEntry.slotRef, chosen, null)
                            }
                        },
                        onDismiss = {
                            pendingWildCardEntry = null
                            pendingWildIsDrawn = false
                        }
                    )
                }
            }
        }
    }

    // دیالوگ انتخاب هدف (قانون ۷، تعویض اجباری آل وایلد، یا +۲ هدفمند)
    val targetEntry = pendingTargetCardEntry
    if (targetEntry != null) {
        val candidates = activeOpponents.mapNotNull { room.participants[it] }
        val isTargetedDraw = targetEntry.card.value == UnoCardValue.WILD_TARGETED_DRAW_TWO
        val isForcedSwap = targetEntry.card.value == UnoCardValue.WILD_FORCED_SWAP
        val dialogTag = when {
            isTargetedDraw -> "uno_targeted_draw_dialog"
            isForcedSwap -> "uno_forced_swap_dialog"
            else -> "uno_seven_swap_dialog"
        }
        val itemPrefix = when {
            isTargetedDraw -> "uno_targeted_draw_target"
            isForcedSwap -> "uno_forced_swap_target"
            else -> "uno_swap_target"
        }
        val title = when {
            isTargetedDraw -> "${unoBidiIsolate("+۲")} هدفمند آل وایلد"
            isForcedSwap -> "تعویض اجباری دست"
            else -> "قانون ۷: تعویض دست"
        }
        val subtitle = when {
            isTargetedDraw -> "انتخاب کنید کدام بازیکن ۲ کارت جریمه بکشد:"
            isForcedSwap -> "انتخاب کنید دست شما با کدام بازیکن جابه‌جا شود:"
            else -> "انتخاب کنید دست فعلی‌تان با کدام بازیکن جابه‌جا شود:"
        }
        val icon = if (isTargetedDraw) Icons.Filled.Warning else Icons.Filled.SwapHoriz
        UnoTargetPlayerDialog(
            dialogTestTag = dialogTag,
            itemTagPrefix = itemPrefix,
            title = title,
            subtitle = subtitle,
            icon = icon,
            candidates = candidates,
            handCountsByPlayer = unoState.handCountsByPlayer,
            onSelectTarget = { targetId ->
                haptics.accentPulse()
                val isDrawn = pendingTargetIsDrawn
                pendingTargetCardEntry = null
                pendingTargetIsDrawn = false
                if (isDrawn) {
                    onPlayDrawnCard(null, targetId)
                } else {
                    onPlayCard(targetEntry.slotRef, null, targetId)
                }
            },
            onDismiss = {
                pendingTargetCardEntry = null
                pendingTargetIsDrawn = false
            }
        )
    }

    // دیالوگ چالش بلوف +۴ وحشی
    val activeChallenge = unoState.pendingWildDrawFourChallenge
    if (activeChallenge != null &&
        !activeChallenge.challengeRequested &&
        activeChallenge.challengerPlayerId == localId &&
        dismissedChallengeSeq != activeChallenge.challengeSeq &&
        unoState.phase == UnoPhase.PLAYING &&
        !hasPendingDealOp
    ) {
        val offenderName = room.participants[activeChallenge.offenderPlayerId]?.displayName
            ?: activeChallenge.offenderPlayerId.value.take(10)
        val canStackPlus4 = unoState.config.effectiveStackPlus4OnPlus4 &&
            localHand.any { it.card.value == UnoCardValue.WILD_DRAW_FOUR }
        UnoWildDrawFourChallengeDialog(
            challenge = activeChallenge,
            offenderName = offenderName,
            strictPartyPenalty = unoState.config.strictPartyChallengePenalty,
            canStackPlus4 = canStackPlus4,
            onChallenge = {
                haptics.accentPulse()
                onChallengeWildDrawFour()
            },
            onDecline = {
                haptics.accentPulse()
                onDeclineWildDrawFourChallenge()
            },
            onDismissToStack = { dismissedChallengeSeq = activeChallenge.challengeSeq }
        )
    }

    if (showLeaveDialog) {
        UnoLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnoResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    unoState: UnoMatchState,
    onAdvanceNextRound: () -> Unit,
    onReturnToLobby: () -> Unit,
    onReplaySoloMatch: () -> Unit = {},
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isMatchFinished = unoState.phase == UnoPhase.MATCH_FINISHED
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val haptics = rememberTabletopHaptics()
    LaunchedEffect(isMatchFinished) {
        if (isMatchFinished) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canControlMatch = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost
    val isSoloAiSession = room.participants.values.any {
        it.playerId != snapshot.localPlayerId && BotPlayerCatalog.isBotPlayerId(it.playerId)
    } && room.participants.values.count { !BotPlayerCatalog.isBotPlayerId(it.playerId) } <= 1
    val lastRound = unoState.completedRounds.lastOrNull()
    val brassBorder = remember { unoBrassBorderBrush() }

    UnoWoodFeltTableShell(victoryGlow = isMatchFinished) {
        // لایه تاریک‌کننده مستقل (بدون ادغام semantics)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isMatchFinished) 0.44f else 0.26f))
        )
        ConfettiCannonOverlay(
            active = isMatchFinished && animationsEnabled,
            modifier = Modifier.zIndex(20f)
        )

        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("uno_results_screen"),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isLandscape = maxWidth >= maxHeight
                val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
                val isCompactViewport = isLandscape || isCompactPortrait

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // نوار عنوان باریک بالای صفحه
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .statusBarsPadding()
                            .padding(
                                horizontal = if (isCompactViewport) 10.dp else 14.dp,
                                vertical = if (isCompactViewport) 2.dp else 6.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isMatchFinished) {
                                "نتیجه نهایی اونو"
                            } else {
                                "نتایج راند ${unoBidiIsolate(PersianDigits.format(unoState.roundIndex))}"
                            },
                            style = unoTightTextStyle(
                                if (isCompactViewport) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                if (isCompactViewport) 14.sp else 18.sp,
                                if (isCompactViewport) 17.sp else 22.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = UnoPalette.BrassBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showLeaveDialog = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = UnoPalette.ObsidianPlaque,
                                border = BorderStroke(0.9.dp, UnoPalette.BrassMid.copy(alpha = 0.6f)),
                                modifier = Modifier.size(if (isCompactViewport) 34.dp else 40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = "خروج از اتاق",
                                        tint = UnoPalette.IvoryCream,
                                        modifier = Modifier.size(if (isCompactViewport) 16.dp else 18.dp)
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 660.dp else 720.dp)
                            .navigationBarsPadding()
                            .testTag("uno_results_list"),
                        contentPadding = PaddingValues(
                            horizontal = if (isCompactViewport) 10.dp else 16.dp,
                            vertical = if (isCompactViewport) 6.dp else 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 8.dp else 12.dp)
                    ) {
                        if (room.activeVote?.isOpen == true) {
                            item(key = "uno_res_early_vote") {
                                UnoEarlyTerminationBanner(
                                    vote = room.activeVote,
                                    localPlayerId = snapshot.localPlayerId,
                                    onVote = onCastEarlyTerminationVote
                                )
                            }
                        }

                        // کارت اصلی پیروزی چوب گردو و برنج دوبل + دکمه‌های اقدام (همیشه بدون اسکرول در دید)
                        item(key = "uno_winner_card") {
                            val topWinner = if (isMatchFinished) {
                                unoState.standings.firstOrNull()?.playerId
                            } else {
                                lastRound?.winnerPlayerId
                            }
                            val winnerName = topWinner?.let {
                                room.participants[it]?.displayName ?: it.value
                            } ?: "نامشخص"

                            val subtitle = if (lastRound != null) {
                                "${lastRound.finishReasonFa} • ${unoBidiIsolate("+${PersianDigits.format(lastRound.pointsAwarded)}")} امتیاز از کارت‌های باقی‌مانده"
                            } else {
                                "نتیجه راند ${unoBidiIsolate(PersianDigits.format(unoState.roundIndex))}"
                            }

                            Surface(
                                shape = RoundedCornerShape(if (isCompactViewport) 18.dp else 22.dp),
                                color = UnoPalette.WalnutCard,
                                border = BorderStroke(1.6.dp, brassBorder),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("uno_winner_banner")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = if (isCompactViewport) 12.dp else 18.dp,
                                            vertical = if (isCompactViewport) 10.dp else 16.dp
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 7.dp else 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SaffronGold.copy(alpha = 0.22f),
                                            border = BorderStroke(1.dp, UnoPalette.BrassBright.copy(alpha = 0.78f)),
                                            modifier = Modifier.size(if (isCompactViewport) 32.dp else 42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = UnoPalette.BrassBright,
                                                    modifier = Modifier.size(if (isCompactViewport) 18.dp else 22.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.Start,
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            Text(
                                                text = if (isMatchFinished) {
                                                    "قهرمان مسابقه: $winnerName"
                                                } else {
                                                    "برنده راند ${unoBidiIsolate(PersianDigits.format(unoState.roundIndex))}: $winnerName"
                                                },
                                                style = unoTightTextStyle(
                                                    MaterialTheme.typography.titleMedium,
                                                    if (isCompactViewport) 13.5.sp else 17.sp,
                                                    if (isCompactViewport) 16.sp else 21.sp
                                                ),
                                                fontWeight = FontWeight.Black,
                                                color = UnoPalette.BrassBright,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subtitle,
                                                style = unoTightTextStyle(
                                                    MaterialTheme.typography.bodySmall,
                                                    if (isCompactViewport) 10.sp else 12.sp,
                                                    if (isCompactViewport) 13.sp else 16.sp
                                                ),
                                                color = UnoPalette.TextMutedWarm,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // خلاصه فشرده امتیازات رده‌بندی بالای کارت پیروزی با BiDi ایمن
                                    if (unoState.standings.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = UnoPalette.WalnutCardInner,
                                            border = BorderStroke(0.9.dp, UnoPalette.BrassMid.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        horizontal = if (isCompactViewport) 8.dp else 12.dp,
                                                        vertical = if (isCompactViewport) 6.dp else 8.dp
                                                    ),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                unoState.standings.take(4).forEachIndexed { idx, st ->
                                                    val pName = room.participants[st.playerId]?.displayName
                                                        ?: st.playerId.value
                                                    val isLeader = idx == 0
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (isLeader) {
                                                            UnoPalette.EmeraldAccent.copy(alpha = 0.36f)
                                                        } else {
                                                            UnoPalette.ObsidianPlaque
                                                        },
                                                        border = BorderStroke(
                                                            0.8.dp,
                                                            if (isLeader) {
                                                                UnoPalette.EmeraldBright.copy(alpha = 0.6f)
                                                            } else {
                                                                UnoPalette.BrassMid.copy(alpha = 0.32f)
                                                            }
                                                        )
                                                    ) {
                                                        Text(
                                                            text = "$pName: ${unoBidiIsolate(PersianDigits.format(st.totalScore))}",
                                                            style = unoTightTextStyle(
                                                                MaterialTheme.typography.labelSmall,
                                                                if (isCompactViewport) 10.sp else 11.sp,
                                                                if (isCompactViewport) 12.sp else 14.sp
                                                            ),
                                                            fontWeight = if (isLeader) FontWeight.Black else FontWeight.SemiBold,
                                                            color = if (isLeader) UnoPalette.EmeraldBright else UnoPalette.IvoryCream,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // دکمه‌های اقدام بلافاصله قابل‌دیدن و کلیک بدون نیاز به اسکرول
                                    when {
                                        isMatchFinished && isSoloAiSession -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = onReplaySoloMatch,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = UnoPalette.EmeraldAccent,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("uno_replay_solo_button")
                                                ) {
                                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("دست دوباره", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = onRequestLeaveRoom,
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        containerColor = UnoPalette.ObsidianPlaque,
                                                        contentColor = UnoPalette.IvoryCream
                                                    ),
                                                    border = BorderStroke(1.dp, UnoPalette.BrassMid.copy(alpha = 0.72f)),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("uno_return_home_button")
                                                ) {
                                                    Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("خروج", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                        }

                                        isMatchFinished -> {
                                            Button(
                                                onClick = onReturnToLobby,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = UnoPalette.BurgundyButton,
                                                    contentColor = UnoPalette.IvoryCream
                                                ),
                                                border = BorderStroke(1.dp, UnoPalette.BrassMid.copy(alpha = 0.7f)),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("uno_return_to_lobby_button")
                                            ) {
                                                Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("بازگشت به لابی اتاق", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }

                                        else -> {
                                            Button(
                                                onClick = onAdvanceNextRound,
                                                enabled = canControlMatch,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = UnoPalette.BurgundyButton,
                                                    contentColor = UnoPalette.IvoryCream,
                                                    disabledContainerColor = Color(0xFF423033),
                                                    disabledContentColor = Color(0xFFBDAAAD)
                                                ),
                                                border = BorderStroke(1.dp, UnoPalette.BrassMid.copy(alpha = if (canControlMatch) 0.7f else 0.25f)),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("uno_next_round_button")
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (canControlMatch) {
                                                        "شروع راند بعدی"
                                                    } else {
                                                        "در انتظار میزبان برای شروع راند بعدی..."
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isMatchFinished && unoState.standings.isNotEmpty()) {
                            item(key = "uno_unified_podium") {
                                val unoPodium = remember(snapshot, unoState) {
                                    com.example.session.MatchAwardResolver.buildPayload(
                                        gameId = com.example.game.uno.UnoConstants.GAME_ID,
                                        standings = unoState.standings,
                                        displayNames = room.participants.mapValues { it.value.displayName },
                                        avatars = snapshot.participantAvatars,
                                        localPlayerId = snapshot.localPlayerId,
                                        localAvatarToken = snapshot.localAvatarToken
                                    )
                                }
                                if (unoPodium != null) {
                                    com.example.ui.components.UnifiedVictoryPodiumCard(
                                        payload = unoPodium,
                                        compact = isCompactViewport
                                    )
                                }
                            }
                        }

                        // کارت‌های باقی‌مانده حریفان در این راند
                        if (lastRound != null && lastRound.revealedRemainingHands.isNotEmpty()) {
                            item(key = "uno_revealed_hands") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = UnoPalette.WalnutCard,
                                    border = BorderStroke(1.2.dp, UnoPalette.BrassMid.copy(alpha = 0.62f)),
                                    shadowElevation = 0.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(if (isCompactViewport) 11.dp else 15.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "کارت‌های باقی‌مانده در پایان راند",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Black,
                                            color = UnoPalette.BrassBright
                                        )
                                        lastRound.revealedRemainingHands.forEach { (pid, cards) ->
                                            val pName = room.participants[pid]?.displayName ?: pid.value
                                            val pts = lastRound.opponentRemainingPoints[pid] ?: 0
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = UnoPalette.WalnutCardInner,
                                                border = BorderStroke(0.8.dp, UnoPalette.BrassMid.copy(alpha = 0.28f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 11.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = pName,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = UnoPalette.IvoryCream,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = "${unoBidiIsolate(PersianDigits.format(pts))} امتیاز",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = UnoPalette.BrassBright
                                                        )
                                                    }
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        cards.forEach { card ->
                                                            val cStyle = unoColorStyle(card.color)
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = cStyle.fill,
                                                                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.5f))
                                                            ) {
                                                                Text(
                                                                    text = card.displayTitleFa(),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = cStyle.onFill,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                        }

                        // جدول رده‌بندی امتیازها
                        item(key = "uno_standings_card") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = UnoPalette.WalnutCard,
                                border = BorderStroke(1.2.dp, UnoPalette.BrassMid.copy(alpha = 0.55f)),
                                shadowElevation = 0.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(if (isCompactViewport) 11.dp else 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "جدول رده‌بندی امتیازها",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Black,
                                        color = UnoPalette.BrassBright
                                    )
                                    unoState.standings.forEach { st ->
                                        val rawName = room.participants[st.playerId]?.displayName ?: st.playerId.value
                                        val isElim = st.playerId in unoState.eliminatedPlayerIds
                                        val name = if (isElim) "$rawName (حذف‌شده)" else rawName
                                        val isFirst = st.rank == 1
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isFirst) {
                                                UnoPalette.EmeraldAccent.copy(alpha = 0.24f)
                                            } else {
                                                UnoPalette.WalnutCardInner
                                            },
                                            border = BorderStroke(
                                                0.9.dp,
                                                if (isFirst) {
                                                    UnoPalette.EmeraldBright.copy(alpha = 0.55f)
                                                } else {
                                                    UnoPalette.BrassMid.copy(alpha = 0.28f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("uno_standing_${st.playerId.value}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "رتبه ${unoBidiIsolate(PersianDigits.format(st.rank))}: $name",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isFirst) FontWeight.Bold else FontWeight.Normal,
                                                    color = UnoPalette.IvoryCream
                                                )
                                                Text(
                                                    text = "${unoBidiIsolate(PersianDigits.format(st.totalScore))} امتیاز",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Black,
                                                    color = if (isFirst) UnoPalette.EmeraldBright else UnoPalette.BrassBright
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
        }
    }

    if (showLeaveDialog) {
        UnoLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
internal fun UnoEarlyTerminationBanner(
    vote: EarlyTerminationVoteState,
    localPlayerId: PlayerId,
    onVote: (Boolean) -> Unit
) {
    val myVote = vote.votes[localPlayerId]
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("uno_early_term_banner"),
        shape = RoundedCornerShape(14.dp),
        color = UnoPalette.WalnutCard,
        border = BorderStroke(1.2.dp, UnoPalette.BrassMid.copy(alpha = 0.72f)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "رأی‌گیری پایان زودهنگام بازی اونو فعال است",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = UnoPalette.BrassBright
            )
            if (myVote == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onVote(true) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UnoPalette.BurgundyButton,
                            contentColor = UnoPalette.IvoryCream
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("موافق پایان", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onVote(false) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = UnoPalette.ObsidianPlaque,
                            contentColor = UnoPalette.IvoryCream
                        ),
                        border = BorderStroke(1.dp, UnoPalette.BrassMid.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ادامه بازی", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = if (myVote) "رأی شما ثبت شد: موافق پایان" else "رأی شما ثبت شد: ادامه بازی",
                    style = MaterialTheme.typography.labelMedium,
                    color = UnoPalette.TextMutedWarm
                )
            }
        }
    }
}

@Composable
internal fun UnoLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UnoPalette.WalnutCard,
        titleContentColor = UnoPalette.BrassBright,
        textContentColor = UnoPalette.IvoryCream,
        title = { Text("خروج امن از اتاق", fontWeight = FontWeight.Black) },
        text = { Text("آیا مطمئن هستید که می‌خواهید از بازی اونو و اتاق خارج شوید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = UnoPalette.PenaltyRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("خروج", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = UnoPalette.IvoryCream)
            }
        }
    )
}

private data class UnoFlightEvent(
    val key: String,
    val card: UnoCard,
    val startNorm: Offset,
    val endNorm: Offset,
    val isFaceDown: Boolean
)

@Composable
private fun UnoCardFlightOverlay(
    flight: UnoFlightEvent?,
    cardWidth: Dp,
    cardHeight: Dp,
    isDarkFlipSide: Boolean
) {
    if (flight == null) return
    val animEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    if (!animEnabled) return

    val progress = remember(flight.key) { Animatable(0f) }
    LaunchedEffect(flight.key, animSpeed) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = GamePacingConfig.cardFlyMs(animSpeed))
        )
    }

    val t = progress.value
    if (t >= 0.999f) return

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val eased = 1f - (1f - t) * (1f - t)
        val curX = flight.startNorm.x * wPx + (flight.endNorm.x - flight.startNorm.x) * wPx * eased
        val curY = flight.startNorm.y * hPx + (flight.endNorm.y - flight.startNorm.y) * hPx * eased -
            (kotlin.math.sin(eased * kotlin.math.PI).toFloat() * hPx * 0.09f)
        val landTiltDeg = ((flight.card.color.ordinal * 5 + flight.card.value.ordinal * 3) % 15 - 7).toFloat()
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (curX - cardWidth.toPx() / 2f).roundToInt(),
                        (curY - cardHeight.toPx() / 2f).roundToInt()
                    )
                }
                .graphicsLayer {
                    rotationZ = landTiltDeg + (1f - eased) * 14f
                    val arcBoost = kotlin.math.sin(eased * kotlin.math.PI).toFloat() * 0.12f
                    val scale = 0.88f + 0.12f * eased + arcBoost
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            if (flight.isFaceDown) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        rotationY = kotlin.math.sin(t * kotlin.math.PI).toFloat() * 38f
                        cameraDistance = 12f * density
                    }
                ) {
                    ClassicUnoMiniBackCard(
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        isDarkFlipSide = isDarkFlipSide
                    )
                }
            } else {
                MattelUnoCardFace(
                    card = flight.card,
                    cardWidth = cardWidth,
                    cardHeight = cardHeight,
                    isDarkFlipSide = isDarkFlipSide
                )
            }
        }
    }
}
