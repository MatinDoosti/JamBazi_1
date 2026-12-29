package com.example.session.games.lifecycle

import com.example.game.codenames.CodenamesBinaryCodec
import com.example.game.codenames.CodenamesCommand
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesDealGenerator
import com.example.game.codenames.CodenamesDealerSecretBundle
import com.example.game.codenames.CodenamesFullRevealPayloadCodec
import com.example.game.codenames.CodenamesMatchFinishReason
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesPhase
import com.example.game.codenames.CodenamesPrivateKeycard
import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.HiddenStateSealerHook
import com.example.game.esmfamil.PersianWordNormalizer
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom

/**
 * Actor-confined lifecycle driver for Codenames (کدنیمز) HPKE keycard dealing, room-scoped
 * used-word tracking, non-leader private keycard opening/caching, dealer-unavailable cancellation,
 * and dealer-only verified single-card/full-board reveals.
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 *
 * `usedWordsNorm` intentionally stays room/session-scoped across match end, `clearSecrets()`,
 * and `reset()` to match the existing controller behavior so consecutive matches draw fresh words.
 */
internal class CodenamesLifecycleDriver {
    private val proposedDealActionIds = HashSet<ActionId>()
    private val proposedDealActiveSets = HashMap<ActionId, Set<PlayerId>>()
    private val dealerSecretBundles = LinkedHashMap<String, CodenamesDealerSecretBundle>()
    private val usedWordsNorm = HashSet<String>()
    private var cachedLocalKeycardKey: String? = null
    private var cachedLocalKeycard: CodenamesPrivateKeycard? = null

    fun localKeycard(): CodenamesPrivateKeycard? = cachedLocalKeycard

    fun hasDealerSecrets(): Boolean = dealerSecretBundles.isNotEmpty()

