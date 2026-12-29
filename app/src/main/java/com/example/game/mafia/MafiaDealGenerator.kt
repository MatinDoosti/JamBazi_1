package com.example.game.mafia

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateDealer
import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.SealedHiddenDealEnvelope
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.security.CryptoSecureRandom
import com.example.security.HpkePublicKey
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * تولیدکننده امن نقش‌ها، بسته‌بندی/گشایش HPKE و حل‌کننده قطعی فاز شب برای بازی «مافیا بدون راوی».
 */
object MafiaDealGenerator {

    data class GeneratedRoleDeal(
        val command: MafiaCommand.CommitSealedRoleDeal,
        val secretBundle: MafiaDealerSecretBundle,
        val envelope: SealedHiddenDealEnvelope
    )

    data class NightResolutionOutcome(
        val morningReport: MafiaMorningReport,
        val detectiveReport: MafiaPrivateDetectiveReport?,
        val detectivePlayerId: PlayerId?,
        val updatedDoctorSelfSavesUsed: Int,
        val updatedLastDoctorSaveTargetId: PlayerId?,
        val updatedSniperShotUsed: Boolean,
        val mafiaKillTargetId: PlayerId?,
        val doctorSavedTargetId: PlayerId?,
        val doctorSaveAccepted: Boolean,
        val sniperTargetId: PlayerId?,
        val sniperHitMafia: Boolean?,
        val aliveMafiaAfter: Int,
        val aliveCitizensAfter: Int,
        val winnerTeam: MafiaWinnerTeam?
    )

    fun nightActionPurpose(matchId: String, nightRound: Int): String =
        "mafia-night:$matchId:n$nightRound"

    fun detectiveReportPurpose(matchId: String, nightRound: Int): String =
        "mafia-detective:$matchId:n$nightRound"

    /**
     * توزیع متوازن نقش‌ها برای ۵ تا ۱۲ بازیکن:
     * - تعداد مافیا: `floor(playerCount / 3)` (حداقل ۱) -> همیشه ۱ پدرخوانده + مابقی مافیای ساده
     * - ۱ دکتر و ۱ کارآگاه
     * - ۱ تک‌تیرانداز اختیاری (فعال پیش‌فرض برای ۷+ بازیکن)
     * - مابقی: شهروند ساده
     */
    fun buildBalancedRoleList(playerCount: Int, enableSniper: Boolean): List<MafiaRole> {
        require(playerCount in MafiaConstants.MIN_PLAYERS..MafiaConstants.MAX_PLAYERS) {
            "Mafia requires ${MafiaConstants.MIN_PLAYERS}..${MafiaConstants.MAX_PLAYERS} players, got $playerCount"
        }
        val totalMafia = (playerCount / 3).coerceAtLeast(1)
        val regularMafiaCount = (totalMafia - 1).coerceAtLeast(0)
        val includeSniper = enableSniper && playerCount >= MafiaConstants.MIN_SNIPER_PLAYERS

        val roles = ArrayList<MafiaRole>(playerCount)
        roles += MafiaRole.GODFATHER
        repeat(regularMafiaCount) { roles += MafiaRole.MAFIA }
        roles += MafiaRole.DOCTOR
        roles += MafiaRole.DETECTIVE
        if (includeSniper) roles += MafiaRole.SNIPER
        while (roles.size < playerCount) {
            roles += MafiaRole.CITIZEN
        }
        return roles
    }

    fun assignRoles(
        activePlayers: List<GameParticipantSnapshot>,
        enableSniper: Boolean,
        random: SecurityRandom = CryptoSecureRandom()
    ): Map<PlayerId, MafiaRole> {
        val ordered = activePlayers
            .filter { it.isActive }
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        val roles = buildBalancedRoleList(ordered.size, enableSniper).toMutableList()
        shuffleMutable(roles, random)
        val result = LinkedHashMap<PlayerId, MafiaRole>(ordered.size)
        ordered.forEachIndexed { idx, p ->
            result[p.playerId] = roles[idx]
        }
        return result
    }

