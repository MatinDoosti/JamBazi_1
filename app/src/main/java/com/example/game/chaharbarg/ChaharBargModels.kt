package com.example.game.chaharbarg

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId
import com.example.security.ConstantTime

object ChaharBargConstants {
    const val GAME_ID: String = "chahar_barg"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 4
    const val CARDS_PER_WAVE: Int = 4
    const val OPENING_TABLE_CARDS: Int = 4
    const val TOTAL_DECK_CARDS: Int = 52

    const val KEY_MODE: String = "cb_mode"
    const val KEY_TARGET_WIN_SCORE: String = "cb_target_score"
    const val KEY_ALLOW_JACK_SUR_TEN: String = "cb_allow_jack_sur_ten"
    const val KEY_STRICT_SINGLE_JACK_SUR: String = "cb_strict_single_jack_sur"
    const val KEY_CANCEL_OPPONENT_SUR: String = "cb_cancel_opponent_sur"
    const val KEY_ALLOW_SUR_LAST_CARD_WAVE: String = "cb_allow_sur_last_card_wave"
    const val KEY_ALLOW_SUR_FINAL_WAVE: String = "cb_allow_sur_final_wave"
    const val KEY_LIMIT_MAX_THREE_CAPTURE: String = "cb_limit_max_three_capture"
    const val KEY_TURN_TIMER_SEC: String = "cb_turn_timer_sec"

    val ALLOWED_TARGET_SCORES: Set<Int> = setOf(0, 62, 63, 64, 65, 100, 104)
    val ALLOWED_TURN_TIMERS_SEC: Set<Int> = setOf(0, 20, 30, 45)

    const val DEFAULT_TARGET_WIN_SCORE: Int = 64
    const val DEFAULT_TURN_TIMER_SEC: Int = 0

    const val SUR_STANDARD_POINTS: Int = 5
    const val SUR_JACK_POINTS: Int = 10
    const val SUR_DISABLE_THRESHOLD_62: Int = 50

    const val MOST_CLUBS_POINTS: Int = 7
    const val TEN_DIAMONDS_POINTS: Int = 3
    const val TWO_CLUBS_POINTS: Int = 2
    const val ACE_POINTS: Int = 1
    const val JACK_POINTS: Int = 1

    fun wavesForPlayerCount(playerCount: Int): Int {
        require(playerCount in MIN_PLAYERS..MAX_PLAYERS) {
            "Chahar Barg requires 2..4 players, got $playerCount"
        }
        return (TOTAL_DECK_CARDS - OPENING_TABLE_CARDS) / (playerCount * CARDS_PER_WAVE)
    }
}

enum class ChaharBargMode(
    val wireCode: String,
    val titleFa: String,
    val shortSummaryFa: String
) {
    CLASSIC_62(
        wireCode = "CLASSIC_62",
        titleFa = "کلاسیک (امتیازی)",
        shortSummaryFa = "قوانین اصیل چهاربرگ / پاسور با هدف پیشنهادی ۶۴ امتیاز (یا ۶۲/۶۳/۶۵/۱۰۰) و قفل سور از امتیاز ۵۰."
    ),
    COMPETITIVE_104(
        wireCode = "COMPETITIVE_104",
        titleFa = "رقابتی ۱۰۴ امتیازی",
        shortSummaryFa = "مسابقه چنددستی رقابتی تا ۱۰۴ امتیاز بدون توقف سور پیش از پایان بازی."
    ),
    OPEN_FACE(
        wireCode = "OPEN_FACE",
        titleFa = "چهاربرگ روباز",
        shortSummaryFa = "در آغاز هر موج ۴کارتی، هر بازیکن یک کارت از دست خود را برای همگان رو می‌کند تا استراتژی جمع و سور اوج بگیرد."
    );

    companion object {
        fun fromWireCode(code: String?): ChaharBargMode? =
            entries.firstOrNull { it.wireCode == code }
    }
}

