package com.example.ui.uno

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.carddeck.DeckSlotRef
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoPhase
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.session.ErrorMessageCard
import com.example.ui.theme.UnoCardOnColor
import com.example.ui.theme.UnoObsidianCard
import com.example.ui.theme.UnoPenaltyCrimson
import com.example.ui.theme.UnoRedVivid
import com.example.ui.theme.UnoYellowInk
import com.example.ui.theme.UnoYellowVivid

@Composable
fun UnoDealingPendingScreen(
    unoState: UnoMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("uno_dealing_pending_screen"),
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
                        text = "بُر زدن و رمزنگاری دسته‌کارت اونو",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "در حال مهروموم کردن دست ۷ کارتی راند ${PersianDigits.format(unoState.roundIndex)} با کلیدهای HPKE بازیکنان...",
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
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val localHand = snapshot.localUnoHand
    val isMyTurn = unoState.currentTurnPlayerId == localId
    val hasPendingDealOp = unoState.pendingDrawRequest != null || unoState.pendingHandTransfer != null

    var showLeaveDialog by remember { mutableStateOf(false) }
    var pendingWildCardEntry by remember { mutableStateOf<UnoLocalCardEntry?>(null) }
    var pendingWildIsDrawn by remember { mutableStateOf(false) }
    var pendingSevenSwapEntry by remember { mutableStateOf<UnoLocalCardEntry?>(null) }
    var pendingSevenSwapIsDrawn by remember { mutableStateOf(false) }
    var dismissedChallengeSeq by remember { mutableStateOf<Int?>(null) }

    BackHandler { showLeaveDialog = true }

    val activeColorStyle = unoColorStyle(unoState.activeColor)
    val animatedRingColor by animateColorAsState(
        targetValue = activeColorStyle.fill,
        label = "unoActiveColorRing"
    )

    val turnTimerMs = unoState.config.turnTimerMs
    val remainingSec = if (turnTimerMs != null &&
        (unoState.phase == UnoPhase.PLAYING || unoState.phase == UnoPhase.OPENING_WILD_COLOR)
    ) {
        val elapsed = (snapshot.currentMonotonicMs - unoState.turnStartedAtLogicalMs).coerceAtLeast(0L)
        ((turnTimerMs - elapsed).coerceAtLeast(0L) / 1000L).toInt()
    } else null

    val opponents = remember(unoState.seatOrder, localId) {
        unoState.seatOrder.filter { it != localId }
    }

    val drawnChoice = unoState.drawnPlayableChoice?.takeIf { it.playerId == localId }
    val drawnEntry = remember(drawnChoice, localHand) {
        drawnChoice?.let { ch -> localHand.firstOrNull { it.slotRef == ch.drawnSlotRef } }
    }
    val showCallUnoFab = unoState.phase == UnoPhase.PLAYING &&
        unoState.config.enforceUnoCallout &&
        localHand.size in 1..2 &&
        localId !in unoState.unoCalledPlayers

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("uno_gameplay_screen"),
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
                            text = "اونو • راند ${PersianDigits.format(unoState.roundIndex)}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val scoreLabel = if (unoState.config.targetWinScore == 0) {
                            "تک‌دستی"
                        } else {
                            "هدف ${PersianDigits.format(unoState.config.targetWinScore)} امتیاز"
                        }
                        Text(
                            text = "${unoState.config.mode.titleFa} • $scoreLabel",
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
                                .testTag("uno_turn_timer_chip")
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
                            .testTag("uno_propose_early_term_button")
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
                            .testTag("uno_leave_room_button")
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
            if (showCallUnoFab) {
                FloatingActionButton(
                    onClick = onCallUno,
                    containerColor = UnoRedVivid,
                    contentColor = UnoYellowVivid,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("uno_call_uno_button")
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                    ErrorMessageCard(message = errorFa, testTag = "uno_error_banner")
                }

                // ۱. نوار حریفان در بالا
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uno_opponents_strip"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = opponents, key = { it.value }) { oppId ->
                        val oppName = room.participants[oppId]?.displayName ?: oppId.value.take(10)
                        val count = unoState.handCountsByPlayer[oppId] ?: 0
                        val isTurn = unoState.currentTurnPlayerId == oppId
                        val calledUno = oppId in unoState.unoCalledPlayers
                        val isVulnerable = unoState.unoVulnerablePlayerId == oppId &&
                            count == 1 &&
                            !calledUno &&
                            unoState.config.enforceUnoCallout &&
                            !hasPendingDealOp

                        ElevatedCard(
                            modifier = Modifier.testTag("uno_opponent_badge_${oppId.value}"),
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
                                        color = UnoObsidianCard
                                    ) {
                                        Text(
                                            text = "${PersianDigits.format(count)} کارت",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = UnoYellowVivid,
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
                                    if (isTurn) {
                                        Text(
                                            text = "نوبت بازی",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (calledUno) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = UnoRedVivid
                                        ) {
                                            Text(
                                                text = "تک کارت!",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = UnoCardOnColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (isVulnerable) {
                                    Button(
                                        onClick = { onCatchForgotUno(oppId) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = UnoPenaltyCrimson,
                                            contentColor = UnoCardOnColor
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("uno_catch_button_${oppId.value}")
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

                // ۲. میدان مرکزی میز: رنگ فعال، جهت، دسته کشیدن و کارت رویی
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("uno_center_arena"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = activeColorStyle.softTint
                    )
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useCompactArena = maxHeight < 260.dp ||
                            drawnChoice != null ||
                            unoState.phase == UnoPhase.OPENING_WILD_COLOR
                        val centerCardWidth = if (useCompactArena) 68.dp else 94.dp
                        val centerCardHeight = if (useCompactArena) 96.dp else 132.dp

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(if (useCompactArena) 10.dp else 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (useCompactArena) 6.dp else 10.dp)
                        ) {
                            // نوار رنگ فعال + جهت + اعلان آخرین رویداد
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = animatedRingColor,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.testTag("uno_active_color_badge")
                                ) {
                                    Text(
                                        text = "رنگ فعال: ${unoState.activeColor?.titleFa ?: "انتخاب نشده"}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = activeColorStyle.onFill,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    modifier = Modifier.testTag("uno_direction_badge")
                                ) {
                                    Text(
                                        text = unoState.playDirection.titleFa,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (!unoState.lastActionBannerFa.isNullOrBlank()) {
                                Text(
                                    text = unoState.lastActionBannerFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("uno_action_banner")
                                )
                            }

                            val hasUrgentPrompt = (unoState.phase == UnoPhase.OPENING_WILD_COLOR && isMyTurn) ||
                                (drawnChoice != null && isMyTurn)

                            val renderCenterPiles: @Composable () -> Unit = {
                                // کارت‌های وسط: دسته کشیدن و کارت دورریز
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val drawPileClickable = isMyTurn &&
                                        unoState.phase == UnoPhase.PLAYING &&
                                        !hasPendingDealOp &&
                                        drawnChoice == null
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
                                        modifier = Modifier.testTag("uno_draw_pile_button")
                                    )

                                    val topCard = unoState.topDiscardCard
                                    if (topCard != null) {
                                        MattelUnoCardFace(
                                            card = topCard,
                                            isPlayable = false,
                                            cardWidth = centerCardWidth,
                                            cardHeight = centerCardHeight,
                                            modifier = Modifier.testTag("uno_discard_pile_card")
                                        )
                                    }
                                }
                            }

                            if (!hasUrgentPrompt) {
                                renderCenterPiles()
                            }

                            // نوار انتخاب رنگ شروع (اگر کارت اول Wild باشد)
                            if (unoState.phase == UnoPhase.OPENING_WILD_COLOR) {
                                if (isMyTurn) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("uno_opening_color_picker"),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "کارت اول تغییر رنگ است — رنگ شروع میز را انتخاب کنید:",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        UnoColorGridSelector(
                                            testTagPrefix = "uno_opening_color",
                                            onSelectColor = onChooseOpeningWildColor
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "در انتظار انتخاب رنگ شروع توسط بازیکن اول...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            } else if (drawnChoice != null && isMyTurn) {
                                // نوار تصمیم پس از کشیدن ۱ کارت
                                val drawnCard = drawnEntry?.card
                                val canPlayDrawn = drawnCard != null &&
                                    unoState.isPlayableCard(drawnCard, forDrawnOnlyCheck = true)
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("uno_drawn_choice_bar")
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
                                                    if (entry.card.value.isWild) {
                                                        pendingWildCardEntry = entry
                                                        pendingWildIsDrawn = true
                                                    } else if (entry.card.value == UnoCardValue.SEVEN &&
                                                        unoState.config.effectiveSevenZeroRule &&
                                                        opponents.isNotEmpty()
                                                    ) {
                                                        pendingSevenSwapEntry = entry
                                                        pendingSevenSwapIsDrawn = true
                                                    } else {
                                                        onPlayDrawnCard(null, null)
                                                    }
                                                },
                                                enabled = canPlayDrawn,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("uno_play_drawn_button")
                                            ) {
                                                Text("بازی کردن کارت")
                                            }
                                            OutlinedButton(
                                                onClick = onPassAfterDraw,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("uno_pass_after_draw_button")
                                            ) {
                                                Text("رد کردن نوبت")
                                            }
                                        }
                                    }
                                }
                            } else if (isMyTurn &&
                                unoState.phase == UnoPhase.PLAYING &&
                                (unoState.pendingDrawCount > 0 || unoState.pendingSkipPassActive) &&
                                !hasPendingDealOp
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
                                        .heightIn(min = 48.dp)
                                        .testTag("uno_accept_penalty_button")
                                ) {
                                    Text(penaltyText, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                val turnOwnerName = unoState.currentTurnPlayerId?.let { pid ->
                                    if (pid == localId) "نوبت شماست!" else "نوبت ${room.participants[pid]?.displayName ?: pid.value.take(8)}"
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
                                        modifier = Modifier.testTag("uno_turn_banner")
                                    ) {
                                        Text(
                                            text = if (hasPendingDealOp) "در حال عملیات رمزنگاری دسته..." else turnOwnerName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isMyTurn) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                    if (localId in unoState.unoCalledPlayers) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = UnoYellowVivid
                                        ) {
                                            Text(
                                                text = "تک کارت اعلام شد ✓",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = UnoYellowInk,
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

                // ۳. بادبزن کارت‌های رمزگشایی‌شده HPKE در پایین (فقط در RAM دستگاه خودی)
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
                            .height(132.dp)
                            .testTag("uno_local_hand_list"),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        itemsIndexed(
                            items = localHand,
                            key = { _, entry -> "${entry.slotRef.deckEpoch}_${entry.slotRef.slotIndex}" }
                        ) { idx, entry ->
                            val canPlayCard = isMyTurn &&
                                unoState.phase == UnoPhase.PLAYING &&
                                !hasPendingDealOp &&
                                drawnChoice == null &&
                                unoState.isPlayableCard(entry.card)
                            MattelUnoCardFace(
                                card = entry.card,
                                isPlayable = canPlayCard,
                                isDimmed = isMyTurn && !canPlayCard && drawnChoice == null,
                                cardWidth = 76.dp,
                                cardHeight = 112.dp,
                                onClick = {
                                    if (entry.card.value.isWild) {
                                        pendingWildCardEntry = entry
                                        pendingWildIsDrawn = false
                                    } else if (entry.card.value == UnoCardValue.SEVEN &&
                                        unoState.config.effectiveSevenZeroRule &&
                                        opponents.isNotEmpty()
                                    ) {
                                        pendingSevenSwapEntry = entry
                                        pendingSevenSwapIsDrawn = false
                                    } else {
                                        onPlayCard(entry.slotRef, null, null)
                                    }
                                },
                                modifier = Modifier
                                    .testTag("uno_hand_card_$idx")
                            )
                        }
                    }
                }
            }
        }
    }

    // دیالوگ انتخاب رنگ برای کارت‌های Wild / +4 وحشی
    val wildEntry = pendingWildCardEntry
    if (wildEntry != null) {
        UnoWildColorPickerDialog(
            title = "انتخاب رنگ ${wildEntry.card.value.titleFa}",
            subtitle = "رنگ بعدی میز پس از انداختن این کارت را مشخص کنید:",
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

    // دیالوگ انتخاب هدف تعویض دست با کارت ۷
    val swapEntry = pendingSevenSwapEntry
    if (swapEntry != null) {
        val candidates = opponents.mapNotNull { room.participants[it] }
        UnoSevenSwapTargetDialog(
            candidates = candidates,
            handCountsByPlayer = unoState.handCountsByPlayer,
            onSelectTarget = { targetId ->
                val isDrawn = pendingSevenSwapIsDrawn
                pendingSevenSwapEntry = null
                pendingSevenSwapIsDrawn = false
                if (isDrawn) {
                    onPlayDrawnCard(null, targetId)
                } else {
                    onPlayCard(swapEntry.slotRef, null, targetId)
                }
            },
            onDismiss = {
                pendingSevenSwapEntry = null
                pendingSevenSwapIsDrawn = false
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
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isMatchFinished = unoState.phase == UnoPhase.MATCH_FINISHED
    val isHumanHost = room.mode == com.example.governance.RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canControlMatch = room.mode != com.example.governance.RoomGovernanceMode.PLAYER_HOST || isHumanHost
    val lastRound = unoState.completedRounds.lastOrNull()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("uno_results_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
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

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("uno_winner_banner"),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isMatchFinished) {
                                        "قهرمان مسابقه: $winnerName"
                                    } else {
                                        "برنده راند ${PersianDigits.format(unoState.roundIndex)}: $winnerName"
                                    },
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                            if (lastRound != null) {
                                Text(
                                    text = "${lastRound.finishReasonFa} • +${PersianDigits.format(lastRound.pointsAwarded)} امتیاز از کارت‌های باقی‌مانده",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.testTag("uno_reveal_verified_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VerifiedUser,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "دست‌های باقی‌مانده با تعهد رمزنگاری SHA-256 تأیید و افشا شدند ✓",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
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
                                val name = room.participants[st.playerId]?.displayName ?: st.playerId.value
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
