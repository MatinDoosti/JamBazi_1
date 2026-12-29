package com.example.game.pantomime

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object PantomimeConstants {
    const val GAME_ID: String = "pantomime"
    const val MIN_PLAYERS: Int = 4
    const val MAX_PLAYERS: Int = 12
    const val MIN_TEAMS: Int = 2
    const val MAX_TEAMS: Int = 4

    const val DEFAULT_ROUNDS_PER_TEAM: Int = 3
    const val MIN_ROUNDS_PER_TEAM: Int = 2
    const val MAX_ROUNDS_PER_TEAM: Int = 5

    const val DEFAULT_TURN_DURATION_SEC: Int = 90
    const val MIN_TURN_DURATION_SEC: Int = 45
    const val MAX_TURN_DURATION_SEC: Int = 180
    const val EASY_TURN_DURATION_SEC: Int = 60
    const val MEDIUM_TURN_DURATION_SEC: Int = 90
    const val HARD_TURN_DURATION_SEC: Int = 120
    val DEFAULT_TURN_DURATIONS_SEC: Set<Int> = setOf(60, 90, 120)

    const val DEFAULT_MAX_FOULS_PER_TURN: Int = 3
    const val MIN_MAX_FOULS_PER_TURN: Int = 1
    const val MAX_MAX_FOULS_PER_TURN: Int = 5
    const val FOUL_PENALTY_POINTS: Int = 1

    const val MAX_WORD_SWAPS_PER_TURN: Int = 1

    const val KEY_ROUNDS_PER_TEAM: String = "pm_rounds_per_team"
    const val KEY_TURN_DURATION_SEC: String = "pm_turn_duration_sec"
    const val KEY_SCALE_TIMER_BY_DIFFICULTY: String = "pm_scale_timer_by_difficulty"
    const val KEY_MAX_FOULS_PER_TURN: String = "pm_max_fouls_per_turn"
    const val KEY_APPLY_FOUL_PENALTY: String = "pm_apply_foul_penalty"
    const val KEY_ALLOW_ONE_WORD_SWAP: String = "pm_allow_one_word_swap"
    const val KEY_ENABLED_CATEGORIES: String = "pm_enabled_categories"
    const val KEY_TEAM_COUNT: String = "pm_team_count"
}

/**
 * ۸ دسته‌بندی اصیل و دورهمی بازی «پانتومیم» به زبان فارسی.
 */
