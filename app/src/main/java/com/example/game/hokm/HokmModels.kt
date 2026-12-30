package com.example.game.hokm

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId
import com.example.security.ConstantTime

object HokmConstants {
    const val GAME_ID: String = "hokm"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 4

    const val HAKEM_INITIAL_CARDS: Int = 5
    const val CARDS_PER_PLAYER_2P_4P: Int = 13
    const val CARDS_PER_PLAYER_3P: Int = 17
    const val TOTAL_DECK_CARDS_2P_4P: Int = 52
    const val TOTAL_DECK_CARDS_3P: Int = 51
    const val TRICKS_TO_WIN_2P_4P: Int = 7
    const val THREE_PLAYER_KOT_MIN_TRICKS: Int = 9

    const val KEY_TARGET_MATCH_POINTS: String = "hokm_target_points"
    const val KEY_KOT_POINTS: String = "hokm_kot_points"
    const val KEY_HAKEM_KOT_POINTS: String = "hokm_hakem_kot_points"
    const val KEY_TURN_TIMER_SEC: String = "hokm_turn_timer_sec"

    val ALLOWED_TARGET_MATCH_POINTS: Set<Int> = setOf(3, 5, 7)
    val ALLOWED_KOT_POINTS: Set<Int> = setOf(1, 2, 3)
    val ALLOWED_HAKEM_KOT_POINTS: Set<Int> = setOf(2, 3, 4)
    val ALLOWED_TURN_TIMERS_SEC: Set<Int> = setOf(0, 20, 30, 45)

    const val DEFAULT_TARGET_MATCH_POINTS: Int = 7
    const val DEFAULT_KOT_POINTS: Int = 2
    const val DEFAULT_HAKEM_KOT_POINTS: Int = 3
    const val DEFAULT_TURN_TIMER_SEC: Int = 0

    fun cardsPerPlayer(playerCount: Int): Int = when (playerCount) {
        3 -> CARDS_PER_PLAYER_3P
        2, 4 -> CARDS_PER_PLAYER_2P_4P
        else -> throw IllegalArgumentException("Hokm supports 2..4 players, got $playerCount")
    }

    fun totalDeckSize(playerCount: Int): Int = when (playerCount) {
        3 -> TOTAL_DECK_CARDS_3P
        2, 4 -> TOTAL_DECK_CARDS_2P_4P
        else -> throw IllegalArgumentException("Hokm supports 2..4 players, got $playerCount")
    }

    fun deckCodesForPlayerCount(playerCount: Int): List<String> =
        deckCardsForPlayerCount(playerCount).map { it.toCode() }

    fun deckCardsForPlayerCount(playerCount: Int): List<StandardPlayingCard> = when (playerCount) {
        3 -> StandardPlayingCard.standardDeck52()
            .filterNot { it.rank == PlayingRank.TWO && it.suit == PlayingSuit.CLUBS }
        2, 4 -> StandardPlayingCard.standardDeck52()
        else -> throw IllegalArgumentException("Hokm supports 2..4 players, got $playerCount")
    }
}

data class HokmConfig(
    val targetMatchPoints: Int = HokmConstants.DEFAULT_TARGET_MATCH_POINTS,
    val kotPoints: Int = HokmConstants.DEFAULT_KOT_POINTS,
    val hakemKotPoints: Int = HokmConstants.DEFAULT_HAKEM_KOT_POINTS,
    val turnTimerSeconds: Int = HokmConstants.DEFAULT_TURN_TIMER_SEC
) {
    val turnTimerMs: Long?
        get() = if (turnTimerSeconds > 0) turnTimerSeconds * 1_000L else null

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in HokmConstants.MIN_PLAYERS..HokmConstants.MAX_PLAYERS) {
            errors += "بازی «حکم» برای ۲، ۳ یا ۴ بازیکن (تیمی ۲ به ۲) طراحی شده است."
        }
        if (targetMatchPoints !in HokmConstants.ALLOWED_TARGET_MATCH_POINTS) {
            errors += "تعداد دست لازم برای برد مسابقه باید ۳، ۵ یا ۷ باشد."
        }
        if (kotPoints !in HokmConstants.ALLOWED_KOT_POINTS) {
            errors += "امتیاز کُت باید بین ۱ تا ۳ باشد."
        }
        if (hakemKotPoints !in HokmConstants.ALLOWED_HAKEM_KOT_POINTS || hakemKotPoints < kotPoints) {
            errors += "امتیاز حاکم‌کُت باید بین ۲ تا ۴ و حداقل برابر امتیاز کُت باشد."
        }
        if (turnTimerSeconds !in HokmConstants.ALLOWED_TURN_TIMERS_SEC) {
            errors += "تایمر نوبت باید خاموش یا ۲۰، ۳۰ یا ۴۵ ثانیه باشد."
        }
        return if (errors.isEmpty()) {
            ConfigValidationResult.Valid
        } else {
            ConfigValidationResult.Invalid(errors)
        }
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        HokmConstants.KEY_TARGET_MATCH_POINTS to targetMatchPoints.toString(),
        HokmConstants.KEY_KOT_POINTS to kotPoints.toString(),
        HokmConstants.KEY_HAKEM_KOT_POINTS to hakemKotPoints.toString(),
        HokmConstants.KEY_TURN_TIMER_SEC to turnTimerSeconds.toString()
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<HokmConfig> = runCatching {
            val targetPoints = raw[HokmConstants.KEY_TARGET_MATCH_POINTS]?.toInt()
                ?: HokmConstants.DEFAULT_TARGET_MATCH_POINTS
            val kot = raw[HokmConstants.KEY_KOT_POINTS]?.toInt()
                ?: HokmConstants.DEFAULT_KOT_POINTS
            val hakemKot = raw[HokmConstants.KEY_HAKEM_KOT_POINTS]?.toInt()
                ?: HokmConstants.DEFAULT_HAKEM_KOT_POINTS
            val timerSec = raw[HokmConstants.KEY_TURN_TIMER_SEC]?.toInt()
                ?: HokmConstants.DEFAULT_TURN_TIMER_SEC
            HokmConfig(
                targetMatchPoints = targetPoints,
                kotPoints = kot,
                hakemKotPoints = hakemKot,
                turnTimerSeconds = timerSec
            )
        }
    }
}

