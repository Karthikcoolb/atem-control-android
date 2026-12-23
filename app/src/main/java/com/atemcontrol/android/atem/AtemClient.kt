package com.atemcontrol.android.atem

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

interface AtemClient {
    val state: StateFlow<AtemSwitcherState>
    fun connect(device: AtemDeviceInfo)
    fun disconnect()
    fun setActiveMe(meIndex: Int)
    fun setProgramInput(meIndex: Int, inputId: Int)
    fun setPreviewInput(meIndex: Int, inputId: Int)
    fun performCut(meIndex: Int)
    fun performAuto(meIndex: Int)
    fun toggleFadeToBlack(meIndex: Int)
    fun setTransitionPosition(meIndex: Int, position: Int)
    fun setTransitionStyle(meIndex: Int, style: TransitionStyle)
    fun setNextTransitionSelection(meIndex: Int, selectionMask: Int)
    fun setUpstreamKeyOnAir(meIndex: Int, keyerIndex: Int, onAir: Boolean)
    fun setDownstreamKeyOnAir(dskIndex: Int, onAir: Boolean)
    fun autoDownstreamKey(dskIndex: Int)
    fun setDownstreamKeyTie(dskIndex: Int, tie: Boolean)
    fun setAuxSource(auxIndex: Int, sourceInputId: Int)
    fun renameInput(inputId: Int, longName: String, shortName: String)
}

/**
 * Real Blackmagic ATEM UDP protocol client (port 9910).
 */
class UdpAtemClient : AtemClient {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var connectionJob: Job? = null
    private var socket: DatagramSocket? = null
    private var targetAddress: InetAddress? = null
    private var targetPort: Int = AtemPacketCodec.ATEM_PORT
    private var sessionId: Int = 0
    private val localPacketCounter = AtomicInteger(1)

    private val _state = MutableStateFlow(AtemSwitcherState())
    override val state: StateFlow<AtemSwitcherState> = _state.asStateFlow()

