package com.example.transport

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.governance.RoomId
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * کدگذار/رمزگشای باینری صریح و Big-Endian برای فانوس کشف محلی اتاق روی UDP LAN (`JBD1`).
 *
 * قالب روی سیم:
 * `[4B MAGIC='JBD1'][2B protocolVersion][2B tcpPort][4B roomIdLen][roomId UTF-8][4B nameLen][name UTF-8]`
 *
 * **قاعده امنیتی:** این بسته صرفاً فراداده عمومی کشف محلی است و هیچ کلید، بذر یا داده حساسی حمل نمی‌کند.
 */
object LanDiscoveryPacketCodec {
    private const val MAGIC: Int = 0x4A424431 // "JBD1"
    private const val MAX_PACKET_BYTES: Int = 512
    private const val MAX_ROOM_ID_BYTES: Int = 128
    private const val MAX_NAME_BYTES: Int = 160

    fun encode(advertisement: RoomAdvertisement): ByteArray {
        val roomBytes = advertisement.roomId.value.toByteArray(Charsets.UTF_8)
        val nameBytes = advertisement.roomDisplayName.toByteArray(Charsets.UTF_8)
        require(roomBytes.size in 1..MAX_ROOM_ID_BYTES) { "roomId UTF-8 size out of range" }
        require(nameBytes.size in 1..MAX_NAME_BYTES) { "roomDisplayName UTF-8 size out of range" }
        require(advertisement.port in 1..65_535) { "Advertised TCP port must be in 1..65535" }

        val baos = ByteArrayOutputStream(16 + roomBytes.size + nameBytes.size)
        DataOutputStream(baos).use { out ->
            out.writeInt(MAGIC)
            out.writeShort(advertisement.protocolVersion)
            out.writeShort(advertisement.port)
            out.writeInt(roomBytes.size)
            out.write(roomBytes)
            out.writeInt(nameBytes.size)
            out.write(nameBytes)
        }
        return baos.toByteArray()
    }

    fun decode(bytes: ByteArray, length: Int = bytes.size): Result<RoomAdvertisement> = runCatching {
        require(length in 16..MAX_PACKET_BYTES && length <= bytes.size) {
            "Invalid UDP beacon length: $length"
        }
        val bais = ByteArrayInputStream(bytes, 0, length)
        val input = DataInputStream(bais)
        val magic = input.readInt()
        require(magic == MAGIC) { "Invalid UDP beacon magic: 0x${magic.toString(16)}" }
        val protocolVersion = input.readUnsignedShort()
        require(protocolVersion >= 1) { "Invalid beacon protocolVersion: $protocolVersion" }
        val tcpPort = input.readUnsignedShort()
        require(tcpPort in 1..65_535) { "Invalid beacon TCP port: $tcpPort" }

        val roomLen = input.readInt()
        require(roomLen in 1..MAX_ROOM_ID_BYTES) { "Invalid roomId length: $roomLen" }
        val roomBytes = ByteArray(roomLen)
        readFullyOrThrow(input, roomBytes)

        val nameLen = input.readInt()
        require(nameLen in 1..MAX_NAME_BYTES) { "Invalid roomDisplayName length: $nameLen" }
        val nameBytes = ByteArray(nameLen)
        readFullyOrThrow(input, nameBytes)

        require(bais.available() == 0) { "Unexpected trailing bytes in UDP beacon" }

        RoomAdvertisement(
            roomId = RoomId(String(roomBytes, Charsets.UTF_8)),
            roomDisplayName = String(nameBytes, Charsets.UTF_8),
            port = tcpPort,
            protocolVersion = protocolVersion
        )
    }

    private fun readFullyOrThrow(input: DataInputStream, dest: ByteArray) {
        try {
            input.readFully(dest)
        } catch (e: EOFException) {
            throw IllegalArgumentException("Truncated UDP discovery beacon", e)
        }
    }
}

/**
 * کشف محلی با UDP Broadcast Beacon روی Wi-Fi LAN و هات‌اسپات موبایل (پشتیبان NSD).
 * به‌صورت پیش‌فرض روی پورت `45991` کار می‌کند اما برای آزمون‌های loopback قابل پیکربندی است.
 */
