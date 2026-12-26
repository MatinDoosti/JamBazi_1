package com.example.game.chess

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی ماشین وضعیت و همگام‌سازی شبکه محلی بازی «شطرنج».
 */
sealed interface ChessCommand {
    data class MakeMove(
        val from: Int,
        val to: Int,
        val promotion: ChessPieceType? = null,
        val elapsedMs: Long = 0L,
        val nowLogicalMs: Long = 0L
    ) : ChessCommand

    data class Resign(val nowLogicalMs: Long = 0L) : ChessCommand
    data class OfferDraw(val nowLogicalMs: Long = 0L) : ChessCommand
    data class AcceptDraw(val nowLogicalMs: Long = 0L) : ChessCommand
    data class DeclineDraw(val nowLogicalMs: Long = 0L) : ChessCommand
    data class SyncClock(
        val whiteRemainingMs: Long,
        val blackRemainingMs: Long,
        val nowLogicalMs: Long = 0L
    ) : ChessCommand
    data class SelectVariant(val variant: ChessVariant) : ChessCommand
}

/**
 * کدگذار باینری فشرده Big-Endian با هدر جادویی `JBCH` برای همگام‌سازی شطرنج روی شبکه محلی.
 *
 * قالب: `[4B MAGIC='JBCH'][4B schemaVersion=1][1B tag][payload...]`
 */
object ChessWireCodec : GameCommandCodec<ChessCommand> {

    override val gameId: String = ChessConstants.GAME_ID
    const val MAGIC: Int = 0x4A424348 // "JBCH"
    override val schemaVersion: Int = 1

    const val MIN_PAYLOAD_BYTES: Int = 9
    const val MAX_PAYLOAD_BYTES: Int = 34

    private const val TAG_MAKE_MOVE: Byte = 1
    private const val TAG_RESIGN: Byte = 2
    private const val TAG_OFFER_DRAW: Byte = 3
    private const val TAG_ACCEPT_DRAW: Byte = 4
    private const val TAG_DECLINE_DRAW: Byte = 5
    private const val TAG_SYNC_CLOCK: Byte = 6
    private const val TAG_SELECT_VARIANT: Byte = 7

    private const val PROMO_NONE: Byte = 0
    private const val PROMO_QUEEN: Byte = 1
    private const val PROMO_ROOK: Byte = 2
    private const val PROMO_BISHOP: Byte = 3
    private const val PROMO_KNIGHT: Byte = 4

