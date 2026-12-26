package com.example.game.daberna

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.PlayerMatchStanding
import com.example.game.core.GameParticipantSnapshot
import com.example.governance.PlayerId

/**
 * ثابت‌های رسمی بازی #۲۳: «دبرنا» (Daberna — Authentic Iranian 90-Ball Lotto).
 */
object DabernaConstants {
    const val GAME_ID: String = "daberna"
    const val MIN_PLAYERS: Int = 1
    const val MAX_PLAYERS: Int = 6
    const val DEFAULT_TOTAL_PLAYERS: Int = 4

    const val KEY_VARIANT: String = "variant"
    const val KEY_CARDS_PER_PLAYER: String = "cards_per_player"
    const val KEY_DAUB_MODE: String = "daub_mode"
    const val KEY_PARTY_CALLER: String = "party_caller"
    const val KEY_AUTO_DRAW: String = "auto_draw"

    const val PRIZE_POINTS_SINGLE_LINE: Int = 1
    const val PRIZE_POINTS_DOUBLE_LINE: Int = 2
    const val PRIZE_POINTS_DABERNA: Int = 5
}

/**
 * ۳ گونه قابل انتخاب بازی «دبرنا».
 */
enum class DabernaVariant(
    val wireCode: String,
    val titleFa: String,
    val titleEn: String,
    val subtitleFa: String,
    val maxNumber: Int,
    val rows: Int,
    val cols: Int,
    val numbersPerRow: Int,
    val defaultCardsPerPlayer: Int
) {
    CLASSIC_90(
        wireCode = "classic_90",
        titleFa = "کلاسیک ۹۰ مهره‌ای",
        titleEn = "Classic 90",
        subtitleFa = "هر بازیکن ۱ کارت اصیل ۳×۹ با ۱۵ عدد و جوایز تک‌خط، دوخط و دبرنا",
        maxNumber = 90,
        rows = 3,
        cols = 9,
        numbersPerRow = 5,
        defaultCardsPerPlayer = 1
    ),
    MULTI_CARD_90(
        wireCode = "multi_card_90",
        titleFa = "چندکارته حرفه‌ای",
        titleEn = "Multi-Card Pro",
        subtitleFa = "هر بازیکن ۲ یا ۳ کارت اصیل ۳×۹ هم‌زمان با سوییچ سریع!",
        maxNumber = 90,
        rows = 3,
        cols = 9,
        numbersPerRow = 5,
        defaultCardsPerPlayer = 2
    ),
    FAST_60(
        wireCode = "fast_60",
        titleFa = "دبرنای سریع ۶۰ مهره‌ای",
        titleEn = "Fast 60",
        subtitleFa = "۶۰ مهره چوبی و کارت فشرده ۳×۶ با ۱۲ عدد برای دست‌های پرهیجان و کوتاه",
        maxNumber = 60,
        rows = 3,
        cols = 6,
        numbersPerRow = 4,
        defaultCardsPerPlayer = 1
    );

    val numbersPerCard: Int get() = rows * numbersPerRow

    companion object {
        fun fromWireCode(code: String?): DabernaVariant =
            entries.firstOrNull { it.wireCode == code } ?: CLASSIC_90
    }
}

/**
 * نحوه مهره‌گذاری روی کارت دبرنا.
 */
enum class DabernaDaubMode(
    val wireCode: String,
    val titleFa: String,
    val subtitleFa: String
) {
    MANUAL(
        wireCode = "manual",
        titleFa = "مهره‌گذاری دستی",
        subtitleFa = "خودتان روی اعداد اعلام‌شده ضربه بزنید و مهره بگذارید!"
    ),
    AUTO(
        wireCode = "auto",
        titleFa = "مهره‌گذاری خودکار",
        subtitleFa = "اعداد خارج‌شده به‌صورت خودکار علامت می‌خورند (عالی برای چندکارته)"
    );

    companion object {
        fun fromWireCode(code: String?): DabernaDaubMode =
            entries.firstOrNull { it.wireCode == code } ?: MANUAL
    }
}

