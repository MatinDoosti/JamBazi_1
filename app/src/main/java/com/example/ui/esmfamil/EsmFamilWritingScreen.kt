package com.example.ui.esmfamil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.session.LiveSessionUiSnapshot

/**
 * صفحه نوشتن پاسخ‌ها (`WRITING`) و حالت قفل هم‌زمان و جمع‌آوری (`LOCKED_COLLECTING`) بازی «اسم فامیل».
 * تمام پاسخ‌ها تا لحظه استاپ/قفل به‌طور محلی در `LocalPrivateDraftController` نگهداری می‌شوند.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EsmFamilWritingScreen(
    snapshot: LiveSessionUiSnapshot,
    esmState: EsmFamilMatchState,
    onDraftChanged: (category: String, value: String) -> Unit,
    onPressStop: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val round = esmState.currentRound ?: return
    val isLockedCollecting = esmState.phase == EsmFamilRoundPhase.LOCKED_COLLECTING
    val hasLocalPressedStop = snapshot.localPlayerId in round.stopVotes ||
        snapshot.localPlayerId in round.flushedPlayers
    val inputsEnabled = !isLockedCollecting && !hasLocalPressedStop
    val draftEntries = snapshot.localDraftSnapshot?.entries.orEmpty()
    var showMenu by remember { mutableStateOf(false) }

    val remainingTimerSec: Int? = esmState.config.roundTimeLimitMs?.let { limitMs ->
        val elapsed = (snapshot.currentMonotonicMs - round.startedAtLogicalMs).coerceAtLeast(0L)
        ((limitMs - elapsed).coerceAtLeast(0L) / 1_000L).toInt()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("esm_famil_writing_screen"),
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
                            text = "راند ${PersianDigits.format(round.roundIndex)} از ${PersianDigits.format(esmState.config.totalRounds)}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.testTag("writing_round_indicator")
                        )
                        Text(
                            text = "اسم فامیل • پیش‌نویس خصوصی محلی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (remainingTimerSec != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("round_timer_chip")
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
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "${PersianDigits.format(remainingTimerSec)} ثانیه",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("in_game_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "گزینه‌های مسابقه")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("درخواست پایان زودهنگام بازی") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onProposeEarlyTermination()
                                },
                                modifier = Modifier.testTag("early_termination_menu_button")
                            )
                            DropdownMenuItem(
                                text = { Text("خروج امن از اتاق") },
                                onClick = {
                                    showMenu = false
                                    onRequestLeaveRoom()
                                },
                                modifier = Modifier.testTag("in_game_leave_menu_button")
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onPressStop,
                        enabled = inputsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .heightIn(min = 56.dp)
                            .testTag("press_stop_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = if (isLockedCollecting) Icons.Filled.Lock else Icons.Filled.PanTool,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        val btnLabel = when {
                            isLockedCollecting -> "قفل شد! در حال جمع‌آوری پاسخ‌ها..."
                            hasLocalPressedStop -> "استپ شما ثبت شد — منتظر سایر بازیکنان"
                            else -> "استپ!"
                        }
                        Text(
                            text = btnLabel,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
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
                    .testTag("writing_category_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // بنر رأی‌گیری پایان زودهنگام یا کول‌داون در صورت فعال بودن
                item(key = "early_term_banner") {
                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = snapshot.localPlayerId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote
                    )
                }

                // کارت بزرگ حرف هدف فارسی و پیشرفت استپ
                item(key = "letter_header") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(76.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = round.letter,
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 38.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("target_letter_badge")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "حرف این راند: «${round.letter}»",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "استپ: ${PersianDigits.format(round.stopVotes.size)} از ${PersianDigits.format(round.effectiveStopThreshold)} نفر",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("stop_progress_chip")
                                    )
                                }
                            }
                        }
                    }
                }

                // بنر قفل هم‌زمان در مرحله LOCKED_COLLECTING
                if (isLockedCollecting) {
                    item(key = "locked_banner") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("locked_collecting_banner"),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "قفل شد! در حال جمع‌آوری پاسخ‌ها...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "پاسخ ثبت‌شده: ${PersianDigits.format(round.flushedPlayers.size)} از ${PersianDigits.format(esmState.activePlayerIds.size)} بازیکن",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // فیلدهای ورودی هر ستون (کاملاً RTL)
                itemsIndexed(
                    items = esmState.config.categories,
                    key = { index, category -> "$index-$category" }
                ) { index, category ->
                    val currentValue = draftEntries[category].orEmpty()
                    OutlinedTextField(
                        value = currentValue,
                        onValueChange = { onDraftChanged(category, it) },
                        enabled = inputsEnabled,
                        singleLine = true,
                        label = { Text("${PersianDigits.format(index + 1)}. $category") },
                        placeholder = { Text("واژه‌ای با حرف «${round.letter}»...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draft_input_$index")
                    )
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
