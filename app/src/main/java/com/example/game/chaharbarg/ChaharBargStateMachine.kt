package com.example.game.chaharbarg

import com.example.core.util.PersianDigits
import com.example.game.carddeck.CardDeckCommitment
import com.example.game.carddeck.CardDeckContext
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * ماشین وضعیت قطعی، خالص و مقاوم در برابر دستکاری برای بازی «چهاربرگ / پاسور».
 *
 * پشتیبانی کامل از ۲ بازیکن (تک‌نفره)، ۳ بازیکن (انفرادی با قانون ۷ خاج تساوی برای نفر سوم) و ۴ بازیکن (تیمی ۲ به ۲ ضربدری)،
 * سه حالت کلاسیک ۶۲ امتیازی، رقابتی ۱۰۴ امتیازی و چهاربرگ روباز (پاسور روباز)، موج‌های ۴کارتی محرمانه با HPKE و محاسبه دقیق ۲۰ امتیاز + سور.
 */
class ChaharBargStateMachine(
    rawConfig: ChaharBargConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray
) : GameSessionStateMachine<ChaharBargMatchState, ChaharBargCommand> {

    override val gameId: String = ChaharBargConstants.GAME_ID

    private val appliedActionIds = LinkedHashSet<ActionId>()
    private val initialSortedActive: List<PlayerId> = initialParticipants
        .filter { it.isActive }
        .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        .map { it.playerId }

    private val initialTeamAssignments: Map<PlayerId, ChaharBargTeamId> =
        if (initialSortedActive.size == ChaharBargConstants.MAX_PLAYERS) {
            initialSortedActive.mapIndexed { idx, pid ->
                pid to if (idx % 2 == 0) ChaharBargTeamId.TEAM_A else ChaharBargTeamId.TEAM_B
            }.toMap()
        } else {
            emptyMap()
        }

    private val allScorerKeys: List<String> =
        if (initialTeamAssignments.isNotEmpty()) {
            listOf(ChaharBargTeamId.TEAM_A.wireCode, ChaharBargTeamId.TEAM_B.wireCode)
        } else {
            initialSortedActive.map { it.value }
        }

    private val matchId: String = buildMatchId(matchSeed)

    private var _state: ChaharBargMatchState = run {
        val zeroScorerScores = allScorerKeys.associateWith { 0 }
        val zeroPlayerScores = initialSortedActive.associateWith { 0 }
        ChaharBargMatchState(
            matchId = matchId,
            config = rawConfig,
            handIndex = 1,
            phase = ChaharBargPhase.HAND_DEAL_PENDING,
            seatOrder = initialSortedActive,
            activePlayerIds = initialSortedActive.toSet(),
            teamAssignmentsByPlayer = initialTeamAssignments,
            dealerPlayerId = initialSortedActive.firstOrNull(),
            startingPlayerId = initialSortedActive.getOrNull(1 % initialSortedActive.size.coerceAtLeast(1)),
            cumulativeScoresByScorer = zeroScorerScores,
            cumulativeScoresByPlayer = zeroPlayerScores,
            standings = computeStandings(zeroPlayerScores, initialSortedActive)
        )
    }

    override val state: ChaharBargMatchState
        get() = _state

    internal fun overrideStateForTesting(newState: ChaharBargMatchState) {
        _state = newState
    }

    override val isMatchFinished: Boolean
        get() = _state.phase == ChaharBargPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: ChaharBargCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_IDEMPOTENT")
        }

        val outcome = when (command) {
            is ChaharBargCommand.CommitHandDeal -> applyCommitHandDeal(context, command)
            is ChaharBargCommand.CommitWaveDeal -> applyCommitWaveDeal(command)
            is ChaharBargCommand.ExposeRoubazCard -> applyExposeRoubazCard(context, command)
            is ChaharBargCommand.PlayCard -> applyPlayCard(context, command)
            is ChaharBargCommand.ExpireTurnTimer -> applyExpireTurnTimer(context, command)
            is ChaharBargCommand.AdvanceToNextHand -> applyAdvanceToNextHand(command)
            is ChaharBargCommand.CancelHandDealerUnavailable -> applyCancelDealerUnavailable(command)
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
        val updatedRoubaz = current.roubazExposedCardsByPlayer.toMutableMap().apply { remove(playerId) }

        val dealerBecameUnavailable = current.dealerUnavailable ||
            (current.dealerPlayerId == playerId && current.phase != ChaharBargPhase.MATCH_FINISHED)

        val remainingTeamsCount = if (current.isTeamMode) {
            remainingActive.mapNotNull { current.teamAssignmentsByPlayer[it] }.toSet().size
        } else {
            remainingSeats.size
        }

        if (remainingSeats.size < ChaharBargConstants.MIN_PLAYERS ||
            (current.isTeamMode && remainingTeamsCount < 2)
        ) {
            val standings = computeStandings(current.cumulativeScoresByPlayer, initialSortedActive)
            _state = current.copy(
                seatOrder = remainingSeats,
                activePlayerIds = remainingActive,
                dealerUnavailable = dealerBecameUnavailable,
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                roubazExposedCardsByPlayer = updatedRoubaz,
                currentTurnPlayerId = null,
                phase = ChaharBargPhase.MATCH_FINISHED,
                standings = standings,
                lastActionBannerFa = "به دلیل خروج بازیکن و کاهش حد نصاب، مسابقه با حفظ امتیازات پایان یافت."
            )
            return GameTransitionOutcome.Applied("CB_MATCH_ENDED_INSUFFICIENT_PLAYERS")
        }

        val nextTurn = if (current.currentTurnPlayerId == playerId) {
            nextSeatAfterRemoval(current.seatOrder, remainingSeats, playerId)
        } else {
            current.currentTurnPlayerId
        }

        // اگر بازیکن خروجی در فاز روباز تنها نفر باقیمانده بود، فاز بازی باز می‌شود
        if (current.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE &&
            remainingActive.all { it in updatedRoubaz.keys }
        ) {
            _state = current.copy(
                seatOrder = remainingSeats,
                activePlayerIds = remainingActive,
                dealerUnavailable = dealerBecameUnavailable,
                handSlotRefsByPlayer = updatedHands,
                handCountsByPlayer = updatedCounts,
                roubazExposedCardsByPlayer = updatedRoubaz,
                currentTurnPlayerId = nextTurn,
                phase = ChaharBargPhase.PLAYING,
                lastActionBannerFa = "بازیکن خارج شد و دور بازی ادامه یافت."
            )
            return GameTransitionOutcome.Applied("CB_PLAYER_REMOVED_ROUBAZ_COMPLETED")
        }

        // اگر در فاز بازی با خروج بازیکن دست سایرین خالی است، به موج بعدی یا پایان دست برویم
        if (current.phase == ChaharBargPhase.PLAYING &&
            remainingActive.all { updatedHands[it].orEmpty().isEmpty() }
        ) {
            val neededSlots = remainingSeats.size * ChaharBargConstants.CARDS_PER_WAVE
            val remainingSlots = current.currentEpoch?.remainingDrawSlots ?: 0
            if (remainingSlots >= neededSlots && current.currentWaveIndex < current.totalWavesInHand) {
                _state = current.copy(
                    seatOrder = remainingSeats,
                    activePlayerIds = remainingActive,
                    dealerUnavailable = dealerBecameUnavailable,
                    handSlotRefsByPlayer = updatedHands,
                    handCountsByPlayer = updatedCounts,
                    roubazExposedCardsByPlayer = emptyMap(),
                    currentTurnPlayerId = nextTurn,
                    phase = ChaharBargPhase.WAVE_DEAL_PENDING,
                    lastActionBannerFa = "موج کارت‌های باقیمانده پایان یافت؛ در انتظار پخش موج بعدی..."
                )
                return GameTransitionOutcome.Applied("CB_PLAYER_REMOVED_WAVE_COMPLETED")
            } else {
                val intermediate = current.copy(
                    seatOrder = remainingSeats,
                    activePlayerIds = remainingActive,
                    dealerUnavailable = dealerBecameUnavailable,
                    handSlotRefsByPlayer = updatedHands,
                    handCountsByPlayer = updatedCounts,
                    roubazExposedCardsByPlayer = emptyMap(),
                    currentTurnPlayerId = null
                )
                _state = finalizeCompletedHand(
                    baseState = intermediate,
                    currentTableCards = intermediate.tableCards,
                    capturedByScorer = intermediate.capturedCardsByScorer,
                    normalSurs = intermediate.normalSurCountsByScorer,
                    jackSurs = intermediate.jackSurCountsByScorer,
                    lastCapturerKey = intermediate.lastCapturerScorerKey,
                    lastSurEvent = intermediate.lastSurEvent,
                    nowLogicalMs = intermediate.lastEventLogicalMs,
                    finishPrefixFa = "تکمیل دست پس از خروج بازیکن"
                )
                return GameTransitionOutcome.Applied("CB_PLAYER_REMOVED_HAND_COMPLETED")
            }
        }

        _state = current.copy(
            seatOrder = remainingSeats,
            activePlayerIds = remainingActive,
            dealerUnavailable = dealerBecameUnavailable,
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            roubazExposedCardsByPlayer = updatedRoubaz,
            currentTurnPlayerId = nextTurn,
            lastActionBannerFa = "یک بازیکن از بازی خارج شد و مسابقه ادامه دارد."
        )
        return GameTransitionOutcome.Applied("CB_PLAYER_REMOVED_CLEANLY")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == ChaharBargPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("CB_ALREADY_FINISHED")
        }
        _state = current.copy(
            phase = ChaharBargPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            standings = computeStandings(current.cumulativeScoresByPlayer, initialSortedActive),
            lastActionBannerFa = "مسابقه با رأی بازیکنان زودتر به پایان رسید."
        )
        return GameTransitionOutcome.Applied("CB_EARLY_TERMINATION")
    }

    // -------------------------------------------------------------------------
    // Command Handlers
    // -------------------------------------------------------------------------

    private fun applyCommitHandDeal(
        context: GameSessionContext,
        cmd: ChaharBargCommand.CommitHandDeal
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != ChaharBargPhase.HAND_DEAL_PENDING) {
            return GameTransitionOutcome.Rejected("CB_NOT_HAND_DEAL_PENDING")
        }
        if (cmd.handIndex != current.handIndex) {
            return GameTransitionOutcome.Rejected("CB_HAND_INDEX_MISMATCH")
        }
        if (cmd.seatOrder.size !in ChaharBargConstants.MIN_PLAYERS..ChaharBargConstants.MAX_PLAYERS ||
            cmd.seatOrder.toSet() != current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("CB_SEAT_ORDER_MISMATCH")
        }
        if (cmd.dealerPlayerId !in current.activePlayerIds || cmd.startingPlayerId !in current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("CB_INVALID_DEALER_OR_STARTER")
        }
        if (cmd.slotCommitments.size != ChaharBargConstants.TOTAL_DECK_CARDS ||
            cmd.dealerSealedDeckEnvelope.isEmpty() ||
            cmd.fullDeckCommitmentHash.isEmpty()
        ) {
            return GameTransitionOutcome.Rejected("CB_INVALID_DECK_COMMITMENT_SIZE")
        }
        if (cmd.sealedInitialHandsByPlayer.keys != current.activePlayerIds ||
            cmd.initialHandSlotsByPlayer.keys != current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("CB_HAND_MAP_MISMATCH")
        }
        if (cmd.openingTableEntries.size != ChaharBargConstants.OPENING_TABLE_CARDS) {
            return GameTransitionOutcome.Rejected("CB_OPENING_TABLE_COUNT_INVALID")
        }

        val usedSlots = HashSet<Int>()
        for (pid in cmd.seatOrder) {
            val refs = cmd.initialHandSlotsByPlayer[pid].orEmpty()
            val ct = cmd.sealedInitialHandsByPlayer[pid]
            if (refs.size != ChaharBargConstants.CARDS_PER_WAVE || ct == null || ct.isEmpty()) {
                return GameTransitionOutcome.Rejected("CB_INITIAL_PLAYER_HAND_INVALID")
            }
            for (ref in refs) {
                if (ref.deckEpoch != 1 || ref.slotIndex !in 0 until ChaharBargConstants.TOTAL_DECK_CARDS) {
                    return GameTransitionOutcome.Rejected("CB_HAND_SLOT_OOB")
                }
                if (!usedSlots.add(ref.slotIndex)) {
                    return GameTransitionOutcome.Rejected("CB_DUPLICATE_INITIAL_SLOT")
                }
            }
        }

        val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, cmd.handIndex)
        val openingTableCards = ArrayList<ChaharBargSlotCard>(ChaharBargConstants.OPENING_TABLE_CARDS)
        for (entry in cmd.openingTableEntries) {
            if (entry.deckEpoch != 1 || entry.slotIndex !in 0 until cmd.initialDrawCursor) {
                return GameTransitionOutcome.Rejected("CB_OPENING_TABLE_SLOT_OOB")
            }
            if (!usedSlots.add(entry.slotIndex)) {
                return GameTransitionOutcome.Rejected("CB_OPENING_TABLE_SLOT_COLLISION")
            }
            val expectedCommitment = cmd.slotCommitments.getOrNull(entry.slotIndex)
                ?: return GameTransitionOutcome.Rejected("CB_OPENING_COMMITMENT_MISSING")
            if (!CardDeckCommitment.verifySlotCommitment(
                    expectedHash = expectedCommitment,
                    context = deckCtx,
                    deckEpoch = entry.deckEpoch,
                    slotIndex = entry.slotIndex,
                    cardCode = entry.cardCode,
                    salt = entry.salt
                )
            ) {
                return GameTransitionOutcome.Rejected("CB_OPENING_COMMITMENT_INVALID")
            }
            val card = StandardPlayingCard.fromCode(entry.cardCode)
            if (card.rank == PlayingRank.JACK) {
                return GameTransitionOutcome.Rejected("CB_OPENING_TABLE_HAS_JACK")
            }
            openingTableCards += ChaharBargSlotCard(entry.slotRef, card)
        }

        val expectedCursor = cmd.seatOrder.size * ChaharBargConstants.CARDS_PER_WAVE +
            ChaharBargConstants.OPENING_TABLE_CARDS
        if (cmd.initialDrawCursor != expectedCursor) {
            return GameTransitionOutcome.Rejected("CB_INVALID_INITIAL_DRAW_CURSOR")
        }

        val totalWaves = ChaharBargConstants.wavesForPlayerCount(cmd.seatOrder.size)
        val epoch = ChaharBargEpochState(
            deckEpoch = 1,
            slotCommitments = cmd.slotCommitments,
            fullDeckCommitmentHash = cmd.fullDeckCommitmentHash,
            dealerSealedDeckEnvelope = cmd.dealerSealedDeckEnvelope,
            totalSlots = cmd.slotCommitments.size,
            nextDrawCursor = cmd.initialDrawCursor
        )

        val nextPhase = if (current.config.mode == ChaharBargMode.OPEN_FACE) {
            ChaharBargPhase.WAVE_ROUBAZ_EXPOSE
        } else {
            ChaharBargPhase.PLAYING
        }

        val zeroCaptured = allScorerKeys.associateWith { emptyList<StandardPlayingCard>() }
        val zeroSurs = allScorerKeys.associateWith { 0 }

        _state = current.copy(
            phase = nextPhase,
            seatOrder = cmd.seatOrder,
            dealerPlayerId = cmd.dealerPlayerId,
            startingPlayerId = cmd.startingPlayerId,
            dealerUnavailable = false,
            currentEpoch = epoch,
            sealedInitialHandsByPlayer = cmd.sealedInitialHandsByPlayer,
            waveDeliveries = emptyList(),
            currentWaveIndex = 1,
            totalWavesInHand = totalWaves,
            nextDrawSeq = 1,
            handSlotRefsByPlayer = cmd.initialHandSlotsByPlayer,
            handCountsByPlayer = cmd.seatOrder.associateWith { ChaharBargConstants.CARDS_PER_WAVE },
            roubazExposedCardsByPlayer = emptyMap(),
            tableCards = openingTableCards,
            capturedCardsByScorer = zeroCaptured,
            normalSurCountsByScorer = zeroSurs,
            jackSurCountsByScorer = zeroSurs,
            lastCapturerScorerKey = null,
            lastSurEvent = null,
            currentTurnPlayerId = cmd.startingPlayerId,
            turnCounter = current.turnCounter + 1,
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = if (nextPhase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) {
                "دست ${PersianDigits.format(cmd.handIndex)} پخش شد (موج ۱ از ${PersianDigits.format(totalWaves)}) — هر بازیکن یک کارت خود را رو کند."
            } else {
                "دست ${PersianDigits.format(cmd.handIndex)} آغاز شد (موج ۱ از ${PersianDigits.format(totalWaves)}) — ۴ کارت روی زمین بدون سرباز."
            }
        )
        return GameTransitionOutcome.Applied("CB_HAND_DEAL_COMMITTED")
    }

    private fun applyCommitWaveDeal(cmd: ChaharBargCommand.CommitWaveDeal): GameTransitionOutcome {
        val current = _state
        if (current.phase != ChaharBargPhase.WAVE_DEAL_PENDING) {
            return GameTransitionOutcome.Rejected("CB_NOT_WAVE_DEAL_PENDING")
        }
        if (cmd.handIndex != current.handIndex || cmd.waveIndex != current.currentWaveIndex + 1) {
            return GameTransitionOutcome.Rejected("CB_WAVE_INDEX_MISMATCH")
        }
        val epoch = current.currentEpoch
            ?: return GameTransitionOutcome.Rejected("CB_MISSING_DECK_EPOCH")
        if (cmd.deliveries.size != current.activePlayerIds.size ||
            cmd.deliveries.map { it.targetPlayerId }.toSet() != current.activePlayerIds
        ) {
            return GameTransitionOutcome.Rejected("CB_WAVE_DELIVERY_SET_MISMATCH")
        }

        var cursor = epoch.nextDrawCursor
        var expectedSeq = current.nextDrawSeq
        val updatedHands = LinkedHashMap<PlayerId, List<DeckSlotRef>>(cmd.deliveries.size)
        val updatedCounts = LinkedHashMap<PlayerId, Int>(cmd.deliveries.size)

        val sortedDeliveries = cmd.deliveries.sortedBy { it.targetPlayerId.value }
        for (delivery in sortedDeliveries) {
            if (delivery.drawSeq != expectedSeq) {
                return GameTransitionOutcome.Rejected("CB_WAVE_DRAW_SEQ_MISMATCH")
            }
            if (delivery.sealedHandCiphertext.isEmpty() ||
                delivery.slotRefs.size != ChaharBargConstants.CARDS_PER_WAVE
            ) {
                return GameTransitionOutcome.Rejected("CB_WAVE_HAND_SIZE_OR_CIPHER_INVALID")
            }
            val expectedRefs = (cursor until cursor + ChaharBargConstants.CARDS_PER_WAVE).map { idx ->
                DeckSlotRef(epoch.deckEpoch, idx)
            }
            if (delivery.slotRefs != expectedRefs || cursor + ChaharBargConstants.CARDS_PER_WAVE > epoch.totalSlots) {
                return GameTransitionOutcome.Rejected("CB_WAVE_SLOTS_NOT_SEQUENTIAL")
            }
            updatedHands[delivery.targetPlayerId] = delivery.slotRefs
            updatedCounts[delivery.targetPlayerId] = ChaharBargConstants.CARDS_PER_WAVE
            cursor += ChaharBargConstants.CARDS_PER_WAVE
            expectedSeq += 1
        }

        val nextEpoch = epoch.copy(nextDrawCursor = cursor)
        val nextPhase = if (current.config.mode == ChaharBargMode.OPEN_FACE) {
            ChaharBargPhase.WAVE_ROUBAZ_EXPOSE
        } else {
            ChaharBargPhase.PLAYING
        }

        _state = current.copy(
            phase = nextPhase,
            currentEpoch = nextEpoch,
            waveDeliveries = current.waveDeliveries + sortedDeliveries,
            currentWaveIndex = cmd.waveIndex,
            nextDrawSeq = expectedSeq,
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            roubazExposedCardsByPlayer = emptyMap(),
            turnCounter = current.turnCounter + 1,
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = if (nextPhase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) {
                "موج ${PersianDigits.format(cmd.waveIndex)} از ${PersianDigits.format(current.totalWavesInHand)} پخش شد — هر بازیکن یک کارت رو کند."
            } else {
                "موج ${PersianDigits.format(cmd.waveIndex)} از ${PersianDigits.format(current.totalWavesInHand)} برای همه بازیکنان پخش شد."
            }
        )
        return GameTransitionOutcome.Applied("CB_WAVE_COMMITTED:${cmd.waveIndex}")
    }

    private fun applyExposeRoubazCard(
        context: GameSessionContext,
        cmd: ChaharBargCommand.ExposeRoubazCard
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) {
            return GameTransitionOutcome.Rejected("CB_NOT_ROUBAZ_EXPOSE_PHASE")
        }
        if (cmd.waveIndex != current.currentWaveIndex) {
            return GameTransitionOutcome.Rejected("CB_ROUBAZ_WAVE_MISMATCH")
        }
        if (cmd.playerId !in current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("CB_ROUBAZ_PLAYER_NOT_ACTIVE")
        }
        if (cmd.playerId in current.roubazExposedCardsByPlayer.keys) {
            return GameTransitionOutcome.Rejected("CB_ROUBAZ_ALREADY_EXPOSED")
        }
        val playerHand = current.handSlotRefsByPlayer[cmd.playerId].orEmpty()
        if (cmd.entry.slotRef !in playerHand) {
            return GameTransitionOutcome.Rejected("CB_ROUBAZ_CARD_NOT_IN_HAND")
        }
        val expectedCommitment = current.slotCommitmentFor(cmd.entry.slotRef)
            ?: return GameTransitionOutcome.Rejected("CB_ROUBAZ_SLOT_NOT_COMMITTED")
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
            return GameTransitionOutcome.Rejected("CB_ROUBAZ_COMMITMENT_INVALID")
        }

        val exposedCard = StandardPlayingCard.fromCode(cmd.entry.cardCode)
        val updatedRoubaz = current.roubazExposedCardsByPlayer.toMutableMap().apply {
            this[cmd.playerId] = ChaharBargSlotCard(cmd.entry.slotRef, exposedCard)
        }
        val allExposed = current.activePlayerIds.all { it in updatedRoubaz.keys }

        _state = current.copy(
            phase = if (allExposed) ChaharBargPhase.PLAYING else ChaharBargPhase.WAVE_ROUBAZ_EXPOSE,
            roubazExposedCardsByPlayer = updatedRoubaz,
            turnCounter = if (allExposed) current.turnCounter + 1 else current.turnCounter,
            turnStartedAtLogicalMs = if (allExposed) cmd.nowLogicalMs else current.turnStartedAtLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = if (allExposed) {
                "تمام کارت‌های روباز موج ${PersianDigits.format(current.currentWaveIndex)} مشخص شدند — نوبت بازی!"
            } else {
                "کارت روباز ${exposedCard.displayTitleFa()} ثبت شد."
            }
        )
        return GameTransitionOutcome.Applied(
            if (allExposed) "CB_ROUBAZ_COMPLETE" else "CB_ROUBAZ_EXPOSED:${exposedCard.toCode()}"
        )
    }

    private fun applyPlayCard(
        context: GameSessionContext,
        cmd: ChaharBargCommand.PlayCard
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != ChaharBargPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("CB_NOT_PLAYING")
        }
        if (cmd.playerId != current.currentTurnPlayerId || cmd.playerId !in current.activePlayerIds) {
            return GameTransitionOutcome.Rejected("CB_NOT_PLAYERS_TURN")
        }
        val handSlots = current.handSlotRefsByPlayer[cmd.playerId].orEmpty()
        if (cmd.entry.slotRef !in handSlots) {
            return GameTransitionOutcome.Rejected("CB_CARD_NOT_IN_HAND")
        }
        val expectedCommitment = current.slotCommitmentFor(cmd.entry.slotRef)
            ?: return GameTransitionOutcome.Rejected("CB_SLOT_NOT_COMMITTED")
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
            return GameTransitionOutcome.Rejected("CB_FORGED_CARD_PROOF")
        }

        val playedCard = StandardPlayingCard.fromCode(cmd.entry.cardCode)
        if (!ChaharBargCaptureRules.isCaptureSubsetValid(
                playedCard = playedCard,
                tableCards = current.tableCards,
                selectedTableSlotRefs = cmd.capturedTableSlotRefs,
                limitMaxThreeCardsPerCapture = current.config.limitMaxThreeCardsPerCapture
            )
        ) {
            val code = if (playedCard.rank == PlayingRank.JACK) {
                if (cmd.capturedTableSlotRefs.any { ref ->
                        current.tableCards.firstOrNull { it.slotRef == ref }?.card?.rank in
                            setOf(PlayingRank.QUEEN, PlayingRank.KING)
                    }
                ) {
                    "CB_JACK_CANNOT_CAPTURE_ROYAL"
                } else {
                    "CB_JACK_MUST_CAPTURE_ALL_NUMERIC_AND_JACKS"
                }
            } else {
                "CB_INVALID_CAPTURE_SUBSET"
            }
            return GameTransitionOutcome.Rejected(code)
        }

        val remainingHand = handSlots.filter { it != cmd.entry.slotRef }
        val updatedHands = current.handSlotRefsByPlayer.toMutableMap().apply {
            this[cmd.playerId] = remainingHand
        }
        val updatedCounts = current.handCountsByPlayer.toMutableMap().apply {
            this[cmd.playerId] = remainingHand.size
        }
        val updatedRoubaz = if (current.roubazExposedCardsByPlayer[cmd.playerId]?.slotRef == cmd.entry.slotRef) {
            current.roubazExposedCardsByPlayer - cmd.playerId
        } else {
            current.roubazExposedCardsByPlayer
        }

        val capturedSet = cmd.capturedTableSlotRefs.toSet()
        val capturedTableCards = current.tableCards.filter { it.slotRef in capturedSet }
        val remainingTableCards: List<ChaharBargSlotCard>
        val scorerKey = current.scorerKeyFor(cmd.playerId)
        val updatedCaptured = current.capturedCardsByScorer.toMutableMap()
        var nextLastCapturer = current.lastCapturerScorerKey
        val nextTurnCounter = current.turnCounter + 1

        if (capturedTableCards.isEmpty()) {
            remainingTableCards = current.tableCards + ChaharBargSlotCard(cmd.entry.slotRef, playedCard)
        } else {
            remainingTableCards = current.tableCards.filterNot { it.slotRef in capturedSet }
            val existing = updatedCaptured[scorerKey].orEmpty()
            updatedCaptured[scorerKey] = existing + capturedTableCards.map { it.card } + playedCard
            nextLastCapturer = scorerKey
        }

        val allActiveHandsEmpty = current.activePlayerIds.all { updatedHands[it].orEmpty().isEmpty() }
        val neededNextWaveSlots = current.activePlayerIds.size * ChaharBargConstants.CARDS_PER_WAVE
        val hasMoreWaves = current.currentWaveIndex < current.totalWavesInHand &&
            (current.currentEpoch?.remainingDrawSlots ?: 0) >= neededNextWaveSlots
        val isFinalTurnOfHand = allActiveHandsEmpty && !hasMoreWaves

        val updatedNormalSurs = current.normalSurCountsByScorer.toMutableMap()
        val updatedJackSurs = current.jackSurCountsByScorer.toMutableMap()
        var newSurEvent: ChaharBargLastSurEvent? = null

        val tableCleared = capturedTableCards.isNotEmpty() && remainingTableCards.isEmpty()
        val isFinalWave = !hasMoreWaves
        val isLastCardOfCurrentWave = allActiveHandsEmpty
        val eligibleForSur = tableCleared &&
            !isFinalTurnOfHand &&
            (current.config.allowSurOnFinalWave || !isFinalWave) &&
            (current.config.allowSurOnLastCardOfWave || !isLastCardOfCurrentWave)

        if (eligibleForSur) {
            val surLockApplies = current.config.targetWinScore == 62 ||
                (current.config.mode == ChaharBargMode.CLASSIC_62 && current.config.targetWinScore in 62..65)
            val blockedBySixtyTwoRule =
                surLockApplies &&
                    (current.cumulativeScoresByScorer[scorerKey] ?: 0) >= ChaharBargConstants.SUR_DISABLE_THRESHOLD_62
            if (!blockedBySixtyTwoRule) {
                if (playedCard.rank == PlayingRank.JACK) {
                    val singleTableJack = current.tableCards.size == 1 &&
                        current.tableCards.first().card.rank == PlayingRank.JACK
                    val jackEligible = current.config.allowJackSurTenPoints &&
                        (!current.config.requireSingleJackForJackSur || singleTableJack)
                    if (jackEligible) {
                        val opponentToCancel = if (current.config.cancelOpponentSurOnSur) {
                            allScorerKeys.firstOrNull { key ->
                                key != scorerKey && (updatedJackSurs[key] ?: 0) > 0
                            }
                        } else null
                        if (opponentToCancel != null) {
                            updatedJackSurs[opponentToCancel] = (updatedJackSurs[opponentToCancel] ?: 1) - 1
                        } else {
                            updatedJackSurs[scorerKey] = (updatedJackSurs[scorerKey] ?: 0) + 1
                        }
                        newSurEvent = ChaharBargLastSurEvent(
                            playerId = cmd.playerId,
                            scorerKey = scorerKey,
                            pointsAwarded = ChaharBargConstants.SUR_JACK_POINTS,
                            isJackSur = true,
                            waveIndex = current.currentWaveIndex,
                            turnCounter = nextTurnCounter,
                            cancelledOpponentSur = opponentToCancel != null
                        )
                    }
                } else {
                    val opponentToCancel = if (current.config.cancelOpponentSurOnSur) {
                        allScorerKeys.firstOrNull { key ->
                            key != scorerKey && (updatedNormalSurs[key] ?: 0) > 0
                        }
                    } else null
                    if (opponentToCancel != null) {
                        updatedNormalSurs[opponentToCancel] = (updatedNormalSurs[opponentToCancel] ?: 1) - 1
                    } else {
                        updatedNormalSurs[scorerKey] = (updatedNormalSurs[scorerKey] ?: 0) + 1
                    }
                    newSurEvent = ChaharBargLastSurEvent(
                        playerId = cmd.playerId,
                        scorerKey = scorerKey,
                        pointsAwarded = ChaharBargConstants.SUR_STANDARD_POINTS,
                        isJackSur = false,
                        waveIndex = current.currentWaveIndex,
                        turnCounter = nextTurnCounter,
                        cancelledOpponentSur = opponentToCancel != null
                    )
                }
            }
        }

        val bannerFa = buildString {
            append(playedCard.displayTitleFa())
            if (capturedTableCards.isEmpty()) {
                append(" روی زمین انداخته شد.")
            } else {
                append(" با ${capturedTableCards.size} کارت زمین جمع شد")
                if (newSurEvent != null) {
                    when {
                        newSurEvent.cancelledOpponentSur && newSurEvent.isJackSur ->
                            append(" — سور سرباز (حذف سور حریف)!")
                        newSurEvent.cancelledOpponentSur ->
                            append(" — سور (حذف سور حریف)!")
                        newSurEvent.isJackSur ->
                            append(" — سور سرباز (+۱۰ امتیاز)!")
                        else ->
                            append(" — سور (+۵ امتیاز)!")
                    }
                } else {
                    append(".")
                }
            }
        }

        val nextTurn = nextSeat(current.seatOrder, cmd.playerId)
        val baseNextState = current.copy(
            handSlotRefsByPlayer = updatedHands,
            handCountsByPlayer = updatedCounts,
            roubazExposedCardsByPlayer = updatedRoubaz,
            tableCards = remainingTableCards,
            capturedCardsByScorer = updatedCaptured,
            normalSurCountsByScorer = updatedNormalSurs,
            jackSurCountsByScorer = updatedJackSurs,
            lastCapturerScorerKey = nextLastCapturer,
            lastSurEvent = newSurEvent ?: current.lastSurEvent,
            turnCounter = nextTurnCounter,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = bannerFa
        )

        if (!allActiveHandsEmpty) {
            _state = baseNextState.copy(currentTurnPlayerId = nextTurn)
            return GameTransitionOutcome.Applied("CB_CARD_PLAYED:${playedCard.toCode()}")
        }

        if (hasMoreWaves) {
            _state = baseNextState.copy(
                phase = ChaharBargPhase.WAVE_DEAL_PENDING,
                currentTurnPlayerId = nextTurn,
                roubazExposedCardsByPlayer = emptyMap(),
                phaseStartedAtLogicalMs = cmd.nowLogicalMs,
                lastActionBannerFa = "$bannerFa موج ${PersianDigits.format(current.currentWaveIndex)} پایان یافت — پخش موج بعدی..."
            )
            return GameTransitionOutcome.Applied("CB_WAVE_COMPLETED:${current.currentWaveIndex}")
        }

        _state = finalizeCompletedHand(
            baseState = baseNextState.copy(currentTurnPlayerId = null),
            currentTableCards = remainingTableCards,
            capturedByScorer = updatedCaptured,
            normalSurs = updatedNormalSurs,
            jackSurs = updatedJackSurs,
            lastCapturerKey = nextLastCapturer,
            lastSurEvent = newSurEvent ?: current.lastSurEvent,
            nowLogicalMs = cmd.nowLogicalMs,
            finishPrefixFa = "تکمیل دست ${PersianDigits.format(current.handIndex)}"
        )
        return GameTransitionOutcome.Applied("CB_HAND_COMPLETED:${current.handIndex}")
    }

    private fun applyExpireTurnTimer(
        context: GameSessionContext,
        cmd: ChaharBargCommand.ExpireTurnTimer
    ): GameTransitionOutcome {
        val current = _state
        val timerMs = current.config.turnTimerMs
            ?: return GameTransitionOutcome.Rejected("CB_TIMER_DISABLED")
        if (cmd.expectedPhase != current.phase ||
            cmd.expectedWaveIndex != current.currentWaveIndex ||
            cmd.expectedTurnCounter != current.turnCounter
        ) {
            return GameTransitionOutcome.Rejected("CB_TIMER_STATE_MISMATCH")
        }
        val startedAt = if (current.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) {
            current.phaseStartedAtLogicalMs
        } else {
            current.turnStartedAtLogicalMs
        }
        if (cmd.nowLogicalMs < startedAt + timerMs) {
            return GameTransitionOutcome.Rejected("CB_TIMER_NOT_EXPIRED")
        }

        return when (current.phase) {
            ChaharBargPhase.WAVE_ROUBAZ_EXPOSE -> {
                val missing = current.activePlayerIds
                    .filter { it !in current.roubazExposedCardsByPlayer.keys }
                    .sortedBy { it.value }
                if (cmd.fallbackEntriesByPlayer.keys != missing.toSet()) {
                    return GameTransitionOutcome.Rejected("CB_ROUBAZ_TIMEOUT_PLAYER_MISMATCH")
                }
                val deckCtx = CardDeckContext(context.roomId, gameId, current.matchId, current.handIndex)
                val updatedRoubaz = current.roubazExposedCardsByPlayer.toMutableMap()
                for (pid in missing) {
                    val entry = cmd.fallbackEntriesByPlayer[pid]!!
                    if (entry.slotRef !in current.handSlotRefsByPlayer[pid].orEmpty()) {
                        return GameTransitionOutcome.Rejected("CB_ROUBAZ_TIMEOUT_SLOT_NOT_IN_HAND")
                    }
                    val expectedHash = current.slotCommitmentFor(entry.slotRef)
                        ?: return GameTransitionOutcome.Rejected("CB_ROUBAZ_TIMEOUT_NO_COMMITMENT")
                    if (!CardDeckCommitment.verifySlotCommitment(
                            expectedHash = expectedHash,
                            context = deckCtx,
                            deckEpoch = entry.deckEpoch,
                            slotIndex = entry.slotIndex,
                            cardCode = entry.cardCode,
                            salt = entry.salt
                        )
                    ) {
                        return GameTransitionOutcome.Rejected("CB_ROUBAZ_TIMEOUT_INVALID_PROOF")
                    }
                    updatedRoubaz[pid] = ChaharBargSlotCard(
                        entry.slotRef,
                        StandardPlayingCard.fromCode(entry.cardCode)
                    )
                }
                _state = current.copy(
                    phase = ChaharBargPhase.PLAYING,
                    roubazExposedCardsByPlayer = updatedRoubaz,
                    turnCounter = current.turnCounter + 1,
                    turnStartedAtLogicalMs = cmd.nowLogicalMs,
                    lastEventLogicalMs = cmd.nowLogicalMs,
                    lastActionBannerFa = "زمان انتخاب روباز پایان یافت و کارت‌های باقیمانده به‌صورت خودکار رو شدند."
                )
                GameTransitionOutcome.Applied("CB_ROUBAZ_TIMED_OUT")
            }
            ChaharBargPhase.PLAYING -> {
                val turnPlayer = current.currentTurnPlayerId
                    ?: return GameTransitionOutcome.Rejected("CB_NO_TURN_PLAYER")
                val entry = cmd.fallbackEntriesByPlayer[turnPlayer]
                    ?: return GameTransitionOutcome.Rejected("CB_TIMEOUT_MISSING_TURN_ENTRY")
                applyPlayCard(
                    context = context,
                    cmd = ChaharBargCommand.PlayCard(
                        playerId = turnPlayer,
                        entry = entry,
                        capturedTableSlotRefs = cmd.capturedTableSlotRefs,
                        nowLogicalMs = cmd.nowLogicalMs
                    )
                )
            }
            else -> GameTransitionOutcome.Rejected("CB_TIMER_NOT_APPLICABLE")
        }
    }

    private fun applyAdvanceToNextHand(cmd: ChaharBargCommand.AdvanceToNextHand): GameTransitionOutcome {
        val current = _state
        if (current.phase != ChaharBargPhase.HAND_RESULTS || cmd.completedHandIndex != current.handIndex) {
            return GameTransitionOutcome.Rejected("CB_NOT_IN_HAND_RESULTS")
        }
        val nextHand = current.handIndex + 1
        val rotatedSeats = if (current.seatOrder.size > 1) {
            current.seatOrder.drop(1) + current.seatOrder.first()
        } else {
            current.seatOrder
        }
        val nextDealer = rotatedSeats.firstOrNull()
        val nextStarter = rotatedSeats.getOrNull(1 % rotatedSeats.size.coerceAtLeast(1))

        _state = current.copy(
            handIndex = nextHand,
            phase = ChaharBargPhase.HAND_DEAL_PENDING,
            seatOrder = rotatedSeats,
            dealerPlayerId = nextDealer,
            startingPlayerId = nextStarter,
            currentEpoch = null,
            sealedInitialHandsByPlayer = emptyMap(),
            waveDeliveries = emptyList(),
            currentWaveIndex = 1,
            totalWavesInHand = 0,
            handSlotRefsByPlayer = emptyMap(),
            handCountsByPlayer = emptyMap(),
            roubazExposedCardsByPlayer = emptyMap(),
            tableCards = emptyList(),
            capturedCardsByScorer = allScorerKeys.associateWith { emptyList() },
            normalSurCountsByScorer = allScorerKeys.associateWith { 0 },
            jackSurCountsByScorer = allScorerKeys.associateWith { 0 },
            lastCapturerScorerKey = null,
            lastSurEvent = null,
            currentTurnPlayerId = null,
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            turnStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = cmd.nowLogicalMs,
            lastActionBannerFa = "آماده‌سازی دست ${PersianDigits.format(nextHand)} و چرخش نوبت..."
        )
        return GameTransitionOutcome.Applied("CB_ADVANCED_TO_HAND:$nextHand")
    }

    private fun applyCancelDealerUnavailable(
        cmd: ChaharBargCommand.CancelHandDealerUnavailable
    ): GameTransitionOutcome {
        val current = _state
        if (cmd.handIndex != current.handIndex || !current.dealerUnavailable) {
            return GameTransitionOutcome.Rejected("CB_DEALER_STILL_AVAILABLE")
        }
        if (current.phase == ChaharBargPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("CB_ALREADY_FINISHED")
        }
        val standings = computeStandings(current.cumulativeScoresByPlayer, initialSortedActive)
        _state = current.copy(
            phase = ChaharBargPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            standings = standings,
            lastActionBannerFa = "پخش‌کننده کارت‌ها از اتاق خارج شد و مسابقه با حفظ امتیازات قبلی پایان یافت."
        )
        return GameTransitionOutcome.Applied("CB_CANCELLED_DEALER_UNAVAILABLE")
    }

    // -------------------------------------------------------------------------
    // Hand Scoring & Helpers
    // -------------------------------------------------------------------------

    private fun finalizeCompletedHand(
        baseState: ChaharBargMatchState,
        currentTableCards: List<ChaharBargSlotCard>,
        capturedByScorer: Map<String, List<StandardPlayingCard>>,
        normalSurs: Map<String, Int>,
        jackSurs: Map<String, Int>,
        lastCapturerKey: String?,
        lastSurEvent: ChaharBargLastSurEvent?,
        nowLogicalMs: Long,
        finishPrefixFa: String
    ): ChaharBargMatchState {
        val finalCaptured = capturedByScorer.toMutableMap()
        val sweptCards = currentTableCards.map { it.card }
        if (sweptCards.isNotEmpty() && lastCapturerKey != null) {
            finalCaptured[lastCapturerKey] = finalCaptured[lastCapturerKey].orEmpty() + sweptCards
        }

        val breakdowns = computeHandBreakdowns(
            isTeamMode = baseState.isTeamMode,
            scorerKeys = allScorerKeys,
            teamAssignments = baseState.teamAssignmentsByPlayer,
            players = initialSortedActive,
            capturedByScorer = finalCaptured,
            normalSurs = normalSurs,
            jackSurs = jackSurs,
            previousCumulative = baseState.cumulativeScoresByScorer
        )

        val newCumulativeByScorer = baseState.cumulativeScoresByScorer.toMutableMap()
        for (bd in breakdowns) {
            newCumulativeByScorer[bd.scorerKey] = bd.cumulativeAfterHand
        }

        val newCumulativeByPlayer = LinkedHashMap<PlayerId, Int>(initialSortedActive.size)
        for (pid in initialSortedActive) {
            val sKey = baseState.scorerKeyFor(pid)
            newCumulativeByPlayer[pid] = newCumulativeByScorer[sKey] ?: 0
        }

        val targetScore = baseState.config.targetWinScore
        val matchFinished = if (targetScore == 0) {
            true
        } else {
            newCumulativeByScorer.values.any { it >= targetScore }
        }

        val handSummary = ChaharBargHandScoreBreakdown(
            handIndex = baseState.handIndex,
            isTeamMode = baseState.isTeamMode,
            lastCapturerScorerKey = lastCapturerKey,
            leftoverTableCardsSwept = sweptCards,
            scorerBreakdowns = breakdowns,
            finishReasonFa = finishPrefixFa
        )

        val standings = computeStandings(newCumulativeByPlayer, initialSortedActive)
        return baseState.copy(
            phase = if (matchFinished) ChaharBargPhase.MATCH_FINISHED else ChaharBargPhase.HAND_RESULTS,
            tableCards = emptyList(),
            capturedCardsByScorer = finalCaptured,
            lastSurEvent = lastSurEvent,
            cumulativeScoresByScorer = newCumulativeByScorer,
            cumulativeScoresByPlayer = newCumulativeByPlayer,
            completedHands = baseState.completedHands + handSummary,
            standings = standings,
            lastEventLogicalMs = nowLogicalMs,
            lastActionBannerFa = if (matchFinished) {
                "مسابقه «چهاربرگ / پاسور» با تعیین برنده به پایان رسید!"
            } else {
                "دست ${PersianDigits.format(baseState.handIndex)} پایان یافت — امتیازات ثبت شد و آماده دست بعدی است."
            }
        )
    }

    private fun nextSeat(seats: List<PlayerId>, current: PlayerId): PlayerId {
        if (seats.isEmpty()) return current
        val idx = seats.indexOf(current).let { if (it < 0) 0 else it }
        return seats[(idx + 1) % seats.size]
    }

    private fun nextSeatAfterRemoval(
        oldSeats: List<PlayerId>,
        remainingSeats: List<PlayerId>,
        removed: PlayerId
    ): PlayerId? {
        if (remainingSeats.isEmpty()) return null
        val oldIdx = oldSeats.indexOf(removed)
        if (oldIdx < 0) return remainingSeats.first()
        for (step in 1..oldSeats.size) {
            val candidate = oldSeats[(oldIdx + step) % oldSeats.size]
            if (candidate in remainingSeats) return candidate
        }
        return remainingSeats.first()
    }

    companion object {
        fun buildMatchId(matchSeed: ByteArray): String {
            val hex = matchSeed.take(8).joinToString("") { "%02x".format(it) }
            return "cb-$hex"
        }

        /**
         * محاسبه دقیق ۲۰ امتیاز استاندارد پاسور/چهاربرگ + سورها:
         * - بیشترین گشنیز (هفت خاج): ۷ امتیاز (در ۳ نفره اگر ۲ نفر با هم مساوی شوند، ۷ امتیاز به نفر سوم می‌رسد!)
         * - ۱۰ خشت: ۳ امتیاز
         * - ۲ خاج (گشنیز): ۲ امتیاز
         * - هر آس: ۱ امتیاز، هر سرباز: ۱ امتیاز
         * - سور عادی: +۵ امتیاز، سور سرباز (در صورت فعال‌بودن): +۱۰ امتیاز
         */
        fun computeHandBreakdowns(
            isTeamMode: Boolean,
            scorerKeys: List<String>,
            teamAssignments: Map<PlayerId, ChaharBargTeamId>,
            players: List<PlayerId>,
            capturedByScorer: Map<String, List<StandardPlayingCard>>,
            normalSurs: Map<String, Int>,
            jackSurs: Map<String, Int>,
            previousCumulative: Map<String, Int>
        ): List<ChaharBargScorerHandBreakdown> {
            val clubCounts = scorerKeys.associateWith { key ->
                capturedByScorer[key].orEmpty().count { it.suit == PlayingSuit.CLUBS }
            }
            val mostClubsWinnerKey: String? = resolveMostClubsWinner(scorerKeys, clubCounts)

            return scorerKeys.map { key ->
                val cards = capturedByScorer[key].orEmpty()
                val clubCount = clubCounts[key] ?: 0
                val mostClubsPts = if (key == mostClubsWinnerKey) ChaharBargConstants.MOST_CLUBS_POINTS else 0
                val hasTenDiamonds = cards.any { it.suit == PlayingSuit.DIAMONDS && it.rank == PlayingRank.TEN }
                val hasTwoClubs = cards.any { it.suit == PlayingSuit.CLUBS && it.rank == PlayingRank.TWO }
                val aceCount = cards.count { it.rank == PlayingRank.ACE }
                val jackCount = cards.count { it.rank == PlayingRank.JACK }
                val normalCount = normalSurs[key] ?: 0
                val jackSurCount = jackSurs[key] ?: 0

                val handTotal = mostClubsPts +
                    (if (hasTenDiamonds) ChaharBargConstants.TEN_DIAMONDS_POINTS else 0) +
                    (if (hasTwoClubs) ChaharBargConstants.TWO_CLUBS_POINTS else 0) +
                    (aceCount * ChaharBargConstants.ACE_POINTS) +
                    (jackCount * ChaharBargConstants.JACK_POINTS) +
                    (normalCount * ChaharBargConstants.SUR_STANDARD_POINTS) +
                    (jackSurCount * ChaharBargConstants.SUR_JACK_POINTS)

                val cumulativeAfter = (previousCumulative[key] ?: 0) + handTotal
                val members = if (isTeamMode) {
                    val tid = ChaharBargTeamId.fromWireCode(key)
                    players.filter { teamAssignments[it] == tid }
                } else {
                    players.filter { it.value == key }
                }
                val titleFa = if (isTeamMode) {
                    ChaharBargTeamId.fromWireCode(key).titleFa
                } else {
                    "بازیکن"
                }

                ChaharBargScorerHandBreakdown(
                    scorerKey = key,
                    titleFa = titleFa,
                    memberPlayerIds = members,
                    capturedCount = cards.size,
                    clubCount = clubCount,
                    mostClubsPoints = mostClubsPts,
                    hasTenDiamonds = hasTenDiamonds,
                    hasTwoClubs = hasTwoClubs,
                    aceCount = aceCount,
                    jackCount = jackCount,
                    normalSurCount = normalCount,
                    jackSurCount = jackSurCount,
                    handTotalPoints = handTotal,
                    cumulativeAfterHand = cumulativeAfter
                )
            }
        }

        fun resolveMostClubsWinner(
            scorerKeys: List<String>,
            clubCounts: Map<String, Int>
        ): String? {
            if (scorerKeys.isEmpty()) return null
            val maxClubs = scorerKeys.maxOfOrNull { clubCounts[it] ?: 0 } ?: 0
            if (maxClubs <= 0) return null
            val topScorers = scorerKeys.filter { (clubCounts[it] ?: 0) == maxClubs }
            if (scorerKeys.size == 2) {
                return if (topScorers.size == 1 && maxClubs >= 7) topScorers.first() else null
            }
            if (scorerKeys.size == 3) {
                if (topScorers.size == 1) return topScorers.first()
                if (topScorers.size == 2) {
                    // قانون اصیل پاسور ۳ نفره: اگر دو بازیکن در خاج مساوی شوند، ۷ امتیاز به بازیکن سوم می‌رسد!
                    return scorerKeys.firstOrNull { it !in topScorers }
                }
            }
            return null
        }

        /**
         * رتبه‌بندی استاندارد چهاربرگ: بازیکن/تیم با **بیشترین امتیاز** رتبه نخست را دارد.
         */
        fun computeStandings(
            scoresByPlayer: Map<PlayerId, Int>,
            players: List<PlayerId>
        ): List<PlayerMatchStanding> {
            val allIds = (scoresByPlayer.keys + players).distinct()
            val sorted = allIds.sortedWith(
                compareByDescending<PlayerId> { scoresByPlayer[it] ?: 0 }.thenBy { it.value }
            )
            val result = ArrayList<PlayerMatchStanding>(sorted.size)
            var currentRank = 1
            var prevScore: Int? = null
            sorted.forEachIndexed { idx, pid ->
                val sc = scoresByPlayer[pid] ?: 0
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
