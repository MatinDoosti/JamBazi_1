package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.codenames.CodenamesCardColor
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesDealGenerator
import com.example.game.codenames.CodenamesMatchFinishReason
import com.example.game.codenames.CodenamesMode
import com.example.game.codenames.CodenamesPhase
import com.example.game.codenames.CodenamesTeam
import com.example.game.core.HpkeHiddenStateSealerHook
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه ۴ گره واقعی [LiveSessionRuntimeController] روی سوکت‌های TCP `127.0.0.1`:
 * - کانال رمزنگاری‌شده فاز ۵ (X25519 + تأیید SAS ۶ رقمی فارسی + AEAD `JBS1`)
 * - تغییر بازی به «کدنیمز» در لابی بدون قطع اتصال + چیدمان ۴ نفره (۲ سرگروه و ۲ حدس‌زن)
 * - توزیع محرمانه نقشه کلید HPKE فقط برای ۲ سرگروه (بازیکنان عادی کلید دریافت نمی‌کنند)
 * - ارسال سرنخ، پیشنهاد و تأیید کارت، افشای تک‌کارت تأییدشده با SHA-256 توسط پخش‌کننده،
 *   پایان بازی با کشف کارت قاتل، افشای کامل صفحه با SHA-256 و بازگشت امن به لابی.
 */
class CodenamesLoopbackTcpIntegrationTest {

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
    fun fourLiveNodesOverTcp_switchToCodenames_verifySpymasterOnlyHpke_andConvergeOnFullReveal() = runBlocking {
        val node1 = createLiveNode("cn-tcp-1")
        val node2 = createLiveNode("cn-tcp-2")
        val node3 = createLiveNode("cn-tcp-3")
        val node4 = createLiveNode("cn-tcp-4")
        val allNodes = listOf(node1, node2, node3, node4)

        try {
            val roomId = RoomId("room-codenames-tcp-p10")
            val initialLobby = LobbySettings(
                selectedGameId = "esm_famil",
                maxPlayers = 8,
                minPlayersToStart = 2
            )

            // 1. Create room and join 3 peers over real 127.0.0.1 TCP
            node1.createRoom(
                roomId = roomId,
                displayName = "علی",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = initialLobby
            ).getOrThrow()

            awaitCondition(description = "node1 becomes Raft leader in LOBBY") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = requireNotNull(node1.uiState.value.compactJoinCode)

            node2.joinByAddressOrCode(joinCode, "سارا").getOrThrow()
            node3.joinByAddressOrCode(joinCode, "رضا").getOrThrow()
            node4.joinByAddressOrCode(joinCode, "نگین").getOrThrow()

            for (i in allNodes.indices) {
                for (j in (i + 1) until allNodes.size) {
                    confirmPairwiseSas(allNodes[i], allNodes[j])
                }
            }

            awaitCondition(description = "all 4 nodes see 4 active participants and 4 verified HPKE keys") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.activeParticipants.size == 4 &&
                        st.verifiedHpkeKeyCount == 4
                }
            }

            // 2. Switch game in-room to Codenames without disconnecting
            val cnConfig = CodenamesConfig(
                mode = CodenamesMode.CLASSIC_TEAMS,
                turnTimerSeconds = 0,
                enforceBoardWordClueCheck = true
            )
            node1.updateLobbySettings(
                initialLobby.copy(
                    selectedGameId = CodenamesConstants.GAME_ID,
                    customOptions = cnConfig.toRawConfigMap()
                )
            ).getOrThrow()
            awaitCondition(description = "all 4 nodes switch to codenames in lobby") {
                allNodes.all { it.uiState.value.roomState.settings?.selectedGameId == CodenamesConstants.GAME_ID }
            }

