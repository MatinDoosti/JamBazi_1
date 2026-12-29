package com.example.game.uno

import com.example.domain.model.BotDifficulty
import com.example.game.carddeck.DeckSlotRef
import com.example.governance.PlayerId

sealed interface UnoBotAction {
    data class ChooseOpeningWildColor(val chosenColor: UnoCardColor) : UnoBotAction
    data class ChooseColorRouletteColor(val chosenColor: UnoCardColor) : UnoBotAction
    data object ChallengeWildDrawFour : UnoBotAction
    data object DeclineWildDrawFourChallenge : UnoBotAction
    data object CallUno : UnoBotAction
    data class CatchForgotUno(val targetPlayerId: PlayerId) : UnoBotAction
    data class PlayCard(
        val entry: UnoLocalCardEntry,
        val chosenWildColor: UnoCardColor?,
        val targetPlayerId: PlayerId?
    ) : UnoBotAction

    data class PlayDiscardAll(
        val mainEntry: UnoLocalCardEntry,
        val extraMatchingEntries: List<UnoLocalCardEntry>
    ) : UnoBotAction

    data object PassAfterDraw : UnoBotAction
    data object AcceptPendingPenalty : UnoBotAction
    data object DrawFromPile : UnoBotAction
}

/**
 * هوش مصنوعی آفلاین بازی «اونو» با پشتیبانی کامل از همه حالت‌ها
 * (کلاسیک، انباشتن مهمانی، فلیپ دوطرفه، بی‌رحمی و آل وایلد).
 */
object UnoBotAi {

    fun chooseMostAbundantColor(
        hand: List<UnoLocalCardEntry>,
        flipSide: UnoFlipSide,
        excludingSlot: DeckSlotRef? = null,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): UnoCardColor {
        val sideColors = UnoCardColor.colorsForSide(flipSide)
        val counts = LinkedHashMap<UnoCardColor, Int>(sideColors.size)
        for (color in sideColors) {
            counts[color] = 0
        }
        for (entry in hand) {
            if (entry.slotRef == excludingSlot) continue
            val c = entry.card.color
            if (c in counts) {
                counts[c] = (counts[c] ?: 0) + 1
            }
        }
        if (difficulty == BotDifficulty.EASY && sideColors.size >= 2) {
            val seed = hand.fold(23) { acc, e ->
                acc * 31 + (e.card.color.ordinal * 41 + e.card.value.ordinal)
            }
            if (deterministicBucket(seed) < 45) {
                val ordered = counts.entries.sortedBy { it.value }
                return ordered[deterministicHash(seed + 5) % (ordered.size - 1)].key
            }
        }
        return counts.maxByOrNull { it.value }?.key ?: sideColors.first()
    }

