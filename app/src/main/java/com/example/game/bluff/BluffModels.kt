package com.example.game.bluff

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

/**
 * ثابت‌های رسمی بازی #۲۰: «بلوف» (Bluff / Cheat / I Doubt It).
 */
object BluffConstants {
    const val GAME_ID: String = "bluff"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 6
    const val DEFAULT_TOTAL_PLAYERS: Int = 4
    const val MIN_BATCH_SIZE: Int = 1
    const val MAX_BATCH_SIZE: Int = 4
    const val KEY_VARIANT: String = "variant"
}

/**
 * گونه‌های ۳گانه بازی «بلوف».
 */
enum class BluffVariant(
    val wireCode: String,
    val titleFa: String,
    val titleEn: String,
    val subtitleFa: String,
    val isAscending: Boolean,
    val usesFast32Deck: Boolean,
    val allowsPass: Boolean
) {
    CLASSIC_IRANIAN(
        wireCode = "classic",
        titleFa = "کلاسیک ایرانی",
        titleEn = "Classic Iranian",
        subtitleFa = "شروع با هر رتبه، ادامه هم‌رتبه، پاس یا بلوف!",
        isAscending = false,
        usesFast32Deck = false,
        allowsPass = true
    ),
    ASCENDING_SEQUENCE(
        wireCode = "ascending",
        titleFa = "صعودی پشت‌سرهم",
        titleEn = "Ascending Sequence",
        subtitleFa = "ادعای نوبتی از آس تا شاه (A → 2 → ... → K)",
        isAscending = true,
        usesFast32Deck = false,
        allowsPass = false
    ),
    FAST_32_DECK(
        wireCode = "fast_32",
        titleFa = "سریع ۳۲ کارتی",
        titleEn = "Fast 32-Card",
        subtitleFa = "کارت‌های ۷ تا آس با قوانین کلاسیک ایرانی",
        isAscending = false,
        usesFast32Deck = true,
        allowsPass = true
    );

    companion object {
        fun fromWireCode(code: String?): BluffVariant =
            entries.firstOrNull { it.wireCode == code } ?: CLASSIC_IRANIAN

        fun fromOrdinalSafe(ordinal: Int): BluffVariant =
            entries.getOrNull(ordinal) ?: CLASSIC_IRANIAN
    }
}

/**
 * تنظیمات قابل انتخاب برای بازی «بلوف».
 */
data class BluffRulesConfig(
    val variant: BluffVariant = BluffVariant.CLASSIC_IRANIAN
) {
    fun toRawConfigMap(): Map<String, String> = mapOf(
        BluffConstants.KEY_VARIANT to variant.wireCode
    )

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in BluffConstants.MIN_PLAYERS..BluffConstants.MAX_PLAYERS) {
            errors += "بازی بلوف برای ۲ تا ۶ بازیکن طراحی شده است."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<BluffRulesConfig> = runCatching {
            BluffRulesConfig(
                variant = BluffVariant.fromWireCode(raw[BluffConstants.KEY_VARIANT])
            )
        }
    }
}

/**
 * فازهای رسمی ماشین وضعیت بازی «بلوف».
 */
enum class BluffPhase {
    /** نوبت بازی عادی (ادعا، پاس یا بلوف!). */
    PLAYING,

    /**
     * محافظت دست آخر: بازیکنی دست خود را خالی کرده و نفر بعدی دقیقاً یک فرصت دارد
     * تا «بلوف!» بزند یا ادعا را بپذیرد تا پیروزی نهایی اعلام شود.
     */
    FINAL_CHALLENGE,

    /** نمایش دراماتیک رو شدن آخرین دسته پس از فراخوانی «بلوف!». */
    CHALLENGE_REVEAL,

    /** پایان مسابقه و نمایش رتبه‌بندی نهایی. */
    MATCH_FINISHED
}

/**
 * نوع اکشن آخرین حرکت بازیکن برای نمایش حباب گفتگو بالای صندلی.
 */
enum class BluffSpeechKind {
    CLAIM,
    PASS,
    CALL_BLUFF,
    CAUGHT_BLUFF,
    TRUTH_PROVEN,
    BURN_PILE,
    WON
}

/**
 * حباب گفتگوی کوتاه و خوانا بالای صندلی هر بازیکن روی میز.
 */
data class BluffSpeechBubble(
    val playerId: PlayerId,
    val textFa: String,
    val textEn: String,
    val kind: BluffSpeechKind,
    val sequenceNumber: Long
)

/**
 * نتیجه رسمی بررسی «بلوف!» پس از رو شدن آخرین دسته کارت.
 */
data class BluffRevealOutcome(
    val challengerId: PlayerId,
    val accusedId: PlayerId,
    val claimedRank: PlayingRank,
    val revealedCards: List<StandardPlayingCard>,
    val wasBluff: Boolean,
    val pilePickupPlayerId: PlayerId,
    val nextLeaderPlayerId: PlayerId,
    val pickedUpCount: Int,
    val wasFinalHandChallenge: Boolean
) {
    /**
     * آیا کارت مشخص‌شده در آخرین دسته با رتبه ادعاشده هم‌خوان است یا کارت بلوف محسوب می‌شود.
     */
    fun isCardTruthful(card: StandardPlayingCard): Boolean = card.rank == claimedRank
}

