package com.example.game.kahroba

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KahrobaDeckCatalogTest {

    @Test
    fun canonicalDeckHasExact90UniqueCardsWithBalancedDistribution() {
        val cards = KahrobaDeckCatalog.allCards
        assertEquals(90, cards.size)
        assertEquals(90, cards.map { it.id }.toSet().size)

        val t1 = cards.filter { it.tier == 1 }
        val t2 = cards.filter { it.tier == 2 }
        val t3 = cards.filter { it.tier == 3 }
        assertEquals(40, t1.size)
        assertEquals(30, t2.size)
        assertEquals(20, t3.size)

        for (gem in KahrobaGem.STANDARD_GEMS) {
            assertEquals("Tier 1 count for $gem", 8, t1.count { it.bonusGem == gem })
            assertEquals("Tier 2 count for $gem", 6, t2.count { it.bonusGem == gem })
            assertEquals("Tier 3 count for $gem", 4, t3.count { it.bonusGem == gem })
        }

        // Verify no card has GOLD cost or GOLD bonus
        assertTrue(cards.none { it.bonusGem == KahrobaGem.GOLD })
        assertTrue(cards.none { KahrobaGem.GOLD in it.cost.keys })

        // Verify canonical cost-pattern totals per tier
        val t1SortedPatterns = t1.filter { it.bonusGem == KahrobaGem.DIAMOND }
            .map { it.prestigePoints to it.cost.values.sorted() }
            .toSet()
        assertEquals(
            setOf(
                0 to listOf(3),
                0 to listOf(1, 2),
                0 to listOf(1, 1, 1, 1),
                0 to listOf(1, 1, 1, 2),
                0 to listOf(1, 2, 2),
                0 to listOf(1, 1, 3),
                0 to listOf(2, 2),
                1 to listOf(4)
            ),
            t1SortedPatterns
        )

        val t2SortedPatterns = t2.filter { it.bonusGem == KahrobaGem.DIAMOND }
            .map { it.prestigePoints to it.cost.values.sorted() }
            .toSet()
        assertEquals(
            setOf(
                1 to listOf(2, 2, 3),
                1 to listOf(2, 3, 3),
                2 to listOf(5),
                2 to listOf(3, 5),
                2 to listOf(1, 2, 4),
                3 to listOf(6)
            ),
            t2SortedPatterns
        )

        val t3SortedPatterns = t3.filter { it.bonusGem == KahrobaGem.DIAMOND }
            .map { it.prestigePoints to it.cost.values.sorted() }
            .toSet()
        assertEquals(
            setOf(
                3 to listOf(3, 3, 3, 5),
                4 to listOf(7),
                4 to listOf(3, 3, 6),
                5 to listOf(3, 7)
            ),
            t3SortedPatterns
        )

        // Perfect cyclic cost balance across all 5 colors
        val demandByGem = KahrobaGem.STANDARD_GEMS.associateWith { g ->
            cards.sumOf { it.costOf(g) }
        }
        assertEquals(1, demandByGem.values.toSet().size)
    }

    @Test
    fun canonicalNoblesAndCitiesAreExactAndUnique() {
        val nobles = KahrobaDeckCatalog.allNobles
        assertEquals(10, nobles.size)
        assertEquals(10, nobles.map { it.id }.toSet().size)
        assertEquals(10, nobles.map { it.titleFa }.toSet().size)
        assertTrue(nobles.all { it.prestigePoints == 3 })
        assertEquals(5, nobles.count { it.requiredBonuses.values.sorted() == listOf(4, 4) })
        assertEquals(5, nobles.count { it.requiredBonuses.values.sorted() == listOf(3, 3, 3) })

        val cities = KahrobaDeckCatalog.allCities
        assertEquals(6, cities.size)
        assertEquals(6, cities.map { it.id }.toSet().size)
        assertEquals(6, cities.map { it.titleFa }.toSet().size)
        assertTrue(cities.all { it.requiredPrestige >= 13 })
    }
}
