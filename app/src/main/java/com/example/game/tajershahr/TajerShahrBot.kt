package com.example.game.tajershahr

import com.example.domain.model.BotDifficulty
import kotlin.math.roundToInt

/**
 * هوش مصنوعی قطعی، استراتژیک و ۳‌سطحی (`EASY` / `MEDIUM` / `HARD`) برای بازی ۴۰‌خانه‌ای «مونوپولی / تاجرشهر» (Phase 72).
 *
 * ویژگی‌ها:
 * - ذخیره نقدی پویا بر اساس اجاره موردانتظار محدوده تاس ۲ تا ۱۲ و فاز بازی
 * - ارزش‌گذاری گروهی رنگ‌ها (ترافیک نارنجی/قرمز/زرد/سرمه‌ای)، پاداش تکمیل مونوپولی و مسدودسازی حریف
 * - مزایده هوشمند بر اساس سقف واقعی ارزش استراتژیک بدون پرداخت اضافی
 * - ارزیابی دقیق دلتای ارزش معامله و پیشنهاد معامله ضداسپم (بدون حلقه یا تکرار)
 * - ساخت‌وساز متوازن با اولویت نقطه شیرین ۳ خانه، استراتژی زندان فازمحور، و رهن پیش از فروش خانه
 *
 * ضمانت پایان‌پذیری:
 * - در تمام فازها دقیقاً یک فرمان معتبر و قابل‌اجرا تولید می‌کند و هرگز به حلقه نامحدود نمی‌رسد.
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
            TajerTurnPhase.AWAITING_DEBT_RESOLUTION -> chooseDebtCommand(state, actor, difficulty)
            TajerTurnPhase.AWAITING_BUY_DECISION -> chooseBuyCommand(state, actor, difficulty)
            TajerTurnPhase.AWAITING_ROLL -> chooseRollPhaseCommand(state, actor, difficulty)
            TajerTurnPhase.AWAITING_END_TURN -> chooseEndTurnCommand(state, actor, difficulty)
            TajerTurnPhase.AWAITING_AUCTION,
            TajerTurnPhase.AWAITING_TRADE_RESPONSE,
            TajerTurnPhase.MATCH_FINISHED -> null
        }
    }

    fun evaluateTileStrategicValue(
        state: TajerShahrState,
        tile: TajerBoardTile,
        playerId: String,
        difficulty: BotDifficulty
    ): Int = TajerShahrBotValuation.evaluateTileStrategicValue(state, tile, playerId, difficulty)

    private fun chooseAuctionCommand(
        state: TajerShahrState,
        bot: TajerPlayerState,
        auction: TajerAuctionState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        val tile = TajerShahrBoardAndDecks.tileAt(auction.tileIndex)
        val baseValuation = evaluateTileStrategicValue(state, tile, bot.playerId, difficulty)
        val reserve = TajerShahrBotValuation.computeSafetyReserve(
            state,
            bot,
            difficulty,
            TajerShahrBotValuation.ReservePurpose.AUCTION
        )

        val group = tile.colorGroup
        val completesOwnMonopoly = group != null && TajerShahrBoardAndDecks.tilesInGroup(group).all {
            it.index == tile.index || state.properties[it.index]?.ownerId == bot.playerId
        }
        val blocksRivalMonopoly = group != null && state.players.any { p ->
            !p.isBankrupt && p.playerId != bot.playerId &&
                TajerShahrBoardAndDecks.tilesInGroup(group).all {
                    it.index == tile.index || state.properties[it.index]?.ownerId == p.playerId
                }
        }

        // Sharp ceiling: Hard never overpays on contested low-value lots, but stretches for monopoly/block
        val ceilingMultiplier = when {
            completesOwnMonopoly && difficulty == BotDifficulty.HARD -> 1.12
            blocksRivalMonopoly && difficulty == BotDifficulty.HARD -> 1.04
            difficulty == BotDifficulty.EASY -> 0.88
            else -> 1.0
        }
        val trueCeiling = (baseValuation * ceilingMultiplier).roundToInt()

        val step = when {
            auction.currentBid < 60 -> 10
            auction.currentBid < 180 -> 20
            else -> 25
        }
        val nextBid = if (auction.currentBid == 0) maxOf(20, tile.price / 3) else auction.currentBid + step

        // Relax safety buffer slightly only for monopoly-completing or critical-blocking lots
        val effectiveReserve = when {
            completesOwnMonopoly && difficulty != BotDifficulty.EASY -> (reserve * 0.45).roundToInt()
            blocksRivalMonopoly && difficulty == BotDifficulty.HARD -> (reserve * 0.65).roundToInt()
            else -> reserve
        }
        val maxAffordable = (bot.cash - effectiveReserve).coerceAtLeast(0)
        val maxWilling = minOf(trueCeiling, maxAffordable)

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
        val accept = TajerShahrBotValuation.evaluateTradeAcceptance(state, bot, trade, difficulty)
        return if (accept) TajerShahrCommand.AcceptTrade else TajerShahrCommand.RejectTrade
    }

    private fun chooseDebtCommand(
        state: TajerShahrState,
        actor: TajerPlayerState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        val debt = state.pendingDebt ?: return TajerShahrCommand.DeclareBankruptcy
        if (actor.cash >= debt.amount) {
            return TajerShahrCommand.PayDebt
        }

        val owned = state.propertiesOwnedBy(actor.playerId)

        // 1. Mortgage NON-MONOPOLY unimproved assets first (10% interest beats losing 50% on selling houses!)
        val nonMonopolyMortgage = owned
            .filter { (tile, own) ->
                val group = tile.colorGroup
                !own.isMortgaged &&
                    (group == null || (!state.ownsFullGroup(actor.playerId, group) && state.groupMaxLevel(group) == 0))
            }
            .minWithOrNull(
                compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, _) ->
                    liquidationPriorityTier(state, tile, actor.playerId)
                }.thenBy { (tile, _) ->
                    evaluateTileStrategicValue(state, tile, actor.playerId, difficulty)
                }.thenBy { it.first.index }
            )
        if (nonMonopolyMortgage != null) {
            return TajerShahrCommand.MortgageProperty(nonMonopolyMortgage.first.index)
        }

        // 2. Sell houses evenly from lowest-yield / above-3-house groups first
        val sellableTile = owned
            .filter { (tile, own) ->
                val group = tile.colorGroup ?: return@filter false
                own.level > 0 && own.level >= state.groupMaxLevel(group)
            }
            .minWithOrNull(
                compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, own) ->
                    val group = tile.colorGroup
                    val traffic = if (group != null) {
                        (TajerShahrBotValuation.colorGroupTrafficMultiplier(group) * 100).roundToInt()
                    } else 100
                    // Prefer trimming hotels/4th houses before dropping below the 3-house sweet spot
                    val excessPenalty = if (own.level >= 4) -40 else 0
                    traffic + excessPenalty
                }.thenBy { it.first.price }.thenBy { it.first.index }
            )
        if (sellableTile != null) {
            return TajerShahrCommand.SellHouse(sellableTile.first.index)
        }

        // 3. Last resort before bankruptcy: mortgage unimproved monopoly properties (lowest-yield group first)
        val monopolyMortgage = owned
            .filter { (tile, own) ->
                val group = tile.colorGroup
                !own.isMortgaged && (group == null || state.groupMaxLevel(group) == 0)
            }
            .minWithOrNull(
                compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, _) ->
                    tile.colorGroup?.let {
                        (TajerShahrBotValuation.colorGroupTrafficMultiplier(it) * 100).roundToInt()
                    } ?: 100
                }.thenBy { it.first.price }.thenBy { it.first.index }
            )
        if (monopolyMortgage != null) {
            return TajerShahrCommand.MortgageProperty(monopolyMortgage.first.index)
        }

        return TajerShahrCommand.DeclareBankruptcy
    }

    /**
     * اولویت نقدشوندگی املاک غیرمونوپولی:
     * ۰ = شرکت خدماتی تکی / گروه رنگی مسدودشده (ارزش بلوکه حفظ می‌شود)
     * ۱ = ایستگاه تکی
     * ۲ = ملک جزئی بدون رقیب (پتانسیل آینده)
     * ۳ = ایستگاه ۲+ یا شرکت خدماتی دوتایی
     */
    private fun liquidationPriorityTier(
        state: TajerShahrState,
        tile: TajerBoardTile,
        playerId: String
    ): Int = when (tile.type) {
        TajerTileType.UTILITY -> if (state.countOwnedUtilities(playerId) <= 1) 0 else 3
        TajerTileType.STATION -> if (state.countOwnedStations(playerId) <= 1) 1 else 3
        TajerTileType.PROPERTY -> {
            val group = tile.colorGroup ?: return 0
            val tiles = TajerShahrBoardAndDecks.tilesInGroup(group)
            val rivalOwnsAny = tiles.any {
                val o = state.properties[it.index]?.ownerId
                o != null && o != playerId && state.playerById(o)?.isBankrupt == false
            }
            if (rivalOwnsAny) 0 else 2
        }
        else -> 0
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
        val blocksRivalMonopoly = group != null && state.players.any { p ->
            !p.isBankrupt && p.playerId != actor.playerId &&
                TajerShahrBoardAndDecks.tilesInGroup(group).all {
                    it.index == tileIndex || state.properties[it.index]?.ownerId == p.playerId
                }
        }
        val ownsAnyInGroup = group != null && TajerShahrBoardAndDecks.partnerTileIndices(tileIndex).any {
            state.properties[it]?.ownerId == actor.playerId
        }

        val reserve = TajerShahrBotValuation.computeSafetyReserve(
            state,
            actor,
            difficulty,
            TajerShahrBotValuation.ReservePurpose.PURCHASE
        )
        val cashAfterBuy = actor.cash - tile.price

        val shouldBuy = when (difficulty) {
            BotDifficulty.HARD -> {
                completesGroup ||
                    blocksRivalMonopoly ||
                    (ownsAnyInGroup && cashAfterBuy >= (reserve / 2)) ||
                    (cashAfterBuy >= reserve && tile.type != TajerTileType.UTILITY) ||
                    (tile.type == TajerTileType.UTILITY && cashAfterBuy >= reserve + 80)
            }
            BotDifficulty.MEDIUM -> {
                completesGroup ||
                    (blocksRivalMonopoly && cashAfterBuy >= reserve / 2) ||
                    (cashAfterBuy >= reserve)
            }
            BotDifficulty.EASY -> {
                val deterministicSkip = ((state.rngState xor state.turnNumber.toLong()) and 3L) == 0L
                !deterministicSkip && cashAfterBuy >= reserve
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

        if (actor.jailFreeCards > 0 &&
            TajerShahrBotValuation.shouldExitJail(state, actor, difficulty, usingFreeCard = true)
        ) {
            return TajerShahrCommand.UseJailFreeCard
        }

        if (actor.cash >= TajerShahrConstants.JAIL_FINE &&
            TajerShahrBotValuation.shouldExitJail(state, actor, difficulty, usingFreeCard = false)
        ) {
            return TajerShahrCommand.PayJailFine
        }

        return TajerShahrCommand.RollDice
    }

    private fun chooseEndTurnCommand(
        state: TajerShahrState,
        actor: TajerPlayerState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        val reserve = TajerShahrBotValuation.computeSafetyReserve(
            state,
            actor,
            difficulty,
            TajerShahrBotValuation.ReservePurpose.BUILDING
        )

        // 1. Unmortgage profitable properties when safely above dynamic reserve (monopoly groups first by traffic)
        if (difficulty != BotDifficulty.EASY) {
            val unmortgageCandidate = state.propertiesOwnedBy(actor.playerId)
                .filter { (tile, own) ->
                    own.isMortgaged && actor.cash >= tile.unmortgageCost + reserve
                }
                .minWithOrNull(
                    compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, _) ->
                        val group = tile.colorGroup
                        when {
                            group != null && state.ownsFullGroup(actor.playerId, group) -> 0
                            tile.type == TajerTileType.STATION && state.countOwnedStations(actor.playerId) >= 2 -> 1
                            else -> 2
                        }
                    }.thenByDescending { (tile, _) ->
                        tile.colorGroup?.let { TajerShahrBotValuation.colorGroupTrafficMultiplier(it) } ?: 1.0
                    }.thenBy { it.first.unmortgageCost }.thenBy { it.first.index }
                )
            if (unmortgageCandidate != null) {
                return TajerShahrCommand.UnmortgageProperty(unmortgageCandidate.first.index)
            }
        }

        // 2. Build houses evenly on unmortgaged monopolies, prioritizing the 3-house ROI sweet spot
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
                    TajerShahrBotValuation.scoreBuildCandidate(tile, own, difficulty)
                }.thenBy { -it.first.index }
            )
        if (buildCandidate != null) {
            return TajerShahrCommand.BuildHouse(buildCandidate.first.index)
        }

        // 3. Propose a high-value, mutually plausible, cooldown-guarded strategic trade
        val tradeProposal = TajerShahrBotValuation.findBestTradeProposal(state, actor, difficulty)
        if (tradeProposal != null) {
            return tradeProposal
        }

        return TajerShahrCommand.EndTurn
    }
}

/** Alias matching Phase 64 naming convention. */
typealias TajerShahrBotAi = TajerShahrBot