/**
 * وضعیت کامل و قطعی بازی «بلوف».
 *
 * هشدار امنیتی/محرمانگی: پیش از ارسال به UI یا کلاینت‌ها، حتماً از [redactedForViewer]
 * استفاده کنید تا دست حریفان و کارت‌های رو‌به‌پایین وسط میز کاملاً پنهان بمانند.
 */
data class BluffMatchState(
    val participants: List<GameParticipantSnapshot>,
    val seatOrder: List<PlayerId>,
    val config: BluffRulesConfig,
    val phase: BluffPhase,
    val activePlayerId: PlayerId,
    val hands: Map<PlayerId, List<StandardPlayingCard>>,
    val handCounts: Map<PlayerId, Int>,
    val centerPile: List<StandardPlayingCard>,
    val centerPileCount: Int,
    val currentClaimedRank: PlayingRank?,
    val requiredSequenceRank: PlayingRank?,
    val lastBatchPlayerId: PlayerId?,
    val lastBatchCards: List<StandardPlayingCard>,
    val lastBatchCount: Int,
    val lastBatchClaimedRank: PlayingRank?,
    val passedPlayerIds: Set<PlayerId>,
    val pendingFinisherPlayerId: PlayerId?,
    val revealOutcome: BluffRevealOutcome?,
    val lastSpeechBubbles: Map<PlayerId, BluffSpeechBubble>,
    val claimedRankTallyInPile: Map<PlayingRank, Int>,
    val burnedCardCount: Int = 0,
    val roundNumber: Int = 1,
    val turnNumber: Int = 1,
    val sequenceNumber: Long = 0L,
    val lastEventLogicalMs: Long = 0L,
    val lastEventTextFa: String = "دور جدید بلوف آغاز شد!",
    val lastEventTextEn: String = "New Bluff round started!",
    val winnerPlayerId: PlayerId? = null,
    val standings: List<PlayerMatchStanding> = emptyList(),
    val isRedacted: Boolean = false
) {
    fun isParticipant(playerId: PlayerId): Boolean =
        seatOrder.contains(playerId)

    fun participantById(playerId: PlayerId): GameParticipantSnapshot? =
        participants.firstOrNull { it.playerId == playerId }

    fun displayNameOf(playerId: PlayerId): String =
        participantById(playerId)?.displayName?.ifBlank { playerId.value.take(6) } ?: playerId.value.take(6)

    fun handOf(playerId: PlayerId): List<StandardPlayingCard> =
        hands[playerId].orEmpty()

    fun handCountOf(playerId: PlayerId): Int =
        handCounts[playerId] ?: hands[playerId]?.size ?: 0

    fun canStartFreshRound(): Boolean =
        phase == BluffPhase.PLAYING && lastBatchPlayerId == null

    fun canChooseRankFreely(): Boolean =
        !config.variant.isAscending && canStartFreshRound()

    fun activeClaimRankForPlay(): PlayingRank? = when {
        config.variant.isAscending -> requiredSequenceRank ?: PlayingRank.ACE
        else -> currentClaimedRank
    }

    fun canCallBluff(actorPlayerId: PlayerId): Boolean {
        if (phase != BluffPhase.PLAYING && phase != BluffPhase.FINAL_CHALLENGE) return false
        if (activePlayerId != actorPlayerId) return false
        val accused = lastBatchPlayerId ?: return false
        return accused != actorPlayerId && lastBatchCount > 0 && lastBatchClaimedRank != null
    }

    fun canPass(actorPlayerId: PlayerId): Boolean {
        if (activePlayerId != actorPlayerId) return false
        if (phase == BluffPhase.FINAL_CHALLENGE) {
            // در فاز محافظت دست آخر، «پاس» به معنای پذیرفتن ادعا و اعلام برد حریف است.
            return true
        }
        if (phase != BluffPhase.PLAYING) return false
        if (!config.variant.allowsPass) return false
        // شروع‌کننده دور جدید نمی‌تواند پاس بدهد؛ حداقل یک دسته باید روی میز باشد.
        return lastBatchPlayerId != null
    }

    /**
     * نسخه کاملاً سانسورشده وضعیت برای یک بیننده مشخص (جلوگیری قطعی از لو رفتن کارت‌ها).
     * - فقط دست خود [viewerPlayerId] قابل مشاهده است؛ دست همه حریفان خالی (`emptyList`) می‌شود.
     * - کل دسته رو‌به‌پایین وسط میز (`centerPile`) همیشه خالی (`emptyList`) می‌شود.
     * - آخرین دسته (`lastBatchCards`) فقط در فاز [BluffPhase.CHALLENGE_REVEAL] قابل مشاهده است.
     */
    fun redactedForViewer(viewerPlayerId: PlayerId?): BluffMatchState {
        val redactedHands = seatOrder.associateWith { pid ->
            if (viewerPlayerId != null && pid == viewerPlayerId) {
                hands[pid].orEmpty()
            } else {
                emptyList()
            }
        }
        val exposeLastBatch = phase == BluffPhase.CHALLENGE_REVEAL && revealOutcome != null
        return copy(
            hands = redactedHands,
            centerPile = emptyList(),
            lastBatchCards = if (exposeLastBatch) lastBatchCards else emptyList(),
            isRedacted = true
        )
    }
}
