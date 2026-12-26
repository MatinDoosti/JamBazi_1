package com.example.game.chess

import com.example.domain.model.BotDifficulty
import com.example.game.bot.BotPlayerCatalog
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import com.example.session.games.lifecycle.ChessLifecycleDriver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessLanCodecAndSessionTest {

    @Test
    fun jbchCodec_roundTripsAllCommandVariants() {
        val commands: List<ChessCommand> = listOf(
            ChessCommand.MakeMove(
                from = ChessSquare.fromAlgebraic("e2"),
                to = ChessSquare.fromAlgebraic("e4"),
                promotion = null,
                elapsedMs = 1_234L,
                nowLogicalMs = 55_000L
            ),
            ChessCommand.MakeMove(
                from = ChessSquare.fromAlgebraic("a7"),
                to = ChessSquare.fromAlgebraic("a8"),
                promotion = ChessPieceType.QUEEN,
                elapsedMs = 500L,
                nowLogicalMs = 99_999L
            ),
            ChessCommand.Resign(nowLogicalMs = 10_000L),
            ChessCommand.OfferDraw(nowLogicalMs = 12_000L),
            ChessCommand.AcceptDraw(nowLogicalMs = 13_000L),
            ChessCommand.DeclineDraw(nowLogicalMs = 14_000L),
            ChessCommand.SyncClock(whiteRemainingMs = 120_000L, blackRemainingMs = 115_000L, nowLogicalMs = 15_000L),
            ChessCommand.SelectVariant(ChessVariant.CHESS960)
        )

        for (cmd in commands) {
            val bytes = ChessWireCodec.encodePayload(cmd)
            // Verify JBCH ASCII magic header
            assertEquals('J'.code.toByte(), bytes[0])
            assertEquals('B'.code.toByte(), bytes[1])
            assertEquals('C'.code.toByte(), bytes[2])
            assertEquals('H'.code.toByte(), bytes[3])
            assertEquals(cmd, ChessWireCodec.decodePayload(bytes))

            val env = ChessWireCodec.encodeToEnvelope(cmd)
            assertEquals(cmd, ChessWireCodec.decodeFromEnvelope(env))
        }
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun jbchCodec_rejectsCorruptedMagic() {
        val valid = ChessWireCodec.encodePayload(ChessCommand.Resign(1L))
        valid[0] = 'X'.code.toByte()
        ChessWireCodec.decodePayload(valid)
    }

    @Test(expected = PayloadEnvelopeCodecException::class)
    fun jbchCodec_rejectsOutOfRangeSquare() {
        val valid = ChessWireCodec.encodePayload(ChessCommand.MakeMove(0, 1, null, 0L, 1L))
        valid[9] = 64.toByte()
        ChessWireCodec.decodePayload(valid)
    }

    @Test
    fun stateMachine_handlesBlitzClockIncrement_drawAgreement_andUndo() {
        val p1 = GameParticipantSnapshot(PlayerId("p1"), "سفید", 1L, ParticipantStatus.ACTIVE)
        val p2 = GameParticipantSnapshot(PlayerId("p2"), "سیاه", 2L, ParticipantStatus.ACTIVE)
        val sm = ChessStateMachine(
            config = ChessRulesConfig(variant = ChessVariant.BLITZ_3_2),
            initialParticipants = listOf(p1, p2)
        )
        assertEquals(180_000L, sm.state.whiteTimeRemainingMs)

        // Move 1: White e2-e4 (no elapsed deducted on opening move, gets +2s increment)
        val r1 = sm.applyCommandForActor(
            PlayerId("p1"),
            ChessCommand.MakeMove(ChessSquare.fromAlgebraic("e2"), ChessSquare.fromAlgebraic("e4"), elapsedMs = 0L, nowLogicalMs = 100L)
        )
        assertTrue(r1 is GameTransitionOutcome.Applied)
        assertEquals(182_000L, sm.state.whiteTimeRemainingMs)

        // Move 1...: Black e7-e5 spends 5s -> gets +2s increment = 177s
        val r2 = sm.applyCommandForActor(
            PlayerId("p2"),
            ChessCommand.MakeMove(ChessSquare.fromAlgebraic("e7"), ChessSquare.fromAlgebraic("e5"), elapsedMs = 5_000L, nowLogicalMs = 5_100L)
        )
        assertTrue(r2 is GameTransitionOutcome.Applied)
        assertEquals(177_000L, sm.state.blackTimeRemainingMs)

        // Undo 1 move restores White's e4 state cleanly
        assertTrue(sm.undoLastMove(1))
        assertEquals(ChessColor.BLACK, sm.state.activeColor)
        assertEquals(182_000L, sm.state.whiteTimeRemainingMs)

        // Offer and accept draw finishes game with tied rank 1 standings
        assertTrue(sm.applyCommandForActor(PlayerId("p2"), ChessCommand.OfferDraw(6_000L)) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommandForActor(PlayerId("p1"), ChessCommand.AcceptDraw(7_000L)) is GameTransitionOutcome.Applied)
        assertTrue(sm.isMatchFinished)
        assertEquals(ChessEndReason.DRAW_AGREEMENT, sm.state.endReason)
        assertEquals(listOf(1, 1), sm.state.standings.map { it.rank })
    }

    @Test
    fun chessLifecycleDriver_enqueuesBotMoveViaJbchEnvelope() {
        val human = GameParticipantSnapshot(PlayerId("p1"), "علی", 1L, ParticipantStatus.ACTIVE)
        val botInfo = BotPlayerCatalog.catalog.first()
        val bot = GameParticipantSnapshot(botInfo.playerId, botInfo.displayNameFa, 2L, ParticipantStatus.ACTIVE)

        val sm = ChessStateMachine(
            config = ChessRulesConfig(variant = ChessVariant.CLASSIC, firstPlayerColor = ChessColorPreference.BLACK),
            initialParticipants = listOf(human, bot)
        )
        // Bot is White so it moves first!
        assertEquals(botInfo.playerId, sm.state.activePlayerId)

        val coordinator = SessionBotCoordinator().apply {
            setBotDifficulty(BotDifficulty.EASY)
        }
        val driver = ChessLifecycleDriver(coordinator)
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()

        // First call schedules think pause, second call after delay enqueues JBCH move
        driver.drive(
            roomId = RoomId("r-chess"),
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = sm.state,
            isLeaderWithCommittedNoOp = true,
            nowMs = 1_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        driver.drive(
            roomId = RoomId("r-chess"),
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = sm.state,
            isLeaderWithCommittedNoOp = true,
            nowMs = 5_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { _, _, _, _ -> }
        )

        assertEquals(1, enqueued.size)
        val decoded = ChessWireCodec.decodeFromEnvelope(enqueued.first().second)
        assertTrue(decoded is ChessCommand.MakeMove)
        assertNotNull(ChessRulesEngine.findLegalMove(sm.state.board, (decoded as ChessCommand.MakeMove).from, decoded.to, decoded.promotion))
    }
}
