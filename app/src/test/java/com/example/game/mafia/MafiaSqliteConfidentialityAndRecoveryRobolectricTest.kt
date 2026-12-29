package com.example.game.mafia

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.PluginVerificationResult
import com.example.core.gameapi.PluginVerifier
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.data.local.raft.RaftLogDatabase
import com.example.data.local.raft.RoomRaftStorage
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.RoomAndGameStateMachine
import com.example.game.core.RoomGameCoordinator
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.IdempotentActionExecutor
import com.example.raft.core.LogicalClock
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftNode
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.ActionId
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.transport.RaftTransport
import com.example.security.PrivatePayloadSealer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * آزمون‌های حیاتی محرمانگی SQLite و بازیابی پس از کرش برای بازی «مافیا بدون راوی»:
 * ۱. تأیید منبع گرافیکی `img_mafia_game_1797855532510.jpg` و ثبت پلاگین در کاتالوگ ۱۲بازی.
 * ۲. اجرای بازی مافیا روی `RaftLogDatabase` واقعی تا `NIGHT_RESOLVE_PENDING` و `MORNING_REPORT`
 *    (شامل گزارش محرمانه استعلام کارآگاه حین ادامه بازی).
 * ۳. بازرسی مستقیم بایت‌های خام جدول `raft_log_entries` و اثبات نبود نقش‌ها، اهداف شبانه
 *    و نتیجه استعلام کارآگاه به‌صورت متن ساده در لاگ Raft/SQLite.
 * ۴. شبیه‌سازی کرش (بستن DB)، بازیابی کامل `MafiaMatchState`، رد قطعی `ActionId` تکراری،
 *    رمزگشایی مجدد فقط توسط گیرنده مجاز، و ادامه ایمن بازی تا `FINISHED`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MafiaSqliteConfidentialityAndRecoveryRobolectricTest {

    private lateinit var context: Context
    private val dbName = "test_jambazi_mafia_confidentiality_recovery.db"
    private var openDb: RaftLogDatabase? = null

    private val noOpTransport = object : RaftTransport {
        override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) = Unit
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        openDb?.close()
        openDb = null
        context.deleteDatabase(dbName)
    }

    private fun openSingleNodeCoordinator(
        nodeId: RaftNodeId,
        clock: LogicalClock
    ): Triple<RaftLogDatabase, RoomAndGameStateMachine, RoomGameCoordinator> {
        val db = RaftLogDatabase.create(context, dbName, allowMainThreadQueries = true)
        openDb = db
        val storage = RoomRaftStorage(db)
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))
        val composite = RoomAndGameStateMachine(gameRegistry = registry, isDurableStateMachine = false)
        val executor = IdempotentActionExecutor(delegate = composite, durableStorage = storage)
        val node = RaftNode(
            nodeId = nodeId,
            clusterConfig = RaftClusterConfig.fixedVoters(listOf(nodeId)),
            storage = storage,
            transport = noOpTransport,
            clock = clock,
            random = SeededRaftRandom(2502L),
            stateMachine = executor
        )
        clock.advanceBy(7_000L)
        node.tick()
        return Triple(db, composite, RoomGameCoordinator(node, composite))
    }

    @Test
    fun androidDrawableValidator_verifiesMafiaArtworkAndTwelveCatalogGames() {
        val validator = AndroidDrawableResourceValidator(context)
        val plugin = MafiaGamePlugin()
        assertEquals(
            PluginVerificationResult.Valid,
            PluginVerifier(drawableResourceValidator = validator).verify(plugin)
        )
        val registry = DefaultGameRegistry.create(drawableResourceValidator = validator)
        assertEquals(24, registry.catalogGames().size)
        assertTrue(registry.catalogGames().any { it.id == MafiaConstants.GAME_ID })
    }

    @Test
    fun realSqliteRaftLog_protectsRolesNightActionsAndDetectiveReport_andRecoversToFinish() {
        val nodeId = RaftNodeId("node-solo-mafia-sqlite")
        val roomId = RoomId("room-sqlite-mafia")
        // Neutral player IDs avoid substring overlap with MafiaRole/MafiaNightActionType wire codes
        val pDealerCitizen = PlayerId("peer-alpha-01")
        val pDetective = PlayerId("peer-beta-02")
        val pDoctor = PlayerId("peer-gamma-03")
        val pMafiaRegular = PlayerId("peer-delta-04")
        val pGodfather = PlayerId("peer-epsilon-05")
        val pCitizenA = PlayerId("peer-zeta-06")
        val pCitizenB = PlayerId("peer-eta-07")
        val allPlayers = listOf(
            pDealerCitizen,
            pDetective,
            pDoctor,
            pMafiaRegular,
            pGodfather,
            pCitizenA,
            pCitizenB
        )
        val clock = LogicalClock(0L)
        val sealer = HpkeHiddenStateSealerHook()

        val config = MafiaConfig(
            dayDiscussionSeconds = 120,
            dayVotingSeconds = 60,
            defenseSeconds = 60,
            nightActionsSeconds = 60,
            enableDefensePhase = false,
            enableSniper = false,
            revealEliminatedRole = true
        )

        val keyPairs = allPlayers.associateWith { PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val roleMap = mapOf(
            pDealerCitizen to MafiaRole.CITIZEN,
            pDetective to MafiaRole.DETECTIVE,
            pDoctor to MafiaRole.DOCTOR,
            pMafiaRegular to MafiaRole.MAFIA,
            pGodfather to MafiaRole.GODFATHER,
            pCitizenA to MafiaRole.CITIZEN,
            pCitizenB to MafiaRole.CITIZEN
        )

        // === SESSION 1: Create 7-player room (includes regular MAFIA so Detective verdict is true) ===
        val (db1, sm1, coord1) = openSingleNodeCoordinator(nodeId, clock)
        assertTrue(
            coord1.governance.createRoom(
                actionId = ActionId("mafia-create"),
                roomId = roomId,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                creatorPlayerId = pDealerCitizen,
                creatorNodeId = nodeId,
                creatorDisplayName = "علی",
                settings = LobbySettings(
                    selectedGameId = MafiaConstants.GAME_ID,
                    maxPlayers = 10,
                    minPlayersToStart = 5,
                    customOptions = config.toRawConfigMap()
                )
            ) is ProposalResult.Accepted
        )
        allPlayers.drop(1).forEachIndexed { idx, pid ->
            assertTrue(
                coord1.governance.joinRoom(
                    ActionId("mafia-join-${idx + 2}"),
                    pid,
                    RaftNodeId("n-${idx + 2}"),
                    "بازیکن ${idx + 2}"
                ) is ProposalResult.Accepted
            )
        }
        allPlayers.forEachIndexed { idx, pid ->
            assertTrue(
                coord1.governance.setPlayerReady(ActionId("mafia-ready-$idx"), pid, true) is ProposalResult.Accepted
            )
        }
        assertTrue(coord1.governance.startMatch(ActionId("mafia-start"), pDealerCitizen) is ProposalResult.Accepted)
        assertEquals(RoomPhase.IN_MATCH, sm1.roomState.phase)

        val initial = sm1.activeGameStateAs(MafiaMatchState::class.java)!!
        assertEquals(MafiaPhase.DEALING_PENDING, initial.phase)

        val deal = MafiaDealGenerator.sealExplicitRoleDeal(
            roomId = roomId,
            matchId = initial.matchId,
            roleByPlayer = roleMap,
            dealerPlayerId = pDealerCitizen,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer
        ).getOrThrow()

        assertTrue(
            coord1.proposeGameCommand(ActionId("mafia-deal-1"), MafiaBinaryCodec, deal.command) is ProposalResult.Accepted
        )
        allPlayers.forEachIndexed { idx, pid ->
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("mafia-ack-$idx"),
                    MafiaBinaryCodec,
                    MafiaCommand.AcknowledgeRoleSeen(pid, 3_000L + idx)
                ) is ProposalResult.Accepted
            )
        }
        val afterAck = sm1.activeGameStateAs(MafiaMatchState::class.java)!!
        assertEquals(MafiaPhase.DAY_DISCUSSION, afterAck.phase)

        // Advance day discussion -> voting -> tie (no lynch) -> NIGHT_ACTIONS
        allPlayers.take(4).forEachIndexed { idx, pid ->
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("mafia-skip-d1-$idx"),
                    MafiaBinaryCodec,
                    MafiaCommand.AdvanceDiscussion(pid, 1, 4_000L + idx)
                ) is ProposalResult.Accepted
            )
        }
        val votingState = sm1.activeGameStateAs(MafiaMatchState::class.java)!!
        assertEquals(MafiaPhase.DAY_VOTING, votingState.phase)
        assertTrue(
            coord1.proposeGameCommand(
                ActionId("mafia-vote-timeout-d1"),
                MafiaBinaryCodec,
                MafiaCommand.FinalizeDayVoting(1, forceOnTimeout = true, votingState.phaseDeadlineLogicalMs)
            ) is ProposalResult.Accepted
        )
        assertEquals(MafiaPhase.NIGHT_ACTIONS, sm1.activeGameStateAs(MafiaMatchState::class.java)!!.phase)

        // Submit sealed night actions: Mafia targets pCitizenA, Doctor saves pCitizenA, Detective inspects pMafiaRegular
        val nightActions = mapOf(
            pDealerCitizen to MafiaNightActionPayload(1, pDealerCitizen, MafiaNightActionType.CITIZEN_SLEEP, null),
            pDetective to MafiaNightActionPayload(1, pDetective, MafiaNightActionType.DETECTIVE_INSPECT, pMafiaRegular),
            pDoctor to MafiaNightActionPayload(1, pDoctor, MafiaNightActionType.DOCTOR_SAVE, pCitizenA),
            pMafiaRegular to MafiaNightActionPayload(1, pMafiaRegular, MafiaNightActionType.MAFIA_VOTE_KILL, pCitizenA),
            pGodfather to MafiaNightActionPayload(1, pGodfather, MafiaNightActionType.MAFIA_VOTE_KILL, pCitizenA),
            pCitizenA to MafiaNightActionPayload(1, pCitizenA, MafiaNightActionType.CITIZEN_SLEEP, null),
            pCitizenB to MafiaNightActionPayload(1, pCitizenB, MafiaNightActionType.CITIZEN_SLEEP, null)
        )
        for ((actor, payload) in nightActions) {
            val sealed = MafiaDealGenerator.sealNightActionForDealer(
                roomId = roomId,
                matchId = initial.matchId,
                dealerPlayerId = pDealerCitizen,
                dealerHpkePublicKey = pubKeys.getValue(pDealerCitizen),
                payload = payload
            ).getOrThrow()
            assertTrue(
                coord1.proposeGameCommand(
                    ActionId("mafia-night1-${actor.value}"),
                    MafiaBinaryCodec,
                    MafiaCommand.SubmitSealedNightAction(actor, 1, sealed, votingState.phaseDeadlineLogicalMs + 50L)
                ) is ProposalResult.Accepted
            )
        }

        val pendingResolve = sm1.activeGameStateAs(MafiaMatchState::class.java)!!
        assertEquals(MafiaPhase.NIGHT_RESOLVE_PENDING, pendingResolve.phase)
        assertEquals(7, pendingResolve.sealedNightActionsByPlayer.size)

        // Resolve night 1 -> sealed detective report (isMafiaResult == true for pMafiaRegular)
        val outcome = MafiaDealGenerator.resolveNightActions(
            nightRound = 1,
            config = pendingResolve.config,
            roleByPlayerId = roleMap,
            alivePlayerIds = pendingResolve.alivePlayerIds,
            actionsByPlayerId = nightActions,
            doctorSelfSavesUsed = 0,
            lastDoctorSaveTargetId = null,
            sniperShotUsed = false,
            participants = pendingResolve.participants
        )
        val detectiveReport = requireNotNull(outcome.detectiveReport)
        assertTrue(detectiveReport.isMafiaResult)
        assertEquals(pMafiaRegular, detectiveReport.targetPlayerId)

        val sealedDetReport = MafiaDealGenerator.sealDetectiveReportForPlayer(
            roomId = roomId,
            matchId = initial.matchId,
            detectivePlayerId = pDetective,
            detectiveHpkePublicKey = pubKeys.getValue(pDetective),
            report = detectiveReport
        ).getOrThrow()

        val updatedBundle = deal.secretBundle.copy(
            doctorSelfSavesUsed = outcome.updatedDoctorSelfSavesUsed,
            lastDoctorSaveTargetId = outcome.updatedLastDoctorSaveTargetId,
            sniperShotUsed = outcome.updatedSniperShotUsed
        )
        val updatedDealerEnv = MafiaDealGenerator.sealUpdatedDealerSecretBundle(
            roomId = roomId,
            matchId = initial.matchId,
            dealerPlayerId = pDealerCitizen,
            dealerHpkePublicKey = pubKeys.getValue(pDealerCitizen),
            bundle = updatedBundle,
            sealerHook = sealer
        ).getOrThrow()

        assertTrue(
            coord1.proposeGameCommand(
                ActionId("mafia-night1-commit"),
                MafiaBinaryCodec,
                MafiaCommand.CommitNightResolution(
                    nightRound = 1,
                    morningReport = outcome.morningReport,
                    sealedDetectiveReport = sealedDetReport,
                    updatedDealerSealedEnvelope = updatedDealerEnv,
                    finalRevealPayload = null,
                    salt = null,
                    nowLogicalMs = pendingResolve.lastEventLogicalMs + 100L
                )
            ) is ProposalResult.Accepted
        )

        val preCrash = sm1.activeGameStateAs(MafiaMatchState::class.java)!!
        assertEquals(MafiaPhase.MORNING_REPORT, preCrash.phase)
        assertTrue(preCrash.sealedDetectiveReportsByNight.containsKey(1))
        assertTrue(preCrash.finalRevealedRolesByPlayerId.isEmpty())

        // === RAW SQLITE CONFIDENTIALITY INSPECTION ===
        val magicJbmf = "JBMF".toByteArray(Charsets.US_ASCII)
        val forbiddenRoleWireCodes = MafiaRole.entries.map { it.wireCode.toByteArray(Charsets.UTF_8) }
        val forbiddenNightTypeWireCodes = MafiaNightActionType.entries.map { it.wireCode.toByteArray(Charsets.UTF_8) }
        val targetUtf8 = pMafiaRegular.value.toByteArray(Charsets.UTF_8)
        val savedTargetUtf8 = pCitizenA.value.toByteArray(Charsets.UTF_8)

        var inspectedJbmfCount = 0
        var inspectedNightPackets = 0
        var inspectedDealEntries = 0
        var inspectedNightCommits = 0

        db1.openHelper.readableDatabase.query(
            "SELECT log_index, action_id, encoded_envelope FROM raft_log_entries ORDER BY log_index ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val actionIdStr = cursor.getString(1) ?: ""
                val rawBlob = cursor.getBlob(2) ?: continue
                val jbmfOffset = indexOfSubarray(rawBlob, magicJbmf)
                if (jbmfOffset < 0) continue
                // Inspect the inner JBMF command payload slice (excluding the VersionedPayloadEnvelope header
                // which legitimately identifies the game as "mafia").
                val blob = rawBlob.copyOfRange(jbmfOffset, rawBlob.size)
                inspectedJbmfCount++

                // No JBMF payload prior to reveal may ever contain plaintext role wire codes or night action types
                for (roleBytes in forbiddenRoleWireCodes) {
                    assertFalse(
                        "Raw SQLite JBMF entry '$actionIdStr' leaked plaintext role '${roleBytes.toString(Charsets.UTF_8)}'",
                        containsSubarray(blob, roleBytes)
                    )
                }
                for (actionTypeBytes in forbiddenNightTypeWireCodes) {
                    assertFalse(
                        "Raw SQLite JBMF entry '$actionIdStr' leaked plaintext night action type '${actionTypeBytes.toString(Charsets.UTF_8)}'",
                        containsSubarray(blob, actionTypeBytes)
                    )
                }

                when {
                    actionIdStr == "mafia-deal-1" -> inspectedDealEntries++
                    actionIdStr.startsWith("mafia-night1-peer-") -> {
                        inspectedNightPackets++
                        // The night packet submitted by Detective must NOT expose pMafiaRegular as plaintext target
                        if (actionIdStr.contains(pDetective.value)) {
                            assertFalse(
                                "Detective's persisted SubmitSealedNightAction leaked target playerId in plaintext",
                                containsSubarray(blob, targetUtf8)
                            )
                        }
                        // The night packet submitted by Doctor/Mafia must NOT expose pCitizenA as plaintext target
                        if (actionIdStr.contains(pDoctor.value) || actionIdStr.contains(pGodfather.value)) {
                            assertFalse(
                                "Doctor/Mafia persisted SubmitSealedNightAction leaked target playerId in plaintext",
                                containsSubarray(blob, savedTargetUtf8)
                            )
                        }
                    }
                    actionIdStr == "mafia-night1-commit" -> {
                        inspectedNightCommits++
                        // Quiet night morning report must NOT leak the inspected player's ID or verdict
                        assertFalse(
                            "CommitNightResolution leaked Detective target playerId in plaintext",
                            containsSubarray(blob, targetUtf8)
                        )
                        assertFalse(
                            "CommitNightResolution leaked Mafia/Doctor target playerId in plaintext",
                            containsSubarray(blob, savedTargetUtf8)
                        )
                    }
                }
            }
        }
        assertEquals(1, inspectedDealEntries)
        assertEquals(7, inspectedNightPackets)
        assertEquals(1, inspectedNightCommits)
        assertTrue("Expected at least 18 JBMF log entries inspected", inspectedJbmfCount >= 18)

        // Verify persisted night action envelopes are decryptable ONLY by the dealer
        for ((actor, expectedPayload) in nightActions) {
            val cipher = pendingResolve.sealedNightActionsByPlayer.getValue(actor)
            assertTrue(cipher.isNotEmpty())
            val openedByDealer = MafiaDealGenerator.openNightActionByDealer(
                roomId = roomId,
                matchId = pendingResolve.matchId,
                nightRound = 1,
                dealerPlayerId = pDealerCitizen,
                dealerHpkeKeyPair = keyPairs.getValue(pDealerCitizen),
                ciphertext = cipher
            ).getOrThrow()
            assertEquals(expectedPayload, openedByDealer)

            val wrongOpener = MafiaDealGenerator.openNightActionByDealer(
                roomId = roomId,
                matchId = pendingResolve.matchId,
                nightRound = 1,
                dealerPlayerId = pDealerCitizen,
                dealerHpkeKeyPair = keyPairs.getValue(pGodfather),
                ciphertext = cipher
            )
            assertTrue("Non-dealer must NOT decrypt night action envelope", wrongOpener.isFailure)
        }

        // === SIMULATE HARD CRASH ===
        db1.close()
        openDb = null

        // === SESSION 2: Recover from SQLite, verify byte-exact state, duplicate rejection, HPKE unsealing, and finish ===
        val (db2, sm2, coord2) = openSingleNodeCoordinator(nodeId, clock)
        val recovered = sm2.activeGameStateAs(MafiaMatchState::class.java)
        assertNotNull("Mafia match must recover from real SQLite", recovered)
        assertEquals(preCrash, recovered)

        // Duplicate ActionId must be deduplicated via durable applied_action_ids
        val dup = coord2.proposeGameCommand(ActionId("mafia-deal-1"), MafiaBinaryCodec, deal.command)
        assertTrue(dup is ProposalResult.DuplicateActionId && dup.alreadyApplied)

        // Every player decrypts only their own role card; wrong player fails
        for ((pid, kp) in keyPairs) {
            val card = MafiaDealGenerator.openLocalRoleCard(
                roomId = roomId,
                matchState = recovered!!,
                localPlayerId = pid,
                localHpkeKeyPair = kp,
                sealerHook = sealer
            ).getOrThrow()
            assertEquals(roleMap[pid], card.role)

            val wrongTarget = allPlayers.first { it != pid }
            assertTrue(
                "Player must NOT decrypt another player's role card",
                MafiaDealGenerator.openLocalRoleCard(
                    roomId = roomId,
                    matchState = recovered,
                    localPlayerId = wrongTarget,
                    localHpkeKeyPair = kp,
                    sealerHook = sealer
                ).isFailure
            )
        }

        // Only Detective decrypts the recovered night 1 report
        val detCipher = recovered!!.sealedDetectiveReportsByNight.getValue(1)
        val openedDetReport = MafiaDealGenerator.openLocalDetectiveReport(
            roomId = roomId,
            matchId = recovered.matchId,
            nightRound = 1,
            localPlayerId = pDetective,
            localHpkeKeyPair = keyPairs.getValue(pDetective),
            ciphertext = detCipher
        ).getOrThrow()
        assertEquals(pMafiaRegular, openedDetReport.targetPlayerId)
        assertTrue("Regular MAFIA must appear as Mafia (true) to Detective", openedDetReport.isMafiaResult)

        assertTrue(
            "Non-detective must NOT decrypt recovered detective report",
            MafiaDealGenerator.openLocalDetectiveReport(
                roomId = roomId,
                matchId = recovered.matchId,
                nightRound = 1,
                localPlayerId = pDoctor,
                localHpkeKeyPair = keyPairs.getValue(pDoctor),
                ciphertext = detCipher
            ).isFailure
        )

        // Dealer recovers updated secret bundle (including lastDoctorSaveTargetId = pCitizenA)
        val recoveredBundle = MafiaDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = recovered,
            dealerPlayerId = pDealerCitizen,
            dealerHpkeKeyPair = keyPairs.getValue(pDealerCitizen),
            sealerHook = sealer
        ).getOrThrow()
        assertEquals(updatedBundle, recoveredBundle)
        assertEquals(pCitizenA, recoveredBundle.lastDoctorSaveTargetId)

        // Continue cleanly from recovered state to FINISHED (eliminate both Mafia members in Days 2 and 3)
        var t = recovered.lastEventLogicalMs + 100L
        val aliveForMorn1 = sm2.activeGameStateAs(MafiaMatchState::class.java)!!.eligibleAliveActivePlayerIds().toList()
        val reqMorn1 = if (aliveForMorn1.size <= 2) 1 else (aliveForMorn1.size / 2) + 1
        aliveForMorn1.take(reqMorn1).forEachIndexed { idx, pid ->
            assertTrue(
                coord2.proposeGameCommand(
                    ActionId("mafia-morn-adv-1-$idx"),
                    MafiaBinaryCodec,
                    MafiaCommand.AdvanceAfterMorningReport(pid, 1, t++)
                ) is ProposalResult.Accepted
            )
        }
        // Day 2: eliminate pMafiaRegular
        allPlayers.take(4).forEachIndexed { idx, pid ->
            assertTrue(
                coord2.proposeGameCommand(
                    ActionId("mafia-skip-d2-$idx"),
                    MafiaBinaryCodec,
                    MafiaCommand.AdvanceDiscussion(pid, 2, t++)
                ) is ProposalResult.Accepted
            )
        }
        allPlayers.forEach { pid ->
            val target = if (pid == pMafiaRegular) pCitizenA else pMafiaRegular
            assertTrue(
                coord2.proposeGameCommand(
                    ActionId("mafia-vote-d2-${pid.value}"),
                    MafiaBinaryCodec,
                    MafiaCommand.CastDayVote(pid, 2, target, t++)
                ) is ProposalResult.Accepted
            )
        }
        assertEquals(pMafiaRegular, sm2.activeGameStateAs(MafiaMatchState::class.java)!!.pendingDayEliminationPlayerId)
        assertTrue(
            coord2.proposeGameCommand(
                ActionId("mafia-elim-d2"),
                MafiaBinaryCodec,
                MafiaCommand.CommitDayEliminationResult(
                    dayRound = 2,
                    eliminatedPlayerId = pMafiaRegular,
                    revealedRole = MafiaRole.MAFIA,
                    finalRevealPayload = null,
                    salt = null,
                    nowLogicalMs = t++
                )
            ) is ProposalResult.Accepted
        )

        // Night 2: everyone sleeps -> morning report -> Day 3
        val aliveAfterD2 = sm2.activeGameStateAs(MafiaMatchState::class.java)!!.alivePlayerIds
        assertEquals(MafiaPhase.NIGHT_ACTIONS, sm2.activeGameStateAs(MafiaMatchState::class.java)!!.phase)
        aliveAfterD2.forEach { pid ->
            val sealed = MafiaDealGenerator.sealNightActionForDealer(
                roomId = roomId,
                matchId = recovered.matchId,
                dealerPlayerId = pDealerCitizen,
                dealerHpkePublicKey = pubKeys.getValue(pDealerCitizen),
                payload = MafiaNightActionPayload(2, pid, MafiaNightActionType.CITIZEN_SLEEP, null)
            ).getOrThrow()
            assertTrue(
                coord2.proposeGameCommand(
                    ActionId("mafia-night2-${pid.value}"),
                    MafiaBinaryCodec,
                    MafiaCommand.SubmitSealedNightAction(pid, 2, sealed, t++)
                ) is ProposalResult.Accepted
            )
        }
        val n2Outcome = MafiaDealGenerator.resolveNightActions(
            nightRound = 2,
            config = config,
            roleByPlayerId = roleMap,
            alivePlayerIds = aliveAfterD2,
            actionsByPlayerId = emptyMap(),
            doctorSelfSavesUsed = recoveredBundle.doctorSelfSavesUsed,
            lastDoctorSaveTargetId = recoveredBundle.lastDoctorSaveTargetId,
            sniperShotUsed = recoveredBundle.sniperShotUsed,
            participants = recovered.participants
        )
        assertTrue(
            coord2.proposeGameCommand(
                ActionId("mafia-night2-commit"),
                MafiaBinaryCodec,
                MafiaCommand.CommitNightResolution(
                    nightRound = 2,
                    morningReport = n2Outcome.morningReport,
                    sealedDetectiveReport = null,
                    updatedDealerSealedEnvelope = updatedDealerEnv,
                    finalRevealPayload = null,
                    salt = null,
                    nowLogicalMs = t++
                )
            ) is ProposalResult.Accepted
        )
        val aliveForMorn2 = sm2.activeGameStateAs(MafiaMatchState::class.java)!!.eligibleAliveActivePlayerIds().toList()
        val reqMorn2 = if (aliveForMorn2.size <= 2) 1 else (aliveForMorn2.size / 2) + 1
        aliveForMorn2.take(reqMorn2).forEachIndexed { idx, pid ->
            assertTrue(
                coord2.proposeGameCommand(
                    ActionId("mafia-morn-adv-2-$idx"),
                    MafiaBinaryCodec,
                    MafiaCommand.AdvanceAfterMorningReport(pid, 2, t++)
                ) is ProposalResult.Accepted
            )
        }

        // Day 3: eliminate pGodfather with final reveal commitment verification -> FINISHED
        val aliveAfterD3Start = sm2.activeGameStateAs(MafiaMatchState::class.java)!!.alivePlayerIds
        aliveAfterD3Start.take(4).forEachIndexed { idx, pid ->
            assertTrue(
                coord2.proposeGameCommand(
                    ActionId("mafia-skip-d3-$idx"),
                    MafiaBinaryCodec,
                    MafiaCommand.AdvanceDiscussion(pid, 3, t++)
                ) is ProposalResult.Accepted
            )
        }
        aliveAfterD3Start.forEach { pid ->
            val target = if (pid == pGodfather) pCitizenA else pGodfather
            assertTrue(
                coord2.proposeGameCommand(
                    ActionId("mafia-vote-d3-${pid.value}"),
                    MafiaBinaryCodec,
                    MafiaCommand.CastDayVote(pid, 3, target, t++)
                ) is ProposalResult.Accepted
            )
        }
        assertTrue(
            coord2.proposeGameCommand(
                ActionId("mafia-elim-d3"),
                MafiaBinaryCodec,
                MafiaCommand.CommitDayEliminationResult(
                    dayRound = 3,
                    eliminatedPlayerId = pGodfather,
                    revealedRole = MafiaRole.GODFATHER,
                    finalRevealPayload = recoveredBundle.revealPayload,
                    salt = recoveredBundle.salt,
                    nowLogicalMs = t
                )
            ) is ProposalResult.Accepted
        )

        val finished = sm2.activeGameStateAs(MafiaMatchState::class.java)!!
        assertEquals(MafiaPhase.FINISHED, finished.phase)
        assertEquals(MafiaWinnerTeam.CITIZENS, finished.winnerTeam)
        assertEquals(roleMap, finished.finalRevealedRolesByPlayerId)

        db2.close()
        openDb = null
    }

    private fun indexOfSubarray(haystack: ByteArray, needle: ByteArray): Int {
        if (needle.isEmpty() || needle.size > haystack.size) return -1
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun containsSubarray(haystack: ByteArray, needle: ByteArray): Boolean =
        indexOfSubarray(haystack, needle) >= 0
}
