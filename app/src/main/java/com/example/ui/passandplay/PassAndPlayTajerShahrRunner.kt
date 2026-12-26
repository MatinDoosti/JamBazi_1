package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrBot
import com.example.game.tajershahr.TajerShahrCommand
import com.example.game.tajershahr.TajerShahrState
import com.example.game.tajershahr.TajerShahrStateMachine
import com.example.game.tajershahr.TajerTurnPhase
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * اجرای آفلاین تک‌گوشی و تک‌نفره با هوش مصنوعی برای بازی ۴۰‌خانه‌ای «مونوپولی».
 * تمام قواعد، مزایده، معامله، زندان، رهن، بدهی و ربات را مستقیماً به
 * [TajerShahrStateMachine] و [TajerShahrBot] می‌سپارد.
 */
internal class PassAndPlayTajerShahrRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: TajerRulesConfig = TajerRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val nextContext: () -> GameSessionContext,
    private val nextActionId: (String) -> ActionId,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = TajerShahrStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed
    )

    val state: TajerShahrState
        get() = sm.state

    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        val fallbackPid = orderedPlayerIds.firstOrNull() ?: PlayerId("pnp_0")
        val actorId = st.actingPlayerId?.let { PlayerId(it) } ?: fallbackPid
        return PassAndPlayRunnerRouting(
            activePlayerId = actorId,
            pendingPrivacyPlayerId = null,
            secretContextKey = null,
            modeLabelFa = when (st.phase) {
                TajerTurnPhase.AWAITING_ROLL -> if (actorId in botPlayerIds) "نوبت ربات" else "تاس بریز"
                TajerTurnPhase.AWAITING_BUY_DECISION -> "خرید یا مزایده"
                TajerTurnPhase.AWAITING_AUCTION -> "مزایده زنده"
                TajerTurnPhase.AWAITING_TRADE_RESPONSE -> "پاسخ به معامله"
                TajerTurnPhase.AWAITING_DEBT_RESOLUTION -> "تسویه بدهی"
                TajerTurnPhase.AWAITING_END_TURN -> "مدیریت و پایان نوبت"
                TajerTurnPhase.MATCH_FINISHED -> "پایان مسابقه"
            },
            isMatchFinished = st.phase == TajerTurnPhase.MATCH_FINISHED
        )
    }

    fun rollDice() = apply(TajerShahrCommand.RollDice)
    fun buyProperty() = apply(TajerShahrCommand.BuyProperty)
    fun skipBuyProperty() = apply(TajerShahrCommand.SkipBuyProperty)
    fun startAuction() = apply(TajerShahrCommand.StartAuction)
    fun placeAuctionBid(amount: Int) = apply(TajerShahrCommand.PlaceAuctionBid(amount))
    fun passAuction() = apply(TajerShahrCommand.PassAuction)
    fun proposeTrade(
        targetPlayerId: String,
        offeredTileIds: List<Int>,
        requestedTileIds: List<Int>,
        offeredCash: Int,
        requestedCash: Int
    ) = apply(
        TajerShahrCommand.ProposeTrade(
            targetPlayerId = targetPlayerId,
            offeredTileIds = offeredTileIds,
            requestedTileIds = requestedTileIds,
            offeredCash = offeredCash,
            requestedCash = requestedCash
        )
    )
    fun acceptTrade() = apply(TajerShahrCommand.AcceptTrade)
    fun rejectTrade() = apply(TajerShahrCommand.RejectTrade)
    fun cancelTrade() = apply(TajerShahrCommand.CancelTrade)
    fun buildHouse(tileIndex: Int) = apply(TajerShahrCommand.BuildHouse(tileIndex))
    fun sellHouse(tileIndex: Int) = apply(TajerShahrCommand.SellHouse(tileIndex))
    fun mortgageProperty(tileIndex: Int) = apply(TajerShahrCommand.MortgageProperty(tileIndex))
    fun unmortgageProperty(tileIndex: Int) = apply(TajerShahrCommand.UnmortgageProperty(tileIndex))
    fun payJailFine() = apply(TajerShahrCommand.PayJailFine)
    fun useJailFreeCard() = apply(TajerShahrCommand.UseJailFreeCard)
    fun payDebt() = apply(TajerShahrCommand.PayDebt)
    fun declareBankruptcy() = apply(TajerShahrCommand.DeclareBankruptcy)
    fun endTurn() = apply(TajerShahrCommand.EndTurn)

    fun stepBotIfNeeded(): Boolean {
        val st = sm.state
        if (st.phase == TajerTurnPhase.MATCH_FINISHED) return false
        val actingId = st.actingPlayerId ?: return false
        if (PlayerId(actingId) !in botPlayerIds) return false
        val cmd = TajerShahrBot.chooseCommand(st, actingId, botDifficulty) ?: return false
        val outcome = sm.applyCommandForPlayer(actingId, cmd)
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    private fun apply(command: TajerShahrCommand) {
        onOutcome(sm.applyCommand(nextContext(), nextActionId("ts"), command))
    }
}
