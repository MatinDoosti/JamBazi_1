package com.example.game.tajershahr

import com.example.domain.model.BotDifficulty
import kotlin.math.roundToInt

/**
 * موتور ارزش‌گذاری استراتژیک، تحلیل ریسک اجاره، مدیریت ذخیره نقدی پویا و
 * طراحی/ارزیابی معاملات برای هوش مصنوعی «تاجرشهر / مونوپولی» (Phase 72).
 *
 * تمام توابع ۱۰۰٪ خالص، بدون وضعیت (Stateless)، قطعی (Deterministic) و بسیار سریع هستند.
 */
internal object TajerShahrBotValuation {

    /** احتمال دقیق مجموع دو تاس (۲ تا ۱۲) از ۳۶ حالت ممکن. */
    private val TWO_DICE_WEIGHTS: IntArray = intArrayOf(
        0, 0, // 0, 1
        1, 2, 3, 4, 5, 6, 5, 4, 3, 2, 1 // 2..12
    )

    data class RiskProfile(
        val expectedRentAhead: Double,
        val maxRentAhead: Int,
        val boardMaxEnemyRent: Int,
        val enemyMonopolyCount: Int,
        val enemyDevelopedGroupCount: Int,
        val unownedCount: Int,
        val isEarlyGame: Boolean,
        val isLateGame: Boolean
    )

    enum class ReservePurpose {
        PURCHASE,
        AUCTION,
        BUILDING,
        JAIL_EXIT,
        TRADE_PROPOSAL
    }

    /** ضریب ترافیک و بازدهی بلندمدت هر گروه رنگی در صفحه ۴۰‌خانه‌ای استاندارد. */
    fun colorGroupTrafficMultiplier(group: TajerColorGroup): Double = when (group) {
        TajerColorGroup.ORANGE -> 1.28 // ۶، ۸، ۹ خانه بعد از زندان — بیشترین برخورد!
        TajerColorGroup.RED -> 1.22    // پربرخورد + کارت‌های شانس
        TajerColorGroup.ROYAL_BLUE -> 1.15 // ۲‌تایی + کارت‌های شانس کیش/تهران
        TajerColorGroup.YELLOW -> 1.14
        TajerColorGroup.MAGENTA -> 1.12 // بلافاصله بعد از زندان + کارت شانس مشهد
        TajerColorGroup.SKY -> 1.08    // ارزان و سریع برای ساخت ۳ خانه
        TajerColorGroup.EMERALD -> 1.02 // گران برای توسعه، کارت شانس اصفهان
        TajerColorGroup.BROWN -> 0.94  // ۲‌تایی اما سقف درآمد پایین‌تر
    }