    override fun connect(device: AtemDeviceInfo) {
        disconnect()
        _state.value = AtemSwitcherState(
            connectionState = ConnectionState.CONNECTING,
            connectedDevice = device,
            productName = device.name
        )

        connectionJob = scope.launch {
            try {
                val addr = InetAddress.getByName(device.hostAddress)
                targetAddress = addr
                targetPort = device.port
                sessionId = Random.nextInt(0x1000, 0x7FFF)
                localPacketCounter.set(1)

                val sock = DatagramSocket().apply {
                    soTimeout = 1000
                }
                socket = sock

                // Send SYN Hello packet
                val hello = AtemPacketCodec.buildHelloPacket(sessionId)
                sock.send(DatagramPacket(hello, hello.size, addr, targetPort))

                val buf = ByteArray(2048)
                var lastPacketTime = System.currentTimeMillis()
                var handshakeDone = false

                while (isActive) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        sock.receive(packet)
                        lastPacketTime = System.currentTimeMillis()

                        val header = AtemPacketCodec.parseHeader(packet.data, packet.length) ?: continue

                        if (header.isSyn) {
                            sessionId = header.sessionId
                            handshakeDone = true
                            val ack = AtemPacketCodec.buildAckPacket(sessionId, header.remotePacketId)
                            sock.send(DatagramPacket(ack, ack.size, addr, targetPort))
                        } else if (header.isAckRequest) {
                            val ack = AtemPacketCodec.buildAckPacket(sessionId, header.remotePacketId)
                            sock.send(DatagramPacket(ack, ack.size, addr, targetPort))
                        }

                        if (packet.length > AtemPacketCodec.HEADER_SIZE && !header.isSyn) {
                            val commands = AtemPacketCodec.parseCommands(packet.data, packet.length)
                            if (commands.isNotEmpty()) {
                                _state.update { current ->
                                    var next = current
                                    for (cmd in commands) {
                                        next = AtemPacketCodec.applyCommand(next, cmd)
                                    }
                                    next
                                }
                            }
                        }
                    } catch (_: SocketTimeoutException) {
                        val elapsed = System.currentTimeMillis() - lastPacketTime
                        if (!handshakeDone && elapsed > 4000) {
                            _state.update {
                                it.copy(
                                    connectionState = ConnectionState.ERROR,
                                    errorMessage = "No response from ${device.hostAddress}:${device.port}. Check Wi-Fi and ATEM IP."
                                )
                            }
                            break
                        } else if (handshakeDone && elapsed > 6000) {
                            // Send keep-alive ACK
                            val ack = AtemPacketCodec.buildAckPacket(sessionId, 0)
                            sock.send(DatagramPacket(ack, ack.size, addr, targetPort))
                        }
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    _state.update {
                        it.copy(
                            connectionState = ConnectionState.ERROR,
                            errorMessage = e.message ?: "UDP connection error"
                        )
                    }
                }
            } finally {
                closeSocket()
            }
        }
    }

    override fun disconnect() {
        connectionJob?.cancel()
        connectionJob = null
        closeSocket()
        _state.value = AtemSwitcherState(connectionState = ConnectionState.DISCONNECTED)
    }

    private fun closeSocket() {
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
    }

    private fun sendCommand(cmd: Pair<String, ByteArray>) {
        val sock = socket ?: return
        val addr = targetAddress ?: return
        scope.launch {
            try {
                val pktId = localPacketCounter.getAndIncrement()
                val bytes = AtemPacketCodec.buildCommandPacket(sessionId, pktId, cmd.first, cmd.second)
                sock.send(DatagramPacket(bytes, bytes.size, addr, targetPort))
            } catch (_: Exception) {
            }
        }
    }

    override fun setActiveMe(meIndex: Int) {
        _state.update { it.copy(activeMeIndex = meIndex) }
    }

    override fun setProgramInput(meIndex: Int, inputId: Int) {
        sendCommand(AtemPacketCodec.buildChangeProgramInput(meIndex, inputId))
    }

    override fun setPreviewInput(meIndex: Int, inputId: Int) {
        sendCommand(AtemPacketCodec.buildChangePreviewInput(meIndex, inputId))
    }

    override fun performCut(meIndex: Int) {
        sendCommand(AtemPacketCodec.buildPerformCut(meIndex))
    }

    override fun performAuto(meIndex: Int) {
        sendCommand(AtemPacketCodec.buildPerformAuto(meIndex))
    }

    override fun toggleFadeToBlack(meIndex: Int) {
        sendCommand(AtemPacketCodec.buildFadeToBlack(meIndex))
    }

    override fun setTransitionPosition(meIndex: Int, position: Int) {
        sendCommand(AtemPacketCodec.buildSetTransitionPosition(meIndex, position))
    }

    override fun setTransitionStyle(meIndex: Int, style: TransitionStyle) {
        sendCommand(AtemPacketCodec.buildSetTransitionStyle(meIndex, style))
    }

    override fun setNextTransitionSelection(meIndex: Int, selectionMask: Int) {
        sendCommand(AtemPacketCodec.buildSetNextTransitionSelection(meIndex, selectionMask))
    }

    override fun setUpstreamKeyOnAir(meIndex: Int, keyerIndex: Int, onAir: Boolean) {
        sendCommand(AtemPacketCodec.buildSetUpstreamKeyOnAir(meIndex, keyerIndex, onAir))
    }

    override fun setDownstreamKeyOnAir(dskIndex: Int, onAir: Boolean) {
        sendCommand(AtemPacketCodec.buildSetDownstreamKeyOnAir(dskIndex, onAir))
    }

    override fun autoDownstreamKey(dskIndex: Int) {
        sendCommand(AtemPacketCodec.buildAutoDownstreamKey(dskIndex))
    }

    override fun setDownstreamKeyTie(dskIndex: Int, tie: Boolean) {
        sendCommand(AtemPacketCodec.buildSetDownstreamKeyTie(dskIndex, tie))
    }

    override fun setAuxSource(auxIndex: Int, sourceInputId: Int) {
        sendCommand(AtemPacketCodec.buildSetAuxSource(auxIndex, sourceInputId))
    }

    override fun renameInput(inputId: Int, longName: String, shortName: String) {
        sendCommand(AtemPacketCodec.buildSetInputName(inputId, longName, shortName))
    }

    fun release() {
        disconnect()
        scope.cancel()
    }
}

/**
 * Full-featured local ATEM simulator for testing & offline previewing of all ATEM controls.
 */
class SimulatedAtemClient : AtemClient {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var autoJob: Job? = null

    private val _state = MutableStateFlow(AtemSwitcherState())
    override val state: StateFlow<AtemSwitcherState> = _state.asStateFlow()

