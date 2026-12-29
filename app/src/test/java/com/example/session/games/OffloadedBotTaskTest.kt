package com.example.session.games

import com.example.game.bot.BotPlayerCatalog
import com.example.game.chess.ChessBoardState
import com.example.game.chess.ChessMatchState
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessRulesConfig
import com.example.game.chess.ChessRulesEngine
import com.example.game.core.GameParticipantSnapshot
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.session.games.lifecycle.ChessLifecycleDriver
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for Phase 101 Step 2:
 * Ensures heavy bot thinking runs off the actor thread and discards stale results when
 * the turn, match, or validity state changes mid-computation.
 */
class OffloadedBotTaskTest {

    @Test
    fun launchOrRun_executesOffActorThread_andDeliversResultWhenValid() = runBlocking {
        val actorExecutor = Executors.newSingleThreadExecutor { r -> Thread(r, "test-actor") }
        val actorScope = CoroutineScope(SupervisorJob() + actorExecutor.asCoroutineDispatcher())
        val task = OffloadedBotTask<String>(Dispatchers.Default)
        val done = CountDownLatch(1)
        val computeThreadName = AtomicReference<String>()
        val resultThreadName = AtomicReference<String>()
        val delivered = AtomicReference<String>()

        try {
            actorExecutor.execute {
                task.launchOrRun(
                    key = "turn-1",
                    actorScope = actorScope,
                    compute = {
                        computeThreadName.set(Thread.currentThread().name)
                        "e2e4"
                    },
                    isStillValid = { true },
                    onResult = { move ->
                        resultThreadName.set(Thread.currentThread().name)
                        delivered.set(move)
                        done.countDown()
                    }
                )
            }
            assertTrue("Expected offloaded result", done.await(3, TimeUnit.SECONDS))
            assertEquals("e2e4", delivered.get())
            assertNotEquals(
                "compute must run off actor thread",
                true,
                computeThreadName.get().startsWith("test-actor")
            )
            assertTrue(
                "onResult must resume on actor thread, was ${resultThreadName.get()}",
                resultThreadName.get().startsWith("test-actor")
            )
        } finally {
            actorScope.cancel()
            actorExecutor.shutdownNow()
        }
    }

    @Test
    fun launchOrRun_discardsStaleResult_whenCancelledOrInvalidatedMidCompute() = runBlocking {
        val actorExecutor = Executors.newSingleThreadExecutor { r -> Thread(r, "test-actor-stale") }
        val actorScope = CoroutineScope(SupervisorJob() + actorExecutor.asCoroutineDispatcher())
        val task = OffloadedBotTask<String>(Dispatchers.Default)
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val stillValid = AtomicBoolean(true)
        val callbackCount = AtomicInteger(0)

        try {
            // Case A: isStillValid flips false mid-compute.
            actorExecutor.execute {
                task.launchOrRun(
                    key = "turn-stale-invalid",
                    actorScope = actorScope,
                    compute = {
                        entered.countDown()
                        release.await(2, TimeUnit.SECONDS)
                        "stale-move"
                    },
                    isStillValid = { stillValid.get() },
                    onResult = { callbackCount.incrementAndGet() }
                )
            }
            assertTrue(entered.await(2, TimeUnit.SECONDS))
            stillValid.set(false)
            release.countDown()
            Thread.sleep(150L)
            assertEquals("Invalidated stale result must not call onResult", 0, callbackCount.get())

            // Case B: cancelled via new key mid-compute; only the new key's result applies.
            val entered2 = CountDownLatch(1)
            val release2 = CountDownLatch(1)
            val delivered = mutableListOf<String>()
            val newDone = CountDownLatch(1)
            actorExecutor.execute {
                task.launchOrRun(
                    key = "turn-old",
                    actorScope = actorScope,
                    compute = {
                        entered2.countDown()
                        release2.await(2, TimeUnit.SECONDS)
                        "old-move"
                    },
                    isStillValid = { true },
                    onResult = { delivered += it }
                )
            }
            assertTrue(entered2.await(2, TimeUnit.SECONDS))
            actorExecutor.execute {
                task.launchOrRun(
                    key = "turn-new",
                    actorScope = actorScope,
                    compute = { "new-move" },
                    isStillValid = { true },
                    onResult = {
                        delivered += it
                        newDone.countDown()
                    }
                )
            }
            release2.countDown()
            assertTrue(newDone.await(2, TimeUnit.SECONDS))
            Thread.sleep(100L)
            assertEquals(listOf("new-move"), delivered)
        } finally {
            actorScope.cancel()
            actorExecutor.shutdownNow()
        }
    }

    @Test
    fun chessLifecycleDriver_discardsMoveWhenSequenceNumberChangesMidThink() = runBlocking {
        val actorExecutor = Executors.newSingleThreadExecutor { r -> Thread(r, "test-chess-actor") }
        val actorScope = CoroutineScope(SupervisorJob() + actorExecutor.asCoroutineDispatcher())
        val bot = BotPlayerCatalog.catalog.first()
        val human = PlayerId("human-1")
        val participants = mapOf(
            bot.playerId to GameParticipantSnapshot(bot.playerId, bot.displayNameFa, 1L, ParticipantStatus.ACTIVE),
            human to GameParticipantSnapshot(human, "انسان", 2L, ParticipantStatus.ACTIVE)
        )
        val initialState = ChessMatchState(
            matchId = "chess-stale-test",
            config = ChessRulesConfig(),
            board = ChessRulesEngine.createInitialState(ChessRulesConfig().variant, ByteArray(16)),
            participants = participants,
            whitePlayerId = bot.playerId,
            blackPlayerId = human,
            phase = ChessPhase.PLAYING,
            moveSequenceNumber = 0
        )
        val liveStateRef = AtomicReference(initialState)
        val coordinator = SessionBotCoordinator()
        val driver = ChessLifecycleDriver(coordinator, Dispatchers.Default)
        val enqueuedCount = AtomicInteger(0)

        try {
            val done = CountDownLatch(1)
            actorExecutor.execute {
                driver.drive(
                    roomId = RoomId("room-chess-stale"),
                    roomPhase = RoomPhase.IN_MATCH,
                    completedMatchCount = 0,
                    state = initialState,
                    isLeaderWithCommittedNoOp = true,
                    nowMs = 5_000L,
                    isActionPendingOrApplied = { false },
                    enqueueCommand = { _, _ -> enqueuedCount.incrementAndGet() },
                    onBotEmoteEvent = { _, _, _, _ -> },
                    computeScope = actorScope,
                    liveContextProvider = { Triple(RoomPhase.IN_MATCH, 0, liveStateRef.get()) },
                    isStillLeaderWithNoOp = { true },
                    liveNowMsProvider = { 5_100L }
                )
                // Immediately advance moveSequenceNumber so the in-flight search becomes stale.
                liveStateRef.set(initialState.copy(moveSequenceNumber = 1))
                done.countDown()
            }
            assertTrue(done.await(2, TimeUnit.SECONDS))
            // Allow background search to finish; stale check must prevent enqueueing.
            Thread.sleep(250L)
            assertFalse(
                "Stale chess move for old sequenceNumber must never be enqueued",
                enqueuedCount.get() > 0
            )
        } finally {
            driver.reset()
            actorScope.cancel()
            actorExecutor.shutdownNow()
        }
    }
}
