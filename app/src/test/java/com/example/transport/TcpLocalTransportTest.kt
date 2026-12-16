package com.example.transport

import com.example.governance.RoomId
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.Socket
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TcpLocalTransportTest {

    @Test
    fun realLoopbackTcpFramingRoundTrip_multipleAndLargePayloads() = runBlocking {
        val server = TcpLocalPeerTransport(
            TcpTransportConfig(bindHost = "127.0.0.1", preferredPort = 0, readTimeoutMs = 5_000)
        )
        val client = TcpLocalPeerTransport(
            TcpTransportConfig(bindHost = "127.0.0.1", preferredPort = 0, readTimeoutMs = 5_000)
        )
        try {
            val endpoint = server.startServer().getOrThrow()
            assertEquals("127.0.0.1", endpoint.advertisedHost)
            assertTrue(endpoint.port in 1..65_535)

            val serverOpenedDeferred = async(start = CoroutineStart.UNDISPATCHED) {
                server.events.filterIsInstance<TransportEvent.ConnectionOpened>().first()
            }
            val serverFrame1Deferred = async(start = CoroutineStart.UNDISPATCHED) {
                server.events.filterIsInstance<TransportEvent.FrameReceived>().first()
            }

            val clientConnId = client.connect(
                PeerEndpointAddress.TcpAddress("127.0.0.1", endpoint.port)
            ).getOrThrow()

            val serverOpened = withTimeout(3_000) { serverOpenedDeferred.await() }
            assertTrue(serverOpened.isInbound)

            val payload1 = ByteArray(128_000) { idx -> (idx * 31 + 7).toByte() }
            client.sendFrame(clientConnId, payload1).getOrThrow()

            val received1 = withTimeout(3_000) { serverFrame1Deferred.await() }
            assertArrayEquals(payload1, received1.frameBytes)

            // Bidirectional echo back from server to client
            val clientFrameDeferred = async(start = CoroutineStart.UNDISPATCHED) {
                client.events.filterIsInstance<TransportEvent.FrameReceived>().first()
            }
            val replyPayload = "SALAM-JAMBAZI-LOOPBACK".toByteArray(Charsets.UTF_8)
            server.sendFrame(serverOpened.connectionId, replyPayload).getOrThrow()
            val clientReceived = withTimeout(3_000) { clientFrameDeferred.await() }
            assertArrayEquals(replyPayload, clientReceived.frameBytes)
        } finally {
            client.shutdown()
            server.shutdown()
        }
    }

    @Test
    fun oversizedFrameLengthHeader_rejectedBeforeAllocationWithoutOom() = runBlocking {
        val server = TcpLocalPeerTransport(
            TcpTransportConfig(bindHost = "127.0.0.1", preferredPort = 0, readTimeoutMs = 3_000)
        )
        try {
            val endpoint = server.startServer().getOrThrow()
            val closedDeferred = async(start = CoroutineStart.UNDISPATCHED) {
                server.events.filterIsInstance<TransportEvent.ConnectionClosed>().first()
            }

            // Raw attacker socket claiming a 500 MiB wire frame length ("JBFW" + 500_000_000)
            Socket("127.0.0.1", endpoint.port).use { rawSocket ->
                val out = DataOutputStream(rawSocket.getOutputStream())
                out.writeInt(0x4A424657) // "JBFW"
                out.writeInt(500_000_000)
                out.flush()

                val closed = withTimeout(3_000) { closedDeferred.await() }
                assertTrue(closed.isError)
                assertTrue(
                    "Expected OVERSIZED_FRAME rejection, got: ${closed.reason}",
                    closed.reason.contains("OVERSIZED_FRAME")
                )
            }
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun truncatedStreamAndInvalidMagic_detectedCleanly() {
        // 1. Clean EOF at boundary returns null
        assertNull(LengthPrefixedFrameStream.readFrameOrNull(ByteArrayInputStream(ByteArray(0))))

        // 2. Invalid magic throws INVALID_MAGIC
        val badMagic = ByteArrayOutputStream().apply {
            DataOutputStream(this).use {
                it.writeInt(0x12345678)
                it.writeInt(4)
                it.write(byteArrayOf(1, 2, 3, 4))
            }
        }.toByteArray()
        try {
            LengthPrefixedFrameStream.readFrameOrNull(ByteArrayInputStream(badMagic))
            fail("Expected INVALID_MAGIC FrameStreamException")
        } catch (e: FrameStreamException) {
            assertEquals(FrameStreamException.Kind.INVALID_MAGIC, e.kind)
        }

        // 3. Truncated mid-frame throws TRUNCATED_STREAM
        val truncated = ByteArrayOutputStream().apply {
            DataOutputStream(this).use {
                it.writeInt(0x4A424657) // "JBFW"
                it.writeInt(64)
                it.write(byteArrayOf(1, 2, 3))
            }
        }.toByteArray()
        try {
            LengthPrefixedFrameStream.readFrameOrNull(ByteArrayInputStream(truncated))
            fail("Expected TRUNCATED_STREAM FrameStreamException")
        } catch (e: FrameStreamException) {
            assertEquals(FrameStreamException.Kind.TRUNCATED_STREAM, e.kind)
        }
    }

    @Test
    fun compactJoinCodeAndDirectAddress_roundTripAndMalformedRejection() {
        val roomId = RoomId("room-esm-famil-42")
        val code = CompactJoinCode.encode("192.168.43.1", 45123, roomId).getOrThrow()
        assertTrue(code.startsWith("JB1-"))

        val decoded = CompactJoinCode.decode(code).getOrThrow()
        assertEquals("192.168.43.1", decoded.host)
        assertEquals(45123, decoded.port)
        assertEquals(roomId, decoded.roomId)

        // Direct IP:Port and IP:Port/roomId formats
        val directBare = CompactJoinCode.decode("10.0.0.5:32000").getOrThrow()
        assertEquals("10.0.0.5", directBare.host)
        assertEquals(32000, directBare.port)
        assertNull(directBare.roomId)

        val directWithRoom = CompactJoinCode.decode("127.0.0.1:41001/room-77").getOrThrow()
        assertEquals("127.0.0.1", directWithRoom.host)
        assertEquals(41001, directWithRoom.port)
        assertEquals(RoomId("room-77"), directWithRoom.roomId)

        // Malformed inputs rejected cleanly
        assertTrue(CompactJoinCode.decode("").isFailure)
        assertTrue(CompactJoinCode.decode("JB1-!!!invalid").isFailure)
        assertTrue(CompactJoinCode.decode("999.1.1.1:8080").isFailure)
        assertTrue(CompactJoinCode.decode("192.168.1.1:70000").isFailure)
        assertTrue(CompactJoinCode.decode("not-an-address").isFailure)
    }

    @Test
    fun udpDiscoveryPacketCodecAndReconnectBackoff_behaveDeterministically() {
        val ad = RoomAdvertisement(
            roomId = RoomId("room-lan-9"),
            roomDisplayName = "اتاق دورهمی شبانه",
            port = 48123,
            protocolVersion = 1
        )
        val encoded = LanDiscoveryPacketCodec.encode(ad)
        val decoded = LanDiscoveryPacketCodec.decode(encoded).getOrThrow()
        assertEquals(ad, decoded)

        // Corrupted magic rejected
        val corrupted = encoded.copyOf().apply { this[0] = 0x00 }
        assertTrue(LanDiscoveryPacketCodec.decode(corrupted).isFailure)

        // Bounded exponential reconnect backoff
        val backoff = ReconnectBackoffPolicy(initialDelayMs = 200L, maxDelayMs = 1_000L, maxAttempts = 5)
        assertEquals(200L, backoff.delayForAttempt(0))
        assertEquals(400L, backoff.delayForAttempt(1))
        assertEquals(800L, backoff.delayForAttempt(2))
        assertEquals(1_000L, backoff.delayForAttempt(3))
        assertEquals(1_000L, backoff.delayForAttempt(10))
    }
}
