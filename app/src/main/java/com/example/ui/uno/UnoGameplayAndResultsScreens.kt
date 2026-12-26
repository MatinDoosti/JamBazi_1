package com.example.ui.uno

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Campaign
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.TabletopSidePeripheralSeat
import com.example.ui.carddeck.TabletopTopPeripheralSeat
import com.example.ui.carddeck.UnoRadialPartyTable
import com.example.ui.carddeck.partitionPeripheralOpponents
import com.example.ui.carddeck.peripheralSeatAnchorNorm
import com.example.ui.carddeck.rotateOpponentsFromLocal
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.GameAtmosphereOverlay
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.LastMoveBadgeChip
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.MatchVictoryHeader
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
import com.example.ui.carddeck.ClassicUnoMiniBackCard
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.R
import com.example.ui.theme.SaffronGoldLight
import com.example.ui.theme.TurnAnnouncementRibbon
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalInGameUtilityHudActions
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.ChaharBargSurEmerald
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.UnoCardOnColor
import com.example.ui.theme.UnoFlipDarkArenaBack
import com.example.ui.theme.UnoFlipDarkArenaRim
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

    GameTableBackground(
        theme = GameSurfaceTheme.CASINO_FELT_BURGUNDY,
        respectTableThemeOverride = true,
        backdropDrawableRes = R.drawable.bg_game_uno,
        backdropScrimAlpha = 0.22f
    ) {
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
            ElevatedCard(
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 420.dp),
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
                        text = "بُر زدن دسته‌کارت اونو",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "در حال پخش دست ۷ کارتی راند ${PersianDigits.format(unoState.roundIndex)}...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showLeaveDialog = true },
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

    BackHandler { showLeaveDialog = true }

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

    val triggerPlayUnoEntry: (UnoLocalCardEntry, Boolean) -> Unit = { entry, isDrawn ->
        selectedHandSlotRef = null
        if (entry.card.value == UnoCardValue.DISCARD_ALL &&
            unoState.config.mode == UnoMode.NO_MERCY
        ) {
            onPlayDiscardAll(entry.slotRef)
        } else if (entry.card.value.requiresWildColorSelection(unoState.config.mode)) {
            pendingWildCardEntry = entry
            pendingWildIsDrawn = isDrawn
        } else if (entry.card.value.requiresTargetPlayer(unoState.config) &&
            activeOpponents.isNotEmpty()
        ) {
            pendingTargetCardEntry = entry
            pendingTargetIsDrawn = isDrawn
        } else if (isDrawn) {
            onPlayDrawnCard(null, null)
        } else {
            onPlayCard(entry.slotRef, null, null)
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
    var flightEvent by remember(dealKey) { mutableStateOf<UnoFlightEvent?>(null) }
    LaunchedEffect(unoState.turnCounter, unoState.topDiscardCard, unoState.discardPileSlots.size, unoState.handCountsByPlayer) {
        val actor = prevTurnPlayer ?: localId
        val nextCounter = unoState.turnCounter
        val discardChanged = unoState.discardPileSlots.size != prevDiscardCount
        val drawnSeat = unoState.handCountsByPlayer.entries.firstOrNull { (pid, count) ->
            count > (prevHandCounts[pid] ?: 0)
        }?.key
        if (nextCounter > prevTurnCounter && unoState.phase == UnoPhase.PLAYING) {
            GameSfxSynthesizer.play(
                if (unoState.pendingDrawCount > 0) GameSfxCue.HIT_EXPLOSION else GameSfxCue.CARD_FLIP
            )
            val top = unoState.topDiscardCard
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
    }

    GameTableBackground(
        theme = GameSurfaceTheme.CASINO_FELT_BURGUNDY,
        respectTableThemeOverride = true,
        backdropDrawableRes = R.drawable.bg_game_uno,
        backdropScrimAlpha = 0.20f
    ) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationX = unoShakePx }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("uno_gameplay_screen")
    ) {
        val isCompactViewport = maxHeight < 500.dp || maxWidth < 360.dp
        val isLargeHand = localHand.size > 12
        val hasSideSeats = seatPartition.leftSeat != null || seatPartition.rightSeat != null
        val centerCardWidth = when {
            isCompactViewport -> 58.dp
            else -> 82.dp
        }
        val centerCardHeight = when {
            isCompactViewport -> 82.dp
            else -> 116.dp
        }
        val handCardWidth = when {
            isCompactViewport && localHand.size > 15 -> 48.dp
            isCompactViewport -> 54.dp
            localHand.size > 16 -> 54.dp
            isLargeHand -> 60.dp
            else -> 70.dp
        }
        val handCardHeight = (handCardWidth.value * 1.45f).dp
        val denseTopArc = seatPartition.topArcSeats.size >= 3

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 6.dp, vertical = if (isCompactViewport) 2.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 3.dp else 6.dp)
        ) {
            // نوار HUD فشرده بالا (بدون گرفتن ارتفاع زیاد)
            val scoreLabel = if (unoState.config.targetWinScore == 0) {
                "تک‌دستی"
            } else {
                "هدف ${PersianDigits.format(unoState.config.targetWinScore)}"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xCC0A0F1A),
                    border = BorderStroke(0.8.dp, Color(0x44FFFFFF)),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "اونو • راند ${PersianDigits.format(unoState.roundIndex)}",
                            style = if (isCompactViewport) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${unoState.config.mode.titleFa} • $scoreLabel",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color(0xFFD6DEEC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                        color = Color(0xB80A0F1A),
                        border = BorderStroke(0.8.dp, Color(0x3DFFFFFF))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onProposeEarlyTermination,
                                modifier = Modifier
                                    .size(if (isCompactViewport) 38.dp else 44.dp)
                                    .testTag("uno_propose_early_term_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "پیشنهاد پایان زودهنگام بازی",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { showLeaveDialog = true },
                                modifier = Modifier
                                    .size(if (isCompactViewport) 38.dp else 44.dp)
                                    .testTag("uno_leave_room_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "خروج امن از اتاق",
                                    tint = Color.White,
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
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "پخش‌کننده کارت‌ها از اتاق خارج شده است؛ بازی با امتیازهای قبلی بسته می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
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
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = "شما به دلیل رسیدن به سقف ${PersianDigits.format(unoState.config.mercyHandLimit)} کارت از این راند حذف شدید (تماشاگر تا پایان راند).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            // ۱. قوس بالای حریفان (۲ تا ۱۰ بازیکن بدون شلوغی)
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
                        scoreSuffix = "${PersianDigits.format(scoreVal)} امتیاز",
                        statusBadgeText = if (calledUno) "تک کارت!" else null,
                        statusBadgeColor = UnoRedVivid,
                        isEliminated = isEliminated,
                        eliminatedTag = "uno_eliminated_badge_${oppId.value}",
                        catchButtonTag = if (isVulnerable) "uno_catch_button_${oppId.value}" else null,
                        catchButtonLabel = "مچ‌گیری!",
                        onCatchClick = if (isVulnerable) {
                            { onCatchForgotUno(oppId) }
                        } else null,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            // ۲. میانه انعطاف‌پذیر میز: صندلی‌های راست/چپ + میز شعاعی مرکزی
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (LocalTabletopAnimationsEnabled.current && unoImpactTrigger != null && unoState.pendingDrawCount > 0) {
                    FloatingDeltaPopup(
                        text = "+${PersianDigits.format(unoState.pendingDrawCount)} کارت!",
                        trigger = unoImpactTrigger,
                        positive = false,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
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
                        scoreSuffix = "${PersianDigits.format(unoState.cumulativeScores[oppId] ?: 0)} امتیاز",
                        statusBadgeText = if (calledUno) "اونو!" else null,
                        statusBadgeColor = UnoRedVivid,
                        isEliminated = isEliminated,
                        eliminatedTag = "uno_eliminated_badge_${oppId.value}",
                        catchButtonTag = if (isVulnerable) "uno_catch_button_${oppId.value}" else null,
                        catchButtonLabel = "مچ‌گیری!",
                        onCatchClick = if (isVulnerable) {
                            { onCatchForgotUno(oppId) }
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
                        scoreSuffix = "${PersianDigits.format(unoState.cumulativeScores[oppId] ?: 0)} امتیاز",
                        statusBadgeText = if (calledUno) "اونو!" else null,
                        statusBadgeColor = UnoRedVivid,
                        isEliminated = isEliminated,
                        eliminatedTag = "uno_eliminated_badge_${oppId.value}",
                        catchButtonTag = if (isVulnerable) "uno_catch_button_${oppId.value}" else null,
                        catchButtonLabel = "مچ‌گیری!",
                        onCatchClick = if (isVulnerable) {
                            { onCatchForgotUno(oppId) }
                        } else null,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }

                val sideClearance = if (hasSideSeats) (if (isCompactViewport) 44.dp else 62.dp) else 4.dp
                UnoRadialPartyTable(
                    activeRingColor = animatedRingColor,
                    isClockwise = unoState.playDirection == UnoPlayDirection.CLOCKWISE,
                    isDarkFlipSide = isFlipDark,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = sideClearance, vertical = 2.dp)
                        .testTag("uno_center_arena")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (isCompactViewport) 8.dp else 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 4.dp else 8.dp)
                    ) {
                        // نوار رنگ فعال + سمت فلیپ / سقف بی‌رحمی + جهت چرخش
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeColorLabel = when {
                                unoState.config.mode == UnoMode.ALL_WILD || unoState.activeColor == UnoCardColor.WILD ->
                                    "رنگ فعال: آزاد"
                                else -> "رنگ فعال: ${unoState.activeColor?.titleFa ?: "انتخاب نشده"}"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = animatedRingColor,
                                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.72f)),
                                modifier = Modifier
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("uno_active_color_badge")
                            ) {
                                Text(
                                    text = activeColorLabel,
                                    style = if (isCompactViewport) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = activeColorStyle.onFill,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isFlipMode) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isFlipDark) UnoFlipDarkArenaBack else MaterialTheme.colorScheme.secondaryContainer,
                                        border = if (isFlipDark) BorderStroke(1.dp, UnoFlipDarkArenaRim) else null,
                                        modifier = Modifier
                                            .semantics(mergeDescendants = true) {}
                                            .testTag("uno_flip_side_badge")
                                    ) {
                                        Text(
                                            text = unoState.activeFlipSide.titleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFlipDark) UnoCardOnColor else MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                } else if (unoState.config.mode == UnoMode.NO_MERCY) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier
                                            .semantics(mergeDescendants = true) {}
                                            .testTag("uno_mercy_limit_badge")
                                    ) {
                                        Text(
                                            text = "سقف حذف: ${PersianDigits.format(unoState.config.mercyHandLimit)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                val dirPulse by animateFloatAsState(
                                    targetValue = if (unoState.playDirection == UnoPlayDirection.CLOCKWISE) 1f else 1.05f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "unoDirPulse"
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xD80A0F1A),
                                    border = BorderStroke(0.8.dp, Color(0x44FFFFFF)),
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = dirPulse
                                            scaleY = dirPulse
                                        }
                                        .testTag("uno_direction_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        val isCw = unoState.playDirection == UnoPlayDirection.CLOCKWISE
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Icon(
                                                imageVector = if (isCw) {
                                                    Icons.AutoMirrored.Filled.RotateRight
                                                } else {
                                                    Icons.AutoMirrored.Filled.RotateLeft
                                                },
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        if (!isCompactViewport) {
                                            Text(
                                                text = if (isCw) "ساعت‌گرد" else "پادساعت‌گرد",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 14.dp else 18.dp),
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
                                        onAcceptPenalty()
                                    } else {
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
                                val hasUnderCard = unoState.discardPileSlots.size > 1
                                val highlightTop = !unoState.lastActionBannerFa.isNullOrBlank() ||
                                    unoState.phase == UnoPhase.ROUND_RESULTS ||
                                    unoState.phase == UnoPhase.MATCH_FINISHED
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .graphicsLayer { alpha = if (topVisible) 1f else 0f }
                                ) {
                                    // هاله رنگی ملایم مطابق رنگ فعال میز
                                    Box(
                                        modifier = Modifier
                                            .size(
                                                width = centerCardWidth + 14.dp,
                                                height = centerCardHeight + 14.dp
                                            )
                                            .border(
                                                width = 2.dp,
                                                color = animatedRingColor.copy(alpha = if (isFlipDark) 0.72f else 0.62f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .padding(3.dp)
                                            .then(
                                                if (highlightTop) {
                                                    Modifier.border(
                                                        width = 1.4.dp,
                                                        color = SaffronGold.copy(alpha = 0.72f),
                                                        shape = RoundedCornerShape(11.dp)
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    )
                                    // لبه کارت قبلی کج‌شده زیر کارت رویی برای حس پشته واقعی روی میز
                                    if (hasUnderCard) {
                                        Surface(
                                            shape = RoundedCornerShape(if (centerCardHeight < 76.dp) 6.dp else 8.dp),
                                            color = Color(0xFFEAE4D8),
                                            border = BorderStroke(0.9.dp, Color(0xFF282B36)),
                                            shadowElevation = 2.dp,
                                            modifier = Modifier
                                                .size(width = centerCardWidth, height = centerCardHeight)
                                                .offset(x = (-4).dp, y = 3.dp)
                                                .graphicsLayer { rotationZ = -8f }
                                        ) {}
                                    }
                                    MattelUnoCardFace(
                                        card = topCard,
                                        isPlayable = false,
                                        cardWidth = centerCardWidth,
                                        cardHeight = centerCardHeight,
                                        isDarkFlipSide = isFlipDark,
                                        modifier = Modifier.testTag("uno_discard_pile_card")
                                    )
                                }
                            }
                        }

                        if (unoState.phase == UnoPhase.OPENING_WILD_COLOR && !isMyTurn) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xD40A0F1A)
                            ) {
                                Text(
                                    text = "در انتظار انتخاب رنگ شروع توسط بازیکن اول...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else if (isRouletteWaiting) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xD40A0F1A)
                            ) {
                                Text(
                                    text = "در انتظار انتخاب رنگ رولت توسط بازیکن هدف...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
                                "پذیرش جریمه (+${PersianDigits.format(unoState.pendingDrawCount)} کارت)"
                            }
                            Button(
                                onClick = onAcceptPenalty,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = UnoPenaltyCrimson,
                                    contentColor = UnoCardOnColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .testTag("uno_accept_penalty_button")
                            ) {
                                Text(penaltyText, fontWeight = FontWeight.Bold)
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
                                    color = if (isMyTurn) Color(0xEB154734) else Color(0xD40A0F1A),
                                    border = if (isMyTurn) BorderStroke(1.dp, SaffronGold) else null,
                                    modifier = Modifier.testTag("uno_turn_banner")
                                ) {
                                    Text(
                                        text = if (hasPendingDealOp) "در حال پخش کارت..." else turnOwnerName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMyTurn) Color(0xFFF6E7C1) else Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                val oneCardHolders = unoState.handCountsByPlayer
                                    .filter { (pid, c) -> c == 1 && pid !in unoState.eliminatedPlayerIds }
                                    .keys
                                if (oneCardHolders.isNotEmpty()) {
                                    val unoAlertScale = remember(oneCardHolders.size) { Animatable(1f) }
                                    val unoAnimEnabled = LocalTabletopAnimationsEnabled.current
                                    LaunchedEffect(oneCardHolders, unoAnimEnabled) {
                                        if (unoAnimEnabled) {
                                            unoAlertScale.snapTo(1.28f)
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
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = unoAlertScale.value
                                                scaleY = unoAlertScale.value
                                            }
                                            .testTag("uno_one_card_alert_badge")
                                    ) {
                                        Text(
                                            text = "اونو!",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = UnoCardOnColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // نوار تصمیم پس از کشیدن کارت یا نوار تأیید لمس دوم کارت انتخاب‌شده بالای دست
            if (drawnChoice != null && isMyTurn) {
                val drawnCard = drawnEntry?.card
                val canPlayDrawn = drawnCard != null &&
                    unoState.isPlayableCard(drawnCard, forDrawnOnlyCheck = true)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, CardSelectionEmerald),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uno_drawn_choice_bar")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (drawnCard != null) {
                                "کارت کشیده‌شده: ${drawnCard.displayTitleFa()}"
                            } else {
                                "در حال آماده‌سازی کارت کشیده‌شده..."
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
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
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .testTag("uno_play_drawn_button")
                            ) {
                                Text("بازی کردن کارت")
                            }
                            OutlinedButton(
                                onClick = onPassAfterDraw,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .testTag("uno_pass_after_draw_button")
                            ) {
                                Text("رد کردن نوبت")
                            }
                        }
                    }
                }
            } else if (selectedHandEntry != null && canPlaySelectedEntry) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xEB0A0F1A),
                    border = BorderStroke(1.2.dp, SaffronGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uno_selected_card_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "انتخاب: ${selectedHandEntry.card.displayTitleFa()} (برای بازی دوباره لمس کنید)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { triggerPlayUnoEntry(selectedHandEntry, false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChaharBargSurEmerald,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("uno_play_selected_button")
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("بازی کردن", maxLines = 1)
                        }
                    }
                }
            }

            // نوار وضعیت زنده بالای دست + دکمه غیرهم‌پوشان تک‌کارت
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
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    isMyTurn -> SaffronGold
                    else -> Color(0x66FFFFFF)
                }
                Surface(
                    shape = RoundedCornerShape(if (isSpecialCallout) 14.dp else 10.dp),
                    color = if (isSpecialCallout) Color(0xEB0E1525) else Color(0xD80A0F1A),
                    border = BorderStroke(
                        width = if (isSpecialCallout || isMyTurn) 1.2.dp else 0.8.dp,
                        color = if (isSpecialCallout) statusAccent.copy(alpha = 0.85f) else statusAccent.copy(alpha = 0.55f)
                    ),
                    shadowElevation = if (isSpecialCallout) 4.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("uno_live_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hasActionBanner) {
                            LastMoveBadgeChip(accentColor = if (isSpecialCallout) statusAccent else SaffronGold)
                        } else if (isSpecialCallout) {
                            Icon(
                                imageVector = if (statusText.contains("تغییر")) Icons.Filled.SwapHoriz else Icons.Filled.Campaign,
                                contentDescription = null,
                                tint = statusAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSpecialCallout) FontWeight.Bold else FontWeight.Normal,
                            color = Color.White,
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
                    Button(
                        onClick = {
                            haptics.accentPulse()
                            onCallUno()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UnoRedVivid,
                            contentColor = UnoYellowVivid
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("uno_call_uno_button")
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "تک کارت!",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
                TabletopEmoteTriggerButton(
                    isOpen = isEmoteStripOpen,
                    onToggle = { isEmoteStripOpen = !isEmoteStripOpen },
                    compact = isCompactViewport
                )
            }

            // ۳. بادبزن تک‌ردیفه و پویا برای کارت‌های بازیکن (بدون شکستن به ۲ ردیف حتی برای ۱۵ تا ۲۰+ کارت)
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
                liftHeadroom = if (isCompactViewport) 10.dp else 16.dp,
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
                    .padding(bottom = if (isCompactViewport) 8.dp else 12.dp)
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
            backgroundColor = Color(0xEB3B1020),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isCompactViewport) 108.dp else 138.dp)
                .zIndex(24f)
        )
        UnoCardFlightOverlay(
            flight = flightEvent,
            cardWidth = centerCardWidth * 0.85f,
            cardHeight = centerCardHeight * 0.85f,
            isDarkFlipSide = isFlipDark
        )
        RadialBurstEffectOverlay(
            triggerKey = wildBurstTrigger,
            colors = listOf(UnoRedVivid, Color(0xFF0072BC), UnoYellowVivid, Color(0xFF009B48))
        )
        TabletopEmoteOverlayLayer(
            localPlayerId = localId,
            seatOrder = unoState.seatOrder,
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
            isUnoStyle = true,
            unoAmbientTint = animatedRingColor,
            peripheralSideSeats = true
        )

        if (unoState.phase == UnoPhase.OPENING_WILD_COLOR && isMyTurn) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 10.dp,
                border = BorderStroke(1.4.dp, SaffronGold),
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 16.dp)
                    .zIndex(60f)
                    .testTag("uno_opening_color_picker")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "کارت اول تغییر رنگ است — رنگ شروع میز را انتخاب کنید:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    UnoColorGridSelector(
                        testTagPrefix = "uno_opening_color",
                        colors = sideColors,
                        compact = true,
                        onSelectColor = onChooseOpeningWildColor
                    )
                }
            }
        } else if (isRouletteChoiceForMe) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 10.dp,
                border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 16.dp)
                    .zIndex(60f)
                    .testTag("uno_roulette_color_picker")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "رولت رنگ! یکی از رنگ‌ها را انتخاب کنید تا کارت‌ها تا رسیدن به همان رنگ کشیده شوند:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    UnoColorGridSelector(
                        testTagPrefix = "uno_roulette_color",
                        colors = sideColors,
                        compact = true,
                        onSelectColor = onChooseColorRouletteColor
                    )
                }
            }
        }
    }
    }

    // دیالوگ انتخاب رنگ برای کارت‌های Wild / +4 وحشی / +۲ وحشی فلیپ
    val wildEntry = pendingWildCardEntry
    if (wildEntry != null) {
        UnoWildColorPickerDialog(
            title = "انتخاب رنگ ${wildEntry.card.value.titleFa}",
            subtitle = if (isFlipDark) {
                "رنگ سمت تاریک میز پس از انداختن این کارت را مشخص کنید:"
            } else {
                "رنگ بعدی میز پس از انداختن این کارت را مشخص کنید:"
            },
            colors = sideColors,
            onSelectColor = { chosen ->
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
            isTargetedDraw -> "+۲ هدفمند آل وایلد"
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
            onChallenge = onChallengeWildDrawFour,
            onDecline = onDeclineWildDrawFourChallenge,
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
    LaunchedEffect(isMatchFinished) {
        if (isMatchFinished) {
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

    GameTableBackground(
        theme = GameSurfaceTheme.CASINO_FELT_BURGUNDY,
        respectTableThemeOverride = true,
        backdropDrawableRes = R.drawable.bg_game_uno,
        backdropScrimAlpha = 0.28f
    ) {
        if (isMatchFinished) {
            GameAtmosphereOverlay(
                atmosphere = GameTableAtmosphere.VICTORY_GOLD,
                overlayAlpha = 0.56f
            )
        }
        ConfettiCannonOverlay(
            active = isMatchFinished && animationsEnabled,
            modifier = Modifier.zIndex(20f)
        )
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("uno_results_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                title = {
                    Text(
                        text = if (isMatchFinished) "نتیجه نهایی اونو" else "نتایج راند ${PersianDigits.format(unoState.roundIndex)}",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج از اتاق"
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding()
                    .testTag("uno_results_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

                // کارت برنده راند/مسابقه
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
                        "${lastRound.finishReasonFa} • +${PersianDigits.format(lastRound.pointsAwarded)} امتیاز از کارت‌های باقی‌مانده"
                    } else {
                        "نتیجه راند ${PersianDigits.format(unoState.roundIndex)}"
                    }
                    MatchVictoryHeader(
                        titleFa = if (isMatchFinished) {
                            "قهرمان مسابقه: $winnerName"
                        } else {
                            "برنده راند ${PersianDigits.format(unoState.roundIndex)}: $winnerName"
                        },
                        subtitleFa = subtitle,
                        accentColor = SaffronGold,
                        icon = Icons.Filled.EmojiEvents,
                        modifier = Modifier.testTag("uno_winner_banner")
                    )
                }

                // کارت‌های باقی‌مانده حریفان در این راند
                if (lastRound != null && lastRound.revealedRemainingHands.isNotEmpty()) {
                    item(key = "uno_revealed_hands") {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "کارت‌های باقی‌مانده در پایان راند",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                lastRound.revealedRemainingHands.forEach { (pid, cards) ->
                                    val pName = room.participants[pid]?.displayName ?: pid.value
                                    val pts = lastRound.opponentRemainingPoints[pid] ?: 0
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(pName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${PersianDigits.format(pts)} امتیاز",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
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
                                                    color = cStyle.fill
                                                ) {
                                                    Text(
                                                        text = card.displayTitleFa(),
                                                        style = MaterialTheme.typography.labelSmall,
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

                // جدول امتیازات تجمعی
                item(key = "uno_standings_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "جدول رده‌بندی امتیازها",
                                style = MaterialTheme.typography.titleMedium
                            )
                            unoState.standings.forEach { st ->
                                val rawName = room.participants[st.playerId]?.displayName ?: st.playerId.value
                                val isElim = st.playerId in unoState.eliminatedPlayerIds
                                val name = if (isElim) "$rawName (حذف‌شده)" else rawName
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("uno_standing_${st.playerId.value}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "رتبه ${PersianDigits.format(st.rank)}: $name",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "${PersianDigits.format(st.totalScore)} امتیاز",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // دکمه‌های اقدام
                item(key = "uno_results_actions") {
                    if (isMatchFinished) {
                        if (isSoloAiSession) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onReplaySoloMatch,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("uno_replay_solo_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بازی مجدد")
                                }
                                OutlinedButton(
                                    onClick = onRequestLeaveRoom,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("uno_return_home_button")
                                ) {
                                    Icon(Icons.Filled.Home, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بازگشت به خانه")
                                }
                            }
                        } else {
                            Button(
                                onClick = onReturnToLobby,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("uno_return_to_lobby_button")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("بازگشت به لابی اتاق")
                            }
                        }
                    } else {
                        Button(
                            onClick = onAdvanceNextRound,
                            enabled = canControlMatch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("uno_next_round_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (canControlMatch) {
                                    "شروع راند بعدی"
                                } else {
                                    "در انتظار میزبان برای شروع راند بعدی..."
                                }
                            )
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
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("uno_early_term_banner"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "رأی‌گیری پایان زودهنگام بازی اونو فعال است",
                style = MaterialTheme.typography.titleSmall
            )
            if (myVote == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onVote(true) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("موافق پایان")
                    }
                    OutlinedButton(
                        onClick = { onVote(false) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ادامه بازی")
                    }
                }
            } else {
                Text(
                    text = if (myVote) "رأی شما ثبت شد: موافق پایان" else "رأی شما ثبت شد: ادامه بازی",
                    style = MaterialTheme.typography.labelMedium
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
        title = { Text("خروج امن از اتاق") },
        text = { Text("آیا مطمئن هستید که می‌خواهید از بازی اونو و اتاق خارج شوید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("خروج")
            }
        },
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
                    val scale = 0.86f + 0.14f * eased
                    scaleX = scale
                    scaleY = scale
                    shadowElevation = 11f * density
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
