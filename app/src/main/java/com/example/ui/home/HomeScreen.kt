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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CardDefaults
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
import com.example.ui.components.AppShellLightPalette
import com.example.ui.components.AppShellSalonMood
import com.example.ui.components.AppShellSalonPalette
import com.example.ui.components.AppShellTabletopSurface
import com.example.ui.components.SafeGameArtworkImage
import com.example.ui.components.shellAccentColor
import com.example.ui.components.shellBidiIsolate
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellCardColor
import com.example.ui.components.shellPanelColor
import com.example.ui.components.shellPrimaryTextColor
import com.example.ui.components.shellSecondaryTextColor
import com.example.ui.components.shellTightTextStyle
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.GameCategoryRibbonBadge
import com.example.ui.theme.LocalJamBaziIsDarkTheme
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
    onSaveStarterTemplate: ((com.example.domain.model.SavedTablePreset) -> Unit)? = null,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleThemeMode: (() -> Unit)? = null
) {
    var showSoloDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf(HomeCatalogCategoryFilter.ALL) }
    val isDark = LocalJamBaziIsDarkTheme.current
    val effectiveIsDark = themeMode == AppThemeMode.DARK || (themeMode == AppThemeMode.SYSTEM && isDark)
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
        respectTableThemeOverride = false,
        modifier = modifier.fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                HomeSymmetricTopBar(
                    isDark = effectiveIsDark,
                    onOpenPlayerProfile = onOpenPlayerProfile,
                    onToggleThemeMode = { onToggleThemeMode?.invoke() },
                    onOpenPartyStats = onOpenPartyStats,
                    onOpenSettings = onOpenSettings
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
                        horizontal = if (maxWidth <= 340.dp) 10.dp else 16.dp,
                        vertical = if (isLandscape) 8.dp else 10.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 14.dp)
                ) {
                    item(key = "room_actions") {
                        RoomActionsGrid(
                            isLandscape = isLandscape,
                            compactWidth = maxWidth <= 340.dp,
                            onCreateRoomClick = onCreateRoomClick,
                            onJoinRoomClick = onJoinRoomClick,
                            onSoloClick = resolvedSoloClick,
                            onPassAndPlayClick = onOpenPassAndPlayPicker,
                            onOpenTournament = onOpenTournament,
                            hasActiveTournament = hasActiveTournament,
                            activeTournamentSubtitleFa = activeTournamentSubtitleFa,
                            onOpenPartyOrganizer = onOpenPartyOrganizer
                        )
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

/**
 * نوار بالای کاملاً متقارن ۵ بخشی صفحه خانه (RTL):
 * - سمت راست دور: پروفایل و آمار (فقط آیکون ۴۸dp)
 * - سمت راست داخل: تغییر حالت تیره/روشن ماه/خورشید (فقط آیکون ۴۸dp)
 * - مرکز دقیق: تنها عنوان «جمع‌بازی» داخل قاب شیک جواهری/طلایی (بدون زیرعنوان و بدون آیکون)
 * - سمت چپ داخل: جام و آمار دورهمی (فقط آیکون ۴۸dp)
 * - سمت چپ دور: تنظیمات (فقط آیکون ۴۸dp)
 */
@Composable
private fun HomeSymmetricTopBar(
    isDark: Boolean,
    onOpenPlayerProfile: () -> Unit,
    onToggleThemeMode: () -> Unit,
    onOpenPartyStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val panelColor = shellPanelColor()
    val primaryText = shellPrimaryTextColor()
    val accentColor = shellAccentColor()
    val borderBrush = shellBrassBorderBrush(if (isDark) 0.88f else 0.72f)
    val buttonBorderColor = AppShellSalonPalette.BrassMid.copy(alpha = if (isDark) 0.52f else 0.48f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // RTL slot 1 (Far Right): Profile & Stats
            HomeHeaderCircleIconButton(
                icon = Icons.Filled.Person,
                contentDescription = "پروفایل و آمار",
                tint = primaryText,
                containerColor = panelColor,
                borderColor = buttonBorderColor,
                testTag = "home_profile_stats_button",
                onClick = onOpenPlayerProfile
            )

            // RTL slot 2 (Inner Right): Moon / Sun Theme Toggle
            HomeHeaderCircleIconButton(
                icon = if (isDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                contentDescription = if (isDark) "تغییر به حالت روشن" else "تغییر به حالت تیره",
                tint = if (isDark) AppShellSalonPalette.BrassBright else Color(0xFFD97706),
                containerColor = panelColor,
                borderColor = buttonBorderColor,
                testTag = "home_theme_toggle_button",
                onClick = onToggleThemeMode
            )

            // Exact Center: Title plaque ONLY ("جمع‌بازی")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    border = BorderStroke(1.4.dp, borderBrush),
                    shadowElevation = if (isDark) 4.dp else 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (isDark) {
                                        listOf(
                                            Color(0xFF143C38),
                                            Color(0xFF1D4F49),
                                            Color(0xFF143C38)
                                        )
                                    } else {
                                        listOf(
                                            Color(0xFF0E6B53),
                                            Color(0xFF138065),
                                            Color(0xFF0E6B53)
                                        )
                                    }
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = shellTightTextStyle(MaterialTheme.typography.titleMedium),
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFF8E8),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_title")
                        )
                    }
                }
            }

            // RTL slot 4 (Inner Left): Tournament / Cup Stats
            HomeHeaderCircleIconButton(
                icon = Icons.Filled.EmojiEvents,
                contentDescription = "جام دورهمی و آمار",
                tint = accentColor,
                containerColor = panelColor,
                borderColor = buttonBorderColor,
                testTag = "home_party_stats_button",
                onClick = onOpenPartyStats
            )

            // RTL slot 5 (Far Left): Settings
            HomeHeaderCircleIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.home_settings_cd),
                tint = primaryText,
                containerColor = panelColor,
                borderColor = buttonBorderColor,
                testTag = "settings_button",
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun HomeHeaderCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private data class BentoActionSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val containerColor: Color,
    val bottomLipColor: Color,
    val borderColor: Color,
    val testTag: String,
    val onClick: () -> Unit,
    val badgeText: String? = null
)

