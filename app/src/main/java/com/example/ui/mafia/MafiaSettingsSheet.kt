package com.example.ui.mafia

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaConstants
import com.example.ui.session.ErrorMessageCard

private data class MafiaQuickPreset(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val config: MafiaConfig,
)

private val MAFIA_QUICK_PRESETS = listOf(
    MafiaQuickPreset(
        id = "classic_fast",
        titleFa = "مافیای کلاسیک دورهمی",
        subtitleFa = "متعادل • دفاعیه فعال • افشای نقش حذف‌شده",
        config = MafiaConfig(
            dayDiscussionSeconds = 120,
            dayVotingSeconds = 30,
            defenseSeconds = 45,
            nightActionsSeconds = 35,
            enableDefensePhase = true,
            enableSniper = false,
            doctorMaxSelfSaves = 1,
            revealEliminatedRole = true,
            preventConsecutiveDoctorSave = true,
        ),
    ),
    MafiaQuickPreset(
        id = "standard_party",
        titleFa = "مافیای پرهیجان (با اسنایپر)",
        subtitleFa = "گفتگو سریع ۹۰ث • تک‌تیرانداز فعال • دفاعیه فعال",
        config = MafiaConfig(
            dayDiscussionSeconds = 90,
            dayVotingSeconds = 25,
            defenseSeconds = 35,
            nightActionsSeconds = 30,
            enableDefensePhase = true,
            enableSniper = true,
            doctorMaxSelfSaves = 1,
            revealEliminatedRole = true,
            preventConsecutiveDoctorSave = true,
        ),
    ),
    MafiaQuickPreset(
        id = "pro_sniper",
        titleFa = "مافیای حرفه‌ای (نقش مخفی)",
        subtitleFa = "گفتگو ۱۸۰ث • دفاعیه کامل ۶۰ث • اسنایپر فعال • نقش مخفی",
        config = MafiaConfig(
            dayDiscussionSeconds = 180,
            dayVotingSeconds = 45,
            defenseSeconds = 60,
            nightActionsSeconds = 45,
            enableDefensePhase = true,
            enableSniper = true,
            doctorMaxSelfSaves = 1,
            revealEliminatedRole = false,
            preventConsecutiveDoctorSave = true,
        ),
    ),
)

