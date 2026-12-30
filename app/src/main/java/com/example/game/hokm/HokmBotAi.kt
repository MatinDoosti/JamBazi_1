package com.example.game.hokm

import com.example.domain.model.BotDifficulty
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.governance.PlayerId

/**
 * هوش مصنوعی قطعی و آگاه به یار برای بازی «حکم» (۲، ۳ و ۴ نفره شراکتی).
 * در سطح سخت (HARD) صرفاً از اطلاعات عمومی میز (تریک‌های تکمیل‌شده، خال‌های خالی استنتاج‌شده
 * و کارت‌های دست خود) برای شمارش کارت و تشخیص کارت‌های حاکم/برتر (Boss) استفاده می‌کند.
 */
object HokmBotAi {

    private data class PublicCardKnowledge(
        val seenCards: Set<StandardPlayingCard>,
        val inferredVoids: Map<PlayerId, Set<PlayingSuit>>,
        val deckCards: Set<StandardPlayingCard>,
        val trumpSuit: PlayingSuit
    ) {
        fun isVoid(playerId: PlayerId, suit: PlayingSuit): Boolean =
            suit in inferredVoids[playerId].orEmpty()

        fun isGuaranteedBoss(card: StandardPlayingCard): Boolean {
            val myStrength = HokmRules.rankStrength(card.rank)
            for (deckCard in deckCards) {
                if (deckCard.suit == card.suit &&
                    HokmRules.rankStrength(deckCard.rank) > myStrength &&
                    deckCard !in seenCards
                ) {
                    return false
                }
            }
            return true
        }

        fun remainingInSuit(suit: PlayingSuit): Int =
            deckCards.count { it.suit == suit && it !in seenCards }

        val remainingTrumpsOut: Int
            get() = remainingInSuit(trumpSuit)
    }

    /**
     * انتخاب بهینه خال حکم از روی ۵ کارت اول حاکم.
     */
    fun chooseTrumpSuit(
        initialHand: List<StandardPlayingCard>,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): PlayingSuit {
        if (initialHand.isEmpty()) return PlayingSuit.SPADES
        val bySuit = initialHand.groupBy { it.suit }
        val scoredSuits = mutableListOf<Pair<PlayingSuit, Double>>()

        var bestSuit = PlayingSuit.SPADES
        var bestScore = Double.NEGATIVE_INFINITY
        var bestTopStrength = -1

        for (suit in PlayingSuit.entries) {
            val cards = bySuit[suit].orEmpty()
            if (cards.isEmpty()) continue
            var score = cards.size * when (difficulty) {
                BotDifficulty.HARD -> 3.6
                else -> 3.0
            }
            if (cards.size >= 3) {
                val extraMult = if (difficulty == BotDifficulty.HARD) 4.5 else 3.5
                score += (cards.size - 2) * extraMult
            }
            for (card in cards) {
                score += when (difficulty) {
                    BotDifficulty.HARD -> when (card.rank) {
                        PlayingRank.ACE -> 6.5
                        PlayingRank.KING -> 4.5
                        PlayingRank.QUEEN -> 2.8
                        PlayingRank.JACK -> 1.8
                        PlayingRank.TEN -> 1.2
                        else -> 0.25 + HokmRules.rankStrength(card.rank) * 0.015
                    }
                    else -> when (card.rank) {
                        PlayingRank.ACE -> 5.0
                        PlayingRank.KING -> 3.5
                        PlayingRank.QUEEN -> 2.5
                        PlayingRank.JACK -> 1.5
                        PlayingRank.TEN -> 1.0
                        else -> 0.25 + HokmRules.rankStrength(card.rank) * 0.01
                    }
                }
            }
            if (difficulty == BotDifficulty.HARD && cards.size == 1 && cards.first().rank != PlayingRank.ACE) {
                score -= 2.0
            }
            scoredSuits += suit to score
            val topStrength = cards.maxOf { HokmRules.rankStrength(it.rank) }
            if (score > bestScore || (score == bestScore && topStrength > bestTopStrength)) {
                bestScore = score
                bestTopStrength = topStrength
                bestSuit = suit
            }
        }

        if (difficulty == BotDifficulty.EASY && scoredSuits.size >= 2) {
            val seed = initialHand.fold(17) { acc, c -> acc * 31 + c.toCode().hashCode() }
            if (deterministicBucket(seed) < 45) {
                val ordered = scoredSuits.sortedBy { it.second }
                return ordered[deterministicHash(seed + 7) % (ordered.size - 1)].first
            }
        }
        return bestSuit
    }

