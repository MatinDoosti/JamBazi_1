package com.example.transport

import com.example.governance.RoomId
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.flow.Flow

/**
 * انتخاب کاربر یا حالت خودکار برای لایه انتقال کاملاً آفلاین «جمع‌بازی».
 */
enum class TransportMode {
    AUTO,
    WIFI_HOTSPOT_LAN,
    BLUETOOTH_RFCOMM,
    WIFI_DIRECT
}

/**
 * نوع واقعی لایه انتقال فعال (بدون هیچ وابستگی به اینترنت یا سرور ابری).
 */
enum class TransportKind {
    TCP_LAN,
    BLUETOOTH_RFCOMM,
    WIFI_DIRECT,
    NEARBY_OPTIONAL
}

@JvmInline
value class TransportConnectionId(val value: String) {
    init {
        require(value.isNotBlank()) { "TransportConnectionId must not be blank" }
    }
}

/**
 * آدرس مقصد یک همتا در یکی از لایه‌های انتقال محلی.
 */
sealed interface PeerEndpointAddress {
    val kind: TransportKind

    data class TcpAddress(
        val host: String,
        val port: Int
    ) : PeerEndpointAddress {
        override val kind: TransportKind = TransportKind.TCP_LAN

        init {
            require(host.isNotBlank()) { "TCP host must not be blank" }
            require(port in 1..65_535) { "TCP port must be in 1..65535, got $port" }
        }
    }

    data class BluetoothAddress(
        val macAddress: String,
        val deviceName: String = ""
    ) : PeerEndpointAddress {
        override val kind: TransportKind = TransportKind.BLUETOOTH_RFCOMM

        init {
            require(macAddress.isNotBlank()) { "Bluetooth MAC address must not be blank" }
        }
    }

    data class WifiDirectAddress(
        val deviceAddress: String,
        val groupOwnerHost: String,
        val port: Int
    ) : PeerEndpointAddress {
        override val kind: TransportKind = TransportKind.WIFI_DIRECT

        init {
            require(deviceAddress.isNotBlank()) { "Wi-Fi Direct deviceAddress must not be blank" }
            require(groupOwnerHost.isNotBlank()) { "Wi-Fi Direct groupOwnerHost must not be blank" }
            require(port in 1..65_535) { "Port must be in 1..65535, got $port" }
        }
    }
}

/**
 * فراداده عمومی اتاق برای کشف محلی (NSD / UDP Beacon).
 * هرگز شامل کلید خصوصی، بذر، رمز نشست یا وضعیت مخفی بازی نیست.
 */
data class RoomAdvertisement(
    val roomId: RoomId,
    val roomDisplayName: String,
    val port: Int,
    val protocolVersion: Int = 1
) {
    init {
        require(roomDisplayName.isNotBlank()) { "roomDisplayName must not be blank" }
        require(port in 0..65_535) { "port must be in 0..65535, got $port" }
        require(protocolVersion >= 1) { "protocolVersion must be >= 1" }
    }
}

data class ListeningEndpoint(
    val transportKind: TransportKind,
    val bindHost: String,
    val port: Int,
    val advertisedHost: String = bindHost
)

data class DiscoveredRoom(
    val roomId: RoomId,
    val roomDisplayName: String,
    val endpointAddress: PeerEndpointAddress,
    val protocolVersion: Int,
    val discoveredAtMs: Long
)

/**
 * رویدادهای غیرهم‌زمان صادرشده از هر [LocalPeerTransport] به سمت کنترلر تک‌نخی نشست.
 */
sealed interface TransportEvent {
    data class Listening(val endpoint: ListeningEndpoint) : TransportEvent

    data class RoomDiscovered(val room: DiscoveredRoom) : TransportEvent

    data class RoomLost(val roomId: RoomId) : TransportEvent

    data class ConnectionOpened(
        val connectionId: TransportConnectionId,
        val remoteAddress: PeerEndpointAddress,
        val isInbound: Boolean
    ) : TransportEvent

    data class FrameReceived(
        val connectionId: TransportConnectionId,
        val frameBytes: ByteArray
    ) : TransportEvent {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is FrameReceived) return false
            return connectionId == other.connectionId && frameBytes.contentEquals(other.frameBytes)
        }

        override fun hashCode(): Int = 31 * connectionId.hashCode() + frameBytes.contentHashCode()
    }

    data class ConnectionClosed(
        val connectionId: TransportConnectionId,
        val reason: String,
        val isError: Boolean
    ) : TransportEvent

    data class TransportError(
        val kind: TransportKind,
        val message: String,
        val cause: Throwable? = null
    ) : TransportEvent
}

