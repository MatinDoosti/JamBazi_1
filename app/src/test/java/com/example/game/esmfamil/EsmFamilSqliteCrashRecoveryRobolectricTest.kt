package com.example.game.esmfamil

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.PluginVerificationResult
import com.example.core.gameapi.PluginVerifier
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.data.local.raft.RaftLogDatabase
import com.example.data.local.raft.RoomRaftStorage
import com.example.game.core.RoomAndGameStateMachine
import com.example.game.core.RoomGameCoordinator
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.IdempotentActionExecutor
import com.example.raft.core.LogicalClock
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftNode
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.ActionId
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.transport.RaftTransport
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EsmFamilSqliteCrashRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_esmfamil_crash_recovery.db"
    private var openDb: RaftLogDatabase? = null

    private val noOpTransport = object : RaftTransport {
        override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        openDb?.close()
        openDb = null
        context.deleteDatabase(dbName)
    }

    private fun openSingleNodeCoordinator(
        nodeId: RaftNodeId,
        clock: LogicalClock
    ): Triple<RaftLogDatabase, RoomAndGameStateMachine, RoomGameCoordinator> {
        val db = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db
        val storage = RoomRaftStorage(db)
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))
        val composite = RoomAndGameStateMachine(gameRegistry = registry, isDurableStateMachine = false)
        val executor = IdempotentActionExecutor(delegate = composite, durableStorage = storage)
        val node = RaftNode(
            nodeId = nodeId,
            clusterConfig = RaftClusterConfig.fixedVoters(listOf(nodeId)),
            storage = storage,
            transport = noOpTransport,
            clock = clock,
            random = SeededRaftRandom(606L),
            stateMachine = executor
        )
        // Elect single node deterministically
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun androidDrawableValidator_verifiesEsmFamilGeneratedArtworkAndCatalogRegistration() {
        val validator = AndroidDrawableResourceValidator(context)
        val plugin = EsmFamilGamePlugin()
        assertEquals(
            PluginVerificationResult.Valid,
            PluginVerifier(drawableResourceValidator = validator).verify(plugin)
        )
        val registry = DefaultGameRegistry.create(drawableResourceValidator = validator)
        assertTrue(registry.catalogGames().size >= 2)
        assertTrue(registry.catalogGames().any { it.id == EsmFamilConstants.GAME_ID })
    }

    @Test
    fun realSqliteCrashRecovery_midRoundAfterFirstStopAndMidScoring_recoversExactStateAndIdempotency() {
        val nodeId = RaftNodeId("node-solo-sqlite")
        val roomId = RoomId("room-sqlite-esmfamil")
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val clock = LogicalClock(0L)

        val customConfig = EsmFamilConfig(
            categories = listOf("اسم", "شهر", "میوه"),
            totalRounds = 2,
            stopThreshold = 2,
            roundTimeLimitMs = 90_000L,
            lockFlushGraceMs = 5_000L
        )

        // === SESSION 1: Create room, join 3 players, Ready-Lock start, StartRound 1, 1 of 2 STOP votes ===
        val (db1, sm1, coord1) = openSingleNodeCoordinator(nodeId, clock)
        assertTrue(
            coord1.governance.createRoom(
                actionId = ActionId("g-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.PLAYER_HOST,
                creatorPlayerId = p1,
                creatorNodeId = nodeId,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = customConfig.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        assertTrue(coord1.governance.joinRoom(ActionId("g-join-p2"), p2, RaftNodeId("n2"), "سارا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.joinRoom(ActionId("g-join-p3"), p3, RaftNodeId("n3"), "رضا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("g-ready-p1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("g-ready-p2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("g-ready-p3"), p3, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.startMatch(ActionId("g-start"), p1) is ProposalResult.Accepted)

        assertEquals(RoomPhase.IN_MATCH, sm1.roomState.phase)
        assertEquals(EsmFamilConstants.GAME_ID, sm1.activeGameId)

        assertTrue(
            coord1.proposeGameCommand(
                ActionId("e-start-r1"),
                EsmFamilBinaryCodec,
                EsmFamilCommand.StartRound(roundIndex = 1, nowLogicalMs = 10_000L)
            ) is ProposalResult.Accepted
        )
        val round1Letter = sm1.activeGameStateAs(EsmFamilMatchState::class.java)!!.currentRound!!.letter

        // 1st STOP vote out of threshold=2
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("e-stop-p1"),
                EsmFamilBinaryCodec,
                EsmFamilCommand.PressStop(
                    playerId = p1,
                    roundIndex = 1,
                    answersSnapshot = mapOf("اسم" to "${round1Letter}رمان", "شهر" to "${round1Letter}باد", "میوه" to ""),
                    nowLogicalMs = 20_000L
                )
            ) is ProposalResult.Accepted
        )
        val preCrash1 = sm1.activeGameStateAs(EsmFamilMatchState::class.java)!!
        assertEquals(EsmFamilRoundPhase.WRITING, preCrash1.phase)
        assertEquals(setOf(p1), preCrash1.currentRound!!.stopVotes)

        // SIMULATE HARD CRASH #1: Close real SQLite DB completely
        db1.close()
        openDb = null

        // === SESSION 2: Reopen SQLite DB -> verify exact mid-round recovery, then reach REVIEW_AND_SCORING ===
        val (db2, sm2, coord2) = openSingleNodeCoordinator(nodeId, clock)
        val recovered1 = sm2.activeGameStateAs(EsmFamilMatchState::class.java)
        assertNotNull("Game session must survive real SQLite crash recovery", recovered1)
        assertEquals(preCrash1, recovered1)
        val recoveredRound1 = requireNotNull(recovered1!!.currentRound)
        assertEquals(round1Letter, recoveredRound1.letter)
        assertEquals(setOf(p1), recoveredRound1.stopVotes)

        // Replay duplicate ActionId "e-stop-p1" after restart -> strictly idempotent via durable applied_action_ids!
        val dupResult = coord2.proposeGameCommand(
            ActionId("e-stop-p1"),
            EsmFamilBinaryCodec,
            EsmFamilCommand.PressStop(p1, 1, mapOf("اسم" to "تغییر"), 21_000L)
        )
        assertTrue(dupResult is ProposalResult.DuplicateActionId && dupResult.alreadyApplied)
        assertEquals(preCrash1, sm2.activeGameStateAs(EsmFamilMatchState::class.java))

        // 2nd STOP triggers simultaneous lock -> p3 flushes -> REVIEW_AND_SCORING -> Host adjusts score
        assertTrue(
            coord2.proposeGameCommand(
                ActionId("e-stop-p2"),
                EsmFamilBinaryCodec,
                EsmFamilCommand.PressStop(
                    playerId = p2,
                    roundIndex = 1,
                    answersSnapshot = mapOf("اسم" to "${round1Letter}رمان", "شهر" to "", "میوه" to "${round1Letter}نار"),
                    nowLogicalMs = 25_000L
                )
            ) is ProposalResult.Accepted
        )
        assertEquals(EsmFamilRoundPhase.LOCKED_COLLECTING, sm2.activeGameStateAs(EsmFamilMatchState::class.java)!!.phase)

        assertTrue(
            coord2.proposeGameCommand(
                ActionId("e-flush-p3"),
                EsmFamilBinaryCodec,
                EsmFamilCommand.SubmitLockFlushAnswers(
                    playerId = p3,
                    roundIndex = 1,
                    answersSnapshot = mapOf("اسم" to "${round1Letter}مید", "شهر" to "", "میوه" to ""),
                    nowLogicalMs = 26_000L
                )
            ) is ProposalResult.Accepted
        )
        assertEquals(EsmFamilRoundPhase.REVIEW_AND_SCORING, sm2.activeGameStateAs(EsmFamilMatchState::class.java)!!.phase)

        // Host overrides p3's "اسم" score from 10 to 0 (e.g. invalid word judged by host)
        assertTrue(
            coord2.proposeGameCommand(
                ActionId("e-score-override"),
                EsmFamilBinaryCodec,
                EsmFamilCommand.SetWordScore(p1, 1, p3, "اسم", 0)
            ) is ProposalResult.Accepted
        )
        val preCrash2 = sm2.activeGameStateAs(EsmFamilMatchState::class.java)!!

        // SIMULATE HARD CRASH #2 MID-SCORING: Close SQLite DB again
        db2.close()
        openDb = null

        // === SESSION 3: Reopen SQLite DB -> exact mid-scoring state recovered, finish round 1 & match ===
        val (db3, sm3, coord3) = openSingleNodeCoordinator(nodeId, clock)
        val recovered2 = sm3.activeGameStateAs(EsmFamilMatchState::class.java)
        assertEquals(preCrash2, recovered2)
        val recoveredRound2 = requireNotNull(recovered2!!.currentRound)
        assertEquals(EsmFamilRoundPhase.REVIEW_AND_SCORING, recovered2.phase)
        assertEquals(0, recoveredRound2.assignedScores[p3]!!["اسم"])
        assertEquals(5, recoveredRound2.assignedScores[p1]!!["اسم"])
        assertEquals(20, recoveredRound2.assignedScores[p1]!!["شهر"])
        assertEquals(20, recoveredRound2.assignedScores[p2]!!["میوه"])

        // Attempting CompleteMatch BEFORE match is finished must be rejected by RoomAndGameStateMachine
        assertTrue(coord3.completeMatch(ActionId("g-complete-premature"), EsmFamilConstants.GAME_ID) is ProposalResult.Accepted)
        assertEquals(RoomPhase.IN_MATCH, sm3.roomState.phase)

        // Host finalizes round 1 scores
        assertTrue(
            coord3.proposeGameCommand(
                ActionId("e-approve-r1"),
                EsmFamilBinaryCodec,
                EsmFamilCommand.ApproveRoundScores(p1, 1)
            ) is ProposalResult.Accepted
        )
        val afterR1 = sm3.activeGameStateAs(EsmFamilMatchState::class.java)!!
        assertEquals(EsmFamilRoundPhase.ROUND_RESULTS, afterR1.phase)
        assertEquals(25, afterR1.cumulativeScores[p1])
        assertEquals(25, afterR1.cumulativeScores[p2])
        assertEquals(0, afterR1.cumulativeScores[p3])
        // Tie rank 1, 1, 3
        assertEquals(1, afterR1.standings[0].rank)
        assertEquals(1, afterR1.standings[1].rank)
        assertEquals(3, afterR1.standings[2].rank)

        // Complete round 2 quickly and finish match cleanly back to LOBBY
        coord3.proposeGameCommand(ActionId("e-adv-r2"), EsmFamilBinaryCodec, EsmFamilCommand.AdvanceAfterRoundResults(p1, 1, 40_000L))
        val round2Letter = sm3.activeGameStateAs(EsmFamilMatchState::class.java)!!.currentRound!!.letter
        assertTrue(round2Letter != round1Letter)
        coord3.proposeGameCommand(ActionId("e-r2-s1"), EsmFamilBinaryCodec, EsmFamilCommand.PressStop(p1, 2, mapOf("اسم" to "${round2Letter}لف"), 45_000L))
        coord3.proposeGameCommand(ActionId("e-r2-s2"), EsmFamilBinaryCodec, EsmFamilCommand.PressStop(p2, 2, emptyMap(), 46_000L))
        coord3.proposeGameCommand(ActionId("e-r2-f3"), EsmFamilBinaryCodec, EsmFamilCommand.SubmitLockFlushAnswers(p3, 2, emptyMap(), 47_000L))
        coord3.proposeGameCommand(ActionId("e-r2-fin"), EsmFamilBinaryCodec, EsmFamilCommand.ApproveRoundScores(p1, 2))
        coord3.proposeGameCommand(ActionId("e-r2-end"), EsmFamilBinaryCodec, EsmFamilCommand.AdvanceAfterRoundResults(p1, 2, 55_000L))

        assertTrue(sm3.isActiveGameFinished)
        assertTrue(coord3.completeMatch(ActionId("g-complete-final"), EsmFamilConstants.GAME_ID) is ProposalResult.Accepted)
        assertEquals(RoomPhase.LOBBY, sm3.roomState.phase)
        assertEquals(1, sm3.roomState.completedMatchCount)
        assertNull(sm3.activeGameId)
        assertEquals(45, sm3.lastCompletedGameStateAs(EsmFamilMatchState::class.java)!!.cumulativeScores[p1])

        db3.close()
        openDb = null
    }
}
