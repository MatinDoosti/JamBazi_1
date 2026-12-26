package com.example.game.bluff

import com.example.domain.model.BotDifficulty
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.StandardPlayingCard
import kotlin.random.Random

/**
 * تصمیم هوشمند ربات «بلوف» با استفاده اکید از وضعیت سانسورشده (بدون هیچ‌گونه تقلب!).
 */
sealed interface BluffBotDecision {
    data class PlayClaim(
        val cardIds: List<String>,
        val claimedRank: PlayingRank
    ) : BluffBotDecision

    data object CallBluff : BluffBotDecision
    data object PassTurn : BluffBotDecision
}

/**
 * هوش مصنوعی شمارش کارت و بلوف‌زن احتمالی برای بازی «بلوف».
 *
 * - فقط به دست خود ربات + تعداد ادعاهای عمومی + اندازه دسته وسط دسترسی دارد.
 * - تشخیص ریاضی قطعی: اگر `botCopies + lastBatchCount > 4` باشد، در سطوح متوسط و سخت فوراً «بلوف!» می‌زند!
 * - اگر `claimedRankTallyInPile + botCopies > 4` باشد، احتمال «بلوف!» به‌شدت بالا می‌رود.
 */
object BluffBotAi {

    fun chooseMove(
        redactedState: BluffMatchState,
        botPlayerId: com.example.governance.PlayerId,
        difficulty: BotDifficulty,
        rng: Random = Random.Default
    ): BluffBotDecision {
        // همیشه روی نمای کاملاً امن کار می‌کنیم تا حتی اگر کسی state اصلی را پاس دهد، ربات تقلب نکند.
        val view = if (redactedState.isRedacted) redactedState else redactedState.redactedForViewer(botPlayerId)
        val hand = view.handOf(botPlayerId)

        // ۱. فاز محافظت دست آخر: حریف ادعا کرده آخرین کارتش را گذاشته!
        if (view.phase == BluffPhase.FINAL_CHALLENGE) {
            val claimedRank = view.lastBatchClaimedRank
            val batchCount = view.lastBatchCount
            if (claimedRank != null && batchCount > 0) {
                val myCopies = hand.count { it.rank == claimedRank }
                // اگر از نظر ریاضی غیرممکن است، قطعاً بلوف!
                if (myCopies + batchCount > 4) {
                    return BluffBotDecision.CallBluff
                }
                val tally = view.claimedRankTallyInPile[claimedRank] ?: batchCount
                val suspicion = when {
                    myCopies + tally > 4 -> 0.85
                    batchCount >= 3 -> 0.72
                    batchCount == 2 -> 0.58
                    else -> 0.44
                }
                val callChance = when (difficulty) {
                    BotDifficulty.EASY -> (suspicion * 0.55).coerceIn(0.25, 0.70)
                    BotDifficulty.MEDIUM -> suspicion.coerceIn(0.42, 0.90)
                    BotDifficulty.HARD -> (suspicion + 0.14).coerceIn(0.55, 0.96)
                }
                return if (rng.nextDouble() < callChance) {
                    BluffBotDecision.CallBluff
                } else {
                    BluffBotDecision.PassTurn
                }
            }
            return BluffBotDecision.CallBluff
        }

        // ۲. بررسی فراخوانی «بلوف!» روی آخرین دسته
        if (view.canCallBluff(botPlayerId)) {
            val claimedRank = view.lastBatchClaimedRank!!
            val batchCount = view.lastBatchCount
            val myCopies = hand.count { it.rank == claimedRank }
            val tallyInPile = view.claimedRankTallyInPile[claimedRank] ?: batchCount
            val accusedHandCount = view.lastBatchPlayerId?.let { view.handCountOf(it) } ?: 5

            // تشخیص قطعی ریاضی: بیش از ۴ برگ از یک رتبه در دسته ۵۲/۳۲ برگی وجود ندارد!
            if (myCopies + batchCount > 4) {
                val mustCall = when (difficulty) {
                    BotDifficulty.EASY -> rng.nextDouble() < 0.78
                    BotDifficulty.MEDIUM, BotDifficulty.HARD -> true
                }
                if (mustCall) return BluffBotDecision.CallBluff
            }

            // شمارش کارت‌های ادعاشده در دسته وسط
            var bluffProb = 0.0
            val totalClaimedAndHeld = myCopies + tallyInPile
            if (totalClaimedAndHeld > 4) {
                bluffProb += when (difficulty) {
                    BotDifficulty.EASY -> 0.22
                    BotDifficulty.MEDIUM -> 0.48
                    BotDifficulty.HARD -> 0.72
                }
            }
            if (batchCount >= 4) bluffProb += 0.48
            else if (batchCount == 3) bluffProb += if (myCopies >= 1) 0.42 else 0.22
            else if (batchCount == 2 && myCopies >= 2) bluffProb += 0.34
            else if (batchCount == 1 && myCopies == 3) bluffProb += 0.28

            // اگر حریف در آستانه برد است، با تردید بیشتر بررسی کن
            if (accusedHandCount <= 2) bluffProb += 0.16

            // اگر دسته وسط خیلی بزرگ است، ربات محتاط‌تر عمل می‌کند
            if (view.centerPileCount >= 14 && totalClaimedAndHeld <= 4 && batchCount < 3) {
                bluffProb *= when (difficulty) {
                    BotDifficulty.EASY -> 0.85
                    BotDifficulty.MEDIUM -> 0.65
                    BotDifficulty.HARD -> 0.55
                }
            }

            // حداقل شانس کوچک برای هیجان طبیعی بازی
            bluffProb += when (difficulty) {
                BotDifficulty.EASY -> 0.05
                BotDifficulty.MEDIUM -> 0.03
                BotDifficulty.HARD -> 0.02
            }

            if (rng.nextDouble() < bluffProb.coerceIn(0.0, 0.92)) {
                return BluffBotDecision.CallBluff
            }
        }

        // اگر به هر دلیل دست خالی بود، پاس بده
        if (hand.isEmpty()) {
            return BluffBotDecision.PassTurn
        }

        // ۳. شروع دور جدید (انتخاب آزاد رتبه در کلاسیک ایرانی / سریع ۳۲)
        if (view.canChooseRankFreely()) {
            val grouped = hand.groupBy { it.rank }
            // اولویت: بازی صادقانه با بیشترین تعداد یک رتبه (یا بلوف زیرکانه با ۱ کارت در سطح سخت)
            val bestEntry = grouped.maxWithOrNull(
                compareBy<Map.Entry<PlayingRank, List<StandardPlayingCard>>> { it.value.size }
                    .thenBy { -BluffRulesEngine.rankOrderForDisplay(it.key) }
            )!!
            val honestCards = bestEntry.value.take(BluffConstants.MAX_BATCH_SIZE)
            return BluffBotDecision.PlayClaim(
                cardIds = honestCards.map { it.toCode() },
                claimedRank = bestEntry.key
            )
        }

        // ۴. ادامه دور یا گونه صعودی
        val requiredRank = view.activeClaimRankForPlay() ?: hand.first().rank
        val matching = hand.filter { it.rank == requiredRank }

        if (matching.isNotEmpty()) {
            // صادقانه بازی کن! اگر بیش از ۲ کارت داری و می‌خواهی کم‌کم دستت را خالی کنی، همه (تا ۴ تا) را بگذار.
            val playCount = when (difficulty) {
                BotDifficulty.EASY -> matching.size.coerceAtMost(2)
                BotDifficulty.MEDIUM, BotDifficulty.HARD -> matching.size.coerceAtMost(BluffConstants.MAX_BATCH_SIZE)
            }
            return BluffBotDecision.PlayClaim(
                cardIds = matching.take(playCount).map { it.toCode() },
                claimedRank = requiredRank
            )
        }

        // کارتی با رتبه لازم نداریم! آیا پاس بدهیم یا بلوف بزنیم؟
        if (view.canPass(botPlayerId)) {
            val passChance = when {
                view.centerPileCount >= 12 -> 0.72
                view.centerPileCount >= 7 -> 0.56
                hand.size <= 3 -> 0.25
                else -> when (difficulty) {
                    BotDifficulty.EASY -> 0.45
                    BotDifficulty.MEDIUM -> 0.52
                    BotDifficulty.HARD -> 0.58
                }
            }
            if (rng.nextDouble() < passChance) {
                return BluffBotDecision.PassTurn
            }
        }

        // بلوف استراتژیک با ۱ یا ۲ کارت کم‌تکرار (از کارت‌های تکی دست)
        val singletonsFirst = hand
            .groupBy { it.rank }
            .values
            .sortedWith(compareBy<List<StandardPlayingCard>> { it.size }.thenBy {
                BluffRulesEngine.rankOrderForDisplay(it.first().rank)
            })
            .flatten()
        val bluffCount = when {
            singletonsFirst.size == 1 -> 1
            difficulty == BotDifficulty.HARD && rng.nextDouble() < 0.75 -> 1
            rng.nextDouble() < 0.30 -> 2
            else -> 1
        }.coerceAtMost(singletonsFirst.size).coerceAtMost(BluffConstants.MAX_BATCH_SIZE)

        return BluffBotDecision.PlayClaim(
            cardIds = singletonsFirst.take(bluffCount).map { it.toCode() },
            claimedRank = requiredRank
        )
    }
}
