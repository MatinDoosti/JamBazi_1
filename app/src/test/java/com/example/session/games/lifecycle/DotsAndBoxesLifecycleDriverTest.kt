package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.core.GameParticipantSnapshot
import com.example.game.dotsandboxes.BoardBox
import com.example.game.dotsandboxes.DotsAndBoxesBinaryCodec
import com.example.game.dotsandboxes.DotsAndBoxesCommand
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DotsAndBoxesLifecycleDriverTest {

    private val roomId = RoomId("room-db-driver")
    private val botId = BotPlayerCatalog.catalog[0].playerId
    private val humanId = PlayerId("human-1")

    private fun baseState(
        currentTurn: PlayerId = botId,
        turnSeq: Long = 1L,
        moveCount: Int = 0,
        lastClaimedBy: PlayerId? = null,
        lastCompletedBoxes: List<BoardBox> = emptyList(),
        lastMoveGrantedBonusTurn: Boolean = false,
        phase: DotsAndBoxesPhase = DotsAndBoxesPhase.PLAYING
    ): DotsAndBoxesMatchState {
        val config = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4, turnTimeLimitMs = null)
        return DotsAndBoxesMatchState(
            config = config,
            phase = phase,
            participants = mapOf(
                botId to GameParticipantSnapshot(botId, "ربات", 1L, ParticipantStatus.ACTIVE),
                humanId to GameParticipantSnapshot(humanId, "آرش", 2L, ParticipantStatus.ACTIVE)
            ),
            turnOrder = listOf(botId, humanId),
            currentTurnPlayerId = currentTurn,
            turnSequenceNumber = turnSeq,
            lastEventLogicalMs = 500L,
            horizontalEdges = List(4) { List(3) { null } },
            verticalEdges = List(3) { List(4) { null } },
            boxOwners = List(3) { List(3) { null } },
            lastClaimedBy = lastClaimedBy,
            lastCompletedBoxes = lastCompletedBoxes,
            lastMoveGrantedBonusTurn = lastMoveGrantedBonusTurn,
            moveCount = moveCount,
            scores = mapOf(botId to 0, humanId to 0)
        )
    }

    @Test
    fun nonLeader_doesNotScheduleOrDispatchOrEmitEmotes() {
        val botCoordinator = SessionBotCoordinator()
        val driver = DotsAndBoxesLifecycleDriver(botCoordinator)
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val emotes = mutableListOf<String>()

        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = baseState(
                lastClaimedBy = botId,
                lastCompletedBoxes = listOf(BoardBox(0, 0), BoardBox(0, 1))
            ),
            isLeaderWithCommittedNoOp = false,
            nowMs = 1_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { key, _, _, _ -> emotes += key }
        )

        assertTrue(enqueued.isEmpty())
        assertTrue(emotes.isEmpty())
        assertNull(botCoordinator.scheduledTurnKey())
    }

    @Test
    fun leader_respectsCoordinatorDelayAndDispatchesClaimEdgeOnceReady() {
        val botCoordinator = SessionBotCoordinator()
        botCoordinator.setAnimationSpeed(GameAnimationSpeed.NORMAL)
        val driver = DotsAndBoxesLifecycleDriver(botCoordinator)
        val expectedDelay = DotsAndBoxesBotPacing.delayForTurnMs(
            speed = GameAnimationSpeed.NORMAL,
            isChainCaptureContinuation = false
        )
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val applied = mutableSetOf<ActionId>()
        val state = baseState(turnSeq = 2L, moveCount = 3)

        // First tick schedules turn; not yet ready
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = state,
            isLeaderWithCommittedNoOp = true,
            nowMs = 10_000L,
            isActionPendingOrApplied = { it in applied },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(enqueued.isEmpty())
        assertEquals(10_000L + expectedDelay, botCoordinator.scheduledTurnReadyAtMs())

        // 1ms before deadline: still waiting
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = state,
            isLeaderWithCommittedNoOp = true,
            nowMs = 10_000L + expectedDelay - 1L,
            isActionPendingOrApplied = { it in applied },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(enqueued.isEmpty())

        // At deadline: dispatches valid ClaimEdge
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = state,
            isLeaderWithCommittedNoOp = true,
            nowMs = 10_000L + expectedDelay,
            isActionPendingOrApplied = { it in applied },
            enqueueCommand = { id, env ->
                enqueued += id to env
                applied += id
            },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertEquals(1, enqueued.size)
        val decoded = DotsAndBoxesBinaryCodec.decodeFromEnvelope(enqueued.single().second)
        assertTrue(decoded is DotsAndBoxesCommand.ClaimEdge)
        val claim = decoded as DotsAndBoxesCommand.ClaimEdge
        assertEquals(botId, claim.playerId)
        assertEquals(10_000L + expectedDelay, claim.nowLogicalMs)

        // Calling again with action already applied does not double-enqueue
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = state,
            isLeaderWithCommittedNoOp = true,
            nowMs = 10_000L + expectedDelay + 50L,
            isActionPendingOrApplied = { it in applied },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertEquals(1, enqueued.size)
    }

    @Test
    fun chainCaptureContinuation_usesShorterDelayUntilReset() {
        val botCoordinator = SessionBotCoordinator()
        botCoordinator.setAnimationSpeed(GameAnimationSpeed.NORMAL)
        val driver = DotsAndBoxesLifecycleDriver(botCoordinator)
        val normalDelay = DotsAndBoxesBotPacing.delayForTurnMs(GameAnimationSpeed.NORMAL, false)
        val chainDelay = DotsAndBoxesBotPacing.delayForTurnMs(GameAnimationSpeed.NORMAL, true)
        assertTrue(chainDelay < normalDelay)

        // Observe match 0 first (human turn)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = baseState(currentTurn = humanId, turnSeq = 1L),
            isLeaderWithCommittedNoOp = true,
            nowMs = 1_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { _, _ -> },
            onBotEmoteEvent = { _, _, _, _ -> }
        )

        // Same match, bot bonus turn -> shorter chain continuation delay
        val bonusState = baseState(
            currentTurn = botId,
            turnSeq = 2L,
            moveCount = 5,
            lastClaimedBy = botId,
            lastMoveGrantedBonusTurn = true
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = bonusState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 2_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { _, _ -> },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertEquals(2_000L + chainDelay, botCoordinator.scheduledTurnReadyAtMs())

        // After reset(), same matchKey is treated as unobserved -> normal delay
        driver.reset()
        botCoordinator.clearScheduledTurn()
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = bonusState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 5_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { _, _ -> },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertEquals(5_000L + normalDelay, botCoordinator.scheduledTurnReadyAtMs())
    }

    @Test
    fun doubleBoxCapture_emitsBotEmoteCallbackWithExpectedBotAndKey() {
        val botCoordinator = SessionBotCoordinator()
        val driver = DotsAndBoxesLifecycleDriver(botCoordinator)
        val emitted = mutableListOf<Triple<String, PlayerId, List<String>>>()

        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 1,
            state = baseState(
                currentTurn = humanId,
                turnSeq = 7L,
                lastClaimedBy = botId,
                lastCompletedBoxes = listOf(BoardBox(0, 0), BoardBox(0, 1))
            ),
            isLeaderWithCommittedNoOp = true,
            nowMs = 3_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { _, _ -> },
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )

        assertEquals(1, emitted.size)
        assertEquals("db-emote:room-db-driver:1:t7", emitted.single().first)
        assertEquals(botId, emitted.single().second)
        assertEquals(listOf("cool", "fire"), emitted.single().third)
    }
}
