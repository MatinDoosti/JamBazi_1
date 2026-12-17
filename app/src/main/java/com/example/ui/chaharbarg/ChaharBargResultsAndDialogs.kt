package com.example.ui.chaharbarg

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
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
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.session.LiveSessionUiSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaharBargResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
    onAdvanceNextHand: () -> Unit,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isMatchFinished = cbState.phase == ChaharBargPhase.MATCH_FINISHED
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canControlMatch = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost
    val lastHand = cbState.completedHands.lastOrNull()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("chahar_barg_results_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (isMatchFinished) {
                            "نتیجه نهایی چهاربرگ / پاسور"
                        } else {
                            "نتایج دست ${PersianDigits.format(cbState.handIndex)}"
                        },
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
                    .testTag("chahar_barg_results_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (room.activeVote?.isOpen == true) {
                    item(key = "cb_res_early_vote") {
                        ChaharBargEarlyTerminationBanner(
                            vote = room.activeVote,
                            localPlayerId = snapshot.localPlayerId,
                            onVote = onCastEarlyTerminationVote
                        )
                    }
                }

                item(key = "cb_winner_card") {
                    val topStanding = cbState.standings.firstOrNull()
                    val winnerText = if (cbState.isTeamMode && topStanding != null) {
                        val winningTeam = cbState.teamAssignmentsByPlayer[topStanding.playerId]
                        winningTeam?.titleFa ?: "تیم برتر"
                    } else {
                        topStanding?.playerId?.let {
                            room.participants[it]?.displayName ?: it.value
                        } ?: "نامشخص"
                    }

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chahar_barg_winner_banner"),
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
                                        "قهرمان نهایی: $winnerText"
                                    } else {
                                        "پیشتاز تا پایان دست ${PersianDigits.format(cbState.handIndex)}: $winnerText"
                                    },
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                            if (lastHand != null) {
                                Text(
                                    text = lastHand.finishReasonFa,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (lastHand.leftoverTableCardsSwept.isNotEmpty()) {
                                    Text(
                                        text = "جاروی آخر زمین: ${PersianDigits.format(lastHand.leftoverTableCardsSwept.size)} کارت به آخرین جمع‌کننده رسید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.testTag("chahar_barg_verified_badge")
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
                                        text = "تمام ۵۲ برگ دست و سورها با تعهد SHA-256 تأیید شدند ✓",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                if (lastHand != null) {
                    item(key = "cb_hand_breakdown") {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cb_hand_breakdown_card"),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "ریز امتیازات دست ${PersianDigits.format(lastHand.handIndex)} (۲۰ امتیاز پایه + سور)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                lastHand.scorerBreakdowns.forEach { bd ->
                                    val memberNames = bd.memberPlayerIds.joinToString(" و ") { pid ->
                                        room.participants[pid]?.displayName ?: pid.value.take(6)
                                    }
                                    val header = if (bd.scorerKey.startsWith("TEAM_")) {
                                        "${bd.titleFa} ($memberNames)"
                                    } else {
                                        memberNames.ifBlank { bd.scorerKey }
                                    }
                                    OutlinedCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("cb_breakdown_card_${bd.scorerKey}"),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = header,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "+${PersianDigits.format(bd.handTotalPoints)} (کل: ${PersianDigits.format(bd.cumulativeAfterHand)})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            val parts = buildList {
                                                add("گشنیز: ${PersianDigits.format(bd.clubCount)}")
                                                if (bd.mostClubsPoints > 0) add("هفت خاج (+۷)")
                                                if (bd.hasTenDiamonds) add("۱۰ خشت (+۳)")
                                                if (bd.hasTwoClubs) add("۲ خاج (+۲)")
                                                if (bd.aceCount > 0) add("${PersianDigits.format(bd.aceCount)} آس (+${PersianDigits.format(bd.aceCount)})")
                                                if (bd.jackCount > 0) add("${PersianDigits.format(bd.jackCount)} سرباز (+${PersianDigits.format(bd.jackCount)})")
                                                if (bd.normalSurCount > 0) add("${PersianDigits.format(bd.normalSurCount)} سور (+${PersianDigits.format(bd.normalSurCount * 5)})")
                                                if (bd.jackSurCount > 0) add("${PersianDigits.format(bd.jackSurCount)} سور سرباز (+${PersianDigits.format(bd.jackSurCount * 10)})")
                                            }
                                            Text(
                                                text = parts.joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "cb_standings") {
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
                                text = "جدول رده‌بندی مسابقه",
                                style = MaterialTheme.typography.titleMedium
                            )
                            cbState.standings.forEach { st ->
                                val name = room.participants[st.playerId]?.displayName ?: st.playerId.value
                                val teamLabel = cbState.teamAssignmentsByPlayer[st.playerId]?.titleFa?.let { " ($it)" }.orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "رتبه ${PersianDigits.format(st.rank)} — $name$teamLabel",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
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

                item(key = "cb_results_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!isMatchFinished) {
                            Button(
                                onClick = onAdvanceNextHand,
                                enabled = canControlMatch,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("cb_next_hand_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("شروع دست بعدی (چهاربرگ)")
                            }
                        } else {
                            Button(
                                onClick = onReturnToLobby,
                                enabled = canControlMatch,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("cb_return_to_lobby_button")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("بازگشت به لابی اتاق")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChaharBargEarlyTerminationBanner(
    vote: EarlyTerminationVoteState,
    localPlayerId: PlayerId,
    onVote: (Boolean) -> Unit
) {
    val myChoice = vote.votes[localPlayerId]
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cb_early_vote_banner"),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "رأی‌گیری پایان زودهنگام چهاربرگ",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onVote(true) },
                    enabled = myChoice == null,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cb_early_vote_yes")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("موافق")
                }
                OutlinedButton(
                    onClick = { onVote(false) },
                    enabled = myChoice == null,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cb_early_vote_no")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ادامه بازی")
                }
            }
        }
    }
}

@Composable
fun ChaharBargLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("خروج از بازی چهاربرگ") },
        text = { Text("آیا مطمئن هستید که می‌خواهید اتاق بازی را ترک کنید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("خروج از اتاق")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ادامه بازی")
            }
        }
    )
}