    fun chooseNextMove(
        state: UnoMatchState,
        botId: PlayerId,
        botHand: List<UnoLocalCardEntry>,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): UnoBotAction? {
        if (botId in state.eliminatedPlayerIds) return null

        if (state.phase == UnoPhase.OPENING_WILD_COLOR) {
            if (state.currentTurnPlayerId != botId) return null
            return UnoBotAction.ChooseOpeningWildColor(
                chooseMostAbundantColor(botHand, state.activeFlipSide, difficulty = difficulty)
            )
        }

        if (state.phase != UnoPhase.PLAYING) return null
        if (state.pendingDrawRequest != null || state.pendingHandTransfer != null) return null

        val activeSeats = state.nonEliminatedSeats
        val activeOpponents = activeSeats.filter { it != botId }

        // ۱. انتخاب رنگ در رولت رنگ (No Mercy)
        if (state.pendingColorRouletteTargetId != null) {
            if (state.pendingColorRouletteTargetId != botId) return null
            return UnoBotAction.ChooseColorRouletteColor(
                chooseMostAbundantColor(botHand, state.activeFlipSide, difficulty = difficulty)
            )
        }

        // ۲. پاسخ به چالش +۴ وحشی
        val challenge = state.pendingWildDrawFourChallenge
        if (challenge != null) {
            if (challenge.challengeRequested || challenge.challengerPlayerId != botId) {
                return null
            }
            if (state.config.effectiveStackPlus4OnPlus4) {
                val stackPlus4 = botHand.firstOrNull {
                    it.card.value == UnoCardValue.WILD_DRAW_FOUR && state.isPlayableCard(it.card)
                }
                if (stackPlus4 != null) {
                    if (botHand.size == 2 && state.config.enforceUnoCallout && botId !in state.unoCalledPlayers) {
                        return UnoBotAction.CallUno
                    }
                    val chosenColor = if (stackPlus4.card.value.requiresWildColorSelection(state.config.mode)) {
                        chooseMostAbundantColor(botHand, state.activeFlipSide, stackPlus4.slotRef, difficulty = difficulty)
                    } else null
                    return UnoBotAction.PlayCard(stackPlus4, chosenColor, null)
                }
            }
            val offenderCount = state.handCountsByPlayer[challenge.offenderPlayerId] ?: 0
            val shouldChallenge = when (difficulty) {
                BotDifficulty.HARD -> offenderCount >= 3 &&
                    ((state.turnCounter + challenge.challengeSeq) % 2 == 0)
                BotDifficulty.MEDIUM -> offenderCount >= 2 &&
                    ((state.turnCounter + challenge.challengeSeq + botHand.size) % 3 == 0)
                BotDifficulty.EASY -> offenderCount >= 1 &&
                    ((state.turnCounter + challenge.challengeSeq) % 4 == 0)
            }
            return if (shouldChallenge) {
                UnoBotAction.ChallengeWildDrawFour
            } else {
                UnoBotAction.DeclineWildDrawFourChallenge
            }
        }

        if (state.currentTurnPlayerId != botId) return null

        // ۳. تصمیم‌گیری درباره کارت کشیده‌شده در همین نوبت
        val drawnChoice = state.drawnPlayableChoice
        if (drawnChoice != null) {
            if (drawnChoice.playerId != botId) return null
            val drawnEntry = botHand.firstOrNull { it.slotRef == drawnChoice.drawnSlotRef }
            return if (drawnEntry != null && state.isPlayableCard(drawnEntry.card, forDrawnOnlyCheck = true)) {
                buildPlayAction(state, botId, botHand, drawnEntry, activeOpponents, difficulty)
            } else {
                UnoBotAction.PassAfterDraw
            }
        }

        // ۴. مچ‌گیری حریف آسیب‌پذیر که تک‌کارت را اعلام نکرده است
        val vulnerableId = state.unoVulnerablePlayerId
        if (state.config.enforceUnoCallout &&
            vulnerableId != null &&
            vulnerableId != botId &&
            vulnerableId in activeOpponents &&
            state.handCountsByPlayer[vulnerableId] == 1 &&
            vulnerableId !in state.unoCalledPlayers
        ) {
            return UnoBotAction.CatchForgotUno(vulnerableId)
        }

        // ۵. پاسخ به جریمه انباشتی یا پرش قابل انباشت
        if (state.pendingDrawCount > 0 || state.pendingSkipPassActive) {
            val stackCandidates = botHand.filter { state.isPlayableCard(it.card) }
            if (stackCandidates.isEmpty()) {
                return UnoBotAction.AcceptPendingPenalty
            }
            if (botHand.size == 2 && state.config.enforceUnoCallout && botId !in state.unoCalledPlayers) {
                return UnoBotAction.CallUno
            }
            val nextPlayer = nextSeat(activeSeats, botId, state.playDirection, steps = 1)
            val nextCount = state.handCountsByPlayer[nextPlayer] ?: 7
            val chosen = stackCandidates.maxByOrNull { candidate ->
                var score = if (candidate.card.value.isWild) -40 else 30
                if (nextCount <= 2) {
                    score += candidate.card.value.drawPenaltyAmount * if (difficulty == BotDifficulty.HARD) 18 else 12
                } else {
                    score -= candidate.card.value.drawPenaltyAmount * if (difficulty == BotDifficulty.HARD) 8 else 5
                }
                score
            } ?: stackCandidates.first()
            return buildPlayAction(state, botId, botHand, chosen, activeOpponents, difficulty)
        }

        // ۶. نوبت عادی بازی
        val legalCards = botHand.filter { state.isPlayableCard(it.card) }
        if (legalCards.isEmpty()) {
            return UnoBotAction.DrawFromPile
        }

        if (botHand.size == 2 && state.config.enforceUnoCallout && botId !in state.unoCalledPlayers) {
            return UnoBotAction.CallUno
        }

        val chosenEntry = pickBestNormalPlay(
            state = state,
            botId = botId,
            botHand = botHand,
            legalCards = legalCards,
            activeSeats = activeSeats,
            activeOpponents = activeOpponents,
            difficulty = difficulty
        )
        return buildPlayAction(state, botId, botHand, chosenEntry, activeOpponents, difficulty)
    }

