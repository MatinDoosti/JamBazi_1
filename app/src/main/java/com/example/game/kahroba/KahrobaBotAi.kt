package com.example.game.kahroba

import com.example.domain.model.BotDifficulty
import com.example.domain.model.GameAnimationSpeed
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import kotlin.random.Random

/**
 * هوش مصنوعی موتورسازی راهبردی برای «کهربا» (Splendor).
 *
 * - ارزیابی کارت‌های قابل خرید (اولویت برد فوری، آزادسازی اشراف‌زاده/شهر، و بازده امتیاز به هزینه).
 * - برنامه‌ریزی برداشت گوهرهای هدفمند به سمت بهترین کارت دسترس‌پذیر سطح ۱/۲/۳ و نزدیک‌ترین اشراف‌زاده.
 * - رزرو هوشمند کارت‌های کلیدی (و مسدود کردن کارت برنده حریف در سطح `HARD`).
 * - بازگشت دقیق ژتون‌های کم‌ارزش‌ترین هنگام عبور از سقف ۱۰ ژتون.
 */
object KahrobaBotAi {

    fun turnThinkDelayMs(difficulty: BotDifficulty, speed: GameAnimationSpeed): Long {
        if (GamePacingConfig.instantForTests) return 0L
        val speedFactor = when (speed) {
            GameAnimationSpeed.SLOW -> 1.3
            GameAnimationSpeed.NORMAL -> 1.0
            GameAnimationSpeed.FAST -> 0.65
        }
        val base = when (difficulty) {
            BotDifficulty.EASY -> 980L
            BotDifficulty.MEDIUM -> 1_150L
            BotDifficulty.HARD -> 1_280L
        }
        return (base * speedFactor).toLong().coerceAtLeast(320L)
    }

    fun chooseNextAction(
        state: KahrobaMatchState,
        botPlayerId: PlayerId,
        difficulty: BotDifficulty,
        isPaused: Boolean = false,
        rng: Random = Random.Default
    ): KahrobaCommand? {
        if (isPaused || state.phase != KahrobaPhase.PLAYING) return null
        val bot = state.activePlayer ?: return null
        if (bot.playerId != botPlayerId) return null
        val logicalMs = state.lastEventLogicalMs + 1L

        return when (state.subPhase) {
            KahrobaSubPhase.DISCARD_TOKENS -> chooseDiscardTokens(state, bot, difficulty, logicalMs)
            KahrobaSubPhase.CHOOSE_NOBLE -> chooseNoble(state, bot, difficulty, logicalMs, rng)
            KahrobaSubPhase.NORMAL_TURN -> {
                // اگر ربات هنوز اشراف‌زاده ندارد و واجد شرایط است، قبل از حرکت اصلی اشراف‌زاده را دریافت کند (حداکثر 1 در کل بازی)
                if (!state.variant.usesCities && bot.visitedNobles.isEmpty()) {
                    val eligible = state.availableNobles.filter { bot.meetsNoble(it) }
                    if (eligible.isNotEmpty()) {
                        val chosen = if (difficulty == BotDifficulty.EASY && eligible.size > 1) {
                            eligible[rng.nextInt(eligible.size)]
                        } else {
                            eligible.maxByOrNull { it.requiredBonuses.values.sum() } ?: eligible.first()
                        }
                        return KahrobaCommand.SelectNoble(nobleId = chosen.id, nowLogicalMs = logicalMs)
                    }
                }
                chooseNormalTurnAction(state, bot, difficulty, logicalMs, rng)
            }
        }
    }

    private fun chooseDiscardTokens(
        state: KahrobaMatchState,
        bot: KahrobaPlayerState,
        difficulty: BotDifficulty,
        logicalMs: Long
    ): KahrobaCommand.DiscardTokens {
        val excess = state.excessTokensToDiscard(bot)
        val pool = LinkedHashMap(bot.tokens)
        val targetCard = selectTargetCard(state, bot, difficulty)
        val returned = LinkedHashMap<KahrobaGem, Int>()

        repeat(excess) {
            val candidate = KahrobaGem.ALL_GEMS
                .filter { (pool[it] ?: 0) > 0 }
                .minByOrNull { gem ->
                    if (gem == KahrobaGem.GOLD) {
                        1000 // Preserve gold jokers whenever possible
                    } else {
                        val neededForTarget = targetCard?.let {
                            (it.costOf(gem) - bot.bonusCount(gem)).coerceAtLeast(0)
                        } ?: 0
                        val owned = pool[gem] ?: 0
                        // Higher priority to return gems that exceed target need
                        (neededForTarget * 10) - owned
                    }
                } ?: return@repeat
            pool[candidate] = (pool[candidate] ?: 0) - 1
            returned[candidate] = (returned[candidate] ?: 0) + 1
        }
        return KahrobaCommand.DiscardTokens(tokens = returned, nowLogicalMs = logicalMs)
    }

