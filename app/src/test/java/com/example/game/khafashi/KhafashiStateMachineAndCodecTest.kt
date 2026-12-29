package com.example.game.khafashi

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KhafashiStateMachineAndCodecTest {

    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")
    private val p3 = PlayerId("p3")
    private val p4 = PlayerId("p4")

    private fun participantsList(vararg ids: String): List<GameParticipantSnapshot> =
        ids.mapIndexed { idx, id ->
            GameParticipantSnapshot(
                playerId = PlayerId(id),
                displayName = "بازیکن ${idx + 1}",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun contextFor(list: List<GameParticipantSnapshot>): GameSessionContext =
        GameSessionContext(
            roomId = RoomId("room-kh-unit"),
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = list.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

    private fun driveCountingRun(
        sm: KhafashiStateMachine,
        ctx: GameSessionContext,
        baseTimeMs: Long,
        prefix: String
    ): Long {
        var now = baseTimeMs
        for (step in 1..KhafashiConstants.MAX_COUNT_STEP) {
            val actor = requireNotNull(sm.state.currentTurnPlayerId)
            assertEquals(step, sm.state.currentStep)
            val outcome = sm.applyCommand(
                ctx,
                ActionId("$prefix-step-$step"),
                KhafashiCommand.CompleteCountStep(
                    playerId = actor,
                    expectedStep = step,
                    nowLogicalMs = now
                )
            )
            assertTrue("Expected Applied for step $step, got $outcome", outcome is GameTransitionOutcome.Applied)
            now += 150L
        }
        return now
    }

    @Test
    fun catalogAndConfigValidation_enforceAllBoundsAndUnique35Missions() {
        assertTrue(KhafashiMissionCatalog.CATALOG_MISSIONS.size >= 35)
        assertEquals(
            KhafashiMissionCatalog.CATALOG_MISSIONS.size,
            KhafashiMissionCatalog.CATALOG_MISSIONS.map { it.id }.distinct().size
        )
        assertEquals(
            KhafashiMissionCatalog.CATALOG_MISSIONS.size,
            KhafashiMissionCatalog.CATALOG_MISSIONS.map { it.titleFa }.distinct().size
        )

        assertTrue(KhafashiConfig().validate(2) is ConfigValidationResult.Valid)
        assertTrue(KhafashiConfig().validate(12) is ConfigValidationResult.Valid)
        assertTrue(KhafashiConfig().validate(1) is ConfigValidationResult.Invalid)
        assertTrue(KhafashiConfig().validate(13) is ConfigValidationResult.Invalid)
        assertTrue(KhafashiConfig(mistakeLimit = 2).validate(4) is ConfigValidationResult.Invalid)
        assertTrue(KhafashiConfig(mistakeLimit = 6).validate(4) is ConfigValidationResult.Invalid)
        assertTrue(KhafashiConfig(turnTimerSeconds = 10).validate(4) is ConfigValidationResult.Invalid)
        assertTrue(
            KhafashiConfig(customMissions = (1..16).map { "مأموریت $it" }).validate(4)
                is ConfigValidationResult.Invalid
        )
        assertTrue(
            KhafashiConfig(customMissions = (1..15).map { "مأموریت $it" }).validate(4)
                is ConfigValidationResult.Valid
        )

        val roundTrip = KhafashiConfig(
            difficulty = KhafashiDifficulty.MARD_AFKAN,
            scoringMode = KhafashiScoringMode.FRIENDLY,
            mistakeLimit = 5,
            turnTimerSeconds = 5,
            customMissions = listOf("به جای عدد دستت را بالا ببر", "بگو سلام خفاش!")
        )
        val decoded = KhafashiConfig.fromRawConfigMap(roundTrip.toRawConfigMap()).getOrThrow()
        assertEquals(roundTrip, decoded)
    }

    @Test
    fun binaryCodec_jbkhRoundTripsAll7CommandsAndRejectsCorruptFrames() {
        val commands = listOf(
            KhafashiCommand.StartCountingRound(p1, 1_000L),
            KhafashiCommand.CompleteCountStep(p2, 17, 2_300L),
            KhafashiCommand.ReportMistake(p3, p2, 9, KhafashiMistakeReason.PLAYER_ERROR, 3_400L),
            KhafashiCommand.ReportMistake(p1, null, 20, KhafashiMistakeReason.TIMEOUT_EXCEEDED, 4_000L),
            KhafashiCommand.ExpireStepTimer(14, 22L, 5_500L),
            KhafashiCommand.ConfirmMistake(p1, 23L, 6_000L),
            KhafashiCommand.DismissMistake(p2, 24L, 7_000L),
            KhafashiCommand.AcknowledgeNewRule(p4, 3, 8_000L)
        )

        for (cmd in commands) {
            val bytes = KhafashiBinaryCodec.encodePayload(cmd)
            assertEquals('J'.code.toByte(), bytes[0])
            assertEquals('B'.code.toByte(), bytes[1])
            assertEquals('K'.code.toByte(), bytes[2])
            assertEquals('H'.code.toByte(), bytes[3])
            val decoded = KhafashiBinaryCodec.decodePayload(bytes)
            assertEquals(cmd, decoded)

            // Trailing byte check
            val withTrailing = bytes + byteArrayOf(0x7F)
            var trailingFailed = false
            try {
                KhafashiBinaryCodec.decodePayload(withTrailing)
            } catch (_: PayloadEnvelopeCodecException) {
                trailingFailed = true
            }
            assertTrue("Trailing byte must fail decoding", trailingFailed)
        }

        val corruptCases = listOf(
            ByteArray(4),
            byteArrayOf(0x4A, 0x42, 0x43, 0x42, 0, 0, 0, 1, 1), // wrong magic JBCB
            byteArrayOf(0x4A, 0x42, 0x4B, 0x48, 0, 0, 0, 9, 1), // wrong schemaVersion
            byteArrayOf(0x4A, 0x42, 0x4B, 0x48, 0, 0, 0, 1, 99) // unknown type
        )
        for (bad in corruptCases) {
            var failed = false
            try {
                KhafashiBinaryCodec.decodePayload(bad)
            } catch (_: PayloadEnvelopeCodecException) {
                failed = true
            }
            assertTrue("Corrupt frame must throw PayloadEnvelopeCodecException", failed)
        }
    }

    @Test
    fun deterministicSeed_mardAfkan18Missions_coverAll20NumbersWithoutOverlap_andRuleFlipHidesOlderRules() {
        val list = participantsList("p1", "p2", "p3", "p4")
        val ctx = contextFor(list)
        val seed = ByteArray(32) { (it * 7 + 13).toByte() }
        val custom = listOf("مأموریت ویژه خفاشی ۱", "مأموریت ویژه خفاشی ۲")
        val config = KhafashiConfig(
            difficulty = KhafashiDifficulty.MARD_AFKAN,
            scoringMode = KhafashiScoringMode.COMPETITIVE,
            mistakeLimit = 5,
            turnTimerSeconds = 3,
            customMissions = custom
        )

        val smA = KhafashiStateMachine(config, list, seed)
        val smB = KhafashiStateMachine(config, list, seed.copyOf())
        assertEquals(smA.state, smB.state)
        assertEquals(KhafashiPhase.INITIAL_SWAP_PREVIEW, smA.state.phase)
        assertNotEquals(smA.state.swapNumberA, smA.state.swapNumberB)
        assertEquals(18, smA.state.remainingNumberPool.size)
        assertTrue(smA.state.isInitialSwapVisible)
        assertEquals(0, smA.state.faceDownRuleCount)

        var t = 1_000L
        assertTrue(
            smA.applyCommand(ctx, ActionId("s0"), KhafashiCommand.StartCountingRound(p1, t))
                is GameTransitionOutcome.Applied
        )
        t += 100L

        // Complete 18 flawless counting runs to unlock all 18 missions, then survive final run 19
        for (run in 1..18) {
            t = driveCountingRun(smA, ctx, t, "mard-r$run")
            assertEquals(KhafashiPhase.NEW_RULE_REVEAL, smA.state.phase)
            assertEquals(run, smA.state.unlockedMissionsCount)
            assertEquals(run, smA.state.faceDownRuleCount)
            // Memory rule-flip invariant: strictly ONE rule stays visible at a time
            val visibleRules = smA.state.activeRules.filter { it.isLatestVisibleRule }
            assertEquals(1, visibleRules.size)
            assertFalse(smA.state.isInitialSwapVisible)
            assertEquals(run, visibleRules.first().unlockOrder)

            val ackActor = requireNotNull(smA.state.currentTurnPlayerId)
            assertTrue(
                smA.applyCommand(
                    ctx,
                    ActionId("ack-$run"),
                    KhafashiCommand.AcknowledgeNewRule(ackActor, smA.state.completedRunsCount, t)
                ) is GameTransitionOutcome.Applied
            )
            t += 100L
        }

        // Verify all 20 numbers 1..20 are uniquely covered by initial swap (2) + unlocked missions (18)
        val coveredNumbers = smA.state.activeRules.map { it.targetNumber }.toSet()
        assertEquals((1..20).toSet(), coveredNumbers)
        assertEquals(20, smA.state.activeRules.size)

        // Final run #19 completes with 0 pool remaining -> ALL_MISSIONS_COMPLETED
        driveCountingRun(smA, ctx, t, "mard-final")
        assertTrue(smA.isMatchFinished)
        assertEquals(KhafashiPhase.MATCH_FINISHED, smA.state.phase)
        assertEquals(KhafashiFinishReason.ALL_MISSIONS_COMPLETED, smA.state.finishReason)
    }

    @Test
    fun countingGuards_rejectOutOfTurnAndDoubleTapStep() {
        val list = participantsList("p1", "p2")
        val ctx = contextFor(list)
        val sm = KhafashiStateMachine(KhafashiConfig(), list, ByteArray(32) { 5 })
        sm.applyCommand(ctx, ActionId("start"), KhafashiCommand.StartCountingRound(p1, 1_000L))

        val turnPlayer = requireNotNull(sm.state.currentTurnPlayerId)
        val otherPlayer = if (turnPlayer == p1) p2 else p1

        val wrongTurn = sm.applyCommand(
            ctx,
            ActionId("bad-turn"),
            KhafashiCommand.CompleteCountStep(otherPlayer, 1, 1_100L)
        )
        assertTrue(wrongTurn is GameTransitionOutcome.Rejected)
        assertEquals("NOT_YOUR_TURN", (wrongTurn as GameTransitionOutcome.Rejected).reason)

        val staleStep = sm.applyCommand(
            ctx,
            ActionId("bad-step"),
            KhafashiCommand.CompleteCountStep(turnPlayer, 2, 1_100L)
        )
        assertTrue(staleStep is GameTransitionOutcome.Rejected)
        assertEquals("STALE_OR_DUPLICATE_STEP", (staleStep as GameTransitionOutcome.Rejected).reason)

        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("ok-1"),
                KhafashiCommand.CompleteCountStep(turnPlayer, 1, 1_200L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(2, sm.state.currentStep)
        assertEquals(otherPlayer, sm.state.currentTurnPlayerId)
    }

    @Test
    fun mistakeRefereeing_andTimeout_coverDismissConfirmAndFriendlyVsCompetitiveEndings() {
        val list = participantsList("p1", "p2", "p3")
        val ctx = contextFor(list)
        val seed = ByteArray(32) { 9 }
        val friendlyConfig = KhafashiConfig(
            difficulty = KhafashiDifficulty.BACHE_SHODI,
            scoringMode = KhafashiScoringMode.FRIENDLY,
            mistakeLimit = 3,
            turnTimerSeconds = 3
        )
        val sm = KhafashiStateMachine(friendlyConfig, list, seed)
        sm.applyCommand(ctx, ActionId("start"), KhafashiCommand.StartCountingRound(p1, 1_000L))

        var t = driveCountingRun(sm, ctx, 1_200L, "r1")
        assertEquals(1, sm.state.unlockedMissionsCount)
        val rule1 = sm.state.unlockedMissionRules.first()
        sm.applyCommand(
            ctx,
            ActionId("ack1"),
            KhafashiCommand.AcknowledgeNewRule(p1, sm.state.completedRunsCount, t)
        )
        t += 100L

        // Advance up to the newly unlocked target number if > 1, then verify expectedRuleForStep + timeout/dismiss
        val targetStep = rule1.targetNumber
        while (sm.state.currentStep < targetStep) {
            val turn = requireNotNull(sm.state.currentTurnPlayerId)
            sm.applyCommand(ctx, ActionId("adv-${sm.state.currentStep}"), KhafashiCommand.CompleteCountStep(turn, sm.state.currentStep, t))
            t += 100L
        }

        // Before timer reaches 3000ms, ExpireStepTimer must reject
        val tooEarly = sm.applyCommand(
            ctx,
            ActionId("to-early"),
            KhafashiCommand.ExpireStepTimer(sm.state.currentStep, sm.state.turnSequenceNumber, t + 1_000L)
        )
        assertTrue(tooEarly is GameTransitionOutcome.Rejected)

        // Advance >= 3000ms from turnStartedAtLogicalMs -> MISTAKE_REVIEW with TIMEOUT_EXCEEDED
        val timeoutAt = requireNotNull(sm.state.turnStartedAtLogicalMs) + 3_000L
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("to-valid"),
                KhafashiCommand.ExpireStepTimer(sm.state.currentStep, sm.state.turnSequenceNumber, timeoutAt)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(KhafashiPhase.MISTAKE_REVIEW, sm.state.phase)
        assertEquals(KhafashiMistakeReason.TIMEOUT_EXCEEDED, sm.state.pendingMistake?.reason)
        val expectation = sm.state.expectedRuleForStep(targetStep)
        assertTrue(expectation is KhafashiStepExpectation.MissionRule)
        assertEquals(rule1.mission, (expectation as KhafashiStepExpectation.MissionRule).mission)

        // Dismiss -> resumes at same step with no penalty added (use a non-accused judge)
        val timeoutJudge = listOf(p1, p2, p3).first { it != sm.state.pendingMistake?.accusedPlayerId }
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("dismiss"),
                KhafashiCommand.DismissMistake(timeoutJudge, sm.state.turnSequenceNumber, timeoutAt + 200L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(KhafashiPhase.COUNTING, sm.state.phase)
        assertEquals(targetStep, sm.state.currentStep)
        assertEquals(0, sm.state.mistakesByPlayer.values.sum())

        // Now accuse p2 three times and confirm each mistake -> FRIENDLY sole loser p2, p1 & p3 rank 1!
        var mTime = timeoutAt + 500L
        for (m in 1..3) {
            assertTrue(
                sm.applyCommand(
                    ctx,
                    ActionId("rep-$m"),
                    KhafashiCommand.ReportMistake(p1, p2, sm.state.currentStep, KhafashiMistakeReason.PLAYER_ERROR, mTime)
                ) is GameTransitionOutcome.Applied
            )
            assertTrue(
                sm.applyCommand(
                    ctx,
                    ActionId("conf-$m"),
                    KhafashiCommand.ConfirmMistake(p3, sm.state.turnSequenceNumber, mTime + 200L)
                ) is GameTransitionOutcome.Applied
            )
            mTime += 500L
            if (m < 3) {
                // Mistake confirmed restarts at step 1 with accused player p2, unlocking NO new mission
                assertEquals(KhafashiPhase.COUNTING, sm.state.phase)
                assertEquals(1, sm.state.currentStep)
                assertEquals(p2, sm.state.currentTurnPlayerId)
                assertEquals(1, sm.state.unlockedMissionsCount)
            }
        }
        assertTrue(sm.isMatchFinished)
        assertEquals(KhafashiFinishReason.MISTAKE_LIMIT_REACHED, sm.state.finishReason)
        assertEquals(p2, sm.state.soleLoserPlayerId)
        val byPlayer = sm.state.standings.associateBy { it.playerId }
        assertEquals(1, byPlayer[p1]?.rank)
        assertEquals(1, byPlayer[p3]?.rank)
        assertEquals(3, byPlayer[p2]?.rank)

        // Check COMPETITIVE mode ties & competition ranking (1, 1, 3)
        val compSm = KhafashiStateMachine(
            friendlyConfig.copy(scoringMode = KhafashiScoringMode.COMPETITIVE, mistakeLimit = 3),
            list,
            seed
        )
        compSm.applyCommand(ctx, ActionId("c-start"), KhafashiCommand.StartCountingRound(p1, 1_000L))
        var cTime = 1_200L
        // Give p3 one mistake and p2 three mistakes -> p1 (0) rank 1, p3 (1) rank 2, p2 (3) rank 3
        compSm.applyCommand(ctx, ActionId("c-r0"), KhafashiCommand.ReportMistake(p1, p3, 1, KhafashiMistakeReason.PLAYER_ERROR, cTime))
        compSm.applyCommand(ctx, ActionId("c-c0"), KhafashiCommand.ConfirmMistake(p1, compSm.state.turnSequenceNumber, cTime + 100L))
        cTime += 300L
        for (i in 1..3) {
            compSm.applyCommand(ctx, ActionId("c-r$i"), KhafashiCommand.ReportMistake(p1, p2, 1, KhafashiMistakeReason.PLAYER_ERROR, cTime))
            compSm.applyCommand(ctx, ActionId("c-c$i"), KhafashiCommand.ConfirmMistake(p1, compSm.state.turnSequenceNumber, cTime + 100L))
            cTime += 300L
        }
        assertTrue(compSm.isMatchFinished)
        assertNull(compSm.state.soleLoserPlayerId)
        val compByPlayer = compSm.state.standings.associateBy { it.playerId }
        assertEquals(1, compByPlayer[p1]?.rank)
        assertEquals(2, compByPlayer[p3]?.rank)
        assertEquals(3, compByPlayer[p2]?.rank)
    }

    @Test
    fun midMatchDisconnectAndEarlyTermination_handoffTurnCleanlyAndFinishWhenUnderTwoRemain() {
        val list = participantsList("p1", "p2", "p3")
        val ctx = contextFor(list)
        val sm = KhafashiStateMachine(KhafashiConfig(), list, ByteArray(32) { 21 })
        sm.applyCommand(ctx, ActionId("start"), KhafashiCommand.StartCountingRound(p1, 1_000L))

        val firstTurn = requireNotNull(sm.state.currentTurnPlayerId)
        val handoff = sm.onParticipantStatusChanged(ctx, firstTurn, ParticipantStatus.LEFT)
        assertNotNull(handoff)
        assertFalse(sm.isMatchFinished)
        assertNotEquals(firstTurn, sm.state.currentTurnPlayerId)

        val secondTurn = requireNotNull(sm.state.currentTurnPlayerId)
        sm.onParticipantStatusChanged(ctx, secondTurn, ParticipantStatus.DISCONNECTED)
        assertFalse(sm.isMatchFinished)
        sm.onParticipantStatusChanged(ctx, secondTurn, ParticipantStatus.KICKED)
        assertTrue(sm.isMatchFinished)
        assertEquals(KhafashiFinishReason.INSUFFICIENT_ACTIVE_PLAYERS, sm.state.finishReason)

        val smEarly = KhafashiStateMachine(KhafashiConfig(), list, ByteArray(32) { 22 })
        smEarly.onEarlyTermination(ctx)
        assertTrue(smEarly.isMatchFinished)
        assertTrue(smEarly.state.endedEarly)
        assertEquals(KhafashiFinishReason.EARLY_TERMINATION, smEarly.state.finishReason)
    }
}
