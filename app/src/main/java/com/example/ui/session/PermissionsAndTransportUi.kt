package com.example.ui.session

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.transport.LocalNetworkStatus
import com.example.transport.TransportKind
import com.example.transport.TransportMode
import com.example.transport.TransportSelectionResult

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransportModeSelectorCard(
    selectedMode: TransportMode,
    selectionResult: TransportSelectionResult?,
    onSelectMode: (TransportMode) -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("transport_mode_card"),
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
                text = "بستر اتصال آفلاین",
                style = MaterialTheme.typography.titleMedium
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransportChipOption(
                    label = "خودکار (پیشنهادی)",
                    selected = selectedMode == TransportMode.AUTO,
                    icon = Icons.Filled.SettingsEthernet,
                    testTag = "transport_mode_auto",
                    onClick = { onSelectMode(TransportMode.AUTO) }
                )
                TransportChipOption(
                    label = "وای‌فای و هات‌اسپات",
                    selected = selectedMode == TransportMode.WIFI_HOTSPOT_LAN,
                    icon = Icons.Filled.Wifi,
                    testTag = "transport_mode_wifi",
                    onClick = { onSelectMode(TransportMode.WIFI_HOTSPOT_LAN) }
                )
                TransportChipOption(
                    label = "بلوتوث آفلاین",
                    selected = selectedMode == TransportMode.BLUETOOTH_RFCOMM,
                    icon = Icons.Filled.Bluetooth,
                    testTag = "transport_mode_bluetooth",
                    onClick = { onSelectMode(TransportMode.BLUETOOTH_RFCOMM) }
                )
            }

            if (selectionResult != null) {
                val (statusText, isOk) = when (selectionResult) {
                    is TransportSelectionResult.Selected -> selectionResult.reasonFa to true
                    is TransportSelectionResult.Unavailable -> selectionResult.reasonFa to false
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("transport_selection_status")
                ) {
                    Icon(
                        imageVector = if (isOk) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (isOk) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOk) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TransportChipOption(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        label = { Text(text = label, style = MaterialTheme.typography.labelLarge) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
fun LocalNetworkStatusBanner(
    networkStatus: LocalNetworkStatus,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasNet = networkStatus.hasActiveLocalNetwork
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("local_network_status_banner"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (hasNet) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasNet) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (networkStatus.isHotspotLikely) {
                    Icons.Filled.WifiTethering
                } else if (hasNet) {
                    Icons.Filled.Wifi
                } else {
                    Icons.Filled.Warning
                },
                contentDescription = null,
                tint = if (hasNet) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (hasNet) {
                    val label = if (networkStatus.isHotspotLikely) {
                        "هات‌اسپات موبایل فعال است"
                    } else {
                        "شبکه محلی وای‌فای آماده است"
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "نشانی محلی: ${networkStatus.primaryIpv4} (${networkStatus.interfaceName ?: "LAN"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "شبکه وای‌فای یا هات‌اسپات شناسایی نشد",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = networkStatus.guidanceFa
                            ?: "به یک وای‌فای مشترک وصل شوید، هات‌اسپات را روشن کنید یا حالت بلوتوث را انتخاب کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("refresh_network_status_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "بررسی مجدد شبکه محلی"
                )
            }
        }
    }
}

@Composable
fun RuntimePermissionsBanner(
    selectedMode: TransportMode,
    missingPermissions: List<String>,
    permissionDeniedOnce: Boolean,
    onPermissionsResult: (Map<String, Boolean>) -> Unit,
    onFallbackModeSelected: (TransportMode) -> Unit,
    modifier: Modifier = Modifier
) {
    if (missingPermissions.isEmpty()) return

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = onPermissionsResult
    )

    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("permissions_banner"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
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
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "مجوزهای لازم برای بستر انتخاب‌شده",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            Text(
                text = buildPermissionExplanationFa(missingPermissions),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )

            if (permissionDeniedOnce) {
                Text(
                    text = "مجوز رد شد؛ بدون این مجوز هم می‌توانید از حالت «وای‌فای و هات‌اسپات» با کد پیوستن استفاده کنید.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        runCatching { launcher.launch(missingPermissions.toTypedArray()) }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("request_permissions_button")
                ) {
                    Text(text = if (permissionDeniedOnce) "تلاش مجدد مجوز" else "اعطای مجوز")
                }

                if (selectedMode == TransportMode.BLUETOOTH_RFCOMM) {
                    OutlinedButton(
                        onClick = { onFallbackModeSelected(TransportMode.WIFI_HOTSPOT_LAN) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("fallback_wifi_mode_button")
                    ) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(text = "تغییر به وای‌فای/هات‌اسپات")
                    }
                }
            }
        }
    }
}

fun transportKindLabelFa(kind: TransportKind): String = when (kind) {
    TransportKind.TCP_LAN -> "وای‌فای / هات‌اسپات"
    TransportKind.BLUETOOTH_RFCOMM -> "بلوتوث آفلاین"
    TransportKind.WIFI_DIRECT -> "Wi-Fi Direct"
    TransportKind.NEARBY_OPTIONAL -> "اتصال نزدیک"
}

private fun buildPermissionExplanationFa(permissions: List<String>): String {
    val parts = mutableListOf<String>()
    if (permissions.any { it.contains("BLUETOOTH") }) {
        parts += "دسترسی بلوتوث (صرفاً برای کشف و اتصال مستقیم آفلاین به گوشی‌های دوستان)"
    }
    if (permissions.any { it == Manifest.permission.NEARBY_WIFI_DEVICES }) {
        parts += "دستگاه‌های نزدیک وای‌فای (بدون دسترسی به موقعیت مکانی)"
    }
    if (permissions.any { it == Manifest.permission.POST_NOTIFICATIONS }) {
        parts += "اعلان فعال بودن نشست آفلاین (برای جلوگیری از قطع اتصال در پس‌زمینه)"
    }
    return if (parts.isEmpty()) {
        "برای اجرای پایدار نشست محلی، اعطای مجوزهای زیر توصیه می‌شود."
    } else {
        parts.joinToString(" • ")
    }
}
