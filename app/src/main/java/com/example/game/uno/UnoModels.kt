package com.example.game.uno

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object UnoConstants {
    const val GAME_ID: String = "uno"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 10
    const val INITIAL_HAND_SIZE: Int = 7
    const val DOUBLE_DECK_THRESHOLD_PLAYERS: Int = 7

    const val KEY_MODE: String = "uno_mode"
    const val KEY_TARGET_SCORE: String = "uno_target_score"
    const val KEY_TURN_TIMER_SEC: String = "uno_turn_timer_sec"
    const val KEY_STACK_PLUS2: String = "uno_stack_plus2"
    const val KEY_STACK_PLUS4_ON_PLUS4: String = "uno_stack_plus4_on_plus4"
    const val KEY_STACK_PLUS4_ON_PLUS2: String = "uno_stack_plus4_on_plus2"
    const val KEY_STACK_SKIP: String = "uno_stack_skip"
    const val KEY_SEVEN_ZERO: String = "uno_seven_zero"
    const val KEY_ENFORCE_UNO_CALLOUT: String = "uno_enforce_callout"
    const val KEY_ALLOW_WD4_CHALLENGE: String = "uno_allow_wd4_challenge"
    const val KEY_STRICT_PARTY_PENALTY: String = "uno_strict_party_penalty"

    val ALLOWED_TARGET_SCORES: Set<Int> = setOf(0, 100, 250, 500) // 0 = تک‌دستی
    val ALLOWED_TURN_TIMERS_SEC: Set<Int> = setOf(0, 15, 20, 30)

    const val DEFAULT_TARGET_SCORE: Int = 250
    const val DEFAULT_TURN_TIMER_SEC: Int = 0
}

enum class UnoMode(
    val wireCode: String,
    val titleFa: String,
    val shortSummaryFa: String
) {
    PARTY_STACKING(
        wireCode = "PARTY_STACKING",
        titleFa = "اونو دورهمی (انباشتی)",
        shortSummaryFa = "پشتیبانی از انباشتن +۲ و +۴، پرش زنجیره‌ای و قانون اختیاری تعویض/چرخش دست ۷-۰."
    ),
    CLASSIC(
        wireCode = "CLASSIC",
        titleFa = "اونو کلاسیک (رسمی)",
        shortSummaryFa = "قوانین رسمی اونو بدون انباشتن +۲/+۴ و با امکان به چالش کشیدن بلوف +۴ وحشی."
    );

    companion object {
        fun fromWireCode(code: String?): UnoMode? =
            entries.firstOrNull { it.wireCode == code }
    }
}

enum class UnoCardColor(
    val wireCode: String,
    val titleFa: String,
    val isWildPlaceholder: Boolean = false
) {
    RED("R", "قرمز"),
    BLUE("B", "آبی"),
    YELLOW("Y", "زرد"),
    GREEN("G", "سبز"),
    WILD("W", "چندرنگ", isWildPlaceholder = true);

    companion object {
        val PLAYABLE_COLORS: List<UnoCardColor> = listOf(RED, BLUE, YELLOW, GREEN)

        fun fromWireCode(code: String): UnoCardColor =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown UnoCardColor: $code")
    }
}

enum class UnoCardValue(
    val wireCode: String,
    val titleFa: String,
    val shortBadge: String,
    val pointValue: Int,
    val isActionOrWild: Boolean = false
) {
    ZERO("0", "۰", "۰", 0),
    ONE("1", "۱", "۱", 1),
    TWO("2", "۲", "۲", 2),
    THREE("3", "۳", "۳", 3),
    FOUR("4", "۴", "۴", 4),
    FIVE("5", "۵", "۵", 5),
    SIX("6", "۶", "۶", 6),
    SEVEN("7", "۷", "۷", 7),
    EIGHT("8", "۸", "۸", 8),
    NINE("9", "۹", "۹", 9),
    SKIP("SKIP", "پرش", "⊘", 20, isActionOrWild = true),
    REVERSE("REV", "تغییر جهت", "⇄", 20, isActionOrWild = true),
    DRAW_TWO("D2", "+۲ کشیدن", "+۲", 20, isActionOrWild = true),
    WILD("WILD", "تغییر رنگ", "★", 50, isActionOrWild = true),
    WILD_DRAW_FOUR("D4", "+۴ وحشی", "+۴", 50, isActionOrWild = true);

    val isWild: Boolean
        get() = this == WILD || this == WILD_DRAW_FOUR

    companion object {
        fun fromWireCode(code: String): UnoCardValue =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown UnoCardValue: $code")
    }
}

