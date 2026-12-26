package com.example.game.yogi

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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YogiSqliteCrashRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_yogi_crash_recovery.db"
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
            random = SeededRaftRandom(1509L),
            stateMachine = executor
        )
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun androidDrawableValidator_verifiesYogiArtworkAndNineCatalogGames() {
        val validator = AndroidDrawableResourceValidator(context)
        val plugin = YogiGamePlugin()
        assertEquals(
            PluginVerificationResult.Valid,
            PluginVerifier(drawableResourceValidator = validator).verify(plugin)
        )
        val registry = DefaultGameRegistry.create(drawableResourceValidator = validator)
        assertEquals(19, registry.catalogGames().size)
        assertTrue(registry.catalogGames().any { it.id == YogiConstants.GAME_ID })
    }

    @Test
    fun realSqliteCrashRecovery_yogiStacksConstraintsAndEliminatesPlayer_recoversBitIdenticalState() {
        val nodeId = RaftNodeId("node-solo-yg-sqlite")
        val roomId = RoomId("room-sqlite-yogi")
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val clock = LogicalClock(1_000L)
        val config = YogiConfig(
            mode = YogiMode.CLASSIC_ELIMINATION,
            includePhysicalCardChallenges = true,
            livesPerPlayer = 1,
            poseAdoptTimerSeconds = 15,
            customCards = listOf(YogiCustomCardSpec("یک دست روی شانه راست", YogiCardColor.GREEN, false))
        )

        // === SESSION 1 ===
        val (db1, sm1, coord1) = openSingleNodeCoordinator(nodeId, clock)
        assertTrue(
            coord1.governance.createRoom(
                actionId = ActionId("yg-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = nodeId,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = YogiConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = config.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        assertTrue(coord1.governance.joinRoom(ActionId("yg-j2"), p2, RaftNodeId("n2"), "سارا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.joinRoom(ActionId("yg-j3"), p3, RaftNodeId("n3"), "رضا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("yg-r1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("yg-r2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("yg-r3"), p3, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.startMatch(ActionId("yg-start"), p1) is ProposalResult.Accepted)

        assertEquals(RoomPhase.IN_MATCH, sm1.roomState.phase)
        assertEquals(YogiConstants.GAME_ID, sm1.activeGameId)

        var now = 2_000L
        repeat(4) { turnIdx ->
            val st = sm1.activeGameStateAs(YogiMatchState::class.java)!!
            val actor = requireNotNull(st.currentTurnPlayerId)
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("yg-draw-$turnIdx"),
                    YogiBinaryCodec,
                    YogiCommand.DrawConstraintCard(actor, st.turnSequenceNumber, now)
                ) is ProposalResult.Accepted
            )
            val stAfterDraw = sm1.activeGameStateAs(YogiMatchState::class.java)!!
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("yg-adopt-$turnIdx"),
                    YogiBinaryCodec,
                    YogiCommand.ConfirmPoseAdopted(actor, stAfterDraw.turnSequenceNumber, now + 200L)
                ) is ProposalResult.Accepted
            )
            now += 500L
        }

        // Eliminate first player in turnOrder so eliminatedOrder and livingPlayerIds are both non-trivial
        val stMid = sm1.activeGameStateAs(YogiMatchState::class.java)!!
        val target = stMid.turnOrder[0]
        val reporter = stMid.turnOrder[1]
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("yg-rep-elim"),
                YogiBinaryCodec,
                YogiCommand.ReportViolation(reporter, target, now)
            ) is ProposalResult.Accepted
        )
        val seqAfterRep = sm1.activeGameStateAs(YogiMatchState::class.java)!!.turnSequenceNumber
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("yg-conf-elim"),
                YogiBinaryCodec,
                YogiCommand.ConfirmViolation(reporter, seqAfterRep, now + 150L)
            ) is ProposalResult.Accepted
        )

        val snapshotBeforeCrash = requireNotNull(sm1.activeGameStateAs(YogiMatchState::class.java))
        assertEquals(listOf(target), snapshotBeforeCrash.eliminatedOrder)
        assertEquals(2, snapshotBeforeCrash.livingPlayerIds.size)
        assertTrue(snapshotBeforeCrash.constraintsFor(reporter).isNotEmpty())

        db1.close()
        openDb = null

        // === SESSION 2 === Reopen SQLite WAL Raft DB and verify bit-for-bit identical recovery
        val (db2, sm2, coord2) = openSingleNodeCoordinator(nodeId, clock)
        val recoveredState = sm2.activeGameStateAs(YogiMatchState::class.java)
        assertNotNull(recoveredState)
        assertEquals(snapshotBeforeCrash, recoveredState)
        assertEquals(RoomPhase.IN_MATCH, sm2.roomState.phase)

        // Verify idempotent replay guard on duplicate ActionId after restart
        val dupResult = coord2.proposeGameCommand(
            ActionId("yg-conf-elim"),
            YogiBinaryCodec,
            YogiCommand.ConfirmViolation(reporter, seqAfterRep, now + 150L)
        )
        assertTrue(dupResult is ProposalResult.DuplicateActionId)
        assertEquals(snapshotBeforeCrash, sm2.activeGameStateAs(YogiMatchState::class.java))

        db2.close()
        openDb = null
    }
}