    /** ارزیابی دقیق ریسک برخورد در محدوده تاس ۲ تا ۱۲ و فاز بازی. */
    fun analyzeRisk(
        state: TajerShahrState,
        player: TajerPlayerState
    ): RiskProfile {
        val pos = player.position.mod(TajerShahrConstants.BOARD_SIZE)
        var weightedRentSum = 0.0
        var maxAhead = 0

        for (dice in 2..12) {
            val idx = (pos + dice) % TajerShahrConstants.BOARD_SIZE
            val own = state.properties[idx] ?: continue
            if (own.ownerId == player.playerId || own.isMortgaged) continue
            val owner = state.playerById(own.ownerId)
            if (owner == null || owner.isBankrupt) continue

            val tile = TajerShahrBoardAndDecks.tileAt(idx)
            val rent = TajerShahrStateMachine.calculateRent(state, tile, own, diceSum = dice)
            weightedRentSum += rent * (TWO_DICE_WEIGHTS[dice] / 36.0)
            if (rent > maxAhead) maxAhead = rent
        }

        val unownedCount = TajerShahrBoardAndDecks.boardTiles.count {
            it.isOwnable && !state.properties.containsKey(it.index)
        }

        var boardMaxEnemyRent = 0
        var maxEnemyLevel = 0
        for ((tileIdx, own) in state.properties) {
            if (own.ownerId == player.playerId || own.isMortgaged) continue
            val owner = state.playerById(own.ownerId)
            if (owner == null || owner.isBankrupt) continue
            val tile = TajerShahrBoardAndDecks.tileAt(tileIdx)
            val rent = TajerShahrStateMachine.calculateRent(state, tile, own, diceSum = 7)
            if (rent > boardMaxEnemyRent) boardMaxEnemyRent = rent
            if (own.level > maxEnemyLevel) maxEnemyLevel = own.level
        }

        val enemyIds = state.players.filter { !it.isBankrupt && it.playerId != player.playerId }.map { it.playerId }
        var enemyMonopolies = 0
        var enemyDeveloped = 0
        for (group in TajerColorGroup.entries) {
            for (eid in enemyIds) {
                if (state.ownsFullGroup(eid, group)) {
                    enemyMonopolies++
                    if (state.groupMaxLevel(group) > 0) enemyDeveloped++
                    break
                }
            }
        }

        val isEarly = unownedCount >= 10 && maxEnemyLevel == 0
        val isLate = unownedCount <= 5 || maxEnemyLevel >= 3 || enemyDeveloped >= 2
        return RiskProfile(
            expectedRentAhead = weightedRentSum,
            maxRentAhead = maxAhead,
            boardMaxEnemyRent = boardMaxEnemyRent,
            enemyMonopolyCount = enemyMonopolies,
            enemyDevelopedGroupCount = enemyDeveloped,
            unownedCount = unownedCount,
            isEarlyGame = isEarly,
            isLateGame = isLate
        )
    }

    /**
     * ذخیره نقدی ایمنی پویا بر اساس فاز بازی، ریسک اجاره پیش رو و سطح دشواری ربات.
     */
    fun computeSafetyReserve(
        state: TajerShahrState,
        player: TajerPlayerState,
        difficulty: BotDifficulty,
        purpose: ReservePurpose
    ): Int {
        val risk = analyzeRisk(state, player)
        return when (difficulty) {
            BotDifficulty.EASY -> when (purpose) {
                ReservePurpose.PURCHASE -> 210
                ReservePurpose.AUCTION -> 195
                ReservePurpose.BUILDING -> 360
                ReservePurpose.JAIL_EXIT -> 360
                ReservePurpose.TRADE_PROPOSAL -> 400
            }
            BotDifficulty.MEDIUM -> {
                val base = when {
                    risk.isEarlyGame -> 115
                    risk.isLateGame -> 230
                    else -> 165
                }
                val hazard = (risk.expectedRentAhead * 0.85 + risk.maxRentAhead * 0.20).roundToInt()
                val raw = base + hazard
                when (purpose) {
                    ReservePurpose.PURCHASE -> raw.coerceIn(110, 380)
                    ReservePurpose.AUCTION -> (raw - 20).coerceIn(90, 340)
                    ReservePurpose.BUILDING -> (raw + 50).coerceIn(180, 500)
                    ReservePurpose.JAIL_EXIT -> (raw + 60).coerceIn(180, 480)
                    ReservePurpose.TRADE_PROPOSAL -> (raw + 80).coerceIn(220, 520)
                }
            }
            BotDifficulty.HARD -> {
                val base = when {
                    risk.isEarlyGame -> 85
                    risk.isLateGame -> 240
                    else -> 150
                }
                val hazard = (
                    risk.expectedRentAhead * 1.35 +
                        risk.maxRentAhead * 0.35 +
                        risk.boardMaxEnemyRent * 0.08
                    ).roundToInt()
                val raw = base + hazard
                when (purpose) {
                    ReservePurpose.PURCHASE -> raw.coerceIn(80, 420)
                    ReservePurpose.AUCTION -> (raw - 15).coerceIn(70, 380)
                    ReservePurpose.BUILDING -> (raw + 45).coerceIn(150, 560)
                    ReservePurpose.JAIL_EXIT -> (raw + 55).coerceIn(160, 540)
                    ReservePurpose.TRADE_PROPOSAL -> (raw + 90).coerceIn(200, 560)
                }
            }
        }
    }

