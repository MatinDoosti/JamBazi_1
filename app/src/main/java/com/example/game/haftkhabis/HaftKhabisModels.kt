package com.example.game.haftkhabis

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId
import com.example.security.ConstantTime

object HaftKhabisConstants {
    const val GAME_ID: String = "haft_khabis"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 10
    const val INITIAL_HAND_SIZE: Int = 7
    const val DOUBLE_DECK_THRESHOLD_PLAYERS: Int = 6

    const val KEY_MODE: String = "hk_mode"
    const val KEY_PENALTY_LIMIT: String = "hk_penalty_limit"
    const val KEY_TURN_TIMER_SEC: String = "hk_turn_timer_sec"
    const val KEY_STACK_SEVENS: String = "hk_stack_sevens"
    const val KEY_EIGHT_EXTRA_TURN: String = "hk_eight_extra_turn"
    const val KEY_TWO_TARGET_PENALTY: String = "hk_two_target_penalty"
    const val KEY_ENFORCE_SINGLE_CALLOUT: String = "hk_enforce_single_callout"

    val ALLOWED_PENALTY_LIMITS: Set<Int> = setOf(0, 100, 150, 200)
    val ALLOWED_TURN_TIMERS_SEC: Set<Int> = setOf(0, 15, 20, 30)

    const val DEFAULT_PENALTY_LIMIT: Int = 0
    const val DEFAULT_TURN_TIMER_SEC: Int = 0
}

enum class HaftKhabisMode(
    val wireCode: String,
    val titleFa: String,
    val shortSummaryFa: String
) {
    STANDARD_IRANIAN(
        wireCode = "STANDARD_IRANIAN",
        titleFa = "استاندارد ایرانی (۶ کارت خبیث)",
        shortSummaryFa = "هر ۶ کارت ویژه (۷/+۲ انباشتی، آس/پرش، ۱۰/برگشت، سرباز/تغییر خال، ۸/نوبت اضافه و ۲/جریمه انتخابی) فعال هستند."
    ),
    FAMILY_SIMPLE(
        wireCode = "FAMILY_SIMPLE",
        titleFa = "ساده خانوادگی",
        shortSummaryFa = "قوانین ساده و روان با ۴ کارت اصلی (۷، آس، ۱۰، سرباز) بدون نوبت اضافه ۸ و جریمه انتخابی ۲."
    ),
    NEGATIVE_POINTS(
        wireCode = "NEGATIVE_POINTS",
        titleFa = "امتیاز منفی چندراندی",
        shortSummaryFa = "محاسبه امتیاز منفی کارت‌های باقیمانده (۲..۱۰=عددی، بی‌بی=۳، شاه=۴، آس=۱۱، سرباز=۲۰) با ضریب ۲× پایان با سرباز تا سقف امتیازی."
    );

    companion object {
        fun fromWireCode(code: String?): HaftKhabisMode? =
            entries.firstOrNull { it.wireCode == code }
    }
}

