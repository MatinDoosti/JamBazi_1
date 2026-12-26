package com.example.game.tajershahr

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * فرمان‌های قطعی ماشین وضعیت بازی «مونوپولی» (`tajer_shahr`).
 */
sealed interface TajerShahrCommand {
    data object RollDice : TajerShahrCommand
    data object BuyProperty : TajerShahrCommand
    data object SkipBuyProperty : TajerShahrCommand
    data object StartAuction : TajerShahrCommand
    data class PlaceAuctionBid(val amount: Int) : TajerShahrCommand
    data object PassAuction : TajerShahrCommand
    data class ProposeTrade(
        val targetPlayerId: String,
        val offeredTileIds: List<Int>,
        val requestedTileIds: List<Int>,
        val offeredCash: Int,
        val requestedCash: Int
    ) : TajerShahrCommand
    data object AcceptTrade : TajerShahrCommand
    data object RejectTrade : TajerShahrCommand
    data object CancelTrade : TajerShahrCommand
    data class BuildHouse(val tileIndex: Int) : TajerShahrCommand
    data class SellHouse(val tileIndex: Int) : TajerShahrCommand
    data class MortgageProperty(val tileIndex: Int) : TajerShahrCommand
    data class UnmortgageProperty(val tileIndex: Int) : TajerShahrCommand
    data object PayJailFine : TajerShahrCommand
    data object UseJailFreeCard : TajerShahrCommand
    data object PayDebt : TajerShahrCommand
    data object DeclareBankruptcy : TajerShahrCommand
    data object EndTurn : TajerShahrCommand
}

/**
 * کدگذار باینری Big-Endian سخت‌گیرانه برای فرمان‌های «مونوپولی» (`JBTS`, schemaVersion=2).
 *
 * قالب: `[4B MAGIC='JBTS'][4B schemaVersion=2][1B tag][optional payload]`
 */
object TajerShahrCommandCodec : GameCommandCodec<TajerShahrCommand> {

    override val gameId: String = TajerShahrConstants.GAME_ID
    const val MAGIC: Int = 0x4A425453 // "JBTS"
    override val schemaVersion: Int = 2

    const val MIN_PAYLOAD_BYTES: Int = 9
    const val MAX_PAYLOAD_BYTES: Int = 512
    private const val MAX_PLAYER_ID_BYTES: Int = 128

    private const val TAG_ROLL_DICE: Byte = 1
    private const val TAG_BUY_PROPERTY: Byte = 2
    private const val TAG_SKIP_BUY_PROPERTY: Byte = 3
    private const val TAG_BUILD_HOUSE: Byte = 4
    private const val TAG_SELL_HOUSE: Byte = 5
    private const val TAG_MORTGAGE_PROPERTY: Byte = 6
    private const val TAG_UNMORTGAGE_PROPERTY: Byte = 7
    private const val TAG_PAY_JAIL_FINE: Byte = 8
    private const val TAG_USE_JAIL_FREE_CARD: Byte = 9
    private const val TAG_PAY_DEBT: Byte = 10
    private const val TAG_DECLARE_BANKRUPTCY: Byte = 11
    private const val TAG_END_TURN: Byte = 12
    private const val TAG_START_AUCTION: Byte = 13
    private const val TAG_PLACE_AUCTION_BID: Byte = 14
    private const val TAG_PASS_AUCTION: Byte = 15
    private const val TAG_PROPOSE_TRADE: Byte = 16
    private const val TAG_ACCEPT_TRADE: Byte = 17
    private const val TAG_REJECT_TRADE: Byte = 18
    private const val TAG_CANCEL_TRADE: Byte = 19

