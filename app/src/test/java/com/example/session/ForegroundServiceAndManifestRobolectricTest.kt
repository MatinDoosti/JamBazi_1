package com.example.session

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import com.example.transport.BluetoothRfcommTransport
import com.example.transport.OptionalNearbyAvailabilityProbe
import com.example.transport.PermissionRequirementScope
import com.example.transport.TransportPermissionChecker
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ForegroundServiceAndManifestRobolectricTest {

    @Test
    fun manifestDeclaresOfflineNetworkingPermissionsAndConnectedDeviceService_withZeroProhibitedPermissions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = app.packageManager
        val pkgInfo = pm.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()

        // Required offline LAN, Bluetooth, and connectedDevice foreground service permissions
        assertTrue(Manifest.permission.INTERNET in requested)
        assertTrue(Manifest.permission.ACCESS_WIFI_STATE in requested)
        assertTrue(Manifest.permission.ACCESS_NETWORK_STATE in requested)
        assertTrue(Manifest.permission.NEARBY_WIFI_DEVICES in requested)
        assertTrue(Manifest.permission.BLUETOOTH_SCAN in requested)
        assertTrue(Manifest.permission.BLUETOOTH_CONNECT in requested)
        assertTrue(Manifest.permission.BLUETOOTH_ADVERTISE in requested)
        assertTrue(Manifest.permission.FOREGROUND_SERVICE in requested)
        assertTrue(Manifest.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE in requested)
        assertTrue(Manifest.permission.POST_NOTIFICATIONS in requested)

        // Play Creator Program compliance: ZERO prohibited/sensitive permissions
        assertFalse(Manifest.permission.ACCESS_FINE_LOCATION in requested)
        assertFalse(Manifest.permission.ACCESS_BACKGROUND_LOCATION in requested)
        assertFalse("android.permission.MANAGE_EXTERNAL_STORAGE" in requested)
        assertFalse("android.permission.QUERY_ALL_PACKAGES" in requested)

        // Foreground service declaration with connectedDevice type
        val serviceInfo = pkgInfo.services?.firstOrNull {
            it.name == JamBaziSessionForegroundService::class.java.name
        }
        assertNotNull("JamBaziSessionForegroundService must be declared in AndroidManifest.xml", serviceInfo)
        assertFalse("Foreground service must not be exported", serviceInfo!!.exported)
        assertTrue(
            "Foreground service must declare connectedDevice type",
            (serviceInfo.foregroundServiceType and ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE) != 0
        )
    }

    @Test
    fun foregroundServiceLifecycle_startsForegroundAndStopsCleanlyOnStopAction() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val stopTriggered = AtomicBoolean(false)
        JamBaziSessionForegroundService.onStopRequestedCallback = { stopTriggered.set(true) }

        try {
            val controller = Robolectric.buildService(JamBaziSessionForegroundService::class.java)
            val service = controller.create().get()

            val startIntent = JamBaziSessionForegroundService.buildStartIntent(
                context = app,
                roomLabel = "اتاق تست جمع‌بازی",
                peerCount = 3
            )
            service.onStartCommand(startIntent, 0, 1)
            assertTrue(JamBaziSessionForegroundService.isRunning.value)
            assertEquals("اتاق تست جمع‌بازی", JamBaziSessionForegroundService.activeRoomLabel.value)

            val stopIntent = JamBaziSessionForegroundService.buildStopIntent(app)
            service.onStartCommand(stopIntent, 0, 2)
            assertTrue(stopTriggered.get())
            assertFalse(JamBaziSessionForegroundService.isRunning.value)

            controller.destroy()
            assertFalse(JamBaziSessionForegroundService.isRunning.value)
        } finally {
            JamBaziSessionForegroundService.onStopRequestedCallback = null
        }
    }

    @Test
    fun bluetoothAndNearbyAdapters_handleMissingPermissionsAndNoGmsWithoutCrashing() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val checker = TransportPermissionChecker.fromContext(app)
        assertTrue(checker.hasAllPermissionsFor(PermissionRequirementScope.TCP_LAN))

        val btTransport = BluetoothRfcommTransport(app, checker)
        val startResult = btTransport.startServer()
        assertTrue(
            "Bluetooth startServer must return graceful failure when denied/disabled in Robolectric",
            startResult.isFailure
        )
        btTransport.shutdown()

        val nearbyProbe = OptionalNearbyAvailabilityProbe(app)
        assertFalse("OptionalNearbyAvailabilityProbe must return false when GMS Nearby is absent", nearbyProbe.isOptionalNearbyAvailable())
    }
}
