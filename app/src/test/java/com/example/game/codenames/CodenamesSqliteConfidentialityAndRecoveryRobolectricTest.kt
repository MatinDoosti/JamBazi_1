package com.example.game.codenames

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
import com.example.security.SecurityRandom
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
 * آزمون‌های حیاتی محرمانگی SQLite و بازیابی پس از کرش برای بازی «کدنیمز»:
 * ۱. تأیید منبع گرافیکی `img_codenames_game_1797433966922.jpg` و ثبت ۴ بازی فعال در کاتالوگ.
 * ۲. تأیید ذخیره/بازیابی کلید HPKE در `AndroidKeyStoreIdentityStore` با بسته‌بندی AEAD.
 * ۳. اجرای مسابقه واقعی روی `RaftLogDatabase`، بازرسی مستقیم بایت‌های خام جدول `raft_log_entries`
 *    و اثبات **نبود نقشه رنگ‌های مخفی (از جمله قاتل) پیش از افشای قانونی**.
 * ۴. شبیه‌سازی کرش (بستن کامل SQLite)، بازگشایی مجدد، بازیابی دقیق `CodenamesMatchState`،
 *    بازگشایی دوباره کلید سرگروه و بسته راز پخش‌کننده، و تکمیل `CommitFullBoardReveal` تأییدشده با SHA-256.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CodenamesSqliteConfidentialityAndRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_codenames_confidentiality_recovery.db"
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
            random = SeededRaftRandom(505L),
            stateMachine = executor
        )
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun androidDrawableValidator_verifiesCodenamesArtworkAndFourCatalogGames() {
        val validator = AndroidDrawableResourceValidator(context)
        val plugin = CodenamesGamePlugin()
        assertEquals(
            PluginVerificationResult.Valid,
            PluginVerifier(drawableResourceValidator = validator).verify(plugin)
        )
        val registry = DefaultGameRegistry.create(drawableResourceValidator = validator)
        assertEquals(22, registry.catalogGames().size)
        assertTrue(registry.catalogGames().any { it.id == CodenamesConstants.GAME_ID })
    }

    @Test
    fun androidKeyStoreIdentityStore_persistsHpkeKeyPairUsedForCodenames() {
        AeadConfig.register()
        val testMasterAead: Aead = KeysetHandle.generateNew(KeyTemplates.get("AES256_GCM"))
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        val prefsName = "test_codenames_hpke_keystore_prefs"
        context.deleteSharedPreferences(prefsName)

        val store1 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = { testMasterAead }
        )
        val kp1 = store1.getOrCreateHpkeKeyPair("cn-hpke")

        val store2 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = { testMasterAead }
        )
        val kp2 = store2.getOrCreateHpkeKeyPair("cn-hpke")
        assertEquals(kp1.exportPublicKey(), kp2.exportPublicKey())

        context.deleteSharedPreferences(prefsName)
    }

    @Test
    fun activeCodenamesMatch_storesNoUnrevealedKeycardInSqlite_andRecoversFullRevealAfterCrash() {
        val nodeId = RaftNodeId("n1")
        val roomId = RoomId("room-cn-sqlite-recovery")
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val clock = LogicalClock(1_000L)
        val config = CodenamesConfig(mode = CodenamesMode.CLASSIC_TEAMS, turnTimerSeconds = 0)

        val keyPairs = mapOf(
            p1 to PrivatePayloadSealer.generateRecipientKeyPair(),
            p2 to PrivatePayloadSealer.generateRecipientKeyPair(),
            p3 to PrivatePayloadSealer.generateRecipientKeyPair(),
            p4 to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()

        // === SESSION 1 ===
        val (db1, sm1, coord1) = openSingleNodeCoordinator(nodeId, clock)
        assertTrue(
            coord1.governance.createRoom(
                actionId = ActionId("cn-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = nodeId,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = CodenamesConstants.GAME_ID,
                    maxPlayers = 8,
                    minPlayersToStart = 2,
                    customOptions = config.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        assertTrue(coord1.governance.joinRoom(ActionId("cn-j2"), p2, RaftNodeId("n2"), "سارا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.joinRoom(ActionId("cn-j3"), p3, RaftNodeId("n3"), "رضا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.joinRoom(ActionId("cn-j4"), p4, RaftNodeId("n4"), "نگین") is ProposalResult.Accepted)
        listOf(p1, p2, p3, p4).forEachIndexed { idx, pid ->
            assertTrue(coord1.governance.setPlayerReady(ActionId("cn-r-$idx"), pid, true) is ProposalResult.Accepted)
        }
        assertTrue(coord1.governance.startMatch(ActionId("cn-start"), p1) is ProposalResult.Accepted)
        assertEquals(RoomPhase.IN_MATCH, sm1.roomState.phase)

        assertTrue(coord1.proposeGameCommand(ActionId("cn-auto"), CodenamesBinaryCodec, CodenamesCommand.AutoAssignTeams(p1, 2_000L)) is ProposalResult.Accepted)
        assertTrue(coord1.proposeGameCommand(ActionId("cn-lock"), CodenamesBinaryCodec, CodenamesCommand.LockTeamsToStartDeal(p1, 2_100L)) is ProposalResult.Accepted)

        val pendingState = sm1.activeGameStateAs(CodenamesMatchState::class.java)!!
        assertEquals(CodenamesPhase.DEALING_PENDING, pendingState.phase)

        val deal = CodenamesDealGenerator.generateAndSealDeal(
            roomId = roomId,
            matchState = pendingState,
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_200L,
            sealerHook = sealer,
            random = DeterministicRandom(808L)
        ).getOrThrow()
        assertTrue(coord1.proposeGameCommand(ActionId("cn-deal-1"), CodenamesBinaryCodec, deal.command) is ProposalResult.Accepted)

        val dealtState = sm1.activeGameStateAs(CodenamesMatchState::class.java)!!
        val startTeam = dealtState.startingTeam!!
        val spymaster = if (startTeam == CodenamesTeam.RED) p1 else p2
        val operative = if (startTeam == CodenamesTeam.RED) p3 else p4
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("cn-clue-1"),
                CodenamesBinaryCodec,
                CodenamesCommand.SubmitClue(spymaster, "کهکشان", 2, 2_500L)
            ) is ProposalResult.Accepted
        )
        val ownCardIdx = deal.secretBundle.revealPayload.classicOrSideAColors.indexOfFirst {
            it == startTeam.cardColor()
        }
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("cn-guess-1"),
                CodenamesBinaryCodec,
                CodenamesCommand.ConfirmCardGuess(operative, ownCardIdx, 2_600L)
            ) is ProposalResult.Accepted
        )
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("cn-reveal-1"),
                CodenamesBinaryCodec,
                CodenamesCommand.RevealGuessedCard(
                    cardIndex = ownCardIdx,
                    revealedColor = startTeam.cardColor(),
                    salt = deal.secretBundle.revealPayload.cardSalts[ownCardIdx],
                    nowLogicalMs = 2_700L
                )
            ) is ProposalResult.Accepted
        )

        val preCrash = sm1.activeGameStateAs(CodenamesMatchState::class.java)!!
        assertEquals(CodenamesPhase.OPERATIVE_GUESS, preCrash.phase)
        assertEquals(startTeam.cardColor(), preCrash.cards[ownCardIdx].revealedColor)

        // === RAW SQLITE CONFIDENTIALITY INSPECTION ===
        // No unrevealed color names (specifically ASSASSIN or GREEN_AGENT, nor unrevealed RED/BLUE in CommitCodenamesDeal)
        // may appear in plaintext in JBCN Raft log entries!
        val jbcnMagic = "JBCN".toByteArray(Charsets.US_ASCII)
        val assassinBytes = "ASSASSIN".toByteArray(Charsets.US_ASCII)
        val redBytes = "\"RED\"".toByteArray(Charsets.US_ASCII)
        var inspectedJbcEntries = 0
        db1.openHelper.readableDatabase.query(
            "SELECT log_index, encoded_envelope FROM raft_log_entries ORDER BY log_index ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val payload = cursor.getBlob(1) ?: continue
                if (containsSubarray(payload, jbcnMagic)) {
                    inspectedJbcEntries++
                    assertFalse(
                        "Raw SQLite JBCN log must NEVER contain ASSASSIN before Assassin or full reveal!",
                        containsSubarray(payload, assassinBytes)
                    )
                    assertFalse(
                        "Raw SQLite JBCN log must NEVER contain JSON keycard color strings!",
                        containsSubarray(payload, redBytes)
                    )
                }
            }
        }
        assertTrue("Expected at least 6 JBCN Raft log entries inspected", inspectedJbcEntries >= 6)

        // === SIMULATE HARD CRASH ===
        db1.close()
        openDb = null

        // === SESSION 2: Reopen DB, recover exact state & dealer secrets, complete Assassin -> CommitFullBoardReveal ===
        val (db2, sm2, coord2) = openSingleNodeCoordinator(nodeId, clock)
        val recovered = sm2.activeGameStateAs(CodenamesMatchState::class.java)
        assertNotNull("Codenames state must recover from real SQLite", recovered)
        assertEquals(preCrash, recovered)

        // Duplicate ActionId must be deduplicated cleanly
        val dup = coord2.proposeGameCommand(ActionId("cn-deal-1"), CodenamesBinaryCodec, deal.command)
        assertTrue(dup is ProposalResult.DuplicateActionId && dup.alreadyApplied)

        // Both Spymasters can re-open their HPKE keycard; Operatives have none
        val kc1 = CodenamesDealGenerator.openLocalKeycard(roomId, recovered!!, p1, keyPairs.getValue(p1), sealer).getOrThrow()
        val kc2 = CodenamesDealGenerator.openLocalKeycard(roomId, recovered, p2, keyPairs.getValue(p2), sealer).getOrThrow()
        assertEquals(kc1.colors, kc2.colors)
        assertTrue(CodenamesDealGenerator.openLocalKeycard(roomId, recovered, p3, keyPairs.getValue(p3), sealer).isFailure)

        // Dealer recovers sealed bundle and plays Assassin + CommitFullBoardReveal
        val recoveredBundle = CodenamesDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = recovered,
            dealerPlayerId = p1,
            dealerHpkeKeyPair = keyPairs.getValue(p1),
            sealerHook = sealer
        ).getOrThrow()
        assertEquals(deal.secretBundle, recoveredBundle)

        val assassinIdx = recoveredBundle.revealPayload.classicOrSideAColors.indexOf(CodenamesCardColor.ASSASSIN)
        assertTrue(
            coord2.proposeGameCommand(
                ActionId("cn-guess-assassin"),
                CodenamesBinaryCodec,
                CodenamesCommand.ConfirmCardGuess(operative, assassinIdx, 3_000L)
            ) is ProposalResult.Accepted
        )
        assertTrue(
            coord2.proposeGameCommand(
                ActionId("cn-reveal-assassin"),
                CodenamesBinaryCodec,
                CodenamesCommand.RevealGuessedCard(
                    cardIndex = assassinIdx,
                    revealedColor = CodenamesCardColor.ASSASSIN,
                    salt = recoveredBundle.revealPayload.cardSalts[assassinIdx],
                    nowLogicalMs = 3_100L
                )
            ) is ProposalResult.Accepted
        )
        assertTrue(
            coord2.proposeGameCommand(
                ActionId("cn-full-reveal"),
                CodenamesBinaryCodec,
                CodenamesCommand.CommitFullBoardReveal(
                    revealPayload = recoveredBundle.revealPayload,
                    fullRevealSalt = recoveredBundle.fullRevealSalt,
                    nowLogicalMs = 3_200L
                )
            ) is ProposalResult.Accepted
        )

        val finished = sm2.activeGameStateAs(CodenamesMatchState::class.java)!!
        assertEquals(CodenamesPhase.MATCH_FINISHED, finished.phase)
        assertTrue(finished.fullBoardRevealed)
        assertTrue(finished.fullRevealCommitmentVerified)
        assertEquals(25, finished.cards.count { it.revealedColor != null })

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
