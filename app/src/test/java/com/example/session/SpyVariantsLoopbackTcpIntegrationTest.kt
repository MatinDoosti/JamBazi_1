package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpyRoundResolutionReason
import com.example.game.spy.SpyRoundWinnerSide
import com.example.game.spy.SpySecretRole
import com.example.game.spy.SpySimilarWordCatalog
import com.example.game.spy.SpyVariantMode
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.RaftTimingConfig
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های یکپارچه ۴ گره واقعی روی سوکت‌های TCP `127.0.0.1` برای حالت‌های محبوب فاز ۹٫۲:
 * ۱. «جاسوس سیاه» با تیر مستقیم کلانتر و همگرایی کامل نتیجه و امتیازها.
 * ۲. «مستر وایت» با حذف مرحله‌ای، حدس متنی فارسی یکسان‌سازی‌شده (ی/ي + ک/ك) و بازگشت به لابی.
 */
class SpyVariantsLoopbackTcpIntegrationTest {

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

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
        return LiveSessionRuntimeController(
            transport = transport,
            gameRegistry = DefaultGameRegistry.create(),
            localIdentityHandle = identityHandle,
            localHpkeKeyPair = hpkeKeyPair,
            timingConfig = fastTiming,
            tickIntervalMs = 20L
        )
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 15_000L,
        pollMs: Long = 20L,
        description: String,
        predicate: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(pollMs)
        }
        throw AssertionError("Timed out after ${timeoutMs}ms waiting for: $description")
    }

    private suspend fun confirmPairwiseSas(a: LiveSessionRuntimeController, b: LiveSessionRuntimeController) {
        awaitCondition(description = "pending SAS ${a.localPeerId.value}<->${b.localPeerId.value}") {
            a.uiState.value.pendingSasVerifications.any { it.peerId == b.localPeerId } &&
                b.uiState.value.pendingSasVerifications.any { it.peerId == a.localPeerId }
        }
        val sasA = a.uiState.value.pendingSasVerifications.first { it.peerId == b.localPeerId }
        val sasB = b.uiState.value.pendingSasVerifications.first { it.peerId == a.localPeerId }
        assertEquals(sasA.sasCode, sasB.sasCode)
        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    private suspend fun establishFourNodeLobby(
        nodes: List<LiveSessionRuntimeController>,
        roomId: RoomId,
        config: SpyConfig
    ) {
        val n1 = nodes[0]
        n1.createRoom(
            roomId = roomId,
            displayName = "بازیکن ۱",
            mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            settings = LobbySettings(
                selectedGameId = SpyConstants.GAME_ID,
                maxPlayers = 6,
                minPlayersToStart = 4,
                customOptions = config.toRawConfigMap()
            )
        ).getOrThrow()

        awaitCondition(description = "node1 becomes Raft leader") {
            val st = n1.uiState.value
            st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == n1.localNodeId
        }
        val joinCode = requireNotNull(n1.uiState.value.compactJoinCode)
        nodes[1].joinByAddressOrCode(joinCode, "بازیکن ۲").getOrThrow()
        nodes[2].joinByAddressOrCode(joinCode, "بازیکن ۳").getOrThrow()
        nodes[3].joinByAddressOrCode(joinCode, "بازیکن ۴").getOrThrow()

        for (i in nodes.indices) {
            for (j in (i + 1) until nodes.size) {
                confirmPairwiseSas(nodes[i], nodes[j])
            }
        }
        awaitCondition(description = "all 4 nodes see 4 active participants and 4 verified HPKE keys") {
            nodes.all { n ->
                val st = n.uiState.value
                st.roomState.phase == RoomPhase.LOBBY &&
                    st.roomState.activeParticipants.size == 4 &&
                    st.verifiedHpkeKeyCount == 4
            }
        }
        nodes.forEach { it.setReady(true).getOrThrow() }
        awaitCondition(description = "all 4 ready") {
            nodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
        }
        n1.startGame().getOrThrow()
    }

    @Test
    fun fourLiveNodesOverTcp_playBlackSpySheriffShotAndConverge() = runBlocking {
        val nodes = (1..4).map { createLiveNode("bs-tcp-$it") }
        try {
            val config = SpyConfig(
                variantMode = SpyVariantMode.BLACK_SPY,
                spyCount = 1,
                totalRounds = 1,
                roundDurationSeconds = 300,
                enableSheriff = true,
                enableJoker = true,
                enableSpyHint = true
            )
            establishFourNodeLobby(nodes, RoomId("room-black-spy-tcp"), config)

            awaitCondition(description = "all 4 nodes unseal HPKE role cards") {
                nodes.all { it.uiState.value.activeSpyState?.phase == SpyRoundPhase.ROLE_REVEAL && it.uiState.value.localSpyRoleCard != null }
            }

            val sheriffNode = nodes.single { it.uiState.value.localSpyRoleCard!!.secretRole == SpySecretRole.SHERIFF }
            val spyNode = nodes.single { it.uiState.value.localSpyRoleCard!!.secretRole == SpySecretRole.SPY }
            val jokerNode = nodes.single { it.uiState.value.localSpyRoleCard!!.secretRole == SpySecretRole.JOKER }
            assertNotNull(spyNode.uiState.value.localSpyRoleCard!!.hintCategoryFa)
            assertNotNull(jokerNode.uiState.value.localSpyRoleCard!!.locationNameFa)

            nodes.forEach { it.acknowledgeSpyRoleSeen().getOrThrow() }
            awaitCondition(description = "all 4 nodes enter DISCUSSION") {
                nodes.all { it.uiState.value.activeSpyState?.phase == SpyRoundPhase.DISCUSSION }
            }

            // Sheriff shoots the actual Spy directly without a vote
            sheriffNode.sheriffShootSpy(spyNode.localPlayerId).getOrThrow()

            awaitCondition(description = "all 4 nodes converge on ROUND_REVEAL via Sheriff shot") {
                nodes.all { n ->
                    val sp = n.uiState.value.activeSpyState
                    sp?.phase == SpyRoundPhase.ROUND_REVEAL && sp.completedRounds.size == 1
                }
            }
            val expectedOutcome = nodes[0].uiState.value.activeSpyState!!.completedRounds.single()
            assertEquals(SpyRoundWinnerSide.CITIZENS, expectedOutcome.winnerSide)
            assertEquals(SpyRoundResolutionReason.CITIZENS_WIN_SHERIFF_SHOT_ALL_SPIES, expectedOutcome.reason)
            assertTrue(expectedOutcome.commitmentVerified)
            nodes.forEach { n ->
                assertEquals(expectedOutcome, n.uiState.value.activeSpyState!!.completedRounds.single())
            }
        } finally {
            nodes.forEach { it.shutdown() }
        }
    }

    @Test
    fun fourLiveNodesOverTcp_playMrWhiteAndWinViaNormalizedPersianGuess() = runBlocking {
        val nodes = (1..4).map { createLiveNode("mrw-tcp-$it") }
        try {
            val disabledPairs = SpySimilarWordCatalog.BUILT_IN_PAIRS.map { it.id }.toSet()
            val config = SpyConfig(
                variantMode = SpyVariantMode.MR_WHITE,
                spyCount = 1,
                totalRounds = 1,
                roundDurationSeconds = 300,
                enableUndercoverInMrWhite = false,
                disabledBuiltInWordPairIds = disabledPairs,
                customWordPairs = listOf(
                    "چای سبز" to "قهوه ترک",
                    "کتابخانه ملی" to "فروشگاه کتاب",
                    "کیک شکلاتی" to "پای سیب",
                    "پیک نیک کوه" to "کمپ جنگل"
                )
            )
            establishFourNodeLobby(nodes, RoomId("room-mr-white-tcp"), config)

            awaitCondition(description = "all 4 nodes reach ROLE_REVEAL in MR_WHITE") {
                nodes.all { it.uiState.value.activeSpyState?.phase == SpyRoundPhase.ROLE_REVEAL && it.uiState.value.localSpyRoleCard != null }
            }

            val mrWhiteNode = nodes.single { it.uiState.value.localSpyRoleCard!!.secretRole == SpySecretRole.MR_WHITE }
            val citizenNodes = nodes.filter { it.uiState.value.localSpyRoleCard!!.secretRole == SpySecretRole.CITIZEN }
            assertEquals(3, citizenNodes.size)
            val expectedCitizenWord = requireNotNull(citizenNodes[0].uiState.value.localSpyRoleCard!!.locationNameFa)

            nodes.forEach { it.acknowledgeSpyRoleSeen().getOrThrow() }
            awaitCondition(description = "all 4 enter DISCUSSION") {
                nodes.all { it.uiState.value.activeSpyState?.phase == SpyRoundPhase.DISCUSSION }
            }

            // Citizens accuse & convict Mr. White -> dealer automatically opens MR_WHITE guess screen
            citizenNodes[0].startSpyAccusationVote(mrWhiteNode.localPlayerId).getOrThrow()
            awaitCondition(description = "all 4 enter VOTING") {
                nodes.all { it.uiState.value.activeSpyState?.phase == SpyRoundPhase.VOTING }
            }
            citizenNodes[1].castSpyVote(mrWhiteNode.localPlayerId).getOrThrow()
            citizenNodes[2].castSpyVote(mrWhiteNode.localPlayerId).getOrThrow()

            awaitCondition(description = "all 4 enter SPY_GUESS in Mr. White mode") {
                nodes.all { n ->
                    val sp = n.uiState.value.activeSpyState
                    sp?.phase == SpyRoundPhase.SPY_GUESS && sp.currentRound?.pendingMrWhiteGuessMode == true
                }
            }

            // Submit Arabic 'ي' + 'ك' + ZWNJ variant of the actual drawn Citizen word
            val nonCanonicalGuess = expectedCitizenWord
                .replace('ی', 'ي')
                .replace('ک', 'ك')
            mrWhiteNode.submitMrWhiteWordGuess(nonCanonicalGuess).getOrThrow()

            awaitCondition(description = "all 4 converge on ROUND_REVEAL with MR_WHITE win") {
                nodes.all { n ->
                    val sp = n.uiState.value.activeSpyState
                    sp?.phase == SpyRoundPhase.ROUND_REVEAL && sp.completedRounds.size == 1
                }
            }
            val outcome = nodes[0].uiState.value.activeSpyState!!.completedRounds.single()
            assertEquals(SpyRoundWinnerSide.SPIES, outcome.winnerSide)
            assertEquals(SpyRoundResolutionReason.SPIES_WIN_MR_WHITE_GUESSED_WORD, outcome.reason)
            assertEquals(expectedCitizenWord, outcome.revealPayload.citizenWordFa)

            nodes[0].advanceSpyAfterRoundReveal().getOrThrow()
            awaitCondition(description = "MATCH_FINISHED") {
                nodes.all { it.uiState.value.activeSpyState?.phase == SpyRoundPhase.MATCH_FINISHED }
            }
            nodes[0].completeMatchReturnToLobby().getOrThrow()
            awaitCondition(description = "all 4 return cleanly to LOBBY") {
                nodes.all { it.uiState.value.roomState.phase == RoomPhase.LOBBY && it.uiState.value.roomState.completedMatchCount == 1 }
            }
        } finally {
            nodes.forEach { it.shutdown() }
        }
    }
}