data class ChaharBargConfig(
    val mode: ChaharBargMode = ChaharBargMode.CLASSIC_62,
    val targetWinScore: Int = ChaharBargConstants.DEFAULT_TARGET_WIN_SCORE,
    val allowJackSurTenPoints: Boolean = false,
    val limitMaxThreeCardsPerCapture: Boolean = false,
    val turnTimerSeconds: Int = ChaharBargConstants.DEFAULT_TURN_TIMER_SEC,
    val requireSingleJackForJackSur: Boolean = false,
    val cancelOpponentSurOnSur: Boolean = false,
    val allowSurOnLastCardOfWave: Boolean = true,
    val allowSurOnFinalWave: Boolean = false
) {
    val allowJackSur: Boolean
        get() = allowJackSurTenPoints

    val turnTimerMs: Long?
        get() = if (turnTimerSeconds > 0) turnTimerSeconds * 1_000L else null

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in ChaharBargConstants.MIN_PLAYERS..ChaharBargConstants.MAX_PLAYERS) {
            errors += "بازی «چهاربرگ / پاسور» برای ۲، ۳ یا ۴ بازیکن (تیمی ۲ به ۲) طراحی شده است."
        }
        if (targetWinScore !in ChaharBargConstants.ALLOWED_TARGET_SCORES) {
            errors += "سقف امتیاز پایان باید تک‌دستی (۰)، ۶۲، ۶۳، ۶۴، ۶۵، ۱۰۰ یا ۱۰۴ باشد."
        }
        if (turnTimerSeconds !in ChaharBargConstants.ALLOWED_TURN_TIMERS_SEC) {
            errors += "تایمر نوبت باید خاموش یا ۲۰، ۳۰ یا ۴۵ ثانیه باشد."
        }
        return if (errors.isEmpty()) {
            ConfigValidationResult.Valid
        } else {
            ConfigValidationResult.Invalid(errors)
        }
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        ChaharBargConstants.KEY_MODE to mode.wireCode,
        ChaharBargConstants.KEY_TARGET_WIN_SCORE to targetWinScore.toString(),
        ChaharBargConstants.KEY_ALLOW_JACK_SUR_TEN to allowJackSurTenPoints.toString(),
        ChaharBargConstants.KEY_STRICT_SINGLE_JACK_SUR to requireSingleJackForJackSur.toString(),
        ChaharBargConstants.KEY_CANCEL_OPPONENT_SUR to cancelOpponentSurOnSur.toString(),
        ChaharBargConstants.KEY_ALLOW_SUR_LAST_CARD_WAVE to allowSurOnLastCardOfWave.toString(),
        ChaharBargConstants.KEY_ALLOW_SUR_FINAL_WAVE to allowSurOnFinalWave.toString(),
        ChaharBargConstants.KEY_LIMIT_MAX_THREE_CAPTURE to limitMaxThreeCardsPerCapture.toString(),
        ChaharBargConstants.KEY_TURN_TIMER_SEC to turnTimerSeconds.toString()
    )

    companion object {
        fun presetForMode(mode: ChaharBargMode): ChaharBargConfig = when (mode) {
            ChaharBargMode.CLASSIC_62 -> ChaharBargConfig(
                mode = mode,
                targetWinScore = 64,
                requireSingleJackForJackSur = true
            )
            ChaharBargMode.COMPETITIVE_104 -> ChaharBargConfig(
                mode = mode,
                targetWinScore = 104,
                requireSingleJackForJackSur = true
            )
            ChaharBargMode.OPEN_FACE -> ChaharBargConfig(
                mode = mode,
                targetWinScore = 64,
                requireSingleJackForJackSur = true
            )
        }

        fun fromRawConfigMap(raw: Map<String, String>): Result<ChaharBargConfig> = runCatching {
            val mode = raw[ChaharBargConstants.KEY_MODE]?.let {
                ChaharBargMode.fromWireCode(it)
                    ?: throw IllegalArgumentException("Unknown cb_mode: $it")
            } ?: ChaharBargMode.CLASSIC_62
            val defaultScore = if (mode == ChaharBargMode.COMPETITIVE_104) 104 else 64
            val targetScore = raw[ChaharBargConstants.KEY_TARGET_WIN_SCORE]?.toInt() ?: defaultScore
            val allowJackSur = raw[ChaharBargConstants.KEY_ALLOW_JACK_SUR_TEN]?.toBooleanStrict() ?: false
            val strictSingleJack = raw[ChaharBargConstants.KEY_STRICT_SINGLE_JACK_SUR]?.toBooleanStrict() ?: false
            val cancelOppSur = raw[ChaharBargConstants.KEY_CANCEL_OPPONENT_SUR]?.toBooleanStrict() ?: false
            val allowSurLastCardWave = raw[ChaharBargConstants.KEY_ALLOW_SUR_LAST_CARD_WAVE]?.toBooleanStrict() ?: true
            val allowSurFinalWave = raw[ChaharBargConstants.KEY_ALLOW_SUR_FINAL_WAVE]?.toBooleanStrict() ?: false
            val limitMaxThree = raw[ChaharBargConstants.KEY_LIMIT_MAX_THREE_CAPTURE]?.toBooleanStrict() ?: false
            val timerSec = raw[ChaharBargConstants.KEY_TURN_TIMER_SEC]?.toInt()
                ?: ChaharBargConstants.DEFAULT_TURN_TIMER_SEC

            ChaharBargConfig(
                mode = mode,
                targetWinScore = targetScore,
                allowJackSurTenPoints = allowJackSur,
                limitMaxThreeCardsPerCapture = limitMaxThree,
                turnTimerSeconds = timerSec,
                requireSingleJackForJackSur = strictSingleJack,
                cancelOpponentSurOnSur = cancelOppSur,
                allowSurOnLastCardOfWave = allowSurLastCardWave,
                allowSurOnFinalWave = allowSurFinalWave
            )
        }
    }
}

