package com.example.session

import com.example.core.util.PersianDigits
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipPhase
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffPhase
import com.example.game.bot.BotPlayerCatalog
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chess.ChessConstants
import com.example.game.chess.ChessPhase
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesPhase
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.daberna.DabernaConstants
import com.example.game.daberna.DabernaPhase
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.game.football.FootballConstants
import com.example.game.football.FootballPhase
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.hokm.HokmConstants
import com.example.game.hokm.HokmPhase
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaPhase
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaPhase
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
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaRulesEngine
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoPhase
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiPhase
import com.example.governance.PlayerId
import kotlin.math.abs

/**
 * ورودی استاندارد هر بازیکن برای نمایش روی سکوی قهرمانی یکپارچه (`UnifiedVictoryPodiumCard`).
 */
data class PodiumPlayerEntry(
    val playerId: PlayerId,
    val displayNameFa: String,
    val avatarToken: String? = null,
    val score: Int,
    val scoreLabelFa: String = "${PersianDigits.format(score)} امتیاز",
    val rank: Int,
    val isBot: Boolean = false
)

/**
 * نشان و عنوان طنز/رقابتی پایان مسابقه که به‌صورت قطعی از روی نوع بازی و جدول امتیاز محاسبه می‌شود.
 */
data class MatchAwardBadge(
    val id: String,
    val titleFa: String,
    val recipientPlayerId: PlayerId?,
    val recipientNameFa: String,
    val iconEmoji: String
)

/**
 * بسته کامل سکوی قهرمانی برای نمایش در تمامی ۲۴ بازی (LAN، تک‌نفره و Pass-and-Play).
 */
data class UnifiedVictoryPodiumPayload(
    val gameId: String,
    val entries: List<PodiumPlayerEntry>,
    val awards: List<MatchAwardBadge>,
    val isSharedFirstPlace: Boolean
)

/**
 * حل‌کننده قطعی و بدون وابستگی اندروید برای انتخاب عناوین جذاب پایان مسابقه و استخراج
 * داده‌های سکوی قهرمانی از تمام ۲۴ بازی ثبت‌شده در جمع‌بازی.
 */
object MatchAwardResolver {

    fun resolveAwards(
        gameId: String,
        entries: List<PodiumPlayerEntry>
    ): List<MatchAwardBadge> {
        if (entries.isEmpty()) return emptyList()
        val sorted = entries.sortedWith(compareBy<PodiumPlayerEntry>({ it.rank }, { -it.score }))
        val winners = sorted.filter { it.rank == 1 }
        if (winners.isEmpty()) return emptyList()

        val awards = ArrayList<MatchAwardBadge>(2)
        val (championTitle, championEmoji) = championAwardFor(gameId)

        if (winners.size >= 2) {
            val sharedNames = winners.joinToString(" و ") { cleanShortName(it.displayNameFa) }
            awards += MatchAwardBadge(
                id = "shared_champion",
                titleFa = "قهرمان مشترک",
                recipientPlayerId = null,
                recipientNameFa = sharedNames,
                iconEmoji = "🤝"
            )
            awards += MatchAwardBadge(
                id = "game_champion",
                titleFa = championTitle,
                recipientPlayerId = winners.first().playerId,
                recipientNameFa = sharedNames,
                iconEmoji = championEmoji
            )
            return awards
        }

        val winner = winners.first()
        awards += MatchAwardBadge(
            id = "game_champion",
            titleFa = championTitle,
            recipientPlayerId = winner.playerId,
            recipientNameFa = cleanShortName(winner.displayNameFa),
            iconEmoji = championEmoji
        )

        val runnerUp = sorted.firstOrNull { it.rank > 1 }
        if (runnerUp != null) {
            val margin = abs(winner.score - runnerUp.score)
            val closeThreshold = closeMarginThresholdFor(gameId, winner.score)
            if (margin in 0..closeThreshold) {
                awards += MatchAwardBadge(
                    id = "closest_rivalry",
                    titleFa = "نزدیک‌ترین رقابت",
                    recipientPlayerId = runnerUp.playerId,
                    recipientNameFa = cleanShortName(runnerUp.displayNameFa),
                    iconEmoji = "⚔️"
                )
            } else if (sorted.size >= 3 || margin >= closeThreshold * 3) {
                awards += MatchAwardBadge(
                    id = "decisive_victory",
                    titleFa = "بازگشت تماشایی",
                    recipientPlayerId = winner.playerId,
                    recipientNameFa = cleanShortName(winner.displayNameFa),
                    iconEmoji = "🌟"
                )
            }
        }
        return awards.take(2)
    }