    /**
     * انتخاب هوشمند کارت بعدی صرفاً از میان کارت‌های مجاز (رعایت خال زمینه، آگاهی از یار در ۴ نفره، و ذخیره حکم‌ها).
     */
    fun chooseCard(
        matchState: HokmMatchState,
        botPlayerId: PlayerId,
        handEntries: List<HokmLocalCardEntry>,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): HokmLocalCardEntry? {
        val legal = HokmRules.legalEntries(handEntries, matchState.currentTrick)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val trumpSuit = matchState.trumpSuit ?: return legal.first()
        val trick = matchState.currentTrick

        if (difficulty == BotDifficulty.EASY) {
            val seed = turnSeed(matchState, botPlayerId, legal)
            if (deterministicBucket(seed) < 45) {
                val nonTrumps = legal.filter { it.card.suit != trumpSuit }.ifEmpty { legal }
                val ordered = nonTrumps.sortedBy { HokmRules.rankStrength(it.card.rank) }
                return ordered[deterministicHash(seed + 13) % ordered.size]
            }
        }

        val knowledge = if (difficulty == BotDifficulty.HARD) {
            buildPublicKnowledge(matchState, handEntries, trumpSuit)
        } else {
            null
        }

        if (trick.isEmpty()) {
            return chooseLeadCard(
                matchState = matchState,
                botPlayerId = botPlayerId,
                legal = legal,
                trumpSuit = trumpSuit,
                difficulty = difficulty,
                knowledge = knowledge
            )
        }

        val leadSuit = trick.first().card.suit
        val currentBestPlay = HokmRules.resolveTrickWinner(trick, trumpSuit)
        val remainingActorsAfterMe = (matchState.seatOrder.size - trick.size - 1).coerceAtLeast(0)
        val myScorerKey = matchState.scorerKeyFor(botPlayerId)
        val actorsYetToPlay = computePlayersAfterMe(matchState, botPlayerId, trick)
        val opponentsAfterMe = actorsYetToPlay.filter {
            !matchState.isTeamMode || matchState.scorerKeyFor(it) != myScorerKey
        }

        // آگاهی از یار در بازی ۴ نفره شراکتی
        val partnerWinning = matchState.isTeamMode &&
            matchState.scorerKeyFor(currentBestPlay.playerId) == myScorerKey
        val oppAfterMeCanRuff = knowledge != null &&
            leadSuit != trumpSuit &&
            knowledge.remainingTrumpsOut > 0 &&
            opponentsAfterMe.any { knowledge.isVoid(it, leadSuit) && !knowledge.isVoid(it, trumpSuit) }
        val partnerCardIsBoss = knowledge != null &&
            knowledge.isGuaranteedBoss(currentBestPlay.card) &&
            !oppAfterMeCanRuff
        val oppAfterMeCannotBeatLead = knowledge != null &&
            opponentsAfterMe.isNotEmpty() &&
            opponentsAfterMe.all { knowledge.isVoid(it, leadSuit) } &&
            !oppAfterMeCanRuff
        val partnerCardStrong = currentBestPlay.card.suit == trumpSuit ||
            currentBestPlay.card.rank == PlayingRank.ACE ||
            currentBestPlay.card.rank == PlayingRank.KING ||
            partnerCardIsBoss ||
            oppAfterMeCannotBeatLead ||
            (difficulty == BotDifficulty.HARD &&
                !oppAfterMeCanRuff &&
                remainingActorsAfterMe <= 1 &&
                currentBestPlay.card.rank in setOf(
                    PlayingRank.QUEEN,
                    PlayingRank.JACK,
                    PlayingRank.TEN,
                    PlayingRank.NINE
                ))

        if (partnerWinning && (remainingActorsAfterMe == 0 || partnerCardStrong)) {
            return lowestDiscardCard(
                legal = legal,
                trumpSuit = trumpSuit,
                difficulty = difficulty,
                knowledge = knowledge
            )
        }

        // کارت‌هایی که می‌توانند کارت برنده فعلی روی میز را بزنند
        val winningOptions = legal.filter { entry ->
            HokmRules.cardBeats(
                candidate = entry.card,
                currentBest = currentBestPlay.card,
                leadSuit = leadSuit,
                trumpSuit = trumpSuit
            )
        }

        if (winningOptions.isNotEmpty()) {
            val followingLead = legal.first().card.suit == leadSuit
            return if (followingLead) {
                if (difficulty == BotDifficulty.HARD && remainingActorsAfterMe >= 1) {
                    if (knowledge != null && leadSuit != trumpSuit) {
                        val bossWinner = winningOptions
                            .filter { knowledge.isGuaranteedBoss(it.card) }
                            .minByOrNull { HokmRules.rankStrength(it.card.rank) }
                        if (bossWinner != null && !oppAfterMeCanRuff) {
                            return bossWinner
                        }
                    }
                    // When opponents still act after us, secure the trick with Ace (or King if 3rd seat) instead of risking a mid card
                    val aceWinner = winningOptions.firstOrNull { it.card.rank == PlayingRank.ACE }
                    val kingWinner = winningOptions.firstOrNull { it.card.rank == PlayingRank.KING }
                    when {
                        aceWinner != null && leadSuit != trumpSuit -> aceWinner
                        kingWinner != null && currentBestPlay.card.rank.numericOrder >= PlayingRank.TEN.numericOrder -> kingWinner
                        else -> winningOptions.minByOrNull { HokmRules.rankStrength(it.card.rank) }
                    }
                } else {
                    winningOptions.minByOrNull { HokmRules.rankStrength(it.card.rank) }
                }
            } else {
                // بریدن خال حریف با ضعیف‌ترین حکم برنده
                winningOptions
                    .filter { it.card.suit == trumpSuit }
                    .minByOrNull { HokmRules.rankStrength(it.card.rank) }
                    ?: winningOptions.minByOrNull { HokmRules.rankStrength(it.card.rank) }
            }
        }

        // ناتوان از بردن دست: رد کردن ضعیف‌ترین کارت غیرحکم
        return lowestDiscardCard(
            legal = legal,
            trumpSuit = trumpSuit,
            difficulty = difficulty,
            knowledge = knowledge
        )
    }

