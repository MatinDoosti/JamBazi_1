package com.example.ui

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilConstants
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.ReadyLockState
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.security.SasCode
import com.example.security.SecurityRejectionReason
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.PendingSasVerification
import com.example.session.SecurityAlertInfo
import com.example.session.SessionGateway
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.LocalNetworkStatus
import com.example.transport.PeerEndpointAddress
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import com.example.transport.TransportMode
import com.example.transport.TransportSelectionResult
import com.example.ui.esmfamil.EsmFamilSettingsSheet
import com.example.ui.home.HomeViewModel
import com.example.ui.session.CreateRoomScreen
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionScreenUiState
import com.example.ui.session.SessionViewModel
import com.example.ui.theme.JamBaziTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineLobbyAndSecurityUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun gameDetailEsmFamil_createRoomButtonNavigatesToCreateRoomScreen() {
        val registry = DefaultGameRegistry.create()
        val homeVm = HomeViewModel(registry)
        val fakeGateway = FakeUiSessionGateway()
        val sessionVm = SessionViewModel(fakeGateway)

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                homeViewModel = homeVm,
                sessionGateway = fakeGateway,
                sessionViewModel = sessionVm
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("game_card_esm_famil"))
        composeRule.onNodeWithTag("game_card_esm_famil").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("game_detail_create_room_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
    }

    @Test
    fun permissionsBannerAndTransportSelector_renderGracefullyWithoutGmsOrBluetooth() {
        var switchedMode: TransportMode? = null
        val state = SessionScreenUiState(
            selectedTransportMode = TransportMode.BLUETOOTH_RFCOMM,
            transportSelection = TransportSelectionResult.Unavailable(
                requestedMode = TransportMode.BLUETOOTH_RFCOMM,
                missingPermissions = listOf(Manifest.permission.BLUETOOTH_CONNECT),
                reasonFa = "مجوزهای لازم برای اتصال بلوتوث صادر نشده است."
            ),
            localNetworkStatus = LocalNetworkStatus(
                primaryIpv4 = null,
                interfaceName = null,
                isHotspotLikely = false,
                guidanceFa = "به یک وای‌فای مشترک وصل شوید، هات‌اسپات را روشن کنید یا حالت بلوتوث را انتخاب کنید."
            ),
            missingPermissions = listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN),
            permissionDeniedOnce = true
        )

        composeRule.setContent {
            JamBaziTheme {
                CreateRoomScreen(
                    uiState = state,
                    onDisplayNameChange = {},
                    onGovernanceModeSelected = {},
                    onMaxPlayersChange = {},
                    onTransportModeSelected = { switchedMode = it },
                    onPermissionsResult = {},
                    onRefreshNetwork = {},
                    onCreateRoomClick = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_list")
            .performScrollToNode(hasTestTag("permissions_banner"))
        composeRule.onNodeWithTag("permissions_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("fallback_wifi_mode_button").performClick()
        composeRule.waitForIdle()
        assertEquals(TransportMode.WIFI_HOTSPOT_LAN, switchedMode)
    }

    @Test
    fun sasVerificationDialogAndKeyMismatchAlert_displayPersianCodeAndInvokeActions() {
        val peerId = PeerId("peer-bob-abcdef123456")
        val sasCode = SasCode("482915", "a1b2c3d4")
        var confirmedPeer: PeerId? = null
        var rejectedPeer: PeerId? = null
        var alertDismissed = false

        val baseSnapshot = sampleLobbySnapshot(mode = RoomGovernanceMode.HOSTLESS_READY_LOCK)
        val snapshotWithSas = baseSnapshot.copy(
            pendingSasVerifications = listOf(
                PendingSasVerification(
                    connectionId = TransportConnectionId("tcp-1"),
                    peerId = peerId,
                    sasCode = sasCode,
                    remoteAddress = PeerEndpointAddress.TcpAddress("192.168.43.15", 45123),
                    peerDisplayName = "سارا"
                )
            )
        )
        val uiState = androidx.compose.runtime.mutableStateOf(
            SessionScreenUiState(liveSnapshot = snapshotWithSas)
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = uiState.value,
                    onConfirmPeerSas = { confirmedPeer = it },
                    onRejectPeerSas = { rejectedPeer = it },
                    onDismissSecurityAlert = { alertDismissed = true },
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sas_verification_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("sas_code_display")
            .assertIsDisplayed()
            .assertTextContains(sasCode.toPersianDisplay(), substring = true)
        composeRule.onNodeWithTag("sas_confirm_button").performClick()
        composeRule.waitForIdle()
        assertEquals(peerId, confirmedPeer)

        composeRule.onNodeWithTag("sas_reject_button").performClick()
        composeRule.waitForIdle()
        assertEquals(peerId, rejectedPeer)

        // Now verify KEY_MISMATCH red security alert renders cleanly
        val snapshotWithMismatch = baseSnapshot.copy(
            lastSecurityAlert = SecurityAlertInfo(
                peerId = peerId,
                reason = SecurityRejectionReason.PEER_KEY_MISMATCH,
                isKeyMismatch = true,
                titleFa = "هشدار امنیتی: تغییر کلید دستگاه (KEY_MISMATCH)",
                messageFa = "کلید رمزنگاری این دستگاه تغییر کرده و اتصال مسدود شد.",
                occurredAtMs = 1_000L
            )
        )
        composeRule.runOnIdle {
            uiState.value = SessionScreenUiState(liveSnapshot = snapshotWithMismatch)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("key_mismatch_alert").assertIsDisplayed()
        composeRule.onNodeWithTag("key_mismatch_dismiss_button").performClick()
        composeRule.waitForIdle()
        assertTrue(alertDismissed)
    }

    @Test
    fun lobbyScreen_rendersModeAReadyLockAndModeBHostControlsCorrectly() {
        var kickedTarget: PlayerId? = null
        var transferredTarget: PlayerId? = null
        val modeASnapNotReady = sampleLobbySnapshot(mode = RoomGovernanceMode.HOSTLESS_READY_LOCK, allReady = false)
        val uiState = androidx.compose.runtime.mutableStateOf(
            SessionScreenUiState(liveSnapshot = modeASnapNotReady)
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = uiState.value,
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = { kickedTarget = it },
                    onTransferHost = { transferredTarget = it },
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("start_match_button"))
        composeRule.onNodeWithTag("start_match_button").assertIsNotEnabled()

        // Mode B (PLAYER_HOST): host can kick, transfer host, and start match
        val modeBSnap = sampleLobbySnapshot(mode = RoomGovernanceMode.PLAYER_HOST, allReady = false)
        composeRule.runOnIdle {
            uiState.value = SessionScreenUiState(liveSnapshot = modeBSnap)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("participant_row_p2"))
        composeRule.onNodeWithTag("transfer_host_p2").performClick()
        composeRule.onNodeWithTag("kick_player_p2").performClick()
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("start_match_button"))
        composeRule.onNodeWithTag("start_match_button").assertIsEnabled()

        assertEquals(PlayerId("p2"), transferredTarget)
        assertEquals(PlayerId("p2"), kickedTarget)
    }

    @Test
    fun esmFamilSettingsSheet_addsCustomCategoryChangesStopThresholdAndRounds() {
        var savedConfig: EsmFamilConfig? = null

        composeRule.setContent {
            JamBaziTheme {
                EsmFamilSettingsSheet(
                    initialConfig = EsmFamilConfig(totalRounds = 5, stopThreshold = 1),
                    playerCountForValidation = 4,
                    onSave = { savedConfig = it },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Increase rounds from 5 -> 6
        composeRule.onNodeWithTag("rounds_plus_button").performClick()
        // Increase stopThreshold from 1 -> 2
        composeRule.onNodeWithTag("stop_threshold_plus_button").performClick()
        // Add custom category "گل"
        composeRule.onNodeWithTag("esm_famil_settings_list")
            .performScrollToNode(hasTestTag("add_category_input"))
        composeRule.onNodeWithTag("add_category_input").performTextInput("گل")
        composeRule.onNodeWithTag("add_category_button").performClick()
        // Save settings
        composeRule.onNodeWithTag("esm_famil_settings_list")
            .performScrollToNode(hasTestTag("save_esm_famil_settings_button"))
        composeRule.onNodeWithTag("save_esm_famil_settings_button").performClick()
        composeRule.waitForIdle()

        val result = savedConfig
        assertTrue("Expected saved EsmFamilConfig", result != null)
        assertEquals(6, result!!.totalRounds)
        assertEquals(2, result.stopThreshold)
        assertTrue("Expected custom category 'گل' in categories", "گل" in result.categories)
    }
}

internal fun sampleLobbySnapshot(
    mode: RoomGovernanceMode,
    allReady: Boolean = true
): LiveSessionUiSnapshot {
    val p1 = PlayerId("p1")
    val p2 = PlayerId("p2")
    val participants = linkedMapOf(
        p1 to RoomParticipant(p1, RaftNodeId("p1"), "سارا", joinOrder = 1L, status = ParticipantStatus.ACTIVE, isReady = allReady),
        p2 to RoomParticipant(p2, RaftNodeId("p2"), "علی", joinOrder = 2L, status = ParticipantStatus.ACTIVE, isReady = allReady)
    )
    return LiveSessionUiSnapshot(
        phase = LiveSessionPhase.ACTIVE,
        transportKind = TransportKind.TCP_LAN,
        roomId = RoomId("JB-PARTY1"),
        localPeerId = PeerId("p1"),
        localPlayerId = p1,
        localDisplayName = "سارا",
        listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.43.1"),
        compactJoinCode = "JB1-SAMPLE-CODE",
        roomState = RoomState(
            roomId = RoomId("JB-PARTY1"),
            mode = mode,
            phase = RoomPhase.LOBBY,
            settings = LobbySettings(
                selectedGameId = EsmFamilConstants.GAME_ID,
                maxPlayers = 8,
                minPlayersToStart = 2,
                customOptions = EsmFamilConfig().toRawConfigMap()
            ),
            humanHostPlayerId = if (mode == RoomGovernanceMode.PLAYER_HOST) p1 else null,
            participants = participants,
            readyLockState = if (allReady) ReadyLockState.LOCKED else ReadyLockState.UNLOCKED
        ),
        technicalRaftLeaderId = RaftNodeId("p1"),
        localRaftRoleName = "LEADER"
    )
}

internal class FakeUiSessionGateway(
    initialSnapshot: LiveSessionUiSnapshot? = null
) : SessionGateway {
    override val snapshot = MutableStateFlow(initialSnapshot)
    override val selectedTransportMode = MutableStateFlow(TransportMode.AUTO)
    override val transportSelection = MutableStateFlow<TransportSelectionResult>(
        TransportSelectionResult.Selected(
            selectedKind = TransportKind.TCP_LAN,
            fallbackChain = listOf(TransportKind.TCP_LAN),
            userOverride = TransportMode.AUTO,
            reasonFa = "انتخاب خودکار: شبکه محلی وای‌فای / هات‌اسپات"
        )
    )
    override val localNetworkStatus = MutableStateFlow(
        LocalNetworkStatus("192.168.43.1", "ap0", isHotspotLikely = true)
    )
    override val missingPermissionsForSelectedMode = MutableStateFlow<List<String>>(emptyList())
    override val foregroundServiceActive = MutableStateFlow(false)

    override fun setTransportMode(mode: TransportMode) { selectedTransportMode.value = mode }
    override fun refreshCapabilitiesAndNetwork() = Unit
    override suspend fun createRoom(displayName: String, mode: RoomGovernanceMode, settings: LobbySettings): Result<ListeningEndpoint> =
        Result.success(ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.43.1"))
    override suspend fun startDiscovery(): Result<Unit> = Result.success(Unit)
    override suspend fun stopDiscovery() = Unit
    override suspend fun joinDiscoveredRoom(room: DiscoveredRoom, displayName: String): Result<TransportConnectionId> =
        Result.success(TransportConnectionId("fake-1"))
    override suspend fun joinByAddressOrCode(rawInput: String, displayName: String): Result<TransportConnectionId> =
        Result.success(TransportConnectionId("fake-2"))
    override suspend fun confirmPeerSas(peerId: PeerId): Result<Unit> = Result.success(Unit)
    override suspend fun rejectPeerSas(peerId: PeerId) = Unit
    override suspend fun dismissSecurityAlert() = Unit
    override suspend fun clearError() = Unit
    override suspend fun setReady(ready: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun updateLobbySettings(newSettings: LobbySettings): Result<Unit> = Result.success(Unit)
    override suspend fun kickPlayer(targetPlayerId: PlayerId): Result<Unit> = Result.success(Unit)
    override suspend fun transferHumanHost(targetPlayerId: PlayerId): Result<Unit> = Result.success(Unit)
    override suspend fun startGame(): Result<Unit> = Result.success(Unit)
    override suspend fun updateLocalDraft(category: String, value: String): Boolean = true
    override suspend fun pressStop(): Result<Unit> = Result.success(Unit)
    override suspend fun submitWordScore(targetPlayerId: PlayerId, category: String, score: Int): Result<Unit> = Result.success(Unit)
    override suspend fun approveScores(): Result<Unit> = Result.success(Unit)
    override suspend fun advanceAfterRoundResults(): Result<Unit> = Result.success(Unit)
    override suspend fun completeMatchReturnToLobby(gameId: String?): Result<Unit> = Result.success(Unit)
    override suspend fun proposeOrCastEarlyTermination(voteId: String, approve: Boolean, proposeIfNone: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun leaveRoomGracefully(): Result<Unit> = Result.success(Unit)
}
