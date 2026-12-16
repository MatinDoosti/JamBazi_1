package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoDealGenerator
import com.example.game.uno.UnoMode
import com.example.game.uno.UnoPhase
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
 * آزمون یکپارچه ۳ گره واقعی [LiveSessionRuntimeController] روی سوکت‌های TCP `127.0.0.1` برای بازی «اونو»:
 * - کانال رمزنگاری‌شده فاز ۵ (X25519 + تأیید SAS ۶ رقمی فارسی + AEAD `JBS1`)
 * - تغییر بازی به «اونو» در لابی بدون قطع اتصال
 * - مهروموم خودکار دست ۷ کارتی توسط رهبر فنی با HPKE و انزوای کامل دست هر بازیکن از سایرین
 * - بازی کردن کارت (یا کشیدن کارت با پاسخ خودکار HPKE پخش‌کننده + انتخاب رنگ در صورت Wild)،
 *   اجرای رأی‌گیری یا تکمیل راند، همگرایی کلاستر، و بازگشت امن به لابی با پاک‌سازی دست از RAM.
 */
class UnoLoopbackTcpIntegrationTest {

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
    fun threeLiveNodesOverTcp_switchToUno_verifyHpkeHandIsolation_playAndDraw_andReturnToLobby() = runBlocking {
        val node1 = createLiveNode("uno-tcp-1")
        val node2 = createLiveNode("uno-tcp-2")
        val node3 = createLiveNode("uno-tcp-3")
        val allNodes = listOf(node1, node2, node3)

        try {
            val roomId = RoomId("room-uno-tcp-p11b")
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

            // 2. Switch game to UNO in-room
            val unoConfig = UnoConfig(
                mode = UnoMode.PARTY_STACKING,
                targetWinScore = 0,
                turnTimerSeconds = 0,
                allowStackPlus2 = true,
                allowStackPlus4OnPlus4 = true,
                enforceUnoCallout = true
            )
            node1.updateLobbySettings(
                initialLobby.copy(
                    selectedGameId = UnoConstants.GAME_ID,
                    customOptions = unoConfig.toRawConfigMap()
                )
            ).getOrThrow()
            awaitCondition(description = "all 3 nodes switch to uno in lobby") {
                allNodes.all { it.uiState.value.roomState.settings?.selectedGameId == UnoConstants.GAME_ID }
            }

            // 3. Ready lock & start UNO match -> leader auto-deals HPKE-sealed hands
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 ready") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            awaitCondition(
                description = "all 3 nodes open their own 7-card HPKE hand",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val u = n.uiState.value.activeUnoState
                        "${n.localPlayerId.value.take(6)}:phase=${u?.phase},hand=${n.uiState.value.localUnoHand.size}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val u = n.uiState.value.activeUnoState
                    u != null &&
                        (u.phase == UnoPhase.PLAYING || u.phase == UnoPhase.OPENING_WILD_COLOR) &&
                        n.uiState.value.localUnoHand.size == UnoConstants.INITIAL_HAND_SIZE
                }
            }

            // 4. Verify each player CANNOT decrypt another player's sealed initial hand ciphertext
            val u1State = node1.uiState.value.activeUnoState!!
            val crossDecrypt = UnoDealGenerator.openLocalHand(
                roomId = roomId,
                matchState = u1State,
                localPlayerId = node2.localPlayerId,
                localHpkeKeyPair = node3.localHpkeKeyPairForTesting(),
                sealerHook = HpkeHiddenStateSealerHook()
            )
            assertTrue("Node3 private key must fail to decrypt Node2 hand", crossDecrypt.isFailure)

            // If opening card happened to be WILD, choose RED first
            if (u1State.phase == UnoPhase.OPENING_WILD_COLOR) {
                val starterNode = allNodes.first { it.localPlayerId == u1State.currentTurnPlayerId }
                starterNode.chooseOpeningUnoWildColor(UnoCardColor.RED).getOrThrow()
                awaitCondition(description = "opening color chosen -> PLAYING") {
                    allNodes.all { it.uiState.value.activeUnoState?.phase == UnoPhase.PLAYING }
                }
            }

            // 5. Execute real turn actions across cluster (accept penalty OR play OR draw + pass)
            repeat(2) { step ->
                val refUno = node1.uiState.value.activeUnoState!!
                val turnNode = allNodes.first { it.localPlayerId == refUno.currentTurnPlayerId }
                val prevCounter = refUno.turnCounter

                if (refUno.pendingDrawCount > 0 || refUno.pendingSkipPassActive) {
                    turnNode.acceptUnoPenalty().getOrThrow()
                } else {
                    val playable = turnNode.uiState.value.localUnoHand.firstOrNull {
                        refUno.isPlayableCard(it.card) &&
                            (!it.card.value.isWild || refUno.pendingWildDrawFourChallenge == null) &&
                            it.card.value != UnoCardValue.SEVEN
                    }
                    if (playable != null) {
                        val wildColor = if (playable.card.value.isWild) UnoCardColor.BLUE else null
                        turnNode.playUnoCard(playable.slotRef, wildColor, null).getOrThrow()
                    } else {
                        turnNode.drawUnoCard().getOrThrow()
                        awaitCondition(description = "dealer auto-fulfills HPKE draw step $step") {
                            val st = turnNode.uiState.value.activeUnoState
                            st?.pendingDrawRequest == null && st?.drawnPlayableChoice?.playerId == turnNode.localPlayerId
                        }
                        turnNode.passAfterUnoDraw().getOrThrow()
                    }
                }

                awaitCondition(description = "cluster converges on turnCounter > $prevCounter") {
                    allNodes.all { n ->
                        val st = n.uiState.value.activeUnoState
                        st != null && st.turnCounter > prevCounter && st.pendingDrawRequest == null
                    }
                }
            }

            // 6. Early termination vote -> MATCH_FINISHED -> return cleanly to LOBBY & clear RAM hands
            node1.castEarlyTerminationVote("uno-early-1", approve = true, proposeIfNone = true).getOrThrow()
            awaitCondition(description = "early termination vote opens on node2 and node3") {
                node2.uiState.value.roomState.activeVote != null &&
                    node3.uiState.value.roomState.activeVote != null
            }
            node2.castEarlyTerminationVote("uno-early-1", approve = true, proposeIfNone = false).getOrThrow()
            node3.castEarlyTerminationVote("uno-early-1", approve = true, proposeIfNone = false).getOrThrow()
            awaitCondition(description = "all 3 nodes finish UNO match via early termination") {
                allNodes.all { it.uiState.value.activeUnoState?.phase == UnoPhase.MATCH_FINISHED }
            }

            node1.completeMatchReturnToLobby(null).getOrThrow()
            awaitCondition(description = "all 3 nodes return to LOBBY and wipe localUnoHand from RAM") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.completedMatchCount == 1 &&
                        st.activeGameId == null &&
                        st.localUnoHand.isEmpty()
                }
            }
            assertNotNull(node1.uiState.value.compactJoinCode)
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }
}
