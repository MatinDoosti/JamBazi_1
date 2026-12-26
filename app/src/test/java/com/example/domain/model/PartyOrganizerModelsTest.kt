package com.example.domain.model

import com.example.core.gameapi.DefaultGameRegistry
import com.example.ui.components.buildPartyGameCandidates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyOrganizerModelsTest {

    @Test
    fun codec_roundTripsPersianAndEscapedCharacters() {
        val original = listOf(
            SavedPartyRoster(
                id = "r1",
                name = "جمع \"پنج‌شنبه\"\\ویژه",
                playerNames = listOf("سارا", "علی\nتست", "نگار\tرضایی", "رضا"),
                updatedAtEpochMs = 1_700_000_000_000L
            ),
            SavedPartyRoster(
                id = "r2",
                name = "خانوادگی",
                playerNames = listOf("مریم", "حسین"),
                updatedAtEpochMs = 1_600_000_000_000L
            )
        )

        val encoded = SavedPartyRostersJsonCodec.encode(original)
        val decoded = SavedPartyRostersJsonCodec.decode(encoded)

        assertEquals(2, decoded.size)
        assertEquals("r1", decoded[0].id)
        assertEquals("جمع \"پنج‌شنبه\"\\ویژه", decoded[0].name)
        assertEquals(listOf("سارا", "علی\nتست", "نگار\tرضایی", "رضا"), decoded[0].playerNames)
        assertEquals("r2", decoded[1].id)
    }

    @Test
    fun codec_recoversGracefullyFromMalformedJson() {
        assertTrue(SavedPartyRostersJsonCodec.decode(null).isEmpty())
        assertTrue(SavedPartyRostersJsonCodec.decode("").isEmpty())
        assertTrue(SavedPartyRostersJsonCodec.decode("{not-an-array}").isEmpty())
        assertTrue(SavedPartyRostersJsonCodec.decode("[{\"id\":\"r1\",\"players\":[\"ali\"").isEmpty())
        assertTrue(SavedPartyRostersJsonCodec.decode("[] trailing").isEmpty())
    }

    @Test
    fun codec_enforcesRosterCapAndPlayerLimits() {
        var list = emptyList<SavedPartyRoster>()
        for (i in 1..15) {
            list = SavedPartyRostersJsonCodec.upsert(
                list,
                SavedPartyRoster(
                    id = "roster_$i",
                    name = "گروه $i",
                    playerNames = listOf("  الف  ", "", "ب", "ج"),
                    updatedAtEpochMs = i.toLong() * 1000L
                )
            )
        }
        assertEquals(SavedPartyRostersJsonCodec.MAX_ROSTERS, list.size)
        assertEquals("roster_15", list.first().id)
        assertEquals(listOf("الف", "ب", "ج"), list.first().playerNames)

        // Rejects fewer than 2 non-blank names
        val unchanged = SavedPartyRostersJsonCodec.upsert(
            list,
            SavedPartyRoster(
                id = "invalid",
                name = "تکی",
                playerNames = listOf("فقط یک نفر", "   "),
                updatedAtEpochMs = 99_999L
            )
        )
        assertEquals(list, unchanged)

        // Deletes cleanly by ID
        val afterDelete = SavedPartyRostersJsonCodec.delete(list, "roster_15")
        assertEquals(SavedPartyRostersJsonCodec.MAX_ROSTERS - 1, afterDelete.size)
        assertTrue(afterDelete.none { it.id == "roster_15" })
    }

    @Test
    fun pickerEngine_filtersAllFourteenGamesAndAvoidsImmediateRepeat() {
        val candidates = buildPartyGameCandidates(DefaultGameRegistry.create().catalogGames())
        assertEquals(23, candidates.size)

        val fourPlayerPassAndPlay = PartyGamePickerEngine.eligibleGames(
            candidates = candidates,
            playerCount = 4,
            mode = PartyFilterMode.PASS_AND_PLAY
        )
        assertTrue(fourPlayerPassAndPlay.isNotEmpty())
        assertTrue(fourPlayerPassAndPlay.all { it.supportsPlayerCount(4, PartyFilterMode.PASS_AND_PLAY) })
        assertTrue(fourPlayerPassAndPlay.any { it.gameId == "chahar_barg" })

        val twoPlayerPassAndPlay = PartyGamePickerEngine.eligibleGames(
            candidates = candidates,
            playerCount = 2,
            mode = PartyFilterMode.PASS_AND_PLAY
        )
        assertTrue(twoPlayerPassAndPlay.any { it.gameId == "chahar_barg" })

        // ChaharBarg Pass-and-Play and Solo AI allow ONLY {2, 4} (never 3).
        val threePlayerPassAndPlay = PartyGamePickerEngine.eligibleGames(
            candidates = candidates,
            playerCount = 3,
            mode = PartyFilterMode.PASS_AND_PLAY
        )
        assertTrue(threePlayerPassAndPlay.none { it.gameId == "chahar_barg" })

        val threePlayerSoloAi = PartyGamePickerEngine.eligibleGames(
            candidates = candidates,
            playerCount = 3,
            mode = PartyFilterMode.SOLO_AI
        )
        assertTrue(threePlayerSoloAi.none { it.gameId == "chahar_barg" })

        // In ALL mode, a candidate restricted to {2, 4} across modes must also exclude 3.
        val strictlyEvenCandidate = PartyGameCandidate(
            gameId = "chahar_barg",
            titleFa = "چهاربرگ",
            minPlayers = 2,
            maxPlayers = 4,
            supportsPassAndPlay = true,
            supportsSoloAi = true,
            supportsLocalNetwork = false,
            allowedPassAndPlayCounts = setOf(2, 4),
            allowedSoloAiCounts = setOf(2, 4),
            allowedLocalNetworkCounts = emptySet()
        )
        assertTrue(PartyGamePickerEngine.eligibleGames(listOf(strictlyEvenCandidate), 3, PartyFilterMode.ALL).isEmpty())
        assertEquals(1, PartyGamePickerEngine.eligibleGames(listOf(strictlyEvenCandidate), 2, PartyFilterMode.ALL).size)
        assertEquals(1, PartyGamePickerEngine.eligibleGames(listOf(strictlyEvenCandidate), 4, PartyFilterMode.ALL).size)

        // All solo AI setup dialogs support 2..4 players (no 8-player solo AI mode exists).
        val eightPlayerSoloAi = PartyGamePickerEngine.eligibleGames(
            candidates = candidates,
            playerCount = 8,
            mode = PartyFilterMode.SOLO_AI
        )
        assertTrue(eightPlayerSoloAi.isEmpty())

        val twelvePlayerSoloAi = PartyGamePickerEngine.eligibleGames(
            candidates = candidates,
            playerCount = 12,
            mode = PartyFilterMode.SOLO_AI
        )
        assertTrue(twelvePlayerSoloAi.isEmpty())
        assertNull(PartyGamePickerEngine.pickRandomGame(twelvePlayerSoloAi, seed = 42L))

        val firstPick = PartyGamePickerEngine.pickRandomGame(fourPlayerPassAndPlay, seed = 100L)
        assertNotNull(firstPick)
        val secondPick = PartyGamePickerEngine.pickRandomGame(
            eligible = fourPlayerPassAndPlay,
            seed = 100L,
            excludeGameId = firstPick!!.gameId
        )
        assertNotNull(secondPick)
        assertNotEquals(firstPick.gameId, secondPick!!.gameId)

        val single = listOf(firstPick)
        assertEquals(firstPick, PartyGamePickerEngine.pickRandomGame(single, seed = 1L, excludeGameId = firstPick.gameId))
    }

    @Test
    fun resolvePartyRandomSeed_preservesInjectedSeedAndRandomizesDefault() {
        assertEquals(12345L, resolvePartyRandomSeed(12345L))
        assertEquals(12345L, resolvePartyRandomSeed(12345L))

        val generated = (1..8).map { resolvePartyRandomSeed(null) }.toSet()
        assertTrue("Expected distinct SecureRandom seeds across default draws, got $generated", generated.size >= 6)
    }

    @Test
    fun shuffleEngine_isDeterministicAndBalancesTeamsEvenly() {
        val names = listOf("سارا", "علی", "نگار", "رضا", "مریم", "حسین", "زهرا")
        val orderA = PartyShuffleEngine.shuffleOrder(names, seed = 777L)
        val orderB = PartyShuffleEngine.shuffleOrder(names, seed = 777L)
        assertEquals(orderA, orderB)
        assertEquals(names.sorted(), orderA.sorted())
        assertEquals(orderA.first(), PartyShuffleEngine.pickStarter(names, seed = 777L))

        for (teamCount in listOf(2, 3, 4)) {
            val teams = PartyShuffleEngine.splitIntoBalancedTeams(names, teamCount, seed = 999L)
            assertEquals(teamCount, teams.size)
            val sizes = teams.map { it.size }
            assertTrue("Team sizes not balanced for $teamCount: $sizes", sizes.max() - sizes.min() <= 1)
            assertEquals(names.sorted(), teams.flatten().sorted())
        }

        // Clamps team count when players < requested teams
        val smallTeams = PartyShuffleEngine.splitIntoBalancedTeams(listOf("آرش", "بهار"), teamCount = 4, seed = 5L)
        assertEquals(2, smallTeams.size)
        assertEquals(listOf("آرش", "بهار").sorted(), smallTeams.flatten().sorted())
        assertTrue(PartyShuffleEngine.splitIntoBalancedTeams(emptyList(), teamCount = 2, seed = 1L).isEmpty())
    }
}