/**
 * صفحه تنظیمات بازی «مافیا بدون راوی» پیش از شروع مسابقه.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MafiaSettingsSheet(
    initialConfig: MafiaConfig,
    playerCountForValidation: Int,
    onSave: (MafiaConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null,
) {
    BackHandler(onBack = onDismiss)

    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    val effectivePlayers = playerCountForValidation.coerceAtLeast(MafiaConstants.MIN_PLAYERS)
    val validation = remember(config, effectivePlayers) { config.validate(effectivePlayers) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("mafia_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = "تنظیمات مافیا بدون راوی",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mafia_settings_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "بستن تنظیمات مافیا",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding()
                    .testTag("mafia_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "quick_presets_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "چیدمان‌های محبوب ایرانی",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MAFIA_QUICK_PRESETS.forEach { preset ->
                                    val isSelected = config.dayDiscussionSeconds == preset.config.dayDiscussionSeconds &&
                                        config.dayVotingSeconds == preset.config.dayVotingSeconds &&
                                        config.enableDefensePhase == preset.config.enableDefensePhase &&
                                        config.enableSniper == preset.config.enableSniper &&
                                        config.revealEliminatedRole == preset.config.revealEliminatedRole
                                    Surface(
                                        onClick = { config = preset.config },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .testTag("mafia_quick_preset_${preset.id}"),
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = preset.titleFa,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = preset.subtitleFa,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "انتخاب شده",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            MafiaConfig.fromRawConfigMap(entries).onSuccess { config = it }
                        }
                    }
                }

                item(key = "timings_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "زمان‌بندی فازها",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            DurationChipsRow(
                                title = "گفت‌وگوی روز",
                                options = listOf(60, 90, 120, 180, 240),
                                selectedSeconds = config.dayDiscussionSeconds,
                                tagPrefix = "mafia_discussion_sec",
                                onSelect = { config = config.copy(dayDiscussionSeconds = it) },
                            )
                            DurationChipsRow(
                                title = "رأی‌گیری روز",
                                options = listOf(20, 30, 45, 60),
                                selectedSeconds = config.dayVotingSeconds,
                                tagPrefix = "mafia_voting_sec",
                                onSelect = { config = config.copy(dayVotingSeconds = it) },
                            )
                            if (config.enableDefensePhase) {
                                DurationChipsRow(
                                    title = "دفاعیه متهم",
                                    options = listOf(30, 45, 60, 90),
                                    selectedSeconds = config.defenseSeconds,
                                    tagPrefix = "mafia_defense_sec",
                                    onSelect = { config = config.copy(defenseSeconds = it) },
                                )
                            }
                            DurationChipsRow(
                                title = "فاز شب (اقدامات مخفی)",
                                options = listOf(25, 35, 45, 60),
                                selectedSeconds = config.nightActionsSeconds,
                                tagPrefix = "mafia_night_sec",
                                onSelect = { config = config.copy(nightActionsSeconds = it) },
                            )
                        }
                    }
                }

                item(key = "rules_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "قوانین بازی",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            MafiaSwitchRow(
                                title = "فاز دفاعیه متهم",
                                subtitle = "پیش از رأی‌گیری حذف، بازیکن نامزدشده فرصت دفاع دارد.",
                                checked = config.enableDefensePhase,
                                onCheckedChange = { config = config.copy(enableDefensePhase = it) },
                                testTag = "mafia_toggle_defense",
                            )
                            MafiaSwitchRow(
                                title = "نقش تک‌تیرانداز (۷+ بازیکن)",
                                subtitle = "دارای یک تیر شبانه؛ خطا روی شهروند باعث حذف خودش می‌شود.",
                                checked = config.enableSniper,
                                onCheckedChange = { config = config.copy(enableSniper = it) },
                                testTag = "mafia_toggle_sniper",
                            )
                            MafiaSwitchRow(
                                title = "افشای نقش پس از حذف",
                                subtitle = "در گزارش صبح و حذف روز، نقش بازیکن حذف‌شده نمایش داده شود.",
                                checked = config.revealEliminatedRole,
                                onCheckedChange = { config = config.copy(revealEliminatedRole = it) },
                                testTag = "mafia_toggle_reveal_role",
                            )
                            MafiaSwitchRow(
                                title = "ممنوعیت نجات متوالی دکتر",
                                subtitle = "دکتر نمی‌تواند دو شب پیاپی یک بازیکن ثابت را نجات دهد.",
                                checked = config.preventConsecutiveDoctorSave,
                                onCheckedChange = { config = config.copy(preventConsecutiveDoctorSave = it) },
                                testTag = "mafia_toggle_doctor_consecutive",
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "حداکثر خودنجاتی دکتر",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                    Text(
                                        text = "بین ${PersianDigits.format(MafiaConstants.MIN_DOCTOR_SELF_SAVES)} تا ${PersianDigits.format(MafiaConstants.MAX_DOCTOR_SELF_SAVES)} بار در طول مسابقه",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            config = config.copy(
                                                doctorMaxSelfSaves = (config.doctorMaxSelfSaves - 1)
                                                    .coerceAtLeast(MafiaConstants.MIN_DOCTOR_SELF_SAVES),
                                            )
                                        },
                                        enabled = config.doctorMaxSelfSaves > MafiaConstants.MIN_DOCTOR_SELF_SAVES,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("mafia_doctor_self_save_dec"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Remove,
                                            contentDescription = "کاهش خودنجاتی دکتر",
                                        )
                                    }
                                    Text(
                                        text = PersianDigits.format(config.doctorMaxSelfSaves),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("mafia_doctor_self_save_value"),
                                    )
                                    FilledTonalIconButton(
                                        onClick = {
                                            config = config.copy(
                                                doctorMaxSelfSaves = (config.doctorMaxSelfSaves + 1)
                                                    .coerceAtMost(MafiaConstants.MAX_DOCTOR_SELF_SAVES),
                                            )
                                        },
                                        enabled = config.doctorMaxSelfSaves < MafiaConstants.MAX_DOCTOR_SELF_SAVES,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("mafia_doctor_self_save_inc"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "افزایش خودنجاتی دکتر",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (validation is ConfigValidationResult.Invalid) {
                    item(key = "validation_error") {
                        ErrorMessageCard(
                            message = validation.errorsFa.joinToString("\n"),
                            testTag = "mafia_settings_validation_error",
                        )
                    }
                }

                item(key = "save_button") {
                    Button(
                        onClick = { onSave(config) },
                        enabled = validation is ConfigValidationResult.Valid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("mafia_settings_save_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ذخیره تنظیمات مافیا",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationChipsRow(
    title: String,
    options: List<Int>,
    selectedSeconds: Int,
    tagPrefix: String,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { seconds ->
                val selected = seconds == selectedSeconds
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(seconds) },
                    label = { Text("${PersianDigits.format(seconds)} ثانیه") },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else null,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${tagPrefix}_$seconds"),
                )
            }
        }
    }
}

@Composable
private fun MafiaSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
