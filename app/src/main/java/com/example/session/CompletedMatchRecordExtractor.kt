package com.example.session

import com.example.core.gameapi.GameRegistry
import com.example.domain.model.BotDifficulty
import com.example.domain.model.MatchOutcomeAttribution
import com.example.domain.model.MatchPlayMode
import com.example.domain.model.PartyMatchPlayerRecord
import com.example.domain.model.PartyMatchRecord
import com.example.domain.model.PlayerMatchRecord
import com.example.game.bot.BotPlayerCatalog
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipPhase
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffPhase
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaPhase
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.daberna.DabernaConstants
import com.example.game.daberna.DabernaPhase
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaPhase
import com.example.game.trivia.TriviaRulesEngine
import com.example.game.football.FootballConstants
import com.example.game.football.FootballPhase
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chess.ChessConstants
import com.example.game.chess.ChessPhase
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesPhase
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.hokm.HokmConstants
import com.example.game.hokm.HokmPhase
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.narrator.MafiaNarratorState
import com.example.game.mafia.narrator.NarratorPhase
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschPhase
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimePhase
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyRoundPhase
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.tajershahr.TajerTurnPhase
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoPhase
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiPhase
import com.example.governance.PlayerId

/**
 * استخراج‌کننده یکنواخت رکورد مسابقه پایان‌یافته برای ذخیره در «جام دورهمی و آمار» (تمامی ۹ بازی).
 */
object CompletedMatchRecordExtractor {

