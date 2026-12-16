package com.example.game.dotsandboxes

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
class DotsAndBoxesSqliteCrashRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_dots_and_boxes_crash_recovery.db"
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
            random = SeededRaftRandom(808L),
            stateMachine = executor
        )
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun androidDrawableValidator_verifiesDotsAndBoxesArtworkAndBothCatalogGames() {
        val validator = AndroidDrawableResourceValidator(context)
        val plugin = DotsAndBoxesGamePlugin()
        assertEquals(
            PluginVerificationResult.Valid,
            PluginVerifier(drawableResourceValidator = validator).verify(plugin)
        )
        val registry = DefaultGameRegistry.create(drawableResourceValidator = validator)
        assertTrue(registry.catalogGames().size >= 2)
        assertTrue(registry.catalogGames().any { it.id == DotsAndBoxesConstants.GAME_ID })
    }

    @Test
    fun realSqliteCrashRecovery_midMatchBoxCaptureAndBonusTurn_recoversExactStateAndCompletes() {
        val nodeId = RaftNodeId("node-solo-db-sqlite")
        val roomId = RoomId("room-sqlite-dots")
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val clock = LogicalClock(0L)
        val config = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4, turnTimeLimitMs = 30_000L)

        // === SESSION 1: Create room, start Dots & Boxes, capture box (0,0) for bonus turn ===
        val (db1, sm1, coord1) = openSingleNodeCoordinator(nodeId, clock)
        assertTrue(
            coord1.governance.createRoom(
                actionId = ActionId("db-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = nodeId,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = DotsAndBoxesConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = config.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        assertTrue(coord1.governance.joinRoom(ActionId("db-join-p2"), p2, RaftNodeId("n2"), "سارا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("db-ready-p1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("db-ready-p2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.startMatch(ActionId("db-start"), p1) is ProposalResult.Accepted)

        assertEquals(RoomPhase.IN_MATCH, sm1.roomState.phase)
        assertEquals(DotsAndBoxesConstants.GAME_ID, sm1.activeGameId)

        val initialState = sm1.activeGameStateAs(DotsAndBoxesMatchState::class.java)!!
        val firstPlayer = initialState.turnOrder[0]
        val secondPlayer = initialState.turnOrder[1]

        // Claim 4 edges of box (0,0): first, second, first, second -> second completes box (0,0) & keeps turn!
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("db-e1"),
                DotsAndBoxesBinaryCodec,
                DotsAndBoxesCommand.ClaimEdge(firstPlayer, BoardEdge(EdgeOrientation.HORIZONTAL, 0, 0), 1_000L)
            ) is ProposalResult.Accepted
        )
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("db-e2"),
                DotsAndBoxesBinaryCodec,
                DotsAndBoxesCommand.ClaimEdge(secondPlayer, BoardEdge(EdgeOrientation.HORIZONTAL, 1, 0), 2_000L)
            ) is ProposalResult.Accepted
        )
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("db-e3"),
                DotsAndBoxesBinaryCodec,
                DotsAndBoxesCommand.ClaimEdge(firstPlayer, BoardEdge(EdgeOrientation.VERTICAL, 0, 0), 3_000L)
            ) is ProposalResult.Accepted
        )
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("db-e4"),
                DotsAndBoxesBinaryCodec,
                DotsAndBoxesCommand.ClaimEdge(secondPlayer, BoardEdge(EdgeOrientation.VERTICAL, 0, 1), 4_000L)
            ) is ProposalResult.Accepted
        )

        val preCrash = sm1.activeGameStateAs(DotsAndBoxesMatchState::class.java)!!
        assertEquals(1, preCrash.scores[secondPlayer])
        assertEquals(secondPlayer, preCrash.boxOwners[0][0])
        assertEquals(secondPlayer, preCrash.currentTurnPlayerId)
        assertTrue(preCrash.lastMoveGrantedBonusTurn)

        // SIMULATE HARD CRASH: Close SQLite DB completely
        db1.close()
        openDb = null

        // === SESSION 2: Reopen SQLite DB -> verify exact board, scores, bonus turn & idempotent ActionId ===
        val (db2, sm2, coord2) = openSingleNodeCoordinator(nodeId, clock)
        val recovered = sm2.activeGameStateAs(DotsAndBoxesMatchState::class.java)
        assertNotNull("Dots & Boxes match must survive real SQLite crash recovery", recovered)
        assertEquals(preCrash, recovered)

        // Replaying db-e4 must be strictly deduplicated via durable applied_action_ids
        val dup = coord2.proposeGameCommand(
            ActionId("db-e4"),
            DotsAndBoxesBinaryCodec,
            DotsAndBoxesCommand.ClaimEdge(secondPlayer, BoardEdge(EdgeOrientation.VERTICAL, 0, 1), 4_500L)
        )
        assertTrue(dup is ProposalResult.DuplicateActionId && dup.alreadyApplied)
        assertEquals(preCrash, sm2.activeGameStateAs(DotsAndBoxesMatchState::class.java))

        // Finish all remaining unclaimed edges on 4x4 until MATCH_FINISHED
        val remainingEdges = buildList {
            for (r in 0 until config.dotsRows) {
                for (c in 0 until config.dotsCols - 1) {
                    val edge = BoardEdge(EdgeOrientation.HORIZONTAL, r, c)
                    if (!sm2.activeGameStateAs(DotsAndBoxesMatchState::class.java)!!.isEdgeClaimed(edge)) {
                        add(edge)
                    }
                }
            }
            for (r in 0 until config.dotsRows - 1) {
                for (c in 0 until config.dotsCols) {
                    val edge = BoardEdge(EdgeOrientation.VERTICAL, r, c)
                    if (!sm2.activeGameStateAs(DotsAndBoxesMatchState::class.java)!!.isEdgeClaimed(edge)) {
                        add(edge)
                    }
                }
            }
        }

        var seq = 10
        for (edge in remainingEdges) {
            val currentTurn = requireNotNull(sm2.activeGameStateAs(DotsAndBoxesMatchState::class.java)!!.currentTurnPlayerId)
            seq++
            assertTrue(
                coord2.proposeGameCommand(
                    ActionId("db-finish-$seq"),
                    DotsAndBoxesBinaryCodec,
                    DotsAndBoxesCommand.ClaimEdge(currentTurn, edge, seq * 1_000L)
                ) is ProposalResult.Accepted
            )
        }

        val finished = sm2.activeGameStateAs(DotsAndBoxesMatchState::class.java)!!
        assertTrue(sm2.isActiveGameFinished)
        assertEquals(DotsAndBoxesPhase.MATCH_FINISHED, finished.phase)
        assertEquals(9, finished.claimedBoxesCount)
        assertEquals(9, finished.scores.values.sum())

        // CompleteMatch returns cleanly to LOBBY
        assertTrue(coord2.completeMatch(ActionId("db-complete"), DotsAndBoxesConstants.GAME_ID) is ProposalResult.Accepted)
        assertEquals(RoomPhase.LOBBY, sm2.roomState.phase)
        assertEquals(1, sm2.roomState.completedMatchCount)
        assertNull(sm2.activeGameId)
        assertEquals(finished, sm2.lastCompletedGameStateAs(DotsAndBoxesMatchState::class.java))

        db2.close()
        openDb = null
    }
}
