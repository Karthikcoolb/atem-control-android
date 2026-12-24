package com.atemcontrol.android.atem

import java.nio.charset.StandardCharsets

/**
 * Pure Kotlin encoder/decoder for the Blackmagic ATEM UDP protocol (port 9910).
 */
object AtemPacketCodec {

    const val ATEM_PORT = 9910
    const val HEADER_SIZE = 12

    const val FLAG_ACK_REQUEST = 0x08
    const val FLAG_SYN = 0x10
    const val FLAG_RETRANSMIT = 0x20
    const val FLAG_ACK = 0x80

    data class PacketHeader(
        val flags: Int,
        val length: Int,
        val sessionId: Int,
        val ackedPacketId: Int,
        val retransmitFromPacketId: Int,
        val remotePacketId: Int
    ) {
        val isSyn: Boolean get() = (flags and FLAG_SYN) != 0
        val isAckRequest: Boolean get() = (flags and FLAG_ACK_REQUEST) != 0
        val isAck: Boolean get() = (flags and FLAG_ACK) != 0
        val isRetransmit: Boolean get() = (flags and FLAG_RETRANSMIT) != 0
    }

    data class AtemCommand(
        val name: String,
        val payload: ByteArray
    )

    fun parseHeader(data: ByteArray, length: Int = data.size): PacketHeader? {
        if (length < HEADER_SIZE || data.size < HEADER_SIZE) return null
        val b0 = data[0].toInt() and 0xFF
        val b1 = data[1].toInt() and 0xFF
        val flags = b0 and 0xF8
        val pktLen = ((b0 and 0x07) shl 8) or b1
        val sessionId = readUInt16(data, 2)
        val ackedPacketId = readUInt16(data, 4)
        val retransmitId = readUInt16(data, 6)
        val remotePacketId = readUInt16(data, 10)
        return PacketHeader(
            flags = flags,
            length = pktLen,
            sessionId = sessionId,
            ackedPacketId = ackedPacketId,
            retransmitFromPacketId = retransmitId,
            remotePacketId = remotePacketId
        )
    }

    fun parseCommands(data: ByteArray, totalLength: Int = data.size): List<AtemCommand> {
        val commands = mutableListOf<AtemCommand>()
        var offset = HEADER_SIZE
        val limit = minOf(totalLength, data.size)
        while (offset + 8 <= limit) {
            val cmdLen = readUInt16(data, offset)
            if (cmdLen < 8 || offset + cmdLen > limit) break
            val name = String(data, offset + 4, 4, StandardCharsets.US_ASCII)
            val payloadLen = cmdLen - 8
            val payload = if (payloadLen > 0) {
                data.copyOfRange(offset + 8, offset + cmdLen)
            } else {
                ByteArray(0)
            }
            commands.add(AtemCommand(name, payload))
            offset += cmdLen
        }
        return commands
    }

    fun buildHelloPacket(sessionId: Int): ByteArray {
        val pkt = ByteArray(20)
        writeHeader(
            out = pkt,
            flags = FLAG_SYN,
            length = 20,
            sessionId = sessionId,
            ackedPacketId = 0,
            localPacketId = 0
        )
        pkt[12] = 0x01
        return pkt
    }

    fun buildAckPacket(sessionId: Int, ackPacketId: Int): ByteArray {
        val pkt = ByteArray(HEADER_SIZE)
        writeHeader(
            out = pkt,
            flags = FLAG_ACK,
            length = HEADER_SIZE,
            sessionId = sessionId,
            ackedPacketId = ackPacketId,
            localPacketId = 0
        )
        return pkt
    }

    fun buildCommandPacket(
        sessionId: Int,
        packetId: Int,
        cmdName: String,
        payload: ByteArray
    ): ByteArray {
        val cmdLen = 8 + payload.size
        val totalLen = HEADER_SIZE + cmdLen
        val pkt = ByteArray(totalLen)
        writeHeader(
            out = pkt,
            flags = FLAG_ACK_REQUEST,
            length = totalLen,
            sessionId = sessionId,
            ackedPacketId = 0,
            localPacketId = packetId
        )
        writeUInt16(pkt, HEADER_SIZE, cmdLen)
        val nameBytes = cmdName.toByteArray(StandardCharsets.US_ASCII)
        System.arraycopy(nameBytes, 0, pkt, HEADER_SIZE + 4, minOf(4, nameBytes.size))
        if (payload.isNotEmpty()) {
            System.arraycopy(payload, 0, pkt, HEADER_SIZE + 8, payload.size)
        }
        return pkt
    }