enum class ChaharBargPhase {
    HAND_DEAL_PENDING,
    WAVE_ROUBAZ_EXPOSE,
    PLAYING,
    WAVE_DEAL_PENDING,
    HAND_RESULTS,
    MATCH_FINISHED
}

enum class ChaharBargTeamId(
    val wireCode: String,
    val titleFa: String
) {
    TEAM_A("TEAM_A", "تیم الف"),
    TEAM_B("TEAM_B", "تیم ب");

    companion object {
        fun fromWireCode(code: String): ChaharBargTeamId =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown ChaharBargTeamId: $code")
    }
}

data class ChaharBargSlotCard(
    val slotRef: DeckSlotRef,
    val card: StandardPlayingCard
)

data class ChaharBargEpochState(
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
        if (other !is ChaharBargEpochState) return false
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

data class ChaharBargSealedWaveDelivery(
    val drawSeq: Int,
    val targetPlayerId: PlayerId,
    val slotRefs: List<DeckSlotRef>,
    val sealedHandCiphertext: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ChaharBargSealedWaveDelivery) return false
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

data class ChaharBargScorerHandBreakdown(
    val scorerKey: String,
    val titleFa: String,
    val memberPlayerIds: List<PlayerId>,
    val capturedCount: Int,
    val clubCount: Int,
    val mostClubsPoints: Int,
    val hasTenDiamonds: Boolean,
    val hasTwoClubs: Boolean,
    val aceCount: Int,
    val jackCount: Int,
    val normalSurCount: Int,
    val jackSurCount: Int,
    val handTotalPoints: Int,
    val cumulativeAfterHand: Int
)

data class ChaharBargHandScoreBreakdown(
    val handIndex: Int,
    val isTeamMode: Boolean,
    val lastCapturerScorerKey: String?,
    val leftoverTableCardsSwept: List<StandardPlayingCard>,
    val scorerBreakdowns: List<ChaharBargScorerHandBreakdown>,
    val finishReasonFa: String
)

data class ChaharBargLocalCardEntry(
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
        if (other !is ChaharBargLocalCardEntry) return false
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

data class ChaharBargLocalHandView(
    val handIndex: Int,
    val cards: List<ChaharBargLocalCardEntry>
)

data class ChaharBargLastSurEvent(
    val playerId: PlayerId,
    val scorerKey: String,
    val pointsAwarded: Int,
    val isJackSur: Boolean,
    val waveIndex: Int,
    val turnCounter: Int,
    val cancelledOpponentSur: Boolean = false
)

data class ChaharBargMatchState(
    val matchId: String,
    val config: ChaharBargConfig,
    val handIndex: Int = 1,
    val phase: ChaharBargPhase = ChaharBargPhase.HAND_DEAL_PENDING,
    val seatOrder: List<PlayerId> = emptyList(),
    val activePlayerIds: Set<PlayerId> = emptySet(),
    val teamAssignmentsByPlayer: Map<PlayerId, ChaharBargTeamId> = emptyMap(),
    val dealerPlayerId: PlayerId? = null,
    val startingPlayerId: PlayerId? = null,
    val dealerUnavailable: Boolean = false,
    val currentEpoch: ChaharBargEpochState? = null,
    val sealedInitialHandsByPlayer: Map<PlayerId, ByteArray> = emptyMap(),
    val waveDeliveries: List<ChaharBargSealedWaveDelivery> = emptyList(),
    val currentWaveIndex: Int = 1,
    val totalWavesInHand: Int = 0,
    val nextDrawSeq: Int = 1,
    val handSlotRefsByPlayer: Map<PlayerId, List<DeckSlotRef>> = emptyMap(),
    val handCountsByPlayer: Map<PlayerId, Int> = emptyMap(),
    val roubazExposedCardsByPlayer: Map<PlayerId, ChaharBargSlotCard> = emptyMap(),
    val tableCards: List<ChaharBargSlotCard> = emptyList(),
    val capturedCardsByScorer: Map<String, List<StandardPlayingCard>> = emptyMap(),
    val normalSurCountsByScorer: Map<String, Int> = emptyMap(),
    val jackSurCountsByScorer: Map<String, Int> = emptyMap(),
    val lastCapturerScorerKey: String? = null,
    val lastSurEvent: ChaharBargLastSurEvent? = null,
    val currentTurnPlayerId: PlayerId? = null,
    val turnCounter: Int = 0,
    val phaseStartedAtLogicalMs: Long = 0L,
    val turnStartedAtLogicalMs: Long = 0L,
    val cumulativeScoresByScorer: Map<String, Int> = emptyMap(),
    val cumulativeScoresByPlayer: Map<PlayerId, Int> = emptyMap(),
    val completedHands: List<ChaharBargHandScoreBreakdown> = emptyList(),
    val standings: List<PlayerMatchStanding> = emptyList(),
    val lastEventLogicalMs: Long = 0L,
    val lastActionBannerFa: String = ""
) {
    val isTeamMode: Boolean
        get() = teamAssignmentsByPlayer.isNotEmpty()

    fun scorerKeyFor(playerId: PlayerId): String =
        teamAssignmentsByPlayer[playerId]?.wireCode ?: playerId.value

    fun slotCommitmentFor(slotRef: DeckSlotRef): ByteArray? {
        val epoch = currentEpoch ?: return null
        if (epoch.deckEpoch != slotRef.deckEpoch) return null
        return epoch.slotCommitments.getOrNull(slotRef.slotIndex)
    }

    fun remainingDeckCardsCount(): Int = currentEpoch?.remainingDrawSlots ?: 0

    fun remainingTurnTimeMs(nowLogicalMs: Long): Long? {
        val limit = config.turnTimerMs ?: return null
        return when (phase) {
            ChaharBargPhase.WAVE_ROUBAZ_EXPOSE ->
                (phaseStartedAtLogicalMs + limit - nowLogicalMs).coerceAtLeast(0L)
            ChaharBargPhase.PLAYING ->
                (turnStartedAtLogicalMs + limit - nowLogicalMs).coerceAtLeast(0L)
            else -> null
        }
    }

    fun isCaptureSubsetValid(
        playedCard: StandardPlayingCard,
        selectedTableSlotRefs: List<DeckSlotRef>
    ): Boolean = ChaharBargCaptureRules.isCaptureSubsetValid(
        playedCard = playedCard,
        tableCards = tableCards,
        selectedTableSlotRefs = selectedTableSlotRefs,
        limitMaxThreeCardsPerCapture = config.limitMaxThreeCardsPerCapture
    )

    fun legalCaptureOptionsFor(playedCard: StandardPlayingCard): List<List<DeckSlotRef>> =
        ChaharBargCaptureRules.allLegalCaptureSubsets(
            playedCard = playedCard,
            tableCards = tableCards,
            limitMaxThreeCardsPerCapture = config.limitMaxThreeCardsPerCapture
        )

    fun canDropCard(playedCard: StandardPlayingCard): Boolean =
        ChaharBargCaptureRules.canDropCard(playedCard, tableCards)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ChaharBargMatchState) return false
        if (matchId != other.matchId ||
            config != other.config ||
            handIndex != other.handIndex ||
            phase != other.phase ||
            seatOrder != other.seatOrder ||
            activePlayerIds != other.activePlayerIds ||
            teamAssignmentsByPlayer != other.teamAssignmentsByPlayer ||
            dealerPlayerId != other.dealerPlayerId ||
            startingPlayerId != other.startingPlayerId ||
            dealerUnavailable != other.dealerUnavailable ||
            currentEpoch != other.currentEpoch ||
            waveDeliveries != other.waveDeliveries ||
            currentWaveIndex != other.currentWaveIndex ||
            totalWavesInHand != other.totalWavesInHand ||
            nextDrawSeq != other.nextDrawSeq ||
            handSlotRefsByPlayer != other.handSlotRefsByPlayer ||
            handCountsByPlayer != other.handCountsByPlayer ||
            roubazExposedCardsByPlayer != other.roubazExposedCardsByPlayer ||
            tableCards != other.tableCards ||
            capturedCardsByScorer != other.capturedCardsByScorer ||
            normalSurCountsByScorer != other.normalSurCountsByScorer ||
            jackSurCountsByScorer != other.jackSurCountsByScorer ||
            lastCapturerScorerKey != other.lastCapturerScorerKey ||
            lastSurEvent != other.lastSurEvent ||
            currentTurnPlayerId != other.currentTurnPlayerId ||
            turnCounter != other.turnCounter ||
            phaseStartedAtLogicalMs != other.phaseStartedAtLogicalMs ||
            turnStartedAtLogicalMs != other.turnStartedAtLogicalMs ||
            cumulativeScoresByScorer != other.cumulativeScoresByScorer ||
            cumulativeScoresByPlayer != other.cumulativeScoresByPlayer ||
            completedHands != other.completedHands ||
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
        r = 31 * r + handIndex
        r = 31 * r + phase.hashCode()
        r = 31 * r + seatOrder.hashCode()
        r = 31 * r + activePlayerIds.hashCode()
        r = 31 * r + teamAssignmentsByPlayer.hashCode()
        r = 31 * r + (dealerPlayerId?.hashCode() ?: 0)
        r = 31 * r + (startingPlayerId?.hashCode() ?: 0)
        r = 31 * r + dealerUnavailable.hashCode()
        r = 31 * r + (currentEpoch?.hashCode() ?: 0)
        r = 31 * r + sealedInitialHandsByPlayer.entries
            .sortedBy { it.key.value }
            .fold(1) { acc, e -> 31 * (31 * acc + e.key.hashCode()) + e.value.contentHashCode() }
        r = 31 * r + waveDeliveries.hashCode()
        r = 31 * r + currentWaveIndex
        r = 31 * r + totalWavesInHand
        r = 31 * r + nextDrawSeq
        r = 31 * r + handSlotRefsByPlayer.hashCode()
        r = 31 * r + handCountsByPlayer.hashCode()
        r = 31 * r + roubazExposedCardsByPlayer.hashCode()
        r = 31 * r + tableCards.hashCode()
        r = 31 * r + capturedCardsByScorer.hashCode()
        r = 31 * r + normalSurCountsByScorer.hashCode()
        r = 31 * r + jackSurCountsByScorer.hashCode()
        r = 31 * r + (lastCapturerScorerKey?.hashCode() ?: 0)
        r = 31 * r + (lastSurEvent?.hashCode() ?: 0)
        r = 31 * r + (currentTurnPlayerId?.hashCode() ?: 0)
        r = 31 * r + turnCounter
        r = 31 * r + phaseStartedAtLogicalMs.hashCode()
        r = 31 * r + turnStartedAtLogicalMs.hashCode()
        r = 31 * r + cumulativeScoresByScorer.hashCode()
        r = 31 * r + cumulativeScoresByPlayer.hashCode()
        r = 31 * r + completedHands.hashCode()
        r = 31 * r + standings.hashCode()
        r = 31 * r + lastEventLogicalMs.hashCode()
        r = 31 * r + lastActionBannerFa.hashCode()
        return r
    }
}

/**
 * قوانین خالص جمع‌آوری کارت‌ها (Sum-to-11، بی‌بی/شاه، جارو کردن با سرباز و محدودیت ۳ کارت).
 */
object ChaharBargCaptureRules {

    fun isNumeric(rank: PlayingRank): Boolean = rank.numericOrder in 1..10

    fun isCaptureSubsetValid(
        playedCard: StandardPlayingCard,
        tableCards: List<ChaharBargSlotCard>,
        selectedTableSlotRefs: List<DeckSlotRef>,
        limitMaxThreeCardsPerCapture: Boolean
    ): Boolean {
        val uniqueSelected = selectedTableSlotRefs.distinct()
        if (uniqueSelected.size != selectedTableSlotRefs.size) return false

        val tableByRef = tableCards.associateBy { it.slotRef }
        val selectedTableCards = uniqueSelected.map { ref ->
            tableByRef[ref] ?: return false
        }

        if (playedCard.rank == PlayingRank.JACK) {
            val jackCapturable = jackCapturableSlotRefs(tableCards)
            if (jackCapturable.isEmpty()) {
                return selectedTableCards.isEmpty()
            }
            return uniqueSelected.toSet() == jackCapturable.toSet()
        }

        if (selectedTableCards.isEmpty()) {
            return true
        }

        return when (playedCard.rank) {
            PlayingRank.QUEEN ->
                selectedTableCards.size == 1 && selectedTableCards.first().card.rank == PlayingRank.QUEEN
            PlayingRank.KING ->
                selectedTableCards.size == 1 && selectedTableCards.first().card.rank == PlayingRank.KING
            PlayingRank.JACK -> false
            else -> {
                if (limitMaxThreeCardsPerCapture && selectedTableCards.size > 3) {
                    return false
                }
                if (selectedTableCards.any { !isNumeric(it.card.rank) }) {
                    return false
                }
                val sum = playedCard.rank.numericOrder + selectedTableCards.sumOf { it.card.rank.numericOrder }
                sum == 11
            }
        }
    }

    fun jackCapturableSlotRefs(tableCards: List<ChaharBargSlotCard>): List<DeckSlotRef> =
        tableCards
            .filter { it.card.rank != PlayingRank.QUEEN && it.card.rank != PlayingRank.KING }
            .map { it.slotRef }

    fun canDropCard(
        playedCard: StandardPlayingCard,
        tableCards: List<ChaharBargSlotCard>
    ): Boolean {
        if (playedCard.rank == PlayingRank.JACK) {
            return jackCapturableSlotRefs(tableCards).isEmpty()
        }
        return true
    }

    fun allLegalCaptureSubsets(
        playedCard: StandardPlayingCard,
        tableCards: List<ChaharBargSlotCard>,
        limitMaxThreeCardsPerCapture: Boolean
    ): List<List<DeckSlotRef>> {
        return when (playedCard.rank) {
            PlayingRank.JACK -> {
                val refs = jackCapturableSlotRefs(tableCards)
                if (refs.isEmpty()) emptyList() else listOf(refs)
            }
            PlayingRank.QUEEN -> tableCards
                .filter { it.card.rank == PlayingRank.QUEEN }
                .map { listOf(it.slotRef) }
            PlayingRank.KING -> tableCards
                .filter { it.card.rank == PlayingRank.KING }
                .map { listOf(it.slotRef) }
            else -> {
                val needed = 11 - playedCard.rank.numericOrder
                if (needed <= 0) return emptyList()
                val numericTable = tableCards.filter { isNumeric(it.card.rank) }
                val maxPick = if (limitMaxThreeCardsPerCapture) 3 else numericTable.size
                val results = ArrayList<List<DeckSlotRef>>()
                val path = ArrayList<DeckSlotRef>()

                fun dfs(startIdx: Int, remainingSum: Int) {
                    if (remainingSum == 0) {
                        if (path.isNotEmpty()) {
                            results += path.toList()
                        }
                        return
                    }
                    if (path.size >= maxPick) return
                    for (i in startIdx until numericTable.size) {
                        val candidate = numericTable[i]
                        val v = candidate.card.rank.numericOrder
                        if (v <= remainingSum) {
                            path += candidate.slotRef
                            dfs(i + 1, remainingSum - v)
                            path.removeAt(path.lastIndex)
                        }
                    }
                }
                dfs(0, needed)
                results
            }
        }
    }
}