class UdpLanDiscoveryBeacon(
    private val discoveryPort: Int = DEFAULT_UDP_DISCOVERY_PORT,
    private val broadcastHost: String = "255.255.255.255",
    private val advertiseIntervalMs: Long = 1_500L,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) : LanRoomDiscoveryBackend {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val shutdownFlag = AtomicBoolean(false)

    @Volatile
    private var advertiseJob: Job? = null

    @Volatile
    private var listenJob: Job? = null

    @Volatile
    private var listenSocket: DatagramSocket? = null

    override suspend fun advertiseRoom(advertisement: RoomAdvertisement, boundHost: String): Result<Unit> {
        if (shutdownFlag.get()) {
            return Result.failure(IllegalStateException("UdpLanDiscoveryBeacon is shut down"))
        }
        stopAdvertising()
        val packetBytes = runCatching { LanDiscoveryPacketCodec.encode(advertisement) }
            .getOrElse { return Result.failure(it) }

        advertiseJob = scope.launch {
            val targetAddr = runCatching { InetAddress.getByName(broadcastHost) }.getOrNull() ?: return@launch
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply { broadcast = true }
                while (isActive && !shutdownFlag.get()) {
                    val datagram = DatagramPacket(packetBytes, packetBytes.size, targetAddr, discoveryPort)
                    runCatching { socket.send(datagram) }
                    delay(advertiseIntervalMs)
                }
            } catch (_: Exception) {
                // اگر شبکه محلی broadcast را مسدود کند، کاربر از NSD یا کد پیوستن استفاده می‌کند.
            } finally {
                runCatching { socket?.close() }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun stopAdvertising() {
        advertiseJob?.cancel()
        advertiseJob = null
    }

    override suspend fun startDiscovery(onEvent: suspend (TransportEvent) -> Unit): Result<Unit> {
        if (shutdownFlag.get()) {
            return Result.failure(IllegalStateException("UdpLanDiscoveryBeacon is shut down"))
        }
        stopDiscovery()
        return withContext(ioDispatcher) {
            runCatching {
                val socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1_000
                    bind(InetSocketAddress(discoveryPort))
                }
                listenSocket = socket
                listenJob = scope.launch {
                    val buf = ByteArray(1_024)
                    while (isActive && !socket.isClosed && !shutdownFlag.get()) {
                        val packet = DatagramPacket(buf, buf.size)
                        try {
                            socket.receive(packet)
                            val decoded = LanDiscoveryPacketCodec.decode(packet.data, packet.length).getOrNull()
                                ?: continue
                            val senderHost = packet.address?.hostAddress ?: continue
                            onEvent(
                                TransportEvent.RoomDiscovered(
                                    DiscoveredRoom(
                                        roomId = decoded.roomId,
                                        roomDisplayName = decoded.roomDisplayName,
                                        endpointAddress = PeerEndpointAddress.TcpAddress(
                                            host = senderHost,
                                            port = decoded.port
                                        ),
                                        protocolVersion = decoded.protocolVersion,
                                        discoveredAtMs = nowMs()
                                    )
                                )
                            )
                        } catch (_: SocketTimeoutException) {
                            // Continue loop cleanly to observe cancellation
                        } catch (_: Exception) {
                            if (socket.isClosed || shutdownFlag.get()) break
                        }
                    }
                }
            }
        }
    }

    override suspend fun stopDiscovery() {
        listenJob?.cancel()
        listenJob = null
        val sock = listenSocket
        listenSocket = null
        withContext(ioDispatcher) {
            runCatching { sock?.close() }
        }
    }

    override suspend fun shutdown() {
        if (!shutdownFlag.compareAndSet(false, true)) return
        stopAdvertising()
        stopDiscovery()
        scope.cancel()
    }

    companion object {
        const val DEFAULT_UDP_DISCOVERY_PORT: Int = 45_991
    }
}

/**
 * آداپتور کشف محلی Android NSD (mDNS / DNS-SD) با نوع سرویس `_jambazi._tcp.`.
 * در دستگاه‌ها یا هات‌اسپات‌هایی که NSD در دسترس نباشد بدون کرش به‌صورت ایمن شکست می‌خورد.
 */
class AndroidNsdDiscoveryAdapter(
    context: Context,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) : LanRoomDiscoveryBackend {

    private val appContext = context.applicationContext
    private val nsdManager: NsdManager? =
        runCatching { appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager }.getOrNull()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "JamBazi-NSD").apply { isDaemon = true }
    }

    @Volatile
    private var registrationListener: NsdManager.RegistrationListener? = null

    @Volatile
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private val serviceNameToRoomId = ConcurrentHashMap<String, RoomId>()

    override suspend fun advertiseRoom(advertisement: RoomAdvertisement, boundHost: String): Result<Unit> {
        val manager = nsdManager
            ?: return Result.failure(IllegalStateException("NsdManager unavailable on this device"))
        stopAdvertising()
        return runCatching {
            val serviceInfo = NsdServiceInfo().apply {
                serviceName = encodeServiceName(advertisement.roomId)
                serviceType = SERVICE_TYPE
                port = advertisement.port
                setAttribute(ATTR_ROOM_ID, advertisement.roomId.value)
                setAttribute(ATTR_ROOM_NAME, advertisement.roomDisplayName)
                setAttribute(ATTR_PROTO_VERSION, advertisement.protocolVersion.toString())
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) = Unit
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
            }
            registrationListener = listener
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    override suspend fun stopAdvertising() {
        val manager = nsdManager ?: return
        val listener = registrationListener ?: return
        registrationListener = null
        runCatching { manager.unregisterService(listener) }
    }

    override suspend fun startDiscovery(onEvent: suspend (TransportEvent) -> Unit): Result<Unit> {
        val manager = nsdManager
            ?: return Result.failure(IllegalStateException("NsdManager unavailable on this device"))
        stopDiscovery()
        return runCatching {
            val listener = object : NsdManager.DiscoveryListener {
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onDiscoveryStarted(serviceType: String) = Unit
                override fun onDiscoveryStopped(serviceType: String) = Unit

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (!serviceInfo.serviceType.contains("jambazi", ignoreCase = true)) return
                    resolveDiscoveredService(manager, serviceInfo, onEvent)
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    val roomId = serviceNameToRoomId.remove(serviceInfo.serviceName) ?: return
                    scope.launch { onEvent(TransportEvent.RoomLost(roomId)) }
                }
            }
            discoveryListener = listener
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun resolveDiscoveredService(
        manager: NsdManager,
        serviceInfo: NsdServiceInfo,
        onEvent: suspend (TransportEvent) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                val callback = object : NsdManager.ServiceInfoCallback {
                    override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) = Unit
                    override fun onServiceUpdated(resolved: NsdServiceInfo) {
                        val host = resolved.hostAddresses.firstOrNull()?.hostAddress ?: return
                        emitResolvedService(resolved, host, onEvent)
                        runCatching { manager.unregisterServiceInfoCallback(this) }
                    }
                    override fun onServiceLost() = Unit
                    override fun onServiceInfoCallbackUnregistered() = Unit
                }
                manager.registerServiceInfoCallback(serviceInfo, executor, callback)
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                        @Suppress("DEPRECATION")
                        val host = resolved.host?.hostAddress ?: return
                        emitResolvedService(resolved, host, onEvent)
                    }
                })
            }
        }
    }

    private fun emitResolvedService(
        resolved: NsdServiceInfo,
        host: String,
        onEvent: suspend (TransportEvent) -> Unit
    ) {
        val port = resolved.port
        if (port !in 1..65_535) return
        val attrs = resolved.attributes
        val roomIdStr = attrs[ATTR_ROOM_ID]?.toString(Charsets.UTF_8)
            ?.takeIf { it.isNotBlank() }
            ?: resolved.serviceName.removePrefix(SERVICE_NAME_PREFIX).ifBlank { return }
        val roomName = attrs[ATTR_ROOM_NAME]?.toString(Charsets.UTF_8)
            ?.takeIf { it.isNotBlank() }
            ?: "اتاق جمع‌بازی"
        val protoVer = attrs[ATTR_PROTO_VERSION]?.toString(Charsets.UTF_8)?.toIntOrNull() ?: 1
        val roomId = RoomId(roomIdStr)
        serviceNameToRoomId[resolved.serviceName] = roomId
        scope.launch {
            onEvent(
                TransportEvent.RoomDiscovered(
                    DiscoveredRoom(
                        roomId = roomId,
                        roomDisplayName = roomName,
                        endpointAddress = PeerEndpointAddress.TcpAddress(host = host, port = port),
                        protocolVersion = protoVer,
                        discoveredAtMs = nowMs()
                    )
                )
            )
        }
    }

    override suspend fun stopDiscovery() {
        val manager = nsdManager ?: return
        val listener = discoveryListener ?: return
        discoveryListener = null
        runCatching { manager.stopServiceDiscovery(listener) }
    }

    override suspend fun shutdown() {
        stopAdvertising()
        stopDiscovery()
        scope.cancel()
        executor.shutdownNow()
    }

    private fun encodeServiceName(roomId: RoomId): String {
        val clean = roomId.value.take(36)
        return "$SERVICE_NAME_PREFIX$clean"
    }

    companion object {
        const val SERVICE_TYPE: String = "_jambazi._tcp."
        private const val SERVICE_NAME_PREFIX: String = "JamBazi-"
        private const val ATTR_ROOM_ID: String = "rid"
        private const val ATTR_ROOM_NAME: String = "rname"
        private const val ATTR_PROTO_VERSION: String = "pv"
    }
}

