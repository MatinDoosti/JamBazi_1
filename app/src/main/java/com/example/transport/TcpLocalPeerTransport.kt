package com.example.transport

import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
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
 * پیکربندی سوکت‌های لایه ۱ (Wi-Fi LAN / هات‌اسپات موبایل / Loopback TCP).
 */
data class TcpTransportConfig(
    val bindHost: String = "0.0.0.0",
    val preferredPort: Int = 0,
    val advertisedHostOverride: String? = null,
    val connectTimeoutMs: Int = 4_000,
    val readTimeoutMs: Int = 15_000,
    val maxConcurrentConnections: Int = 24,
    val maxWireFrameBytes: Int = LengthPrefixedFrameStream.MAX_WIRE_FRAME_BYTES,
    val enableKeepAliveProbeOnTimeout: Boolean = true
) {
    init {
        require(preferredPort in 0..65_535) { "preferredPort must be in 0..65535" }
        require(connectTimeoutMs > 0) { "connectTimeoutMs must be > 0" }
        require(readTimeoutMs >= 100) { "readTimeoutMs must be >= 100" }
        require(maxConcurrentConnections in 2..64) { "maxConcurrentConnections must be in 2..64" }
    }
}

/**
 * پل اختیاری کشف محلی (NSD / UDP LAN Beacon) که هم‌زمان با سرور TCP فعال می‌شود.
 */
interface LanRoomDiscoveryBackend {
    suspend fun advertiseRoom(advertisement: RoomAdvertisement, boundHost: String): Result<Unit>
    suspend fun stopAdvertising()
    suspend fun startDiscovery(onEvent: suspend (TransportEvent) -> Unit): Result<Unit>
    suspend fun stopDiscovery()
    suspend fun shutdown()
}

/**
 * پیاده‌سازی واقعی لایه ۱ (Primary Offline Transport): سوکت‌های TCP روی Wi-Fi LAN و هات‌اسپات موبایل.
 *
 * ویژگی‌ها:
 * - بدون نیاز به اینترنت، سرور ابری یا Google Play Services.
 * - فریم‌بندی طول‌پیشوندی ضد OOM (`JBFW`) با سقف دقیق فریم.
 * - پشتیبانی از پورت پویا (`0`) و اجرای کامل روی `127.0.0.1` برای آزمون‌های یکپارچه واقعی.
 * - قفل ارسال اختصاصی برای هر اتصال، تشخیص اتصال نیمه‌باز (half-open) با مهلت خواندن و keepalive،
 *   و پاک‌سازی تمیز تمام سوکت‌ها و نخ‌ها در [shutdown].
 */