    private fun chooseLeadCard(
        matchState: HokmMatchState,
        botPlayerId: PlayerId,
        legal: List<HokmLocalCardEntry>,
        trumpSuit: PlayingSuit,
        difficulty: BotDifficulty,
        knowledge: PublicCardKnowledge?
    ): HokmLocalCardEntry {
        val isHard = difficulty == BotDifficulty.HARD
        val myScorerKey = matchState.scorerKeyFor(botPlayerId)
        val opponents = matchState.activePlayerIds.filter {
            it != botPlayerId && (!matchState.isTeamMode || matchState.scorerKeyFor(it) != myScorerKey)
        }
        val partner = if (matchState.isTeamMode) {
            matchState.activePlayerIds.firstOrNull {
                it != botPlayerId && matchState.scorerKeyFor(it) == myScorerKey
            }
        } else {
            null
        }
        val oppVoidSuits = opponents.flatMap { pid ->
            knowledge?.inferredVoids?.get(pid) ?: matchState.voidSuitsByPlayer[pid].orEmpty()
        }.toSet()
        val partnerVoidSuits = partner?.let { pid ->
            knowledge?.inferredVoids?.get(pid) ?: matchState.voidSuitsByPlayer[pid].orEmpty()
        }.orEmpty()
        val oppAllVoidTrump = isHard && opponents.isNotEmpty() && (
            (knowledge != null && knowledge.remainingTrumpsOut == 0) ||
                opponents.all { pid ->
                    knowledge?.isVoid(pid, trumpSuit) ?: (trumpSuit in matchState.voidSuitsByPlayer[pid].orEmpty())
                }
            )
        val partnerVoidTrump = partner != null && (
            knowledge?.isVoid(partner, trumpSuit) ?: (trumpSuit in matchState.voidSuitsByPlayer[partner].orEmpty())
            )
        val trumpCards = legal.filter { it.card.suit == trumpSuit }
        val countsBySuit = legal.groupingBy { it.card.suit }.eachCount()

        // 1. In HARD mode, cash guaranteed non-trump boss cards (including promoted K/Q/J/10)
        if (isHard && knowledge != null) {
            val nonTrumpBosses = legal.filter {
                it.card.suit != trumpSuit && knowledge.isGuaranteedBoss(it.card)
            }
            if (nonTrumpBosses.isNotEmpty()) {
                val safeBosses = nonTrumpBosses.filter { it.card.suit !in oppVoidSuits || oppAllVoidTrump }
                if (safeBosses.isNotEmpty()) {
                    return safeBosses.minWithOrNull(
                        compareBy<HokmLocalCardEntry> { countsBySuit[it.card.suit] ?: 0 }
                            .thenByDescending { HokmRules.rankStrength(it.card.rank) }
                    ) ?: safeBosses.first()
                }
            }
        }

        val nonTrumpAces = legal.filter { it.card.suit != trumpSuit && it.card.rank == PlayingRank.ACE }
        if (nonTrumpAces.isNotEmpty()) {
            val safeAces = if (isHard) nonTrumpAces.filter { it.card.suit !in oppVoidSuits || oppAllVoidTrump } else nonTrumpAces
            if (!isHard || safeAces.isNotEmpty()) {
                val pool = safeAces.ifEmpty { nonTrumpAces }
                return pool.minByOrNull { countsBySuit[it.card.suit] ?: 0 } ?: pool.first()
            }
        }

        // 2. در حالت حرفه‌ای: اگر حکم قوی و کافی داریم، حکم می‌کشیم تا حکم حریف‌ها تمام شود
        if (isHard && !oppAllVoidTrump && trumpCards.isNotEmpty()) {
            val bossTrump = if (knowledge != null) {
                trumpCards
                    .filter { knowledge.isGuaranteedBoss(it.card) }
                    .minByOrNull { HokmRules.rankStrength(it.card.rank) }
            } else {
                trumpCards.firstOrNull { it.card.rank == PlayingRank.ACE }
            }
            val sideWinnerCount = if (knowledge != null) {
                legal.count { it.card.suit != trumpSuit && knowledge.isGuaranteedBoss(it.card) }
            } else {
                nonTrumpAces.size
            }
            val shouldPullTrump = (trumpCards.size >= 4 && bossTrump != null) ||
                trumpCards.size >= 5 ||
                (trumpCards.size >= 3 && bossTrump != null && sideWinnerCount >= 1)
            if (shouldPullTrump) {
                return bossTrump
                    ?: trumpCards.minByOrNull { HokmRules.rankStrength(it.card.rank) }
                    ?: trumpCards.first()
            }
        }

        val nonTrumpCards = legal.filter { it.card.suit != trumpSuit }
        if (nonTrumpCards.isNotEmpty()) {
            val bySuit = nonTrumpCards.groupBy { it.card.suit }

            // 3. در حالت حرفه‌ای: اگر یار در خال غیرحکم ندارد و حریف برش ندارد، همان خال را بازی کنیم تا یار ببرد
            if (isHard && partner != null && !partnerVoidTrump && (knowledge == null || knowledge.remainingTrumpsOut > 0)) {
                val partnerCutCard = nonTrumpCards
                    .filter { it.card.suit in partnerVoidSuits && it.card.suit !in oppVoidSuits }
                    .minByOrNull { HokmRules.rankStrength(it.card.rank) }
                if (partnerCutCard != null) return partnerCutCard
            }

            // اگر K و Q هم‌خال داریم، K را بازی کن
            val kingWithQueen = bySuit.values.firstOrNull { suitCards ->
                suitCards.any { it.card.rank == PlayingRank.KING } &&
                    suitCards.any { it.card.rank == PlayingRank.QUEEN } &&
                    (!isHard || oppAllVoidTrump || suitCards.first().card.suit !in oppVoidSuits)
            }?.firstOrNull { it.card.rank == PlayingRank.KING }
            if (kingWithQueen != null) return kingWithQueen

            if (isHard) {
                // پرهیز از بازی خال‌هایی که حریف در آن‌ها خالی است (مگر مجبور باشیم یا حکم تمام شده باشد)
                val safeNonTrumps = if (oppAllVoidTrump) {
                    nonTrumpCards
                } else {
                    nonTrumpCards.filter { it.card.suit !in oppVoidSuits }
                }
                if (safeNonTrumps.isNotEmpty()) {
                    // If we hold a safe Q-J sequence, lead Q to knock out higher cards
                    val safeBySuit = safeNonTrumps.groupBy { it.card.suit }
                    val queenWithJack = safeBySuit.values.firstOrNull { suitCards ->
                        suitCards.any { it.card.rank == PlayingRank.QUEEN } &&
                            suitCards.any { it.card.rank == PlayingRank.JACK }
                    }?.firstOrNull { it.card.rank == PlayingRank.QUEEN }
                    if (queenWithJack != null) return queenWithJack

                    // If we have trumps to ruff with, void short suits; otherwise lead long suit
                    return if (trumpCards.isNotEmpty()) {
                        safeNonTrumps.minWithOrNull(
                            compareBy<HokmLocalCardEntry> { safeBySuit[it.card.suit]?.size ?: Int.MAX_VALUE }
                                .thenBy { HokmRules.rankStrength(it.card.rank) }
                        ) ?: safeNonTrumps.first()
                    } else {
                        safeNonTrumps.minWithOrNull(
                            compareByDescending<HokmLocalCardEntry> { safeBySuit[it.card.suit]?.size ?: 0 }
                                .thenBy { HokmRules.rankStrength(it.card.rank) }
                        ) ?: safeNonTrumps.first()
                    }
                }
                // Forced to lead into an opponent void suit: play weakest card from our longest suit
                return nonTrumpCards.minWithOrNull(
                    compareByDescending<HokmLocalCardEntry> { bySuit[it.card.suit]?.size ?: 0 }
                        .thenBy { HokmRules.rankStrength(it.card.rank) }
                ) ?: nonTrumpCards.first()
            }

            // متوسط: از بلندترین خال ایمن، کمترین کارت را بازی کن
            return nonTrumpCards.minWithOrNull(
                compareByDescending<HokmLocalCardEntry> { bySuit[it.card.suit]?.size ?: 0 }
                    .thenBy { HokmRules.rankStrength(it.card.rank) }
            ) ?: nonTrumpCards.first()
        }

        // Only trumps left: cash boss if we have one when opponents still hold trumps
        if (isHard && knowledge != null && !oppAllVoidTrump) {
            val bossTrump = legal.firstOrNull { knowledge.isGuaranteedBoss(it.card) }
            if (bossTrump != null) return bossTrump
        }
        return legal.minByOrNull { HokmRules.rankStrength(it.card.rank) } ?: legal.first()
    }

