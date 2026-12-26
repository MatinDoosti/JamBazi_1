package com.example.game.football

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

/**
 * ثابت‌های رسمی بازی #۱۹: «فوتبال انگشتی» (Flick Football / Soccer Caps).
 */
object FootballConstants {
    const val GAME_ID: String = "football"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 2

    const val KEY_VARIANT: String = "variant"
    const val KEY_FORMATION_P1: String = "formation_p1"
    const val KEY_FORMATION_P2: String = "formation_p2"
    const val KEY_COLOR_P1: String = "color_p1"
    const val KEY_COLOR_P2: String = "color_p2"

    // Logical pitch coordinates (portrait vertical stadium pitch)
    const val PITCH_WIDTH: Int = 1000
    const val PITCH_HEIGHT: Int = 1520
    const val GOAL_WIDTH: Int = 340
    const val GOAL_DEPTH: Int = 84
    const val GOAL_LEFT: Int = (PITCH_WIDTH - GOAL_WIDTH) / 2   // 330
    const val GOAL_RIGHT: Int = (PITCH_WIDTH + GOAL_WIDTH) / 2  // 670
    const val TOP_GOAL_LINE: Int = 0
    const val BOTTOM_GOAL_LINE: Int = PITCH_HEIGHT              // 1520
    const val HALF_HEIGHT: Int = PITCH_HEIGHT / 2               // 760
    const val CENTER_X: Int = PITCH_WIDTH / 2                   // 500
    const val CENTER_Y: Int = HALF_HEIGHT                       // 760
    const val CENTER_CIRCLE_RADIUS: Int = 140
    const val CORNER_BEVEL: Int = 72
    const val GOALPOST_RADIUS: Int = 16

    // Bodies (logical units)
    const val CAP_RADIUS: Int = 44
    const val BALL_RADIUS: Int = 27
    const val CAP_MASS: Long = 10L
    const val BALL_MASS: Long = 3L

    // Fixed-point deterministic math scale: 1 logical unit = 1000 fixed units
    const val FP_SCALE: Long = 1000L
    const val SHOT_QUANT_SCALE: Int = 10
    const val FP_PER_SHOT_QUANT: Long = FP_SCALE / SHOT_QUANT_SCALE // 100L

    const val FIXED_DT_HZ: Int = 60
    const val FIXED_DT_FLOAT: Float = 1f / 60f
    const val SUB_STEPS_PER_TICK: Int = 3
    const val MAX_SIM_TICKS: Int = 480
    const val POST_GOAL_COAST_TICKS: Int = 30

    const val MAX_SHOT_SPEED: Int = 1180                       // logical units/sec
    const val MAX_SHOT_QUANT: Int = MAX_SHOT_SPEED * SHOT_QUANT_SCALE // 11800
    const val MIN_SHOT_QUANT: Int = 450                        // 45.0 logical units/sec
    const val MAX_BODY_SPEED: Long = 1900L * FP_SCALE          // prevents tunneling even on cap→ball spike
    const val SLEEP_SPEED_FP: Long = 14L * FP_SCALE            // clean sleep stop threshold
    const val TIMED_MATCH_DURATION_MS: Long = 120_000L         // 2 minutes
    const val MAX_DRAG_PULL_LOGICAL: Float = 190f
    const val MIN_DRAG_CANCEL_LOGICAL: Float = 18f

    const val KICKOFF_FOUL_BANNER_FA: String = "خطا! گل مستقیم از ضربه شروع حساب نمی‌شود"
    const val GOAL_BANNER_FA: String = "گُـــل!! ⚽🔥"
}

/**
 * ۴ گونه رسمی بازی «فوتبال انگشتی».
 */
enum class FootballVariant(
    val wireCode: String,
    val titleFa: String,
    val subtitleFa: String,
    val capsPerTeam: Int,
    val targetGoals: Int,
    val matchDurationMs: Long?,
    val isIcePitch: Boolean
) {
    CLASSIC_2_GOALS(
        wireCode = "CLASSIC_2",
        titleFa = "کلاسیک",
        subtitleFa = "۴ مهره • تا ۲ گل",
        capsPerTeam = 4,
        targetGoals = 2,
        matchDurationMs = null,
        isIcePitch = false
    ),
    PRO_3_GOALS(
        wireCode = "PRO_3",
        titleFa = "حرفه‌ای",
        subtitleFa = "۵ مهره • تا ۳ گل",
        capsPerTeam = 5,
        targetGoals = 3,
        matchDurationMs = null,
        isIcePitch = false
    ),
    TIMED_2_MIN(
        wireCode = "TIMED_2MIN",
        titleFa = "مسابقه ۲ دقیقه‌ای",
        subtitleFa = "۴ مهره • گل طلایی",
        capsPerTeam = 4,
        targetGoals = Int.MAX_VALUE,
        matchDurationMs = FootballConstants.TIMED_MATCH_DURATION_MS,
        isIcePitch = false
    ),
    ICE_PITCH(
        wireCode = "ICE_PITCH",
        titleFa = "زمین یخی",
        subtitleFa = "۴ مهره • لیز و سریع",
        capsPerTeam = 4,
        targetGoals = 2,
        matchDurationMs = null,
        isIcePitch = true
    );

    companion object {
        fun fromWireCode(code: String?): FootballVariant =
            entries.firstOrNull { it.wireCode.equals(code?.trim(), ignoreCase = true) }
                ?: CLASSIC_2_GOALS
    }
}

