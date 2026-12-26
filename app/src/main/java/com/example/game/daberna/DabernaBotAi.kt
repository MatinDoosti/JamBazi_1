package com.example.game.daberna

import com.example.domain.model.BotDifficulty
import com.example.domain.model.GameAnimationSpeed
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import kotlin.random.Random

/**
 * هوش مصنوعی کالیبره‌شده رقبای دبرنا.
 * - ربات‌ها اعداد خارج‌شده را با تاخیر طبیعی روی کارت خود مهره می‌گذارند.
 * - در سطح آسان کمی کندتر عمل کرده و گاهی ادعای فوری تک‌خط را یک مهره دیرتر می‌زنند.
 * - در سطح سخت سریع و دقیق برای تک‌خط، دوخط و دبرنا اقدام می‌کنند.
 */
object DabernaBotAi {

    fun drawIntervalMs(speed: GameAnimationSpeed): Long =
        if (GamePacingConfig.instantForTests) 0L else when (speed) {
            GameAnimationSpeed.SLOW -> 3_800L
            GameAnimationSpeed.NORMAL -> 2_800L
            GameAnimationSpeed.FAST -> 1_800L
        }

    fun markReactionDelayMs(difficulty: BotDifficulty, speed: GameAnimationSpeed): Long {
        if (GamePacingConfig.instantForTests) return 0L
        val speedFactor = when (speed) {
            GameAnimationSpeed.SLOW -> 1.25
            GameAnimationSpeed.NORMAL -> 1.0
            GameAnimationSpeed.FAST -> 0.72
        }
        val base = when (difficulty) {
            BotDifficulty.EASY -> 1_250L
            BotDifficulty.MEDIUM -> 720L
            BotDifficulty.HARD -> 340L
        }
        return (base * speedFactor).toLong().coerceAtLeast(220L)
    }

    /**
     * تصمیم بعدی ربات با احترام به پرچم `isPaused`.
     */
    fun chooseNextAction(
        state: DabernaMatchState,
        botPlayerId: PlayerId,
        difficulty: BotDifficulty,
        isPaused: Boolean = false,
        rng: Random = Random.Default
    ): DabernaCommand? {
        if (isPaused || state.phase != DabernaPhase.PLAYING) return null
        val bot = state.playerState(botPlayerId) ?: return null
        val drawn = state.drawnSet
        val logicalMs = state.lastEventLogicalMs + 1L

        // ۱) ابتدا بررسی ادعای جایزه (دبرنا > دوخط > تک‌خط)
        val claimPriority = listOf(
            DabernaPrizeType.DABERNA,
            DabernaPrizeType.DOUBLE_LINE,
            DabernaPrizeType.SINGLE_LINE
        )
        for (prize in claimPriority) {
            if (!state.isPrizeAwarded(prize) && bot.canClaimPrize(prize, drawn)) {
                val shouldMissQuickLine = difficulty == BotDifficulty.EASY &&
                    prize == DabernaPrizeType.SINGLE_LINE &&
                    rng.nextDouble() < 0.22
                if (!shouldMissQuickLine) {
                    return DabernaCommand.ClaimPrize(prizeType = prize, nowLogicalMs = logicalMs)
                }
            }
        }

        // ۲) اگر حالت دستی است، یک خانه اعلام‌شده و علامت‌نخورده را مهره‌گذاری کن
        if (state.config.daubMode == DabernaDaubMode.MANUAL) {
            val unmarkedPositions = ArrayList<Triple<Int, Int, Int>>()
            bot.cards.forEachIndexed { cardIdx, card ->
                val marked = bot.markedSetFor(cardIdx)
                for (r in 0 until card.rows) {
                    for (c in 0 until card.cols) {
                        val value = card.valueAt(r, c)
                        if (value != null && value in drawn && value !in marked) {
                            unmarkedPositions += Triple(cardIdx, r, c)
                        }
                    }
                }
            }
            if (unmarkedPositions.isNotEmpty()) {
                // ربات‌های سخت اول روی آخرین مهره کشیده‌شده تمرکز می‌کنند
                val prioritized = if (difficulty == BotDifficulty.HARD && state.currentTile != null) {
                    unmarkedPositions.firstOrNull { (ci, r, c) ->
                        bot.cards[ci].valueAt(r, c) == state.currentTile
                    } ?: unmarkedPositions.first()
                } else {
                    unmarkedPositions[rng.nextInt(unmarkedPositions.size)]
                }
                return DabernaCommand.MarkCell(
                    cardIndex = prioritized.first,
                    row = prioritized.second,
                    col = prioritized.third,
                    nowLogicalMs = logicalMs
                )
            }
        }

        return null
    }
}
