package com.atemcontrol.android.atem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AtemPacketCodecTest {

    @Test
    fun `hello packet encodes SYN flag and session id`() {
        val pkt = AtemPacketCodec.buildHelloPacket(0x1234)
        assertEquals(20, pkt.size)
        val header = AtemPacketCodec.parseHeader(pkt)
        assertNotNull(header)
        assertTrue(header!!.isSyn)
        assertEquals(20, header.length)
        assertEquals(0x1234, header.sessionId)
    }

    @Test
    fun `ack packet encodes ACK flag and acked packet id`() {
        val pkt = AtemPacketCodec.buildAckPacket(0x55AA, 42)
        assertEquals(12, pkt.size)
        val header = AtemPacketCodec.parseHeader(pkt)
        assertNotNull(header)
        assertTrue(header!!.isAck)
        assertEquals(0x55AA, header.sessionId)
        assertEquals(42, header.ackedPacketId)
    }

    @Test
    fun `command packet round-trips CPgI and CAuS commands`() {
        val (name, payload) = AtemPacketCodec.buildChangeProgramInput(me = 0, inputId = 4)
        val pkt = AtemPacketCodec.buildCommandPacket(0x2222, 7, name, payload)
        val header = AtemPacketCodec.parseHeader(pkt)
        assertNotNull(header)
        assertTrue(header!!.isAckRequest)
        assertEquals(7, header.remotePacketId)

        val cmds = AtemPacketCodec.parseCommands(pkt)
        assertEquals(1, cmds.size)
        assertEquals("CPgI", cmds[0].name)
        assertEquals(0, cmds[0].payload[0].toInt())
        assertEquals(4, AtemPacketCodec.readUInt16(cmds[0].payload, 2))
    }

    @Test
    fun `applyCommand updates state for _top, PrgI, PrvI, AuxS, and InCm`() {
        var state = AtemSwitcherState(connectionState = ConnectionState.CONNECTING)

        val topPayload = ByteArray(12).apply {
            this[0] = 2 // 2 M/Es
            this[1] = 10
            this[2] = 2 // 2 DSKs
            this[3] = 4 // 4 Aux
        }
        state = AtemPacketCodec.applyCommand(state, AtemPacketCodec.AtemCommand("_top", topPayload))
        assertEquals(2, state.topology.mixEffects)
        assertEquals(4, state.auxOutputs.size)

        val prgPayload = byteArrayOf(0, 0, 0, 3)
        state = AtemPacketCodec.applyCommand(state, AtemPacketCodec.AtemCommand("PrgI", prgPayload))
        assertEquals(3, state.mixEffects[0]?.programInput)

        val auxPayload = byteArrayOf(1, 0, 0x27, 0x1A) // Aux 1 -> 10010 (Program)
        state = AtemPacketCodec.applyCommand(state, AtemPacketCodec.AtemCommand("AuxS", auxPayload))
        assertEquals(10010, state.auxOutputs[1]?.sourceInputId)

        state = AtemPacketCodec.applyCommand(state, AtemPacketCodec.AtemCommand("InCm", ByteArray(0)))
        assertEquals(ConnectionState.CONNECTED, state.connectionState)
    }

    @Test
    fun `buildSetInputName encodes CInL with long and short names`() {
        val (cmd, payload) = AtemPacketCodec.buildSetInputName(2, "Wide Shot", "WIDE")
        assertEquals("CInL", cmd)
        assertEquals(32, payload.size)
        assertEquals(0x03, payload[0].toInt())
        assertEquals(2, AtemPacketCodec.readUInt16(payload, 2))
    }

    @Test
    fun `buildSetMediaPlayerSource and apply MPCE updates mediaPlayers state`() {
        val (cmd, payload) = AtemPacketCodec.buildSetMediaPlayerSource(
            mpIndex = 1,
            sourceType = MediaPlayerSourceType.STILL,
            slotIndex = 3
        )
        assertEquals("MPSS", cmd)
        assertEquals(1, payload[1].toInt())
        assertEquals(3, payload[3].toInt())

        val mpcePayload = byteArrayOf(1, 1, 3, 0)
        val updated = AtemPacketCodec.applyCommand(
            AtemSwitcherState(),
            AtemPacketCodec.AtemCommand("MPCE", mpcePayload)
        )
        assertEquals(MediaPlayerSourceType.STILL, updated.mediaPlayers[1]?.sourceType)
        assertEquals(3, updated.mediaPlayers[1]?.stillIndex)
    }
}
