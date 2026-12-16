package com.example.raft

import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftTimingConfig
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.ActionId
import com.example.raft.model.RaftNodeId
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.RaftSafetyInvariantChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های آشوب و مبتنی بر ویژگی با بذرهای قطعی ثبت‌شده (Seeded Deterministic Chaos Tests).
 *
 * هشدار صریح مهندسی:
 * این آزمون‌ها ناورداهای ایمنی را در هزاران گام تحت خطاهای ترکیبی (حذف، تکرار، جابه‌جایی،
 * تاخیر، پارتیشن، کرش و راه‌اندازی مجدد) راستی‌آزمایی اجرایی می‌کنند، اما جایگزین اثبات صوری ریاضی نیستند.
 */
class RaftRandomizedChaosTest {

    @Test
    fun seededChaos_threeNodeClusters_multipleSeedsPreserveAllNineSafetyInvariants() {
        val seeds = listOf(1001L, 2002L, 3003L)
        for (seed in seeds) {
            runChaosScenario(voterCount = 3, seed = seed, rounds = 45)
        }
    }

    @Test
    fun seededChaos_fiveNodeClusters_multipleSeedsPreserveAllNineSafetyInvariants() {
        val seeds = listOf(4004L, 5005L, 6006L)
        for (seed in seeds) {
            runChaosScenario(voterCount = 5, seed = seed, rounds = 45)
        }
    }

    @Test
    fun maxCapacityTwelveNodeCluster_electsLeaderCommitsAndRecoversFromFourNodeCrash() {
        // ظرفیت حداکثری اتاق جمع‌بازی: ۱۲ بازیکن (اکثریت = ۷)
        val cluster = DeterministicRaftCluster.create(
            voterCount = 12,
            timingConfig = RaftTimingConfig(
                heartbeatIntervalMs = 800L,
                minElectionTimeoutMs = 3_000L,
                maxElectionTimeoutMs = 6_000L
            ),
            seed = 1212L
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker

        assertTrue(cluster.runUntil(25_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true })
        val leaderId = cluster.findLeader()!!.nodeId
        assertEquals(7, cluster.clusterConfig.quorumSize)

        // Crash 4 non-leader nodes (8 remain >= quorum 7)
        val toCrash = cluster.clusterConfig.voters.filter { it != leaderId }.take(4)
        toCrash.forEach { cluster.crashNode(it) }

        assertTrue(cluster.proposeToLeader(ActionId("room12-cmd-1"), "اتاق-۱۲-نفره") is ProposalResult.Accepted)
        assertTrue(cluster.runUntil(15_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(ActionId("room12-cmd-1")) }
        })

        // Restart the 4 crashed nodes and verify all 12 converge identically
        toCrash.forEach { cluster.restartNode(it) }
        assertTrue(cluster.runUntil(15_000L) {
            cluster.liveNodesSnapshot().values.all { it.stateMachine.isActionApplied(ActionId("room12-cmd-1")) }
        })
        assertEquals(12, cluster.liveNodesSnapshot().size)
        checker.verify(cluster)
    }

