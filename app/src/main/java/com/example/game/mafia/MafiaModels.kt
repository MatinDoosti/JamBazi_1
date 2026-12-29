package com.example.game.mafia

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object MafiaConstants {
    const val GAME_ID: String = "mafia"
    const val MIN_PLAYERS: Int = 5
    const val MAX_PLAYERS: Int = 12
    const val MIN_SNIPER_PLAYERS: Int = 7

    const val MIN_DAY_DISCUSSION_SEC: Int = 30
    const val MAX_DAY_DISCUSSION_SEC: Int = 300
    const val DEFAULT_DAY_DISCUSSION_SEC: Int = 120

    const val MIN_DAY_VOTING_SEC: Int = 15
    const val MAX_DAY_VOTING_SEC: Int = 90
    const val DEFAULT_DAY_VOTING_SEC: Int = 30

    const val MIN_DEFENSE_SEC: Int = 15
    const val MAX_DEFENSE_SEC: Int = 120
    const val DEFAULT_DEFENSE_SEC: Int = 45

    const val MIN_NIGHT_ACTIONS_SEC: Int = 15
    const val MAX_NIGHT_ACTIONS_SEC: Int = 90
    const val DEFAULT_NIGHT_ACTIONS_SEC: Int = 35

    const val MIN_DOCTOR_SELF_SAVES: Int = 0
    const val MAX_DOCTOR_SELF_SAVES: Int = 3
    const val DEFAULT_DOCTOR_SELF_SAVES: Int = 1

    const val DEFAULT_ROLE_REVEAL_GRACE_MS: Long = 45_000L
    const val DEFAULT_MORNING_REPORT_MS: Long = 12_000L

    const val POINTS_WINNING_TEAM: Int = 3
    const val POINTS_SURVIVAL_BONUS: Int = 1

    const val KEY_DAY_DISCUSSION_SEC: String = "day_discussion_sec"
    const val KEY_DAY_VOTING_SEC: String = "day_voting_sec"
    const val KEY_DEFENSE_SEC: String = "defense_sec"
    const val KEY_NIGHT_ACTIONS_SEC: String = "night_actions_sec"
    const val KEY_ENABLE_DEFENSE_PHASE: String = "enable_defense_phase"
    const val KEY_ENABLE_SNIPER: String = "enable_sniper"
    const val KEY_DOCTOR_MAX_SELF_SAVES: String = "doctor_max_self_saves"
    const val KEY_REVEAL_ELIMINATED_ROLE: String = "reveal_eliminated_role"
    const val KEY_PREVENT_CONSECUTIVE_DOCTOR_SAVE: String = "prevent_consecutive_doctor_save"
}

enum class MafiaTeam(
    val wireCode: String,
    val titleFa: String
) {
    CITIZENS("citizens", "شهروندان"),
    MAFIA("mafia", "مافیا");

    companion object {
        fun fromWireCode(code: String?): MafiaTeam =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown MafiaTeam wireCode: $code")
    }
}

