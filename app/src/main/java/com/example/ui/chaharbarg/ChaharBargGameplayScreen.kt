package com.example.ui.chaharbarg

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargTeamId
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.carddeck.TabletopOpponentsPerimeter
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.LastMoveBadgeChip
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.TabletopDealingOverlay
import com.example.ui.components.TabletopDealingPlanner
import com.example.ui.components.TabletopEmoteOverlayLayer
import com.example.ui.components.TabletopEmoteTriggerButton
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.playableCardLift
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopDealController
import com.example.ui.feedback.JamBaziFeedbackController
import com.example.ui.feedback.JamBaziSoundEffect
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.FloatingDeltaPopup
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
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardRedSuit
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val ComboHighlightPalette = listOf(
    Color(0xFFE53935),
    Color(0xFF1E88E5),
    Color(0xFF00897B),
    Color(0xFFFB8C00),
    Color(0xFF8E24AA),
    Color(0xFF00ACC1)
)

private fun chaharBargRankEquationLabel(rank: PlayingRank): String = when (rank) {
    PlayingRank.ACE -> "آس"
    PlayingRank.JACK -> "سرباز"
    PlayingRank.QUEEN -> "بی‌بی"
    PlayingRank.KING -> "شاه"
    else -> rank.faceBadge
}

private fun shortSeatNameFa(rawName: String, playerId: PlayerId): Pair<String, Boolean> {
    val isBot = BotPlayerCatalog.isBotPlayerId(playerId) || rawName.contains("(ربات)")
    val cleaned = rawName
        .replace("(ربات)", "")
        .trim()
        .ifEmpty { playerId.value.take(6) }
    return cleaned to isBot
}

private sealed interface ChaharBargFlightEvent {
    val id: Int
    val actorId: PlayerId

    data class DropCard(
        override val id: Int,
        override val actorId: PlayerId,
        val card: StandardPlayingCard,
        val targetSlotRef: DeckSlotRef,
        val targetIndex: Int,
        val totalTableCards: Int
    ) : ChaharBargFlightEvent

    data class CaptureCards(
        override val id: Int,
        override val actorId: PlayerId,
        val playedCard: StandardPlayingCard,
        val capturedCards: List<Pair<Int, StandardPlayingCard>>,
        val prevTableTotal: Int
    ) : ChaharBargFlightEvent
}

private fun Modifier.rotatedBoundsLayout(degrees: Float): Modifier =
    this.layout { measurable, constraints ->
        val placeable = measurable.measure(
            Constraints(
                minWidth = 0,
                maxWidth = constraints.maxHeight,
                minHeight = 0,
                maxHeight = constraints.maxWidth
            )
        )
        layout(placeable.height, placeable.width) {
            placeable.placeWithLayer(
                x = (placeable.height - placeable.width) / 2,
                y = (placeable.width - placeable.height) / 2
            ) {
                rotationZ = degrees
            }
        }
    }

