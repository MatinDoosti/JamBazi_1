package com.example.game.pantomime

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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه واقعی LAN برای «پانتومیم» روی ۴ گره زنده [LiveSessionRuntimeController] با سوکت TCP واقعی:
 * - ایجاد اتاق `pantomime` با تنظیمات ۲ تیم و ۲ دور (`۴` نوبت کل)
 * - اتصال و تأیید متقابل SAS بین تمام جفت‌ها (۶ جفت)
 * - گذار کامل فازها: `TEAM_SETUP` -> `PICK_CATEGORY_AND_DIFFICULTY` -> `ACTOR_PREVIEW` -> `ACTING_LIVE` -> `TURN_SUMMARY` -> `MATCH_FINISHED`
 * - همگام‌سازی تایمر `SyncedTimerKeys.PANTOMIME_TURN` در فاز اجرا
 * - ثبت خطا از سمت گره غیر-مجری و بازتولید روی هر ۴ گره
 * - استخراج صحیح رکورد پایانی مسابقه از طریق [CompletedMatchRecordExtractor]
 */
class PantomimeLanSessionTest {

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
        pollMs: Long = 25L,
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
    fun fourLiveNodesOverLoopbackTcp_fullPantomimeMatchTimerFoulAndStatsExtraction() = runBlocking {
        val node1 = createLiveNode("pm-node-1")
        val node2 = createLiveNode("pm-node-2")
        val node3 = createLiveNode("pm-node-3")
        val node4 = createLiveNode("pm-node-4")
        val allNodes = listOf(node1, node2, node3, node4)

        try {
            val rules = PantomimeRulesConfig(
                roundsPerTeam = 2,
                turnDurationSec = 60,
                scaleTimerByDifficulty = true,
                maxFoulsPerTurn = 3,
                applyFoulPenaltyPoint = false,
                allowOneWordSwap = true,
                teamCount = 2
            )
            val lobbySettings = LobbySettings(
                selectedGameId = PantomimeConstants.GAME_ID,
                customOptions = rules.toRawConfigMap()
            )
            val roomId = RoomId("room-pantomime-40c")

            node1.createRoom(
                roomId = roomId,
                displayName = "علی",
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
            node3.joinByAddressOrCode(joinCode, "رضا").getOrThrow()
            node4.joinByAddressOrCode(joinCode, "مریم").getOrThrow()

            // Confirm all 6 pairwise SAS links for the 4-node full mesh
            val pairs = listOf(
                node1 to node2,
                node1 to node3,
                node1 to node4,
                node2 to node3,
                node2 to node4,
                node3 to node4
            )
            for ((a, b) in pairs) {
                confirmPairwiseSas(a, b)
            }

            awaitCondition(description = "all 4 nodes see 4 participants and 3 verified peers") {
                allNodes.all { n ->
                    n.uiState.value.roomState.participants.size == 4 &&
                        n.uiState.value.verifiedPeers.size == 3
                }
            }

            // Ready-Lock -> StartMatch -> TEAM_SETUP
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 4 players marked ready") {
                allNodes.all { n -> n.uiState.value.roomState.participants.values.all { it.isReady } }
            }
            node2.startGame().getOrThrow()

            awaitCondition(description = "all 4 nodes enter Pantomime TEAM_SETUP") {
                allNodes.all { n ->
                    val pm = n.uiState.value.activePantomimeState
                    pm != null && pm.phase == PantomimePhase.TEAM_SETUP && pm.teams.size == 2
                }
            }

            // Start match -> PICK_CATEGORY_AND_DIFFICULTY
            node1.startPantomimeMatch().getOrThrow()
            awaitCondition(description = "all 4 nodes enter PICK_CATEGORY_AND_DIFFICULTY") {
                allNodes.all { n ->
                    n.uiState.value.activePantomimeState?.phase == PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY
                }
            }

            val categories = listOf(
                PantomimeCategory.GENERAL_OBJECTS,
                PantomimeCategory.ANIMALS_NATURE,
                PantomimeCategory.FOOD_DRINK,
                PantomimeCategory.JOBS_SPORTS
            )
            val difficulties = listOf(
                PantomimeDifficulty.EASY,
                PantomimeDifficulty.MEDIUM,
                PantomimeDifficulty.EASY,
                PantomimeDifficulty.HARD
            )

            // Execute all 4 turns (2 teams * 2 roundsPerTeam)
            for (turnIndex in 0 until 4) {
                val expectedTurn = turnIndex + 1
                awaitCondition(description = "turn $expectedTurn ready to pick category") {
                    allNodes.all { n ->
                        val pm = n.uiState.value.activePantomimeState
                        pm != null &&
                            pm.phase == PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY &&
                            pm.turnNumber == expectedTurn
                    }
                }
                val actorState = node1.uiState.value.activePantomimeState!!
                val actorId = actorState.activeActorPlayerId
                assertNotNull("Active actor must be assigned for turn $expectedTurn", actorId)
                val actorNode = allNodes.first { it.localPlayerId == actorId }
                val activeTeamId = actorState.activeTeam?.teamId
                val opposingNode = allNodes.first { n ->
                    actorState.seats[n.localPlayerId]?.teamId != activeTeamId
                }

                // Pick category & difficulty -> ACTOR_PREVIEW
                actorNode.selectPantomimeCategoryAndDifficulty(
                    category = categories[turnIndex],
                    difficulty = difficulties[turnIndex]
                ).getOrThrow()

                awaitCondition(description = "turn $expectedTurn reaches ACTOR_PREVIEW with redacted word") {
                    allNodes.all { n ->
                        val pm = n.uiState.value.activePantomimeState
                        pm != null &&
                            pm.phase == PantomimePhase.ACTOR_PREVIEW &&
                            if (n.localPlayerId == actorId) pm.currentWord != null else pm.currentWord == null
                    }
                }

                // On turn 1, also exercise swapPantomimeWord()
                if (turnIndex == 0) {
                    val wordBeforeSwap = actorNode.uiState.value.activePantomimeState!!.currentWord!!.id
                    actorNode.swapPantomimeWord().getOrThrow()
                    awaitCondition(description = "turn 1 word swap replicates") {
                        allNodes.all { n ->
                            n.uiState.value.activePantomimeState?.usedSwapThisTurn == true
                        }
                    }
                    val wordAfterSwap = actorNode.uiState.value.activePantomimeState!!.currentWord!!.id
                    assertNotEquals("Swapped word must differ from initial word", wordBeforeSwap, wordAfterSwap)
                }

                // Start acting timer -> ACTING_LIVE
                actorNode.startPantomimeActingTimer().getOrThrow()
                awaitCondition(description = "turn $expectedTurn enters ACTING_LIVE with synced timer") {
                    allNodes.all { n ->
                        val st = n.uiState.value
                        val pm = st.activePantomimeState
                        val remainingMs = st.syncedTimerRemainingMsByKey[SyncedTimerKeys.PANTOMIME_TURN]
                        pm != null &&
                            pm.phase == PantomimePhase.ACTING_LIVE &&
                            remainingMs != null &&
                            remainingMs > 0L
                    }
                }

                // On turn 1, record a foul from an opposing-team node and verify replication
                if (turnIndex == 0) {
                    opposingNode.recordPantomimeFoul("خطای تست").getOrThrow()
                    awaitCondition(description = "turn 1 foul replicates across all 4 nodes") {
                        allNodes.all { n ->
                            n.uiState.value.activePantomimeState?.foulsThisTurn == 1
                        }
                    }
                }

                // Complete turn: skip on turn 2, mark guessed from opposing node on turns 1, 3, 4
                if (turnIndex == 1) {
                    actorNode.skipPantomimeTurn().getOrThrow()
                } else {
                    opposingNode.markPantomimeWordGuessed().getOrThrow()
                }

                awaitCondition(description = "turn $expectedTurn reaches TURN_SUMMARY") {
                    allNodes.all { n ->
                        val pm = n.uiState.value.activePantomimeState
                        pm != null &&
                            pm.phase == PantomimePhase.TURN_SUMMARY &&
                            pm.lastTurnRecord?.turnNumber == expectedTurn
                    }
                }

                // Advance to next turn (or MATCH_FINISHED after turn 4)
                actorNode.advancePantomimeNextTurn().getOrThrow()
            }

            // Verify all 4 nodes converge on MATCH_FINISHED with identical standings
            awaitCondition(description = "all 4 nodes converge on MATCH_FINISHED") {
                allNodes.all { n ->
                    n.uiState.value.activePantomimeState?.phase == PantomimePhase.MATCH_FINISHED
                }
            }
            val refState = node1.uiState.value.activePantomimeState!!
            assertTrue("teamStandings must not be empty", refState.teamStandings.isNotEmpty())
            assertTrue("winningTeamIds must not be empty", refState.winningTeamIds.isNotEmpty())
            assertEquals(4, refState.playerStandings.size)
            allNodes.forEach { n ->
                val pm = n.uiState.value.activePantomimeState!!
                assertEquals(refState.teamStandings, pm.teamStandings)
                assertEquals(refState.winningTeamIds, pm.winningTeamIds)
                assertEquals(refState.playerStandings, pm.playerStandings)
            }

            // Verify stats extraction on completed LAN snapshot
            val registry = DefaultGameRegistry.create()
            val partyRecord = CompletedMatchRecordExtractor.extractIfFinished(node1.uiState.value, registry)
            assertNotNull("PartyMatchRecord must be extracted on MATCH_FINISHED", partyRecord)
            assertEquals(PantomimeConstants.GAME_ID, partyRecord!!.gameId)
            assertEquals(4, partyRecord.players.size)

            val playerRecord = CompletedMatchRecordExtractor.extractPlayerMatchRecord(node1.uiState.value)
            assertNotNull("PlayerMatchRecord must be extracted on MATCH_FINISHED", playerRecord)
            assertEquals(PantomimeConstants.GAME_ID, playerRecord!!.gameId)
            assertEquals(4, playerRecord.playerCount)
        } finally {
            allNodes.forEach { runCatching { it.shutdown() } }
        }
    }
}