    private fun chooseNoble(
        state: KahrobaMatchState,
        bot: KahrobaPlayerState,
        difficulty: BotDifficulty,
        logicalMs: Long,
        rng: Random
    ): KahrobaCommand.SelectNoble {
        val ids = state.eligibleNobleIds
        val chosenId = if (difficulty == BotDifficulty.EASY && ids.size > 1) {
            ids[rng.nextInt(ids.size)]
        } else {
            ids.maxByOrNull { id ->
                val noble = KahrobaDeckCatalog.noblesById[id]
                noble?.requiredBonuses?.values?.sum() ?: 0
            } ?: ids.first()
        }
        return KahrobaCommand.SelectNoble(nobleId = chosenId, nowLogicalMs = logicalMs)
    }

    private fun chooseNormalTurnAction(
        state: KahrobaMatchState,
        bot: KahrobaPlayerState,
        difficulty: BotDifficulty,
        logicalMs: Long,
        rng: Random
    ): KahrobaCommand? {
        // ۱) بررسی کارت‌های قابل خرید (روی میز + رزروشده)
        val affordablePurchases = collectAffordablePurchases(state, bot)
        if (affordablePurchases.isNotEmpty()) {
            val best = if (difficulty == BotDifficulty.EASY && affordablePurchases.size > 1 && rng.nextDouble() < 0.65) {
                affordablePurchases[rng.nextInt(affordablePurchases.size)]
            } else {
                affordablePurchases.maxByOrNull { scoreCardForPurchase(state, bot, it.card, difficulty, it.isReserved) }!!
            }
            val shouldBuyNow = difficulty != BotDifficulty.EASY || best.card.prestigePoints >= 2 || rng.nextDouble() < 0.72
            if (shouldBuyNow) {
                return best.command(logicalMs)
            }
        }

        // ۲) در سطح سخت: اگر حریف در آستانه خرید کارت برنده است و جای رزرو داریم، آن را مسدود کن
        if (difficulty == BotDifficulty.HARD && bot.reservedCards.size < KahrobaConstants.MAX_RESERVED_CARDS) {
            val blockTarget = findOpponentThreatCardToReserve(state, bot)
            if (blockTarget != null) {
                return KahrobaCommand.ReserveBoardCard(
                    tier = blockTarget.first,
                    slot = blockTarget.second,
                    nowLogicalMs = logicalMs
                )
            }
        }

        // ۳) انتخاب کارت هدف و محاسبه کسری گوهرها برای برداشت هوشمند
        val targetCard = selectTargetCard(state, bot, difficulty)
        val deficitByGem = computeDeficitMap(bot, targetCard)
        val availableColors = state.availableNonGoldGems()

        // ۴) اگر یک گوهر بیشترین نیاز را دارد و >= 4 در بانک است، در حالت MEDIUM/HARD احتمال برداشت ۲ هم‌رنگ
        if (availableColors.isNotEmpty()) {
            val doubleCandidate = KahrobaGem.STANDARD_GEMS
                .filter { state.bankCount(it) >= KahrobaConstants.MIN_BANK_FOR_DOUBLE_PICK }
                .filter { (deficitByGem[it] ?: 0) >= 2 }
                .maxByOrNull { deficitByGem[it] ?: 0 }

            if (doubleCandidate != null && difficulty != BotDifficulty.EASY &&
                (bot.totalTokens <= 8 || state.availableNonGoldGems().size < 3)
            ) {
                return KahrobaCommand.TakeTwoSameGem(gem = doubleCandidate, nowLogicalMs = logicalMs)
            }

            // ۵) برداشت ۳ گوهر متفاوت (یا تمام رنگ‌های موجود اگر < 3)
            // در حالت تخلیه کامل میز، اگر کارت باقی مانده ولی توکن کم است و بازیکن سقف دارد، همچنان هدفمند توکن بردار.
            val pickCount = minOf(3, availableColors.size)
            val rankedGems = if (difficulty == BotDifficulty.EASY && rng.nextDouble() < 0.75) {
                availableColors.shuffled(rng)
            } else {
                val nobleNeed = computeNobleAndCityGemWeights(state, bot)
                availableColors.sortedByDescending { gem ->
                    (deficitByGem[gem] ?: 0) * 18 +
                        (nobleNeed[gem] ?: 0) * 5 +
                        if (state.bankCount(gem) <= 2) 3 else 0
                }
            }
            // If bot already has >= 10 tokens in MARKET_EXHAUSTION and can't buy, reserve a buyable (cost <= 10) face-up board card
            if (state.variant.isMarketExhaustion &&
                bot.totalTokens >= KahrobaConstants.MAX_TOKEN_LIMIT &&
                bot.reservedCards.size < KahrobaConstants.MAX_RESERVED_CARDS
            ) {
                val bestBoardSlot = (1..3).flatMap { tier ->
                    state.boardByTier[tier].orEmpty().mapIndexedNotNull { slotIdx, card ->
                        if (card != null && card.totalCost <= KahrobaConstants.MAX_TOKEN_LIMIT) {
                            Triple(tier, slotIdx, card)
                        } else null
                    }
                }.minByOrNull { it.third.prestigePoints * 10 + it.third.totalCost }
                if (bestBoardSlot != null) {
                    return KahrobaCommand.ReserveBoardCard(
                        tier = bestBoardSlot.first,
                        slot = bestBoardSlot.second,
                        nowLogicalMs = logicalMs
                    )
                }
            }
            return KahrobaCommand.TakeDifferentGems(
                gems = rankedGems.take(pickCount).toSet(),
                nowLogicalMs = logicalMs
            )
        }

        // ۶) اگر بانک خالی بود، یک کارت روباز با هزینه کل <= 10 را رزرو کن (هرگز رزرو کور از دسته نکن!)
        if (bot.reservedCards.size < KahrobaConstants.MAX_RESERVED_CARDS) {
            val affordableCostSlot = (1..3).flatMap { tier ->
                state.boardByTier[tier].orEmpty().mapIndexedNotNull { slotIdx, card ->
                    if (card != null && card.totalCost <= KahrobaConstants.MAX_TOKEN_LIMIT) {
                        Triple(tier, slotIdx, card)
                    } else null
                }
            }.minByOrNull { it.third.prestigePoints * 10 + it.third.totalCost }
            if (affordableCostSlot != null) {
                return KahrobaCommand.ReserveBoardCard(
                    tier = affordableCostSlot.first,
                    slot = affordableCostSlot.second,
                    nowLogicalMs = logicalMs
                )
            }
            for (tier in 1..3) {
                val row = state.boardByTier[tier].orEmpty()
                val slotIdx = row.indexOfFirst { it != null }
                if (slotIdx >= 0) {
                    return KahrobaCommand.ReserveBoardCard(tier = tier, slot = slotIdx, nowLogicalMs = logicalMs)
                }
            }
        }

        return null
    }

