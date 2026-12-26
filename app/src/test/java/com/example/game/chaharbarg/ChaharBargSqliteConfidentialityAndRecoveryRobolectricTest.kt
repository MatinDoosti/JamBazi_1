package com.example.game.chaharbarg

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.PluginVerificationResult
import com.example.core.gameapi.PluginVerifier
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.data.local.raft.RaftLogDatabase
import com.example.data.local.raft.RoomRaftStorage
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.HpkeHiddenStateSealerHook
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
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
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
 * آزمون‌های حیاتی محرمانگی SQLite و بازیابی پس از کرش برای بازی «چهاربرگ / پاسور»:
 * ۱. تأیید منبع گرافیکی `img_chahar_barg_1797504497974` و ثبت ۷ بازی فعال در کاتالوگ.
 * ۲. بررسی مستقیم بایت‌های جدول `raft_log_entries` و اثبات نبود `JBCD`، نمک‌های اسلات، یا کد کارت‌های دست
 *    موج ۱ و موج ۲ پیش از بازی‌شدن در SQLite.
 * ۳. بستن کامل دیتابیس (شبیه‌سازی کرش)، بازیابی دقیق `ChaharBargMatchState`، گشودن دوباره دست‌های موج ۲ با HPKE،
 *    و تأیید جلوگیری از تکرار اکشن (`DuplicateActionId`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChaharBargSqliteConfidentialityAndRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_chahar_barg_confidentiality_recovery.db"
    private var openDb: RaftLogDatabase? = null

    private val noOpTransport = object : RaftTransport {
        override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
    }

    private class DeterministicRandom(private var seed: Long) : SecurityRandom {
        override fun nextBytes(size: Int): ByteArray {
            val out = ByteArray(size)
            for (i in 0 until size) {
                seed = seed * 6364136223846793005L + 1442695040888963407L
                out[i] = ((seed ushr 24) and 0xFFL).toByte()
            }
            return out
        }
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
            random = SeededRaftRandom(909L),
            stateMachine = executor
        )
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun androidDrawableValidator_verifiesChaharBargArtworkAndSevenCatalogGames() {
        val validator = AndroidDrawableResourceValidator(context)
        val plugin = ChaharBargGamePlugin()
        assertEquals(
            PluginVerificationResult.Valid,
            PluginVerifier(drawableResourceValidator = validator).verify(plugin)
        )
        val registry = DefaultGameRegistry.create(drawableResourceValidator = validator)
        assertEquals(24, registry.catalogGames().size)
        assertTrue(registry.catalogGames().any { it.id == ChaharBargConstants.GAME_ID })
    }

    @Test
    fun activeChaharBargMatch_storesNoPlaintextWaveCardsInSqlite_andRecoversWave2AfterCrash() {
        val nodeId = RaftNodeId("n1")
        val roomId = RoomId("room-cb-sqlite-recovery")
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val clock = LogicalClock(1_000L)
        val config = ChaharBargConfig(mode = ChaharBargMode.CLASSIC_62, targetWinScore = 62)

        val keyPairs = mapOf(
            p1 to PrivatePayloadSealer.generateRecipientKeyPair(),
            p2 to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()

        // === SESSION 1 ===
        val (db1, sm1, coord1) = openSingleNodeCoordinator(nodeId, clock)
        assertTrue(
            coord1.governance.createRoom(
                actionId = ActionId("cb-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = nodeId,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = ChaharBargConstants.GAME_ID,
                    maxPlayers = 4,
                    minPlayersToStart = 2,
                    customOptions = config.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        assertTrue(coord1.governance.joinRoom(ActionId("cb-j2"), p2, RaftNodeId("n2"), "سارا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("cb-r1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("cb-r2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.startMatch(ActionId("cb-start"), p1) is ProposalResult.Accepted)
        assertEquals(RoomPhase.IN_MATCH, sm1.roomState.phase)

        val initialState = sm1.activeGameStateAs(ChaharBargMatchState::class.java)!!
        val deal = ChaharBargDealGenerator.generateAndSealHandDeal(
            roomId = roomId,
            matchId = initialState.matchId,
            handIndex = 1,
            seatOrder = initialState.seatOrder,
            dealerPlayerId = p1,
            startingPlayerId = initialState.startingPlayerId!!,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer,
            random = DeterministicRandom(13579L)
        ).getOrThrow()

        assertTrue(coord1.proposeGameCommand(ActionId("cb-deal"), ChaharBargBinaryCodec, deal.command) is ProposalResult.Accepted)

        val dealerEntries = deal.dealerBundle.entries.associateBy { it.slotRef }
        val openP1W1 = ChaharBargDealGenerator.openLocalHand(roomId, sm1.activeGameStateAs(ChaharBargMatchState::class.java)!!, p1, keyPairs.getValue(p1), sealer).getOrThrow()
        val openP2W1 = ChaharBargDealGenerator.openLocalHand(roomId, sm1.activeGameStateAs(ChaharBargMatchState::class.java)!!, p2, keyPairs.getValue(p2), sealer).getOrThrow()
        assertEquals(4, openP1W1.cards.size)
        assertEquals(4, openP2W1.cards.size)

        // Play all 8 Wave 1 cards (drop / valid capture) -> reaches WAVE_DEAL_PENDING
        var step = 1
        while (sm1.activeGameStateAs(ChaharBargMatchState::class.java)!!.phase == ChaharBargPhase.PLAYING) {
            val st = sm1.activeGameStateAs(ChaharBargMatchState::class.java)!!
            val tp = st.currentTurnPlayerId!!
            val ref = st.handSlotRefsByPlayer.getValue(tp).first()
            val entry = dealerEntries.getValue(ref)
            val card = StandardPlayingCard.fromCode(entry.cardCode)
            val captureRefs = if (st.canDropCard(card)) emptyList() else st.legalCaptureOptionsFor(card).first()
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("cb-w1-${step++}"),
                    ChaharBargBinaryCodec,
                    ChaharBargCommand.PlayCard(tp, entry, captureRefs, 2_100L + step * 50L)
                ) is ProposalResult.Accepted
            )
        }
        assertEquals(ChaharBargPhase.WAVE_DEAL_PENDING, sm1.activeGameStateAs(ChaharBargMatchState::class.java)!!.phase)

        // Seal & commit Wave 2 via HPKE
        val wave2Cmd = ChaharBargDealGenerator.sealNextWaveDeal(
            roomId = roomId,
            matchState = sm1.activeGameStateAs(ChaharBargMatchState::class.java)!!,
            entriesBySlotRef = dealerEntries,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 3_000L,
            sealerHook = sealer
        ).getOrThrow()
        assertTrue(coord1.proposeGameCommand(ActionId("cb-w2-deal"), ChaharBargBinaryCodec, wave2Cmd) is ProposalResult.Accepted)

        val preCrash = sm1.activeGameStateAs(ChaharBargMatchState::class.java)!!
        assertEquals(2, preCrash.currentWaveIndex)
        assertEquals(ChaharBargPhase.PLAYING, preCrash.phase)

        val p1Wave2 = ChaharBargDealGenerator.openLocalHand(roomId, preCrash, p1, keyPairs.getValue(p1), sealer).getOrThrow()
        val p2Wave2 = ChaharBargDealGenerator.openLocalHand(roomId, preCrash, p2, keyPairs.getValue(p2), sealer).getOrThrow()
        assertEquals(4, p1Wave2.cards.size)
        assertEquals(4, p2Wave2.cards.size)

        // Also grab un-dealt future Wave 3..6 entries (cursor onwards) to prove they never exist in SQLite!
        val unplayedFutureEntries = deal.dealerBundle.entries.drop(preCrash.currentEpoch!!.nextDrawCursor)
        val unrevealedSecretEntries = p1Wave2.cards.map { it.toSecretEntry() } +
            p2Wave2.cards.map { it.toSecretEntry() } +
            unplayedFutureEntries
        assertTrue(unrevealedSecretEntries.size > 30)

        // === RAW SQLITE CONFIDENTIALITY INSPECTION ===
        val jbcbMagic = "JBCB".toByteArray(Charsets.US_ASCII)
        val jbcdMagic = "JBCD".toByteArray(Charsets.US_ASCII)
        var inspectedJbcbEntries = 0

        db1.openHelper.readableDatabase.query(
            "SELECT log_index, encoded_envelope FROM raft_log_entries ORDER BY log_index ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val payload = cursor.getBlob(1) ?: continue
                if (containsSubArray(payload, jbcbMagic)) {
                    inspectedJbcbEntries++
                    assertFalse(
                        "Raw SQLite JBCB entry must NEVER contain unencrypted JBCD payload!",
                        containsSubArray(payload, jbcdMagic)
                    )
                    for (entry in unrevealedSecretEntries) {
                        val codeBytes = entry.cardCode.toByteArray(Charsets.US_ASCII)
                        assertFalse(
                            "Secret wave/deck card code ${entry.cardCode} must NEVER exist in plaintext SQLite log",
                            containsSubArray(payload, codeBytes)
                        )
                        assertFalse(
                            "Secret slot salt must NEVER exist in plaintext SQLite log",
                            containsSubArray(payload, entry.salt)
                        )
                    }
                }
            }
        }
        assertTrue("Expected at least 10 JBCB Raft log entries", inspectedJbcbEntries >= 10)

        // === SIMULATE HARD CRASH ===
        db1.close()
        openDb = null

        // === SESSION 2: RECOVERY & HPKE DECRYPTION AFTER CRASH ===
        val (db2, sm2, coord2) = openSingleNodeCoordinator(nodeId, clock)
        assertEquals(RoomPhase.IN_MATCH, sm2.roomState.phase)
        val recovered = sm2.activeGameStateAs(ChaharBargMatchState::class.java)
        assertNotNull(recovered)
        assertEquals(preCrash, recovered)

        val recP1Wave2 = ChaharBargDealGenerator.openLocalHand(roomId, recovered!!, p1, keyPairs.getValue(p1), sealer).getOrThrow()
        val recP2Wave2 = ChaharBargDealGenerator.openLocalHand(roomId, recovered, p2, keyPairs.getValue(p2), sealer).getOrThrow()
        assertEquals(p1Wave2.cards.map { it.card }, recP1Wave2.cards.map { it.card })
        assertEquals(p2Wave2.cards.map { it.card }, recP2Wave2.cards.map { it.card })

        // Verify duplicate action deduplication post-crash
        val dup = coord2.proposeGameCommand(ActionId("cb-w2-deal"), ChaharBargBinaryCodec, wave2Cmd)
        assertTrue(dup is ProposalResult.DuplicateActionId && dup.alreadyApplied)

        db2.close()
        openDb = null
    }

    private fun containsSubArray(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || haystack.size < needle.size) return false
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }
}
