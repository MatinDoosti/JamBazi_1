package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.governance.PlayerId
import com.example.session.social.BotReactionMilestone
import com.example.session.social.BotReactionTrigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextualQuickPhraseCatalogTest {

    @Test
    fun all24RegisteredGames_mapToValidNonEmptyContextualPhrasesWithinSocialLimits() {
        val registry = DefaultGameRegistry.create()
        val games = registry.allVerifiedPlugins()
        assertEquals(24, games.size)

        for (plugin in games) {
            val gameId = plugin.metadata.id
            val phrases = ContextualQuickPhraseCatalog.phrasesForGame(gameId)
            assertTrue("Expected at least 4 phrases for $gameId", phrases.size >= 4)
            assertEquals("Duplicate phrase IDs for $gameId", phrases.size, phrases.map { it.id }.toSet().size)
            for (phrase in phrases) {
                assertTrue("Blank text for ${phrase.id}", phrase.textFa.isNotBlank())
                assertTrue("Blank emoji for ${phrase.id}", phrase.emoji.isNotBlank())
                assertTrue(
                    "Wire text too long for ${phrase.id}",
                    phrase.wireTextFa.length <= RoomSocialLimits.MAX_CHAT_TEXT_CHARS
                )
            }
        }
        // Confirm base 7 wire emotes remain 100% untouched
        assertEquals(7, TabletopEmotes.ALL.size)
        assertEquals(7, RoomSocialLimits.QUICK_REACTIONS.size)
    }

    @Test
    fun botReactionTrigger_enforcesCooldown_singleBubble_andTestSuppression() {
        val trigger = BotReactionTrigger(minCooldownMs = 14_000L, turnInterval = 4)
        val botId = PlayerId("bot-1")

        // Suppressed in instant test mode
        assertNull(
            trigger.maybeCreateBubble(
                gameId = "uno",
                botPlayerId = botId,
                botDisplayName = "ربات",
                milestone = BotReactionMilestone.TURN_PROGRESS,
                turnOrMoveCount = 4,
                nowMs = 50_000L,
                animationsEnabled = true,
                hasActiveBotBubble = false,
                instantForTests = true
            )
        )

        // Suppressed when animations disabled
        assertNull(
            trigger.maybeCreateBubble(
                gameId = "uno",
                botPlayerId = botId,
                botDisplayName = "ربات",
                milestone = BotReactionMilestone.TURN_PROGRESS,
                turnOrMoveCount = 4,
                nowMs = 50_000L,
                animationsEnabled = false,
                hasActiveBotBubble = false,
                instantForTests = false
            )
        )

        // Suppressed when another bot bubble is already active
        assertNull(
            trigger.maybeCreateBubble(
                gameId = "uno",
                botPlayerId = botId,
                botDisplayName = "ربات",
                milestone = BotReactionMilestone.TURN_PROGRESS,
                turnOrMoveCount = 4,
                nowMs = 50_000L,
                animationsEnabled = true,
                hasActiveBotBubble = true,
                instantForTests = false
            )
        )

        // Fires on turn 4
        val first = trigger.maybeCreateBubble(
            gameId = "uno",
            botPlayerId = botId,
            botDisplayName = "امیر (ربات)",
            milestone = BotReactionMilestone.TURN_PROGRESS,
            turnOrMoveCount = 4,
            nowMs = 50_000L,
            animationsEnabled = true,
            hasActiveBotBubble = false,
            instantForTests = false
        )
        assertNotNull(first)
        assertEquals("امیر", first?.senderDisplayName)

        // Suppressed inside 14s cooldown even on milestone jump
        assertNull(
            trigger.maybeCreateBubble(
                gameId = "uno",
                botPlayerId = botId,
                botDisplayName = "امیر (ربات)",
                milestone = BotReactionMilestone.BIG_SCORE_JUMP,
                turnOrMoveCount = 8,
                nowMs = 58_000L,
                animationsEnabled = true,
                hasActiveBotBubble = false,
                instantForTests = false
            )
        )

        // Fires again after cooldown passes
        val second = trigger.maybeCreateBubble(
            gameId = "uno",
            botPlayerId = botId,
            botDisplayName = "امیر (ربات)",
            milestone = BotReactionMilestone.BIG_SCORE_JUMP,
            turnOrMoveCount = 8,
            nowMs = 65_000L,
            animationsEnabled = true,
            hasActiveBotBubble = false,
            instantForTests = false
        )
        assertNotNull(second)
    }
}
