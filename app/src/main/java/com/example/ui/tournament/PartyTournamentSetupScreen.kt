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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.PartyTournamentEngine
import com.example.domain.model.PartyTournamentState
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.TournamentScoringPreset
import java.util.UUID

/**
 * صفحه ساخت «جام دورهمی» جدید (انتخاب عنوان، بازیکنان، تعداد مراحل،
 * الگوی امتیازدهی و چیدمان هوشمند بازی‌های سازگار با تعداد نفرات).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PartyTournamentSetupScreen(
    savedRosters: List<SavedPartyRoster>,
    hasCompletedHistory: Boolean,
    onCreateTournament: (PartyTournamentState) -> Unit,
    onOpenHistory: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialPlayerNames: List<String> = emptyList(),
    initialLineupSeed: Long? = null,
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

    var title by remember { mutableStateOf(PartyTournamentState.DEFAULT_TITLE_FA) }
    val playerNames = remember {
        mutableStateListOf<String>().apply {
            val seedNames = initialPlayerNames
                .map { it.trim().take(PartyTournamentEngine.MAX_PLAYER_NAME_LENGTH) }
                .filter { it.isNotEmpty() }
                .take(PartyTournamentEngine.MAX_PLAYERS)
            if (seedNames.size >= PartyTournamentEngine.MIN_PLAYERS) {
                addAll(seedNames)
            } else {
                for (i in 1..4) {
                    add("بازیکن ${PersianDigits.format(i)}")
                }
            }
        }
    }
    var legCount by remember { mutableIntStateOf(3) }
    var scoringPreset by remember { mutableStateOf(TournamentScoringPreset.CLASSIC_PODIUM) }
    val lineup = remember {
        mutableStateListOf<String>().apply {
            addAll(
                PartyTournamentEngine.generateRecommendedLineup(
                    playerCount = playerNames.size.coerceIn(
                        PartyTournamentEngine.MIN_PLAYERS,
                        PartyTournamentEngine.MAX_PLAYERS
                    ),
                    legCount = legCount,
                    seed = initialLineupSeed
                )
            )
        }
    }
    var editingLegIndex by remember { mutableStateOf<Int?>(null) }
    var lineupNoticeFa by remember { mutableStateOf<String?>(null) }
    var validationErrorFa by remember { mutableStateOf<String?>(null) }

    fun reconcileLineupForPlayerCount(targetCount: Int, targetLegCount: Int = legCount) {
        val eligible = PartyTournamentEngine.eligiblePassAndPlayGameIds(targetCount)
        val eligibleSet = eligible.toSet()
        val replacedNames = mutableListOf<String>()
        val updated = mutableListOf<String>()

        for (i in 0 until targetLegCount) {
            val existing = lineup.getOrNull(i)
            if (existing != null && existing in eligibleSet) {
                updated += existing
            } else {
                if (existing != null) {
                    replacedNames += tournamentGameTitleFa(existing)
                }
                val prev = updated.lastOrNull()
                val next = eligible.firstOrNull { it != prev && it !in updated }
                    ?: eligible.firstOrNull { it != prev }
                    ?: eligible.first()
                updated += next
            }
        }
        lineup.clear()
        lineup.addAll(updated)
        lineupNoticeFa = if (replacedNames.isNotEmpty()) {
            val unique = replacedNames.distinct().joinToString("، ")
            "$unique برای ${PersianDigits.format(targetCount)} نفر مجاز نیست و خودکار جایگزین شد."
        } else {
            null
        }
    }

    val eligibleGames = remember(playerNames.size) {
        PartyTournamentEngine.eligiblePassAndPlayGameIds(playerNames.size)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("tournament_setup_screen"),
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
                            text = "ساخت جام دورهمی",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (selectedModeTab == TournamentModeTab.LAN) {
                                "تورنمنت چندبازی روی شبکه محلی"
                            } else {
                                "تورنمنت چندبازی آفلاین روی یک گوشی"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaceColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tournament_setup_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = surfaceColors.primaryText
                        )
                    }
                },
                actions = {
                    if (hasCompletedHistory && selectedModeTab == TournamentModeTab.LOCAL) {
                        TextButton(
                            onClick = onOpenHistory,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tournament_setup_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = surfaceColors.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "پیشین",
                                color = surfaceColors.goldAccent,
                                maxLines = 1
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (selectedModeTab == TournamentModeTab.LOCAL) {
            Surface(
                color = TournamentPalette.ObsidianElevated,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, TournamentPalette.ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (validationErrorFa != null) {
                        Text(
                            text = validationErrorFa.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("tournament_setup_error")
                        )
                    }
                    Button(
                        onClick = {
                            val trimmedPlayers = playerNames.map { it.trim() }.filter { it.isNotEmpty() }
                            if (trimmedPlayers.size < PartyTournamentEngine.MIN_PLAYERS) {
                                validationErrorFa = "حداقل ۲ نام بازیکن معتبر وارد کنید."
                                return@Button
                            }
                            runCatching {
                                val effectiveGames = if (lineup.size == legCount) {
                                    lineup.toList()
                                } else {
                                    PartyTournamentEngine.generateRecommendedLineup(
                                        playerCount = trimmedPlayers.size,
                                        legCount = legCount,
                                        seed = initialLineupSeed
                                    )
                                }
                                val eligibleNow = PartyTournamentEngine.eligiblePassAndPlayGameIds(trimmedPlayers.size).toSet()
                                val safeGames = effectiveGames.map { gameId ->
                                    if (gameId in eligibleNow) gameId else eligibleNow.first()
                                }
                                PartyTournamentEngine.createTournament(
                                    titleFa = title,
                                    playerNames = trimmedPlayers,
                                    gameIds = safeGames,
                                    scoringPreset = scoringPreset,
                                    nowEpochMs = System.currentTimeMillis(),
                                    tournamentId = "tour_${UUID.randomUUID().toString().take(8)}"
                                )
                            }.onSuccess { created ->
                                validationErrorFa = null
                                onCreateTournament(created)
                            }.onFailure { err ->
                                validationErrorFa = err.message ?: "خطا در ساخت جام دورهمی"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TournamentPalette.GoldRich,
                            contentColor = TournamentPalette.ObsidianDeep
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("tournament_start_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "شروع جام دورهمی",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
                    .widthIn(max = 640.dp)
                    .let { if (selectedModeTab == TournamentModeTab.LAN) it.navigationBarsPadding() else it }
                    .testTag("tournament_setup_list"),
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
                            isBusy = lanIsBusy,
                            initialLineupSeed = initialLineupSeed
                        )
                    }
                } else {
                item(key = "title_card") {
                    SetupSectionCard(title = "عنوان جام") {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { if (it.length <= PartyTournamentEngine.MAX_TITLE_LENGTH) title = it },
                            singleLine = true,
                            placeholder = { Text(PartyTournamentState.DEFAULT_TITLE_FA) },
                            colors = tournamentTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tournament_title_input")
                        )
                    }
                }

                item(key = "roster_card") {
                    SetupSectionCard(
                        title = "بازیکنان (${PersianDigits.format(playerNames.size)} نفر)",
                        subtitle = "بین ۲ تا ۱۰ بازیکن"
                    ) {
                        if (savedRosters.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "بارگذاری سریع جمع ذخیره‌شده:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TournamentPalette.OnObsidianSecondary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    savedRosters.forEach { roster ->
                                        Surface(
                                            onClick = {
                                                val loaded = roster.playerNames
                                                    .map { it.trim().take(PartyTournamentEngine.MAX_PLAYER_NAME_LENGTH) }
                                                    .filter { it.isNotEmpty() }
                                                    .take(PartyTournamentEngine.MAX_PLAYERS)
                                                if (loaded.size >= PartyTournamentEngine.MIN_PLAYERS) {
                                                    playerNames.clear()
                                                    playerNames.addAll(loaded)
                                                    reconcileLineupForPlayerCount(playerNames.size)
                                                    validationErrorFa = null
                                                }
                                            },
                                            shape = CircleShape,
                                            color = TournamentPalette.EmeraldSoft,
                                            border = BorderStroke(
                                                1.dp,
                                                TournamentPalette.EmeraldAccent.copy(alpha = 0.45f)
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("tournament_saved_roster_${roster.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Groups,
                                                    contentDescription = null,
                                                    tint = TournamentPalette.EmeraldAccent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "${roster.name} (${PersianDigits.format(roster.playerNames.size)})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TournamentPalette.OnObsidianPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        playerNames.forEachIndexed { index, value ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = value,
                                    onValueChange = { updated ->
                                        if (updated.length <= PartyTournamentEngine.MAX_PLAYER_NAME_LENGTH) {
                                            playerNames[index] = updated
                                            validationErrorFa = null
                                        }
                                    },
                                    singleLine = true,
                                    label = { Text("بازیکن ${PersianDigits.format(index + 1)}") },
                                    colors = tournamentTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tournament_player_input_$index")
                                )
                                if (playerNames.size > PartyTournamentEngine.MIN_PLAYERS) {
                                    IconButton(
                                        onClick = {
                                            playerNames.removeAt(index)
                                            reconcileLineupForPlayerCount(playerNames.size)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("tournament_remove_player_$index")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "حذف بازیکن",
                                            tint = TournamentPalette.OnObsidianSecondary
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (playerNames.size < PartyTournamentEngine.MAX_PLAYERS) {
                                    playerNames.add("بازیکن ${PersianDigits.format(playerNames.size + 1)}")
                                    reconcileLineupForPlayerCount(playerNames.size)
                                }
                            },
                            enabled = playerNames.size < PartyTournamentEngine.MAX_PLAYERS,
                            border = BorderStroke(1.dp, TournamentPalette.GoldAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("tournament_add_player_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = TournamentPalette.GoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "افزودن بازیکن",
                                color = TournamentPalette.GoldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                item(key = "format_card") {
                    SetupSectionCard(title = "قالب و امتیازدهی") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "تعداد مراحل جام:",
                                style = MaterialTheme.typography.labelMedium,
                                color = TournamentPalette.OnObsidianSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (PartyTournamentEngine.MIN_LEGS..PartyTournamentEngine.MAX_LEGS).forEach { count ->
                                    val selected = count == legCount
                                    Surface(
                                        onClick = {
                                            legCount = count
                                            reconcileLineupForPlayerCount(playerNames.size, targetLegCount = count)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            TournamentPalette.GoldRich.copy(alpha = 0.25f)
                                        } else {
                                            TournamentPalette.ObsidianDeep
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) TournamentPalette.GoldAccent else TournamentPalette.ObsidianBorder
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .testTag("tournament_leg_count_$count")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${PersianDigits.format(count)} بازی",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) TournamentPalette.GoldAccent else TournamentPalette.OnObsidianPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "روش امتیازدهی:",
                                style = MaterialTheme.typography.labelMedium,
                                color = TournamentPalette.OnObsidianSecondary
                            )
                            TournamentScoringPreset.entries.forEach { preset ->
                                val selected = preset == scoringPreset
                                Surface(
                                    onClick = { scoringPreset = preset },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        TournamentPalette.EmeraldSoft
                                    } else {
                                        TournamentPalette.ObsidianDeep
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) TournamentPalette.EmeraldAccent else TournamentPalette.ObsidianBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("tournament_preset_${preset.wireCode}")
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
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) TournamentPalette.EmeraldAccent
                                                    else TournamentPalette.ObsidianBorder
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = TournamentPalette.ObsidianDeep,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = preset.titleFa,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = TournamentPalette.OnObsidianPrimary
                                            )
                                            Text(
                                                text = preset.descriptionFa,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TournamentPalette.OnObsidianSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "lineup_card") {
                    SetupSectionCard(
                        title = "چیدمان مراحل جام",
                        subtitle = "${PersianDigits.format(eligibleGames.size)} بازی سازگار با ${PersianDigits.format(playerNames.size)} نفر"
                    ) {
                        OutlinedButton(
                            onClick = {
                                val nextLineup = PartyTournamentEngine.generateRecommendedLineup(
                                    playerCount = playerNames.size,
                                    legCount = legCount
                                )
                                lineup.clear()
                                lineup.addAll(nextLineup)
                                lineupNoticeFa = null
                            },
                            border = BorderStroke(1.dp, TournamentPalette.EmeraldAccent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("tournament_shuffle_lineup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = TournamentPalette.EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "چیدمان تصادفی هوشمند",
                                color = TournamentPalette.EmeraldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (lineupNoticeFa != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TournamentPalette.GoldRich.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, TournamentPalette.GoldAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("tournament_lineup_notice")
                            ) {
                                Text(
                                    text = lineupNoticeFa.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TournamentPalette.GoldAccent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }

                        lineup.forEachIndexed { idx, gameId ->
                            Surface(
                                onClick = { editingLegIndex = idx },
                                shape = RoundedCornerShape(14.dp),
                                color = TournamentPalette.ObsidianDeep,
                                border = BorderStroke(1.dp, TournamentPalette.ObsidianBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .testTag("tournament_leg_slot_$idx")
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
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        TournamentPalette.GoldRich.copy(alpha = 0.35f),
                                                        TournamentPalette.EmeraldSoft
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = PersianDigits.format(idx + 1),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = TournamentPalette.GoldAccent
                                        )
                                    }
                                    Icon(
                                        imageVector = tournamentGameIcon(gameId),
                                        contentDescription = null,
                                        tint = TournamentPalette.EmeraldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tournamentGameTitleFa(gameId),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TournamentPalette.OnObsidianPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tournamentGameCategoryLabelFa(gameId),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TournamentPalette.OnObsidianSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.SwapHoriz,
                                        contentDescription = "تغییر بازی مرحله",
                                        tint = TournamentPalette.GoldAccent,
                                        modifier = Modifier.size(20.dp)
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

    val swapIdx = editingLegIndex
    if (swapIdx != null && swapIdx in lineup.indices) {
        val currentGameId = lineup[swapIdx]
        AlertDialog(
            onDismissRequest = { editingLegIndex = null },
            modifier = Modifier.testTag("tournament_game_picker_dialog"),
            containerColor = TournamentPalette.ObsidianElevated,
            titleContentColor = TournamentPalette.OnObsidianPrimary,
            textContentColor = TournamentPalette.OnObsidianPrimary,
            title = {
                Text(
                    text = "انتخاب بازی مرحله ${PersianDigits.format(swapIdx + 1)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "فقط بازی‌های سازگار با ${PersianDigits.format(playerNames.size)} نفر نمایش داده می‌شوند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TournamentPalette.OnObsidianSecondary
                    )
                    eligibleGames.forEach { candidateId ->
                        val isCurrent = candidateId == currentGameId
                        Surface(
                            onClick = {
                                lineup[swapIdx] = candidateId
                                lineupNoticeFa = null
                                editingLegIndex = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) {
                                TournamentPalette.EmeraldSoft
                            } else {
                                TournamentPalette.ObsidianDeep
                            },
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) TournamentPalette.EmeraldAccent else TournamentPalette.ObsidianBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("tournament_pick_game_$candidateId")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = tournamentGameIcon(candidateId),
                                    contentDescription = null,
                                    tint = if (isCurrent) TournamentPalette.EmeraldAccent else TournamentPalette.GoldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tournamentGameTitleFa(candidateId),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TournamentPalette.OnObsidianPrimary
                                    )
                                    Text(
                                        text = tournamentGameCategoryLabelFa(candidateId),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TournamentPalette.OnObsidianSecondary
                                    )
                                }
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = TournamentPalette.EmeraldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { editingLegIndex = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("بستن", color = TournamentPalette.OnObsidianSecondary)
                }
            }
        )
    }
}

@Composable
private fun SetupSectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = TournamentPalette.ObsidianElevated,
            contentColor = TournamentPalette.OnObsidianPrimary
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TournamentPalette.OnObsidianSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun tournamentTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TournamentPalette.OnObsidianPrimary,
    unfocusedTextColor = TournamentPalette.OnObsidianPrimary,
    focusedBorderColor = TournamentPalette.GoldAccent,
    unfocusedBorderColor = TournamentPalette.ObsidianBorder,
    focusedLabelColor = TournamentPalette.GoldAccent,
    unfocusedLabelColor = TournamentPalette.OnObsidianSecondary,
    cursorColor = TournamentPalette.GoldAccent,
    focusedContainerColor = TournamentPalette.ObsidianDeep,
    unfocusedContainerColor = TournamentPalette.ObsidianDeep
)
