package com.example.game.spy

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.data.local.raft.RaftLogDatabase
import com.example.data.local.raft.RoomRaftStorage
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.RoomAndGameStateMachine
import com.example.game.core.RoomGameCoordinator
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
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
import com.example.security.PrivatePayloadSealer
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

/**
 * آزمون‌های واقعی SQLite (`RaftLogDatabase`) و بازیابی پس از کرش برای حالت‌های فاز ۹٫۲:
 * - نبود مطلق کلمات مخفی و نقش‌ها به‌صورت متن ساده در `raft_log_entries` پیش از `CommitRoundReveal`
 * - بازیابی کامل `SpyMatchState`، `eliminatedHistory` و `sheriffShotUsed` پس از بستن و بازگشایی DB
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpyVariantsSqliteRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_spy_variants_recovery.db"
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

    private fun openCoordinator(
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
            random = SeededRaftRandom(505L),
            stateMachine = executor
        )
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun mrWhite_zeroPlaintextWordsInSqlite_andSurvivesMidRoundMultiEliminationCrashRecovery() {
        val nodeId = RaftNodeId("node-sqlite-mrw")
        val roomId = RoomId("room-sqlite-mrw")
        val players = (1..5).map { PlayerId("p$it") }
        val clock = LogicalClock(0L)

        val disabledPairs = SpySimilarWordCatalog.BUILT_IN_PAIRS.map { it.id }.toSet()
        val secretPairCandidates = listOf(
            "آبنبات-زعفرانی-محرمانه" to "سوهان-عسلی-محرمانه",
            "گز-اصفهانی-محرمانه" to "قطاب-یزدی-محرمانه",
            "باقلوا-قزوینی-محرمانه" to "نان-برنجی-محرمانه",
            "کلوچه-فومن-محرمانه" to "شیرینی-نخودی-محرمانه"
        )
        val config = SpyConfig(
            variantMode = SpyVariantMode.MR_WHITE,
            spyCount = 1,
            totalRounds = 1,
            roundDurationSeconds = 300,
            enableUndercoverInMrWhite = true,
            disabledBuiltInWordPairIds = disabledPairs,
            customWordPairs = secretPairCandidates
        )
        val keyPairs = players.associateWith { PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }

        val (db1, sm1, coord1) = openCoordinator(nodeId, clock)
        assertTrue(
            coord1.governance.createRoom(
                actionId = ActionId("mrw-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = players[0],
                creatorNodeId = nodeId,
                creatorDisplayName = "بازیکن ۱",
                settings = LobbySettings(
                    selectedGameId = SpyConstants.GAME_ID,
                    maxPlayers = 8,
                    minPlayersToStart = 4,
                    customOptions = config.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        players.drop(1).forEachIndexed { i, pid ->
            assertTrue(
                coord1.governance.joinRoom(ActionId("mrw-j-$i"), pid, RaftNodeId("n-${i + 2}"), "بازیکن ${i + 2}")
                    is ProposalResult.Accepted
            )
        }
        players.forEachIndexed { i, pid ->
            assertTrue(coord1.governance.setPlayerReady(ActionId("mrw-r-$i"), pid, true) is ProposalResult.Accepted)
        }
        assertTrue(coord1.governance.startMatch(ActionId("mrw-start"), players[0]) is ProposalResult.Accepted)

        val initial = sm1.activeGameStateAs(SpyMatchState::class.java)!!
        val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = initial.matchId,
            roundIndex = 1,
            config = initial.config,
            participants = initial.participants,
            usedLocationIds = emptySet(),
            dealerPlayerId = players[0],
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = HpkeHiddenStateSealerHook()
        ).getOrThrow()
        assertTrue(coord1.proposeGameCommand(ActionId("mrw-deal"), SpyBinaryCodec, deal.command) is ProposalResult.Accepted)
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("mrw-grace"),
                SpyBinaryCodec,
                SpyCommand.ExpireRoleRevealGrace(1, sm1.activeGameStateAs(SpyMatchState::class.java)!!.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L)
            ) is ProposalResult.Accepted
        )

        val payload = deal.secretBundle.revealPayload
        val citizenSecretWord = requireNotNull(payload.citizenWordFa)
        val spySecretWord = requireNotNull(payload.spyWordFa)
        val mrWhiteId = requireNotNull(payload.mrWhitePlayerId)
        val undercoverId = payload.spyPlayerIds.first { it != mrWhiteId }
        val accuser = players.first { it != mrWhiteId && it != undercoverId }

        assertTrue(
            coord1.proposeGameCommand(
                ActionId("mrw-acc"),
                SpyBinaryCodec,
                SpyCommand.StartAccusationVote(accuser, mrWhiteId, 1, 60_000L)
            ) is ProposalResult.Accepted
        )
        val seq = sm1.activeGameStateAs(SpyMatchState::class.java)!!.currentRound!!.activeVote!!.voteSeq
        for ((idx, voter) in players.filter { it != accuser && it != mrWhiteId }.withIndex()) {
            if (sm1.activeGameStateAs(SpyMatchState::class.java)!!.currentRound!!.awaitingIndictmentResolution) break
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("mrw-vote-$idx"),
                    SpyBinaryCodec,
                    SpyCommand.CastVote(voter, 1, seq, mrWhiteId, 61_000L + idx)
                ) is ProposalResult.Accepted
            )
        }
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("mrw-open"),
                SpyBinaryCodec,
                SpyCommand.OpenMrWhiteGuess(1, mrWhiteId, 62_000L)
            ) is ProposalResult.Accepted
        )
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("mrw-wrong-guess"),
                SpyBinaryCodec,
                SpyCommand.SubmitMrWhiteWordGuess(mrWhiteId, 1, "کلمه اشتباه", 63_000L)
            ) is ProposalResult.Accepted
        )
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("mrw-elim-step"),
                SpyBinaryCodec,
                SpyCommand.ResolveMultiEliminationStep(1, mrWhiteId, SpySecretRole.MR_WHITE, 64_000L)
            ) is ProposalResult.Accepted
        )

        val preCrash = sm1.activeGameStateAs(SpyMatchState::class.java)!!
        assertEquals(SpyRoundPhase.DISCUSSION, preCrash.phase)
        assertTrue(mrWhiteId in preCrash.currentRound!!.eliminatedPlayerIds)

        // Inspect all JBSP Raft log blobs in SQLite -> ZERO plaintext citizen/spy secret words!
        val citizenUtf8 = citizenSecretWord.toByteArray(Charsets.UTF_8)
        val spyUtf8 = spySecretWord.toByteArray(Charsets.UTF_8)
        var jbspCount = 0
        db1.openHelper.readableDatabase.query(
            "SELECT encoded_envelope FROM raft_log_entries ORDER BY log_index ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val blob = cursor.getBlob(0) ?: continue
                if (containsSubarray(blob, "JBSP".toByteArray(Charsets.US_ASCII))) {
                    jbspCount++
                    assertFalse(containsSubarray(blob, citizenUtf8))
                    assertFalse(containsSubarray(blob, spyUtf8))
                }
            }
        }
        assertTrue(jbspCount >= 5)

        // Crash & Reopen SQLite
        db1.close()
        openDb = null

        val (db2, sm2, coord2) = openCoordinator(nodeId, clock)
        val recovered = sm2.activeGameStateAs(SpyMatchState::class.java)
        assertNotNull(recovered)
        assertEquals(preCrash, recovered)

        // Dealer still opens reveal bundle & finishes round after Undercover elimination
        val recoveredBundle = SpyRoundDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = recovered!!,
            dealerPlayerId = players[0],
            dealerHpkeKeyPair = keyPairs[players[0]]!!
        ).getOrThrow()
        assertEquals(deal.secretBundle, recoveredBundle)

        assertTrue(
            coord2.proposeGameCommand(
                ActionId("mrw-acc-2"),
                SpyBinaryCodec,
                SpyCommand.StartAccusationVote(accuser, undercoverId, 1, 100_000L)
            ) is ProposalResult.Accepted
        )
        val seq2 = sm2.activeGameStateAs(SpyMatchState::class.java)!!.currentRound!!.activeVote!!.voteSeq
        for ((idx, voter) in players.filter { it != mrWhiteId && it != accuser && it != undercoverId }.withIndex()) {
            assertTrue(
                coord2.proposeGameCommand(
                    ActionId("mrw-vote2-$idx"),
                    SpyBinaryCodec,
                    SpyCommand.CastVote(voter, 1, seq2, undercoverId, 101_000L + idx)
                ) is ProposalResult.Accepted
            )
        }
        assertTrue(
            coord2.proposeGameCommand(
                ActionId("mrw-reveal"),
                SpyBinaryCodec,
                SpyCommand.CommitRoundReveal(1, recoveredBundle.revealPayload, recoveredBundle.salt, 102_000L)
            ) is ProposalResult.Accepted
        )
        assertEquals(SpyRoundPhase.ROUND_REVEAL, sm2.activeGameStateAs(SpyMatchState::class.java)!!.phase)
        db2.close()
        openDb = null
    }

    private fun containsSubarray(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || needle.size > haystack.size) return false
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }
}