enum class PantomimeCategory(
    val wireCode: String,
    val labelFa: String
) {
    GENERAL_OBJECTS("general_objects", "اشیا و روزمره"),
    ANIMALS_NATURE("animals_nature", "حیوانات و طبیعت"),
    FOOD_DRINK("food_drink", "غذا و خوراکی"),
    JOBS_SPORTS("jobs_sports", "مشاغل و ورزش"),
    MOVIES_CULTURE("movies_culture", "فیلم، هنر و سرگرمی"),
    PLACES_TRAVEL("places_travel", "مکان‌ها و سفر"),
    PROVERBS_IDIOMS("proverbs_idioms", "ضرب‌المثل و اصطلاحات"),
    FUNNY_ACTIONS("funny_actions", "موقعیت‌های خنده‌دار");

    companion object {
        fun fromWireCode(code: String?): PantomimeCategory? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * سه سطح امتیازدهی و سختی اجرای کلمات پانتومیم.
 */
enum class PantomimeDifficulty(
    val points: Int,
    val labelFa: String,
    val wireCode: String,
    val scaledDurationSec: Int
) {
    EASY(
        points = 1,
        labelFa = "ساده",
        wireCode = "easy",
        scaledDurationSec = PantomimeConstants.EASY_TURN_DURATION_SEC
    ),
    MEDIUM(
        points = 2,
        labelFa = "متوسط",
        wireCode = "medium",
        scaledDurationSec = PantomimeConstants.MEDIUM_TURN_DURATION_SEC
    ),
    HARD(
        points = 3,
        labelFa = "سخت",
        wireCode = "hard",
        scaledDurationSec = PantomimeConstants.HARD_TURN_DURATION_SEC
    );

    companion object {
        fun fromWireCode(code: String?): PantomimeDifficulty? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * یک کارت واژه/عبارت قابل اجرا در پانتومیم.
 */
data class PantomimeWordEntry(
    val id: String,
    val textFa: String,
    val category: PantomimeCategory,
    val difficulty: PantomimeDifficulty,
    val hintTagFa: String = ""
)

/**
 * تنظیمات قطعی قوانین یک مسابقه «پانتومیم».
 */
data class PantomimeRulesConfig(
    val roundsPerTeam: Int = PantomimeConstants.DEFAULT_ROUNDS_PER_TEAM,
    val turnDurationSec: Int = PantomimeConstants.DEFAULT_TURN_DURATION_SEC,
    val scaleTimerByDifficulty: Boolean = true,
    val maxFoulsPerTurn: Int = PantomimeConstants.DEFAULT_MAX_FOULS_PER_TURN,
    val applyFoulPenaltyPoint: Boolean = false,
    val allowOneWordSwap: Boolean = true,
    val enabledCategories: Set<PantomimeCategory> = PantomimeCategory.entries.toSet(),
    val teamCount: Int = PantomimeConstants.MIN_TEAMS
) {
    fun durationSecFor(difficulty: PantomimeDifficulty): Int =
        if (scaleTimerByDifficulty) {
            difficulty.scaledDurationSec.coerceIn(
                PantomimeConstants.MIN_TURN_DURATION_SEC,
                PantomimeConstants.MAX_TURN_DURATION_SEC
            )
        } else {
            turnDurationSec.coerceIn(
                PantomimeConstants.MIN_TURN_DURATION_SEC,
                PantomimeConstants.MAX_TURN_DURATION_SEC
            )
        }

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in PantomimeConstants.MIN_PLAYERS..PantomimeConstants.MAX_PLAYERS) {
            errors += "بازی «پانتومیم» برای ${PersianDigits.format(PantomimeConstants.MIN_PLAYERS)} تا ${PersianDigits.format(PantomimeConstants.MAX_PLAYERS)} بازیکن طراحی شده است."
        }
        if (teamCount !in PantomimeConstants.MIN_TEAMS..PantomimeConstants.MAX_TEAMS) {
            errors += "تعداد تیم‌ها باید بین ۲ تا ۴ تیم باشد."
        }
        if (playerCount >= PantomimeConstants.MIN_PLAYERS && playerCount < teamCount * 2) {
            errors += "برای تشکیل ${PersianDigits.format(teamCount)} تیم، حداقل ${PersianDigits.format(teamCount * 2)} بازیکن لازم است."
        }
        if (roundsPerTeam !in PantomimeConstants.MIN_ROUNDS_PER_TEAM..PantomimeConstants.MAX_ROUNDS_PER_TEAM) {
            errors += "تعداد دور هر تیم باید بین ۲ تا ۵ باشد."
        }
        if (turnDurationSec !in PantomimeConstants.MIN_TURN_DURATION_SEC..PantomimeConstants.MAX_TURN_DURATION_SEC) {
            errors += "مدت زمان هر نوبت باید بین ۴۵ تا ۱۸۰ ثانیه باشد."
        }
        if (maxFoulsPerTurn !in PantomimeConstants.MIN_MAX_FOULS_PER_TURN..PantomimeConstants.MAX_MAX_FOULS_PER_TURN) {
            errors += "سقف خطای مجاز هر نوبت باید بین ۱ تا ۵ باشد."
        }
        if (enabledCategories.isEmpty()) {
            errors += "حداقل یک دسته‌بندی واژگان باید فعال باشد."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        PantomimeConstants.KEY_ROUNDS_PER_TEAM to roundsPerTeam.toString(),
        PantomimeConstants.KEY_TURN_DURATION_SEC to turnDurationSec.toString(),
        PantomimeConstants.KEY_SCALE_TIMER_BY_DIFFICULTY to scaleTimerByDifficulty.toString(),
        PantomimeConstants.KEY_MAX_FOULS_PER_TURN to maxFoulsPerTurn.toString(),
        PantomimeConstants.KEY_APPLY_FOUL_PENALTY to applyFoulPenaltyPoint.toString(),
        PantomimeConstants.KEY_ALLOW_ONE_WORD_SWAP to allowOneWordSwap.toString(),
        PantomimeConstants.KEY_ENABLED_CATEGORIES to enabledCategories
            .sortedBy { it.ordinal }
            .joinToString(",") { it.wireCode },
        PantomimeConstants.KEY_TEAM_COUNT to teamCount.toString()
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<PantomimeRulesConfig> = runCatching {
            val rounds = raw[PantomimeConstants.KEY_ROUNDS_PER_TEAM]?.trim()?.toInt()
                ?: PantomimeConstants.DEFAULT_ROUNDS_PER_TEAM
            val duration = raw[PantomimeConstants.KEY_TURN_DURATION_SEC]?.trim()?.toInt()
                ?: PantomimeConstants.DEFAULT_TURN_DURATION_SEC
            val scale = raw[PantomimeConstants.KEY_SCALE_TIMER_BY_DIFFICULTY]?.trim()?.toBooleanStrictOrNull()
                ?: true
            val maxFouls = raw[PantomimeConstants.KEY_MAX_FOULS_PER_TURN]?.trim()?.toInt()
                ?: PantomimeConstants.DEFAULT_MAX_FOULS_PER_TURN
            val foulPenalty = raw[PantomimeConstants.KEY_APPLY_FOUL_PENALTY]?.trim()?.toBooleanStrictOrNull()
                ?: false
            val allowSwap = raw[PantomimeConstants.KEY_ALLOW_ONE_WORD_SWAP]?.trim()?.toBooleanStrictOrNull()
                ?: true
            val teamCount = raw[PantomimeConstants.KEY_TEAM_COUNT]?.trim()?.toInt()
                ?: PantomimeConstants.MIN_TEAMS
            val categoriesRaw = raw[PantomimeConstants.KEY_ENABLED_CATEGORIES]
            val categories = if (categoriesRaw.isNullOrBlank()) {
                PantomimeCategory.entries.toSet()
            } else {
                categoriesRaw.split(',')
                    .mapNotNull { token -> PantomimeCategory.fromWireCode(token.trim()) }
                    .toSet()
                    .ifEmpty { throw IllegalArgumentException("No valid pantomime categories found") }
            }
            PantomimeRulesConfig(
                roundsPerTeam = rounds,
                turnDurationSec = duration,
                scaleTimerByDifficulty = scale,
                maxFoulsPerTurn = maxFouls,
                applyFoulPenaltyPoint = foulPenalty,
                allowOneWordSwap = allowSwap,
                enabledCategories = categories,
                teamCount = teamCount
            )
        }
    }
}

enum class PantomimePhase {
    TEAM_SETUP,
    PICK_CATEGORY_AND_DIFFICULTY,
    ACTOR_PREVIEW,
    ACTING_LIVE,
    TURN_SUMMARY,
    MATCH_FINISHED
}

enum class PantomimeTurnOutcome(
    val wireCode: String,
    val labelFa: String
) {
    GUESSED_CORRECT("guessed_correct", "حدس درست!"),
    TIME_EXPIRED("time_expired", "زمان تمام شد"),
    FAILED_FOULS("failed_fouls", "اتمام به دلیل خطا"),
    SKIPPED("skipped", "رد کردن نوبت");

    companion object {
        fun fromWireCode(code: String?): PantomimeTurnOutcome? =
            entries.firstOrNull { it.wireCode == code }
    }
}

enum class PantomimeFinishReason(val titleFa: String) {
    ROUNDS_COMPLETED("تمام دورهای مسابقه پانتومیم به پایان رسید."),
    INSUFFICIENT_ACTIVE_PLAYERS("تعداد بازیکنان فعال برای ادامه تیم‌ها کافی نیست."),
    EARLY_TERMINATION("مسابقه زودتر از موعد به پایان رسید.")
}

data class PantomimeTeam(
    val teamId: String,
    val nameFa: String,
    val colorToken: String,
    val memberPlayerIds: List<PlayerId>,
    val score: Int = 0,
    val turnsCompleted: Int = 0,
    val nextActorCursor: Int = 0
)

data class PantomimePlayerSeat(
    val playerId: PlayerId,
    val displayName: String,
    val teamId: String,
    val actedTurns: Int = 0,
    val guessedTurns: Int = 0,
    val pointsEarned: Int = 0,
    val foulsCommitted: Int = 0,
    val isActive: Boolean = true
)

data class PantomimeTurnRecord(
    val turnNumber: Int,
    val roundNumber: Int,
    val teamId: String,
    val actorPlayerId: PlayerId,
    val word: PantomimeWordEntry,
    val outcome: PantomimeTurnOutcome,
    val pointsAwarded: Int,
    val foulsCount: Int,
    val remainingSeconds: Int,
    val durationSeconds: Int,
    val swappedWord: Boolean,
    val foulReasonsFa: List<String> = emptyList(),
    val finishedAtLogicalMs: Long = 0L
)

data class PantomimeTeamStanding(
    val teamId: String,
    val nameFa: String,
    val score: Int,
    val rank: Int,
    val correctGuesses: Int
)

/**
 * وضعیت کامل، قطعی و تغییرناپذیر (Immutable) یک مسابقه «پانتومیم».
 */
data class PantomimeState(
    val matchId: String,
    val config: PantomimeRulesConfig,
    val phase: PantomimePhase,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val teams: List<PantomimeTeam>,
    val seats: Map<PlayerId, PantomimePlayerSeat>,
    val roundNumber: Int = 1,
    val turnNumber: Int = 1,
    val activeTeamIndex: Int = 0,
    val activeActorPlayerId: PlayerId? = null,
    val selectedCategory: PantomimeCategory? = null,
    val selectedDifficulty: PantomimeDifficulty? = null,
    val currentWord: PantomimeWordEntry? = null,
    val usedSwapThisTurn: Boolean = false,
    val turnDurationSec: Int = PantomimeConstants.DEFAULT_TURN_DURATION_SEC,
    val turnStartedAtLogicalMs: Long? = null,
    val turnDeadlineLogicalMs: Long? = null,
    val foulsThisTurn: Int = 0,
    val foulReasonsThisTurn: List<String> = emptyList(),
    val lastTurnRecord: PantomimeTurnRecord? = null,
    val turnHistory: List<PantomimeTurnRecord> = emptyList(),
    val usedWordIds: Set<String> = emptySet(),
    val rngSeed: Long = 0L,
    val rngStep: Int = 0,
    val lastEventLogicalMs: Long = 0L,
    val teamStandings: List<PantomimeTeamStanding> = emptyList(),
    val winningTeamIds: Set<String> = emptySet(),
    val isTie: Boolean = false,
    val mvpPlayerIds: Set<PlayerId> = emptySet(),
    val playerStandings: List<PlayerMatchStanding> = emptyList(),
    val endedEarly: Boolean = false,
    val finishReason: PantomimeFinishReason? = null
) {
    val activeTeam: PantomimeTeam?
        get() = teams.getOrNull(activeTeamIndex)

    val completedTurnsCount: Int
        get() = turnHistory.size

    val totalPlannedTurns: Int
        get() = teams.size * config.roundsPerTeam

    fun remainingTurnMs(nowLogicalMs: Long): Long? {
        if (phase != PantomimePhase.ACTING_LIVE) return null
        val deadline = turnDeadlineLogicalMs ?: return null
        return (deadline - nowLogicalMs).coerceAtLeast(0L)
    }

    fun remainingTurnSeconds(nowLogicalMs: Long): Int? {
        val ms = remainingTurnMs(nowLogicalMs) ?: return null
        return ((ms + 999L) / 1_000L).toInt().coerceIn(0, turnDurationSec)
    }

    /**
     * نسخه سانسورشده وضعیت برای جلوگیری از لو رفتن واژه مخفی پیش از پایان نوبت.
     * در فازهای `ACTOR_PREVIEW` و `ACTING_LIVE`، فقط اجراکننده فعال اجازه دیدن `currentWord` را دارد.
     */
    fun redactedForViewer(viewerPlayerId: PlayerId?): PantomimeState {
        val isSecretPhase = phase == PantomimePhase.ACTOR_PREVIEW || phase == PantomimePhase.ACTING_LIVE
        if (!isSecretPhase || currentWord == null) return this
        if (viewerPlayerId != null && viewerPlayerId == activeActorPlayerId) return this
        return copy(currentWord = null)
    }
}
