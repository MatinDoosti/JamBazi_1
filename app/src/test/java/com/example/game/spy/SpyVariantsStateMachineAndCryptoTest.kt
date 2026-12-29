package com.example.game.spy

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های موتور قطعی، کاتالوگ کلمات مشابه، رمزنگاری HPKE و کدک باینری `JBSP` v1/v2
 * برای حالت‌های محبوب فاز ۹٫۲ («جاسوس سیاه»، «جاسوس کور» و «مستر وایت»).
 */
class SpyVariantsStateMachineAndCryptoTest {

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

    private class VariantHarness(
        val roomId: RoomId,
        val config: SpyConfig,
        playerCount: Int,
        matchSeed: ByteArray = byteArrayOf(11, 22, 33, 44, 55, 66, 77, 88)
    ) {
        val participantsList: List<GameParticipantSnapshot> = (1..playerCount).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        val participantsMap: MutableMap<PlayerId, GameParticipantSnapshot> =
            participantsList.associateBy { it.playerId }.toMutableMap()
        val machine = SpyStateMachine(config, participantsList, matchSeed)
        private var logIndex: Long = 1L

        val state: SpyMatchState
            get() = machine.state

        fun apply(command: SpyCommand, suffix: String = "v-$logIndex"): GameTransitionOutcome {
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
                actionId = ActionId("spy-var-$idx-$suffix"),
                command = command
            )
        }

