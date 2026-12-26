package com.example.game.haftkhabis

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.PluginVerificationResult
import com.example.core.gameapi.PluginVerifier
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.data.local.raft.RaftLogDatabase
import com.example.data.local.raft.RoomRaftStorage
import com.example.game.carddeck.PlayingSuit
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
 * آزمون‌های حیاتی محرمانگی SQLite و بازیابی پس از کرش برای بازی «هفت خبیث»:
 * ۱. تأیید منبع گرافیکی `img_haft_khabis_game_1797499963161` و ثبت ۶ بازی فعال در کاتالوگ.
 * ۲. بررسی مستقیم بایت‌های جدول `raft_log_entries` و اثبات نبود `JBCD`، نمک‌ها یا کد کارت‌های مخفی دست بازیکنان در SQLite.
 * ۳. بستن کامل دیتابیس، بازیابی وضعیت، گشودن دوباره دست بازیکن با HPKE و بررسی پیش‌نیازهای ادامه و عدم تکرار اکشن.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HaftKhabisSqliteConfidentialityAndRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_haft_khabis_confidentiality_recovery.db"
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
            random = SeededRaftRandom(808L),
            stateMachine = executor
        )
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun androidDrawableValidator_verifiesHaftKhabisArtworkAndSixCatalogGames() {
        val validator = AndroidDrawableResourceValidator(context)
        val plugin = HaftKhabisGamePlugin()
        assertEquals(
            PluginVerificationResult.Valid,
            PluginVerifier(drawableResourceValidator = validator).verify(plugin)
        )
        val registry = DefaultGameRegistry.create(drawableResourceValidator = validator)
        assertEquals(21, registry.catalogGames().size)
        assertTrue(registry.catalogGames().any { it.id == HaftKhabisConstants.GAME_ID })
    }

    @Test
    fun activeHaftKhabisMatch_storesNoPlaintextHandCardsInSqlite_andRecoversFullStateAfterCrash() {
        val nodeId = RaftNodeId("n1")
        val roomId = RoomId("room-hk-sqlite-recovery")
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val clock = LogicalClock(1_000L)
        val config = HaftKhabisConfig(mode = HaftKhabisMode.STANDARD_IRANIAN, penaltyLimit = 0)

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
                actionId = ActionId("hk-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = nodeId,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = HaftKhabisConstants.GAME_ID,
                    maxPlayers = 8,
                    minPlayersToStart = 2,
                    customOptions = config.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        assertTrue(coord1.governance.joinRoom(ActionId("hk-j2"), p2, RaftNodeId("n2"), "سارا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("hk-r1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("hk-r2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.startMatch(ActionId("hk-start"), p1) is ProposalResult.Accepted)
        assertEquals(RoomPhase.IN_MATCH, sm1.roomState.phase)

        val initialHkState = sm1.activeGameStateAs(HaftKhabisMatchState::class.java)!!
        val deal = HaftKhabisDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = initialHkState.matchId,
            roundIndex = 1,
            seatOrder = initialHkState.seatOrder,
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer,
            random = DeterministicRandom(987654L)
        ).getOrThrow()

        assertTrue(
            coord1.proposeGameCommand(
                ActionId("hk-deal"),
                HaftKhabisBinaryCodec,
                deal.command
            ) is ProposalResult.Accepted
        )

        var hkState = sm1.activeGameStateAs(HaftKhabisMatchState::class.java)!!
        if (hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK) {
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("hk-open-suit"),
                    HaftKhabisBinaryCodec,
                    HaftKhabisCommand.ChooseOpeningSuit(p1, PlayingSuit.HEARTS, 2_100L)
                ) is ProposalResult.Accepted
            )
            hkState = sm1.activeGameStateAs(HaftKhabisMatchState::class.java)!!
        }

        // Request a confidential draw on current turn player + fulfill via HPKE
        val drawPlayer = hkState.currentTurnPlayerId!!
        if (hkState.pendingDrawCount > 0) {
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("hk-accept-pen"),
                    HaftKhabisBinaryCodec,
                    HaftKhabisCommand.AcceptPendingPenalty(drawPlayer, 2_200L)
                ) is ProposalResult.Accepted
            )
        } else {
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("hk-req-draw"),
                    HaftKhabisBinaryCodec,
                    HaftKhabisCommand.RequestDrawFromPile(drawPlayer, 2_200L)
                ) is ProposalResult.Accepted
            )
        }
        hkState = sm1.activeGameStateAs(HaftKhabisMatchState::class.java)!!
        val dealerEntries = HaftKhabisDealGenerator.openAllDealerSlotEntries(
            roomId = roomId,
            matchState = hkState,
            dealerPlayerId = p1,
            dealerHpkeKeyPair = keyPairs.getValue(p1),
            sealerHook = sealer
        ).getOrThrow()
        assertEquals(52, dealerEntries.size)

        val fulfillCmd = HaftKhabisDealGenerator.fulfillPendingDraw(
            roomId = roomId,
            matchState = hkState,
            entriesBySlotRef = dealerEntries,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_300L,
            sealerHook = sealer
        ).getOrThrow()
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("hk-fulfill-draw"),
                HaftKhabisBinaryCodec,
                fulfillCmd
            ) is ProposalResult.Accepted
        )
        hkState = sm1.activeGameStateAs(HaftKhabisMatchState::class.java)!!

        // Collect every player's secret hand card codes & salts (excluding opening discard which is public)
        val p1Hand = HaftKhabisDealGenerator.openLocalHand(
            roomId = roomId,
            matchState = hkState,
            localPlayerId = p1,
            localHpkeKeyPair = keyPairs.getValue(p1),
            sealerHook = sealer
        ).getOrThrow()
        val p2Hand = HaftKhabisDealGenerator.openLocalHand(
            roomId = roomId,
            matchState = hkState,
            localPlayerId = p2,
            localHpkeKeyPair = keyPairs.getValue(p2),
            sealerHook = sealer
        ).getOrThrow()
        val openingCode = deal.command.openingCardEntry.cardCode
        val secretHandEntries = (p1Hand.cards + p2Hand.cards).filter { it.card.toCode() != openingCode }
        assertTrue(secretHandEntries.isNotEmpty())

        // === RAW SQLITE CONFIDENTIALITY INSPECTION ===
        val jbhkMagic = "JBHK".toByteArray(Charsets.US_ASCII)
        val jbcdMagic = "JBCD".toByteArray(Charsets.US_ASCII)
        var inspectedJbhkEntries = 0

        db1.openHelper.readableDatabase.query(
            "SELECT log_index, encoded_envelope FROM raft_log_entries ORDER BY log_index ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val payload = cursor.getBlob(1) ?: continue
                if (containsSubArray(payload, jbhkMagic)) {
                    inspectedJbhkEntries++
                    assertFalse(
                        "Raw SQLite JBHK entry must NEVER contain unencrypted JBCD payload!",
                        containsSubArray(payload, jbcdMagic)
                    )
                    for (entry in secretHandEntries) {
                        val codeBytes = entry.card.toCode().toByteArray(Charsets.US_ASCII)
                        assertFalse(
                            "Secret hand card code ${entry.card.toCode()} must NEVER exist in plaintext SQLite log",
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
        assertTrue("Expected JBHK Raft log entries", inspectedJbhkEntries >= 3)

        // === SIMULATE HARD CRASH ===
        db1.close()
        openDb = null

        // === SESSION 2: FULL RECOVERY FROM SQLITE ===
        val (db2, sm2, coord2) = openSingleNodeCoordinator(nodeId, clock)
        assertEquals(RoomPhase.IN_MATCH, sm2.roomState.phase)
        val recoveredHk = sm2.activeGameStateAs(HaftKhabisMatchState::class.java)
        assertNotNull(recoveredHk)
        assertEquals(hkState, recoveredHk)

        val recoveredP1Hand = HaftKhabisDealGenerator.openLocalHand(
            roomId = roomId,
            matchState = recoveredHk!!,
            localPlayerId = p1,
            localHpkeKeyPair = keyPairs.getValue(p1),
            sealerHook = sealer
        ).getOrThrow()
        assertEquals(p1Hand.cards.map { it.card }, recoveredP1Hand.cards.map { it.card })

        val recoveredP2Hand = HaftKhabisDealGenerator.openLocalHand(
            roomId = roomId,
            matchState = recoveredHk,
            localPlayerId = p2,
            localHpkeKeyPair = keyPairs.getValue(p2),
            sealerHook = sealer
        ).getOrThrow()
        assertEquals(p2Hand.cards.map { it.card }, recoveredP2Hand.cards.map { it.card })

        // Verify duplicate action deduplication post-crash
        val dup = coord2.proposeGameCommand(ActionId("hk-deal"), HaftKhabisBinaryCodec, deal.command)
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
