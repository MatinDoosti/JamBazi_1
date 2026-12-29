package com.example.game.esmfamil

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

/**
 * ثابت‌های رسمی و غیرقابل تغییر قوانین بازی «اسم فامیل».
 */
object EsmFamilConstants {
    const val GAME_ID: String = "esm_famil"

    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 12

    const val MIN_ROUNDS: Int = 1
    const val MAX_ROUNDS: Int = 20

    const val MIN_CATEGORIES: Int = 1
    const val MAX_CATEGORIES: Int = 15

    const val MIN_TIME_LIMIT_SEC: Int = 30
    const val MAX_TIME_LIMIT_SEC: Int = 600

    const val MIN_LOCK_FLUSH_GRACE_MS: Long = 1_000L
    const val MAX_LOCK_FLUSH_GRACE_MS: Long = 30_000L
    const val DEFAULT_LOCK_FLUSH_GRACE_MS: Long = 5_000L

    const val SCORE_INVALID: Int = 0
    const val SCORE_DUPLICATE: Int = 5
    const val SCORE_UNIQUE: Int = 10
    const val SCORE_SOLO_UNIQUE: Int = 20

    val ALLOWED_SCORES: Set<Int> = setOf(
        SCORE_INVALID,
        SCORE_DUPLICATE,
        SCORE_UNIQUE,
        SCORE_SOLO_UNIQUE
    )

    val DEFAULT_CATEGORIES: List<String> = listOf(
        "اسم",
        "فامیل",
        "شهر",
        "کشور",
        "میوه",
        "غذا",
        "رنگ",
        "حیوان",
        "اشیاء",
        "شغل",
        "ماشین"
    )

    // کلیدهای نگاشت تنظیمات لابی (Map<String, String>)
    const val KEY_CATEGORIES: String = "categories"
    const val KEY_TOTAL_ROUNDS: String = "total_rounds"
    const val KEY_STOP_THRESHOLD: String = "stop_threshold"
    const val KEY_ROUND_TIME_LIMIT_SEC: String = "round_time_limit_sec"
    const val KEY_NON_REPEATING_LETTERS: String = "non_repeating_letters"
    const val KEY_LOCK_FLUSH_GRACE_MS: String = "lock_flush_grace_ms"

    const val CATEGORY_DELIMITER: String = "|"
}

/**
 * پیکربندی اعتبارسنجی‌شده و قابل‌سفارشی‌سازی بازی «اسم فامیل».
 */
