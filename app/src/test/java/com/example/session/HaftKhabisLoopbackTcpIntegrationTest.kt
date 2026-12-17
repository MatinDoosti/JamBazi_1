package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisDealGenerator
import com.example.game.haftkhabis.HaftKhabisMode
import com.example.game.haftkhabis.HaftKhabisPhase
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
 * آزمون یکپارچه ۳ گره واقعی [LiveSessionRuntimeController] روی سوکت‌های TCP `127.0.0.1` برای بازی «هفت خبیث»:
 * - کانال رمزنگاری‌شده فاز ۵ (X25519 + تأیید SAS ۶ رقمی فارسی + AEAD `JBS1`)
 * - تغییر بازی به «هفت خبیث» در لابی بدون قطع اتصال
 * - مهروموم خودکار دست ۷ کارتی توسط رهبر فنی با HPKE و انزوای کامل دست هر بازیکن از سایرین
 * - بازی کردن کارت (از جمله انتخاب خال سرباز یا هدف کارت ۲) یا کشیدن با پاسخ خودکار HPKE،
 *   رأی‌گیری پایان زودهنگام، همگرایی کلاستر، و بازگشت امن به لابی با پاک‌سازی دست از RAM.
 */
class HaftKhabisLoopbackTcpIntegrationTest {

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
        awaitCondition(description = "pending SAS on ${a.localPeerId.value} for ${b.localPeerId.value}") {
            a.uiState.value.pendingSasVerifications.any { it.peerId == b.localPeerId }
        }
        awaitCondition(description = "pending SAS on ${b.localPeerId.value} for ${a.localPeerId.value}") {
            b.uiState.value.pendingSasVerifications.any { it.peerId == a.localPeerId }
        }
        val sasA = a.uiState.value.pendingSasVerifications.first { it.peerId == b.localPeerId }
        val sasB = b.uiState.value.pendingSasVerifications.first { it.peerId == a.localPeerId }
        assertEquals(sasA.sasCode, sasB.sasCode)
        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    @Test
    fun threeLiveNodesOverTcp_switchToHaftKhabis_verifyHpkeIsolation_playAndDraw_andReturnToLobby() = runBlocking {
        val node1 = createLiveNode("hk-tcp-1")
        val node2 = createLiveNode("hk-tcp-2")
        val node3 = createLiveNode("hk-tcp-3")
        val allNodes = listOf(node1, node2, node3)

        try {
            val roomId = RoomId("room-hk-tcp-p12")
            val initialLobby = LobbySettings(
                selectedGameId = "esm_famil",
                maxPlayers = 8,
                minPlayersToStart = 2
            )

            // 1. Create room & join 2 peers over real 127.0.0.1 TCP
            node1.createRoom(
                roomId = roomId,
                displayName = "علی",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = initialLobby
            ).getOrThrow()

            awaitCondition(description = "node1 becomes Raft leader") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = requireNotNull(node1.uiState.value.compactJoinCode)

            node2.joinByAddressOrCode(joinCode, "سارا").getOrThrow()
            node3.joinByAddressOrCode(joinCode, "رضا").getOrThrow()

            for (i in allNodes.indices) {
                for (j in (i + 1) until allNodes.size) {
                    confirmPairwiseSas(allNodes[i], allNodes[j])
                }
            }

            awaitCondition(description = "all 3 nodes see 3 active participants and 3 HPKE keys") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.activeParticipants.size == 3 &&
                        st.verifiedHpkeKeyCount == 3
                }
            }

            // 2. Switch game to Haft Khabis in-room
            val hkConfig = HaftKhabisConfig(
                mode = HaftKhabisMode.STANDARD_IRANIAN,
                penaltyLimit = 0,
                turnTimerSeconds = 0,
                enableStackingSevens = true,
                enableEightExtraTurn = true,
                enableTwoTargetPenalty = true,
                enforceSingleCardCallout = true
            )
            node1.updateLobbySettings(
                initialLobby.copy(
                    selectedGameId = HaftKhabisConstants.GAME_ID,
                    customOptions = hkConfig.toRawConfigMap()
                )
            ).getOrThrow()
            awaitCondition(description = "all 3 nodes switch to haft_khabis in lobby") {
                allNodes.all { it.uiState.value.roomState.settings?.selectedGameId == HaftKhabisConstants.GAME_ID }
            }

