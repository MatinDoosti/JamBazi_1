package com.example.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.gameapi.GameCategory
import com.example.core.gameapi.GameMetadata
import com.example.core.util.PersianDigits
import com.example.game.battleship.BattleshipConstants
import com.example.game.bluff.BluffConstants
import com.example.game.trivia.TriviaConstants
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.daberna.DabernaConstants
import com.example.game.kahroba.KahrobaConstants
import com.example.game.football.FootballConstants
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chess.ChessConstants
import com.example.game.codenames.CodenamesConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConstants
import com.example.game.khafashi.KhafashiConstants
import com.example.game.mafia.MafiaConstants
import com.example.game.mensch.MenschConstants
import com.example.game.pantomime.PantomimeConstants
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.spy.SpyConstants
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiConstants
import com.example.ui.chaharbarg.SoloChaharBargSetupDialog
import com.example.ui.components.AppShellSalonMood
import com.example.ui.components.AppShellSalonPalette
import com.example.ui.components.AppShellTabletopSurface
import com.example.ui.components.SafeGameArtworkImage
import com.example.ui.components.shellBidiIsolate
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellTightTextStyle
import com.example.ui.theme.GameCategoryRibbonBadge
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight

/**
 * فیلترهای دسته‌بندی کاتالوگ خانه برای مقیاس‌پذیری نرم از ۱۶ به ۲۳+ بازی.
 */
enum class HomeCatalogCategoryFilter(
    val wireCode: String,
    val titleFa: String
) {
    ALL("all", "همه"),
    CARD("card", "کارتی"),
    BOARD_STRATEGY("board_strategy", "تخته‌ای و فکری"),
    PARTY("party", "دورهمی"),
    SPEED_SPORTS("speed_sports", "ورزشی و سرعتی");

    fun matches(game: GameMetadata): Boolean = when (this) {
        ALL -> true
        CARD -> game.category == GameCategory.CARD
        BOARD_STRATEGY -> game.category == GameCategory.STRATEGY
        PARTY -> game.category == GameCategory.HIDDEN_ROLE ||
            game.category == GameCategory.WORD ||
            game.category == GameCategory.PARTY_ACTION
        SPEED_SPORTS -> game.category == GameCategory.PARTY_ACTION
    }
}

private val HOME_POPULARITY_ORDER: List<String> = listOf(
    HokmConstants.GAME_ID,
    MafiaConstants.GAME_ID,
    ChaharBargConstants.GAME_ID,
    MenschConstants.GAME_ID,
    UnoConstants.GAME_ID,
    EsmFamilConstants.GAME_ID,
    SpyConstants.GAME_ID,
    HaftKhabisConstants.GAME_ID,
    CodenamesConstants.GAME_ID,
    DotsAndBoxesConstants.GAME_ID,
    SnakesAndLaddersConstants.GAME_ID,
    TajerShahrConstants.GAME_ID,
    ChessConstants.GAME_ID,
    BattleshipConstants.GAME_ID,
    FootballConstants.GAME_ID,
    BluffConstants.GAME_ID,
    TriviaConstants.GAME_ID,
    GolYaPoochConstants.GAME_ID,
    DabernaConstants.GAME_ID,
    KahrobaConstants.GAME_ID,
    SherYadetNareConstants.GAME_ID,
    PantomimeConstants.GAME_ID,
    KhafashiConstants.GAME_ID,
    YogiConstants.GAME_ID
)

private val HOME_POPULARITY_RANK: Map<String, Int> =
    HOME_POPULARITY_ORDER.withIndex().associate { (index, id) -> id to index }

private val HOME_TOP_POPULAR_IDS: Set<String> = setOf(
    HokmConstants.GAME_ID,
    MafiaConstants.GAME_ID,
    ChaharBargConstants.GAME_ID,
    MenschConstants.GAME_ID
)

private val HOME_SOLO_AI_IDS: Set<String> =
    SOLO_AI_GAME_OPTIONS.mapTo(HashSet()) { it.gameId }

