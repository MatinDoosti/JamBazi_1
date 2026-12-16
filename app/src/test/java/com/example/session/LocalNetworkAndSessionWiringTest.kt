package com.example.session

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.esmfamil.EsmFamilConstants
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.raft.storage.InMemoryRaftStorage
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.transport.CompactJoinCode
import com.example.transport.LocalNetworkAddressProvider
import com.example.transport.RawNetworkInterfaceInfo
import com.example.transport.TransportPermissionChecker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalNetworkAndSessionWiringTest {

    @Test
    fun localNetworkAddressProvider_prioritizesHotspotOverWifiAndIgnoresCellularAndVpn() {
        val provider = LocalNetworkAddressProvider {
            listOf(
                RawNetworkInterfaceInfo("lo", isUp = true, isLoopback = true, ipv4Addresses = listOf("127.0.0.1" to false)),
                RawNetworkInterfaceInfo("rmnet_data0", isUp = true, isLoopback = false, ipv4Addresses = listOf("10.55.1.8" to true)),
                RawNetworkInterfaceInfo("tun0", isUp = true, isLoopback = false, ipv4Addresses = listOf("10.0.0.2" to true)),
                RawNetworkInterfaceInfo("wlan0", isUp = true, isLoopback = false, ipv4Addresses = listOf("192.168.1.42" to true)),
                RawNetworkInterfaceInfo("ap0", isUp = true, isLoopback = false, ipv4Addresses = listOf("192.168.43.1" to true))
            )
        }

        val status = provider.inspect()
        assertTrue(status.hasActiveLocalNetwork)
        assertEquals("192.168.43.1", status.primaryIpv4)
        assertEquals("ap0", status.interfaceName)
        assertTrue(status.isHotspotLikely)
        assertNull(status.guidanceFa)
    }

    @Test
    fun localNetworkAddressProvider_returnsFriendlyPersianGuidanceWhenOffline() {
        val provider = LocalNetworkAddressProvider {
            listOf(
                RawNetworkInterfaceInfo("lo", isUp = true, isLoopback = true, ipv4Addresses = listOf("127.0.0.1" to false)),
                RawNetworkInterfaceInfo("rmnet0", isUp = true, isLoopback = false, ipv4Addresses = listOf("10.20.30.40" to true))
            )
        }

        val status = provider.inspect()
        assertFalse(status.hasActiveLocalNetwork)
        assertNull(status.primaryIpv4)
        val guidance = status.guidanceFa
        assertNotNull(guidance)
        assertTrue(guidance!!.contains("هات‌اسپات"))
        assertTrue(guidance.contains("بلوتوث"))
    }

    @Test
    fun jamBaziSessionManager_createsRoomWithDetectedHotspotIpStartsAndStopsForegroundServiceCleanly() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val startedIntents = mutableListOf<String>()
        val stoppedIntents = mutableListOf<String>()
        var storageClosed = false

        val provider = LocalNetworkAddressProvider {
            listOf(
                RawNetworkInterfaceInfo("swlan0", isUp = true, isLoopback = false, ipv4Addresses = listOf("192.168.43.1" to true))
            )
        }
        val manager = JamBaziSessionManager(
            context = context,
            gameRegistry = DefaultGameRegistry.create(),
            networkAddressProvider = provider,
            permissionCheckerProvider = { TransportPermissionChecker(sdkInt = 36) { true } },
            identityHandleFactory = {
                InMemoryIdentityStore().getOrCreateIdentity("test-manager", IdentityKeyAlgorithm.ED25519)
            },
            raftStorageFactory = { _, _ ->
                InMemoryRaftStorage() to { storageClosed = true }
            },
            foregroundServiceStarter = { _, intent ->
                startedIntents += intent.action.orEmpty()
            },
            foregroundServiceStopper = { _, intent ->
                stoppedIntents += intent.action.orEmpty()
            }
        )

        val endpointResult = manager.createRoom(
            displayName = "آرش",
            mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            settings = LobbySettings(selectedGameId = EsmFamilConstants.GAME_ID, maxPlayers = 6)
        )

        assertTrue("Expected room creation to succeed, got ${endpointResult.exceptionOrNull()}", endpointResult.isSuccess)
        val endpoint = endpointResult.getOrThrow()
        assertEquals("192.168.43.1", endpoint.advertisedHost)
        assertTrue(endpoint.port in 1..65_535)
        assertTrue(manager.foregroundServiceActive.value)
        assertEquals(listOf(JamBaziSessionForegroundService.ACTION_START_SESSION), startedIntents)

        // Verify generated CompactJoinCode decodes back to the exact detected Hotspot IP & port
        val code = CompactJoinCode.encode(endpoint.advertisedHost, endpoint.port, com.example.governance.RoomId("JB-TEST")).getOrThrow()
        val decoded = CompactJoinCode.decode(code).getOrThrow()
        assertEquals("192.168.43.1", decoded.host)
        assertEquals(endpoint.port, decoded.port)

        // Graceful leave stops foreground service & closes storage cleanly
        manager.leaveRoomGracefully()
        assertFalse(manager.foregroundServiceActive.value)
        assertEquals(listOf(JamBaziSessionForegroundService.ACTION_STOP_SESSION), stoppedIntents)
        assertTrue(storageClosed)
        assertNull(manager.snapshot.value)
    }
}
