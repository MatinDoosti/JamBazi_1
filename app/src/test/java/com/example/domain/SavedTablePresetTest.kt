package com.example.domain

import com.example.core.gameapi.DefaultGameRegistry
import com.example.domain.model.BotDifficulty
import com.example.domain.model.SavedGameConfigPreset
import com.example.domain.model.SavedTablePlayMode
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.SavedTableSummaryBuilder
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmConstants
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedTablePresetTest {

    @Test
    fun roundTrip_preservesMetadataAndStripsReservedKeysFromGameConfig() {
        val original = SavedTablePreset(
            id = 42L,
            gameId = UnoConstants.GAME_ID,
            tableNameFa = "دورهمی جمعه اونو",
            playMode = SavedTablePlayMode.SOLO_AI,
            playerCount = 4,
            botCount = 3,
            botDifficulty = BotDifficulty.HARD,
            configSchemaVersion = 2,
            gameConfigEntries = UnoConfig(
                mode = UnoMode.PARTY_STACKING,
                targetWinScore = 250
            ).toRawConfigMap() + mapOf(
                SavedTablePreset.KEY_TABLE_MODE to "SHOULD_NOT_LEAK"
            ),
            isDefault = true,
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 2000L
        )

        val entityPreset = original.toSavedGameConfigPreset()
        assertTrue(SavedTablePreset.isTablePreset(entityPreset))
        assertEquals("SOLO_AI", entityPreset.entries[SavedTablePreset.KEY_TABLE_MODE])
        assertEquals("4", entityPreset.entries[SavedTablePreset.KEY_TABLE_PLAYERS])
        assertEquals("3", entityPreset.entries[SavedTablePreset.KEY_TABLE_BOTS])
        assertEquals("HARD", entityPreset.entries[SavedTablePreset.KEY_TABLE_DIFFICULTY])

        val restored = SavedTablePreset.fromSavedGameConfigPreset(entityPreset)
        assertEquals(42L, restored.id)
        assertEquals(UnoConstants.GAME_ID, restored.gameId)
        assertEquals("دورهمی جمعه اونو", restored.tableNameFa)
        assertEquals(SavedTablePlayMode.SOLO_AI, restored.playMode)
        assertEquals(4, restored.playerCount)
        assertEquals(3, restored.botCount)
        assertEquals(BotDifficulty.HARD, restored.botDifficulty)
        assertTrue(restored.isDefault)
        assertFalse(restored.isStarterTemplate)
        SavedTablePreset.RESERVED_KEYS.forEach { reservedKey ->
            assertFalse("Reserved key $reservedKey must be stripped", restored.gameConfigEntries.containsKey(reservedKey))
        }
        val decodedUno = UnoConfig.fromRawConfigMap(restored.gameConfigEntries).getOrThrow()
        assertEquals(UnoMode.PARTY_STACKING, decodedUno.mode)
        assertEquals(250, decodedUno.targetWinScore)
    }

    @Test
    fun plainConfigPresetWithoutTableMode_isNotClassifiedAsTablePreset() {
        val rawPreset = SavedGameConfigPreset(
            id = 7L,
            gameId = HokmConstants.GAME_ID,
            presetNameFa = "تنظیم عادی",
            configSchemaVersion = 1,
            entries = HokmConfig(targetMatchPoints = 5).toRawConfigMap()
        )
        assertFalse(SavedTablePreset.isTablePreset(rawPreset))
    }

    @Test
    fun defaultTableNameFa_formatsPersianTitleModeAndCount() {
        val name = SavedTableSummaryBuilder.defaultTableNameFa(
            gameId = TajerShahrConstants.GAME_ID,
            gameTitleFa = "مونوپولی",
            playMode = SavedTablePlayMode.SOLO_AI,
            playerCount = 4
        )
        assertTrue(name.contains("مونوپولی"))
        assertTrue(name.contains("۴"))
        assertTrue(name.contains("تک‌نفره"))
    }

    @Test
    fun ruleSummaryChips_producesNonEmptyChipsAcrossAllRegisteredGames() {
        val registry = DefaultGameRegistry.create()
        val plugins = registry.allVerifiedPlugins()
        assertEquals(24, plugins.size)
        plugins.forEach { plugin ->
            val chips = SavedTableSummaryBuilder.ruleSummaryChips(
                gameId = plugin.metadata.id,
                rawEntries = plugin.defaultConfig(),
                botDifficulty = BotDifficulty.MEDIUM,
                botCount = 2,
                activePlayerCount = 4
            )
            assertTrue("Expected non-empty chips for ${plugin.metadata.id}", chips.isNotEmpty())
            assertTrue("Chips should stay compact (<=4) for ${plugin.metadata.id}", chips.size <= 4)
        }
    }

    @Test
    fun starterTemplates_containsThreeValidCuratedPresets() {
        val templates = SavedTableSummaryBuilder.STARTER_TEMPLATES
        assertEquals(3, templates.size)
        assertTrue(templates.all { it.isStarterTemplate })
        assertEquals(
            setOf(TajerShahrConstants.GAME_ID, UnoConstants.GAME_ID, HokmConstants.GAME_ID),
            templates.map { it.gameId }.toSet()
        )
        val tajerDecoded = TajerRulesConfig.fromRawConfigMap(templates[0].gameConfigEntries).getOrThrow()
        assertEquals(15, tajerDecoded.maxRounds)
    }

    @Test
    fun menschRuleSummaryChips_emitsFastStartAndBonusCaptureChips() {
        val fastConfig = com.example.game.mensch.MenschConfig.FAST_PARTY
        val chips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.mensch.MenschConstants.GAME_ID,
            rawEntries = fastConfig.toRawConfigMap(),
            botDifficulty = BotDifficulty.MEDIUM,
            botCount = 3,
            activePlayerCount = 4
        )
        assertTrue("Expected <= 4 chips, got $chips", chips.size <= 4)
        assertTrue("Expected شروع سریع chip in $chips", chips.any { it.contains("شروع سریع") })
        assertTrue("Expected جایزه زدن chip in $chips", chips.any { it.contains("جایزه زدن") })
    }

    @Test
    fun mafiaAndSpyRuleSummaryChips_emitExpectedIranianPresetBadges() {
        val mafiaChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.mafia.MafiaConstants.GAME_ID,
            rawEntries = com.example.game.mafia.MafiaConfig(
                dayDiscussionSeconds = 180,
                enableSniper = true,
                revealEliminatedRole = false,
                enableDefensePhase = true
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 7
        )
        assertTrue("Expected <= 4 mafia chips, got $mafiaChips", mafiaChips.size <= 4)
        assertTrue("Expected با اسنایپر in $mafiaChips", mafiaChips.any { it.contains("اسنایپر") })
        assertTrue("Expected نقش مخفی in $mafiaChips", mafiaChips.any { it.contains("نقش مخفی") })

        val spyChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.spy.SpyConstants.GAME_ID,
            rawEntries = com.example.game.spy.SpyConfig(
                variantMode = com.example.game.spy.SpyVariantMode.BLACK_SPY,
                spyCount = 1,
                totalRounds = 3,
                roundDurationSeconds = 5 * 60
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 5
        )
        assertTrue("Expected <= 4 spy chips, got $spyChips", spyChips.size <= 4)
        assertTrue("Expected جاسوس سیاه in $spyChips", spyChips.any { it.contains("جاسوس سیاه") })
        assertTrue("Expected ۵ دقیقه in $spyChips", spyChips.any { it.contains("دقیقه") })
    }

    @Test
    fun footballAndBattleshipRuleSummaryChips_emitEnrichedBadgesBoundedToFour() {
        val fbChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.football.FootballConstants.GAME_ID,
            rawEntries = com.example.game.football.FootballRulesConfig(
                variant = com.example.game.football.FootballVariant.TIMED_2_MIN,
                playerOneFormation = com.example.game.football.FootballFormation.ATTACK
            ).toRawConfigMap(),
            botDifficulty = BotDifficulty.HARD,
            botCount = 1,
            activePlayerCount = 2
        )
        assertTrue("Expected <= 4 football chips, got $fbChips", fbChips.size <= 4)
        assertTrue("Expected گل طلایی in $fbChips", fbChips.any { it.contains("گل طلایی") })

        val fbIceChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.football.FootballConstants.GAME_ID,
            rawEntries = com.example.game.football.FootballRulesConfig(
                variant = com.example.game.football.FootballVariant.ICE_PITCH
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 2
        )
        assertTrue("Expected پیست یخی in $fbIceChips", fbIceChips.any { it.contains("پیست یخی") })

        val bsSonarChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.battleship.BattleshipConstants.GAME_ID,
            rawEntries = com.example.game.battleship.BattleshipRulesConfig(
                variant = com.example.game.battleship.BattleshipVariant.RADAR_SONAR,
                noAdjacentShips = true
            ).toRawConfigMap(),
            botDifficulty = BotDifficulty.HARD,
            botCount = 1,
            activePlayerCount = 2
        )
        assertTrue("Expected <= 4 battleship sonar chips, got $bsSonarChips", bsSonarChips.size <= 4)
        assertTrue("Expected سونار ×۲ in $bsSonarChips", bsSonarChips.any { it.contains("سونار") })

        val bsSalvoChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.battleship.BattleshipConstants.GAME_ID,
            rawEntries = com.example.game.battleship.BattleshipRulesConfig(
                variant = com.example.game.battleship.BattleshipVariant.SALVO_VOLLEY,
                noAdjacentShips = false
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 2
        )
        assertTrue("Expected رگباری in $bsSalvoChips", bsSalvoChips.any { it.contains("رگباری") })
    }

    @Test
    fun codenamesAndEsmFamilRuleSummaryChips_emitEnrichedBadgesBoundedToFour() {
        val cnClassicChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.codenames.CodenamesConstants.GAME_ID,
            rawEntries = com.example.game.codenames.CodenamesConfig(
                mode = com.example.game.codenames.CodenamesMode.CLASSIC_TEAMS,
                turnTimerSeconds = 0
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 4
        )
        assertTrue("Expected <= 4 codenames classic chips, got $cnClassicChips", cnClassicChips.size <= 4)
        assertTrue("Expected بدون تایمر in $cnClassicChips", cnClassicChips.any { it.contains("بدون تایمر") })

        val cnDuetChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.codenames.CodenamesConstants.GAME_ID,
            rawEntries = com.example.game.codenames.CodenamesConfig(
                mode = com.example.game.codenames.CodenamesMode.DUET_COOP,
                turnTimerSeconds = 90,
                duetTimerTokens = 11
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 2
        )
        assertTrue("Expected <= 4 codenames duet chips, got $cnDuetChips", cnDuetChips.size <= 4)
        assertTrue("Expected ۹۰ث in $cnDuetChips", cnDuetChips.any { it.contains("۹۰ث") })
        assertTrue("Expected ۱۱ ژتون in $cnDuetChips", cnDuetChips.any { it.contains("ژتون") })

        val efOpenChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.esmfamil.EsmFamilConstants.GAME_ID,
            rawEntries = com.example.game.esmfamil.EsmFamilConfig(
                totalRounds = 5,
                roundTimeLimitMs = null,
                stopThreshold = 1
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 4
        )
        assertTrue("Expected <= 4 esm famil open chips, got $efOpenChips", efOpenChips.size <= 4)
        assertTrue("Expected استاپ آزاد in $efOpenChips", efOpenChips.any { it.contains("استاپ آزاد") })

        val efProChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.esmfamil.EsmFamilConstants.GAME_ID,
            rawEntries = com.example.game.esmfamil.EsmFamilConfig(
                categories = com.example.game.esmfamil.EsmFamilConstants.DEFAULT_CATEGORIES + listOf("گل", "فیلم"),
                totalRounds = 7,
                roundTimeLimitMs = 90_000L,
                stopThreshold = 2
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 4
        )
        assertTrue("Expected <= 4 esm famil pro chips, got $efProChips", efProChips.size <= 4)
        assertTrue("Expected ۹۰ث in $efProChips", efProChips.any { it.contains("۹۰ث") })
        assertTrue("Expected استپ ۲ in $efProChips", efProChips.any { it.contains("استپ ۲") })
    }

    @Test
    fun kahrobaBluffAndGolYaPoochRuleSummaryChips_emitEnrichedBadgesBoundedToFour() {
        val khChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.kahroba.KahrobaConstants.GAME_ID,
            rawEntries = com.example.game.kahroba.KahrobaRulesConfig(
                variant = com.example.game.kahroba.KahrobaVariant.CITIES_OF_KAHROBA
            ).toRawConfigMap(),
            botDifficulty = BotDifficulty.HARD,
            botCount = 3,
            activePlayerCount = 4
        )
        assertTrue("Expected <= 4 kahroba chips, got $khChips", khChips.size <= 4)
        assertTrue("Expected فتح شهرها in $khChips", khChips.any { it.contains("فتح شهرها") })

        val bluffChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.bluff.BluffConstants.GAME_ID,
            rawEntries = com.example.game.bluff.BluffRulesConfig(
                variant = com.example.game.bluff.BluffVariant.FAST_32_DECK
            ).toRawConfigMap(),
            botDifficulty = BotDifficulty.MEDIUM,
            botCount = 2,
            activePlayerCount = 3
        )
        assertTrue("Expected <= 4 bluff chips, got $bluffChips", bluffChips.size <= 4)
        assertTrue("Expected ۳۲ کارتی in $bluffChips", bluffChips.any { it.contains("۳۲ کارتی") })
        assertTrue("Expected پاس آزاد in $bluffChips", bluffChips.any { it.contains("پاس آزاد") })

        val gypChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.golyapooch.GolYaPoochConstants.GAME_ID,
            rawEntries = com.example.game.golyapooch.GolYaPoochRulesConfig(
                variant = com.example.game.golyapooch.GolYaPoochVariant.IRANIAN_TEAM_PARTY,
                teamSize = 3
            ).toRawConfigMap(),
            botDifficulty = BotDifficulty.HARD,
            botCount = 5,
            activePlayerCount = 6
        )
        assertTrue("Expected <= 4 gol ya pooch chips, got $gypChips", gypChips.size <= 4)
        assertTrue("Expected ۳×۳ in $gypChips", gypChips.any { it.contains("۳×۳") })
    }

    @Test
    fun dabernaSnakesAndDotsRuleSummaryChips_emitEnrichedBadgesBoundedToFour() {
        val dabernaChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.daberna.DabernaConstants.GAME_ID,
            rawEntries = com.example.game.daberna.DabernaRulesConfig(
                variant = com.example.game.daberna.DabernaVariant.MULTI_CARD_90,
                cardsPerPlayer = 2,
                daubMode = com.example.game.daberna.DabernaDaubMode.MANUAL
            ).toRawConfigMap(),
            botDifficulty = BotDifficulty.HARD,
            botCount = 4,
            activePlayerCount = 5
        )
        assertTrue("Expected <= 4 daberna chips, got $dabernaChips", dabernaChips.size <= 4)
        assertTrue("Expected ۲ کارت in $dabernaChips", dabernaChips.any { it.contains("۲ کارت") })

        val salChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.snakesandladders.SnakesAndLaddersConstants.GAME_ID,
            rawEntries = com.example.game.snakesandladders.SnakesAndLaddersRulesConfig(
                mode = com.example.game.snakesandladders.SnakesAndLaddersMode.PARTY_CHALLENGE,
                finishRule = com.example.game.snakesandladders.SnakesAndLaddersFinishRule.BOUNCE_BACK
            ).toRawConfigMap(),
            botDifficulty = BotDifficulty.MEDIUM,
            botCount = 2,
            activePlayerCount = 3
        )
        assertTrue("Expected <= 4 snakes chips, got $salChips", salChips.size <= 4)
        assertTrue("Expected ۱۰۰ خانه in $salChips", salChips.any { it.contains("۱۰۰ خانه") })

        val dabChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.dotsandboxes.DotsAndBoxesConstants.GAME_ID,
            rawEntries = com.example.game.dotsandboxes.DotsAndBoxesConfig(
                dotsRows = 7,
                dotsCols = 7,
                turnTimeLimitMs = 30_000L
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 2
        )
        assertTrue("Expected <= 4 dots chips, got $dabChips", dabChips.size <= 4)
        assertTrue("Expected ۳۰ث in $dabChips", dabChips.any { it.contains("۳۰ث") })

        val dabNoTimerChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.dotsandboxes.DotsAndBoxesConstants.GAME_ID,
            rawEntries = com.example.game.dotsandboxes.DotsAndBoxesConfig(
                dotsRows = 5,
                dotsCols = 5,
                turnTimeLimitMs = null
            ).toRawConfigMap(),
            botDifficulty = null,
            botCount = 0,
            activePlayerCount = 2
        )
        assertTrue("Expected بدون تایمر in $dabNoTimerChips", dabNoTimerChips.any { it.contains("بدون تایمر") })
    }
}