/**
 * ۳ آرایش تاکتیکی انتخاب‌شدنی برای مهره‌های هر تیم.
 */
enum class FootballFormation(
    val wireCode: String,
    val titleFa: String,
    val subtitleFa: String
) {
    BALANCED(
        wireCode = "BALANCED",
        titleFa = "متعادل ۱-۲-۱",
        subtitleFa = "توازن حمله و دفاع"
    ),
    ATTACK(
        wireCode = "ATTACK",
        titleFa = "تهاجمی ۱-۱-۲",
        subtitleFa = "فشار بالا روی دروازه"
    ),
    DEFENSE(
        wireCode = "DEFENSE",
        titleFa = "دفاعی ۲-۱-۱",
        subtitleFa = "دیوار مستحکم دفاعی"
    );

    companion object {
        fun fromWireCode(code: String?): FootballFormation =
            entries.firstOrNull { it.wireCode.equals(code?.trim(), ignoreCase = true) }
                ?: BALANCED
    }
}

/**
 * رنگ پیراهن/مهره تیم‌ها.
 */
enum class FootballTeamColor(
    val wireCode: String,
    val titleFa: String,
    val primaryArgb: Long,
    val highlightArgb: Long,
    val deepArgb: Long
) {
    BLUE(
        wireCode = "BLUE",
        titleFa = "آبی",
        primaryArgb = 0xFF2563EBL,
        highlightArgb = 0xFF60A5FAL,
        deepArgb = 0xFF1E3A8AL
    ),
    RED(
        wireCode = "RED",
        titleFa = "قرمز",
        primaryArgb = 0xFFDC2626L,
        highlightArgb = 0xFFF87171L,
        deepArgb = 0xFF7F1D1DL
    ),
    GREEN(
        wireCode = "GREEN",
        titleFa = "سبز",
        primaryArgb = 0xFF059669L,
        highlightArgb = 0xFF34D399L,
        deepArgb = 0xFF064E3BL
    ),
    GOLD(
        wireCode = "GOLD",
        titleFa = "طلایی",
        primaryArgb = 0xFFD97706L,
        highlightArgb = 0xFFFCD34DL,
        deepArgb = 0xFF78350FL
    );

    companion object {
        fun fromWireCode(code: String?): FootballTeamColor? =
            entries.firstOrNull { it.wireCode.equals(code?.trim(), ignoreCase = true) }

        fun pickDistinctOpponent(primary: FootballTeamColor): FootballTeamColor = when (primary) {
            BLUE -> RED
            RED -> BLUE
            GREEN -> RED
            GOLD -> BLUE
        }
    }
}

/**
 * تنظیمات قابل ذخیره و انتقال در اتاق و حالت‌های آفلاین.
 */
data class FootballRulesConfig(
    val variant: FootballVariant = FootballVariant.CLASSIC_2_GOALS,
    val playerOneFormation: FootballFormation = FootballFormation.BALANCED,
    val playerTwoFormation: FootballFormation = FootballFormation.BALANCED,
    val playerOneColor: FootballTeamColor = FootballTeamColor.BLUE,
    val playerTwoColor: FootballTeamColor = FootballTeamColor.RED
) {
    val resolvedPlayerTwoColor: FootballTeamColor
        get() = if (playerTwoColor == playerOneColor) {
            FootballTeamColor.pickDistinctOpponent(playerOneColor)
        } else {
            playerTwoColor
        }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        FootballConstants.KEY_VARIANT to variant.wireCode,
        FootballConstants.KEY_FORMATION_P1 to playerOneFormation.wireCode,
        FootballConstants.KEY_FORMATION_P2 to playerTwoFormation.wireCode,
        FootballConstants.KEY_COLOR_P1 to playerOneColor.wireCode,
        FootballConstants.KEY_COLOR_P2 to resolvedPlayerTwoColor.wireCode
    )

    fun validate(playerCount: Int): ConfigValidationResult {
        if (playerCount != FootballConstants.MIN_PLAYERS) {
            return ConfigValidationResult.Invalid(
                listOf("فوتبال انگشتی فقط برای ۲ بازیکن (${PersianDigits.format(2)} نفر) طراحی شده است.")
            )
        }
        return ConfigValidationResult.Valid
    }

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<FootballRulesConfig> = runCatching {
            val variant = FootballVariant.fromWireCode(raw[FootballConstants.KEY_VARIANT])
            val f1 = FootballFormation.fromWireCode(raw[FootballConstants.KEY_FORMATION_P1])
            val f2 = FootballFormation.fromWireCode(raw[FootballConstants.KEY_FORMATION_P2])
            val c1 = FootballTeamColor.fromWireCode(raw[FootballConstants.KEY_COLOR_P1]) ?: FootballTeamColor.BLUE
            val c2Raw = FootballTeamColor.fromWireCode(raw[FootballConstants.KEY_COLOR_P2]) ?: FootballTeamColor.RED
            val c2 = if (c2Raw == c1) FootballTeamColor.pickDistinctOpponent(c1) else c2Raw
            FootballRulesConfig(
                variant = variant,
                playerOneFormation = f1,
                playerTwoFormation = f2,
                playerOneColor = c1,
                playerTwoColor = c2
            )
        }
    }
}

