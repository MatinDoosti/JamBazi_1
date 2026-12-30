package com.example.ui.codenames

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesMode
import com.example.game.codenames.CodenamesTeamRole
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalSessionChatAction

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CodenamesTeamSetupScreen(
    snapshot: LiveSessionUiSnapshot,
    cnState: CodenamesMatchState,
    errorFa: String?,
    onAssignRole: (PlayerId, CodenamesTeamRole) -> Unit,
    onAutoAssignTeams: () -> Unit,
    onLockTeamsAndDeal: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val activePlayers = remember(cnState.participants) {
        cnState.participants.values
            .filter { it.isActive }
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
    }
    val localRole = cnState.roleAssignments[snapshot.localPlayerId]
    val canStartDeal = cnState.canLockTeamsToStart()
    val palette = codenamesCardPalette()

    CodenamesTableShell(
        mood = if (cnState.config.mode == CodenamesMode.DUET_COOP) {
            CodenamesTableMood.DUET_TURN
        } else {
            CodenamesTableMood.BLUE_TURN
        },
        modifier = modifier
    ) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("codenames_team_setup_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
                ),
                title = {
                    Column {
                        Text(
                            text = "چیدمان تیم‌های کدنیمز",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = cnState.config.mode.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    LocalSessionChatAction.current?.invoke()
                    IconButton(
                        onClick = onProposeEarlyTermination,
                        modifier = Modifier.testTag("cn_early_term_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "پیشنهاد پایان زودهنگام"
                        )
                    }
                    IconButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier.testTag("cn_leave_button")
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
                    .testTag("codenames_team_setup_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                snapshot.roomState.activeVote?.takeIf { it.isOpen }?.let { vote ->
                    item(key = "early_vote") {
                        CodenamesEarlyTerminationBanner(
                            vote = vote,
                            localPlayerId = snapshot.localPlayerId,
                            onVote = onCastEarlyTerminationVote
                        )
                    }
                }

                if (!errorFa.isNullOrBlank()) {
                    item(key = "err_banner") {
                        ErrorMessageCard(message = errorFa, testTag = "cn_setup_error_banner")
                    }
                }

                item(key = "header_actions") {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.2.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.55f)),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = CodenamesTablePalette.WalnutCard.copy(alpha = 0.92f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Group,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (cnState.config.mode == CodenamesMode.CLASSIC_TEAMS) {
                                        "هر تیم نیازمند حداقل ۱ سرگروه و ۱ بازیکن حدس‌زن است (${PersianDigits.format(activePlayers.size)} بازیکن فعال)."
                                    } else {
                                        "هر بازیکن طرف الف یا ب را برای همکاری دوئت انتخاب کند."
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            FilledTonalButton(
                                onClick = onAutoAssignTeams,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("codenames_auto_assign_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("چیدمان خودکار تیم‌ها")
                            }
                        }
                    }
                }

                if (cnState.config.mode == CodenamesMode.CLASSIC_TEAMS) {
                    item(key = "classic_teams_cards") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            TeamRoleSelectionCard(
                                title = "تیم قرمز",
                                accentColor = palette.redAccent,
                                containerColor = palette.redTint,
                                crestRes = R.drawable.ic_cn_agent_red,
                                roles = listOf(
                                    CodenamesTeamRole.RED_SPYMASTER,
                                    CodenamesTeamRole.RED_OPERATIVE
                                ),
                                localRole = localRole,
                                cnState = cnState,
                                onJoinRole = { role -> onAssignRole(snapshot.localPlayerId, role) }
                            )
                            TeamRoleSelectionCard(
                                title = "تیم آبی",
                                accentColor = palette.blueAccent,
                                containerColor = palette.blueTint,
                                crestRes = R.drawable.ic_cn_agent_blue,
                                roles = listOf(
                                    CodenamesTeamRole.BLUE_SPYMASTER,
                                    CodenamesTeamRole.BLUE_OPERATIVE
                                ),
                                localRole = localRole,
                                cnState = cnState,
                                onJoinRole = { role -> onAssignRole(snapshot.localPlayerId, role) }
                            )
                        }
                    }
                } else {
                    item(key = "duet_sides_card") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            TeamRoleSelectionCard(
                                title = "طرف الف (نقشه اول)",
                                accentColor = palette.greenAccent,
                                containerColor = palette.greenTint,
                                roles = listOf(CodenamesTeamRole.SIDE_A),
                                localRole = localRole,
                                cnState = cnState,
                                onJoinRole = { role -> onAssignRole(snapshot.localPlayerId, role) }
                            )
                            TeamRoleSelectionCard(
                                title = "طرف ب (نقشه دوم)",
                                accentColor = palette.blueAccent,
                                containerColor = palette.blueTint,
                                roles = listOf(CodenamesTeamRole.SIDE_B),
                                localRole = localRole,
                                cnState = cnState,
                                onJoinRole = { role -> onAssignRole(snapshot.localPlayerId, role) }
                            )
                        }
                    }
                }

                val unassigned = activePlayers.filter { it.playerId !in cnState.roleAssignments }
                if (unassigned.isNotEmpty()) {
                    item(key = "unassigned") {
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "بازیکنان در انتظار انتخاب تیم:",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    unassigned.forEach { p ->
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = p.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "start_deal_btn") {
                    Button(
                        onClick = onLockTeamsAndDeal,
                        enabled = canStartDeal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("codenames_lock_teams_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تأیید تیم‌ها و چیدن کارت‌ها")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showLeaveDialog) {
        CodenamesLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamRoleSelectionCard(
    title: String,
    accentColor: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
    roles: List<CodenamesTeamRole>,
    localRole: CodenamesTeamRole?,
    cnState: CodenamesMatchState,
    onJoinRole: (CodenamesTeamRole) -> Unit,
    crestRes: Int? = null,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f)),
        colors = CardDefaults.outlinedCardColors(
            containerColor = containerColor.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (crestRes != null) {
                    Image(
                        painter = painterResource(id = crestRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor
                )
            }
            roles.forEach { role ->
                val members = cnState.playersWithRole(role)
                    .mapNotNull { cnState.participants[it]?.displayName }
                val isSelected = localRole == role
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = role.titleFa,
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (isSelected) {
                            FilledTonalButton(
                                onClick = { onJoinRole(role) },
                                enabled = false,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cn_join_role_${role.wireCode}")
                            ) {
                                Text("نقش شما ✓")
                            }
                        } else {
                            Button(
                                onClick = { onJoinRole(role) },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cn_join_role_${role.wireCode}")
                            ) {
                                Text("انتخاب نقش")
                            }
                        }
                    }
                    if (members.isEmpty()) {
                        Text(
                            text = "هنوز کسی انتخاب نکرده است",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            members.forEach { name ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
