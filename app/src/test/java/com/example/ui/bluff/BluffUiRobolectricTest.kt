package com.example.ui.bluff

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.game.bluff.BluffCommand
import com.example.game.bluff.BluffRulesConfig
import com.example.game.bluff.BluffStateMachine
import com.example.game.bluff.BluffVariant
import com.example.game.carddeck.PlayingRank
import com.example.game.core.GameParticipantSnapshot
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.JamBaziTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BluffUiRobolectricTest {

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

    private fun sampleParticipants(): List<GameParticipantSnapshot> = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "علی", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "مریم", 2L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p3"), "سارا", 3L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p4"), "رضا", 4L, ParticipantStatus.ACTIVE)
    )

    @Test
    fun tableRenders_selectCard_andSubmitClaimWorks() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = sampleParticipants(),
            matchSeed = byteArrayOf(10, 20, 30, 40)
        )
        val viewer = sm.state.activePlayerId
        // Pick the rightmost card in the LTR fan so it is fully uncovered at its center touch point.
        val targetCard = sm.state.handOf(viewer).last()
        var submittedIds: List<String>? = null
        var submittedRank: PlayingRank? = null

        composeRule.setContent {
            JamBaziTheme {
                BluffGameplayScreen(
                    state = sm.state.redactedForViewer(viewer),
                    viewerPlayerId = viewer,
                    onPlayClaim = { ids, rank ->
                        submittedIds = ids
                        submittedRank = rank
                    },
                    onCallBluff = {},
                    onPassTurn = {},
                    onAcknowledgeReveal = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("bluff_claim_medallion").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_hand_fan").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_card_${targetCard.toCode()}").performClick()
        composeRule.onNodeWithTag("bluff_submit_claim_btn").assertIsEnabled().performClick()

        assertEquals(listOf(targetCard.toCode()), submittedIds)
        assertNotNull(submittedRank)
    }

    @Test
    fun callBluffButton_enabledAfterOpponentPlay_andInvokesCallback() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = sampleParticipants(),
            matchSeed = byteArrayOf(1, 3, 5, 7)
        )
        val p1 = sm.state.activePlayerId
        val c1 = sm.state.handOf(p1).first()
        sm.applyCommandForActor(p1, BluffCommand.PlayClaim(listOf(c1.toCode()), PlayingRank.ACE, 100L))
        val p2 = sm.state.activePlayerId
        var called = false

        composeRule.setContent {
            JamBaziTheme {
                BluffGameplayScreen(
                    state = sm.state.redactedForViewer(p2),
                    viewerPlayerId = p2,
                    onPlayClaim = { _, _ -> },
                    onCallBluff = { called = true },
                    onPassTurn = {},
                    onAcknowledgeReveal = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("bluff_pile_count_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_call_btn").assertIsEnabled().performClick()
        assertTrue(called)
    }
}
