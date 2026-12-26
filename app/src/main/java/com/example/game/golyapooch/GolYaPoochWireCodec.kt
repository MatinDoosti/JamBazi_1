package com.example.game.golyapooch

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی ماشین وضعیت و شبکه محلی بازی «گل یا پوچ».
 */
sealed interface GolYaPoochCommand {
    val nowLogicalMs: Long

    data class HideGol(
        val handIndex: Int,
        override val nowLogicalMs: Long = 0L
    ) : GolYaPoochCommand

    data class GuessGol(
        val handIndex: Int,
        val useTakZarb: Boolean = false,
        override val nowLogicalMs: Long = 0L
    ) : GolYaPoochCommand

    data class EliminatePooch(
        val handIndex: Int,
        override val nowLogicalMs: Long = 0L
    ) : GolYaPoochCommand

    data class NextRound(
        override val nowLogicalMs: Long = 0L
    ) : GolYaPoochCommand

    data class SelectVariant(
        val variant: GolYaPoochVariant,
        val teamSize: Int = GolYaPoochConstants.DEFAULT_TEAM_SIZE,
        override val nowLogicalMs: Long = 0L
    ) : GolYaPoochCommand
}

/**
 * کدگذار باینری فشرده Big-Endian با هدر جادویی `JBGP` برای همگام‌سازی بازی «گل یا پوچ» روی شبکه محلی.
 *
 * قالب: `[4B MAGIC='JBGP'][4B schemaVersion=1][1B tag][payload...]`
 */
object GolYaPoochWireCodec : GameCommandCodec<GolYaPoochCommand> {

    override val gameId: String = GolYaPoochConstants.GAME_ID
    const val MAGIC: Int = 0x4A424750 // "JBGP"
    override val schemaVersion: Int = 1

    const val MIN_PAYLOAD_BYTES: Int = 17
    const val MAX_PAYLOAD_BYTES: Int = 64

    private const val TAG_HIDE_GOL: Byte = 1
    private const val TAG_GUESS_GOL: Byte = 2
    private const val TAG_ELIMINATE_POOCH: Byte = 3
    private const val TAG_NEXT_ROUND: Byte = 4
    private const val TAG_SELECT_VARIANT: Byte = 5

    override fun encodePayload(command: GolYaPoochCommand): ByteArray {
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(schemaVersion)

        when (command) {
            is GolYaPoochCommand.HideGol -> {
                if (command.handIndex !in 0..15) {
                    throw PayloadEnvelopeCodecException("Invalid GolYaPooch handIndex: ${command.handIndex}")
                }
                writer.writeByte(TAG_HIDE_GOL)
                writer.writeByte(command.handIndex.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is GolYaPoochCommand.GuessGol -> {
                if (command.handIndex !in 0..15) {
                    throw PayloadEnvelopeCodecException("Invalid GolYaPooch handIndex: ${command.handIndex}")
                }
                writer.writeByte(TAG_GUESS_GOL)
                writer.writeByte(command.handIndex.toByte())
                writer.writeByte(if (command.useTakZarb) 1 else 0)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is GolYaPoochCommand.EliminatePooch -> {
                if (command.handIndex !in 0..15) {
                    throw PayloadEnvelopeCodecException("Invalid GolYaPooch handIndex: ${command.handIndex}")
                }
                writer.writeByte(TAG_ELIMINATE_POOCH)
                writer.writeByte(command.handIndex.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is GolYaPoochCommand.NextRound -> {
                writer.writeByte(TAG_NEXT_ROUND)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is GolYaPoochCommand.SelectVariant -> {
                writer.writeByte(TAG_SELECT_VARIANT)
                writer.writeByte(command.variant.ordinal.toByte())
                writer.writeByte(command.teamSize.coerceIn(2, 3).toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
        }
        return writer.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): GolYaPoochCommand {
        if (bytes.size < MIN_PAYLOAD_BYTES || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException("Invalid GolYaPooch payload length: ${bytes.size}")
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid GolYaPooch magic header: 0x${magic.toString(16)}")
        }
        val ver = reader.readInt()
        if (ver != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported GolYaPooch wire schemaVersion: $ver")
        }
        val tag = reader.readByte()
        return when (tag) {
            TAG_HIDE_GOL -> {
                val handIndex = reader.readByte().toInt() and 0xFF
                if (handIndex !in 0..15) {
                    throw PayloadEnvelopeCodecException("Invalid GolYaPooch handIndex: $handIndex")
                }
                GolYaPoochCommand.HideGol(handIndex = handIndex, nowLogicalMs = reader.readLong())
            }
            TAG_GUESS_GOL -> {
                val handIndex = reader.readByte().toInt() and 0xFF
                if (handIndex !in 0..15) {
                    throw PayloadEnvelopeCodecException("Invalid GolYaPooch handIndex: $handIndex")
                }
                val useTak = (reader.readByte().toInt() and 0xFF) != 0
                GolYaPoochCommand.GuessGol(
                    handIndex = handIndex,
                    useTakZarb = useTak,
                    nowLogicalMs = reader.readLong()
                )
            }
            TAG_ELIMINATE_POOCH -> {
                val handIndex = reader.readByte().toInt() and 0xFF
                if (handIndex !in 0..15) {
                    throw PayloadEnvelopeCodecException("Invalid GolYaPooch handIndex: $handIndex")
                }
                GolYaPoochCommand.EliminatePooch(handIndex = handIndex, nowLogicalMs = reader.readLong())
            }
            TAG_NEXT_ROUND -> GolYaPoochCommand.NextRound(nowLogicalMs = reader.readLong())
            TAG_SELECT_VARIANT -> {
                val vOrd = reader.readByte().toInt() and 0xFF
                val variant = GolYaPoochVariant.entries.getOrNull(vOrd)
                    ?: throw PayloadEnvelopeCodecException("Invalid GolYaPooch variant ordinal: $vOrd")
                val teamSize = (reader.readByte().toInt() and 0xFF).coerceIn(2, 3)
                GolYaPoochCommand.SelectVariant(
                    variant = variant,
                    teamSize = teamSize,
                    nowLogicalMs = reader.readLong()
                )
            }
            else -> throw PayloadEnvelopeCodecException("Unknown GolYaPooch command tag: $tag")
        }
    }
}
