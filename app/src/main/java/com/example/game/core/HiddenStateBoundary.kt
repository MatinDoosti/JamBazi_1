package com.example.game.core

import com.example.governance.RoomId
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer

/**
 * محموله خصوصی مهروموم‌شده یک بازی برای یک بازیکن مشخص.
 * این ساختار مرز رسمی اتصال پلاگین‌های دارای وضعیت مخفی آینده (جاسوس، اونو، اسم رمز، ۱۱ برگ)
 * به [PrivatePayloadSealer] مبتنی بر HPKE (فاز ۵) است.
 */
data class SealedPrivateGamePayload(
    val gameId: String,
    val recipientPeerId: PeerId,
    val purpose: String,
    val ciphertext: ByteArray
) {
    init {
        require(gameId.isNotBlank()) { "gameId must not be blank" }
        require(purpose.isNotBlank()) { "purpose must not be blank" }
        require(ciphertext.isNotEmpty()) { "ciphertext must not be empty" }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SealedPrivateGamePayload) return false
        return gameId == other.gameId &&
            recipientPeerId == other.recipientPeerId &&
            purpose == other.purpose &&
            ciphertext.contentEquals(other.ciphertext)
    }

    override fun hashCode(): Int {
        var result = gameId.hashCode()
        result = 31 * result + recipientPeerId.hashCode()
        result = 31 * result + purpose.hashCode()
        result = 31 * result + ciphertext.contentHashCode()
        return result
    }
}

/**
 * قلاب مینیمال و صریح برای مهروموم‌کردن و گشودن وضعیت مخفی بازیکن (مانند نقش مخفی، کارت دست یا کلمه رمز).
 *
 * پلاگین‌های اطلاعات باز (مانند «اسم فامیل») از [OpenInformationNoOpSealerHook] استفاده می‌کنند
 * و پلاگین‌های آینده دارای وضعیت مخفی از [HpkeHiddenStateSealerHook] متصل به Tink HPKE (فاز ۵)
 * بهره خواهند برد؛ بدون نیاز به تغییر هسته Raft یا حاکمیت اتاق.
 */
interface HiddenStateSealerHook {
    val isSealingEnabled: Boolean

    fun sealForPlayer(
        roomId: RoomId,
        gameId: String,
        purpose: String,
        recipientPeerId: PeerId,
        recipientPublicKeysetBytes: ByteArray,
        plaintext: ByteArray
    ): Result<SealedPrivateGamePayload>

    fun openForPlayer(
        roomId: RoomId,
        sealedPayload: SealedPrivateGamePayload,
        recipientKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair
    ): Result<ByteArray>
}

/**
 * پیاده‌سازی واقعی مرز وضعیت مخفی بر پایه [PrivatePayloadSealer] (HPKE RFC 9180 / Tink 1.16.0).
 * هر محموله خصوصی به `(roomId, "game:$gameId:$purpose", recipientPeerId)` مقید می‌شود.
 */
class HpkeHiddenStateSealerHook : HiddenStateSealerHook {
    override val isSealingEnabled: Boolean = true

    override fun sealForPlayer(
        roomId: RoomId,
        gameId: String,
        purpose: String,
        recipientPeerId: PeerId,
        recipientPublicKeysetBytes: ByteArray,
        plaintext: ByteArray
    ): Result<SealedPrivateGamePayload> {
        if (gameId.isBlank() || purpose.isBlank()) {
            return Result.failure(IllegalArgumentException("gameId and purpose must not be blank"))
        }
        val scopedPurpose = buildScopedPurpose(gameId, purpose)
        return PrivatePayloadSealer.sealForRecipient(
            recipientPublicKeysetBytes = recipientPublicKeysetBytes,
            plaintext = plaintext,
            roomId = roomId,
            purpose = scopedPurpose,
            recipientPeerId = recipientPeerId
        ).map { ciphertext ->
            SealedPrivateGamePayload(
                gameId = gameId,
                recipientPeerId = recipientPeerId,
                purpose = purpose,
                ciphertext = ciphertext
            )
        }
    }

    override fun openForPlayer(
        roomId: RoomId,
        sealedPayload: SealedPrivateGamePayload,
        recipientKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair
    ): Result<ByteArray> {
        val scopedPurpose = buildScopedPurpose(sealedPayload.gameId, sealedPayload.purpose)
        return recipientKeyPair.open(
            ciphertext = sealedPayload.ciphertext,
            roomId = roomId,
            purpose = scopedPurpose,
            recipientPeerId = sealedPayload.recipientPeerId
        )
    }

    companion object {
        fun buildScopedPurpose(gameId: String, purpose: String): String = "game:$gameId:$purpose"
    }
}

/**
 * قلاب fail-closed برای بازی‌های اطلاعات باز که به وضعیت مخفی HPKE نیاز ندارند.
 * هرگونه تلاش اشتباه برای مهروموم‌کردن محموله مخفی در بازی اطلاعات باز را صریحاً رد می‌کند.
 */
object OpenInformationNoOpSealerHook : HiddenStateSealerHook {
    override val isSealingEnabled: Boolean = false

    override fun sealForPlayer(
        roomId: RoomId,
        gameId: String,
        purpose: String,
        recipientPeerId: PeerId,
        recipientPublicKeysetBytes: ByteArray,
        plaintext: ByteArray
    ): Result<SealedPrivateGamePayload> = Result.failure(
        UnsupportedOperationException("Game '$gameId' does not support HPKE hidden-state sealing")
    )

    override fun openForPlayer(
        roomId: RoomId,
        sealedPayload: SealedPrivateGamePayload,
        recipientKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair
    ): Result<ByteArray> = Result.failure(
        UnsupportedOperationException("Game '${sealedPayload.gameId}' does not support HPKE hidden-state sealing")
    )
}