    fun buildChangeProgramInput(me: Int, inputId: Int): Pair<String, ByteArray> {
        val p = ByteArray(4)
        p[0] = me.toByte()
        writeUInt16(p, 2, inputId)
        return "CPgI" to p
    }

    fun buildChangePreviewInput(me: Int, inputId: Int): Pair<String, ByteArray> {
        val p = ByteArray(4)
        p[0] = me.toByte()
        writeUInt16(p, 2, inputId)
        return "CPrv" to p
    }

    fun buildPerformCut(me: Int): Pair<String, ByteArray> =
        "DCut" to byteArrayOf(me.toByte(), 0, 0, 0)

    fun buildPerformAuto(me: Int): Pair<String, ByteArray> =
        "DAut" to byteArrayOf(me.toByte(), 0, 0, 0)

    fun buildFadeToBlack(me: Int): Pair<String, ByteArray> =
        "FtbA" to byteArrayOf(me.toByte(), 0, 0, 0)

    fun buildSetMediaPlayerSource(
        mpIndex: Int,
        sourceType: MediaPlayerSourceType,
        slotIndex: Int
    ): Pair<String, ByteArray> {
        val p = ByteArray(8)
        p[0] = 0x07 // mask: type + still + clip
        p[1] = mpIndex.toByte()
        p[2] = sourceType.code.toByte()
        p[3] = if (sourceType == MediaPlayerSourceType.STILL) slotIndex.toByte() else 0
        p[4] = if (sourceType == MediaPlayerSourceType.CLIP) slotIndex.toByte() else 0
        return "MPSS" to p
    }

    fun buildSetTransitionPosition(me: Int, position: Int): Pair<String, ByteArray> {
        val clamped = position.coerceIn(0, 10000)
        val p = ByteArray(4)
        p[0] = me.toByte()
        writeUInt16(p, 2, clamped)
        return "CTPs" to p
    }

    fun buildSetTransitionStyle(me: Int, style: TransitionStyle): Pair<String, ByteArray> =
        "CTTp" to byteArrayOf(0x01, me.toByte(), style.code.toByte(), 0)

    fun buildSetNextTransitionSelection(me: Int, selectionMask: Int): Pair<String, ByteArray> =
        "CTTp" to byteArrayOf(0x02, me.toByte(), 0, selectionMask.toByte())

    fun buildSetUpstreamKeyOnAir(me: Int, keyer: Int, onAir: Boolean): Pair<String, ByteArray> =
        "CKOn" to byteArrayOf(me.toByte(), keyer.toByte(), if (onAir) 1 else 0, 0)

    fun buildSetDownstreamKeyOnAir(dsk: Int, onAir: Boolean): Pair<String, ByteArray> =
        "CDsL" to byteArrayOf(dsk.toByte(), if (onAir) 1 else 0, 0, 0)

    fun buildAutoDownstreamKey(dsk: Int): Pair<String, ByteArray> =
        "DDsA" to byteArrayOf(dsk.toByte(), 0, 0, 0)

    fun buildSetDownstreamKeyTie(dsk: Int, tie: Boolean): Pair<String, ByteArray> =
        "CDsT" to byteArrayOf(dsk.toByte(), if (tie) 1 else 0, 0, 0)

    fun buildSetAuxSource(auxIndex: Int, sourceId: Int): Pair<String, ByteArray> {
        val p = ByteArray(4)
        p[0] = 0x01
        p[1] = auxIndex.toByte()
        writeUInt16(p, 2, sourceId)
        return "CAuS" to p
    }