/**
 * ترکیب کشف دوگانه (NSD + UDP LAN Beacon): اگر یکی از مکانیزم‌ها توسط روتر/هات‌اسپات مسدود شود،
 * مکانیزم دوم بدون خطای کشنده به کار ادامه می‌دهد.
 */
class CompositeLanDiscoveryBackend(
    private val backends: List<LanRoomDiscoveryBackend>
) : LanRoomDiscoveryBackend {

    override suspend fun advertiseRoom(advertisement: RoomAdvertisement, boundHost: String): Result<Unit> {
        var anySuccess = false
        var lastError: Throwable? = null
        for (backend in backends) {
            val res = backend.advertiseRoom(advertisement, boundHost)
            if (res.isSuccess) anySuccess = true else lastError = res.exceptionOrNull()
        }
        return if (anySuccess || backends.isEmpty()) {
            Result.success(Unit)
        } else {
            Result.failure(lastError ?: IllegalStateException("All LAN advertisement backends failed"))
        }
    }

    override suspend fun stopAdvertising() {
        backends.forEach { runCatching { it.stopAdvertising() } }
    }

    override suspend fun startDiscovery(onEvent: suspend (TransportEvent) -> Unit): Result<Unit> {
        var anySuccess = false
        var lastError: Throwable? = null
        for (backend in backends) {
            val res = backend.startDiscovery(onEvent)
            if (res.isSuccess) anySuccess = true else lastError = res.exceptionOrNull()
        }
        return if (anySuccess || backends.isEmpty()) {
            Result.success(Unit)
        } else {
            Result.failure(lastError ?: IllegalStateException("All LAN discovery backends failed"))
        }
    }

    override suspend fun stopDiscovery() {
        backends.forEach { runCatching { it.stopDiscovery() } }
    }

    override suspend fun shutdown() {
        backends.forEach { runCatching { it.shutdown() } }
    }
}