    override fun encodePayload(command: TajerShahrCommand): ByteArray {
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(schemaVersion)

        when (command) {
            TajerShahrCommand.RollDice -> writer.writeByte(TAG_ROLL_DICE)
            TajerShahrCommand.BuyProperty -> writer.writeByte(TAG_BUY_PROPERTY)
            TajerShahrCommand.SkipBuyProperty -> writer.writeByte(TAG_SKIP_BUY_PROPERTY)
            TajerShahrCommand.StartAuction -> writer.writeByte(TAG_START_AUCTION)
            is TajerShahrCommand.PlaceAuctionBid -> {
                validateAuctionBid(command.amount)
                writer.writeByte(TAG_PLACE_AUCTION_BID)
                writer.writeInt(command.amount)
            }
            TajerShahrCommand.PassAuction -> writer.writeByte(TAG_PASS_AUCTION)
            is TajerShahrCommand.ProposeTrade -> {
                validatePlayerId(command.targetPlayerId)
                validateTileList(command.offeredTileIds, "offeredTileIds")
                validateTileList(command.requestedTileIds, "requestedTileIds")
                validateTradeCash(command.offeredCash, "offeredCash")
                validateTradeCash(command.requestedCash, "requestedCash")
                writer.writeByte(TAG_PROPOSE_TRADE)
                writer.writeString(command.targetPlayerId)
                writeTileList(writer, command.offeredTileIds)
                writeTileList(writer, command.requestedTileIds)
                writer.writeInt(command.offeredCash)
                writer.writeInt(command.requestedCash)
            }
            TajerShahrCommand.AcceptTrade -> writer.writeByte(TAG_ACCEPT_TRADE)
            TajerShahrCommand.RejectTrade -> writer.writeByte(TAG_REJECT_TRADE)
            TajerShahrCommand.CancelTrade -> writer.writeByte(TAG_CANCEL_TRADE)
            is TajerShahrCommand.BuildHouse -> {
                validateTileIndex(command.tileIndex)
                writer.writeByte(TAG_BUILD_HOUSE)
                writer.writeInt(command.tileIndex)
            }
            is TajerShahrCommand.SellHouse -> {
                validateTileIndex(command.tileIndex)
                writer.writeByte(TAG_SELL_HOUSE)
                writer.writeInt(command.tileIndex)
            }
            is TajerShahrCommand.MortgageProperty -> {
                validateTileIndex(command.tileIndex)
                writer.writeByte(TAG_MORTGAGE_PROPERTY)
                writer.writeInt(command.tileIndex)
            }
            is TajerShahrCommand.UnmortgageProperty -> {
                validateTileIndex(command.tileIndex)
                writer.writeByte(TAG_UNMORTGAGE_PROPERTY)
                writer.writeInt(command.tileIndex)
            }
            TajerShahrCommand.PayJailFine -> writer.writeByte(TAG_PAY_JAIL_FINE)
            TajerShahrCommand.UseJailFreeCard -> writer.writeByte(TAG_USE_JAIL_FREE_CARD)
            TajerShahrCommand.PayDebt -> writer.writeByte(TAG_PAY_DEBT)
            TajerShahrCommand.DeclareBankruptcy -> writer.writeByte(TAG_DECLARE_BANKRUPTCY)
            TajerShahrCommand.EndTurn -> writer.writeByte(TAG_END_TURN)
        }

        val out = writer.toByteArray()
        if (out.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException("TajerShahr payload too large: ${out.size}")
        }
        return out
    }

    override fun decodePayload(bytes: ByteArray): TajerShahrCommand {
        if (bytes.size < MIN_PAYLOAD_BYTES || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException(
                "Invalid TajerShahr payload size: ${bytes.size} (expected $MIN_PAYLOAD_BYTES..$MAX_PAYLOAD_BYTES)"
            )
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid TajerShahr magic: 0x${magic.toString(16)}")
        }
        val version = reader.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException(
                "Unsupported TajerShahr schema version: $version (expected $schemaVersion)"
            )
        }

