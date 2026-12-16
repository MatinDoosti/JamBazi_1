package com.example.governance

import com.example.raft.model.ActionId
import com.example.raft.model.RaftNodeId

/**
 * شناسه پایدار بازیکن در لایه حاکمیت اتاق (مستقل از شناسه گره فنی یا آدرس شبکه).
 */
@JvmInline
value class PlayerId(val value: String) {
    init {
        require(value.isNotBlank()) { "PlayerId must not be blank" }
    }
}

/**
 * شناسه یکتای اتاق بازی.
 */
@JvmInline
value class RoomId(val value: String) {
    init {
        require(value.isNotBlank()) { "RoomId must not be blank" }
    }
}

/**
 * دو حالت مصوب حاکمیت اتاق مطابق معماری فاز ۰ (`docs/ARCHITECTURE.md` §3.1):
 * - [HOSTLESS_READY_LOCK] (حالت الف): بدون میزبان انسانی؛ با قفل آمادگی (Ready-Lock).
 * - [PLAYER_HOST] (حالت ب): میزبان بازیکن جدا از هماهنگ‌کننده فنی Raft، با ارتقای قطعی در صورت خروج دائمی.
 */
enum class RoomGovernanceMode {
    HOSTLESS_READY_LOCK,
    PLAYER_HOST
}

enum class RoomPhase {
    UNINITIALIZED,
    LOBBY,
    IN_MATCH,
    CLOSED
}

enum class ReadyLockState {
    UNLOCKED,
    LOCKED
}

enum class ParticipantStatus {
    ACTIVE,
    DISCONNECTED,
    LEFT,
    KICKED
}

/**
 * شرکت‌کننده ثبت‌شده در اتاق.
 * [joinOrder] ترتیب قطعی پیوستن برای ارتقای میزبان در حالت ب است (`min(joinOrder)`، شکست تساوی با `min(playerId)`).
 */
data class RoomParticipant(
    val playerId: PlayerId,
    val nodeId: RaftNodeId,
    val displayName: String,
    val joinOrder: Long,
    val status: ParticipantStatus,
    val isReady: Boolean = false
) {
    val isActive: Boolean
        get() = status == ParticipantStatus.ACTIVE

    val occupiesSeat: Boolean
        get() = status == ParticipantStatus.ACTIVE || status == ParticipantStatus.DISCONNECTED
}

/**
 * تنظیمات لابی اتاق (محدود به سقف مصوب ۱۲ بازیکن).
 */
data class LobbySettings(
    val selectedGameId: String,
    val maxPlayers: Int = RoomGovernanceConstants.MAX_ROOM_PLAYERS,
    val minPlayersToStart: Int = RoomGovernanceConstants.MIN_ROOM_PLAYERS,
    val customOptions: Map<String, String> = emptyMap()
) {
    init {
        require(selectedGameId.isNotBlank()) { "selectedGameId must not be blank" }
        require(maxPlayers in RoomGovernanceConstants.MIN_ROOM_PLAYERS..RoomGovernanceConstants.MAX_ROOM_PLAYERS) {
            "maxPlayers must be in ${RoomGovernanceConstants.MIN_ROOM_PLAYERS}..${RoomGovernanceConstants.MAX_ROOM_PLAYERS}, got $maxPlayers"
        }
        require(minPlayersToStart in RoomGovernanceConstants.MIN_ROOM_PLAYERS..maxPlayers) {
            "minPlayersToStart ($minPlayersToStart) must be in ${RoomGovernanceConstants.MIN_ROOM_PLAYERS}..$maxPlayers"
        }
    }
}

enum class VoteResolution {
    OPEN,
    PASSED_EARLY_TERMINATION,
    FAILED_REJECTED,
    EXPIRED_TIMEOUT,
    CANCELLED_NO_MATCH
}

/**
 * وضعیت رأی‌گیری پایان زودهنگام مسابقه (`docs/ARCHITECTURE.md` §3.2):
 * - اکثریت قاطع: `yesVotes >= floor(E / 2) + 1` با `E = |eligibleVoters|`
 * - مهلت رأی‌گیری: ۲۰ ثانیه (بر حسب ساعت منطقی تعهدشده)
 * - دوره انتظار (cooldown) پس از شکست/انقضا: ۳۰ ثانیه
 */
data class EarlyTerminationVoteState(
    val voteId: String,
    val proposedBy: PlayerId,
    val startedAtLogicalMs: Long,
    val expiresAtLogicalMs: Long,
    val eligibleVoters: Set<PlayerId>,
    val votes: Map<PlayerId, Boolean>,
    val resolution: VoteResolution = VoteResolution.OPEN
) {
    val electorateSize: Int
        get() = eligibleVoters.size

    val requiredYesVotes: Int
        get() = if (eligibleVoters.isEmpty()) Int.MAX_VALUE else (eligibleVoters.size / 2) + 1

    val yesVotesCount: Int
        get() = votes.entries.count { (voter, approve) -> voter in eligibleVoters && approve }

    val noVotesCount: Int
        get() = votes.entries.count { (voter, approve) -> voter in eligibleVoters && !approve }

    val undecidedCount: Int
        get() = eligibleVoters.count { it !in votes }

    val isOpen: Boolean
        get() = resolution == VoteResolution.OPEN
}

/**
 * وضعیت کامل و غیرقابل‌تغییر حاکمیت اتاق که صرفاً از روی مدخل‌های تعهدشده لاگ Raft ساخته می‌شود.
 * توجه: [humanHostPlayerId] کاملاً از رهبر فنی Raft جدا است و رهبر فنی در این وضعیت ذخیره نمی‌شود.
 */
data class RoomState(
    val roomId: RoomId? = null,
    val mode: RoomGovernanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
    val phase: RoomPhase = RoomPhase.UNINITIALIZED,
    val settings: LobbySettings? = null,
    val humanHostPlayerId: PlayerId? = null,
    val participants: Map<PlayerId, RoomParticipant> = emptyMap(),
    val nextJoinOrder: Long = 1L,
    val readyLockState: ReadyLockState = ReadyLockState.UNLOCKED,
    val settingsVersion: Long = 0L,
    val activeVote: EarlyTerminationVoteState? = null,
    val lastCompletedVote: EarlyTerminationVoteState? = null,
    val nextEarlyTerminationAllowedAtMs: Long = Long.MIN_VALUE,
    val completedMatchCount: Int = 0
) {
    val activeParticipants: List<RoomParticipant>
        get() = participants.values
            .filter { it.isActive }
            .sortedWith(compareBy<RoomParticipant>({ it.joinOrder }, { it.playerId.value }))

    val seatedParticipants: List<RoomParticipant>
        get() = participants.values
            .filter { it.occupiesSeat }
            .sortedWith(compareBy<RoomParticipant>({ it.joinOrder }, { it.playerId.value }))
}

sealed interface GovernanceTransitionOutcome {
    data class Applied(val summary: String) : GovernanceTransitionOutcome
    data class Rejected(val reason: String) : GovernanceTransitionOutcome
}

data class GovernanceTransitionRecord(
    val logIndex: Long,
    val term: Long,
    val actionId: ActionId,
    val command: RoomGovernanceCommand,
    val outcome: GovernanceTransitionOutcome
)

object RoomGovernanceConstants {
    const val MIN_ROOM_PLAYERS: Int = 2
    const val MAX_ROOM_PLAYERS: Int = 12
    const val EARLY_TERMINATION_VOTE_DURATION_MS: Long = 20_000L
    const val EARLY_TERMINATION_COOLDOWN_MS: Long = 30_000L
}
