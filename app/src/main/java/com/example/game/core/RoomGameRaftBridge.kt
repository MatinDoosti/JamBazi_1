package com.example.game.core

import com.example.core.gameapi.GameRegistry
import com.example.governance.GovernanceTransitionOutcome
import com.example.governance.GovernanceTransitionRecord
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceCodec
import com.example.governance.RoomGovernanceCommand
import com.example.governance.RoomGovernanceCoordinator
import com.example.governance.RoomGovernanceStateMachine
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.governance.VoteResolution
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftNode
import com.example.raft.core.RaftStateMachine
import com.example.raft.model.ActionId
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftLogEntryType
import com.example.raft.model.VersionedPayloadEnvelope
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.MessageDigest

/**
 * پل یکپارچه و قطعی میان لاگ Raft، ماشین وضعیت حاکمیت اتاق ([RoomGovernanceStateMachine])
 * و پلاگین‌های موتور بازی ([EngineBackedGamePlugin]).
 *
 * ضمانت‌های معماری:
 * - تنها مدخل‌های تعهدشده لاگ Raft به ترتیب اندیس اجرا می‌شوند (بازپخش پس از کرش دقیقاً یکسان است).
 * - هیچ پلاگین خاصی در این کلاس هاردکد نشده و بازی فعال صرفاً از [gameRegistry] بازیابی می‌شود.
 * - بذر تصادفی هر مسابقه ([deriveDeterministicMatchSeed]) صرفاً از روی اطلاعات تعهدشده لاگ Raft ساخته می‌شود
 *   و هرگز از ساعت محلی یا تصادفی‌ساز غیرقطعی استفاده نمی‌کند.
 * - همگام‌سازی کامل با چرخه حیات حاکمیت اتاق: Ready-Lock StartMatch، خروج/قطع اتصال/بازگشت بازیکن،
 *   رأی‌گیری پایان زودهنگام (فاز ۴) و بازگشت تمیز به لابی با `CompleteMatch`.
 */