data class UnoCard(
    val color: UnoCardColor,
    val value: UnoCardValue
) {
    init {
        if (value.isWild) {
            require(color == UnoCardColor.WILD) { "Wild card must use WILD color" }
        } else {
            require(!color.isWildPlaceholder) { "Non-wild card must have R/B/Y/G color" }
        }
    }

    val pointValue: Int
        get() = value.pointValue

    fun toCode(): String = "${color.wireCode}_${value.wireCode}"

    fun displayTitleFa(): String =
        if (value.isWild) value.titleFa else "${value.titleFa} ${color.titleFa}"

    companion object {
        fun fromCode(code: String): UnoCard {
            val idx = code.indexOf('_')
            require(idx > 0 && idx < code.lastIndex) { "Invalid UNO cardCode: $code" }
            val color = UnoCardColor.fromWireCode(code.substring(0, idx))
            val value = UnoCardValue.fromWireCode(code.substring(idx + 1))
            return UnoCard(color = color, value = value)
        }

        fun generateDeckCodes(doubleDeck: Boolean): List<String> {
            val single = buildList {
                for (c in UnoCardColor.PLAYABLE_COLORS) {
                    add(UnoCard(c, UnoCardValue.ZERO).toCode())
                    val pairs = listOf(
                        UnoCardValue.ONE, UnoCardValue.TWO, UnoCardValue.THREE,
                        UnoCardValue.FOUR, UnoCardValue.FIVE, UnoCardValue.SIX,
                        UnoCardValue.SEVEN, UnoCardValue.EIGHT, UnoCardValue.NINE,
                        UnoCardValue.SKIP, UnoCardValue.REVERSE, UnoCardValue.DRAW_TWO
                    )
                    for (v in pairs) {
                        val code = UnoCard(c, v).toCode()
                        add(code)
                        add(code)
                    }
                }
                repeat(4) { add(UnoCard(UnoCardColor.WILD, UnoCardValue.WILD).toCode()) }
                repeat(4) { add(UnoCard(UnoCardColor.WILD, UnoCardValue.WILD_DRAW_FOUR).toCode()) }
            }
            return if (doubleDeck) single + single else single
        }
    }
}