    fun usedNormalizedWords(): Set<String> = usedWordsNorm

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        state: CodenamesMatchState?,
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
        onErrorFa: (String) -> Unit
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH) {
            cachedLocalKeycard = null
            cachedLocalKeycardKey = null
            return
        }

        // ثبت واژگان استفاده‌شده در اتاق تا بازی‌های متوالی کلمات تازه بچینند
        for (card in state.cards) {
            usedWordsNorm += PersianWordNormalizer.normalize(card.wordFa)
        }

        // ۱. توزیع نقشه کلید مهروموم‌شده HPKE + تعهد کارت‌به‌کارت توسط رهبر فنی
        if (state.phase == CodenamesPhase.DEALING_PENDING && isLeaderWithCommittedNoOp) {
            val activeIds = state.activePlayerIds
            val allKeysVerified = activeIds.isNotEmpty() && activeIds.all { it in verifiedHpkePublicKeys }
            val dealActionId = ActionId("cn-deal-${state.matchId}")
            val previousActiveSet = proposedDealActiveSets[dealActionId]
            if (previousActiveSet != null && previousActiveSet != activeIds) {
                proposedDealActionIds.remove(dealActionId)
                proposedDealActiveSets.remove(dealActionId)
            }
            if (allKeysVerified &&
                dealActionId !in proposedDealActionIds &&
                !isActionPendingOrApplied(dealActionId)
            ) {
                CodenamesDealGenerator.generateAndSealDeal(
                    roomId = roomId,
                    matchState = state,
                    usedNormalizedWords = usedWordsNorm,
                    dealerPlayerId = localPlayerId,
                    verifiedHpkeKeys = verifiedHpkePublicKeys,
                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs),
                    sealerHook = sealerHook,
                    random = securityRandom
                ).onSuccess { generated ->
                    val res = proposeCommand(
                        dealActionId,
                        CodenamesBinaryCodec.encodeToEnvelope(generated.command)
                    )
                    if (res is ProposalResult.Accepted || res is ProposalResult.DuplicateActionId) {
                        proposedDealActionIds += dealActionId
                        proposedDealActiveSets[dealActionId] = activeIds.toSet()
                        dealerSecretBundles[state.matchId] = generated.secretBundle
                    }
                }.onFailure { err ->
                    onErrorFa("خطا در آماده‌سازی رمزنگاری «کدنیمز»: ${err.message}")
                }
            }
        }

        // ۲. گشودن محلی نقشه کلید در RAM (صرفاً برای سرگروه‌ها در کلاسیک یا اعضای طرف خود در دوئت)
        if (state.phase == CodenamesPhase.SPYMASTER_CLUE || state.phase == CodenamesPhase.OPERATIVE_GUESS) {
            if (cachedLocalKeycardKey != state.matchId &&
                localPlayerId in state.sealedKeycardsByPlayer
            ) {
                CodenamesDealGenerator.openLocalKeycard(
                    roomId = roomId,
                    matchState = state,
                    localPlayerId = localPlayerId,
                    localHpkeKeyPair = localHpkeKeyPair,
                    sealerHook = sealerHook
                ).onSuccess { keycard ->
                    cachedLocalKeycardKey = state.matchId
                    cachedLocalKeycard = keycard
                }
            }
        } else {
            cachedLocalKeycard = null
            cachedLocalKeycardKey = null
        }

        // ۳. لغو ایمن در صورت خروج غیرمنتظره پخش‌کننده پیش از تکمیل بازی
        if (state.dealerUnavailable &&
            state.phase != CodenamesPhase.MATCH_FINISHED &&
            isLeader
        ) {
            val cancelId = ActionId("cn-cancel-dealer-${state.matchId}")
            if (!isActionPendingOrApplied(cancelId)) {
                proposeCommand(
                    cancelId,
                    CodenamesBinaryCodec.encodeToEnvelope(
                        CodenamesCommand.CancelRoundDealerUnavailable(
                            nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                        )
                    )
                )
            }
            return
        }

        // ۴. افشای تأییدشده تک‌کارت پس از حدس یا افشای کامل صفحه در پایان مسابقه
        val needsSingleCardReveal =
            state.phase == CodenamesPhase.OPERATIVE_GUESS && state.pendingRevealCardIndex != null
        val needsFullReveal = state.phase == CodenamesPhase.MATCH_FINISHED &&
            !state.fullBoardRevealed &&
            state.finishReason != CodenamesMatchFinishReason.DEALER_UNAVAILABLE &&
            state.fullRevealCommitmentHash != null

        if (state.dealerPlayerId == localPlayerId && (needsSingleCardReveal || needsFullReveal)) {
            val expectedHash = state.fullRevealCommitmentHash ?: return
            val dealContext = HiddenDealContext(
                roomId = roomId,
                matchId = state.matchId,
                roundIndex = 1,
                gameId = CodenamesConstants.GAME_ID
            )
            val cached = dealerSecretBundles[state.matchId]?.takeIf { candidate ->
                HiddenStateCommitment.verifyCommitment(
                    expectedHash = expectedHash,
                    context = dealContext,
                    revealPayload = CodenamesFullRevealPayloadCodec.encode(candidate.revealPayload),
                    salt = candidate.fullRevealSalt
                )
            }
            val bundle = cached ?: CodenamesDealGenerator.openDealerSecretBundle(
                roomId = roomId,
                matchState = state,
                dealerPlayerId = localPlayerId,
                dealerHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrNull()?.also { dealerSecretBundles[state.matchId] = it }

            if (bundle != null) {
                val eventTime = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                val pendingIdx = state.pendingRevealCardIndex
                if (pendingIdx != null && state.phase == CodenamesPhase.OPERATIVE_GUESS) {
                    val (cardColor, cardSalt) = bundle.cardSecretForReveal(pendingIdx, state.duetClueGiverSide)
                    val revealCardActionId = ActionId(
                        "cn-reveal-${state.matchId}-t${state.turnCounter}-g${state.guessesMadeThisTurn}-c$pendingIdx"
                    )
                    if (!isActionPendingOrApplied(revealCardActionId)) {
                        enqueueCommand(
                            revealCardActionId,
                            CodenamesBinaryCodec.encodeToEnvelope(
                                CodenamesCommand.RevealGuessedCard(
                                    cardIndex = pendingIdx,
                                    revealedColor = cardColor,
                                    salt = cardSalt,
                                    nowLogicalMs = eventTime
                                )
                            )
                        )
                    }
                } else if (needsFullReveal) {
                    val fullActionId = ActionId("cn-full-reveal-${state.matchId}")
                    if (!isActionPendingOrApplied(fullActionId)) {
                        enqueueCommand(
                            fullActionId,
                            CodenamesBinaryCodec.encodeToEnvelope(
                                CodenamesCommand.CommitFullBoardReveal(
                                    revealPayload = bundle.revealPayload,
                                    fullRevealSalt = bundle.fullRevealSalt,
                                    nowLogicalMs = eventTime
                                )
                            )
                        )
                    }
                }
            }
        }
    }

    fun clearSecrets() {
        proposedDealActionIds.clear()
        proposedDealActiveSets.clear()
        dealerSecretBundles.clear()
        cachedLocalKeycard = null
        cachedLocalKeycardKey = null
    }

    fun reset() {
        proposedDealActionIds.clear()
        proposedDealActiveSets.clear()
        cachedLocalKeycard = null
        cachedLocalKeycardKey = null
    }
}
