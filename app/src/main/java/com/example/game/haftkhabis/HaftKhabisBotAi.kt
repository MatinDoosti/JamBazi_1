package com.example.game.haftkhabis

import com.example.domain.model.BotDifficulty
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.governance.PlayerId

/**
 * موتور تصمیم‌گیری هوشمند و آفلاین برای ربات‌های بازی «هفت خبیث».
 *
 * اولویت‌های استراتژیک:
 * ۱. پاسخ به جریمه انباشتی با ۷ خبیث در صورت مجاز بودن، وگرنه پذیرش جریمه.
 * ۲. اولویت بازی با کارت‌های عادی هم‌خال/هم‌رتبه و ذخیره کارت سرباز (تغییر خال) برای لحظات ضروری.
 * ۳. انتخاب خال پرتکرارترِ دست ربات هنگام تغییر خال با سرباز یا انتخاب خال آغازین.
 * ۴. هدف‌گیری هوشمند حریف با کمترین کارت هنگام بازی کارت ۲ جریمه و اعلام خودکار «تک کارت!».
 * ۵. تضمین کامل عدم تولید حرکت غیرقانونی مطابق [HaftKhabisMatchState.isCardPlayable].
 */
object HaftKhabisBotAi {

    sealed interface BotDecision {
        data class ChooseOpeningSuit(val suit: PlayingSuit) : BotDecision
        data class PlayCard(
            val entry: HaftKhabisLocalCardEntry,
            val chosenWildSuit: PlayingSuit? = null,
            val penaltyTargetPlayerId: PlayerId? = null
        ) : BotDecision
        data object DrawFromPile : BotDecision
        data object PassAfterDraw : BotDecision
        data object AcceptPendingPenalty : BotDecision
        data class CatchSingleCard(val targetPlayerId: PlayerId) : BotDecision
    }

    fun chooseOpeningSuit(
        handEntries: List<HaftKhabisLocalCardEntry>,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): PlayingSuit {
        val nonJack = handEntries.filter { it.card.rank != PlayingRank.JACK }
        val pool = nonJack.ifEmpty { handEntries }
        if (difficulty == BotDifficulty.HARD) {
            return chooseBestWildSuitForHard(pool)
        }
        val counts = pool.groupingBy { it.card.suit }.eachCount()
        if (difficulty == BotDifficulty.EASY && counts.size >= 2) {
            val seed = handEntries.fold(41) { acc, e -> acc * 31 + e.card.toCode().hashCode() }
            if (deterministicBucket(seed) < 45) {
                val ordered = counts.entries.sortedBy { it.value }
                return ordered[deterministicHash(seed + 9) % (ordered.size - 1)].key
            }
        }
        return counts
            .maxWithOrNull(compareBy<Map.Entry<PlayingSuit, Int>> { it.value }.thenBy { it.key.ordinal })
            ?.key ?: PlayingSuit.HEARTS
    }

    private fun chooseBestWildSuitForHard(pool: List<HaftKhabisLocalCardEntry>): PlayingSuit {
        if (pool.isEmpty()) return PlayingSuit.HEARTS
        val bySuit = pool.groupBy { it.card.suit }
        return PlayingSuit.entries.maxWithOrNull(
            compareBy<PlayingSuit> { suit ->
                val cards = bySuit[suit].orEmpty()
                if (cards.isEmpty()) {
                    0
                } else {
                    val countScore = cards.size * 100
                    val trappedPenaltyScore = cards.sumOf {
                        HaftKhabisMatchState.cardPenaltyPoints(it.card) * 4
                    }
                    val actionFollowUpScore = cards.count {
                        it.card.rank == PlayingRank.EIGHT ||
                            it.card.rank == PlayingRank.SEVEN ||
                            it.card.rank == PlayingRank.ACE ||
                            it.card.rank == PlayingRank.TEN ||
                            it.card.rank == PlayingRank.TWO
                    } * 22
                    countScore + trappedPenaltyScore + actionFollowUpScore
                }
            }.thenBy { it.ordinal }
        ) ?: PlayingSuit.HEARTS
    }

