package com.example.session.games

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Actor-confined scheduler that offloads CPU-bound bot move searches onto [computeDispatcher]
 * (default `Dispatchers.Default`) without blocking the session actor or Raft election timers.
 *
 * All mutable fields ([generation], [activeKey], [activeJob]) must be accessed strictly on the
 * owning [actorScope] thread. Results arriving after turn changes, rematches, or shutdown are
 * discarded via both generation checks and [isStillValid].
 */
internal class OffloadedBotTask<T>(
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private var generation: Long = 0L
    private var activeKey: String? = null
    private var activeJob: Job? = null

    fun isComputingFor(key: String): Boolean = activeKey == key && activeJob?.isActive == true

    fun activeTaskKey(): String? = activeKey

    /**
     * Launches [compute] off the actor thread for [key] if not already in flight.
     * Cancels any stale computation running for a different key.
     * When [actorScope] is null (synchronous unit test mode), executes inline.
     */
    fun launchOrRun(
        key: String,
        actorScope: CoroutineScope?,
        compute: () -> T,
        isStillValid: () -> Boolean,
        onResult: (T) -> Unit
    ) {
        if (actorScope == null) {
            if (isStillValid()) {
                onResult(compute())
            }
            return
        }
        if (activeKey == key && activeJob?.isActive == true) {
            return
        }
        cancel()
        val myGen = ++generation
        activeKey = key
        activeJob = actorScope.launch {
            val result = try {
                withContext(computeDispatcher) { compute() }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                if (myGen == generation && activeKey == key) {
                    activeKey = null
                    activeJob = null
                }
                return@launch
            }
            if (myGen != generation || activeKey != key) {
                return@launch
            }
            activeKey = null
            activeJob = null
            if (isStillValid()) {
                onResult(result)
            }
        }
    }

    fun cancel() {
        generation++
        activeKey = null
        activeJob?.cancel()
        activeJob = null
    }
}
