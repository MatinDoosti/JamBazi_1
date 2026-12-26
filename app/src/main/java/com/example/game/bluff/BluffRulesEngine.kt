package com.example.game.bluff

import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.governance.PlayerId
import kotlin.random.Random

/**
 * موتور قوانین خالص، قطعی و مستقل از UI برای بازی «بلوف».
 */
object BluffRulesEngine {

    /**
     * ساخت دسته‌کارت استاندارد ۵۲ برگی یا ۳۲ برگی (۷ تا آس در گونه سریع).
     */
    fun buildDeck(variant: BluffVariant): List<StandardPlayingCard> {
        val allowedRanks: Set<PlayingRank> = if (variant.usesFast32Deck) {
            setOf(
                PlayingRank.SEVEN,
                PlayingRank.EIGHT,
                PlayingRank.NINE,
                PlayingRank.TEN,
                PlayingRank.JACK,
                PlayingRank.QUEEN,
                PlayingRank.KING,
                PlayingRank.ACE
            )
        } else {
            PlayingRank.entries.toSet()
        }
        return buildList(if (variant.usesFast32Deck) 32 else 52) {
            for (suit in PlayingSuit.entries) {
                for (rank in PlayingRank.entries) {
                    if (rank in allowedRanks) {
                        add(StandardPlayingCard(suit = suit, rank = rank))
                    }
                }
            }
        }
    }

    /**
     * بر زدن قطعی دسته‌کارت با بذر (Seed) مشخص و پخش مساوی بین بازیکنان.
     */
    fun shuffleAndDeal(
        variant: BluffVariant,
        seatOrder: List<PlayerId>,
        rng: Random
    ): Map<PlayerId, List<StandardPlayingCard>> {
        val deck = buildDeck(variant).toMutableList()
        // Fisher-Yates deterministic shuffle
        for (i in deck.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = deck[i]
            deck[i] = deck[j]
            deck[j] = tmp
        }
        val hands = seatOrder.associateWith { mutableListOf<StandardPlayingCard>() }
        deck.forEachIndexed { idx, card ->
            val seat = seatOrder[idx % seatOrder.size]
            hands.getValue(seat).add(card)
        }
        return hands.mapValues { (_, cards) -> sortHand(cards) }
    }

    /**
     * مرتب‌سازی خوانای دست بازیکن: آس تا شاه، سپس بر اساس خال.
     */
    fun sortHand(cards: List<StandardPlayingCard>): List<StandardPlayingCard> =
        cards.sortedWith(compareBy<StandardPlayingCard> { rankOrderForDisplay(it.rank) }.thenBy { it.suit.ordinal })

    fun rankOrderForDisplay(rank: PlayingRank): Int = when (rank) {
        PlayingRank.ACE -> 1
        PlayingRank.TWO -> 2
        PlayingRank.THREE -> 3
        PlayingRank.FOUR -> 4
        PlayingRank.FIVE -> 5
        PlayingRank.SIX -> 6
        PlayingRank.SEVEN -> 7
        PlayingRank.EIGHT -> 8
        PlayingRank.NINE -> 9
        PlayingRank.TEN -> 10
        PlayingRank.JACK -> 11
        PlayingRank.QUEEN -> 12
        PlayingRank.KING -> 13
    }

    /**
     * رتبه بعدی در گونه «صعودی پشت‌سرهم» (`A → 2 → ... → K → A`).
     */
    fun nextAscendingRank(current: PlayingRank): PlayingRank {
        val ordered = PlayingRank.entries.sortedBy { it.numericOrder }
        val idx = ordered.indexOf(current)
        return ordered[(idx + 1) % ordered.size]
    }

    /**
     * بررسی اینکه آیا کل دسته ادعاشده با رتبه اعلامی هم‌خوانی دارد یا نه.
     */
    fun isBatchTruthful(cards: List<StandardPlayingCard>, claimedRank: PlayingRank): Boolean =
        cards.isNotEmpty() && cards.all { it.rank == claimedRank }

    /**
     * حل‌وفصل قطعی فراخوانی «بلوف!» روی آخرین دسته بازی‌شده.
     */
    fun resolveChallenge(
        challengerId: PlayerId,
        accusedId: PlayerId,
        claimedRank: PlayingRank,
        lastBatchCards: List<StandardPlayingCard>,
        totalPileSize: Int,
        wasFinalHandChallenge: Boolean
    ): BluffRevealOutcome {
        val truthful = isBatchTruthful(lastBatchCards, claimedRank)
        val wasBluff = !truthful
        return if (wasBluff) {
            // بلوفش لو رفت! فرد دروغگو کل دسته وسط را برمی‌دارد و چالش‌کننده دور جدید را شروع می‌کند.
            BluffRevealOutcome(
                challengerId = challengerId,
                accusedId = accusedId,
                claimedRank = claimedRank,
                revealedCards = lastBatchCards,
                wasBluff = true,
                pilePickupPlayerId = accusedId,
                nextLeaderPlayerId = challengerId,
                pickedUpCount = totalPileSize,
                wasFinalHandChallenge = wasFinalHandChallenge
            )
        } else {
            // راست گفته بود! چالش‌کننده کل دسته وسط را برمی‌دارد و بازیکن متهم دور جدید را شروع می‌کند.
            BluffRevealOutcome(
                challengerId = challengerId,
                accusedId = accusedId,
                claimedRank = claimedRank,
                revealedCards = lastBatchCards,
                wasBluff = false,
                pilePickupPlayerId = challengerId,
                nextLeaderPlayerId = accusedId,
                pickedUpCount = totalPileSize,
                wasFinalHandChallenge = wasFinalHandChallenge
            )
        }
    }

    /**
     * یافتن نفر بعدی فعال در چیدمان ساعت‌گرد.
     */
    fun nextSeat(seatOrder: List<PlayerId>, current: PlayerId): PlayerId {
        if (seatOrder.isEmpty()) return current
        val idx = seatOrder.indexOf(current)
        if (idx < 0) return seatOrder.first()
        return seatOrder[(idx + 1) % seatOrder.size]
    }

    /**
     * قالب‌بندی فارسی کوتاه ادعا (مثلاً: «۳ تا سرباز» یا «۱ تا آس»).
     */
    fun formatClaimFa(count: Int, rank: PlayingRank): String =
        "${toPersianCount(count)} تا ${rank.titleFa}"

    fun formatClaimEn(count: Int, rank: PlayingRank): String =
        "$count × ${rank.faceBadge}"

    private fun toPersianCount(value: Int): String =
        value.toString().map { ch ->
            when (ch) {
                '0' -> '۰'; '1' -> '۱'; '2' -> '۲'; '3' -> '۳'; '4' -> '۴'
                '5' -> '۵'; '6' -> '۶'; '7' -> '۷'; '8' -> '۸'; '9' -> '۹'
                else -> ch
            }
        }.joinToString("")
}
