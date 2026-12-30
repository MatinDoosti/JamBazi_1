package com.example.ui.chess

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BotDifficulty
import com.example.domain.model.SavedTablePlayMode
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.SavedTableSummaryBuilder
import com.example.game.chess.ChessColorPreference
import com.example.game.chess.ChessConstants
import com.example.game.chess.ChessRulesConfig
import com.example.game.chess.ChessVariant
import com.example.ui.session.BotDifficultyPillRow
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight

/**
 * پنجره راه‌اندازی مستقیم بازی تک‌نفره «شطرنج» در برابر هوش مصنوعی سه‌سطحی.
 * کاملاً آفلاین و بدون عبور از لابی LAN (مطابق قوانین فاز ۵۴).
 */
@Composable
fun SoloChessSetupDialog(
    onStartSoloMatch: (config: ChessRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onSaveAsTable: ((SavedTablePreset) -> Unit)? = null
) {
    var selectedVariant by remember { mutableStateOf(ChessVariant.CLASSIC) }
    var selectedColor by remember { mutableStateOf(ChessColorPreference.WHITE) }
    var difficulty by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xF71A1512),
        titleContentColor = Color(0xFFFFEFC8),
        textContentColor = Color(0xFFF3E7D4),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("solo_chess_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(SaffronGold.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SmartToy,
                    contentDescription = null,
                    tint = SaffronGoldLight,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "شطرنج تک‌نفره با هوش مصنوعی",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = Color(0xFFFFEFC8)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "چیدمان‌های محبوب",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SaffronGoldLight
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChessSetupChoiceChip(
                        title = "بلیتس ۳+۲",
                        subtitle = null,
                        selected = selectedVariant == ChessVariant.BLITZ_3_2 && difficulty == BotDifficulty.HARD,
                        onClick = {
                            selectedVariant = ChessVariant.BLITZ_3_2
                            difficulty = BotDifficulty.HARD
                        },
                        testTag = "solo_chess_preset_blitz",
                        modifier = Modifier.weight(1f)
                    )
                    ChessSetupChoiceChip(
                        title = "رپید ۱۰'",
                        subtitle = null,
                        selected = selectedVariant == ChessVariant.RAPID_10_0 && difficulty == BotDifficulty.MEDIUM,
                        onClick = {
                            selectedVariant = ChessVariant.RAPID_10_0
                            difficulty = BotDifficulty.MEDIUM
                        },
                        testTag = "solo_chess_preset_rapid",
                        modifier = Modifier.weight(1f)
                    )
                    ChessSetupChoiceChip(
                        title = "فیشر ۹۶۰",
                        subtitle = null,
                        selected = selectedVariant == ChessVariant.CHESS960 && selectedColor == ChessColorPreference.RANDOM,
                        onClick = {
                            selectedVariant = ChessVariant.CHESS960
                            selectedColor = ChessColorPreference.RANDOM
                        },
                        testTag = "solo_chess_preset_chess960",
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "گونه بازی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SaffronGoldLight
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChessVariant.entries.chunked(2).forEach { rowVariants ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowVariants.forEach { variant ->
                                ChessSetupChoiceChip(
                                    title = variant.titleFa,
                                    subtitle = variant.subtitleFa,
                                    selected = selectedVariant == variant,
                                    onClick = { selectedVariant = variant },
                                    testTag = "solo_chess_variant_${variant.wireCode.lowercase()}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "رنگ مهره‌های شما",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SaffronGoldLight
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChessColorPreference.entries.forEach { pref ->
                        ChessSetupChoiceChip(
                            title = pref.labelFa,
                            subtitle = null,
                            selected = selectedColor == pref,
                            onClick = { selectedColor = pref },
                            testTag = "solo_chess_color_${pref.wireCode.lowercase()}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SaffronGoldLight
                )
                BotDifficultyPillRow(
                    selected = difficulty,
                    onSelected = { difficulty = it },
                    testTagPrefix = "solo_chess_difficulty_"
                )
                if (onSaveAsTable != null) {
                    TextButton(
                        onClick = {
                            onSaveAsTable(
                                SavedTablePreset(
                                    gameId = ChessConstants.GAME_ID,
                                    tableNameFa = SavedTableSummaryBuilder.defaultTableNameFa(
                                        gameId = ChessConstants.GAME_ID,
                                        gameTitleFa = "شطرنج",
                                        playMode = SavedTablePlayMode.SOLO_AI,
                                        playerCount = 2
                                    ),
                                    playMode = SavedTablePlayMode.SOLO_AI,
                                    playerCount = 2,
                                    botCount = 1,
                                    botDifficulty = difficulty,
                                    gameConfigEntries = ChessRulesConfig(
                                        variant = selectedVariant,
                                        firstPlayerColor = selectedColor
                                    ).toRawConfigMap()
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("solo_chess_save_table_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = null,
                            tint = SaffronGoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ذخیره این میز در میزهای آماده", color = SaffronGoldLight)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartSoloMatch(
                        ChessRulesConfig(
                            variant = selectedVariant,
                            firstPlayerColor = selectedColor
                        ),
                        difficulty
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF10B981),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("solo_chess_start_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("شروع فوری بازی", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = Color(0xFFE5D2B5))
            }
        }
    )
}

@Composable
private fun ChessSetupChoiceChip(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = if (subtitle != null) 54.dp else 48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color(0xFF4A2E1A) else Color(0xFF28211D),
        contentColor = if (selected) Color(0xFFFFF3D4) else Color(0xFFD0C3B4),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) SaffronGoldLight else Color(0x44FFFFFF)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color(0xFFF3D79B) else Color(0xFFAFA293),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
