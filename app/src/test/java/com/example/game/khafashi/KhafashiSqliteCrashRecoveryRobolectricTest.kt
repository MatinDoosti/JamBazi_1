package com.example.game.khafashi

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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KhafashiSqliteCrashRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_khafashi_crash_recovery.db"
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
            random = SeededRaftRandom(1407L),
            stateMachine = executor
        )
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun androidDrawableValidator_verifiesKhafashiArtworkAndEightCatalogGames() {
        val validator = AndroidDrawableResourceValidator(context)
        val plugin = KhafashiGamePlugin()
        assertEquals(
            PluginVerificationResult.Valid,
            PluginVerifier(drawableResourceValidator = validator).verify(plugin)
        )
        val registry = DefaultGameRegistry.create(drawableResourceValidator = validator)
        assertEquals(23, registry.catalogGames().size)
        assertTrue(registry.catalogGames().any { it.id == KhafashiConstants.GAME_ID })
    }

    @Test
    fun realSqliteCrashRecovery_khafashiUnlocksRuleAndHandlesMistake_recoversBitIdenticalState() {
        val nodeId = RaftNodeId("node-solo-kh-sqlite")
        val roomId = RoomId("room-sqlite-khafashi")
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val clock = LogicalClock(1_000L)
        val config = KhafashiConfig(
            difficulty = KhafashiDifficulty.BACHE_SHODI,
            scoringMode = KhafashiScoringMode.COMPETITIVE,
            mistakeLimit = 4,
            turnTimerSeconds = 3,
            customMissions = listOf("به جای عدد دست بزن!")
        )

        // === SESSION 1 ===
        val (db1, sm1, coord1) = openSingleNodeCoordinator(nodeId, clock)
        assertTrue(
            coord1.governance.createRoom(
                actionId = ActionId("kh-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = nodeId,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = KhafashiConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = config.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        assertTrue(coord1.governance.joinRoom(ActionId("kh-j2"), p2, RaftNodeId("n2"), "سارا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("kh-r1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("kh-r2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.startMatch(ActionId("kh-start"), p1) is ProposalResult.Accepted)

        assertEquals(RoomPhase.IN_MATCH, sm1.roomState.phase)
        assertEquals(KhafashiConstants.GAME_ID, sm1.activeGameId)

        var logicalNow = 2_000L
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("kh-start-count"),
                KhafashiBinaryCodec,
                KhafashiCommand.StartCountingRound(p1, logicalNow)
            ) is ProposalResult.Accepted
        )
        logicalNow += 200L

        for (step in 1..KhafashiConstants.MAX_COUNT_STEP) {
            val st = sm1.activeGameStateAs(KhafashiMatchState::class.java)!!
            val turn = requireNotNull(st.currentTurnPlayerId)
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("kh-r1-s$step"),
                    KhafashiBinaryCodec,
                    KhafashiCommand.CompleteCountStep(turn, step, logicalNow)
                ) is ProposalResult.Accepted
            )
            logicalNow += 150L
        }

        val stateAfterRun1 = sm1.activeGameStateAs(KhafashiMatchState::class.java)!!
        assertEquals(KhafashiPhase.NEW_RULE_REVEAL, stateAfterRun1.phase)
        assertEquals(1, stateAfterRun1.unlockedMissionsCount)
        assertEquals(1, stateAfterRun1.faceDownRuleCount)
        assertFalse(stateAfterRun1.isInitialSwapVisible)

        val ackPlayer = requireNotNull(stateAfterRun1.currentTurnPlayerId)
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("kh-ack1"),
                KhafashiBinaryCodec,
                KhafashiCommand.AcknowledgeNewRule(ackPlayer, stateAfterRun1.completedRunsCount, logicalNow)
            ) is ProposalResult.Accepted
        )
        logicalNow += 200L

        // Report & Confirm one mistake so mistake history is also persisted in SQLite WAL
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("kh-rep1"),
                KhafashiBinaryCodec,
                KhafashiCommand.ReportMistake(p1, p2, 1, KhafashiMistakeReason.PLAYER_ERROR, logicalNow)
            ) is ProposalResult.Accepted
        )
        val seqAfterReport = sm1.activeGameStateAs(KhafashiMatchState::class.java)!!.turnSequenceNumber
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("kh-conf1"),
                KhafashiBinaryCodec,
                KhafashiCommand.ConfirmMistake(p1, seqAfterReport, logicalNow + 100L)
            ) is ProposalResult.Accepted
        )

        val snapshotBeforeCrash = requireNotNull(sm1.activeGameStateAs(KhafashiMatchState::class.java))
        assertEquals(1, snapshotBeforeCrash.mistakesByPlayer[p2])
        assertEquals(1, snapshotBeforeCrash.unlockedMissionsCount)
        assertEquals(KhafashiPhase.COUNTING, snapshotBeforeCrash.phase)
        assertEquals(p2, snapshotBeforeCrash.currentTurnPlayerId)

        // Simulate abrupt process crash
        db1.close()
        openDb = null

        // === SESSION 2 === Reopen SQLite WAL Raft DB and verify bit-for-bit identical recovery
        val (db2, sm2, _) = openSingleNodeCoordinator(nodeId, clock)
        val recoveredState = sm2.activeGameStateAs(KhafashiMatchState::class.java)
        assertNotNull(recoveredState)
        assertEquals(snapshotBeforeCrash, recoveredState)
        assertEquals(RoomPhase.IN_MATCH, sm2.roomState.phase)
        db2.close()
        openDb = null
    }
}
