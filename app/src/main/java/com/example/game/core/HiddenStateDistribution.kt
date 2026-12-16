package com.example.game.core

import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.security.ConstantTime
import com.example.security.HpkePublicKey
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import java.security.MessageDigest

/**
 * کانتکست کانونیکال یک توزیع وضعیت مخفی (برای جاسوس، اسم رمز، اونو، ۱۱ برگ، خفاشی).
 * هر محموله HPKE به ترکیب دقیق `(roomId, gameId, matchId, roundIndex, recipientPlayerId)` مقید می‌شود.
 */
data class HiddenDealContext(
    val roomId: RoomId,
    val matchId: String,
    val roundIndex: Int,
    val gameId: String
) {
    init {
        require(matchId.isNotBlank()) { "matchId must not be blank" }
        require(roundIndex >= 1) { "roundIndex must be >= 1" }
        require(gameId.isNotBlank()) { "gameId must not be blank" }
    }

    fun playerDealPurpose(): String = "deal:$matchId:r$roundIndex"

    fun dealerRevealPurpose(): String = "dealer-reveal:$matchId:r$roundIndex"
}

/**
 * بسته مهروموم‌شده وضعیت مخفی یک دور برای ثبت در لاگ Raft (صفر بایت متن ساده).
 */
data class SealedHiddenDealEnvelope(
    val context: HiddenDealContext,
    val sealedPayloadsByPlayer: Map<PlayerId, ByteArray>,
    val dealerSealedRevealEnvelope: ByteArray,
    val revealCommitmentHash: ByteArray
) {
    init {
        require(sealedPayloadsByPlayer.isNotEmpty()) { "sealedPayloadsByPlayer must not be empty" }
        require(revealCommitmentHash.size == HiddenStateCommitment.HASH_SIZE_BYTES) {
            "revealCommitmentHash must be ${HiddenStateCommitment.HASH_SIZE_BYTES} bytes"
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SealedHiddenDealEnvelope) return false
        if (context != other.context) return false
        if (!dealerSealedRevealEnvelope.contentEquals(other.dealerSealedRevealEnvelope)) return false
        if (!revealCommitmentHash.contentEquals(other.revealCommitmentHash)) return false
        if (sealedPayloadsByPlayer.size != other.sealedPayloadsByPlayer.size) return false
        for ((pid, bytes) in sealedPayloadsByPlayer) {
            val otherBytes = other.sealedPayloadsByPlayer[pid] ?: return false
            if (!bytes.contentEquals(otherBytes)) return false
        }
        return true
    }

    override fun hashCode(): Int {
        var result = context.hashCode()
        result = 31 * result + dealerSealedRevealEnvelope.contentHashCode()
        result = 31 * result + revealCommitmentHash.contentHashCode()
        for ((pid, bytes) in sealedPayloadsByPlayer.entries.sortedBy { it.key.value }) {
            result = 31 * result + pid.hashCode()
            result = 31 * result + bytes.contentHashCode()
        }
        return result
    }
}

/**
 * تعهد رمزنگاری SHA-256 برای راستی‌آزمایی قطعی افشای پایان دور (`ROUND_REVEAL`):
 * `SHA-256("JAMBAZI-HIDDEN-COMMIT-V1" || roomId || gameId || matchId || roundIndex || revealPayload || salt)`
 */
object HiddenStateCommitment {
    const val HASH_SIZE_BYTES: Int = 32
    const val MIN_SALT_BYTES: Int = 16
    const val MAX_SALT_BYTES: Int = 64
    private val COMMIT_DOMAIN = "JAMBAZI-HIDDEN-COMMIT-V1".toByteArray(Charsets.UTF_8)

    fun computeCommitmentHash(
        context: HiddenDealContext,
        revealPayload: ByteArray,
        salt: ByteArray
    ): ByteArray {
        require(revealPayload.isNotEmpty()) { "revealPayload must not be empty" }
        require(salt.size in MIN_SALT_BYTES..MAX_SALT_BYTES) {
            "salt must be in $MIN_SALT_BYTES..$MAX_SALT_BYTES bytes, got ${salt.size}"
        }
        val writer = GameBinaryWriter()
        writer.writeBytes(COMMIT_DOMAIN)
        writer.writeString(context.roomId.value)
        writer.writeString(context.gameId)
        writer.writeString(context.matchId)
        writer.writeInt(context.roundIndex)
        writer.writeBytes(revealPayload)
        writer.writeBytes(salt)
        return MessageDigest.getInstance("SHA-256").digest(writer.toByteArray())
    }