    private data class PurchaseCandidate(
        val card: KahrobaCard,
        val tier: Int,
        val slot: Int?,
        val isReserved: Boolean
    ) {
        fun command(logicalMs: Long): KahrobaCommand =
            if (isReserved) {
                KahrobaCommand.PurchaseReservedCard(cardId = card.id, nowLogicalMs = logicalMs)
            } else {
                KahrobaCommand.PurchaseBoardCard(tier = tier, slot = slot ?: 0, nowLogicalMs = logicalMs)
            }
    }

    private fun collectAffordablePurchases(
        state: KahrobaMatchState,
        bot: KahrobaPlayerState
    ): List<PurchaseCandidate> {
        val list = mutableListOf<PurchaseCandidate>()
        for (tier in 1..3) {
            val row = state.boardByTier[tier].orEmpty()
            row.forEachIndexed { slot, card ->
                if (card != null && bot.canAfford(card)) {
                    list += PurchaseCandidate(card = card, tier = tier, slot = slot, isReserved = false)
                }
            }
        }
        bot.reservedCards.forEach { entry ->
            if (!entry.card.isRedacted && bot.canAffordReserved(entry.card)) {
                list += PurchaseCandidate(card = entry.card, tier = entry.tier, slot = null, isReserved = true)
            }
        }
        return list
    }