data class UnoConfig(
    val mode: UnoMode = UnoMode.PARTY_STACKING,
    val targetWinScore: Int = UnoConstants.DEFAULT_TARGET_SCORE,
    val turnTimerSeconds: Int = UnoConstants.DEFAULT_TURN_TIMER_SEC,
    val allowStackPlus2: Boolean = true,
    val allowStackPlus4OnPlus4: Boolean = true,
    val allowStackPlus4OnPlus2: Boolean = false,
    val allowStackSkip: Boolean = false,
    val enableSevenZeroRule: Boolean = false,
    val enforceUnoCallout: Boolean = true,
    val allowWildDrawFourChallenge: Boolean = true,
    val strictPartyChallengePenalty: Boolean = false
) {
    val effectiveStackPlus2: Boolean
        get() = mode == UnoMode.PARTY_STACKING && allowStackPlus2

    val effectiveStackPlus4OnPlus4: Boolean
        get() = mode == UnoMode.PARTY_STACKING && allowStackPlus4OnPlus4

    val effectiveStackPlus4OnPlus2: Boolean
        get() = mode == UnoMode.PARTY_STACKING && allowStackPlus4OnPlus2

    val effectiveStackSkip: Boolean
        get() = mode == UnoMode.PARTY_STACKING && allowStackSkip

    val effectiveSevenZeroRule: Boolean
        get() = mode == UnoMode.PARTY_STACKING && enableSevenZeroRule

    val turnTimerMs: Long?
        get() = turnTimerSeconds.takeIf { it > 0 }?.let { it * 1_000L }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        UnoConstants.KEY_MODE to mode.wireCode,
        UnoConstants.KEY_TARGET_SCORE to targetWinScore.toString(),
        UnoConstants.KEY_TURN_TIMER_SEC to turnTimerSeconds.toString(),
        UnoConstants.KEY_STACK_PLUS2 to allowStackPlus2.toString(),
        UnoConstants.KEY_STACK_PLUS4_ON_PLUS4 to allowStackPlus4OnPlus4.toString(),
        UnoConstants.KEY_STACK_PLUS4_ON_PLUS2 to allowStackPlus4OnPlus2.toString(),
        UnoConstants.KEY_STACK_SKIP to allowStackSkip.toString(),
        UnoConstants.KEY_SEVEN_ZERO to enableSevenZeroRule.toString(),
        UnoConstants.KEY_ENFORCE_UNO_CALLOUT to enforceUnoCallout.toString(),
        UnoConstants.KEY_ALLOW_WD4_CHALLENGE to allowWildDrawFourChallenge.toString(),
        UnoConstants.KEY_STRICT_PARTY_PENALTY to strictPartyChallengePenalty.toString()
    )

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in UnoConstants.MIN_PLAYERS..UnoConstants.MAX_PLAYERS) {
            errors += "تعداد بازیکنان بازی «اونو» باید بین ۲ تا ۱۰ نفر باشد."
        }
        if (targetWinScore !in UnoConstants.ALLOWED_TARGET_SCORES) {
            errors += "امتیاز هدف باید یکی از مقادیر تک‌دستی، ۱۰۰، ۲۵۰ یا ۵۰۰ باشد."
        }
        if (turnTimerSeconds !in UnoConstants.ALLOWED_TURN_TIMERS_SEC) {
            errors += "تایمر نوبت باید ۰ (خاموش)، ۱۵، ۲۰ یا ۳۰ ثانیه باشد."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<UnoConfig> = runCatching {
            val mode = raw[UnoConstants.KEY_MODE]?.let {
                UnoMode.fromWireCode(it) ?: error("Invalid uno_mode: $it")
            } ?: UnoMode.PARTY_STACKING
            val targetScore = raw[UnoConstants.KEY_TARGET_SCORE]?.toIntOrNull()
                ?: UnoConstants.DEFAULT_TARGET_SCORE
            val timer = raw[UnoConstants.KEY_TURN_TIMER_SEC]?.toIntOrNull()
                ?: UnoConstants.DEFAULT_TURN_TIMER_SEC
            UnoConfig(
                mode = mode,
                targetWinScore = targetScore,
                turnTimerSeconds = timer,
                allowStackPlus2 = raw[UnoConstants.KEY_STACK_PLUS2]?.toBooleanStrictOrNull() ?: true,
                allowStackPlus4OnPlus4 = raw[UnoConstants.KEY_STACK_PLUS4_ON_PLUS4]?.toBooleanStrictOrNull() ?: true,
                allowStackPlus4OnPlus2 = raw[UnoConstants.KEY_STACK_PLUS4_ON_PLUS2]?.toBooleanStrictOrNull() ?: false,
                allowStackSkip = raw[UnoConstants.KEY_STACK_SKIP]?.toBooleanStrictOrNull() ?: false,
                enableSevenZeroRule = raw[UnoConstants.KEY_SEVEN_ZERO]?.toBooleanStrictOrNull() ?: false,
                enforceUnoCallout = raw[UnoConstants.KEY_ENFORCE_UNO_CALLOUT]?.toBooleanStrictOrNull() ?: true,
                allowWildDrawFourChallenge = raw[UnoConstants.KEY_ALLOW_WD4_CHALLENGE]?.toBooleanStrictOrNull() ?: true,
                strictPartyChallengePenalty = raw[UnoConstants.KEY_STRICT_PARTY_PENALTY]?.toBooleanStrictOrNull() ?: false
            )
        }
    }
}

enum class UnoPlayDirection(val step: Int, val titleFa: String) {
    CLOCKWISE(1, "ساعت‌گرد ↻"),
    COUNTER_CLOCKWISE(-1, "پادساعت‌گرد ↺");

    fun reversed(): UnoPlayDirection =
        if (this == CLOCKWISE) COUNTER_CLOCKWISE else CLOCKWISE
}

enum class UnoPhase {
    DEALING_PENDING,
    OPENING_WILD_COLOR,
    PLAYING,
    ROUND_REVEAL_PENDING,
    ROUND_RESULTS,
    MATCH_FINISHED
}

enum class UnoDrawReason(val wireCode: String, val titleFa: String) {
    TURN_DRAW("TURN_DRAW", "کشیدن کارت نوبت"),
    PENALTY_DRAW("PENALTY_DRAW", "دریافت جریمه کارت"),
    FORGOT_UNO_PENALTY("FORGOT_UNO_PENALTY", "جریمه فراموشی «تک کارت!»"),
    WD4_CHALLENGE_OFFENDER("WD4_CHALLENGE_OFFENDER", "جریمه بلوف +۴"),
    WD4_CHALLENGE_FAILED("WD4_CHALLENGE_FAILED", "جریمه شکست در چالش +۴");