/**
 * جوایز مرحله‌ای اصیل دبرنای ایرانی.
 */
enum class DabernaPrizeType(
    val wireCode: String,
    val titleFa: String,
    val buttonLabelFa: String,
    val points: Int,
    val requiredCompletedRows: Int
) {
    SINGLE_LINE(
        wireCode = "single_line",
        titleFa = "تک‌خط",
        buttonLabelFa = "تک‌خط!",
        points = DabernaConstants.PRIZE_POINTS_SINGLE_LINE,
        requiredCompletedRows = 1
    ),
    DOUBLE_LINE(
        wireCode = "double_line",
        titleFa = "دوخط",
        buttonLabelFa = "دوخط!",
        points = DabernaConstants.PRIZE_POINTS_DOUBLE_LINE,
        requiredCompletedRows = 2
    ),
    DABERNA(
        wireCode = "daberna",
        titleFa = "دبرنا",
        buttonLabelFa = "دبرنا!",
        points = DabernaConstants.PRIZE_POINTS_DABERNA,
        requiredCompletedRows = 3
    );

    companion object {
        fun fromWireCode(code: String?): DabernaPrizeType =
            entries.firstOrNull { it.wireCode == code } ?: SINGLE_LINE
    }
}

/**
 * فازهای چرخه حیات بازی دبرنا.
 */
enum class DabernaPhase {
    WAITING_DRAW,
    PLAYING,
    MATCH_FINISHED
}

/**
 * تنظیمات قابل‌سفارشی‌سازی هر مسابقه دبرنا.
 */
data class DabernaRulesConfig(
    val variant: DabernaVariant = DabernaVariant.CLASSIC_90,
    val cardsPerPlayer: Int = variant.defaultCardsPerPlayer,
    val daubMode: DabernaDaubMode = DabernaDaubMode.MANUAL,
    val partyCallerMode: Boolean = false,
    val autoDrawEnabled: Boolean = true
) {
    val effectiveCardsPerPlayer: Int
        get() = when {
            partyCallerMode -> 0
            variant == DabernaVariant.MULTI_CARD_90 -> cardsPerPlayer.coerceIn(2, 3)
            else -> 1
        }

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (!partyCallerMode && playerCount !in DabernaConstants.MIN_PLAYERS..DabernaConstants.MAX_PLAYERS) {
            errors += "تعداد بازیکنان دبرنا باید بین ۱ تا ۶ نفر باشد."
        }
        if (variant == DabernaVariant.MULTI_CARD_90 && cardsPerPlayer !in 2..3) {
            errors += "در حالت چندکارته، هر بازیکن باید ۲ یا ۳ کارت داشته باشد."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        DabernaConstants.KEY_VARIANT to variant.wireCode,
        DabernaConstants.KEY_CARDS_PER_PLAYER to effectiveCardsPerPlayer.coerceAtLeast(1).toString(),
        DabernaConstants.KEY_DAUB_MODE to daubMode.wireCode,
        DabernaConstants.KEY_PARTY_CALLER to partyCallerMode.toString(),
        DabernaConstants.KEY_AUTO_DRAW to autoDrawEnabled.toString()
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<DabernaRulesConfig> = runCatching {
            val variant = DabernaVariant.fromWireCode(raw[DabernaConstants.KEY_VARIANT])
            val partyCaller = raw[DabernaConstants.KEY_PARTY_CALLER]?.toBooleanStrictOrNull() ?: false
            val cardsRaw = raw[DabernaConstants.KEY_CARDS_PER_PLAYER]?.toIntOrNull()
                ?: variant.defaultCardsPerPlayer
            val cardsPerPlayer = if (variant == DabernaVariant.MULTI_CARD_90) {
                cardsRaw.coerceIn(2, 3)
            } else {
                1
            }
            val daubMode = DabernaDaubMode.fromWireCode(raw[DabernaConstants.KEY_DAUB_MODE])
            val autoDraw = raw[DabernaConstants.KEY_AUTO_DRAW]?.toBooleanStrictOrNull() ?: true
            DabernaRulesConfig(
                variant = variant,
                cardsPerPlayer = cardsPerPlayer,
                daubMode = daubMode,
                partyCallerMode = partyCaller,
                autoDrawEnabled = autoDraw
            )
        }
    }
}

