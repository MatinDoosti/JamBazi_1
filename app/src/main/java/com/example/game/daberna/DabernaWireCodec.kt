package com.example.game.daberna

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی ماشین وضعیت و شبکه محلی بازی «دبرنا».
 */
sealed interface DabernaCommand {
    val nowLogicalMs: Long

    data class DrawNextTile(
        override val nowLogicalMs: Long = 0L
    ) : DabernaCommand

    data class MarkCell(
        val cardIndex: Int,
        val row: Int,
        val col: Int,
        override val nowLogicalMs: Long = 0L
    ) : DabernaCommand

    data class ClaimPrize(
        val prizeType: DabernaPrizeType,
        override val nowLogicalMs: Long = 0L
    ) : DabernaCommand

    data class ToggleAutoDraw(
        val enabled: Boolean,
        override val nowLogicalMs: Long = 0L
    ) : DabernaCommand

    data class SelectVariant(
        val variant: DabernaVariant,
        val cardsPerPlayer: Int = variant.defaultCardsPerPlayer,
        val daubMode: DabernaDaubMode = DabernaDaubMode.MANUAL,
        override val nowLogicalMs: Long = 0L
    ) : DabernaCommand
}

/**
 * کدگذار باینری فشرده Big-Endian با هدر جادویی `JBDB` برای همگام‌سازی بازی «دبرنا» روی شبکه محلی (LAN).
 *
 * قالب: `[4B MAGIC='JBDB'][4B schemaVersion=1][1B tag][payload...]`
 */
object DabernaWireCodec : GameCommandCodec<DabernaCommand> {

    override val gameId: String = DabernaConstants.GAME_ID
    const val MAGIC: Int = 0x4A424442 // "JBDB"
    override val schemaVersion: Int = 1

    const val MIN_PAYLOAD_BYTES: Int = 17
    const val MAX_PAYLOAD_BYTES: Int = 64

    private const val TAG_DRAW_NEXT_TILE: Byte = 1
    private const val TAG_MARK_CELL: Byte = 2
    private const val TAG_CLAIM_PRIZE: Byte = 3
    private const val TAG_TOGGLE_AUTO_DRAW: Byte = 4
    private const val TAG_SELECT_VARIANT: Byte = 5

    override fun encodePayload(command: DabernaCommand): ByteArray {
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(schemaVersion)

        when (command) {
            is DabernaCommand.DrawNextTile -> {
                writer.writeByte(TAG_DRAW_NEXT_TILE)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is DabernaCommand.MarkCell -> {
                if (command.cardIndex !in 0..5 || command.row !in 0..2 || command.col !in 0..8) {
                    throw PayloadEnvelopeCodecException(
                        "Invalid Daberna MarkCell coords: card=${command.cardIndex}, row=${command.row}, col=${command.col}"
                    )
                }
                writer.writeByte(TAG_MARK_CELL)
                writer.writeByte(command.cardIndex.toByte())
                writer.writeByte(command.row.toByte())
                writer.writeByte(command.col.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is DabernaCommand.ClaimPrize -> {
                writer.writeByte(TAG_CLAIM_PRIZE)
                writer.writeByte(command.prizeType.ordinal.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is DabernaCommand.ToggleAutoDraw -> {
                writer.writeByte(TAG_TOGGLE_AUTO_DRAW)
                writer.writeByte(if (command.enabled) 1 else 0)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is DabernaCommand.SelectVariant -> {
                writer.writeByte(TAG_SELECT_VARIANT)
                writer.writeByte(command.variant.ordinal.toByte())
                writer.writeByte(command.cardsPerPlayer.coerceIn(1, 3).toByte())
                writer.writeByte(command.daubMode.ordinal.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
        }
        return writer.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): DabernaCommand {
        if (bytes.size < MIN_PAYLOAD_BYTES || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException("Invalid Daberna payload length: ${bytes.size}")
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid Daberna magic header: 0x${magic.toString(16)}")
        }
        val ver = reader.readInt()
        if (ver != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported Daberna wire schemaVersion: $ver")
        }
        val tag = reader.readByte()
        val cmd = when (tag) {
            TAG_DRAW_NEXT_TILE -> DabernaCommand.DrawNextTile(nowLogicalMs = reader.readLong())
            TAG_MARK_CELL -> {
                val cardIndex = reader.readByte().toInt() and 0xFF
                val row = reader.readByte().toInt() and 0xFF
                val col = reader.readByte().toInt() and 0xFF
                if (cardIndex !in 0..5 || row !in 0..2 || col !in 0..8) {
                    throw PayloadEnvelopeCodecException(
                        "Invalid Daberna MarkCell coords: card=$cardIndex, row=$row, col=$col"
                    )
                }
                DabernaCommand.MarkCell(
                    cardIndex = cardIndex,
                    row = row,
                    col = col,
                    nowLogicalMs = reader.readLong()
                )
            }
            TAG_CLAIM_PRIZE -> {
                val ord = reader.readByte().toInt() and 0xFF
                val prize = DabernaPrizeType.entries.getOrNull(ord)
                    ?: throw PayloadEnvelopeCodecException("Invalid Daberna prize ordinal: $ord")
                DabernaCommand.ClaimPrize(prizeType = prize, nowLogicalMs = reader.readLong())
            }
            TAG_TOGGLE_AUTO_DRAW -> {
                val rawBool = reader.readByte().toInt() and 0xFF
                if (rawBool != 0 && rawBool != 1) {
                    throw PayloadEnvelopeCodecException("Invalid Daberna boolean byte: $rawBool")
                }
                DabernaCommand.ToggleAutoDraw(enabled = rawBool == 1, nowLogicalMs = reader.readLong())
            }
            TAG_SELECT_VARIANT -> {
                val vOrd = reader.readByte().toInt() and 0xFF
                val variant = DabernaVariant.entries.getOrNull(vOrd)
                    ?: throw PayloadEnvelopeCodecException("Invalid Daberna variant ordinal: $vOrd")
                val cardsPerPlayer = reader.readByte().toInt() and 0xFF
                if (cardsPerPlayer !in 1..3) {
                    throw PayloadEnvelopeCodecException("Invalid Daberna cardsPerPlayer: $cardsPerPlayer")
                }
                val dOrd = reader.readByte().toInt() and 0xFF
                val daubMode = DabernaDaubMode.entries.getOrNull(dOrd)
                    ?: throw PayloadEnvelopeCodecException("Invalid Daberna daubMode ordinal: $dOrd")
                DabernaCommand.SelectVariant(
                    variant = variant,
                    cardsPerPlayer = cardsPerPlayer,
                    daubMode = daubMode,
                    nowLogicalMs = reader.readLong()
                )
            }
            else -> throw PayloadEnvelopeCodecException("Unknown Daberna command tag: $tag")
        }
        if (reader.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Trailing bytes in Daberna payload: ${reader.remaining()} bytes left")
        }
        return cmd
    }
}