    /** ارزش استراتژیک یک ملک از دید بازیکن (با فرض مالکیت یا قصد خرید/مزایده/معامله). */
    fun evaluateTileStrategicValue(
        state: TajerShahrState,
        tile: TajerBoardTile,
        playerId: String,
        difficulty: BotDifficulty
    ): Int {
        if (!tile.isOwnable) return 0
        val own = state.properties[tile.index]
        val mortgagePenaltyFactor = if (own?.isMortgaged == true) 0.55 else 1.0

        val difficultyScale = when (difficulty) {
            BotDifficulty.HARD -> 1.0
            BotDifficulty.MEDIUM -> 0.94
            BotDifficulty.EASY -> 0.85
        }

        val value = when (tile.type) {
            TajerTileType.PROPERTY -> {
                val group = tile.colorGroup ?: return (tile.price * difficultyScale).roundToInt()
                val traffic = if (difficulty == BotDifficulty.EASY) 1.0 else colorGroupTrafficMultiplier(group)
                val groupTiles = TajerShahrBoardAndDecks.tilesInGroup(group)
                val groupSize = groupTiles.size

                var ownedBySelf = 0
                val rivalCounts = HashMap<String, Int>()
                for (t in groupTiles) {
                    if (t.index == tile.index) continue
                    val owner = state.properties[t.index]?.ownerId ?: continue
                    if (owner == playerId) {
                        ownedBySelf++
                    } else if (state.playerById(owner)?.isBankrupt == false) {
                        rivalCounts[owner] = (rivalCounts[owner] ?: 0) + 1
                    }
                }
                val ownedByOthers = rivalCounts.values.sum()
                val maxSingleRival = rivalCounts.values.maxOrNull() ?: 0

                val synergyMult = when {
                    // Completing our own monopoly!
                    ownedBySelf == groupSize - 1 -> when (difficulty) {
                        BotDifficulty.HARD -> 1.62
                        BotDifficulty.MEDIUM -> 1.38
                        BotDifficulty.EASY -> 1.15
                    }
                    // Blocking an opponent who holds all other tiles in the group!
                    maxSingleRival == groupSize - 1 -> when (difficulty) {
                        BotDifficulty.HARD -> 1.36
                        BotDifficulty.MEDIUM -> 1.18
                        BotDifficulty.EASY -> 1.02
                    }
                    // Clean partial progress (no opponent owns any tile in group)
                    ownedBySelf > 0 && ownedByOthers == 0 -> when (difficulty) {
                        BotDifficulty.HARD -> 1.18
                        BotDifficulty.MEDIUM -> 1.08
                        BotDifficulty.EASY -> 1.00
                    }
                    // Contested group: useful trade chip / partial blocker
                    ownedBySelf > 0 && ownedByOthers > 0 -> when (difficulty) {
                        BotDifficulty.HARD -> 0.96
                        BotDifficulty.MEDIUM -> 0.92
                        BotDifficulty.EASY -> 0.88
                    }
                    maxSingleRival > 0 -> when (difficulty) {
                        BotDifficulty.HARD -> 1.04
                        BotDifficulty.MEDIUM -> 0.96
                        BotDifficulty.EASY -> 0.90
                    }
                    else -> 1.0
                }
                tile.price * difficultyScale * traffic * synergyMult * mortgagePenaltyFactor
            }
            TajerTileType.STATION -> {
                val otherOwned = TajerShahrBoardAndDecks.stationIndices.count { idx ->
                    idx != tile.index && state.properties[idx]?.ownerId == playerId
                }
                val maxRivalStations = state.players
                    .filter { !it.isBankrupt && it.playerId != playerId }
                    .maxOfOrNull { p ->
                        TajerShahrBoardAndDecks.stationIndices.count { idx ->
                            idx != tile.index && state.properties[idx]?.ownerId == p.playerId
                        }
                    } ?: 0

                val mult = when (difficulty) {
                    BotDifficulty.HARD -> (0.90 + otherOwned * 0.22 + if (maxRivalStations >= 2) 0.14 else 0.0)
                    BotDifficulty.MEDIUM -> (0.88 + otherOwned * 0.16 + if (maxRivalStations >= 3) 0.10 else 0.0)
                    BotDifficulty.EASY -> (0.80 + otherOwned * 0.08)
                }
                tile.price * mult * mortgagePenaltyFactor
            }
            TajerTileType.UTILITY -> {
                val otherOwned = TajerShahrBoardAndDecks.utilityIndices.count { idx ->
                    idx != tile.index && state.properties[idx]?.ownerId == playerId
                }
                val mult = when (difficulty) {
                    BotDifficulty.HARD -> if (otherOwned >= 1) 0.96 else 0.72
                    BotDifficulty.MEDIUM -> if (otherOwned >= 1) 0.92 else 0.74
                    BotDifficulty.EASY -> if (otherOwned >= 1) 0.86 else 0.76
                }
                tile.price * mult * mortgagePenaltyFactor
            }
            else -> 0.0
        }

        // Factor in existing houses/hotels if any (e.g. for liquidation comparisons)
        val buildingValue = if (own != null && own.level > 0) own.level * tile.houseCost * 0.5 else 0.0
        return (value + buildingValue).roundToInt().coerceAtLeast(1)
    }

