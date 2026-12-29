package com.example.game.pantomime

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PantomimeStateMachineAndWordBankTest {

    private val seed = byteArrayOf(0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x08)

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun ctx(parts: List<GameParticipantSnapshot>, logIndex: Long = 1L): GameSessionContext =
        GameSessionContext(
            roomId = RoomId("room-pm"),
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = parts.associateBy { it.playerId },
            logIndex = logIndex,
            logTerm = 1L
        )

    private fun action(seq: Int): ActionId = ActionId("pm-action-$seq")

    @Test
    fun wordBank_has240UniqueAuthenticEntriesAndBalancedBuckets() {
        val words = PantomimeWordBank.ALL_WORDS
        assertTrue("Expected >= 240 entries, got ${words.size}", words.size >= 240)
        assertEquals(240, PantomimeWordBank.TOTAL_COUNT)

        val uniqueIds = words.map { it.id }.toSet()
        assertEquals("Duplicate word IDs detected", words.size, uniqueIds.size)

        val uniquePhrases = words.map { it.textFa.trim() }.toSet()
        assertEquals("Duplicate trimmed Persian phrases detected", words.size, uniquePhrases.size)

        assertTrue(words.all { it.id.isNotBlank() && it.textFa.trim().length >= 2 })

        for (category in PantomimeCategory.entries) {
            for (difficulty in PantomimeDifficulty.entries) {
                val bucket = PantomimeWordBank.entriesFor(category, difficulty)
                assertTrue(
                    "Bucket $category/$difficulty has only ${bucket.size} entries",
                    bucket.size >= 10
                )
            }
        }

        val byCat = PantomimeWordBank.countByCategory()
        assertEquals(8, byCat.size)
        assertTrue(byCat.values.all { it == 30 })

        val byDiff = PantomimeWordBank.countByDifficulty()
        assertEquals(3, byDiff.size)
        assertTrue(byDiff.values.all { it == 80 })
    }

    @Test
    fun wordBank_drawWordNeverRepeatsUntilPoolExhaustedAndAvoidsImmediateExclude() {
        val category = PantomimeCategory.FOOD_DRINK
        val difficulty = PantomimeDifficulty.MEDIUM
        val bucketSize = PantomimeWordBank.entriesFor(category, difficulty).size

        val used = LinkedHashSet<String>()
        repeat(bucketSize) { step ->
            val drawn = PantomimeWordBank.drawWord(category, difficulty, used, seed = 100L + step)
            assertTrue("Repeated word before pool exhausted: ${drawn.id}", used.add(drawn.id))
        }
        assertEquals(bucketSize, used.size)

        // After exhaustion, fallback must still succeed and avoid excludeWordId when bucket.size > 1
        val excluded = used.first()
        val wrapped = PantomimeWordBank.drawWord(
            category = category,
            difficulty = difficulty,
            usedWordIds = used,
            seed = 999L,
            excludeWordId = excluded
        )
        assertNotEquals(excluded, wrapped.id)
    }

    @Test
    fun rulesConfig_validatesBoundsAndRoundTripsRawMap() {
        val custom = PantomimeRulesConfig(
            roundsPerTeam = 4,
            turnDurationSec = 120,
            scaleTimerByDifficulty = false,
            maxFoulsPerTurn = 2,
            applyFoulPenaltyPoint = true,
            allowOneWordSwap = false,
            enabledCategories = setOf(PantomimeCategory.MOVIES_CULTURE, PantomimeCategory.PROVERBS_IDIOMS),
            teamCount = 3
        )
        assertEquals(ConfigValidationResult.Valid, custom.validate(playerCount = 6))
        assertEquals(120, custom.durationSecFor(PantomimeDifficulty.EASY))
        assertEquals(
            custom,
            PantomimeRulesConfig.fromRawConfigMap(custom.toRawConfigMap()).getOrThrow()
        )

        assertTrue(custom.validate(playerCount = 3) is ConfigValidationResult.Invalid)
        assertTrue(custom.validate(playerCount = 5) is ConfigValidationResult.Invalid) // 3 teams need >= 6
        assertTrue(PantomimeRulesConfig(roundsPerTeam = 1).validate(4) is ConfigValidationResult.Invalid)
        assertTrue(PantomimeRulesConfig(turnDurationSec = 30).validate(4) is ConfigValidationResult.Invalid)
        assertTrue(PantomimeRulesConfig(maxFoulsPerTurn = 6).validate(4) is ConfigValidationResult.Invalid)
        assertTrue(PantomimeRulesConfig(enabledCategories = emptySet()).validate(4) is ConfigValidationResult.Invalid)
    }

    @Test
    fun twoTeamMatch_fullLifecycleCoversSwapFoulsTimerExpiryGuessAndRotation() {
        val parts = participants(4)
        val c = ctx(parts)
        val config = PantomimeRulesConfig(
            roundsPerTeam = 2,
            scaleTimerByDifficulty = true,
            maxFoulsPerTurn = 3,
            applyFoulPenaltyPoint = true,
            allowOneWordSwap = true,
            enabledCategories = setOf(
                PantomimeCategory.GENERAL_OBJECTS,
                PantomimeCategory.ANIMALS_NATURE,
                PantomimeCategory.FOOD_DRINK
            ),
            teamCount = 2
        )
        val sm = PantomimeStateMachine(config, parts, seed)
        assertEquals(PantomimePhase.TEAM_SETUP, sm.state.phase)

        // Assign custom 2 teams
        val assignOut = sm.applyCommand(
            c, action(1),
            PantomimeCommand.AssignTeams(
                actorPlayerId = PlayerId("p1"),
                teamAssignments = mapOf(
                    "team_a" to listOf(PlayerId("p1"), PlayerId("p2")),
                    "team_b" to listOf(PlayerId("p3"), PlayerId("p4"))
                ),
                teamNamesFa = mapOf("team_a" to "شاهین‌ها", "team_b" to "عقاب‌ها"),
                nowLogicalMs = 1_000L
            )
        )
        assertTrue(assignOut is GameTransitionOutcome.Applied)
        assertEquals("شاهین‌ها", sm.state.teams[0].nameFa)

        // Start match
        assertTrue(
            sm.applyCommand(c, action(2), PantomimeCommand.StartMatch(PlayerId("p1"), 2_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY, sm.state.phase)
        assertEquals(PlayerId("p1"), sm.state.activeActorPlayerId)

        // Reject disabled category
        assertTrue(
            sm.applyCommand(
                c, action(3),
                PantomimeCommand.SelectCategoryAndDifficulty(
                    PlayerId("p3"),
                    PantomimeCategory.MOVIES_CULTURE,
                    PantomimeDifficulty.HARD,
                    2_500L
                )
            ) is GameTransitionOutcome.Rejected
        )

        // Turn 1 (team_a, p1): Select HARD (3 pts, 120s), swap once, reject 2nd swap & non-actor swap
        assertTrue(
            sm.applyCommand(
                c, action(4),
                PantomimeCommand.SelectCategoryAndDifficulty(
                    PlayerId("p3"),
                    PantomimeCategory.FOOD_DRINK,
                    PantomimeDifficulty.HARD,
                    3_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(PantomimePhase.ACTOR_PREVIEW, sm.state.phase)
        assertEquals(120, sm.state.turnDurationSec)
        val firstWord = sm.state.currentWord!!

        // Non-actor cannot swap
        assertTrue(
            sm.applyCommand(c, action(5), PantomimeCommand.SwapWord(PlayerId("p2"), 3_100L))
                is GameTransitionOutcome.Rejected
        )
        // Actor swaps once successfully
        assertTrue(
            sm.applyCommand(c, action(6), PantomimeCommand.SwapWord(PlayerId("p1"), 3_200L))
                is GameTransitionOutcome.Applied
        )
        assertTrue(sm.state.usedSwapThisTurn)
        assertNotEquals(firstWord.id, sm.state.currentWord!!.id)
        // 2nd swap rejected
        assertTrue(
            sm.applyCommand(c, action(7), PantomimeCommand.SwapWord(PlayerId("p1"), 3_300L))
                is GameTransitionOutcome.Rejected
        )

        // Start timer and guess after 30s -> remaining 90s, awards 3 pts
        assertTrue(
            sm.applyCommand(c, action(8), PantomimeCommand.StartActingTimer(PlayerId("p1"), 10_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(PantomimePhase.ACTING_LIVE, sm.state.phase)
        assertEquals(130_000L, sm.state.turnDeadlineLogicalMs)

        // Reject early timer expiry
        assertTrue(
            sm.applyCommand(c, action(9), PantomimeCommand.ExpireTurnTimer(1, 129_999L))
                is GameTransitionOutcome.Rejected
        )
        // Reject self-foul
        assertTrue(
            sm.applyCommand(c, action(10), PantomimeCommand.RecordFoul(PlayerId("p1"), "تست", 20_000L))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(c, action(11), PantomimeCommand.MarkWordGuessed(PlayerId("p3"), 40_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(PantomimePhase.TURN_SUMMARY, sm.state.phase)
        assertEquals(PantomimeTurnOutcome.GUESSED_CORRECT, sm.state.lastTurnRecord!!.outcome)
        assertEquals(3, sm.state.lastTurnRecord!!.pointsAwarded)
        assertEquals(90, sm.state.lastTurnRecord!!.remainingSeconds)
        assertEquals(3, sm.state.teams[0].score)

        // Advance to Turn 2 (team_b, p3): fail by 3 fouls -> -1 penalty
        assertTrue(
            sm.applyCommand(c, action(12), PantomimeCommand.AdvanceNextTurn(PlayerId("p1"), 45_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(PlayerId("p3"), sm.state.activeActorPlayerId)
        assertTrue(
            sm.applyCommand(
                c, action(13),
                PantomimeCommand.SelectCategoryAndDifficulty(
                    PlayerId("p1"), PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, 46_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(60, sm.state.turnDurationSec)
        assertTrue(
            sm.applyCommand(c, action(14), PantomimeCommand.StartActingTimer(PlayerId("p3"), 50_000L))
                is GameTransitionOutcome.Applied
        )
        assertTrue(
            sm.applyCommand(c, action(15), PantomimeCommand.RecordFoul(PlayerId("p1"), "گفتن حرف اول", 55_000L))
                is GameTransitionOutcome.Applied
        )
        assertTrue(
            sm.applyCommand(c, action(16), PantomimeCommand.RecordFoul(PlayerId("p2"), "اشاره به شی", 60_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(PantomimePhase.ACTING_LIVE, sm.state.phase)
        assertTrue(
            sm.applyCommand(c, action(17), PantomimeCommand.RecordFoul(PlayerId("p1"), "صحبت کردن", 65_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(PantomimePhase.TURN_SUMMARY, sm.state.phase)
        assertEquals(PantomimeTurnOutcome.FAILED_FOULS, sm.state.lastTurnRecord!!.outcome)
        assertEquals(-1, sm.state.lastTurnRecord!!.pointsAwarded)
        assertEquals(-1, sm.state.teams[1].score)
        assertEquals(3, sm.state.lastTurnRecord!!.foulReasonsFa.size)

        // Advance to Turn 3 (team_a, p2 — fair rotation!): expire timer at deadline
        assertTrue(
            sm.applyCommand(c, action(18), PantomimeCommand.AdvanceNextTurn(PlayerId("p3"), 70_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(2, sm.state.roundNumber)
        assertEquals(PlayerId("p2"), sm.state.activeActorPlayerId)
        assertTrue(
            sm.applyCommand(
                c, action(19),
                PantomimeCommand.SelectCategoryAndDifficulty(
                    PlayerId("p4"), PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, 71_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(90, sm.state.turnDurationSec)
        assertTrue(
            sm.applyCommand(c, action(20), PantomimeCommand.StartActingTimer(PlayerId("p2"), 80_000L))
                is GameTransitionOutcome.Applied
        )
        // Wrong expected turn rejected
        assertTrue(
            sm.applyCommand(c, action(21), PantomimeCommand.ExpireTurnTimer(99, 200_000L))
                is GameTransitionOutcome.Rejected
        )
        // Exact deadline succeeds
        assertTrue(
            sm.applyCommand(c, action(22), PantomimeCommand.ExpireTurnTimer(3, 170_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(PantomimeTurnOutcome.TIME_EXPIRED, sm.state.lastTurnRecord!!.outcome)
        assertEquals(0, sm.state.lastTurnRecord!!.pointsAwarded)
        assertEquals(0, sm.state.lastTurnRecord!!.remainingSeconds)

        // Advance to Turn 4 (team_b, p4 — fair rotation!): guessed EASY (1 pt) -> total team_b = 0
        assertTrue(
            sm.applyCommand(c, action(23), PantomimeCommand.AdvanceNextTurn(PlayerId("p2"), 175_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(PlayerId("p4"), sm.state.activeActorPlayerId)
        assertTrue(
            sm.applyCommand(
                c, action(24),
                PantomimeCommand.SelectCategoryAndDifficulty(
                    PlayerId("p1"), PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, 176_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertTrue(
            sm.applyCommand(c, action(25), PantomimeCommand.StartActingTimer(PlayerId("p4"), 180_000L))
                is GameTransitionOutcome.Applied
        )
        assertTrue(
            sm.applyCommand(c, action(26), PantomimeCommand.MarkWordGuessed(PlayerId("p2"), 195_000L))
                is GameTransitionOutcome.Applied
        )
        assertTrue(
            sm.applyCommand(c, action(27), PantomimeCommand.AdvanceNextTurn(PlayerId("p4"), 200_000L))
                is GameTransitionOutcome.Applied
        )

        assertTrue(sm.isMatchFinished)
        assertEquals(PantomimeFinishReason.ROUNDS_COMPLETED, sm.state.finishReason)
        assertFalse(sm.state.isTie)
        assertEquals(setOf("team_a"), sm.state.winningTeamIds)
        assertEquals(setOf(PlayerId("p1")), sm.state.mvpPlayerIds)
        assertEquals(4, sm.state.turnHistory.size)
        assertEquals(3, sm.state.teamStandings[0].score)
        assertEquals(1, sm.state.teamStandings[0].rank)
        assertEquals(0, sm.state.teamStandings[1].score)
        assertEquals(2, sm.state.teamStandings[1].rank)
        assertEquals(4, sm.finalStandings.size)
    }

    @Test
    fun threeTeamSixPlayerMatch_fairRotationAndTieHandlingWorkCleanly() {
        val parts = participants(6)
        val c = ctx(parts)
        val config = PantomimeRulesConfig(
            roundsPerTeam = 2,
            teamCount = 3,
            scaleTimerByDifficulty = false,
            turnDurationSec = 75
        )
        val sm = PantomimeStateMachine(config, parts, seed)
        assertEquals(3, sm.state.teams.size)
        assertTrue(sm.state.teams.all { it.memberPlayerIds.size == 2 })

        assertTrue(
            sm.applyCommand(c, action(1), PantomimeCommand.StartMatch(PlayerId("p1"), 1_000L))
                is GameTransitionOutcome.Applied
        )

        val actorsSeenByTeam = mutableMapOf<String, MutableList<PlayerId>>()
        // Team 0 scores 2, Team 1 scores 2, Team 2 skips both turns (0) -> 1, 1, 3 tie!
        val outcomes = listOf(
            Pair(PantomimeDifficulty.MEDIUM, true), // T0 R1: +2
            Pair(PantomimeDifficulty.EASY, true),   // T1 R1: +1
            Pair(PantomimeDifficulty.EASY, false),  // T2 R1: skip (0)
            Pair(PantomimeDifficulty.EASY, false),  // T0 R2: skip (0) -> total 2
            Pair(PantomimeDifficulty.EASY, true),   // T1 R2: +1 -> total 2
            Pair(PantomimeDifficulty.HARD, false)   // T2 R2: skip (0) -> total 0
        )

        var clock = 2_000L
        var seq = 2
        for ((diff, guessIt) in outcomes) {
            val team = sm.state.activeTeam!!
            val actor = sm.state.activeActorPlayerId!!
            actorsSeenByTeam.getOrPut(team.teamId) { mutableListOf() }.add(actor)

            sm.applyCommand(
                c, action(seq++),
                PantomimeCommand.SelectCategoryAndDifficulty(
                    actor, PantomimeCategory.PROVERBS_IDIOMS, diff, clock
                )
            )
            clock += 1_000L
            assertEquals(75, sm.state.turnDurationSec)
            if (guessIt) {
                sm.applyCommand(c, action(seq++), PantomimeCommand.StartActingTimer(actor, clock))
                clock += 10_000L
                val opposingJudge = sm.state.seats.values.first { it.teamId != team.teamId }.playerId
                sm.applyCommand(c, action(seq++), PantomimeCommand.MarkWordGuessed(opposingJudge, clock))
            } else {
                sm.applyCommand(c, action(seq++), PantomimeCommand.SkipTurn(actor, clock))
            }
            clock += 1_000L
            sm.applyCommand(c, action(seq++), PantomimeCommand.AdvanceNextTurn(actor, clock))
            clock += 1_000L
        }

        // Every team rotated through both unique members before finishing
        assertEquals(3, actorsSeenByTeam.size)
        for ((_, seen) in actorsSeenByTeam) {
            assertEquals(2, seen.toSet().size)
        }

        assertTrue(sm.isMatchFinished)
        assertFalse(sm.state.isTie)
        assertEquals(1, sm.state.winningTeamIds.size)
        assertEquals(listOf(1, 2, 3), sm.state.teamStandings.map { it.rank })
    }

    @Test
    fun earlyLeaveAndTermination_finalizeCleanlyAndSeedIsDeterministic() {
        val parts = participants(4)
        val c = ctx(parts)
        val config = PantomimeRulesConfig(roundsPerTeam = 3, teamCount = 2)

        val sm1 = PantomimeStateMachine(config, parts, seed)
        val sm2 = PantomimeStateMachine(config, parts, seed)
        assertEquals(sm1.state.matchId, sm2.state.matchId)
        assertEquals(sm1.state.teams, sm2.state.teams)

        sm1.applyCommand(c, action(1), PantomimeCommand.StartMatch(PlayerId("p1"), 1_000L))
        val leaveOut = sm1.onParticipantStatusChanged(c, PlayerId("p4"), ParticipantStatus.LEFT)
        assertTrue(leaveOut is GameTransitionOutcome.Applied)
        assertTrue(sm1.isMatchFinished)
        assertEquals(PantomimeFinishReason.INSUFFICIENT_ACTIVE_PLAYERS, sm1.state.finishReason)

        sm2.applyCommand(c, action(1), PantomimeCommand.StartMatch(PlayerId("p1"), 1_000L))
        val termOut = sm2.onEarlyTermination(c)
        assertTrue(termOut is GameTransitionOutcome.Applied)
        assertTrue(sm2.isMatchFinished)
        assertTrue(sm2.state.endedEarly)
        assertEquals(PantomimeFinishReason.EARLY_TERMINATION, sm2.state.finishReason)
    }

    @Test
    fun binaryCodec_roundTripsEveryCommandAndRejectsMalformedPayloads() {
        val commands: List<PantomimeCommand> = listOf(
            PantomimeCommand.AssignTeams(
                actorPlayerId = PlayerId("p1"),
                teamAssignments = mapOf(
                    "team_a" to listOf(PlayerId("p1"), PlayerId("p2")),
                    "team_b" to listOf(PlayerId("p3"), PlayerId("p4"))
                ),
                teamNamesFa = mapOf("team_a" to "سرخ‌ها", "team_b" to "آبی‌ها"),
                nowLogicalMs = 1_000L
            ),
            PantomimeCommand.StartMatch(PlayerId("p1"), 2_000L),
            PantomimeCommand.SelectCategoryAndDifficulty(
                PlayerId("p2"),
                PantomimeCategory.PROVERBS_IDIOMS,
                PantomimeDifficulty.HARD,
                3_000L
            ),
            PantomimeCommand.SwapWord(PlayerId("p1"), 4_000L),
            PantomimeCommand.StartActingTimer(PlayerId("p1"), 5_000L),
            PantomimeCommand.RecordFoul(PlayerId("p3"), "گفتن بخش اول واژه", 6_000L),
            PantomimeCommand.MarkWordGuessed(PlayerId("p2"), 7_000L),
            PantomimeCommand.SkipTurn(PlayerId("p1"), 8_000L),
            PantomimeCommand.ExpireTurnTimer(3, 9_000L),
            PantomimeCommand.AdvanceNextTurn(PlayerId("p4"), 10_000L)
        )

        for (cmd in commands) {
            val encoded = PantomimeBinaryCodec.encodePayload(cmd)
            assertEquals(cmd, PantomimeBinaryCodec.decodePayload(encoded))

            val env = PantomimeBinaryCodec.encodeToEnvelope(cmd)
            assertEquals(cmd, PantomimeBinaryCodec.decodeFromEnvelope(env))
        }

        // Truncated
        assertThrowsCodec { PantomimeBinaryCodec.decodePayload(byteArrayOf(1, 2, 3)) }

        // Wrong magic
        val badMagic = PantomimeBinaryCodec.encodePayload(PantomimeCommand.StartMatch(PlayerId("p1"), 1L))
        badMagic[0] = 0x00
        assertThrowsCodec { PantomimeBinaryCodec.decodePayload(badMagic) }

        // Wrong schema version
        val badVersion = PantomimeBinaryCodec.encodePayload(PantomimeCommand.StartMatch(PlayerId("p1"), 1L))
        badVersion[7] = 99
        assertThrowsCodec { PantomimeBinaryCodec.decodePayload(badVersion) }

        // Trailing bytes
        val trailing = PantomimeBinaryCodec.encodePayload(PantomimeCommand.StartMatch(PlayerId("p1"), 1L)) + byteArrayOf(0x01)
        assertThrowsCodec { PantomimeBinaryCodec.decodePayload(trailing) }

        // Oversized payload
        assertThrowsCodec {
            PantomimeBinaryCodec.decodePayload(ByteArray(PantomimeBinaryCodec.MAX_PAYLOAD_BYTES + 1))
        }

        // Unknown opCode
        val badOp = PantomimeBinaryCodec.encodePayload(PantomimeCommand.StartMatch(PlayerId("p1"), 1L))
        badOp[8] = 127
        assertThrowsCodec { PantomimeBinaryCodec.decodePayload(badOp) }

        // Invalid UTF-8 bytes in reasonFa
        val invalidUtf8Writer = GameBinaryWriter()
        invalidUtf8Writer.writeInt(PantomimeBinaryCodec.MAGIC)
        invalidUtf8Writer.writeInt(PantomimeBinaryCodec.schemaVersion)
        invalidUtf8Writer.writeByte(6) // OP_RECORD_FOUL
        invalidUtf8Writer.writeString("p3")
        invalidUtf8Writer.writeBytes(byteArrayOf(0xC3.toByte(), 0x28.toByte())) // invalid UTF-8
        invalidUtf8Writer.writeLong(100L)
        assertThrowsCodec { PantomimeBinaryCodec.decodePayload(invalidUtf8Writer.toByteArray()) }

        // Invalid expectedTurnNumber < 1
        val badTurn = GameBinaryWriter().apply {
            writeInt(PantomimeBinaryCodec.MAGIC)
            writeInt(PantomimeBinaryCodec.schemaVersion)
            writeByte(9) // OP_EXPIRE_TURN_TIMER
            writeInt(0)
            writeLong(5_000L)
        }.toByteArray()
        assertThrowsCodec { PantomimeBinaryCodec.decodePayload(badTurn) }

        // Invalid category wire code
        val badCat = GameBinaryWriter().apply {
            writeInt(PantomimeBinaryCodec.MAGIC)
            writeInt(PantomimeBinaryCodec.schemaVersion)
            writeByte(3) // OP_SELECT_CATEGORY_DIFFICULTY
            writeString("p1")
            writeString("unknown_cat")
            writeString("easy")
            writeLong(5_000L)
        }.toByteArray()
        assertThrowsCodec { PantomimeBinaryCodec.decodePayload(badCat) }

        // Blank playerId
        val blankPlayer = GameBinaryWriter().apply {
            writeInt(PantomimeBinaryCodec.MAGIC)
            writeInt(PantomimeBinaryCodec.schemaVersion)
            writeByte(2) // OP_START_MATCH
            writeString("   ")
            writeLong(5_000L)
        }.toByteArray()
        assertThrowsCodec { PantomimeBinaryCodec.decodePayload(blankPlayer) }
    }

    @Test
    fun gamePlugin_exposesConsistentMetadataAndCreatesValidStateMachine() {
        val plugin = PantomimeGamePlugin()
        assertEquals(PantomimeConstants.GAME_ID, plugin.metadata.id)
        assertEquals(PantomimeConstants.MIN_PLAYERS, plugin.metadata.playerLimit.minPlayers)
        assertEquals(PantomimeConstants.MAX_PLAYERS, plugin.metadata.playerLimit.maxPlayers)
        assertEquals(PantomimeConstants.GAME_ID, plugin.descriptor.gameId)

        val defaultConfig = plugin.defaultConfig()
        assertEquals(ConfigValidationResult.Valid, plugin.validateConfig(defaultConfig, playerCount = 6))
        assertTrue(plugin.validateConfig(defaultConfig, playerCount = 3) is ConfigValidationResult.Invalid)

        val sm = plugin.createSessionStateMachine(defaultConfig, participants(6), seed)
        assertNotNull(sm.state)
        assertEquals(PantomimePhase.TEAM_SETUP, sm.state.phase)
        assertEquals(2, sm.state.teams.size)
        assertEquals(6, sm.state.seats.size)
    }

    private fun assertThrowsCodec(block: () -> Unit) {
        var threw = false
        try {
            block()
        } catch (_: PayloadEnvelopeCodecException) {
            threw = true
        }
        assertTrue("Expected PayloadEnvelopeCodecException", threw)
    }

    @Test
    fun phase102B_dedup_disconnectedVsLeave_judgeAndHostAuth_trueTie_andWordRedaction() {
        val parts = participants(6)
        val hostId = PlayerId("p1")
        val hostCtx = GameSessionContext(
            roomId = RoomId("room-pm-102b"),
            governanceMode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = hostId,
            participants = parts.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )
        val config = PantomimeRulesConfig(
            roundsPerTeam = 2,
            teamCount = 3,
            scaleTimerByDifficulty = false,
            turnDurationSec = 60
        )
        val sm = PantomimeStateMachine(config, parts, seed)

        // 1. Host auth on AssignTeams and StartMatch (and rejected ActionId can be retried)
        val retryAction = ActionId("pm-auth-retry")
        assertTrue(
            sm.applyCommand(
                hostCtx,
                retryAction,
                PantomimeCommand.StartMatch(PlayerId("p2"), 1_000L)
            ) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(
                hostCtx,
                ActionId("pm-non-host-assign"),
                PantomimeCommand.AssignTeams(
                    actorPlayerId = PlayerId("p2"),
                    teamAssignments = mapOf(
                        "team_a" to listOf(PlayerId("p1"), PlayerId("p2")),
                        "team_b" to listOf(PlayerId("p3"), PlayerId("p4")),
                        "team_c" to listOf(PlayerId("p5"), PlayerId("p6"))
                    ),
                    teamNamesFa = emptyMap(),
                    nowLogicalMs = 1_100L
                )
            ) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(
                hostCtx,
                retryAction,
                PantomimeCommand.StartMatch(hostId, 1_200L)
            ) is GameTransitionOutcome.Applied
        )
        // Duplicate applied ActionId must be rejected
        assertTrue(
            sm.applyCommand(
                hostCtx,
                retryAction,
                PantomimeCommand.StartMatch(hostId, 1_300L)
            ) is GameTransitionOutcome.Rejected
        )

        // 2. Transient DISCONNECTED does NOT finish match
        val discOut = sm.onParticipantStatusChanged(hostCtx, PlayerId("p6"), ParticipantStatus.DISCONNECTED)
        assertFalse(sm.isMatchFinished)
        assertTrue(discOut == null || discOut is GameTransitionOutcome.Applied)
        sm.onParticipantStatusChanged(hostCtx, PlayerId("p6"), ParticipantStatus.ACTIVE)

        // 3. Judge/actor auth + word redaction + true tie (T0: +1, T1: +1, T2: 0 -> [1, 1, 3])
        var clock = 2_000L
        var seq = 100
        val outcomes = listOf(
            PantomimeDifficulty.EASY to true,   // T0 R1: +1 (1 correct)
            PantomimeDifficulty.EASY to true,   // T1 R1: +1 (1 correct)
            PantomimeDifficulty.EASY to false,  // T2 R1: skip (0)
            PantomimeDifficulty.EASY to false,  // T0 R2: skip (0) -> total 1, 1 correct
            PantomimeDifficulty.EASY to false,  // T1 R2: skip (0) -> total 1, 1 correct
            PantomimeDifficulty.EASY to false   // T2 R2: skip (0) -> total 0, 0 correct
        )
        for ((idx, pair) in outcomes.withIndex()) {
            val (diff, guessIt) = pair
            val team = sm.state.activeTeam!!
            val actor = sm.state.activeActorPlayerId!!
            val teammate = team.memberPlayerIds.first { it != actor }
            val opposing = sm.state.seats.values.first { it.teamId != team.teamId }.playerId

            assertTrue(
                sm.applyCommand(
                    hostCtx,
                    action(seq++),
                    PantomimeCommand.SelectCategoryAndDifficulty(actor, PantomimeCategory.FOOD_DRINK, diff, clock)
                ) is GameTransitionOutcome.Applied
            )
            clock += 500L
            // Word redaction during ACTOR_PREVIEW
            assertNotNull(sm.state.redactedForViewer(actor).currentWord)
            assertEquals(null, sm.state.redactedForViewer(teammate).currentWord)
            assertEquals(null, sm.state.redactedForViewer(opposing).currentWord)
            assertEquals(null, sm.state.redactedForViewer(null).currentWord)

            if (guessIt) {
                assertTrue(
                    sm.applyCommand(hostCtx, action(seq++), PantomimeCommand.StartActingTimer(actor, clock))
                        is GameTransitionOutcome.Applied
                )
                clock += 500L
                // Word redaction during ACTING_LIVE
                assertNotNull(sm.state.redactedForViewer(actor).currentWord)
                assertEquals(null, sm.state.redactedForViewer(opposing).currentWord)

                if (idx == 0) {
                    // Self-judge and teammate judge rejected for both RecordFoul and MarkWordGuessed
                    assertTrue(
                        sm.applyCommand(hostCtx, action(seq++), PantomimeCommand.RecordFoul(teammate, "تست", clock))
                            is GameTransitionOutcome.Rejected
                    )
                    assertTrue(
                        sm.applyCommand(hostCtx, action(seq++), PantomimeCommand.MarkWordGuessed(actor, clock))
                            is GameTransitionOutcome.Rejected
                    )
                    assertTrue(
                        sm.applyCommand(hostCtx, action(seq++), PantomimeCommand.MarkWordGuessed(teammate, clock))
                            is GameTransitionOutcome.Rejected
                    )
                }
                assertTrue(
                    sm.applyCommand(hostCtx, action(seq++), PantomimeCommand.MarkWordGuessed(opposing, clock))
                        is GameTransitionOutcome.Applied
                )
            } else {
                if (idx == 2) {
                    // Non-actor / non-host cannot skip turn
                    assertTrue(
                        sm.applyCommand(hostCtx, action(seq++), PantomimeCommand.SkipTurn(opposing, clock))
                            is GameTransitionOutcome.Rejected
                    )
                }
                assertTrue(
                    sm.applyCommand(hostCtx, action(seq++), PantomimeCommand.SkipTurn(actor, clock))
                        is GameTransitionOutcome.Applied
                )
            }
            // In TURN_SUMMARY, word is visible to everyone
            assertEquals(PantomimePhase.TURN_SUMMARY, sm.state.phase)
            assertNotNull(sm.state.redactedForViewer(opposing).currentWord)

            clock += 500L
            assertTrue(
                sm.applyCommand(hostCtx, action(seq++), PantomimeCommand.AdvanceNextTurn(actor, clock))
                    is GameTransitionOutcome.Applied
            )
            clock += 500L
        }

        assertTrue(sm.isMatchFinished)
        assertTrue(sm.state.isTie)
        assertEquals(2, sm.state.winningTeamIds.size)
        assertEquals(listOf(1, 1, 3), sm.state.teamStandings.map { it.rank })

        // Verify KICKED on a 6-player match: first kick keeps playing, kicking whole team ends cleanly
        val smLeave = PantomimeStateMachine(config, parts, seed)
        smLeave.applyCommand(hostCtx, action(1), PantomimeCommand.StartMatch(hostId, 1_000L))
        val p6Team = smLeave.state.teams.first { PlayerId("p6") in it.memberPlayerIds }
        val p6Mate = p6Team.memberPlayerIds.first { it != PlayerId("p6") }
        val kickOne = smLeave.onParticipantStatusChanged(hostCtx, PlayerId("p6"), ParticipantStatus.KICKED)
        assertTrue(kickOne is GameTransitionOutcome.Applied)
        assertFalse(smLeave.isMatchFinished)
        val kickMate = smLeave.onParticipantStatusChanged(hostCtx, p6Mate, ParticipantStatus.KICKED)
        assertTrue(kickMate is GameTransitionOutcome.Applied)
        assertTrue(smLeave.isMatchFinished)
        assertEquals(PantomimeFinishReason.INSUFFICIENT_ACTIVE_PLAYERS, smLeave.state.finishReason)
    }
}
