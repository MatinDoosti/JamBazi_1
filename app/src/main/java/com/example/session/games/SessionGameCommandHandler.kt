package com.example.session.games

import com.example.game.battleship.BattleshipCommand
import com.example.game.battleship.BattleshipMatchState
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.BattleshipWireCodec
import com.example.game.bluff.BluffCommand
import com.example.game.bluff.BluffMatchState
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaCommand
import com.example.game.trivia.TriviaLifeline
import com.example.game.trivia.TriviaMatchState
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaWireCodec
import com.example.game.golyapooch.GolYaPoochCommand
import com.example.game.golyapooch.GolYaPoochMatchState
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochWireCodec
import com.example.game.daberna.DabernaCommand
import com.example.game.daberna.DabernaMatchState
import com.example.game.daberna.DabernaPhase
import com.example.game.daberna.DabernaWireCodec
import com.example.game.kahroba.KahrobaCommand
import com.example.game.kahroba.KahrobaMatchState
import com.example.game.kahroba.KahrobaPhase
import com.example.game.kahroba.KahrobaWireCodec
import com.example.game.bluff.BluffPhase
import com.example.game.bluff.BluffWireCodec
import com.example.game.football.FootballCommand
import com.example.game.football.FootballMatchState
import com.example.game.football.FootballPhase
import com.example.game.football.FootballWireCodec
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.chaharbarg.ChaharBargBinaryCodec
import com.example.game.chaharbarg.ChaharBargCommand
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chess.ChessCommand
import com.example.game.chess.ChessMatchState
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessWireCodec
import com.example.game.codenames.CodenamesBinaryCodec
import com.example.game.codenames.CodenamesCommand
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesMode
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesBinaryCodec
import com.example.game.dotsandboxes.DotsAndBoxesCommand
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.esmfamil.EsmFamilBinaryCodec
import com.example.game.esmfamil.EsmFamilCommand
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.PersianWordNormalizer
import com.example.game.haftkhabis.HaftKhabisBinaryCodec
import com.example.game.haftkhabis.HaftKhabisCommand
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.hokm.HokmBinaryCodec
import com.example.game.hokm.HokmCommand
import com.example.game.hokm.HokmLocalCardEntry
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.game.khafashi.KhafashiBinaryCodec
import com.example.game.khafashi.KhafashiCommand
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiMistakeReason
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mafia.MafiaBinaryCodec
import com.example.game.mafia.MafiaCommand
import com.example.game.mafia.MafiaDealGenerator
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionPayload
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.game.mensch.MenschBinaryCodec
import com.example.game.mensch.MenschCommand
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschPhase
import com.example.game.pantomime.PantomimeBinaryCodec
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeCommand
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimePhase
import com.example.game.pantomime.PantomimeState
import com.example.game.snakesandladders.SnakesAndLaddersBinaryCodec
import com.example.game.snakesandladders.SnakesAndLaddersCommand
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.game.sheryadetnare.ReciteJudgeOutcome
import com.example.game.sheryadetnare.SherYadetNareBinaryCodec
import com.example.game.sheryadetnare.SherYadetNareCommand
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.game.sheryadetnare.SherYadetNareState
import com.example.game.spy.SpyBinaryCodec
import com.example.game.spy.SpyCommand
import com.example.game.spy.SpyMatchState
import com.example.game.tajershahr.TajerShahrCommand
import com.example.game.tajershahr.TajerShahrCommandCodec
import com.example.game.tajershahr.TajerShahrState
import com.example.game.tajershahr.TajerTurnPhase
import com.example.game.uno.UnoBinaryCodec
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCommand
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.yogi.YogiBinaryCodec
import com.example.game.yogi.YogiCommand
import com.example.game.yogi.YogiMatchState
import com.example.game.yogi.YogiPhase
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.HpkePublicKey

/**
 * Actor-confined command validation, action-ID generation, binary encoding,
 * and enqueue coordinator for all 11 JamBazi games.
 *
 * Strictly synchronous and single-threaded: callers must invoke every method
 * on the runtime controller's actor dispatcher.
 */