    fun generateAndSealRoleDeal(
        roomId: RoomId,
        matchId: String,
        config: MafiaConfig,
        participants: Map<PlayerId, GameParticipantSnapshot>,
        dealerPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook(),
        random: SecurityRandom = CryptoSecureRandom()
    ): Result<GeneratedRoleDeal> {
        val activeOrdered = participants.values
            .filter { it.isActive }
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        if (activeOrdered.size !in MafiaConstants.MIN_PLAYERS..MafiaConstants.MAX_PLAYERS) {
            return Result.failure(
                IllegalStateException(
                    "Need ${MafiaConstants.MIN_PLAYERS}..${MafiaConstants.MAX_PLAYERS} active players for Mafia, got ${activeOrdered.size}"
                )
            )
        }
        val roleByPlayer = assignRoles(activeOrdered, config.enableSniper, random)
        return sealExplicitRoleDeal(
            roomId = roomId,
            matchId = matchId,
            roleByPlayer = roleByPlayer,
            dealerPlayerId = dealerPlayerId,
            verifiedHpkeKeys = verifiedHpkeKeys,
            nowLogicalMs = nowLogicalMs,
            sealerHook = sealerHook,
            random = random
        )
    }

    fun sealExplicitRoleDeal(
        roomId: RoomId,
        matchId: String,
        roleByPlayer: Map<PlayerId, MafiaRole>,
        dealerPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook(),
        random: SecurityRandom = CryptoSecureRandom()
    ): Result<GeneratedRoleDeal> {
        if (roleByPlayer.size !in MafiaConstants.MIN_PLAYERS..MafiaConstants.MAX_PLAYERS) {
            return Result.failure(
                IllegalArgumentException("Invalid role assignment size: ${roleByPlayer.size}")
            )
        }
        val mafiaIds = roleByPlayer.entries
            .filter { it.value.isMafiaTeam }
            .map { it.key }
            .sortedBy { it.value }

        val plaintextByPlayer = LinkedHashMap<PlayerId, ByteArray>(roleByPlayer.size)
        for ((pid, role) in roleByPlayer.entries.sortedBy { it.key.value }) {
            // ایزوله‌سازی تیمی: لیست هم‌تیمی‌های مافیا صرفاً روی کارت اعضای تیم مافیا قرار می‌گیرد.
            val teammates = if (role.isMafiaTeam) {
                mafiaIds.filter { it != pid }
            } else {
                emptyList()
            }
            val card = MafiaPrivateRoleCard(
                role = role,
                mafiaTeammateIds = teammates
            )
            plaintextByPlayer[pid] = MafiaPrivateRoleCardCodec.encode(card)
        }

        val salt = random.nextBytes(32)
        val revealPayload = MafiaRevealPayload(roleByPlayerId = roleByPlayer)
        val secretBundle = MafiaDealerSecretBundle(
            revealPayload = revealPayload,
            salt = salt
        )
        val revealBytes = MafiaRevealPayloadCodec.encode(revealPayload)
        val dealerBundleBytes = MafiaDealerSecretBundleCodec.encode(secretBundle)

        val dealContext = HiddenDealContext(
            roomId = roomId,
            matchId = matchId,
            roundIndex = 1,
            gameId = MafiaConstants.GAME_ID
        )
        val sealedEnvelope = HiddenStateDealer.sealDealForPlayers(
            sealerHook = sealerHook,
            context = dealContext,
            plaintextByPlayer = plaintextByPlayer,
            verifiedHpkeKeys = verifiedHpkeKeys,
            revealPayload = revealBytes,
            salt = salt,
            dealerPlayerId = dealerPlayerId,
            dealerRevealPlaintext = dealerBundleBytes
        ).getOrElse { return Result.failure(it) }

        val commitCmd = MafiaCommand.CommitSealedRoleDeal(
            dealerPlayerId = dealerPlayerId,
            sealedRoleCardsByPlayer = sealedEnvelope.sealedPayloadsByPlayer,
            dealerSealedRevealEnvelope = sealedEnvelope.dealerSealedRevealEnvelope,
            revealCommitmentHash = sealedEnvelope.revealCommitmentHash,
            nowLogicalMs = nowLogicalMs
        )
        return Result.success(GeneratedRoleDeal(commitCmd, secretBundle, sealedEnvelope))
    }

    fun openLocalRoleCard(
        roomId: RoomId,
        matchState: MafiaMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
    ): Result<MafiaPrivateRoleCard> {
        val context = HiddenDealContext(
            roomId = roomId,
            matchId = matchState.matchId,
            roundIndex = 1,
            gameId = MafiaConstants.GAME_ID
        )
        return HiddenStateDealer.openLocalPlayerPayload(
            sealerHook = sealerHook,
            context = context,
            localPlayerId = localPlayerId,
            sealedPayloadsByPlayer = matchState.sealedRoleCardsByPlayer,
            localHpkeKeyPair = localHpkeKeyPair
        ).mapCatching { bytes ->
            MafiaPrivateRoleCardCodec.decode(bytes)
        }
    }