    /** ارزش کل پرتفوی املاک یک بازیکن با لحاظ هم‌افزایی مونوپولی و ایستگاه‌ها. */
    fun evaluatePortfolioEquity(
        properties: Map<Int, TajerPropertyOwnership>,
        state: TajerShahrState,
        playerId: String,
        difficulty: BotDifficulty
    ): Int {
        var total = 0
        val player = state.playerById(playerId)
        val ownedTiles = properties.entries.filter { it.value.ownerId == playerId }
        val stationCount = ownedTiles.count { TajerShahrBoardAndDecks.tileAt(it.key).type == TajerTileType.STATION }
        val utilityCount = ownedTiles.count { TajerShahrBoardAndDecks.tileAt(it.key).type == TajerTileType.UTILITY }

        for ((tileIdx, own) in ownedTiles) {
            val tile = TajerShahrBoardAndDecks.tileAt(tileIdx)
            val base = if (own.isMortgaged) tile.mortgageValue.toDouble() else tile.price.toDouble()
            val traffic = if (tile.colorGroup != null && difficulty != BotDifficulty.EASY) {
                colorGroupTrafficMultiplier(tile.colorGroup)
            } else 1.0
            total += (base * traffic).roundToInt()
            if (own.level > 0) {
                total += own.level * tile.houseSellValue
            }
        }

        // Full color-group monopoly bonus (captures real earning power of development rights)
        for (group in TajerColorGroup.entries) {
            val groupTiles = TajerShahrBoardAndDecks.tilesInGroup(group)
            val ownsAll = groupTiles.all { properties[it.index]?.ownerId == playerId }
            val ownsPartialClean = groupTiles.count { properties[it.index]?.ownerId == playerId } == groupTiles.size - 1 &&
                groupTiles.none {
                    val o = properties[it.index]?.ownerId
                    o != null && o != playerId && state.playerById(o)?.isBankrupt == false
                }
            val groupBasePrice = groupTiles.sumOf { it.price }
            val traffic = if (difficulty == BotDifficulty.EASY) 1.0 else colorGroupTrafficMultiplier(group)
            if (ownsAll) {
                val mult = when (difficulty) {
                    BotDifficulty.HARD -> 0.85
                    BotDifficulty.MEDIUM -> 0.58
                    BotDifficulty.EASY -> 0.25
                }
                total += (groupBasePrice * mult * traffic).roundToInt()
            } else if (ownsPartialClean) {
                val mult = when (difficulty) {
                    BotDifficulty.HARD -> 0.14
                    BotDifficulty.MEDIUM -> 0.08
                    BotDifficulty.EASY -> 0.02
                }
                total += (groupBasePrice * mult * traffic).roundToInt()
            }
        }

        // Station synergy bonus
        total += when (stationCount) {
            2 -> 70
            3 -> 210
            4 -> 420
            else -> 0
        }
        // Utility pair synergy bonus
        if (utilityCount >= 2) {
            total += 45
        }
        // Tiny tie-breaker stability using player cash if needed externally
        if (player == null) return total
        return total
    }

