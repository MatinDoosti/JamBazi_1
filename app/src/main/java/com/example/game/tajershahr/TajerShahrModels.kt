package com.example.game.tajershahr

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object TajerShahrConstants {
    const val GAME_ID: String = "tajer_shahr"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 6
    const val BOARD_SIZE: Int = 40

    const val DEFAULT_STARTING_CASH: Int = 1500
    const val MIN_STARTING_CASH: Int = 500
    const val MAX_STARTING_CASH: Int = 5000

    const val GO_SALARY: Int = 200
    const val MIN_GO_SALARY: Int = 50
    const val MAX_GO_SALARY: Int = 500

    const val JAIL_TILE_INDEX: Int = 10
    const val FREE_PARKING_TILE_INDEX: Int = 20
    const val GO_TO_JAIL_TILE_INDEX: Int = 30
    const val JAIL_FINE: Int = 50
    const val MAX_JAIL_FAILED_ROLLS: Int = 3

    const val MAX_BUILDING_LEVEL: Int = 5 // 1..4 = خانه, 5 = هتل / کاروانسرا
    const val DEFAULT_MAX_ROUNDS: Int = 20 // 0 = نامحدود تا آخرین بازیکن
    const val MIN_FINITE_MAX_ROUNDS: Int = 6
    const val MAX_FINITE_MAX_ROUNDS: Int = 60

    const val MAX_RECENT_EVENTS: Int = 10
    const val MAX_TRADE_CASH: Int = 1_000_000
    const val MAX_AUCTION_BID: Int = 1_000_000

    const val KEY_STARTING_CASH: String = "ts_starting_cash"
    const val KEY_MAX_ROUNDS: String = "ts_max_rounds"
    const val KEY_GO_SALARY: String = "ts_go_salary"
    const val KEY_MATCH_SEED: String = "ts_match_seed"
}

enum class TajerTileType {
    START,
    PROPERTY,
    STATION,
    UTILITY,
    CHANCE,
    TREASURY,
    JAIL,
    FREE_PARKING,
    GO_TO_JAIL,
    TAX
}

enum class TajerColorGroup(val labelFa: String) {
    BROWN("قهوه‌ای"),
    SKY("آبی آسمانی"),
    MAGENTA("سرخابی"),
    ORANGE("نارنجی"),
    RED("قرمز"),
    YELLOW("زرد"),
    EMERALD("زمردی"),
    ROYAL_BLUE("سرمه‌ای")
}

enum class TajerTurnPhase {
    AWAITING_ROLL,
    AWAITING_BUY_DECISION,
    AWAITING_AUCTION,
    AWAITING_TRADE_RESPONSE,
    AWAITING_DEBT_RESOLUTION,
    AWAITING_END_TURN,
    MATCH_FINISHED
}

enum class TajerCardDeckType(val labelFa: String) {
    CHANCE("شانس"),
    TREASURY("خزانه")
}

sealed interface TajerCardEffect {
    data class GainCash(val amount: Int) : TajerCardEffect
    data class PayCash(val amount: Int) : TajerCardEffect
    data class CollectFromAll(val amountPerPlayer: Int) : TajerCardEffect
    data class PayToAll(val amountPerPlayer: Int) : TajerCardEffect
    data class AdvanceToTile(val tileIndex: Int, val collectGoIfPassed: Boolean = true) : TajerCardEffect
    data class AdvanceToNearestStation(val payDoubleRent: Boolean = true) : TajerCardEffect
    data class AdvanceToNearestUtility(val diceMultiplier: Int = 10) : TajerCardEffect
    data class MoveRelative(val delta: Int) : TajerCardEffect
    data object GoToJail : TajerCardEffect
    data object GetOutOfJailFree : TajerCardEffect
    data class PropertyRepairs(val perHouse: Int, val perHotel: Int) : TajerCardEffect
}

