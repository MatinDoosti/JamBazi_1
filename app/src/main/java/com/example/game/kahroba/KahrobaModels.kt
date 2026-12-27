package com.example.game.kahroba

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

/**
 * ثابت‌های رسمی بازی #۲۴: «کهربا» (Kahroba / Splendor).
 */
object KahrobaConstants {
    const val GAME_ID: String = "kahroba"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 4
    const val DEFAULT_TOTAL_PLAYERS: Int = 4

    const val BOARD_SLOTS_PER_TIER: Int = 4
    const val MAX_RESERVED_CARDS: Int = 3
    const val MAX_TOKEN_LIMIT: Int = 10
    const val MIN_BANK_FOR_DOUBLE_PICK: Int = 4
    const val GOLD_TOKEN_SUPPLY: Int = 5
    const val CITIES_IN_PLAY: Int = 3

    const val KEY_VARIANT: String = "variant"

    fun initialStandardTokenCount(playerCount: Int): Int = when (playerCount) {
        2 -> 4
        3 -> 5
        else -> 7
    }
}

/**
 * ۵ گونه قابل انتخاب بازی «کهربا».
 * ترتیب ordinal های ۰..۳ برای سازگاری باینری کامل با پروتکل شبکه محلی (JBKH) حفظ شده است.
 */
enum class KahrobaVariant(
    val wireCode: String,
    val titleFa: String,
    val titleEn: String,
    val subtitleFa: String,
    val targetPoints: Int,
    val usesCities: Boolean = false,
    val isMarketExhaustion: Boolean = false
) {
    CLASSIC_15(
        wireCode = "classic_15",
        titleFa = "کلاسیک ۱۵ امتیازی",
        titleEn = "Classic 15",
        subtitleFa = "قوانین دقیق نسخه فیزیکی کهربا تا ۱۵ امتیاز با اشراف‌زادگان",
        targetPoints = 15
    ),
    QUICK_12(
        wireCode = "quick_12",
        titleFa = "سریع ۱۲ امتیازی",
        titleEn = "Quick 12",
        subtitleFa = "بازی تند و کوتاه تا ۱۲ امتیاز مناسب دورهمی‌های سریع",
        targetPoints = 12
    ),
    GRAND_18(
        wireCode = "grand_18",
        titleFa = "حرفه‌ای ۱۸ امتیازی",
        titleEn = "Grand 18",
        subtitleFa = "استراتژی عمیق و موتورسازی طولانی‌تر تا ۱۸ امتیاز",
        targetPoints = 18
    ),
    CITIES_OF_KAHROBA(
        wireCode = "cities",
        titleFa = "شهرهای کهربا",
        titleEn = "Cities of Kahroba",
        subtitleFa = "فتح یکی از ۳ شهر باستانی با امتیاز و ترکیب کارت‌های توسعه",
        targetPoints = 0,
        usesCities = true
    ),
    MARKET_EXHAUSTION(
        wireCode = "market_exhaustion",
        titleFa = "تخلیه کامل میز",
        titleEn = "Market Exhaustion",
        subtitleFa = "بازی با تمام شدن کل کارت‌های وسط صفحه تمام می‌شود و بیشترین امتیاز برنده است",
        targetPoints = 0,
        isMarketExhaustion = true
    );

    companion object {
        val DISPLAY_ORDER: List<KahrobaVariant> = listOf(
            MARKET_EXHAUSTION,
            CLASSIC_15,
            QUICK_12,
            GRAND_18,
            CITIES_OF_KAHROBA
        )

        fun fromWireCode(code: String?): KahrobaVariant =
            entries.firstOrNull { it.wireCode == code } ?: MARKET_EXHAUSTION

        fun fromOrdinalSafe(ordinal: Int): KahrobaVariant =
            entries.getOrNull(ordinal) ?: MARKET_EXHAUSTION
    }
}

/**
 * تنظیمات قابل انتخاب برای شروع یک دست «کهربا».
 */
data class KahrobaRulesConfig(
    val variant: KahrobaVariant = KahrobaVariant.MARKET_EXHAUSTION
) {
    fun validate(playerCount: Int): ConfigValidationResult {
        if (playerCount !in KahrobaConstants.MIN_PLAYERS..KahrobaConstants.MAX_PLAYERS) {
            return ConfigValidationResult.Invalid(
                listOf("تعداد بازیکنان بازی «کهربا» باید بین ۲ تا ۴ نفر باشد.")
            )
        }
        return ConfigValidationResult.Valid
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        KahrobaConstants.KEY_VARIANT to variant.wireCode
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<KahrobaRulesConfig> = runCatching {
            KahrobaRulesConfig(
                variant = KahrobaVariant.fromWireCode(raw[KahrobaConstants.KEY_VARIANT])
            )
        }
    }
}

