package com.example.session

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.data.local.raft.RaftLogDatabase
import com.example.data.local.raft.RoomRaftStorage
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.RoomAndGameStateMachine
import com.example.game.core.RoomGameCoordinator
import com.example.game.uno.UnoBinaryCodec
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoCommand
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoDealGenerator
import com.example.game.uno.UnoFlipSide
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoMode
import com.example.game.uno.UnoPhase
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.IdempotentActionExecutor
import com.example.raft.core.LogicalClock
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftClock
import com.example.raft.core.RaftNode
import com.example.raft.core.RaftTimingConfig
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.ActionId
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.transport.RaftTransport
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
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
 * آزمون یکپارچه فاز ۱۱ج روی سوکت واقعی TCP (`127.0.0.1`) و پایگاه‌داده واقعی SQLite (`RaftLogDatabase`):
 * ۱. نشست ۳ گره‌ای TCP در حالت «اونو فلیپ» (`FLIP`) با کلیدهای HPKE، کارت‌های دوطرفه و بازگشت امن به لابی.
 * ۲. نشست ۳ گره‌ای TCP در حالت «اونو آل وایلد» (`ALL_WILD`) با بازی مستقیم بدون انتخاب رنگ یا تعویض/هدفمند.
 * ۳. اجرای واقعی «اونو بی‌رحم» (`NO_MERCY`) روی SQLite، اثبات نبود افشای متنی کارت‌ها در `raft_log_entries`
 *    و بازیابی کامل وضعیت پس از کرش.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnoVariantsSqliteAndTcpIntegrationTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_uno_variants_sqlite_tcp.db"
    private var openDb: RaftLogDatabase? = null

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private val noOpRaftTransport = object : RaftTransport {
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

    private fun createLiveNode(alias: String): LiveSessionRuntimeController {
        val keyStore = InMemoryIdentityStore()
        val identityHandle = keyStore.getOrCreateIdentity(alias, IdentityKeyAlgorithm.ED25519)
        val hpkeKeyPair = keyStore.getOrCreateHpkeKeyPair("hpke-$alias")
        val transport = TcpLocalPeerTransport(
            TcpTransportConfig(
                bindHost = "127.0.0.1",
                preferredPort = 0,
                advertisedHostOverride = "127.0.0.1",
                connectTimeoutMs = 3_000,
                readTimeoutMs = 10_000
            )
        )
        val realClock = object : RaftClock {
            private val t0 = System.nanoTime()
            override fun nowMs(): Long = (System.nanoTime() - t0) / 1_000_000L
        }
        return LiveSessionRuntimeController(
            transport = transport,
            gameRegistry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context)),
            localIdentityHandle = identityHandle,
            localHpkeKeyPair = hpkeKeyPair,
            clock = realClock,
            timingConfig = fastTiming,
            tickIntervalMs = 20L
        )
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 25_000L,
        pollMs: Long = 20L,
        description: String,
        diagnostics: (() -> String)? = null,
        predicate: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(pollMs)
        }
        val extra = diagnostics?.invoke()?.let { " | state=$it" } ?: ""
        throw AssertionError("Timed out after ${timeoutMs}ms waiting for: $description$extra")
    }

    private suspend fun confirmPairwiseSas(
        a: LiveSessionRuntimeController,
        b: LiveSessionRuntimeController
    ) {
        awaitCondition(description = "pending SAS on ${a.localPeerId.value}") {
            a.uiState.value.pendingSasVerifications.any { it.peerId == b.localPeerId }
        }
        awaitCondition(description = "pending SAS on ${b.localPeerId.value}") {
            b.uiState.value.pendingSasVerifications.any { it.peerId == a.localPeerId }
        }
        val sasA = a.uiState.value.pendingSasVerifications.first { it.peerId == b.localPeerId }
        val sasB = b.uiState.value.pendingSasVerifications.first { it.peerId == a.localPeerId }
        assertEquals(sasA.sasCode, sasB.sasCode)
        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    @Test
    fun threeLiveNodesOverTcp_playFlipAndAllWildMatches_andConvergeCleanly() = runBlocking {
        val node1 = createLiveNode("uno-v-tcp-1")
        val node2 = createLiveNode("uno-v-tcp-2")
        val node3 = createLiveNode("uno-v-tcp-3")
        val allNodes = listOf(node1, node2, node3)

        try {
            val roomId = RoomId("room-uno-variants-tcp")
            val flipConfig = UnoConfig(mode = UnoMode.FLIP, targetWinScore = 0, turnTimerSeconds = 0)
            val flipLobby = LobbySettings(
                selectedGameId = UnoConstants.GAME_ID,
                maxPlayers = 8,
                minPlayersToStart = 2,
                customOptions = flipConfig.toRawConfigMap()
            )
            node1.createRoom(roomId, "علی", RoomGovernanceMode.HOSTLESS_READY_LOCK, flipLobby).getOrThrow()
            awaitCondition(description = "node1 becomes leader") {
                node1.uiState.value.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = requireNotNull(node1.uiState.value.compactJoinCode)
            node2.joinByAddressOrCode(joinCode, "سارا").getOrThrow()
            node3.joinByAddressOrCode(joinCode, "رضا").getOrThrow()

            for (i in allNodes.indices) {
                for (j in (i + 1) until allNodes.size) {
                    confirmPairwiseSas(allNodes[i], allNodes[j])
                }
            }
            awaitCondition(description = "all 3 joined with HPKE keys") {
                allNodes.all {
                    it.uiState.value.roomState.activeParticipants.size == 3 &&
                        it.uiState.value.verifiedHpkeKeyCount == 3
                }
            }

            // 1. Run FLIP match over TCP
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 ready for FLIP") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            awaitCondition(
                description = "all 3 nodes decrypt 7 FLIP cards with oppositeSideCard",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val u = n.uiState.value.activeUnoState
                        "${n.localPlayerId.value.take(6)}:room=${n.uiState.value.roomState.phase},uno=${u?.config?.mode}:${u?.phase},hand=${n.uiState.value.localUnoHand.size},err=${n.uiState.value.lastErrorFa}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val u = n.uiState.value.activeUnoState
                    u != null &&
                        u.config.mode == UnoMode.FLIP &&
                        u.activeFlipSide == UnoFlipSide.LIGHT &&
                        (u.phase == UnoPhase.PLAYING || u.phase == UnoPhase.OPENING_WILD_COLOR) &&
                        n.uiState.value.localUnoHand.size == 7 &&
                        n.uiState.value.localUnoHand.all { it.oppositeSideCard != null }
                }
            }

            val stFlip = node1.uiState.value.activeUnoState!!
            if (stFlip.phase == UnoPhase.OPENING_WILD_COLOR) {
                val starter = allNodes.first { it.localPlayerId == stFlip.currentTurnPlayerId }
                starter.chooseOpeningUnoWildColor(UnoCardColor.RED).getOrThrow()
                awaitCondition(description = "FLIP opening color set") {
                    allNodes.all { it.uiState.value.activeUnoState?.phase == UnoPhase.PLAYING }
                }
            }

            // Play or draw one turn cleanly in FLIP
            val refFlip = node1.uiState.value.activeUnoState!!
            val turnNodeFlip = allNodes.first { it.localPlayerId == refFlip.currentTurnPlayerId }
            val prevCounterFlip = refFlip.turnCounter
            if (refFlip.pendingDrawCount > 0 || refFlip.pendingSkipPassActive) {
                turnNodeFlip.acceptUnoPenalty().getOrThrow()
            } else {
                val playableFlip = turnNodeFlip.uiState.value.localUnoHand.firstOrNull { refFlip.isPlayableCard(it.card) }
                if (playableFlip != null) {
                    val chosen = if (playableFlip.card.value.requiresWildColorSelection(UnoMode.FLIP)) UnoCardColor.BLUE else null
                    turnNodeFlip.playUnoCard(playableFlip.slotRef, chosen, null).getOrThrow()
                } else {
                    turnNodeFlip.drawUnoCard().getOrThrow()
                    awaitCondition(description = "FLIP draw fulfilled") {
                        val st = turnNodeFlip.uiState.value.activeUnoState
                        st != null && st.pendingDrawRequest == null &&
                            (st.drawnPlayableChoice?.playerId == turnNodeFlip.localPlayerId || st.turnCounter > prevCounterFlip)
                    }
                    if (turnNodeFlip.uiState.value.activeUnoState?.drawnPlayableChoice?.playerId == turnNodeFlip.localPlayerId) {
                        turnNodeFlip.passAfterUnoDraw().getOrThrow()
                    }
                }
            }
            awaitCondition(description = "cluster advances turn in FLIP") {
                allNodes.all { n ->
                    val st = n.uiState.value.activeUnoState
                    st != null && st.turnCounter > prevCounterFlip && st.pendingDrawRequest == null
                }
            }

            // Finish FLIP via early vote & return to lobby, then switch to ALL_WILD
            node1.castEarlyTerminationVote("flip-end-1", true, true).getOrThrow()
            awaitCondition(description = "vote visible") {
                node2.uiState.value.roomState.activeVote != null && node3.uiState.value.roomState.activeVote != null
            }
            node2.castEarlyTerminationVote("flip-end-1", true, false).getOrThrow()
            node3.castEarlyTerminationVote("flip-end-1", true, false).getOrThrow()
            awaitCondition(description = "FLIP match finished") {
                allNodes.all { it.uiState.value.activeUnoState?.phase == UnoPhase.MATCH_FINISHED }
            }
            node1.completeMatchReturnToLobby(null).getOrThrow()
            awaitCondition(description = "returned to lobby & wiped RAM hand") {
                allNodes.all { it.uiState.value.roomState.phase == RoomPhase.LOBBY && it.uiState.value.localUnoHand.isEmpty() }
            }

            // 2. Switch to ALL_WILD in the same room and verify direct Wild card play without color picker
            val allWildConfig = UnoConfig(mode = UnoMode.ALL_WILD, targetWinScore = 0)
            node1.updateLobbySettings(
                flipLobby.copy(customOptions = allWildConfig.toRawConfigMap())
            ).getOrThrow()
            awaitCondition(description = "lobby switched to ALL_WILD") {
                allNodes.all { it.uiState.value.roomState.settings?.customOptions?.get(UnoConstants.KEY_MODE) == UnoMode.ALL_WILD.wireCode }
            }
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 ready for ALL_WILD") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()
            awaitCondition(
                description = "ALL_WILD started with 7-card hands",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val u = n.uiState.value.activeUnoState
                        "${n.localPlayerId.value.take(6)}:room=${n.uiState.value.roomState.phase},uno=${u?.config?.mode}:${u?.phase},hand=${n.uiState.value.localUnoHand.size},err=${n.uiState.value.lastErrorFa}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val u = n.uiState.value.activeUnoState
                    u != null && u.config.mode == UnoMode.ALL_WILD &&
                        u.phase == UnoPhase.PLAYING &&
                        n.uiState.value.localUnoHand.size == 7
                }
            }
            val refAw = node1.uiState.value.activeUnoState!!
            val turnAw = allNodes.first { it.localPlayerId == refAw.currentTurnPlayerId }
            val awCard = turnAw.uiState.value.localUnoHand.first()
            val awTarget = if (awCard.card.value.requiresTargetPlayer(refAw.config)) {
                allNodes.first { it.localPlayerId != turnAw.localPlayerId }.localPlayerId
            } else null
            val prevAwCounter = refAw.turnCounter
            turnAw.playUnoCard(awCard.slotRef, chosenWildColor = null, swapTargetPlayerId = awTarget).getOrThrow()
            awaitCondition(description = "ALL_WILD card played cleanly across TCP cluster") {
                allNodes.all { (it.uiState.value.activeUnoState?.turnCounter ?: 0) > prevAwCounter }
            }
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }

    @Test
    fun noMercySqliteConfidentiality_storesZeroPlaintextCardCodes_andRecoversAfterCrash() {
        val nodeId = RaftNodeId("n1")
        val roomId = RoomId("room-nomercy-sqlite")
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val clock = LogicalClock(1_000L)
        val config = UnoConfig(mode = UnoMode.NO_MERCY, mercyHandLimit = 25, targetWinScore = 0)

        val keyPairs = mapOf(
            p1 to PrivatePayloadSealer.generateRecipientKeyPair(),
            p2 to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()

        val db1 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db1
        val storage1 = RoomRaftStorage(db1)
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))
        val sm1 = RoomAndGameStateMachine(gameRegistry = registry, isDurableStateMachine = false)
        val exec1 = IdempotentActionExecutor(sm1, storage1)
        val raft1 = RaftNode(
            nodeId = nodeId,
            clusterConfig = RaftClusterConfig.fixedVoters(listOf(nodeId)),
            storage = storage1,
            transport = noOpRaftTransport,
            clock = clock,
            random = SeededRaftRandom(55L),
            stateMachine = exec1
        )
        clock.advanceBy(7_000L)
        raft1.tick()
        val coord1 = RoomGameCoordinator(raft1, sm1)

        assertTrue(
            coord1.governance.createRoom(
                ActionId("nm-c"),
                roomId,
                RoomGovernanceMode.HOSTLESS_READY_LOCK,
                p1,
                nodeId,
                "علی",
                LobbySettings(UnoConstants.GAME_ID, 8, 2, customOptions = config.toRawConfigMap())
            ) is ProposalResult.Accepted
        )
        assertTrue(coord1.governance.joinRoom(ActionId("nm-j2"), p2, RaftNodeId("n2"), "سارا") is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("nm-r1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.setPlayerReady(ActionId("nm-r2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coord1.governance.startMatch(ActionId("nm-start"), p1) is ProposalResult.Accepted)

        val initialState = sm1.activeGameStateAs(UnoMatchState::class.java)!!
        val deal = UnoDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = initialState.matchId,
            roundIndex = 1,
            seatOrder = initialState.seatOrder,
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer,
            random = DeterministicRandom(808L),
            mode = UnoMode.NO_MERCY
        ).getOrThrow()
        assertEquals(144, deal.command.slotCommitments.size)
        assertTrue(coord1.proposeGameCommand(ActionId("nm-deal"), UnoBinaryCodec, deal.command) is ProposalResult.Accepted)

        val activeState = sm1.activeGameStateAs(UnoMatchState::class.java)!!
        val p2Hand = UnoDealGenerator.openLocalHand(roomId, activeState, p2, keyPairs.getValue(p2), sealer).getOrThrow()
        assertEquals(7, p2Hand.cards.size)

        val preCrash = sm1.activeGameStateAs(UnoMatchState::class.java)!!
        val openingCode = deal.command.openingCardEntry.cardCode
        val secretSample = p2Hand.cards.first { it.rawSlotCode != openingCode }.rawSlotCode
        val jbcdMagic = "JBCD".toByteArray(Charsets.US_ASCII)
        var jbunCount = 0
        var leakedSampleCount = 0

        db1.openHelper.readableDatabase.query("SELECT encoded_envelope FROM raft_log_entries").use { c ->
            while (c.moveToNext()) {
                val blob = c.getBlob(0) ?: continue
                if (containsSubarray(blob, "JBUN".toByteArray(Charsets.US_ASCII))) {
                    jbunCount++
                    assertFalse(containsSubarray(blob, jbcdMagic))
                    if (containsSubarray(blob, secretSample.toByteArray(Charsets.US_ASCII))) {
                        leakedSampleCount++
                    }
                }
            }
        }
        assertTrue(jbunCount >= 1)
        assertEquals(0, leakedSampleCount)

        // Crash & reopen SQLite
        db1.close()
        openDb = null

        val db2 = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db2
        val storage2 = RoomRaftStorage(db2)
        val sm2 = RoomAndGameStateMachine(gameRegistry = registry, isDurableStateMachine = false)
        val exec2 = IdempotentActionExecutor(sm2, storage2)
        val raft2 = RaftNode(
            nodeId = nodeId,
            clusterConfig = RaftClusterConfig.fixedVoters(listOf(nodeId)),
            storage = storage2,
            transport = noOpRaftTransport,
            clock = clock,
            random = SeededRaftRandom(55L),
            stateMachine = exec2
        )
        clock.advanceBy(7_000L)
        raft2.tick()

        val recovered = sm2.activeGameStateAs(UnoMatchState::class.java)
        assertNotNull(recovered)
        assertEquals(preCrash, recovered)
        assertEquals(UnoMode.NO_MERCY, recovered!!.config.mode)
        assertEquals(25, recovered.config.mercyHandLimit)
        val recoveredDealerEntries = UnoDealGenerator.openAllDealerSlotEntries(
            roomId, recovered, p1, keyPairs.getValue(p1), sealer
        ).getOrThrow()
        assertEquals(144, recoveredDealerEntries.size)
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
