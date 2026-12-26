package com.example.game.kahroba

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی ماشین وضعیت و شبکه محلی بازی «کهربا» (Splendor).
 */
sealed interface KahrobaCommand {
    val nowLogicalMs: Long

    data class TakeDifferentGems(
        val gems: Set<KahrobaGem>,
        override val nowLogicalMs: Long = 0L
    ) : KahrobaCommand

    data class TakeTwoSameGem(
        val gem: KahrobaGem,
        override val nowLogicalMs: Long = 0L
    ) : KahrobaCommand

    data class ReserveBoardCard(
        val tier: Int,
        val slot: Int,
        override val nowLogicalMs: Long = 0L
    ) : KahrobaCommand

    data class ReserveDeckTop(
        val tier: Int,
        override val nowLogicalMs: Long = 0L
    ) : KahrobaCommand

    data class PurchaseBoardCard(
        val tier: Int,
        val slot: Int,
        override val nowLogicalMs: Long = 0L
    ) : KahrobaCommand

    data class PurchaseReservedCard(
        val cardId: Int,
        override val nowLogicalMs: Long = 0L
    ) : KahrobaCommand

    data class DiscardTokens(
        val tokens: Map<KahrobaGem, Int>,
        override val nowLogicalMs: Long = 0L
    ) : KahrobaCommand

    data class SelectNoble(
        val nobleId: Int,
        override val nowLogicalMs: Long = 0L
    ) : KahrobaCommand

    data class SelectVariant(
        val variant: KahrobaVariant,
        override val nowLogicalMs: Long = 0L
    ) : KahrobaCommand
}

/**
 * کدگذار باینری فشرده Big-Endian با هدر جادویی `JBKH` برای همگام‌سازی بازی «کهربا» روی LAN.
 *
 * قالب: `[4B MAGIC='JBKH'][4B schemaVersion=1][1B tag][payload...]`
 */
object KahrobaWireCodec : GameCommandCodec<KahrobaCommand> {

    override val gameId: String = KahrobaConstants.GAME_ID
    const val MAGIC: Int = 0x4A424B48 // "JBKH"
    override val schemaVersion: Int = 1

    const val MIN_PAYLOAD_BYTES: Int = 18
    const val MAX_PAYLOAD_BYTES: Int = 64

    private const val TAG_TAKE_DIFF_GEMS: Byte = 1
    private const val TAG_TAKE_TWO_SAME: Byte = 2
    private const val TAG_RESERVE_BOARD: Byte = 3
    private const val TAG_RESERVE_DECK: Byte = 4
    private const val TAG_PURCHASE_BOARD: Byte = 5
    private const val TAG_PURCHASE_RESERVED: Byte = 6
    private const val TAG_DISCARD_TOKENS: Byte = 7
    private const val TAG_SELECT_NOBLE: Byte = 8
    private const val TAG_SELECT_VARIANT: Byte = 9