    fun openDealerSecretBundle(
        roomId: RoomId,
        matchState: MafiaMatchState,
        dealerPlayerId: PlayerId,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
    ): Result<MafiaDealerSecretBundle> {
        if (matchState.dealerPlayerId != dealerPlayerId) {
            return Result.failure(IllegalStateException("Local player is not the Mafia dealer"))
        }
        val context = HiddenDealContext(
            roomId = roomId,
            matchId = matchState.matchId,
            roundIndex = 1,
            gameId = MafiaConstants.GAME_ID
        )
        return HiddenStateDealer.openDealerRevealEnvelope(
            sealerHook = sealerHook,
            context = context,
            dealerPlayerId = dealerPlayerId,
            dealerSealedRevealEnvelope = matchState.dealerSealedRevealEnvelope,
            dealerHpkeKeyPair = dealerHpkeKeyPair
        ).mapCatching { bytes ->
            MafiaDealerSecretBundleCodec.decode(bytes)
        }
    }

    fun sealUpdatedDealerSecretBundle(
        roomId: RoomId,
        matchId: String,
        dealerPlayerId: PlayerId,
        dealerHpkePublicKey: HpkePublicKey,
        bundle: MafiaDealerSecretBundle,
        sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
    ): Result<ByteArray> {
        val context = HiddenDealContext(
            roomId = roomId,
            matchId = matchId,
            roundIndex = 1,
            gameId = MafiaConstants.GAME_ID
        )
        val plaintext = MafiaDealerSecretBundleCodec.encode(bundle)
        return sealerHook.sealForPlayer(
            roomId = roomId,
            gameId = MafiaConstants.GAME_ID,
            purpose = context.dealerRevealPurpose(),
            recipientPeerId = PeerId(dealerPlayerId.value),
            recipientPublicKeysetBytes = dealerHpkePublicKey.keysetBytes,
            plaintext = plaintext
        ).map { it.ciphertext }
    }

    fun sealNightActionForDealer(
        roomId: RoomId,
        matchId: String,
        dealerPlayerId: PlayerId,
        dealerHpkePublicKey: HpkePublicKey,
        payload: MafiaNightActionPayload
    ): Result<ByteArray> {
        val plaintext = MafiaNightActionPayloadCodec.encode(payload)
        return PrivatePayloadSealer.sealForRecipient(
            recipientPublicKeysetBytes = dealerHpkePublicKey.keysetBytes,
            plaintext = plaintext,
            roomId = roomId,
            purpose = nightActionPurpose(matchId, payload.nightRound),
            recipientPeerId = PeerId(dealerPlayerId.value)
        )
    }

    fun openNightActionByDealer(
        roomId: RoomId,
        matchId: String,
        nightRound: Int,
        dealerPlayerId: PlayerId,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        ciphertext: ByteArray
    ): Result<MafiaNightActionPayload> {
        return dealerHpkeKeyPair.open(
            ciphertext = ciphertext,
            roomId = roomId,
            purpose = nightActionPurpose(matchId, nightRound),
            recipientPeerId = PeerId(dealerPlayerId.value)
        ).mapCatching { bytes ->
            MafiaNightActionPayloadCodec.decode(bytes)
        }
    }

    fun sealDetectiveReportForPlayer(
        roomId: RoomId,
        matchId: String,
        detectivePlayerId: PlayerId,
        detectiveHpkePublicKey: HpkePublicKey,
        report: MafiaPrivateDetectiveReport
    ): Result<ByteArray> {
        val plaintext = MafiaPrivateDetectiveReportCodec.encode(report)
        return PrivatePayloadSealer.sealForRecipient(
            recipientPublicKeysetBytes = detectiveHpkePublicKey.keysetBytes,
            plaintext = plaintext,
            roomId = roomId,
            purpose = detectiveReportPurpose(matchId, report.nightRound),
            recipientPeerId = PeerId(detectivePlayerId.value)
        )
    }

    fun openLocalDetectiveReport(
        roomId: RoomId,
        matchId: String,
        nightRound: Int,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        ciphertext: ByteArray
    ): Result<MafiaPrivateDetectiveReport> {
        return localHpkeKeyPair.open(
            ciphertext = ciphertext,
            roomId = roomId,
            purpose = detectiveReportPurpose(matchId, nightRound),
            recipientPeerId = PeerId(localPlayerId.value)
        ).mapCatching { bytes ->
            MafiaPrivateDetectiveReportCodec.decode(bytes)
        }
    }