class TcpLocalPeerTransport(
    private val config: TcpTransportConfig = TcpTransportConfig(),
    private val discoveryBackend: LanRoomDiscoveryBackend? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : LocalPeerTransport {

    override val kind: TransportKind = TransportKind.TCP_LAN

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val eventBus = MutableSharedFlow<TransportEvent>(
        replay = 0,
        extraBufferCapacity = 512
    )
    override val events: Flow<TransportEvent> = eventBus.asSharedFlow()

    private class ManagedSocketConnection(
        val id: TransportConnectionId,
        val socket: Socket,
        val remoteAddress: PeerEndpointAddress.TcpAddress,
        val isInbound: Boolean,
        val writeMutex: Mutex = Mutex(),
        val closed: AtomicBoolean = AtomicBoolean(false),
        @Volatile var readerJob: Job? = null
    )

    private val connectionCounter = AtomicLong(0L)
    private val connections = ConcurrentHashMap<TransportConnectionId, ManagedSocketConnection>()
    private val lifecycleMutex = Mutex()
    private val isShutdown = AtomicBoolean(false)

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var acceptJob: Job? = null

    @Volatile
    private var currentListeningEndpoint: ListeningEndpoint? = null

    fun listeningEndpointOrNull(): ListeningEndpoint? = currentListeningEndpoint

    fun activeConnectionIds(): Set<TransportConnectionId> = connections.keys.toSet()

    override suspend fun startServer(roomAdvertisement: RoomAdvertisement?): Result<ListeningEndpoint> =
        lifecycleMutex.withLock {
            if (isShutdown.get()) {
                return@withLock Result.failure(IllegalStateException("TcpLocalPeerTransport is shut down"))
            }
            currentListeningEndpoint?.let { existing ->
                return@withLock Result.success(existing)
            }
            withContext(ioDispatcher) {
                runCatching {
                    val bindAddr = InetAddress.getByName(config.bindHost)
                    val srv = ServerSocket()
                    srv.reuseAddress = true
                    srv.bind(InetSocketAddress(bindAddr, config.preferredPort), 32)
                    serverSocket = srv

                    val actualPort = srv.localPort
                    val advertisedHost = config.advertisedHostOverride
                        ?: resolveBestLocalIpv4(config.bindHost)
                    val endpoint = ListeningEndpoint(
                        transportKind = TransportKind.TCP_LAN,
                        bindHost = config.bindHost,
                        port = actualPort,
                        advertisedHost = advertisedHost
                    )
                    currentListeningEndpoint = endpoint

                    acceptJob = scope.launch {
                        acceptLoop(srv)
                    }
                    eventBus.emit(TransportEvent.Listening(endpoint))

                    if (roomAdvertisement != null && discoveryBackend != null) {
                        val effectiveAd = roomAdvertisement.copy(port = actualPort)
                        discoveryBackend.advertiseRoom(effectiveAd, advertisedHost)
                    }
                    endpoint
                }
            }
        }

    override suspend fun stopServer() {
        lifecycleMutex.withLock {
            discoveryBackend?.stopAdvertising()
            val srv = serverSocket
            serverSocket = null
            currentListeningEndpoint = null
            acceptJob?.cancel()
            acceptJob = null
            withContext(ioDispatcher) {
                runCatching { srv?.close() }
            }
        }
    }

    override suspend fun startDiscovery(): Result<Unit> {
        if (isShutdown.get()) {
            return Result.failure(IllegalStateException("TcpLocalPeerTransport is shut down"))
        }
        val backend = discoveryBackend ?: return Result.success(Unit)
        return backend.startDiscovery { event ->
            eventBus.emit(event)
        }
    }

    override suspend fun stopDiscovery() {
        discoveryBackend?.stopDiscovery()
    }

    override suspend fun connect(address: PeerEndpointAddress): Result<TransportConnectionId> {
        if (isShutdown.get()) {
            return Result.failure(IllegalStateException("TcpLocalPeerTransport is shut down"))
        }
        val tcpAddr = address as? PeerEndpointAddress.TcpAddress
            ?: return Result.failure(
                IllegalArgumentException("TcpLocalPeerTransport only supports TcpAddress, got ${address.kind}")
            )
        if (connections.size >= config.maxConcurrentConnections) {
            return Result.failure(IllegalStateException("Maximum TCP connection limit reached (${config.maxConcurrentConnections})"))
        }

        return withContext(ioDispatcher) {
            runCatching {
                val socket = Socket()
                configureSocket(socket)
                socket.connect(InetSocketAddress(tcpAddr.host, tcpAddr.port), config.connectTimeoutMs)
                registerOpenSocket(socket, tcpAddr, isInbound = false)
            }
        }
    }

    override suspend fun sendFrame(connectionId: TransportConnectionId, frameBytes: ByteArray): Result<Unit> {
        val conn = connections[connectionId]
            ?: return Result.failure(IOException("Unknown or closed TCP connection: ${connectionId.value}"))
        if (conn.closed.get()) {
            return Result.failure(IOException("TCP connection already closed: ${connectionId.value}"))
        }
        return withContext(ioDispatcher) {
            conn.writeMutex.withLock {
                runCatching {
                    LengthPrefixedFrameStream.writeFrame(conn.socket.getOutputStream(), frameBytes)
                }.onFailure { err ->
                    closeManagedConnection(conn, reason = "WRITE_ERROR:${err.javaClass.simpleName}", isError = true)
                }
            }
        }
    }

    override suspend fun closeConnection(connectionId: TransportConnectionId, reason: String) {
        val conn = connections[connectionId] ?: return
        closeManagedConnection(conn, reason = reason, isError = false)
    }

    /**
     * صرفاً برای آزمون قطع ناگهانی سوکت واقعی (شبیه‌سازی افتادن اتصال TCP در میانه بازی).
     */
    suspend fun forceCloseSocketForTesting(connectionId: TransportConnectionId) {
        val conn = connections[connectionId] ?: return
        withContext(ioDispatcher) {
            runCatching { conn.socket.close() }
        }
    }

    override suspend fun shutdown() {
        if (!isShutdown.compareAndSet(false, true)) return
        stopDiscovery()
        stopServer()
        val snapshot = connections.values.toList()
        for (conn in snapshot) {
            closeManagedConnection(conn, reason = "TRANSPORT_SHUTDOWN", isError = false)
        }
        discoveryBackend?.shutdown()
        scope.cancel()
    }

    private suspend fun acceptLoop(srv: ServerSocket) {
        while (scope.isActive && !srv.isClosed && !isShutdown.get()) {
            val accepted: Socket = try {
                srv.accept()
            } catch (_: IOException) {
                if (srv.isClosed || isShutdown.get()) break
                continue
            }

            if (connections.size >= config.maxConcurrentConnections) {
                runCatching { accepted.close() }
                continue
            }

            try {
                configureSocket(accepted)
                val remoteHost = accepted.inetAddress?.hostAddress ?: "0.0.0.0"
                val remotePort = accepted.port.coerceIn(1, 65_535)
                registerOpenSocket(
                    socket = accepted,
                    remoteAddress = PeerEndpointAddress.TcpAddress(remoteHost, remotePort),
                    isInbound = true
                )
            } catch (e: IOException) {
                runCatching { accepted.close() }
                eventBus.emit(TransportEvent.TransportError(kind, "Failed to accept inbound TCP socket", e))
            }
        }
    }

    private suspend fun registerOpenSocket(
        socket: Socket,
        remoteAddress: PeerEndpointAddress.TcpAddress,
        isInbound: Boolean
    ): TransportConnectionId {
        val id = TransportConnectionId("tcp-${connectionCounter.incrementAndGet()}")
        val managed = ManagedSocketConnection(
            id = id,
            socket = socket,
            remoteAddress = remoteAddress,
            isInbound = isInbound
        )
        connections[id] = managed
        eventBus.emit(
            TransportEvent.ConnectionOpened(
                connectionId = id,
                remoteAddress = remoteAddress,
                isInbound = isInbound
            )
        )
        managed.readerJob = scope.launch {
            readLoop(managed)
        }
        return id
    }

    private suspend fun readLoop(conn: ManagedSocketConnection) {
        val input = try {
            conn.socket.getInputStream()
        } catch (e: IOException) {
            closeManagedConnection(conn, reason = "STREAM_OPEN_ERROR:${e.javaClass.simpleName}", isError = true)
            return
        }

        var consecutiveTimeouts = 0
        while (scope.isActive && !conn.closed.get() && !conn.socket.isClosed) {
            try {
                val frame = LengthPrefixedFrameStream.readFrameOrNull(input, config.maxWireFrameBytes)
                if (frame == null) {
                    closeManagedConnection(conn, reason = "REMOTE_EOF", isError = false)
                    return
                }
                consecutiveTimeouts = 0
                eventBus.emit(TransportEvent.FrameReceived(conn.id, frame))
            } catch (_: SocketTimeoutException) {
                consecutiveTimeouts += 1
                if (config.enableKeepAliveProbeOnTimeout && consecutiveTimeouts == 1) {
                    val keepAliveBytes = TransportWirePacketCodec.encode(TransportWirePacket.KeepAlive)
                    val probeResult = sendFrame(conn.id, keepAliveBytes)
                    if (probeResult.isFailure) return
                } else {
                    closeManagedConnection(conn, reason = "READ_TIMEOUT", isError = true)
                    return
                }
            } catch (e: FrameStreamException) {
                closeManagedConnection(conn, reason = "FRAME_PROTOCOL_ERROR:${e.kind}", isError = true)
                return
            } catch (e: IOException) {
                val reason = if (conn.closed.get()) "CLOSED_BY_LOCAL" else "IO_ERROR:${e.javaClass.simpleName}"
                closeManagedConnection(conn, reason = reason, isError = !conn.closed.get())
                return
            }
        }
    }

    private suspend fun closeManagedConnection(
        conn: ManagedSocketConnection,
        reason: String,
        isError: Boolean
    ) {
        if (!conn.closed.compareAndSet(false, true)) return
        connections.remove(conn.id)
        withContext(ioDispatcher) {
            runCatching { conn.socket.close() }
        }
        eventBus.emit(
            TransportEvent.ConnectionClosed(
                connectionId = conn.id,
                reason = reason,
                isError = isError
            )
        )
    }

    private fun configureSocket(socket: Socket) {
        socket.tcpNoDelay = true
        socket.keepAlive = true
        socket.soTimeout = config.readTimeoutMs
    }

    companion object {
        fun resolveBestLocalIpv4(bindHost: String): String {
            if (bindHost != "0.0.0.0" && bindHost != "::") {
                return bindHost
            }
            return try {
                val interfaces = java.net.NetworkInterface.getNetworkInterfaces()
                var fallback: String? = null
                while (interfaces != null && interfaces.hasMoreElements()) {
                    val iface = interfaces.nextElement()
                    if (!iface.isUp || iface.isLoopback) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is java.net.Inet4Address && !addr.isLoopbackAddress) {
                            val host = addr.hostAddress ?: continue
                            if (addr.isSiteLocalAddress) return host
                            if (fallback == null) fallback = host
                        }
                    }
                }
                fallback ?: "127.0.0.1"
            } catch (_: Exception) {
                "127.0.0.1"
            }
        }
    }
}
