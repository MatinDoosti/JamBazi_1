package com.example.game.tajershahr

import com.example.domain.model.BotDifficulty

/**
 * هوش مصنوعی قطعی و ۳‌سطحی (`EASY` / `MEDIUM` / `HARD`) برای بازی ۴۰‌خانه‌ای «مونوپولی».
 *
 * ضمانت پایان‌پذیری:
 * - در `AWAITING_AUCTION` ربات بر اساس ارزش استراتژیک ملک تا سقف مشخص پیشنهاد می‌دهد یا `PassAuction` می‌کند.
 * - در `AWAITING_TRADE_RESPONSE` ربات ارزش ریاضی معامله را محاسبه می‌کند و `AcceptTrade` یا `RejectTrade` برمی‌گرداند.
 * - در `AWAITING_DEBT_RESOLUTION` ابتدا `PayDebt`، سپس فروش خانه، سپس رهن (شهر/ایستگاه/خدماتی)، و نهایتاً `DeclareBankruptcy`.
 * - در `AWAITING_BUY_DECISION` ملک‌های باارزش را می‌خرد و موارد نامناسب/غیرقابل‌خرید را به `StartAuction` می‌فرستد.
 */
object TajerShahrBot {

    fun chooseCommand(
        state: TajerShahrState,
        botPlayerId: String,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): TajerShahrCommand? {
        if (state.phase == TajerTurnPhase.MATCH_FINISHED) return null
        val bot = state.playerById(botPlayerId) ?: return null
        if (bot.isBankrupt) return null

        // Sub-phases where a non-active player must respond
        when (state.phase) {
            TajerTurnPhase.AWAITING_AUCTION -> {
                val auction = state.pendingAuction ?: return null
                if (auction.currentBidderId != botPlayerId) return null
                return chooseAuctionCommand(state, bot, auction, difficulty)
            }
            TajerTurnPhase.AWAITING_TRADE_RESPONSE -> {
                val trade = state.pendingTrade ?: return null
                if (trade.targetPlayerId != botPlayerId) return null
                return chooseTradeResponseCommand(state, bot, trade, difficulty)
            }
            else -> Unit
        }

        val actor = state.activePlayer ?: return null
        if (actor.playerId != botPlayerId) return null

        return when (state.phase) {
            TajerTurnPhase.AWAITING_DEBT_RESOLUTION -> chooseDebtCommand(state, actor)
            TajerTurnPhase.AWAITING_BUY_DECISION -> chooseBuyCommand(state, actor, difficulty)
            TajerTurnPhase.AWAITING_ROLL -> chooseRollPhaseCommand(state, actor, difficulty)
            TajerTurnPhase.AWAITING_END_TURN -> chooseEndTurnCommand(state, actor, difficulty)
            TajerTurnPhase.AWAITING_AUCTION,
            TajerTurnPhase.AWAITING_TRADE_RESPONSE,
            TajerTurnPhase.MATCH_FINISHED -> null
        }
    }

    private fun chooseAuctionCommand(
        state: TajerShahrState,
        bot: TajerPlayerState,
        auction: TajerAuctionState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        val tile = TajerShahrBoardAndDecks.tileAt(auction.tileIndex)
        val valuation = evaluateTileStrategicValue(state, tile, bot.playerId, difficulty)
        val reserve = when (difficulty) {
            BotDifficulty.HARD -> 100
            BotDifficulty.MEDIUM -> 140
            BotDifficulty.EASY -> 200
        }
        val step = when {
            auction.currentBid < 60 -> 10
            auction.currentBid < 180 -> 20
            else -> 25
        }
        val nextBid = if (auction.currentBid == 0) maxOf(20, tile.price / 3) else auction.currentBid + step
        val maxAffordable = (bot.cash - reserve).coerceAtLeast(0)
        val maxWilling = minOf(valuation, maxAffordable)
        return if (nextBid <= maxWilling && nextBid <= bot.cash && nextBid > auction.currentBid) {
            TajerShahrCommand.PlaceAuctionBid(nextBid)
        } else {
            TajerShahrCommand.PassAuction
        }
    }

