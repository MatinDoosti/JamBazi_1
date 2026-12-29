package com.example.game.football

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

/**
 * ماشین وضعیت قطعی و خالص بازی «فوتبال انگشتی».
 *
 * هنگام دریافت هر `FlickShot` کوانتیزه‌شده:
 * 1. مالکیت مهره و نوبت را بررسی می‌کند.
 * 2. شبیه‌سازی قطعی Fixed-Point را از `preShotWorld` تا توقف کامل اجرا می‌کند.
 * 3. قانون **خطای گل مستقیم از ضربه شروع (`isKickoffTurn`)** را دقیقاً اعمال می‌کند.
 * 4. رویداد `lastShotEvent` را ذخیره می‌کند تا رابط کاربری هر دو گوشی دقیقاً همان ضربه را
 *    با سرعت ۶۰ فریم بر ثانیه و فیزیک بیت‌به‌بیت یکسان بازپخش کنند!
 */
class FootballStateMachine(
    config: FootballRulesConfig = FootballRulesConfig(),
    initialParticipants: List<GameParticipantSnapshot>,
    @Suppress("UNUSED_PARAMETER") matchSeed: ByteArray,
    private val matchId: String = "football-local"
) : GameSessionStateMachine<FootballMatchState, FootballCommand> {

    override val gameId: String = FootballConstants.GAME_ID

    private var internalState: FootballMatchState
    private var matchStartLogicalMs: Long? = null

    init {
        val ordered = initialParticipants
            .sortedWith(compareBy<GameParticipantSnapshot> { it.joinOrder }.thenBy { it.playerId.value })
        val p1 = ordered.getOrNull(0)?.playerId ?: PlayerId("p1")
        val p2 = ordered.getOrNull(1)?.playerId ?: PlayerId("p2")
        val startWorld = FootballPhysicsEngine.createKickoffWorld(config)
        internalState = FootballMatchState(
            participants = ordered,
            config = config,
            phase = FootballPhase.PLAYING,
            playerOneId = p1,
            playerTwoId = p2,
            activeTeam = FootballTeam.BOTTOM_ONE,
            scoreP1 = 0,
            scoreP2 = 0,
            isKickoffTurn = true,
            isGoldenGoal = false,
            remainingClockMs = config.variant.matchDurationMs,
            world = startWorld,
            statusNoticeFa = "ضربه شروع! گل مستقیم در اولین ضربه خطاست",
            turnNumber = 1,
            sequenceNumber = 0L
        )
    }

    override val state: FootballMatchState
        get() = internalState

    override val isMatchFinished: Boolean
        get() = internalState.phase == FootballPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = internalState.standings

    fun applyCommandForActor(
        actorPlayerId: PlayerId,
        command: FootballCommand,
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
            actionId = ActionId("fb-$matchId-$seq-actor:${actorPlayerId.value}|"),
            command = command,
            explicitActor = actorPlayerId
        )
    }

    /**
     * پیشبرد تایمر مسابقه در گونه ۲ دقیقه‌ای (فقط برای UI آفلاین؛ در پایان ساعت `ClockExpired` ثبت می‌شود).
     */
    fun tickClock(deltaMs: Long): Boolean {
        val st = internalState
        if (st.phase != FootballPhase.PLAYING || deltaMs <= 0L) return false
        val rem = st.remainingClockMs ?: return false
        if (st.isGoldenGoal) return false
        val next = (rem - deltaMs).coerceAtLeast(0L)
        if (next == 0L) {
            val nextSeq = st.sequenceNumber + 1L
            val nextLogicalMs = st.lastEventLogicalMs + 1L
            if (st.scoreP1 != st.scoreP2) {
                val winner = if (st.scoreP1 > st.scoreP2) FootballTeam.BOTTOM_ONE else FootballTeam.TOP_TWO
                internalState = st.copy(
                    remainingClockMs = 0L,
                    phase = FootballPhase.MATCH_FINISHED,
                    winnerTeam = winner,
                    finishReason = FootballFinishReason.TIME_UP,
                    statusNoticeFa = "سوت پایان! برنده: ${st.displayNameOf(winner)}",
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = nextLogicalMs
                )
            } else {
                internalState = st.copy(
                    remainingClockMs = 0L,
                    isGoldenGoal = true,
                    statusNoticeFa = "وقت قانونی تمام شد — گل طلایی! اولین گل برنده است",
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = nextLogicalMs
                )
            }
            return true
        }
        val prevSec = rem / 1000L
        val nextSec = next / 1000L
        internalState = st.copy(remainingClockMs = next)
        return prevSec != nextSec
    }

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: FootballCommand
    ): GameTransitionOutcome {
        val actor = resolveActorFromActionId(actionId, context)
            ?: return GameTransitionOutcome.Rejected("فرستنده فرمان مشخص نیست.")
        return applyCommand(context, actionId, command, explicitActor = actor)
    }

    private fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: FootballCommand,
        explicitActor: PlayerId
    ): GameTransitionOutcome {
        val st = internalState
        if (st.phase == FootballPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("مسابقه «فوتبال انگشتی» به پایان رسیده است.")
        }
        if (!st.isParticipant(explicitActor)) {
            return GameTransitionOutcome.Rejected("شما عضو این مسابقه نیستید.")
        }

        return when (command) {
            is FootballCommand.SelectVariant -> handleSelectVariant(context, explicitActor, command)
            is FootballCommand.SelectFormation -> handleSelectFormation(explicitActor, command)
            is FootballCommand.FlickShot -> handleFlickShot(explicitActor, command)
            is FootballCommand.ClockExpired -> handleClockExpired(context, explicitActor, command)
            is FootballCommand.Resign -> handleResign(explicitActor, command)
        }
    }

    private fun handleSelectVariant(
        context: GameSessionContext,
        actor: PlayerId,
        command: FootballCommand.SelectVariant
    ): GameTransitionOutcome {
        val st = internalState
        if (st.turnNumber > 1 || st.scoreP1 > 0 || st.scoreP2 > 0) {
            return GameTransitionOutcome.Rejected("تغییر گونه فقط قبل از اولین ضربه مجاز است.")
        }
        val hostId = context.humanHostPlayerId ?: st.playerOneId
        if (actor != hostId) {
            return GameTransitionOutcome.Rejected("فقط میزبان می‌تواند گونه بازی را تغییر دهد.")
        }
        val newConfig = st.config.copy(variant = command.variant)
        val newWorld = FootballPhysicsEngine.createKickoffWorld(newConfig)
        internalState = st.copy(
            config = newConfig,
            world = newWorld,
            remainingClockMs = command.variant.matchDurationMs,
            isKickoffTurn = true,
            isGoldenGoal = false,
            sequenceNumber = st.sequenceNumber + 1L
        )
        matchStartLogicalMs = null
        return GameTransitionOutcome.Applied("گونه بازی تغییر کرد: ${command.variant.titleFa}")
    }

    private fun handleSelectFormation(
        actor: PlayerId,
        command: FootballCommand.SelectFormation
    ): GameTransitionOutcome {
        val st = internalState
        if (st.turnNumber > 1 || st.scoreP1 > 0 || st.scoreP2 > 0) {
            return GameTransitionOutcome.Rejected("تغییر آرایش فقط در ابتدای مسابقه مجاز است.")
        }
        val team = st.teamOf(actor) ?: return GameTransitionOutcome.Rejected("تیم بازیکن یافت نشد.")
        val newConfig = if (team == FootballTeam.BOTTOM_ONE) {
            val safeP2Color = if (st.config.playerTwoColor == command.color) {
                FootballTeamColor.pickDistinctOpponent(command.color)
            } else st.config.playerTwoColor
            st.config.copy(
                playerOneFormation = command.formation,
                playerOneColor = command.color,
                playerTwoColor = safeP2Color
            )
        } else {
            val safeColor = if (st.config.playerOneColor == command.color) {
                FootballTeamColor.pickDistinctOpponent(command.color)
            } else command.color
            st.config.copy(
                playerTwoFormation = command.formation,
                playerTwoColor = safeColor
            )
        }
        internalState = st.copy(
            config = newConfig,
            world = FootballPhysicsEngine.createKickoffWorld(newConfig),
            sequenceNumber = st.sequenceNumber + 1L
        )
        return GameTransitionOutcome.Applied("آرایش تغییر کرد: ${command.formation.titleFa}")
    }

    private fun handleFlickShot(
        actor: PlayerId,
        command: FootballCommand.FlickShot
    ): GameTransitionOutcome {
        val st = internalState
        val actorTeam = st.teamOf(actor)
            ?: return GameTransitionOutcome.Rejected("بازیکن نامعتبر است.")
        if (actorTeam != st.activeTeam) {
            return GameTransitionOutcome.Rejected("در حال حاضر نوبت شما نیست.")
        }
        val validRange = st.validCapIndicesFor(actorTeam)
        if (command.capIndex !in validRange) {
            return GameTransitionOutcome.Rejected("این مهره متعلق به تیم شما نیست.")
        }
        if (!FootballPhysicsEngine.isValidShotMagnitude(command.quantizedVx, command.quantizedVy)) {
            return GameTransitionOutcome.Rejected("قدرت ضربه نامعتبر است.")
        }

        val (cx, cy) = FootballPhysicsEngine.clampQuantizedVector(command.quantizedVx, command.quantizedVy)
        val preShotWorld = st.world
        val sim = FootballPhysicsEngine.simulateShot(
            initialWorld = preShotWorld,
            capIndex = command.capIndex,
            quantizedVx = cx,
            quantizedVy = cy,
            shooterTeam = actorTeam,
            isKickoffTurn = st.isKickoffTurn
        )

        val nextSeq = st.sequenceNumber + 1L
        val nextLogicalMs = maxOf(st.lastEventLogicalMs + 1L, command.nowLogicalMs)
        if (matchStartLogicalMs == null && command.nowLogicalMs > 0L) {
            matchStartLogicalMs = command.nowLogicalMs
        }

        when (sim.outcome) {
            FootballShotOutcome.KICKOFF_FOUL -> {
                val opponent = actorTeam.opponent()
                val resetWorld = FootballPhysicsEngine.createKickoffWorld(st.config)
                val event = FootballShotEvent(
                    shotSequence = nextSeq,
                    shooterPlayerId = actor,
                    shooterTeam = actorTeam,
                    capIndex = command.capIndex,
                    quantizedVx = cx,
                    quantizedVy = cy,
                    preShotWorld = preShotWorld,
                    outcome = FootballShotOutcome.KICKOFF_FOUL,
                    goalScoredBy = null,
                    isKickoffFoul = true,
                    messageFa = FootballConstants.KICKOFF_FOUL_BANNER_FA,
                    logicalMs = nextLogicalMs
                )
                internalState = st.copy(
                    world = resetWorld,
                    activeTeam = opponent,
                    isKickoffTurn = true,
                    lastShotEvent = event,
                    statusNoticeFa = FootballConstants.KICKOFF_FOUL_BANNER_FA,
                    turnNumber = st.turnNumber + 1,
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = nextLogicalMs
                )
                return GameTransitionOutcome.Applied(FootballConstants.KICKOFF_FOUL_BANNER_FA)
            }

            FootballShotOutcome.GOAL_P1, FootballShotOutcome.GOAL_P2 -> {
                val scoringTeam = sim.goalScoredBy!!
                val newP1 = st.scoreP1 + if (scoringTeam == FootballTeam.BOTTOM_ONE) 1 else 0
                val newP2 = st.scoreP2 + if (scoringTeam == FootballTeam.TOP_TWO) 1 else 0
                val concededTeam = scoringTeam.opponent()

                val isGoldenWin = st.isGoldenGoal
                val reachedTarget = newP1 >= st.config.variant.targetGoals || newP2 >= st.config.variant.targetGoals
                val finished = isGoldenWin || reachedTarget

                val msg = if (finished) {
                    if (isGoldenWin) "گل طلایی! برنده: ${st.displayNameOf(scoringTeam)}"
                    else "گُـــل قهرمانی! برنده: ${st.displayNameOf(scoringTeam)}"
                } else {
                    "گُـــل برای ${st.displayNameOf(scoringTeam)}!"
                }

                val event = FootballShotEvent(
                    shotSequence = nextSeq,
                    shooterPlayerId = actor,
                    shooterTeam = actorTeam,
                    capIndex = command.capIndex,
                    quantizedVx = cx,
                    quantizedVy = cy,
                    preShotWorld = preShotWorld,
                    outcome = sim.outcome,
                    goalScoredBy = scoringTeam,
                    isKickoffFoul = false,
                    messageFa = msg,
                    logicalMs = nextLogicalMs
                )

                val nextWorld = if (finished) {
                    sim.finalWorld
                } else {
                    FootballPhysicsEngine.createKickoffWorld(st.config)
                }

                internalState = st.copy(
                    scoreP1 = newP1,
                    scoreP2 = newP2,
                    world = nextWorld,
                    activeTeam = if (finished) scoringTeam else concededTeam,
                    isKickoffTurn = !finished,
                    phase = if (finished) FootballPhase.MATCH_FINISHED else FootballPhase.PLAYING,
                    winnerTeam = if (finished) scoringTeam else null,
                    finishReason = when {
                        isGoldenWin -> FootballFinishReason.GOLDEN_GOAL
                        reachedTarget -> FootballFinishReason.GOAL_TARGET_REACHED
                        else -> null
                    },
                    lastShotEvent = event,
                    statusNoticeFa = msg,
                    turnNumber = st.turnNumber + 1,
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = nextLogicalMs
                )
                return GameTransitionOutcome.Applied(msg)
            }

            FootballShotOutcome.NORMAL_STOP -> {
                val opponent = actorTeam.opponent()
                val event = FootballShotEvent(
                    shotSequence = nextSeq,
                    shooterPlayerId = actor,
                    shooterTeam = actorTeam,
                    capIndex = command.capIndex,
                    quantizedVx = cx,
                    quantizedVy = cy,
                    preShotWorld = preShotWorld,
                    outcome = FootballShotOutcome.NORMAL_STOP,
                    goalScoredBy = null,
                    isKickoffFoul = false,
                    messageFa = null,
                    logicalMs = nextLogicalMs
                )
                internalState = st.copy(
                    world = sim.finalWorld,
                    activeTeam = opponent,
                    isKickoffTurn = false,
                    lastShotEvent = event,
                    statusNoticeFa = null,
                    turnNumber = st.turnNumber + 1,
                    sequenceNumber = nextSeq,
                    lastEventLogicalMs = nextLogicalMs
                )
                return GameTransitionOutcome.Applied("ضربه ثبت شد.")
            }
        }
    }

    private fun handleClockExpired(
        context: GameSessionContext,
        actor: PlayerId,
        command: FootballCommand.ClockExpired
    ): GameTransitionOutcome {
        val st = internalState
        if (st.config.variant.matchDurationMs == null) {
            return GameTransitionOutcome.Rejected("این گونه بازی بدون تایمر است.")
        }
        val hostId = context.humanHostPlayerId ?: st.playerOneId
        if (actor != hostId && actor != st.activePlayerId) {
            return GameTransitionOutcome.Rejected("فقط میزبان یا بازیکن فعال مجاز به ثبت پایان وقت است.")
        }
        if (st.isGoldenGoal) {
            return GameTransitionOutcome.Rejected("مسابقه در حالت گل طلایی است.")
        }
        val rem = st.remainingClockMs
        if (rem != null && rem > 0L) {
            val baseline = matchStartLogicalMs ?: 0L
            if (command.nowLogicalMs < baseline + rem) {
                return GameTransitionOutcome.Rejected("وقت قانونی مسابقه هنوز به پایان نرسیده است.")
            }
        }
        val nextSeq = st.sequenceNumber + 1L
        val nextLogicalMs = maxOf(st.lastEventLogicalMs + 1L, command.nowLogicalMs)
        return if (st.scoreP1 != st.scoreP2) {
            val winner = if (st.scoreP1 > st.scoreP2) FootballTeam.BOTTOM_ONE else FootballTeam.TOP_TWO
            internalState = st.copy(
                remainingClockMs = 0L,
                phase = FootballPhase.MATCH_FINISHED,
                winnerTeam = winner,
                finishReason = FootballFinishReason.TIME_UP,
                statusNoticeFa = "سوت پایان! برنده: ${st.displayNameOf(winner)}",
                sequenceNumber = nextSeq,
                lastEventLogicalMs = nextLogicalMs
            )
            GameTransitionOutcome.Applied("مسابقه با پایان وقت تمام شد.")
        } else {
            internalState = st.copy(
                remainingClockMs = 0L,
                isGoldenGoal = true,
                statusNoticeFa = "وقت قانونی تمام شد — گل طلایی!",
                sequenceNumber = nextSeq,
                lastEventLogicalMs = nextLogicalMs
            )
            GameTransitionOutcome.Applied("مسابقه وارد گل طلایی شد.")
        }
    }

    private fun handleResign(
        actor: PlayerId,
        command: FootballCommand.Resign
    ): GameTransitionOutcome {
        val st = internalState
        val resignTeam = st.teamOf(actor) ?: return GameTransitionOutcome.Rejected("بازیکن نامعتبر.")
        val winner = resignTeam.opponent()
        val nextSeq = st.sequenceNumber + 1L
        val nextLogicalMs = maxOf(st.lastEventLogicalMs + 1L, command.nowLogicalMs)
        internalState = st.copy(
            phase = FootballPhase.MATCH_FINISHED,
            winnerTeam = winner,
            finishReason = FootballFinishReason.RESIGNATION,
            statusNoticeFa = "${st.displayNameOf(resignTeam)} انصراف داد — برنده: ${st.displayNameOf(winner)}",
            sequenceNumber = nextSeq,
            lastEventLogicalMs = nextLogicalMs
        )
        return GameTransitionOutcome.Applied("بازیکن انصراف داد.")
    }

    private fun resolveActorFromActionId(
        actionId: ActionId,
        context: GameSessionContext
    ): PlayerId? {
        val raw = actionId.value
        val marker = "-actor:"
        val start = raw.indexOf(marker)
        if (start >= 0) {
            val after = raw.substring(start + marker.length)
            val end = after.indexOf('|').let { if (it >= 0) it else after.length }
            val candidate = PlayerId(after.substring(0, end))
            if (candidate in context.participants) return candidate
        }
        return null
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        val st = internalState
        if (st.phase == FootballPhase.MATCH_FINISHED) return null
        if (!st.isParticipant(playerId)) return null
        if (newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED) {
            val leftTeam = st.teamOf(playerId) ?: return null
            val winner = leftTeam.opponent()
            val msg = "${st.displayNameOf(leftTeam)} بازی را ترک کرد — برنده: ${st.displayNameOf(winner)}"
            internalState = st.copy(
                phase = FootballPhase.MATCH_FINISHED,
                winnerTeam = winner,
                finishReason = FootballFinishReason.RESIGNATION,
                statusNoticeFa = msg,
                sequenceNumber = st.sequenceNumber + 1L,
                lastEventLogicalMs = st.lastEventLogicalMs + 1L
            )
            return GameTransitionOutcome.Applied(msg)
        }
        return null
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val st = internalState
        if (st.phase == FootballPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("مسابقه قبلاً به پایان رسیده است.")
        }
        val winner = when {
            st.scoreP1 > st.scoreP2 -> FootballTeam.BOTTOM_ONE
            st.scoreP2 > st.scoreP1 -> FootballTeam.TOP_TWO
            else -> null
        }
        val msg = "مسابقه زودهنگام پایان یافت."
        internalState = st.copy(
            phase = FootballPhase.MATCH_FINISHED,
            winnerTeam = winner,
            finishReason = FootballFinishReason.TIME_UP,
            statusNoticeFa = msg,
            sequenceNumber = st.sequenceNumber + 1L,
            lastEventLogicalMs = st.lastEventLogicalMs + 1L
        )
        return GameTransitionOutcome.Applied(msg)
    }
}