    private fun runChaosScenario(
        voterCount: Int,
        seed: Long,
        rounds: Int
    ) {
        val timing = RaftTimingConfig(
            heartbeatIntervalMs = 600L,
            minElectionTimeoutMs = 2_000L,
            maxElectionTimeoutMs = 3_800L
        )
        val cluster = DeterministicRaftCluster.create(
            voterCount = voterCount,
            timingConfig = timing,
            seed = seed
        )
        val checker = RaftSafetyInvariantChecker()
        cluster.invariantChecker = checker
        val chaosRng = SeededRaftRandom(seed * 31L + 7L)

        cluster.transport.baseDelayMs = 20L
        cluster.transport.maxJitterMs = 60L
        cluster.transport.dropRate = 0.15
        cluster.transport.duplicateRate = 0.20
        cluster.transport.reorderRate = 0.25
        cluster.transport.reorderExtraDelayMaxMs = 150L

        val voters = cluster.clusterConfig.voters.toList()
        val submittedActionIds = mutableListOf<ActionId>()
        var proposalSeq = 0

        for (round in 1..rounds) {
            // Advance simulation time in small deterministic steps
            repeat(8) {
                cluster.step(125L)
            }

            // Occasionally propose a new command or retry a previously submitted ActionId
            val leader = cluster.findLeader()
            if (leader != null) {
                val shouldRetryExisting = submittedActionIds.isNotEmpty() && chaosRng.nextDouble() < 0.30
                val actionId = if (shouldRetryExisting) {
                    val idx = chaosRng.nextLong(0L, submittedActionIds.size.toLong()).toInt()
                    submittedActionIds[idx]
                } else {
                    proposalSeq += 1
                    ActionId("chaos-$seed-cmd-$proposalSeq").also { submittedActionIds += it }
                }
                cluster.proposeToLeader(actionId, "پیشنهاد-$seed-$round")
            }

            // Inject deterministic network/node faults
            val roll = chaosRng.nextDouble()
            when {
                roll < 0.22 -> {
                    // Crash a random live node if at least 2 live nodes remain
                    val liveVoters = voters.filter { !cluster.isCrashed(it) }
                    if (liveVoters.size > 2) {
                        val victim = liveVoters[chaosRng.nextLong(0L, liveVoters.size.toLong()).toInt()]
                        cluster.crashNode(victim)
                    }
                }
                roll < 0.48 -> {
                    // Restart a random crashed node
                    val crashed = voters.filter { cluster.isCrashed(it) }
                    if (crashed.isNotEmpty()) {
                        val target = crashed[chaosRng.nextLong(0L, crashed.size.toLong()).toInt()]
                        cluster.restartNode(target)
                    }
                }
                roll < 0.68 -> {
                    // Partition cluster into minority vs majority
                    cluster.transport.healAll()
                    val minoritySize = voterCount / 2
                    val shuffled = mutableListOf<RaftNodeId>().apply { addAll(voters) }
                    // Deterministic Fisher-Yates shuffle using chaosRng
                    for (i in shuffled.lastIndex downTo 1) {
                        val j = chaosRng.nextLong(0L, (i + 1).toLong()).toInt()
                        val tmp = shuffled[i]
                        shuffled[i] = shuffled[j]
                        shuffled[j] = tmp
                    }
                    val groupA = shuffled.take(minoritySize).toSet()
                    val groupB = shuffled.drop(minoritySize).toSet()
                    cluster.transport.partition(groupA, groupB)
                }
                roll < 0.80 -> {
                    // Directed asymmetric link block
                    val a = voters[chaosRng.nextLong(0L, voters.size.toLong()).toInt()]
                    val b = voters[chaosRng.nextLong(0L, voters.size.toLong()).toInt()]
                    if (a != b) {
                        cluster.transport.blockLink(a, b)
                    }
                }
                else -> {
                    // Heal network links so liveness can progress
                    cluster.transport.healAll()
                }
            }

            checker.verify(cluster)
        }

        // Heal all faults, restart all crashed nodes, and verify convergence & post-heal liveness
        cluster.transport.healAll()
        cluster.transport.resetFaultRates()
        cluster.transport.baseDelayMs = 10L
        for (v in voters) {
            if (cluster.isCrashed(v)) {
                cluster.restartNode(v)
            }
        }

        assertTrue(
            "Seed $seed failed to elect a stable leader after healing",
            cluster.runUntil(25_000L) { cluster.findLeader()?.noOpCommittedInCurrentTerm == true }
        )

        val finalAction = ActionId("chaos-$seed-final-liveness")
        val finalRes = cluster.proposeToLeader(finalAction, "پایان-آشوب-$seed")
        assertTrue("Seed $seed final liveness proposal failed: $finalRes", finalRes is ProposalResult.Accepted)

        assertTrue(
            "Seed $seed nodes did not converge after healing",
            cluster.runUntil(20_000L) {
                cluster.liveNodesSnapshot().values.all {
                    it.stateMachine.isActionApplied(finalAction)
                }
            }
        )

        val stableLeader = cluster.findLeader()
        assertNotNull(stableLeader)
        val expectedCommands = stableLeader!!.stateMachine.executedCommandsSnapshot()
        for (node in cluster.liveNodesSnapshot().values) {
            assertEquals(
                "Seed $seed state machine divergence on ${node.nodeId.value}",
                expectedCommands,
                node.stateMachine.executedCommandsSnapshot()
            )
        }
        assertTrue(checker.totalChecksPerformed > 100L)
        checker.verify(cluster)
    }
}
