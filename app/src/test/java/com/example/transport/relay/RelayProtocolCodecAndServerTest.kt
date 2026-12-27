package com.example.transport.relay

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Socket
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelayProtocolCodecAndServerTest {

    @Test
    fun normalizeAndFormatRoomCode_handlesPersianArabicDigitsAndRejectsInvalid() {
        assertEquals("123456", RelayProtocolCodec.normalizeRoomCode("123456"))
        assertEquals("123456", RelayProtocolCodec.normalizeRoomCode("123-456"))
        assertEquals("123456", RelayProtocolCodec.normalizeRoomCode(" ۱۲۳ - ۴۵۶ "))
        assertEquals("908765", RelayProtocolCodec.normalizeRoomCode("٩٠٨٧٦٥"))
        assertEquals("123-456", RelayProtocolCodec.formatRoomCode("۱۲۳۴۵۶"))

        assertNull(RelayProtocolCodec.normalizeRoomCode(""))
        assertNull(RelayProtocolCodec.normalizeRoomCode("12345"))
        assertNull(RelayProtocolCodec.normalizeRoomCode("1234567"))
        assertNull(RelayProtocolCodec.normalizeRoomCode("12a456"))
    }

    @Test
    fun codec_roundTripsAll12PacketTypesAndRejectsMalformedFrames() {
        val packets: List<RelayPacket> = listOf(
            RelayPacket.CreateRoom(preferredRoomCode = "654321", maxPeers = 8),
            RelayPacket.RoomCreated("654321"),
            RelayPacket.JoinRoom("654321"),
            RelayPacket.JoinAccepted("654321", 2),
            RelayPacket.PeerJoined(2),
            RelayPacket.PeerLeft(2, "DISCONNECTED"),
            RelayPacket.RelayData(2, byteArrayOf(0x01, 0x02, 0x7F, (-1).toByte())),
            RelayPacket.KickPeer(2, "KICKED_BY_HOST"),
            RelayPacket.CloseRoom("MATCH_ENDED"),
            RelayPacket.Ping(42L),
            RelayPacket.Pong(42L),
            RelayPacket.RelayError(RelayErrorCode.ROOM_FULL, "Room is full")
        )

        for (pkt in packets) {
            val baos = ByteArrayOutputStream()
            RelayProtocolCodec.writePacket(DataOutputStream(baos), pkt)
            val decoded = RelayProtocolCodec.readPacket(DataInputStream(ByteArrayInputStream(baos.toByteArray())))
            assertEquals(pkt, decoded)
        }

        // Bad magic
        val valid = ByteArrayOutputStream().also {
            RelayProtocolCodec.writePacket(DataOutputStream(it), RelayPacket.Ping(1L))
        }.toByteArray()
        val badMagic = valid.copyOf().also { it[0] = 0x00 }
        assertThrowsProtocol { RelayProtocolCodec.readPacket(DataInputStream(ByteArrayInputStream(badMagic))) }

        // Bad version
        val badVersion = valid.copyOf().also { it[4] = 99 }
        assertThrowsProtocol { RelayProtocolCodec.readPacket(DataInputStream(ByteArrayInputStream(badVersion))) }

        // Unknown type
        val badType = valid.copyOf().also { it[5] = 99 }
        assertThrowsProtocol { RelayProtocolCodec.readPacket(DataInputStream(ByteArrayInputStream(badType))) }

        // Oversized body length (> MAX_FRAME_BYTES) rejected before allocation
        val oversized = ByteArrayOutputStream().also {
            val dos = DataOutputStream(it)
            dos.writeInt(RelayProtocolCodec.MAGIC)
            dos.writeByte(RelayProtocolCodec.PROTOCOL_VERSION.toInt())
            dos.writeByte(7) // RelayData
            dos.writeInt(RelayProtocolCodec.MAX_FRAME_BYTES + 1024)
        }.toByteArray()
        assertThrowsProtocol { RelayProtocolCodec.readPacket(DataInputStream(ByteArrayInputStream(oversized))) }

        // Truncated frame
        assertThrowsProtocol { RelayProtocolCodec.readPacket(DataInputStream(ByteArrayInputStream(valid.copyOf(6)))) }

        // Clean EOF returns null
        assertNull(RelayProtocolCodec.readPacketOrNull(DataInputStream(ByteArrayInputStream(ByteArray(0)))))

        // RelayEndpointConfig parsing
        val parsedTls = RelayEndpointConfig.parse("tls://relay.jambazi.local:9443").getOrThrow()
        assertEquals("relay.jambazi.local", parsedTls.host)
        assertEquals(9443, parsedTls.port)
        assertTrue(parsedTls.useTls)
        val parsedTcp = RelayEndpointConfig.parse("tcp://127.0.0.1:7777").getOrThrow()
        assertEquals("127.0.0.1", parsedTcp.host)
        assertEquals(7777, parsedTcp.port)
        assertTrue(!parsedTcp.useTls)
    }

    @Test
    fun relayServer_routesOpaqueBytes_preventsSlotSpoofing_andHandlesLifecycle() = runBlocking {
        val server = JamBaziRelayServer(bindHost = "127.0.0.1", port = 0, maxRooms = 10, maxPeersPerRoom = 3)
        val boundPort = server.start()
        assertTrue(boundPort in 1..65_535)

        val hostSock = Socket("127.0.0.1", boundPort)
        val g1Sock = Socket("127.0.0.1", boundPort)
        val g2Sock = Socket("127.0.0.1", boundPort)
        val g3Sock = Socket("127.0.0.1", boundPort)
        val badJoinSock = Socket("127.0.0.1", boundPort)

        try {
            val hostIn = DataInputStream(BufferedInputStream(hostSock.getInputStream()))
            val hostOut = DataOutputStream(BufferedOutputStream(hostSock.getOutputStream()))
            val g1In = DataInputStream(BufferedInputStream(g1Sock.getInputStream()))
            val g1Out = DataOutputStream(BufferedOutputStream(g1Sock.getOutputStream()))
            val g2In = DataInputStream(BufferedInputStream(g2Sock.getInputStream()))
            val g2Out = DataOutputStream(BufferedOutputStream(g2Sock.getOutputStream()))
            val g3In = DataInputStream(BufferedInputStream(g3Sock.getInputStream()))
            val g3Out = DataOutputStream(BufferedOutputStream(g3Sock.getOutputStream()))
            val badIn = DataInputStream(BufferedInputStream(badJoinSock.getInputStream()))
            val badOut = DataOutputStream(BufferedOutputStream(badJoinSock.getOutputStream()))

            // Ping/Pong keep-alive
            RelayProtocolCodec.writePacket(hostOut, RelayPacket.Ping(999L))
            assertEquals(RelayPacket.Pong(999L), RelayProtocolCodec.readPacket(hostIn))

            // Host creates room (maxPeers = 3 -> 1 host + 2 guests)
            RelayProtocolCodec.writePacket(hostOut, RelayPacket.CreateRoom(maxPeers = 3))
            val created = RelayProtocolCodec.readPacket(hostIn) as RelayPacket.RoomCreated
            assertNotNull(RelayProtocolCodec.normalizeRoomCode(created.roomCode))

            // ROOM_NOT_FOUND
            RelayProtocolCodec.writePacket(badOut, RelayPacket.JoinRoom(if (created.roomCode == "111111") "222222" else "111111"))
            val notFoundErr = RelayProtocolCodec.readPacket(badIn) as RelayPacket.RelayError
            assertEquals(RelayErrorCode.ROOM_NOT_FOUND, notFoundErr.code)

            // Guest 1 joins
            RelayProtocolCodec.writePacket(g1Out, RelayPacket.JoinRoom(created.roomCode))
            val g1Accepted = RelayProtocolCodec.readPacket(g1In) as RelayPacket.JoinAccepted
            val hostSeesG1 = RelayProtocolCodec.readPacket(hostIn) as RelayPacket.PeerJoined
            assertEquals(g1Accepted.peerSlotId, hostSeesG1.peerSlotId)

            // Guest 2 joins
            RelayProtocolCodec.writePacket(g2Out, RelayPacket.JoinRoom(created.roomCode))
            val g2Accepted = RelayProtocolCodec.readPacket(g2In) as RelayPacket.JoinAccepted
            val hostSeesG2 = RelayProtocolCodec.readPacket(hostIn) as RelayPacket.PeerJoined
            assertEquals(g2Accepted.peerSlotId, hostSeesG2.peerSlotId)

            // Guest 3 rejected: ROOM_FULL
            RelayProtocolCodec.writePacket(g3Out, RelayPacket.JoinRoom(created.roomCode))
            val fullErr = RelayProtocolCodec.readPacket(g3In) as RelayPacket.RelayError
            assertEquals(RelayErrorCode.ROOM_FULL, fullErr.code)

            // ANTI-SPOOFING: Guest 1 sends RelayData claiming peerSlotId = 999 -> Host MUST receive true slot
            val secretBytes = byteArrayOf(0x5A, 0x11, 0x22, 0x33)
            RelayProtocolCodec.writePacket(g1Out, RelayPacket.RelayData(999, secretBytes))
            val forwardedToHost = RelayProtocolCodec.readPacket(hostIn) as RelayPacket.RelayData
            assertEquals(g1Accepted.peerSlotId, forwardedToHost.peerSlotId)
            assertArrayEquals(secretBytes, forwardedToHost.payload)

            // Host sends reply specifically to Guest 2 (slot=g2Accepted.peerSlotId) -> Guest 2 receives with slot=0
            val replyBytes = byteArrayOf(0x77, 0x66, 0x55)
            RelayProtocolCodec.writePacket(hostOut, RelayPacket.RelayData(g2Accepted.peerSlotId, replyBytes))
            val forwardedToG2 = RelayProtocolCodec.readPacket(g2In) as RelayPacket.RelayData
            assertEquals(0, forwardedToG2.peerSlotId)
            assertArrayEquals(replyBytes, forwardedToG2.payload)

            // Unauthorized KickPeer from guest rejected
            RelayProtocolCodec.writePacket(g1Out, RelayPacket.KickPeer(g2Accepted.peerSlotId, "spoof"))
            val unauthErr = RelayProtocolCodec.readPacket(g1In) as RelayPacket.RelayError
            assertEquals(RelayErrorCode.UNAUTHORIZED, unauthErr.code)

            // Host kicks Guest 2 -> both see PeerLeft
            RelayProtocolCodec.writePacket(hostOut, RelayPacket.KickPeer(g2Accepted.peerSlotId, "BY_HOST"))
            val hostLeft2 = RelayProtocolCodec.readPacket(hostIn) as RelayPacket.PeerLeft
            assertEquals(g2Accepted.peerSlotId, hostLeft2.peerSlotId)
            val g2Left = RelayProtocolCodec.readPacket(g2In) as RelayPacket.PeerLeft
            assertEquals(g2Accepted.peerSlotId, g2Left.peerSlotId)

            // Host disconnects -> Guest 1 receives CloseRoom
            hostSock.close()
            val g1Closed = RelayProtocolCodec.readPacket(g1In) as RelayPacket.CloseRoom
            assertEquals("HOST_DISCONNECTED", g1Closed.reason)
        } finally {
            listOf(hostSock, g1Sock, g2Sock, g3Sock, badJoinSock).forEach { runCatching { it.close() } }
            server.stop()
        }
    }

    @Test
    fun relayServer_enforcesGlobalConnectionCap_andCleansUpCountersAfterDisconnect() = runBlocking {
        val server = JamBaziRelayServer(
            bindHost = "127.0.0.1",
            port = 0,
            maxTotalClients = 2,
            maxConnectionsPerIp = 10
        )
        val boundPort = server.start()
        val s1 = Socket("127.0.0.1", boundPort)
        val s2 = Socket("127.0.0.1", boundPort)
        var s3: Socket? = null
        try {
            awaitUntil { server.stats().activeClients == 2 }
            assertEquals(1, server.stats().trackedIps)

            s3 = Socket("127.0.0.1", boundPort)
            val s3In = DataInputStream(BufferedInputStream(s3.getInputStream()))
            val err = RelayProtocolCodec.readPacket(s3In) as RelayPacket.RelayError
            assertEquals(RelayErrorCode.SERVER_CAPACITY, err.code)
            assertTrue(server.stats().rejectedByCap >= 1L)
            assertEquals(2, server.stats().activeClients)

            s1.close()
            s2.close()
            awaitUntil { server.stats().activeClients == 0 && server.stats().trackedIps == 0 }
        } finally {
            listOfNotNull(s1, s2, s3).forEach { runCatching { it.close() } }
            server.stop()
        }
    }

    @Test
    fun relayServer_enforcesPerIpConnectionCap_andReleasesOnClose() = runBlocking {
        val server = JamBaziRelayServer(
            bindHost = "127.0.0.1",
            port = 0,
            maxTotalClients = 10,
            maxConnectionsPerIp = 2
        )
        val boundPort = server.start()
        val s1 = Socket("127.0.0.1", boundPort)
        val s2 = Socket("127.0.0.1", boundPort)
        var s3: Socket? = null
        try {
            awaitUntil { server.stats().activeClients == 2 }

            s3 = Socket("127.0.0.1", boundPort)
            val s3In = DataInputStream(BufferedInputStream(s3.getInputStream()))
            val err = RelayProtocolCodec.readPacket(s3In) as RelayPacket.RelayError
            assertEquals(RelayErrorCode.SERVER_CAPACITY, err.code)
            assertEquals(1L, server.stats().rejectedByCap)

            s1.close()
            awaitUntil { server.stats().activeClients == 1 }

            // Slot released cleanly: a new connection from the same IP should succeed
            val s4 = Socket("127.0.0.1", boundPort)
            try {
                val s4Out = DataOutputStream(BufferedOutputStream(s4.getOutputStream()))
                val s4In = DataInputStream(BufferedInputStream(s4.getInputStream()))
                RelayProtocolCodec.writePacket(s4Out, RelayPacket.Ping(77L))
                assertEquals(RelayPacket.Pong(77L), RelayProtocolCodec.readPacket(s4In))
            } finally {
                runCatching { s4.close() }
            }
        } finally {
            listOfNotNull(s1, s2, s3).forEach { runCatching { it.close() } }
            server.stop()
        }
    }

    @Test
    fun relayServer_rateLimitsInvalidAndNotFoundJoinAttempts_andRecoversAfterCooldown() = runBlocking {
        var fakeNowMs = 1_000L
        val server = JamBaziRelayServer(
            bindHost = "127.0.0.1",
            port = 0,
            maxTotalClients = 20,
            maxConnectionsPerIp = 20,
            maxFailedJoinsPerWindow = 2,
            joinRateWindowMs = 10_000L,
            joinCooldownMs = 5_000L,
            clockMs = { fakeNowMs }
        )
        val boundPort = server.start()
        try {
            // Attempt 1: nonexistent 6-digit room -> ROOM_NOT_FOUND (failure #1)
            Socket("127.0.0.1", boundPort).use { sock ->
                val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
                val inp = DataInputStream(BufferedInputStream(sock.getInputStream()))
                RelayProtocolCodec.writePacket(out, RelayPacket.JoinRoom("777777"))
                val err = RelayProtocolCodec.readPacket(inp) as RelayPacket.RelayError
                assertEquals(RelayErrorCode.ROOM_NOT_FOUND, err.code)
            }

            // Attempt 2: nonexistent 6-digit room -> ROOM_NOT_FOUND (failure #2 -> triggers cooldown)
            Socket("127.0.0.1", boundPort).use { sock ->
                val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
                val inp = DataInputStream(BufferedInputStream(sock.getInputStream()))
                RelayProtocolCodec.writePacket(out, RelayPacket.JoinRoom("999999"))
                val err = RelayProtocolCodec.readPacket(inp) as RelayPacket.RelayError
                assertEquals(RelayErrorCode.ROOM_NOT_FOUND, err.code)
            }

            // Attempt 3 within cooldown -> rejected with SERVER_CAPACITY
            Socket("127.0.0.1", boundPort).use { sock ->
                val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
                val inp = DataInputStream(BufferedInputStream(sock.getInputStream()))
                RelayProtocolCodec.writePacket(out, RelayPacket.JoinRoom("999999"))
                val err = RelayProtocolCodec.readPacket(inp) as RelayPacket.RelayError
                assertEquals(RelayErrorCode.SERVER_CAPACITY, err.code)
            }
            assertEquals(1L, server.stats().rejectedByRateLimit)

            // Advance past window + cooldown -> normal ROOM_NOT_FOUND resumes
            fakeNowMs += 16_000L
            Socket("127.0.0.1", boundPort).use { sock ->
                val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
                val inp = DataInputStream(BufferedInputStream(sock.getInputStream()))
                RelayProtocolCodec.writePacket(out, RelayPacket.JoinRoom("888888"))
                val err = RelayProtocolCodec.readPacket(inp) as RelayPacket.RelayError
                assertEquals(RelayErrorCode.ROOM_NOT_FOUND, err.code)
            }

            awaitUntil { server.stats().activeClients == 0 && server.stats().trackedIps == 0 }
        } finally {
            server.stop()
        }
    }

    private fun awaitUntil(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            Thread.sleep(15L)
        }
        assertTrue("Timed out waiting for condition", predicate())
    }

    private fun assertThrowsProtocol(block: () -> Unit) {
        var threw = false
        try {
            block()
        } catch (_: RelayProtocolException) {
            threw = true
        }
        assertTrue("Expected RelayProtocolException", threw)
    }
}
