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
import com.example.game.kahroba.KahrobaRulesEngine
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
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
    fun rendersMarketBoardStages3DifferentTokensAndOpensCardSheet() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val ps = listOf(
            GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
        )
        var pickedGems: Set<KahrobaGem>? = null
        var currentState by mutableStateOf(
            KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(1, 2, 3, 4))
        )

        composeRule.setContent {
            MaterialTheme {
                KahrobaGameplayScreen(
                    state = currentState,
                    viewerPlayerId = p1,
                    isHotseatMultiPlayer = false,
                    soundEffectsEnabled = false,
                    onTakeDifferentGems = { pickedGems = it },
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

        // Core market & deck elements visible
        composeRule.onNodeWithTag("kahroba_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_card_t1_s0").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_deck_tier_3").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_local_player_tray").assertIsDisplayed()

        // Tap 3 different 3D poker-chip tokens and confirm pickup
        composeRule.onNodeWithTag("kahroba_bank_diamond").performClick()
        composeRule.onNodeWithTag("kahroba_bank_sapphire").performClick()
        composeRule.onNodeWithTag("kahroba_bank_emerald").performClick()
        composeRule.onNodeWithTag("kahroba_confirm_tokens_btn").assertIsDisplayed().performClick()

        assertEquals(
            setOf(KahrobaGem.DIAMOND, KahrobaGem.SAPPHIRE, KahrobaGem.EMERALD),
            pickedGems
        )

        // Open enlarged 3D card inspection sheet
        composeRule.onNodeWithTag("kahroba_card_t1_s0").performClick()
        composeRule.onNodeWithTag("kahroba_buy_card_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("kahroba_reserve_card_btn").assertIsDisplayed()
    }
}