data class HaftKhabisConfig(
    val mode: HaftKhabisMode = HaftKhabisMode.STANDARD_IRANIAN,
    val penaltyLimit: Int = HaftKhabisConstants.DEFAULT_PENALTY_LIMIT,
    val turnTimerSeconds: Int = HaftKhabisConstants.DEFAULT_TURN_TIMER_SEC,
    val enableStackingSevens: Boolean = true,
    val enableEightExtraTurn: Boolean = true,
    val enableTwoTargetPenalty: Boolean = true,
    val enforceSingleCardCallout: Boolean = true
) {
    val turnTimerMs: Long?
        get() = if (turnTimerSeconds > 0) turnTimerSeconds * 1_000L else null

    val isMultiRound: Boolean
        get() = penaltyLimit > 0

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in HaftKhabisConstants.MIN_PLAYERS..HaftKhabisConstants.MAX_PLAYERS) {
            errors += "بازی «هفت خبیث» برای ۲ تا ۱۰ بازیکن طراحی شده است."
        }
        if (penaltyLimit !in HaftKhabisConstants.ALLOWED_PENALTY_LIMITS) {
            errors += "سقف امتیاز منفی باید تک‌دستی (۰)، ۱۰۰، ۱۵۰ یا ۲۰۰ باشد."
        }
        if (turnTimerSeconds !in HaftKhabisConstants.ALLOWED_TURN_TIMERS_SEC) {
            errors += "زمان هر نوبت باید بدون محدودیت یا ۱۵، ۲۰ یا ۳۰ ثانیه باشد."
        }
        return if (errors.isEmpty()) {
            ConfigValidationResult.Valid
        } else {
            ConfigValidationResult.Invalid(errors)
        }
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        HaftKhabisConstants.KEY_MODE to mode.wireCode,
        HaftKhabisConstants.KEY_PENALTY_LIMIT to penaltyLimit.toString(),
        HaftKhabisConstants.KEY_TURN_TIMER_SEC to turnTimerSeconds.toString(),
        HaftKhabisConstants.KEY_STACK_SEVENS to enableStackingSevens.toString(),
        HaftKhabisConstants.KEY_EIGHT_EXTRA_TURN to enableEightExtraTurn.toString(),
        HaftKhabisConstants.KEY_TWO_TARGET_PENALTY to enableTwoTargetPenalty.toString(),
        HaftKhabisConstants.KEY_ENFORCE_SINGLE_CALLOUT to enforceSingleCardCallout.toString()
    )

    companion object {
        fun presetForMode(mode: HaftKhabisMode): HaftKhabisConfig = when (mode) {
            HaftKhabisMode.STANDARD_IRANIAN -> HaftKhabisConfig(
                mode = mode,
                penaltyLimit = 0,
                enableStackingSevens = true,
                enableEightExtraTurn = true,
                enableTwoTargetPenalty = true,
                enforceSingleCardCallout = true
            )
            HaftKhabisMode.FAMILY_SIMPLE -> HaftKhabisConfig(
                mode = mode,
                penaltyLimit = 0,
                enableStackingSevens = true,
                enableEightExtraTurn = false,
                enableTwoTargetPenalty = false,
                enforceSingleCardCallout = true
            )
            HaftKhabisMode.NEGATIVE_POINTS -> HaftKhabisConfig(
                mode = mode,
                penaltyLimit = 100,
                enableStackingSevens = true,
                enableEightExtraTurn = true,
                enableTwoTargetPenalty = true,
                enforceSingleCardCallout = true
            )
        }

        fun fromRawConfigMap(raw: Map<String, String>): Result<HaftKhabisConfig> = runCatching {
            val mode = raw[HaftKhabisConstants.KEY_MODE]?.let {
                HaftKhabisMode.fromWireCode(it)
                    ?: throw IllegalArgumentException("Unknown hk_mode: $it")
            } ?: HaftKhabisMode.STANDARD_IRANIAN
            val limit = raw[HaftKhabisConstants.KEY_PENALTY_LIMIT]?.toInt()
                ?: if (mode == HaftKhabisMode.NEGATIVE_POINTS) 100 else HaftKhabisConstants.DEFAULT_PENALTY_LIMIT
            val timer = raw[HaftKhabisConstants.KEY_TURN_TIMER_SEC]?.toInt()
                ?: HaftKhabisConstants.DEFAULT_TURN_TIMER_SEC
            val stackSevens = raw[HaftKhabisConstants.KEY_STACK_SEVENS]?.toBooleanStrict() ?: true
            val eightExtra = raw[HaftKhabisConstants.KEY_EIGHT_EXTRA_TURN]?.toBooleanStrict()
                ?: (mode != HaftKhabisMode.FAMILY_SIMPLE)
            val twoTarget = raw[HaftKhabisConstants.KEY_TWO_TARGET_PENALTY]?.toBooleanStrict()
                ?: (mode != HaftKhabisMode.FAMILY_SIMPLE)
            val callout = raw[HaftKhabisConstants.KEY_ENFORCE_SINGLE_CALLOUT]?.toBooleanStrict() ?: true

            HaftKhabisConfig(
                mode = mode,
                penaltyLimit = limit,
                turnTimerSeconds = timer,
                enableStackingSevens = stackSevens,
                enableEightExtraTurn = eightExtra,
                enableTwoTargetPenalty = twoTarget,
                enforceSingleCardCallout = callout
            )
        }
    }
}

