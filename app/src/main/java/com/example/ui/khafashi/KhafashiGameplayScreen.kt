package com.example.ui.khafashi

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiPhase
import com.example.game.khafashi.KhafashiStepExpectation
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.session.ErrorMessageCard
import com.example.ui.theme.KhafashiAmberAccent
import com.example.ui.theme.KhafashiAmberContainerDark
import com.example.ui.theme.KhafashiAmberContainerLight
import com.example.ui.theme.KhafashiCrimsonMistake
import com.example.ui.theme.KhafashiNightBorderDark
import com.example.ui.theme.KhafashiNightBorderLight
import com.example.ui.theme.KhafashiNightSurfaceDark
import com.example.ui.theme.KhafashiNightSurfaceLight

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KhafashiGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    khState: KhafashiMatchState,
    errorFa: String?,
    onStartCountingRound: () -> Unit,
    onCompleteStep: (Int) -> Unit,
    onReportMistake: (PlayerId?) -> Unit,
    onConfirmMistake: () -> Unit,
    onDismissMistake: () -> Unit,
    onAcknowledgeNewRule: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val isMyTurn = khState.phase == KhafashiPhase.COUNTING && khState.currentTurnPlayerId == localId
    val turnPlayerName = khState.currentTurnPlayerId?.let { id ->
        khState.participants[id]?.displayName ?: id.value
    } ?: "—"

    val isDark = isSystemInDarkTheme()
    val arenaSurface = if (isDark) KhafashiNightSurfaceDark else KhafashiNightSurfaceLight
    val arenaBorder = if (isDark) KhafashiNightBorderDark else KhafashiNightBorderLight
    val amberContainer = if (isDark) KhafashiAmberContainerDark else KhafashiAmberContainerLight

    var showMenu by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var expandRefereeRules by remember(khState.phase, khState.turnSequenceNumber) {
        mutableStateOf(false)
    }

    BackHandler { showLeaveDialog = true }

    val remainingMs = khState.remainingTurnTimeMs(snapshot.currentMonotonicMs)
    val remainingSec = remainingMs?.let { ((it + 999L) / 1_000L).toInt() }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("khafashi_gameplay_screen"),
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
                            text = "خفاشی (۱ تا ۲۰)",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "مأموریت ${PersianDigits.format(khState.unlockedMissionsCount)} از ${PersianDigits.format(khState.config.difficulty.missionCount)} • ${khState.config.difficulty.titleFa}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("kh_mission_progress")
                        )
                    }
                },
                actions = {
                    if (remainingSec != null && khState.phase == KhafashiPhase.COUNTING) {
                        val urgent = remainingSec <= 1
                        Surface(
                            shape = CircleShape,
                            color = if (urgent) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                amberContainer
                            },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("kh_turn_timer_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (urgent) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        KhafashiAmberAccent
                                    }
                                )
                                Text(
                                    text = "${PersianDigits.format(remainingSec)} ث",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (urgent) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("kh_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "گزینه‌های مسابقه")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("پیشنهاد پایان زودهنگام بازی") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onProposeEarlyTermination()
                                },
                                modifier = Modifier.testTag("kh_propose_early_termination_item")
                            )
                            DropdownMenuItem(
                                text = { Text("خروج امن از اتاق") },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showLeaveDialog = true
                                }
                            )
                        }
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
                    .testTag("khafashi_gameplay_list"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (room.activeVote?.isOpen == true) {
                    item(key = "kh_early_vote") {
                        EarlyTerminationVoteBanner(
                            roomState = room,
                            localPlayerId = localId,
                            nowMonotonicMs = snapshot.currentMonotonicMs,
                            onCastVote = onCastEarlyTerminationVote
                        )
                    }
                }

                if (!errorFa.isNullOrBlank()) {
                    item(key = "kh_error") {
                        ErrorMessageCard(message = errorFa, testTag = "kh_error_banner")
                    }
                }

                // ردیف بازیکنان با قلب‌های خطا و نوبت فعال
                item(key = "kh_players_strip") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kh_players_strip"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(khState.turnOrder, key = { it.value }) { pid ->
                            val participant = khState.participants[pid] ?: return@items
                            val mistakes = khState.mistakesByPlayer[pid] ?: 0
                            val isTurn = khState.currentTurnPlayerId == pid && khState.phase == KhafashiPhase.COUNTING
                            val isLocal = pid == localId
                            val remainingLives = (khState.config.mistakeLimit - mistakes).coerceAtLeast(0)
                            OutlinedCard(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = if (isTurn) {
                                        amberContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (isTurn) 2.dp else 1.dp,
                                    color = if (isTurn) {
                                        KhafashiAmberAccent
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier.testTag("kh_player_pill_${pid.value}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (isLocal) "${participant.displayName} (شما)" else participant.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        repeat(khState.config.mistakeLimit) { idx ->
                                            val hasLife = idx < remainingLives
                                            Icon(
                                                imageVector = if (hasLife) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = if (hasLife) {
                                                    KhafashiCrimsonMistake
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                }
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${PersianDigits.format(mistakes)}/${PersianDigits.format(khState.config.mistakeLimit)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (khState.phase) {
                    KhafashiPhase.INITIAL_SWAP_PREVIEW -> {
                        item(key = "kh_initial_swap") {
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kh_initial_swap_card"),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.outlinedCardColors(containerColor = arenaSurface),
                                border = BorderStroke(1.5.dp, arenaBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = null,
                                            tint = arenaBorder
                                        )
                                        Text(
                                            text = "جابه‌جایی دائمی اعداد اولیه",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = amberContainer,
                                        border = BorderStroke(1.dp, KhafashiAmberAccent)
                                    ) {
                                        Text(
                                            text = "${PersianDigits.format(khState.swapNumberA)}  ⇄  ${PersianDigits.format(khState.swapNumberB)}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                                        )
                                    }
                                    Text(
                                        text = "به یاد بسپارید: از ابتدا تا پایان بازی، به‌جای عدد ${PersianDigits.format(khState.swapNumberA)} باید بگویید «${PersianDigits.format(khState.swapNumberB)}» و به‌جای ${PersianDigits.format(khState.swapNumberB)} بگویید «${PersianDigits.format(khState.swapNumberA)}»!",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "شروع‌کننده دور اول: $turnPlayerName",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Button(
                                        onClick = onStartCountingRound,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("kh_start_counting_button")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("به خاطر سپردم — شروع شمارش از ۱")
                                    }
                                }
                            }
                        }
                    }

                    KhafashiPhase.NEW_RULE_REVEAL -> {
                        val newestMission = khState.latestVisibleRule
                        item(key = "kh_new_rule_reveal") {
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kh_new_rule_card"),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.outlinedCardColors(containerColor = arenaSurface),
                                border = BorderStroke(1.5.dp, KhafashiAmberAccent)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = KhafashiAmberAccent
                                        )
                                        Text(
                                            text = "آفرین! یک جنگولک تازه باز شد",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (newestMission != null) {
                                        Surface(
                                            shape = MaterialTheme.shapes.large,
                                            color = amberContainer,
                                            border = BorderStroke(1.dp, KhafashiAmberAccent),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "روی عدد ${PersianDigits.format(newestMission.targetNumber)}:",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = KhafashiAmberAccent
                                                )
                                                Text(
                                                    text = newestMission.mission?.titleFa.orEmpty(),
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = newestMission.mission?.instructionFa.orEmpty(),
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }
                                    FaceDownMemoryBadge(
                                        faceDownCount = khState.faceDownRuleCount,
                                        modifier = Modifier.testTag("kh_face_down_badge")
                                    )
                                    Text(
                                        text = "شروع‌کننده دور بعدی: $turnPlayerName",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Button(
                                        onClick = onAcknowledgeNewRule,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("kh_ack_new_rule_button")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("آغاز شمارش جدید (از ۱)")
                                    }
                                }
                            }
                        }
                    }

                    KhafashiPhase.COUNTING -> {
                        item(key = "kh_step_arena") {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val compact = maxWidth < 360.dp
                                OutlinedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("kh_step_arena_card"),
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = CardDefaults.outlinedCardColors(containerColor = arenaSurface),
                                    border = BorderStroke(1.5.dp, arenaBorder)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(if (compact) 12.dp else 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (isMyTurn) {
                                                "نوبت شماست! اجرا کن و بزن:"
                                            } else {
                                                "نوبت $turnPlayerName — حواست باشه!"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isMyTurn) KhafashiAmberAccent else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.testTag("kh_turn_banner")
                                        )

                                        Surface(
                                            shape = MaterialTheme.shapes.extraLarge,
                                            color = if (isMyTurn) amberContainer else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                2.dp,
                                                if (isMyTurn) KhafashiAmberAccent else arenaBorder
                                            ),
                                            modifier = Modifier.testTag("kh_current_step_badge")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(
                                                    horizontal = if (compact) 24.dp else 32.dp,
                                                    vertical = if (compact) 10.dp else 14.dp
                                                ),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "شماره فعلی",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "${PersianDigits.format(khState.currentStep)} از ${PersianDigits.format(KhafashiConstants.MAX_COUNT_STEP)}",
                                                    style = if (compact) {
                                                        MaterialTheme.typography.headlineMedium
                                                    } else {
                                                        MaterialTheme.typography.headlineLarge
                                                    },
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }

                                        val totalTimerMs = khState.config.turnTimerMs
                                        if (totalTimerMs != null && remainingMs != null) {
                                            val fraction = (remainingMs.toFloat() / totalTimerMs.toFloat())
                                                .coerceIn(0f, 1f)
                                            LinearProgressIndicator(
                                                progress = { fraction },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("kh_timer_progress_bar"),
                                                color = if (fraction <= 0.35f) {
                                                    KhafashiCrimsonMistake
                                                } else {
                                                    KhafashiAmberAccent
                                                }
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { onCompleteStep(khState.currentStep) },
                                                enabled = isMyTurn,
                                                modifier = Modifier
                                                    .weight(1.25f)
                                                    .heightIn(min = 52.dp)
                                                    .testTag("kh_step_done_button")
                                            ) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (khState.currentStep == KhafashiConstants.MAX_COUNT_STEP) {
                                                        "ثبت ۲۰!"
                                                    } else {
                                                        "انجام دادم / بعدی"
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Button(
                                                onClick = { onReportMistake(khState.currentTurnPlayerId) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = KhafashiCrimsonMistake,
                                                    contentColor = MaterialTheme.colorScheme.onError
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 52.dp)
                                                    .testTag("kh_report_mistake_button")
                                            ) {
                                                Icon(Icons.Filled.PanTool, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("اشتباه شد!", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // فقط تازه‌ترین قانون/جنگولک آشکار می‌ماند و قوانین قبلی مخفی هستند
                        item(key = "kh_latest_visible_rule") {
                            val latest = khState.latestVisibleRule
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kh_latest_rule_card"),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "آخرین قانون آشکار (قوانین قبلی پنهان‌اند)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (latest != null) {
                                        if (latest.isInitialSwap) {
                                            Text(
                                                text = "جابه‌جایی دائمی: ${PersianDigits.format(khState.swapNumberA)} ⇄ ${PersianDigits.format(khState.swapNumberB)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            Text(
                                                text = "عدد ${PersianDigits.format(latest.targetNumber)} → ${latest.mission?.titleFa.orEmpty()}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (!latest.mission?.instructionFa.isNullOrBlank()) {
                                                Text(
                                                    text = latest.mission?.instructionFa.orEmpty(),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    FaceDownMemoryBadge(
                                        faceDownCount = khState.faceDownRuleCount,
                                        modifier = Modifier.testTag("kh_face_down_badge")
                                    )
                                }
                            }
                        }
                    }

                    KhafashiPhase.MISTAKE_REVIEW -> {
                        val pending = khState.pendingMistake
                        item(key = "kh_mistake_review") {
                            val accusedName = pending?.accusedPlayerId?.let {
                                khState.participants[it]?.displayName ?: it.value
                            } ?: "—"
                            val reporterName = pending?.reporterPlayerId?.let {
                                khState.participants[it]?.displayName ?: it.value
                            }
                            val step = pending?.stepAtMistake ?: khState.currentStep
                            val expected = khState.expectedRuleForStep(step)

                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kh_mistake_review_card"),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
                                ),
                                border = BorderStroke(2.dp, KhafashiCrimsonMistake)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Gavel,
                                            contentDescription = null,
                                            tint = KhafashiCrimsonMistake
                                        )
                                        Text(
                                            text = "داوری خطا در شماره ${PersianDigits.format(step)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "بازیکن: $accusedName • ${pending?.reason?.titleFa.orEmpty()}" +
                                            if (reporterName != null) " (گزارش: $reporterName)" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.testTag("kh_accused_player_text")
                                    )

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("kh_expected_rule_box"),
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "پاسخ دقیق مورد انتظار در شماره ${PersianDigits.format(step)}:",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            val expectedText = when (expected) {
                                                is KhafashiStepExpectation.PlainNumber ->
                                                    "بیان ساده عدد ${PersianDigits.format(expected.stepNumber)}"
                                                is KhafashiStepExpectation.SwappedNumber ->
                                                    "جابه‌جایی اولیه: به‌جای ${PersianDigits.format(expected.stepNumber)} باید گفت «${PersianDigits.format(expected.sayNumber)}»"
                                                is KhafashiStepExpectation.MissionRule ->
                                                    "جنگولک «${expected.mission.titleFa}» — ${expected.mission.instructionFa}"
                                            }
                                            Text(
                                                text = expectedText,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    FilledTonalButton(
                                        onClick = { expandRefereeRules = !expandRefereeRules },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("kh_referee_rules_toggle")
                                    ) {
                                        Text("فهرست همه قوانین فعال (برای داوری)")
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (expandRefereeRules) {
                                                Icons.Filled.ExpandLess
                                            } else {
                                                Icons.Filled.ExpandMore
                                            },
                                            contentDescription = null
                                        )
                                    }

                                    if (expandRefereeRules) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("kh_referee_rules_list"),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "• جابه‌جایی دائمی: ${PersianDigits.format(khState.swapNumberA)} ⇄ ${PersianDigits.format(khState.swapNumberB)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            khState.unlockedMissionRules.forEach { rule ->
                                                Text(
                                                    text = "• عدد ${PersianDigits.format(rule.targetNumber)} → ${rule.mission?.titleFa.orEmpty()}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onConfirmMistake,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = KhafashiCrimsonMistake,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 50.dp)
                                                .testTag("kh_confirm_mistake_button")
                                        ) {
                                            Text("تأیید اشتباه (+۱ خطا)")
                                        }
                                        OutlinedButton(
                                            onClick = onDismissMistake,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 50.dp)
                                                .testTag("kh_dismiss_mistake_button")
                                        ) {
                                            Text("درست بود! ادامه")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    KhafashiPhase.MATCH_FINISHED -> Unit
                }

                item(key = "kh_bottom_pad") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showLeaveDialog) {
        KhafashiLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
private fun FaceDownMemoryBadge(
    faceDownCount: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.VisibilityOff,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (faceDownCount > 0) {
                    "${PersianDigits.format(faceDownCount)} قانون قبلی پنهان (رو به پایین) شده‌اند — با حافظه به یاد بیار!"
                } else {
                    "هنوز قانون پنهانی وجود ندارد — با پیشرفت دورها قوانین قبلی پنهان می‌شوند."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