    companion object {
        fun fromWireCode(code: String): UnoDrawReason =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown UnoDrawReason: $code")
    }
}

data class UnoPendingDrawRequest(
    val drawSeq: Int,
    val targetPlayerId: PlayerId,
    val count: Int,
    val reason: UnoDrawReason,
    val advanceTurnAfterFulfill: Boolean,
    val nextTurnIsPlayableChoice: Boolean
)

data class UnoPendingHandTransfer(
    val transferSeq: Int,
    val recipientSlots: Map<PlayerId, List<DeckSlotRef>>,
    val reasonFa: String
)

data class UnoDrawnPlayableChoice(
    val playerId: PlayerId,
    val drawnSlotRef: DeckSlotRef
)

data class UnoWildDrawFourChallengeState(
    val challengeSeq: Int,
    val offenderPlayerId: PlayerId,
    val challengerPlayerId: PlayerId,
    val priorActiveColor: UnoCardColor,
    val offenderHandSlotsAtPlay: List<DeckSlotRef>,
    val challengeRequested: Boolean = false
)

data class UnoDeckEpochState(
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
        if (other !is UnoDeckEpochState) return false
        if (deckEpoch != other.deckEpoch || totalSlots != other.totalSlots || nextDrawCursor != other.nextDrawCursor) {
            return false
        }
        if (!fullDeckCommitmentHash.contentEquals(other.fullDeckCommitmentHash)) return false
        if (!dealerSealedDeckEnvelope.contentEquals(other.dealerSealedDeckEnvelope)) return false
        if (slotCommitments.size != other.slotCommitments.size) return false
        for (i in slotCommitments.indices) {
            if (!slotCommitments[i].contentEquals(other.slotCommitments[i])) return false
        }
        return true
    }

    override fun hashCode(): Int {
        var r = deckEpoch
        r = 31 * r + totalSlots
        r = 31 * r + nextDrawCursor
        r = 31 * r + fullDeckCommitmentHash.contentHashCode()
        r = 31 * r + dealerSealedDeckEnvelope.contentHashCode()
        r = 31 * r + slotCommitments.size
        return r
    }
}

data class UnoSealedDrawDelivery(
    val drawSeq: Int,
    val targetPlayerId: PlayerId,
    val slotRefs: List<DeckSlotRef>,
    val sealedHandCiphertext: ByteArray,
    val reason: UnoDrawReason
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is UnoSealedDrawDelivery) return false
        return drawSeq == other.drawSeq &&
            targetPlayerId == other.targetPlayerId &&
            slotRefs == other.slotRefs &&
            reason == other.reason &&
            sealedHandCiphertext.contentEquals(other.sealedHandCiphertext)
    }

    override fun hashCode(): Int {
        var r = drawSeq
        r = 31 * r + targetPlayerId.hashCode()
        r = 31 * r + slotRefs.hashCode()
        r = 31 * r + reason.hashCode()
        r = 31 * r + sealedHandCiphertext.contentHashCode()
        return r
    }
}

data class UnoSealedTransferDelivery(
    val transferSeq: Int,
    val sealedHandsByPlayer: Map<PlayerId, ByteArray>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is UnoSealedTransferDelivery) return false
        if (transferSeq != other.transferSeq) return false
        if (sealedHandsByPlayer.size != other.sealedHandsByPlayer.size) return false
        for ((k, v) in sealedHandsByPlayer) {
            val ov = other.sealedHandsByPlayer[k] ?: return false
            if (!v.contentEquals(ov)) return false
        }
        return true
    }

    override fun hashCode(): Int {
        var r = transferSeq
        for ((k, v) in sealedHandsByPlayer.entries.sortedBy { it.key.value }) {
            r = 31 * r + k.hashCode()
            r = 31 * r + v.contentHashCode()
        }
        return r
    }
}

data class UnoRoundScoreBreakdown(
    val roundIndex: Int,
    val winnerPlayerId: PlayerId?,
    val pointsAwarded: Int,
    val opponentRemainingPoints: Map<PlayerId, Int>,
    val revealedRemainingHands: Map<PlayerId, List<UnoCard>>,
    val finishReasonFa: String
)

data class UnoLocalCardEntry(
    val slotRef: DeckSlotRef,
    val card: UnoCard,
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
        if (other !is UnoLocalCardEntry) return false
        return slotRef == other.slotRef && card == other.card && salt.contentEquals(other.salt)
    }

    override fun hashCode(): Int {
        var r = slotRef.hashCode()
        r = 31 * r + card.hashCode()
        r = 31 * r + salt.contentHashCode()
        return r
    }
}

