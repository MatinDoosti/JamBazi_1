package com.example.game.uno

import com.example.core.util.PersianDigits
import com.example.game.carddeck.CardDeckCommitment
import com.example.game.carddeck.CardDeckContext
import com.example.game.carddeck.DeckSlotRef
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * ماشین وضعیت قطعی، خالص و مقاوم در برابر دستکاری برای بازی «اونو» (UNO)
 * با پشتیبانی از حالت‌های کلاسیک، دورهمی، فلیپ (دوطرفه)، بی‌رحم (No Mercy) و آل وایلد (تمام‌وحشی).
 */
class UnoStateMachine(
    rawConfig: UnoConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray
) : GameSessionStateMachine<UnoMatchState, UnoCommand> {

    override val gameId: String = UnoConstants.GAME_ID

    private val appliedActionIds = LinkedHashSet<ActionId>()
    private val initialSortedActive: List<PlayerId> = initialParticipants
        .filter { it.isActive }
        .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        .map { it.playerId }

    private val matchId: String = buildMatchId(matchSeed)

    private var _state: UnoMatchState = UnoMatchState(
        matchId = matchId,
        config = rawConfig,
        roundIndex = 1,
        phase = UnoPhase.DEALING_PENDING,
        seatOrder = initialSortedActive,
        activePlayerIds = initialSortedActive.toSet(),
        cumulativeScores = initialSortedActive.associateWith { 0 },
        standings = computeStandings(initialSortedActive.associateWith { 0 }, initialSortedActive)
    )

    override val state: UnoMatchState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == UnoPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: UnoCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_IDEMPOTENT")
        }

        val outcome = when (command) {
            is UnoCommand.CommitInitialDeal -> applyCommitInitialDeal(context, command)
            is UnoCommand.ChooseOpeningWildColor -> applyChooseOpeningWildColor(command)
            is UnoCommand.PlayCard -> applyPlayCard(context, command)
            is UnoCommand.PlayDiscardAll -> applyPlayDiscardAll(context, command)
            is UnoCommand.ChooseColorRouletteColor -> applyChooseColorRouletteColor(command)
            is UnoCommand.RequestDrawFromPile -> applyRequestDrawFromPile(command)
            is UnoCommand.PassAfterDraw -> applyPassAfterDraw(command)
            is UnoCommand.AcceptPendingPenalty -> applyAcceptPendingPenalty(command)
            is UnoCommand.ChallengeWildDrawFour -> applyChallengeWildDrawFour(command)
            is UnoCommand.DeclineWildDrawFourChallenge -> applyDeclineWildDrawFourChallenge(command)
            is UnoCommand.ResolveWildDrawFourChallenge -> applyResolveWildDrawFourChallenge(context, command)
            is UnoCommand.CallUno -> applyCallUno(command)
            is UnoCommand.CatchForgotUno -> applyCatchForgotUno(command)
            is UnoCommand.FulfillSealedDraw -> applyFulfillSealedDraw(context, command)
            is UnoCommand.CommitDeckReshuffle -> applyCommitDeckReshuffle(context, command)
            is UnoCommand.FulfillHandTransfer -> applyFulfillHandTransfer(command)
            is UnoCommand.CommitRoundReveal -> applyCommitRoundReveal(context, command)
            is UnoCommand.AdvanceToNextRound -> applyAdvanceToNextRound(command)
            is UnoCommand.ExpireTurnTimer -> applyExpireTurnTimer(command)
            is UnoCommand.CancelRoundDealerUnavailable -> applyCancelDealerUnavailable(command)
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
        val remainingEliminated = current.eliminatedPlayerIds - playerId
        val reclaimedSlots = current.handSlotRefsByPlayer[playerId].orEmpty()

        val updatedHands = current.handSlotRefsByPlayer.toMutableMap().apply { remove(playerId) }
        val updatedCounts = current.handCountsByPlayer.toMutableMap().apply { remove(playerId) }
        val updatedDiscard = placeUnderTopDiscard(current.discardPileSlots, reclaimedSlots)

        val dealerBecameUnavailable = current.dealerPlayerId == playerId && current.phase != UnoPhase.MATCH_FINISHED

        if (remainingSeats.size < UnoConstants.MIN_PLAYERS && current.phase != UnoPhase.MATCH_FINISHED) {
            val soleWinner = remainingSeats.firstOrNull()
            val updatedScores = current.cumulativeScores.toMutableMap()
            val standings = computeStandings(updatedScores, current.seatOrder)
            _state = current.copy(
                seatOrder = remainingSeats,
                activePlayerIds = remainingActive,
                eliminatedPlayerIds = remainingEliminated,
                dealerUnavailable = dealerBecameUnavailable,
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                discardPileSlots = updatedDiscard,
                pendingDrawRequest = null,
                pendingHandTransfer = null,
                pendingWildDrawFourChallenge = null,
                pendingColorRouletteTargetId = null,
                drawnPlayableChoice = null,
                pendingDrawCount = 0,
                pendingDrawCardValue = null,
                pendingSkipPassActive = false,
                phase = UnoPhase.MATCH_FINISHED,
                standings = standings,
                completedRounds = if (soleWinner != null) {
                    current.completedRounds + UnoRoundScoreBreakdown(
                        roundIndex = current.roundIndex,
                        winnerPlayerId = soleWinner,
                        pointsAwarded = 0,
                        opponentRemainingPoints = emptyMap(),
                        revealedRemainingHands = emptyMap(),
                        finishReasonFa = "خروج سایر بازیکنان از اتاق"
                    )
                } else {
                    current.completedRounds
                },
                lastActionBannerFa = "تعداد بازیکنان فعال کمتر از حد نصاب شد و مسابقه پایان یافت."
            )
            return GameTransitionOutcome.Applied("UNO_MATCH_ENDED_INSUFFICIENT_PLAYERS")
        }

        val activeNonElim = remainingSeats.filter { it !in remainingEliminated }
        if (activeNonElim.size == 1 && current.phase == UnoPhase.PLAYING) {
            val survivor = activeNonElim.single()
            _state = current.copy(
                seatOrder = remainingSeats,
                activePlayerIds = remainingActive,
                eliminatedPlayerIds = remainingEliminated,
                dealerUnavailable = dealerBecameUnavailable,
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                discardPileSlots = updatedDiscard,
                pendingDrawRequest = null,
                pendingHandTransfer = null,
                pendingWildDrawFourChallenge = null,
                pendingColorRouletteTargetId = null,
                drawnPlayableChoice = null,
                pendingDrawCount = 0,
                pendingDrawCardValue = null,
                pendingSkipPassActive = false,
                phase = UnoPhase.ROUND_REVEAL_PENDING,
                pendingRoundWinnerId = survivor,
                lastActionBannerFa = "تنها یک بازیکن در راند باقی ماند و برنده شد!"
            )
            return GameTransitionOutcome.Applied("UNO_SURVIVOR_WINS_AFTER_LEAVE")
        }

        val nextTurn = if (current.currentTurnPlayerId == playerId) {
            nextSeatAfterRemoval(current.seatOrder, activeNonElim, playerId, current.playDirection)
        } else {
            current.currentTurnPlayerId
        }
        val clearedDrawReq = if (current.pendingDrawRequest?.targetPlayerId == playerId) null else current.pendingDrawRequest
        val clearedChoice = if (current.drawnPlayableChoice?.playerId == playerId) null else current.drawnPlayableChoice
        val clearedChallenge = if (
            current.pendingWildDrawFourChallenge?.offenderPlayerId == playerId ||
            current.pendingWildDrawFourChallenge?.challengerPlayerId == playerId
        ) null else current.pendingWildDrawFourChallenge
        val clearedRoulette = if (current.pendingColorRouletteTargetId == playerId) null else current.pendingColorRouletteTargetId

        _state = current.copy(
            seatOrder = remainingSeats,
            activePlayerIds = remainingActive,
            eliminatedPlayerIds = remainingEliminated,
            dealerUnavailable = dealerBecameUnavailable,
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            discardPileSlots = updatedDiscard,
            currentTurnPlayerId = nextTurn,
            pendingDrawRequest = clearedDrawReq,
            drawnPlayableChoice = clearedChoice,
            pendingWildDrawFourChallenge = clearedChallenge,
            pendingColorRouletteTargetId = clearedRoulette,
            unoCalledPlayers = current.unoCalledPlayers - playerId,
            unoVulnerablePlayerId = if (current.unoVulnerablePlayerId == playerId) null else current.unoVulnerablePlayerId,
            lastActionBannerFa = "یک بازیکن از بازی خارج شد و کارت‌هایش به دسته بازگشت."
        )
        return GameTransitionOutcome.Applied("UNO_PLAYER_REMOVED_CLEANLY")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == UnoPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("UNO_ALREADY_FINISHED")
        }
        _state = current.copy(
            phase = UnoPhase.MATCH_FINISHED,
            pendingDrawRequest = null,
            pendingHandTransfer = null,
            pendingWildDrawFourChallenge = null,
            pendingColorRouletteTargetId = null,
            drawnPlayableChoice = null,
            standings = computeStandings(current.cumulativeScores, current.seatOrder),
            lastActionBannerFa = "مسابقه با رأی بازیکنان زودتر به پایان رسید."
        )
        return GameTransitionOutcome.Applied("UNO_EARLY_TERMINATION")
    }

    // -------------------------------------------------------------------------
    // Command Handlers
    // -------------------------------------------------------------------------

    private fun applyCommitInitialDeal(
        context: GameSessionContext,
        cmd: UnoCommand.CommitInitialDeal
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.DEALING_PENDING) {
            return GameTransitionOutcome.Rejected("UNO_NOT_DEALING_PENDING")
        }
        if (cmd.roundIndex != current.roundIndex) {
            return GameTransitionOutcome.Rejected("UNO_ROUND_MISMATCH")
        }
        if (cmd.seatOrder.size < UnoConstants.MIN_PLAYERS || cmd.seatOrder.toSet() != current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("UNO_SEAT_ORDER_MISMATCH")
        }
        if (cmd.dealerPlayerId !in current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("UNO_INVALID_DEALER")
        }
        if (cmd.slotCommitments.isEmpty() || cmd.dealerSealedDeckEnvelope.isEmpty()) {
            return GameTransitionOutcome.Rejected("UNO_EMPTY_COMMITMENTS")
        }
        if (cmd.sealedInitialHandsByPlayer.keys != current.activePlayerIds ||
            cmd.initialHandSlotsByPlayer.keys != current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("UNO_HAND_MAP_MISMATCH")
        }
        val expectedCommitment = cmd.slotCommitments.getOrNull(cmd.openingCardEntry.slotIndex)
            ?: return GameTransitionOutcome.Rejected("UNO_OPENING_SLOT_OOB")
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
            return GameTransitionOutcome.Rejected("UNO_OPENING_CARD_COMMITMENT_INVALID")
        }

        val openingCard = runCatching {
            UnoCard.fromCode(cmd.openingCardEntry.cardCode, UnoFlipSide.LIGHT)
        }.getOrNull() ?: return GameTransitionOutcome.Rejected("UNO_INVALID_OPENING_CARD")

        if (openingCard.value == UnoCardValue.WILD_DRAW_FOUR && current.config.mode != UnoMode.ALL_WILD) {
            return GameTransitionOutcome.Rejected("UNO_OPENING_CANNOT_BE_WD4")
        }

        val epochState = UnoDeckEpochState(
            deckEpoch = 1,
            slotCommitments = cmd.slotCommitments,
            fullDeckCommitmentHash = cmd.fullDeckCommitmentHash,
            dealerSealedDeckEnvelope = cmd.dealerSealedDeckEnvelope,
            totalSlots = cmd.slotCommitments.size,
            nextDrawCursor = cmd.initialDrawCursor
        )
        val counts = cmd.initialHandSlotsByPlayer.mapValues { it.value.size }
        val seats = cmd.seatOrder
        var direction = UnoPlayDirection.CLOCKWISE
        var nextTurn = seats.first()
        var phase = UnoPhase.PLAYING
        var activeColor: UnoCardColor? = if (current.config.mode == UnoMode.ALL_WILD) {
            UnoCardColor.WILD
        } else {
            openingCard.color
        }
        var pendingDrawCount = 0
        var pendingDrawValue: UnoCardValue? = null
        var banner = "راند ${cmd.roundIndex} آغاز شد • کارت اول: ${openingCard.displayTitleFa()}"

        when (openingCard.value) {
            UnoCardValue.WILD -> {
                if (current.config.mode != UnoMode.ALL_WILD) {
                    phase = UnoPhase.OPENING_WILD_COLOR
                    activeColor = null
                    banner = "کارت اول تغییر رنگ است؛ بازیکن اول رنگ شروع را انتخاب کند."
                }
            }
            UnoCardValue.SKIP, UnoCardValue.WILD_SKIP -> {
                nextTurn = seats[1 % seats.size]
                banner = "کارت اول پرش است؛ نوبت اول رد شد."
            }
            UnoCardValue.SKIP_TWO -> {
                nextTurn = seats[2 % seats.size]
                banner = "کارت اول پرش ۲ نفر است!"
            }
            UnoCardValue.SKIP_EVERYONE -> {
                nextTurn = seats.first()
                banner = "کارت اول پرش همه است!"
            }
            UnoCardValue.REVERSE, UnoCardValue.WILD_REVERSE -> {
                direction = UnoPlayDirection.COUNTER_CLOCKWISE
                nextTurn = if (seats.size == 2) seats[1] else seats.last()
                banner = "کارت اول تغییر جهت است!"
            }
            UnoCardValue.DRAW_ONE -> {
                pendingDrawCount = 1
                pendingDrawValue = UnoCardValue.DRAW_ONE
                banner = "کارت اول +۱ است!"
            }
            UnoCardValue.DRAW_TWO -> {
                pendingDrawCount = 2
                pendingDrawValue = UnoCardValue.DRAW_TWO
                banner = "کارت اول +۲ است!"
            }
            else -> Unit
        }

        _state = current.copy(
            phase = phase,
            seatOrder = seats,
            dealerPlayerId = cmd.dealerPlayerId,
            dealerUnavailable = false,
            eliminatedPlayerIds = emptySet(),
            activeFlipSide = UnoFlipSide.LIGHT,
            pendingColorRouletteTargetId = null,
            currentEpoch = epochState,
            historicalEpochs = emptyMap(),
            sealedInitialHandsByPlayer = cmd.sealedInitialHandsByPlayer,
            drawDeliveries = emptyList(),
            transferDeliveries = emptyList(),
            handSlotRefsByPlayer = cmd.initialHandSlotsByPlayer,
            handCountsByPlayer = counts,
            discardPileSlots = listOf(cmd.openingCardEntry.slotRef),
            topDiscardCard = openingCard,
            activeColor = activeColor,
            playDirection = direction,
            currentTurnPlayerId = nextTurn,
            pendingDrawCount = pendingDrawCount,
            pendingDrawCardValue = pendingDrawValue,
            pendingSkipPassActive = false,
            pendingDrawRequest = null,
            pendingHandTransfer = null,
            drawnPlayableChoice = null,
            pendingWildDrawFourChallenge = null,
            unoCalledPlayers = emptySet(),
            unoVulnerablePlayerId = null,
            pendingRoundWinnerId = null,
            lastActionBannerFa = banner,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            turnCounter = 1,
            nextDrawSeq = 1,
            nextTransferSeq = 1,
            nextChallengeSeq = 1
        )
        return GameTransitionOutcome.Applied("UNO_INITIAL_DEAL_COMMITTED")
    }

    private fun applyChooseOpeningWildColor(cmd: UnoCommand.ChooseOpeningWildColor): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.OPENING_WILD_COLOR) {
            return GameTransitionOutcome.Rejected("UNO_NOT_OPENING_WILD_COLOR")
        }
        if (cmd.playerId != current.currentTurnPlayerId) {
            return GameTransitionOutcome.Rejected("UNO_NOT_YOUR_TURN")
        }
        if (cmd.chosenColor.isWildPlaceholder ||
            cmd.chosenColor !in UnoCardColor.colorsForSide(current.activeFlipSide)
        ) {
            return GameTransitionOutcome.Rejected("UNO_INVALID_WILD_COLOR")
        }
        _state = current.copy(
            phase = UnoPhase.PLAYING,
            activeColor = cmd.chosenColor,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            turnCounter = current.turnCounter + 1,
            lastActionBannerFa = "رنگ شروع ${cmd.chosenColor.titleFa} انتخاب شد."
        )
        return GameTransitionOutcome.Applied("UNO_OPENING_COLOR_SET")
    }

    private fun applyPlayCard(context: GameSessionContext, cmd: UnoCommand.PlayCard): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("UNO_NOT_PLAYING")
        }
        if (current.pendingDrawRequest != null || current.pendingHandTransfer != null) {
            return GameTransitionOutcome.Rejected("UNO_PENDING_DEAL_OPERATION")
        }
        if (current.pendingWildDrawFourChallenge?.challengeRequested == true) {
            return GameTransitionOutcome.Rejected("UNO_AWAITING_WD4_CHALLENGE_RESOLUTION")
        }
        if (current.pendingColorRouletteTargetId != null) {
            return GameTransitionOutcome.Rejected("UNO_AWAITING_COLOR_ROULETTE_PICK")
        }
        if (cmd.playerId != current.currentTurnPlayerId || cmd.playerId in current.eliminatedPlayerIds) {
            return GameTransitionOutcome.Rejected("UNO_NOT_YOUR_TURN")
        }
        val drawnChoice = current.drawnPlayableChoice
        if (drawnChoice != null) {
            if (drawnChoice.playerId != cmd.playerId || drawnChoice.drawnSlotRef != cmd.entry.slotRef) {
                return GameTransitionOutcome.Rejected("UNO_MUST_PLAY_DRAWN_CARD_OR_PASS")
            }
        }
        val currentHandSlots = current.handSlotRefsByPlayer[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("UNO_PLAYER_NO_HAND")
        if (cmd.entry.slotRef !in currentHandSlots) {
            return GameTransitionOutcome.Rejected("UNO_CARD_NOT_IN_PLAYER_HAND")
        }

        val expectedHash = current.slotCommitmentFor(cmd.entry.slotRef)
            ?: return GameTransitionOutcome.Rejected("UNO_UNKNOWN_CARD_SLOT")
        val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, current.roundIndex)
        if (!CardDeckCommitment.verifySlotCommitment(
                expectedHash = expectedHash,
                context = deckCtx,
                deckEpoch = cmd.entry.deckEpoch,
                slotIndex = cmd.entry.slotIndex,
                cardCode = cmd.entry.cardCode,
                salt = cmd.entry.salt
            )
        ) {
            return GameTransitionOutcome.Rejected("UNO_FORGED_CARD_COMMITMENT")
        }

        val card = runCatching {
            UnoCard.fromCode(cmd.entry.cardCode, current.activeFlipSide)
        }.getOrNull() ?: return GameTransitionOutcome.Rejected("UNO_INVALID_CARD_CODE")

        if (!current.isPlayableCard(card)) {
            return GameTransitionOutcome.Rejected("UNO_CARD_NOT_PLAYABLE")
        }
        if (card.value.requiresWildColorSelection(current.config.mode)) {
            val chosen = cmd.chosenWildColor
            if (chosen == null ||
                chosen.isWildPlaceholder ||
                chosen !in UnoCardColor.colorsForSide(current.activeFlipSide)
            ) {
                return GameTransitionOutcome.Rejected("UNO_WILD_COLOR_REQUIRED")
            }
        }

        val activeSeats = current.nonEliminatedSeats
        val updatedPlayerSlots = currentHandSlots.toMutableList().apply { remove(cmd.entry.slotRef) }
        val updatedHandsMap = current.handSlotRefsByPlayer.toMutableMap()
        updatedHandsMap[cmd.playerId] = updatedPlayerSlots

        val updatedDiscard = current.discardPileSlots + cmd.entry.slotRef
        var nextActiveColor: UnoCardColor? = when {
            current.config.mode == UnoMode.ALL_WILD -> UnoCardColor.WILD
            card.value == UnoCardValue.WILD_COLOR_ROULETTE -> current.activeColor
            card.value.isWild -> cmd.chosenWildColor!!
            else -> card.color
        }

        // بررسی پیروزی بازیکن در این راند (صفر شدن کارت‌ها)
        if (updatedPlayerSlots.isEmpty()) {
            val updatedCounts = updatedHandsMap.mapValues { it.value.size }
            _state = current.copy(
                phase = UnoPhase.ROUND_REVEAL_PENDING,
                handSlotRefsByPlayer = updatedHandsMap,
                handCountsByPlayer = updatedCounts,
                discardPileSlots = updatedDiscard,
                topDiscardCard = card,
                activeColor = nextActiveColor,
                pendingDrawCount = 0,
                pendingDrawCardValue = null,
                pendingSkipPassActive = false,
                pendingDrawRequest = null,
                pendingHandTransfer = null,
                drawnPlayableChoice = null,
                pendingWildDrawFourChallenge = null,
                pendingColorRouletteTargetId = null,
                unoVulnerablePlayerId = null,
                pendingRoundWinnerId = cmd.playerId,
                lastEventLogicalMs = cmd.nowLogicalMs,
                turnCounter = current.turnCounter + 1,
                lastActionBannerFa = "تک‌دست تمام شد! برنده راند مشخص شد."
            )
            return GameTransitionOutcome.Applied("UNO_PLAYER_EMPTIED_HAND")
        }

        var pendingTransfer: UnoPendingHandTransfer? = null
        var nextTransferSeq = current.nextTransferSeq
        var nextDirection = current.playDirection
        var bannerSuffix = ""
        val calledSet = current.unoCalledPlayers.toMutableSet()
        if (updatedPlayerSlots.size > 1) {
            calledSet.remove(cmd.playerId)
        }

        // بررسی تعویض دست (کارت ۷ در قانون ۷-۰ یا Wild Forced Swap در آل وایلد)
        val isTargetSwap = card.value == UnoCardValue.WILD_FORCED_SWAP ||
            (card.value == UnoCardValue.SEVEN && current.config.effectiveSevenZeroRule)
        if (isTargetSwap && activeSeats.size >= 2) {
            val target = cmd.swapTargetPlayerId
            if (target == null || target == cmd.playerId || target !in activeSeats) {
                return GameTransitionOutcome.Rejected("UNO_SWAP_TARGET_REQUIRED")
            }
            val mySlots = updatedHandsMap.getValue(cmd.playerId)
            val targetSlots = updatedHandsMap.getValue(target)
            updatedHandsMap[cmd.playerId] = targetSlots
            updatedHandsMap[target] = mySlots
            calledSet.remove(cmd.playerId)
            calledSet.remove(target)
            val transferTitle = if (card.value == UnoCardValue.WILD_FORCED_SWAP) {
                "تعویض اجباری آل وایلد"
            } else {
                "تعویض دست با کارت ۷"
            }
            pendingTransfer = UnoPendingHandTransfer(
                transferSeq = nextTransferSeq++,
                recipientSlots = mapOf(cmd.playerId to targetSlots, target to mySlots),
                reasonFa = transferTitle
            )
            bannerSuffix = " • $transferTitle انجام شد!"
        } else if (card.value == UnoCardValue.ZERO &&
            current.config.effectiveSevenZeroRule &&
            activeSeats.size >= 2
        ) {
            val rotated = LinkedHashMap<PlayerId, List<DeckSlotRef>>(activeSeats.size)
            val n = activeSeats.size
            for (i in activeSeats.indices) {
                val sourceIdx = ((i - nextDirection.step) % n + n) % n
                rotated[activeSeats[i]] = updatedHandsMap.getValue(activeSeats[sourceIdx])
            }
            for ((pid, newList) in rotated) {
                updatedHandsMap[pid] = newList
                calledSet.remove(pid)
            }
            pendingTransfer = UnoPendingHandTransfer(
                transferSeq = nextTransferSeq++,
                recipientSlots = rotated,
                reasonFa = "چرخش دست‌ها با کارت ۰"
            )
            bannerSuffix = " • تمام دست‌ها با کارت ۰ چرخیدند!"
        }

        var nextPendingDrawCount = current.pendingDrawCount
        var nextPendingDrawValue = current.pendingDrawCardValue
        var nextSkipPassActive = false
        var nextChallenge: UnoWildDrawFourChallengeState? = null
        var nextChallengeSeq = current.nextChallengeSeq
        var nextDrawSeq = current.nextDrawSeq
        var nextPendingDrawReq: UnoPendingDrawRequest? = null
        var nextFlipSide = current.activeFlipSide
        var nextTopDiscardCard = card
        var nextRouletteTarget: PlayerId? = null
        val nextTurn: PlayerId

        when (card.value) {
            UnoCardValue.FLIP -> {
                nextFlipSide = current.activeFlipSide.flipped()
                val flippedFace = UnoCard.fromCode(cmd.entry.cardCode, nextFlipSide)
                nextTopDiscardCard = flippedFace
                nextActiveColor = if (flippedFace.color.isWildPlaceholder) {
                    UnoCardColor.colorsForSide(nextFlipSide).first()
                } else {
                    flippedFace.color
                }
                nextPendingDrawCount = 0
                nextPendingDrawValue = null
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
                bannerSuffix = " • میز به ${nextFlipSide.titleFa} برگشت!"
            }
            UnoCardValue.REVERSE, UnoCardValue.WILD_REVERSE -> {
                nextDirection = current.playDirection.reversed()
                nextPendingDrawCount = 0
                nextPendingDrawValue = null
                nextTurn = if (activeSeats.size == 2) {
                    cmd.playerId
                } else {
                    nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
                }
            }
            UnoCardValue.WILD_REVERSE_DRAW_FOUR -> {
                nextDirection = current.playDirection.reversed()
                nextPendingDrawCount += 4
                nextPendingDrawValue = UnoCardValue.WILD_REVERSE_DRAW_FOUR
                // در بازی ۲ نفره نیز +۴ به حریف منتقل می‌شود
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
            }
            UnoCardValue.SKIP, UnoCardValue.WILD_SKIP -> {
                if (current.config.effectiveStackSkip && card.value == UnoCardValue.SKIP) {
                    nextSkipPassActive = true
                    nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
                } else {
                    nextPendingDrawCount = 0
                    nextPendingDrawValue = null
                    nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 2)
                }
            }
            UnoCardValue.SKIP_TWO -> {
                nextPendingDrawCount = 0
                nextPendingDrawValue = null
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 3)
            }
            UnoCardValue.SKIP_EVERYONE -> {
                nextPendingDrawCount = 0
                nextPendingDrawValue = null
                nextTurn = cmd.playerId
                bannerSuffix = " • همه رد شدند، دوباره نوبت شماست!"
            }
            UnoCardValue.DRAW_ONE -> {
                nextPendingDrawCount += 1
                nextPendingDrawValue = UnoCardValue.DRAW_ONE
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
            }
            UnoCardValue.DRAW_TWO -> {
                nextPendingDrawCount += 2
                nextPendingDrawValue = UnoCardValue.DRAW_TWO
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
            }
            UnoCardValue.WILD_DRAW_TWO -> {
                nextPendingDrawCount += 2
                nextPendingDrawValue = UnoCardValue.WILD_DRAW_TWO
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
            }
            UnoCardValue.DRAW_FOUR -> {
                nextPendingDrawCount += 4
                nextPendingDrawValue = UnoCardValue.DRAW_FOUR
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
            }
            UnoCardValue.DRAW_FIVE -> {
                nextPendingDrawCount += 5
                nextPendingDrawValue = UnoCardValue.DRAW_FIVE
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
            }
            UnoCardValue.WILD_DRAW_FOUR -> {
                val priorColor = current.activeColor ?: UnoCardColor.RED
                val wasUnstacked = current.pendingDrawCount == 0
                nextPendingDrawCount += 4
                nextPendingDrawValue = UnoCardValue.WILD_DRAW_FOUR
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
                if (wasUnstacked && current.config.effectiveAllowWildDrawFourChallenge) {
                    nextChallenge = UnoWildDrawFourChallengeState(
                        challengeSeq = nextChallengeSeq++,
                        offenderPlayerId = cmd.playerId,
                        challengerPlayerId = nextTurn,
                        priorActiveColor = priorColor,
                        offenderHandSlotsAtPlay = updatedPlayerSlots
                    )
                }
            }
            UnoCardValue.WILD_DRAW_SIX -> {
                nextPendingDrawCount += 6
                nextPendingDrawValue = UnoCardValue.WILD_DRAW_SIX
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
            }
            UnoCardValue.WILD_DRAW_TEN -> {
                nextPendingDrawCount += 10
                nextPendingDrawValue = UnoCardValue.WILD_DRAW_TEN
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
            }
            UnoCardValue.WILD_TARGETED_DRAW_TWO -> {
                val target = cmd.swapTargetPlayerId
                if (target == null || target == cmd.playerId || target !in activeSeats) {
                    return GameTransitionOutcome.Rejected("UNO_TARGETED_DRAW_TARGET_REQUIRED")
                }
                nextPendingDrawCount = 0
                nextPendingDrawValue = null
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
                nextPendingDrawReq = UnoPendingDrawRequest(
                    drawSeq = nextDrawSeq++,
                    targetPlayerId = target,
                    count = 2,
                    reason = UnoDrawReason.TARGETED_DRAW_TWO,
                    advanceTurnAfterFulfill = false,
                    nextTurnIsPlayableChoice = false
                )
                bannerSuffix = " • +۲ هدفمند برای حریف ارسال شد!"
            }
            UnoCardValue.WILD_DRAW_COLOR -> {
                val target = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
                val chosen = nextActiveColor ?: UnoCardColor.PINK
                nextPendingDrawCount = 0
                nextPendingDrawValue = null
                nextTurn = target
                nextPendingDrawReq = UnoPendingDrawRequest(
                    drawSeq = nextDrawSeq++,
                    targetPlayerId = target,
                    count = 0,
                    reason = UnoDrawReason.DRAW_COLOR_PENALTY,
                    advanceTurnAfterFulfill = true,
                    nextTurnIsPlayableChoice = false,
                    drawUntilColor = chosen
                )
                bannerSuffix = " • حریف باید تا رنگ ${chosen.titleFa} بکشد!"
            }
            UnoCardValue.WILD_COLOR_ROULETTE -> {
                val target = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
                nextPendingDrawCount = 0
                nextPendingDrawValue = null
                nextTurn = target
                nextRouletteTarget = target
                bannerSuffix = " • رولت رنگ: حریف باید رنگ را انتخاب کند!"
            }
            else -> {
                nextPendingDrawCount = 0
                nextPendingDrawValue = null
                nextTurn = nextSeat(activeSeats, cmd.playerId, nextDirection, steps = 1)
            }
        }

        val finalCounts = updatedHandsMap.mapValues { it.value.size }
        val newVulnerable = if (
            pendingTransfer == null &&
            current.config.enforceUnoCallout &&
            updatedPlayerSlots.size == 1 &&
            cmd.playerId !in calledSet
        ) {
            cmd.playerId
        } else {
            null
        }

        _state = current.copy(
            handSlotRefsByPlayer = updatedHandsMap,
            handCountsByPlayer = finalCounts,
            discardPileSlots = updatedDiscard,
            topDiscardCard = nextTopDiscardCard,
            activeColor = nextActiveColor,
            activeFlipSide = nextFlipSide,
            playDirection = nextDirection,
            currentTurnPlayerId = nextTurn,
            pendingDrawCount = nextPendingDrawCount,
            pendingDrawCardValue = nextPendingDrawValue,
            pendingSkipPassActive = nextSkipPassActive,
            pendingDrawRequest = nextPendingDrawReq,
            pendingHandTransfer = pendingTransfer,
            drawnPlayableChoice = null,
            pendingWildDrawFourChallenge = nextChallenge,
            pendingColorRouletteTargetId = nextRouletteTarget,
            unoCalledPlayers = calledSet,
            unoVulnerablePlayerId = newVulnerable,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            turnCounter = current.turnCounter + 1,
            nextDrawSeq = nextDrawSeq,
            nextTransferSeq = nextTransferSeq,
            nextChallengeSeq = nextChallengeSeq,
            lastActionBannerFa = "${card.displayTitleFa()} بازی شد$bannerSuffix"
        )
        return GameTransitionOutcome.Applied("UNO_CARD_PLAYED:${card.toCode()}")
    }

    private fun applyPlayDiscardAll(
        context: GameSessionContext,
        cmd: UnoCommand.PlayDiscardAll
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("UNO_NOT_PLAYING")
        }
        if (current.config.mode != UnoMode.NO_MERCY) {
            return GameTransitionOutcome.Rejected("UNO_DISCARD_ALL_ONLY_IN_NO_MERCY")
        }
        if (current.pendingDrawRequest != null || current.pendingHandTransfer != null) {
            return GameTransitionOutcome.Rejected("UNO_PENDING_DEAL_OPERATION")
        }
        if (current.pendingColorRouletteTargetId != null || current.pendingDrawCount > 0 || current.pendingSkipPassActive) {
            return GameTransitionOutcome.Rejected("UNO_MUST_RESOLVE_PENDING_EFFECT")
        }
        if (cmd.playerId != current.currentTurnPlayerId || cmd.playerId in current.eliminatedPlayerIds) {
            return GameTransitionOutcome.Rejected("UNO_NOT_YOUR_TURN")
        }
        val drawnChoice = current.drawnPlayableChoice
        if (drawnChoice != null &&
            (drawnChoice.playerId != cmd.playerId || drawnChoice.drawnSlotRef != cmd.discardAllEntry.slotRef)
        ) {
            return GameTransitionOutcome.Rejected("UNO_MUST_PLAY_DRAWN_CARD_OR_PASS")
        }

        val currentHandSlots = current.handSlotRefsByPlayer[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("UNO_PLAYER_NO_HAND")
        val allSubmitted = listOf(cmd.discardAllEntry) + cmd.extraMatchingEntries
        val submittedRefs = allSubmitted.map { it.slotRef }
        if (submittedRefs.size != submittedRefs.toSet().size) {
            return GameTransitionOutcome.Rejected("UNO_DUPLICATE_DISCARD_ALL_SLOT")
        }
        if (!currentHandSlots.containsAll(submittedRefs)) {
            return GameTransitionOutcome.Rejected("UNO_DISCARD_ALL_NOT_IN_HAND")
        }

        val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, current.roundIndex)
        for (entry in allSubmitted) {
            val expectedHash = current.slotCommitmentFor(entry.slotRef)
                ?: return GameTransitionOutcome.Rejected("UNO_UNKNOWN_CARD_SLOT")
            if (!CardDeckCommitment.verifySlotCommitment(
                    expectedHash = expectedHash,
                    context = deckCtx,
                    deckEpoch = entry.deckEpoch,
                    slotIndex = entry.slotIndex,
                    cardCode = entry.cardCode,
                    salt = entry.salt
                )
            ) {
                return GameTransitionOutcome.Rejected("UNO_FORGED_CARD_COMMITMENT")
            }
        }

        val mainCard = runCatching {
            UnoCard.fromCode(cmd.discardAllEntry.cardCode, current.activeFlipSide)
        }.getOrNull() ?: return GameTransitionOutcome.Rejected("UNO_INVALID_CARD_CODE")
        if (mainCard.value != UnoCardValue.DISCARD_ALL) {
            return GameTransitionOutcome.Rejected("UNO_NOT_DISCARD_ALL_CARD")
        }
        if (!current.isPlayableCard(mainCard)) {
            return GameTransitionOutcome.Rejected("UNO_CARD_NOT_PLAYABLE")
        }

        for (extra in cmd.extraMatchingEntries) {
            val extraCard = runCatching {
                UnoCard.fromCode(extra.cardCode, current.activeFlipSide)
            }.getOrNull() ?: return GameTransitionOutcome.Rejected("UNO_INVALID_CARD_CODE")
            if (extraCard.color != mainCard.color) {
                return GameTransitionOutcome.Rejected("UNO_DISCARD_ALL_COLOR_MISMATCH")
            }
        }

        val playedRefSet = submittedRefs.toSet()
        val updatedPlayerSlots = currentHandSlots.filter { it !in playedRefSet }
        val updatedHandsMap = current.handSlotRefsByPlayer.toMutableMap()
        updatedHandsMap[cmd.playerId] = updatedPlayerSlots
        val updatedCounts = updatedHandsMap.mapValues { it.value.size }
        val updatedDiscard = current.discardPileSlots +
            cmd.extraMatchingEntries.map { it.slotRef } +
            cmd.discardAllEntry.slotRef

        if (updatedPlayerSlots.isEmpty()) {
            _state = current.copy(
                phase = UnoPhase.ROUND_REVEAL_PENDING,
                handSlotRefsByPlayer = updatedHandsMap,
                handCountsByPlayer = updatedCounts,
                discardPileSlots = updatedDiscard,
                topDiscardCard = mainCard,
                activeColor = mainCard.color,
                pendingDrawCount = 0,
                pendingDrawCardValue = null,
                pendingSkipPassActive = false,
                pendingDrawRequest = null,
                pendingHandTransfer = null,
                drawnPlayableChoice = null,
                pendingWildDrawFourChallenge = null,
                pendingColorRouletteTargetId = null,
                unoVulnerablePlayerId = null,
                pendingRoundWinnerId = cmd.playerId,
                lastEventLogicalMs = cmd.nowLogicalMs,
                turnCounter = current.turnCounter + 1,
                lastActionBannerFa = "تخلیه کامل هم‌رنگ‌ها و پایان راند!"
            )
            return GameTransitionOutcome.Applied("UNO_PLAYER_EMPTIED_HAND")
        }

        val activeSeats = current.nonEliminatedSeats
        val nextTurn = nextSeat(activeSeats, cmd.playerId, current.playDirection, steps = 1)
        val calledSet = current.unoCalledPlayers.toMutableSet()
        if (updatedPlayerSlots.size > 1) calledSet.remove(cmd.playerId)
        val newVulnerable = if (
            current.config.enforceUnoCallout &&
            updatedPlayerSlots.size == 1 &&
            cmd.playerId !in calledSet
        ) {
            cmd.playerId
        } else {
            null
        }

        _state = current.copy(
            handSlotRefsByPlayer = updatedHandsMap,
            handCountsByPlayer = updatedCounts,
            discardPileSlots = updatedDiscard,
            topDiscardCard = mainCard,
            activeColor = mainCard.color,
            currentTurnPlayerId = nextTurn,
            drawnPlayableChoice = null,
            unoCalledPlayers = calledSet,
            unoVulnerablePlayerId = newVulnerable,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            turnCounter = current.turnCounter + 1,
            lastActionBannerFa = "تخلیه هم‌رنگ (${allSubmitted.size} کارت ${mainCard.color.titleFa}) انجام شد!"
        )
        return GameTransitionOutcome.Applied("UNO_DISCARD_ALL_PLAYED:${allSubmitted.size}")
    }

    private fun applyChooseColorRouletteColor(cmd: UnoCommand.ChooseColorRouletteColor): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("UNO_NOT_PLAYING")
        }
        val target = current.pendingColorRouletteTargetId
            ?: return GameTransitionOutcome.Rejected("UNO_NO_ACTIVE_COLOR_ROULETTE")
        if (cmd.playerId != target || current.pendingDrawRequest != null) {
            return GameTransitionOutcome.Rejected("UNO_INVALID_COLOR_ROULETTE_ACTOR")
        }
        if (cmd.chosenColor.isWildPlaceholder ||
            cmd.chosenColor !in UnoCardColor.colorsForSide(current.activeFlipSide)
        ) {
            return GameTransitionOutcome.Rejected("UNO_INVALID_WILD_COLOR")
        }

        _state = current.copy(
            activeColor = cmd.chosenColor,
            pendingColorRouletteTargetId = null,
            pendingDrawRequest = UnoPendingDrawRequest(
                drawSeq = current.nextDrawSeq,
                targetPlayerId = cmd.playerId,
                count = 0,
                reason = UnoDrawReason.COLOR_ROULETTE_DRAW,
                advanceTurnAfterFulfill = true,
                nextTurnIsPlayableChoice = false,
                drawUntilColor = cmd.chosenColor
            ),
            nextDrawSeq = current.nextDrawSeq + 1,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "رنگ رولت «${cmd.chosenColor.titleFa}» انتخاب شد؛ در حال کشیدن تا یافتن کارت هم‌رنگ..."
        )
        return GameTransitionOutcome.Applied("UNO_COLOR_ROULETTE_CHOSEN:${cmd.chosenColor.wireCode}")
    }

    private fun applyRequestDrawFromPile(cmd: UnoCommand.RequestDrawFromPile): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("UNO_NOT_PLAYING")
        }
        if (current.pendingDrawRequest != null || current.pendingHandTransfer != null) {
            return GameTransitionOutcome.Rejected("UNO_PENDING_DEAL_OPERATION")
        }
        if (current.pendingColorRouletteTargetId != null) {
            return GameTransitionOutcome.Rejected("UNO_AWAITING_COLOR_ROULETTE_PICK")
        }
        if (cmd.playerId != current.currentTurnPlayerId || cmd.playerId in current.eliminatedPlayerIds) {
            return GameTransitionOutcome.Rejected("UNO_NOT_YOUR_TURN")
        }
        if (current.pendingDrawCount > 0 || current.pendingSkipPassActive || current.drawnPlayableChoice != null) {
            return GameTransitionOutcome.Rejected("UNO_MUST_RESOLVE_PENDING_EFFECT_OR_PASS")
        }

        _state = current.copy(
            pendingDrawRequest = UnoPendingDrawRequest(
                drawSeq = current.nextDrawSeq,
                targetPlayerId = cmd.playerId,
                count = 1,
                reason = UnoDrawReason.TURN_DRAW,
                advanceTurnAfterFulfill = false,
                nextTurnIsPlayableChoice = true
            ),
            unoVulnerablePlayerId = null,
            nextDrawSeq = current.nextDrawSeq + 1,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "در حال کشیدن یک کارت از دسته..."
        )
        return GameTransitionOutcome.Applied("UNO_DRAW_REQUESTED")
    }

    private fun applyPassAfterDraw(cmd: UnoCommand.PassAfterDraw): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("UNO_NOT_PLAYING")
        }
        val choice = current.drawnPlayableChoice
            ?: return GameTransitionOutcome.Rejected("UNO_NO_DRAWN_CARD_CHOICE")
        if (cmd.playerId != choice.playerId || cmd.playerId != current.currentTurnPlayerId) {
            return GameTransitionOutcome.Rejected("UNO_NOT_YOUR_TURN")
        }
        val nextTurn = nextSeat(current.nonEliminatedSeats, cmd.playerId, current.playDirection, steps = 1)
        _state = current.copy(
            drawnPlayableChoice = null,
            currentTurnPlayerId = nextTurn,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            turnCounter = current.turnCounter + 1,
            lastActionBannerFa = "بازیکن کارت کشیده‌شده را نگه داشت و نوبت رد شد."
        )
        return GameTransitionOutcome.Applied("UNO_PASSED_AFTER_DRAW")
    }

    private fun applyAcceptPendingPenalty(cmd: UnoCommand.AcceptPendingPenalty): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("UNO_NOT_PLAYING")
        }
        if (current.pendingDrawRequest != null || current.pendingHandTransfer != null) {
            return GameTransitionOutcome.Rejected("UNO_PENDING_DEAL_OPERATION")
        }
        if (current.pendingWildDrawFourChallenge?.challengeRequested == true) {
            return GameTransitionOutcome.Rejected("UNO_AWAITING_WD4_CHALLENGE_RESOLUTION")
        }
        if (current.pendingColorRouletteTargetId != null) {
            return GameTransitionOutcome.Rejected("UNO_AWAITING_COLOR_ROULETTE_PICK")
        }
        if (cmd.playerId != current.currentTurnPlayerId || cmd.playerId in current.eliminatedPlayerIds) {
            return GameTransitionOutcome.Rejected("UNO_NOT_YOUR_TURN")
        }
        if (current.pendingSkipPassActive) {
            val nextTurn = nextSeat(current.nonEliminatedSeats, cmd.playerId, current.playDirection, steps = 1)
            _state = current.copy(
                pendingSkipPassActive = false,
                currentTurnPlayerId = nextTurn,
                unoVulnerablePlayerId = null,
                turnStartedAtLogicalMs = cmd.nowLogicalMs,
                lastEventLogicalMs = cmd.nowLogicalMs,
                turnCounter = current.turnCounter + 1,
                lastActionBannerFa = "پرش اعمال شد و نوبت به نفر بعدی رفت."
            )
            return GameTransitionOutcome.Applied("UNO_SKIP_ACCEPTED")
        }
        if (current.pendingDrawCount <= 0) {
            return GameTransitionOutcome.Rejected("UNO_NO_PENDING_PENALTY")
        }

        val count = current.pendingDrawCount
        _state = current.copy(
            pendingWildDrawFourChallenge = null,
            pendingDrawCount = 0,
            pendingDrawCardValue = null,
            unoVulnerablePlayerId = null,
            pendingDrawRequest = UnoPendingDrawRequest(
                drawSeq = current.nextDrawSeq,
                targetPlayerId = cmd.playerId,
                count = count,
                reason = UnoDrawReason.PENALTY_DRAW,
                advanceTurnAfterFulfill = true,
                nextTurnIsPlayableChoice = false
            ),
            nextDrawSeq = current.nextDrawSeq + 1,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "پذیرش +${PersianDigits.format(count)} کارت جریمه..."
        )
        return GameTransitionOutcome.Applied("UNO_PENALTY_ACCEPTED:$count")
    }

    private fun applyChallengeWildDrawFour(cmd: UnoCommand.ChallengeWildDrawFour): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("UNO_NOT_PLAYING")
        }
        val challenge = current.pendingWildDrawFourChallenge
            ?: return GameTransitionOutcome.Rejected("UNO_NO_ACTIVE_WD4_CHALLENGE")
        if (cmd.challengerPlayerId != challenge.challengerPlayerId || challenge.challengeRequested) {
            return GameTransitionOutcome.Rejected("UNO_INVALID_CHALLENGER")
        }
        _state = current.copy(
            pendingWildDrawFourChallenge = challenge.copy(challengeRequested = true),
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "چالش بلوف +۴ وحشی ثبت شد؛ در حال بررسی رمزنگاری..."
        )
        return GameTransitionOutcome.Applied("UNO_WD4_CHALLENGE_REQUESTED")
    }

    private fun applyDeclineWildDrawFourChallenge(cmd: UnoCommand.DeclineWildDrawFourChallenge): GameTransitionOutcome {
        val current = _state
        val challenge = current.pendingWildDrawFourChallenge
            ?: return GameTransitionOutcome.Rejected("UNO_NO_ACTIVE_WD4_CHALLENGE")
        if (cmd.challengerPlayerId != challenge.challengerPlayerId) {
            return GameTransitionOutcome.Rejected("UNO_INVALID_CHALLENGER")
        }
        return applyAcceptPendingPenalty(
            UnoCommand.AcceptPendingPenalty(playerId = cmd.challengerPlayerId, nowLogicalMs = cmd.nowLogicalMs)
        )
    }

    private fun applyResolveWildDrawFourChallenge(
        context: GameSessionContext,
        cmd: UnoCommand.ResolveWildDrawFourChallenge
    ): GameTransitionOutcome {
        val current = _state
        val challenge = current.pendingWildDrawFourChallenge
            ?: return GameTransitionOutcome.Rejected("UNO_NO_ACTIVE_WD4_CHALLENGE")
        if (!challenge.challengeRequested || cmd.challengeSeq != challenge.challengeSeq) {
            return GameTransitionOutcome.Rejected("UNO_CHALLENGE_SEQ_MISMATCH")
        }
        val revealedRefs = cmd.offenderHandEntries.map { it.slotRef }
        if (revealedRefs.size != challenge.offenderHandSlotsAtPlay.size ||
            revealedRefs.toSet() != challenge.offenderHandSlotsAtPlay.toSet()
        ) {
            return GameTransitionOutcome.Rejected("UNO_CHALLENGE_SLOTS_MISMATCH")
        }
        val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, current.roundIndex)
        for (entry in cmd.offenderHandEntries) {
            val expectedHash = current.slotCommitmentFor(entry.slotRef)
                ?: return GameTransitionOutcome.Rejected("UNO_UNKNOWN_CHALLENGE_SLOT")
            if (!CardDeckCommitment.verifySlotCommitment(
                    expectedHash = expectedHash,
                    context = deckCtx,
                    deckEpoch = entry.deckEpoch,
                    slotIndex = entry.slotIndex,
                    cardCode = entry.cardCode,
                    salt = entry.salt
                )
            ) {
                return GameTransitionOutcome.Rejected("UNO_FORGED_CHALLENGE_ENTRY")
            }
        }

        val hadMatchingColor = cmd.offenderHandEntries.any {
            UnoCard.fromCode(it.cardCode, current.activeFlipSide).color == challenge.priorActiveColor
        }
        val offenderPenalty = if (current.config.strictPartyChallengePenalty) 6 else 4

        return if (hadMatchingColor) {
            _state = current.copy(
                pendingWildDrawFourChallenge = null,
                pendingDrawCount = 0,
                pendingDrawCardValue = null,
                pendingDrawRequest = UnoPendingDrawRequest(
                    drawSeq = current.nextDrawSeq,
                    targetPlayerId = challenge.offenderPlayerId,
                    count = offenderPenalty,
                    reason = UnoDrawReason.WD4_CHALLENGE_OFFENDER,
                    advanceTurnAfterFulfill = false,
                    nextTurnIsPlayableChoice = false
                ),
                currentTurnPlayerId = challenge.challengerPlayerId,
                nextDrawSeq = current.nextDrawSeq + 1,
                turnStartedAtLogicalMs = cmd.nowLogicalMs,
                lastEventLogicalMs = cmd.nowLogicalMs,
                turnCounter = current.turnCounter + 1,
                lastActionBannerFa = "بلوف +۴ لو رفت! زننده +${PersianDigits.format(offenderPenalty)} کارت جریمه می‌کشد."
            )
            GameTransitionOutcome.Applied("UNO_WD4_BLUFF_CAUGHT")
        } else {
            _state = current.copy(
                pendingWildDrawFourChallenge = null,
                pendingDrawCount = 0,
                pendingDrawCardValue = null,
                pendingDrawRequest = UnoPendingDrawRequest(
                    drawSeq = current.nextDrawSeq,
                    targetPlayerId = challenge.challengerPlayerId,
                    count = 6,
                    reason = UnoDrawReason.WD4_CHALLENGE_FAILED,
                    advanceTurnAfterFulfill = true,
                    nextTurnIsPlayableChoice = false
                ),
                nextDrawSeq = current.nextDrawSeq + 1,
                lastEventLogicalMs = cmd.nowLogicalMs,
                lastActionBannerFa = "چالش اشتباه بود! چالش‌گر +۶ کارت جریمه می‌کشد."
            )
            GameTransitionOutcome.Applied("UNO_WD4_CHALLENGE_FAILED")
        }
    }

    private fun applyCallUno(cmd: UnoCommand.CallUno): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("UNO_NOT_PLAYING")
        }
        if (cmd.playerId in current.eliminatedPlayerIds) {
            return GameTransitionOutcome.Rejected("UNO_PLAYER_ELIMINATED")
        }
        val count = current.handCountsByPlayer[cmd.playerId] ?: 0
        if (count !in 1..2) {
            return GameTransitionOutcome.Rejected("UNO_CALL_ONLY_AT_1_OR_2_CARDS")
        }
        val newVulnerable = if (current.unoVulnerablePlayerId == cmd.playerId) null else current.unoVulnerablePlayerId
        _state = current.copy(
            unoCalledPlayers = current.unoCalledPlayers + cmd.playerId,
            unoVulnerablePlayerId = newVulnerable,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "فریاد «تک کارت!» ثبت شد."
        )
        return GameTransitionOutcome.Applied("UNO_CALLED")
    }

    private fun applyCatchForgotUno(cmd: UnoCommand.CatchForgotUno): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.PLAYING || !current.config.enforceUnoCallout) {
            return GameTransitionOutcome.Rejected("UNO_CATCH_DISABLED")
        }
        if (current.pendingDrawRequest != null || current.pendingHandTransfer != null) {
            return GameTransitionOutcome.Rejected("UNO_PENDING_DEAL_OPERATION")
        }
        if (cmd.catcherPlayerId == cmd.targetPlayerId ||
            cmd.catcherPlayerId !in current.activePlayerIds ||
            cmd.catcherPlayerId in current.eliminatedPlayerIds
        ) {
            return GameTransitionOutcome.Rejected("UNO_INVALID_CATCHER")
        }
        if (current.unoVulnerablePlayerId != cmd.targetPlayerId ||
            current.handCountsByPlayer[cmd.targetPlayerId] != 1 ||
            cmd.targetPlayerId in current.unoCalledPlayers ||
            cmd.targetPlayerId in current.eliminatedPlayerIds
        ) {
            return GameTransitionOutcome.Rejected("UNO_TARGET_NOT_VULNERABLE")
        }
        _state = current.copy(
            unoVulnerablePlayerId = null,
            pendingDrawRequest = UnoPendingDrawRequest(
                drawSeq = current.nextDrawSeq,
                targetPlayerId = cmd.targetPlayerId,
                count = 2,
                reason = UnoDrawReason.FORGOT_UNO_PENALTY,
                advanceTurnAfterFulfill = false,
                nextTurnIsPlayableChoice = false
            ),
            nextDrawSeq = current.nextDrawSeq + 1,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "مچ‌گیری تک‌کارت! بازیکن جریمه +۲ می‌گیرد."
        )
        return GameTransitionOutcome.Applied("UNO_CAUGHT_FORGOT_UNO")
    }

    private fun applyFulfillSealedDraw(
        context: GameSessionContext,
        cmd: UnoCommand.FulfillSealedDraw
    ): GameTransitionOutcome {
        val current = _state
        val req = current.pendingDrawRequest
            ?: return GameTransitionOutcome.Rejected("UNO_NO_PENDING_DRAW")
        val epoch = current.currentEpoch
            ?: return GameTransitionOutcome.Rejected("UNO_NO_EPOCH")
        if (cmd.drawSeq != req.drawSeq || cmd.targetPlayerId != req.targetPlayerId) {
            return GameTransitionOutcome.Rejected("UNO_DRAW_REQUEST_MISMATCH")
        }

        val targetColor = req.drawUntilColor
        if (targetColor == null) {
            if (cmd.slotRefs.size != req.count || cmd.sealedHandCiphertext.isEmpty()) {
                return GameTransitionOutcome.Rejected("UNO_DRAW_SLOT_COUNT_MISMATCH")
            }
            val expectedRefs = (epoch.nextDrawCursor until epoch.nextDrawCursor + req.count).map {
                DeckSlotRef(epoch.deckEpoch, it)
            }
            if (cmd.slotRefs != expectedRefs || epoch.remainingDrawSlots < req.count) {
                return GameTransitionOutcome.Rejected("UNO_DRAW_SLOTS_OUT_OF_SYNC")
            }
        } else {
            if (cmd.slotRefs.size > epoch.remainingDrawSlots || cmd.sealedHandCiphertext.isEmpty()) {
                return GameTransitionOutcome.Rejected("UNO_DRAW_SLOTS_OUT_OF_SYNC")
            }
            val expectedRefs = (epoch.nextDrawCursor until epoch.nextDrawCursor + cmd.slotRefs.size).map {
                DeckSlotRef(epoch.deckEpoch, it)
            }
            if (cmd.slotRefs != expectedRefs) {
                return GameTransitionOutcome.Rejected("UNO_DRAW_SLOTS_OUT_OF_SYNC")
            }
            val matched = cmd.matchedCardEntry
            if (matched != null) {
                if (cmd.slotRefs.isEmpty() || matched.slotRef != cmd.slotRefs.last()) {
                    return GameTransitionOutcome.Rejected("UNO_DRAW_UNTIL_MATCH_SLOT_MISMATCH")
                }
                val expectedHash = current.slotCommitmentFor(matched.slotRef)
                    ?: return GameTransitionOutcome.Rejected("UNO_UNKNOWN_CARD_SLOT")
                val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, current.roundIndex)
                if (!CardDeckCommitment.verifySlotCommitment(
                        expectedHash = expectedHash,
                        context = deckCtx,
                        deckEpoch = matched.deckEpoch,
                        slotIndex = matched.slotIndex,
                        cardCode = matched.cardCode,
                        salt = matched.salt
                    )
                ) {
                    return GameTransitionOutcome.Rejected("UNO_FORGED_DRAW_UNTIL_MATCH")
                }
                val parsed = runCatching {
                    UnoCard.fromCode(matched.cardCode, current.activeFlipSide)
                }.getOrNull() ?: return GameTransitionOutcome.Rejected("UNO_INVALID_CARD_CODE")
                if (parsed.color != targetColor) {
                    return GameTransitionOutcome.Rejected("UNO_DRAW_UNTIL_COLOR_MISMATCH")
                }
            } else if (cmd.slotRefs.size != epoch.remainingDrawSlots) {
                return GameTransitionOutcome.Rejected("UNO_DRAW_UNTIL_PREMATURE_STOP")
            }
        }

        val drawnCount = cmd.slotRefs.size
        val updatedHands = current.handSlotRefsByPlayer.toMutableMap()
        val updatedPlayerSlots = updatedHands[req.targetPlayerId].orEmpty() + cmd.slotRefs
        updatedHands[req.targetPlayerId] = updatedPlayerSlots

        val updatedEpoch = epoch.copy(nextDrawCursor = epoch.nextDrawCursor + drawnCount)
        val delivery = UnoSealedDrawDelivery(
            drawSeq = cmd.drawSeq,
            targetPlayerId = req.targetPlayerId,
            slotRefs = cmd.slotRefs,
            sealedHandCiphertext = cmd.sealedHandCiphertext,
            reason = req.reason
        )

        // بررسی قانون بی‌رحمی (Mercy Rule >= 25 کارت)
        if (current.config.mode == UnoMode.NO_MERCY &&
            updatedPlayerSlots.size >= current.config.mercyHandLimit
        ) {
            val newEliminated = current.eliminatedPlayerIds + req.targetPlayerId
            val retiredDiscard = placeUnderTopDiscard(current.discardPileSlots, updatedPlayerSlots)
            updatedHands[req.targetPlayerId] = emptyList()
            val updatedCounts = updatedHands.mapValues { it.value.size }
            val survivors = current.seatOrder.filter { it !in newEliminated }

            if (survivors.size == 1) {
                val survivor = survivors.single()
                _state = current.copy(
                    currentEpoch = updatedEpoch,
                    drawDeliveries = current.drawDeliveries + delivery,
                    handSlotRefsByPlayer = updatedHands,
                    handCountsByPlayer = updatedCounts,
                    discardPileSlots = retiredDiscard,
                    eliminatedPlayerIds = newEliminated,
                    pendingDrawRequest = null,
                    drawnPlayableChoice = null,
                    pendingWildDrawFourChallenge = null,
                    pendingColorRouletteTargetId = null,
                    unoCalledPlayers = current.unoCalledPlayers - req.targetPlayerId,
                    phase = UnoPhase.ROUND_REVEAL_PENDING,
                    pendingRoundWinnerId = survivor,
                    lastEventLogicalMs = cmd.nowLogicalMs,
                    turnCounter = current.turnCounter + 1,
                    lastActionBannerFa = "حذف بازیکن با ${updatedPlayerSlots.size} کارت! آخرین بازمانده برنده راند شد!"
                )
                return GameTransitionOutcome.Applied("UNO_NO_MERCY_LAST_PLAYER_STANDING")
            }

            val nextTurn = if (req.advanceTurnAfterFulfill || current.currentTurnPlayerId == req.targetPlayerId) {
                nextSeatAfterRemoval(current.seatOrder, survivors, req.targetPlayerId, current.playDirection)
            } else {
                current.currentTurnPlayerId
            }

            _state = current.copy(
                currentEpoch = updatedEpoch,
                drawDeliveries = current.drawDeliveries + delivery,
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                discardPileSlots = retiredDiscard,
                eliminatedPlayerIds = newEliminated,
                pendingDrawRequest = null,
                drawnPlayableChoice = null,
                currentTurnPlayerId = nextTurn,
                unoCalledPlayers = current.unoCalledPlayers - req.targetPlayerId,
                turnCounter = current.turnCounter + 1,
                turnStartedAtLogicalMs = cmd.nowLogicalMs,
                lastEventLogicalMs = cmd.nowLogicalMs,
                lastActionBannerFa = "بازیکن با رسیدن به ${updatedPlayerSlots.size} کارت از راند حذف شد!"
            )
            return GameTransitionOutcome.Applied("UNO_PLAYER_ELIMINATED_MERCY_RULE")
        }

        val updatedCounts = updatedHands.mapValues { it.value.size }
        val nextChoice = if (req.nextTurnIsPlayableChoice && cmd.slotRefs.isNotEmpty()) {
            UnoDrawnPlayableChoice(req.targetPlayerId, cmd.slotRefs.single())
        } else {
            current.drawnPlayableChoice
        }
        val activeSeats = current.nonEliminatedSeats
        val nextTurn = if (req.advanceTurnAfterFulfill && current.currentTurnPlayerId != null) {
            nextSeat(activeSeats, current.currentTurnPlayerId, current.playDirection, steps = 1)
        } else {
            current.currentTurnPlayerId
        }
        val nextTurnCounter = if (req.advanceTurnAfterFulfill) current.turnCounter + 1 else current.turnCounter
        val nextTurnStart = if (req.advanceTurnAfterFulfill) cmd.nowLogicalMs else current.turnStartedAtLogicalMs

        _state = current.copy(
            currentEpoch = updatedEpoch,
            drawDeliveries = current.drawDeliveries + delivery,
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            pendingDrawRequest = null,
            drawnPlayableChoice = nextChoice,
            currentTurnPlayerId = nextTurn,
            unoCalledPlayers = current.unoCalledPlayers - req.targetPlayerId,
            turnCounter = nextTurnCounter,
            turnStartedAtLogicalMs = nextTurnStart,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "${req.reason.titleFa} (${PersianDigits.format(drawnCount)} کارت)"
        )
        return GameTransitionOutcome.Applied("UNO_SEALED_DRAW_FULFILLED")
    }

    private fun applyCommitDeckReshuffle(
        context: GameSessionContext,
        cmd: UnoCommand.CommitDeckReshuffle
    ): GameTransitionOutcome {
        val current = _state
        val oldEpoch = current.currentEpoch
            ?: return GameTransitionOutcome.Rejected("UNO_NO_EPOCH_TO_RESHUFFLE")
        if (cmd.newDeckEpoch != oldEpoch.deckEpoch + 1) {
            return GameTransitionOutcome.Rejected("UNO_INVALID_RESHUFFLE_EPOCH")
        }
        if (cmd.slotCommitments.isEmpty() || cmd.dealerSealedDeckEnvelope.isEmpty()) {
            return GameTransitionOutcome.Rejected("UNO_EMPTY_RESHUFFLE")
        }
        val expectedRecycled = if (current.discardPileSlots.size > 1) {
            current.discardPileSlots.dropLast(1)
        } else {
            emptyList()
        }
        if (cmd.recycledDiscardSlots != expectedRecycled) {
            return GameTransitionOutcome.Rejected("UNO_RECYCLED_DISCARD_MISMATCH")
        }
        val newHistory = current.historicalEpochs.toMutableMap()
        newHistory[oldEpoch.deckEpoch] = oldEpoch
        val newEpochState = UnoDeckEpochState(
            deckEpoch = cmd.newDeckEpoch,
            slotCommitments = cmd.slotCommitments,
            fullDeckCommitmentHash = cmd.fullDeckCommitmentHash,
            dealerSealedDeckEnvelope = cmd.dealerSealedDeckEnvelope,
            totalSlots = cmd.slotCommitments.size,
            nextDrawCursor = 0
        )
        val retainedTopDiscard = current.discardPileSlots.lastOrNull()?.let { listOf(it) } ?: emptyList()
        check(context.roomId.value.isNotEmpty())
        _state = current.copy(
            currentEpoch = newEpochState,
            historicalEpochs = newHistory,
            discardPileSlots = retainedTopDiscard,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "کارت‌های دورریز بُر خوردند و دسته تازه آماده شد."
        )
        return GameTransitionOutcome.Applied("UNO_DECK_RESHUFFLED")
    }

    private fun applyFulfillHandTransfer(cmd: UnoCommand.FulfillHandTransfer): GameTransitionOutcome {
        val current = _state
        val pending = current.pendingHandTransfer
            ?: return GameTransitionOutcome.Rejected("UNO_NO_PENDING_HAND_TRANSFER")
        if (cmd.transferSeq != pending.transferSeq) {
            return GameTransitionOutcome.Rejected("UNO_TRANSFER_SEQ_MISMATCH")
        }
        if (cmd.sealedHandsByPlayer.keys != pending.recipientSlots.keys) {
            return GameTransitionOutcome.Rejected("UNO_TRANSFER_RECIPIENTS_MISMATCH")
        }
        _state = current.copy(
            pendingHandTransfer = null,
            transferDeliveries = current.transferDeliveries + UnoSealedTransferDelivery(
                transferSeq = cmd.transferSeq,
                sealedHandsByPlayer = cmd.sealedHandsByPlayer
            ),
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("UNO_HAND_TRANSFER_FULFILLED")
    }

    private fun applyCommitRoundReveal(
        context: GameSessionContext,
        cmd: UnoCommand.CommitRoundReveal
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.ROUND_REVEAL_PENDING || cmd.roundIndex != current.roundIndex) {
            return GameTransitionOutcome.Rejected("UNO_NOT_AWAITING_ROUND_REVEAL")
        }
        val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, current.roundIndex)
        val expectedRemainingPlayers = current.handSlotRefsByPlayer
            .filter { (pid, refs) ->
                refs.isNotEmpty() &&
                    pid != current.pendingRoundWinnerId &&
                    pid !in current.eliminatedPlayerIds
            }
            .keys
        if (cmd.remainingHandsByPlayer.keys != expectedRemainingPlayers) {
            return GameTransitionOutcome.Rejected("UNO_REVEAL_PLAYERS_MISMATCH")
        }

        val revealedCardsByPlayer = LinkedHashMap<PlayerId, List<UnoCard>>()
        val pointsByPlayer = LinkedHashMap<PlayerId, Int>()
        var totalAwarded = 0

        for ((pid, entries) in cmd.remainingHandsByPlayer) {
            val expectedSlots = current.handSlotRefsByPlayer[pid].orEmpty()
            if (entries.map { it.slotRef }.toSet() != expectedSlots.toSet() || entries.size != expectedSlots.size) {
                return GameTransitionOutcome.Rejected("UNO_REVEAL_SLOT_SET_MISMATCH")
            }
            val cards = ArrayList<UnoCard>(entries.size)
            var sum = 0
            for (entry in entries) {
                val expectedHash = current.slotCommitmentFor(entry.slotRef)
                    ?: return GameTransitionOutcome.Rejected("UNO_UNKNOWN_REVEAL_SLOT")
                if (!CardDeckCommitment.verifySlotCommitment(
                        expectedHash = expectedHash,
                        context = deckCtx,
                        deckEpoch = entry.deckEpoch,
                        slotIndex = entry.slotIndex,
                        cardCode = entry.cardCode,
                        salt = entry.salt
                    )
                ) {
                    return GameTransitionOutcome.Rejected("UNO_FORGED_REVEAL_COMMITMENT")
                }
                val card = UnoCard.fromCode(entry.cardCode, current.activeFlipSide)
                cards += card
                sum += card.pointValue
            }
            revealedCardsByPlayer[pid] = cards
            pointsByPlayer[pid] = sum
            totalAwarded += sum
        }

        val isLastStanding = current.eliminatedPlayerIds.isNotEmpty() && current.nonEliminatedSeats.size == 1
        val roundPoints = if (isLastStanding) totalAwarded + 100 else totalAwarded

        val winnerId = current.pendingRoundWinnerId
        val newScores = current.cumulativeScores.toMutableMap()
        if (winnerId != null) {
            newScores[winnerId] = (newScores[winnerId] ?: 0) + roundPoints
        }
        val winnerNewTotal = winnerId?.let { newScores[it] ?: 0 } ?: 0
        val matchWon = current.config.targetWinScore == 0 || winnerNewTotal >= current.config.targetWinScore

        val finishReason = if (isLastStanding) {
            "تکمیل راند ${PersianDigits.format(current.roundIndex)} — آخرین بازمانده در قانون بی‌رحمی"
        } else {
            "تکمیل راند ${PersianDigits.format(current.roundIndex)} با تخلیه کامل دست برنده"
        }
        val breakdown = UnoRoundScoreBreakdown(
            roundIndex = current.roundIndex,
            winnerPlayerId = winnerId,
            pointsAwarded = roundPoints,
            opponentRemainingPoints = pointsByPlayer,
            revealedRemainingHands = revealedCardsByPlayer,
            finishReasonFa = finishReason
        )
        val standings = computeStandings(newScores, current.seatOrder)

        _state = current.copy(
            phase = if (matchWon) UnoPhase.MATCH_FINISHED else UnoPhase.ROUND_RESULTS,
            cumulativeScores = newScores,
            completedRounds = current.completedRounds + breakdown,
            standings = standings,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = if (matchWon) {
                "مسابقه «اونو» با کسب ${PersianDigits.format(winnerNewTotal)} امتیاز به پایان رسید!"
            } else {
                "راند ${PersianDigits.format(current.roundIndex)} به پایان رسید (+${PersianDigits.format(roundPoints)} امتیاز)."
            }
        )
        return GameTransitionOutcome.Applied("UNO_ROUND_REVEALED")
    }

    private fun applyAdvanceToNextRound(cmd: UnoCommand.AdvanceToNextRound): GameTransitionOutcome {
        val current = _state
        if (current.phase != UnoPhase.ROUND_RESULTS || cmd.completedRoundIndex != current.roundIndex) {
            return GameTransitionOutcome.Rejected("UNO_NOT_IN_ROUND_RESULTS")
        }
        val nextRound = current.roundIndex + 1
        val rotatedSeats = if (current.seatOrder.size > 1) {
            current.seatOrder.drop(1) + current.seatOrder.first()
        } else {
            current.seatOrder
        }
        _state = current.copy(
            roundIndex = nextRound,
            phase = UnoPhase.DEALING_PENDING,
            seatOrder = rotatedSeats,
            eliminatedPlayerIds = emptySet(),
            activeFlipSide = UnoFlipSide.LIGHT,
            pendingColorRouletteTargetId = null,
            currentEpoch = null,
            historicalEpochs = emptyMap(),
            sealedInitialHandsByPlayer = emptyMap(),
            drawDeliveries = emptyList(),
            transferDeliveries = emptyList(),
            handSlotRefsByPlayer = emptyMap(),
            handCountsByPlayer = emptyMap(),
            discardPileSlots = emptyList(),
            topDiscardCard = null,
            activeColor = null,
            playDirection = UnoPlayDirection.CLOCKWISE,
            currentTurnPlayerId = null,
            pendingDrawCount = 0,
            pendingDrawCardValue = null,
            pendingSkipPassActive = false,
            pendingDrawRequest = null,
            pendingHandTransfer = null,
            drawnPlayableChoice = null,
            pendingWildDrawFourChallenge = null,
            unoCalledPlayers = emptySet(),
            unoVulnerablePlayerId = null,
            pendingRoundWinnerId = null,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "آماده‌سازی راند $nextRound..."
        )
        return GameTransitionOutcome.Applied("UNO_ADVANCED_TO_ROUND:$nextRound")
    }

    private fun applyExpireTurnTimer(cmd: UnoCommand.ExpireTurnTimer): GameTransitionOutcome {
        val current = _state
        val timerMs = current.config.turnTimerMs ?: return GameTransitionOutcome.Rejected("UNO_TIMER_DISABLED")
        if (cmd.expectedTurnCounter != current.turnCounter) {
            return GameTransitionOutcome.Rejected("UNO_TURN_COUNTER_MISMATCH")
        }
        if (current.pendingDrawRequest != null || current.pendingHandTransfer != null) {
            return GameTransitionOutcome.Rejected("UNO_TIMER_PAUSED_DURING_DEAL")
        }
        if (current.pendingWildDrawFourChallenge?.challengeRequested == true) {
            return GameTransitionOutcome.Rejected("UNO_TIMER_PAUSED_DURING_WD4_CHALLENGE")
        }
        if (cmd.nowLogicalMs < current.turnStartedAtLogicalMs + timerMs) {
            return GameTransitionOutcome.Rejected("UNO_TIMER_NOT_EXPIRED")
        }

        return when (current.phase) {
            UnoPhase.OPENING_WILD_COLOR -> {
                val turnPlayer = current.currentTurnPlayerId
                    ?: return GameTransitionOutcome.Rejected("UNO_NO_TURN_PLAYER")
                applyChooseOpeningWildColor(
                    UnoCommand.ChooseOpeningWildColor(
                        turnPlayer,
                        UnoCardColor.colorsForSide(current.activeFlipSide).first(),
                        cmd.nowLogicalMs
                    )
                )
            }
            UnoPhase.PLAYING -> {
                val rouletteTarget = current.pendingColorRouletteTargetId
                if (rouletteTarget != null) {
                    return applyChooseColorRouletteColor(
                        UnoCommand.ChooseColorRouletteColor(
                            playerId = rouletteTarget,
                            chosenColor = UnoCardColor.colorsForSide(current.activeFlipSide).first(),
                            nowLogicalMs = cmd.nowLogicalMs
                        )
                    )
                }
                val turnPlayer = current.currentTurnPlayerId
                    ?: return GameTransitionOutcome.Rejected("UNO_NO_TURN_PLAYER")
                when {
                    current.drawnPlayableChoice != null ->
                        applyPassAfterDraw(UnoCommand.PassAfterDraw(turnPlayer, cmd.nowLogicalMs))
                    current.pendingSkipPassActive || current.pendingDrawCount > 0 ->
                        applyAcceptPendingPenalty(UnoCommand.AcceptPendingPenalty(turnPlayer, cmd.nowLogicalMs))
                    else ->
                        applyRequestDrawFromPile(UnoCommand.RequestDrawFromPile(turnPlayer, cmd.nowLogicalMs))
                }
            }
            else -> GameTransitionOutcome.Rejected("UNO_TIMER_NOT_APPLICABLE")
        }
    }

    private fun applyCancelDealerUnavailable(cmd: UnoCommand.CancelRoundDealerUnavailable): GameTransitionOutcome {
        val current = _state
        if (cmd.roundIndex != current.roundIndex || !current.dealerUnavailable) {
            return GameTransitionOutcome.Rejected("UNO_DEALER_STILL_AVAILABLE")
        }
        if (current.phase == UnoPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("UNO_ALREADY_FINISHED")
        }
        _state = current.copy(
            phase = UnoPhase.MATCH_FINISHED,
            pendingDrawRequest = null,
            pendingHandTransfer = null,
            pendingWildDrawFourChallenge = null,
            pendingColorRouletteTargetId = null,
            drawnPlayableChoice = null,
            standings = computeStandings(current.cumulativeScores, current.seatOrder),
            completedRounds = current.completedRounds + UnoRoundScoreBreakdown(
                roundIndex = current.roundIndex,
                winnerPlayerId = null,
                pointsAwarded = 0,
                opponentRemainingPoints = emptyMap(),
                revealedRemainingHands = emptyMap(),
                finishReasonFa = "خروج پخش‌کننده کارت‌ها پیش از تکمیل راند"
            ),
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "پخش‌کننده از اتاق خارج شد؛ بازی با حفظ امتیازات قبلی پایان یافت."
        )
        return GameTransitionOutcome.Applied("UNO_CANCELLED_DEALER_UNAVAILABLE")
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
        direction: UnoPlayDirection,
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
        direction: UnoPlayDirection
    ): PlayerId? {
        if (remainingSeats.isEmpty()) return null
        val oldIdx = oldSeats.indexOf(removed)
        if (oldIdx < 0) return remainingSeats.first()
        for (step in 1..oldSeats.size) {
            val candidate = oldSeats[((oldIdx + direction.step * step) % oldSeats.size + oldSeats.size) % oldSeats.size]
            if (candidate in remainingSeats) return candidate
        }
        return remainingSeats.first()
    }

    companion object {
        fun buildMatchId(matchSeed: ByteArray): String {
            val hex = matchSeed.take(8).joinToString("") { "%02x".format(it) }
            return "uno-$hex"
        }

        fun computeStandings(
            scores: Map<PlayerId, Int>,
            players: List<PlayerId>
        ): List<PlayerMatchStanding> {
            val allIds = (scores.keys + players).distinct()
            val sorted = allIds.sortedWith(
                compareByDescending<PlayerId> { scores[it] ?: 0 }.thenBy { it.value }
            )
            val result = ArrayList<PlayerMatchStanding>(sorted.size)
            var currentRank = 1
            var prevScore: Int? = null
            sorted.forEachIndexed { idx, pid ->
                val sc = scores[pid] ?: 0
                if (prevScore != null && sc < prevScore) {
                    currentRank = idx + 1
                }
                prevScore = sc
                result += PlayerMatchStanding(playerId = pid, totalScore = sc, rank = currentRank)
            }
            return result
        }
    }
}