/**
 * قرارداد یکپارچه تمام لایه‌های انتقال آفلاین (Wi-Fi/Hotspot TCP، Bluetooth RFCOMM، Wi-Fi Direct).
 * این لایه صرفاً قاب‌های باینری را جابه‌جا می‌کند و هیچ پیام متن‌ساده Raft یا بازی در آن مجاز نیست.
 */
interface LocalPeerTransport {
    val kind: TransportKind
    val events: Flow<TransportEvent>

    suspend fun startServer(roomAdvertisement: RoomAdvertisement? = null): Result<ListeningEndpoint>
    suspend fun stopServer()
    suspend fun startDiscovery(): Result<Unit>
    suspend fun stopDiscovery()
    suspend fun connect(address: PeerEndpointAddress): Result<TransportConnectionId>
    suspend fun sendFrame(connectionId: TransportConnectionId, frameBytes: ByteArray): Result<Unit>
    suspend fun closeConnection(connectionId: TransportConnectionId, reason: String = "CLOSED_BY_LOCAL")
    suspend fun shutdown()
}

/**
 * سیاست بازتلاش نمایی محدود برای اتصال مجدد به همتایان در قطع موقت شبکه محلی.
 */
data class ReconnectBackoffPolicy(
    val initialDelayMs: Long = 250L,
    val maxDelayMs: Long = 8_000L,
    val maxAttempts: Int = 6
) {
    init {
        require(initialDelayMs > 0L) { "initialDelayMs must be > 0" }
        require(maxDelayMs >= initialDelayMs) { "maxDelayMs must be >= initialDelayMs" }
        require(maxAttempts >= 1) { "maxAttempts must be >= 1" }
    }

    fun delayForAttempt(attemptIndex: Int): Long {
        require(attemptIndex >= 0) { "attemptIndex must be >= 0" }
        val cappedShift = attemptIndex.coerceAtMost(20)
        val raw = initialDelayMs shl cappedShift
        return if (raw <= 0L || raw > maxDelayMs) maxDelayMs else raw
    }
}

/**
 * کد پیوستن فشرده و آدرس مستقیم `IP:Port` برای زمان‌هایی که هات‌اسپات اندروید
 * بسته‌های multicast/mDNS یا broadcast را بین کلاینت‌ها مسدود می‌کند.
 *
 * قالب کد فشرده (`JB1-<base64url>`):
 * `[1B version=1][4B IPv4][2B uint16 port][1B roomIdLen][roomId UTF-8]`
 * و قالب مستقیم متنی: `192.168.43.1:45123` یا `192.168.43.1:45123/room-id`
 */
data class ParsedJoinTarget(
    val host: String,
    val port: Int,
    val roomId: RoomId?
)

object CompactJoinCode {
    private const val PREFIX = "JB1-"
    private const val FORMAT_VERSION: Byte = 1
    private const val MAX_ROOM_ID_BYTES = 128

    fun encode(ipv4Host: String, port: Int, roomId: RoomId): Result<String> = runCatching {
        require(port in 1..65_535) { "Port must be in 1..65535" }
        val octets = parseStrictIpv4Octets(ipv4Host)
            ?: throw IllegalArgumentException("Host must be a valid IPv4 address: $ipv4Host")
        val roomBytes = roomId.value.toByteArray(Charsets.UTF_8)
        require(roomBytes.isNotEmpty() && roomBytes.size <= MAX_ROOM_ID_BYTES) {
            "roomId UTF-8 length must be in 1..$MAX_ROOM_ID_BYTES"
        }

        val baos = ByteArrayOutputStream(8 + roomBytes.size)
        baos.write(FORMAT_VERSION.toInt())
        baos.write(octets)
        baos.write((port ushr 8) and 0xFF)
        baos.write(port and 0xFF)
        baos.write(roomBytes.size and 0xFF)
        baos.write(roomBytes)

        val encoded = encodeBase64Url(baos.toByteArray())
        "$PREFIX$encoded"
    }

