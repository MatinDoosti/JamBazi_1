package com.example.domain.repository

import com.example.domain.model.AppPreferences
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.CompletedTournamentSummary
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.PartyTournamentArchive
import com.example.domain.model.PartyTournamentState
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.TableThemeOverride
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface AppPreferencesRepository {
    val preferences: Flow<AppPreferences>
    val partyTournamentArchive: Flow<PartyTournamentArchive>
        get() = flowOf(PartyTournamentArchive())
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setSoundEffectsEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setTabletopAnimationsEnabled(enabled: Boolean) {}
    suspend fun setAnimationSpeed(speed: GameAnimationSpeed) {}
    suspend fun setGameSpeedPercent(percent: Int) {}
    suspend fun setCardBackStyle(style: CardBackStyle) {}
    suspend fun setChaharBargTableStyle(style: ChaharBargTableStyle) {}
    suspend fun setBotDifficulty(difficulty: BotDifficulty) {}
    suspend fun setTableThemeOverride(override: TableThemeOverride) {}
    suspend fun setCardBackTheme(theme: GlobalCardBackTheme) {}
    suspend fun setLargeCardMode(enabled: Boolean) {}
    suspend fun recordPlayerMatch(record: PlayerMatchRecord): Boolean = false
    suspend fun clearPlayerStatsArchive() {}
    suspend fun setLocalPlayerIdentity(displayNameFa: String, avatarToken: String) {}
    suspend fun savePartyRoster(roster: SavedPartyRoster) {}
    suspend fun deletePartyRoster(rosterId: String) {}
    suspend fun saveActiveTournament(tournament: PartyTournamentState) {}
    suspend fun updateActiveTournament(
        transform: (PartyTournamentState?) -> PartyTournamentState?
    ): PartyTournamentState? = null
    suspend fun recordTournamentLegResult(
        legIndex: Int,
        winnerPlayerIds: List<String>,
        runnerUpPlayerIds: List<String> = emptyList(),
        summaryNoteFa: String = "",
        nowEpochMs: Long = System.currentTimeMillis()
    ): PartyTournamentState? = null
    suspend fun skipTournamentLeg(
        legIndex: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PartyTournamentState? = null
    suspend fun archiveAndClearActiveTournament(summary: CompletedTournamentSummary) {}
    suspend fun abandonActiveTournament() {}
    suspend fun setOnlineRelayEndpoint(endpoint: String) {}
}
