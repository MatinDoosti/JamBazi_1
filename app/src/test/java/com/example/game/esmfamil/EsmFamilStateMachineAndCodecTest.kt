package com.example.game.esmfamil

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.gameapi.PluginVerificationResult
import com.example.core.gameapi.PluginVerifier
import com.example.game.core.GameCommandWireCodec
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.LocalPrivateDraftController
import com.example.game.core.LocalPrivateDraftStage
import com.example.game.core.OpenInformationNoOpSealerHook
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodec
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class EsmFamilStateMachineAndCodecTest {

    private val roomId = RoomId("room-esmfamil-unit")

    private fun fourParticipants(): List<GameParticipantSnapshot> = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "علی", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "سارا", 2L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p3"), "رضا", 3L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p4"), "مریم", 4L, ParticipantStatus.ACTIVE)
    )

    private fun ctx(
        participants: List<GameParticipantSnapshot>,
        mode: RoomGovernanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
        host: PlayerId? = null,
        logIndex: Long = 10L
    ): GameSessionContext = GameSessionContext(
        roomId = roomId,
        governanceMode = mode,
        humanHostPlayerId = host,
        participants = participants.associateBy { it.playerId },
        logIndex = logIndex,
        logTerm = 1L
    )

    @Test
    fun pluginVerification_passesForAllPlayerCounts2To12AndValidatesCustomCategories() {
        val plugin = EsmFamilGamePlugin()
        assertEquals(PluginVerificationResult.Valid, PluginVerifier().verify(plugin))
        assertEquals("esm_famil", plugin.descriptor.gameId)
        assertEquals(2, plugin.descriptor.minPlayers)
        assertEquals(12, plugin.descriptor.maxPlayers)
        assertFalse(plugin.descriptor.supportsHiddenState)
        assertFalse(plugin.descriptor.requiresPrivateSealing)
        assertTrue(plugin.descriptor.supportsLocalPrivateDrafts)
        assertFalse(plugin.hiddenStateSealerHook.isSealingEnabled)

        // Category add, edit, reorder, remove
        val customized = EsmFamilConfig(
            categories = listOf("اسم", "شهر", "میوه"),
            totalRounds = 3,
            stopThreshold = 2,
            roundTimeLimitMs = 90_000L
        )
            .withAddedCategory("کتاب")
            .withEditedCategory(1, "شهر یا روستا")
            .withReorderedCategory(3, 0)
            .withRemovedCategory(2)
        assertEquals(listOf("کتاب", "اسم", "میوه"), customized.categories)
        assertEquals(ConfigValidationResult.Valid, plugin.validateConfig(customized.toRawConfigMap(), playerCount = 4))

        // Invalid: stopThreshold > playerCount
        val tooHighStop = customized.copy(stopThreshold = 5)
        assertTrue(plugin.validateConfig(tooHighStop.toRawConfigMap(), playerCount = 4) is ConfigValidationResult.Invalid)

        // Invalid: blank or duplicate normalized category (Arabic vs Persian ی)
        val dupCat = EsmFamilConfig(categories = listOf("میوه", "ميوه"))
        assertTrue(plugin.validateConfig(dupCat.toRawConfigMap(), playerCount = 3) is ConfigValidationResult.Invalid)
        val blankCat = EsmFamilConfig(categories = listOf("اسم", "   "))
        assertTrue(plugin.validateConfig(blankCat.toRawConfigMap(), playerCount = 3) is ConfigValidationResult.Invalid)
    }

    @Test
    fun binaryCodec_roundTripsAllCommandsAndRejectsCorruptionUnknownVersionAndTrailingBytes() {
        val commands: List<EsmFamilCommand> = listOf(
            EsmFamilCommand.StartRound(roundIndex = 1, nowLogicalMs = 1_000L),
            EsmFamilCommand.PressStop(
                playerId = PlayerId("p1"),
                roundIndex = 1,
                answersSnapshot = mapOf("اسم" to "آرش", "شهر" to "اهواز"),
                nowLogicalMs = 15_000L
            ),
            EsmFamilCommand.SubmitLockFlushAnswers(
                playerId = PlayerId("p2"),
                roundIndex = 1,
                answersSnapshot = mapOf("اسم" to "امیر", "شهر" to "اصفهان"),
                nowLogicalMs = 16_000L
            ),
            EsmFamilCommand.ExpireRoundTimer(roundIndex = 1, nowLogicalMs = 91_000L),
            EsmFamilCommand.ExpireLockFlushGrace(roundIndex = 1, nowLogicalMs = 20_500L),
            EsmFamilCommand.SetWordScore(
                actorPlayerId = PlayerId("p1"),
                roundIndex = 1,
                targetPlayerId = PlayerId("p2"),
                category = "شهر",
                score = 10
            ),
            EsmFamilCommand.ApproveRoundScores(playerId = PlayerId("p3"), roundIndex = 1),
            EsmFamilCommand.AdvanceAfterRoundResults(
                actorPlayerId = PlayerId("p1"),
                roundIndex = 1,
                nowLogicalMs = 30_000L
            )
        )

        for (cmd in commands) {
            val env = EsmFamilBinaryCodec.encodeToEnvelope(cmd)
            val wire = PayloadEnvelopeCodec.encode(env)
            val decodedEnv = PayloadEnvelopeCodec.decode(wire)
            val decoded = EsmFamilBinaryCodec.decodeFromEnvelope(decodedEnv)
            assertEquals(cmd, decoded)
        }

        // Reject truncated payload
        val samplePayload = EsmFamilBinaryCodec.encodePayload(commands[1])
        try {
            EsmFamilBinaryCodec.decodePayload(samplePayload.copyOf(5))
            fail("Must reject truncated payload")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }

        // Reject unknown schema version
        val badVersion = samplePayload.copyOf()
        badVersion[7] = 99
        try {
            EsmFamilBinaryCodec.decodePayload(badVersion)
            fail("Must reject unknown schema version")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }

        // Reject trailing garbage byte
        val trailing = samplePayload + byteArrayOf(0x7F)
        try {
            EsmFamilBinaryCodec.decodePayload(trailing)
            fail("Must reject trailing bytes")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }

        // Reject cross-game envelope routing mismatch
        val foreignWire = GameCommandWireCodec.wrap("uno", byteArrayOf(1, 2, 3))
        val foreignEnv = VersionedPayloadEnvelope(1, VersionedPayloadEnvelope.CONTENT_TYPE_GAME_COMMAND, foreignWire)
        try {
            EsmFamilBinaryCodec.decodeFromEnvelope(foreignEnv)
            fail("Must reject command envelope for another gameId")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }
    }

    @Test
    fun hiddenStateForwardBoundary_hpkeSealsAndOpensForIntendedRecipientAndRejectsWrongRecipient() {
        val hpkeHook = HpkeHiddenStateSealerHook()
        assertTrue(hpkeHook.isSealingEnabled)

        val aliceKeys = PrivatePayloadSealer.generateRecipientKeyPair()
        val bobKeys = PrivatePayloadSealer.generateRecipientKeyPair()
        val secretRole = "SPY_LOCATION:بازار بزرگ".toByteArray(Charsets.UTF_8)

        val sealed = hpkeHook.sealForPlayer(
            roomId = roomId,
            gameId = "spy",
            purpose = "round-1-role",
            recipientPeerId = PeerId("alice"),
            recipientPublicKeysetBytes = aliceKeys.exportPublicKeysetBytes(),
            plaintext = secretRole
        ).getOrThrow()

        val opened = hpkeHook.openForPlayer(roomId, sealed, aliceKeys).getOrThrow()
        assertArrayEquals(secretRole, opened)

        // Wrong recipient key pair fails closed
        assertTrue(hpkeHook.openForPlayer(roomId, sealed, bobKeys).isFailure)
        // Wrong roomId fails closed
        assertTrue(hpkeHook.openForPlayer(RoomId("other-room"), sealed, aliceKeys).isFailure)

        // Open-information NoOp hook fails closed if misused
        assertTrue(
            OpenInformationNoOpSealerHook.sealForPlayer(
                roomId = roomId,
                gameId = EsmFamilConstants.GAME_ID,
                purpose = "test",
                recipientPeerId = PeerId("alice"),
                recipientPublicKeysetBytes = aliceKeys.exportPublicKeysetBytes(),
                plaintext = secretRole
            ).isFailure
        )
    }

    @Test
    fun localPrivateDraftLifecycle_enforcesFourStagesAndBlocksEditsAfterLock() {
        val draft = LocalPrivateDraftController(PlayerId("p1"))
        assertEquals(LocalPrivateDraftStage.CLEARED, draft.snapshot().stage)

        // Stage 1: LOCAL_TYPING
        draft.beginRoundDraft(roundIndex = 1, categories = listOf("اسم", "شهر"))
        assertEquals(LocalPrivateDraftStage.LOCAL_TYPING, draft.snapshot().stage)
        assertTrue(draft.updateAnswer("اسم", "آرش"))
        assertTrue(draft.updateAnswer("شهر", "اصفهان"))
        assertFalse(draft.updateAnswer("ستون_نامعتبر", "تست"))

        // Stage 2: LOCK_FLUSHING
        val flushed = draft.lockForFlush(roundIndex = 1)
        assertNotNull(flushed)
        assertEquals("آرش", flushed!!["اسم"])
        assertEquals(LocalPrivateDraftStage.LOCK_FLUSHING, draft.snapshot().stage)
        // Edits after lock are strictly blocked
        assertFalse(draft.updateAnswer("اسم", "تقلب"))
        assertEquals("آرش", draft.snapshot().entries["اسم"])

        // Stage 3: COMMITTED_REVEALED
        assertTrue(draft.markCommittedRevealed(roundIndex = 1))
        assertEquals(LocalPrivateDraftStage.COMMITTED_REVEALED, draft.snapshot().stage)
        assertFalse(draft.updateAnswer("شهر", "تهران"))

        // Stage 4: CLEARED
        draft.clearDraft()
        assertEquals(LocalPrivateDraftStage.CLEARED, draft.snapshot().stage)
        assertTrue(draft.snapshot().entries.isEmpty())
    }

    @Test
    fun fourPlayersStopThreshold2_locksSimultaneouslyRejectsDuplicatesAndRejectsInvalidScores() {
        val players = fourParticipants()
        val config = EsmFamilConfig(
            categories = listOf("اسم", "شهر"),
            totalRounds = 2,
            stopThreshold = 2,
            roundTimeLimitMs = 60_000L,
            lockFlushGraceMs = 5_000L
        )
        val sm = EsmFamilStateMachine(
            config = config,
            initialParticipants = players,
            matchSeed = "deterministic-seed-4p".toByteArray()
        )
        val c = ctx(players, RoomGovernanceMode.HOSTLESS_READY_LOCK)

        assertTrue(sm.applyCommand(c, ActionId("a1"), EsmFamilCommand.StartRound(1, 10_000L)) is GameTransitionOutcome.Applied)
        assertEquals(EsmFamilRoundPhase.WRITING, sm.state.phase)
        val letter1 = sm.state.currentRound!!.letter

        // 1st STOP keeps WRITING open
        val s1 = sm.applyCommand(
            c,
            ActionId("a2"),
            EsmFamilCommand.PressStop(PlayerId("p1"), 1, mapOf("اسم" to "${letter1}لف", "شهر" to "${letter1}باد"), 20_000L)
        )
        assertTrue(s1 is GameTransitionOutcome.Applied)
        assertEquals(EsmFamilRoundPhase.WRITING, sm.state.phase)
        assertEquals(setOf(PlayerId("p1")), sm.state.currentRound!!.stopVotes)

        // Duplicate STOP from p1 (different ActionId) is rejected and does not increment stopVotes
        val dupStop = sm.applyCommand(
            c,
            ActionId("a3-dup"),
            EsmFamilCommand.PressStop(PlayerId("p1"), 1, mapOf("اسم" to "تغییر"), 21_000L)
        )
        assertTrue(dupStop is GameTransitionOutcome.Rejected)
        assertEquals(EsmFamilRoundPhase.WRITING, sm.state.phase)
        assertEquals(1, sm.state.currentRound!!.stopVotes.size)

        // 2nd STOP from p2 simultaneously locks the round into LOCKED_COLLECTING
        val s2 = sm.applyCommand(
            c,
            ActionId("a4"),
            EsmFamilCommand.PressStop(PlayerId("p2"), 1, mapOf("اسم" to "${letter1}لف", "شهر" to ""), 22_000L)
        )
        assertTrue(s2 is GameTransitionOutcome.Applied)
        assertEquals(EsmFamilRoundPhase.LOCKED_COLLECTING, sm.state.phase)

        // Further PressStop after lock is rejected
        val lateStop = sm.applyCommand(
            c,
            ActionId("a5-late"),
            EsmFamilCommand.PressStop(PlayerId("p3"), 1, mapOf("اسم" to "${letter1}ن"), 23_000L)
        )
        assertTrue(lateStop is GameTransitionOutcome.Rejected)

        // Already-flushed p1 cannot edit via SubmitLockFlushAnswers
        val p1EditAttempt = sm.applyCommand(
            c,
            ActionId("a6-edit"),
            EsmFamilCommand.SubmitLockFlushAnswers(PlayerId("p1"), 1, mapOf("اسم" to "${letter1}جدید"), 23_500L)
        )
        assertTrue(p1EditAttempt is GameTransitionOutcome.Rejected)

        // Non-stoppers p3 and p4 flush their answers -> auto-transitions to REVIEW_AND_SCORING
        assertTrue(
            sm.applyCommand(
                c,
                ActionId("a7"),
                EsmFamilCommand.SubmitLockFlushAnswers(PlayerId("p3"), 1, mapOf("اسم" to "${letter1}مید", "شهر" to ""), 24_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(EsmFamilRoundPhase.LOCKED_COLLECTING, sm.state.phase)

        assertTrue(
            sm.applyCommand(
                c,
                ActionId("a8"),
                EsmFamilCommand.SubmitLockFlushAnswers(PlayerId("p4"), 1, mapOf("اسم" to "", "شهر" to ""), 24_500L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(EsmFamilRoundPhase.REVIEW_AND_SCORING, sm.state.phase)

        // Verify suggested {0, 5, 10, 20} scores:
        // "اسم": p1 & p2 duplicate -> 5, p3 unique -> 10, p4 blank -> 0
        // "شهر": p1 solo valid -> 20, p2/p3/p4 blank -> 0
        val suggested = sm.state.currentRound!!.suggestedScores
        assertEquals(5, suggested[PlayerId("p1")]!!["اسم"])
        assertEquals(5, suggested[PlayerId("p2")]!!["اسم"])
        assertEquals(10, suggested[PlayerId("p3")]!!["اسم"])
        assertEquals(0, suggested[PlayerId("p4")]!!["اسم"])
        assertEquals(20, suggested[PlayerId("p1")]!!["شهر"])
        assertEquals(0, suggested[PlayerId("p2")]!!["شهر"])

        // Reject invalid discrete score values (7, 15, -5)
        for (invalid in listOf(7, 15, -5, 100)) {
            val res = sm.applyCommand(
                c,
                ActionId("bad-score-$invalid"),
                EsmFamilCommand.SetWordScore(PlayerId("p1"), 1, PlayerId("p3"), "اسم", invalid)
            )
            assertTrue("Score $invalid must be rejected", res is GameTransitionOutcome.Rejected)
        }

        // Hostless consensus scoring: 4 active players -> strict majority = 3 approvals needed
        assertTrue(sm.applyCommand(c, ActionId("ap1"), EsmFamilCommand.ApproveRoundScores(PlayerId("p1"), 1)) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommand(c, ActionId("ap2"), EsmFamilCommand.ApproveRoundScores(PlayerId("p2"), 1)) is GameTransitionOutcome.Applied)
        assertEquals(EsmFamilRoundPhase.REVIEW_AND_SCORING, sm.state.phase)

        // If p4 edits a word score, approvals reset to {p4} so consensus must re-confirm!
        assertTrue(
            sm.applyCommand(
                c,
                ActionId("edit-ok"),
                EsmFamilCommand.SetWordScore(PlayerId("p4"), 1, PlayerId("p3"), "اسم", 0)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(setOf(PlayerId("p4")), sm.state.currentRound!!.scoreApprovals)

        // Now p1 and p2 approve -> 3 of 4 (p4, p1, p2) -> ROUND_RESULTS
        assertTrue(sm.applyCommand(c, ActionId("ap3"), EsmFamilCommand.ApproveRoundScores(PlayerId("p1"), 1)) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommand(c, ActionId("ap4"), EsmFamilCommand.ApproveRoundScores(PlayerId("p2"), 1)) is GameTransitionOutcome.Applied)
        assertEquals(EsmFamilRoundPhase.ROUND_RESULTS, sm.state.phase)

        assertEquals(25, sm.state.cumulativeScores[PlayerId("p1")])
        assertEquals(5, sm.state.cumulativeScores[PlayerId("p2")])
        assertEquals(0, sm.state.cumulativeScores[PlayerId("p3")])
        assertEquals(0, sm.state.cumulativeScores[PlayerId("p4")])

        // Advance to round 2 -> distinct non-repeating Persian letter!
        assertTrue(
            sm.applyCommand(
                c,
                ActionId("adv1"),
                EsmFamilCommand.AdvanceAfterRoundResults(PlayerId("p1"), 1, 40_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(EsmFamilRoundPhase.WRITING, sm.state.phase)
        val letter2 = sm.state.currentRound!!.letter
        assertNotEquals("Round 2 letter must not repeat Round 1 letter", letter1, letter2)
    }

    @Test
    fun midRoundDisconnects_adjustEffectiveStopThresholdAndPreventLockFlushDeadlock() {
        val players = fourParticipants()
        // Configured threshold = 3 for 4 players
        val config = EsmFamilConfig(
            categories = listOf("اسم"),
            totalRounds = 1,
            stopThreshold = 3,
            lockFlushGraceMs = 4_000L
        )
        val sm = EsmFamilStateMachine(config, players, "disconnect-seed".toByteArray())
        val activeCtx = ctx(players, RoomGovernanceMode.PLAYER_HOST, host = PlayerId("p1"))

        sm.applyCommand(activeCtx, ActionId("sr1"), EsmFamilCommand.StartRound(1, 1_000L))
        val letter = sm.state.currentRound!!.letter

        // p1 and p2 press STOP (2 of 3)
        sm.applyCommand(activeCtx, ActionId("st1"), EsmFamilCommand.PressStop(PlayerId("p1"), 1, mapOf("اسم" to "${letter}ب"), 5_000L))
        sm.applyCommand(activeCtx, ActionId("st2"), EsmFamilCommand.PressStop(PlayerId("p2"), 1, mapOf("اسم" to "${letter}ج"), 6_000L))
        assertEquals(EsmFamilRoundPhase.WRITING, sm.state.phase)

        // p3 disconnects permanently -> active drops to 3 (p1, p2, p4), threshold still 3
        val afterP3Left = players.map {
            if (it.playerId == PlayerId("p3")) it.copy(status = ParticipantStatus.LEFT) else it
        }
        sm.onParticipantStatusChanged(ctx(afterP3Left, RoomGovernanceMode.PLAYER_HOST, PlayerId("p1")), PlayerId("p3"), ParticipantStatus.LEFT)
        assertEquals(EsmFamilRoundPhase.WRITING, sm.state.phase)

        // p4 also disconnects temporarily -> active drops to 2 (p1, p2), effective threshold drops to 2!
        // Since p1 & p2 already stopped and flushed, round locks AND transitions directly to REVIEW_AND_SCORING!
        val afterP4Disc = afterP3Left.map {
            if (it.playerId == PlayerId("p4")) it.copy(status = ParticipantStatus.DISCONNECTED) else it
        }
        sm.onParticipantStatusChanged(
            ctx(afterP4Disc, RoomGovernanceMode.PLAYER_HOST, PlayerId("p1")),
            PlayerId("p4"),
            ParticipantStatus.DISCONNECTED
        )
        assertEquals(EsmFamilRoundPhase.REVIEW_AND_SCORING, sm.state.phase)

        // In PLAYER_HOST mode, non-host p2 cannot edit or finalize scores, but host p1 can!
        val hostCtx = ctx(afterP4Disc, RoomGovernanceMode.PLAYER_HOST, PlayerId("p1"))
        assertTrue(
            sm.applyCommand(hostCtx, ActionId("non-host-edit"), EsmFamilCommand.SetWordScore(PlayerId("p2"), 1, PlayerId("p1"), "اسم", 0))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(hostCtx, ActionId("non-host-fin"), EsmFamilCommand.ApproveRoundScores(PlayerId("p2"), 1))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(hostCtx, ActionId("host-fin"), EsmFamilCommand.ApproveRoundScores(PlayerId("p1"), 1))
                is GameTransitionOutcome.Applied
        )
        assertEquals(EsmFamilRoundPhase.ROUND_RESULTS, sm.state.phase)

        // Host finishes 1-round match -> MATCH_FINISHED
        assertTrue(
            sm.applyCommand(hostCtx, ActionId("host-adv"), EsmFamilCommand.AdvanceAfterRoundResults(PlayerId("p1"), 1, 15_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(EsmFamilRoundPhase.MATCH_FINISHED, sm.state.phase)
        assertNull(sm.state.currentRound)
        assertTrue(sm.isMatchFinished)
    }

    @Test
    fun lockFlushGraceTimeout_andEarlyTermination_neverStallAndPreserveStandings() {
        val players = fourParticipants().take(3)
        val config = EsmFamilConfig(
            categories = listOf("اسم"),
            totalRounds = 3,
            stopThreshold = 1,
            roundTimeLimitMs = 30_000L,
            lockFlushGraceMs = 5_000L
        )
        val sm = EsmFamilStateMachine(config, players, "grace-seed".toByteArray())
        val c = ctx(players, RoomGovernanceMode.PLAYER_HOST, host = PlayerId("p1"))

        sm.applyCommand(c, ActionId("r1"), EsmFamilCommand.StartRound(1, 10_000L))
        val letter = sm.state.currentRound!!.letter

        // Round timer expires at 40_000L (30s after 10_000L)
        assertTrue(sm.applyCommand(c, ActionId("too-early"), EsmFamilCommand.ExpireRoundTimer(1, 39_999L)) is GameTransitionOutcome.Rejected)
        assertTrue(sm.applyCommand(c, ActionId("timer-exp"), EsmFamilCommand.ExpireRoundTimer(1, 40_000L)) is GameTransitionOutcome.Applied)
        assertEquals(EsmFamilRoundPhase.LOCKED_COLLECTING, sm.state.phase)

        // Only p1 flushes; p2 and p3 are unresponsive -> grace timeout at 45_000L unblocks cleanly!
        sm.applyCommand(c, ActionId("p1-flush"), EsmFamilCommand.SubmitLockFlushAnswers(PlayerId("p1"), 1, mapOf("اسم" to "${letter}رمین"), 41_000L))
        assertTrue(sm.applyCommand(c, ActionId("grace-early"), EsmFamilCommand.ExpireLockFlushGrace(1, 44_999L)) is GameTransitionOutcome.Rejected)
        assertTrue(sm.applyCommand(c, ActionId("grace-ok"), EsmFamilCommand.ExpireLockFlushGrace(1, 45_000L)) is GameTransitionOutcome.Applied)
        assertEquals(EsmFamilRoundPhase.REVIEW_AND_SCORING, sm.state.phase)

        // p1 gets 20 (solo valid), finalize round 1, start round 2, then trigger Early Termination
        sm.applyCommand(c, ActionId("fin1"), EsmFamilCommand.ApproveRoundScores(PlayerId("p1"), 1))
        sm.applyCommand(c, ActionId("adv2"), EsmFamilCommand.AdvanceAfterRoundResults(PlayerId("p1"), 1, 50_000L))
        assertEquals(EsmFamilRoundPhase.WRITING, sm.state.phase)
        assertEquals(2, sm.state.currentRound!!.roundIndex)

        val earlyOutcome = sm.onEarlyTermination(c)
        assertTrue(earlyOutcome is GameTransitionOutcome.Applied)
        assertEquals(EsmFamilRoundPhase.MATCH_FINISHED, sm.state.phase)
        assertTrue(sm.state.terminatedEarly)
        assertEquals(1, sm.state.completedRounds.size)
        assertEquals(20, sm.state.cumulativeScores[PlayerId("p1")])
        assertEquals(PlayerId("p1"), sm.finalStandings.first().playerId)
        assertEquals(1, sm.finalStandings.first().rank)
    }

    @Test
    fun phase102B_configSanitization_andEarlyStopRedaction() {
        val players = fourParticipants()
        val plugin = EsmFamilGamePlugin()
        val messyRaw = mapOf(
            EsmFamilConstants.KEY_CATEGORIES to " اسم |   | ميوه | میوه | شهر|روستا ",
            EsmFamilConstants.KEY_TOTAL_ROUNDS to "99",
            EsmFamilConstants.KEY_STOP_THRESHOLD to "10",
            EsmFamilConstants.KEY_ROUND_TIME_LIMIT_SEC to "-5",
            EsmFamilConstants.KEY_LOCK_FLUSH_GRACE_MS to "100",
            EsmFamilConstants.KEY_NON_REPEATING_LETTERS to "true"
        )
        val smFromPlugin = plugin.createSessionStateMachine(
            rawConfig = messyRaw,
            participants = players,
            matchSeed = "sanitize-102b".toByteArray()
        )
        val st = smFromPlugin.state.config
        assertEquals(listOf("اسم", "ميوه", "شهر", "روستا"), st.categories)
        assertTrue(st.totalRounds <= minOf(EsmFamilConstants.MAX_ROUNDS, PersianWordNormalizer.STANDARD_PERSIAN_ALPHABET.size))
        assertEquals(4, st.stopThreshold)
        assertNull(st.roundTimeLimitMs)
        assertEquals(EsmFamilConstants.MIN_LOCK_FLUSH_GRACE_MS, st.lockFlushGraceMs)

        // Verify out-of-range positive time limit clamps cleanly
        val highTimeSm = plugin.createSessionStateMachine(
            rawConfig = messyRaw + mapOf(
                EsmFamilConstants.KEY_ROUND_TIME_LIMIT_SEC to "9999",
                EsmFamilConstants.KEY_LOCK_FLUSH_GRACE_MS to "999999"
            ),
            participants = players,
            matchSeed = "sanitize-high-102b".toByteArray()
        )
        assertEquals(EsmFamilConstants.MAX_TIME_LIMIT_SEC * 1_000L, highTimeSm.state.config.roundTimeLimitMs)
        assertEquals(EsmFamilConstants.MAX_LOCK_FLUSH_GRACE_MS, highTimeSm.state.config.lockFlushGraceMs)

        // Verify redactedForViewer hides other players' early STOP answers during WRITING (threshold > 1) and LOCKED_COLLECTING
        val config = EsmFamilConfig(
            categories = listOf("اسم", "شهر"),
            totalRounds = 1,
            stopThreshold = 2
        )
        val sm = EsmFamilStateMachine(config, players, "redact-102b".toByteArray())
        val c = ctx(players, RoomGovernanceMode.HOSTLESS_READY_LOCK)
        assertTrue(sm.applyCommand(c, ActionId("sr"), EsmFamilCommand.StartRound(1, 1_000L)) is GameTransitionOutcome.Applied)
        val letter = sm.state.currentRound!!.letter

        assertTrue(
            sm.applyCommand(
                c,
                ActionId("stop-p1"),
                EsmFamilCommand.PressStop(PlayerId("p1"), 1, mapOf("اسم" to "${letter}مین", "شهر" to "${letter}باد"), 2_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(EsmFamilRoundPhase.WRITING, sm.state.phase)
        // p1 sees own early answers; p2 does NOT see p1's answers
        assertEquals(1, sm.state.redactedForViewer(PlayerId("p1")).currentRound!!.answersByPlayer.size)
        assertTrue(sm.state.redactedForViewer(PlayerId("p2")).currentRound!!.answersByPlayer.isEmpty())
        assertTrue(sm.state.redactedForViewer(null).currentRound!!.answersByPlayer.isEmpty())

        // Second STOP moves to LOCKED_COLLECTING -> p2 still cannot see p1's answers
        assertTrue(
            sm.applyCommand(
                c,
                ActionId("stop-p2"),
                EsmFamilCommand.PressStop(PlayerId("p2"), 1, mapOf("اسم" to "${letter}رش", "شهر" to ""), 3_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(EsmFamilRoundPhase.LOCKED_COLLECTING, sm.state.phase)
        val lockedForP2 = sm.state.redactedForViewer(PlayerId("p2")).currentRound!!.answersByPlayer
        assertEquals(setOf(PlayerId("p2")), lockedForP2.keys)
    }
}