    fun verifyCommitment(
        expectedHash: ByteArray,
        context: HiddenDealContext,
        revealPayload: ByteArray,
        salt: ByteArray
    ): Boolean {
        if (expectedHash.size != HASH_SIZE_BYTES) return false
        if (revealPayload.isEmpty() || salt.size !in MIN_SALT_BYTES..MAX_SALT_BYTES) return false
        val computed = computeCommitmentHash(context, revealPayload, salt)
        return ConstantTime.equals(expectedHash, computed)
    }
}

/**
 * کدگذار/رمزگشای باینری قطعی (Big-Endian) برای [SealedHiddenDealEnvelope] با جادوی یکتای `JBH1`.
 */
object SealedHiddenDealEnvelopeCodec {
    const val MAGIC: Int = 0x4A424831 // "JBH1"
    const val VERSION: Int = 1
    private const val MAX_PLAYERS: Int = 16

    fun encode(envelope: SealedHiddenDealEnvelope): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(VERSION)
        w.writeString(envelope.context.roomId.value)
        w.writeString(envelope.context.matchId)
        w.writeInt(envelope.context.roundIndex)
        w.writeString(envelope.context.gameId)
        val sorted = envelope.sealedPayloadsByPlayer.entries.sortedBy { it.key.value }
        w.writeInt(sorted.size)
        for ((pid, ct) in sorted) {
            w.writeString(pid.value)
            w.writeBytes(ct)
        }
        w.writeBytes(envelope.dealerSealedRevealEnvelope)
        w.writeBytes(envelope.revealCommitmentHash)
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): SealedHiddenDealEnvelope {
        if (bytes.size < 20) {
            throw PayloadEnvelopeCodecException("Truncated JBH1 hidden-deal envelope (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBH1 magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported JBH1 version: $version")
        }
        val context = HiddenDealContext(
            roomId = RoomId(r.readString()),
            matchId = r.readString(),
            roundIndex = r.readInt(),
            gameId = r.readString()
        )
        val count = r.readInt()
        if (count !in 1..MAX_PLAYERS) {
            throw PayloadEnvelopeCodecException("Invalid JBH1 player payload count: $count")
        }
        val map = LinkedHashMap<PlayerId, ByteArray>(count)
        repeat(count) {
            val pid = PlayerId(r.readString())
            val ct = r.readBytes()
            if (ct.isEmpty()) {
                throw PayloadEnvelopeCodecException("Empty HPKE ciphertext in JBH1 for ${pid.value}")
            }
            map[pid] = ct
        }
        val dealerSealed = r.readBytes()
        val commitHash = r.readBytes()
        if (commitHash.size != HiddenStateCommitment.HASH_SIZE_BYTES) {
            throw PayloadEnvelopeCodecException("Invalid JBH1 commitment hash size: ${commitHash.size}")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBH1 (${r.remaining()})")
        }
        return SealedHiddenDealEnvelope(
            context = context,
            sealedPayloadsByPlayer = map,
            dealerSealedRevealEnvelope = dealerSealed,
            revealCommitmentHash = commitHash
        )
    }
}

/**
 * لایه مستقل از بازی برای مهروموم‌کردن و گشودن وضعیت مخفی هر بازیکن با HPKE (RFC 9180).
 *
 * قرارداد Zero-Plaintext-In-Log:
 * - تنها هماهنگ‌کننده/پخش‌کننده در حافظه رم محموله هر بازیکن را می‌سازد و بلافاصله برای کلید عمومی HPKE
 *   تأییدشده همان بازیکن مهروموم می‌کند.
 * - تنها `Map<PlayerId, ByteArray>` رمزنگاری‌شده و `revealCommitmentHash` در لاگ Raft و SQLite ثبت می‌شود.
 * - هر بازیکن صرفاً قادر به گشودن بسته اختصاصی خود با کلید خصوصی HPKE محلی است.
 */
object HiddenStateDealer {

