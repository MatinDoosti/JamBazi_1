package com.example.game.dotsandboxes

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.MessageDigest

/**
 * ماشین وضعیت ۱۰۰٪ قطعی و خالص Kotlin برای بازی «نقطه و خط» (Dots and Boxes).
 *
 * ضمانت‌ها:
 * - ترتیب نوبت اولیه به‌صورت قطعی از `matchSeed` (مشتق از مدخل تعهدشده Raft) با Fisher-Yates مبتنی بر SHA-256 ساخته می‌شود.
 * - کشیدن ضلع خارج از نوبت، تکراری یا خارج از مرز صفحه رد می‌شود.
 * - تکمیل ۱ یا ۲ خانه هم‌جوار، `+1` یا `+2` امتیاز و **نوبت جایزه (Extra Turn)** به بازیکن می‌دهد.
 * - در صورت تکمیل ۰ خانه، نوبت به بازیکن فعال بعدی در `turnOrder` منتقل می‌شود.
 * - در صورت فعال بودن تایمر نوبت، انقضای زمان منطقی (تعهدشده در لاگ Raft) به‌صورت قطعی نوبت را به بازیکن فعال بعدی واگذار (Auto-Pass) می‌کند.
 * - خروج/اخراج بازیکن در میانه نوبت، نوبت را بدون بن‌بست به نفر بعدی منتقل می‌کند و در صورت باقی ماندن کمتر از ۲ بازیکن فعال یا پر شدن تمام خانه‌ها، مسابقه با رتبه‌بندی مسابقه‌ای (`1, 1, 3`) پایان می‌یابد.
 */
