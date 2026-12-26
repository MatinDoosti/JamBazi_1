package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.chess.ChessBotAi
import com.example.game.chess.ChessColor
import com.example.game.chess.ChessCommand
import com.example.game.chess.ChessMatchState
import com.example.game.chess.ChessMove
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessPieceType
import com.example.game.chess.ChessRulesConfig
import com.example.game.chess.ChessStateMachine
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.PlayerId

/**
 * اجرای آفلاین تک‌گوشی (Pass-and-Play) و تک‌نفره با هوش مصنوعی (Solo-AI) برای بازی «شطرنج».
 *
 * از هر ۴ گونه کلاسیک / بلیتس ۳+۲ / رپید ۱۰+۰ / شطرنج ۹۶۰، برگشت حرکت، چرخش خودکار تخته،
 * ساعت زنده، پیشنهاد تساوی و تسلیم پشتیبانی می‌کند.
 */
internal class PassAndPlayChessRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: ChessRulesConfig = ChessRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = ChessStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed,
        matchId = if (botPlayerIds.isNotEmpty()) "solo-chess" else "pnp-chess"
    )

    val state: ChessMatchState
        get() = sm.state

    val canUndo: Boolean
        get() = sm.canUndo

    val isSoloMode: Boolean
        get() = botPlayerIds.isNotEmpty()

    val humanColor: ChessColor?
        get() {
            if (!isSoloMode) return null
            val humanId = orderedPlayerIds.firstOrNull { it !in botPlayerIds } ?: return null
            return sm.state.colorOf(humanId)
        }

    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        val activeId = st.activePlayerId
        return PassAndPlayRunnerRouting(
            activePlayerId = activeId,
            pendingPrivacyPlayerId = null,
            secretContextKey = null,
            modeLabelFa = when {
                st.phase == ChessPhase.MATCH_FINISHED -> "پایان بازی"
                activeId in botPlayerIds -> "فکر ربات..."
                st.inCheckColor == st.activeColor -> "کیش! نوبت ${st.activeColor.labelFa}"
                else -> "نوبت ${st.activeColor.labelFa}"
            },
            isMatchFinished = st.phase == ChessPhase.MATCH_FINISHED
        )
    }

    fun makeMove(
        from: Int,
        to: Int,
        promotion: ChessPieceType? = null,
        elapsedMs: Long = 0L
    ): Boolean {
        val actor = sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = ChessCommand.MakeMove(
                from = from,
                to = to,
                promotion = promotion,
                elapsedMs = elapsedMs,
                nowLogicalMs = sm.state.lastEventLogicalMs + elapsedMs.coerceAtLeast(1L)
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun applyPrecomputedBotMove(move: ChessMove, elapsedMs: Long = 0L): Boolean {
        val st = sm.state
        if (st.phase != ChessPhase.PLAYING) return false
        val actor = st.activePlayerId
        if (actor !in botPlayerIds) return false
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = ChessCommand.MakeMove(
                from = move.from,
                to = move.to,
                promotion = move.promotion,
                elapsedMs = elapsedMs,
                nowLogicalMs = st.lastEventLogicalMs + elapsedMs.coerceAtLeast(1L)
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun computeBotMove(maxTimeMs: Long = 1_050L): ChessMove? {
        val st = sm.state
        if (st.phase != ChessPhase.PLAYING) return null
        if (st.activePlayerId !in botPlayerIds) return null
        return ChessBotAi.chooseBestMove(
            state = st.board,
            difficulty = botDifficulty,
            maxTimeMs = maxTimeMs,
            seed = (st.moveSequenceNumber * 31L) xor st.board.zobristHash
        )
    }

    fun resign() {
        val st = sm.state
        val actor = if (isSoloMode) {
            orderedPlayerIds.firstOrNull { it !in botPlayerIds } ?: st.activePlayerId
        } else {
            st.activePlayerId
        }
        onOutcome(
            sm.applyCommandForActor(
                actorPlayerId = actor,
                command = ChessCommand.Resign(st.lastEventLogicalMs + 1L)
            )
        )
    }

    fun offerDraw() {
        val st = sm.state
        val actor = if (isSoloMode) {
            orderedPlayerIds.firstOrNull { it !in botPlayerIds } ?: st.activePlayerId
        } else {
            st.activePlayerId
        }
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = ChessCommand.OfferDraw(st.lastEventLogicalMs + 1L)
        )
        onOutcome(outcome)
        // In Solo-AI mode, bot immediately answers draw offers fairly based on material
        if (isSoloMode && outcome is GameTransitionOutcome.Applied) {
            val botId = botPlayerIds.firstOrNull() ?: return
            val botColor = sm.state.colorOf(botId) ?: return
            val adv = sm.state.board.materialAdvantageFor(botColor)
            val reply = if (adv <= -2) {
                ChessCommand.AcceptDraw(sm.state.lastEventLogicalMs + 1L)
            } else {
                ChessCommand.DeclineDraw(sm.state.lastEventLogicalMs + 1L)
            }
            onOutcome(sm.applyCommandForActor(botId, reply))
        }
    }

    fun acceptDraw() {
        val offerer = sm.state.pendingDrawOfferBy ?: return
        val responder = if (offerer == sm.state.whitePlayerId) sm.state.blackPlayerId else sm.state.whitePlayerId
        onOutcome(sm.applyCommandForActor(responder, ChessCommand.AcceptDraw(sm.state.lastEventLogicalMs + 1L)))
    }

    fun declineDraw() {
        val offerer = sm.state.pendingDrawOfferBy ?: return
        val responder = if (offerer == sm.state.whitePlayerId) sm.state.blackPlayerId else sm.state.whitePlayerId
        onOutcome(sm.applyCommandForActor(responder, ChessCommand.DeclineDraw(sm.state.lastEventLogicalMs + 1L)))
    }

    fun undoMove(): Boolean {
        val steps = if (isSoloMode && sm.state.moveSequenceNumber >= 2 && sm.state.activePlayerId !in botPlayerIds) {
            2
        } else {
            1
        }
        val ok = sm.undoLastMove(steps)
        if (ok) {
            onOutcome(GameTransitionOutcome.Applied("حرکت بازگردانده شد."))
        }
        return ok
    }

    fun tickClock(deltaMs: Long): Boolean = sm.tickClock(deltaMs)
}
