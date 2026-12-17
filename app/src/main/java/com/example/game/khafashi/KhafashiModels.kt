package com.example.game.khafashi

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object KhafashiConstants {
    const val GAME_ID: String = "khafashi"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 12
    const val MAX_COUNT_STEP: Int = 20
    const val INITIAL_SWAP_PAIR_COUNT: Int = 2

    const val DEFAULT_MISTAKE_LIMIT: Int = 4
    val ALLOWED_MISTAKE_LIMITS: Set<Int> = setOf(3, 4, 5)

    const val DEFAULT_TURN_TIMER_SEC: Int = 3
    val ALLOWED_TURN_TIMERS_SEC: Set<Int> = setOf(0, 3, 5)

    const val MAX_CUSTOM_MISSIONS: Int = 15
    const val MAX_CUSTOM_MISSION_CHARS: Int = 64

    const val KEY_DIFFICULTY: String = "kh_difficulty"
    const val KEY_SCORING_MODE: String = "kh_scoring_mode"
    const val KEY_MISTAKE_LIMIT: String = "kh_mistake_limit"
    const val KEY_TURN_TIMER_SEC: String = "kh_turn_timer_sec"
    const val KEY_CUSTOM_MISSIONS: String = "kh_custom_missions"
}

/**
 * چهار سطح دشواری بازی «خفاشی» (تعداد مأموریت‌های جنگولک قابل فتح).
 */
