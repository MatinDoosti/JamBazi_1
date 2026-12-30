package com.example

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.PartyTournamentEngine
import com.example.domain.model.TournamentLegStatus
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.data.local.preferences.jamBaziPreferencesDataStore
import com.example.data.repository.DataStoreAppPreferencesRepository
import com.example.domain.repository.AppPreferencesRepository
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConstants
import com.example.game.mensch.MenschConstants
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.battleship.BattleshipConstants
import com.example.game.bluff.BluffConstants
import com.example.game.trivia.TriviaConstants
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.daberna.DabernaConstants
import com.example.game.kahroba.KahrobaConstants
import com.example.game.football.FootballConstants
import com.example.game.chess.ChessConstants
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.uno.UnoConstants
import com.example.session.JamBaziSessionManager
import com.example.session.SessionGateway
import com.example.ui.chaharbarg.SoloChaharBargSetupDialog
import com.example.ui.components.JamBaziTableVisualPrefs
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.LocalChaharBargTableStyle
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalGameSpeedPercent
import com.example.ui.components.LocalGameSpeedScale
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalOnGameSpeedPercentChange
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.PartyOrganizerSheet
import com.example.ui.motion.GamePacingConfig
import com.example.ui.feedback.JamBaziFeedbackController
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.gamedetail.GameDetailScreen
import com.example.ui.gamedetail.SoloCardGameSetupDialog
import com.example.ui.hokm.SoloHokmSetupDialog
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.home.PASS_AND_PLAY_GAME_OPTIONS
import com.example.ui.home.PassAndPlayGamePickerDialog
import com.example.ui.home.PassAndPlaySetupSheet
import com.example.ui.home.SoloAiGamePickerDialog
import com.example.ui.mensch.SoloMenschSetupDialog
import com.example.game.sheryadetnare.audio.SongSourceType
import com.example.ui.sheryadetnare.SongGuessQuizScreen
import com.example.ui.sheryadetnare.SoloSherYadetNareSetupDialog
import com.example.ui.battleship.SoloBattleshipSetupDialog
import com.example.ui.bluff.SoloBluffSetupDialog
import com.example.ui.trivia.SoloTriviaSetupDialog
import com.example.ui.golyapooch.SoloGolYaPoochSetupDialog
import com.example.ui.daberna.SoloDabernaSetupDialog
import com.example.ui.kahroba.SoloKahrobaSetupDialog
import com.example.ui.football.SoloFootballSetupDialog
import com.example.ui.chess.SoloChessSetupDialog
import com.example.ui.tajershahr.SoloTajerShahrSetupDialog
import com.example.ui.snakesandladders.SoloSnakesAndLaddersSetupDialog
import com.example.ui.navigation.AppDestination
import com.example.ui.passandplay.PassAndPlayHostScreen
import com.example.ui.passandplay.PassAndPlayViewModel
import com.example.domain.model.PlayerStatsEngine
import com.example.ui.profile.PlayerProfileAndStatsScreen
import com.example.ui.session.CreateRoomScreen
import com.example.ui.session.InGamePreferencesUiState
import com.example.ui.session.InGameQuickSettingsSheet
import com.example.ui.session.JoinRoomScreen
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.BattleshipLanActions
import com.example.ui.session.BluffLanActions
import com.example.ui.session.TriviaLanActions
import com.example.ui.session.GolYaPoochLanActions
import com.example.ui.session.DabernaLanActions
import com.example.ui.session.KahrobaLanActions
import com.example.ui.session.FootballLanActions
import com.example.ui.session.ChessLanActions
import com.example.ui.session.TajerShahrLanActions
import com.example.ui.session.SessionScreenUiState
import com.example.ui.session.SessionViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.stats.PartyStatsScreen
import com.example.ui.theme.JamBaziTheme
import com.example.ui.components.LocalSessionMonotonicClockMs
import com.example.ui.tournament.ActiveTournamentLegContext
import com.example.ui.tournament.PartyTournamentHubScreen
import com.example.ui.tournament.PartyTournamentSetupScreen
import com.example.ui.tournament.PendingTournamentLegReturn

/**
 * ریشه رابط کاربری «جمع‌بازی».
 * در اجرای تولیدی تمام وابستگی‌ها (از جمله [SessionGateway] متصل به Room/KeyStore/ForegroundService)
 * را از [JamBaziApplication.appContainer] دریافت می‌کند و برای آزمون‌های Compose امکان تزریق مستقیم را حفظ می‌کند.
 */
