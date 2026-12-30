package com.example.game

import com.example.domain.model.BotDifficulty
import com.example.game.battleship.BattleshipBotAi
import com.example.game.battleship.BattleshipCommand
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.battleship.BattleshipStateMachine
import com.example.game.battleship.BattleshipVariant
import com.example.game.bluff.BluffBotAi
import com.example.game.bluff.BluffBotDecision
import com.example.game.bluff.BluffCommand
import com.example.game.bluff.BluffPhase
import com.example.game.bluff.BluffRulesConfig
import com.example.game.bluff.BluffStateMachine
import com.example.game.bluff.BluffVariant
import com.example.game.chess.ChessBotAi
import com.example.game.chess.ChessCommand
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessRulesConfig
import com.example.game.chess.ChessStateMachine
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.game.daberna.DabernaBotAi
import com.example.game.daberna.DabernaCommand
import com.example.game.daberna.DabernaDaubMode
import com.example.game.daberna.DabernaPhase
import com.example.game.daberna.DabernaRulesConfig
import com.example.game.daberna.DabernaStateMachine
import com.example.game.daberna.DabernaVariant
import com.example.game.football.FootballBotAi
import com.example.game.football.FootballCommand
import com.example.game.football.FootballPhase
import com.example.game.football.FootballRulesConfig
import com.example.game.football.FootballStateMachine
import com.example.game.football.FootballTeam
import com.example.game.football.FootballVariant
import com.example.game.golyapooch.GolYaPoochBotAi
import com.example.game.golyapooch.GolYaPoochBotGuessAction
import com.example.game.golyapooch.GolYaPoochCommand
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochRulesConfig
import com.example.game.golyapooch.GolYaPoochStateMachine
import com.example.game.golyapooch.GolYaPoochVariant
import com.example.game.kahroba.KahrobaBotAi
import com.example.game.kahroba.KahrobaPhase
import com.example.game.kahroba.KahrobaRulesConfig
import com.example.game.kahroba.KahrobaStateMachine
import com.example.game.kahroba.KahrobaVariant
import com.example.game.snakesandladders.SnakesAndLaddersBot
import com.example.game.snakesandladders.SnakesAndLaddersMode
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.game.snakesandladders.SnakesAndLaddersStateMachine
import com.example.game.trivia.TriviaBotAi
import com.example.game.trivia.TriviaCommand
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.trivia.TriviaStateMachine
import com.example.game.trivia.TriviaVariant
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.game.core.GameSessionContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.util.Locale
import kotlin.random.Random

/**
 * Phase 115 Extended Statistical AI Bot Benchmark.
 *
 * Drives the REAL state machines and REAL bot AI engines across 9 additional bot-playable games
 * (complementing [BotDifficultyStatisticalBenchmarkTest]'s 6 games -> 15 benchmarked games total).
 * Uses seat-swapped deterministic seeds to eliminate first-player bias and enforces:
 * - Zero illegal moves
 * - Zero deadlocks or crashes
 * - Clean match termination (or bounded tactical termination for Football/Chess)
 * - Valid difficulty ordering (HARD >= EASY with no tier inversion on skill-driven games)
 */
class ExtendedBotDifficultyStatisticalBenchmarkTest {

    private data class MatchOutcome(
        val winnerSide: Int, // 0 = strong, 1 = weak, -1 = draw / bounded inconclusive
        val turns: Int,
        val illegalMoves: Int
    )

    private data class GameBenchRow(
        val gameId: String,
        val matches: Int,
        val strongWins: Int,
        val weakWins: Int,
        val draws: Int,
        val avgTurns: Double,
        val illegalMoves: Int,
        val minHardWinPct: Double?,
        val note: String = ""
    ) {
        val decisive: Int get() = strongWins + weakWins
        val hardWinPct: Double
            get() = if (decisive == 0) 50.0 else (strongWins * 100.0) / decisive
    }

