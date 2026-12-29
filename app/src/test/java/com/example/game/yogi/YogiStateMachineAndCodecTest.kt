package com.example.game.yogi

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameBinaryWriter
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

class YogiStateMachineAndCodecTest {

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
            roomId = RoomId("room-yg-unit"),
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = list.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

    private fun completeTurnDrawAndAdopt(
        sm: YogiStateMachine,
        ctx: GameSessionContext,
        nowMs: Long,
        prefix: String
    ): Long {
        val actor = requireNotNull(sm.state.currentTurnPlayerId)
        val drawOutcome = sm.applyCommand(
            ctx,
            ActionId("$prefix-draw"),
            YogiCommand.DrawConstraintCard(actor, sm.state.turnSequenceNumber, nowMs)
        )
        assertTrue("Expected draw Applied, got $drawOutcome", drawOutcome is GameTransitionOutcome.Applied)
        val adoptOutcome = sm.applyCommand(
            ctx,
            ActionId("$prefix-adopt"),
            YogiCommand.ConfirmPoseAdopted(actor, sm.state.turnSequenceNumber, nowMs + 250L)
        )
        assertTrue("Expected adopt Applied, got $adoptOutcome", adoptOutcome is GameTransitionOutcome.Applied)
        return nowMs + 500L
    }

    @Test
    fun catalogConfigAndPhysicalCardFilter_enforceBoundsAndZeroLeakWhenDisabled() {
        assertTrue(YogiCardCatalog.ALL_CURATED_CARDS.size >= 50)
        assertTrue(YogiCardCatalog.GREEN_CARDS.size >= 26)
        assertTrue(YogiCardCatalog.ORANGE_BODY_CARDS.size >= 14)
        assertTrue(YogiCardCatalog.ORANGE_PHYSICAL_CARDS.size >= 10)
        assertEquals(
            YogiCardCatalog.ALL_CURATED_CARDS.size,
            YogiCardCatalog.ALL_CURATED_CARDS.map { it.id }.distinct().size
        )
        assertEquals(
            YogiCardCatalog.ALL_CURATED_CARDS.size,
            YogiCardCatalog.ALL_CURATED_CARDS.map { it.titleFa }.distinct().size
        )
        assertTrue(YogiCardCatalog.GREEN_CARDS.none { it.requiresPhysicalCard })
        assertTrue(YogiCardCatalog.ORANGE_BODY_CARDS.none { it.requiresPhysicalCard })
        assertTrue(YogiCardCatalog.ORANGE_PHYSICAL_CARDS.all { it.requiresPhysicalCard })

        val customMixed = listOf(
            YogiCustomCardSpec("یک دست روی زانوی راست", YogiCardColor.GREEN, requiresPhysicalCard = false),
            YogiCustomCardSpec("کاغذ روی پیشانی", YogiCardColor.ORANGE, requiresPhysicalCard = true)
        )
        val phoneOnlyDeck = YogiCardCatalog.resolveDeck(
            includePhysicalCardChallenges = false,
            customCards = customMixed
        )
        assertTrue(phoneOnlyDeck.none { it.requiresPhysicalCard })
        assertEquals(
            YogiCardCatalog.GREEN_CARDS.size + YogiCardCatalog.ORANGE_BODY_CARDS.size + 1,
            phoneOnlyDeck.size
        )

        val fullDeck = YogiCardCatalog.resolveDeck(
            includePhysicalCardChallenges = true,
            customCards = customMixed
        )
        assertTrue(fullDeck.any { it.requiresPhysicalCard && !it.isCustom })
        assertTrue(fullDeck.any { it.requiresPhysicalCard && it.isCustom })
        assertEquals(YogiCardCatalog.ALL_CURATED_CARDS.size + 2, fullDeck.size)

        // Validation bounds
        assertTrue(YogiConfig().validate(2) is ConfigValidationResult.Valid)
        assertTrue(YogiConfig().validate(12) is ConfigValidationResult.Valid)
        assertTrue(YogiConfig().validate(1) is ConfigValidationResult.Invalid)
        assertTrue(YogiConfig().validate(13) is ConfigValidationResult.Invalid)
        assertTrue(YogiConfig(livesPerPlayer = 0).validate(3) is ConfigValidationResult.Invalid)
        assertTrue(YogiConfig(livesPerPlayer = 4).validate(3) is ConfigValidationResult.Invalid)
        assertTrue(YogiConfig(poseAdoptTimerSeconds = 7).validate(3) is ConfigValidationResult.Invalid)
        assertTrue(
            YogiConfig(customCards = (1..16).map { YogiCustomCardSpec("کارت $it") }).validate(3)
                is ConfigValidationResult.Invalid
        )
        assertTrue(
            YogiConfig(customCards = (1..15).map { YogiCustomCardSpec("کارت $it") }).validate(3)
                is ConfigValidationResult.Valid
        )

        val roundTrip = YogiConfig(
            mode = YogiMode.PARTY_LIVES,
            includePhysicalCardChallenges = true,
            livesPerPlayer = 3,
            poseAdoptTimerSeconds = 20,
            customCards = customMixed
        )
        val decoded = YogiConfig.fromRawConfigMap(roundTrip.toRawConfigMap()).getOrThrow()
        assertEquals(roundTrip, decoded)
    }