    fun buildSetInputName(
        inputId: Int,
        longName: String,
        shortName: String
    ): Pair<String, ByteArray> {
        val p = ByteArray(32)
        p[0] = 0x03 // update both longName (0x01) and shortName (0x02)
        writeUInt16(p, 2, inputId)
        val longBytes = longName.take(20).toByteArray(StandardCharsets.UTF_8)
        System.arraycopy(longBytes, 0, p, 4, minOf(20, longBytes.size))
        val shortBytes = shortName.take(4).toByteArray(StandardCharsets.UTF_8)
        System.arraycopy(shortBytes, 0, p, 24, minOf(4, shortBytes.size))
        return "CInL" to p
    }

    fun applyCommand(state: AtemSwitcherState, cmd: AtemCommand): AtemSwitcherState {
        val p = cmd.payload
        return when (cmd.name) {
            "_pin" -> {
                val productName = readCString(p, 0, minOf(44, p.size)).ifBlank { state.productName }
                state.copy(productName = productName)
            }
            "_ver" -> {
                if (p.size >= 4) {
                    state.copy(
                        protocolMajor = readUInt16(p, 0),
                        protocolMinor = readUInt16(p, 2)
                    )
                } else state
            }
            "_top" -> {
                if (p.size >= 12) {
                    val meCount = (p[0].toInt() and 0xFF).coerceAtLeast(1)
                    val auxCount = p[3].toInt() and 0xFF
                    val dskCount = p[2].toInt() and 0xFF
                    val updatedMes = state.mixEffects.toMutableMap()
                    for (i in 0 until meCount) {
                        updatedMes.putIfAbsent(i, MixEffectState(index = i))
                    }
                    val updatedDsks = state.downstreamKeyers.toMutableMap()
                    for (i in 0 until dskCount) {
                        updatedDsks.putIfAbsent(i, DownstreamKeyerState(index = i))
                    }
                    val updatedAux = state.auxOutputs.toMutableMap()
                    for (i in 0 until auxCount) {
                        updatedAux.putIfAbsent(i, AuxOutputState(auxIndex = i))
                    }
                    state.copy(
                        topology = AtemTopology(
                            mixEffects = meCount,
                            sources = p[1].toInt() and 0xFF,
                            downstreamKeyers = dskCount,
                            auxBuses = auxCount,
                            mixMinusOutputs = p[4].toInt() and 0xFF,
                            mediaPlayers = p[5].toInt() and 0xFF,
                            serialPorts = p[6].toInt() and 0xFF,
                            hyperDecks = p[7].toInt() and 0xFF,
                            dves = p[8].toInt() and 0xFF,
                            stingers = p[9].toInt() and 0xFF,
                            superSources = p[10].toInt() and 0xFF
                        ),
                        mixEffects = updatedMes,
                        downstreamKeyers = updatedDsks,
                        auxOutputs = updatedAux
                    )
                } else state
            }
            "InPr" -> {
                if (p.size >= 34) {
                    val inputId = readUInt16(p, 0)
                    val longName = readCString(p, 2, 20).ifBlank { "Input $inputId" }
                    val shortName = readCString(p, 22, 4).ifBlank { inputId.toString().take(4) }
                    val extPortRaw = readUInt16(p, 28)
                    val extPort = when (extPortRaw) {
                        0 -> InputPortType.INTERNAL
                        1 -> InputPortType.SDI
                        2 -> InputPortType.HDMI
                        3 -> InputPortType.COMPOSITE
                        4 -> InputPortType.COMPONENT
                        5 -> InputPortType.S_VIDEO
                        else -> InputPortType.UNKNOWN
                    }
                    val intPortRaw = p[30].toInt() and 0xFF
                    val intPort = when (intPortRaw) {
                        0 -> InternalPortType.EXTERNAL
                        1 -> InternalPortType.BLACK
                        2 -> InternalPortType.COLOR_BARS
                        3 -> InternalPortType.COLOR_GENERATOR
                        4 -> InternalPortType.MEDIA_PLAYER_FILL
                        5 -> InternalPortType.MEDIA_PLAYER_KEY
                        6 -> InternalPortType.SUPER_SOURCE
                        128 -> InternalPortType.ME_OUTPUT
                        129 -> InternalPortType.AUXILIARY
                        130 -> InternalPortType.MASK
                        else -> InternalPortType.UNKNOWN
                    }
                    val meAvail = if (p.size > 32) p[32].toInt() and 0xFF else 0xFF
                    val existing = state.inputs[inputId]
                    val updated = AtemInput(
                        id = inputId,
                        longName = longName,
                        shortName = shortName,
                        externalPortType = extPort,
                        internalPortType = intPort,
                        isProgramTally = existing?.isProgramTally ?: false,
                        isPreviewTally = existing?.isPreviewTally ?: false,
                        meAvailability = meAvail
                    )
                    state.copy(inputs = state.inputs + (inputId to updated))
                } else state
            }
            "PrgI" -> {
                if (p.size >= 4) {
                    val me = p[0].toInt() and 0xFF
                    val inputId = readUInt16(p, 2)
                    val current = state.mixEffects[me] ?: MixEffectState(index = me)
                    state.copy(mixEffects = state.mixEffects + (me to current.copy(programInput = inputId)))
                } else state
            }
            "PrvI" -> {
                if (p.size >= 4) {
                    val me = p[0].toInt() and 0xFF
                    val inputId = readUInt16(p, 2)
                    val current = state.mixEffects[me] ?: MixEffectState(index = me)
                    state.copy(mixEffects = state.mixEffects + (me to current.copy(previewInput = inputId)))
                } else state
            }
            "TrPs" -> {
                if (p.size >= 6) {
                    val me = p[0].toInt() and 0xFF
                    val inTrans = (p[1].toInt() and 0xFF) != 0
                    val framesRem = p[2].toInt() and 0xFF
                    val pos = readUInt16(p, 4)
                    val current = state.mixEffects[me] ?: MixEffectState(index = me)
                    state.copy(
                        mixEffects = state.mixEffects + (
                            me to current.copy(
                                inTransition = inTrans,
                                transitionFramesRemaining = framesRem,
                                transitionPosition = pos
                            )
                            )
                    )
                } else state
            }
            "TrSS" -> {
                if (p.size >= 4) {
                    val me = p[0].toInt() and 0xFF
                    val style = TransitionStyle.fromCode(p[1].toInt() and 0xFF)
                    val nextSel = p[3].toInt() and 0xFF
                    val current = state.mixEffects[me] ?: MixEffectState(index = me)
                    state.copy(
                        mixEffects = state.mixEffects + (
                            me to current.copy(
                                transitionStyle = style,
                                nextTransitionSelection = nextSel
                            )
                            )
                    )
                } else state
            }
            "FtbS" -> {
                if (p.size >= 4) {
                    val me = p[0].toInt() and 0xFF
                    val active = (p[1].toInt() and 0xFF) != 0
                    val inTrans = (p[2].toInt() and 0xFF) != 0
                    val current = state.mixEffects[me] ?: MixEffectState(index = me)
                    state.copy(
                        mixEffects = state.mixEffects + (
                            me to current.copy(
                                fadeToBlackActive = active,
                                fadeToBlackInTransition = inTrans
                            )
                            )
                    )
                } else state
            }
            "KeOn" -> {
                if (p.size >= 4) {
                    val me = p[0].toInt() and 0xFF
                    val keyer = p[1].toInt() and 0xFF
                    val onAir = (p[2].toInt() and 0xFF) != 0
                    val current = state.mixEffects[me] ?: MixEffectState(index = me)
                    state.copy(
                        mixEffects = state.mixEffects + (
                            me to current.copy(
                                upstreamKeyersOnAir = current.upstreamKeyersOnAir + (keyer to onAir)
                            )
                            )
                    )
                } else state
            }
            "DskS" -> {
                if (p.size >= 5) {
                    val dsk = p[0].toInt() and 0xFF
                    val onAir = (p[1].toInt() and 0xFF) != 0
                    val inTrans = (p[2].toInt() and 0xFF) != 0
                    val isAuto = (p[3].toInt() and 0xFF) != 0
                    val existing = state.downstreamKeyers[dsk] ?: DownstreamKeyerState(index = dsk)
                    state.copy(
                        downstreamKeyers = state.downstreamKeyers + (
                            dsk to existing.copy(
                                onAir = onAir,
                                inTransition = inTrans,
                                isAutoTransitioning = isAuto
                            )
                            )
                    )
                } else state
            }
            "AuxS" -> {
                if (p.size >= 4) {
                    val auxIndex = p[0].toInt() and 0xFF
                    val sourceId = readUInt16(p, 2)
                    state.copy(
                        auxOutputs = state.auxOutputs + (
                            auxIndex to AuxOutputState(auxIndex = auxIndex, sourceInputId = sourceId)
                            )
                    )
                } else state
            }
            "TlIn" -> {
                if (p.size >= 2) {
                    val count = readUInt16(p, 0)
                    val sortedIds = state.inputs.keys.sorted()
                    val updatedInputs = state.inputs.toMutableMap()
                    for (i in 0 until minOf(count, p.size - 2)) {
                        val flags = p[2 + i].toInt() and 0xFF
                        val inputId = sortedIds.getOrNull(i) ?: continue
                        val existing = updatedInputs[inputId] ?: continue
                        updatedInputs[inputId] = existing.copy(
                            isProgramTally = (flags and 0x01) != 0,
                            isPreviewTally = (flags and 0x02) != 0
                        )
                    }
                    state.copy(inputs = updatedInputs)
                } else state
            }
            "MPCE" -> {
                if (p.size >= 4) {
                    val mpIdx = p[0].toInt() and 0xFF
                    val srcType = MediaPlayerSourceType.fromCode(p[1].toInt() and 0xFF)
                    val stillIdx = p[2].toInt() and 0xFF
                    val clipIdx = p[3].toInt() and 0xFF
                    state.copy(
                        mediaPlayers = state.mediaPlayers + (
                            mpIdx to MediaPlayerState(
                                index = mpIdx,
                                sourceType = srcType,
                                stillIndex = stillIdx,
                                clipIndex = clipIdx
                            )
                            )
                    )
                } else state
            }
            "MPfe" -> {
                if (p.size >= 24) {
                    val bank = p[0].toInt() and 0xFF // 0 = still, 1 = clip
                    val index = readUInt16(p, 1)
                    val isUsed = (p[3].toInt() and 0xFF) != 0
                    val nameLen = (p[23].toInt() and 0xFF).coerceAtMost(p.size - 24)
                    val fileName = if (nameLen > 0) {
                        String(p, 24, nameLen, StandardCharsets.UTF_8).trim()
                    } else {
                        "Slot ${index + 1}"
                    }
                    val item = MediaPoolItem(index = index, isUsed = isUsed, fileName = fileName)
                    if (bank == 0) {
                        state.copy(mediaPoolStills = state.mediaPoolStills + (index to item))
                    } else {
                        state.copy(mediaPoolClips = state.mediaPoolClips + (index to item))
                    }
                } else state
            }
            "InCm" -> {
                state.copy(connectionState = ConnectionState.CONNECTED, errorMessage = null)
            }
            else -> state
        }
    }

    private fun writeHeader(
        out: ByteArray,
        flags: Int,
        length: Int,
        sessionId: Int,
        ackedPacketId: Int,
        localPacketId: Int
    ) {
        out[0] = ((flags and 0xF8) or ((length shr 8) and 0x07)).toByte()
        out[1] = (length and 0xFF).toByte()
        writeUInt16(out, 2, sessionId)
        writeUInt16(out, 4, ackedPacketId)
        writeUInt16(out, 6, 0)
        writeUInt16(out, 8, 0)
        writeUInt16(out, 10, localPacketId)
    }

    fun readUInt16(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)

    fun writeUInt16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value shr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }

    private fun readCString(buf: ByteArray, offset: Int, maxLen: Int): String {
        if (offset >= buf.size) return ""
        val endLimit = minOf(buf.size, offset + maxLen)
        var end = offset
        while (end < endLimit && buf[end] != 0.toByte()) {
            end++
        }
        return String(buf, offset, end - offset, StandardCharsets.UTF_8).trim()
    }
}