enum class MafiaRole(
    val wireCode: String,
    val titleFa: String,
    val team: MafiaTeam,
    val shortSummaryFa: String
) {
    GODFATHER(
        wireCode = "godfather",
        titleFa = "پدرخوانده",
        team = MafiaTeam.MAFIA,
        shortSummaryFa = "رئیس تیم مافیا؛ در استعلام کارآگاه «شهروند» نشان داده می‌شود و در تساوی رأی شب تصمیم نهایی را می‌گیرد."
    ),
    MAFIA(
        wireCode = "mafia",
        titleFa = "مافیای ساده",
        team = MafiaTeam.MAFIA,
        shortSummaryFa = "هم‌تیمی‌های مافیا را می‌شناسد و هر شب برای حذف یک شهروند رأی می‌دهد."
    ),
    DOCTOR(
        wireCode = "doctor",
        titleFa = "دکتر",
        team = MafiaTeam.CITIZENS,
        shortSummaryFa = "هر شب یک بازیکن زنده را از شلیک مافیا نجات می‌دهد."
    ),
    DETECTIVE(
        wireCode = "detective",
        titleFa = "کارآگاه",
        team = MafiaTeam.CITIZENS,
        shortSummaryFa = "هر شب استعلام یک بازیکن زنده را به‌صورت محرمانه و رمزنگاری‌شده می‌گیرد."
    ),
    SNIPER(
        wireCode = "sniper",
        titleFa = "تک‌تیرانداز",
        team = MafiaTeam.CITIZENS,
        shortSummaryFa = "دارای یک تیر شبانه؛ اگر مافیا را بزند او حذف می‌شود، اگر به شهروند شلیک کند خودش حذف می‌شود."
    ),
    CITIZEN(
        wireCode = "citizen",
        titleFa = "شهروند ساده",
        team = MafiaTeam.CITIZENS,
        shortSummaryFa = "در گفتگو و رأی‌گیری روز برای شناسایی مافیا تلاش می‌کند و شب‌ها بسته خواب ارسال می‌کند."
    );

    val isMafiaTeam: Boolean
        get() = team == MafiaTeam.MAFIA

    /**
     * نتیجه استعلام کارآگاه: صرفاً مافیای ساده `true` است؛ پدرخوانده و شهروندان `false` برمی‌گردانند.
     */
    val appearsMafiaToDetective: Boolean
        get() = this == MAFIA

    companion object {
        fun fromWireCode(code: String?): MafiaRole =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown MafiaRole wireCode: $code")
    }
}