@Composable
fun AppRoot(
    gameRegistry: GameRegistry? = null,
    appPreferencesRepository: AppPreferencesRepository? = null,
    homeViewModel: HomeViewModel? = null,
    sessionGateway: SessionGateway? = null,
    sessionViewModel: SessionViewModel? = null,
    passAndPlayViewModel: PassAndPlayViewModel? = null
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as? JamBaziApplication)?.appContainer

    val resolvedRegistry = gameRegistry ?: appContainer?.gameRegistry ?: remember(context) {
        DefaultGameRegistry.create(
            drawableResourceValidator = AndroidDrawableResourceValidator(context)
        )
    }
    val resolvedPreferencesRepository = appPreferencesRepository
        ?: appContainer?.appPreferencesRepository
        ?: remember(context) {
            DataStoreAppPreferencesRepository(context.applicationContext.jamBaziPreferencesDataStore)
        }
    val resolvedSessionGateway = sessionGateway
        ?: appContainer?.sessionGateway
        ?: remember(context, resolvedRegistry) {
            JamBaziSessionManager(
                context = context.applicationContext,
                gameRegistry = resolvedRegistry
            )
        }

    val resolvedHomeViewModel = homeViewModel ?: viewModel(
        factory = HomeViewModel.factory(
            gameRegistry = resolvedRegistry,
            appPreferencesRepository = resolvedPreferencesRepository,
            partyStatsRepository = appContainer?.partyStatsRepository ?: com.example.data.repository.InMemoryPartyStatsRepository(),
            localPlayerProfileRepository = appContainer?.localPlayerProfileRepository,
            gameConfigPresetRepository = appContainer?.gameConfigPresetRepository
        )
    )
    val resolvedSessionViewModel = sessionViewModel ?: viewModel(
        factory = SessionViewModel.factory(
            sessionGateway = resolvedSessionGateway,
            playerProfileRepository = appContainer?.localPlayerProfileRepository,
            gameRegistry = resolvedRegistry,
            gameConfigPresetRepository = appContainer?.gameConfigPresetRepository,
            partyStatsRepository = appContainer?.partyStatsRepository,
            appPreferencesRepository = resolvedPreferencesRepository
        )
    )

    val homeState by resolvedHomeViewModel.uiState.collectAsStateWithLifecycle()
    val sessionState by resolvedSessionViewModel.uiState.collectAsStateWithLifecycle()
    var showSoloAiPicker by remember { mutableStateOf(false) }
    var selectedSoloGameId by remember { mutableStateOf<String?>(null) }
    var showPassAndPlayPicker by remember { mutableStateOf(false) }
    var selectedPassAndPlayGameId by remember { mutableStateOf<String?>(null) }
    var showPassAndPlaySetupQuickSettings by remember { mutableStateOf(false) }
    var showPartyOrganizerSheet by remember { mutableStateOf(false) }
    var activeSongGuessSource by remember { mutableStateOf<SongSourceType?>(null) }
    var activeSongGuessPlayerNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeTournamentLeg by remember { mutableStateOf<ActiveTournamentLegContext?>(null) }
    var pendingTournamentLegReturn by remember { mutableStateOf<PendingTournamentLegReturn?>(null) }
    val tournamentScope = rememberCoroutineScope()
    val resolvedPassAndPlayViewModel = passAndPlayViewModel ?: viewModel(
        factory = PassAndPlayViewModel.factory(
            appPreferencesRepository = resolvedPreferencesRepository
        )
    )
    val passAndPlayState by resolvedPassAndPlayViewModel.uiState.collectAsStateWithLifecycle()
    val processDeathNoticeGameId by resolvedPassAndPlayViewModel.processDeathNoticeGameId.collectAsStateWithLifecycle()

    val feedbackController = remember(context) { JamBaziFeedbackController(context) }
    LaunchedEffect(homeState.soundEffectsEnabled, homeState.hapticsEnabled) {
        feedbackController.soundEnabled = homeState.soundEffectsEnabled
        feedbackController.hapticsEnabled = homeState.hapticsEnabled
    }
    LaunchedEffect(homeState.animationSpeed, homeState.gameSpeedPercent) {
        GamePacingConfig.globalSpeedPercent = homeState.gameSpeedPercent
        resolvedSessionViewModel.onAnimationSpeedUpdated(homeState.animationSpeed)
    }
    DisposableEffect(Unit) {
        onDispose {
            GamePacingConfig.globalSpeedPercent = null
        }
    }
    LaunchedEffect(homeState.botDifficulty) {
        resolvedSessionViewModel.onBotDifficultyUpdated(homeState.botDifficulty)
    }
    DisposableEffect(feedbackController) {
        onDispose { feedbackController.release() }
    }

    val inGamePreferences = InGamePreferencesUiState(
        animationSpeed = homeState.animationSpeed,
        gameSpeedPercent = homeState.gameSpeedPercent,
        soundEffectsEnabled = homeState.soundEffectsEnabled,
        hapticsEnabled = homeState.hapticsEnabled,
        tabletopAnimationsEnabled = homeState.tabletopAnimationsEnabled,
        cardBackStyle = homeState.cardBackStyle,
        chaharBargTableStyle = homeState.chaharBargTableStyle,
        botDifficulty = homeState.botDifficulty,
        tableThemeOverride = homeState.tableThemeOverride,
        cardBackTheme = homeState.cardBackTheme,
        largeCardMode = homeState.largeCardMode
    )

    CompositionLocalProvider(
        LocalJamBaziFeedback provides feedbackController,
        LocalSessionMonotonicClockMs provides resolvedSessionViewModel.monotonicClockMs,
        LocalTabletopAnimationsEnabled provides homeState.tabletopAnimationsEnabled,
        LocalGameAnimationSpeed provides homeState.animationSpeed,
        LocalGameSpeedPercent provides homeState.gameSpeedPercent,
        LocalGameSpeedScale provides (homeState.gameSpeedPercent / 100f),
        LocalOnGameSpeedPercentChange provides resolvedHomeViewModel::onGameSpeedPercentSelected,
        LocalCardBackStyle provides homeState.cardBackStyle,
        LocalChaharBargTableStyle provides homeState.chaharBargTableStyle,
        LocalJamBaziTableVisualPrefs provides JamBaziTableVisualPrefs(
            tableThemeOverride = homeState.tableThemeOverride,
            cardBackTheme = homeState.cardBackTheme,
            largeCardMode = homeState.largeCardMode
        )
    ) {
    JamBaziTheme(themeMode = homeState.themeMode) {
        val activeTournament = homeState.partyTournamentArchive.activeTournament
        val hasActiveUnfinishedTournament = activeTournament != null && !activeTournament.isFinished
        val activeTournamentSubtitleFa = activeTournament?.takeIf { !it.isFinished }?.let { state ->
            val resolvedCount = state.legs.count { it.status != TournamentLegStatus.PENDING }
            val step = (resolvedCount + 1).coerceAtMost(state.legs.size)
            "${state.titleFa} • مرحله ${PersianDigits.format(step)} از ${PersianDigits.format(state.legs.size)}"
        }

        val currentSongGuessSource = activeSongGuessSource
        val activePassAndPlayState = passAndPlayState
        if (currentSongGuessSource != null) {
            SongGuessQuizScreen(
                initialSourceType = currentSongGuessSource,
                initialHostPlayerName = sessionState.displayNameInput.trim().ifEmpty { "شما" },
                initialPlayerNames = activeSongGuessPlayerNames,
                onExit = {
                    activeSongGuessSource = null
                    activeSongGuessPlayerNames = emptyList()
                }
            )
        } else if (activePassAndPlayState != null) {
            val currentLegContext = activeTournamentLeg
            val legBadgeFa = currentLegContext?.let { ctx ->
                val totalLegs = activeTournament?.takeIf { it.tournamentId == ctx.tournamentId }?.legs?.size
                if (totalLegs != null) {
                    "جام دورهمی • مرحله ${PersianDigits.format(ctx.legIndex + 1)} از ${PersianDigits.format(totalLegs)}"
                } else {
                    "مرحله جام دورهمی"
                }
            }
            PassAndPlayHostScreen(
                uiState = activePassAndPlayState,
                controller = resolvedPassAndPlayViewModel.controller,
                onExitToHome = {
                    val finishingLeg = activeTournamentLeg
                    if (finishingLeg != null) {
                        val finishedRecord = resolvedPassAndPlayViewModel.captureCurrentFinishedMatchRecord()
                        resolvedPassAndPlayViewModel.exitSession()
                        activeTournamentLeg = null
                        val tournament = homeState.partyTournamentArchive.activeTournament
                        if (finishedRecord != null && tournament != null && tournament.tournamentId == finishingLeg.tournamentId) {
                            val (winnerIds, noteFa) = PartyTournamentEngine.extractWinnersFromPassAndPlayMatch(
                                matchRecord = finishedRecord,
                                tournamentPlayers = tournament.players
                            )
                            pendingTournamentLegReturn = PendingTournamentLegReturn(
                                tournamentId = finishingLeg.tournamentId,
                                legIndex = finishingLeg.legIndex,
                                gameId = finishingLeg.gameId,
                                extractedWinnerIds = winnerIds,
                                summaryNoteFa = noteFa
                            )
                        }
                        resolvedHomeViewModel.onOpenTournamentHub()
                    } else {
                        resolvedPassAndPlayViewModel.exitSession()
                    }
                },
                inGamePreferences = inGamePreferences,
                onAnimationSpeedSelected = resolvedHomeViewModel::onAnimationSpeedSelected,
                onSoundEffectsToggled = resolvedHomeViewModel::onSoundEffectsToggled,
                onHapticsToggled = resolvedHomeViewModel::onHapticsToggled,
                onTabletopAnimationsToggled = resolvedHomeViewModel::onTabletopAnimationsToggled,
                onCardBackStyleSelected = resolvedHomeViewModel::onCardBackStyleSelected,
                onChaharBargTableStyleSelected = resolvedHomeViewModel::onChaharBargTableStyleSelected,
                onTableThemeOverrideSelected = resolvedHomeViewModel::onTableThemeOverrideSelected,
                onCardBackThemeSelected = resolvedHomeViewModel::onCardBackThemeSelected,
                onLargeCardModeToggled = resolvedHomeViewModel::onLargeCardModeToggled,
                isTournamentLeg = currentLegContext != null,
                tournamentLegBadgeFa = legBadgeFa
            )
        } else {
        when (val destination = homeState.destination) {
            AppDestination.Home -> {
                HomeScreen(
                    uiState = homeState,
                    onCreateRoomClick = resolvedHomeViewModel::onCreateRoomClicked,
                    onJoinRoomClick = resolvedHomeViewModel::onJoinRoomClicked,
                    onOpenSettings = resolvedHomeViewModel::onOpenSettings,
                    onGameClick = resolvedHomeViewModel::onOpenGameDetail,
                    onOpenPartyStats = resolvedHomeViewModel::onOpenPartyStats,
                    onOpenPlayerProfile = resolvedHomeViewModel::onOpenPlayerProfile,
                    onOpenPartyOrganizer = { showPartyOrganizerSheet = true },
                    onOpenSoloAiPicker = { showSoloAiPicker = true },
                    onOpenPassAndPlayPicker = { showPassAndPlayPicker = true },
                    onOpenTournament = resolvedHomeViewModel::onOpenTournament,
                    hasActiveTournament = hasActiveUnfinishedTournament,
                    activeTournamentSubtitleFa = activeTournamentSubtitleFa,
                    onLaunchSavedTable = { table ->
                        val humanName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        val cleanEntries = com.example.domain.model.SavedTablePreset.stripTableMetadata(table.gameConfigEntries)
                        when (table.playMode) {
                            com.example.domain.model.SavedTablePlayMode.LAN_HOST -> {
                                resolvedSessionViewModel.onPreselectGame(table.gameId)
                                resolvedHomeViewModel.onCreateRoomForGame(table.gameId)
                            }
                            com.example.domain.model.SavedTablePlayMode.PASS_AND_PLAY -> {
                                selectedPassAndPlayGameId = table.gameId
                            }
                            com.example.domain.model.SavedTablePlayMode.SOLO_AI -> {
                                resolvedHomeViewModel.onBotDifficultySelected(table.botDifficulty)
                                val bots = table.botCount.coerceIn(1, 3)
                                when (table.gameId) {
                                    com.example.game.tajershahr.TajerShahrConstants.GAME_ID -> {
                                        val cfg = com.example.game.tajershahr.TajerRulesConfig.fromRawConfigMap(cleanEntries)
                                            .getOrElse { com.example.game.tajershahr.TajerRulesConfig() }
                                        resolvedPassAndPlayViewModel.startSoloTajerShahrMatch(
                                            botCount = bots,
                                            rulesConfig = cfg,
                                            botDifficulty = table.botDifficulty,
                                            humanDisplayName = humanName
                                        )
                                    }
                                    UnoConstants.GAME_ID -> {
                                        val cfg = com.example.game.uno.UnoConfig.fromRawConfigMap(cleanEntries)
                                            .getOrElse { com.example.game.uno.UnoConfig() }
                                        resolvedSessionViewModel.onPreselectGame(table.gameId)
                                        resolvedSessionViewModel.createSoloUnoRoom(
                                            botCount = bots,
                                            config = cfg,
                                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                                        )
                                    }
                                    HokmConstants.GAME_ID -> {
                                        val cfg = com.example.game.hokm.HokmConfig.fromRawConfigMap(cleanEntries)
                                            .getOrElse { com.example.game.hokm.HokmConfig() }
                                        resolvedSessionViewModel.onPreselectGame(table.gameId)
                                        resolvedSessionViewModel.createSoloHokmRoom(
                                            botCount = bots,
                                            config = cfg,
                                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                                        )
                                    }
                                    HaftKhabisConstants.GAME_ID -> {
                                        val cfg = com.example.game.haftkhabis.HaftKhabisConfig.fromRawConfigMap(cleanEntries)
                                            .getOrElse { com.example.game.haftkhabis.HaftKhabisConfig() }
                                        resolvedSessionViewModel.onPreselectGame(table.gameId)
                                        resolvedSessionViewModel.createSoloHaftKhabisRoom(
                                            botCount = bots,
                                            config = cfg,
                                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                                        )
                                    }
                                    ChaharBargConstants.GAME_ID -> {
                                        val cfg = com.example.game.chaharbarg.ChaharBargConfig.fromRawConfigMap(cleanEntries)
                                            .getOrElse { com.example.game.chaharbarg.ChaharBargConfig() }
                                        resolvedSessionViewModel.onPreselectGame(table.gameId)
                                        resolvedSessionViewModel.createSoloChaharBargRoom(
                                            botCount = bots,
                                            config = cfg,
                                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                                        )
                                    }
                                    MenschConstants.GAME_ID -> {
                                        val cfg = com.example.game.mensch.MenschConfig.fromRawConfigMap(cleanEntries)
                                            .getOrElse { com.example.game.mensch.MenschConfig() }
                                        resolvedSessionViewModel.onPreselectGame(table.gameId)
                                        resolvedSessionViewModel.createSoloMenschRoom(
                                            botCount = bots,
                                            config = cfg,
                                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                                        )
                                    }
                                    DotsAndBoxesConstants.GAME_ID -> {
                                        val cfg = com.example.game.dotsandboxes.DotsAndBoxesConfig.fromRawConfigMap(cleanEntries)
                                            .getOrElse { com.example.game.dotsandboxes.DotsAndBoxesConfig() }
                                        resolvedSessionViewModel.onPreselectGame(table.gameId)
                                        resolvedSessionViewModel.createSoloDotsAndBoxesRoom(
                                            botCount = bots,
                                            config = cfg,
                                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                                        )
                                    }
                                    ChessConstants.GAME_ID -> {
                                        val cfg = com.example.game.chess.ChessRulesConfig.fromRawConfigMap(cleanEntries)
                                            .getOrElse { com.example.game.chess.ChessRulesConfig() }
                                        resolvedPassAndPlayViewModel.startSoloChessMatch(
                                            rulesConfig = cfg,
                                            botDifficulty = table.botDifficulty,
                                            humanDisplayName = humanName
                                        )
                                    }
                                    else -> selectedSoloGameId = table.gameId
                                }
                            }
                        }
                    },
                    onDeleteSavedTable = resolvedHomeViewModel::deleteSavedTable,
                    onSaveStarterTemplate = { tpl -> resolvedHomeViewModel.saveTablePreset(tpl) },
                    themeMode = homeState.themeMode,
                    onToggleThemeMode = {
                        val nextMode = if (homeState.themeMode == com.example.ui.theme.AppThemeMode.LIGHT) {
                            com.example.ui.theme.AppThemeMode.DARK
                        } else {
                            com.example.ui.theme.AppThemeMode.LIGHT
                        }
                        resolvedHomeViewModel.onThemeModeSelected(nextMode)
                    }
                )
            }
            AppDestination.PartyStats -> {
                PartyStatsScreen(
                    matches = homeState.partyMatches,
                    onClearStats = resolvedHomeViewModel::onClearPartyStats,
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome
                )
            }
            AppDestination.PlayerProfile -> {
                PlayerProfileAndStatsScreen(
                    displayName = homeState.playerDisplayName,
                    avatarToken = homeState.playerAvatarToken,
                    archive = homeState.playerStatsArchive,
                    onUpdateProfile = resolvedHomeViewModel::onUpdateLocalPlayerProfile,
                    onClearStats = resolvedHomeViewModel::onClearPlayerStats,
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome,
                    gameTitleResolver = { gameId ->
                        resolvedHomeViewModel.findGameMetadata(gameId)?.titleFa
                            ?: PlayerStatsEngine.gameTitleFa(gameId)
                    }
                )
            }
            AppDestination.TournamentSetup -> {
                PartyTournamentSetupScreen(
                    savedRosters = homeState.savedPartyRosters,
                    hasCompletedHistory = homeState.partyTournamentArchive.completedHistory.isNotEmpty(),
                    onCreateTournament = { created ->
                        tournamentScope.launch {
                            resolvedPreferencesRepository.saveActiveTournament(created)
                        }
                        pendingTournamentLegReturn = null
                        resolvedHomeViewModel.onOpenTournamentHub()
                    },
                    onOpenHistory = resolvedHomeViewModel::onOpenTournamentHub,
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome,
                    lanAvailableGames = resolvedRegistry.catalogGames(),
                    onCreateLanTournamentRoom = { lanTour ->
                        resolvedSessionViewModel.createLanTournamentRoom(
                            tournament = lanTour,
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onJoinLanTournamentRoom = resolvedHomeViewModel::onJoinRoomClicked,
                    lanErrorMessageFa = sessionState.effectiveErrorFa,
                    lanIsBusy = sessionState.isBusy
                )
            }
            AppDestination.TournamentHub -> {
                PartyTournamentHubScreen(
                    archive = homeState.partyTournamentArchive,
                    pendingLegReturn = pendingTournamentLegReturn,
                    onConsumePendingLegReturn = { pendingTournamentLegReturn = null },
                    onLaunchLeg = { tournamentId, legIndex, gameId, playerNames ->
                        pendingTournamentLegReturn = null
                        activeTournamentLeg = ActiveTournamentLegContext(
                            tournamentId = tournamentId,
                            legIndex = legIndex,
                            gameId = gameId
                        )
                        resolvedPassAndPlayViewModel.startMatch(
                            gameId = gameId,
                            playerNames = playerNames
                        )
                    },
                    onRecordLegResult = { legIndex, winnerIds, runnerUpIds, noteFa ->
                        tournamentScope.launch {
                            resolvedPreferencesRepository.recordTournamentLegResult(
                                legIndex = legIndex,
                                winnerPlayerIds = winnerIds,
                                runnerUpPlayerIds = runnerUpIds,
                                summaryNoteFa = noteFa
                            )
                        }
                    },
                    onSkipLeg = { legIndex ->
                        tournamentScope.launch {
                            resolvedPreferencesRepository.skipTournamentLeg(legIndex = legIndex)
                        }
                    },
                    onAbandonTournament = {
                        pendingTournamentLegReturn = null
                        activeTournamentLeg = null
                        tournamentScope.launch {
                            resolvedPreferencesRepository.abandonActiveTournament()
                        }
                    },
                    onStartNewTournament = {
                        pendingTournamentLegReturn = null
                        resolvedHomeViewModel.onOpenTournamentSetup()
                    },
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome,
                    lanAvailableGames = resolvedRegistry.catalogGames(),
                    onCreateLanTournamentRoom = { lanTour ->
                        resolvedSessionViewModel.createLanTournamentRoom(
                            tournament = lanTour,
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onJoinLanTournamentRoom = resolvedHomeViewModel::onJoinRoomClicked,
                    lanErrorMessageFa = sessionState.effectiveErrorFa,
                    lanIsBusy = sessionState.isBusy
                )
            }
            AppDestination.Settings -> {
                SettingsScreen(
                    themeMode = homeState.themeMode,
                    onThemeModeSelected = resolvedHomeViewModel::onThemeModeSelected,
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome,
                    soundEffectsEnabled = homeState.soundEffectsEnabled,
                    onSoundEffectsToggled = resolvedHomeViewModel::onSoundEffectsToggled,
                    hapticsEnabled = homeState.hapticsEnabled,
                    onHapticsToggled = resolvedHomeViewModel::onHapticsToggled,
                    tabletopAnimationsEnabled = homeState.tabletopAnimationsEnabled,
                    onTabletopAnimationsToggled = resolvedHomeViewModel::onTabletopAnimationsToggled,
                    animationSpeed = homeState.animationSpeed,
                    onAnimationSpeedSelected = resolvedHomeViewModel::onAnimationSpeedSelected,
                    gameSpeedPercent = homeState.gameSpeedPercent,
                    onGameSpeedPercentSelected = resolvedHomeViewModel::onGameSpeedPercentSelected,
                    cardBackStyle = homeState.cardBackStyle,
                    onCardBackStyleSelected = resolvedHomeViewModel::onCardBackStyleSelected,
                    chaharBargTableStyle = homeState.chaharBargTableStyle,
                    onChaharBargTableStyleSelected = resolvedHomeViewModel::onChaharBargTableStyleSelected
                )
            }
            is AppDestination.GameDetail -> {
                val game = resolvedHomeViewModel.findGameMetadata(destination.gameId)
                if (game != null) {
                    GameDetailScreen(
                        game = game,
                        onNavigateBack = resolvedHomeViewModel::onNavigateHome,
                        onCreateRoomWithGame = {
                            resolvedSessionViewModel.onPreselectGame(game.id)
                            resolvedHomeViewModel.onCreateRoomForGame(game.id)
                        },
                        onStartSoloChaharBarg = { botCount, config ->
                            resolvedSessionViewModel.onPreselectGame(game.id)
                            resolvedSessionViewModel.createSoloChaharBargRoom(
                                botCount = botCount,
                                config = config,
                                onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                            )
                        },
                        onStartSoloHaftKhabis = { botCount, config ->
                            resolvedSessionViewModel.onPreselectGame(game.id)
                            resolvedSessionViewModel.createSoloHaftKhabisRoom(
                                botCount = botCount,
                                config = config,
                                onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                            )
                        },
                        onStartSoloUno = { botCount, config ->
                            resolvedSessionViewModel.onPreselectGame(game.id)
                            resolvedSessionViewModel.createSoloUnoRoom(
                                botCount = botCount,
                                config = config,
                                onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                            )
                        },
                        onStartSoloDotsAndBoxes = { botCount, config ->
                            resolvedSessionViewModel.onPreselectGame(game.id)
                            resolvedSessionViewModel.createSoloDotsAndBoxesRoom(
                                botCount = botCount,
                                config = config,
                                onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                            )
                        },
                        onStartSoloHokm = { botCount, config ->
                            resolvedSessionViewModel.onPreselectGame(game.id)
                            resolvedSessionViewModel.createSoloHokmRoom(
                                botCount = botCount,
                                config = config,
                                onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                            )
                        },
                        onStartSoloMensch = { botCount, config ->
                            resolvedSessionViewModel.onPreselectGame(game.id)
                            resolvedSessionViewModel.createSoloMenschRoom(
                                botCount = botCount,
                                config = config,
                                onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                            )
                        },
                        onStartSoloSnakesAndLadders = { botCount, config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloSnakesAndLaddersMatch(
                                botCount = botCount,
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartSoloSherYadetNare = { botCount, config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloSherYadetNareMatch(
                                botCount = botCount,
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onOpenSherAudioLocal = {
                            activeSongGuessPlayerNames = emptyList()
                            activeSongGuessSource = SongSourceType.LOCAL_DEVICE
                        },
                        onOpenSherAudioOnline = {
                            activeSongGuessPlayerNames = emptyList()
                            activeSongGuessSource = SongSourceType.ONLINE_PREVIEW
                        },
                        onStartSoloTajerShahr = { botCount, config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloTajerShahrMatch(
                                botCount = botCount,
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartSoloChess = { config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloChessMatch(
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartSoloBattleship = { config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloBattleshipMatch(
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartSoloFootball = { config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloFootballMatch(
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartSoloBluff = { botCount, config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloBluffMatch(
                                botCount = botCount,
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartSoloTrivia = { botCount, config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloTriviaMatch(
                                botCount = botCount,
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartSoloGolYaPooch = { config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloGolYaPoochMatch(
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartSoloDaberna = { botCount, config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloDabernaMatch(
                                botCount = botCount,
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartSoloKahroba = { botCount, config, difficulty ->
                            resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                            resolvedPassAndPlayViewModel.startSoloKahrobaMatch(
                                botCount = botCount,
                                rulesConfig = config,
                                botDifficulty = difficulty,
                                humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                            )
                        },
                        onStartPassAndPlay = if (PASS_AND_PLAY_GAME_OPTIONS.any { it.gameId == game.id }) {
                            { selectedPassAndPlayGameId = game.id }
                        } else {
                            null
                        }
                    )
                } else {
                    HomeScreen(
                        uiState = homeState,
                        onCreateRoomClick = resolvedHomeViewModel::onCreateRoomClicked,
                        onJoinRoomClick = resolvedHomeViewModel::onJoinRoomClicked,
                        onOpenSettings = resolvedHomeViewModel::onOpenSettings,
                        onGameClick = resolvedHomeViewModel::onOpenGameDetail,
                        onOpenPartyStats = resolvedHomeViewModel::onOpenPartyStats,
                        onOpenPlayerProfile = resolvedHomeViewModel::onOpenPlayerProfile,
                        onOpenPartyOrganizer = { showPartyOrganizerSheet = true },
                        onOpenSoloAiPicker = { showSoloAiPicker = true },
                        onOpenPassAndPlayPicker = { showPassAndPlayPicker = true },
                        onOpenTournament = resolvedHomeViewModel::onOpenTournament,
                        hasActiveTournament = hasActiveUnfinishedTournament,
                        activeTournamentSubtitleFa = activeTournamentSubtitleFa
                    )
                }
            }
            is AppDestination.CreateRoom -> {
                LaunchedEffect(destination.preselectedGameId) {
                    resolvedSessionViewModel.onPreselectGame(destination.preselectedGameId)
                    resolvedSessionViewModel.refreshNetworkAndPermissions()
                }
                CreateRoomScreen(
                    uiState = sessionState,
                    onDisplayNameChange = resolvedSessionViewModel::onDisplayNameChanged,
                    onGovernanceModeSelected = resolvedSessionViewModel::onGovernanceModeSelected,
                    onMaxPlayersChange = resolvedSessionViewModel::onMaxPlayersChanged,
                    onTransportModeSelected = resolvedSessionViewModel::onTransportModeSelected,
                    onPermissionsResult = resolvedSessionViewModel::onPermissionsResult,
                    onRefreshNetwork = resolvedSessionViewModel::refreshNetworkAndPermissions,
                    onCreateRoomClick = {
                        resolvedSessionViewModel.createRoom(
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome,
                    onAvatarSelected = resolvedSessionViewModel::onAvatarSelected,
                    onFrameSelected = resolvedSessionViewModel::onFrameSelected,
                    onRelayEndpointChange = resolvedSessionViewModel::saveRelayEndpoint,
                    onCreateOnlineRoomClick = { relayEndpointRaw ->
                        resolvedSessionViewModel.createOnlineRoom(
                            relayEndpointRaw = relayEndpointRaw,
                            onRoomCreated = resolvedHomeViewModel::onOpenLiveSession
                        )
                    }
                )
            }
            AppDestination.JoinRoom -> {
                LaunchedEffect(Unit) {
                    resolvedSessionViewModel.refreshNetworkAndPermissions()
                }
                JoinRoomScreen(
                    uiState = sessionState,
                    onDisplayNameChange = resolvedSessionViewModel::onDisplayNameChanged,
                    onTransportModeSelected = resolvedSessionViewModel::onTransportModeSelected,
                    onPermissionsResult = resolvedSessionViewModel::onPermissionsResult,
                    onRefreshNetwork = resolvedSessionViewModel::refreshNetworkAndPermissions,
                    onStartDiscovery = resolvedSessionViewModel::startDiscovery,
                    onStopDiscovery = resolvedSessionViewModel::stopDiscovery,
                    onJoinDiscoveredRoom = { room ->
                        resolvedSessionViewModel.joinDiscoveredRoom(
                            room = room,
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onManualInputChange = resolvedSessionViewModel::onManualJoinInputChanged,
                    onJoinManualClick = {
                        resolvedSessionViewModel.joinByManualCodeOrAddress(
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome,
                    onAvatarSelected = resolvedSessionViewModel::onAvatarSelected,
                    onFrameSelected = resolvedSessionViewModel::onFrameSelected,
                    onRelayEndpointChange = resolvedSessionViewModel::saveRelayEndpoint,
                    onJoinOnlineRoomClick = { roomCodeRaw, relayEndpointRaw ->
                        resolvedSessionViewModel.joinOnlineRoom(
                            roomCodeRaw = roomCodeRaw,
                            relayEndpointRaw = relayEndpointRaw,
                            onJoined = resolvedHomeViewModel::onOpenLiveSession
                        )
                    }
                )
            }
            AppDestination.LiveSession -> {
                LiveSessionScreenRoute(
                    sessionState = sessionState,
                    resolvedSessionViewModel = resolvedSessionViewModel,
                    resolvedHomeViewModel = resolvedHomeViewModel,
                    resolvedRegistry = resolvedRegistry,
                    inGamePreferences = inGamePreferences
                )
            }
        }

        if (showSoloAiPicker) {
            SoloAiGamePickerDialog(
                onGameSelected = { gameId ->
                    showSoloAiPicker = false
                    selectedSoloGameId = gameId
                },
                onDismiss = { showSoloAiPicker = false },
                botDifficulty = homeState.botDifficulty,
                onBotDifficultySelected = resolvedHomeViewModel::onBotDifficultySelected
            )
        }

        when (val soloGameId = selectedSoloGameId) {
            HokmConstants.GAME_ID -> {
                SoloHokmSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { botCount, config ->
                        selectedSoloGameId = null
                        resolvedSessionViewModel.onPreselectGame(soloGameId)
                        resolvedSessionViewModel.createSoloHokmRoom(
                            botCount = botCount,
                            config = config,
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onSaveAsTable = { table -> resolvedHomeViewModel.saveTablePreset(table) },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            MenschConstants.GAME_ID -> {
                SoloMenschSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { botCount, config ->
                        selectedSoloGameId = null
                        resolvedSessionViewModel.onPreselectGame(soloGameId)
                        resolvedSessionViewModel.createSoloMenschRoom(
                            botCount = botCount,
                            config = config,
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onSaveAsTable = { table -> resolvedHomeViewModel.saveTablePreset(table) },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            ChaharBargConstants.GAME_ID -> {
                SoloChaharBargSetupDialog(
                    onStartSoloMatch = { botCount, config ->
                        selectedSoloGameId = null
                        resolvedSessionViewModel.onPreselectGame(soloGameId)
                        resolvedSessionViewModel.createSoloChaharBargRoom(
                            botCount = botCount,
                            config = config,
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            HaftKhabisConstants.GAME_ID -> {
                SoloCardGameSetupDialog(
                    gameId = HaftKhabisConstants.GAME_ID,
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloHaftKhabis = { botCount, config ->
                        selectedSoloGameId = null
                        resolvedSessionViewModel.onPreselectGame(soloGameId)
                        resolvedSessionViewModel.createSoloHaftKhabisRoom(
                            botCount = botCount,
                            config = config,
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onSaveAsTable = { table -> resolvedHomeViewModel.saveTablePreset(table) },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            UnoConstants.GAME_ID -> {
                SoloCardGameSetupDialog(
                    gameId = UnoConstants.GAME_ID,
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloUno = { botCount, config ->
                        selectedSoloGameId = null
                        resolvedSessionViewModel.onPreselectGame(soloGameId)
                        resolvedSessionViewModel.createSoloUnoRoom(
                            botCount = botCount,
                            config = config,
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onSaveAsTable = { table -> resolvedHomeViewModel.saveTablePreset(table) },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            DotsAndBoxesConstants.GAME_ID -> {
                SoloCardGameSetupDialog(
                    gameId = DotsAndBoxesConstants.GAME_ID,
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloDotsAndBoxes = { botCount, config ->
                        selectedSoloGameId = null
                        resolvedSessionViewModel.onPreselectGame(soloGameId)
                        resolvedSessionViewModel.createSoloDotsAndBoxesRoom(
                            botCount = botCount,
                            config = config,
                            onEnteredSession = resolvedHomeViewModel::onOpenLiveSession
                        )
                    },
                    onSaveAsTable = { table -> resolvedHomeViewModel.saveTablePreset(table) },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            SnakesAndLaddersConstants.GAME_ID -> {
                SoloSnakesAndLaddersSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { botCount, config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloSnakesAndLaddersMatch(
                            botCount = botCount,
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            SherYadetNareConstants.GAME_ID -> {
                SoloSherYadetNareSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { botCount, config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloSherYadetNareMatch(
                            botCount = botCount,
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onDismiss = { selectedSoloGameId = null },
                    onOpenAudioLocal = {
                        selectedSoloGameId = null
                        activeSongGuessPlayerNames = emptyList()
                        activeSongGuessSource = SongSourceType.LOCAL_DEVICE
                    },
                    onOpenAudioOnline = {
                        selectedSoloGameId = null
                        activeSongGuessPlayerNames = emptyList()
                        activeSongGuessSource = SongSourceType.ONLINE_PREVIEW
                    }
                )
            }
            TajerShahrConstants.GAME_ID -> {
                SoloTajerShahrSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { botCount, config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloTajerShahrMatch(
                            botCount = botCount,
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onSaveAsTable = { table -> resolvedHomeViewModel.saveTablePreset(table) },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            ChessConstants.GAME_ID -> {
                SoloChessSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloChessMatch(
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onSaveAsTable = { table -> resolvedHomeViewModel.saveTablePreset(table) },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            BattleshipConstants.GAME_ID -> {
                SoloBattleshipSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloBattleshipMatch(
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            FootballConstants.GAME_ID -> {
                SoloFootballSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloFootballMatch(
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            BluffConstants.GAME_ID -> {
                SoloBluffSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { botCount, config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloBluffMatch(
                            botCount = botCount,
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            TriviaConstants.GAME_ID -> {
                SoloTriviaSetupDialog(
                    initialDifficulty = homeState.botDifficulty,
                    onStartSoloMatch = { botCount, config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloTriviaMatch(
                            botCount = botCount,
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            GolYaPoochConstants.GAME_ID -> {
                SoloGolYaPoochSetupDialog(
                    onStart = { config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloGolYaPoochMatch(
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            DabernaConstants.GAME_ID -> {
                SoloDabernaSetupDialog(
                    onStart = { botCount, config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloDabernaMatch(
                            botCount = botCount,
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
            KahrobaConstants.GAME_ID -> {
                SoloKahrobaSetupDialog(
                    onStart = { botCount, config, difficulty ->
                        selectedSoloGameId = null
                        resolvedHomeViewModel.onBotDifficultySelected(difficulty)
                        resolvedPassAndPlayViewModel.startSoloKahrobaMatch(
                            botCount = botCount,
                            rulesConfig = config,
                            botDifficulty = difficulty,
                            humanDisplayName = sessionState.displayNameInput.trim().ifEmpty { "شما" }
                        )
                    },
                    onDismiss = { selectedSoloGameId = null }
                )
            }
        }
        if (showPassAndPlayPicker) {
            PassAndPlayGamePickerDialog(
                onGameSelected = { gameId ->
                    showPassAndPlayPicker = false
                    selectedPassAndPlayGameId = gameId
                },
                onDismiss = { showPassAndPlayPicker = false }
            )
        }

        selectedPassAndPlayGameId?.let { passAndPlayGameId ->
            PassAndPlaySetupSheet(
                gameId = passAndPlayGameId,
                onBackToPicker = {
                    selectedPassAndPlayGameId = null
                    showPassAndPlayPicker = true
                },
                onDismiss = { selectedPassAndPlayGameId = null },
                onStartPassAndPlayMatch = { gameId, playerNames ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startMatch(
                        gameId = gameId,
                        playerNames = playerNames
                    )
                },
                onStartMafiaNarratorMatch = { playerNames, narratorName, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startMafiaNarratorMatch(
                        playerNames = playerNames,
                        narratorName = narratorName,
                        config = config
                    )
                },
                onStartSherYadetNareMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startSherYadetNareMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onStartSherAudioQuiz = { sourceType, playerNames ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    activeSongGuessPlayerNames = playerNames
                    activeSongGuessSource = sourceType
                },
                onStartTajerShahrMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startTajerShahrMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onStartChessMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startChessMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onStartBattleshipMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startBattleshipMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onStartFootballMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startFootballMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onStartBluffMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startBluffMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onStartTriviaMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startTriviaMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onStartGolYaPoochMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startGolYaPoochMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onStartDabernaMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startDabernaMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onStartKahrobaMatch = { playerNames, config ->
                    selectedPassAndPlayGameId = null
                    showPassAndPlaySetupQuickSettings = false
                    resolvedPassAndPlayViewModel.startKahrobaMatch(
                        playerNames = playerNames,
                        rulesConfig = config
                    )
                },
                onOpenQuickSettings = { showPassAndPlaySetupQuickSettings = true },
                savedRosters = homeState.savedPartyRosters,
                onSaveRoster = resolvedHomeViewModel::onSavePartyRoster
            )
        }

        if (showPartyOrganizerSheet) {
            PartyOrganizerSheet(
                catalogGames = homeState.catalogGames,
                savedRosters = homeState.savedPartyRosters,
                onSaveRoster = resolvedHomeViewModel::onSavePartyRoster,
                onDeleteRoster = resolvedHomeViewModel::onDeletePartyRoster,
                onLaunchPassAndPlay = { gameId ->
                    showPartyOrganizerSheet = false
                    selectedPassAndPlayGameId = gameId
                },
                onLaunchSoloAi = { gameId ->
                    showPartyOrganizerSheet = false
                    selectedSoloGameId = gameId
                },
                onOpenGameDetail = { gameId ->
                    showPartyOrganizerSheet = false
                    resolvedHomeViewModel.onOpenGameDetail(gameId)
                },
                onDismiss = { showPartyOrganizerSheet = false }
            )
        }

        if (showPassAndPlaySetupQuickSettings) {
            InGameQuickSettingsSheet(
                gameId = selectedPassAndPlayGameId.orEmpty(),
                prefs = inGamePreferences,
                showBotDifficulty = false,
                onAnimationSpeedSelected = resolvedHomeViewModel::onAnimationSpeedSelected,
                onSoundEffectsToggled = resolvedHomeViewModel::onSoundEffectsToggled,
                onHapticsToggled = resolvedHomeViewModel::onHapticsToggled,
                onTabletopAnimationsToggled = resolvedHomeViewModel::onTabletopAnimationsToggled,
                onCardBackStyleSelected = resolvedHomeViewModel::onCardBackStyleSelected,
                onChaharBargTableStyleSelected = resolvedHomeViewModel::onChaharBargTableStyleSelected,
                onTableThemeOverrideSelected = resolvedHomeViewModel::onTableThemeOverrideSelected,
                onCardBackThemeSelected = resolvedHomeViewModel::onCardBackThemeSelected,
                onLargeCardModeToggled = resolvedHomeViewModel::onLargeCardModeToggled,
                onDismiss = { showPassAndPlaySetupQuickSettings = false }
            )
        }

        if (processDeathNoticeGameId != null) {
            AlertDialog(
                onDismissRequest = resolvedPassAndPlayViewModel::dismissProcessDeathNotice,
                modifier = Modifier.testTag("pnp_process_death_notice"),
                title = { Text("توقف نشست تک‌گوشی قبلی") },
                text = {
                    Text(
                        "نشست تک‌گوشی قبلی به‌دلیل بسته شدن برنامه توسط سیستم متوقف شد و برای حفظ محرمانگی نقش‌ها قابل بازیابی نیست."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = resolvedPassAndPlayViewModel::dismissProcessDeathNotice,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pnp_process_death_notice_dismiss_button")
                    ) {
                        Text("متوجه شدم")
                    }
                }
            )
        }
        }
    }
    }
}

@Composable
private fun LiveSessionScreenRoute(
    sessionState: SessionScreenUiState,
    resolvedSessionViewModel: SessionViewModel,
    resolvedHomeViewModel: HomeViewModel,
    resolvedRegistry: GameRegistry,
    inGamePreferences: InGamePreferencesUiState
) {
    LiveSessionScreen(
        uiState = sessionState,
        onConfirmPeerSas = resolvedSessionViewModel::confirmPeerSas,
        onRejectPeerSas = resolvedSessionViewModel::rejectPeerSas,
        onDismissSecurityAlert = resolvedSessionViewModel::dismissSecurityAlert,
        onToggleReady = resolvedSessionViewModel::toggleReady,
        onOpenEsmFamilSettings = resolvedSessionViewModel::openActiveGameSettings,
        onCloseEsmFamilSettings = resolvedSessionViewModel::closeActiveGameSettings,
        onSaveEsmFamilConfig = resolvedSessionViewModel::saveEsmFamilConfig,
        onStartMatch = resolvedSessionViewModel::startMatch,
        onKickPlayer = resolvedSessionViewModel::kickPlayer,
        onTransferHost = resolvedSessionViewModel::transferHumanHost,
        onDraftChanged = resolvedSessionViewModel::updateDraftAnswer,
        onPressStop = resolvedSessionViewModel::pressStop,
        onSetWordScore = resolvedSessionViewModel::setWordScore,
        onApproveScores = resolvedSessionViewModel::approveRoundScores,
        onNextRound = resolvedSessionViewModel::advanceAfterRoundResults,
        onReturnToLobby = resolvedSessionViewModel::returnToLobbyAfterMatch,
        onProposeEarlyTermination = resolvedSessionViewModel::proposeEarlyTermination,
        onCastEarlyTerminationVote = resolvedSessionViewModel::castEarlyTerminationVote,
        onLeaveRoomGracefully = {
            resolvedSessionViewModel.leaveRoomGracefully(
                onLeftRoom = resolvedHomeViewModel::onNavigateHome
            )
        },
        availableGames = resolvedRegistry.catalogGames(),
        onSelectLobbyGame = resolvedSessionViewModel::selectLobbyGame,
        onSaveCurrentAsTable = { tableName ->
            resolvedSessionViewModel.saveCurrentRoomAsTable(
                nameFa = tableName,
                botDifficulty = inGamePreferences.botDifficulty
            )
        },
        onApplySavedTable = resolvedSessionViewModel::applySavedTableToLobby,
        onAdvanceLanTournament = resolvedSessionViewModel::advanceLanTournamentToNextGame,
        onStartNewLanTournament = { resolvedSessionViewModel.startNewLanTournamentInSameRoom() },
        onSaveDotsAndBoxesConfig = resolvedSessionViewModel::saveDotsAndBoxesConfig,
        onClaimDotsAndBoxesEdge = resolvedSessionViewModel::claimDotsAndBoxesEdge,
        onSaveSpyConfig = resolvedSessionViewModel::saveSpyConfig,
        onAcknowledgeSpyRoleSeen = resolvedSessionViewModel::acknowledgeSpyRoleSeen,
        onStartSpyAccusationVote = resolvedSessionViewModel::startSpyAccusationVote,
        onCastSpyVote = resolvedSessionViewModel::castSpyVote,
        onSubmitSpyLocationGuess = resolvedSessionViewModel::submitSpyLocationGuess,
        onSheriffShoot = resolvedSessionViewModel::sheriffShootSpy,
        onSubmitMrWhiteWordGuess = resolvedSessionViewModel::submitMrWhiteWordGuess,
        onAdvanceSpyAfterRoundReveal = resolvedSessionViewModel::advanceSpyAfterRoundReveal,
        onSaveMafiaConfig = resolvedSessionViewModel::saveMafiaConfig,
        onAcknowledgeMafiaRoleSeen = resolvedSessionViewModel::acknowledgeMafiaRoleSeen,
        onAdvanceMafiaDiscussion = resolvedSessionViewModel::advanceMafiaDiscussion,
        onCastMafiaDayVote = resolvedSessionViewModel::castMafiaDayVote,
        onFinishMafiaDefense = resolvedSessionViewModel::finishMafiaDefense,
        onCastMafiaEliminationVote = resolvedSessionViewModel::castMafiaEliminationVote,
        onSubmitMafiaNightAction = resolvedSessionViewModel::submitMafiaNightAction,
        onAdvanceMafiaMorningReport = resolvedSessionViewModel::advanceMafiaMorningReport,
        onSaveCodenamesConfig = resolvedSessionViewModel::saveCodenamesConfig,
        onAssignCodenamesRole = resolvedSessionViewModel::assignCodenamesRole,
        onAutoAssignCodenamesTeams = resolvedSessionViewModel::autoAssignCodenamesTeams,
        onLockCodenamesTeamsAndDeal = resolvedSessionViewModel::lockCodenamesTeamsAndDeal,
        onSubmitCodenamesClue = resolvedSessionViewModel::submitCodenamesClue,
        onToggleCodenamesCardSuggestion = resolvedSessionViewModel::toggleCodenamesCardSuggestion,
        onConfirmCodenamesCardGuess = resolvedSessionViewModel::confirmCodenamesCardGuess,
        onEndCodenamesGuessTurn = resolvedSessionViewModel::endCodenamesGuessTurn,
        onSaveUnoConfig = resolvedSessionViewModel::saveUnoConfig,
        onChooseOpeningUnoWildColor = resolvedSessionViewModel::chooseOpeningUnoWildColor,
        onPlayUnoCard = resolvedSessionViewModel::playUnoCard,
        onDrawUnoCard = resolvedSessionViewModel::drawUnoCard,
        onPlayDrawnUnoCard = resolvedSessionViewModel::playDrawnUnoCard,
        onPassAfterUnoDraw = resolvedSessionViewModel::passAfterUnoDraw,
        onAcceptUnoPenalty = resolvedSessionViewModel::acceptUnoPenalty,
        onCallUno = resolvedSessionViewModel::callUno,
        onCatchForgotUno = resolvedSessionViewModel::catchForgotUno,
        onChallengeWildDrawFour = resolvedSessionViewModel::challengeWildDrawFour,
        onDeclineWildDrawFourChallenge = resolvedSessionViewModel::declineWildDrawFourChallenge,
        onAdvanceUnoAfterRoundResults = resolvedSessionViewModel::advanceUnoAfterRoundResults,
        onPlayUnoDiscardAll = resolvedSessionViewModel::playUnoDiscardAll,
        onChooseUnoColorRouletteColor = resolvedSessionViewModel::chooseUnoColorRouletteColor,
        onSaveHaftKhabisConfig = resolvedSessionViewModel::saveHaftKhabisConfig,
        onChooseOpeningHaftKhabisSuit = resolvedSessionViewModel::chooseOpeningHaftKhabisSuit,
        onPlayHaftKhabisCard = resolvedSessionViewModel::playHaftKhabisCard,
        onDrawHaftKhabisCard = resolvedSessionViewModel::drawHaftKhabisCard,
        onPlayDrawnHaftKhabisCard = resolvedSessionViewModel::playDrawnHaftKhabisCard,
        onPassAfterHaftKhabisDraw = resolvedSessionViewModel::passAfterHaftKhabisDraw,
        onAcceptHaftKhabisPenalty = resolvedSessionViewModel::acceptHaftKhabisPenalty,
        onCallHaftKhabisSingleCard = resolvedSessionViewModel::callHaftKhabisSingleCard,
        onCatchForgotHaftKhabisSingleCard = resolvedSessionViewModel::catchForgotHaftKhabisSingleCard,
        onAdvanceHaftKhabisAfterRoundResults = resolvedSessionViewModel::advanceHaftKhabisAfterRoundResults,
        onSaveChaharBargConfig = resolvedSessionViewModel::saveChaharBargConfig,
        onExposeChaharBargRoubazCard = resolvedSessionViewModel::exposeChaharBargRoubazCard,
        onPlayChaharBargCard = resolvedSessionViewModel::playChaharBargCard,
        onAdvanceChaharBargAfterHandResults = resolvedSessionViewModel::advanceChaharBargAfterHandResults,
        onSaveHokmConfig = resolvedSessionViewModel::saveHokmConfig,
        onSelectHokmTrump = resolvedSessionViewModel::selectHokmTrump,
        onPlayHokmCard = resolvedSessionViewModel::playHokmCard,
        onAdvanceHokmAfterHandResults = resolvedSessionViewModel::advanceHokmAfterHandResults,
        onSaveMenschConfig = resolvedSessionViewModel::saveMenschConfig,
        onRollMenschDice = resolvedSessionViewModel::rollMenschDice,
        onMoveMenschPawn = resolvedSessionViewModel::moveMenschPawn,
        onReplaySoloChaharBargMatch = resolvedSessionViewModel::replaySoloChaharBargMatch,
        onReplaySoloMatch = resolvedSessionViewModel::replaySoloMatch,
        onSaveKhafashiConfig = resolvedSessionViewModel::saveKhafashiConfig,
        onStartKhafashiCountingRound = resolvedSessionViewModel::startKhafashiCountingRound,
        onCompleteKhafashiCountStep = resolvedSessionViewModel::completeKhafashiCountStep,
        onReportKhafashiMistake = resolvedSessionViewModel::reportKhafashiMistake,
        onConfirmKhafashiMistake = resolvedSessionViewModel::confirmKhafashiMistake,
        onDismissKhafashiMistake = resolvedSessionViewModel::dismissKhafashiMistake,
        onAcknowledgeKhafashiNewRule = resolvedSessionViewModel::acknowledgeKhafashiNewRule,
        onSaveYogiConfig = resolvedSessionViewModel::saveYogiConfig,
        onDrawYogiCard = resolvedSessionViewModel::drawYogiCard,
        onConfirmYogiPoseAdopted = resolvedSessionViewModel::confirmYogiPoseAdopted,
        onForfeitYogiPose = resolvedSessionViewModel::forfeitYogiPose,
        onReportYogiViolation = resolvedSessionViewModel::reportYogiViolation,
        onConfirmYogiViolation = resolvedSessionViewModel::confirmYogiViolation,
        onDismissYogiViolation = resolvedSessionViewModel::dismissYogiViolation,
        onDeclareYogiSharedVictory = resolvedSessionViewModel::declareYogiSharedVictory,
        onAssignPantomimeTeam = resolvedSessionViewModel::assignPantomimePlayerToTeam,
        onChangePantomimeTeamCount = resolvedSessionViewModel::changePantomimeTeamCount,
        onStartPantomimeMatch = resolvedSessionViewModel::startPantomimeMatch,
        onSelectPantomimeCategoryAndDifficulty = resolvedSessionViewModel::selectPantomimeCategoryAndDifficulty,
        onSwapPantomimeWord = resolvedSessionViewModel::swapPantomimeWord,
        onStartPantomimeActingTimer = resolvedSessionViewModel::startPantomimeActingTimer,
        onMarkPantomimeGuessed = resolvedSessionViewModel::markPantomimeWordGuessed,
        onRecordPantomimeFoul = resolvedSessionViewModel::recordPantomimeFoul,
        onSkipPantomimeTurn = resolvedSessionViewModel::skipPantomimeTurn,
        onNextPantomimeTurn = resolvedSessionViewModel::advancePantomimeNextTurn,
        onRollSnakesAndLaddersDice = resolvedSessionViewModel::rollSnakesAndLaddersDice,
        onChooseSnakesAndLaddersSwapTarget = resolvedSessionViewModel::chooseSnakesAndLaddersSwapTarget,
        onUseSherYadetNareHint = resolvedSessionViewModel::useSherYadetNareHint,
        onSubmitSherYadetNareChoice = resolvedSessionViewModel::submitSherYadetNareChoice,
        onJudgeSherYadetNareRecite = resolvedSessionViewModel::judgeSherYadetNareRecite,
        onNextSherYadetNareTurn = resolvedSessionViewModel::advanceSherYadetNareNextTurn,
        tajerShahrActions = remember(resolvedSessionViewModel) { buildTajerShahrLanActions(resolvedSessionViewModel) },
        chessActions = remember(resolvedSessionViewModel) { buildChessLanActions(resolvedSessionViewModel) },
        battleshipActions = remember(resolvedSessionViewModel) { buildBattleshipLanActions(resolvedSessionViewModel) },
        footballActions = remember(resolvedSessionViewModel) { buildFootballLanActions(resolvedSessionViewModel) },
        bluffActions = remember(resolvedSessionViewModel) { buildBluffLanActions(resolvedSessionViewModel) },
        triviaActions = remember(resolvedSessionViewModel) { buildTriviaLanActions(resolvedSessionViewModel) },
        golYaPoochActions = remember(resolvedSessionViewModel) { buildGolYaPoochLanActions(resolvedSessionViewModel) },
        dabernaActions = remember(resolvedSessionViewModel) { buildDabernaLanActions(resolvedSessionViewModel) },
        kahrobaActions = remember(resolvedSessionViewModel) { buildKahrobaLanActions(resolvedSessionViewModel) },
        onSaveGamePreset = resolvedSessionViewModel::saveGameConfigPreset,
        onDeleteGamePreset = resolvedSessionViewModel::deleteGameConfigPreset,
        isChatSheetOpen = sessionState.isChatSheetOpen,
        unreadChatCount = sessionState.unreadChatCount,
        onOpenChatSheet = resolvedSessionViewModel::openChatSheet,
        onCloseChatSheet = resolvedSessionViewModel::closeChatSheet,
        onSendReaction = resolvedSessionViewModel::sendQuickReaction,
        onSendChatMessage = resolvedSessionViewModel::sendChatMessage,
        onOpenPartyStatsSheet = resolvedSessionViewModel::openPartyStatsSheet,
        onClosePartyStatsSheet = resolvedSessionViewModel::closePartyStatsSheet,
        onAddBotPlayer = resolvedSessionViewModel::addLobbyBotPlayer,
        onRemoveBotPlayer = resolvedSessionViewModel::removeLobbyBotPlayer,
        onSendEmote = resolvedSessionViewModel::sendTabletopEmote,
        inGamePreferences = inGamePreferences,
        onAnimationSpeedSelected = resolvedHomeViewModel::onAnimationSpeedSelected,
        onSoundEffectsToggled = resolvedHomeViewModel::onSoundEffectsToggled,
        onHapticsToggled = resolvedHomeViewModel::onHapticsToggled,
        onTabletopAnimationsToggled = resolvedHomeViewModel::onTabletopAnimationsToggled,
        onCardBackStyleSelected = resolvedHomeViewModel::onCardBackStyleSelected,
        onChaharBargTableStyleSelected = resolvedHomeViewModel::onChaharBargTableStyleSelected,
        onBotDifficultySelected = resolvedHomeViewModel::onBotDifficultySelected,
        onTableThemeOverrideSelected = resolvedHomeViewModel::onTableThemeOverrideSelected,
        onCardBackThemeSelected = resolvedHomeViewModel::onCardBackThemeSelected,
        onLargeCardModeToggled = resolvedHomeViewModel::onLargeCardModeToggled,
        onSetBotsPaused = resolvedSessionViewModel::setBotsPaused,
        onDismissError = resolvedSessionViewModel::clearLocalError
    )
}

private fun buildTajerShahrLanActions(vm: SessionViewModel): TajerShahrLanActions =
    TajerShahrLanActions(
        onRollDice = vm::rollTajerShahrDice,
        onBuyProperty = vm::buyTajerShahrProperty,
        onSkipBuyProperty = vm::skipBuyTajerShahrProperty,
        onStartAuction = vm::startTajerShahrAuction,
        onPlaceAuctionBid = vm::placeTajerShahrAuctionBid,
        onPassAuction = vm::passTajerShahrAuction,
        onProposeTrade = vm::proposeTajerShahrTrade,
        onAcceptTrade = vm::acceptTajerShahrTrade,
        onRejectTrade = vm::rejectTajerShahrTrade,
        onCancelTrade = vm::cancelTajerShahrTrade,
        onBuildHouse = vm::buildTajerShahrHouse,
        onSellHouse = vm::sellTajerShahrHouse,
        onMortgageProperty = vm::mortgageTajerShahrProperty,
        onUnmortgageProperty = vm::unmortgageTajerShahrProperty,
        onPayJailFine = vm::payTajerShahrJailFine,
        onUseJailFreeCard = vm::useTajerShahrJailFreeCard,
        onPayDebt = vm::payTajerShahrDebt,
        onDeclareBankruptcy = vm::declareTajerShahrBankruptcy,
        onEndTurn = vm::endTajerShahrTurn
    )

private fun buildChessLanActions(vm: SessionViewModel): ChessLanActions =
    ChessLanActions(
        onMove = vm::makeChessMove,
        onResign = vm::resignChess,
        onOfferDraw = vm::offerChessDraw,
        onAcceptDraw = vm::acceptChessDraw,
        onDeclineDraw = vm::declineChessDraw
    )

private fun buildBattleshipLanActions(vm: SessionViewModel): BattleshipLanActions =
    BattleshipLanActions(
        onSubmitPlacement = vm::submitBattleshipPlacement,
        onFireShot = vm::fireBattleshipShot,
        onFireSalvo = vm::fireBattleshipSalvo,
        onUseSonar = vm::useBattleshipSonar,
        onResign = vm::resignBattleship
    )

private fun buildFootballLanActions(vm: SessionViewModel): FootballLanActions =
    FootballLanActions(
        onFlickShot = vm::flickFootballShot,
        onResign = vm::resignFootball
    )

private fun buildBluffLanActions(vm: SessionViewModel): BluffLanActions =
    BluffLanActions(
        onPlayClaim = vm::playBluffClaim,
        onCallBluff = vm::callBluff,
        onPassTurn = vm::passBluffTurn,
        onAcknowledgeReveal = vm::acknowledgeBluffReveal
    )

private fun buildTriviaLanActions(vm: SessionViewModel): TriviaLanActions =
    TriviaLanActions(
        onSubmitAnswer = vm::submitTriviaAnswer,
        onUseLifeline = vm::useTriviaLifeline,
        onPickCategory = vm::pickTriviaCategory,
        onAdvanceRound = vm::advanceTriviaRound,
        onTimeout = vm::timeoutTriviaRound
    )

private fun buildGolYaPoochLanActions(vm: SessionViewModel): GolYaPoochLanActions =
    GolYaPoochLanActions(
        onHideGol = vm::hideGolYaPooch,
        onGuessGol = vm::guessGolYaPooch,
        onEliminatePooch = vm::eliminatePoochGolYaPooch,
        onNextRound = vm::nextRoundGolYaPooch
    )

private fun buildDabernaLanActions(vm: SessionViewModel): DabernaLanActions =
    DabernaLanActions(
        onDrawNextTile = vm::drawDabernaTile,
        onToggleAutoDraw = vm::toggleDabernaAutoDraw,
        onMarkCell = vm::markDabernaCell,
        onClaimPrize = vm::claimDabernaPrize
    )

private fun buildKahrobaLanActions(vm: SessionViewModel): KahrobaLanActions =
    KahrobaLanActions(
        onTakeDifferentGems = vm::takeKahrobaDifferentGems,
        onTakeTwoSameGem = vm::takeKahrobaTwoSameGem,
        onReserveBoardCard = vm::reserveKahrobaBoardCard,
        onReserveDeckTop = vm::reserveKahrobaDeckTop,
        onPurchaseBoardCard = vm::purchaseKahrobaBoardCard,
        onPurchaseReservedCard = vm::purchaseKahrobaReservedCard,
        onDiscardTokens = vm::discardKahrobaTokens,
        onSelectNoble = vm::selectKahrobaNoble
    )