/**
 * فاز کلان بازی کهربا.
 */
enum class KahrobaPhase {
    PLAYING,
    MATCH_FINISHED
}

/**
 * زیرفاز نوبت بازیکن فعال.
 */
enum class KahrobaSubPhase {
    NORMAL_TURN,
    DISCARD_TOKENS,
    CHOOSE_NOBLE
}

/**
 * کارت رزروشده با حفظ وضعیت علنی/مخفی بودن (قانون دقیق رازداری).
 */
data class KahrobaReservedCard(
    val card: KahrobaCard,
    val isBlindReserved: Boolean
) {
    val tier: Int get() = card.tier
}

/**
 * خلاصه پرداخت دقیق یک کارت توسعه (برای پیش‌نمایش و اجرای قطعی).
 */
data class KahrobaPaymentBreakdown(
    val canAfford: Boolean,
    val directGemPaid: Map<KahrobaGem, Int>,
    val goldPaid: Int,
    val netCostAfterBonuses: Map<KahrobaGem, Int>
) {
    val totalTokensPaid: Int get() = directGemPaid.values.sum() + goldPaid
}

/**
 * آخرین رویداد انیمیشنی برای پخش افکت پرواز ژتون، چرخش کارت یا ورود اشراف‌زاده.
 */
enum class KahrobaEventKind {
    NONE,
    TOKENS_TAKEN,
    CARD_RESERVED,
    CARD_PURCHASED,
    TOKENS_DISCARDED,
    NOBLE_VISITED,
    CITY_CLAIMED,
    VARIANT_CHANGED
}

data class KahrobaLastEvent(
    val sequence: Long,
    val kind: KahrobaEventKind,
    val actorPlayerId: PlayerId?,
    val summaryFa: String,
    val gemsDelta: Map<KahrobaGem, Int> = emptyMap(),
    val cardId: Int? = null,
    val boardTier: Int? = null,
    val boardSlot: Int? = null,
    val nobleId: Int? = null,
    val cityId: Int? = null,
    val pointsGained: Int = 0
)

/**
 * وضعیت کامل هر بازیکن در «کهربا».
 */
data class KahrobaPlayerState(
    val playerId: PlayerId,
    val displayName: String,
    val seatIndex: Int,
    val tokens: Map<KahrobaGem, Int>,
    val purchasedCards: List<KahrobaCard>,
    val reservedCards: List<KahrobaReservedCard>,
    val visitedNobles: List<KahrobaNoble>,
    val claimedCity: KahrobaCity? = null
) {
    val totalTokens: Int
        get() = tokens.values.sum()

    val cardBonuses: Map<KahrobaGem, Int>
        get() {
            val map = LinkedHashMap<KahrobaGem, Int>()
            for (g in KahrobaGem.STANDARD_GEMS) map[g] = 0
            for (card in purchasedCards) {
                map[card.bonusGem] = (map[card.bonusGem] ?: 0) + 1
            }
            return map
        }

    val cardPrestigePoints: Int
        get() = purchasedCards.sumOf { it.prestigePoints }

    val noblePrestigePoints: Int
        get() = visitedNobles.sumOf { it.prestigePoints }

    val prestigePoints: Int
        get() = cardPrestigePoints + noblePrestigePoints

    val reservedPenaltyPoints: Int
        get() = reservedCards.sumOf { it.card.prestigePoints }

    val finalPrestigePoints: Int
        get() = prestigePoints - reservedPenaltyPoints

    val purchasedCount: Int
        get() = purchasedCards.size

    fun tokenCount(gem: KahrobaGem): Int = tokens[gem] ?: 0

    fun bonusCount(gem: KahrobaGem): Int = purchasedCards.count { it.bonusGem == gem }

    fun canAfford(card: KahrobaCard): Boolean =
        KahrobaRulesEngine.computePayment(this, card).canAfford

    fun canAffordReserved(card: KahrobaCard): Boolean =
        KahrobaRulesEngine.computeReservedPayment(this, card).canAfford

    fun meetsNoble(noble: KahrobaNoble): Boolean =
        visitedNobles.isEmpty() && noble.requiredBonuses.all { (gem, req) -> bonusCount(gem) >= req }

    fun meetsCity(city: KahrobaCity): Boolean =
        prestigePoints >= city.requiredPrestige &&
            city.requiredBonuses.all { (gem, req) -> bonusCount(gem) >= req } &&
            (city.requiredAnySameColorCount <= 0 ||
                KahrobaGem.STANDARD_GEMS.any { g -> bonusCount(g) >= city.requiredAnySameColorCount })

    fun redactedForViewer(viewerPlayerId: PlayerId?, revealAll: Boolean): KahrobaPlayerState {
        if (revealAll || (viewerPlayerId != null && viewerPlayerId == playerId)) {
            return this
        }
        return copy(
            reservedCards = reservedCards.map { entry ->
                if (entry.isBlindReserved) {
                    entry.copy(card = KahrobaCard.redactedPlaceholder(entry.tier))
                } else {
                    entry
                }
            }
        )
    }
}