    fun extractIfFinished(
        snapshot: LiveSessionUiSnapshot,
        gameRegistry: GameRegistry,
        finishedAtEpochMs: Long = System.currentTimeMillis()
    ): PartyMatchRecord? {
        val room = snapshot.roomState
        val roomId = (snapshot.roomId ?: room.roomId)?.value ?: return null

        val extracted: Triple<String, List<PlayerMatchStanding>, Map<PlayerId, GameParticipantSnapshot>>? = when {
            snapshot.activeEsmFamilState?.phase == EsmFamilRoundPhase.MATCH_FINISHED ->
                Triple(EsmFamilConstants.GAME_ID, snapshot.activeEsmFamilState.standings, snapshot.activeEsmFamilState.participants)
            snapshot.activeDotsAndBoxesState?.phase == DotsAndBoxesPhase.MATCH_FINISHED ->
                Triple(DotsAndBoxesConstants.GAME_ID, snapshot.activeDotsAndBoxesState.standings, snapshot.activeDotsAndBoxesState.participants)
            snapshot.activeSpyState?.phase == SpyRoundPhase.MATCH_FINISHED ->
                Triple(SpyConstants.GAME_ID, snapshot.activeSpyState.standings, snapshot.activeSpyState.participants)
            snapshot.activeCodenamesState?.phase == CodenamesPhase.MATCH_FINISHED ->
                Triple(CodenamesConstants.GAME_ID, snapshot.activeCodenamesState.standings, snapshot.activeCodenamesState.participants)
            snapshot.activeUnoState?.phase == UnoPhase.MATCH_FINISHED ->
                Triple(UnoConstants.GAME_ID, snapshot.activeUnoState.standings, emptyMap())
            snapshot.activeHaftKhabisState?.phase == HaftKhabisPhase.MATCH_FINISHED ->
                Triple(HaftKhabisConstants.GAME_ID, snapshot.activeHaftKhabisState.standings, emptyMap())
            snapshot.activeChaharBargState?.phase == ChaharBargPhase.MATCH_FINISHED ->
                Triple(ChaharBargConstants.GAME_ID, snapshot.activeChaharBargState.standings, emptyMap())
            snapshot.activeHokmState?.phase == HokmPhase.MATCH_FINISHED ->
                Triple(HokmConstants.GAME_ID, snapshot.activeHokmState.standings, emptyMap())
            snapshot.activeKhafashiState?.phase == KhafashiPhase.MATCH_FINISHED ->
                Triple(KhafashiConstants.GAME_ID, snapshot.activeKhafashiState.standings, snapshot.activeKhafashiState.participants)
            snapshot.activeYogiState?.phase == YogiPhase.MATCH_FINISHED ->
                Triple(YogiConstants.GAME_ID, snapshot.activeYogiState.standings, snapshot.activeYogiState.participants)
            snapshot.activeMenschState?.phase == MenschPhase.MATCH_OVER ->
                Triple(MenschConstants.GAME_ID, snapshot.activeMenschState.standings, snapshot.activeMenschState.participants)
            snapshot.activeMafiaState?.phase == MafiaPhase.FINISHED ->
                Triple(MafiaConstants.GAME_ID, snapshot.activeMafiaState.standings, snapshot.activeMafiaState.participants)
            snapshot.activePantomimeState?.phase == PantomimePhase.MATCH_FINISHED ->
                Triple(PantomimeConstants.GAME_ID, snapshot.activePantomimeState.playerStandings, snapshot.activePantomimeState.participants)
            snapshot.activeSnakesAndLaddersState?.phase == SnakesAndLaddersPhase.MATCH_FINISHED ->
                Triple(SnakesAndLaddersConstants.GAME_ID, snapshot.activeSnakesAndLaddersState.standings, snapshot.activeSnakesAndLaddersState.participants)
            snapshot.activeSherYadetNareState?.phase == SherYadetNarePhase.MATCH_FINISHED ->
                Triple(SherYadetNareConstants.GAME_ID, snapshot.activeSherYadetNareState.standings, snapshot.activeSherYadetNareState.participants)
            snapshot.activeTajerShahrState?.phase == TajerTurnPhase.MATCH_FINISHED ->
                Triple(TajerShahrConstants.GAME_ID, snapshot.activeTajerShahrState.toPlayerMatchStandings(), snapshot.activeTajerShahrState.participants)
            snapshot.activeChessState?.phase == ChessPhase.MATCH_FINISHED ->
                Triple(ChessConstants.GAME_ID, snapshot.activeChessState.standings, snapshot.activeChessState.participants)
            snapshot.activeBattleshipState?.phase == BattleshipPhase.MATCH_FINISHED ->
                Triple(
                    BattleshipConstants.GAME_ID,
                    snapshot.activeBattleshipState.standings,
                    snapshot.activeBattleshipState.participants.associateBy { it.playerId }
                )
            snapshot.activeFootballState?.phase == FootballPhase.MATCH_FINISHED ->
                Triple(
                    FootballConstants.GAME_ID,
                    snapshot.activeFootballState.standings,
                    snapshot.activeFootballState.participants.associateBy { it.playerId }
                )
            snapshot.activeBluffState?.phase == BluffPhase.MATCH_FINISHED ->
                Triple(
                    BluffConstants.GAME_ID,
                    snapshot.activeBluffState.standings,
                    snapshot.activeBluffState.participants.associateBy { it.playerId }
                )
            snapshot.activeTriviaState?.phase == TriviaPhase.MATCH_FINISHED ->
                Triple(
                    TriviaConstants.GAME_ID,
                    TriviaRulesEngine.toPlayerMatchStandings(snapshot.activeTriviaState.standings),
                    snapshot.activeTriviaState.participants.associateBy { it.playerId }
                )
            snapshot.activeGolYaPoochState?.phase == GolYaPoochPhase.MATCH_FINISHED ->
                Triple(
                    GolYaPoochConstants.GAME_ID,
                    snapshot.activeGolYaPoochState.standings,
                    snapshot.activeGolYaPoochState.participants.associateBy { it.playerId }
                )
            snapshot.activeDabernaState?.phase == DabernaPhase.MATCH_FINISHED ->
                Triple(
                    DabernaConstants.GAME_ID,
                    snapshot.activeDabernaState.standings,
                    snapshot.activeDabernaState.participants.associateBy { it.playerId }
                )
            snapshot.activeKahrobaState?.phase == KahrobaPhase.MATCH_FINISHED ->
                Triple(
                    KahrobaConstants.GAME_ID,
                    snapshot.activeKahrobaState.standings,
                    snapshot.activeKahrobaState.participants.associateBy { it.playerId }
                )
            else -> null
        }

        val (gameId, standings, participants) = extracted ?: return null
        if (standings.isEmpty()) return null

        val titleFa = gameRegistry.findById(gameId)?.metadata?.titleFa ?: gameId
        val matchKey = "$roomId:$gameId:m${room.completedMatchCount}"
        val players = standings.map { st ->
            val name = participants[st.playerId]?.displayName
                ?: room.participants[st.playerId]?.displayName
                ?: st.playerId.value
            val avatarToken = snapshot.participantAvatars[st.playerId]
                ?: if (st.playerId == snapshot.localPlayerId) snapshot.localAvatarToken else ""
            PartyMatchPlayerRecord(
                playerId = st.playerId.value,
                displayNameFa = name,
                avatarToken = avatarToken,
                totalScore = st.totalScore,
                rank = st.rank,
                isWinner = st.rank == 1
            )
        }
        return PartyMatchRecord(
            matchKey = matchKey,
            roomId = roomId,
            gameId = gameId,
            gameTitleFa = titleFa,
            finishedAtEpochMs = finishedAtEpochMs,
            players = players
        )
    }