data class MafiaConfig(
    val dayDiscussionSeconds: Int = MafiaConstants.DEFAULT_DAY_DISCUSSION_SEC,
    val dayVotingSeconds: Int = MafiaConstants.DEFAULT_DAY_VOTING_SEC,
    val defenseSeconds: Int = MafiaConstants.DEFAULT_DEFENSE_SEC,
    val nightActionsSeconds: Int = MafiaConstants.DEFAULT_NIGHT_ACTIONS_SEC,
    val enableDefensePhase: Boolean = true,
    val enableSniper: Boolean = true,
    val doctorMaxSelfSaves: Int = MafiaConstants.DEFAULT_DOCTOR_SELF_SAVES,
    val revealEliminatedRole: Boolean = true,
    val preventConsecutiveDoctorSave: Boolean = true,
    val roleRevealGraceMs: Long = MafiaConstants.DEFAULT_ROLE_REVEAL_GRACE_MS,
    val morningReportDurationMs: Long = MafiaConstants.DEFAULT_MORNING_REPORT_MS
) {
    val dayDiscussionMs: Long get() = dayDiscussionSeconds.toLong() * 1_000L
    val dayVotingMs: Long get() = dayVotingSeconds.toLong() * 1_000L
    val defenseMs: Long get() = defenseSeconds.toLong() * 1_000L
    val nightActionsMs: Long get() = nightActionsSeconds.toLong() * 1_000L

    fun toRawConfigMap(): Map<String, String> = linkedMapOf(
        MafiaConstants.KEY_DAY_DISCUSSION_SEC to dayDiscussionSeconds.toString(),
        MafiaConstants.KEY_DAY_VOTING_SEC to dayVotingSeconds.toString(),
        MafiaConstants.KEY_DEFENSE_SEC to defenseSeconds.toString(),
        MafiaConstants.KEY_NIGHT_ACTIONS_SEC to nightActionsSeconds.toString(),
        MafiaConstants.KEY_ENABLE_DEFENSE_PHASE to enableDefensePhase.toString(),
        MafiaConstants.KEY_ENABLE_SNIPER to enableSniper.toString(),
        MafiaConstants.KEY_DOCTOR_MAX_SELF_SAVES to doctorMaxSelfSaves.toString(),
        MafiaConstants.KEY_REVEAL_ELIMINATED_ROLE to revealEliminatedRole.toString(),
        MafiaConstants.KEY_PREVENT_CONSECUTIVE_DOCTOR_SAVE to preventConsecutiveDoctorSave.toString()
    )

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in MafiaConstants.MIN_PLAYERS..MafiaConstants.MAX_PLAYERS) {
            errors += "بازی «مافیا» برای ${
                PersianDigits.formatPlayerRange(MafiaConstants.MIN_PLAYERS, MafiaConstants.MAX_PLAYERS)
            } طراحی شده است."
        }
        if (dayDiscussionSeconds !in MafiaConstants.MIN_DAY_DISCUSSION_SEC..MafiaConstants.MAX_DAY_DISCUSSION_SEC) {
            errors += "مدت گفتگوی روز باید بین ۳۰ تا ۳۰۰ ثانیه باشد."
        }
        if (dayVotingSeconds !in MafiaConstants.MIN_DAY_VOTING_SEC..MafiaConstants.MAX_DAY_VOTING_SEC) {
            errors += "مدت رأی‌گیری روز باید بین ۱۵ تا ۹۰ ثانیه باشد."
        }
        if (defenseSeconds !in MafiaConstants.MIN_DEFENSE_SEC..MafiaConstants.MAX_DEFENSE_SEC) {
            errors += "مدت دفاعیه باید بین ۱۵ تا ۱۲۰ ثانیه باشد."
        }
        if (nightActionsSeconds !in MafiaConstants.MIN_NIGHT_ACTIONS_SEC..MafiaConstants.MAX_NIGHT_ACTIONS_SEC) {
            errors += "مدت فاز شب باید بین ۱۵ تا ۹۰ ثانیه باشد."
        }
        if (doctorMaxSelfSaves !in MafiaConstants.MIN_DOCTOR_SELF_SAVES..MafiaConstants.MAX_DOCTOR_SELF_SAVES) {
            errors += "حداکثر خودنجاتی دکتر باید بین ۰ تا ۳ بار باشد."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<MafiaConfig> = runCatching {
            MafiaConfig(
                dayDiscussionSeconds = raw[MafiaConstants.KEY_DAY_DISCUSSION_SEC]?.toInt()
                    ?: MafiaConstants.DEFAULT_DAY_DISCUSSION_SEC,
                dayVotingSeconds = raw[MafiaConstants.KEY_DAY_VOTING_SEC]?.toInt()
                    ?: MafiaConstants.DEFAULT_DAY_VOTING_SEC,
                defenseSeconds = raw[MafiaConstants.KEY_DEFENSE_SEC]?.toInt()
                    ?: MafiaConstants.DEFAULT_DEFENSE_SEC,
                nightActionsSeconds = raw[MafiaConstants.KEY_NIGHT_ACTIONS_SEC]?.toInt()
                    ?: MafiaConstants.DEFAULT_NIGHT_ACTIONS_SEC,
                enableDefensePhase = raw[MafiaConstants.KEY_ENABLE_DEFENSE_PHASE]?.toBooleanStrictOrNull() ?: true,
                enableSniper = raw[MafiaConstants.KEY_ENABLE_SNIPER]?.toBooleanStrictOrNull() ?: true,
                doctorMaxSelfSaves = raw[MafiaConstants.KEY_DOCTOR_MAX_SELF_SAVES]?.toInt()
                    ?: MafiaConstants.DEFAULT_DOCTOR_SELF_SAVES,
                revealEliminatedRole = raw[MafiaConstants.KEY_REVEAL_ELIMINATED_ROLE]?.toBooleanStrictOrNull() ?: true,
                preventConsecutiveDoctorSave =
                    raw[MafiaConstants.KEY_PREVENT_CONSECUTIVE_DOCTOR_SAVE]?.toBooleanStrictOrNull() ?: true
            )
        }
    }
}

enum class MafiaPhase {
    DEALING_PENDING,
    ROLE_REVEAL,
    DAY_DISCUSSION,
    DAY_VOTING,
    DEFENSE,
    ELIMINATION_VOTE,
    NIGHT_ACTIONS,
    NIGHT_RESOLVE_PENDING,
    MORNING_REPORT,
    FINISHED
}

enum class MafiaWinnerTeam(
    val wireCode: String,
    val titleFa: String
) {
    CITIZENS("citizens", "شهروندان"),
    MAFIA("mafia", "مافیا");

    companion object {
        fun fromWireCode(code: String?): MafiaWinnerTeam =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown MafiaWinnerTeam wireCode: $code")
    }
}

