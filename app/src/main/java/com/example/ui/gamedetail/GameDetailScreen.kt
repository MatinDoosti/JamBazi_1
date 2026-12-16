package com.example.ui.gamedetail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.gameapi.GameMetadata
import com.example.core.gameapi.GameSettingSpec
import com.example.core.util.PersianDigits
import com.example.ui.components.SafeGameArtworkImage

/**
 * صفحه جزئیات و قوانین بازی که به‌صورت کاملاً خودتوصیف از [GameMetadata] ساخته می‌شود
 * تا هر پلاگین آینده بدون تغییر در پوسته اصلی، راهنما و توضیحات تنظیمات فارسی خود را نمایش دهد.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    game: GameMetadata,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onCreateRoomWithGame: (() -> Unit)? = null
) {
    BackHandler(onBack = onNavigateBack)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = game.titleFa,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag("game_detail_title")
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("game_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.game_detail_back_cd)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding()
                    .testTag("game_detail_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "banner") {
                    SafeGameArtworkImage(
                        cardImageRes = game.cardImageRes,
                        contentDescription = game.titleFa,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(MaterialTheme.shapes.extraLarge)
                    )
                }

                if (onCreateRoomWithGame != null) {
                    item(key = "start_room_cta") {
                        Button(
                            onClick = onCreateRoomWithGame,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("game_detail_create_room_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ساخت اتاق با «${game.titleFa}»",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }

                item(key = "rules_header") {
                    Text(
                        text = stringResource(R.string.game_detail_rules_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                item(key = "guide_card") {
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
                            Text(
                                text = game.guide.summaryFa,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_objective_label),
                                body = game.guide.objectiveFa
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_basic_rules_label),
                                body = game.guide.basicRulesFa
                                    .mapIndexed { index, rule ->
                                        "${PersianDigits.format(index + 1)}. $rule"
                                    }
                                    .joinToString("\n")
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_participation_label),
                                body = game.guide.howPlayersParticipateFa
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_win_condition_label),
                                body = game.guide.winConditionFa
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_players_label),
                                body = "${game.playerLimit.badgeTextFa} — ${game.guide.playerCountExplanationFa}"
                            )
                        }
                    }
                }

                if (game.settingSpecs.isNotEmpty()) {
                    item(key = "settings_header") {
                        Text(
                            text = stringResource(R.string.game_detail_settings_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    items(
                        items = game.settingSpecs,
                        key = { it.key }
                    ) { spec ->
                        ExplainedSettingCard(spec = spec)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideItem(
    label: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExplainedSettingCard(spec: GameSettingSpec) {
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = spec.titleFa,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = spec.whatItDoesFa,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(
                    R.string.game_detail_setting_impact_prefix,
                    spec.gameplayEffectFa
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(
                    R.string.game_detail_setting_default_prefix,
                    spec.recommendedValueFa
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            if (!spec.constraintsFa.isNullOrBlank()) {
                Text(
                    text = stringResource(
                        R.string.game_detail_setting_constraint_prefix,
                        spec.constraintsFa
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
