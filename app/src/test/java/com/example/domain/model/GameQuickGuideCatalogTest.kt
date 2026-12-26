package com.example.domain.model

import com.example.core.gameapi.DefaultGameRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameQuickGuideCatalogTest {

    @Test
    fun allRegisteredGames_haveCompleteQuickGuide() {
        val registry = DefaultGameRegistry.create()
        val registeredIds = registry.catalogGames().map { it.id }.toSet()
        assertEquals("Expected 17 registered games", 17, registeredIds.size)

        val allGuides = GameQuickGuideCatalog.allGuides()
        assertEquals(registeredIds.size, allGuides.size)
        assertEquals(registeredIds, allGuides.map { it.gameId }.toSet())

        registeredIds.forEach { gameId ->
            val guide = GameQuickGuideCatalog.guideFor(gameId)
            assertNotNull("Missing quick guide for $gameId", guide)
            requireNotNull(guide)

            assertTrue("titleFa blank for $gameId", guide.titleFa.isNotBlank())
            assertTrue("goalFa blank for $gameId", guide.goalFa.isNotBlank())
            assertTrue("estimatedReadSeconds invalid for $gameId", guide.estimatedReadSeconds in 15..90)
            assertTrue("proTipFa blank for $gameId", guide.proTipFa.isNotBlank())

            assertTrue(
                "Expected 3..4 steps for $gameId, got ${guide.steps.size}",
                guide.steps.size in 3..4
            )
            guide.steps.forEachIndexed { idx, step ->
                assertEquals("Non-sequential stepNumber for $gameId", idx + 1, step.stepNumber)
                assertTrue("badgeFa blank for $gameId step ${idx + 1}", step.badgeFa.isNotBlank())
                assertTrue("titleFa blank for $gameId step ${idx + 1}", step.titleFa.isNotBlank())
                assertTrue("summaryFa blank for $gameId step ${idx + 1}", step.summaryFa.isNotBlank())
                assertTrue("concreteExampleFa blank for $gameId step ${idx + 1}", step.concreteExampleFa.isNotBlank())
            }

            val qc = guide.quickCheck
            assertTrue("quickCheck questionFa blank for $gameId", qc.questionFa.isNotBlank())
            assertTrue("quickCheck options < 2 for $gameId", qc.optionsFa.size >= 2)
            assertTrue(
                "quickCheck correctOptionIndex out of range for $gameId",
                qc.correctOptionIndex in qc.optionsFa.indices
            )
            qc.optionsFa.forEachIndexed { i, opt ->
                assertTrue("quickCheck option $i blank for $gameId", opt.isNotBlank())
            }
            assertTrue("quickCheck explanationFa blank for $gameId", qc.explanationFa.isNotBlank())
        }
    }

    @Test
    fun guideFor_unknownGameId_returnsNull() {
        assertNull(GameQuickGuideCatalog.guideFor("non_existent_game"))
        assertNull(GameQuickGuideCatalog.guideFor(""))
    }
}
