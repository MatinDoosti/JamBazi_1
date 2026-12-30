package com.example.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameMetadata
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.SavedGameConfigPreset
import com.example.domain.model.TableThemeOverride
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesPhase
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyRoundPhase
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmPhase
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschPhase
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimePhase
import com.example.game.sheryadetnare.ReciteJudgeOutcome
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.GridCell
import com.example.game.battleship.PlacedShip
import com.example.game.football.FootballPhase
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessPieceType
import com.example.game.tajershahr.TajerTurnPhase
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoPhase
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiPhase
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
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
import com.example.session.ContextualQuickPhrase
import com.example.session.FloatingTabletopEmote
import com.example.session.MatchAwardResolver
import com.example.session.social.BotReactionMilestone
import com.example.session.social.BotReactionTrigger
import com.example.ui.components.GameConfigPresetsCard
import com.example.ui.components.GameQuickGuideSheet
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.LocalTabletopBanterBubble
import com.example.ui.components.LocalTabletopEmotes
import com.example.ui.components.PostMatchFinalCardHoldOverlay
import com.example.ui.components.TabletopEmotesHostState
import com.example.ui.components.UnifiedPodiumFloatingTrigger
import com.example.ui.components.UnifiedVictoryPodiumOverlayModal
import com.example.ui.components.VictoryCelebrationOverlay
import com.example.ui.components.rememberLiveMonotonicClockMs
import com.example.ui.components.rememberPostMatchResultsHold
import com.example.ui.dotsandboxes.DotsAndBoxesGameplayScreen
import com.example.ui.dotsandboxes.DotsAndBoxesResultsScreen
import com.example.ui.dotsandboxes.DotsAndBoxesSettingsSheet
import com.example.ui.esmfamil.EsmFamilReviewAndScoringScreen
import com.example.ui.esmfamil.EsmFamilScoreboardScreen
import com.example.ui.esmfamil.EsmFamilSettingsSheet
import com.example.ui.esmfamil.EsmFamilWritingScreen
import com.example.ui.feedback.JamBaziSoundEffect
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.sheryadetnare.SherYadetNareGameplayScreen
import com.example.ui.battleship.BattleshipGameplayScreen
import com.example.ui.football.FootballGameplayScreen
import com.example.ui.chess.ChessGameplayScreen
import com.example.ui.tajershahr.TajerShahrGameplayScreen
import com.example.ui.stats.PartyStatsBody
import com.example.ui.haftkhabis.HaftKhabisDealingPendingScreen
import com.example.ui.haftkhabis.HaftKhabisGameplayScreen
import com.example.ui.haftkhabis.HaftKhabisResultsScreen
import com.example.ui.haftkhabis.HaftKhabisSettingsSheet
import com.example.ui.hokm.HokmDealingPendingScreen
import com.example.ui.hokm.HokmGameplayScreen
import com.example.ui.hokm.HokmResultsScreen
import com.example.ui.hokm.HokmSettingsSheet
import com.example.ui.khafashi.KhafashiGameplayScreen
import com.example.ui.khafashi.KhafashiResultsScreen
import com.example.ui.khafashi.KhafashiSettingsSheet
import com.example.ui.mafia.MafiaGameplayAndResultsScreen
import com.example.ui.mafia.MafiaSettingsSheet
import com.example.ui.mensch.MenschGameplayScreen
import com.example.ui.mensch.MenschResultsScreen
import com.example.ui.mensch.MenschSettingsSheet
import com.example.ui.pantomime.PantomimeGameplayScreen
import com.example.ui.snakesandladders.SnakesAndLaddersGameplayScreen
import com.example.ui.spy.SpyDealingPendingScreen
import com.example.ui.spy.SpyDiscussionScreen
import com.example.ui.spy.SpyRoleRevealScreen
import com.example.ui.spy.SpyRoundRevealAndResultsScreen
import com.example.ui.spy.SpySettingsSheet
import com.example.ui.spy.SpyVotingAndGuessScreen
import com.example.ui.uno.UnoDealingPendingScreen
import com.example.ui.yogi.YogiGameplayScreen
import com.example.ui.yogi.YogiResultsScreen
import com.example.ui.yogi.YogiSettingsSheet
import com.example.ui.uno.UnoGameplayScreen
import com.example.ui.uno.UnoResultsScreen
import com.example.ui.uno.UnoSettingsSheet

/**
 * مسیریاب واکنش‌گرا و یکپارچه نشست زنده (لابی چندبازی، تنظیمات هر بازی، گیم‌پلی زنده «اسم فامیل»، «نقطه و خط» و «جاسوس»، و دیالوگ‌های امنیتی SAS/KEY_MISMATCH).
 * هیچ وضعیت مرجعی در UI ساخته نمی‌شود؛ همه تصمیم‌ها مستقیماً از `uiState.liveSnapshot` خوانده می‌شوند.
 */
data class BattleshipLanActions(
    val onSubmitPlacement: (List<PlacedShip>) -> Unit = {},
    val onFireShot: (row: Int, col: Int) -> Unit = { _, _ -> },
    val onFireSalvo: (targets: List<GridCell>) -> Unit = {},
    val onUseSonar: (centerRow: Int, centerCol: Int) -> Unit = { _, _ -> },
    val onResign: () -> Unit = {}
)

data class FootballLanActions(
    val onFlickShot: (capIndex: Int, quantizedVx: Int, quantizedVy: Int) -> Unit = { _, _, _ -> },
    val onResign: () -> Unit = {}
)

data class BluffLanActions(
    val onPlayClaim: (cardIds: List<String>, claimedRank: com.example.game.carddeck.PlayingRank) -> Unit = { _, _ -> },
    val onCallBluff: () -> Unit = {},
    val onPassTurn: () -> Unit = {},
    val onAcknowledgeReveal: () -> Unit = {}
)

data class GolYaPoochLanActions(
    val onHideGol: (handIndex: Int) -> Unit = {},
    val onGuessGol: (handIndex: Int, useTakZarb: Boolean) -> Unit = { _, _ -> },
    val onEliminatePooch: (handIndex: Int) -> Unit = {},
    val onNextRound: () -> Unit = {}
)

data class DabernaLanActions(
    val onDrawNextTile: () -> Unit = {},
    val onToggleAutoDraw: (Boolean) -> Unit = {},
    val onMarkCell: (cardIndex: Int, row: Int, col: Int) -> Unit = { _, _, _ -> },
    val onClaimPrize: (com.example.game.daberna.DabernaPrizeType) -> Unit = {}
)

data class KahrobaLanActions(
    val onTakeDifferentGems: (Set<com.example.game.kahroba.KahrobaGem>) -> Unit = {},
    val onTakeTwoSameGem: (com.example.game.kahroba.KahrobaGem) -> Unit = {},
    val onReserveBoardCard: (tier: Int, slot: Int) -> Unit = { _, _ -> },
    val onReserveDeckTop: (tier: Int) -> Unit = {},
    val onPurchaseBoardCard: (tier: Int, slot: Int) -> Unit = { _, _ -> },
    val onPurchaseReservedCard: (cardId: Int) -> Unit = {},
    val onDiscardTokens: (Map<com.example.game.kahroba.KahrobaGem, Int>) -> Unit = {},
    val onSelectNoble: (nobleId: Int) -> Unit = {}
)

data class TriviaLanActions(
    val onSubmitAnswer: (questionIndex: Int, optionIndex: Int, elapsedMs: Long) -> Unit = { _, _, _ -> },
    val onUseLifeline: (com.example.game.trivia.TriviaLifeline) -> Unit = {},
    val onPickCategory: (com.example.game.trivia.TriviaCategory) -> Unit = {},
    val onAdvanceRound: () -> Unit = {},
    val onTimeout: (questionIndex: Int) -> Unit = {}
)

data class ChessLanActions(
    val onMove: (from: Int, to: Int, promotion: ChessPieceType?) -> Unit = { _, _, _ -> },
    val onResign: () -> Unit = {},
    val onOfferDraw: () -> Unit = {},
    val onAcceptDraw: () -> Unit = {},
    val onDeclineDraw: () -> Unit = {}
)