enum class MafiaTerminationReason {
    CITIZENS_ELIMINATED_ALL_MAFIA,
    MAFIA_REACHED_PARITY,
    INSUFFICIENT_ACTIVE_PLAYERS,
    DEALER_UNAVAILABLE,
    EARLY_TERMINATION
}

enum class MafiaNightActionType(val wireCode: String) {
    MAFIA_VOTE_KILL("mafia_vote_kill"),
    DOCTOR_SAVE("doctor_save"),
    DETECTIVE_INSPECT("detective_inspect"),
    SNIPER_SHOOT("sniper_shoot"),
    CITIZEN_SLEEP("citizen_sleep");

    companion object {
        fun fromWireCode(code: String?): MafiaNightActionType =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown MafiaNightActionType wireCode: $code")
    }
}

/**
 * کارت نقش خصوصی بازیکن که تنها پس از رمزگشایی HPKE در حافظه RAM دستگاه خود بازیکن باز می‌شود.
 * فیلد [mafiaTeammateIds] صرفاً برای اعضای تیم مافیا پر می‌شود و برای شهروندان همیشه خالی است.
 */
data class MafiaPrivateRoleCard(
    val role: MafiaRole,
    val mafiaTeammateIds: List<PlayerId> = emptyList()
)

/**
 * گزارش محرمانه استعلام کارآگاه که با HPKE فقط برای کلید عمومی کارآگاه مهروموم می‌شود.
 */
data class MafiaPrivateDetectiveReport(
    val nightRound: Int,
    val targetPlayerId: PlayerId,
    val isMafiaResult: Boolean
)

/**
 * بسته یکنواخت عمل شب که همه بازیکنان زنده (از جمله شهروندان ساده با `CITIZEN_SLEEP`)
 * به‌صورت مهروموم‌شده با HPKE به پخش‌کننده می‌فرستند تا همتایان نتوانند نقش‌ها را حدس بزنند.
 */
data class MafiaNightActionPayload(
    val nightRound: Int,
    val actorPlayerId: PlayerId,
    val actionType: MafiaNightActionType,
    val targetPlayerId: PlayerId?
)

/**
 * محموله کانونیکال نقش‌های واقعی برای راستی‌آزمایی قطعی تعهد SHA-256 در پایان بازی.
 */
data class MafiaRevealPayload(
    val roleByPlayerId: Map<PlayerId, MafiaRole>
)

/**
 * بسته محرمانه پخش‌کننده (مهروموم‌شده با HPKE برای خودش) برای پایداری نقش‌ها و محدودیت‌های شبانه
 * بدون ذخیره هیچ متن ساده‌ای در لاگ Raft یا SQLite.
 */
data class MafiaDealerSecretBundle(
    val revealPayload: MafiaRevealPayload,
    val salt: ByteArray,
    val doctorSelfSavesUsed: Int = 0,
    val lastDoctorSaveTargetId: PlayerId? = null,
    val sniperShotUsed: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MafiaDealerSecretBundle) return false
        return revealPayload == other.revealPayload &&
            salt.contentEquals(other.salt) &&
            doctorSelfSavesUsed == other.doctorSelfSavesUsed &&
            lastDoctorSaveTargetId == other.lastDoctorSaveTargetId &&
            sniperShotUsed == other.sniperShotUsed
    }

    override fun hashCode(): Int {
        var r = revealPayload.hashCode()
        r = 31 * r + salt.contentHashCode()
        r = 31 * r + doctorSelfSavesUsed
        r = 31 * r + (lastDoctorSaveTargetId?.hashCode() ?: 0)
        r = 31 * r + sniperShotUsed.hashCode()
        return r
    }
}

data class MafiaMorningReport(
    val roundNumber: Int,
    val eliminatedPlayerIds: List<PlayerId>,
    val wasQuietNight: Boolean,
    val revealedRolesByPlayerId: Map<PlayerId, MafiaRole> = emptyMap(),
    val summaryFa: String = ""
)

data class MafiaEliminationRecord(
    val playerId: PlayerId,
    val roundNumber: Int,
    val isDayElimination: Boolean,
    val revealedRole: MafiaRole? = null,
    val eliminatedAtLogicalMs: Long
)

