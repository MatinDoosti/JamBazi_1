package com.example.game.battleship

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی ماشین وضعیت و شبکه محلی بازی «نبرد دریایی».
 */
sealed interface BattleshipCommand {
    data class SubmitPlacement(
        val ships: List<PlacedShip>,
        val nowLogicalMs: Long = 0L
    ) : BattleshipCommand

    data class FireShot(
        val row: Int,
        val col: Int,
        val nowLogicalMs: Long = 0L
    ) : BattleshipCommand

    data class FireSalvo(
        val targets: List<GridCell>,
        val nowLogicalMs: Long = 0L
    ) : BattleshipCommand

    data class UseSonar(
        val centerRow: Int,
        val centerCol: Int,
        val nowLogicalMs: Long = 0L
    ) : BattleshipCommand

    data class Resign(val nowLogicalMs: Long = 0L) : BattleshipCommand

    data class SelectVariant(
        val variant: BattleshipVariant,
        val noAdjacentShips: Boolean = true
    ) : BattleshipCommand
}

/**
 * کدگذار باینری فشرده Big-Endian با هدر جادویی `JBBS` برای همگام‌سازی بازی «نبرد دریایی» روی شبکه محلی.
 *
 * قالب: `[4B MAGIC='JBBS'][4B schemaVersion=1][1B tag][payload...]`
 */
object BattleshipWireCodec : GameCommandCodec<BattleshipCommand> {

    override val gameId: String = BattleshipConstants.GAME_ID
    const val MAGIC: Int = 0x4A424253 // "JBBS"
    override val schemaVersion: Int = 1

    const val MIN_PAYLOAD_BYTES: Int = 9
    const val MAX_PAYLOAD_BYTES: Int = 256

    private const val TAG_SUBMIT_PLACEMENT: Byte = 1
    private const val TAG_FIRE_SHOT: Byte = 2
    private const val TAG_FIRE_SALVO: Byte = 3
    private const val TAG_USE_SONAR: Byte = 4
    private const val TAG_RESIGN: Byte = 5
    private const val TAG_SELECT_VARIANT: Byte = 6

