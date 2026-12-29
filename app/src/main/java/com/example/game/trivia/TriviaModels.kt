package com.example.game.trivia

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameParticipantSnapshot
import com.example.governance.PlayerId

/**
 * ثابت‌های رسمی بازی #۲۱: «اطلاعات عمومی» (Trivia / General Knowledge Quiz).
 */
object TriviaConstants {
    const val GAME_ID: String = "trivia"
    const val MIN_PLAYERS: Int = 1
    const val MAX_PLAYERS: Int = 6
    const val DEFAULT_TOTAL_PLAYERS: Int = 4

    const val KEY_VARIANT: String = "variant"
    const val KEY_PLAY_MODE: String = "play_mode"
    const val KEY_FOCUS_CATEGORIES: String = "focus_categories"

    const val CLASSIC_TOTAL_QUESTIONS: Int = 10
    const val CLASSIC_TIMER_SECONDS: Int = 15

    const val SURVIVAL_MAX_QUESTIONS: Int = 20
    const val SURVIVAL_TIMER_SECONDS: Int = 15
    const val SURVIVAL_STARTING_LIVES: Int = 3

    const val BLITZ_TOTAL_QUESTIONS: Int = 15
    const val BLITZ_TIMER_SECONDS: Int = 8
    const val BLITZ_DOUBLE_START_INDEX: Int = 10 // ۵ سوال آخر (۱۱ تا ۱۵) امتیاز دوبرابر

    const val CATEGORY_PICK_TOTAL_QUESTIONS: Int = 12
    const val CATEGORY_PICK_TIMER_SECONDS: Int = 15

    const val BASE_CORRECT_POINTS: Int = 100
    const val MAX_SPEED_BONUS_POINTS: Int = 50
    const val EXTRA_TIME_SECONDS: Int = 10
}

/**
 * ۸ دسته‌بندی تخصصی بانک سوالات فارسی اطلاعات عمومی.
 */
enum class TriviaCategory(
    val wireCode: String,
    val titleFa: String,
    val shortTitleFa: String,
    val emoji: String,
    val accentColorHex: Long
) {
    HISTORY_IRAN(
        wireCode = "history_iran",
        titleFa = "تاریخ و ایران‌شناسی",
        shortTitleFa = "تاریخ",
        emoji = "🏛️",
        accentColorHex = 0xFFD97706L
    ),
    GEOGRAPHY(
        wireCode = "geography",
        titleFa = "جغرافیا و جهان",
        shortTitleFa = "جغرافیا",
        emoji = "🌍",
        accentColorHex = 0xFF0284C7L
    ),
    SCIENCE_TECH(
        wireCode = "science_tech",
        titleFa = "علم و فناوری",
        shortTitleFa = "علم",
        emoji = "🔬",
        accentColorHex = 0xFF7C3AEDL
    ),
    SPORTS(
        wireCode = "sports",
        titleFa = "ورزش و فوتبال",
        shortTitleFa = "ورزش",
        emoji = "⚽",
        accentColorHex = 0xFF059669L
    ),
    LITERATURE(
        wireCode = "literature",
        titleFa = "ادبیات و زبان فارسی",
        shortTitleFa = "ادبیات",
        emoji = "📚",
        accentColorHex = 0xFFE11D48L
    ),
    ART_CINEMA_MUSIC(
        wireCode = "art_cinema_music",
        titleFa = "سینما، هنر و موسیقی",
        shortTitleFa = "هنر و سینما",
        emoji = "🎬",
        accentColorHex = 0xFFDB2777L
    ),
    NATURE_SPACE(
        wireCode = "nature_space",
        titleFa = "طبیعت و فضا",
        shortTitleFa = "طبیعت و فضا",
        emoji = "🚀",
        accentColorHex = 0xFF0D9488L
    ),
    LOGIC_GENERAL(
        wireCode = "logic_general",
        titleFa = "هوش و عمومی",
        shortTitleFa = "هوش و عمومی",
        emoji = "🧠",
        accentColorHex = 0xFF4F46E5L
    );

    companion object {
        fun fromWireCode(code: String?): TriviaCategory? =
            entries.firstOrNull { it.wireCode == code }
    }
}

