package com.example.game.spy

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.HiddenStateDealer
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.SealedHiddenDealEnvelopeCodec
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.security.HpkeKeyBindingAuth
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های جامع موتور قطعی، رمزنگاری HPKE، تعهد SHA-256 و کدک باینری (`JBSP` / `JBH1`) بازی «جاسوس».
 */
class SpyStateMachineAndCryptoTest {

    private class DeterministicRandom(private var seed: Long) : SecurityRandom {
        override fun nextBytes(size: Int): ByteArray {
            val out = ByteArray(size)
            for (i in 0 until size) {
                seed = seed * 6364136223846793005L + 1442695040888963407L
                out[i] = ((seed ushr 24) and 0xFFL).toByte()
            }
            return out
        }
    }

    private class MachineHarness(
        val roomId: RoomId,
        val config: SpyConfig,
        playerCount: Int,
        matchSeed: ByteArray = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
    ) {
        val participantsList: List<GameParticipantSnapshot> = (1..playerCount).map { idx ->
            val pid = PlayerId("p$idx")
            GameParticipantSnapshot(
                playerId = pid,
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        val participantsMap: Map<PlayerId, GameParticipantSnapshot> =
            participantsList.associateBy { it.playerId }
        val machine = SpyStateMachine(config, participantsList, matchSeed)
        private var logIndex: Long = 1L

        val state: SpyMatchState
            get() = machine.state

        fun apply(command: SpyCommand, actionSuffix: String = "act-$logIndex"): GameTransitionOutcome {
            val idx = logIndex++
            return machine.applyCommand(
                context = GameSessionContext(
                    roomId = roomId,
                    governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                    humanHostPlayerId = null,
                    participants = participantsMap,
                    logIndex = idx,
                    logTerm = 1L
                ),
                actionId = ActionId("spy-unit-$idx-$actionSuffix"),
                command = command
            )
        }
    }

    @Test
    fun configValidation_enforcesSpyCountStrictlyLessThanHalfAndLocationMinimums() {
        assertTrue(SpyConfig(spyCount = 1, totalRounds = 3).validate(3) is ConfigValidationResult.Valid)
        assertTrue(SpyConfig(spyCount = 2, totalRounds = 3).validate(3) is ConfigValidationResult.Invalid)
        assertTrue(SpyConfig(spyCount = 2, totalRounds = 3).validate(4) is ConfigValidationResult.Invalid)
        assertTrue(SpyConfig(spyCount = 2, totalRounds = 3).validate(5) is ConfigValidationResult.Valid)
        assertTrue(SpyConfig(spyCount = 3, totalRounds = 3).validate(5) is ConfigValidationResult.Invalid)
        assertTrue(SpyConfig(spyCount = 3, totalRounds = 3).validate(7) is ConfigValidationResult.Valid)
        assertTrue(SpyConfig(spyCount = 1, totalRounds = 1).validate(2) is ConfigValidationResult.Invalid)

        val disable30 = SpyLocationCatalog.BUILT_IN_LOCATIONS.take(30).map { it.id }.toSet()
        assertTrue(
            SpyConfig(totalRounds = 3, disabledBuiltInLocationIds = disable30).validate(4) is ConfigValidationResult.Invalid
        )

        val cfg = SpyConfig(
            spyCount = 2,
            totalRounds = 4,
            roundDurationSeconds = 420,
            showLocationRoles = true,
            spiesKnowEachOther = true,
            allowSpyLastChanceGuess = false,
            customLocations = listOf("کافه کتاب", "آتلیه عکاسی")
        )
        val parsed = SpyConfig.fromRawConfigMap(cfg.toRawConfigMap()).getOrThrow()
        assertEquals(cfg, parsed)
        assertEquals(34, parsed.enabledLocations().size)
    }

    @Test
    fun hpkeKeyBindingAndPerPlayerSealing_enforcesConfidentialityAndRejectsCrossPlayerOrTamperedKey() {
        val store = InMemoryIdentityStore()
        val roomId = RoomId("room-hpke-auth")
        val ids = (1..4).map { idx ->
            val pid = PlayerId("p$idx")
            val idHandle = store.getOrCreateIdentity("id-$idx", IdentityKeyAlgorithm.ED25519)
            val hpke = store.getOrCreateHpkeKeyPair("hpke-$idx")
            val pub = hpke.exportPublicKey()
            val sig = HpkeKeyBindingAuth.signBinding(idHandle, roomId, pub)
            assertTrue(HpkeKeyBindingAuth.verifyBinding(idHandle.publicIdentity, roomId, pub, sig))
            assertFalse(HpkeKeyBindingAuth.verifyBinding(idHandle.publicIdentity, RoomId("other-room"), pub, sig))
            val tamperedPub = pub.copy(
                keysetBytes = pub.keysetBytes.clone().apply {
                    this[0] = (this[0].toInt() xor 0xFF).toByte()
                }
            )
            assertFalse(HpkeKeyBindingAuth.verifyBinding(idHandle.publicIdentity, roomId, tamperedPub, sig))
            Triple(pid, hpke, pub)
        }

        val harness = MachineHarness(
            roomId = roomId,
            config = SpyConfig(spyCount = 1, totalRounds = 2, showLocationRoles = true),
            playerCount = 4
        )
        val pubMap = ids.associate { it.first to it.third }
        val generated = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = harness.state.matchId,
            roundIndex = 1,
            config = harness.state.config,
            participants = harness.state.participants,
            usedLocationIds = harness.state.usedLocationIds,
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pubMap,
            nowLogicalMs = 2_000L,
            sealerHook = HpkeHiddenStateSealerHook(),
            random = DeterministicRandom(9001L)
        ).getOrThrow()

        // Apply deal so openLocalRoleCard & openDealerSecretBundle inspect the committed state
        assertTrue(harness.apply(generated.command) is GameTransitionOutcome.Applied)

        var spyCountUnsealed = 0
        val citizenLocations = mutableSetOf<String>()
        val dealContext = HiddenDealContext(roomId, harness.state.matchId, 1, SpyConstants.GAME_ID)
        for ((pid, hpke, _) in ids) {
            val card = SpyRoundDealGenerator.openLocalRoleCard(
                roomId = roomId,
                matchState = harness.state,
                localPlayerId = pid,
                localHpkeKeyPair = hpke
            ).getOrThrow()
            if (card.isSpy) {
                spyCountUnsealed++
                assertNull(card.locationId)
                assertNull(card.locationNameFa)
                assertNull(card.roleNameFa)
            } else {
                citizenLocations += requireNotNull(card.locationNameFa)
                assertNotNull(card.roleNameFa)
            }

            // Cross-player HPKE decryption MUST FAIL
            val otherPid = ids.first { it.first != pid }.first
            val wrongKeyAttempt = HiddenStateDealer.openLocalPlayerPayload(
                sealerHook = HpkeHiddenStateSealerHook(),
                context = dealContext,
                localPlayerId = otherPid,
                sealedPayloadsByPlayer = generated.command.sealedRoleCardsByPlayer,
                localHpkeKeyPair = hpke
            )
            assertTrue("Cross-player HPKE decryption must fail", wrongKeyAttempt.isFailure)
        }
        assertEquals(1, spyCountUnsealed)
        assertEquals(1, citizenLocations.size)

        // Dealer unseals its own reveal bundle; non-dealer cannot
        val dealerBundle = SpyRoundDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = harness.state,
            dealerPlayerId = PlayerId("p1"),
            dealerHpkeKeyPair = ids[0].second
        ).getOrThrow()
        assertEquals(generated.secretBundle, dealerBundle)

        val nonDealerDecrypt = HiddenStateDealer.openDealerRevealEnvelope(
            sealerHook = HpkeHiddenStateSealerHook(),
            context = dealContext,
            dealerPlayerId = PlayerId("p1"),
            dealerSealedRevealEnvelope = generated.command.dealerSealedRevealEnvelope,
            dealerHpkeKeyPair = ids[1].second
        )
        assertTrue("Non-dealer must NOT decrypt dealer reveal bundle", nonDealerDecrypt.isFailure)

        // JBH1 envelope codec round-trip & corruption rejection
        val encodedEnv = SealedHiddenDealEnvelopeCodec.encode(generated.envelope)
        assertEquals(generated.envelope, SealedHiddenDealEnvelopeCodec.decode(encodedEnv))
        val badMagic = encodedEnv.clone().apply { this[0] = 'X'.code.toByte() }
        assertTrue(runCatching { SealedHiddenDealEnvelopeCodec.decode(badMagic) }.isFailure)
    }

