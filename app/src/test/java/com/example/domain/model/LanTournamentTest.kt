package com.example.domain.model

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.core.PlayerMatchStanding
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceCodec
import com.example.governance.RoomGovernanceCommand
import com.example.governance.RoomParticipant
import com.example.raft.model.RaftNodeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanTournamentTest {

    @Test
    fun recommendedLineup_coversAllTwentyFourCatalogGames_andNeverRepeatsBackToBack() {
        val catalog = DefaultGameRegistry.create().catalogGames()
        assertEquals(24, catalog.size)

        val lineup = LanTournamentEngine.generateRecommendedLineup(
            availableGames = catalog,
            legCount = 6,
            seed = 42L
        )
        assertEquals(6, lineup.size)
        val validIds = catalog.map { it.id }.toSet()
        assertTrue(lineup.all { it in validIds })
        lineup.zipWithNext().forEach { (a, b) ->
            assertTrue("Adjacent games must differ: $a vs $b", a != b)
        }
    }

    @Test
    fun codecRoundTrip_andRoomGovernanceBinaryWire_preserveLanTournamentState() {
        val created = LanTournamentEngine.createTournament(
            titleFa = "جام ویژه شب یلدا",
            gameIds = listOf("hokm", "uno", "dots_and_boxes"),
            scoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
            tournamentId = "lantour_yalda",
            hostPlayerId = "p1"
        )
        val withScore = LanTournamentEngine.recordMatchResult(
            state = created,
            legIndex = 0,
            gameId = "hokm",
            matchKey = "room1:hokm:m1",
            standings = listOf(
                PlayerMatchStanding(PlayerId("p1"), totalScore = 7, rank = 1),
                PlayerMatchStanding(PlayerId("p2"), totalScore = 5, rank = 2),
                PlayerMatchStanding(PlayerId("p3"), totalScore = 2, rank = 3)
            ),
            nowEpochMs = 1_750_000_000_000L
        )

        val options = LanTournamentCodec.putIntoOptions(mapOf("rounds" to "3"), withScore)
        val settings = LobbySettings(selectedGameId = "hokm", maxPlayers = 4, customOptions = options)
        val envelope = RoomGovernanceCodec.encodeToEnvelope(
            RoomGovernanceCommand.UpdateLobbySettings(
                actorPlayerId = PlayerId("p1"),
                newSettings = settings
            )
        )
        val decodedCmd = RoomGovernanceCodec.decodeFromEnvelope(envelope) as RoomGovernanceCommand.UpdateLobbySettings
        val decodedTour = LanTournamentCodec.extractFromOptions(decodedCmd.newSettings.customOptions)

        assertNotNull(decodedTour)
        assertEquals("lantour_yalda", decodedTour!!.tournamentId)
        assertEquals("جام ویژه شب یلدا", decodedTour.titleFa)
        assertEquals("p1", decodedTour.hostPlayerId)
        assertEquals(listOf("hokm", "uno", "dots_and_boxes"), decodedTour.gameIds)
        assertEquals(1, decodedTour.completedMatchResults.size)
        assertEquals(3, decodedTour.cumulativeStandingsByPlayerId["p1"])
        assertEquals(2, decodedTour.cumulativeStandingsByPlayerId["p2"])
        assertEquals(1, decodedTour.cumulativeStandingsByPlayerId["p3"])

        // Merging game config preserves tournament metadata cleanly
        val merged = LanTournamentCodec.mergePreservingTournament(
            existingOptions = decodedCmd.newSettings.customOptions,
            newGameOptions = mapOf("deckMode" to "CLASSIC")
        )
        assertEquals("CLASSIC", merged["deckMode"])
        assertNotNull(LanTournamentCodec.extractFromOptions(merged))

        // SavedTablePreset.stripTableMetadata strips __jb_lan_tour
        val stripped = SavedTablePreset.stripTableMetadata(merged)
        assertNull(stripped[LanTournamentState.KEY_LAN_TOURNAMENT])
        assertEquals("CLASSIC", stripped["deckMode"])

        // Malformed JSON safely returns null
        assertNull(LanTournamentCodec.decode("{bad json"))
        assertNull(LanTournamentCodec.decode(""))
    }

    @Test
    fun multiGameProgression_isIdempotent_preservesDisconnectedPlayerPoints_andComputesPodium() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val roomRosterBeforeDisconnect = listOf(
            RoomParticipant(p1, RaftNodeId("n1"), "علی", 0L, ParticipantStatus.ACTIVE, true),
            RoomParticipant(p2, RaftNodeId("n2"), "سارا", 1L, ParticipantStatus.ACTIVE, true),
            RoomParticipant(p3, RaftNodeId("n3"), "رضا", 2L, ParticipantStatus.ACTIVE, true)
        )

        var tour = LanTournamentEngine.createTournament(
            titleFa = "جام دوستان",
            gameIds = listOf("hokm", "dots_and_boxes"),
            scoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
            tournamentId = "lantour_test"
        )

        // Leg 0 finishes
        tour = LanTournamentEngine.recordMatchResult(
            state = tour,
            legIndex = 0,
            gameId = "hokm",
            matchKey = "r:hokm:m1",
            standings = listOf(
                PlayerMatchStanding(p1, totalScore = 10, rank = 1),
                PlayerMatchStanding(p2, totalScore = 7, rank = 2),
                PlayerMatchStanding(p3, totalScore = 4, rank = 3)
            ),
            roomParticipants = roomRosterBeforeDisconnect
        )
        assertFalse(tour.isFinished)
        assertTrue(tour.isCurrentLegCompleted)
        assertTrue(tour.hasNextGame)
        assertEquals("dots_and_boxes", tour.nextGameId)

        // Duplicate record for same leg/matchKey is strictly idempotent
        val duplicate = LanTournamentEngine.recordMatchResult(
            state = tour,
            legIndex = 0,
            gameId = "hokm",
            matchKey = "r:hokm:m1",
            standings = listOf(
                PlayerMatchStanding(p3, totalScore = 10, rank = 1),
                PlayerMatchStanding(p2, totalScore = 7, rank = 2),
                PlayerMatchStanding(p1, totalScore = 4, rank = 3)
            )
        )
        assertEquals(tour, duplicate)

        // Advance to next game
        tour = LanTournamentEngine.advanceToNextGame(tour)
        assertEquals(1, tour.currentGameIndex)
        assertEquals("dots_and_boxes", tour.currentGameId)

        // Suppose p3 disconnects before leg 1 finishes; points from leg 0 must still appear in standings!
        val roomRosterAfterDisconnect = listOf(
            RoomParticipant(p1, RaftNodeId("n1"), "علی", 0L, ParticipantStatus.ACTIVE, true),
            RoomParticipant(p2, RaftNodeId("n2"), "سارا", 1L, ParticipantStatus.ACTIVE, true)
        )
        tour = LanTournamentEngine.recordMatchResult(
            state = tour,
            legIndex = 1,
            gameId = "dots_and_boxes",
            matchKey = "r:dots_and_boxes:m2",
            standings = listOf(
                PlayerMatchStanding(p2, totalScore = 12, rank = 1),
                PlayerMatchStanding(p1, totalScore = 4, rank = 2)
            ),
            roomParticipants = roomRosterAfterDisconnect
        )
        assertTrue(tour.isFinished)
        assertFalse(tour.hasNextGame)

        val finalStandings = LanTournamentEngine.computeStandings(tour, roomRosterAfterDisconnect)
        assertEquals(3, finalStandings.size)
        // p1 = 3 + 2 = 5 (1 win), p2 = 2 + 3 = 5 (1 win) -> tied rank 1!
        assertEquals(1, finalStandings[0].rank)
        assertEquals(5, finalStandings[0].totalPoints)
        assertEquals(1, finalStandings[1].rank)
        assertEquals(5, finalStandings[1].totalPoints)
        // Disconnected p3 still has 1 point at rank 3
        val p3Row = finalStandings.first { it.playerId == "p3" }
        assertEquals(3, p3Row.rank)
        assertEquals(1, p3Row.totalPoints)
        assertEquals("رضا", p3Row.displayName)
    }

    @Test
    fun winnerTakesAllPreset_awardsThreeToWinnerAndZeroToOthers() {
        val tour = LanTournamentEngine.createTournament(
            titleFa = "جام تک‌برنده",
            gameIds = listOf("uno", "yogi"),
            scoringPreset = TournamentScoringPreset.WINNER_TAKES_ALL,
            tournamentId = "lantour_wta"
        )
        val after = LanTournamentEngine.recordMatchResult(
            state = tour,
            legIndex = 0,
            gameId = "uno",
            matchKey = "r:uno:m1",
            standings = listOf(
                PlayerMatchStanding(PlayerId("a"), totalScore = 100, rank = 1),
                PlayerMatchStanding(PlayerId("b"), totalScore = 50, rank = 2),
                PlayerMatchStanding(PlayerId("c"), totalScore = 10, rank = 3)
            )
        )
        assertEquals(3, after.cumulativeStandingsByPlayerId["a"])
        assertEquals(0, after.cumulativeStandingsByPlayerId["b"])
        assertEquals(0, after.cumulativeStandingsByPlayerId["c"])
    }
}
