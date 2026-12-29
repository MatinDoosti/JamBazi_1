package com.example.session.social

import com.example.governance.PlayerId
import com.example.session.ContextualQuickPhraseCatalog
import com.example.session.FloatingTabletopEmote
import com.example.ui.motion.GamePacingConfig
import kotlin.math.abs

/**
 * رخداد قابل مشاهده در بازی تک‌نفره با ربات که ممکن است با یک حباب کوتاه و ظریف همراه شود.
 */
enum class BotReactionMilestone {
    TURN_PROGRESS,
    BIG_SCORE_JUMP,
    MATCH_WON_BY_BOT,
    MATCH_LOST_BY_BOT
}

/**
 * محرک سبک، قطعی و دارای کول‌داون سخت‌گیرانه برای واکنش‌های کوتاه ربات‌ها روی میز بازی.
 *
 * - حداقل فاصله زمانی بین دو حباب ربات (`MIN_COOLDOWN_MS = 14_000L`) تا هرگز آزاردهنده نشود.
 * - حداکثر یک حباب هم‌زمان ربات.
 * - در حالت تست (`GamePacingConfig.instantForTests`) یا خاموش بودن انیمیشن‌ها کاملاً غیرفعال است.
 */
class BotReactionTrigger(
    private val minCooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val turnInterval: Int = DEFAULT_TURN_INTERVAL
) {
    init {
        require(minCooldownMs >= 12_000L) { "Bot reaction cooldown must be at least 12s to avoid spam" }
        require(turnInterval >= 3) { "Turn interval must be at least 3" }
    }

    private var lastEmissionMs: Long = Long.MIN_VALUE
    private var lastTurnBucket: Int = -1
    private var sequenceCounter: Long = 0L

    fun maybeCreateBubble(
        gameId: String,
        botPlayerId: PlayerId,
        botDisplayName: String,
        milestone: BotReactionMilestone,
        turnOrMoveCount: Int,
        nowMs: Long,
        animationsEnabled: Boolean,
        hasActiveBotBubble: Boolean,
        instantForTests: Boolean = GamePacingConfig.instantForTests
    ): FloatingTabletopEmote? {
        if (instantForTests || !animationsEnabled) return null
        if (hasActiveBotBubble) return null

        val bypassCooldownForFinish = milestone == BotReactionMilestone.MATCH_WON_BY_BOT ||
            milestone == BotReactionMilestone.MATCH_LOST_BY_BOT
        if (!bypassCooldownForFinish && lastEmissionMs != Long.MIN_VALUE && nowMs - lastEmissionMs < minCooldownMs) {
            return null
        }

        if (milestone == BotReactionMilestone.TURN_PROGRESS) {
            if (turnOrMoveCount <= 0 || turnOrMoveCount % turnInterval != 0) return null
            val bucket = turnOrMoveCount / turnInterval
            if (bucket == lastTurnBucket) return null
            lastTurnBucket = bucket
        }

        val phrases = ContextualQuickPhraseCatalog.phrasesForGame(gameId)
        val (emoji, phrase) = when (milestone) {
            BotReactionMilestone.MATCH_WON_BY_BOT -> "😎" to "دست خوش، برد خوبی بود!"
            BotReactionMilestone.MATCH_LOST_BY_BOT -> "👏" to "آفرین! عالی بازی کردی"
            BotReactionMilestone.BIG_SCORE_JUMP -> {
                val chosen = phrases[abs((turnOrMoveCount * 31) + botPlayerId.value.hashCode()) % phrases.size]
                chosen.emoji to chosen.textFa
            }
            BotReactionMilestone.TURN_PROGRESS -> {
                val chosen = phrases[abs(turnOrMoveCount + botPlayerId.value.hashCode()) % phrases.size]
                chosen.emoji to chosen.textFa
            }
        }

        lastEmissionMs = nowMs
        val seq = ++sequenceCounter
        val cleanBotName = botDisplayName.replace("(ربات)", "").trim().ifBlank { "ربات" }
        return FloatingTabletopEmote(
            id = "bot-banter-$seq",
            senderPlayerId = botPlayerId,
            senderDisplayName = cleanBotName,
            emoteId = "ctx_${milestone.name.lowercase()}",
            emoji = emoji,
            phraseFa = phrase,
            receivedAtMonotonicMs = nowMs
        )
    }

    fun reset() {
        lastEmissionMs = Long.MIN_VALUE
        lastTurnBucket = -1
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS: Long = 14_000L
        const val DEFAULT_TURN_INTERVAL: Int = 4
        const val BUBBLE_TTL_MS: Long = 2_800L
    }
}
