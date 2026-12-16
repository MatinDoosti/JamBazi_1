package com.example.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pManager
import com.example.governance.RoomId
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * لایه ۲ انتقال کاملاً آفلاین: Bluetooth Classic RFCOMM (بدون نیاز به Google Play Services یا Wi-Fi).
 *
 * از همان فریم‌بندی طول‌پیشوندی ضد OOM (`JBFW`) و همان بسته‌های امنیتی فاز ۵ (`JBTW`: فقط Handshake و `JBS1`)
 * استفاده می‌کند. اگر بلوتوث روی دستگاه موجود نباشد، خاموش باشد یا مجوزهای API 31+ (`BLUETOOTH_CONNECT` /
 * `BLUETOOTH_SCAN` / `BLUETOOTH_ADVERTISE`) رد شده باشد، به‌صورت ایمن [Result.failure] برمی‌گرداند و هرگز کرش نمی‌کند.
 */
class BluetoothRfcommTransport(
    context: Context,
    private val permissionChecker: TransportPermissionChecker = TransportPermissionChecker.fromContext(context),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val maxConcurrentConnections: Int = 7
) : LocalPeerTransport {

    override val kind: TransportKind = TransportKind.BLUETOOTH_RFCOMM

    private val appContext = context.applicationContext
    private val bluetoothManager: BluetoothManager? =
        runCatching { appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager }.getOrNull()
    private val adapter: BluetoothAdapter?
        get() = runCatching { bluetoothManager?.adapter }.getOrNull()

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val eventBus = MutableSharedFlow<TransportEvent>(replay = 0, extraBufferCapacity = 256)
    override val events: Flow<TransportEvent> = eventBus.asSharedFlow()

    private class ManagedBtConnection(
        val id: TransportConnectionId,
        val socket: BluetoothSocket,
        val remoteAddress: PeerEndpointAddress.BluetoothAddress,
        val isInbound: Boolean,
        val writeMutex: Mutex = Mutex(),
        val closed: AtomicBoolean = AtomicBoolean(false),
        @Volatile var readerJob: Job? = null
    )

    private val connectionCounter = AtomicLong(0L)
    private val connections = ConcurrentHashMap<TransportConnectionId, ManagedBtConnection>()
    private val lifecycleMutex = Mutex()
    private val isShutdown = AtomicBoolean(false)

    @Volatile
    private var serverSocket: BluetoothServerSocket? = null

    @Volatile
    private var acceptJob: Job? = null

    fun isHardwareSupported(): Boolean =
        appContext.packageManager?.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) == true &&
            adapter != null

    fun isBluetoothEnabled(): Boolean = runCatching { adapter?.isEnabled == true }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    override suspend fun startServer(roomAdvertisement: RoomAdvertisement?): Result<ListeningEndpoint> =
        lifecycleMutex.withLock {
            if (isShutdown.get()) {
                return@withLock Result.failure(IllegalStateException("BluetoothRfcommTransport is shut down"))
            }
            val missing = permissionChecker.missingPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
            if (missing.isNotEmpty()) {
                return@withLock Result.failure(
                    SecurityException("Missing Bluetooth permissions: ${missing.joinToString()}")
                )
            }
            val btAdapter = adapter
                ?: return@withLock Result.failure(IllegalStateException("Bluetooth adapter unavailable"))
            if (!isBluetoothEnabled()) {
                return@withLock Result.failure(IllegalStateException("Bluetooth is disabled"))
            }

            withContext(ioDispatcher) {
                runCatching {
                    val srv = btAdapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, JAMBAZI_SDP_UUID)
                    serverSocket = srv
                    val endpoint = ListeningEndpoint(
                        transportKind = TransportKind.BLUETOOTH_RFCOMM,
                        bindHost = "bluetooth-rfcomm",
                        port = 0,
                        advertisedHost = SERVICE_NAME
                    )
                    acceptJob = scope.launch { acceptLoop(srv) }
                    eventBus.emit(TransportEvent.Listening(endpoint))
                    endpoint
                }
            }
        }

    override suspend fun stopServer() {
        lifecycleMutex.withLock {
            val srv = serverSocket
            serverSocket = null
            acceptJob?.cancel()
            acceptJob = null
            withContext(ioDispatcher) {
                runCatching { srv?.close() }
            }
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun startDiscovery(): Result<Unit> {
        val missing = permissionChecker.missingPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
        if (missing.isNotEmpty()) {
            return Result.failure(SecurityException("Missing Bluetooth permissions: ${missing.joinToString()}"))
        }
        val btAdapter = adapter
            ?: return Result.failure(IllegalStateException("Bluetooth adapter unavailable"))
        if (!isBluetoothEnabled()) {
            return Result.failure(IllegalStateException("Bluetooth is disabled"))
        }
        return runCatching {
            val bonded = btAdapter.bondedDevices.orEmpty()
            val now = System.currentTimeMillis()
            for (device in bonded) {
                val mac = device.address ?: continue
                val name = runCatching { device.name }.getOrNull().orEmpty().ifBlank { "دستگاه بلوتوث" }
                eventBus.emit(
                    TransportEvent.RoomDiscovered(
                        DiscoveredRoom(
                            roomId = RoomId("bt-${mac.replace(":", "").lowercase()}"),
                            roomDisplayName = name,
                            endpointAddress = PeerEndpointAddress.BluetoothAddress(mac, name),
                            protocolVersion = 1,
                            discoveredAtMs = now
                        )
                    )
                )
            }
        }
    }

    override suspend fun stopDiscovery() = Unit

    @SuppressLint("MissingPermission")
    override suspend fun connect(address: PeerEndpointAddress): Result<TransportConnectionId> {
        if (isShutdown.get()) {
            return Result.failure(IllegalStateException("BluetoothRfcommTransport is shut down"))
        }
        val btAddress = address as? PeerEndpointAddress.BluetoothAddress
            ?: return Result.failure(
                IllegalArgumentException("BluetoothRfcommTransport requires BluetoothAddress, got ${address.kind}")
            )
        val missing = permissionChecker.missingPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
        if (missing.isNotEmpty()) {
            return Result.failure(SecurityException("Missing Bluetooth permissions: ${missing.joinToString()}"))
        }
        val btAdapter = adapter
            ?: return Result.failure(IllegalStateException("Bluetooth adapter unavailable"))
        if (!isBluetoothEnabled()) {
            return Result.failure(IllegalStateException("Bluetooth is disabled"))
        }
        if (connections.size >= maxConcurrentConnections) {
            return Result.failure(IllegalStateException("Bluetooth RFCOMM connection limit reached"))
        }

        return withContext(ioDispatcher) {
            runCatching {
                val remoteDevice = btAdapter.getRemoteDevice(btAddress.macAddress)
                val socket = remoteDevice.createRfcommSocketToServiceRecord(JAMBAZI_SDP_UUID)
                runCatching { btAdapter.cancelDiscovery() }
                socket.connect()
                registerOpenSocket(socket, btAddress, isInbound = false)
            }
        }
    }

    override suspend fun sendFrame(connectionId: TransportConnectionId, frameBytes: ByteArray): Result<Unit> {
        val conn = connections[connectionId]
            ?: return Result.failure(IOException("Unknown Bluetooth connection: ${connectionId.value}"))
        if (conn.closed.get()) {
            return Result.failure(IOException("Bluetooth connection already closed: ${connectionId.value}"))
        }
        return withContext(ioDispatcher) {
            conn.writeMutex.withLock {
                runCatching {
                    LengthPrefixedFrameStream.writeFrame(conn.socket.outputStream, frameBytes)
                }.onFailure { err ->
                    closeManagedConnection(conn, reason = "BT_WRITE_ERROR:${err.javaClass.simpleName}", isError = true)
                }
            }
        }
    }

    override suspend fun closeConnection(connectionId: TransportConnectionId, reason: String) {
        val conn = connections[connectionId] ?: return
        closeManagedConnection(conn, reason = reason, isError = false)
    }

    override suspend fun shutdown() {
        if (!isShutdown.compareAndSet(false, true)) return
        stopServer()
        val snapshot = connections.values.toList()
        for (conn in snapshot) {
            closeManagedConnection(conn, reason = "BT_SHUTDOWN", isError = false)
        }
        scope.cancel()
    }

    @SuppressLint("MissingPermission")
    private suspend fun acceptLoop(srv: BluetoothServerSocket) {
        while (scope.isActive && !isShutdown.get()) {
            val accepted = try {
                srv.accept()
            } catch (_: IOException) {
                break
            }
            if (connections.size >= maxConcurrentConnections) {
                runCatching { accepted.close() }
                continue
            }
            val mac = runCatching { accepted.remoteDevice?.address }.getOrNull().orEmpty().ifBlank { "00:00:00:00:00:00" }
            val name = runCatching { accepted.remoteDevice?.name }.getOrNull().orEmpty()
            registerOpenSocket(
                socket = accepted,
                remoteAddress = PeerEndpointAddress.BluetoothAddress(mac, name),
                isInbound = true
            )
        }
    }

    private suspend fun registerOpenSocket(
        socket: BluetoothSocket,
        remoteAddress: PeerEndpointAddress.BluetoothAddress,
        isInbound: Boolean
    ): TransportConnectionId {
        val id = TransportConnectionId("bt-${connectionCounter.incrementAndGet()}")
        val managed = ManagedBtConnection(
            id = id,
            socket = socket,
            remoteAddress = remoteAddress,
            isInbound = isInbound
        )
        connections[id] = managed
        eventBus.emit(TransportEvent.ConnectionOpened(id, remoteAddress, isInbound))
        managed.readerJob = scope.launch { readLoop(managed) }
        return id
    }

    private suspend fun readLoop(conn: ManagedBtConnection) {
        val input = try {
            conn.socket.inputStream
        } catch (e: IOException) {
            closeManagedConnection(conn, reason = "BT_STREAM_ERROR:${e.javaClass.simpleName}", isError = true)
            return
        }
        while (scope.isActive && !conn.closed.get()) {
            try {
                val frame = LengthPrefixedFrameStream.readFrameOrNull(input)
                if (frame == null) {
                    closeManagedConnection(conn, reason = "REMOTE_EOF", isError = false)
                    return
                }
                eventBus.emit(TransportEvent.FrameReceived(conn.id, frame))
            } catch (e: FrameStreamException) {
                closeManagedConnection(conn, reason = "FRAME_PROTOCOL_ERROR:${e.kind}", isError = true)
                return
            } catch (e: IOException) {
                val reason = if (conn.closed.get()) "CLOSED_BY_LOCAL" else "BT_IO_ERROR:${e.javaClass.simpleName}"
                closeManagedConnection(conn, reason = reason, isError = !conn.closed.get())
                return
            }
        }
    }

    private suspend fun closeManagedConnection(
        conn: ManagedBtConnection,
        reason: String,
        isError: Boolean
    ) {
        if (!conn.closed.compareAndSet(false, true)) return
        connections.remove(conn.id)
        withContext(ioDispatcher) {
            runCatching { conn.socket.close() }
        }
        eventBus.emit(TransportEvent.ConnectionClosed(conn.id, reason, isError))
    }

    companion object {
        const val SERVICE_NAME: String = "JamBaziOfflineRFCOMM"
        val JAMBAZI_SDP_UUID: UUID = UUID.fromString("8c5b2e40-7f1a-4c9d-9e3b-4a7d6f2c1b0e")
    }
}

/**
 * لایه ۳ (اختیاری و وابسته به قابلیت سخت‌افزار): آداپتور تشخیص و آماده‌سازی Wi-Fi Direct (`WifiP2pManager`).
 * پس از تشکیل گروه P2P، ترافیک رمزنگاری‌شده روی همان سوکت TCP امن به نشانی Group Owner منتقل می‌شود.
 */
class WifiDirectCapabilityAdapter(
    context: Context,
    private val permissionChecker: TransportPermissionChecker = TransportPermissionChecker.fromContext(context)
) {
    private val appContext = context.applicationContext
    private val p2pManager: WifiP2pManager? =
        runCatching { appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager }.getOrNull()

    fun isHardwareSupported(): Boolean =
        appContext.packageManager?.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT) == true &&
            p2pManager != null

    fun hasRequiredPermissions(): Boolean =
        permissionChecker.missingPermissionsFor(PermissionRequirementScope.WIFI_DIRECT).isEmpty()

    fun isReadyForUse(): Boolean = isHardwareSupported() && hasRequiredPermissions()
}