    private fun lowestDiscardCard(
        legal: List<HokmLocalCardEntry>,
        trumpSuit: PlayingSuit,
        difficulty: BotDifficulty,
        knowledge: PublicCardKnowledge? = null
    ): HokmLocalCardEntry {
        val nonTrumps = legal.filter { it.card.suit != trumpSuit }
        if (nonTrumps.isNotEmpty()) {
            val countsBySuit = nonTrumps.groupingBy { it.card.suit }.eachCount()
            return if (difficulty == BotDifficulty.HARD) {
                // Hard actively voids short non-trump suits while protecting Aces/Kings and promoted boss cards
                val expendable = nonTrumps.filter { entry ->
                    entry.card.rank != PlayingRank.ACE &&
                        entry.card.rank != PlayingRank.KING &&
                        (knowledge == null || !knowledge.isGuaranteedBoss(entry.card))
                }.ifEmpty { nonTrumps }
                expendable.minWithOrNull(
                    compareBy<HokmLocalCardEntry> { countsBySuit[it.card.suit] ?: 0 }
                        .thenBy { HokmRules.rankStrength(it.card.rank) }
                ) ?: nonTrumps.first()
            } else {
                // Medium/Easy simply discard the lowest non-trump, breaking ties from longer suits
                nonTrumps.minWithOrNull(
                    compareBy<HokmLocalCardEntry> { HokmRules.rankStrength(it.card.rank) }
                        .thenByDescending { countsBySuit[it.card.suit] ?: 0 }
                ) ?: nonTrumps.first()
            }
        }
        return legal.minByOrNull { HokmRules.rankStrength(it.card.rank) } ?: legal.first()
    }

