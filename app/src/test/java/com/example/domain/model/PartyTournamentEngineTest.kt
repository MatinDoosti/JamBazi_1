package com.example.domain.model

import com.example.data.repository.InMemoryAppPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyTournamentEngineTest {

    @Test
    fun eligiblePassAndPlayGameIds_matchExactPerPlayerCountRules() {
        // All 17 Pass-and-Play games with 2-player support across the 24-game catalog
        // (excluding spy/khafashi [min 3], codenames/pantomime [min 4], mafia [min 5],
        // and non-Pass-and-Play esm_famil/hokm).
        val twoPlayers = PartyTournamentEngine.eligiblePassAndPlayGameIds(2).toSet()
        assertEquals(
            setOf(
                "mensch",
                "dots_and_boxes",
                "yogi",
                "uno",
                "haft_khabis",
                "chahar_barg",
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
            ),
            twoPlayers
        )
        assertTrue("chahar_barg" in twoPlayers)
        assertTrue("snakes_and_ladders" in twoPlayers)
        assertTrue("sher_yadet_nare" in twoPlayers)
        assertTrue("kahroba" in twoPlayers)
        assertFalse("codenames" in twoPlayers)
        assertFalse("mafia" in twoPlayers)

        val threePlayers = PartyTournamentEngine.eligiblePassAndPlayGameIds(3).toSet()
        assertEquals(
            setOf(
                "mensch",
                "dots_and_boxes",
                "spy",
                "khafashi",
                "yogi",
                "uno",
                "haft_khabis",
                "snakes_and_ladders",
                "sher_yadet_nare",
                "tajer_shahr",
                "bluff",
                "trivia",
                "daberna",
                "kahroba"
            ),
            threePlayers
        )
        assertFalse("chahar_barg must be excluded for 3 players", "chahar_barg" in threePlayers)
        assertFalse("codenames must be excluded for 3 players", "codenames" in threePlayers)
        assertFalse("gol_ya_pooch must be excluded for 3 players", "gol_ya_pooch" in threePlayers)
        assertTrue("snakes_and_ladders" in threePlayers)
        assertTrue("sher_yadet_nare" in threePlayers)
        assertFalse("mafia" in threePlayers)

        val fourPlayers = PartyTournamentEngine.eligiblePassAndPlayGameIds(4).toSet()
        assertEquals(
            setOf(
                "mensch",
                "dots_and_boxes",
                "spy",
                "khafashi",
                "yogi",
                "codenames",
                "uno",
                "haft_khabis",
                "chahar_barg",
                "pantomime",
                "snakes_and_ladders",
                "sher_yadet_nare",
                "tajer_shahr",
                "bluff",
                "trivia",
                "gol_ya_pooch",
                "daberna",
                "kahroba"
            ),
            fourPlayers
        )
        assertTrue("chahar_barg" in fourPlayers)
        assertTrue("codenames" in fourPlayers)
        assertTrue("pantomime" in fourPlayers)
        assertTrue("snakes_and_ladders" in fourPlayers)
        assertTrue("sher_yadet_nare" in fourPlayers)
        assertFalse("mafia" in fourPlayers)

        val sixPlayers = PartyTournamentEngine.eligiblePassAndPlayGameIds(6).toSet()
        assertEquals(
            setOf(
                "mafia",
                "spy",
                "khafashi",
                "yogi",
                "codenames",
                "uno",
                "haft_khabis",
                "pantomime",
                "sher_yadet_nare",
                "tajer_shahr",
                "bluff",
                "trivia",
                "gol_ya_pooch"
            ),
            sixPlayers
        )
        assertFalse("chahar_barg" in sixPlayers)
        assertFalse("mensch" in sixPlayers)
        assertFalse("kahroba" in sixPlayers)

        val eightPlayers = PartyTournamentEngine.eligiblePassAndPlayGameIds(8).toSet()
        assertEquals(
            setOf("mafia", "spy", "khafashi", "yogi", "codenames", "uno", "pantomime", "sher_yadet_nare"),
            eightPlayers
        )
        assertFalse("haft_khabis" in eightPlayers)
    }

    @Test
    fun generateRecommendedLineup_isDeterministicWithSeedAndVariedWithSecureRandomDefault() {
        val lineA = PartyTournamentEngine.generateRecommendedLineup(
            playerCount = 4,
            legCount = 4,
            seed = 202604L
        )
        val lineB = PartyTournamentEngine.generateRecommendedLineup(
            playerCount = 4,
            legCount = 4,
            seed = 202604L
        )
        assertEquals(lineA, lineB)
        assertEquals(4, lineA.size)
        assertEquals(4, lineA.toSet().size)
        val eligible4 = PartyTournamentEngine.eligiblePassAndPlayGameIds(4).toSet()
        assertTrue(lineA.all { it in eligible4 })

        // Verify no consecutive duplicates even when cycling beyond unique games (6 legs for 2 players)
        val twoPlayerSixLegs = PartyTournamentEngine.generateRecommendedLineup(
            playerCount = 2,
            legCount = 6,
            seed = 77L
        )
        assertEquals(6, twoPlayerSixLegs.size)
        for (i in 1 until twoPlayerSixLegs.size) {
            assertTrue(
                "Consecutive duplicate at index $i: ${twoPlayerSixLegs[i]}",
                twoPlayerSixLegs[i] != twoPlayerSixLegs[i - 1]
            )
        }

        // Default SecureRandom seed produces valid eligible lineups and varies across samples
        val randomSamples = (1..12).map {
            PartyTournamentEngine.generateRecommendedLineup(playerCount = 4, legCount = 5, seed = null)
        }
        assertTrue(randomSamples.all { it.size == 5 && it.all { id -> id in eligible4 } })
        assertTrue("Expected SecureRandom lineups to vary across 12 draws", randomSamples.toSet().size > 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun createTournament_rejectsChaharBargForThreePlayers() {
        PartyTournamentEngine.createTournament(
            playerNames = listOf("آرش", "سارا", "نیما"),
            gameIds = listOf("uno", "chahar_barg"),
            tournamentId = "t_bad_3p"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun createTournament_rejectsCodenamesForTwoPlayers() {
        PartyTournamentEngine.createTournament(
            playerNames = listOf("آرش", "سارا"),
            gameIds = listOf("uno", "codenames"),
            tournamentId = "t_bad_2p"
        )
    }

    @Test
    fun fullThreeLegLifecycle_soloTeamAndSkippedLegs_reachesFinishedChampionAndIsIdempotent() {
        var state = PartyTournamentEngine.createTournament(
            titleFa = "جام شب یلدا",
            playerNames = listOf("آرش", "سارا", "نیما", "الهام"),
            gameIds = listOf("uno", "codenames", "mensch"),
            scoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
            nowEpochMs = 1_000L,
            tournamentId = "tour_yalda"
        )
        assertEquals(0, state.currentLegIndex)
        assertFalse(state.isFinished)

        // Leg 0 (Uno - solo winner): Arash wins (+3), Sara runner-up (+2), Nima & Elham (+1)
        state = PartyTournamentEngine.recordLegResult(
            state = state,
            legIndex = 0,
            winnerPlayerIds = listOf("tp_1"),
            runnerUpPlayerIds = listOf("tp_2"),
            summaryNoteFa = "دور اول اونو",
            nowEpochMs = 2_000L
        )
        assertEquals(1, state.currentLegIndex)
        // Re-recording the exact same result is idempotent
        assertEquals(
            state,
            PartyTournamentEngine.recordLegResult(
                state = state,
                legIndex = 0,
                winnerPlayerIds = listOf("tp_1"),
                runnerUpPlayerIds = listOf("tp_2"),
                nowEpochMs = 2_500L
            )
        )

        // Leg 1 (Codenames - team game): Arash & Nima win (+3 each); runner-up arg ignored on team leg (+1 others)
        state = PartyTournamentEngine.recordLegResult(
            state = state,
            legIndex = 1,
            winnerPlayerIds = listOf("tp_1", "tp_3"),
            runnerUpPlayerIds = listOf("tp_2"),
            summaryNoteFa = "تیم آبی برنده شد",
            nowEpochMs = 3_000L
        )
        assertEquals(2, state.currentLegIndex)
        assertTrue(state.legs[1].runnerUpPlayerIds.isEmpty())
        assertEquals(3, state.legs[1].pointsAwardedByPlayerId["tp_1"])
        assertEquals(3, state.legs[1].pointsAwardedByPlayerId["tp_3"])
        assertEquals(1, state.legs[1].pointsAwardedByPlayerId["tp_2"])
        assertEquals(1, state.legs[1].pointsAwardedByPlayerId["tp_4"])

        // Leg 2 (Mensch - skipped): 0 points, tournament finishes cleanly
        state = PartyTournamentEngine.skipLeg(state = state, legIndex = 2, nowEpochMs = 4_000L)
        assertTrue(state.isFinished)
        assertEquals(4_000L, state.finishedAtEpochMs)
        assertEquals(TournamentLegStatus.SKIPPED, state.legs[2].status)

        val standings = PartyTournamentEngine.computeStandings(state)
        assertEquals(4, standings.size)
        // Arash: 6 pts (2 wins) | Nima: 4 pts (1 win) | Sara: 3 pts (0 wins) | Elham: 2 pts (0 wins)
        assertEquals(listOf("آرش", "نیما", "سارا", "الهام"), standings.map { it.playerName })
        assertEquals(listOf(1, 2, 3, 4), standings.map { it.rank })
        assertEquals(listOf(6, 4, 3, 2), standings.map { it.totalPoints })
        assertEquals(listOf(2, 1, 0, 0), standings.map { it.legsWon })
        assertEquals(2, standings.first().legsPlayed)

        val summary = PartyTournamentEngine.toCompletedSummary(state)
        assertEquals(listOf("آرش"), summary.championNames)
        assertEquals(6, summary.topScore)
        assertEquals(3, summary.legCount)
        assertEquals(4, summary.playerCount)
    }

    @Test
    fun standings_breaksTotalPointTiesByLegsWonAndAssignsSharedRanksOnExactTie() {
        var state = PartyTournamentEngine.createTournament(
            playerNames = listOf("الف", "ب", "پ", "ت"),
            gameIds = listOf("uno", "haft_khabis", "mensch"),
            scoringPreset = TournamentScoringPreset.WINNER_TAKES_ALL,
            nowEpochMs = 100L,
            tournamentId = "tour_ties"
        )
        // Leg 0: الف wins (+3), others 0
        state = PartyTournamentEngine.recordLegResult(state, 0, listOf("tp_1"), nowEpochMs = 200L)
        // Leg 1: ب wins (+3), others 0
        state = PartyTournamentEngine.recordLegResult(state, 1, listOf("tp_2"), nowEpochMs = 300L)
        // Leg 2: پ & ت tie as co-winners (+3 each) — الف, ب, پ, ت all have 3 pts & 1 win
        state = PartyTournamentEngine.recordLegResult(state, 2, listOf("tp_3", "tp_4"), nowEpochMs = 400L)

        val allTied = PartyTournamentEngine.computeStandings(state)
        assertEquals(listOf(1, 1, 1, 1), allTied.map { it.rank })
        assertEquals(listOf(3, 3, 3, 3), allTied.map { it.totalPoints })

        // Classic podium: tie on points broken by legsWon, and exact tie gives ranks 1, 1, 3
        var podium = PartyTournamentEngine.createTournament(
            playerNames = listOf("آرش", "سارا", "نیما"),
            gameIds = listOf("uno", "haft_khabis"),
            scoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
            nowEpochMs = 100L,
            tournamentId = "tour_podium_tie"
        )
        // Leg 0: آرش (+3, 1W), سارا (+2, 0W), نیما (+1, 0W)
        podium = PartyTournamentEngine.recordLegResult(podium, 0, listOf("tp_1"), listOf("tp_2"), nowEpochMs = 200L)
        // Leg 1: نیما (+3, 1W), سارا (+2, 0W), آرش (+1, 0W)
        // Totals: آرش 4pt/1W, نیما 4pt/1W, سارا 4pt/0W -> ranks: 1, 1, 3!
        podium = PartyTournamentEngine.recordLegResult(podium, 1, listOf("tp_3"), listOf("tp_2"), nowEpochMs = 300L)

        val ranked = PartyTournamentEngine.computeStandings(podium)
        assertEquals(listOf(1, 1, 3), ranked.map { it.rank })
        assertEquals(listOf(4, 4, 4), ranked.map { it.totalPoints })
        assertEquals(listOf(1, 1, 0), ranked.map { it.legsWon })
        assertEquals("سارا", ranked.last().playerName)
    }

    @Test
    fun winnerTakesAllVsClassicPodium_assignExactPointDistributions() {
        val wtaBase = PartyTournamentEngine.createTournament(
            playerNames = listOf("یک", "دو", "سه"),
            gameIds = listOf("uno", "yogi"),
            scoringPreset = TournamentScoringPreset.WINNER_TAKES_ALL,
            tournamentId = "wta_1"
        )
        val wtaAfter = PartyTournamentEngine.recordLegResult(
            state = wtaBase,
            legIndex = 0,
            winnerPlayerIds = listOf("tp_2"),
            runnerUpPlayerIds = listOf("tp_1")
        )
        assertEquals(mapOf("tp_1" to 0, "tp_2" to 3, "tp_3" to 0), wtaAfter.legs[0].pointsAwardedByPlayerId)

        val podiumBase = PartyTournamentEngine.createTournament(
            playerNames = listOf("یک", "دو", "سه"),
            gameIds = listOf("uno", "yogi"),
            scoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
            tournamentId = "pod_1"
        )
        val podiumAfter = PartyTournamentEngine.recordLegResult(
            state = podiumBase,
            legIndex = 0,
            winnerPlayerIds = listOf("tp_2"),
            runnerUpPlayerIds = listOf("tp_1")
        )
        assertEquals(mapOf("tp_1" to 2, "tp_2" to 3, "tp_3" to 1), podiumAfter.legs[0].pointsAwardedByPlayerId)
    }

    @Test
    fun archiveJsonCodec_roundTripsPersianContentCapsHistoryAt20AndRecoversFromCorruption() {
        var active = PartyTournamentEngine.createTournament(
            titleFa = "جام \"بهاری\" دوستان",
            playerNames = listOf("مهدی", "فاطمه", "امیر"),
            gameIds = listOf("uno", "yogi"),
            scoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
            nowEpochMs = 50_000L,
            tournamentId = "active_1"
        )
        active = PartyTournamentEngine.recordLegResult(
            state = active,
            legIndex = 0,
            winnerPlayerIds = listOf("tp_1"),
            runnerUpPlayerIds = listOf("tp_2"),
            summaryNoteFa = "برد شیرین\nخط دوم",
            nowEpochMs = 51_000L
        )

        var archive = PartyTournamentArchive(activeTournament = active)
        for (i in 1..25) {
            archive = archive.withArchivedSummary(
                CompletedTournamentSummary(
                    tournamentId = "done_$i",
                    titleFa = "جام شماره $i",
                    finishedAtEpochMs = i * 1_000L,
                    playerCount = 4,
                    legCount = 3,
                    championNames = listOf("قهرمان $i"),
                    topScore = 9,
                    gameIds = listOf("uno", "mensch", "codenames")
                )
            )
        }
        assertEquals(PartyTournamentArchive.MAX_COMPLETED_HISTORY, archive.completedHistory.size)

        val encoded = PartyTournamentArchiveJsonCodec.encode(archive)
        val decoded = PartyTournamentArchiveJsonCodec.decode(encoded)
        assertEquals(archive, decoded)
        assertEquals("done_25", decoded.completedHistory.first().tournamentId)
        assertEquals("برد شیرین\nخط دوم", decoded.activeTournament?.legs?.get(0)?.summaryNoteFa)

        // Corrupt / malformed inputs recover safely to empty archive
        listOf(null, "", "   ", "{bad json", "[]", "{\"v\":1,\"a\":null}trailing").forEach { raw ->
            assertEquals(PartyTournamentArchive(), PartyTournamentArchiveJsonCodec.decode(raw))
        }
    }

    @Test
    fun extractWinnersFromPassAndPlayMatch_mapsPlayerNamesAndHandlesTeamLabels() {
        val players = listOf(
            TournamentPlayer("tp_1", "آرش"),
            TournamentPlayer("tp_2", "الهام"),
            TournamentPlayer("tp_3", "نیما")
        )
        val directMatch = PlayerMatchRecord(
            matchId = "m1",
            gameId = "uno",
            mode = MatchPlayMode.PASS_AND_PLAY,
            didLocalPlayerWin = false,
            winnerDisplayName = "الهام و آرش",
            playerCount = 3,
            completedAtEpochMs = 1_000L
        )
        val (matchedIds, note) = PartyTournamentEngine.extractWinnersFromPassAndPlayMatch(directMatch, players)
        assertEquals(listOf("tp_2", "tp_1"), matchedIds)
        assertEquals("برنده: الهام و آرش", note)

        val teamLabelMatch = directMatch.copy(matchId = "m2", gameId = "mafia", winnerDisplayName = "تیم مافیا")
        val (teamIds, teamNote) = PartyTournamentEngine.extractWinnersFromPassAndPlayMatch(teamLabelMatch, players)
        assertTrue(teamIds.isEmpty())
        assertTrue(teamNote.contains("تیم مافیا"))
    }

    @Test
    fun inMemoryRepository_persistsAutoArchivesAndAbandonsTournamentsCleanly() = runBlocking {
        val repo = InMemoryAppPreferencesRepository()
        val created = PartyTournamentEngine.createTournament(
            titleFa = "جام آزمایشی",
            playerNames = listOf("علی", "زهرا"),
            gameIds = listOf("uno", "chahar_barg"),
            scoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
            nowEpochMs = 100L,
            tournamentId = "repo_t1"
        )
        repo.saveActiveTournament(created)
        assertEquals("repo_t1", repo.partyTournamentArchive.first().activeTournament?.tournamentId)

        repo.recordTournamentLegResult(0, listOf("tp_1"), listOf("tp_2"), nowEpochMs = 200L)
        val finished = repo.recordTournamentLegResult(1, listOf("tp_1"), listOf("tp_2"), nowEpochMs = 300L)
        assertNotNull(finished)
        assertTrue(finished!!.isFinished)

        val afterFinish = repo.partyTournamentArchive.first()
        assertEquals(1, afterFinish.completedHistory.size)
        assertEquals("repo_t1", afterFinish.completedHistory.first().tournamentId)

        // Idempotent archiveAndClear clears active without duplicating history
        repo.archiveAndClearActiveTournament(PartyTournamentEngine.toCompletedSummary(finished))
        val afterClear = repo.partyTournamentArchive.first()
        assertNull(afterClear.activeTournament)
        assertEquals(1, afterClear.completedHistory.size)

        // Abandon drops active while keeping completed history
        repo.saveActiveTournament(created.copy(tournamentId = "repo_t2"))
        repo.abandonActiveTournament()
        val afterAbandon = repo.partyTournamentArchive.first()
        assertNull(afterAbandon.activeTournament)
        assertEquals(1, afterAbandon.completedHistory.size)
    }
}