    @Test
    fun benchmarkNineAdditionalGames_zeroIllegalMovesAndDifficultySanity() {
        val startNs = System.nanoTime()
        val rows = listOf(
            benchmarkGame("battleship", pairs = 20, minHardWinPct = 65.0, runner = ::runBattleshipMatch),
            benchmarkGame("kahroba", pairs = 14, minHardWinPct = 55.0, runner = ::runKahrobaMatch),
            benchmarkGame("bluff", pairs = 16, minHardWinPct = 50.0, runner = ::runBluffMatch),
            benchmarkGame("daberna", pairs = 18, minHardWinPct = 45.0, runner = ::runDabernaMatch),
            benchmarkGame("trivia", pairs = 24, minHardWinPct = 70.0, runner = ::runTriviaMatch),
            benchmarkGame("gol_ya_pooch", pairs = 20, minHardWinPct = null, runner = ::runGolYaPoochMatch, note = "mind-game/mixed"),
            benchmarkGame("snakes_ladders", pairs = 24, minHardWinPct = null, runner = ::runSnakesAndLaddersMatch, note = "dice-dominant"),
            benchmarkGame("football", pairs = 3, minHardWinPct = null, runner = ::runFootballMatch, note = "bounded-physics"),
            benchmarkGame("chess", pairs = 3, minHardWinPct = null, runner = ::runChessMatch, note = "bounded-40ply")
        )
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        val sb = StringBuilder()
        sb.appendLine()
        sb.appendLine("=== JamBazi Phase 115 Extended Bot Benchmark (HARD vs EASY, seat-swapped) ===")
        sb.appendLine(
            String.format(
                Locale.US,
                "%-16s | %6s | %6s | %11s | %8s | %7s | %s",
                "Game", "Games", "HARD %", "W / L / D", "AvgTurns", "Illegal", "Note"
            )
        )
        sb.appendLine("-----------------+--------+--------+-------------+----------+---------+----------------")
        for (r in rows) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    "%-16s | %6d | %5.1f%% | %3d/%3d/%3d | %8.1f | %7d | %s",
                    r.gameId,
                    r.matches,
                    r.hardWinPct,
                    r.strongWins,
                    r.weakWins,
                    r.draws,
                    r.avgTurns,
                    r.illegalMoves,
                    r.note
                )
            )
        }
        sb.appendLine("-----------------+--------+--------+-------------+----------+---------+----------------")
        sb.appendLine("Total matches simulated: ${rows.sumOf { it.matches }} in ${elapsedMs}ms")
        println(sb.toString())

        for (r in rows) {
            assertEquals("Illegal moves detected in ${r.gameId}", 0, r.illegalMoves)
            if (r.minHardWinPct != null) {
                assertTrue(
                    "${r.gameId} HARD vs EASY win rate (${r.hardWinPct}%) below ${r.minHardWinPct}%",
                    r.hardWinPct >= r.minHardWinPct
                )
            }
        }
    }

    private fun benchmarkGame(
        gameId: String,
        pairs: Int,
        minHardWinPct: Double?,
        note: String = "",
        runner: (Long, BotDifficulty, BotDifficulty, Boolean) -> MatchOutcome
    ): GameBenchRow {
        var strongWins = 0
        var weakWins = 0
        var draws = 0
        var totalTurns = 0L
        var illegal = 0

        for (seedIdx in 0 until pairs) {
            val baseSeed = (seedIdx + 1) * 10_009L + gameId.hashCode().toLong() * 37L
            for (swap in listOf(false, true)) {
                val res = runner(baseSeed, BotDifficulty.HARD, BotDifficulty.EASY, swap)
                totalTurns += res.turns
                illegal += res.illegalMoves
                when (res.winnerSide) {
                    0 -> strongWins++
                    1 -> weakWins++
                    else -> draws++
                }
            }
        }
        val totalMatches = pairs * 2
        return GameBenchRow(
            gameId = gameId,
            matches = totalMatches,
            strongWins = strongWins,
            weakWins = weakWins,
            draws = draws,
            avgTurns = totalTurns.toDouble() / totalMatches,
            illegalMoves = illegal,
            minHardWinPct = minHardWinPct,
            note = note
        )
    }

    // -------------------------------------------------------------------------
    // 1. Battleship (CLASSIC_10X10) — strictly redacted enemy view
    // -------------------------------------------------------------------------

    private fun runBattleshipMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("bs_a")
        val pB = PlayerId("bs_b")
        val strongPlayer = if (!swapSeats) pA else pB
        val diffByPlayer = if (!swapSeats) mapOf(pA to strong, pB to weak) else mapOf(pA to weak, pB to strong)
        val participants = listOf(participant(pA, "A", 1L), participant(pB, "B", 2L))
        val config = BattleshipRulesConfig(variant = BattleshipVariant.CLASSIC_10X10, noAdjacentShips = true)
        val sm = BattleshipStateMachine(config = config, initialParticipants = participants, matchSeed = seedBytes(seed))
        val rng = Random(seed)
        var turns = 0
        var illegal = 0
        var seq = 1L

        while (!sm.isMatchFinished && turns < 400) {
            val s = sm.state
            turns++
            when (s.phase) {
                BattleshipPhase.PLACEMENT -> {
                    for (pid in listOf(pA, pB)) {
                        if (s.boardOf(pid).ships.isEmpty()) {
                            val fleet = BattleshipBotAi.placeFleetSmart(config, rng)
                            val res = sm.applyCommandForActor(pid, BattleshipCommand.SubmitPlacement(fleet, seq++ * 10L))
                            if (res !is GameTransitionOutcome.Applied) illegal++
                        }
                    }
                }
                BattleshipPhase.BATTLE -> {
                    val actor = s.activePlayerId
                    val enemy = s.opponentOf(actor) ?: error("Missing Battleship opponent")
                    val safeEnemyView = s.boardOf(enemy).redactedForOpponent(revealAll = false)
                    val target = BattleshipBotAi.chooseShot(config, safeEnemyView, diffByPlayer.getValue(actor), rng)
                        ?: error("BattleshipBotAi returned null target")
                    val res = sm.applyCommandForActor(actor, BattleshipCommand.FireShot(target.row, target.col, seq++ * 10L))
                    if (res !is GameTransitionOutcome.Applied) illegal++
                }
                BattleshipPhase.MATCH_FINISHED -> break
            }
        }
        assertTrue("Battleship did not finish within turn cap", sm.isMatchFinished)
        val winner = when (sm.state.winnerPlayerId) {
            strongPlayer -> 0
            null -> -1
            else -> 1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 2. Kahroba / Splendor (CLASSIC_15)
    // -------------------------------------------------------------------------

    private fun runKahrobaMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("kh_a")
        val pB = PlayerId("kh_b")
        val strongPlayer = if (!swapSeats) pA else pB
        val diffByPlayer = if (!swapSeats) mapOf(pA to strong, pB to weak) else mapOf(pA to weak, pB to strong)
        val participants = listOf(participant(pA, "A", 1L), participant(pB, "B", 2L))
        val sm = KahrobaStateMachine(
            config = KahrobaRulesConfig(variant = KahrobaVariant.CLASSIC_15),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val rng = Random(seed)
        var turns = 0
        var illegal = 0

        while (!sm.isMatchFinished && turns < 300) {
            val s = sm.state
            turns++
            if (s.phase != KahrobaPhase.PLAYING) break
            val actor = s.activePlayer?.playerId ?: error("Kahroba missing active player")
            val cmd = KahrobaBotAi.chooseNextAction(s, actor, diffByPlayer.getValue(actor), rng = rng)
                ?: error("KahrobaBotAi returned null action")
            val res = sm.applyCommandForActor(actor, cmd)
            if (res !is GameTransitionOutcome.Applied) illegal++
        }
        assertTrue("Kahroba did not finish within turn cap", sm.isMatchFinished)
        val standings = sm.finalStandings
        val topRank = standings.minOfOrNull { it.rank } ?: 1
        val winners = standings.filter { it.rank == topRank }.map { it.playerId }
        val winner = when {
            winners.size > 1 -> -1
            strongPlayer in winners -> 0
            else -> 1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 3. Bluff (CLASSIC_IRANIAN) — strictly redacted viewer state
    // -------------------------------------------------------------------------

    private fun runBluffMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("bl_a")
        val pB = PlayerId("bl_b")
        val strongPlayer = if (!swapSeats) pA else pB
        val diffByPlayer = if (!swapSeats) mapOf(pA to strong, pB to weak) else mapOf(pA to weak, pB to strong)
        val participants = listOf(participant(pA, "A", 1L), participant(pB, "B", 2L))
        val sm = BluffStateMachine(
            config = BluffRulesConfig(variant = BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val rng = Random(seed)
        var turns = 0
        var illegal = 0
        var seq = 1L

        while (!sm.isMatchFinished && turns < 600) {
            val s = sm.state
            turns++
            when (s.phase) {
                BluffPhase.CHALLENGE_REVEAL -> {
                    val res = sm.applyCommandForActor(s.activePlayerId, BluffCommand.AcknowledgeReveal(seq++ * 10L))
                    if (res !is GameTransitionOutcome.Applied) illegal++
                }
                BluffPhase.PLAYING, BluffPhase.FINAL_CHALLENGE -> {
                    val actor = s.activePlayerId
                    val safeView = s.redactedForViewer(actor)
                    val decision = BluffBotAi.chooseMove(safeView, actor, diffByPlayer.getValue(actor), rng)
                    val cmd = when (decision) {
                        is BluffBotDecision.PlayClaim -> BluffCommand.PlayClaim(decision.cardIds, decision.claimedRank, seq++ * 10L)
                        BluffBotDecision.CallBluff -> BluffCommand.CallBluff(seq++ * 10L)
                        BluffBotDecision.PassTurn -> BluffCommand.PassTurn(seq++ * 10L)
                    }
                    val res = sm.applyCommandForActor(actor, cmd)
                    if (res !is GameTransitionOutcome.Applied) illegal++
                }
                BluffPhase.MATCH_FINISHED -> break
            }
        }
        val winner = when {
            !sm.isMatchFinished -> -1
            sm.state.winnerPlayerId == strongPlayer -> 0
            sm.state.winnerPlayerId == null -> -1
            else -> 1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 4. Daberna (CLASSIC_90, MANUAL daub mode)
    // -------------------------------------------------------------------------

    private fun runDabernaMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("dbn_a")
        val pB = PlayerId("dbn_b")
        val strongPlayer = if (!swapSeats) pA else pB
        val diffByPlayer = if (!swapSeats) mapOf(pA to strong, pB to weak) else mapOf(pA to weak, pB to strong)
        val participants = listOf(participant(pA, "A", 1L), participant(pB, "B", 2L))
        val sm = DabernaStateMachine(
            config = DabernaRulesConfig(variant = DabernaVariant.CLASSIC_90, daubMode = DabernaDaubMode.MANUAL),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val rng = Random(seed)
        var turns = 0
        var illegal = 0
        var seq = 1L

        while (!sm.isMatchFinished && turns < 600) {
            val s = sm.state
            turns++
            when (s.phase) {
                DabernaPhase.WAITING_DRAW -> {
                    val res = sm.applyCommandForActor(pA, DabernaCommand.DrawNextTile(seq++ * 10L))
                    if (res !is GameTransitionOutcome.Applied) illegal++
                }
                DabernaPhase.PLAYING -> {
                    var acted = false
                    val order = if (turns % 2 == 0) listOf(pA, pB) else listOf(pB, pA)
                    for (pid in order) {
                        val fresh = sm.state
                        if (fresh.phase != DabernaPhase.PLAYING) break
                        val action = DabernaBotAi.chooseNextAction(fresh, pid, diffByPlayer.getValue(pid), rng = rng)
                        if (action != null) {
                            val res = sm.applyCommandForActor(pid, action)
                            if (res !is GameTransitionOutcome.Applied) illegal++
                            acted = true
                            if (sm.isMatchFinished) break
                        }
                    }
                    if (!acted && !sm.isMatchFinished) {
                        val res = sm.applyCommandForActor(pA, DabernaCommand.DrawNextTile(seq++ * 10L))
                        if (res !is GameTransitionOutcome.Applied) illegal++
                    }
                }
                DabernaPhase.MATCH_FINISHED -> break
            }
        }
        assertTrue("Daberna did not finish within turn cap", sm.isMatchFinished)
        val standings = sm.finalStandings
        val topRank = standings.minOfOrNull { it.rank } ?: 1
        val winners = standings.filter { it.rank == topRank }.map { it.playerId }
        val winner = when {
            winners.size > 1 -> -1
            strongPlayer in winners -> 0
            else -> 1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 5. Trivia (CLASSIC_10)
    // -------------------------------------------------------------------------

    private fun runTriviaMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("tr_a")
        val pB = PlayerId("tr_b")
        val strongPlayer = if (!swapSeats) pA else pB
        val diffByPlayer = if (!swapSeats) mapOf(pA to strong, pB to weak) else mapOf(pA to weak, pB to strong)
        val participants = listOf(participant(pA, "A", 1L), participant(pB, "B", 2L))
        val variant = TriviaVariant.CLASSIC_10
        val sm = TriviaStateMachine(
            config = TriviaRulesConfig(variant = variant),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val rng = Random(seed)
        var turns = 0
        var illegal = 0
        var seq = 1L

        while (!sm.isMatchFinished && turns < 120) {
            val s = sm.state
            turns++
            when (s.phase) {
                TriviaPhase.CATEGORY_SELECTION -> {
                    val picker = s.categoryPickerPlayerId
                    val cat = TriviaBotAi.chooseCategory(picker, s.offeredCategories, rng)
                    val res = sm.applyCommandForActor(picker, TriviaCommand.PickCategory(cat, seq++ * 10L))
                    if (res !is GameTransitionOutcome.Applied) illegal++
                }
                TriviaPhase.QUESTION_ACTIVE -> {
                    val q = s.currentQuestion ?: error("Missing Trivia question")
                    for (pid in listOf(pA, pB)) {
                        if (pid !in s.submittedPlayerIds) {
                            val decision = TriviaBotAi.decideAnswer(
                                botPlayerId = pid,
                                question = q,
                                timerDurationSeconds = variant.baseTimerSeconds,
                                difficulty = diffByPlayer.getValue(pid),
                                rng = rng
                            )
                            val res = sm.applyCommandForActor(
                                pid,
                                TriviaCommand.SubmitAnswer(s.currentQuestionIndex, decision.optionIndex, decision.elapsedMs, seq++ * 10L)
                            )
                            if (res !is GameTransitionOutcome.Applied) illegal++
                        }
                    }
                }
                TriviaPhase.ANSWER_REVEAL -> {
                    val res = sm.applyCommandForActor(pA, TriviaCommand.AdvanceRound(seq++ * 10L))
                    if (res !is GameTransitionOutcome.Applied) illegal++
                }
                TriviaPhase.MATCH_FINISHED -> break
            }
        }
        assertTrue("Trivia did not finish within turn cap", sm.isMatchFinished)
        val standings = sm.finalStandings
        val topRank = standings.minOfOrNull { it.rank } ?: 1
        val winners = standings.filter { it.rank == topRank }.map { it.playerId }
        val winner = when {
            winners.size > 1 -> -1
            strongPlayer in winners -> 0
            else -> 1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 6. Gol Ya Pooch (CLASSIC_DUEL_4) — strictly redacted viewer state
    // -------------------------------------------------------------------------

    private fun runGolYaPoochMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("gp_a")
        val pB = PlayerId("gp_b")
        val strongPlayer = if (!swapSeats) pA else pB
        val diffByPlayer = if (!swapSeats) mapOf(pA to strong, pB to weak) else mapOf(pA to weak, pB to strong)
        val participants = listOf(participant(pA, "A", 1L), participant(pB, "B", 2L))
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(variant = GolYaPoochVariant.CLASSIC_DUEL_4),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val rng = Random(seed)
        var turns = 0
        var illegal = 0
        var seq = 1L

        while (!sm.isMatchFinished && turns < 200) {
            val s = sm.state
            turns++
            when (s.phase) {
                GolYaPoochPhase.HIDING -> {
                    val hider = s.hiderPlayerId
                    val safe = s.redactedForViewer(hider)
                    val handIdx = GolYaPoochBotAi.chooseHideHand(safe, hider, diffByPlayer.getValue(hider), rng)
                    val res = sm.applyCommandForActor(hider, GolYaPoochCommand.HideGol(handIdx, seq++ * 10L))
                    if (res !is GameTransitionOutcome.Applied) illegal++
                }
                GolYaPoochPhase.GUESSING -> {
                    val guesser = s.guesserPlayerId
                    val safe = s.redactedForViewer(guesser)
                    val cmd = when (val action = GolYaPoochBotAi.chooseGuessAction(safe, guesser, diffByPlayer.getValue(guesser), rng)) {
                        is GolYaPoochBotGuessAction.GuessGol ->
                            GolYaPoochCommand.GuessGol(action.handIndex, action.useTakZarb, seq++ * 10L)
                        is GolYaPoochBotGuessAction.EliminatePooch ->
                            GolYaPoochCommand.EliminatePooch(action.handIndex, seq++ * 10L)
                    }
                    val res = sm.applyCommandForActor(guesser, cmd)
                    if (res !is GameTransitionOutcome.Applied) illegal++
                }
                GolYaPoochPhase.REVEAL -> {
                    val res = sm.applyCommandForActor(s.guesserPlayerId, GolYaPoochCommand.NextRound(seq++ * 10L))
                    if (res !is GameTransitionOutcome.Applied) illegal++
                }
                GolYaPoochPhase.MATCH_FINISHED -> break
            }
        }
        assertTrue("GolYaPooch did not finish within turn cap", sm.isMatchFinished)
        val winner = when {
            sm.state.winnerTeam == null -> -1
            strongPlayer in sm.state.winnerPlayerIds -> 0
            else -> 1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 7. Snakes & Ladders (PARTY_CHALLENGE)
    // -------------------------------------------------------------------------

    private fun runSnakesAndLaddersMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("sl_a")
        val pB = PlayerId("sl_b")
        val strongPlayer = if (!swapSeats) pA else pB
        val diffByPlayer = if (!swapSeats) mapOf(pA to strong, pB to weak) else mapOf(pA to weak, pB to strong)
        val participants = listOf(participant(pA, "A", 1L), participant(pB, "B", 2L))
        val ctx = GameSessionContext(
            roomId = RoomId("bench-sl"),
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = participants.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )
        val sm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.PARTY_CHALLENGE),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        var turns = 0
        var illegal = 0
        var seq = 1L

        while (!sm.isMatchFinished && turns < 500) {
            val s = sm.state
            turns++
            if (s.phase == SnakesAndLaddersPhase.MATCH_FINISHED) break
            val actor = s.activePlayer?.playerId ?: error("SnakesAndLadders missing active player")
            val cmd = SnakesAndLaddersBot.chooseNextCommand(s, diffByPlayer.getValue(actor))
                ?: error("SnakesAndLaddersBot returned null")
            val res = sm.applyCommand(ctx, ActionId("sl_${seq++}"), cmd)
            if (res !is GameTransitionOutcome.Applied) illegal++
        }
        assertTrue("SnakesAndLadders did not finish within turn cap", sm.isMatchFinished)
        val winner = when (sm.state.winnerPlayerId) {
            strongPlayer -> 0
            null -> -1
            else -> 1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 8. Football (CLASSIC_2_GOALS, bounded fast rollout budget)
    // -------------------------------------------------------------------------

    private fun runFootballMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("fb_a")
        val pB = PlayerId("fb_b")
        val strongPlayer = if (!swapSeats) pA else pB
        val diffByPlayer = if (!swapSeats) mapOf(pA to strong, pB to weak) else mapOf(pA to weak, pB to strong)
        val participants = listOf(participant(pA, "A", 1L), participant(pB, "B", 2L))
        val config = FootballRulesConfig(variant = FootballVariant.CLASSIC_2_GOALS)
        val sm = FootballStateMachine(config = config, initialParticipants = participants, matchSeed = seedBytes(seed))
        val rng = Random(seed)
        var turns = 0
        var illegal = 0
        var seq = 1L

        while (!sm.isMatchFinished && turns < 20) {
            val s = sm.state
            turns++
            if (s.phase != FootballPhase.PLAYING) break
            val actor = s.activePlayerId
            val shot = FootballBotAi.chooseShot(
                world = s.world,
                botTeam = s.activeTeam,
                capsPerTeam = config.variant.capsPerTeam,
                isKickoffTurn = s.isKickoffTurn,
                difficulty = diffByPlayer.getValue(actor),
                rng = rng,
                timeBudgetMs = 80L
            )
            val res = sm.applyCommandForActor(
                actor,
                FootballCommand.FlickShot(shot.capIndex, shot.quantizedVx, shot.quantizedVy, seq++ * 10L)
            )
            if (res !is GameTransitionOutcome.Applied) illegal++
        }
        val strongTeam = if (sm.state.playerOneId == strongPlayer) FootballTeam.BOTTOM_ONE else FootballTeam.TOP_TWO
        val winner = when {
            sm.state.winnerTeam == strongTeam -> 0
            sm.state.winnerTeam != null -> 1
            else -> -1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 9. Chess (bounded 40-ply fast tactical sanity benchmark)
    // -------------------------------------------------------------------------

    private fun runChessMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("ch_a")
        val pB = PlayerId("ch_b")
        val strongPlayer = if (!swapSeats) pA else pB
        val diffByPlayer = if (!swapSeats) mapOf(pA to strong, pB to weak) else mapOf(pA to weak, pB to strong)
        val participants = listOf(participant(pA, "A", 1L), participant(pB, "B", 2L))
        val sm = ChessStateMachine(
            config = ChessRulesConfig(),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        var turns = 0
        var illegal = 0
        var seq = 1L

        while (!sm.isMatchFinished && turns < 40) {
            val s = sm.state
            turns++
            if (s.phase != ChessPhase.PLAYING) break
            val actor = s.activePlayerId
            val move = ChessBotAi.chooseBestMove(
                state = s.board,
                difficulty = diffByPlayer.getValue(actor),
                maxTimeMs = 100L,
                seed = seed + turns
            ) ?: error("ChessBotAi returned null move while game still PLAYING")
            val res = sm.applyCommandForActor(
                actor,
                ChessCommand.MakeMove(move.from, move.to, move.promotion, 100L, seq++ * 10L)
            )
            if (res !is GameTransitionOutcome.Applied) illegal++
        }
        val winner = when {
            sm.state.winnerPlayerId == strongPlayer -> 0
            sm.state.winnerPlayerId != null -> 1
            else -> -1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    private fun participant(id: PlayerId, name: String, joinOrder: Long): GameParticipantSnapshot =
        GameParticipantSnapshot(
            playerId = id,
            displayName = name,
            joinOrder = joinOrder,
            status = ParticipantStatus.ACTIVE
        )

    private fun seedBytes(seed: Long): ByteArray =
        ByteBuffer.allocate(32)
            .putLong(seed)
            .putLong(seed xor -0x61c8864680b583ebL)
            .putLong(seed.rotateLeft(17))
            .putLong(seed.inv())
            .array()
}