enum class TriviaDifficulty(
    val wireCode: String,
    val titleFa: String,
    val stars: Int
) {
    EASY("easy", "آسان", 1),
    MEDIUM("medium", "متوسط", 2),
    HARD("hard", "سخت", 3)
}

/**
 * ۴ گونه رسمی بازی «اطلاعات عمومی».
 */
enum class TriviaVariant(
    val wireCode: String,
    val titleFa: String,
    val subtitleFa: String,
    val totalQuestions: Int,
    val baseTimerSeconds: Int
) {
    CLASSIC_10(
        wireCode = "classic_10",
        titleFa = "کلاسیک ۱۰ سوالی",
        subtitleFa = "۱۵ ثانیه هر سوال؛ امتیاز پایه ۱۰۰ + پاداش سرعت + پاداش زنجیره پاسخ درست",
        totalQuestions = TriviaConstants.CLASSIC_TOTAL_QUESTIONS,
        baseTimerSeconds = TriviaConstants.CLASSIC_TIMER_SECONDS
    ),
    SURVIVAL_3_LIVES(
        wireCode = "survival_3",
        titleFa = "بقا با ۳ جان",
        subtitleFa = "هر اشتباه یک قلب کم می‌کند؛ تا آخرین بازمانده یا ۲۰ سوال!",
        totalQuestions = TriviaConstants.SURVIVAL_MAX_QUESTIONS,
        baseTimerSeconds = TriviaConstants.SURVIVAL_TIMER_SECONDS
    ),
    SPEED_BLITZ(
        wireCode = "speed_blitz",
        titleFa = "سرعتی ۸ ثانیه‌ای",
        subtitleFa = "۱۵ سوال تند با تایمر ۸ ثانیه‌ای و امتیاز دوبرابر در ۵ سوال آخر",
        totalQuestions = TriviaConstants.BLITZ_TOTAL_QUESTIONS,
        baseTimerSeconds = TriviaConstants.BLITZ_TIMER_SECONDS
    ),
    CATEGORY_PICK(
        wireCode = "category_pick",
        titleFa = "انتخاب موضوعی",
        subtitleFa = "در هر دور، بازیکن نوبتی موضوع سوال بعدی را از ۳ کارت انتخاب می‌کند",
        totalQuestions = TriviaConstants.CATEGORY_PICK_TOTAL_QUESTIONS,
        baseTimerSeconds = TriviaConstants.CATEGORY_PICK_TIMER_SECONDS
    );

    companion object {
        fun fromWireCode(code: String?): TriviaVariant =
            entries.firstOrNull { it.wireCode == code } ?: CLASSIC_10
    }
}

/**
 * ۳ راهنمای کلاسیک مسابقه (هر کدام یک بار برای هر بازیکن در کل مسابقه).
 */
