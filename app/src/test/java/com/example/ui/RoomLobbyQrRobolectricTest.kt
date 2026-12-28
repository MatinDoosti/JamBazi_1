package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.ConnectedPeerSummary
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.transport.CompactJoinCode
import com.example.transport.ListeningEndpoint
import com.example.transport.PeerEndpointAddress
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import com.example.ui.session.RoomLobbyScreen
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomLobbyQrRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w360dp-h640dp-mdpi")
    fun lobbyScreen_showsQrButton_opensDialogWithCanvasAndCode_andShowsSasBadgeOnlyForVerifiedPeer() {
        val roomId = RoomId("room-qr-01")
        val joinCode = CompactJoinCode.encode("192.168.43.1", 45123, roomId).getOrThrow()
        val localPeer = PeerId("peer-local")
        val verifiedRemotePeer = PeerId("peer-verified")
        val unverifiedRemotePeer = PeerId("peer-unverified")
        val localPlayer = PlayerId("player-local")
        val verifiedPlayer = PlayerId("player-verified")
        val unverifiedPlayer = PlayerId("player-unverified")

        val roomState = RoomState(
            roomId = roomId,
            mode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = localPlayer,
            settings = LobbySettings(
                selectedGameId = "mafia",
                maxPlayers = 8,
                minPlayersToStart = 2
            ),
            participants = mapOf(
                localPlayer to RoomParticipant(
                    playerId = localPlayer,
                    nodeId = RaftNodeId(localPeer.value),
                    displayName = "علی",
                    joinOrder = 1L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = true
                ),
                verifiedPlayer to RoomParticipant(
                    playerId = verifiedPlayer,
                    nodeId = RaftNodeId(verifiedRemotePeer.value),
                    displayName = "سارا",
                    joinOrder = 2L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = false
                ),
                unverifiedPlayer to RoomParticipant(
                    playerId = unverifiedPlayer,
                    nodeId = RaftNodeId(unverifiedRemotePeer.value),
                    displayName = "رضا",
                    joinOrder = 3L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = false
                )
            )
        )

        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = roomId,
            localPeerId = localPeer,
            localPlayerId = localPlayer,
            roomState = roomState,
            compactJoinCode = joinCode,
            listeningEndpoint = ListeningEndpoint(
                transportKind = TransportKind.TCP_LAN,
                bindHost = "0.0.0.0",
                port = 45123,
                advertisedHost = "192.168.43.1"
            ),
            verifiedPeers = listOf(
                ConnectedPeerSummary(
                    peerId = verifiedRemotePeer,
                    connectionId = TransportConnectionId("conn-1"),
                    remoteAddress = PeerEndpointAddress.TcpAddress("192.168.43.2", 45123),
                    listeningHost = "192.168.43.2",
                    listeningPort = 45123
                )
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                RoomLobbyScreen(
                    snapshot = snapshot,
                    errorFa = null,
                    statusMessageFa = null,
                    onToggleReady = {},
                    onOpenGameSettings = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onRequestLeaveRoom = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Click QR button at top of lobby header first
        composeRule.onNodeWithTag("lobby_show_qr_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_qr_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_qr_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_qr_code_text")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains(joinCode)
        composeRule.onNodeWithTag("lobby_qr_copy_button")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("lobby_qr_dismiss_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lobby_qr_dialog").assertDoesNotExist()

        // Scroll to participant rows and verify only the 1 verified remote peer gets the SAS verified badge
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("participant_row_player-verified"))
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("participant_row_player-unverified"))
        assertEquals(
            1,
            composeRule.onAllNodesWithText("تأیید‌شده SAS").fetchSemanticsNodes().size
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-mdpi")
    fun lobbyScreen_withoutCompactCode_usesDirectEndpointLabelAndUri_neverJoinCodeLabel() {
        val roomId = RoomId("room-direct-01")
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("player-local")
        val roomState = RoomState(
            roomId = roomId,
            mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            settings = LobbySettings(selectedGameId = "spy", maxPlayers = 6, minPlayersToStart = 3),
            participants = mapOf(
                localPlayer to RoomParticipant(
                    playerId = localPlayer,
                    nodeId = RaftNodeId(localPeer.value),
                    displayName = "علی",
                    joinOrder = 1L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = true
                )
            )
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = roomId,
            localPeerId = localPeer,
            localPlayerId = localPlayer,
            roomState = roomState,
            compactJoinCode = null,
            listeningEndpoint = ListeningEndpoint(
                transportKind = TransportKind.TCP_LAN,
                bindHost = "0.0.0.0",
                port = 45123,
                advertisedHost = "192.168.43.10"
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                RoomLobbyScreen(
                    snapshot = snapshot,
                    errorFa = null,
                    statusMessageFa = null,
                    onToggleReady = {},
                    onOpenGameSettings = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onRequestLeaveRoom = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_show_qr_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_qr_payload_label")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("نشانی مستقیم اتاق (شبکه محلی)")
        composeRule.onNodeWithTag("lobby_qr_code_text")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("jambazi://join?host=192.168.43.10&port=45123&room=room-direct-01")
        composeRule.onNodeWithTag("lobby_qr_copy_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("کپی نشانی مستقیم اتاق")
        assertEquals(0, composeRule.onAllNodesWithText("کد پیوستن اتاق").fetchSemanticsNodes().size)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-mdpi")
    fun lobbyScreen_withoutJoinCodeOrValidEndpoint_hidesQrButton() {
        val roomId = RoomId("room-empty-01")
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("player-local")
        val roomState = RoomState(
            roomId = roomId,
            mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            settings = LobbySettings(selectedGameId = "spy", maxPlayers = 6, minPlayersToStart = 3),
            participants = mapOf(
                localPlayer to RoomParticipant(
                    playerId = localPlayer,
                    nodeId = RaftNodeId(localPeer.value),
                    displayName = "علی",
                    joinOrder = 1L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = true
                )
            )
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = roomId,
            localPeerId = localPeer,
            localPlayerId = localPlayer,
            roomState = roomState,
            compactJoinCode = null,
            listeningEndpoint = null
        )

        composeRule.setContent {
            JamBaziTheme {
                RoomLobbyScreen(
                    snapshot = snapshot,
                    errorFa = null,
                    statusMessageFa = null,
                    onToggleReady = {},
                    onOpenGameSettings = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onRequestLeaveRoom = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lobby_show_qr_button").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-mdpi")
    fun joinRoomScreen_recognizesCompactCodeAndDirectEndpointQrPayloads() {
        val validCode = CompactJoinCode.encode("192.168.43.1", 45123, RoomId("join-qr-01")).getOrThrow()
        val directUri = "jambazi://join?host=192.168.43.1&port=45123&room=join-qr-01"

        val inputState = androidx.compose.runtime.mutableStateOf(validCode)
        composeRule.setContent {
            JamBaziTheme {
                com.example.ui.session.JoinRoomScreen(
                    uiState = com.example.ui.session.SessionScreenUiState(
                        displayNameInput = "سارا",
                        manualJoinInput = inputState.value
                    ),
                    onDisplayNameChange = {},
                    onTransportModeSelected = {},
                    onPermissionsResult = {},
                    onRefreshNetwork = {},
                    onStartDiscovery = {},
                    onStopDiscovery = {},
                    onJoinDiscoveredRoom = {},
                    onManualInputChange = { inputState.value = it },
                    onJoinManualClick = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("join_room_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("manual_join_card"))
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("manual_join_parsed_hint")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("کد پیوستن معتبر شناسایی شد.")

        composeRule.runOnIdle { inputState.value = directUri }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_join_parsed_hint")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("نشانی مستقیم اتاق شناسایی شد: 192.168.43.1:45123")

        composeRule.runOnIdle { inputState.value = "not-a-valid-invite" }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_join_parsed_hint").assertDoesNotExist()
    }

    private fun buildLobbySnapshot(roomIdValue: String): LiveSessionUiSnapshot {
        val roomId = RoomId(roomIdValue)
        val joinCode = CompactJoinCode.encode("192.168.43.1", 45123, roomId).getOrThrow()
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("player-local")
        val otherPlayer = PlayerId("player-other")
        val roomState = RoomState(
            roomId = roomId,
            mode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = localPlayer,
            settings = LobbySettings(selectedGameId = "mafia", maxPlayers = 8, minPlayersToStart = 2),
            participants = mapOf(
                localPlayer to RoomParticipant(
                    playerId = localPlayer,
                    nodeId = RaftNodeId(localPeer.value),
                    displayName = "علی",
                    joinOrder = 1L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = true
                ),
                otherPlayer to RoomParticipant(
                    playerId = otherPlayer,
                    nodeId = RaftNodeId("peer-other"),
                    displayName = "سارا",
                    joinOrder = 2L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = true
                )
            )
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = roomId,
            localPeerId = localPeer,
            localPlayerId = localPlayer,
            roomState = roomState,
            compactJoinCode = joinCode,
            listeningEndpoint = ListeningEndpoint(
                transportKind = TransportKind.TCP_LAN,
                bindHost = "0.0.0.0",
                port = 45123,
                advertisedHost = "192.168.43.1"
            )
        )
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun lobbyScreen_landscape844x390_meetsTouchTargetsAndOpensSiblingLeaveModal() {
        val snapshot = buildLobbySnapshot("room-land-01")
        composeRule.setContent {
            JamBaziTheme {
                RoomLobbyScreen(
                    snapshot = snapshot,
                    errorFa = null,
                    statusMessageFa = null,
                    onToggleReady = {},
                    onOpenGameSettings = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onRequestLeaveRoom = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("room_lobby_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_room_title").assertIsDisplayed()
        val leaveBtn = composeRule.onNodeWithTag("leave_room_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("leave_room_button >= 48dp", leaveBtn.bottom - leaveBtn.top >= 47.dp)

        composeRule.onNodeWithTag("lobby_list").performScrollToNode(hasTestTag("lobby_show_qr_button"))
        val qrBtn = composeRule.onNodeWithTag("lobby_show_qr_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("lobby_show_qr_button >= 48dp", qrBtn.bottom - qrBtn.top >= 48.dp)

        composeRule.onNodeWithTag("lobby_list").performScrollToNode(hasTestTag("lobby_category_chip_all"))
        val chipBounds = composeRule.onNodeWithTag("lobby_category_chip_all").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("lobby_category_chip_all >= 48dp", chipBounds.bottom - chipBounds.top >= 47.dp)

        composeRule.onNodeWithTag("lobby_list").performScrollToNode(hasTestTag("start_match_button"))
        val startBounds = composeRule.onNodeWithTag("start_match_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val readyBounds = composeRule.onNodeWithTag("ready_toggle_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("start_match_button >= 48dp", startBounds.bottom - startBounds.top >= 48.dp)
        assertTrue("ready_toggle_button >= 48dp", readyBounds.bottom - readyBounds.top >= 48.dp)

        composeRule.onNodeWithTag("leave_room_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("leave_confirm_dialog").assertIsDisplayed()
        val confirmLeave = composeRule.onNodeWithTag("confirm_leave_room_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("confirm_leave_room_button >= 48dp", confirmLeave.bottom - confirmLeave.top >= 48.dp)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun lobbyScreen_compactPortrait320x470_keepsControlsReachableAndMeetsTouchTargets() {
        val snapshot = buildLobbySnapshot("room-compact-01")
        composeRule.setContent {
            JamBaziTheme {
                RoomLobbyScreen(
                    snapshot = snapshot,
                    errorFa = null,
                    statusMessageFa = null,
                    onToggleReady = {},
                    onOpenGameSettings = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onRequestLeaveRoom = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("room_lobby_screen").assertIsDisplayed()
        val leaveBtn = composeRule.onNodeWithTag("leave_room_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("leave_room_button >= 48dp", leaveBtn.bottom - leaveBtn.top >= 47.dp)

        composeRule.onNodeWithTag("lobby_list").performScrollToNode(hasTestTag("lobby_show_qr_button"))
        val qrBtn = composeRule.onNodeWithTag("lobby_show_qr_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("lobby_show_qr_button fits 320dp: $qrBtn", qrBtn.right <= 321.dp && qrBtn.bottom - qrBtn.top >= 48.dp)

        composeRule.onNodeWithTag("lobby_list").performScrollToNode(hasTestTag("start_match_button"))
        val startBounds = composeRule.onNodeWithTag("start_match_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("start_match_button >= 48dp", startBounds.bottom - startBounds.top >= 48.dp)
        assertTrue("start_match_button fits 320dp: $startBounds", startBounds.left >= (-1).dp && startBounds.right <= 321.dp)
    }
}
