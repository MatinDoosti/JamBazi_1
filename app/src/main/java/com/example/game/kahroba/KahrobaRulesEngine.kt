package com.example.game.kahroba

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId
import java.nio.ByteBuffer
import kotlin.random.Random

/**
 * موتور قوانین رسمی و قطعی بازی «کهربا» (Kahroba / Splendor).
 */
object KahrobaRulesEngine {

    sealed interface TransitionResult {
        data class Ok(
            val newState: KahrobaMatchState,
            val eventSummaryFa: String
        ) : TransitionResult

        data class Rejected(
            val reasonFa: String
        ) : TransitionResult
    }

    fun seedToLong(seed: ByteArray): Long {
        if (seed.isEmpty()) return 0x4B4148524F424101L
        val buf = ByteBuffer.wrap(seed.copyOf(8))
        return buf.long xor (seed.size.toLong() * 31L)
    }

    fun emptyTokenMap(): Map<KahrobaGem, Int> = LinkedHashMap<KahrobaGem, Int>().apply {
        for (gem in KahrobaGem.ALL_GEMS) put(gem, 0)
    }

    fun initialBankFor(playerCount: Int): Map<KahrobaGem, Int> {
        val standard = KahrobaConstants.initialStandardTokenCount(playerCount)
        return LinkedHashMap<KahrobaGem, Int>().apply {
            for (gem in KahrobaGem.STANDARD_GEMS) put(gem, standard)
            put(KahrobaGem.GOLD, KahrobaConstants.GOLD_TOKEN_SUPPLY)
        }
    }

    fun createInitialState(
        config: KahrobaRulesConfig = KahrobaRulesConfig(),
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray,
        matchId: String = KahrobaConstants.GAME_ID
    ): KahrobaMatchState {
        val orderedParticipants = participants.sortedBy { it.joinOrder }
        val rng = Random(seedToLong(matchSeed))

        val tier1Shuffled = KahrobaDeckCatalog.tier1Cards.shuffled(rng).toMutableList()
        val tier2Shuffled = KahrobaDeckCatalog.tier2Cards.shuffled(rng).toMutableList()
        val tier3Shuffled = KahrobaDeckCatalog.tier3Cards.shuffled(rng).toMutableList()

        fun dealRow(deck: MutableList<KahrobaCard>): List<KahrobaCard?> {
            val row = ArrayList<KahrobaCard?>(KahrobaConstants.BOARD_SLOTS_PER_TIER)
            repeat(KahrobaConstants.BOARD_SLOTS_PER_TIER) {
                row += if (deck.isNotEmpty()) deck.removeAt(0) else null
            }
            return row
        }

        val boardByTier = mapOf(
            1 to dealRow(tier1Shuffled),
            2 to dealRow(tier2Shuffled),
            3 to dealRow(tier3Shuffled)
        )
        val decksByTier = mapOf(
            1 to tier1Shuffled.toList(),
            2 to tier2Shuffled.toList(),
            3 to tier3Shuffled.toList()
        )
        val deckCounts = mapOf(
            1 to tier1Shuffled.size,
            2 to tier2Shuffled.size,
            3 to tier3Shuffled.size
        )

        val nobleCount = (orderedParticipants.size + 1).coerceAtMost(KahrobaDeckCatalog.allNobles.size)
        val nobles = if (config.variant.usesCities) {
            emptyList()
        } else {
            KahrobaDeckCatalog.allNobles.shuffled(rng).take(nobleCount)
        }
        val cities = if (config.variant.usesCities) {
            KahrobaDeckCatalog.allCities.shuffled(rng).take(KahrobaConstants.CITIES_IN_PLAY)
        } else {
            emptyList()
        }

        val players = orderedParticipants.mapIndexed { idx, p ->
            KahrobaPlayerState(
                playerId = p.playerId,
                displayName = p.displayName.ifBlank { "بازیکن ${idx + 1}" },
                seatIndex = idx,
                tokens = emptyTokenMap(),
                purchasedCards = emptyList(),
                reservedCards = emptyList(),
                visitedNobles = emptyList(),
                claimedCity = null
            )
        }

        return KahrobaMatchState(
            matchId = matchId,
            config = config,
            participants = orderedParticipants,
            players = players,
            phase = KahrobaPhase.PLAYING,
            subPhase = KahrobaSubPhase.NORMAL_TURN,
            activeSeatIndex = 0,
            turnNumber = 1,
            sequenceNumber = 0L,
            lastEventLogicalMs = 0L,
            bankTokens = initialBankFor(orderedParticipants.size),
            boardByTier = boardByTier,
            decksByTier = decksByTier,
            deckCountsByTier = deckCounts,
            availableNobles = nobles,
            availableCities = cities,
            eligibleNobleIds = emptyList(),
            isFinalRound = false,
            finalRoundTriggeredByPlayerId = null,
            winnerPlayerId = null,
            standings = emptyList(),
            lastEvent = KahrobaLastEvent(
                sequence = 0L,
                kind = KahrobaEventKind.NONE,
                actorPlayerId = null,
                summaryFa = "مسابقه «کهربا» آغاز شد! نوبت ${players.firstOrNull()?.displayName ?: "بازیکن اول"} است."
            ),
            lastActionEventFa = "مسابقه «کهربا» آغاز شد! نوبت ${players.firstOrNull()?.displayName ?: "بازیکن اول"} است."
        )
    }