    /** اعمال مجازی یک معامله روی نقشه املاک جهت محاسبه دقیق دلتای ارزش خالص. */
    fun simulateTradeProperties(
        current: Map<Int, TajerPropertyOwnership>,
        proposerId: String,
        targetId: String,
        offeredTileIds: List<Int>,
        requestedTileIds: List<Int>
    ): Map<Int, TajerPropertyOwnership> {
        val next = LinkedHashMap(current)
        for (id in offeredTileIds) {
            next[id]?.let { next[id] = it.copy(ownerId = targetId) }
        }
        for (id in requestedTileIds) {
            next[id]?.let { next[id] = it.copy(ownerId = proposerId) }
        }
        return next
    }

    /** ارزیابی ارزش خالص یک معامله از دید هر دو طرف (با احتساب مونوپولی جدید و مسدودسازی). */
    fun evaluateTradeAcceptance(
        state: TajerShahrState,
        bot: TajerPlayerState,
        trade: TajerTradeOffer,
        difficulty: BotDifficulty
    ): Boolean {
        if (bot.cash < trade.requestedCash) return false
        val postProps = simulateTradeProperties(
            current = state.properties,
            proposerId = trade.proposerId,
            targetId = trade.targetPlayerId,
            offeredTileIds = trade.offeredTileIds,
            requestedTileIds = trade.requestedTileIds
        )

        val preBotEquity = evaluatePortfolioEquity(state.properties, state, bot.playerId, difficulty)
        val postBotEquity = evaluatePortfolioEquity(postProps, state, bot.playerId, difficulty)
        val botNetDelta = (postBotEquity - preBotEquity) + (trade.offeredCash - trade.requestedCash)

        val prePropEquity = evaluatePortfolioEquity(state.properties, state, trade.proposerId, difficulty)
        val postPropEquity = evaluatePortfolioEquity(postProps, state, trade.proposerId, difficulty)
        val propNetDelta = (postPropEquity - prePropEquity) + (trade.requestedCash - trade.offeredCash)

        val botCompletesMonopoly = completesNewColorGroup(state.properties, postProps, bot.playerId)
        val proposerCompletesMonopoly = completesNewColorGroup(state.properties, postProps, trade.proposerId)

        // Cash safety check: don't hand away our last safety cash unless we complete a monopoly
        val postCash = bot.cash - trade.requestedCash + trade.offeredCash
        val reserve = computeSafetyReserve(state, bot, difficulty, ReservePurpose.PURCHASE)
        if (!botCompletesMonopoly && trade.requestedCash > 0 && postCash < reserve / 2) {
            return false
        }

        // Prevent lopsided trades gifting a monopoly without real compensation
        if (difficulty != BotDifficulty.EASY && proposerCompletesMonopoly && !botCompletesMonopoly) {
            val minNeededForGivingMonopoly = when (difficulty) {
                BotDifficulty.HARD -> maxOf(140, (propNetDelta * 0.85).roundToInt())
                BotDifficulty.MEDIUM -> maxOf(60, (propNetDelta * 0.55).roundToInt())
                BotDifficulty.EASY -> 0
            }
            if (botNetDelta < minNeededForGivingMonopoly) return false
        }

        // Hard bot refuses to give rival a vastly stronger monopoly even in a swap
        if (difficulty == BotDifficulty.HARD && proposerCompletesMonopoly && botCompletesMonopoly) {
            if (botNetDelta < -40 && propNetDelta > 220) return false
        }

        return when (difficulty) {
            BotDifficulty.HARD -> botNetDelta >= 0 && (botNetDelta >= (propNetDelta * 0.25).roundToInt() || botCompletesMonopoly)
            BotDifficulty.MEDIUM -> botNetDelta >= -25
            BotDifficulty.EASY -> botNetDelta >= -90
        }
    }

