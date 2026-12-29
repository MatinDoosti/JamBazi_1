package com.example.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.example.data.local.preferences.AppPreferencesKeys
import com.example.domain.model.AppPreferences
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.CompletedTournamentSummary
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.PartyTournamentArchive
import com.example.domain.model.PartyTournamentArchiveJsonCodec
import com.example.domain.model.PartyTournamentEngine
import com.example.domain.model.PartyTournamentState
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.model.PlayerStatsArchiveJsonCodec
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.SavedPartyRostersJsonCodec
import com.example.domain.model.TableThemeOverride
import com.example.domain.repository.AppPreferencesRepository
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.AppThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * پیاده‌سازی DataStore Preferences برای تنظیمات سطح برنامه.
 * مقادیر مفقود، خراب یا نامعتبر را بدون کرش به مقادیر پیش‌فرض ایمن برمی‌گرداند.
 */
class DataStoreAppPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : AppPreferencesRepository {

    override val preferences: Flow<AppPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val legacySpeed = GameAnimationSpeed.fromWireCode(prefs[AppPreferencesKeys.GAME_ANIMATION_SPEED])
            val resolvedSpeedPercent = prefs[AppPreferencesKeys.GAME_SPEED_PERCENT]
                ?.let { GamePacingConfig.clampSpeedPercent(it) }
                ?: legacySpeed.toDefaultPercent()
            AppPreferences(
                themeMode = parseThemeMode(prefs[AppPreferencesKeys.THEME_MODE]),
                soundEffectsEnabled = prefs[AppPreferencesKeys.SOUND_EFFECTS_ENABLED] ?: true,
                hapticsEnabled = prefs[AppPreferencesKeys.HAPTICS_ENABLED] ?: true,
                tabletopAnimationsEnabled = prefs[AppPreferencesKeys.TABLETOP_ANIMATIONS_ENABLED] ?: true,
                animationSpeed = if (prefs[AppPreferencesKeys.GAME_SPEED_PERCENT] != null) {
                    GameAnimationSpeed.fromSpeedPercent(resolvedSpeedPercent)
                } else {
                    legacySpeed
                },
                gameSpeedPercent = resolvedSpeedPercent,
                cardBackStyle = CardBackStyle.fromWireCode(prefs[AppPreferencesKeys.CARD_BACK_STYLE]),
                chaharBargTableStyle = ChaharBargTableStyle.fromWireCode(prefs[AppPreferencesKeys.CHAHAR_BARG_TABLE_STYLE]),
                botDifficulty = BotDifficulty.fromWireCode(prefs[AppPreferencesKeys.BOT_DIFFICULTY]),
                tableThemeOverride = TableThemeOverride.fromWireCode(prefs[AppPreferencesKeys.TABLE_THEME_OVERRIDE]),
                cardBackTheme = GlobalCardBackTheme.fromWireCode(prefs[AppPreferencesKeys.CARD_BACK_THEME]),
                largeCardMode = prefs[AppPreferencesKeys.LARGE_CARD_MODE] ?: false,
                playerStatsArchiveJson = prefs[AppPreferencesKeys.PLAYER_STATS_ARCHIVE_JSON].orEmpty(),
                playerDisplayName = prefs[AppPreferencesKeys.PLAYER_DISPLAY_NAME].orEmpty(),
                playerAvatarToken = prefs[AppPreferencesKeys.PLAYER_AVATAR_TOKEN].orEmpty(),
                savedPartyRostersJson = prefs[AppPreferencesKeys.SAVED_PARTY_ROSTERS_JSON].orEmpty(),
                partyTournamentArchiveJson = prefs[AppPreferencesKeys.PARTY_TOURNAMENT_ARCHIVE_JSON].orEmpty(),
                onlineRelayEndpoint = prefs[AppPreferencesKeys.ONLINE_RELAY_ENDPOINT].orEmpty()
            )
        }

    override val partyTournamentArchive: Flow<PartyTournamentArchive> = preferences
        .map { prefs -> PartyTournamentArchiveJsonCodec.decode(prefs.partyTournamentArchiveJson) }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.SOUND_EFFECTS_ENABLED] = enabled
        }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.HAPTICS_ENABLED] = enabled
        }
    }

    override suspend fun setTabletopAnimationsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.TABLETOP_ANIMATIONS_ENABLED] = enabled
        }
    }

    override suspend fun setAnimationSpeed(speed: GameAnimationSpeed) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.GAME_ANIMATION_SPEED] = speed.wireCode
            prefs[AppPreferencesKeys.GAME_SPEED_PERCENT] = speed.toDefaultPercent()
        }
    }

    override suspend fun setGameSpeedPercent(percent: Int) {
        val clamped = GamePacingConfig.clampSpeedPercent(percent)
        val syncedEnum = GameAnimationSpeed.fromSpeedPercent(clamped)
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.GAME_SPEED_PERCENT] = clamped
            prefs[AppPreferencesKeys.GAME_ANIMATION_SPEED] = syncedEnum.wireCode
        }
    }

    override suspend fun setCardBackStyle(style: CardBackStyle) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.CARD_BACK_STYLE] = style.wireCode
        }
    }

    override suspend fun setChaharBargTableStyle(style: ChaharBargTableStyle) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.CHAHAR_BARG_TABLE_STYLE] = style.wireCode
        }
    }

    override suspend fun setBotDifficulty(difficulty: BotDifficulty) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.BOT_DIFFICULTY] = difficulty.wireCode
        }
    }

    override suspend fun setTableThemeOverride(override: TableThemeOverride) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.TABLE_THEME_OVERRIDE] = override.wireCode
        }
    }

    override suspend fun setCardBackTheme(theme: GlobalCardBackTheme) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.CARD_BACK_THEME] = theme.wireCode
        }
    }

    override suspend fun setLargeCardMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.LARGE_CARD_MODE] = enabled
        }
    }

    override suspend fun recordPlayerMatch(record: PlayerMatchRecord): Boolean {
        var inserted = false
        dataStore.edit { prefs ->
            val currentArchive = PlayerStatsArchiveJsonCodec.decode(
                prefs[AppPreferencesKeys.PLAYER_STATS_ARCHIVE_JSON]
            )
            val (updatedArchive, didInsert) = currentArchive.record(record)
            if (didInsert) {
                prefs[AppPreferencesKeys.PLAYER_STATS_ARCHIVE_JSON] =
                    PlayerStatsArchiveJsonCodec.encode(updatedArchive)
                inserted = true
            }
        }
        return inserted
    }

    override suspend fun clearPlayerStatsArchive() {
        dataStore.edit { prefs ->
            prefs.remove(AppPreferencesKeys.PLAYER_STATS_ARCHIVE_JSON)
        }
    }

    override suspend fun setLocalPlayerIdentity(displayNameFa: String, avatarToken: String) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.PLAYER_DISPLAY_NAME] = displayNameFa.trim().take(28)
            prefs[AppPreferencesKeys.PLAYER_AVATAR_TOKEN] = avatarToken.trim()
        }
    }

    override suspend fun savePartyRoster(roster: SavedPartyRoster) {
        dataStore.edit { prefs ->
            val current = SavedPartyRostersJsonCodec.decode(
                prefs[AppPreferencesKeys.SAVED_PARTY_ROSTERS_JSON]
            )
            val updated = SavedPartyRostersJsonCodec.upsert(current, roster)
            prefs[AppPreferencesKeys.SAVED_PARTY_ROSTERS_JSON] =
                SavedPartyRostersJsonCodec.encode(updated)
        }
    }

    override suspend fun deletePartyRoster(rosterId: String) {
        dataStore.edit { prefs ->
            val current = SavedPartyRostersJsonCodec.decode(
                prefs[AppPreferencesKeys.SAVED_PARTY_ROSTERS_JSON]
            )
            val updated = SavedPartyRostersJsonCodec.delete(current, rosterId)
            prefs[AppPreferencesKeys.SAVED_PARTY_ROSTERS_JSON] =
                SavedPartyRostersJsonCodec.encode(updated)
        }
    }

    override suspend fun saveActiveTournament(tournament: PartyTournamentState) {
        dataStore.edit { prefs ->
            val current = PartyTournamentArchiveJsonCodec.decode(
                prefs[AppPreferencesKeys.PARTY_TOURNAMENT_ARCHIVE_JSON]
            )
            val base = current.copy(activeTournament = tournament)
            val updated = if (tournament.isFinished) {
                base.withArchivedSummary(PartyTournamentEngine.toCompletedSummary(tournament))
            } else {
                base
            }
            prefs[AppPreferencesKeys.PARTY_TOURNAMENT_ARCHIVE_JSON] =
                PartyTournamentArchiveJsonCodec.encode(updated)
        }
    }

    override suspend fun updateActiveTournament(
        transform: (PartyTournamentState?) -> PartyTournamentState?
    ): PartyTournamentState? {
        var resultState: PartyTournamentState? = null
        dataStore.edit { prefs ->
            val current = PartyTournamentArchiveJsonCodec.decode(
                prefs[AppPreferencesKeys.PARTY_TOURNAMENT_ARCHIVE_JSON]
            )
            val nextActive = transform(current.activeTournament)
            resultState = nextActive
            val base = current.copy(activeTournament = nextActive)
            val updated = if (nextActive != null && nextActive.isFinished) {
                base.withArchivedSummary(PartyTournamentEngine.toCompletedSummary(nextActive))
            } else {
                base
            }
            prefs[AppPreferencesKeys.PARTY_TOURNAMENT_ARCHIVE_JSON] =
                PartyTournamentArchiveJsonCodec.encode(updated)
        }
        return resultState
    }

    override suspend fun recordTournamentLegResult(
        legIndex: Int,
        winnerPlayerIds: List<String>,
        runnerUpPlayerIds: List<String>,
        summaryNoteFa: String,
        nowEpochMs: Long
    ): PartyTournamentState? = updateActiveTournament { current ->
        current?.let { state ->
            PartyTournamentEngine.recordLegResult(
                state = state,
                legIndex = legIndex,
                winnerPlayerIds = winnerPlayerIds,
                runnerUpPlayerIds = runnerUpPlayerIds,
                summaryNoteFa = summaryNoteFa,
                nowEpochMs = nowEpochMs
            )
        }
    }

    override suspend fun skipTournamentLeg(
        legIndex: Int,
        nowEpochMs: Long
    ): PartyTournamentState? = updateActiveTournament { current ->
        current?.let { state ->
            PartyTournamentEngine.skipLeg(
                state = state,
                legIndex = legIndex,
                nowEpochMs = nowEpochMs
            )
        }
    }

    override suspend fun archiveAndClearActiveTournament(summary: CompletedTournamentSummary) {
        dataStore.edit { prefs ->
            val current = PartyTournamentArchiveJsonCodec.decode(
                prefs[AppPreferencesKeys.PARTY_TOURNAMENT_ARCHIVE_JSON]
            )
            val updated = current
                .withArchivedSummary(summary)
                .copy(activeTournament = null)
            prefs[AppPreferencesKeys.PARTY_TOURNAMENT_ARCHIVE_JSON] =
                PartyTournamentArchiveJsonCodec.encode(updated)
        }
    }

    override suspend fun abandonActiveTournament() {
        dataStore.edit { prefs ->
            val current = PartyTournamentArchiveJsonCodec.decode(
                prefs[AppPreferencesKeys.PARTY_TOURNAMENT_ARCHIVE_JSON]
            )
            val updated = current.copy(activeTournament = null)
            prefs[AppPreferencesKeys.PARTY_TOURNAMENT_ARCHIVE_JSON] =
                PartyTournamentArchiveJsonCodec.encode(updated)
        }
    }

    override suspend fun setOnlineRelayEndpoint(endpoint: String) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.ONLINE_RELAY_ENDPOINT] = endpoint.trim().take(256)
        }
    }

    companion object {
        internal fun parseThemeMode(rawValue: String?): AppThemeMode {
            if (rawValue.isNullOrBlank()) return AppThemeMode.SYSTEM
            return AppThemeMode.entries.firstOrNull { it.name == rawValue } ?: AppThemeMode.SYSTEM
        }
    }
}
