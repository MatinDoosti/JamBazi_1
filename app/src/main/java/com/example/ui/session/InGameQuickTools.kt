package com.example.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.TableThemeOverride
import com.example.ui.motion.GamePacingConfig

data class InGamePreferencesUiState(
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
    val largeCardMode: Boolean = false
)

val LocalInGameUtilityHudActions = compositionLocalOf<(@Composable () -> Unit)?> { null }
val LocalTabletopHapticsEnabled = compositionLocalOf { true }

/**
 * دکمه‌های جمع‌وجور راهنما (`؟`) و تنظیمات سریع (`⚙`) در گوشه نوار بالای بازی،
 * بدون اشغال ارتفاع اضافی از میز بازی.
 */
@Composable
fun InGameHudUtilityIcons(
    onOpenRules: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val iconBoxSize = if (compact) 28.dp else 32.dp
    val iconSize = if (compact) 16.dp else 18.dp
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color(0xBD0A0F1A),
        border = BorderStroke(0.8.dp, Color(0x40FFFFFF)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            modifier = Modifier.padding(PaddingValues(horizontal = 2.dp))
        ) {
            IconButton(
                onClick = onOpenRules,
                modifier = Modifier
                    .size(iconBoxSize)
                    .testTag("in_game_rules_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = "راهنمای قوانین و امتیازات بازی",
                    tint = Color(0xFFF6E7C1),
                    modifier = Modifier.size(iconSize)
                )
            }
            IconButton(
                onClick = onOpenQuickSettings,
                modifier = Modifier
                    .size(iconBoxSize)
                    .testTag("in_game_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "تنظیمات سریع میز بازی",
                    tint = Color.White,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}
