package com.example.session.games.lifecycle

import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.HiddenStateSealerHook
import com.example.game.esmfamil.PersianWordNormalizer
import com.example.game.spy.SpyBinaryCodec
import com.example.game.spy.SpyCommand
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyDealerSecretBundle
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyPrivateRoleCard
import com.example.game.spy.SpyRevealPayloadCodec
import com.example.game.spy.SpyRoundDealGenerator
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpySecretRole
import com.example.game.spy.SpyVariantMode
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
 * Actor-confined lifecycle driver for Spy (جاسوس) HPKE role dealing, non-leader private role-card
 * opening/caching, dealer-unavailable cancellation, and dealer-only SHA-256 commitment reveals
 * (including sheriff shot elimination, Mr. White guess mode, multi-elimination, and last-chance guess).
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 */
internal class SpyLifecycleDriver {
    private val proposedDealActionIds = HashSet<ActionId>()
    private val proposedDealActiveSets = HashMap<ActionId, Set<PlayerId>>()
    private val dealerSecretBundles = LinkedHashMap<String, SpyDealerSecretBundle>()
    private var cachedLocalRoleCardKey: String? = null
    private var cachedLocalRoleCard: SpyPrivateRoleCard? = null

    fun localRoleCard(): SpyPrivateRoleCard? = cachedLocalRoleCard

