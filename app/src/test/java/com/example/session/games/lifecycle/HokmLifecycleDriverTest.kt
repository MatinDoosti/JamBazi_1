package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.hokm.HokmBinaryCodec
import com.example.game.hokm.HokmCommand
import com.example.game.hokm.HokmCompletedTrick
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmDealGenerator
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.game.hokm.HokmPlayedCard
import com.example.game.hokm.HokmStateMachine
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import com.example.session.games.SessionBotCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HokmLifecycleDriverTest {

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

    private val roomId = RoomId("room-hokm-driver")
    private val dealerId = PlayerId("human-dealer")
    private val botId = BotPlayerCatalog.catalog[0].playerId
    private val sealer = HpkeHiddenStateSealerHook()

    private fun participantsMap(
        p1: PlayerId = dealerId,
        p2: PlayerId = botId
    ): Map<PlayerId, GameParticipantSnapshot> = linkedMapOf(
        p1 to GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
        p2 to GameParticipantSnapshot(p2, "ربات", 2L, ParticipantStatus.ACTIVE)
    )

    private fun sessionContext(
        participants: Map<PlayerId, GameParticipantSnapshot>,
        logIndex: Long = 1L
    ): GameSessionContext = GameSessionContext(
        roomId = roomId,
        governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
        humanHostPlayerId = dealerId,
        participants = participants,
        logIndex = logIndex,
        logTerm = 1L
    )

    private fun newStateMachine(
        config: HokmConfig = HokmConfig(
            targetMatchPoints = 3,
            kotPoints = 2,
            hakemKotPoints = 3,
            turnTimerSeconds = 20
        ),
        p1: PlayerId = dealerId,
        p2: PlayerId = botId,
        seedBytes: ByteArray = byteArrayOf(1, 3, 5, 7, 9, 11, 13, 15)
    ): HokmStateMachine {
        val parts = participantsMap(p1, p2)
        return HokmStateMachine(
            rawConfig = config,
            initialParticipants = parts.values.toList(),
            matchSeed = seedBytes
        )
    }

    private fun dealToPlaying(
        sm: HokmStateMachine,
        keyPairs: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
        seed: Long = 801L
    ): HokmMatchState {
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val parts = participantsMap(sm.state.seatOrder[0], sm.state.seatOrder[1])
        val generated = HokmDealGenerator.generateAndSealHandDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            handIndex = sm.state.handIndex,
            seatOrder = sm.state.seatOrder,
            dealerPlayerId = dealerId,
            hakemPlayerId = sm.state.hakemPlayerId ?: dealerId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer,
            random = DeterministicRandom(seed)
        ).getOrThrow()
        assertTrue(
            sm.applyCommand(
                sessionContext(parts, logIndex = 2L),
                ActionId("hokm-deal-init"),
                generated.command
            ) is GameTransitionOutcome.Applied
        )
        val hakem = sm.state.hakemPlayerId!!
        assertTrue(
            sm.applyCommand(
                sessionContext(parts, logIndex = 3L),
                ActionId("hokm-trump-init"),
                HokmCommand.SelectTrumpSuit(hakem, PlayingSuit.SPADES, 2_100L)
            ) is GameTransitionOutcome.Applied
        )
        val entriesBySlot = generated.dealerBundle.entries.associateBy { it.slotRef }
        val remCmd = HokmDealGenerator.sealRemainingDeal(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = entriesBySlot,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_200L,
            sealerHook = sealer
        ).getOrThrow()
        assertTrue(
            sm.applyCommand(
                sessionContext(parts, logIndex = 4L),
                ActionId("hokm-rem-init"),
                remCmd
            ) is GameTransitionOutcome.Applied
        )
        return sm.state
    }

    @Test
    fun hokmBotPacing_preservesDeliberatePhase27TimingsAndOrdering() {
        val normalTrick = HokmBotPacing.delayAfterEventMs(
            speed = GameAnimationSpeed.NORMAL,
            isTrumpSelection = false,
            previousMoveCompletedTrick = true
        )
        val normalTrump = HokmBotPacing.delayAfterEventMs(
            speed = GameAnimationSpeed.NORMAL,
            isTrumpSelection = true,
            previousMoveCompletedTrick = false
        )
        val normalPlay = HokmBotPacing.delayAfterEventMs(
            speed = GameAnimationSpeed.NORMAL,
            isTrumpSelection = false,
            previousMoveCompletedTrick = false
        )
        assertEquals(2800L, normalTrick)
        assertEquals(2300L, normalTrump)
        assertEquals(2000L, normalPlay)
        assertTrue(normalTrick > normalTrump && normalTrump > normalPlay)

        val fastTrick = HokmBotPacing.delayAfterEventMs(
            speed = GameAnimationSpeed.FAST,
            isTrumpSelection = false,
            previousMoveCompletedTrick = true
        )
        val slowTrick = HokmBotPacing.delayAfterEventMs(
            speed = GameAnimationSpeed.SLOW,
            isTrumpSelection = false,
            previousMoveCompletedTrick = true
        )
        assertEquals(1900L, fastTrick)
        assertEquals(4200L, slowTrick)
        assertTrue(fastTrick < normalTrick && normalTrick < slowTrick)

        val fastTrump = HokmBotPacing.delayAfterEventMs(
            speed = GameAnimationSpeed.FAST,
            isTrumpSelection = true,
            previousMoveCompletedTrick = false
        )
        val slowTrump = HokmBotPacing.delayAfterEventMs(
            speed = GameAnimationSpeed.SLOW,
            isTrumpSelection = true,
            previousMoveCompletedTrick = false
        )
        assertEquals(1550L, fastTrump)
        assertEquals(3400L, slowTrump)
        assertTrue(fastTrump < normalTrump && normalTrump < slowTrump)

        val fastPlay = HokmBotPacing.delayAfterEventMs(
            speed = GameAnimationSpeed.FAST,
            isTrumpSelection = false,
            previousMoveCompletedTrick = false
        )
        val slowPlay = HokmBotPacing.delayAfterEventMs(
            speed = GameAnimationSpeed.SLOW,
            isTrumpSelection = false,
            previousMoveCompletedTrick = false
        )
        assertEquals(1350L, fastPlay)
        assertEquals(3000L, slowPlay)
        assertTrue(fastPlay < normalPlay && normalPlay < slowPlay)
    }

    @Test
    fun nonLeader_opensAndCachesLocalHand_doesNotDispatchLeaderCommands_andClearsSecretsOnExit() {
        val peerId = PlayerId("human-guest")
        val keyPairs = mapOf(
            dealerId to PrivatePayloadSealer.generateRecipientKeyPair(),
            peerId to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sm = newStateMachine(p1 = dealerId, p2 = peerId)
        val driver = HokmLifecycleDriver(SessionBotCoordinator())
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()

        // 1. In HAND_DEAL_PENDING, non-leader MUST NOT propose deal
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(21L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 2_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(1L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(proposed.isEmpty())
        assertTrue(enqueued.isEmpty())
        assertTrue(driver.localHand().isEmpty())

        // 2. Once dealt & remaining deal committed, non-leader opens its 13-card hand
        val playing = dealToPlaying(sm, keyPairs, seed = 802L)
        assertEquals(HokmPhase.PLAYING, playing.phase)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = playing,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(22L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 3_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(2L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertEquals(13, driver.localHand().size)
        assertTrue(proposed.isEmpty())
        assertTrue(enqueued.isEmpty())

        // Non-leader MUST NOT propose turn timeout
        driver.driveTurnTimeout(
            roomId = roomId,
            hokm = playing,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            sealerHook = sealer,
            isLeaderWithCommittedNoOp = false,
            nowMs = 99_000L,
            localAnchoredRemainingMs = { _, _, _, _ -> 0L },
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(3L, 1L, id)
            }
        )
        assertTrue(proposed.isEmpty())

        // 3. Leaving IN_MATCH clears local hand cache immediately
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.LOBBY,
            state = playing,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(23L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 4_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(4L, 1L, id) },
            enqueueCommand = { _, _ -> },
            onErrorFa = {},
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(driver.localHand().isEmpty())
        assertFalse(driver.hasDealerSecrets())
    }

    @Test
    fun leader_dealsSealsRemainingDispatchesTimeoutAndClearsSecrets() {
        val keyPairs = mapOf(
            dealerId to PrivatePayloadSealer.generateRecipientKeyPair(),
            botId to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sm = newStateMachine()
        val parts = participantsMap()
        val driver = HokmLifecycleDriver(SessionBotCoordinator())
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val errors = mutableListOf<String>()

        // 1. Leader deals initial 5 cards in HAND_DEAL_PENDING
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(901L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 2_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(1L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(errors.isEmpty())
        assertEquals(1, proposed.size)
        assertTrue(driver.hasDealerSecrets())
        val dealCmd = HokmBinaryCodec.decodeFromEnvelope(proposed.single().second)
        assertTrue(dealCmd is HokmCommand.CommitHandDeal)
        assertTrue(
            sm.applyCommand(sessionContext(parts, logIndex = 2L), proposed.single().first, dealCmd)
                is GameTransitionOutcome.Applied
        )
        assertEquals(HokmPhase.TRUMP_SELECTION, sm.state.phase)

        // 2. Select trump suit -> REMAINING_DEAL_PENDING -> leader enqueues CommitRemainingDeal
        val hakem = sm.state.hakemPlayerId!!
        assertTrue(
            sm.applyCommand(
                sessionContext(parts, logIndex = 3L),
                ActionId("hokm-select-trump"),
                HokmCommand.SelectTrumpSuit(hakem, PlayingSuit.HEARTS, 2_100L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(HokmPhase.REMAINING_DEAL_PENDING, sm.state.phase)

        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(902L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 2_200L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(2L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(errors.isEmpty())
        assertEquals(1, enqueued.size)
        val remCmd = HokmBinaryCodec.decodeFromEnvelope(enqueued.single().second)
        assertTrue(remCmd is HokmCommand.CommitRemainingDeal)
        assertTrue(
            sm.applyCommand(sessionContext(parts, logIndex = 4L), enqueued.single().first, remCmd)
                is GameTransitionOutcome.Applied
        )
        assertEquals(HokmPhase.PLAYING, sm.state.phase)

        // 3. Leader proposes dealer-backed ExpireTurnTimer when remaining time hits 0
        proposed.clear()
        driver.driveTurnTimeout(
            roomId = roomId,
            hokm = sm.state,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            sealerHook = sealer,
            isLeaderWithCommittedNoOp = true,
            nowMs = 30_000L,
            localAnchoredRemainingMs = { _, _, _, _ -> 0L },
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(3L, 1L, id)
            }
        )
        assertEquals(1, proposed.size)
        assertTrue(HokmBinaryCodec.decodeFromEnvelope(proposed.single().second) is HokmCommand.ExpireTurnTimer)

        // 4. clearSecrets() empties local hand and dealer secrets
        driver.clearSecrets()
        assertTrue(driver.localHand().isEmpty())
        assertFalse(driver.hasDealerSecrets())
    }

    @Test
    fun leader_botTrumpAndPlayRespectPacing_andTrumpAceEmoteDoesNotDuplicate() {
        val keyPairs = mapOf(
            dealerId to PrivatePayloadSealer.generateRecipientKeyPair(),
            botId to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sm = newStateMachine()
        val playing = dealToPlaying(sm, keyPairs, seed = 951L)
        val botCoordinator = SessionBotCoordinator()
        botCoordinator.setAnimationSpeed(GameAnimationSpeed.NORMAL)
        val driver = HokmLifecycleDriver(botCoordinator)
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val emitted = mutableListOf<Triple<String, PlayerId, List<String>>>()

        // 1. Bot trump selection respects 1100 ms base delay
        val botTrumpState = playing.copy(
            phase = HokmPhase.TRUMP_SELECTION,
            hakemPlayerId = botId,
            trumpSuit = null
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = botTrumpState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(952L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 10_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(1L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertTrue(enqueued.isEmpty())
        assertEquals(12_300L, botCoordinator.scheduledTurnReadyAtMs())

        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = botTrumpState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(953L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 12_300L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(2L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, enqueued.size)
        assertTrue(HokmBinaryCodec.decodeFromEnvelope(enqueued.single().second) is HokmCommand.SelectTrumpSuit)

        // 2. Trick completion where bot trumps opponent's Ace emits emote once and uses 1600 ms pacing
        enqueued.clear()
        val trickCompletedState = playing.copy(
            phase = HokmPhase.PLAYING,
            trumpSuit = PlayingSuit.SPADES,
            currentTurnPlayerId = botId,
            turnCounter = playing.turnCounter + 1,
            completedTricksCount = playing.completedTricksCount + 1,
            lastCompletedTrick = HokmCompletedTrick(
                trickNumber = 1,
                cards = listOf(
                    HokmPlayedCard(
                        playerId = dealerId,
                        slotRef = DeckSlotRef(deckEpoch = 1, slotIndex = 0),
                        card = StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.ACE)
                    ),
                    HokmPlayedCard(
                        playerId = botId,
                        slotRef = DeckSlotRef(deckEpoch = 1, slotIndex = 1),
                        card = StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.TWO)
                    )
                ),
                leadSuit = PlayingSuit.HEARTS,
                winnerPlayerId = botId,
                winningCard = StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.TWO),
                turnCounterAtCompletion = playing.turnCounter + 1
            )
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = trickCompletedState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(954L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 20_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(3L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, emitted.size)
        assertTrue(emitted.single().first.startsWith("hokm-trump-ace:"))
        assertEquals(botId, emitted.single().second)
        assertEquals(listOf("cool", "wow", "fire"), emitted.single().third)
        assertTrue(enqueued.isEmpty())
        assertEquals(22_800L, botCoordinator.scheduledTurnReadyAtMs())

        // At deadline, bot dispatches PlayCard and does NOT duplicate emote
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = trickCompletedState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(955L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 22_800L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(4L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, emitted.size)
        assertEquals(1, enqueued.size)
        assertTrue(HokmBinaryCodec.decodeFromEnvelope(enqueued.single().second) is HokmCommand.PlayCard)

        // reset() clears local hand cache
        driver.reset()
        assertTrue(driver.localHand().isEmpty())
    }
}