    @Test
    fun binaryCodec_jbygRoundTripsAll8CommandsAndRejectsCorruptFrames() {
        val commands = listOf(
            YogiCommand.DrawConstraintCard(p1, 0L, 1_000L),
            YogiCommand.ConfirmPoseAdopted(p1, 1L, 1_500L),
            YogiCommand.ForfeitPose(p2, 2L, 2_000L),
            YogiCommand.ExpirePoseTimer(3L, 17_000L),
            YogiCommand.ReportViolation(p3, p2, 18_000L),
            YogiCommand.ConfirmViolation(p1, 4L, 18_500L),
            YogiCommand.DismissViolation(p2, 5L, 19_000L),
            YogiCommand.DeclareSharedTieVictory(p1, 6L, 25_000L)
        )

        for (cmd in commands) {
            val bytes = YogiBinaryCodec.encodePayload(cmd)
            assertEquals('J'.code.toByte(), bytes[0])
            assertEquals('B'.code.toByte(), bytes[1])
            assertEquals('Y'.code.toByte(), bytes[2])
            assertEquals('G'.code.toByte(), bytes[3])
            assertEquals(cmd, YogiBinaryCodec.decodePayload(bytes))

            val withTrailing = bytes + byteArrayOf(0x01)
            var trailingFailed = false
            try {
                YogiBinaryCodec.decodePayload(withTrailing)
            } catch (_: PayloadEnvelopeCodecException) {
                trailingFailed = true
            }
            assertTrue("Trailing byte must fail decoding", trailingFailed)
        }

        val blankPlayerFrame = GameBinaryWriter().apply {
            writeInt(YogiBinaryCodec.MAGIC)
            writeInt(YogiBinaryCodec.schemaVersion)
            writeByte(1)
            writeString("   ")
            writeLong(0L)
            writeLong(100L)
        }.toByteArray()

        val corruptFrames = listOf(
            ByteArray(5),
            byteArrayOf(0x4A, 0x42, 0x4B, 0x48, 0, 0, 0, 1, 1), // JBKH instead of JBYG
            byteArrayOf(0x4A, 0x42, 0x59, 0x47, 0, 0, 0, 2, 1), // bad version
            byteArrayOf(0x4A, 0x42, 0x59, 0x47, 0, 0, 0, 1, 99), // unknown type
            blankPlayerFrame
        )
        for (bad in corruptFrames) {
            var failed = false
            try {
                YogiBinaryCodec.decodePayload(bad)
            } catch (_: PayloadEnvelopeCodecException) {
                failed = true
            }
            assertTrue("Corrupt frame must throw PayloadEnvelopeCodecException", failed)
        }
    }