    /**
     * محاسبه دقیق هزینه خالص پس از کسر تخفیف کارت‌های دائمی و حداقل ژتون طلای لازم.
     */
    fun computePayment(
        player: KahrobaPlayerState,
        card: KahrobaCard
    ): KahrobaPaymentBreakdown {
        val bonuses = player.cardBonuses
        val netCost = LinkedHashMap<KahrobaGem, Int>()
        val directPaid = LinkedHashMap<KahrobaGem, Int>()
        var goldNeeded = 0

        for (gem in KahrobaGem.STANDARD_GEMS) {
            val rawCost = card.costOf(gem)
            if (rawCost <= 0) continue
            val afterBonus = (rawCost - (bonuses[gem] ?: 0)).coerceAtLeast(0)
            if (afterBonus > 0) {
                netCost[gem] = afterBonus
                val available = player.tokenCount(gem)
                val paid = minOf(afterBonus, available)
                if (paid > 0) directPaid[gem] = paid
                goldNeeded += (afterBonus - paid)
            }
        }

        val canAfford = goldNeeded <= player.tokenCount(KahrobaGem.GOLD)
        return KahrobaPaymentBreakdown(
            canAfford = canAfford,
            directGemPaid = directPaid,
            goldPaid = goldNeeded,
            netCostAfterBonuses = netCost
        )
    }

