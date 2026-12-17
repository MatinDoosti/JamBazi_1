package com.example.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameMetadata
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesPhase
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyRoundPhase
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiPhase
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoPhase
import com.example.governance.PlayerId
import com.example.governance.RoomPhase
import com.example.security.PeerId
import com.example.ui.chaharbarg.ChaharBargDealingPendingScreen
import com.example.ui.chaharbarg.ChaharBargGameplayScreen
import com.example.ui.chaharbarg.ChaharBargResultsScreen
import com.example.ui.chaharbarg.ChaharBargSettingsSheet
import com.example.ui.codenames.CodenamesBoardScreen
import com.example.ui.codenames.CodenamesDealingPendingScreen
import com.example.ui.codenames.CodenamesSettingsSheet
import com.example.ui.codenames.CodenamesTeamSetupScreen
import com.example.ui.dotsandboxes.DotsAndBoxesGameplayScreen
import com.example.ui.dotsandboxes.DotsAndBoxesResultsScreen
import com.example.ui.dotsandboxes.DotsAndBoxesSettingsSheet
import com.example.ui.esmfamil.EsmFamilReviewAndScoringScreen
import com.example.ui.esmfamil.EsmFamilScoreboardScreen
import com.example.ui.esmfamil.EsmFamilSettingsSheet
import com.example.ui.esmfamil.EsmFamilWritingScreen
import com.example.ui.haftkhabis.HaftKhabisDealingPendingScreen
import com.example.ui.haftkhabis.HaftKhabisGameplayScreen
import com.example.ui.haftkhabis.HaftKhabisResultsScreen
import com.example.ui.haftkhabis.HaftKhabisSettingsSheet
import com.example.ui.khafashi.KhafashiGameplayScreen
import com.example.ui.khafashi.KhafashiResultsScreen
import com.example.ui.khafashi.KhafashiSettingsSheet
import com.example.ui.spy.SpyDealingPendingScreen
import com.example.ui.spy.SpyDiscussionScreen
import com.example.ui.spy.SpyRoleRevealScreen
import com.example.ui.spy.SpyRoundRevealAndResultsScreen
import com.example.ui.spy.SpySettingsSheet
import com.example.ui.spy.SpyVotingAndGuessScreen
import com.example.ui.uno.UnoDealingPendingScreen
import com.example.ui.uno.UnoGameplayScreen
import com.example.ui.uno.UnoResultsScreen
import com.example.ui.uno.UnoSettingsSheet

/**
 * مسیریاب واکنش‌گرا و یکپارچه نشست زنده (لابی چندبازی، تنظیمات هر بازی، گیم‌پلی زنده «اسم فامیل»، «نقطه و خط» و «جاسوس»، و دیالوگ‌های امنیتی SAS/KEY_MISMATCH).
 * هیچ وضعیت مرجعی در UI ساخته نمی‌شود؛ همه تصمیم‌ها مستقیماً از `uiState.liveSnapshot` خوانده می‌شوند.
 */