    override fun connect(device: AtemDeviceInfo) {
        autoJob?.cancel()
        val isConstellation = device.modelName.contains("2 M/E", ignoreCase = true) ||
            device.modelName.contains("Constellation", ignoreCase = true)

        val camCount = if (isConstellation) 12 else 8
        val meCount = if (isConstellation) 2 else 1
        val auxCount = if (isConstellation) 6 else 2

        val inputs = linkedMapOf<Int, AtemInput>()
        inputs[0] = AtemInput(0, "Black", "BLK", InputPortType.INTERNAL, InternalPortType.BLACK)
        for (i in 1..camCount) {
            val port = if (isConstellation) InputPortType.SDI else InputPortType.HDMI
            inputs[i] = AtemInput(
                id = i,
                longName = "Camera $i",
                shortName = "CAM$i",
                externalPortType = port,
                internalPortType = InternalPortType.EXTERNAL,
                isProgramTally = i == 1,
                isPreviewTally = i == 2
            )
        }
        inputs[1000] = AtemInput(1000, "Color Bars", "BARS", InputPortType.INTERNAL, InternalPortType.COLOR_BARS)
        inputs[2001] = AtemInput(2001, "Color 1", "COL1", InputPortType.INTERNAL, InternalPortType.COLOR_GENERATOR)
        inputs[2002] = AtemInput(2002, "Color 2", "COL2", InputPortType.INTERNAL, InternalPortType.COLOR_GENERATOR)
        inputs[3010] = AtemInput(3010, "Media Player 1", "MP1", InputPortType.INTERNAL, InternalPortType.MEDIA_PLAYER_FILL)
        inputs[3020] = AtemInput(3020, "Media Player 2", "MP2", InputPortType.INTERNAL, InternalPortType.MEDIA_PLAYER_FILL)
        inputs[6000] = AtemInput(6000, "SuperSource", "SSRC", InputPortType.INTERNAL, InternalPortType.SUPER_SOURCE)
        inputs[7001] = AtemInput(7001, "Clean Feed 1", "CLN1", InputPortType.INTERNAL, InternalPortType.ME_OUTPUT)
        inputs[10010] = AtemInput(10010, "Program", "PGM", InputPortType.INTERNAL, InternalPortType.ME_OUTPUT)
        inputs[10011] = AtemInput(10011, "Preview", "PVW", InputPortType.INTERNAL, InternalPortType.ME_OUTPUT)

        val mes = (0 until meCount).associateWith { idx ->
            MixEffectState(
                index = idx,
                programInput = 1,
                previewInput = 2,
                upstreamKeyersOnAir = mapOf(0 to false, 1 to false)
            )
        }

        val dsks = mapOf(
            0 to DownstreamKeyerState(index = 0, onAir = false, tie = false),
            1 to DownstreamKeyerState(index = 1, onAir = false, tie = false)
        )

        val auxes = (0 until auxCount).associateWith { idx ->
            AuxOutputState(
                auxIndex = idx,
                sourceInputId = if (idx == 0) 10010 else (idx + 1).coerceAtMost(camCount)
            )
        }

        _state.value = AtemSwitcherState(
            connectionState = ConnectionState.CONNECTED,
            connectedDevice = device,
            productName = device.modelName,
            protocolMajor = 2,
            protocolMinor = 30,
            topology = AtemTopology(
                mixEffects = meCount,
                sources = inputs.size,
                downstreamKeyers = 2,
                auxBuses = auxCount,
                mediaPlayers = 2,
                superSources = 1
            ),
            inputs = inputs,
            mixEffects = mes,
            downstreamKeyers = dsks,
            auxOutputs = auxes,
            activeMeIndex = 0
        )
    }

    override fun disconnect() {
        autoJob?.cancel()
        _state.value = AtemSwitcherState(connectionState = ConnectionState.DISCONNECTED)
    }

    override fun setActiveMe(meIndex: Int) {
        _state.update { it.copy(activeMeIndex = meIndex) }
    }

    override fun setProgramInput(meIndex: Int, inputId: Int) {
        _state.update { s ->
            val me = s.mixEffects[meIndex] ?: return@update s
            val nextMe = me.copy(programInput = inputId)
            updateTallies(s.copy(mixEffects = s.mixEffects + (meIndex to nextMe)))
        }
    }

    override fun setPreviewInput(meIndex: Int, inputId: Int) {
        _state.update { s ->
            val me = s.mixEffects[meIndex] ?: return@update s
            val nextMe = me.copy(previewInput = inputId)
            updateTallies(s.copy(mixEffects = s.mixEffects + (meIndex to nextMe)))
        }
    }

    override fun performCut(meIndex: Int) {
        _state.update { s ->
            val me = s.mixEffects[meIndex] ?: return@update s
            val nextMe = me.copy(
                programInput = me.previewInput,
                previewInput = me.programInput,
                inTransition = false,
                transitionPosition = 0
            )
            updateTallies(s.copy(mixEffects = s.mixEffects + (meIndex to nextMe)))
        }
    }

