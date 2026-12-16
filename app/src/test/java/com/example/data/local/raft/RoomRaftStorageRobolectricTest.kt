package com.example.data.local.raft

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.raft.core.IdempotentActionExecutor
import com.example.raft.core.LogicalClock
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftNode
import com.example.raft.core.RaftStateMachine
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodec
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftHardState
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftLogEntryType
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftSnapshotMetadata
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.raft.storage.RaftStorage
import com.example.raft.storage.SimulatedNodeCrashException
import com.example.raft.transport.RaftTransport
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomRaftStorageRobolectricTest {

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        RaftLogDatabase::class.java
    )

    private lateinit var context: Context
    private val dbName = "test_jambazi_raft_log.db"
    private var openDb: RaftLogDatabase? = null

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

    @Test
    fun raftLogDatabase_enforcesWalAndFullSynchronousMode() {
        val db = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db

        val status = db.readDurabilityStatus()
        assertEquals("wal", status.journalMode.lowercase())
        assertEquals(2, status.synchronousMode) // PRAGMA synchronous = FULL (2)
        assertTrue(status.foreignKeysEnabled)
    }

    @Test
    fun roomRaftStorage_persistsHardStateLogReplaceSuffixAndSnapshotAcrossReopen() {
        val db1 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db1
        val storage1 = RoomRaftStorage(db1)

        storage1.saveHardState(
            RaftHardState(currentTerm = 4L, votedFor = RaftNodeId("n2"), durableCommitIndex = 2L)
        )
        storage1.appendEntries(
            listOf(
                RaftLogEntry(1L, 1L, RaftLogEntryType.NO_OP, null, VersionedPayloadEnvelope.noOp()),
                RaftLogEntry(2L, 2L, RaftLogEntryType.COMMAND, ActionId("act-1"), VersionedPayloadEnvelope.utf8Command("حرکت-اول")),
                RaftLogEntry(3L, 2L, RaftLogEntryType.COMMAND, ActionId("act-stale"), VersionedPayloadEnvelope.utf8Command("تعارض"))
            )
        )
        storage1.replaceSuffix(
            fromIndexInclusive = 3L,
            entries = listOf(
                RaftLogEntry(3L, 4L, RaftLogEntryType.COMMAND, ActionId("act-2"), VersionedPayloadEnvelope.utf8Command("حرکت-اصلاح‌شده"))
            )
        )
        storage1.saveSnapshotMetadata(
            RaftSnapshotMetadata(lastIncludedIndex = 2L, lastIncludedTerm = 2L, configurationPlaceholder = "v1")
        )

        // Close and reopen SQLite file to verify true disk durability
        db1.close()
        openDb = null

        val db2 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db2
        val storage2 = RoomRaftStorage(db2)

        assertEquals(
            RaftHardState(currentTerm = 4L, votedFor = RaftNodeId("n2"), durableCommitIndex = 2L),
            storage2.loadHardState()
        )
        assertEquals(3L to 4L, storage2.lastLogIndexAndTerm())
        assertEquals(ActionId("act-2"), storage2.loadEntry(3L)?.actionId)
        assertEquals(
            "حرکت-اصلاح‌شده",
            String(storage2.loadEntry(3L)!!.envelope.payload, Charsets.UTF_8)
        )
        assertEquals(
            RaftSnapshotMetadata(lastIncludedIndex = 2L, lastIncludedTerm = 2L, configurationPlaceholder = "v1"),
            storage2.loadSnapshotMetadata()
        )

        storage2.truncateSuffix(3L)
        assertNull(storage2.loadEntry(3L))
        assertEquals(2L to 2L, storage2.lastLogIndexAndTerm())
    }

    @Test
    fun raftNodeBackedByRoomRaftStorage_recoversCommittedStateAfterDatabaseReopen() {
        val nodeId = RaftNodeId("n1")
        val config = RaftClusterConfig.fixedVoters(listOf(nodeId))
        val noopTransport = object : RaftTransport {
            override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
        }
        val clock = LogicalClock(0L)

        // Session 1: elect, commit 2 Persian commands, then close DB (simulating process restart)
        val db1 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db1
        val node1 = RaftNode(
            nodeId = nodeId,
            clusterConfig = config,
            storage = RoomRaftStorage(db1),
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(99L)
        )
        clock.advanceBy(7_000L)
        node1.tick()
        assertTrue(node1.noOpCommittedInCurrentTerm)
        assertTrue(
            node1.proposeCommand(ActionId("room-cmd-1"), VersionedPayloadEnvelope.utf8Command("نوبت-اول"))
                is ProposalResult.Accepted
        )
        assertTrue(
            node1.proposeCommand(ActionId("room-cmd-2"), VersionedPayloadEnvelope.utf8Command("نوبت-دوم"))
                is ProposalResult.Accepted
        )
        assertEquals(3L, node1.commitIndex)
        db1.close()
        openDb = null

        // Session 2: reopen DB, recreate RaftNode, assert exact hard state and replayed commands
        val db2 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db2
        val recovered = RaftNode(
            nodeId = nodeId,
            clusterConfig = config,
            storage = RoomRaftStorage(db2),
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(100L)
        )
        assertEquals(1L, recovered.currentTerm)
        assertEquals(nodeId, recovered.votedFor)
        assertEquals(3L, recovered.commitIndex)
        assertEquals(3L, recovered.lastApplied)
        assertEquals(
            listOf(ActionId("room-cmd-1"), ActionId("room-cmd-2")),
            recovered.stateMachine.executedCommandsSnapshot().map { it.actionId }
        )
    }

    @Test
    fun raftLogDatabase_migration1To2_preservesHardStateAndLogAndCreatesAppliedActionsTable() {
        val migrationDbName = "test_jambazi_raft_migration.db"
        context.deleteDatabase(migrationDbName)
        try {
            val encoded = PayloadEnvelopeCodec.encode(VersionedPayloadEnvelope.utf8Command("داده-نسخه-۱"))
            migrationHelper.createDatabase(migrationDbName, 1).apply {
                execSQL(
                    "INSERT INTO raft_hard_state (singleton_id, current_term, voted_for, durable_commit_index) " +
                        "VALUES (1, 3, 'n1', 1)"
                )
                execSQL(
                    "INSERT INTO raft_log_entries (log_index, term, entry_type, action_id, encoded_envelope) " +
                        "VALUES (1, 3, 'COMMAND', 'mig-act-1', ?)",
                    arrayOf<Any>(encoded)
                )
                close()
            }

            migrationHelper.runMigrationsAndValidate(
                migrationDbName,
                2,
                true,
                RaftLogDatabase.MIGRATION_1_2
            ).close()

            val migratedDb = RaftLogDatabase.create(context, migrationDbName, allowMainThreadQueries = true)
            openDb = migratedDb
            val storage = RoomRaftStorage(migratedDb)
            assertEquals(RaftHardState(3L, RaftNodeId("n1"), 1L), storage.loadHardState())
            assertEquals(ActionId("mig-act-1"), storage.loadEntry(1L)?.actionId)
            assertTrue(storage.loadAppliedActionIds().isEmpty())
            storage.recordAppliedAction(ActionId("mig-act-1"), 1L)
            assertEquals(setOf(ActionId("mig-act-1")), storage.loadAppliedActionIds())
        } finally {
            openDb?.close()
            openDb = null
            context.deleteDatabase(migrationDbName)
        }
    }

    @Test
    fun roomRaftStorage_crashAfterDurableCommitBeforeApply_replaysExactlyOnceOnReopen() {
        val nodeId = RaftNodeId("n1")
        val config = RaftClusterConfig.fixedVoters(listOf(nodeId))
        val noopTransport = object : RaftTransport {
            override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
        }
        val clock = LogicalClock(0L)
        val persistentSideEffectLog = mutableListOf<ActionId>()
        val persistentDelegate = object : RaftStateMachine {
            override fun apply(entry: RaftLogEntry) {
                entry.actionId?.let { persistentSideEffectLog += it }
            }
        }

        // Session 1: wrap RoomRaftStorage to crash right AFTER durableCommitIndex persists to SQLite, BEFORE apply runs
        val db1 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db1
        val realStorage1 = RoomRaftStorage(db1)
        var crashOnNextCommitIncrease = false
        val crashingStorage = object : RaftStorage by realStorage1 {
            override fun saveHardState(hardState: RaftHardState) {
                val prevCommit = realStorage1.loadHardState().durableCommitIndex
                realStorage1.saveHardState(hardState)
                if (crashOnNextCommitIncrease && hardState.durableCommitIndex > prevCommit) {
                    crashOnNextCommitIncrease = false
                    throw SimulatedNodeCrashException(nodeId, "Crash after SQLite durableCommitIndex save before apply")
                }
            }
        }

        val node1 = RaftNode(
            nodeId = nodeId,
            clusterConfig = config,
            storage = crashingStorage,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(201L),
            stateMachine = IdempotentActionExecutor(delegate = persistentDelegate, durableStorage = crashingStorage)
        )
        clock.advanceBy(7_000L)
        node1.tick()
        assertTrue(node1.noOpCommittedInCurrentTerm)

        crashOnNextCommitIncrease = true
        val act1 = ActionId("sqlite-window-2a")
        try {
            node1.proposeCommand(act1, VersionedPayloadEnvelope.utf8Command("کرش-قبل-اعمال"))
            fail("Expected crash immediately after durableCommitIndex SQLite commit")
        } catch (_: SimulatedNodeCrashException) {
            // expected
        }
        assertEquals(0, persistentSideEffectLog.size)
        assertEquals(2L, realStorage1.loadHardState().durableCommitIndex)
        assertTrue(realStorage1.loadAppliedActionIds().isEmpty())
        db1.close()
        openDb = null

        // Session 2: reopen real SQLite DB -> unapplied committed entry MUST replay deterministically exactly once!
        val db2 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db2
        val storage2 = RoomRaftStorage(db2)
        val recovered = RaftNode(
            nodeId = nodeId,
            clusterConfig = config,
            storage = storage2,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(202L),
            stateMachine = IdempotentActionExecutor(delegate = persistentDelegate, durableStorage = storage2)
        )
        assertEquals(2L, recovered.commitIndex)
        assertEquals(2L, recovered.lastApplied)
        assertEquals(listOf(act1), persistentSideEffectLog)
        assertEquals(setOf(act1), storage2.loadAppliedActionIds())
    }

    @Test
    fun roomRaftStorage_crashAfterDelegateApplyBeforeLastAppliedAdvances_preventsDuplicateOnReopen() {
        val nodeId = RaftNodeId("n1")
        val config = RaftClusterConfig.fixedVoters(listOf(nodeId))
        val noopTransport = object : RaftTransport {
            override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
        }
        val clock = LogicalClock(0L)
        val persistentSideEffectLog = mutableListOf<ActionId>()
        val persistentDelegate = object : RaftStateMachine {
            override fun apply(entry: RaftLogEntry) {
                entry.actionId?.let { persistentSideEffectLog += it }
            }
        }

        // Session 1: crash strictly AFTER delegate.apply() + SQLite raft_applied_actions commit and BEFORE lastApplied advances!
        val db1 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db1
        val storage1 = RoomRaftStorage(db1)
        val node1 = RaftNode(
            nodeId = nodeId,
            clusterConfig = config,
            storage = storage1,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(301L),
            stateMachine = IdempotentActionExecutor(delegate = persistentDelegate, durableStorage = storage1)
        )
        clock.advanceBy(7_000L)
        node1.tick()
        assertTrue(node1.noOpCommittedInCurrentTerm)

        val act = ActionId("sqlite-window-2b")
        node1.onBeforeAdvanceLastApplied = { entry ->
            if (entry.actionId == act) {
                throw SimulatedNodeCrashException(nodeId, "Crash after delegate+SQLite record before lastApplied advances")
            }
        }
        try {
            node1.proposeCommand(act, VersionedPayloadEnvelope.utf8Command("کرش-پیش-از-lastApplied"))
            fail("Expected crash before lastApplied advances")
        } catch (_: SimulatedNodeCrashException) {
            // expected
        }
        assertEquals(1L, node1.lastApplied)
        assertEquals(2L, node1.commitIndex)
        assertEquals(listOf(act), persistentSideEffectLog)
        assertEquals(setOf(act), storage1.loadAppliedActionIds())
        db1.close()
        openDb = null

        // Session 2: reopen real SQLite DB -> fresh IdempotentActionExecutor MUST NOT double-apply act on persistentDelegate!
        val db2 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db2
        val storage2 = RoomRaftStorage(db2)
        val executor2 = IdempotentActionExecutor(delegate = persistentDelegate, durableStorage = storage2)
        val recovered = RaftNode(
            nodeId = nodeId,
            clusterConfig = config,
            storage = storage2,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(302L),
            stateMachine = executor2
        )
        assertEquals(2L, recovered.commitIndex)
        assertEquals(2L, recovered.lastApplied)
        assertEquals(listOf(act), persistentSideEffectLog) // Strictly ONCE across crash + full SQLite restart!
        assertEquals(1, executor2.durableDuplicateSkippedCount())
    }

    @Test
    fun roomRaftStorage_membershipChangeCrashBeforeCommitAndAfterCommitBeforeApply_recoversExactConfigOnReopen() {
        val n1 = RaftNodeId("n1")
        val n2 = RaftNodeId("n2")
        val initialConfig = RaftClusterConfig.fixedVoters(listOf(n1))
        val noopTransport = object : RaftTransport {
            override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
        }
        val clock = LogicalClock(0L)

        // Session 1: persist CONFIGURATION adding n2 as non-voter, then crash strictly AFTER durableCommitIndex save and BEFORE apply!
        val db1 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db1
        val realStorage1 = RoomRaftStorage(db1)
        var crashOnNextCommitSave = false
        val crashingStorage = object : RaftStorage by realStorage1 {
            override fun saveHardState(hardState: RaftHardState) {
                val prev = realStorage1.loadHardState().durableCommitIndex
                realStorage1.saveHardState(hardState)
                if (crashOnNextCommitSave && hardState.durableCommitIndex > prev) {
                    crashOnNextCommitSave = false
                    throw SimulatedNodeCrashException(n1, "Crash after committing CONFIGURATION entry on SQLite")
                }
            }
        }

        val node1 = RaftNode(
            nodeId = n1,
            clusterConfig = initialConfig,
            storage = crashingStorage,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(401L)
        )
        clock.advanceBy(7_000L)
        node1.tick()
        assertTrue(node1.noOpCommittedInCurrentTerm)

        crashOnNextCommitSave = true
        try {
            node1.proposeMembershipChange(
                com.example.raft.core.MembershipChange.AddNonVoter(n2),
                actionId = ActionId("sqlite-cfg-add-n2")
            )
            fail("Expected crash right after durableCommitIndex SQLite save for CONFIGURATION entry")
        } catch (_: SimulatedNodeCrashException) {
            // expected
        }
        assertEquals(2L, realStorage1.loadHardState().durableCommitIndex)
        assertEquals(RaftLogEntryType.CONFIGURATION, realStorage1.loadEntry(2L)?.type)
        db1.close()
        openDb = null

        // Session 2: reopen real SQLite DB -> node MUST recover exact active AND committed RaftClusterConfig including nonVoter n2!
        val db2 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db2
        val storage2 = RoomRaftStorage(db2)
        val recovered = RaftNode(
            nodeId = n1,
            clusterConfig = initialConfig,
            storage = storage2,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(402L)
        )
        assertEquals(2L, recovered.commitIndex)
        assertEquals(2L, recovered.lastApplied)
        assertEquals(2L, recovered.latestConfigLogIndex)
        assertEquals(2L, recovered.committedConfigLogIndex)
        assertTrue(recovered.clusterConfig.isNonVoter(n2))
        assertTrue(recovered.committedClusterConfig.isNonVoter(n2))
        assertEquals(setOf(n1), recovered.committedClusterConfig.voters)
    }

    @Test
    fun roomRaftStorage_governanceStateMachineWindow2AAnd2BCrash_noDuplicateDurableSideEffectsOnReopen() {
        val n1 = RaftNodeId("n1")
        val config = RaftClusterConfig.fixedVoters(listOf(n1))
        val noopTransport = object : RaftTransport {
            override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
        }
        val clock = LogicalClock(0L)
        val durableGovernanceEffects = mutableListOf<String>()

        // Persistent governance state machine (isDurableStateMachine = true) recording committed transitions
        val persistentGovSm = com.example.governance.RoomGovernanceStateMachine(
            isDurableStateMachine = true,
            onStateCommitted = { _, record ->
                durableGovernanceEffects += "${record.actionId.value}:${record.outcome}"
            }
        )

        // Session 1: create room, then crash on JoinRoom AFTER delegate+SQLite applied record and BEFORE lastApplied advances (Window 2B)!
        val db1 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db1
        val storage1 = RoomRaftStorage(db1)
        val node1 = RaftNode(
            nodeId = n1,
            clusterConfig = config,
            storage = storage1,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(501L),
            stateMachine = IdempotentActionExecutor(delegate = persistentGovSm, durableStorage = storage1)
        )
        clock.advanceBy(7_000L)
        node1.tick()
        assertTrue(node1.noOpCommittedInCurrentTerm)

        val coord1 = com.example.governance.RoomGovernanceCoordinator(node1, persistentGovSm)
        val createAct = ActionId("sqlite-gov-create")
        val joinAct = ActionId("sqlite-gov-join")

        coord1.createRoom(
            actionId = createAct,
            roomId = com.example.governance.RoomId("sqlite-room"),
            mode = com.example.governance.RoomGovernanceMode.PLAYER_HOST,
            creatorPlayerId = com.example.governance.PlayerId("p1"),
            creatorNodeId = n1,
            creatorDisplayName = "میزبان-پایدار",
            settings = com.example.governance.LobbySettings("esm_famil")
        )
        assertEquals(1, durableGovernanceEffects.size)

        node1.onBeforeAdvanceLastApplied = { entry ->
            if (entry.actionId == joinAct) {
                throw SimulatedNodeCrashException(n1, "Window 2B crash after governance apply before lastApplied advances")
            }
        }
        try {
            coord1.joinRoom(joinAct, com.example.governance.PlayerId("p2"), RaftNodeId("n2"), "بازیکن-دو")
            fail("Expected Window 2B crash")
        } catch (_: SimulatedNodeCrashException) {
            // expected
        }
        assertEquals(2, durableGovernanceEffects.size)
        assertEquals(setOf(createAct, joinAct), storage1.loadAppliedActionIds())
        db1.close()
        openDb = null

        // Session 2: reopen real SQLite DB -> persistent governance delegate MUST NOT re-apply either action!
        val db2 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db2
        val storage2 = RoomRaftStorage(db2)
        val executor2 = IdempotentActionExecutor(delegate = persistentGovSm, durableStorage = storage2)
        val recovered = RaftNode(
            nodeId = n1,
            clusterConfig = config,
            storage = storage2,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(502L),
            stateMachine = executor2
        )
        assertEquals(3L, recovered.commitIndex)
        assertEquals(3L, recovered.lastApplied)
        assertEquals(2, durableGovernanceEffects.size) // Zero duplicate side effects!
        assertEquals(2, executor2.durableDuplicateSkippedCount())
        assertEquals(2, persistentGovSm.state.activeParticipants.size)

        // Session 3: verify a fresh volatile RoomGovernanceStateMachine (isDurableStateMachine = false) rebuilds exact RoomState from SQLite log!
        val rebuiltVolatileSm = com.example.governance.RoomGovernanceStateMachine(isDurableStateMachine = false)
        val rebuiltExecutor = IdempotentActionExecutor(delegate = rebuiltVolatileSm, durableStorage = storage2)
        val rebuiltNode = RaftNode(
            nodeId = n1,
            clusterConfig = config,
            storage = storage2,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(503L),
            stateMachine = rebuiltExecutor
        )
        assertEquals(3L, rebuiltNode.lastApplied)
        assertEquals(persistentGovSm.state, rebuiltVolatileSm.state)
    }

    @Test
    fun roomRaftStorage_volatileGovernanceReplayAndDuplicateActionIdAtTwoIndicesAcrossReopen_appliesStrictlyOnce() {
        val n1 = RaftNodeId("n1")
        val n2 = RaftNodeId("n2")
        val initialConfig = RaftClusterConfig.fixedVoters(listOf(n1))
        val noopTransport = object : RaftTransport {
            override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
        }
        val clock = LogicalClock(0L)

        val p1 = com.example.governance.PlayerId("p1")
        val p2 = com.example.governance.PlayerId("p2")
        val p3 = com.example.governance.PlayerId("p3")
        val settings = com.example.governance.LobbySettings(
            selectedGameId = "esm_famil",
            maxPlayers = 6,
            minPlayersToStart = 2
        )
        val cfgWithLearner = initialConfig.withAddedNonVoter(n2)
        val cfgWithPromoted = cfgWithLearner.withPromotedToVoter(n2)

        val dupJoinActionId = ActionId("dup-join-p2")
        val dupVoteCastActionId = ActionId("dup-cast-p2")

        // Committed log combining dynamic CONFIGURATION (JBC1), governance COMMANDs (JBG1),
        // active vote + cooldown state, AND duplicate ActionIds committed at two different indices (5 & 7, 15 & 16).
        val entries = listOf(
            RaftLogEntry(1L, 1L, RaftLogEntryType.NO_OP, null, VersionedPayloadEnvelope.noOp()),
            RaftLogEntry(
                2L,
                1L,
                RaftLogEntryType.CONFIGURATION,
                ActionId("cfg-add-n2"),
                com.example.raft.model.ClusterConfigCodec.encodeToEnvelope(cfgWithLearner)
            ),
            RaftLogEntry(
                3L,
                1L,
                RaftLogEntryType.CONFIGURATION,
                ActionId("cfg-promote-n2"),
                com.example.raft.model.ClusterConfigCodec.encodeToEnvelope(cfgWithPromoted)
            ),
            RaftLogEntry(
                4L,
                1L,
                RaftLogEntryType.COMMAND,
                ActionId("gov-create"),
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.CreateRoom(
                        roomId = com.example.governance.RoomId("sqlite-dup-room"),
                        mode = com.example.governance.RoomGovernanceMode.PLAYER_HOST,
                        creatorPlayerId = p1,
                        creatorNodeId = n1,
                        creatorDisplayName = "میزبان",
                        settings = settings
                    )
                )
            ),
            RaftLogEntry(
                5L,
                1L,
                RaftLogEntryType.COMMAND,
                dupJoinActionId,
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.JoinRoom(p2, n2, "دوم")
                )
            ),
            RaftLogEntry(
                6L,
                1L,
                RaftLogEntryType.COMMAND,
                ActionId("gov-join-p3"),
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.JoinRoom(p3, RaftNodeId("n3"), "سوم")
                )
            ),
            // Duplicate ActionId committed at a second log index (7 vs 5)
            RaftLogEntry(
                7L,
                1L,
                RaftLogEntryType.COMMAND,
                dupJoinActionId,
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.JoinRoom(p2, n2, "دوم")
                )
            ),
            RaftLogEntry(
                8L,
                1L,
                RaftLogEntryType.COMMAND,
                ActionId("gov-r1"),
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.SetPlayerReady(p1, true)
                )
            ),
            RaftLogEntry(
                9L,
                1L,
                RaftLogEntryType.COMMAND,
                ActionId("gov-r2"),
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.SetPlayerReady(p2, true)
                )
            ),
            RaftLogEntry(
                10L,
                1L,
                RaftLogEntryType.COMMAND,
                ActionId("gov-r3"),
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.SetPlayerReady(p3, true)
                )
            ),
            RaftLogEntry(
                11L,
                1L,
                RaftLogEntryType.COMMAND,
                ActionId("gov-start"),
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.StartMatch(p1)
                )
            ),
            RaftLogEntry(
                12L,
                1L,
                RaftLogEntryType.COMMAND,
                ActionId("gov-v1-prop"),
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.ProposeEarlyTermination(p1, "v1", 10_000L)
                )
            ),
            RaftLogEntry(
                13L,
                1L,
                RaftLogEntryType.COMMAND,
                ActionId("gov-v1-timeout"),
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.ResolveEarlyTerminationTimeout("v1", 30_000L)
                )
            ),
            RaftLogEntry(
                14L,
                1L,
                RaftLogEntryType.COMMAND,
                ActionId("gov-v2-prop"),
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.ProposeEarlyTermination(p1, "v2", 65_000L)
                )
            ),
            RaftLogEntry(
                15L,
                1L,
                RaftLogEntryType.COMMAND,
                dupVoteCastActionId,
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.CastEarlyTerminationVote(p2, "v2", false, 66_000L)
                )
            ),
            // Duplicate ActionId committed at a second log index (16 vs 15)
            RaftLogEntry(
                16L,
                1L,
                RaftLogEntryType.COMMAND,
                dupVoteCastActionId,
                com.example.governance.RoomGovernanceCodec.encodeToEnvelope(
                    com.example.governance.RoomGovernanceCommand.CastEarlyTerminationVote(p2, "v2", false, 66_000L)
                )
            )
        )
        val commitIdx = entries.last().index

        // Session 1: persist log + hard state, recover volatile RoomGovernanceStateMachine (isDurableStateMachine = false)
        val db1 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db1
        val storage1 = RoomRaftStorage(db1)
        storage1.appendEntries(entries)
        storage1.saveHardState(RaftHardState(currentTerm = 1L, votedFor = n1, durableCommitIndex = commitIdx))

        val govSm1 = com.example.governance.RoomGovernanceStateMachine(isDurableStateMachine = false)
        val exec1 = IdempotentActionExecutor(delegate = govSm1, durableStorage = storage1)
        val node1 = RaftNode(
            nodeId = n1,
            clusterConfig = initialConfig,
            storage = storage1,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(601L),
            stateMachine = exec1
        )
        assertEquals(commitIdx, node1.lastApplied)
        assertEquals(cfgWithPromoted, node1.committedClusterConfig)
        assertEquals(2, exec1.duplicateSkippedCount())
        assertEquals(3, govSm1.state.activeParticipants.size)
        assertEquals(4L, govSm1.state.nextJoinOrder)
        assertEquals(p1, govSm1.state.humanHostPlayerId)
        assertEquals(60_000L, govSm1.state.nextEarlyTerminationAllowedAtMs)
        assertEquals("v2", govSm1.state.activeVote?.voteId)
        assertEquals(1, govSm1.state.activeVote?.yesVotesCount)
        assertEquals(1, govSm1.state.activeVote?.noVotesCount)
        assertEquals(1, govSm1.transitionHistory().count { it.actionId == dupJoinActionId })
        assertEquals(1, govSm1.transitionHistory().count { it.actionId == dupVoteCastActionId })

        val preRestartState = govSm1.state
        val preRestartHistory = govSm1.transitionHistory()

        // Full database close + reopen (simulating full process restart)
        db1.close()
        openDb = null

        val db2 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db2
        val storage2 = RoomRaftStorage(db2)
        val govSm2 = com.example.governance.RoomGovernanceStateMachine(isDurableStateMachine = false)
        val exec2 = IdempotentActionExecutor(delegate = govSm2, durableStorage = storage2)
        val node2 = RaftNode(
            nodeId = n1,
            clusterConfig = initialConfig,
            storage = storage2,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(602L),
            stateMachine = exec2
        )

        assertEquals(commitIdx, node2.commitIndex)
        assertEquals(commitIdx, node2.lastApplied)
        assertEquals(cfgWithPromoted, node2.committedClusterConfig)
        assertEquals(2, exec2.duplicateSkippedCount())
        assertEquals(0, exec2.durableDuplicateSkippedCount())
        assertEquals(preRestartState, govSm2.state)
        assertEquals(preRestartHistory, govSm2.transitionHistory())
        assertEquals(1, govSm2.transitionHistory().count { it.actionId == dupJoinActionId })
        assertEquals(1, govSm2.transitionHistory().count { it.actionId == dupVoteCastActionId })
    }

    @Test
    fun roomRaftStorage_recordSnapshotMetadataCanonicalConfig_roundTripsThroughSqliteReopen() {
        val n1 = RaftNodeId("n1")
        val n2 = RaftNodeId("n2")
        val n3 = RaftNodeId("n3")
        val initialConfig = RaftClusterConfig.fixedVoters(listOf(n1))
        val noopTransport = object : RaftTransport {
            override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
        }
        val clock = LogicalClock(0L)

        // Session 1: commit dynamic membership changes (voters={n1}, nonVoters={n2, n3}), then persist snapshot metadata
        val db1 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db1
        val storage1 = RoomRaftStorage(db1)
        val node1 = RaftNode(
            nodeId = n1,
            clusterConfig = initialConfig,
            storage = storage1,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(701L)
        )
        clock.advanceBy(7_000L)
        node1.tick()
        assertTrue(node1.noOpCommittedInCurrentTerm)

        assertTrue(
            node1.proposeMembershipChange(
                com.example.raft.core.MembershipChange.AddNonVoter(n2),
                actionId = ActionId("snap-add-n2")
            ) is com.example.raft.core.MembershipChangeResult.Accepted
        )
        assertTrue(
            node1.proposeMembershipChange(
                com.example.raft.core.MembershipChange.AddNonVoter(n3),
                actionId = ActionId("snap-add-n3")
            ) is com.example.raft.core.MembershipChangeResult.Accepted
        )
        val expectedConfig = RaftClusterConfig.withNonVoters(
            voters = listOf(n1),
            nonVoters = listOf(n2, n3)
        )
        assertEquals(expectedConfig, node1.committedClusterConfig)

        val savedMeta = node1.recordSnapshotMetadata(lastIncludedIndex = node1.commitIndex)
        assertTrue(savedMeta.configurationPlaceholder.startsWith("JBC1:"))
        assertEquals(
            expectedConfig,
            com.example.raft.model.ClusterConfigCodec.decodeCanonicalStringOrNull(savedMeta.configurationPlaceholder)
        )

        db1.close()
        openDb = null

        // Session 2: reopen real SQLite DB -> verify metadata & canonical JBC1 config round-trip cleanly!
        val db2 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db2
        val storage2 = RoomRaftStorage(db2)
        val loadedMeta = storage2.loadSnapshotMetadata()
        assertEquals(savedMeta, loadedMeta)
        assertEquals(
            expectedConfig,
            com.example.raft.model.ClusterConfigCodec.decodeCanonicalStringOrNull(loadedMeta.configurationPlaceholder)
        )

        val recovered = RaftNode(
            nodeId = n1,
            clusterConfig = initialConfig,
            storage = storage2,
            transport = noopTransport,
            clock = clock,
            random = SeededRaftRandom(702L)
        )
        assertEquals(expectedConfig, recovered.committedClusterConfig)
        assertEquals(expectedConfig, recovered.clusterConfig)
        assertEquals(savedMeta, recovered.snapshotMetadata())
    }
}
