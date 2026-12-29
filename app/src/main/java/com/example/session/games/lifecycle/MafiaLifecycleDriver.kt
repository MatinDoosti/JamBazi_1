package com.example.session.games.lifecycle

import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.HiddenStateSealerHook
import com.example.game.mafia.MafiaBinaryCodec
import com.example.game.mafia.MafiaCommand
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaDealGenerator
import com.example.game.mafia.MafiaDealerSecretBundle
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionPayload
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaPrivateDetectiveReport
import com.example.game.mafia.MafiaPrivateRoleCard
import com.example.game.mafia.MafiaRevealPayloadCodec
import com.example.game.mafia.MafiaRole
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
 * Actor-confined lifecycle driver for Mafia (مافیا بدون راوی) HPKE role dealing,
 * non-leader private role-card and detective-report opening/caching in RAM,
 * dealer-unavailable cancellation, day elimination verification, and night resolution.
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 */
internal class MafiaLifecycleDriver {
    private val proposedDealActionIds = HashSet<ActionId>()
    private var cachedDealerSecretBundleKey: String? = null
    private var cachedDealerSecretBundle: MafiaDealerSecretBundle? = null
    private var cachedLocalRoleCardKey: String? = null
    private var cachedLocalRoleCard: MafiaPrivateRoleCard? = null
    private var cachedLocalDetectiveMatchId: String? = null
    private val cachedLocalDetectiveReports = LinkedHashMap<Int, MafiaPrivateDetectiveReport>()

    fun localRoleCard(): MafiaPrivateRoleCard? = cachedLocalRoleCard

    fun localDetectiveReports(): List<MafiaPrivateDetectiveReport> =
        cachedLocalDetectiveReports.entries.sortedBy { it.key }.map { it.value }

