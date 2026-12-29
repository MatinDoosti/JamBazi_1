package com.example.game.codenames

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HiddenDealContext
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
 * آزمون‌های جامع موتور قطعی، واژه‌نامه فارسی، رمزنگاری HPKE، تعهد SHA-256 هر کارت،
 * حالت‌های کلاسیک تیمی / دوئت همکاری و کدک باینری (`JBCN`) بازی «کدنیمز».
 */
class CodenamesStateMachineAndCryptoTest {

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
        val config: CodenamesConfig,
        playerCount: Int,
        matchSeed: ByteArray = byteArrayOf(11, 22, 33, 44, 55, 66, 77, 88),
        val governanceMode: RoomGovernanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK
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
        val participantsMap: MutableMap<PlayerId, GameParticipantSnapshot> =
            participantsList.associateBy { it.playerId }.toMutableMap()
        val machine = CodenamesStateMachine(config, participantsList, matchSeed)
        private var logIndex: Long = 1L

        val state: CodenamesMatchState
            get() = machine.state

        fun apply(command: CodenamesCommand, suffix: String = "act"): GameTransitionOutcome {
            val idx = logIndex++
            return machine.applyCommand(
                context = GameSessionContext(
                    roomId = roomId,
                    governanceMode = governanceMode,
                    humanHostPlayerId = participantsList.first().playerId.takeIf {
                        governanceMode == RoomGovernanceMode.PLAYER_HOST
                    },
                    participants = participantsMap,
                    logIndex = idx,
                    logTerm = 1L
                ),
                actionId = ActionId("cn-unit-$idx-$suffix"),
                command = command
            )
        }

