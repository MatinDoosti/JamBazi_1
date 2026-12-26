package com.example.game.daberna

import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class DabernaLanCodecTest {

    @Test
    fun allCommandsRoundTripThroughRawPayloadAndEnvelope() {
        val samples: List<DabernaCommand> = listOf(
            DabernaCommand.DrawNextTile(nowLogicalMs = 12_345L),
            DabernaCommand.MarkCell(cardIndex = 2, row = 1, col = 8, nowLogicalMs = 23_456L),
            DabernaCommand.ClaimPrize(prizeType = DabernaPrizeType.SINGLE_LINE, nowLogicalMs = 34_567L),
            DabernaCommand.ClaimPrize(prizeType = DabernaPrizeType.DOUBLE_LINE, nowLogicalMs = 45_678L),
            DabernaCommand.ClaimPrize(prizeType = DabernaPrizeType.DABERNA, nowLogicalMs = 56_789L),
            DabernaCommand.ToggleAutoDraw(enabled = false, nowLogicalMs = 67_890L),
            DabernaCommand.SelectVariant(
                variant = DabernaVariant.MULTI_CARD_90,
                cardsPerPlayer = 3,
                daubMode = DabernaDaubMode.AUTO,
                nowLogicalMs = 78_901L
            )
        )

        for (cmd in samples) {
            val raw = DabernaWireCodec.encodePayload(cmd)
            assertEquals(cmd, DabernaWireCodec.decodePayload(raw))

            val env = DabernaWireCodec.encodeToEnvelope(cmd)
            assertEquals(cmd, DabernaWireCodec.decodeFromEnvelope(env))
        }
    }

    @Test
    fun corruptedMagicHeaderThrowsCodecException() {
        val bytes = DabernaWireCodec.encodePayload(DabernaCommand.DrawNextTile(100L))
        bytes[0] = (bytes[0].toInt() xor 0xFF).toByte()
        try {
            DabernaWireCodec.decodePayload(bytes)
            fail("Expected PayloadEnvelopeCodecException on corrupted JBDB magic")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }
    }

    @Test
    fun unsupportedSchemaVersionThrowsCodecException() {
        val bytes = DabernaWireCodec.encodePayload(DabernaCommand.DrawNextTile(100L))
        bytes[7] = 99
        try {
            DabernaWireCodec.decodePayload(bytes)
            fail("Expected PayloadEnvelopeCodecException on unsupported schema version")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }
    }

    @Test
    fun invalidMarkCellCoordinatesThrowCodecException() {
        try {
            DabernaWireCodec.encodePayload(DabernaCommand.MarkCell(cardIndex = 0, row = 3, col = 0))
            fail("Expected PayloadEnvelopeCodecException for row=3")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }
    }
}