            // 3. Ready up all 4 and start Codenames match -> TEAM_SETUP
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 4 ready") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            awaitCondition(description = "all 4 nodes enter TEAM_SETUP") {
                allNodes.all { n ->
                    n.uiState.value.roomState.phase == RoomPhase.IN_MATCH &&
                        n.uiState.value.activeCodenamesState?.phase == CodenamesPhase.TEAM_SETUP
                }
            }

            // 4. Auto-assign roles & lock teams -> dealer automatically seals keycards with HPKE
            node1.autoAssignCodenamesTeams().getOrThrow()
            awaitCondition(description = "all 4 roles assigned") {
                allNodes.all { (it.uiState.value.activeCodenamesState?.roleAssignments?.size ?: 0) == 4 }
            }
            node1.lockCodenamesTeamsAndDeal().getOrThrow()

            awaitCondition(
                description = "all 4 nodes enter SPYMASTER_CLUE",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val cn = n.uiState.value.activeCodenamesState
                        "${n.localPlayerId.value.take(8)}:phase=${cn?.phase},dealer=${cn?.dealerPlayerId?.value?.take(8)},unavail=${cn?.dealerUnavailable}"
                    }
                }
            ) {
                allNodes.all { n ->
                    n.uiState.value.activeCodenamesState?.phase == CodenamesPhase.SPYMASTER_CLUE
                }
            }

            // 5. Confidentiality verification: ONLY 2 Spymaster nodes receive localCodenamesKeycard;
            // BOTH Operatives have localCodenamesKeycard == null and cannot decrypt spymaster ciphertext!
            val spymasterNodes = allNodes.filter { n ->
                val cn = n.uiState.value.activeCodenamesState!!
                cn.roleAssignments[n.localPlayerId]?.isClassicSpymaster == true
            }
            val operativeNodes = allNodes.filter { n ->
                val cn = n.uiState.value.activeCodenamesState!!
                cn.roleAssignments[n.localPlayerId]?.isClassicOperative == true
            }
            assertEquals(2, spymasterNodes.size)
            assertEquals(2, operativeNodes.size)

            awaitCondition(description = "both spymasters open their HPKE keycard") {
                spymasterNodes.all { it.uiState.value.localCodenamesKeycard != null }
            }
            operativeNodes.forEach { op ->
                assertNull("Operative must NEVER hold localCodenamesKeycard", op.uiState.value.localCodenamesKeycard)
                val matchState = op.uiState.value.activeCodenamesState!!
                assertEquals(2, matchState.sealedKeycardsByPlayer.size)
                assertTrue(op.localPlayerId !in matchState.sealedKeycardsByPlayer)
                val crossDecrypt = CodenamesDealGenerator.openLocalKeycard(
                    roomId = roomId,
                    matchState = matchState,
                    localPlayerId = spymasterNodes.first().localPlayerId,
                    localHpkeKeyPair = op.localHpkeKeyPairForTesting(),
                    sealerHook = HpkeHiddenStateSealerHook()
                )
                assertTrue("Operative private key must fail to decrypt Spymaster keycard", crossDecrypt.isFailure)
            }

            // 6. Active team spymaster submits valid clue, active operative suggests & guesses a safe team card
            val baseCn = node1.uiState.value.activeCodenamesState!!
            val startTeam = requireNotNull(baseCn.startingTeam)
            val activeSpymasterNode = spymasterNodes.first { n ->
                n.uiState.value.activeCodenamesState!!.isActiveSpymasterForCurrentTurn(n.localPlayerId)
            }
            val spymasterKeycard = requireNotNull(activeSpymasterNode.uiState.value.localCodenamesKeycard)
            val firstOwnIdx = spymasterKeycard.colors.indexOfFirst { it == startTeam.cardColor() }
            val assassinIdx = spymasterKeycard.colors.indexOf(CodenamesCardColor.ASSASSIN)

            activeSpymasterNode.submitCodenamesClue("ژوپیتر", 2).getOrThrow()
            awaitCondition(description = "all 4 nodes enter OPERATIVE_GUESS") {
                allNodes.all { it.uiState.value.activeCodenamesState?.phase == CodenamesPhase.OPERATIVE_GUESS }
            }

            val activeOperativeNode = operativeNodes.first { n ->
                n.uiState.value.activeCodenamesState!!.isActiveGuesserForCurrentTurn(n.localPlayerId)
            }
            activeOperativeNode.toggleCodenamesCardSuggestion(firstOwnIdx).getOrThrow()
            awaitCondition(description = "suggestion badge synced across cluster") {
                allNodes.all { n ->
                    activeOperativeNode.localPlayerId in n.uiState.value.activeCodenamesState!!.cards[firstOwnIdx].suggestedByPlayerIds
                }
            }

            activeOperativeNode.confirmCodenamesCardGuess(firstOwnIdx).getOrThrow()
            awaitCondition(description = "dealer auto-reveals first guessed card via SHA-256") {
                allNodes.all { n ->
                    val cn = n.uiState.value.activeCodenamesState!!
                    cn.cards[firstOwnIdx].revealedColor == startTeam.cardColor() &&
                        cn.pendingRevealCardIndex == null &&
                        cn.cards.count { it.revealedColor == null } == 24
                }
            }

            // 7. Operative picks Assassin card -> dealer reveals Assassin + automatic verified CommitFullBoardReveal!
            activeOperativeNode.confirmCodenamesCardGuess(assassinIdx).getOrThrow()
            awaitCondition(
                description = "all 4 nodes converge on MATCH_FINISHED with full verified board reveal",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val cn = n.uiState.value.activeCodenamesState
                        "${n.localPlayerId.value.take(8)}:phase=${cn?.phase},full=${cn?.fullBoardRevealed},verified=${cn?.fullRevealCommitmentVerified}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val cn = n.uiState.value.activeCodenamesState!!
                    cn.phase == CodenamesPhase.MATCH_FINISHED &&
                        cn.fullBoardRevealed &&
                        cn.fullRevealCommitmentVerified &&
                        cn.finishReason == CodenamesMatchFinishReason.CLASSIC_ASSASSIN_HIT
                }
            }

            val expectedTeamWinner = if (startTeam == CodenamesTeam.RED) CodenamesTeam.BLUE else CodenamesTeam.RED
            val referenceState = node1.uiState.value.activeCodenamesState!!
            assertEquals(expectedTeamWinner, referenceState.winningTeam)
            assertEquals(25, referenceState.cards.count { it.revealedColor != null })
            for (n in allNodes) {
                val st = n.uiState.value.activeCodenamesState!!
                assertEquals(referenceState.cards, st.cards)
                assertEquals(referenceState.standings, st.standings)
            }

            // 8. Return cleanly to LOBBY without dropping encrypted P2P links
            node1.completeMatchReturnToLobby().getOrThrow()
            awaitCondition(description = "all 4 nodes return cleanly to LOBBY") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.completedMatchCount == 1 &&
                        st.activeGameId == null &&
                        st.localCodenamesKeycard == null
                }
            }
            assertNotNull(node1.uiState.value.compactJoinCode)
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }
}
