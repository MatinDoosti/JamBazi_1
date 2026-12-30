package com.example.ui.kahroba

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.kahroba.KahrobaArtMotif
import com.example.game.kahroba.KahrobaCard
import com.example.game.kahroba.KahrobaGem
import com.example.game.kahroba.KahrobaPaymentBreakdown
import com.example.game.kahroba.KahrobaPhase
import com.example.game.kahroba.KahrobaReservedCard
import com.example.game.kahroba.KahrobaRulesConfig
import com.example.game.kahroba.KahrobaRulesEngine
import com.example.game.kahroba.KahrobaVariant
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w915dp-h412dp-xhdpi")
class KahrobaUiRobolectricTest {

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

    @Test
    fun landscapeBoardDisplaysAllColumnsStagesTokensAndGoldFirstReserve() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val ps = listOf(
            GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
        )
        var pickedGems: Set<KahrobaGem>? = null
        var reservedCoords: Pair<Int, Int>? = null
        val currentState by mutableStateOf(
            KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(1, 2, 3, 4))
        )
        assertEquals(KahrobaVariant.MARKET_EXHAUSTION, currentState.variant)

        composeRule.setContent {
            MaterialTheme {
                KahrobaGameplayScreen(
                    state = currentState,
                    viewerPlayerId = p1,
                    isHotseatMultiPlayer = false,
                    soundEffectsEnabled = false,
                    onTakeDifferentGems = { pickedGems = it },
                    onTakeTwoSameGem = {},
                    onReserveBoardCard = { t, s -> reservedCoords = t to s },
                    onReserveDeckTop = {},
                    onPurchaseBoardCard = { _, _ -> },
                    onPurchaseReservedCard = {},
                    onDiscardTokens = {},
                    onSelectNoble = {},
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = {},
                    onExit = {}
                )
            }
        }

        // Zero-scroll Landscape tabletop + 5 color mat columns + bank rail
        composeRule.onNodeWithTag("kahroba_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_card_t1_s0").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_deck_tier_3").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_local_player_tray").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_mat_col_diamond").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_mat_col_sapphire").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_mat_col_emerald").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_mat_col_ruby").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_mat_col_onyx").assertIsDisplayed()

        // Tap 3 different bank chips -> confirm via top bar تایید button
        composeRule.onNodeWithTag("kahroba_bank_diamond").performClick()
        composeRule.onNodeWithTag("kahroba_bank_sapphire").performClick()
        composeRule.onNodeWithTag("kahroba_bank_emerald").performClick()
        composeRule.onNodeWithTag("kahroba_confirm_tokens_btn").assertIsDisplayed().performClick()
        assertEquals(setOf(KahrobaGem.DIAMOND, KahrobaGem.SAPPHIRE, KahrobaGem.EMERALD), pickedGems)

        // Gold-first reserve flow: tap Gold chip -> tap market card -> confirm
        composeRule.onNodeWithTag("kahroba_bank_gold").performClick()
        composeRule.onNodeWithTag("kahroba_card_t1_s0").performClick()
        composeRule.onNodeWithTag("kahroba_confirm_tokens_btn").assertIsDisplayed().performClick()
        assertEquals(1 to 0, reservedCoords)

        // Unaffordable card tap opens inspection popover with Reserve button
        composeRule.onNodeWithTag("kahroba_card_t3_s0").performClick()
        composeRule.onNodeWithTag("kahroba_reserve_card_btn").assertIsDisplayed()
    }

    @Test
    fun paymentPreviewFiltersZeroEntriesAndTierArtHasZeroDuplicates() {
        val payment = KahrobaPaymentBreakdown(
            canAfford = true,
            directGemPaid = mapOf(KahrobaGem.DIAMOND to 2, KahrobaGem.SAPPHIRE to 0, KahrobaGem.ONYX to 0, KahrobaGem.RUBY to 1),
            goldPaid = 0,
            netCostAfterBonuses = mapOf(KahrobaGem.DIAMOND to 2, KahrobaGem.RUBY to 1)
        )
        val formatted = formatKahrobaPaymentFa(payment)
        assertTrue(formatted.contains("2 الماس"))
        assertTrue(formatted.contains("1 سرخ"))
        assertFalse(formatted.contains("0"))
        assertFalse(formatted.contains("کبود"))
        assertFalse(formatted.contains("طلا"))

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val ps = listOf(
            GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
        )
        val state = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(9, 8, 7, 6))
        for (tier in 1..3) {
            val row = state.boardByTier[tier].orEmpty()
            val artMap = resolveTierRowArtIndices(row)
            assertEquals("Row $tier must have 4 unique artworks", 4, artMap.values.toSet().size)
        }
    }

    @Test
    fun victoryDialogRendersAllFourPlayersWithReservePenaltyAndExitButton() {
        val ps = (1..4).map { idx ->
            GameParticipantSnapshot(PlayerId("p$idx"), "بازیکن $idx", idx.toLong(), ParticipantStatus.ACTIVE)
        }
        val base = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(2, 4, 6, 8))
        val penaltyCard = KahrobaCard(90, 3, KahrobaGem.ONYX, 3, mapOf(KahrobaGem.DIAMOND to 6), KahrobaArtMotif.ROYAL_PALACE)
        val players = listOf(
            base.players[0].copy(
                purchasedCards = listOf(KahrobaCard(1, 3, KahrobaGem.RUBY, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE)),
                reservedCards = listOf(KahrobaReservedCard(penaltyCard, isBlindReserved = false))
            ),
            base.players[1].copy(
                purchasedCards = listOf(KahrobaCard(2, 3, KahrobaGem.SAPPHIRE, 4, emptyMap(), KahrobaArtMotif.ROYAL_PALACE))
            ),
            base.players[2].copy(
                purchasedCards = listOf(KahrobaCard(3, 2, KahrobaGem.EMERALD, 3, emptyMap(), KahrobaArtMotif.MERCHANT_SHIP))
            ),
            base.players[3].copy(
                purchasedCards = listOf(KahrobaCard(4, 1, KahrobaGem.DIAMOND, 1, emptyMap(), KahrobaArtMotif.MINE_LANTERN))
            )
        )
        val standings = KahrobaRulesEngine.buildStandings(players, usesCities = false)
        val finishedState = base.copy(
            phase = KahrobaPhase.MATCH_FINISHED,
            players = players,
            standings = standings,
            winnerPlayerId = standings.first().playerId
        )

        composeRule.setContent {
            MaterialTheme {
                KahrobaGameplayScreen(
                    state = finishedState,
                    viewerPlayerId = PlayerId("p1"),
                    onTakeDifferentGems = {},
                    onTakeTwoSameGem = {},
                    onReserveBoardCard = { _, _ -> },
                    onReserveDeckTop = {},
                    onPurchaseBoardCard = { _, _ -> },
                    onPurchaseReservedCard = {},
                    onDiscardTokens = {},
                    onSelectNoble = {},
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("kahroba_victory_dialog").assertIsDisplayed()
        for (i in 1..4) {
            composeRule.onNodeWithTag("kahroba_victory_row_p$i").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("kahroba_victory_exit_btn").assertIsDisplayed()
    }

    @Test
    fun affordableReservedCardExitsReserveModeAndStagesPurchaseAndOpponentsShowGoldAndReserveCount() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val ps = listOf(
            GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
        )
        val resCard = KahrobaCard(55, 1, KahrobaGem.RUBY, 1, mapOf(KahrobaGem.DIAMOND to 2), KahrobaArtMotif.MINE_LANTERN)
        val base = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(3, 6, 9, 12))
        val p1State = base.players[0].copy(
            reservedCards = listOf(KahrobaReservedCard(resCard, isBlindReserved = false)),
            tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(KahrobaGem.DIAMOND to 2)
        )
        val p2State = base.players[1].copy(
            reservedCards = listOf(KahrobaReservedCard(resCard.copy(id = 56), isBlindReserved = false)),
            tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(KahrobaGem.GOLD to 2)
        )
        val stagedState = base.copy(players = listOf(p1State, p2State))
        var boughtReservedId: Int? = null

        composeRule.setContent {
            MaterialTheme {
                KahrobaGameplayScreen(
                    state = stagedState,
                    viewerPlayerId = p1,
                    onTakeDifferentGems = {},
                    onTakeTwoSameGem = {},
                    onReserveBoardCard = { _, _ -> },
                    onReserveDeckTop = {},
                    onPurchaseBoardCard = { _, _ -> },
                    onPurchaseReservedCard = { boughtReservedId = it },
                    onDiscardTokens = {},
                    onSelectNoble = {},
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = {},
                    onExit = {}
                )
            }
        }

        // Opponent card displays Gold token circle and reserve count badge
        composeRule.onNodeWithTag("kahroba_opp_gold_p2", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_opp_reserved_p2", useUnmergedTree = true).assertIsDisplayed()

        // Enter Gold Reserve mode, then tap affordable reserved card -> exits reserve mode & stages purchase in top bar!
        composeRule.onNodeWithTag("kahroba_bank_gold").performClick()
        composeRule.onNodeWithTag("kahroba_reserved_slot_0").performClick()
        composeRule.onNodeWithTag("kahroba_confirm_tokens_btn").assertIsDisplayed().performClick()
        assertEquals(55, boughtReservedId)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscape844x390_displaysBoardWithoutClippingAndTopBarMeetsMinTouchTargets() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val ps = listOf(
            GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
        )
        val state = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(5, 6, 7, 8))
        var guideOpened = false
        var settingsOpened = false
        var exitClicked = false

        composeRule.setContent {
            MaterialTheme {
                KahrobaGameplayScreen(
                    state = state,
                    viewerPlayerId = p1,
                    isHotseatMultiPlayer = false,
                    soundEffectsEnabled = true,
                    onToggleSound = {},
                    onTakeDifferentGems = {},
                    onTakeTwoSameGem = {},
                    onReserveBoardCard = { _, _ -> },
                    onReserveDeckTop = {},
                    onPurchaseBoardCard = { _, _ -> },
                    onPurchaseReservedCard = {},
                    onDiscardTokens = {},
                    onSelectNoble = {},
                    onOpenGuide = { guideOpened = true },
                    onOpenQuickSettings = { settingsOpened = true },
                    onRematch = {},
                    onExit = { exitClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kahroba_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_card_t1_s0").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_deck_tier_3").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_local_player_tray").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_bank_diamond").assertIsDisplayed()

        val density = composeRule.density.density
        listOf("kahroba_exit_btn", "kahroba_sound_btn", "kahroba_guide_btn", "kahroba_settings_btn").forEach { tag ->
            val node = composeRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val bounds = node.fetchSemanticsNode().touchBoundsInRoot
            val widthDp = (bounds.right - bounds.left) / density
            val heightDp = (bounds.bottom - bounds.top) / density
            assertTrue("Expected $tag width >= 48dp, got $widthDp", widthDp >= 47.5f)
            assertTrue("Expected $tag height >= 48dp, got $heightDp", heightDp >= 47.5f)
        }

        composeRule.onNodeWithTag("kahroba_guide_btn").performClick()
        assertTrue(guideOpened)
        composeRule.onNodeWithTag("kahroba_settings_btn").performClick()
        assertTrue(settingsOpened)
        composeRule.onNodeWithTag("kahroba_exit_btn").performClick()
        assertTrue(exitClicked)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortrait320x470_rendersBoardMarketAndTrayWithoutCrash() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val ps = listOf(
            GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
        )
        val state = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(7, 8, 9, 10))

        composeRule.setContent {
            MaterialTheme {
                KahrobaGameplayScreen(
                    state = state,
                    viewerPlayerId = p1,
                    isHotseatMultiPlayer = false,
                    soundEffectsEnabled = false,
                    onTakeDifferentGems = {},
                    onTakeTwoSameGem = {},
                    onReserveBoardCard = { _, _ -> },
                    onReserveDeckTop = {},
                    onPurchaseBoardCard = { _, _ -> },
                    onPurchaseReservedCard = {},
                    onDiscardTokens = {},
                    onSelectNoble = {},
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = {},
                    onExit = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kahroba_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_local_player_tray").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_card_t1_s0").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_bank_diamond").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun victoryDialog_landscape844x390_triggersSideBySideRematchAndExitCallbacks() {
        val finishedState = buildFinishedState()
        var rematchClicked = false
        var exitClicked = false

        composeRule.setContent {
            MaterialTheme {
                KahrobaGameplayScreen(
                    state = finishedState,
                    viewerPlayerId = PlayerId("p1"),
                    onTakeDifferentGems = {},
                    onTakeTwoSameGem = {},
                    onReserveBoardCard = { _, _ -> },
                    onReserveDeckTop = {},
                    onPurchaseBoardCard = { _, _ -> },
                    onPurchaseReservedCard = {},
                    onDiscardTokens = {},
                    onSelectNoble = {},
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = { rematchClicked = true },
                    onExit = { exitClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kahroba_victory_dialog").assertIsDisplayed()
        val rematchNode = composeRule.onNodeWithTag("kahroba_victory_rematch_btn").assertIsDisplayed()
        val exitNode = composeRule.onNodeWithTag("kahroba_victory_exit_btn").assertIsDisplayed()

        val density = composeRule.density.density
        listOf(rematchNode, exitNode).forEach { node ->
            val bounds = node.fetchSemanticsNode().touchBoundsInRoot
            val heightDp = (bounds.bottom - bounds.top) / density
            assertTrue("Expected Victory action height >= 48dp, got $heightDp", heightDp >= 47.5f)
        }

        rematchNode.performClick()
        assertTrue(rematchClicked)
        exitNode.performClick()
        assertTrue(exitClicked)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h470dp-mdpi")
    fun victoryDialog_compactPortrait320x470_showsAllRowsAndRematchExitCallbacks() {
        val finishedState = buildFinishedState()
        var rematchClicked = false
        var exitClicked = false

        composeRule.setContent {
            MaterialTheme {
                KahrobaGameplayScreen(
                    state = finishedState,
                    viewerPlayerId = PlayerId("p1"),
                    onTakeDifferentGems = {},
                    onTakeTwoSameGem = {},
                    onReserveBoardCard = { _, _ -> },
                    onReserveDeckTop = {},
                    onPurchaseBoardCard = { _, _ -> },
                    onPurchaseReservedCard = {},
                    onDiscardTokens = {},
                    onSelectNoble = {},
                    onOpenGuide = {},
                    onOpenQuickSettings = {},
                    onRematch = { rematchClicked = true },
                    onExit = { exitClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kahroba_victory_dialog").assertIsDisplayed()
        for (i in 1..4) {
            composeRule.onNodeWithTag("kahroba_victory_row_p$i").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("kahroba_victory_rematch_btn").assertIsDisplayed().performClick()
        assertTrue(rematchClicked)
        composeRule.onNodeWithTag("kahroba_victory_exit_btn").assertIsDisplayed().performClick()
        assertTrue(exitClicked)
    }

    private fun buildFinishedState() = run {
        val ps = (1..4).map { idx ->
            GameParticipantSnapshot(PlayerId("p$idx"), "بازیکن $idx", idx.toLong(), ParticipantStatus.ACTIVE)
        }
        val base = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(2, 4, 6, 8))
        val penaltyCard = KahrobaCard(90, 3, KahrobaGem.ONYX, 3, mapOf(KahrobaGem.DIAMOND to 6), KahrobaArtMotif.ROYAL_PALACE)
        val players = listOf(
            base.players[0].copy(
                purchasedCards = listOf(KahrobaCard(1, 3, KahrobaGem.RUBY, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE)),
                reservedCards = listOf(KahrobaReservedCard(penaltyCard, isBlindReserved = false))
            ),
            base.players[1].copy(
                purchasedCards = listOf(KahrobaCard(2, 3, KahrobaGem.SAPPHIRE, 4, emptyMap(), KahrobaArtMotif.ROYAL_PALACE))
            ),
            base.players[2].copy(
                purchasedCards = listOf(KahrobaCard(3, 2, KahrobaGem.EMERALD, 3, emptyMap(), KahrobaArtMotif.MERCHANT_SHIP))
            ),
            base.players[3].copy(
                purchasedCards = listOf(KahrobaCard(4, 1, KahrobaGem.DIAMOND, 1, emptyMap(), KahrobaArtMotif.MINE_LANTERN))
            )
        )
        val standings = KahrobaRulesEngine.buildStandings(players, usesCities = false)
        base.copy(
            phase = KahrobaPhase.MATCH_FINISHED,
            players = players,
            standings = standings,
            winnerPlayerId = standings.first().playerId
        )
    }

    @Test
    fun phase111_kahrobaWebpAssetsDecodeWithinSizeBudgets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.bg_kahroba_gem_atelier, opts)
        assertTrue("bg_kahroba_gem_atelier must decode", opts.outWidth > 0 && opts.outHeight > 0)
        val (bgW, bgH) = readWebpDimensions(context, R.drawable.bg_kahroba_gem_atelier)
        assertEquals("bg_kahroba_gem_atelier width", 960, bgW)
        assertEquals("bg_kahroba_gem_atelier height", 540, bgH)

        listOf(R.drawable.ic_kahroba_crown_noble, R.drawable.ic_kahroba_gem_cluster).forEach { resId ->
            val spriteOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, spriteOpts)
            assertTrue("Sprite $resId must decode", spriteOpts.outWidth > 0 && spriteOpts.outHeight > 0)
            val (w, h) = readWebpDimensions(context, resId)
            assertEquals("Expected sprite width 144", 144, w)
            assertEquals("Expected sprite height 144", 144, h)
        }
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
            else -> error("Unexpected WebP chunk $fourcc for resId=$resId")
        }
    }

    @Test
    fun soloSetupDialog_oneTapCitiesPresetAppliesVariantBotsAndHardDifficulty() {
        var startedBots: Int? = null
        var startedConfig: KahrobaRulesConfig? = null
        var startedDiff: BotDifficulty? = null

        composeRule.setContent {
            MaterialTheme {
                SoloKahrobaSetupDialog(
                    onDismiss = {},
                    onStart = { bots, cfg, diff ->
                        startedBots = bots
                        startedConfig = cfg
                        startedDiff = diff
                    }
                )
            }
        }
        composeRule.onNodeWithTag("solo_kahroba_preset_cities").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_kahroba_start_btn").performClick()

        assertEquals(3, startedBots)
        assertEquals(KahrobaVariant.CITIES_OF_KAHROBA, startedConfig?.variant)
        assertEquals(BotDifficulty.HARD, startedDiff)
    }
}
