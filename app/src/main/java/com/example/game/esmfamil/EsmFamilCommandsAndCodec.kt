package com.example.game.esmfamil

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی و تکرارشونده بازی «اسم فامیل» که صرفاً از طریق لاگ Raft تعهد و اجرا می‌شوند.
 */
sealed interface EsmFamilCommand {

    data class StartRound(
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : EsmFamilCommand

    data class PressStop(
        val playerId: PlayerId,
        val roundIndex: Int,
        val answersSnapshot: Map<String, String>,
        val nowLogicalMs: Long
    ) : EsmFamilCommand

    data class SubmitLockFlushAnswers(
        val playerId: PlayerId,
        val roundIndex: Int,
        val answersSnapshot: Map<String, String>,
        val nowLogicalMs: Long
    ) : EsmFamilCommand

    data class ExpireRoundTimer(
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : EsmFamilCommand

    data class ExpireLockFlushGrace(
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : EsmFamilCommand

    data class SetWordScore(
        val actorPlayerId: PlayerId,
        val roundIndex: Int,
        val targetPlayerId: PlayerId,
        val category: String,
        val score: Int
    ) : EsmFamilCommand

    data class ApproveRoundScores(
        val playerId: PlayerId,
        val roundIndex: Int
    ) : EsmFamilCommand

    data class AdvanceAfterRoundResults(
        val actorPlayerId: PlayerId,
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : EsmFamilCommand
}

/**
 * کدگذار/رمزگشای باینری صریح، قطعی و Big-Endian برای فرمان‌های «اسم فامیل».
 *
 * قالب باینری (`JBF1`):
 * `[4B MAGIC='JBF1'][4B schemaVersion=1][1B opcode][command fields...]`
 * بدون هرگونه سریال‌سازی اشیای Java/Kotlin؛ با بررسی کامل مرزها و رد بایت‌های اضافی/ناقص.
 */
object EsmFamilBinaryCodec : GameCommandCodec<EsmFamilCommand> {
    override val gameId: String = EsmFamilConstants.GAME_ID
    override val schemaVersion: Int = 1

    private const val MAGIC: Int = 0x4A424631 // "JBF1"

    private const val OP_START_ROUND: Byte = 1
    private const val OP_PRESS_STOP: Byte = 2
    private const val OP_SUBMIT_LOCK_FLUSH: Byte = 3
    private const val OP_EXPIRE_ROUND_TIMER: Byte = 4
    private const val OP_EXPIRE_LOCK_FLUSH_GRACE: Byte = 5
    private const val OP_SET_WORD_SCORE: Byte = 6
    private const val OP_APPROVE_ROUND_SCORES: Byte = 7
    private const val OP_ADVANCE_AFTER_ROUND_RESULTS: Byte = 8

    override fun encodePayload(command: EsmFamilCommand): ByteArray {
        val out = GameBinaryWriter()
        out.writeInt(MAGIC)
        out.writeInt(schemaVersion)
        when (command) {
            is EsmFamilCommand.StartRound -> {
                out.writeByte(OP_START_ROUND)
                out.writeInt(command.roundIndex)
                out.writeLong(command.nowLogicalMs)
            }
            is EsmFamilCommand.PressStop -> {
                out.writeByte(OP_PRESS_STOP)
                out.writeString(command.playerId.value)
                out.writeInt(command.roundIndex)
                out.writeStringMap(command.answersSnapshot)
                out.writeLong(command.nowLogicalMs)
            }
            is EsmFamilCommand.SubmitLockFlushAnswers -> {
                out.writeByte(OP_SUBMIT_LOCK_FLUSH)
                out.writeString(command.playerId.value)
                out.writeInt(command.roundIndex)
                out.writeStringMap(command.answersSnapshot)
                out.writeLong(command.nowLogicalMs)
            }
            is EsmFamilCommand.ExpireRoundTimer -> {
                out.writeByte(OP_EXPIRE_ROUND_TIMER)
                out.writeInt(command.roundIndex)
                out.writeLong(command.nowLogicalMs)
            }
            is EsmFamilCommand.ExpireLockFlushGrace -> {
                out.writeByte(OP_EXPIRE_LOCK_FLUSH_GRACE)
                out.writeInt(command.roundIndex)
                out.writeLong(command.nowLogicalMs)
            }
            is EsmFamilCommand.SetWordScore -> {
                out.writeByte(OP_SET_WORD_SCORE)
                out.writeString(command.actorPlayerId.value)
                out.writeInt(command.roundIndex)
                out.writeString(command.targetPlayerId.value)
                out.writeString(command.category)
                out.writeInt(command.score)
            }
            is EsmFamilCommand.ApproveRoundScores -> {
                out.writeByte(OP_APPROVE_ROUND_SCORES)
                out.writeString(command.playerId.value)
                out.writeInt(command.roundIndex)
            }
            is EsmFamilCommand.AdvanceAfterRoundResults -> {
                out.writeByte(OP_ADVANCE_AFTER_ROUND_RESULTS)
                out.writeString(command.actorPlayerId.value)
                out.writeInt(command.roundIndex)
                out.writeLong(command.nowLogicalMs)
            }
        }
        return out.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): EsmFamilCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated EsmFamil payload (${bytes.size} bytes)")
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid EsmFamil payload magic: 0x${magic.toString(16)}")
        }
        val version = reader.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported EsmFamil payload schemaVersion: $version")
        }
        val opcode = reader.readByte()
        val command: EsmFamilCommand = when (opcode) {
            OP_START_ROUND -> EsmFamilCommand.StartRound(
                roundIndex = reader.readInt(),
                nowLogicalMs = reader.readLong()
            )
            OP_PRESS_STOP -> EsmFamilCommand.PressStop(
                playerId = PlayerId(reader.readString()),
                roundIndex = reader.readInt(),
                answersSnapshot = reader.readStringMap(maxEntries = EsmFamilConstants.MAX_CATEGORIES * 2),
                nowLogicalMs = reader.readLong()
            )
            OP_SUBMIT_LOCK_FLUSH -> EsmFamilCommand.SubmitLockFlushAnswers(
                playerId = PlayerId(reader.readString()),
                roundIndex = reader.readInt(),
                answersSnapshot = reader.readStringMap(maxEntries = EsmFamilConstants.MAX_CATEGORIES * 2),
                nowLogicalMs = reader.readLong()
            )
            OP_EXPIRE_ROUND_TIMER -> EsmFamilCommand.ExpireRoundTimer(
                roundIndex = reader.readInt(),
                nowLogicalMs = reader.readLong()
            )
            OP_EXPIRE_LOCK_FLUSH_GRACE -> EsmFamilCommand.ExpireLockFlushGrace(
                roundIndex = reader.readInt(),
                nowLogicalMs = reader.readLong()
            )
            OP_SET_WORD_SCORE -> EsmFamilCommand.SetWordScore(
                actorPlayerId = PlayerId(reader.readString()),
                roundIndex = reader.readInt(),
                targetPlayerId = PlayerId(reader.readString()),
                category = reader.readString(),
                score = reader.readInt()
            )
            OP_APPROVE_ROUND_SCORES -> EsmFamilCommand.ApproveRoundScores(
                playerId = PlayerId(reader.readString()),
                roundIndex = reader.readInt()
            )
            OP_ADVANCE_AFTER_ROUND_RESULTS -> EsmFamilCommand.AdvanceAfterRoundResults(
                actorPlayerId = PlayerId(reader.readString()),
                roundIndex = reader.readInt(),
                nowLogicalMs = reader.readLong()
            )
            else -> throw PayloadEnvelopeCodecException("Unknown EsmFamil opcode: $opcode")
        }
        if (reader.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Unexpected trailing bytes in EsmFamil payload (${reader.remaining()} bytes)"
            )
        }
        return command
    }
}
