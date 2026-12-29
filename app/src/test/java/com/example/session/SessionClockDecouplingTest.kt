package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.RaftClock
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression test for Phase 101 Step 1:
 * Ensures idle periodic ticks do not spam `LiveSessionUiSnapshot` emissions on `uiState`,
 * while `monotonicClockMs` ticks throttled at the UI cadence (>= 150ms).
 */
class SessionClockDecouplingTest {

    private class ControllableClock(initialMs: Long) : RaftClock {
        private val now = AtomicLong(initialMs)
        override fun nowMs(): Long = now.get()
        fun advanceBy(deltaMs: Long): Long = now.addAndGet(deltaMs)
    }

    @Test
    fun idlePeriodicTicks_doNotReEmitUiSnapshot_andThrottleMonotonicClock() = runBlocking {
        val fakeClock = ControllableClock(10_000L)
        val keyStore = InMemoryIdentityStore()
        val identity = keyStore.getOrCreateIdentity("clock-test-node", IdentityKeyAlgorithm.ED25519)
        val transport = TcpLocalPeerTransport(
            TcpTransportConfig(
                bindHost = "127.0.0.1",
                preferredPort = 0,
                advertisedHostOverride = "127.0.0.1",
                connectTimeoutMs = 2_000,
                readTimeoutMs = 5_000
            )
        )
        val controller = LiveSessionRuntimeController(
            transport = transport,
            gameRegistry = DefaultGameRegistry.create(),
            localIdentityHandle = identity,
            clock = fakeClock,
            tickIntervalMs = 20L
        )
        try {
            controller.createRoom(
                roomId = RoomId("room-clock-decouple"),
                displayName = "تست ساعت",
                mode = RoomGovernanceMode.PLAYER_HOST,
                settings = LobbySettings(selectedGameId = "esm_famil", maxPlayers = 4)
            ).getOrThrow()

            // Wait for room creation, leader election, and lobby initialization to settle.
            val deadline = System.currentTimeMillis() + 4_000L
            while (
                !(controller.uiState.value.phase == LiveSessionPhase.ACTIVE &&
                    controller.uiState.value.roomState.phase == RoomPhase.LOBBY &&
                    controller.uiState.value.localRaftRoleName == "LEADER") &&
                System.currentTimeMillis() < deadline
            ) {
                fakeClock.advanceBy(25L)
                delay(20L)
            }
            assertEquals(LiveSessionPhase.ACTIVE, controller.uiState.value.phase)
            assertEquals(RoomPhase.LOBBY, controller.uiState.value.roomState.phase)
            // Let any trailing create-room commit snapshot drain before measuring idle ticks.
            delay(80L)

            // Record baseline emissions while idle.
            val baselineSnapshot = controller.uiState.value
            val snapshotDiffs = mutableListOf<String>()
            val snapshotEmissions = AtomicInteger(0)
            val clockEmissions = AtomicInteger(0)
            val prevClock = AtomicLong(controller.monotonicClockMs.value)
            val observedClockDeltas = mutableListOf<Long>()

            val snapJob = launch {
                var first = true
                controller.uiState.collect { snap ->
                    if (first) {
                        first = false
                    } else {
                        snapshotEmissions.incrementAndGet()
                        synchronized(snapshotDiffs) {
                            snapshotDiffs += "prev=$baselineSnapshot next=$snap"
                        }
                    }
                }
            }
            val clockJob = launch {
                var first = true
                controller.monotonicClockMs.collect { ts ->
                    if (first) {
                        first = false
                        prevClock.set(ts)
                    } else {
                        val delta = ts - prevClock.getAndSet(ts)
                        synchronized(observedClockDeltas) {
                            observedClockDeltas += delta
                        }
                        clockEmissions.incrementAndGet()
                    }
                }
            }

            try {
                // Advance the clock in 25ms increments across 20 ticks (500ms total logical time).
                repeat(20) {
                    fakeClock.advanceBy(25L)
                    delay(30L)
                }

                // Wait one short drain so collectors receive any emissions.
                delay(50L)

                assertEquals(
                    "Idle clock-only ticks must not emit redundant LiveSessionUiSnapshot updates: $snapshotDiffs",
                    0,
                    snapshotEmissions.get()
                )
                assertTrue(
                    "Expected throttled monotonicClockMs updates (got ${clockEmissions.get()})",
                    clockEmissions.get() in 1..4
                )
                val deltas = synchronized(observedClockDeltas) { observedClockDeltas.toList() }
                assertTrue(
                    "Every monotonicClockMs step must be >= 150ms, got $deltas",
                    deltas.all { it >= 150L }
                )
            } finally {
                snapJob.cancel()
                clockJob.cancel()
            }
        } finally {
            controller.shutdown()
        }
    }
}