    @Test
    fun classicElimination_deterministicShuffleStacksConstraintsAndCrownsLastSurvivor() {
        val list = participantsList("p1", "p2", "p3")
        val ctx = contextFor(list)
        val seed = ByteArray(32) { (it * 11 + 5).toByte() }
        val config = YogiConfig(
            mode = YogiMode.CLASSIC_ELIMINATION,
            includePhysicalCardChallenges = false,
            livesPerPlayer = 1,
            poseAdoptTimerSeconds = 15
        )

        val smA = YogiStateMachine(config, list, seed)
        val smB = YogiStateMachine(config, list, seed.copyOf())
        assertEquals(smA.state, smB.state)
        assertEquals(YogiPhase.TURN_DRAW, smA.state.phase)
        assertTrue(smA.state.deckRemaining.none { it.requiresPhysicalCard })

        // Out-of-turn draw and premature report before any constraint exists must reject
        val firstTurn = requireNotNull(smA.state.currentTurnPlayerId)
        val secondPlayer = smA.state.turnOrder[1]
        val wrongDraw = smA.applyCommand(
            ctx,
            ActionId("bad-draw"),
            YogiCommand.DrawConstraintCard(secondPlayer, 0L, 1_000L)
        )
        assertTrue(wrongDraw is GameTransitionOutcome.Rejected)
        val emptyReport = smA.applyCommand(
            ctx,
            ActionId("empty-rep"),
            YogiCommand.ReportViolation(firstTurn, secondPlayer, 1_000L)
        )
        assertTrue(emptyReport is GameTransitionOutcome.Rejected)

        // Play 4 turns so everyone accumulates active constraint stacks
        var t = 1_000L
        repeat(4) { i ->
            t = completeTurnDrawAndAdopt(smA, ctx, t, "turn-$i")
        }
        val targetPlayer = smA.state.turnOrder[0]
        val secondTarget = smA.state.turnOrder[1]
        val survivor = smA.state.turnOrder[2]
        assertEquals(2, smA.state.constraintsFor(targetPlayer).size)
        assertEquals(2, smA.state.maxConstraintsHeldByPlayer[targetPlayer])

        // False alarm violation -> DismissViolation resumes cleanly with zero life loss
        assertTrue(
            smA.applyCommand(
                ctx,
                ActionId("rep-dismiss"),
                YogiCommand.ReportViolation(survivor, targetPlayer, t)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(YogiPhase.VIOLATION_REVIEW, smA.state.phase)
        assertTrue(
            smA.applyCommand(
                ctx,
                ActionId("dismiss-1"),
                YogiCommand.DismissViolation(secondTarget, smA.state.turnSequenceNumber, t + 100L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(YogiPhase.TURN_DRAW, smA.state.phase)
        assertFalse(smA.state.isPlayerEliminated(targetPlayer))
        assertEquals(1, smA.state.livesRemainingByPlayer[targetPlayer])

        // Confirmed violation eliminates targetPlayer; play continues with 2 remaining living players
        t += 500L
        assertTrue(
            smA.applyCommand(
                ctx,
                ActionId("rep-elim-1"),
                YogiCommand.ReportViolation(survivor, targetPlayer, t)
            ) is GameTransitionOutcome.Applied
        )
        assertTrue(
            smA.applyCommand(
                ctx,
                ActionId("conf-elim-1"),
                YogiCommand.ConfirmViolation(survivor, smA.state.turnSequenceNumber, t + 100L)
            ) is GameTransitionOutcome.Applied
        )
        assertFalse(smA.isMatchFinished)
        assertTrue(smA.state.isPlayerEliminated(targetPlayer))
        assertTrue(smA.state.constraintsFor(targetPlayer).isEmpty())
        assertEquals(listOf(targetPlayer), smA.state.eliminatedOrder)

        // Confirmed violation eliminates secondTarget -> survivor wins LAST_SURVIVOR
        t += 500L
        assertTrue(
            smA.applyCommand(
                ctx,
                ActionId("rep-elim-2"),
                YogiCommand.ReportViolation(survivor, secondTarget, t)
            ) is GameTransitionOutcome.Applied
        )
        assertTrue(
            smA.applyCommand(
                ctx,
                ActionId("conf-elim-2"),
                YogiCommand.ConfirmViolation(survivor, smA.state.turnSequenceNumber, t + 100L)
            ) is GameTransitionOutcome.Applied
        )
        assertTrue(smA.isMatchFinished)
        assertEquals(YogiPhase.MATCH_FINISHED, smA.state.phase)
        assertEquals(YogiFinishReason.LAST_SURVIVOR, smA.state.finishReason)
        assertEquals(setOf(survivor), smA.state.winnerPlayerIds)
        val byPid = smA.state.standings.associateBy { it.playerId }
        assertEquals(1, byPid[survivor]?.rank)
        assertEquals(2, byPid[secondTarget]?.rank)
        assertEquals(3, byPid[targetPlayer]?.rank)
    }

    @Test
    fun guruDoubleDrawsTwoCards_andPartyLivesDropsOnlyNewestCardOnViolation() {
        val list = participantsList("p1", "p2", "p3")
        val ctx = contextFor(list)
        val seed = ByteArray(32) { 17 }

        // GURU_DOUBLE draws 2 cards per turn
        val guruSm = YogiStateMachine(
            YogiConfig(mode = YogiMode.GURU_DOUBLE, livesPerPlayer = 1, poseAdoptTimerSeconds = 10),
            list,
            seed
        )
        val firstTurn = requireNotNull(guruSm.state.currentTurnPlayerId)
        val initialDeck = guruSm.state.deckRemaining.size
        guruSm.applyCommand(ctx, ActionId("g-draw"), YogiCommand.DrawConstraintCard(firstTurn, 0L, 1_000L))
        assertEquals(YogiPhase.POSE_ADOPT, guruSm.state.phase)
        assertEquals(2, guruSm.state.pendingDrawnCards.size)
        assertEquals(initialDeck - 2, guruSm.state.deckRemaining.size)
        guruSm.applyCommand(ctx, ActionId("g-adopt"), YogiCommand.ConfirmPoseAdopted(firstTurn, guruSm.state.turnSequenceNumber, 1_400L))
        assertEquals(2, guruSm.state.constraintsFor(firstTurn).size)

        // PARTY_LIVES with 2 lives deducts 1 life & drops ONLY newest constraint on violation
        val partySm = YogiStateMachine(
            YogiConfig(mode = YogiMode.PARTY_LIVES, livesPerPlayer = 2, poseAdoptTimerSeconds = 10),
            list,
            seed
        )
        var t = 1_000L
        repeat(6) { i ->
            t = completeTurnDrawAndAdopt(partySm, ctx, t, "pl-$i")
        }
        val victim = partySm.state.turnOrder[0]
        val stackBefore = partySm.state.constraintsFor(victim)
        assertEquals(2, stackBefore.size)
        val oldestCard = stackBefore.first()

        partySm.applyCommand(ctx, ActionId("pl-rep"), YogiCommand.ReportViolation(partySm.state.turnOrder[1], victim, t))
        partySm.applyCommand(ctx, ActionId("pl-conf"), YogiCommand.ConfirmViolation(partySm.state.turnOrder[2], partySm.state.turnSequenceNumber, t + 100L))
        assertFalse(partySm.isMatchFinished)
        assertFalse(partySm.state.isPlayerEliminated(victim))
        assertEquals(1, partySm.state.livesRemainingByPlayer[victim])
        assertEquals(listOf(oldestCard), partySm.state.constraintsFor(victim))
    }

    @Test
    fun poseTimerExpiry_forfeitPose_suddenDeathSharedVictory_andDisconnectHandling() {
        val list = participantsList("p1", "p2", "p3")
        val ctx = contextFor(list)
        val seed = ByteArray(32) { 42 }
        val sm = YogiStateMachine(
            YogiConfig(mode = YogiMode.CLASSIC_ELIMINATION, poseAdoptTimerSeconds = 10, livesPerPlayer = 2),
            list,
            seed
        )
        val turn0 = requireNotNull(sm.state.currentTurnPlayerId)
        val other = sm.state.turnOrder.first { it != turn0 }

        sm.applyCommand(ctx, ActionId("draw-0"), YogiCommand.DrawConstraintCard(turn0, 0L, 1_000L))
        // Premature timeout rejected
        val tooEarly = sm.applyCommand(ctx, ActionId("to-early"), YogiCommand.ExpirePoseTimer(sm.state.turnSequenceNumber, 10_500L))
        assertTrue(tooEarly is GameTransitionOutcome.Rejected)

        // Exact 10_000ms elapsed triggers TIMER_EXPIRED
        val onTime = sm.applyCommand(ctx, ActionId("to-ok"), YogiCommand.ExpirePoseTimer(sm.state.turnSequenceNumber, 11_000L))
        assertTrue(onTime is GameTransitionOutcome.Applied)
        assertEquals(YogiPhase.VIOLATION_REVIEW, sm.state.phase)
        assertEquals(YogiViolationReason.TIMER_EXPIRED, sm.state.pendingViolation?.reason)

        // Dismiss -> resumes POSE_ADOPT with refreshed logical clock, then ForfeitPose
        sm.applyCommand(ctx, ActionId("dismiss"), YogiCommand.DismissViolation(other, sm.state.turnSequenceNumber, 11_200L))
        assertEquals(YogiPhase.POSE_ADOPT, sm.state.phase)
        assertEquals(11_200L, sm.state.phaseStartedAtLogicalMs)
        sm.applyCommand(ctx, ActionId("forfeit"), YogiCommand.ForfeitPose(turn0, sm.state.turnSequenceNumber, 11_500L))
        assertEquals(YogiPhase.VIOLATION_REVIEW, sm.state.phase)
        assertEquals(YogiViolationReason.SELF_FORFEIT, sm.state.pendingViolation?.reason)
        sm.applyCommand(ctx, ActionId("confirm-forfeit"), YogiCommand.ConfirmViolation(other, sm.state.turnSequenceNumber, 11_700L))
        assertEquals(1, sm.state.livesRemainingByPlayer[turn0])
        assertEquals(YogiPhase.TURN_DRAW, sm.state.phase)

        // Empty the deck via valid turns -> enters SUDDEN_DEATH_HOLD -> DeclareSharedTieVictory
        val sdSm = YogiStateMachine(
            YogiConfig(mode = YogiMode.GURU_DOUBLE, includePhysicalCardChallenges = false, poseAdoptTimerSeconds = 0),
            list,
            seed
        )
        var t = 1_000L
        var safety = 0
        while (sdSm.state.phase != YogiPhase.SUDDEN_DEATH_HOLD && !sdSm.isMatchFinished && safety++ < 60) {
            t = completeTurnDrawAndAdopt(sdSm, ctx, t, "sd-$safety")
        }
        assertEquals(YogiPhase.SUDDEN_DEATH_HOLD, sdSm.state.phase)
        assertTrue(sdSm.state.deckRemaining.isEmpty())

        val living = sdSm.state.livingPlayerIds
        living.forEachIndexed { idx, pid ->
            val sharedOutcome = sdSm.applyCommand(
                ctx,
                ActionId("sd-win-$idx"),
                YogiCommand.DeclareSharedTieVictory(pid, sdSm.state.turnSequenceNumber, t + idx)
            )
            assertTrue(sharedOutcome is GameTransitionOutcome.Applied)
            if (idx < living.lastIndex) {
                assertFalse(sdSm.isMatchFinished)
            }
        }
        assertTrue(sdSm.isMatchFinished)
        assertEquals(YogiFinishReason.SHARED_ENDURANCE_VICTORY, sdSm.state.finishReason)
        assertEquals(3, sdSm.state.winnerPlayerIds.size)

        // Mid-match disconnect/leave handoff + early termination
        val dcSm = YogiStateMachine(YogiConfig(), list, seed)
        val curTurn = requireNotNull(dcSm.state.currentTurnPlayerId)
        assertNotNull(dcSm.onParticipantStatusChanged(ctx, curTurn, ParticipantStatus.LEFT))
        assertFalse(dcSm.isMatchFinished)
        assertNotEquals(curTurn, dcSm.state.currentTurnPlayerId)
        val nextTurn = requireNotNull(dcSm.state.currentTurnPlayerId)
        dcSm.onParticipantStatusChanged(ctx, nextTurn, ParticipantStatus.DISCONNECTED)
        assertFalse(dcSm.isMatchFinished)
        dcSm.onParticipantStatusChanged(ctx, nextTurn, ParticipantStatus.KICKED)
        assertTrue(dcSm.isMatchFinished)

        val earlySm = YogiStateMachine(YogiConfig(), list, seed)
        earlySm.onEarlyTermination(ctx)
        assertTrue(earlySm.isMatchFinished)
        assertTrue(earlySm.state.endedEarly)
        assertEquals(YogiFinishReason.EARLY_TERMINATION, earlySm.state.finishReason)
    }
}