    fun championAwardFor(gameId: String): Pair<String, String> = when (gameId) {
        TajerShahrConstants.GAME_ID -> "امپراتور املاک" to "🏰"
        HokmConstants.GAME_ID -> "حاکم بلامنازع" to "👑"
        ChaharBargConstants.GAME_ID -> "سلاطین سور" to "🃏"
        MenschConstants.GAME_ID -> "تک‌تیرانداز تخته" to "🎯"
        ChessConstants.GAME_ID, KahrobaConstants.GAME_ID -> "مغز متفکر" to "🧠"
        BluffConstants.GAME_ID, MafiaConstants.GAME_ID, SpyConstants.GAME_ID -> "بلوف‌زن بزرگ" to "🎭"
        TriviaConstants.GAME_ID, EsmFamilConstants.GAME_ID, UnoConstants.GAME_ID -> "برق‌آسا" to "⚡"
        HaftKhabisConstants.GAME_ID -> "سلطان تک‌کارت" to "🔥"
        CodenamesConstants.GAME_ID -> "فرمانده سرنخ" to "🕵️"
        BattleshipConstants.GAME_ID -> "ناخدای دریاها" to "⚓"
        FootballConstants.GAME_ID -> "آقای گل" to "⚽"
        DotsAndBoxesConstants.GAME_ID -> "معمار تخته" to "📐"
        SnakesAndLaddersConstants.GAME_ID -> "خوش‌شانس تاس" to "🎲"
        PantomimeConstants.GAME_ID -> "استاد صحنه" to "🎬"
        SherYadetNareConstants.GAME_ID -> "ادیب جمع" to "📜"
        DabernaConstants.GAME_ID -> "چشم‌تیز دبرنا" to "🎟️"
        GolYaPoochConstants.GAME_ID -> "دست‌تند استاد" to "🤲"
        KhafashiConstants.GAME_ID -> "حافظه آهنین" to "🦇"
        YogiConstants.GAME_ID -> "قهرمان تعادل" to "🧘"
        else -> "قهرمان میز" to "🏆"
    }

    private fun closeMarginThresholdFor(gameId: String, topScore: Int): Int = when (gameId) {
        TajerShahrConstants.GAME_ID -> maxOf(100, abs(topScore) / 8)
        TriviaConstants.GAME_ID,
        EsmFamilConstants.GAME_ID,
        SherYadetNareConstants.GAME_ID,
        KahrobaConstants.GAME_ID,
        UnoConstants.GAME_ID,
        HaftKhabisConstants.GAME_ID -> maxOf(10, abs(topScore) / 10)
        ChaharBargConstants.GAME_ID,
        DotsAndBoxesConstants.GAME_ID,
        PantomimeConstants.GAME_ID -> 5
        else -> 2
    }

    fun formatScoreLabel(gameId: String, score: Int): String = when (gameId) {
        TajerShahrConstants.GAME_ID -> "${PersianDigits.format(score)} سکه"
        FootballConstants.GAME_ID -> "${PersianDigits.format(score)} گل"
        HokmConstants.GAME_ID -> "${PersianDigits.format(score)} دست"
        else -> "${PersianDigits.format(score)} امتیاز"
    }

    fun buildPayload(
        gameId: String,
        standings: List<PlayerMatchStanding>,
        displayNames: Map<PlayerId, String>,
        avatars: Map<PlayerId, String> = emptyMap(),
        localPlayerId: PlayerId? = null,
        localAvatarToken: String? = null
    ): UnifiedVictoryPodiumPayload? {
        if (standings.isEmpty()) return null
        val sorted = standings.sortedWith(compareBy<PlayerMatchStanding>({ it.rank }, { -it.totalScore }))
        val entries = sorted.map { st ->
            val rawName = displayNames[st.playerId]?.takeIf { it.isNotBlank() } ?: st.playerId.value
            val avatar = avatars[st.playerId]
                ?.takeIf { it.isNotBlank() }
                ?: if (st.playerId == localPlayerId) localAvatarToken else null
            PodiumPlayerEntry(
                playerId = st.playerId,
                displayNameFa = cleanShortName(rawName),
                avatarToken = avatar,
                score = st.totalScore,
                scoreLabelFa = formatScoreLabel(gameId, st.totalScore),
                rank = st.rank,
                isBot = BotPlayerCatalog.isBotPlayerId(st.playerId)
            )
        }
        val awards = resolveAwards(gameId, entries)
        return UnifiedVictoryPodiumPayload(
            gameId = gameId,
            entries = entries,
            awards = awards,
            isSharedFirstPlace = entries.count { it.rank == 1 } >= 2
        )
    }

    fun extractPodiumPayload(
        snapshot: LiveSessionUiSnapshot,
        playerNameOverrides: Map<PlayerId, String> = emptyMap()
    ): UnifiedVictoryPodiumPayload? {
        val room = snapshot.roomState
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
        val nonNullExtracted = extracted ?: return null
        val (gameId, standings, participants) = nonNullExtracted
        val mergedNames = buildMap {
            room.participants.forEach { (pid, part) -> put(pid, part.displayName) }
            participants.forEach { (pid, part) -> if (part.displayName.isNotBlank()) put(pid, part.displayName) }
            playerNameOverrides.forEach { (pid, name) -> if (name.isNotBlank()) put(pid, name) }
        }
        return buildPayload(
            gameId = gameId,
            standings = standings,
            displayNames = mergedNames,
            avatars = snapshot.participantAvatars,
            localPlayerId = snapshot.localPlayerId,
            localAvatarToken = snapshot.localAvatarToken
        )
    }

    private fun cleanShortName(raw: String): String =
        raw.replace("(ربات)", "").trim().ifBlank { "بازیکن" }
}
