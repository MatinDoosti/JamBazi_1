package com.example.game.hokm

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
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId
import java.security.MessageDigest

/**
 * ماشین وضعیت قطعی و خالص برای بازی «حکم» (۲ نفره، ۳ نفره با حذف ۲ گشنیز، و ۴ نفره شراکتی).
 */
class HokmStateMachine(
    rawConfig: HokmConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray
) : GameSessionStateMachine<HokmMatchState, HokmCommand> {

    override val gameId: String = HokmConstants.GAME_ID

    private val appliedActionIds = LinkedHashSet<ActionId>()
    private val initialSortedActive: List<PlayerId> = initialParticipants
        .filter { it.isActive }
        .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        .map { it.playerId }

    private val initialTeamAssignments: Map<PlayerId, HokmTeamId> =
        if (initialSortedActive.size == HokmConstants.MAX_PLAYERS) {
            initialSortedActive.mapIndexed { idx, pid ->
                pid to if (idx % 2 == 0) HokmTeamId.TEAM_A else HokmTeamId.TEAM_B
            }.toMap()
        } else {
            emptyMap()
        }

    private val allScorerKeys: List<String> =
        if (initialTeamAssignments.isNotEmpty()) {
            listOf(HokmTeamId.TEAM_A.wireCode, HokmTeamId.TEAM_B.wireCode)
        } else {
            initialSortedActive.map { it.value }
        }

    private val matchId: String = buildMatchId(matchSeed)

    private var _state: HokmMatchState = run {
        val (firstHakem, drawSteps) = computeInitialHakemDraw(matchSeed, initialSortedActive)
        val zeroScorerScores = allScorerKeys.associateWith { 0 }
        val zeroPlayerScores = initialSortedActive.associateWith { 0 }
        HokmMatchState(
            matchId = matchId,
            config = rawConfig,
            handIndex = 1,
            phase = HokmPhase.HAND_DEAL_PENDING,
            seatOrder = initialSortedActive,
            activePlayerIds = initialSortedActive.toSet(),
            teamAssignmentsByPlayer = initialTeamAssignments,
            dealerPlayerId = initialSortedActive.firstOrNull(),
            hakemPlayerId = firstHakem,
            hakemDrawSteps = drawSteps,
            tricksWonByScorer = zeroScorerScores,
            tricksWonByPlayer = zeroPlayerScores,
            cumulativeScoresByScorer = zeroScorerScores,
            cumulativeScoresByPlayer = zeroPlayerScores,
            standings = computeStandings(zeroPlayerScores, initialSortedActive)
        )
    }

    override val state: HokmMatchState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == HokmPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: HokmCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_IDEMPOTENT")
        }

        val outcome = when (command) {
            is HokmCommand.CommitHandDeal -> applyCommitHandDeal(command)
            is HokmCommand.SelectTrumpSuit -> applySelectTrumpSuit(command)
            is HokmCommand.CommitRemainingDeal -> applyCommitRemainingDeal(command)
            is HokmCommand.PlayCard -> applyPlayCard(context, command)
            is HokmCommand.ExpireTurnTimer -> applyExpireTurnTimer(context, command)
            is HokmCommand.AdvanceToNextHand -> applyAdvanceToNextHand(command)
            is HokmCommand.CancelHandDealerUnavailable -> applyCancelDealerUnavailable(command)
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
        val updatedHands = current.handSlotRefsByPlayer.toMutableMap().apply { remove(playerId) }
        val updatedCounts = current.handCountsByPlayer.toMutableMap().apply { remove(playerId) }
        val dealerBecameUnavailable = current.dealerUnavailable ||
            (current.dealerPlayerId == playerId && current.phase != HokmPhase.MATCH_FINISHED)

        val standings = computeStandings(current.cumulativeScoresByPlayer, initialSortedActive)
        _state = current.copy(
            seatOrder = remainingSeats,
            activePlayerIds = remainingActive,
            dealerUnavailable = dealerBecameUnavailable,
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            currentTurnPlayerId = null,
            phase = HokmPhase.MATCH_FINISHED,
            standings = standings,
            lastActionBannerFa = "به دلیل خروج بازیکن و برهم خوردن ترکیب میز، مسابقه حکم با حفظ امتیازات پایان یافت."
        )
        return GameTransitionOutcome.Applied("HOKM_MATCH_ENDED_PLAYER_LEFT")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == HokmPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("HOKM_ALREADY_FINISHED")
        }
        _state = current.copy(
            phase = HokmPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            standings = computeStandings(current.cumulativeScoresByPlayer, initialSortedActive),
            lastActionBannerFa = "مسابقه حکم با رأی بازیکنان زودتر به پایان رسید."
        )
        return GameTransitionOutcome.Applied("HOKM_EARLY_TERMINATION")
    }

    // -------------------------------------------------------------------------
    // Command Handlers
    // -------------------------------------------------------------------------

    private fun applyCommitHandDeal(cmd: HokmCommand.CommitHandDeal): GameTransitionOutcome {
        val current = _state
        if (current.phase != HokmPhase.HAND_DEAL_PENDING) {
            return GameTransitionOutcome.Rejected("HOKM_NOT_HAND_DEAL_PENDING")
        }
        if (cmd.handIndex != current.handIndex) {
            return GameTransitionOutcome.Rejected("HOKM_HAND_INDEX_MISMATCH")
        }
        if (cmd.seatOrder.size !in HokmConstants.MIN_PLAYERS..HokmConstants.MAX_PLAYERS ||
            cmd.seatOrder.toSet() != current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("HOKM_SEAT_ORDER_MISMATCH")
        }
        if (cmd.dealerPlayerId !in current.activePlayerIds ||
            cmd.hakemPlayerId != current.hakemPlayerId ||
            cmd.hakemPlayerId !in current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("HOKM_INVALID_DEALER_OR_HAKEM")
        }
        val expectedDeckSize = HokmConstants.totalDeckSize(cmd.seatOrder.size)
        if (cmd.slotCommitments.size != expectedDeckSize ||
            cmd.dealerSealedDeckEnvelope.isEmpty() ||
            cmd.fullDeckCommitmentHash.isEmpty()
        ) {
            return GameTransitionOutcome.Rejected("HOKM_INVALID_DECK_COMMITMENT_SIZE")
        }
        if (cmd.sealedInitialHandsByPlayer.keys != current.activePlayerIds ||
            cmd.initialHandSlotsByPlayer.keys != current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("HOKM_HAND_MAP_MISMATCH")
        }

        val usedSlots = HashSet<Int>()
        for (pid in cmd.seatOrder) {
            val refs = cmd.initialHandSlotsByPlayer[pid].orEmpty()
            val ct = cmd.sealedInitialHandsByPlayer[pid]
            val expectedCount = if (pid == cmd.hakemPlayerId) HokmConstants.HAKEM_INITIAL_CARDS else 0
            if (refs.size != expectedCount || ct == null || ct.isEmpty()) {
                return GameTransitionOutcome.Rejected("HOKM_INITIAL_HAND_INVALID")
            }
            for (ref in refs) {
                if (ref.deckEpoch != 1 || ref.slotIndex !in 0 until expectedDeckSize) {
                    return GameTransitionOutcome.Rejected("HOKM_HAND_SLOT_OOB")
                }
                if (!usedSlots.add(ref.slotIndex)) {
                    return GameTransitionOutcome.Rejected("HOKM_DUPLICATE_INITIAL_SLOT")
                }
            }
        }
        if (cmd.initialDrawCursor != HokmConstants.HAKEM_INITIAL_CARDS) {
            return GameTransitionOutcome.Rejected("HOKM_INVALID_INITIAL_CURSOR")
        }

        val epoch = HokmEpochState(
            deckEpoch = 1,
            slotCommitments = cmd.slotCommitments,
            fullDeckCommitmentHash = cmd.fullDeckCommitmentHash,
            dealerSealedDeckEnvelope = cmd.dealerSealedDeckEnvelope,
            totalSlots = cmd.slotCommitments.size,
            nextDrawCursor = cmd.initialDrawCursor
        )
        val zeroTricksScorer = allScorerKeys.associateWith { 0 }
        val zeroTricksPlayer = cmd.seatOrder.associateWith { 0 }

        _state = current.copy(
            phase = HokmPhase.TRUMP_SELECTION,
            seatOrder = cmd.seatOrder,
            dealerPlayerId = cmd.dealerPlayerId,
            hakemPlayerId = cmd.hakemPlayerId,
            trumpSuit = null,
            dealerUnavailable = false,
            currentEpoch = epoch,
            sealedInitialHandsByPlayer = cmd.sealedInitialHandsByPlayer,
            remainingDealDeliveries = emptyList(),
            nextDrawSeq = 1,
            handSlotRefsByPlayer = cmd.initialHandSlotsByPlayer,
            handCountsByPlayer = cmd.seatOrder.associateWith { pid ->
                if (pid == cmd.hakemPlayerId) HokmConstants.HAKEM_INITIAL_CARDS else 0
            },
            voidSuitsByPlayer = emptyMap(),
            currentTrick = emptyList(),
            completedTricksCount = 0,
            completedTricks = emptyList(),
            lastCompletedTrick = null,
            tricksWonByScorer = zeroTricksScorer,
            tricksWonByPlayer = zeroTricksPlayer,
            currentTurnPlayerId = cmd.hakemPlayerId,
            turnCounter = current.turnCounter + 1,
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "۵ کارت اولیه به حاکم داده شد — در حال انتخاب خال حکم..."
        )
        return GameTransitionOutcome.Applied("HOKM_HAND_DEAL_COMMITTED")
    }

    private fun applySelectTrumpSuit(cmd: HokmCommand.SelectTrumpSuit): GameTransitionOutcome {
        val current = _state
        if (current.phase != HokmPhase.TRUMP_SELECTION) {
            return GameTransitionOutcome.Rejected("HOKM_NOT_TRUMP_SELECTION")
        }
        val hakemId = current.hakemPlayerId
            ?: return GameTransitionOutcome.Rejected("HOKM_MISSING_HAKEM")
        if (cmd.playerId != hakemId || cmd.playerId !in current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("HOKM_ONLY_HAKEM_CAN_SELECT_TRUMP")
        }

        _state = current.copy(
            phase = HokmPhase.REMAINING_DEAL_PENDING,
            trumpSuit = cmd.trumpSuit,
            currentTurnPlayerId = null,
            turnCounter = current.turnCounter + 1,
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "حکم ${cmd.trumpSuit.titleFa} (${cmd.trumpSuit.symbol}) انتخاب شد — در حال پخش بقیه کارت‌ها..."
        )
        return GameTransitionOutcome.Applied("HOKM_TRUMP_SELECTED:${cmd.trumpSuit.wireCode}")
    }

    private fun applyCommitRemainingDeal(cmd: HokmCommand.CommitRemainingDeal): GameTransitionOutcome {
        val current = _state
        if (current.phase != HokmPhase.REMAINING_DEAL_PENDING) {
            return GameTransitionOutcome.Rejected("HOKM_NOT_REMAINING_DEAL_PENDING")
        }
        if (cmd.handIndex != current.handIndex) {
            return GameTransitionOutcome.Rejected("HOKM_HAND_INDEX_MISMATCH")
        }
        val epoch = current.currentEpoch
            ?: return GameTransitionOutcome.Rejected("HOKM_MISSING_DECK_EPOCH")
        val hakemId = current.hakemPlayerId
            ?: return GameTransitionOutcome.Rejected("HOKM_MISSING_HAKEM")
        if (cmd.deliveries.size != current.activePlayerIds.size ||
            cmd.deliveries.map { it.targetPlayerId }.toSet() != current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("HOKM_REMAINING_DELIVERY_SET_MISMATCH")
        }

        val totalPerPlayer = HokmConstants.cardsPerPlayer(current.seatOrder.size)
        var cursor = epoch.nextDrawCursor
        var expectedSeq = current.nextDrawSeq
        val updatedHands = LinkedHashMap<PlayerId, List<DeckSlotRef>>(cmd.deliveries.size)
        val updatedCounts = LinkedHashMap<PlayerId, Int>(cmd.deliveries.size)

        val sortedDeliveries = cmd.deliveries.sortedBy { it.targetPlayerId.value }
        for (delivery in sortedDeliveries) {
            if (delivery.drawSeq != expectedSeq) {
                return GameTransitionOutcome.Rejected("HOKM_REMAINING_DRAW_SEQ_MISMATCH")
            }
            val expectedAddedCount = if (delivery.targetPlayerId == hakemId) {
                totalPerPlayer - HokmConstants.HAKEM_INITIAL_CARDS
            } else {
                totalPerPlayer
            }
            if (delivery.sealedHandCiphertext.isEmpty() || delivery.slotRefs.size != expectedAddedCount) {
                return GameTransitionOutcome.Rejected("HOKM_REMAINING_HAND_SIZE_INVALID")
            }
            val expectedRefs = (cursor until cursor + expectedAddedCount).map { idx ->
                DeckSlotRef(epoch.deckEpoch, idx)
            }
            if (delivery.slotRefs != expectedRefs || cursor + expectedAddedCount > epoch.totalSlots) {
                return GameTransitionOutcome.Rejected("HOKM_REMAINING_SLOTS_NOT_SEQUENTIAL")
            }
            val existingRefs = current.handSlotRefsByPlayer[delivery.targetPlayerId].orEmpty()
            val fullRefs = existingRefs + delivery.slotRefs
            updatedHands[delivery.targetPlayerId] = fullRefs
            updatedCounts[delivery.targetPlayerId] = fullRefs.size
            cursor += expectedAddedCount
            expectedSeq += 1
        }

        val nextEpoch = epoch.copy(nextDrawCursor = cursor)
        val suit = current.trumpSuit
        val suitText = suit?.let { "${it.titleFa} ${it.symbol}" } ?: ""

        _state = current.copy(
            phase = HokmPhase.PLAYING,
            currentEpoch = nextEpoch,
            remainingDealDeliveries = sortedDeliveries,
            nextDrawSeq = expectedSeq,
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            currentTurnPlayerId = hakemId,
            turnCounter = current.turnCounter + 1,
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "همه کارت‌ها پخش شدند — حکم $suitText و شروع بازی با حاکم!"
        )
        return GameTransitionOutcome.Applied("HOKM_REMAINING_DEAL_COMMITTED")
    }

    private fun applyPlayCard(
        context: GameSessionContext,
        cmd: HokmCommand.PlayCard
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != HokmPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("HOKM_NOT_PLAYING")
        }
        val trumpSuit = current.trumpSuit
            ?: return GameTransitionOutcome.Rejected("HOKM_MISSING_TRUMP_SUIT")
        if (cmd.playerId != current.currentTurnPlayerId || cmd.playerId !in current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("HOKM_NOT_PLAYERS_TURN")
        }
        val handSlots = current.handSlotRefsByPlayer[cmd.playerId].orEmpty()
        if (cmd.entry.slotRef !in handSlots) {
            return GameTransitionOutcome.Rejected("HOKM_CARD_NOT_IN_HAND")
        }
        val expectedCommitment = current.slotCommitmentFor(cmd.entry.slotRef)
            ?: return GameTransitionOutcome.Rejected("HOKM_SLOT_NOT_COMMITTED")
        val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, current.handIndex)
        if (!CardDeckCommitment.verifySlotCommitment(
                expectedHash = expectedCommitment,
                context = deckCtx,
                deckEpoch = cmd.entry.deckEpoch,
                slotIndex = cmd.entry.slotIndex,
                cardCode = cmd.entry.cardCode,
                salt = cmd.entry.salt
            )
        ) {
            return GameTransitionOutcome.Rejected("HOKM_FORGED_CARD_PROOF")
        }

        val playedCard = StandardPlayingCard.fromCode(cmd.entry.cardCode)
        val priorVoidSuits = current.voidSuitsByPlayer[cmd.playerId].orEmpty()
        if (playedCard.suit in priorVoidSuits) {
            return GameTransitionOutcome.Rejected("HOKM_FOLLOW_SUIT_VIOLATION")
        }

        val updatedVoidSuits = current.voidSuitsByPlayer.toMutableMap()
        if (current.currentTrick.isNotEmpty()) {
            val leadSuit = current.currentTrick.first().card.suit
            if (playedCard.suit != leadSuit) {
                updatedVoidSuits[cmd.playerId] = priorVoidSuits + leadSuit
            }
        }

        val remainingHand = handSlots.filter { it != cmd.entry.slotRef }
        val updatedHands = current.handSlotRefsByPlayer.toMutableMap().apply {
            this[cmd.playerId] = remainingHand
        }
        val updatedCounts = current.handCountsByPlayer.toMutableMap().apply {
            this[cmd.playerId] = remainingHand.size
        }

        val newTrick = current.currentTrick + HokmPlayedCard(
            playerId = cmd.playerId,
            slotRef = cmd.entry.slotRef,
            card = playedCard
        )
        val nextTurnCounter = current.turnCounter + 1

        if (newTrick.size < current.seatOrder.size) {
            val actorIdx = current.seatOrder.indexOf(cmd.playerId)
            val nextPlayer = current.seatOrder[(actorIdx + 1) % current.seatOrder.size]
            _state = current.copy(
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                voidSuitsByPlayer = updatedVoidSuits,
                currentTrick = newTrick,
                currentTurnPlayerId = nextPlayer,
                turnCounter = nextTurnCounter,
                turnStartedAtLogicalMs = cmd.nowLogicalMs,
                lastEventLogicalMs = cmd.nowLogicalMs,
                lastActionBannerFa = "${playedCard.displayTitleFa()} بازی شد."
            )
            return GameTransitionOutcome.Applied("HOKM_CARD_PLAYED:${playedCard.toCode()}")
        }

        // دور (تریک) کامل شد
        val winningPlay = HokmRules.resolveTrickWinner(newTrick, trumpSuit)
        val trickWinnerId = winningPlay.playerId
        val winningScorerKey = current.scorerKeyFor(trickWinnerId)

        val updatedTricksScorer = current.tricksWonByScorer.toMutableMap().apply {
            this[winningScorerKey] = (this[winningScorerKey] ?: 0) + 1
        }
        val updatedTricksPlayer = current.tricksWonByPlayer.toMutableMap().apply {
            this[trickWinnerId] = (this[trickWinnerId] ?: 0) + 1
        }
        val nextCompletedTricks = current.completedTricksCount + 1
        val completedTrick = HokmCompletedTrick(
            trickNumber = nextCompletedTricks,
            cards = newTrick,
            leadSuit = newTrick.first().card.suit,
            winnerPlayerId = trickWinnerId,
            winningCard = winningPlay.card,
            turnCounterAtCompletion = nextTurnCounter
        )

        val handResolution = evaluateHandCompletion(
            state = current,
            updatedTricksScorer = updatedTricksScorer,
            completedTricksCount = nextCompletedTricks,
            lastTrickWinnerKey = winningScorerKey
        )

        if (handResolution == null) {
            _state = current.copy(
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                voidSuitsByPlayer = updatedVoidSuits,
                currentTrick = emptyList(),
                completedTricksCount = nextCompletedTricks,
                completedTricks = current.completedTricks + completedTrick,
                lastCompletedTrick = completedTrick,
                tricksWonByScorer = updatedTricksScorer,
                tricksWonByPlayer = updatedTricksPlayer,
                currentTurnPlayerId = trickWinnerId,
                turnCounter = nextTurnCounter,
                turnStartedAtLogicalMs = cmd.nowLogicalMs,
                lastEventLogicalMs = cmd.nowLogicalMs,
                lastActionBannerFa = "این دور با ${winningPlay.card.displayTitleFa()} جمع شد!"
            )
            return GameTransitionOutcome.Applied("HOKM_TRICK_WON:${trickWinnerId.value}")
        }

        return finalizeHand(
            baseState = current.copy(
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                voidSuitsByPlayer = updatedVoidSuits,
                currentTrick = emptyList(),
                completedTricksCount = nextCompletedTricks,
                completedTricks = current.completedTricks + completedTrick,
                lastCompletedTrick = completedTrick,
                tricksWonByScorer = updatedTricksScorer,
                tricksWonByPlayer = updatedTricksPlayer,
                turnCounter = nextTurnCounter,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            resolution = handResolution,
            nowLogicalMs = cmd.nowLogicalMs
        )
    }

    private data class HandResolution(
        val winningScorerKey: String?,
        val winningPlayerIds: List<PlayerId>,
        val pointsAwarded: Int,
        val isKot: Boolean,
        val isHakemKot: Boolean,
        val isDraw: Boolean,
        val nextHakemPlayerId: PlayerId,
        val finishReasonFa: String
    )

    private fun evaluateHandCompletion(
        state: HokmMatchState,
        updatedTricksScorer: Map<String, Int>,
        completedTricksCount: Int,
        lastTrickWinnerKey: String
    ): HandResolution? {
        val hakemId = state.hakemPlayerId ?: state.seatOrder.first()
        val hakemKey = state.scorerKeyFor(hakemId)
        val hakemIdx = state.seatOrder.indexOf(hakemId).coerceAtLeast(0)
        val nextRotatedHakem = state.seatOrder[(hakemIdx + 1) % state.seatOrder.size]

        if (state.seatOrder.size != 3) {
            val winnerTricks = updatedTricksScorer[lastTrickWinnerKey] ?: 0
            if (winnerTricks < HokmConstants.TRICKS_TO_WIN_2P_4P) {
                return null
            }
            val loserTricks = updatedTricksScorer.entries
                .firstOrNull { it.key != lastTrickWinnerKey }
                ?.value ?: 0
            val isSweep = loserTricks == 0
            val hakemSideWon = lastTrickWinnerKey == hakemKey
            val isHakemKot = isSweep && !hakemSideWon
            val isKot = isSweep && hakemSideWon
            val points = when {
                isHakemKot -> state.config.hakemKotPoints
                isKot -> state.config.kotPoints
                else -> 1
            }
            val winningMembers = state.seatOrder.filter { state.scorerKeyFor(it) == lastTrickWinnerKey }
            val reasonFa = when {
                isHakemKot -> "حاکم‌کُت! (+${PersianDigits.format(points)} امتیاز با برد ۷–۰ برابر تیم حاکم)"
                isKot -> "کُت! (+${PersianDigits.format(points)} امتیاز با برد ۷–۰)"
                else -> "برد دست ${PersianDigits.format(state.handIndex)} با کسب ۷ دور (+۱ امتیاز)"
            }
            return HandResolution(
                winningScorerKey = lastTrickWinnerKey,
                winningPlayerIds = winningMembers,
                pointsAwarded = points,
                isKot = isKot,
                isHakemKot = isHakemKot,
                isDraw = false,
                nextHakemPlayerId = if (hakemSideWon) hakemId else nextRotatedHakem,
                finishReasonFa = reasonFa
            )
        }

        // حالت ۳ نفره (۵۱ برگ / ۱۷ دور)
        val totalTricks = HokmConstants.CARDS_PER_PLAYER_3P
        val remainingTricks = (totalTricks - completedTricksCount).coerceAtLeast(0)

        val guaranteedWinnerEntry = updatedTricksScorer.entries.firstOrNull { (key, tricks) ->
            val maxOther = updatedTricksScorer.filterKeys { it != key }.values.maxOrNull() ?: 0
            tricks > maxOther + remainingTricks
        }
        if (guaranteedWinnerEntry == null && remainingTricks > 0) {
            return null
        }

        val maxTricks = updatedTricksScorer.values.maxOrNull() ?: 0
        val topKeys = updatedTricksScorer.filterValues { it == maxTricks }.keys.toList()
        if (topKeys.size > 1) {
            return HandResolution(
                winningScorerKey = null,
                winningPlayerIds = emptyList(),
                pointsAwarded = 0,
                isKot = false,
                isHakemKot = false,
                isDraw = true,
                nextHakemPlayerId = nextRotatedHakem,
                finishReasonFa = "تساوی در دست ${PersianDigits.format(state.handIndex)} (${PersianDigits.format(maxTricks)} دور) — بدون امتیاز و چرخش حاکم"
            )
        }

        val winnerKey = topKeys.first()
        val winnerPid = state.seatOrder.first { state.scorerKeyFor(it) == winnerKey }
        val hasZeroOpponent = updatedTricksScorer.any { (k, t) -> k != winnerKey && t == 0 }
        val isKot = maxTricks >= HokmConstants.THREE_PLAYER_KOT_MIN_TRICKS && hasZeroOpponent
        val points = if (isKot) 2 else 1
        val hakemWon = winnerPid == hakemId
        val reasonFa = if (isKot) {
            "کُت ۳ نفره! (+${PersianDigits.format(points)} امتیاز با ${PersianDigits.format(maxTricks)} دور)"
        } else {
            "برد دست ${PersianDigits.format(state.handIndex)} با ${PersianDigits.format(maxTricks)} دور (+۱ امتیاز)"
        }

        return HandResolution(
            winningScorerKey = winnerKey,
            winningPlayerIds = listOf(winnerPid),
            pointsAwarded = points,
            isKot = isKot,
            isHakemKot = false,
            isDraw = false,
            nextHakemPlayerId = if (hakemWon) hakemId else nextRotatedHakem,
            finishReasonFa = reasonFa
        )
    }

    private fun finalizeHand(
        baseState: HokmMatchState,
        resolution: HandResolution,
        nowLogicalMs: Long
    ): GameTransitionOutcome {
        val hakemId = baseState.hakemPlayerId ?: baseState.seatOrder.first()
        val trump = baseState.trumpSuit ?: PlayingSuit.SPADES

        val updatedCumulativeScorer = baseState.cumulativeScoresByScorer.toMutableMap()
        val updatedCumulativePlayer = baseState.cumulativeScoresByPlayer.toMutableMap()

        if (resolution.winningScorerKey != null && resolution.pointsAwarded > 0) {
            val prevScorer = updatedCumulativeScorer[resolution.winningScorerKey] ?: 0
            updatedCumulativeScorer[resolution.winningScorerKey] = prevScorer + resolution.pointsAwarded
            for (pid in resolution.winningPlayerIds) {
                updatedCumulativePlayer[pid] = (updatedCumulativePlayer[pid] ?: 0) + resolution.pointsAwarded
            }
        }

        val matchWon = updatedCumulativeScorer.values.any { it >= baseState.config.targetMatchPoints }
        val standings = computeStandings(updatedCumulativePlayer, initialSortedActive)
        val breakdown = HokmHandBreakdown(
            handIndex = baseState.handIndex,
            isTeamMode = baseState.isTeamMode,
            hakemPlayerId = hakemId,
            trumpSuit = trump,
            winningScorerKey = resolution.winningScorerKey,
            winningPlayerIds = resolution.winningPlayerIds,
            pointsAwarded = resolution.pointsAwarded,
            isKot = resolution.isKot,
            isHakemKot = resolution.isHakemKot,
            isDraw = resolution.isDraw,
            tricksByScorer = baseState.tricksWonByScorer,
            cumulativeAfterHand = updatedCumulativeScorer.toMap(),
            finishReasonFa = resolution.finishReasonFa
        )

        _state = baseState.copy(
            phase = if (matchWon) HokmPhase.MATCH_FINISHED else HokmPhase.HAND_RESULTS,
            hakemPlayerId = resolution.nextHakemPlayerId,
            currentTurnPlayerId = null,
            phaseStartedAtLogicalMs = nowLogicalMs,
            turnStartedAtLogicalMs = nowLogicalMs,
            lastEventLogicalMs = nowLogicalMs,
            cumulativeScoresByScorer = updatedCumulativeScorer,
            cumulativeScoresByPlayer = updatedCumulativePlayer,
            completedHands = baseState.completedHands + breakdown,
            standings = standings,
            lastActionBannerFa = resolution.finishReasonFa
        )
        return GameTransitionOutcome.Applied(
            if (matchWon) "HOKM_MATCH_FINISHED" else "HOKM_HAND_FINISHED:${baseState.handIndex}"
        )
    }

    private fun applyExpireTurnTimer(
        context: GameSessionContext,
        cmd: HokmCommand.ExpireTurnTimer
    ): GameTransitionOutcome {
        val current = _state
        if (current.config.turnTimerMs == null) {
            return GameTransitionOutcome.Rejected("HOKM_TIMER_NOT_ENABLED")
        }
        if (current.phase != cmd.expectedPhase || current.turnCounter != cmd.expectedTurnCounter) {
            return GameTransitionOutcome.Rejected("HOKM_STALE_TIMER_EXPIRY")
        }
        val remaining = current.remainingTurnTimeMs(cmd.nowLogicalMs) ?: Long.MAX_VALUE
        if (remaining > 0L) {
            return GameTransitionOutcome.Rejected("HOKM_TIMER_NOT_EXPIRED_YET")
        }

        return when (current.phase) {
            HokmPhase.TRUMP_SELECTION -> {
                val hakemId = current.hakemPlayerId
                    ?: return GameTransitionOutcome.Rejected("HOKM_MISSING_HAKEM")
                val suit = cmd.fallbackTrumpSuit ?: PlayingSuit.SPADES
                applySelectTrumpSuit(
                    HokmCommand.SelectTrumpSuit(
                        playerId = hakemId,
                        trumpSuit = suit,
                        nowLogicalMs = cmd.nowLogicalMs
                    )
                )
            }
            HokmPhase.PLAYING -> {
                val turnId = current.currentTurnPlayerId
                    ?: return GameTransitionOutcome.Rejected("HOKM_MISSING_TURN_PLAYER")
                val entry = cmd.fallbackCardEntry
                    ?: return GameTransitionOutcome.Rejected("HOKM_MISSING_FALLBACK_CARD")
                applyPlayCard(
                    context = context,
                    cmd = HokmCommand.PlayCard(
                        playerId = turnId,
                        entry = entry,
                        nowLogicalMs = cmd.nowLogicalMs
                    )
                )
            }
            else -> GameTransitionOutcome.Rejected("HOKM_TIMER_INVALID_PHASE")
        }
    }

    private fun applyAdvanceToNextHand(cmd: HokmCommand.AdvanceToNextHand): GameTransitionOutcome {
        val current = _state
        if (current.phase != HokmPhase.HAND_RESULTS) {
            return GameTransitionOutcome.Rejected("HOKM_NOT_IN_HAND_RESULTS")
        }
        if (cmd.completedHandIndex != current.handIndex) {
            return GameTransitionOutcome.Rejected("HOKM_ADVANCE_HAND_INDEX_MISMATCH")
        }
        if (cmd.actorPlayerId !in current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("HOKM_ACTOR_NOT_ACTIVE")
        }

        val nextHand = current.handIndex + 1
        val zeroTricksScorer = allScorerKeys.associateWith { 0 }
        val zeroTricksPlayer = current.seatOrder.associateWith { 0 }

        _state = current.copy(
            handIndex = nextHand,
            phase = HokmPhase.HAND_DEAL_PENDING,
            trumpSuit = null,
            currentEpoch = null,
            sealedInitialHandsByPlayer = emptyMap(),
            remainingDealDeliveries = emptyList(),
            nextDrawSeq = 1,
            handSlotRefsByPlayer = emptyMap(),
            handCountsByPlayer = emptyMap(),
            voidSuitsByPlayer = emptyMap(),
            currentTrick = emptyList(),
            completedTricksCount = 0,
            completedTricks = emptyList(),
            lastCompletedTrick = null,
            tricksWonByScorer = zeroTricksScorer,
            tricksWonByPlayer = zeroTricksPlayer,
            currentTurnPlayerId = null,
            turnCounter = current.turnCounter + 1,
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "آماده‌سازی دست ${PersianDigits.format(nextHand)} حکم..."
        )
        return GameTransitionOutcome.Applied("HOKM_ADVANCED_TO_HAND:$nextHand")
    }

    private fun applyCancelDealerUnavailable(cmd: HokmCommand.CancelHandDealerUnavailable): GameTransitionOutcome {
        val current = _state
        if (current.phase == HokmPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("HOKM_ALREADY_FINISHED")
        }
        if (cmd.handIndex != current.handIndex || !current.dealerUnavailable) {
            return GameTransitionOutcome.Rejected("HOKM_DEALER_STILL_AVAILABLE")
        }
        _state = current.copy(
            phase = HokmPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            standings = computeStandings(current.cumulativeScoresByPlayer, initialSortedActive),
            lastActionBannerFa = "پخش‌کننده کارت از اتاق خارج شد؛ بازی با حفظ امتیازات پایان یافت."
        )
        return GameTransitionOutcome.Applied("HOKM_CANCELLED_DEALER_UNAVAILABLE")
    }

    companion object {
        private fun buildMatchId(seed: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(seed)
            return "hokm-" + digest.take(8).joinToString("") { "%02x".format(it) }
        }

        private fun computeInitialHakemDraw(
            matchSeed: ByteArray,
            seats: List<PlayerId>
        ): Pair<PlayerId?, List<HokmHakemDrawStep>> {
            if (seats.isEmpty()) return null to emptyList()
            val deck = StandardPlayingCard.standardDeck52().toMutableList()
            var prng = MessageDigest.getInstance("SHA-256")
                .digest(matchSeed + "JAMBAZI-HOKM-HAKEM-DRAW-V1".toByteArray(Charsets.UTF_8))
            for (i in deck.lastIndex downTo 1) {
                prng = MessageDigest.getInstance("SHA-256").digest(prng)
                val raw = ((prng[0].toInt() and 0x7F) shl 24) or
                    ((prng[1].toInt() and 0xFF) shl 16) or
                    ((prng[2].toInt() and 0xFF) shl 8) or
                    (prng[3].toInt() and 0xFF)
                val j = raw % (i + 1)
                val tmp = deck[i]
                deck[i] = deck[j]
                deck[j] = tmp
            }

            val steps = mutableListOf<HokmHakemDrawStep>()
            for ((idx, card) in deck.withIndex()) {
                val pid = seats[idx % seats.size]
                steps += HokmHakemDrawStep(playerId = pid, card = card)
                if (card.rank == PlayingRank.ACE) {
                    return pid to steps
                }
            }
            return seats.first() to steps
        }

        fun computeStandings(
            scoresByPlayer: Map<PlayerId, Int>,
            players: List<PlayerId>
        ): List<PlayerMatchStanding> {
            val sorted = players.sortedWith(
                compareByDescending<PlayerId> { scoresByPlayer[it] ?: 0 }
                    .thenBy { it.value }
            )
            val result = ArrayList<PlayerMatchStanding>(sorted.size)
            var currentRank = 1
            var prevScore: Int? = null
            sorted.forEachIndexed { idx, pid ->
                val score = scoresByPlayer[pid] ?: 0
                if (prevScore != null && score < prevScore) {
                    currentRank = idx + 1
                }
                prevScore = score
                result += PlayerMatchStanding(playerId = pid, totalScore = score, rank = currentRank)
            }
            return result
        }
    }
}