    @Test
    fun stateMachine_caughtSpyWrongGuessAndRightGuess_andTamperedCommitmentRejection() {
        val roomId = RoomId("room-spy-flows")
        val keyPairs = (1..4).associate { idx ->
            PlayerId("p$idx") to PrivatePayloadSealer.generateRecipientKeyPair()
        }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val harness = MachineHarness(
            roomId = roomId,
            config = SpyConfig(spyCount = 1, totalRounds = 2, allowSpyLastChanceGuess = true),
            playerCount = 4
        )

        // === ROUND 1: Citizens catch spy -> Spy guesses WRONG -> Citizens win (+2 each, +1 accuser bonus) ===
        val deal1 = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = harness.state.matchId,
            roundIndex = 1,
            config = harness.state.config,
            participants = harness.state.participants,
            usedLocationIds = harness.state.usedLocationIds,
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = HpkeHiddenStateSealerHook(),
            random = DeterministicRandom(111L)
        ).getOrThrow()
        assertTrue(harness.apply(deal1.command) is GameTransitionOutcome.Applied)
        assertEquals(SpyRoundPhase.ROLE_REVEAL, harness.state.phase)
        assertNull("revealedOutcome must remain null before ROUND_REVEAL", harness.state.currentRound?.revealedOutcome)

