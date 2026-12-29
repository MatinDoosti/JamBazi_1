package com.example.game.tajershahr

import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * ماشین وضعیت ۱۰۰٪ قطعی و خالص Kotlin برای بازی «مونوپولی» (`tajer_shahr`, صفحه استاندارد ۴۰‌خانه‌ای ایرانی).
 *
 * ویژگی‌ها:
 * - صفحه کامل ۴۰ خانه‌ای (۲۲ شهر در ۸ گروه، ۴ ایستگاه، ۲ شرکت خدماتی، ۳ شانس، ۳ خزانه، ۲ مالیات، ۴ گوشه)
 * - مزایده زنده چندنفره (`StartAuction`, `PlaceAuctionBid`, `PassAuction`)
 * - معامله دوطرفه املاک و نقد (`ProposeTrade`, `AcceptTrade`, `RejectTrade`, `CancelTrade`)
 * - ساخت/فروش متوازن خانه و هتل، رهن و فک رهن (سود ۱۰٪ رو به بالا)، زندان و ۳ جفت پیاپی
 * - تله‌متری رویدادهای آماده انیمیشن برای UI فاز ۶۵
 * - بدون بن‌بست و قطعی با `SHA-256` + `SplitMix64`
 */
class TajerShahrStateMachine(
    config: TajerRulesConfig = TajerRulesConfig(),
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray = ByteArray(0),
    private val fixedDicePairs: List<Pair<Int, Int>>? = null
) : GameSessionStateMachine<TajerShahrState, TajerShahrCommand> {

    override val gameId: String = TajerShahrConstants.GAME_ID

    private var _state: TajerShahrState
    private var fixedDiceCursor: Int = 0

    init {
        val sortedParticipants = initialParticipants
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        val participantMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>(sortedParticipants.size)
        for (p in sortedParticipants) {
            participantMap[p.playerId] = p
        }

        val safeRules = config.copy(
            startingCash = config.startingCash.coerceIn(
                TajerShahrConstants.MIN_STARTING_CASH,
                TajerShahrConstants.MAX_STARTING_CASH
            ),
            maxRounds = if (config.maxRounds == 0) {
                0
            } else {
                config.maxRounds.coerceIn(
                    TajerShahrConstants.MIN_FINITE_MAX_ROUNDS,
                    TajerShahrConstants.MAX_FINITE_MAX_ROUNDS
                )
            },
            goSalary = config.goSalary.coerceIn(
                TajerShahrConstants.MIN_GO_SALARY,
                TajerShahrConstants.MAX_GO_SALARY
            )
        )

        var rng = deriveInitialRngState(safeRules.matchSeed, matchSeed)
        val chanceOrderAndRng = shuffleDeterministic(
            items = TajerShahrBoardAndDecks.chanceCards.map { it.id },
            rngState = rng
        )
        rng = chanceOrderAndRng.second
        val treasuryOrderAndRng = shuffleDeterministic(
            items = TajerShahrBoardAndDecks.treasuryCards.map { it.id },
            rngState = rng
        )
        rng = treasuryOrderAndRng.second

        val players = sortedParticipants.map { snap ->
            TajerPlayerState(
                playerId = snap.playerId.value,
                displayName = snap.displayName,
                cash = safeRules.startingCash,
                isBankrupt = !snap.isActive,
                bankruptOrder = if (!snap.isActive) 1 else 0
            )
        }

        val activeCount = players.count { !it.isBankrupt }
        val firstActive = players.indexOfFirst { !it.isBankrupt }.coerceAtLeast(0)
        val finishedEarly = activeCount < TajerShahrConstants.MIN_PLAYERS

        val baseState = TajerShahrState(
            rules = safeRules,
            players = players,
            properties = emptyMap(),
            activePlayerIndex = firstActive,
            phase = if (finishedEarly) TajerTurnPhase.MATCH_FINISHED else TajerTurnPhase.AWAITING_ROLL,
            roundNumber = 1,
            turnNumber = 1,
            consecutiveDoubles = 0,
            lastDice = null,
            pendingBuyTileIndex = null,
            pendingDebt = null,
            chanceDeckOrder = chanceOrderAndRng.first,
            chanceCursor = 0,
            treasuryDeckOrder = treasuryOrderAndRng.first,
            treasuryCursor = 0,
            rngState = rng,
            lastEvent = null,
            recentEvents = emptyList(),
            winnerIds = emptyList(),
            endReason = if (finishedEarly) TajerEndReason.INSUFFICIENT_ACTIVE_PLAYERS else null,
            standings = emptyList(),
            participants = participantMap
        )

        val standings = computeStandings(baseState)
        _state = if (finishedEarly) {
            baseState.copy(
                standings = standings,
                winnerIds = standings.filter { it.rank == 1 }.map { it.playerId }
            )
        } else {
            baseState.copy(standings = standings)
        }
    }

    override val state: TajerShahrState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == TajerTurnPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.toPlayerMatchStandings()

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: TajerShahrCommand
    ): GameTransitionOutcome {
        val current = _state
        val expectedActor = when (command) {
            is TajerShahrCommand.PlaceAuctionBid,
            TajerShahrCommand.PassAuction -> current.pendingAuction?.currentBidderId
            TajerShahrCommand.AcceptTrade,
            TajerShahrCommand.RejectTrade -> current.pendingTrade?.targetPlayerId
            TajerShahrCommand.CancelTrade -> current.pendingTrade?.proposerId
            else -> current.activePlayer?.playerId
        } ?: return GameTransitionOutcome.Rejected("TS_NO_ACTIVE_PLAYER")
        return applyCommandForPlayer(expectedActor, command)
    }

    fun applyCommandForPlayer(
        actorPlayerId: String,
        command: TajerShahrCommand
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase == TajerTurnPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("TS_MATCH_FINISHED")
        }
        val actor = current.playerById(actorPlayerId)
            ?: return GameTransitionOutcome.Rejected("TS_UNKNOWN_PLAYER")
        if (actor.isBankrupt) {
            return GameTransitionOutcome.Rejected("TS_PLAYER_BANKRUPT")
        }

        // Sub-phase authorization for Auction & Trade
        when (command) {
            is TajerShahrCommand.PlaceAuctionBid -> return handlePlaceAuctionBid(current, actor, command.amount)
            TajerShahrCommand.PassAuction -> return handlePassAuction(current, actor)
            TajerShahrCommand.AcceptTrade -> return handleAcceptTrade(current, actor)
            TajerShahrCommand.RejectTrade -> return handleRejectTrade(current, actor)
            TajerShahrCommand.CancelTrade -> return handleCancelTrade(current, actor)
            else -> {
                val active = current.activePlayer
                    ?: return GameTransitionOutcome.Rejected("TS_NO_ACTIVE_PLAYER")
                if (active.playerId != actorPlayerId) {
                    return GameTransitionOutcome.Rejected("TS_NOT_YOUR_TURN")
                }
            }
        }

        return when (command) {
            TajerShahrCommand.RollDice -> handleRollDice(current, actor)
            TajerShahrCommand.BuyProperty -> handleBuyProperty(current, actor)
            TajerShahrCommand.SkipBuyProperty -> handleSkipBuyProperty(current, actor)
            TajerShahrCommand.StartAuction -> handleStartAuction(current, actor)
            is TajerShahrCommand.ProposeTrade -> handleProposeTrade(current, actor, command)
            is TajerShahrCommand.BuildHouse -> handleBuildHouse(current, actor, command.tileIndex)
            is TajerShahrCommand.SellHouse -> handleSellHouse(current, actor, command.tileIndex)
            is TajerShahrCommand.MortgageProperty -> handleMortgageProperty(current, actor, command.tileIndex)
            is TajerShahrCommand.UnmortgageProperty -> handleUnmortgageProperty(current, actor, command.tileIndex)
            TajerShahrCommand.PayJailFine -> handlePayJailFine(current, actor)
            TajerShahrCommand.UseJailFreeCard -> handleUseJailFreeCard(current, actor)
            TajerShahrCommand.PayDebt -> handlePayDebt(current, actor)
            TajerShahrCommand.DeclareBankruptcy -> handleDeclareBankruptcy(current, actor)
            TajerShahrCommand.EndTurn -> handleEndTurn(current, actor)
        }
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        val current = _state
        val existing = current.participants[playerId] ?: return null
        if (existing.status == newStatus) return null

        val updatedParticipants = LinkedHashMap(current.participants)
        updatedParticipants[playerId] = existing.copy(status = newStatus)

        if (current.phase == TajerTurnPhase.MATCH_FINISHED || newStatus == ParticipantStatus.ACTIVE) {
            _state = current.copy(participants = updatedParticipants)
            return GameTransitionOutcome.Applied("TS_PARTICIPANT_UPDATED")
        }

        val player = current.playerById(playerId.value)
        if (player == null || player.isBankrupt) {
            _state = current.copy(participants = updatedParticipants)
            return GameTransitionOutcome.Applied("TS_PARTICIPANT_UPDATED")
        }

        var working = current.copy(participants = updatedParticipants)

        // Cancel pending trade if departed player is involved
        working.pendingTrade?.let { trade ->
            if (trade.proposerId == player.playerId || trade.targetPlayerId == player.playerId) {
                working = working.copy(pendingTrade = null, phase = trade.returnPhase)
            }
        }

        // Remove departed player from pending auction cleanly
        working.pendingAuction?.let { auction ->
            if (player.playerId in auction.activeBidderIds) {
                working = removeBidderFromAuction(working, auction, player.playerId)
            }
        }

        val afterBankrupt = bankruptPlayerToBankAndAdvance(
            state = working,
            debtorId = player.playerId,
            reasonSummaryFa = "${player.displayName} بازی را ترک کرد و املاک او آزاد شد."
        )
        _state = afterBankrupt
        return GameTransitionOutcome.Applied("TS_PARTICIPANT_LEFT_LIQUIDATED")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == TajerTurnPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("TS_ALREADY_FINISHED")
        }
        _state = finishMatch(current, TajerEndReason.EARLY_TERMINATION)
        return GameTransitionOutcome.Applied("TS_EARLY_TERMINATION")
    }

    // -------------------------------------------------------------------------
    // Roll Dice & Jail
    // -------------------------------------------------------------------------

    private fun handleRollDice(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_ROLL) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_ROLL")
        }

        val (dice, nextRng) = rollDicePair(current.rngState)
        val (d1, d2) = dice
        val isDoubles = d1 == d2
        val total = d1 + d2
        val diceSeq = current.eventSequenceId + 1
        val diceEvent = TajerDiceRollEvent(
            sequenceId = diceSeq,
            die1 = d1,
            die2 = d2,
            isDoubles = isDoubles,
            playerId = actor.playerId
        )

        // Jail branch
        if (actor.inJail) {
            if (isDoubles) {
                val freed = actor.copy(inJail = false, jailTurns = 0, turnsTaken = actor.turnsTaken + 1)
                val base = current.copy(
                    players = replacePlayer(current.players, freed),
                    lastDice = dice,
                    consecutiveDoubles = 0,
                    rngState = nextRng,
                    eventSequenceId = diceSeq,
                    lastDiceRoll = diceEvent
                )
                val moved = moveAndResolveLanding(
                    state = base,
                    actorId = freed.playerId,
                    steps = total,
                    dice = dice,
                    prefixFa = "${actor.displayName} جفت ${PersianDigits.format(d1)} آورد و از زندان آزاد شد؛ ",
                    cardDepth = 0
                )
                _state = refreshStandings(moved)
                return GameTransitionOutcome.Applied("TS_JAIL_ESCAPED_DOUBLES")
            }

            if (actor.jailTurns < TajerShahrConstants.MAX_JAIL_FAILED_ROLLS - 1) {
                val waited = actor.copy(
                    jailTurns = actor.jailTurns + 1,
                    turnsTaken = actor.turnsTaken + 1
                )
                val attemptFa = PersianDigits.format(waited.jailTurns)
                val updated = appendEvent(
                    current.copy(
                        players = replacePlayer(current.players, waited),
                        lastDice = dice,
                        consecutiveDoubles = 0,
                        phase = TajerTurnPhase.AWAITING_END_TURN,
                        rngState = nextRng,
                        eventSequenceId = diceSeq,
                        lastDiceRoll = diceEvent
                    ),
                    TajerEventRecord(
                        turnNumber = current.turnNumber,
                        actorId = actor.playerId,
                        summaryFa = "${actor.displayName} جفت نیاورد و در زندان ماند (تلاش $attemptFa از ۳).",
                        dice = dice
                    )
                )
                _state = refreshStandings(updated)
                return GameTransitionOutcome.Applied("TS_JAIL_WAIT")
            }

            // 3rd failed roll attempt -> mandatory fine of 50
            val fine = TajerShahrConstants.JAIL_FINE
            if (actor.cash >= fine) {
                val freedPaid = actor.copy(
                    cash = actor.cash - fine,
                    inJail = false,
                    jailTurns = 0,
                    turnsTaken = actor.turnsTaken + 1
                )
                val base = current.copy(
                    players = replacePlayer(current.players, freedPaid),
                    lastDice = dice,
                    consecutiveDoubles = 0,
                    rngState = nextRng,
                    eventSequenceId = diceSeq,
                    lastDiceRoll = diceEvent
                )
                val moved = moveAndResolveLanding(
                    state = base,
                    actorId = freedPaid.playerId,
                    steps = total,
                    dice = dice,
                    prefixFa = "${actor.displayName} پس از ۳ تلاش \u2066\$${PersianDigits.format(fine)}\u2069 جریمه داد و آزاد شد؛ ",
                    cardDepth = 0
                )
                _state = refreshStandings(moved)
                return GameTransitionOutcome.Applied("TS_JAIL_FORCED_FINE_PAID")
            }

            // Cannot afford forced jail fine -> debt resolution (moves on PayDebt)
            val updatedActor = actor.copy(turnsTaken = actor.turnsTaken + 1)
            val debt = TajerPendingDebt(
                debtorId = actor.playerId,
                creditorId = null,
                amount = fine,
                reasonFa = "جریمه آزادی از زندان (تلاش سوم)",
                releaseFromJailOnPay = true,
                pendingJailDice = dice
            )
            val updated = appendEvent(
                current.copy(
                    players = replacePlayer(current.players, updatedActor),
                    lastDice = dice,
                    consecutiveDoubles = 0,
                    pendingDebt = debt,
                    phase = TajerTurnPhase.AWAITING_DEBT_RESOLUTION,
                    rngState = nextRng,
                    eventSequenceId = diceSeq,
                    lastDiceRoll = diceEvent
                ),
                TajerEventRecord(
                    turnNumber = current.turnNumber,
                    actorId = actor.playerId,
                    summaryFa = "${actor.displayName} برای پرداخت جریمه \u2066\$${PersianDigits.format(fine)}\u2069 زندان با کمبود نقدینگی روبه‌رو شد.",
                    dice = dice
                )
            )
            _state = refreshStandings(updated)
            return GameTransitionOutcome.Applied("TS_JAIL_DEBT_REQUIRED")
        }

        // Normal branch: check 3rd consecutive double
        if (isDoubles && current.consecutiveDoubles >= 2) {
            val jailSeq = diceSeq + 1
            val jailReason = "سه جفت پیاپی"
            val jailed = actor.copy(
                position = TajerShahrConstants.JAIL_TILE_INDEX,
                inJail = true,
                jailTurns = 0,
                turnsTaken = actor.turnsTaken + 1
            )
            val updated = appendEvent(
                current.copy(
                    players = replacePlayer(current.players, jailed),
                    lastDice = dice,
                    consecutiveDoubles = 0,
                    phase = TajerTurnPhase.AWAITING_END_TURN,
                    rngState = nextRng,
                    eventSequenceId = jailSeq,
                    lastDiceRoll = diceEvent,
                    lastJailEvent = TajerJailEvent(jailSeq, actor.playerId, jailReason)
                ),
                TajerEventRecord(
                    turnNumber = current.turnNumber,
                    actorId = actor.playerId,
                    summaryFa = "${actor.displayName} سه بار پیاپی جفت آورد و مستقیم به زندان رفت!",
                    dice = dice
                )
            )
            _state = refreshStandings(updated)
            return GameTransitionOutcome.Applied("TS_TRIPLE_DOUBLE_JAILED")
        }

        val nextDoubles = if (isDoubles) current.consecutiveDoubles + 1 else 0
        val movedActor = actor.copy(turnsTaken = actor.turnsTaken + 1)
        val base = current.copy(
            players = replacePlayer(current.players, movedActor),
            lastDice = dice,
            consecutiveDoubles = nextDoubles,
            rngState = nextRng,
            eventSequenceId = diceSeq,
            lastDiceRoll = diceEvent
        )
        val moved = moveAndResolveLanding(
            state = base,
            actorId = movedActor.playerId,
            steps = total,
            dice = dice,
            prefixFa = "",
            cardDepth = 0
        )
        _state = refreshStandings(moved)
        return GameTransitionOutcome.Applied("TS_DICE_ROLLED")
    }

    // -------------------------------------------------------------------------
    // Buy / Skip / Live Auction
    // -------------------------------------------------------------------------

    private fun handleBuyProperty(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_BUY_DECISION) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_BUY")
        }
        val tileIndex = current.pendingBuyTileIndex
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_PROPERTY")
        val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
        if (!tile.isOwnable || current.properties.containsKey(tileIndex)) {
            return GameTransitionOutcome.Rejected("TS_PROPERTY_NOT_AVAILABLE")
        }
        if (actor.cash < tile.price) {
            return GameTransitionOutcome.Rejected("TS_INSUFFICIENT_CASH")
        }

        val updatedActor = actor.copy(cash = actor.cash - tile.price)
        val updatedProps = LinkedHashMap(current.properties)
        updatedProps[tileIndex] = TajerPropertyOwnership(ownerId = actor.playerId, level = 0, isMortgaged = false)

        val updated = appendEvent(
            current.copy(
                players = replacePlayer(current.players, updatedActor),
                properties = updatedProps,
                pendingBuyTileIndex = null,
                phase = TajerTurnPhase.AWAITING_END_TURN
            ),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} «${tile.nameFa}» را به قیمت \u2066\$${PersianDigits.format(tile.price)}\u2069 خرید.",
                dice = current.lastDice
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_PROPERTY_BOUGHT")
    }

    private fun handleSkipBuyProperty(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_BUY_DECISION) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_BUY")
        }
        val tileIndex = current.pendingBuyTileIndex
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_PROPERTY")
        val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
        val updated = appendEvent(
            current.copy(
                pendingBuyTileIndex = null,
                phase = TajerTurnPhase.AWAITING_END_TURN
            ),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} از خرید «${tile.nameFa}» صرف‌نظر کرد."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_PROPERTY_SKIPPED")
    }

    private fun handleStartAuction(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_BUY_DECISION) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_BUY")
        }
        val tileIndex = current.pendingBuyTileIndex
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_PROPERTY")
        val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
        if (!tile.isOwnable || current.properties.containsKey(tileIndex)) {
            return GameTransitionOutcome.Rejected("TS_PROPERTY_NOT_AVAILABLE")
        }

        // Build bidder list in turn order starting from active player
        val orderedBidders = ArrayList<String>()
        val count = current.players.size
        for (offset in 0 until count) {
            val p = current.players[(current.activePlayerIndex + offset) % count]
            if (!p.isBankrupt) orderedBidders += p.playerId
        }
        if (orderedBidders.size < 2) {
            val updated = appendEvent(
                current.copy(
                    pendingBuyTileIndex = null,
                    phase = TajerTurnPhase.AWAITING_END_TURN
                ),
                TajerEventRecord(
                    turnNumber = current.turnNumber,
                    actorId = actor.playerId,
                    summaryFa = "مزایده «${tile.nameFa}» به دلیل کافی نبودن شرکت‌کنندگان لغو شد."
                )
            )
            _state = refreshStandings(updated)
            return GameTransitionOutcome.Applied("TS_AUCTION_CANCELLED")
        }

        val auction = TajerAuctionState(
            tileIndex = tileIndex,
            currentBid = 0,
            highestBidderId = null,
            activeBidderIds = orderedBidders,
            currentBidderIndex = 0,
            returnPhase = TajerTurnPhase.AWAITING_END_TURN
        )
        val updated = appendEvent(
            current.copy(
                pendingBuyTileIndex = null,
                pendingAuction = auction,
                phase = TajerTurnPhase.AWAITING_AUCTION
            ),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "مزایده برای «${tile.nameFa}» آغاز شد! نوبت پیشنهاد ${current.playerById(orderedBidders[0])?.displayName.orEmpty()}."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_AUCTION_STARTED")
    }

    private fun handlePlaceAuctionBid(
        current: TajerShahrState,
        actor: TajerPlayerState,
        amount: Int
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_AUCTION) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_AUCTION")
        }
        val auction = current.pendingAuction
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_AUCTION")
        if (auction.currentBidderId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_YOUR_BID_TURN")
        }
        if (amount <= auction.currentBid) {
            return GameTransitionOutcome.Rejected("TS_BID_TOO_LOW")
        }
        if (actor.cash < amount) {
            return GameTransitionOutcome.Rejected("TS_INSUFFICIENT_CASH")
        }

        val tile = TajerShahrBoardAndDecks.tileAt(auction.tileIndex)
        if (auction.activeBidderIds.size == 1) {
            // Only bidder left wins immediately at this bid
            val wonState = finalizeAuctionWin(
                state = current,
                auction = auction.copy(currentBid = amount, highestBidderId = actor.playerId),
                winnerId = actor.playerId,
                winningBid = amount
            )
            _state = refreshStandings(wonState)
            return GameTransitionOutcome.Applied("TS_AUCTION_WON")
        }

        val nextIdx = (auction.currentBidderIndex + 1) % auction.activeBidderIds.size
        val nextAuction = auction.copy(
            currentBid = amount,
            highestBidderId = actor.playerId,
            currentBidderIndex = nextIdx
        )
        val updated = appendEvent(
            current.copy(pendingAuction = nextAuction),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} برای «${tile.nameFa}» پیشنهاد \u2066\$${PersianDigits.format(amount)}\u2069 داد."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_AUCTION_BID_PLACED")
    }

    private fun handlePassAuction(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_AUCTION) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_AUCTION")
        }
        val auction = current.pendingAuction
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_AUCTION")
        if (auction.currentBidderId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_YOUR_BID_TURN")
        }

        val afterPass = removeBidderFromAuction(current, auction, actor.playerId)
        _state = refreshStandings(afterPass)
        val code = if (afterPass.pendingAuction == null) "TS_AUCTION_CONCLUDED" else "TS_AUCTION_PASSED"
        return GameTransitionOutcome.Applied(code)
    }

    private fun removeBidderFromAuction(
        state: TajerShahrState,
        auction: TajerAuctionState,
        bidderId: String
    ): TajerShahrState {
        val tile = TajerShahrBoardAndDecks.tileAt(auction.tileIndex)
        val bidderName = state.playerById(bidderId)?.displayName ?: bidderId
        val removedIndex = auction.activeBidderIds.indexOf(bidderId)
        if (removedIndex < 0) return state

        val remaining = auction.activeBidderIds.filter { it != bidderId }
        if (remaining.isEmpty()) {
            val winnerId = auction.highestBidderId
            return if (winnerId != null && auction.currentBid > 0) {
                finalizeAuctionWin(state, auction, winnerId, auction.currentBid)
            } else {
                appendEvent(
                    state.copy(pendingAuction = null, phase = auction.returnPhase),
                    TajerEventRecord(
                        turnNumber = state.turnNumber,
                        actorId = bidderId,
                        summaryFa = "همه از مزایده «${tile.nameFa}» انصراف دادند؛ ملک آزاد ماند."
                    )
                )
            }
        }

        if (remaining.size == 1 && auction.highestBidderId != null && remaining[0] == auction.highestBidderId) {
            return finalizeAuctionWin(state, auction, auction.highestBidderId, auction.currentBid)
        }

        val nextIdx = when {
            removedIndex < auction.currentBidderIndex -> (auction.currentBidderIndex - 1) % remaining.size
            removedIndex == auction.currentBidderIndex -> auction.currentBidderIndex % remaining.size
            else -> auction.currentBidderIndex % remaining.size
        }
        val nextAuction = auction.copy(
            activeBidderIds = remaining,
            currentBidderIndex = nextIdx
        )
        return appendEvent(
            state.copy(pendingAuction = nextAuction),
            TajerEventRecord(
                turnNumber = state.turnNumber,
                actorId = bidderId,
                summaryFa = "$bidderName از مزایده «${tile.nameFa}» انصراف داد."
            )
        )
    }

    private fun finalizeAuctionWin(
        state: TajerShahrState,
        auction: TajerAuctionState,
        winnerId: String,
        winningBid: Int
    ): TajerShahrState {
        val tile = TajerShahrBoardAndDecks.tileAt(auction.tileIndex)
        val winner = state.playerById(winnerId)
            ?: return state.copy(pendingAuction = null, phase = auction.returnPhase)
        val paid = minOf(winner.cash, winningBid)
        val updatedPlayers = replacePlayer(state.players, winner.copy(cash = winner.cash - paid))
        val updatedProps = LinkedHashMap(state.properties)
        updatedProps[auction.tileIndex] = TajerPropertyOwnership(ownerId = winnerId, level = 0, isMortgaged = false)

        return appendEvent(
            state.copy(
                players = updatedPlayers,
                properties = updatedProps,
                pendingAuction = null,
                phase = auction.returnPhase
            ),
            TajerEventRecord(
                turnNumber = state.turnNumber,
                actorId = winnerId,
                summaryFa = "${winner.displayName} برنده مزایده «${tile.nameFa}» با قیمت \u2066\$${PersianDigits.format(paid)}\u2069 شد!"
            )
        )
    }

    // -------------------------------------------------------------------------
    // Two-Way Trading
    // -------------------------------------------------------------------------

    private fun handleProposeTrade(
        current: TajerShahrState,
        actor: TajerPlayerState,
        cmd: TajerShahrCommand.ProposeTrade
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_ROLL && current.phase != TajerTurnPhase.AWAITING_END_TURN) {
            return GameTransitionOutcome.Rejected("TS_CANNOT_TRADE_NOW")
        }
        if (current.pendingTrade != null || current.pendingAuction != null) {
            return GameTransitionOutcome.Rejected("TS_TRADE_ALREADY_PENDING")
        }
        if (cmd.targetPlayerId == actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_INVALID_TRADE_TARGET")
        }
        val target = current.playerById(cmd.targetPlayerId)
            ?: return GameTransitionOutcome.Rejected("TS_INVALID_TRADE_TARGET")
        if (target.isBankrupt) {
            return GameTransitionOutcome.Rejected("TS_TARGET_BANKRUPT")
        }

        val validationError = validateTradeTerms(
            state = current,
            proposer = actor,
            target = target,
            offeredTileIds = cmd.offeredTileIds,
            requestedTileIds = cmd.requestedTileIds,
            offeredCash = cmd.offeredCash,
            requestedCash = cmd.requestedCash
        )
        if (validationError != null) {
            return GameTransitionOutcome.Rejected(validationError)
        }

        val offer = TajerTradeOffer(
            proposerId = actor.playerId,
            targetPlayerId = target.playerId,
            offeredTileIds = cmd.offeredTileIds.sorted(),
            requestedTileIds = cmd.requestedTileIds.sorted(),
            offeredCash = cmd.offeredCash,
            requestedCash = cmd.requestedCash,
            returnPhase = current.phase
        )
        val updated = appendEvent(
            current.copy(
                pendingTrade = offer,
                phase = TajerTurnPhase.AWAITING_TRADE_RESPONSE
            ),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} پیشنهاد معامله به ${target.displayName} ارسال کرد."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_TRADE_PROPOSED")
    }

    private fun handleAcceptTrade(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_TRADE_RESPONSE) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_TRADE")
        }
        val offer = current.pendingTrade
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_TRADE")
        if (offer.targetPlayerId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_TRADE_TARGET")
        }
        val proposer = current.playerById(offer.proposerId)
            ?: return GameTransitionOutcome.Rejected("TS_PROPOSER_NOT_FOUND")
        if (proposer.isBankrupt || actor.isBankrupt) {
            return GameTransitionOutcome.Rejected("TS_TRADE_PLAYER_BANKRUPT")
        }

        val validationError = validateTradeTerms(
            state = current,
            proposer = proposer,
            target = actor,
            offeredTileIds = offer.offeredTileIds,
            requestedTileIds = offer.requestedTileIds,
            offeredCash = offer.offeredCash,
            requestedCash = offer.requestedCash
        )
        if (validationError != null) {
            return GameTransitionOutcome.Rejected(validationError)
        }

        val updatedProps = LinkedHashMap(current.properties)
        for (tileId in offer.offeredTileIds) {
            val own = updatedProps[tileId]!!
            updatedProps[tileId] = own.copy(ownerId = actor.playerId)
        }
        for (tileId in offer.requestedTileIds) {
            val own = updatedProps[tileId]!!
            updatedProps[tileId] = own.copy(ownerId = proposer.playerId)
        }

        var updatedPlayers = replacePlayer(
            current.players,
            proposer.copy(cash = proposer.cash - offer.offeredCash + offer.requestedCash)
        )
        updatedPlayers = replacePlayer(
            updatedPlayers,
            actor.copy(cash = actor.cash - offer.requestedCash + offer.offeredCash)
        )

        val updated = appendEvent(
            current.copy(
                players = updatedPlayers,
                properties = updatedProps,
                pendingTrade = null,
                phase = offer.returnPhase
            ),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "معامله بین ${proposer.displayName} و ${actor.displayName} با موفقیت انجام شد!"
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_TRADE_ACCEPTED")
    }

    private fun handleRejectTrade(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_TRADE_RESPONSE) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_TRADE")
        }
        val offer = current.pendingTrade
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_TRADE")
        if (offer.targetPlayerId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_TRADE_TARGET")
        }
        val proposerName = current.playerById(offer.proposerId)?.displayName.orEmpty()
        val updated = appendEvent(
            current.copy(pendingTrade = null, phase = offer.returnPhase),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} پیشنهاد معامله $proposerName را رد کرد."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_TRADE_REJECTED")
    }

    private fun handleCancelTrade(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_TRADE_RESPONSE) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_TRADE")
        }
        val offer = current.pendingTrade
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_TRADE")
        if (offer.proposerId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_TRADE_PROPOSER")
        }
        val updated = appendEvent(
            current.copy(pendingTrade = null, phase = offer.returnPhase),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} پیشنهاد معامله را لغو کرد."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_TRADE_CANCELLED")
    }

    private fun validateTradeTerms(
        state: TajerShahrState,
        proposer: TajerPlayerState,
        target: TajerPlayerState,
        offeredTileIds: List<Int>,
        requestedTileIds: List<Int>,
        offeredCash: Int,
        requestedCash: Int
    ): String? {
        if (offeredCash < 0 || requestedCash < 0) return "TS_INVALID_TRADE_CASH"
        if (offeredCash > proposer.cash) return "TS_INSUFFICIENT_CASH"
        if (requestedCash > target.cash) return "TS_TARGET_INSUFFICIENT_CASH"
        if (offeredTileIds.isEmpty() && requestedTileIds.isEmpty() && offeredCash == 0 && requestedCash == 0) {
            return "TS_EMPTY_TRADE"
        }
        if (offeredTileIds.distinct().size != offeredTileIds.size ||
            requestedTileIds.distinct().size != requestedTileIds.size
        ) {
            return "TS_DUPLICATE_TRADE_TILE"
        }
        for (tileId in offeredTileIds) {
            if (tileId !in 0 until TajerShahrConstants.BOARD_SIZE) return "TS_INVALID_TILE_INDEX"
            val tile = TajerShahrBoardAndDecks.tileAt(tileId)
            val own = state.properties[tileId] ?: return "TS_NOT_OWNER"
            if (own.ownerId != proposer.playerId) return "TS_NOT_OWNER"
            val group = tile.colorGroup
            if (group != null && state.groupMaxLevel(group) > 0) return "TS_GROUP_HAS_BUILDINGS"
        }
        for (tileId in requestedTileIds) {
            if (tileId !in 0 until TajerShahrConstants.BOARD_SIZE) return "TS_INVALID_TILE_INDEX"
            val tile = TajerShahrBoardAndDecks.tileAt(tileId)
            val own = state.properties[tileId] ?: return "TS_TARGET_NOT_OWNER"
            if (own.ownerId != target.playerId) return "TS_TARGET_NOT_OWNER"
            val group = tile.colorGroup
            if (group != null && state.groupMaxLevel(group) > 0) return "TS_GROUP_HAS_BUILDINGS"
        }
        return null
    }

    // -------------------------------------------------------------------------
    // Building, Selling, Mortgaging, Unmortgaging
    // -------------------------------------------------------------------------

    private fun handleBuildHouse(
        current: TajerShahrState,
        actor: TajerPlayerState,
        tileIndex: Int
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_ROLL && current.phase != TajerTurnPhase.AWAITING_END_TURN) {
            return GameTransitionOutcome.Rejected("TS_CANNOT_BUILD_NOW")
        }
        if (tileIndex !in 0 until TajerShahrConstants.BOARD_SIZE) {
            return GameTransitionOutcome.Rejected("TS_INVALID_TILE_INDEX")
        }
        val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
        val group = tile.colorGroup
            ?: return GameTransitionOutcome.Rejected("TS_NOT_A_PROPERTY")
        val ownership = current.properties[tileIndex]
            ?: return GameTransitionOutcome.Rejected("TS_NOT_OWNER")
        if (ownership.ownerId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_OWNER")
        }
        if (!current.ownsFullGroup(actor.playerId, group)) {
            return GameTransitionOutcome.Rejected("TS_MONOPOLY_REQUIRED")
        }
        if (current.groupHasMortgage(group)) {
            return GameTransitionOutcome.Rejected("TS_GROUP_HAS_MORTGAGE")
        }
        if (ownership.level >= TajerShahrConstants.MAX_BUILDING_LEVEL) {
            return GameTransitionOutcome.Rejected("TS_MAX_BUILDING_LEVEL")
        }
        // Even-building rule
        if (ownership.level > current.groupMinLevel(group)) {
            return GameTransitionOutcome.Rejected("TS_UNEVEN_BUILDING")
        }
        if (actor.cash < tile.houseCost) {
            return GameTransitionOutcome.Rejected("TS_INSUFFICIENT_CASH")
        }

        val newLevel = ownership.level + 1
        val updatedProps = LinkedHashMap(current.properties)
        updatedProps[tileIndex] = ownership.copy(level = newLevel)
        val updatedActor = actor.copy(cash = actor.cash - tile.houseCost)
        val buildingLabel = if (newLevel == TajerShahrConstants.MAX_BUILDING_LEVEL) "هتل" else "خانه ${PersianDigits.format(newLevel)}"
        val updated = appendEvent(
            current.copy(
                players = replacePlayer(current.players, updatedActor),
                properties = updatedProps
            ),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} در ${tile.nameFa} یک $buildingLabel ساخت (\u2066\$${PersianDigits.format(tile.houseCost)}\u2069)."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_HOUSE_BUILT")
    }

    private fun handleSellHouse(
        current: TajerShahrState,
        actor: TajerPlayerState,
        tileIndex: Int
    ): GameTransitionOutcome {
        val allowedPhase = current.phase == TajerTurnPhase.AWAITING_ROLL ||
            current.phase == TajerTurnPhase.AWAITING_END_TURN ||
            current.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION
        if (!allowedPhase) {
            return GameTransitionOutcome.Rejected("TS_CANNOT_SELL_NOW")
        }
        if (tileIndex !in 0 until TajerShahrConstants.BOARD_SIZE) {
            return GameTransitionOutcome.Rejected("TS_INVALID_TILE_INDEX")
        }
        val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
        val group = tile.colorGroup
            ?: return GameTransitionOutcome.Rejected("TS_NOT_A_PROPERTY")
        val ownership = current.properties[tileIndex]
            ?: return GameTransitionOutcome.Rejected("TS_NOT_OWNER")
        if (ownership.ownerId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_OWNER")
        }
        if (ownership.level <= 0) {
            return GameTransitionOutcome.Rejected("TS_NO_BUILDINGS_TO_SELL")
        }
        // Even-selling rule
        if (ownership.level < current.groupMaxLevel(group)) {
            return GameTransitionOutcome.Rejected("TS_UNEVEN_SELLING")
        }

        val refund = tile.houseSellValue
        val updatedProps = LinkedHashMap(current.properties)
        updatedProps[tileIndex] = ownership.copy(level = ownership.level - 1)
        val updatedActor = actor.copy(cash = actor.cash + refund)
        val updated = appendEvent(
            current.copy(
                players = replacePlayer(current.players, updatedActor),
                properties = updatedProps
            ),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} ساختمانی از ${tile.nameFa} فروخت (\u2066+\$${PersianDigits.format(refund)}\u2069)."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_HOUSE_SOLD")
    }

    private fun handleMortgageProperty(
        current: TajerShahrState,
        actor: TajerPlayerState,
        tileIndex: Int
    ): GameTransitionOutcome {
        val allowedPhase = current.phase == TajerTurnPhase.AWAITING_ROLL ||
            current.phase == TajerTurnPhase.AWAITING_END_TURN ||
            current.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION
        if (!allowedPhase) {
            return GameTransitionOutcome.Rejected("TS_CANNOT_MORTGAGE_NOW")
        }
        if (tileIndex !in 0 until TajerShahrConstants.BOARD_SIZE) {
            return GameTransitionOutcome.Rejected("TS_INVALID_TILE_INDEX")
        }
        val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
        if (!tile.isOwnable) {
            return GameTransitionOutcome.Rejected("TS_NOT_A_PROPERTY")
        }
        val ownership = current.properties[tileIndex]
            ?: return GameTransitionOutcome.Rejected("TS_NOT_OWNER")
        if (ownership.ownerId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_OWNER")
        }
        if (ownership.isMortgaged) {
            return GameTransitionOutcome.Rejected("TS_ALREADY_MORTGAGED")
        }
        val group = tile.colorGroup
        if (group != null && current.groupMaxLevel(group) > 0) {
            return GameTransitionOutcome.Rejected("TS_GROUP_HAS_BUILDINGS")
        }

        val payout = tile.mortgageValue
        val updatedProps = LinkedHashMap(current.properties)
        updatedProps[tileIndex] = ownership.copy(isMortgaged = true)
        val updatedActor = actor.copy(cash = actor.cash + payout)
        val updated = appendEvent(
            current.copy(
                players = replacePlayer(current.players, updatedActor),
                properties = updatedProps
            ),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} «${tile.nameFa}» را رهن گذاشت (\u2066+\$${PersianDigits.format(payout)}\u2069)."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_PROPERTY_MORTGAGED")
    }

    private fun handleUnmortgageProperty(
        current: TajerShahrState,
        actor: TajerPlayerState,
        tileIndex: Int
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_ROLL && current.phase != TajerTurnPhase.AWAITING_END_TURN) {
            return GameTransitionOutcome.Rejected("TS_CANNOT_UNMORTGAGE_NOW")
        }
        if (tileIndex !in 0 until TajerShahrConstants.BOARD_SIZE) {
            return GameTransitionOutcome.Rejected("TS_INVALID_TILE_INDEX")
        }
        val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
        if (!tile.isOwnable) {
            return GameTransitionOutcome.Rejected("TS_NOT_A_PROPERTY")
        }
        val ownership = current.properties[tileIndex]
            ?: return GameTransitionOutcome.Rejected("TS_NOT_OWNER")
        if (ownership.ownerId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_OWNER")
        }
        if (!ownership.isMortgaged) {
            return GameTransitionOutcome.Rejected("TS_NOT_MORTGAGED")
        }
        val cost = tile.unmortgageCost
        if (actor.cash < cost) {
            return GameTransitionOutcome.Rejected("TS_INSUFFICIENT_CASH")
        }

        val updatedProps = LinkedHashMap(current.properties)
        updatedProps[tileIndex] = ownership.copy(isMortgaged = false)
        val updatedActor = actor.copy(cash = actor.cash - cost)
        val updated = appendEvent(
            current.copy(
                players = replacePlayer(current.players, updatedActor),
                properties = updatedProps
            ),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} رهن «${tile.nameFa}» را آزاد کرد (\u2066\$${PersianDigits.format(cost)}\u2069)."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_PROPERTY_UNMORTGAGED")
    }

    // -------------------------------------------------------------------------
    // Jail Escape / Debt / Bankruptcy / End Turn
    // -------------------------------------------------------------------------

    private fun handlePayJailFine(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_ROLL) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_ROLL")
        }
        if (!actor.inJail) {
            return GameTransitionOutcome.Rejected("TS_NOT_IN_JAIL")
        }
        if (actor.cash < TajerShahrConstants.JAIL_FINE) {
            return GameTransitionOutcome.Rejected("TS_INSUFFICIENT_CASH")
        }

        val freed = actor.copy(
            cash = actor.cash - TajerShahrConstants.JAIL_FINE,
            inJail = false,
            jailTurns = 0
        )
        val updated = appendEvent(
            current.copy(players = replacePlayer(current.players, freed)),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} \u2066\$${PersianDigits.format(TajerShahrConstants.JAIL_FINE)}\u2069 جریمه داد و از زندان آزاد شد."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_JAIL_FINE_PAID")
    }

    private fun handleUseJailFreeCard(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_ROLL) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_ROLL")
        }
        if (!actor.inJail) {
            return GameTransitionOutcome.Rejected("TS_NOT_IN_JAIL")
        }
        if (actor.jailFreeCards <= 0) {
            return GameTransitionOutcome.Rejected("TS_NO_JAIL_FREE_CARD")
        }

        val freed = actor.copy(
            jailFreeCards = actor.jailFreeCards - 1,
            inJail = false,
            jailTurns = 0
        )
        val updated = appendEvent(
            current.copy(players = replacePlayer(current.players, freed)),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} با کارت آزادی رایگان از زندان خارج شد."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_JAIL_FREE_CARD_USED")
    }

    private fun handlePayDebt(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_DEBT_RESOLUTION) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_DEBT")
        }
        val debt = current.pendingDebt
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_DEBT")
        if (debt.debtorId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_DEBTOR")
        }
        if (actor.cash < debt.amount) {
            return GameTransitionOutcome.Rejected("TS_INSUFFICIENT_CASH")
        }

        var updatedPlayers = replacePlayer(
            current.players,
            actor.copy(
                cash = actor.cash - debt.amount,
                inJail = if (debt.releaseFromJailOnPay) false else actor.inJail,
                jailTurns = if (debt.releaseFromJailOnPay) 0 else actor.jailTurns
            )
        )
        val creditorId = debt.creditorId
        if (creditorId != null) {
            val creditor = updatedPlayers.firstOrNull { it.playerId == creditorId }
            if (creditor != null && !creditor.isBankrupt) {
                updatedPlayers = replacePlayer(updatedPlayers, creditor.copy(cash = creditor.cash + debt.amount))
            }
        } else if (debt.payToAllPerPlayer > 0) {
            updatedPlayers = updatedPlayers.map { p ->
                if (p.playerId != actor.playerId && !p.isBankrupt) {
                    p.copy(cash = p.cash + debt.payToAllPerPlayer)
                } else {
                    p
                }
            }
        }

        val rentSeq = if (creditorId != null) current.eventSequenceId + 1 else current.eventSequenceId
        val rentEvent = if (creditorId != null) {
            TajerRentTransferEvent(
                sequenceId = rentSeq,
                payerId = actor.playerId,
                receiverId = creditorId,
                amount = debt.amount,
                tileIndex = actor.position
            )
        } else {
            current.lastRentTransfer
        }

        val cleared = current.copy(
            players = updatedPlayers,
            pendingDebt = null,
            eventSequenceId = rentSeq,
            lastRentTransfer = rentEvent
        )

        val pendingDice = debt.pendingJailDice
        if (debt.releaseFromJailOnPay && pendingDice != null) {
            val moved = moveAndResolveLanding(
                state = cleared,
                actorId = actor.playerId,
                steps = pendingDice.first + pendingDice.second,
                dice = pendingDice,
                prefixFa = "${actor.displayName} جریمه زندان را تسویه کرد و آزاد شد؛ ",
                cardDepth = 0
            )
            _state = refreshStandings(moved)
            return GameTransitionOutcome.Applied("TS_JAIL_DEBT_PAID_AND_MOVED")
        }

        val updated = appendEvent(
            cleared.copy(phase = TajerTurnPhase.AWAITING_END_TURN),
            TajerEventRecord(
                turnNumber = current.turnNumber,
                actorId = actor.playerId,
                summaryFa = "${actor.displayName} بدهی \u2066\$${PersianDigits.format(debt.amount)}\u2069 (${debt.reasonFa}) را تسویه کرد."
            )
        )
        _state = refreshStandings(updated)
        return GameTransitionOutcome.Applied("TS_DEBT_PAID")
    }

    private fun handleDeclareBankruptcy(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_DEBT_RESOLUTION) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_DEBT")
        }
        val debt = current.pendingDebt
            ?: return GameTransitionOutcome.Rejected("TS_NO_PENDING_DEBT")
        if (debt.debtorId != actor.playerId) {
            return GameTransitionOutcome.Rejected("TS_NOT_DEBTOR")
        }

        val nextState = if (debt.creditorId != null) {
            bankruptPlayerToCreditorAndAdvance(current, actor.playerId, debt.creditorId)
        } else {
            bankruptPlayerToBankAndAdvance(
                state = current,
                debtorId = actor.playerId,
                reasonSummaryFa = "${actor.displayName} ورشکست شد و املاکش به بانک بازگشت."
            )
        }
        _state = nextState
        return GameTransitionOutcome.Applied("TS_PLAYER_BANKRUPT")
    }

    private fun handleEndTurn(
        current: TajerShahrState,
        actor: TajerPlayerState
    ): GameTransitionOutcome {
        if (current.phase != TajerTurnPhase.AWAITING_END_TURN) {
            return GameTransitionOutcome.Rejected("TS_NOT_AWAITING_END_TURN")
        }

        // Doubles grant another roll if not jailed and consecutiveDoubles in 1..2
        if (!actor.inJail && !actor.isBankrupt && current.consecutiveDoubles in 1..2) {
            val updated = appendEvent(
                current.copy(phase = TajerTurnPhase.AWAITING_ROLL),
                TajerEventRecord(
                    turnNumber = current.turnNumber,
                    actorId = actor.playerId,
                    summaryFa = "${actor.displayName} جفت آورده بود و دوباره تاس می‌ریزد!"
                )
            )
            _state = refreshStandings(updated)
            return GameTransitionOutcome.Applied("TS_DOUBLES_EXTRA_ROLL")
        }

        _state = advanceToNextPlayerOrFinish(current)
        return GameTransitionOutcome.Applied("TS_TURN_ENDED")
    }

    // -------------------------------------------------------------------------
    // Movement, Landing, Cards, Charging
    // -------------------------------------------------------------------------

    private fun moveAndResolveLanding(
        state: TajerShahrState,
        actorId: String,
        steps: Int,
        dice: Pair<Int, Int>?,
        prefixFa: String,
        cardDepth: Int,
        stationRentMultiplier: Int = 1,
        utilityMultiplierOverride: Int? = null
    ): TajerShahrState {
        val actor = state.playerById(actorId) ?: return state
        val rawPos = actor.position + steps
        val passedGo = steps > 0 && rawPos >= TajerShahrConstants.BOARD_SIZE
        val newPos = ((rawPos % TajerShahrConstants.BOARD_SIZE) + TajerShahrConstants.BOARD_SIZE) % TajerShahrConstants.BOARD_SIZE
        val salaryBonus = if (passedGo) state.rules.goSalary else 0
        val movedActor = actor.copy(position = newPos, cash = actor.cash + salaryBonus)
        val afterMove = state.copy(players = replacePlayer(state.players, movedActor))
        val goNote = if (passedGo) " (عبور از شروع \u2066+\$${PersianDigits.format(salaryBonus)}\u2069)" else ""
        return resolveLanding(
            state = afterMove,
            actorId = actorId,
            dice = dice,
            prefixFa = "$prefixFa$goNote".trimStart(),
            cardDepth = cardDepth,
            stationRentMultiplier = stationRentMultiplier,
            utilityMultiplierOverride = utilityMultiplierOverride
        )
    }

    private fun resolveLanding(
        state: TajerShahrState,
        actorId: String,
        dice: Pair<Int, Int>?,
        prefixFa: String,
        cardDepth: Int,
        stationRentMultiplier: Int = 1,
        utilityMultiplierOverride: Int? = null
    ): TajerShahrState {
        val actor = state.playerById(actorId) ?: return state
        val tile = TajerShahrBoardAndDecks.tileAt(actor.position)
        val lead = if (prefixFa.isNotEmpty()) "$prefixFa " else ""

        return when (tile.type) {
            TajerTileType.START -> appendEvent(
                state.copy(phase = TajerTurnPhase.AWAITING_END_TURN),
                TajerEventRecord(
                    turnNumber = state.turnNumber,
                    actorId = actorId,
                    summaryFa = "${lead}${actor.displayName} به خانه ${tile.nameFa} رسید.",
                    dice = dice
                )
            )

            TajerTileType.FREE_PARKING -> appendEvent(
                state.copy(phase = TajerTurnPhase.AWAITING_END_TURN),
                TajerEventRecord(
                    turnNumber = state.turnNumber,
                    actorId = actorId,
                    summaryFa = "${lead}${actor.displayName} در ${tile.nameFa} استراحت می‌کند.",
                    dice = dice
                )
            )

            TajerTileType.JAIL -> appendEvent(
                state.copy(phase = TajerTurnPhase.AWAITING_END_TURN),
                TajerEventRecord(
                    turnNumber = state.turnNumber,
                    actorId = actorId,
                    summaryFa = "${lead}${actor.displayName} فقط برای ملاقات در زندان است.",
                    dice = dice
                )
            )

            TajerTileType.GO_TO_JAIL -> {
                val jailSeq = state.eventSequenceId + 1
                val jailed = actor.copy(
                    position = TajerShahrConstants.JAIL_TILE_INDEX,
                    inJail = true,
                    jailTurns = 0
                )
                appendEvent(
                    state.copy(
                        players = replacePlayer(state.players, jailed),
                        consecutiveDoubles = 0,
                        phase = TajerTurnPhase.AWAITING_END_TURN,
                        eventSequenceId = jailSeq,
                        lastJailEvent = TajerJailEvent(jailSeq, actorId, "فرود روی خانه برو به زندان")
                    ),
                    TajerEventRecord(
                        turnNumber = state.turnNumber,
                        actorId = actorId,
                        summaryFa = "${lead}${actor.displayName} مستقیم به زندان فرستاده شد!",
                        dice = dice
                    )
                )
            }

            TajerTileType.TAX -> chargePlayer(
                state = state,
                debtorId = actorId,
                creditorId = null,
                amount = tile.taxAmount,
                reasonFa = tile.nameFa,
                dice = dice,
                summaryPrefixFa = lead,
                tileIndex = tile.index
            )

            TajerTileType.PROPERTY, TajerTileType.STATION, TajerTileType.UTILITY -> {
                val ownership = state.properties[tile.index]
                when {
                    ownership == null -> appendEvent(
                        state.copy(
                            pendingBuyTileIndex = tile.index,
                            phase = TajerTurnPhase.AWAITING_BUY_DECISION
                        ),
                        TajerEventRecord(
                            turnNumber = state.turnNumber,
                            actorId = actorId,
                            summaryFa = "${lead}${actor.displayName} وارد «${tile.nameFa}» شد (قیمت: \u2066\$${PersianDigits.format(tile.price)}\u2069).",
                            dice = dice
                        )
                    )

                    ownership.ownerId == actorId -> appendEvent(
                        state.copy(phase = TajerTurnPhase.AWAITING_END_TURN),
                        TajerEventRecord(
                            turnNumber = state.turnNumber,
                            actorId = actorId,
                            summaryFa = "${lead}${actor.displayName} به ملک خودش («${tile.nameFa}») رسید.",
                            dice = dice
                        )
                    )

                    ownership.isMortgaged -> appendEvent(
                        state.copy(phase = TajerTurnPhase.AWAITING_END_TURN),
                        TajerEventRecord(
                            turnNumber = state.turnNumber,
                            actorId = actorId,
                            summaryFa = "${lead}${actor.displayName} وارد «${tile.nameFa}» شد (در رهن — بدون اجاره).",
                            dice = dice
                        )
                    )

                    else -> {
                        val owner = state.playerById(ownership.ownerId)
                        if (owner == null || owner.isBankrupt) {
                            state.copy(phase = TajerTurnPhase.AWAITING_END_TURN)
                        } else {
                            val diceSum = dice?.let { it.first + it.second }
                                ?: state.lastDice?.let { it.first + it.second }
                                ?: 7
                            val rent = calculateRent(
                                state = state,
                                tile = tile,
                                ownership = ownership,
                                diceSum = diceSum,
                                stationRentMultiplier = stationRentMultiplier,
                                utilityMultiplierOverride = utilityMultiplierOverride
                            )
                            chargePlayer(
                                state = state,
                                debtorId = actorId,
                                creditorId = owner.playerId,
                                amount = rent,
                                reasonFa = "اجاره ${tile.nameFa}",
                                dice = dice,
                                summaryPrefixFa = lead,
                                tileIndex = tile.index
                            )
                        }
                    }
                }
            }

            TajerTileType.CHANCE, TajerTileType.TREASURY -> {
                if (cardDepth >= 2) {
                    appendEvent(
                        state.copy(phase = TajerTurnPhase.AWAITING_END_TURN),
                        TajerEventRecord(
                            turnNumber = state.turnNumber,
                            actorId = actorId,
                            summaryFa = "${lead}${actor.displayName} در خانه ${tile.nameFa} توقف کرد.",
                            dice = dice
                        )
                    )
                } else {
                    drawAndResolveCard(
                        state = state,
                        actorId = actorId,
                        deckType = if (tile.type == TajerTileType.CHANCE) TajerCardDeckType.CHANCE else TajerCardDeckType.TREASURY,
                        dice = dice,
                        prefixFa = lead,
                        cardDepth = cardDepth + 1
                    )
                }
            }
        }
    }

    private fun drawAndResolveCard(
        state: TajerShahrState,
        actorId: String,
        deckType: TajerCardDeckType,
        dice: Pair<Int, Int>?,
        prefixFa: String,
        cardDepth: Int
    ): TajerShahrState {
        val actor = state.playerById(actorId) ?: return state
        val deckOrder = if (deckType == TajerCardDeckType.CHANCE) state.chanceDeckOrder else state.treasuryDeckOrder
        val cursor = if (deckType == TajerCardDeckType.CHANCE) state.chanceCursor else state.treasuryCursor
        val cardId = deckOrder[cursor % deckOrder.size]
        val nextCursor = (cursor + 1) % deckOrder.size
        val card = TajerShahrBoardAndDecks.cardById(cardId)
            ?: return state.copy(phase = TajerTurnPhase.AWAITING_END_TURN)

        val cardSeq = state.eventSequenceId + 1
        val estimatedDeltaCash = when (val eff = card.effect) {
            is TajerCardEffect.GainCash -> eff.amount
            is TajerCardEffect.PayCash -> -eff.amount
            is TajerCardEffect.CollectFromAll -> eff.amountPerPlayer * state.players.count { it.playerId != actorId && !it.isBankrupt }
            is TajerCardEffect.PayToAll -> -eff.amountPerPlayer * state.players.count { it.playerId != actorId && !it.isBankrupt }
            else -> 0
        }
        val drawnCardEvent = TajerDrawnCardEvent(
            sequenceId = cardSeq,
            deckType = deckType,
            titleFa = card.titleFa,
            bodyFa = card.descriptionFa,
            deltaCash = estimatedDeltaCash,
            cardId = card.id
        )

        val drawnState = (if (deckType == TajerCardDeckType.CHANCE) {
            state.copy(chanceCursor = nextCursor)
        } else {
            state.copy(treasuryCursor = nextCursor)
        }).copy(
            eventSequenceId = cardSeq,
            lastDrawnCard = drawnCardEvent
        )
        val cardLead = "${prefixFa}${deckType.labelFa}: «${card.titleFa}» — "

        return when (val effect = card.effect) {
            is TajerCardEffect.GainCash -> {
                val credited = actor.copy(cash = actor.cash + effect.amount)
                appendEvent(
                    drawnState.copy(
                        players = replacePlayer(drawnState.players, credited),
                        phase = TajerTurnPhase.AWAITING_END_TURN
                    ),
                    TajerEventRecord(
                        turnNumber = state.turnNumber,
                        actorId = actorId,
                        summaryFa = "$cardLead\u2066+\$${PersianDigits.format(effect.amount)}\u2069 دریافت شد.",
                        dice = dice,
                        drawnCardId = card.id
                    )
                )
            }

            is TajerCardEffect.PayCash -> chargePlayer(
                state = drawnState,
                debtorId = actorId,
                creditorId = null,
                amount = effect.amount,
                reasonFa = card.titleFa,
                dice = dice,
                summaryPrefixFa = cardLead,
                drawnCardId = card.id
            )

            is TajerCardEffect.CollectFromAll -> {
                var totalCollected = 0
                val updatedPlayers = drawnState.players.map { p ->
                    if (p.playerId != actorId && !p.isBankrupt) {
                        val paid = minOf(p.cash, effect.amountPerPlayer)
                        totalCollected += paid
                        p.copy(cash = p.cash - paid)
                    } else {
                        p
                    }
                }.map { p ->
                    if (p.playerId == actorId) p.copy(cash = p.cash + totalCollected) else p
                }
                appendEvent(
                    drawnState.copy(
                        players = updatedPlayers,
                        phase = TajerTurnPhase.AWAITING_END_TURN,
                        lastDrawnCard = drawnCardEvent.copy(deltaCash = totalCollected)
                    ),
                    TajerEventRecord(
                        turnNumber = state.turnNumber,
                        actorId = actorId,
                        summaryFa = "$cardLead\u2066\$${PersianDigits.format(totalCollected)}\u2069 از سایر بازیکنان جمع‌آوری شد.",
                        dice = dice,
                        drawnCardId = card.id
                    )
                )
            }

            is TajerCardEffect.PayToAll -> {
                val othersCount = drawnState.players.count { it.playerId != actorId && !it.isBankrupt }
                val totalDue = othersCount * effect.amountPerPlayer
                if (totalDue == 0) {
                    appendEvent(
                        drawnState.copy(phase = TajerTurnPhase.AWAITING_END_TURN),
                        TajerEventRecord(
                            turnNumber = state.turnNumber,
                            actorId = actorId,
                            summaryFa = "${cardLead}بازیکن دیگری برای پرداخت وجود ندارد.",
                            dice = dice,
                            drawnCardId = card.id
                        )
                    )
                } else if (actor.cash >= totalDue) {
                    val updatedPlayers = drawnState.players.map { p ->
                        when {
                            p.playerId == actorId -> p.copy(cash = p.cash - totalDue)
                            !p.isBankrupt -> p.copy(cash = p.cash + effect.amountPerPlayer)
                            else -> p
                        }
                    }
                    appendEvent(
                        drawnState.copy(
                            players = updatedPlayers,
                            phase = TajerTurnPhase.AWAITING_END_TURN
                        ),
                        TajerEventRecord(
                            turnNumber = state.turnNumber,
                            actorId = actorId,
                            summaryFa = "${cardLead}به هر بازیکن \u2066\$${PersianDigits.format(effect.amountPerPlayer)}\u2069 پرداخت شد.",
                            dice = dice,
                            drawnCardId = card.id
                        )
                    )
                } else {
                    val debt = TajerPendingDebt(
                        debtorId = actorId,
                        creditorId = null,
                        amount = totalDue,
                        reasonFa = card.titleFa,
                        payToAllPerPlayer = effect.amountPerPlayer
                    )
                    appendEvent(
                        drawnState.copy(
                            pendingDebt = debt,
                            phase = TajerTurnPhase.AWAITING_DEBT_RESOLUTION
                        ),
                        TajerEventRecord(
                            turnNumber = state.turnNumber,
                            actorId = actorId,
                            summaryFa = "${cardLead}نیاز به \u2066\$${PersianDigits.format(totalDue)}\u2069 برای پرداخت به همه.",
                            dice = dice,
                            drawnCardId = card.id
                        )
                    )
                }
            }

            is TajerCardEffect.AdvanceToTile -> {
                val passedGo = effect.collectGoIfPassed && (effect.tileIndex < actor.position || effect.tileIndex == 0 && actor.position != 0)
                val bonus = if (passedGo) drawnState.rules.goSalary else 0
                val movedActor = actor.copy(position = effect.tileIndex, cash = actor.cash + bonus)
                val goNote = if (passedGo) " (عبور از شروع \u2066+\$${PersianDigits.format(bonus)}\u2069)" else ""
                resolveLanding(
                    state = drawnState.copy(players = replacePlayer(drawnState.players, movedActor)),
                    actorId = actorId,
                    dice = dice,
                    prefixFa = "$cardLead$goNote",
                    cardDepth = cardDepth
                )
            }

            is TajerCardEffect.AdvanceToNearestStation -> {
                val targetIdx = TajerShahrBoardAndDecks.nearestStationFrom(actor.position)
                val passedGo = targetIdx < actor.position
                val bonus = if (passedGo) drawnState.rules.goSalary else 0
                val movedActor = actor.copy(position = targetIdx, cash = actor.cash + bonus)
                val goNote = if (passedGo) " (عبور از شروع \u2066+\$${PersianDigits.format(bonus)}\u2069)" else ""
                resolveLanding(
                    state = drawnState.copy(players = replacePlayer(drawnState.players, movedActor)),
                    actorId = actorId,
                    dice = dice,
                    prefixFa = "$cardLead$goNote",
                    cardDepth = cardDepth,
                    stationRentMultiplier = if (effect.payDoubleRent) 2 else 1
                )
            }

            is TajerCardEffect.AdvanceToNearestUtility -> {
                val targetIdx = TajerShahrBoardAndDecks.nearestUtilityFrom(actor.position)
                val passedGo = targetIdx < actor.position
                val bonus = if (passedGo) drawnState.rules.goSalary else 0
                val movedActor = actor.copy(position = targetIdx, cash = actor.cash + bonus)
                val goNote = if (passedGo) " (عبور از شروع \u2066+\$${PersianDigits.format(bonus)}\u2069)" else ""
                resolveLanding(
                    state = drawnState.copy(players = replacePlayer(drawnState.players, movedActor)),
                    actorId = actorId,
                    dice = dice,
                    prefixFa = "$cardLead$goNote",
                    cardDepth = cardDepth,
                    utilityMultiplierOverride = effect.diceMultiplier
                )
            }

            is TajerCardEffect.MoveRelative -> moveAndResolveLanding(
                state = drawnState,
                actorId = actorId,
                steps = effect.delta,
                dice = dice,
                prefixFa = cardLead,
                cardDepth = cardDepth
            )

            TajerCardEffect.GoToJail -> {
                val jailSeq = drawnState.eventSequenceId + 1
                val jailed = actor.copy(
                    position = TajerShahrConstants.JAIL_TILE_INDEX,
                    inJail = true,
                    jailTurns = 0
                )
                appendEvent(
                    drawnState.copy(
                        players = replacePlayer(drawnState.players, jailed),
                        consecutiveDoubles = 0,
                        phase = TajerTurnPhase.AWAITING_END_TURN,
                        eventSequenceId = jailSeq,
                        lastJailEvent = TajerJailEvent(jailSeq, actorId, card.titleFa)
                    ),
                    TajerEventRecord(
                        turnNumber = state.turnNumber,
                        actorId = actorId,
                        summaryFa = "${cardLead}مستقیم به زندان!",
                        dice = dice,
                        drawnCardId = card.id
                    )
                )
            }

            TajerCardEffect.GetOutOfJailFree -> {
                val updatedActor = actor.copy(jailFreeCards = actor.jailFreeCards + 1)
                appendEvent(
                    drawnState.copy(
                        players = replacePlayer(drawnState.players, updatedActor),
                        phase = TajerTurnPhase.AWAITING_END_TURN
                    ),
                    TajerEventRecord(
                        turnNumber = state.turnNumber,
                        actorId = actorId,
                        summaryFa = "${cardLead}یک کارت آزادی رایگان ذخیره شد.",
                        dice = dice,
                        drawnCardId = card.id
                    )
                )
            }

            is TajerCardEffect.PropertyRepairs -> {
                var totalCost = 0
                for ((_, ownership) in drawnState.properties) {
                    if (ownership.ownerId == actorId) {
                        totalCost += when {
                            ownership.level == TajerShahrConstants.MAX_BUILDING_LEVEL -> effect.perHotel
                            ownership.level in 1..4 -> ownership.level * effect.perHouse
                            else -> 0
                        }
                    }
                }
                if (totalCost == 0) {
                    appendEvent(
                        drawnState.copy(
                            phase = TajerTurnPhase.AWAITING_END_TURN,
                            lastDrawnCard = drawnCardEvent.copy(deltaCash = 0)
                        ),
                        TajerEventRecord(
                            turnNumber = state.turnNumber,
                            actorId = actorId,
                            summaryFa = "${cardLead}ساختمانی برای تعمیر نداشتید (\u2066\$۰\u2069).",
                            dice = dice,
                            drawnCardId = card.id
                        )
                    )
                } else {
                    chargePlayer(
                        state = drawnState.copy(lastDrawnCard = drawnCardEvent.copy(deltaCash = -totalCost)),
                        debtorId = actorId,
                        creditorId = null,
                        amount = totalCost,
                        reasonFa = card.titleFa,
                        dice = dice,
                        summaryPrefixFa = cardLead,
                        drawnCardId = card.id
                    )
                }
            }
        }
    }

    private fun chargePlayer(
        state: TajerShahrState,
        debtorId: String,
        creditorId: String?,
        amount: Int,
        reasonFa: String,
        dice: Pair<Int, Int>?,
        summaryPrefixFa: String,
        drawnCardId: String? = null,
        tileIndex: Int = state.playerById(debtorId)?.position ?: 0
    ): TajerShahrState {
        val debtor = state.playerById(debtorId) ?: return state
        if (debtor.cash >= amount) {
            var updatedPlayers = replacePlayer(state.players, debtor.copy(cash = debtor.cash - amount))
            var rentSeq = state.eventSequenceId
            var rentTransfer = state.lastRentTransfer
            if (creditorId != null) {
                val creditor = updatedPlayers.firstOrNull { it.playerId == creditorId }
                if (creditor != null && !creditor.isBankrupt) {
                    updatedPlayers = replacePlayer(updatedPlayers, creditor.copy(cash = creditor.cash + amount))
                    rentSeq += 1
                    rentTransfer = TajerRentTransferEvent(
                        sequenceId = rentSeq,
                        payerId = debtorId,
                        receiverId = creditorId,
                        amount = amount,
                        tileIndex = tileIndex
                    )
                }
            }
            val creditorName = creditorId?.let { state.playerById(it)?.displayName }
            val toText = if (creditorName != null) "به $creditorName" else "به بانک"
            return appendEvent(
                state.copy(
                    players = updatedPlayers,
                    phase = TajerTurnPhase.AWAITING_END_TURN,
                    eventSequenceId = rentSeq,
                    lastRentTransfer = rentTransfer
                ),
                TajerEventRecord(
                    turnNumber = state.turnNumber,
                    actorId = debtorId,
                    summaryFa = "${summaryPrefixFa}${debtor.displayName} مبلغ \u2066\$${PersianDigits.format(amount)}\u2069 ($reasonFa) $toText پرداخت کرد.",
                    dice = dice,
                    drawnCardId = drawnCardId
                )
            )
        }

        val debt = TajerPendingDebt(
            debtorId = debtorId,
            creditorId = creditorId,
            amount = amount,
            reasonFa = reasonFa
        )
        return appendEvent(
            state.copy(
                pendingDebt = debt,
                phase = TajerTurnPhase.AWAITING_DEBT_RESOLUTION
            ),
            TajerEventRecord(
                turnNumber = state.turnNumber,
                actorId = debtorId,
                summaryFa = "${summaryPrefixFa}${debtor.displayName} بدهکار \u2066\$${PersianDigits.format(amount)}\u2069 ($reasonFa) شد — باید نقدینگی تامین کند یا اعلام ورشکستگی نماید.",
                dice = dice,
                drawnCardId = drawnCardId
            )
        )
    }

    private fun bankruptPlayerToCreditorAndAdvance(
        state: TajerShahrState,
        debtorId: String,
        creditorId: String
    ): TajerShahrState {
        val debtor = state.playerById(debtorId) ?: return state
        val creditor = state.playerById(creditorId)
            ?: return bankruptPlayerToBankAndAdvance(
                state = state,
                debtorId = debtorId,
                reasonSummaryFa = "${debtor.displayName} ورشکست شد و املاکش آزاد گردید."
            )

        val nextOrder = (state.players.count { it.isBankrupt }) + 1
        var liquidatedCash = debtor.cash
        val updatedProps = LinkedHashMap(state.properties)
        for ((tileIndex, ownership) in state.properties) {
            if (ownership.ownerId == debtorId) {
                val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
                if (ownership.level > 0) {
                    liquidatedCash += ownership.level * tile.houseSellValue
                }
                updatedProps[tileIndex] = ownership.copy(ownerId = creditorId, level = 0)
            }
        }

        var updatedPlayers = replacePlayer(
            state.players,
            debtor.copy(
                cash = 0,
                jailFreeCards = 0,
                inJail = false,
                jailTurns = 0,
                isBankrupt = true,
                bankruptOrder = nextOrder
            )
        )
        updatedPlayers = replacePlayer(
            updatedPlayers,
            creditor.copy(cash = creditor.cash + liquidatedCash)
        )

        val cleared = appendEvent(
            state.copy(
                players = updatedPlayers,
                properties = updatedProps,
                pendingDebt = null,
                pendingBuyTileIndex = null,
                pendingAuction = null,
                pendingTrade = null,
                consecutiveDoubles = 0
            ),
            TajerEventRecord(
                turnNumber = state.turnNumber,
                actorId = debtorId,
                summaryFa = "${debtor.displayName} ورشکست شد و تمام دارایی‌هایش به ${creditor.displayName} منتقل گردید."
            )
        )

        return checkLastStandingOrAdvance(cleared)
    }

    private fun bankruptPlayerToBankAndAdvance(
        state: TajerShahrState,
        debtorId: String,
        reasonSummaryFa: String
    ): TajerShahrState {
        val debtor = state.playerById(debtorId) ?: return state
        val nextOrder = (state.players.count { it.isBankrupt }) + 1
        val updatedProps = LinkedHashMap(state.properties)
        for ((tileIndex, ownership) in state.properties) {
            if (ownership.ownerId == debtorId) {
                updatedProps.remove(tileIndex)
            }
        }
        val updatedPlayers = replacePlayer(
            state.players,
            debtor.copy(
                cash = 0,
                jailFreeCards = 0,
                inJail = false,
                jailTurns = 0,
                isBankrupt = true,
                bankruptOrder = nextOrder
            )
        )

        val cleared = appendEvent(
            state.copy(
                players = updatedPlayers,
                properties = updatedProps,
                pendingDebt = null,
                pendingBuyTileIndex = null,
                pendingAuction = null,
                pendingTrade = null,
                consecutiveDoubles = 0
            ),
            TajerEventRecord(
                turnNumber = state.turnNumber,
                actorId = debtorId,
                summaryFa = reasonSummaryFa
            )
        )

        return checkLastStandingOrAdvance(cleared)
    }

    private fun checkLastStandingOrAdvance(state: TajerShahrState): TajerShahrState {
        val survivors = state.players.filter { !it.isBankrupt }
        return if (survivors.size <= 1) {
            finishMatch(state, TajerEndReason.LAST_STANDING)
        } else {
            advanceToNextPlayerOrFinish(state)
        }
    }

    private fun advanceToNextPlayerOrFinish(state: TajerShahrState): TajerShahrState {
        val count = state.players.size
        if (count == 0) return finishMatch(state, TajerEndReason.LAST_STANDING)

        val currentIndex = state.activePlayerIndex
        var candidate = (currentIndex + 1) % count
        var wrapped = candidate <= currentIndex
        var checks = 0
        while (checks < count && state.players[candidate].isBankrupt) {
            val next = (candidate + 1) % count
            if (next <= candidate) wrapped = true
            candidate = next
            checks += 1
        }

        val nextRound = if (wrapped) state.roundNumber + 1 else state.roundNumber
        if (state.rules.maxRounds > 0 && nextRound > state.rules.maxRounds) {
            return finishMatch(state, TajerEndReason.ROUND_LIMIT_REACHED)
        }

        return refreshStandings(
            state.copy(
                activePlayerIndex = candidate,
                phase = TajerTurnPhase.AWAITING_ROLL,
                roundNumber = nextRound,
                turnNumber = state.turnNumber + 1,
                consecutiveDoubles = 0,
                pendingBuyTileIndex = null,
                pendingDebt = null,
                pendingAuction = null,
                pendingTrade = null
            )
        )
    }

    private fun finishMatch(state: TajerShahrState, reason: TajerEndReason): TajerShahrState {
        val standings = computeStandings(state)
        val winners = standings.filter { it.rank == 1 }.map { it.playerId }
        return state.copy(
            phase = TajerTurnPhase.MATCH_FINISHED,
            pendingBuyTileIndex = null,
            pendingDebt = null,
            pendingAuction = null,
            pendingTrade = null,
            consecutiveDoubles = 0,
            endReason = reason,
            standings = standings,
            winnerIds = winners
        )
    }

    private fun rollDicePair(rngState: Long): Pair<Pair<Int, Int>, Long> {
        val fixed = fixedDicePairs
        if (fixed != null && fixedDiceCursor < fixed.size) {
            val pair = fixed[fixedDiceCursor++]
            val d1 = pair.first.coerceIn(1, 6)
            val d2 = pair.second.coerceIn(1, 6)
            return (d1 to d2) to splitMix64(rngState + 1L)
        }
        val r1 = splitMix64(rngState)
        val r2 = splitMix64(r1)
        val d1 = ((r1 and Long.MAX_VALUE) % 6L).toInt() + 1
        val d2 = ((r2 and Long.MAX_VALUE) % 6L).toInt() + 1
        return (d1 to d2) to r2
    }

    private fun appendEvent(state: TajerShahrState, event: TajerEventRecord): TajerShahrState {
        val updatedRecent = (state.recentEvents + event).takeLast(TajerShahrConstants.MAX_RECENT_EVENTS)
        return state.copy(lastEvent = event, recentEvents = updatedRecent)
    }

    private fun refreshStandings(state: TajerShahrState): TajerShahrState =
        state.copy(standings = computeStandings(state))

    private fun replacePlayer(
        players: List<TajerPlayerState>,
        updated: TajerPlayerState
    ): List<TajerPlayerState> =
        players.map { if (it.playerId == updated.playerId) updated else it }

    companion object {
        fun calculateRent(
            state: TajerShahrState,
            tile: TajerBoardTile,
            ownership: TajerPropertyOwnership,
            diceSum: Int = state.lastDice?.let { it.first + it.second } ?: 7,
            stationRentMultiplier: Int = 1,
            utilityMultiplierOverride: Int? = null
        ): Int {
            if (ownership.isMortgaged) return 0
            return when (tile.type) {
                TajerTileType.STATION -> {
                    val count = state.countOwnedStations(ownership.ownerId).coerceIn(1, 4)
                    val base = tile.rentLevels.getOrElse(count - 1) { 25 }
                    base * stationRentMultiplier
                }
                TajerTileType.UTILITY -> {
                    val count = state.countOwnedUtilities(ownership.ownerId)
                    val mult = utilityMultiplierOverride ?: if (count >= 2) 10 else 4
                    mult * diceSum.coerceAtLeast(2)
                }
                TajerTileType.PROPERTY -> {
                    if (tile.rentLevels.isEmpty()) return 0
                    val level = ownership.level.coerceIn(0, tile.rentLevels.lastIndex)
                    val baseRent = tile.rentLevels[level]
                    val group = tile.colorGroup ?: return baseRent
                    if (level == 0 && state.ownsFullGroup(ownership.ownerId, group) && !state.groupHasMortgage(group)) {
                        return baseRent * 2
                    }
                    baseRent
                }
                else -> 0
            }
        }

        fun computeStandings(state: TajerShahrState): List<TajerStanding> {
            val raw = state.players.map { player ->
                val propCount = state.properties.values.count { it.ownerId == player.playerId }
                TajerStanding(
                    playerId = player.playerId,
                    displayName = player.displayName,
                    rank = 1,
                    netWorth = state.netWorthOf(player.playerId),
                    cash = player.cash,
                    propertiesCount = propCount,
                    isBankrupt = player.isBankrupt,
                    bankruptOrder = player.bankruptOrder
                )
            }

            val sorted = raw.sortedWith(
                compareBy<TajerStanding> { it.isBankrupt }
                    .thenByDescending { if (it.isBankrupt) it.bankruptOrder else 0 }
                    .thenByDescending { it.netWorth }
                    .thenByDescending { it.cash }
                    .thenByDescending { it.propertiesCount }
                    .thenBy { it.playerId }
            )

            val ranked = mutableListOf<TajerStanding>()
            for (i in sorted.indices) {
                val cur = sorted[i]
                val rank = if (i == 0) {
                    1
                } else {
                    val prev = sorted[i - 1]
                    val sameTieKey = cur.isBankrupt == prev.isBankrupt &&
                        if (cur.isBankrupt) {
                            cur.bankruptOrder == prev.bankruptOrder
                        } else {
                            cur.netWorth == prev.netWorth &&
                                cur.cash == prev.cash &&
                                cur.propertiesCount == prev.propertiesCount
                        }
                    if (sameTieKey) ranked[i - 1].rank else i + 1
                }
                ranked += cur.copy(rank = rank)
            }
            return ranked
        }

        fun deriveInitialRngState(configSeed: String, matchSeedBytes: ByteArray): Long {
            val rawSeed = when {
                configSeed.isNotBlank() -> configSeed.toByteArray(Charsets.UTF_8)
                matchSeedBytes.isNotEmpty() -> matchSeedBytes
                else -> ByteArray(32).also { SecureRandom().nextBytes(it) }
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(rawSeed)
            return ByteBuffer.wrap(digest, 0, 8).order(ByteOrder.BIG_ENDIAN).long
        }

        fun shuffleDeterministic(items: List<String>, rngState: Long): Pair<List<String>, Long> {
            val list = items.toMutableList()
            var rng = rngState
            for (i in list.lastIndex downTo 1) {
                rng = splitMix64(rng)
                val j = ((rng and Long.MAX_VALUE) % (i + 1).toLong()).toInt()
                val tmp = list[i]
                list[i] = list[j]
                list[j] = tmp
            }
            return list to rng
        }

        internal fun splitMix64(x: Long): Long {
            var z = x + -7046029254386353131L
            z = (z xor (z ushr 30)) * -4658895280553007687L
            z = (z xor (z ushr 27)) * -7723592293110705685L
            return z xor (z ushr 31)
        }
    }
}