    private fun buildPlayAction(
        state: UnoMatchState,
        botId: PlayerId,
        botHand: List<UnoLocalCardEntry>,
        entry: UnoLocalCardEntry,
        activeOpponents: List<PlayerId>,
        difficulty: BotDifficulty
    ): UnoBotAction {
        if (entry.card.value == UnoCardValue.DISCARD_ALL && state.config.mode == UnoMode.NO_MERCY) {
            val extras = botHand.filter {
                it.slotRef != entry.slotRef && it.card.color == entry.card.color
            }
            return UnoBotAction.PlayDiscardAll(mainEntry = entry, extraMatchingEntries = extras)
        }
        val wildColor = if (entry.card.value.requiresWildColorSelection(state.config.mode)) {
            chooseMostAbundantColor(botHand, state.activeFlipSide, entry.slotRef, difficulty = difficulty)
        } else {
            null
        }
        val targetId = if (entry.card.value.requiresTargetPlayer(state.config) && activeOpponents.isNotEmpty()) {
            pickTargetOpponent(state, botId, entry.card.value, activeOpponents)
        } else {
            null
        }
        return UnoBotAction.PlayCard(
            entry = entry,
            chosenWildColor = wildColor,
            targetPlayerId = targetId
        )
    }

    private fun pickBestNormalPlay(
        state: UnoMatchState,
        botId: PlayerId,
        botHand: List<UnoLocalCardEntry>,
        legalCards: List<UnoLocalCardEntry>,
        activeSeats: List<PlayerId>,
        activeOpponents: List<PlayerId>,
        difficulty: BotDifficulty
    ): UnoLocalCardEntry {
        val isHard = difficulty == BotDifficulty.HARD
        val colorFreq = HashMap<UnoCardColor, Int>()
        for (item in botHand) {
            if (!item.card.color.isWildPlaceholder) {
                colorFreq[item.card.color] = (colorFreq[item.card.color] ?: 0) + 1
            }
        }
        val nextOpponent = nextSeat(activeSeats, botId, state.playDirection, steps = 1)
        val nextOppCount = state.handCountsByPlayer[nextOpponent] ?: 7
        val minOppCount = activeOpponents.minOfOrNull { state.handCountsByPlayer[it] ?: 99 } ?: 99
        val remainingAfterPlay = botHand.size - 1

        val scored = legalCards.map { candidate ->
            val card = candidate.card
            val v = card.value
            var score = 0

            // آخرین کارت برنده است و بلافاصله راند را تمام می‌کند
            if (remainingAfterPlay == 0) {
                score += 1000
                if (!v.isWild) score += 20
            }

            // تخلیه هم‌رنگ در No Mercy
            if (v == UnoCardValue.DISCARD_ALL && state.config.mode == UnoMode.NO_MERCY) {
                val extraCount = botHand.count { it.slotRef != candidate.slotRef && it.card.color == card.color }
                score += (if (isHard) 260 else 220) + extraCount * if (isHard) 70 else 55
            }

            // حفظ کارت‌های وحشی و +۴/+۶/+۱۰ برای لحظات نیاز
            if (v.isWild && state.config.mode != UnoMode.ALL_WILD) {
                score -= when (v) {
                    UnoCardValue.WILD_DRAW_FOUR,
                    UnoCardValue.WILD_DRAW_SIX,
                    UnoCardValue.WILD_DRAW_TEN,
                    UnoCardValue.WILD_REVERSE_DRAW_FOUR -> if (isHard) 140 else 90
                    else -> if (isHard) 85 else 55
                }
            } else {
                score += if (isHard) 55 else 40
            }

            // اولویت حمله وقتی بازیکن بعدی نزدیک برنده شدن است
            val isOffensiveAction = v == UnoCardValue.DRAW_ONE ||
                v == UnoCardValue.DRAW_TWO ||
                v == UnoCardValue.DRAW_FOUR ||
                v == UnoCardValue.DRAW_FIVE ||
                v == UnoCardValue.WILD_DRAW_TWO ||
                v == UnoCardValue.WILD_DRAW_FOUR ||
                v == UnoCardValue.WILD_DRAW_SIX ||
                v == UnoCardValue.WILD_DRAW_TEN ||
                v == UnoCardValue.WILD_DRAW_COLOR ||
                v == UnoCardValue.WILD_REVERSE_DRAW_FOUR ||
                v == UnoCardValue.WILD_TARGETED_DRAW_TWO ||
                v == UnoCardValue.SKIP ||
                v == UnoCardValue.WILD_SKIP ||
                v == UnoCardValue.SKIP_TWO ||
                v == UnoCardValue.SKIP_EVERYONE ||
                v == UnoCardValue.WILD_COLOR_ROULETTE ||
                ((v == UnoCardValue.REVERSE || v == UnoCardValue.WILD_REVERSE) && activeSeats.size == 2)

            if (isOffensiveAction) {
                score += when {
                    nextOppCount <= 2 -> if (isHard) 200 else 140
                    isHard && nextOppCount <= 3 -> 85
                    else -> 18
                }
            }

            // بررسی سود/زیان تعویض دست (۷ یا تعویض اجباری آل وایلد)
            if (remainingAfterPlay > 0 && (v == UnoCardValue.WILD_FORCED_SWAP ||
                    (v == UnoCardValue.SEVEN && state.config.effectiveSevenZeroRule))
            ) {
                score += if (minOppCount < remainingAfterPlay) {
                    if (isHard) 160 else 110
                } else {
                    if (isHard) -110 else -65
                }
            }

            // آگاهی استراتژیک HARD از چرخش ۰-کارت و خطر حد حذف بی‌رحمی (NO_MERCY)
            if (isHard && remainingAfterPlay > 0 && state.config.mode == UnoMode.NO_MERCY) {
                val mercyLimit = state.config.effectiveMercyLimit
                val nearMercyDanger = botHand.size >= (mercyLimit - 5).coerceAtLeast(10)
                if (nearMercyDanger) {
                    score += if (v == UnoCardValue.DISCARD_ALL) 120 else 0
                }
                if (v == UnoCardValue.ZERO && activeSeats.size >= 2) {
                    // چرخش ساعت‌گرد: دست نفر قبل به ما می‌رسد
                    val prevSeat = nextSeat(activeSeats, botId, state.playDirection, steps = -1)
                    val prevCount = state.handCountsByPlayer[prevSeat] ?: remainingAfterPlay
                    val diff = remainingAfterPlay - prevCount
                    score += when {
                        prevCount >= (mercyLimit - 4).coerceAtLeast(10) -> -180
                        diff >= 3 -> 110 + (diff * 10)
                        diff <= -2 -> -100 + (diff * 10)
                        else -> diff * 12
                    }
                }
            }

            // اولویت کاهش تعداد کارت حریف نزدیک به برد برای سخت‌تر کردن پایان راند
            if (isHard && minOppCount <= 2 && isOffensiveAction && activeSeats.size == 2) {
                score += 45
            }

            // آب کردن کارت‌های پر‌امتیاز زودتر و هم‌راستایی با رنگ فراوان دست
            score += if (isHard) (card.pointValue * 3) / 4 else card.pointValue / 2
            score += (colorFreq[card.color] ?: 0) * if (isHard) 16 else 8

            candidate to score
        }

        if (difficulty == BotDifficulty.EASY && scored.size >= 2) {
            val seed = state.roundIndex * 73856093 xor
                (state.turnCounter * 19349663) xor
                (botId.value.hashCode() * 83492791) xor
                (scored.size * 297121507)
            if (deterministicBucket(seed) < 45) {
                val ordered = scored.sortedBy { it.second }
                return ordered[deterministicHash(seed + 17) % (ordered.size - 1)].first
            }
        }
        return scored.maxByOrNull { it.second }?.first ?: legalCards.first()
    }

    private fun pickTargetOpponent(
        state: UnoMatchState,
        botId: PlayerId,
        cardValue: UnoCardValue,
        activeOpponents: List<PlayerId>
    ): PlayerId {
        if (cardValue == UnoCardValue.WILD_TARGETED_DRAW_TWO ||
            cardValue == UnoCardValue.WILD_FORCED_SWAP ||
            (cardValue == UnoCardValue.SEVEN && state.config.effectiveSevenZeroRule)
        ) {
            return activeOpponents.minByOrNull { state.handCountsByPlayer[it] ?: 99 }
                ?: activeOpponents.first()
        }
        return activeOpponents.firstOrNull { it != botId } ?: activeOpponents.first()
    }

    private fun nextSeat(
        activeSeats: List<PlayerId>,
        fromPlayerId: PlayerId,
        direction: UnoPlayDirection,
        steps: Int = 1
    ): PlayerId? {
        if (activeSeats.isEmpty()) return null
        val idx = activeSeats.indexOf(fromPlayerId)
        if (idx < 0) return activeSeats.firstOrNull()
        val n = activeSeats.size
        val targetIdx = ((idx + direction.step * steps) % n + n) % n
        return activeSeats[targetIdx]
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
