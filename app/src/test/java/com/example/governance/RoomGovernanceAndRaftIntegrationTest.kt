package com.example.governance

import com.example.raft.core.LeadershipTransferResult
import com.example.raft.core.MembershipChange
import com.example.raft.core.MembershipChangeResult
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftTimingConfig
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodec
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.RaftSafetyInvariantChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * آزمون‌های جامع حاکمیت اتاق بر بستر موتور Raft:
 * - کدگذار باینری `JBG1` برای تمام ۱۳ فرمان
 * - چرخه کامل حالت الف (Ready-Lock، بازنشانی با تغییر تنظیمات، شروع مسابقه، رأی‌گیری پایان زودهنگام، خروج)
 * - حالت ب (جداسازی رهبر فنی Raft از میزبان انسانی، ارتقای قطعی میزبان با min(joinOrder)/min(playerId)، اخراج و انتقال میزبان)
 * - یکتایی‌سازی فرمان‌های تکراری با ActionId یکسان و جلوگیری از رأی تکراری با ActionId متفاوت
 * - بازمحاسبه پویای اکثریت قاطع هنگام قطع بازیکن در میانه رأی‌گیری + مهلت ۲۰ ثانیه و دوره انتظار ۳۰ ثانیه
 * - اتصال مجدد با حفظ هویت و joinOrder
 * - آزمون آشوب بذرپذیر ترکیبی (تغییر عضویت، پارتیشن، کرش، انتقال رهبری و فرمان‌های حاکمیتی)
 */
class RoomGovernanceAndRaftIntegrationTest {

    @Test
    fun governanceCodec_roundTripsAll13CommandsWithPersianTextAndRejectsMalformedFrames() {
        val settings = LobbySettings(
            selectedGameId = "esm_famil",
            maxPlayers = 8,
            minPlayersToStart = 3,
            customOptions = mapOf("تعداد_دور" to "۵", "زمان_ثانیه" to "۶۰")
        )
        val commands: List<RoomGovernanceCommand> = listOf(
            RoomGovernanceCommand.CreateRoom(
                roomId = RoomId("room-فارسی-۱"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                creatorPlayerId = PlayerId("p1"),
                creatorNodeId = RaftNodeId("n1"),
                creatorDisplayName = "علی",
                settings = settings
            ),
            RoomGovernanceCommand.JoinRoom(PlayerId("p2"), RaftNodeId("n2"), "سارا"),
            RoomGovernanceCommand.ReconnectPlayer(PlayerId("p2"), RaftNodeId("n2"), "سارا"),
            RoomGovernanceCommand.LeaveRoom(PlayerId("p2")),
            RoomGovernanceCommand.MarkPlayerDisconnected(PlayerId("p1"), permanentDeparture = true),
            RoomGovernanceCommand.KickPlayer(PlayerId("p1"), PlayerId("p3")),
            RoomGovernanceCommand.UpdateLobbySettings(PlayerId("p1"), settings.copy(maxPlayers = 10)),
            RoomGovernanceCommand.SetPlayerReady(PlayerId("p1"), ready = true),
            RoomGovernanceCommand.StartMatch(PlayerId("p1")),
            RoomGovernanceCommand.TransferHumanHost(PlayerId("p1"), PlayerId("p2")),
            RoomGovernanceCommand.ProposeEarlyTermination(PlayerId("p1"), "vote-1", 10_000L),
            RoomGovernanceCommand.CastEarlyTerminationVote(PlayerId("p2"), "vote-1", true, 12_000L),
            RoomGovernanceCommand.ResolveEarlyTerminationTimeout("vote-1", 31_000L)
        )

        for (cmd in commands) {
            val env = RoomGovernanceCodec.encodeToEnvelope(cmd)
            val wire = PayloadEnvelopeCodec.encode(env)
            val decodedEnv = PayloadEnvelopeCodec.decode(wire)
            val decodedCmd = RoomGovernanceCodec.decodeFromEnvelope(decodedEnv)
            assertEquals(cmd, decodedCmd)
        }

        // Malformed opcode & trailing bytes rejected cleanly
        val samplePayload = RoomGovernanceCodec.encodePayload(commands.first())
        val badOpcode = samplePayload.copyOf().also { it[8] = 99.toByte() }
        try {
            RoomGovernanceCodec.decodePayload(badOpcode)
            fail("Expected unknown opcode to throw PayloadEnvelopeCodecException")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }
        try {
            RoomGovernanceCodec.decodePayload(samplePayload + byteArrayOf(0x01))
            fail("Expected trailing bytes to throw PayloadEnvelopeCodecException")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }
    }

    @Test
    fun modeA_fullRoomLifecycle_createJoinReadyLockSettingsResetMatchEarlyTerminationAndLeave() {
        val machines = linkedMapOf<RaftNodeId, RoomGovernanceStateMachine>()
        val cluster = DeterministicRaftCluster.create(
            voterCount = 3,
            seed = 601L,
            stateMachineDelegateFactory = { id ->
                RoomGovernanceStateMachine(isDurableStateMachine = false).also { machines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        fun coordinator(): RoomGovernanceCoordinator {
            val leader = cluster.findLeader()!!
            return RoomGovernanceCoordinator(leader, machines.getValue(leader.nodeId))
        }

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val initialSettings = LobbySettings(selectedGameId = "esm_famil", maxPlayers = 6, minPlayersToStart = 2)

        // 1. Create Mode A room -> humanHostPlayerId MUST be null
        assertTrue(
            coordinator().createRoom(
                ActionId("mA-create"),
                RoomId("room-A"),
                RoomGovernanceMode.HOSTLESS_READY_LOCK,
                p1,
                RaftNodeId("n1"),
                "مریم",
                initialSettings
            ) is ProposalResult.Accepted
        )
        assertTrue(coordinator().joinRoom(ActionId("mA-join-2"), p2, RaftNodeId("n2"), "رضا") is ProposalResult.Accepted)
        assertTrue(coordinator().joinRoom(ActionId("mA-join-3"), p3, RaftNodeId("n3"), "نیلوفر") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.activeParticipants.size == 3 }
        })
        assertNull(coordinator().humanHostPlayerId)

        // 2. All 3 players mark Ready -> Ready-Lock engages automatically!
        assertTrue(coordinator().setPlayerReady(ActionId("mA-r1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coordinator().setPlayerReady(ActionId("mA-r2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coordinator().setPlayerReady(ActionId("mA-r3"), p3, true) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.readyLockState == ReadyLockState.LOCKED }
        })

        // 3. Committed lobby setting change resets ALL players' Ready status and unlocks Ready-Lock!
        assertTrue(
            coordinator().updateLobbySettings(
                ActionId("mA-settings"),
                p2,
                initialSettings.copy(customOptions = mapOf("دورها" to "۷"))
            ) is ProposalResult.Accepted
        )
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.settingsVersion == 2L }
        })
        val afterSettingsState = coordinator().roomState
        assertEquals(ReadyLockState.UNLOCKED, afterSettingsState.readyLockState)
        assertTrue(afterSettingsState.activeParticipants.none { it.isReady })

