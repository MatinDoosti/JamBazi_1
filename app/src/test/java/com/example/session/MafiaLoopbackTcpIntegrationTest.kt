package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaDealGenerator
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaRole
import com.example.game.mafia.MafiaWinnerTeam
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.RaftTimingConfig
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه ۵ گره واقعی [LiveSessionRuntimeController] روی سوکت‌های TCP `127.0.0.1`:
 * - کانال رمزنگاری‌شده X25519 + تأیید SAS ۶ رقمی فارسی + AEAD `JBS1` بین تمام ۱۰ جفت همتا
 * - تبادل احراز هویت‌شده کلیدهای عمومی HPKE بین تمام ۵ بازیکن
 * - اجرای کامل بازی «مافیا بدون راوی» از توزیع نقش تا گفتگو، رأی‌گیری، دفاعیه، رأی حذف،
 *   اقدامات شبانه یکنواخت رمزنگاری‌شده، گزارش محرمانه کارآگاه (قانون پدرخوانده -> `false`)،
 *   حذف روز با راستی‌آزمایی SHA-256، همگرایی کامل امتیازها و بازگشت تمیز به لابی.
 */
class MafiaLoopbackTcpIntegrationTest {

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private fun createLiveNode(alias: String): LiveSessionRuntimeController {
        val keyStore = InMemoryIdentityStore()
        val identityHandle = keyStore.getOrCreateIdentity(alias, IdentityKeyAlgorithm.ED25519)
        val hpkeKeyPair = keyStore.getOrCreateHpkeKeyPair("hpke-$alias")
        val transport = TcpLocalPeerTransport(
            TcpTransportConfig(
                bindHost = "127.0.0.1",
                preferredPort = 0,
                advertisedHostOverride = "127.0.0.1",
                connectTimeoutMs = 3_000,
                readTimeoutMs = 10_000
            )
        )
        return LiveSessionRuntimeController(
            transport = transport,
            gameRegistry = DefaultGameRegistry.create(),
            localIdentityHandle = identityHandle,
            localHpkeKeyPair = hpkeKeyPair,
            timingConfig = fastTiming,
            tickIntervalMs = 20L
        )
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 20_000L,
        pollMs: Long = 20L,
        description: String,
        diagnostics: (() -> String)? = null,
        predicate: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(pollMs)
        }
        val extra = diagnostics?.invoke()?.let { " | state=$it" } ?: ""
        throw AssertionError("Timed out after ${timeoutMs}ms waiting for: $description$extra")
    }

    private suspend fun confirmPairwiseSas(
        a: LiveSessionRuntimeController,
        b: LiveSessionRuntimeController
    ) {
        awaitCondition(description = "pending SAS on ${a.localPeerId.value} for ${b.localPeerId.value}") {
            a.uiState.value.pendingSasVerifications.any { it.peerId == b.localPeerId }
        }
        awaitCondition(description = "pending SAS on ${b.localPeerId.value} for ${a.localPeerId.value}") {
            b.uiState.value.pendingSasVerifications.any { it.peerId == a.localPeerId }
        }
        val sasA = a.uiState.value.pendingSasVerifications.first { it.peerId == b.localPeerId }
        val sasB = b.uiState.value.pendingSasVerifications.first { it.peerId == a.localPeerId }
        assertEquals(sasA.sasCode, sasB.sasCode)
        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    @Test
    fun fiveLiveNodesOverTcp_playFullEncryptedHpkeMafiaMatchAndConverge() = runBlocking {
        val names = listOf("علی", "سارا", "رضا", "مینا", "کاوه")
        val allNodes = (1..5).map { createLiveNode("mafia-tcp-$it") }
        val host = allNodes.first()

        try {
            val roomId = RoomId("room-mafia-tcp-phase25b2")
            val mafiaConfig = MafiaConfig(
                dayDiscussionSeconds = 120,
                dayVotingSeconds = 60,
                defenseSeconds = 60,
                nightActionsSeconds = 60,
                enableDefensePhase = true,
                enableSniper = true,
                doctorMaxSelfSaves = 1,
                revealEliminatedRole = true,
                preventConsecutiveDoctorSave = true
            )

            // 1. Create room with Mafia selected and join all 4 guests over real 127.0.0.1 TCP
            host.createRoom(
                roomId = roomId,
                displayName = names[0],
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(
                    selectedGameId = MafiaConstants.GAME_ID,
                    maxPlayers = 8,
                    minPlayersToStart = 5,
                    customOptions = mafiaConfig.toRawConfigMap()
                )
            ).getOrThrow()

            awaitCondition(description = "host becomes Raft leader in LOBBY") {
                val st = host.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == host.localNodeId
            }
            val joinCode = requireNotNull(host.uiState.value.compactJoinCode)

            for (i in 1 until allNodes.size) {
                allNodes[i].joinByAddressOrCode(joinCode, names[i]).getOrThrow()
            }

            // Confirm all 10 pairwise SAS verifications
            for (i in allNodes.indices) {
                for (j in (i + 1) until allNodes.size) {
                    confirmPairwiseSas(allNodes[i], allNodes[j])
                }
            }

            // Wait for all 5 peers seated in lobby and all 5 verified HPKE keys exchanged on every node
            awaitCondition(
                description = "all 5 nodes see 5 active participants and 5 verified HPKE keys",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val st = n.uiState.value
                        "${n.localPlayerId.value.take(6)}:parts=${st.roomState.activeParticipants.size},hpke=${st.verifiedHpkeKeyCount},leader=${st.technicalRaftLeaderId?.value?.take(6)}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.activeParticipants.size == 5 &&
                        st.verifiedHpkeKeyCount == 5
                }
            }

            // 2. Ready up all 5 players and start Mafia match
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 5 players ready") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            host.startGame().getOrThrow()

            // 3. DEALING_PENDING -> ROLE_REVEAL: verify all 5 decrypt localMafiaRoleCard
            awaitCondition(
                description = "all 5 nodes reach ROLE_REVEAL with unsealed localMafiaRoleCard",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val st = n.uiState.value
                        "${n.localPlayerId.value.take(6)}:phase=${st.activeMafiaState?.phase},role=${st.localMafiaRoleCard?.role}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.IN_MATCH &&
                        st.activeMafiaState?.phase == MafiaPhase.ROLE_REVEAL &&
                        st.localMafiaRoleCard != null
                }
            }

            val mafiaNodes = allNodes.filter { it.uiState.value.localMafiaRoleCard!!.role.isMafiaTeam }
            val citizenNodes = allNodes.filter { !it.uiState.value.localMafiaRoleCard!!.role.isMafiaTeam }
            val godfatherNode = allNodes.single { it.uiState.value.localMafiaRoleCard!!.role == MafiaRole.GODFATHER }
            val doctorNode = allNodes.single { it.uiState.value.localMafiaRoleCard!!.role == MafiaRole.DOCTOR }
            val detectiveNode = allNodes.single { it.uiState.value.localMafiaRoleCard!!.role == MafiaRole.DETECTIVE }
            val plainCitizens = allNodes.filter { it.uiState.value.localMafiaRoleCard!!.role == MafiaRole.CITIZEN }

            assertEquals("5-player Mafia has 1 Mafia member (Godfather)", 1, mafiaNodes.size)
            assertEquals("5-player Mafia has 4 Citizens", 4, citizenNodes.size)
            assertEquals("5-player Mafia has 2 plain Citizens", 2, plainCitizens.size)

            // Verify team isolation & zero plaintext secret role leakage in public state
            val expectedMafiaIds = mafiaNodes.map { it.localPlayerId }.toSet()
            for (mn in mafiaNodes) {
                val card = mn.uiState.value.localMafiaRoleCard!!
                assertEquals(expectedMafiaIds - mn.localPlayerId, card.mafiaTeammateIds.toSet())
            }
            for (cn in citizenNodes) {
                assertTrue(
                    "Citizens must never receive mafiaTeammateIds",
                    cn.uiState.value.localMafiaRoleCard!!.mafiaTeammateIds.isEmpty()
                )
            }
            for (n in allNodes) {
                val pub = requireNotNull(n.uiState.value.activeMafiaState)
                assertTrue("Public finalRevealedRolesByPlayerId must be empty before FINISHED", pub.finalRevealedRolesByPlayerId.isEmpty())
                assertTrue("No eliminations yet", pub.eliminatedHistory.isEmpty())
                assertEquals(5, pub.sealedRoleCardsByPlayer.size)
            }

            // Cross-node HPKE decryption of another player's role card must fail
            val unauthorizedRoleOpen = MafiaDealGenerator.openLocalRoleCard(
                roomId = roomId,
                matchState = godfatherNode.uiState.value.activeMafiaState!!,
                localPlayerId = detectiveNode.localPlayerId,
                localHpkeKeyPair = godfatherNode.localHpkeKeyPairForTesting()
            )
            assertTrue("Godfather must NOT decrypt Detective's role card", unauthorizedRoleOpen.isFailure)

            // 4. All 5 acknowledge role -> DAY_DISCUSSION -> advance -> DAY_VOTING
            allNodes.forEach { it.acknowledgeMafiaRoleSeen().getOrThrow() }
            awaitCondition(description = "all 5 nodes enter DAY_DISCUSSION") {
                allNodes.all { it.uiState.value.activeMafiaState?.phase == MafiaPhase.DAY_DISCUSSION }
            }

            // Majority (3 of 5) advance discussion
            allNodes.take(3).forEach { it.advanceMafiaDiscussion().getOrThrow() }
            awaitCondition(description = "all 5 nodes enter DAY_VOTING (day 1)") {
                allNodes.all {
                    val m = it.uiState.value.activeMafiaState
                    m?.phase == MafiaPhase.DAY_VOTING && m.dayRound == 1
                }
            }

            // 5. Day 1 voting: nominate a plain citizen so DEFENSE & ELIMINATION_VOTE run, then spare them
            val day1Nominee = plainCitizens[0]
            for (n in allNodes) {
                val target = if (n.localPlayerId == day1Nominee.localPlayerId) {
                    plainCitizens[1].localPlayerId
                } else {
                    day1Nominee.localPlayerId
                }
                n.castMafiaDayVote(target).getOrThrow()
            }
            awaitCondition(description = "all 5 nodes enter DEFENSE for day 1 nominee") {
                allNodes.all {
                    val m = it.uiState.value.activeMafiaState
                    m?.phase == MafiaPhase.DEFENSE && m.nominatedPlayerId == day1Nominee.localPlayerId
                }
            }

            day1Nominee.finishMafiaDefense().getOrThrow()
            awaitCondition(description = "all 5 nodes enter ELIMINATION_VOTE") {
                allNodes.all { it.uiState.value.activeMafiaState?.phase == MafiaPhase.ELIMINATION_VOTE }
            }

            // Non-nominees vote false -> nominee spared -> NIGHT_ACTIONS with all 5 alive
            allNodes.filter { it.localPlayerId != day1Nominee.localPlayerId }.forEach {
                it.castMafiaEliminationVote(eliminate = false).getOrThrow()
            }
            awaitCondition(description = "all 5 nodes enter NIGHT_ACTIONS (night 1)") {
                allNodes.all {
                    val m = it.uiState.value.activeMafiaState
                    m?.phase == MafiaPhase.NIGHT_ACTIONS && m.dayRound == 1
                }
            }

            // 6. Night 1: role-appropriate HPKE-sealed night actions (Doctor saves Mafia's target; Detective inspects Godfather)
            godfatherNode.submitMafiaNightAction(
                actionType = MafiaNightActionType.MAFIA_VOTE_KILL,
                targetPlayerId = plainCitizens[0].localPlayerId
            ).getOrThrow()
            doctorNode.submitMafiaNightAction(
                actionType = MafiaNightActionType.DOCTOR_SAVE,
                targetPlayerId = plainCitizens[0].localPlayerId
            ).getOrThrow()
            detectiveNode.submitMafiaNightAction(
                actionType = MafiaNightActionType.DETECTIVE_INSPECT,
                targetPlayerId = godfatherNode.localPlayerId
            ).getOrThrow()
            plainCitizens.forEach {
                it.submitMafiaNightAction(
                    actionType = MafiaNightActionType.CITIZEN_SLEEP,
                    targetPlayerId = null
                ).getOrThrow()
            }

            // 7. Dealer automatically resolves NIGHT_RESOLVE_PENDING -> MORNING_REPORT
            awaitCondition(
                description = "all 5 nodes resolve night 1 into MORNING_REPORT",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val m = n.uiState.value.activeMafiaState
                        "${n.localPlayerId.value.take(6)}:phase=${m?.phase},nightCount=${m?.sealedNightActionsByPlayer?.size},detReports=${n.uiState.value.localMafiaDetectiveReports.size}"
                    }
                }
            ) {
                allNodes.all { n ->
                    val m = n.uiState.value.activeMafiaState
                    m?.phase == MafiaPhase.MORNING_REPORT && m.lastMorningReport?.wasQuietNight == true
                }
            }

            // 8. Verify Detective report delivery and confidentiality
            awaitCondition(description = "Detective opens private night 1 inquiry report") {
                detectiveNode.uiState.value.localMafiaDetectiveReports.size == 1
            }
            val detReport = detectiveNode.uiState.value.localMafiaDetectiveReports.single()
            assertEquals(1, detReport.nightRound)
            assertEquals(godfatherNode.localPlayerId, detReport.targetPlayerId)
            assertFalse("GODFATHER must appear as non-Mafia (false) to Detective", detReport.isMafiaResult)

            val sealedDetCipher = requireNotNull(
                godfatherNode.uiState.value.activeMafiaState!!.sealedDetectiveReportsByNight[1]
            )
            assertTrue(sealedDetCipher.isNotEmpty())

            for (other in allNodes.filter { it.localPlayerId != detectiveNode.localPlayerId }) {
                assertTrue(
                    "Non-detective peers must have empty localMafiaDetectiveReports",
                    other.uiState.value.localMafiaDetectiveReports.isEmpty()
                )
                val failedDecrypt = MafiaDealGenerator.openLocalDetectiveReport(
                    roomId = roomId,
                    matchId = other.uiState.value.activeMafiaState!!.matchId,
                    nightRound = 1,
                    localPlayerId = other.localPlayerId,
                    localHpkeKeyPair = other.localHpkeKeyPairForTesting(),
                    ciphertext = sealedDetCipher
                )
                assertTrue("Non-detective peer must NOT decrypt Detective report", failedDecrypt.isFailure)
            }

            // 9. Advance Morning Report -> Day 2 -> Vote out Godfather -> Dealer commits verified elimination -> FINISHED
            allNodes.take(3).forEach { it.advanceMafiaMorningReport().getOrThrow() }
            awaitCondition(description = "all 5 nodes enter DAY_DISCUSSION (day 2)") {
                allNodes.all {
                    val m = it.uiState.value.activeMafiaState
                    m?.phase == MafiaPhase.DAY_DISCUSSION && m.dayRound == 2
                }
            }
            allNodes.take(3).forEach { it.advanceMafiaDiscussion().getOrThrow() }
            awaitCondition(description = "all 5 nodes enter DAY_VOTING (day 2)") {
                allNodes.all {
                    val m = it.uiState.value.activeMafiaState
                    m?.phase == MafiaPhase.DAY_VOTING && m.dayRound == 2
                }
            }
            for (n in allNodes) {
                val target = if (n.localPlayerId == godfatherNode.localPlayerId) {
                    plainCitizens[0].localPlayerId
                } else {
                    godfatherNode.localPlayerId
                }
                n.castMafiaDayVote(target).getOrThrow()
            }
            awaitCondition(description = "all 5 nodes enter DEFENSE for Godfather") {
                allNodes.all {
                    val m = it.uiState.value.activeMafiaState
                    m?.phase == MafiaPhase.DEFENSE && m.nominatedPlayerId == godfatherNode.localPlayerId
                }
            }
            godfatherNode.finishMafiaDefense().getOrThrow()
            awaitCondition(description = "all 5 nodes enter ELIMINATION_VOTE (day 2)") {
                allNodes.all { it.uiState.value.activeMafiaState?.phase == MafiaPhase.ELIMINATION_VOTE }
            }
            citizenNodes.forEach { it.castMafiaEliminationVote(eliminate = true).getOrThrow() }

            awaitCondition(
                description = "dealer commits day elimination and all 5 nodes converge on FINISHED",
                diagnostics = {
                    allNodes.joinToString("; ") { n ->
                        val m = n.uiState.value.activeMafiaState
                        "${n.localPlayerId.value.take(6)}:phase=${m?.phase},pending=${m?.pendingDayEliminationPlayerId?.value?.take(6)},winner=${m?.winnerTeam}"
                    }
                }
            ) {
                allNodes.all { n ->
                    n.uiState.value.activeMafiaState?.phase == MafiaPhase.FINISHED
                }
            }

            val expectedWinner = host.uiState.value.activeMafiaState!!.winnerTeam
            val expectedStandings = host.uiState.value.activeMafiaState!!.standings
            val expectedRoles = host.uiState.value.activeMafiaState!!.finalRevealedRolesByPlayerId
            assertEquals(MafiaWinnerTeam.CITIZENS, expectedWinner)
            assertEquals(5, expectedRoles.size)
            assertEquals(MafiaRole.GODFATHER, expectedRoles[godfatherNode.localPlayerId])
            assertEquals(MafiaRole.DOCTOR, expectedRoles[doctorNode.localPlayerId])
            assertEquals(MafiaRole.DETECTIVE, expectedRoles[detectiveNode.localPlayerId])

            for (n in allNodes) {
                val m = requireNotNull(n.uiState.value.activeMafiaState)
                assertEquals(MafiaWinnerTeam.CITIZENS, m.winnerTeam)
                assertEquals(expectedStandings, m.standings)
                assertEquals(expectedRoles, m.finalRevealedRolesByPlayerId)
                assertNull(m.pendingDayEliminationPlayerId)
            }

            // 10. Return cleanly to LOBBY and clear local secrets
            host.completeMatchReturnToLobby().getOrThrow()
            awaitCondition(description = "all 5 nodes return to LOBBY with cleared Mafia secrets") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.completedMatchCount == 1 &&
                        st.activeGameId == null &&
                        st.localMafiaRoleCard == null &&
                        st.localMafiaDetectiveReports.isEmpty()
                }
            }
            assertNotNull(host.uiState.value.compactJoinCode)
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }
}
