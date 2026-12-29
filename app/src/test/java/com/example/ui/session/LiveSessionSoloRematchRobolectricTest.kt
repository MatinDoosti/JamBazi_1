package com.example.ui.session

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.BattleshipStateMachine
import com.example.game.bluff.BluffPhase
import com.example.game.bluff.BluffStateMachine
import com.example.game.bot.BotPlayerCatalog
import com.example.game.chess.ChessColor
import com.example.game.chess.ChessEndReason
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessStateMachine
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.daberna.DabernaPhase
import com.example.game.daberna.DabernaStateMachine
import com.example.game.football.FootballFinishReason
import com.example.game.football.FootballPhase
import com.example.game.football.FootballStateMachine
import com.example.game.football.FootballTeam
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochStateMachine
import com.example.game.golyapooch.GolYaPoochTeam
import com.example.game.kahroba.KahrobaPhase
import com.example.game.kahroba.KahrobaStateMachine
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regression test for Phase 101 Step 4:
 * Verifies that clicking "دست دوباره / بازی مجدد" in solo-AI mode inside [LiveSessionScreen]
 * invokes `onReplaySoloMatch` (NOT `onLeaveRoomGracefully` or `onReturnToLobby`) for all 7
 * previously broken games: chess, battleship, football, golyapooch, daberna, kahroba, bluff.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-mdpi")
class LiveSessionSoloRematchRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val humanId = PlayerId("human-solo-1")
    private val botId = BotPlayerCatalog.catalog.first().playerId
    private val seed = ByteArray(16) { (it + 7).toByte() }

    private val participants = listOf(
        GameParticipantSnapshot(humanId, "شما", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(botId, "مجید", 2L, ParticipantStatus.ACTIVE)
    )

    private val standings = listOf(
        PlayerMatchStanding(playerId = humanId, totalScore = 10, rank = 1),
        PlayerMatchStanding(playerId = botId, totalScore = 5, rank = 2)
    )

    private fun buildSoloRoom(gameId: String): RoomState = RoomState(
        roomId = RoomId("room-solo-$gameId"),
        mode = RoomGovernanceMode.PLAYER_HOST,
        phase = RoomPhase.IN_MATCH,
        humanHostPlayerId = humanId,
        settings = LobbySettings(selectedGameId = gameId, maxPlayers = 2),
        participants = mapOf(
            humanId to RoomParticipant(humanId, RaftNodeId(humanId.value), "شما", 1L, ParticipantStatus.ACTIVE, isReady = true),
            botId to RoomParticipant(botId, RaftNodeId(botId.value), "مجید", 2L, ParticipantStatus.ACTIVE, isReady = true)
        )
    )

    private fun assertRematchCallsReplayOnly(
        gameId: String,
        rematchTag: String,
        snapshotTransform: (LiveSessionUiSnapshot) -> LiveSessionUiSnapshot
    ) {
        var replayCount = 0
        var leaveCount = 0
        var returnToLobbyCount = 0

        val baseSnapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = RoomId("room-solo-$gameId"),
            localPeerId = PeerId(humanId.value),
            localPlayerId = humanId,
            localDisplayName = "شما",
            roomState = buildSoloRoom(gameId),
            activeGameId = gameId,
            isSoloAiSession = true
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(
                            displayNameInput = "شما",
                            selectedGameId = gameId,
                            liveSnapshot = snapshotTransform(baseSnapshot)
                        ),
                        onConfirmPeerSas = {},
                        onRejectPeerSas = {},
                        onDismissSecurityAlert = {},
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
                        onReturnToLobby = { returnToLobbyCount++ },
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onLeaveRoomGracefully = { leaveCount++ },
                        onReplaySoloMatch = { replayCount++ }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(rematchTag, useUnmergedTree = true).performClick()
        composeRule.waitForIdle()

        assertEquals("$gameId rematch must invoke onReplaySoloMatch once", 1, replayCount)
        assertEquals("$gameId rematch must NOT invoke onLeaveRoomGracefully", 0, leaveCount)
        assertEquals("$gameId rematch must NOT invoke onReturnToLobby", 0, returnToLobbyCount)
    }

    @Test
    fun chess_soloRematch_invokesReplaySoloMatch() {
        val finished = ChessStateMachine(initialParticipants = participants, matchSeed = seed).state.copy(
            phase = ChessPhase.MATCH_FINISHED,
            winnerPlayerId = humanId,
            winnerColor = ChessColor.WHITE,
            endReason = ChessEndReason.CHECKMATE,
            standings = standings
        )
        assertRematchCallsReplayOnly("chess", "chess_rematch_button") {
            it.copy(activeChessState = finished)
        }
    }

    @Test
    fun battleship_soloRematch_invokesReplaySoloMatch() {
        val finished = BattleshipStateMachine(initialParticipants = participants, matchSeed = seed).state.copy(
            phase = BattleshipPhase.MATCH_FINISHED,
            winnerPlayerId = humanId,
            finishReasonFa = "تمام ناوگان حریف غرق شد.",
            standings = standings
        )
        assertRematchCallsReplayOnly("battleship", "battleship_victory_rematch_btn") {
            it.copy(activeBattleshipState = finished)
        }
    }

    @Test
    fun football_soloRematch_invokesReplaySoloMatch() {
        val finished = FootballStateMachine(initialParticipants = participants, matchSeed = seed).state.copy(
            phase = FootballPhase.MATCH_FINISHED,
            winnerTeam = FootballTeam.BOTTOM_ONE,
            scoreP1 = 2,
            scoreP2 = 1,
            finishReason = FootballFinishReason.GOAL_TARGET_REACHED
        )
        assertRematchCallsReplayOnly("football", "football_rematch_button") {
            it.copy(activeFootballState = finished)
        }
    }

    @Test
    fun golyapooch_soloRematch_invokesReplaySoloMatch() {
        val finished = GolYaPoochStateMachine(initialParticipants = participants, matchSeed = seed).state.copy(
            phase = GolYaPoochPhase.MATCH_FINISHED,
            winnerTeam = GolYaPoochTeam.TEAM_A,
            winnerPlayerIds = setOf(humanId),
            standings = standings
        )
        assertRematchCallsReplayOnly("golyapooch", "golyapooch_rematch_button") {
            it.copy(activeGolYaPoochState = finished)
        }
    }

    @Test
    fun daberna_soloRematch_invokesReplaySoloMatch() {
        val finished = DabernaStateMachine(initialParticipants = participants, matchSeed = seed).state.copy(
            phase = DabernaPhase.MATCH_FINISHED,
            winnerPlayerId = humanId,
            standings = standings
        )
        assertRematchCallsReplayOnly("daberna", "daberna_victory_rematch_btn") {
            it.copy(activeDabernaState = finished)
        }
    }

    @Test
    fun kahroba_soloRematch_invokesReplaySoloMatch() {
        val finished = KahrobaStateMachine(initialParticipants = participants, matchSeed = seed).state.copy(
            phase = KahrobaPhase.MATCH_FINISHED,
            winnerPlayerId = humanId,
            standings = standings
        )
        assertRematchCallsReplayOnly("kahroba", "kahroba_victory_rematch_btn") {
            it.copy(activeKahrobaState = finished)
        }
    }

    @Test
    fun bluff_soloRematch_invokesReplaySoloMatch() {
        val finished = BluffStateMachine(initialParticipants = participants, matchSeed = seed).state.copy(
            phase = BluffPhase.MATCH_FINISHED,
            winnerPlayerId = humanId,
            standings = standings
        )
        assertRematchCallsReplayOnly("bluff", "bluff_victory_rematch_btn") {
            it.copy(activeBluffState = finished)
        }
    }
}
