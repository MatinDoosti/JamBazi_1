package com.example.game.mafia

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
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MafiaStateMachineAndConfidentialityTest {

    private val roomId = RoomId("room-mafia-test")
    private val matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16)
    private var nextActionSeq = 1L

    private fun actionId(): ActionId = ActionId("mafia-act-${nextActionSeq++}")

    private fun makeParticipants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun makeKeys(participants: List<GameParticipantSnapshot>): Pair<
        Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
        Map<PlayerId, HpkePublicKey>
        > {
        val pairs = LinkedHashMap<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>()
        val pubs = LinkedHashMap<PlayerId, HpkePublicKey>()
        for (p in participants) {
            val kp = PrivatePayloadSealer.generateRecipientKeyPair()
            pairs[p.playerId] = kp
            pubs[p.playerId] = kp.exportPublicKey()
        }
        return pairs to pubs
    }

    private fun makeContext(participants: List<GameParticipantSnapshot>, logIndex: Long = 1L): GameSessionContext =
        GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = participants.first().playerId,
            participants = participants.associateBy { it.playerId },
            logIndex = logIndex,
            logTerm = 1L
        )

    private fun dummyNightPacket(tag: Int): ByteArray =
        byteArrayOf(0x42, tag.toByte(), 0x11, 0x22)

    @Test
    fun roleDistribution_isBalancedFor5_7_10_and12Players() {
        val r5 = MafiaDealGenerator.buildBalancedRoleList(5, enableSniper = true)
        assertEquals(5, r5.size)
        assertEquals(1, r5.count { it == MafiaRole.GODFATHER })
        assertEquals(0, r5.count { it == MafiaRole.MAFIA })
        assertEquals(1, r5.count { it == MafiaRole.DOCTOR })
        assertEquals(1, r5.count { it == MafiaRole.DETECTIVE })
        assertEquals(0, r5.count { it == MafiaRole.SNIPER })
        assertEquals(2, r5.count { it == MafiaRole.CITIZEN })

        val r7 = MafiaDealGenerator.buildBalancedRoleList(7, enableSniper = true)
        assertEquals(7, r7.size)
        assertEquals(1, r7.count { it == MafiaRole.GODFATHER })
        assertEquals(1, r7.count { it == MafiaRole.MAFIA })
        assertEquals(1, r7.count { it == MafiaRole.DOCTOR })
        assertEquals(1, r7.count { it == MafiaRole.DETECTIVE })
        assertEquals(1, r7.count { it == MafiaRole.SNIPER })
        assertEquals(2, r7.count { it == MafiaRole.CITIZEN })

        val r7NoSniper = MafiaDealGenerator.buildBalancedRoleList(7, enableSniper = false)
        assertEquals(0, r7NoSniper.count { it == MafiaRole.SNIPER })
        assertEquals(3, r7NoSniper.count { it == MafiaRole.CITIZEN })

        val r10 = MafiaDealGenerator.buildBalancedRoleList(10, enableSniper = true)
        assertEquals(10, r10.size)
        assertEquals(3, r10.count { it.isMafiaTeam })
        assertEquals(1, r10.count { it == MafiaRole.GODFATHER })
        assertEquals(2, r10.count { it == MafiaRole.MAFIA })
        assertEquals(1, r10.count { it == MafiaRole.DOCTOR })
        assertEquals(1, r10.count { it == MafiaRole.DETECTIVE })
        assertEquals(1, r10.count { it == MafiaRole.SNIPER })
        assertEquals(4, r10.count { it == MafiaRole.CITIZEN })

        val r12 = MafiaDealGenerator.buildBalancedRoleList(12, enableSniper = true)
        assertEquals(12, r12.size)
        assertEquals(4, r12.count { it.isMafiaTeam })
        assertEquals(1, r12.count { it == MafiaRole.GODFATHER })
        assertEquals(3, r12.count { it == MafiaRole.MAFIA })
        assertEquals(1, r12.count { it == MafiaRole.DOCTOR })
        assertEquals(1, r12.count { it == MafiaRole.DETECTIVE })
        assertEquals(1, r12.count { it == MafiaRole.SNIPER })
        assertEquals(5, r12.count { it == MafiaRole.CITIZEN })
    }

    @Test
    fun configValidation_andRawMapRoundTrip() {
        val cfg = MafiaConfig(
            dayDiscussionSeconds = 90,
            dayVotingSeconds = 25,
            defenseSeconds = 40,
            nightActionsSeconds = 30,
            enableDefensePhase = false,
            enableSniper = true,
            doctorMaxSelfSaves = 2,
            revealEliminatedRole = false,
            preventConsecutiveDoctorSave = false
        )
        val raw = cfg.toRawConfigMap()
        val parsed = MafiaConfig.fromRawConfigMap(raw).getOrThrow()
        assertEquals(cfg.dayDiscussionSeconds, parsed.dayDiscussionSeconds)
        assertEquals(cfg.dayVotingSeconds, parsed.dayVotingSeconds)
        assertEquals(cfg.defenseSeconds, parsed.defenseSeconds)
        assertEquals(cfg.nightActionsSeconds, parsed.nightActionsSeconds)
        assertEquals(cfg.enableDefensePhase, parsed.enableDefensePhase)
        assertEquals(cfg.enableSniper, parsed.enableSniper)
        assertEquals(cfg.doctorMaxSelfSaves, parsed.doctorMaxSelfSaves)
        assertEquals(cfg.revealEliminatedRole, parsed.revealEliminatedRole)
        assertEquals(cfg.preventConsecutiveDoctorSave, parsed.preventConsecutiveDoctorSave)

        assertTrue(cfg.validate(5) is ConfigValidationResult.Valid)
        assertTrue(cfg.validate(12) is ConfigValidationResult.Valid)
        assertTrue(cfg.validate(4) is ConfigValidationResult.Invalid)
        assertTrue(cfg.validate(13) is ConfigValidationResult.Invalid)
        assertTrue(cfg.copy(doctorMaxSelfSaves = 5).validate(7) is ConfigValidationResult.Invalid)
    }

    @Test
    fun binaryCodecs_roundTripAllPayloadsAndCommands() {
        val cfg = MafiaConfig()
        assertEquals(cfg, MafiaConfigCodec.decode(MafiaConfigCodec.encode(cfg)))

        val roleCard = MafiaPrivateRoleCard(
            role = MafiaRole.GODFATHER,
            mafiaTeammateIds = listOf(PlayerId("p2"), PlayerId("p3"))
        )
        assertEquals(roleCard, MafiaPrivateRoleCardCodec.decode(MafiaPrivateRoleCardCodec.encode(roleCard)))

        val detReport = MafiaPrivateDetectiveReport(2, PlayerId("p4"), true)
        assertEquals(detReport, MafiaPrivateDetectiveReportCodec.decode(MafiaPrivateDetectiveReportCodec.encode(detReport)))

        val nightAction = MafiaNightActionPayload(1, PlayerId("p5"), MafiaNightActionType.DOCTOR_SAVE, PlayerId("p6"))
        assertEquals(nightAction, MafiaNightActionPayloadCodec.decode(MafiaNightActionPayloadCodec.encode(nightAction)))

        val sleepAction = MafiaNightActionPayload(1, PlayerId("p7"), MafiaNightActionType.CITIZEN_SLEEP, null)
        assertEquals(sleepAction, MafiaNightActionPayloadCodec.decode(MafiaNightActionPayloadCodec.encode(sleepAction)))

        val reveal = MafiaRevealPayload(
            mapOf(
                PlayerId("p1") to MafiaRole.GODFATHER,
                PlayerId("p2") to MafiaRole.MAFIA,
                PlayerId("p3") to MafiaRole.DOCTOR,
                PlayerId("p4") to MafiaRole.DETECTIVE,
                PlayerId("p5") to MafiaRole.CITIZEN
            )
        )
        assertEquals(reveal, MafiaRevealPayloadCodec.decode(MafiaRevealPayloadCodec.encode(reveal)))

        val salt = ByteArray(32) { (it + 7).toByte() }
        val bundle = MafiaDealerSecretBundle(
            revealPayload = reveal,
            salt = salt,
            doctorSelfSavesUsed = 1,
            lastDoctorSaveTargetId = PlayerId("p3"),
            sniperShotUsed = true
        )
        assertEquals(bundle, MafiaDealerSecretBundleCodec.decode(MafiaDealerSecretBundleCodec.encode(bundle)))

        val report = MafiaMorningReport(
            roundNumber = 2,
            eliminatedPlayerIds = listOf(PlayerId("p5")),
            wasQuietNight = false,
            revealedRolesByPlayerId = mapOf(PlayerId("p5") to MafiaRole.CITIZEN),
            summaryFa = "حذف شد"
        )
        assertEquals(report, MafiaMorningReportCodec.decode(MafiaMorningReportCodec.encode(report)))

        val hash = ByteArray(32) { it.toByte() }
        val commands = listOf(
            MafiaCommand.CommitSealedRoleDeal(
                dealerPlayerId = PlayerId("p1"),
                sealedRoleCardsByPlayer = (1..5).associate { PlayerId("p$it") to byteArrayOf(it.toByte(), 9) },
                dealerSealedRevealEnvelope = byteArrayOf(1, 2, 3),
                revealCommitmentHash = hash,
                nowLogicalMs = 1_000L
            ),
            MafiaCommand.AcknowledgeRoleSeen(PlayerId("p1"), 1_050L),
            MafiaCommand.ExpireRoleRevealGrace(46_000L),
            MafiaCommand.AdvanceDiscussion(PlayerId("p1"), 1, 50_000L),
            MafiaCommand.ExpireDiscussionTimer(1, 130_000L),
            MafiaCommand.CastDayVote(PlayerId("p1"), 1, PlayerId("p2"), 131_000L),
            MafiaCommand.CastDayVote(PlayerId("p2"), 1, null, 132_000L),
            MafiaCommand.FinalizeDayVoting(1, true, 160_000L),
            MafiaCommand.FinishDefense(PlayerId("p2"), 1, 165_000L),
            MafiaCommand.CastEliminationVote(PlayerId("p1"), 1, true, 166_000L),
            MafiaCommand.FinalizeEliminationVote(1, false, 170_000L),
            MafiaCommand.CommitDayEliminationResult(1, PlayerId("p2"), MafiaRole.MAFIA, reveal, salt, 171_000L),
            MafiaCommand.SubmitSealedNightAction(PlayerId("p1"), 1, byteArrayOf(7, 8, 9), 180_000L),
            MafiaCommand.ExpireNightActionsTimer(1, 220_000L),
            MafiaCommand.CommitNightResolution(1, report, byteArrayOf(5, 6), byteArrayOf(3, 4), reveal, salt, 225_000L),
            MafiaCommand.AdvanceAfterMorningReport(PlayerId("p1"), 1, 230_000L),
            MafiaCommand.ExpireMorningReportTimer(1, 240_000L),
            MafiaCommand.CancelDealerUnavailable(250_000L)
        )

        for (cmd in commands) {
            val encoded = MafiaBinaryCodec.encodePayload(cmd)
            assertEquals(cmd, MafiaBinaryCodec.decodePayload(encoded))
            val env = MafiaBinaryCodec.encodeToEnvelope(cmd)
            assertEquals(cmd, MafiaBinaryCodec.decodeFromEnvelope(env))
        }

        // Invalid magic rejected
        val badMagic = MafiaBinaryCodec.encodePayload(MafiaCommand.AcknowledgeRoleSeen(PlayerId("p1"), 10L))
        badMagic[0] = 0x00
        val failed = runCatching { MafiaBinaryCodec.decodePayload(badMagic) }
        assertTrue(failed.exceptionOrNull() is PayloadEnvelopeCodecException)
    }

    @Test
    fun hpkeConfidentiality_isolatesRolesTeammatesNightActionsAndDetectiveReports() {
        val participants = makeParticipants(7)
        val (keyPairs, pubKeys) = makeKeys(participants)
        val dealerId = PlayerId("p1")
        val roles = mapOf(
            PlayerId("p1") to MafiaRole.GODFATHER,
            PlayerId("p2") to MafiaRole.MAFIA,
            PlayerId("p3") to MafiaRole.DOCTOR,
            PlayerId("p4") to MafiaRole.DETECTIVE,
            PlayerId("p5") to MafiaRole.SNIPER,
            PlayerId("p6") to MafiaRole.CITIZEN,
            PlayerId("p7") to MafiaRole.CITIZEN
        )
        val sm = MafiaStateMachine(MafiaConfig(), participants, matchSeed)
        val deal = MafiaDealGenerator.sealExplicitRoleDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            roleByPlayer = roles,
            dealerPlayerId = dealerId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L
        ).getOrThrow()

        assertTrue(sm.applyCommand(makeContext(participants), actionId(), deal.command) is GameTransitionOutcome.Applied)

        // Zero plaintext leak in public state (excluding config property names such as enableSniper)
        assertTrue(sm.state.finalRevealedRolesByPlayerId.isEmpty())
        assertTrue(sm.state.eliminatedHistory.isEmpty())
        assertTrue(sm.state.sealedDetectiveReportsByNight.isEmpty())
        assertNull(sm.state.lastMorningReport)
        val rawStateCiphertexts = buildList {
            addAll(sm.state.sealedRoleCardsByPlayer.values)
            add(sm.state.dealerSealedRevealEnvelope)
        }.map { String(it, Charsets.ISO_8859_1).lowercase() }
        for (secretTerm in listOf("godfather", "detective", "sniper", "doctor", "citizen")) {
            assertTrue(
                "Ciphertext must not leak plaintext role '$secretTerm'",
                rawStateCiphertexts.none { it.contains(secretTerm) }
            )
        }

        // Teammate isolation: Mafia sees teammates, Citizens see empty list
        val gfCard = MafiaDealGenerator.openLocalRoleCard(
            roomId, sm.state, PlayerId("p1"), keyPairs.getValue(PlayerId("p1"))
        ).getOrThrow()
        assertEquals(MafiaRole.GODFATHER, gfCard.role)
        assertEquals(listOf(PlayerId("p2")), gfCard.mafiaTeammateIds)

        val mafiaCard = MafiaDealGenerator.openLocalRoleCard(
            roomId, sm.state, PlayerId("p2"), keyPairs.getValue(PlayerId("p2"))
        ).getOrThrow()
        assertEquals(MafiaRole.MAFIA, mafiaCard.role)
        assertEquals(listOf(PlayerId("p1")), mafiaCard.mafiaTeammateIds)

        for (cid in listOf("p3", "p4", "p5", "p6", "p7").map(::PlayerId)) {
            val card = MafiaDealGenerator.openLocalRoleCard(
                roomId, sm.state, cid, keyPairs.getValue(cid)
            ).getOrThrow()
            assertEquals(roles.getValue(cid), card.role)
            assertTrue("Citizen role $cid must never see mafia teammates", card.mafiaTeammateIds.isEmpty())
        }

        // Cross-player decryption fails
        val wrongOpen = MafiaDealGenerator.openLocalRoleCard(
            roomId, sm.state, PlayerId("p2"), keyPairs.getValue(PlayerId("p3"))
        )
        assertTrue(wrongOpen.isFailure)

        // Uniform HPKE-sealed night action packet (Citizen sleep) opens ONLY for dealer
        val citizenSleep = MafiaNightActionPayload(1, PlayerId("p6"), MafiaNightActionType.CITIZEN_SLEEP, null)
        val sealedSleep = MafiaDealGenerator.sealNightActionForDealer(
            roomId, sm.state.matchId, dealerId, pubKeys.getValue(dealerId), citizenSleep
        ).getOrThrow()
        val openedSleep = MafiaDealGenerator.openNightActionByDealer(
            roomId, sm.state.matchId, 1, dealerId, keyPairs.getValue(dealerId), sealedSleep
        ).getOrThrow()
        assertEquals(citizenSleep, openedSleep)
        assertTrue(
            MafiaDealGenerator.openNightActionByDealer(
                roomId, sm.state.matchId, 1, dealerId, keyPairs.getValue(PlayerId("p3")), sealedSleep
            ).isFailure
        )

        // HPKE-sealed Detective report opens ONLY for Detective
        val detReport = MafiaPrivateDetectiveReport(1, PlayerId("p1"), isMafiaResult = false)
        val sealedDet = MafiaDealGenerator.sealDetectiveReportForPlayer(
            roomId, sm.state.matchId, PlayerId("p4"), pubKeys.getValue(PlayerId("p4")), detReport
        ).getOrThrow()
        assertEquals(
            detReport,
            MafiaDealGenerator.openLocalDetectiveReport(
                roomId, sm.state.matchId, 1, PlayerId("p4"), keyPairs.getValue(PlayerId("p4")), sealedDet
            ).getOrThrow()
        )
        assertTrue(
            MafiaDealGenerator.openLocalDetectiveReport(
                roomId, sm.state.matchId, 1, PlayerId("p4"), keyPairs.getValue(PlayerId("p2")), sealedDet
            ).isFailure
        )

        // Dealer secret bundle round-trips updated state
        val updatedBundle = deal.secretBundle.copy(
            doctorSelfSavesUsed = 1,
            lastDoctorSaveTargetId = PlayerId("p3"),
            sniperShotUsed = true
        )
        val resealed = MafiaDealGenerator.sealUpdatedDealerSecretBundle(
            roomId, sm.state.matchId, dealerId, pubKeys.getValue(dealerId), updatedBundle
        ).getOrThrow()
        val reopened = MafiaDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = sm.state.copy(dealerSealedRevealEnvelope = resealed),
            dealerPlayerId = dealerId,
            dealerHpkeKeyPair = keyPairs.getValue(dealerId)
        ).getOrThrow()
        assertEquals(updatedBundle, reopened)
    }

    @Test
    fun fullDayVote_defense_elimination_citizenWin_andValidation() {
        val participants = makeParticipants(5)
        val (_, pubKeys) = makeKeys(participants)
        val ctx = makeContext(participants)
        val dealerId = PlayerId("p1")
        val roles = mapOf(
            PlayerId("p1") to MafiaRole.GODFATHER,
            PlayerId("p2") to MafiaRole.DOCTOR,
            PlayerId("p3") to MafiaRole.DETECTIVE,
            PlayerId("p4") to MafiaRole.CITIZEN,
            PlayerId("p5") to MafiaRole.CITIZEN
        )
        val sm = MafiaStateMachine(MafiaConfig(enableDefensePhase = true), participants, matchSeed)
        val deal = MafiaDealGenerator.sealExplicitRoleDeal(
            roomId, sm.state.matchId, roles, dealerId, pubKeys, 1_000L
        ).getOrThrow()

        // Out-of-phase rejection before dealing
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p2"), 1, PlayerId("p1"), 1_000L))
                is GameTransitionOutcome.Rejected
        )

        assertTrue(sm.applyCommand(ctx, actionId(), deal.command) is GameTransitionOutcome.Applied)
        assertEquals(MafiaPhase.ROLE_REVEAL, sm.state.phase)

        // Idempotent ActionId
        val ackId = actionId()
        assertTrue(sm.applyCommand(ctx, ackId, MafiaCommand.AcknowledgeRoleSeen(PlayerId("p1"), 1_100L)) is GameTransitionOutcome.Applied)
        val dup = sm.applyCommand(ctx, ackId, MafiaCommand.AcknowledgeRoleSeen(PlayerId("p1"), 1_100L))
        assertEquals(GameTransitionOutcome.Applied("DUPLICATE_ACTION_ID_IGNORED"), dup)

        for (i in 2..5) {
            sm.applyCommand(ctx, actionId(), MafiaCommand.AcknowledgeRoleSeen(PlayerId("p$i"), 1_100L + i))
        }
        assertEquals(MafiaPhase.DAY_DISCUSSION, sm.state.phase)

        // Majority skip moves to DAY_VOTING (3/5)
        sm.applyCommand(ctx, actionId(), MafiaCommand.AdvanceDiscussion(PlayerId("p2"), 1, 2_000L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.AdvanceDiscussion(PlayerId("p3"), 1, 2_100L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.AdvanceDiscussion(PlayerId("p4"), 1, 2_200L))
        assertEquals(MafiaPhase.DAY_VOTING, sm.state.phase)

        // Self-vote and duplicate vote rejected
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p1"), 1, PlayerId("p1"), 3_000L))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p2"), 1, PlayerId("p1"), 3_100L))
                is GameTransitionOutcome.Applied
        )
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p2"), 1, PlayerId("p3"), 3_150L))
                is GameTransitionOutcome.Rejected
        )
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p3"), 1, PlayerId("p1"), 3_200L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p4"), 1, PlayerId("p1"), 3_300L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p5"), 1, null, 3_400L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p1"), 1, PlayerId("p2"), 3_500L))

        assertEquals(MafiaPhase.DEFENSE, sm.state.phase)
        assertEquals(PlayerId("p1"), sm.state.nominatedPlayerId)

        // Non-speaker cannot end defense early
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.FinishDefense(PlayerId("p2"), 1, 4_000L))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.FinishDefense(PlayerId("p1"), 1, 4_500L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(MafiaPhase.ELIMINATION_VOTE, sm.state.phase)

        // Nominee cannot vote on self
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.CastEliminationVote(PlayerId("p1"), 1, false, 5_000L))
                is GameTransitionOutcome.Rejected
        )
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastEliminationVote(PlayerId("p2"), 1, true, 5_100L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastEliminationVote(PlayerId("p3"), 1, true, 5_200L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastEliminationVote(PlayerId("p4"), 1, true, 5_300L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastEliminationVote(PlayerId("p5"), 1, false, 5_400L))

        assertEquals(PlayerId("p1"), sm.state.pendingDayEliminationPlayerId)

        // Tampered reveal commitment rejected
        val tampered = deal.secretBundle.revealPayload.copy(
            roleByPlayerId = roles.toMutableMap().apply { put(PlayerId("p1"), MafiaRole.CITIZEN) }
        )
        val badCommit = sm.applyCommand(
            ctx,
            actionId(),
            MafiaCommand.CommitDayEliminationResult(
                dayRound = 1,
                eliminatedPlayerId = PlayerId("p1"),
                revealedRole = MafiaRole.GODFATHER,
                finalRevealPayload = tampered,
                salt = deal.secretBundle.salt,
                nowLogicalMs = 6_000L
            )
        )
        assertEquals(GameTransitionOutcome.Rejected("INVALID_REVEAL_COMMITMENT"), badCommit)

        // Authentic reveal finishes game with Citizens win
        val winOutcome = sm.applyCommand(
            ctx,
            actionId(),
            MafiaCommand.CommitDayEliminationResult(
                dayRound = 1,
                eliminatedPlayerId = PlayerId("p1"),
                revealedRole = MafiaRole.GODFATHER,
                finalRevealPayload = deal.secretBundle.revealPayload,
                salt = deal.secretBundle.salt,
                nowLogicalMs = 6_100L
            )
        )
        assertTrue(winOutcome is GameTransitionOutcome.Applied)
        assertEquals(MafiaPhase.FINISHED, sm.state.phase)
        assertEquals(MafiaWinnerTeam.CITIZENS, sm.state.winnerTeam)
        assertEquals(MafiaTerminationReason.CITIZENS_ELIMINATED_ALL_MAFIA, sm.state.terminationReason)
        assertEquals(roles, sm.state.finalRevealedRolesByPlayerId)
        assertEquals(5, sm.finalStandings.size)
        assertEquals(1, sm.finalStandings.first().rank)
    }

    @Test
    fun nightResolution_doctorSave_selfSaveLimit_consecutiveRule_detective_godfatherTie_sniper() {
        val cfg = MafiaConfig(doctorMaxSelfSaves = 1, preventConsecutiveDoctorSave = true, revealEliminatedRole = true)
        val roles = mapOf(
            PlayerId("p1") to MafiaRole.GODFATHER,
            PlayerId("p2") to MafiaRole.MAFIA,
            PlayerId("p3") to MafiaRole.DOCTOR,
            PlayerId("p4") to MafiaRole.DETECTIVE,
            PlayerId("p5") to MafiaRole.SNIPER,
            PlayerId("p6") to MafiaRole.CITIZEN,
            PlayerId("p7") to MafiaRole.CITIZEN
        )
        val alive = roles.keys

        // Case 1: Godfather breaks tie (p1 votes p6, p2 votes p7) + Doctor saves p6 (quiet night!) + Detective inspects Godfather -> false
        val case1 = MafiaDealGenerator.resolveNightActions(
            nightRound = 1,
            config = cfg,
            roleByPlayerId = roles,
            alivePlayerIds = alive,
            actionsByPlayerId = mapOf(
                PlayerId("p1") to MafiaNightActionPayload(1, PlayerId("p1"), MafiaNightActionType.MAFIA_VOTE_KILL, PlayerId("p6")),
                PlayerId("p2") to MafiaNightActionPayload(1, PlayerId("p2"), MafiaNightActionType.MAFIA_VOTE_KILL, PlayerId("p7")),
                PlayerId("p3") to MafiaNightActionPayload(1, PlayerId("p3"), MafiaNightActionType.DOCTOR_SAVE, PlayerId("p6")),
                PlayerId("p4") to MafiaNightActionPayload(1, PlayerId("p4"), MafiaNightActionType.DETECTIVE_INSPECT, PlayerId("p1")),
                PlayerId("p5") to MafiaNightActionPayload(1, PlayerId("p5"), MafiaNightActionType.CITIZEN_SLEEP, null)
            )
        )
        assertEquals(PlayerId("p6"), case1.mafiaKillTargetId)
        assertEquals(PlayerId("p6"), case1.doctorSavedTargetId)
        assertTrue(case1.morningReport.wasQuietNight)
        assertTrue(case1.morningReport.eliminatedPlayerIds.isEmpty())
        assertNotNull(case1.detectiveReport)
        assertFalse("Godfather must appear negative to Detective", case1.detectiveReport!!.isMafiaResult)

        // Case 2: Consecutive doctor save disallowed + Detective inspects regular Mafia -> true + Sniper shoots Mafia -> Mafia eliminated
        val case2 = MafiaDealGenerator.resolveNightActions(
            nightRound = 2,
            config = cfg,
            roleByPlayerId = roles,
            alivePlayerIds = alive,
            actionsByPlayerId = mapOf(
                PlayerId("p1") to MafiaNightActionPayload(2, PlayerId("p1"), MafiaNightActionType.MAFIA_VOTE_KILL, PlayerId("p6")),
                PlayerId("p3") to MafiaNightActionPayload(2, PlayerId("p3"), MafiaNightActionType.DOCTOR_SAVE, PlayerId("p6")),
                PlayerId("p4") to MafiaNightActionPayload(2, PlayerId("p4"), MafiaNightActionType.DETECTIVE_INSPECT, PlayerId("p2")),
                PlayerId("p5") to MafiaNightActionPayload(2, PlayerId("p5"), MafiaNightActionType.SNIPER_SHOOT, PlayerId("p2"))
            ),
            lastDoctorSaveTargetId = PlayerId("p6")
        )
        assertFalse("Back-to-back doctor save must be rejected", case2.doctorSaveAccepted)
        assertNull(case2.doctorSavedTargetId)
        assertTrue(case2.updatedSniperShotUsed)
        assertEquals(true, case2.sniperHitMafia)
        assertEquals(listOf(PlayerId("p2"), PlayerId("p6")), case2.morningReport.eliminatedPlayerIds)
        assertTrue("Regular Mafia must appear positive to Detective", case2.detectiveReport!!.isMafiaResult)

        // Case 3: Doctor self-save allowed once, rejected on 2nd attempt + Sniper shoots Citizen -> Sniper self-eliminated
        val selfSaveOk = MafiaDealGenerator.resolveNightActions(
            nightRound = 1,
            config = cfg,
            roleByPlayerId = roles,
            alivePlayerIds = alive,
            actionsByPlayerId = mapOf(
                PlayerId("p1") to MafiaNightActionPayload(1, PlayerId("p1"), MafiaNightActionType.MAFIA_VOTE_KILL, PlayerId("p3")),
                PlayerId("p3") to MafiaNightActionPayload(1, PlayerId("p3"), MafiaNightActionType.DOCTOR_SAVE, PlayerId("p3")),
                PlayerId("p5") to MafiaNightActionPayload(1, PlayerId("p5"), MafiaNightActionType.SNIPER_SHOOT, PlayerId("p7"))
            ),
            doctorSelfSavesUsed = 0
        )
        assertTrue(selfSaveOk.doctorSaveAccepted)
        assertEquals(1, selfSaveOk.updatedDoctorSelfSavesUsed)
        assertEquals(false, selfSaveOk.sniperHitMafia)
        assertEquals(listOf(PlayerId("p5")), selfSaveOk.morningReport.eliminatedPlayerIds)

        val selfSaveBlocked = MafiaDealGenerator.resolveNightActions(
            nightRound = 3,
            config = cfg,
            roleByPlayerId = roles,
            alivePlayerIds = alive,
            actionsByPlayerId = mapOf(
                PlayerId("p1") to MafiaNightActionPayload(3, PlayerId("p1"), MafiaNightActionType.MAFIA_VOTE_KILL, PlayerId("p3")),
                PlayerId("p3") to MafiaNightActionPayload(3, PlayerId("p3"), MafiaNightActionType.DOCTOR_SAVE, PlayerId("p3"))
            ),
            doctorSelfSavesUsed = 1,
            lastDoctorSaveTargetId = PlayerId("p6")
        )
        assertFalse("Second self-save must be blocked when limit is 1", selfSaveBlocked.doctorSaveAccepted)
        assertEquals(listOf(PlayerId("p3")), selfSaveBlocked.morningReport.eliminatedPlayerIds)
    }

    @Test
    fun fullNightLoop_mafiaParityWin_andDeadPlayerRejection() {
        val participants = makeParticipants(5)
        val (_, pubKeys) = makeKeys(participants)
        val ctx = makeContext(participants)
        val dealerId = PlayerId("p1")
        val roles = mapOf(
            PlayerId("p1") to MafiaRole.GODFATHER,
            PlayerId("p2") to MafiaRole.DOCTOR,
            PlayerId("p3") to MafiaRole.DETECTIVE,
            PlayerId("p4") to MafiaRole.CITIZEN,
            PlayerId("p5") to MafiaRole.CITIZEN
        )
        val sm = MafiaStateMachine(MafiaConfig(enableDefensePhase = false), participants, matchSeed)
        val deal = MafiaDealGenerator.sealExplicitRoleDeal(
            roomId, sm.state.matchId, roles, dealerId, pubKeys, 1_000L
        ).getOrThrow()

        sm.applyCommand(ctx, actionId(), deal.command)
        for (i in 1..5) {
            sm.applyCommand(ctx, actionId(), MafiaCommand.AcknowledgeRoleSeen(PlayerId("p$i"), 1_100L))
        }
        // Day 1: eliminate Citizen p4 directly (defense disabled)
        sm.applyCommand(ctx, actionId(), MafiaCommand.ExpireDiscussionTimer(1, sm.state.phaseDeadlineLogicalMs))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p1"), 1, PlayerId("p4"), 130_000L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p2"), 1, PlayerId("p4"), 130_100L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p3"), 1, PlayerId("p4"), 130_200L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p4"), 1, PlayerId("p1"), 130_300L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p5"), 1, PlayerId("p4"), 130_400L))
        assertEquals(PlayerId("p4"), sm.state.pendingDayEliminationPlayerId)

        assertTrue(
            sm.applyCommand(
                ctx,
                actionId(),
                MafiaCommand.CommitDayEliminationResult(1, PlayerId("p4"), MafiaRole.CITIZEN, nowLogicalMs = 131_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(MafiaPhase.NIGHT_ACTIONS, sm.state.phase)

        // Dead player p4 rejected during night
        assertTrue(
            sm.applyCommand(
                ctx,
                actionId(),
                MafiaCommand.SubmitSealedNightAction(PlayerId("p4"), 1, dummyNightPacket(4), 132_000L)
            ) is GameTransitionOutcome.Rejected
        )

        // Remaining 4 alive players submit uniform sealed night packets
        val aliveNight1 = listOf("p1", "p2", "p3", "p5").map(::PlayerId)
        for ((idx, pid) in aliveNight1.withIndex()) {
            assertTrue(
                sm.applyCommand(
                    ctx,
                    actionId(),
                    MafiaCommand.SubmitSealedNightAction(pid, 1, dummyNightPacket(idx + 1), 133_000L + idx)
                ) is GameTransitionOutcome.Applied
            )
        }
        assertEquals(MafiaPhase.NIGHT_RESOLVE_PENDING, sm.state.phase)

        // Night 1 kills p5 -> 3 alive (1 Mafia p1 vs 2 Citizens p2, p3) -> not over yet -> MORNING_REPORT
        val night1Report = MafiaMorningReport(
            roundNumber = 1,
            eliminatedPlayerIds = listOf(PlayerId("p5")),
            wasQuietNight = false,
            revealedRolesByPlayerId = mapOf(PlayerId("p5") to MafiaRole.CITIZEN),
            summaryFa = "بازیکن ۵ حذف شد."
        )
        assertTrue(
            sm.applyCommand(
                ctx,
                actionId(),
                MafiaCommand.CommitNightResolution(1, night1Report, nowLogicalMs = 135_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(MafiaPhase.MORNING_REPORT, sm.state.phase)
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.AdvanceAfterMorningReport(PlayerId("p1"), 1, 136_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(MafiaPhase.MORNING_REPORT, sm.state.phase)
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.AdvanceAfterMorningReport(PlayerId("p2"), 1, 136_500L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(MafiaPhase.DAY_DISCUSSION, sm.state.phase)
        assertEquals(2, sm.state.dayRound)

        // Dead player p4 rejected during Day 2
        assertTrue(
            sm.applyCommand(ctx, actionId(), MafiaCommand.AdvanceDiscussion(PlayerId("p4"), 2, 137_000L))
                is GameTransitionOutcome.Rejected
        )

        // Day 2 tie -> no lynch -> Night 2
        sm.applyCommand(ctx, actionId(), MafiaCommand.ExpireDiscussionTimer(2, sm.state.phaseDeadlineLogicalMs))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p1"), 2, PlayerId("p2"), 300_000L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p2"), 2, PlayerId("p1"), 300_100L))
        sm.applyCommand(ctx, actionId(), MafiaCommand.CastDayVote(PlayerId("p3"), 2, null, 300_200L))
        assertEquals(MafiaPhase.NIGHT_ACTIONS, sm.state.phase)

        for ((idx, pid) in listOf("p1", "p2", "p3").map(::PlayerId).withIndex()) {
            sm.applyCommand(
                ctx,
                actionId(),
                MafiaCommand.SubmitSealedNightAction(pid, 2, dummyNightPacket(10 + idx), 301_000L + idx)
            )
        }
        assertEquals(MafiaPhase.NIGHT_RESOLVE_PENDING, sm.state.phase)

        // Night 2 kills p3 -> 2 alive (1 Mafia p1 vs 1 Citizen p2) -> MAFIA PARITY WIN!
        val night2Report = MafiaMorningReport(
            roundNumber = 2,
            eliminatedPlayerIds = listOf(PlayerId("p3")),
            wasQuietNight = false,
            revealedRolesByPlayerId = mapOf(PlayerId("p3") to MafiaRole.DETECTIVE),
            summaryFa = "بازیکن ۳ حذف شد."
        )
        val finishOutcome = sm.applyCommand(
            ctx,
            actionId(),
            MafiaCommand.CommitNightResolution(
                nightRound = 2,
                morningReport = night2Report,
                finalRevealPayload = deal.secretBundle.revealPayload,
                salt = deal.secretBundle.salt,
                nowLogicalMs = 305_000L
            )
        )
        assertTrue(finishOutcome is GameTransitionOutcome.Applied)
        assertEquals(MafiaPhase.FINISHED, sm.state.phase)
        assertEquals(MafiaWinnerTeam.MAFIA, sm.state.winnerTeam)
        assertEquals(MafiaTerminationReason.MAFIA_REACHED_PARITY, sm.state.terminationReason)
        assertEquals(1, sm.finalStandings.first().rank)
        assertEquals(PlayerId("p1"), sm.finalStandings.first().playerId)
        assertEquals(4, sm.finalStandings.first().totalScore) // 3 win + 1 alive
    }

    @Test
    fun leaveDuringDayDiscussionVotingDefenseAndMorningReport_advancesCleanlyWithoutDeadlock() {
        val participants = makeParticipants(7).toMutableList()
        val (keys, pubs) = makeKeys(participants)
        val sm = MafiaStateMachine(
            config = MafiaConfig(revealEliminatedRole = true, dayDiscussionSeconds = 120, dayVotingSeconds = 60, defenseSeconds = 45),
            initialParticipants = participants,
            matchSeed = matchSeed
        )
        var logIdx = 1L
        fun ctx() = makeContext(participants, logIdx++)

        val deal = MafiaDealGenerator.generateAndSealRoleDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            config = sm.state.config,
            participants = participants.associateBy { it.playerId },
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pubs,
            nowLogicalMs = 1_000L
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx(), actionId(), deal.command) is GameTransitionOutcome.Applied)

        val roles = deal.secretBundle.revealPayload.roleByPlayerId
        val citizens = roles.filterValues { it == MafiaRole.CITIZEN }.keys.toList()
        assertTrue(citizens.size >= 2)
        val leavingA = citizens[0]
        val leavingB = citizens[1]

        // Move through ROLE_REVEAL into DAY_DISCUSSION
        for (p in participants) {
            assertTrue(
                sm.applyCommand(ctx(), actionId(), MafiaCommand.AcknowledgeRoleSeen(p.playerId, 2_000L))
                    is GameTransitionOutcome.Applied
            )
        }
        assertEquals(MafiaPhase.DAY_DISCUSSION, sm.state.phase)

        // With 7 alive, majority = 4. Have 3 non-leaving players vote skip, then remove leavingA (6 alive -> still 4).
        val voters = participants.map { it.playerId }.filter { it != leavingA && it != leavingB }
        for (i in 0 until 3) {
            assertTrue(
                sm.applyCommand(ctx(), actionId(), MafiaCommand.AdvanceDiscussion(voters[i], 1, 3_000L + i))
                    is GameTransitionOutcome.Applied
            )
        }
        assertEquals(MafiaPhase.DAY_DISCUSSION, sm.state.phase)

        // Remove leavingA -> 6 alive (majority 4 -> stays in DAY_DISCUSSION)
        val idxA = participants.indexOfFirst { it.playerId == leavingA }
        participants[idxA] = participants[idxA].copy(status = ParticipantStatus.LEFT)
        assertNull(sm.onParticipantStatusChanged(ctx(), leavingA, ParticipantStatus.LEFT))
        assertEquals(MafiaPhase.DAY_DISCUSSION, sm.state.phase)

        // Remove leavingB -> 5 alive (majority 3 -> 3 existing skip votes now suffice, advances to DAY_VOTING!)
        val idxB = participants.indexOfFirst { it.playerId == leavingB }
        participants[idxB] = participants[idxB].copy(status = ParticipantStatus.LEFT)
        val skipAdvance = sm.onParticipantStatusChanged(ctx(), leavingB, ParticipantStatus.LEFT)
        assertTrue(skipAdvance is GameTransitionOutcome.Applied)
        assertEquals(MafiaPhase.DAY_VOTING, sm.state.phase)

        // DAY_VOTING: voters[1..3] vote for nominee (voters[0]), voters[0] votes for voters[1] (no self-vote),
        // then last unvoted player leaves -> resolves straight to DEFENSE with nominee = voters[0]
        val nominee = voters[0]
        val lastVoter = voters[4]
        assertTrue(
            sm.applyCommand(ctx(), actionId(), MafiaCommand.CastDayVote(voters[0], 1, voters[1], 4_000L))
                is GameTransitionOutcome.Applied
        )
        for (i in 1 until 4) {
            assertTrue(
                sm.applyCommand(ctx(), actionId(), MafiaCommand.CastDayVote(voters[i], 1, nominee, 4_000L + i))
                    is GameTransitionOutcome.Applied
            )
        }
        assertEquals(MafiaPhase.DAY_VOTING, sm.state.phase)

        val idxLast = participants.indexOfFirst { it.playerId == lastVoter }
        participants[idxLast] = participants[idxLast].copy(status = ParticipantStatus.KICKED)
        val voteAdvance = sm.onParticipantStatusChanged(ctx(), lastVoter, ParticipantStatus.KICKED)
        assertTrue(voteAdvance is GameTransitionOutcome.Applied)
        assertEquals(MafiaPhase.DEFENSE, sm.state.phase)
        assertEquals(nominee, sm.state.nominatedPlayerId)

        // DEFENSE: nominee leaves -> immediately advances to NIGHT_ACTIONS instead of deadlocking
        val idxNom = participants.indexOfFirst { it.playerId == nominee }
        participants[idxNom] = participants[idxNom].copy(status = ParticipantStatus.LEFT)
        val defenseAdvance = sm.onParticipantStatusChanged(ctx(), nominee, ParticipantStatus.LEFT)
        assertTrue(defenseAdvance is GameTransitionOutcome.Applied)
        assertEquals(MafiaPhase.NIGHT_ACTIONS, sm.state.phase)

        // Complete night with 3 remaining eligible players
        val remaining = sm.state.eligibleAliveActivePlayerIds().toList()
        assertEquals(3, remaining.size)
        for ((i, pid) in remaining.withIndex()) {
            assertTrue(
                sm.applyCommand(ctx(), actionId(), MafiaCommand.SubmitSealedNightAction(pid, 1, dummyNightPacket(20 + i), 5_000L + i))
                    is GameTransitionOutcome.Applied
            )
        }
        assertEquals(MafiaPhase.NIGHT_RESOLVE_PENDING, sm.state.phase)

        val quietReport = MafiaMorningReport(
            roundNumber = 1,
            eliminatedPlayerIds = emptyList(),
            wasQuietNight = true,
            revealedRolesByPlayerId = emptyMap(),
            summaryFa = "شب آرامی بود."
        )
        assertTrue(
            sm.applyCommand(ctx(), actionId(), MafiaCommand.CommitNightResolution(1, quietReport, nowLogicalMs = 6_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(MafiaPhase.MORNING_REPORT, sm.state.phase)

        // Single player ack MUST NOT skip MORNING_REPORT for 3 eligible players (majority = 2)
        assertTrue(
            sm.applyCommand(ctx(), actionId(), MafiaCommand.AdvanceAfterMorningReport(remaining[0], 1, 6_500L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(MafiaPhase.MORNING_REPORT, sm.state.phase)
        assertEquals(setOf(remaining[0]), sm.state.morningReportAckPlayers)

        // Second player ack reaches majority (2/3) -> advances to Day 2 DAY_DISCUSSION
        assertTrue(
            sm.applyCommand(ctx(), actionId(), MafiaCommand.AdvanceAfterMorningReport(remaining[1], 1, 6_600L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(MafiaPhase.DAY_DISCUSSION, sm.state.phase)
        assertEquals(2, sm.state.dayRound)
        assertTrue(sm.state.morningReportAckPlayers.isEmpty())
    }
}