/**
 * یک کارت دبرنا اصیل ایرانی (۳×۹ برای ۹۰ مهره‌ای یا ۳×۶ برای ۶۰ مهره‌ای).
 * خانه‌های `null` نشان‌دهنده خانه‌های تزیینی خالی هستند.
 */
data class DabernaCard(
    val cardIndex: Int,
    val rows: Int,
    val cols: Int,
    val cells: List<List<Int?>>
) {
    val allNumbers: Set<Int> by lazy {
        cells.flatten().filterNotNull().toSet()
    }

    val canonicalSignature: String by lazy {
        allNumbers.sorted().joinToString(",")
    }

    fun valueAt(row: Int, col: Int): Int? = cells.getOrNull(row)?.getOrNull(col)

    fun rowNumbers(row: Int): List<Int> = cells.getOrNull(row).orEmpty().filterNotNull()

    fun containsNumber(number: Int): Boolean = number in allNumbers

    fun positionOf(number: Int): Pair<Int, Int>? {
        for (r in cells.indices) {
            for (c in cells[r].indices) {
                if (cells[r][c] == number) return r to c
            }
        }
        return null
    }

    fun isRowComplete(row: Int, markedNumbers: Set<Int>): Boolean {
        val nums = rowNumbers(row)
        return nums.isNotEmpty() && nums.all { it in markedNumbers }
    }

    fun completedRowCount(markedNumbers: Set<Int>): Int =
        (0 until rows).count { isRowComplete(it, markedNumbers) }

    fun isFullCardComplete(markedNumbers: Set<Int>): Boolean =
        allNumbers.isNotEmpty() && allNumbers.all { it in markedNumbers }

    fun remainingForDaberna(markedNumbers: Set<Int>): Int =
        allNumbers.count { it !in markedNumbers }

    fun remainingForRow(row: Int, markedNumbers: Set<Int>): Int =
        rowNumbers(row).count { it !in markedNumbers }

    fun closestRowRemaining(markedNumbers: Set<Int>): Int =
        (0 until rows).minOfOrNull { remainingForRow(it, markedNumbers) } ?: 0

    fun isPrizeEarned(prizeType: DabernaPrizeType, markedNumbers: Set<Int>): Boolean = when (prizeType) {
        DabernaPrizeType.SINGLE_LINE -> completedRowCount(markedNumbers) >= 1
        DabernaPrizeType.DOUBLE_LINE -> completedRowCount(markedNumbers) >= 2
        DabernaPrizeType.DABERNA -> isFullCardComplete(markedNumbers)
    }
}

/**
 * وضعیت یک بازیکن در مسابقه دبرنا.
 */
data class DabernaPlayerState(
    val playerId: PlayerId,
    val displayName: String,
    val seatIndex: Int,
    val cards: List<DabernaCard>,
    val markedNumbersByCard: List<Set<Int>>,
    val score: Int = 0,
    val prizesWon: List<DabernaPrizeType> = emptyList(),
    val falseClaimCount: Int = 0,
    val hasWonDaberna: Boolean = false
) {
    fun markedSetFor(cardIndex: Int): Set<Int> =
        markedNumbersByCard.getOrNull(cardIndex).orEmpty()

    fun closestRemainingToDaberna(): Int =
        cards.indices.minOfOrNull { idx -> cards[idx].remainingForDaberna(markedSetFor(idx)) } ?: 0

    fun closestRemainingToLine(): Int =
        cards.indices.minOfOrNull { idx -> cards[idx].closestRowRemaining(markedSetFor(idx)) } ?: 0

    fun canClaimPrize(prizeType: DabernaPrizeType, drawnSet: Set<Int>): Boolean {
        return cards.indices.any { idx ->
            val card = cards[idx]
            val validMarked = markedSetFor(idx).intersect(drawnSet)
            card.isPrizeEarned(prizeType, validMarked)
        }
    }

    fun winningCardIndexFor(prizeType: DabernaPrizeType, drawnSet: Set<Int>): Int? {
        return cards.indices.firstOrNull { idx ->
            val card = cards[idx]
            val validMarked = markedSetFor(idx).intersect(drawnSet)
            card.isPrizeEarned(prizeType, validMarked)
        }
    }

    fun unmarkedDrawnCount(drawnSet: Set<Int>): Int {
        return cards.indices.sumOf { idx ->
            val marked = markedSetFor(idx)
            cards[idx].allNumbers.count { it in drawnSet && it !in marked }
        }
    }
}