    fun takeDifferentGems(
        state: KahrobaMatchState,
        actorPlayerId: PlayerId,
        gems: Set<KahrobaGem>,
        logicalMs: Long
    ): TransitionResult {
        val actor = validateNormalTurnActor(state, actorPlayerId)
            ?: return TransitionResult.Rejected("الان نوبت شما برای برداشت ژتون نیست.")
        if (gems.isEmpty()) {
            return TransitionResult.Rejected("حداقل یک گوهر را انتخاب کنید.")
        }
        if (KahrobaGem.GOLD in gems) {
            return TransitionResult.Rejected("ژتون طلا/کهربا را فقط با رزرو کارت می‌توان گرفت.")
        }
        if (gems.size > 3) {
            return TransitionResult.Rejected("حداکثر ۳ گوهر متفاوت می‌توانید بردارید.")
        }
        val availableColors = state.availableNonGoldGems()
        if (availableColors.isEmpty()) {
            return TransitionResult.Rejected("هیچ ژتون گوهری در بانک باقی نمانده است.")
        }
        val requiredCount = minOf(3, availableColors.size)
        if (gems.size != requiredCount) {
            return TransitionResult.Rejected(
                if (availableColors.size >= 3) {
                    "وقتی حداقل ۳ رنگ موجود است، باید دقیقاً ۳ گوهر متفاوت انتخاب کنید."
                } else {
                    "باید تمام $requiredCount رنگ موجود در بانک را بردارید."
                }
            )
        }
        for (gem in gems) {
            if (state.bankCount(gem) < 1) {
                return TransitionResult.Rejected("ژتون «${gem.titleFa}» در بانک تمام شده است.")
            }
        }

        val newBank = LinkedHashMap(state.bankTokens)
        val newPlayerTokens = LinkedHashMap(actor.tokens)
        val delta = LinkedHashMap<KahrobaGem, Int>()
        for (gem in gems) {
            newBank[gem] = (newBank[gem] ?: 0) - 1
            newPlayerTokens[gem] = (newPlayerTokens[gem] ?: 0) + 1
            delta[gem] = 1
        }
        val updatedPlayer = actor.copy(tokens = newPlayerTokens)
        val summary = "${actor.displayName} ژتون‌های ${gems.joinToString("، ") { it.shortTitleFa }} را برداشت."
        val nextSeq = state.sequenceNumber + 1L
        val interim = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            bankTokens = newBank,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = logicalMs,
            consecutiveNoProgressTurns = state.consecutiveNoProgressTurns + 1,
            lastEvent = KahrobaLastEvent(
                sequence = nextSeq,
                kind = KahrobaEventKind.TOKENS_TAKEN,
                actorPlayerId = actorPlayerId,
                summaryFa = summary,
                gemsDelta = delta
            ),
            lastActionEventFa = summary
        )
        return TransitionResult.Ok(finalizeAfterPrimaryAction(interim, updatedPlayer, logicalMs), summary)
    }

    fun takeTwoSameGem(
        state: KahrobaMatchState,
        actorPlayerId: PlayerId,
        gem: KahrobaGem,
        logicalMs: Long
    ): TransitionResult {
        val actor = validateNormalTurnActor(state, actorPlayerId)
            ?: return TransitionResult.Rejected("الان نوبت شما برای برداشت ژتون نیست.")
        if (gem == KahrobaGem.GOLD) {
            return TransitionResult.Rejected("برداشت ۲ ژتون طلا مجاز نیست.")
        }
        if (state.bankCount(gem) < KahrobaConstants.MIN_BANK_FOR_DOUBLE_PICK) {
            return TransitionResult.Rejected(
                "برداشت ۲ ژتون هم‌رنگ فقط وقتی حداقل ۴ ژتون «${gem.titleFa}» در بانک باشد مجاز است."
            )
        }

        val newBank = LinkedHashMap(state.bankTokens)
        val newPlayerTokens = LinkedHashMap(actor.tokens)
        newBank[gem] = (newBank[gem] ?: 0) - 2
        newPlayerTokens[gem] = (newPlayerTokens[gem] ?: 0) + 2

        val updatedPlayer = actor.copy(tokens = newPlayerTokens)
        val summary = "${actor.displayName} دو ژتون «${gem.titleFa}» برداشت."
        val nextSeq = state.sequenceNumber + 1L
        val interim = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            bankTokens = newBank,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = logicalMs,
            consecutiveNoProgressTurns = state.consecutiveNoProgressTurns + 1,
            lastEvent = KahrobaLastEvent(
                sequence = nextSeq,
                kind = KahrobaEventKind.TOKENS_TAKEN,
                actorPlayerId = actorPlayerId,
                summaryFa = summary,
                gemsDelta = mapOf(gem to 2)
            ),
            lastActionEventFa = summary
        )
        return TransitionResult.Ok(finalizeAfterPrimaryAction(interim, updatedPlayer, logicalMs), summary)
    }

    fun reserveBoardCard(
        state: KahrobaMatchState,
        actorPlayerId: PlayerId,
        tier: Int,
        slot: Int,
        logicalMs: Long
    ): TransitionResult {
        val actor = validateNormalTurnActor(state, actorPlayerId)
            ?: return TransitionResult.Rejected("الان نوبت شما برای رزرو کارت نیست.")
        if (actor.reservedCards.size >= KahrobaConstants.MAX_RESERVED_CARDS) {
            return TransitionResult.Rejected("حداکثر ۳ کارت می‌توانید هم‌زمان رزرو داشته باشید.")
        }
        if (tier !in 1..3 || slot !in 0 until KahrobaConstants.BOARD_SLOTS_PER_TIER) {
            return TransitionResult.Rejected("موقعیت کارت نامعتبر است.")
        }
        val card = state.boardCard(tier, slot)
            ?: return TransitionResult.Rejected("در این خانه کارتی باقی نمانده است.")

        val (newBoard, newDecks, newCounts) = removeAndRefillBoardCard(state, tier, slot)
        val newBank = LinkedHashMap(state.bankTokens)
        val newPlayerTokens = LinkedHashMap(actor.tokens)
        val gotGold = (newBank[KahrobaGem.GOLD] ?: 0) > 0
        if (gotGold) {
            newBank[KahrobaGem.GOLD] = (newBank[KahrobaGem.GOLD] ?: 0) - 1
            newPlayerTokens[KahrobaGem.GOLD] = (newPlayerTokens[KahrobaGem.GOLD] ?: 0) + 1
        }

        val updatedPlayer = actor.copy(
            tokens = newPlayerTokens,
            reservedCards = actor.reservedCards + KahrobaReservedCard(card = card, isBlindReserved = false)
        )
        val goldNote = if (gotGold) " و ۱ طلا گرفت" else ""
        val summary = "${actor.displayName} یک کارت سطح $tier را علنی رزرو کرد$goldNote."
        val nextSeq = state.sequenceNumber + 1L
        val interim = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            bankTokens = newBank,
            boardByTier = newBoard,
            decksByTier = newDecks,
            deckCountsByTier = newCounts,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = logicalMs,
            consecutiveNoProgressTurns = 0,
            lastEvent = KahrobaLastEvent(
                sequence = nextSeq,
                kind = KahrobaEventKind.CARD_RESERVED,
                actorPlayerId = actorPlayerId,
                summaryFa = summary,
                gemsDelta = if (gotGold) mapOf(KahrobaGem.GOLD to 1) else emptyMap(),
                cardId = card.id,
                boardTier = tier,
                boardSlot = slot
            ),
            lastActionEventFa = summary
        )
        return TransitionResult.Ok(finalizeAfterPrimaryAction(interim, updatedPlayer, logicalMs), summary)
    }

    fun reserveDeckTop(
        state: KahrobaMatchState,
        actorPlayerId: PlayerId,
        tier: Int,
        logicalMs: Long
    ): TransitionResult {
        val actor = validateNormalTurnActor(state, actorPlayerId)
            ?: return TransitionResult.Rejected("الان نوبت شما برای رزرو از دسته نیست.")
        if (actor.reservedCards.size >= KahrobaConstants.MAX_RESERVED_CARDS) {
            return TransitionResult.Rejected("حداکثر ۳ کارت می‌توانید هم‌زمان رزرو داشته باشید.")
        }
        if (tier !in 1..3) {
            return TransitionResult.Rejected("سطح دسته کارت نامعتبر است.")
        }
        val deck = state.decksByTier[tier].orEmpty()
        if (deck.isEmpty()) {
            return TransitionResult.Rejected("دسته کارت سطح $tier تمام شده است.")
        }

        val drawnCard = deck.first()
        val remaining = deck.drop(1)
        val newDecks = LinkedHashMap(state.decksByTier).apply { put(tier, remaining) }
        val newCounts = LinkedHashMap(state.deckCountsByTier).apply { put(tier, remaining.size) }

        val newBank = LinkedHashMap(state.bankTokens)
        val newPlayerTokens = LinkedHashMap(actor.tokens)
        val gotGold = (newBank[KahrobaGem.GOLD] ?: 0) > 0
        if (gotGold) {
            newBank[KahrobaGem.GOLD] = (newBank[KahrobaGem.GOLD] ?: 0) - 1
            newPlayerTokens[KahrobaGem.GOLD] = (newPlayerTokens[KahrobaGem.GOLD] ?: 0) + 1
        }

        val updatedPlayer = actor.copy(
            tokens = newPlayerTokens,
            reservedCards = actor.reservedCards + KahrobaReservedCard(card = drawnCard, isBlindReserved = true)
        )
        val goldNote = if (gotGold) " و ۱ طلا گرفت" else ""
        val summary = "${actor.displayName} مخفیانه یک کارت از دسته سطح $tier رزرو کرد$goldNote."
        val nextSeq = state.sequenceNumber + 1L
        val interim = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            bankTokens = newBank,
            decksByTier = newDecks,
            deckCountsByTier = newCounts,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = logicalMs,
            consecutiveNoProgressTurns = 0,
            lastEvent = KahrobaLastEvent(
                sequence = nextSeq,
                kind = KahrobaEventKind.CARD_RESERVED,
                actorPlayerId = actorPlayerId,
                summaryFa = summary,
                gemsDelta = if (gotGold) mapOf(KahrobaGem.GOLD to 1) else emptyMap(),
                boardTier = tier
            ),
            lastActionEventFa = summary
        )
        return TransitionResult.Ok(finalizeAfterPrimaryAction(interim, updatedPlayer, logicalMs), summary)
    }

    fun purchaseBoardCard(
        state: KahrobaMatchState,
        actorPlayerId: PlayerId,
        tier: Int,
        slot: Int,
        logicalMs: Long
    ): TransitionResult {
        val actor = validateNormalTurnActor(state, actorPlayerId)
            ?: return TransitionResult.Rejected("الان نوبت شما برای خرید کارت نیست.")
        if (tier !in 1..3 || slot !in 0 until KahrobaConstants.BOARD_SLOTS_PER_TIER) {
            return TransitionResult.Rejected("موقعیت کارت نامعتبر است.")
        }
        val card = state.boardCard(tier, slot)
            ?: return TransitionResult.Rejected("در این خانه کارتی وجود ندارد.")

        val payment = computePayment(actor, card)
        if (!payment.canAfford) {
            return TransitionResult.Rejected("ژتون و تخفیف کافی برای خرید این کارت ندارید.")
        }

        val (newBoard, newDecks, newCounts) = removeAndRefillBoardCard(state, tier, slot)
        val (updatedPlayer, newBank, spentDelta) = applyCardPurchase(actor, state.bankTokens, card, payment)
        val ptsText = if (card.prestigePoints > 0) " (+${card.prestigePoints} امتیاز)" else ""
        val summary = "${actor.displayName} کارت ${card.bonusGem.titleFa} سطح $tier را خرید$ptsText."
        val nextSeq = state.sequenceNumber + 1L
        val interim = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            bankTokens = newBank,
            boardByTier = newBoard,
            decksByTier = newDecks,
            deckCountsByTier = newCounts,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = logicalMs,
            consecutiveNoProgressTurns = 0,
            lastEvent = KahrobaLastEvent(
                sequence = nextSeq,
                kind = KahrobaEventKind.CARD_PURCHASED,
                actorPlayerId = actorPlayerId,
                summaryFa = summary,
                gemsDelta = spentDelta,
                cardId = card.id,
                boardTier = tier,
                boardSlot = slot,
                pointsGained = card.prestigePoints
            ),
            lastActionEventFa = summary
        )
        return TransitionResult.Ok(finalizeAfterPrimaryAction(interim, updatedPlayer, logicalMs), summary)
    }

    fun purchaseReservedCard(
        state: KahrobaMatchState,
        actorPlayerId: PlayerId,
        cardId: Int,
        logicalMs: Long
    ): TransitionResult {
        val actor = validateNormalTurnActor(state, actorPlayerId)
            ?: return TransitionResult.Rejected("الان نوبت شما برای خرید کارت رزروشده نیست.")
        val entryIndex = actor.reservedCards.indexOfFirst { it.card.id == cardId }
        if (entryIndex < 0) {
            return TransitionResult.Rejected("این کارت در لیست رزروهای شما نیست.")
        }
        val card = actor.reservedCards[entryIndex].card
        val payment = computePayment(actor, card)
        if (!payment.canAfford) {
            return TransitionResult.Rejected("ژتون و تخفیف کافی برای خرید این کارت رزروشده ندارید.")
        }

        val remainingReserved = actor.reservedCards.toMutableList().apply { removeAt(entryIndex) }
        val (purchasedPlayer, newBank, spentDelta) = applyCardPurchase(
            actor.copy(reservedCards = remainingReserved),
            state.bankTokens,
            card,
            payment
        )
        val ptsText = if (card.prestigePoints > 0) " (+${card.prestigePoints} امتیاز)" else ""
        val summary = "${actor.displayName} کارت رزروشده ${card.bonusGem.titleFa} را خرید$ptsText."
        val nextSeq = state.sequenceNumber + 1L
        val interim = state.copy(
            players = replacePlayer(state.players, purchasedPlayer),
            bankTokens = newBank,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = logicalMs,
            consecutiveNoProgressTurns = 0,
            lastEvent = KahrobaLastEvent(
                sequence = nextSeq,
                kind = KahrobaEventKind.CARD_PURCHASED,
                actorPlayerId = actorPlayerId,
                summaryFa = summary,
                gemsDelta = spentDelta,
                cardId = card.id,
                boardTier = card.tier,
                pointsGained = card.prestigePoints
            ),
            lastActionEventFa = summary
        )
        return TransitionResult.Ok(finalizeAfterPrimaryAction(interim, purchasedPlayer, logicalMs), summary)
    }

    fun discardTokens(
        state: KahrobaMatchState,
        actorPlayerId: PlayerId,
        tokensToReturn: Map<KahrobaGem, Int>,
        logicalMs: Long
    ): TransitionResult {
        if (state.phase != KahrobaPhase.PLAYING || state.subPhase != KahrobaSubPhase.DISCARD_TOKENS) {
            return TransitionResult.Rejected("در حال حاضر نیازی به بازگشت ژتون نیست.")
        }
        val actor = state.activePlayer
        if (actor == null || actor.playerId != actorPlayerId) {
            return TransitionResult.Rejected("الان نوبت شما برای بازگشت ژتون اضافی نیست.")
        }
        val excess = state.excessTokensToDiscard(actor)
        val cleaned = tokensToReturn.filterValues { it > 0 }
        if (tokensToReturn.values.any { it < 0 }) {
            return TransitionResult.Rejected("تعداد ژتون بازگشتی نامعتبر است.")
        }
        val totalReturning = cleaned.values.sum()
        if (totalReturning != excess) {
            return TransitionResult.Rejected("باید دقیقاً $excess ژتون اضافی برگردانید تا سقف ۱۰ رعایت شود.")
        }
        for ((gem, count) in cleaned) {
            if (actor.tokenCount(gem) < count) {
                return TransitionResult.Rejected("ژتون «${gem.titleFa}» کافی برای بازگشت ندارید.")
            }
        }

        val newBank = LinkedHashMap(state.bankTokens)
        val newPlayerTokens = LinkedHashMap(actor.tokens)
        val delta = LinkedHashMap<KahrobaGem, Int>()
        for ((gem, count) in cleaned) {
            newPlayerTokens[gem] = (newPlayerTokens[gem] ?: 0) - count
            newBank[gem] = (newBank[gem] ?: 0) + count
            delta[gem] = -count
        }
        val updatedPlayer = actor.copy(tokens = newPlayerTokens)
        val summary = "${actor.displayName} $totalReturning ژتون اضافی را به بانک برگرداند."
        val nextSeq = state.sequenceNumber + 1L
        val interim = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            bankTokens = newBank,
            subPhase = KahrobaSubPhase.NORMAL_TURN,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = logicalMs,
            lastEvent = KahrobaLastEvent(
                sequence = nextSeq,
                kind = KahrobaEventKind.TOKENS_DISCARDED,
                actorPlayerId = actorPlayerId,
                summaryFa = summary,
                gemsDelta = delta
            ),
            lastActionEventFa = summary
        )
        return TransitionResult.Ok(proceedToNobleAndEndTurn(interim, updatedPlayer, logicalMs), summary)
    }

    fun selectNoble(
        state: KahrobaMatchState,
        actorPlayerId: PlayerId,
        nobleId: Int,
        logicalMs: Long
    ): TransitionResult {
        if (state.phase != KahrobaPhase.PLAYING || state.subPhase != KahrobaSubPhase.CHOOSE_NOBLE) {
            return TransitionResult.Rejected("در حال حاضر انتخاب اشراف‌زاده فعال نیست.")
        }
        val actor = state.activePlayer
        if (actor == null || actor.playerId != actorPlayerId) {
            return TransitionResult.Rejected("الان نوبت شما برای انتخاب اشراف‌زاده نیست.")
        }
        if (nobleId !in state.eligibleNobleIds) {
            return TransitionResult.Rejected("این اشراف‌زاده در بین گزینه‌های واجد شرایط شما نیست.")
        }
        val noble = state.availableNobles.firstOrNull { it.id == nobleId }
            ?: return TransitionResult.Rejected("کاشی اشراف‌زاده مورد نظر یافت نشد.")

        val updatedPlayer = actor.copy(visitedNobles = actor.visitedNobles + noble)
        val remainingNobles = state.availableNobles.filterNot { it.id == nobleId }
        val summary = "${noble.titleFa} به دیدار ${actor.displayName} آمد! (+۳ امتیاز)"
        val nextSeq = state.sequenceNumber + 1L
        val interim = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            availableNobles = remainingNobles,
            eligibleNobleIds = emptyList(),
            subPhase = KahrobaSubPhase.NORMAL_TURN,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = logicalMs,
            lastEvent = KahrobaLastEvent(
                sequence = nextSeq,
                kind = KahrobaEventKind.NOBLE_VISITED,
                actorPlayerId = actorPlayerId,
                summaryFa = summary,
                nobleId = noble.id,
                pointsGained = noble.prestigePoints
            ),
            lastActionEventFa = summary
        )
        return TransitionResult.Ok(advanceOrFinishAfterChecks(interim, updatedPlayer, logicalMs), summary)
    }

    fun selectVariant(
        state: KahrobaMatchState,
        variant: KahrobaVariant,
        matchSeed: ByteArray,
        logicalMs: Long
    ): TransitionResult {
        if (state.sequenceNumber > 0L) {
            return TransitionResult.Rejected("تغییر گونه فقط پیش از شروع اولین حرکت مجاز است.")
        }
        val rebuilt = createInitialState(
            config = state.config.copy(variant = variant),
            participants = state.participants,
            matchSeed = matchSeed,
            matchId = state.matchId
        ).copy(
            lastEventLogicalMs = logicalMs,
            lastActionEventFa = "گونه بازی روی «${variant.titleFa}» تنظیم شد."
        )
        return TransitionResult.Ok(rebuilt, rebuilt.lastActionEventFa)
    }

    fun hasAnyLegalAction(state: KahrobaMatchState, playerId: PlayerId): Boolean {
        val player = state.playerState(playerId) ?: return false
        if (state.phase != KahrobaPhase.PLAYING || state.activePlayerId != playerId) return false
        return when (state.subPhase) {
            KahrobaSubPhase.DISCARD_TOKENS -> state.excessTokensToDiscard(player) > 0
            KahrobaSubPhase.CHOOSE_NOBLE -> state.eligibleNobleIds.isNotEmpty()
            KahrobaSubPhase.NORMAL_TURN -> {
                if (state.availableNonGoldGems().isNotEmpty()) return true
                if (KahrobaGem.STANDARD_GEMS.any { state.bankCount(it) >= KahrobaConstants.MIN_BANK_FOR_DOUBLE_PICK }) return true
                if (player.reservedCards.size < KahrobaConstants.MAX_RESERVED_CARDS) {
                    val hasBoardCard = (1..3).any { t -> state.boardByTier[t]?.any { it != null } == true }
                    val hasDeckCard = (1..3).any { t -> state.deckCount(t) > 0 }
                    if (hasBoardCard || hasDeckCard) return true
                }
                val canBuyBoard = (1..3).any { t ->
                    state.boardByTier[t].orEmpty().any { c -> c != null && player.canAfford(c) }
                }
                val canBuyReserve = player.reservedCards.any { !it.card.isRedacted && player.canAfford(it.card) }
                canBuyBoard || canBuyReserve
            }
        }
    }

    fun buildStandings(
        players: List<KahrobaPlayerState>,
        usesCities: Boolean
    ): List<PlayerMatchStanding> {
        val sorted = players.sortedWith(
            compareByDescending<KahrobaPlayerState> { if (usesCities && it.claimedCity != null) 1 else 0 }
                .thenByDescending { it.prestigePoints }
                .thenBy { it.purchasedCount }
                .thenByDescending { it.visitedNobles.size }
                .thenBy { it.totalTokens }
                .thenBy { it.seatIndex }
        )
        val result = ArrayList<PlayerMatchStanding>(sorted.size)
        var currentRank = 1
        sorted.forEachIndexed { idx, player ->
            if (idx > 0) {
                val prev = sorted[idx - 1]
                val sameCityTier = !usesCities || ((prev.claimedCity != null) == (player.claimedCity != null))
                val sameScore = prev.prestigePoints == player.prestigePoints
                val sameCards = prev.purchasedCount == player.purchasedCount
                val sameNobles = prev.visitedNobles.size == player.visitedNobles.size
                val sameTokens = prev.totalTokens == player.totalTokens
                if (!(sameCityTier && sameScore && sameCards && sameNobles && sameTokens)) {
                    currentRank = idx + 1
                }
            }
            result += PlayerMatchStanding(
                playerId = player.playerId,
                totalScore = player.prestigePoints,
                rank = currentRank
            )
        }
        return result
    }

    private fun validateNormalTurnActor(
        state: KahrobaMatchState,
        actorPlayerId: PlayerId
    ): KahrobaPlayerState? {
        if (state.phase != KahrobaPhase.PLAYING || state.subPhase != KahrobaSubPhase.NORMAL_TURN) {
            return null
        }
        val active = state.activePlayer ?: return null
        return if (active.playerId == actorPlayerId) active else null
    }

    private fun finalizeAfterPrimaryAction(
        state: KahrobaMatchState,
        actor: KahrobaPlayerState,
        logicalMs: Long
    ): KahrobaMatchState {
        // ۱) بررسی سقف ۱۰ ژتون
        if (actor.totalTokens > KahrobaConstants.MAX_TOKEN_LIMIT) {
            val excess = actor.totalTokens - KahrobaConstants.MAX_TOKEN_LIMIT
            return state.copy(
                subPhase = KahrobaSubPhase.DISCARD_TOKENS,
                lastActionEventFa = "${actor.displayName} باید $excess ژتون اضافی به بانک برگرداند (سقف ۱۰)."
            )
        }
        // ۲) بررسی اشراف‌زادگان / شهرها و پایان نوبت
        return proceedToNobleAndEndTurn(state, actor, logicalMs)
    }

    private fun proceedToNobleAndEndTurn(
        state: KahrobaMatchState,
        actor: KahrobaPlayerState,
        logicalMs: Long
    ): KahrobaMatchState {
        var curState = state
        var curActor = actor

        // گونه شهرهای کهربا: فتح شهر
        if (curState.variant.usesCities && curActor.claimedCity == null) {
            val eligibleCities = curState.availableCities.filter { curActor.meetsCity(it) }
            if (eligibleCities.isNotEmpty()) {
                val claimed = eligibleCities.maxWith(
                    compareBy<KahrobaCity> { it.requiredPrestige }
                        .thenBy { it.requiredBonuses.values.sum() }
                        .thenBy { -it.id }
                )
                curActor = curActor.copy(claimedCity = claimed)
                val nextSeq = curState.sequenceNumber + 1L
                val cityMsg = "${curActor.displayName} شهر باستانی «${claimed.titleFa}» را فتح کرد! دور آخر آغاز شد."
                curState = curState.copy(
                    players = replacePlayer(curState.players, curActor),
                    availableCities = curState.availableCities.filterNot { it.id == claimed.id },
                    isFinalRound = true,
                    finalRoundTriggeredByPlayerId = curState.finalRoundTriggeredByPlayerId ?: curActor.playerId,
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = logicalMs,
                    lastEvent = KahrobaLastEvent(
                        sequence = nextSeq,
                        kind = KahrobaEventKind.CITY_CLAIMED,
                        actorPlayerId = curActor.playerId,
                        summaryFa = cityMsg,
                        cityId = claimed.id
                    ),
                    lastActionEventFa = cityMsg
                )
            }
        }

        // گونه‌های کلاسیک، سریع و حرفه‌ای: دیدار اشراف‌زاده (حداکثر ۱ در هر نوبت)
        if (!curState.variant.usesCities) {
            val eligibleNobles = curState.availableNobles.filter { curActor.meetsNoble(it) }
            if (eligibleNobles.size == 1) {
                val noble = eligibleNobles.first()
                curActor = curActor.copy(visitedNobles = curActor.visitedNobles + noble)
                val nextSeq = curState.sequenceNumber + 1L
                val nobleMsg = "${noble.titleFa} به دیدار ${curActor.displayName} آمد! (+۳ امتیاز)"
                curState = curState.copy(
                    players = replacePlayer(curState.players, curActor),
                    availableNobles = curState.availableNobles.filterNot { it.id == noble.id },
                    eligibleNobleIds = emptyList(),
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = logicalMs,
                    lastEvent = KahrobaLastEvent(
                        sequence = nextSeq,
                        kind = KahrobaEventKind.NOBLE_VISITED,
                        actorPlayerId = curActor.playerId,
                        summaryFa = nobleMsg,
                        nobleId = noble.id,
                        pointsGained = noble.prestigePoints
                    ),
                    lastActionEventFa = nobleMsg
                )
            } else if (eligibleNobles.size >= 2) {
                return curState.copy(
                    subPhase = KahrobaSubPhase.CHOOSE_NOBLE,
                    eligibleNobleIds = eligibleNobles.map { it.id },
                    lastActionEventFa = "${curActor.displayName} می‌تواند یکی از ${eligibleNobles.size} اشراف‌زاده را انتخاب کند!"
                )
            }
        }

        return advanceOrFinishAfterChecks(curState, curActor, logicalMs)
    }

    private fun advanceOrFinishAfterChecks(
        state: KahrobaMatchState,
        actor: KahrobaPlayerState,
        logicalMs: Long
    ): KahrobaMatchState {
        var finalRound = state.isFinalRound
        var triggeredBy = state.finalRoundTriggeredByPlayerId
        var extraNote = ""

        if (!finalRound) {
            if (state.variant.isMarketExhaustion) {
                if (state.isCenterMarketExhausted) {
                    finalRound = true
                    triggeredBy = actor.playerId
                    extraNote = " • کل کارت‌های میز تمام شد! دور آخر."
                }
            } else if (!state.variant.usesCities && actor.prestigePoints >= state.variant.targetPoints) {
                finalRound = true
                triggeredBy = actor.playerId
                extraNote = " • دور آخر! فرصت جبران برای بقیه."
            }
        }

        val isDeadlockedByNoProgress = state.variant.isMarketExhaustion &&
            state.consecutiveNoProgressTurns >= state.players.size * 6 &&
            state.remainingCenterCardsCount <= 6

        val isLastSeat = state.activeSeatIndex == state.players.lastIndex
        if ((finalRound && isLastSeat) || isDeadlockedByNoProgress) {
            return finishMatchState(state, triggeredBy, logicalMs, isDeadlockedByNoProgress)
        }

        var nextSeat = (state.activeSeatIndex + 1) % state.players.size
        var nextTurn = if (nextSeat == 0) state.turnNumber + 1 else state.turnNumber
        var candidate = state.copy(
            activeSeatIndex = nextSeat,
            turnNumber = nextTurn,
            subPhase = KahrobaSubPhase.NORMAL_TURN,
            eligibleNobleIds = emptyList(),
            isFinalRound = finalRound,
            finalRoundTriggeredByPlayerId = triggeredBy,
            lastEventLogicalMs = logicalMs,
            lastActionEventFa = state.lastActionEventFa + extraNote
        )

        // Deadlock safety guard: skip seats with zero legal moves; end cleanly if nobody can act
        var skipped = 0
        while (skipped < state.players.size && !hasAnyLegalAction(candidate, candidate.players[nextSeat].playerId)) {
            skipped++
            if (finalRound && nextSeat == state.players.lastIndex) {
                return finishMatchState(candidate, triggeredBy, logicalMs, false)
            }
            nextSeat = (nextSeat + 1) % state.players.size
            if (nextSeat == 0) nextTurn += 1
            candidate = candidate.copy(activeSeatIndex = nextSeat, turnNumber = nextTurn)
        }
        if (skipped >= state.players.size) {
            return finishMatchState(candidate, triggeredBy, logicalMs, true)
        }
        return candidate
    }

    private fun finishMatchState(
        state: KahrobaMatchState,
        triggeredBy: PlayerId?,
        logicalMs: Long,
        endedByDeadlockGuard: Boolean
    ): KahrobaMatchState {
        val standings = buildStandings(state.players, state.variant.usesCities)
        val winnerId = standings.firstOrNull()?.playerId
        val winnerName = winnerId?.let { id -> state.playerState(id)?.displayName } ?: "برنده"
        val score = standings.firstOrNull()?.totalScore ?: 0
        val reasonNote = if (endedByDeadlockGuard) " (توقف ایمن کارت‌های غیرقابل‌خرید)" else ""
        return state.copy(
            phase = KahrobaPhase.MATCH_FINISHED,
            subPhase = KahrobaSubPhase.NORMAL_TURN,
            isFinalRound = true,
            finalRoundTriggeredByPlayerId = triggeredBy,
            eligibleNobleIds = emptyList(),
            winnerPlayerId = winnerId,
            standings = standings,
            lastEventLogicalMs = logicalMs,
            lastActionEventFa = "پایان بازی$reasonNote! $winnerName با $score امتیاز پیروز شد."
        )
    }

    private fun removeAndRefillBoardCard(
        state: KahrobaMatchState,
        tier: Int,
        slot: Int
    ): Triple<Map<Int, List<KahrobaCard?>>, Map<Int, List<KahrobaCard>>, Map<Int, Int>> {
        val currentRow = state.boardByTier[tier].orEmpty().toMutableList()
        val currentDeck = state.decksByTier[tier].orEmpty()
        val replacement = currentDeck.firstOrNull()
        val remainingDeck = if (replacement != null) currentDeck.drop(1) else currentDeck

        currentRow[slot] = replacement
        val newBoard = LinkedHashMap(state.boardByTier).apply { put(tier, currentRow) }
        val newDecks = LinkedHashMap(state.decksByTier).apply { put(tier, remainingDeck) }
        val newCounts = LinkedHashMap(state.deckCountsByTier).apply { put(tier, remainingDeck.size) }
        return Triple(newBoard, newDecks, newCounts)
    }

    private fun applyCardPurchase(
        actor: KahrobaPlayerState,
        bankTokens: Map<KahrobaGem, Int>,
        card: KahrobaCard,
        payment: KahrobaPaymentBreakdown
    ): Triple<KahrobaPlayerState, Map<KahrobaGem, Int>, Map<KahrobaGem, Int>> {
        val newPlayerTokens = LinkedHashMap(actor.tokens)
        val newBank = LinkedHashMap(bankTokens)
        val delta = LinkedHashMap<KahrobaGem, Int>()

        for ((gem, count) in payment.directGemPaid) {
            if (count <= 0) continue
            newPlayerTokens[gem] = (newPlayerTokens[gem] ?: 0) - count
            newBank[gem] = (newBank[gem] ?: 0) + count
            delta[gem] = -count
        }
        if (payment.goldPaid > 0) {
            newPlayerTokens[KahrobaGem.GOLD] = (newPlayerTokens[KahrobaGem.GOLD] ?: 0) - payment.goldPaid
            newBank[KahrobaGem.GOLD] = (newBank[KahrobaGem.GOLD] ?: 0) + payment.goldPaid
            delta[KahrobaGem.GOLD] = -payment.goldPaid
        }

        val updated = actor.copy(
            tokens = newPlayerTokens,
            purchasedCards = actor.purchasedCards + card
        )
        return Triple(updated, newBank, delta)
    }

    private fun replacePlayer(
        players: List<KahrobaPlayerState>,
        updated: KahrobaPlayerState
    ): List<KahrobaPlayerState> = players.map { if (it.playerId == updated.playerId) updated else it }
}