    fun hasDealerSecrets(): Boolean = dealerSecretBundles.isNotEmpty()

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        state: SpyMatchState?,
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
            cachedLocalRoleCard = null
            cachedLocalRoleCardKey = null
            return
        }

        val round = state.currentRound

        // ۱. توزیع مهروموم‌شده HPKE در آغاز هر راند توسط رهبر فنی (صفر متن ساده در لاگ)
        if (state.phase == SpyRoundPhase.DEALING_PENDING && isLeaderWithCommittedNoOp) {
            val activeIds = state.activePlayerIds
            val allKeysVerified = activeIds.isNotEmpty() && activeIds.all { it in verifiedHpkePublicKeys }
            val dealActionId = ActionId("spy-deal-${state.matchId}-r${state.currentRoundIndex}")
            val previousActiveSet = proposedDealActiveSets[dealActionId]
            if (previousActiveSet != null && previousActiveSet != activeIds) {
                proposedDealActionIds.remove(dealActionId)
                proposedDealActiveSets.remove(dealActionId)
            }
            if (allKeysVerified &&
                dealActionId !in proposedDealActionIds &&
                !isActionPendingOrApplied(dealActionId)
            ) {
                SpyRoundDealGenerator.generateAndSealRoundDeal(
                    roomId = roomId,
                    matchId = state.matchId,
                    roundIndex = state.currentRoundIndex,
                    config = state.config,
                    participants = state.participants,
                    usedLocationIds = state.usedLocationIds,
                    dealerPlayerId = localPlayerId,
                    verifiedHpkeKeys = verifiedHpkePublicKeys,
                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs),
                    sealerHook = sealerHook,
                    random = securityRandom
                ).onSuccess { generated ->
                    val res = proposeCommand(
                        dealActionId,
                        SpyBinaryCodec.encodeToEnvelope(generated.command)
                    )
                    if (res is ProposalResult.Accepted || res is ProposalResult.DuplicateActionId) {
                        proposedDealActionIds += dealActionId
                        proposedDealActiveSets[dealActionId] = activeIds.toSet()
                        dealerSecretBundles["${state.matchId}:r${state.currentRoundIndex}"] =
                            generated.secretBundle
                    }
                }.onFailure { err ->
                    onErrorFa("خطا در آماده‌سازی رمزنگاری راند جاسوس: ${err.message}")
                }
            }
        }

        // ۲. گشودن محلی کارت نقش خصوصی فقط روی دستگاه خود بازیکن در حافظه RAM
        if (round != null && state.phase in ACTIVE_LOCAL_CARD_PHASES) {
            val cardKey = "${state.matchId}:r${round.roundIndex}"
            if (cachedLocalRoleCardKey != cardKey && localPlayerId in round.sealedRoleCardsByPlayer) {
                SpyRoundDealGenerator.openLocalRoleCard(
                    roomId = roomId,
                    matchState = state,
                    localPlayerId = localPlayerId,
                    localHpkeKeyPair = localHpkeKeyPair,
                    sealerHook = sealerHook
                ).onSuccess { card ->
                    cachedLocalRoleCardKey = cardKey
                    cachedLocalRoleCard = card
                }
            }
        } else if (state.phase == SpyRoundPhase.DEALING_PENDING || state.phase == SpyRoundPhase.MATCH_FINISHED) {
            cachedLocalRoleCard = null
            cachedLocalRoleCardKey = null
        }

        // ۳. پاسخ قطعی پخش‌کننده برای باز کردن فرصت حدس نهایی جاسوس یا ثبت افشای تأییدشده SHA-256
        if (round != null && round.revealedOutcome == null) {
            if (round.dealerUnavailable && isLeader) {
                val cancelActionId = ActionId("spy-cancel-dealer-${state.matchId}-r${round.roundIndex}")
                if (!isActionPendingOrApplied(cancelActionId)) {
                    proposeCommand(
                        cancelActionId,
                        SpyBinaryCodec.encodeToEnvelope(
                            SpyCommand.CancelRoundDealerUnavailable(
                                roundIndex = round.roundIndex,
                                nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs)
                            )
                        )
                    )
                }
                return
            }

            if (round.dealerPlayerId == localPlayerId &&
                (round.awaitingIndictmentResolution || round.awaitingReveal || round.pendingSheriffShot != null)
            ) {
                val bundleKey = "${state.matchId}:r${round.roundIndex}"
                val dealContext = HiddenDealContext(
                    roomId = roomId,
                    matchId = state.matchId,
                    roundIndex = round.roundIndex,
                    gameId = SpyConstants.GAME_ID
                )
                val cached = dealerSecretBundles[bundleKey]?.takeIf { candidate ->
                    HiddenStateCommitment.verifyCommitment(
                        expectedHash = round.revealCommitmentHash,
                        context = dealContext,
                        revealPayload = SpyRevealPayloadCodec.encode(candidate.revealPayload),
                        salt = candidate.salt
                    )
                }
                val bundle = cached
                    ?: SpyRoundDealGenerator.openDealerSecretBundle(
                        roomId = roomId,
                        matchState = state,
                        dealerPlayerId = localPlayerId,
                        dealerHpkeKeyPair = localHpkeKeyPair,
                        sealerHook = sealerHook
                    ).getOrNull()?.also { dealerSecretBundles[bundleKey] = it }

                if (bundle != null) {
                    val eventTime = maxOf(round.lastEventLogicalMs + 1L, nowMs)
                    val mode = state.config.resolvedVariantMode
                    val revealPayload = bundle.revealPayload
                    val spySet = revealPayload.spyPlayerIds.toSet()

                    fun proposeReveal() {
                        val revealActionId = ActionId("spy-reveal-${state.matchId}-r${round.roundIndex}")
                        if (!isActionPendingOrApplied(revealActionId)) {
                            enqueueCommand(
                                revealActionId,
                                SpyBinaryCodec.encodeToEnvelope(
                                    SpyCommand.CommitRoundReveal(
                                        roundIndex = round.roundIndex,
                                        revealPayload = revealPayload,
                                        salt = bundle.salt,
                                        nowLogicalMs = eventTime
                                    )
                                )
                            )
                        }
                    }

                    val pendingShot = round.pendingSheriffShot
                    if (pendingShot != null) {
                        val isSheriff = pendingShot.shooterPlayerId == revealPayload.sheriffPlayerId
                        val isTargetTrueSpy = pendingShot.targetPlayerId in spySet &&
                            pendingShot.targetPlayerId != revealPayload.jokerPlayerId
                        val remainingAfterShot =
                            round.remainingActivePlayerIds(state.activePlayerIds) - pendingShot.targetPlayerId
                        val remainingSpies =
                            spySet.count { it in remainingAfterShot && it != revealPayload.jokerPlayerId }
                        if (isSheriff && isTargetTrueSpy && remainingSpies > 0) {
                            val elimActionId = ActionId("spy-sheriff-elim-${state.matchId}-r${round.roundIndex}")
                            if (!isActionPendingOrApplied(elimActionId)) {
                                enqueueCommand(
                                    elimActionId,
                                    SpyBinaryCodec.encodeToEnvelope(
                                        SpyCommand.ResolveSheriffShotElimination(
                                            roundIndex = round.roundIndex,
                                            shooterPlayerId = pendingShot.shooterPlayerId,
                                            eliminatedSpyPlayerId = pendingShot.targetPlayerId,
                                            nowLogicalMs = eventTime
                                        )
                                    )
                                )
                            }
                        } else {
                            proposeReveal()
                        }
                        return
                    }

                    if (round.pendingMrWhiteGuessMode &&
                        (round.pendingMrWhiteGuess != null || round.spyGuessTimedOut)
                    ) {
                        val mrGuess = round.pendingMrWhiteGuess
                        val mrWhiteWon = mrGuess != null &&
                            mrGuess.guesserPlayerId == revealPayload.mrWhitePlayerId &&
                            PersianWordNormalizer.normalize(mrGuess.guessedWordFa) ==
                            PersianWordNormalizer.normalize(
                                revealPayload.citizenWordFa ?: revealPayload.locationNameFa
                            )
                        val caught = round.caughtSpyPlayerId
                        if (mrWhiteWon || caught == null) {
                            proposeReveal()
                        } else {
                            val remainingAfter = round.remainingActivePlayerIds(state.activePlayerIds) - caught
                            val remNonCitizens = spySet.count { it in remainingAfter }
                            val remCitizens = remainingAfter.count { it !in spySet }
                            if (remNonCitizens > 0 && remNonCitizens < remCitizens) {
                                val elimActionId = ActionId(
                                    "spy-elim-${state.matchId}-r${round.roundIndex}-${round.eliminatedPlayerIds.size}"
                                )
                                if (!isActionPendingOrApplied(elimActionId)) {
                                    enqueueCommand(
                                        elimActionId,
                                        SpyBinaryCodec.encodeToEnvelope(
                                            SpyCommand.ResolveMultiEliminationStep(
                                                roundIndex = round.roundIndex,
                                                eliminatedPlayerId = caught,
                                                eliminatedRole = SpySecretRole.MR_WHITE,
                                                nowLogicalMs = eventTime
                                            )
                                        )
                                    )
                                }
                            } else {
                                proposeReveal()
                            }
                        }
                        return
                    }

                    val indicted = round.indictedPlayerId
                    if (round.awaitingIndictmentResolution && indicted != null) {
                        val remainingAfter = round.remainingActivePlayerIds(state.activePlayerIds) - indicted
                        when (mode) {
                            SpyVariantMode.MR_WHITE -> {
                                if (indicted == revealPayload.mrWhitePlayerId && round.pendingMrWhiteGuess == null) {
                                    val openMrActionId =
                                        ActionId("spy-open-mrwhite-${state.matchId}-r${round.roundIndex}")
                                    if (!isActionPendingOrApplied(openMrActionId)) {
                                        enqueueCommand(
                                            openMrActionId,
                                            SpyBinaryCodec.encodeToEnvelope(
                                                SpyCommand.OpenMrWhiteGuess(
                                                    roundIndex = round.roundIndex,
                                                    mrWhitePlayerId = indicted,
                                                    nowLogicalMs = eventTime
                                                )
                                            )
                                        )
                                    }
                                } else {
                                    val remNonCitizens = spySet.count { it in remainingAfter }
                                    val remCitizens = remainingAfter.count { it !in spySet }
                                    if (remNonCitizens == 0 || remNonCitizens >= remCitizens) {
                                        proposeReveal()
                                    } else {
                                        val elimRole = revealPayload.trueRoleByPlayerId[indicted]
                                            ?: if (indicted in spySet) SpySecretRole.BLIND_SPY
                                            else SpySecretRole.CITIZEN
                                        val elimActionId = ActionId(
                                            "spy-elim-${state.matchId}-r${round.roundIndex}-${round.eliminatedPlayerIds.size}"
                                        )
                                        if (!isActionPendingOrApplied(elimActionId)) {
                                            enqueueCommand(
                                                elimActionId,
                                                SpyBinaryCodec.encodeToEnvelope(
                                                    SpyCommand.ResolveMultiEliminationStep(
                                                        roundIndex = round.roundIndex,
                                                        eliminatedPlayerId = indicted,
                                                        eliminatedRole = elimRole,
                                                        nowLogicalMs = eventTime
                                                    )
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                            SpyVariantMode.BLACK_SPY -> {
                                if (indicted == revealPayload.jokerPlayerId) {
                                    proposeReveal()
                                } else if (indicted in spySet) {
                                    val remSpies = spySet.count { it in remainingAfter }
                                    val remCitizens = remainingAfter.count { it !in spySet }
                                    if (remSpies > 0 && remSpies < remCitizens) {
                                        val elimActionId = ActionId(
                                            "spy-elim-${state.matchId}-r${round.roundIndex}-${round.eliminatedPlayerIds.size}"
                                        )
                                        if (!isActionPendingOrApplied(elimActionId)) {
                                            enqueueCommand(
                                                elimActionId,
                                                SpyBinaryCodec.encodeToEnvelope(
                                                    SpyCommand.ResolveMultiEliminationStep(
                                                        roundIndex = round.roundIndex,
                                                        eliminatedPlayerId = indicted,
                                                        eliminatedRole = SpySecretRole.SPY,
                                                        nowLogicalMs = eventTime
                                                    )
                                                )
                                            )
                                        }
                                    } else if (state.config.allowSpyLastChanceGuess &&
                                        round.pendingSpyGuess == null
                                    ) {
                                        val openGuessActionId =
                                            ActionId("spy-open-guess-${state.matchId}-r${round.roundIndex}")
                                        if (!isActionPendingOrApplied(openGuessActionId)) {
                                            enqueueCommand(
                                                openGuessActionId,
                                                SpyBinaryCodec.encodeToEnvelope(
                                                    SpyCommand.OpenSpyLastChanceGuess(
                                                        roundIndex = round.roundIndex,
                                                        caughtSpyPlayerId = indicted,
                                                        nowLogicalMs = eventTime
                                                    )
                                                )
                                            )
                                        }
                                    } else {
                                        proposeReveal()
                                    }
                                } else {
                                    proposeReveal()
                                }
                            }
                            SpyVariantMode.BLIND_SPY -> {
                                if (indicted in spySet) {
                                    val remSpies = spySet.count { it in remainingAfter }
                                    val remCitizens = remainingAfter.count { it !in spySet }
                                    if (remSpies > 0 && remSpies < remCitizens) {
                                        val elimActionId = ActionId(
                                            "spy-elim-${state.matchId}-r${round.roundIndex}-${round.eliminatedPlayerIds.size}"
                                        )
                                        if (!isActionPendingOrApplied(elimActionId)) {
                                            enqueueCommand(
                                                elimActionId,
                                                SpyBinaryCodec.encodeToEnvelope(
                                                    SpyCommand.ResolveMultiEliminationStep(
                                                        roundIndex = round.roundIndex,
                                                        eliminatedPlayerId = indicted,
                                                        eliminatedRole = SpySecretRole.BLIND_SPY,
                                                        nowLogicalMs = eventTime
                                                    )
                                                )
                                            )
                                        }
                                    } else {
                                        proposeReveal()
                                    }
                                } else {
                                    proposeReveal()
                                }
                            }
                            else -> {
                                if (indicted in spySet &&
                                    state.config.allowSpyLastChanceGuess &&
                                    round.pendingSpyGuess == null
                                ) {
                                    val openGuessActionId =
                                        ActionId("spy-open-guess-${state.matchId}-r${round.roundIndex}")
                                    if (!isActionPendingOrApplied(openGuessActionId)) {
                                        enqueueCommand(
                                            openGuessActionId,
                                            SpyBinaryCodec.encodeToEnvelope(
                                                SpyCommand.OpenSpyLastChanceGuess(
                                                    roundIndex = round.roundIndex,
                                                    caughtSpyPlayerId = indicted,
                                                    nowLogicalMs = eventTime
                                                )
                                            )
                                        )
                                    }
                                } else {
                                    proposeReveal()
                                }
                            }
                        }
                    } else {
                        proposeReveal()
                    }
                }
            }
        }
    }

    fun clearSecrets() {
        proposedDealActionIds.clear()
        proposedDealActiveSets.clear()
        dealerSecretBundles.values.forEach { it.salt.fill(0) }
        dealerSecretBundles.clear()
        cachedLocalRoleCard = null
        cachedLocalRoleCardKey = null
    }

    fun reset() {
        proposedDealActionIds.clear()
        proposedDealActiveSets.clear()
        cachedLocalRoleCard = null
        cachedLocalRoleCardKey = null
    }

    private companion object {
        val ACTIVE_LOCAL_CARD_PHASES: Set<SpyRoundPhase> = setOf(
            SpyRoundPhase.ROLE_REVEAL,
            SpyRoundPhase.DISCUSSION,
            SpyRoundPhase.VOTING,
            SpyRoundPhase.FINAL_VOTING,
            SpyRoundPhase.SPY_GUESS
        )
    }
}