    fun decode(rawInput: String): Result<ParsedJoinTarget> = runCatching {
        val trimmed = rawInput.trim()
        require(trimmed.isNotEmpty()) { "Join code or address must not be blank" }

        if (trimmed.startsWith(PREFIX, ignoreCase = true)) {
            val payloadPart = trimmed.substring(PREFIX.length)
            require(payloadPart.isNotEmpty()) { "Empty compact join code payload" }
            val bytes = decodeBase64Url(payloadPart)
            require(bytes.size >= 9) { "Truncated compact join code (${bytes.size} bytes)" }
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
            val version = buf.get()
            require(version == FORMAT_VERSION) { "Unsupported join code version: $version" }
            val octets = ByteArray(4)
            buf.get(octets)
            val port = buf.short.toInt() and 0xFFFF
            require(port in 1..65_535) { "Invalid port in join code: $port" }
            val roomLen = buf.get().toInt() and 0xFF
            require(roomLen in 1..MAX_ROOM_ID_BYTES && roomLen == buf.remaining()) {
                "Invalid roomId length in join code: $roomLen (remaining=${buf.remaining()})"
            }
            val roomBytes = ByteArray(roomLen)
            buf.get(roomBytes)
            val roomIdStr = String(roomBytes, Charsets.UTF_8)
            val ipv4 = InetAddress.getByAddress(octets).hostAddress
                ?: throw IllegalArgumentException("Could not format IPv4 address")
            return@runCatching ParsedJoinTarget(
                host = ipv4,
                port = port,
                roomId = RoomId(roomIdStr)
            )
        }

        // Direct IP:Port or IP:Port/roomId format
        val slashIndex = trimmed.indexOf('/')
        val hostPortPart = if (slashIndex >= 0) trimmed.substring(0, slashIndex) else trimmed
        val roomPart = if (slashIndex >= 0) trimmed.substring(slashIndex + 1).trim() else ""
        val colonIndex = hostPortPart.lastIndexOf(':')
        require(colonIndex > 0 && colonIndex < hostPortPart.lastIndex) {
            "Expected IP:Port or JB1-... join code"
        }
        val host = hostPortPart.substring(0, colonIndex).trim()
        val portStr = hostPortPart.substring(colonIndex + 1).trim()
        require(parseStrictIpv4Octets(host) != null) { "Invalid IPv4 host: $host" }
        val port = portStr.toIntOrNull()
            ?: throw IllegalArgumentException("Invalid TCP port: $portStr")
        require(port in 1..65_535) { "Port out of range: $port" }
        val roomId = if (roomPart.isEmpty()) null else RoomId(roomPart)
        ParsedJoinTarget(host = host, port = port, roomId = roomId)
    }

    private fun parseStrictIpv4Octets(host: String): ByteArray? {
        val parts = host.split('.')
        if (parts.size != 4) return null
        val out = ByteArray(4)
        for (i in 0..3) {
            val part = parts[i]
            if (part.isEmpty() || part.length > 3 || !part.all { it in '0'..'9' }) return null
            val num = part.toIntOrNull() ?: return null
            if (num !in 0..255) return null
            out[i] = num.toByte()
        }
        // Double check valid IPv4 address via InetAddress
        val addr = InetAddress.getByAddress(out)
        return if (addr is Inet4Address) out else null
    }

    private const val B64URL_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private fun encodeBase64Url(input: ByteArray): String {
        val sb = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i++].toInt() and 0xFF
            val hasB1 = i < input.size
            val b1 = if (hasB1) input[i++].toInt() and 0xFF else 0
            val hasB2 = i < input.size
            val b2 = if (hasB2) input[i++].toInt() and 0xFF else 0

            sb.append(B64URL_ALPHABET[b0 ushr 2])
            sb.append(B64URL_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) {
                sb.append(B64URL_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            }
            if (hasB2) {
                sb.append(B64URL_ALPHABET[b2 and 0x3F])
            }
        }
        return sb.toString()
    }

    private fun decodeBase64Url(input: String): ByteArray {
        val clean = input.trimEnd('=')
        require(clean.length % 4 != 1) { "Invalid Base64URL length: ${clean.length}" }
        val outLen = (clean.length * 3) / 4
        val out = ByteArray(outLen)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = decodeB64UrlChar(clean[i++])
            val c1 = decodeB64UrlChar(clean[i++])
            val c2 = if (i < clean.length) decodeB64UrlChar(clean[i++]) else -1
            val c3 = if (i < clean.length) decodeB64UrlChar(clean[i++]) else -1

            out[outIdx++] = ((c0 shl 2) or (c1 ushr 4)).toByte()
            if (c2 >= 0) {
                out[outIdx++] = (((c1 and 0x0F) shl 4) or (c2 ushr 2)).toByte()
            }
            if (c3 >= 0) {
                out[outIdx++] = (((c2 and 0x03) shl 6) or c3).toByte()
            }
        }
        return out
    }

    private fun decodeB64UrlChar(ch: Char): Int = when (ch) {
        in 'A'..'Z' -> ch - 'A'
        in 'a'..'z' -> ch - 'a' + 26
        in '0'..'9' -> ch - '0' + 52
        '-' -> 62
        '_' -> 63
        else -> throw IllegalArgumentException("Invalid Base64URL character: '$ch'")
    }
}
