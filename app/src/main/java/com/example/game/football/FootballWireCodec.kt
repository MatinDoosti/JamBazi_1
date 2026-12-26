package com.example.game.football

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی ماشین وضعیت و شبکه محلی بازی «فوتبال انگشتی».
 */
sealed interface FootballCommand {
    data class FlickShot(
        val capIndex: Int,
        val quantizedVx: Int,
        val quantizedVy: Int,
        val nowLogicalMs: Long = 0L
    ) : FootballCommand

    data class SelectVariant(
        val variant: FootballVariant
    ) : FootballCommand

    data class SelectFormation(
        val formation: FootballFormation,
        val color: FootballTeamColor = FootballTeamColor.BLUE
    ) : FootballCommand

    data class ClockExpired(
        val nowLogicalMs: Long = 0L
    ) : FootballCommand

    data class Resign(
        val nowLogicalMs: Long = 0L
    ) : FootballCommand
}

/**
 * کدگذار باینری فشرده Big-Endian با هدر جادویی `JBFB` برای همگام‌سازی بازی «فوتبال انگشتی» روی LAN.
 *
 * قالب: `[4B MAGIC='JBFB'][4B schemaVersion=1][1B tag][payload...]`
 */
object FootballWireCodec : GameCommandCodec<FootballCommand> {

    override val gameId: String = FootballConstants.GAME_ID
    const val MAGIC: Int = 0x4A424642 // "JBFB"
    override val schemaVersion: Int = 1

    const val MIN_PAYLOAD_BYTES: Int = 9
    const val MAX_PAYLOAD_BYTES: Int = 128

    private const val TAG_FLICK_SHOT: Byte = 1
    private const val TAG_SELECT_VARIANT: Byte = 2
    private const val TAG_SELECT_FORMATION: Byte = 3
    private const val TAG_CLOCK_EXPIRED: Byte = 4
    private const val TAG_RESIGN: Byte = 5

    override fun encodePayload(command: FootballCommand): ByteArray {
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(schemaVersion)

        when (command) {
            is FootballCommand.FlickShot -> {
                if (command.capIndex !in 0..9) {
                    throw PayloadEnvelopeCodecException("Football capIndex out of range: ${command.capIndex}")
                }
                validateQuantComponent(command.quantizedVx, "quantizedVx")
                validateQuantComponent(command.quantizedVy, "quantizedVy")
                writer.writeByte(TAG_FLICK_SHOT)
                writer.writeByte(command.capIndex.toByte())
                writer.writeInt(command.quantizedVx)
                writer.writeInt(command.quantizedVy)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is FootballCommand.SelectVariant -> {
                writer.writeByte(TAG_SELECT_VARIANT)
                writer.writeByte(command.variant.ordinal.toByte())
            }
            is FootballCommand.SelectFormation -> {
                writer.writeByte(TAG_SELECT_FORMATION)
                writer.writeByte(command.formation.ordinal.toByte())
                writer.writeByte(command.color.ordinal.toByte())
            }
            is FootballCommand.ClockExpired -> {
                writer.writeByte(TAG_CLOCK_EXPIRED)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is FootballCommand.Resign -> {
                writer.writeByte(TAG_RESIGN)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
        }
        return writer.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): FootballCommand {
        if (bytes.size < MIN_PAYLOAD_BYTES || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException(
                "Invalid Football payload size: ${bytes.size} (expected $MIN_PAYLOAD_BYTES..$MAX_PAYLOAD_BYTES)"
            )
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid Football magic: 0x${magic.toString(16)}")
        }
        val version = reader.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException(
                "Unsupported Football schema version: $version (expected $schemaVersion)"
            )
        }

        val command = when (val tag = reader.readByte()) {
            TAG_FLICK_SHOT -> {
                val capIndex = reader.readByte().toInt() and 0xFF
                if (capIndex !in 0..9) {
                    throw PayloadEnvelopeCodecException("Football capIndex out of range: $capIndex")
                }
                val qx = reader.readInt()
                val qy = reader.readInt()
                validateQuantComponent(qx, "quantizedVx")
                validateQuantComponent(qy, "quantizedVy")
                val nowMs = readNonNegativeLong(reader)
                FootballCommand.FlickShot(capIndex, qx, qy, nowMs)
            }
            TAG_SELECT_VARIANT -> {
                val ord = reader.readByte().toInt() and 0xFF
                val variant = FootballVariant.entries.getOrNull(ord)
                    ?: throw PayloadEnvelopeCodecException("Unknown FootballVariant ordinal: $ord")
                FootballCommand.SelectVariant(variant)
            }
            TAG_SELECT_FORMATION -> {
                val formOrd = reader.readByte().toInt() and 0xFF
                val colorOrd = reader.readByte().toInt() and 0xFF
                val formation = FootballFormation.entries.getOrNull(formOrd)
                    ?: throw PayloadEnvelopeCodecException("Unknown FootballFormation ordinal: $formOrd")
                val color = FootballTeamColor.entries.getOrNull(colorOrd)
                    ?: throw PayloadEnvelopeCodecException("Unknown FootballTeamColor ordinal: $colorOrd")
                FootballCommand.SelectFormation(formation, color)
            }
            TAG_CLOCK_EXPIRED -> FootballCommand.ClockExpired(readNonNegativeLong(reader))
            TAG_RESIGN -> FootballCommand.Resign(readNonNegativeLong(reader))
            else -> throw PayloadEnvelopeCodecException("Unknown Football command tag: $tag")
        }

        if (reader.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Trailing ${reader.remaining()} bytes in Football command payload"
            )
        }
        return command
    }

    private fun validateQuantComponent(value: Int, name: String) {
        val limit = FootballConstants.MAX_SHOT_QUANT + 4
        if (value < -limit || value > limit) {
            throw PayloadEnvelopeCodecException("Football '$name' out of bounds: $value")
        }
    }

    private fun readNonNegativeLong(reader: GameBinaryReader): Long {
        val v = reader.readLong()
        if (v < 0L) throw PayloadEnvelopeCodecException("Negative long in Football payload: $v")
        return v
    }
}
