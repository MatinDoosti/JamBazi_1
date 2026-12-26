package com.example.ui.daberna

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.daberna.DabernaCommand
import com.example.game.daberna.DabernaDaubMode
import com.example.game.daberna.DabernaPrizeType
import com.example.game.daberna.DabernaRulesConfig
import com.example.game.daberna.DabernaStateMachine
import com.example.game.daberna.DabernaVariant
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.JamBaziTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class DabernaUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        GamePacingConfig.instantForTests = true
    }

    @After
    fun tearDown() {
        GamePacingConfig.instantForTests = false
    }

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    @Test
    fun rendersClassicParchmentCardAndTriggersManualMarkAndClaimCallbacks() {
        val ps = participants(2)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.CLASSIC_90,
                daubMode = DabernaDaubMode.MANUAL
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(1, 3, 5, 7, 9, 2, 4, 6)
        )
        val p1 = sm.state.players.first()
        val targetNumber = p1.cards.first().allNumbers.first()
        var guard = 0
        while (targetNumber !in sm.state.drawnSet && guard < 95) {
            guard++
            sm.applyCommandForActor(p1.playerId, DabernaCommand.DrawNextTile(guard.toLong()))
        }

        var markedNumber: Int? = null
        var claimedPrize: DabernaPrizeType? = null
        var drawCount = 0

        composeRule.setContent {
            JamBaziTheme {
                DabernaGameplayScreen(
                    state = sm.state,
                    viewerPlayerId = p1.playerId,
                    onDrawNextTile = { drawCount++ },
                    onToggleAutoDraw = {},
                    onMarkCell = { _, ci, r, c ->
                        markedNumber = p1.cards[ci].valueAt(r, c)
                    },
                    onClaimPrize = { _, prize -> claimedPrize = prize },
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("daberna_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_card_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_current_tile").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_master_board_button").assertIsDisplayed()

        composeRule.onNodeWithTag("daberna_cell_$targetNumber").performClick()
        assertEquals(targetNumber, markedNumber)

        composeRule.onNodeWithTag("daberna_claim_single_line").performClick()
        assertEquals(DabernaPrizeType.SINGLE_LINE, claimedPrize)

        composeRule.onNodeWithTag("daberna_draw_tile_button").performClick()
        assertEquals(1, drawCount)
    }

    @Test
    fun rendersMultiCardSwitcherTabsAndPartyCallerMasterBoard() {
        val ps = participants(2)
        val multiSm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.MULTI_CARD_90,
                cardsPerPlayer = 2,
                daubMode = DabernaDaubMode.AUTO
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(7, 7, 7, 7, 8, 8, 8, 8)
        )
        multiSm.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(1L))

        composeRule.setContent {
            JamBaziTheme {
                DabernaGameplayScreen(
                    state = multiSm.state,
                    viewerPlayerId = ps[0].playerId,
                    onDrawNextTile = {},
                    onToggleAutoDraw = {},
                    onMarkCell = { _, _, _, _ -> },
                    onClaimPrize = { _, _ -> },
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("daberna_card_tab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_card_tab_1").performClick()
        composeRule.onNodeWithTag("daberna_card_grid").assertIsDisplayed()
    }

    @Test
    fun rendersPartyCallerModeWithEmbedded1To90Board() {
        val ps = participants(1)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.CLASSIC_90,
                partyCallerMode = true,
                autoDrawEnabled = false
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(2, 4, 6, 8, 1, 3, 5, 7)
        )
        sm.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(1L))

        var drew = false
        var toggled = false

        composeRule.setContent {
            JamBaziTheme {
                DabernaGameplayScreen(
                    state = sm.state,
                    viewerPlayerId = ps[0].playerId,
                    onDrawNextTile = { drew = true },
                    onToggleAutoDraw = { toggled = true },
                    onMarkCell = { _, _, _, _ -> },
                    onClaimPrize = { _, _ -> },
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("daberna_party_caller_board").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_draw_tile_button").performClick()
        composeRule.onNodeWithTag("daberna_toggle_autodraw_button").performClick()
        assertTrue(drew)
        assertTrue(toggled)
    }

    @Test
    fun soloSetupDialogLaunchesWithSelectedVariantAndDifficulty() {
        var capturedBots = -1
        var capturedConfig: DabernaRulesConfig? = null
        var capturedDiff: BotDifficulty? = null

        composeRule.setContent {
            JamBaziTheme {
                SoloDabernaSetupDialog(
                    onDismiss = {},
                    onStart = { bots, cfg, diff ->
                        capturedBots = bots
                        capturedConfig = cfg
                        capturedDiff = diff
                    }
                )
            }
        }

        composeRule.onNodeWithTag("solo_daberna_variant_fast_60").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_daberna_daub_auto").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_daberna_bots_4").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_daberna_diff_hard").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_daberna_start_button").performClick()

        assertEquals(4, capturedBots)
        assertEquals(DabernaVariant.FAST_60, capturedConfig?.variant)
        assertEquals(DabernaDaubMode.AUTO, capturedConfig?.daubMode)
        assertEquals(BotDifficulty.HARD, capturedDiff)
    }
}