        val spyId1 = deal1.secretBundle.revealPayload.spyPlayerIds.first()
        val citizens1 = harness.state.activePlayerIds.filter { it != spyId1 }.sortedBy { it.value }
        val accuser1 = citizens1[0]

        for ((idx, pid) in harness.state.activePlayerIds.withIndex()) {
            assertTrue(harness.apply(SpyCommand.AcknowledgeRoleSeen(pid, 1, 3_000L + idx * 100L)) is GameTransitionOutcome.Applied)
        }
        assertEquals(SpyRoundPhase.DISCUSSION, harness.state.phase)

        // Failed accusation preserves remaining discussion timer
        val nonSpySuspect = citizens1[1]
        assertTrue(harness.apply(SpyCommand.StartAccusationVote(accuser1, nonSpySuspect, 1, 13_000L)) is GameTransitionOutcome.Applied)
        assertEquals(SpyRoundPhase.VOTING, harness.state.phase)
        val savedRemain = harness.state.currentRound!!.discussionRemainingMs
        assertTrue(savedRemain < harness.state.config.roundDurationMs)

        val rejectSeq = harness.state.currentRound!!.activeVote!!.voteSeq
        for (voter in harness.state.activePlayerIds.filter { it != nonSpySuspect && it != accuser1 }) {
            assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, rejectSeq, null, 14_000L)) is GameTransitionOutcome.Applied)
        }
        assertEquals(SpyRoundPhase.DISCUSSION, harness.state.phase)
        assertEquals("Failed accusation must resume with preserved timer", savedRemain, harness.state.currentRound!!.discussionRemainingMs)

        // Accuse actual spy after cooldown
        val accuseTime = 50_000L
        assertTrue(harness.apply(SpyCommand.StartAccusationVote(accuser1, spyId1, 1, accuseTime)) is GameTransitionOutcome.Applied)
        assertEquals(SpyRoundPhase.VOTING, harness.state.phase)
        val voteSeq = harness.state.currentRound!!.activeVote!!.voteSeq
        for (voter in harness.state.activePlayerIds.filter { it != spyId1 && it != accuser1 }) {
            assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, voteSeq, spyId1, accuseTime + 1_000L)) is GameTransitionOutcome.Applied)
        }
        assertTrue(harness.state.currentRound!!.awaitingIndictmentResolution)
        assertEquals(spyId1, harness.state.currentRound!!.indictedPlayerId)

        // Dealer opens last-chance guess without revealing secret location in log
        assertTrue(
            harness.apply(SpyCommand.OpenSpyLastChanceGuess(1, spyId1, accuseTime + 1_500L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.SPY_GUESS, harness.state.phase)
        assertNull(harness.state.currentRound?.revealedOutcome)

        // Spy submits WRONG location guess
        val wrongLoc = harness.state.enabledLocations.first { it.id != deal1.secretBundle.revealPayload.locationId }
        assertTrue(
            harness.apply(SpyCommand.SubmitSpyLocationGuess(spyId1, 1, wrongLoc.id, accuseTime + 2_000L))
                is GameTransitionOutcome.Applied
        )
        assertTrue(harness.state.currentRound!!.awaitingReveal)

        // Tampered reveal payload (wrong location) MUST BE REJECTED by SHA-256 commitment verification
        val tamperedReveal = deal1.secretBundle.revealPayload.copy(locationId = wrongLoc.id, locationNameFa = wrongLoc.nameFa)
        val tamperedOutcome = harness.apply(
            SpyCommand.CommitRoundReveal(
                roundIndex = 1,
                revealPayload = tamperedReveal,
                salt = deal1.secretBundle.salt,
                nowLogicalMs = accuseTime + 2_500L
            )
        )
        assertTrue("Tampered reveal must be rejected", tamperedOutcome is GameTransitionOutcome.Rejected)
        assertEquals(SpyRoundPhase.SPY_GUESS, harness.state.phase)
        assertNull(harness.state.currentRound?.revealedOutcome)

        // Genuine reveal succeeds & awards +2 to citizens (+3 to winning accuser)
        assertTrue(
            harness.apply(
                SpyCommand.CommitRoundReveal(
                    roundIndex = 1,
                    revealPayload = deal1.secretBundle.revealPayload,
                    salt = deal1.secretBundle.salt,
                    nowLogicalMs = accuseTime + 3_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.ROUND_REVEAL, harness.state.phase)
        val outcome1 = requireNotNull(harness.state.currentRound?.revealedOutcome)
        assertTrue(outcome1.commitmentVerified)
        assertEquals(SpyRoundWinnerSide.CITIZENS, outcome1.winnerSide)
        assertEquals(SpyRoundResolutionReason.CITIZENS_WIN_SPY_WRONG_GUESS, outcome1.reason)
        assertEquals(3, harness.state.cumulativeScores[accuser1])
        assertEquals(2, harness.state.cumulativeScores[citizens1[1]])
        assertEquals(0, harness.state.cumulativeScores[spyId1])

        // === ROUND 2: Spy voluntarily guesses CORRECT location -> Spy wins (+4) -> MATCH_FINISHED ===
        assertTrue(
            harness.apply(SpyCommand.AdvanceAfterRoundReveal(PlayerId("p1"), 1, accuseTime + 4_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.DEALING_PENDING, harness.state.phase)
        assertEquals(2, harness.state.currentRoundIndex)

        val deal2 = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = harness.state.matchId,
            roundIndex = 2,
            config = harness.state.config,
            participants = harness.state.participants,
            usedLocationIds = harness.state.usedLocationIds,
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = accuseTime + 5_000L,
            sealerHook = HpkeHiddenStateSealerHook(),
            random = DeterministicRandom(222L)
        ).getOrThrow()
        assertFalse(
            "Round 2 should avoid repeating Round 1 location",
            deal2.secretBundle.revealPayload.locationId == deal1.secretBundle.revealPayload.locationId
        )
        assertTrue(harness.apply(deal2.command) is GameTransitionOutcome.Applied)
        assertTrue(
            harness.apply(SpyCommand.ExpireRoleRevealGrace(2, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.DISCUSSION, harness.state.phase)

        val spyId2 = deal2.secretBundle.revealPayload.spyPlayerIds.first()
        assertTrue(
            harness.apply(
                SpyCommand.SubmitSpyLocationGuess(
                    playerId = spyId2,
                    roundIndex = 2,
                    guessedLocationId = deal2.secretBundle.revealPayload.locationId,
                    nowLogicalMs = accuseTime + 60_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertTrue(harness.state.currentRound!!.awaitingReveal)

        assertTrue(
            harness.apply(
                SpyCommand.CommitRoundReveal(
                    roundIndex = 2,
                    revealPayload = deal2.secretBundle.revealPayload,
                    salt = deal2.secretBundle.salt,
                    nowLogicalMs = accuseTime + 61_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.ROUND_REVEAL, harness.state.phase)
        assertTrue(
            harness.apply(SpyCommand.AdvanceAfterRoundReveal(PlayerId("p1"), 2, accuseTime + 62_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.MATCH_FINISHED, harness.state.phase)
        assertEquals(SpyMatchTerminationReason.ALL_ROUNDS_COMPLETED, harness.state.terminationReason)
        assertEquals(SpyRoundWinnerSide.SPIES, harness.state.completedRounds.last().winnerSide)
        assertEquals(SpyRoundResolutionReason.SPIES_WIN_SPY_GUESSED_LOCATION, harness.state.completedRounds.last().reason)
        assertEquals(4, harness.state.completedRounds.last().roundScoreDeltas[spyId2])
        assertEquals(4, harness.state.standings.size)
    }

    @Test
    fun stateMachine_innocentIndicted_awardsSpyWin() {
        val roomId = RoomId("room-spy-innocent-indicted")
        val keyPairs = (1..4).associate { idx ->
            PlayerId("p$idx") to PrivatePayloadSealer.generateRecipientKeyPair()
        }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val harness = MachineHarness(
            roomId = roomId,
            config = SpyConfig(spyCount = 1, totalRounds = 1, allowSpyLastChanceGuess = true),
            playerCount = 4
        )
        val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = harness.state.matchId,
            roundIndex = 1,
            config = harness.state.config,
            participants = harness.state.participants,
            usedLocationIds = harness.state.usedLocationIds,
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = HpkeHiddenStateSealerHook(),
            random = DeterministicRandom(404L)
        ).getOrThrow()
        assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)
        assertTrue(
            harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.DISCUSSION, harness.state.phase)

        val spyId = deal.secretBundle.revealPayload.spyPlayerIds.first()
        val citizens = harness.state.activePlayerIds.filter { it != spyId }.sortedBy { it.value }
        val innocentSuspect = citizens[0]
        val accuser = citizens[1]

        assertTrue(harness.apply(SpyCommand.StartAccusationVote(accuser, innocentSuspect, 1, 60_000L)) is GameTransitionOutcome.Applied)
        val seq = harness.state.currentRound!!.activeVote!!.voteSeq
        // All other active players (excluding accuser whose vote is auto-recorded and accused) vote to convict innocent player
        for (voter in harness.state.activePlayerIds.filter { it != innocentSuspect && it != accuser }) {
            assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, seq, innocentSuspect, 61_000L)) is GameTransitionOutcome.Applied)
        }
        assertTrue(harness.state.currentRound!!.awaitingIndictmentResolution)

        // Dealer commits reveal -> since indicted player is NOT a spy, Spies win immediately!
        assertTrue(
            harness.apply(
                SpyCommand.CommitRoundReveal(
                    roundIndex = 1,
                    revealPayload = deal.secretBundle.revealPayload,
                    salt = deal.secretBundle.salt,
                    nowLogicalMs = 62_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.ROUND_REVEAL, harness.state.phase)
        assertTrue(
            harness.apply(SpyCommand.AdvanceAfterRoundReveal(PlayerId("p1"), 1, 63_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.MATCH_FINISHED, harness.state.phase)
        val outcome = harness.state.completedRounds.single()
        assertEquals(SpyRoundWinnerSide.SPIES, outcome.winnerSide)
        assertEquals(SpyRoundResolutionReason.SPIES_WIN_WRONG_INDICTMENT, outcome.reason)
        assertEquals(4, outcome.roundScoreDeltas[spyId])
        assertEquals(0, outcome.roundScoreDeltas[innocentSuspect])
    }

    @Test
    fun stateMachine_timerExpiryFinalVoteTie_andTwoSpiesKnowEachOther_andBinaryCodecChecks() {
        val roomId = RoomId("room-spy-6p")
        val keyPairs = (1..6).associate { idx ->
            PlayerId("p$idx") to PrivatePayloadSealer.generateRecipientKeyPair()
        }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val harness = MachineHarness(
            roomId = roomId,
            config = SpyConfig(
                spyCount = 2,
                totalRounds = 1,
                roundDurationSeconds = 180,
                showLocationRoles = false,
                spiesKnowEachOther = true
            ),
            playerCount = 6
        )

        val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = harness.state.matchId,
            roundIndex = 1,
            config = harness.state.config,
            participants = harness.state.participants,
            usedLocationIds = harness.state.usedLocationIds,
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = HpkeHiddenStateSealerHook(),
            random = DeterministicRandom(777L)
        ).getOrThrow()
        assertEquals(2, deal.secretBundle.revealPayload.spyPlayerIds.size)

        // Verify JBSP codec round-trip & corruption rejection
        val encodedDeal = SpyBinaryCodec.encodePayload(deal.command)
        assertEquals(deal.command, SpyBinaryCodec.decodePayload(encodedDeal))
        val badMagic = encodedDeal.clone().apply { this[0] = 'X'.code.toByte() }
        assertTrue(runCatching { SpyBinaryCodec.decodePayload(badMagic) }.isFailure)
        val badVersion = encodedDeal.clone().apply { this[7] = 99 }
        assertTrue(runCatching { SpyBinaryCodec.decodePayload(badVersion) }.isFailure)
        val truncated = encodedDeal.copyOf(3)
        assertTrue(runCatching { SpyBinaryCodec.decodePayload(truncated) }.isFailure)

        assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)

        for (spyId in deal.secretBundle.revealPayload.spyPlayerIds) {
            val card = SpyRoundDealGenerator.openLocalRoleCard(
                roomId = roomId,
                matchState = harness.state,
                localPlayerId = spyId,
                localHpkeKeyPair = keyPairs[spyId]!!
            ).getOrThrow()
            assertTrue(card.isSpy)
            assertEquals(1, card.fellowSpyNamesFa.size)
        }

        assertTrue(
            harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.DISCUSSION, harness.state.phase)

        // Expire discussion timer -> FINAL_VOTING
        val expireTime = harness.state.currentRound!!.discussionResumedAtLogicalMs!! + harness.state.config.roundDurationMs + 10L
        assertTrue(harness.apply(SpyCommand.ExpireDiscussionTimer(1, expireTime)) is GameTransitionOutcome.Applied)
        assertEquals(SpyRoundPhase.FINAL_VOTING, harness.state.phase)

        // Cast 3 votes for p1 and 3 votes for p2 -> exact tie -> Spies win!
        val seq = harness.state.currentRound!!.activeVote!!.voteSeq
        val voters = harness.state.activePlayerIds.sortedBy { it.value }
        val targets = mapOf(
            voters[0] to voters[1],
            voters[1] to voters[0],
            voters[2] to voters[0],
            voters[3] to voters[1],
            voters[4] to voters[0],
            voters[5] to voters[1]
        )
        for ((voter, target) in targets) {
            assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, seq, target, expireTime + 500L)) is GameTransitionOutcome.Applied)
        }
        assertTrue(harness.state.currentRound!!.awaitingReveal)
        assertNull(harness.state.currentRound!!.indictedPlayerId)

        assertTrue(
            harness.apply(
                SpyCommand.CommitRoundReveal(
                    roundIndex = 1,
                    revealPayload = deal.secretBundle.revealPayload,
                    salt = deal.secretBundle.salt,
                    nowLogicalMs = expireTime + 1_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.ROUND_REVEAL, harness.state.phase)
        assertTrue(
            harness.apply(SpyCommand.AdvanceAfterRoundReveal(PlayerId("p1"), 1, expireTime + 2_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(SpyRoundPhase.MATCH_FINISHED, harness.state.phase)
        assertEquals(SpyRoundWinnerSide.SPIES, harness.state.completedRounds.first().winnerSide)
        assertEquals(SpyRoundResolutionReason.SPIES_WIN_FINAL_VOTE_TIE, harness.state.completedRounds.first().reason)
        assertEquals(listOf(1, 1, 3, 3, 3, 3), harness.state.standings.map { it.rank })
        assertTrue(
            HiddenStateCommitment.verifyCommitment(
                expectedHash = harness.state.currentRound!!.revealCommitmentHash,
                context = HiddenDealContext(roomId, harness.state.matchId, 1, SpyConstants.GAME_ID),
                revealPayload = SpyRevealPayloadCodec.encode(deal.secretBundle.revealPayload),
                salt = deal.secretBundle.salt
            )
        )
    }
}