/**
 * بررسی ایمن و بدون وابستگی کامپایلی (Zero GMS Dependency) برای در دسترس بودن اختیاری Google Play Services.
 *
 * **قاعده معماری:** پروژه هیچ کتابخانه GMS/Nearby Connections را به عنوان وابستگی اجباری ندارد؛
 * در گوشی‌های فاقد GMS (مثل برخی مدل‌های هواوی یا رام‌های سفارشی) مقدار `false` برمی‌گرداند و هرگز کرش نمی‌کند.
 */
class OptionalNearbyAvailabilityProbe(
    context: Context? = null
) {
    private val appContext = context?.applicationContext

    fun isOptionalNearbyAvailable(): Boolean {
        val ctx = appContext ?: return false
        val gmsInstalled = runCatching {
            ctx.packageManager.getPackageInfo(GMS_PACKAGE_NAME, 0)
            true
        }.getOrDefault(false)
        if (!gmsInstalled) return false

        val nearbyClassPresent = runCatching {
            Class.forName(NEARBY_CONNECTIONS_CLASS)
            true
        }.getOrDefault(false)
        return nearbyClassPresent
    }

    companion object {
        private const val GMS_PACKAGE_NAME = "com.google.android.gms"
        private const val NEARBY_CONNECTIONS_CLASS = "com.google.android.gms.nearby.Nearby"
    }
}