private val HOME_PASS_AND_PLAY_IDS: Set<String> =
    PASS_AND_PLAY_GAME_OPTIONS.mapTo(HashSet()) { it.gameId }

internal fun sortGamesByHomePopularity(games: List<GameMetadata>): List<GameMetadata> {
    return games.withIndex()
        .sortedWith(
            compareBy<IndexedValue<GameMetadata>>(
                { HOME_POPULARITY_RANK[it.value.id] ?: Int.MAX_VALUE },
                { it.index }
            )
        )
        .map { it.value }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onGameClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenPartyStats: () -> Unit = {},
    onOpenPlayerProfile: () -> Unit = {},
    onOpenPartyOrganizer: (() -> Unit)? = null,
    onStartSoloChaharBarg: ((botCount: Int, config: ChaharBargConfig) -> Unit)? = null,
    onOpenSoloAiPicker: (() -> Unit)? = null,
    onOpenPassAndPlayPicker: (() -> Unit)? = null,
    onOpenTournament: (() -> Unit)? = null,
    hasActiveTournament: Boolean = false,
    activeTournamentSubtitleFa: String? = null,
    onLaunchSavedTable: ((com.example.domain.model.SavedTablePreset) -> Unit)? = null,
    onDeleteSavedTable: ((Long) -> Unit)? = null,
    onSaveStarterTemplate: ((com.example.domain.model.SavedTablePreset) -> Unit)? = null
) {
    var showSoloDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf(HomeCatalogCategoryFilter.ALL) }
    val sortedAllGames = remember(uiState.catalogGames) {
        sortGamesByHomePopularity(uiState.catalogGames)
    }
    val sortedGames = remember(sortedAllGames, selectedCategoryFilter) {
        sortedAllGames.filter { selectedCategoryFilter.matches(it) }
    }
    val categoryCounts = remember(sortedAllGames) {
        HomeCatalogCategoryFilter.entries.associateWith { filter ->
            sortedAllGames.count { filter.matches(it) }
        }
    }
    val resolvedSoloClick: (() -> Unit)? = onOpenSoloAiPicker ?: if (onStartSoloChaharBarg != null) {
        { showSoloDialog = true }
    } else null

    AppShellTabletopSurface(
        mood = AppShellSalonMood.ROYAL_PARLOR,
        modifier = modifier.fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = AppShellSalonPalette.IvoryText
                    ),
                    title = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AppShellSalonPalette.WalnutPanel,
                            border = BorderStroke(1.3.dp, shellBrassBorderBrush(0.88f)),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                AppShellSalonPalette.BrassMid.copy(alpha = 0.16f),
                                                Color.Transparent,
                                                AppShellSalonPalette.BrassMid.copy(alpha = 0.16f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Casino,
                                    contentDescription = null,
                                    tint = AppShellSalonPalette.BrassBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = shellTightTextStyle(MaterialTheme.typography.titleMedium),
                                        fontWeight = FontWeight.Black,
                                        color = AppShellSalonPalette.IvoryText,
                                        modifier = Modifier.testTag("home_title")
                                    )
                                    Text(
                                        text = stringResource(R.string.app_tagline),
                                        style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                                        color = AppShellSalonPalette.MutedCream,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = AppShellSalonPalette.WalnutPanel,
                            border = BorderStroke(1.dp, AppShellSalonPalette.BrassMid.copy(alpha = 0.65f)),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            IconButton(
                                onClick = onOpenPartyStats,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_party_stats_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "جام دورهمی و آمار",
                                    tint = AppShellSalonPalette.BrassBright
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = AppShellSalonPalette.WalnutPanel,
                            border = BorderStroke(1.dp, AppShellSalonPalette.BrassMid.copy(alpha = 0.45f)),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.home_settings_cd),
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
                val catalogColumns = when {
                    isLandscape && maxWidth >= 740.dp -> 4
                    isLandscape -> 3
                    else -> 2
                }
                val adaptiveGameRows = remember(sortedGames, catalogColumns) {
                    sortedGames.chunked(catalogColumns)
                }
                val listMaxWidth = if (isLandscape) 1040.dp else 720.dp

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = listMaxWidth)
                        .navigationBarsPadding()
                        .testTag("home_list"),
                    contentPadding = PaddingValues(
                        horizontal = if (maxWidth <= 340.dp) 12.dp else 16.dp,
                        vertical = if (isLandscape) 8.dp else 10.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 12.dp)
                ) {
                    item(key = "hero_banner") {
                        HeroBannerCard(
                            isLandscape = isLandscape,
                            onOpenPlayerProfile = onOpenPlayerProfile,
                            onOpenPartyOrganizer = onOpenPartyOrganizer
                        )
                    }

                    item(key = "room_actions") {
                        RoomActionsGrid(
                            isLandscape = isLandscape,
                            onCreateRoomClick = onCreateRoomClick,
                            onJoinRoomClick = onJoinRoomClick,
                            onSoloClick = resolvedSoloClick,
                            onPassAndPlayClick = onOpenPassAndPlayPicker
                        )
                    }

                    if (onLaunchSavedTable != null) {
                        item(key = "saved_tables") {
                            SavedTablesHomeSection(
                                savedTables = uiState.savedTables,
                                catalogGames = uiState.catalogGames,
                                onLaunchTable = onLaunchSavedTable,
                                onDeleteTable = { id -> onDeleteSavedTable?.invoke(id) },
                                onSaveStarterTemplate = { tpl -> onSaveStarterTemplate?.invoke(tpl) }
                            )
                        }
                    }

                    if (onOpenTournament != null) {
                        item(key = "tournament_entry") {
                            TournamentEntryBannerTile(
                                hasActiveTournament = hasActiveTournament,
                                activeSubtitleFa = activeTournamentSubtitleFa,
                                onClick = onOpenTournament
                            )
                        }
                    }

                    item(key = "catalog_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CatalogSectionHeader(gameCount = sortedGames.size)
                            if (sortedAllGames.isNotEmpty()) {
                                HomeCategoryFilterChipsRow(
                                    selected = selectedCategoryFilter,
                                    counts = categoryCounts,
                                    onSelected = { selectedCategoryFilter = it }
                                )
                            }
                        }
                    }

                    if (sortedAllGames.isEmpty()) {
                        item(key = "catalog_empty") {
                            EmptyCatalogCard()
                        }
                    } else if (sortedGames.isEmpty()) {
                        item(key = "catalog_filter_empty") {
                            EmptyFilteredCatalogCard(
                                filterTitleFa = selectedCategoryFilter.titleFa,
                                onResetFilter = { selectedCategoryFilter = HomeCatalogCategoryFilter.ALL }
                            )
                        }
                    } else {
                        items(
                            items = adaptiveGameRows,
                            key = { row -> "row_" + row.joinToString("_") { it.id } }
                        ) { rowGames ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowGames.forEach { game ->
                                    GameCatalogGridCard(
                                        game = game,
                                        isPopular = game.id in HOME_TOP_POPULAR_IDS,
                                        supportsSoloAi = game.id in HOME_SOLO_AI_IDS,
                                        supportsPassAndPlay = game.id in HOME_PASS_AND_PLAY_IDS,
                                        onClick = { onGameClick(game.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                                repeat(catalogColumns - rowGames.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
    }

    if (showSoloDialog && onOpenSoloAiPicker == null && onStartSoloChaharBarg != null) {
        SoloChaharBargSetupDialog(
            onStartSoloMatch = { botCount, config ->
                showSoloDialog = false
                onStartSoloChaharBarg(botCount, config)
            },
            onDismiss = { showSoloDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroBannerCard(
    isLandscape: Boolean = false,
    onOpenPlayerProfile: () -> Unit = {},
    onOpenPartyOrganizer: (() -> Unit)? = null
) {
    val heroMinHeight = if (isLandscape) 120.dp else 176.dp
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.4.dp,
                brush = shellBrassBorderBrush(0.88f),
                shape = RoundedCornerShape(24.dp)
            )
            .testTag("home_hero_card"),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = heroMinHeight)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hub_hero),
                contentDescription = stringResource(R.string.home_hero_image_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.scrim.copy(alpha = 0.22f),
                                MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.scrim.copy(alpha = 0.86f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                Color.Transparent,
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = heroMinHeight)
                    .padding(if (isLandscape) 14.dp else 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WifiOff,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.app_offline_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenPlayerProfile,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_profile_stats_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "پروفایل و آمار",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (onOpenPartyOrganizer != null) {
                            Surface(
                                onClick = onOpenPartyOrganizer,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_party_organizer_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Casino,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "ابزار دورهمی",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_hero_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.home_hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * شبکه اقدامات اصلی در صفحه خانه (RTL):
 * در پرتره دقیقاً ۲×۲ (ردیف اول: راست = ساخت اتاق، چپ = پیوستن به اتاق؛ ردیف دوم: راست = تک‌نفره، چپ = تک‌گوشی)
 * و در لنداسکیپ عریض یک ردیف ۴ستونه یکپارچه برای دید هم‌زمان بنر و کاتالوگ.
 */
@Composable
private fun RoomActionsGrid(
    isLandscape: Boolean = false,
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
    onSoloClick: (() -> Unit)? = null,
    onPassAndPlayClick: (() -> Unit)? = null
) {
    val tileMinHeight = if (isLandscape) 94.dp else 112.dp
    if (isLandscape && (onSoloClick != null || onPassAndPlayClick != null)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeActionTile(
                title = "ساخت اتاق",
                subtitle = "شبکه محلی (آنلاین به‌زودی)",
                icon = Icons.Filled.AddCircle,
                containerColor = Color(0xFF0E9F7D),
                bottomLipColor = Color(0xFF065F46),
                contentColor = Color.White,
                iconBadgeColor = Color.White.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, Color(0x886EE7B7)),
                testTag = "create_room_button",
                onClick = onCreateRoomClick,
                minHeight = tileMinHeight,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            HomeActionTile(
                title = "پیوستن به اتاق",
                subtitle = "وای‌فای یا کد محلی",
                icon = Icons.AutoMirrored.Filled.Login,
                containerColor = Color(0xFF246BCE),
                bottomLipColor = Color(0xFF153E7E),
                contentColor = Color.White,
                iconBadgeColor = Color.White.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, Color(0x8893C5FD)),
                testTag = "join_room_button",
                onClick = onJoinRoomClick,
                minHeight = tileMinHeight,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            if (onSoloClick != null) {
                HomeActionTile(
                    title = "بازی تک‌نفره",
                    subtitle = "رقابت با هوش مصنوعی",
                    icon = Icons.Filled.SmartToy,
                    containerColor = Color(0xFFE08E1B),
                    bottomLipColor = Color(0xFF8F5206),
                    contentColor = Color(0xFFFFFDF7),
                    iconBadgeColor = Color.White.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, Color(0xAAFFE08A)),
                    testTag = "solo_chahar_barg_button",
                    onClick = onSoloClick,
                    minHeight = tileMinHeight,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            if (onPassAndPlayClick != null) {
                HomeActionTile(
                    title = "بازی روی یک گوشی",
                    subtitle = "دورهمی بدون نیاز به اتصال",
                    icon = Icons.Filled.PhoneAndroid,
                    containerColor = Color(0xFF7C3AED),
                    bottomLipColor = Color(0xFF4C1D95),
                    contentColor = Color.White,
                    iconBadgeColor = Color.White.copy(alpha = 0.22f),
                    iconTint = Color.White,
                    border = BorderStroke(1.dp, Color(0x99C4B5FD)),
                    testTag = "home_pass_and_play_button",
                    onClick = onPassAndPlayClick,
                    minHeight = tileMinHeight,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // ردیف ۱: ساخت اتاق (شروع/راست) | پیوستن به اتاق (پایان/چپ)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeActionTile(
                title = "ساخت اتاق",
                subtitle = "شبکه محلی (آنلاین به‌زودی)",
                icon = Icons.Filled.AddCircle,
                containerColor = Color(0xFF0E9F7D),
                bottomLipColor = Color(0xFF065F46),
                contentColor = Color.White,
                iconBadgeColor = Color.White.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, Color(0x886EE7B7)),
                testTag = "create_room_button",
                onClick = onCreateRoomClick,
                minHeight = tileMinHeight,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            HomeActionTile(
                title = "پیوستن به اتاق",
                subtitle = "وای‌فای یا کد محلی",
                icon = Icons.AutoMirrored.Filled.Login,
                containerColor = Color(0xFF246BCE),
                bottomLipColor = Color(0xFF153E7E),
                contentColor = Color.White,
                iconBadgeColor = Color.White.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, Color(0x8893C5FD)),
                testTag = "join_room_button",
                onClick = onJoinRoomClick,
                minHeight = tileMinHeight,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // ردیف ۲: بازی تک‌نفره (زیر ساخت اتاق) | بازی روی یک گوشی (زیر پیوستن به اتاق)
        if (onSoloClick != null || onPassAndPlayClick != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onSoloClick != null) {
                    HomeActionTile(
                        title = "بازی تک‌نفره",
                        subtitle = "رقابت با هوش مصنوعی",
                        icon = Icons.Filled.SmartToy,
                        containerColor = Color(0xFFE08E1B),
                        bottomLipColor = Color(0xFF8F5206),
                        contentColor = Color(0xFFFFFDF7),
                        iconBadgeColor = Color.White.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, Color(0xAAFFE08A)),
                        testTag = "solo_chahar_barg_button",
                        onClick = onSoloClick,
                        minHeight = tileMinHeight,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                if (onPassAndPlayClick != null) {
                    HomeActionTile(
                        title = "بازی روی یک گوشی",
                        subtitle = "دورهمی بدون نیاز به اتصال",
                        icon = Icons.Filled.PhoneAndroid,
                        containerColor = Color(0xFF7C3AED),
                        bottomLipColor = Color(0xFF4C1D95),
                        contentColor = Color.White,
                        iconBadgeColor = Color.White.copy(alpha = 0.22f),
                        iconTint = Color.White,
                        border = BorderStroke(1.dp, Color(0x99C4B5FD)),
                        testTag = "home_pass_and_play_button",
                        onClick = onPassAndPlayClick,
                        minHeight = tileMinHeight,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HomeActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    bottomLipColor: Color,
    contentColor: Color,
    iconBadgeColor: Color,
    border: BorderStroke?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = contentColor,
    minHeight: androidx.compose.ui.unit.Dp = 112.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lipDepth = 5.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) lipDepth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 70),
        label = "home_action_press"
    )
    val topHighlight = remember(containerColor) {
        Color(
            red = (containerColor.red + (1f - containerColor.red) * 0.25f).coerceIn(0f, 1f),
            green = (containerColor.green + (1f - containerColor.green) * 0.25f).coerceIn(0f, 1f),
            blue = (containerColor.blue + (1f - containerColor.blue) * 0.25f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        // 3D beveled bottom lip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = lipDepth)
                .background(color = bottomLipColor, shape = shape)
        )
        // Glossy raised arcade button face
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = lipDepth)
                .offset(y = pressOffset)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(topHighlight, containerColor)
                    ),
                    shape = shape
                )
                .let { if (border != null) it.border(border, shape) else it }
        ) {
            // Top specular highlight sheen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                        ),
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBadgeColor)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.90f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TournamentEntryBannerTile(
    hasActiveTournament: Boolean,
    activeSubtitleFa: String?,
    onClick: () -> Unit
) {
    val obsidianDark = com.example.ui.theme.NightBackground
    val obsidianDeep = com.example.ui.theme.NightSurface
    val goldAccent = com.example.ui.theme.SaffronGoldLight
    val emeraldTint = com.example.ui.theme.CardSelectionEmerald

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (hasActiveTournament) 1.5.dp else 1.dp,
            color = if (hasActiveTournament) goldAccent.copy(alpha = 0.8f) else goldAccent.copy(alpha = 0.35f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .testTag("home_tournament_tile")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            obsidianDark,
                            obsidianDeep,
                            emeraldTint.copy(alpha = 0.28f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(goldAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = goldAccent,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "جام دورهمی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = activeSubtitleFa?.takeIf { it.isNotBlank() }
                        ?: "تورنمنت چندبازی با جدول امتیاز و سکوی قهرمانی",
                    style = MaterialTheme.typography.labelSmall,
                    color = com.example.ui.theme.NightOnSurfaceSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasActiveTournament) {
                Surface(
                    shape = CircleShape,
                    color = goldAccent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {}
                        .testTag("home_tournament_active_badge")
                ) {
                    Text(
                        text = "ادامه جام فعال",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = goldAccent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeCategoryFilterChipsRow(
    selected: HomeCatalogCategoryFilter,
    counts: Map<HomeCatalogCategoryFilter, Int>,
    onSelected: (HomeCatalogCategoryFilter) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_category_filter_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(
            items = HomeCatalogCategoryFilter.entries,
            key = { it.wireCode }
        ) { filter ->
            val isSelected = filter == selected
            val count = counts[filter] ?: 0
            val chipShape = RoundedCornerShape(50)
            Surface(
                onClick = { onSelected(filter) },
                shape = chipShape,
                color = if (isSelected) Color(0xFF1A4B49) else AppShellSalonPalette.WalnutPanel,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    brush = if (isSelected) {
                        shellBrassBorderBrush(0.95f)
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(Color(0x4DFFFFFF), AppShellSalonPalette.BrassMid.copy(alpha = 0.24f))
                        )
                    }
                ),
                shadowElevation = if (isSelected) 5.dp else 2.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 36.dp)
                    .testTag("home_category_chip_${filter.wireCode}")
            ) {
                Box {
                    // Glossy top specular sheen
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (isSelected) 0.22f else 0.10f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.16f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = filter.titleFa,
                            style = shellTightTextStyle(MaterialTheme.typography.labelLarge),
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                            color = if (isSelected) AppShellSalonPalette.IvoryText else AppShellSalonPalette.MutedCream,
                            maxLines = 1
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                AppShellSalonPalette.BrassMid.copy(alpha = 0.28f)
                            } else {
                                Color(0x28FFFFFF)
                            }
                        ) {
                            Text(
                                text = shellBidiIsolate(PersianDigits.format(count)),
                                style = shellTightTextStyle(
                                    MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    tabularNums = true
                                ),
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) AppShellSalonPalette.BrassBright else Color(0xFFB5CBC5),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFilteredCatalogCard(
    filterTitleFa: String,
    onResetFilter: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_filtered_empty_state"),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xCC112230),
        border = BorderStroke(1.dp, SaffronGoldLight.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "هنوز بازی در دسته «$filterTitleFa» ثبت نشده است",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFF3D4)
            )
            Surface(
                onClick = onResetFilter,
                shape = CircleShape,
                color = AppShellSalonPalette.BrassMid,
                contentColor = AppShellSalonPalette.WalnutDeep,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "نمایش همه بازی‌ها",
                        style = shellTightTextStyle(MaterialTheme.typography.labelMedium),
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogSectionHeader(gameCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.home_catalog_title),
                style = shellTightTextStyle(MaterialTheme.typography.titleLarge),
                fontWeight = FontWeight.Black,
                color = AppShellSalonPalette.IvoryText
            )
            Text(
                text = "مرتب‌شده بر اساس محبوبیت دورهمی",
                style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                color = AppShellSalonPalette.MutedCream
            )
        }
        Surface(
            shape = CircleShape,
            color = AppShellSalonPalette.WalnutPanel,
            contentColor = AppShellSalonPalette.BrassBright,
            border = BorderStroke(1.dp, shellBrassBorderBrush(0.75f))
        ) {
            Text(
                text = stringResource(
                    R.string.home_catalog_count_format,
                    PersianDigits.format(gameCount)
                ),
                style = shellTightTextStyle(MaterialTheme.typography.labelMedium, tabularNums = true),
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("catalog_count_badge")
            )
        }
    }
}

@Composable
private fun EmptyCatalogCard() {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_catalog_state"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Extension,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.home_catalog_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.home_catalog_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AssistChip(
                onClick = {},
                enabled = false,
                label = {
                    Text(
                        text = stringResource(R.string.home_catalog_upcoming_chip),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    disabledLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameCatalogGridCard(
    game: GameMetadata,
    isPopular: Boolean,
    supportsSoloAi: Boolean,
    supportsPassAndPlay: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "game_card_press_scale"
    )
    val lipDepth = 4.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) lipDepth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 65),
        label = "game_card_lip_offset"
    )
    val tileShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(tileShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("game_card_${game.id}")
    ) {
        // 3D carved-walnut cartridge bottom lip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = lipDepth)
                .background(
                    color = AppShellSalonPalette.WalnutDeep,
                    shape = tileShape
                )
        )
        // Glossy board-box face
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = lipDepth)
                .offset(y = pressOffset)
                .clip(tileShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF1F2B2E), AppShellSalonPalette.WalnutCard)
                    )
                )
                .border(
                    width = if (isPopular) 1.5.dp else 1.dp,
                    brush = if (isPopular) {
                        shellBrassBorderBrush(0.95f)
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                AppShellSalonPalette.BrassBright.copy(alpha = 0.34f),
                                AppShellSalonPalette.BrassMid.copy(alpha = 0.18f)
                            )
                        )
                    },
                    shape = tileShape
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
            ) {
                SafeGameArtworkImage(
                    cardImageRes = game.cardImageRes,
                    contentDescription = game.titleFa,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.14f),
                                    Color.Black.copy(alpha = 0.22f),
                                    Color(0xCC0D1824)
                                )
                            )
                        )
                )

                // Category ribbon badge at top-end (RTL left)
                GameCategoryRibbonBadge(
                    label = game.category.titleFa,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                )

                if (isPopular) {
                    Surface(
                        shape = CircleShape,
                        color = SaffronGold,
                        contentColor = Color(0xFF1C1917),
                        border = BorderStroke(0.8.dp, Color(0xFFFFF3C4)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "محبوب",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xCC09131C),
                    contentColor = Color(0xFFFFF8E8),
                    border = BorderStroke(0.8.dp, SaffronGoldLight.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(7.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = SaffronGoldLight,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = game.playerLimit.badgeTextFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = game.titleFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFF8EE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (supportsSoloAi) {
                        GameCapabilityChip(
                            label = "هوش مصنوعی",
                            containerColor = Color(0x3BE08E1B),
                            contentColor = SaffronGoldLight
                        )
                    }
                    if (supportsPassAndPlay) {
                        GameCapabilityChip(
                            label = "تک‌گوشی",
                            containerColor = Color(0x3D10B981),
                            contentColor = Color(0xFF86EFAC)
                        )
                    }
                    if (!supportsSoloAi && !supportsPassAndPlay) {
                        GameCapabilityChip(
                            label = game.category.titleFa,
                            containerColor = Color(0x337DD3FC),
                            contentColor = Color(0xFFBAE6FD)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCapabilityChip(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 1.5.dp)
        )
    }
}