    private fun chooseTradeResponseCommand(
        state: TajerShahrState,
        bot: TajerPlayerState,
        trade: TajerTradeOffer,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        // Evaluate value gained by bot minus value given by bot
        val valueReceived = trade.offeredCash + trade.offeredTileIds.sumOf { tileId ->
            val tile = TajerShahrBoardAndDecks.tileAt(tileId)
            val own = state.properties[tileId]
            val base = if (own?.isMortgaged == true) tile.mortgageValue else evaluateTileStrategicValue(state, tile, bot.playerId, difficulty)
            base
        }
        val valueGiven = trade.requestedCash + trade.requestedTileIds.sumOf { tileId ->
            val tile = TajerShahrBoardAndDecks.tileAt(tileId)
            val own = state.properties[tileId]
            val base = if (own?.isMortgaged == true) tile.mortgageValue else evaluateTileStrategicValue(state, tile, bot.playerId, difficulty)
            // Protect tiles that would complete proposer's monopoly
            val group = tile.colorGroup
            val completesOpponentMonopoly = group != null &&
                TajerShahrBoardAndDecks.tilesInGroup(group).all { t ->
                    t.index == tileId || state.properties[t.index]?.ownerId == trade.proposerId
                }
            if (completesOpponentMonopoly) (base * 135) / 100 else base
        }

        val thresholdPercent = when (difficulty) {
            BotDifficulty.HARD -> 105
            BotDifficulty.MEDIUM -> 95
            BotDifficulty.EASY -> 80
        }
        val canAfford = bot.cash >= trade.requestedCash
        return if (canAfford && valueReceived * 100 >= valueGiven * thresholdPercent) {
            TajerShahrCommand.AcceptTrade
        } else {
            TajerShahrCommand.RejectTrade
        }
    }

    fun evaluateTileStrategicValue(
        state: TajerShahrState,
        tile: TajerBoardTile,
        playerId: String,
        difficulty: BotDifficulty
    ): Int {
        if (!tile.isOwnable) return 0
        val basePercent = when (difficulty) {
            BotDifficulty.HARD -> 100
            BotDifficulty.MEDIUM -> 92
            BotDifficulty.EASY -> 85
        }
        var score = (tile.price * basePercent) / 100
        when (tile.type) {
            TajerTileType.PROPERTY -> {
                val group = tile.colorGroup ?: return score
                val groupTiles = TajerShahrBoardAndDecks.tilesInGroup(group)
                val ownedBySelf = groupTiles.count { state.properties[it.index]?.ownerId == playerId }
                val ownedByOthers = groupTiles.count {
                    val o = state.properties[it.index]?.ownerId
                    o != null && o != playerId
                }
                if (ownedBySelf == groupTiles.size - 1 && ownedByOthers == 0) {
                    // Completing a monopoly!
                    score = (tile.price * 115) / 100
                } else if (ownedBySelf > 0 && ownedByOthers == 0) {
                    score = (tile.price * 105) / 100
                } else if (ownedByOthers == groupTiles.size - 1) {
                    // Blocking an opponent monopoly
                    score = (tile.price * 108) / 100
                }
            }
            TajerTileType.STATION -> {
                val owned = state.countOwnedStations(playerId)
                score = (tile.price * (88 + owned * 10)) / 100
            }
            TajerTileType.UTILITY -> {
                val owned = state.countOwnedUtilities(playerId)
                score = (tile.price * (82 + owned * 16)) / 100
            }
            else -> Unit
        }
        return score
    }

