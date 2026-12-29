package com.example.ui.home

import com.example.core.gameapi.GameMetadata
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.PartyMatchRecord
import com.example.domain.model.PartyTournamentArchive
import com.example.domain.model.PlayerStatsArchive
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.TableThemeOverride
import com.example.ui.motion.GamePacingConfig
import com.example.ui.navigation.AppDestination
import com.example.ui.theme.AppThemeMode

/**
 * وضعیت یکپارچه صفحه اصلی برنامه.
 */
data class HomeUiState(
    val catalogGames: List<GameMetadata> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val tabletopAnimationsEnabled: Boolean = true,
    val animationSpeed: GameAnimationSpeed = GameAnimationSpeed.SLOW,
    val gameSpeedPercent: Int = GamePacingConfig.DEFAULT_SPEED_PERCENT,
    val cardBackStyle: CardBackStyle = CardBackStyle.CLASSIC_RED,
    val chaharBargTableStyle: ChaharBargTableStyle = ChaharBargTableStyle.CRIMSON_CARPET,
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val tableThemeOverride: TableThemeOverride = TableThemeOverride.AUTO,
    val cardBackTheme: GlobalCardBackTheme = GlobalCardBackTheme.CLASSIC_PERSIAN,
    val largeCardMode: Boolean = false,
    val partyMatches: List<PartyMatchRecord> = emptyList(),
    val playerDisplayName: String = "",
    val playerAvatarToken: String = "",
    val playerStatsArchive: PlayerStatsArchive = PlayerStatsArchive(),
    val savedPartyRosters: List<SavedPartyRoster> = emptyList(),
    val savedTables: List<SavedTablePreset> = emptyList(),
    val partyTournamentArchive: PartyTournamentArchive = PartyTournamentArchive(),
    val destination: AppDestination = AppDestination.Home
)
