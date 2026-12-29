package com.example.session

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.core.gameapi.GameRegistry
import com.example.data.local.raft.RaftLogDatabase
import com.example.data.local.raft.RoomRaftStorage
import com.example.data.security.AndroidKeyStoreIdentityStore
import com.example.domain.model.BotDifficulty
import com.example.domain.model.GameAnimationSpeed
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.hokm.HokmConfig
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mensch.MenschConfig
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.sheryadetnare.ReciteJudgeOutcome
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoConfig
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.storage.RaftStorage
import com.example.security.DeviceIdentityHandle
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.security.InMemoryPeerTrustStore
import com.example.security.PeerId
import com.example.security.PeerTrustStore
import com.example.security.PrivatePayloadSealer
import com.example.transport.AndroidNsdDiscoveryAdapter
import com.example.transport.BluetoothRfcommTransport
import com.example.transport.CompositeLanDiscoveryBackend
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.LocalNetworkAddressProvider
import com.example.transport.LocalNetworkStatus
import com.example.transport.OptionalNearbyAvailabilityProbe
import com.example.transport.PeerEndpointAddress
import com.example.transport.PermissionRequirementScope
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import com.example.transport.TransportCapabilitiesSnapshot
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import com.example.transport.relay.OnlineRelayPeerTransport
import com.example.transport.relay.RelayEndpointConfig
import com.example.transport.relay.RelayProtocolCodec
import com.example.transport.TransportMode
import com.example.transport.TransportOrchestrator
import com.example.transport.TransportPermissionChecker
import com.example.transport.TransportSelectionResult
import com.example.transport.TransportSelector
import com.example.transport.UdpLanDiscoveryBeacon
import com.example.transport.WifiDirectCapabilityAdapter
import java.security.SecureRandom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val ZERO_MONOTONIC_CLOCK: StateFlow<Long> = MutableStateFlow(0L).asStateFlow()

/**
 * درگاه یکپارچه نشست زنده برای تزریق در [com.example.ui.session.SessionViewModel]
 * (در تولید به [JamBaziSessionManager] و در آزمون‌های UI به Fake قطعی متصل می‌شود).
 */
interface SessionGateway {
    val snapshot: StateFlow<LiveSessionUiSnapshot?>
    val monotonicClockMs: StateFlow<Long>
        get() = ZERO_MONOTONIC_CLOCK
    val selectedTransportMode: StateFlow<TransportMode>
    val transportSelection: StateFlow<TransportSelectionResult>
    val localNetworkStatus: StateFlow<LocalNetworkStatus>
    val missingPermissionsForSelectedMode: StateFlow<List<String>>
    val foregroundServiceActive: StateFlow<Boolean>

    fun setTransportMode(mode: TransportMode)
    fun refreshCapabilitiesAndNetwork()

    suspend fun createRoom(
        displayName: String,
        mode: RoomGovernanceMode,
        settings: LobbySettings,
        avatarToken: String = ""
    ): Result<ListeningEndpoint>

    suspend fun startDiscovery(): Result<Unit>
    suspend fun stopDiscovery()

    suspend fun joinDiscoveredRoom(
        room: DiscoveredRoom,
        displayName: String,
        avatarToken: String = ""
    ): Result<TransportConnectionId>

    suspend fun joinByAddressOrCode(
        rawInput: String,
        displayName: String,
        avatarToken: String = ""
    ): Result<TransportConnectionId>

    suspend fun confirmPeerSas(peerId: PeerId): Result<Unit>
    suspend fun rejectPeerSas(peerId: PeerId)
    suspend fun dismissSecurityAlert()
    suspend fun clearError()

    suspend fun setReady(ready: Boolean): Result<Unit>
    suspend fun updateLobbySettings(newSettings: LobbySettings): Result<Unit>
    suspend fun kickPlayer(targetPlayerId: PlayerId): Result<Unit>
    suspend fun transferHumanHost(targetPlayerId: PlayerId): Result<Unit>
    suspend fun startGame(): Result<Unit>

