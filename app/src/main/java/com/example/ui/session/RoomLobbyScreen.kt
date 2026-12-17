package com.example.ui.session

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameMetadata
import com.example.core.util.PersianDigits
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesMode
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.ReadyLockState
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomParticipant
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoomLobbyScreen(
    snapshot: LiveSessionUiSnapshot,
    errorFa: String?,
    statusMessageFa: String?,
    onToggleReady: () -> Unit,
    onOpenGameSettings: () -> Unit,
    onStartMatch: () -> Unit,
    onKickPlayer: (PlayerId) -> Unit,
    onTransferHost: (PlayerId) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
    availableGames: List<GameMetadata> = DefaultGameRegistry.create().catalogGames(),
    onSelectGame: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    var showLeaveConfirm by remember { mutableStateOf(false) }

    BackHandler { showLeaveConfirm = true }

    val room = snapshot.roomState
    val participants = room.seatedParticipants
    val activeParticipants = room.activeParticipants
    val localParticipant = room.participants[snapshot.localPlayerId]
    val isLocalReady = localParticipant?.isReady == true
    val isLocalHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val isLocalRaftLeader = snapshot.technicalRaftLeaderId?.value == snapshot.localPeerId.value
    val selectedGameId = room.settings?.selectedGameId ?: EsmFamilConstants.GAME_ID
    val selectedGameMeta = availableGames.firstOrNull { it.id == selectedGameId }
    val esmConfig = remember(room.settings?.customOptions, selectedGameId) {
        EsmFamilConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { EsmFamilConfig() }
    }
    val dotsConfig = remember(room.settings?.customOptions, selectedGameId) {
        DotsAndBoxesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { DotsAndBoxesConfig() }
    }
    val spyConfig = remember(room.settings?.customOptions, selectedGameId) {
        SpyConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { SpyConfig() }
    }
    val codenamesConfig = remember(room.settings?.customOptions, selectedGameId) {
        CodenamesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { CodenamesConfig() }
    }
    val unoConfig = remember(room.settings?.customOptions, selectedGameId) {
        UnoConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { UnoConfig() }
    }
    val hkConfig = remember(room.settings?.customOptions, selectedGameId) {
        HaftKhabisConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { HaftKhabisConfig() }
    }
    val khafashiConfig = remember(room.settings?.customOptions, selectedGameId) {
        KhafashiConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { KhafashiConfig() }
    }
    val cbConfig = remember(room.settings?.customOptions, selectedGameId) {
        ChaharBargConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { ChaharBargConfig() }
    }
    val effectiveGameMinPlayers = when (selectedGameId) {
        SpyConstants.GAME_ID -> spyConfig.resolvedVariantMode.minPlayers
        CodenamesConstants.GAME_ID ->
            codenamesConfig.resolveModeForPlayerCount(activeParticipants.size).minPlayers
        else -> selectedGameMeta?.playerLimit?.minPlayers ?: 2
    }
    val minPlayers = maxOf(
        room.settings?.minPlayersToStart ?: 2,
        effectiveGameMinPlayers
    )
    val maxPlayers = room.settings?.maxPlayers ?: 12
    val selectedGameMaxPlayers = if (
        selectedGameId == CodenamesConstants.GAME_ID &&
        !codenamesConfig.isAutoMode &&
        codenamesConfig.mode == CodenamesMode.DUET_COOP
    ) {
        CodenamesConstants.DUET_MAX_PLAYERS
    } else {
        selectedGameMeta?.playerLimit?.maxPlayers ?: maxPlayers
    }
    val isOverSelectedGameLimit = activeParticipants.size > selectedGameMaxPlayers
    val isUnderSelectedGameMin = activeParticipants.size < minPlayers
    val allActiveReady = activeParticipants.isNotEmpty() && activeParticipants.all { it.isReady }
    val canEditSettings = room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK || isLocalHumanHost
    val canStartMatch = activeParticipants.size >= minPlayers &&
        !isOverSelectedGameLimit &&
        when (room.mode) {
            RoomGovernanceMode.HOSTLESS_READY_LOCK -> allActiveReady
            RoomGovernanceMode.PLAYER_HOST -> isLocalHumanHost
        }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("room_lobby_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "لابی اتاق ${snapshot.roomId?.value ?: ""}",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.testTag("lobby_room_title")
                        )
                        val modeLabel = if (room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK) {
                            "بدون میزبان انسانی • قفل آمادگی"
                        } else {
                            "با میزبان بازیکنی"
                        }
                        Text(
                            text = modeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showLeaveConfirm = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("leave_room_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج امن از اتاق",
                            tint = MaterialTheme.colorScheme.error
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
                    .testTag("lobby_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // کارت هدر و کد پیوستن اتاق
                item(key = "header_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LobbyBadgeChip(
                                    icon = Icons.Filled.Wifi,
                                    label = transportKindLabelFa(snapshot.transportKind),
                                    testTag = "lobby_transport_badge"
                                )
                                val healthLabel = when (snapshot.phase) {
                                    LiveSessionPhase.ACTIVE -> "متصل و رمزنگاری‌شده"
                                    LiveSessionPhase.CONNECTING -> "در حال برقراری اتصال امن..."
                                    else -> "آماده‌سازی اتاق..."
                                }
                                LobbyBadgeChip(
                                    icon = Icons.Filled.Hub,
                                    label = healthLabel,
                                    testTag = "lobby_connection_health"
                                )
                            }

                            val joinCode = snapshot.compactJoinCode
                            val endpoint = snapshot.listeningEndpoint
                            if (!joinCode.isNullOrBlank()) {
                                OutlinedCard(
                                    onClick = {
                                        copyToClipboard(context, "کد اتاق جمع‌بازی", joinCode)
                                        uiScope.launch {
                                            snackbarHostState.showSnackbar("کد پیوستن اتاق کپی شد.")
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lobby_join_code_chip"),
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "کد پیوستن سریع (برای کپی لمس کنید)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = joinCode,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (endpoint != null && endpoint.port > 0) {
                                                Text(
                                                    text = "IP:Port — ${endpoint.advertisedHost}:${endpoint.port}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "کپی کد پیوستن",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // کارت انتخاب بازی در همین اتاق آفلاین و تنظیمات بازی فعال
                item(key = "game_card") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_selected_game_card"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (availableGames.size > 1) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lobby_game_switcher"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "انتخاب بازی در همین اتاق (بدون قطع اتصال)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        availableGames.chunked(3).forEach { rowGames ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowGames.forEach { game ->
                                                    val isSelected = game.id == selectedGameId
                                                    OutlinedCard(
                                                        onClick = { onSelectGame(game.id) },
                                                        enabled = canEditSettings && !isSelected,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("lobby_select_game_${game.id}"),
                                                        shape = MaterialTheme.shapes.medium,
                                                        colors = CardDefaults.outlinedCardColors(
                                                            containerColor = if (isSelected) {
                                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                            } else {
                                                                MaterialTheme.colorScheme.surface
                                                            }
                                                        ),
                                                        border = BorderStroke(
                                                            width = if (isSelected) 2.dp else 1.dp,
                                                            color = if (isSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.outlineVariant
                                                            }
                                                        )
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                                        ) {
                                                            Text(
                                                                text = game.titleFa,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                color = if (isSelected) {
                                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurface
                                                                }
                                                            )
                                                            Text(
                                                                text = "${PersianDigits.format(game.playerLimit.minPlayers)} تا ${PersianDigits.format(game.playerLimit.maxPlayers)} نفر",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                                repeat(3 - rowGames.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val isDotsAndBoxes = selectedGameId == DotsAndBoxesConstants.GAME_ID
                            val isSpy = selectedGameId == SpyConstants.GAME_ID
                            val isCodenames = selectedGameId == CodenamesConstants.GAME_ID
                            val isUno = selectedGameId == UnoConstants.GAME_ID
                            val isHaftKhabis = selectedGameId == HaftKhabisConstants.GAME_ID
                            val isChaharBarg = selectedGameId == ChaharBargConstants.GAME_ID
                            val isKhafashi = selectedGameId == KhafashiConstants.GAME_ID
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "بازی انتخاب‌شده: ${selectedGameMeta?.titleFa ?: when {
                                            isKhafashi -> "خفاشی"
                                            isChaharBarg -> "چهاربرگ / پاسور"
                                            isHaftKhabis -> "هفت خبیث"
                                            isUno -> "اونو"
                                            isCodenames -> "کدنیمز"
                                            isSpy -> "جاسوس"
                                            isDotsAndBoxes -> "نقطه و خط"
                                            else -> "اسم فامیل"
                                        }}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    when {
                                        isKhafashi -> {
                                            val timerText = if (khafashiConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(khafashiConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val customText = if (khafashiConfig.customMissions.isNotEmpty()) {
                                                " • ${PersianDigits.format(khafashiConfig.customMissions.size)} مأموریت سفارشی"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "سطح «${khafashiConfig.difficulty.titleFa}» (${PersianDigits.format(khafashiConfig.difficulty.missionCount)} مأموریت) • ${khafashiConfig.scoringMode.titleFa} • سقف ${PersianDigits.format(khafashiConfig.mistakeLimit)} خطا • $timerText$customText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_khafashi_summary")
                                            )
                                        }
                                        isChaharBarg -> {
                                            val scoreText = if (cbConfig.targetWinScore == 0) {
                                                "تک‌دستی"
                                            } else {
                                                "هدف ${PersianDigits.format(cbConfig.targetWinScore)} امتیاز"
                                            }
                                            val timerText = if (cbConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(cbConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val teamText = if (activeParticipants.size == 4) {
                                                "تیمی ۲ به ۲"
                                            } else {
                                                "انفرادی ${PersianDigits.format(activeParticipants.size)} نفره"
                                            }
                                            Text(
                                                text = "حالت «${cbConfig.mode.titleFa}» • $scoreText • $timerText • $teamText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_chahar_barg_summary")
                                            )
                                        }
                                        isHaftKhabis -> {
                                            val scoreText = if (hkConfig.penaltyLimit == 0) {
                                                "تک‌دستی"
                                            } else {
                                                "سقف ${PersianDigits.format(hkConfig.penaltyLimit)} امتیاز منفی"
                                            }
                                            val timerText = if (hkConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(hkConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val deckText = if (activeParticipants.size >= HaftKhabisConstants.DOUBLE_DECK_THRESHOLD_PLAYERS) {
                                                "دسته دوبل (۱۰۴ برگ)"
                                            } else {
                                                "دسته ۵۲ برگی"
                                            }
                                            Text(
                                                text = "حالت «${hkConfig.mode.titleFa}» • $scoreText • $timerText • $deckText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_haft_khabis_summary")
                                            )
                                        }
                                        isUno -> {
                                            val scoreText = if (unoConfig.targetWinScore == 0) {
                                                "تک‌دستی"
                                            } else {
                                                "هدف ${PersianDigits.format(unoConfig.targetWinScore)} امتیاز"
                                            }
                                            val timerText = if (unoConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(unoConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val deckText = if (activeParticipants.size >= UnoConstants.DOUBLE_DECK_THRESHOLD_PLAYERS) {
                                                "دسته دوبل (۲۱۶ کارت)"
                                            } else {
                                                "دسته ۱۰۸ کارتی"
                                            }
                                            Text(
                                                text = "حالت «${unoConfig.mode.titleFa}» • $scoreText • $timerText • $deckText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_uno_summary")
                                            )
                                        }
                                        isCodenames -> {
                                            val resolvedMode = codenamesConfig.resolveModeForPlayerCount(activeParticipants.size)
                                            val timerText = if (codenamesConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(codenamesConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val customText = if (codenamesConfig.customWords.isNotEmpty()) {
                                                " • ${PersianDigits.format(codenamesConfig.customWords.size)} واژه سفارشی"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "حالت «${resolvedMode.titleFa}» • شبکه ۵×۵ • $timerText$customText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_codenames_summary")
                                            )
                                        }
                                        isSpy -> {
                                            val mins = spyConfig.roundDurationSeconds / 60
                                            val variant = spyConfig.resolvedVariantMode
                                            val contentCountText = if (variant.usesSimilarWordCatalog) {
                                                "${PersianDigits.format(spyConfig.enabledWordPairs().size)} جفت‌کلمه"
                                            } else {
                                                "${PersianDigits.format(spyConfig.enabledLocations().size)} مکان"
                                            }
                                            Text(
                                                text = "حالت «${variant.titleFa}» • ${PersianDigits.format(spyConfig.spyCount)} جاسوس • ${PersianDigits.format(spyConfig.totalRounds)} راند • ${PersianDigits.format(mins)} دقیقه • $contentCountText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_spy_summary")
                                            )
                                        }
                                        isDotsAndBoxes -> {
                                            val timerText = dotsConfig.turnTimeLimitMs?.let {
                                                "تایمر نوبت ${PersianDigits.format((it / 1000L).toInt())} ثانیه"
                                            } ?: "بدون تایمر نوبت"
                                            Text(
                                                text = "صفحه ${PersianDigits.format(dotsConfig.dotsRows)}×${PersianDigits.format(dotsConfig.dotsCols)} (${PersianDigits.format(dotsConfig.totalBoxes)} خانه) • $timerText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_dots_and_boxes_summary")
                                            )
                                        }
                                        else -> {
                                            val timerText = esmConfig.roundTimeLimitMs?.let {
                                                "${PersianDigits.format((it / 1000L).toInt())} ثانیه"
                                            } ?: "بدون تایمر"
                                            Text(
                                                text = "${PersianDigits.format(esmConfig.categories.size)} ستون • ${PersianDigits.format(esmConfig.totalRounds)} راند • استپ ${PersianDigits.format(esmConfig.stopThreshold)} نفر • $timerText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_esm_famil_summary")
                                            )
                                        }
                                    }
                                }
                                FilledTonalButton(
                                    onClick = onOpenGameSettings,
                                    enabled = canEditSettings,
                                        modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag(
                                            when {
                                                isKhafashi -> "open_khafashi_settings_button"
                                                isChaharBarg -> "open_chahar_barg_settings_button"
                                                isHaftKhabis -> "open_haft_khabis_settings_button"
                                                isUno -> "open_uno_settings_button"
                                                isCodenames -> "open_codenames_settings_button"
                                                isSpy -> "open_spy_settings_button"
                                                isDotsAndBoxes -> "open_dots_and_boxes_settings_button"
                                                else -> "open_esm_famil_settings_button"
                                            }
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تنظیمات بازی")
                                }
                            }

                            if (isOverSelectedGameLimit) {
                                ErrorMessageCard(
                                    message = "بازی «${selectedGameMeta?.titleFa ?: selectedGameId}» حداکثر برای ${PersianDigits.format(selectedGameMaxPlayers)} بازیکن است؛ اکنون ${PersianDigits.format(activeParticipants.size)} بازیکن فعال در اتاق حضور دارند. برای شروع، بازی دیگری انتخاب کنید یا تعداد بازیکنان را کاهش دهید.",
                                    testTag = "lobby_player_limit_warning"
                                )
                            } else if (isUnderSelectedGameMin) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lobby_min_players_guidance"),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = "برای شروع بازی «${selectedGameMeta?.titleFa ?: selectedGameId}» حداقل ${PersianDigits.format(minPlayers)} بازیکن فعال لازم است (اکنون ${PersianDigits.format(activeParticipants.size)} نفر متصل هستند).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // کارت وضعیت Ready-Lock
                item(key = "ready_lock_card") {
                    val isLocked = room.readyLockState == ReadyLockState.LOCKED || allActiveReady
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_ready_lock_card"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = if (isLocked && activeParticipants.size >= minPlayers) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = null,
                                    tint = if (isLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK) {
                                        "قفل آمادگی (Ready-Lock)"
                                    } else {
                                        "آمادگی بازیکنان اتاق"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            val readyCount = activeParticipants.count { it.isReady }
                            val explanation = if (room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK) {
                                "آماده: ${PersianDigits.format(readyCount)} از ${PersianDigits.format(activeParticipants.size)} نفر (حداقل ${PersianDigits.format(minPlayers)} نفر). هر تغییر در تنظیمات، آمادگی همه را بازنشانی می‌کند."
                            } else {
                                "آماده: ${PersianDigits.format(readyCount)} از ${PersianDigits.format(activeParticipants.size)} نفر. میزبان انسانی پس از تکمیل حداقل ${PersianDigits.format(minPlayers)} بازیکن می‌تواند بازی را شروع کند."
                            }
                            Text(
                                text = explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // عنوان فهرست بازیکنان
                item(key = "roster_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "بازیکنان اتاق",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${PersianDigits.format(participants.size)} از ${PersianDigits.format(maxPlayers)} صندلی",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("lobby_player_count")
                        )
                    }
                }

                items(
                    items = participants,
                    key = { it.playerId.value }
                ) { participant ->
                    ParticipantRosterRow(
                        participant = participant,
                        isYou = participant.playerId == snapshot.localPlayerId,
                        isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
                            room.humanHostPlayerId == participant.playerId,
                        isTechnicalLeader = snapshot.technicalRaftLeaderId == participant.nodeId,
                        canManagePlayer = isLocalHumanHost && participant.playerId != snapshot.localPlayerId,
                        onKick = { onKickPlayer(participant.playerId) },
                        onTransferHost = { onTransferHost(participant.playerId) }
                    )
                }

                if (!statusMessageFa.isNullOrBlank()) {
                    item(key = "status_msg") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = statusMessageFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (!errorFa.isNullOrBlank()) {
                    item(key = "error_msg") {
                        ErrorMessageCard(message = errorFa, testTag = "lobby_error_banner")
                    }
                }

                // دکمه‌های اصلی لابی: آماده‌ام + شروع مسابقه + خروج امن
                item(key = "lobby_actions") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onToggleReady,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("ready_toggle_button"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (isLocalReady) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                            ) {
                                Icon(
                                    imageVector = if (isLocalReady) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = if (isLocalReady) "لغو آمادگی" else "آماده‌ام")
                            }

                            Button(
                                onClick = onStartMatch,
                                enabled = canStartMatch,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("start_match_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "شروع مسابقه")
                            }
                        }

                        OutlinedButton(
                            onClick = { showLeaveConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("leave_room_footer_button"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "خروج امن از اتاق")
                        }
                    }
                }

                item(key = "bottom_space") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showLeaveConfirm) {
        val handoffNote = when {
            isLocalHumanHost && isLocalRaftLeader ->
                "شما هم میزبان اتاق و هم هماهنگ‌کننده فنی هستید. با خروج امن، میزبانی و هماهنگ‌سازی به‌صورت خودکار و بدون قطع بازی به بازیکن بعدی تحویل داده می‌شود."
            isLocalHumanHost ->
                "شما میزبان اتاق هستید. با خروج امن، میزبانی به‌صورت قطعی به بازیکن بعدی منتقل می‌شود."
            isLocalRaftLeader ->
                "گوشی شما هماهنگ‌کننده فنی نشست است. با خروج امن، هماهنگ‌سازی ابتدا به دستگاه دیگری تحویل داده شده و سپس اتصال بسته می‌شود."
            else ->
                "آیا می‌خواهید به‌صورت امن از اتاق خارج شوید؟"
        }
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            modifier = Modifier.testTag("leave_confirm_dialog"),
            title = { Text("خروج امن از اتاق") },
            text = { Text(handoffNote) },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveConfirm = false
                        onRequestLeaveRoom()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_leave_room_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("خروج امن")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLeaveConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParticipantRosterRow(
    participant: RoomParticipant,
    isYou: Boolean,
    isHumanHost: Boolean,
    isTechnicalLeader: Boolean,
    canManagePlayer: Boolean,
    onKick: () -> Unit,
    onTransferHost: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("participant_row_${participant.playerId.value}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = participant.displayName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    val connStatusLabel = when (participant.status) {
                        ParticipantStatus.ACTIVE -> "متصل"
                        ParticipantStatus.DISCONNECTED -> "قطع ارتباط موقت"
                        ParticipantStatus.LEFT -> "خارج شده"
                        ParticipantStatus.KICKED -> "اخراج شده"
                    }
                    Text(
                        text = connStatusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (participant.status == ParticipantStatus.ACTIVE) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (participant.isReady) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = if (participant.isReady) "آماده ✓" else "در انتظار",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (participant.isReady) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isYou) {
                    SmallRoleTag(label = "شما", highlight = true)
                }
                if (isHumanHost) {
                    SmallRoleTag(label = "میزبان", highlight = true, icon = Icons.Filled.Star)
                }
                if (isTechnicalLeader) {
                    SmallRoleTag(label = "هماهنگ‌کننده فنی", highlight = false, icon = Icons.Filled.Gavel)
                }
            }

            if (canManagePlayer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTransferHost,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("transfer_host_${participant.playerId.value}")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("انتقال میزبانی", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onKick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("kick_player_${participant.playerId.value}")
                    ) {
                        Icon(Icons.Filled.PersonRemove, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("اخراج", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallRoleTag(
    label: String,
    highlight: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        shape = CircleShape,
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = if (highlight) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun LobbyBadgeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String
) {
    AssistChip(
        onClick = {},
        enabled = false,
        modifier = Modifier.testTag(testTag),
        leadingIcon = {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
    )
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
