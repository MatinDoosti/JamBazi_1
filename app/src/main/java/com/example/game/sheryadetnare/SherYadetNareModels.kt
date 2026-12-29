package com.example.game.sheryadetnare

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object SherYadetNareConstants {
    const val GAME_ID: String = "sher_yadet_nare"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 10

    const val DEFAULT_ROUNDS_PER_PLAYER: Int = 3
    const val MIN_ROUNDS_PER_PLAYER: Int = 2
    const val MAX_ROUNDS_PER_PLAYER: Int = 5

    const val DEFAULT_CHOICE_TURN_DURATION_SEC: Int = 30
    const val DEFAULT_RECITE_TURN_DURATION_SEC: Int = 45
    const val MIN_TURN_DURATION_SEC: Int = 15
    const val MAX_TURN_DURATION_SEC: Int = 90

    const val DEFAULT_HINTS_PER_PLAYER: Int = 2
    const val MIN_HINTS_PER_PLAYER: Int = 0
    const val MAX_HINTS_PER_PLAYER: Int = 3

    const val HINT_SCORE_PERCENT: Int = 70
    const val STREAK_BONUS_POINTS: Int = 5
    const val STREAK_BONUS_THRESHOLD: Int = 2
    const val BLANK_MARKER_FA: String = "«......»"

    const val KEY_MODE: String = "syn_mode"
    const val KEY_ROUNDS_PER_PLAYER: String = "syn_rounds_per_player"
    const val KEY_TURN_DURATION_SEC: String = "syn_turn_duration_sec"
    const val KEY_HINTS_PER_PLAYER: String = "syn_hints_per_player"
    const val KEY_ENABLED_COLLECTIONS: String = "syn_enabled_collections"
}

/**
 * دو حالت اصلی بازی «شعر یادت نره»:
 * - [MISSING_WORD_CHOICE]: تکمیل واژه یا عبارت جاافتاده با ۴ گزینه رقابتی.
 * - [PARTY_RECITE]: خواندن شفاهی ادامه بیت در جمع با داوری گروه.
 */
