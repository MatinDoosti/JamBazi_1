package com.example.game.carddeck

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.governance.RoomId
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.security.ConstantTime
import com.example.security.SecurityRandom
import java.security.MessageDigest

/**
 * ارجاع عمومی (بدون افشای هویت کارت) به یک اسلات کارت در یک دور از دسته‌کارت رمزنگاری‌شده.
 */
data class DeckSlotRef(
    val deckEpoch: Int,
    val slotIndex: Int
) : Comparable<DeckSlotRef> {
    init {
        require(deckEpoch >= 1) { "deckEpoch must be >= 1" }
        require(slotIndex >= 0) { "slotIndex must be >= 0" }
    }

    override fun compareTo(other: DeckSlotRef): Int {
        val epochCmp = deckEpoch.compareTo(other.deckEpoch)
        return if (epochCmp != 0) epochCmp else slotIndex.compareTo(other.slotIndex)
    }
}

/**
 * اطلاعات کامل و خصوصی یک کارت شامل نمک تصادفی مستقل ۱۶ بایتی جهت تعهد SHA-256.
 * این ساختار صرفاً در بسته HPKE دارنده قانونی یا بسته محرمانه پخش‌کننده وجود دارد و هرگز در متن‌ساده لاگ Raft ثبت نمی‌شود.
 */
data class SecretCardSlotEntry(
    val deckEpoch: Int,
    val slotIndex: Int,
    val cardCode: String,
    val salt: ByteArray
) {
    init {
        require(deckEpoch >= 1) { "deckEpoch must be >= 1" }
        require(slotIndex >= 0) { "slotIndex must be >= 0" }
        require(cardCode.isNotBlank()) { "cardCode must not be blank" }
        require(salt.size in CardDeckCommitment.MIN_SALT_BYTES..CardDeckCommitment.MAX_SALT_BYTES) {
            "salt must be in ${CardDeckCommitment.MIN_SALT_BYTES}..${CardDeckCommitment.MAX_SALT_BYTES} bytes"
        }
    }

    val slotRef: DeckSlotRef
        get() = DeckSlotRef(deckEpoch = deckEpoch, slotIndex = slotIndex)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SecretCardSlotEntry) return false
        return deckEpoch == other.deckEpoch &&
            slotIndex == other.slotIndex &&
            cardCode == other.cardCode &&
            ConstantTime.equals(salt, other.salt)
    }

    override fun hashCode(): Int {
        var r = deckEpoch
        r = 31 * r + slotIndex
        r = 31 * r + cardCode.hashCode()
        r = 31 * r + salt.contentHashCode()
        return r
    }
}

/**
 * بستر کانونیکال و غیرقابل بازپخش یک دور از دسته‌کارت مخفی (برای اونو، هفت خبیث و چهاربرگ).
 */
data class CardDeckContext(
    val roomId: RoomId,
    val gameId: String,
    val matchId: String,
    val roundIndex: Int
) {
    init {
        require(gameId.isNotBlank()) { "gameId must not be blank" }
        require(matchId.isNotBlank()) { "matchId must not be blank" }
        require(roundIndex >= 1) { "roundIndex must be >= 1" }
    }

    fun initialHandPurpose(deckEpoch: Int): String = "deck-hand:$matchId:r$roundIndex:e$deckEpoch"
    fun dealerBundlePurpose(deckEpoch: Int): String = "deck-dealer:$matchId:r$roundIndex:e$deckEpoch"
    fun drawPurpose(drawSeq: Int): String = "deck-draw:$matchId:r$roundIndex:seq$drawSeq"
    fun transferPurpose(transferSeq: Int): String = "deck-transfer:$matchId:r$roundIndex:seq$transferSeq"
}

/**
 * محموله دست یا کارت کشیده‌شده هر بازیکن پیش از مهروموم‌کردن با HPKE.
 */
data class SealedCardHandPayload(
    val entries: List<SecretCardSlotEntry>
)

/**
 * بسته محرمانه کل اسلات‌های یک Epoch از دسته‌کارت برای نگهداری رمزنگاری‌شده توسط پخش‌کننده.
 */
data class DealerSecretDeckBundle(
    val deckEpoch: Int,
    val entries: List<SecretCardSlotEntry>,
    val deckSalt: ByteArray
) {
    init {
        require(deckEpoch >= 1) { "deckEpoch must be >= 1" }
        require(entries.isNotEmpty()) { "entries must not be empty" }
        require(deckSalt.size in CardDeckCommitment.MIN_SALT_BYTES..CardDeckCommitment.MAX_SALT_BYTES) {
            "deckSalt must be in ${CardDeckCommitment.MIN_SALT_BYTES}..${CardDeckCommitment.MAX_SALT_BYTES} bytes"
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DealerSecretDeckBundle) return false
        return deckEpoch == other.deckEpoch &&
            entries == other.entries &&
            ConstantTime.equals(deckSalt, other.deckSalt)
    }

    override fun hashCode(): Int {
        var r = deckEpoch
        r = 31 * r + entries.hashCode()
        r = 31 * r + deckSalt.contentHashCode()
        return r
    }
}

