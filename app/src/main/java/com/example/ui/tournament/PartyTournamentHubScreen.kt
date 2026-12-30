package com.example.ui.tournament

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.CompletedTournamentSummary
import com.example.domain.model.PartyTournamentArchive
import com.example.domain.model.PartyTournamentEngine
import com.example.domain.model.PartyTournamentState
import com.example.domain.model.TournamentLeg
import com.example.domain.model.TournamentLegStatus
import com.example.domain.model.TournamentStandingRow

/**
 * صفحه مرکزی «جام دورهمی»: نمایش جدول امتیازات زنده، مراحل جام، اجرای مرحله فعلی،
 * ثبت دستی یا خودکار نتیجه، سکوی قهرمانی و تاریخچه جام‌های پیشین.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyTournamentHubScreen(
    archive: PartyTournamentArchive,
    onLaunchLeg: (tournamentId: String, legIndex: Int, gameId: String, playerNames: List<String>) -> Unit,
    onRecordLegResult: (legIndex: Int, winnerIds: List<String>, runnerUpIds: List<String>, summaryNoteFa: String) -> Unit,
    onSkipLeg: (legIndex: Int) -> Unit,
    onAbandonTournament: () -> Unit,
    onStartNewTournament: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    pendingLegReturn: PendingTournamentLegReturn? = null,
    onConsumePendingLegReturn: () -> Unit = {},
    initialModeTab: TournamentModeTab = TournamentModeTab.LOCAL,
    lanAvailableGames: List<com.example.core.gameapi.GameMetadata> = remember { com.example.core.gameapi.DefaultGameRegistry.create().catalogGames() },
    onCreateLanTournamentRoom: (com.example.domain.model.LanTournamentState) -> Unit = {},
    onJoinLanTournamentRoom: () -> Unit = {},
    lanErrorMessageFa: String? = null,
    lanIsBusy: Boolean = false
) {
    BackHandler(onBack = onNavigateBack)

    val surfaceColors = rememberTournamentSurfaceColors()
    var selectedModeTab by remember { mutableStateOf(initialModeTab) }
    val active = archive.activeTournament
    var showAbandonConfirm by remember { mutableStateOf(false) }
    var showManualRecordDialog by remember { mutableStateOf(false) }

    val standings = remember(active) {
        active?.let { PartyTournamentEngine.computeStandings(it) }.orEmpty()
    }
    val completedCount = remember(active) {
        active?.legs?.count { it.status != TournamentLegStatus.PENDING } ?: 0
    }
    val currentPendingLeg = remember(active) {
        active?.takeIf { !it.isFinished }?.let { state ->
            state.legs.getOrNull(state.currentLegIndex)
                ?.takeIf { it.status == TournamentLegStatus.PENDING }
                ?: state.legs.firstOrNull { it.status == TournamentLegStatus.PENDING }
        }
    }

    val autoReturnLeg = remember(active, pendingLegReturn) {
        if (active == null || active.isFinished || pendingLegReturn == null) return@remember null
        if (pendingLegReturn.tournamentId != active.tournamentId) return@remember null
        active.legs.firstOrNull {
            it.legIndex == pendingLegReturn.legIndex && it.status == TournamentLegStatus.PENDING
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("tournament_hub_screen"),
        containerColor = surfaceColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = surfaceColors.background,
                    titleContentColor = surfaceColors.primaryText
                ),
                title = {
                    Column {
                        Text(
                            text = if (selectedModeTab == TournamentModeTab.LAN) {
                                "جام شبکه محلی"
                            } else {
                                active?.titleFa ?: "جام دورهمی"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("tournament_hub_title")
                        )
                        if (selectedModeTab == TournamentModeTab.LAN) {
                            Text(
                                text = "تورنمنت چندبازی روی وای‌فای / هات‌اسپات",
                                style = MaterialTheme.typography.labelSmall,
                                color = surfaceColors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (active != null && !active.isFinished) {
                            Text(
                                text = "مرحله ${PersianDigits.format((completedCount + 1).coerceAtMost(active.legs.size))} از ${PersianDigits.format(active.legs.size)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = surfaceColors.goldAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (active != null && active.isFinished) {
                            Text(
                                text = "پایان‌یافته • ${PersianDigits.format(active.players.size)} بازیکن",
                                style = MaterialTheme.typography.labelSmall,
                                color = surfaceColors.emeraldAccent,
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = "تاریخچه و شروع تورنمنت جدید",
                                style = MaterialTheme.typography.labelSmall,
                                color = surfaceColors.secondaryText,
                                maxLines = 1
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tournament_hub_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = surfaceColors.primaryText
                        )
                    }
                },
                actions = {
                    if (selectedModeTab == TournamentModeTab.LOCAL && active != null && !active.isFinished) {
                        TextButton(
                            onClick = { showAbandonConfirm = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tournament_abandon_button")
                        ) {
                            Text(
                                text = "لغو جام",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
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
                    .widthIn(max = 680.dp)
                    .navigationBarsPadding()
                    .testTag("tournament_hub_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "mode_switcher") {
                    TournamentModeSwitcher(
                        selectedTab = selectedModeTab,
                        onSelectTab = { selectedModeTab = it }
                    )
                }

                if (selectedModeTab == TournamentModeTab.LAN) {
                    item(key = "lan_setup_panel") {
                        LanTournamentSetupContent(
                            availableGames = lanAvailableGames,
                            onCreateLanTournamentRoom = onCreateLanTournamentRoom,
                            onJoinLanTournamentRoom = onJoinLanTournamentRoom,
                            errorMessageFa = lanErrorMessageFa,
                            isBusy = lanIsBusy
                        )
                    }
                } else if (active != null) {
                    if (active.isFinished) {
                        item(key = "podium_section") {
                            ChampionPodiumCard(
                                tournament = active,
                                standings = standings
                            )
                        }
                        item(key = "finished_actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onStartNewTournament,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TournamentPalette.GoldRich,
                                        contentColor = TournamentPalette.ObsidianDeep
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("tournament_new_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "شروع جام جدید",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onNavigateBack,
                                    border = BorderStroke(1.dp, TournamentPalette.ObsidianBorder),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("tournament_home_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Home,
                                        contentDescription = null,
                                        tint = TournamentPalette.OnObsidianPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "بازگشت به خانه",
                                        color = TournamentPalette.OnObsidianPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else if (currentPendingLeg != null) {
                        item(key = "active_leg_panel") {
                            ActiveLegActionPanel(
                                tournament = active,
                                leg = currentPendingLeg,
                                completedCount = completedCount,
                                onLaunchLeg = {
                                    onLaunchLeg(
                                        active.tournamentId,
                                        currentPendingLeg.legIndex,
                                        currentPendingLeg.gameId,
                                        active.players.map { it.name }
                                    )
                                },
                                onManualRecord = { showManualRecordDialog = true },
                                onSkipLeg = { onSkipLeg(currentPendingLeg.legIndex) }
                            )
                        }
                    }

                    item(key = "standings_card") {
                        StandingsCard(
                            title = if (active.isFinished) "جدول نهایی امتیازات" else "جدول امتیازات",
                            standings = standings,
                            scoringPresetLabel = active.scoringPreset.titleFa
                        )
                    }

                    item(key = "legs_timeline") {
                        LegsTimelineCard(
                            tournament = active,
                            currentPendingLegIndex = currentPendingLeg?.legIndex
                        )
                    }
                } else {
                    item(key = "empty_active_card") {
                        EmptyTournamentCard(onStartNewTournament = onStartNewTournament)
                    }
                }

                if (selectedModeTab == TournamentModeTab.LOCAL && archive.completedHistory.isNotEmpty()) {
                    item(key = "history_section") {
                        PastTournamentsSection(history = archive.completedHistory)
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }

    if (showAbandonConfirm && active != null && !active.isFinished) {
        AlertDialog(
            onDismissRequest = { showAbandonConfirm = false },
            modifier = Modifier.testTag("tournament_abandon_dialog"),
            containerColor = TournamentPalette.ObsidianElevated,
            titleContentColor = TournamentPalette.OnObsidianPrimary,
            textContentColor = TournamentPalette.OnObsidianSecondary,
            title = { Text("پایان یا لغو جام فعال؟", fontWeight = FontWeight.Bold) },
            text = {
                Text("با لغو این جام، امتیازهای مراحل ناتمام پاک می‌شوند و می‌توانید یک جام دورهمی جدید شروع کنید.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAbandonConfirm = false
                        onAbandonTournament()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("tournament_abandon_confirm_button")
                ) {
                    Text("لغو جام")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAbandonConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("ادامه جام", color = TournamentPalette.OnObsidianPrimary)
                }
            }
        )
    }

    if (autoReturnLeg != null && active != null && pendingLegReturn != null) {
        TournamentRecordLegDialog(
            tournament = active,
            leg = autoReturnLeg,
            initialWinnerIds = pendingLegReturn.extractedWinnerIds,
            summaryNoteFa = pendingLegReturn.summaryNoteFa,
            onConfirm = { winnerIds, runnerUpIds, noteFa ->
                onRecordLegResult(autoReturnLeg.legIndex, winnerIds, runnerUpIds, noteFa)
                onConsumePendingLegReturn()
            },
            onDismiss = onConsumePendingLegReturn
        )
    } else if (showManualRecordDialog && active != null && currentPendingLeg != null) {
        TournamentRecordLegDialog(
            tournament = active,
            leg = currentPendingLeg,
            onConfirm = { winnerIds, runnerUpIds, noteFa ->
                showManualRecordDialog = false
                onRecordLegResult(currentPendingLeg.legIndex, winnerIds, runnerUpIds, noteFa)
            },
            onDismiss = { showManualRecordDialog = false }
        )
    }
}

@Composable
private fun ActiveLegActionPanel(
    tournament: PartyTournamentState,
    leg: TournamentLeg,
    completedCount: Int,
    onLaunchLeg: () -> Unit,
    onManualRecord: () -> Unit,
    onSkipLeg: () -> Unit
) {
    val gameTitle = remember(leg.gameId) { tournamentGameTitleFa(leg.gameId) }
    val categoryLabel = remember(leg.gameId) { tournamentGameCategoryLabelFa(leg.gameId) }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_active_leg_panel"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = TournamentPalette.ObsidianElevated
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            TournamentPalette.EmeraldSoft,
                            TournamentPalette.ObsidianElevated,
                            TournamentPalette.GoldRich.copy(alpha = 0.16f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = TournamentPalette.GoldRich.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, TournamentPalette.GoldAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "مرحله ${PersianDigits.format(completedCount + 1)} از ${PersianDigits.format(tournament.legs.size)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TournamentPalette.GoldAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = TournamentPalette.ObsidianDeep.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, TournamentPalette.ObsidianBorder)
                ) {
                    Text(
                        text = tournament.scoringPreset.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = TournamentPalette.OnObsidianSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(TournamentPalette.GoldRich.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tournamentGameIcon(leg.gameId),
                        contentDescription = null,
                        tint = TournamentPalette.GoldAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = gameTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TournamentPalette.OnObsidianPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$categoryLabel • ${PersianDigits.format(tournament.players.size)} بازیکن آماده",
                        style = MaterialTheme.typography.labelSmall,
                        color = TournamentPalette.OnObsidianSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = onLaunchLeg,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TournamentPalette.GoldRich,
                    contentColor = TournamentPalette.ObsidianDeep
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("tournament_launch_leg_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "شروع بازی: $gameTitle",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onManualRecord,
                    border = BorderStroke(1.dp, TournamentPalette.EmeraldAccent.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("tournament_manual_record_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.EditNote,
                        contentDescription = null,
                        tint = TournamentPalette.EmeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ثبت دستی نتیجه",
                        style = MaterialTheme.typography.labelMedium,
                        color = TournamentPalette.EmeraldAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onSkipLeg,
                    border = BorderStroke(1.dp, TournamentPalette.ObsidianBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("tournament_skip_leg_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = null,
                        tint = TournamentPalette.OnObsidianSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "رد کردن این مرحله",
                        style = MaterialTheme.typography.labelMedium,
                        color = TournamentPalette.OnObsidianSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChampionPodiumCard(
    tournament: PartyTournamentState,
    standings: List<TournamentStandingRow>
) {
    val firstPlace = standings.filter { it.rank == 1 }
    val secondPlace = standings.filter { it.rank == 2 }
    val thirdPlace = standings.filter { it.rank == 3 }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_podium_section"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = TournamentPalette.ObsidianElevated
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            TournamentPalette.GoldRich.copy(alpha = 0.28f),
                            TournamentPalette.ObsidianElevated,
                            TournamentPalette.EmeraldSoft.copy(alpha = 0.65f)
                        )
                    )
                )
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(TournamentPalette.GoldRich.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = "جام قهرمانی",
                    tint = TournamentPalette.GoldAccent,
                    modifier = Modifier.size(34.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "سکوی قهرمانی جام دورهمی",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TournamentPalette.GoldAccent,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (firstPlace.size > 1) "قهرمانان مشترک ${tournament.titleFa}" else "قهرمان ${tournament.titleFa}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TournamentPalette.OnObsidianSecondary,
                    textAlign = TextAlign.Center
                )
            }

            if (firstPlace.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TournamentPalette.GoldRich.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, TournamentPalette.GoldAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "مقام ۱ • ${PersianDigits.format(firstPlace.first().totalPoints)} امتیاز",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TournamentPalette.GoldAccent
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            firstPlace.forEach { row ->
                                Text(
                                    text = row.playerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TournamentPalette.OnObsidianPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (secondPlace.isNotEmpty() || thirdPlace.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (secondPlace.isNotEmpty()) {
                        PodiumSubTierCard(
                            rankLabel = "مقام ۲",
                            names = secondPlace.joinToString(" و ") { it.playerName },
                            points = secondPlace.first().totalPoints,
                            accent = TournamentPalette.SilverAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (thirdPlace.isNotEmpty()) {
                        PodiumSubTierCard(
                            rankLabel = "مقام ۳",
                            names = thirdPlace.joinToString(" و ") { it.playerName },
                            points = thirdPlace.first().totalPoints,
                            accent = TournamentPalette.BronzeAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumSubTierCard(
    rankLabel: String,
    names: String,
    points: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = TournamentPalette.ObsidianDeep.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = rankLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = names,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = TournamentPalette.OnObsidianPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${PersianDigits.format(points)} امتیاز",
                style = MaterialTheme.typography.labelSmall,
                color = TournamentPalette.OnObsidianSecondary
            )
        }
    }
}

@Composable
private fun StandingsCard(
    title: String,
    standings: List<TournamentStandingRow>,
    scoringPresetLabel: String
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_standings_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = TournamentPalette.ObsidianElevated
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TournamentPalette.GoldAccent
                )
                Text(
                    text = scoringPresetLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TournamentPalette.OnObsidianSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            standings.forEach { row ->
                val rankColor = when (row.rank) {
                    1 -> TournamentPalette.GoldAccent
                    2 -> TournamentPalette.SilverAccent
                    3 -> TournamentPalette.BronzeAccent
                    else -> TournamentPalette.OnObsidianSecondary
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (row.rank == 1) {
                        TournamentPalette.GoldRich.copy(alpha = 0.14f)
                    } else {
                        TournamentPalette.ObsidianDeep
                    },
                    border = BorderStroke(
                        1.dp,
                        if (row.rank == 1) TournamentPalette.GoldAccent.copy(alpha = 0.45f)
                        else TournamentPalette.ObsidianBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_standing_row_${row.playerId}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(rankColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = PersianDigits.format(row.rank),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = rankColor
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.playerName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = TournamentPalette.OnObsidianPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${PersianDigits.format(row.legsWon)} برد از ${PersianDigits.format(row.legsPlayed)} بازی",
                                style = MaterialTheme.typography.labelSmall,
                                color = TournamentPalette.OnObsidianSecondary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = TournamentPalette.EmeraldSoft
                        ) {
                            Text(
                                text = "${PersianDigits.format(row.totalPoints)} امتیاز",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TournamentPalette.EmeraldAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegsTimelineCard(
    tournament: PartyTournamentState,
    currentPendingLegIndex: Int?
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_legs_timeline"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = TournamentPalette.ObsidianElevated
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "مراحل جام",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TournamentPalette.GoldAccent
            )
            tournament.legs.forEach { leg ->
                val isCurrent = currentPendingLegIndex == leg.legIndex
                val (statusLabel, statusColor) = when {
                    leg.status == TournamentLegStatus.COMPLETED -> "انجام‌شده" to TournamentPalette.EmeraldAccent
                    leg.status == TournamentLegStatus.SKIPPED -> "ردشده" to TournamentPalette.OnObsidianSecondary
                    isCurrent -> "مرحله فعلی" to TournamentPalette.GoldAccent
                    else -> "در انتظار" to TournamentPalette.OnObsidianSecondary
                }
                val winnerText = remember(leg, tournament.players) {
                    if (leg.status != TournamentLegStatus.COMPLETED) ""
                    else leg.summaryNoteFa.ifBlank {
                        val names = leg.winnerPlayerIds.mapNotNull { id ->
                            tournament.players.firstOrNull { it.id == id }?.name
                        }
                        if (names.isNotEmpty()) "برنده: ${names.joinToString(" و ")}" else ""
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TournamentPalette.ObsidianDeep,
                    border = BorderStroke(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = if (isCurrent) TournamentPalette.GoldAccent else TournamentPalette.ObsidianBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_timeline_leg_${leg.legIndex}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (leg.status == TournamentLegStatus.COMPLETED) {
                                Icons.Filled.CheckCircle
                            } else {
                                tournamentGameIcon(leg.gameId)
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مرحله ${PersianDigits.format(leg.legIndex + 1)}: ${tournamentGameTitleFa(leg.gameId)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = TournamentPalette.OnObsidianPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (winnerText.isNotEmpty()) {
                                Text(
                                    text = winnerText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TournamentPalette.EmeraldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = statusColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTournamentCard(onStartNewTournament: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = TournamentPalette.ObsidianElevated
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(TournamentPalette.GoldRich.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = TournamentPalette.GoldAccent,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = "هنوز جام فعالی ندارید",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TournamentPalette.OnObsidianPrimary
            )
            Text(
                text = "چند بازی دورهمی را پشت سر هم بچینید، امتیازها را جمع بزنید و قهرمان جمع را معرفی کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = TournamentPalette.OnObsidianSecondary,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onStartNewTournament,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TournamentPalette.GoldRich,
                    contentColor = TournamentPalette.ObsidianDeep
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("tournament_new_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("شروع جام جدید", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PastTournamentsSection(history: List<CompletedTournamentSummary>) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_history_section"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = TournamentPalette.ObsidianElevated
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = TournamentPalette.GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "جام‌های پیشین",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TournamentPalette.GoldAccent
                )
            }
            history.forEach { summary ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TournamentPalette.ObsidianDeep,
                    border = BorderStroke(1.dp, TournamentPalette.ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_history_item_${summary.tournamentId}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(TournamentPalette.GoldRich.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = TournamentPalette.GoldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summary.titleFa,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = TournamentPalette.OnObsidianPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "قهرمان: ${summary.championNames.joinToString(" و ").ifEmpty { "—" }} • ${PersianDigits.format(summary.legCount)} بازی",
                                style = MaterialTheme.typography.labelSmall,
                                color = TournamentPalette.EmeraldAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatTournamentShortDateFa(summary.finishedAtEpochMs)} • ${PersianDigits.format(summary.playerCount)} بازیکن",
                                style = MaterialTheme.typography.labelSmall,
                                color = TournamentPalette.OnObsidianSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = TournamentPalette.GoldRich.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "${PersianDigits.format(summary.topScore)} امت",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TournamentPalette.GoldAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
