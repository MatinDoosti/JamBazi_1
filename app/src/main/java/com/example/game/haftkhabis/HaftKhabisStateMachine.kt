package com.example.game.haftkhabis

import com.example.core.util.PersianDigits
import com.example.game.carddeck.CardDeckCommitment
import com.example.game.carddeck.CardDeckContext
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * ماشین وضعیت قطعی، خالص و مقاوم در برابر دستکاری برای بازی «هفت خبیث» (Haft Khabis).
 */
class HaftKhabisStateMachine(
    rawConfig: HaftKhabisConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray
) : GameSessionStateMachine<HaftKhabisMatchState, HaftKhabisCommand> {

    override val gameId: String = HaftKhabisConstants.GAME_ID

    private val appliedActionIds = LinkedHashSet<ActionId>()
    private val initialSortedActive: List<PlayerId> = initialParticipants
        .filter { it.isActive }
        .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        .map { it.playerId }

    private val matchId: String = buildMatchId(matchSeed)

    private var _state: HaftKhabisMatchState = HaftKhabisMatchState(
        matchId = matchId,
        config = rawConfig,
        roundIndex = 1,
        phase = HaftKhabisPhase.DEALING_PENDING,
        seatOrder = initialSortedActive,
        activePlayerIds = initialSortedActive.toSet(),
        cumulativePenaltyScores = initialSortedActive.associateWith { 0 },
        standings = computeStandings(initialSortedActive.associateWith { 0 }, initialSortedActive)
    )

    override val state: HaftKhabisMatchState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == HaftKhabisPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: HaftKhabisCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_IDEMPOTENT")
        }

        val outcome = when (command) {
            is HaftKhabisCommand.CommitInitialDeal -> applyCommitInitialDeal(context, command)
            is HaftKhabisCommand.ChooseOpeningSuit -> applyChooseOpeningSuit(command)
            is HaftKhabisCommand.PlayCard -> applyPlayCard(context, command)
            is HaftKhabisCommand.RequestDrawFromPile -> applyRequestDrawFromPile(command)
            is HaftKhabisCommand.PassAfterDraw -> applyPassAfterDraw(command)
            is HaftKhabisCommand.AcceptPendingPenalty -> applyAcceptPendingPenalty(command)
            is HaftKhabisCommand.CallSingleCard -> applyCallSingleCard(command)
            is HaftKhabisCommand.CatchForgotSingleCard -> applyCatchForgotSingleCard(command)
            is HaftKhabisCommand.FulfillSealedDraw -> applyFulfillSealedDraw(command)
            is HaftKhabisCommand.CommitDeckReshuffle -> applyCommitDeckReshuffle(context, command)
            is HaftKhabisCommand.CommitRoundReveal -> applyCommitRoundReveal(context, command)
            is HaftKhabisCommand.AdvanceToNextRound -> applyAdvanceToNextRound(command)
            is HaftKhabisCommand.ExpireTurnTimer -> applyExpireTurnTimer(command)
            is HaftKhabisCommand.CancelRoundDealerUnavailable -> applyCancelDealerUnavailable(command)
        }
        if (outcome is GameTransitionOutcome.Rejected) {
            appliedActionIds.remove(actionId)
        }
        return outcome
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        if (newStatus != ParticipantStatus.LEFT && newStatus != ParticipantStatus.KICKED) {
            return null
        }
        val current = _state
        if (playerId !in current.activePlayerIds) return null

        val remainingActive = current.activePlayerIds - playerId
        val remainingSeats = current.seatOrder.filter { it != playerId }
        val reclaimedSlots = current.handSlotRefsByPlayer[playerId].orEmpty()

        val updatedHands = current.handSlotRefsByPlayer.toMutableMap().apply { remove(playerId) }
        val updatedCounts = current.handCountsByPlayer.toMutableMap().apply { remove(playerId) }
        val updatedDiscard = placeUnderTopDiscard(current.discardPileSlots, reclaimedSlots)

        val dealerBecameUnavailable = current.dealerPlayerId == playerId &&
            current.phase != HaftKhabisPhase.MATCH_FINISHED

        if (remainingSeats.size < HaftKhabisConstants.MIN_PLAYERS &&
            current.phase != HaftKhabisPhase.MATCH_FINISHED
        ) {
            val soleWinner = remainingSeats.firstOrNull()
            val remainingScores = current.cumulativePenaltyScores.filterKeys { it in remainingSeats }
            val standings = computeStandings(remainingScores, remainingSeats)
            _state = current.copy(
                seatOrder = remainingSeats,
                activePlayerIds = remainingActive,
                dealerUnavailable = dealerBecameUnavailable,
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                discardPileSlots = updatedDiscard,
                pendingDrawRequest = null,
                drawnPlayableChoice = null,
                pendingDrawCount = 0,
                eightBonusActiveForPlayerId = null,
                phase = HaftKhabisPhase.MATCH_FINISHED,
                standings = standings,
                completedRounds = if (soleWinner != null) {
                    current.completedRounds + HaftKhabisRoundScoreBreakdown(
                        roundIndex = current.roundIndex,
                        winnerPlayerId = soleWinner,
                        winningCard = null,
                        jackFinishMultiplierApplied = false,
                        opponentPenaltyPoints = emptyMap(),
                        revealedRemainingHands = emptyMap(),
                        finishReasonFa = "خروج سایر بازیکنان از اتاق"
                    )
                } else {
                    current.completedRounds
                },
                lastActionBannerFa = "تعداد بازیکنان فعال کمتر از حد نصاب شد و مسابقه پایان یافت."
            )
            return GameTransitionOutcome.Applied("HK_MATCH_ENDED_INSUFFICIENT_PLAYERS")
        }

        val nextTurn = if (current.currentTurnPlayerId == playerId) {
            nextSeatAfterRemoval(current.seatOrder, remainingSeats, playerId, current.playDirection)
        } else {
            current.currentTurnPlayerId
        }
        val clearedDrawReq = if (current.pendingDrawRequest?.targetPlayerId == playerId) {
            null
        } else {
            current.pendingDrawRequest
        }
        val clearedChoice = if (current.drawnPlayableChoice?.playerId == playerId) {
            null
        } else {
            current.drawnPlayableChoice
        }
        val clearedEight = if (current.eightBonusActiveForPlayerId == playerId) {
            null
        } else {
            current.eightBonusActiveForPlayerId
        }

        _state = current.copy(
            seatOrder = remainingSeats,
            activePlayerIds = remainingActive,
            dealerUnavailable = dealerBecameUnavailable,
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            discardPileSlots = updatedDiscard,
            currentTurnPlayerId = nextTurn,
            pendingDrawRequest = clearedDrawReq,
            drawnPlayableChoice = clearedChoice,
            eightBonusActiveForPlayerId = clearedEight,
            singleCardCalledPlayers = current.singleCardCalledPlayers - playerId,
            singleCardVulnerablePlayerId = if (current.singleCardVulnerablePlayerId == playerId) {
                null
            } else {
                current.singleCardVulnerablePlayerId
            },
            lastActionBannerFa = "یک بازیکن از بازی خارج شد و کارت‌هایش زیر دسته دورریز بازگشت."
        )
        return GameTransitionOutcome.Applied("HK_PLAYER_REMOVED_CLEANLY")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == HaftKhabisPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("HK_ALREADY_FINISHED")
        }
        _state = current.copy(
            phase = HaftKhabisPhase.MATCH_FINISHED,
            pendingDrawRequest = null,
            drawnPlayableChoice = null,
            eightBonusActiveForPlayerId = null,
            standings = computeStandings(current.cumulativePenaltyScores, current.seatOrder),
            lastActionBannerFa = "مسابقه با رأی بازیکنان زودتر به پایان رسید."
        )
        return GameTransitionOutcome.Applied("HK_EARLY_TERMINATION")
    }

    // -------------------------------------------------------------------------
    // Command Handlers
    // -------------------------------------------------------------------------

    private fun applyCommitInitialDeal(
        context: GameSessionContext,
        cmd: HaftKhabisCommand.CommitInitialDeal
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.DEALING_PENDING) {
            return GameTransitionOutcome.Rejected("HK_NOT_DEALING_PENDING")
        }
        if (cmd.roundIndex != current.roundIndex) {
            return GameTransitionOutcome.Rejected("HK_ROUND_MISMATCH")
        }
        if (cmd.seatOrder.size < HaftKhabisConstants.MIN_PLAYERS ||
            cmd.seatOrder.toSet() != current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("HK_SEAT_ORDER_MISMATCH")
        }
        if (cmd.dealerPlayerId !in current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("HK_INVALID_DEALER")
        }
        if (cmd.slotCommitments.isEmpty() || cmd.dealerSealedDeckEnvelope.isEmpty()) {
            return GameTransitionOutcome.Rejected("HK_EMPTY_COMMITMENTS")
        }
        if (cmd.sealedInitialHandsByPlayer.keys != current.activePlayerIds ||
            cmd.initialHandSlotsByPlayer.keys != current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("HK_HAND_MAP_MISMATCH")
        }

        val expectedCommitment = cmd.slotCommitments.getOrNull(cmd.openingCardEntry.slotIndex)
            ?: return GameTransitionOutcome.Rejected("HK_OPENING_SLOT_OOB")
        val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, cmd.roundIndex)
        if (!CardDeckCommitment.verifySlotCommitment(
                expectedHash = expectedCommitment,
                context = deckCtx,
                deckEpoch = cmd.openingCardEntry.deckEpoch,
                slotIndex = cmd.openingCardEntry.slotIndex,
                cardCode = cmd.openingCardEntry.cardCode,
                salt = cmd.openingCardEntry.salt
            )
        ) {
            return GameTransitionOutcome.Rejected("HK_OPENING_COMMITMENT_INVALID")
        }

        val openingCard = runCatching {
            StandardPlayingCard.fromCode(cmd.openingCardEntry.cardCode)
        }.getOrNull() ?: return GameTransitionOutcome.Rejected("HK_INVALID_OPENING_CARD")

        val handCounts = cmd.initialHandSlotsByPlayer.mapValues { it.value.size }
        val epoch = HaftKhabisEpochState(
            deckEpoch = 1,
            slotCommitments = cmd.slotCommitments,
            fullDeckCommitmentHash = cmd.fullDeckCommitmentHash,
            dealerSealedDeckEnvelope = cmd.dealerSealedDeckEnvelope,
            totalSlots = cmd.slotCommitments.size,
            nextDrawCursor = cmd.initialDrawCursor
        )

        var direction = HaftKhabisPlayDirection.CLOCKWISE
        var pendingDraw = 0
        var nextPhase = HaftKhabisPhase.PLAYING
        var firstTurn = cmd.seatOrder.first()
        var activeSuit: PlayingSuit? = openingCard.suit
        var banner = "راند ${current.roundIndex} آغاز شد — کارت رویی: ${openingCard.displayTitleFa()}."

        when (openingCard.rank) {
            PlayingRank.JACK -> {
                nextPhase = HaftKhabisPhase.OPENING_SUIT_PICK
                activeSuit = null
                banner = "کارت آغازین سرباز است! بازیکن اول باید خال فعال را انتخاب کند."
            }
            PlayingRank.SEVEN -> {
                pendingDraw = 2
                banner = "کارت آغازین ۷ خبیث است (+۲ کارت روی زمین)!"
            }
            PlayingRank.ACE -> {
                firstTurn = nextSeat(cmd.seatOrder, firstTurn, direction, 1)
                banner = "کارت آغازین آس بود — نفر اول پرش شد."
            }
            PlayingRank.TEN -> {
                direction = HaftKhabisPlayDirection.COUNTER_CLOCKWISE
                firstTurn = cmd.seatOrder.last()
                banner = "کارت آغازین ۱۰ بود — جهت بازی برعکس شد!"
            }
            else -> Unit
        }

        _state = current.copy(
            phase = nextPhase,
            seatOrder = cmd.seatOrder,
            dealerPlayerId = cmd.dealerPlayerId,
            dealerUnavailable = false,
            currentEpoch = epoch,
            sealedInitialHandsByPlayer = cmd.sealedInitialHandsByPlayer,
            handSlotRefsByPlayer = cmd.initialHandSlotsByPlayer,
            handCountsByPlayer = handCounts,
            discardPileSlots = listOf(cmd.openingCardEntry.slotRef),
            topDiscardCard = openingCard,
            activeSuit = activeSuit,
            playDirection = direction,
            currentTurnPlayerId = firstTurn,
            turnCounter = 1,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            pendingDrawCount = pendingDraw,
            eightBonusActiveForPlayerId = null,
            pendingDrawRequest = null,
            drawnPlayableChoice = null,
            singleCardCalledPlayers = emptySet(),
            singleCardVulnerablePlayerId = null,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = banner
        )
        return GameTransitionOutcome.Applied("HK_DEAL_COMMITTED")
    }

    private fun applyChooseOpeningSuit(
        cmd: HaftKhabisCommand.ChooseOpeningSuit
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.OPENING_SUIT_PICK) {
            return GameTransitionOutcome.Rejected("HK_NOT_OPENING_SUIT_PICK")
        }
        if (cmd.playerId != current.currentTurnPlayerId) {
            return GameTransitionOutcome.Rejected("HK_NOT_PLAYERS_TURN")
        }
        _state = current.copy(
            phase = HaftKhabisPhase.PLAYING,
            activeSuit = cmd.chosenSuit,
            turnCounter = current.turnCounter + 1,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "خال فعال آغازین «${cmd.chosenSuit.titleFa} ${cmd.chosenSuit.symbol}» انتخاب شد."
        )
        return GameTransitionOutcome.Applied("HK_OPENING_SUIT_CHOSEN")
    }

    private fun applyPlayCard(
        context: GameSessionContext,
        cmd: HaftKhabisCommand.PlayCard
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("HK_NOT_PLAYING")
        }
        if (cmd.playerId != current.currentTurnPlayerId) {
            return GameTransitionOutcome.Rejected("HK_NOT_PLAYERS_TURN")
        }
        if (current.pendingDrawRequest != null) {
            return GameTransitionOutcome.Rejected("HK_DRAW_IN_PROGRESS")
        }

        val drawnChoice = current.drawnPlayableChoice
        if (drawnChoice != null &&
            (drawnChoice.playerId != cmd.playerId || drawnChoice.drawnSlotRef != cmd.entry.slotRef)
        ) {
            return GameTransitionOutcome.Rejected("HK_MUST_PLAY_OR_PASS_DRAWN_CARD")
        }

        val hand = current.handSlotRefsByPlayer[cmd.playerId].orEmpty()
        if (cmd.entry.slotRef !in hand) {
            return GameTransitionOutcome.Rejected("HK_SLOT_NOT_IN_PLAYER_HAND")
        }

        val expectedCommitment = current.slotCommitmentFor(cmd.entry.slotRef)
            ?: return GameTransitionOutcome.Rejected("HK_UNKNOWN_SLOT_COMMITMENT")
        val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, current.roundIndex)
        if (!CardDeckCommitment.verifySlotCommitment(
                expectedHash = expectedCommitment,
                context = deckCtx,
                deckEpoch = cmd.entry.deckEpoch,
                slotIndex = cmd.entry.slotIndex,
                cardCode = cmd.entry.cardCode,
                salt = cmd.entry.salt
            )
        ) {
            return GameTransitionOutcome.Rejected("HK_FORGED_CARD_COMMITMENT")
        }

        val card = runCatching {
            StandardPlayingCard.fromCode(cmd.entry.cardCode)
        }.getOrNull() ?: return GameTransitionOutcome.Rejected("HK_INVALID_CARD_CODE")

        if (!current.isCardPlayable(card)) {
            return GameTransitionOutcome.Rejected("HK_ILLEGAL_CARD_PLAY")
        }

        val remainingSlots = hand - cmd.entry.slotRef
        val isRoundWinningCard = remainingSlots.isEmpty()

        if (!isRoundWinningCard && card.rank == PlayingRank.JACK && cmd.chosenWildSuit == null) {
            return GameTransitionOutcome.Rejected("HK_MISSING_WILD_SUIT")
        }

        val twoAppliesPenalty = card.rank == PlayingRank.TWO && current.config.enableTwoTargetPenalty
        if (!isRoundWinningCard && twoAppliesPenalty) {
            val target = cmd.penaltyTargetPlayerId
            if (target == null || target == cmd.playerId || target !in current.activePlayerIds) {
                return GameTransitionOutcome.Rejected("HK_INVALID_TWO_PENALTY_TARGET")
            }
        }

        val updatedHands = current.handSlotRefsByPlayer.toMutableMap()
        updatedHands[cmd.playerId] = remainingSlots
        val updatedCounts = current.handCountsByPlayer.toMutableMap()
        updatedCounts[cmd.playerId] = remainingSlots.size
        val updatedDiscard = current.discardPileSlots + cmd.entry.slotRef

        val updatedSingleCalled = if (remainingSlots.size == 1) {
            current.singleCardCalledPlayers
        } else {
            current.singleCardCalledPlayers - cmd.playerId
        }
        val newVulnerablePlayer = if (
            remainingSlots.size == 1 &&
            current.config.enforceSingleCardCallout &&
            cmd.playerId !in updatedSingleCalled
        ) {
            cmd.playerId
        } else {
            null
        }

        if (isRoundWinningCard) {
            val resolvedSuit = cmd.chosenWildSuit ?: card.suit
            val jackMultBanner = if (card.rank == PlayingRank.JACK) {
                " — پایان با سرباز (امتیاز منفی رقبا ۲×)!"
            } else {
                ""
            }
            _state = current.copy(
                phase = HaftKhabisPhase.ROUND_REVEAL_PENDING,
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                discardPileSlots = updatedDiscard,
                topDiscardCard = card,
                activeSuit = resolvedSuit,
                pendingDrawCount = 0,
                eightBonusActiveForPlayerId = null,
                pendingDrawRequest = null,
                drawnPlayableChoice = null,
                singleCardCalledPlayers = updatedSingleCalled - cmd.playerId,
                singleCardVulnerablePlayerId = null,
                pendingRoundWinnerId = cmd.playerId,
                pendingWinningCard = card,
                turnCounter = current.turnCounter + 1,
                lastEventLogicalMs = cmd.nowLogicalMs,
                lastActionBannerFa = "برنده راند ${current.roundIndex} با ${card.displayTitleFa()}$jackMultBanner"
            )
            return GameTransitionOutcome.Applied("HK_ROUND_WON_BY_EMPTY_HAND")
        }

        var nextDirection = current.playDirection
        var nextSuit = card.suit
        var nextPendingDraw = current.pendingDrawCount
        var nextTurn: PlayerId
        var nextEightBonus: PlayerId? = null
        var nextDrawReq: HaftKhabisPendingDrawRequest? = null
        var nextDrawSeq = current.nextDrawSeq
        var banner = "${card.displayTitleFa()} بازی شد."

        when (card.rank) {
            PlayingRank.SEVEN -> {
                nextPendingDraw += 2
                nextTurn = nextSeat(current.seatOrder, cmd.playerId, nextDirection, 1)
                banner = "۷ خبیث! جریمه انباشتی به +${PersianDigits.format(nextPendingDraw)} کارت رسید."
            }
            PlayingRank.ACE -> {
                nextTurn = if (current.seatOrder.size == 2) {
                    cmd.playerId
                } else {
                    nextSeat(current.seatOrder, cmd.playerId, nextDirection, 2)
                }
                banner = "آس (پرش)! بازیکن بعدی جا افتاد."
            }
            PlayingRank.TEN -> {
                nextDirection = current.playDirection.flipped()
                nextTurn = if (current.seatOrder.size == 2) {
                    cmd.playerId
                } else {
                    nextSeat(current.seatOrder, cmd.playerId, nextDirection, 1)
                }
                banner = "کارت ۱۰ — جهت چرخش به ${nextDirection.titleFa} تغییر کرد!"
            }
            PlayingRank.JACK -> {
                nextSuit = cmd.chosenWildSuit!!
                nextTurn = nextSeat(current.seatOrder, cmd.playerId, nextDirection, 1)
                banner = "سرباز! خال فعال به «${nextSuit.titleFa} ${nextSuit.symbol}» تغییر یافت."
            }
            PlayingRank.EIGHT -> {
                if (current.config.enableEightExtraTurn) {
                    nextTurn = cmd.playerId
                    nextEightBonus = cmd.playerId
                    banner = "کارت ۸ جایزه! بازیکن یک نوبت اضافه گرفت."
                } else {
                    nextTurn = nextSeat(current.seatOrder, cmd.playerId, nextDirection, 1)
                }
            }
            PlayingRank.TWO -> {
                nextTurn = nextSeat(current.seatOrder, cmd.playerId, nextDirection, 1)
                if (twoAppliesPenalty) {
                    val target = cmd.penaltyTargetPlayerId!!
                    nextDrawReq = HaftKhabisPendingDrawRequest(
                        drawSeq = nextDrawSeq,
                        targetPlayerId = target,
                        count = 1,
                        reason = HaftKhabisDrawReason.TARGET_TWO_PENALTY
                    )
                    nextDrawSeq += 1
                    banner = "کارت ۲ خبیث! +۱ کارت جریمه برای حریف انتخاب‌شده ارسال می‌شود."
                }
            }
            else -> {
                nextTurn = nextSeat(current.seatOrder, cmd.playerId, nextDirection, 1)
            }
        }

        _state = current.copy(
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            discardPileSlots = updatedDiscard,
            topDiscardCard = card,
            activeSuit = nextSuit,
            playDirection = nextDirection,
            currentTurnPlayerId = nextTurn,
            turnCounter = current.turnCounter + 1,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            pendingDrawCount = nextPendingDraw,
            eightBonusActiveForPlayerId = nextEightBonus,
            pendingDrawRequest = nextDrawReq,
            nextDrawSeq = nextDrawSeq,
            drawnPlayableChoice = null,
            singleCardCalledPlayers = updatedSingleCalled,
            singleCardVulnerablePlayerId = newVulnerablePlayer,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = banner
        )
        return GameTransitionOutcome.Applied("HK_CARD_PLAYED:${card.toCode()}")
    }

    private fun applyRequestDrawFromPile(
        cmd: HaftKhabisCommand.RequestDrawFromPile
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("HK_NOT_PLAYING")
        }
        if (cmd.playerId != current.currentTurnPlayerId) {
            return GameTransitionOutcome.Rejected("HK_NOT_PLAYERS_TURN")
        }
        if (current.pendingDrawCount > 0) {
            return GameTransitionOutcome.Rejected("HK_MUST_ACCEPT_OR_STACK_SEVEN")
        }
        if (current.pendingDrawRequest != null) {
            return GameTransitionOutcome.Rejected("HK_DRAW_ALREADY_PENDING")
        }
        if (current.drawnPlayableChoice != null) {
            return GameTransitionOutcome.Rejected("HK_DRAWN_CARD_CHOICE_PENDING")
        }
        if (current.totalCardPoolForReshuffle() < 1) {
            // اگر هیچ کارتی در دسته و دورریز برای کشیدن نمانده، نوبت به‌صورت ایمن رد می‌شود
            val nextTurn = nextSeat(current.seatOrder, cmd.playerId, current.playDirection, 1)
            _state = current.copy(
                currentTurnPlayerId = nextTurn,
                eightBonusActiveForPlayerId = null,
                turnCounter = current.turnCounter + 1,
                turnStartedAtLogicalMs = cmd.nowLogicalMs,
                lastEventLogicalMs = cmd.nowLogicalMs,
                lastActionBannerFa = "کارتی در دسته باقی نمانده است؛ نوبت به نفر بعدی منتقل شد."
            )
            return GameTransitionOutcome.Applied("HK_EMPTY_DECK_PASS")
        }

        _state = current.copy(
            pendingDrawRequest = HaftKhabisPendingDrawRequest(
                drawSeq = current.nextDrawSeq,
                targetPlayerId = cmd.playerId,
                count = 1,
                reason = HaftKhabisDrawReason.VOLUNTARY_DRAW
            ),
            nextDrawSeq = current.nextDrawSeq + 1,
            eightBonusActiveForPlayerId = null,
            singleCardVulnerablePlayerId = null,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "درخواست کشیدن ۱ کارت محرمانه ثبت شد..."
        )
        return GameTransitionOutcome.Applied("HK_DRAW_REQUESTED")
    }

    private fun applyPassAfterDraw(cmd: HaftKhabisCommand.PassAfterDraw): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("HK_NOT_PLAYING")
        }
        val choice = current.drawnPlayableChoice
            ?: return GameTransitionOutcome.Rejected("HK_NO_DRAWN_CHOICE")
        if (cmd.playerId != current.currentTurnPlayerId || choice.playerId != cmd.playerId) {
            return GameTransitionOutcome.Rejected("HK_NOT_PLAYERS_TURN")
        }
        val nextTurn = nextSeat(current.seatOrder, cmd.playerId, current.playDirection, 1)
        _state = current.copy(
            drawnPlayableChoice = null,
            eightBonusActiveForPlayerId = null,
            currentTurnPlayerId = nextTurn,
            turnCounter = current.turnCounter + 1,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "بازیکن پس از کشیدن کارت نوبت را رد کرد."
        )
        return GameTransitionOutcome.Applied("HK_PASSED_AFTER_DRAW")
    }

    private fun applyAcceptPendingPenalty(
        cmd: HaftKhabisCommand.AcceptPendingPenalty
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("HK_NOT_PLAYING")
        }
        if (cmd.playerId != current.currentTurnPlayerId) {
            return GameTransitionOutcome.Rejected("HK_NOT_PLAYERS_TURN")
        }
        if (current.pendingDrawCount <= 0) {
            return GameTransitionOutcome.Rejected("HK_NO_PENDING_PENALTY")
        }
        if (current.pendingDrawRequest != null) {
            return GameTransitionOutcome.Rejected("HK_DRAW_ALREADY_PENDING")
        }

        val countToDraw = current.pendingDrawCount.coerceAtMost(current.totalCardPoolForReshuffle())
        if (countToDraw <= 0) {
            val nextTurn = nextSeat(current.seatOrder, cmd.playerId, current.playDirection, 1)
            _state = current.copy(
                pendingDrawCount = 0,
                eightBonusActiveForPlayerId = null,
                currentTurnPlayerId = nextTurn,
                turnCounter = current.turnCounter + 1,
                turnStartedAtLogicalMs = cmd.nowLogicalMs,
                lastEventLogicalMs = cmd.nowLogicalMs,
                lastActionBannerFa = "کارتی برای کشیدن جریمه باقی نمانده است؛ نوبت گذشت."
            )
            return GameTransitionOutcome.Applied("HK_PENALTY_EMPTY_DECK_PASS")
        }

        _state = current.copy(
            pendingDrawCount = 0,
            eightBonusActiveForPlayerId = null,
            singleCardVulnerablePlayerId = null,
            pendingDrawRequest = HaftKhabisPendingDrawRequest(
                drawSeq = current.nextDrawSeq,
                targetPlayerId = cmd.playerId,
                count = countToDraw,
                reason = HaftKhabisDrawReason.PENALTY_SEVEN_STACK
            ),
            nextDrawSeq = current.nextDrawSeq + 1,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "جریمه +${PersianDigits.format(countToDraw)} کارت پذیرفته شد؛ ارسال بسته رمزنگاری..."
        )
        return GameTransitionOutcome.Applied("HK_PENALTY_ACCEPTED:$countToDraw")
    }

    private fun applyCallSingleCard(cmd: HaftKhabisCommand.CallSingleCard): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.PLAYING || cmd.playerId !in current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("HK_INVALID_CALL_SINGLE_CARD")
        }
        val handCount = current.handCountsByPlayer[cmd.playerId] ?: 0
        if (handCount > 2) {
            return GameTransitionOutcome.Rejected("HK_TOO_MANY_CARDS_FOR_SINGLE_CALL")
        }
        _state = current.copy(
            singleCardCalledPlayers = current.singleCardCalledPlayers + cmd.playerId,
            singleCardVulnerablePlayerId = if (current.singleCardVulnerablePlayerId == cmd.playerId) {
                null
            } else {
                current.singleCardVulnerablePlayerId
            },
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "اعلام «تک کارت!» ثبت شد."
        )
        return GameTransitionOutcome.Applied("HK_SINGLE_CARD_CALLED")
    }

    private fun applyCatchForgotSingleCard(
        cmd: HaftKhabisCommand.CatchForgotSingleCard
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.PLAYING || !current.config.enforceSingleCardCallout) {
            return GameTransitionOutcome.Rejected("HK_CATCH_DISABLED")
        }
        if (cmd.catcherPlayerId !in current.activePlayerIds ||
            cmd.targetPlayerId == cmd.catcherPlayerId ||
            current.pendingDrawRequest != null
        ) {
            return GameTransitionOutcome.Rejected("HK_INVALID_CATCHER")
        }
        if (cmd.targetPlayerId != current.singleCardVulnerablePlayerId ||
            (current.handCountsByPlayer[cmd.targetPlayerId] ?: 0) != 1 ||
            cmd.targetPlayerId in current.singleCardCalledPlayers
        ) {
            return GameTransitionOutcome.Rejected("HK_TARGET_NOT_VULNERABLE")
        }
        if (current.totalCardPoolForReshuffle() < 1) {
            _state = current.copy(
                singleCardVulnerablePlayerId = null,
                lastEventLogicalMs = cmd.nowLogicalMs,
                lastActionBannerFa = "مچ‌گیری ثبت شد اما کارتی در دسته برای جریمه باقی نمانده است."
            )
            return GameTransitionOutcome.Applied("HK_CATCH_NO_CARDS_LEFT")
        }

        _state = current.copy(
            singleCardVulnerablePlayerId = null,
            pendingDrawRequest = HaftKhabisPendingDrawRequest(
                drawSeq = current.nextDrawSeq,
                targetPlayerId = cmd.targetPlayerId,
                count = 1,
                reason = HaftKhabisDrawReason.FORGOT_SINGLE_CARD
            ),
            nextDrawSeq = current.nextDrawSeq + 1,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "مچ‌گیری موفق! بازیکن بدون اعلام «تک کارت!» ۱ کارت جریمه می‌شود."
        )
        return GameTransitionOutcome.Applied("HK_CAUGHT_FORGOT_SINGLE_CARD")
    }

    private fun applyFulfillSealedDraw(cmd: HaftKhabisCommand.FulfillSealedDraw): GameTransitionOutcome {
        val current = _state
        val req = current.pendingDrawRequest
            ?: return GameTransitionOutcome.Rejected("HK_NO_PENDING_DRAW_REQUEST")
        val epoch = current.currentEpoch
            ?: return GameTransitionOutcome.Rejected("HK_NO_ACTIVE_EPOCH")

        if (cmd.drawSeq != req.drawSeq || cmd.targetPlayerId != req.targetPlayerId) {
            return GameTransitionOutcome.Rejected("HK_DRAW_REQUEST_MISMATCH")
        }
        if (cmd.slotRefs.size != req.count || cmd.sealedHandCiphertext.isEmpty()) {
            return GameTransitionOutcome.Rejected("HK_DRAW_COUNT_OR_CIPHER_INVALID")
        }
        val expectedSlots = (epoch.nextDrawCursor until epoch.nextDrawCursor + req.count).map { idx ->
            DeckSlotRef(epoch.deckEpoch, idx)
        }
        if (cmd.slotRefs != expectedSlots) {
            return GameTransitionOutcome.Rejected("HK_DRAW_SLOTS_NOT_SEQUENTIAL")
        }

        val updatedHands = current.handSlotRefsByPlayer.toMutableMap()
        val newTargetHand = updatedHands[req.targetPlayerId].orEmpty() + cmd.slotRefs
        updatedHands[req.targetPlayerId] = newTargetHand

        val updatedCounts = current.handCountsByPlayer.toMutableMap()
        updatedCounts[req.targetPlayerId] = newTargetHand.size

        val updatedEpoch = epoch.copy(nextDrawCursor = epoch.nextDrawCursor + req.count)
        val delivery = HaftKhabisSealedDrawDelivery(
            drawSeq = cmd.drawSeq,
            targetPlayerId = req.targetPlayerId,
            slotRefs = cmd.slotRefs,
            sealedHandCiphertext = cmd.sealedHandCiphertext
        )

        var nextTurn = current.currentTurnPlayerId
        var nextTurnCounter = current.turnCounter
        var nextChoice: HaftKhabisDrawnCardChoice? = null
        var banner = "${PersianDigits.format(req.count)} کارت با رمزنگاری امن به بازیکن تحویل شد."

        when (req.reason) {
            HaftKhabisDrawReason.VOLUNTARY_DRAW -> {
                nextChoice = HaftKhabisDrawnCardChoice(
                    playerId = req.targetPlayerId,
                    drawnSlotRef = cmd.slotRefs.single()
                )
                banner = "کارت کشیده‌شده رمزگشایی شد — می‌توانید در صورت مجاز بودن بازی کنید یا نوبت را رد کنید."
            }
            HaftKhabisDrawReason.PENALTY_SEVEN_STACK -> {
                nextTurn = nextSeat(current.seatOrder, req.targetPlayerId, current.playDirection, 1)
                nextTurnCounter += 1
                banner = "جریمه +${PersianDigits.format(req.count)} کارت تحویل شد و نوبت به بازیکن بعدی رسید."
            }
            HaftKhabisDrawReason.TARGET_TWO_PENALTY -> {
                // نوبت از پیش هنگام بازی کردن کارت ۲ به نفر بعد منتقل شده است.
                banner = "جریمه +۱ کارت هدفمند (کارت ۲) تحویل داده شد."
            }
            HaftKhabisDrawReason.FORGOT_SINGLE_CARD -> {
                banner = "جریمه +۱ کارت فراموشی «تک کارت!» تحویل داده شد."
            }
        }

        val updatedVulnerable = if (req.targetPlayerId == current.singleCardVulnerablePlayerId) {
            null
        } else {
            current.singleCardVulnerablePlayerId
        }

        _state = current.copy(
            currentEpoch = updatedEpoch,
            drawDeliveries = current.drawDeliveries + delivery,
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            pendingDrawRequest = null,
            drawnPlayableChoice = nextChoice,
            currentTurnPlayerId = nextTurn,
            turnCounter = nextTurnCounter,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            singleCardCalledPlayers = current.singleCardCalledPlayers - req.targetPlayerId,
            singleCardVulnerablePlayerId = updatedVulnerable,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = banner
        )
        return GameTransitionOutcome.Applied("HK_DRAW_FULFILLED:${req.drawSeq}")
    }

    private fun applyCommitDeckReshuffle(
        context: GameSessionContext,
        cmd: HaftKhabisCommand.CommitDeckReshuffle
    ): GameTransitionOutcome {
        val current = _state
        val oldEpoch = current.currentEpoch
            ?: return GameTransitionOutcome.Rejected("HK_NO_EPOCH_TO_RESHUFFLE")
        if (current.dealerPlayerId == null ||
            current.dealerUnavailable ||
            current.dealerPlayerId !in current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("HK_DEALER_UNAVAILABLE")
        }
        if (cmd.newDeckEpoch != oldEpoch.deckEpoch + 1) {
            return GameTransitionOutcome.Rejected("HK_RESHUFFLE_EPOCH_MISMATCH")
        }
        if (cmd.slotCommitments.isEmpty() || cmd.dealerSealedDeckEnvelope.isEmpty()) {
            return GameTransitionOutcome.Rejected("HK_EMPTY_RESHUFFLE")
        }
        val expectedRecycled = if (current.discardPileSlots.size > 1) {
            current.discardPileSlots.dropLast(1)
        } else {
            emptyList()
        }
        if (cmd.recycledDiscardSlots != expectedRecycled) {
            return GameTransitionOutcome.Rejected("HK_RECYCLED_DISCARD_MISMATCH")
        }
        val unconsumedCount = (oldEpoch.totalSlots - oldEpoch.nextDrawCursor).coerceAtLeast(0)
        val expectedSize = if (unconsumedCount + expectedRecycled.size > 0) {
            unconsumedCount + expectedRecycled.size
        } else {
            StandardPlayingCard.standardDeck52Codes().size
        }
        if (cmd.slotCommitments.size != expectedSize) {
            return GameTransitionOutcome.Rejected("HK_RESHUFFLE_SIZE_MISMATCH")
        }
        if (cmd.slotCommitments.any { it.size != HiddenStateCommitment.HASH_SIZE_BYTES } ||
            cmd.fullDeckCommitmentHash.size != HiddenStateCommitment.HASH_SIZE_BYTES
        ) {
            return GameTransitionOutcome.Rejected("HK_RESHUFFLE_HASH_INVALID")
        }
        check(context.roomId.value.isNotEmpty())
        val newHistory = current.historicalEpochs.toMutableMap()
        newHistory[oldEpoch.deckEpoch] = oldEpoch
        val newEpochState = HaftKhabisEpochState(
            deckEpoch = cmd.newDeckEpoch,
            slotCommitments = cmd.slotCommitments,
            fullDeckCommitmentHash = cmd.fullDeckCommitmentHash,
            dealerSealedDeckEnvelope = cmd.dealerSealedDeckEnvelope,
            totalSlots = cmd.slotCommitments.size,
            nextDrawCursor = 0
        )
        val retainedTop = current.discardPileSlots.lastOrNull()?.let { listOf(it) } ?: emptyList()
        _state = current.copy(
            currentEpoch = newEpochState,
            historicalEpochs = newHistory,
            discardPileSlots = retainedTop,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "کارت‌های دورریز بُر خوردند و دسته تازه آماده شد."
        )
        return GameTransitionOutcome.Applied("HK_DECK_RESHUFFLED")
    }

    private fun applyCommitRoundReveal(
        context: GameSessionContext,
        cmd: HaftKhabisCommand.CommitRoundReveal
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.ROUND_REVEAL_PENDING || cmd.roundIndex != current.roundIndex) {
            return GameTransitionOutcome.Rejected("HK_NOT_AWAITING_ROUND_REVEAL")
        }
        val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, current.roundIndex)
        val expectedRemainingPlayers = current.handSlotRefsByPlayer
            .filter { (pid, refs) -> refs.isNotEmpty() && pid != current.pendingRoundWinnerId }
            .keys
        if (cmd.remainingHandsByPlayer.keys != expectedRemainingPlayers) {
            return GameTransitionOutcome.Rejected("HK_REVEAL_PLAYERS_MISMATCH")
        }

        val jackMultiplier = current.pendingWinningCard?.rank == PlayingRank.JACK
        val multiplier = if (jackMultiplier) 2 else 1

        val revealedCardsByPlayer = LinkedHashMap<PlayerId, List<StandardPlayingCard>>()
        val roundPenaltyByPlayer = LinkedHashMap<PlayerId, Int>()

        for ((pid, entries) in cmd.remainingHandsByPlayer) {
            val expectedSlots = current.handSlotRefsByPlayer[pid].orEmpty()
            if (entries.map { it.slotRef }.toSet() != expectedSlots.toSet() || entries.size != expectedSlots.size) {
                return GameTransitionOutcome.Rejected("HK_REVEAL_SLOT_SET_MISMATCH")
            }
            val cards = ArrayList<StandardPlayingCard>(entries.size)
            var baseSum = 0
            for (entry in entries) {
                val expectedHash = current.slotCommitmentFor(entry.slotRef)
                    ?: return GameTransitionOutcome.Rejected("HK_UNKNOWN_REVEAL_SLOT")
                if (!CardDeckCommitment.verifySlotCommitment(
                        expectedHash = expectedHash,
                        context = deckCtx,
                        deckEpoch = entry.deckEpoch,
                        slotIndex = entry.slotIndex,
                        cardCode = entry.cardCode,
                        salt = entry.salt
                    )
                ) {
                    return GameTransitionOutcome.Rejected("HK_FORGED_REVEAL_COMMITMENT")
                }
                val card = StandardPlayingCard.fromCode(entry.cardCode)
                cards += card
                baseSum += HaftKhabisMatchState.cardPenaltyPoints(card)
            }
            revealedCardsByPlayer[pid] = cards
            roundPenaltyByPlayer[pid] = baseSum * multiplier
        }

        val winnerId = current.pendingRoundWinnerId
        val newCumulativeScores = current.cumulativePenaltyScores.toMutableMap()
        for ((pid, pts) in roundPenaltyByPlayer) {
            newCumulativeScores[pid] = (newCumulativeScores[pid] ?: 0) + pts
        }
        val anyReachedLimit = current.config.isMultiRound &&
            newCumulativeScores.values.any { it >= current.config.penaltyLimit }
        val matchFinished = !current.config.isMultiRound || anyReachedLimit

        val finishReason = buildString {
            append("تکمیل راند ${current.roundIndex}")
            if (jackMultiplier) {
                append(" — پایان با سرباز (امتیاز منفی ۲×)")
            } else {
                append(" با تخلیه کامل دست برنده")
            }
        }
        val breakdown = HaftKhabisRoundScoreBreakdown(
            roundIndex = current.roundIndex,
            winnerPlayerId = winnerId,
            winningCard = current.pendingWinningCard,
            jackFinishMultiplierApplied = jackMultiplier,
            opponentPenaltyPoints = roundPenaltyByPlayer,
            revealedRemainingHands = revealedCardsByPlayer,
            finishReasonFa = finishReason
        )
        val standings = computeStandings(newCumulativeScores, current.seatOrder)

        _state = current.copy(
            phase = if (matchFinished) HaftKhabisPhase.MATCH_FINISHED else HaftKhabisPhase.ROUND_RESULTS,
            cumulativePenaltyScores = newCumulativeScores,
            completedRounds = current.completedRounds + breakdown,
            standings = standings,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = if (matchFinished) {
                "مسابقه «هفت خبیث» با تعیین کمترین امتیاز منفی به پایان رسید!"
            } else {
                "راند ${current.roundIndex} پایان یافت — آماده راند بعدی."
            }
        )
        return GameTransitionOutcome.Applied("HK_ROUND_REVEALED")
    }

    private fun applyAdvanceToNextRound(cmd: HaftKhabisCommand.AdvanceToNextRound): GameTransitionOutcome {
        val current = _state
        if (current.phase != HaftKhabisPhase.ROUND_RESULTS || cmd.completedRoundIndex != current.roundIndex) {
            return GameTransitionOutcome.Rejected("HK_NOT_IN_ROUND_RESULTS")
        }
        val nextRound = current.roundIndex + 1
        val rotatedSeats = if (current.seatOrder.size > 1) {
            current.seatOrder.drop(1) + current.seatOrder.first()
        } else {
            current.seatOrder
        }
        _state = current.copy(
            roundIndex = nextRound,
            phase = HaftKhabisPhase.DEALING_PENDING,
            seatOrder = rotatedSeats,
            currentEpoch = null,
            historicalEpochs = emptyMap(),
            sealedInitialHandsByPlayer = emptyMap(),
            drawDeliveries = emptyList(),
            handSlotRefsByPlayer = emptyMap(),
            handCountsByPlayer = emptyMap(),
            discardPileSlots = emptyList(),
            topDiscardCard = null,
            activeSuit = null,
            playDirection = HaftKhabisPlayDirection.CLOCKWISE,
            currentTurnPlayerId = null,
            pendingDrawCount = 0,
            eightBonusActiveForPlayerId = null,
            pendingDrawRequest = null,
            drawnPlayableChoice = null,
            singleCardCalledPlayers = emptySet(),
            singleCardVulnerablePlayerId = null,
            pendingRoundWinnerId = null,
            pendingWinningCard = null,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "آماده‌سازی راند $nextRound..."
        )
        return GameTransitionOutcome.Applied("HK_ADVANCED_TO_ROUND:$nextRound")
    }

    private fun applyExpireTurnTimer(cmd: HaftKhabisCommand.ExpireTurnTimer): GameTransitionOutcome {
        val current = _state
        val timerMs = current.config.turnTimerMs
            ?: return GameTransitionOutcome.Rejected("HK_TIMER_DISABLED")
        if (cmd.expectedTurnCounter != current.turnCounter) {
            return GameTransitionOutcome.Rejected("HK_TURN_COUNTER_MISMATCH")
        }
        if (current.pendingDrawRequest != null) {
            return GameTransitionOutcome.Rejected("HK_TIMER_PAUSED_DURING_DRAW")
        }
        if (cmd.nowLogicalMs < current.turnStartedAtLogicalMs + timerMs) {
            return GameTransitionOutcome.Rejected("HK_TIMER_NOT_EXPIRED")
        }

        val turnPlayer = current.currentTurnPlayerId
            ?: return GameTransitionOutcome.Rejected("HK_NO_TURN_PLAYER")

        return when (current.phase) {
            HaftKhabisPhase.OPENING_SUIT_PICK -> applyChooseOpeningSuit(
                HaftKhabisCommand.ChooseOpeningSuit(
                    playerId = turnPlayer,
                    chosenSuit = PlayingSuit.HEARTS,
                    nowLogicalMs = cmd.nowLogicalMs
                )
            )
            HaftKhabisPhase.PLAYING -> when {
                current.drawnPlayableChoice != null ->
                    applyPassAfterDraw(HaftKhabisCommand.PassAfterDraw(turnPlayer, cmd.nowLogicalMs))
                current.pendingDrawCount > 0 ->
                    applyAcceptPendingPenalty(
                        HaftKhabisCommand.AcceptPendingPenalty(turnPlayer, cmd.nowLogicalMs)
                    )
                else ->
                    applyRequestDrawFromPile(
                        HaftKhabisCommand.RequestDrawFromPile(turnPlayer, cmd.nowLogicalMs)
                    )
            }
            else -> GameTransitionOutcome.Rejected("HK_TIMER_NOT_APPLICABLE")
        }
    }

    private fun applyCancelDealerUnavailable(
        cmd: HaftKhabisCommand.CancelRoundDealerUnavailable
    ): GameTransitionOutcome {
        val current = _state
        if (cmd.roundIndex != current.roundIndex || !current.dealerUnavailable) {
            return GameTransitionOutcome.Rejected("HK_DEALER_STILL_AVAILABLE")
        }
        if (current.phase == HaftKhabisPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("HK_ALREADY_FINISHED")
        }
        _state = current.copy(
            phase = HaftKhabisPhase.MATCH_FINISHED,
            pendingDrawRequest = null,
            drawnPlayableChoice = null,
            eightBonusActiveForPlayerId = null,
            standings = computeStandings(current.cumulativePenaltyScores, current.seatOrder),
            completedRounds = current.completedRounds + HaftKhabisRoundScoreBreakdown(
                roundIndex = current.roundIndex,
                winnerPlayerId = null,
                winningCard = null,
                jackFinishMultiplierApplied = false,
                opponentPenaltyPoints = emptyMap(),
                revealedRemainingHands = emptyMap(),
                finishReasonFa = "خروج پخش‌کننده کارت‌ها پیش از تکمیل راند"
            ),
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "پخش‌کننده از اتاق خارج شد؛ بازی با حفظ امتیازات قبلی پایان یافت."
        )
        return GameTransitionOutcome.Applied("HK_CANCELLED_DEALER_UNAVAILABLE")
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun placeUnderTopDiscard(
        currentDiscard: List<DeckSlotRef>,
        reclaimedSlots: List<DeckSlotRef>
    ): List<DeckSlotRef> {
        if (reclaimedSlots.isEmpty()) return currentDiscard
        if (currentDiscard.isEmpty()) return reclaimedSlots
        val top = currentDiscard.last()
        return currentDiscard.dropLast(1) + reclaimedSlots + top
    }

    private fun nextSeat(
        seats: List<PlayerId>,
        current: PlayerId,
        direction: HaftKhabisPlayDirection,
        steps: Int
    ): PlayerId {
        if (seats.isEmpty()) return current
        val idx = seats.indexOf(current).let { if (it < 0) 0 else it }
        val n = seats.size
        val nextIdx = ((idx + direction.step * steps) % n + n) % n
        return seats[nextIdx]
    }

    private fun nextSeatAfterRemoval(
        oldSeats: List<PlayerId>,
        remainingSeats: List<PlayerId>,
        removed: PlayerId,
        direction: HaftKhabisPlayDirection
    ): PlayerId? {
        if (remainingSeats.isEmpty()) return null
        val oldIdx = oldSeats.indexOf(removed)
        if (oldIdx < 0) return remainingSeats.first()
        for (step in 1..oldSeats.size) {
            val candidate = oldSeats[
                ((oldIdx + direction.step * step) % oldSeats.size + oldSeats.size) % oldSeats.size
            ]
            if (candidate in remainingSeats) return candidate
        }
        return remainingSeats.first()
    }

    companion object {
        fun buildMatchId(matchSeed: ByteArray): String {
            val hex = matchSeed.take(8).joinToString("") { "%02x".format(it) }
            return "hk-$hex"
        }

        /**
         * رتبه‌بندی استاندارد هفت خبیث: بازیکن با **کمترین مجموع امتیاز منفی** رتبه نخست را دارد.
         */
        fun computeStandings(
            penaltyScores: Map<PlayerId, Int>,
            players: List<PlayerId>
        ): List<PlayerMatchStanding> {
            val allIds = (penaltyScores.keys + players).distinct()
            val sorted = allIds.sortedWith(
                compareBy<PlayerId> { penaltyScores[it] ?: 0 }.thenBy { it.value }
            )
            val result = ArrayList<PlayerMatchStanding>(sorted.size)
            var currentRank = 1
            var prevScore: Int? = null
            sorted.forEachIndexed { idx, pid ->
                val sc = penaltyScores[pid] ?: 0
                if (prevScore != null && sc > prevScore) {
                    currentRank = idx + 1
                }
                prevScore = sc
                result += PlayerMatchStanding(playerId = pid, totalScore = sc, rank = currentRank)
            }
            return result
        }
    }
}
