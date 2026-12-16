package com.example.raft.core

import kotlin.random.Random

/**
 * ساعت انتزاعی برای کنترل قطعی زمان منطقی در موتور Raft و آزمون‌ها.
 */
interface RaftClock {
    fun nowMs(): Long
}

class LogicalClock(initialMs: Long = 0L) : RaftClock {
    private var currentMs: Long = initialMs

    override fun nowMs(): Long = currentMs

    fun advanceBy(deltaMs: Long) {
        require(deltaMs >= 0L) { "Logical clock cannot move backwards ($deltaMs)" }
        currentMs += deltaMs
    }

    fun setTo(timestampMs: Long) {
        require(timestampMs >= currentMs) { "Logical clock cannot move backwards ($timestampMs < $currentMs)" }
        currentMs = timestampMs
    }
}

/**
 * مولد اعداد تصادفی قطعی (با بذر مشخص) برای بازه تصادفی مهلت انتخابات Raft.
 */
interface RaftRandom {
    fun nextLong(fromInclusive: Long, untilExclusive: Long): Long
    fun nextDouble(): Double
}

class SeededRaftRandom(seed: Long) : RaftRandom {
    private val random = Random(seed)

    override fun nextLong(fromInclusive: Long, untilExclusive: Long): Long {
        require(untilExclusive > fromInclusive) {
            "untilExclusive ($untilExclusive) must be > fromInclusive ($fromInclusive)"
        }
        return random.nextLong(fromInclusive, untilExclusive)
    }

    override fun nextDouble(): Double = random.nextDouble()
}
