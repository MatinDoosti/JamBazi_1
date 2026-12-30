package com.example.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GameQuickGuideCatalog
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.TableThemeOverride
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConstants
import com.example.game.uno.UnoConstants
import com.example.core.util.PersianDigits
import com.example.ui.carddeck.CardBackPatternCanvas
import com.example.ui.components.GameQuickGuideSheet
import com.example.ui.components.LocalOnGameSpeedPercentChange
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight
import kotlin.math.roundToInt

/**
 * پنل سریع تنظیمات در میانه بازی و لابی (سرعت بازی، سطح هوش مصنوعی، تم میز، پشت کارت، خوانایی کارت، صدا و ویبره).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InGameQuickSettingsSheet(
    gameId: String,
    prefs: InGamePreferencesUiState,
    onAnimationSpeedSelected: (GameAnimationSpeed) -> Unit,
    onSoundEffectsToggled: (Boolean) -> Unit,
    onHapticsToggled: (Boolean) -> Unit,
    onTabletopAnimationsToggled: (Boolean) -> Unit,
    onCardBackStyleSelected: (CardBackStyle) -> Unit,
    onChaharBargTableStyleSelected: (ChaharBargTableStyle) -> Unit,
    onDismiss: () -> Unit,
    showBotDifficulty: Boolean = true,
    onBotDifficultySelected: (BotDifficulty) -> Unit = {},
    onTableThemeOverrideSelected: (TableThemeOverride) -> Unit = {},
    onCardBackThemeSelected: (GlobalCardBackTheme) -> Unit = {},
    onLargeCardModeToggled: (Boolean) -> Unit = {},
    onOpenQuickGuide: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasQuickGuide = remember(gameId) {
        gameId.isNotBlank() && GameQuickGuideCatalog.guideFor(gameId) != null
    }
    var showFallbackQuickGuide by remember(gameId) { mutableStateOf(false) }
    val isDark = LocalJamBaziIsDarkTheme.current
    val sheetBg = if (isDark) Color(0xFF10242B) else Color(0xFFFFFBF4)
    val sheetContent = if (isDark) Color(0xFFFFF8E8) else Color(0xFF231A12)
    val headerBg = if (isDark) Color(0xFF17363F) else Color(0xFFF3EADF)
    val headerBorder = if (isDark) SaffronGold.copy(alpha = 0.65f) else Color(0xFFB37D16).copy(alpha = 0.55f)
    val headerTitle = if (isDark) SaffronGoldLight else Color(0xFF6B4806)
    val closeTint = if (isDark) Color(0xFFFFF4D6) else Color(0xFF3A2B1D)
    val showCardBackPicker = gameId.isBlank() ||
        gameId == ChaharBargConstants.GAME_ID ||
        gameId == HaftKhabisConstants.GAME_ID ||
        gameId == HokmConstants.GAME_ID ||
        gameId == UnoConstants.GAME_ID ||
        gameId == "bluff"
    val playSoftTap: () -> Unit = {
        GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = prefs.soundEffectsEnabled)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = sheetContent,
        modifier = Modifier.testTag("in_game_quick_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = headerBg,
                border = BorderStroke(1.2.dp, headerBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تنظیمات سریع میز بازی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = headerTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("quick_settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن تنظیمات سریع",
                            tint = closeTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasQuickGuide) {
                    FilledTonalButton(
                        onClick = {
                            if (onOpenQuickGuide != null) {
                                onOpenQuickGuide()
                            } else {
                                showFallbackQuickGuide = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("in_game_open_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "آموزش سریع قوانین این بازی",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider()
                }

                // ۱. سرعت بازی (مقیاس پیوسته ۱۵٪ تا ۲۰۰٪ + پیش‌تنظیم‌های خوانا روی همه ۲۴ بازی)
                val onSpeedPercentChange = LocalOnGameSpeedPercentChange.current
                val currentSpeedPercent = GamePacingConfig.clampSpeedPercent(prefs.gameSpeedPercent)
                val speedLabel = GamePacingConfig.speedPresetLabelFa(currentSpeedPercent)
                QuickSectionHeader(
                    icon = Icons.Filled.Speed,
                    title = "سرعت بازی: ${PersianDigits.format(currentSpeedPercent)}٪ — $speedLabel"
                )
                Slider(
                    value = currentSpeedPercent.toFloat(),
                    onValueChange = { raw ->
                        val pct = GamePacingConfig.clampSpeedPercent(raw.roundToInt())
                        if (onSpeedPercentChange != null) {
                            onSpeedPercentChange(pct)
                        } else {
                            onAnimationSpeedSelected(GameAnimationSpeed.fromSpeedPercent(pct))
                        }
                    },
                    valueRange = GamePacingConfig.MIN_SPEED_PERCENT.toFloat()..GamePacingConfig.MAX_SPEED_PERCENT.toFloat(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_settings_speed_slider")
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3
                ) {
                    GamePacingConfig.SPEED_PRESETS.forEach { (presetPct, labelFa) ->
                        val chipTag = when (presetPct) {
                            50 -> "quick_settings_speed_SLOW"
                            100 -> "quick_settings_speed_NORMAL"
                            200 -> "quick_settings_speed_FAST"
                            else -> "quick_settings_speed_percent_$presetPct"
                        }
                        val isSelected = currentSpeedPercent == presetPct
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                playSoftTap()
                                if (onSpeedPercentChange != null) {
                                    onSpeedPercentChange(presetPct)
                                } else {
                                    onAnimationSpeedSelected(GameAnimationSpeed.fromSpeedPercent(presetPct))
                                }
                            },
                            label = {
                                Text(
                                    text = "$labelFa (${PersianDigits.format(presetPct)}٪)",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag(chipTag)
                        )
                    }
                }

                // ۲. سطح هوش مصنوعی ربات‌ها (در بازی‌های دارای ربات / لابی)
                if (showBotDifficulty) {
                    HorizontalDivider()
                    QuickSectionHeader(icon = Icons.Filled.SmartToy, title = "سطح هوش مصنوعی ربات‌ها")
                    BotDifficultyPillRow(
                        selected = prefs.botDifficulty,
                        onSelected = {
                            playSoftTap()
                            onBotDifficultySelected(it)
                        },
                        testTagPrefix = "quick_settings_bot_difficulty_"
                    )
                }

                HorizontalDivider()

                // ۳. تم یکپارچه میز بازی (هماهنگ روی تمام ۴ بازی کارتی با حفظ لبه چوبی ماهون و نورپردازی)
                QuickSectionHeader(icon = Icons.Filled.ColorLens, title = "تم میز بازی")
                TableThemeOverride.entries.chunked(2).forEach { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowThemes.forEach { theme ->
                            FilterChip(
                                selected = prefs.tableThemeOverride == theme,
                                onClick = {
                                    playSoftTap()
                                    onTableThemeOverrideSelected(theme)
                                    onChaharBargTableStyleSelected(theme.toSyncedTableStyle())
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(tableThemeSwatchColor(theme))
                                    )
                                },
                                label = {
                                    Text(
                                        text = theme.titleFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("quick_settings_table_theme_${theme.wireCode}")
                            )
                        }
                        if (rowThemes.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // ۴. انتخابگر یکپارچه طرح پشت کارت‌ها (هماهنگ در حکم، چهاربرگ، هفت خبیث، بلوف و اونو)
                if (showCardBackPicker) {
                    HorizontalDivider()
                    QuickSectionHeader(icon = Icons.Filled.Style, title = "طرح پشت کارت‌ها")
                    GlobalCardBackTheme.entries.chunked(2).forEach { rowBacks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowBacks.forEach { theme ->
                                val previewStyle = theme.toSyncedCardBackStyle()
                                FilterChip(
                                    selected = prefs.cardBackTheme == theme,
                                    onClick = {
                                        playSoftTap()
                                        onCardBackThemeSelected(theme)
                                        onCardBackStyleSelected(previewStyle)
                                    },
                                    leadingIcon = {
                                        CardBackPatternCanvas(
                                            style = previewStyle,
                                            modifier = Modifier
                                                .size(width = 18.dp, height = 24.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = theme.titleFa,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("quick_settings_global_card_back_${theme.wireCode}")
                                )
                            }
                            if (rowBacks.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                HorizontalDivider()

                // ۵. خوانایی کارت‌ها، افکت صوتی، ویبره و انیمیشن‌های میز
                QuickToggleRow(
                    icon = Icons.Filled.ZoomIn,
                    title = "کارت‌های بزرگ و خوانا",
                    subtitle = "افزایش وضوح اعداد و حاشیه کارت‌ها",
                    checked = prefs.largeCardMode,
                    onCheckedChange = {
                        playSoftTap()
                        onLargeCardModeToggled(it)
                    },
                    testTag = "quick_settings_large_card_switch"
                )
                QuickToggleRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = "افکت‌های صوتی",
                    subtitle = "صدای پخش کارت، خط، سور و نوبت",
                    checked = prefs.soundEffectsEnabled,
                    onCheckedChange = {
                        GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = it)
                        onSoundEffectsToggled(it)
                    },
                    testTag = "quick_settings_sound_switch"
                )
                QuickToggleRow(
                    icon = Icons.Filled.Vibration,
                    title = "بازخورد لمسی (ویبره)",
                    subtitle = "لرزش ملایم روی لمس‌ها، سور و بستن مربع",
                    checked = prefs.hapticsEnabled,
                    onCheckedChange = {
                        playSoftTap()
                        onHapticsToggled(it)
                    },
                    testTag = "quick_settings_haptics_switch"
                )
                QuickToggleRow(
                    icon = Icons.Filled.AutoAwesomeMotion,
                    title = "انیمیشن‌های پیشرفته میز",
                    subtitle = "پخش قوسی کارت‌ها و افکت‌های حرکتی",
                    checked = prefs.tabletopAnimationsEnabled,
                    onCheckedChange = {
                        playSoftTap()
                        onTabletopAnimationsToggled(it)
                    },
                    testTag = "quick_settings_animations_switch"
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showFallbackQuickGuide) {
        GameQuickGuideSheet(
            gameId = gameId,
            onDismiss = { showFallbackQuickGuide = false }
        )
    }
}

@Composable
fun BotDifficultyPillRow(
    selected: BotDifficulty,
    onSelected: (BotDifficulty) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "bot_difficulty_"
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BotDifficulty.entries.forEach { level ->
            FilterChip(
                selected = selected == level,
                onClick = { onSelected(level) },
                label = {
                    Text(
                        text = level.titleFa,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected == level) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("$testTagPrefix${level.wireCode}")
            )
        }
    }
}

@Composable
private fun QuickSectionHeader(
    icon: ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun QuickToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun TableThemeOverride.toSyncedTableStyle(): ChaharBargTableStyle = when (this) {
    TableThemeOverride.AUTO -> ChaharBargTableStyle.CRIMSON_CARPET
    TableThemeOverride.EMERALD_FELT -> ChaharBargTableStyle.CRIMSON_CARPET
    TableThemeOverride.ROYAL_BURGUNDY -> ChaharBargTableStyle.VELVET_BURGUNDY
    TableThemeOverride.MIDNIGHT_TABLE -> ChaharBargTableStyle.NAVY_TERMEH
    TableThemeOverride.NOCTURNAL_DARK -> ChaharBargTableStyle.NAVY_TERMEH
}

private fun GlobalCardBackTheme.toSyncedCardBackStyle(): CardBackStyle = when (this) {
    GlobalCardBackTheme.CLASSIC_PERSIAN -> CardBackStyle.CLASSIC_RED
    GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> CardBackStyle.PERSIAN_ROYAL_EMERALD
    GlobalCardBackTheme.ROYAL_GOLD -> CardBackStyle.ROYAL_GOLD
    GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> CardBackStyle.NAVY_SHAMSEH
    GlobalCardBackTheme.CRIMSON_VELVET -> CardBackStyle.PERSIAN_TURQUOISE
}

private fun tableThemeSwatchColor(theme: TableThemeOverride): Color = when (theme) {
    TableThemeOverride.AUTO -> Color(0xFF8C1C2B)
    TableThemeOverride.EMERALD_FELT -> Color(0xFF8C1C2B)
    TableThemeOverride.ROYAL_BURGUNDY -> Color(0xFF7A1D35)
    TableThemeOverride.MIDNIGHT_TABLE -> Color(0xFF1D4178)
    TableThemeOverride.NOCTURNAL_DARK -> Color(0xFF1F2B47)
}