/**
 * شناسه دو تیم زمین. تیم ۰ (پایین) به سمت بالا شوت می‌زند؛ تیم ۱ (بالا) به سمت پایین.
 */
enum class FootballTeam(val index: Int) {
    BOTTOM_ONE(0),
    TOP_TWO(1);

    fun opponent(): FootballTeam = if (this == BOTTOM_ONE) TOP_TWO else BOTTOM_ONE
}

/**
 * وضعیت قطعی یک جسم صلب دایره‌ای با مختصات Fixed-Point (Long، ضریب ۱۰۰۰).
 */
data class FootballBodyState(
    val id: Int,
    val team: FootballTeam?, // null = soccer ball
    val jerseyNumber: Int,   // 1..5 for caps, 0 for ball
    val xFp: Long,
    val yFp: Long,
    val vxFp: Long = 0L,
    val vyFp: Long = 0L,
    val radiusFp: Long,
    val mass: Long,
    val spinMillirad: Long = 0L
) {
    val isBall: Boolean get() = team == null
    val x: Float get() = xFp.toFloat() / FootballConstants.FP_SCALE
    val y: Float get() = yFp.toFloat() / FootballConstants.FP_SCALE
    val vx: Float get() = vxFp.toFloat() / FootballConstants.FP_SCALE
    val vy: Float get() = vyFp.toFloat() / FootballConstants.FP_SCALE
    val radius: Float get() = radiusFp.toFloat() / FootballConstants.FP_SCALE
    val spinRad: Float get() = spinMillirad.toFloat() / 1000f
}

/**
 * وضعیت کامل دنیای فیزیکی فوتبال انگشتی.
 * شامل تمامی مهره‌ها (۰..capsPerTeam-1 برای تیم پایین، capsPerTeam..2*capsPerTeam-1 برای تیم بالا) + توپ.
 */
data class FootballPhysicsWorld(
    val caps: List<FootballBodyState>,
    val ball: FootballBodyState,
    val isIcePitch: Boolean
) {
    fun capsOfTeam(team: FootballTeam): List<FootballBodyState> =
        caps.filter { it.team == team }

    fun capAt(capIndex: Int): FootballBodyState? = caps.getOrNull(capIndex)

    fun allStopped(): Boolean {
        val thresholdSq = FootballConstants.SLEEP_SPEED_FP * FootballConstants.SLEEP_SPEED_FP
        if (ball.vxFp * ball.vxFp + ball.vyFp * ball.vyFp > thresholdSq) return false
        return caps.all { c -> c.vxFp * c.vxFp + c.vyFp * c.vyFp <= thresholdSq }
    }
}

enum class FootballCollisionKind {
    CAP_BALL,
    CAP_CAP,
    WALL_BOUNCE,
    GOALPOST_CLANG,
    NET_ABSORB
}

data class FootballCollisionEvent(
    val kind: FootballCollisionKind,
    val x: Float,
    val y: Float,
    val intensity: Float // 0..1 normalized
)

enum class FootballShotOutcome {
    NORMAL_STOP,
    GOAL_P1,
    GOAL_P2,
    KICKOFF_FOUL
}

data class FootballSimStepResult(
    val world: FootballPhysicsWorld,
    val goalScoredBy: FootballTeam?, // team that scored (null if none)
    val collisions: List<FootballCollisionEvent>,
    val allStopped: Boolean
)