    override fun encodePayload(command: ChessCommand): ByteArray {
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(schemaVersion)

        when (command) {
            is ChessCommand.MakeMove -> {
                validateSquare(command.from, "from")
                validateSquare(command.to, "to")
                val promoByte = encodePromotion(command.promotion)
                writer.writeByte(TAG_MAKE_MOVE)
                writer.writeByte(command.from.toByte())
                writer.writeByte(command.to.toByte())
                writer.writeByte(promoByte)
                writer.writeLong(command.elapsedMs.coerceAtLeast(0L))
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is ChessCommand.Resign -> {
                writer.writeByte(TAG_RESIGN)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is ChessCommand.OfferDraw -> {
                writer.writeByte(TAG_OFFER_DRAW)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is ChessCommand.AcceptDraw -> {
                writer.writeByte(TAG_ACCEPT_DRAW)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is ChessCommand.DeclineDraw -> {
                writer.writeByte(TAG_DECLINE_DRAW)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is ChessCommand.SyncClock -> {
                writer.writeByte(TAG_SYNC_CLOCK)
                writer.writeLong(command.whiteRemainingMs.coerceAtLeast(0L))
                writer.writeLong(command.blackRemainingMs.coerceAtLeast(0L))
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is ChessCommand.SelectVariant -> {
                writer.writeByte(TAG_SELECT_VARIANT)
                writer.writeByte(command.variant.ordinal.toByte())
            }
        }
        return writer.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): ChessCommand {
        if (bytes.size < MIN_PAYLOAD_BYTES || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException(
                "Invalid Chess payload size: ${bytes.size} (expected $MIN_PAYLOAD_BYTES..$MAX_PAYLOAD_BYTES)"
            )
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid Chess magic: 0x${magic.toString(16)}")
        }
        val version = reader.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException(
                "Unsupported Chess schema version: $version (expected $schemaVersion)"
            )
        }

        val command = when (val tag = reader.readByte()) {
            TAG_MAKE_MOVE -> {
                val from = reader.readByte().toInt() and 0xFF
                val to = reader.readByte().toInt() and 0xFF
                val promo = decodePromotion(reader.readByte())
                validateSquare(from, "from")
                validateSquare(to, "to")
                val elapsedMs = reader.readLong()
                val nowLogicalMs = reader.readLong()
                if (elapsedMs < 0L || nowLogicalMs < 0L) {
                    throw PayloadEnvelopeCodecException("Negative timestamp in Chess MakeMove command")
                }
                ChessCommand.MakeMove(
                    from = from,
                    to = to,
                    promotion = promo,
                    elapsedMs = elapsedMs,
                    nowLogicalMs = nowLogicalMs
                )
            }
            TAG_RESIGN -> ChessCommand.Resign(readNonNegativeLong(reader))
            TAG_OFFER_DRAW -> ChessCommand.OfferDraw(readNonNegativeLong(reader))
            TAG_ACCEPT_DRAW -> ChessCommand.AcceptDraw(readNonNegativeLong(reader))
            TAG_DECLINE_DRAW -> ChessCommand.DeclineDraw(readNonNegativeLong(reader))
            TAG_SYNC_CLOCK -> {
                val whiteMs = readNonNegativeLong(reader)
                val blackMs = readNonNegativeLong(reader)
                val nowMs = readNonNegativeLong(reader)
                ChessCommand.SyncClock(whiteMs, blackMs, nowMs)
            }
            TAG_SELECT_VARIANT -> {
                val ord = reader.readByte().toInt() and 0xFF
                val variant = ChessVariant.entries.getOrNull(ord)
                    ?: throw PayloadEnvelopeCodecException("Unknown ChessVariant ordinal: $ord")
                ChessCommand.SelectVariant(variant)
            }
            else -> throw PayloadEnvelopeCodecException("Unknown Chess command tag: $tag")
        }

        if (reader.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Trailing ${reader.remaining()} bytes in Chess command payload"
            )
        }
        return command
    }

    private fun readNonNegativeLong(reader: GameBinaryReader): Long {
        val v = reader.readLong()
        if (v < 0L) throw PayloadEnvelopeCodecException("Negative long in Chess payload: $v")
        return v
    }

    private fun validateSquare(square: Int, name: String) {
        if (square !in 0..63) {
            throw PayloadEnvelopeCodecException("Chess square '$name' out of range: $square")
        }
    }

    private fun encodePromotion(piece: ChessPieceType?): Byte = when (piece) {
        null -> PROMO_NONE
        ChessPieceType.QUEEN -> PROMO_QUEEN
        ChessPieceType.ROOK -> PROMO_ROOK
        ChessPieceType.BISHOP -> PROMO_BISHOP
        ChessPieceType.KNIGHT -> PROMO_KNIGHT
        else -> throw PayloadEnvelopeCodecException("Invalid promotion piece: $piece")
    }

    private fun decodePromotion(code: Byte): ChessPieceType? = when (code) {
        PROMO_NONE -> null
        PROMO_QUEEN -> ChessPieceType.QUEEN
        PROMO_ROOK -> ChessPieceType.ROOK
        PROMO_BISHOP -> ChessPieceType.BISHOP
        PROMO_KNIGHT -> ChessPieceType.KNIGHT
        else -> throw PayloadEnvelopeCodecException("Invalid promotion byte: $code")
    }
}