/**
 * وضعیت کامل و قطعی یک مسابقه «کهربا».
 *
 * قانون دقیق رازداری (`redactedForViewer`):
 * - کارت‌های رزروشده از روی میز (`isBlindReserved == false`) عمومی هستند.
 * - کارت‌های رزروشده کور از بالای دسته (`isBlindReserved == true`) تا پیش از خرید یا پایان بازی
 *   برای رقبا سانسور می‌شوند تا فقط پشت کارت سطح (`tier`) دیده شود.
 * - ترتیب کارت‌های باقی‌مانده در دسته‌های ۱ تا ۳ نیز برای بینندگان پنهان می‌شود و تنها تعدادشان ارسال می‌گردد.
 */
data class KahrobaMatchState(
    val matchId: String,
    val config: KahrobaRulesConfig,
    val participants: List<GameParticipantSnapshot>,
    val players: List<KahrobaPlayerState>,
    val phase: KahrobaPhase,
    val subPhase: KahrobaSubPhase,
    val activeSeatIndex: Int,
    val turnNumber: Int,
    val sequenceNumber: Long,
    val lastEventLogicalMs: Long,
    val bankTokens: Map<KahrobaGem, Int>,
    val boardByTier: Map<Int, List<KahrobaCard?>>,
    val decksByTier: Map<Int, List<KahrobaCard>>,
    val deckCountsByTier: Map<Int, Int>,
    val availableNobles: List<KahrobaNoble>,
    val availableCities: List<KahrobaCity>,
    val eligibleNobleIds: List<Int>,
    val isFinalRound: Boolean,
    val finalRoundTriggeredByPlayerId: PlayerId?,
    val winnerPlayerId: PlayerId?,
    val standings: List<PlayerMatchStanding>,
    val lastEvent: KahrobaLastEvent,
    val lastActionEventFa: String,
    val consecutiveNoProgressTurns: Int = 0
) {
    val variant: KahrobaVariant get() = config.variant

    val remainingCenterCardsCount: Int
        get() = (1..3).sumOf { tier ->
            deckCount(tier) + boardByTier[tier].orEmpty().count { it != null }
        }

    val isCenterMarketExhausted: Boolean
        get() = remainingCenterCardsCount == 0

    val activePlayer: KahrobaPlayerState?
        get() = players.getOrNull(activeSeatIndex)

    val activePlayerId: PlayerId?
        get() = activePlayer?.playerId

    fun playerState(playerId: PlayerId): KahrobaPlayerState? =
        players.firstOrNull { it.playerId == playerId }

    fun isParticipant(playerId: PlayerId): Boolean =
        participants.any { it.playerId == playerId }

    fun bankCount(gem: KahrobaGem): Int = bankTokens[gem] ?: 0

    fun deckCount(tier: Int): Int = deckCountsByTier[tier] ?: decksByTier[tier]?.size ?: 0

    fun boardCard(tier: Int, slot: Int): KahrobaCard? =
        boardByTier[tier]?.getOrNull(slot)

    fun availableNonGoldGems(): List<KahrobaGem> =
        KahrobaGem.STANDARD_GEMS.filter { bankCount(it) > 0 }

    fun excessTokensToDiscard(player: KahrobaPlayerState): Int =
        (player.totalTokens - KahrobaConstants.MAX_TOKEN_LIMIT).coerceAtLeast(0)

    /**
     * نسخه امن برای نمایش در رابط کاربری یا ارسال به کلاینت‌های شبکه محلی.
     * فقط کارت‌های رزروشده کور رقبا و ترتیب دسته‌های باقی‌مانده مخفی می‌شوند؛
     * رزروهای علنی از روی میز کاملاً شفاف باقی می‌مانند.
     */
    fun redactedForViewer(viewerPlayerId: PlayerId?): KahrobaMatchState {
        val revealAll = phase == KahrobaPhase.MATCH_FINISHED
        return copy(
            players = players.map { it.redactedForViewer(viewerPlayerId, revealAll = revealAll) },
            decksByTier = if (revealAll) decksByTier else mapOf(
                1 to emptyList(),
                2 to emptyList(),
                3 to emptyList()
            ),
            deckCountsByTier = deckCountsByTier
        )
    }
}