@Composable
fun ChaharBargDealingPendingScreen(
    cbState: ChaharBargMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    ChaharBargWoodCarpetTableShell {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("chahar_barg_dealing_screen"),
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
                    color = CbPalette.WalnutCard,
                    border = BorderStroke(1.5.dp, CbPalette.BrassMid.copy(alpha = 0.85f)),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(color = CbPalette.BrassBright)
                        Text(
                            text = "بُر زدن دسته‌کارت چهاربرگ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = CbPalette.BrassBright
                        )
                        Text(
                            text = "در حال پخش ۴ کارت زمین (بدون سرباز) و ۴ کارت موج ۱ دست ${cbBidiIsolate(PersianDigits.format(cbState.handIndex))}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = CbPalette.TextMutedWarm,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = { showLeaveDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CbPalette.IvoryCream),
                            border = BorderStroke(1.dp, CbPalette.BrassMid.copy(alpha = 0.65f)),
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
        ChaharBargLeaveConfirmDialog(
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
fun ChaharBargGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
    errorFa: String?,
    onExposeRoubazCard: (DeckSlotRef) -> Unit,
    onPlayCard: (DeckSlotRef, List<DeckSlotRef>) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val localHand = snapshot.localChaharBargHand
    val isMyTurn = cbState.phase == ChaharBargPhase.PLAYING && cbState.currentTurnPlayerId == localId
    val isRoubazPhase = cbState.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE
    val isWavePending = cbState.phase == ChaharBargPhase.WAVE_DEAL_PENDING
    val hasExposedRoubazThisWave = localId in cbState.roubazExposedCardsByPlayer.keys

    var showLeaveDialog by remember { mutableStateOf(false) }
    var selectedHandSlotRef by remember { mutableStateOf<DeckSlotRef?>(null) }
    var selectedTableSlotRefs by remember { mutableStateOf<List<DeckSlotRef>>(emptyList()) }

    BackHandler { showLeaveDialog = true }

    LaunchedEffect(cbState.phase, cbState.currentWaveIndex, cbState.turnCounter, localHand) {
        if (selectedHandSlotRef != null && localHand.none { it.slotRef == selectedHandSlotRef }) {
            selectedHandSlotRef = null
            selectedTableSlotRefs = emptyList()
        } else if (!isMyTurn && !isRoubazPhase) {
            selectedHandSlotRef = null
            selectedTableSlotRefs = emptyList()
        }
    }

    val selectedHandEntry = remember(selectedHandSlotRef, localHand) {
        selectedHandSlotRef?.let { ref -> localHand.firstOrNull { it.slotRef == ref } }
    }

    val legalCaptureOptions = remember(selectedHandEntry, cbState.tableCards, cbState.config.limitMaxThreeCardsPerCapture) {
        if (selectedHandEntry != null && isMyTurn) {
            cbState.legalCaptureOptionsFor(selectedHandEntry.card)
        } else {
            emptyList()
        }
    }
    val validTableCandidates = remember(legalCaptureOptions) {
        legalCaptureOptions.flatten().toSet()
    }

    val turnTimerMs = cbState.config.turnTimerMs
    val timerStarted = if (isRoubazPhase) cbState.phaseStartedAtLogicalMs else cbState.turnStartedAtLogicalMs
    val isTimerPhase = cbState.phase == ChaharBargPhase.PLAYING || isRoubazPhase
    val isTimerActive = turnTimerMs != null && isTimerPhase
    val baseRemainingMs = if (turnTimerMs != null && isTimerPhase) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.CHAHAR_BARG_TURN] ?: run {
            val elapsed = (snapshot.currentMonotonicMs - timerStarted).coerceAtLeast(0L)
            (turnTimerMs - elapsed).coerceAtLeast(0L)
        }
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "cb:${cbState.matchId}:${cbState.handIndex}:${cbState.currentWaveIndex}:${cbState.turnCounter}:${cbState.phase}:$timerStarted",
        baseRemainingMs = baseRemainingMs,
        isActive = isTimerActive
    )

    // چرخش ترتیب نشستن بر اساس بازیکن محلی: [راست، بالا (یار)، چپ]
    val opponents = remember(cbState.seatOrder, localId) {
        val idx = cbState.seatOrder.indexOf(localId)
        if (idx >= 0) {
            (1 until cbState.seatOrder.size).map { offset ->
                cbState.seatOrder[(idx + offset) % cbState.seatOrder.size]
            }
        } else {
            cbState.seatOrder.filter { it != localId }
        }
    }

    val dealKey = "cb:${cbState.matchId}:${cbState.handIndex}:${cbState.currentWaveIndex}"
    val dealPlan = remember(dealKey, localHand.isNotEmpty(), opponents.size) {
        TabletopDealingPlanner.buildChaharBargWavePlan(
            dealKey = dealKey,
            waveIndex = cbState.currentWaveIndex,
            localHandCount = localHand.size,
            opponentHandCounts = opponents.map { cbState.handCountsByPlayer[it] ?: 4 },
            tableDealCount = if (cbState.currentWaveIndex == 1) cbState.tableCards.size.coerceIn(0, 6) else 0
        )
    }
    val dealController = rememberTabletopDealController(dealKey = dealKey, plan = dealPlan)

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current
    val feedback: JamBaziFeedbackController? = LocalJamBaziFeedback.current
    val haptics = rememberTabletopHaptics()
    val view = LocalView.current
    var isEmoteStripOpen by remember { mutableStateOf(false) }

    // موتور انیمیشن حرکت کارت + مکث واضح + جارو + گزارش زنده وضعیت بازی
    var previousObservedState by remember(cbState.matchId, cbState.handIndex) {
        mutableStateOf<ChaharBargMatchState?>(null)
    }
    var lastTurnReportFa by remember(cbState.matchId, cbState.handIndex) {
        mutableStateOf<String?>(null)
    }
    var activeFlight by remember(cbState.matchId, cbState.handIndex) {
        mutableStateOf<ChaharBargFlightEvent?>(null)
    }
    var hiddenDropSlotRef by remember(cbState.matchId, cbState.handIndex) {
        mutableStateOf<DeckSlotRef?>(null)
    }
    var lastDroppedSlotRef by remember(cbState.matchId, cbState.handIndex) {
        mutableStateOf<DeckSlotRef?>(null)
    }
    val flightProgress = remember { Animatable(1f) }

    LaunchedEffect(cbState.turnCounter, cbState.currentWaveIndex, cbState.tableCards, animationsEnabled, animationSpeed) {
        val prev = previousObservedState
        previousObservedState = cbState
        if (prev == null) {
            activeFlight = null
            hiddenDropSlotRef = null
            flightProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (cbState.currentWaveIndex != prev.currentWaveIndex) {
            lastDroppedSlotRef = null
            lastTurnReportFa = "پخش موج ${PersianDigits.format(cbState.currentWaveIndex)} از ${PersianDigits.format(cbState.totalWavesInHand)}"
        }
        if (cbState.turnCounter > prev.turnCounter && cbState.currentWaveIndex == prev.currentWaveIndex) {
            val actorId = prev.currentTurnPlayerId ?: localId
            val actorRawName = room.participants[actorId]?.displayName ?: actorId.value.take(6)
            val actorShort = shortSeatNameFa(actorRawName, actorId).first
            val actorIsLocal = actorId == localId

            val curRefs = cbState.tableCards.map { it.slotRef }.toSet()
            val removedWithIdx = prev.tableCards.mapIndexedNotNull { idx, sc ->
                if (sc.slotRef !in curRefs) idx to sc.card else null
            }

            if (removedWithIdx.isNotEmpty()) {
                lastDroppedSlotRef = null
                val actorKey = prev.scorerKeyFor(actorId)
                val prevSize = prev.capturedCardsByScorer[actorKey]?.size ?: 0
                val curPile = cbState.capturedCardsByScorer[actorKey].orEmpty()
                val added = if (curPile.size > prevSize) curPile.drop(prevSize) else emptyList()
                val playedCard = added.lastOrNull()
                val surNow = cbState.lastSurEvent?.takeIf { it.turnCounter == cbState.turnCounter }

                lastTurnReportFa = when {
                    surNow != null && surNow.isJackSur ->
                        "✨ سور سرباز! +۱۰ امتیاز برای ${if (actorIsLocal) "شما" else actorShort}"
                    surNow != null ->
                        "✨ سور! +۵ امتیاز برای ${if (actorIsLocal) "شما" else actorShort}"
                    playedCard != null && actorIsLocal ->
                        "شما با ${playedCard.displayTitleFa()}، ${PersianDigits.format(removedWithIdx.size)} برگ جمع کردید"
                    playedCard != null ->
                        "$actorShort با ${playedCard.displayTitleFa()}، ${PersianDigits.format(removedWithIdx.size)} برگ جمع کرد"
                    else ->
                        "$actorShort ${PersianDigits.format(removedWithIdx.size)} برگ جمع کرد"
                }

                if (surNow != null || playedCard?.rank == PlayingRank.JACK) {
                    haptics.accentPulse()
                } else {
                    haptics.lightTap()
                }

                if (animationsEnabled && playedCard != null) {
                    GameSfxSynthesizer.play(
                        if (surNow != null) GameSfxCue.VICTORY_FANFARE else GameSfxCue.COIN_GAIN,
                        enabled = feedback?.soundEnabled != false
                    )
                    activeFlight = ChaharBargFlightEvent.CaptureCards(
                        id = cbState.turnCounter,
                        actorId = actorId,
                        playedCard = playedCard,
                        capturedCards = removedWithIdx,
                        prevTableTotal = prev.tableCards.size
                    )
                    hiddenDropSlotRef = null
                    feedback?.playCue(JamBaziSoundEffect.CARD_FLICK, view = view, strongHaptic = false)
                    flightProgress.snapTo(0f)
                    delay(GamePacingConfig.trickTablePauseMs())
                    flightProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = GamePacingConfig.trickSweepMs(),
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            } else if (cbState.tableCards.size == prev.tableCards.size + 1) {
                val droppedSlot = cbState.tableCards.last()
                lastDroppedSlotRef = droppedSlot.slotRef
                lastTurnReportFa = if (actorIsLocal) {
                    "شما ${droppedSlot.card.displayTitleFa()} را روی زمین انداختید"
                } else {
                    "$actorShort ${droppedSlot.card.displayTitleFa()} روی زمین انداخت"
                }
                haptics.lightTap()

                if (animationsEnabled) {
                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
                    activeFlight = ChaharBargFlightEvent.DropCard(
                        id = cbState.turnCounter,
                        actorId = actorId,
                        card = droppedSlot.card,
                        targetSlotRef = droppedSlot.slotRef,
                        targetIndex = cbState.tableCards.lastIndex,
                        totalTableCards = cbState.tableCards.size
                    )
                    hiddenDropSlotRef = droppedSlot.slotRef
                    feedback?.playCue(JamBaziSoundEffect.CARD_FLICK, view = view, strongHaptic = false)
                    flightProgress.snapTo(0f)
                    flightProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = GamePacingConfig.cardFlyMs(animationSpeed),
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            }
            activeFlight = null
            hiddenDropSlotRef = null
        } else if (!animationsEnabled) {
            activeFlight = null
            hiddenDropSlotRef = null
            flightProgress.snapTo(1f)
        }
    }

    // ناپدیدشدن خودکار بنر جشن سور بعد از ۱.۸ ثانیه تا روی زمین قفل نشود
    val surTriggerKey = cbState.lastSurEvent
        ?.takeIf { it.turnCounter == cbState.turnCounter }
        ?.let { "${it.waveIndex}:${it.turnCounter}:${it.playerId.value}" }
    var dismissedSurKey by remember(cbState.matchId, cbState.handIndex) { mutableStateOf<String?>(null) }
    LaunchedEffect(surTriggerKey, animationSpeed) {
        if (surTriggerKey != null) {
            dismissedSurKey = null
            delay(animationSpeed.scaleDurationMs(1800).toLong())
            dismissedSurKey = surTriggerKey
        }
    }
    val showSurBanner = surTriggerKey != null && dismissedSurKey != surTriggerKey

    var showWaveToast by remember(dealKey) { mutableStateOf(animationsEnabled) }
    LaunchedEffect(dealKey, animationsEnabled, animationSpeed) {
        if (animationsEnabled) {
            showWaveToast = true
            delay(animationSpeed.scaleDurationMs(1250).toLong())
            showWaveToast = false
        } else {
            showWaveToast = false
        }
    }

    val isPartnershipFourSeats = opponents.size == 3
    val topOpponents = remember(opponents, isPartnershipFourSeats) {
        if (isPartnershipFourSeats) listOf(opponents[1]) else opponents
    }
    val rightOpponent = if (isPartnershipFourSeats) opponents[0] else null
    val leftOpponent = if (isPartnershipFourSeats) opponents[2] else null

    // متن دقیق نوار وضعیت پایین (بالای دست بازیکن)
    val liveStatusPillText = remember(
        lastTurnReportFa,
        cbState.phase,
        cbState.currentTurnPlayerId,
        cbState.isTeamMode,
        cbState.teamAssignmentsByPlayer,
        room.participants,
        localId
    ) {
        val turnId = cbState.currentTurnPlayerId
        val turnText = when {
            isRoubazPhase -> "چهاربرگ روباز — یک برگ انتخاب کنید"
            isWavePending -> "در حال آماده‌سازی موج بعدی..."
            turnId == localId -> "نوبت شماست — یک برگ انتخاب کنید"
            turnId != null -> {
                val raw = room.participants[turnId]?.displayName ?: turnId.value.take(6)
                val short = shortSeatNameFa(raw, turnId).first
                val isPartner = cbState.isTeamMode &&
                    cbState.teamAssignmentsByPlayer[turnId] == cbState.teamAssignmentsByPlayer[localId]
                val label = if (isPartner) "$short (یار)" else short
                "نوبت $label..."
            }
            else -> ""
        }
        val movePrefix = lastTurnReportFa?.takeIf { !isRoubazPhase && !isWavePending }
        when {
            movePrefix != null && turnText.isNotBlank() && turnId == localId -> "$movePrefix • نوبت شماست"
            movePrefix != null && turnText.isNotBlank() -> "$movePrefix • $turnText"
            movePrefix != null -> movePrefix
            else -> turnText
        }
    }

    ChaharBargWoodCarpetTableShell {
        // چیدمان ۱۰۰٪ قفل بدون اسکرول عمودی: همه اجزا هم‌زمان در صفحه جا می‌گیرند
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            if (activeFlight != null && ev.changes.any { it.pressed && !it.previousPressed }) {
                                activeFlight = null
                                hiddenDropSlotRef = null
                            }
                        }
                    }
                }
                .testTag("chahar_barg_gameplay_screen")
        ) {
            if (animationsEnabled && surTriggerKey != null) {
                val surNow = cbState.lastSurEvent
                FloatingDeltaPopup(
                    text = if (surNow.isJackSur) "+۱۰ سور سرباز!" else "+۵ سور!",
                    trigger = surTriggerKey,
                    positive = true,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 80.dp)
                        .zIndex(25f)
                )
            }
            if (showSurBanner) {
                val surNow = cbState.lastSurEvent
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CbPalette.WalnutCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, CbPalette.BrassBright),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp)
                        .zIndex(26f)
                        .testTag("cb_soor_burst_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        CardRoomSoorStarburstEmblem(
                            size = 30.dp,
                            contentDescription = if (surNow.isJackSur) "سور سرباز" else "سور"
                        )
                        Text(
                            text = if (surNow.isJackSur) "سور سرباز! +۱۰" else "سور! +۵",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = CbPalette.BrassBright,
                            maxLines = 1
                        )
                    }
                }
            }
            val fullWidth = maxWidth
            val fullHeight = maxHeight
            val isLandscape = fullWidth >= fullHeight
            val isCompactPortrait = !isLandscape && (fullHeight < 560.dp || fullWidth < 360.dp)
            val isCompactViewport = isLandscape || isCompactPortrait
            val tableRowsCount = ((cbState.tableCards.size - 1).coerceAtLeast(0) / 4) + 1
            val tableCardW = when {
                isLandscape && tableRowsCount >= 3 -> 38.dp
                isLandscape && tableRowsCount == 2 -> 46.dp
                isLandscape -> 54.dp
                isCompactPortrait && tableRowsCount >= 3 -> 36.dp
                isCompactPortrait && tableRowsCount == 2 -> 42.dp
                isCompactPortrait -> 48.dp
                tableRowsCount >= 3 -> 54.dp
                tableRowsCount == 2 -> 60.dp
                else -> 66.dp
            }
            val tableCardH = (tableCardW.value * 1.42f).roundToInt().dp
            val handCardW = when {
                isLandscape -> 54.dp
                isCompactPortrait -> 52.dp
                else -> 74.dp
            }
            val handCardH = when {
                isLandscape -> 76.dp
                isCompactPortrait -> 72.dp
                else -> 104.dp
            }
            val tableGap = when {
                isLandscape -> 5.dp
                isCompactPortrait -> 5.dp
                else -> 8.dp
            }

            val myTeamId = cbState.teamAssignmentsByPlayer[localId] ?: ChaharBargTeamId.TEAM_A
            val oppTeamId = if (myTeamId == ChaharBargTeamId.TEAM_A) ChaharBargTeamId.TEAM_B else ChaharBargTeamId.TEAM_A
            val myScorerKeyHud = cbState.scorerKeyFor(localId)
            val myScoreHud = cbState.cumulativeScoresByScorer[myScorerKeyHud] ?: 0
            val myClubsHud = cbState.capturedCardsByScorer[myScorerKeyHud]?.count { it.suit == PlayingSuit.CLUBS } ?: 0
            val mySurPointsHud = (cbState.normalSurCountsByScorer[myScorerKeyHud] ?: 0) * 5 +
                (cbState.jackSurCountsByScorer[myScorerKeyHud] ?: 0) * 10
            val myScoreTestTag = if (cbState.isTeamMode) "cb_team_score_card_${myTeamId.wireCode}" else "cb_my_score_badge"
            val mySurTestTag = "cb_live_sur_badge_${if (cbState.isTeamMode) myTeamId.wireCode else myScorerKeyHud}"

            val primaryOppIdHud = opponents.firstOrNull()
            val oppScorerKeyHud = if (cbState.isTeamMode) {
                oppTeamId.wireCode
            } else {
                primaryOppIdHud?.let { cbState.scorerKeyFor(it) }
            }
            val oppScoreHud = oppScorerKeyHud?.let { cbState.cumulativeScoresByScorer[it] ?: 0 } ?: 0
            val oppClubsHud = oppScorerKeyHud?.let { key ->
                cbState.capturedCardsByScorer[key]?.count { it.suit == PlayingSuit.CLUBS } ?: 0
            } ?: 0
            val oppSurPointsHud = oppScorerKeyHud?.let { key ->
                (cbState.normalSurCountsByScorer[key] ?: 0) * 5 +
                    (cbState.jackSurCountsByScorer[key] ?: 0) * 10
            } ?: 0
            val oppScoreTestTag = if (cbState.isTeamMode) "cb_team_score_card_${oppTeamId.wireCode}" else null
            val oppSurTestTag = oppScorerKeyHud?.let { "cb_live_sur_badge_$it" }
            val remainingDeckHud = cbState.remainingDeckCardsCount()

            @Composable
            fun RenderWaveBadge() {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = CbPalette.ObsidianPlaque,
                    border = BorderStroke(0.8.dp, CbPalette.BrassMid.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {
                            contentDescription = "دور ${PersianDigits.format(cbState.currentWaveIndex)} از ${PersianDigits.format(cbState.totalWavesInHand)}، دست ${PersianDigits.format(cbState.handIndex)}، ${PersianDigits.format(remainingDeckHud)} برگ باقی‌مانده"
                        }
                        .testTag("cb_wave_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 3.dp else 4.dp),
                        modifier = Modifier.padding(
                            horizontal = if (isCompactViewport) 5.dp else 6.dp,
                            vertical = if (isCompactViewport) 2.5.dp else 3.dp
                        )
                    ) {
                        Text(
                            text = if (isCompactViewport) {
                                cbBidiIsolate("${PersianDigits.format(cbState.currentWaveIndex)}/${PersianDigits.format(cbState.totalWavesInHand)}")
                            } else {
                                "دور ${cbBidiIsolate("${PersianDigits.format(cbState.currentWaveIndex)}/${PersianDigits.format(cbState.totalWavesInHand)}")}"
                            },
                            style = cbTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                if (isCompactViewport) 9.sp else 10.sp,
                                if (isCompactViewport) 11.sp else 12.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = CbPalette.IvoryCream,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "•",
                            style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 9.sp, 11.sp),
                            color = CbPalette.BrassMid.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                        Text(
                            text = if (isCompactViewport) {
                                cbBidiIsolate("${PersianDigits.format(remainingDeckHud)} کارت")
                            } else {
                                "دست ${cbBidiIsolate(PersianDigits.format(cbState.handIndex))}"
                            },
                            style = cbTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                if (isCompactViewport) 9.sp else 10.sp,
                                if (isCompactViewport) 11.sp else 12.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = CbPalette.BrassBright,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            @Composable
            fun RenderActionIconsRow() {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 3.dp else 4.dp)
                ) {
                    LocalInGameUtilityHudActions.current?.invoke()
                    if (room.activeVote == null) {
                        Surface(
                            shape = CircleShape,
                            color = CbPalette.ObsidianPlaque,
                            border = BorderStroke(0.8.dp, CbPalette.BrassMid.copy(alpha = 0.45f)),
                            modifier = Modifier.size(if (isCompactViewport) 28.dp else 32.dp)
                        ) {
                            IconButton(
                                onClick = onProposeEarlyTermination,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("cb_early_termination_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "پیشنهاد پایان زودهنگام بازی",
                                    tint = CbPalette.IvoryCream,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = CbPalette.ObsidianPlaque,
                        border = BorderStroke(0.8.dp, CbPalette.BrassMid.copy(alpha = 0.45f)),
                        modifier = Modifier.size(if (isCompactViewport) 28.dp else 32.dp)
                    ) {
                        IconButton(
                            onClick = { showLeaveDialog = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("cb_leave_room_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "خروج از اتاق",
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
                // ۱. نوار گوشه‌های بالا: تطبیقی برای Landscape تک‌خطی، موبایل کوچک دوخطی، و پرتره استاندارد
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
                                        ChaharBargScorePlaque(
                                            title = if (cbState.isTeamMode) "ما" else "شما",
                                            score = myScoreHud,
                                            clubsCount = myClubsHud,
                                            isMySide = true,
                                            compact = true,
                                            landscape = true,
                                            modifier = Modifier.testTag(myScoreTestTag)
                                        )
                                        if (mySurPointsHud > 0) {
                                            ChaharBargSurMedallion(
                                                surPoints = mySurPointsHud,
                                                compact = true,
                                                modifier = Modifier.testTag(mySurTestTag)
                                            )
                                        }
                                        RenderWaveBadge()
                                        if (liveRemainingMs != null) {
                                            CompactGamePhaseTimerPill(
                                                remainingMs = liveRemainingMs,
                                                urgentThresholdSec = 3,
                                                warningThresholdSec = 10,
                                                unitSuffix = "ث",
                                                testTag = "cb_turn_timer_chip"
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        TabletopOpponentsPerimeter(
                                            opponentCount = topOpponents.size,
                                            modifier = Modifier.testTag("cb_opponents_strip")
                                        ) { idx, seatMod ->
                                            ChaharBargOpponentSeatChip(
                                                pid = topOpponents[idx],
                                                snapshot = snapshot,
                                                cbState = cbState,
                                                localId = localId,
                                                compactViewport = true,
                                                showCardBacks = false,
                                                modifier = seatMod
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    LocalSessionChatAction.current?.let { chatTrigger ->
                                        Box(
                                            modifier = Modifier.size(28.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            chatTrigger()
                                        }
                                    }
                                    RenderActionIconsRow()
                                    if (oppScorerKeyHud != null) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (oppSurPointsHud > 0 && oppSurTestTag != null) {
                                                    ChaharBargSurMedallion(
                                                        surPoints = oppSurPointsHud,
                                                        compact = true,
                                                        modifier = Modifier.testTag(oppSurTestTag)
                                                    )
                                                }
                                                ChaharBargScorePlaque(
                                                    title = "حریف",
                                                    score = oppScoreHud,
                                                    clubsCount = oppClubsHud,
                                                    isMySide = false,
                                                    compact = true,
                                                    landscape = true,
                                                    modifier = if (oppScoreTestTag != null) {
                                                        Modifier.testTag(oppScoreTestTag)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    isCompactPortrait -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            ChaharBargScorePlaque(
                                                title = if (cbState.isTeamMode) "ما" else "شما",
                                                score = myScoreHud,
                                                clubsCount = myClubsHud,
                                                isMySide = true,
                                                compact = true,
                                                landscape = false,
                                                modifier = Modifier.testTag(myScoreTestTag)
                                            )
                                            if (mySurPointsHud > 0) {
                                                ChaharBargSurMedallion(
                                                    surPoints = mySurPointsHud,
                                                    compact = true,
                                                    modifier = Modifier.testTag(mySurTestTag)
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            TabletopOpponentsPerimeter(
                                                opponentCount = topOpponents.size,
                                                modifier = Modifier.testTag("cb_opponents_strip")
                                            ) { idx, seatMod ->
                                                ChaharBargOpponentSeatChip(
                                                    pid = topOpponents[idx],
                                                    snapshot = snapshot,
                                                    cbState = cbState,
                                                    localId = localId,
                                                    compactViewport = true,
                                                    showCardBacks = false,
                                                    modifier = seatMod
                                                )
                                            }
                                        }
                                    }

                                    if (oppScorerKeyHud != null) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                if (oppSurPointsHud > 0 && oppSurTestTag != null) {
                                                    ChaharBargSurMedallion(
                                                        surPoints = oppSurPointsHud,
                                                        compact = true,
                                                        modifier = Modifier.testTag(oppSurTestTag)
                                                    )
                                                }
                                                ChaharBargScorePlaque(
                                                    title = "حریف",
                                                    score = oppScoreHud,
                                                    clubsCount = oppClubsHud,
                                                    isMySide = false,
                                                    compact = true,
                                                    landscape = false,
                                                    modifier = if (oppScoreTestTag != null) {
                                                        Modifier.testTag(oppScoreTestTag)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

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
                                        LocalSessionChatAction.current?.let { chatTrigger ->
                                            Box(
                                                modifier = Modifier.size(28.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                chatTrigger()
                                            }
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            RenderWaveBadge()
                                        }
                                        if (liveRemainingMs != null) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                CompactGamePhaseTimerPill(
                                                    remainingMs = liveRemainingMs,
                                                    urgentThresholdSec = 3,
                                                    warningThresholdSec = 10,
                                                    unitSuffix = "ث",
                                                    testTag = "cb_turn_timer_chip"
                                                )
                                            }
                                        }
                                    }
                                    RenderActionIconsRow()
                                }
                            }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(top = 2.dp),
                                        horizontalAlignment = Alignment.Start,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                ChaharBargScorePlaque(
                                                    title = if (cbState.isTeamMode) "امتیاز ما" else "امتیاز شما",
                                                    score = myScoreHud,
                                                    clubsCount = myClubsHud,
                                                    isMySide = true,
                                                    compact = false,
                                                    landscape = false,
                                                    modifier = Modifier.testTag(myScoreTestTag)
                                                )
                                                if (mySurPointsHud > 0) {
                                                    ChaharBargSurMedallion(
                                                        surPoints = mySurPointsHud,
                                                        compact = false,
                                                        modifier = Modifier
                                                            .padding(start = 1.dp)
                                                            .testTag(mySurTestTag)
                                                    )
                                                }
                                            }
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
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                RenderWaveBadge()
                                            }
                                            if (liveRemainingMs != null) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                    CompactGamePhaseTimerPill(
                                                        remainingMs = liveRemainingMs,
                                                        urgentThresholdSec = 3,
                                                        warningThresholdSec = 10,
                                                        unitSuffix = "ث",
                                                        testTag = "cb_turn_timer_chip"
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // بالا وسط: کارت‌های واقعیِ نیمه‌پیدا و تگ تک‌خطی یار/حریف بالا
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = if (topOpponents.size >= 2) 42.dp else 0.dp)
                                        ) {
                                            TabletopOpponentsPerimeter(
                                                opponentCount = topOpponents.size,
                                                modifier = Modifier.testTag("cb_opponents_strip")
                                            ) { idx, seatMod ->
                                                ChaharBargOpponentSeatChip(
                                                    pid = topOpponents[idx],
                                                    snapshot = snapshot,
                                                    cbState = cbState,
                                                    localId = localId,
                                                    compactViewport = false,
                                                    showCardBacks = true,
                                                    modifier = seatMod
                                                )
                                            }
                                        }
                                    }

                                    // گوشه راست بالا: امتیاز حریف + نشانگر سور + آیکن‌های پایان و خروج
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 2.dp),
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (oppScorerKeyHud != null) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (oppSurPointsHud > 0 && oppSurTestTag != null) {
                                                        ChaharBargSurMedallion(
                                                            surPoints = oppSurPointsHud,
                                                            compact = false,
                                                            modifier = Modifier
                                                                .padding(end = 1.dp)
                                                                .testTag(oppSurTestTag)
                                                        )
                                                    }
                                                    ChaharBargScorePlaque(
                                                        title = "امتیاز حریف",
                                                        score = oppScoreHud,
                                                        clubsCount = oppClubsHud,
                                                        isMySide = false,
                                                        compact = false,
                                                        landscape = false,
                                                        modifier = if (oppScoreTestTag != null) {
                                                            Modifier.testTag(oppScoreTestTag)
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        RenderActionIconsRow()
                                    }
                                }
                            }
                        }
                    }
                }

                if (room.activeVote?.isOpen == true) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                        ChaharBargEarlyTerminationBanner(
                            vote = room.activeVote,
                            localPlayerId = localId,
                            onVote = onCastEarlyTerminationVote
                        )
                    }
                }

                if (cbState.dealerUnavailable) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                        ErrorMessageCard(
                            message = "پخش‌کننده کارت‌ها از اتاق خارج شده است؛ در حال بستن ایمن بازی...",
                            testTag = "cb_dealer_unavailable_banner"
                        )
                    }
                } else if (!errorFa.isNullOrBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                        ErrorMessageCard(
                            message = errorFa,
                            testTag = "cb_error_banner"
                        )
                    }
                }

                // ۲. عرصه باز و متقارن فرش + حریفان چپ و راست + شبکه ۴ستونی ثابت کارت‌های زمین
                val tableByRef = remember(cbState.tableCards) {
                    cbState.tableCards.associateBy { it.slotRef }
                }
                val distinctComboOptions = remember(legalCaptureOptions, tableByRef) {
                    legalCaptureOptions
                        .sortedBy { it.size }
                        .distinctBy { refs ->
                            refs.mapNotNull { tableByRef[it]?.card?.rank?.faceBadge }
                                .sorted()
                                .joinToString("+") + "_${refs.size}_${refs.toSet()}"
                        }
                        .take(6)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("cb_table_arena")
                ) {
                    if (isPartnershipFourSeats && leftOpponent != null && rightOpponent != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(2f)
                            ) {
                                ChaharBargSideOpponentSeat(
                                    pid = leftOpponent,
                                    snapshot = snapshot,
                                    cbState = cbState,
                                    isLeftEdge = true,
                                    compactViewport = isCompactViewport,
                                    modifier = Modifier.align(Alignment.CenterStart)
                                )
                                ChaharBargSideOpponentSeat(
                                    pid = rightOpponent,
                                    snapshot = snapshot,
                                    cbState = cbState,
                                    isLeftEdge = false,
                                    compactViewport = isCompactViewport,
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                )
                            }
                        }
                    }

                    // نشانگر دسته باقی‌مانده روی کناره فرش (سمت چپ بالای عرصه بازی)
                    val remainingDeckCount = cbState.remainingDeckCardsCount()
                    if (remainingDeckCount > 0) {
                        ChaharBargDeckStackBadge(
                            remainingCount = remainingDeckCount,
                            compact = isCompactViewport,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 10.dp, top = if (isCompactViewport) 4.dp else 10.dp)
                                .zIndex(4f)
                                .testTag("cb_deck_stack_badge")
                        )
                    }

                    // پشته مینیاتوری کارت‌های جمع‌شده تیم ما (گوشه پایین چپ زمین)
                    val myScorerKey = cbState.scorerKeyFor(localId)
                    val myCapturedCount = cbState.capturedCardsByScorer[myScorerKey]?.size ?: 0
                    if (myCapturedCount > 0) {
                        ChaharBargCapturedPileBadge(
                            capturedCount = myCapturedCount,
                            compact = isCompactViewport,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, bottom = 4.dp)
                                .zIndex(4f)
                                .testTag("cb_my_captured_pile_badge")
                        )
                    }

                    // روبان اعلان نوبت / سور درون ناحیه باز بالایی فرش (هرگز روی حریف بالا نمی‌افتد)
                    val cbTurnRibbonKey = when {
                        showSurBanner -> "sur:$surTriggerKey"
                        isMyTurn && cbState.phase == ChaharBargPhase.PLAYING -> "cb_turn:${cbState.handIndex}:${cbState.turnCounter}"
                        else -> null
                    }
                    val cbTurnRibbonText = when {
                        showSurBanner -> if (cbState.lastSurEvent.isJackSur) "✨ سور سرباز! +۱۰" else "✨ سور! +۵"
                        isMyTurn -> "نوبت شما!"
                        else -> ""
                    }
                    TurnAnnouncementRibbon(
                        text = cbTurnRibbonText,
                        triggerKey = cbTurnRibbonKey,
                        accentColor = if (showSurBanner) SaffronGoldLight else Color(0xFF5EEAD4),
                        backgroundColor = if (showSurBanner) Color(0xF0523205) else Color(0xE60B2B21),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (isCompactViewport) 6.dp else 12.dp)
                            .zIndex(24f)
                    )

                    // بنرهای کوتاه و خودناپدیدشونده روی فرش (جشن سور و اعلان موج)
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                            .zIndex(3f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (showWaveToast) {
                            val dealerName = cbState.dealerPlayerId?.let {
                                room.participants[it]?.displayName?.let { raw ->
                                    shortSeatNameFa(raw, it).first
                                }
                            }
                            val toastLabel = when {
                                cbState.handIndex == 1 && cbState.currentWaveIndex == 1 && cbState.turnCounter <= 1 && !dealerName.isNullOrBlank() ->
                                    "قرعه‌کشی شروع: پخش با $dealerName"
                                cbState.currentWaveIndex == 1 && cbState.turnCounter <= 1 ->
                                    "دست ${PersianDigits.format(cbState.handIndex)}"
                                else ->
                                    "موج ${PersianDigits.format(cbState.currentWaveIndex)} از ${PersianDigits.format(cbState.totalWavesInHand)}"
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xBD080D18),
                                border = BorderStroke(0.9.dp, SaffronGold.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("cb_wave_toast_pill")
                            ) {
                                Text(
                                    text = toastLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val surEvent = cbState.lastSurEvent
                        if (showSurBanner && surEvent.turnCounter == cbState.turnCounter) {
                            val rawName = room.participants[surEvent.playerId]?.displayName ?: "بازیکن"
                            val surName = if (surEvent.playerId == localId) {
                                "شما"
                            } else {
                                shortSeatNameFa(rawName, surEvent.playerId).first
                            }
                            val surScale by animateFloatAsState(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "cbSurScale"
                            )
                            GameMomentBanner(
                                titleFa = if (surEvent.isJackSur) {
                                    "سور سرباز! +۱۰ برای $surName"
                                } else {
                                    "سور! +۵ برای $surName"
                                },
                                subtitleFa = null,
                                icon = Icons.Filled.AutoAwesome,
                                accentColor = if (surEvent.isJackSur) SaffronGold else ChaharBargSurEmerald,
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .graphicsLayer {
                                        scaleX = surScale
                                        scaleY = surScale
                                    }
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("cb_sur_celebration_badge")
                            )
                        }
                    }

                    // شبکه ۴ستونی ثابت کارت‌های زمین روی ترنج برنجی مرکز فرش
                    val rosetteDiameter = when {
                        isLandscape -> 148.dp
                        isCompactPortrait -> 140.dp
                        else -> 212.dp
                    }
                    ChaharBargCenterMedallionRing(
                        diameter = rosetteDiameter,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isPartnershipFourSeats) {
                                    if (isCompactViewport) 38.dp else 48.dp
                                } else {
                                    10.dp
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val isResultsHold = cbState.phase == ChaharBargPhase.HAND_RESULTS ||
                            cbState.phase == ChaharBargPhase.MATCH_FINISHED
                        val holdSweptCards = if (isResultsHold && cbState.tableCards.isEmpty()) {
                            cbState.completedHands.lastOrNull()?.leftoverTableCardsSwept.orEmpty().takeLast(4)
                        } else {
                            emptyList()
                        }
                        if (cbState.tableCards.isEmpty() && holdSweptCards.isNotEmpty()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(tableGap, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.testTag("cb_table_cards_row")
                                ) {
                                    holdSweptCards.forEachIndexed { idx, sweptCard ->
                                        StandardPlayingCardFace(
                                            card = sweptCard,
                                            cardWidth = tableCardW,
                                            cardHeight = tableCardH,
                                            isSelected = idx == holdSweptCards.lastIndex,
                                            highlightTint = if (idx == holdSweptCards.lastIndex) SaffronGold else null
                                        )
                                    }
                                }
                            }
                        } else if (cbState.tableCards.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x8A070B14),
                                border = BorderStroke(0.8.dp, Color(0x3DFFFFFF)),
                                modifier = Modifier.testTag("cb_empty_table_badge")
                            ) {
                                Text(
                                    text = "زمین خالی است",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFF0F4FA),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            val rows = cbState.tableCards.chunked(4)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cb_table_cards_row"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(tableGap)
                            ) {
                                rows.forEachIndexed { rowIdx, rowCards ->
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(tableGap, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            rowCards.forEachIndexed { colIdx, slotCard ->
                                                val tableIdx = rowIdx * 4 + colIdx
                                                val isChosen = slotCard.slotRef in selectedTableSlotRefs
                                                val isCandidate = slotCard.slotRef in validTableCandidates
                                                val isJackLock = selectedHandEntry?.card?.rank == PlayingRank.JACK
                                                val isTableRevealed = dealController.isTableCardRevealed(tableIdx) &&
                                                    slotCard.slotRef != hiddenDropSlotRef

                                                val matchingComboIndices = if (
                                                    isMyTurn &&
                                                    selectedHandEntry != null &&
                                                    distinctComboOptions.size > 1 &&
                                                    !isJackLock
                                                ) {
                                                    distinctComboOptions.mapIndexedNotNull { cIdx, refs ->
                                                        if (slotCard.slotRef in refs) cIdx else null
                                                    }
                                                } else {
                                                    emptyList()
                                                }
                                                val isLastDropped = slotCard.slotRef == lastDroppedSlotRef &&
                                                    !isChosen && !isCandidate
                                                val comboTint = when {
                                                    !isChosen && matchingComboIndices.isNotEmpty() ->
                                                        ComboHighlightPalette[matchingComboIndices.first() % ComboHighlightPalette.size]
                                                    !isChosen && isCandidate -> SaffronGold
                                                    isLastDropped -> Color(0xFF38BDF8).copy(alpha = 0.72f)
                                                    else -> null
                                                }

                                                StandardPlayingCardFace(
                                                    card = slotCard.card,
                                                    cardWidth = tableCardW,
                                                    cardHeight = tableCardH,
                                                    isSelected = isChosen,
                                                    isPlayable = isCandidate && !isChosen,
                                                    isDimmed = selectedHandEntry != null && isMyTurn && !isCandidate,
                                                    highlightTint = comboTint,
                                                    onClick = if (isMyTurn && selectedHandEntry != null && isCandidate && !isJackLock) {
                                                        {
                                                            val matchedUniqueCombo = if (
                                                                matchingComboIndices.size == 1 &&
                                                                selectedTableSlotRefs.isEmpty()
                                                            ) {
                                                                distinctComboOptions[matchingComboIndices.first()]
                                                            } else {
                                                                null
                                                            }
                                                            if (matchedUniqueCombo != null) {
                                                                haptics.accentPulse()
                                                                val handRef = selectedHandEntry.slotRef
                                                                selectedHandSlotRef = null
                                                                selectedTableSlotRefs = emptyList()
                                                                onPlayCard(handRef, matchedUniqueCombo)
                                                            } else {
                                                                selectedTableSlotRefs = when (selectedHandEntry.card.rank) {
                                                                    PlayingRank.QUEEN, PlayingRank.KING -> {
                                                                        if (slotCard.slotRef in selectedTableSlotRefs) {
                                                                            emptyList()
                                                                        } else {
                                                                            listOf(slotCard.slotRef)
                                                                        }
                                                                    }
                                                                    else -> {
                                                                        if (slotCard.slotRef in selectedTableSlotRefs) {
                                                                            selectedTableSlotRefs - slotCard.slotRef
                                                                        } else {
                                                                            selectedTableSlotRefs + slotCard.slotRef
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        null
                                                    },
                                                    modifier = Modifier
                                                        .playableCardLift(
                                                            isPlayable = isCandidate && !isChosen,
                                                            isSelected = isChosen,
                                                            playableLift = if (isCompactViewport) 3.dp else 4.dp,
                                                            selectedLift = if (isCompactViewport) 6.dp else 8.dp
                                                        )
                                                        .graphicsLayer { alpha = if (isTableRevealed) 1f else 0f }
                                                        .testTag(
                                                            "cb_table_card_${slotCard.slotRef.deckEpoch}_${slotCard.slotRef.slotIndex}"
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ۳ و ۴. بخش پایینی قفل‌شده: گزارش زنده وضعیت + نوار جمع‌وجور اقدام بالای دست + بادبزن کامل دست بازیکن
                val showContextualActionBar = isWavePending ||
                    isRoubazPhase ||
                    (isMyTurn && selectedHandEntry != null)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 2.dp else 4.dp)
                ) {
                    if (!showContextualActionBar) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (liveStatusPillText.isNotBlank()) {
                                val hasLastMove = lastTurnReportFa != null && !isRoubazPhase && !isWavePending
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (hasLastMove) Color(0xD90A101E) else Color(0xBA070B14),
                                    border = BorderStroke(
                                        if (hasLastMove) 1.dp else 0.8.dp,
                                        if (hasLastMove) SaffronGold.copy(alpha = 0.7f) else Color(0x44D9B25F)
                                    ),
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .widthIn(max = 330.dp)
                                        .testTag("cb_live_status_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (hasLastMove) {
                                            LastMoveBadgeChip(accentColor = SaffronGold)
                                        }
                                        Text(
                                            text = liveStatusPillText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = if (isCompactViewport) 10.sp else 11.sp
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFF3F6FC),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }
                            }
                            TabletopEmoteTriggerButton(
                                isOpen = isEmoteStripOpen,
                                onToggle = { isEmoteStripOpen = !isEmoteStripOpen },
                                compact = isCompactViewport
                            )
                        }
                    }

                    if (showContextualActionBar) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CbPalette.WalnutCard.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, CbPalette.BrassMid.copy(alpha = 0.58f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .testTag("cb_action_bar")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = 8.dp,
                                        vertical = if (isCompactViewport) 4.dp else 6.dp
                                    ),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 3.dp else 5.dp)
                            ) {
                                when {
                                    isWavePending -> {
                                        Text(
                                            text = "در حال پخش موج بعدی (۴ کارت برای هر بازیکن)...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SaffronGold,
                                            modifier = Modifier.testTag("cb_wave_dealing_notice")
                                        )
                                    }
                                    isRoubazPhase -> {
                                        val chosen = selectedHandEntry
                                        val exposedCount = cbState.roubazExposedCardsByPlayer.size
                                        val totalNeeded = cbState.activePlayerIds.size
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = when {
                                                    hasExposedRoubazThisWave ->
                                                        "کارت روباز ثبت شد؛ منتظر بقیه (${PersianDigits.format(exposedCount)}/${PersianDigits.format(totalNeeded)})..."
                                                    chosen != null ->
                                                        "روباز: ${chosen.card.displayTitleFa()}"
                                                    else ->
                                                        "چهاربرگ روباز: ۱ کارت انتخاب کنید (${PersianDigits.format(exposedCount)}/${PersianDigits.format(totalNeeded)})"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("cb_roubaz_prompt_banner"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Button(
                                                onClick = {
                                                    chosen?.let { entry ->
                                                        selectedHandSlotRef = null
                                                        onExposeRoubazCard(entry.slotRef)
                                                    }
                                                },
                                                enabled = !hasExposedRoubazThisWave && chosen != null,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = SaffronGold,
                                                    contentColor = SaffronGoldInkFallback
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .height(if (isCompactViewport) 34.dp else 38.dp)
                                                    .testTag("cb_confirm_roubaz_button")
                                            ) {
                                                Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("رو کردن کارت", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                            }
                                        }
                                    }
                                    isMyTurn && selectedHandEntry != null -> {
                                        val chosen = selectedHandEntry
                                        val canCapture = selectedTableSlotRefs.isNotEmpty() &&
                                            cbState.isCaptureSubsetValid(chosen.card, selectedTableSlotRefs)
                                        val hasLegalCaptureOrSweep = legalCaptureOptions.isNotEmpty()
                                        val canDrop = cbState.canDropCard(chosen.card) && !hasLegalCaptureOrSweep

                                        val selectedCards = selectedTableSlotRefs.mapNotNull { tableByRef[it]?.card }
                                        val liveStatusText = when (chosen.card.rank) {
                                            PlayingRank.JACK -> if (hasLegalCaptureOrSweep) {
                                                "جارو با سرباز: ${PersianDigits.format(selectedTableSlotRefs.size)} برگ ✓"
                                            } else {
                                                "سرباز — می‌توانید روی زمین بیندازید"
                                            }
                                            PlayingRank.QUEEN, PlayingRank.KING -> when {
                                                canCapture -> "جمع همتای ${chosen.card.rank.titleFa} ✓"
                                                hasLegalCaptureOrSweep -> "همتای ${chosen.card.rank.titleFa} را لمس کنید"
                                                else -> "همتایی نیست — می‌توانید بیندازید"
                                            }
                                            else -> {
                                                val playedVal = chosen.card.rank.numericOrder
                                                val chosenEqLabel = chaharBargRankEquationLabel(chosen.card.rank)
                                                if (selectedCards.isNotEmpty()) {
                                                    val tableExpr = selectedCards.joinToString(" + ") {
                                                        chaharBargRankEquationLabel(it.rank)
                                                    }
                                                    val total = playedVal + selectedCards.sumOf { it.rank.numericOrder }
                                                    if (total == 11 && canCapture) {
                                                        "\u2066$chosenEqLabel + $tableExpr = ۱۱ ✓\u2069"
                                                    } else if (total < 11) {
                                                        val needed = 11 - total
                                                        "\u2066$chosenEqLabel + $tableExpr = ${PersianDigits.format(total)}\u2069 (نیاز به ${PersianDigits.format(needed)})"
                                                    } else {
                                                        "\u2066$chosenEqLabel + $tableExpr = ${PersianDigits.format(total)}\u2069 (> ۱۱)"
                                                    }
                                                } else if (hasLegalCaptureOrSweep) {
                                                    "روی کارت‌های رنگی یا گزینه جمع بزنید"
                                                } else {
                                                    "ترکیبی به ۱۱ نمی‌رسد — بیندازید"
                                                }
                                            }
                                        }

                                        if (distinctComboOptions.size > 1) {
                                            FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("cb_combo_chips_row"),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                distinctComboOptions.forEachIndexed { idx, comboRefs ->
                                                    val isComboActive = selectedTableSlotRefs.toSet() == comboRefs.toSet()
                                                    val comboCards = comboRefs.mapNotNull { tableByRef[it]?.card }
                                                    val chipDefaultInk = Color.White
                                                    Surface(
                                                        onClick = {
                                                            haptics.lightTap()
                                                            selectedTableSlotRefs = if (isComboActive) emptyList() else comboRefs
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (isComboActive) ChaharBargSurEmerald else Color(0xCC161F30),
                                                        border = BorderStroke(
                                                            width = if (isComboActive) 1.5.dp else 0.9.dp,
                                                            color = if (isComboActive) SaffronGold else Color(0x55FFFFFF)
                                                        ),
                                                        modifier = Modifier
                                                            .heightIn(min = if (isCompactViewport) 28.dp else 32.dp)
                                                            .semantics(mergeDescendants = true) {}
                                                            .testTag("cb_combo_chip_$idx")
                                                    ) {
                                                        val chipTint = ComboHighlightPalette[idx % ComboHighlightPalette.size]
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            Surface(
                                                                shape = RoundedCornerShape(3.dp),
                                                                color = chipTint,
                                                                modifier = Modifier.size(7.dp)
                                                            ) {}
                                                            if (isComboActive) {
                                                                Icon(
                                                                    imageVector = Icons.Filled.Check,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                            }
                                                            comboCards.forEachIndexed { cardIdx, comboCard ->
                                                                if (cardIdx > 0) {
                                                                    Text(
                                                                        text = "+",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = chipDefaultInk
                                                                    )
                                                                }
                                                                val cardChipColor = when {
                                                                    isComboActive -> Color.White
                                                                    comboCard.suit.isRed -> Color(0xFFFF8A80)
                                                                    else -> Color.White
                                                                }
                                                                Text(
                                                                    text = "${comboCard.rank.faceBadge}${comboCard.suit.symbol}\uFE0E",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = cardChipColor
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // ردیف جمع‌وجور تک‌خطی: برچسب جمع + دکمه جمع + دکمه انداختن
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = when {
                                                    canCapture -> ChaharBargSurEmerald.copy(alpha = 0.28f)
                                                    hasLegalCaptureOrSweep -> SaffronGold.copy(alpha = 0.22f)
                                                    else -> Color(0x661C2436)
                                                },
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (canCapture) CardSelectionEmerald else Color(0x44FFFFFF)
                                                ),
                                                modifier = Modifier
                                                    .weight(1.1f)
                                                    .semantics(mergeDescendants = true) {}
                                                    .testTag("cb_capture_sum_pill")
                                            ) {
                                                Text(
                                                    text = liveStatusText,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = if (isCompactViewport) 10.sp else 11.sp
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                                )
                                            }

                                            Button(
                                                onClick = {
                                                    haptics.accentPulse()
                                                    val refs = selectedTableSlotRefs
                                                    selectedHandSlotRef = null
                                                    selectedTableSlotRefs = emptyList()
                                                    onPlayCard(chosen.slotRef, refs)
                                                },
                                                enabled = canCapture,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ChaharBargSurEmerald,
                                                    contentColor = Color.White,
                                                    disabledContainerColor = Color(0xFF2B384A),
                                                    disabledContentColor = Color(0xFFD2DCEB)
                                                ),
                                                border = if (!canCapture) {
                                                    BorderStroke(0.9.dp, Color(0x6694A3B8))
                                                } else {
                                                    null
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                modifier = Modifier
                                                    .height(if (isCompactViewport) 32.dp else 36.dp)
                                                    .testTag("cb_capture_confirm_button")
                                            ) {
                                                if (canCapture) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                }
                                                Text(
                                                    text = if (chosen.card.rank == PlayingRank.JACK) {
                                                        "جارو"
                                                    } else {
                                                        "جمع (${PersianDigits.format(selectedTableSlotRefs.size)})"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    haptics.lightTap()
                                                    selectedHandSlotRef = null
                                                    selectedTableSlotRefs = emptyList()
                                                    onPlayCard(chosen.slotRef, emptyList())
                                                },
                                                enabled = canDrop,
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = Color.White,
                                                    disabledContentColor = Color(0x88CCCCCC)
                                                ),
                                                border = BorderStroke(
                                                    0.9.dp,
                                                    if (canDrop) Color(0xAAFFFFFF) else Color(0x44FFFFFF)
                                                ),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier
                                                    .height(if (isCompactViewport) 32.dp else 36.dp)
                                                    .testTag("cb_drop_card_button")
                                            ) {
                                                Text(
                                                    text = if (hasLegalCaptureOrSweep) "انداختن (غیرفعال)" else "انداختن",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // بادبزن کارت‌های دست بازیکن: فاصله کافی برای دید همیشگی شماره گوشه چپ-بالای همه برگ‌ها
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (isLandscape) 4.dp else if (isCompactPortrait) 6.dp else 12.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (localHand.isEmpty()) {
                            Spacer(
                                modifier = Modifier
                                    .height(handCardH * 0.4f)
                                    .testTag("cb_local_hand_row")
                            )
                        } else {
                            val canTapHand = isMyTurn || (isRoubazPhase && !hasExposedRoubazThisWave)
                            FannedCardsRow(
                                items = localHand,
                                cardWidth = handCardW,
                                cardHeight = handCardH,
                                liftHeadroom = if (isLandscape) 7.dp else if (isCompactPortrait) 9.dp else 16.dp,
                                maxStepFraction = if (localHand.size <= 3) 1.06f else 0.85f,
                                maxFanAngleDeg = if (localHand.size <= 3) 3.5f else 5.5f,
                                forceLtrFan = true,
                                preserveLtrNaturalZOrder = true,
                                isSelected = { selectedHandSlotRef == it.slotRef },
                                isPlayable = { isMyTurn && cbState.legalCaptureOptionsFor(it.card).isNotEmpty() },
                                modifier = Modifier.testTag("cb_local_hand_row")
                            ) { handIdx, entry ->
                                val isSelected = selectedHandSlotRef == entry.slotRef
                                val hasAnyCapture = isMyTurn && cbState.legalCaptureOptionsFor(entry.card).isNotEmpty()
                                val isHandRevealed = dealController.isLocalCardRevealed(handIdx, localHand.size)

                                StandardPlayingCardFace(
                                    card = entry.card,
                                    cardWidth = handCardW,
                                    cardHeight = handCardH,
                                    isSelected = isSelected,
                                    isPlayable = hasAnyCapture,
                                    isDimmed = selectedHandSlotRef != null && !isSelected,
                                    specialTagFa = null,
                                    onClick = if (canTapHand) {
                                        {
                                            if (selectedHandSlotRef == entry.slotRef) {
                                                // Double-tap play: if it's our turn and this card has a single unambiguous action
                                                // (drop when no captures exist, or unique capture option), play it immediately!
                                                haptics.lightTap()
                                                if (isMyTurn) {
                                                    val opts = cbState.legalCaptureOptionsFor(entry.card)
                                                    when {
                                                        opts.isEmpty() && cbState.canDropCard(entry.card) -> {
                                                            selectedHandSlotRef = null
                                                            selectedTableSlotRefs = emptyList()
                                                            onPlayCard(entry.slotRef, emptyList())
                                                        }
                                                        opts.size == 1 -> {
                                                            selectedHandSlotRef = null
                                                            selectedTableSlotRefs = emptyList()
                                                            onPlayCard(entry.slotRef, opts.first())
                                                        }
                                                        else -> {
                                                            selectedHandSlotRef = null
                                                            selectedTableSlotRefs = emptyList()
                                                        }
                                                    }
                                                } else {
                                                    selectedHandSlotRef = null
                                                    selectedTableSlotRefs = emptyList()
                                                }
                                            } else {
                                                haptics.lightTap()
                                                selectedHandSlotRef = entry.slotRef
                                                selectedTableSlotRefs = if (isMyTurn) {
                                                    val opts = cbState.legalCaptureOptionsFor(entry.card)
                                                    if (opts.size == 1) opts.first() else emptyList()
                                                } else {
                                                    emptyList()
                                                }
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .playableCardLift(
                                            isPlayable = hasAnyCapture,
                                            isSelected = isSelected,
                                            playableLift = if (isCompactViewport) 4.dp else 6.dp,
                                            selectedLift = if (isCompactViewport) 7.dp else 10.dp
                                        )
                                        .graphicsLayer { alpha = if (isHandRevealed) 1f else 0f }
                                        .testTag(
                                            "cb_hand_card_${entry.slotRef.deckEpoch}_${entry.slotRef.slotIndex}"
                                        )
                                )
                            }
                        }
                    }
                }
            }

            // ۵. لایه پرواز کارت از لبه بازیکن تا میز + مکث جمع + جاروی یکجای کارت‌ها
            ChaharBargCardFlightOverlay(
                event = activeFlight,
                progress = flightProgress.value,
                localId = localId,
                opponents = opponents,
                tableCardW = tableCardW,
                tableCardH = tableCardH,
                tableGap = tableGap
            )

            RadialBurstEffectOverlay(
                triggerKey = if (showSurBanner) surTriggerKey else null,
                colors = listOf(SaffronGold, ChaharBargSurEmerald, PlayingCardIvoryFace)
            )
            TabletopEmoteOverlayLayer(
                localPlayerId = localId,
                seatOrder = cbState.seatOrder,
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
        }
    }

    if (showLeaveDialog) {
        ChaharBargLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
private fun ChaharBargCardFlightOverlay(
    event: ChaharBargFlightEvent?,
    progress: Float,
    localId: PlayerId,
    opponents: List<PlayerId>,
    tableCardW: Dp,
    tableCardH: Dp,
    tableGap: Dp
) {
    if (event == null || progress >= 1f) return
    val density = LocalDensity.current

    fun actorAnchorNorm(actorId: PlayerId): Offset {
        if (actorId == localId) return Offset(0.50f, 0.86f)
        val idx = opponents.indexOf(actorId)
        return when {
            opponents.size == 3 && idx == 0 -> Offset(0.95f, 0.46f)
            opponents.size == 3 && idx == 1 -> Offset(0.50f, 0.05f)
            opponents.size == 3 && idx == 2 -> Offset(0.05f, 0.46f)
            else -> Offset(0.50f, 0.05f)
        }
    }

    fun slotCenterPx(index: Int, total: Int, wPx: Float, hPx: Float, cardWPx: Float, cardHPx: Float, gapPx: Float): Offset {
        val totalSafe = total.coerceAtLeast(1)
        val row = index / 4
        val col = index % 4
        val totalRows = ((totalSafe - 1) / 4) + 1
        val colsInRow = if (row == totalRows - 1) ((totalSafe - 1) % 4) + 1 else 4
        val x = wPx * 0.50f + (col - (colsInRow - 1) * 0.5f) * (cardWPx + gapPx)
        val y = hPx * 0.44f + (row - (totalRows - 1) * 0.5f) * (cardHPx + gapPx)
        return Offset(x, y)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val cardWPx = with(density) { tableCardW.toPx() }
        val cardHPx = with(density) { tableCardH.toPx() }
        val gapPx = with(density) { tableGap.toPx() }
        val halfW = cardWPx * 0.5f
        val halfH = cardHPx * 0.5f

        val actorNorm = actorAnchorNorm(event.actorId)
        val origin = Offset(wPx * actorNorm.x, hPx * actorNorm.y)

        when (event) {
            is ChaharBargFlightEvent.DropCard -> {
                val target = slotCenterPx(event.targetIndex, event.totalTableCards, wPx, hPx, cardWPx, cardHPx, gapPx)
                val eased = 1f - (1f - progress) * (1f - progress)
                val pos = Offset(
                    x = origin.x + (target.x - origin.x) * eased,
                    y = origin.y + (target.y - origin.y) * eased - kotlin.math.sin(eased * kotlin.math.PI).toFloat() * hPx * 0.04f
                )
                val landTiltDeg = ((event.card.suit.ordinal * 5 + event.card.rank.ordinal * 3 + event.targetIndex * 7) % 15 - 7).toFloat()
                StandardPlayingCardFace(
                    card = event.card,
                    cardWidth = tableCardW,
                    cardHeight = tableCardH,
                    isPlayable = true,
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset((pos.x - halfW).roundToInt(), (pos.y - halfH).roundToInt())
                        }
                        .graphicsLayer {
                            rotationZ = landTiltDeg + (1f - eased) * 14f
                            scaleX = 1.03f
                            scaleY = 1.03f
                        }
                )
            }
            is ChaharBargFlightEvent.CaptureCards -> {
                val capturedCenters = event.capturedCards.map { (idx, _) ->
                    slotCenterPx(idx, event.prevTableTotal, wPx, hPx, cardWPx, cardHPx, gapPx)
                }
                val centroid = if (capturedCenters.isNotEmpty()) {
                    Offset(
                        x = capturedCenters.map { it.x }.average().toFloat(),
                        y = capturedCenters.map { it.y }.average().toFloat()
                    )
                } else {
                    Offset(wPx * 0.5f, hPx * 0.44f)
                }
                val playedRestPos = Offset(centroid.x + cardWPx * 0.24f, centroid.y + cardHPx * 0.24f)

                val flyInEnd = 0.27f
                val sweepStart = 0.66f
                val sweepT = if (progress > sweepStart) {
                    val raw = ((progress - sweepStart) / (1f - sweepStart)).coerceIn(0f, 1f)
                    raw * raw * (3f - 2f * raw)
                } else {
                    0f
                }
                val fadeAlpha = if (progress > sweepStart) (1f - sweepT * 0.78f).coerceIn(0.22f, 1f) else 1f
                val highlightScale = if (progress in flyInEnd..sweepStart) 1.05f else 1f

                event.capturedCards.forEachIndexed { idx, (_, capCard) ->
                    val startSlot = capturedCenters[idx]
                    val curPos = Offset(
                        x = startSlot.x + (origin.x - startSlot.x) * sweepT,
                        y = startSlot.y + (origin.y - startSlot.y) * sweepT
                    )
                    StandardPlayingCardFace(
                        card = capCard,
                        cardWidth = tableCardW,
                        cardHeight = tableCardH,
                        highlightTint = ChaharBargSurEmerald,
                        isSelected = true,
                        modifier = Modifier
                            .absoluteOffset {
                                IntOffset((curPos.x - halfW).roundToInt(), (curPos.y - halfH).roundToInt())
                            }
                            .graphicsLayer {
                                scaleX = highlightScale
                                scaleY = highlightScale
                                alpha = fadeAlpha
                            }
                    )
                }

                val playedPos = when {
                    progress < flyInEnd -> {
                        val t = (progress / flyInEnd).coerceIn(0f, 1f)
                        val eased = 1f - (1f - t) * (1f - t)
                        Offset(
                            x = origin.x + (playedRestPos.x - origin.x) * eased,
                            y = origin.y + (playedRestPos.y - origin.y) * eased
                        )
                    }
                    progress <= sweepStart -> playedRestPos
                    else -> Offset(
                        x = playedRestPos.x + (origin.x - playedRestPos.x) * sweepT,
                        y = playedRestPos.y + (origin.y - playedRestPos.y) * sweepT
                    )
                }
                StandardPlayingCardFace(
                    card = event.playedCard,
                    cardWidth = tableCardW,
                    cardHeight = tableCardH,
                    highlightTint = SaffronGold,
                    isPlayable = true,
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset((playedPos.x - halfW).roundToInt(), (playedPos.y - halfH).roundToInt())
                        }
                        .graphicsLayer {
                            scaleX = highlightScale
                            scaleY = highlightScale
                            alpha = fadeAlpha
                            rotationZ = if (progress < flyInEnd) (1f - progress / flyInEnd) * 12f else 6f
                        }
                )
            }
        }
    }
}


@Composable
private fun ChaharBargSideOpponentSeat(
    pid: PlayerId,
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
    isLeftEdge: Boolean,
    compactViewport: Boolean,
    modifier: Modifier = Modifier
) {
    val room = snapshot.roomState
    val rawName = room.participants[pid]?.displayName ?: pid.value.take(6)
    val (shortName, isBot) = shortSeatNameFa(rawName, pid)
    val count = cbState.handCountsByPlayer[pid] ?: 0
    val isTurn = cbState.phase == ChaharBargPhase.PLAYING && cbState.currentTurnPlayerId == pid
    val roubaz = cbState.roubazExposedCardsByPlayer[pid]
    val backStyle = LocalCardBackStyle.current
    val visibleCount = count.coerceIn(0, 4)

    val cardShortSide = if (compactViewport) 26.dp else 36.dp
    val cardLongSide = if (compactViewport) 38.dp else 52.dp
    val cardEdgeHide = if (compactViewport) 14.dp else 20.dp
    val cardRot = if (isLeftEdge) 90f else -90f
    val containerW = (cardLongSide - cardEdgeHide + 6.dp).coerceAtLeast(24.dp)

    Column(
        modifier = modifier,
        horizontalAlignment = if (isLeftEdge) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(containerW)
                .clipToBounds(),
            contentAlignment = if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            // پشت کارت‌های افقی متقارن که لبه بیرونی آن‌ها خارج صفحه است و نیمه دیگر روی فرش دیده می‌شود
            if (visibleCount > 0) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (compactViewport) (-16).dp else (-22).dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .wrapContentWidth(
                            align = if (isLeftEdge) Alignment.Start else Alignment.End,
                            unbounded = true
                        )
                        .offset(x = if (isLeftEdge) -cardEdgeHide else cardEdgeHide)
                ) {
                    repeat(visibleCount) {
                        Box(modifier = Modifier.rotatedBoundsLayout(cardRot)) {
                            StandardPlayingCardBack(
                                cardWidth = cardShortSide,
                                cardHeight = cardLongSide,
                                backStyle = backStyle
                            )
                        }
                    }
                }
            }

            // تگ باریک و تک‌خطی اسم بازیکن چسبیده به لبه صفحه
            Surface(
                shape = RoundedCornerShape(
                    topStart = if (isLeftEdge) 0.dp else 7.dp,
                    bottomStart = if (isLeftEdge) 0.dp else 7.dp,
                    topEnd = if (isLeftEdge) 7.dp else 0.dp,
                    bottomEnd = if (isLeftEdge) 7.dp else 0.dp
                ),
                color = if (isTurn) Color(0xEB2E230B) else Color(0xC8070B14),
                border = BorderStroke(
                    width = if (isTurn) 1.6.dp else 0.8.dp,
                    color = if (isTurn) SaffronGold else Color(0x55FFFFFF)
                ),
                modifier = Modifier
                    .align(if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd)
                    .activeTurnGlow(isTurn = isTurn, glowColor = SaffronGold, cornerRadius = 7.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$shortName، ${PersianDigits.format(count)} برگ" +
                            if (isTurn) "، نوبت" else ""
                    }
                    .testTag("cb_opponent_chip_${pid.value}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .padding(horizontal = 3.dp, vertical = 6.dp)
                        .rotatedBoundsLayout(if (isLeftEdge) -90f else 90f)
                ) {
                    if (isBot) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = if (isTurn) SaffronGold else Color(0xFFB8C4D8),
                            modifier = Modifier.size(10.dp)
                        )
                    }
                    Text(
                        text = shortName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compactViewport) 10.sp else 11.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (isTurn) SaffronGold else Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        val oppCaptured = cbState.capturedCardsByScorer[cbState.scorerKeyFor(pid)]?.size ?: 0
        if (oppCaptured > 0) {
            ChaharBargCapturedPileBadge(
                capturedCount = oppCaptured,
                compact = true,
                micro = true,
                modifier = Modifier.testTag("cb_opp_captured_pile_${pid.value}")
            )
        }

        if (roubaz != null) {
            val suitColor = if (roubaz.card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = PlayingCardIvoryFace,
                border = BorderStroke(1.dp, PlayingCardBackGoldTrim),
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .testTag("cb_roubaz_badge_${pid.value}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = suitColor
                    )
                    Text(
                        text = roubaz.card.shortBadge(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = suitColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ChaharBargOpponentSeatChip(
    pid: PlayerId,
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
    localId: PlayerId,
    compactViewport: Boolean,
    showCardBacks: Boolean = true,
    modifier: Modifier = Modifier
) {
    val rawName = snapshot.roomState.participants[pid]?.displayName ?: pid.value.take(6)
    val (shortName, isBot) = shortSeatNameFa(rawName, pid)
    val count = cbState.handCountsByPlayer[pid] ?: 0
    val isTurn = cbState.phase == ChaharBargPhase.PLAYING && cbState.currentTurnPlayerId == pid
    val roubaz = cbState.roubazExposedCardsByPlayer[pid]
    val oppTeam = cbState.teamAssignmentsByPlayer[pid]
    val isPartner = oppTeam != null && oppTeam == cbState.teamAssignmentsByPlayer[localId]
    val backStyle = LocalCardBackStyle.current
    val visibleBacks = if (showCardBacks) count.coerceIn(0, 4) else 0

    val topCardW = if (compactViewport) 28.dp else 34.dp
    val topCardH = if (compactViewport) 40.dp else 48.dp

    Column(
        modifier = modifier.padding(top = if (showCardBacks) 2.dp else 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            if (visibleBacks > 0) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-topCardW.value * 0.34f).dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        repeat(visibleBacks) {
                            StandardPlayingCardBack(
                                cardWidth = topCardW,
                                cardHeight = topCardH,
                                backStyle = backStyle
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (isTurn) Color(0xEB2E230B) else CbPalette.ObsidianPlaque,
                border = BorderStroke(
                    width = if (isTurn) 1.5.dp else 0.8.dp,
                    color = if (isTurn) SaffronGold else CbPalette.BrassMid.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .activeTurnGlow(isTurn = isTurn, glowColor = SaffronGold, cornerRadius = 7.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$shortName، ${PersianDigits.format(count)} برگ" +
                            if (isTurn) "، نوبت" else ""
                    }
                    .testTag("cb_opponent_chip_${pid.value}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compactViewport) 3.dp else 4.dp),
                    modifier = Modifier.padding(
                        horizontal = if (compactViewport) 6.dp else 8.dp,
                        vertical = if (compactViewport) 2.5.dp else 3.dp
                    )
                ) {
                    if (isBot) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = if (isTurn) SaffronGold else CbPalette.TextMutedWarm,
                            modifier = Modifier.size(if (compactViewport) 10.dp else 11.dp)
                        )
                    }
                    Text(
                        text = shortName,
                        style = cbTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            if (compactViewport) 9.5.sp else 11.sp,
                            if (compactViewport) 11.5.sp else 13.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (isTurn) SaffronGold else CbPalette.IvoryCream,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!showCardBacks) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = cbBidiIsolate(PersianDigits.format(count)),
                                style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 8.5.sp, 10.sp),
                                fontWeight = FontWeight.Black,
                                color = CbPalette.BrassBright,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (isPartner) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0x33D9B25F)
                        ) {
                            Text(
                                text = "یار",
                                style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 8.5.sp, 10.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = SaffronGold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
            }
        }

        val oppCaptured = cbState.capturedCardsByScorer[cbState.scorerKeyFor(pid)]?.size ?: 0
        if (oppCaptured > 0 && showCardBacks) {
            ChaharBargCapturedPileBadge(
                capturedCount = oppCaptured,
                compact = true,
                micro = true,
                modifier = Modifier.testTag("cb_opp_captured_pile_${pid.value}")
            )
        }

        if (roubaz != null) {
            val suitColor = if (roubaz.card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = PlayingCardIvoryFace,
                border = BorderStroke(1.dp, PlayingCardBackGoldTrim),
                modifier = Modifier.testTag("cb_roubaz_badge_${pid.value}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(11.dp),
                        tint = suitColor
                    )
                    Text(
                        text = roubaz.card.shortBadge(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = suitColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
