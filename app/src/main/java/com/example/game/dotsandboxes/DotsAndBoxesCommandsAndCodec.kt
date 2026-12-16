package com.example.game.dotsandboxes

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId

/**
 * فرمان‌های قطعی بازی «نقطه و خط» که درون `JGM1` / `JBE1` از طریق لاگ Raft تعهد می‌شوند.
 */
sealed interface DotsAndBoxesCommand {
    /**
     * ثبت مهر زمانی منطقی ابتدای نوبت اول هنگامی که تایمر نوبت فعال است.
     * صرفاً زمانی اثر دارد که `turnStartedAtLogicalMs == null` باشد.
     */
    data class StartTurnClock(
        val nowLogicalMs: Long
    ) : DotsAndBoxesCommand

    /**
     * کشیدن یک ضلع افقی یا عمودی توسط بازیکن صاحب نوبت فعلی.
     */
    data class ClaimEdge(
        val playerId: PlayerId,
        val edge: BoardEdge,
        val nowLogicalMs: Long
    ) : DotsAndBoxesCommand

    /**
     * انقضای تایمر نوبت فعلی بر اساس ساعت منطقی تعهدشده در Raft.
     * رفتار قطعی تایم‌اوت: **واگذاری خودکار نوبت (Auto-Pass)** به بازیکن فعال بعدی در `turnOrder`
     * بدون کشیدن ضلع تصادفی.
     */
    data class ExpireTurnTimer(
        val expectedTurnSeq: Long,
        val nowLogicalMs: Long
    ) : DotsAndBoxesCommand
}

/**
 * کدگذار/رمزگشای باینری قطعی و Big-Endian برای فرمان‌های «نقطه و خط» (`JBDB`, نسخه ۱).
 *
 * جادوی ۴ بایتی `JBDB` (`0x4A424442`) هیچ تداخلی با کدگذارهای موجود
 * (`JBE1`, `JBC1`, `JBG1`, `JBS1`, `JBR1`, `JGM1`, `JBF1`, `JBFW`, `JBTW`, `JBD1`, `JBSM`) ندارد.
 */
object DotsAndBoxesBinaryCodec : GameCommandCodec<DotsAndBoxesCommand> {
    override val gameId: String = DotsAndBoxesConstants.GAME_ID
    override val schemaVersion: Int = 1

    private const val MAGIC: Int = 0x4A424442 // "JBDB"

    private const val OP_START_TURN_CLOCK: Byte = 1
    private const val OP_CLAIM_EDGE: Byte = 2
    private const val OP_EXPIRE_TURN_TIMER: Byte = 3

    private const val MAX_COORD_BOUND: Int = 32

    override fun encodePayload(command: DotsAndBoxesCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is DotsAndBoxesCommand.StartTurnClock -> {
                w.writeByte(OP_START_TURN_CLOCK)
                w.writeLong(command.nowLogicalMs)
            }
            is DotsAndBoxesCommand.ClaimEdge -> {
                w.writeByte(OP_CLAIM_EDGE)
                w.writeString(command.playerId.value)
                w.writeByte(command.edge.orientation.wireCode)
                w.writeInt(command.edge.row)
                w.writeInt(command.edge.col)
                w.writeLong(command.nowLogicalMs)
            }
            is DotsAndBoxesCommand.ExpireTurnTimer -> {
                w.writeByte(OP_EXPIRE_TURN_TIMER)
                w.writeLong(command.expectedTurnSeq)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): DotsAndBoxesCommand {
        require(bytes.size >= 9) { "Truncated JBDB payload (${bytes.size} bytes)" }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        require(magic == MAGIC) { "Invalid JBDB magic: 0x${magic.toString(16)}" }
        val version = r.readInt()
        require(version == schemaVersion) { "Unsupported JBDB schemaVersion: $version" }

        val op = r.readByte()
        val command: DotsAndBoxesCommand = when (op) {
            OP_START_TURN_CLOCK -> {
                val nowMs = r.readLong()
                require(nowMs >= 0L) { "Negative nowLogicalMs in JBDB StartTurnClock: $nowMs" }
                DotsAndBoxesCommand.StartTurnClock(nowLogicalMs = nowMs)
            }
            OP_CLAIM_EDGE -> {
                val rawPlayerId = r.readString()
                require(rawPlayerId.isNotEmpty() && rawPlayerId.length <= 128) {
                    "Invalid playerId length in JBDB ClaimEdge: ${rawPlayerId.length}"
                }
                val playerId = PlayerId(rawPlayerId)
                val orientation = EdgeOrientation.fromWireCode(r.readByte())
                val row = r.readInt()
                val col = r.readInt()
                require(row in 0..MAX_COORD_BOUND && col in 0..MAX_COORD_BOUND) {
                    "JBDB edge coordinate out of wire bounds: ($row, $col)"
                }
                val nowMs = r.readLong()
                require(nowMs >= 0L) { "Negative nowLogicalMs in JBDB ClaimEdge: $nowMs" }
                DotsAndBoxesCommand.ClaimEdge(
                    playerId = playerId,
                    edge = BoardEdge(orientation, row, col),
                    nowLogicalMs = nowMs
                )
            }
            OP_EXPIRE_TURN_TIMER -> {
                val expectedSeq = r.readLong()
                require(expectedSeq >= 0L) { "Negative expectedTurnSeq in JBDB ExpireTurnTimer: $expectedSeq" }
                val nowMs = r.readLong()
                require(nowMs >= 0L) { "Negative nowLogicalMs in JBDB ExpireTurnTimer: $nowMs" }
                DotsAndBoxesCommand.ExpireTurnTimer(
                    expectedTurnSeq = expectedSeq,
                    nowLogicalMs = nowMs
                )
            }
            else -> throw IllegalArgumentException("Unknown JBDB command opCode: $op")
        }
        require(!r.hasRemaining()) { "Trailing bytes in JBDB payload (${r.remaining()} bytes)" }
        return command
    }
}
