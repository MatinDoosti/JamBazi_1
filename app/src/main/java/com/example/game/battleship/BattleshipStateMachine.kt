package com.example.game.battleship

import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import java.nio.ByteBuffer
import kotlin.random.Random

/**
 * ماشین وضعیت قطعی و خالص بازی «نبرد دریایی».
 *
 * هر دو بازیکن به‌صورت هم‌زمان (در شبکه محلی) یا نوبتی با پرده حریم خصوصی (در دو نفره یک‌گوشی)
 * ناوگان خود را می‌چینند، سپس وارد فاز نبرد می‌شوند. در هر لحظه، متد `redactedForViewer`
 * تضمین می‌کند هیچ بازیکنی کشتی‌های غرق‌نشده حریف را مشاهده نکند.
 */
class BattleshipStateMachine(
    config: BattleshipRulesConfig = BattleshipRulesConfig(),
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val matchId: String = "battleship-local"
) : GameSessionStateMachine<BattleshipMatchState, BattleshipCommand> {

    override val gameId: String = BattleshipConstants.GAME_ID

    private val seedLong: Long = deriveSeed(matchSeed)
    private var internalState: BattleshipMatchState

    init {
        val activeOrdered = initialParticipants
            .sortedWith(compareBy<GameParticipantSnapshot> { it.joinOrder }.thenBy { it.playerId.value })
        val p1 = activeOrdered.getOrNull(0)?.playerId ?: PlayerId("p1")
        val p2 = activeOrdered.getOrNull(1)?.playerId ?: PlayerId("p2")
        val rng = Random(seedLong)
        val firstShooter = if (rng.nextBoolean()) p1 else p2
        val initialSonar = config.variant.sonarCharges
        val initialBoards = mapOf(
            p1 to BattleshipBoardState(sonarChargesRemaining = initialSonar),
            p2 to BattleshipBoardState(sonarChargesRemaining = initialSonar)
        )
        internalState = BattleshipMatchState(
            participants = activeOrdered,
            config = config,
            phase = BattleshipPhase.PLACEMENT,
            playerOneId = p1,
            playerTwoId = p2,
            activePlayerId = firstShooter,
            boards = initialBoards,
            sequenceNumber = 0L,
            turnNumber = 1
        )
    }

    override val state: BattleshipMatchState
        get() = internalState

    override val isMatchFinished: Boolean
        get() = internalState.phase == BattleshipPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = internalState.standings

    /**
     * اعمال فرمان برای بازیکن مشخص در حالت‌های آفلاین (تک‌نفره / دو نفره یک‌گوشی).
     */
    fun applyCommandForActor(
        actorPlayerId: PlayerId,
        command: BattleshipCommand,
        seqOverride: Long? = null
    ): GameTransitionOutcome {
        val seq = seqOverride ?: (internalState.sequenceNumber + 1L)
        val context = GameSessionContext(
            roomId = RoomId(matchId),
            governanceMode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = internalState.playerOneId,
            participants = internalState.participants.associateBy { it.playerId },
            logIndex = seq,
            logTerm = 1L
        )
        return applyCommand(
            context = context,
            actionId = ActionId("bs-$matchId-$seq-${actorPlayerId.value}"),
            command = command,
            explicitActor = actorPlayerId
        )
    }

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: BattleshipCommand
    ): GameTransitionOutcome {
        val actor = resolveActorFromActionId(actionId, context)
            ?: internalState.activePlayerId
        return applyCommand(context, actionId, command, explicitActor = actor)
    }

    private fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: BattleshipCommand,
        explicitActor: PlayerId
    ): GameTransitionOutcome {
        val st = internalState
        if (st.phase == BattleshipPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("مسابقه «نبرد دریایی» به پایان رسیده است.")
        }
        if (!st.isParticipant(explicitActor)) {
            return GameTransitionOutcome.Rejected("بازیکن عضو این مسابقه نبرد دریایی نیست.")
        }

        return when (command) {
            is BattleshipCommand.SelectVariant -> handleSelectVariant(command)
            is BattleshipCommand.SubmitPlacement -> handleSubmitPlacement(explicitActor, command)
            is BattleshipCommand.FireShot -> handleFireShot(explicitActor, command)
            is BattleshipCommand.FireSalvo -> handleFireSalvo(explicitActor, command)
            is BattleshipCommand.UseSonar -> handleUseSonar(explicitActor, command)
            is BattleshipCommand.Resign -> handleResign(explicitActor, command.nowLogicalMs)
        }
    }

    private fun handleSelectVariant(cmd: BattleshipCommand.SelectVariant): GameTransitionOutcome {
        val st = internalState
        if (st.phase != BattleshipPhase.PLACEMENT) {
            return GameTransitionOutcome.Rejected("تغییر گونه بازی فقط در مرحله چیدمان مجاز است.")
        }
        if (st.boards.values.any { it.isReady }) {
            return GameTransitionOutcome.Rejected("پس از آماده شدن بازیکن نمی‌توان گونه بازی را تغییر داد.")
        }
        val sonar = cmd.variant.sonarCharges
        val newConfig = BattleshipRulesConfig(cmd.variant, cmd.noAdjacentShips)
        internalState = st.copy(
            config = newConfig,
            boards = st.boards.mapValues { BattleshipBoardState(sonarChargesRemaining = sonar) },
            sequenceNumber = st.sequenceNumber + 1L
        )
        return GameTransitionOutcome.Applied("گونه بازی به «${cmd.variant.titleFa}» تغییر یافت.")
    }

    private fun handleSubmitPlacement(
        actor: PlayerId,
        cmd: BattleshipCommand.SubmitPlacement
    ): GameTransitionOutcome {
        val st = internalState
        if (st.phase != BattleshipPhase.PLACEMENT) {
            return GameTransitionOutcome.Rejected("مرحله چیدمان کشتی‌ها به پایان رسیده است.")
        }
        val error = BattleshipRulesEngine.validateFleetPlacement(st.config, cmd.ships)
        if (error != null) {
            return GameTransitionOutcome.Rejected(error)
        }
        val currentBoard = st.boardOf(actor)
        val updatedBoard = currentBoard.copy(
            ships = cmd.ships.sortedBy { it.id },
            isReady = true
        )
        val nextBoards = st.boards.toMutableMap().apply { put(actor, updatedBoard) }
        val bothReady = nextBoards[st.playerOneId]?.isReady == true && nextBoards[st.playerTwoId]?.isReady == true
        val nextPhase = if (bothReady) BattleshipPhase.BATTLE else BattleshipPhase.PLACEMENT
        val nextSeq = st.sequenceNumber + 1L
        val summary = if (bothReady) {
            "هر دو ناوگان آماده‌اند! نبرد آغاز شد؛ نوبت ${st.displayNameOf(st.activePlayerId)}."
        } else {
            "${st.displayNameOf(actor)} ناوگان خود را آماده کرد."
        }
        internalState = st.copy(
            phase = nextPhase,
            boards = nextBoards,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = maxOf(st.lastEventLogicalMs, cmd.nowLogicalMs),
            lastEvent = BattleshipEventRecord(
                sequenceNumber = nextSeq,
                actorPlayerId = actor,
                targetPlayerId = st.opponentOf(actor) ?: actor,
                summaryFa = summary
            )
        )
        return GameTransitionOutcome.Applied(summary)
    }

    private fun handleFireShot(
        actor: PlayerId,
        cmd: BattleshipCommand.FireShot
    ): GameTransitionOutcome {
        val st = internalState
        if (st.phase != BattleshipPhase.BATTLE) {
            return GameTransitionOutcome.Rejected("هنوز نبرد آغاز نشده است.")
        }
        if (st.config.variant.isSalvo) {
            return GameTransitionOutcome.Rejected("در گونه رگباری باید تمام شلیک‌های نوبت را یکجا ارسال کنید.")
        }
        if (st.activePlayerId != actor) {
            return GameTransitionOutcome.Rejected("در حال حاضر نوبت شما نیست.")
        }
        val opponent = st.opponentOf(actor)
            ?: return GameTransitionOutcome.Rejected("حریف یافت نشد.")
        val targetCell = GridCell(cmd.row, cmd.col)
        val resolution = BattleshipRulesEngine.resolveSingleShot(
            gridSize = st.gridSize,
            board = st.boardOf(opponent),
            target = targetCell,
            noAdjacentShips = st.config.noAdjacentShips
        )
        when (resolution.outcome) {
            BattleshipShotOutcome.INVALID -> return GameTransitionOutcome.Rejected("مختصات شلیک نامعتبر است.")
            BattleshipShotOutcome.ALREADY_SHOT -> return GameTransitionOutcome.Rejected("قبلاً به این خانه شلیک شده است.")
            BattleshipShotOutcome.MISS, BattleshipShotOutcome.HIT, BattleshipShotOutcome.SUNK -> Unit
        }

        val nextBoards = st.boards.toMutableMap().apply { put(opponent, resolution.updatedBoard) }
        val isWin = BattleshipRulesEngine.isFleetDestroyed(st.config, resolution.updatedBoard)
        val bonusTurn = !isWin && (resolution.outcome == BattleshipShotOutcome.HIT || resolution.outcome == BattleshipShotOutcome.SUNK)
        val nextActive = if (isWin || bonusTurn) actor else opponent
        val nextSeq = st.sequenceNumber + 1L
        val nextTurn = if (bonusTurn || isWin) st.turnNumber else st.turnNumber + 1
        val coord = targetCell.coordLabelFa(st.gridSize)

        val summary = when {
            isWin -> "${resolution.sunkShip?.type?.titleFa ?: "آخرین کشتی"} غرق شد! ${st.displayNameOf(actor)} برنده شد!"
            resolution.outcome == BattleshipShotOutcome.SUNK ->
                "${resolution.sunkShip?.type?.titleFa ?: "کشتی"} حریف در $coord غرق شد! شلیک جایزه!"
            resolution.outcome == BattleshipShotOutcome.HIT ->
                "اصابت مستقیم به $coord! شلیک جایزه!"
            else ->
                "شلیک به $coord به آب خورد."
        }

        val event = BattleshipEventRecord(
            sequenceNumber = nextSeq,
            actorPlayerId = actor,
            targetPlayerId = opponent,
            shots = listOf(
                ShotOutcomeEntry(
                    cell = targetCell,
                    outcome = resolution.outcome,
                    sunkShipType = resolution.sunkShip?.type
                )
            ),
            bonusTurnGranted = bonusTurn,
            summaryFa = summary
        )

        internalState = if (isWin) {
            finishState(
                base = st.copy(boards = nextBoards, sequenceNumber = nextSeq, turnNumber = nextTurn, lastEvent = event),
                winnerId = actor,
                reasonFa = "تمام ناوگان حریف غرق شد!",
                nowLogicalMs = cmd.nowLogicalMs
            )
        } else {
            st.copy(
                boards = nextBoards,
                activePlayerId = nextActive,
                sequenceNumber = nextSeq,
                turnNumber = nextTurn,
                lastEvent = event,
                lastEventLogicalMs = maxOf(st.lastEventLogicalMs, cmd.nowLogicalMs)
            )
        }
        return GameTransitionOutcome.Applied(summary)
    }

    private fun handleFireSalvo(
        actor: PlayerId,
        cmd: BattleshipCommand.FireSalvo
    ): GameTransitionOutcome {
        val st = internalState
        if (st.phase != BattleshipPhase.BATTLE) {
            return GameTransitionOutcome.Rejected("هنوز نبرد آغاز نشده است.")
        }
        if (!st.config.variant.isSalvo) {
            return GameTransitionOutcome.Rejected("شلیک رگباری فقط در گونه Salvo فعال است.")
        }
        if (st.activePlayerId != actor) {
            return GameTransitionOutcome.Rejected("در حال حاضر نوبت شما نیست.")
        }
        val opponent = st.opponentOf(actor)
            ?: return GameTransitionOutcome.Rejected("حریف یافت نشد.")
        val expectedCount = st.currentSalvoCount(actor)
        val distinctTargets = cmd.targets.distinct()
        if (distinctTargets.size != cmd.targets.size) {
            return GameTransitionOutcome.Rejected("مختصات تکراری در رگبار مجاز نیست.")
        }
        if (distinctTargets.size != expectedCount || distinctTargets.isEmpty()) {
            return GameTransitionOutcome.Rejected("باید دقیقاً ${PersianDigits.format(expectedCount)} هدف برای رگبار انتخاب کنید.")
        }
        val oppBoard = st.boardOf(opponent)
        if (distinctTargets.any { !it.isInBounds(st.gridSize) || oppBoard.shotStateAt(it, st.gridSize) != CellShotState.UNKNOWN }) {
            return GameTransitionOutcome.Rejected("یکی از اهداف رگبار نامعتبر یا تکراری است.")
        }

        val resolution = BattleshipRulesEngine.resolveSalvo(
            gridSize = st.gridSize,
            board = oppBoard,
            targets = distinctTargets,
            noAdjacentShips = st.config.noAdjacentShips
        )
        val nextBoards = st.boards.toMutableMap().apply { put(opponent, resolution.updatedBoard) }
        val isWin = BattleshipRulesEngine.isFleetDestroyed(st.config, resolution.updatedBoard)
        val hits = resolution.outcomes.count { it.outcome == BattleshipShotOutcome.HIT || it.outcome == BattleshipShotOutcome.SUNK }
        val sunkNames = resolution.outcomes.mapNotNull { it.sunkShipType?.titleFa }
        val nextSeq = st.sequenceNumber + 1L

        val summary = when {
            isWin -> "رگبار نهایی! تمام ناوگان حریف غرق شد!"
            sunkNames.isNotEmpty() ->
                "رگبار ${PersianDigits.format(hits)} اصابت و غرق شدن ${sunkNames.joinToString(" و ")}!"
            hits > 0 -> "رگبار ${PersianDigits.format(distinctTargets.size)} تایی: ${PersianDigits.format(hits)} اصابت موفق!"
            else -> "تمام ${PersianDigits.format(distinctTargets.size)} شلیک رگبار به آب خورد."
        }

        val event = BattleshipEventRecord(
            sequenceNumber = nextSeq,
            actorPlayerId = actor,
            targetPlayerId = opponent,
            shots = resolution.outcomes,
            bonusTurnGranted = false,
            summaryFa = summary
        )

        internalState = if (isWin) {
            finishState(
                base = st.copy(boards = nextBoards, sequenceNumber = nextSeq, lastEvent = event),
                winnerId = actor,
                reasonFa = "تمام ناوگان حریف با رگبار غرق شد!",
                nowLogicalMs = cmd.nowLogicalMs
            )
        } else {
            st.copy(
                boards = nextBoards,
                activePlayerId = opponent,
                sequenceNumber = nextSeq,
                turnNumber = st.turnNumber + 1,
                lastEvent = event,
                lastEventLogicalMs = maxOf(st.lastEventLogicalMs, cmd.nowLogicalMs)
            )
        }
        return GameTransitionOutcome.Applied(summary)
    }

    private fun handleUseSonar(
        actor: PlayerId,
        cmd: BattleshipCommand.UseSonar
    ): GameTransitionOutcome {
        val st = internalState
        if (st.phase != BattleshipPhase.BATTLE) {
            return GameTransitionOutcome.Rejected("اسکن رادار فقط در مرحله نبرد مجاز است.")
        }
        if (st.config.variant.sonarCharges <= 0) {
            return GameTransitionOutcome.Rejected("رادار سونار در این گونه بازی غیرفعال است.")
        }
        if (st.activePlayerId != actor) {
            return GameTransitionOutcome.Rejected("در حال حاضر نوبت شما نیست.")
        }
        val actorBoard = st.boardOf(actor)
        if (actorBoard.sonarChargesRemaining <= 0) {
            return GameTransitionOutcome.Rejected("شارژ رادار سونار شما تمام شده است.")
        }
        val center = GridCell(cmd.centerRow, cmd.centerCol)
        if (!center.isInBounds(st.gridSize)) {
            return GameTransitionOutcome.Rejected("مرکز اسکن رادار نامعتبر است.")
        }
        val opponent = st.opponentOf(actor)
            ?: return GameTransitionOutcome.Rejected("حریف یافت نشد.")
        val oppBoard = st.boardOf(opponent)
        val ping = BattleshipRulesEngine.computeSonarPing(
            gridSize = st.gridSize,
            defenderBoard = oppBoard,
            centerRow = cmd.centerRow,
            centerCol = cmd.centerCol,
            turnNumber = st.turnNumber
        )

        val nextBoards = st.boards.toMutableMap().apply {
            put(actor, actorBoard.copy(sonarChargesRemaining = actorBoard.sonarChargesRemaining - 1))
            put(opponent, oppBoard.copy(sonarPings = oppBoard.sonarPings + ping))
        }
        val nextSeq = st.sequenceNumber + 1L
        val summary = "سونار اطراف ${center.coordLabelFa(st.gridSize)}: ${PersianDigits.format(ping.detectedShipCells)} خانه دارای کشتی شناسایی شد."

        internalState = st.copy(
            boards = nextBoards,
            sequenceNumber = nextSeq,
            lastEventLogicalMs = maxOf(st.lastEventLogicalMs, cmd.nowLogicalMs),
            lastEvent = BattleshipEventRecord(
                sequenceNumber = nextSeq,
                actorPlayerId = actor,
                targetPlayerId = opponent,
                sonarPing = ping,
                bonusTurnGranted = false,
                summaryFa = summary
            )
        )
        return GameTransitionOutcome.Applied(summary)
    }

    private fun handleResign(actor: PlayerId, nowLogicalMs: Long): GameTransitionOutcome {
        val st = internalState
        val winner = st.opponentOf(actor)
            ?: return GameTransitionOutcome.Rejected("حریف یافت نشد.")
        val summary = "${st.displayNameOf(actor)} تسلیم شد؛ ${st.displayNameOf(winner)} پیروز نبرد شد."
        internalState = finishState(
            base = st.copy(sequenceNumber = st.sequenceNumber + 1L),
            winnerId = winner,
            reasonFa = summary,
            nowLogicalMs = nowLogicalMs
        )
        return GameTransitionOutcome.Applied(summary)
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        val st = internalState
        if (st.phase == BattleshipPhase.MATCH_FINISHED) return null
        if (!st.isParticipant(playerId)) return null
        if (newStatus == ParticipantStatus.LEFT) {
            val winner = st.opponentOf(playerId) ?: return null
            val reason = "${st.displayNameOf(playerId)} بازی را ترک کرد."
            internalState = finishState(st, winner, reason, st.lastEventLogicalMs + 1L)
            return GameTransitionOutcome.Applied(reason)
        }
        return null
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val st = internalState
        if (st.phase == BattleshipPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("مسابقه قبلاً به پایان رسیده است.")
        }
        val p1Remaining = st.remainingAliveShips(st.playerOneId)
        val p2Remaining = st.remainingAliveShips(st.playerTwoId)
        val winner = when {
            p1Remaining > p2Remaining -> st.playerOneId
            p2Remaining > p1Remaining -> st.playerTwoId
            else -> st.playerOneId
        }
        val reason = "مسابقه زودهنگام پایان یافت."
        internalState = finishState(st, winner, reason, st.lastEventLogicalMs + 1L)
        return GameTransitionOutcome.Applied(reason)
    }

    private fun finishState(
        base: BattleshipMatchState,
        winnerId: PlayerId,
        reasonFa: String,
        nowLogicalMs: Long
    ): BattleshipMatchState {
        val loserId = base.opponentOf(winnerId)
        val winnerScore = base.remainingAliveShips(winnerId) * 100 +
            (loserId?.let { base.boardOf(it).sunkShips.size * 50 } ?: 0)
        val loserScore = loserId?.let { base.remainingAliveShips(it) * 100 } ?: 0 +
            base.boardOf(winnerId).sunkShips.size * 50
        val standings = buildList {
            add(PlayerMatchStanding(winnerId, winnerScore, 1))
            if (loserId != null) {
                add(PlayerMatchStanding(loserId, loserScore, 2))
            }
        }
        return base.copy(
            phase = BattleshipPhase.MATCH_FINISHED,
            winnerPlayerId = winnerId,
            finishReasonFa = reasonFa,
            standings = standings,
            lastEventLogicalMs = maxOf(base.lastEventLogicalMs, nowLogicalMs)
        )
    }

    private fun resolveActorFromActionId(
        actionId: ActionId,
        context: GameSessionContext
    ): PlayerId? {
        val raw = actionId.value
        val marker = "-actor:"
        val idx = raw.indexOf(marker)
        if (idx >= 0) {
            val pid = PlayerId(raw.substring(idx + marker.length).substringBefore("|"))
            if (internalState.isParticipant(pid)) return pid
        }
        if (internalState.phase == BattleshipPhase.PLACEMENT) {
            val p1Ready = internalState.boardOf(internalState.playerOneId).isReady
            val p2Ready = internalState.boardOf(internalState.playerTwoId).isReady
            if (!p1Ready && p2Ready) return internalState.playerOneId
            if (p1Ready && !p2Ready) return internalState.playerTwoId
            return context.humanHostPlayerId?.takeIf { internalState.isParticipant(it) }
                ?: internalState.playerOneId
        }
        return internalState.activePlayerId
    }

    companion object {
        private fun deriveSeed(bytes: ByteArray): Long {
            if (bytes.isEmpty()) return 0x4253_4849_5000_0001L
            val padded = ByteArray(8)
            for (i in bytes.indices) {
                padded[i % 8] = (padded[i % 8].toInt() xor bytes[i].toInt()).toByte()
            }
            return ByteBuffer.wrap(padded).long
        }
    }
}
