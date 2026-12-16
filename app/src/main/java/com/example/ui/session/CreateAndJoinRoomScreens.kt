package com.example.ui.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.util.PersianDigits
import com.example.governance.RoomGovernanceConstants
import com.example.governance.RoomGovernanceMode
import com.example.transport.DiscoveredRoom
import com.example.transport.PeerEndpointAddress
import com.example.transport.TransportMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRoomScreen(
    uiState: SessionScreenUiState,
    onDisplayNameChange: (String) -> Unit,
    onGovernanceModeSelected: (RoomGovernanceMode) -> Unit,
    onMaxPlayersChange: (Int) -> Unit,
    onTransportModeSelected: (TransportMode) -> Unit,
    onPermissionsResult: (Map<String, Boolean>) -> Unit,
    onRefreshNetwork: () -> Unit,
    onCreateRoomClick: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("create_room_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "ساخت اتاق آفلاین",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag("create_room_title")
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("create_room_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت"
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
                    .testTag("create_room_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "selected_game_banner") {
                    val gameTitle = DefaultGameRegistry.create()
                        .findById(uiState.selectedGameId)
                        ?.metadata
                        ?.titleFa
                        ?: uiState.selectedGameId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_selected_game_banner"),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "بازی اولیه اتاق: $gameTitle",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "قابل تغییر در لابی",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "player_name") {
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "نام نمایشی شما در اتاق",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedTextField(
                                value = uiState.displayNameInput,
                                onValueChange = onDisplayNameChange,
                                singleLine = true,
                                label = { Text("نام بازیکن (مثلاً سارا یا علی)") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Filled.Person, contentDescription = null)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_display_name_input")
                            )
                        }
                    }
                }

                item(key = "governance_mode") {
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "نحوه اداره اتاق",
                                style = MaterialTheme.typography.titleMedium
                            )
                            GovernanceModeOptionCard(
                                title = "حالت الف: بدون میزبان انسانی (قفل آمادگی / Ready-Lock)",
                                subtitle = "همه بازیکنان برابرند؛ هر تغییر تنظیمات وضعیت آمادگی را بازنشانی می‌کند و بازی پس از آماده شدن همه آغاز می‌شود.",
                                selected = uiState.selectedGovernanceMode == RoomGovernanceMode.HOSTLESS_READY_LOCK,
                                testTag = "mode_hostless_card",
                                onClick = { onGovernanceModeSelected(RoomGovernanceMode.HOSTLESS_READY_LOCK) }
                            )
                            GovernanceModeOptionCard(
                                title = "حالت ب: با میزبان بازیکنی",
                                subtitle = "سازنده اتاق میزبان انسانی است (تنظیم بازی، مدیریت اتاق و امتیازدهی) و در صورت خروج، میزبانی به بازیکن بعدی منتقل می‌شود.",
                                selected = uiState.selectedGovernanceMode == RoomGovernanceMode.PLAYER_HOST,
                                testTag = "mode_player_host_card",
                                onClick = { onGovernanceModeSelected(RoomGovernanceMode.PLAYER_HOST) }
                            )
                        }
                    }
                }

                item(key = "max_players") {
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "حداکثر ظرفیت بازیکنان",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "از ۲ تا ۱۲ نفر",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { onMaxPlayersChange(uiState.selectedMaxPlayers - 1) },
                                    enabled = uiState.selectedMaxPlayers > RoomGovernanceConstants.MIN_ROOM_PLAYERS,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("max_players_minus")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "کاهش ظرفیت")
                                }
                                Text(
                                    text = "${PersianDigits.format(uiState.selectedMaxPlayers)} نفر",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.testTag("max_players_value")
                                )
                                FilledTonalIconButton(
                                    onClick = { onMaxPlayersChange(uiState.selectedMaxPlayers + 1) },
                                    enabled = uiState.selectedMaxPlayers < RoomGovernanceConstants.MAX_ROOM_PLAYERS,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("max_players_plus")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "افزایش ظرفیت")
                                }
                            }
                        }
                    }
                }

                item(key = "transport_mode") {
                    TransportModeSelectorCard(
                        selectedMode = uiState.selectedTransportMode,
                        selectionResult = uiState.transportSelection,
                        onSelectMode = onTransportModeSelected
                    )
                }

                item(key = "network_status") {
                    LocalNetworkStatusBanner(
                        networkStatus = uiState.localNetworkStatus,
                        onRefresh = onRefreshNetwork
                    )
                }

                if (uiState.missingPermissions.isNotEmpty()) {
                    item(key = "permissions") {
                        RuntimePermissionsBanner(
                            selectedMode = uiState.selectedTransportMode,
                            missingPermissions = uiState.missingPermissions,
                            permissionDeniedOnce = uiState.permissionDeniedOnce,
                            onPermissionsResult = onPermissionsResult,
                            onFallbackModeSelected = onTransportModeSelected
                        )
                    }
                }

                val err = uiState.effectiveErrorFa
                if (!err.isNullOrBlank()) {
                    item(key = "error") {
                        ErrorMessageCard(message = err, testTag = "create_room_error")
                    }
                }

                item(key = "submit") {
                    Button(
                        onClick = onCreateRoomClick,
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("confirm_create_room_button")
                    ) {
                        if (uiState.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = "ساخت و شروع اتاق آفلاین",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun GovernanceModeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (selected) Icons.Filled.VerifiedUser else Icons.Filled.Groups,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinRoomScreen(
    uiState: SessionScreenUiState,
    onDisplayNameChange: (String) -> Unit,
    onTransportModeSelected: (TransportMode) -> Unit,
    onPermissionsResult: (Map<String, Boolean>) -> Unit,
    onRefreshNetwork: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onJoinDiscoveredRoom: (DiscoveredRoom) -> Unit,
    onManualInputChange: (String) -> Unit,
    onJoinManualClick: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    DisposableEffect(Unit) {
        onDispose {
            onStopDiscovery()
        }
    }

    val discoveredRooms = uiState.liveSnapshot?.discoveredRooms.orEmpty()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("join_room_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "پیوستن به اتاق آفلاین",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag("join_room_title")
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("join_room_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت"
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
                    .testTag("join_room_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "player_name") {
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "نام نمایشی شما",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedTextField(
                                value = uiState.displayNameInput,
                                onValueChange = onDisplayNameChange,
                                singleLine = true,
                                label = { Text("نام بازیکن") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Filled.Person, contentDescription = null)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_display_name_input")
                            )
                        }
                    }
                }

                item(key = "transport_mode") {
                    TransportModeSelectorCard(
                        selectedMode = uiState.selectedTransportMode,
                        selectionResult = uiState.transportSelection,
                        onSelectMode = onTransportModeSelected
                    )
                }

                item(key = "network_status") {
                    LocalNetworkStatusBanner(
                        networkStatus = uiState.localNetworkStatus,
                        onRefresh = onRefreshNetwork
                    )
                }

                if (uiState.missingPermissions.isNotEmpty()) {
                    item(key = "permissions") {
                        RuntimePermissionsBanner(
                            selectedMode = uiState.selectedTransportMode,
                            missingPermissions = uiState.missingPermissions,
                            permissionDeniedOnce = uiState.permissionDeniedOnce,
                            onPermissionsResult = onPermissionsResult,
                            onFallbackModeSelected = onTransportModeSelected
                        )
                    }
                }

                // بخش کشف خودکار اتاق‌های نزدیک
                item(key = "discovered_header") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discovered_rooms_section"),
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
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Radar,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "اتاق‌های نزدیک (کشف خودکار)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        if (uiState.isDiscovering) onStopDiscovery() else onStartDiscovery()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("toggle_discovery_button")
                                ) {
                                    Text(text = if (uiState.isDiscovering) "توقف جستجو" else "جستجو")
                                }
                            }

                            if (discoveredRooms.isEmpty()) {
                                Text(
                                    text = if (uiState.isDiscovering) {
                                        "در حال جستجوی اتاق‌های نزدیک روی وای‌فای/هات‌اسپات... اگر هات‌اسپات پخش محلی را مسدود کرده، کد پیوستن را در پایین وارد کنید."
                                    } else {
                                        "برای یافتن خودکار اتاق‌های روی شبکه محلی، دکمه «جستجو» را بزنید یا از ورود دستی کد پیوستن استفاده کنید."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(
                    items = discoveredRooms,
                    key = { it.roomId.value }
                ) { room ->
                    DiscoveredRoomCard(
                        room = room,
                        enabled = !uiState.isBusy,
                        onJoinClick = { onJoinDiscoveredRoom(room) }
                    )
                }

                // بخش ورود دستی با CompactJoinCode یا IP:Port
                item(key = "manual_join") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_join_card"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "پیوستن دستی با کد اتاق یا نشانی IP:Port",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "مناسب برای هات‌اسپات موبایل: کد فشرده (مثلاً JB1-...) را از گوشی سازنده اتاق کپی و اینجا وارد کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = uiState.manualJoinInput,
                                onValueChange = onManualInputChange,
                                singleLine = true,
                                label = { Text("کد JB1-... یا 192.168.43.1:45123") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_join_input")
                            )
                            Button(
                                onClick = onJoinManualClick,
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("manual_join_button")
                            ) {
                                if (uiState.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(text = "اتصال مستقیم به اتاق")
                            }
                        }
                    }
                }

                val err = uiState.effectiveErrorFa
                if (!err.isNullOrBlank()) {
                    item(key = "error") {
                        ErrorMessageCard(message = err, testTag = "join_error_banner")
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DiscoveredRoomCard(
    room: DiscoveredRoom,
    enabled: Boolean,
    onJoinClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("discovered_room_card_${room.roomId.value}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Group,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(28.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = room.roomDisplayName,
                    style = MaterialTheme.typography.titleMedium
                )
                val endpointLabel = when (val ep = room.endpointAddress) {
                    is PeerEndpointAddress.TcpAddress -> "${ep.host}:${ep.port}"
                    is PeerEndpointAddress.BluetoothAddress -> ep.deviceName.ifBlank { ep.macAddress }
                    is PeerEndpointAddress.WifiDirectAddress -> "${ep.groupOwnerHost}:${ep.port}"
                }
                Text(
                    text = "${room.roomId.value} • $endpointLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onJoinClick,
                enabled = enabled,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("join_discovered_${room.roomId.value}")
            ) {
                Text("پیوستن")
            }
        }
    }
}

@Composable
fun ErrorMessageCard(
    message: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp)
        )
    }
}
