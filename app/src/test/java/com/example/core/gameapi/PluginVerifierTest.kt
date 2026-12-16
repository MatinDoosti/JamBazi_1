package com.example.core.gameapi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginVerifierTest {

    private val verifier = PluginVerifier()

    @Test
    fun verify_acceptsValidTestOnlyPlugin() {
        val plugin = TestOnlySampleGamePlugin()
        assertEquals(PluginVerificationResult.Valid, verifier.verify(plugin))
    }

    @Test
    fun verify_checksDefaultConfigForEverySupportedPlayerCountInclusive() {
        val validatedCounts = mutableListOf<Int>()
        val plugin = TestOnlySampleGamePlugin(
            playerLimit = PlayerLimitSpec(minPlayers = 3, maxPlayers = 7),
            customConfigValidator = { _, playerCount ->
                validatedCounts += playerCount
                ConfigValidationResult.Valid
            }
        )

        assertEquals(PluginVerificationResult.Valid, verifier.verify(plugin))
        assertEquals(listOf(3, 4, 5, 6, 7), validatedCounts)
    }

    @Test
    fun verify_rejectsPluginValidAtMinPlayersButInvalidAtMaxPlayers() {
        val plugin = TestOnlySampleGamePlugin(
            playerLimit = PlayerLimitSpec(minPlayers = 2, maxPlayers = 6),
            customConfigValidator = { _, playerCount ->
                if (playerCount == 6) {
                    ConfigValidationResult.Invalid(listOf("تنظیمات پیش‌فرض با ۶ بازیکن سازگار نیست."))
                } else {
                    ConfigValidationResult.Valid
                }
            }
        )

        val result = verifier.verify(plugin) as PluginVerificationResult.Invalid
        val configErrors = result.errors.filter { it.code == PluginVerificationErrorCode.INVALID_DEFAULT_CONFIG }
        assertEquals(1, configErrors.size)
        assertEquals(6, configErrors.first().affectedPlayerCount)
        assertTrue(configErrors.first().messageFa.contains("۶"))
    }

    @Test
    fun verify_rejectsPluginInvalidAtIntermediatePlayerCount() {
        val plugin = TestOnlySampleGamePlugin(
            playerLimit = PlayerLimitSpec(minPlayers = 2, maxPlayers = 6),
            customConfigValidator = { _, playerCount ->
                if (playerCount == 4) {
                    ConfigValidationResult.Invalid(listOf("برای ۴ بازیکن تیم‌بندی پیش‌فرض نامعتبر است."))
                } else {
                    ConfigValidationResult.Valid
                }
            }
        )

        val result = verifier.verify(plugin) as PluginVerificationResult.Invalid
        val configErrors = result.errors.filter { it.code == PluginVerificationErrorCode.INVALID_DEFAULT_CONFIG }
        assertEquals(1, configErrors.size)
        assertEquals(4, configErrors.first().affectedPlayerCount)
        assertTrue(configErrors.first().messageFa.contains("۴"))
    }

    @Test
    fun verify_usesDrawableResourceValidatorWhenProvided() {
        val rejectingVerifier = PluginVerifier(
            drawableResourceValidator = DrawableResourceValidator { false }
        )
        val plugin = TestOnlySampleGamePlugin(cardImageRes = 0x7f089999)

        val result = rejectingVerifier.verify(plugin) as PluginVerificationResult.Invalid
        assertTrue(result.errors.any { it.code == PluginVerificationErrorCode.INVALID_CARD_IMAGE_RESOURCE })
    }

    @Test
    fun verify_rejectsInvalidGameIdAndContractVersion() {
        val plugin = TestOnlySampleGamePlugin(
            id = "Invalid-Game ID!",
            contractVersion = 99
        )
        val result = verifier.verify(plugin) as PluginVerificationResult.Invalid
        val codes = result.errors.map { it.code }.toSet()
        assertTrue(PluginVerificationErrorCode.INVALID_GAME_ID in codes)
        assertTrue(PluginVerificationErrorCode.INCOMPATIBLE_CONTRACT_VERSION in codes)
    }

    @Test
    fun verify_rejectsPlayerLimitsExceedingRoomMaxOf12() {
        val plugin = TestOnlySampleGamePlugin(
            playerLimit = PlayerLimitSpec(minPlayers = 2, maxPlayers = 13)
        )
        val result = verifier.verify(plugin) as PluginVerificationResult.Invalid
        assertTrue(result.errors.any { it.code == PluginVerificationErrorCode.INVALID_PLAYER_LIMITS })
    }

    @Test
    fun verify_rejectsMinPlayersLessThan2OrGreaterThanMax() {
        val belowMin = TestOnlySampleGamePlugin(
            playerLimit = PlayerLimitSpec(minPlayers = 1, maxPlayers = 4)
        )
        val inverted = TestOnlySampleGamePlugin(
            playerLimit = PlayerLimitSpec(minPlayers = 6, maxPlayers = 4)
        )
        assertTrue(
            (verifier.verify(belowMin) as PluginVerificationResult.Invalid)
                .errors.any { it.code == PluginVerificationErrorCode.INVALID_PLAYER_LIMITS }
        )
        assertTrue(
            (verifier.verify(inverted) as PluginVerificationResult.Invalid)
                .errors.any { it.code == PluginVerificationErrorCode.INVALID_PLAYER_LIMITS }
        )
    }

    @Test
    fun verify_rejectsInvalidAllowedPlayerCounts() {
        val plugin = TestOnlySampleGamePlugin(
            playerLimit = PlayerLimitSpec(
                minPlayers = 4,
                maxPlayers = 8,
                allowedCounts = setOf(4, 6, 10)
            )
        )
        val result = verifier.verify(plugin) as PluginVerificationResult.Invalid
        assertTrue(result.errors.any { it.code == PluginVerificationErrorCode.INVALID_ALLOWED_PLAYER_COUNTS })
    }

    @Test
    fun verify_rejectsMissingImageAndIncompletePersianGuide() {
        val plugin = TestOnlySampleGamePlugin(
            cardImageRes = 0,
            guide = TestOnlySampleGamePlugin.defaultGuide().copy(basicRulesFa = emptyList())
        )
        val result = verifier.verify(plugin) as PluginVerificationResult.Invalid
        val codes = result.errors.map { it.code }.toSet()
        assertTrue(PluginVerificationErrorCode.MISSING_CARD_IMAGE_RESOURCE in codes)
        assertTrue(PluginVerificationErrorCode.INCOMPLETE_PERSIAN_GUIDE in codes)
    }

    @Test
    fun verify_rejectsDuplicateSettingKeysAndInvalidDefaultConfig() {
        val duplicatedSetting = TestOnlySampleGamePlugin.defaultSettingSpecs().first()
        val plugin = TestOnlySampleGamePlugin(
            settingSpecs = listOf(duplicatedSetting, duplicatedSetting),
            defaultRounds = 99
        )
        val result = verifier.verify(plugin) as PluginVerificationResult.Invalid
        val codes = result.errors.map { it.code }.toSet()
        assertTrue(PluginVerificationErrorCode.DUPLICATE_SETTING_KEY in codes)
        assertTrue(PluginVerificationErrorCode.INVALID_DEFAULT_CONFIG in codes)
    }
}