    /**
     * حل قطعی و خالص اقدامات شبانه بدون وابستگی به کلاک سیستم یا UI.
     */
    fun resolveNightActions(
        nightRound: Int,
        config: MafiaConfig,
        roleByPlayerId: Map<PlayerId, MafiaRole>,
        alivePlayerIds: Set<PlayerId>,
        actionsByPlayerId: Map<PlayerId, MafiaNightActionPayload>,
        doctorSelfSavesUsed: Int = 0,
        lastDoctorSaveTargetId: PlayerId? = null,
        sniperShotUsed: Boolean = false,
        participants: Map<PlayerId, GameParticipantSnapshot> = emptyMap()
    ): NightResolutionOutcome {
        val eligibleAlive = if (participants.isNotEmpty()) {
            alivePlayerIds.filterTo(LinkedHashSet()) { participants[it]?.isActive == true }
        } else {
            alivePlayerIds
        }

        // 1. Mafia night vote consensus (Godfather breaks ties)
        var godfatherVoteTarget: PlayerId? = null
        val mafiaVotes = LinkedHashMap<PlayerId, Int>()
        for (actor in eligibleAlive.sortedBy { it.value }) {
            val role = roleByPlayerId[actor] ?: continue
            if (!role.isMafiaTeam) continue
            val action = actionsByPlayerId[actor] ?: continue
            if (action.nightRound != nightRound || action.actorPlayerId != actor) continue
            if (action.actionType != MafiaNightActionType.MAFIA_VOTE_KILL) continue
            val target = action.targetPlayerId ?: continue
            if (target !in eligibleAlive) continue
            if (role == MafiaRole.GODFATHER) {
                godfatherVoteTarget = target
            }
            mafiaVotes[target] = (mafiaVotes[target] ?: 0) + 1
        }
        val mafiaKillTargetId: PlayerId? = if (mafiaVotes.isEmpty()) {
            null
        } else {
            val maxVotes = mafiaVotes.values.maxOrNull() ?: 0
            val leaders = mafiaVotes.filterValues { it == maxVotes }.keys
            when {
                leaders.size == 1 -> leaders.first()
                godfatherVoteTarget != null && godfatherVoteTarget in leaders -> godfatherVoteTarget
                else -> null
            }
        }

        // 2. Doctor save validation (self-save limit + no consecutive same-target save)
        var doctorSavedTargetId: PlayerId? = null
        var doctorSaveAccepted = false
        var updatedSelfSaves = doctorSelfSavesUsed
        var updatedLastDoctorSave: PlayerId? = null

        val doctorId = eligibleAlive.firstOrNull { roleByPlayerId[it] == MafiaRole.DOCTOR }
        if (doctorId != null) {
            val action = actionsByPlayerId[doctorId]
            if (action != null &&
                action.nightRound == nightRound &&
                action.actorPlayerId == doctorId &&
                action.actionType == MafiaNightActionType.DOCTOR_SAVE &&
                action.targetPlayerId != null &&
                action.targetPlayerId in eligibleAlive
            ) {
                val target = action.targetPlayerId
                val isSelfSave = target == doctorId
                val selfSaveAllowed = !isSelfSave || doctorSelfSavesUsed < config.doctorMaxSelfSaves
                val consecutiveAllowed =
                    !config.preventConsecutiveDoctorSave || lastDoctorSaveTargetId != target
                if (selfSaveAllowed && consecutiveAllowed) {
                    doctorSavedTargetId = target
                    doctorSaveAccepted = true
                    updatedLastDoctorSave = target
                    if (isSelfSave) {
                        updatedSelfSaves = doctorSelfSavesUsed + 1
                    }
                }
            }
        }

        // 3. Sniper 1-shot resolution (hits Mafia -> Mafia eliminated; hits Citizen -> Sniper eliminated)
        var sniperTargetId: PlayerId? = null
        var sniperHitMafia: Boolean? = null
        var sniperEliminatedId: PlayerId? = null
        var updatedSniperShotUsed = sniperShotUsed

        val sniperId = eligibleAlive.firstOrNull { roleByPlayerId[it] == MafiaRole.SNIPER }
        if (sniperId != null && !sniperShotUsed) {
            val action = actionsByPlayerId[sniperId]
            if (action != null &&
                action.nightRound == nightRound &&
                action.actorPlayerId == sniperId &&
                action.actionType == MafiaNightActionType.SNIPER_SHOOT &&
                action.targetPlayerId != null &&
                action.targetPlayerId in eligibleAlive &&
                action.targetPlayerId != sniperId
            ) {
                val target = action.targetPlayerId
                sniperTargetId = target
                updatedSniperShotUsed = true
                val targetRole = roleByPlayerId[target]
                if (targetRole != null && targetRole.isMafiaTeam) {
                    sniperHitMafia = true
                    sniperEliminatedId = target
                } else {
                    sniperHitMafia = false
                    sniperEliminatedId = sniperId
                }
            }
        }

        // 4. Detective inquiry (Godfather & Citizens appear false; regular Mafia appears true)
        var detectiveReport: MafiaPrivateDetectiveReport? = null
        val detectiveId = eligibleAlive.firstOrNull { roleByPlayerId[it] == MafiaRole.DETECTIVE }
        if (detectiveId != null) {
            val action = actionsByPlayerId[detectiveId]
            if (action != null &&
                action.nightRound == nightRound &&
                action.actorPlayerId == detectiveId &&
                action.actionType == MafiaNightActionType.DETECTIVE_INSPECT &&
                action.targetPlayerId != null &&
                action.targetPlayerId in eligibleAlive &&
                action.targetPlayerId != detectiveId
            ) {
                val target = action.targetPlayerId
                val targetRole = roleByPlayerId[target]
                if (targetRole != null) {
                    detectiveReport = MafiaPrivateDetectiveReport(
                        nightRound = nightRound,
                        targetPlayerId = target,
                        isMafiaResult = targetRole.appearsMafiaToDetective
                    )
                }
            }
        }

        // 5. Combine night eliminations deterministically
        val eliminatedSet = LinkedHashSet<PlayerId>()
        if (mafiaKillTargetId != null && mafiaKillTargetId != doctorSavedTargetId) {
            eliminatedSet += mafiaKillTargetId
        }
        if (sniperEliminatedId != null) {
            eliminatedSet += sniperEliminatedId
        }
        val eliminatedSorted = eliminatedSet.sortedBy { it.value }
        val wasQuietNight = eliminatedSorted.isEmpty()

        val revealedRoles = if (config.revealEliminatedRole && eliminatedSorted.isNotEmpty()) {
            eliminatedSorted.associateWith { roleByPlayerId.getValue(it) }
        } else {
            emptyMap()
        }

        val summaryFa = if (wasQuietNight) {
            "شب آرامی بود؛ هیچ بازیکنی در این شب حذف نشد."
        } else {
            val names = eliminatedSorted.joinToString("، ") { pid ->
                participants[pid]?.displayName ?: pid.value
            }
            "در شب گذشته حذف شدند: $names"
        }

        val morningReport = MafiaMorningReport(
            roundNumber = nightRound,
            eliminatedPlayerIds = eliminatedSorted,
            wasQuietNight = wasQuietNight,
            revealedRolesByPlayerId = revealedRoles,
            summaryFa = summaryFa
        )

        val remainingAlive = eligibleAlive - eliminatedSet
        val aliveMafiaAfter = remainingAlive.count { roleByPlayerId[it]?.isMafiaTeam == true }
        val aliveCitizensAfter = remainingAlive.count { roleByPlayerId[it]?.isMafiaTeam == false }
        val winnerTeam = when {
            aliveMafiaAfter == 0 -> MafiaWinnerTeam.CITIZENS
            aliveMafiaAfter >= aliveCitizensAfter -> MafiaWinnerTeam.MAFIA
            else -> null
        }

        return NightResolutionOutcome(
            morningReport = morningReport,
            detectiveReport = detectiveReport,
            detectivePlayerId = detectiveId,
            updatedDoctorSelfSavesUsed = updatedSelfSaves,
            updatedLastDoctorSaveTargetId = updatedLastDoctorSave,
            updatedSniperShotUsed = updatedSniperShotUsed,
            mafiaKillTargetId = mafiaKillTargetId,
            doctorSavedTargetId = doctorSavedTargetId,
            doctorSaveAccepted = doctorSaveAccepted,
            sniperTargetId = sniperTargetId,
            sniperHitMafia = sniperHitMafia,
            aliveMafiaAfter = aliveMafiaAfter,
            aliveCitizensAfter = aliveCitizensAfter,
            winnerTeam = winnerTeam
        )
    }

    private fun <T> shuffleMutable(list: MutableList<T>, random: SecurityRandom) {
        for (i in list.lastIndex downTo 1) {
            val j = nextIntBounded(random, i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }

    private fun nextIntBounded(random: SecurityRandom, bound: Int): Int {
        require(bound > 0)
        val raw = random.nextBytes(4)
        val unsigned = ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN).int.toLong() and 0xFFFF_FFFFL
        return (unsigned % bound.toLong()).toInt()
    }
}