enum class HokmPhase {
    HAND_DEAL_PENDING,
    TRUMP_SELECTION,
    REMAINING_DEAL_PENDING,
    PLAYING,
    HAND_RESULTS,
    MATCH_FINISHED
}

enum class HokmTeamId(
    val wireCode: String,
    val titleFa: String
) {
    TEAM_A("TEAM_A", "تیم الف"),
    TEAM_B("TEAM_B", "تیم ب");

    companion object {
        fun fromWireCode(code: String): HokmTeamId =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown HokmTeamId: $code")
    }
}

data class HokmHakemDrawStep(
    val playerId: PlayerId,
    val card: StandardPlayingCard
)

data class HokmEpochState(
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
        if (other !is HokmEpochState) return false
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

data class HokmSealedDealDelivery(
    val drawSeq: Int,
    val targetPlayerId: PlayerId,
    val slotRefs: List<DeckSlotRef>,
    val sealedHandCiphertext: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HokmSealedDealDelivery) return false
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

data class HokmLocalCardEntry(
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
        if (other !is HokmLocalCardEntry) return false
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

data class HokmLocalHandView(
    val handIndex: Int,
    val cards: List<HokmLocalCardEntry>
)

data class HokmPlayedCard(
    val playerId: PlayerId,
    val slotRef: DeckSlotRef,
    val card: StandardPlayingCard
)

data class HokmCompletedTrick(
    val trickNumber: Int,
    val cards: List<HokmPlayedCard>,
    val leadSuit: PlayingSuit,
    val winnerPlayerId: PlayerId,
    val winningCard: StandardPlayingCard,
    val turnCounterAtCompletion: Int
)

data class HokmHandBreakdown(
    val handIndex: Int,
    val isTeamMode: Boolean,
    val hakemPlayerId: PlayerId,
    val trumpSuit: PlayingSuit,
    val winningScorerKey: String?,
    val winningPlayerIds: List<PlayerId>,
    val pointsAwarded: Int,
    val isKot: Boolean,
    val isHakemKot: Boolean,
    val isDraw: Boolean,
    val tricksByScorer: Map<String, Int>,
    val cumulativeAfterHand: Map<String, Int>,
    val finishReasonFa: String
)

data class HokmMatchState(
    val matchId: String,
    val config: HokmConfig,
    val handIndex: Int = 1,
    val phase: HokmPhase = HokmPhase.HAND_DEAL_PENDING,
    val seatOrder: List<PlayerId> = emptyList(),
    val activePlayerIds: Set<PlayerId> = emptySet(),
    val teamAssignmentsByPlayer: Map<PlayerId, HokmTeamId> = emptyMap(),
    val dealerPlayerId: PlayerId? = null,
    val hakemPlayerId: PlayerId? = null,
    val hakemDrawSteps: List<HokmHakemDrawStep> = emptyList(),
    val trumpSuit: PlayingSuit? = null,
    val dealerUnavailable: Boolean = false,
    val currentEpoch: HokmEpochState? = null,
    val sealedInitialHandsByPlayer: Map<PlayerId, ByteArray> = emptyMap(),
    val remainingDealDeliveries: List<HokmSealedDealDelivery> = emptyList(),
    val nextDrawSeq: Int = 1,
    val handSlotRefsByPlayer: Map<PlayerId, List<DeckSlotRef>> = emptyMap(),
    val handCountsByPlayer: Map<PlayerId, Int> = emptyMap(),
    val voidSuitsByPlayer: Map<PlayerId, Set<PlayingSuit>> = emptyMap(),
    val currentTrick: List<HokmPlayedCard> = emptyList(),
    val completedTricksCount: Int = 0,
    val completedTricks: List<HokmCompletedTrick> = emptyList(),
    val lastCompletedTrick: HokmCompletedTrick? = null,
    val tricksWonByScorer: Map<String, Int> = emptyMap(),
    val tricksWonByPlayer: Map<PlayerId, Int> = emptyMap(),
    val currentTurnPlayerId: PlayerId? = null,
    val turnCounter: Int = 0,
    val phaseStartedAtLogicalMs: Long = 0L,
    val turnStartedAtLogicalMs: Long = 0L,
    val cumulativeScoresByScorer: Map<String, Int> = emptyMap(),
    val cumulativeScoresByPlayer: Map<PlayerId, Int> = emptyMap(),
    val completedHands: List<HokmHandBreakdown> = emptyList(),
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

    fun remainingTurnTimeMs(nowLogicalMs: Long): Long? {
        val limit = config.turnTimerMs ?: return null
        return when (phase) {
            HokmPhase.TRUMP_SELECTION ->
                (phaseStartedAtLogicalMs + limit - nowLogicalMs).coerceAtLeast(0L)
            HokmPhase.PLAYING ->
                (turnStartedAtLogicalMs + limit - nowLogicalMs).coerceAtLeast(0L)
            else -> null
        }
    }

    fun legalCardsToPlay(hand: List<StandardPlayingCard>): List<StandardPlayingCard> =
        HokmRules.legalCardsToPlay(hand, currentTrick)

    fun isCardLegalToPlay(card: StandardPlayingCard, hand: List<StandardPlayingCard>): Boolean =
        HokmRules.isCardLegalToPlay(card, hand, currentTrick)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HokmMatchState) return false
        if (matchId != other.matchId ||
            config != other.config ||
            handIndex != other.handIndex ||
            phase != other.phase ||
            seatOrder != other.seatOrder ||
            activePlayerIds != other.activePlayerIds ||
            teamAssignmentsByPlayer != other.teamAssignmentsByPlayer ||
            dealerPlayerId != other.dealerPlayerId ||
            hakemPlayerId != other.hakemPlayerId ||
            hakemDrawSteps != other.hakemDrawSteps ||
            trumpSuit != other.trumpSuit ||
            dealerUnavailable != other.dealerUnavailable ||
            currentEpoch != other.currentEpoch ||
            remainingDealDeliveries != other.remainingDealDeliveries ||
            nextDrawSeq != other.nextDrawSeq ||
            handSlotRefsByPlayer != other.handSlotRefsByPlayer ||
            handCountsByPlayer != other.handCountsByPlayer ||
            voidSuitsByPlayer != other.voidSuitsByPlayer ||
            currentTrick != other.currentTrick ||
            completedTricksCount != other.completedTricksCount ||
            completedTricks != other.completedTricks ||
            lastCompletedTrick != other.lastCompletedTrick ||
            tricksWonByScorer != other.tricksWonByScorer ||
            tricksWonByPlayer != other.tricksWonByPlayer ||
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
        r = 31 * r + (hakemPlayerId?.hashCode() ?: 0)
        r = 31 * r + hakemDrawSteps.hashCode()
        r = 31 * r + (trumpSuit?.hashCode() ?: 0)
        r = 31 * r + dealerUnavailable.hashCode()
        r = 31 * r + (currentEpoch?.hashCode() ?: 0)
        r = 31 * r + sealedInitialHandsByPlayer.entries
            .sortedBy { it.key.value }
            .fold(1) { acc, e -> 31 * (31 * acc + e.key.hashCode()) + e.value.contentHashCode() }
        r = 31 * r + remainingDealDeliveries.hashCode()
        r = 31 * r + nextDrawSeq
        r = 31 * r + handSlotRefsByPlayer.hashCode()
        r = 31 * r + handCountsByPlayer.hashCode()
        r = 31 * r + voidSuitsByPlayer.hashCode()
        r = 31 * r + currentTrick.hashCode()
        r = 31 * r + completedTricksCount
        r = 31 * r + completedTricks.hashCode()
        r = 31 * r + (lastCompletedTrick?.hashCode() ?: 0)
        r = 31 * r + tricksWonByScorer.hashCode()
        r = 31 * r + tricksWonByPlayer.hashCode()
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
 * قوانین خالص حکم: ترتیب قدرت کارت‌ها (`A > K > Q > J > 10..2`)، رعایت خال زمینه و تشخیص برنده دست.
 */
object HokmRules {

    fun rankStrength(rank: PlayingRank): Int = when (rank) {
        PlayingRank.ACE -> 14
        PlayingRank.KING -> 13
        PlayingRank.QUEEN -> 12
        PlayingRank.JACK -> 11
        else -> rank.numericOrder
    }

    fun legalCardsToPlay(
        hand: List<StandardPlayingCard>,
        currentTrick: List<HokmPlayedCard>
    ): List<StandardPlayingCard> {
        if (currentTrick.isEmpty()) return hand
        val leadSuit = currentTrick.first().card.suit
        val matchingSuit = hand.filter { it.suit == leadSuit }
        return if (matchingSuit.isNotEmpty()) matchingSuit else hand
    }

    fun legalEntries(
        handEntries: List<HokmLocalCardEntry>,
        currentTrick: List<HokmPlayedCard>
    ): List<HokmLocalCardEntry> {
        if (currentTrick.isEmpty()) return handEntries
        val leadSuit = currentTrick.first().card.suit
        val matchingSuit = handEntries.filter { it.card.suit == leadSuit }
        return if (matchingSuit.isNotEmpty()) matchingSuit else handEntries
    }

    fun isCardLegalToPlay(
        card: StandardPlayingCard,
        hand: List<StandardPlayingCard>,
        currentTrick: List<HokmPlayedCard>
    ): Boolean {
        if (card !in hand) return false
        if (currentTrick.isEmpty()) return true
        val leadSuit = currentTrick.first().card.suit
        if (card.suit == leadSuit) return true
        return hand.none { it.suit == leadSuit }
    }

    fun cardBeats(
        candidate: StandardPlayingCard,
        currentBest: StandardPlayingCard,
        leadSuit: PlayingSuit,
        trumpSuit: PlayingSuit
    ): Boolean {
        val candidateIsTrump = candidate.suit == trumpSuit
        val bestIsTrump = currentBest.suit == trumpSuit
        return when {
            candidateIsTrump && !bestIsTrump -> true
            !candidateIsTrump && bestIsTrump -> false
            candidateIsTrump && bestIsTrump ->
                rankStrength(candidate.rank) > rankStrength(currentBest.rank)
            candidate.suit == leadSuit && currentBest.suit == leadSuit ->
                rankStrength(candidate.rank) > rankStrength(currentBest.rank)
            candidate.suit == leadSuit && currentBest.suit != leadSuit -> true
            else -> false
        }
    }

    fun resolveTrickWinner(
        trick: List<HokmPlayedCard>,
        trumpSuit: PlayingSuit
    ): HokmPlayedCard {
        require(trick.isNotEmpty()) { "Trick must not be empty" }
        val leadSuit = trick.first().card.suit
        var best = trick.first()
        for (i in 1 until trick.size) {
            val play = trick[i]
            if (cardBeats(play.card, best.card, leadSuit, trumpSuit)) {
                best = play
            }
        }
        return best
    }

    fun sortHandForDisplay(
        hand: List<HokmLocalCardEntry>,
        trumpSuit: PlayingSuit?
    ): List<HokmLocalCardEntry> {
        val suitOrder = when (trumpSuit) {
            PlayingSuit.SPADES -> listOf(PlayingSuit.SPADES, PlayingSuit.HEARTS, PlayingSuit.CLUBS, PlayingSuit.DIAMONDS)
            PlayingSuit.HEARTS -> listOf(PlayingSuit.HEARTS, PlayingSuit.SPADES, PlayingSuit.DIAMONDS, PlayingSuit.CLUBS)
            PlayingSuit.CLUBS -> listOf(PlayingSuit.CLUBS, PlayingSuit.DIAMONDS, PlayingSuit.SPADES, PlayingSuit.HEARTS)
            PlayingSuit.DIAMONDS -> listOf(PlayingSuit.DIAMONDS, PlayingSuit.CLUBS, PlayingSuit.HEARTS, PlayingSuit.SPADES)
            null -> listOf(PlayingSuit.SPADES, PlayingSuit.HEARTS, PlayingSuit.CLUBS, PlayingSuit.DIAMONDS)
        }
        return hand.sortedWith(
            compareBy<HokmLocalCardEntry> { suitOrder.indexOf(it.card.suit) }
                .thenByDescending { rankStrength(it.card.rank) }
                .thenBy { it.slotRef.slotIndex }
        )
    }
}
