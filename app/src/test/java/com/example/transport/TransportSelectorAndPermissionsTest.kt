package com.example.transport

import android.Manifest
import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransportSelectorAndPermissionsTest {

    @Test
    fun autoSelection_prioritizesTcpLanThenWifiDirectThenBluetoothWithoutGms() {
        val checker = TransportPermissionChecker(sdkInt = Build.VERSION_CODES.TIRAMISU) { true }
        val selector = TransportSelector(checker)

        // 1. All available -> prefers TCP_LAN (works on every Android device offline)
        val full = selector.select(
            requestedMode = TransportMode.AUTO,
            capabilities = TransportCapabilitiesSnapshot(
                wifiOrHotspotLanAvailable = true,
                wifiDirectSupported = true,
                wifiDirectPermitted = true,
                bluetoothSupported = true,
                bluetoothEnabled = true,
                bluetoothPermitted = true,
                optionalNearbyAvailable = false
            )
        )
        assertTrue(full is TransportSelectionResult.Selected)
        val fullSelected = full as TransportSelectionResult.Selected
        assertEquals(TransportKind.TCP_LAN, fullSelected.selectedKind)
        assertEquals(
            listOf(TransportKind.TCP_LAN, TransportKind.WIFI_DIRECT, TransportKind.BLUETOOTH_RFCOMM),
            fullSelected.fallbackChain
        )

        // 2. Wi-Fi LAN unavailable, Wi-Fi Direct unavailable -> falls back to Bluetooth RFCOMM
        val btFallback = selector.select(
            requestedMode = TransportMode.AUTO,
            capabilities = TransportCapabilitiesSnapshot(
                wifiOrHotspotLanAvailable = false,
                wifiDirectSupported = false,
                bluetoothSupported = true,
                bluetoothEnabled = true,
                bluetoothPermitted = true,
                optionalNearbyAvailable = false
            )
        )
        assertTrue(btFallback is TransportSelectionResult.Selected)
        assertEquals(TransportKind.BLUETOOTH_RFCOMM, (btFallback as TransportSelectionResult.Selected).selectedKind)

        // 3. Nothing available -> returns structured Unavailable without crash
        val none = selector.select(
            requestedMode = TransportMode.AUTO,
            capabilities = TransportCapabilitiesSnapshot(
                wifiOrHotspotLanAvailable = false,
                wifiDirectSupported = false,
                bluetoothSupported = false,
                optionalNearbyAvailable = false
            )
        )
        assertTrue(none is TransportSelectionResult.Unavailable)
    }

    @Test
    fun explicitUserOverrides_reportMissingPermissionsOrDisabledHardwareGracefully() {
        val deniedChecker = TransportPermissionChecker(sdkInt = Build.VERSION_CODES.TIRAMISU) { false }
        val selector = TransportSelector(deniedChecker)

        val btDenied = selector.select(
            requestedMode = TransportMode.BLUETOOTH_RFCOMM,
            capabilities = TransportCapabilitiesSnapshot(
                bluetoothSupported = true,
                bluetoothEnabled = true,
                bluetoothPermitted = false
            )
        )
        assertTrue(btDenied is TransportSelectionResult.Unavailable)
        val btUnavailable = btDenied as TransportSelectionResult.Unavailable
        assertTrue(Manifest.permission.BLUETOOTH_SCAN in btUnavailable.missingPermissions)
        assertTrue(Manifest.permission.BLUETOOTH_CONNECT in btUnavailable.missingPermissions)
        assertTrue(Manifest.permission.BLUETOOTH_ADVERTISE in btUnavailable.missingPermissions)

        val wifiDirectDenied = selector.select(
            requestedMode = TransportMode.WIFI_DIRECT,
            capabilities = TransportCapabilitiesSnapshot(
                wifiDirectSupported = true,
                wifiDirectPermitted = false
            )
        )
        assertTrue(wifiDirectDenied is TransportSelectionResult.Unavailable)
        assertEquals(
            listOf(Manifest.permission.NEARBY_WIFI_DEVICES),
            (wifiDirectDenied as TransportSelectionResult.Unavailable).missingPermissions
        )

        // Explicit Bluetooth override when hardware is enabled and permitted
        val grantedChecker = TransportPermissionChecker(sdkInt = Build.VERSION_CODES.TIRAMISU) { true }
        val btSelected = TransportSelector(grantedChecker).select(
            requestedMode = TransportMode.BLUETOOTH_RFCOMM,
            capabilities = TransportCapabilitiesSnapshot(
                wifiOrHotspotLanAvailable = true,
                bluetoothSupported = true,
                bluetoothEnabled = true,
                bluetoothPermitted = true
            )
        )
        assertTrue(btSelected is TransportSelectionResult.Selected)
        assertEquals(TransportKind.BLUETOOTH_RFCOMM, (btSelected as TransportSelectionResult.Selected).selectedKind)
    }

    @Test
    fun permissionChecker_adaptsAcrossApi28Api31AndApi33() {
        // API 28 (Android 9): legacy Bluetooth permissions, no POST_NOTIFICATIONS, no NEARBY_WIFI_DEVICES
        val api28 = TransportPermissionChecker(sdkInt = 28) { false }
        assertEquals(
            listOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN),
            api28.requiredPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
        )
        assertTrue(api28.requiredPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION).isEmpty())
        assertTrue(api28.requiredPermissionsFor(PermissionRequirementScope.TCP_LAN).isEmpty())

        // API 31 (Android 12): new Bluetooth runtime permissions, no NEARBY_WIFI_DEVICES yet
        val api31 = TransportPermissionChecker(sdkInt = 31) { false }
        assertEquals(
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            ),
            api31.requiredPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
        )
        assertTrue(api31.requiredPermissionsFor(PermissionRequirementScope.WIFI_DIRECT).isEmpty())

        // API 33+ (Android 13+): NEARBY_WIFI_DEVICES + POST_NOTIFICATIONS, never FINE_LOCATION
        val api33 = TransportPermissionChecker(sdkInt = 33) { false }
        assertEquals(
            listOf(Manifest.permission.NEARBY_WIFI_DEVICES),
            api33.requiredPermissionsFor(PermissionRequirementScope.WIFI_DIRECT)
        )
        assertEquals(
            listOf(Manifest.permission.POST_NOTIFICATIONS),
            api33.requiredPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION)
        )
        assertFalse(
            PermissionRequirementScope.entries.any { scope ->
                Manifest.permission.ACCESS_FINE_LOCATION in api33.requiredPermissionsFor(scope)
            }
        )

        // OptionalNearbyAvailabilityProbe never crashes and returns false without GMS
        assertFalse(OptionalNearbyAvailabilityProbe(context = null).isOptionalNearbyAvailable())
    }
}