        // StartMatch MUST be rejected while Ready-Lock is unlocked
        assertTrue(coordinator().startMatch(ActionId("mA-start-fail"), p1) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.transitionHistory().last().actionId == ActionId("mA-start-fail") }
        })
        assertEquals(RoomPhase.LOBBY, coordinator().roomState.phase)

        // 4. Re-ready all 3 -> Ready-Lock re-engages -> StartMatch succeeds!
        assertTrue(coordinator().setPlayerReady(ActionId("mA-r1b"), p1, true) is ProposalResult.Accepted)
        assertTrue(coordinator().setPlayerReady(ActionId("mA-r2b"), p2, true) is ProposalResult.Accepted)
        assertTrue(coordinator().setPlayerReady(ActionId("mA-r3b"), p3, true) is ProposalResult.Accepted)
        assertTrue(coordinator().startMatch(ActionId("mA-start-ok"), p3) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.phase == RoomPhase.IN_MATCH }
        })

        // 5. Early-termination vote (E=3 -> strict majority requires floor(3/2)+1 = 2 YES)
        val now = cluster.clock.nowMs()
        assertTrue(
            coordinator().proposeEarlyTermination(ActionId("mA-et-prop"), p1, "v1", now) is ProposalResult.Accepted
        )
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.activeVote?.voteId == "v1" && it.state.activeVote?.yesVotesCount == 1 }
        })
        assertEquals(2, coordinator().roomState.activeVote!!.requiredYesVotes)

        // Second YES vote reaches strict majority (2/3) -> terminates match cleanly back to LOBBY!
        assertTrue(
            coordinator().castEarlyTerminationVote(ActionId("mA-et-v2"), p2, "v1", approve = true, now + 1_000L) is ProposalResult.Accepted
        )
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all {
                it.state.phase == RoomPhase.LOBBY &&
                    it.state.lastCompletedVote?.resolution == VoteResolution.PASSED_EARLY_TERMINATION &&
                    it.state.completedMatchCount == 1
            }
        })

        // 6. Leave room
        assertTrue(coordinator().leaveRoom(ActionId("mA-leave-3"), p3) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.activeParticipants.size == 2 }
        })

        // All 3 nodes must have 100% identical replicated RoomState
        val canonicalState = machines.values.first().state
        assertTrue(machines.values.all { it.state == canonicalState })
        checker.verify(cluster)
    }

    @Test
    fun modeB_humanHostSeparatedFromTechnicalRaftLeader_andDeterministicHostPromotionOnCrashOrLeave() {
        val machines = linkedMapOf<RaftNodeId, RoomGovernanceStateMachine>()
        val cluster = DeterministicRaftCluster.create(
            voterCount = 4,
            seed = 602L,
            stateMachineDelegateFactory = { id ->
                RoomGovernanceStateMachine(isDurableStateMachine = false).also { machines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val initialLeaderId = cluster.findLeader()!!.nodeId
        val nonLeaderNodes = cluster.clusterConfig.voters.filter { it != initialLeaderId }.sortedBy { it.value }
        val humanHostNodeId = nonLeaderNodes[0] // Explicitly DIFFERENT from Raft technical leader!

        fun coordinator(): RoomGovernanceCoordinator {
            val leader = cluster.findLeader()!!
            return RoomGovernanceCoordinator(leader, machines.getValue(leader.nodeId))
        }

        val pHost = PlayerId("p-host")
        val pSecond = PlayerId("p-second")
        val pThird = PlayerId("p-third")
        val pFourth = PlayerId("p-fourth")

        assertTrue(
            coordinator().createRoom(
                ActionId("mB-create"),
                RoomId("room-B"),
                RoomGovernanceMode.PLAYER_HOST,
                pHost,
                humanHostNodeId,
                "میزبان",
                LobbySettings(selectedGameId = "spy", maxPlayers = 8, minPlayersToStart = 2)
            ) is ProposalResult.Accepted
        )
        assertTrue(coordinator().joinRoom(ActionId("mB-j2"), pSecond, initialLeaderId, "بازیکن-دوم") is ProposalResult.Accepted)
        assertTrue(coordinator().joinRoom(ActionId("mB-j3"), pThird, nonLeaderNodes[1], "بازیکن-سوم") is ProposalResult.Accepted)
        assertTrue(coordinator().joinRoom(ActionId("mB-j4"), pFourth, nonLeaderNodes[2], "بازیکن-چهارم") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.activeParticipants.size == 4 }
        })

        // Verify explicit separation: technical Raft leader != human room host's node!
        assertEquals(initialLeaderId, coordinator().technicalRaftLeaderId)
        assertEquals(pHost, coordinator().humanHostPlayerId)
        assertNotEquals(initialLeaderId, humanHostNodeId)

        // Transfer Raft technical leadership (§3.10) to another node -> Human Host MUST NOT change!
        val transferRes = cluster.transferLeadershipFromLeader(nonLeaderNodes[1])
        assertTrue(transferRes is LeadershipTransferResult.Started)
        assertTrue(cluster.runUntil(3_000L) {
            val l = cluster.findLeader()
            l != null && l.nodeId == nonLeaderNodes[1] && l.noOpCommittedInCurrentTerm
        })
        assertEquals(nonLeaderNodes[1], coordinator().technicalRaftLeaderId)
        assertEquals(pHost, coordinator().humanHostPlayerId)

        // Non-host kick MUST be rejected; host self-kick MUST be rejected; host kicking pFourth MUST succeed
        assertTrue(coordinator().kickPlayer(ActionId("mB-bad-kick"), pSecond, pFourth) is ProposalResult.Accepted)
        assertTrue(coordinator().kickPlayer(ActionId("mB-self-kick"), pHost, pHost) is ProposalResult.Accepted)
        assertTrue(coordinator().kickPlayer(ActionId("mB-good-kick"), pHost, pFourth) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.participants[pFourth]?.status == ParticipantStatus.KICKED }
        })
        assertEquals(pHost, coordinator().humanHostPlayerId)

        // Human Host's device crashes & permanent departure is committed -> deterministic promotion to pSecond (lowest joinOrder=2)!
        cluster.crashNode(humanHostNodeId)
        assertTrue(
            coordinator().markPlayerDisconnected(
                ActionId("mB-host-died"),
                pHost,
                permanentDeparture = true
            ) is ProposalResult.Accepted
        )
        assertTrue(cluster.runUntil(5_000L) {
            cluster.liveNodesSnapshot().keys.all { id ->
                machines.getValue(id).state.humanHostPlayerId == pSecond
            }
        })
        assertEquals(pSecond, coordinator().humanHostPlayerId)

        // New host pSecond explicitly transfers human host role to pThird
        assertTrue(
            coordinator().transferHumanHost(ActionId("mB-transfer-host"), pSecond, pThird) is ProposalResult.Accepted
        )
        assertTrue(cluster.runUntil(5_000L) {
            cluster.liveNodesSnapshot().keys.all { id ->
                machines.getValue(id).state.humanHostPlayerId == pThird
            }
        })
        checker.verify(cluster)
    }

    @Test
    fun duplicateGovernanceActionsWithSameActionId_produceZeroDuplicateEffectsAcrossLeaderFailoverAndRestart() {
        val machines = linkedMapOf<RaftNodeId, RoomGovernanceStateMachine>()
        val cluster = DeterministicRaftCluster.create(
            voterCount = 3,
            seed = 603L,
            stateMachineDelegateFactory = { id ->
                RoomGovernanceStateMachine(isDurableStateMachine = false).also { machines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        fun coordinator(): RoomGovernanceCoordinator {
            val leader = cluster.findLeader()!!
            return RoomGovernanceCoordinator(leader, machines.getValue(leader.nodeId))
        }

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val settings = LobbySettings(selectedGameId = "esm_famil", maxPlayers = 4, minPlayersToStart = 2)

        assertTrue(
            coordinator().createRoom(ActionId("dup-create"), RoomId("r-dup"), RoomGovernanceMode.PLAYER_HOST, p1, RaftNodeId("n1"), "الف", settings)
                is ProposalResult.Accepted
        )
        assertTrue(
            coordinator().joinRoom(ActionId("dup-join-p2"), p2, RaftNodeId("n2"), "ب")
                is ProposalResult.Accepted
        )
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.activeParticipants.size == 2 }
        })

        // Retry exact same Join ActionId on same leader -> DuplicateActionId
        val dupSameLeader = coordinator().joinRoom(ActionId("dup-join-p2"), p2, RaftNodeId("n2"), "ب")
        assertTrue(dupSameLeader is ProposalResult.DuplicateActionId)

        // Fail over leader and retry same Join ActionId -> STILL DuplicateActionId!
        val crashedLeaderId = cluster.findLeader()!!.nodeId
        cluster.crashNode(crashedLeaderId)
        assertTrue(cluster.runUntil(20_000L) {
            val l = cluster.findLeader()
            l != null && l.nodeId != crashedLeaderId && l.noOpCommittedInCurrentTerm
        })
        val dupNewLeader = coordinator().joinRoom(ActionId("dup-join-p2"), p2, RaftNodeId("n2"), "ب")
        assertTrue(dupNewLeader is ProposalResult.DuplicateActionId)

        // Restart crashed leader -> replays committed log cleanly and matches exact RoomState with zero duplicates
        cluster.restartNode(crashedLeaderId)
        assertTrue(cluster.runUntil(10_000L) {
            machines.values.all { it.state.activeParticipants.size == 2 && it.state.roomId == RoomId("r-dup") }
        })
        assertEquals(machines.getValue(crashedLeaderId).state, coordinator().roomState)

        // Ready -> StartMatch -> Propose vote -> Player attempts second vote with DIFFERENT ActionId -> rejected!
        assertTrue(coordinator().setPlayerReady(ActionId("dup-r1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coordinator().setPlayerReady(ActionId("dup-r2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coordinator().startMatch(ActionId("dup-start"), p1) is ProposalResult.Accepted)
        val t0 = cluster.clock.nowMs()
        assertTrue(coordinator().proposeEarlyTermination(ActionId("dup-vote-p1"), p1, "v-dup", t0) is ProposalResult.Accepted)
        // p1 already voted YES as proposer; casting another YES with a DIFFERENT ActionId must be rejected by per-player dedup!
        assertTrue(coordinator().castEarlyTerminationVote(ActionId("dup-vote-p1-again"), p1, "v-dup", true, t0 + 100L) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.transitionHistory().last().actionId == ActionId("dup-vote-p1-again") }
        })
        assertEquals(RoomPhase.IN_MATCH, coordinator().roomState.phase)
        assertEquals(1, coordinator().roomState.activeVote!!.yesVotesCount)
        assertEquals(
            GovernanceTransitionOutcome.Rejected("DUPLICATE_PLAYER_VOTE"),
            machines.getValue(cluster.findLeader()!!.nodeId).transitionHistory().last().outcome
        )
        checker.verify(cluster)
    }

    @Test
    fun earlyTerminationVote_playerDisconnectsMidVote_recalculatesElectorateAndThresholdCleanly_plusCooldownAndTimeout() {
        val machines = linkedMapOf<RaftNodeId, RoomGovernanceStateMachine>()
        val cluster = DeterministicRaftCluster.create(
            voterCount = 4,
            seed = 604L,
            stateMachineDelegateFactory = { id ->
                RoomGovernanceStateMachine(isDurableStateMachine = false).also { machines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        fun coordinator(): RoomGovernanceCoordinator {
            val leader = cluster.findLeader()!!
            return RoomGovernanceCoordinator(leader, machines.getValue(leader.nodeId))
        }

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val settings = LobbySettings(selectedGameId = "codenames", maxPlayers = 4, minPlayersToStart = 2)

        assertTrue(coordinator().createRoom(ActionId("v-cr"), RoomId("r-vote"), RoomGovernanceMode.HOSTLESS_READY_LOCK, p1, RaftNodeId("n1"), "۱", settings) is ProposalResult.Accepted)
        assertTrue(coordinator().joinRoom(ActionId("v-j2"), p2, RaftNodeId("n2"), "۲") is ProposalResult.Accepted)
        assertTrue(coordinator().joinRoom(ActionId("v-j3"), p3, RaftNodeId("n3"), "۳") is ProposalResult.Accepted)
        assertTrue(coordinator().joinRoom(ActionId("v-j4"), p4, RaftNodeId("n4"), "۴") is ProposalResult.Accepted)
        assertTrue(coordinator().setPlayerReady(ActionId("v-r1"), p1, true) is ProposalResult.Accepted)
        assertTrue(coordinator().setPlayerReady(ActionId("v-r2"), p2, true) is ProposalResult.Accepted)
        assertTrue(coordinator().setPlayerReady(ActionId("v-r3"), p3, true) is ProposalResult.Accepted)
        assertTrue(coordinator().setPlayerReady(ActionId("v-r4"), p4, true) is ProposalResult.Accepted)
        assertTrue(coordinator().startMatch(ActionId("v-st"), p1) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) { machines.values.all { it.state.phase == RoomPhase.IN_MATCH } })

        // Part A: Vote 1 expires after 20s and enforces 30s cooldown
        val t0 = 100_000L
        assertTrue(coordinator().proposeEarlyTermination(ActionId("v1-prop"), p1, "vote-timeout", t0) is ProposalResult.Accepted)
        assertTrue(coordinator().resolveEarlyTerminationTimeout(ActionId("v1-exp"), "vote-timeout", t0 + 20_000L) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.lastCompletedVote?.resolution == VoteResolution.EXPIRED_TIMEOUT }
        })

        // Proposal during 30s cooldown (t0 + 20s + 10s = t0 + 30s < t0 + 50s) MUST be rejected!
        assertTrue(coordinator().proposeEarlyTermination(ActionId("v2-cooldown"), p2, "vote-too-soon", t0 + 30_000L) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.transitionHistory().last().actionId == ActionId("v2-cooldown") }
        })
        assertNull(coordinator().roomState.activeVote)

        // Part B: After 30s cooldown (t0 + 50_000L), propose vote with E=4 (needs floor(4/2)+1 = 3 YES)
        val t2 = t0 + 50_000L
        assertTrue(coordinator().proposeEarlyTermination(ActionId("v3-prop"), p1, "vote-dynamic", t2) is ProposalResult.Accepted)
        assertTrue(coordinator().castEarlyTerminationVote(ActionId("v3-yes2"), p2, "vote-dynamic", true, t2 + 1_000L) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.activeVote?.yesVotesCount == 2 && it.state.activeVote?.requiredYesVotes == 3 }
        })
        // Still IN_MATCH with 2/3 needed
        assertEquals(RoomPhase.IN_MATCH, coordinator().roomState.phase)

        // p4 disconnects mid-vote -> E drops 4 -> 3 -> requiredYesVotes drops 3 -> 2 -> 2 YES IMMEDIATELY PASSES!
        assertTrue(coordinator().markPlayerDisconnected(ActionId("v3-p4-drop"), p4, permanentDeparture = false) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all {
                it.state.phase == RoomPhase.LOBBY &&
                    it.state.lastCompletedVote?.voteId == "vote-dynamic" &&
                    it.state.lastCompletedVote?.resolution == VoteResolution.PASSED_EARLY_TERMINATION &&
                    it.state.lastCompletedVote?.electorateSize == 3
            }
        })
        checker.verify(cluster)
    }

    @Test
    fun reconnectPlayer_preservesPlayerIdentityAndJoinOrderIdempotently() {
        val machines = linkedMapOf<RaftNodeId, RoomGovernanceStateMachine>()
        val cluster = DeterministicRaftCluster.create(
            voterCount = 3,
            seed = 605L,
            stateMachineDelegateFactory = { id ->
                RoomGovernanceStateMachine(isDurableStateMachine = false).also { machines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        fun coordinator(): RoomGovernanceCoordinator {
            val leader = cluster.findLeader()!!
            return RoomGovernanceCoordinator(leader, machines.getValue(leader.nodeId))
        }

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        assertTrue(coordinator().createRoom(ActionId("rc-cr"), RoomId("r-rc"), RoomGovernanceMode.PLAYER_HOST, p1, RaftNodeId("n1"), "اول", LobbySettings("g1")) is ProposalResult.Accepted)
        assertTrue(coordinator().joinRoom(ActionId("rc-j2"), p2, RaftNodeId("n2"), "دوم") is ProposalResult.Accepted)
        assertTrue(coordinator().joinRoom(ActionId("rc-j3"), p3, RaftNodeId("n3"), "سوم") is ProposalResult.Accepted)
        assertTrue(coordinator().markPlayerDisconnected(ActionId("rc-d2"), p2, permanentDeparture = false) is ProposalResult.Accepted)
        assertTrue(coordinator().reconnectPlayer(ActionId("rc-r2"), p2, RaftNodeId("n2"), "دوم") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.participants[p2]?.status == ParticipantStatus.ACTIVE }
        })

        // Original joinOrder=2 is preserved, so when p1 leaves permanently, p2 (not p3!) becomes host!
        assertEquals(2L, coordinator().roomState.participants[p2]!!.joinOrder)
        assertTrue(coordinator().leaveRoom(ActionId("rc-l1"), p1) is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.humanHostPlayerId == p2 }
        })
        checker.verify(cluster)
    }

    @Test
    fun gracefulLeaderLeave_viaCoordinator_transfersRaftLeadershipAndPromotesHumanHostCleanly() {
        val machines = linkedMapOf<RaftNodeId, RoomGovernanceStateMachine>()
        val cluster = DeterministicRaftCluster.create(
            voterCount = 3,
            seed = 606L,
            stateMachineDelegateFactory = { id ->
                RoomGovernanceStateMachine(isDurableStateMachine = false).also { machines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        val peers = (cluster.clusterConfig.voters - leaderId).sortedBy { it.value }
        val coord = RoomGovernanceCoordinator(cluster.node(leaderId), machines.getValue(leaderId))

        val pLeader = PlayerId("p-leader")
        val pNext = PlayerId("p-next")
        val pThird = PlayerId("p-third")

        assertTrue(coord.createRoom(ActionId("gl-cr"), RoomId("r-gl"), RoomGovernanceMode.PLAYER_HOST, pLeader, leaderId, "رهبر", LobbySettings("g1")) is ProposalResult.Accepted)
        assertTrue(coord.joinRoom(ActionId("gl-j2"), pNext, peers[0], "دوم") is ProposalResult.Accepted)
        assertTrue(coord.joinRoom(ActionId("gl-j3"), pThird, peers[1], "سوم") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(5_000L) {
            machines.values.all { it.state.activeParticipants.size == 3 }
        })

        val outcome = coord.initiateGracefulLeave(
            leaveActionId = ActionId("gl-leave"),
            leavingPlayerId = pLeader,
            leavingNodeId = leaderId,
            preferredNextLeader = peers[0]
        )
        assertTrue(outcome.governanceProposal is ProposalResult.Accepted)
        assertTrue(outcome.leadershipTransfer is LeadershipTransferResult.Started)

        assertTrue(cluster.runUntil(5_000L) {
            val l = cluster.findLeader()
            l != null &&
                l.nodeId == peers[0] &&
                l.noOpCommittedInCurrentTerm &&
                machines.getValue(peers[0]).state.humanHostPlayerId == pNext
        })
        assertEquals(RaftRole.FOLLOWER, cluster.node(leaderId).role)
        assertEquals(peers[0], cluster.findLeader()!!.nodeId)
        assertEquals(pNext, machines.getValue(peers[0]).state.humanHostPlayerId)
        checker.verify(cluster)
    }

    @Test
    fun seededChaosTest_dynamicMembershipPartitionsCrashesTransfersAndGovernance_preservesAllSafetyInvariants() {
        val seeds = listOf(4101L, 4202L, 4303L)
        for (seed in seeds) {
            runDynamicGovernanceChaosSeed(seed)
        }
    }

    private fun runDynamicGovernanceChaosSeed(seed: Long) {
        val machines = linkedMapOf<RaftNodeId, RoomGovernanceStateMachine>()
        val cluster = DeterministicRaftCluster.create(
            voterCount = 3,
            timingConfig = RaftTimingConfig(
                heartbeatIntervalMs = 500L,
                minElectionTimeoutMs = 2_000L,
                maxElectionTimeoutMs = 3_200L,
                learnerCatchUpMaxLagEntries = 2L,
                leadershipTransferTimeoutMs = 2_000L
            ),
            seed = seed,
            stateMachineDelegateFactory = { id ->
                RoomGovernanceStateMachine(isDurableStateMachine = false).also { machines[id] = it }
            }
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker
        val rng = SeededRaftRandom(seed xor 0x4F4F4F4FL)

        assertTrue(cluster.runUntil(15_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val initLeader = cluster.findLeader()!!
        val initCoord = RoomGovernanceCoordinator(initLeader, machines.getValue(initLeader.nodeId))
        val p1 = PlayerId("p-n1")
        val p2 = PlayerId("p-n2")
        val p3 = PlayerId("p-n3")
        assertTrue(
            initCoord.createRoom(
                ActionId("chaos-$seed-cr"),
                RoomId("chaos-room-$seed"),
                RoomGovernanceMode.PLAYER_HOST,
                p1,
                RaftNodeId("n1"),
                "بازیکن۱",
                LobbySettings(selectedGameId = "esm_famil", maxPlayers = 8, minPlayersToStart = 2)
            ) is ProposalResult.Accepted
        )
        assertTrue(initCoord.joinRoom(ActionId("chaos-$seed-j2"), p2, RaftNodeId("n2"), "بازیکن۲") is ProposalResult.Accepted)
        assertTrue(initCoord.joinRoom(ActionId("chaos-$seed-j3"), p3, RaftNodeId("n3"), "بازیکن۳") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(8_000L) {
            machines.values.all { it.state.activeParticipants.size == 3 }
        })

        // Add n4 and n5 physically for dynamic membership churn
        val dynamicJoiners = listOf(RaftNodeId("n4"), RaftNodeId("n5"))
        dynamicJoiners.forEach { cluster.addNode(it) }

        var actionCounter = 0
        val allPlayerIds = listOf(p1, p2, p3, PlayerId("p-n4"), PlayerId("p-n5"))

        for (round in 1..45) {
            cluster.transport.dropRate = if (round % 4 == 0) 0.12 else 0.0
            cluster.transport.duplicateRate = if (round % 5 == 0) 0.10 else 0.0
            cluster.transport.reorderRate = if (round % 6 == 0) 0.10 else 0.0

            val leader = cluster.findLeader()
            if (leader != null) {
                val coord = RoomGovernanceCoordinator(leader, machines.getValue(leader.nodeId))
                val actionRoll = rng.nextLong(0L, 100L)
                when {
                    // Dynamic membership actions (§4.1)
                    actionRoll < 25L && leader.canAcceptMembershipChangeNow() -> {
                        val cfg = leader.clusterConfig
                        val notJoined = dynamicJoiners.firstOrNull { !cfg.isMember(it) }
                        val learnerToPromote = cfg.nonVoters.firstOrNull { leader.isLearnerCaughtUp(it) }
                        val removableVoter = if (cfg.voters.size > 3) {
                            cfg.voters.firstOrNull { it != leader.nodeId && it in dynamicJoiners }
                        } else {
                            null
                        }
                        when {
                            learnerToPromote != null -> {
                                cluster.proposeMembershipChangeToLeader(
                                    MembershipChange.PromoteToVoter(learnerToPromote),
                                    actionId = ActionId("chaos-$seed-prom-${++actionCounter}")
                                )
                            }
                            notJoined != null -> {
                                cluster.proposeMembershipChangeToLeader(
                                    MembershipChange.AddNonVoter(notJoined),
                                    actionId = ActionId("chaos-$seed-nv-${++actionCounter}")
                                )
                            }
                            removableVoter != null -> {
                                cluster.proposeMembershipChangeToLeader(
                                    MembershipChange.RemoveServer(removableVoter),
                                    actionId = ActionId("chaos-$seed-rm-${++actionCounter}")
                                )
                            }
                        }
                    }
                    // Leadership transfer (§3.10)
                    actionRoll in 25L..39L && leader.leadershipTransferTarget == null && !leader.hasUncommittedConfigChange() -> {
                        val candidateTarget = leader.clusterConfig.voters.firstOrNull {
                            it != leader.nodeId && !cluster.isCrashed(it)
                        }
                        if (candidateTarget != null) {
                            cluster.transferLeadershipFromLeader(candidateTarget)
                        }
                    }
                    // Governance actions (ready/settings/join/host transfer)
                    else -> {
                        val targetPlayer = allPlayerIds[(rng.nextLong(0L, allPlayerIds.size.toLong())).toInt()]
                        val actId = ActionId("chaos-$seed-gov-${++actionCounter}")
                        when (rng.nextLong(0L, 4L)) {
                            0L -> coord.setPlayerReady(actId, targetPlayer, ready = (actionCounter % 2 == 0))
                            1L -> {
                                val host = coord.humanHostPlayerId ?: p1
                                coord.updateLobbySettings(
                                    actId,
                                    host,
                                    LobbySettings("esm_famil", maxPlayers = 8, minPlayersToStart = 2, customOptions = mapOf("r" to "$round"))
                                )
                            }
                            2L -> coord.joinRoom(actId, targetPlayer, RaftNodeId("n4"), "کاربر-${targetPlayer.value}")
                            else -> {
                                val host = coord.humanHostPlayerId
                                val otherActive = coord.roomState.activeParticipants.firstOrNull { it.playerId != host }?.playerId
                                if (host != null && otherActive != null) {
                                    coord.transferHumanHost(actId, host, otherActive)
                                }
                            }
                        }
                    }
                }
            }

            // Fault injection: brief crash or partition of at most 1 voter so majority remains healthy
            if (round % 7 == 0) {
                val activeVoters = (cluster.findLeader()?.committedClusterConfig?.voters ?: cluster.clusterConfig.voters)
                    .filter { !cluster.isCrashed(it) }
                if (activeVoters.size >= 3) {
                    val victim = activeVoters[(rng.nextLong(0L, activeVoters.size.toLong())).toInt()]
                    if (round % 14 == 0) {
                        cluster.crashNode(victim)
                    } else {
                        cluster.transport.disconnectNode(victim)
                    }
                }
            }

            cluster.step(350L)

            if (round % 9 == 0) {
                cluster.transport.healAll()
                for (id in cluster.allRegisteredNodeIds()) {
                    if (cluster.isCrashed(id)) {
                        cluster.restartNode(id)
                    }
                }
            }
        }

        // Heal everything, restart all nodes, and prove liveness + exact state machine convergence!
        cluster.transport.healAll()
        cluster.transport.resetFaultRates()
        for (id in cluster.allRegisteredNodeIds()) {
            if (cluster.isCrashed(id)) {
                cluster.restartNode(id)
            }
        }

        assertTrue("Seed $seed failed to elect leader after healing", cluster.runUntil(20_000L) {
            cluster.findLeader()?.noOpCommittedInCurrentTerm == true
        })
        val finalLeader = cluster.findLeader()!!
        val finalCoord = RoomGovernanceCoordinator(finalLeader, machines.getValue(finalLeader.nodeId))
        val finalActId = ActionId("chaos-$seed-final-check")
        val finalProp = finalCoord.setPlayerReady(finalActId, p1, true)
        assertTrue("Seed $seed final liveness failed: $finalProp", finalProp is ProposalResult.Accepted)

        val currentMembers = finalLeader.committedClusterConfig.allNodes
        assertTrue("Seed $seed failed to converge all members", cluster.runUntil(15_000L) {
            currentMembers.all { id ->
                cluster.node(id).stateMachine.isActionApplied(finalActId)
            }
        })

        // Every active cluster member MUST hold the exact same deterministic RoomState!
        val expectedState = machines.getValue(finalLeader.nodeId).state
        for (memberId in currentMembers) {
            assertEquals(
                "Seed $seed diverged RoomState on ${memberId.value}",
                expectedState,
                machines.getValue(memberId).state
            )
        }
        checker.verify(cluster)
        assertTrue(checker.totalChecksPerformed > 100L)
    }

    @Test
    fun committedLogReplayAtDifferentLocalClockOffsets_producesIdenticalGovernanceStateForVoteTimeoutAndCooldown() {
        val n1 = RaftNodeId("n1")
        val config = com.example.raft.model.RaftClusterConfig.fixedVoters(listOf(n1))
        val noopTransport = object : com.example.raft.transport.RaftTransport {
            override fun send(from: RaftNodeId, to: RaftNodeId, message: com.example.raft.model.RaftMessage) = Unit
        }
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val settings = LobbySettings(selectedGameId = "esm_famil", maxPlayers = 4, minPlayersToStart = 2)

        val commands: List<Pair<ActionId, RoomGovernanceCommand>> = listOf(
            ActionId("det-1") to RoomGovernanceCommand.CreateRoom(
                roomId = RoomId("det-room"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = p1,
                creatorNodeId = n1,
                creatorDisplayName = "یک",
                settings = settings
            ),
            ActionId("det-2") to RoomGovernanceCommand.JoinRoom(p2, RaftNodeId("n2"), "دو"),
            ActionId("det-3") to RoomGovernanceCommand.JoinRoom(p3, RaftNodeId("n3"), "سه"),
            ActionId("det-4") to RoomGovernanceCommand.SetPlayerReady(p1, true),
            ActionId("det-5") to RoomGovernanceCommand.SetPlayerReady(p2, true),
            ActionId("det-6") to RoomGovernanceCommand.SetPlayerReady(p3, true),
            ActionId("det-7") to RoomGovernanceCommand.StartMatch(p1),
            ActionId("det-8") to RoomGovernanceCommand.ProposeEarlyTermination(p1, "v-timeout", 10_000L),
            // 20s timeout reached -> expires and sets 30s cooldown until 60_000L
            ActionId("det-9") to RoomGovernanceCommand.ResolveEarlyTerminationTimeout("v-timeout", 30_000L),
            // During 30s cooldown -> deterministically rejected
            ActionId("det-10") to RoomGovernanceCommand.ProposeEarlyTermination(p2, "v-blocked", 45_000L),
            // After 30s cooldown -> opens vote-2, then rejected by 2 NO votes -> sets cooldown until 93_000L
            ActionId("det-11") to RoomGovernanceCommand.ProposeEarlyTermination(p2, "v-reject", 60_000L),
            ActionId("det-12") to RoomGovernanceCommand.CastEarlyTerminationVote(p1, "v-reject", false, 62_000L),
            ActionId("det-13") to RoomGovernanceCommand.CastEarlyTerminationVote(p3, "v-reject", false, 63_000L)
        )

        val committedEntries = buildList {
            add(
                com.example.raft.model.RaftLogEntry(
                    index = 1L,
                    term = 1L,
                    type = com.example.raft.model.RaftLogEntryType.NO_OP,
                    actionId = null,
                    envelope = com.example.raft.model.VersionedPayloadEnvelope.noOp()
                )
            )
            commands.forEachIndexed { offset, (actionId, cmd) ->
                add(
                    com.example.raft.model.RaftLogEntry(
                        index = (offset + 2).toLong(),
                        term = 1L,
                        type = com.example.raft.model.RaftLogEntryType.COMMAND,
                        actionId = actionId,
                        envelope = RoomGovernanceCodec.encodeToEnvelope(cmd)
                    )
                )
            }
        }
        val commitIdx = committedEntries.last().index

        fun replayAtClockOffset(initialClockMs: Long): RoomGovernanceStateMachine {
            val storage = com.example.raft.storage.InMemoryRaftStorage(n1)
            storage.appendEntries(committedEntries)
            storage.saveHardState(
                com.example.raft.model.RaftHardState(
                    currentTerm = 1L,
                    votedFor = n1,
                    durableCommitIndex = commitIdx
                )
            )
            val govSm = RoomGovernanceStateMachine(isDurableStateMachine = false)
            val node = com.example.raft.core.RaftNode(
                nodeId = n1,
                clusterConfig = config,
                storage = storage,
                transport = noopTransport,
                clock = com.example.raft.core.LogicalClock(initialClockMs),
                random = SeededRaftRandom(700L),
                stateMachine = com.example.raft.core.IdempotentActionExecutor(
                    delegate = govSm,
                    durableStorage = storage
                )
            )
            assertEquals(commitIdx, node.lastApplied)
            return govSm
        }

        // Node A replays at local logical time 1_000ms; Node B replays at local logical time 99_999_999ms!
        val smA = replayAtClockOffset(initialClockMs = 1_000L)
        val smB = replayAtClockOffset(initialClockMs = 99_999_999L)

        assertEquals(smA.state, smB.state)
        assertEquals(smA.transitionHistory(), smB.transitionHistory())
        assertEquals(VoteResolution.FAILED_REJECTED, smA.state.lastCompletedVote?.resolution)
        assertEquals(93_000L, smA.state.nextEarlyTerminationAllowedAtMs)
        assertEquals(
            GovernanceTransitionOutcome.Rejected("EARLY_TERMINATION_COOLDOWN_ACTIVE"),
            smA.transitionHistory().first { it.actionId == ActionId("det-10") }.outcome
        )
    }
}