/**
 * تعهد رمزنگاری SHA-256 اسلات‌به‌اسلات و کل دسته‌کارت:
 * - تک‌کارت: `SHA-256("JAMBAZI-DECK-SLOT-V1" || roomId || gameId || matchId || roundIndex || deckEpoch || slotIndex || cardCode || salt_i)`
 * - کل دسته‌کارت: `SHA-256("JAMBAZI-DECK-FULL-V1" || roomId || gameId || matchId || roundIndex || deckEpoch || count || slot_0..slot_n || deckSalt)`
 */
object CardDeckCommitment {
    const val HASH_SIZE_BYTES: Int = 32
    const val MIN_SALT_BYTES: Int = 16
    const val MAX_SALT_BYTES: Int = 64

    private val SLOT_DOMAIN = "JAMBAZI-DECK-SLOT-V1".toByteArray(Charsets.UTF_8)
    private val FULL_DECK_DOMAIN = "JAMBAZI-DECK-FULL-V1".toByteArray(Charsets.UTF_8)

    fun computeSlotCommitment(
        context: CardDeckContext,
        deckEpoch: Int,
        slotIndex: Int,
        cardCode: String,
        salt: ByteArray
    ): ByteArray {
        require(deckEpoch >= 1) { "deckEpoch must be >= 1" }
        require(slotIndex >= 0) { "slotIndex must be >= 0" }
        require(cardCode.isNotBlank()) { "cardCode must not be blank" }
        require(salt.size in MIN_SALT_BYTES..MAX_SALT_BYTES) {
            "salt must be in $MIN_SALT_BYTES..$MAX_SALT_BYTES bytes"
        }
        val w = GameBinaryWriter()
        w.writeBytes(SLOT_DOMAIN)
        w.writeString(context.roomId.value)
        w.writeString(context.gameId)
        w.writeString(context.matchId)
        w.writeInt(context.roundIndex)
        w.writeInt(deckEpoch)
        w.writeInt(slotIndex)
        w.writeString(cardCode)
        w.writeBytes(salt)
        return MessageDigest.getInstance("SHA-256").digest(w.toByteArray())
    }

    fun computeSlotCommitment(
        context: CardDeckContext,
        entry: SecretCardSlotEntry
    ): ByteArray = computeSlotCommitment(
        context = context,
        deckEpoch = entry.deckEpoch,
        slotIndex = entry.slotIndex,
        cardCode = entry.cardCode,
        salt = entry.salt
    )

    fun verifySlotCommitment(
        expectedHash: ByteArray,
        context: CardDeckContext,
        deckEpoch: Int,
        slotIndex: Int,
        cardCode: String,
        salt: ByteArray
    ): Boolean {
        if (expectedHash.size != HASH_SIZE_BYTES) return false
        if (deckEpoch < 1 || slotIndex < 0 || cardCode.isBlank()) return false
        if (salt.size !in MIN_SALT_BYTES..MAX_SALT_BYTES) return false
        val actual = computeSlotCommitment(
            context = context,
            deckEpoch = deckEpoch,
            slotIndex = slotIndex,
            cardCode = cardCode,
            salt = salt
        )
        return ConstantTime.equals(expectedHash, actual)
    }

    fun computeFullDeckCommitment(
        context: CardDeckContext,
        deckEpoch: Int,
        slotCommitments: List<ByteArray>,
        deckSalt: ByteArray
    ): ByteArray {
        require(deckEpoch >= 1) { "deckEpoch must be >= 1" }
        require(slotCommitments.isNotEmpty()) { "slotCommitments must not be empty" }
        require(deckSalt.size in MIN_SALT_BYTES..MAX_SALT_BYTES) {
            "deckSalt must be in $MIN_SALT_BYTES..$MAX_SALT_BYTES bytes"
        }
        val w = GameBinaryWriter()
        w.writeBytes(FULL_DECK_DOMAIN)
        w.writeString(context.roomId.value)
        w.writeString(context.gameId)
        w.writeString(context.matchId)
        w.writeInt(context.roundIndex)
        w.writeInt(deckEpoch)
        w.writeInt(slotCommitments.size)
        for (hash in slotCommitments) {
            require(hash.size == HASH_SIZE_BYTES) { "Invalid slot commitment length: ${hash.size}" }
            w.writeBytes(hash)
        }
        w.writeBytes(deckSalt)
        return MessageDigest.getInstance("SHA-256").digest(w.toByteArray())
    }

    fun verifyFullDeckCommitment(
        expectedFullHash: ByteArray,
        context: CardDeckContext,
        deckEpoch: Int,
        slotCommitments: List<ByteArray>,
        deckSalt: ByteArray
    ): Boolean {
        if (expectedFullHash.size != HASH_SIZE_BYTES) return false
        if (deckEpoch < 1 || slotCommitments.isEmpty()) return false
        if (deckSalt.size !in MIN_SALT_BYTES..MAX_SALT_BYTES) return false
        if (slotCommitments.any { it.size != HASH_SIZE_BYTES }) return false
        val actual = computeFullDeckCommitment(context, deckEpoch, slotCommitments, deckSalt)
        return ConstantTime.equals(expectedFullHash, actual)
    }
}

