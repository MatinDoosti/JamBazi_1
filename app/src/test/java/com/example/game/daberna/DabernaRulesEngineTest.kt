package com.example.game.daberna

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DabernaRulesEngineTest {

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    @Test
    fun manualMarkRejectsUndrawnAndAcceptsDrawnNumber() {
        val ps = participants(2)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.CLASSIC_90,
                daubMode = DabernaDaubMode.MANUAL
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )
        val p1 = sm.state.players.first()
        val card = p1.cards.first()
        val targetNum = card.allNumbers.first()
        val (r, c) = requireNotNull(card.positionOf(targetNum))

        // Before drawing, marking must fail
        val rejected = sm.applyCommandForActor(p1.playerId, DabernaCommand.MarkCell(0, r, c))
        assertTrue(rejected is GameTransitionOutcome.Rejected)

        // Draw tiles until targetNum is drawn
        var safety = 0
        while (targetNum !in sm.state.drawnSet && safety < 95) {
            safety++
            sm.applyCommandForActor(p1.playerId, DabernaCommand.DrawNextTile(nowLogicalMs = safety.toLong()))
        }
        assertTrue(targetNum in sm.state.drawnSet)

        // Now mark succeeds
        val applied = sm.applyCommandForActor(p1.playerId, DabernaCommand.MarkCell(0, r, c))
        assertTrue(applied is GameTransitionOutcome.Applied)
        assertTrue(targetNum in sm.state.players.first().markedSetFor(0))
    }

    @Test
    fun autoDaubAwardsSingleDoubleAndDabernaAndFinishesMatch() {
        val ps = participants(2)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.FAST_60,
                daubMode = DabernaDaubMode.AUTO
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(9, 8, 7, 6, 5, 4, 3, 2)
        )
        val p1Id = ps[0].playerId
        var singleClaimed = false
        var doubleClaimed = false
        var dabernaClaimed = false

        var ticks = 0
        while (sm.state.phase != DabernaPhase.MATCH_FINISHED && ticks < 65) {
            ticks++
            sm.applyCommandForActor(p1Id, DabernaCommand.DrawNextTile(nowLogicalMs = ticks.toLong()))
            val p1 = requireNotNull(sm.state.playerState(p1Id))
            val drawn = sm.state.drawnSet

            if (!singleClaimed && p1.canClaimPrize(DabernaPrizeType.SINGLE_LINE, drawn)) {
                val res = sm.applyCommandForActor(p1Id, DabernaCommand.ClaimPrize(DabernaPrizeType.SINGLE_LINE))
                assertTrue(res is GameTransitionOutcome.Applied)
                singleClaimed = true
            }
            if (!doubleClaimed && p1.canClaimPrize(DabernaPrizeType.DOUBLE_LINE, drawn)) {
                val res = sm.applyCommandForActor(p1Id, DabernaCommand.ClaimPrize(DabernaPrizeType.DOUBLE_LINE))
                assertTrue(res is GameTransitionOutcome.Applied)
                doubleClaimed = true
            }
            if (!dabernaClaimed && p1.canClaimPrize(DabernaPrizeType.DABERNA, drawn)) {
                val res = sm.applyCommandForActor(p1Id, DabernaCommand.ClaimPrize(DabernaPrizeType.DABERNA))
                assertTrue(res is GameTransitionOutcome.Applied)
                dabernaClaimed = true
            }
        }

        assertTrue(singleClaimed)
        assertTrue(doubleClaimed)
        assertTrue(dabernaClaimed)
        assertEquals(DabernaPhase.MATCH_FINISHED, sm.state.phase)
        assertEquals(p1Id, sm.state.winnerPlayerId)
        assertEquals(8, sm.state.playerState(p1Id)?.score)
        assertEquals(1, sm.state.standings.first().rank)
        assertEquals(p1Id, sm.state.standings.first().playerId)
        assertEquals(8, sm.state.standings.first().totalScore)
    }

    @Test
    fun falseClaimIncrementsPenaltyCountWithoutAwardingPrize() {
        val ps = participants(2)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(),
            initialParticipants = ps,
            matchSeed = byteArrayOf(5, 5, 5, 5, 1, 1, 1, 1)
        )
        val p1Id = ps[0].playerId
        val res = sm.applyCommandForActor(p1Id, DabernaCommand.ClaimPrize(DabernaPrizeType.SINGLE_LINE))
        assertTrue(res is GameTransitionOutcome.Rejected)
        assertEquals(1, sm.state.playerState(p1Id)?.falseClaimCount)
        assertFalse(sm.state.isPrizeAwarded(DabernaPrizeType.SINGLE_LINE))
        assertNotNull(sm.state.lastClaimFeedback)
        assertFalse(sm.state.lastClaimFeedback!!.accepted)
    }

    @Test
    fun partyCallerModeHasEmptyDigitalPlayersAndFull90TileBag() {
        val ps = participants(1)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(
                variant = DabernaVariant.CLASSIC_90,
                partyCallerMode = true,
                autoDrawEnabled = false
            ),
            initialParticipants = ps,
            matchSeed = byteArrayOf(11, 22, 33, 44, 55, 66, 77, 88)
        )
        assertTrue(sm.state.players.isEmpty())
        assertEquals(90, sm.state.remainingTilesCount)
        assertEquals(DabernaPhase.WAITING_DRAW, sm.state.phase)

        sm.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(nowLogicalMs = 1L))
        assertEquals(89, sm.state.remainingTilesCount)
        assertEquals(1, sm.state.drawnNumbers.size)
        assertNotNull(sm.state.currentTile)
        assertEquals(DabernaPhase.PLAYING, sm.state.phase)
    }

    @Test
    fun botAiRespectsPauseFlagAndFindsValidManualMarks() {
        val ps = participants(2)
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(daubMode = DabernaDaubMode.MANUAL),
            initialParticipants = ps,
            matchSeed = byteArrayOf(3, 1, 4, 1, 5, 9, 2, 6)
        )
        val botId = ps[1].playerId
        val botCard = sm.state.playerState(botId)!!.cards.first()
        val firstNum = botCard.allNumbers.first()

        var guard = 0
        while (firstNum !in sm.state.drawnSet && guard < 95) {
            guard++
            sm.applyCommandForActor(botId, DabernaCommand.DrawNextTile(nowLogicalMs = guard.toLong()))
        }

        // Paused -> null
        assertNull(
            DabernaBotAi.chooseNextAction(
                state = sm.state,
                botPlayerId = botId,
                difficulty = BotDifficulty.HARD,
                isPaused = true,
                rng = Random(7)
            )
        )
        // Active -> returns MarkCell or ClaimPrize
        val chosen = DabernaBotAi.chooseNextAction(
            state = sm.state,
            botPlayerId = botId,
            difficulty = BotDifficulty.HARD,
            isPaused = false,
            rng = Random(7)
        )
        assertNotNull(chosen)
    }

    @Test
    fun deterministicSnapshotsMatchForSameSeedAndCommands() {
        val seed = byteArrayOf(42, 42, 42, 42, 99, 99, 99, 99)
        val ps = participants(3)
        val sm1 = DabernaStateMachine(DabernaRulesConfig(daubMode = DabernaDaubMode.AUTO), ps, seed)
        val sm2 = DabernaStateMachine(DabernaRulesConfig(daubMode = DabernaDaubMode.AUTO), ps, seed)

        repeat(15) { i ->
            sm1.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(i.toLong()))
            sm2.applyCommandForActor(ps[0].playerId, DabernaCommand.DrawNextTile(i.toLong()))
        }
        assertEquals(sm1.toDeterministicSnapshotString(), sm2.toDeterministicSnapshotString())
    }
}