enum class TajerEndReason(val titleFa: String) {
    LAST_STANDING("آخرین تاجر باقی‌مانده در شهر برنده شد."),
    ROUND_LIMIT_REACHED("سقف دورهای بازی به پایان رسید و برترین تاجر بر اساس دارایی خالص مشخص شد."),
    INSUFFICIENT_ACTIVE_PLAYERS("تعداد بازیکنان فعال برای ادامه بازی کافی نیست."),
    EARLY_TERMINATION("مسابقه زودتر از موعد به پایان رسید.")
}

data class TajerBoardTile(
    val index: Int,
    val nameFa: String,
    val type: TajerTileType,
    val colorGroup: TajerColorGroup? = null,
    val price: Int = 0,
    val houseCost: Int = 0,
    val rentLevels: List<Int> = emptyList(),
    val taxAmount: Int = 0
) {
    val isOwnable: Boolean
        get() = type == TajerTileType.PROPERTY ||
            type == TajerTileType.STATION ||
            type == TajerTileType.UTILITY

    val mortgageValue: Int
        get() = price / 2

    /** Canonical 10% unmortgage interest, rounded up using exact integer math. */
    val unmortgageCost: Int
        get() = mortgageValue + ((mortgageValue * 10 + 99) / 100)

    val houseSellValue: Int
        get() = houseCost / 2
}

data class TajerCard(
    val id: String,
    val deck: TajerCardDeckType,
    val titleFa: String,
    val descriptionFa: String,
    val effect: TajerCardEffect
)

data class TajerPropertyOwnership(
    val ownerId: String,
    val level: Int = 0,
    val isMortgaged: Boolean = false
)

data class TajerPlayerState(
    val playerId: String,
    val displayName: String,
    val position: Int = 0,
    val cash: Int,
    val inJail: Boolean = false,
    val jailTurns: Int = 0,
    val jailFreeCards: Int = 0,
    val isBankrupt: Boolean = false,
    val bankruptOrder: Int = 0,
    val turnsTaken: Int = 0
)

data class TajerPendingDebt(
    val debtorId: String,
    val creditorId: String?,
    val amount: Int,
    val reasonFa: String,
    val releaseFromJailOnPay: Boolean = false,
    val pendingJailDice: Pair<Int, Int>? = null,
    val payToAllPerPlayer: Int = 0
)

data class TajerAuctionState(
    val tileIndex: Int,
    val currentBid: Int,
    val highestBidderId: String?,
    val activeBidderIds: List<String>,
    val currentBidderIndex: Int,
    val returnPhase: TajerTurnPhase = TajerTurnPhase.AWAITING_END_TURN
) {
    val currentBidderId: String?
        get() = activeBidderIds.getOrNull(currentBidderIndex)
}

data class TajerTradeOffer(
    val proposerId: String,
    val targetPlayerId: String,
    val offeredTileIds: List<Int>,
    val requestedTileIds: List<Int>,
    val offeredCash: Int,
    val requestedCash: Int,
    val returnPhase: TajerTurnPhase = TajerTurnPhase.AWAITING_END_TURN
)

// Animation-ready immutable event telemetry (consumed by Phase 65 UI)

data class TajerRentTransferEvent(
    val sequenceId: Int,
    val payerId: String,
    val receiverId: String,
    val amount: Int,
    val tileIndex: Int
)

data class TajerDrawnCardEvent(
    val sequenceId: Int,
    val deckType: TajerCardDeckType,
    val titleFa: String,
    val bodyFa: String,
    val deltaCash: Int,
    val cardId: String = ""
)

data class TajerJailEvent(
    val sequenceId: Int,
    val playerId: String,
    val reasonFa: String
)

data class TajerDiceRollEvent(
    val sequenceId: Int,
    val die1: Int,
    val die2: Int,
    val isDoubles: Boolean,
    val playerId: String
)

