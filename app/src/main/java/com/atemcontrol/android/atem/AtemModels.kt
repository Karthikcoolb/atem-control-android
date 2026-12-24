package com.atemcontrol.android.atem

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

enum class InputPortType(val label: String) {
    INTERNAL("Internal"),
    SDI("SDI"),
    HDMI("HDMI"),
    COMPONENT("Component"),
    COMPOSITE("Composite"),
    S_VIDEO("S-Video"),
    UNKNOWN("Unknown")
}

enum class InternalPortType {
    EXTERNAL,
    BLACK,
    COLOR_BARS,
    COLOR_GENERATOR,
    MEDIA_PLAYER_FILL,
    MEDIA_PLAYER_KEY,
    SUPER_SOURCE,
    ME_OUTPUT,
    AUXILIARY,
    MASK,
    UNKNOWN
}

enum class TransitionStyle(val code: Int, val label: String) {
    MIX(0, "MIX"),
    DIP(1, "DIP"),
    WIPE(2, "WIPE"),
    STING(3, "STING"),
    DVE(4, "DVE");

    companion object {
        fun fromCode(code: Int): TransitionStyle =
            entries.firstOrNull { it.code == code } ?: MIX
    }
}

data class AtemDeviceInfo(
    val id: String,
    val name: String,
    val hostAddress: String,
    val port: Int = 9910,
    val modelName: String = "Blackmagic ATEM",
    val isSimulated: Boolean = false
)

data class AtemInput(
    val id: Int,
    val longName: String,
    val shortName: String,
    val externalPortType: InputPortType = InputPortType.HDMI,
    val internalPortType: InternalPortType = InternalPortType.EXTERNAL,
    val isProgramTally: Boolean = false,
    val isPreviewTally: Boolean = false,
    val meAvailability: Int = 0xFF
)

data class MixEffectState(
    val index: Int = 0,
    val programInput: Int = 1,
    val previewInput: Int = 2,
    val transitionStyle: TransitionStyle = TransitionStyle.MIX,
    val nextTransitionSelection: Int = 0x01, // bit 0 = BKGD, bit 1..4 = KEY 1..4
    val inTransition: Boolean = false,
    val transitionPosition: Int = 0, // 0..10000
    val transitionFramesRemaining: Int = 25,
    val fadeToBlackActive: Boolean = false,
    val fadeToBlackInTransition: Boolean = false,
    val upstreamKeyersOnAir: Map<Int, Boolean> = emptyMap()
)

data class DownstreamKeyerState(
    val index: Int,
    val onAir: Boolean = false,
    val inTransition: Boolean = false,
    val isAutoTransitioning: Boolean = false,
    val tie: Boolean = false
)

data class AuxOutputState(
    val auxIndex: Int,
    val sourceInputId: Int = 10010 // Default Program
)

data class AtemTopology(
    val mixEffects: Int = 1,
    val sources: Int = 8,
    val downstreamKeyers: Int = 2,
    val auxBuses: Int = 1,
    val mixMinusOutputs: Int = 0,
    val mediaPlayers: Int = 2,
    val serialPorts: Int = 0,
    val hyperDecks: Int = 0,
    val dves: Int = 1,
    val stingers: Int = 1,
    val superSources: Int = 0
)

enum class MediaPlayerSourceType(val code: Int, val label: String) {
    STILL(1, "Still"),
    CLIP(2, "Clip");

    companion object {
        fun fromCode(code: Int): MediaPlayerSourceType =
            entries.firstOrNull { it.code == code } ?: STILL
    }
}

data class MediaPlayerState(
    val index: Int,
    val sourceType: MediaPlayerSourceType = MediaPlayerSourceType.STILL,
    val stillIndex: Int = 0,
    val clipIndex: Int = 0
)

data class MediaPoolItem(
    val index: Int,
    val isUsed: Boolean,
    val fileName: String
)

data class AtemSwitcherState(
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val connectedDevice: AtemDeviceInfo? = null,
    val productName: String = "ATEM Switcher",
    val protocolMajor: Int = 2,
    val protocolMinor: Int = 30,
    val topology: AtemTopology = AtemTopology(),
    val inputs: Map<Int, AtemInput> = emptyMap(),
    val mixEffects: Map<Int, MixEffectState> = mapOf(0 to MixEffectState()),
    val downstreamKeyers: Map<Int, DownstreamKeyerState> = emptyMap(),
    val auxOutputs: Map<Int, AuxOutputState> = emptyMap(),
    val mediaPlayers: Map<Int, MediaPlayerState> = emptyMap(),
    val mediaPoolStills: Map<Int, MediaPoolItem> = emptyMap(),
    val mediaPoolClips: Map<Int, MediaPoolItem> = emptyMap(),
    val activeMeIndex: Int = 0,
    val errorMessage: String? = null
) {
    val activeMe: MixEffectState
        get() = mixEffects[activeMeIndex] ?: MixEffectState(index = activeMeIndex)
}