enum class SherYadetNareMode(
    val wireCode: String,
    val labelFa: String,
    val defaultTurnDurationSec: Int
) {
    MISSING_WORD_CHOICE(
        wireCode = "missing_word_choice",
        labelFa = "۴گزینه‌ای رقابتی",
        defaultTurnDurationSec = SherYadetNareConstants.DEFAULT_CHOICE_TURN_DURATION_SEC
    ),
    PARTY_RECITE(
        wireCode = "party_recite",
        labelFa = "دورهمی و خواندن شفاهی",
        defaultTurnDurationSec = SherYadetNareConstants.DEFAULT_RECITE_TURN_DURATION_SEC
    );

    companion object {
        fun fromWireCode(code: String?): SherYadetNareMode? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * پنج مجموعه کلاسیک و عمومی (بدون حق نشر) ادب فارسی.
 */
enum class PoetryCollection(
    val wireCode: String,
    val labelFa: String
) {
    HAFEZ("hafez", "حافظ و غزلیات"),
    SAADI("saadi", "سعدی؛ گلستان و بوستان"),
    RUMI("rumi", "مولوی و مثنوی"),
    FERDOWSI("ferdowsi", "فردوسی و شاهنامه"),
    PROVERBS_CLASSICS("proverbs_classics", "خیام، پروین و ضرب‌المثل‌های منظوم");

    companion object {
        fun fromWireCode(code: String?): PoetryCollection? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * سه سطح دشواری و امتیازدهی ابیات.
 */
enum class PoetryDifficulty(
    val basePoints: Int,
    val labelFa: String,
    val wireCode: String
) {
    EASY(basePoints = 10, labelFa = "آشنا و معروف", wireCode = "easy"),
    MEDIUM(basePoints = 20, labelFa = "متوسط", wireCode = "medium"),
    HARD(basePoints = 30, labelFa = "ادبی و چالشی", wireCode = "hard");

    companion object {
        fun fromWireCode(code: String?): PoetryDifficulty? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * مشخصات یک بیت اصیل فارسی در بانک شعر بازی.
 */
data class PoetryCoupletEntry(
    val id: String,
    val collection: PoetryCollection,
    val difficulty: PoetryDifficulty,
    val poetNameFa: String,
    val firstHemistichFa: String,
    val secondHemistichFa: String,
    val missingPhraseFa: String,
    val distractorsFa: List<String>,
    val hintTextFa: String
) {
    val isMissingInFirstHemistich: Boolean
        get() = firstHemistichFa.contains(missingPhraseFa)

    val maskedFirstHemistichFa: String
        get() = if (firstHemistichFa.contains(missingPhraseFa)) {
            firstHemistichFa.replaceFirst(missingPhraseFa, SherYadetNareConstants.BLANK_MARKER_FA)
        } else {
            firstHemistichFa
        }

    val maskedSecondHemistichFa: String
        get() = if (!firstHemistichFa.contains(missingPhraseFa) && secondHemistichFa.contains(missingPhraseFa)) {
            secondHemistichFa.replaceFirst(missingPhraseFa, SherYadetNareConstants.BLANK_MARKER_FA)
        } else {
            secondHemistichFa
        }

    val firstLetterHintFa: String
        get() = missingPhraseFa.trim().firstOrNull()?.toString().orEmpty()
}

/**
 * تنظیمات قطعی یک مسابقه «شعر یادت نره».
 */
data class SherYadetNareRulesConfig(
    val mode: SherYadetNareMode = SherYadetNareMode.MISSING_WORD_CHOICE,
    val roundsPerPlayer: Int = SherYadetNareConstants.DEFAULT_ROUNDS_PER_PLAYER,
    val turnDurationSec: Int = mode.defaultTurnDurationSec,
    val hintsPerPlayer: Int = SherYadetNareConstants.DEFAULT_HINTS_PER_PLAYER,
    val enabledCollections: Set<PoetryCollection> = PoetryCollection.entries.toSet()
) {
    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in SherYadetNareConstants.MIN_PLAYERS..SherYadetNareConstants.MAX_PLAYERS) {
            errors += "بازی «شعر یادت نره» برای ${PersianDigits.format(SherYadetNareConstants.MIN_PLAYERS)} تا ${PersianDigits.format(SherYadetNareConstants.MAX_PLAYERS)} بازیکن طراحی شده است."
        }
        if (roundsPerPlayer !in SherYadetNareConstants.MIN_ROUNDS_PER_PLAYER..SherYadetNareConstants.MAX_ROUNDS_PER_PLAYER) {
            errors += "تعداد دور هر بازیکن باید بین ۲ تا ۵ باشد."
        }
        if (turnDurationSec !in SherYadetNareConstants.MIN_TURN_DURATION_SEC..SherYadetNareConstants.MAX_TURN_DURATION_SEC) {
            errors += "زمان هر نوبت باید بین ۱۵ تا ۹۰ ثانیه باشد."
        }
        if (hintsPerPlayer !in SherYadetNareConstants.MIN_HINTS_PER_PLAYER..SherYadetNareConstants.MAX_HINTS_PER_PLAYER) {
            errors += "تعداد راهنما برای هر بازیکن باید بین ۰ تا ۳ باشد."
        }
        if (enabledCollections.isEmpty()) {
            errors += "حداقل یک مجموعه شعر باید فعال باشد."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        SherYadetNareConstants.KEY_MODE to mode.wireCode,
        SherYadetNareConstants.KEY_ROUNDS_PER_PLAYER to roundsPerPlayer.toString(),
        SherYadetNareConstants.KEY_TURN_DURATION_SEC to turnDurationSec.toString(),
        SherYadetNareConstants.KEY_HINTS_PER_PLAYER to hintsPerPlayer.toString(),
        SherYadetNareConstants.KEY_ENABLED_COLLECTIONS to enabledCollections
            .sortedBy { it.ordinal }
            .joinToString(",") { it.wireCode }
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<SherYadetNareRulesConfig> = runCatching {
            val modeRaw = raw[SherYadetNareConstants.KEY_MODE]?.trim()
            val mode = if (modeRaw.isNullOrEmpty()) {
                SherYadetNareMode.MISSING_WORD_CHOICE
            } else {
                SherYadetNareMode.fromWireCode(modeRaw)
                    ?: throw IllegalArgumentException("Invalid SherYadetNare mode: $modeRaw")
            }
            val rounds = raw[SherYadetNareConstants.KEY_ROUNDS_PER_PLAYER]?.trim()?.toInt()
                ?: SherYadetNareConstants.DEFAULT_ROUNDS_PER_PLAYER
            val duration = raw[SherYadetNareConstants.KEY_TURN_DURATION_SEC]?.trim()?.toInt()
                ?: mode.defaultTurnDurationSec
            val hints = raw[SherYadetNareConstants.KEY_HINTS_PER_PLAYER]?.trim()?.toInt()
                ?: SherYadetNareConstants.DEFAULT_HINTS_PER_PLAYER
            val collectionsRaw = raw[SherYadetNareConstants.KEY_ENABLED_COLLECTIONS]
            val collections = if (collectionsRaw.isNullOrBlank()) {
                PoetryCollection.entries.toSet()
            } else {
                collectionsRaw.split(',')
                    .mapNotNull { token -> PoetryCollection.fromWireCode(token.trim()) }
                    .toSet()
                    .ifEmpty { throw IllegalArgumentException("No valid poetry collections found") }
            }
            SherYadetNareRulesConfig(
                mode = mode,
                roundsPerPlayer = rounds,
                turnDurationSec = duration,
                hintsPerPlayer = hints,
                enabledCollections = collections
            )
        }
    }
}

enum class SherYadetNarePhase {
    AWAITING_ANSWER,
    TURN_REVEAL,
    MATCH_FINISHED
}

enum class SherYadetNareOutcome(
    val wireCode: String,
    val labelFa: String
) {
    CORRECT("correct", "درست و به‌یادماندنی!"),
    CORRECT_WITH_HINT("correct_with_hint", "درست (با راهنما)"),
    WRONG_ANSWER("wrong_answer", "پاسخ نادرست"),
    TIME_EXPIRED("time_expired", "زمان تمام شد"),
    SKIPPED("skipped", "یادم رفت!");

    val isCorrect: Boolean
        get() = this == CORRECT || this == CORRECT_WITH_HINT

    companion object {
        fun fromWireCode(code: String?): SherYadetNareOutcome? =
            entries.firstOrNull { it.wireCode == code }
    }
}

enum class ReciteJudgeOutcome(
    val wireCode: String,
    val labelFa: String
) {
    CORRECT("correct", "درست خواند"),
    FORGOT("forgot", "یادش رفت");

    companion object {
        fun fromWireCode(code: String?): ReciteJudgeOutcome? =
            entries.firstOrNull { it.wireCode == code }
    }
}

enum class SherYadetNareFinishReason(val titleFa: String) {
    ROUNDS_COMPLETED("تمام دورهای مسابقه «شعر یادت نره» به پایان رسید."),
    INSUFFICIENT_ACTIVE_PLAYERS("تعداد بازیکنان فعال برای ادامه مسابقه کافی نیست."),
    EARLY_TERMINATION("مسابقه زودتر از موعد به پایان رسید.")
}

/**
 * سؤال فعلی ساخته‌شده از روی یک بیت به‌همراه گزینه‌های درهم‌شده قطعی.
 */
data class SherYadetNarePrompt(
    val couplet: PoetryCoupletEntry,
    val maskedFirstHemistichFa: String,
    val maskedSecondHemistichFa: String,
    val optionsFa: List<String>,
    val correctOptionIndex: Int
)

/**
 * وضعیت امتیازی و آماری هر بازیکن در طول مسابقه.
 */
data class SherYadetNarePlayerState(
    val playerId: PlayerId,
    val displayName: String,
    val isActive: Boolean = true,
    val score: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val turnsCompleted: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val hintsRemaining: Int = SherYadetNareConstants.DEFAULT_HINTS_PER_PLAYER,
    val hintsUsed: Int = 0
)

/**
 * رکورد پایان هر نوبت برای نمایش خلاصه بیت و تاریخچه مسابقه.
 */
data class SherYadetNareTurnRecord(
    val turnNumber: Int,
    val roundNumber: Int,
    val actorPlayerId: PlayerId,
    val couplet: PoetryCoupletEntry,
    val outcome: SherYadetNareOutcome,
    val pointsAwarded: Int,
    val streakBonusAwarded: Int,
    val usedHint: Boolean,
    val selectedOptionIndex: Int? = null,
    val correctOptionIndex: Int = -1,
    val finishedAtLogicalMs: Long = 0L
)

/**
 * وضعیت کامل، قطعی و تغییرناپذیر (Immutable) یک مسابقه «شعر یادت نره».
 */
data class SherYadetNareState(
    val matchId: String,
    val config: SherYadetNareRulesConfig,
    val phase: SherYadetNarePhase,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val turnOrder: List<PlayerId>,
    val players: Map<PlayerId, SherYadetNarePlayerState>,
    val roundNumber: Int = 1,
    val turnNumber: Int = 1,
    val activeTurnOrderIndex: Int = 0,
    val activePlayerId: PlayerId? = null,
    val currentPrompt: SherYadetNarePrompt? = null,
    val usedHintThisTurn: Boolean = false,
    val eliminatedOptionIndices: Set<Int> = emptySet(),
    val revealedHintTextFa: String? = null,
    val revealedFirstLetterFa: String? = null,
    val turnStartedAtLogicalMs: Long? = null,
    val turnDeadlineLogicalMs: Long? = null,
    val lastTurnRecord: SherYadetNareTurnRecord? = null,
    val turnHistory: List<SherYadetNareTurnRecord> = emptyList(),
    val usedCoupletIds: Set<String> = emptySet(),
    val rngSeed: Long = 0L,
    val rngStep: Int = 0,
    val lastEventLogicalMs: Long = 0L,
    val winningPlayerIds: Set<PlayerId> = emptySet(),
    val isTie: Boolean = false,
    val standings: List<PlayerMatchStanding> = emptyList(),
    val endedEarly: Boolean = false,
    val finishReason: SherYadetNareFinishReason? = null
) {
    val totalPlannedTurns: Int
        get() = turnOrder.size * config.roundsPerPlayer

    val completedTurnsCount: Int
        get() = turnHistory.size

    fun remainingTurnMs(nowLogicalMs: Long): Long? {
        if (phase != SherYadetNarePhase.AWAITING_ANSWER) return null
        val deadline = turnDeadlineLogicalMs ?: return null
        return (deadline - nowLogicalMs).coerceAtLeast(0L)
    }

    fun remainingTurnSeconds(nowLogicalMs: Long): Int? {
        val ms = remainingTurnMs(nowLogicalMs) ?: return null
        return ((ms + 999L) / 1_000L).toInt().coerceIn(0, config.turnDurationSec)
    }

    /**
     * سانسور پاسخ درست در فاز [SherYadetNarePhase.AWAITING_ANSWER]:
     * - در حالت ۴گزینه‌ای، پاسخ صحیح و متن راهنما (پیش از مصرف) برای همه بازیکنان مخفی می‌شود.
     * - در حالت دورهمی شفاهی، پاسخ برای بازیکن نوبت‌دار مخفی و صرفاً برای داوران غیرفعال قابل مشاهده می‌ماند.
     */
    fun redactedForViewer(viewerPlayerId: PlayerId?): SherYadetNareState {
        if (phase != SherYadetNarePhase.AWAITING_ANSWER) return this
        val prompt = currentPrompt ?: return this
        val shouldRedactAnswer = when (config.mode) {
            SherYadetNareMode.MISSING_WORD_CHOICE -> true
            SherYadetNareMode.PARTY_RECITE -> viewerPlayerId == null || viewerPlayerId == activePlayerId
        }
        if (!shouldRedactAnswer) return this
        val redactedCouplet = prompt.couplet.copy(
            firstHemistichFa = prompt.maskedFirstHemistichFa,
            secondHemistichFa = prompt.maskedSecondHemistichFa,
            missingPhraseFa = "",
            distractorsFa = emptyList(),
            hintTextFa = if (usedHintThisTurn) prompt.couplet.hintTextFa else ""
        )
        return copy(
            currentPrompt = prompt.copy(
                couplet = redactedCouplet,
                correctOptionIndex = -1
            )
        )
    }
}