/**
 * وضعیت عمومی اجماعی بازی «مافیا» در لاگ Raft.
 *
 * ناوردای اکید محرمانگی:
 * - هیچ نقش مخفی بازیکن زنده یا هدف شب افشانشده در این ساختار وجود ندارد.
 * - تمامی کارت‌های نقش، اقدامات شبانه و گزارش‌های کارآگاه به‌صورت `ByteArray` مهروموم‌شده HPKE نگهداری می‌شوند.
 */
data class MafiaMatchState(
    val matchId: String,
    val config: MafiaConfig,
    val phase: MafiaPhase,
    val dayRound: Int,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val dealerPlayerId: PlayerId? = null,
    val sealedRoleCardsByPlayer: Map<PlayerId, ByteArray> = emptyMap(),
    val dealerSealedRevealEnvelope: ByteArray = ByteArray(0),
    val revealCommitmentHash: ByteArray = ByteArray(0),
    val roleRevealStartedAtLogicalMs: Long = 0L,
    val roleRevealGraceDeadlineLogicalMs: Long = 0L,
    val acknowledgedPlayers: Set<PlayerId> = emptySet(),
    val phaseStartedAtLogicalMs: Long = 0L,
    val phaseDeadlineLogicalMs: Long = 0L,
    val alivePlayerIds: Set<PlayerId> = emptySet(),
    val eliminatedHistory: List<MafiaEliminationRecord> = emptyList(),
    val discussionSkipVotes: Set<PlayerId> = emptySet(),
    val dayVotesByVoter: Map<PlayerId, PlayerId?> = emptyMap(),
    val nominatedPlayerId: PlayerId? = null,
    val defenseSpeakerPlayerId: PlayerId? = null,
    val eliminationVotesByVoter: Map<PlayerId, Boolean> = emptyMap(),
    val pendingDayEliminationPlayerId: PlayerId? = null,
    val lastDayOutcomeSummaryFa: String? = null,
    val sealedNightActionsByPlayer: Map<PlayerId, ByteArray> = emptyMap(),
    val sealedDetectiveReportsByNight: Map<Int, ByteArray> = emptyMap(),
    val lastMorningReport: MafiaMorningReport? = null,
    val morningReportsHistory: List<MafiaMorningReport> = emptyList(),
    val morningReportAckPlayers: Set<PlayerId> = emptySet(),
    val dealerUnavailable: Boolean = false,
    val finalRevealedRolesByPlayerId: Map<PlayerId, MafiaRole> = emptyMap(),
    val winnerTeam: MafiaWinnerTeam? = null,
    val terminationReason: MafiaTerminationReason? = null,
    val standings: List<PlayerMatchStanding> = emptyList(),
    val lastEventLogicalMs: Long = 0L
) {
    val activePlayerIds: Set<PlayerId>
        get() = participants.values.filter { it.isActive }.map { it.playerId }.toSet()

    val isMatchFinished: Boolean
        get() = phase == MafiaPhase.FINISHED

    val eliminatedPlayerIds: Set<PlayerId>
        get() = eliminatedHistory.mapTo(LinkedHashSet()) { it.playerId }

    fun eligibleAliveActivePlayerIds(): Set<PlayerId> =
        alivePlayerIds.filterTo(LinkedHashSet()) { it in activePlayerIds }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MafiaMatchState) return false
        if (matchId != other.matchId ||
            config != other.config ||
            phase != other.phase ||
            dayRound != other.dayRound ||
            participants != other.participants ||
            dealerPlayerId != other.dealerPlayerId ||
            !dealerSealedRevealEnvelope.contentEquals(other.dealerSealedRevealEnvelope) ||
            !revealCommitmentHash.contentEquals(other.revealCommitmentHash) ||
            roleRevealStartedAtLogicalMs != other.roleRevealStartedAtLogicalMs ||
            roleRevealGraceDeadlineLogicalMs != other.roleRevealGraceDeadlineLogicalMs ||
            acknowledgedPlayers != other.acknowledgedPlayers ||
            phaseStartedAtLogicalMs != other.phaseStartedAtLogicalMs ||
            phaseDeadlineLogicalMs != other.phaseDeadlineLogicalMs ||
            alivePlayerIds != other.alivePlayerIds ||
            eliminatedHistory != other.eliminatedHistory ||
            discussionSkipVotes != other.discussionSkipVotes ||
            dayVotesByVoter != other.dayVotesByVoter ||
            nominatedPlayerId != other.nominatedPlayerId ||
            defenseSpeakerPlayerId != other.defenseSpeakerPlayerId ||
            eliminationVotesByVoter != other.eliminationVotesByVoter ||
            pendingDayEliminationPlayerId != other.pendingDayEliminationPlayerId ||
            lastDayOutcomeSummaryFa != other.lastDayOutcomeSummaryFa ||
            lastMorningReport != other.lastMorningReport ||
            morningReportsHistory != other.morningReportsHistory ||
            morningReportAckPlayers != other.morningReportAckPlayers ||
            dealerUnavailable != other.dealerUnavailable ||
            finalRevealedRolesByPlayerId != other.finalRevealedRolesByPlayerId ||
            winnerTeam != other.winnerTeam ||
            terminationReason != other.terminationReason ||
            standings != other.standings ||
            lastEventLogicalMs != other.lastEventLogicalMs
        ) return false
        if (!byteMapEquals(sealedRoleCardsByPlayer, other.sealedRoleCardsByPlayer)) return false
        if (!byteMapEquals(sealedNightActionsByPlayer, other.sealedNightActionsByPlayer)) return false
        if (!intByteMapEquals(sealedDetectiveReportsByNight, other.sealedDetectiveReportsByNight)) return false
        return true
    }

    override fun hashCode(): Int {
        var r = matchId.hashCode()
        r = 31 * r + phase.hashCode()
        r = 31 * r + dayRound
        r = 31 * r + alivePlayerIds.hashCode()
        r = 31 * r + eliminatedHistory.hashCode()
        r = 31 * r + morningReportAckPlayers.hashCode()
        r = 31 * r + (winnerTeam?.hashCode() ?: 0)
        return r
    }

    private fun byteMapEquals(a: Map<PlayerId, ByteArray>, b: Map<PlayerId, ByteArray>): Boolean {
        if (a.size != b.size) return false
        for ((k, v) in a) {
            val ov = b[k] ?: return false
            if (!v.contentEquals(ov)) return false
        }
        return true
    }

    private fun intByteMapEquals(a: Map<Int, ByteArray>, b: Map<Int, ByteArray>): Boolean {
        if (a.size != b.size) return false
        for ((k, v) in a) {
            val ov = b[k] ?: return false
            if (!v.contentEquals(ov)) return false
        }
        return true
    }
}

