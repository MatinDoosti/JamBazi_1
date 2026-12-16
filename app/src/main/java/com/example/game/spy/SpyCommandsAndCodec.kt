package com.example.game.spy

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.game.core.HiddenStateCommitment
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی و تعهدشونده در لاگ Raft برای بازی «جاسوس» (`JBSP`).
 */
sealed interface SpyCommand {
    data class CommitSealedRoundDeal(
        val roundIndex: Int,
        val dealerPlayerId: PlayerId,
        val startingAskerPlayerId: PlayerId,
        val sealedRoleCardsByPlayer: Map<PlayerId, ByteArray>,
        val dealerSealedRevealEnvelope: ByteArray,
        val revealCommitmentHash: ByteArray,
        val nowLogicalMs: Long
    ) : SpyCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitSealedRoundDeal) return false
            if (roundIndex != other.roundIndex ||
                dealerPlayerId != other.dealerPlayerId ||
                startingAskerPlayerId != other.startingAskerPlayerId ||
                !dealerSealedRevealEnvelope.contentEquals(other.dealerSealedRevealEnvelope) ||
                !revealCommitmentHash.contentEquals(other.revealCommitmentHash) ||
                nowLogicalMs != other.nowLogicalMs ||
                sealedRoleCardsByPlayer.size != other.sealedRoleCardsByPlayer.size
            ) return false
            for ((k, v) in sealedRoleCardsByPlayer) {
                val ov = other.sealedRoleCardsByPlayer[k] ?: return false
                if (!v.contentEquals(ov)) return false
            }
            return true
        }

        override fun hashCode(): Int {
            var r = roundIndex
            r = 31 * r + dealerPlayerId.hashCode()
            r = 31 * r + startingAskerPlayerId.hashCode()
            r = 31 * r + revealCommitmentHash.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class AcknowledgeRoleSeen(
        val playerId: PlayerId,
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class ExpireRoleRevealGrace(
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class StartAccusationVote(
        val accuserPlayerId: PlayerId,
        val accusedPlayerId: PlayerId,
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class CastVote(
        val voterPlayerId: PlayerId,
        val roundIndex: Int,
        val voteSeq: Int,
        val suspectPlayerId: PlayerId?,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class ExpireVoteTimer(
        val roundIndex: Int,
        val voteSeq: Int,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class ExpireDiscussionTimer(
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class OpenSpyLastChanceGuess(
        val roundIndex: Int,
        val caughtSpyPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class SubmitSpyLocationGuess(
        val playerId: PlayerId,
        val roundIndex: Int,
        val guessedLocationId: String,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class ExpireSpyGuessTimer(
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class CommitRoundReveal(
        val roundIndex: Int,
        val revealPayload: SpyRoundRevealPayload,
        val salt: ByteArray,
        val nowLogicalMs: Long
    ) : SpyCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitRoundReveal) return false
            return roundIndex == other.roundIndex &&
                revealPayload == other.revealPayload &&
                salt.contentEquals(other.salt) &&
                nowLogicalMs == other.nowLogicalMs
        }

        override fun hashCode(): Int {
            var r = roundIndex
            r = 31 * r + revealPayload.hashCode()
            r = 31 * r + salt.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class AdvanceAfterRoundReveal(
        val actorPlayerId: PlayerId,
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class CancelRoundDealerUnavailable(
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class SheriffShoot(
        val shooterPlayerId: PlayerId,
        val targetPlayerId: PlayerId,
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class ResolveSheriffShotElimination(
        val roundIndex: Int,
        val shooterPlayerId: PlayerId,
        val eliminatedSpyPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class OpenMrWhiteGuess(
        val roundIndex: Int,
        val mrWhitePlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class SubmitMrWhiteWordGuess(
        val playerId: PlayerId,
        val roundIndex: Int,
        val guessedWordFa: String,
        val nowLogicalMs: Long
    ) : SpyCommand

    data class ResolveMultiEliminationStep(
        val roundIndex: Int,
        val eliminatedPlayerId: PlayerId,
        val eliminatedRole: SpySecretRole,
        val nowLogicalMs: Long
    ) : SpyCommand
}

/**
 * کدگذار باینری کارت نقش خصوصی داخل HPKE (هرگز به‌صورت متن ساده در لاگ Raft ذخیره نمی‌شود).
 */
object SpyPrivateRoleCardCodec {
    private const val CARD_VERSION_1: Int = 1
    private const val CARD_VERSION_2: Int = 2

    fun encode(card: SpyPrivateRoleCard): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(CARD_VERSION_2)
        w.writeInt(card.roundIndex)
        w.writeBoolean(card.isSpy)
        writeNullableString(w, card.locationId)
        writeNullableString(w, card.locationNameFa)
        writeNullableString(w, card.locationCategoryFa)
        writeNullableString(w, card.roleNameFa)
        w.writeInt(card.fellowSpyNamesFa.size)
        for (name in card.fellowSpyNamesFa) {
            w.writeString(name)
        }
        w.writeString(card.variantMode.wireCode)
        w.writeString(card.secretRole.wireCode)
        writeNullableString(w, card.hintCategoryFa)
        w.writeInt(card.knownSpyNamesFa.size)
        for (name in card.knownSpyNamesFa) {
            w.writeString(name)
        }
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): SpyPrivateRoleCard {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != CARD_VERSION_1 && version != CARD_VERSION_2) {
            throw PayloadEnvelopeCodecException("Unsupported SpyPrivateRoleCard version: $version")
        }
        val roundIndex = r.readInt()
        val isSpy = r.readBoolean()
        val locId = readNullableString(r)
        val locName = readNullableString(r)
        val locCat = readNullableString(r)
        val role = readNullableString(r)
        val fellowCount = r.readInt()
        if (fellowCount !in 0..SpyConstants.MAX_PLAYERS) {
            throw PayloadEnvelopeCodecException("Invalid fellowSpyNamesFa count: $fellowCount")
        }
        val fellows = ArrayList<String>(fellowCount)
        repeat(fellowCount) { fellows += r.readString() }

        var variantMode = if (role != null) SpyVariantMode.CLASSIC_ROLES else SpyVariantMode.SIMPLE_LOCATION
        var secretRole = if (isSpy) SpySecretRole.SPY else SpySecretRole.CITIZEN
        var hintCategoryFa: String? = null
        var knownSpyNames: List<String> = emptyList()

        if (version >= CARD_VERSION_2) {
            variantMode = SpyVariantMode.fromWireCode(r.readString())
            secretRole = SpySecretRole.fromWireCode(r.readString())
            hintCategoryFa = readNullableString(r)
            val knownCount = r.readInt()
            if (knownCount !in 0..SpyConstants.MAX_PLAYERS) {
                throw PayloadEnvelopeCodecException("Invalid knownSpyNamesFa count: $knownCount")
            }
            val list = ArrayList<String>(knownCount)
            repeat(knownCount) { list += r.readString() }
            knownSpyNames = list
        }

        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in SpyPrivateRoleCard")
        }
        return SpyPrivateRoleCard(
            roundIndex = roundIndex,
            isSpy = isSpy,
            locationId = locId,
            locationNameFa = locName,
            locationCategoryFa = locCat,
            roleNameFa = role,
            fellowSpyNamesFa = fellows,
            variantMode = variantMode,
            secretRole = secretRole,
            hintCategoryFa = hintCategoryFa,
            knownSpyNamesFa = knownSpyNames
        )
    }

    private fun writeNullableString(w: GameBinaryWriter, value: String?) {
        w.writeBoolean(value != null)
        if (value != null) w.writeString(value)
    }

    private fun readNullableString(r: GameBinaryReader): String? =
        if (r.readBoolean()) r.readString() else null
}

/**
 * کدگذار کانونیکال باینری برای [SpyRoundRevealPayload] (ورودی دقیق SHA-256 تعهد پایان دور).
 */
object SpyRevealPayloadCodec {
    private const val REVEAL_VERSION_1: Int = 1
    private const val REVEAL_VERSION_2: Int = 2

    fun encode(payload: SpyRoundRevealPayload): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(REVEAL_VERSION_2)
        w.writeInt(payload.roundIndex)
        w.writeString(payload.locationId)
        w.writeString(payload.locationNameFa)
        w.writeString(payload.locationCategoryFa)
        val sortedSpies = payload.spyPlayerIds.sortedBy { it.value }
        w.writeInt(sortedSpies.size)
        for (spy in sortedSpies) {
            w.writeString(spy.value)
        }
        val sortedRoles = payload.roleByPlayerId.entries.sortedBy { it.key.value }
        w.writeInt(sortedRoles.size)
        for ((pid, role) in sortedRoles) {
            w.writeString(pid.value)
            w.writeString(role)
        }
        w.writeString(payload.variantMode.wireCode)
        writeNullablePlayer(w, payload.sheriffPlayerId)
        writeNullablePlayer(w, payload.jokerPlayerId)
        writeNullablePlayer(w, payload.informantPlayerId)
        writeNullablePlayer(w, payload.mrWhitePlayerId)
        writeNullableString(w, payload.citizenWordFa)
        writeNullableString(w, payload.spyWordFa)
        val sortedTrueRoles = payload.trueRoleByPlayerId.entries.sortedBy { it.key.value }
        w.writeInt(sortedTrueRoles.size)
        for ((pid, sRole) in sortedTrueRoles) {
            w.writeString(pid.value)
            w.writeString(sRole.wireCode)
        }
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): SpyRoundRevealPayload {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != REVEAL_VERSION_1 && version != REVEAL_VERSION_2) {
            throw PayloadEnvelopeCodecException("Unsupported SpyRoundRevealPayload version: $version")
        }
        val roundIndex = r.readInt()
        val locId = r.readString()
        val locName = r.readString()
        val locCat = r.readString()
        val spyCount = r.readInt()
        if (spyCount !in 1..SpyConstants.MAX_PLAYERS) {
            throw PayloadEnvelopeCodecException("Invalid spy count in reveal payload: $spyCount")
        }
        val spies = ArrayList<PlayerId>(spyCount)
        repeat(spyCount) { spies += PlayerId(r.readString()) }
        val roleCount = r.readInt()
        if (roleCount !in 0..SpyConstants.MAX_PLAYERS) {
            throw PayloadEnvelopeCodecException("Invalid role count in reveal payload: $roleCount")
        }
        val roles = LinkedHashMap<PlayerId, String>(roleCount)
        repeat(roleCount) {
            val pid = PlayerId(r.readString())
            val role = r.readString()
            roles[pid] = role
        }

        var variantMode = if (roles.isNotEmpty()) SpyVariantMode.CLASSIC_ROLES else SpyVariantMode.SIMPLE_LOCATION
        var sheriffId: PlayerId? = null
        var jokerId: PlayerId? = null
        var informantId: PlayerId? = null
        var mrWhiteId: PlayerId? = null
        var citizenWord: String? = null
        var spyWord: String? = null
        val trueRoles = LinkedHashMap<PlayerId, SpySecretRole>()

        if (version >= REVEAL_VERSION_2) {
            variantMode = SpyVariantMode.fromWireCode(r.readString())
            sheriffId = readNullablePlayer(r)
            jokerId = readNullablePlayer(r)
            informantId = readNullablePlayer(r)
            mrWhiteId = readNullablePlayer(r)
            citizenWord = readNullableString(r)
            spyWord = readNullableString(r)
            val trueRoleCount = r.readInt()
            if (trueRoleCount !in 0..SpyConstants.MAX_PLAYERS) {
                throw PayloadEnvelopeCodecException("Invalid trueRoleByPlayerId count: $trueRoleCount")
            }
            repeat(trueRoleCount) {
                val pid = PlayerId(r.readString())
                val role = SpySecretRole.fromWireCode(r.readString())
                trueRoles[pid] = role
            }
        }

        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in SpyRoundRevealPayload")
        }
        return SpyRoundRevealPayload(
            roundIndex = roundIndex,
            locationId = locId,
            locationNameFa = locName,
            locationCategoryFa = locCat,
            spyPlayerIds = spies,
            roleByPlayerId = roles,
            variantMode = variantMode,
            sheriffPlayerId = sheriffId,
            jokerPlayerId = jokerId,
            informantPlayerId = informantId,
            mrWhitePlayerId = mrWhiteId,
            citizenWordFa = citizenWord,
            spyWordFa = spyWord,
            trueRoleByPlayerId = trueRoles
        )
    }

    private fun writeNullablePlayer(w: GameBinaryWriter, pid: PlayerId?) {
        w.writeBoolean(pid != null)
        if (pid != null) w.writeString(pid.value)
    }

    private fun readNullablePlayer(r: GameBinaryReader): PlayerId? =
        if (r.readBoolean()) PlayerId(r.readString()) else null

    private fun writeNullableString(w: GameBinaryWriter, value: String?) {
        w.writeBoolean(value != null)
        if (value != null) w.writeString(value)
    }

    private fun readNullableString(r: GameBinaryReader): String? =
        if (r.readBoolean()) r.readString() else null
}

object SpyDealerSecretBundleCodec {
    private const val BUNDLE_VERSION: Int = 1

    fun encode(bundle: SpyDealerSecretBundle): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(BUNDLE_VERSION)
        w.writeBytes(SpyRevealPayloadCodec.encode(bundle.revealPayload))
        w.writeBytes(bundle.salt)
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): SpyDealerSecretBundle {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != BUNDLE_VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported SpyDealerSecretBundle version: $version")
        }
        val revealBytes = r.readBytes()
        val salt = r.readBytes()
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in SpyDealerSecretBundle")
        }
        return SpyDealerSecretBundle(
            revealPayload = SpyRevealPayloadCodec.decode(revealBytes),
            salt = salt
        )
    }
}

/**
 * کدگذار باینری Big-Endian برای فرمان‌های «جاسوس» با جادوی یکتای `JBSP` (`0x4A425350`، نسخه ۲ با سازگاری عقب‌رو با نسخه ۱).
 */
object SpyBinaryCodec : GameCommandCodec<SpyCommand> {
    const val MAGIC: Int = 0x4A425350 // "JBSP"
    private const val MIN_SUPPORTED_VERSION: Int = 1
    override val gameId: String = SpyConstants.GAME_ID
    override val schemaVersion: Int = 2

    private const val OP_COMMIT_SEALED_DEAL: Byte = 1
    private const val OP_ACK_ROLE_SEEN: Byte = 2
    private const val OP_EXPIRE_ROLE_GRACE: Byte = 3
    private const val OP_START_ACCUSATION: Byte = 4
    private const val OP_CAST_VOTE: Byte = 5
    private const val OP_EXPIRE_VOTE: Byte = 6
    private const val OP_EXPIRE_DISCUSSION: Byte = 7
    private const val OP_OPEN_SPY_GUESS: Byte = 8
    private const val OP_SUBMIT_SPY_GUESS: Byte = 9
    private const val OP_EXPIRE_SPY_GUESS: Byte = 10
    private const val OP_COMMIT_REVEAL: Byte = 11
    private const val OP_ADVANCE_AFTER_REVEAL: Byte = 12
    private const val OP_CANCEL_DEALER_UNAVAILABLE: Byte = 13
    private const val OP_SHERIFF_SHOOT: Byte = 14
    private const val OP_RESOLVE_SHERIFF_ELIMINATION: Byte = 15
    private const val OP_OPEN_MR_WHITE_GUESS: Byte = 16
    private const val OP_SUBMIT_MR_WHITE_GUESS: Byte = 17
    private const val OP_RESOLVE_MULTI_ELIMINATION: Byte = 18

    override fun encodePayload(command: SpyCommand): ByteArray =
        encodePayloadWithVersion(command, schemaVersion)

    internal fun encodePayloadWithVersion(command: SpyCommand, version: Int): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(version)
        when (command) {
            is SpyCommand.CommitSealedRoundDeal -> {
                w.writeByte(OP_COMMIT_SEALED_DEAL)
                w.writeInt(command.roundIndex)
                w.writeString(command.dealerPlayerId.value)
                w.writeString(command.startingAskerPlayerId.value)
                val sorted = command.sealedRoleCardsByPlayer.entries.sortedBy { it.key.value }
                w.writeInt(sorted.size)
                for ((pid, ct) in sorted) {
                    w.writeString(pid.value)
                    w.writeBytes(ct)
                }
                w.writeBytes(command.dealerSealedRevealEnvelope)
                w.writeBytes(command.revealCommitmentHash)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.AcknowledgeRoleSeen -> {
                w.writeByte(OP_ACK_ROLE_SEEN)
                w.writeString(command.playerId.value)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.ExpireRoleRevealGrace -> {
                w.writeByte(OP_EXPIRE_ROLE_GRACE)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.StartAccusationVote -> {
                w.writeByte(OP_START_ACCUSATION)
                w.writeString(command.accuserPlayerId.value)
                w.writeString(command.accusedPlayerId.value)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.CastVote -> {
                w.writeByte(OP_CAST_VOTE)
                w.writeString(command.voterPlayerId.value)
                w.writeInt(command.roundIndex)
                w.writeInt(command.voteSeq)
                w.writeBoolean(command.suspectPlayerId != null)
                if (command.suspectPlayerId != null) {
                    w.writeString(command.suspectPlayerId.value)
                }
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.ExpireVoteTimer -> {
                w.writeByte(OP_EXPIRE_VOTE)
                w.writeInt(command.roundIndex)
                w.writeInt(command.voteSeq)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.ExpireDiscussionTimer -> {
                w.writeByte(OP_EXPIRE_DISCUSSION)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.OpenSpyLastChanceGuess -> {
                w.writeByte(OP_OPEN_SPY_GUESS)
                w.writeInt(command.roundIndex)
                w.writeString(command.caughtSpyPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.SubmitSpyLocationGuess -> {
                w.writeByte(OP_SUBMIT_SPY_GUESS)
                w.writeString(command.playerId.value)
                w.writeInt(command.roundIndex)
                w.writeString(command.guessedLocationId)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.ExpireSpyGuessTimer -> {
                w.writeByte(OP_EXPIRE_SPY_GUESS)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.CommitRoundReveal -> {
                w.writeByte(OP_COMMIT_REVEAL)
                w.writeInt(command.roundIndex)
                w.writeBytes(SpyRevealPayloadCodec.encode(command.revealPayload))
                w.writeBytes(command.salt)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.AdvanceAfterRoundReveal -> {
                w.writeByte(OP_ADVANCE_AFTER_REVEAL)
                w.writeString(command.actorPlayerId.value)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.CancelRoundDealerUnavailable -> {
                w.writeByte(OP_CANCEL_DEALER_UNAVAILABLE)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.SheriffShoot -> {
                require(version >= 2) { "SheriffShoot requires JBSP v2+" }
                w.writeByte(OP_SHERIFF_SHOOT)
                w.writeString(command.shooterPlayerId.value)
                w.writeString(command.targetPlayerId.value)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.ResolveSheriffShotElimination -> {
                require(version >= 2) { "ResolveSheriffShotElimination requires JBSP v2+" }
                w.writeByte(OP_RESOLVE_SHERIFF_ELIMINATION)
                w.writeInt(command.roundIndex)
                w.writeString(command.shooterPlayerId.value)
                w.writeString(command.eliminatedSpyPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.OpenMrWhiteGuess -> {
                require(version >= 2) { "OpenMrWhiteGuess requires JBSP v2+" }
                w.writeByte(OP_OPEN_MR_WHITE_GUESS)
                w.writeInt(command.roundIndex)
                w.writeString(command.mrWhitePlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.SubmitMrWhiteWordGuess -> {
                require(version >= 2) { "SubmitMrWhiteWordGuess requires JBSP v2+" }
                w.writeByte(OP_SUBMIT_MR_WHITE_GUESS)
                w.writeString(command.playerId.value)
                w.writeInt(command.roundIndex)
                w.writeString(command.guessedWordFa)
                w.writeLong(command.nowLogicalMs)
            }
            is SpyCommand.ResolveMultiEliminationStep -> {
                require(version >= 2) { "ResolveMultiEliminationStep requires JBSP v2+" }
                w.writeByte(OP_RESOLVE_MULTI_ELIMINATION)
                w.writeInt(command.roundIndex)
                w.writeString(command.eliminatedPlayerId.value)
                w.writeString(command.eliminatedRole.wireCode)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): SpyCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBSP payload (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBSP magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version !in MIN_SUPPORTED_VERSION..schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBSP schema version: $version")
        }
        val op = r.readByte()
        if (op >= OP_SHERIFF_SHOOT && version < 2) {
            throw PayloadEnvelopeCodecException("JBSP v2 opcode $op received with schemaVersion=$version")
        }
        val cmd: SpyCommand = when (op) {
            OP_COMMIT_SEALED_DEAL -> {
                val roundIndex = r.readInt()
                val dealer = PlayerId(r.readString())
                val asker = PlayerId(r.readString())
                val count = r.readInt()
                if (count !in SpyConstants.MIN_PLAYERS..SpyConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBSP sealed cards count: $count")
                }
                val sealedMap = LinkedHashMap<PlayerId, ByteArray>(count)
                repeat(count) {
                    val pid = PlayerId(r.readString())
                    val ct = r.readBytes()
                    if (ct.isEmpty()) {
                        throw PayloadEnvelopeCodecException("Empty HPKE ciphertext in JBSP for ${pid.value}")
                    }
                    sealedMap[pid] = ct
                }
                val dealerSealed = r.readBytes()
                val commitHash = r.readBytes()
                if (commitHash.size != HiddenStateCommitment.HASH_SIZE_BYTES) {
                    throw PayloadEnvelopeCodecException("Invalid JBSP revealCommitmentHash size: ${commitHash.size}")
                }
                val nowMs = r.readLong()
                SpyCommand.CommitSealedRoundDeal(
                    roundIndex = roundIndex,
                    dealerPlayerId = dealer,
                    startingAskerPlayerId = asker,
                    sealedRoleCardsByPlayer = sealedMap,
                    dealerSealedRevealEnvelope = dealerSealed,
                    revealCommitmentHash = commitHash,
                    nowLogicalMs = nowMs
                )
            }
            OP_ACK_ROLE_SEEN -> SpyCommand.AcknowledgeRoleSeen(
                playerId = PlayerId(r.readString()),
                roundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_EXPIRE_ROLE_GRACE -> SpyCommand.ExpireRoleRevealGrace(
                roundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_START_ACCUSATION -> SpyCommand.StartAccusationVote(
                accuserPlayerId = PlayerId(r.readString()),
                accusedPlayerId = PlayerId(r.readString()),
                roundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_CAST_VOTE -> {
                val voter = PlayerId(r.readString())
                val roundIndex = r.readInt()
                val voteSeq = r.readInt()
                val hasSuspect = r.readBoolean()
                val suspect = if (hasSuspect) PlayerId(r.readString()) else null
                val nowMs = r.readLong()
                SpyCommand.CastVote(voter, roundIndex, voteSeq, suspect, nowMs)
            }
            OP_EXPIRE_VOTE -> SpyCommand.ExpireVoteTimer(
                roundIndex = r.readInt(),
                voteSeq = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_EXPIRE_DISCUSSION -> SpyCommand.ExpireDiscussionTimer(
                roundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_OPEN_SPY_GUESS -> SpyCommand.OpenSpyLastChanceGuess(
                roundIndex = r.readInt(),
                caughtSpyPlayerId = PlayerId(r.readString()),
                nowLogicalMs = r.readLong()
            )
            OP_SUBMIT_SPY_GUESS -> SpyCommand.SubmitSpyLocationGuess(
                playerId = PlayerId(r.readString()),
                roundIndex = r.readInt(),
                guessedLocationId = r.readString(),
                nowLogicalMs = r.readLong()
            )
            OP_EXPIRE_SPY_GUESS -> SpyCommand.ExpireSpyGuessTimer(
                roundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_COMMIT_REVEAL -> {
                val roundIndex = r.readInt()
                val revealBytes = r.readBytes()
                val salt = r.readBytes()
                val nowMs = r.readLong()
                SpyCommand.CommitRoundReveal(
                    roundIndex = roundIndex,
                    revealPayload = SpyRevealPayloadCodec.decode(revealBytes),
                    salt = salt,
                    nowLogicalMs = nowMs
                )
            }
            OP_ADVANCE_AFTER_REVEAL -> SpyCommand.AdvanceAfterRoundReveal(
                actorPlayerId = PlayerId(r.readString()),
                roundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_CANCEL_DEALER_UNAVAILABLE -> SpyCommand.CancelRoundDealerUnavailable(
                roundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_SHERIFF_SHOOT -> SpyCommand.SheriffShoot(
                shooterPlayerId = PlayerId(r.readString()),
                targetPlayerId = PlayerId(r.readString()),
                roundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_RESOLVE_SHERIFF_ELIMINATION -> SpyCommand.ResolveSheriffShotElimination(
                roundIndex = r.readInt(),
                shooterPlayerId = PlayerId(r.readString()),
                eliminatedSpyPlayerId = PlayerId(r.readString()),
                nowLogicalMs = r.readLong()
            )
            OP_OPEN_MR_WHITE_GUESS -> SpyCommand.OpenMrWhiteGuess(
                roundIndex = r.readInt(),
                mrWhitePlayerId = PlayerId(r.readString()),
                nowLogicalMs = r.readLong()
            )
            OP_SUBMIT_MR_WHITE_GUESS -> SpyCommand.SubmitMrWhiteWordGuess(
                playerId = PlayerId(r.readString()),
                roundIndex = r.readInt(),
                guessedWordFa = r.readString(),
                nowLogicalMs = r.readLong()
            )
            OP_RESOLVE_MULTI_ELIMINATION -> {
                val roundIndex = r.readInt()
                val eliminatedPlayerId = PlayerId(r.readString())
                val roleCode = r.readString()
                val role = SpySecretRole.entries.firstOrNull { it.wireCode == roleCode }
                    ?: throw PayloadEnvelopeCodecException("Unknown SpySecretRole wireCode: $roleCode")
                val nowMs = r.readLong()
                SpyCommand.ResolveMultiEliminationStep(
                    roundIndex = roundIndex,
                    eliminatedPlayerId = eliminatedPlayerId,
                    eliminatedRole = role,
                    nowLogicalMs = nowMs
                )
            }
            else -> throw PayloadEnvelopeCodecException("Unknown JBSP opCode: $op")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBSP payload (${r.remaining()})")
        }
        return cmd
    }
}