    fun completesNewColorGroup(
        before: Map<Int, TajerPropertyOwnership>,
        after: Map<Int, TajerPropertyOwnership>,
        playerId: String
    ): Boolean = TajerColorGroup.entries.any { group ->
        val tiles = TajerShahrBoardAndDecks.tilesInGroup(group)
        val ownedBefore = tiles.all { before[it.index]?.ownerId == playerId }
        val ownedAfter = tiles.all { after[it.index]?.ownerId == playerId }
        !ownedBefore && ownedAfter
    }

    /** آیا ربات باید برای خروج از زندان جریمه/کارت بدهد یا در زندان بماند؟ */
    fun shouldExitJail(
        state: TajerShahrState,
        actor: TajerPlayerState,
        difficulty: BotDifficulty,
        usingFreeCard: Boolean
    ): Boolean {
        val risk = analyzeRisk(state, actor)
        // Compute expected rent right outside Jail (tiles 12..22 = Magenta, Orange, Red, West Station)
        var exitDanger = 0.0
        for (dice in 2..12) {
            val idx = (TajerShahrConstants.JAIL_TILE_INDEX + dice) % TajerShahrConstants.BOARD_SIZE
            val own = state.properties[idx] ?: continue
            if (own.ownerId == actor.playerId || own.isMortgaged) continue
            val owner = state.playerById(own.ownerId)
            if (owner == null || owner.isBankrupt) continue
            val tile = TajerShahrBoardAndDecks.tileAt(idx)
            val rent = TajerShahrStateMachine.calculateRent(state, tile, own, diceSum = dice)
            exitDanger += rent * (TWO_DICE_WEIGHTS[dice] / 36.0)
        }

        if (difficulty == BotDifficulty.EASY) {
            return if (usingFreeCard) {
                actor.jailTurns >= 1
            } else {
                actor.cash >= TajerShahrConstants.JAIL_FINE + 360 && risk.unownedCount >= 4
            }
        }

        val stayBecauseDangerous = (risk.isLateGame && exitDanger >= 110.0) ||
            (risk.enemyDevelopedGroupCount >= 1 && exitDanger >= 170.0 && risk.unownedCount <= 6)

        if (usingFreeCard) {
            // Save the Get-Out-of-Jail card when it's actually safer inside Jail!
            if (stayBecauseDangerous && difficulty == BotDifficulty.HARD) return false
            return risk.unownedCount >= 3 || actor.jailTurns == 0 && !stayBecauseDangerous
        }

        if (stayBecauseDangerous) return false
        val reserve = computeSafetyReserve(state, actor, difficulty, ReservePurpose.JAIL_EXIT)
        if (actor.cash < TajerShahrConstants.JAIL_FINE + reserve) return false

        return when (difficulty) {
            BotDifficulty.HARD -> risk.unownedCount >= 4 || (risk.isEarlyGame && exitDanger < 60.0)
            BotDifficulty.MEDIUM -> risk.unownedCount >= 5 && exitDanger < 85.0
            BotDifficulty.EASY -> false
        }
    }

    /** امتیاز اولویت ساخت خانه برای رسیدن سریع به نقطه شیرین ۳ خانه (بهترین ROI). */
    fun scoreBuildCandidate(
        tile: TajerBoardTile,
        own: TajerPropertyOwnership,
        difficulty: BotDifficulty
    ): Int {
        val nextLevel = own.level + 1
        val nextRent = tile.rentLevels.getOrElse(nextLevel) { 0 }
        val curRent = tile.rentLevels.getOrElse(own.level) { 0 }
        val marginalRoi = ((nextRent - curRent) * 100) / tile.houseCost.coerceAtLeast(1)
        if (difficulty != BotDifficulty.HARD) {
            return if (nextLevel <= 3) tile.price + 200 else tile.price
        }
        val group = tile.colorGroup
        val trafficBonus = if (group != null) (colorGroupTrafficMultiplier(group) * 100).roundToInt() else 100
        // Massive priority boost for reaching the classic 3-house ROI sweet spot before upgrading to 4/hotel
        val sweetSpotBonus = when (nextLevel) {
            3 -> 450
            2 -> 320
            1 -> 260
            4 -> 90
            else -> 40
        }
        return marginalRoi + trafficBonus + sweetSpotBonus
    }