enum class HaftKhabisPhase {
    DEALING_PENDING,
    OPENING_SUIT_PICK,
    PLAYING,
    ROUND_REVEAL_PENDING,
    ROUND_RESULTS,
    MATCH_FINISHED
}

enum class HaftKhabisPlayDirection(val step: Int, val titleFa: String) {
    CLOCKWISE(1, "ساعت‌گرد ↻"),
    COUNTER_CLOCKWISE(-1, "پادساعت‌گرد ↺");

    fun flipped(): HaftKhabisPlayDirection =
        if (this == CLOCKWISE) COUNTER_CLOCKWISE else CLOCKWISE
}

enum class HaftKhabisDrawReason {
    VOLUNTARY_DRAW,
    PENALTY_SEVEN_STACK,
    TARGET_TWO_PENALTY,
    FORGOT_SINGLE_CARD
}

data class HaftKhabisEpochState(
    val deckEpoch: Int,
    val slotCommitments: List<ByteArray>,
    val fullDeckCommitmentHash: ByteArray,
    val dealerSealedDeckEnvelope: ByteArray,
    val totalSlots: Int,
    val nextDrawCursor: Int
) {
    val remainingDrawSlots: Int
        get() = (totalSlots - nextDrawCursor).coerceAtLeast(0)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HaftKhabisEpochState) return false
        if (deckEpoch != other.deckEpoch || totalSlots != other.totalSlots || nextDrawCursor != other.nextDrawCursor) {
            return false
        }
        if (slotCommitments.size != other.slotCommitments.size) return false
        for (i in slotCommitments.indices) {
            if (!ConstantTime.equals(slotCommitments[i], other.slotCommitments[i])) return false
        }
        return ConstantTime.equals(fullDeckCommitmentHash, other.fullDeckCommitmentHash) &&
            ConstantTime.equals(dealerSealedDeckEnvelope, other.dealerSealedDeckEnvelope)
    }

    override fun hashCode(): Int {
        var r = deckEpoch
        r = 31 * r + slotCommitments.fold(1) { acc, arr -> 31 * acc + arr.contentHashCode() }
        r = 31 * r + fullDeckCommitmentHash.contentHashCode()
        r = 31 * r + dealerSealedDeckEnvelope.contentHashCode()
        r = 31 * r + totalSlots
        r = 31 * r + nextDrawCursor
        return r
    }
}

data class HaftKhabisPendingDrawRequest(
    val drawSeq: Int,
    val targetPlayerId: PlayerId,
    val count: Int,
    val reason: HaftKhabisDrawReason
)

data class HaftKhabisDrawnCardChoice(
    val playerId: PlayerId,
    val drawnSlotRef: DeckSlotRef
)

data class HaftKhabisSealedDrawDelivery(
    val drawSeq: Int,
    val targetPlayerId: PlayerId,
    val slotRefs: List<DeckSlotRef>,
    val sealedHandCiphertext: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HaftKhabisSealedDrawDelivery) return false
        return drawSeq == other.drawSeq &&
            targetPlayerId == other.targetPlayerId &&
            slotRefs == other.slotRefs &&
            ConstantTime.equals(sealedHandCiphertext, other.sealedHandCiphertext)
    }

    override fun hashCode(): Int {
        var r = drawSeq
        r = 31 * r + targetPlayerId.hashCode()
        r = 31 * r + slotRefs.hashCode()
        r = 31 * r + sealedHandCiphertext.contentHashCode()
        return r
    }
}

