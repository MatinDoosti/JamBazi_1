package com.example.ui.hokm

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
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
import androidx.compose.ui.graphics.Brush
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
import com.example.game.carddeck.PlayingSuit
import com.example.game.hokm.HokmCompletedTrick
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.game.hokm.HokmPlayedCard
import com.example.game.hokm.HokmRules
import com.example.game.hokm.HokmTeamId
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.carddeck.rotateOpponentsFromLocal
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.GameAtmosphereOverlay
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.LastMoveBadgeChip
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.TabletopEmoteOverlayLayer
import com.example.ui.components.TabletopEmoteTriggerButton
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.playableCardLift
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.feedback.JamBaziFeedbackController
import com.example.ui.feedback.JamBaziSoundEffect
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.SaffronGoldLight
import com.example.ui.theme.TurnAnnouncementRibbon
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalInGameUtilityHudActions
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.SaffronGold
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class HokmSeatEdge {
    BOTTOM,
    RIGHT,
    TOP,
    LEFT
}

private sealed interface HokmTrickAnimState {
    data class CardFlyIn(
        val id: Int,
        val playedCard: HokmPlayedCard
    ) : HokmTrickAnimState

    data class CompletedTrickSweep(
        val id: Int,
        val completedTrick: HokmCompletedTrick
    ) : HokmTrickAnimState
}

private fun shortHokmSeatNameFa(rawName: String, playerId: PlayerId): Pair<String, Boolean> {
    val isBot = BotPlayerCatalog.isBotPlayerId(playerId) || rawName.contains("(ربات)")
    val cleaned = rawName
        .replace("(ربات)", "")
        .trim()
        .ifEmpty { playerId.value.take(6) }
    return cleaned to isBot
}

