package com.example.game.esmfamil

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.core.RoomAndGameStateMachine
import com.example.game.core.RoomGameCoordinator
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.LeadershipTransferResult
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftTimingConfig
import com.example.raft.model.ActionId
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftNodeId
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.RaftSafetyInvariantChecker
import com.example.security.IdentityKeyAlgorithm
import com.example.security.SecureFaultyTransportBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedRaftEsmFamilIntegrationTest {

    private fun waitForLeader(cluster: DeterministicRaftCluster, maxDurationMs: Long = 10_000L): RaftNodeId {
        val ok = cluster.runUntil(maxDurationMs = maxDurationMs, stepMs = 25L) {
            cluster.findLeader() != null
        }
        assertTrue("Encrypted cluster must elect a leader within ${maxDurationMs}ms", ok)
        return requireNotNull(cluster.findLeader()).nodeId
    }

    private fun waitUntilAllLiveConverged(
        cluster: DeterministicRaftCluster,
        targetNodes: Collection<RaftNodeId>,
        minLogIndex: Long = 1L,
        maxDurationMs: Long = 18_000L
    ) {
        val ok = cluster.runUntil(maxDurationMs = maxDurationMs, stepMs = 25L) {
            val leader = cluster.findLeader() ?: return@runUntil false
            val targetIdx = maxOf(minLogIndex, cluster.storage(leader.nodeId).lastLogIndexAndTerm().first)
            targetIdx > 0L && leader.commitIndex >= targetIdx && targetNodes.all { id ->
                val n = cluster.nodeOrNull(id) ?: return@all false
                n.lastApplied >= targetIdx && n.commitIndex >= targetIdx
            }
        }
        assertTrue("Live nodes did not converge to leader lastLogIndex within ${maxDurationMs}ms", ok)
    }

    @Test
    fun fourNodeEncryptedCluster_playsFullTwoRoundEsmFamilWithTransferCrashRestartAndPacketFaults() {
        val n1 = RaftNodeId("node-1")
        val n2 = RaftNodeId("node-2")
        val n3 = RaftNodeId("node-3")
        val n4 = RaftNodeId("node-4")
        val allNodes = listOf(n1, n2, n3, n4)
        val roomId = RoomId("room-encrypted-esmfamil-4p")

        val stateMachines = linkedMapOf<RaftNodeId, RoomAndGameStateMachine>()
        val cluster = DeterministicRaftCluster(
            clusterConfig = RaftClusterConfig.withNonVoters(allNodes, emptyList()),
            timingConfig = RaftTimingConfig(heartbeatIntervalMs = 55L, minElectionTimeoutMs = 220L, maxElectionTimeoutMs = 420L),
            seed = 6601L,
            stateMachineDelegateFactory = { id ->
                RoomAndGameStateMachine(
                    gameRegistry = DefaultGameRegistry.create(),
                    isDurableStateMachine = false
                ).also { stateMachines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        // Realistic faulty local network: packet loss, reordering, and duplication (triggers AEAD anti-replay!)
        cluster.transport.apply {
            baseDelayMs = 10L
            maxJitterMs = 20L
            dropRate = 0.05
            duplicateRate = 0.10
            reorderRate = 0.15
            reorderExtraDelayMaxMs = 50L
        }

        val bridge = SecureFaultyTransportBridge(
            roomId = roomId,
            cluster = cluster,
            identityAlgorithm = IdentityKeyAlgorithm.ED25519
        )
        bridge.establishFullMesh(allNodes.toSet())

        fun leaderCoord(): RoomGameCoordinator {
            val lid = cluster.findLeader()?.nodeId ?: waitForLeader(cluster)
            return RoomGameCoordinator(cluster.node(lid), requireNotNull(stateMachines[lid]))
        }

        fun proposeGovAndConverge(live: List<RaftNodeId>, block: (RoomGameCoordinator) -> ProposalResult) {
            assertTrue(block(leaderCoord()) is ProposalResult.Accepted)
            waitUntilAllLiveConverged(cluster, live)
        }

        fun proposeGameAndConverge(live: List<RaftNodeId>, actionId: String, cmd: EsmFamilCommand) {
            assertTrue(
                leaderCoord().proposeGameCommand(ActionId(actionId), EsmFamilBinaryCodec, cmd) is ProposalResult.Accepted
            )
            waitUntilAllLiveConverged(cluster, live)
        }

        val p1 = PlayerId("player-1")
        val p2 = PlayerId("player-2")
        val p3 = PlayerId("player-3")
        val p4 = PlayerId("player-4")

        val gameConfig = EsmFamilConfig(
            categories = listOf("اسم", "شهر", "میوه"),
            totalRounds = 2,
            stopThreshold = 2,
            roundTimeLimitMs = 120_000L,
            lockFlushGraceMs = 5_000L
        )

        // 1. Elect encrypted leader, create Mode A (HOSTLESS_READY_LOCK) room, join all 4, Ready-Lock start
        waitForLeader(cluster)
        proposeGovAndConverge(allNodes) { c ->
            c.governance.createRoom(
                actionId = ActionId("create-room"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = n1,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    maxPlayers = 8,
                    minPlayersToStart = 2,
                    customOptions = gameConfig.toRawConfigMap()
                )
            )
        }
        proposeGovAndConverge(allNodes) { it.governance.joinRoom(ActionId("join-p2"), p2, n2, "سارا") }
        proposeGovAndConverge(allNodes) { it.governance.joinRoom(ActionId("join-p3"), p3, n3, "رضا") }
        proposeGovAndConverge(allNodes) { it.governance.joinRoom(ActionId("join-p4"), p4, n4, "مریم") }

        proposeGovAndConverge(allNodes) { it.governance.setPlayerReady(ActionId("ready-p1"), p1, true) }
        proposeGovAndConverge(allNodes) { it.governance.setPlayerReady(ActionId("ready-p2"), p2, true) }
        proposeGovAndConverge(allNodes) { it.governance.setPlayerReady(ActionId("ready-p3"), p3, true) }
        proposeGovAndConverge(allNodes) { it.governance.setPlayerReady(ActionId("ready-p4"), p4, true) }
        proposeGovAndConverge(allNodes) { it.governance.startMatch(ActionId("start-match"), p1) }

        // === ROUND 1 ===
        proposeGameAndConverge(allNodes, "r1-start", EsmFamilCommand.StartRound(1, 10_000L))
        val r1Letter = stateMachines[n1]!!.activeGameStateAs(EsmFamilMatchState::class.java)!!.currentRound!!.letter
        // All 4 nodes deterministically picked the exact same Persian letter!
        for (id in allNodes) {
            assertEquals(r1Letter, stateMachines[id]!!.activeGameStateAs(EsmFamilMatchState::class.java)!!.currentRound!!.letter)
        }

        // p1 stops (1 of 2) -> still WRITING
        proposeGameAndConverge(
            allNodes,
            "r1-stop-p1",
            EsmFamilCommand.PressStop(p1, 1, mapOf("اسم" to "${r1Letter}رش", "شهر" to "${r1Letter}باد", "میوه" to "${r1Letter}نار"), 20_000L)
        )
        assertEquals(EsmFamilRoundPhase.WRITING, stateMachines[n1]!!.activeGameStateAs(EsmFamilMatchState::class.java)!!.phase)

        // Mid-game Raft Leadership Transfer (§3.10) while WRITING!
        val leaderBeforeTransfer = waitForLeader(cluster)
        val transferTarget = allNodes.first { it != leaderBeforeTransfer }
        assertTrue(cluster.transferLeadershipFromLeader(transferTarget) is LeadershipTransferResult.Started)
        val transferredOk = cluster.runUntil(maxDurationMs = 8_000L, stepMs = 25L) {
            cluster.findLeader()?.nodeId == transferTarget
        }
        assertTrue("Leadership transfer to $transferTarget must complete over encrypted transport", transferredOk)

        // p2 stops (2 of 2) -> simultaneous lock across all 4 nodes
        proposeGameAndConverge(
            allNodes,
            "r1-stop-p2",
            EsmFamilCommand.PressStop(p2, 1, mapOf("اسم" to "${r1Letter}رش", "شهر" to "${r1Letter}هواز", "میوه" to ""), 25_000L)
        )
        assertEquals(EsmFamilRoundPhase.LOCKED_COLLECTING, stateMachines[transferTarget]!!.activeGameStateAs(EsmFamilMatchState::class.java)!!.phase)

        // p3 & p4 lock-flush -> REVIEW_AND_SCORING
        proposeGameAndConverge(
            allNodes,
            "r1-flush-p3",
            EsmFamilCommand.SubmitLockFlushAnswers(p3, 1, mapOf("اسم" to "${r1Letter}مین", "شهر" to "", "میوه" to ""), 26_000L)
        )
        proposeGameAndConverge(
            allNodes,
            "r1-flush-p4",
            EsmFamilCommand.SubmitLockFlushAnswers(p4, 1, mapOf("اسم" to "", "شهر" to "", "میوه" to ""), 26_500L)
        )
        assertEquals(EsmFamilRoundPhase.REVIEW_AND_SCORING, stateMachines[transferTarget]!!.activeGameStateAs(EsmFamilMatchState::class.java)!!.phase)

        // Hostless consensus scoring: 3 of 4 approve -> ROUND_RESULTS
        // Scores R1:
        //   اسم: p1(5), p2(5), p3(10), p4(0)
        //   شهر: p1(10), p2(10), p3(0), p4(0)
        //   میوه: p1(20 solo), p2(0), p3(0), p4(0)
        //   R1 totals: p1=35, p2=15, p3=10, p4=0
        proposeGameAndConverge(allNodes, "r1-ap-p1", EsmFamilCommand.ApproveRoundScores(p1, 1))
        proposeGameAndConverge(allNodes, "r1-ap-p2", EsmFamilCommand.ApproveRoundScores(p2, 1))
        proposeGameAndConverge(allNodes, "r1-ap-p3", EsmFamilCommand.ApproveRoundScores(p3, 1))
        assertEquals(EsmFamilRoundPhase.ROUND_RESULTS, stateMachines[transferTarget]!!.activeGameStateAs(EsmFamilMatchState::class.java)!!.phase)

        // === FOLLOWER CRASH & RESTART MID-MATCH (fresh X25519 sessions on reconnect!) ===
        val currentLeader = waitForLeader(cluster)
        val victimFollower = allNodes.first { it != currentLeader }
        val liveThree = allNodes.filter { it != victimFollower }
        cluster.crashNode(victimFollower)

        // Advance to Round 2 and play while victimFollower is crashed!
        proposeGameAndConverge(liveThree, "r2-adv", EsmFamilCommand.AdvanceAfterRoundResults(p1, 1, 40_000L))
        val r2Letter = stateMachines[currentLeader]!!.activeGameStateAs(EsmFamilMatchState::class.java)!!.currentRound!!.letter
        assertNotEquals("Round 2 letter must not repeat Round 1 letter", r1Letter, r2Letter)

        proposeGameAndConverge(
            liveThree,
            "r2-stop-p1",
            EsmFamilCommand.PressStop(p1, 2, mapOf("اسم" to "${r2Letter}حمد", "شهر" to "", "میوه" to ""), 50_000L)
        )
        proposeGameAndConverge(
            liveThree,
            "r2-stop-p2",
            EsmFamilCommand.PressStop(p2, 2, mapOf("اسم" to "${r2Letter}مید", "شهر" to "${r2Letter}ردبیل", "میوه" to ""), 52_000L)
        )
        // p3 flushes; p4 (or crashed peer) misses grace deadline -> ExpireLockFlushGrace advances cleanly without stall!
        proposeGameAndConverge(
            liveThree,
            "r2-flush-p3",
            EsmFamilCommand.SubmitLockFlushAnswers(p3, 2, mapOf("اسم" to "", "شهر" to "", "میوه" to "${r2Letter}لو"), 53_000L)
        )
        proposeGameAndConverge(liveThree, "r2-grace-exp", EsmFamilCommand.ExpireLockFlushGrace(2, 57_000L))
        assertEquals(EsmFamilRoundPhase.REVIEW_AND_SCORING, stateMachines[currentLeader]!!.activeGameStateAs(EsmFamilMatchState::class.java)!!.phase)

        // Consensus approve R2 (3 of 4 active players approve):
        // Scores R2:
        //   اسم: p1(10), p2(10), p3(0), p4(0)
        //   شهر: p1(0), p2(20 solo), p3(0), p4(0)
        //   میوه: p1(0), p2(0), p3(20 solo), p4(0)
        //   R2 totals: p1=10, p2=30, p3=20, p4=0
        // Cumulative: p1=45, p2=45, p3=30, p4=0 -> Competition ranks: 1, 1, 3, 4!
        proposeGameAndConverge(liveThree, "r2-ap-p1", EsmFamilCommand.ApproveRoundScores(p1, 2))
        proposeGameAndConverge(liveThree, "r2-ap-p2", EsmFamilCommand.ApproveRoundScores(p2, 2))
        proposeGameAndConverge(liveThree, "r2-ap-p3", EsmFamilCommand.ApproveRoundScores(p3, 2))
        proposeGameAndConverge(liveThree, "r2-finish", EsmFamilCommand.AdvanceAfterRoundResults(p1, 2, 65_000L))

        assertTrue(stateMachines[currentLeader]!!.isActiveGameFinished)

        // Restart crashed follower and re-establish fresh X25519 encrypted sessions -> full catch-up!
        cluster.restartNode(victimFollower)
        bridge.restartNodeWithFreshSessions(victimFollower)
        waitUntilAllLiveConverged(cluster, allNodes)

        // Complete match cleanly back to LOBBY across all 4 nodes
        proposeGovAndConverge(allNodes) { it.completeMatch(ActionId("complete-match"), EsmFamilConstants.GAME_ID) }

        // Verify byte-for-byte identical final scoreboard and clean LOBBY state on ALL 4 nodes!
        val referenceRoom = stateMachines[n1]!!.roomState
        val referenceGame = stateMachines[n1]!!.lastCompletedGameStateAs(EsmFamilMatchState::class.java)
        assertNotNull(referenceGame)
        assertEquals(RoomPhase.LOBBY, referenceRoom.phase)
        assertEquals(1, referenceRoom.completedMatchCount)
        assertEquals(4, referenceRoom.activeParticipants.size)
        assertEquals(EsmFamilRoundPhase.MATCH_FINISHED, referenceGame!!.phase)
        assertEquals(2, referenceGame.completedRounds.size)
        assertEquals(45, referenceGame.cumulativeScores[p1])
        assertEquals(45, referenceGame.cumulativeScores[p2])
        assertEquals(30, referenceGame.cumulativeScores[p3])
        assertEquals(0, referenceGame.cumulativeScores[p4])
        assertEquals(1, referenceGame.standings[0].rank)
        assertEquals(1, referenceGame.standings[1].rank)
        assertEquals(3, referenceGame.standings[2].rank)
        assertEquals(4, referenceGame.standings[3].rank)

        for (id in allNodes) {
            assertEquals("RoomState mismatch on $id", referenceRoom, stateMachines[id]!!.roomState)
            assertNull("Active game session must be cleared after CompleteMatch on $id", stateMachines[id]!!.activeGameId)
            assertEquals(
                "Completed EsmFamilMatchState mismatch on $id",
                referenceGame,
                stateMachines[id]!!.lastCompletedGameStateAs(EsmFamilMatchState::class.java)
            )
        }

        // Verify all 10 Raft safety invariants AND encrypted traffic stats!
        checker.verify(cluster)
        assertTrue("Encrypted AEAD frames must have been exchanged", bridge.encryptedFramesSentCount > 20L)
        assertTrue("Verified AEAD frames must have been opened", bridge.decryptedFramesDeliveredCount > 20L)
    }

    @Test
    fun phase4EarlyTerminationVoteMidMatch_cleanlyFinalizesEsmFamilAndReturnsAllNodesToLobby() {
        val n1 = RaftNodeId("node-a")
        val n2 = RaftNodeId("node-b")
        val n3 = RaftNodeId("node-c")
        val nodes = listOf(n1, n2, n3)
        val roomId = RoomId("room-early-term-esmfamil")

        val stateMachines = linkedMapOf<RaftNodeId, RoomAndGameStateMachine>()
        val cluster = DeterministicRaftCluster(
            clusterConfig = RaftClusterConfig.withNonVoters(nodes, emptyList()),
            timingConfig = RaftTimingConfig(heartbeatIntervalMs = 50L, minElectionTimeoutMs = 200L, maxElectionTimeoutMs = 380L),
            seed = 6609L,
            stateMachineDelegateFactory = { id ->
                RoomAndGameStateMachine(
                    gameRegistry = DefaultGameRegistry.create(),
                    isDurableStateMachine = false
                ).also { stateMachines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        val bridge = SecureFaultyTransportBridge(
            roomId = roomId,
            cluster = cluster,
            identityAlgorithm = IdentityKeyAlgorithm.ED25519
        )
        bridge.establishFullMesh(nodes.toSet())

        fun leaderCoord(): RoomGameCoordinator {
            val lid = cluster.findLeader()?.nodeId ?: waitForLeader(cluster)
            return RoomGameCoordinator(cluster.node(lid), requireNotNull(stateMachines[lid]))
        }

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")

        waitForLeader(cluster)
        assertTrue(
            leaderCoord().governance.createRoom(
                ActionId("cr"),
                roomId,
                RoomGovernanceMode.PLAYER_HOST,
                p1,
                n1,
                "علی",
                LobbySettings(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = EsmFamilConfig(categories = listOf("اسم"), totalRounds = 3, stopThreshold = 1).toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        waitUntilAllLiveConverged(cluster, nodes)
        assertTrue(leaderCoord().governance.joinRoom(ActionId("j2"), p2, n2, "سارا") is ProposalResult.Accepted)
        assertTrue(leaderCoord().governance.joinRoom(ActionId("j3"), p3, n3, "رضا") is ProposalResult.Accepted)
        assertTrue(leaderCoord().governance.setPlayerReady(ActionId("rd1"), p1, true) is ProposalResult.Accepted)
        assertTrue(leaderCoord().governance.setPlayerReady(ActionId("rd2"), p2, true) is ProposalResult.Accepted)
        assertTrue(leaderCoord().governance.setPlayerReady(ActionId("rd3"), p3, true) is ProposalResult.Accepted)
        assertTrue(leaderCoord().governance.startMatch(ActionId("st"), p1) is ProposalResult.Accepted)
        waitUntilAllLiveConverged(cluster, nodes)

        // Complete Round 1 so p1 scores 20 points, then start Round 2
        assertTrue(leaderCoord().proposeGameCommand(ActionId("sr1"), EsmFamilBinaryCodec, EsmFamilCommand.StartRound(1, 1_000L)) is ProposalResult.Accepted)
        waitUntilAllLiveConverged(cluster, nodes)
        val letter1 = stateMachines[n1]!!.activeGameStateAs(EsmFamilMatchState::class.java)!!.currentRound!!.letter
        assertTrue(leaderCoord().proposeGameCommand(ActionId("stp1"), EsmFamilBinaryCodec, EsmFamilCommand.PressStop(p1, 1, mapOf("اسم" to "${letter1}لف"), 5_000L)) is ProposalResult.Accepted)
        assertTrue(leaderCoord().proposeGameCommand(ActionId("fl2"), EsmFamilBinaryCodec, EsmFamilCommand.SubmitLockFlushAnswers(p2, 1, emptyMap(), 6_000L)) is ProposalResult.Accepted)
        assertTrue(leaderCoord().proposeGameCommand(ActionId("fl3"), EsmFamilBinaryCodec, EsmFamilCommand.SubmitLockFlushAnswers(p3, 1, emptyMap(), 6_500L)) is ProposalResult.Accepted)
        assertTrue(leaderCoord().proposeGameCommand(ActionId("ap1"), EsmFamilBinaryCodec, EsmFamilCommand.ApproveRoundScores(p1, 1)) is ProposalResult.Accepted)
        assertTrue(leaderCoord().proposeGameCommand(ActionId("adv2"), EsmFamilBinaryCodec, EsmFamilCommand.AdvanceAfterRoundResults(p1, 1, 10_000L)) is ProposalResult.Accepted)
        waitUntilAllLiveConverged(cluster, nodes)

        // Mid-Round 2: Phase 4 Early Termination Vote (strict majority: 2 of 3)
        assertTrue(leaderCoord().governance.proposeEarlyTermination(ActionId("et-prop"), p2, "vote-1", 15_000L) is ProposalResult.Accepted)
        assertTrue(leaderCoord().governance.castEarlyTerminationVote(ActionId("et-yes"), p3, "vote-1", true, 16_000L) is ProposalResult.Accepted)
        waitUntilAllLiveConverged(cluster, nodes)

        for (id in nodes) {
            val sm = stateMachines[id]!!
            assertEquals(RoomPhase.LOBBY, sm.roomState.phase)
            assertEquals(1, sm.roomState.completedMatchCount)
            assertNull(sm.activeGameId)
            val ended = sm.lastCompletedGameStateAs(EsmFamilMatchState::class.java)!!
            assertEquals(EsmFamilRoundPhase.MATCH_FINISHED, ended.phase)
            assertTrue(ended.terminatedEarly)
            assertEquals(1, ended.completedRounds.size)
            assertEquals(20, ended.cumulativeScores[p1])
            assertEquals(PlayerId("p1"), ended.standings.first().playerId)
        }
        checker.verify(cluster)
    }
}