            // 3. Ready lock & start match -> leader auto-deals 7-card HPKE hands
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 ready") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            awaitCondition(
                description = "all 3 nodes open their own 7-card HPKE hand",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val h = n.uiState.value.activeHaftKhabisState
                        "${n.localPlayerId.value.take(6)}:phase=${h?.phase},hand=${n.uiState.value.localHaftKhabisHand.size}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val h = n.uiState.value.activeHaftKhabisState
                    h != null &&
                        (h.phase == HaftKhabisPhase.PLAYING || h.phase == HaftKhabisPhase.OPENING_SUIT_PICK) &&
                        n.uiState.value.localHaftKhabisHand.size == HaftKhabisConstants.INITIAL_HAND_SIZE
                }
            }

            // 4. Verify each player CANNOT decrypt another player's sealed initial hand ciphertext
            val h1State = node1.uiState.value.activeHaftKhabisState!!
            val crossDecrypt = HaftKhabisDealGenerator.openLocalHand(
                roomId = roomId,
                matchState = h1State,
                localPlayerId = node2.localPlayerId,
                localHpkeKeyPair = node3.localHpkeKeyPairForTesting(),
                sealerHook = HpkeHiddenStateSealerHook()
            )
            assertTrue("Node3 private key must fail to decrypt Node2 hand", crossDecrypt.isFailure)

            // Handle opening Jack if dealt
            if (h1State.phase == HaftKhabisPhase.OPENING_SUIT_PICK) {
                val starterNode = allNodes.first { it.localPlayerId == h1State.currentTurnPlayerId }
                starterNode.chooseOpeningHaftKhabisSuit(PlayingSuit.HEARTS).getOrThrow()
                awaitCondition(description = "opening suit chosen -> PLAYING") {
                    allNodes.all { it.uiState.value.activeHaftKhabisState?.phase == HaftKhabisPhase.PLAYING }
                }
            }

            // 5. Execute real turn actions across cluster (accept penalty OR play OR draw + pass)
            repeat(2) { step ->
                val refState = node1.uiState.value.activeHaftKhabisState!!
                val turnNode = allNodes.first { it.localPlayerId == refState.currentTurnPlayerId }
                val prevCounter = refState.turnCounter

                if (refState.pendingDrawCount > 0) {
                    turnNode.acceptHaftKhabisPenalty().getOrThrow()
                } else {
                    val playable = turnNode.uiState.value.localHaftKhabisHand.firstOrNull {
                        refState.isCardPlayable(it.card)
                    }
                    if (playable != null) {
                        val suit = if (playable.card.rank == PlayingRank.JACK) PlayingSuit.SPADES else null
                        val target = if (playable.card.rank == PlayingRank.TWO && refState.config.enableTwoTargetPenalty) {
                            allNodes.first { it.localPlayerId != turnNode.localPlayerId }.localPlayerId
                        } else null
                        turnNode.playHaftKhabisCard(playable.slotRef, suit, target).getOrThrow()
                    } else {
                        turnNode.drawHaftKhabisCard().getOrThrow()
                        awaitCondition(description = "dealer auto-fulfills HPKE draw step $step") {
                            val st = turnNode.uiState.value.activeHaftKhabisState
                            st?.pendingDrawRequest == null &&
                                st?.drawnPlayableChoice?.playerId == turnNode.localPlayerId
                        }
                        turnNode.passAfterHaftKhabisDraw().getOrThrow()
                    }
                }

                awaitCondition(description = "cluster converges on turnCounter > $prevCounter") {
                    allNodes.all { n ->
                        val st = n.uiState.value.activeHaftKhabisState
                        st != null && st.turnCounter > prevCounter && st.pendingDrawRequest == null
                    }
                }
            }

            // 6. Early termination vote -> MATCH_FINISHED -> return cleanly to LOBBY & clear RAM hands
            node1.castEarlyTerminationVote("hk-early-1", approve = true, proposeIfNone = true).getOrThrow()
            awaitCondition(description = "early termination vote opens on node2 and node3") {
                node2.uiState.value.roomState.activeVote != null &&
                    node3.uiState.value.roomState.activeVote != null
            }
            node2.castEarlyTerminationVote("hk-early-1", approve = true, proposeIfNone = false).getOrThrow()
            node3.castEarlyTerminationVote("hk-early-1", approve = true, proposeIfNone = false).getOrThrow()

            awaitCondition(description = "all 3 nodes converge on Haft Khabis MATCH_FINISHED") {
                allNodes.all { it.uiState.value.activeHaftKhabisState?.phase == HaftKhabisPhase.MATCH_FINISHED }
            }
            assertNotNull(node1.uiState.value.activeHaftKhabisState?.standings)

            node1.completeMatchReturnToLobby(null).getOrThrow()
            awaitCondition(description = "all 3 nodes return to LOBBY with cleared Haft Khabis RAM hands") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.completedMatchCount == 1 &&
                        st.activeGameId == null &&
                        st.localHaftKhabisHand.isEmpty()
                }
            }
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }
}
