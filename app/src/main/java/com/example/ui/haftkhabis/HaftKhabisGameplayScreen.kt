package com.example.ui.haftkhabis

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.carddeck.PlayingSuitChipBadge
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.session.ErrorMessageCard
import com.example.ui.theme.HaftKhabisFeltBorderDark
import com.example.ui.theme.HaftKhabisFeltBorderLight
import com.example.ui.theme.HaftKhabisFeltSurfaceDark
import com.example.ui.theme.HaftKhabisFeltSurfaceLight
import com.example.ui.theme.HaftKhabisPenaltyRed
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBackIndigo
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardRedSuit
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback

@Composable
fun HaftKhabisDealingPendingScreen(
    hkState: HaftKhabisMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("haft_khabis_dealing_screen"),
        containerColor = MaterialTheme.colorScheme.background,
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
                        text = "بُر زدن و رمزنگاری دسته‌کارت هفت خبیث",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "در حال مهروموم کردن دست ۷ کارتی راند ${PersianDigits.format(hkState.roundIndex)} با کلیدهای HPKE بازیکنان...",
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val isDark = isSystemInDarkTheme()
    val feltSurface = if (isDark) HaftKhabisFeltSurfaceDark else HaftKhabisFeltSurfaceLight
    val feltBorder = if (isDark) HaftKhabisFeltBorderDark else HaftKhabisFeltBorderLight

    var showLeaveDialog by remember { mutableStateOf(false) }
    var pendingJackEntry by remember { mutableStateOf<HaftKhabisLocalCardEntry?>(null) }
    var pendingJackIsDrawn by remember { mutableStateOf(false) }
    var pendingTwoEntry by remember { mutableStateOf<HaftKhabisLocalCardEntry?>(null) }
    var pendingTwoIsDrawn by remember { mutableStateOf(false) }

    BackHandler { showLeaveDialog = true }

    val turnTimerMs = hkState.config.turnTimerMs
    val remainingSec = if (turnTimerMs != null &&
        (hkState.phase == HaftKhabisPhase.PLAYING || hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK)
    ) {
        val elapsed = (snapshot.currentMonotonicMs - hkState.turnStartedAtLogicalMs).coerceAtLeast(0L)
        ((turnTimerMs - elapsed).coerceAtLeast(0L) / 1000L).toInt()
    } else null

    val opponents = remember(hkState.seatOrder, localId) {
        hkState.seatOrder.filter { it != localId }
    }
    val drawnChoice = hkState.drawnPlayableChoice?.takeIf { it.playerId == localId }
    val drawnEntry = remember(drawnChoice, localHand) {
        drawnChoice?.let { ch -> localHand.firstOrNull { it.slotRef == ch.drawnSlotRef } }
    }

    val showCallSingleFab = hkState.phase == HaftKhabisPhase.PLAYING &&
        hkState.config.enforceSingleCardCallout &&
        localHand.size in 1..2 &&
        localId !in hkState.singleCardCalledPlayers

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("haft_khabis_gameplay_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "هفت خبیث • راند ${PersianDigits.format(hkState.roundIndex)}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val limitLabel = if (hkState.config.penaltyLimit == 0) {
                            "تک‌دستی"
                        } else {
                            "سقف ${PersianDigits.format(hkState.config.penaltyLimit)} منفی"
                        }
                        Text(
                            text = "${hkState.config.mode.titleFa} • $limitLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (remainingSec != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (remainingSec <= 5) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("hk_turn_timer_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${PersianDigits.format(remainingSec)}ث",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onProposeEarlyTermination,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hk_propose_early_term_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "پیشنهاد پایان زودهنگام بازی"
                        )
                    }
                    IconButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hk_leave_room_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج امن از اتاق"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (showCallSingleFab) {
                FloatingActionButton(
                    onClick = onCallSingleCard,
                    containerColor = HaftKhabisPenaltyRed,
                    contentColor = PlayingCardIvoryFace,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("hk_call_single_card_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null)
                        Text(
                            text = "تک کارت!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isCompactViewport = maxHeight < 500.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 12.dp, vertical = if (isCompactViewport) 4.dp else 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 6.dp else 8.dp)
            ) {
                if (room.activeVote?.isOpen == true) {
                    HaftKhabisEarlyTerminationBanner(
                        vote = room.activeVote,
                        localPlayerId = localId,
                        onVote = onCastEarlyTerminationVote
                    )
                }

                if (hkState.dealerUnavailable) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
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
                    ErrorMessageCard(message = errorFa, testTag = "hk_error_banner")
                }

                // نوار حریفان
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hk_opponents_strip"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = opponents, key = { it.value }) { oppId ->
                        val oppName = room.participants[oppId]?.displayName ?: oppId.value.take(10)
                        val count = hkState.handCountsByPlayer[oppId] ?: 0
                        val cumPts = hkState.cumulativePenaltyScores[oppId] ?: 0
                        val isTurn = hkState.currentTurnPlayerId == oppId
                        val calledSingle = oppId in hkState.singleCardCalledPlayers
                        val isVulnerable = hkState.singleCardVulnerablePlayerId == oppId &&
                            count == 1 &&
                            !calledSingle &&
                            hkState.config.enforceSingleCardCallout &&
                            !hasPendingDealOp

                        ElevatedCard(
                            modifier = Modifier.testTag("hk_opponent_badge_${oppId.value}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = if (isTurn) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = PlayingCardBackIndigo
                                    ) {
                                        Text(
                                            text = "${PersianDigits.format(count)} برگ",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PlayingCardBackGoldTrim,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = oppName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (hkState.config.isMultiRound) {
                                        Text(
                                            text = "${PersianDigits.format(cumPts)} منفی",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isTurn) {
                                        Text(
                                            text = "نوبت بازی",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (calledSingle) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = HaftKhabisPenaltyRed
                                        ) {
                                            Text(
                                                text = "تک کارت!",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PlayingCardIvoryFace,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (isVulnerable) {
                                    Button(
                                        onClick = { onCatchForgotSingleCard(oppId) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HaftKhabisPenaltyRed,
                                            contentColor = PlayingCardIvoryFace
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("hk_catch_single_${oppId.value}")
                                    ) {
                                        Text(
                                            text = "مچ‌گیری تک‌کارت!",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // میدان مرکزی میز فیروزه‌ای-نمدی
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("hk_center_arena"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.elevatedCardColors(containerColor = feltSurface)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = feltSurface,
                        shape = MaterialTheme.shapes.extraLarge,
                        border = BorderStroke(1.5.dp, feltBorder.copy(alpha = 0.55f))
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useCompactArena = maxHeight < 250.dp ||
                                drawnChoice != null ||
                                hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK
                            val centerCardWidth = if (useCompactArena) 68.dp else 88.dp
                            val centerCardHeight = if (useCompactArena) 98.dp else 126.dp

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(if (useCompactArena) 10.dp else 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (useCompactArena) 6.dp else 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val activeSuit = hkState.activeSuit
                                    if (activeSuit != null) {
                                        PlayingSuitChipBadge(
                                            suit = activeSuit,
                                            modifier = Modifier.testTag("hk_active_suit_badge")
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.testTag("hk_active_suit_badge")
                                        ) {
                                            Text(
                                                text = "انتخاب خال آغازین",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (hkState.pendingDrawCount > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = HaftKhabisPenaltyRed,
                                                modifier = Modifier.testTag("hk_pending_penalty_badge")
                                            ) {
                                                Text(
                                                    text = "+${PersianDigits.format(hkState.pendingDrawCount)} کارت",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PlayingCardIvoryFace,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                            modifier = Modifier.testTag("hk_direction_badge")
                                        ) {
                                            Text(
                                                text = hkState.playDirection.titleFa,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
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
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = SaffronGoldInkFallback,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                val hasUrgentPrompt =
                                    (hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK && isMyTurn) ||
                                        (drawnChoice != null && isMyTurn)

                                if (hkState.lastActionBannerFa.isNotBlank() && !hasUrgentPrompt) {
                                    Text(
                                        text = hkState.lastActionBannerFa,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("hk_action_banner")
                                    )
                                }

                                val renderCenterPiles: @Composable () -> Unit = {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val drawClickable = isMyTurn &&
                                            hkState.phase == HaftKhabisPhase.PLAYING &&
                                            !hasPendingDealOp &&
                                            drawnChoice == null
                                        StandardPlayingCardBack(
                                            cardWidth = centerCardWidth,
                                            cardHeight = centerCardHeight,
                                            remainingCount = hkState.remainingDrawPileCount(),
                                            badgeText = if (hkState.pendingDrawCount > 0) {
                                                "+${PersianDigits.format(hkState.pendingDrawCount)}"
                                            } else {
                                                "کشیدن"
                                            },
                                            onClick = if (drawClickable) {
                                                {
                                                    if (hkState.pendingDrawCount > 0) {
                                                        onAcceptPenalty()
                                                    } else {
                                                        onDrawCard()
                                                    }
                                                }
                                            } else null,
                                            modifier = Modifier.testTag("hk_draw_pile_button")
                                        )

                                        val topCard = hkState.topDiscardCard
                                        if (topCard != null) {
                                            StandardPlayingCardFace(
                                                card = topCard,
                                                specialTagFa = HaftKhabisMatchState.specialCardBadgeFa(topCard, hkState.config),
                                                cardWidth = centerCardWidth,
                                                cardHeight = centerCardHeight,
                                                modifier = Modifier.testTag("hk_top_discard_card")
                                            )
                                        }
                                    }
                                }

                                if (!hasUrgentPrompt) {
                                    renderCenterPiles()
                                }

                                if (hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK) {
                                    if (isMyTurn) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("hk_opening_suit_picker"),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "کارت آغازین سرباز است — خال فعال میز را انتخاب کنید:",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            PlayingSuitGridSelector(
                                                testTagPrefix = "hk_opening_suit",
                                                onSelectSuit = onChooseOpeningSuit
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "در انتظار انتخاب خال آغازین توسط بازیکن اول...",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                } else if (drawnChoice != null && isMyTurn) {
                                    val drawnCard = drawnEntry?.card
                                    val canPlayDrawn = drawnCard != null && hkState.isCardPlayable(drawnCard)
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("hk_drawn_choice_bar")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = if (drawnCard != null) {
                                                    "کارت کشیده‌شده: ${drawnCard.displayTitleFa()}"
                                                } else {
                                                    "در حال رمزگشایی کارت کشیده‌شده..."
                                                },
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        val entry = drawnEntry ?: return@Button
                                                        val isWin = localHand.size <= 1
                                                        when {
                                                            !isWin && entry.card.rank == PlayingRank.JACK -> {
                                                                pendingJackEntry = entry
                                                                pendingJackIsDrawn = true
                                                            }
                                                            !isWin && entry.card.rank == PlayingRank.TWO &&
                                                                hkState.config.enableTwoTargetPenalty &&
                                                                opponents.isNotEmpty() -> {
                                                                pendingTwoEntry = entry
                                                                pendingTwoIsDrawn = true
                                                            }
                                                            else -> onPlayDrawnCard(null, null)
                                                        }
                                                    },
                                                    enabled = canPlayDrawn,
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("hk_play_drawn_button")
                                                ) {
                                                    Text(
                                                        text = "بازی کردن کارت",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = onPassAfterDraw,
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("hk_pass_after_draw_button")
                                                ) {
                                                    Text(
                                                        text = "رد کردن نوبت",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else if (isMyTurn &&
                                    hkState.phase == HaftKhabisPhase.PLAYING &&
                                    hkState.pendingDrawCount > 0 &&
                                    !hasPendingDealOp
                                ) {
                                    Button(
                                        onClick = onAcceptPenalty,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HaftKhabisPenaltyRed,
                                            contentColor = PlayingCardIvoryFace
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("hk_accept_penalty_button")
                                    ) {
                                        Text(
                                            text = "پذیرش جریمه (+${PersianDigits.format(hkState.pendingDrawCount)} کارت)",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    val turnOwnerName = hkState.currentTurnPlayerId?.let { pid ->
                                        if (pid == localId) {
                                            "نوبت شماست!"
                                        } else {
                                            "نوبت ${room.participants[pid]?.displayName ?: pid.value.take(8)}"
                                        }
                                    } ?: ""
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = if (isMyTurn) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            modifier = Modifier.testTag("hk_turn_banner")
                                        ) {
                                            Text(
                                                text = if (hasPendingDealOp) {
                                                    "در حال عملیات رمزنگاری دسته..."
                                                } else {
                                                    turnOwnerName
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isMyTurn) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                        if (localId in hkState.singleCardCalledPlayers) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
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

                                if (hasUrgentPrompt) {
                                    renderCenterPiles()
                                }
                            }
                        }
                    }
                }

                // بادبزن کارت‌های رمزگشایی‌شده HPKE در پایین
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "دست شما (${PersianDigits.format(localHand.size)} کارت)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "محرمانه HPKE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactViewport) 110.dp else 132.dp)
                            .testTag("hk_local_hand_list"),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = if (isCompactViewport) 4.dp else 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        itemsIndexed(
                            items = localHand,
                            key = { _, entry -> "${entry.slotRef.deckEpoch}_${entry.slotRef.slotIndex}" }
                        ) { idx, entry ->
                            val canPlayCard = isMyTurn &&
                                hkState.phase == HaftKhabisPhase.PLAYING &&
                                !hasPendingDealOp &&
                                drawnChoice == null &&
                                hkState.isCardPlayable(entry.card)
                            StandardPlayingCardFace(
                                card = entry.card,
                                isPlayable = canPlayCard,
                                isDimmed = isMyTurn && !canPlayCard && drawnChoice == null,
                                specialTagFa = HaftKhabisMatchState.specialCardBadgeFa(entry.card, hkState.config),
                                cardWidth = if (isCompactViewport) 68.dp else 76.dp,
                                cardHeight = if (isCompactViewport) 98.dp else 112.dp,
                                onClick = {
                                    val isWinningCard = localHand.size <= 1
                                    when {
                                        !isWinningCard && entry.card.rank == PlayingRank.JACK -> {
                                            pendingJackEntry = entry
                                            pendingJackIsDrawn = false
                                        }
                                        !isWinningCard && entry.card.rank == PlayingRank.TWO &&
                                            hkState.config.enableTwoTargetPenalty &&
                                            opponents.isNotEmpty() -> {
                                            pendingTwoEntry = entry
                                            pendingTwoIsDrawn = false
                                        }
                                        else -> onPlayCard(entry.slotRef, null, null)
                                    }
                                },
                                modifier = Modifier.testTag("hk_hand_card_$idx")
                            )
                        }
                    }
                }
            }
        }
    }

    val jackEntry = pendingJackEntry
    if (jackEntry != null) {
        HaftKhabisSuitPickerDialog(
            onSelectSuit = { suit ->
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