enum class TriviaLifeline(
    val wireCode: String,
    val titleFa: String,
    val shortLabelFa: String,
    val descriptionFa: String
) {
    FIFTY_FIFTY(
        wireCode = "fifty_fifty",
        titleFa = "۵۰/۵۰",
        shortLabelFa = "۵۰/۵۰",
        descriptionFa = "دو گزینه غلط را حذف می‌کند"
    ),
    EXTRA_TIME(
        wireCode = "extra_time",
        titleFa = "زمان اضافه",
        shortLabelFa = "+۱۰ ثانیه",
        descriptionFa = "۱۰ ثانیه به زمان همان سوال اضافه می‌کند"
    ),
    SKIP_SWAP(
        wireCode = "skip_swap",
        titleFa = "تعویض سوال",
        shortLabelFa = "تعویض",
        descriptionFa = "سوال فعلی را با یک سوال تازه از همان دسته عوض می‌کند"
    );

    companion object {
        fun fromWireCode(code: String?): TriviaLifeline? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * نحوه برگزاری دورها: هم‌زمان (LAN و تک‌نفره با ربات) یا نوبتی روی یک گوشی (Pass-and-Play).
 */
enum class TriviaPlayMode(val wireCode: String) {
    SIMULTANEOUS("simultaneous"),
    HOTSEAT_TURN_BASED("hotseat");

    companion object {
        fun fromWireCode(code: String?): TriviaPlayMode =
            entries.firstOrNull { it.wireCode == code } ?: SIMULTANEOUS
    }
}

/**
 * ساختار یک سوال چندگزینه‌ای فارسی.
 */
data class TriviaQuestion(
    val id: String,
    val category: TriviaCategory,
    val difficulty: TriviaDifficulty,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val funFact: String
) {
    init {
        require(options.size == 4) { "Question $id must have exactly 4 options" }
        // -1 represents a viewer-redacted answer in TriviaMatchState.redactedForViewer.
        require(correctIndex in -1..3) { "Question $id correctIndex out of range: $correctIndex" }
    }
}

/**
 * تنظیمات مسابقه اطلاعات عمومی.
 */
data class TriviaRulesConfig(
    val variant: TriviaVariant = TriviaVariant.CLASSIC_10,
    val playMode: TriviaPlayMode = TriviaPlayMode.SIMULTANEOUS,
    val focusCategories: Set<TriviaCategory> = emptySet()
) {
    fun toRawConfigMap(): Map<String, String> {
        val map = linkedMapOf(
            TriviaConstants.KEY_VARIANT to variant.wireCode,
            TriviaConstants.KEY_PLAY_MODE to playMode.wireCode
        )
        if (focusCategories.isNotEmpty()) {
            map[TriviaConstants.KEY_FOCUS_CATEGORIES] = focusCategories.joinToString(",") { it.wireCode }
        }
        return map
    }

    fun validate(playerCount: Int): ConfigValidationResult {
        if (playerCount !in TriviaConstants.MIN_PLAYERS..TriviaConstants.MAX_PLAYERS) {
            return ConfigValidationResult.Invalid(
                listOf("تعداد بازیکنان اطلاعات عمومی باید بین ۱ تا ۶ نفر باشد.")
            )
        }
        return ConfigValidationResult.Valid
    }

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<TriviaRulesConfig> = runCatching {
            val variant = TriviaVariant.fromWireCode(raw[TriviaConstants.KEY_VARIANT])
            val playMode = TriviaPlayMode.fromWireCode(raw[TriviaConstants.KEY_PLAY_MODE])
            val focusRaw = raw[TriviaConstants.KEY_FOCUS_CATEGORIES].orEmpty()
            val focus = focusRaw.split(",")
                .mapNotNull { TriviaCategory.fromWireCode(it.trim()) }
                .toSet()
            TriviaRulesConfig(variant = variant, playMode = playMode, focusCategories = focus)
        }
    }
}

enum class TriviaPhase {
    CATEGORY_SELECTION,
    QUESTION_ACTIVE,
    ANSWER_REVEAL,
    MATCH_FINISHED
}

data class TriviaSubmittedAnswer(
    val playerId: PlayerId,
    val optionIndex: Int, // -1 یعنی زمان تمام شده / بدون پاسخ
    val elapsedMs: Long,
    val isCorrect: Boolean,
    val pointsAwarded: Int,
    val speedBonus: Int,
    val streakBonus: Int,
    val wasDoublePoints: Boolean
)

data class TriviaPlayerState(
    val playerId: PlayerId,
    val displayName: String,
    val seatIndex: Int,
    val score: Int = 0,
    val livesRemaining: Int = TriviaConstants.SURVIVAL_STARTING_LIVES,
    val isEliminated: Boolean = false,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val correctCount: Int = 0,
    val answeredCount: Int = 0,
    val totalAnswerTimeMs: Long = 0L,
    val usedLifelines: Set<TriviaLifeline> = emptySet(),
    val extraTimeGrantedOnQuestionIndex: Int = -1
) {
    fun hasLifeline(lifeline: TriviaLifeline): Boolean = lifeline !in usedLifelines
}

data class TriviaStanding(
    val rank: Int,
    val playerId: PlayerId,
    val displayName: String,
    val score: Int,
    val correctCount: Int,
    val answeredCount: Int,
    val bestStreak: Int,
    val livesRemaining: Int,
    val isEliminated: Boolean,
    val avgAnswerTimeMs: Long
)

data class TriviaRoundReveal(
    val questionIndex: Int,
    val questionId: String,
    val correctIndex: Int,
    val funFact: String,
    val answersByPlayer: Map<PlayerId, TriviaSubmittedAnswer>
)

data class TriviaMatchState(
    val matchId: String,
    val config: TriviaRulesConfig,
    val participants: List<GameParticipantSnapshot>,
    val seatOrder: List<PlayerId>,
    val phase: TriviaPhase,
    val playersById: Map<PlayerId, TriviaPlayerState>,
    val currentQuestionIndex: Int, // 0-based; در حالت HOTSEAT شماره نوبت سراسری است
    val totalPlannedQuestions: Int,
    val currentQuestion: TriviaQuestion?,
    val timerDurationSeconds: Int,
    val isDoublePointsQuestion: Boolean,
    val activePlayerId: PlayerId, // در HOTSEAT بازیکن نوبتی؛ در CATEGORY_PICK انتخاب‌کننده موضوع
    val categoryPickerPlayerId: PlayerId,
    val offeredCategories: List<TriviaCategory> = emptyList(),
    val eliminatedOptionIndicesByPlayer: Map<PlayerId, Set<Int>> = emptyMap(),
    val currentAnswers: Map<PlayerId, TriviaSubmittedAnswer> = emptyMap(),
    val submittedPlayerIds: Set<PlayerId> = emptySet(),
    val usedQuestionIds: Set<String> = emptySet(),
    val lastReveal: TriviaRoundReveal? = null,
    val roundNumber: Int = 1,
    val totalRounds: Int = 1,
    val winnerPlayerId: PlayerId? = null,
    val standings: List<TriviaStanding> = emptyList(),
    val sequenceNumber: Long = 0L,
    val lastEventLogicalMs: Long = 0L,
    val matchSeedHex: String = ""
) {
    val activePlayers: List<TriviaPlayerState>
        get() = seatOrder.mapNotNull { playersById[it] }

    val alivePlayerIds: List<PlayerId>
        get() {
            val departedIds = participants
                .filter { it.status == com.example.governance.ParticipantStatus.LEFT || it.status == com.example.governance.ParticipantStatus.KICKED }
                .map { it.playerId }
                .toSet()
            return seatOrder.filter { it !in departedIds && playersById[it]?.isEliminated != true }
        }

    /**
     * نمای سانسورشده امن برای شبکه محلی: پاسخ‌های سایر بازیکنان و پاسخ صحیح/نکته جالب
     * تا فاز `ANSWER_REVEAL` مخفی می‌مانند تا هیچ بازیکنی نتواند تقلب کند!
     */
    fun redactedForViewer(viewerPlayerId: PlayerId?): TriviaMatchState {
        if (phase != TriviaPhase.QUESTION_ACTIVE) return this
        val maskedAnswers = if (viewerPlayerId != null) {
            currentAnswers[viewerPlayerId]?.let { mapOf(viewerPlayerId to it) } ?: emptyMap()
        } else {
            emptyMap()
        }
        val maskedEliminated = if (viewerPlayerId != null) {
            eliminatedOptionIndicesByPlayer[viewerPlayerId]?.let { mapOf(viewerPlayerId to it) } ?: emptyMap()
        } else {
            emptyMap()
        }
        val maskedQuestion = currentQuestion?.copy(correctIndex = -1, funFact = "")
        return copy(
            currentQuestion = maskedQuestion,
            currentAnswers = maskedAnswers,
            eliminatedOptionIndicesByPlayer = maskedEliminated,
            submittedPlayerIds = submittedPlayerIds.ifEmpty { currentAnswers.keys }
        )
    }

    /**
     * تعداد بازیکنانی که روی سوال فعلی پاسخ ثبت کرده‌اند (برای نمایش «۳ از ۴ پاسخ دادند» بدون افشای گزینه!).
     */
    fun answeredPlayerIdsForUi(allStateAnswersCount: Int = currentAnswers.size): Int = allStateAnswersCount

    fun extraTimeBonusFor(playerId: PlayerId): Int {
        val p = playersById[playerId] ?: return 0
        return if (p.extraTimeGrantedOnQuestionIndex == currentQuestionIndex) {
            TriviaConstants.EXTRA_TIME_SECONDS
        } else {
            0
        }
    }

    fun effectiveTimerSecondsFor(playerId: PlayerId?): Int {
        val bonus = if (playerId != null) extraTimeBonusFor(playerId) else 0
        return timerDurationSeconds + bonus
    }
}