    private fun scoreCardForPurchase(
        state: KahrobaMatchState,
        bot: KahrobaPlayerState,
        card: KahrobaCard,
        difficulty: BotDifficulty,
        isReserved: Boolean = false
    ): Double {
        val payment = if (isReserved) {
            KahrobaRulesEngine.computeReservedPayment(bot, card)
        } else {
            KahrobaRulesEngine.computePayment(bot, card)
        }
        var score = card.prestigePoints * if (state.variant.isMarketExhaustion) 28.0 else 26.0
        val newPoints = bot.prestigePoints + card.prestigePoints

        // اولویت بالا برای خرید کارت رزروشده جهت جلوگیری از جریمه پایان بازی!
        if (isReserved) {
            score += 65.0 + card.prestigePoints * 32.0
            if (state.isFinalRound || state.remainingCenterCardsCount <= 10) {
                score += 120.0
            }
        }

        // برد فوری یا فعال کردن دور آخر (در تخلیه کامل میز، رسیدن به ۱۵ بازی را تمام نمی‌کند)
        if (!state.variant.usesCities && !state.variant.isMarketExhaustion) {
            val target = state.variant.targetPoints
            if (newPoints >= target) {
                score += 500.0
            }
        }

        // در تخلیه کامل میز: هنگام کم شدن کارت‌های میز، پاک‌سازی باقی‌مانده‌ها را تسریع کن
        if (state.variant.isMarketExhaustion) {
            if (state.remainingCenterCardsCount <= 12) {
                score += 40.0 + card.prestigePoints * 8.0
            }
            if (bot.purchasedCount < 10) {
                score += 18.0
            }
            // Prefer buying from the center board when equal value to exhaust the market cleanly
            val isOnBoard = state.boardByTier[card.tier].orEmpty().any { it?.id == card.id }
            if (isOnBoard) {
                score += 6.0
            }
        }

        // ارزش تخفیف دائمی در مراحل ابتدایی و میانی
        val enginePhaseBoost = if (bot.purchasedCount < 6) 16.0 else 9.0
        score += enginePhaseBoost

        // ارزش کمک به اشراف‌زادگان و شهرها
        val nobleWeight = computeNobleAndCityGemWeights(state, bot)[card.bonusGem] ?: 0
        score += nobleWeight * if (difficulty == BotDifficulty.HARD) 9.5 else 6.0

        // اگر این کارت فوراً یک اشراف‌زاده را آزاد می‌کند (فقط اگر بازیکن هنوز اشراف‌زاده ندارد)
        if (!state.variant.usesCities && bot.visitedNobles.isEmpty()) {
            val hypothetical = bot.copy(purchasedCards = bot.purchasedCards + card)
            if (state.availableNobles.any { hypothetical.meetsNoble(it) }) {
                score += if (state.variant.isMarketExhaustion) 110.0 else 95.0
            }
        }

        // اگر این کارت فوراً یک شهر را فتح می‌کند!
        if (state.variant.usesCities) {
            val hypothetical = bot.copy(purchasedCards = bot.purchasedCards + card)
            if (state.availableCities.any { hypothetical.meetsCity(it) }) {
                score += 450.0
            }
        }

        // کارایی هزینه (پرداخت کمتر + حفظ ژتون طلا)
        score -= payment.totalTokensPaid * 2.2
        score -= payment.goldPaid * 2.5

        // بهینه‌سازی Tier 1 در شروع بازی
        if (bot.purchasedCount < 4 && card.tier == 1) {
            score += 8.0
        }
        return score
    }

    private fun selectTargetCard(
        state: KahrobaMatchState,
        bot: KahrobaPlayerState,
        difficulty: BotDifficulty
    ): KahrobaCard? {
        val boardCandidates = mutableListOf<KahrobaCard>()
        for (tier in 1..3) {
            state.boardByTier[tier].orEmpty().filterNotNull().let { boardCandidates += it }
        }
        val reservedIds = HashSet<Int>()
        val reservedCandidates = bot.reservedCards
            .filter { !it.card.isRedacted && it.card.totalCost <= KahrobaConstants.MAX_TOKEN_LIMIT }
            .map {
                reservedIds.add(it.card.id)
                it.card
            }
        val candidates = boardCandidates + reservedCandidates
        if (candidates.isEmpty()) return null

        val nobleWeights = computeNobleAndCityGemWeights(state, bot)
        return candidates.maxByOrNull { card ->
            val isRes = card.id in reservedIds
            val payment = if (isRes) {
                KahrobaRulesEngine.computeReservedPayment(bot, card)
            } else {
                KahrobaRulesEngine.computePayment(bot, card)
            }
            val deficit = card.cost.entries.sumOf { (gem, req) ->
                val bonusDiscount = if (isRes) 0 else bot.bonusCount(gem)
                (req - bonusDiscount - bot.tokenCount(gem)).coerceAtLeast(0)
            } - bot.tokenCount(KahrobaGem.GOLD)
            val clampedDeficit = deficit.coerceAtLeast(0)
            val reachScore = 60.0 - clampedDeficit * 14.0
            val reserveAvoidPenaltyBoost = if (isRes) 22.0 + card.prestigePoints * 10.0 else 0.0
            val valueScore = card.prestigePoints * (if (difficulty == BotDifficulty.HARD) 22.0 else 16.0) +
                (nobleWeights[card.bonusGem] ?: 0) * 6.0 -
                payment.netCostAfterBonuses.values.sum() * 1.5
            reachScore + valueScore + reserveAvoidPenaltyBoost
        }
    }