class DotsAndBoxesStateMachine(
    config: DotsAndBoxesConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    private val matchSeed: ByteArray
) : GameSessionStateMachine<DotsAndBoxesMatchState, DotsAndBoxesCommand> {

    override val gameId: String = DotsAndBoxesConstants.GAME_ID

    private var _state: DotsAndBoxesMatchState

    init {
        val sortedParticipants = initialParticipants
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        val participantMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>(sortedParticipants.size)
        for (p in sortedParticipants) {
            participantMap[p.playerId] = p
        }

        val initialOrder = deterministicShufflePlayerIds(
            playerIds = sortedParticipants.map { it.playerId },
            matchSeed = matchSeed
        )
        val firstActive = initialOrder.firstOrNull { participantMap[it]?.isActive == true }
        val activeCount = participantMap.values.count { it.isActive }
        val initialScores = LinkedHashMap<PlayerId, Int>(sortedParticipants.size)
        for (p in sortedParticipants) {
            initialScores[p.playerId] = 0
        }

        val emptyHorizontal = List(config.dotsRows) { List<PlayerId?>(config.dotsCols - 1) { null } }
        val emptyVertical = List(config.dotsRows - 1) { List<PlayerId?>(config.dotsCols) { null } }
        val emptyBoxes = List(config.boxRows) { List<PlayerId?>(config.boxCols) { null } }

        val initialPhase = if (activeCount < DotsAndBoxesConstants.MIN_PLAYERS) {
            DotsAndBoxesPhase.MATCH_FINISHED
        } else {
            DotsAndBoxesPhase.PLAYING
        }
        val initialReason = if (initialPhase == DotsAndBoxesPhase.MATCH_FINISHED) {
            DotsAndBoxesFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
        } else {
            null
        }

        _state = DotsAndBoxesMatchState(
            config = config,
            phase = initialPhase,
            participants = participantMap,
            turnOrder = initialOrder,
            currentTurnPlayerId = if (initialPhase == DotsAndBoxesPhase.PLAYING) firstActive else null,
            turnSequenceNumber = 0L,
            turnStartedAtLogicalMs = null,
            lastEventLogicalMs = 0L,
            horizontalEdges = emptyHorizontal,
            verticalEdges = emptyVertical,
            boxOwners = emptyBoxes,
            scores = initialScores,
            standings = computeCompetitionRankings(initialScores, participantMap),
            finishReason = initialReason
        )
    }

    override val state: DotsAndBoxesMatchState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == DotsAndBoxesPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: DotsAndBoxesCommand
    ): GameTransitionOutcome {
        return when (command) {
            is DotsAndBoxesCommand.StartTurnClock -> handleStartTurnClock(command)
            is DotsAndBoxesCommand.ClaimEdge -> handleClaimEdge(command)
            is DotsAndBoxesCommand.ExpireTurnTimer -> handleExpireTurnTimer(command)
        }
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        val current = _state
        val existing = current.participants[playerId] ?: return null
        if (existing.status == newStatus) return null

        val updatedParticipants = LinkedHashMap(current.participants)
        updatedParticipants[playerId] = existing.copy(status = newStatus)

        if (current.phase == DotsAndBoxesPhase.MATCH_FINISHED) {
            _state = current.copy(participants = updatedParticipants)
            return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED_POST_MATCH")
        }

        val activeCount = updatedParticipants.values.count { it.isActive }
        if (activeCount < DotsAndBoxesConstants.MIN_PLAYERS) {
            _state = current.copy(
                phase = DotsAndBoxesPhase.MATCH_FINISHED,
                participants = updatedParticipants,
                currentTurnPlayerId = null,
                lastMoveGrantedBonusTurn = false,
                standings = computeCompetitionRankings(current.scores, updatedParticipants),
                finishReason = DotsAndBoxesFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
            )
            return GameTransitionOutcome.Applied("MATCH_FINISHED_INSUFFICIENT_PLAYERS")
        }

        if (current.currentTurnPlayerId == playerId && newStatus != ParticipantStatus.ACTIVE) {
            val nextPlayer = nextActivePlayerAfter(
                turnOrder = current.turnOrder,
                participants = updatedParticipants,
                currentPlayerId = playerId
            )
            _state = current.copy(
                participants = updatedParticipants,
                currentTurnPlayerId = nextPlayer,
                turnSequenceNumber = current.turnSequenceNumber + 1L,
                turnStartedAtLogicalMs = current.lastEventLogicalMs.takeIf { current.turnStartedAtLogicalMs != null },
                lastMoveGrantedBonusTurn = false,
                lastTurnTimedOutPlayerId = null
            )
            return GameTransitionOutcome.Applied("TURN_HANDOFF_ON_PLAYER_LEAVE")
        }

        _state = current.copy(participants = updatedParticipants)
        return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == DotsAndBoxesPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("ALREADY_FINISHED")
        }
        _state = current.copy(
            phase = DotsAndBoxesPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            lastMoveGrantedBonusTurn = false,
            standings = computeCompetitionRankings(current.scores, current.participants),
            endedEarly = true,
            finishReason = DotsAndBoxesFinishReason.EARLY_TERMINATION
        )
        return GameTransitionOutcome.Applied("MATCH_EARLY_TERMINATED")
    }

    private fun handleStartTurnClock(cmd: DotsAndBoxesCommand.StartTurnClock): GameTransitionOutcome {
        val current = _state
        if (current.phase != DotsAndBoxesPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("MATCH_ALREADY_FINISHED")
        }
        if (current.turnStartedAtLogicalMs != null) {
            return GameTransitionOutcome.Rejected("TURN_CLOCK_ALREADY_STARTED")
        }
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        _state = current.copy(
            turnStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("TURN_CLOCK_STARTED")
    }

    private fun handleClaimEdge(cmd: DotsAndBoxesCommand.ClaimEdge): GameTransitionOutcome {
        val current = _state
        if (current.phase != DotsAndBoxesPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("MATCH_ALREADY_FINISHED")
        }
        val actor = current.participants[cmd.playerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (current.currentTurnPlayerId != cmd.playerId) {
            return GameTransitionOutcome.Rejected("NOT_YOUR_TURN")
        }
        if (!current.isEdgeInBounds(cmd.edge)) {
            return GameTransitionOutcome.Rejected("EDGE_OUT_OF_BOUNDS")
        }
        if (current.isEdgeClaimed(cmd.edge)) {
            return GameTransitionOutcome.Rejected("EDGE_ALREADY_CLAIMED")
        }

        val nextHorizontal: List<List<PlayerId?>>
        val nextVertical: List<List<PlayerId?>>
        when (cmd.edge.orientation) {
            EdgeOrientation.HORIZONTAL -> {
                nextHorizontal = current.horizontalEdges.mapIndexed { r, rowList ->
                    if (r == cmd.edge.row) {
                        rowList.mapIndexed { c, owner -> if (c == cmd.edge.col) cmd.playerId else owner }
                    } else {
                        rowList
                    }
                }
                nextVertical = current.verticalEdges
            }
            EdgeOrientation.VERTICAL -> {
                nextHorizontal = current.horizontalEdges
                nextVertical = current.verticalEdges.mapIndexed { r, rowList ->
                    if (r == cmd.edge.row) {
                        rowList.mapIndexed { c, owner -> if (c == cmd.edge.col) cmd.playerId else owner }
                    } else {
                        rowList
                    }
                }
            }
        }

        val candidateBoxes = adjacentBoxesFor(cmd.edge, current.config)
        val newlyCompleted = mutableListOf<BoardBox>()
        val mutableBoxRows = current.boxOwners.map { it.toMutableList() }
        for (box in candidateBoxes) {
            if (mutableBoxRows[box.row][box.col] == null &&
                isBoxSurrounded(box.row, box.col, nextHorizontal, nextVertical)
            ) {
                mutableBoxRows[box.row][box.col] = cmd.playerId
                newlyCompleted += box
            }
        }
        val nextBoxOwners = mutableBoxRows.map { it.toList() }

        val updatedScores = LinkedHashMap(current.scores)
        if (newlyCompleted.isNotEmpty()) {
            updatedScores[cmd.playerId] = (updatedScores[cmd.playerId] ?: 0) + newlyCompleted.size
        }

        val totalClaimedNow = nextBoxOwners.sumOf { row -> row.count { it != null } }
        val allBoxesDone = totalClaimedNow >= current.config.totalBoxes
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val grantedBonusTurn = !allBoxesDone && newlyCompleted.isNotEmpty()

        val nextTurnPlayer = when {
            allBoxesDone -> null
            grantedBonusTurn -> cmd.playerId
            else -> nextActivePlayerAfter(current.turnOrder, current.participants, cmd.playerId)
        }

        val nextPhase = if (allBoxesDone) DotsAndBoxesPhase.MATCH_FINISHED else DotsAndBoxesPhase.PLAYING
        val nextReason = if (allBoxesDone) DotsAndBoxesFinishReason.ALL_BOXES_CLAIMED else null
        val updatedStandings = computeCompetitionRankings(updatedScores, current.participants)

        _state = current.copy(
            phase = nextPhase,
            currentTurnPlayerId = nextTurnPlayer,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            turnStartedAtLogicalMs = if (allBoxesDone) null else effectiveNow,
            lastEventLogicalMs = effectiveNow,
            horizontalEdges = nextHorizontal,
            verticalEdges = nextVertical,
            boxOwners = nextBoxOwners,
            lastClaimedEdge = cmd.edge,
            lastClaimedBy = cmd.playerId,
            lastCompletedBoxes = newlyCompleted,
            lastMoveGrantedBonusTurn = grantedBonusTurn,
            lastTurnTimedOutPlayerId = null,
            moveCount = current.moveCount + 1,
            scores = updatedScores,
            standings = updatedStandings,
            finishReason = nextReason
        )

        val detail = when {
            allBoxesDone -> "MATCH_FINISHED_ALL_BOXES"
            newlyCompleted.size == 2 -> "EDGE_CLAIMED_DOUBLE_BOX_BONUS"
            newlyCompleted.size == 1 -> "EDGE_CLAIMED_SINGLE_BOX_BONUS"
            else -> "EDGE_CLAIMED_TURN_ADVANCED"
        }
        return GameTransitionOutcome.Applied(detail)
    }

    private fun handleExpireTurnTimer(cmd: DotsAndBoxesCommand.ExpireTurnTimer): GameTransitionOutcome {
        val current = _state
        if (current.phase != DotsAndBoxesPhase.PLAYING) {
            return GameTransitionOutcome.Rejected("MATCH_ALREADY_FINISHED")
        }
        val limitMs = current.config.turnTimeLimitMs
            ?: return GameTransitionOutcome.Rejected("TURN_TIMER_DISABLED")
        val startedMs = current.turnStartedAtLogicalMs
            ?: return GameTransitionOutcome.Rejected("TURN_CLOCK_NOT_STARTED")
        if (cmd.expectedTurnSeq != current.turnSequenceNumber) {
            return GameTransitionOutcome.Rejected("STALE_TURN_SEQUENCE")
        }
        if (cmd.nowLogicalMs < startedMs + limitMs) {
            return GameTransitionOutcome.Rejected("TURN_TIMER_NOT_EXPIRED")
        }
        val timedOutPlayer = current.currentTurnPlayerId
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_TURN_PLAYER")

        val nextPlayer = nextActivePlayerAfter(current.turnOrder, current.participants, timedOutPlayer)
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)

        _state = current.copy(
            currentTurnPlayerId = nextPlayer,
            turnSequenceNumber = current.turnSequenceNumber + 1L,
            turnStartedAtLogicalMs = effectiveNow,
            lastEventLogicalMs = effectiveNow,
            lastCompletedBoxes = emptyList(),
            lastMoveGrantedBonusTurn = false,
            lastTurnTimedOutPlayerId = timedOutPlayer
        )
        return GameTransitionOutcome.Applied("TURN_TIMER_EXPIRED_AUTO_PASS")
    }

    companion object {
        private val TURN_ORDER_DOMAIN = "JAMBAZI-DOTSANDBOXES-TURNORDER-V1".toByteArray(Charsets.UTF_8)

        fun adjacentBoxesFor(edge: BoardEdge, config: DotsAndBoxesConfig): List<BoardBox> {
            val result = ArrayList<BoardBox>(2)
            when (edge.orientation) {
                EdgeOrientation.HORIZONTAL -> {
                    if (edge.row > 0) result += BoardBox(edge.row - 1, edge.col)
                    if (edge.row < config.boxRows) result += BoardBox(edge.row, edge.col)
                }
                EdgeOrientation.VERTICAL -> {
                    if (edge.col > 0) result += BoardBox(edge.row, edge.col - 1)
                    if (edge.col < config.boxCols) result += BoardBox(edge.row, edge.col)
                }
            }
            return result
        }

        fun isBoxSurrounded(
            boxRow: Int,
            boxCol: Int,
            horizontalEdges: List<List<PlayerId?>>,
            verticalEdges: List<List<PlayerId?>>
        ): Boolean {
            return horizontalEdges[boxRow][boxCol] != null &&
                horizontalEdges[boxRow + 1][boxCol] != null &&
                verticalEdges[boxRow][boxCol] != null &&
                verticalEdges[boxRow][boxCol + 1] != null
        }

        fun nextActivePlayerAfter(
            turnOrder: List<PlayerId>,
            participants: Map<PlayerId, GameParticipantSnapshot>,
            currentPlayerId: PlayerId
        ): PlayerId? {
            if (turnOrder.isEmpty()) return null
            val currentIdx = turnOrder.indexOf(currentPlayerId)
            val startIdx = if (currentIdx >= 0) currentIdx else 0
            for (offset in 1..turnOrder.size) {
                val candidate = turnOrder[(startIdx + offset) % turnOrder.size]
                if (participants[candidate]?.isActive == true) {
                    return candidate
                }
            }
            return null
        }

        /**
         * بر زدن کاملاً قطعی ترتیب نوبت بازیکنان با Fisher-Yates مبتنی بر SHA-256 روی `matchSeed`.
         */
        fun deterministicShufflePlayerIds(
            playerIds: List<PlayerId>,
            matchSeed: ByteArray
        ): List<PlayerId> {
            val list = playerIds.toMutableList()
            if (list.size <= 1) return list
            for (i in list.size - 1 downTo 1) {
                val j = deterministicIndex(matchSeed, i, i + 1)
                if (i != j) {
                    val tmp = list[i]
                    list[i] = list[j]
                    list[j] = tmp
                }
            }
            return list.toList()
        }

        private fun deterministicIndex(seed: ByteArray, step: Int, boundExclusive: Int): Int {
            val baos = ByteArrayOutputStream()
            DataOutputStream(baos).use { out ->
                out.write(TURN_ORDER_DOMAIN)
                out.writeInt(seed.size)
                out.write(seed)
                out.writeInt(step)
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(baos.toByteArray())
            val unsigned = ((digest[0].toInt() and 0xFF).toLong() shl 24) or
                ((digest[1].toInt() and 0xFF).toLong() shl 16) or
                ((digest[2].toInt() and 0xFF).toLong() shl 8) or
                (digest[3].toInt() and 0xFF).toLong()
            return (unsigned % boundExclusive.toLong()).toInt()
        }

        /**
         * رتبه‌بندی مسابقه‌ای (`1, 1, 3`) بر اساس امتیاز نزولی با شکست تساوی قطعی (`joinOrder`, `playerId`).
         */
        fun computeCompetitionRankings(
            scores: Map<PlayerId, Int>,
            participants: Map<PlayerId, GameParticipantSnapshot>
        ): List<PlayerMatchStanding> {
            val sorted = participants.values.sortedWith(
                compareByDescending<GameParticipantSnapshot> { scores[it.playerId] ?: 0 }
                    .thenBy { it.joinOrder }
                    .thenBy { it.playerId.value }
            )
            val standings = ArrayList<PlayerMatchStanding>(sorted.size)
            var currentRank = 1
            var prevScore: Int? = null
            sorted.forEachIndexed { index, p ->
                val s = scores[p.playerId] ?: 0
                val prev = prevScore
                if (prev != null && s < prev) {
                    currentRank = index + 1
                }
                standings += PlayerMatchStanding(
                    playerId = p.playerId,
                    totalScore = s,
                    rank = currentRank
                )
                prevScore = s
            }
            return standings
        }
    }
}