data class TajerRulesConfig(
    val startingCash: Int = TajerShahrConstants.DEFAULT_STARTING_CASH,
    val maxRounds: Int = TajerShahrConstants.DEFAULT_MAX_ROUNDS,
    val goSalary: Int = TajerShahrConstants.GO_SALARY,
    val matchSeed: String = ""
) {
    fun validate(playerCount: Int = TajerShahrConstants.MIN_PLAYERS): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in TajerShahrConstants.MIN_PLAYERS..TajerShahrConstants.MAX_PLAYERS) {
            errors += "بازی «مونوپولی» برای ${PersianDigits.format(TajerShahrConstants.MIN_PLAYERS)} تا ${PersianDigits.format(TajerShahrConstants.MAX_PLAYERS)} بازیکن طراحی شده است."
        }
        if (startingCash !in TajerShahrConstants.MIN_STARTING_CASH..TajerShahrConstants.MAX_STARTING_CASH) {
            errors += "سرمایه اولیه باید بین \u2066\$۵۰۰\u2069 تا \u2066\$۵٬۰۰۰\u2069 دلار باشد."
        }
        if (maxRounds != 0 && maxRounds !in TajerShahrConstants.MIN_FINITE_MAX_ROUNDS..TajerShahrConstants.MAX_FINITE_MAX_ROUNDS) {
            errors += "تعداد دور باید ۰ (نامحدود) یا بین ۶ تا ۶۰ دور باشد."
        }
        if (goSalary !in TajerShahrConstants.MIN_GO_SALARY..TajerShahrConstants.MAX_GO_SALARY) {
            errors += "پاداش عبور از خانه شروع باید بین \u2066\$۵۰\u2069 تا \u2066\$۵۰۰\u2069 دلار باشد."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        TajerShahrConstants.KEY_STARTING_CASH to startingCash.toString(),
        TajerShahrConstants.KEY_MAX_ROUNDS to maxRounds.toString(),
        TajerShahrConstants.KEY_GO_SALARY to goSalary.toString(),
        TajerShahrConstants.KEY_MATCH_SEED to matchSeed
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<TajerRulesConfig> = runCatching {
            val startingCash = raw[TajerShahrConstants.KEY_STARTING_CASH]?.trim()?.takeIf { it.isNotEmpty() }?.toInt()
                ?: TajerShahrConstants.DEFAULT_STARTING_CASH
            val maxRounds = raw[TajerShahrConstants.KEY_MAX_ROUNDS]?.trim()?.takeIf { it.isNotEmpty() }?.toInt()
                ?: TajerShahrConstants.DEFAULT_MAX_ROUNDS
            val goSalary = raw[TajerShahrConstants.KEY_GO_SALARY]?.trim()?.takeIf { it.isNotEmpty() }?.toInt()
                ?: TajerShahrConstants.GO_SALARY
            val matchSeed = raw[TajerShahrConstants.KEY_MATCH_SEED].orEmpty()
            TajerRulesConfig(
                startingCash = startingCash,
                maxRounds = maxRounds,
                goSalary = goSalary,
                matchSeed = matchSeed
            )
        }
    }
}

data class TajerEventRecord(
    val turnNumber: Int,
    val actorId: String,
    val summaryFa: String,
    val dice: Pair<Int, Int>? = null,
    val drawnCardId: String? = null
)

data class TajerStanding(
    val playerId: String,
    val displayName: String,
    val rank: Int,
    val netWorth: Int,
    val cash: Int,
    val propertiesCount: Int,
    val isBankrupt: Boolean,
    val bankruptOrder: Int
)

