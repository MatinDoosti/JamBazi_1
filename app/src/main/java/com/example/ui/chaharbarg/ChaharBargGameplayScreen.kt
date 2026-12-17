package com.example.ui.chaharbarg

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.game.chaharbarg.ChaharBargCaptureRules
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargTeamId
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.session.ErrorMessageCard
import com.example.ui.theme.ChaharBargCaptureTeal
import com.example.ui.theme.ChaharBargFeltBorderDark
import com.example.ui.theme.ChaharBargFeltBorderLight
import com.example.ui.theme.ChaharBargFeltSurfaceDark
import com.example.ui.theme.ChaharBargFeltSurfaceLight
import com.example.ui.theme.ChaharBargSurEmerald
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardRedSuit
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback

@Composable
fun ChaharBargDealingPendingScreen(
    cbState: ChaharBargMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("chahar_barg_dealing_screen"),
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
                        text = "بُر زدن و رمزنگاری دسته‌کارت چهاربرگ",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "در حال پخش ۴ کارت زمین (بدون سرباز) و ۴ کارت موج ۱ دست ${PersianDigits.format(cbState.handIndex)} با HPKE...",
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

    val isDark = isSystemInDarkTheme()
    val feltSurface = if (isDark) ChaharBargFeltSurfaceDark else ChaharBargFeltSurfaceLight
    val feltBorder = if (isDark) ChaharBargFeltBorderDark else ChaharBargFeltBorderLight

    var showLeaveDialog by remember { mutableStateOf(false) }
    var selectedHandSlotRef by remember { mutableStateOf<DeckSlotRef?>(null) }
    var selectedTableSlotRefs by remember { mutableStateOf<List<DeckSlotRef>>(emptyList()) }

    BackHandler { showLeaveDialog = true }

    // همگام‌سازی کارت انتخاب‌شده با دست فعلی و پاک‌سازی در تغییر فاز/موج/نوبت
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
    val remainingSec = if (turnTimerMs != null && (cbState.phase == ChaharBargPhase.PLAYING || isRoubazPhase)) {
        val started = if (isRoubazPhase) cbState.phaseStartedAtLogicalMs else cbState.turnStartedAtLogicalMs
        val elapsed = (snapshot.currentMonotonicMs - started).coerceAtLeast(0L)
        ((turnTimerMs - elapsed).coerceAtLeast(0L) / 1000L).toInt()
    } else null

    val opponents = remember(cbState.seatOrder, localId) {
        cbState.seatOrder.filter { it != localId }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("chahar_barg_gameplay_screen"),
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
                            text = "چهاربرگ • دست ${PersianDigits.format(cbState.handIndex)}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val targetLabel = if (cbState.config.targetWinScore == 0) {
                            "تک‌دستی"
                        } else {
                            "هدف ${PersianDigits.format(cbState.config.targetWinScore)}"
                        }
                        Text(
                            text = "${cbState.config.mode.titleFa} • $targetLabel",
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
                                .semantics(mergeDescendants = true) {}
                                .testTag("cb_turn_timer_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${PersianDigits.format(remainingSec)}ث",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                    if (room.activeVote == null) {
                        IconButton(
                            onClick = onProposeEarlyTermination,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("cb_early_termination_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = "پیشنهاد پایان زودهنگام بازی"
                            )
                        }
                    }
                    IconButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("cb_leave_room_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج از اتاق",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isCompactViewport = maxHeight < 500.dp
            val tableCardW = if (isCompactViewport) 54.dp else 64.dp
            val tableCardH = if (isCompactViewport) 78.dp else 94.dp
            val handCardW = if (isCompactViewport) 58.dp else 72.dp
            val handCardH = if (isCompactViewport) 84.dp else 106.dp
            val sectionGap = if (isCompactViewport) 6.dp else 10.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(sectionGap)
            ) {
                if (room.activeVote?.isOpen == true) {
                    ChaharBargEarlyTerminationBanner(
                        vote = room.activeVote,
                        localPlayerId = localId,
                        onVote = onCastEarlyTerminationVote
                    )
                }

                if (cbState.dealerUnavailable) {
                    ErrorMessageCard(
                        message = "پخش‌کننده کارت‌ها از اتاق خارج شده است؛ در حال بستن ایمن بازی...",
                        testTag = "cb_dealer_unavailable_banner"
                    )
                } else if (!errorFa.isNullOrBlank()) {
                    ErrorMessageCard(
                        message = errorFa,
                        testTag = "cb_error_banner"
                    )
                }

                // ردیف امتیاز تیم‌ها / بازیکنان + شمارنده موج و دسته‌کارت باقیمانده
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .semantics(mergeDescendants = true) {}
                            .testTag("cb_wave_badge")
                    ) {
                        Text(
                            text = "موج ${PersianDigits.format(cbState.currentWaveIndex)}/${PersianDigits.format(cbState.totalWavesInHand)} • باقیمانده ${PersianDigits.format(cbState.remainingDeckCardsCount())}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    if (cbState.isTeamMode) {
                        val myTeam = cbState.teamAssignmentsByPlayer[localId]
                        ChaharBargTeamId.entries.forEach { teamId ->
                            val isMyTeam = teamId == myTeam
                            val totalScore = cbState.cumulativeScoresByScorer[teamId.wireCode] ?: 0
                            val capturedCnt = cbState.capturedCardsByScorer[teamId.wireCode]?.size ?: 0
                            val surCnt = (cbState.normalSurCountsByScorer[teamId.wireCode] ?: 0) +
                                (cbState.jackSurCountsByScorer[teamId.wireCode] ?: 0)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isMyTeam) {
                                    ChaharBargCaptureTeal.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = if (isMyTeam) BorderStroke(1.5.dp, ChaharBargCaptureTeal) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("cb_team_score_card_${teamId.wireCode}")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = if (isMyTeam) "${teamId.titleFa} (شما)" else teamId.titleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "کل: ${PersianDigits.format(totalScore)} • برگ: ${PersianDigits.format(capturedCnt)} • سور: ${PersianDigits.format(surCnt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        val myKey = cbState.scorerKeyFor(localId)
                        val myCum = cbState.cumulativeScoresByScorer[myKey] ?: 0
                        val myCap = cbState.capturedCardsByScorer[myKey]?.size ?: 0
                        val mySurs = (cbState.normalSurCountsByScorer[myKey] ?: 0) +
                            (cbState.jackSurCountsByScorer[myKey] ?: 0)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ChaharBargCaptureTeal.copy(alpha = 0.14f),
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {}
                                .testTag("cb_my_score_badge")
                        ) {
                            Text(
                                text = "امتیاز شما: ${PersianDigits.format(myCum)} • برگ: ${PersianDigits.format(myCap)} • سور: ${PersianDigits.format(mySurs)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // نوار حریفان + کارت روباز موج در حالت OPEN_FACE
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(opponents, key = { it.value }) { pid ->
                        val pName = room.participants[pid]?.displayName ?: pid.value.take(6)
                        val count = cbState.handCountsByPlayer[pid] ?: 0
                        val isTurn = cbState.phase == ChaharBargPhase.PLAYING && cbState.currentTurnPlayerId == pid
                        val roubaz = cbState.roubazExposedCardsByPlayer[pid]
                        val oppTeam = cbState.teamAssignmentsByPlayer[pid]
                        val teamTag = if (oppTeam != null) {
                            if (oppTeam == cbState.teamAssignmentsByPlayer[localId]) "یار" else "حریف"
                        } else null

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isTurn) {
                                SaffronGold.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isTurn) 2.dp else 1.dp,
                                color = if (isTurn) SaffronGold else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {}
                                .testTag("cb_opponent_chip_${pid.value}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Column {
                                    Text(
                                        text = if (teamTag != null) "$pName ($teamTag)" else pName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (isTurn) "در حال بازی • ${PersianDigits.format(count)} برگ" else "${PersianDigits.format(count)} برگ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                if (roubaz != null) {
                                    val suitColor = if (roubaz.card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = PlayingCardIvoryFace,
                                        border = BorderStroke(1.dp, PlayingCardBackGoldTrim),
                                        modifier = Modifier.testTag("cb_roubaz_badge_${pid.value}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Visibility,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = suitColor
                                            )
                                            Text(
                                                text = roubaz.card.shortBadge(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = suitColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // زمین سبز بازی با کارت‌های باز زمین و اعلان سور
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cb_table_arena"),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = feltSurface,
                    border = BorderStroke(2.dp, feltBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (isCompactViewport) 10.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val surEvent = cbState.lastSurEvent
                        if (surEvent != null && surEvent.turnCounter == cbState.turnCounter) {
                            val surName = room.participants[surEvent.playerId]?.displayName ?: "بازیکن"
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (surEvent.isJackSur) SaffronGold else ChaharBargSurEmerald,
                                modifier = Modifier
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("cb_sur_celebration_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = if (surEvent.isJackSur) SaffronGoldInkFallback else PlayingCardIvoryFace
                                    )
                                    Text(
                                        text = if (surEvent.isJackSur) {
                                            "سور سرباز! +۱۰ امتیاز برای $surName"
                                        } else {
                                            "سور! +۵ امتیاز برای $surName"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Black,
                                        color = if (surEvent.isJackSur) SaffronGoldInkFallback else PlayingCardIvoryFace,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (isRoubazPhase) {
                            val exposedCount = cbState.roubazExposedCardsByPlayer.size
                            val totalNeeded = cbState.activePlayerIds.size
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (!hasExposedRoubazThisWave) {
                                    SaffronGold.copy(alpha = 0.24f)
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cb_roubaz_prompt_banner")
                            ) {
                                Text(
                                    text = if (!hasExposedRoubazThisWave) {
                                        "حالت چهاربرگ روباز: از دست خود ۱ کارت انتخاب کنید تا برای همه رو شود (${PersianDigits.format(exposedCount)} از ${PersianDigits.format(totalNeeded)})."
                                    } else {
                                        "کارت روباز شما ثبت شد؛ در انتظار سایر بازیکنان (${PersianDigits.format(exposedCount)} از ${PersianDigits.format(totalNeeded)})..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (cbState.tableCards.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                modifier = Modifier.testTag("cb_empty_table_badge")
                            ) {
                                Text(
                                    text = "زمین خالی است — کارت بعدی بدون جمع روی زمین قرار می‌گیرد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                )
                            }
                        } else {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cb_table_cards_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                cbState.tableCards.forEach { slotCard ->
                                    val isChosen = slotCard.slotRef in selectedTableSlotRefs
                                    val isCandidate = slotCard.slotRef in validTableCandidates
                                    val isJackLock = selectedHandEntry?.card?.rank == PlayingRank.JACK

                                    StandardPlayingCardFace(
                                        card = slotCard.card,
                                        cardWidth = tableCardW,
                                        cardHeight = tableCardH,
                                        isSelected = isChosen,
                                        isPlayable = isCandidate && !isChosen,
                                        isDimmed = selectedHandEntry != null && isMyTurn && !isCandidate,
                                        onClick = if (isMyTurn && selectedHandEntry != null && isCandidate && !isJackLock) {
                                            {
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
                                        } else null,
                                        modifier = Modifier.testTag(
                                            "cb_table_card_${slotCard.slotRef.deckEpoch}_${slotCard.slotRef.slotIndex}"
                                        )
                                    )
                                }
                            }
                        }

                        if (cbState.lastActionBannerFa.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = cbState.lastActionBannerFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // نوار اقدام هوشمند زیر میز
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cb_action_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val turnPlayerName = cbState.currentTurnPlayerId?.let {
                            room.participants[it]?.displayName ?: it.value.take(6)
                        }
                        when {
                            isWavePending -> {
                                Text(
                                    text = "در حال پخش محرمانه موج بعدی (۴ کارت HPKE برای هر بازیکن)...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("cb_wave_dealing_notice")
                                )
                            }
                            isRoubazPhase -> {
                                val chosen = selectedHandEntry
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            hasExposedRoubazThisWave -> "منتظر انتخاب کارت روباز سایر بازیکنان..."
                                            chosen != null -> "کارت انتخاب‌شده: ${chosen.card.displayTitleFa()}"
                                            else -> "یک کارت از دست خود انتخاب کنید"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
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
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("cb_confirm_roubaz_button")
                                    ) {
                                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("رو کردن کارت", maxLines = 1)
                                    }
                                }
                            }
                            isMyTurn -> {
                                val chosen = selectedHandEntry
                                if (chosen == null) {
                                    Text(
                                        text = "نوبت شماست! یک کارت از دست خود را لمس کنید تا ترکیب‌های مجاز زمین نمایش داده شوند.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    val canCapture = selectedTableSlotRefs.isNotEmpty() &&
                                        cbState.isCaptureSubsetValid(chosen.card, selectedTableSlotRefs)
                                    val canDrop = cbState.canDropCard(chosen.card)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val refs = selectedTableSlotRefs
                                                selectedHandSlotRef = null
                                                selectedTableSlotRefs = emptyList()
                                                onPlayCard(chosen.slotRef, refs)
                                            },
                                            enabled = canCapture,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ChaharBargCaptureTeal
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("cb_capture_confirm_button")
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (chosen.card.rank == PlayingRank.JACK) {
                                                    "جارو با سرباز"
                                                } else {
                                                    "جمع (${PersianDigits.format(selectedTableSlotRefs.size)})"
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                selectedHandSlotRef = null
                                                selectedTableSlotRefs = emptyList()
                                                onPlayCard(chosen.slotRef, emptyList())
                                            },
                                            enabled = canDrop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("cb_drop_card_button")
                                        ) {
                                            Text("انداختن روی زمین", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    text = "نوبت بازیکن «${turnPlayerName ?: "دیگر"}» است...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // دست محرمانه بازیکن (بازگشایی فقط در RAM با HPKE)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "دست شما (${PersianDigits.format(localHand.size)} برگ)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.semantics(mergeDescendants = true) {}
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(12.dp))
                                Text("محرمانه HPKE", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (localHand.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "کارت‌های این موج تمام شدند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cb_local_hand_row")
                        ) {
                            items(localHand, key = { "${it.slotRef.deckEpoch}_${it.slotRef.slotIndex}" }) { entry ->
                                val isSelected = selectedHandSlotRef == entry.slotRef
                                val hasAnyCapture = isMyTurn && cbState.legalCaptureOptionsFor(entry.card).isNotEmpty()
                                val canTapCard = (isMyTurn || (isRoubazPhase && !hasExposedRoubazThisWave))

                                StandardPlayingCardFace(
                                    card = entry.card,
                                    cardWidth = handCardW,
                                    cardHeight = handCardH,
                                    isSelected = isSelected,
                                    isPlayable = hasAnyCapture,
                                    specialTagFa = if (hasAnyCapture) "جمع!" else null,
                                    onClick = if (canTapCard) {
                                        {
                                            if (selectedHandSlotRef == entry.slotRef) {
                                                selectedHandSlotRef = null
                                                selectedTableSlotRefs = emptyList()
                                            } else {
                                                selectedHandSlotRef = entry.slotRef
                                                selectedTableSlotRefs = if (isMyTurn) {
                                                    val opts = cbState.legalCaptureOptionsFor(entry.card)
                                                    if (opts.size == 1) opts.first() else emptyList()
                                                } else {
                                                    emptyList()
                                                }
                                            }
                                        }
                                    } else null,
                                    modifier = Modifier.testTag(
                                        "cb_hand_card_${entry.slotRef.deckEpoch}_${entry.slotRef.slotIndex}"
                                    )
                                )
                            }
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