    /**
     * استخراج رکورد یکپارچه پروفایل بازیکن از یک نشست زنده پایان‌یافته (تک‌نفره با ربات یا شبکه محلی).
     */
    fun extractPlayerMatchRecord(
        snapshot: LiveSessionUiSnapshot,
        activeBotDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        completedAtEpochMs: Long = System.currentTimeMillis()
    ): PlayerMatchRecord? {
        val room = snapshot.roomState
        val roomId = (snapshot.roomId ?: room.roomId)?.value ?: return null
        val extracted = extractGameStandings(snapshot) ?: return null
        val (gameId, standings, participants) = extracted
        if (standings.isEmpty()) return null

        val matchId = "$roomId:$gameId:m${room.completedMatchCount}"
        val hasBotPlayer = standings.any { BotPlayerCatalog.isBotPlayerId(it.playerId) } ||
            room.participants.keys.any { BotPlayerCatalog.isBotPlayerId(it) }
        val mode = if (hasBotPlayer) MatchPlayMode.SOLO_AI else MatchPlayMode.LOCAL_NETWORK
        val localPlayerId = snapshot.localPlayerId
        val winners = standings.filter { it.rank == 1 }
        val didLocalWin = winners.any { it.playerId == localPlayerId }
        val winnerDisplayName = winners
            .map { st ->
                participants[st.playerId]?.displayName
                    ?: room.participants[st.playerId]?.displayName
                    ?: st.playerId.value
            }
            .distinct()
            .joinToString(" و ")
            .ifBlank { "—" }

        return PlayerMatchRecord(
            matchId = matchId,
            gameId = gameId,
            mode = mode,
            didLocalPlayerWin = didLocalWin,
            winnerDisplayName = winnerDisplayName,
            playerCount = standings.size.coerceAtLeast(1),
            botDifficulty = if (mode == MatchPlayMode.SOLO_AI) activeBotDifficulty else null,
            completedAtEpochMs = completedAtEpochMs,
            attribution = if (didLocalWin) {
                MatchOutcomeAttribution.PERSONAL_WIN
            } else {
                MatchOutcomeAttribution.PERSONAL_LOSS
            }
        )
    }

