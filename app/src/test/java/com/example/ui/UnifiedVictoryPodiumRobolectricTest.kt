package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.game.hokm.HokmConstants
import com.example.game.uno.UnoConstants
import com.example.governance.PlayerId
import com.example.session.MatchAwardResolver
import com.example.session.PodiumPlayerEntry
import com.example.session.UnifiedVictoryPodiumPayload
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.UnifiedVictoryPodiumCard
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.JamBaziTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
class UnifiedVictoryPodiumRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setup() {
        GamePacingConfig.instantForTests = true
    }

    @After
    fun tearDown() {
        GamePacingConfig.instantForTests = false
    }

    private fun sampleThreePlayerPayload(gameId: String = UnoConstants.GAME_ID): UnifiedVictoryPodiumPayload {
        val entries = listOf(
            PodiumPlayerEntry(PlayerId("p1"), "علی", score = 120, rank = 1),
            PodiumPlayerEntry(PlayerId("p2"), "سارا", score = 115, rank = 2, isBot = true),
            PodiumPlayerEntry(PlayerId("p3"), "رضا", score = 70, rank = 3)
        )
        return UnifiedVictoryPodiumPayload(
            gameId = gameId,
            entries = entries,
            awards = MatchAwardResolver.resolveAwards(gameId, entries),
            isSharedFirstPlace = false
        )
    }

    @Test
    fun compactPortrait_rendersAllThreeSlots_awards_andMinTouchTargetButtons() {
        var rematchClicks = 0
        var returnClicks = 0
        val payload = sampleThreePlayerPayload()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalTabletopAnimationsEnabled provides false
            ) {
                JamBaziTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp)
                    ) {
                        UnifiedVictoryPodiumCard(
                            payload = payload,
                            onRematch = { rematchClicks++ },
                            onReturnToLobby = { returnClicks++ }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("unified_victory_podium_card").assertIsDisplayed()
        composeRule.onNodeWithTag("podium_slot_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("podium_slot_p2").assertIsDisplayed()
        composeRule.onNodeWithTag("podium_slot_p3").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_podium_awards_row").assertIsDisplayed()

        composeRule.onNodeWithTag("unified_podium_rematch_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeRule.onNodeWithTag("unified_podium_return_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, rematchClicks)
        assertEquals(1, returnClicks)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-land-mdpi")
    fun landscape_sharedTieBannerAndTwoPlayerDuel_renderCleanly() {
        val entries = listOf(
            PodiumPlayerEntry(PlayerId("p1"), "نگار", score = 7, rank = 1),
            PodiumPlayerEntry(PlayerId("p2"), "کیان", score = 7, rank = 1)
        )
        val payload = UnifiedVictoryPodiumPayload(
            gameId = HokmConstants.GAME_ID,
            entries = entries,
            awards = MatchAwardResolver.resolveAwards(HokmConstants.GAME_ID, entries),
            isSharedFirstPlace = true
        )

        composeRule.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalTabletopAnimationsEnabled provides false
            ) {
                JamBaziTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp)
                    ) {
                        UnifiedVictoryPodiumCard(
                            payload = payload,
                            onRematch = {},
                            onReturnToLobby = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("unified_victory_podium_card").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_podium_tie_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("podium_slot_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("podium_slot_p2").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_podium_rematch_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("unified_podium_return_button").assertHeightIsAtLeast(48.dp)
    }
}
