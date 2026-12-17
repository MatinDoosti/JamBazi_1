package com.example.ui.khafashi

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiScoringMode
import com.example.governance.RoomGovernanceMode
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.theme.KhafashiCrimsonMistake

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhafashiResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    khState: KhafashiMatchState,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canReturnLobby = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("khafashi_results_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "نتیجه نهایی خفاشی",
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
                    .testTag("khafashi_results_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (room.activeVote?.isOpen == true) {
                    item(key = "kh_res_early_vote") {
                        EarlyTerminationVoteBanner(
                            roomState = room,
                            localPlayerId = snapshot.localPlayerId,
                            nowMonotonicMs = snapshot.currentMonotonicMs,
                            onCastVote = onCastEarlyTerminationVote
                        )
                    }
                }

                item(key = "kh_winner_banner") {
                    val loserId = khState.soleLoserPlayerId
                    val loserName = loserId?.let { khState.participants[it]?.displayName ?: it.value }
                    val winnerNames = khState.standings
                        .filter { it.rank == 1 }
                        .map { st -> khState.participants[st.playerId]?.displayName ?: st.playerId.value }

                    val headlineText = when {
                        khState.config.scoringMode == KhafashiScoringMode.FRIENDLY && loserName != null ->
                            "بازنده این دست: $loserName • بقیه جمع برنده شدند!"
                        khState.config.scoringMode == KhafashiScoringMode.FRIENDLY ->
                            "برد دسته جمعی! همه بازیکنان برنده شدند!"
                        winnerNames.isNotEmpty() ->
                            "قهرمان خفاشی: ${winnerNames.joinToString("، ")}"
                        else -> "پایان مسابقه خفاشی"
                    }

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kh_winner_banner"),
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
                                    text = headlineText,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = khState.finishReason?.titleFa ?: "مسابقه به پایان رسید.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "دورهای کامل‌شده: ${PersianDigits.format(khState.completedRunsCount)} • مأموریت‌های بازشده: ${PersianDigits.format(khState.unlockedMissionsCount)} از ${PersianDigits.format(khState.config.difficulty.missionCount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "kh_scoreboard_header") {
                    Text(
                        text = "جدول خطاها و رتبه‌بندی",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                item(key = "kh_scoreboard_cards") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kh_scoreboard_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        khState.standings.forEach { st ->
                            val name = khState.participants[st.playerId]?.displayName ?: st.playerId.value
                            val mistakes = khState.mistakesByPlayer[st.playerId] ?: 0
                            val isLoser = st.playerId == khState.soleLoserPlayerId
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kh_standing_row_${st.playerId.value}"),
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(
                                    width = if (st.rank == 1 || isLoser) 1.5.dp else 1.dp,
                                    color = when {
                                        isLoser -> KhafashiCrimsonMistake
                                        st.rank == 1 -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isLoser) {
                                                MaterialTheme.colorScheme.errorContainer
                                            } else if (st.rank == 1) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ) {
                                            Text(
                                                text = if (isLoser) "باخت" else PersianDigits.format(st.rank),
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = if (st.playerId == snapshot.localPlayerId) "$name (شما)" else name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${PersianDigits.format(mistakes)} از ${PersianDigits.format(khState.config.mistakeLimit)} خطا",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (mistakes >= khState.config.mistakeLimit) {
                                            KhafashiCrimsonMistake
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "kh_full_rules_archive") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kh_full_rules_archive"),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "مرور تمام قوانین این مسابقه",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "• جابه‌جایی اولیه: ${PersianDigits.format(khState.swapNumberA)} ⇄ ${PersianDigits.format(khState.swapNumberB)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (khState.unlockedMissionRules.isEmpty()) {
                                Text(
                                    text = "هیچ مأموریت جنگولکی در این دست باز نشده است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                khState.unlockedMissionRules.forEach { rule ->
                                    Text(
                                        text = "${PersianDigits.format(rule.unlockOrder)}. عدد ${PersianDigits.format(rule.targetNumber)} → ${rule.mission?.titleFa.orEmpty()}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "kh_return_lobby_btn") {
                    Button(
                        onClick = onReturnToLobby,
                        enabled = canReturnLobby,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("kh_return_to_lobby_button")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (canReturnLobby) {
                                "بازگشت به لابی اتاق"
                            } else {
                                "در انتظار بازگشت میزبان به لابی..."
                            }
                        )
                    }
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
fun KhafashiLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("خروج امن از اتاق") },
        text = { Text("با خروج امن، نوبت یا هماهنگ‌سازی به بازیکن بعدی منتقل می‌شود. ادامه می‌دهید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("خروج امن")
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