    private fun computeDeficitMap(
        bot: KahrobaPlayerState,
        target: KahrobaCard?
    ): Map<KahrobaGem, Int> {
        val out = LinkedHashMap<KahrobaGem, Int>()
        if (target == null) return out
        val isRes = bot.reservedCards.any { it.card.id == target.id }
        for (gem in KahrobaGem.STANDARD_GEMS) {
            val bonusDiscount = if (isRes) 0 else bot.bonusCount(gem)
            val need = (target.costOf(gem) - bonusDiscount - bot.tokenCount(gem)).coerceAtLeast(0)
            if (need > 0) out[gem] = need
        }
        return out
    }

    private fun computeNobleAndCityGemWeights(
        state: KahrobaMatchState,
        bot: KahrobaPlayerState
    ): Map<KahrobaGem, Int> {
        val weights = LinkedHashMap<KahrobaGem, Int>()
        if (state.variant.usesCities) {
            for (city in state.availableCities) {
                for ((gem, req) in city.requiredBonuses) {
                    val missing = (req - bot.bonusCount(gem)).coerceAtLeast(0)
                    if (missing > 0) {
                        weights[gem] = (weights[gem] ?: 0) + (5 - missing.coerceAtMost(4))
                    }
                }
            }
        } else if (bot.visitedNobles.isEmpty()) {
            for (noble in state.availableNobles) {
                for ((gem, req) in noble.requiredBonuses) {
                    val missing = (req - bot.bonusCount(gem)).coerceAtLeast(0)
                    if (missing > 0) {
                        weights[gem] = (weights[gem] ?: 0) + (5 - missing.coerceAtMost(4))
                    }
                }
            }
        }
        return weights
    }

    private fun findOpponentThreatCardToReserve(
        state: KahrobaMatchState,
        bot: KahrobaPlayerState
    ): Pair<Int, Int>? {
        if (state.variant.isMarketExhaustion) {
            // In Market Exhaustion, only block very high-value (4-5pt) cards an opponent can buy immediately AND totalCost <= 10
            var bestThreat = 0
            var bestPos: Pair<Int, Int>? = null
            val row3 = state.boardByTier[3].orEmpty()
            row3.forEachIndexed { slot, card ->
                if (card != null && card.prestigePoints >= 4 && card.totalCost <= KahrobaConstants.MAX_TOKEN_LIMIT) {
                    val oppCanBuy = state.players.any { it.playerId != bot.playerId && it.canAfford(card) }
                    if (oppCanBuy && card.prestigePoints > bestThreat) {
                        bestThreat = card.prestigePoints
                        bestPos = 3 to slot
                    }
                }
            }
            return bestPos
        }
        val target = if (state.variant.usesCities) 13 else state.variant.targetPoints
        val threats = state.players.filter {
            it.playerId != bot.playerId && it.prestigePoints >= target - 5
        }
        if (threats.isEmpty()) return null

        var bestScore = 0
        var bestPos: Pair<Int, Int>? = null
        for (tier in 3 downTo 2) {
            val row = state.boardByTier[tier].orEmpty()
            row.forEachIndexed { slot, card ->
                if (card != null && card.prestigePoints >= 3 && card.totalCost <= KahrobaConstants.MAX_TOKEN_LIMIT) {
                    for (opp in threats) {
                        if (opp.canAfford(card) && (opp.prestigePoints + card.prestigePoints >= target || card.prestigePoints >= 4) && bot.reservedCards.size < 2) {
                            val threatVal = card.prestigePoints * 10 + opp.prestigePoints
                            if (threatVal > bestScore) {
                                bestScore = threatVal
                                bestPos = tier to slot
                            }
                        }
                    }
                }
            }
        }
        return bestPos
    }
}
