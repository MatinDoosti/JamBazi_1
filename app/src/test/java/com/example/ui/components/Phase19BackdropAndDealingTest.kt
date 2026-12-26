package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase19BackdropAndDealingTest {

    @Test
    fun gameBackdropMapping_coversAllTenGamesAndReturnsNullForUnknown() {
        val gameIds = listOf(
            "haft_khabis",
            "uno",
            "chahar_barg",
            "hokm",
            "yogi",
            "khafashi",
            "dots_and_boxes",
            "mensch",
            "esm_famil",
            "codenames",
            "spy",
            "pantomime",
            "snakes_and_ladders",
            "sher_yadet_nare",
            "tajer_shahr",
            "chess",
            "battleship",
            "football",
            "bluff",
            "trivia",
            "gol_ya_pooch",
            "daberna",
            "kahroba"
        )

        val resNames = gameIds.map { id ->
            val name = gameBackdropResName(id)
            assertNotNull("Expected backdrop name for $id", name)
            assertNotNull("Expected drawable resource id for $id", gameBackdropDrawableRes(id))
            name!!
        }

        assertEquals(23, resNames.size)
        // Phase 37A: haft_khabis and hokm intentionally share the crimson Persian carpet backdrop.
        assertEquals(22, resNames.toSet().size)
        assertEquals("bg_card_pantomime", gameBackdropResName("pantomime"))
        assertEquals("bg_card_snakes_and_ladders", gameBackdropResName("snakes_and_ladders"))
        assertEquals("bg_card_sher_yadet_nare", gameBackdropResName("sher_yadet_nare"))
        assertEquals("bg_card_tajer_shahr", gameBackdropResName("tajer_shahr"))
        assertEquals("bg_card_chess", gameBackdropResName("chess"))
        assertEquals("bg_card_battleship", gameBackdropResName("battleship"))
        assertEquals("bg_card_football", gameBackdropResName("football"))
        assertEquals("bg_card_bluff", gameBackdropResName("bluff"))
        assertEquals("bg_card_trivia", gameBackdropResName("trivia"))
        assertEquals("bg_card_gol_ya_pooch", gameBackdropResName("gol_ya_pooch"))
        assertEquals("bg_card_daberna", gameBackdropResName("daberna"))
        assertEquals("bg_card_kahroba", gameBackdropResName("kahroba"))
        assertEquals("bg_chahar_barg_crimson_carpet", gameBackdropResName("haft_khabis"))
        assertEquals("bg_chahar_barg_crimson_carpet", gameBackdropResName("hokm"))
        assertNull(gameBackdropResName("unknown_game"))
        assertNull(gameBackdropDrawableRes("unknown_game"))
    }

    @Test
    fun roundRobinDealPlan_alternatesSeatsAndDealsStarterTableCardLast() {
        val plan = TabletopDealingPlanner.buildRoundRobinDealPlan(
            dealKey = "uno:round1",
            localHandCount = 7,
            opponentHandCounts = listOf(7, 7),
            includeStarterTableCard = true,
            staggerMs = 70,
            flightMs = 250
        )

        assertEquals(22, plan.items.size)
        assertEquals(DealtCardTargetKind.CENTER_TABLE, plan.items.last().targetKind)
        assertEquals(7, plan.items.count { it.targetKind == DealtCardTargetKind.LOCAL_HAND })
        assertEquals(14, plan.items.count { it.targetKind == DealtCardTargetKind.OPPONENT_SEAT })
        assertEquals(21 * 70 + 250, plan.totalDurationMs)

        // اولین موج باید بین حریفان و بازیکن محلی به‌ترتیب پخش شود
        assertEquals(DealtCardTargetKind.OPPONENT_SEAT, plan.items[0].targetKind)
        assertEquals(0, plan.items[0].opponentSeatIndex)
        assertEquals(DealtCardTargetKind.OPPONENT_SEAT, plan.items[1].targetKind)
        assertEquals(1, plan.items[1].opponentSeatIndex)
        assertEquals(DealtCardTargetKind.LOCAL_HAND, plan.items[2].targetKind)
        assertEquals(0, plan.items[2].targetSlotIndex)
    }

    @Test
    fun chaharBargWavePlan_dealsFourTableCardsOnlyInWaveOne() {
        val wave1 = TabletopDealingPlanner.buildChaharBargWavePlan(
            dealKey = "cb:r1:w1",
            waveIndex = 1,
            localHandCount = 4,
            opponentHandCounts = listOf(4)
        )
        val wave2 = TabletopDealingPlanner.buildChaharBargWavePlan(
            dealKey = "cb:r1:w2",
            waveIndex = 2,
            localHandCount = 4,
            opponentHandCounts = listOf(4)
        )

        assertEquals(12, wave1.items.size)
        assertEquals(4, wave1.items.count { it.targetKind == DealtCardTargetKind.CENTER_TABLE })
        assertEquals(0, TabletopDealingPlanner.revealedTableCount(wave1, elapsedMs = 0, animationsEnabled = true, skipped = false))
        assertEquals(4, TabletopDealingPlanner.revealedTableCount(wave1, elapsedMs = 0, animationsEnabled = true, skipped = true))

        assertEquals(8, wave2.items.size)
        assertEquals(0, wave2.items.count { it.targetKind == DealtCardTargetKind.CENTER_TABLE })
    }

    @Test
    fun dealController_hidesUndeliveredCardsUntilLandedAndCompletesOnSkip() {
        val plan = TabletopDealingPlanner.buildRoundRobinDealPlan(
            dealKey = "hk:round1",
            localHandCount = 7,
            opponentHandCounts = listOf(7),
            includeStarterTableCard = true
        )
        val controller = TabletopDealController(plan = plan, animationsEnabled = true)

        assertTrue(controller.isDealing)
        assertFalse(controller.isLocalCardRevealed(index = 0, totalLocalCards = 7))
        assertFalse(controller.isTableCardRevealed(index = 0))
        assertEquals(0, TabletopDealingPlanner.revealedLocalCount(plan, elapsedMs = 0, animationsEnabled = true, skipped = false))

        controller.skip()

        assertFalse(controller.isDealing)
        assertTrue(controller.isLocalCardRevealed(index = 0, totalLocalCards = 7))
        assertTrue(controller.isLocalCardRevealed(index = 6, totalLocalCards = 7))
        assertTrue(controller.isTableCardRevealed(index = 0))
        assertEquals(7, TabletopDealingPlanner.revealedLocalCount(plan, elapsedMs = 0, animationsEnabled = true, skipped = true))
    }

    @Test
    fun quadraticBezier_interpolatesEndpointsAndMidpointControlInfluence() {
        val start = Offset(0f, 100f)
        val control = Offset(50f, 0f)
        val end = Offset(100f, 100f)

        assertEquals(start, TabletopDealingPlanner.quadraticBezier(start, control, end, 0f))
        assertEquals(end, TabletopDealingPlanner.quadraticBezier(start, control, end, 1f))

        val mid = TabletopDealingPlanner.quadraticBezier(start, control, end, 0.5f)
        assertEquals(50f, mid.x, 0.001f)
        assertEquals(50f, mid.y, 0.001f)
    }
}