    private fun buildPublicKnowledge(
        matchState: HokmMatchState,
        handEntries: List<HokmLocalCardEntry>,
        trumpSuit: PlayingSuit
    ): PublicCardKnowledge {
        val seen = HashSet<StandardPlayingCard>(64)
        val voids = HashMap<PlayerId, MutableSet<PlayingSuit>>()
        matchState.voidSuitsByPlayer.forEach { (pid, suits) ->
            voids.getOrPut(pid) { HashSet() }.addAll(suits)
        }
        for (trick in matchState.completedTricks) {
            val leadSuit = trick.leadSuit
            for (play in trick.cards) {
                seen += play.card
                if (play.card.suit != leadSuit) {
                    voids.getOrPut(play.playerId) { HashSet() }.add(leadSuit)
                }
            }
        }
        val currentLeadSuit = matchState.currentTrick.firstOrNull()?.card?.suit
        for (play in matchState.currentTrick) {
            seen += play.card
            if (currentLeadSuit != null && play.card.suit != currentLeadSuit) {
                voids.getOrPut(play.playerId) { HashSet() }.add(currentLeadSuit)
            }
        }
        for (entry in handEntries) {
            seen += entry.card
        }
        val playerCount = matchState.seatOrder.size.takeIf { it in HokmConstants.MIN_PLAYERS..HokmConstants.MAX_PLAYERS }
            ?: HokmConstants.MAX_PLAYERS
        val deckCards = HokmConstants.deckCardsForPlayerCount(playerCount).toSet()
        return PublicCardKnowledge(
            seenCards = seen,
            inferredVoids = voids,
            deckCards = deckCards,
            trumpSuit = trumpSuit
        )
    }

    private fun computePlayersAfterMe(
        matchState: HokmMatchState,
        botPlayerId: PlayerId,
        trick: List<HokmPlayedCard>
    ): List<PlayerId> {
        val seats = matchState.seatOrder
        if (seats.isEmpty()) return emptyList()
        val myIdx = seats.indexOf(botPlayerId)
        if (myIdx < 0) return emptyList()
        val alreadyPlayed = trick.map { it.playerId }.toSet()
        val result = ArrayList<PlayerId>(seats.size)
        for (offset in 1 until seats.size) {
            val candidate = seats[(myIdx + offset) % seats.size]
            if (candidate != botPlayerId && candidate !in alreadyPlayed) {
                result += candidate
            }
        }
        return result
    }

    private fun turnSeed(
        matchState: HokmMatchState,
        botPlayerId: PlayerId,
        legal: List<HokmLocalCardEntry>
    ): Int {
        var h = matchState.handIndex * 73856093
        h = h xor (matchState.turnCounter * 19349663)
        h = h xor (matchState.currentTrick.size * 83492791)
        h = h xor (botPlayerId.value.hashCode() * 297121507)
        h = h xor (legal.size * 49979687)
        return h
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
