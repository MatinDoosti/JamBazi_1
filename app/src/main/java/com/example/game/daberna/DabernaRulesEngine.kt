package com.example.game.daberna

import com.example.game.core.PlayerMatchStanding
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import java.nio.ByteBuffer
import kotlin.random.Random

/**
 * موتور قوانین قطعی بازی «دبرنا».
 */
object DabernaRulesEngine {

    fun seedToLong(seed: ByteArray): Long {
        if (seed.isEmpty()) return 0xDAB39A5EEDL
        val buf = ByteBuffer.wrap(ByteArray(8).also { dst ->
            seed.copyInto(dst, startIndex = 0, endIndex = minOf(seed.size, 8))
        })
        return buf.long xor seed.size.toLong() * 31L
    }

    fun createInitialState(
        config: DabernaRulesConfig,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray,
        matchId: String = "daberna"
    ): DabernaMatchState {
        val baseSeed = seedToLong(matchSeed)
        val drawRng = Random(baseSeed xor 0x5A5A5A5AL)
        val fullPool = (1..config.variant.maxNumber).toList().shuffled(drawRng)

        val playerStates = if (config.partyCallerMode) {
            emptyList()
        } else {
            val cardsPerPlayer = config.effectiveCardsPerPlayer
            val totalCardsNeeded = participants.size * cardsPerPlayer
            val allUniqueCards = DabernaCardGenerator.generateUniqueCards(
                variant = config.variant,
                count = totalCardsNeeded,
                seed = baseSeed xor 0x1F2E3D4CL
            )
            participants.mapIndexed { seatIdx, p ->
                val slice = allUniqueCards.subList(seatIdx * cardsPerPlayer, (seatIdx + 1) * cardsPerPlayer)
                    .mapIndexed { localIdx, card -> card.copy(cardIndex = localIdx) }
                DabernaPlayerState(
                    playerId = p.playerId,
                    displayName = p.displayName,
                    seatIndex = seatIdx,
                    cards = slice,
                    markedNumbersByCard = List(slice.size) { emptySet() }
                )
            }
        }

        val initialStandings = buildStandings(playerStates, winnerPlayerId = null)
        return DabernaMatchState(
            matchId = matchId,
            config = config,
            phase = DabernaPhase.WAITING_DRAW,
            participants = participants,
            players = playerStates,
            drawPool = fullPool,
            drawnNumbers = emptyList(),
            currentTile = null,
            autoDrawEnabled = config.autoDrawEnabled,
            standings = initialStandings,
            lastActionEventFa = if (config.partyCallerMode) {
                "کیسه مهره‌ها آماده است! برای کشیدن اولین مهره ضربه بزنید."
            } else {
                "کارت‌های دبرنا پخش شدند! منتظر اولین مهره..."
            }
        )
    }

    sealed interface TransitionResult {
        data class Ok(val newState: DabernaMatchState, val eventSummaryFa: String) : TransitionResult
        data class Rejected(val reasonFa: String, val updatedState: DabernaMatchState? = null) : TransitionResult
    }

    /**
     * کشیدن مهره بعدی از کیسه چوبی.
     * در حالت `AUTO` (غیر از میزبان کارت‌های کاغذی)، تمام اعداد منطبق روی کارت بازیکنان خودکار مهره‌گذاری می‌شوند.
     */
    fun drawNextTile(state: DabernaMatchState, logicalMs: Long): TransitionResult {
        if (state.phase == DabernaPhase.MATCH_FINISHED) {
            return TransitionResult.Rejected("مسابقه به پایان رسیده است.")
        }
        if (state.drawPool.isEmpty()) {
            val departedIds = state.participants
                .filter { it.status == ParticipantStatus.LEFT || it.status == ParticipantStatus.KICKED }
                .map { it.playerId }
                .toSet()
            val eligiblePlayers = state.players.filter { it.playerId !in departedIds }.ifEmpty { state.players }
            val topWinner = eligiblePlayers
                .minWithOrNull(
                    compareByDescending<DabernaPlayerState> { it.score }
                        .thenBy { it.closestRemainingToDaberna() }
                        .thenBy { it.seatIndex }
                )?.playerId
            val finished = state.copy(
                phase = DabernaPhase.MATCH_FINISHED,
                winnerPlayerId = topWinner,
                standings = buildStandings(state.players, topWinner, departedIds),
                lastActionEventFa = "تمام مهره‌های کیسه خارج شدند! بازی به پایان رسید.",
                sequenceNumber = state.sequenceNumber + 1L,
                lastEventLogicalMs = logicalMs
            )
            return TransitionResult.Ok(finished, finished.lastActionEventFa)
        }

        val nextNumber = state.drawPool.first()
        val remainingPool = state.drawPool.drop(1)
        val newDrawn = state.drawnNumbers + nextNumber

        val updatedPlayers = if (state.config.daubMode == DabernaDaubMode.AUTO && !state.config.partyCallerMode) {
            state.players.map { player ->
                val newMarks = player.cards.mapIndexed { idx, card ->
                    val current = player.markedSetFor(idx)
                    if (card.containsNumber(nextNumber)) current + nextNumber else current
                }
                player.copy(markedNumbersByCard = newMarks)
            }
        } else {
            state.players
        }

        val words = PersianNumberWords.toWords(nextNumber)
        val summary = "مهره ${PersianDigits.format(nextNumber)} ($words) از کیسه خارج شد!"
        val updated = state.copy(
            phase = DabernaPhase.PLAYING,
            players = updatedPlayers,
            drawPool = remainingPool,
            drawnNumbers = newDrawn,
            currentTile = nextNumber,
            lastActionEventFa = summary,
            sequenceNumber = state.sequenceNumber + 1L,
            lastEventLogicalMs = logicalMs
        )
        return TransitionResult.Ok(updated, summary)
    }