        val command = when (val tag = reader.readByte()) {
            TAG_ROLL_DICE -> TajerShahrCommand.RollDice
            TAG_BUY_PROPERTY -> TajerShahrCommand.BuyProperty
            TAG_SKIP_BUY_PROPERTY -> TajerShahrCommand.SkipBuyProperty
            TAG_START_AUCTION -> TajerShahrCommand.StartAuction
            TAG_PLACE_AUCTION_BID -> {
                val amount = reader.readInt()
                validateAuctionBid(amount)
                TajerShahrCommand.PlaceAuctionBid(amount)
            }
            TAG_PASS_AUCTION -> TajerShahrCommand.PassAuction
            TAG_PROPOSE_TRADE -> {
                val targetId = reader.readString()
                validatePlayerId(targetId)
                val offeredTiles = readTileList(reader, "offeredTileIds")
                val requestedTiles = readTileList(reader, "requestedTileIds")
                val offeredCash = reader.readInt()
                validateTradeCash(offeredCash, "offeredCash")
                val requestedCash = reader.readInt()
                validateTradeCash(requestedCash, "requestedCash")
                TajerShahrCommand.ProposeTrade(
                    targetPlayerId = targetId,
                    offeredTileIds = offeredTiles,
                    requestedTileIds = requestedTiles,
                    offeredCash = offeredCash,
                    requestedCash = requestedCash
                )
            }
            TAG_ACCEPT_TRADE -> TajerShahrCommand.AcceptTrade
            TAG_REJECT_TRADE -> TajerShahrCommand.RejectTrade
            TAG_CANCEL_TRADE -> TajerShahrCommand.CancelTrade
            TAG_BUILD_HOUSE -> TajerShahrCommand.BuildHouse(readValidatedTileIndex(reader))
            TAG_SELL_HOUSE -> TajerShahrCommand.SellHouse(readValidatedTileIndex(reader))
            TAG_MORTGAGE_PROPERTY -> TajerShahrCommand.MortgageProperty(readValidatedTileIndex(reader))
            TAG_UNMORTGAGE_PROPERTY -> TajerShahrCommand.UnmortgageProperty(readValidatedTileIndex(reader))
            TAG_PAY_JAIL_FINE -> TajerShahrCommand.PayJailFine
            TAG_USE_JAIL_FREE_CARD -> TajerShahrCommand.UseJailFreeCard
            TAG_PAY_DEBT -> TajerShahrCommand.PayDebt
            TAG_DECLARE_BANKRUPTCY -> TajerShahrCommand.DeclareBankruptcy
            TAG_END_TURN -> TajerShahrCommand.EndTurn
            else -> throw PayloadEnvelopeCodecException("Unknown TajerShahr command tag: $tag")
        }

        if (reader.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Trailing ${reader.remaining()} bytes in TajerShahr command payload"
            )
        }
        return command
    }

    private fun writeTileList(writer: GameBinaryWriter, list: List<Int>) {
        writer.writeByte(list.size.toByte())
        for (tileIndex in list) {
            writer.writeInt(tileIndex)
        }
    }

    private fun readTileList(reader: GameBinaryReader, label: String): List<Int> {
        val count = reader.readByte().toInt() and 0xFF
        if (count > TajerShahrConstants.BOARD_SIZE) {
            throw PayloadEnvelopeCodecException("TajerShahr $label count out of range: $count")
        }
        val result = ArrayList<Int>(count)
        repeat(count) {
            result += readValidatedTileIndex(reader)
        }
        validateTileList(result, label)
        return result
    }

    private fun readValidatedTileIndex(reader: GameBinaryReader): Int {
        val index = reader.readInt()
        validateTileIndex(index)
        return index
    }

    private fun validateTileIndex(tileIndex: Int) {
        if (tileIndex !in 0 until TajerShahrConstants.BOARD_SIZE) {
            throw PayloadEnvelopeCodecException(
                "TajerShahr tileIndex out of range: $tileIndex (expected 0..${TajerShahrConstants.BOARD_SIZE - 1})"
            )
        }
    }

    private fun validateTileList(list: List<Int>, label: String) {
        if (list.size > TajerShahrConstants.BOARD_SIZE) {
            throw PayloadEnvelopeCodecException("TajerShahr $label exceeds board size: ${list.size}")
        }
        if (list.distinct().size != list.size) {
            throw PayloadEnvelopeCodecException("TajerShahr $label contains duplicate tile indices")
        }
        for (idx in list) {
            validateTileIndex(idx)
        }
    }

    private fun validateAuctionBid(amount: Int) {
        if (amount <= 0 || amount > TajerShahrConstants.MAX_AUCTION_BID) {
            throw PayloadEnvelopeCodecException(
                "TajerShahr auction bid out of range: $amount"
            )
        }
    }

    private fun validateTradeCash(amount: Int, label: String) {
        if (amount < 0 || amount > TajerShahrConstants.MAX_TRADE_CASH) {
            throw PayloadEnvelopeCodecException(
                "TajerShahr $label out of range: $amount"
            )
        }
    }

    private fun validatePlayerId(playerId: String) {
        val bytes = playerId.toByteArray(Charsets.UTF_8)
        if (playerId.isBlank() || bytes.size > MAX_PLAYER_ID_BYTES) {
            throw PayloadEnvelopeCodecException(
                "Invalid TajerShahr playerId length: ${bytes.size}"
            )
        }
    }
}

/** Alias matching Phase 64 naming convention. */
typealias TajerShahrWireCodec = TajerShahrCommandCodec
