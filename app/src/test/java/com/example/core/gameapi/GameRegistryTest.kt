package com.example.core.gameapi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRegistryTest {

    @Test
    fun defaultProductionRegistry_containsEsmFamilAndFreshRegistryStartsEmpty() {
        val emptyRegistry = GameRegistry()
        assertTrue(emptyRegistry.allVerifiedPlugins().isEmpty())
        assertTrue(emptyRegistry.catalogGames().isEmpty())

        val prodRegistry = DefaultGameRegistry.create()
        assertEquals(24, prodRegistry.allVerifiedPlugins().size)
        assertEquals(24, prodRegistry.catalogGames().size)
        val byId = prodRegistry.catalogGames().associateBy { it.id }
        val hokm = byId.getValue("hokm")
        assertEquals("حکم", hokm.titleFa)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in hokm.capabilities)
        val mensch = byId.getValue("mensch")
        assertEquals("منچ", mensch.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, mensch.releaseStatus)
        val esmFamil = requireNotNull(byId["esm_famil"])
        assertEquals("اسم فامیل", esmFamil.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, esmFamil.releaseStatus)
        val dotsAndBoxes = requireNotNull(byId["dots_and_boxes"])
        assertEquals("نقطه و خط", dotsAndBoxes.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, dotsAndBoxes.releaseStatus)
        val spy = requireNotNull(byId["spy"])
        assertEquals("جاسوس", spy.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, spy.releaseStatus)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in spy.capabilities)
        val codenames = requireNotNull(byId["codenames"])
        assertEquals("کدنیمز", codenames.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, codenames.releaseStatus)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in codenames.capabilities)
        val uno = requireNotNull(byId["uno"])
        assertEquals("اونو", uno.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, uno.releaseStatus)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in uno.capabilities)
        val haftKhabis = requireNotNull(byId["haft_khabis"])
        assertEquals("هفت خبیث", haftKhabis.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, haftKhabis.releaseStatus)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in haftKhabis.capabilities)
        val chaharBarg = requireNotNull(byId["chahar_barg"])
        assertEquals("چهاربرگ / پاسور", chaharBarg.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, chaharBarg.releaseStatus)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in chaharBarg.capabilities)
        val khafashi = requireNotNull(byId["khafashi"])
        assertEquals("خفاشی", khafashi.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, khafashi.releaseStatus)
        assertTrue(PluginCapability.TIMED_PHASES in khafashi.capabilities)
        val yogi = requireNotNull(byId["yogi"])
        assertEquals("یوگی", yogi.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, yogi.releaseStatus)
        assertTrue(PluginCapability.TIMED_PHASES in yogi.capabilities)
        val mafia = requireNotNull(byId["mafia"])
        assertEquals("مافیا", mafia.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, mafia.releaseStatus)
        assertEquals(GameCategory.HIDDEN_ROLE, mafia.category)
        assertEquals(5, mafia.playerLimit.minPlayers)
        assertEquals(12, mafia.playerLimit.maxPlayers)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in mafia.capabilities)
        assertTrue(PluginCapability.TIMED_PHASES in mafia.capabilities)
        val pantomime = requireNotNull(byId["pantomime"])
        assertEquals("پانتومیم", pantomime.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, pantomime.releaseStatus)
        assertEquals(GameCategory.PARTY_ACTION, pantomime.category)
        assertEquals(4, pantomime.playerLimit.minPlayers)
        assertEquals(12, pantomime.playerLimit.maxPlayers)
        assertTrue(PluginCapability.TEAMS in pantomime.capabilities)
        assertTrue(PluginCapability.TIMED_PHASES in pantomime.capabilities)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in pantomime.capabilities)
        val snakes = requireNotNull(byId["snakes_and_ladders"])
        assertEquals("مار و پله", snakes.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, snakes.releaseStatus)
        assertEquals(GameCategory.STRATEGY, snakes.category)
        assertEquals(2, snakes.playerLimit.minPlayers)
        assertEquals(4, snakes.playerLimit.maxPlayers)
        val sher = requireNotNull(byId["sher_yadet_nare"])
        assertEquals("شعر یادت نره", sher.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, sher.releaseStatus)
        assertEquals(GameCategory.WORD, sher.category)
        assertEquals(2, sher.playerLimit.minPlayers)
        assertEquals(10, sher.playerLimit.maxPlayers)
        assertTrue(PluginCapability.TIMED_PHASES in sher.capabilities)
        val tajer = requireNotNull(byId["tajer_shahr"])
        assertEquals("مونوپولی", tajer.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, tajer.releaseStatus)
        assertEquals(GameCategory.STRATEGY, tajer.category)
        assertEquals(2, tajer.playerLimit.minPlayers)
        assertEquals(6, tajer.playerLimit.maxPlayers)
        val chess = requireNotNull(byId["chess"])
        assertEquals("شطرنج", chess.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, chess.releaseStatus)
        assertEquals(GameCategory.STRATEGY, chess.category)
        assertEquals(2, chess.playerLimit.minPlayers)
        assertEquals(2, chess.playerLimit.maxPlayers)
        assertTrue(PluginCapability.TIMED_PHASES in chess.capabilities)
        val battleship = requireNotNull(byId["battleship"])
        assertEquals("نبرد دریایی", battleship.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, battleship.releaseStatus)
        assertEquals(GameCategory.STRATEGY, battleship.category)
        assertEquals(2, battleship.playerLimit.minPlayers)
        assertEquals(2, battleship.playerLimit.maxPlayers)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in battleship.capabilities)
        val football = requireNotNull(byId["football"])
        assertEquals("فوتبال انگشتی", football.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, football.releaseStatus)
        assertEquals(GameCategory.PARTY_ACTION, football.category)
        assertEquals(2, football.playerLimit.minPlayers)
        assertEquals(2, football.playerLimit.maxPlayers)
        assertTrue(PluginCapability.TIMED_PHASES in football.capabilities)
        val bluff = requireNotNull(byId["bluff"])
        assertEquals("بلوف", bluff.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, bluff.releaseStatus)
        assertEquals(GameCategory.CARD, bluff.category)
        assertEquals(2, bluff.playerLimit.minPlayers)
        assertEquals(6, bluff.playerLimit.maxPlayers)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in bluff.capabilities)
        val trivia = requireNotNull(byId["trivia"])
        assertEquals("اطلاعات عمومی", trivia.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, trivia.releaseStatus)
        assertEquals(GameCategory.STRATEGY, trivia.category)
        assertEquals(2, trivia.playerLimit.minPlayers)
        assertEquals(6, trivia.playerLimit.maxPlayers)
        assertTrue(PluginCapability.TIMED_PHASES in trivia.capabilities)
        val golYaPooch = requireNotNull(byId["gol_ya_pooch"])
        assertEquals("گل یا پوچ", golYaPooch.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, golYaPooch.releaseStatus)
        assertEquals(GameCategory.PARTY_ACTION, golYaPooch.category)
        assertEquals(2, golYaPooch.playerLimit.minPlayers)
        assertEquals(6, golYaPooch.playerLimit.maxPlayers)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in golYaPooch.capabilities)
        val daberna = requireNotNull(byId["daberna"])
        assertEquals("دبرنا", daberna.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, daberna.releaseStatus)
        assertEquals(GameCategory.PARTY_ACTION, daberna.category)
        assertEquals(2, daberna.playerLimit.minPlayers)
        assertEquals(6, daberna.playerLimit.maxPlayers)
        assertTrue(PluginCapability.TIMED_PHASES in daberna.capabilities)
        val kahroba = requireNotNull(byId["kahroba"])
        assertEquals("کهربا", kahroba.titleFa)
        assertEquals(PluginReleaseStatus.PRODUCTION_READY, kahroba.releaseStatus)
        assertEquals(GameCategory.STRATEGY, kahroba.category)
        assertEquals(2, kahroba.playerLimit.minPlayers)
        assertEquals(4, kahroba.playerLimit.maxPlayers)
        assertTrue(PluginCapability.HIDDEN_INFORMATION in kahroba.capabilities)
    }

    @Test
    fun register_validTestOnlyPlugin_isDiscoverableButExcludedFromPublicCatalog() {
        val registry = GameRegistry()
        val samplePlugin = TestOnlySampleGamePlugin(releaseStatus = PluginReleaseStatus.TEST_ONLY)

        val result = registry.register(samplePlugin)

        assertEquals(PluginRegistrationResult.Registered(samplePlugin.metadata.id), result)
        assertNotNull(registry.findById(samplePlugin.metadata.id))
        assertEquals(1, registry.allVerifiedPlugins().size)
        assertTrue(
            "TEST_ONLY plugins must never appear in the public user catalog",
            registry.catalogGames().isEmpty()
        )
    }

    @Test
    fun register_productionReadyPlugin_appearsInPublicCatalog() {
        val registry = GameRegistry()
        val readyPlugin = TestOnlySampleGamePlugin(
            id = "sample_ready_for_ui_test",
            releaseStatus = PluginReleaseStatus.PRODUCTION_READY
        )

        val result = registry.register(readyPlugin)

        assertEquals(PluginRegistrationResult.Registered("sample_ready_for_ui_test"), result)
        assertEquals(1, registry.catalogGames().size)
        assertEquals("sample_ready_for_ui_test", registry.catalogGames().first().id)
    }

    @Test
    fun register_rejectsDuplicateIdsAndInvalidPlugins() {
        val registry = GameRegistry()
        val first = TestOnlySampleGamePlugin(id = "unique_sample")
        val duplicate = TestOnlySampleGamePlugin(id = "unique_sample")
        val invalid = TestOnlySampleGamePlugin(id = "invalid_sample", cardImageRes = 0)

        assertTrue(registry.register(first) is PluginRegistrationResult.Registered)
        assertEquals(PluginRegistrationResult.DuplicateId("unique_sample"), registry.register(duplicate))
        assertTrue(registry.register(invalid) is PluginRegistrationResult.Rejected)
        assertNull(registry.findById("invalid_sample"))
        assertEquals(1, registry.allVerifiedPlugins().size)
    }

    @Test
    fun testOnlyPlugin_supportsLifecycleHooksAndConfigMigration() {
        val plugin = TestOnlySampleGamePlugin()

        plugin.lifecycleHooks.onLifecycleEvent(
            MatchLifecycleEvent.MatchConfigured(playerCount = 4, config = plugin.defaultConfig())
        )
        plugin.lifecycleHooks.onLifecycleEvent(MatchLifecycleEvent.MatchStarted(playerCount = 4))
        plugin.lifecycleHooks.onLifecycleEvent(MatchLifecycleEvent.MatchEnded(completedNormally = true))

        assertEquals(3, plugin.recordedLifecycleEvents.size)

        val migrated = plugin.migrateConfig(
            fromSchemaVersion = 0,
            rawConfig = mapOf(TestOnlySampleGamePlugin.KEY_ROUNDS to "5")
        ) as ConfigMigrationResult.Migrated
        assertEquals("5", migrated.config[TestOnlySampleGamePlugin.KEY_ROUNDS])
        assertEquals("false", migrated.config[TestOnlySampleGamePlugin.KEY_FAST_MODE])
    }
}