data class TajerShahrLanActions(
    val onRollDice: () -> Unit = {},
    val onBuyProperty: () -> Unit = {},
    val onSkipBuyProperty: () -> Unit = {},
    val onStartAuction: () -> Unit = {},
    val onPlaceAuctionBid: (Int) -> Unit = {},
    val onPassAuction: () -> Unit = {},
    val onProposeTrade: (String, List<Int>, List<Int>, Int, Int) -> Unit = { _, _, _, _, _ -> },
    val onAcceptTrade: () -> Unit = {},
    val onRejectTrade: () -> Unit = {},
    val onCancelTrade: () -> Unit = {},
    val onBuildHouse: (Int) -> Unit = {},
    val onSellHouse: (Int) -> Unit = {},
    val onMortgageProperty: (Int) -> Unit = {},
    val onUnmortgageProperty: (Int) -> Unit = {},
    val onPayJailFine: () -> Unit = {},
    val onUseJailFreeCard: () -> Unit = {},
    val onPayDebt: () -> Unit = {},
    val onDeclareBankruptcy: () -> Unit = {},
    val onEndTurn: () -> Unit = {}
)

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
    onSaveCurrentAsTable: ((tableNameFa: String) -> Unit)? = null,
    onApplySavedTable: ((com.example.domain.model.SavedTablePreset) -> Unit)? = null,
    onAdvanceLanTournament: () -> Unit = {},
    onStartNewLanTournament: () -> Unit = {},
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
    onSaveMafiaConfig: (MafiaConfig) -> Unit = {},
    onAcknowledgeMafiaRoleSeen: () -> Unit = {},
    onAdvanceMafiaDiscussion: () -> Unit = {},
    onCastMafiaDayVote: (PlayerId?) -> Unit = {},
    onFinishMafiaDefense: () -> Unit = {},
    onCastMafiaEliminationVote: (Boolean) -> Unit = {},
    onSubmitMafiaNightAction: (MafiaNightActionType, PlayerId?) -> Unit = { _, _ -> },
    onAdvanceMafiaMorningReport: () -> Unit = {},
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
    onSaveHokmConfig: (HokmConfig) -> Unit = {},
    onSelectHokmTrump: (PlayingSuit) -> Unit = {},
    onPlayHokmCard: (DeckSlotRef) -> Unit = {},
    onAdvanceHokmAfterHandResults: () -> Unit = {},
    onSaveMenschConfig: (MenschConfig) -> Unit = {},
    onRollMenschDice: () -> Unit = {},
    onMoveMenschPawn: (Int) -> Unit = {},
    onReplaySoloChaharBargMatch: () -> Unit = {},
    onReplaySoloMatch: (() -> Unit)? = null,
    onSaveKhafashiConfig: (KhafashiConfig) -> Unit = {},
    onStartKhafashiCountingRound: () -> Unit = {},
    onCompleteKhafashiCountStep: (Int) -> Unit = {},
    onReportKhafashiMistake: (PlayerId?) -> Unit = {},
    onConfirmKhafashiMistake: () -> Unit = {},
    onDismissKhafashiMistake: () -> Unit = {},
    onAcknowledgeKhafashiNewRule: () -> Unit = {},
    onSaveYogiConfig: (YogiConfig) -> Unit = {},
    onDrawYogiCard: () -> Unit = {},
    onConfirmYogiPoseAdopted: () -> Unit = {},
    onForfeitYogiPose: () -> Unit = {},
    onReportYogiViolation: (PlayerId) -> Unit = {},
    onConfirmYogiViolation: () -> Unit = {},
    onDismissYogiViolation: () -> Unit = {},
    onDeclareYogiSharedVictory: () -> Unit = {},
    onAssignPantomimeTeam: (PlayerId, String) -> Unit = { _, _ -> },
    onChangePantomimeTeamCount: (Int) -> Unit = {},
    onStartPantomimeMatch: () -> Unit = {},
    onSelectPantomimeCategoryAndDifficulty: (PantomimeCategory, PantomimeDifficulty) -> Unit = { _, _ -> },
    onSwapPantomimeWord: () -> Unit = {},
    onStartPantomimeActingTimer: () -> Unit = {},
    onMarkPantomimeGuessed: () -> Unit = {},
    onRecordPantomimeFoul: () -> Unit = {},
    onSkipPantomimeTurn: () -> Unit = {},
    onNextPantomimeTurn: () -> Unit = {},
    onRollSnakesAndLaddersDice: () -> Unit = {},
    onChooseSnakesAndLaddersSwapTarget: (String?) -> Unit = {},
    onUseSherYadetNareHint: () -> Unit = {},
    onSubmitSherYadetNareChoice: (Int) -> Unit = {},
    onJudgeSherYadetNareRecite: (ReciteJudgeOutcome) -> Unit = {},
    onNextSherYadetNareTurn: () -> Unit = {},
    tajerShahrActions: TajerShahrLanActions = TajerShahrLanActions(),
    chessActions: ChessLanActions = ChessLanActions(),
    battleshipActions: BattleshipLanActions = BattleshipLanActions(),
    footballActions: FootballLanActions = FootballLanActions(),
    bluffActions: BluffLanActions = BluffLanActions(),
    golYaPoochActions: GolYaPoochLanActions = GolYaPoochLanActions(),
    dabernaActions: DabernaLanActions = DabernaLanActions(),
    kahrobaActions: KahrobaLanActions = KahrobaLanActions(),
    triviaActions: TriviaLanActions = TriviaLanActions(),
    onSaveGamePreset: ((gameId: String, presetNameFa: String, schemaVersion: Int, entries: Map<String, String>) -> Unit)? = null,
    onDeleteGamePreset: ((Long) -> Unit)? = null,
    isChatSheetOpen: Boolean = false,
    unreadChatCount: Int = 0,
    onOpenChatSheet: () -> Unit = {},
    onCloseChatSheet: () -> Unit = {},
    onSendReaction: (String) -> Unit = {},
    onSendChatMessage: (String) -> Unit = {},
    onOpenPartyStatsSheet: (() -> Unit)? = null,
    onClosePartyStatsSheet: () -> Unit = {},
    onAddBotPlayer: (() -> Unit)? = null,
    onRemoveBotPlayer: ((PlayerId) -> Unit)? = null,
    onSendEmote: (String) -> Unit = {},
    inGamePreferences: InGamePreferencesUiState = InGamePreferencesUiState(),
    onAnimationSpeedSelected: (GameAnimationSpeed) -> Unit = {},
    onSoundEffectsToggled: (Boolean) -> Unit = {},
    onHapticsToggled: (Boolean) -> Unit = {},
    onTabletopAnimationsToggled: (Boolean) -> Unit = {},
    onCardBackStyleSelected: (CardBackStyle) -> Unit = {},
    onChaharBargTableStyleSelected: (ChaharBargTableStyle) -> Unit = {},
    onBotDifficultySelected: (BotDifficulty) -> Unit = {},
    onTableThemeOverrideSelected: (TableThemeOverride) -> Unit = {},
    onCardBackThemeSelected: (GlobalCardBackTheme) -> Unit = {},
    onLargeCardModeToggled: (Boolean) -> Unit = {},
    onSetBotsPaused: (Boolean) -> Unit = {},
    onDismissError: () -> Unit = {}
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
    val mafiaState = snapshot.activeMafiaState
    val codenamesState = snapshot.activeCodenamesState
    val unoState = snapshot.activeUnoState
    val hkState = snapshot.activeHaftKhabisState
    val cbState = snapshot.activeChaharBargState
    val hokmState = snapshot.activeHokmState
    val khState = snapshot.activeKhafashiState
    val ygState = snapshot.activeYogiState
    val menschState = snapshot.activeMenschState
    val pantomimeState = snapshot.activePantomimeState
    val snakesState = snapshot.activeSnakesAndLaddersState
    val sherState = snapshot.activeSherYadetNareState
    val tajerState = snapshot.activeTajerShahrState
    val chessState = snapshot.activeChessState
    val battleshipState = snapshot.activeBattleshipState
    val footballState = snapshot.activeFootballState
    val bluffState = snapshot.activeBluffState
    val triviaState = snapshot.activeTriviaState
    val golYaPoochState = snapshot.activeGolYaPoochState
    val dabernaState = snapshot.activeDabernaState
    val kahrobaState = snapshot.activeKahrobaState

    val resolvedReplaySoloMatch = onReplaySoloMatch ?: onReplaySoloChaharBargMatch
    LiveGameplayFeedbackEffect(
        snapshot = snapshot,
        errorFa = uiState.effectiveErrorFa
    )

    LaunchedEffect(uiState.effectiveErrorFa) {
        if (!uiState.effectiveErrorFa.isNullOrBlank()) {
            kotlinx.coroutines.delay(4_500L)
            onDismissError()
        }
    }

    val presetsSlot: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? =
        if (onSaveGamePreset != null && onDeleteGamePreset != null) {
            { currentEntries, onApplyEntries ->
                val targetGameId = room.settings?.selectedGameId ?: uiState.selectedGameId
                val schemaVersion = availableGames.firstOrNull { it.id == targetGameId }?.configSchemaVersion ?: 1
                GameConfigPresetsCard(
                    presets = uiState.activeGamePresets,
                    onApplyPreset = { preset: SavedGameConfigPreset -> onApplyEntries(preset.entries) },
                    onSavePreset = { presetName ->
                        onSaveGamePreset(targetGameId, presetName, schemaVersion, currentEntries)
                    },
                    onDeletePreset = onDeleteGamePreset
                )
            }
        } else {
            null
        }

    val anySettingsSheetOpen = room.phase == RoomPhase.LOBBY && (
        uiState.showMenschSettingsSheet ||
            uiState.showYogiSettingsSheet ||
            uiState.showKhafashiSettingsSheet ||
            uiState.showHokmSettingsSheet ||
            uiState.showChaharBargSettingsSheet ||
            uiState.showHaftKhabisSettingsSheet ||
            uiState.showUnoSettingsSheet ||
            uiState.showCodenamesSettingsSheet ||
            uiState.showSpySettingsSheet ||
            uiState.showMafiaSettingsSheet ||
            uiState.showDotsAndBoxesSettingsSheet ||
            uiState.showEsmFamilSettingsSheet
        )
    val isMatchFinishedNow = room.phase == RoomPhase.IN_MATCH && (
        esmState?.phase == EsmFamilRoundPhase.MATCH_FINISHED ||
            dotsState?.phase == DotsAndBoxesPhase.MATCH_FINISHED ||
            spyState?.phase == SpyRoundPhase.MATCH_FINISHED ||
            mafiaState?.phase == MafiaPhase.FINISHED ||
            codenamesState?.phase == CodenamesPhase.MATCH_FINISHED ||
            unoState?.phase == UnoPhase.MATCH_FINISHED ||
            hkState?.phase == HaftKhabisPhase.MATCH_FINISHED ||
            cbState?.phase == ChaharBargPhase.MATCH_FINISHED ||
            hokmState?.phase == HokmPhase.MATCH_FINISHED ||
            khState?.phase == KhafashiPhase.MATCH_FINISHED ||
            ygState?.phase == YogiPhase.MATCH_FINISHED ||
            menschState?.phase == MenschPhase.MATCH_OVER ||
            pantomimeState?.phase == PantomimePhase.MATCH_FINISHED ||
            snakesState?.phase == SnakesAndLaddersPhase.MATCH_FINISHED ||
            sherState?.phase == SherYadetNarePhase.MATCH_FINISHED ||
        tajerState?.phase == TajerTurnPhase.MATCH_FINISHED ||
        chessState?.phase == ChessPhase.MATCH_FINISHED ||
        battleshipState?.phase == BattleshipPhase.MATCH_FINISHED ||
        footballState?.phase == FootballPhase.MATCH_FINISHED ||
        bluffState?.phase == com.example.game.bluff.BluffPhase.MATCH_FINISHED ||
        triviaState?.phase == com.example.game.trivia.TriviaPhase.MATCH_FINISHED ||
        golYaPoochState?.phase == com.example.game.golyapooch.GolYaPoochPhase.MATCH_FINISHED ||
        dabernaState?.phase == com.example.game.daberna.DabernaPhase.MATCH_FINISHED ||
        kahrobaState?.phase == com.example.game.kahroba.KahrobaPhase.MATCH_FINISHED
        )

    var isQuickSettingsOpen by remember { mutableStateOf(false) }
    var isRulesGuideOpen by remember { mutableStateOf(false) }
    var isQuickGuideOpen by remember { mutableStateOf(false) }

    val isSoloAiMode = snapshot.isSoloAiSession ||
        (room.activeParticipants.size >= 2 &&
            room.activeParticipants.count { !com.example.game.bot.BotPlayerCatalog.isBotPlayerId(it.playerId) } == 1 &&
            snapshot.listeningEndpoint?.advertisedHost == "127.0.0.1")

    // Pause Solo-AI bot turns whenever any modal/sheet is open so bots never play in the background!
    val botsShouldPause = isQuickSettingsOpen || isRulesGuideOpen || isQuickGuideOpen || isChatSheetOpen || anySettingsSheetOpen
    LaunchedEffect(botsShouldPause) {
        onSetBotsPaused(botsShouldPause)
    }

    val effectiveReturnToLobby: () -> Unit = if (isSoloAiMode) onLeaveRoomGracefully else onReturnToLobby
    val effectiveRematchAction: () -> Unit =
        if (isSoloAiMode) resolvedReplaySoloMatch else onReturnToLobby

    val resolvedGameId = snapshot.activeGameId ?: room.settings?.selectedGameId.orEmpty()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val podiumPayload = remember(snapshot, isMatchFinishedNow) {
        if (isMatchFinishedNow) MatchAwardResolver.extractPodiumPayload(snapshot) else null
    }
    var showUnifiedPodiumModal by remember(resolvedGameId, room.completedMatchCount) { mutableStateOf(false) }
    var localBanterBubble by remember(resolvedGameId) { mutableStateOf<FloatingTabletopEmote?>(null) }
    val botReactionTrigger = remember(resolvedGameId) { BotReactionTrigger() }
    LaunchedEffect(isMatchFinishedNow) {
        if (!isMatchFinishedNow) {
            showUnifiedPodiumModal = false
            return@LaunchedEffect
        }
        if (isSoloAiMode && podiumPayload != null) {
            val botEntry = podiumPayload.entries.firstOrNull { it.isBot }
            if (botEntry != null) {
                val botWon = botEntry.rank == 1
                val bubble = botReactionTrigger.maybeCreateBubble(
                    gameId = podiumPayload.gameId,
                    botPlayerId = botEntry.playerId,
                    botDisplayName = botEntry.displayNameFa,
                    milestone = if (botWon) BotReactionMilestone.MATCH_WON_BY_BOT else BotReactionMilestone.MATCH_LOST_BY_BOT,
                    turnOrMoveCount = 1,
                    nowMs = System.currentTimeMillis(),
                    animationsEnabled = animationsEnabled,
                    hasActiveBotBubble = localBanterBubble != null
                )
                if (bubble != null) {
                    localBanterBubble = bubble
                }
            }
        }
    }
    val showSessionChatTrigger = (room.phase == RoomPhase.LOBBY || room.phase == RoomPhase.IN_MATCH) && !anySettingsSheetOpen
    val chatActionSlot: (@Composable () -> Unit)? = if (showSessionChatTrigger) {
        {
            SessionChatTriggerPill(
                unreadCount = unreadChatCount,
                onClick = onOpenChatSheet
            )
        }
    } else {
        null
    }
    val utilityHudSlot: (@Composable () -> Unit)? = if (room.phase == RoomPhase.IN_MATCH && !anySettingsSheetOpen) {
        {
            InGameHudUtilityIcons(
                onOpenRules = { isRulesGuideOpen = true },
                onOpenQuickSettings = { isQuickSettingsOpen = true },
                compact = true
            )
        }
    } else {
        null
    }
    val effectiveHapticsEnabled = inGamePreferences.hapticsEnabled &&
        (LocalJamBaziFeedback.current?.hapticsEnabled != false)

    CompositionLocalProvider(
        LocalSessionChatAction provides chatActionSlot,
        LocalSessionErrorDismissAction provides onDismissError,
        LocalInGameUtilityHudActions provides utilityHudSlot,
        LocalTabletopHapticsEnabled provides effectiveHapticsEnabled,
        LocalTabletopEmotes provides TabletopEmotesHostState(
            activeEmotes = snapshot.activeEmotes,
            onSendEmote = onSendEmote
        )
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
    if (uiState.showMenschSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            MenschConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { MenschConfig() }
        }
        MenschSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveMenschConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier,
            presetsSection = presetsSlot
        )
    } else if (uiState.showYogiSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            YogiConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { YogiConfig() }
        }
        YogiSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveYogiConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier,
            presetsSection = presetsSlot
        )
    } else if (uiState.showKhafashiSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            KhafashiConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { KhafashiConfig() }
        }
        KhafashiSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveKhafashiConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier,
            presetsSection = presetsSlot
        )
    } else if (uiState.showHokmSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            HokmConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { HokmConfig() }
        }
        HokmSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(2),
            onSave = onSaveHokmConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier,
            presetsSection = presetsSlot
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
            modifier = modifier,
            presetsSection = presetsSlot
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
            modifier = modifier,
            presetsSection = presetsSlot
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
            modifier = modifier,
            presetsSection = presetsSlot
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
            modifier = modifier,
            presetsSection = presetsSlot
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
            modifier = modifier,
            presetsSection = presetsSlot
        )
    } else if (uiState.showMafiaSettingsSheet && room.phase == RoomPhase.LOBBY) {
        val currentConfig = remember(room.settings?.customOptions) {
            MafiaConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                .getOrElse { MafiaConfig() }
        }
        MafiaSettingsSheet(
            initialConfig = currentConfig,
            playerCountForValidation = room.activeParticipants.size.coerceAtLeast(MafiaConstants.MIN_PLAYERS),
            onSave = onSaveMafiaConfig,
            onDismiss = onCloseEsmFamilSettings,
            modifier = modifier,
            presetsSection = presetsSlot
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
            modifier = modifier,
            presetsSection = presetsSlot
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
            modifier = modifier,
            presetsSection = presetsSlot
        )
    } else if (room.phase == RoomPhase.IN_MATCH && menschState != null) {
        when (menschState.phase) {
            MenschPhase.AWAITING_ROLL,
            MenschPhase.AWAITING_MOVE -> {
                MenschGameplayScreen(
                    snapshot = snapshot,
                    menschState = menschState,
                    onRollDice = onRollMenschDice,
                    onMovePawn = onMoveMenschPawn,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            MenschPhase.MATCH_OVER -> {
                MenschResultsScreen(
                    snapshot = snapshot,
                    menschState = menschState,
                    onReturnToLobby = effectiveReturnToLobby,
                    onReplaySoloMatch = resolvedReplaySoloMatch,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && ygState != null) {
        when (ygState.phase) {
            YogiPhase.TURN_DRAW,
            YogiPhase.POSE_ADOPT,
            YogiPhase.VIOLATION_REVIEW,
            YogiPhase.SUDDEN_DEATH_HOLD -> {
                YogiGameplayScreen(
                    snapshot = snapshot,
                    ygState = ygState,
                    errorFa = uiState.effectiveErrorFa,
                    onDrawCard = onDrawYogiCard,
                    onConfirmPoseAdopted = onConfirmYogiPoseAdopted,
                    onForfeitPose = onForfeitYogiPose,
                    onReportViolation = onReportYogiViolation,
                    onConfirmViolation = onConfirmYogiViolation,
                    onDismissViolation = onDismissYogiViolation,
                    onDeclareSharedVictory = onDeclareYogiSharedVictory,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            YogiPhase.MATCH_FINISHED -> {
                YogiResultsScreen(
                    snapshot = snapshot,
                    ygState = ygState,
                    onReturnToLobby = effectiveReturnToLobby,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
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
                    onReturnToLobby = effectiveReturnToLobby,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && pantomimeState != null) {
        val liveNowMs = rememberLiveMonotonicClockMs(snapshot.currentMonotonicMs)
        PantomimeGameplayScreen(
            state = pantomimeState,
            localPlayerId = snapshot.localPlayerId,
            isSharedDevice = false,
            logicalNowMs = liveNowMs,
            onAssignTeam = onAssignPantomimeTeam,
            onChangeTeamCount = onChangePantomimeTeamCount,
            onStartMatch = onStartPantomimeMatch,
            onSelectCategoryAndDifficulty = onSelectPantomimeCategoryAndDifficulty,
            onSwapWord = onSwapPantomimeWord,
            onStartActingTimer = onStartPantomimeActingTimer,
            onMarkGuessed = onMarkPantomimeGuessed,
            onRecordFoul = onRecordPantomimeFoul,
            onSkipTurn = onSkipPantomimeTurn,
            onNextTurn = onNextPantomimeTurn,
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && snakesState != null) {
        SnakesAndLaddersGameplayScreen(
            state = snakesState,
            localPlayerId = snapshot.localPlayerId,
            isSharedDevice = false,
            errorFa = uiState.effectiveErrorFa,
            onRollDice = onRollSnakesAndLaddersDice,
            onChooseSwapTarget = onChooseSnakesAndLaddersSwapTarget,
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && sherState != null) {
        val liveNowMs = rememberLiveMonotonicClockMs(snapshot.currentMonotonicMs)
        SherYadetNareGameplayScreen(
            state = sherState,
            logicalNowMs = liveNowMs,
            localPlayerId = snapshot.localPlayerId,
            canActThisTurn = sherState.activePlayerId == snapshot.localPlayerId,
            onUseHint = onUseSherYadetNareHint,
            onSubmitChoice = onSubmitSherYadetNareChoice,
            onJudgeRecite = onJudgeSherYadetNareRecite,
            onNextTurn = onNextSherYadetNareTurn,
            onPlayAgain = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && tajerState != null) {
        TajerShahrGameplayScreen(
            state = tajerState,
            canActNow = tajerState.actingPlayerId == snapshot.localPlayerId.value,
            onRollDice = tajerShahrActions.onRollDice,
            onBuyProperty = tajerShahrActions.onBuyProperty,
            onSkipBuyProperty = tajerShahrActions.onSkipBuyProperty,
            onStartAuction = tajerShahrActions.onStartAuction,
            onPlaceAuctionBid = tajerShahrActions.onPlaceAuctionBid,
            onPassAuction = tajerShahrActions.onPassAuction,
            onProposeTrade = tajerShahrActions.onProposeTrade,
            onAcceptTrade = tajerShahrActions.onAcceptTrade,
            onRejectTrade = tajerShahrActions.onRejectTrade,
            onCancelTrade = tajerShahrActions.onCancelTrade,
            onBuildHouse = tajerShahrActions.onBuildHouse,
            onSellHouse = tajerShahrActions.onSellHouse,
            onMortgageProperty = tajerShahrActions.onMortgageProperty,
            onUnmortgageProperty = tajerShahrActions.onUnmortgageProperty,
            onPayJailFine = tajerShahrActions.onPayJailFine,
            onUseJailFreeCard = tajerShahrActions.onUseJailFreeCard,
            onPayDebt = tajerShahrActions.onPayDebt,
            onDeclareBankruptcy = tajerShahrActions.onDeclareBankruptcy,
            onEndTurn = tajerShahrActions.onEndTurn,
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && chessState != null) {
        ChessGameplayScreen(
            state = chessState,
            localPlayerId = snapshot.localPlayerId,
            isPassAndPlay = false,
            isSoloAi = isSoloAiMode,
            soundEnabled = inGamePreferences.soundEffectsEnabled,
            onMove = chessActions.onMove,
            onResign = chessActions.onResign,
            onOfferDraw = chessActions.onOfferDraw,
            onAcceptDraw = chessActions.onAcceptDraw,
            onDeclineDraw = chessActions.onDeclineDraw,
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && battleshipState != null) {
        BattleshipGameplayScreen(
            state = battleshipState,
            localPlayerId = snapshot.localPlayerId,
            isPassAndPlay = false,
            isSoloAi = isSoloAiMode,
            soundEnabled = inGamePreferences.soundEffectsEnabled,
            onSubmitPlacement = battleshipActions.onSubmitPlacement,
            onFireShot = battleshipActions.onFireShot,
            onFireSalvo = battleshipActions.onFireSalvo,
            onUseSonar = battleshipActions.onUseSonar,
            onResign = battleshipActions.onResign,
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && footballState != null) {
        FootballGameplayScreen(
            state = footballState,
            localPlayerId = snapshot.localPlayerId,
            isPassAndPlay = false,
            isSoloAi = isSoloAiMode,
            soundEnabled = inGamePreferences.soundEffectsEnabled,
            onFlickShot = footballActions.onFlickShot,
            onResign = footballActions.onResign,
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && golYaPoochState != null) {
        com.example.ui.golyapooch.GolYaPoochGameplayScreen(
            state = golYaPoochState.redactedForViewer(snapshot.localPlayerId),
            viewerPlayerId = snapshot.localPlayerId,
            onHideGol = golYaPoochActions.onHideGol,
            onGuessGol = golYaPoochActions.onGuessGol,
            onEliminatePooch = golYaPoochActions.onEliminatePooch,
            onNextRound = golYaPoochActions.onNextRound,
            onOpenGuide = { isQuickGuideOpen = true },
            onOpenQuickSettings = { isQuickSettingsOpen = true },
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && dabernaState != null) {
        com.example.ui.daberna.DabernaGameplayScreen(
            state = dabernaState,
            viewerPlayerId = snapshot.localPlayerId,
            isHotseatMultiPlayer = false,
            canControlDraw = room.humanHostPlayerId == null || room.humanHostPlayerId == snapshot.localPlayerId,
            onDrawNextTile = dabernaActions.onDrawNextTile,
            onToggleAutoDraw = dabernaActions.onToggleAutoDraw,
            onMarkCell = { _, cardIdx, r, c -> dabernaActions.onMarkCell(cardIdx, r, c) },
            onClaimPrize = { _, prize -> dabernaActions.onClaimPrize(prize) },
            onOpenGuide = { isQuickGuideOpen = true },
            onOpenQuickSettings = { isQuickSettingsOpen = true },
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && kahrobaState != null) {
        com.example.ui.kahroba.KahrobaGameplayScreen(
            state = kahrobaState,
            viewerPlayerId = snapshot.localPlayerId,
            isHotseatMultiPlayer = false,
            soundEffectsEnabled = inGamePreferences.soundEffectsEnabled,
            onTakeDifferentGems = kahrobaActions.onTakeDifferentGems,
            onTakeTwoSameGem = kahrobaActions.onTakeTwoSameGem,
            onReserveBoardCard = kahrobaActions.onReserveBoardCard,
            onReserveDeckTop = kahrobaActions.onReserveDeckTop,
            onPurchaseBoardCard = kahrobaActions.onPurchaseBoardCard,
            onPurchaseReservedCard = kahrobaActions.onPurchaseReservedCard,
            onDiscardTokens = kahrobaActions.onDiscardTokens,
            onSelectNoble = kahrobaActions.onSelectNoble,
            onOpenGuide = { isQuickGuideOpen = true },
            onOpenQuickSettings = { isQuickSettingsOpen = true },
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && bluffState != null) {
        com.example.ui.bluff.BluffGameplayScreen(
            state = bluffState,
            viewerPlayerId = snapshot.localPlayerId,
            onPlayClaim = bluffActions.onPlayClaim,
            onCallBluff = bluffActions.onCallBluff,
            onPassTurn = bluffActions.onPassTurn,
            onAcknowledgeReveal = bluffActions.onAcknowledgeReveal,
            onOpenGuide = { isQuickGuideOpen = true },
            onOpenQuickSettings = { isQuickSettingsOpen = true },
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && triviaState != null) {
        com.example.ui.trivia.TriviaGameplayScreen(
            state = triviaState,
            viewerPlayerId = snapshot.localPlayerId,
            answeredPlayerCount = triviaState.submittedPlayerIds.size.coerceAtLeast(triviaState.currentAnswers.size),
            answeredPlayerIds = triviaState.submittedPlayerIds.ifEmpty { triviaState.currentAnswers.keys },
            onSubmitAnswer = triviaActions.onSubmitAnswer,
            onUseLifeline = triviaActions.onUseLifeline,
            onPickCategory = triviaActions.onPickCategory,
            onAdvanceRound = triviaActions.onAdvanceRound,
            onTimeout = triviaActions.onTimeout,
            onRematch = effectiveRematchAction,
            onExit = onLeaveRoomGracefully,
            modifier = modifier
        )
    } else if (room.phase == RoomPhase.IN_MATCH && hokmState != null) {
        val holdDurationMs = com.example.ui.motion.GamePacingConfig.globalSpeedPercent?.let {
            com.example.ui.motion.GamePacingConfig.scaleDelayMs(2_800L, it)
        } ?: when (LocalGameAnimationSpeed.current) {
            GameAnimationSpeed.SLOW -> 3_600L
            GameAnimationSpeed.NORMAL -> 2_800L
            GameAnimationSpeed.FAST -> 2_000L
        }
        val isHokmFinished = hokmState.phase == HokmPhase.HAND_RESULTS ||
            hokmState.phase == HokmPhase.MATCH_FINISHED
        val hokmHold = rememberPostMatchResultsHold(
            matchKey = "hokm:${hokmState.matchId}:h${hokmState.handIndex}",
            isFinished = isHokmFinished,
            holdDurationMs = holdDurationMs
        )
        when {
            hokmState.phase == HokmPhase.HAND_DEAL_PENDING -> {
                HokmDealingPendingScreen(
                    hokmState = hokmState,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            !isHokmFinished || hokmHold.showFinalTableHold -> {
                Box(modifier = modifier.fillMaxSize()) {
                    HokmGameplayScreen(
                        snapshot = snapshot,
                        hokmState = hokmState,
                        errorFa = uiState.effectiveErrorFa,
                        onSelectTrumpSuit = onSelectHokmTrump,
                        onPlayCard = onPlayHokmCard,
                        onProposeEarlyTermination = onProposeEarlyTermination,
                        onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                        onRequestLeaveRoom = onLeaveRoomGracefully,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (hokmHold.showFinalTableHold) {
                        PostMatchFinalCardHoldOverlay(
                            onSkipHold = hokmHold.skipHold,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                        )
                    }
                }
            }
            else -> {
                HokmResultsScreen(
                    snapshot = snapshot,
                    hokmState = hokmState,
                    onAdvanceNextHand = onAdvanceHokmAfterHandResults,
                    onReturnToLobby = effectiveReturnToLobby,
                    onReplaySoloMatch = resolvedReplaySoloMatch,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && cbState != null) {
        val holdDurationMs = com.example.ui.motion.GamePacingConfig.globalSpeedPercent?.let {
            com.example.ui.motion.GamePacingConfig.scaleDelayMs(2_800L, it)
        } ?: when (LocalGameAnimationSpeed.current) {
            GameAnimationSpeed.SLOW -> 3_600L
            GameAnimationSpeed.NORMAL -> 2_800L
            GameAnimationSpeed.FAST -> 2_000L
        }
        val isCbFinished = cbState.phase == ChaharBargPhase.HAND_RESULTS ||
            cbState.phase == ChaharBargPhase.MATCH_FINISHED
        val cbHold = rememberPostMatchResultsHold(
            matchKey = "cb:${cbState.matchId}:h${cbState.handIndex}",
            isFinished = isCbFinished,
            holdDurationMs = holdDurationMs
        )
        when {
            cbState.phase == ChaharBargPhase.HAND_DEAL_PENDING -> {
                ChaharBargDealingPendingScreen(
                    cbState = cbState,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            !isCbFinished || cbHold.showFinalTableHold -> {
                Box(modifier = modifier.fillMaxSize()) {
                    ChaharBargGameplayScreen(
                        snapshot = snapshot,
                        cbState = cbState,
                        errorFa = uiState.effectiveErrorFa,
                        onExposeRoubazCard = onExposeChaharBargRoubazCard,
                        onPlayCard = onPlayChaharBargCard,
                        onProposeEarlyTermination = onProposeEarlyTermination,
                        onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                        onRequestLeaveRoom = onLeaveRoomGracefully,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (cbHold.showFinalTableHold) {
                        PostMatchFinalCardHoldOverlay(
                            onSkipHold = cbHold.skipHold,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                        )
                    }
                }
            }
            else -> {
                ChaharBargResultsScreen(
                    snapshot = snapshot,
                    cbState = cbState,
                    onAdvanceNextHand = onAdvanceChaharBargAfterHandResults,
                    onReturnToLobby = effectiveReturnToLobby,
                    onReplaySoloMatch = resolvedReplaySoloMatch,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && hkState != null) {
        val holdDurationMs = com.example.ui.motion.GamePacingConfig.globalSpeedPercent?.let {
            com.example.ui.motion.GamePacingConfig.scaleDelayMs(2_800L, it)
        } ?: when (LocalGameAnimationSpeed.current) {
            GameAnimationSpeed.SLOW -> 3_600L
            GameAnimationSpeed.NORMAL -> 2_800L
            GameAnimationSpeed.FAST -> 2_000L
        }
        val isHkFinished = hkState.phase == HaftKhabisPhase.ROUND_RESULTS ||
            hkState.phase == HaftKhabisPhase.MATCH_FINISHED
        val hkHold = rememberPostMatchResultsHold(
            matchKey = "hk:${hkState.matchId}:r${hkState.roundIndex}",
            isFinished = isHkFinished,
            holdDurationMs = holdDurationMs
        )
        when {
            hkState.phase == HaftKhabisPhase.DEALING_PENDING -> {
                HaftKhabisDealingPendingScreen(
                    hkState = hkState,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            !isHkFinished || hkHold.showFinalTableHold -> {
                Box(modifier = modifier.fillMaxSize()) {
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
                        modifier = Modifier.fillMaxSize()
                    )
                    if (hkHold.showFinalTableHold) {
                        PostMatchFinalCardHoldOverlay(
                            onSkipHold = hkHold.skipHold,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                        )
                    }
                }
            }
            else -> {
                HaftKhabisResultsScreen(
                    snapshot = snapshot,
                    hkState = hkState,
                    onAdvanceNextRound = onAdvanceHaftKhabisAfterRoundResults,
                    onReturnToLobby = effectiveReturnToLobby,
                    onReplaySoloMatch = resolvedReplaySoloMatch,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && unoState != null) {
        val holdDurationMs = com.example.ui.motion.GamePacingConfig.globalSpeedPercent?.let {
            com.example.ui.motion.GamePacingConfig.scaleDelayMs(2_800L, it)
        } ?: when (LocalGameAnimationSpeed.current) {
            GameAnimationSpeed.SLOW -> 3_600L
            GameAnimationSpeed.NORMAL -> 2_800L
            GameAnimationSpeed.FAST -> 2_000L
        }
        val isUnoFinished = unoState.phase == UnoPhase.ROUND_RESULTS ||
            unoState.phase == UnoPhase.MATCH_FINISHED
        val unoHold = rememberPostMatchResultsHold(
            matchKey = "uno:${unoState.matchId}:r${unoState.roundIndex}",
            isFinished = isUnoFinished,
            holdDurationMs = holdDurationMs
        )
        when {
            unoState.phase == UnoPhase.DEALING_PENDING -> {
                UnoDealingPendingScreen(
                    unoState = unoState,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
            !isUnoFinished || unoHold.showFinalTableHold -> {
                Box(modifier = modifier.fillMaxSize()) {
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
                        modifier = Modifier.fillMaxSize()
                    )
                    if (unoHold.showFinalTableHold) {
                        PostMatchFinalCardHoldOverlay(
                            onSkipHold = unoHold.skipHold,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                        )
                    }
                }
            }
            else -> {
                UnoResultsScreen(
                    snapshot = snapshot,
                    unoState = unoState,
                    onAdvanceNextRound = onAdvanceUnoAfterRoundResults,
                    onReturnToLobby = effectiveReturnToLobby,
                    onReplaySoloMatch = resolvedReplaySoloMatch,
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
                    onReturnToLobby = effectiveReturnToLobby,
                    onProposeEarlyTermination = onProposeEarlyTermination,
                    onCastEarlyTerminationVote = onCastEarlyTerminationVote,
                    onRequestLeaveRoom = onLeaveRoomGracefully,
                    modifier = modifier
                )
            }
        }
    } else if (room.phase == RoomPhase.IN_MATCH && mafiaState != null) {
        MafiaGameplayAndResultsScreen(
            snapshot = snapshot,
            mafiaState = mafiaState,
            onAcknowledgeRoleSeen = onAcknowledgeMafiaRoleSeen,
            onAdvanceDiscussion = onAdvanceMafiaDiscussion,
            onCastDayVote = onCastMafiaDayVote,
            onFinishDefense = onFinishMafiaDefense,
            onCastEliminationVote = onCastMafiaEliminationVote,
            onSubmitNightAction = onSubmitMafiaNightAction,
            onAdvanceMorningReport = onAdvanceMafiaMorningReport,
            onReturnToLobby = effectiveReturnToLobby,
            onProposeEarlyTermination = onProposeEarlyTermination,
            onCastEarlyTerminationVote = onCastEarlyTerminationVote,
            onRequestLeaveRoom = onLeaveRoomGracefully,
            modifier = modifier
        )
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
                    onReturnToLobby = effectiveReturnToLobby,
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
                    onReturnToLobby = effectiveReturnToLobby,
                    onReplaySoloMatch = resolvedReplaySoloMatch,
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
                    onReturnToLobby = effectiveReturnToLobby,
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
    } else if (isSoloAiMode) {
        // Zero LAN lobby flash on Solo-AI launch or exit: show sleek parlor table-setup screen directly
        SoloMatchLaunchingScreen(
            gameTitleFa = availableGames.firstOrNull { it.id == resolvedGameId }?.titleFa,
            onCancelToHome = onLeaveRoomGracefully,
            modifier = modifier
        )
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
            onOpenPartyStats = onOpenPartyStatsSheet,
            onAddBotPlayer = onAddBotPlayer,
            onRemoveBotPlayer = onRemoveBotPlayer,
            botDifficulty = inGamePreferences.botDifficulty,
            onBotDifficultySelected = onBotDifficultySelected,
            onOpenQuickSettings = { isQuickSettingsOpen = true },
            savedTables = uiState.allSavedTables,
            onSaveCurrentAsTable = onSaveCurrentAsTable,
            onApplySavedTable = onApplySavedTable,
            onAdvanceLanTournament = onAdvanceLanTournament,
            onStartNewLanTournament = onStartNewLanTournament,
            onNavigateHomeFromTournament = onLeaveRoomGracefully,
            modifier = modifier
        )
    }

    if (showSessionChatTrigger) {
        FloatingReactionsOverlay(
            reactions = snapshot.activeReactions,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 136.dp)
        )
    }

    VictoryCelebrationOverlay(visible = isMatchFinishedNow)

    UnifiedPodiumFloatingTrigger(
        visible = podiumPayload != null && !showUnifiedPodiumModal,
        onClick = { showUnifiedPodiumModal = true }
    )

    LocalTabletopBanterBubble(
        bubble = localBanterBubble,
        onExpired = { localBanterBubble = null }
    )

    if (showUnifiedPodiumModal && podiumPayload != null) {
        val activeLanTour = snapshot.activeLanTournament
        val canManageLanTour = when (room.mode) {
            RoomGovernanceMode.PLAYER_HOST -> room.humanHostPlayerId == snapshot.localPlayerId
            RoomGovernanceMode.HOSTLESS_READY_LOCK ->
                snapshot.technicalRaftLeaderId?.value == snapshot.localPeerId.value || snapshot.verifiedPeers.isEmpty()
        }
        UnifiedVictoryPodiumOverlayModal(
            payload = podiumPayload,
            returnButtonLabelFa = if (isSoloAiMode) "بازگشت به خانه" else "بازگشت به لابی",
            onRematch = if (activeLanTour != null) null else effectiveRematchAction,
            onReturnToLobby = effectiveReturnToLobby,
            onDismiss = { showUnifiedPodiumModal = false },
            extraFooterContent = activeLanTour?.let { tour ->
                {
                    com.example.ui.tournament.LanTournamentPostMatchCard(
                        tournament = tour,
                        roomParticipants = room.participants.values,
                        availableGames = availableGames,
                        canManageTournament = canManageLanTour,
                        onAdvanceNextGame = {
                            showUnifiedPodiumModal = false
                            onAdvanceLanTournament()
                        },
                        onStartNewTournamentInRoom = {
                            showUnifiedPodiumModal = false
                            onStartNewLanTournament()
                        },
                        onNavigateHome = {
                            showUnifiedPodiumModal = false
                            onLeaveRoomGracefully()
                        }
                    )
                }
            }
        )
    }
    }
    }

    if (isChatSheetOpen) {
        SessionChatAndReactionsSheet(
            chatMessages = snapshot.chatMessages,
            localPlayerId = snapshot.localPlayerId,
            onSendReaction = onSendReaction,
            onSendChatMessage = onSendChatMessage,
            isSoloMode = isSoloAiMode,
            gameId = resolvedGameId,
            onSendQuickPhrase = { phrase: ContextualQuickPhrase ->
                if (isSoloAiMode) {
                    localBanterBubble = FloatingTabletopEmote(
                        id = "local-phrase-${phrase.id}-${System.currentTimeMillis()}",
                        senderPlayerId = snapshot.localPlayerId,
                        senderDisplayName = snapshot.localDisplayName.ifBlank { "شما" },
                        emoteId = phrase.id,
                        emoji = phrase.emoji,
                        phraseFa = phrase.textFa,
                        receivedAtMonotonicMs = System.currentTimeMillis()
                    )
                } else {
                    onSendChatMessage(phrase.wireTextFa)
                }
            },
            onDismiss = onCloseChatSheet
        )
    }

    if (uiState.isPartyStatsSheetOpen) {
        LobbyPartyStatsModalSheet(
            matches = uiState.partyMatches,
            onDismiss = onClosePartyStatsSheet
        )
    }

    if (isQuickSettingsOpen) {
        InGameQuickSettingsSheet(
            gameId = resolvedGameId,
            prefs = inGamePreferences,
            onAnimationSpeedSelected = onAnimationSpeedSelected,
            onSoundEffectsToggled = onSoundEffectsToggled,
            onHapticsToggled = onHapticsToggled,
            onTabletopAnimationsToggled = onTabletopAnimationsToggled,
            onCardBackStyleSelected = onCardBackStyleSelected,
            onChaharBargTableStyleSelected = onChaharBargTableStyleSelected,
            showBotDifficulty = true,
            onBotDifficultySelected = onBotDifficultySelected,
            onTableThemeOverrideSelected = onTableThemeOverrideSelected,
            onCardBackThemeSelected = onCardBackThemeSelected,
            onLargeCardModeToggled = onLargeCardModeToggled,
            onOpenQuickGuide = if (resolvedGameId.isNotBlank()) {
                {
                    isQuickSettingsOpen = false
                    isQuickGuideOpen = true
                }
            } else {
                null
            },
            onDismiss = { isQuickSettingsOpen = false }
        )
    }

    if (isRulesGuideOpen) {
        InGameRulesGuideSheet(
            snapshot = snapshot,
            onDismiss = { isRulesGuideOpen = false }
        )
    }

    if (isQuickGuideOpen && resolvedGameId.isNotBlank()) {
        GameQuickGuideSheet(
            gameId = resolvedGameId,
            onDismiss = { isQuickGuideOpen = false }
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
private fun LiveGameplayFeedbackEffect(
    snapshot: com.example.session.LiveSessionUiSnapshot,
    errorFa: String?
) {
    val feedback = LocalJamBaziFeedback.current
    val haptics = rememberTabletopHaptics()
    val view = LocalView.current
    val localId = snapshot.localPlayerId
    val roomPhase = snapshot.roomState.phase

    val isMatchFinished = snapshot.activeEsmFamilState?.phase == EsmFamilRoundPhase.MATCH_FINISHED ||
        snapshot.activeDotsAndBoxesState?.phase == DotsAndBoxesPhase.MATCH_FINISHED ||
        snapshot.activeSpyState?.phase == SpyRoundPhase.MATCH_FINISHED ||
        snapshot.activeCodenamesState?.phase == CodenamesPhase.MATCH_FINISHED ||
        snapshot.activeUnoState?.phase == UnoPhase.MATCH_FINISHED ||
        snapshot.activeHaftKhabisState?.phase == HaftKhabisPhase.MATCH_FINISHED ||
        snapshot.activeChaharBargState?.phase == ChaharBargPhase.MATCH_FINISHED ||
        snapshot.activeHokmState?.phase == HokmPhase.MATCH_FINISHED ||
        snapshot.activeKhafashiState?.phase == KhafashiPhase.MATCH_FINISHED ||
        snapshot.activeYogiState?.phase == YogiPhase.MATCH_FINISHED ||
        snapshot.activeMenschState?.phase == MenschPhase.MATCH_OVER

    val isPenaltyActive = snapshot.activeYogiState?.phase == YogiPhase.VIOLATION_REVIEW ||
        snapshot.activeKhafashiState?.phase == KhafashiPhase.MISTAKE_REVIEW ||
        !errorFa.isNullOrBlank()

    val isLocalTurn = (snapshot.activeDotsAndBoxesState?.let {
        it.phase == DotsAndBoxesPhase.PLAYING && it.currentTurnPlayerId == localId
    } == true) || (snapshot.activeUnoState?.let {
        it.phase == UnoPhase.PLAYING && it.currentTurnPlayerId == localId
    } == true) || (snapshot.activeHaftKhabisState?.let {
        it.phase == HaftKhabisPhase.PLAYING && it.currentTurnPlayerId == localId
    } == true) || (snapshot.activeChaharBargState?.let {
        it.phase == ChaharBargPhase.PLAYING && it.currentTurnPlayerId == localId
    } == true) || (snapshot.activeHokmState?.let {
        (it.phase == HokmPhase.PLAYING && it.currentTurnPlayerId == localId) ||
            (it.phase == HokmPhase.TRUMP_SELECTION && it.hakemPlayerId == localId)
    } == true) || (snapshot.activeKhafashiState?.let {
        it.phase == KhafashiPhase.COUNTING && it.currentTurnPlayerId == localId
    } == true) || (snapshot.activeYogiState?.let {
        (it.phase == YogiPhase.TURN_DRAW || it.phase == YogiPhase.POSE_ADOPT) && it.currentTurnPlayerId == localId
    } == true) || (snapshot.activeMenschState?.let {
        it.phase != MenschPhase.MATCH_OVER && it.currentTurnPlayerId == localId
    } == true)

    val moveStamp: Long = when {
        roomPhase != RoomPhase.IN_MATCH -> 0L
        snapshot.activeUnoState != null -> snapshot.activeUnoState.lastEventLogicalMs
        snapshot.activeHaftKhabisState != null -> snapshot.activeHaftKhabisState.lastEventLogicalMs
        snapshot.activeChaharBargState != null -> snapshot.activeChaharBargState.lastEventLogicalMs
        snapshot.activeHokmState != null -> snapshot.activeHokmState.lastEventLogicalMs
        snapshot.activeYogiState != null -> snapshot.activeYogiState.turnSequenceNumber
        snapshot.activeKhafashiState != null -> snapshot.activeKhafashiState.turnSequenceNumber
        snapshot.activeDotsAndBoxesState != null -> snapshot.activeDotsAndBoxesState.turnSequenceNumber
        snapshot.activeMenschState != null -> snapshot.activeMenschState.turnSequenceNumber
        else -> 0L
    }

    val cbCapturedTotal = snapshot.activeChaharBargState?.capturedCardsByScorer?.values?.sumOf { it.size } ?: 0
    val cbSurStamp = snapshot.activeChaharBargState?.lastSurEvent?.let {
        "${it.waveIndex}:${it.turnCounter}:${it.pointsAwarded}:${it.isJackSur}"
    }
    val hokmTricksCount = snapshot.activeHokmState?.completedTricksCount ?: 0
    val hokmKotStamp = snapshot.activeHokmState?.completedHands?.lastOrNull()?.let {
        if (it.isKot || it.isHakemKot) "${it.handIndex}:${it.isKot}:${it.isHakemKot}" else null
    }
    val unoShoutCount = snapshot.activeUnoState?.unoCalledPlayers?.size ?: 0
    val unoPendingDraw = snapshot.activeUnoState?.pendingDrawCount ?: 0
    val hkShoutCount = snapshot.activeHaftKhabisState?.singleCardCalledPlayers?.size ?: 0
    val hkPendingDraw = snapshot.activeHaftKhabisState?.pendingDrawCount ?: 0
    val dbCapturedBoxesCount = snapshot.activeDotsAndBoxesState?.lastCompletedBoxes?.size ?: 0
    val dbMoveCount = snapshot.activeDotsAndBoxesState?.moveCount ?: 0
    val menschRollCounter = snapshot.activeMenschState?.rollCounter ?: 0L
    val menschEventSeq = snapshot.activeMenschState?.lastMoveEvent?.eventSeq ?: 0L
    val menschCaptured = snapshot.activeMenschState?.lastMoveEvent?.capturedPlayerId != null
    val menschFinishedPawn = snapshot.activeMenschState?.lastMoveEvent?.enteredFinishLane == true
    val menschPawnMoved = snapshot.activeMenschState?.lastMoveEvent?.pawnIndex != null

    var initialized by remember { mutableStateOf(false) }
    var prevFinished by remember { mutableStateOf(isMatchFinished) }
    var prevPenalty by remember { mutableStateOf(isPenaltyActive) }
    var prevLocalTurn by remember { mutableStateOf(isLocalTurn) }
    var prevMoveStamp by remember { mutableStateOf(moveStamp) }
    var prevCbCapturedTotal by remember { mutableStateOf(cbCapturedTotal) }
    var prevCbSurStamp by remember { mutableStateOf(cbSurStamp) }
    var prevHokmTricksCount by remember { mutableStateOf(hokmTricksCount) }
    var prevHokmKotStamp by remember { mutableStateOf(hokmKotStamp) }
    var prevUnoShoutCount by remember { mutableStateOf(unoShoutCount) }
    var prevUnoPendingDraw by remember { mutableStateOf(unoPendingDraw) }
    var prevHkShoutCount by remember { mutableStateOf(hkShoutCount) }
    var prevHkPendingDraw by remember { mutableStateOf(hkPendingDraw) }
    var prevDbMoveCount by remember { mutableStateOf(dbMoveCount) }
    var prevMenschRollCounter by remember { mutableStateOf(menschRollCounter) }
    var prevMenschEventSeq by remember { mutableStateOf(menschEventSeq) }
    var prevLastSocialId by remember {
        mutableStateOf(
            snapshot.activeEmotes.lastOrNull()?.id
                ?: snapshot.activeReactions.lastOrNull()?.id
                ?: snapshot.chatMessages.lastOrNull()?.id
        )
    }
    val latestSocialId = snapshot.activeEmotes.lastOrNull()?.id
        ?: snapshot.activeReactions.lastOrNull()?.id
        ?: snapshot.chatMessages.lastOrNull()?.id
    val latestSocialIsRemote = snapshot.activeEmotes.lastOrNull()?.let { it.senderPlayerId != localId }
        ?: snapshot.activeReactions.lastOrNull()?.let { it.senderPlayerId != localId }
        ?: snapshot.chatMessages.lastOrNull()?.let { !it.isLocal && it.senderPlayerId != localId }
        ?: false

    LaunchedEffect(
        isMatchFinished,
        isPenaltyActive,
        isLocalTurn,
        moveStamp,
        roomPhase,
        latestSocialId,
        cbCapturedTotal,
        cbSurStamp,
        hokmTricksCount,
        hokmKotStamp,
        unoShoutCount,
        unoPendingDraw,
        hkShoutCount,
        hkPendingDraw,
        dbCapturedBoxesCount,
        dbMoveCount,
        menschRollCounter,
        menschEventSeq
    ) {
        if (!initialized) {
            initialized = true
            prevFinished = isMatchFinished
            prevPenalty = isPenaltyActive
            prevLocalTurn = isLocalTurn
            prevMoveStamp = moveStamp
            prevCbCapturedTotal = cbCapturedTotal
            prevCbSurStamp = cbSurStamp
            prevHokmTricksCount = hokmTricksCount
            prevHokmKotStamp = hokmKotStamp
            prevUnoShoutCount = unoShoutCount
            prevUnoPendingDraw = unoPendingDraw
            prevHkShoutCount = hkShoutCount
            prevHkPendingDraw = hkPendingDraw
            prevDbMoveCount = dbMoveCount
            prevMenschRollCounter = menschRollCounter
            prevMenschEventSeq = menschEventSeq
            prevLastSocialId = latestSocialId
            return@LaunchedEffect
        }
        when {
            isMatchFinished && !prevFinished -> {
                feedback?.playCue(JamBaziSoundEffect.MATCH_VICTORY, view = view, strongHaptic = true)
                haptics.accentPulse()
            }
            snapshot.activeMenschState != null && menschEventSeq > prevMenschEventSeq && menschFinishedPawn -> {
                feedback?.playCue(JamBaziSoundEffect.SUR_CELEBRATION, view = view, strongHaptic = true)
                haptics.accentPulse()
            }
            snapshot.activeMenschState != null && menschEventSeq > prevMenschEventSeq && menschCaptured -> {
                feedback?.playCue(JamBaziSoundEffect.BOX_CLAIM_POP, view = view, strongHaptic = true)
                haptics.accentPulse()
            }
            snapshot.activeMenschState != null && menschRollCounter > prevMenschRollCounter -> {
                feedback?.playCue(JamBaziSoundEffect.DICE_ROLL, view = view, strongHaptic = false)
                haptics.lightTap()
            }
            snapshot.activeMenschState != null && menschEventSeq > prevMenschEventSeq && menschPawnMoved -> {
                feedback?.playCue(JamBaziSoundEffect.LINE_DRAW_TICK, view = view, strongHaptic = false)
                haptics.lightTap()
            }
            cbSurStamp != null && cbSurStamp != prevCbSurStamp -> {
                feedback?.playCue(JamBaziSoundEffect.SUR_CELEBRATION, view = view, strongHaptic = true)
                haptics.accentPulse()
            }
            hokmKotStamp != null && hokmKotStamp != prevHokmKotStamp -> {
                feedback?.playCue(JamBaziSoundEffect.SUR_CELEBRATION, view = view, strongHaptic = true)
                haptics.accentPulse()
            }
            snapshot.activeDotsAndBoxesState != null && dbCapturedBoxesCount > 0 && dbMoveCount > prevDbMoveCount -> {
                feedback?.playCue(JamBaziSoundEffect.BOX_CLAIM_POP, view = view, strongHaptic = true)
                haptics.accentPulse()
            }
            (cbCapturedTotal > prevCbCapturedTotal || hokmTricksCount > prevHokmTricksCount) && moveStamp > prevMoveStamp -> {
                feedback?.playCue(JamBaziSoundEffect.CARD_CAPTURE_SWEEP, view = view, strongHaptic = false)
                haptics.lightTap()
            }
            (snapshot.activeUnoState != null && ((unoShoutCount > prevUnoShoutCount) || (unoPendingDraw > prevUnoPendingDraw && unoPendingDraw >= 2))) ||
                (snapshot.activeHaftKhabisState != null && ((hkShoutCount > prevHkShoutCount) || (hkPendingDraw > prevHkPendingDraw && hkPendingDraw >= 2))) -> {
                feedback?.playCue(JamBaziSoundEffect.UNO_SHOUT, view = view, strongHaptic = true)
                haptics.accentPulse()
            }
            isPenaltyActive && !prevPenalty -> {
                feedback?.playCue(JamBaziSoundEffect.PENALTY, view = view, strongHaptic = true)
                haptics.accentPulse()
            }
            isLocalTurn && (!prevLocalTurn || moveStamp != prevMoveStamp) -> {
                feedback?.playCue(JamBaziSoundEffect.TURN_CHIME, view = view, strongHaptic = false)
            }
            snapshot.activeDotsAndBoxesState != null && dbMoveCount > prevDbMoveCount -> {
                feedback?.playCue(JamBaziSoundEffect.LINE_DRAW_TICK, view = view, strongHaptic = false)
            }
            moveStamp > prevMoveStamp && moveStamp > 0L -> {
                feedback?.playCue(JamBaziSoundEffect.CARD_PLAY_DROP, view = view, strongHaptic = false)
            }
            latestSocialId != null && latestSocialId != prevLastSocialId && latestSocialIsRemote -> {
                feedback?.playCue(JamBaziSoundEffect.CARD_DEAL_FLICK, view = view, strongHaptic = false)
            }
        }
        prevFinished = isMatchFinished
        prevPenalty = isPenaltyActive
        prevLocalTurn = isLocalTurn
        prevMoveStamp = moveStamp
        prevCbCapturedTotal = cbCapturedTotal
        prevCbSurStamp = cbSurStamp
        prevHokmTricksCount = hokmTricksCount
        prevHokmKotStamp = hokmKotStamp
        prevUnoShoutCount = unoShoutCount
        prevUnoPendingDraw = unoPendingDraw
        prevHkShoutCount = hkShoutCount
        prevHkPendingDraw = hkPendingDraw
        prevDbMoveCount = dbMoveCount
        prevMenschRollCounter = menschRollCounter
        prevMenschEventSeq = menschEventSeq
        prevLastSocialId = latestSocialId
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LobbyPartyStatsModalSheet(
    matches: List<com.example.domain.model.PartyMatchRecord>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("lobby_party_stats_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = "جام دورهمی و برترین‌های امشب",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            PartyStatsBody(
                matches = matches,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SoloMatchLaunchingScreen(
    gameTitleFa: String?,
    onCancelToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    com.example.ui.theme.GameTableBackground(
        theme = com.example.ui.theme.GameSurfaceTheme.ROYAL_PARLOR,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("solo_match_launching_state"),
            contentAlignment = Alignment.Center
        ) {
            com.example.ui.theme.GameParlorCard(
                modifier = Modifier.padding(28.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(
                        color = com.example.ui.theme.SaffronGoldLight,
                        strokeWidth = 3.dp
                    )
                    Text(
                        text = if (!gameTitleFa.isNullOrBlank()) {
                            "در حال چیدمان میز $gameTitleFa..."
                        } else {
                            "در حال چیدمان میز بازی..."
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = androidx.compose.ui.graphics.Color(0xFFFFF8E8),
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Text(
                        text = "در حال نشاندن ربات‌های هوشمند و بُر زدن کارت‌ها",
                        style = MaterialTheme.typography.bodySmall,
                        color = androidx.compose.ui.graphics.Color(0xFFD6E2EA)
                    )
                    OutlinedButton(onClick = onCancelToHome) {
                        Text("بازگشت به خانه", color = androidx.compose.ui.graphics.Color(0xFFFFF4D6))
                    }
                }
            }
        }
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