enum class KhafashiDifficulty(
    val wireCode: String,
    val titleFa: String,
    val subtitleFa: String,
    val missionCount: Int
) {
    BACHE_SHODI(
        wireCode = "bache_shodi",
        titleFa = "بچه شدی؟",
        subtitleFa = "۶ مأموریت سبک و گرم‌کننده",
        missionCount = 6
    ),
    NAGHI_MAMOOLI(
        wireCode = "naghi_mamooli",
        titleFa = "نقی معمولی",
        subtitleFa = "۱۰ مأموریت استاندارد و پرهیجان",
        missionCount = 10
    ),
    DARE_DARDAM_MIGIRE(
        wireCode = "dare_dardam_migire",
        titleFa = "داره دردم می‌گیره",
        subtitleFa = "۱۴ مأموریت نفس‌گیر حافظه‌ای",
        missionCount = 14
    ),
    MARD_AFKAN(
        wireCode = "mard_afkan",
        titleFa = "مرد افکن",
        subtitleFa = "۱۸ مأموریت حرفه‌ای — همه ۲۰ عدد درگیر!",
        missionCount = 18
    );

    companion object {
        fun fromWireCode(code: String?): KhafashiDifficulty? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * دو حالت امتیازدهی و برد/باخت در بازی «خفاشی».
 */
enum class KhafashiScoringMode(
    val wireCode: String,
    val titleFa: String,
    val summaryFa: String
) {
    COMPETITIVE(
        wireCode = "competitive",
        titleFa = "رقابتی",
        summaryFa = "با رسیدن اولین بازیکن به سقف خطا یا گذر از همه مأموریت‌ها بازی تمام می‌شود و کم‌خطاترین‌ها برنده می‌شوند."
    ),
    FRIENDLY(
        wireCode = "friendly",
        titleFa = "دوستانه",
        summaryFa = "اولین نفری که به سقف خطا برسد بازنده است و بقیه با هم برنده می‌شوند؛ اگر همه مأموریت‌ها تمام شود همه با هم برنده می‌شوید!"
    );

    companion object {
        fun fromWireCode(code: String?): KhafashiScoringMode? =
            entries.firstOrNull { it.wireCode == code }
    }
}

data class KhafashiConfig(
    val difficulty: KhafashiDifficulty = KhafashiDifficulty.NAGHI_MAMOOLI,
    val scoringMode: KhafashiScoringMode = KhafashiScoringMode.COMPETITIVE,
    val mistakeLimit: Int = KhafashiConstants.DEFAULT_MISTAKE_LIMIT,
    val turnTimerSeconds: Int = KhafashiConstants.DEFAULT_TURN_TIMER_SEC,
    val customMissions: List<String> = emptyList()
) {
    val turnTimerMs: Long?
        get() = if (turnTimerSeconds > 0) turnTimerSeconds * 1_000L else null

    fun sanitizedCustomMissions(): List<String> =
        customMissions.mapNotNull { raw ->
            val cleaned = raw.replace('\r', ' ').replace('\n', ' ').trim()
            cleaned.takeIf { it.isNotEmpty() }?.take(KhafashiConstants.MAX_CUSTOM_MISSION_CHARS)
        }.take(KhafashiConstants.MAX_CUSTOM_MISSIONS)

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in KhafashiConstants.MIN_PLAYERS..KhafashiConstants.MAX_PLAYERS) {
            errors += "بازی «خفاشی» برای ${PersianDigits.format(KhafashiConstants.MIN_PLAYERS)} تا ${PersianDigits.format(KhafashiConstants.MAX_PLAYERS)} بازیکن طراحی شده است."
        }
        if (mistakeLimit !in KhafashiConstants.ALLOWED_MISTAKE_LIMITS) {
            errors += "سقف خطای مجاز باید ۳، ۴ یا ۵ باشد."
        }
        if (turnTimerSeconds !in KhafashiConstants.ALLOWED_TURN_TIMERS_SEC) {
            errors += "زمان هر شماره باید ۳ ثانیه، ۵ ثانیه یا بدون تایمر باشد."
        }
        if (customMissions.size > KhafashiConstants.MAX_CUSTOM_MISSIONS) {
            errors += "حداکثر ${PersianDigits.format(KhafashiConstants.MAX_CUSTOM_MISSIONS)} مأموریت سفارشی مجاز است."
        }
        if (customMissions.any { it.trim().isEmpty() }) {
            errors += "متن مأموریت سفارشی نمی‌تواند خالی باشد."
        }
        if (customMissions.any { it.trim().length > KhafashiConstants.MAX_CUSTOM_MISSION_CHARS }) {
            errors += "طول هر مأموریت سفارشی حداکثر ${PersianDigits.format(KhafashiConstants.MAX_CUSTOM_MISSION_CHARS)} نویسه است."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        KhafashiConstants.KEY_DIFFICULTY to difficulty.wireCode,
        KhafashiConstants.KEY_SCORING_MODE to scoringMode.wireCode,
        KhafashiConstants.KEY_MISTAKE_LIMIT to mistakeLimit.toString(),
        KhafashiConstants.KEY_TURN_TIMER_SEC to turnTimerSeconds.toString(),
        KhafashiConstants.KEY_CUSTOM_MISSIONS to sanitizedCustomMissions().joinToString("\n")
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<KhafashiConfig> = runCatching {
            val diff = raw[KhafashiConstants.KEY_DIFFICULTY]
                ?.let { KhafashiDifficulty.fromWireCode(it.trim()) }
                ?: KhafashiDifficulty.NAGHI_MAMOOLI
            val mode = raw[KhafashiConstants.KEY_SCORING_MODE]
                ?.let { KhafashiScoringMode.fromWireCode(it.trim()) }
                ?: KhafashiScoringMode.COMPETITIVE
            val limit = raw[KhafashiConstants.KEY_MISTAKE_LIMIT]?.trim()?.toInt()
                ?: KhafashiConstants.DEFAULT_MISTAKE_LIMIT
            val timerSec = raw[KhafashiConstants.KEY_TURN_TIMER_SEC]?.trim()?.toInt()
                ?: KhafashiConstants.DEFAULT_TURN_TIMER_SEC
            val customRaw = raw[KhafashiConstants.KEY_CUSTOM_MISSIONS].orEmpty()
            val customList = if (customRaw.isBlank()) {
                emptyList()
            } else {
                customRaw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
            }
            KhafashiConfig(
                difficulty = diff,
                scoringMode = mode,
                mistakeLimit = limit,
                turnTimerSeconds = timerSec,
                customMissions = customList
            )
        }
    }
}

enum class KhafashiMistakeReason(
    val wireCode: String,
    val titleFa: String
) {
    PLAYER_ERROR("player_error", "اشتباه در بیان عدد یا اجرای جنگولک"),
    TIMEOUT_EXCEEDED("timeout_exceeded", "اتمام مهلت زمان نوبت");

    companion object {
        fun fromWireCode(code: String?): KhafashiMistakeReason =
            entries.firstOrNull { it.wireCode == code } ?: PLAYER_ERROR
    }
}

enum class KhafashiFinishReason(val titleFa: String) {
    ALL_MISSIONS_COMPLETED("همه مأموریت‌های جنگولک با موفقیت به پایان رسید!"),
    MISTAKE_LIMIT_REACHED("سقف خطای مجاز پر شد و بازی به پایان رسید."),
    INSUFFICIENT_ACTIVE_PLAYERS("کمتر از ۲ بازیکن فعال در اتاق باقی ماند."),
    EARLY_TERMINATION("بازی با رأی بازیکنان زودتر به پایان رسید.")
}

/**
 * یک قانون فعال روی یکی از اعداد ۱ تا ۲۰.
 */
data class KhafashiActiveRule(
    val targetNumber: Int,
    val replacementNumber: Int? = null,
    val mission: KhafashiMission? = null,
    val unlockOrder: Int,
    val isInitialSwap: Boolean,
    val isLatestVisibleRule: Boolean
)

/**
 * وضعیت بررسی اشتباه پیش از تأیید خطا یا ادامه شمارش.
 */
data class KhafashiPendingMistake(
    val accusedPlayerId: PlayerId,
    val reporterPlayerId: PlayerId?,
    val stepAtMistake: Int,
    val reason: KhafashiMistakeReason,
    val reportedAtLogicalMs: Long
)

/**
 * پاسخ دقیق مورد انتظار در یک شماره خاص از ۱ تا ۲۰ (برای نمایش در صفحه داوری).
 */
sealed interface KhafashiStepExpectation {
    val stepNumber: Int

    data class PlainNumber(override val stepNumber: Int) : KhafashiStepExpectation
    data class SwappedNumber(
        override val stepNumber: Int,
        val sayNumber: Int
    ) : KhafashiStepExpectation

    data class MissionRule(
        override val stepNumber: Int,
        val mission: KhafashiMission
    ) : KhafashiStepExpectation
}

enum class KhafashiPhase {
    INITIAL_SWAP_PREVIEW,
    COUNTING,
    NEW_RULE_REVEAL,
    MISTAKE_REVIEW,
    MATCH_FINISHED
}

/**
 * وضعیت کامل، قطعی و تغییرناپذیر (Immutable) یک مسابقه «خفاشی» (Biss 20).
 */
data class KhafashiMatchState(
    val matchId: String,
    val config: KhafashiConfig,
    val phase: KhafashiPhase,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val turnOrder: List<PlayerId>,
    val currentTurnPlayerId: PlayerId?,
    val currentStep: Int = 1,
    val swapNumberA: Int,
    val swapNumberB: Int,
    val activeRules: List<KhafashiActiveRule>,
    val remainingNumberPool: List<Int>,
    val remainingMissionPool: List<KhafashiMission>,
    val mistakesByPlayer: Map<PlayerId, Int>,
    val pendingMistake: KhafashiPendingMistake? = null,
    val completedRunsCount: Int = 0,
    val roundAttemptSeq: Int = 0,
    val turnSequenceNumber: Long = 0L,
    val turnStartedAtLogicalMs: Long? = null,
    val lastEventLogicalMs: Long = 0L,
    val standings: List<PlayerMatchStanding> = emptyList(),
    val soleLoserPlayerId: PlayerId? = null,
    val endedEarly: Boolean = false,
    val finishReason: KhafashiFinishReason? = null
) {
    val activePlayerIds: Set<PlayerId>
        get() = participants.values.filter { it.isActive }.mapTo(LinkedHashSet()) { it.playerId }

    val unlockedMissionRules: List<KhafashiActiveRule>
        get() = activeRules.filter { !it.isInitialSwap }.sortedBy { it.unlockOrder }

    val unlockedMissionsCount: Int
        get() = unlockedMissionRules.size

    val isInitialSwapVisible: Boolean
        get() = activeRules.any { it.isInitialSwap && it.isLatestVisibleRule }

    val latestVisibleRule: KhafashiActiveRule?
        get() = activeRules.lastOrNull { it.isLatestVisibleRule }

    /**
     * تعداد قوانین قدیمی‌تر که رو به پایین (مخفی برای تقویت حافظه) برگردانده شده‌اند.
     * در دور اول شمارش (هنوز مأموریتی باز نشده): ۰. پس از هر مأموریت جدید: جابه‌جایی اولیه + مأموریت‌های قبلی.
     */
    val faceDownRuleCount: Int
        get() = unlockedMissionsCount

    val winnerPlayerIds: Set<PlayerId>
        get() = standings.filter { it.rank == 1 }.mapTo(LinkedHashSet()) { it.playerId }

    fun expectedRuleForStep(step: Int): KhafashiStepExpectation {
        val missionRule = activeRules.firstOrNull { !it.isInitialSwap && it.targetNumber == step }
        if (missionRule?.mission != null) {
            return KhafashiStepExpectation.MissionRule(step, missionRule.mission)
        }
        if (step == swapNumberA) {
            return KhafashiStepExpectation.SwappedNumber(step, swapNumberB)
        }
        if (step == swapNumberB) {
            return KhafashiStepExpectation.SwappedNumber(step, swapNumberA)
        }
        return KhafashiStepExpectation.PlainNumber(step)
    }

    fun remainingTurnTimeMs(nowMs: Long): Long? {
        val limitMs = config.turnTimerMs ?: return null
        if (phase != KhafashiPhase.COUNTING) return null
        val started = turnStartedAtLogicalMs ?: return limitMs
        val elapsed = (nowMs - started).coerceAtLeast(0L)
        return (limitMs - elapsed).coerceAtLeast(0L)
    }
}
