package com.example.game.football

import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Test

class FootballLanCodecTest {

    @Test
    fun roundTrip_allCommandsAndEnvelope_succeed() {
        val commands = listOf(
            FootballCommand.FlickShot(capIndex = 3, quantizedVx = -4250, quantizedVy = 9180, nowLogicalMs = 12_345L),
            FootballCommand.SelectVariant(FootballVariant.ICE_PITCH),
            FootballCommand.SelectFormation(FootballFormation.ATTACK, FootballTeamColor.GOLD),
            FootballCommand.ClockExpired(nowLogicalMs = 120_000L),
            FootballCommand.Resign(nowLogicalMs = 55_000L)
        )

        for (cmd in commands) {
            val raw = FootballWireCodec.encodePayload(cmd)
            assertEquals("JBFB magic header mismatch", FootballWireCodec.MAGIC, readBigEndianInt(raw))
            val decoded = FootballWireCodec.decodePayload(raw)
            assertEquals(cmd, decoded)

            val env = FootballWireCodec.encodeToEnvelope(cmd)
            val envDecoded = FootballWireCodec.decodeFromEnvelope(env)
            assertEquals(cmd, envDecoded)
        }
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun decode_rejectsWrongMagicHeader() {
        val raw = FootballWireCodec.encodePayload(FootballCommand.Resign(1L))
        raw[0] = 0x00
        FootballWireCodec.decodePayload(raw)
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun decode_rejectsTrailingBytes() {
        val raw = FootballWireCodec.encodePayload(FootballCommand.SelectVariant(FootballVariant.PRO_3_GOALS))
        FootballWireCodec.decodePayload(raw + byteArrayOf(0x01))
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun encode_rejectsOutOfRangeCapIndex() {
        FootballWireCodec.encodePayload(FootballCommand.FlickShot(capIndex = 12, quantizedVx = 500, quantizedVy = -500))
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun encode_rejectsOutOfBoundsQuantizedVelocity() {
        FootballWireCodec.encodePayload(
            FootballCommand.FlickShot(capIndex = 0, quantizedVx = 99_999, quantizedVy = 0)
        )
    }

    private fun readBigEndianInt(bytes: ByteArray): Int =
        ((bytes[0].toInt() and 0xFF) shl 24) or
            ((bytes[1].toInt() and 0xFF) shl 16) or
            ((bytes[2].toInt() and 0xFF) shl 8) or
            (bytes[3].toInt() and 0xFF)
}
