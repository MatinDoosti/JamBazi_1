package com.example.game.bluff

import com.example.core.util.PersianDigits
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import java.nio.ByteBuffer
import kotlin.random.Random

/**
 * ماشین وضعیت قطعی و ۱۰۰٪ محرمانه بازی «بلوف».
 */
class BluffStateMachine(
    config: BluffRulesConfig = BluffRulesConfig(),
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val matchId: String = "bluff-local"
) : GameSessionStateMachine<BluffMatchState, BluffCommand> {

    override val gameId: String = BluffConstants.GAME_ID

    private val seedLong: Long = deriveSeed(matchSeed)
    private var internalState: BluffMatchState

    init {
        val orderedParticipants = initialParticipants
            .sortedWith(compareBy<GameParticipantSnapshot> { it.joinOrder }.thenBy { it.playerId.value })
        val seats = orderedParticipants.map { it.playerId }.ifEmpty {
            listOf(PlayerId("p1"), PlayerId("p2"))
        }
        val rng = Random(seedLong)
        val dealtHands = BluffRulesEngine.shuffleAndDeal(config.variant, seats, rng)
        val firstPlayer = seats[rng.nextInt(seats.size)]
        val initialRequiredRank = if (config.variant.isAscending) PlayingRank.ACE else null
        internalState = BluffMatchState(
            participants = orderedParticipants,
            seatOrder = seats,
            config = config,
            phase = BluffPhase.PLAYING,
            activePlayerId = firstPlayer,
            hands = dealtHands,
            handCounts = dealtHands.mapValues { it.value.size },
            centerPile = emptyList(),
            centerPileCount = 0,
            currentClaimedRank = null,
            requiredSequenceRank = initialRequiredRank,
            lastBatchPlayerId = null,
            lastBatchCards = emptyList(),
            lastBatchCount = 0,
            lastBatchClaimedRank = null,
            passedPlayerIds = emptySet(),
            pendingFinisherPlayerId = null,
            revealOutcome = null,
            lastSpeechBubbles = emptyMap(),
            claimedRankTallyInPile = emptyMap(),
            burnedCardCount = 0,
            roundNumber = 1,
            turnNumber = 1,
            sequenceNumber = 0L,
            lastEventLogicalMs = 0L,
            lastEventTextFa = if (config.variant.isAscending) {
                "شروع بازی! نوبت ${orderedParticipants.firstOrNull { it.playerId == firstPlayer }?.displayName ?: firstPlayer.value} با ادعای آس"
            } else {
                "شروع بازی! ${orderedParticipants.firstOrNull { it.playerId == firstPlayer }?.displayName ?: firstPlayer.value} رتبه دور اول را انتخاب می‌کند."
            },
            lastEventTextEn = if (config.variant.isAscending) {
                "Match started! First claim must be Ace (A)."
            } else {
                "Match started! First player chooses any rank."
            }
        )
    }

    override val state: BluffMatchState
        get() = internalState

    override val isMatchFinished: Boolean
        get() = internalState.phase == BluffPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = internalState.standings

    fun applyCommandForActor(
        actorPlayerId: PlayerId,
        command: BluffCommand,
        seqOverride: Long? = null
    ): GameTransitionOutcome {
        val seq = seqOverride ?: (internalState.sequenceNumber + 1L)
        val context = GameSessionContext(
            roomId = RoomId(matchId),
            governanceMode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = internalState.seatOrder.first(),
            participants = internalState.participants.associateBy { it.playerId },
            logIndex = seq,
            logTerm = 1L
        )
        return applyCommandInternal(context, ActionId("bluff-$matchId-$seq"), command, actorPlayerId)
    }

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: BluffCommand
    ): GameTransitionOutcome {
        val actor = resolveActorFromActionId(actionId, context)
            ?: return GameTransitionOutcome.Rejected("فرستنده فرمان مشخص نیست.")
        return applyCommandInternal(context, actionId, command, actor)
    }

    private fun applyCommandInternal(
        context: GameSessionContext,
        actionId: ActionId,
        command: BluffCommand,
        actor: PlayerId
    ): GameTransitionOutcome {
        val st = internalState
        if (!st.isParticipant(actor)) {
            return GameTransitionOutcome.Rejected("شما عضو این مسابقه بلوف نیستید.")
        }
        return when (command) {
            is BluffCommand.PlayClaim -> handlePlayClaim(st, actor, command)
            is BluffCommand.PassTurn -> handlePassTurn(st, actor, command)
            is BluffCommand.CallBluff -> handleCallBluff(st, actor, command)
            is BluffCommand.AcknowledgeReveal -> handleAcknowledgeReveal(context, st, actor, command)
            is BluffCommand.SelectVariant -> handleSelectVariant(context, st, actor, command)
        }
    }

    private fun handleSelectVariant(
        context: GameSessionContext,
        st: BluffMatchState,
        actor: PlayerId,
        command: BluffCommand.SelectVariant
    ): GameTransitionOutcome {
        if (st.phase != BluffPhase.PLAYING || st.turnNumber > 1 || st.centerPileCount > 0) {
            return GameTransitionOutcome.Rejected("تغییر گونه فقط در ابتدای مسابقه مجاز است.")
        }
        val hostId = context.humanHostPlayerId ?: st.seatOrder.firstOrNull()
        if (hostId != null && actor != hostId) {
            return GameTransitionOutcome.Rejected("فقط میزبان می‌تواند گونه بازی را تغییر دهد.")
        }
        val newConfig = BluffRulesConfig(variant = command.variant)
        val activeSeatOrder = activeSeats(st)
        val rotationSeats = if (activeSeatOrder.isNotEmpty()) activeSeatOrder else st.seatOrder
        val rng = Random(seedLong xor command.variant.ordinal.toLong())
        val dealtHands = BluffRulesEngine.shuffleAndDeal(command.variant, rotationSeats, rng)
        val firstPlayer = rotationSeats[rng.nextInt(rotationSeats.size)]
        internalState = st.copy(
            config = newConfig,
            activePlayerId = firstPlayer,
            hands = dealtHands,
            handCounts = dealtHands.mapValues { it.value.size },
            centerPile = emptyList(),
            centerPileCount = 0,
            currentClaimedRank = null,
            requiredSequenceRank = if (command.variant.isAscending) PlayingRank.ACE else null,
            lastBatchPlayerId = null,
            lastBatchCards = emptyList(),
            lastBatchCount = 0,
            lastBatchClaimedRank = null,
            passedPlayerIds = emptySet(),
            pendingFinisherPlayerId = null,
            revealOutcome = null,
            claimedRankTallyInPile = emptyMap(),
            sequenceNumber = st.sequenceNumber + 1L,
            lastEventLogicalMs = maxOf(st.lastEventLogicalMs + 1L, command.nowLogicalMs),
            lastEventTextFa = "گونه بازی به «${command.variant.titleFa}» تغییر کرد.",
            lastEventTextEn = "Variant changed to ${command.variant.titleEn}."
        )
        return GameTransitionOutcome.Applied("variant_changed")
    }

    private fun handlePlayClaim(
        st: BluffMatchState,
        actor: PlayerId,
        command: BluffCommand.PlayClaim
    ): GameTransitionOutcome {
        if (st.phase != BluffPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("در این لحظه امکان بازی کردن کارت نیست.")
        }
        if (st.activePlayerId != actor) {
            return GameTransitionOutcome.Rejected("در حال حاضر نوبت شما نیست.")
        }
        val uniqueIds = command.cardIds.distinct()
        if (uniqueIds.size != command.cardIds.size ||
            uniqueIds.size !in BluffConstants.MIN_BATCH_SIZE..BluffConstants.MAX_BATCH_SIZE
        ) {
            return GameTransitionOutcome.Rejected("باید بین ۱ تا ۴ کارت مختلف انتخاب کنید.")
        }
        val currentHand = st.handOf(actor)
        val handByCode = currentHand.associateBy { it.toCode() }
        val selectedCards = uniqueIds.map { code ->
            handByCode[code] ?: return GameTransitionOutcome.Rejected("کارت انتخاب‌شده در دست شما نیست: $code")
        }
        // Validate claimed rank according to variant
        val effectiveClaimedRank = when {
            st.config.variant.isAscending -> {
                val req = st.requiredSequenceRank ?: PlayingRank.ACE
                if (command.claimedRank != req) {
                    return GameTransitionOutcome.Rejected("در گونه صعودی باید ادعای «${req.titleFa}» کنید.")
                }
                req
            }
            st.currentClaimedRank != null -> {
                if (command.claimedRank != st.currentClaimedRank) {
                    return GameTransitionOutcome.Rejected("در این دور فقط می‌توانید ادعای «${st.currentClaimedRank.titleFa}» کنید.")
                }
                st.currentClaimedRank
            }
            else -> command.claimedRank
        }

        val selectedSet = selectedCards.toSet()
        val remainingHand = currentHand.filterNot { it in selectedSet }
        val newHands = st.hands.toMutableMap().apply { put(actor, remainingHand) }
        val newCounts = newHands.mapValues { it.value.size }
        val newPile = st.centerPile + selectedCards
        val nextSeq = st.sequenceNumber + 1L
        val nextPlayer = nextActiveSeat(st, actor)
        val nextRequiredRank = if (st.config.variant.isAscending) {
            BluffRulesEngine.nextAscendingRank(effectiveClaimedRank)
        } else null
        val newTally = st.claimedRankTallyInPile.toMutableMap().apply {
            put(effectiveClaimedRank, (get(effectiveClaimedRank) ?: 0) + selectedCards.size)
        }
        val claimFa = BluffRulesEngine.formatClaimFa(selectedCards.size, effectiveClaimedRank)
        val claimEn = BluffRulesEngine.formatClaimEn(selectedCards.size, effectiveClaimedRank)
        val bubble = BluffSpeechBubble(
            playerId = actor,
            textFa = "$claimFa گذاشتم!",
            textEn = "Played $claimEn!",
            kind = BluffSpeechKind.CLAIM,
            sequenceNumber = nextSeq
        )
        val newBubbles = st.lastSpeechBubbles.toMutableMap().apply { put(actor, bubble) }

        val emptiedHand = remainingHand.isEmpty()
        val actorName = st.displayNameOf(actor)
        val nextName = st.displayNameOf(nextPlayer)

        internalState = st.copy(
            phase = if (emptiedHand) BluffPhase.FINAL_CHALLENGE else BluffPhase.PLAYING,
            activePlayerId = nextPlayer,
            hands = newHands,
            handCounts = newCounts,
            centerPile = newPile,
            centerPileCount = newPile.size,
            currentClaimedRank = effectiveClaimedRank,
            requiredSequenceRank = nextRequiredRank,
            lastBatchPlayerId = actor,
            lastBatchCards = selectedCards,
            lastBatchCount = selectedCards.size,
            lastBatchClaimedRank = effectiveClaimedRank,
            passedPlayerIds = emptySet(),
            pendingFinisherPlayerId = if (emptiedHand) actor else null,
            revealOutcome = null,
            lastSpeechBubbles = newBubbles,
            claimedRankTallyInPile = newTally,
            turnNumber = st.turnNumber + 1,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = maxOf(st.lastEventLogicalMs + 1L, command.nowLogicalMs),
            lastEventTextFa = if (emptiedHand) {
                "$actorName آخرین کارت‌هایش را گذاشت ($claimFa)! آخرین فرصت «بلوف!» برای $nextName"
            } else {
                "$actorName ادعا کرد: $claimFa"
            },
            lastEventTextEn = if (emptiedHand) {
                "$actorName emptied their hand ($claimEn)! Final Bluff challenge for $nextName."
            } else {
                "$actorName claimed $claimEn"
            }
        )
        return GameTransitionOutcome.Applied("play_claim")
    }

    private fun handlePassTurn(
        st: BluffMatchState,
        actor: PlayerId,
        command: BluffCommand.PassTurn
    ): GameTransitionOutcome {
        if (st.activePlayerId != actor) {
            return GameTransitionOutcome.Rejected("در حال حاضر نوبت شما نیست.")
        }
        val nextSeq = st.sequenceNumber + 1L
        val actorName = st.displayNameOf(actor)

        // محافظت دست آخر: قبول کردن آخرین ادعا -> برنده اعلام می‌شود!
        if (st.phase == BluffPhase.FINAL_CHALLENGE) {
            val finisher = st.pendingFinisherPlayerId ?: st.lastBatchPlayerId
                ?: return GameTransitionOutcome.Rejected("بازیکن پایانی نامعتبر است.")
            return finishMatchWithWinner(
                st = st,
                winnerId = finisher,
                seq = nextSeq,
                logicalMs = command.nowLogicalMs,
                eventFa = "ادعای ${st.displayNameOf(finisher)} پذیرفته شد و برنده بازی شد! 🏆",
                eventEn = "${st.displayNameOf(finisher)}'s final play was accepted! Winner!"
            )
        }

        if (st.phase != BluffPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("امکان پاس دادن در این فاز وجود ندارد.")
        }
        if (!st.config.variant.allowsPass) {
            return GameTransitionOutcome.Rejected("در گونه صعودی نمی‌توان پاس داد؛ کارت بگذارید یا بلوف! بزنید.")
        }
        val lastPlayer = st.lastBatchPlayerId
            ?: return GameTransitionOutcome.Rejected("شروع‌کننده دور نمی‌تواند پاس بدهد.")

        val newPassed = st.passedPlayerIds + actor
        val eligibleSeats = activeSeats(st)
        val otherActivePlayers = eligibleSeats.filter { it != lastPlayer }
        val allOthersPassed = otherActivePlayers.all { it in newPassed }

        val bubble = BluffSpeechBubble(
            playerId = actor,
            textFa = "پاس دادم",
            textEn = "Pass",
            kind = BluffSpeechKind.PASS,
            sequenceNumber = nextSeq
        )
        val newBubbles = st.lastSpeechBubbles.toMutableMap().apply { put(actor, bubble) }

        if (allOthersPassed) {
            // سوختن دسته وسط! آخرین نفری که بازی کرده دور جدید را با هر رتبه‌ای شروع می‌کند.
            val burnedNow = st.centerPile.size
            val leaderName = st.displayNameOf(lastPlayer)
            val burnBubble = BluffSpeechBubble(
                playerId = lastPlayer,
                textFa = "دسته سوخت! نوبت تازه",
                textEn = "Pile burned! Fresh lead",
                kind = BluffSpeechKind.BURN_PILE,
                sequenceNumber = nextSeq
            )
            newBubbles[lastPlayer] = burnBubble

            internalState = st.copy(
                phase = BluffPhase.PLAYING,
                activePlayerId = lastPlayer,
                centerPile = emptyList(),
                centerPileCount = 0,
                currentClaimedRank = null,
                lastBatchPlayerId = null,
                lastBatchCards = emptyList(),
                lastBatchCount = 0,
                lastBatchClaimedRank = null,
                passedPlayerIds = emptySet(),
                revealOutcome = null,
                lastSpeechBubbles = newBubbles,
                claimedRankTallyInPile = emptyMap(),
                burnedCardCount = st.burnedCardCount + burnedNow,
                roundNumber = st.roundNumber + 1,
                turnNumber = st.turnNumber + 1,
                sequenceNumber = nextSeq,
                lastEventLogicalMs = maxOf(st.lastEventLogicalMs + 1L, command.nowLogicalMs),
                lastEventTextFa = "همه پاس دادند! ${PersianDigits.format(burnedNow)} کارت وسط سوخت و $leaderName دور جدید را شروع می‌کند.",
                lastEventTextEn = "Everyone passed! $burnedNow cards burned. $leaderName leads the new round."
            )
        } else {
            // پیدا کردن نفر بعدی که هنوز پاس نداده (یا در صورت نیاز حرکت ساعت‌گرد)
            var candidate = nextActiveSeat(st, actor)
            var steps = 0
            while (candidate in newPassed && candidate != lastPlayer && steps < eligibleSeats.size) {
                candidate = nextActiveSeat(st, candidate)
                steps++
            }
            internalState = st.copy(
                activePlayerId = candidate,
                passedPlayerIds = newPassed,
                lastSpeechBubbles = newBubbles,
                turnNumber = st.turnNumber + 1,
                sequenceNumber = nextSeq,
                lastEventLogicalMs = maxOf(st.lastEventLogicalMs + 1L, command.nowLogicalMs),
                lastEventTextFa = "$actorName پاس داد.",
                lastEventTextEn = "$actorName passed."
            )
        }
        return GameTransitionOutcome.Applied(if (allOthersPassed) "pile_burned" else "pass")
    }

    private fun handleCallBluff(
        st: BluffMatchState,
        actor: PlayerId,
        command: BluffCommand.CallBluff
    ): GameTransitionOutcome {
        if (!st.canCallBluff(actor)) {
            return GameTransitionOutcome.Rejected("در حال حاضر امکان اعلام بلوف! وجود ندارد.")
        }
        val accusedId = st.lastBatchPlayerId
            ?: return GameTransitionOutcome.Rejected("دسته‌ای برای چالش وجود ندارد.")
        val claimedRank = st.lastBatchClaimedRank
            ?: return GameTransitionOutcome.Rejected("رتبه ادعاشده نامشخص است.")
        val wasFinal = st.phase == BluffPhase.FINAL_CHALLENGE

        val outcome = BluffRulesEngine.resolveChallenge(
            challengerId = actor,
            accusedId = accusedId,
            claimedRank = claimedRank,
            lastBatchCards = st.lastBatchCards,
            totalPileSize = st.centerPile.size,
            wasFinalHandChallenge = wasFinal
        )
        val nextSeq = st.sequenceNumber + 1L
        val challengerName = st.displayNameOf(actor)
        val accusedName = st.displayNameOf(accusedId)

        val newBubbles = st.lastSpeechBubbles.toMutableMap()
        newBubbles[actor] = BluffSpeechBubble(
            playerId = actor,
            textFa = "بلوف! 🚨",
            textEn = "Bluff! 🚨",
            kind = BluffSpeechKind.CALL_BLUFF,
            sequenceNumber = nextSeq
        )
        newBubbles[accusedId] = BluffSpeechBubble(
            playerId = accusedId,
            textFa = if (outcome.wasBluff) "لو رفتم! 😱" else "راست گفتم! 😎",
            textEn = if (outcome.wasBluff) "Caught! 😱" else "Truth! 😎",
            kind = if (outcome.wasBluff) BluffSpeechKind.CAUGHT_BLUFF else BluffSpeechKind.TRUTH_PROVEN,
            sequenceNumber = nextSeq
        )

        internalState = st.copy(
            phase = BluffPhase.CHALLENGE_REVEAL,
            revealOutcome = outcome,
            lastSpeechBubbles = newBubbles,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = maxOf(st.lastEventLogicalMs + 1L, command.nowLogicalMs),
            lastEventTextFa = if (outcome.wasBluff) {
                "$challengerName بلوف زد و مچ $accusedName را گرفت! بلوفش لو رفت!"
            } else {
                "$challengerName بلوف زد اما $accusedName راست گفته بود!"
            },
            lastEventTextEn = if (outcome.wasBluff) {
                "$challengerName caught $accusedName bluffing!"
            } else {
                "$accusedName was telling the truth!"
            }
        )
        return GameTransitionOutcome.Applied("call_bluff")
    }

    private fun handleAcknowledgeReveal(
        context: GameSessionContext,
        st: BluffMatchState,
        actor: PlayerId,
        command: BluffCommand.AcknowledgeReveal
    ): GameTransitionOutcome {
        if (st.phase != BluffPhase.CHALLENGE_REVEAL) {
            return GameTransitionOutcome.Rejected("در حال نمایش نتیجه بلوف نیستیم.")
        }
        val outcome = st.revealOutcome
            ?: return GameTransitionOutcome.Rejected("نتیجه بلوف در دسترس نیست.")
        val hostId = context.humanHostPlayerId ?: st.seatOrder.firstOrNull()
        val isAuthorized = actor == st.activePlayerId ||
            actor == hostId ||
            actor == outcome.challengerId ||
            actor == outcome.accusedId
        if (!isAuthorized) {
            return GameTransitionOutcome.Rejected("شما مجاز به بستن نمایش بلوف نیستید.")
        }
        val nextSeq = st.sequenceNumber + 1L

        // اگر بازیکن پایانی راست گفته بود، با وجود اینکه چالش‌کننده دسته را برمی‌دارد، بازیکن پایانی ۰ کارت دارد و برنده می‌شود!
        if (outcome.wasFinalHandChallenge && !outcome.wasBluff) {
            val winnerId = outcome.accusedId
            val loserId = outcome.pilePickupPlayerId
            val newHands = st.hands.toMutableMap()
            newHands[loserId] = BluffRulesEngine.sortHand(st.handOf(loserId) + st.centerPile)
            val newCounts = newHands.mapValues { it.value.size }
            return finishMatchWithWinner(
                st = st.copy(
                    hands = newHands,
                    handCounts = newCounts,
                    centerPile = emptyList(),
                    centerPileCount = 0,
                    lastBatchCards = emptyList(),
                    lastBatchCount = 0,
                    lastBatchPlayerId = null,
                    lastBatchClaimedRank = null,
                    pendingFinisherPlayerId = null,
                    revealOutcome = null
                ),
                winnerId = winnerId,
                seq = nextSeq,
                logicalMs = command.nowLogicalMs,
                eventFa = "${st.displayNameOf(winnerId)} با آخرین دستِ صادقانه برنده بازی شد! 🏆",
                eventEn = "${st.displayNameOf(winnerId)} survived the final challenge and won!"
            )
        }

        // در غیر این صورت، بازنده چالش کل دسته وسط را برمی‌دارد و برنده چالش دور جدید را شروع می‌کند.
        val loserId = outcome.pilePickupPlayerId
        val nextLeader = outcome.nextLeaderPlayerId
        val newHands = st.hands.toMutableMap()
        newHands[loserId] = BluffRulesEngine.sortHand(st.handOf(loserId) + st.centerPile)
        val newCounts = newHands.mapValues { it.value.size }
        val nextRequiredRank = if (st.config.variant.isAscending) PlayingRank.ACE else null
        val loserName = st.displayNameOf(loserId)
        val leaderName = st.displayNameOf(nextLeader)

        internalState = st.copy(
            phase = BluffPhase.PLAYING,
            activePlayerId = nextLeader,
            hands = newHands,
            handCounts = newCounts,
            centerPile = emptyList(),
            centerPileCount = 0,
            currentClaimedRank = null,
            requiredSequenceRank = nextRequiredRank,
            lastBatchPlayerId = null,
            lastBatchCards = emptyList(),
            lastBatchCount = 0,
            lastBatchClaimedRank = null,
            passedPlayerIds = emptySet(),
            pendingFinisherPlayerId = null,
            revealOutcome = null,
            claimedRankTallyInPile = emptyMap(),
            roundNumber = st.roundNumber + 1,
            turnNumber = st.turnNumber + 1,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = maxOf(st.lastEventLogicalMs + 1L, command.nowLogicalMs),
            lastEventTextFa = "$loserName کل ${PersianDigits.format(outcome.pickedUpCount)} کارت وسط را برداشت! $leaderName دور جدید را شروع می‌کند.",
            lastEventTextEn = "$loserName picked up all ${outcome.pickedUpCount} cards! $leaderName leads next."
        )
        return GameTransitionOutcome.Applied("reveal_acknowledged")
    }

    private fun finishMatchWithWinner(
        st: BluffMatchState,
        winnerId: PlayerId,
        seq: Long,
        logicalMs: Long,
        eventFa: String,
        eventEn: String
    ): GameTransitionOutcome {
        val sortedByCards = st.seatOrder.sortedWith(
            compareBy<PlayerId> { if (it == winnerId) -1 else st.handCountOf(it) }
                .thenBy { st.seatOrder.indexOf(it) }
        )
        val deckSize = if (st.config.variant.usesFast32Deck) 32 else 52
        val standings = sortedByCards.mapIndexed { idx, pid ->
            val cardsLeft = st.handCountOf(pid)
            PlayerMatchStanding(
                playerId = pid,
                totalScore = (deckSize - cardsLeft).coerceAtLeast(0),
                rank = idx + 1
            )
        }
        val winBubble = BluffSpeechBubble(
            playerId = winnerId,
            textFa = "بردم! 🏆",
            textEn = "I win! 🏆",
            kind = BluffSpeechKind.WON,
            sequenceNumber = seq
        )
        val newBubbles = st.lastSpeechBubbles.toMutableMap().apply { put(winnerId, winBubble) }
        internalState = st.copy(
            phase = BluffPhase.MATCH_FINISHED,
            activePlayerId = winnerId,
            pendingFinisherPlayerId = null,
            revealOutcome = null,
            lastSpeechBubbles = newBubbles,
            winnerPlayerId = winnerId,
            standings = standings,
            sequenceNumber = seq,
            lastEventLogicalMs = maxOf(st.lastEventLogicalMs + 1L, logicalMs),
            lastEventTextFa = eventFa,
            lastEventTextEn = eventEn
        )
        return GameTransitionOutcome.Applied("match_finished")
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        val st = internalState
        if (!st.isParticipant(playerId)) return null
        val updatedParticipants = st.participants.map { p ->
            if (p.playerId == playerId) p.copy(status = newStatus) else p
        }
        val updatedState = st.copy(participants = updatedParticipants)
        val isPermanentLeave = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED
        if (!isPermanentLeave || st.phase == BluffPhase.MATCH_FINISHED) {
            internalState = updatedState
            return null
        }

        val remainingActive = activeSeats(updatedState)
        if (remainingActive.size < 2) {
            val survivor = remainingActive.firstOrNull() ?: st.activePlayerId
            val name = updatedState.displayNameOf(playerId)
            return finishMatchWithWinner(
                st = updatedState,
                winnerId = survivor,
                seq = st.sequenceNumber + 1L,
                logicalMs = st.lastEventLogicalMs + 1L,
                eventFa = "$name بازی را ترک کرد! ${updatedState.displayNameOf(survivor)} برنده شد.",
                eventEn = "$name left the match! ${updatedState.displayNameOf(survivor)} wins."
            )
        }

        val nextPassed = st.passedPlayerIds - playerId
        val nextSeq = st.sequenceNumber + 1L
        val nextLogicalMs = st.lastEventLogicalMs + 1L

        if (st.phase == BluffPhase.FINAL_CHALLENGE) {
            if (playerId == st.pendingFinisherPlayerId) {
                val nextLeader = nextActiveSeat(updatedState, playerId)
                internalState = updatedState.copy(
                    phase = BluffPhase.PLAYING,
                    activePlayerId = nextLeader,
                    centerPile = emptyList(),
                    centerPileCount = 0,
                    currentClaimedRank = null,
                    requiredSequenceRank = if (st.config.variant.isAscending) PlayingRank.ACE else null,
                    lastBatchPlayerId = null,
                    lastBatchCards = emptyList(),
                    lastBatchCount = 0,
                    lastBatchClaimedRank = null,
                    passedPlayerIds = emptySet(),
                    pendingFinisherPlayerId = null,
                    claimedRankTallyInPile = emptyMap(),
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = nextLogicalMs
                )
                return GameTransitionOutcome.Applied("finisher_left_round_reset")
            }
            if (playerId == st.activePlayerId) {
                val nextChallenger = remainingActive.firstOrNull { it != st.pendingFinisherPlayerId }
                    ?: remainingActive.first()
                internalState = updatedState.copy(
                    activePlayerId = nextChallenger,
                    passedPlayerIds = nextPassed,
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = nextLogicalMs
                )
                return GameTransitionOutcome.Applied("challenger_left_advanced")
            }
        }

        if (st.phase == BluffPhase.PLAYING && st.lastBatchPlayerId != null) {
            val lastPlayer = st.lastBatchPlayerId
            val otherActive = remainingActive.filter { it != lastPlayer }
            if (otherActive.all { it in nextPassed }) {
                val burnedNow = st.centerPile.size
                val nextLeader = if (lastPlayer in remainingActive) lastPlayer else nextActiveSeat(updatedState, lastPlayer)
                internalState = updatedState.copy(
                    activePlayerId = nextLeader,
                    centerPile = emptyList(),
                    centerPileCount = 0,
                    currentClaimedRank = null,
                    lastBatchPlayerId = null,
                    lastBatchCards = emptyList(),
                    lastBatchCount = 0,
                    lastBatchClaimedRank = null,
                    passedPlayerIds = emptySet(),
                    claimedRankTallyInPile = emptyMap(),
                    burnedCardCount = st.burnedCardCount + burnedNow,
                    roundNumber = st.roundNumber + 1,
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = nextLogicalMs
                )
                return GameTransitionOutcome.Applied("pile_burned_after_leave")
            }
        }

        val nextActive = if (st.activePlayerId == playerId) {
            var candidate = nextActiveSeat(updatedState, playerId)
            var steps = 0
            while (candidate in nextPassed && candidate != st.lastBatchPlayerId && steps < remainingActive.size) {
                candidate = nextActiveSeat(updatedState, candidate)
                steps++
            }
            candidate
        } else {
            st.activePlayerId
        }
        internalState = updatedState.copy(
            activePlayerId = nextActive,
            passedPlayerIds = nextPassed,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = nextLogicalMs
        )
        return GameTransitionOutcome.Applied("participant_left_skipped")
    }

    private fun activeSeats(st: BluffMatchState): List<PlayerId> =
        st.seatOrder.filter { pid ->
            val status = st.participantById(pid)?.status
            status != ParticipantStatus.LEFT && status != ParticipantStatus.KICKED
        }

    private fun nextActiveSeat(st: BluffMatchState, fromPlayerId: PlayerId): PlayerId {
        val eligible = activeSeats(st).toSet()
        if (eligible.isEmpty()) return BluffRulesEngine.nextSeat(st.seatOrder, fromPlayerId)
        val idx = st.seatOrder.indexOf(fromPlayerId)
        if (idx < 0) return st.seatOrder.firstOrNull { it in eligible } ?: fromPlayerId
        for (offset in 1..st.seatOrder.size) {
            val candidate = st.seatOrder[(idx + offset) % st.seatOrder.size]
            if (candidate in eligible && candidate != fromPlayerId) return candidate
        }
        return st.seatOrder.firstOrNull { it in eligible } ?: fromPlayerId
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val st = internalState
        if (st.phase == BluffPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("already_finished")
        }
        val bestPlayer = st.seatOrder.minByOrNull { st.handCountOf(it) } ?: st.activePlayerId
        return finishMatchWithWinner(
            st = st,
            winnerId = bestPlayer,
            seq = st.sequenceNumber + 1L,
            logicalMs = st.lastEventLogicalMs + 1L,
            eventFa = "مسابقه بلوف به پایان رسید.",
            eventEn = "Bluff match terminated early."
        )
    }

    private fun resolveActorFromActionId(
        actionId: ActionId,
        context: GameSessionContext
    ): PlayerId? {
        val raw = actionId.value
        val marker = "-actor:"
        val start = raw.indexOf(marker)
        if (start >= 0) {
            val after = raw.substring(start + marker.length)
            val end = after.indexOf('|').let { if (it < 0) after.length else it }
            val candidate = after.substring(0, end)
            if (candidate.isNotBlank() && PlayerId(candidate) in context.participants) {
                return PlayerId(candidate)
            }
        }
        return null
    }

    private fun deriveSeed(seed: ByteArray): Long {
        if (seed.isEmpty()) return 0x424C554646L
        val buf = ByteArray(8)
        for (i in seed.indices) {
            buf[i % 8] = (buf[i % 8].toInt() xor seed[i].toInt()).toByte()
        }
        return ByteBuffer.wrap(buf).long
    }
}