    override fun performAuto(meIndex: Int) {
        autoJob?.cancel()
        autoJob = scope.launch {
            val steps = 15
            for (step in 1..steps) {
                val pos = (step * 10000) / steps
                _state.update { s ->
                    val me = s.mixEffects[meIndex] ?: return@update s
                    s.copy(
                        mixEffects = s.mixEffects + (
                            meIndex to me.copy(
                                inTransition = true,
                                transitionPosition = pos,
                                transitionFramesRemaining = steps - step
                            )
                            )
                    )
                }
                delay(30)
            }
            performCut(meIndex)
        }
    }

    override fun toggleFadeToBlack(meIndex: Int) {
        _state.update { s ->
            val me = s.mixEffects[meIndex] ?: return@update s
            s.copy(
                mixEffects = s.mixEffects + (
                    meIndex to me.copy(fadeToBlackActive = !me.fadeToBlackActive)
                    )
            )
        }
    }

    override fun setTransitionPosition(meIndex: Int, position: Int) {
        val clamped = position.coerceIn(0, 10000)
        _state.update { s ->
            val me = s.mixEffects[meIndex] ?: return@update s
            if (clamped >= 10000) {
                val swapped = me.copy(
                    programInput = me.previewInput,
                    previewInput = me.programInput,
                    inTransition = false,
                    transitionPosition = 0
                )
                updateTallies(s.copy(mixEffects = s.mixEffects + (meIndex to swapped)))
            } else {
                s.copy(
                    mixEffects = s.mixEffects + (
                        meIndex to me.copy(
                            inTransition = clamped > 0,
                            transitionPosition = clamped
                        )
                        )
                )
            }
        }
    }

    override fun setTransitionStyle(meIndex: Int, style: TransitionStyle) {
        _state.update { s ->
            val me = s.mixEffects[meIndex] ?: return@update s
            s.copy(mixEffects = s.mixEffects + (meIndex to me.copy(transitionStyle = style)))
        }
    }

    override fun setNextTransitionSelection(meIndex: Int, selectionMask: Int) {
        _state.update { s ->
            val me = s.mixEffects[meIndex] ?: return@update s
            s.copy(mixEffects = s.mixEffects + (meIndex to me.copy(nextTransitionSelection = selectionMask)))
        }
    }

    override fun setUpstreamKeyOnAir(meIndex: Int, keyerIndex: Int, onAir: Boolean) {
        _state.update { s ->
            val me = s.mixEffects[meIndex] ?: return@update s
            s.copy(
                mixEffects = s.mixEffects + (
                    meIndex to me.copy(upstreamKeyersOnAir = me.upstreamKeyersOnAir + (keyerIndex to onAir))
                    )
            )
        }
    }

    override fun setDownstreamKeyOnAir(dskIndex: Int, onAir: Boolean) {
        _state.update { s ->
            val dsk = s.downstreamKeyers[dskIndex] ?: DownstreamKeyerState(dskIndex)
            s.copy(downstreamKeyers = s.downstreamKeyers + (dskIndex to dsk.copy(onAir = onAir)))
        }
    }

    override fun autoDownstreamKey(dskIndex: Int) {
        _state.update { s ->
            val dsk = s.downstreamKeyers[dskIndex] ?: DownstreamKeyerState(dskIndex)
            s.copy(downstreamKeyers = s.downstreamKeyers + (dskIndex to dsk.copy(onAir = !dsk.onAir)))
        }
    }

    override fun setDownstreamKeyTie(dskIndex: Int, tie: Boolean) {
        _state.update { s ->
            val dsk = s.downstreamKeyers[dskIndex] ?: DownstreamKeyerState(dskIndex)
            s.copy(downstreamKeyers = s.downstreamKeyers + (dskIndex to dsk.copy(tie = tie)))
        }
    }

    override fun setAuxSource(auxIndex: Int, sourceInputId: Int) {
        _state.update { s ->
            s.copy(
                auxOutputs = s.auxOutputs + (
                    auxIndex to AuxOutputState(auxIndex = auxIndex, sourceInputId = sourceInputId)
                    )
            )
        }
    }

    override fun renameInput(inputId: Int, longName: String, shortName: String) {
        _state.update { s ->
            val existing = s.inputs[inputId] ?: return@update s
            s.copy(
                inputs = s.inputs + (
                    inputId to existing.copy(
                        longName = longName.take(20),
                        shortName = shortName.take(4)
                    )
                    )
            )
        }
    }

    private fun updateTallies(state: AtemSwitcherState): AtemSwitcherState {
        val pgmIds = state.mixEffects.values.map { it.programInput }.toSet()
        val pvwIds = state.mixEffects.values.map { it.previewInput }.toSet()
        val updated = state.inputs.mapValues { (id, input) ->
            input.copy(
                isProgramTally = id in pgmIds,
                isPreviewTally = id in pvwIds
            )
        }
        return state.copy(inputs = updated)
    }
}
