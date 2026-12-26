package com.example.session.games

import com.example.domain.model.BotDifficulty
import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.governance.PlayerId
import com.example.session.TabletopEmoteDefinition
import com.example.session.TabletopEmotes

/**
 * Actor-confined coordinator for bot turn pacing/scheduling and bot emote
 * deduplication and cooldowns.
 *
 * This class introduces no threads, dispatchers, or coroutine scopes. All mutable
 * scheduling and emote state must be accessed on the owning actor thread of
 * `LiveSessionRuntimeController`.
 */
internal class SessionBotCoordinator(
    private val maxTriggeredBotEmoteKeys: Int = DEFAULT_MAX_TRIGGERED_EMOTE_KEYS,
    private val botEmoteCooldownMs: Long = TabletopEmotes.BOT_EMOTE_COOLDOWN_MS
) {
    init {
        require(maxTriggeredBotEmoteKeys > 0) { "maxTriggeredBotEmoteKeys must be positive" }
        require(botEmoteCooldownMs >= 0L) { "botEmoteCooldownMs must be non-negative" }
    }

    @Volatile
    private var animationSpeed: GameAnimationSpeed = GameAnimationSpeed.NORMAL

    @Volatile
    private var botDifficulty: BotDifficulty = BotDifficulty.MEDIUM

    @Volatile
    private var thinkDelayMs: Long = GameAnimationSpeed.NORMAL.botDelayAfterDropMs()

    @Volatile
    private var isPaused: Boolean = false

    private var scheduledBotTurnKey: String? = null
    private var scheduledBotTurnReadyAtMs: Long = 0L
    private val lastBotEmoteMsByPlayer = HashMap<PlayerId, Long>()
    private val triggeredBotEmoteKeys = LinkedHashSet<String>()

    fun setAnimationSpeed(speed: GameAnimationSpeed) {
        animationSpeed = speed
        thinkDelayMs = speed.botDelayAfterDropMs()
    }

    fun setBotDifficulty(difficulty: BotDifficulty) {
        botDifficulty = difficulty
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
        if (!paused) {
            // Re-baseline deadline on resume so bots wait a fresh brief beat instead of firing instantaneously
            scheduledBotTurnKey = null
            scheduledBotTurnReadyAtMs = 0L
        }
    }

    fun isPaused(): Boolean = isPaused

    fun currentAnimationSpeed(): GameAnimationSpeed = animationSpeed

    fun currentBotDifficulty(): BotDifficulty = botDifficulty

    fun currentThinkDelayMs(): Long = thinkDelayMs

    fun scheduledTurnKey(): String? = scheduledBotTurnKey

    fun scheduledTurnReadyAtMs(): Long = scheduledBotTurnReadyAtMs

    fun clearScheduledTurn() {
        scheduledBotTurnKey = null
        scheduledBotTurnReadyAtMs = 0L
    }

    /**
     * Checks whether [turnKey] is ready to execute at [nowMs].
     * When [turnKey] differs from the currently scheduled key, schedules it and
     * invokes [computeDelayMs] exactly once to compute the readiness deadline.
     */
    fun isTurnReady(
        turnKey: String,
        nowMs: Long,
        computeDelayMs: () -> Long
    ): Boolean {
        if (isPaused) return false
        if (scheduledBotTurnKey != turnKey) {
            scheduledBotTurnKey = turnKey
            val delayMs = computeDelayMs().coerceAtLeast(0L)
            scheduledBotTurnReadyAtMs = nowMs + delayMs
        }
        return nowMs >= scheduledBotTurnReadyAtMs
    }

    /**
     * Records [eventKey] in a bounded FIFO set (evicting oldest entries when exceeding
     * [maxTriggeredBotEmoteKeys]) and selects a bot emote if the player is a bot,
     * the event passes deterministic trigger gating, and cooldown has elapsed.
     */
    fun selectBotEmoteIfAllowed(
        eventKey: String,
        botPlayerId: PlayerId,
        candidateEmoteIds: List<String>,
        nowMs: Long
    ): TabletopEmoteDefinition? {
        if (!BotPlayerCatalog.isBotPlayerId(botPlayerId)) return null
        if (!triggeredBotEmoteKeys.add(eventKey)) return null
        while (triggeredBotEmoteKeys.size > maxTriggeredBotEmoteKeys) {
            val iterator = triggeredBotEmoteKeys.iterator()
            if (!iterator.hasNext()) break
            iterator.next()
            iterator.remove()
        }
        if (candidateEmoteIds.isEmpty()) return null
        val hash = eventKey.hashCode() and 0x7fffffff
        if (hash % 100 >= EMOTE_TRIGGER_PERCENT) return null
        val lastBotMs = lastBotEmoteMsByPlayer[botPlayerId]
        if (lastBotMs != null && nowMs - lastBotMs < botEmoteCooldownMs) return null
        val chosenId = candidateEmoteIds.getOrNull(hash % candidateEmoteIds.size) ?: return null
        val def = TabletopEmotes.findById(chosenId) ?: return null
        lastBotEmoteMsByPlayer[botPlayerId] = nowMs
        return def
    }

    fun resolveBotDisplayName(roomDisplayName: String?, botPlayerId: PlayerId): String =
        roomDisplayName ?: BotPlayerCatalog.findProfile(botPlayerId)?.displayNameFa ?: "ربات"

    fun isEmoteKeyTracked(eventKey: String): Boolean = eventKey in triggeredBotEmoteKeys

    fun trackedEmoteKeyCount(): Int = triggeredBotEmoteKeys.size

    fun clearForRematch() {
        clearScheduledTurn()
        lastBotEmoteMsByPlayer.clear()
        triggeredBotEmoteKeys.clear()
    }

    fun clearAll() {
        clearScheduledTurn()
        lastBotEmoteMsByPlayer.clear()
        triggeredBotEmoteKeys.clear()
    }

    companion object {
        const val DEFAULT_MAX_TRIGGERED_EMOTE_KEYS: Int = 128
        private const val EMOTE_TRIGGER_PERCENT: Int = 42
    }
}
