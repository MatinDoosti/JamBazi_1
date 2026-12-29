package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.ui.carddeck.CardBackPatternCanvas
import com.example.ui.components.AppShellSalonMood
import com.example.ui.components.AppShellSalonPalette
import com.example.ui.components.AppShellTabletopSurface
import com.example.ui.components.shellBidiIsolate
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellSalonDarkColorScheme
import com.example.ui.components.shellTightTextStyle
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardIvoryRim
import kotlin.math.roundToInt

/**
 * صفحه تنظیمات فارسی «جمع‌بازی».
 * فاقد هرگونه انتخابگر زبان است، زیرا برنامه به‌طور انحصاری فارسی طراحی شده است.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    onThemeModeSelected: (AppThemeMode) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    soundEffectsEnabled: Boolean = true,
    onSoundEffectsToggled: (Boolean) -> Unit = {},
    hapticsEnabled: Boolean = true,
    onHapticsToggled: (Boolean) -> Unit = {},
    tabletopAnimationsEnabled: Boolean = true,
    onTabletopAnimationsToggled: (Boolean) -> Unit = {},
    animationSpeed: GameAnimationSpeed = GameAnimationSpeed.SLOW,
    onAnimationSpeedSelected: (GameAnimationSpeed) -> Unit = {},
    gameSpeedPercent: Int = animationSpeed.toDefaultPercent(),
    onGameSpeedPercentSelected: ((Int) -> Unit)? = null,
    cardBackStyle: CardBackStyle = CardBackStyle.CLASSIC_RED,
    onCardBackStyleSelected: (CardBackStyle) -> Unit = {},
    chaharBargTableStyle: ChaharBargTableStyle = ChaharBargTableStyle.NAVY_TERMEH,
    onChaharBargTableStyleSelected: (ChaharBargTableStyle) -> Unit = {}
) {
    BackHandler(onBack = onNavigateBack)
    val haptics = rememberTabletopHaptics(enabled = hapticsEnabled)
    val salonColorScheme = remember { shellSalonDarkColorScheme() }

    MaterialTheme(
        colorScheme = salonColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        AppShellTabletopSurface(
            mood = AppShellSalonMood.ROYAL_PARLOR,
            modifier = modifier.fillMaxSize()
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = AppShellSalonPalette.IvoryText,
                            navigationIconContentColor = AppShellSalonPalette.IvoryText
                        ),
                        title = {
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = shellTightTextStyle(MaterialTheme.typography.titleLarge),
                                fontWeight = FontWeight.Black,
                                color = AppShellSalonPalette.IvoryText,
                                modifier = Modifier.testTag("settings_screen_title")
                            )
                        },
                        navigationIcon = {
                            Surface(
                                shape = CircleShape,
                                color = AppShellSalonPalette.WalnutPanel,
                                border = BorderStroke(1.dp, AppShellSalonPalette.BrassMid.copy(alpha = 0.55f)),
                                modifier = Modifier.padding(start = 6.dp)
                            ) {
                                IconButton(
                                    onClick = onNavigateBack,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("settings_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.settings_back_cd),
                                        tint = AppShellSalonPalette.IvoryText
                                    )
                                }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
                    val compactPortrait = !isLandscape && maxWidth <= 340.dp
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (isLandscape) 940.dp else 720.dp)
                            .navigationBarsPadding()
                            .testTag("settings_list"),
                        contentPadding = PaddingValues(
                            horizontal = if (compactPortrait) 12.dp else 16.dp,
                            vertical = if (isLandscape) 10.dp else 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isLandscape) 12.dp else 16.dp)
                    ) {
                        item(key = "appearance_section") {
                            Text(
                                text = stringResource(R.string.settings_appearance_section),
                                style = shellTightTextStyle(MaterialTheme.typography.titleMedium),
                                fontWeight = FontWeight.Bold,
                                color = AppShellSalonPalette.BrassBright
                            )
                        }

                        item(key = "theme_card") {
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = 1.dp,
                                        brush = shellBrassBorderBrush(0.60f),
                                        shape = MaterialTheme.shapes.large
                                    ),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(if (compactPortrait) 12.dp else 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_theme_label),
                                        style = shellTightTextStyle(MaterialTheme.typography.titleSmall),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ThemeChoiceChip(
                                            label = stringResource(R.string.settings_theme_system),
                                            icon = Icons.Filled.PhoneAndroid,
                                            selected = themeMode == AppThemeMode.SYSTEM,
                                            onClick = {
                                                haptics.lightTap()
                                                onThemeModeSelected(AppThemeMode.SYSTEM)
                                            },
                                            testTag = "theme_option_system",
                                            modifier = Modifier.weight(1f)
                                        )
                                        ThemeChoiceChip(
                                            label = stringResource(R.string.settings_theme_light),
                                            icon = Icons.Filled.LightMode,
                                            selected = themeMode == AppThemeMode.LIGHT,
                                            onClick = {
                                                haptics.lightTap()
                                                onThemeModeSelected(AppThemeMode.LIGHT)
                                            },
                                            testTag = "theme_option_light",
                                            modifier = Modifier.weight(1f)
                                        )
                                        ThemeChoiceChip(
                                            label = stringResource(R.string.settings_theme_dark),
                                            icon = Icons.Filled.DarkMode,
                                            selected = themeMode == AppThemeMode.DARK,
                                            onClick = {
                                                haptics.lightTap()
                                                onThemeModeSelected(AppThemeMode.DARK)
                                            },
                                            testTag = "theme_option_dark",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                item(key = "feedback_section") {
                    Text(
                        text = "صدا و بازخورد لمسی",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                item(key = "feedback_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsToggleRow(
                                icon = Icons.AutoMirrored.Filled.VolumeUp,
                                title = "افکت‌های صوتی بازی",
                                subtitle = "پخش صدای کوتاه هنگام بازی کارت، نوبت و پایان مسابقه",
                                checked = soundEffectsEnabled,
                                onCheckedChange = onSoundEffectsToggled,
                                testTag = "settings_sound_switch"
                            )
                            SettingsToggleRow(
                                icon = Icons.Filled.Vibration,
                                title = "بازخورد لمسی (لرزش)",
                                subtitle = "لرزش ملایم هنگام نوبت شما، حرکت‌ها و هشدارها",
                                checked = hapticsEnabled,
                                onCheckedChange = onHapticsToggled,
                                testTag = "settings_haptics_switch"
                            )
                            SettingsToggleRow(
                                icon = Icons.Filled.AutoAwesome,
                                title = "انیمیشن‌های پیشرفته میز بازی",
                                subtitle = "پخش کارت متحرک، برگرداندن سه‌بعدی و جلوه‌های بصری حین بازی",
                                checked = tabletopAnimationsEnabled,
                                onCheckedChange = onTabletopAnimationsToggled,
                                testTag = "settings_tabletop_animations_switch"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AnimationSpeedControlRow(
                                speedPercent = GamePacingConfig.clampSpeedPercent(gameSpeedPercent),
                                onSpeedPercentSelected = { pct ->
                                    haptics.lightTap()
                                    if (onGameSpeedPercentSelected != null) {
                                        onGameSpeedPercentSelected(pct)
                                    } else {
                                        onAnimationSpeedSelected(GameAnimationSpeed.fromSpeedPercent(pct))
                                    }
                                }
                            )
                        }
                    }
                }

                item(key = "tabletop_personalization_section") {
                    Text(
                        text = "ظاهر کارت و میز بازی",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                item(key = "card_back_picker_card") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_card_back_section"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Style,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column {
                                    Text(
                                        text = "طرح پشت کارت‌ها",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "برای چهاربرگ، هفت خبیث و نمایش دست رقبا",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CardBackStyle.entries.forEach { style ->
                                    val selected = style == cardBackStyle
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptics.lightTap()
                                                onCardBackStyleSelected(style)
                                            }
                                            .testTag("settings_card_back_${style.wireCode}")
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 42.dp, height = 60.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(PlayingCardIvoryFace)
                                                    .border(
                                                        1.dp,
                                                        PlayingCardIvoryRim,
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .padding(2.5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(6.dp))
                                                ) {
                                                    CardBackPatternCanvas(style = style)
                                                }
                                            }
                                            Text(
                                                text = style.titleFa,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "cb_table_picker_card") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_cb_table_section"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ColorLens,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column {
                                    Text(
                                        text = "طرح پس‌زمینه میز چهاربرگ",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "فرش اصیل ایرانی یا مخمل کلاسیک روی تمام میز بازی",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            ChaharBargTableStyle.entries.chunked(2).forEach { rowStyles ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowStyles.forEach { style ->
                                        val selected = style == chaharBargTableStyle
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                            },
                                            border = BorderStroke(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    haptics.lightTap()
                                                    onChaharBargTableStyleSelected(style)
                                                }
                                                .testTag("settings_cb_table_${style.wireCode}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.padding(10.dp)
                                            ) {
                                                ChaharBargTableSwatchPreview(
                                                    style = style,
                                                    modifier = Modifier.size(44.dp)
                                                )
                                                Text(
                                                    text = style.titleFa,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "about_section") {
                    Text(
                        text = stringResource(R.string.settings_about_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                item(key = "offline_info") {
                    SettingsInfoCard(
                        icon = Icons.Filled.WifiOff,
                        title = stringResource(R.string.settings_offline_info_title),
                        body = stringResource(R.string.settings_offline_info_body)
                    )
                }

                item(key = "font_info") {
                    SettingsInfoCard(
                        icon = Icons.Filled.FontDownload,
                        title = stringResource(R.string.settings_font_info_title),
                        body = stringResource(R.string.settings_font_info_body)
                    )
                }

                item(key = "version_info") {
                    val versionFa = shellBidiIsolate(
                        PersianDigits.toPersianDigits(BuildConfig.VERSION_NAME).replace('.', '٫')
                    )
                    SettingsInfoCard(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.settings_version_title),
                        body = stringResource(R.string.settings_version_value, versionFa)
                    )
                }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeChoiceChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        label = {
            Text(
                text = label,
                style = shellTightTextStyle(MaterialTheme.typography.labelMedium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimationSpeedControlRow(
    speedPercent: Int,
    onSpeedPercentSelected: (Int) -> Unit
) {
    val clamped = GamePacingConfig.clampSpeedPercent(speedPercent)
    val speedLabel = GamePacingConfig.speedPresetLabelFa(clamped)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "سرعت بازی و انیمیشن‌ها (همه ۲۴ بازی)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${PersianDigits.format(clamped)}٪ — $speedLabel (پخش کارت، تاس، پرش مهره و مکث ربات)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Slider(
            value = clamped.toFloat(),
            onValueChange = { raw ->
                onSpeedPercentSelected(GamePacingConfig.clampSpeedPercent(raw.roundToInt()))
            },
            valueRange = GamePacingConfig.MIN_SPEED_PERCENT.toFloat()..GamePacingConfig.MAX_SPEED_PERCENT.toFloat(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_animation_speed_slider")
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GamePacingConfig.SPEED_PRESETS.forEach { (presetPct, labelFa) ->
                val chipTag = when (presetPct) {
                    50 -> "settings_speed_SLOW"
                    100 -> "settings_speed_NORMAL"
                    200 -> "settings_speed_FAST"
                    else -> "settings_speed_percent_$presetPct"
                }
                FilterChip(
                    selected = clamped == presetPct,
                    onClick = { onSpeedPercentSelected(presetPct) },
                    label = {
                        Text(
                            text = "$labelFa (${PersianDigits.format(presetPct)}٪)",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier
                        .widthIn(min = 48.dp)
                        .heightIn(min = 48.dp)
                        .testTag(chipTag)
                )
            }
        }
    }
}

@Composable
private fun ChaharBargTableSwatchPreview(
    style: ChaharBargTableStyle,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
    ) {
        val w = size.width
        val h = size.height
        val (outer, inner, gold) = when (style) {
            ChaharBargTableStyle.CRIMSON_CARPET -> Triple(Color(0xFF4F0B14), Color(0xFF8C1626), Color(0xFFD9B25F))
            ChaharBargTableStyle.NAVY_TERMEH -> Triple(Color(0xFF0A1630), Color(0xFF1A3468), Color(0xFFD9B25F))
            ChaharBargTableStyle.VELVET_BURGUNDY -> Triple(Color(0xFF2B0815), Color(0xFF5D132E), Color(0xFFE0B469))
            ChaharBargTableStyle.EMERALD_CLASSIC -> Triple(Color(0xFF08291C), Color(0xFF135539), Color(0xFFD8B86A))
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(inner, outer),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.72f
            )
        )
        val pad = 3.dp.toPx()
        drawRoundRect(
            color = gold.copy(alpha = 0.78f),
            topLeft = Offset(pad, pad),
            size = Size((w - pad * 2).coerceAtLeast(1f), (h - pad * 2).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx())
        )
        drawCircle(
            color = gold.copy(alpha = 0.55f),
            radius = minOf(w, h) * 0.22f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
private fun SettingsInfoCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(24.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