sealed interface MafiaCommand {
    data class CommitSealedRoleDeal(
        val dealerPlayerId: PlayerId,
        val sealedRoleCardsByPlayer: Map<PlayerId, ByteArray>,
        val dealerSealedRevealEnvelope: ByteArray,
        val revealCommitmentHash: ByteArray,
        val nowLogicalMs: Long
    ) : MafiaCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitSealedRoleDeal) return false
            if (dealerPlayerId != other.dealerPlayerId ||
                !dealerSealedRevealEnvelope.contentEquals(other.dealerSealedRevealEnvelope) ||
                !revealCommitmentHash.contentEquals(other.revealCommitmentHash) ||
                nowLogicalMs != other.nowLogicalMs ||
                sealedRoleCardsByPlayer.size != other.sealedRoleCardsByPlayer.size
            ) return false
            for ((k, v) in sealedRoleCardsByPlayer) {
                val ov = other.sealedRoleCardsByPlayer[k] ?: return false
                if (!v.contentEquals(ov)) return false
            }
            return true
        }

        override fun hashCode(): Int {
            var r = dealerPlayerId.hashCode()
            r = 31 * r + revealCommitmentHash.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class AcknowledgeRoleSeen(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class ExpireRoleRevealGrace(
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class AdvanceDiscussion(
        val actorPlayerId: PlayerId,
        val dayRound: Int,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class ExpireDiscussionTimer(
        val dayRound: Int,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class CastDayVote(
        val voterPlayerId: PlayerId,
        val dayRound: Int,
        val targetPlayerId: PlayerId?,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class FinalizeDayVoting(
        val dayRound: Int,
        val forceOnTimeout: Boolean,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class FinishDefense(
        val actorPlayerId: PlayerId,
        val dayRound: Int,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class CastEliminationVote(
        val voterPlayerId: PlayerId,
        val dayRound: Int,
        val approveElimination: Boolean,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class FinalizeEliminationVote(
        val dayRound: Int,
        val forceOnTimeout: Boolean,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class CommitDayEliminationResult(
        val dayRound: Int,
        val eliminatedPlayerId: PlayerId,
        val revealedRole: MafiaRole? = null,
        val finalRevealPayload: MafiaRevealPayload? = null,
        val salt: ByteArray? = null,
        val nowLogicalMs: Long
    ) : MafiaCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitDayEliminationResult) return false
            val saltEq = if (salt == null && other.salt == null) true
            else if (salt != null && other.salt != null) salt.contentEquals(other.salt)
            else false
            return dayRound == other.dayRound &&
                eliminatedPlayerId == other.eliminatedPlayerId &&
                revealedRole == other.revealedRole &&
                finalRevealPayload == other.finalRevealPayload &&
                saltEq &&
                nowLogicalMs == other.nowLogicalMs
        }

        override fun hashCode(): Int {
            var r = dayRound
            r = 31 * r + eliminatedPlayerId.hashCode()
            r = 31 * r + (revealedRole?.hashCode() ?: 0)
            r = 31 * r + (salt?.contentHashCode() ?: 0)
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class SubmitSealedNightAction(
        val actorPlayerId: PlayerId,
        val nightRound: Int,
        val sealedActionPayload: ByteArray,
        val nowLogicalMs: Long
    ) : MafiaCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is SubmitSealedNightAction) return false
            return actorPlayerId == other.actorPlayerId &&
                nightRound == other.nightRound &&
                sealedActionPayload.contentEquals(other.sealedActionPayload) &&
                nowLogicalMs == other.nowLogicalMs
        }

        override fun hashCode(): Int {
            var r = actorPlayerId.hashCode()
            r = 31 * r + nightRound
            r = 31 * r + sealedActionPayload.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class ExpireNightActionsTimer(
        val nightRound: Int,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class CommitNightResolution(
        val nightRound: Int,
        val morningReport: MafiaMorningReport,
        val sealedDetectiveReport: ByteArray? = null,
        val updatedDealerSealedEnvelope: ByteArray? = null,
        val finalRevealPayload: MafiaRevealPayload? = null,
        val salt: ByteArray? = null,
        val nowLogicalMs: Long
    ) : MafiaCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitNightResolution) return false
            val detEq = optBytesEq(sealedDetectiveReport, other.sealedDetectiveReport)
            val envEq = optBytesEq(updatedDealerSealedEnvelope, other.updatedDealerSealedEnvelope)
            val saltEq = optBytesEq(salt, other.salt)
            return nightRound == other.nightRound &&
                morningReport == other.morningReport &&
                detEq && envEq &&
                finalRevealPayload == other.finalRevealPayload &&
                saltEq &&
                nowLogicalMs == other.nowLogicalMs
        }

        override fun hashCode(): Int {
            var r = nightRound
            r = 31 * r + morningReport.hashCode()
            r = 31 * r + (sealedDetectiveReport?.contentHashCode() ?: 0)
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }

        private fun optBytesEq(a: ByteArray?, b: ByteArray?): Boolean =
            if (a == null && b == null) true
            else if (a != null && b != null) a.contentEquals(b)
            else false
    }

    data class AdvanceAfterMorningReport(
        val actorPlayerId: PlayerId,
        val roundNumber: Int,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class ExpireMorningReportTimer(
        val roundNumber: Int,
        val nowLogicalMs: Long
    ) : MafiaCommand

    data class CancelDealerUnavailable(
        val nowLogicalMs: Long
    ) : MafiaCommand
}