    fun sealDealForPlayers(
        sealerHook: HiddenStateSealerHook,
        context: HiddenDealContext,
        plaintextByPlayer: Map<PlayerId, ByteArray>,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        revealPayload: ByteArray,
        salt: ByteArray,
        dealerPlayerId: PlayerId? = null,
        dealerRevealPlaintext: ByteArray? = null
    ): Result<SealedHiddenDealEnvelope> {
        if (!sealerHook.isSealingEnabled) {
            return Result.failure(IllegalStateException("HiddenStateSealerHook is disabled for ${context.gameId}"))
        }
        if (plaintextByPlayer.isEmpty()) {
            return Result.failure(IllegalArgumentException("plaintextByPlayer must not be empty"))
        }
        val sealedByPlayer = LinkedHashMap<PlayerId, ByteArray>(plaintextByPlayer.size)
        val purpose = context.playerDealPurpose()
        for ((playerId, plaintext) in plaintextByPlayer.entries.sortedBy { it.key.value }) {
            val hpkeKey = verifiedHpkeKeys[playerId]
                ?: return Result.failure(
                    IllegalStateException("Missing verified HPKE public key for player ${playerId.value}")
                )
            val sealed = sealerHook.sealForPlayer(
                roomId = context.roomId,
                gameId = context.gameId,
                purpose = purpose,
                recipientPeerId = PeerId(playerId.value),
                recipientPublicKeysetBytes = hpkeKey.keysetBytes,
                plaintext = plaintext
            ).getOrElse { return Result.failure(it) }
            sealedByPlayer[playerId] = sealed.ciphertext
        }

        val dealerEnvelopeBytes = if (dealerPlayerId != null && dealerRevealPlaintext != null && dealerRevealPlaintext.isNotEmpty()) {
            val dealerKey = verifiedHpkeKeys[dealerPlayerId]
                ?: return Result.failure(
                    IllegalStateException("Missing verified HPKE public key for dealer ${dealerPlayerId.value}")
                )
            sealerHook.sealForPlayer(
                roomId = context.roomId,
                gameId = context.gameId,
                purpose = context.dealerRevealPurpose(),
                recipientPeerId = PeerId(dealerPlayerId.value),
                recipientPublicKeysetBytes = dealerKey.keysetBytes,
                plaintext = dealerRevealPlaintext
            ).getOrElse { return Result.failure(it) }.ciphertext
        } else {
            ByteArray(0)
        }

        val commitHash = HiddenStateCommitment.computeCommitmentHash(
            context = context,
            revealPayload = revealPayload,
            salt = salt
        )
        return Result.success(
            SealedHiddenDealEnvelope(
                context = context,
                sealedPayloadsByPlayer = sealedByPlayer,
                dealerSealedRevealEnvelope = dealerEnvelopeBytes,
                revealCommitmentHash = commitHash
            )
        )
    }

    fun openLocalPlayerPayload(
        sealerHook: HiddenStateSealerHook,
        context: HiddenDealContext,
        localPlayerId: PlayerId,
        sealedPayloadsByPlayer: Map<PlayerId, ByteArray>,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair
    ): Result<ByteArray> {
        val ciphertext = sealedPayloadsByPlayer[localPlayerId]
            ?: return Result.failure(NoSuchElementException("No sealed payload for player ${localPlayerId.value}"))
        return sealerHook.openForPlayer(
            roomId = context.roomId,
            sealedPayload = SealedPrivateGamePayload(
                gameId = context.gameId,
                recipientPeerId = PeerId(localPlayerId.value),
                purpose = context.playerDealPurpose(),
                ciphertext = ciphertext
            ),
            recipientKeyPair = localHpkeKeyPair
        )
    }

    fun openDealerRevealEnvelope(
        sealerHook: HiddenStateSealerHook,
        context: HiddenDealContext,
        dealerPlayerId: PlayerId,
        dealerSealedRevealEnvelope: ByteArray,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair
    ): Result<ByteArray> {
        if (dealerSealedRevealEnvelope.isEmpty()) {
            return Result.failure(IllegalArgumentException("Empty dealer sealed reveal envelope"))
        }
        return sealerHook.openForPlayer(
            roomId = context.roomId,
            sealedPayload = SealedPrivateGamePayload(
                gameId = context.gameId,
                recipientPeerId = PeerId(dealerPlayerId.value),
                purpose = context.dealerRevealPurpose(),
                ciphertext = dealerSealedRevealEnvelope
            ),
            recipientKeyPair = dealerHpkeKeyPair
        )
    }
}