data class TajerShahrState(
    val rules: TajerRulesConfig,
    val players: List<TajerPlayerState>,
    val properties: Map<Int, TajerPropertyOwnership>,
    val activePlayerIndex: Int,
    val phase: TajerTurnPhase,
    val roundNumber: Int,
    val turnNumber: Int,
    val consecutiveDoubles: Int,
    val lastDice: Pair<Int, Int>?,
    val pendingBuyTileIndex: Int?,
    val pendingDebt: TajerPendingDebt?,
    val chanceDeckOrder: List<String>,
    val chanceCursor: Int,
    val treasuryDeckOrder: List<String>,
    val treasuryCursor: Int,
    val rngState: Long,
    val lastEvent: TajerEventRecord?,
    val recentEvents: List<TajerEventRecord>,
    val winnerIds: List<String>,
    val endReason: TajerEndReason?,
    val standings: List<TajerStanding>,
    val participants: Map<PlayerId, GameParticipantSnapshot> = emptyMap(),
    val pendingAuction: TajerAuctionState? = null,
    val pendingTrade: TajerTradeOffer? = null,
    val eventSequenceId: Int = 0,
    val lastRentTransfer: TajerRentTransferEvent? = null,
    val lastDrawnCard: TajerDrawnCardEvent? = null,
    val lastJailEvent: TajerJailEvent? = null,
    val lastDiceRoll: TajerDiceRollEvent? = null
) {
    val activePlayer: TajerPlayerState?
        get() = players.getOrNull(activePlayerIndex)?.takeIf { !it.isBankrupt }

    /** The player who is expected to submit the next command right now (handles Auction & Trade sub-phases). */
    val actingPlayerId: String?
        get() = when (phase) {
            TajerTurnPhase.AWAITING_AUCTION -> pendingAuction?.currentBidderId
            TajerTurnPhase.AWAITING_TRADE_RESPONSE -> pendingTrade?.targetPlayerId
            TajerTurnPhase.MATCH_FINISHED -> null
            else -> activePlayer?.playerId
        }

    fun playerById(playerId: String): TajerPlayerState? =
        players.firstOrNull { it.playerId == playerId }

    fun propertiesOwnedBy(playerId: String): List<Pair<TajerBoardTile, TajerPropertyOwnership>> =
        properties.entries
            .filter { it.value.ownerId == playerId }
            .sortedBy { it.key }
            .map { TajerShahrBoardAndDecks.tileAt(it.key) to it.value }

    fun countOwnedByType(playerId: String, type: TajerTileType): Int =
        properties.entries.count { (tileIndex, ownership) ->
            ownership.ownerId == playerId && TajerShahrBoardAndDecks.tileAt(tileIndex).type == type
        }

    fun countOwnedStations(playerId: String): Int =
        countOwnedByType(playerId, TajerTileType.STATION)

    fun countOwnedUtilities(playerId: String): Int =
        countOwnedByType(playerId, TajerTileType.UTILITY)

    fun ownsFullGroup(playerId: String, group: TajerColorGroup): Boolean =
        TajerShahrBoardAndDecks.tilesInGroup(group).all { tile ->
            properties[tile.index]?.ownerId == playerId
        }

    fun groupHasMortgage(group: TajerColorGroup): Boolean =
        TajerShahrBoardAndDecks.tilesInGroup(group).any { tile ->
            properties[tile.index]?.isMortgaged == true
        }

    fun groupMaxLevel(group: TajerColorGroup): Int =
        TajerShahrBoardAndDecks.tilesInGroup(group).maxOfOrNull { tile ->
            properties[tile.index]?.level ?: 0
        } ?: 0

    fun groupMinLevel(group: TajerColorGroup): Int =
        TajerShahrBoardAndDecks.tilesInGroup(group).minOfOrNull { tile ->
            properties[tile.index]?.level ?: 0
        } ?: 0

    fun netWorthOf(playerId: String): Int {
        val player = playerById(playerId) ?: return 0
        if (player.isBankrupt) return 0
        var assetValue = 0
        for ((tileIndex, ownership) in properties) {
            if (ownership.ownerId == playerId) {
                val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
                assetValue += if (ownership.isMortgaged) tile.mortgageValue else tile.price
                assetValue += ownership.level * tile.houseCost
            }
        }
        return player.cash + assetValue
    }

    fun toPlayerMatchStandings(): List<PlayerMatchStanding> =
        standings.map { standing ->
            PlayerMatchStanding(
                playerId = PlayerId(standing.playerId),
                totalScore = standing.netWorth,
                rank = standing.rank
            )
        }
}
