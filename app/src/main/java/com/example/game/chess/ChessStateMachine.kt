package com.example.game.chess

import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * ماشین وضعیت قطعی بازی «شطرنج» برای حالت‌های تک‌نفره با ربات، دو نفره روی یک گوشی و شبکه محلی (LAN).
 */
class ChessStateMachine(
    val config: ChessRulesConfig = ChessRulesConfig(),
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray = ByteArray(0),
    private val matchId: String = "chess-match"
) : GameSessionStateMachine<ChessMatchState, ChessCommand> {

    override val gameId: String = ChessConstants.GAME_ID

    private val orderedParticipants = initialParticipants
        .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
    private val participantsMap = orderedParticipants.associateBy { it.playerId }.toMutableMap()

    private var _state: ChessMatchState
    private val undoStack = ArrayDeque<ChessMatchState>()

    init {
        require(orderedParticipants.size == 2) {
            "Chess requires exactly 2 participants, got ${orderedParticipants.size}"
        }
        val first = orderedParticipants[0].playerId
        val second = orderedParticipants[1].playerId
        val firstIsWhite = when (config.firstPlayerColor) {
            ChessColorPreference.WHITE -> true
            ChessColorPreference.BLACK -> false
            ChessColorPreference.RANDOM -> {
                val b = matchSeed.firstOrNull()?.toInt() ?: 0
                (b and 1) == 0
            }
        }
        val whiteId = if (firstIsWhite) first else second
        val blackId = if (firstIsWhite) second else first
        val initialBoard = ChessRulesEngine.createInitialState(config.variant, matchSeed)
        val initialTime = config.variant.initialTimeMs

        _state = ChessMatchState(
            matchId = matchId,
            config = config,
            board = initialBoard,
            participants = participantsMap.toMap(),
            whitePlayerId = whiteId,
            blackPlayerId = blackId,
            whiteTimeRemainingMs = initialTime,
            blackTimeRemainingMs = initialTime,
            lastEventSummaryFa = if (config.variant.isChess960) {
                "چیدمان شطرنج ۹۶۰ آماده است. نوبت سفید."
            } else {
                "مسابقه آغاز شد. نوبت سفید."
            }
        )
    }

    override val state: ChessMatchState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == ChessPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    val canUndo: Boolean
        get() = undoStack.isNotEmpty() && !isMatchFinished

    /**
     * بازگرداندن آخرین حرکت (یا جفت حرکت در حالت تک‌نفره با ربات) در حالت‌های آفلاین.
     */
    fun undoLastMove(steps: Int = 1): Boolean {
        if (undoStack.isEmpty()) return false
        val actualSteps = steps.coerceIn(1, undoStack.size)
        var restored: ChessMatchState? = null
        repeat(actualSteps) {
            restored = undoStack.removeLast()
        }
        val target = restored ?: return false
        _state = target.copy(
            phase = ChessPhase.PLAYING,
            winnerPlayerId = null,
            winnerColor = null,
            endReason = null,
            standings = emptyList(),
            pendingDrawOfferBy = null,
            lastEventSummaryFa = "حرکت قبلی بازگردانده شد. نوبت ${target.board.sideToMove.labelFa}."
        )
        return true
    }

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: ChessCommand
    ): GameTransitionOutcome {
        return applyCommandForActor(
            actorPlayerId = resolveDefaultActor(command),
            command = command
        )
    }

    /**
     * اعمال فرمان با شناسه صریح بازیکن فرستنده (مورد استفاده LAN و کنترلر تک‌گوشی).
     */
    fun applyCommandForActor(
        actorPlayerId: PlayerId,
        command: ChessCommand
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase == ChessPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("مسابقه شطرنج به پایان رسیده است.")
        }
        val actorColor = current.colorOf(actorPlayerId)
            ?: return GameTransitionOutcome.Rejected("بازیکن عضو این مسابقه شطرنج نیست.")

        return when (command) {
            is ChessCommand.MakeMove -> handleMakeMove(current, actorPlayerId, actorColor, command)
            is ChessCommand.Resign -> handleResign(current, actorPlayerId, actorColor, command.nowLogicalMs)
            is ChessCommand.OfferDraw -> handleOfferDraw(current, actorPlayerId, actorColor, command.nowLogicalMs)
            is ChessCommand.AcceptDraw -> handleAcceptDraw(current, actorPlayerId, actorColor, command.nowLogicalMs)
            is ChessCommand.DeclineDraw -> handleDeclineDraw(current, actorPlayerId, actorColor, command.nowLogicalMs)
            is ChessCommand.SyncClock -> handleSyncClock(current, command)
            is ChessCommand.SelectVariant -> GameTransitionOutcome.Rejected("تغییر گونه بازی فقط پیش از شروع مجاز است.")
        }
    }

    private fun resolveDefaultActor(command: ChessCommand): PlayerId = when (command) {
        is ChessCommand.AcceptDraw, is ChessCommand.DeclineDraw -> {
            val offerer = _state.pendingDrawOfferBy
            if (offerer == _state.whitePlayerId) _state.blackPlayerId else _state.whitePlayerId
        }
        else -> _state.activePlayerId
    }

    private fun handleMakeMove(
        current: ChessMatchState,
        actorPlayerId: PlayerId,
        actorColor: ChessColor,
        cmd: ChessCommand.MakeMove
    ): GameTransitionOutcome {
        if (actorColor != current.activeColor) {
            return GameTransitionOutcome.Rejected("در حال حاضر نوبت ${current.activeColor.labelFa} است.")
        }

        // Apply clock consumption if variant is timed
        var nextWhiteMs = current.whiteTimeRemainingMs
        var nextBlackMs = current.blackTimeRemainingMs
        val hasClock = current.config.variant.hasClock
        if (hasClock && current.moveSequenceNumber > 0) {
            val elapsed = cmd.elapsedMs.coerceAtLeast(0L)
            if (actorColor == ChessColor.WHITE) {
                nextWhiteMs = (nextWhiteMs - elapsed).coerceAtLeast(0L)
                if (nextWhiteMs <= 0L) {
                    _state = finishGame(
                        state = current.copy(whiteTimeRemainingMs = 0L),
                        winnerColor = ChessColor.BLACK,
                        reason = ChessEndReason.TIMEOUT,
                        summaryFa = "زمان سفید به پایان رسید — سیاه برنده شد!",
                        logicalMs = maxOf(current.lastEventLogicalMs + 1L, cmd.nowLogicalMs)
                    )
                    return GameTransitionOutcome.Applied(_state.lastEventSummaryFa)
                }
            } else {
                nextBlackMs = (nextBlackMs - elapsed).coerceAtLeast(0L)
                if (nextBlackMs <= 0L) {
                    _state = finishGame(
                        state = current.copy(blackTimeRemainingMs = 0L),
                        winnerColor = ChessColor.WHITE,
                        reason = ChessEndReason.TIMEOUT,
                        summaryFa = "زمان سیاه به پایان رسید — سفید برنده شد!",
                        logicalMs = maxOf(current.lastEventLogicalMs + 1L, cmd.nowLogicalMs)
                    )
                    return GameTransitionOutcome.Applied(_state.lastEventSummaryFa)
                }
            }
        }

        val moveResult = ChessRulesEngine.applyMove(current.board, cmd.from, cmd.to, cmd.promotion)
        val (nextBoard, appliedMove) = moveResult.getOrElse {
            return GameTransitionOutcome.Rejected(it.message ?: "حرکت نامعتبر است.")
        }

        // Add increment after legal move in timed variants
        if (hasClock && current.config.variant.incrementMs > 0L) {
            if (actorColor == ChessColor.WHITE) {
                nextWhiteMs += current.config.variant.incrementMs
            } else {
                nextBlackMs += current.config.variant.incrementMs
            }
        }

        if (undoStack.size >= ChessConstants.MAX_UNDO_STACK) undoStack.removeFirst()
        undoStack.addLast(current)

        val endReason = ChessRulesEngine.evaluateGameEnd(nextBoard)
        val inCheckColor = if (nextBoard.isInCheck(nextBoard.sideToMove)) nextBoard.sideToMove else null
        val logicalMs = maxOf(current.lastEventLogicalMs + 1L, cmd.nowLogicalMs)
        val moveLabel = appliedMove.notationFa.ifBlank { appliedMove.san }

        val updated = current.copy(
            board = nextBoard,
            pendingDrawOfferBy = null,
            whiteTimeRemainingMs = nextWhiteMs,
            blackTimeRemainingMs = nextBlackMs,
            lastClockUpdateMs = logicalMs,
            moveSequenceNumber = current.moveSequenceNumber + 1,
            lastMove = appliedMove,
            inCheckColor = inCheckColor,
            lastEventLogicalMs = logicalMs,
            lastEventSummaryFa = when {
                endReason == ChessEndReason.CHECKMATE ->
                    "کیش و مات! $moveLabel — ${actorColor.labelFa} برنده شد."
                endReason != null ->
                    "${endReason.titleFa} ($moveLabel)"
                inCheckColor != null ->
                    "کیش! ${actorColor.labelFa}: $moveLabel"
                else ->
                    "${actorColor.labelFa}: $moveLabel"
            }
        )

        _state = if (endReason != null) {
            val winner = if (endReason == ChessEndReason.CHECKMATE) actorColor else null
            finishGame(updated, winner, endReason, updated.lastEventSummaryFa, logicalMs)
        } else {
            updated
        }
        return GameTransitionOutcome.Applied(_state.lastEventSummaryFa)
    }

    private fun handleResign(
        current: ChessMatchState,
        actorPlayerId: PlayerId,
        actorColor: ChessColor,
        nowLogicalMs: Long
    ): GameTransitionOutcome {
        val winner = actorColor.opposite()
        val logicalMs = maxOf(current.lastEventLogicalMs + 1L, nowLogicalMs)
        _state = finishGame(
            state = current,
            winnerColor = winner,
            reason = ChessEndReason.RESIGNATION,
            summaryFa = "${actorColor.labelFa} تسلیم شد — ${winner.labelFa} برنده شد.",
            logicalMs = logicalMs
        )
        return GameTransitionOutcome.Applied(_state.lastEventSummaryFa)
    }

    private fun handleOfferDraw(
        current: ChessMatchState,
        actorPlayerId: PlayerId,
        actorColor: ChessColor,
        nowLogicalMs: Long
    ): GameTransitionOutcome {
        if (current.pendingDrawOfferBy == actorPlayerId) {
            return GameTransitionOutcome.Rejected("پیشنهاد تساوی قبلاً ارسال شده است.")
        }
        val logicalMs = maxOf(current.lastEventLogicalMs + 1L, nowLogicalMs)
        _state = current.copy(
            pendingDrawOfferBy = actorPlayerId,
            lastEventLogicalMs = logicalMs,
            lastEventSummaryFa = "${actorColor.labelFa} پیشنهاد تساوی داد."
        )
        return GameTransitionOutcome.Applied(_state.lastEventSummaryFa)
    }

    private fun handleAcceptDraw(
        current: ChessMatchState,
        actorPlayerId: PlayerId,
        actorColor: ChessColor,
        nowLogicalMs: Long
    ): GameTransitionOutcome {
        val offerer = current.pendingDrawOfferBy
            ?: return GameTransitionOutcome.Rejected("پیشنهاد تساوی فعالی وجود ندارد.")
        if (offerer == actorPlayerId) {
            return GameTransitionOutcome.Rejected("نمی‌توانید پیشنهاد تساوی خودتان را بپذیرید.")
        }
        val logicalMs = maxOf(current.lastEventLogicalMs + 1L, nowLogicalMs)
        _state = finishGame(
            state = current.copy(pendingDrawOfferBy = null),
            winnerColor = null,
            reason = ChessEndReason.DRAW_AGREEMENT,
            summaryFa = "مسابقه با توافق دو طرف مساوی شد.",
            logicalMs = logicalMs
        )
        return GameTransitionOutcome.Applied(_state.lastEventSummaryFa)
    }

    private fun handleDeclineDraw(
        current: ChessMatchState,
        actorPlayerId: PlayerId,
        actorColor: ChessColor,
        nowLogicalMs: Long
    ): GameTransitionOutcome {
        val offerer = current.pendingDrawOfferBy
            ?: return GameTransitionOutcome.Rejected("پیشنهاد تساوی فعالی وجود ندارد.")
        if (offerer == actorPlayerId) {
            return GameTransitionOutcome.Rejected("پیشنهاد تساوی از طرف شما ارسال شده است.")
        }
        val logicalMs = maxOf(current.lastEventLogicalMs + 1L, nowLogicalMs)
        _state = current.copy(
            pendingDrawOfferBy = null,
            lastEventLogicalMs = logicalMs,
            lastEventSummaryFa = "${actorColor.labelFa} پیشنهاد تساوی را رد کرد."
        )
        return GameTransitionOutcome.Applied(_state.lastEventSummaryFa)
    }

    private fun handleSyncClock(
        current: ChessMatchState,
        cmd: ChessCommand.SyncClock
    ): GameTransitionOutcome {
        if (!current.config.variant.hasClock) {
            return GameTransitionOutcome.Rejected("این گونه بازی بدون ساعت است.")
        }
        val logicalMs = maxOf(current.lastEventLogicalMs + 1L, cmd.nowLogicalMs)
        val wMs = cmd.whiteRemainingMs.coerceAtLeast(0L)
        val bMs = cmd.blackRemainingMs.coerceAtLeast(0L)
        val updated = current.copy(
            whiteTimeRemainingMs = wMs,
            blackTimeRemainingMs = bMs,
            lastClockUpdateMs = logicalMs,
            lastEventLogicalMs = logicalMs
        )
        _state = when {
            wMs <= 0L -> finishGame(updated, ChessColor.BLACK, ChessEndReason.TIMEOUT, "زمان سفید تمام شد — سیاه برنده شد!", logicalMs)
            bMs <= 0L -> finishGame(updated, ChessColor.WHITE, ChessEndReason.TIMEOUT, "زمان سیاه تمام شد — سفید برنده شد!", logicalMs)
            else -> updated
        }
        return GameTransitionOutcome.Applied("ساعت مسابقه همگام شد.")
    }

    /**
     * کسر زمان آفلاین در حالت تک‌گوشی/تک‌نفره برای ساعت زنده بلیتس و رپید.
     */
    fun tickClock(deltaMs: Long): Boolean {
        val current = _state
        if (current.phase != ChessPhase.PLAYING) return false
        if (!current.config.variant.hasClock || deltaMs <= 0L) return false
        if (current.moveSequenceNumber == 0) return false

        val logicalMs = current.lastEventLogicalMs + deltaMs
        if (current.activeColor == ChessColor.WHITE) {
            val next = (current.whiteTimeRemainingMs - deltaMs).coerceAtLeast(0L)
            _state = if (next <= 0L) {
                finishGame(current.copy(whiteTimeRemainingMs = 0L), ChessColor.BLACK, ChessEndReason.TIMEOUT, "زمان سفید تمام شد — سیاه برنده شد!", logicalMs)
            } else {
                current.copy(whiteTimeRemainingMs = next, lastClockUpdateMs = logicalMs)
            }
        } else {
            val next = (current.blackTimeRemainingMs - deltaMs).coerceAtLeast(0L)
            _state = if (next <= 0L) {
                finishGame(current.copy(blackTimeRemainingMs = 0L), ChessColor.WHITE, ChessEndReason.TIMEOUT, "زمان سیاه تمام شد — سفید برنده شد!", logicalMs)
            } else {
                current.copy(blackTimeRemainingMs = next, lastClockUpdateMs = logicalMs)
            }
        }
        return true
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        val existing = participantsMap[playerId] ?: return null
        participantsMap[playerId] = existing.copy(status = newStatus)
        val current = _state
        if (current.phase == ChessPhase.PLAYING && newStatus == ParticipantStatus.LEFT) {
            val quitterColor = current.colorOf(playerId)
            val winnerColor = quitterColor?.opposite()
            _state = finishGame(
                state = current.copy(participants = participantsMap.toMap()),
                winnerColor = winnerColor,
                reason = ChessEndReason.RESIGNATION,
                summaryFa = "حریف از بازی خارج شد — ${winnerColor?.labelFa ?: ""} برنده شد.",
                logicalMs = current.lastEventLogicalMs + 1L
            )
            return GameTransitionOutcome.Applied(_state.lastEventSummaryFa)
        }
        _state = current.copy(participants = participantsMap.toMap())
        return null
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == ChessPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("مسابقه قبلاً به پایان رسیده است.")
        }
        _state = finishGame(
            state = current,
            winnerColor = null,
            reason = ChessEndReason.EARLY_TERMINATION,
            summaryFa = "مسابقه شطرنج با رأی بازیکنان پایان یافت.",
            logicalMs = current.lastEventLogicalMs + 1L
        )
        return GameTransitionOutcome.Applied(_state.lastEventSummaryFa)
    }

    private fun finishGame(
        state: ChessMatchState,
        winnerColor: ChessColor?,
        reason: ChessEndReason,
        summaryFa: String,
        logicalMs: Long
    ): ChessMatchState {
        val winnerId = winnerColor?.let { state.playerIdFor(it) }
        val standings = if (winnerColor == null) {
            listOf(
                PlayerMatchStanding(state.whitePlayerId, totalScore = 1, rank = 1),
                PlayerMatchStanding(state.blackPlayerId, totalScore = 1, rank = 1)
            )
        } else {
            val loserId = state.playerIdFor(winnerColor.opposite())
            listOf(
                PlayerMatchStanding(winnerId!!, totalScore = 3, rank = 1),
                PlayerMatchStanding(loserId, totalScore = 0, rank = 2)
            )
        }
        return state.copy(
            phase = ChessPhase.MATCH_FINISHED,
            winnerPlayerId = winnerId,
            winnerColor = winnerColor,
            endReason = reason,
            pendingDrawOfferBy = null,
            lastEventLogicalMs = logicalMs,
            lastEventSummaryFa = summaryFa,
            standings = standings
        )
    }
}