    fun hasDealerSecrets(): Boolean = cachedDealerSecretBundle != null

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        state: MafiaMatchState?,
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
            clearLocalSecrets()
            return
        }

        // ۱. گشودن محلی کارت نقش خصوصی و گزارش‌های استعلام کارآگاه (برای همه همتایان، پیش از گارد رهبر)
        if (cachedLocalDetectiveMatchId != state.matchId) {
            cachedLocalDetectiveReports.clear()
            cachedLocalDetectiveMatchId = state.matchId
        }
        if (state.phase in ACTIVE_LOCAL_SECRET_PHASES) {
            if (cachedLocalRoleCardKey != state.matchId && localPlayerId in state.sealedRoleCardsByPlayer) {
                MafiaDealGenerator.openLocalRoleCard(
                    roomId = roomId,
                    matchState = state,
                    localPlayerId = localPlayerId,
                    localHpkeKeyPair = localHpkeKeyPair,
                    sealerHook = sealerHook
                ).onSuccess { card ->
                    cachedLocalRoleCardKey = state.matchId
                    cachedLocalRoleCard = card
                }
            }
            if (cachedLocalRoleCard?.role == MafiaRole.DETECTIVE) {
                for ((nightRound, ciphertext) in state.sealedDetectiveReportsByNight) {
                    if (nightRound !in cachedLocalDetectiveReports && ciphertext.isNotEmpty()) {
                        MafiaDealGenerator.openLocalDetectiveReport(
                            roomId = roomId,
                            matchId = state.matchId,
                            nightRound = nightRound,
                            localPlayerId = localPlayerId,
                            localHpkeKeyPair = localHpkeKeyPair,
                            ciphertext = ciphertext
                        ).onSuccess { report ->
                            cachedLocalDetectiveReports[nightRound] = report
                        }
                    }
                }
            }
        } else if (state.phase == MafiaPhase.DEALING_PENDING) {
            clearLocalSecrets()
        }

        // ۲. لغو ایمن بازی در صورت قطع دسترسی پخش‌کننده
        if (state.dealerUnavailable && state.phase != MafiaPhase.FINISHED && isLeader) {
            val cancelActionId = ActionId("mafia-cancel-dealer-${state.matchId}")
            if (!isActionPendingOrApplied(cancelActionId)) {
                proposeCommand(
                    cancelActionId,
                    MafiaBinaryCodec.encodeToEnvelope(
                        MafiaCommand.CancelDealerUnavailable(
                            nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                        )
                    )
                )
            }
            return
        }

        // ۳. توزیع مهروموم‌شده نقش‌ها در آغاز بازی (صرفاً رهبر با No-Op تعهدشده)
        if (state.phase == MafiaPhase.DEALING_PENDING && isLeaderWithCommittedNoOp) {
            val activeIds = state.activePlayerIds
            val allKeysVerified = activeIds.isNotEmpty() && activeIds.all { it in verifiedHpkePublicKeys }
            val dealActionId = ActionId("mafia-deal-${state.matchId}")
            if (allKeysVerified &&
                dealActionId !in proposedDealActionIds &&
                !isActionPendingOrApplied(dealActionId)
            ) {
                MafiaDealGenerator.generateAndSealRoleDeal(
                    roomId = roomId,
                    matchId = state.matchId,
                    config = state.config,
                    participants = state.participants,
                    dealerPlayerId = localPlayerId,
                    verifiedHpkeKeys = verifiedHpkePublicKeys,
                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs),
                    sealerHook = sealerHook,
                    random = securityRandom
                ).onSuccess { generated ->
                    val res = proposeCommand(
                        dealActionId,
                        MafiaBinaryCodec.encodeToEnvelope(generated.command)
                    )
                    if (res is ProposalResult.Accepted || res is ProposalResult.DuplicateActionId) {
                        proposedDealActionIds += dealActionId
                        cachedDealerSecretBundleKey = state.matchId
                        cachedDealerSecretBundle = generated.secretBundle
                    }
                }.onFailure { err ->
                    onErrorFa("خطا در آماده‌سازی رمزنگاری بازی مافیا: ${err.message}")
                }
            } else if (!allKeysVerified && activeIds.isNotEmpty() && state.dealerUnavailable) {
                val cancelActionId = ActionId("mafia-cancel-dealer-${state.matchId}")
                if (!isActionPendingOrApplied(cancelActionId)) {
                    proposeCommand(
                        cancelActionId,
                        MafiaBinaryCodec.encodeToEnvelope(
                            MafiaCommand.CancelDealerUnavailable(
                                nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                            )
                        )
                    )
                }
            }
            return
        }

        // ۴. بررسی حذف روز و حل شب صرفاً توسط پخش‌کننده
        if (state.phase == MafiaPhase.FINISHED || state.dealerPlayerId != localPlayerId) {
            return
        }

        val pendingDayElim = state.pendingDayEliminationPlayerId
        if (pendingDayElim != null) {
            val actionId = ActionId(
                "mafia-day-elim-${state.matchId}-d${state.dayRound}-${pendingDayElim.value.take(16)}"
            )
            if (isActionPendingOrApplied(actionId)) return
            val bundle = loadDealerSecretBundle(
                roomId = roomId,
                state = state,
                dealerPlayerId = localPlayerId,
                dealerHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ) ?: return
            val trueRole = bundle.revealPayload.roleByPlayerId[pendingDayElim] ?: run {
                onErrorFa("نقش بازیکن حذف‌شده در بسته محرمانه پخش‌کننده یافت نشد.")
                return
            }
            val revealedRole = if (state.config.revealEliminatedRole) trueRole else null
            val remainingAlive = state.eligibleAliveActivePlayerIds() - pendingDayElim
            val aliveMafia = remainingAlive.count { bundle.revealPayload.roleByPlayerId[it]?.isMafiaTeam == true }
            val aliveCitizens = remainingAlive.count { bundle.revealPayload.roleByPlayerId[it]?.isMafiaTeam == false }
            val isGameOver = aliveMafia == 0 || aliveMafia >= aliveCitizens
            val eventTime = maxOf(state.lastEventLogicalMs + 1L, nowMs)
            enqueueCommand(
                actionId,
                MafiaBinaryCodec.encodeToEnvelope(
                    MafiaCommand.CommitDayEliminationResult(
                        dayRound = state.dayRound,
                        eliminatedPlayerId = pendingDayElim,
                        revealedRole = revealedRole,
                        finalRevealPayload = if (isGameOver) bundle.revealPayload else null,
                        salt = if (isGameOver) bundle.salt else null,
                        nowLogicalMs = eventTime
                    )
                )
            )
            return
        }

        if (state.phase == MafiaPhase.NIGHT_RESOLVE_PENDING) {
            val actionId = ActionId("mafia-night-resolve-${state.matchId}-n${state.dayRound}")
            if (isActionPendingOrApplied(actionId)) return
            val bundle = loadDealerSecretBundle(
                roomId = roomId,
                state = state,
                dealerPlayerId = localPlayerId,
                dealerHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ) ?: return

            val decodedActions = LinkedHashMap<PlayerId, MafiaNightActionPayload>()
            for ((actorId, ciphertext) in state.sealedNightActionsByPlayer) {
                MafiaDealGenerator.openNightActionByDealer(
                    roomId = roomId,
                    matchId = state.matchId,
                    nightRound = state.dayRound,
                    dealerPlayerId = localPlayerId,
                    dealerHpkeKeyPair = localHpkeKeyPair,
                    ciphertext = ciphertext
                ).onSuccess { payload ->
                    if (payload.actorPlayerId == actorId && payload.nightRound == state.dayRound) {
                        decodedActions[actorId] = payload
                    }
                }
            }

            val outcome = MafiaDealGenerator.resolveNightActions(
                nightRound = state.dayRound,
                config = state.config,
                roleByPlayerId = bundle.revealPayload.roleByPlayerId,
                alivePlayerIds = state.eligibleAliveActivePlayerIds(),
                actionsByPlayerId = decodedActions,
                doctorSelfSavesUsed = bundle.doctorSelfSavesUsed,
                lastDoctorSaveTargetId = bundle.lastDoctorSaveTargetId,
                sniperShotUsed = bundle.sniperShotUsed,
                participants = state.participants
            )

            val sealedDetectiveReport = if (outcome.detectiveReport != null && outcome.detectivePlayerId != null) {
                val detKey = verifiedHpkePublicKeys[outcome.detectivePlayerId]
                if (detKey != null) {
                    MafiaDealGenerator.sealDetectiveReportForPlayer(
                        roomId = roomId,
                        matchId = state.matchId,
                        detectivePlayerId = outcome.detectivePlayerId,
                        detectiveHpkePublicKey = detKey,
                        report = outcome.detectiveReport
                    ).getOrElse { err ->
                        onErrorFa("خطا در مهروموم گزارش کارآگاه: ${err.message}")
                        return
                    }
                } else {
                    null
                }
            } else {
                null
            }

            val updatedBundle = bundle.copy(
                doctorSelfSavesUsed = outcome.updatedDoctorSelfSavesUsed,
                lastDoctorSaveTargetId = outcome.updatedLastDoctorSaveTargetId,
                sniperShotUsed = outcome.updatedSniperShotUsed
            )
            val isGameOver = outcome.winnerTeam != null
            val updatedDealerEnvelope = if (!isGameOver) {
                val dealerPub = verifiedHpkePublicKeys[localPlayerId] ?: localHpkeKeyPair.exportPublicKey()
                MafiaDealGenerator.sealUpdatedDealerSecretBundle(
                    roomId = roomId,
                    matchId = state.matchId,
                    dealerPlayerId = localPlayerId,
                    dealerHpkePublicKey = dealerPub,
                    bundle = updatedBundle,
                    sealerHook = sealerHook
                ).getOrElse { err ->
                    onErrorFa("خطا در به‌روزرسانی بسته محرمانه پخش‌کننده مافیا: ${err.message}")
                    return
                }
            } else {
                null
            }

            val eventTime = maxOf(state.lastEventLogicalMs + 1L, nowMs)
            enqueueCommand(
                actionId,
                MafiaBinaryCodec.encodeToEnvelope(
                    MafiaCommand.CommitNightResolution(
                        nightRound = state.dayRound,
                        morningReport = outcome.morningReport,
                        sealedDetectiveReport = sealedDetectiveReport,
                        updatedDealerSealedEnvelope = updatedDealerEnvelope,
                        finalRevealPayload = if (isGameOver) bundle.revealPayload else null,
                        salt = if (isGameOver) bundle.salt else null,
                        nowLogicalMs = eventTime
                    )
                )
            )
            cachedDealerSecretBundleKey = state.matchId
            cachedDealerSecretBundle = updatedBundle
        }
    }

    private fun loadDealerSecretBundle(
        roomId: RoomId,
        state: MafiaMatchState,
        dealerPlayerId: PlayerId,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): MafiaDealerSecretBundle? {
        val dealContext = HiddenDealContext(
            roomId = roomId,
            matchId = state.matchId,
            roundIndex = 1,
            gameId = MafiaConstants.GAME_ID
        )
        val cached = cachedDealerSecretBundle
            ?.takeIf { cachedDealerSecretBundleKey == state.matchId }
            ?.takeIf { candidate ->
                HiddenStateCommitment.verifyCommitment(
                    expectedHash = state.revealCommitmentHash,
                    context = dealContext,
                    revealPayload = MafiaRevealPayloadCodec.encode(candidate.revealPayload),
                    salt = candidate.salt
                )
            }
        if (cached != null) return cached

        return MafiaDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = state,
            dealerPlayerId = dealerPlayerId,
            dealerHpkeKeyPair = dealerHpkeKeyPair,
            sealerHook = sealerHook
        ).getOrNull()?.also { opened ->
            cachedDealerSecretBundleKey = state.matchId
            cachedDealerSecretBundle = opened
        }
    }

    private fun clearLocalSecrets() {
        cachedLocalRoleCard = null
        cachedLocalRoleCardKey = null
        cachedLocalDetectiveMatchId = null
        cachedLocalDetectiveReports.clear()
    }

    fun clearSecrets() {
        cachedDealerSecretBundle?.salt?.fill(0)
        cachedDealerSecretBundle = null
        cachedDealerSecretBundleKey = null
        clearLocalSecrets()
    }

    fun reset() {
        proposedDealActionIds.clear()
        clearLocalSecrets()
    }

    private companion object {
        val ACTIVE_LOCAL_SECRET_PHASES: Set<MafiaPhase> = setOf(
            MafiaPhase.ROLE_REVEAL,
            MafiaPhase.DAY_DISCUSSION,
            MafiaPhase.DAY_VOTING,
            MafiaPhase.DEFENSE,
            MafiaPhase.ELIMINATION_VOTE,
            MafiaPhase.NIGHT_ACTIONS,
            MafiaPhase.NIGHT_RESOLVE_PENDING,
            MafiaPhase.MORNING_REPORT,
            MafiaPhase.FINISHED
        )
    }
}