data class EsmFamilConfig(
    val categories: List<String> = EsmFamilConstants.DEFAULT_CATEGORIES,
    val totalRounds: Int = 5,
    val stopThreshold: Int = 1,
    val roundTimeLimitMs: Long? = null,
    val nonRepeatingLetters: Boolean = true,
    val lockFlushGraceMs: Long = EsmFamilConstants.DEFAULT_LOCK_FLUSH_GRACE_MS
) {
    fun withAddedCategory(name: String): EsmFamilConfig {
        val trimmed = name.trim()
        return copy(categories = categories + trimmed)
    }

    fun withEditedCategory(index: Int, newName: String): EsmFamilConfig {
        require(index in categories.indices) { "Category index out of bounds: $index" }
        val mutable = categories.toMutableList()
        mutable[index] = newName.trim()
        return copy(categories = mutable)
    }

    fun withReorderedCategory(fromIndex: Int, toIndex: Int): EsmFamilConfig {
        require(fromIndex in categories.indices && toIndex in categories.indices) {
            "Reorder indices out of bounds: from=$fromIndex to=$toIndex"
        }
        val mutable = categories.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return copy(categories = mutable)
    }

    fun withRemovedCategory(index: Int): EsmFamilConfig {
        require(index in categories.indices) { "Category index out of bounds: $index" }
        val mutable = categories.toMutableList()
        mutable.removeAt(index)
        return copy(categories = mutable)
    }

    fun toRawConfigMap(): Map<String, String> = linkedMapOf(
        EsmFamilConstants.KEY_CATEGORIES to categories.joinToString(EsmFamilConstants.CATEGORY_DELIMITER),
        EsmFamilConstants.KEY_TOTAL_ROUNDS to totalRounds.toString(),
        EsmFamilConstants.KEY_STOP_THRESHOLD to stopThreshold.toString(),
        EsmFamilConstants.KEY_ROUND_TIME_LIMIT_SEC to ((roundTimeLimitMs ?: 0L) / 1_000L).toString(),
        EsmFamilConstants.KEY_NON_REPEATING_LETTERS to nonRepeatingLetters.toString(),
        EsmFamilConstants.KEY_LOCK_FLUSH_GRACE_MS to lockFlushGraceMs.toString()
    )

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()

        if (playerCount !in EsmFamilConstants.MIN_PLAYERS..EsmFamilConstants.MAX_PLAYERS) {
            errors += "تعداد بازیکنان باید بین ${PersianDigits.format(EsmFamilConstants.MIN_PLAYERS)} تا ${PersianDigits.format(EsmFamilConstants.MAX_PLAYERS)} نفر باشد."
        }

        if (categories.size !in EsmFamilConstants.MIN_CATEGORIES..EsmFamilConstants.MAX_CATEGORIES) {
            errors += "تعداد ستون‌ها باید بین ${PersianDigits.format(EsmFamilConstants.MIN_CATEGORIES)} تا ${PersianDigits.format(EsmFamilConstants.MAX_CATEGORIES)} مورد باشد."
        }

        val seenNormalized = HashSet<String>()
        for (cat in categories) {
            val trimmed = cat.trim()
            if (trimmed.isEmpty()) {
                errors += "نام هیچ ستونی نمی‌تواند خالی باشد."
            } else if (EsmFamilConstants.CATEGORY_DELIMITER in trimmed) {
                errors += "نام ستون «$trimmed» نباید شامل کاراکتر «${EsmFamilConstants.CATEGORY_DELIMITER}» باشد."
            } else {
                val normalized = PersianWordNormalizer.normalize(trimmed)
                if (normalized.isEmpty() || !seenNormalized.add(normalized)) {
                    errors += "نام ستون «$trimmed» تکراری یا نامعتبر است."
                }
            }
        }

        val maxAllowedRounds = if (nonRepeatingLetters) {
            minOf(EsmFamilConstants.MAX_ROUNDS, PersianWordNormalizer.STANDARD_PERSIAN_ALPHABET.size)
        } else {
            EsmFamilConstants.MAX_ROUNDS
        }
        if (totalRounds !in EsmFamilConstants.MIN_ROUNDS..maxAllowedRounds) {
            errors += "تعداد دورها باید بین ${PersianDigits.format(EsmFamilConstants.MIN_ROUNDS)} تا ${PersianDigits.format(maxAllowedRounds)} باشد."
        }

        val maxStop = playerCount.coerceIn(EsmFamilConstants.MIN_PLAYERS, EsmFamilConstants.MAX_PLAYERS)
        if (stopThreshold !in 1..maxStop) {
            errors += "حد نصاب «استاپ» باید بین ۱ تا تعداد بازیکنان (${PersianDigits.format(maxStop)}) باشد."
        }

        if (roundTimeLimitMs != null) {
            val sec = roundTimeLimitMs / 1_000L
            if (roundTimeLimitMs % 1_000L != 0L || sec !in EsmFamilConstants.MIN_TIME_LIMIT_SEC..EsmFamilConstants.MAX_TIME_LIMIT_SEC) {
                errors += "محدودیت زمان دور باید بین ${PersianDigits.format(EsmFamilConstants.MIN_TIME_LIMIT_SEC)} تا ${PersianDigits.format(EsmFamilConstants.MAX_TIME_LIMIT_SEC)} ثانیه باشد."
            }
        }

        if (lockFlushGraceMs !in EsmFamilConstants.MIN_LOCK_FLUSH_GRACE_MS..EsmFamilConstants.MAX_LOCK_FLUSH_GRACE_MS) {
            errors += "مهلت ثبت پاسخ هنگام قفل باید بین ۱ تا ۳۰ ثانیه باشد."
        }

        return if (errors.isEmpty()) {
            ConfigValidationResult.Valid
        } else {
            ConfigValidationResult.Invalid(errors)
        }
    }

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<EsmFamilConfig> = runCatching {
            val rawCategories = raw[EsmFamilConstants.KEY_CATEGORIES]
            val categories = if (rawCategories == null) {
                EsmFamilConstants.DEFAULT_CATEGORIES
            } else {
                if (rawCategories.isBlank()) {
                    emptyList()
                } else {
                    rawCategories.split(EsmFamilConstants.CATEGORY_DELIMITER).map { it.trim() }
                }
            }

            val totalRounds = (raw[EsmFamilConstants.KEY_TOTAL_ROUNDS] ?: "5").trim().toInt()
            val stopThreshold = (raw[EsmFamilConstants.KEY_STOP_THRESHOLD] ?: "1").trim().toInt()
            val timeLimitSec = (raw[EsmFamilConstants.KEY_ROUND_TIME_LIMIT_SEC] ?: "0").trim().toLong()
            val roundTimeLimitMs = if (timeLimitSec == 0L) null else timeLimitSec * 1_000L
            val nonRepeatingRaw = (raw[EsmFamilConstants.KEY_NON_REPEATING_LETTERS] ?: "true").trim().lowercase()
            val nonRepeating = when (nonRepeatingRaw) {
                "true" -> true
                "false" -> false
                else -> throw IllegalArgumentException("Invalid boolean for non_repeating_letters: $nonRepeatingRaw")
            }
            val lockGraceMs = (raw[EsmFamilConstants.KEY_LOCK_FLUSH_GRACE_MS]
                ?: EsmFamilConstants.DEFAULT_LOCK_FLUSH_GRACE_MS.toString()).trim().toLong()

            EsmFamilConfig(
                categories = categories,
                totalRounds = totalRounds,
                stopThreshold = stopThreshold,
                roundTimeLimitMs = roundTimeLimitMs,
                nonRepeatingLetters = nonRepeating,
                lockFlushGraceMs = lockGraceMs
            )
        }
    }
}