/**
 * کدگذار باینری قطعی (Big-Endian) برای محموله‌های دست و دسته‌کارت مخفی با جادوی یکتای `JBCD`.
 */
object CardDeckBinaryCodec {
    const val MAGIC: Int = 0x4A424344 // "JBCD"
    const val VERSION: Int = 1

    private const val TYPE_HAND_PAYLOAD: Byte = 1
    private const val TYPE_DEALER_DECK_BUNDLE: Byte = 2
    private const val MAX_ENTRIES: Int = 512

    fun encodeHandPayload(payload: SealedCardHandPayload): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(VERSION)
        w.writeByte(TYPE_HAND_PAYLOAD)
        writeEntryList(w, payload.entries)
        return w.toByteArray()
    }

    fun decodeHandPayload(bytes: ByteArray): SealedCardHandPayload {
        val r = openAndValidateHeader(bytes, expectedType = TYPE_HAND_PAYLOAD)
        val entries = readEntryList(r)
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBCD hand (${r.remaining()})")
        }
        return SealedCardHandPayload(entries = entries)
    }

    fun encodeDealerDeckBundle(bundle: DealerSecretDeckBundle): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(VERSION)
        w.writeByte(TYPE_DEALER_DECK_BUNDLE)
        w.writeInt(bundle.deckEpoch)
        writeEntryList(w, bundle.entries)
        w.writeBytes(bundle.deckSalt)
        return w.toByteArray()
    }

    fun decodeDealerDeckBundle(bytes: ByteArray): DealerSecretDeckBundle {
        val r = openAndValidateHeader(bytes, expectedType = TYPE_DEALER_DECK_BUNDLE)
        val epoch = r.readInt()
        val entries = readEntryList(r)
        val deckSalt = r.readBytes()
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBCD bundle (${r.remaining()})")
        }
        return DealerSecretDeckBundle(
            deckEpoch = epoch,
            entries = entries,
            deckSalt = deckSalt
        )
    }

    private fun openAndValidateHeader(bytes: ByteArray, expectedType: Byte): GameBinaryReader {
        if (bytes.size < 13) {
            throw PayloadEnvelopeCodecException("Truncated JBCD frame (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBCD magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported JBCD version: $version")
        }
        val type = r.readByte()
        if (type != expectedType) {
            throw PayloadEnvelopeCodecException("Unexpected JBCD payload type: $type (expected $expectedType)")
        }
        return r
    }

    private fun writeEntryList(w: GameBinaryWriter, entries: List<SecretCardSlotEntry>) {
        require(entries.size <= MAX_ENTRIES) { "Too many card entries: ${entries.size}" }
        w.writeInt(entries.size)
        for (entry in entries) {
            w.writeInt(entry.deckEpoch)
            w.writeInt(entry.slotIndex)
            w.writeString(entry.cardCode)
            w.writeBytes(entry.salt)
        }
    }

    private fun readEntryList(r: GameBinaryReader): List<SecretCardSlotEntry> {
        val count = r.readInt()
        if (count < 0 || count > MAX_ENTRIES) {
            throw PayloadEnvelopeCodecException("Invalid JBCD entry count: $count")
        }
        val list = ArrayList<SecretCardSlotEntry>(count)
        repeat(count) {
            val epoch = r.readInt()
            val slot = r.readInt()
            val code = r.readString()
            val salt = r.readBytes()
            list += SecretCardSlotEntry(
                deckEpoch = epoch,
                slotIndex = slot,
                cardCode = code,
                salt = salt
            )
        }
        return list
    }
}

/**
 * ابزار بُرخوردن قطعی و بدون سوگیری (Rejection Sampling) با [SecurityRandom].
 */
object DeckShuffleUtil {
    fun <T> shuffle(items: List<T>, random: SecurityRandom): List<T> {
        val mutable = items.toMutableList()
        for (i in mutable.lastIndex downTo 1) {
            val j = nextInt(random, i + 1)
            val tmp = mutable[i]
            mutable[i] = mutable[j]
            mutable[j] = tmp
        }
        return mutable
    }

    fun nextInt(random: SecurityRandom, bound: Int): Int {
        require(bound > 0) { "bound must be > 0" }
        if (bound == 1) return 0
        val limit = (0x7FFF_FFFF / bound) * bound
        while (true) {
            val b = random.nextBytes(4)
            val raw = ((b[0].toInt() and 0x7F) shl 24) or
                ((b[1].toInt() and 0xFF) shl 16) or
                ((b[2].toInt() and 0xFF) shl 8) or
                (b[3].toInt() and 0xFF)
            if (raw < limit) return raw % bound
        }
    }
}