data class HaftKhabisRoundScoreBreakdown(
    val roundIndex: Int,
    val winnerPlayerId: PlayerId?,
    val winningCard: StandardPlayingCard?,
    val jackFinishMultiplierApplied: Boolean,
    val opponentPenaltyPoints: Map<PlayerId, Int>,
    val revealedRemainingHands: Map<PlayerId, List<StandardPlayingCard>>,
    val finishReasonFa: String
)

data class HaftKhabisLocalCardEntry(
    val slotRef: DeckSlotRef,
    val card: StandardPlayingCard,
    val salt: ByteArray
) {
    fun toSecretEntry(): SecretCardSlotEntry = SecretCardSlotEntry(
        deckEpoch = slotRef.deckEpoch,
        slotIndex = slotRef.slotIndex,
        cardCode = card.toCode(),
        salt = salt
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HaftKhabisLocalCardEntry) return false
        return slotRef == other.slotRef &&
            card == other.card &&
            ConstantTime.equals(salt, other.salt)
    }

    override fun hashCode(): Int {
        var r = slotRef.hashCode()
        r = 31 * r + card.hashCode()
        r = 31 * r + salt.contentHashCode()
        return r
    }
}

data class HaftKhabisLocalHandView(
    val roundIndex: Int,
    val cards: List<HaftKhabisLocalCardEntry>
)