    /**
     * استخراج رکورد یکپارچه دورهمی از یک نشست Pass-and-Play پایان‌یافته.
     * این مسابقات به صورت گروهی ([MatchOutcomeAttribution.GROUP_SHARED]) ثبت می‌شوند تا
     * نرخ برد، نوار پیروزی و دستاوردهای برد شخصی مالک دستگاه را دستکاری نکنند.
     */
    fun extractPassAndPlayMatchRecord(
        matchId: String,
        gameId: String,
        snapshot: LiveSessionUiSnapshot,
        playerNames: Map<PlayerId, String>,
        orderedPlayerIds: List<PlayerId>,
        completedAtEpochMs: Long = System.currentTimeMillis(),
        isSoloAi: Boolean = false,
        botDifficulty: BotDifficulty? = null,
        humanPlayerId: PlayerId? = null,
        mafiaNarratorState: MafiaNarratorState? = null
    ): PlayerMatchRecord? {
        if (gameId == MafiaConstants.GAME_ID &&
            mafiaNarratorState != null &&
            mafiaNarratorState.phase == NarratorPhase.MATCH_FINISHED
        ) {
            val winnerFaction = mafiaNarratorState.winnerFaction
            val winnerNames = if (winnerFaction != null) {
                mafiaNarratorState.players
                    .filter { it.faction == winnerFaction }
                    .map { it.displayName.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            } else {
                emptyList()
            }
            val winnerDisplayName = when {
                winnerNames.isNotEmpty() -> winnerNames.joinToString(" و ")
                winnerFaction != null -> "تیم ${winnerFaction.titleFa}"
                else -> "—"
            }.ifBlank { "—" }
            val resolvedParticipants = mafiaNarratorState.players
                .map { it.displayName.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            return PlayerMatchRecord(
                matchId = matchId,
                gameId = gameId,
                mode = MatchPlayMode.PASS_AND_PLAY,
                didLocalPlayerWin = false,
                winnerDisplayName = winnerDisplayName,
                playerCount = maxOf(mafiaNarratorState.players.size, orderedPlayerIds.size, 1),
                botDifficulty = null,
                completedAtEpochMs = completedAtEpochMs,
                attribution = MatchOutcomeAttribution.GROUP_SHARED,
                participantNames = resolvedParticipants
            )
        }

        val extracted = extractGameStandings(snapshot)
        val standings = extracted?.second.orEmpty()
        val participants = extracted?.third.orEmpty()

        val winners = standings.filter { it.rank == 1 }
        val winnerDisplayName = when {
            winners.isNotEmpty() -> winners.map { st ->
                playerNames[st.playerId]
                    ?: participants[st.playerId]?.displayName
                    ?: st.playerId.value
            }.distinct().joinToString(" و ")
            gameId == MafiaConstants.GAME_ID && snapshot.activeMafiaState?.winnerTeam != null ->
                "تیم ${snapshot.activeMafiaState.winnerTeam.titleFa}"
            else -> "—"
        }.ifBlank { "—" }

        val resolvedParticipants = when {
            orderedPlayerIds.isNotEmpty() -> orderedPlayerIds.mapNotNull { id ->
                (playerNames[id] ?: participants[id]?.displayName ?: id.value)
                    .trim()
                    .takeIf { it.isNotEmpty() }
            }
            standings.isNotEmpty() -> standings.mapNotNull { st ->
                (playerNames[st.playerId] ?: participants[st.playerId]?.displayName ?: st.playerId.value)
                    .trim()
                    .takeIf { it.isNotEmpty() }
            }
            else -> emptyList()
        }.distinct()

        val resolvedCount = maxOf(standings.size, orderedPlayerIds.size, 1)
        val effectiveHumanId = humanPlayerId ?: orderedPlayerIds.firstOrNull()
        val didHumanWin = isSoloAi && effectiveHumanId != null && winners.any { it.playerId == effectiveHumanId }
        return PlayerMatchRecord(
            matchId = matchId,
            gameId = gameId,
            mode = if (isSoloAi) MatchPlayMode.SOLO_AI else MatchPlayMode.PASS_AND_PLAY,
            didLocalPlayerWin = didHumanWin,
            winnerDisplayName = winnerDisplayName,
            playerCount = resolvedCount,
            botDifficulty = if (isSoloAi) (botDifficulty ?: BotDifficulty.MEDIUM) else null,
            completedAtEpochMs = completedAtEpochMs,
            attribution = when {
                !isSoloAi -> MatchOutcomeAttribution.GROUP_SHARED
                didHumanWin -> MatchOutcomeAttribution.PERSONAL_WIN
                else -> MatchOutcomeAttribution.PERSONAL_LOSS
            },
            participantNames = resolvedParticipants
        )
    }

    private fun extractGameStandings(
        snapshot: LiveSessionUiSnapshot
    ): Triple<String, List<PlayerMatchStanding>, Map<PlayerId, GameParticipantSnapshot>>? = when {
        snapshot.activeEsmFamilState?.phase == EsmFamilRoundPhase.MATCH_FINISHED ->
            Triple(EsmFamilConstants.GAME_ID, snapshot.activeEsmFamilState.standings, snapshot.activeEsmFamilState.participants)
        snapshot.activeDotsAndBoxesState?.phase == DotsAndBoxesPhase.MATCH_FINISHED ->
            Triple(DotsAndBoxesConstants.GAME_ID, snapshot.activeDotsAndBoxesState.standings, snapshot.activeDotsAndBoxesState.participants)
        snapshot.activeSpyState?.phase == SpyRoundPhase.MATCH_FINISHED ->
            Triple(SpyConstants.GAME_ID, snapshot.activeSpyState.standings, snapshot.activeSpyState.participants)
        snapshot.activeCodenamesState?.phase == CodenamesPhase.MATCH_FINISHED ->
            Triple(CodenamesConstants.GAME_ID, snapshot.activeCodenamesState.standings, snapshot.activeCodenamesState.participants)
        snapshot.activeUnoState?.phase == UnoPhase.MATCH_FINISHED ->
            Triple(UnoConstants.GAME_ID, snapshot.activeUnoState.standings, emptyMap())
        snapshot.activeHaftKhabisState?.phase == HaftKhabisPhase.MATCH_FINISHED ->
            Triple(HaftKhabisConstants.GAME_ID, snapshot.activeHaftKhabisState.standings, emptyMap())
        snapshot.activeChaharBargState?.phase == ChaharBargPhase.MATCH_FINISHED ->
            Triple(ChaharBargConstants.GAME_ID, snapshot.activeChaharBargState.standings, emptyMap())
        snapshot.activeHokmState?.phase == HokmPhase.MATCH_FINISHED ->
            Triple(HokmConstants.GAME_ID, snapshot.activeHokmState.standings, emptyMap())
        snapshot.activeKhafashiState?.phase == KhafashiPhase.MATCH_FINISHED ->
            Triple(KhafashiConstants.GAME_ID, snapshot.activeKhafashiState.standings, snapshot.activeKhafashiState.participants)
        snapshot.activeYogiState?.phase == YogiPhase.MATCH_FINISHED ->
            Triple(YogiConstants.GAME_ID, snapshot.activeYogiState.standings, snapshot.activeYogiState.participants)
        snapshot.activeMenschState?.phase == MenschPhase.MATCH_OVER ->
            Triple(MenschConstants.GAME_ID, snapshot.activeMenschState.standings, snapshot.activeMenschState.participants)
        snapshot.activeMafiaState?.phase == MafiaPhase.FINISHED ->
            Triple(MafiaConstants.GAME_ID, snapshot.activeMafiaState.standings, snapshot.activeMafiaState.participants)
        snapshot.activePantomimeState?.phase == PantomimePhase.MATCH_FINISHED ->
            Triple(PantomimeConstants.GAME_ID, snapshot.activePantomimeState.playerStandings, snapshot.activePantomimeState.participants)
        snapshot.activeSnakesAndLaddersState?.phase == SnakesAndLaddersPhase.MATCH_FINISHED ->
            Triple(SnakesAndLaddersConstants.GAME_ID, snapshot.activeSnakesAndLaddersState.standings, snapshot.activeSnakesAndLaddersState.participants)
        snapshot.activeSherYadetNareState?.phase == SherYadetNarePhase.MATCH_FINISHED ->
            Triple(SherYadetNareConstants.GAME_ID, snapshot.activeSherYadetNareState.standings, snapshot.activeSherYadetNareState.participants)
        snapshot.activeTajerShahrState?.phase == TajerTurnPhase.MATCH_FINISHED ->
            Triple(TajerShahrConstants.GAME_ID, snapshot.activeTajerShahrState.toPlayerMatchStandings(), snapshot.activeTajerShahrState.participants)
        snapshot.activeChessState?.phase == ChessPhase.MATCH_FINISHED ->
            Triple(ChessConstants.GAME_ID, snapshot.activeChessState.standings, snapshot.activeChessState.participants)
        snapshot.activeBattleshipState?.phase == BattleshipPhase.MATCH_FINISHED ->
            Triple(
                BattleshipConstants.GAME_ID,
                snapshot.activeBattleshipState.standings,
                snapshot.activeBattleshipState.participants.associateBy { it.playerId }
            )
        snapshot.activeFootballState?.phase == FootballPhase.MATCH_FINISHED ->
            Triple(
                FootballConstants.GAME_ID,
                snapshot.activeFootballState.standings,
                snapshot.activeFootballState.participants.associateBy { it.playerId }
            )
        snapshot.activeBluffState?.phase == BluffPhase.MATCH_FINISHED ->
            Triple(
                BluffConstants.GAME_ID,
                snapshot.activeBluffState.standings,
                snapshot.activeBluffState.participants.associateBy { it.playerId }
            )
        snapshot.activeTriviaState?.phase == TriviaPhase.MATCH_FINISHED ->
            Triple(
                TriviaConstants.GAME_ID,
                TriviaRulesEngine.toPlayerMatchStandings(snapshot.activeTriviaState.standings),
                snapshot.activeTriviaState.participants.associateBy { it.playerId }
            )
        snapshot.activeGolYaPoochState?.phase == GolYaPoochPhase.MATCH_FINISHED ->
            Triple(
                GolYaPoochConstants.GAME_ID,
                snapshot.activeGolYaPoochState.standings,
                snapshot.activeGolYaPoochState.participants.associateBy { it.playerId }
            )
        snapshot.activeKahrobaState?.phase == KahrobaPhase.MATCH_FINISHED ->
            Triple(
                KahrobaConstants.GAME_ID,
                snapshot.activeKahrobaState.standings,
                snapshot.activeKahrobaState.participants.associateBy { it.playerId }
            )
        else -> null
    }
}