/**
 * مشخصات هات‌اسپات محلی اندروید (`LocalOnlyHotspot`) جهت اتصال گوشی‌های دیگر بدون اینترنت.
 */
data class LocalHotspotInfo(
    val ssid: String,
    val passphrase: String
)

/**
 * آداپتور امن برای راه‌اندازی هات‌اسپات کاملاً آفلاین (`WifiManager.startLocalOnlyHotspot` در API 26+).
 * در دستگاه‌های قدیمی‌تر یا در نبود مجوز لازم، بدون کرش خطای ساخت‌یافته برمی‌گرداند.
 */
class LocalOnlyHotspotAdapter(
    context: Context,
    private val permissionChecker: TransportPermissionChecker = TransportPermissionChecker.fromContext(context)
) {
    private val appContext = context.applicationContext
    private val wifiManager: WifiManager? =
        runCatching { appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager }.getOrNull()

    @Volatile
    private var activeReservation: WifiManager.LocalOnlyHotspotReservation? = null

    fun isSupportedOnDevice(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && wifiManager != null

    suspend fun startHotspot(): Result<LocalHotspotInfo> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return Result.failure(UnsupportedOperationException("LocalOnlyHotspot requires Android 8.0+ (API 26)"))
        }
        val missing = permissionChecker.missingPermissionsFor(PermissionRequirementScope.LOCAL_ONLY_HOTSPOT)
        if (missing.isNotEmpty()) {
            return Result.failure(SecurityException("Missing LocalOnlyHotspot permissions: ${missing.joinToString()}"))
        }
        val manager = wifiManager
            ?: return Result.failure(IllegalStateException("WifiManager unavailable on this device"))

        stopHotspot()

        return suspendCancellableCoroutine { cont ->
            try {
                val callback = object : WifiManager.LocalOnlyHotspotCallback() {
                    override fun onStarted(reservation: WifiManager.LocalOnlyHotspotReservation) {
                        activeReservation = reservation
                        val info = extractHotspotInfo(reservation)
                        if (cont.isActive) cont.resume(Result.success(info))
                    }

                    override fun onStopped() {
                        activeReservation = null
                    }

                    override fun onFailed(reason: Int) {
                        activeReservation = null
                        if (cont.isActive) {
                            cont.resume(Result.failure(IllegalStateException("LocalOnlyHotspot failed with code $reason")))
                        }
                    }
                }
                manager.startLocalOnlyHotspot(callback, Handler(Looper.getMainLooper()))
            } catch (e: SecurityException) {
                if (cont.isActive) cont.resume(Result.failure(e))
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(Result.failure(e))
            }
        }
    }

    fun stopHotspot() {
        val res = activeReservation
        activeReservation = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { res?.close() }
        }
    }

    private fun extractHotspotInfo(reservation: WifiManager.LocalOnlyHotspotReservation): LocalHotspotInfo {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val softAp = reservation.softApConfiguration
            val ssid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                softAp.wifiSsid?.toString()?.trim('"') ?: ""
            } else {
                @Suppress("DEPRECATION")
                softAp.ssid ?: ""
            }
            val passphrase = softAp.passphrase ?: ""
            return LocalHotspotInfo(ssid = ssid, passphrase = passphrase)
        }
        @Suppress("DEPRECATION")
        val legacyCfg = reservation.wifiConfiguration
        @Suppress("DEPRECATION")
        return LocalHotspotInfo(
            ssid = legacyCfg?.SSID ?: "",
            passphrase = legacyCfg?.preSharedKey ?: ""
        )
    }
}
