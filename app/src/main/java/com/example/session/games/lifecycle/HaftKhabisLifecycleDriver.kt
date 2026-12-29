package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.HiddenStateSealerHook
import com.example.game.haftkhabis.HaftKhabisBinaryCodec
import com.example.game.haftkhabis.HaftKhabisBotAi
import com.example.game.haftkhabis.HaftKhabisCommand
import com.example.game.haftkhabis.HaftKhabisDealGenerator
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import com.example.session.games.SessionBotCoordinator

/**
 * Actor-confined lifecycle driver for Haft Khabis HPKE dealing, local-hand opening/caching,
 * dealer fulfillment (draws, penalties, reshuffles, round reveal), turn timeouts,
 * bot turns, and bot emote triggers.
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 */
internal class HaftKhabisLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedRoundKey: String? = null
    private var lastObservedTurnCounter: Int = -1
    private var lastObservedDrawDeliveriesCount: Int = 0
    private var lastMoveWasHeavy: Boolean = false

    private val proposedDealActionIds = HashSet<ActionId>()
    private val proposedDealActiveSets = HashMap<ActionId, Set<PlayerId>>()
    private val dealerSecretEntries =
        LinkedHashMap<String, MutableMap<DeckSlotRef, SecretCardSlotEntry>>()
    private var cachedLocalHandKey: String? = null
    private var cachedLocalHand: List<HaftKhabisLocalCardEntry> = emptyList()

    fun localHand(): List<HaftKhabisLocalCardEntry> = cachedLocalHand

    fun hasDealerSecrets(): Boolean = dealerSecretEntries.isNotEmpty()

    fun openAndCacheLocalHand(
        roomId: RoomId,
        matchState: HaftKhabisMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<List<HaftKhabisLocalCardEntry>> = HaftKhabisDealGenerator.openLocalHand(
        roomId = roomId,
        matchState = matchState,
        localPlayerId = localPlayerId,
        localHpkeKeyPair = localHpkeKeyPair,
        sealerHook = sealerHook
    ).map { opened ->
        cachedLocalHand = opened.cards
        opened.cards
    }

    fun resolveOrOpenLocalCard(
        roomId: RoomId,
        matchState: HaftKhabisMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook,
        slotRef: DeckSlotRef
    ): HaftKhabisLocalCardEntry? {
        cachedLocalHand.firstOrNull { it.slotRef == slotRef }?.let { return it }
        val opened = openAndCacheLocalHand(
            roomId = roomId,
            matchState = matchState,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = sealerHook
        ).getOrNull() ?: return null
        return opened.firstOrNull { it.slotRef == slotRef }
    }

    fun driveTurnTimeout(
        hk: HaftKhabisMatchState?,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        localAnchoredRemainingMs: (
            instanceKey: String,
            remoteStartedAtMs: Long,
            durationMs: Long,
            nowMs: Long
        ) -> Long,
        isActionApplied: (ActionId) -> Boolean,
        proposeCommand: (ActionId, VersionedPayloadEnvelope) -> ProposalResult
    ) {
        if (!isLeaderWithCommittedNoOp) return
        val timerMs = hk?.config?.turnTimerMs ?: return
        if ((hk.phase == HaftKhabisPhase.OPENING_SUIT_PICK || hk.phase == HaftKhabisPhase.PLAYING) &&
            hk.pendingDrawRequest == null &&
            localAnchoredRemainingMs(
                "hk:${hk.matchId}:${hk.roundIndex}:${hk.turnCounter}:${hk.phase}:${hk.turnStartedAtLogicalMs}",
                hk.turnStartedAtLogicalMs,
                timerMs,
                nowMs
            ) == 0L
        ) {
            val actionId = ActionId("hk-timeout-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}")
            if (!isActionApplied(actionId)) {
                val effectiveNow = maxOf(nowMs, hk.turnStartedAtLogicalMs + timerMs)
                proposeCommand(
                    actionId,
                    HaftKhabisBinaryCodec.encodeToEnvelope(
                        HaftKhabisCommand.ExpireTurnTimer(
                            expectedTurnCounter = hk.turnCounter,
                            nowLogicalMs = effectiveNow
                        )
                    )
                )
            }
        }
    }

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        state: HaftKhabisMatchState?,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        verifiedHpkePublicKeys: Map<PlayerId, HpkePublicKey>,
        sealerHook: HiddenStateSealerHook,
        securityRandom: SecurityRandom,
        isLeader: Boolean,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        isActionPendingOrApplied: (ActionId) -> Boolean,
        proposeCommand: (ActionId, VersionedPayloadEnvelope) -> ProposalResult,
        enqueueCommand: (ActionId, VersionedPayloadEnvelope) -> Unit,
        onErrorFa: (String) -> Unit,
        onBotEmoteEvent: (
            eventKey: String,
            botPlayerId: PlayerId,
            candidateEmoteIds: List<String>,
            nowMs: Long
        ) -> Unit
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH) {
            clearSecrets()
            return
        }

        // ۱. توزیع اولیه دسته‌کارت مهروموم‌شده HPKE در آغاز هر راند توسط رهبر فنی
        if (state.phase == HaftKhabisPhase.DEALING_PENDING && isLeaderWithCommittedNoOp) {
            val activeIds = state.activePlayerIds
            val allKeysVerified = activeIds.isNotEmpty() && activeIds.all { it in verifiedHpkePublicKeys }
            val dealActionId = ActionId("hk-deal-${state.matchId}-r${state.roundIndex}")
            val previousActiveSet = proposedDealActiveSets[dealActionId]
            if (previousActiveSet != null && previousActiveSet != activeIds) {
                proposedDealActionIds.remove(dealActionId)
                proposedDealActiveSets.remove(dealActionId)
            }
            if (allKeysVerified &&
                dealActionId !in proposedDealActionIds &&
                !isActionPendingOrApplied(dealActionId)
            ) {
                HaftKhabisDealGenerator.generateAndSealRoundDeal(
                    roomId = roomId,
                    matchId = state.matchId,
                    roundIndex = state.roundIndex,
                    seatOrder = state.seatOrder,
                    dealerPlayerId = localPlayerId,
                    verifiedHpkeKeys = verifiedHpkePublicKeys,
                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs),
                    sealerHook = sealerHook,
                    random = securityRandom
                ).onSuccess { generated ->
                    val res = proposeCommand(
                        dealActionId,
                        HaftKhabisBinaryCodec.encodeToEnvelope(generated.command)
                    )
                    if (res is ProposalResult.Accepted || res is ProposalResult.DuplicateActionId) {
                        proposedDealActionIds += dealActionId
                        proposedDealActiveSets[dealActionId] = activeIds.toSet()
                        dealerSecretEntries["${state.matchId}:r${state.roundIndex}"] =
                            generated.dealerBundle.entries.associateBy { it.slotRef }.toMutableMap()
                    }
                }.onFailure { err ->
                    onErrorFa("خطا در آماده‌سازی رمزنگاری «هفت خبیث»: ${err.message}")
                }
            }
        }

        // ۲. گشودن محلی کارت‌های دست بازیکن فقط در RAM با کلید خصوصی HPKE دستگاه خودی (همه همتایان، نه فقط رهبر)
        if (state.phase in setOf(HaftKhabisPhase.OPENING_SUIT_PICK, HaftKhabisPhase.PLAYING) &&
            localPlayerId in state.activePlayerIds
        ) {
            val mySlotRefs = state.handSlotRefsByPlayer[localPlayerId].orEmpty()
            val handKey = buildString {
                append(state.matchId).append(":r").append(state.roundIndex)
                append(":i").append(localPlayerId in state.sealedInitialHandsByPlayer)
                append(":d").append(state.drawDeliveries.size)
                append(":s")
                mySlotRefs.forEach { ref ->
                    append(ref.deckEpoch).append('.').append(ref.slotIndex).append(',')
                }
            }
            if (cachedLocalHandKey != handKey) {
                HaftKhabisDealGenerator.openLocalHand(
                    roomId = roomId,
                    matchState = state,
                    localPlayerId = localPlayerId,
                    localHpkeKeyPair = localHpkeKeyPair,
                    sealerHook = sealerHook
                ).onSuccess { view ->
                    cachedLocalHandKey = handKey
                    cachedLocalHand = view.cards
                }
            }
        } else {
            cachedLocalHand = emptyList()
            cachedLocalHandKey = null
            if (state.phase == HaftKhabisPhase.MATCH_FINISHED) {
                dealerSecretEntries.clear()
            }
        }

        // ۳. لغو ایمن در صورت خروج پیش از موعد پخش‌کننده
        if (state.dealerUnavailable &&
            state.phase != HaftKhabisPhase.MATCH_FINISHED &&
            isLeader
        ) {
            val cancelId = ActionId("hk-cancel-dealer-${state.matchId}-r${state.roundIndex}")
            if (!isActionPendingOrApplied(cancelId)) {
                proposeCommand(
                    cancelId,
                    HaftKhabisBinaryCodec.encodeToEnvelope(
                        HaftKhabisCommand.CancelRoundDealerUnavailable(
                            roundIndex = state.roundIndex,
                            nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                        )
                    )
                )
            }
            return
        }

        // ۴. عملیات رمزنگاری پخش‌کننده (کشیدن، جریمه ۲/۷، بازبُر زدن و افشای پایان راند)
        if (state.dealerPlayerId == localPlayerId) {
            driveDealerFulfillment(
                roomId = roomId,
                hk = state,
                localPlayerId = localPlayerId,
                localHpkeKeyPair = localHpkeKeyPair,
                verifiedHpkePublicKeys = verifiedHpkePublicKeys,
                sealerHook = sealerHook,
                securityRandom = securityRandom,
                nowMs = nowMs,
                isActionPendingOrApplied = isActionPendingOrApplied,
                enqueueCommand = enqueueCommand,
                onErrorFa = onErrorFa
            )
        }

        // ۵. اجرای خودکار نوبت ربات‌های هفت خبیث با هماهنگی سرعت انیمیشن‌ها
        driveBots(
            roomId = roomId,
            hk = state,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = sealerHook,
            isLeaderWithCommittedNoOp = isLeaderWithCommittedNoOp,
            nowMs = nowMs,
            isActionPendingOrApplied = isActionPendingOrApplied,
            enqueueCommand = enqueueCommand,
            onBotEmoteEvent = onBotEmoteEvent
        )
    }

    private fun driveDealerFulfillment(
        roomId: RoomId,
        hk: HaftKhabisMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        verifiedHpkePublicKeys: Map<PlayerId, HpkePublicKey>,
        sealerHook: HiddenStateSealerHook,
        securityRandom: SecurityRandom,
        nowMs: Long,
        isActionPendingOrApplied: (ActionId) -> Boolean,
        enqueueCommand: (ActionId, VersionedPayloadEnvelope) -> Unit,
        onErrorFa: (String) -> Unit
    ) {
        val needsDraw = hk.pendingDrawRequest != null
        val needsReveal = hk.phase == HaftKhabisPhase.ROUND_REVEAL_PENDING
        if (!needsDraw && !needsReveal) return

        val entriesBySlotRef = loadOrOpenDealerEntries(
            roomId = roomId,
            hk = hk,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = sealerHook
        ) ?: return

        val eventTime = maxOf(hk.lastEventLogicalMs + 1L, nowMs)
        val pendingDraw = hk.pendingDrawRequest
        if (pendingDraw != null) {
            val epoch = hk.currentEpoch ?: return
            if (HaftKhabisDealGenerator.needsReshuffleForPendingDraw(hk)) {
                val reshuffleActionId = ActionId(
                    "hk-reshuffle-${hk.matchId}-r${hk.roundIndex}-e${epoch.deckEpoch + 1}"
                )
                if (!isActionPendingOrApplied(reshuffleActionId)) {
                    HaftKhabisDealGenerator.prepareDeckReshuffle(
                        roomId = roomId,
                        matchState = hk,
                        entriesBySlotRef = entriesBySlotRef,
                        dealerPlayerId = localPlayerId,
                        verifiedHpkeKeys = verifiedHpkePublicKeys,
                        nowLogicalMs = eventTime,
                        sealerHook = sealerHook,
                        random = securityRandom
                    ).onSuccess { reshuffled ->
                        reshuffled.dealerBundle.entries.forEach { entry ->
                            entriesBySlotRef[entry.slotRef] = entry
                        }
                        enqueueCommand(
                            reshuffleActionId,
                            HaftKhabisBinaryCodec.encodeToEnvelope(reshuffled.command)
                        )
                    }.onFailure { err ->
                        onErrorFa("خطا در بُر زدن مجدد دسته هفت خبیث: ${err.message}")
                    }
                }
            } else {
                val drawActionId = ActionId(
                    "hk-draw-fulfill-${hk.matchId}-r${hk.roundIndex}-d${pendingDraw.drawSeq}"
                )
                if (!isActionPendingOrApplied(drawActionId)) {
                    HaftKhabisDealGenerator.fulfillPendingDraw(
                        roomId = roomId,
                        matchState = hk,
                        entriesBySlotRef = entriesBySlotRef,
                        verifiedHpkeKeys = verifiedHpkePublicKeys,
                        nowLogicalMs = eventTime,
                        sealerHook = sealerHook
                    ).onSuccess { cmd ->
                        enqueueCommand(
                            drawActionId,
                            HaftKhabisBinaryCodec.encodeToEnvelope(cmd)
                        )
                    }.onFailure { err ->
                        onErrorFa("خطا در ارسال رمزنگاری‌شده کارت هفت خبیث: ${err.message}")
                    }
                }
            }
        } else if (hk.phase == HaftKhabisPhase.ROUND_REVEAL_PENDING) {
            val revealActionId = ActionId("hk-reveal-${hk.matchId}-r${hk.roundIndex}")
            if (!isActionPendingOrApplied(revealActionId)) {
                HaftKhabisDealGenerator.buildRoundRevealCommand(
                    matchState = hk,
                    entriesBySlotRef = entriesBySlotRef,
                    nowLogicalMs = eventTime
                ).onSuccess { cmd ->
                    enqueueCommand(revealActionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
                }.onFailure { err ->
                    onErrorFa("خطا در افشای پایان راند هفت خبیث: ${err.message}")
                }
            }
        }
    }

    private fun driveBots(
        roomId: RoomId,
        hk: HaftKhabisMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        isActionPendingOrApplied: (ActionId) -> Boolean,
        enqueueCommand: (ActionId, VersionedPayloadEnvelope) -> Unit,
        onBotEmoteEvent: (
            eventKey: String,
            botPlayerId: PlayerId,
            candidateEmoteIds: List<String>,
            nowMs: Long
        ) -> Unit
    ) {
        val roundKey = "${hk.matchId}:r${hk.roundIndex}"
        val isRoundOpening = lastObservedRoundKey != roundKey
        if (isRoundOpening) {
            lastObservedTurnCounter = hk.turnCounter
            lastObservedDrawDeliveriesCount = hk.drawDeliveries.size
            lastMoveWasHeavy = false
            botCoordinator.clearScheduledTurn()
        } else if (hk.turnCounter != lastObservedTurnCounter ||
            hk.drawDeliveries.size != lastObservedDrawDeliveriesCount
        ) {
            lastMoveWasHeavy = hk.pendingDrawCount > 0 ||
                hk.drawDeliveries.size > lastObservedDrawDeliveriesCount
            lastObservedTurnCounter = hk.turnCounter
            lastObservedDrawDeliveriesCount = hk.drawDeliveries.size
            if (hk.pendingDrawCount >= 2 || hk.singleCardCalledPlayers.isNotEmpty()) {
                val reactionKey = "hk-emote:$roundKey:t${hk.turnCounter}:d${hk.pendingDrawCount}:s${hk.singleCardCalledPlayers.size}"
                val candidateBots = hk.seatOrder.filter { BotPlayerCatalog.isBotPlayerId(it) }
                val chosenBot = hk.singleCardCalledPlayers.firstOrNull { BotPlayerCatalog.isBotPlayerId(it) }
                    ?: candidateBots.firstOrNull { it == hk.currentTurnPlayerId }
                    ?: candidateBots.firstOrNull()
                if (chosenBot != null) {
                    val emoteIds = if (chosenBot in hk.singleCardCalledPlayers) listOf("fire", "cool") else listOf("wow", "luck")
                    onBotEmoteEvent(reactionKey, chosenBot, emoteIds, nowMs)
                }
            }
        }

        if (!isLeaderWithCommittedNoOp ||
            hk.dealerPlayerId != localPlayerId ||
            hk.dealerUnavailable ||
            hk.pendingDrawRequest != null ||
            hk.phase !in setOf(HaftKhabisPhase.OPENING_SUIT_PICK, HaftKhabisPhase.PLAYING)
        ) {
            if (hk.phase != HaftKhabisPhase.PLAYING && hk.phase != HaftKhabisPhase.OPENING_SUIT_PICK) {
                botCoordinator.clearScheduledTurn()
            }
            return
        }

        val actingBotId = hk.currentTurnPlayerId?.takeIf { BotPlayerCatalog.isBotPlayerId(it) }
        if (actingBotId == null) {
            lastObservedRoundKey = roundKey
            lastMoveWasHeavy = false
            botCoordinator.clearScheduledTurn()
            return
        }

        val calledSingle = actingBotId in hk.singleCardCalledPlayers
        val turnKey = "hk:${roundKey}:t${hk.turnCounter}:p${hk.phase.name}" +
            ":d${hk.drawDeliveries.size}:s$calledSingle" +
            ":dc${hk.drawnPlayableChoice?.drawnSlotRef?.slotIndex ?: -1}:b${actingBotId.value}"

        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                val delayMs = CardGameBotPacing.delayAfterMoveMs(
                    speed = botCoordinator.currentAnimationSpeed(),
                    isWaveOpening = isRoundOpening,
                    previousMoveWasCapture = lastMoveWasHeavy
                )
                lastObservedRoundKey = roundKey
                lastMoveWasHeavy = false
                delayMs
            }
        ) return

        val entriesBySlotRef = dealerSecretEntries[roundKey]
            ?: HaftKhabisDealGenerator.openAllDealerSlotEntries(
                roomId = roomId,
                matchState = hk,
                dealerPlayerId = localPlayerId,
                dealerHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrNull()?.toMutableMap()?.also {
                dealerSecretEntries[roundKey] = it
            }
            ?: return

        val botEntries = hk.handSlotRefsByPlayer[actingBotId].orEmpty().mapNotNull { slotRef ->
            entriesBySlotRef[slotRef]?.let { secret ->
                HaftKhabisLocalCardEntry(
                    slotRef = secret.slotRef,
                    card = StandardPlayingCard.fromCode(secret.cardCode),
                    salt = secret.salt
                )
            }
        }

        val decision = HaftKhabisBotAi.chooseNextMove(
            state = hk,
            botId = actingBotId,
            handEntries = botEntries,
            difficulty = botCoordinator.currentBotDifficulty()
        ) ?: return
        val eventTime = maxOf(hk.lastEventLogicalMs + 1L, nowMs)

        // اگر ربات ۲ کارت دارد و باید «تک کارت!» اعلام کند، ابتدا اعلام را ثبت می‌کنیم
        if (decision is HaftKhabisBotAi.BotDecision.PlayCard &&
            hk.config.enforceSingleCardCallout &&
            botEntries.size == 2 &&
            actingBotId !in hk.singleCardCalledPlayers
        ) {
            val callActionId = ActionId(
                "hk-bot-call-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${actingBotId.value}"
            )
            if (!isActionPendingOrApplied(callActionId)) {
                enqueueCommand(
                    callActionId,
                    HaftKhabisBinaryCodec.encodeToEnvelope(
                        HaftKhabisCommand.CallSingleCard(playerId = actingBotId, nowLogicalMs = eventTime)
                    )
                )
            }
            return
        }

        val cmd: HaftKhabisCommand = when (decision) {
            is HaftKhabisBotAi.BotDecision.ChooseOpeningSuit ->
                HaftKhabisCommand.ChooseOpeningSuit(actingBotId, decision.suit, eventTime)
            is HaftKhabisBotAi.BotDecision.CatchSingleCard ->
                HaftKhabisCommand.CatchForgotSingleCard(actingBotId, decision.targetPlayerId, eventTime)
            is HaftKhabisBotAi.BotDecision.PlayCard -> HaftKhabisCommand.PlayCard(
                playerId = actingBotId,
                entry = decision.entry.toSecretEntry(),
                chosenWildSuit = decision.chosenWildSuit,
                penaltyTargetPlayerId = decision.penaltyTargetPlayerId,
                nowLogicalMs = eventTime
            )
            is HaftKhabisBotAi.BotDecision.DrawFromPile ->
                HaftKhabisCommand.RequestDrawFromPile(actingBotId, eventTime)
            is HaftKhabisBotAi.BotDecision.PassAfterDraw ->
                HaftKhabisCommand.PassAfterDraw(actingBotId, eventTime)
            is HaftKhabisBotAi.BotDecision.AcceptPendingPenalty ->
                HaftKhabisCommand.AcceptPendingPenalty(actingBotId, eventTime)
        }
        val actionId = ActionId(
            "hk-bot-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-" +
                "d${hk.drawDeliveries.size}-s$calledSingle-${decision::class.simpleName}-${actingBotId.value}"
        )
        if (!isActionPendingOrApplied(actionId)) {
            enqueueCommand(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        }
    }

    private fun loadOrOpenDealerEntries(
        roomId: RoomId,
        hk: HaftKhabisMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): MutableMap<DeckSlotRef, SecretCardSlotEntry>? {
        val bundleKey = "${hk.matchId}:r${hk.roundIndex}"
        val currentEpochFirstRef = hk.currentEpoch?.let { DeckSlotRef(it.deckEpoch, 0) }
        val existingMap = dealerSecretEntries[bundleKey]
        return if (existingMap != null &&
            (currentEpochFirstRef == null || currentEpochFirstRef in existingMap)
        ) {
            existingMap
        } else {
            HaftKhabisDealGenerator.openAllDealerSlotEntries(
                roomId = roomId,
                matchState = hk,
                dealerPlayerId = localPlayerId,
                dealerHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrNull()?.toMutableMap()?.also {
                dealerSecretEntries[bundleKey] = it
            }
        }
    }

    fun clearSecrets() {
        proposedDealActionIds.clear()
        proposedDealActiveSets.clear()
        cachedLocalHand = emptyList()
        cachedLocalHandKey = null
        dealerSecretEntries.clear()
    }

    fun reset() {
        proposedDealActionIds.clear()
        proposedDealActiveSets.clear()
        lastObservedRoundKey = null
        lastObservedTurnCounter = -1
        lastObservedDrawDeliveriesCount = 0
        lastMoveWasHeavy = false
        cachedLocalHand = emptyList()
        cachedLocalHandKey = null
    }
}