    /**
     * مهره‌گذاری دستی یک خانه مشخص روی کارت بازیکن.
     */
    fun markCell(
        state: DabernaMatchState,
        actorPlayerId: PlayerId,
        cardIndex: Int,
        row: Int,
        col: Int,
        logicalMs: Long
    ): TransitionResult {
        if (state.phase == DabernaPhase.MATCH_FINISHED) {
            return TransitionResult.Rejected("مسابقه به پایان رسیده است.")
        }
        val playerIdx = state.players.indexOfFirst { it.playerId == actorPlayerId }
        if (playerIdx < 0) {
            return TransitionResult.Rejected("بازیکن در این مسابقه حضور ندارد.")
        }
        val player = state.players[playerIdx]
        val card = player.cards.getOrNull(cardIndex)
            ?: return TransitionResult.Rejected("کارت انتخاب‌شده نامعتبر است.")
        val number = card.valueAt(row, col)
            ?: return TransitionResult.Rejected("این خانه خالی است.")
        if (number !in state.drawnSet) {
            return TransitionResult.Rejected("عدد ${PersianDigits.format(number)} هنوز از کیسه خارج نشده است!")
        }

        val currentMarks = player.markedSetFor(cardIndex)
        if (number in currentMarks) {
            return TransitionResult.Ok(
                state,
                "عدد ${PersianDigits.format(number)} قبلاً علامت خورده است."
            )
        }

        val newMarksList = player.markedNumbersByCard.toMutableList()
        newMarksList[cardIndex] = currentMarks + number
        val newPlayers = state.players.toMutableList()
        newPlayers[playerIdx] = player.copy(markedNumbersByCard = newMarksList)

        val summary = "${player.displayName} عدد ${PersianDigits.format(number)} را مهره گذاشت."
        val updated = state.copy(
            players = newPlayers,
            lastActionEventFa = summary,
            sequenceNumber = state.sequenceNumber + 1L,
            lastEventLogicalMs = logicalMs
        )
        return TransitionResult.Ok(updated, summary)
    }

    /**
     * بررسی و ثبت ادعای جایزه (تک‌خط / دوخط / دبرنا).
     */
    fun claimPrize(
        state: DabernaMatchState,
        actorPlayerId: PlayerId,
        prizeType: DabernaPrizeType,
        logicalMs: Long
    ): TransitionResult {
        if (state.phase == DabernaPhase.MATCH_FINISHED) {
            return TransitionResult.Rejected("مسابقه قبلاً به پایان رسیده است.")
        }
        if (state.isPrizeAwarded(prizeType)) {
            return TransitionResult.Rejected("جایزه «${prizeType.titleFa}» قبلاً برنده داشته است!")
        }
        val playerIdx = state.players.indexOfFirst { it.playerId == actorPlayerId }
        if (playerIdx < 0) {
            return TransitionResult.Rejected("بازیکن در این مسابقه حضور ندارد.")
        }
        val player = state.players[playerIdx]
        val winningCardIdx = player.winningCardIndexFor(prizeType, state.drawnSet)
        val nextSeq = state.sequenceNumber + 1L

        if (winningCardIdx == null) {
            val feedbackMsg = "ادعای «${prizeType.titleFa}» نامعتبر است! هنوز همه اعداد ردیف علامت نخورده‌اند."
            val penalized = player.copy(falseClaimCount = player.falseClaimCount + 1)
            val newPlayers = state.players.toMutableList().apply { set(playerIdx, penalized) }
            val rejectedState = state.copy(
                players = newPlayers,
                lastClaimFeedback = DabernaClaimFeedback(
                    playerId = player.playerId,
                    playerName = player.displayName,
                    prizeType = prizeType,
                    accepted = false,
                    messageFa = feedbackMsg,
                    sequenceNumber = nextSeq
                ),
                lastActionEventFa = feedbackMsg,
                sequenceNumber = nextSeq,
                lastEventLogicalMs = logicalMs
            )
            return TransitionResult.Rejected(feedbackMsg, rejectedState)
        }

        val award = DabernaPrizeAward(
            prizeType = prizeType,
            winnerPlayerId = player.playerId,
            winnerName = player.displayName,
            cardIndex = winningCardIdx,
            awardedAtDrawIndex = state.drawnNumbers.size,
            points = prizeType.points
        )

        val isDaberna = prizeType == DabernaPrizeType.DABERNA
        val updatedPlayer = player.copy(
            score = player.score + prizeType.points,
            prizesWon = player.prizesWon + prizeType,
            hasWonDaberna = player.hasWonDaberna || isDaberna
        )
        val newPlayers = state.players.toMutableList().apply { set(playerIdx, updatedPlayer) }
        val newPrizes = state.prizes + (prizeType to award)
        val winnerId = if (isDaberna) player.playerId else null
        val summary = if (isDaberna) {
            "دبرنا! ${player.displayName} برنده دبرنا شد (+${PersianDigits.format(prizeType.points)} امتیاز)!"
        } else {
            "${player.displayName} جایزه «${prizeType.titleFa}» را برد (+${PersianDigits.format(prizeType.points)} امتیاز)!"
        }

        val updated = state.copy(
            phase = if (isDaberna) DabernaPhase.MATCH_FINISHED else state.phase,
            players = newPlayers,
            prizes = newPrizes,
            lastClaimFeedback = DabernaClaimFeedback(
                playerId = player.playerId,
                playerName = player.displayName,
                prizeType = prizeType,
                accepted = true,
                messageFa = summary,
                sequenceNumber = nextSeq
            ),
            lastActionEventFa = summary,
            winnerPlayerId = winnerId,
            standings = buildStandings(newPlayers, winnerId),
            sequenceNumber = nextSeq,
            lastEventLogicalMs = logicalMs
        )
        return TransitionResult.Ok(updated, summary)
    }