    /**
     * پیشنهاد هوشمند و ضداسپم معامله (فقط `MEDIUM` / `HARD` در فاز `AWAITING_END_TURN`).
     * برای جلوگیری از حلقه یا اسپم، تاریخچه `state.recentEvents` را بررسی می‌کند.
     */
    fun findBestTradeProposal(
        state: TajerShahrState,
        bot: TajerPlayerState,
        difficulty: BotDifficulty
    ): TajerShahrCommand.ProposeTrade? {
        if (difficulty == BotDifficulty.EASY) return null
        if (state.phase != TajerTurnPhase.AWAITING_END_TURN) return null
        if (state.pendingTrade != null || state.pendingAuction != null) return null

        val minCooldownTurns = if (difficulty == BotDifficulty.HARD) 5 else 8
        val recentlyProposed = state.recentEvents.any { ev ->
            ev.actorId == bot.playerId &&
                ev.summaryFa.contains("پیشنهاد معامله") &&
                (state.turnNumber - ev.turnNumber) < minCooldownTurns
        }
        if (recentlyProposed) return null

        val reserve = computeSafetyReserve(state, bot, difficulty, ReservePurpose.TRADE_PROPOSAL)
        val spendableCash = (bot.cash - reserve).coerceAtLeast(0)

        // Check color groups where bot is EXACTLY 1 tile away from completing a monopoly!
        val missingTargets = mutableListOf<Triple<TajerColorGroup, TajerBoardTile, TajerPlayerState>>()
        for (group in TajerColorGroup.entries) {
            val tiles = TajerShahrBoardAndDecks.tilesInGroup(group)
            val missing = tiles.filter { state.properties[it.index]?.ownerId != bot.playerId }
            if (missing.size != 1) continue
            val targetTile = missing.first()
            val ownerId = state.properties[targetTile.index]?.ownerId ?: continue
            if (state.groupMaxLevel(group) > 0) continue
            val owner = state.playerById(ownerId) ?: continue
            if (owner.isBankrupt || owner.playerId == bot.playerId) continue
            missingTargets += Triple(group, targetTile, owner)
        }
        if (missingTargets.isEmpty()) return null

        // Sort candidate targets by highest traffic multiplier first (Orange > Red > Royal Blue > ...)
        missingTargets.sortByDescending { colorGroupTrafficMultiplier(it.first) }

        // Gather tradeable (non-monopoly, zero-building) properties owned by bot
        val botTradeable = state.propertiesOwnedBy(bot.playerId)
            .filter { (tile, _) ->
                val g = tile.colorGroup
                (g == null || (!state.ownsFullGroup(bot.playerId, g) && state.groupMaxLevel(g) == 0))
            }
            .map { it.first }

        var bestOffer: TajerShahrCommand.ProposeTrade? = null
        var bestScore = Int.MIN_VALUE

        for ((_, targetTile, target) in missingTargets) {
            val targetValueForSelf = evaluateTileStrategicValue(state, targetTile, target.playerId, difficulty)
            val minTargetOfferValue = (targetValueForSelf * 1.05).roundToInt()

            // Option A: Pure cash offer (if bot has comfortable surplus cash)
            val cashPrice = ((targetTile.price * 1.45).roundToInt() / 10) * 10
            val roundedCashPrice = maxOf(cashPrice, ((minTargetOfferValue + 9) / 10) * 10)
            if (roundedCashPrice in 1..spendableCash && roundedCashPrice <= TajerShahrConstants.MAX_TRADE_CASH) {
                val candidate = TajerShahrCommand.ProposeTrade(
                    targetPlayerId = target.playerId,
                    offeredTileIds = emptyList(),
                    requestedTileIds = listOf(targetTile.index),
                    offeredCash = roundedCashPrice,
                    requestedCash = 0
                )
                val score = scoreProposalIfMutuallyPlausible(state, bot, target, candidate, difficulty)
                if (score != null && score > bestScore) {
                    bestScore = score
                    bestOffer = candidate
                }
            }

            // Option B: 1-for-1 property swap (+ optional cash sweetener)
            for (giveTile in botTradeable) {
                val giveGroup = giveTile.colorGroup
                val extraCash = (minTargetOfferValue - evaluateTileStrategicValue(state, giveTile, target.playerId, difficulty))
                    .coerceAtLeast(0)
                    .let { ((it + 9) / 10) * 10 }
                if (extraCash > spendableCash) continue
                // Skip if giving tile has buildings in its group (already filtered, double-safe)
                if (giveGroup != null && state.groupMaxLevel(giveGroup) > 0) continue

                val candidate = TajerShahrCommand.ProposeTrade(
                    targetPlayerId = target.playerId,
                    offeredTileIds = listOf(giveTile.index),
                    requestedTileIds = listOf(targetTile.index),
                    offeredCash = extraCash,
                    requestedCash = 0
                )
                val score = scoreProposalIfMutuallyPlausible(state, bot, target, candidate, difficulty)
                if (score != null && score > bestScore) {
                    bestScore = score
                    bestOffer = candidate
                }
            }

            // Option C (HARD only): 2-for-1 property swap for completing a high-value monopoly
            if (difficulty == BotDifficulty.HARD && botTradeable.size >= 2) {
                val sortedChips = botTradeable.sortedBy { it.price }.take(4)
                for (i in sortedChips.indices) {
                    for (j in i + 1 until sortedChips.size) {
                        val t1 = sortedChips[i]
                        val t2 = sortedChips[j]
                        if (t1.colorGroup != null && t1.colorGroup == t2.colorGroup) continue
                        val candidate = TajerShahrCommand.ProposeTrade(
                            targetPlayerId = target.playerId,
                            offeredTileIds = listOf(t1.index, t2.index).sorted(),
                            requestedTileIds = listOf(targetTile.index),
                            offeredCash = 0,
                            requestedCash = 0
                        )
                        val score = scoreProposalIfMutuallyPlausible(state, bot, target, candidate, difficulty)
                        if (score != null && score > bestScore) {
                            bestScore = score
                            bestOffer = candidate
                        }
                    }
                }
            }
        }

        return bestOffer
    }

