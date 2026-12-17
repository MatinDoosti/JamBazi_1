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
        assertEquals(8, prodRegistry.allVerifiedPlugins().size)
        assertEquals(8, prodRegistry.catalogGames().size)
        val byId = prodRegistry.catalogGames().associateBy { it.id }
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
