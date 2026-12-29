package com.example.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.DefaultGameRegistry
import com.example.domain.model.BotDifficulty
import com.example.domain.model.SavedTablePlayMode
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.SavedTableSummaryBuilder
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmConstants
import com.example.game.tajershahr.TajerShahrConstants
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomParticipant
import com.example.raft.model.RaftNodeId
import com.example.ui.home.SavedTablesHomeSection
import com.example.ui.session.LobbyActiveGameSpotlightCard
import com.example.ui.session.LobbyEmptySeatCard
import com.example.ui.session.LobbyOccupiedSeatCard
import com.example.ui.session.LobbySeatSlot
import com.example.ui.session.buildLobbySeatSlots
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LobbyAndSavedTablesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val catalog = DefaultGameRegistry.create().catalogGames()

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun savedTablesSection_emptyState_showsStarterTemplatesWithMinTouchTargets_compactPortrait() {
        var launchedGameId: String? = null
        var savedGameId: String? = null

        composeRule.setContent {
            JamBaziTheme {
                SavedTablesHomeSection(
                    savedTables = emptyList(),
                    catalogGames = catalog,
                    onLaunchTable = { launchedGameId = it.gameId },
                    onDeleteTable = {},
                    onSaveStarterTemplate = { savedGameId = it.gameId }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_saved_tables_section").assertIsDisplayed()
        composeRule.onNodeWithTag("home_starter_templates_row").assertIsDisplayed()

        val launchBounds = composeRule.onNodeWithTag("launch_starter_table_${TajerShahrConstants.GAME_ID}")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue((launchBounds.bottom - launchBounds.top) >= 47.dp)

        composeRule.onNodeWithTag("launch_starter_table_${TajerShahrConstants.GAME_ID}").performClick()
        assertEquals(TajerShahrConstants.GAME_ID, launchedGameId)

        composeRule.onNodeWithTag("save_starter_table_${TajerShahrConstants.GAME_ID}").performClick()
        assertEquals(TajerShahrConstants.GAME_ID, savedGameId)
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-mdpi")
    fun savedTablesSection_populatedState_supportsLaunchAndDelete_landscape() {
        var launchedId: Long? = null
        var deletedId: Long? = null
        val saved = listOf(
            SavedTablePreset(
                id = 101L,
                gameId = HokmConstants.GAME_ID,
                tableNameFa = "حکم شبانه",
                playMode = SavedTablePlayMode.LAN_HOST,
                playerCount = 4,
                botCount = 0,
                botDifficulty = BotDifficulty.HARD,
                gameConfigEntries = HokmConfig(targetMatchPoints = 7).toRawConfigMap()
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                SavedTablesHomeSection(
                    savedTables = saved,
                    catalogGames = catalog,
                    onLaunchTable = { launchedId = it.id },
                    onDeleteTable = { deletedId = it },
                    onSaveStarterTemplate = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_saved_tables_row").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_table_card_101").assertIsDisplayed()

        val deleteBounds = composeRule.onNodeWithTag("delete_saved_table_101")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue((deleteBounds.bottom - deleteBounds.top) >= 47.dp)
        assertTrue((deleteBounds.right - deleteBounds.left) >= 47.dp)

        composeRule.onNodeWithTag("launch_saved_table_101").performClick()
        assertEquals(101L, launchedId)

        composeRule.onNodeWithTag("delete_saved_table_101").performClick()
        assertEquals(101L, deletedId)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun lobbySpotlightAndSeats_handlesEmptyInviteAndSaveAsTable_compactPortrait() {
        var invited = false
        var savedTableName: String? = null
        val hokmMeta = catalog.first { it.id == HokmConstants.GAME_ID }
        val occupied = listOf(
            LobbySeatSlot.Occupied(
                participant = RoomParticipant(
                    playerId = PlayerId("p1"),
                    nodeId = RaftNodeId("n1"),
                    displayName = "علی",
                    joinOrder = 1L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = true
                ),
                avatarToken = null,
                isYou = true,
                isBot = false,
                isSasVerified = false,
                isHumanHost = true,
                isTechnicalLeader = true,
                canManagePlayer = false,
                canRemoveBot = false
            )
        )
        val slots = buildLobbySeatSlots(occupied, maxPlayers = 4, maxVisibleSlots = 8)
        assertEquals(4, slots.size)

        val overflowSlots = buildLobbySeatSlots(occupied, maxPlayers = 12, maxVisibleSlots = 8)
        assertTrue(overflowSlots.last() is LobbySeatSlot.OverflowCount)

        composeRule.setContent {
            JamBaziTheme {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LobbyActiveGameSpotlightCard(
                        gameMeta = hokmMeta,
                        fallbackTitleFa = "حکم",
                        seatedCount = 1,
                        maxPlayers = 4,
                        ruleChips = SavedTableSummaryBuilder.ruleSummaryChips(HokmConstants.GAME_ID, emptyMap()),
                        canEditSettings = true,
                        showRulesButton = true,
                        rulesButtonTestTag = "open_hokm_settings_button",
                        onOpenGameSettings = {},
                        onSaveCurrentAsTable = { savedTableName = it }
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        LobbyOccupiedSeatCard(
                            seat = occupied.first(),
                            botDifficulty = BotDifficulty.MEDIUM,
                            onKick = {},
                            onTransferHost = {},
                            onRemoveBot = {},
                            modifier = Modifier.weight(1f)
                        )
                        LobbyEmptySeatCard(
                            seatNumber = 2,
                            onInviteClick = { invited = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_active_game_spotlight").assertIsDisplayed()
        composeRule.onNodeWithTag("participant_row_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_empty_seat_2").performClick()
        assertTrue(invited)

        composeRule.onNodeWithTag("lobby_save_as_table_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lobby_save_table_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_save_table_confirm_button").performClick()
        assertTrue(!savedTableName.isNullOrBlank())
    }
}