class RoomAndGameStateMachine(
    private val gameRegistry: GameRegistry,
    val governanceStateMachine: RoomGovernanceStateMachine = RoomGovernanceStateMachine(isDurableStateMachine = false),
    override val isDurableStateMachine: Boolean = false,
    private val onGameTransition: ((GameTransitionRecord) -> Unit)? = null
) : RaftStateMachine {

    private class ActiveSessionHolder<S : Any, C : Any>(
        val plugin: EngineBackedGamePlugin<S, C>,
        val stateMachine: GameSessionStateMachine<S, C>
    ) {
        fun applyRawPayload(
            context: GameSessionContext,
            actionId: ActionId,
            gamePayload: ByteArray
        ): GameTransitionOutcome {
            val command = plugin.commandCodec.decodePayload(gamePayload)
            return stateMachine.applyCommand(context, actionId, command)
        }
    }

    private var activeSessionHolder: ActiveSessionHolder<*, *>? = null
    private var lastCompletedSessionHolder: ActiveSessionHolder<*, *>? = null

    private val appliedGameActionIds = LinkedHashSet<ActionId>()
    private val gameTransitions = mutableListOf<GameTransitionRecord>()

    val roomState: RoomState
        get() = governanceStateMachine.state

    val activeGameId: String?
        get() = activeSessionHolder?.stateMachine?.gameId

    val isActiveGameFinished: Boolean
        get() = activeSessionHolder?.stateMachine?.isMatchFinished == true

    fun activeFinalStandings(): List<PlayerMatchStanding> =
        activeSessionHolder?.stateMachine?.finalStandings
            ?: lastCompletedSessionHolder?.stateMachine?.finalStandings
            ?: emptyList()

    fun <S : Any> activeGameStateAs(stateClass: Class<S>): S? {
        val currentState = activeSessionHolder?.stateMachine?.state ?: return null
        return if (stateClass.isInstance(currentState)) stateClass.cast(currentState) else null
    }

    fun <S : Any> lastCompletedGameStateAs(stateClass: Class<S>): S? {
        val finishedState = lastCompletedSessionHolder?.stateMachine?.state ?: return null
        return if (stateClass.isInstance(finishedState)) stateClass.cast(finishedState) else null
    }

    fun gameTransitionHistory(): List<GameTransitionRecord> = gameTransitions.toList()

    override fun apply(entry: RaftLogEntry) {
        if (entry.type != RaftLogEntryType.COMMAND) return
        when (entry.envelope.contentType) {
            VersionedPayloadEnvelope.CONTENT_TYPE_GOVERNANCE_COMMAND -> applyGovernanceEntry(entry)
            VersionedPayloadEnvelope.CONTENT_TYPE_GAME_COMMAND -> applyGameEntry(entry)
            else -> Unit
        }
    }

    private fun applyGovernanceEntry(entry: RaftLogEntry) {
        val prevRoom = governanceStateMachine.state
        val command = RoomGovernanceCodec.decodeFromEnvelope(entry.envelope)

        // اجازه ندهیم مسابقه پیش از اتمام واقعی توسط CompleteMatch بسته شود (پایان زودهنگام مسیر رأی‌گیری دارد)
        if (command is RoomGovernanceCommand.CompleteMatch) {
            val holder = activeSessionHolder
            if (holder != null && !holder.stateMachine.isMatchFinished) {
                val actionId = requireNotNull(entry.actionId) {
                    "Governance COMMAND entry at index ${entry.index} must have an ActionId"
                }
                val rejected = GameTransitionRecord(
                    logIndex = entry.index,
                    term = entry.term,
                    actionId = actionId,
                    gameId = holder.stateMachine.gameId,
                    outcome = GameTransitionOutcome.Rejected("ACTIVE_MATCH_NOT_FINISHED")
                )
                gameTransitions += rejected
                onGameTransition?.invoke(rejected)
                return
            }
        }

        val prevTransitionsCount = governanceStateMachine.transitionHistory().size
        governanceStateMachine.apply(entry)
        val afterTransitions = governanceStateMachine.transitionHistory()
        if (afterTransitions.size == prevTransitionsCount) {
            // فرمان تکراری (ActionId) بوده و اعمال نشده است
            return
        }

        val latestGovRecord: GovernanceTransitionRecord = afterTransitions.last()
        if (latestGovRecord.outcome !is GovernanceTransitionOutcome.Applied) {
            return
        }

        val nextRoom = governanceStateMachine.state
        val actionId = latestGovRecord.actionId
        handleCommittedGovernanceEffects(
            prevRoom = prevRoom,
            nextRoom = nextRoom,
            command = command,
            entry = entry,
            actionId = actionId
        )
    }

    private fun handleCommittedGovernanceEffects(
        prevRoom: RoomState,
        nextRoom: RoomState,
        command: RoomGovernanceCommand,
        entry: RaftLogEntry,
        actionId: ActionId
    ) {
        // ۱. آغاز مسابقه پس از Ready-Lock
        if (prevRoom.phase == RoomPhase.LOBBY && nextRoom.phase == RoomPhase.IN_MATCH) {
            startGameSessionForRoom(nextRoom, entry)
            return
        }

        // ۲. بازگشت از IN_MATCH به LOBBY بر اثر پایان زودهنگام (رأی‌گیری فاز ۴)
        val earlyTerminated = prevRoom.phase == RoomPhase.IN_MATCH &&
            nextRoom.phase == RoomPhase.LOBBY &&
            nextRoom.lastCompletedVote?.resolution == VoteResolution.PASSED_EARLY_TERMINATION &&
            prevRoom.lastCompletedVote != nextRoom.lastCompletedVote

        if (earlyTerminated) {
            val holder = activeSessionHolder
            if (holder != null) {
                val ctx = buildSessionContext(nextRoom, entry)
                val outcome = holder.stateMachine.onEarlyTermination(ctx)
                recordGameTransition(entry, actionId, holder.stateMachine.gameId, outcome)
                lastCompletedSessionHolder = holder
                activeSessionHolder = null
            }
            return
        }

        // ۳. اتمام طبیعی مسابقه و بازگشت به لابی با CompleteMatch
        if (command is RoomGovernanceCommand.CompleteMatch &&
            prevRoom.phase == RoomPhase.IN_MATCH &&
            nextRoom.phase == RoomPhase.LOBBY
        ) {
            activeSessionHolder?.let { lastCompletedSessionHolder = it }
            activeSessionHolder = null
            return
        }

        // ۴. بسته شدن کامل اتاق در میانه بازی (خروج همه بازیکنان)
        if (prevRoom.phase == RoomPhase.IN_MATCH && nextRoom.phase == RoomPhase.CLOSED) {
            val holder = activeSessionHolder
            if (holder != null) {
                val ctx = buildSessionContext(nextRoom, entry)
                val outcome = holder.stateMachine.onEarlyTermination(ctx)
                recordGameTransition(entry, actionId, holder.stateMachine.gameId, outcome)
                lastCompletedSessionHolder = holder
                activeSessionHolder = null
            }
            return
        }

        // ۵. تغییر وضعیت بازیکن در حین مسابقه (خروج، قطع اتصال موقت/دائم، اخراج، بازگشت)
        val holder = activeSessionHolder ?: return
        if (nextRoom.phase != RoomPhase.IN_MATCH) return

        val changedPlayerId: PlayerId? = when (command) {
            is RoomGovernanceCommand.LeaveRoom -> command.playerId
            is RoomGovernanceCommand.MarkPlayerDisconnected -> command.playerId
            is RoomGovernanceCommand.ReconnectPlayer -> command.playerId
            is RoomGovernanceCommand.KickPlayer -> command.targetPlayerId
            else -> null
        }
        if (changedPlayerId != null) {
            val newStatus: ParticipantStatus = nextRoom.participants[changedPlayerId]?.status ?: return
            val ctx = buildSessionContext(nextRoom, entry)
            val outcome = holder.stateMachine.onParticipantStatusChanged(ctx, changedPlayerId, newStatus)
            if (outcome != null) {
                recordGameTransition(entry, actionId, holder.stateMachine.gameId, outcome)
            }
        }
    }

    private fun startGameSessionForRoom(room: RoomState, entry: RaftLogEntry) {
        val settings = room.settings ?: return
        val plugin = gameRegistry.findById(settings.selectedGameId)
        if (plugin !is EngineBackedGamePlugin<*, *>) {
            activeSessionHolder = null
            return
        }
        val roomId = room.roomId ?: return
        val matchSeed = deriveDeterministicMatchSeed(
            roomId = roomId,
            gameId = plugin.metadata.id,
            logIndex = entry.index,
            logTerm = entry.term,
            completedMatchCount = room.completedMatchCount,
            settingsVersion = room.settingsVersion
        )
        val participants = room.participants.values
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
            .map { it.toGameSnapshot() }

        activeSessionHolder = createHolder(
            plugin = plugin,
            rawConfig = settings.customOptions,
            participants = participants,
            matchSeed = matchSeed
        )
    }

    private fun <S : Any, C : Any> createHolder(
        plugin: EngineBackedGamePlugin<S, C>,
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): ActiveSessionHolder<S, C> {
        val effectiveConfig = plugin.defaultConfig().toMutableMap().apply {
            putAll(rawConfig)
        }
        val sm = plugin.createSessionStateMachine(
            rawConfig = effectiveConfig,
            participants = participants,
            matchSeed = matchSeed
        )
        return ActiveSessionHolder(plugin = plugin, stateMachine = sm)
    }

    private fun applyGameEntry(entry: RaftLogEntry) {
        val actionId = requireNotNull(entry.actionId) {
            "Game COMMAND entry at index ${entry.index} must have an ActionId"
        }
        if (!appliedGameActionIds.add(actionId)) {
            return
        }

        val frame = GameCommandWireCodec.unwrapFromEnvelope(entry.envelope)
        val room = governanceStateMachine.state
        val holder = activeSessionHolder

        if (room.phase != RoomPhase.IN_MATCH || holder == null) {
            recordGameTransition(
                entry = entry,
                actionId = actionId,
                gameId = frame.gameId,
                outcome = GameTransitionOutcome.Rejected("NO_ACTIVE_GAME_SESSION")
            )
            return
        }
        if (frame.gameId != holder.stateMachine.gameId) {
            recordGameTransition(
                entry = entry,
                actionId = actionId,
                gameId = frame.gameId,
                outcome = GameTransitionOutcome.Rejected("GAME_ID_MISMATCH")
            )
            return
        }

        val context = buildSessionContext(room, entry)
        val outcome = holder.applyRawPayload(context, actionId, frame.gamePayload)
        recordGameTransition(entry, actionId, holder.stateMachine.gameId, outcome)
    }

    private fun buildSessionContext(room: RoomState, entry: RaftLogEntry): GameSessionContext {
        val roomId = requireNotNull(room.roomId) { "Room must be initialized before game execution" }
        val mode = requireNotNull(room.mode) { "Room mode must be initialized before game execution" }
        val snapshots = LinkedHashMap<PlayerId, GameParticipantSnapshot>(room.participants.size)
        for ((pid, p) in room.participants) {
            snapshots[pid] = p.toGameSnapshot()
        }
        return GameSessionContext(
            roomId = roomId,
            governanceMode = mode,
            humanHostPlayerId = room.humanHostPlayerId,
            participants = snapshots,
            logIndex = entry.index,
            logTerm = entry.term
        )
    }

    private fun recordGameTransition(
        entry: RaftLogEntry,
        actionId: ActionId,
        gameId: String,
        outcome: GameTransitionOutcome
    ) {
        val record = GameTransitionRecord(
            logIndex = entry.index,
            term = entry.term,
            actionId = actionId,
            gameId = gameId,
            outcome = outcome
        )
        gameTransitions += record
        onGameTransition?.invoke(record)
    }

    companion object {
        private val SEED_DOMAIN = "JAMBAZI-MATCH-SEED-V1".toByteArray(Charsets.UTF_8)

        /**
         * مشتق‌سازی بذر ۳۲ بایتی کاملاً قطعی برای جلسه بازی از روی داده‌های تعهدشده لاگ Raft.
         */
        fun deriveDeterministicMatchSeed(
            roomId: RoomId,
            gameId: String,
            logIndex: Long,
            logTerm: Long,
            completedMatchCount: Int,
            settingsVersion: Long
        ): ByteArray {
            val baos = ByteArrayOutputStream()
            DataOutputStream(baos).use { out ->
                out.write(SEED_DOMAIN)
                val roomBytes = roomId.value.toByteArray(Charsets.UTF_8)
                out.writeInt(roomBytes.size)
                out.write(roomBytes)
                val gameBytes = gameId.toByteArray(Charsets.UTF_8)
                out.writeInt(gameBytes.size)
                out.write(gameBytes)
                out.writeLong(logIndex)
                out.writeLong(logTerm)
                out.writeInt(completedMatchCount)
                out.writeLong(settingsVersion)
            }
            return MessageDigest.getInstance("SHA-256").digest(baos.toByteArray())
        }
    }
}

/**
 * هماهنگ‌کننده سطح بالای اتاق + بازی که فرمان‌های حاکمیت اتاق و فرمان‌های بازی را
 * یکپارچه از طریق [RaftNode] پیشنهاد و تعهد می‌کند.
 */
class RoomGameCoordinator(
    val raftNode: RaftNode,
    val compositeStateMachine: RoomAndGameStateMachine
) {
    val governance: RoomGovernanceCoordinator = RoomGovernanceCoordinator(
        raftNode = raftNode,
        governanceStateMachine = compositeStateMachine.governanceStateMachine
    )

    val roomState: RoomState
        get() = compositeStateMachine.roomState

    fun <C : Any> proposeGameCommand(
        actionId: ActionId,
        codec: GameCommandCodec<C>,
        command: C
    ): ProposalResult {
        return raftNode.proposeCommand(
            actionId = actionId,
            envelope = codec.encodeToEnvelope(command)
        )
    }

    fun completeMatch(
        actionId: ActionId,
        gameId: String
    ): ProposalResult = governance.completeMatch(actionId = actionId, gameId = gameId)
}