@Composable
fun LiveSessionScreen(
    uiState: SessionScreenUiState,
    onConfirmPeerSas: (PeerId) -> Unit,
    onRejectPeerSas: (PeerId) -> Unit,
    onDismissSecurityAlert: () -> Unit,
    onToggleReady: () -> Unit,
    onOpenEsmFamilSettings: () -> Unit,
    onCloseEsmFamilSettings: () -> Unit,
    onSaveEsmFamilConfig: (EsmFamilConfig) -> Unit,
    onStartMatch: () -> Unit,
    onKickPlayer: (PlayerId) -> Unit,
    onTransferHost: (PlayerId) -> Unit,
    onDraftChanged: (String, String) -> Unit,
    onPressStop: () -> Unit,
    onSetWordScore: (PlayerId, String, Int) -> Unit,
    onApproveScores: () -> Unit,
    onNextRound: () -> Unit,
    onReturnToLobby: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onLeaveRoomGracefully: () -> Unit,
    modifier: Modifier = Modifier,
    availableGames: List<GameMetadata> = DefaultGameRegistry.create().catalogGames(),
    onSelectLobbyGame: (String) -> Unit = {},
    onSaveDotsAndBoxesConfig: (DotsAndBoxesConfig) -> Unit = {},
    onClaimDotsAndBoxesEdge: (BoardEdge) -> Unit = {},
    onSaveSpyConfig: (SpyConfig) -> Unit = {},
    onAcknowledgeSpyRoleSeen: () -> Unit = {},
    onStartSpyAccusationVote: (PlayerId) -> Unit = {},
    onCastSpyVote: (PlayerId?) -> Unit = {},
    onSubmitSpyLocationGuess: (String) -> Unit = {},
    onSheriffShoot: (PlayerId) -> Unit = {},
    onSubmitMrWhiteWordGuess: (String) -> Unit = {},
    onAdvanceSpyAfterRoundReveal: () -> Unit = {},
    onSaveCodenamesConfig: (CodenamesConfig) -> Unit = {},
    onAssignCodenamesRole: (PlayerId, CodenamesTeamRole) -> Unit = { _, _ -> },
    onAutoAssignCodenamesTeams: () -> Unit = {},
    onLockCodenamesTeamsAndDeal: () -> Unit = {},
    onSubmitCodenamesClue: (String, Int) -> Unit = { _, _ -> },
    onToggleCodenamesCardSuggestion: (Int) -> Unit = {},
    onConfirmCodenamesCardGuess: (Int) -> Unit = {},
    onEndCodenamesGuessTurn: () -> Unit = {},
    onSaveUnoConfig: (UnoConfig) -> Unit = {},
    onChooseOpeningUnoWildColor: (UnoCardColor) -> Unit = {},
    onPlayUnoCard: (DeckSlotRef, UnoCardColor?, PlayerId?) -> Unit = { _, _, _ -> },
    onDrawUnoCard: () -> Unit = {},
    onPlayDrawnUnoCard: (UnoCardColor?, PlayerId?) -> Unit = { _, _ -> },
    onPassAfterUnoDraw: () -> Unit = {},
    onAcceptUnoPenalty: () -> Unit = {},
    onCallUno: () -> Unit = {},
    onCatchForgotUno: (PlayerId) -> Unit = {},
    onChallengeWildDrawFour: () -> Unit = {},
    onDeclineWildDrawFourChallenge: () -> Unit = {},
    onAdvanceUnoAfterRoundResults: () -> Unit = {},
    onPlayUnoDiscardAll: (DeckSlotRef) -> Unit = {},
    onChooseUnoColorRouletteColor: (UnoCardColor) -> Unit = {},
    onSaveHaftKhabisConfig: (HaftKhabisConfig) -> Unit = {},
    onChooseOpeningHaftKhabisSuit: (PlayingSuit) -> Unit = {},
    onPlayHaftKhabisCard: (DeckSlotRef, PlayingSuit?, PlayerId?) -> Unit = { _, _, _ -> },
    onDrawHaftKhabisCard: () -> Unit = {},
    onPlayDrawnHaftKhabisCard: (PlayingSuit?, PlayerId?) -> Unit = { _, _ -> },
    onPassAfterHaftKhabisDraw: () -> Unit = {},
    onAcceptHaftKhabisPenalty: () -> Unit = {},
    onCallHaftKhabisSingleCard: () -> Unit = {},
    onCatchForgotHaftKhabisSingleCard: (PlayerId) -> Unit = {},
    onAdvanceHaftKhabisAfterRoundResults: () -> Unit = {},
    onSaveChaharBargConfig: (ChaharBargConfig) -> Unit = {},
    onExposeChaharBargRoubazCard: (DeckSlotRef) -> Unit = {},
    onPlayChaharBargCard: (DeckSlotRef, List<DeckSlotRef>) -> Unit = { _, _ -> },
    onAdvanceChaharBargAfterHandResults: () -> Unit = {},
    onSaveKhafashiConfig: (KhafashiConfig) -> Unit = {},
    onStartKhafashiCountingRound: () -> Unit = {},
    onCompleteKhafashiCountStep: (Int) -> Unit = {},
    onReportKhafashiMistake: (PlayerId?) -> Unit = {},
    onConfirmKhafashiMistake: () -> Unit = {},
    onDismissKhafashiMistake: () -> Unit = {},
    onAcknowledgeKhafashiNewRule: () -> Unit = {}
) {
    val snapshot = uiState.liveSnapshot

    if (snapshot == null) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("live_session_connecting_state"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("در حال آماده‌سازی نشست آفلاین...", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = onLeaveRoomGracefully) {
                        Text("بازگشت به صفحه اصلی")
                    }
                }
            }
        }
        return
    }

    val room = snapshot.roomState
    val esmState = snapshot.activeEsmFamilState
    val dotsState = snapshot.activeDotsAndBoxesState
    val spyState = snapshot.activeSpyState
    val codenamesState = snapshot.activeCodenamesState
    val unoState = snapshot.activeUnoState
    val hkState = snapshot.activeHaftKhabisState
    val cbState = snapshot.activeChaharBargState
    val khState = snapshot.activeKhafashiState

    if (uiState.showKhafashiSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            KhafashiConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { KhafashiConfig() }
        }
        KhafashiSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveKhafashiConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier
        )
    } else if (uiState.showChaharBargSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            ChaharBargConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { ChaharBargConfig() }
        }
        ChaharBargSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveChaharBargConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier
        )
    } else if (uiState.showHaftKhabisSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            HaftKhabisConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { HaftKhabisConfig() }
        }
        HaftKhabisSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveHaftKhabisConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier
        )
    } else if (uiState.showUnoSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            UnoConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { UnoConfig() }
        }
        UnoSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveUnoConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier
        )
    } else if (uiState.showCodenamesSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            CodenamesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { CodenamesConfig() }
        }
        CodenamesSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveCodenamesConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier
        )
    } else if (uiState.showSpySettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            SpyConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { SpyConfig() }
        }
        SpySettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(3),
            onSave = onSaveSpyConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier
        )
    } else if (uiState.showDotsAndBoxesSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            DotsAndBoxesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { DotsAndBoxesConfig() }
        }
        DotsAndBoxesSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveDotsAndBoxesConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier
        )
    } else if (uiState.showEsmFamilSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            EsmFamilConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { EsmFamilConfig() }
        }
        EsmFamilSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveEsmFamilConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && khState != null) {
        when (khState.phase) {
            KhafashiPhase.INITIAL_SWAP_PREVIEW,
            KhafashiPhase.COUNTING,
            KhafashiPhase.NEW_RULE_REVEAL,
            KhafashiPhase.MISTAKE_REVIEW -> {
                KhafashiGameplayScreen(
                    snapshot = snapshot,
                    khState = khState,
                    errorFa = uiState.effectiveErrorFa,
                    onStartCountingRound = onStartKhafashiCountingRound,
                    onCompleteStep = onCompleteKhafashiCountStep,
                    onReportMistake = onReportKhafashiMistake,
                    onConfirmMistake = onConfirmKhafashiMistake,
                    onDismissMistake = onDismissKhafashiMistake,
                    onAcknowledgeNewRule = onAcknowledgeKhafashiNewRule,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            KhafashiPhase.MATCH_FINISHED -> {
                KhafashiResultsScreen(
                    snapshot = snapshot,
                    khState = khState,
                    onReturnToLobby = onReturnToLobby,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && cbState != null) {
        when (cbState.phase) {
            ChaharBargPhase.HAND_DEAL_PENDING -> {
                ChaharBargDealingPendingScreen(
                    cbState = cbState,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            ChaharBargPhase.WAVE_ROUBAZ_EXPOSE,
            ChaharBargPhase.PLAYING,
            ChaharBargPhase.WAVE_DEAL_PENDING -> {
                ChaharBargGameplayScreen(
                    snapshot = snapshot,
                    cbState = cbState,
                    errorFa = uiState.effectiveErrorFa,
                    onExposeRoubazCard = onExposeChaharBargRoubazCard,
                    onPlayCard = onPlayChaharBargCard,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            ChaharBargPhase.HAND_RESULTS,
            ChaharBargPhase.MATCH_FINISHED -> {
                ChaharBargResultsScreen(
                    snapshot = snapshot,
                    cbState = cbState,
                    onAdvanceNextHand = onAdvanceChaharBargAfterHandResults,
                    onReturnToLobby = onReturnToLobby,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && hkState != null) {
        when (hkState.phase) {
            HaftKhabisPhase.DEALING_PENDING -> {
                HaftKhabisDealingPendingScreen(
                    hkState = hkState,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            HaftKhabisPhase.OPENING_SUIT_PICK,
            HaftKhabisPhase.PLAYING,
            HaftKhabisPhase.ROUND_REVEAL_PENDING -> {
                HaftKhabisGameplayScreen(
                    snapshot = snapshot,
                    hkState = hkState,
                    errorFa = uiState.effectiveErrorFa,
                    onChooseOpeningSuit = onChooseOpeningHaftKhabisSuit,
                    onPlayCard = onPlayHaftKhabisCard,
                    onDrawCard = onDrawHaftKhabisCard,
                    onPlayDrawnCard = onPlayDrawnHaftKhabisCard,
                    onPassAfterDraw = onPassAfterHaftKhabisDraw,
                    onAcceptPenalty = onAcceptHaftKhabisPenalty,
                    onCallSingleCard = onCallHaftKhabisSingleCard,
                    onCatchForgotSingleCard = onCatchForgotHaftKhabisSingleCard,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            HaftKhabisPhase.ROUND_RESULTS,
            HaftKhabisPhase.MATCH_FINISHED -> {
                HaftKhabisResultsScreen(
                    snapshot = snapshot,
                    hkState = hkState,
                    onAdvanceNextRound = onAdvanceHaftKhabisAfterRoundResults,
                    onReturnToLobby = onReturnToLobby,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && unoState != null) {
        when (unoState.phase) {
            UnoPhase.DEALING_PENDING -> {
                UnoDealingPendingScreen(
                    unoState = unoState,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            UnoPhase.OPENING_WILD_COLOR,
            UnoPhase.PLAYING,
            UnoPhase.ROUND_REVEAL_PENDING -> {
                UnoGameplayScreen(
                    snapshot = snapshot,
                    unoState = unoState,
                    errorFa = uiState.effectiveErrorFa,
                    onChooseOpeningWildColor = onChooseOpeningUnoWildColor,
                    onPlayCard = onPlayUnoCard,
                    onDrawCard = onDrawUnoCard,
                    onPlayDrawnCard = onPlayDrawnUnoCard,
                    onPassAfterDraw = onPassAfterUnoDraw,
                    onAcceptPenalty = onAcceptUnoPenalty,
                    onCallUno = onCallUno,
                    onCatchForgotUno = onCatchForgotUno,
                    onChallengeWildDrawFour = onChallengeWildDrawFour,
                    onDeclineWildDrawFourChallenge = onDeclineWildDrawFourChallenge,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    onPlayDiscardAll = onPlayUnoDiscardAll,
                    onChooseColorRouletteColor = onChooseUnoColorRouletteColor,
                    modifier = modifier
                )
            }
            UnoPhase.ROUND_RESULTS,
            UnoPhase.MATCH_FINISHED -> {
                UnoResultsScreen(
                    snapshot = snapshot,
                    unoState = unoState,
                    onAdvanceNextRound = onAdvanceUnoAfterRoundResults,
                    onReturnToLobby = onReturnToLobby,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && codenamesState != null) {
        when (codenamesState.phase) {
            CodenamesPhase.TEAM_SETUP -> {
                CodenamesTeamSetupScreen(
                    snapshot = snapshot,
                    cnState = codenamesState,
                    errorFa = uiState.effectiveErrorFa,
                    onAssignRole = onAssignCodenamesRole,
                    onAutoAssignTeams = onAutoAssignCodenamesTeams,
                    onLockTeamsAndDeal = onLockCodenamesTeamsAndDeal,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            CodenamesPhase.DEALING_PENDING -> {
                CodenamesDealingPendingScreen(
                    snapshot = snapshot,
                    cnState = codenamesState,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            CodenamesPhase.SPYMASTER_CLUE,
            CodenamesPhase.OPERATIVE_GUESS,
            CodenamesPhase.MATCH_FINISHED -> {
                CodenamesBoardScreen(
                    snapshot = snapshot,
                    cnState = codenamesState,
                    errorFa = uiState.effectiveErrorFa,
                    onSubmitClue = onSubmitCodenamesClue,
                    onToggleSuggestion = onToggleCodenamesCardSuggestion,
                    onConfirmGuess = onConfirmCodenamesCardGuess,
                    onEndGuessTurn = onEndCodenamesGuessTurn,
                    onReturnToLobby = onReturnToLobby,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && spyState != null) {
        when (spyState.phase) {
            SpyRoundPhase.DEALING_PENDING -> {
                SpyDealingPendingScreen(
                    snapshot = snapshot,
                    spyState = spyState,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            SpyRoundPhase.ROLE_REVEAL -> {
                SpyRoleRevealScreen(
                    snapshot = snapshot,
                    spyState = spyState,
                    onAcknowledgeRoleSeen = onAcknowledgeSpyRoleSeen,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            SpyRoundPhase.DISCUSSION -> {
                SpyDiscussionScreen(
                    snapshot = snapshot,
                    spyState = spyState,
                    onStartAccusationVote = onStartSpyAccusationVote,
                    onSubmitVoluntarySpyGuess = onSubmitSpyLocationGuess,
                    onSheriffShoot = onSheriffShoot,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            SpyRoundPhase.VOTING,
            SpyRoundPhase.FINAL_VOTING,
            SpyRoundPhase.SPY_GUESS -> {
                SpyVotingAndGuessScreen(
                    snapshot = snapshot,
                    spyState = spyState,
                    onCastVote = onCastSpyVote,
                    onSubmitLastChanceGuess = onSubmitSpyLocationGuess,
                    onSubmitMrWhiteWordGuess = onSubmitMrWhiteWordGuess,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            SpyRoundPhase.ROUND_REVEAL,
            SpyRoundPhase.MATCH_FINISHED -> {
                SpyRoundRevealAndResultsScreen(
                    snapshot = snapshot,
                    spyState = spyState,
                    onNextRound = onAdvanceSpyAfterRoundReveal,
                    onReturnToLobby = onReturnToLobby,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && dotsState != null) {
        when (dotsState.phase) {
            DotsAndBoxesPhase.PLAYING -> {
                DotsAndBoxesGameplayScreen(
                    snapshot = snapshot,
                    dbState = dotsState,
                    onClaimEdge = onClaimDotsAndBoxesEdge,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            DotsAndBoxesPhase.MATCH_FINISHED -> {
                DotsAndBoxesResultsScreen(
                    snapshot = snapshot,
                    dbState = dotsState,
                    onReturnToLobby = onReturnToLobby,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && esmState != null) {
        when (esmState.phase) {
            EsmFamilRoundPhase.WRITING,
            EsmFamilRoundPhase.LOCKED_COLLECTING -> {
                EsmFamilWritingScreen(
                    snapshot = snapshot,
                    esmState = esmState,
                    onDraftChanged = onDraftChanged,
                    onPressStop = onPressStop,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            EsmFamilRoundPhase.REVIEW_AND_SCORING -> {
                EsmFamilReviewAndScoringScreen(
                    snapshot = snapshot,
                    esmState = esmState,
                    onSetWordScore = onSetWordScore,
                    onApproveScores = onApproveScores,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            EsmFamilRoundPhase.ROUND_RESULTS,
            EsmFamilRoundPhase.MATCH_FINISHED -> {
                EsmFamilScoreboardScreen(
                    snapshot = snapshot,
                    esmState = esmState,
                    onNextRound = onNextRound,
                    onReturnToLobby = onReturnToLobby,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            else -> {
                MatchStartingPlaceholder(modifier = modifier)
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH) {
        MatchStartingPlaceholder(modifier = modifier)
    } else {
        RoomLobbyScreen(
            snapshot = snapshot,
            errorFa = uiState.effectiveErrorFa,
            statusMessageFa = uiState.statusMessageFa,
            onToggleReady = onToggleReady,
            onOpenGameSettings = onOpenEsmFamilSettings,
            onStartMatch = onStartMatch,
            onKickPlayer = onKickPlayer,
            onTransferHost = onTransferHost,
            onRequestLeaveRoom = onLeaveRoomGracefully,
            availableGames = availableGames,
            onSelectGame = onSelectLobbyGame,
            modifier = modifier
        )
    }

    // دیالوگ امنیتی SAS ۶ رقمی فارسی (بالاتر از همه صفحات نشست نمایش داده می‌شود)
    val firstPendingSas = snapshot.pendingSasVerifications.firstOrNull()
    if (firstPendingSas != null) {
        PendingSasVerificationDialog(
            pending = firstPendingSas,
            onConfirm = onConfirmPeerSas,
            onReject = onRejectPeerSas
        )
    }

    // هشدار قرمز تغییر کلید (KEY_MISMATCH) یا رد امنیتی
    val securityAlert = snapshot.lastSecurityAlert
    if (securityAlert != null) {
        KeyMismatchSecurityAlertDialog(
            alert = securityAlert,
            onDismiss = onDismissSecurityAlert
        )
    }
}

@Composable
private fun MatchStartingPlaceholder(modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("match_starting_state"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text("در حال شروع مسابقه...", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