    fun chooseNextMove(
        state: HaftKhabisMatchState,
        botId: PlayerId,
        handEntries: List<HaftKhabisLocalCardEntry>,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): BotDecision? {
        if (state.pendingDrawRequest != null || state.dealerUnavailable) return null

        // اگر حریفی با ۱ کارت بدون اعلام تک‌کارت آسیب‌پذیر باشد، مچ‌گیری می‌کنیم
        if (state.phase == HaftKhabisPhase.PLAYING && state.config.enforceSingleCardCallout) {
            val vulnerable = state.singleCardVulnerablePlayerId
            if (vulnerable != null &&
                vulnerable != botId &&
                (state.handCountsByPlayer[vulnerable] ?: 0) == 1 &&
                vulnerable !in state.singleCardCalledPlayers
            ) {
                return BotDecision.CatchSingleCard(vulnerable)
            }
        }

        if (state.currentTurnPlayerId != botId) return null

        return when (state.phase) {
            HaftKhabisPhase.OPENING_SUIT_PICK -> {
                BotDecision.ChooseOpeningSuit(chooseOpeningSuit(handEntries, difficulty))
            }
            HaftKhabisPhase.PLAYING -> choosePlayingMove(state, botId, handEntries, difficulty)
            HaftKhabisPhase.DEALING_PENDING,
            HaftKhabisPhase.ROUND_REVEAL_PENDING,
            HaftKhabisPhase.ROUND_RESULTS,
            HaftKhabisPhase.MATCH_FINISHED -> null
        }
    }

    private fun choosePlayingMove(
        state: HaftKhabisMatchState,
        botId: PlayerId,
        handEntries: List<HaftKhabisLocalCardEntry>,
        difficulty: BotDifficulty
    ): BotDecision {
        // ۱. تصمیم اجباری برای کارت تازه کشیده‌شده از دسته
        val drawn = state.drawnPlayableChoice
        if (drawn != null && drawn.playerId == botId) {
            val drawnEntry = handEntries.firstOrNull { it.slotRef == drawn.drawnSlotRef }
            if (drawnEntry != null && state.isCardPlayable(drawnEntry.card)) {
                return buildPlayDecision(state, botId, drawnEntry, handEntries, difficulty)
            }
            return BotDecision.PassAfterDraw
        }

        // ۲. پاسخ به جریمه انباشتی فعال (+۲ کارت خبیث ۷)
        if (state.pendingDrawCount > 0) {
            val stackSeven = handEntries
                .filter { state.isCardPlayable(it.card) }
                .maxByOrNull { scoreSuitSupport(it, handEntries) }
            return if (stackSeven != null) {
                buildPlayDecision(state, botId, stackSeven, handEntries, difficulty)
            } else {
                BotDecision.AcceptPendingPenalty
            }
        }

        // ۳. بازی عادی با ارزیابی تاکتیکی کارت‌های مجاز
        val legalPlays = handEntries.filter { state.isCardPlayable(it.card) }
        if (legalPlays.isEmpty()) {
            return BotDecision.DrawFromPile
        }

        val bestEntry = if (handEntries.size == 1 || legalPlays.size == 1) {
            legalPlays.first()
        } else {
            val minOpponentCount = state.activePlayerIds
                .filter { it != botId }
                .minOfOrNull { state.handCountsByPlayer[it] ?: 7 } ?: 7
            val nextOpponentCount = nextSeatCount(state, botId)

            val scored = legalPlays.map { entry ->
                entry to scorePlayableCard(
                    entry = entry,
                    handEntries = handEntries,
                    config = state.config,
                    seatCount = state.seatOrder.size,
                    minOpponentCount = minOpponentCount,
                    nextOpponentCount = nextOpponentCount,
                    difficulty = difficulty
                )
            }

            if (difficulty == BotDifficulty.EASY) {
                val seed = state.roundIndex * 73856093 xor
                    (state.turnCounter * 19349663) xor
                    (botId.value.hashCode() * 83492791) xor
                    (scored.size * 297121507)
                if (deterministicBucket(seed) < 45) {
                    val ordered = scored.sortedBy { it.second }
                    ordered[deterministicHash(seed + 11) % (ordered.size - 1)].first
                } else {
                    scored.maxByOrNull { it.second }?.first ?: legalPlays.first()
                }
            } else {
                scored.maxByOrNull { it.second }?.first ?: legalPlays.first()
            }
        }

        return buildPlayDecision(state, botId, bestEntry, handEntries, difficulty)
    }

