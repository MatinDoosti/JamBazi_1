package com.example.game.bluff

import com.example.game.carddeck.PlayingRank
import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی ماشین وضعیت و شبکه محلی بازی «بلوف».
 */
sealed interface BluffCommand {
    data class PlayClaim(
        val cardIds: List<String>,
        val claimedRank: PlayingRank,
        val nowLogicalMs: Long = 0L
    ) : BluffCommand

    data class CallBluff(
        val nowLogicalMs: Long = 0L
    ) : BluffCommand

    data class PassTurn(
        val nowLogicalMs: Long = 0L
    ) : BluffCommand

    data class AcknowledgeReveal(
        val nowLogicalMs: Long = 0L
    ) : BluffCommand

    data class SelectVariant(
        val variant: BluffVariant,
        val nowLogicalMs: Long = 0L
    ) : BluffCommand
}

/**
 * کدگذار باینری فشرده Big-Endian با هدر جادویی `JBBL` برای همگام‌سازی بازی «بلوف» روی شبکه محلی.
 *
 * قالب: `[4B MAGIC='JBBL'][4B schemaVersion=1][1B tag][payload...]`
 */
object BluffWireCodec : GameCommandCodec<BluffCommand> {

    override val gameId: String = BluffConstants.GAME_ID
    const val MAGIC: Int = 0x4A42424C // "JBBL"
    override val schemaVersion: Int = 1

    const val MIN_PAYLOAD_BYTES: Int = 9
    const val MAX_PAYLOAD_BYTES: Int = 160

    private const val TAG_PLAY_CLAIM: Byte = 1
    private const val TAG_CALL_BLUFF: Byte = 2
    private const val TAG_PASS_TURN: Byte = 3
    private const val TAG_ACKNOWLEDGE_REVEAL: Byte = 4
    private const val TAG_SELECT_VARIANT: Byte = 5

    override fun encodePayload(command: BluffCommand): ByteArray {
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(schemaVersion)

        when (command) {
            is BluffCommand.PlayClaim -> {
                if (command.cardIds.size !in BluffConstants.MIN_BATCH_SIZE..BluffConstants.MAX_BATCH_SIZE) {
                    throw PayloadEnvelopeCodecException("Invalid Bluff batch size: ${command.cardIds.size}")
                }
                writer.writeByte(TAG_PLAY_CLAIM)
                writer.writeByte(command.claimedRank.ordinal.toByte())
                writer.writeByte(command.cardIds.size.toByte())
                for (code in command.cardIds) {
                    val bytes = code.encodeToByteArray()
                    if (bytes.size > 8) {
                        throw PayloadEnvelopeCodecException("Invalid Bluff card code: $code")
                    }
                    writer.writeByte(bytes.size.toByte())
                    for (b in bytes) writer.writeByte(b)
                }
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is BluffCommand.CallBluff -> {
                writer.writeByte(TAG_CALL_BLUFF)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is BluffCommand.PassTurn -> {
                writer.writeByte(TAG_PASS_TURN)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is BluffCommand.AcknowledgeReveal -> {
                writer.writeByte(TAG_ACKNOWLEDGE_REVEAL)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is BluffCommand.SelectVariant -> {
                writer.writeByte(TAG_SELECT_VARIANT)
                writer.writeByte(command.variant.ordinal.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
        }
        return writer.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): BluffCommand {
        if (bytes.size < MIN_PAYLOAD_BYTES || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException("Invalid Bluff payload length: ${bytes.size}")
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid Bluff magic header: 0x${magic.toString(16)}")
        }
        val ver = reader.readInt()
        if (ver != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported Bluff wire schemaVersion: $ver")
        }
        val tag = reader.readByte()
        return when (tag) {
            TAG_PLAY_CLAIM -> {
                val rankOrdinal = reader.readByte().toInt() and 0xFF
                val rank = PlayingRank.entries.getOrNull(rankOrdinal)
                    ?: throw PayloadEnvelopeCodecException("Invalid Bluff rank ordinal: $rankOrdinal")
                val count = reader.readByte().toInt() and 0xFF
                if (count !in BluffConstants.MIN_BATCH_SIZE..BluffConstants.MAX_BATCH_SIZE) {
                    throw PayloadEnvelopeCodecException("Invalid Bluff card count: $count")
                }
                val cardIds = ArrayList<String>(count)
                repeat(count) {
                    val len = reader.readByte().toInt() and 0xFF
                    if (len !in 2..8) {
                        throw PayloadEnvelopeCodecException("Invalid Bluff card code length: $len")
                    }
                    val buf = ByteArray(len) { reader.readByte() }
                    cardIds.add(buf.decodeToString())
                }
                val logicalMs = reader.readLong()
                BluffCommand.PlayClaim(cardIds = cardIds, claimedRank = rank, nowLogicalMs = logicalMs)
            }
            TAG_CALL_BLUFF -> BluffCommand.CallBluff(nowLogicalMs = reader.readLong())
            TAG_PASS_TURN -> BluffCommand.PassTurn(nowLogicalMs = reader.readLong())
            TAG_ACKNOWLEDGE_REVEAL -> BluffCommand.AcknowledgeReveal(nowLogicalMs = reader.readLong())
            TAG_SELECT_VARIANT -> {
                val vOrd = reader.readByte().toInt() and 0xFF
                val variant = BluffVariant.entries.getOrNull(vOrd)
                    ?: throw PayloadEnvelopeCodecException("Invalid Bluff variant ordinal: $vOrd")
                val logicalMs = reader.readLong()
                BluffCommand.SelectVariant(variant = variant, nowLogicalMs = logicalMs)
            }
            else -> throw PayloadEnvelopeCodecException("Unknown Bluff command tag: $tag")
        }
    }
}