data class FootballSimulationResult(
    val finalWorld: FootballPhysicsWorld,
    val outcome: FootballShotOutcome,
    val goalScoredBy: FootballTeam?,
    val isKickoffFoul: Boolean,
    val ticksElapsed: Int,
    val goalOnTick: Int?,
    val hitGoalpost: Boolean,
    val hitWall: Boolean,
    val capTouchedBall: Boolean
)

enum class FootballPhase {
    PLAYING,
    MATCH_FINISHED
}

enum class FootballFinishReason {
    GOAL_TARGET_REACHED,
    TIME_UP,
    GOLDEN_GOAL,
    RESIGNATION
}

/**
 * اطلاعات آخرین ضربه برای بازپخش قطعی و ۶۰ فریم بر ثانیه در رابط کاربری (بدون ارسال فریم‌ها روی شبکه!).
 */
data class FootballShotEvent(
    val shotSequence: Long,
    val shooterPlayerId: PlayerId,
    val shooterTeam: FootballTeam,
    val capIndex: Int,
    val quantizedVx: Int,
    val quantizedVy: Int,
    val preShotWorld: FootballPhysicsWorld,
    val outcome: FootballShotOutcome,
    val goalScoredBy: FootballTeam?,
    val isKickoffFoul: Boolean,
    val messageFa: String?,
    val logicalMs: Long
)

/**
 * وضعیت کامل و قطعی یک مسابقه «فوتبال انگشتی».
 */
data class FootballMatchState(
    val participants: List<GameParticipantSnapshot>,
    val config: FootballRulesConfig,
    val phase: FootballPhase,
    val playerOneId: PlayerId,
    val playerTwoId: PlayerId,
    val activeTeam: FootballTeam,
    val scoreP1: Int = 0,
    val scoreP2: Int = 0,
    val isKickoffTurn: Boolean = true,
    val isGoldenGoal: Boolean = false,
    val remainingClockMs: Long? = null,
    val world: FootballPhysicsWorld,
    val winnerTeam: FootballTeam? = null,
    val finishReason: FootballFinishReason? = null,
    val lastShotEvent: FootballShotEvent? = null,
    val statusNoticeFa: String? = null,
    val turnNumber: Int = 1,
    val sequenceNumber: Long = 0L,
    val lastEventLogicalMs: Long = 0L
) {
    val activePlayerId: PlayerId
        get() = playerIdOf(activeTeam)

    val winnerPlayerId: PlayerId?
        get() = winnerTeam?.let(::playerIdOf)

    fun playerIdOf(team: FootballTeam): PlayerId =
        if (team == FootballTeam.BOTTOM_ONE) playerOneId else playerTwoId

    fun teamOf(playerId: PlayerId): FootballTeam? = when (playerId) {
        playerOneId -> FootballTeam.BOTTOM_ONE
        playerTwoId -> FootballTeam.TOP_TWO
        else -> null
    }

    fun opponentOf(playerId: PlayerId): PlayerId? = when (playerId) {
        playerOneId -> playerTwoId
        playerTwoId -> playerOneId
        else -> null
    }

    fun isParticipant(playerId: PlayerId): Boolean =
        playerId == playerOneId || playerId == playerTwoId

    fun displayNameOf(team: FootballTeam): String {
        val pid = playerIdOf(team)
        return participants.firstOrNull { it.playerId == pid }?.displayName
            ?: if (team == FootballTeam.BOTTOM_ONE) "بازیکن ۱" else "بازیکن ۲"
    }

    fun colorOf(team: FootballTeam): FootballTeamColor =
        if (team == FootballTeam.BOTTOM_ONE) config.playerOneColor else config.resolvedPlayerTwoColor

    fun scoreOf(team: FootballTeam): Int =
        if (team == FootballTeam.BOTTOM_ONE) scoreP1 else scoreP2

    fun validCapIndicesFor(team: FootballTeam): IntRange {
        val perTeam = config.variant.capsPerTeam
        return if (team == FootballTeam.BOTTOM_ONE) {
            0 until perTeam
        } else {
            perTeam until (perTeam * 2)
        }
    }

    val standings: List<PlayerMatchStanding>
        get() {
            val p1Rank: Int
            val p2Rank: Int
            when (winnerTeam) {
                FootballTeam.BOTTOM_ONE -> {
                    p1Rank = 1
                    p2Rank = 2
                }
                FootballTeam.TOP_TWO -> {
                    p1Rank = 2
                    p2Rank = 1
                }
                null -> {
                    p1Rank = 1
                    p2Rank = 1
                }
            }
            return listOf(
                PlayerMatchStanding(playerOneId, scoreP1, p1Rank),
                PlayerMatchStanding(playerTwoId, scoreP2, p2Rank)
            ).sortedWith(compareBy<PlayerMatchStanding> { it.rank }.thenByDescending { it.totalScore })
        }
}