    private fun buildPlayDecision(
        state: HaftKhabisMatchState,
        botId: PlayerId,
        chosenEntry: HaftKhabisLocalCardEntry,
        handEntries: List<HaftKhabisLocalCardEntry>,
        difficulty: BotDifficulty
    ): BotDecision.PlayCard {
        val isWinningLastCard = handEntries.size <= 1
        val wildSuit = if (!isWinningLastCard && chosenEntry.card.rank == PlayingRank.JACK) {
            val remaining = handEntries.filter { it.slotRef != chosenEntry.slotRef }
            chooseOpeningSuit(remaining, difficulty)
        } else {
            null
        }
        val twoTarget = if (!isWinningLastCard &&
            chosenEntry.card.rank == PlayingRank.TWO &&
            state.config.enableTwoTargetPenalty
        ) {
            state.activePlayerIds
                .filter { it != botId }
                .minWithOrNull(
                    compareBy<PlayerId> { state.handCountsByPlayer[it] ?: Int.MAX_VALUE }
                        .thenBy { it.value }
                )
        } else {
            null
        }
        return BotDecision.PlayCard(
            entry = chosenEntry,
            chosenWildSuit = wildSuit,
            penaltyTargetPlayerId = twoTarget
        )
    }

    private fun scorePlayableCard(
        entry: HaftKhabisLocalCardEntry,
        handEntries: List<HaftKhabisLocalCardEntry>,
        config: HaftKhabisConfig,
        seatCount: Int,
        minOpponentCount: Int,
        nextOpponentCount: Int,
        difficulty: BotDifficulty
    ): Int {
        val isHard = difficulty == BotDifficulty.HARD
        val card = entry.card
        var score = 0
        val remaining = handEntries.filter { it.slotRef != entry.slotRef }
        val isTwoPlayer = seatCount == 2
        val threatNext = nextOpponentCount <= 2
        val threatAny = minOpponentCount <= 2

        val grantsExtraTurn = (card.rank == PlayingRank.EIGHT && config.enableEightExtraTurn) ||
            (isTwoPlayer && (card.rank == PlayingRank.ACE || card.rank == PlayingRank.TEN))
        val hasSameSuitFollowUp = remaining.any { it.card.suit == card.suit && it.card.rank != PlayingRank.JACK }

        // در حالت حرفه‌ای: اگر یک کارت «نوبت اضافه» بلافاصله برد قطعی را تضمین می‌کند (به‌ویژه پایان با سرباز ۲×)، اولویت مطلق دارد
        if (isHard && grantsExtraTurn && remaining.size == 1) {
            val last = remaining.first().card
            val guaranteedFinish = last.suit == card.suit || last.rank == card.rank || last.rank == PlayingRank.JACK
            if (guaranteedFinish) {
                return if (last.rank == PlayingRank.JACK) 1_000 else 900
            }
        }

        // سرباز (تغییر خال / ۲× پایان دست) برای نجات یا ضربه پایانی حفظ می‌شود؛
        // مگر وقتی حریف تک‌کارت است تا جریمه سنگین ۲۰ امتیازی نخوریم.
        if (card.rank == PlayingRank.JACK) {
            score += when {
                isHard && minOpponentCount == 1 -> 18
                isHard && handEntries.size == 2 -> -95
                isHard && handEntries.size <= 3 -> -28
                isHard -> -62
                else -> -60
            }
        } else {
            score += if (isHard) 45 else 40
        }

        // خال‌هایی که در بقیه دست بیشتر تکرار شده‌اند را تقویت کن تا کنترل دست حفظ شود
        score += scoreSuitSupport(entry, remaining) * if (isHard) 22 else 14

        // رها شدن سریع‌تر از کارت‌های پرجریمه (به‌خصوص نزدیک پایان دست حریف)
        val penaltyWeight = when {
            config.mode == HaftKhabisMode.NEGATIVE_POINTS && isHard -> 3
            config.mode == HaftKhabisMode.NEGATIVE_POINTS -> 2
            isHard && minOpponentCount <= 3 -> 3
            isHard -> 2
            else -> 1
        }
        score += HaftKhabisMatchState.cardPenaltyPoints(card) * penaltyWeight

        // کارت‌های کنترلی و زنجیره نوبت اضافه (در بازی دونفره آس، ۱۰ و ۸ همگی نوبت اضافه می‌دهند)
        // در حالت حرفه‌ای فقط زمانی پاداش نوبت اضافه بالا می‌رود که هم‌خال واقعی در دست باقی مانده باشد
        // تا روی نوبت جایزه مجبور به کشیدن کارت نشویم.
        when (card.rank) {
            PlayingRank.EIGHT -> {
                if (config.enableEightExtraTurn && hasSameSuitFollowUp) {
                    score += if (isHard) 85 else 34
                } else if (isHard && config.enableEightExtraTurn) {
                    score += 18
                }
            }
            PlayingRank.ACE -> {
                score += if (isHard && isTwoPlayer && hasSameSuitFollowUp) {
                    95
                } else if (threatNext) {
                    if (isHard) 64 else 34
                } else if (isHard) {
                    24
                } else {
                    14
                }
            }
            PlayingRank.TEN -> {
                score += if (isHard && isTwoPlayer && hasSameSuitFollowUp) {
                    90
                } else if (threatNext) {
                    if (isHard) 48 else 22
                } else if (isHard) {
                    18
                } else {
                    8
                }
            }
            PlayingRank.SEVEN -> {
                score += if (threatNext) {
                    if (isHard) 72 else 38
                } else if (isHard) {
                    if (handEntries.size <= 3) 44 else 22
                } else {
                    16
                }
            }
            PlayingRank.TWO -> {
                if (config.enableTwoTargetPenalty) {
                    score += if (threatAny) {
                        if (isHard) 60 else 30
                    } else if (isHard) {
                        22
                    } else {
                        12
                    }
                }
            }
            else -> Unit
        }
        return score
    }

    private fun scoreSuitSupport(
        entry: HaftKhabisLocalCardEntry,
        remaining: List<HaftKhabisLocalCardEntry>
    ): Int = remaining.count { it.card.suit == entry.card.suit && it.card.rank != PlayingRank.JACK }

    private fun nextSeatCount(state: HaftKhabisMatchState, botId: PlayerId): Int {
        val seats = state.seatOrder
        if (seats.size <= 1) return 7
        val idx = seats.indexOf(botId)
        if (idx < 0) return 7
        val n = seats.size
        val nextIdx = ((idx + state.playDirection.step) % n + n) % n
        val nextId = seats[nextIdx]
        return state.handCountsByPlayer[nextId] ?: 7
    }

    private fun deterministicBucket(seed: Int): Int = deterministicHash(seed) % 100

    private fun deterministicHash(seed: Int): Int {
        var h = seed * -1640531527
        h = h xor (h ushr 16)
        h *= 0x7feb352d
        h = h xor (h ushr 15)
        return h and 0x7FFFFFFF
    }
}