/**
 * رکورد ثبت جایزه (تک‌خط / دوخط / دبرنا).
 */
data class DabernaPrizeAward(
    val prizeType: DabernaPrizeType,
    val winnerPlayerId: PlayerId,
    val winnerName: String,
    val cardIndex: Int,
    val awardedAtDrawIndex: Int,
    val points: Int
)

/**
 * بازخورد لحظه‌ای پس از ادعای جایزه یا اشتباه در ادعا.
 */
data class DabernaClaimFeedback(
    val playerId: PlayerId,
    val playerName: String,
    val prizeType: DabernaPrizeType,
    val accepted: Boolean,
    val messageFa: String,
    val sequenceNumber: Long
)

/**
 * وضعیت کامل و تغییرناپذیر مسابقه دبرنا.
 */
data class DabernaMatchState(
    val matchId: String,
    val config: DabernaRulesConfig,
    val phase: DabernaPhase,
    val participants: List<GameParticipantSnapshot>,
    val players: List<DabernaPlayerState>,
    val drawPool: List<Int>,
    val drawnNumbers: List<Int>,
    val currentTile: Int?,
    val autoDrawEnabled: Boolean,
    val prizes: Map<DabernaPrizeType, DabernaPrizeAward> = emptyMap(),
    val lastClaimFeedback: DabernaClaimFeedback? = null,
    val lastActionEventFa: String = "",
    val winnerPlayerId: PlayerId? = null,
    val standings: List<PlayerMatchStanding> = emptyList(),
    val sequenceNumber: Long = 0L,
    val lastEventLogicalMs: Long = 0L
) {
    val variant: DabernaVariant get() = config.variant
    val drawnSet: Set<Int> get() = drawnNumbers.toSet()
    val totalTiles: Int get() = variant.maxNumber
    val remainingTilesCount: Int get() = drawPool.size
    val recentSixTiles: List<Int> get() = drawnNumbers.takeLast(6).reversed()

    fun isParticipant(playerId: PlayerId): Boolean =
        participants.any { it.playerId == playerId }

    fun playerState(playerId: PlayerId): DabernaPlayerState? =
        players.firstOrNull { it.playerId == playerId }

    fun isPrizeAwarded(prizeType: DabernaPrizeType): Boolean =
        prizes.containsKey(prizeType)

    fun availablePrizesFor(playerId: PlayerId): List<DabernaPrizeType> {
        val player = playerState(playerId) ?: return emptyList()
        val drawn = drawnSet
        return DabernaPrizeType.entries.filter { prize ->
            !isPrizeAwarded(prize) && player.canClaimPrize(prize, drawn)
        }
    }
}

/**
 * تبدیل اعداد ۱ تا ۹۰ به حروف فارسی برای خوانش نوستالژیک مهره‌های چوبی دبرنا.
 */
object PersianNumberWords {
    private val ones = arrayOf(
        "", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه"
    )
    private val teens = arrayOf(
        "ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده"
    )
    private val tens = arrayOf(
        "", "ده", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود"
    )

    fun toWords(number: Int): String = when {
        number <= 0 -> "صفر"
        number < 10 -> ones[number]
        number < 20 -> teens[number - 10]
        number in 20..99 -> {
            val t = number / 10
            val o = number % 10
            if (o == 0) tens[t] else "${tens[t]} و ${ones[o]}"
        }
        else -> number.toString()
    }
}