    private fun chooseDebtCommand(
        state: TajerShahrState,
        actor: TajerPlayerState
    ): TajerShahrCommand {
        val debt = state.pendingDebt ?: return TajerShahrCommand.DeclareBankruptcy
        if (actor.cash >= debt.amount) {
            return TajerShahrCommand.PayDebt
        }

        // 1. Sell house (even-selling rule, lowest-price group first)
        val sellableTile = state.propertiesOwnedBy(actor.playerId)
            .filter { (tile, own) ->
                val group = tile.colorGroup ?: return@filter false
                own.level > 0 && own.level >= state.groupMaxLevel(group)
            }
            .minWithOrNull(compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { it.first.price }.thenBy { it.first.index })
        if (sellableTile != null) {
            return TajerShahrCommand.SellHouse(sellableTile.first.index)
        }

        // 2. Mortgage property/station/utility (0 buildings in group; non-monopoly first, lowest price first)
        val mortgageableTile = state.propertiesOwnedBy(actor.playerId)
            .filter { (tile, own) ->
                val group = tile.colorGroup
                !own.isMortgaged && (group == null || state.groupMaxLevel(group) == 0)
            }
            .minWithOrNull(
                compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, _) ->
                    val group = tile.colorGroup
                    if (group != null && state.ownsFullGroup(actor.playerId, group)) 1 else 0
                }.thenBy { it.first.price }.thenBy { it.first.index }
            )
        if (mortgageableTile != null) {
            return TajerShahrCommand.MortgageProperty(mortgageableTile.first.index)
        }

        return TajerShahrCommand.DeclareBankruptcy
    }

    private fun chooseBuyCommand(
        state: TajerShahrState,
        actor: TajerPlayerState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        val tileIndex = state.pendingBuyTileIndex ?: return TajerShahrCommand.StartAuction
        val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
        if (actor.cash < tile.price) {
            return TajerShahrCommand.StartAuction
        }

        val group = tile.colorGroup
        val completesGroup = group != null && TajerShahrBoardAndDecks.tilesInGroup(group).all {
            it.index == tileIndex || state.properties[it.index]?.ownerId == actor.playerId
        }
        val ownsAnyInGroup = group != null && TajerShahrBoardAndDecks.partnerTileIndices(tileIndex).any {
            state.properties[it]?.ownerId == actor.playerId
        }

        val shouldBuy = when (difficulty) {
            BotDifficulty.HARD -> {
                completesGroup || ownsAnyInGroup || (actor.cash - tile.price) >= 100
            }
            BotDifficulty.MEDIUM -> {
                completesGroup || (actor.cash - tile.price) >= 140
            }
            BotDifficulty.EASY -> {
                val deterministicSkip = ((state.rngState xor state.turnNumber.toLong()) and 3L) == 0L
                !deterministicSkip && (actor.cash - tile.price) >= 220
            }
        }
        return if (shouldBuy) TajerShahrCommand.BuyProperty else TajerShahrCommand.StartAuction
    }

    private fun chooseRollPhaseCommand(
        state: TajerShahrState,
        actor: TajerPlayerState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        if (!actor.inJail) return TajerShahrCommand.RollDice

        if (actor.jailFreeCards > 0) {
            val useCard = when (difficulty) {
                BotDifficulty.HARD -> true
                BotDifficulty.MEDIUM -> true
                BotDifficulty.EASY -> actor.jailTurns >= 1
            }
            if (useCard) return TajerShahrCommand.UseJailFreeCard
        }

        val unownedCount = TajerShahrBoardAndDecks.boardTiles.count {
            it.isOwnable && !state.properties.containsKey(it.index)
        }
        val fineReserve = when (difficulty) {
            BotDifficulty.HARD -> 180
            BotDifficulty.MEDIUM -> 250
            BotDifficulty.EASY -> 400
        }
        val shouldPayFine = actor.cash >= TajerShahrConstants.JAIL_FINE + fineReserve &&
            (unownedCount >= 3 || difficulty == BotDifficulty.HARD)
        return if (shouldPayFine) TajerShahrCommand.PayJailFine else TajerShahrCommand.RollDice
    }

    private fun chooseEndTurnCommand(
        state: TajerShahrState,
        actor: TajerPlayerState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        val reserve = when (difficulty) {
            BotDifficulty.HARD -> 180
            BotDifficulty.MEDIUM -> 260
            BotDifficulty.EASY -> 420
        }

        // 1. Unmortgage profitable properties when above reserve (monopoly groups first)
        if (difficulty != BotDifficulty.EASY) {
            val unmortgageCandidate = state.propertiesOwnedBy(actor.playerId)
                .filter { (tile, own) ->
                    own.isMortgaged && actor.cash >= tile.unmortgageCost + reserve
                }
                .minWithOrNull(
                    compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, _) ->
                        val group = tile.colorGroup
                        if (group != null && state.ownsFullGroup(actor.playerId, group)) 0 else 1
                    }.thenBy { it.first.unmortgageCost }.thenBy { it.first.index }
                )
            if (unmortgageCandidate != null) {
                return TajerShahrCommand.UnmortgageProperty(unmortgageCandidate.first.index)
            }
        }

        // 2. Build houses evenly on unmortgaged monopolies when comfortably above reserve
        val buildCandidate = state.propertiesOwnedBy(actor.playerId)
            .filter { (tile, own) ->
                val group = tile.colorGroup ?: return@filter false
                state.ownsFullGroup(actor.playerId, group) &&
                    !state.groupHasMortgage(group) &&
                    own.level < TajerShahrConstants.MAX_BUILDING_LEVEL &&
                    own.level <= state.groupMinLevel(group) &&
                    actor.cash >= tile.houseCost + reserve
            }
            .maxWithOrNull(
                compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, own) ->
                    if (difficulty == BotDifficulty.HARD) {
                        val nextRent = tile.rentLevels.getOrElse(own.level + 1) { 0 }
                        val curRent = tile.rentLevels.getOrElse(own.level) { 0 }
                        (nextRent - curRent) * 100 / tile.houseCost.coerceAtLeast(1)
                    } else {
                        tile.price
                    }
                }.thenBy { -it.first.index }
            )
        if (buildCandidate != null) {
            return TajerShahrCommand.BuildHouse(buildCandidate.first.index)
        }

        return TajerShahrCommand.EndTurn
    }
}

/** Alias matching Phase 64 naming convention. */
typealias TajerShahrBotAi = TajerShahrBot
