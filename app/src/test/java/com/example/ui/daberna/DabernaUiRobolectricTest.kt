package com.example.ui.daberna

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.R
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

    @Test
    fun togglesMasterBoardDialogAndClosesCleanly() {
        val ps = participants(2)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.CLASSIC_90,
                daubMode = DabernaDaubMode.MANUAL
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(9, 8, 7, 6, 5, 4, 3, 2)
        )
        sm.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(1L))
        sm.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(2L))

        composeRule.setContent {
            JamBaziTheme {
                DabernaGameplayScreen(
                    state = sm.state,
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

        composeRule.onNodeWithTag("daberna_master_board_button").performClick()
        composeRule.onNodeWithTag("daberna_master_board_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_party_caller_board").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_master_board_close").performClick()
        composeRule.onNodeWithTag("daberna_card_grid").assertIsDisplayed()
    }

    @Test
    fun nineColumnTicketPreservesStrictLtrColumnOrder() {
        val ps = participants(2)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.CLASSIC_90,
                daubMode = DabernaDaubMode.MANUAL
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(4, 5, 6, 7, 8, 9, 1, 2)
        )
        val card = sm.state.players.first().cards.first()
        val firstColNum = (0 until card.rows).firstNotNullOf { card.valueAt(it, 0) }
        val lastColNum = (0 until card.rows).firstNotNullOf { card.valueAt(it, 8) }

        composeRule.setContent {
            JamBaziTheme {
                DabernaGameplayScreen(
                    state = sm.state,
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

        val leftBounds = composeRule.onNodeWithTag("daberna_cell_$firstColNum").getUnclippedBoundsInRoot()
        val rightBounds = composeRule.onNodeWithTag("daberna_cell_$lastColNum").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected column 0 ($firstColNum) left=${leftBounds.left} < column 8 ($lastColNum) left=${rightBounds.left}",
            leftBounds.left < rightBounds.left
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeTabletopRendersAllZonesWithoutClipping() {
        val ps = participants(3)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.CLASSIC_90,
                daubMode = DabernaDaubMode.MANUAL
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(11, 13, 17, 19, 23, 29, 31, 37)
        )
        sm.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(1L))
        sm.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(2L))

        composeRule.setContent {
            JamBaziTheme {
                DabernaGameplayScreen(
                    state = sm.state,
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

        composeRule.onNodeWithTag("daberna_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_current_tile").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_recent_calls_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_opponent_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_card_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_claim_single_line").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_claim_double_line").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_claim_daberna").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_draw_tile_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h470dp-mdpi")
    fun compactViewportRendersCoreControlsAndTicket() {
        val ps = participants(2)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.CLASSIC_90,
                daubMode = DabernaDaubMode.MANUAL
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(3, 1, 4, 1, 5, 9, 2, 6)
        )
        sm.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(1L))

        composeRule.setContent {
            JamBaziTheme {
                DabernaGameplayScreen(
                    state = sm.state,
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

        composeRule.onNodeWithTag("daberna_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_current_tile").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_card_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_claim_daberna").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_draw_tile_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryModalShowsRankingsAndActionButtons() {
        val ps = participants(3)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.CLASSIC_90,
                daubMode = DabernaDaubMode.AUTO
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(21, 22, 23, 24, 25, 26, 27, 28)
        )
        var guard = 0
        while (sm.state.phase != com.example.game.daberna.DabernaPhase.MATCH_FINISHED && guard < 95) {
            guard++
            sm.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(guard.toLong()))
            val p1 = sm.state.players.first()
            DabernaPrizeType.entries.forEach { prize ->
                if (!sm.state.isPrizeAwarded(prize) && p1.canClaimPrize(prize, sm.state.drawnSet)) {
                    sm.applyCommandForActor(p1.playerId, DabernaCommand.ClaimPrize(prize, guard.toLong()))
                }
            }
        }
        assertEquals(com.example.game.daberna.DabernaPhase.MATCH_FINISHED, sm.state.phase)

        var rematchClicked = false
        var exitClicked = false

        composeRule.setContent {
            JamBaziTheme {
                DabernaGameplayScreen(
                    state = sm.state,
                    viewerPlayerId = ps[0].playerId,
                    onDrawNextTile = {},
                    onToggleAutoDraw = {},
                    onMarkCell = { _, _, _, _ -> },
                    onClaimPrize = { _, _ -> },
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = { rematchClicked = true },
                    onExit = { exitClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("daberna_result_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithText("خروج").assertIsDisplayed()
        composeRule.onNodeWithTag("daberna_victory_rematch_btn").performClick()
        composeRule.onNodeWithTag("daberna_victory_exit_btn").performClick()
        assertTrue(rematchClicked)
        assertTrue(exitClicked)
    }

    @Test
    fun phase112_dabernaWebpAssetsDecodeWithinSizeBudgets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.bg_daberna_salon_table, opts)
        assertTrue("bg_daberna_salon_table must decode", opts.outWidth > 0 && opts.outHeight > 0)
        val (bgW, bgH) = readWebpDimensions(context, R.drawable.bg_daberna_salon_table)
        assertEquals("bg_daberna_salon_table width", 960, bgW)
        assertEquals("bg_daberna_salon_table height", 540, bgH)

        listOf(
            R.drawable.ic_daberna_velvet_pouch,
            R.drawable.ic_daberna_prize_ribbon
        ).forEach { resId ->
            val spriteOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, spriteOpts)
            assertTrue("Sprite $resId must decode", spriteOpts.outWidth > 0 && spriteOpts.outHeight > 0)
            val (w, h) = readWebpDimensions(context, resId)
            assertEquals("Expected sprite width 144", 144, w)
            assertEquals("Expected sprite height 144", 144, h)
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h470dp-mdpi")
    fun phase112_soloDabernaQuickPresetAppliesConfigAndMeetsTouchTarget() {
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

        val presetNode = composeRule.onNodeWithTag("solo_daberna_preset_multi_pro").performScrollTo()
        presetNode.assertIsDisplayed()
        val bounds = presetNode.getUnclippedBoundsInRoot()
        assertTrue("Expected preset height >= 48dp, got ${bounds.bottom - bounds.top}", (bounds.bottom - bounds.top).value >= 47.5f)

        presetNode.performClick()
        composeRule.onNodeWithTag("solo_daberna_start_button").performClick()

        assertEquals(4, capturedBots)
        assertEquals(DabernaVariant.MULTI_CARD_90, capturedConfig?.variant)
        assertEquals(2, capturedConfig?.cardsPerPlayer)
        assertEquals(DabernaDaubMode.MANUAL, capturedConfig?.daubMode)
        assertEquals(BotDifficulty.HARD, capturedDiff)
    }

    private fun readWebpDimensions(context: Context, resId: Int): Pair<Int, Int> {
        val header = context.resources.openRawResource(resId).use { it.readNBytes(30) }
        val fourcc = String(header, 12, 4, Charsets.US_ASCII)
        return when (fourcc) {
            "VP8X" -> {
                val w = 1 + ((header[24].toInt() and 0xFF) or ((header[25].toInt() and 0xFF) shl 8) or ((header[26].toInt() and 0xFF) shl 16))
                val h = 1 + ((header[27].toInt() and 0xFF) or ((header[28].toInt() and 0xFF) shl 8) or ((header[29].toInt() and 0xFF) shl 16))
                w to h
            }
            "VP8 " -> {
                val w = ((header[26].toInt() and 0xFF) or ((header[27].toInt() and 0xFF) shl 8)) and 0x3FFF
                val h = ((header[28].toInt() and 0xFF) or ((header[29].toInt() and 0xFF) shl 8)) and 0x3FFF
                w to h
            }
            else -> error("Unsupported WebP chunk $fourcc")
        }
    }
}
