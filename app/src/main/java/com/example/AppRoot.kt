package com.example

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.data.local.preferences.jamBaziPreferencesDataStore
import com.example.data.repository.DataStoreAppPreferencesRepository
import com.example.domain.repository.AppPreferencesRepository
import com.example.session.JamBaziSessionManager
import com.example.session.SessionGateway
import com.example.ui.gamedetail.GameDetailScreen
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.navigation.AppDestination
import com.example.ui.session.CreateRoomScreen
import com.example.ui.session.JoinRoomScreen
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.JamBaziTheme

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
    sessionViewModel: SessionViewModel? = null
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
            appPreferencesRepository = resolvedPreferencesRepository
        )
    )
    val resolvedSessionViewModel = sessionViewModel ?: viewModel(
        factory = SessionViewModel.factory(
            sessionGateway = resolvedSessionGateway,
            playerProfileRepository = appContainer?.localPlayerProfileRepository,
            gameRegistry = resolvedRegistry
        )
    )

    val homeState by resolvedHomeViewModel.uiState.collectAsStateWithLifecycle()
    val sessionState by resolvedSessionViewModel.uiState.collectAsStateWithLifecycle()

    JamBaziTheme(themeMode = homeState.themeMode) {
        when (val destination = homeState.destination) {
            AppDestination.Home -> {
                HomeScreen(
                    uiState = homeState,
                    onCreateRoomClick = resolvedHomeViewModel::onCreateRoomClicked,
                    onJoinRoomClick = resolvedHomeViewModel::onJoinRoomClicked,
                    onDismissPlaceholderDialog = resolvedHomeViewModel::onDismissPlaceholderDialog,
                    onOpenSettings = resolvedHomeViewModel::onOpenSettings,
                    onGameClick = resolvedHomeViewModel::onOpenGameDetail
                )
            }
            AppDestination.Settings -> {
                SettingsScreen(
                    themeMode = homeState.themeMode,
                    onThemeModeSelected = resolvedHomeViewModel::onThemeModeSelected,
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome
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
                        }
                    )
                } else {
                    HomeScreen(
                        uiState = homeState,
                        onCreateRoomClick = resolvedHomeViewModel::onCreateRoomClicked,
                        onJoinRoomClick = resolvedHomeViewModel::onJoinRoomClicked,
                        onDismissPlaceholderDialog = resolvedHomeViewModel::onDismissPlaceholderDialog,
                        onOpenSettings = resolvedHomeViewModel::onOpenSettings,
                        onGameClick = resolvedHomeViewModel::onOpenGameDetail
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
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome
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
                    onNavigateBack = resolvedHomeViewModel::onNavigateHome
                )
            }
            AppDestination.LiveSession -> {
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
                    onSaveKhafashiConfig = resolvedSessionViewModel::saveKhafashiConfig,
                    onStartKhafashiCountingRound = resolvedSessionViewModel::startKhafashiCountingRound,
                    onCompleteKhafashiCountStep = resolvedSessionViewModel::completeKhafashiCountStep,
                    onReportKhafashiMistake = resolvedSessionViewModel::reportKhafashiMistake,
                    onConfirmKhafashiMistake = resolvedSessionViewModel::confirmKhafashiMistake,
                    onDismissKhafashiMistake = resolvedSessionViewModel::dismissKhafashiMistake,
                    onAcknowledgeKhafashiNewRule = resolvedSessionViewModel::acknowledgeKhafashiNewRule
                )
            }
        }
    }
}