typealias UnoLocalHandCard = UnoLocalCardEntry

data class UnoLocalHandView(
    val roundIndex: Int,
    val cards: List<UnoLocalCardEntry>
)

data class UnoMatchState(
    val matchId: String,
    val config: UnoConfig,
    val roundIndex: Int = 1,
    val phase: UnoPhase = UnoPhase.DEALING_PENDING,
    val seatOrder: List<PlayerId> = emptyList(),
    val activePlayerIds: Set<PlayerId> = emptySet(),
    val dealerPlayerId: PlayerId? = null,
    val dealerUnavailable: Boolean = false,
    val currentEpoch: UnoDeckEpochState? = null,
    val historicalEpochs: Map<Int, UnoDeckEpochState> = emptyMap(),
    val sealedInitialHandsByPlayer: Map<PlayerId, ByteArray> = emptyMap(),
    val drawDeliveries: List<UnoSealedDrawDelivery> = emptyList(),
    val transferDeliveries: List<UnoSealedTransferDelivery> = emptyList(),
    val handSlotRefsByPlayer: Map<PlayerId, List<DeckSlotRef>> = emptyMap(),
    val handCountsByPlayer: Map<PlayerId, Int> = emptyMap(),
    val discardPileSlots: List<DeckSlotRef> = emptyList(),
    val topDiscardCard: UnoCard? = null,
    val activeColor: UnoCardColor? = null,
    val playDirection: UnoPlayDirection = UnoPlayDirection.CLOCKWISE,
    val currentTurnPlayerId: PlayerId? = null,
    val pendingDrawCount: Int = 0,
    val pendingDrawCardValue: UnoCardValue? = null,
    val pendingSkipPassActive: Boolean = false,
    val pendingDrawRequest: UnoPendingDrawRequest? = null,
    val pendingHandTransfer: UnoPendingHandTransfer? = null,
    val drawnPlayableChoice: UnoDrawnPlayableChoice? = null,
    val pendingWildDrawFourChallenge: UnoWildDrawFourChallengeState? = null,
    val unoCalledPlayers: Set<PlayerId> = emptySet(),
    val unoVulnerablePlayerId: PlayerId? = null,
    val pendingRoundWinnerId: PlayerId? = null,
    val lastActionBannerFa: String? = null,
    val turnStartedAtLogicalMs: Long = 0L,
    val lastEventLogicalMs: Long = 0L,
    val turnCounter: Int = 0,
    val nextDrawSeq: Int = 1,
    val nextTransferSeq: Int = 1,
    val nextChallengeSeq: Int = 1,
    val cumulativeScores: Map<PlayerId, Int> = emptyMap(),
    val completedRounds: List<UnoRoundScoreBreakdown> = emptyList(),
    val standings: List<PlayerMatchStanding> = emptyList()
) {
    fun slotCommitmentFor(ref: DeckSlotRef): ByteArray? {
        val epochState = if (currentEpoch?.deckEpoch == ref.deckEpoch) {
            currentEpoch
        } else {
            historicalEpochs[ref.deckEpoch]
        }
        return epochState?.slotCommitments?.getOrNull(ref.slotIndex)
    }

    fun isPlayableCard(card: UnoCard, forDrawnOnlyCheck: Boolean = false): Boolean {
        val top = topDiscardCard ?: return false
        val color = activeColor ?: return false

        if (pendingWildDrawFourChallenge != null) {
            return if (config.effectiveStackPlus4OnPlus4 && !forDrawnOnlyCheck) {
                card.value == UnoCardValue.WILD_DRAW_FOUR
            } else {
                false
            }
        }

        if (pendingSkipPassActive) {
            return config.effectiveStackSkip && card.value == UnoCardValue.SKIP
        }

        if (pendingDrawCount > 0) {
            return when (pendingDrawCardValue) {
                UnoCardValue.DRAW_TWO -> {
                    (config.effectiveStackPlus2 && card.value == UnoCardValue.DRAW_TWO) ||
                        (config.effectiveStackPlus4OnPlus2 && card.value == UnoCardValue.WILD_DRAW_FOUR)
                }
                UnoCardValue.WILD_DRAW_FOUR -> {
                    config.effectiveStackPlus4OnPlus4 && card.value == UnoCardValue.WILD_DRAW_FOUR
                }
                else -> false
            }
        }

        if (card.value.isWild) return true
        return card.color == color || card.value == top.value
    }

    fun hasPlayableCardForPlayer(hand: List<UnoCard>): Boolean =
        hand.any { isPlayableCard(it) }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is UnoMatchState) return false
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
            transferDeliveries != other.transferDeliveries ||
            handSlotRefsByPlayer != other.handSlotRefsByPlayer ||
            handCountsByPlayer != other.handCountsByPlayer ||
            discardPileSlots != other.discardPileSlots ||
            topDiscardCard != other.topDiscardCard ||
            activeColor != other.activeColor ||
            playDirection != other.playDirection ||
            currentTurnPlayerId != other.currentTurnPlayerId ||
            pendingDrawCount != other.pendingDrawCount ||
            pendingDrawCardValue != other.pendingDrawCardValue ||
            pendingSkipPassActive != other.pendingSkipPassActive ||
            pendingDrawRequest != other.pendingDrawRequest ||
            pendingHandTransfer != other.pendingHandTransfer ||
            drawnPlayableChoice != other.drawnPlayableChoice ||
            pendingWildDrawFourChallenge != other.pendingWildDrawFourChallenge ||
            unoCalledPlayers != other.unoCalledPlayers ||
            unoVulnerablePlayerId != other.unoVulnerablePlayerId ||
            pendingRoundWinnerId != other.pendingRoundWinnerId ||
            lastActionBannerFa != other.lastActionBannerFa ||
            turnStartedAtLogicalMs != other.turnStartedAtLogicalMs ||
            lastEventLogicalMs != other.lastEventLogicalMs ||
            turnCounter != other.turnCounter ||
            nextDrawSeq != other.nextDrawSeq ||
            nextTransferSeq != other.nextTransferSeq ||
            nextChallengeSeq != other.nextChallengeSeq ||
            cumulativeScores != other.cumulativeScores ||
            completedRounds != other.completedRounds ||
            standings != other.standings
        ) {
            return false
        }
        if (sealedInitialHandsByPlayer.size != other.sealedInitialHandsByPlayer.size) return false
        for ((k, v) in sealedInitialHandsByPlayer) {
            val ov = other.sealedInitialHandsByPlayer[k] ?: return false
            if (!v.contentEquals(ov)) return false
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
        for ((k, v) in sealedInitialHandsByPlayer.entries.sortedBy { it.key.value }) {
            r = 31 * r + k.hashCode()
            r = 31 * r + v.contentHashCode()
        }
        r = 31 * r + drawDeliveries.hashCode()
        r = 31 * r + transferDeliveries.hashCode()
        r = 31 * r + handSlotRefsByPlayer.hashCode()
        r = 31 * r + handCountsByPlayer.hashCode()
        r = 31 * r + discardPileSlots.hashCode()
        r = 31 * r + (topDiscardCard?.hashCode() ?: 0)
        r = 31 * r + (activeColor?.hashCode() ?: 0)
        r = 31 * r + playDirection.hashCode()
        r = 31 * r + (currentTurnPlayerId?.hashCode() ?: 0)
        r = 31 * r + pendingDrawCount
        r = 31 * r + (pendingDrawCardValue?.hashCode() ?: 0)
        r = 31 * r + pendingSkipPassActive.hashCode()
        r = 31 * r + (pendingDrawRequest?.hashCode() ?: 0)
        r = 31 * r + (pendingHandTransfer?.hashCode() ?: 0)
        r = 31 * r + (drawnPlayableChoice?.hashCode() ?: 0)
        r = 31 * r + (pendingWildDrawFourChallenge?.hashCode() ?: 0)
        r = 31 * r + unoCalledPlayers.hashCode()
        r = 31 * r + (unoVulnerablePlayerId?.hashCode() ?: 0)
        r = 31 * r + (pendingRoundWinnerId?.hashCode() ?: 0)
        r = 31 * r + (lastActionBannerFa?.hashCode() ?: 0)
        r = 31 * r + turnStartedAtLogicalMs.hashCode()
        r = 31 * r + lastEventLogicalMs.hashCode()
        r = 31 * r + turnCounter
        r = 31 * r + nextDrawSeq
        r = 31 * r + nextTransferSeq
        r = 31 * r + nextChallengeSeq
        r = 31 * r + cumulativeScores.hashCode()
        r = 31 * r + completedRounds.hashCode()
        r = 31 * r + standings.hashCode()
        return r
    }
}