private fun Modifier.rotatedHokmBoundsLayout(degrees: Float): Modifier =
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
fun HokmDealingPendingScreen(
    hokmState: HokmMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    GameTableBackground(
        theme = GameSurfaceTheme.CASINO_FELT_GREEN,
        respectTableThemeOverride = true
    ) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("hokm_dealing_screen"),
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
                            text = "بُر زدن دسته‌کارت حکم",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "در حال تعیین حاکم و پخش ۵ کارت اولیه دست ${PersianDigits.format(hokmState.handIndex)}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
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
        HokmLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
fun HokmGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    hokmState: HokmMatchState,
    errorFa: String?,
    onSelectTrumpSuit: (PlayingSuit) -> Unit,
    onPlayCard: (DeckSlotRef) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val rawLocalHand = snapshot.localHokmHand
    val sortedLocalHand = remember(rawLocalHand, hokmState.trumpSuit) {
        HokmRules.sortHandForDisplay(rawLocalHand, hokmState.trumpSuit)
    }
    val legalCardRefs = remember(sortedLocalHand, hokmState.currentTrick, hokmState.phase, hokmState.currentTurnPlayerId, localId) {
        if (hokmState.phase == HokmPhase.PLAYING && hokmState.currentTurnPlayerId == localId) {
            HokmRules.legalEntries(sortedLocalHand, hokmState.currentTrick).map { it.slotRef }.toSet()
        } else {
            emptySet()
        }
    }

    val isTrumpSelection = hokmState.phase == HokmPhase.TRUMP_SELECTION
    val isRemainingPending = hokmState.phase == HokmPhase.REMAINING_DEAL_PENDING
    val isLocalHakemChoosingTrump = isTrumpSelection && hokmState.hakemPlayerId == localId
    val isMyTurn = hokmState.phase == HokmPhase.PLAYING && hokmState.currentTurnPlayerId == localId

    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val turnTimerMs = hokmState.config.turnTimerMs
    val timerStarted = if (isTrumpSelection) hokmState.phaseStartedAtLogicalMs else hokmState.turnStartedAtLogicalMs
    val isTimerPhase = hokmState.phase == HokmPhase.PLAYING || isTrumpSelection
    val isTimerActive = turnTimerMs != null && isTimerPhase
    val baseRemainingMs = if (turnTimerMs != null && isTimerPhase) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.HOKM_TURN] ?: run {
            val elapsed = (snapshot.currentMonotonicMs - timerStarted).coerceAtLeast(0L)
            (turnTimerMs - elapsed).coerceAtLeast(0L)
        }
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "hokm:${hokmState.matchId}:${hokmState.handIndex}:${hokmState.turnCounter}:${hokmState.phase}:$timerStarted",
        baseRemainingMs = baseRemainingMs,
        isActive = isTimerActive
    )

    val opponents = remember(hokmState.seatOrder, localId) {
        rotateOpponentsFromLocal(hokmState.seatOrder, localId)
    }

    fun seatEdgeForPlayer(pid: PlayerId): HokmSeatEdge {
        if (pid == localId) return HokmSeatEdge.BOTTOM
        val idx = opponents.indexOf(pid)
        return when (opponents.size) {
            3 -> when (idx) {
                0 -> HokmSeatEdge.RIGHT
                1 -> HokmSeatEdge.TOP
                else -> HokmSeatEdge.LEFT
            }
            2 -> if (idx == 0) HokmSeatEdge.RIGHT else HokmSeatEdge.LEFT
            else -> HokmSeatEdge.TOP
        }
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current
    val feedback: JamBaziFeedbackController? = LocalJamBaziFeedback.current
    val haptics = rememberTabletopHaptics()
    val view = LocalView.current
    var isEmoteStripOpen by remember { mutableStateOf(false) }

    var previousObservedState by remember(hokmState.matchId, hokmState.handIndex) {
        mutableStateOf<HokmMatchState?>(null)
    }
    var lastTurnReportFa by remember(hokmState.matchId, hokmState.handIndex) {
        mutableStateOf<String?>(null)
    }
    var activeTrickAnim by remember(hokmState.matchId, hokmState.handIndex) {
        mutableStateOf<HokmTrickAnimState?>(null)
    }
    val trickAnimProgress = remember { Animatable(1f) }

    LaunchedEffect(hokmState.turnCounter, hokmState.trumpSuit, hokmState.completedTricksCount, animationsEnabled, animationSpeed) {
        val prev = previousObservedState
        previousObservedState = hokmState
        if (prev == null) {
            activeTrickAnim = null
            trickAnimProgress.snapTo(1f)
            return@LaunchedEffect
        }

        if (prev.trumpSuit == null && hokmState.trumpSuit != null) {
            GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP)
            val hakemId = hokmState.hakemPlayerId
            val hakemName = if (hakemId == localId) {
                "شما"
            } else {
                hakemId?.let {
                    shortHokmSeatNameFa(room.participants[it]?.displayName ?: it.value.take(6), it).first
                } ?: "حاکم"
            }
            val suit = hokmState.trumpSuit
            lastTurnReportFa = "$hakemName حکم را ${suit.titleFa} (${suit.symbol}) انتخاب کرد"
        }

        val completedTrickNow = hokmState.lastCompletedTrick
        val completedNow = hokmState.completedTricksCount > prev.completedTricksCount &&
            completedTrickNow != null
        val cardAddedToCurrent = !completedNow && hokmState.currentTrick.size > prev.currentTrick.size

        if (completedNow) {
            val trick = completedTrickNow
            val winRaw = room.participants[trick.winnerPlayerId]?.displayName ?: trick.winnerPlayerId.value.take(6)
            val winName = if (trick.winnerPlayerId == localId) "شما" else shortHokmSeatNameFa(winRaw, trick.winnerPlayerId).first
            lastTurnReportFa = if (trick.winnerPlayerId == localId) {
                "شما با ${trick.winningCard.displayTitleFa()} این دست را بردید!"
            } else {
                "$winName با ${trick.winningCard.displayTitleFa()} این دست را برد!"
            }

            if (animationsEnabled) {
                // Keep all 4 cards continuously visible on the felt:
                // 1) 4th card flies in (0f -> 0.35f)
                // 2) Hold visibly on the felt for trickTablePauseMs()
                // 3) Smoothly sweep all 4 cards together toward the winner (0.35f -> 1f)
                // 4) Clear trick center ONLY after sweep completes.
                activeTrickAnim = HokmTrickAnimState.CompletedTrickSweep(
                    id = hokmState.turnCounter,
                    completedTrick = trick
                )
                GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, enabled = feedback?.soundEnabled != false)
                trickAnimProgress.snapTo(0f)
                trickAnimProgress.animateTo(
                    targetValue = 0.35f,
                    animationSpec = tween(
                        durationMillis = GamePacingConfig.cardFlyMs(animationSpeed),
                        easing = FastOutSlowInEasing
                    )
                )
                delay(GamePacingConfig.trickTablePauseMs())
                feedback?.playCue(JamBaziSoundEffect.CARD_CAPTURE_SWEEP, view = view, strongHaptic = false)
                haptics.lightTap()
                trickAnimProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = GamePacingConfig.trickSweepMs(),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            activeTrickAnim = null
        } else if (cardAddedToCurrent) {
            val added = hokmState.currentTrick.last()
            val actorRaw = room.participants[added.playerId]?.displayName ?: added.playerId.value.take(6)
            val actorShort = if (added.playerId == localId) "شما" else shortHokmSeatNameFa(actorRaw, added.playerId).first
            lastTurnReportFa = if (added.playerId == localId) {
                "شما ${added.card.displayTitleFa()} بازی کردید"
            } else {
                "$actorShort ${added.card.displayTitleFa()} بازی کرد"
            }

            if (animationsEnabled) {
                GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, enabled = feedback?.soundEnabled != false)
                activeTrickAnim = HokmTrickAnimState.CardFlyIn(
                    id = hokmState.turnCounter,
                    playedCard = added
                )
                trickAnimProgress.snapTo(0f)
                trickAnimProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = GamePacingConfig.cardFlyMs(animationSpeed),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            activeTrickAnim = null
        } else if (!animationsEnabled) {
            activeTrickAnim = null
            trickAnimProgress.snapTo(1f)
        }
    }

    var showHakemDrawPill by remember(hokmState.matchId, hokmState.handIndex) {
        mutableStateOf(hokmState.handIndex == 1 && hokmState.hakemDrawSteps.isNotEmpty())
    }
    LaunchedEffect(hokmState.matchId, hokmState.handIndex, animationSpeed) {
        if (hokmState.handIndex == 1 && hokmState.hakemDrawSteps.isNotEmpty()) {
            delay(animationSpeed.scaleDurationMs(2400).toLong())
            showHakemDrawPill = false
        }
    }

    val liveStatusPillText = remember(
        lastTurnReportFa,
        hokmState.phase,
        hokmState.currentTurnPlayerId,
        hokmState.hakemPlayerId,
        hokmState.currentTrick,
        hokmState.isTeamMode,
        hokmState.teamAssignmentsByPlayer,
        room.participants,
        localId,
        sortedLocalHand
    ) {
        val hakemId = hokmState.hakemPlayerId
        val hakemLabel = if (hakemId == localId) {
            "شما"
        } else {
            hakemId?.let {
                shortHokmSeatNameFa(room.participants[it]?.displayName ?: it.value.take(6), it).first
            } ?: "حاکم"
        }
        val leadSuit = hokmState.currentTrick.firstOrNull()?.card?.suit
        val mustFollowLeadSuit = if (leadSuit != null && sortedLocalHand.any { it.card.suit == leadSuit }) {
            leadSuit
        } else {
            null
        }

        val turnText = when {
            isLocalHakemChoosingTrump -> "شما حاکم هستید — خال حکم را انتخاب کنید"
            isTrumpSelection -> "در حال انتخاب خال حکم توسط $hakemLabel..."
            isRemainingPending -> "در حال پخش بقیه کارت‌ها..."
            isMyTurn && mustFollowLeadSuit != null ->
                "نوبت شماست — باید خال ${mustFollowLeadSuit.titleFa} بازی کنید"
            isMyTurn -> "نوبت شماست — یک کارت بازی کنید"
            hokmState.currentTurnPlayerId != null -> {
                val turnId = hokmState.currentTurnPlayerId
                val raw = room.participants[turnId]?.displayName ?: turnId.value.take(6)
                val short = shortHokmSeatNameFa(raw, turnId).first
                val isPartner = hokmState.isTeamMode &&
                    hokmState.teamAssignmentsByPlayer[turnId] == hokmState.teamAssignmentsByPlayer[localId]
                val label = if (isPartner) "$short (یار)" else short
                "نوبت $label..."
            }
            else -> ""
        }
        val prefix = lastTurnReportFa?.takeIf { !isTrumpSelection && !isRemainingPending }
        when {
            prefix != null && turnText.isNotBlank() && isMyTurn -> "$prefix • $turnText"
            prefix != null && turnText.isNotBlank() -> "$prefix • $turnText"
            prefix != null -> prefix
            else -> turnText
        }
    }

    GameTableBackground(
        theme = GameSurfaceTheme.CASINO_FELT_GREEN,
        respectTableThemeOverride = true
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            if (activeTrickAnim != null && ev.changes.any { it.pressed && !it.previousPressed }) {
                                activeTrickAnim = null
                            }
                        }
                    }
                }
                .testTag("hokm_gameplay_screen")
        ) {
            val fullWidth = maxWidth
            val fullHeight = maxHeight
            val isCompactViewport = fullHeight < 520.dp || fullWidth < 340.dp
            val trickCardW = if (isCompactViewport) 48.dp else 64.dp
            val trickCardH = (trickCardW.value * 1.42f).roundToInt().dp
            val handCount = sortedLocalHand.size.coerceAtLeast(1)
            val availableFanWidth = (fullWidth - 8.dp).coerceAtLeast(240.dp)
            val maxUncoveredCenterCardW = ((availableFanWidth * 2f) / (handCount + 1)) - 2.dp
            val idealHandCardW = when {
                isCompactViewport -> 50.dp
                fullWidth < 380.dp -> 58.dp
                else -> 64.dp
            }
            val handCardW = minOf(idealHandCardW, maxUncoveredCenterCardW).coerceIn(42.dp, 64.dp)
            val handCardH = (handCardW.value * 1.42f).roundToInt().dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ۱. نوار بالای میز: امتیازها + حریف/یار بالا + نشانگر حکم + ابزارها
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // گوشه چپ بالا: امتیاز ما / امتیاز ۳ نفره + دکمه چت + شماره دست
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 2.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    if (hokmState.seatOrder.size == 3) {
                                        val myScore = hokmState.cumulativeScoresByScorer[localId.value] ?: 0
                                        val myTricks = hokmState.tricksWonByScorer[localId.value] ?: 0
                                        HokmCornerScorePill(
                                            title = "امتیاز شما",
                                            matchScore = myScore,
                                            targetPoints = hokmState.config.targetMatchPoints,
                                            tricks = myTricks,
                                            isMySide = true,
                                            compact = isCompactViewport,
                                            modifier = Modifier.testTag("hokm_my_score_pill")
                                        )
                                    } else {
                                        val myKey = hokmState.scorerKeyFor(localId)
                                        val myScore = hokmState.cumulativeScoresByScorer[myKey] ?: 0
                                        val myTricks = hokmState.tricksWonByScorer[myKey] ?: 0
                                        HokmCornerScorePill(
                                            title = if (hokmState.isTeamMode) "تیم ما" else "شما",
                                            matchScore = myScore,
                                            targetPoints = hokmState.config.targetMatchPoints,
                                            tricks = myTricks,
                                            isMySide = true,
                                            compact = isCompactViewport,
                                            modifier = Modifier.testTag("hokm_my_score_pill")
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    LocalSessionChatAction.current?.let { chatTrigger ->
                                        Box(
                                            modifier = Modifier.size(if (isCompactViewport) 28.dp else 32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            chatTrigger()
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Surface(
                                            shape = RoundedCornerShape(7.dp),
                                            color = Color(0xA6070B14),
                                            border = BorderStroke(0.7.dp, Color(0x44D9B25F)),
                                            modifier = Modifier
                                                .semantics(mergeDescendants = true) {}
                                                .testTag("hokm_hand_badge")
                                        ) {
                                            Text(
                                                text = "دست ${PersianDigits.format(hokmState.handIndex)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = if (isCompactViewport) 9.sp else 10.sp
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFF6E7C1),
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (liveRemainingMs != null) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            CompactGamePhaseTimerPill(
                                                remainingMs = liveRemainingMs,
                                                urgentThresholdSec = 3,
                                                warningThresholdSec = 10,
                                                unitSuffix = "ث",
                                                testTag = "hokm_turn_timer_chip"
                                            )
                                        }
                                    }
                                }
                            }

                            // بالا وسط: صندلی بالا (یار در ۴ نفره / حریف در ۲ نفره) یا نوار ۳ نفره + نشانگر حکم
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val topSeatPid: PlayerId? = when (opponents.size) {
                                        3 -> opponents[1]
                                        1 -> opponents[0]
                                        else -> null
                                    }
                                    if (topSeatPid != null) {
                                        HokmTopOpponentSeat(
                                            pid = topSeatPid,
                                            snapshot = snapshot,
                                            hokmState = hokmState,
                                            localId = localId,
                                            compactViewport = isCompactViewport
                                        )
                                    } else if (hokmState.seatOrder.size == 3) {
                                        // نوار جمع‌وجور امتیازات حریفان در حالت ۳ نفره
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.testTag("hokm_3p_score_strip")
                                        ) {
                                            opponents.forEach { oppId ->
                                                val raw = room.participants[oppId]?.displayName ?: oppId.value.take(6)
                                                val short = shortHokmSeatNameFa(raw, oppId).first
                                                val sc = hokmState.cumulativeScoresByScorer[oppId.value] ?: 0
                                                val tr = hokmState.tricksWonByScorer[oppId.value] ?: 0
                                                Surface(
                                                    shape = RoundedCornerShape(7.dp),
                                                    color = Color(0xA6070B14),
                                                    border = BorderStroke(0.7.dp, Color(0x44FFFFFF))
                                                ) {
                                                    Text(
                                                        text = "$short: ${PersianDigits.format(sc)}/${PersianDigits.format(hokmState.config.targetMatchPoints)} (د:${PersianDigits.format(tr)})",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = if (isCompactViewport) 9.sp else 10.sp
                                                        ),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    hokmState.trumpSuit?.let { activeTrump ->
                                        HokmTrumpSuitPill(
                                            suit = activeTrump,
                                            compact = isCompactViewport
                                        )
                                    }
                                }
                            }

                            // گوشه راست بالا: امتیاز حریف + ابزارهای قوانین/تنظیمات/پایان/خروج
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 2.dp),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    if (hokmState.seatOrder.size != 3 && opponents.isNotEmpty()) {
                                        val oppKey = if (hokmState.isTeamMode) {
                                            val myTeam = hokmState.teamAssignmentsByPlayer[localId] ?: HokmTeamId.TEAM_A
                                            if (myTeam == HokmTeamId.TEAM_A) HokmTeamId.TEAM_B.wireCode else HokmTeamId.TEAM_A.wireCode
                                        } else {
                                            hokmState.scorerKeyFor(opponents.first())
                                        }
                                        val oppScore = hokmState.cumulativeScoresByScorer[oppKey] ?: 0
                                        val oppTricks = hokmState.tricksWonByScorer[oppKey] ?: 0
                                        HokmCornerScorePill(
                                            title = if (hokmState.isTeamMode) "تیم حریف" else "حریف",
                                            matchScore = oppScore,
                                            targetPoints = hokmState.config.targetMatchPoints,
                                            tricks = oppTricks,
                                            isMySide = false,
                                            compact = isCompactViewport,
                                            modifier = Modifier.testTag("hokm_opp_score_pill")
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    LocalInGameUtilityHudActions.current?.invoke()
                                    if (room.activeVote == null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0x8A070B14),
                                            modifier = Modifier.size(if (isCompactViewport) 28.dp else 32.dp)
                                        ) {
                                            IconButton(
                                                onClick = onProposeEarlyTermination,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .testTag("hokm_early_termination_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Flag,
                                                    contentDescription = "پیشنهاد پایان زودهنگام بازی",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0x8A070B14),
                                        modifier = Modifier.size(if (isCompactViewport) 28.dp else 32.dp)
                                    ) {
                                        IconButton(
                                            onClick = { showLeaveDialog = true },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("hokm_leave_room_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                                contentDescription = "خروج از اتاق",
                                                tint = Color(0xFFFF8A80),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (room.activeVote?.isOpen == true) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                        HokmEarlyTerminationBanner(
                            vote = room.activeVote,
                            localPlayerId = localId,
                            onVote = onCastEarlyTerminationVote
                        )
                    }
                }

                if (hokmState.dealerUnavailable) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                        ErrorMessageCard(
                            message = "پخش‌کننده کارت‌ها از اتاق خارج شده است؛ در حال بستن ایمن بازی...",
                            testTag = "hokm_dealer_unavailable_banner"
                        )
                    }
                } else if (!errorFa.isNullOrBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                        ErrorMessageCard(
                            message = errorFa,
                            testTag = "hokm_error_banner"
                        )
                    }
                }

                // ۲. عرصه مرکزی میز + صندلی‌های چپ و راست (در ۳ و ۴ نفره) + میدان ۴ جهته دور جاری
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("hokm_trick_arena")
                ) {
                    if (animationsEnabled && hokmState.completedTricksCount > 0 && hokmState.lastCompletedTrick != null) {
                        val lastWinnerId = hokmState.lastCompletedTrick.winnerPlayerId
                        val isMyWin = lastWinnerId == localId ||
                            (hokmState.isTeamMode && hokmState.teamAssignmentsByPlayer[lastWinnerId] == hokmState.teamAssignmentsByPlayer[localId])
                        FloatingDeltaPopup(
                            text = if (isMyWin) "+۱ دست" else "دست حریف",
                            trigger = hokmState.completedTricksCount,
                            positive = isMyWin,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 18.dp)
                                .zIndex(12f)
                        )
                    }
                    val rightSeatPid: PlayerId? = when (opponents.size) {
                        3 -> opponents[0]
                        2 -> opponents[0]
                        else -> null
                    }
                    val leftSeatPid: PlayerId? = when (opponents.size) {
                        3 -> opponents[2]
                        2 -> opponents[1]
                        else -> null
                    }

                    if (leftSeatPid != null || rightSeatPid != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(2f)
                            ) {
                                if (leftSeatPid != null) {
                                    HokmSideOpponentSeat(
                                        pid = leftSeatPid,
                                        snapshot = snapshot,
                                        hokmState = hokmState,
                                        isLeftEdge = true,
                                        compactViewport = isCompactViewport,
                                        modifier = Modifier.align(Alignment.CenterStart)
                                    )
                                }
                                if (rightSeatPid != null) {
                                    HokmSideOpponentSeat(
                                        pid = rightSeatPid,
                                        snapshot = snapshot,
                                        hokmState = hokmState,
                                        isLeftEdge = false,
                                        compactViewport = isCompactViewport,
                                        modifier = Modifier.align(Alignment.CenterEnd)
                                    )
                                }
                            }
                        }
                    }

                    // بنر قرعه‌کشی حاکم (در دست ۱)
                    if (showHakemDrawPill && hokmState.hakemPlayerId != null) {
                        val hakemId = hokmState.hakemPlayerId
                        val hakemRaw = room.participants[hakemId]?.displayName ?: hakemId.value.take(6)
                        val hakemName = if (hakemId == localId) "شما" else shortHokmSeatNameFa(hakemRaw, hakemId).first
                        val aceCard = hokmState.hakemDrawSteps.lastOrNull()?.card
                        val aceLabel = aceCard?.shortBadge()?.let { " ($it\uFE0E)" }.orEmpty()
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp, start = 16.dp, end = 16.dp)
                                .widthIn(max = 320.dp)
                                .zIndex(3f)
                        ) {
                            GameMomentBanner(
                                titleFa = "👑 قرعه‌کشی حاکم: $hakemName با آس$aceLabel حاکم شد",
                                subtitleFa = null,
                                icon = Icons.Rounded.AutoAwesome,
                                accentColor = SaffronGold,
                                modifier = Modifier.testTag("hokm_hakem_draw_pill")
                            )
                        }
                    }

                    // Synchronously retain the completed 4-card trick even on the very first recomposition frame
                    // before LaunchedEffect starts, so the table NEVER flashes empty ("نوبت شروع این دور").
                    val pendingCompletedTrick = hokmState.lastCompletedTrick?.takeIf {
                        animationsEnabled &&
                            previousObservedState != null &&
                            hokmState.completedTricksCount > previousObservedState!!.completedTricksCount
                    }
                    val sweepState = (activeTrickAnim as? HokmTrickAnimState.CompletedTrickSweep)
                        ?: pendingCompletedTrick?.let {
                            HokmTrickAnimState.CompletedTrickSweep(
                                id = hokmState.turnCounter,
                                completedTrick = it
                            )
                        }
                    val flyInState = activeTrickAnim as? HokmTrickAnimState.CardFlyIn
                    val isHoldResultsShowcase = hokmState.phase == HokmPhase.HAND_RESULTS ||
                        hokmState.phase == HokmPhase.MATCH_FINISHED
                    val displayedTrickCards: List<HokmPlayedCard> = sweepState?.completedTrick?.cards
                        ?: hokmState.currentTrick.takeIf { it.isNotEmpty() }
                        ?: if (isHoldResultsShowcase) hokmState.lastCompletedTrick?.cards.orEmpty() else emptyList()

                    if (displayedTrickCards.isNotEmpty() || activeTrickAnim != null) {
                        HokmTrickCenterArena(
                            cards = displayedTrickCards,
                            seatEdgeForPlayer = ::seatEdgeForPlayer,
                            flyInState = flyInState,
                            sweepState = sweepState,
                            animProgress = if (activeTrickAnim == null && pendingCompletedTrick != null) 0f else trickAnimProgress.value,
                            cardWidth = trickCardW,
                            cardHeight = trickCardH,
                            compactViewport = isCompactViewport,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else if (hokmState.phase == HokmPhase.PLAYING) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x7A070B14),
                            border = BorderStroke(0.8.dp, Color(0x3DFFFFFF)),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .testTag("hokm_empty_trick_badge")
                        ) {
                            Text(
                                text = "نوبت شروع این دور",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFF0F4FA),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // انیمیشن روبان نوبت / انتخاب حکم درون ناحیه باز بالایی زمین (هرگز روی یار/حریف بالا یا نشانگر حکم نمی‌افتد)
                    val turnRibbonKey = when {
                        hokmState.trumpSuit != null && hokmState.completedTricksCount == 0 && hokmState.currentTrick.isEmpty() ->
                            "trump:${hokmState.handIndex}:${hokmState.trumpSuit}"
                        isMyTurn && hokmState.phase == HokmPhase.PLAYING ->
                            "turn:${hokmState.handIndex}:${hokmState.turnCounter}"
                        else -> null
                    }
                    val turnRibbonText = when {
                        hokmState.trumpSuit != null && hokmState.completedTricksCount == 0 && hokmState.currentTrick.isEmpty() ->
                            "حکم: ${hokmState.trumpSuit.titleFa} ${hokmState.trumpSuit.symbol}\uFE0E"
                        isMyTurn -> "نوبت شما!"
                        else -> ""
                    }
                    TurnAnnouncementRibbon(
                        text = turnRibbonText,
                        triggerKey = turnRibbonKey,
                        accentColor = SaffronGoldLight,
                        backgroundColor = Color(0xE80A291F),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (isCompactViewport) 6.dp else 12.dp)
                            .zIndex(24f)
                    )
                }

                // ۳. بخش پایینی قفل‌شده: پنل انتخاب خال حکم یا نوار وضعیت زنده + دست مرتب‌شده بازیکن
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 2.dp else 4.dp)
                ) {
                    if (isLocalHakemChoosingTrump) {
                        HokmTrumpSelectionCard(
                            compactViewport = isCompactViewport,
                            onSelectSuit = { suit ->
                                haptics.lightTap()
                                onSelectTrumpSuit(suit)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (liveStatusPillText.isNotBlank()) {
                            val hasLastMove = lastTurnReportFa != null && !isTrumpSelection && !isRemainingPending
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (hasLastMove) Color(0xD90A101E) else Color(0xBA070B14),
                                border = BorderStroke(
                                    if (hasLastMove) 1.dp else 0.8.dp,
                                    if (hasLastMove) SaffronGold.copy(alpha = 0.7f) else Color(0x44D9B25F)
                                ),
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .widthIn(max = 330.dp)
                                    .testTag("hokm_live_status_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (hasLastMove) {
                                        LastMoveBadgeChip(accentColor = SaffronGold)
                                    }
                                    Text(
                                        text = liveStatusPillText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = if (isCompactViewport) 10.sp else 11.sp,
                                            lineHeight = if (isCompactViewport) 13.sp else 15.sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFF3F6FC),
                                        maxLines = 2,
                                        softWrap = true,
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

                    // نوار دست کارت‌های مرتب‌شده بازیکن (LTR با دید کامل شماره گوشه چپ-بالای همه ۱۳ تا ۱۷ برگ)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (isCompactViewport) 8.dp else 12.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (sortedLocalHand.isEmpty()) {
                            Spacer(
                                modifier = Modifier
                                    .height(handCardH * 0.45f)
                                    .testTag("hokm_local_hand_row")
                            )
                        } else {
                            val fanMinStep = if (sortedLocalHand.size <= 7) 18.dp else 10.dp
                            FannedCardsRow(
                                items = sortedLocalHand,
                                cardWidth = handCardW,
                                cardHeight = handCardH,
                                liftHeadroom = if (isCompactViewport) 10.dp else 14.dp,
                                maxStepFraction = if (sortedLocalHand.size <= 5) 1.08f else 0.92f,
                                maxFanAngleDeg = when {
                                    sortedLocalHand.size <= 5 -> 4.0f
                                    sortedLocalHand.size <= 10 -> 2.8f
                                    else -> 1.5f
                                },
                                minStep = fanMinStep,
                                forceLtrFan = true,
                                preserveLtrNaturalZOrder = true,
                                itemKey = { it.slotRef },
                                isSelected = { false },
                                isPlayable = { isMyTurn && it.slotRef in legalCardRefs },
                                modifier = Modifier.testTag("hokm_local_hand_row")
                            ) { _, entry ->
                                val isLegal = entry.slotRef in legalCardRefs
                                val isDimmed = isMyTurn && !isLegal
                                val isTrumpCard = hokmState.trumpSuit != null && entry.card.suit == hokmState.trumpSuit
                                StandardPlayingCardFace(
                                    card = entry.card,
                                    cardWidth = handCardW,
                                    cardHeight = handCardH,
                                    isPlayable = isMyTurn && isLegal,
                                    isDimmed = isDimmed,
                                    specialTagFa = if (isTrumpCard) "حکم" else null,
                                    onClick = if (isMyTurn && isLegal) {
                                        {
                                            haptics.lightTap()
                                            onPlayCard(entry.slotRef)
                                        }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .playableCardLift(
                                            isPlayable = isMyTurn && isLegal,
                                            playableLift = if (isCompactViewport) 4.dp else 7.dp
                                        )
                                        .testTag(
                                            "hokm_hand_card_${entry.slotRef.deckEpoch}_${entry.slotRef.slotIndex}"
                                        )
                                )
                            }
                        }
                    }
                }
            }

            val sweepForPopup = activeTrickAnim as? HokmTrickAnimState.CompletedTrickSweep
            if (sweepForPopup != null) {
                val wonByMe = sweepForPopup.completedTrick.winnerPlayerId == localId ||
                    (hokmState.isTeamMode &&
                        hokmState.teamAssignmentsByPlayer[sweepForPopup.completedTrick.winnerPlayerId] ==
                        hokmState.teamAssignmentsByPlayer[localId])
                FloatingDeltaPopup(
                    text = if (wonByMe) "+۱ دست 🏆" else "دست حریف",
                    trigger = "hokm_trick_${sweepForPopup.id}",
                    positive = wonByMe,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 110.dp)
                        .zIndex(25f)
                )
            }

            TabletopEmoteOverlayLayer(
                localPlayerId = localId,
                seatOrder = hokmState.seatOrder,
                isStripOpen = isEmoteStripOpen,
                onDismissStrip = { isEmoteStripOpen = false },
                peripheralSeatLayout = true,
                topClearance = if (isCompactViewport) 48.dp else 56.dp,
                bottomStripClearance = if (isCompactViewport) 118.dp else 136.dp,
                bottomBubbleClearance = if (isCompactViewport) 124.dp else 142.dp,
                compactViewport = isCompactViewport
            )
        }
    }

    if (showLeaveDialog) {
        HokmLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
private fun HokmTrumpSelectionCard(
    compactViewport: Boolean,
    onSelectSuit: (PlayingSuit) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xE00A101E),
        border = BorderStroke(1.2.dp, SaffronGold.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .testTag("hokm_trump_picker")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compactViewport) 6.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactViewport) 5.dp else 8.dp)
        ) {
            Text(
                text = "👑 شما حاکم هستید — خال حکم را انتخاب کنید",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = SaffronGold,
                maxLines = 1
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        PlayingSuit.SPADES,
                        PlayingSuit.HEARTS,
                        PlayingSuit.DIAMONDS,
                        PlayingSuit.CLUBS
                    ).forEach { suit ->
                        val bg = if (suit.isRed) Color(0xFF9B1C2B) else Color(0xFF1F2737)
                        Button(
                            onClick = { onSelectSuit(suit) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = bg,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (compactViewport) 38.dp else 44.dp)
                                .testTag("hokm_suit_${suit.name}")
                        ) {
                            Text(
                                text = "${suit.symbol}\uFE0E ${suit.titleFa}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HokmTrumpSuitPill(
    suit: PlayingSuit,
    compact: Boolean
) {
    // 3D beveled Trump Suit Medallion
    val suitColor = if (suit.isRed) Color(0xFFFF6B6B) else Color(0xFFF8FAFC)
    val coreBg = if (suit.isRed) Color(0xFF4F131E) else Color(0xFF0E261E)
    Box(
        modifier = Modifier
            .semantics(mergeDescendants = true) {}
            .testTag("hokm_trump_badge")
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFF8C5B12),
            modifier = Modifier.padding(top = 3.dp)
        ) {
            Text(
                text = "حکم: ${suit.symbol}\uFE0E ${suit.titleFa}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 12.sp
                ),
                fontWeight = FontWeight.Black,
                color = Color.Transparent,
                maxLines = 1,
                modifier = Modifier.padding(
                    horizontal = if (compact) 12.dp else 16.dp,
                    vertical = if (compact) 4.dp else 5.dp
                )
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = coreBg,
            border = BorderStroke(
                width = 1.8.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFE599), SaffronGold, Color(0xFFB37412))
                )
            ),
            shadowElevation = 6.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
                    .padding(
                        horizontal = if (compact) 11.dp else 15.dp,
                        vertical = if (compact) 4.dp else 5.dp
                    )
            ) {
                Text(
                    text = suit.symbol + "\uFE0E",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (compact) 12.sp else 14.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = suitColor,
                    maxLines = 1
                )
                Text(
                    text = "حکم: ${suit.symbol}\uFE0E ${suit.titleFa}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 10.sp else 12.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFF4D6),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HokmCornerScorePill(
    title: String,
    matchScore: Int,
    targetPoints: Int,
    tricks: Int,
    isMySide: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isMySide) Color(0xE00B2A22) else Color(0xDE1E1320),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (isMySide) SaffronGoldLight.copy(alpha = 0.82f) else Color(0x66F3C669)
        ),
        shadowElevation = 4.dp,
        modifier = modifier.semantics(mergeDescendants = true) {}
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 9.5.sp else 11.sp),
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF3F6FC),
                maxLines = 1
            )
            Text(
                text = "${PersianDigits.format(matchScore)}/${PersianDigits.format(targetPoints)}",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = if (compact) 12.sp else 14.sp),
                fontWeight = FontWeight.Black,
                color = if (isMySide) SaffronGold else Color.White,
                maxLines = 1
            )
            Text(
                text = "دست: ${PersianDigits.format(tricks)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 9.sp else 10.sp),
                color = Color(0xFFD5DCE8),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HokmTopOpponentSeat(
    pid: PlayerId,
    snapshot: LiveSessionUiSnapshot,
    hokmState: HokmMatchState,
    localId: PlayerId,
    compactViewport: Boolean
) {
    val rawName = snapshot.roomState.participants[pid]?.displayName ?: pid.value.take(6)
    val (shortName, isBot) = shortHokmSeatNameFa(rawName, pid)
    val count = hokmState.handCountsByPlayer[pid] ?: 0
    val isTurn = (hokmState.phase == HokmPhase.PLAYING && hokmState.currentTurnPlayerId == pid) ||
        (hokmState.phase == HokmPhase.TRUMP_SELECTION && hokmState.hakemPlayerId == pid)
    val isHakem = hokmState.hakemPlayerId == pid
    val oppTeam = hokmState.teamAssignmentsByPlayer[pid]
    val isPartner = oppTeam != null && oppTeam == hokmState.teamAssignmentsByPlayer[localId]
    val backStyle = LocalCardBackStyle.current
    val visibleBacks = count.coerceIn(0, 5)

    val topCardW = if (compactViewport) 26.dp else 32.dp
    val topCardH = if (compactViewport) 36.dp else 44.dp

    Column(
        modifier = Modifier.padding(top = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            if (visibleBacks > 0) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-topCardW.value * 0.36f).dp),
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
                color = if (isTurn) Color(0xEB2E230B) else Color(0xC8070B14),
                border = BorderStroke(
                    width = if (isTurn) 1.6.dp else 0.8.dp,
                    color = if (isTurn) SaffronGold else Color(0x55FFFFFF)
                ),
                modifier = Modifier
                    .activeTurnGlow(isTurn = isTurn, glowColor = SaffronGold, cornerRadius = 7.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$shortName، ${PersianDigits.format(count)} برگ" +
                            if (isHakem) "، حاکم" else ""
                    }
                    .testTag("hokm_opponent_chip_${pid.value}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    if (isHakem) {
                        Text(
                            text = "👑",
                            fontSize = if (compactViewport) 9.sp else 11.sp
                        )
                    }
                    if (isBot) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = if (isTurn) SaffronGold else Color(0xFFB8C4D8),
                            modifier = Modifier.size(11.dp)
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
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isPartner) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0x33D9B25F)
                        ) {
                            Text(
                                text = "یار",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = SaffronGold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HokmSideOpponentSeat(
    pid: PlayerId,
    snapshot: LiveSessionUiSnapshot,
    hokmState: HokmMatchState,
    isLeftEdge: Boolean,
    compactViewport: Boolean,
    modifier: Modifier = Modifier
) {
    val rawName = snapshot.roomState.participants[pid]?.displayName ?: pid.value.take(6)
    val (shortName, isBot) = shortHokmSeatNameFa(rawName, pid)
    val count = hokmState.handCountsByPlayer[pid] ?: 0
    val isTurn = (hokmState.phase == HokmPhase.PLAYING && hokmState.currentTurnPlayerId == pid) ||
        (hokmState.phase == HokmPhase.TRUMP_SELECTION && hokmState.hakemPlayerId == pid)
    val isHakem = hokmState.hakemPlayerId == pid
    val backStyle = LocalCardBackStyle.current
    val visibleCount = count.coerceIn(0, 5)

    val cardShortSide = if (compactViewport) 24.dp else 34.dp
    val cardLongSide = if (compactViewport) 36.dp else 50.dp
    val cardEdgeHide = if (compactViewport) 14.dp else 20.dp
    val cardRot = if (isLeftEdge) 90f else -90f
    val containerW = (cardLongSide - cardEdgeHide + 6.dp).coerceAtLeast(24.dp)

    Box(
        modifier = modifier
            .width(containerW)
            .clipToBounds(),
        contentAlignment = if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        if (visibleCount > 0) {
            Column(
                verticalArrangement = Arrangement.spacedBy(if (compactViewport) (-18).dp else (-24).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .wrapContentWidth(
                        align = if (isLeftEdge) Alignment.Start else Alignment.End,
                        unbounded = true
                    )
                    .offset(x = if (isLeftEdge) -cardEdgeHide else cardEdgeHide)
            ) {
                repeat(visibleCount) {
                    Box(modifier = Modifier.rotatedHokmBoundsLayout(cardRot)) {
                        StandardPlayingCardBack(
                            cardWidth = cardShortSide,
                            cardHeight = cardLongSide,
                            backStyle = backStyle
                        )
                    }
                }
            }
        }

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
                        if (isHakem) "، حاکم" else ""
                }
                .testTag("hokm_opponent_chip_${pid.value}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .padding(horizontal = 3.dp, vertical = 6.dp)
                    .rotatedHokmBoundsLayout(if (isLeftEdge) -90f else 90f)
            ) {
                if (isHakem) {
                    Text(text = "👑", fontSize = 9.sp)
                }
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
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HokmTrickCenterArena(
    cards: List<HokmPlayedCard>,
    seatEdgeForPlayer: (PlayerId) -> HokmSeatEdge,
    flyInState: HokmTrickAnimState.CardFlyIn?,
    sweepState: HokmTrickAnimState.CompletedTrickSweep?,
    animProgress: Float,
    cardWidth: Dp,
    cardHeight: Dp,
    compactViewport: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val arenaSize = if (compactViewport) 174.dp else 236.dp

    fun edgeOrigin(edge: HokmSeatEdge, wPx: Float, hPx: Float): Offset = when (edge) {
        HokmSeatEdge.BOTTOM -> Offset(wPx * 0.50f, hPx * 1.15f)
        HokmSeatEdge.TOP -> Offset(wPx * 0.50f, -hPx * 0.25f)
        HokmSeatEdge.RIGHT -> Offset(wPx * 1.20f, hPx * 0.50f)
        HokmSeatEdge.LEFT -> Offset(-wPx * 0.20f, hPx * 0.50f)
    }

    fun slotTarget(edge: HokmSeatEdge, wPx: Float, hPx: Float, cardWPx: Float, cardHPx: Float): Offset {
        val dx = cardWPx * 0.58f
        val dy = cardHPx * 0.44f
        return when (edge) {
            HokmSeatEdge.BOTTOM -> Offset(wPx * 0.50f, hPx * 0.50f + dy)
            HokmSeatEdge.TOP -> Offset(wPx * 0.50f, hPx * 0.50f - dy)
            HokmSeatEdge.RIGHT -> Offset(wPx * 0.50f + dx, hPx * 0.50f)
            HokmSeatEdge.LEFT -> Offset(wPx * 0.50f - dx, hPx * 0.50f)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .size(arenaSize)
                .testTag("hokm_trick_cards_box"),
            contentAlignment = Alignment.TopStart
        ) {
            val wPx = with(density) { maxWidth.toPx() }
            val hPx = with(density) { maxHeight.toPx() }
            val cardWPx = with(density) { cardWidth.toPx() }
            val cardHPx = with(density) { cardHeight.toPx() }
            val halfW = cardWPx * 0.5f
            val halfH = cardHPx * 0.5f

            val occupiedEdges = remember(cards) {
                cards.mapTo(mutableSetOf()) { seatEdgeForPlayer(it.playerId) }
            }
            HokmSeatEdge.entries.forEach { anchorEdge ->
                if (anchorEdge !in occupiedEdges) {
                    val anchorPos = slotTarget(anchorEdge, wPx, hPx, cardWPx, cardHPx)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x14FFFFFF),
                        border = BorderStroke(0.8.dp, SaffronGold.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .size(width = cardWidth, height = cardHeight)
                            .absoluteOffset {
                                IntOffset((anchorPos.x - halfW).roundToInt(), (anchorPos.y - halfH).roundToInt())
                            }
                    ) {}
                }
            }

            val sweepWinner = sweepState?.completedTrick?.winnerPlayerId
            val sweepFlyInEnd = 0.35f
            val sweepStart = 0.35f
            val sweepT = if (sweepState != null && animProgress > sweepStart) {
                val raw = ((animProgress - sweepStart) / (1f - sweepStart)).coerceIn(0f, 1f)
                raw * raw * (3f - 2f * raw)
            } else {
                0f
            }
            val sweepDest = sweepWinner?.let { edgeOrigin(seatEdgeForPlayer(it), wPx, hPx) }

            cards.forEachIndexed { idx, played ->
                val edge = seatEdgeForPlayer(played.playerId)
                val restPos = slotTarget(edge, wPx, hPx, cardWPx, cardHPx)
                val origin = edgeOrigin(edge, wPx, hPx)

                val isLastCardInSweep = sweepState != null && idx == cards.lastIndex
                val isNewestCard = sweepState == null && idx == cards.lastIndex && cards.isNotEmpty()
                val isFlyInCard = flyInState != null &&
                    flyInState.playedCard.slotRef == played.slotRef &&
                    flyInState.playedCard.playerId == played.playerId

                val pos = when {
                    isFlyInCard -> {
                        val eased = 1f - (1f - animProgress) * (1f - animProgress)
                        val arcLift = kotlin.math.sin(eased * kotlin.math.PI).toFloat() * hPx * 0.10f
                        Offset(
                            x = origin.x + (restPos.x - origin.x) * eased,
                            y = origin.y + (restPos.y - origin.y) * eased - arcLift
                        )
                    }
                    sweepState != null && isLastCardInSweep && animProgress < sweepFlyInEnd -> {
                        val t = (animProgress / sweepFlyInEnd).coerceIn(0f, 1f)
                        val eased = 1f - (1f - t) * (1f - t)
                        val arcLift = kotlin.math.sin(eased * kotlin.math.PI).toFloat() * hPx * 0.08f
                        Offset(
                            x = origin.x + (restPos.x - origin.x) * eased,
                            y = origin.y + (restPos.y - origin.y) * eased - arcLift
                        )
                    }
                    sweepState != null && sweepDest != null && animProgress > sweepStart -> {
                        Offset(
                            x = restPos.x + (sweepDest.x - restPos.x) * sweepT,
                            y = restPos.y + (sweepDest.y - restPos.y) * sweepT
                        )
                    }
                    else -> restPos
                }

                // Natural landing tilt (-7°..+7°) deterministically seeded per played card
                val restTiltDeg = ((played.card.suit.ordinal * 5 + played.card.rank.ordinal * 3 + idx * 7) % 15 - 7).toFloat()
                val liveTiltDeg = when {
                    isFlyInCard -> restTiltDeg + (1f - animProgress) * 14f
                    sweepState != null && isLastCardInSweep && animProgress < sweepFlyInEnd ->
                        restTiltDeg + (1f - (animProgress / sweepFlyInEnd).coerceIn(0f, 1f)) * 12f
                    sweepState != null && animProgress > sweepStart -> restTiltDeg * (1f - sweepT)
                    else -> restTiltDeg
                }

                val isWinningHighlight = sweepState != null &&
                    played.playerId == sweepWinner &&
                    animProgress >= sweepFlyInEnd
                val cardAlpha = if (sweepState != null && animProgress > sweepStart) {
                    (1f - sweepT * 0.8f).coerceIn(0.2f, 1f)
                } else {
                    1f
                }

                StandardPlayingCardFace(
                    card = played.card,
                    cardWidth = cardWidth,
                    cardHeight = cardHeight,
                    isSelected = isWinningHighlight || isNewestCard,
                    highlightTint = when {
                        isWinningHighlight -> SaffronGold
                        isNewestCard -> SaffronGold.copy(alpha = 0.72f)
                        else -> null
                    },
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset((pos.x - halfW).roundToInt(), (pos.y - halfH).roundToInt())
                        }
                        .zIndex(idx.toFloat() + if (isWinningHighlight) 10f else 0f)
                        .graphicsLayer {
                            alpha = cardAlpha
                            rotationZ = liveTiltDeg
                            shadowElevation = (if (isFlyInCard || isWinningHighlight) 12f else 5f) * density.density
                        }
                        .testTag("hokm_trick_card_${played.playerId.value}")
                )
            }
        }
    }
}
