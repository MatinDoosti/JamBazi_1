package com.example.ui.kahroba

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.game.core.GameParticipantSnapshot
import com.example.game.kahroba.KahrobaGem
import com.example.game.kahroba.KahrobaPaymentBreakdown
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
}