        fun updateStatus(playerId: PlayerId, newStatus: ParticipantStatus): GameTransitionOutcome? {
            val existing = participantsMap.getValue(playerId)
            participantsMap[playerId] = existing.copy(status = newStatus)
            return machine.onParticipantStatusChanged(
                context = GameSessionContext(
                    roomId = roomId,
                    governanceMode = governanceMode,
                    humanHostPlayerId = null,
                    participants = participantsMap,
                    logIndex = logIndex++,
                    logTerm = 1L
                ),
                playerId = playerId,
                newStatus = newStatus
            )
        }
    }

    @Test
    fun wordCatalog_hasAtLeast380UniqueSingleWords_andValidatesCustomWords() {
        assertTrue(
            "Expected at least 380 curated single-word Persian nouns, got ${CodenamesWordCatalog.BUILT_IN_WORDS_FA.size}",
            CodenamesWordCatalog.BUILT_IN_WORDS_FA.size >= 380
        )
        assertEquals(
            CodenamesWordCatalog.BUILT_IN_WORDS_FA.size,
            CodenamesWordCatalog.buildWordPool(emptyList()).size
        )
        CodenamesWordCatalog.BUILT_IN_WORDS_FA.forEach { word ->
            assertNull("Catalog word '$word' must be a valid single word", CodenamesWordCatalog.validateSingleWord(word))
            assertFalse("Catalog word '$word' must not contain whitespace", word.any { it.isWhitespace() })
        }
        assertNull(CodenamesWordCatalog.validateSingleWord("مهتاب"))
        assertNotNull(CodenamesWordCatalog.validateSingleWord("   "))
        assertNotNull(CodenamesWordCatalog.validateSingleWord("دو کلمه"))
        assertNotNull(CodenamesWordCatalog.validateSingleWord("ب"))

        val withCustom = CodenamesWordCatalog.buildWordPool(listOf("زحل", "ژوپیتر", "زحل"))
        assertEquals(CodenamesWordCatalog.BUILT_IN_WORDS_FA.size + 2, withCustom.size)

        val picked = CodenamesWordCatalog.pickBoardWords(
            customWords = listOf("رنگین‌کمان"),
            usedNormalizedWords = emptySet(),
            random = DeterministicRandom(42L)
        )
        assertEquals(25, picked.size)
        assertEquals(25, picked.toSet().size)
    }

    @Test
    fun configValidation_enforcesPlayerCountsAndOptions() {
        assertTrue(CodenamesConfig(mode = CodenamesMode.CLASSIC_TEAMS).validate(4) is ConfigValidationResult.Valid)
        assertTrue(CodenamesConfig(mode = CodenamesMode.CLASSIC_TEAMS).validate(3) is ConfigValidationResult.Invalid)
        assertTrue(CodenamesConfig(mode = CodenamesMode.DUET_COOP).validate(2) is ConfigValidationResult.Valid)
        assertTrue(CodenamesConfig(mode = CodenamesMode.DUET_COOP).validate(5) is ConfigValidationResult.Invalid)
        assertTrue(CodenamesConfig(isAutoMode = true).validate(2) is ConfigValidationResult.Valid)
        assertTrue(CodenamesConfig(isAutoMode = true).validate(4) is ConfigValidationResult.Valid)
        assertTrue(CodenamesConfig(turnTimerSeconds = 45).validate(4) is ConfigValidationResult.Invalid)
        assertTrue(CodenamesConfig(duetTimerTokens = 8).validate(2) is ConfigValidationResult.Invalid)

        val cfg = CodenamesConfig(
            mode = CodenamesMode.DUET_COOP,
            turnTimerSeconds = 90,
            enforceBoardWordClueCheck = false,
            duetTimerTokens = 11,
            customWords = listOf("سمندر", "نیلوفر")
        )
        val parsed = CodenamesConfig.fromRawConfigMap(cfg.toRawConfigMap()).getOrThrow()
        assertEquals(cfg, parsed)
    }

    @Test
    fun binaryCodec_jbcn_roundTripsAll13CommandsAndRejectsTamperedFrames() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val hash32 = ByteArray(32) { (it + 3).toByte() }
        val salt16 = ByteArray(16) { (it + 7).toByte() }
        val words = (1..25).map { "واژه$it" }
        val colorsA = List(25) { i ->
            when {
                i < 9 -> CodenamesCardColor.RED
                i < 17 -> CodenamesCardColor.BLUE
                i < 24 -> CodenamesCardColor.NEUTRAL
                else -> CodenamesCardColor.ASSASSIN
            }
        }
        val saltsA = List(25) { idx -> ByteArray(16) { (idx + it).toByte() } }

        val commands: List<CodenamesCommand> = listOf(
            CodenamesCommand.AssignTeamRole(p1, p2, CodenamesTeamRole.RED_SPYMASTER, 100L),
            CodenamesCommand.AutoAssignTeams(p1, 200L),
            CodenamesCommand.LockTeamsToStartDeal(p1, 300L),
            CodenamesCommand.CommitCodenamesDeal(
                dealerPlayerId = p1,
                startingTeam = CodenamesTeam.RED,
                words = words,
                cardCommitments = List(25) { hash32.copyOf() },
                duetSideBCardCommitments = emptyList(),
                fullRevealCommitmentHash = hash32,
                sealedKeycardsByPlayer = mapOf(p1 to byteArrayOf(1, 2, 3), p2 to byteArrayOf(4, 5, 6)),
                dealerSealedRevealEnvelope = byteArrayOf(9, 8, 7),
                nowLogicalMs = 400L
            ),
            CodenamesCommand.SubmitClue(p1, "دریا", 3, 500L),
            CodenamesCommand.ExpireClueTimer(1, 600L),
            CodenamesCommand.ToggleCardSuggestion(p2, 4, 700L),
            CodenamesCommand.ConfirmCardGuess(p2, 4, 800L),
            CodenamesCommand.RevealGuessedCard(4, CodenamesCardColor.RED, salt16, 900L),
            CodenamesCommand.EndGuessTurn(p2, 1000L),
            CodenamesCommand.ExpireGuessTimer(1, 1100L),
            CodenamesCommand.CommitFullBoardReveal(
                revealPayload = CodenamesFullRevealPayload(
                    classicOrSideAColors = colorsA,
                    sideBColors = emptyList(),
                    cardSalts = saltsA,
                    sideBCardSalts = emptyList()
                ),
                fullRevealSalt = salt16,
                nowLogicalMs = 1200L
            ),
            CodenamesCommand.CancelRoundDealerUnavailable(1300L)
        )

        for (cmd in commands) {
            val encoded = CodenamesBinaryCodec.encodePayload(cmd)
            val decoded = CodenamesBinaryCodec.decodePayload(encoded)
            assertEquals("Round-trip mismatch for $cmd", cmd, decoded)
        }

        // Invalid magic & trailing bytes must be rejected
        val validBytes = CodenamesBinaryCodec.encodePayload(commands.first())
        val wrongMagic = validBytes.copyOf().apply { this[0] = 0x58 }
        val wrongMagicErr = runCatching { CodenamesBinaryCodec.decodePayload(wrongMagic) }.exceptionOrNull()
        assertNotNull(wrongMagicErr)

        val trailing = validBytes + byteArrayOf(0x01, 0x02)
        val trailingErr = runCatching { CodenamesBinaryCodec.decodePayload(trailing) }.exceptionOrNull()
        assertNotNull(trailingErr)
    }

    @Test
    fun classicTeams_hpkeKeycardsExclusiveToSpymasters_andPerCardCommitmentRejectsForgery() {
        val roomId = RoomId("cn-classic-crypto")
        val harness = MachineHarness(roomId, CodenamesConfig(mode = CodenamesMode.CLASSIC_TEAMS), 4)
        val p1 = PlayerId("p1") // Red Spymaster
        val p2 = PlayerId("p2") // Blue Spymaster
        val p3 = PlayerId("p3") // Red Operative
        val p4 = PlayerId("p4") // Blue Operative

        val keyPairs = listOf(p1, p2, p3, p4).associateWith {
            PrivatePayloadSealer.generateRecipientKeyPair()
        }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()

        // Must reject locking before everyone has roles
        assertTrue(
            harness.apply(CodenamesCommand.LockTeamsToStartDeal(p1, 100L)) is GameTransitionOutcome.Rejected
        )

        assertTrue(harness.apply(CodenamesCommand.AutoAssignTeams(p1, 200L)) is GameTransitionOutcome.Applied)
        assertEquals(CodenamesTeamRole.RED_SPYMASTER, harness.state.roleAssignments[p1])
        assertEquals(CodenamesTeamRole.BLUE_SPYMASTER, harness.state.roleAssignments[p2])
        assertEquals(CodenamesTeamRole.RED_OPERATIVE, harness.state.roleAssignments[p3])
        assertEquals(CodenamesTeamRole.BLUE_OPERATIVE, harness.state.roleAssignments[p4])

        assertTrue(harness.apply(CodenamesCommand.LockTeamsToStartDeal(p1, 300L)) is GameTransitionOutcome.Applied)
        assertEquals(CodenamesPhase.DEALING_PENDING, harness.state.phase)

        val deal = CodenamesDealGenerator.generateAndSealDeal(
            roomId = roomId,
            matchState = harness.state,
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 400L,
            sealerHook = sealer,
            random = DeterministicRandom(1001L)
        ).getOrThrow()

        // Confidentiality check: ONLY Red Spymaster & Blue Spymaster have sealed keycards! Operatives receive NONE.
        assertEquals(setOf(p1, p2), deal.command.sealedKeycardsByPlayer.keys)
        assertFalse(p3 in deal.command.sealedKeycardsByPlayer)
        assertFalse(p4 in deal.command.sealedKeycardsByPlayer)

        assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)
        assertEquals(CodenamesPhase.SPYMASTER_CLUE, harness.state.phase)

        // Operative p3 cannot decrypt Red Spymaster p1's ciphertext and has no entry of their own
        assertTrue(
            CodenamesDealGenerator.openLocalKeycard(roomId, harness.state, p3, keyPairs.getValue(p3), sealer).isFailure
        )
        // Spymasters decrypt exact keycards matching 9/8/7/1 color counts
        val kc1 = CodenamesDealGenerator.openLocalKeycard(roomId, harness.state, p1, keyPairs.getValue(p1), sealer).getOrThrow()
        val kc2 = CodenamesDealGenerator.openLocalKeycard(roomId, harness.state, p2, keyPairs.getValue(p2), sealer).getOrThrow()
        assertEquals(kc1.colors, kc2.colors)
        val startTeam = harness.state.startingTeam!!
        assertEquals(9, kc1.colors.count { it == startTeam.cardColor() })
        assertEquals(8, kc1.colors.count { it == startTeam.opponent().cardColor() })
        assertEquals(7, kc1.colors.count { it == CodenamesCardColor.NEUTRAL })
        assertEquals(1, kc1.colors.count { it == CodenamesCardColor.ASSASSIN })

        // Verify ALL 25 board cards remain unrevealed publicly
        assertTrue(harness.state.cards.all { it.revealedColor == null })

        // Active spymaster submits valid clue; inactive spymaster or board-matching clue rejected
        val activeSpymaster = if (startTeam == CodenamesTeam.RED) p1 else p2
        val activeOperative = if (startTeam == CodenamesTeam.RED) p3 else p4
        val otherSpymaster = if (startTeam == CodenamesTeam.RED) p2 else p1
        val boardWord = harness.state.cards[0].wordFa

        assertTrue(
            harness.apply(CodenamesCommand.SubmitClue(otherSpymaster, "اقیانوس", 2, 500L)) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            harness.apply(CodenamesCommand.SubmitClue(activeSpymaster, boardWord, 2, 510L)) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            harness.apply(CodenamesCommand.SubmitClue(activeSpymaster, "دو کلمه", 2, 520L)) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            harness.apply(CodenamesCommand.SubmitClue(activeSpymaster, "اقیانوس", 2, 530L)) is GameTransitionOutcome.Applied
        )
        assertEquals(CodenamesPhase.OPERATIVE_GUESS, harness.state.phase)
        assertEquals(3, harness.state.guessesRemaining) // 2 + 1 bonus rule

        // Operative suggests & confirms a card of their team's color
        val ownCardIdx = deal.secretBundle.revealPayload.classicOrSideAColors.indexOfFirst {
            it == startTeam.cardColor()
        }
        assertTrue(harness.apply(CodenamesCommand.ToggleCardSuggestion(activeOperative, ownCardIdx, 600L)) is GameTransitionOutcome.Applied)
        assertTrue(activeOperative in harness.state.cards[ownCardIdx].suggestedByPlayerIds)
        assertTrue(harness.apply(CodenamesCommand.ConfirmCardGuess(activeOperative, ownCardIdx, 610L)) is GameTransitionOutcome.Applied)
        assertEquals(ownCardIdx, harness.state.pendingRevealCardIndex)

        // FORGED RevealGuessedCard with wrong color or wrong salt MUST BE REJECTED
        val wrongColor = if (startTeam == CodenamesTeam.RED) CodenamesCardColor.BLUE else CodenamesCardColor.RED
        assertTrue(
            harness.apply(
                CodenamesCommand.RevealGuessedCard(
                    cardIndex = ownCardIdx,
                    revealedColor = wrongColor,
                    salt = deal.secretBundle.revealPayload.cardSalts[ownCardIdx],
                    nowLogicalMs = 620L
                )
            ) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            harness.apply(
                CodenamesCommand.RevealGuessedCard(
                    cardIndex = ownCardIdx,
                    revealedColor = startTeam.cardColor(),
                    salt = ByteArray(16) { 0x01 },
                    nowLogicalMs = 630L
                )
            ) is GameTransitionOutcome.Rejected
        )
        // Still unrevealed!
        assertNull(harness.state.cards[ownCardIdx].revealedColor)

        // Valid per-card reveal succeeds and flips ONLY that card
        assertTrue(
            harness.apply(
                CodenamesCommand.RevealGuessedCard(
                    cardIndex = ownCardIdx,
                    revealedColor = startTeam.cardColor(),
                    salt = deal.secretBundle.revealPayload.cardSalts[ownCardIdx],
                    nowLogicalMs = 640L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(startTeam.cardColor(), harness.state.cards[ownCardIdx].revealedColor)
        assertEquals(24, harness.state.cards.count { it.revealedColor == null })
        assertEquals(8, if (startTeam == CodenamesTeam.RED) harness.state.redRemaining else harness.state.blueRemaining)

        // Hitting Assassin immediately finishes match in favor of opponent
        val assassinIdx = deal.secretBundle.revealPayload.classicOrSideAColors.indexOf(CodenamesCardColor.ASSASSIN)
        assertTrue(harness.apply(CodenamesCommand.ConfirmCardGuess(activeOperative, assassinIdx, 700L)) is GameTransitionOutcome.Applied)
        assertTrue(
            harness.apply(
                CodenamesCommand.RevealGuessedCard(
                    cardIndex = assassinIdx,
                    revealedColor = CodenamesCardColor.ASSASSIN,
                    salt = deal.secretBundle.revealPayload.cardSalts[assassinIdx],
                    nowLogicalMs = 710L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(CodenamesPhase.MATCH_FINISHED, harness.state.phase)
        assertEquals(CodenamesMatchFinishReason.CLASSIC_ASSASSIN_HIT, harness.state.finishReason)
        assertEquals(startTeam.opponent(), harness.state.winningTeam)

        // Full reveal commitment check: corrupted payload rejected, genuine payload accepted
        val tamperedReveal = deal.secretBundle.revealPayload.copy(
            classicOrSideAColors = deal.secretBundle.revealPayload.classicOrSideAColors.toMutableList().apply {
                this[assassinIdx] = CodenamesCardColor.NEUTRAL
            }
        )
        assertTrue(
            harness.apply(
                CodenamesCommand.CommitFullBoardReveal(
                    revealPayload = tamperedReveal,
                    fullRevealSalt = deal.secretBundle.fullRevealSalt,
                    nowLogicalMs = 750L
                )
            ) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            harness.apply(
                CodenamesCommand.CommitFullBoardReveal(
                    revealPayload = deal.secretBundle.revealPayload,
                    fullRevealSalt = deal.secretBundle.fullRevealSalt,
                    nowLogicalMs = 760L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertTrue(harness.state.fullBoardRevealed)
        assertTrue(harness.state.fullRevealCommitmentVerified)
        assertTrue(harness.state.cards.all { it.revealedColor != null })
    }

    @Test
    fun classicTeams_clueNormalizationSubstrings_andAllTeamCardsWin_andUnlimitedGuesses() {
        val roomId = RoomId("cn-win-all")
        val cfg = CodenamesConfig(mode = CodenamesMode.CLASSIC_TEAMS, turnTimerSeconds = 60, enforceBoardWordClueCheck = true)
        val harness = MachineHarness(roomId, cfg, 4)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val keyPairs = listOf(p1, p2, p3, p4).associateWith { PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }

        harness.apply(CodenamesCommand.AutoAssignTeams(p1, 10L))
        harness.apply(CodenamesCommand.LockTeamsToStartDeal(p1, 20L))
        val deal = CodenamesDealGenerator.generateAndSealDeal(
            roomId = roomId,
            matchState = harness.state,
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 30L,
            sealerHook = HpkeHiddenStateSealerHook(),
            random = DeterministicRandom(2002L)
        ).getOrThrow()
        harness.apply(deal.command)

        val startTeam = harness.state.startingTeam!!
        val spymaster = if (startTeam == CodenamesTeam.RED) p1 else p2
        val operative = if (startTeam == CodenamesTeam.RED) p3 else p4

        // Count = 0 / -1 yields UNLIMITED guesses
        assertTrue(harness.apply(CodenamesCommand.SubmitClue(spymaster, "ستاره", CodenamesConstants.CLUE_COUNT_UNLIMITED, 100L)) is GameTransitionOutcome.Applied)
        assertEquals(CodenamesConstants.GUESSES_UNLIMITED, harness.state.guessesRemaining)

        // Reveal all 9 cards of startTeam in one turn without hitting limit
        val myIndices = deal.secretBundle.revealPayload.classicOrSideAColors.mapIndexedNotNull { idx, c ->
            if (c == startTeam.cardColor()) idx else null
        }
        assertEquals(9, myIndices.size)

        myIndices.forEachIndexed { step, idx ->
            assertTrue(harness.apply(CodenamesCommand.ConfirmCardGuess(operative, idx, 200L + step * 10L)) is GameTransitionOutcome.Applied)
            assertTrue(
                harness.apply(
                    CodenamesCommand.RevealGuessedCard(
                        cardIndex = idx,
                        revealedColor = startTeam.cardColor(),
                        salt = deal.secretBundle.revealPayload.cardSalts[idx],
                        nowLogicalMs = 205L + step * 10L
                    )
                ) is GameTransitionOutcome.Applied
            )
        }
        assertEquals(CodenamesPhase.MATCH_FINISHED, harness.state.phase)
        assertEquals(CodenamesMatchFinishReason.CLASSIC_ALL_CARDS_FOUND, harness.state.finishReason)
        assertEquals(startTeam, harness.state.winningTeam)
    }

    @Test
    fun duetCoop_asymmetricKeycardsSideIsolation_neutralAllowsOtherSideLater_andAll15Wins() {
        val roomId = RoomId("cn-duet-crypto")
        val cfg = CodenamesConfig(mode = CodenamesMode.DUET_COOP, duetTimerTokens = 9)
        val harness = MachineHarness(roomId, cfg, 2)
        val p1 = PlayerId("p1") // SIDE_A
        val p2 = PlayerId("p2") // SIDE_B
        val keyPairs = mapOf(
            p1 to PrivatePayloadSealer.generateRecipientKeyPair(),
            p2 to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()

        assertTrue(harness.apply(CodenamesCommand.AutoAssignTeams(p1, 10L)) is GameTransitionOutcome.Applied)
        assertEquals(CodenamesTeamRole.SIDE_A, harness.state.roleAssignments[p1])
        assertEquals(CodenamesTeamRole.SIDE_B, harness.state.roleAssignments[p2])
        assertTrue(harness.apply(CodenamesCommand.LockTeamsToStartDeal(p1, 20L)) is GameTransitionOutcome.Applied)

        val deal = CodenamesDealGenerator.generateAndSealDeal(
            roomId = roomId,
            matchState = harness.state,
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 30L,
            sealerHook = sealer,
            random = DeterministicRandom(3003L)
        ).getOrThrow()
        assertTrue(harness.apply(deal.command) is GameTransitionOutcome.Applied)

        val kcA = CodenamesDealGenerator.openLocalKeycard(roomId, harness.state, p1, keyPairs.getValue(p1), sealer).getOrThrow()
        val kcB = CodenamesDealGenerator.openLocalKeycard(roomId, harness.state, p2, keyPairs.getValue(p2), sealer).getOrThrow()
        assertEquals(CodenamesTeamRole.SIDE_A, kcA.viewerRole)
        assertEquals(CodenamesTeamRole.SIDE_B, kcB.viewerRole)
        assertEquals(9, kcA.colors.count { it == CodenamesCardColor.GREEN_AGENT })
        assertEquals(3, kcA.colors.count { it == CodenamesCardColor.ASSASSIN })
        assertEquals(9, kcB.colors.count { it == CodenamesCardColor.GREEN_AGENT })
        assertEquals(3, kcB.colors.count { it == CodenamesCardColor.ASSASSIN })

        // Verify union has exactly 15 unique greens
        val unionGreen = (0 until 25).count {
            kcA.colors[it] == CodenamesCardColor.GREEN_AGENT || kcB.colors[it] == CodenamesCardColor.GREEN_AGENT
        }
        assertEquals(15, unionGreen)

        // Find a card that is NEUTRAL on Side A (kcA) and GREEN_AGENT on Side B (kcB)!
        val neutralOnAButGreenOnB = (0 until 25).first {
            kcA.colors[it] == CodenamesCardColor.NEUTRAL && kcB.colors[it] == CodenamesCardColor.GREEN_AGENT
        }

        // Turn 1: Side A gives clue -> Side B guesses `neutralOnAButGreenOnB` -> verified against Side A commitments -> NEUTRAL
        assertTrue(harness.apply(CodenamesCommand.SubmitClue(p1, "کوهستان", 2, 100L)) is GameTransitionOutcome.Applied)
        assertTrue(harness.apply(CodenamesCommand.ConfirmCardGuess(p2, neutralOnAButGreenOnB, 110L)) is GameTransitionOutcome.Applied)
        assertTrue(
            harness.apply(
                CodenamesCommand.RevealGuessedCard(
                    cardIndex = neutralOnAButGreenOnB,
                    revealedColor = CodenamesCardColor.NEUTRAL,
                    salt = deal.secretBundle.revealPayload.cardSalts[neutralOnAButGreenOnB],
                    nowLogicalMs = 120L
                )
            ) is GameTransitionOutcome.Applied
        )
        // Neutral ends turn & deducts 1 token (9 -> 8), card remains guessable by Side A on next turn!
        assertEquals(8, harness.state.duetTokensRemaining)
        assertEquals(CodenamesDuetSide.SIDE_B, harness.state.duetClueGiverSide)
        assertEquals(CodenamesPhase.SPYMASTER_CLUE, harness.state.phase)

        // Turn 2: Side B gives clue for ALL remaining Side B greens including neutralOnAButGreenOnB!
        assertTrue(harness.apply(CodenamesCommand.SubmitClue(p2, "ساحل", 0, 200L)) is GameTransitionOutcome.Applied)
        assertTrue(harness.apply(CodenamesCommand.ConfirmCardGuess(p1, neutralOnAButGreenOnB, 210L)) is GameTransitionOutcome.Applied)
        assertTrue(
            harness.apply(
                CodenamesCommand.RevealGuessedCard(
                    cardIndex = neutralOnAButGreenOnB,
                    revealedColor = CodenamesCardColor.GREEN_AGENT,
                    salt = deal.secretBundle.revealPayload.sideBCardSalts[neutralOnAButGreenOnB],
                    nowLogicalMs = 220L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(1, harness.state.duetAgentsFound)

        // Finish all remaining Side B greens except one, then switch back to Side A to solve remaining Side A greens -> 15 found -> Win
        val remainingSideBGreens = (0 until 25).filter {
            it != neutralOnAButGreenOnB && kcB.colors[it] == CodenamesCardColor.GREEN_AGENT
        }
        remainingSideBGreens.forEachIndexed { i, idx ->
            assertTrue(harness.apply(CodenamesCommand.ConfirmCardGuess(p1, idx, 300L + i * 10L)) is GameTransitionOutcome.Applied)
            assertTrue(
                harness.apply(
                    CodenamesCommand.RevealGuessedCard(
                        cardIndex = idx,
                        revealedColor = CodenamesCardColor.GREEN_AGENT,
                        salt = deal.secretBundle.revealPayload.sideBCardSalts[idx],
                        nowLogicalMs = 305L + i * 10L
                    )
                ) is GameTransitionOutcome.Applied
            )
        }
        assertTrue(harness.apply(CodenamesCommand.EndGuessTurn(p1, 500L)) is GameTransitionOutcome.Applied)
        assertEquals(CodenamesDuetSide.SIDE_A, harness.state.duetClueGiverSide)

        assertTrue(harness.apply(CodenamesCommand.SubmitClue(p1, "بهار", 0, 600L)) is GameTransitionOutcome.Applied)
        val remainingSideAGreens = (0 until 25).filter { idx ->
            !harness.state.cards[idx].isDuetGreenSolved && kcA.colors[idx] == CodenamesCardColor.GREEN_AGENT
        }
        remainingSideAGreens.forEachIndexed { i, idx ->
            assertTrue(harness.apply(CodenamesCommand.ConfirmCardGuess(p2, idx, 700L + i * 10L)) is GameTransitionOutcome.Applied)
            assertTrue(
                harness.apply(
                    CodenamesCommand.RevealGuessedCard(
                        cardIndex = idx,
                        revealedColor = CodenamesCardColor.GREEN_AGENT,
                        salt = deal.secretBundle.revealPayload.cardSalts[idx],
                        nowLogicalMs = 705L + i * 10L
                    )
                ) is GameTransitionOutcome.Applied
            )
        }
        assertEquals(CodenamesPhase.MATCH_FINISHED, harness.state.phase)
        assertEquals(CodenamesMatchFinishReason.DUET_ALL_AGENTS_FOUND, harness.state.finishReason)
        assertEquals(true, harness.state.duetVictory)
        assertEquals(15, harness.state.duetAgentsFound)
    }

    @Test
    fun timersAndParticipantDropResilience_handleExpiryAndInsufficientTeamsCleanly() {
        val roomId = RoomId("cn-timers")
        val cfg = CodenamesConfig(mode = CodenamesMode.CLASSIC_TEAMS, turnTimerSeconds = 60)
        val harness = MachineHarness(roomId, cfg, 4)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val pubKeys = listOf(p1, p2, p3, p4).associateWith {
            PrivatePayloadSealer.generateRecipientKeyPair().exportPublicKey()
        }

        harness.apply(CodenamesCommand.AutoAssignTeams(p1, 100L))
        harness.apply(CodenamesCommand.LockTeamsToStartDeal(p1, 200L))
        val deal = CodenamesDealGenerator.generateAndSealDeal(
            roomId = roomId,
            matchState = harness.state,
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = HpkeHiddenStateSealerHook(),
            random = DeterministicRandom(4004L)
        ).getOrThrow()
        harness.apply(deal.command)

        val initialTeam = harness.state.currentTeam!!
        // Clue timer cannot expire before 60_000ms
        assertTrue(
            harness.apply(CodenamesCommand.ExpireClueTimer(1, 50_000L)) is GameTransitionOutcome.Rejected
        )
        // Expires at 1_000 + 60_000 = 61_000L -> passes turn to opponent
        assertTrue(
            harness.apply(CodenamesCommand.ExpireClueTimer(1, 61_000L)) is GameTransitionOutcome.Applied
        )
        assertEquals(initialTeam.opponent(), harness.state.currentTeam)
        assertEquals(2, harness.state.turnCounter)

        // If Red Operative (p3) disconnects temporarily (DISCONNECTED), game does NOT finish prematurely
        assertNull(harness.updateStatus(p3, ParticipantStatus.DISCONNECTED))
        assertFalse(harness.machine.isMatchFinished)

        // If Red Operative leaves permanently (LEFT), Red loses coverage -> match finishes cleanly
        val outcome = harness.updateStatus(p3, ParticipantStatus.LEFT)
        assertNotNull(outcome)
        assertTrue(harness.machine.isMatchFinished)
        assertEquals(CodenamesMatchFinishReason.INSUFFICIENT_TEAM_PLAYERS, harness.state.finishReason)
    }

    @Test
    fun stateEquality_hostOnlyTeamManagement_andDuetDisconnectedTeammateScore() {
        // 1. PLAYER_HOST rejects non-host AutoAssignTeams and LockTeamsToStartDeal
        val hostRoom = RoomId("cn-host-only")
        val hostHarness = MachineHarness(
            roomId = hostRoom,
            config = CodenamesConfig(mode = CodenamesMode.CLASSIC_TEAMS),
            playerCount = 4,
            governanceMode = RoomGovernanceMode.PLAYER_HOST
        )
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        assertTrue(hostHarness.apply(CodenamesCommand.AutoAssignTeams(p2, 100L)) is GameTransitionOutcome.Rejected)
        assertTrue(hostHarness.apply(CodenamesCommand.AutoAssignTeams(p1, 110L)) is GameTransitionOutcome.Applied)
        assertTrue(hostHarness.apply(CodenamesCommand.LockTeamsToStartDeal(p2, 120L)) is GameTransitionOutcome.Rejected)
        assertTrue(hostHarness.apply(CodenamesCommand.LockTeamsToStartDeal(p1, 130L)) is GameTransitionOutcome.Applied)

        // 2. equals()/hashCode() detect gameplay & commitment fields
        val base = hostHarness.state
        assertTrue(base != base.copy(guessesMadeThisTurn = base.guessesMadeThisTurn + 1))
        assertTrue(base != base.copy(dealerUnavailable = true))
        assertTrue(
            base != base.copy(
                currentClue = CodenamesClueEntry(
                    turnNumber = 1,
                    spymasterPlayerId = p1,
                    team = CodenamesTeam.RED,
                    duetSide = null,
                    wordFa = "آسمان",
                    count = 2,
                    givenAtLogicalMs = 1_000L
                )
            )
        )
        val commitA = base.copy(cardCommitments = listOf(ByteArray(32) { 1 }))
        val commitB = base.copy(cardCommitments = listOf(ByteArray(32) { 2 }))
        assertTrue(commitA != commitB)
        assertEquals(commitA, base.copy(cardCommitments = listOf(ByteArray(32) { 1 })))
        assertEquals(commitA.hashCode(), base.copy(cardCommitments = listOf(ByteArray(32) { 1 })).hashCode())

        // 3. DUET_COOP: transiently DISCONNECTED teammate still receives victory score
        val duetRoom = RoomId("cn-duet-dc")
        val duetHarness = MachineHarness(duetRoom, CodenamesConfig(mode = CodenamesMode.DUET_COOP), 2)
        val d1 = PlayerId("p1")
        val d2 = PlayerId("p2")
        val keys = listOf(d1, d2).associateWith { PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        assertTrue(duetHarness.apply(CodenamesCommand.AutoAssignTeams(d1, 900L)) is GameTransitionOutcome.Applied)
        assertTrue(duetHarness.apply(CodenamesCommand.LockTeamsToStartDeal(d1, 950L)) is GameTransitionOutcome.Applied)
        val deal = CodenamesDealGenerator.generateAndSealDeal(
            roomId = duetRoom,
            matchState = duetHarness.state,
            dealerPlayerId = d1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = HpkeHiddenStateSealerHook(),
            random = DeterministicRandom(9090L)
        ).getOrThrow()
        assertTrue(duetHarness.apply(deal.command) is GameTransitionOutcome.Applied)

        val kcA = CodenamesDealGenerator.openLocalKeycard(
            roomId = duetRoom,
            matchState = duetHarness.state,
            localPlayerId = d1,
            localHpkeKeyPair = keys.getValue(d1),
            sealerHook = HpkeHiddenStateSealerHook()
        ).getOrThrow()
        val kcB = CodenamesDealGenerator.openLocalKeycard(
            roomId = duetRoom,
            matchState = duetHarness.state,
            localPlayerId = d2,
            localHpkeKeyPair = keys.getValue(d2),
            sealerHook = HpkeHiddenStateSealerHook()
        ).getOrThrow()

        // Turn 1: SIDE_A (d1) gives clue -> d2 guesses all SIDE_A greens
        val sideAGreens = (0 until 25).filter { kcA.colors[it] == CodenamesCardColor.GREEN_AGENT }
        assertTrue(duetHarness.apply(CodenamesCommand.SubmitClue(d1, "بهار", 0, 1_100L)) is GameTransitionOutcome.Applied)
        sideAGreens.forEachIndexed { i, idx ->
            assertTrue(duetHarness.apply(CodenamesCommand.ConfirmCardGuess(d2, idx, 1_200L + i * 10L)) is GameTransitionOutcome.Applied)
            assertTrue(
                duetHarness.apply(
                    CodenamesCommand.RevealGuessedCard(
                        cardIndex = idx,
                        revealedColor = CodenamesCardColor.GREEN_AGENT,
                        salt = deal.secretBundle.revealPayload.cardSalts[idx],
                        nowLogicalMs = 1_205L + i * 10L
                    )
                ) is GameTransitionOutcome.Applied
            )
        }
        assertTrue(duetHarness.apply(CodenamesCommand.EndGuessTurn(d2, 1_500L)) is GameTransitionOutcome.Applied)

        // Turn 2: SIDE_B (d2) gives clue -> d1 guesses remaining SIDE_B greens; d2 transiently disconnects before final reveal
        assertTrue(duetHarness.apply(CodenamesCommand.SubmitClue(d2, "ابر", 0, 1_600L)) is GameTransitionOutcome.Applied)
        val remainingBGreens = (0 until 25).filter { idx ->
            !duetHarness.state.cards[idx].isDuetGreenSolved && kcB.colors[idx] == CodenamesCardColor.GREEN_AGENT
        }
        remainingBGreens.forEachIndexed { i, idx ->
            assertTrue(duetHarness.apply(CodenamesCommand.ConfirmCardGuess(d1, idx, 1_700L + i * 10L)) is GameTransitionOutcome.Applied)
            if (i == remainingBGreens.lastIndex) {
                assertNull(duetHarness.updateStatus(d2, ParticipantStatus.DISCONNECTED))
            }
            assertTrue(
                duetHarness.apply(
                    CodenamesCommand.RevealGuessedCard(
                        cardIndex = idx,
                        revealedColor = CodenamesCardColor.GREEN_AGENT,
                        salt = deal.secretBundle.revealPayload.sideBCardSalts[idx],
                        nowLogicalMs = 1_705L + i * 10L
                    )
                ) is GameTransitionOutcome.Applied
            )
        }
        assertEquals(CodenamesPhase.MATCH_FINISHED, duetHarness.state.phase)
        assertEquals(true, duetHarness.state.duetVictory)
        val scoreByPlayer = duetHarness.machine.finalStandings.associate { it.playerId to it.totalScore }
        assertTrue((scoreByPlayer[d1] ?: 0) > 0)
        assertEquals(scoreByPlayer[d1], scoreByPlayer[d2])
    }
}
