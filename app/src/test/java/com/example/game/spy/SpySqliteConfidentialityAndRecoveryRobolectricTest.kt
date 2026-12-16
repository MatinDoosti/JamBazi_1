package com.example.game.spy

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.PluginVerificationResult
import com.example.core.gameapi.PluginVerifier
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.data.local.raft.RaftLogDatabase
import com.example.data.local.raft.RoomRaftStorage
import com.example.data.security.AndroidKeyStoreIdentityStore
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
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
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
 * آزمون‌های حیاتی محرمانگی SQLite و بازیابی پس از کرش برای بازی «جاسوس»:
 * ۱. تأیید منبع گرافیکی `img_spy_game_1797354172028.jpg` و ثبت ۳ بازی فعال در کاتالوگ.
 * ۲. تأیید ذخیره/بازیابی کلید HPKE در `AndroidKeyStoreIdentityStore` با بسته‌بندی AEAD (Tink).
 * ۳. اجرای یک راند واقعی «جاسوس» تا فاز `DISCUSSION` روی `RaftLogDatabase` v2 واقعی، بازرسی مستقیم
 *    بایت‌های خام جدول `raft_log_entries` و اثبات **نبود کامل نام مکان مخفی فارسی به صورت متن ساده**
 *    پیش از فاز `ROUND_REVEAL`.
 * ۴. بستن کامل دیتابیس (شبیه‌سازی کرش)، بازگشایی مجدد، بازیابی دقیق `SpyMatchState`،
 *    رمزگشایی مجدد کارت خصوصی هر بازیکن و `dealerSealedRevealEnvelope` و رد قطعی `ActionId` تکراری.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpySqliteConfidentialityAndRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_spy_confidentiality_recovery.db"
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
            random = SeededRaftRandom(909L),
            stateMachine = executor
        )
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun androidDrawableValidator_verifiesSpyArtworkAndThreeCatalogGames() {
        val validator = AndroidDrawableResourceValidator(context)
        val plugin = SpyGamePlugin()
        assertEquals(
            PluginVerificationResult.Valid,
            PluginVerifier(drawableResourceValidator = validator).verify(plugin)
        )
        val registry = DefaultGameRegistry.create(drawableResourceValidator = validator)
        assertTrue(registry.catalogGames().size >= 3)
        assertTrue(registry.catalogGames().any { it.id == SpyConstants.GAME_ID })
    }

    @Test
    fun androidKeyStoreIdentityStore_persistsAndReloadsHpkeKeyPairViaMasterAead() {
        AeadConfig.register()
        val testMasterAead: Aead = KeysetHandle.generateNew(KeyTemplates.get("AES256_GCM"))
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        val prefsName = "test_spy_hpke_keystore_prefs"
        context.deleteSharedPreferences(prefsName)

        val store1 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = { testMasterAead }
        )
        val created = store1.getOrCreateHpkeKeyPair("jambazi_hpke_test_v1")
        val exportedPub = created.exportPublicKey()

        // Reload from persisted encrypted SharedPreferences with a fresh store instance
        val store2 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = { testMasterAead }
        )
        val reloaded = store2.getOrCreateHpkeKeyPair("jambazi_hpke_test_v1")
        assertEquals(exportedPub, reloaded.exportPublicKey())

        // Verify ciphertext sealed to exportedPub can be opened by reloaded private keypair
        val secret = "مکان-فوق-محرمانه-تست".toByteArray(Charsets.UTF_8)
        val sealed = PrivatePayloadSealer.sealForRecipient(
            recipientPublicKeysetBytes = exportedPub.keysetBytes,
            plaintext = secret,
            roomId = RoomId("room-keystore-test"),
            purpose = "deal:test:r1",
            recipientPeerId = com.example.security.PeerId("peer-local")
        ).getOrThrow()
        val opened = reloaded.open(
            ciphertext = sealed,
            roomId = RoomId("room-keystore-test"),
            purpose = "deal:test:r1",
            recipientPeerId = com.example.security.PeerId("peer-local")
        ).getOrThrow()
        assertEquals("مکان-فوق-محرمانه-تست", opened.toString(Charsets.UTF_8))

        context.deleteSharedPreferences(prefsName)
    }

    @Test
    fun realSqliteRaftLog_containsZeroPlaintextSecretLocationPriorToReveal_andRecoversCleanly() {
        val nodeId = RaftNodeId("node-solo-spy-sqlite")
        val roomId = RoomId("room-sqlite-spy")
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val clock = LogicalClock(0L)

        // Use distinctive custom Persian locations so we can prove ZERO plaintext leakage in raw SQLite bytes
        val disabledAllBuiltIn = SpyLocationCatalog.BUILT_IN_LOCATIONS.map { it.id }.toSet()
        val secretCandidates = listOf(
            "زیردریایی-محرمانه-خلیج",
            "رصدخانه-البرز-شبانه",
            "قطار-سریع‌السیر-کویر",
            "آزمایشگاه-فضایی-زاگرس"
        )
        val config = SpyConfig(
            spyCount = 1,
            totalRounds = 1,
            roundDurationSeconds = 300,
            showLocationRoles = true,
            disabledBuiltInLocationIds = disabledAllBuiltIn,
            customLocations = secretCandidates
        )

        val keyPairs = mapOf(
            p1 to PrivatePayloadSealer.generateRecipientKeyPair(),
            p2 to PrivatePayloadSealer.generateRecipientKeyPair(),
            p3 to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }

        // === SESSION 1: Create room, start Spy, deal HPKE cards, advance to DISCUSSION ===
        val (db1, sm1, coord1) = openSingleNodeCoordinator(nodeId, clock)
        assertTrue(
            coord1.governance.createRoom(
                actionId = ActionId("spy-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = nodeId,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = SpyConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 3,
                    customOptions = config.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        assertTrue(coord1.governance.joinRoom(ActionId("spy-join-p2"), p2, RaftNodeId("n2"), "سارا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.joinRoom(ActionId("spy-join-p3"), p3, RaftNodeId("n3"), "رضا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("spy-r1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("spy-r2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("spy-r3"), p3, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.startMatch(ActionId("spy-start"), p1) is ProposalResult.Accepted)

        assertEquals(RoomPhase.IN_MATCH, sm1.roomState.phase)
        val initialSpy = sm1.activeGameStateAs(SpyMatchState::class.java)!!
        assertEquals(SpyRoundPhase.DEALING_PENDING, initialSpy.phase)

        val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = initialSpy.matchId,
            roundIndex = 1,
            config = initialSpy.config,
            participants = initialSpy.participants,
            usedLocationIds = initialSpy.usedLocationIds,
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = HpkeHiddenStateSealerHook()
        ).getOrThrow()
        val secretLocationName = deal.secretBundle.revealPayload.locationNameFa

        assertTrue(
            coord1.proposeGameCommand(ActionId("spy-deal-1"), SpyBinaryCodec, deal.command) is ProposalResult.Accepted
        )
        assertTrue(
            coord1.proposeGameCommand(ActionId("spy-ack-1"), SpyBinaryCodec, SpyCommand.AcknowledgeRoleSeen(p1, 1, 3_000L)) is ProposalResult.Accepted
        )
        assertTrue(
            coord1.proposeGameCommand(ActionId("spy-ack-2"), SpyBinaryCodec, SpyCommand.AcknowledgeRoleSeen(p2, 1, 3_100L)) is ProposalResult.Accepted
        )
        assertTrue(
            coord1.proposeGameCommand(ActionId("spy-ack-3"), SpyBinaryCodec, SpyCommand.AcknowledgeRoleSeen(p3, 1, 3_200L)) is ProposalResult.Accepted
        )

        val preCrash = sm1.activeGameStateAs(SpyMatchState::class.java)!!
        assertEquals(SpyRoundPhase.DISCUSSION, preCrash.phase)

        // === RAW SQLITE CONFIDENTIALITY INSPECTION ===
        // Read raw command_payload BLOBs of all JBSP Spy game log entries directly from SQLite.
        // The CreateRoom lobby config legitimately lists the 4 candidate custom locations,
        // so we specifically inspect every JBSP game command payload (CommitSealedRoundDeal, AcknowledgeRoleSeen)
        // AND verify the chosen secret location name NEVER appears in any game command payload prior to ROUND_REVEAL!
        val secretUtf8 = secretLocationName.toByteArray(Charsets.UTF_8)
        val secretIdUtf8 = deal.secretBundle.revealPayload.locationId.toByteArray(Charsets.UTF_8)
        var inspectedSpyGameEntries = 0
        db1.openHelper.readableDatabase.query(
            "SELECT log_index, encoded_envelope FROM raft_log_entries ORDER BY log_index ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val payload = cursor.getBlob(1) ?: continue
                // Game command envelopes contain the 4-byte JBSP magic inside their payload
                if (containsSubarray(payload, "JBSP".toByteArray(Charsets.US_ASCII))) {
                    inspectedSpyGameEntries++
                    assertFalse(
                        "Raw SQLite JBSP entry must NEVER contain plaintext secret location name prior to ROUND_REVEAL!",
                        containsSubarray(payload, secretUtf8)
                    )
                    assertFalse(
                        "Raw SQLite JBSP entry must NEVER contain plaintext secret locationId prior to ROUND_REVEAL!",
                        containsSubarray(payload, secretIdUtf8)
                    )
                }
            }
        }
        assertTrue("Expected at least 4 JBSP Raft log entries inspected", inspectedSpyGameEntries >= 4)

        // === SIMULATE HARD CRASH: close SQLite database ===
        db1.close()
        openDb = null

        // === SESSION 2: Reopen DB, verify exact SpyMatchState recovery & HPKE unsealing ===
        val (db2, sm2, coord2) = openSingleNodeCoordinator(nodeId, clock)
        val recovered = sm2.activeGameStateAs(SpyMatchState::class.java)
        assertNotNull("Spy match must recover from real SQLite", recovered)
        assertEquals(preCrash, recovered)

        // Duplicate ActionId must be deduplicated via durable applied_action_ids
        val dup = coord2.proposeGameCommand(
            ActionId("spy-deal-1"),
            SpyBinaryCodec,
            deal.command
        )
        assertTrue(dup is ProposalResult.DuplicateActionId && dup.alreadyApplied)

        // Every player can still unseal their own role card from recovered state, and dealer recovers reveal bundle
        val recoveredDealerBundle = SpyRoundDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = recovered!!,
            dealerPlayerId = recovered.currentRound!!.dealerPlayerId,
            dealerHpkeKeyPair = keyPairs[p1]!!
        ).getOrThrow()
        assertEquals(deal.secretBundle, recoveredDealerBundle)

        var unsealedSpies = 0
        for ((pid, kp) in keyPairs) {
            val card = SpyRoundDealGenerator.openLocalRoleCard(
                roomId = roomId,
                matchState = recovered,
                localPlayerId = pid,
                localHpkeKeyPair = kp
            ).getOrThrow()
            if (card.isSpy) {
                unsealedSpies++
            } else {
                assertEquals(secretLocationName, card.locationNameFa)
            }
        }
        assertEquals(1, unsealedSpies)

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