    suspend fun updateLocalDraft(category: String, value: String): Boolean
    suspend fun pressStop(): Result<Unit>
    suspend fun submitWordScore(targetPlayerId: PlayerId, category: String, score: Int): Result<Unit>
    suspend fun approveScores(): Result<Unit>
    suspend fun advanceAfterRoundResults(): Result<Unit>
    suspend fun claimDotsAndBoxesEdge(edge: BoardEdge): Result<Unit> =
        Result.failure(UnsupportedOperationException("claimDotsAndBoxesEdge not implemented"))
    suspend fun acknowledgeSpyRoleSeen(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acknowledgeSpyRoleSeen not implemented"))
    suspend fun startSpyAccusationVote(accusedPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("startSpyAccusationVote not implemented"))
    suspend fun castSpyVote(suspectPlayerId: PlayerId?): Result<Unit> =
        Result.failure(UnsupportedOperationException("castSpyVote not implemented"))
    suspend fun submitSpyLocationGuess(locationId: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitSpyLocationGuess not implemented"))
    suspend fun sheriffShootSpy(targetPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("sheriffShootSpy not implemented"))
    suspend fun submitMrWhiteWordGuess(guessedWordFa: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitMrWhiteWordGuess not implemented"))
    suspend fun advanceSpyAfterRoundReveal(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceSpyAfterRoundReveal not implemented"))
    suspend fun acknowledgeMafiaRoleSeen(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acknowledgeMafiaRoleSeen not implemented"))
    suspend fun advanceMafiaDiscussion(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceMafiaDiscussion not implemented"))
    suspend fun castMafiaDayVote(targetPlayerId: PlayerId?): Result<Unit> =
        Result.failure(UnsupportedOperationException("castMafiaDayVote not implemented"))
    suspend fun finishMafiaDefense(): Result<Unit> =
        Result.failure(UnsupportedOperationException("finishMafiaDefense not implemented"))
    suspend fun castMafiaEliminationVote(eliminate: Boolean): Result<Unit> =
        Result.failure(UnsupportedOperationException("castMafiaEliminationVote not implemented"))
    suspend fun submitMafiaNightAction(
        actionType: MafiaNightActionType,
        targetPlayerId: PlayerId?
    ): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitMafiaNightAction not implemented"))
    suspend fun advanceMafiaMorningReport(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceMafiaMorningReport not implemented"))
    suspend fun assignCodenamesRole(targetPlayerId: PlayerId, role: CodenamesTeamRole): Result<Unit> =
        Result.failure(UnsupportedOperationException("assignCodenamesRole not implemented"))
    suspend fun autoAssignCodenamesTeams(): Result<Unit> =
        Result.failure(UnsupportedOperationException("autoAssignCodenamesTeams not implemented"))
    suspend fun lockCodenamesTeamsAndDeal(): Result<Unit> =
        Result.failure(UnsupportedOperationException("lockCodenamesTeamsAndDeal not implemented"))
    suspend fun submitCodenamesClue(clueWordFa: String, count: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitCodenamesClue not implemented"))
    suspend fun toggleCodenamesCardSuggestion(cardIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("toggleCodenamesCardSuggestion not implemented"))
    suspend fun confirmCodenamesCardGuess(cardIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("confirmCodenamesCardGuess not implemented"))
    suspend fun endCodenamesGuessTurn(): Result<Unit> =
        Result.failure(UnsupportedOperationException("endCodenamesGuessTurn not implemented"))
    suspend fun chooseOpeningUnoWildColor(chosenColor: UnoCardColor): Result<Unit> =
        Result.failure(UnsupportedOperationException("chooseOpeningUnoWildColor not implemented"))
    suspend fun playUnoCard(
        slotRef: DeckSlotRef,
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playUnoCard not implemented"))
    suspend fun drawUnoCard(): Result<Unit> =
        Result.failure(UnsupportedOperationException("drawUnoCard not implemented"))
    suspend fun playDrawnUnoCard(
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playDrawnUnoCard not implemented"))
    suspend fun passAfterUnoDraw(): Result<Unit> =
        Result.failure(UnsupportedOperationException("passAfterUnoDraw not implemented"))
    suspend fun acceptUnoPenalty(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acceptUnoPenalty not implemented"))
    suspend fun callUno(): Result<Unit> =
        Result.failure(UnsupportedOperationException("callUno not implemented"))
    suspend fun catchForgotUno(targetPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("catchForgotUno not implemented"))
    suspend fun challengeWildDrawFour(): Result<Unit> =
        Result.failure(UnsupportedOperationException("challengeWildDrawFour not implemented"))
    suspend fun declineWildDrawFourChallenge(): Result<Unit> =
        Result.failure(UnsupportedOperationException("declineWildDrawFourChallenge not implemented"))
    suspend fun advanceUnoAfterRoundResults(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceUnoAfterRoundResults not implemented"))
    suspend fun playUnoDiscardAll(slotRef: DeckSlotRef): Result<Unit> =
        Result.failure(UnsupportedOperationException("playUnoDiscardAll not implemented"))
    suspend fun chooseUnoColorRouletteColor(chosenColor: UnoCardColor): Result<Unit> =
        Result.failure(UnsupportedOperationException("chooseUnoColorRouletteColor not implemented"))
    suspend fun chooseOpeningHaftKhabisSuit(chosenSuit: PlayingSuit): Result<Unit> =
        Result.failure(UnsupportedOperationException("chooseOpeningHaftKhabisSuit not implemented"))
    suspend fun playHaftKhabisCard(
        slotRef: DeckSlotRef,
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playHaftKhabisCard not implemented"))
    suspend fun drawHaftKhabisCard(): Result<Unit> =
        Result.failure(UnsupportedOperationException("drawHaftKhabisCard not implemented"))
    suspend fun playDrawnHaftKhabisCard(
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playDrawnHaftKhabisCard not implemented"))
    suspend fun passAfterHaftKhabisDraw(): Result<Unit> =
        Result.failure(UnsupportedOperationException("passAfterHaftKhabisDraw not implemented"))
    suspend fun acceptHaftKhabisPenalty(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acceptHaftKhabisPenalty not implemented"))
    suspend fun callHaftKhabisSingleCard(): Result<Unit> =
        Result.failure(UnsupportedOperationException("callHaftKhabisSingleCard not implemented"))
    suspend fun catchForgotHaftKhabisSingleCard(targetPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("catchForgotHaftKhabisSingleCard not implemented"))
    suspend fun advanceHaftKhabisAfterRoundResults(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceHaftKhabisAfterRoundResults not implemented"))
    suspend fun exposeChaharBargRoubazCard(slotRef: DeckSlotRef): Result<Unit> =
        Result.failure(UnsupportedOperationException("exposeChaharBargRoubazCard not implemented"))
    suspend fun playChaharBargCard(
        slotRef: DeckSlotRef,
        capturedTableSlotRefs: List<DeckSlotRef> = emptyList()
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playChaharBargCard not implemented"))
    suspend fun advanceChaharBargAfterHandResults(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceChaharBargAfterHandResults not implemented"))
    suspend fun selectHokmTrump(trumpSuit: PlayingSuit): Result<Unit> =
        Result.failure(UnsupportedOperationException("selectHokmTrump not implemented"))
    suspend fun playHokmCard(slotRef: DeckSlotRef): Result<Unit> =
        Result.failure(UnsupportedOperationException("playHokmCard not implemented"))
    suspend fun advanceHokmAfterHandResults(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceHokmAfterHandResults not implemented"))
    suspend fun rollMenschDice(): Result<Unit> =
        Result.failure(UnsupportedOperationException("rollMenschDice not implemented"))
    suspend fun moveMenschPawn(pawnIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("moveMenschPawn not implemented"))
    suspend fun startKhafashiCountingRound(): Result<Unit> =
        Result.failure(UnsupportedOperationException("startKhafashiCountingRound not implemented"))
    suspend fun completeKhafashiCountStep(expectedStep: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("completeKhafashiCountStep not implemented"))
    suspend fun reportKhafashiMistake(accusedPlayerId: PlayerId? = null): Result<Unit> =
        Result.failure(UnsupportedOperationException("reportKhafashiMistake not implemented"))
    suspend fun confirmKhafashiMistake(): Result<Unit> =
        Result.failure(UnsupportedOperationException("confirmKhafashiMistake not implemented"))
    suspend fun dismissKhafashiMistake(): Result<Unit> =
        Result.failure(UnsupportedOperationException("dismissKhafashiMistake not implemented"))
    suspend fun acknowledgeKhafashiNewRule(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acknowledgeKhafashiNewRule not implemented"))
    suspend fun drawYogiCard(): Result<Unit> =
        Result.failure(UnsupportedOperationException("drawYogiCard not implemented"))
    suspend fun confirmYogiPoseAdopted(): Result<Unit> =
        Result.failure(UnsupportedOperationException("confirmYogiPoseAdopted not implemented"))
    suspend fun forfeitYogiPose(): Result<Unit> =
        Result.failure(UnsupportedOperationException("forfeitYogiPose not implemented"))
    suspend fun reportYogiViolation(targetPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("reportYogiViolation not implemented"))
    suspend fun confirmYogiViolation(): Result<Unit> =
        Result.failure(UnsupportedOperationException("confirmYogiViolation not implemented"))
    suspend fun dismissYogiViolation(): Result<Unit> =
        Result.failure(UnsupportedOperationException("dismissYogiViolation not implemented"))
    suspend fun declareYogiSharedVictory(): Result<Unit> =
        Result.failure(UnsupportedOperationException("declareYogiSharedVictory not implemented"))
    suspend fun assignPantomimePlayerToTeam(playerId: PlayerId, targetTeamId: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("assignPantomimePlayerToTeam not implemented"))
    suspend fun changePantomimeTeamCount(teamCount: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("changePantomimeTeamCount not implemented"))
    suspend fun startPantomimeMatch(): Result<Unit> =
        Result.failure(UnsupportedOperationException("startPantomimeMatch not implemented"))
    suspend fun selectPantomimeCategoryAndDifficulty(
        category: PantomimeCategory,
        difficulty: PantomimeDifficulty
    ): Result<Unit> =
        Result.failure(UnsupportedOperationException("selectPantomimeCategoryAndDifficulty not implemented"))
    suspend fun swapPantomimeWord(): Result<Unit> =
        Result.failure(UnsupportedOperationException("swapPantomimeWord not implemented"))
    suspend fun startPantomimeActingTimer(): Result<Unit> =
        Result.failure(UnsupportedOperationException("startPantomimeActingTimer not implemented"))
    suspend fun recordPantomimeFoul(reasonFa: String = "خطای اجرا"): Result<Unit> =
        Result.failure(UnsupportedOperationException("recordPantomimeFoul not implemented"))
    suspend fun markPantomimeWordGuessed(): Result<Unit> =
        Result.failure(UnsupportedOperationException("markPantomimeWordGuessed not implemented"))
    suspend fun skipPantomimeTurn(): Result<Unit> =
        Result.failure(UnsupportedOperationException("skipPantomimeTurn not implemented"))
    suspend fun advancePantomimeNextTurn(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advancePantomimeNextTurn not implemented"))
    suspend fun rollSnakesAndLaddersDice(): Result<Unit> =
        Result.failure(UnsupportedOperationException("rollSnakesAndLaddersDice not implemented"))
    suspend fun chooseSnakesAndLaddersSwapTarget(targetPlayerId: String?): Result<Unit> =
        Result.failure(UnsupportedOperationException("chooseSnakesAndLaddersSwapTarget not implemented"))
    suspend fun useSherYadetNareHint(): Result<Unit> =
        Result.failure(UnsupportedOperationException("useSherYadetNareHint not implemented"))
    suspend fun submitSherYadetNareChoice(optionIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitSherYadetNareChoice not implemented"))
    suspend fun judgeSherYadetNareRecite(outcome: ReciteJudgeOutcome): Result<Unit> =
        Result.failure(UnsupportedOperationException("judgeSherYadetNareRecite not implemented"))
    suspend fun advanceSherYadetNareNextTurn(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceSherYadetNareNextTurn not implemented"))
    suspend fun rollTajerShahrDice(): Result<Unit> =
        Result.failure(UnsupportedOperationException("rollTajerShahrDice not implemented"))
    suspend fun buyTajerShahrProperty(): Result<Unit> =
        Result.failure(UnsupportedOperationException("buyTajerShahrProperty not implemented"))
    suspend fun skipBuyTajerShahrProperty(): Result<Unit> =
        Result.failure(UnsupportedOperationException("skipBuyTajerShahrProperty not implemented"))
    suspend fun startTajerShahrAuction(): Result<Unit> =
        Result.failure(UnsupportedOperationException("startTajerShahrAuction not implemented"))
    suspend fun placeTajerShahrAuctionBid(amount: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("placeTajerShahrAuctionBid not implemented"))
    suspend fun passTajerShahrAuction(): Result<Unit> =
        Result.failure(UnsupportedOperationException("passTajerShahrAuction not implemented"))
    suspend fun proposeTajerShahrTrade(
        targetPlayerId: String,
        offeredTileIds: List<Int>,
        requestedTileIds: List<Int>,
        offeredCash: Int,
        requestedCash: Int
    ): Result<Unit> =
        Result.failure(UnsupportedOperationException("proposeTajerShahrTrade not implemented"))
    suspend fun acceptTajerShahrTrade(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acceptTajerShahrTrade not implemented"))
    suspend fun rejectTajerShahrTrade(): Result<Unit> =
        Result.failure(UnsupportedOperationException("rejectTajerShahrTrade not implemented"))
    suspend fun cancelTajerShahrTrade(): Result<Unit> =
        Result.failure(UnsupportedOperationException("cancelTajerShahrTrade not implemented"))
    suspend fun buildTajerShahrHouse(tileIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("buildTajerShahrHouse not implemented"))
    suspend fun sellTajerShahrHouse(tileIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("sellTajerShahrHouse not implemented"))
    suspend fun mortgageTajerShahrProperty(tileIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("mortgageTajerShahrProperty not implemented"))
    suspend fun unmortgageTajerShahrProperty(tileIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("unmortgageTajerShahrProperty not implemented"))
    suspend fun payTajerShahrJailFine(): Result<Unit> =
        Result.failure(UnsupportedOperationException("payTajerShahrJailFine not implemented"))
    suspend fun useTajerShahrJailFreeCard(): Result<Unit> =
        Result.failure(UnsupportedOperationException("useTajerShahrJailFreeCard not implemented"))
    suspend fun payTajerShahrDebt(): Result<Unit> =
        Result.failure(UnsupportedOperationException("payTajerShahrDebt not implemented"))
    suspend fun declareTajerShahrBankruptcy(): Result<Unit> =
        Result.failure(UnsupportedOperationException("declareTajerShahrBankruptcy not implemented"))
    suspend fun endTajerShahrTurn(): Result<Unit> =
        Result.failure(UnsupportedOperationException("endTajerShahrTurn not implemented"))
    suspend fun makeChessMove(
        from: Int,
        to: Int,
        promotion: com.example.game.chess.ChessPieceType? = null
    ): Result<Unit> =
        Result.failure(UnsupportedOperationException("makeChessMove not implemented"))
    suspend fun resignChess(): Result<Unit> =
        Result.failure(UnsupportedOperationException("resignChess not implemented"))
    suspend fun offerChessDraw(): Result<Unit> =
        Result.failure(UnsupportedOperationException("offerChessDraw not implemented"))
    suspend fun acceptChessDraw(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acceptChessDraw not implemented"))
    suspend fun declineChessDraw(): Result<Unit> =
        Result.failure(UnsupportedOperationException("declineChessDraw not implemented"))
    suspend fun submitBattleshipPlacement(ships: List<com.example.game.battleship.PlacedShip>): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitBattleshipPlacement not implemented"))
    suspend fun fireBattleshipShot(row: Int, col: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("fireBattleshipShot not implemented"))
    suspend fun fireBattleshipSalvo(targets: List<com.example.game.battleship.GridCell>): Result<Unit> =
        Result.failure(UnsupportedOperationException("fireBattleshipSalvo not implemented"))
    suspend fun useBattleshipSonar(centerRow: Int, centerCol: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("useBattleshipSonar not implemented"))
    suspend fun resignBattleship(): Result<Unit> =
        Result.failure(UnsupportedOperationException("resignBattleship not implemented"))
    suspend fun flickFootballShot(capIndex: Int, quantizedVx: Int, quantizedVy: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("flickFootballShot not implemented"))
    suspend fun expireFootballClock(): Result<Unit> =
        Result.failure(UnsupportedOperationException("expireFootballClock not implemented"))
    suspend fun resignFootball(): Result<Unit> =
        Result.failure(UnsupportedOperationException("resignFootball not implemented"))
    suspend fun playBluffClaim(cardIds: List<String>, claimedRank: com.example.game.carddeck.PlayingRank): Result<Unit> =
        Result.failure(UnsupportedOperationException("playBluffClaim not implemented"))
    suspend fun callBluff(): Result<Unit> =
        Result.failure(UnsupportedOperationException("callBluff not implemented"))
    suspend fun passBluffTurn(): Result<Unit> =
        Result.failure(UnsupportedOperationException("passBluffTurn not implemented"))
    suspend fun acknowledgeBluffReveal(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acknowledgeBluffReveal not implemented"))
    suspend fun hideGolYaPooch(handIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("hideGolYaPooch not implemented"))
    suspend fun guessGolYaPooch(handIndex: Int, useTakZarb: Boolean): Result<Unit> =
        Result.failure(UnsupportedOperationException("guessGolYaPooch not implemented"))
    suspend fun eliminatePoochGolYaPooch(handIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("eliminatePoochGolYaPooch not implemented"))
    suspend fun nextRoundGolYaPooch(): Result<Unit> =
        Result.failure(UnsupportedOperationException("nextRoundGolYaPooch not implemented"))
    suspend fun drawDabernaTile(): Result<Unit> =
        Result.failure(UnsupportedOperationException("drawDabernaTile not implemented"))
    suspend fun toggleDabernaAutoDraw(enabled: Boolean): Result<Unit> =
        Result.failure(UnsupportedOperationException("toggleDabernaAutoDraw not implemented"))
    suspend fun markDabernaCell(cardIndex: Int, row: Int, col: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("markDabernaCell not implemented"))
    suspend fun claimDabernaPrize(prizeType: com.example.game.daberna.DabernaPrizeType): Result<Unit> =
        Result.failure(UnsupportedOperationException("claimDabernaPrize not implemented"))
    suspend fun takeKahrobaDifferentGems(gems: Set<com.example.game.kahroba.KahrobaGem>): Result<Unit> =
        Result.failure(UnsupportedOperationException("takeKahrobaDifferentGems not implemented"))
    suspend fun takeKahrobaTwoSameGem(gem: com.example.game.kahroba.KahrobaGem): Result<Unit> =
        Result.failure(UnsupportedOperationException("takeKahrobaTwoSameGem not implemented"))
    suspend fun reserveKahrobaBoardCard(tier: Int, slot: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("reserveKahrobaBoardCard not implemented"))
    suspend fun reserveKahrobaDeckTop(tier: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("reserveKahrobaDeckTop not implemented"))
    suspend fun purchaseKahrobaBoardCard(tier: Int, slot: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("purchaseKahrobaBoardCard not implemented"))
    suspend fun purchaseKahrobaReservedCard(cardId: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("purchaseKahrobaReservedCard not implemented"))
    suspend fun discardKahrobaTokens(tokens: Map<com.example.game.kahroba.KahrobaGem, Int>): Result<Unit> =
        Result.failure(UnsupportedOperationException("discardKahrobaTokens not implemented"))
    suspend fun selectKahrobaNoble(nobleId: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("selectKahrobaNoble not implemented"))
    suspend fun submitTriviaAnswer(questionIndex: Int, optionIndex: Int, elapsedMs: Long): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitTriviaAnswer not implemented"))
    suspend fun useTriviaLifeline(lifeline: com.example.game.trivia.TriviaLifeline): Result<Unit> =
        Result.failure(UnsupportedOperationException("useTriviaLifeline not implemented"))
    suspend fun pickTriviaCategory(category: com.example.game.trivia.TriviaCategory): Result<Unit> =
        Result.failure(UnsupportedOperationException("pickTriviaCategory not implemented"))
    suspend fun advanceTriviaRound(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceTriviaRound not implemented"))
    suspend fun timeoutTriviaRound(questionIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("timeoutTriviaRound not implemented"))
    suspend fun createOnlineRoom(
        displayName: String,
        mode: RoomGovernanceMode,
        settings: LobbySettings,
        relayEndpointRaw: String,
        avatarToken: String = ""
    ): Result<ListeningEndpoint> =
        Result.failure(UnsupportedOperationException("createOnlineRoom not implemented"))
    suspend fun joinOnlineRoom(
        displayName: String,
        roomCodeRaw: String,
        relayEndpointRaw: String,
        avatarToken: String = ""
    ): Result<TransportConnectionId> =
        Result.failure(UnsupportedOperationException("joinOnlineRoom not implemented"))
    suspend fun completeMatchReturnToLobby(gameId: String? = null): Result<Unit>

    suspend fun proposeOrCastEarlyTermination(
        voteId: String,
        approve: Boolean,
        proposeIfNone: Boolean
    ): Result<Unit>

    suspend fun sendReaction(emoji: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("sendReaction not implemented"))
    suspend fun sendChatMessage(text: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("sendChatMessage not implemented"))
    suspend fun sendTabletopEmote(emoteId: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("sendTabletopEmote not implemented"))
    suspend fun createSoloChaharBargRoom(
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 1,
        config: ChaharBargConfig = ChaharBargConfig()
    ): Result<ListeningEndpoint> =
        Result.failure(UnsupportedOperationException("createSoloChaharBargRoom not implemented"))
    suspend fun createSoloHaftKhabisRoom(
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 3,
        config: HaftKhabisConfig = HaftKhabisConfig()
    ): Result<ListeningEndpoint> =
        Result.failure(UnsupportedOperationException("createSoloHaftKhabisRoom not implemented"))
    suspend fun createSoloUnoRoom(
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 3,
        config: UnoConfig = UnoConfig()
    ): Result<ListeningEndpoint> =
        Result.failure(UnsupportedOperationException("createSoloUnoRoom not implemented"))
    suspend fun createSoloDotsAndBoxesRoom(
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 1,
        config: DotsAndBoxesConfig = DotsAndBoxesConfig()
    ): Result<ListeningEndpoint> =
        Result.failure(UnsupportedOperationException("createSoloDotsAndBoxesRoom not implemented"))
    suspend fun createSoloHokmRoom(
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 3,
        config: HokmConfig = HokmConfig()
    ): Result<ListeningEndpoint> =
        Result.failure(UnsupportedOperationException("createSoloHokmRoom not implemented"))
    suspend fun createSoloMenschRoom(
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 3,
        config: MenschConfig = MenschConfig()
    ): Result<ListeningEndpoint> =
        Result.failure(UnsupportedOperationException("createSoloMenschRoom not implemented"))
    suspend fun addLobbyBotPlayer(): Result<Unit> =
        Result.failure(UnsupportedOperationException("addLobbyBotPlayer not implemented"))
    suspend fun removeLobbyBotPlayer(botPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("removeLobbyBotPlayer not implemented"))
    suspend fun replaySoloChaharBargMatch(): Result<Unit> =
        completeMatchReturnToLobby(null)
    suspend fun replaySoloMatch(): Result<Unit> =
        replaySoloChaharBargMatch()
    fun setBotThinkSpeed(speed: GameAnimationSpeed) {}
    fun setBotDifficulty(difficulty: BotDifficulty) {}
    fun setBotsPaused(paused: Boolean) {}
    suspend fun leaveRoomGracefully(): Result<Unit>
}

/**
 * میزبان تولیدی چرخه حیات نشست آفلاین «جمع‌بازی» در سطح فرایند برنامه.
 *
 * اتصال کامل پشته واقعی اندروید:
 * - ذخیره‌سازی دوام‌پذیر Raft: [RoomRaftStorage] روی [RaftLogDatabase] نسخه ۲ (`WAL` + `synchronous=FULL`)
 * - کلید هویت دستگاه: [AndroidKeyStoreIdentityStore] (Google Tink 1.16.0 + `AndroidKeyStore`)
 * - لایه انتقال آفلاین: [TransportOrchestrator] (لایه ۱: TCP LAN/Hotspot + NSD/UDP Beacon، لایه ۲: Bluetooth RFCOMM)
 * - شناسایی IPv4 واقعی هات‌اسپات/وای‌فای: [LocalNetworkAddressProvider]
 * - پلاگین‌های بازی: [GameRegistry] (`DefaultGameRegistry.create()` با `EsmFamilGamePlugin`)
 * - سرویس پیش‌زمینه: شروع و توقف خودکار [JamBaziSessionForegroundService] (`connectedDevice`)
 */
class JamBaziSessionManager(
    context: Context,
    private val gameRegistry: GameRegistry,
    private val networkAddressProvider: LocalNetworkAddressProvider = LocalNetworkAddressProvider(),
    private val permissionCheckerProvider: () -> TransportPermissionChecker = {
        TransportPermissionChecker.fromContext(context.applicationContext)
    },
    private val identityHandleFactory: (Context) -> DeviceIdentityHandle = ::loadOrCreateProductionIdentity,
    private val hpkeKeyPairFactory: (Context) -> PrivatePayloadSealer.HpkeRecipientKeyPair = ::loadOrCreateProductionHpkeKeyPair,
    private val raftStorageFactory: (Context, RoomId) -> Pair<RaftStorage, () -> Unit> = ::createRoomRaftStorage,
    private val foregroundServiceStarter: (Context, Intent) -> Unit = { ctx, intent ->
        runCatching { ContextCompat.startForegroundService(ctx, intent) }
    },
    private val foregroundServiceStopper: (Context, Intent) -> Unit = { ctx, _ ->
        runCatching { ctx.stopService(Intent(ctx, JamBaziSessionForegroundService::class.java)) }
    }
) : SessionGateway {

    private val appContext: Context = context.applicationContext
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lifecycleMutex = Mutex()
    private val trustStore: PeerTrustStore = InMemoryPeerTrustStore()
    private val secureRandom = SecureRandom()

    private val wifiDirectAdapter = WifiDirectCapabilityAdapter(appContext)
    private val optionalNearbyProbe = OptionalNearbyAvailabilityProbe(appContext)

    private var activeOrchestrator: TransportOrchestrator? = null
    private var activeController: LiveSessionRuntimeController? = null
    private var activeSnapshotCollector: Job? = null
    private var activeClockCollector: Job? = null
    private var activeStorageCloser: (() -> Unit)? = null
    private var activeRaftDatabaseName: String? = null
    private var cachedIdentityHandle: DeviceIdentityHandle? = null
    private var cachedHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair? = null
    @Volatile
    private var currentBotAnimationSpeed: GameAnimationSpeed = GameAnimationSpeed.SLOW
    @Volatile
    private var currentBotDifficulty: BotDifficulty = BotDifficulty.MEDIUM

    private val _selectedTransportMode = MutableStateFlow(TransportMode.AUTO)
    override val selectedTransportMode: StateFlow<TransportMode> = _selectedTransportMode.asStateFlow()

    private val _localNetworkStatus = MutableStateFlow(
        LocalNetworkStatus(
            primaryIpv4 = null,
            interfaceName = null,
            isHotspotLikely = false
        )
    )
    override val localNetworkStatus: StateFlow<LocalNetworkStatus> = _localNetworkStatus.asStateFlow()

    private val _transportSelection = MutableStateFlow<TransportSelectionResult>(
        evaluateTransportSelection(TransportMode.AUTO, _localNetworkStatus.value)
    )
    override val transportSelection: StateFlow<TransportSelectionResult> = _transportSelection.asStateFlow()

    private val _missingPermissionsForSelectedMode = MutableStateFlow(
        computeMissingPermissionsForMode(TransportMode.AUTO)
    )
    override val missingPermissionsForSelectedMode: StateFlow<List<String>> =
        _missingPermissionsForSelectedMode.asStateFlow()

    private val _snapshot = MutableStateFlow<LiveSessionUiSnapshot?>(null)
    override val snapshot: StateFlow<LiveSessionUiSnapshot?> = _snapshot.asStateFlow()

    private val _monotonicClockMs = MutableStateFlow(0L)
    override val monotonicClockMs: StateFlow<Long> = _monotonicClockMs.asStateFlow()

    private val _foregroundServiceActive = MutableStateFlow(false)
    override val foregroundServiceActive: StateFlow<Boolean> = _foregroundServiceActive.asStateFlow()

    init {
        JamBaziSessionForegroundService.onStopRequestedCallback = {
            if (_foregroundServiceActive.value || activeController != null) {
                managerScope.launch {
                    leaveRoomGracefully()
                }
            }
        }
        managerScope.launch(Dispatchers.IO) {
            refreshCapabilitiesAndNetwork()
        }
    }

    override fun setTransportMode(mode: TransportMode) {
        _selectedTransportMode.value = mode
        refreshCapabilitiesAndNetwork()
    }

    override fun refreshCapabilitiesAndNetwork() {
        val netStatus = networkAddressProvider.inspect()
        _localNetworkStatus.value = netStatus
        val mode = _selectedTransportMode.value
        _missingPermissionsForSelectedMode.value = computeMissingPermissionsForMode(mode)
        _transportSelection.value = evaluateTransportSelection(mode, netStatus)
    }

    override suspend fun createRoom(
        displayName: String,
        mode: RoomGovernanceMode,
        settings: LobbySettings,
        avatarToken: String
    ): Result<ListeningEndpoint> = lifecycleMutex.withLock {
        refreshCapabilitiesAndNetwork()
        val selectedKind = resolveKindOrFailure(_transportSelection.value).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val controller = resetAndCreateControllerLocked(selectedKind).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val roomId = generateRoomId()
        val result = controller.createRoom(
            roomId = roomId,
            displayName = displayName,
            mode = mode,
            settings = settings,
            avatarToken = avatarToken
        )
        if (result.isSuccess) {
            startSessionForegroundService("اتاق ${displayName.trim().ifEmpty { "جمع‌بازی" }}", peerCount = 1)
        } else {
            teardownActiveSessionLocked()
        cleanupStaleRoomRaftDatabases(appContext, excludeDatabaseName = activeRaftDatabaseName)
        }
        result
    }

    override suspend fun createSoloChaharBargRoom(
        displayName: String,
        avatarToken: String,
        botCount: Int,
        config: ChaharBargConfig
    ): Result<ListeningEndpoint> = createSoloRoomInternal { controller, roomId ->
        controller.createSoloChaharBargRoom(
            roomId = roomId,
            displayName = displayName,
            avatarToken = avatarToken,
            botCount = botCount,
            config = config
        )
    }

    override suspend fun createSoloHaftKhabisRoom(
        displayName: String,
        avatarToken: String,
        botCount: Int,
        config: HaftKhabisConfig
    ): Result<ListeningEndpoint> = createSoloRoomInternal { controller, roomId ->
        controller.createSoloHaftKhabisRoom(
            roomId = roomId,
            displayName = displayName,
            avatarToken = avatarToken,
            botCount = botCount,
            config = config
        )
    }

    override suspend fun createSoloUnoRoom(
        displayName: String,
        avatarToken: String,
        botCount: Int,
        config: UnoConfig
    ): Result<ListeningEndpoint> = createSoloRoomInternal { controller, roomId ->
        controller.createSoloUnoRoom(
            roomId = roomId,
            displayName = displayName,
            avatarToken = avatarToken,
            botCount = botCount,
            config = config
        )
    }

    override suspend fun createSoloDotsAndBoxesRoom(
        displayName: String,
        avatarToken: String,
        botCount: Int,
        config: DotsAndBoxesConfig
    ): Result<ListeningEndpoint> = createSoloRoomInternal { controller, roomId ->
        controller.createSoloDotsAndBoxesRoom(
            roomId = roomId,
            displayName = displayName,
            avatarToken = avatarToken,
            botCount = botCount,
            config = config
        )
    }

    override suspend fun createSoloHokmRoom(
        displayName: String,
        avatarToken: String,
        botCount: Int,
        config: HokmConfig
    ): Result<ListeningEndpoint> = createSoloRoomInternal { controller, roomId ->
        controller.createSoloHokmRoom(
            roomId = roomId,
            displayName = displayName,
            avatarToken = avatarToken,
            botCount = botCount,
            config = config
        )
    }

    override suspend fun createSoloMenschRoom(
        displayName: String,
        avatarToken: String,
        botCount: Int,
        config: MenschConfig
    ): Result<ListeningEndpoint> = createSoloRoomInternal { controller, roomId ->
        controller.createSoloMenschRoom(
            roomId = roomId,
            displayName = displayName,
            avatarToken = avatarToken,
            botCount = botCount,
            config = config
        )
    }

    private suspend fun createSoloRoomInternal(
        starter: suspend (LiveSessionRuntimeController, RoomId) -> Result<ListeningEndpoint>
    ): Result<ListeningEndpoint> = lifecycleMutex.withLock {
        val controller = resetAndCreateControllerLocked(
            kind = TransportKind.TCP_LAN,
            soloLoopback = true
        ).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val roomId = generateRoomId()
        val result = starter(controller, roomId)
        if (result.isFailure) {
            teardownActiveSessionLocked()
            cleanupStaleRoomRaftDatabases(appContext, excludeDatabaseName = activeRaftDatabaseName)
        }
        result
    }

    override suspend fun startDiscovery(): Result<Unit> = lifecycleMutex.withLock {
        refreshCapabilitiesAndNetwork()
        val selectedKind = resolveKindOrFailure(_transportSelection.value).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val existing = activeController
        val controller = if (existing != null &&
            (existing.uiState.value.phase == LiveSessionPhase.IDLE ||
                existing.uiState.value.phase == LiveSessionPhase.DISCOVERING) &&
            existing.uiState.value.transportKind == selectedKind
        ) {
            existing
        } else {
            resetAndCreateControllerLocked(selectedKind).getOrElse { err ->
                return@withLock Result.failure(err)
            }
        }
        controller.startDiscovery()
    }

    override suspend fun stopDiscovery() = lifecycleMutex.withLock {
        activeController?.stopDiscovery()
        Unit
    }

    override suspend fun joinDiscoveredRoom(
        room: DiscoveredRoom,
        displayName: String,
        avatarToken: String
    ): Result<TransportConnectionId> = lifecycleMutex.withLock {
        refreshCapabilitiesAndNetwork()
        val targetKind = room.endpointAddress.kind
        val controller = ensureJoinControllerLocked(targetKind).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val result = controller.joinDiscoveredRoom(room, displayName, avatarToken)
        if (result.isSuccess) {
            startSessionForegroundService(room.roomDisplayName, peerCount = 2)
        }
        result
    }

    override suspend fun joinByAddressOrCode(
        rawInput: String,
        displayName: String,
        avatarToken: String
    ): Result<TransportConnectionId> = lifecycleMutex.withLock {
        refreshCapabilitiesAndNetwork()
        val controller = ensureJoinControllerLocked(TransportKind.TCP_LAN).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val result = controller.joinByAddressOrCode(
            rawInput = rawInput,
            displayName = displayName,
            fallbackRoomId = null,
            avatarToken = avatarToken
        )
        if (result.isSuccess) {
            startSessionForegroundService("نشست جمع‌بازی", peerCount = 2)
        }
        result
    }

    override suspend fun createOnlineRoom(
        displayName: String,
        mode: RoomGovernanceMode,
        settings: LobbySettings,
        relayEndpointRaw: String,
        avatarToken: String
    ): Result<ListeningEndpoint> = lifecycleMutex.withLock {
        val relayConfig = RelayEndpointConfig.parse(relayEndpointRaw).getOrElse { err ->
            return@withLock Result.failure(
                IllegalArgumentException(err.message ?: "آدرس سرور رله نامعتبر است.")
            )
        }
        val preferredCode = (100_000 + java.security.SecureRandom().nextInt(900_000)).toString()
        val roomId = RoomId("online-$preferredCode")
        val controller = resetAndCreateControllerLocked(
            kind = TransportKind.ONLINE_RELAY,
            relayConfig = relayConfig,
            preferredRelayRoomCode = preferredCode
        ).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val result = controller.createRoom(
            roomId = roomId,
            displayName = displayName,
            mode = mode,
            settings = settings,
            avatarToken = avatarToken
        )
        if (result.isSuccess) {
            startSessionForegroundService("اتاق آنلاین ${RelayProtocolCodec.formatRoomCode(preferredCode)}", peerCount = 1)
        } else {
            teardownActiveSessionLocked()
        }
        result
    }

    override suspend fun joinOnlineRoom(
        displayName: String,
        roomCodeRaw: String,
        relayEndpointRaw: String,
        avatarToken: String
    ): Result<TransportConnectionId> = lifecycleMutex.withLock {
        val relayConfig = RelayEndpointConfig.parse(relayEndpointRaw).getOrElse { err ->
            return@withLock Result.failure(
                IllegalArgumentException(err.message ?: "آدرس سرور رله نامعتبر است.")
            )
        }
        val normalizedCode = RelayProtocolCodec.normalizeRoomCode(roomCodeRaw)
            ?: return@withLock Result.failure(
                IllegalArgumentException("کد اتاق آنلاین باید دقیقاً ۶ رقم عددی باشد.")
            )
        val roomId = RoomId("online-$normalizedCode")
        val relayAddress = PeerEndpointAddress.RelayRoomAddress(
            relayHost = relayConfig.host,
            relayPort = relayConfig.port,
            roomCode = normalizedCode,
            useTls = relayConfig.useTls
        )
        val controller = resetAndCreateControllerLocked(
            kind = TransportKind.ONLINE_RELAY,
            relayConfig = relayConfig
        ).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val result = controller.joinDiscoveredRoom(
            room = DiscoveredRoom(
                roomId = roomId,
                roomDisplayName = "اتاق آنلاین ${RelayProtocolCodec.formatRoomCode(normalizedCode)}",
                endpointAddress = relayAddress,
                protocolVersion = RelayProtocolCodec.PROTOCOL_VERSION.toInt(),
                discoveredAtMs = System.currentTimeMillis()
            ),
            displayName = displayName,
            avatarToken = avatarToken
        )
        if (result.isSuccess) {
            startSessionForegroundService("اتاق آنلاین ${RelayProtocolCodec.formatRoomCode(normalizedCode)}", peerCount = 2)
        } else {
            teardownActiveSessionLocked()
        }
        result
    }

    override suspend fun confirmPeerSas(peerId: PeerId): Result<Unit> =
        activeController?.confirmPeerSas(peerId)
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun rejectPeerSas(peerId: PeerId) {
        activeController?.rejectPeerSas(peerId)
    }

    override suspend fun dismissSecurityAlert() {
        activeController?.dismissSecurityAlert()
    }

    override suspend fun clearError() {
        activeController?.clearError()
    }

    override suspend fun setReady(ready: Boolean): Result<Unit> =
        activeController?.setReady(ready)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun updateLobbySettings(newSettings: LobbySettings): Result<Unit> =
        activeController?.updateLobbySettings(newSettings)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun kickPlayer(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.kickPlayer(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun transferHumanHost(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.transferHumanHost(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun startGame(): Result<Unit> =
        activeController?.startGame()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun updateLocalDraft(category: String, value: String): Boolean =
        activeController?.updateLocalDraft(category, value) ?: false

    override suspend fun pressStop(): Result<Unit> =
        activeController?.pressStop()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitWordScore(
        targetPlayerId: PlayerId,
        category: String,
        score: Int
    ): Result<Unit> =
        activeController?.submitWordScore(targetPlayerId, category, score)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun approveScores(): Result<Unit> =
        activeController?.approveScores()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceAfterRoundResults(): Result<Unit> =
        activeController?.advanceAfterRoundResults()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun claimDotsAndBoxesEdge(edge: BoardEdge): Result<Unit> =
        activeController?.claimDotsAndBoxesEdge(edge)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acknowledgeSpyRoleSeen(): Result<Unit> =
        activeController?.acknowledgeSpyRoleSeen()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun startSpyAccusationVote(accusedPlayerId: PlayerId): Result<Unit> =
        activeController?.startSpyAccusationVote(accusedPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun castSpyVote(suspectPlayerId: PlayerId?): Result<Unit> =
        activeController?.castSpyVote(suspectPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitSpyLocationGuess(locationId: String): Result<Unit> =
        activeController?.submitSpyLocationGuess(locationId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun sheriffShootSpy(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.sheriffShootSpy(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitMrWhiteWordGuess(guessedWordFa: String): Result<Unit> =
        activeController?.submitMrWhiteWordGuess(guessedWordFa)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceSpyAfterRoundReveal(): Result<Unit> =
        activeController?.advanceSpyAfterRoundReveal()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acknowledgeMafiaRoleSeen(): Result<Unit> =
        activeController?.acknowledgeMafiaRoleSeen()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceMafiaDiscussion(): Result<Unit> =
        activeController?.advanceMafiaDiscussion()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun castMafiaDayVote(targetPlayerId: PlayerId?): Result<Unit> =
        activeController?.castMafiaDayVote(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun finishMafiaDefense(): Result<Unit> =
        activeController?.finishMafiaDefense()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun castMafiaEliminationVote(eliminate: Boolean): Result<Unit> =
        activeController?.castMafiaEliminationVote(eliminate)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitMafiaNightAction(
        actionType: MafiaNightActionType,
        targetPlayerId: PlayerId?
    ): Result<Unit> =
        activeController?.submitMafiaNightAction(actionType, targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceMafiaMorningReport(): Result<Unit> =
        activeController?.advanceMafiaMorningReport()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun assignCodenamesRole(targetPlayerId: PlayerId, role: CodenamesTeamRole): Result<Unit> =
        activeController?.assignCodenamesRole(targetPlayerId, role)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun autoAssignCodenamesTeams(): Result<Unit> =
        activeController?.autoAssignCodenamesTeams()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun lockCodenamesTeamsAndDeal(): Result<Unit> =
        activeController?.lockCodenamesTeamsAndDeal()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitCodenamesClue(clueWordFa: String, count: Int): Result<Unit> =
        activeController?.submitCodenamesClue(clueWordFa, count)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun toggleCodenamesCardSuggestion(cardIndex: Int): Result<Unit> =
        activeController?.toggleCodenamesCardSuggestion(cardIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun confirmCodenamesCardGuess(cardIndex: Int): Result<Unit> =
        activeController?.confirmCodenamesCardGuess(cardIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun endCodenamesGuessTurn(): Result<Unit> =
        activeController?.endCodenamesGuessTurn()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun chooseOpeningUnoWildColor(chosenColor: UnoCardColor): Result<Unit> =
        activeController?.chooseOpeningUnoWildColor(chosenColor)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playUnoCard(
        slotRef: DeckSlotRef,
        chosenWildColor: UnoCardColor?,
        swapTargetPlayerId: PlayerId?
    ): Result<Unit> =
        activeController?.playUnoCard(slotRef, chosenWildColor, swapTargetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun drawUnoCard(): Result<Unit> =
        activeController?.drawUnoCard()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playDrawnUnoCard(
        chosenWildColor: UnoCardColor?,
        swapTargetPlayerId: PlayerId?
    ): Result<Unit> =
        activeController?.playDrawnUnoCard(chosenWildColor, swapTargetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun passAfterUnoDraw(): Result<Unit> =
        activeController?.passAfterUnoDraw()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acceptUnoPenalty(): Result<Unit> =
        activeController?.acceptUnoPenalty()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun callUno(): Result<Unit> =
        activeController?.callUno()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun catchForgotUno(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.catchForgotUno(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun challengeWildDrawFour(): Result<Unit> =
        activeController?.challengeWildDrawFour()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun declineWildDrawFourChallenge(): Result<Unit> =
        activeController?.declineWildDrawFourChallenge()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceUnoAfterRoundResults(): Result<Unit> =
        activeController?.advanceUnoAfterRoundResults()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playUnoDiscardAll(slotRef: DeckSlotRef): Result<Unit> =
        activeController?.playUnoDiscardAll(slotRef)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun chooseUnoColorRouletteColor(chosenColor: UnoCardColor): Result<Unit> =
        activeController?.chooseUnoColorRouletteColor(chosenColor)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun chooseOpeningHaftKhabisSuit(chosenSuit: PlayingSuit): Result<Unit> =
        activeController?.chooseOpeningHaftKhabisSuit(chosenSuit)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playHaftKhabisCard(
        slotRef: DeckSlotRef,
        chosenWildSuit: PlayingSuit?,
        penaltyTargetPlayerId: PlayerId?
    ): Result<Unit> =
        activeController?.playHaftKhabisCard(slotRef, chosenWildSuit, penaltyTargetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun drawHaftKhabisCard(): Result<Unit> =
        activeController?.drawHaftKhabisCard()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playDrawnHaftKhabisCard(
        chosenWildSuit: PlayingSuit?,
        penaltyTargetPlayerId: PlayerId?
    ): Result<Unit> =
        activeController?.playDrawnHaftKhabisCard(chosenWildSuit, penaltyTargetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun passAfterHaftKhabisDraw(): Result<Unit> =
        activeController?.passAfterHaftKhabisDraw()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acceptHaftKhabisPenalty(): Result<Unit> =
        activeController?.acceptHaftKhabisPenalty()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun callHaftKhabisSingleCard(): Result<Unit> =
        activeController?.callHaftKhabisSingleCard()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun catchForgotHaftKhabisSingleCard(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.catchForgotHaftKhabisSingleCard(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceHaftKhabisAfterRoundResults(): Result<Unit> =
        activeController?.advanceHaftKhabisAfterRoundResults()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun exposeChaharBargRoubazCard(slotRef: DeckSlotRef): Result<Unit> =
        activeController?.exposeChaharBargRoubazCard(slotRef)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playChaharBargCard(
        slotRef: DeckSlotRef,
        capturedTableSlotRefs: List<DeckSlotRef>
    ): Result<Unit> =
        activeController?.playChaharBargCard(slotRef, capturedTableSlotRefs)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceChaharBargAfterHandResults(): Result<Unit> =
        activeController?.advanceChaharBargAfterHandResults()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun selectHokmTrump(trumpSuit: PlayingSuit): Result<Unit> =
        activeController?.selectHokmTrump(trumpSuit)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playHokmCard(slotRef: DeckSlotRef): Result<Unit> =
        activeController?.playHokmCard(slotRef)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceHokmAfterHandResults(): Result<Unit> =
        activeController?.advanceHokmAfterHandResults()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun rollMenschDice(): Result<Unit> =
        activeController?.rollMenschDice()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun moveMenschPawn(pawnIndex: Int): Result<Unit> =
        activeController?.moveMenschPawn(pawnIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun startKhafashiCountingRound(): Result<Unit> =
        activeController?.startKhafashiCountingRound()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun completeKhafashiCountStep(expectedStep: Int): Result<Unit> =
        activeController?.completeKhafashiCountStep(expectedStep)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun reportKhafashiMistake(accusedPlayerId: PlayerId?): Result<Unit> =
        activeController?.reportKhafashiMistake(accusedPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun confirmKhafashiMistake(): Result<Unit> =
        activeController?.confirmKhafashiMistake()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun dismissKhafashiMistake(): Result<Unit> =
        activeController?.dismissKhafashiMistake()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acknowledgeKhafashiNewRule(): Result<Unit> =
        activeController?.acknowledgeKhafashiNewRule()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun drawYogiCard(): Result<Unit> =
        activeController?.drawYogiCard()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun confirmYogiPoseAdopted(): Result<Unit> =
        activeController?.confirmYogiPoseAdopted()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun forfeitYogiPose(): Result<Unit> =
        activeController?.forfeitYogiPose()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun reportYogiViolation(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.reportYogiViolation(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun confirmYogiViolation(): Result<Unit> =
        activeController?.confirmYogiViolation()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun dismissYogiViolation(): Result<Unit> =
        activeController?.dismissYogiViolation()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun declareYogiSharedVictory(): Result<Unit> =
        activeController?.declareYogiSharedVictory()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun assignPantomimePlayerToTeam(playerId: PlayerId, targetTeamId: String): Result<Unit> =
        activeController?.assignPantomimePlayerToTeam(playerId, targetTeamId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun changePantomimeTeamCount(teamCount: Int): Result<Unit> =
        activeController?.changePantomimeTeamCount(teamCount)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun startPantomimeMatch(): Result<Unit> =
        activeController?.startPantomimeMatch()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun selectPantomimeCategoryAndDifficulty(
        category: PantomimeCategory,
        difficulty: PantomimeDifficulty
    ): Result<Unit> =
        activeController?.selectPantomimeCategoryAndDifficulty(category, difficulty)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun swapPantomimeWord(): Result<Unit> =
        activeController?.swapPantomimeWord()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun startPantomimeActingTimer(): Result<Unit> =
        activeController?.startPantomimeActingTimer()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun recordPantomimeFoul(reasonFa: String): Result<Unit> =
        activeController?.recordPantomimeFoul(reasonFa)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun markPantomimeWordGuessed(): Result<Unit> =
        activeController?.markPantomimeWordGuessed()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun skipPantomimeTurn(): Result<Unit> =
        activeController?.skipPantomimeTurn()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advancePantomimeNextTurn(): Result<Unit> =
        activeController?.advancePantomimeNextTurn()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun rollSnakesAndLaddersDice(): Result<Unit> =
        activeController?.rollSnakesAndLaddersDice()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun chooseSnakesAndLaddersSwapTarget(targetPlayerId: String?): Result<Unit> =
        activeController?.chooseSnakesAndLaddersSwapTarget(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun useSherYadetNareHint(): Result<Unit> =
        activeController?.useSherYadetNareHint()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitSherYadetNareChoice(optionIndex: Int): Result<Unit> =
        activeController?.submitSherYadetNareChoice(optionIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun judgeSherYadetNareRecite(outcome: ReciteJudgeOutcome): Result<Unit> =
        activeController?.judgeSherYadetNareRecite(outcome)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceSherYadetNareNextTurn(): Result<Unit> =
        activeController?.advanceSherYadetNareNextTurn()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun rollTajerShahrDice(): Result<Unit> =
        activeController?.rollTajerShahrDice()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun buyTajerShahrProperty(): Result<Unit> =
        activeController?.buyTajerShahrProperty()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun skipBuyTajerShahrProperty(): Result<Unit> =
        activeController?.skipBuyTajerShahrProperty()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun startTajerShahrAuction(): Result<Unit> =
        activeController?.startTajerShahrAuction()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun placeTajerShahrAuctionBid(amount: Int): Result<Unit> =
        activeController?.placeTajerShahrAuctionBid(amount)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun passTajerShahrAuction(): Result<Unit> =
        activeController?.passTajerShahrAuction()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun proposeTajerShahrTrade(
        targetPlayerId: String,
        offeredTileIds: List<Int>,
        requestedTileIds: List<Int>,
        offeredCash: Int,
        requestedCash: Int
    ): Result<Unit> =
        activeController?.proposeTajerShahrTrade(
            targetPlayerId = targetPlayerId,
            offeredTileIds = offeredTileIds,
            requestedTileIds = requestedTileIds,
            offeredCash = offeredCash,
            requestedCash = requestedCash
        )?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acceptTajerShahrTrade(): Result<Unit> =
        activeController?.acceptTajerShahrTrade()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun rejectTajerShahrTrade(): Result<Unit> =
        activeController?.rejectTajerShahrTrade()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun cancelTajerShahrTrade(): Result<Unit> =
        activeController?.cancelTajerShahrTrade()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun buildTajerShahrHouse(tileIndex: Int): Result<Unit> =
        activeController?.buildTajerShahrHouse(tileIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun sellTajerShahrHouse(tileIndex: Int): Result<Unit> =
        activeController?.sellTajerShahrHouse(tileIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun mortgageTajerShahrProperty(tileIndex: Int): Result<Unit> =
        activeController?.mortgageTajerShahrProperty(tileIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun unmortgageTajerShahrProperty(tileIndex: Int): Result<Unit> =
        activeController?.unmortgageTajerShahrProperty(tileIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun payTajerShahrJailFine(): Result<Unit> =
        activeController?.payTajerShahrJailFine()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun useTajerShahrJailFreeCard(): Result<Unit> =
        activeController?.useTajerShahrJailFreeCard()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun payTajerShahrDebt(): Result<Unit> =
        activeController?.payTajerShahrDebt()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun declareTajerShahrBankruptcy(): Result<Unit> =
        activeController?.declareTajerShahrBankruptcy()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun endTajerShahrTurn(): Result<Unit> =
        activeController?.endTajerShahrTurn()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun makeChessMove(
        from: Int,
        to: Int,
        promotion: com.example.game.chess.ChessPieceType?
    ): Result<Unit> =
        activeController?.makeChessMove(from, to, promotion)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun resignChess(): Result<Unit> =
        activeController?.resignChess()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun offerChessDraw(): Result<Unit> =
        activeController?.offerChessDraw()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acceptChessDraw(): Result<Unit> =
        activeController?.acceptChessDraw()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun declineChessDraw(): Result<Unit> =
        activeController?.declineChessDraw()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitBattleshipPlacement(ships: List<com.example.game.battleship.PlacedShip>): Result<Unit> =
        activeController?.submitBattleshipPlacement(ships)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun fireBattleshipShot(row: Int, col: Int): Result<Unit> =
        activeController?.fireBattleshipShot(row, col)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun fireBattleshipSalvo(targets: List<com.example.game.battleship.GridCell>): Result<Unit> =
        activeController?.fireBattleshipSalvo(targets)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun useBattleshipSonar(centerRow: Int, centerCol: Int): Result<Unit> =
        activeController?.useBattleshipSonar(centerRow, centerCol)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun resignBattleship(): Result<Unit> =
        activeController?.resignBattleship()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun flickFootballShot(capIndex: Int, quantizedVx: Int, quantizedVy: Int): Result<Unit> =
        activeController?.flickFootballShot(capIndex, quantizedVx, quantizedVy)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun expireFootballClock(): Result<Unit> =
        activeController?.expireFootballClock()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun resignFootball(): Result<Unit> =
        activeController?.resignFootball()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playBluffClaim(cardIds: List<String>, claimedRank: com.example.game.carddeck.PlayingRank): Result<Unit> =
        activeController?.playBluffClaim(cardIds, claimedRank)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun callBluff(): Result<Unit> =
        activeController?.callBluff()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun passBluffTurn(): Result<Unit> =
        activeController?.passBluffTurn()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acknowledgeBluffReveal(): Result<Unit> =
        activeController?.acknowledgeBluffReveal()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun hideGolYaPooch(handIndex: Int): Result<Unit> =
        activeController?.hideGolYaPooch(handIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun guessGolYaPooch(handIndex: Int, useTakZarb: Boolean): Result<Unit> =
        activeController?.guessGolYaPooch(handIndex, useTakZarb)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun eliminatePoochGolYaPooch(handIndex: Int): Result<Unit> =
        activeController?.eliminatePoochGolYaPooch(handIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun nextRoundGolYaPooch(): Result<Unit> =
        activeController?.nextRoundGolYaPooch()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun drawDabernaTile(): Result<Unit> =
        activeController?.drawDabernaTile()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun toggleDabernaAutoDraw(enabled: Boolean): Result<Unit> =
        activeController?.toggleDabernaAutoDraw(enabled)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun markDabernaCell(cardIndex: Int, row: Int, col: Int): Result<Unit> =
        activeController?.markDabernaCell(cardIndex, row, col)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun claimDabernaPrize(prizeType: com.example.game.daberna.DabernaPrizeType): Result<Unit> =
        activeController?.claimDabernaPrize(prizeType)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun takeKahrobaDifferentGems(gems: Set<com.example.game.kahroba.KahrobaGem>): Result<Unit> =
        activeController?.takeKahrobaDifferentGems(gems)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun takeKahrobaTwoSameGem(gem: com.example.game.kahroba.KahrobaGem): Result<Unit> =
        activeController?.takeKahrobaTwoSameGem(gem)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun reserveKahrobaBoardCard(tier: Int, slot: Int): Result<Unit> =
        activeController?.reserveKahrobaBoardCard(tier, slot)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun reserveKahrobaDeckTop(tier: Int): Result<Unit> =
        activeController?.reserveKahrobaDeckTop(tier)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun purchaseKahrobaBoardCard(tier: Int, slot: Int): Result<Unit> =
        activeController?.purchaseKahrobaBoardCard(tier, slot)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun purchaseKahrobaReservedCard(cardId: Int): Result<Unit> =
        activeController?.purchaseKahrobaReservedCard(cardId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun discardKahrobaTokens(tokens: Map<com.example.game.kahroba.KahrobaGem, Int>): Result<Unit> =
        activeController?.discardKahrobaTokens(tokens)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun selectKahrobaNoble(nobleId: Int): Result<Unit> =
        activeController?.selectKahrobaNoble(nobleId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitTriviaAnswer(questionIndex: Int, optionIndex: Int, elapsedMs: Long): Result<Unit> =
        activeController?.submitTriviaAnswer(questionIndex, optionIndex, elapsedMs)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun useTriviaLifeline(lifeline: com.example.game.trivia.TriviaLifeline): Result<Unit> =
        activeController?.useTriviaLifeline(lifeline)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun pickTriviaCategory(category: com.example.game.trivia.TriviaCategory): Result<Unit> =
        activeController?.pickTriviaCategory(category)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceTriviaRound(): Result<Unit> =
        activeController?.advanceTriviaRound()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun timeoutTriviaRound(questionIndex: Int): Result<Unit> =
        activeController?.timeoutTriviaRound(questionIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun completeMatchReturnToLobby(gameId: String?): Result<Unit> =
        activeController?.completeMatchReturnToLobby(gameId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun proposeOrCastEarlyTermination(
        voteId: String,
        approve: Boolean,
        proposeIfNone: Boolean
    ): Result<Unit> =
        activeController?.castEarlyTerminationVote(
            voteId = voteId,
            approve = approve,
            proposeIfNone = proposeIfNone
        )?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun sendReaction(emoji: String): Result<Unit> =
        activeController?.sendReaction(emoji)
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun sendChatMessage(text: String): Result<Unit> =
        activeController?.sendChatMessage(text)
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun sendTabletopEmote(emoteId: String): Result<Unit> =
        activeController?.sendTabletopEmote(emoteId)
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun addLobbyBotPlayer(): Result<Unit> =
        activeController?.addLobbyBotPlayer()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun removeLobbyBotPlayer(botPlayerId: PlayerId): Result<Unit> =
        activeController?.removeLobbyBotPlayer(botPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun replaySoloChaharBargMatch(): Result<Unit> =
        replaySoloMatch()

    override suspend fun replaySoloMatch(): Result<Unit> =
        activeController?.replaySoloMatch()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override fun setBotThinkSpeed(speed: GameAnimationSpeed) {
        currentBotAnimationSpeed = speed
        activeController?.setBotThinkSpeed(speed)
    }

    override fun setBotDifficulty(difficulty: BotDifficulty) {
        currentBotDifficulty = difficulty
        activeController?.setBotDifficulty(difficulty)
    }

    override fun setBotsPaused(paused: Boolean) {
        activeController?.setBotsPaused(paused)
    }

    override suspend fun leaveRoomGracefully(): Result<Unit> = lifecycleMutex.withLock {
        val controller = activeController
        if (controller != null) {
            runCatching { controller.leaveRoomGracefully() }
        }
        teardownActiveSessionLocked()
        cleanupStaleRoomRaftDatabases(appContext, excludeDatabaseName = activeRaftDatabaseName)
        Result.success(Unit)
    }

    private suspend fun ensureJoinControllerLocked(
        preferredKind: TransportKind
    ): Result<LiveSessionRuntimeController> {
        val existing = activeController
        if (existing != null &&
            existing.uiState.value.phase in setOf(LiveSessionPhase.IDLE, LiveSessionPhase.DISCOVERING) &&
            existing.uiState.value.transportKind == preferredKind
        ) {
            return Result.success(existing)
        }
        return resetAndCreateControllerLocked(preferredKind)
    }

    private suspend fun resetAndCreateControllerLocked(
        kind: TransportKind,
        soloLoopback: Boolean = false,
        relayConfig: RelayEndpointConfig? = null,
        preferredRelayRoomCode: String = ""
    ): Result<LiveSessionRuntimeController> {
        teardownActiveSessionLocked()
        cleanupStaleRoomRaftDatabases(appContext, excludeDatabaseName = activeRaftDatabaseName)
        val effectiveKind = when {
            soloLoopback -> TransportKind.TCP_LAN
            kind == TransportKind.ONLINE_RELAY -> TransportKind.ONLINE_RELAY
            kind == TransportKind.BLUETOOTH_RFCOMM -> TransportKind.BLUETOOTH_RFCOMM
            else -> TransportKind.TCP_LAN
        }
        return runCatching {
            val netStatus = networkAddressProvider.inspect()
            _localNetworkStatus.value = netStatus

            val orchestrator = if (effectiveKind == TransportKind.ONLINE_RELAY) {
                val cfg = requireNotNull(relayConfig) { "RelayEndpointConfig required for ONLINE_RELAY" }
                val relayTransport = OnlineRelayPeerTransport(
                    config = cfg,
                    preferredRoomCode = preferredRelayRoomCode
                )
                TransportOrchestrator(
                    transportsByKind = mapOf(TransportKind.ONLINE_RELAY to relayTransport),
                    initialKind = TransportKind.ONLINE_RELAY
                )
            } else {
                val lanDiscovery = if (soloLoopback) {
                    null
                } else {
                    CompositeLanDiscoveryBackend(
                        listOf(
                            AndroidNsdDiscoveryAdapter(appContext),
                            UdpLanDiscoveryBeacon(context = appContext)
                        )
                    )
                }
                val tcpTransport = TcpLocalPeerTransport(
                    config = TcpTransportConfig(
                        bindHost = if (soloLoopback) "127.0.0.1" else "0.0.0.0",
                        preferredPort = 0,
                        advertisedHostOverride = if (soloLoopback) "127.0.0.1" else netStatus.primaryIpv4
                    ),
                    discoveryBackend = lanDiscovery
                )
                val btTransport = BluetoothRfcommTransport(
                    context = appContext,
                    permissionChecker = permissionCheckerProvider()
                )
                TransportOrchestrator(
                    transportsByKind = mapOf(
                        TransportKind.TCP_LAN to tcpTransport,
                        TransportKind.BLUETOOTH_RFCOMM to btTransport
                    ),
                    initialKind = effectiveKind
                )
            }
            val identityHandle = cachedIdentityHandle ?: identityHandleFactory(appContext).also {
                cachedIdentityHandle = it
            }
            val hpkeKeyPair = cachedHpkeKeyPair ?: hpkeKeyPairFactory(appContext).also {
                cachedHpkeKeyPair = it
            }
            val controller = LiveSessionRuntimeController(
                transport = orchestrator.activeTransport(),
                gameRegistry = gameRegistry,
                localIdentityHandle = identityHandle,
                storageFactory = { roomId ->
                    activeStorageCloser?.invoke()
                    val dbName = roomDatabaseNameFor(roomId)
                    activeRaftDatabaseName = dbName
                    cleanupStaleRoomRaftDatabases(appContext, excludeDatabaseName = dbName)
                    val (storage, closer) = raftStorageFactory(appContext, roomId)
                    activeStorageCloser = closer
                    storage
                },
                trustStore = trustStore,
                localHpkeKeyPair = hpkeKeyPair
            ).apply {
                setBotThinkSpeed(currentBotAnimationSpeed)
                setBotDifficulty(currentBotDifficulty)
            }
            activeOrchestrator = orchestrator
            activeController = controller
            activeSnapshotCollector = managerScope.launch {
                controller.uiState.collect { snap ->
                    _snapshot.value = snap
                }
            }
            activeClockCollector = managerScope.launch {
                controller.monotonicClockMs.collect { nowMs ->
                    _monotonicClockMs.value = nowMs
                }
            }
            controller
        }
    }

    private suspend fun teardownActiveSessionLocked() {
        activeSnapshotCollector?.cancel()
        activeSnapshotCollector = null
        activeClockCollector?.cancel()
        activeClockCollector = null
        val controller = activeController
        activeController = null
        if (controller != null) {
            runCatching { controller.shutdown() }
        }
        val orchestrator = activeOrchestrator
        activeOrchestrator = null
        if (orchestrator != null) {
            runCatching { orchestrator.shutdownAll() }
        }
        activeStorageCloser?.invoke()
        activeStorageCloser = null
        activeRaftDatabaseName = null
        cleanupStaleRoomRaftDatabases(appContext)
        stopSessionForegroundService()
        _snapshot.value = null
        _monotonicClockMs.value = 0L
    }

    private fun startSessionForegroundService(roomLabel: String, peerCount: Int) {
        val intent = JamBaziSessionForegroundService.buildStartIntent(
            context = appContext,
            roomLabel = roomLabel,
            peerCount = peerCount
        )
        foregroundServiceStarter(appContext, intent)
        _foregroundServiceActive.value = true
    }

    private fun stopSessionForegroundService() {
        if (!_foregroundServiceActive.value) return
        val stopIntent = JamBaziSessionForegroundService.buildProgrammaticStopIntent(appContext)
        foregroundServiceStopper(appContext, stopIntent)
        _foregroundServiceActive.value = false
    }

    private fun evaluateTransportSelection(
        mode: TransportMode,
        netStatus: LocalNetworkStatus
    ): TransportSelectionResult {
        val checker = permissionCheckerProvider()
        val btProbe = BluetoothRfcommTransport(appContext, permissionChecker = checker)
        val capabilities = TransportCapabilitiesSnapshot(
            wifiOrHotspotLanAvailable = netStatus.hasActiveLocalNetwork || mode == TransportMode.WIFI_HOTSPOT_LAN,
            wifiDirectSupported = wifiDirectAdapter.isHardwareSupported(),
            wifiDirectPermitted = checker.hasAllPermissionsFor(PermissionRequirementScope.WIFI_DIRECT),
            bluetoothSupported = btProbe.isHardwareSupported(),
            bluetoothEnabled = btProbe.isBluetoothEnabled(),
            bluetoothPermitted = checker.hasAllPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM),
            optionalNearbyAvailable = optionalNearbyProbe.isOptionalNearbyAvailable()
        )
        return TransportSelector(checker).select(mode, capabilities)
    }

    private fun computeMissingPermissionsForMode(mode: TransportMode): List<String> {
        val checker = permissionCheckerProvider()
        val list = LinkedHashSet<String>()
        when (mode) {
            TransportMode.AUTO -> {
                list += checker.missingPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION)
                if (!_localNetworkStatus.value.hasActiveLocalNetwork) {
                    list += checker.missingPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
                }
            }
            TransportMode.WIFI_HOTSPOT_LAN -> {
                list += checker.missingPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION)
            }
            TransportMode.BLUETOOTH_RFCOMM -> {
                list += checker.missingPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
                list += checker.missingPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION)
            }
            TransportMode.WIFI_DIRECT -> {
                list += checker.missingPermissionsFor(PermissionRequirementScope.WIFI_DIRECT)
                list += checker.missingPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION)
            }
        }
        return list.toList()
    }

    private fun resolveKindOrFailure(selection: TransportSelectionResult): Result<TransportKind> {
        return when (selection) {
            is TransportSelectionResult.Selected -> Result.success(selection.selectedKind)
            is TransportSelectionResult.Unavailable -> Result.failure(
                IllegalStateException(selection.reasonFa)
            )
        }
    }

    private fun generateRoomId(): RoomId {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = buildString(6) {
            repeat(6) {
                append(chars[secureRandom.nextInt(chars.length)])
            }
        }
        return RoomId("JB-$suffix")
    }

    companion object {
        private const val DEVICE_IDENTITY_ALIAS: String = "jambazi_device_primary_v1"
        private const val DEVICE_HPKE_ALIAS: String = "jambazi_device_hpke_v1"

        fun loadOrCreateProductionIdentity(context: Context): DeviceIdentityHandle {
            return runCatching {
                AndroidKeyStoreIdentityStore(context.applicationContext)
                    .getOrCreateIdentity(DEVICE_IDENTITY_ALIAS, IdentityKeyAlgorithm.ED25519)
            }.getOrElse {
                // fallback ایمن صرفاً در محیط‌های بدون AndroidKeyStore سخت‌افزاری (مانند برخی شبیه‌سازها یا JVM)
                InMemoryIdentityStore()
                    .getOrCreateIdentity(DEVICE_IDENTITY_ALIAS, IdentityKeyAlgorithm.ED25519)
            }
        }

        fun loadOrCreateProductionHpkeKeyPair(context: Context): PrivatePayloadSealer.HpkeRecipientKeyPair {
            return runCatching {
                AndroidKeyStoreIdentityStore(context.applicationContext)
                    .getOrCreateHpkeKeyPair(DEVICE_HPKE_ALIAS)
            }.getOrElse {
                PrivatePayloadSealer.generateRecipientKeyPair()
            }
        }

        fun roomDatabaseNameFor(roomId: RoomId): String {
            val safeName = roomId.value.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
            return "jambazi_raft_$safeName.db"
        }

        fun createRoomRaftStorage(context: Context, roomId: RoomId): Pair<RaftStorage, () -> Unit> {
            val db = RaftLogDatabase.create(
                context = context.applicationContext,
                databaseName = roomDatabaseNameFor(roomId)
            )
            val storage = RoomRaftStorage(db)
            return storage to { runCatching { db.close() } }
        }

        fun cleanupStaleRoomRaftDatabases(
            context: Context,
            excludeDatabaseName: String? = null,
            maxRetained: Int = 3,
            maxAgeMs: Long = 24L * 60L * 60L * 1000L,
            nowMs: Long = System.currentTimeMillis()
        ) {
            runCatching {
                val dbDir = context.applicationContext.getDatabasePath("jambazi_raft_placeholder.db").parentFile
                    ?: return
                if (!dbDir.isDirectory) return
                val candidates = dbDir.listFiles { file ->
                    file.isFile &&
                        file.name.startsWith("jambazi_raft_") &&
                        file.name.endsWith(".db") &&
                        file.name != excludeDatabaseName
                }?.sortedByDescending { it.lastModified() } ?: return

                candidates.forEachIndexed { index, dbFile ->
                    val isExpired = (nowMs - dbFile.lastModified()) >= maxAgeMs
                    val exceedsRetention = index >= maxRetained
                    if (isExpired || exceedsRetention) {
                        dbFile.delete()
                        java.io.File(dbDir, "${dbFile.name}-wal").delete()
                        java.io.File(dbDir, "${dbFile.name}-shm").delete()
                        java.io.File(dbDir, "${dbFile.name}-journal").delete()
                    }
                }
            }
        }
    }
}
