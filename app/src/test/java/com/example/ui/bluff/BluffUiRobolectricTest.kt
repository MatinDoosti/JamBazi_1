package com.example.ui.bluff

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.domain.model.BotDifficulty
import com.example.game.bluff.BluffCommand
import com.example.game.bluff.BluffPhase
import com.example.game.bluff.BluffRulesConfig
import com.example.game.bluff.BluffStateMachine
import com.example.game.bluff.BluffVariant
import com.example.game.carddeck.PlayingRank
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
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
    fun tableRenders_selectCardAndRank_andSubmitClaimWorks() {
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
        composeRule.onNodeWithTag("bluff_center_pile").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_rank_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_hand_fan").assertIsDisplayed()

        // Choose Queen medallion explicitly and submit the selected card.
        composeRule.onNodeWithTag("bluff_rank_Q").performClick()
        composeRule.onNodeWithTag("bluff_card_${targetCard.toCode()}").performClick()
        composeRule.onNodeWithTag("bluff_submit_claim_btn").assertIsEnabled().performClick()

        assertEquals(listOf(targetCard.toCode()), submittedIds)
        assertEquals(PlayingRank.QUEEN, submittedRank)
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

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollTable_rendersAllZonesInsideViewport() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = sampleParticipants(),
            matchSeed = byteArrayOf(5, 9, 13, 17)
        )
        val viewer = sm.state.activePlayerId
        val p1 = viewer
        val c1 = sm.state.handOf(p1).first()
        sm.applyCommandForActor(p1, BluffCommand.PlayClaim(listOf(c1.toCode()), PlayingRank.KING, 100L))
        val nextViewer = sm.state.activePlayerId

        composeRule.setContent {
            JamBaziTheme {
                BluffGameplayScreen(
                    state = sm.state.redactedForViewer(nextViewer),
                    viewerPlayerId = nextViewer,
                    onPlayClaim = { _, _ -> },
                    onCallBluff = {},
                    onPassTurn = {},
                    onAcknowledgeReveal = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("bluff_landscape_table").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_claim_medallion").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_center_pile").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_pile_count_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_hand_fan").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_submit_claim_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_call_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_pass_btn").assertIsDisplayed()

        // Verify key controls stay within 390dp height with no vertical overflow/clipping.
        val handBounds = composeRule.onNodeWithTag("bluff_hand_fan").getUnclippedBoundsInRoot()
        val callBounds = composeRule.onNodeWithTag("bluff_call_btn").getUnclippedBoundsInRoot()
        val passBounds = composeRule.onNodeWithTag("bluff_pass_btn").getUnclippedBoundsInRoot()
        assertTrue("Hand bottom (${handBounds.bottom}) must stay inside 390dp", handBounds.bottom <= 390.dp)
        assertTrue("Call button bottom (${callBounds.bottom}) must stay inside 390dp", callBounds.bottom <= 390.dp)
        assertTrue("Pass button bottom (${passBounds.bottom}) must stay inside 390dp", passBounds.bottom <= 390.dp)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersCleanlyWithDangerBadge() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = sampleParticipants(),
            matchSeed = byteArrayOf(7, 11, 19, 23)
        )
        val viewer = sm.state.activePlayerId
        val rivalId = sm.state.seatOrder.first { it != viewer }
        val baseState = sm.state.redactedForViewer(viewer)
        val urgentState = baseState.copy(
            handCounts = baseState.handCounts.toMutableMap().apply { put(rivalId, 1) }
        )

        composeRule.setContent {
            JamBaziTheme {
                BluffGameplayScreen(
                    state = urgentState,
                    viewerPlayerId = viewer,
                    onPlayClaim = { _, _ -> },
                    onCallBluff = {},
                    onPassTurn = {},
                    onAcknowledgeReveal = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("bluff_portrait_table").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_rank_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_rank_A").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_rank_K").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_center_pile").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_hand_fan").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_submit_claim_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_call_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_pass_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_danger_badge_${rivalId.value}").assertIsDisplayed()

        val handBounds = composeRule.onNodeWithTag("bluff_hand_fan").getUnclippedBoundsInRoot()
        assertTrue("Compact hand bottom (${handBounds.bottom}) must stay inside 470dp", handBounds.bottom <= 470.dp)
    }

    @Test
    fun challengeRevealOverlay_caughtBluff_displaysVerdictCardsAndContinues() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = sampleParticipants(),
            matchSeed = byteArrayOf(2, 4, 6, 8)
        )
        val p1 = sm.state.activePlayerId
        val c1 = sm.state.handOf(p1).first()
        // Intentionally claim a different rank so this is guaranteed to be a caught bluff.
        val fakeRank = PlayingRank.entries.first { it != c1.rank }
        sm.applyCommandForActor(p1, BluffCommand.PlayClaim(listOf(c1.toCode()), fakeRank, 100L))
        val p2 = sm.state.activePlayerId
        sm.applyCommandForActor(p2, BluffCommand.CallBluff(200L))

        assertEquals(BluffPhase.CHALLENGE_REVEAL, sm.state.phase)
        var continued = false

        composeRule.setContent {
            JamBaziTheme {
                BluffGameplayScreen(
                    state = sm.state.redactedForViewer(p2),
                    viewerPlayerId = p2,
                    onPlayClaim = { _, _ -> },
                    onCallBluff = {},
                    onPassTurn = {},
                    onAcknowledgeReveal = { continued = true },
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("bluff_reveal_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_reveal_verdict_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_reveal_card_0").assertIsDisplayed()
        composeRule.onNodeWithText("دروغ گفت! بلوفش لو رفت!").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_reveal_continue_btn").assertIsEnabled().performClick()
        assertTrue(continued)
    }

    @Test
    fun challengeRevealOverlay_truthfulClaim_displaysHonestVerdict() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = sampleParticipants(),
            matchSeed = byteArrayOf(3, 6, 9, 12)
        )
        val p1 = sm.state.activePlayerId
        val c1 = sm.state.handOf(p1).first()
        // Claim exact matching rank -> truthful play!
        sm.applyCommandForActor(p1, BluffCommand.PlayClaim(listOf(c1.toCode()), c1.rank, 100L))
        val p2 = sm.state.activePlayerId
        sm.applyCommandForActor(p2, BluffCommand.CallBluff(200L))

        assertEquals(BluffPhase.CHALLENGE_REVEAL, sm.state.phase)

        composeRule.setContent {
            JamBaziTheme {
                BluffGameplayScreen(
                    state = sm.state.redactedForViewer(p2),
                    viewerPlayerId = p2,
                    onPlayClaim = { _, _ -> },
                    onCallBluff = {},
                    onPassTurn = {},
                    onAcknowledgeReveal = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("bluff_reveal_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("bluff_reveal_verdict_banner").assertIsDisplayed()
        composeRule.onNodeWithText("راست گفت! ادعا درست بود!").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryDialog_displaysRankingsAndCallbacks() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = sampleParticipants(),
            matchSeed = byteArrayOf(12, 15, 18, 21)
        )
        val winner = PlayerId("p1")
        val standings = listOf(
            PlayerMatchStanding(playerId = PlayerId("p1"), totalScore = 52, rank = 1),
            PlayerMatchStanding(playerId = PlayerId("p2"), totalScore = 49, rank = 2),
            PlayerMatchStanding(playerId = PlayerId("p3"), totalScore = 47, rank = 3),
            PlayerMatchStanding(playerId = PlayerId("p4"), totalScore = 44, rank = 4)
        )
        val finishedState = sm.state.redactedForViewer(winner).copy(
            phase = BluffPhase.MATCH_FINISHED,
            winnerPlayerId = winner,
            standings = standings,
            handCounts = mapOf(
                PlayerId("p1") to 0,
                PlayerId("p2") to 3,
                PlayerId("p3") to 5,
                PlayerId("p4") to 8
            ),
            burnedCardCount = 4
        )

        var rematchClicked = false
        var exitClicked = false

        composeRule.setContent {
            JamBaziTheme {
                BluffGameplayScreen(
                    state = finishedState,
                    viewerPlayerId = winner,
                    onPlayClaim = { _, _ -> },
                    onCallBluff = {},
                    onPassTurn = {},
                    onAcknowledgeReveal = {},
                    onRematch = { rematchClicked = true },
                    onExit = { exitClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("bluff_results_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("پیروزی درخشان!").assertIsDisplayed()
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithText("خروج").assertIsDisplayed()

        composeRule.onNodeWithTag("bluff_victory_rematch_btn").performClick()
        composeRule.onNodeWithTag("bluff_victory_exit_btn").performClick()

        assertTrue(rematchClicked)
        assertTrue(exitClicked)
    }

    @Test
    fun phase111_bluffWebpAssetsDecodeWithinSizeBudgets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.bg_bluff_crimson_felt, opts)
        assertTrue("bg_bluff_crimson_felt must decode", opts.outWidth > 0 && opts.outHeight > 0)
        val (bgW, bgH) = readWebpDimensions(context, R.drawable.bg_bluff_crimson_felt)
        assertEquals("bg_bluff_crimson_felt width", 960, bgW)
        assertEquals("bg_bluff_crimson_felt height", 540, bgH)

        listOf(R.drawable.ic_bluff_mask_emblem, R.drawable.ic_bluff_caught_stamp).forEach { resId ->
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
    fun soloSetupDialog_oneTapFast32PresetAppliesExpectedConfig() {
        var startedBots: Int? = null
        var startedConfig: BluffRulesConfig? = null
        var startedDiff: BotDifficulty? = null

        composeRule.setContent {
            JamBaziTheme {
                SoloBluffSetupDialog(
                    onStartSoloMatch = { bots, cfg, diff ->
                        startedBots = bots
                        startedConfig = cfg
                        startedDiff = diff
                    },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("solo_bluff_preset_fast32").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_bluff_start_btn").performClick()

        assertEquals(2, startedBots)
        assertEquals(BluffVariant.FAST_32_DECK, startedConfig?.variant)
        assertEquals(BotDifficulty.MEDIUM, startedDiff)
    }
}
