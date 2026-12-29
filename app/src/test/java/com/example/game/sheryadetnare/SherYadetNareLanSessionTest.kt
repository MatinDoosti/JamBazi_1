package com.example.game.sheryadetnare

import com.example.core.gameapi.DefaultGameRegistry
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.RaftTimingConfig
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.session.CompletedMatchRecordExtractor
import com.example.session.LiveSessionRuntimeController
import com.example.session.SyncedTimerKeys
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه واقعی LAN برای «شعر یادت نره» روی گره‌های زنده [LiveSessionRuntimeController]
 * با سوکت TCP واقعی (loopback):
 * - ایجاد اتاق `sher_yadet_nare` در حالت `MISSING_WORD_CHOICE` (۲ دور برای هر بازیکن)
 * - اتصال و تأیید متقابل SAS بین هر دو گره
 * - بررسی حضور تایمر همگام `SyncedTimerKeys.SHER_YADET_NARE_TURN` در فاز `AWAITING_ANSWER`
 * - اجرای `useSherYadetNareHint()`، `submitSherYadetNareChoice(...)` و `advanceSherYadetNareNextTurn()`
 * - همگرایی کامل وضعیت پایانی (`MATCH_FINISHED`) روی تمام گره‌ها
 * - استخراج صحیح رکوردهای `PartyMatchRecord` و `PlayerMatchRecord`
 * - بازگشت تمیز به لابی (`RoomPhase.LOBBY`) روی هر دو گره
 */