internal class SessionGameCommandHandler(
    private val localPlayerId: PlayerId,
    private val activeRoomId: () -> RoomId?,
    private val completedMatchCount: () -> Int,
    private val nowMs: () -> Long,
    private val nextActionId: (prefix: String) -> ActionId,
    private val enqueueCommand: (ActionId, VersionedPayloadEnvelope) -> Unit,
    private val publishSnapshot: () -> Unit,
    private val dotsAndBoxesState: () -> DotsAndBoxesMatchState?,
    private val menschState: () -> MenschMatchState?,
    private val spyState: () -> SpyMatchState?,
    private val codenamesState: () -> CodenamesMatchState?,
    private val unoState: () -> UnoMatchState?,
    private val haftKhabisState: () -> HaftKhabisMatchState?,
    private val chaharBargState: () -> ChaharBargMatchState?,
    private val khafashiState: () -> KhafashiMatchState?,
    private val yogiState: () -> YogiMatchState?,
    private val hokmState: () -> HokmMatchState?,
    private val currentEsmFamilState: () -> EsmFamilMatchState?,
    private val resolveUnoCard: (RoomId, UnoMatchState, DeckSlotRef) -> UnoLocalCardEntry?,
    private val openUnoHand: (RoomId, UnoMatchState) -> Result<List<UnoLocalCardEntry>>,
    private val resolveHaftKhabisCard: (RoomId, HaftKhabisMatchState, DeckSlotRef) -> HaftKhabisLocalCardEntry?,
    private val resolveChaharBargCard: (RoomId, ChaharBargMatchState, DeckSlotRef) -> ChaharBargLocalCardEntry?,
    private val resolveHokmCardAndHand: (RoomId, HokmMatchState, DeckSlotRef) -> Pair<HokmLocalCardEntry?, List<HokmLocalCardEntry>>,
    private val updateLocalDraftEntry: (category: String, value: String) -> Boolean,
    private val lockDraftForFlush: (roundIndex: Int) -> Map<String, String>?,
    private val snapshotDraftEntries: () -> Map<String, String>,
    private val onRoundFlushed: (roundIndex: Int) -> Unit,
    private val mafiaState: () -> MafiaMatchState? = { null },
    private val dealerHpkePublicKey: (PlayerId) -> HpkePublicKey? = { null },
    private val pantomimeState: () -> PantomimeState? = { null },
    private val snakesAndLaddersState: () -> SnakesAndLaddersState? = { null },
    private val sherYadetNareState: () -> SherYadetNareState? = { null },
    private val tajerShahrState: () -> TajerShahrState? = { null },
    private val chessState: () -> ChessMatchState? = { null },
    private val battleshipState: () -> BattleshipMatchState? = { null },
    private val footballState: () -> FootballMatchState? = { null },
    private val bluffState: () -> BluffMatchState? = { null },
    private val triviaState: () -> TriviaMatchState? = { null },
    private val golYaPoochState: () -> GolYaPoochMatchState? = { null },
    private val dabernaState: () -> DabernaMatchState? = { null },
    private val kahrobaState: () -> KahrobaMatchState? = { null }
) {

    // -------------------------------------------------------------------------
    // Dots & Boxes
    // -------------------------------------------------------------------------

    fun claimDotsAndBoxesEdge(edge: BoardEdge): Result<ActionId> {
        val db = dotsAndBoxesState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «نقطه و خط» وجود ندارد."))
        if (db.phase != DotsAndBoxesPhase.PLAYING) {
            return Result.failure(IllegalStateException("مسابقه «نقطه و خط» به پایان رسیده است."))
        }
        val cmd = DotsAndBoxesCommand.ClaimEdge(
            playerId = localPlayerId,
            edge = edge,
            nowLogicalMs = maxOf(db.lastEventLogicalMs + 1L, nowMs())
        )
        val matchNo = completedMatchCount()
        val actionId = ActionId(
            "db-edge-${activeRoomId()?.value}-m$matchNo-${edge.orientation.wireCode}-${edge.row}-${edge.col}-${localPlayerId.value.take(20)}"
        )
        return dispatch(actionId, DotsAndBoxesBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Mensch
    // -------------------------------------------------------------------------

    fun rollMenschDice(): Result<ActionId> {
        val mensch = menschState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «منچ» وجود ندارد."))
        if (mensch.phase != MenschPhase.AWAITING_ROLL) {
            return Result.failure(IllegalStateException("در حال حاضر نوبت تاس ریختن نیست."))
        }
        val cmd = MenschCommand.RollDice(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(mensch.lastEventLogicalMs + 1L, nowMs())
        )
        val matchNo = completedMatchCount()
        val actionId = ActionId(
            "mensch-roll-${activeRoomId()?.value}-m$matchNo-t${mensch.turnSequenceNumber}-${localPlayerId.value.take(16)}"
        )
        return dispatch(actionId, MenschBinaryCodec.encodeToEnvelope(cmd))
    }

    fun moveMenschPawn(pawnIndex: Int): Result<ActionId> {
        val mensch = menschState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «منچ» وجود ندارد."))
        if (mensch.phase != MenschPhase.AWAITING_MOVE) {
            return Result.failure(IllegalStateException("ابتدا باید تاس بریزید."))
        }
        val cmd = MenschCommand.MovePawn(
            playerId = localPlayerId,
            pawnIndex = pawnIndex,
            nowLogicalMs = maxOf(mensch.lastEventLogicalMs + 1L, nowMs())
        )
        val matchNo = completedMatchCount()
        val actionId = ActionId(
            "mensch-move-${activeRoomId()?.value}-m$matchNo-t${mensch.turnSequenceNumber}-p$pawnIndex-${localPlayerId.value.take(16)}"
        )
        return dispatch(actionId, MenschBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Spy
    // -------------------------------------------------------------------------

    fun acknowledgeSpyRoleSeen(): Result<ActionId> {
        val spy = spyState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.AcknowledgeRoleSeen(
            playerId = localPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("spy-ack-${spy.matchId}-r${round.roundIndex}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
    }

    fun startSpyAccusationVote(accusedPlayerId: PlayerId): Result<ActionId> {
        val spy = spyState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.StartAccusationVote(
            accuserPlayerId = localPlayerId,
            accusedPlayerId = accusedPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("spy-accuse")
        return dispatch(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
    }

    fun castSpyVote(suspectPlayerId: PlayerId?): Result<ActionId> {
        val spy = spyState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val vote = round.activeVote
            ?: return Result.failure(IllegalStateException("رأی‌گیری فعالی وجود ندارد."))
        val cmd = SpyCommand.CastVote(
            voterPlayerId = localPlayerId,
            roundIndex = round.roundIndex,
            voteSeq = vote.voteSeq,
            suspectPlayerId = suspectPlayerId,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("spy-vote-${spy.matchId}-r${round.roundIndex}-v${vote.voteSeq}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
    }

    fun submitSpyLocationGuess(locationId: String): Result<ActionId> {
        val spy = spyState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.SubmitSpyLocationGuess(
            playerId = localPlayerId,
            roundIndex = round.roundIndex,
            guessedLocationId = locationId,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("spy-guess-${spy.matchId}-r${round.roundIndex}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advanceSpyAfterRoundReveal(): Result<ActionId> {
        val spy = spyState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.AdvanceAfterRoundReveal(
            actorPlayerId = localPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("spy-advance-${spy.matchId}-r${round.roundIndex}")
        return dispatch(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
    }

    fun sheriffShootSpy(targetPlayerId: PlayerId): Result<ActionId> {
        val spy = spyState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.SheriffShoot(
            shooterPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("spy-sheriff-shoot-${spy.matchId}-r${round.roundIndex}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
    }

    fun submitMrWhiteWordGuess(guessedWordFa: String): Result<ActionId> {
        val spy = spyState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.SubmitMrWhiteWordGuess(
            playerId = localPlayerId,
            roundIndex = round.roundIndex,
            guessedWordFa = guessedWordFa.trim(),
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("spy-mrwhite-guess-${spy.matchId}-r${round.roundIndex}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Mafia
    // -------------------------------------------------------------------------

    fun acknowledgeMafiaRoleSeen(): Result<ActionId> {
        val mafia = mafiaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مافیا» وجود ندارد."))
        val cmd = MafiaCommand.AcknowledgeRoleSeen(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(mafia.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("mafia-ack-${mafia.matchId}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, MafiaBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advanceMafiaDiscussion(): Result<ActionId> {
        val mafia = mafiaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مافیا» وجود ندارد."))
        val cmd = MafiaCommand.AdvanceDiscussion(
            actorPlayerId = localPlayerId,
            dayRound = mafia.dayRound,
            nowLogicalMs = maxOf(mafia.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("mafia-disc-adv-${mafia.matchId}-d${mafia.dayRound}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, MafiaBinaryCodec.encodeToEnvelope(cmd))
    }

    fun castMafiaDayVote(targetPlayerId: PlayerId?): Result<ActionId> {
        val mafia = mafiaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مافیا» وجود ندارد."))
        val cmd = MafiaCommand.CastDayVote(
            voterPlayerId = localPlayerId,
            dayRound = mafia.dayRound,
            targetPlayerId = targetPlayerId,
            nowLogicalMs = maxOf(mafia.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("mafia-day-vote-d${mafia.dayRound}")
        return dispatch(actionId, MafiaBinaryCodec.encodeToEnvelope(cmd))
    }

    fun finishMafiaDefense(): Result<ActionId> {
        val mafia = mafiaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مافیا» وجود ندارد."))
        val cmd = MafiaCommand.FinishDefense(
            actorPlayerId = localPlayerId,
            dayRound = mafia.dayRound,
            nowLogicalMs = maxOf(mafia.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("mafia-def-done-${mafia.matchId}-d${mafia.dayRound}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, MafiaBinaryCodec.encodeToEnvelope(cmd))
    }

    fun castMafiaEliminationVote(eliminate: Boolean): Result<ActionId> {
        val mafia = mafiaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مافیا» وجود ندارد."))
        val cmd = MafiaCommand.CastEliminationVote(
            voterPlayerId = localPlayerId,
            dayRound = mafia.dayRound,
            approveElimination = eliminate,
            nowLogicalMs = maxOf(mafia.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("mafia-elim-vote-d${mafia.dayRound}")
        return dispatch(actionId, MafiaBinaryCodec.encodeToEnvelope(cmd))
    }

    fun submitMafiaNightAction(
        actionType: MafiaNightActionType,
        targetPlayerId: PlayerId?
    ): Result<ActionId> {
        val roomId = activeRoomId()
            ?: return Result.failure(IllegalStateException("اتاق فعالی برای ارسال عمل شب مافیا وجود ندارد."))
        val mafia = mafiaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مافیا» وجود ندارد."))
        if (mafia.phase != MafiaPhase.NIGHT_ACTIONS) {
            return Result.failure(IllegalStateException("در حال حاضر نوبت ارسال عمل شب نیست."))
        }
        if (localPlayerId !in mafia.eligibleAliveActivePlayerIds()) {
            return Result.failure(IllegalStateException("فقط بازیکنان زنده و فعال می‌توانند در فاز شب اقدام کنند."))
        }
        if (localPlayerId in mafia.sealedNightActionsByPlayer) {
            return Result.failure(IllegalStateException("عمل شب شما در این راند قبلاً ثبت شده است."))
        }
        val dealerId = mafia.dealerPlayerId
            ?: return Result.failure(IllegalStateException("پخش‌کننده فعال برای رمزنگاری عمل شب در دسترس نیست."))
        val dealerKey = dealerHpkePublicKey(dealerId)
            ?: return Result.failure(IllegalStateException("کلید عمومی رمزنگاری پخش‌کننده هنوز تأیید نشده است."))
        val payload = MafiaNightActionPayload(
            nightRound = mafia.dayRound,
            actorPlayerId = localPlayerId,
            actionType = actionType,
            targetPlayerId = targetPlayerId
        )
        val sealedBytes = MafiaDealGenerator.sealNightActionForDealer(
            roomId = roomId,
            matchId = mafia.matchId,
            dealerPlayerId = dealerId,
            dealerHpkePublicKey = dealerKey,
            payload = payload
        ).getOrElse { err ->
            return Result.failure(
                IllegalStateException("رمزنگاری امن عمل شب ناموفق بود: ${err.message}", err)
            )
        }
        val cmd = MafiaCommand.SubmitSealedNightAction(
            actorPlayerId = localPlayerId,
            nightRound = mafia.dayRound,
            sealedActionPayload = sealedBytes,
            nowLogicalMs = maxOf(mafia.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("mafia-night-${mafia.matchId}-n${mafia.dayRound}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, MafiaBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advanceMafiaMorningReport(): Result<ActionId> {
        val mafia = mafiaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مافیا» وجود ندارد."))
        val cmd = MafiaCommand.AdvanceAfterMorningReport(
            actorPlayerId = localPlayerId,
            roundNumber = mafia.dayRound,
            nowLogicalMs = maxOf(mafia.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("mafia-morning-adv-${mafia.matchId}-r${mafia.dayRound}")
        return dispatch(actionId, MafiaBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Codenames
    // -------------------------------------------------------------------------

    fun assignCodenamesRole(targetPlayerId: PlayerId, role: CodenamesTeamRole): Result<ActionId> {
        val cn = codenamesState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.AssignTeamRole(
            actorPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            role = role,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("cn-role")
        return dispatch(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
    }

    fun autoAssignCodenamesTeams(): Result<ActionId> {
        val cn = codenamesState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.AutoAssignTeams(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("cn-auto-teams")
        return dispatch(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
    }

    fun lockCodenamesTeamsAndDeal(): Result<ActionId> {
        val cn = codenamesState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        if (!cn.canLockTeamsToStart()) {
            val msg = if (cn.config.mode == CodenamesMode.CLASSIC_TEAMS) {
                "همه بازیکنان باید انتخاب شوند و هر دو تیم قرمز و آبی حداقل یک سرگروه و یک بازیکن داشته باشند."
            } else {
                "هر دو طرف الف و ب در حالت دوتایی باید حداقل یک بازیکن داشته باشند."
            }
            return Result.failure(IllegalStateException(msg))
        }
        val cmd = CodenamesCommand.LockTeamsToStartDeal(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("cn-lock-${cn.matchId}")
        return dispatch(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
    }

    fun submitCodenamesClue(clueWordFa: String, count: Int): Result<ActionId> {
        val cn = codenamesState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val trimmed = clueWordFa.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) {
            return Result.failure(IllegalArgumentException("سرنخ باید یک واژه تک‌کلمه‌ای و بدون فاصله باشد."))
        }
        val normClue = PersianWordNormalizer.normalize(trimmed)
        if (normClue.isEmpty() || ' ' in normClue) {
            return Result.failure(IllegalArgumentException("سرنخ باید یک کلمه معتبر بدون فاصله باشد."))
        }
        if (cn.config.enforceBoardWordClueCheck) {
            val conflict = cn.cards.firstOrNull { card ->
                val activeWord = when (cn.config.mode) {
                    CodenamesMode.CLASSIC_TEAMS -> !card.isRevealedClassic
                    CodenamesMode.DUET_COOP -> !card.isDuetGreenSolved
                }
                if (!activeWord) false else {
                    val normCard = PersianWordNormalizer.normalize(card.wordFa)
                    normCard.isNotEmpty() &&
                        (normClue == normCard || normClue.contains(normCard) || normCard.contains(normClue))
                }
            }
            if (conflict != null) {
                return Result.failure(
                    IllegalArgumentException("سرنخ نمی‌تواند با واژه کشف‌نشده روی صفحه («${conflict.wordFa}») هم‌ریشه یا یکسان باشد.")
                )
            }
        }
        val cmd = CodenamesCommand.SubmitClue(
            spymasterPlayerId = localPlayerId,
            clueWordFa = trimmed,
            count = count,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("cn-clue-${cn.matchId}-t${cn.turnCounter}-${localPlayerId.value.take(20)}")
        return dispatch(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
    }

    fun toggleCodenamesCardSuggestion(cardIndex: Int): Result<ActionId> {
        val cn = codenamesState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.ToggleCardSuggestion(
            playerId = localPlayerId,
            cardIndex = cardIndex,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("cn-suggest")
        return dispatch(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
    }

    fun confirmCodenamesCardGuess(cardIndex: Int): Result<ActionId> {
        val cn = codenamesState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.ConfirmCardGuess(
            playerId = localPlayerId,
            cardIndex = cardIndex,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("cn-guess-${cn.matchId}-t${cn.turnCounter}-g${cn.guessesMadeThisTurn}-c$cardIndex")
        return dispatch(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
    }

    fun endCodenamesGuessTurn(): Result<ActionId> {
        val cn = codenamesState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.EndGuessTurn(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("cn-end-turn-${cn.matchId}-t${cn.turnCounter}")
        return dispatch(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Uno
    // -------------------------------------------------------------------------

    fun chooseOpeningUnoWildColor(chosenColor: UnoCardColor): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.ChooseOpeningWildColor(
            playerId = localPlayerId,
            chosenColor = chosenColor,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("uno-open-color-${uno.matchId}-r${uno.roundIndex}")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun playUnoCard(
        slotRef: DeckSlotRef,
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val roomId = activeRoomId()
            ?: return Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = resolveUnoCard(roomId, uno, slotRef)
            ?: return Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val cmd = UnoCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            chosenWildColor = chosenWildColor,
            swapTargetPlayerId = swapTargetPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "uno-play-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun playUnoDiscardAll(slotRef: DeckSlotRef): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val roomId = activeRoomId()
            ?: return Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val cards = openUnoHand(roomId, uno).getOrElse { return Result.failure(it) }
        val mainEntry = cards.firstOrNull { it.slotRef == slotRef }
            ?: return Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val matchingColor = mainEntry.card.color
        val extras = cards
            .filter { it.slotRef != slotRef && it.card.color == matchingColor }
            .map { it.toSecretEntry() }
        val cmd = UnoCommand.PlayDiscardAll(
            playerId = localPlayerId,
            discardAllEntry = mainEntry.toSecretEntry(),
            extraMatchingEntries = extras,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "uno-discard-all-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun chooseUnoColorRouletteColor(chosenColor: UnoCardColor): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.ChooseColorRouletteColor(
            playerId = localPlayerId,
            chosenColor = chosenColor,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("uno-roulette-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun drawUnoCard(): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.RequestDrawFromPile(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("uno-draw-req-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${localPlayerId.value.take(16)}")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun playDrawnUnoCard(
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val choice = uno.drawnPlayableChoice
            ?: return Result.failure(IllegalStateException("کارت کشیده‌شده‌ای در انتظار انتخاب نیست."))
        val roomId = activeRoomId()
            ?: return Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = resolveUnoCard(roomId, uno, choice.drawnSlotRef)
            ?: return Result.failure(IllegalStateException("کارت کشیده‌شده در دست شما رمزگشایی نشده است."))
        val cmd = UnoCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            chosenWildColor = chosenWildColor,
            swapTargetPlayerId = swapTargetPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "uno-play-drawn-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${choice.drawnSlotRef.deckEpoch}_${choice.drawnSlotRef.slotIndex}"
        )
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun passAfterUnoDraw(): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.PassAfterDraw(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("uno-pass-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${localPlayerId.value.take(16)}")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun acceptUnoPenalty(): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.AcceptPendingPenalty(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("uno-accept-pen-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${localPlayerId.value.take(16)}")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun callUno(): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.CallUno(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("uno-call")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun catchForgotUno(targetPlayerId: PlayerId): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.CatchForgotUno(
            catcherPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("uno-catch")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun challengeWildDrawFour(): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val challenge = uno.pendingWildDrawFourChallenge
            ?: return Result.failure(IllegalStateException("چالش +۴ فعالی وجود ندارد."))
        val cmd = UnoCommand.ChallengeWildDrawFour(
            challengerPlayerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("uno-wd4-chal-${uno.matchId}-r${uno.roundIndex}-c${challenge.challengeSeq}")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun declineWildDrawFourChallenge(): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val challenge = uno.pendingWildDrawFourChallenge
            ?: return Result.failure(IllegalStateException("چالش +۴ فعالی وجود ندارد."))
        val cmd = UnoCommand.DeclineWildDrawFourChallenge(
            challengerPlayerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("uno-wd4-decl-${uno.matchId}-r${uno.roundIndex}-c${challenge.challengeSeq}")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advanceUnoAfterRoundResults(): Result<ActionId> {
        val uno = unoState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.AdvanceToNextRound(
            actorPlayerId = localPlayerId,
            completedRoundIndex = uno.roundIndex,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("uno-adv-${uno.matchId}-r${uno.roundIndex}")
        return dispatch(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Haft Khabis
    // -------------------------------------------------------------------------

    fun chooseOpeningHaftKhabisSuit(chosenSuit: PlayingSuit): Result<ActionId> {
        val hk = haftKhabisState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.ChooseOpeningSuit(
            playerId = localPlayerId,
            chosenSuit = chosenSuit,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("hk-open-suit-${hk.matchId}-r${hk.roundIndex}")
        return dispatch(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
    }

    fun playHaftKhabisCard(
        slotRef: DeckSlotRef,
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ): Result<ActionId> {
        val hk = haftKhabisState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val roomId = activeRoomId()
            ?: return Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = resolveHaftKhabisCard(roomId, hk, slotRef)
            ?: return Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val cmd = HaftKhabisCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            chosenWildSuit = chosenWildSuit,
            penaltyTargetPlayerId = penaltyTargetPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "hk-play-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        return dispatch(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
    }

    fun drawHaftKhabisCard(): Result<ActionId> {
        val hk = haftKhabisState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.RequestDrawFromPile(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "hk-draw-req-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${localPlayerId.value.take(16)}"
        )
        return dispatch(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
    }

    fun playDrawnHaftKhabisCard(
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ): Result<ActionId> {
        val hk = haftKhabisState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val choice = hk.drawnPlayableChoice
            ?: return Result.failure(IllegalStateException("کارت کشیده‌شده‌ای در انتظار انتخاب نیست."))
        val roomId = activeRoomId()
            ?: return Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = resolveHaftKhabisCard(roomId, hk, choice.drawnSlotRef)
            ?: return Result.failure(IllegalStateException("کارت کشیده‌شده در دست شما رمزگشایی نشده است."))
        val cmd = HaftKhabisCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            chosenWildSuit = chosenWildSuit,
            penaltyTargetPlayerId = penaltyTargetPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "hk-play-drawn-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${choice.drawnSlotRef.deckEpoch}_${choice.drawnSlotRef.slotIndex}"
        )
        return dispatch(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
    }

    fun passAfterHaftKhabisDraw(): Result<ActionId> {
        val hk = haftKhabisState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.PassAfterDraw(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "hk-pass-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${localPlayerId.value.take(16)}"
        )
        return dispatch(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
    }

    fun acceptHaftKhabisPenalty(): Result<ActionId> {
        val hk = haftKhabisState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.AcceptPendingPenalty(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "hk-accept-pen-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${localPlayerId.value.take(16)}"
        )
        return dispatch(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
    }

    fun callHaftKhabisSingleCard(): Result<ActionId> {
        val hk = haftKhabisState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.CallSingleCard(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("hk-call")
        return dispatch(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
    }

    fun catchForgotHaftKhabisSingleCard(targetPlayerId: PlayerId): Result<ActionId> {
        val hk = haftKhabisState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.CatchForgotSingleCard(
            catcherPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = nextActionId("hk-catch")
        return dispatch(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advanceHaftKhabisAfterRoundResults(): Result<ActionId> {
        val hk = haftKhabisState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.AdvanceToNextRound(
            actorPlayerId = localPlayerId,
            completedRoundIndex = hk.roundIndex,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("hk-adv-${hk.matchId}-r${hk.roundIndex}")
        return dispatch(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // ChaharBarg
    // -------------------------------------------------------------------------

    fun exposeChaharBargRoubazCard(slotRef: DeckSlotRef): Result<ActionId> {
        val cb = chaharBargState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «چهاربرگ / پاسور» وجود ندارد."))
        val roomId = activeRoomId()
            ?: return Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = resolveChaharBargCard(roomId, cb, slotRef)
            ?: return Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val cmd = ChaharBargCommand.ExposeRoubazCard(
            playerId = localPlayerId,
            waveIndex = cb.currentWaveIndex,
            entry = resolvedEntry.toSecretEntry(),
            nowLogicalMs = maxOf(cb.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "cb-roubaz-${cb.matchId}-h${cb.handIndex}-w${cb.currentWaveIndex}-${localPlayerId.value.take(16)}"
        )
        return dispatch(actionId, ChaharBargBinaryCodec.encodeToEnvelope(cmd))
    }

    fun playChaharBargCard(
        slotRef: DeckSlotRef,
        capturedTableSlotRefs: List<DeckSlotRef> = emptyList()
    ): Result<ActionId> {
        val cb = chaharBargState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «چهاربرگ / پاسور» وجود ندارد."))
        val roomId = activeRoomId()
            ?: return Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = resolveChaharBargCard(roomId, cb, slotRef)
            ?: return Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val cmd = ChaharBargCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            capturedTableSlotRefs = capturedTableSlotRefs,
            nowLogicalMs = maxOf(cb.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "cb-play-${cb.matchId}-h${cb.handIndex}-t${cb.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        return dispatch(actionId, ChaharBargBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advanceChaharBargAfterHandResults(): Result<ActionId> {
        val cb = chaharBargState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «چهاربرگ / پاسور» وجود ندارد."))
        val cmd = ChaharBargCommand.AdvanceToNextHand(
            actorPlayerId = localPlayerId,
            completedHandIndex = cb.handIndex,
            nowLogicalMs = maxOf(cb.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("cb-adv-${cb.matchId}-h${cb.handIndex}")
        return dispatch(actionId, ChaharBargBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Khafashi
    // -------------------------------------------------------------------------

    fun startKhafashiCountingRound(): Result<ActionId> {
        val kh = khafashiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        val cmd = KhafashiCommand.StartCountingRound(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("kh-start-${kh.matchId}")
        return dispatch(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun completeKhafashiCountStep(expectedStep: Int): Result<ActionId> {
        val kh = khafashiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.COUNTING || kh.currentStep != expectedStep) {
            return Result.failure(IllegalStateException("این شماره دیگر فعال نیست یا قبلاً ثبت شده است."))
        }
        val cmd = KhafashiCommand.CompleteCountStep(
            playerId = localPlayerId,
            expectedStep = expectedStep,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "kh-step-${kh.matchId}-r${kh.completedRunsCount}-a${kh.roundAttemptSeq}-s$expectedStep"
        )
        return dispatch(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun reportKhafashiMistake(accusedPlayerId: PlayerId? = null): Result<ActionId> {
        val kh = khafashiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.COUNTING) {
            return Result.failure(IllegalStateException("گزارش اشتباه فقط هنگام شمارش فعال است."))
        }
        val cmd = KhafashiCommand.ReportMistake(
            reporterPlayerId = localPlayerId,
            accusedPlayerId = accusedPlayerId ?: kh.currentTurnPlayerId,
            stepIndex = kh.currentStep,
            reason = KhafashiMistakeReason.PLAYER_ERROR,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "kh-report-${kh.matchId}-r${kh.completedRunsCount}-a${kh.roundAttemptSeq}-s${kh.currentStep}-t${kh.turnSequenceNumber}"
        )
        return dispatch(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun confirmKhafashiMistake(): Result<ActionId> {
        val kh = khafashiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.MISTAKE_REVIEW) {
            return Result.failure(IllegalStateException("داوری اشتباه فعالی وجود ندارد."))
        }
        val cmd = KhafashiCommand.ConfirmMistake(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = kh.turnSequenceNumber,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("kh-confirm-mistake-${kh.matchId}-t${kh.turnSequenceNumber}")
        return dispatch(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun dismissKhafashiMistake(): Result<ActionId> {
        val kh = khafashiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.MISTAKE_REVIEW) {
            return Result.failure(IllegalStateException("داوری اشتباه فعالی وجود ندارد."))
        }
        val cmd = KhafashiCommand.DismissMistake(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = kh.turnSequenceNumber,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("kh-dismiss-mistake-${kh.matchId}-t${kh.turnSequenceNumber}")
        return dispatch(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun acknowledgeKhafashiNewRule(): Result<ActionId> {
        val kh = khafashiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.NEW_RULE_REVEAL) {
            return Result.failure(IllegalStateException("صفحه قانون جدید فعال نیست."))
        }
        val cmd = KhafashiCommand.AcknowledgeNewRule(
            actorPlayerId = localPlayerId,
            completedRunIndex = kh.completedRunsCount,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("kh-ack-rule-${kh.matchId}-r${kh.completedRunsCount}")
        return dispatch(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Yogi
    // -------------------------------------------------------------------------

    fun drawYogiCard(): Result<ActionId> {
        val yg = yogiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.TURN_DRAW) {
            return Result.failure(IllegalStateException("در این مرحله امکان کشیدن کارت وجود ندارد."))
        }
        val cmd = YogiCommand.DrawConstraintCard(
            playerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("yg-draw-${yg.matchId}-t${yg.turnSequenceNumber}")
        return dispatch(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun confirmYogiPoseAdopted(): Result<ActionId> {
        val yg = yogiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.POSE_ADOPT) {
            return Result.failure(IllegalStateException("کارت حرکتی فعالی برای ثبت وجود ندارد."))
        }
        val cmd = YogiCommand.ConfirmPoseAdopted(
            playerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("yg-adopt-${yg.matchId}-t${yg.turnSequenceNumber}")
        return dispatch(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun forfeitYogiPose(): Result<ActionId> {
        val yg = yogiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.POSE_ADOPT) {
            return Result.failure(IllegalStateException("کارت حرکتی فعالی برای انصراف وجود ندارد."))
        }
        val cmd = YogiCommand.ForfeitPose(
            playerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("yg-forfeit-${yg.matchId}-t${yg.turnSequenceNumber}")
        return dispatch(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun reportYogiViolation(targetPlayerId: PlayerId): Result<ActionId> {
        val yg = yogiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.TURN_DRAW &&
            yg.phase != YogiPhase.POSE_ADOPT &&
            yg.phase != YogiPhase.SUDDEN_DEATH_HOLD
        ) {
            return Result.failure(IllegalStateException("در این مرحله امکان گزارش خطا وجود ندارد."))
        }
        val cmd = YogiCommand.ReportViolation(
            reporterPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("yg-report-${yg.matchId}-t${yg.turnSequenceNumber}-${targetPlayerId.value.take(12)}")
        return dispatch(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun confirmYogiViolation(): Result<ActionId> {
        val yg = yogiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.VIOLATION_REVIEW) {
            return Result.failure(IllegalStateException("داوری خطای فعالی وجود ندارد."))
        }
        val cmd = YogiCommand.ConfirmViolation(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("yg-confirm-${yg.matchId}-t${yg.turnSequenceNumber}")
        return dispatch(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun dismissYogiViolation(): Result<ActionId> {
        val yg = yogiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.VIOLATION_REVIEW) {
            return Result.failure(IllegalStateException("داوری خطای فعالی وجود ندارد."))
        }
        val cmd = YogiCommand.DismissViolation(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("yg-dismiss-${yg.matchId}-t${yg.turnSequenceNumber}")
        return dispatch(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
    }

    fun declareYogiSharedVictory(): Result<ActionId> {
        val yg = yogiState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.SUDDEN_DEATH_HOLD) {
            return Result.failure(IllegalStateException("بازی در مرحله پایداری نهایی نیست."))
        }
        val cmd = YogiCommand.DeclareSharedTieVictory(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("yg-shared-win-${yg.matchId}-t${yg.turnSequenceNumber}")
        return dispatch(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Hokm
    // -------------------------------------------------------------------------

    fun selectHokmTrump(trumpSuit: PlayingSuit): Result<ActionId> {
        val hokm = hokmState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «حکم» وجود ندارد."))
        if (hokm.phase != HokmPhase.TRUMP_SELECTION || hokm.hakemPlayerId != localPlayerId) {
            return Result.failure(IllegalStateException("تنها حاکم در مرحله انتخاب حکم می‌تواند خال حکم را انتخاب کند."))
        }
        val cmd = HokmCommand.SelectTrumpSuit(
            playerId = localPlayerId,
            trumpSuit = trumpSuit,
            nowLogicalMs = maxOf(hokm.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("hokm-trump-${hokm.matchId}-h${hokm.handIndex}-${trumpSuit.wireCode}")
        return dispatch(actionId, HokmBinaryCodec.encodeToEnvelope(cmd))
    }

    fun playHokmCard(slotRef: DeckSlotRef): Result<ActionId> {
        val hokm = hokmState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «حکم» وجود ندارد."))
        val roomId = activeRoomId()
            ?: return Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        if (hokm.phase != HokmPhase.PLAYING || hokm.currentTurnPlayerId != localPlayerId) {
            return Result.failure(IllegalStateException("اکنون نوبت بازی شما نیست."))
        }
        val (cardEntry, currentHand) = resolveHokmCardAndHand(roomId, hokm, slotRef)
        val resolvedEntry = cardEntry
            ?: return Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        if (!hokm.isCardLegalToPlay(resolvedEntry.card, currentHand.map { it.card })) {
            val leadSuit = hokm.currentTrick.firstOrNull()?.card?.suit
            val msg = if (leadSuit != null) {
                "باید خال زمینه (${leadSuit.titleFa}) را بازی کنید."
            } else {
                "این کارت در حال حاضر مجاز نیست."
            }
            return Result.failure(IllegalStateException(msg))
        }
        val cmd = HokmCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            nowLogicalMs = maxOf(hokm.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId(
            "hokm-play-${hokm.matchId}-h${hokm.handIndex}-t${hokm.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        return dispatch(actionId, HokmBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advanceHokmAfterHandResults(): Result<ActionId> {
        val hokm = hokmState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «حکم» وجود ندارد."))
        val cmd = HokmCommand.AdvanceToNextHand(
            actorPlayerId = localPlayerId,
            completedHandIndex = hokm.handIndex,
            nowLogicalMs = maxOf(hokm.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("hokm-adv-${hokm.matchId}-h${hokm.handIndex}")
        return dispatch(actionId, HokmBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // EsmFamil
    // -------------------------------------------------------------------------

    fun updateLocalDraft(category: String, value: String): Boolean {
        val updated = updateLocalDraftEntry(category, value)
        if (updated) publishSnapshot()
        return updated
    }

    fun pressStop(): Result<ActionId> {
        val esm = currentEsmFamilState()
            ?: return Result.failure(IllegalStateException("No active EsmFamil match"))
        val round = esm.currentRound
            ?: return Result.failure(IllegalStateException("No active round"))
        val frozen = lockDraftForFlush(round.roundIndex)
            ?: snapshotDraftEntries()
        onRoundFlushed(round.roundIndex)
        val cmd = EsmFamilCommand.PressStop(
            playerId = localPlayerId,
            roundIndex = round.roundIndex,
            answersSnapshot = frozen,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("stop-${activeRoomId()?.value}-r${round.roundIndex}-${localPlayerId.value}")
        return dispatch(actionId, EsmFamilBinaryCodec.encodeToEnvelope(cmd))
    }

    fun submitWordScore(
        targetPlayerId: PlayerId,
        category: String,
        score: Int
    ): Result<ActionId> {
        val round = currentEsmFamilState()?.currentRound
            ?: return Result.failure(IllegalStateException("No active round"))
        val cmd = EsmFamilCommand.SetWordScore(
            actorPlayerId = localPlayerId,
            roundIndex = round.roundIndex,
            targetPlayerId = targetPlayerId,
            category = category,
            score = score
        )
        val actionId = nextActionId("score")
        return dispatch(actionId, EsmFamilBinaryCodec.encodeToEnvelope(cmd))
    }

    fun approveScores(): Result<ActionId> {
        val round = currentEsmFamilState()?.currentRound
            ?: return Result.failure(IllegalStateException("No active round"))
        val cmd = EsmFamilCommand.ApproveRoundScores(
            playerId = localPlayerId,
            roundIndex = round.roundIndex
        )
        val actionId = ActionId("approve-${activeRoomId()?.value}-r${round.roundIndex}-${localPlayerId.value}")
        return dispatch(actionId, EsmFamilBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advanceAfterRoundResults(): Result<ActionId> {
        val round = currentEsmFamilState()?.currentRound
            ?: return Result.failure(IllegalStateException("No active round"))
        val cmd = EsmFamilCommand.AdvanceAfterRoundResults(
            actorPlayerId = localPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, nowMs())
        )
        val actionId = ActionId("advance-${activeRoomId()?.value}-r${round.roundIndex}")
        return dispatch(actionId, EsmFamilBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Pantomime
    // -------------------------------------------------------------------------

    fun assignPantomimePlayerToTeam(
        playerId: PlayerId,
        targetTeamId: String
    ): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        if (pm.phase != PantomimePhase.TEAM_SETUP) {
            return Result.failure(IllegalStateException("تغییر تیم فقط پیش از شروع مسابقه مجاز است."))
        }
        val currentMap = LinkedHashMap<String, MutableList<PlayerId>>()
        pm.teams.forEach { team -> currentMap[team.teamId] = team.memberPlayerIds.toMutableList() }
        val targetList = currentMap[targetTeamId]
            ?: return Result.failure(IllegalStateException("تیم انتخاب‌شده معتبر نیست."))
        if (playerId in targetList) {
            return Result.failure(IllegalStateException("بازیکن هم‌اکنون در این تیم است."))
        }
        currentMap.values.forEach { it.remove(playerId) }
        targetList.add(playerId)
        return assignPantomimeTeams(
            teamAssignments = currentMap.mapValues { it.value.toList() },
            teamNamesFa = pm.teams.associate { it.teamId to it.nameFa }
        )
    }

    fun changePantomimeTeamCount(teamCount: Int): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        if (pm.phase != PantomimePhase.TEAM_SETUP) {
            return Result.failure(IllegalStateException("تغییر تعداد تیم فقط پیش از شروع مسابقه مجاز است."))
        }
        val activePlayers = pm.seats.values
            .filter { it.isActive }
            .map { it.playerId }
            .sortedBy { pm.participants[it]?.joinOrder ?: Long.MAX_VALUE }
        val maxSupported = (activePlayers.size / 2).coerceIn(PantomimeConstants.MIN_TEAMS, PantomimeConstants.MAX_TEAMS)
        val safeCount = teamCount.coerceIn(PantomimeConstants.MIN_TEAMS, maxSupported)
        val teamIds = (1..safeCount).map { "team_$it" }
        val assignments = LinkedHashMap<String, MutableList<PlayerId>>()
        teamIds.forEach { assignments[it] = mutableListOf() }
        activePlayers.forEachIndexed { idx, pid -> assignments[teamIds[idx % safeCount]]?.add(pid) }
        return assignPantomimeTeams(teamAssignments = assignments.mapValues { it.value.toList() })
    }

    fun assignPantomimeTeams(
        teamAssignments: Map<String, List<PlayerId>>,
        teamNamesFa: Map<String, String> = emptyMap()
    ): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        val cmd = PantomimeCommand.AssignTeams(
            actorPlayerId = localPlayerId,
            teamAssignments = teamAssignments,
            teamNamesFa = teamNamesFa,
            nowLogicalMs = maxOf(pm.lastEventLogicalMs + 1L, nowMs())
        )
        return dispatch(nextActionId("pm-teams"), PantomimeBinaryCodec.encodeToEnvelope(cmd))
    }

    fun startPantomimeMatch(): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        val cmd = PantomimeCommand.StartMatch(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(pm.lastEventLogicalMs + 1L, nowMs())
        )
        return dispatch(ActionId("pm-start-${pm.matchId}"), PantomimeBinaryCodec.encodeToEnvelope(cmd))
    }

    fun selectPantomimeCategoryAndDifficulty(
        category: PantomimeCategory,
        difficulty: PantomimeDifficulty
    ): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        val cmd = PantomimeCommand.SelectCategoryAndDifficulty(
            actorPlayerId = localPlayerId,
            category = category,
            difficulty = difficulty,
            nowLogicalMs = maxOf(pm.lastEventLogicalMs + 1L, nowMs())
        )
        return dispatch(ActionId("pm-pick-${pm.matchId}-t${pm.turnNumber}"), PantomimeBinaryCodec.encodeToEnvelope(cmd))
    }

    fun swapPantomimeWord(): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        val cmd = PantomimeCommand.SwapWord(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(pm.lastEventLogicalMs + 1L, nowMs())
        )
        return dispatch(ActionId("pm-swap-${pm.matchId}-t${pm.turnNumber}"), PantomimeBinaryCodec.encodeToEnvelope(cmd))
    }

    fun startPantomimeActingTimer(): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        val cmd = PantomimeCommand.StartActingTimer(
            actorPlayerId = localPlayerId,
            logicalNowMs = maxOf(pm.lastEventLogicalMs + 1L, nowMs())
        )
        return dispatch(ActionId("pm-timer-${pm.matchId}-t${pm.turnNumber}"), PantomimeBinaryCodec.encodeToEnvelope(cmd))
    }

    fun recordPantomimeFoul(reasonFa: String = "خطای اجرا"): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        val cmd = PantomimeCommand.RecordFoul(
            judgePlayerId = localPlayerId,
            reasonFa = reasonFa,
            nowLogicalMs = maxOf(pm.lastEventLogicalMs + 1L, nowMs())
        )
        return dispatch(nextActionId("pm-foul"), PantomimeBinaryCodec.encodeToEnvelope(cmd))
    }

    fun markPantomimeWordGuessed(): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        val cmd = PantomimeCommand.MarkWordGuessed(
            judgePlayerId = localPlayerId,
            logicalNowMs = maxOf(pm.lastEventLogicalMs + 1L, nowMs())
        )
        return dispatch(ActionId("pm-guess-${pm.matchId}-t${pm.turnNumber}"), PantomimeBinaryCodec.encodeToEnvelope(cmd))
    }

    fun skipPantomimeTurn(): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        val cmd = PantomimeCommand.SkipTurn(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(pm.lastEventLogicalMs + 1L, nowMs())
        )
        return dispatch(ActionId("pm-skip-${pm.matchId}-t${pm.turnNumber}"), PantomimeBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advancePantomimeNextTurn(): Result<ActionId> {
        val pm = pantomimeState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «پانتومیم» وجود ندارد."))
        val cmd = PantomimeCommand.AdvanceNextTurn(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(pm.lastEventLogicalMs + 1L, nowMs())
        )
        return dispatch(ActionId("pm-next-${pm.matchId}-t${pm.turnNumber}"), PantomimeBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Snakes & Ladders
    // -------------------------------------------------------------------------

    fun rollSnakesAndLaddersDice(): Result<ActionId> {
        val sl = snakesAndLaddersState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مار و پله» وجود ندارد."))
        if (sl.phase != SnakesAndLaddersPhase.AWAITING_ROLL) {
            return Result.failure(IllegalStateException("در حال حاضر نوبت ریختن تاس نیست."))
        }
        val cmd = SnakesAndLaddersCommand.RollDice(actorPlayerId = localPlayerId)
        val matchNo = completedMatchCount()
        val actionId = ActionId(
            "sl-roll-${activeRoomId()?.value}-m$matchNo-t${sl.turnNumber}-s${sl.rngStep}-${localPlayerId.value.take(20)}"
        )
        return dispatch(actionId, SnakesAndLaddersBinaryCodec.encodeToEnvelope(cmd))
    }

    fun chooseSnakesAndLaddersSwapTarget(targetPlayerId: String?): Result<ActionId> {
        val sl = snakesAndLaddersState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مار و پله» وجود ندارد."))
        if (sl.phase != SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE) {
            return Result.failure(IllegalStateException("در حال حاضر نوبت انتخاب هدف جابه‌جایی نیست."))
        }
        val cmd = SnakesAndLaddersCommand.ChooseSwapTarget(
            actorPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId
        )
        val matchNo = completedMatchCount()
        val actionId = ActionId(
            "sl-swap-${activeRoomId()?.value}-m$matchNo-t${sl.turnNumber}-s${sl.rngStep}-${localPlayerId.value.take(20)}"
        )
        return dispatch(actionId, SnakesAndLaddersBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // Sher Yadet Nare
    // -------------------------------------------------------------------------

    fun useSherYadetNareHint(nowLogicalMs: Long): Result<ActionId> {
        val syn = sherYadetNareState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «شعر یادت نره» وجود ندارد."))
        if (syn.phase != SherYadetNarePhase.AWAITING_ANSWER) {
            return Result.failure(IllegalStateException("در حال حاضر امکان استفاده از راهنما نیست."))
        }
        val cmd = SherYadetNareCommand.UseHint(actorPlayerId = localPlayerId, nowLogicalMs = nowLogicalMs)
        val matchNo = completedMatchCount()
        val actionId = ActionId(
            "syn-hint-${activeRoomId()?.value}-m$matchNo-t${syn.turnNumber}-${localPlayerId.value.take(20)}"
        )
        return dispatch(actionId, SherYadetNareBinaryCodec.encodeToEnvelope(cmd))
    }

    fun submitSherYadetNareChoice(optionIndex: Int, nowLogicalMs: Long): Result<ActionId> {
        val syn = sherYadetNareState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «شعر یادت نره» وجود ندارد."))
        if (syn.phase != SherYadetNarePhase.AWAITING_ANSWER) {
            return Result.failure(IllegalStateException("در حال حاضر امکان ثبت پاسخ نیست."))
        }
        val cmd = SherYadetNareCommand.SubmitChoice(
            actorPlayerId = localPlayerId,
            optionIndex = optionIndex,
            nowLogicalMs = nowLogicalMs
        )
        val matchNo = completedMatchCount()
        val actionId = ActionId(
            "syn-choice-${activeRoomId()?.value}-m$matchNo-t${syn.turnNumber}-${localPlayerId.value.take(20)}"
        )
        return dispatch(actionId, SherYadetNareBinaryCodec.encodeToEnvelope(cmd))
    }

    fun judgeSherYadetNareRecite(outcome: ReciteJudgeOutcome, nowLogicalMs: Long): Result<ActionId> {
        val syn = sherYadetNareState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «شعر یادت نره» وجود ندارد."))
        if (syn.phase != SherYadetNarePhase.AWAITING_ANSWER) {
            return Result.failure(IllegalStateException("در حال حاضر امکان داوری شفاهی نیست."))
        }
        val cmd = SherYadetNareCommand.JudgeReciteOutcome(
            judgePlayerId = localPlayerId,
            outcome = outcome,
            nowLogicalMs = nowLogicalMs
        )
        val matchNo = completedMatchCount()
        val actionId = ActionId(
            "syn-judge-${activeRoomId()?.value}-m$matchNo-t${syn.turnNumber}-${localPlayerId.value.take(20)}"
        )
        return dispatch(actionId, SherYadetNareBinaryCodec.encodeToEnvelope(cmd))
    }

    fun advanceSherYadetNareNextTurn(nowLogicalMs: Long): Result<ActionId> {
        val syn = sherYadetNareState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «شعر یادت نره» وجود ندارد."))
        if (syn.phase != SherYadetNarePhase.TURN_REVEAL) {
            return Result.failure(IllegalStateException("در حال حاضر امکان رفتن به نوبت بعدی نیست."))
        }
        val cmd = SherYadetNareCommand.AdvanceNextTurn(actorPlayerId = localPlayerId, nowLogicalMs = nowLogicalMs)
        val matchNo = completedMatchCount()
        val actionId = ActionId(
            "syn-next-${activeRoomId()?.value}-m$matchNo-t${syn.turnNumber}-${localPlayerId.value.take(20)}"
        )
        return dispatch(actionId, SherYadetNareBinaryCodec.encodeToEnvelope(cmd))
    }

    // -------------------------------------------------------------------------
    // TajerShahr (Phase 44B LAN prep — wired into runtime in Phase 44C)
    // -------------------------------------------------------------------------

    fun dispatchTajerShahrCommand(command: TajerShahrCommand, tagSuffix: String = "cmd"): Result<ActionId> {
        val ts = tajerShahrState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «مونوپولی» وجود ندارد."))
        if (ts.phase == TajerTurnPhase.MATCH_FINISHED) {
            return Result.failure(IllegalStateException("مسابقه «مونوپولی» به پایان رسیده است."))
        }
        val expectedActorId = when (command) {
            is TajerShahrCommand.PlaceAuctionBid,
            TajerShahrCommand.PassAuction -> ts.pendingAuction?.currentBidderId
            TajerShahrCommand.AcceptTrade,
            TajerShahrCommand.RejectTrade -> ts.pendingTrade?.targetPlayerId
            TajerShahrCommand.CancelTrade -> ts.pendingTrade?.proposerId
            else -> ts.activePlayer?.playerId
        } ?: return Result.failure(IllegalStateException("بازیکن فعالی برای این نوبت وجود ندارد."))
        if (expectedActorId != localPlayerId.value) {
            return Result.failure(IllegalStateException("در حال حاضر نوبت شما نیست."))
        }
        val matchNo = completedMatchCount()
        val unique = nextActionId("ts-$tagSuffix-m$matchNo-t${ts.turnNumber}-e${ts.eventSequenceId}")
        return dispatch(unique, TajerShahrCommandCodec.encodeToEnvelope(command))
    }

    // -------------------------------------------------------------------------
    // Chess (Phase 56 — JBCH wire codec)
    // -------------------------------------------------------------------------

    fun dispatchChessCommand(command: ChessCommand, tagSuffix: String = "cmd"): Result<ActionId> {
        val ch = chessState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «شطرنج» وجود ندارد."))
        if (ch.phase == ChessPhase.MATCH_FINISHED) {
            return Result.failure(IllegalStateException("مسابقه «شطرنج» به پایان رسیده است."))
        }
        if (ch.colorOf(localPlayerId) == null) {
            return Result.failure(IllegalStateException("شما عضو این مسابقه شطرنج نیستید."))
        }
        when (command) {
            is ChessCommand.MakeMove -> {
                if (ch.activePlayerId != localPlayerId) {
                    return Result.failure(IllegalStateException("در حال حاضر نوبت شما نیست."))
                }
            }
            is ChessCommand.AcceptDraw, is ChessCommand.DeclineDraw -> {
                val offerer = ch.pendingDrawOfferBy
                    ?: return Result.failure(IllegalStateException("پیشنهاد تساوی فعالی وجود ندارد."))
                if (offerer == localPlayerId) {
                    return Result.failure(IllegalStateException("پیشنهاد تساوی از طرف خودتان ارسال شده است."))
                }
            }
            is ChessCommand.Resign, is ChessCommand.OfferDraw -> Unit
            is ChessCommand.SyncClock -> Unit
            is ChessCommand.SelectVariant -> {
                return Result.failure(IllegalStateException("تغییر گونه بازی فقط پیش از شروع مجاز است."))
            }
        }
        val matchNo = completedMatchCount()
        val unique = nextActionId("ch-$tagSuffix-m$matchNo-s${ch.moveSequenceNumber}")
        return dispatch(unique, ChessWireCodec.encodeToEnvelope(command))
    }

    // -------------------------------------------------------------------------
    // Battleship (Phase 57 — JBBS wire codec, simultaneous placement + actor tag)
    // -------------------------------------------------------------------------

    fun dispatchBattleshipCommand(command: BattleshipCommand, tagSuffix: String = "cmd"): Result<ActionId> {
        val bs = battleshipState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «نبرد دریایی» وجود ندارد."))
        if (bs.phase == BattleshipPhase.MATCH_FINISHED) {
            return Result.failure(IllegalStateException("مسابقه «نبرد دریایی» به پایان رسیده است."))
        }
        if (!bs.isParticipant(localPlayerId)) {
            return Result.failure(IllegalStateException("شما عضو این مسابقه نبرد دریایی نیستید."))
        }
        when (command) {
            is BattleshipCommand.SubmitPlacement -> {
                if (bs.phase != BattleshipPhase.PLACEMENT) {
                    return Result.failure(IllegalStateException("مرحله چیدمان به پایان رسیده است."))
                }
            }
            is BattleshipCommand.FireShot, is BattleshipCommand.FireSalvo, is BattleshipCommand.UseSonar -> {
                if (bs.phase != BattleshipPhase.BATTLE) {
                    return Result.failure(IllegalStateException("هنوز نبرد آغاز نشده است."))
                }
                if (bs.activePlayerId != localPlayerId) {
                    return Result.failure(IllegalStateException("در حال حاضر نوبت شما نیست."))
                }
            }
            is BattleshipCommand.Resign -> Unit
            is BattleshipCommand.SelectVariant -> {
                if (bs.phase != BattleshipPhase.PLACEMENT) {
                    return Result.failure(IllegalStateException("تغییر گونه فقط در مرحله چیدمان مجاز است."))
                }
            }
        }
        val matchNo = completedMatchCount()
        // Include explicit actor marker so simultaneous placement resolves deterministically to sender
        val unique = ActionId(
            "bs-$tagSuffix-m$matchNo-s${bs.sequenceNumber}-actor:${localPlayerId.value}|${nextActionId("seq").value}"
        )
        return dispatch(unique, BattleshipWireCodec.encodeToEnvelope(command))
    }

    // -------------------------------------------------------------------------
    // Flick Football (Phase 58 — JBFB wire codec, deterministic fixed-point physics)
    // -------------------------------------------------------------------------

    fun dispatchFootballCommand(command: FootballCommand, tagSuffix: String = "cmd"): Result<ActionId> {
        val fb = footballState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «فوتبال انگشتی» وجود ندارد."))
        if (fb.phase == FootballPhase.MATCH_FINISHED) {
            return Result.failure(IllegalStateException("مسابقه «فوتبال انگشتی» به پایان رسیده است."))
        }
        if (!fb.isParticipant(localPlayerId)) {
            return Result.failure(IllegalStateException("شما عضو این مسابقه فوتبال انگشتی نیستید."))
        }
        when (command) {
            is FootballCommand.FlickShot -> {
                if (fb.activePlayerId != localPlayerId) {
                    return Result.failure(IllegalStateException("در حال حاضر نوبت شما نیست."))
                }
            }
            is FootballCommand.SelectVariant, is FootballCommand.SelectFormation -> {
                if (fb.turnNumber > 1 || fb.scoreP1 > 0 || fb.scoreP2 > 0) {
                    return Result.failure(IllegalStateException("تغییر تنظیمات فقط در ابتدای مسابقه مجاز است."))
                }
            }
            is FootballCommand.ClockExpired, is FootballCommand.Resign -> Unit
        }
        val matchNo = completedMatchCount()
        val unique = ActionId(
            "fb-$tagSuffix-m$matchNo-s${fb.sequenceNumber}-actor:${localPlayerId.value}|${nextActionId("seq").value}"
        )
        return dispatch(unique, FootballWireCodec.encodeToEnvelope(command))
    }

    // -------------------------------------------------------------------------
    // Bluff (Phase 59 — JBBL wire codec, strict hidden-info redaction)
    // -------------------------------------------------------------------------

    fun dispatchBluffCommand(command: BluffCommand, tagSuffix: String = "cmd"): Result<ActionId> {
        val bl = bluffState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «بلوف» وجود ندارد."))
        if (bl.phase == BluffPhase.MATCH_FINISHED) {
            return Result.failure(IllegalStateException("مسابقه «بلوف» به پایان رسیده است."))
        }
        if (!bl.isParticipant(localPlayerId)) {
            return Result.failure(IllegalStateException("شما عضو این مسابقه بلوف نیستید."))
        }
        when (command) {
            is BluffCommand.PlayClaim, is BluffCommand.CallBluff, is BluffCommand.PassTurn -> {
                if (bl.activePlayerId != localPlayerId) {
                    return Result.failure(IllegalStateException("در حال حاضر نوبت شما نیست."))
                }
            }
            is BluffCommand.SelectVariant -> {
                if (bl.turnNumber > 1 || bl.centerPileCount > 0) {
                    return Result.failure(IllegalStateException("تغییر گونه فقط در ابتدای مسابقه مجاز است."))
                }
            }
            is BluffCommand.AcknowledgeReveal -> Unit
        }
        val matchNo = completedMatchCount()
        val unique = ActionId(
            "bluff-$tagSuffix-m$matchNo-s${bl.sequenceNumber}-actor:${localPlayerId.value}|${nextActionId("seq").value}"
        )
        return dispatch(unique, BluffWireCodec.encodeToEnvelope(command))
    }

    // -------------------------------------------------------------------------
    // Trivia (Phase 60 — JBTR wire codec, simultaneous LAN quiz)
    // -------------------------------------------------------------------------

    fun dispatchTriviaCommand(command: TriviaCommand, tagSuffix: String = "cmd"): Result<ActionId> {
        val tr = triviaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «اطلاعات عمومی» وجود ندارد."))
        if (tr.phase == TriviaPhase.MATCH_FINISHED) {
            return Result.failure(IllegalStateException("مسابقه «اطلاعات عمومی» به پایان رسیده است."))
        }
        if (localPlayerId !in tr.playersById) {
            return Result.failure(IllegalStateException("شما عضو این مسابقه نیستید."))
        }
        when (command) {
            is TriviaCommand.PickCategory -> {
                if (tr.categoryPickerPlayerId != localPlayerId) {
                    return Result.failure(IllegalStateException("نوبت انتخاب موضوع با بازیکن دیگری است."))
                }
            }
            is TriviaCommand.SubmitAnswer, is TriviaCommand.UseLifeline -> {
                if (tr.phase != TriviaPhase.QUESTION_ACTIVE) {
                    return Result.failure(IllegalStateException("سوال فعالی وجود ندارد."))
                }
            }
            is TriviaCommand.SelectVariant -> {
                if (tr.currentQuestionIndex > 0) {
                    return Result.failure(IllegalStateException("تغییر گونه فقط در ابتدای مسابقه مجاز است."))
                }
            }
            is TriviaCommand.AdvanceRound, is TriviaCommand.TimeoutRound -> Unit
        }
        val matchNo = completedMatchCount()
        val unique = ActionId(
            "trivia-$tagSuffix-m$matchNo-q${tr.currentQuestionIndex}-s${tr.sequenceNumber}-actor:${localPlayerId.value}|${nextActionId("seq").value}"
        )
        return dispatch(unique, TriviaWireCodec.encodeToEnvelope(command))
    }

    // -------------------------------------------------------------------------
    // Gol ya Pooch (Phase 61 — JBGP wire codec, strict hiddenGolHandIndex redaction)
    // -------------------------------------------------------------------------

    fun dispatchGolYaPoochCommand(command: GolYaPoochCommand, tagSuffix: String = "cmd"): Result<ActionId> {
        val gp = golYaPoochState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «گل یا پوچ» وجود ندارد."))
        if (gp.phase == GolYaPoochPhase.MATCH_FINISHED) {
            return Result.failure(IllegalStateException("مسابقه «گل یا پوچ» به پایان رسیده است."))
        }
        if (!gp.isParticipant(localPlayerId)) {
            return Result.failure(IllegalStateException("شما عضو این مسابقه نیستید."))
        }
        when (command) {
            is GolYaPoochCommand.HideGol -> {
                if (gp.phase != GolYaPoochPhase.HIDING || !gp.isOnHidingSide(localPlayerId)) {
                    return Result.failure(IllegalStateException("الان نوبت پنهان کردن گُل توسط شما نیست."))
                }
            }
            is GolYaPoochCommand.GuessGol, is GolYaPoochCommand.EliminatePooch -> {
                if (gp.phase != GolYaPoochPhase.GUESSING || !gp.isOnGuessingSide(localPlayerId)) {
                    return Result.failure(IllegalStateException("الان نوبت حدس زدن شما نیست."))
                }
            }
            is GolYaPoochCommand.SelectVariant -> {
                if (gp.roundNumber > 1 || gp.history.isNotEmpty()) {
                    return Result.failure(IllegalStateException("تغییر گونه فقط در ابتدای مسابقه مجاز است."))
                }
            }
            is GolYaPoochCommand.NextRound -> Unit
        }
        val matchNo = completedMatchCount()
        val unique = ActionId(
            "golyapooch-$tagSuffix-m$matchNo-r${gp.roundNumber}-s${gp.sequenceNumber}-actor:${localPlayerId.value}|${nextActionId("seq").value}"
        )
        return dispatch(unique, GolYaPoochWireCodec.encodeToEnvelope(command))
    }

    // -------------------------------------------------------------------------
    // Daberna (Phase 62 — JBDB wire codec, authoritative tile bag)
    // -------------------------------------------------------------------------

    fun dispatchDabernaCommand(command: DabernaCommand, tagSuffix: String = "cmd"): Result<ActionId> {
        val db = dabernaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «دبرنا» وجود ندارد."))
        if (db.phase == DabernaPhase.MATCH_FINISHED) {
            return Result.failure(IllegalStateException("مسابقه «دبرنا» به پایان رسیده است."))
        }
        if (!db.isParticipant(localPlayerId)) {
            return Result.failure(IllegalStateException("شما عضو این مسابقه نیستید."))
        }
        if (command is DabernaCommand.SelectVariant && db.drawnNumbers.isNotEmpty()) {
            return Result.failure(IllegalStateException("تغییر گونه فقط پیش از کشیدن اولین مهره مجاز است."))
        }
        val matchNo = completedMatchCount()
        val unique = ActionId(
            "daberna-$tagSuffix-m$matchNo-d${db.drawnNumbers.size}-s${db.sequenceNumber}-actor:${localPlayerId.value}|${nextActionId("seq").value}"
        )
        return dispatch(unique, DabernaWireCodec.encodeToEnvelope(command))
    }

    // -------------------------------------------------------------------------
    // Kahroba / Splendor (Phase 63 — JBKH wire codec, blind-reserve redaction)
    // -------------------------------------------------------------------------

    fun dispatchKahrobaCommand(command: KahrobaCommand, tagSuffix: String = "cmd"): Result<ActionId> {
        val kh = kahrobaState()
            ?: return Result.failure(IllegalStateException("مسابقه فعال «کهربا» وجود ندارد."))
        if (kh.phase == KahrobaPhase.MATCH_FINISHED) {
            return Result.failure(IllegalStateException("مسابقه «کهربا» به پایان رسیده است."))
        }
        if (!kh.isParticipant(localPlayerId)) {
            return Result.failure(IllegalStateException("شما عضو این مسابقه نیستید."))
        }
        if (command is KahrobaCommand.SelectVariant && kh.sequenceNumber > 0L) {
            return Result.failure(IllegalStateException("تغییر گونه فقط پیش از اولین حرکت مجاز است."))
        }
        if (command !is KahrobaCommand.SelectVariant &&
            command !is KahrobaCommand.SelectNoble &&
            kh.activePlayerId != localPlayerId
        ) {
            return Result.failure(IllegalStateException("الان نوبت شما نیست."))
        }
        val matchNo = completedMatchCount()
        val unique = ActionId(
            "kahroba-$tagSuffix-m$matchNo-s${kh.sequenceNumber}-actor:${localPlayerId.value}|${nextActionId("seq").value}"
        )
        return dispatch(unique, KahrobaWireCodec.encodeToEnvelope(command))
    }

    private fun dispatch(actionId: ActionId, envelope: VersionedPayloadEnvelope): Result<ActionId> {
        enqueueCommand(actionId, envelope)
        publishSnapshot()
        return Result.success(actionId)
    }
}
