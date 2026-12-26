package com.example.game.trivia

import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Test

class TriviaLanCodecTest {

    @Test
    fun jbtrWireCodecRoundTripsAllCommands() {
        val commands = listOf(
            TriviaCommand.SubmitAnswer(questionIndex = 4, optionIndex = 2, elapsedMs = 3_450L, nowLogicalMs = 99_001L),
            TriviaCommand.SubmitAnswer(questionIndex = 9, optionIndex = -1, elapsedMs = 15_000L, nowLogicalMs = 100_002L),
            TriviaCommand.UseLifeline(lifeline = TriviaLifeline.FIFTY_FIFTY, nowLogicalMs = 12_345L),
            TriviaCommand.UseLifeline(lifeline = TriviaLifeline.EXTRA_TIME, nowLogicalMs = 12_346L),
            TriviaCommand.UseLifeline(lifeline = TriviaLifeline.SKIP_SWAP, nowLogicalMs = 12_347L),
            TriviaCommand.PickCategory(category = TriviaCategory.SCIENCE_TECH, nowLogicalMs = 55_000L),
            TriviaCommand.AdvanceRound(nowLogicalMs = 66_000L),
            TriviaCommand.SelectVariant(variant = TriviaVariant.SPEED_BLITZ, nowLogicalMs = 77_000L),
            TriviaCommand.TimeoutRound(questionIndex = 7, nowLogicalMs = 88_000L)
        )

        for (cmd in commands) {
            val encoded = TriviaWireCodec.encodePayload(cmd)
            // Verify JBTR magic header
            assertEquals('J'.code.toByte(), encoded[0])
            assertEquals('B'.code.toByte(), encoded[1])
            assertEquals('T'.code.toByte(), encoded[2])
            assertEquals('R'.code.toByte(), encoded[3])

            val decoded = TriviaWireCodec.decodePayload(encoded)
            assertEquals(cmd, decoded)

            val envelope = TriviaWireCodec.encodeToEnvelope(cmd)
            assertEquals(cmd, TriviaWireCodec.decodeFromEnvelope(envelope))
        }
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun rejectsCorruptedMagicHeader() {
        val bytes = TriviaWireCodec.encodePayload(TriviaCommand.AdvanceRound(100L))
        bytes[0] = 'X'.code.toByte()
        TriviaWireCodec.decodePayload(bytes)
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun rejectsOutOfRangeOptionIndex() {
        TriviaWireCodec.encodePayload(TriviaCommand.SubmitAnswer(0, 4, 1000L, 10L))
    }
}