    override fun encodePayload(command: KahrobaCommand): ByteArray {
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(schemaVersion)

        when (command) {
            is KahrobaCommand.TakeDifferentGems -> {
                if (command.gems.isEmpty() || command.gems.size > 3 || KahrobaGem.GOLD in command.gems) {
                    throw PayloadEnvelopeCodecException("Invalid TakeDifferentGems set: ${command.gems}")
                }
                writer.writeByte(TAG_TAKE_DIFF_GEMS)
                writer.writeByte(command.gems.size.toByte())
                command.gems.sortedBy { it.ordinal }.forEach { writer.writeByte(it.ordinal.toByte()) }
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is KahrobaCommand.TakeTwoSameGem -> {
                if (command.gem == KahrobaGem.GOLD) {
                    throw PayloadEnvelopeCodecException("Cannot take 2 GOLD tokens")
                }
                writer.writeByte(TAG_TAKE_TWO_SAME)
                writer.writeByte(command.gem.ordinal.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is KahrobaCommand.ReserveBoardCard -> {
                if (command.tier !in 1..3 || command.slot !in 0..3) {
                    throw PayloadEnvelopeCodecException("Invalid ReserveBoardCard coords: ${command.tier}/${command.slot}")
                }
                writer.writeByte(TAG_RESERVE_BOARD)
                writer.writeByte(command.tier.toByte())
                writer.writeByte(command.slot.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is KahrobaCommand.ReserveDeckTop -> {
                if (command.tier !in 1..3) {
                    throw PayloadEnvelopeCodecException("Invalid ReserveDeckTop tier: ${command.tier}")
                }
                writer.writeByte(TAG_RESERVE_DECK)
                writer.writeByte(command.tier.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is KahrobaCommand.PurchaseBoardCard -> {
                if (command.tier !in 1..3 || command.slot !in 0..3) {
                    throw PayloadEnvelopeCodecException("Invalid PurchaseBoardCard coords: ${command.tier}/${command.slot}")
                }
                writer.writeByte(TAG_PURCHASE_BOARD)
                writer.writeByte(command.tier.toByte())
                writer.writeByte(command.slot.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is KahrobaCommand.PurchaseReservedCard -> {
                if (command.cardId !in 1..90) {
                    throw PayloadEnvelopeCodecException("Invalid PurchaseReservedCard id: ${command.cardId}")
                }
                writer.writeByte(TAG_PURCHASE_RESERVED)
                writer.writeInt(command.cardId)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is KahrobaCommand.DiscardTokens -> {
                val positive = command.tokens.filterValues { it > 0 }
                if (command.tokens.values.any { it < 0 } || positive.isEmpty()) {
                    throw PayloadEnvelopeCodecException("Invalid DiscardTokens map: ${command.tokens}")
                }
                writer.writeByte(TAG_DISCARD_TOKENS)
                writer.writeByte(positive.size.toByte())
                positive.entries.sortedBy { it.key.ordinal }.forEach { (gem, count) ->
                    writer.writeByte(gem.ordinal.toByte())
                    writer.writeByte(count.coerceIn(1, 20).toByte())
                }
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is KahrobaCommand.SelectNoble -> {
                if (command.nobleId !in 1..10) {
                    throw PayloadEnvelopeCodecException("Invalid SelectNoble id: ${command.nobleId}")
                }
                writer.writeByte(TAG_SELECT_NOBLE)
                writer.writeByte(command.nobleId.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is KahrobaCommand.SelectVariant -> {
                writer.writeByte(TAG_SELECT_VARIANT)
                writer.writeByte(command.variant.ordinal.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
        }
        return writer.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): KahrobaCommand {
        if (bytes.size < MIN_PAYLOAD_BYTES || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException("Invalid Kahroba payload length: ${bytes.size}")
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid Kahroba magic header: 0x${magic.toString(16)}")
        }
        val ver = reader.readInt()
        if (ver != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported Kahroba wire schemaVersion: $ver")
        }
        val tag = reader.readByte()
        return when (tag) {
            TAG_TAKE_DIFF_GEMS -> {
                val count = reader.readByte().toInt() and 0xFF
                if (count !in 1..3) {
                    throw PayloadEnvelopeCodecException("Invalid TakeDifferentGems count: $count")
                }
                val gems = LinkedHashSet<KahrobaGem>(count)
                repeat(count) {
                    val ord = reader.readByte().toInt() and 0xFF
                    val gem = KahrobaGem.fromOrdinalSafe(ord)
                        ?: throw PayloadEnvelopeCodecException("Invalid Kahroba gem ordinal: $ord")
                    if (gem == KahrobaGem.GOLD) {
                        throw PayloadEnvelopeCodecException("GOLD is not valid in TakeDifferentGems")
                    }
                    gems += gem
                }
                KahrobaCommand.TakeDifferentGems(gems = gems, nowLogicalMs = reader.readLong())
            }
            TAG_TAKE_TWO_SAME -> {
                val ord = reader.readByte().toInt() and 0xFF
                val gem = KahrobaGem.fromOrdinalSafe(ord)
                    ?: throw PayloadEnvelopeCodecException("Invalid Kahroba gem ordinal: $ord")
                if (gem == KahrobaGem.GOLD) {
                    throw PayloadEnvelopeCodecException("GOLD is not valid in TakeTwoSameGem")
                }
                KahrobaCommand.TakeTwoSameGem(gem = gem, nowLogicalMs = reader.readLong())
            }
            TAG_RESERVE_BOARD -> {
                val tier = reader.readByte().toInt() and 0xFF
                val slot = reader.readByte().toInt() and 0xFF
                if (tier !in 1..3 || slot !in 0..3) {
                    throw PayloadEnvelopeCodecException("Invalid ReserveBoardCard coords: $tier/$slot")
                }
                KahrobaCommand.ReserveBoardCard(tier = tier, slot = slot, nowLogicalMs = reader.readLong())
            }
            TAG_RESERVE_DECK -> {
                val tier = reader.readByte().toInt() and 0xFF
                if (tier !in 1..3) {
                    throw PayloadEnvelopeCodecException("Invalid ReserveDeckTop tier: $tier")
                }
                KahrobaCommand.ReserveDeckTop(tier = tier, nowLogicalMs = reader.readLong())
            }
            TAG_PURCHASE_BOARD -> {
                val tier = reader.readByte().toInt() and 0xFF
                val slot = reader.readByte().toInt() and 0xFF
                if (tier !in 1..3 || slot !in 0..3) {
                    throw PayloadEnvelopeCodecException("Invalid PurchaseBoardCard coords: $tier/$slot")
                }
                KahrobaCommand.PurchaseBoardCard(tier = tier, slot = slot, nowLogicalMs = reader.readLong())
            }
            TAG_PURCHASE_RESERVED -> {
                val cardId = reader.readInt()
                if (cardId !in 1..90) {
                    throw PayloadEnvelopeCodecException("Invalid PurchaseReservedCard id: $cardId")
                }
                KahrobaCommand.PurchaseReservedCard(cardId = cardId, nowLogicalMs = reader.readLong())
            }
            TAG_DISCARD_TOKENS -> {
                val count = reader.readByte().toInt() and 0xFF
                if (count !in 1..6) {
                    throw PayloadEnvelopeCodecException("Invalid DiscardTokens entries: $count")
                }
                val map = LinkedHashMap<KahrobaGem, Int>(count)
                repeat(count) {
                    val ord = reader.readByte().toInt() and 0xFF
                    val qty = reader.readByte().toInt() and 0xFF
                    val gem = KahrobaGem.fromOrdinalSafe(ord)
                        ?: throw PayloadEnvelopeCodecException("Invalid Kahroba gem ordinal: $ord")
                    if (qty !in 1..20) {
                        throw PayloadEnvelopeCodecException("Invalid DiscardTokens qty: $qty")
                    }
                    map[gem] = qty
                }
                KahrobaCommand.DiscardTokens(tokens = map, nowLogicalMs = reader.readLong())
            }
            TAG_SELECT_NOBLE -> {
                val nobleId = reader.readByte().toInt() and 0xFF
                if (nobleId !in 1..10) {
                    throw PayloadEnvelopeCodecException("Invalid SelectNoble id: $nobleId")
                }
                KahrobaCommand.SelectNoble(nobleId = nobleId, nowLogicalMs = reader.readLong())
            }
            TAG_SELECT_VARIANT -> {
                val ord = reader.readByte().toInt() and 0xFF
                val variant = KahrobaVariant.entries.getOrNull(ord)
                    ?: throw PayloadEnvelopeCodecException("Invalid Kahroba variant ordinal: $ord")
                KahrobaCommand.SelectVariant(variant = variant, nowLogicalMs = reader.readLong())
            }
            else -> throw PayloadEnvelopeCodecException("Unknown Kahroba command tag: $tag")
        }
    }
}