    private fun scoreProposalIfMutuallyPlausible(
        state: TajerShahrState,
        proposer: TajerPlayerState,
        target: TajerPlayerState,
        offer: TajerShahrCommand.ProposeTrade,
        difficulty: BotDifficulty
    ): Int? {
        // Strict mirror of StateMachine.validateTradeTerms to guarantee 0 rejections
        if (offer.offeredCash < 0 || offer.requestedCash < 0) return null
        if (offer.offeredCash > proposer.cash || offer.requestedCash > target.cash) return null
        if (offer.offeredTileIds.isEmpty() && offer.requestedTileIds.isEmpty() &&
            offer.offeredCash == 0 && offer.requestedCash == 0
        ) return null

        val postProps = simulateTradeProperties(
            current = state.properties,
            proposerId = proposer.playerId,
            targetId = target.playerId,
            offeredTileIds = offer.offeredTileIds,
            requestedTileIds = offer.requestedTileIds
        )

        val propDelta = (evaluatePortfolioEquity(postProps, state, proposer.playerId, difficulty) -
            evaluatePortfolioEquity(state.properties, state, proposer.playerId, difficulty)) +
            (offer.requestedCash - offer.offeredCash)
        val targetDelta = (evaluatePortfolioEquity(postProps, state, target.playerId, difficulty) -
            evaluatePortfolioEquity(state.properties, state, target.playerId, difficulty)) +
            (offer.offeredCash - offer.requestedCash)

        if (propDelta <= 60) return null
        if (targetDelta < 0) return null

        val targetGetsMonopoly = completesNewColorGroup(state.properties, postProps, target.playerId)
        val propGetsMonopoly = completesNewColorGroup(state.properties, postProps, proposer.playerId)
        if (!propGetsMonopoly) return null
        if (difficulty == BotDifficulty.HARD && targetGetsMonopoly && targetDelta > propDelta + 60) return null

        return propDelta - (targetDelta / 4)
    }
}