/**
 * فازهای صریح و قطعی هر دور و مسابقه در «اسم فامیل».
 */
enum class EsmFamilRoundPhase {
    CONFIGURING,
    READY_TO_START,
    WRITING,
    LOCKED_COLLECTING,
    REVIEW_AND_SCORING,
    ROUND_RESULTS,
    MATCH_FINISHED
}

/**
 * وضعیت کامل دور جاری «اسم فامیل».
 */
data class EsmFamilRoundState(
    val roundIndex: Int,
    val letter: String,
    val startedAtLogicalMs: Long,
    val lastEventLogicalMs: Long,
    val lockedAtLogicalMs: Long? = null,
    val lockFlushDeadlineLogicalMs: Long? = null,
    val effectiveStopThreshold: Int,
    val stopVotes: Set<PlayerId> = emptySet(),
    val flushedPlayers: Set<PlayerId> = emptySet(),
    val answersByPlayer: Map<PlayerId, Map<String, String>> = emptyMap(),
    val suggestedScores: Map<PlayerId, Map<String, Int>> = emptyMap(),
    val assignedScores: Map<PlayerId, Map<String, Int>> = emptyMap(),
    val scoreApprovals: Set<PlayerId> = emptySet(),
    val roundTotals: Map<PlayerId, Int> = emptyMap()
)

/**
 * خلاصه بایگانی‌شده یک دور تکمیل‌شده جهت نمایش تاریخچه و بازیابی کامل پس از کرش.
 */
data class EsmFamilCompletedRound(
    val roundIndex: Int,
    val letter: String,
    val answersByPlayer: Map<PlayerId, Map<String, String>>,
    val finalScores: Map<PlayerId, Map<String, Int>>,
    val roundTotals: Map<PlayerId, Int>
)

/**
 * وضعیت کامل و قطعی یک مسابقه «اسم فامیل».
 */
data class EsmFamilMatchState(
    val config: EsmFamilConfig,
    val phase: EsmFamilRoundPhase,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val usedLetters: List<String> = emptyList(),
    val currentRound: EsmFamilRoundState? = null,
    val completedRounds: List<EsmFamilCompletedRound> = emptyList(),
    val cumulativeScores: Map<PlayerId, Int> = emptyMap(),
    val standings: List<PlayerMatchStanding> = emptyList(),
    val terminatedEarly: Boolean = false
) {
    val activePlayerIds: Set<PlayerId>
        get() = participants.values.filter { it.isActive }.map { it.playerId }.toSet()

    /**
     * نسخه امن برای نمایش به بیننده مشخص:
     * در فاز نوشتن (وقتی حد نصاب استاپ بیش از ۱ نفر است) و در فاز جمع‌آوری نهایی،
     * پاسخ‌های ثبت‌شده زودهنگام سایر بازیکنان پنهان می‌شود تا پیش از آغاز داوری لو نروند.
     */
    fun redactedForViewer(viewerPlayerId: PlayerId?): EsmFamilMatchState {
        val round = currentRound ?: return this
        val shouldHideOthers = (phase == EsmFamilRoundPhase.WRITING && round.effectiveStopThreshold > 1) ||
            phase == EsmFamilRoundPhase.LOCKED_COLLECTING
        if (!shouldHideOthers) return this
        val redactedAnswers = if (viewerPlayerId != null) {
            round.answersByPlayer.filterKeys { it == viewerPlayerId }
        } else {
            emptyMap()
        }
        if (redactedAnswers.size == round.answersByPlayer.size) return this
        return copy(currentRound = round.copy(answersByPlayer = redactedAnswers))
    }
}

/**
 * رتبه‌بندی مسابقه‌ای قطعی (Competition Ranking: `1, 1, 3`).
 * ترتیب شکست تساوی صرفاً برای چیدمان پایدار فهرست بر اساس `playerId.value` است اما امتیاز مساوی رتبه یکسان می‌گیرد.
 */
fun computeCompetitionStandings(cumulativeScores: Map<PlayerId, Int>): List<PlayerMatchStanding> {
    val sorted = cumulativeScores.entries
        .sortedWith(compareByDescending<Map.Entry<PlayerId, Int>> { it.value }.thenBy { it.key.value })

    val result = ArrayList<PlayerMatchStanding>(sorted.size)
    var lastScore: Int? = null
    var lastRank = 0
    for ((index, entry) in sorted.withIndex()) {
        val rank = if (lastScore != null && entry.value == lastScore) {
            lastRank
        } else {
            index + 1
        }
        lastScore = entry.value
        lastRank = rank
        result += PlayerMatchStanding(
            playerId = entry.key,
            totalScore = entry.value,
            rank = rank
        )
    }
    return result
}