    fun toggleAutoDraw(
        state: DabernaMatchState,
        enabled: Boolean,
        logicalMs: Long
    ): TransitionResult {
        if (state.phase == DabernaPhase.MATCH_FINISHED) {
            return TransitionResult.Rejected("مسابقه به پایان رسیده است.")
        }
        val updated = state.copy(
            autoDrawEnabled = enabled,
            lastActionEventFa = if (enabled) "مهره‌کشی خودکار فعال شد." else "مهره‌کشی متوقف شد.",
            sequenceNumber = state.sequenceNumber + 1L,
            lastEventLogicalMs = logicalMs
        )
        return TransitionResult.Ok(updated, updated.lastActionEventFa)
    }

    fun selectVariant(
        state: DabernaMatchState,
        variant: DabernaVariant,
        cardsPerPlayer: Int,
        daubMode: DabernaDaubMode,
        matchSeed: ByteArray,
        logicalMs: Long
    ): TransitionResult {
        if (state.phase == DabernaPhase.MATCH_FINISHED) {
            return TransitionResult.Rejected("مسابقه به پایان رسیده است.")
        }
        if (state.drawnNumbers.isNotEmpty()) {
            return TransitionResult.Rejected("تغییر گونه فقط پیش از کشیدن اولین مهره مجاز است.")
        }
        val newConfig = state.config.copy(
            variant = variant,
            cardsPerPlayer = if (variant == DabernaVariant.MULTI_CARD_90) cardsPerPlayer.coerceIn(2, 3) else 1,
            daubMode = daubMode
        )
        val rebuilt = createInitialState(
            config = newConfig,
            participants = state.participants,
            matchSeed = matchSeed,
            matchId = state.matchId
        ).copy(
            sequenceNumber = state.sequenceNumber + 1L,
            lastEventLogicalMs = logicalMs
        )
        return TransitionResult.Ok(rebuilt, "گونه «${variant.titleFa}» انتخاب شد.")
    }

    fun buildStandings(
        players: List<DabernaPlayerState>,
        winnerPlayerId: PlayerId?,
        departedPlayerIds: Set<PlayerId> = emptySet()
    ): List<PlayerMatchStanding> {
        val sorted = players.sortedWith(
            compareByDescending<DabernaPlayerState> { it.playerId == winnerPlayerId }
                .thenBy { it.playerId in departedPlayerIds }
                .thenByDescending { it.score }
                .thenBy { it.closestRemainingToDaberna() }
                .thenBy { it.seatIndex }
        )
        val standings = ArrayList<PlayerMatchStanding>(sorted.size)
        var currentRank = 1
        var prevKey: Triple<Boolean, Boolean, Pair<Int, Int>>? = null
        sorted.forEachIndexed { idx, p ->
            val key = Triple(
                p.playerId == winnerPlayerId,
                p.playerId in departedPlayerIds,
                p.score to p.closestRemainingToDaberna()
            )
            if (prevKey != null && key != prevKey) {
                currentRank = idx + 1
            }
            standings += PlayerMatchStanding(
                playerId = p.playerId,
                totalScore = p.score,
                rank = currentRank
            )
            prevKey = key
        }
        return standings
    }
}