data class HaftKhabisMatchState(
    val matchId: String,
    val config: HaftKhabisConfig,
    val roundIndex: Int = 1,
    val phase: HaftKhabisPhase = HaftKhabisPhase.DEALING_PENDING,
    val seatOrder: List<PlayerId> = emptyList(),
    val activePlayerIds: Set<PlayerId> = emptySet(),
    val dealerPlayerId: PlayerId? = null,
    val dealerUnavailable: Boolean = false,
    val currentEpoch: HaftKhabisEpochState? = null,
    val historicalEpochs: Map<Int, HaftKhabisEpochState> = emptyMap(),
    val sealedInitialHandsByPlayer: Map<PlayerId, ByteArray> = emptyMap(),
    val drawDeliveries: List<HaftKhabisSealedDrawDelivery> = emptyList(),
    val handSlotRefsByPlayer: Map<PlayerId, List<DeckSlotRef>> = emptyMap(),
    val handCountsByPlayer: Map<PlayerId, Int> = emptyMap(),
    val discardPileSlots: List<DeckSlotRef> = emptyList(),
    val topDiscardCard: StandardPlayingCard? = null,
    val activeSuit: PlayingSuit? = null,
    val playDirection: HaftKhabisPlayDirection = HaftKhabisPlayDirection.CLOCKWISE,
    val currentTurnPlayerId: PlayerId? = null,
    val turnCounter: Int = 0,
    val turnStartedAtLogicalMs: Long = 0L,
    val pendingDrawCount: Int = 0,
    val eightBonusActiveForPlayerId: PlayerId? = null,
    val pendingDrawRequest: HaftKhabisPendingDrawRequest? = null,
    val nextDrawSeq: Int = 1,
    val drawnPlayableChoice: HaftKhabisDrawnCardChoice? = null,
    val singleCardCalledPlayers: Set<PlayerId> = emptySet(),
    val singleCardVulnerablePlayerId: PlayerId? = null,
    val pendingRoundWinnerId: PlayerId? = null,
    val pendingWinningCard: StandardPlayingCard? = null,
    val cumulativePenaltyScores: Map<PlayerId, Int> = emptyMap(),
    val completedRounds: List<HaftKhabisRoundScoreBreakdown> = emptyList(),
    val standings: List<PlayerMatchStanding> = emptyList(),
    val lastEventLogicalMs: Long = 0L,
    val lastActionBannerFa: String = ""
) {
    fun slotCommitmentFor(slotRef: DeckSlotRef): ByteArray? {
        val epoch = if (currentEpoch?.deckEpoch == slotRef.deckEpoch) {
            currentEpoch
        } else {
            historicalEpochs[slotRef.deckEpoch]
        } ?: return null
        return epoch.slotCommitments.getOrNull(slotRef.slotIndex)
    }

    fun remainingDrawPileCount(): Int = currentEpoch?.remainingDrawSlots ?: 0

    fun totalCardPoolForReshuffle(): Int {
        val currentDraw = currentEpoch?.remainingDrawSlots ?: 0
        val recyclableDiscard = (discardPileSlots.size - 1).coerceAtLeast(0)
        return currentDraw + recyclableDiscard
    }

    fun isCardPlayable(card: StandardPlayingCard): Boolean {
        if (phase != HaftKhabisPhase.PLAYING) return false
        if (pendingDrawRequest != null) return false
        if (pendingDrawCount > 0) {
            return config.enableStackingSevens && card.rank == PlayingRank.SEVEN
        }
        if (card.rank == PlayingRank.JACK) return true
        val suit = activeSuit ?: topDiscardCard?.suit
        if (suit != null && card.suit == suit) return true
        val topRank = topDiscardCard?.rank
        return topRank != null && card.rank == topRank
    }

    fun remainingTurnTimeMs(nowLogicalMs: Long): Long? {
        val limit = config.turnTimerMs ?: return null
        if (phase !in setOf(HaftKhabisPhase.OPENING_SUIT_PICK, HaftKhabisPhase.PLAYING)) return null
        if (pendingDrawRequest != null) return limit
        return (turnStartedAtLogicalMs + limit - nowLogicalMs).coerceAtLeast(0L)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HaftKhabisMatchState) return false
        if (matchId != other.matchId ||
            config != other.config ||
            roundIndex != other.roundIndex ||
            phase != other.phase ||
            seatOrder != other.seatOrder ||
            activePlayerIds != other.activePlayerIds ||
            dealerPlayerId != other.dealerPlayerId ||
            dealerUnavailable != other.dealerUnavailable ||
            currentEpoch != other.currentEpoch ||
            historicalEpochs != other.historicalEpochs ||
            drawDeliveries != other.drawDeliveries ||
            handSlotRefsByPlayer != other.handSlotRefsByPlayer ||
            handCountsByPlayer != other.handCountsByPlayer ||
            discardPileSlots != other.discardPileSlots ||
            topDiscardCard != other.topDiscardCard ||
            activeSuit != other.activeSuit ||
            playDirection != other.playDirection ||
            currentTurnPlayerId != other.currentTurnPlayerId ||
            turnCounter != other.turnCounter ||
            turnStartedAtLogicalMs != other.turnStartedAtLogicalMs ||
            pendingDrawCount != other.pendingDrawCount ||
            eightBonusActiveForPlayerId != other.eightBonusActiveForPlayerId ||
            pendingDrawRequest != other.pendingDrawRequest ||
            nextDrawSeq != other.nextDrawSeq ||
            drawnPlayableChoice != other.drawnPlayableChoice ||
            singleCardCalledPlayers != other.singleCardCalledPlayers ||
            singleCardVulnerablePlayerId != other.singleCardVulnerablePlayerId ||
            pendingRoundWinnerId != other.pendingRoundWinnerId ||
            pendingWinningCard != other.pendingWinningCard ||
            cumulativePenaltyScores != other.cumulativePenaltyScores ||
            completedRounds != other.completedRounds ||
            standings != other.standings ||
            lastEventLogicalMs != other.lastEventLogicalMs ||
            lastActionBannerFa != other.lastActionBannerFa
        ) {
            return false
        }
        if (sealedInitialHandsByPlayer.size != other.sealedInitialHandsByPlayer.size) return false
        for ((k, v) in sealedInitialHandsByPlayer) {
            val ov = other.sealedInitialHandsByPlayer[k] ?: return false
            if (!ConstantTime.equals(v, ov)) return false
        }
        return true
    }

    override fun hashCode(): Int {
        var r = matchId.hashCode()
        r = 31 * r + config.hashCode()
        r = 31 * r + roundIndex
        r = 31 * r + phase.hashCode()
        r = 31 * r + seatOrder.hashCode()
        r = 31 * r + activePlayerIds.hashCode()
        r = 31 * r + (dealerPlayerId?.hashCode() ?: 0)
        r = 31 * r + dealerUnavailable.hashCode()
        r = 31 * r + (currentEpoch?.hashCode() ?: 0)
        r = 31 * r + historicalEpochs.hashCode()
        r = 31 * r + sealedInitialHandsByPlayer.entries
            .sortedBy { it.key.value }
            .fold(1) { acc, e -> 31 * (31 * acc + e.key.hashCode()) + e.value.contentHashCode() }
        r = 31 * r + drawDeliveries.hashCode()
        r = 31 * r + handSlotRefsByPlayer.hashCode()
        r = 31 * r + handCountsByPlayer.hashCode()
        r = 31 * r + discardPileSlots.hashCode()
        r = 31 * r + (topDiscardCard?.hashCode() ?: 0)
        r = 31 * r + (activeSuit?.hashCode() ?: 0)
        r = 31 * r + playDirection.hashCode()
        r = 31 * r + (currentTurnPlayerId?.hashCode() ?: 0)
        r = 31 * r + turnCounter
        r = 31 * r + turnStartedAtLogicalMs.hashCode()
        r = 31 * r + pendingDrawCount
        r = 31 * r + (eightBonusActiveForPlayerId?.hashCode() ?: 0)
        r = 31 * r + (pendingDrawRequest?.hashCode() ?: 0)
        r = 31 * r + nextDrawSeq
        r = 31 * r + (drawnPlayableChoice?.hashCode() ?: 0)
        r = 31 * r + singleCardCalledPlayers.hashCode()
        r = 31 * r + (singleCardVulnerablePlayerId?.hashCode() ?: 0)
        r = 31 * r + (pendingRoundWinnerId?.hashCode() ?: 0)
        r = 31 * r + (pendingWinningCard?.hashCode() ?: 0)
        r = 31 * r + cumulativePenaltyScores.hashCode()
        r = 31 * r + completedRounds.hashCode()
        r = 31 * r + standings.hashCode()
        r = 31 * r + lastEventLogicalMs.hashCode()
        r = 31 * r + lastActionBannerFa.hashCode()
        return r
    }

    companion object {
        fun cardPenaltyPoints(card: StandardPlayingCard): Int = when (card.rank) {
            PlayingRank.TWO -> 2
            PlayingRank.THREE -> 3
            PlayingRank.FOUR -> 4
            PlayingRank.FIVE -> 5
            PlayingRank.SIX -> 6
            PlayingRank.SEVEN -> 7
            PlayingRank.EIGHT -> 8
            PlayingRank.NINE -> 9
            PlayingRank.TEN -> 10
            PlayingRank.QUEEN -> 3
            PlayingRank.KING -> 4
            PlayingRank.ACE -> 11
            PlayingRank.JACK -> 20
        }

        fun specialCardBadgeFa(card: StandardPlayingCard, config: HaftKhabisConfig): String? =
            when (card.rank) {
                PlayingRank.SEVEN -> "خبیث +۲"
                PlayingRank.ACE -> "پرش"
                PlayingRank.TEN -> "برگشت"
                PlayingRank.JACK -> "تغییر خال"
                PlayingRank.EIGHT -> if (config.enableEightExtraTurn) "نوبت +" else null
                PlayingRank.TWO -> if (config.enableTwoTargetPenalty) "جریمه ۱+" else null
                else -> null
            }
    }
}