    override fun encodePayload(command: BattleshipCommand): ByteArray {
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(schemaVersion)

        when (command) {
            is BattleshipCommand.SubmitPlacement -> {
                if (command.ships.size > 12) {
                    throw PayloadEnvelopeCodecException("Too many Battleship ships: ${command.ships.size}")
                }
                writer.writeByte(TAG_SUBMIT_PLACEMENT)
                writer.writeByte(command.ships.size.toByte())
                for (ship in command.ships) {
                    validateCoord(ship.row, "ship.row")
                    validateCoord(ship.col, "ship.col")
                    writer.writeByte(ship.id.toByte())
                    writer.writeByte(ship.type.ordinal.toByte())
                    writer.writeByte(ship.row.toByte())
                    writer.writeByte(ship.col.toByte())
                    writer.writeByte(ship.orientation.ordinal.toByte())
                }
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is BattleshipCommand.FireShot -> {
                validateCoord(command.row, "row")
                validateCoord(command.col, "col")
                writer.writeByte(TAG_FIRE_SHOT)
                writer.writeByte(command.row.toByte())
                writer.writeByte(command.col.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is BattleshipCommand.FireSalvo -> {
                if (command.targets.size > 10) {
                    throw PayloadEnvelopeCodecException("Too many salvo targets: ${command.targets.size}")
                }
                writer.writeByte(TAG_FIRE_SALVO)
                writer.writeByte(command.targets.size.toByte())
                for (cell in command.targets) {
                    validateCoord(cell.row, "salvo.row")
                    validateCoord(cell.col, "salvo.col")
                    writer.writeByte(cell.row.toByte())
                    writer.writeByte(cell.col.toByte())
                }
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is BattleshipCommand.UseSonar -> {
                validateCoord(command.centerRow, "centerRow")
                validateCoord(command.centerCol, "centerCol")
                writer.writeByte(TAG_USE_SONAR)
                writer.writeByte(command.centerRow.toByte())
                writer.writeByte(command.centerCol.toByte())
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is BattleshipCommand.Resign -> {
                writer.writeByte(TAG_RESIGN)
                writer.writeLong(command.nowLogicalMs.coerceAtLeast(0L))
            }
            is BattleshipCommand.SelectVariant -> {
                writer.writeByte(TAG_SELECT_VARIANT)
                writer.writeByte(command.variant.ordinal.toByte())
                writer.writeBoolean(command.noAdjacentShips)
            }
        }
        return writer.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): BattleshipCommand {
        if (bytes.size < MIN_PAYLOAD_BYTES || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException(
                "Invalid Battleship payload size: ${bytes.size} (expected $MIN_PAYLOAD_BYTES..$MAX_PAYLOAD_BYTES)"
            )
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid Battleship magic: 0x${magic.toString(16)}")
        }
        val version = reader.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException(
                "Unsupported Battleship schema version: $version (expected $schemaVersion)"
            )
        }

        val command = when (val tag = reader.readByte()) {
            TAG_SUBMIT_PLACEMENT -> {
                val count = reader.readByte().toInt() and 0xFF
                if (count > 12) {
                    throw PayloadEnvelopeCodecException("Too many ships in SubmitPlacement: $count")
                }
                val ships = List(count) {
                    val id = reader.readByte().toInt() and 0xFF
                    val typeOrd = reader.readByte().toInt() and 0xFF
                    val row = reader.readByte().toInt() and 0xFF
                    val col = reader.readByte().toInt() and 0xFF
                    val orientOrd = reader.readByte().toInt() and 0xFF
                    val type = BattleshipShipType.entries.getOrNull(typeOrd)
                        ?: throw PayloadEnvelopeCodecException("Unknown ship type ordinal: $typeOrd")
                    val orientation = ShipOrientation.entries.getOrNull(orientOrd)
                        ?: throw PayloadEnvelopeCodecException("Unknown ship orientation ordinal: $orientOrd")
                    validateCoord(row, "ship.row")
                    validateCoord(col, "ship.col")
                    PlacedShip(id, type, row, col, orientation)
                }
                val nowMs = readNonNegativeLong(reader)
                BattleshipCommand.SubmitPlacement(ships, nowMs)
            }
            TAG_FIRE_SHOT -> {
                val row = reader.readByte().toInt() and 0xFF
                val col = reader.readByte().toInt() and 0xFF
                validateCoord(row, "row")
                validateCoord(col, "col")
                val nowMs = readNonNegativeLong(reader)
                BattleshipCommand.FireShot(row, col, nowMs)
            }
            TAG_FIRE_SALVO -> {
                val count = reader.readByte().toInt() and 0xFF
                if (count > 10) {
                    throw PayloadEnvelopeCodecException("Too many salvo targets: $count")
                }
                val targets = List(count) {
                    val r = reader.readByte().toInt() and 0xFF
                    val c = reader.readByte().toInt() and 0xFF
                    validateCoord(r, "salvo.row")
                    validateCoord(c, "salvo.col")
                    GridCell(r, c)
                }
                val nowMs = readNonNegativeLong(reader)
                BattleshipCommand.FireSalvo(targets, nowMs)
            }
            TAG_USE_SONAR -> {
                val row = reader.readByte().toInt() and 0xFF
                val col = reader.readByte().toInt() and 0xFF
                validateCoord(row, "centerRow")
                validateCoord(col, "centerCol")
                val nowMs = readNonNegativeLong(reader)
                BattleshipCommand.UseSonar(row, col, nowMs)
            }
            TAG_RESIGN -> BattleshipCommand.Resign(readNonNegativeLong(reader))
            TAG_SELECT_VARIANT -> {
                val ord = reader.readByte().toInt() and 0xFF
                val variant = BattleshipVariant.entries.getOrNull(ord)
                    ?: throw PayloadEnvelopeCodecException("Unknown BattleshipVariant ordinal: $ord")
                val noAdj = reader.readBoolean()
                BattleshipCommand.SelectVariant(variant, noAdj)
            }
            else -> throw PayloadEnvelopeCodecException("Unknown Battleship command tag: $tag")
        }

        if (reader.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Trailing ${reader.remaining()} bytes in Battleship command payload"
            )
        }
        return command
    }

    private fun readNonNegativeLong(reader: GameBinaryReader): Long {
        val v = reader.readLong()
        if (v < 0L) throw PayloadEnvelopeCodecException("Negative long in Battleship payload: $v")
        return v
    }

    private fun validateCoord(value: Int, name: String) {
        if (value !in 0..9) {
            throw PayloadEnvelopeCodecException("Battleship coordinate '$name' out of range: $value")
        }
    }
}