class SherYadetNareLanSessionTest {

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private fun createLiveNode(alias: String): LiveSessionRuntimeController {
        val keyStore = InMemoryIdentityStore()
        val identityHandle = keyStore.getOrCreateIdentity(alias, IdentityKeyAlgorithm.ED25519)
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
            timingConfig = fastTiming,
            tickIntervalMs = 20L
        )
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 10_000L,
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
        val sasOnA = a.uiState.value.pendingSasVerifications.first { it.peerId == b.localPeerId }
        val sasOnB = b.uiState.value.pendingSasVerifications.first { it.peerId == a.localPeerId }
        assertEquals(sasOnA.sasCode, sasOnB.sasCode)
        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    @Test
    fun twoLiveNodesOverLoopbackTcp_fullChoiceMatchSyncedTimerHintConvergesAndExtractsStats() = runBlocking {
        val node1 = createLiveNode("syn-node-1")
        val node2 = createLiveNode("syn-node-2")
        val allNodes = listOf(node1, node2)

        try {
            val rules = SherYadetNareRulesConfig(
                mode = SherYadetNareMode.MISSING_WORD_CHOICE,
                roundsPerPlayer = 2,
                turnDurationSec = 30,
                hintsPerPlayer = 2
            )
            val lobbySettings = LobbySettings(
                selectedGameId = SherYadetNareConstants.GAME_ID,
                customOptions = rules.toRawConfigMap()
            )
            val roomId = RoomId("room-sher-yadet-nare-43c")

            node1.createRoom(
                roomId = roomId,
                displayName = "آرش",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = lobbySettings
            ).getOrThrow()

            awaitCondition(description = "node1 initializes LOBBY as leader") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = node1.uiState.value.compactJoinCode
            assertNotNull("Compact join code must be generated", joinCode)

            node2.joinByAddressOrCode(joinCode!!, "سارا").getOrThrow()
            confirmPairwiseSas(node1, node2)

            awaitCondition(description = "both nodes see 2 participants and 1 verified peer") {
                allNodes.all { n ->
                    n.uiState.value.roomState.participants.size == 2 &&
                        n.uiState.value.verifiedPeers.size == 1
                }
            }

            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "both players marked ready") {
                allNodes.all { n -> n.uiState.value.roomState.participants.values.all { it.isReady } }
            }
            node2.startGame().getOrThrow()

            awaitCondition(description = "both nodes enter Sher Yadet Nare AWAITING_ANSWER with synced timer") {
                allNodes.all { n ->
                    val syn = n.uiState.value.activeSherYadetNareState
                    val timerMs = n.uiState.value.syncedTimerRemainingMsByKey[SyncedTimerKeys.SHER_YADET_NARE_TURN]
                    syn != null &&
                        syn.phase == SherYadetNarePhase.AWAITING_ANSWER &&
                        syn.config.mode == SherYadetNareMode.MISSING_WORD_CHOICE &&
                        syn.config.roundsPerPlayer == 2 &&
                        syn.turnOrder.size == 2 &&
                        timerMs != null && timerMs > 0L
                }
            }

            // Turn 1: use hint first, verify hint replication across both nodes, then answer correctly
            val turn1State = node1.uiState.value.activeSherYadetNareState!!
            val turn1Actor = allNodes.first { it.localPlayerId == turn1State.activePlayerId }
            turn1Actor.useSherYadetNareHint().getOrThrow()

            awaitCondition(description = "hint replicates across both nodes") {
                allNodes.all { n ->
                    val syn = n.uiState.value.activeSherYadetNareState
                    syn != null &&
                        syn.usedHintThisTurn &&
                        syn.eliminatedOptionIndices.size == 2
                }
            }

            val prompt1 = node1.uiState.value.activeSherYadetNareState!!.currentPrompt!!
            assertEquals(-1, prompt1.correctOptionIndex)
            assertEquals("", prompt1.couplet.missingPhraseFa)
            val realAnswer1 = PersianPoetryBank.allCouplets.first {
                it.id == prompt1.couplet.id
            }.missingPhraseFa
            val realIndex1 = prompt1.optionsFa.indexOf(realAnswer1)
            turn1Actor.submitSherYadetNareChoice(realIndex1).getOrThrow()

            awaitCondition(description = "turn 1 transitions to TURN_REVEAL on both nodes") {
                allNodes.all { n ->
                    n.uiState.value.activeSherYadetNareState?.phase == SherYadetNarePhase.TURN_REVEAL
                }
            }
            assertEquals(
                SherYadetNareOutcome.CORRECT_WITH_HINT,
                node1.uiState.value.activeSherYadetNareState!!.lastTurnRecord?.outcome
            )

            // Advance and complete remaining turns (total 2 players * 2 rounds = 4 turns)
            var guard = 0
            while (guard < 20) {
                guard++
                val cur = node1.uiState.value.activeSherYadetNareState!!
                if (cur.phase == SherYadetNarePhase.MATCH_FINISHED) break

                when (cur.phase) {
                    SherYadetNarePhase.TURN_REVEAL -> {
                        val prevTurn = cur.turnNumber
                        val actorNode = allNodes.first { it.localPlayerId == cur.activePlayerId }
                        actorNode.advanceSherYadetNareNextTurn().getOrThrow()
                        awaitCondition(description = "advance after turn $prevTurn replicates") {
                            allNodes.all { n ->
                                val syn = n.uiState.value.activeSherYadetNareState
                                syn != null && (
                                    syn.phase == SherYadetNarePhase.MATCH_FINISHED ||
                                        (syn.phase == SherYadetNarePhase.AWAITING_ANSWER && syn.turnNumber > prevTurn)
                                    )
                            }
                        }
                    }
                    SherYadetNarePhase.AWAITING_ANSWER -> {
                        val prompt = cur.currentPrompt!!
                        assertEquals(-1, prompt.correctOptionIndex)
                        assertEquals("", prompt.couplet.missingPhraseFa)
                        val realAnswer = PersianPoetryBank.allCouplets.first {
                            it.id == prompt.couplet.id
                        }.missingPhraseFa
                        val realCorrectIdx = prompt.optionsFa.indexOf(realAnswer)
                        val actorNode = allNodes.first { it.localPlayerId == cur.activePlayerId }
                        val timerMs = actorNode.uiState.value.syncedTimerRemainingMsByKey[SyncedTimerKeys.SHER_YADET_NARE_TURN]
                        assertNotNull("Synced turn timer must be present during AWAITING_ANSWER", timerMs)
                        val pickIndex = if (cur.turnNumber % 2 == 0) {
                            realCorrectIdx
                        } else {
                            (0..3).first { it != realCorrectIdx }
                        }
                        actorNode.submitSherYadetNareChoice(pickIndex).getOrThrow()
                        awaitCondition(description = "answer for turn ${cur.turnNumber} replicates") {
                            allNodes.all { n ->
                                n.uiState.value.activeSherYadetNareState?.phase == SherYadetNarePhase.TURN_REVEAL
                            }
                        }
                    }
                    SherYadetNarePhase.MATCH_FINISHED -> break
                }
            }

            awaitCondition(description = "both nodes converge on MATCH_FINISHED") {
                allNodes.all { n ->
                    n.uiState.value.activeSherYadetNareState?.phase == SherYadetNarePhase.MATCH_FINISHED
                }
            }

            val ref = node1.uiState.value.activeSherYadetNareState!!
            val other = node2.uiState.value.activeSherYadetNareState!!
            assertEquals(4, ref.turnHistory.size)
            assertEquals(ref.winningPlayerIds, other.winningPlayerIds)
            assertEquals(ref.standings, other.standings)
            assertEquals(ref.players, other.players)
            assertEquals(ref.turnNumber, other.turnNumber)
            assertEquals(ref.rngStep, other.rngStep)
            assertEquals(ref.turnHistory.size, other.turnHistory.size)

            // Verify stats extraction on completed LAN snapshot
            val registry = DefaultGameRegistry.create()
            val partyRecord = CompletedMatchRecordExtractor.extractIfFinished(node1.uiState.value, registry)
            assertNotNull("PartyMatchRecord must be extracted on MATCH_FINISHED", partyRecord)
            assertEquals(SherYadetNareConstants.GAME_ID, partyRecord!!.gameId)
            assertEquals(2, partyRecord.players.size)

            val playerRecord = CompletedMatchRecordExtractor.extractPlayerMatchRecord(node1.uiState.value)
            assertNotNull("PlayerMatchRecord must be extracted on MATCH_FINISHED", playerRecord)
            assertEquals(SherYadetNareConstants.GAME_ID, playerRecord!!.gameId)
            assertEquals(2, playerRecord.playerCount)

            // Verify clean return-to-lobby transition across both nodes
            node1.completeMatchReturnToLobby(SherYadetNareConstants.GAME_ID).getOrThrow()
            awaitCondition(description = "both nodes return to LOBBY after match") {
                allNodes.all { n -> n.uiState.value.roomState.phase == RoomPhase.LOBBY }
            }
        } finally {
            allNodes.forEach { runCatching { it.shutdown() } }
        }
    }
}