/**
 * شبکه متقارن ۶ کارت هم‌اندازه (۳×۲ در پرتره، ۲×۳ در لنداسکیپ عریض):
 * ردیف ۱: ساخت اتاق | پیوستن به اتاق
 * ردیف ۲: بازی تک‌نفره | بازی روی یک گوشی
 * ردیف ۳: جام دورهمی | ابزار دورهمی
 */
@Composable
private fun RoomActionsGrid(
    isLandscape: Boolean = false,
    compactWidth: Boolean = false,
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
    onSoloClick: (() -> Unit)? = null,
    onPassAndPlayClick: (() -> Unit)? = null,
    onOpenTournament: (() -> Unit)? = null,
    hasActiveTournament: Boolean = false,
    activeTournamentSubtitleFa: String? = null,
    onOpenPartyOrganizer: (() -> Unit)? = null
) {
    val tileMinHeight = when {
        isLandscape -> 96.dp
        compactWidth -> 108.dp
        else -> 114.dp
    }
    val cards = buildList {
        add(
            BentoActionSpec(
                title = "ساخت اتاق",
                subtitle = "شبکه محلی",
                icon = Icons.Filled.AddCircle,
                containerColor = Color(0xFF0E9F7D),
                bottomLipColor = Color(0xFF065F46),
                borderColor = Color(0x886EE7B7),
                testTag = "create_room_button",
                onClick = onCreateRoomClick
            )
        )
        add(
            BentoActionSpec(
                title = "پیوستن به اتاق",
                subtitle = "وای‌فای یا کد محلی",
                icon = Icons.AutoMirrored.Filled.Login,
                containerColor = Color(0xFF246BCE),
                bottomLipColor = Color(0xFF153E7E),
                borderColor = Color(0x8893C5FD),
                testTag = "join_room_button",
                onClick = onJoinRoomClick
            )
        )
        if (onSoloClick != null) {
            add(
                BentoActionSpec(
                    title = "بازی تک‌نفره",
                    subtitle = "رقابت با هوش مصنوعی",
                    icon = Icons.Filled.SmartToy,
                    containerColor = Color(0xFFD98212),
                    bottomLipColor = Color(0xFF8F4E04),
                    borderColor = Color(0xAAFFE08A),
                    testTag = "solo_chahar_barg_button",
                    onClick = onSoloClick
                )
            )
        }
        if (onPassAndPlayClick != null) {
            add(
                BentoActionSpec(
                    title = "بازی روی یک گوشی",
                    subtitle = "دورهمی بدون نیاز به اتصال",
                    icon = Icons.Filled.PhoneAndroid,
                    containerColor = Color(0xFF7C3AED),
                    bottomLipColor = Color(0xFF4C1D95),
                    borderColor = Color(0x99C4B5FD),
                    testTag = "home_pass_and_play_button",
                    onClick = onPassAndPlayClick
                )
            )
        }
        if (onOpenTournament != null) {
            add(
                BentoActionSpec(
                    title = "جام دورهمی",
                    subtitle = activeTournamentSubtitleFa?.takeIf { it.isNotBlank() }
                        ?: "تورنمنت چند بازی آفلاین",
                    icon = Icons.Filled.EmojiEvents,
                    containerColor = Color(0xFF145463),
                    bottomLipColor = Color(0xFF0A2E38),
                    borderColor = Color(0xCCFDE68A),
                    testTag = "home_tournament_tile",
                    onClick = onOpenTournament,
                    badgeText = if (hasActiveTournament) "فعال" else null
                )
            )
        }
        if (onOpenPartyOrganizer != null) {
            add(
                BentoActionSpec(
                    title = "ابزار دورهمی",
                    subtitle = "پیشنهاد بازی، قرعه‌کشی و تیم‌بندی",
                    icon = Icons.Filled.Build,
                    containerColor = Color(0xFFAD2E56),
                    bottomLipColor = Color(0xFF6B1531),
                    borderColor = Color(0x99FDA4AF),
                    testTag = "home_party_organizer_button",
                    onClick = onOpenPartyOrganizer
                )
            )
        }
    }

    val columns = if (isLandscape) 3 else 2
    val rows = remember(cards, columns) { cards.chunked(columns) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowSpecs ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowSpecs.forEach { spec ->
                    HomeActionTile(
                        title = spec.title,
                        subtitle = spec.subtitle,
                        icon = spec.icon,
                        containerColor = spec.containerColor,
                        bottomLipColor = spec.bottomLipColor,
                        contentColor = Color.White,
                        iconBadgeColor = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, spec.borderColor),
                        testTag = spec.testTag,
                        onClick = spec.onClick,
                        badgeText = spec.badgeText,
                        minHeight = tileMinHeight,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                repeat(columns - rowSpecs.size) {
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
    badgeText: String? = null,
    minHeight: androidx.compose.ui.unit.Dp = 114.dp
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
            red = (containerColor.red + (1f - containerColor.red) * 0.22f).coerceIn(0f, 1f),
            green = (containerColor.green + (1f - containerColor.green) * 0.22f).coerceIn(0f, 1f),
            blue = (containerColor.blue + (1f - containerColor.blue) * 0.22f).coerceIn(0f, 1f),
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
        // Raised tactile face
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
                        ),
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(iconBadgeColor)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = AppShellSalonPalette.BrassBright,
                            contentColor = Color(0xFF1F1606),
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {}
                                .testTag("home_tournament_active_badge")
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = contentColor,
                        maxLines = 1,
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
private fun HomeCategoryFilterChipsRow(
    selected: HomeCatalogCategoryFilter,
    counts: Map<HomeCatalogCategoryFilter, Int>,
    onSelected: (HomeCatalogCategoryFilter) -> Unit
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val panelColor = shellPanelColor()
    val primaryText = shellPrimaryTextColor()
    val secondaryText = shellSecondaryTextColor()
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
            val chipBg = when {
                isSelected && isDark -> Color(0xFF1A4B49)
                isSelected -> Color(0xFF0E6B53)
                else -> panelColor
            }
            val chipTextColor = when {
                isSelected -> Color(0xFFFFF8EB)
                else -> primaryText
            }
            val badgeBg = when {
                isSelected && isDark -> AppShellSalonPalette.BrassMid.copy(alpha = 0.28f)
                isSelected -> Color.White.copy(alpha = 0.22f)
                isDark -> Color(0x28FFFFFF)
                else -> Color(0xFFEDE2CE)
            }
            val badgeTextColor = when {
                isSelected && isDark -> AppShellSalonPalette.BrassBright
                isSelected -> Color(0xFFFFF8EB)
                isDark -> Color(0xFFB5CBC5)
                else -> secondaryText
            }
            Surface(
                onClick = { onSelected(filter) },
                shape = chipShape,
                color = chipBg,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    brush = if (isSelected) {
                        shellBrassBorderBrush(0.95f)
                    } else {
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(Color(0x4DFFFFFF), AppShellSalonPalette.BrassMid.copy(alpha = 0.24f))
                            } else {
                                listOf(Color(0xFFCDB996), Color(0xFFB59F79))
                            }
                        )
                    }
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 36.dp)
                    .testTag("home_category_chip_${filter.wireCode}")
            ) {
                Box {
                    if (isDark) {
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
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = filter.titleFa,
                            style = shellTightTextStyle(MaterialTheme.typography.labelLarge),
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                            color = chipTextColor,
                            maxLines = 1
                        )
                        Surface(
                            shape = CircleShape,
                            color = badgeBg
                        ) {
                            Text(
                                text = shellBidiIsolate(PersianDigits.format(count)),
                                style = shellTightTextStyle(
                                    MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    tabularNums = true
                                ),
                                fontWeight = FontWeight.Bold,
                                color = badgeTextColor,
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
    val isDark = LocalJamBaziIsDarkTheme.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_filtered_empty_state"),
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) Color(0xCC112230) else AppShellLightPalette.PanelSurface,
        border = BorderStroke(1.dp, if (isDark) SaffronGoldLight.copy(alpha = 0.35f) else Color(0xFFC5B191))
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
                color = if (isDark) Color(0xFFFFF3D4) else AppShellLightPalette.InkPrimary
            )
            Surface(
                onClick = onResetFilter,
                shape = CircleShape,
                color = if (isDark) AppShellSalonPalette.BrassMid else AppShellLightPalette.AccentEmerald,
                contentColor = if (isDark) AppShellSalonPalette.WalnutDeep else Color.White,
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
    val isDark = LocalJamBaziIsDarkTheme.current
    val primaryText = shellPrimaryTextColor()
    val secondaryText = shellSecondaryTextColor()
    val badgeBg = shellPanelColor()
    val badgeText = shellAccentColor()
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
                color = primaryText
            )
            Text(
                text = "مرتب‌شده بر اساس محبوبیت دورهمی",
                style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                color = secondaryText
            )
        }
        Surface(
            shape = CircleShape,
            color = badgeBg,
            contentColor = badgeText,
            border = BorderStroke(1.dp, shellBrassBorderBrush(if (isDark) 0.75f else 0.65f))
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

    val isDark = LocalJamBaziIsDarkTheme.current
    val lipColor = if (isDark) AppShellSalonPalette.WalnutDeep else Color(0xFFD0C1A7)
    val cardTopColor = if (isDark) Color(0xFF1F2B2E) else Color(0xFFFFFCF6)
    val cardBottomColor = shellCardColor()
    val cardTitleColor = if (isDark) Color(0xFFFFF8EE) else AppShellLightPalette.InkPrimary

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
        // 3D bottom lip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = lipDepth)
                .background(
                    color = lipColor,
                    shape = tileShape
                )
        )
        // Board-box face
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = lipDepth)
                .offset(y = pressOffset)
                .clip(tileShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(cardTopColor, cardBottomColor)
                    )
                )
                .border(
                    width = if (isPopular) 1.5.dp else 1.dp,
                    brush = if (isPopular) {
                        shellBrassBorderBrush(if (isDark) 0.95f else 0.85f)
                    } else {
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    AppShellSalonPalette.BrassBright.copy(alpha = 0.34f),
                                    AppShellSalonPalette.BrassMid.copy(alpha = 0.18f)
                                )
                            } else {
                                listOf(Color(0xFFCBB896), Color(0xFFB8A37E))
                            }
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
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.18f),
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
                        shadowElevation = 0.dp,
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
                    color = cardTitleColor,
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
                            containerColor = if (isDark) Color(0x3BE08E1B) else Color(0xFFFBE9C6),
                            contentColor = if (isDark) SaffronGoldLight else Color(0xFF7A4502)
                        )
                    }
                    if (supportsPassAndPlay) {
                        GameCapabilityChip(
                            label = "تک‌گوشی",
                            containerColor = if (isDark) Color(0x3D10B981) else Color(0xFFD4EFE6),
                            contentColor = if (isDark) Color(0xFF86EFAC) else Color(0xFF0A4E3B)
                        )
                    }
                    if (!supportsSoloAi && !supportsPassAndPlay) {
                        GameCapabilityChip(
                            label = game.category.titleFa,
                            containerColor = if (isDark) Color(0x337DD3FC) else Color(0xFFD6E8F7),
                            contentColor = if (isDark) Color(0xFFBAE6FD) else Color(0xFF0B3A5E)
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