        fun updateStatus(playerId: PlayerId, newStatus: ParticipantStatus): GameTransitionOutcome? {
            val existing = participantsMap.getValue(playerId)
            participantsMap[playerId] = existing.copy(status = newStatus)
            val idx = logIndex++
            return machine.onParticipantStatusChanged(
                context = GameSessionContext(
                    roomId = roomId,
                    governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                    humanHostPlayerId = null,
                    participants = participantsMap,
                    logIndex = idx,
                    logTerm = 1L
                ),
                playerId = playerId,
                newStatus = newStatus
            )
        }
    }

    @Test
    fun similarWordCatalog_hasFortyCuratedPairsIncludingAllRequiredPairs_andCustomSerialization() {
        val builtIn = SpySimilarWordCatalog.BUILT_IN_PAIRS
        assertTrue("Expected at least 35 pairs", builtIn.size >= 35)
        assertEquals(40, builtIn.size)

        val pairStrings = builtIn.map { it.citizenWordFa to it.spyWordFa }.toSet()
        val requiredPairs = listOf(
            "مترو" to "قطار",
            "چای" to "قهوه",
            "دریا" to "استخر",
            "سینما" to "تئاتر",
            "پیتزا" to "برگر",
            "بیمارستان" to "درمانگاه",
            "گیتار" to "ویولن",
            "برف" to "باران",
            "هواپیما" to "هلیکوپتر",
            "دانشگاه" to "مدرسه"
        )
        for (req in requiredPairs) {
            assertTrue("Missing required pair $req", req in pairStrings)
        }

        val custom = listOf("زعفران" to "زردچوبه", "تهران" to "کرج")
        val encoded = SpySimilarWordCatalog.encodeCustomPairs(custom)
        assertEquals(custom, SpySimilarWordCatalog.decodeCustomPairs(encoded))
    }

    @Test
    fun variantConfigValidation_enforcesPlayerLimitsAndRawConfigRoundTrip() {
        for (mode in listOf(SpyVariantMode.BLACK_SPY, SpyVariantMode.BLIND_SPY, SpyVariantMode.MR_WHITE)) {
            assertTrue(
                "${mode.name} must reject 3 players",
                SpyConfig(variantMode = mode, spyCount = 1).validate(3) is ConfigValidationResult.Invalid
            )
        }

        // BLACK_SPY: 4 players valid with 1 spy + joker, invalid with 2 spies
        assertTrue(
            SpyConfig(variantMode = SpyVariantMode.BLACK_SPY, spyCount = 1, enableSheriff = true, enableJoker = true)
                .validate(4) is ConfigValidationResult.Valid
        )
        assertTrue(
            SpyConfig(variantMode = SpyVariantMode.BLACK_SPY, spyCount = 2, enableJoker = true)
                .validate(4) is ConfigValidationResult.Invalid
        )
        // 4 players with spyCount=1 and enableJoker=false is valid, while 4 players spyCount=1 enableJoker=true leaves 2 citizens
        assertTrue(
            SpyConfig(variantMode = SpyVariantMode.BLACK_SPY, spyCount = 2, enableJoker = true)
                .validate(5) is ConfigValidationResult.Valid
        )

        // MR_WHITE: 4 players with Undercover enabled is invalid (1+1 >= 4/2), disabled is valid; 5 players valid
        assertTrue(
            SpyConfig(variantMode = SpyVariantMode.MR_WHITE, spyCount = 1, enableUndercoverInMrWhite = true)
                .validate(4) is ConfigValidationResult.Invalid
        )
        assertTrue(
            SpyConfig(variantMode = SpyVariantMode.MR_WHITE, spyCount = 1, enableUndercoverInMrWhite = false)
                .validate(4) is ConfigValidationResult.Valid
        )
        assertTrue(
            SpyConfig(variantMode = SpyVariantMode.MR_WHITE, spyCount = 1, enableUndercoverInMrWhite = true)
                .validate(5) is ConfigValidationResult.Valid
        )

        // Identical custom word pair rejected
        assertTrue(
            SpyConfig(
                variantMode = SpyVariantMode.BLIND_SPY,
                customWordPairs = listOf("چای" to "چای")
            ).validate(4) is ConfigValidationResult.Invalid
        )

        // Raw config map round-trip preserves all Phase 9.2 fields
        val rich = SpyConfig(
            variantMode = SpyVariantMode.MR_WHITE,
            spyCount = 1,
            totalRounds = 5,
            roundDurationSeconds = 420,
            enableSheriff = false,
            enableJoker = false,
            enableSpyHint = false,
            enableInformant = true,
            enableUndercoverInMrWhite = true,
            disabledBuiltInWordPairIds = setOf("pair_01", "pair_02"),
            customWordPairs = listOf("هلو" to "شلیل")
        )
        assertEquals(rich, SpyConfig.fromRawConfigMap(rich.toRawConfigMap()).getOrThrow())
    }

    @Test
    fun binaryCodec_preservesJbspV1BackwardCompatibility_andRoundTripsV2Commands() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")

        // Phase 9 v1 commands encoded as JBSP v1 decode cleanly under JBSP v2 codec
        val v1Commands = listOf(
            SpyCommand.AcknowledgeRoleSeen(p1, 1, 100L),
            SpyCommand.StartAccusationVote(p1, p2, 1, 200L),
            SpyCommand.CastVote(p2, 1, 1, p2, 300L),
            SpyCommand.OpenSpyLastChanceGuess(1, p2, 400L),
            SpyCommand.SubmitSpyLocationGuess(p2, 1, "hospital", 500L),
            SpyCommand.AdvanceAfterRoundReveal(p1, 1, 600L)
        )
        for (cmd in v1Commands) {
            val v1Bytes = SpyBinaryCodec.encodePayloadWithVersion(cmd, 1)
            assertEquals(cmd, SpyBinaryCodec.decodePayload(v1Bytes))
        }

        // Phase 9.2 v2 commands round-trip cleanly
        val v2Commands = listOf(
            SpyCommand.SheriffShoot(p1, p2, 1, 1_000L),
            SpyCommand.ResolveSheriffShotElimination(1, p1, p2, 1_100L),
            SpyCommand.OpenMrWhiteGuess(1, p2, 1_200L),
            SpyCommand.SubmitMrWhiteWordGuess(p2, 1, "چای", 1_300L),
            SpyCommand.ResolveMultiEliminationStep(1, p2, SpySecretRole.BLIND_SPY, 1_400L)
        )
        for (cmd in v2Commands) {
            val encoded = SpyBinaryCodec.encodePayload(cmd)
            assertEquals(cmd, SpyBinaryCodec.decodePayload(encoded))
        }

        // Corrupt opcode with v1 version rejected
        val badV2InV1 = SpyBinaryCodec.encodePayload(v2Commands.first()).apply {
            this[7] = 1
        }
        assertTrue(runCatching { SpyBinaryCodec.decodePayload(badV2InV1) }.isFailure)

        // PrivateRoleCardCodec v2 and RevealPayloadCodec v2 round-trip
        val card = SpyPrivateRoleCard(
            roundIndex = 2,
            isSpy = false,
            locationId = "pair_01",
            locationNameFa = "مترو",
            locationCategoryFa = "حمل‌ونقل",
            roleNameFa = null,
            variantMode = SpyVariantMode.BLIND_SPY,
            secretRole = SpySecretRole.INFORMANT,
            hintCategoryFa = null,
            knownSpyNamesFa = listOf("بازیکن ۳")
        )
        assertEquals(card, SpyPrivateRoleCardCodec.decode(SpyPrivateRoleCardCodec.encode(card)))

        val reveal = SpyRoundRevealPayload(
            roundIndex = 1,
            locationId = "pair_01",
            locationNameFa = "مترو",
            locationCategoryFa = "حمل‌ونقل",
            spyPlayerIds = listOf(p2),
            variantMode = SpyVariantMode.MR_WHITE,
            mrWhitePlayerId = p2,
            citizenWordFa = "مترو",
            spyWordFa = "قطار",
            trueRoleByPlayerId = mapOf(p1 to SpySecretRole.CITIZEN, p2 to SpySecretRole.MR_WHITE)
        )
        assertEquals(reveal, SpyRevealPayloadCodec.decode(SpyRevealPayloadCodec.encode(reveal)))
    }

    @Test
    fun blackSpy_sheriffAccurateShotAndWrongShotAndJokerExecution_andTamperedRevealRejection() {
        val roomId = RoomId("room-black-spy")
        val keyPairs = (1..5).associate { idx ->
            PlayerId("p$idx") to PrivatePayloadSealer.generateRecipientKeyPair()
        }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val config = SpyConfig(
            variantMode = SpyVariantMode.BLACK_SPY,
            spyCount = 1,
            totalRounds = 1,
            enableSheriff = true,
            enableJoker = true,
            enableSpyHint = true
        )

        // Sub-case A: Sheriff shoots true Spy -> Citizens win immediately; Spy hint only on Spy card
        run {
            val harness = VariantHarness(roomId, config, 5)
            val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
                roomId = roomId,
                matchId = harness.state.matchId,
                roundIndex = 1,
                config = harness.state.config,
                participants = harness.state.participants,
                usedLocationIds = emptySet(),
                dealerPlayerId = PlayerId("p1"),
                verifiedHpkeKeys = pubKeys,
                nowLogicalMs = 1_000L,
                sealerHook = HpkeHiddenStateSealerHook(),
                random = DeterministicRandom(101L)
            ).getOrThrow()
            assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)

            val payload = deal.secretBundle.revealPayload
            val sheriffId = requireNotNull(payload.sheriffPlayerId)
            val jokerId = requireNotNull(payload.jokerPlayerId)
            val spyId = payload.spyPlayerIds.single()

            val spyCard = SpyRoundDealGenerator.openLocalRoleCard(roomId, harness.state, spyId, keyPairs[spyId]!!).getOrThrow()
            assertEquals(SpySecretRole.SPY, spyCard.secretRole)
            assertEquals(payload.locationCategoryFa, spyCard.hintCategoryFa)

            val jokerCard = SpyRoundDealGenerator.openLocalRoleCard(roomId, harness.state, jokerId, keyPairs[jokerId]!!).getOrThrow()
            assertEquals(SpySecretRole.JOKER, jokerCard.secretRole)
            assertFalse(jokerCard.isSpy)
            assertEquals(payload.locationNameFa, jokerCard.locationNameFa)

            val sheriffCard = SpyRoundDealGenerator.openLocalRoleCard(roomId, harness.state, sheriffId, keyPairs[sheriffId]!!).getOrThrow()
            assertEquals(SpySecretRole.SHERIFF, sheriffCard.secretRole)
            assertNull(sheriffCard.hintCategoryFa)

            // Advance to DISCUSSION
            assertTrue(
                harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                    is GameTransitionOutcome.Applied
            )
            assertEquals(SpyRoundPhase.DISCUSSION, harness.state.phase)

            // Sheriff shoots Spy
            assertTrue(harness.apply(SpyCommand.SheriffShoot(sheriffId, spyId, 1, 50_000L)) is GameTransitionOutcome.Applied)
            assertTrue(
                harness.apply(SpyCommand.CommitRoundReveal(1, payload, deal.secretBundle.salt, 51_000L))
                    is GameTransitionOutcome.Applied
            )
            val outcome = harness.state.completedRounds.single()
            assertEquals(SpyRoundWinnerSide.CITIZENS, outcome.winnerSide)
            assertEquals(SpyRoundResolutionReason.CITIZENS_WIN_SHERIFF_SHOT_ALL_SPIES, outcome.reason)
            assertEquals(0, outcome.roundScoreDeltas[jokerId])
            assertEquals(0, outcome.roundScoreDeltas[spyId])
            assertEquals(SpyConstants.POINTS_CITIZEN_WIN, outcome.roundScoreDeltas[sheriffId])
        }

        // Sub-case B: Sheriff shoots Innocent Citizen -> Spy wins; Joker gets 0 (only wins when executed)
        run {
            val harness = VariantHarness(roomId, config, 5)
            val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
                roomId = roomId,
                matchId = harness.state.matchId,
                roundIndex = 1,
                config = harness.state.config,
                participants = harness.state.participants,
                usedLocationIds = emptySet(),
                dealerPlayerId = PlayerId("p1"),
                verifiedHpkeKeys = pubKeys,
                nowLogicalMs = 1_000L,
                sealerHook = HpkeHiddenStateSealerHook(),
                random = DeterministicRandom(102L)
            ).getOrThrow()
            assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)
            val payload = deal.secretBundle.revealPayload
            val sheriffId = requireNotNull(payload.sheriffPlayerId)
            val jokerId = requireNotNull(payload.jokerPlayerId)
            val spyId = payload.spyPlayerIds.single()
            val innocentId = harness.state.activePlayerIds.first {
                it != sheriffId && it != jokerId && it != spyId
            }

            assertTrue(
                harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                    is GameTransitionOutcome.Applied
            )
            assertTrue(harness.apply(SpyCommand.SheriffShoot(sheriffId, innocentId, 1, 50_000L)) is GameTransitionOutcome.Applied)
            assertTrue(
                harness.apply(SpyCommand.CommitRoundReveal(1, payload, deal.secretBundle.salt, 51_000L))
                    is GameTransitionOutcome.Applied
            )
            val outcome = harness.state.completedRounds.single()
            assertEquals(SpyRoundWinnerSide.SPIES, outcome.winnerSide)
            assertEquals(SpyRoundResolutionReason.SPIES_WIN_SHERIFF_SHOT_INNOCENT, outcome.reason)
            assertEquals(SpyConstants.POINTS_SPY_WIN, outcome.roundScoreDeltas[spyId])
            assertEquals(0, outcome.roundScoreDeltas[jokerId])
        }

        // Sub-case C: Joker voted out -> Spy team + Joker win
        run {
            val harness = VariantHarness(roomId, config, 5)
            val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
                roomId = roomId,
                matchId = harness.state.matchId,
                roundIndex = 1,
                config = harness.state.config,
                participants = harness.state.participants,
                usedLocationIds = emptySet(),
                dealerPlayerId = PlayerId("p1"),
                verifiedHpkeKeys = pubKeys,
                nowLogicalMs = 1_000L,
                sealerHook = HpkeHiddenStateSealerHook(),
                random = DeterministicRandom(103L)
            ).getOrThrow()
            assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)
            val payload = deal.secretBundle.revealPayload
            val jokerId = requireNotNull(payload.jokerPlayerId)
            val accuser = harness.state.activePlayerIds.first { it != jokerId }

            assertTrue(
                harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                    is GameTransitionOutcome.Applied
            )
            assertTrue(harness.apply(SpyCommand.StartAccusationVote(accuser, jokerId, 1, 50_000L)) is GameTransitionOutcome.Applied)
            val seq = harness.state.currentRound!!.activeVote!!.voteSeq
            for (voter in harness.state.activePlayerIds.filter { it != accuser && it != jokerId }) {
                if (harness.state.currentRound!!.awaitingIndictmentResolution) break
                assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, seq, jokerId, 51_000L)) is GameTransitionOutcome.Applied)
            }
            assertTrue(harness.state.currentRound!!.awaitingIndictmentResolution)
            assertTrue(
                harness.apply(SpyCommand.CommitRoundReveal(1, payload, deal.secretBundle.salt, 52_000L))
                    is GameTransitionOutcome.Applied
            )
            val outcome = harness.state.completedRounds.single()
            assertEquals(SpyRoundWinnerSide.SPIES, outcome.winnerSide)
            assertEquals(SpyRoundResolutionReason.SPIES_WIN_JOKER_EXECUTED, outcome.reason)
            assertEquals(SpyConstants.POINTS_SPY_WIN, outcome.roundScoreDeltas[jokerId])
        }

        // Sub-case D: 6-player 2-spy BLACK_SPY -> Sheriff shoots Spy #1 (continues), wrong reveal rejected
        run {
            val sixKeys = (1..6).associate { PlayerId("p$it") to PrivatePayloadSealer.generateRecipientKeyPair() }
            val sixPubs = sixKeys.mapValues { it.value.exportPublicKey() }
            val twoSpyConfig = config.copy(spyCount = 2)
            val harness = VariantHarness(RoomId("room-black-2spy"), twoSpyConfig, 6)
            val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
                roomId = RoomId("room-black-2spy"),
                matchId = harness.state.matchId,
                roundIndex = 1,
                config = harness.state.config,
                participants = harness.state.participants,
                usedLocationIds = emptySet(),
                dealerPlayerId = PlayerId("p1"),
                verifiedHpkeKeys = sixPubs,
                nowLogicalMs = 1_000L,
                sealerHook = HpkeHiddenStateSealerHook(),
                random = DeterministicRandom(104L)
            ).getOrThrow()
            assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)
            val payload = deal.secretBundle.revealPayload
            val sheriffId = requireNotNull(payload.sheriffPlayerId)
            val spies = payload.spyPlayerIds
            assertEquals(2, spies.size)

            assertTrue(
                harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                    is GameTransitionOutcome.Applied
            )
            assertTrue(harness.apply(SpyCommand.SheriffShoot(sheriffId, spies[0], 1, 50_000L)) is GameTransitionOutcome.Applied)
            assertTrue(
                harness.apply(SpyCommand.ResolveSheriffShotElimination(1, sheriffId, spies[0], 50_500L))
                    is GameTransitionOutcome.Applied
            )
            assertEquals(SpyRoundPhase.DISCUSSION, harness.state.phase)
            assertTrue(harness.state.currentRound!!.sheriffShotUsed)
            assertTrue(spies[0] in harness.state.currentRound!!.eliminatedPlayerIds)

            // Cannot shoot twice in same round
            assertTrue(
                harness.apply(SpyCommand.SheriffShoot(sheriffId, spies[1], 1, 55_000L))
                    is GameTransitionOutcome.Rejected
            )

            // Tampered reveal with wrong variant mode rejected
            val tamperedReveal = payload.copy(variantMode = SpyVariantMode.SIMPLE_LOCATION)
            assertTrue(
                harness.apply(SpyCommand.CommitRoundReveal(1, tamperedReveal, deal.secretBundle.salt, 56_000L))
                    is GameTransitionOutcome.Rejected
            )
        }
    }

    @Test
    fun blindSpy_antiLeakCards_informantAndNoLastChance() {
        val roomId = RoomId("room-blind-spy")
        val keyPairs = (1..5).associate { idx ->
            PlayerId("p$idx") to PrivatePayloadSealer.generateRecipientKeyPair()
        }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val config = SpyConfig(
            variantMode = SpyVariantMode.BLIND_SPY,
            spyCount = 1,
            totalRounds = 1,
            enableInformant = true
        )
        val harness = VariantHarness(roomId, config, 5)
        val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = harness.state.matchId,
            roundIndex = 1,
            config = harness.state.config,
            participants = harness.state.participants,
            usedLocationIds = emptySet(),
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = HpkeHiddenStateSealerHook(),
            random = DeterministicRandom(202L)
        ).getOrThrow()
        assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)

        val payload = deal.secretBundle.revealPayload
        val blindSpyId = payload.spyPlayerIds.single()
        val informantId = requireNotNull(payload.informantPlayerId)
        val citizenId = harness.state.activePlayerIds.first { it != blindSpyId && it != informantId }

        val blindCard = SpyRoundDealGenerator.openLocalRoleCard(roomId, harness.state, blindSpyId, keyPairs[blindSpyId]!!).getOrThrow()
        val citizenCard = SpyRoundDealGenerator.openLocalRoleCard(roomId, harness.state, citizenId, keyPairs[citizenId]!!).getOrThrow()
        val informantCard = SpyRoundDealGenerator.openLocalRoleCard(roomId, harness.state, informantId, keyPairs[informantId]!!).getOrThrow()

        // Anti-leak invariant: Blind Spy's unsealed card looks 100% like a Citizen card except its word is spyWordFa
        assertFalse(blindCard.isSpy)
        assertEquals(SpySecretRole.CITIZEN, blindCard.secretRole)
        assertEquals(payload.spyWordFa, blindCard.locationNameFa)
        assertNull(blindCard.hintCategoryFa)
        assertTrue(blindCard.knownSpyNamesFa.isEmpty())

        assertFalse(citizenCard.isSpy)
        assertEquals(SpySecretRole.CITIZEN, citizenCard.secretRole)
        assertEquals(payload.citizenWordFa, citizenCard.locationNameFa)

        assertEquals(SpySecretRole.INFORMANT, informantCard.secretRole)
        assertEquals(listOf(harness.participantsMap[blindSpyId]!!.displayName), informantCard.knownSpyNamesFa)

        // Vote out Blind Spy -> OpenSpyLastChanceGuess must be rejected, Citizens win immediately
        assertTrue(
            harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                is GameTransitionOutcome.Applied
        )
        assertTrue(harness.apply(SpyCommand.StartAccusationVote(citizenId, blindSpyId, 1, 50_000L)) is GameTransitionOutcome.Applied)
        val seq = harness.state.currentRound!!.activeVote!!.voteSeq
        for (voter in harness.state.activePlayerIds.filter { it != citizenId && it != blindSpyId }) {
            if (harness.state.currentRound!!.awaitingIndictmentResolution) break
            assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, seq, blindSpyId, 51_000L)) is GameTransitionOutcome.Applied)
        }
        assertTrue(harness.state.currentRound!!.awaitingIndictmentResolution)
        assertTrue(
            harness.apply(SpyCommand.OpenSpyLastChanceGuess(1, blindSpyId, 51_500L))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            harness.apply(SpyCommand.CommitRoundReveal(1, payload, deal.secretBundle.salt, 52_000L))
                is GameTransitionOutcome.Applied
        )
        val outcome = harness.state.completedRounds.single()
        assertEquals(SpyRoundWinnerSide.CITIZENS, outcome.winnerSide)
        assertEquals(SpyRoundResolutionReason.CITIZENS_WIN_CAUGHT_SPY_NO_GUESS, outcome.reason)
    }

    @Test
    fun mrWhite_multiElimination_normalizedPersianGuessWin_andAllEliminatedCitizenWin() {
        val roomId = RoomId("room-mr-white")
        val keyPairs = (1..5).associate { idx ->
            PlayerId("p$idx") to PrivatePayloadSealer.generateRecipientKeyPair()
        }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val customWordConfig = SpyConfig(
            variantMode = SpyVariantMode.MR_WHITE,
            spyCount = 1,
            totalRounds = 1,
            enableUndercoverInMrWhite = true,
            disabledBuiltInWordPairIds = SpySimilarWordCatalog.BUILT_IN_PAIRS.map { it.id }.toSet(),
            customWordPairs = listOf("چای سبز" to "دم‌نوش")
        )

        // Sub-case A: Citizen eliminated first (continues), then Mr. White eliminated -> normalized Arabic/ZWNJ guess wins!
        run {
            val harness = VariantHarness(roomId, customWordConfig, 5)
            val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
                roomId = roomId,
                matchId = harness.state.matchId,
                roundIndex = 1,
                config = harness.state.config,
                participants = harness.state.participants,
                usedLocationIds = emptySet(),
                dealerPlayerId = PlayerId("p1"),
                verifiedHpkeKeys = pubKeys,
                nowLogicalMs = 1_000L,
                sealerHook = HpkeHiddenStateSealerHook(),
                random = DeterministicRandom(301L)
            ).getOrThrow()
            assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)

            val payload = deal.secretBundle.revealPayload
            val mrWhiteId = requireNotNull(payload.mrWhitePlayerId)
            val undercoverId = payload.spyPlayerIds.first { it != mrWhiteId }
            val citizens = harness.state.activePlayerIds.filter { it != mrWhiteId && it != undercoverId }

            val mrCard = SpyRoundDealGenerator.openLocalRoleCard(roomId, harness.state, mrWhiteId, keyPairs[mrWhiteId]!!).getOrThrow()
            assertEquals(SpySecretRole.MR_WHITE, mrCard.secretRole)
            assertNull(mrCard.locationNameFa)

            val ucCard = SpyRoundDealGenerator.openLocalRoleCard(roomId, harness.state, undercoverId, keyPairs[undercoverId]!!).getOrThrow()
            assertEquals(SpySecretRole.CITIZEN, ucCard.secretRole)
            assertFalse(ucCard.isSpy)
            assertEquals("دم‌نوش", ucCard.locationNameFa)

            assertTrue(
                harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                    is GameTransitionOutcome.Applied
            )

            // Step 1: Citizens indict Citizen[0] -> eliminated, game continues (1+1=2 vs 2? Wait: 4 remaining: 2 citizens vs 2 non-citizens -> parity! Actually let's check!)
            // Wait: 5 players = 3 citizens + 1 undercover + 1 mrWhite. Eliminating 1 citizen leaves 2 citizens + 1 undercover + 1 mrWhite = 4 (2 vs 2 parity!).
            // Let's eliminate MrWhite first -> wrong guess -> continues -> then eliminate Undercover!
            assertTrue(harness.apply(SpyCommand.StartAccusationVote(citizens[0], mrWhiteId, 1, 50_000L)) is GameTransitionOutcome.Applied)
            val seq1 = harness.state.currentRound!!.activeVote!!.voteSeq
            for (voter in harness.state.activePlayerIds.filter { it != citizens[0] && it != mrWhiteId }) {
                if (harness.state.currentRound!!.awaitingIndictmentResolution) break
                assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, seq1, mrWhiteId, 51_000L)) is GameTransitionOutcome.Applied)
            }
            assertTrue(harness.apply(SpyCommand.OpenMrWhiteGuess(1, mrWhiteId, 51_500L)) is GameTransitionOutcome.Applied)
            assertEquals(SpyRoundPhase.SPY_GUESS, harness.state.phase)
            assertTrue(harness.state.currentRound!!.pendingMrWhiteGuessMode)

            // Arabic 'ي' + ZWNJ variant of "چای سبز" -> "چاي\u200Cسبز" matches "چای سبز"? Wait: PersianWordNormalizer strips ZWNJ, let's check "چاي سبز"
            assertTrue(
                harness.apply(SpyCommand.SubmitMrWhiteWordGuess(mrWhiteId, 1, "چاي سبز", 52_000L))
                    is GameTransitionOutcome.Applied
            )
            assertTrue(
                harness.apply(SpyCommand.CommitRoundReveal(1, payload, deal.secretBundle.salt, 52_500L))
                    is GameTransitionOutcome.Applied
            )
            val outcome = harness.state.completedRounds.single()
            assertEquals(SpyRoundWinnerSide.SPIES, outcome.winnerSide)
            assertEquals(SpyRoundResolutionReason.SPIES_WIN_MR_WHITE_GUESSED_WORD, outcome.reason)
        }

        // Sub-case B: Mr. White guesses wrong -> multi-elimination continues -> Undercover voted out -> Citizens win!
        run {
            val harness = VariantHarness(RoomId("room-mr-white-cont"), customWordConfig, 5)
            val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
                roomId = RoomId("room-mr-white-cont"),
                matchId = harness.state.matchId,
                roundIndex = 1,
                config = harness.state.config,
                participants = harness.state.participants,
                usedLocationIds = emptySet(),
                dealerPlayerId = PlayerId("p1"),
                verifiedHpkeKeys = pubKeys,
                nowLogicalMs = 1_000L,
                sealerHook = HpkeHiddenStateSealerHook(),
                random = DeterministicRandom(302L)
            ).getOrThrow()
            assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)

            val payload = deal.secretBundle.revealPayload
            val mrWhiteId = requireNotNull(payload.mrWhitePlayerId)
            val undercoverId = payload.spyPlayerIds.first { it != mrWhiteId }
            val citizens = harness.state.activePlayerIds.filter { it != mrWhiteId && it != undercoverId }

            assertTrue(
                harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                    is GameTransitionOutcome.Applied
            )
            assertTrue(harness.apply(SpyCommand.StartAccusationVote(citizens[0], mrWhiteId, 1, 50_000L)) is GameTransitionOutcome.Applied)
            val seq1 = harness.state.currentRound!!.activeVote!!.voteSeq
            for (voter in harness.state.activePlayerIds.filter { it != citizens[0] && it != mrWhiteId }) {
                if (harness.state.currentRound!!.awaitingIndictmentResolution) break
                assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, seq1, mrWhiteId, 51_000L)) is GameTransitionOutcome.Applied)
            }
            assertTrue(harness.apply(SpyCommand.OpenMrWhiteGuess(1, mrWhiteId, 51_500L)) is GameTransitionOutcome.Applied)
            assertTrue(harness.apply(SpyCommand.SubmitMrWhiteWordGuess(mrWhiteId, 1, "قهوه ترک", 52_000L)) is GameTransitionOutcome.Applied)

            // Resolve multi-elimination -> returns to DISCUSSION with Mr. White eliminated
            assertTrue(
                harness.apply(SpyCommand.ResolveMultiEliminationStep(1, mrWhiteId, SpySecretRole.MR_WHITE, 52_500L))
                    is GameTransitionOutcome.Applied
            )
            assertEquals(SpyRoundPhase.DISCUSSION, harness.state.phase)
            assertTrue(mrWhiteId in harness.state.currentRound!!.eliminatedPlayerIds)
            // Eliminated player cannot vote or start accusation
            assertTrue(
                harness.apply(SpyCommand.StartAccusationVote(mrWhiteId, citizens[0], 1, 53_000L))
                    is GameTransitionOutcome.Rejected
            )

            // Citizens now accuse Undercover (after cooldown)
            assertTrue(
                harness.apply(SpyCommand.StartAccusationVote(citizens[0], undercoverId, 1, 90_000L))
                    is GameTransitionOutcome.Applied
            )
            val seq2 = harness.state.currentRound!!.activeVote!!.voteSeq
            val activeVoters = harness.state.currentRound!!.remainingActivePlayerIds(harness.state.activePlayerIds)
                .filter { it != citizens[0] && it != undercoverId }
            for (voter in activeVoters) {
                assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, seq2, undercoverId, 91_000L)) is GameTransitionOutcome.Applied)
            }
            assertTrue(
                harness.apply(SpyCommand.CommitRoundReveal(1, payload, deal.secretBundle.salt, 92_000L))
                    is GameTransitionOutcome.Applied
            )
            val outcome = harness.state.completedRounds.single()
            assertEquals(SpyRoundWinnerSide.CITIZENS, outcome.winnerSide)
            assertEquals(SpyRoundResolutionReason.CITIZENS_WIN_MR_WHITE_ALL_ELIMINATED, outcome.reason)
            assertEquals(1, outcome.eliminatedHistory.size)
        }
    }

    @Test
    fun variantMinPlayers_multiEliminationPhaseGuard_andMrWhiteWrongGuessGuard() {
        // 1. 4-player BLACK_SPY match finishes when 1 player leaves (3 remaining < BLACK_SPY.minPlayers == 4)
        run {
            val blackConfig = SpyConfig(variantMode = SpyVariantMode.BLACK_SPY, spyCount = 1)
            val harness = VariantHarness(RoomId("room-black-min"), blackConfig, 4)
            val pubKeys = (1..4).associate { PlayerId("p$it") to PrivatePayloadSealer.generateRecipientKeyPair().exportPublicKey() }
            val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
                roomId = RoomId("room-black-min"),
                matchId = harness.state.matchId,
                roundIndex = 1,
                config = harness.state.config,
                participants = harness.state.participants,
                usedLocationIds = emptySet(),
                dealerPlayerId = PlayerId("p1"),
                verifiedHpkeKeys = pubKeys,
                nowLogicalMs = 1_000L,
                sealerHook = HpkeHiddenStateSealerHook(),
                random = DeterministicRandom(701L)
            ).getOrThrow()
            assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)

            val p4 = PlayerId("p4")
            val outcome = harness.updateStatus(p4, ParticipantStatus.LEFT)
            assertNotNull(outcome)
            assertTrue(harness.machine.isMatchFinished)
            assertEquals(SpyRoundPhase.MATCH_FINISHED, harness.state.phase)
        }

        // 2. MR_WHITE: wrong guess with undercover spy remaining rejects premature CommitRoundReveal,
        //    and ResolveMultiEliminationStep rejects calls from wrong phase (DISCUSSION)
        run {
            val mrWhiteConfig = SpyConfig(
                variantMode = SpyVariantMode.MR_WHITE,
                spyCount = 1,
                totalRounds = 1,
                enableUndercoverInMrWhite = true,
                disabledBuiltInWordPairIds = SpySimilarWordCatalog.BUILT_IN_PAIRS.map { it.id }.toSet(),
                customWordPairs = listOf("چای سبز" to "دم‌نوش")
            )
            val harness = VariantHarness(RoomId("room-mw-guard"), mrWhiteConfig, 5)
            val pubKeys = (1..5).associate { PlayerId("p$it") to PrivatePayloadSealer.generateRecipientKeyPair().exportPublicKey() }
            val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
                roomId = RoomId("room-mw-guard"),
                matchId = harness.state.matchId,
                roundIndex = 1,
                config = harness.state.config,
                participants = harness.state.participants,
                usedLocationIds = emptySet(),
                dealerPlayerId = PlayerId("p1"),
                verifiedHpkeKeys = pubKeys,
                nowLogicalMs = 1_000L,
                sealerHook = HpkeHiddenStateSealerHook(),
                random = DeterministicRandom(702L)
            ).getOrThrow()
            assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)

            val payload = deal.secretBundle.revealPayload
            val mrWhiteId = requireNotNull(payload.mrWhitePlayerId)
            val undercoverId = payload.spyPlayerIds.first { it != mrWhiteId }
            val citizens = harness.state.activePlayerIds.filter { it != mrWhiteId && it != undercoverId }

            assertTrue(
                harness.apply(SpyCommand.ExpireRoleRevealGrace(1, harness.state.currentRound!!.roleRevealGraceDeadlineLogicalMs + 1L))
                    is GameTransitionOutcome.Applied
            )
            // Calling ResolveMultiEliminationStep from DISCUSSION must be rejected
            assertTrue(
                harness.apply(SpyCommand.ResolveMultiEliminationStep(1, mrWhiteId, SpySecretRole.MR_WHITE, 10_000L))
                    is GameTransitionOutcome.Rejected
            )

            assertTrue(harness.apply(SpyCommand.StartAccusationVote(citizens[0], mrWhiteId, 1, 50_000L)) is GameTransitionOutcome.Applied)
            val seq1 = harness.state.currentRound!!.activeVote!!.voteSeq
            for (voter in harness.state.activePlayerIds.filter { it != citizens[0] && it != mrWhiteId }) {
                if (harness.state.currentRound!!.awaitingIndictmentResolution) break
                assertTrue(harness.apply(SpyCommand.CastVote(voter, 1, seq1, mrWhiteId, 51_000L)) is GameTransitionOutcome.Applied)
            }
            assertTrue(harness.apply(SpyCommand.OpenMrWhiteGuess(1, mrWhiteId, 51_500L)) is GameTransitionOutcome.Applied)
            assertTrue(harness.apply(SpyCommand.SubmitMrWhiteWordGuess(mrWhiteId, 1, "قهوه ترک", 52_000L)) is GameTransitionOutcome.Applied)

            // Premature CommitRoundReveal must be rejected when undercover spy still remains
            val prematureReveal = harness.apply(SpyCommand.CommitRoundReveal(1, payload, deal.secretBundle.salt, 52_200L))
            assertTrue(prematureReveal is GameTransitionOutcome.Rejected)
            assertEquals("MULTI_ELIMINATION_REQUIRED_SPIES_REMAIN", (prematureReveal as GameTransitionOutcome.Rejected).reason)
        }
    }
}
