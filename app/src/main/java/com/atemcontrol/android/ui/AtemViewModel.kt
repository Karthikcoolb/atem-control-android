package com.atemcontrol.android.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.atemcontrol.android.atem.AtemClient
import com.atemcontrol.android.atem.AtemDeviceInfo
import com.atemcontrol.android.atem.AtemDiscoveryManager
import com.atemcontrol.android.atem.AtemPacketCodec
import com.atemcontrol.android.atem.AtemSwitcherState
import com.atemcontrol.android.atem.ConnectionState
import com.atemcontrol.android.atem.SimulatedAtemClient
import com.atemcontrol.android.atem.TransitionStyle
import com.atemcontrol.android.atem.UdpAtemClient
import com.atemcontrol.android.data.ButtonCustomization
import com.atemcontrol.android.data.ButtonLayoutMapper
import com.atemcontrol.android.data.CustomizationRepository
import com.atemcontrol.android.data.OutputCustomization
import com.atemcontrol.android.data.SwitcherButtonItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.atemcontrol.android.atem.MediaPlayerSourceType
import com.atemcontrol.android.data.AppSettings

enum class PanelTab(val title: String) {
    SWITCHER("Switcher"),
    MULTIVIEW("Multiview"),
    MEDIA("Media"),
    OUTPUTS("Outputs"),
    CUSTOMIZE("Buttons"),
    DEVICES("Devices")
}

enum class OverlayPage {
    NONE,
    SETTINGS,
    ABOUT
}

class AtemViewModel(application: Application) : AndroidViewModel(application) {

    private val discoveryManager = AtemDiscoveryManager(application)
    private val repository = CustomizationRepository(application)

    private val udpClient = UdpAtemClient(application)
    private val simClient = SimulatedAtemClient()
    private var activeClient: AtemClient = udpClient
    private var clientStateJob: Job? = null

    private val _switcherState = MutableStateFlow(AtemSwitcherState())
    val switcherState: StateFlow<AtemSwitcherState> = _switcherState.asStateFlow()

    private val _selectedTab = MutableStateFlow(PanelTab.DEVICES)
    val selectedTab: StateFlow<PanelTab> = _selectedTab.asStateFlow()

    private val _overlayPage = MutableStateFlow(OverlayPage.NONE)
    val overlayPage: StateFlow<OverlayPage> = _overlayPage.asStateFlow()

    val discoveredDevices: StateFlow<List<AtemDeviceInfo>> = discoveryManager.discoveredDevices
    val isScanning: StateFlow<Boolean> = discoveryManager.isScanning
    val scanError: StateFlow<String?> = discoveryManager.scanError
    val demoDevices: List<AtemDeviceInfo> = AtemDiscoveryManager.DEMO_DEVICES

    val savedDevices: StateFlow<List<AtemDeviceInfo>> = repository.savedDevices
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val buttonCustomizations: StateFlow<Map<Int, ButtonCustomization>> = repository.buttonCustomizations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val outputCustomizations: StateFlow<Map<Int, OutputCustomization>> = repository.outputCustomizations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val appSettings: StateFlow<AppSettings> = repository.appSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val orderedButtons: StateFlow<List<SwitcherButtonItem>> = combine(
        _switcherState,
        buttonCustomizations
    ) { state, customs ->
        ButtonLayoutMapper.buildOrderedButtons(state.inputs, customs, includeHidden = false)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allButtonsForCustomization: StateFlow<List<SwitcherButtonItem>> = combine(
        _switcherState,
        buttonCustomizations
    ) { state, customs ->
        ButtonLayoutMapper.buildOrderedButtons(state.inputs, customs, includeHidden = true)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        observeClient(udpClient)
        startWifiScan()
    }

    private fun observeClient(client: AtemClient) {
        clientStateJob?.cancel()
        activeClient = client
        clientStateJob = viewModelScope.launch {
            client.state.collect { st ->
                _switcherState.value = st
                if (st.connectionState == ConnectionState.CONNECTED &&
                    _selectedTab.value == PanelTab.DEVICES
                ) {
                    _selectedTab.value = PanelTab.SWITCHER
                }
            }
        }
    }

    fun selectTab(tab: PanelTab) {
        _selectedTab.value = tab
    }

    fun startWifiScan() {
        discoveryManager.startDiscovery()
    }

    fun stopWifiScan() {
        discoveryManager.stopDiscovery()
    }

    fun connectToDevice(device: AtemDeviceInfo) {
        udpClient.disconnect()
        simClient.disconnect()
        if (device.isSimulated) {
            observeClient(simClient)
            simClient.connect(device)
        } else {
            observeClient(udpClient)
            udpClient.connect(device)
            viewModelScope.launch {
                repository.saveManualDevice(device)
            }
        }
    }

    fun connectByIp(ipAddress: String, customName: String = "") {
        val trimmed = ipAddress.trim()
        if (trimmed.isBlank()) return
        val device = AtemDeviceInfo(
            id = "manual@$trimmed",
            name = customName.trim().ifBlank { "ATEM ($trimmed)" },
            hostAddress = trimmed,
            port = AtemPacketCodec.ATEM_PORT,
            modelName = "Blackmagic ATEM",
            isSimulated = false
        )
        connectToDevice(device)
    }

    fun disconnect() {
        activeClient.disconnect()
        _selectedTab.value = PanelTab.DEVICES
    }

    // --- Switcher Actions ---
    fun setActiveMe(meIndex: Int) = activeClient.setActiveMe(meIndex)

    fun switchProgram(inputId: Int) {
        activeClient.setProgramInput(_switcherState.value.activeMeIndex, inputId)
    }

    fun switchPreview(inputId: Int) {
        activeClient.setPreviewInput(_switcherState.value.activeMeIndex, inputId)
    }

    fun performCut() {
        activeClient.performCut(_switcherState.value.activeMeIndex)
    }

    fun performAuto() {
        activeClient.performAuto(_switcherState.value.activeMeIndex)
    }

    fun toggleFadeToBlack() {
        activeClient.toggleFadeToBlack(_switcherState.value.activeMeIndex)
    }

    fun setTransitionPosition(position: Int) {
        activeClient.setTransitionPosition(_switcherState.value.activeMeIndex, position)
    }

    fun setTransitionStyle(style: TransitionStyle) {
        activeClient.setTransitionStyle(_switcherState.value.activeMeIndex, style)
    }

    fun toggleNextTransitionFlag(flagBit: Int) {
        val me = _switcherState.value.activeMe
        val next = me.nextTransitionSelection xor flagBit
        // Always keep at least one bit selected
        if (next != 0) {
            activeClient.setNextTransitionSelection(me.index, next)
        }
    }

    fun toggleUpstreamKey(keyerIndex: Int) {
        val me = _switcherState.value.activeMe
        val current = me.upstreamKeyersOnAir[keyerIndex] ?: false
        activeClient.setUpstreamKeyOnAir(me.index, keyerIndex, !current)
    }

    fun toggleDownstreamKeyOnAir(dskIndex: Int) {
        val current = _switcherState.value.downstreamKeyers[dskIndex]?.onAir ?: false
        activeClient.setDownstreamKeyOnAir(dskIndex, !current)
    }

    fun autoDownstreamKey(dskIndex: Int) {
        activeClient.autoDownstreamKey(dskIndex)
    }

    fun toggleDownstreamKeyTie(dskIndex: Int) {
        val current = _switcherState.value.downstreamKeyers[dskIndex]?.tie ?: false
        activeClient.setDownstreamKeyTie(dskIndex, !current)
    }

    // --- Media Players ---
    fun setMediaPlayerSource(mpIndex: Int, sourceType: MediaPlayerSourceType, slotIndex: Int) {
        activeClient.setMediaPlayerSource(mpIndex, sourceType, slotIndex)
    }

    // --- Settings & Overlay Navigation ---
    fun openOverlay(page: OverlayPage) {
        _overlayPage.value = page
    }

    fun updateAppSettings(settings: AppSettings) {
        viewModelScope.launch {
            repository.saveAppSettings(settings)
        }
    }

    // --- Output / Aux Routing ---
    fun setAuxOutputSource(auxIndex: Int, sourceInputId: Int) {
        activeClient.setAuxSource(auxIndex, sourceInputId)
    }

    fun customizeOutput(auxIndex: Int, customName: String, pinnedToQuickBar: Boolean) {
        viewModelScope.launch {
            val current = outputCustomizations.value.toMutableMap()
            current[auxIndex] = OutputCustomization(
                auxIndex = auxIndex,
                customName = customName.trim().ifBlank { null },
                pinnedToQuickBar = pinnedToQuickBar
            )
            repository.saveOutputCustomizations(current)
        }
    }

    // --- Button Customization ---
    fun updateButtonCustomization(
        inputId: Int,
        displayNumber: String,
        shortLabel: String,
        longLabel: String,
        visible: Boolean,
        accentColorHex: Long?,
        syncToAtemHardware: Boolean
    ) {
        viewModelScope.launch {
            val current = buttonCustomizations.value.toMutableMap()
            val existing = current[inputId]
            current[inputId] = ButtonCustomization(
                inputId = inputId,
                customShortLabel = shortLabel.trim().take(4).ifBlank { null },
                customLongLabel = longLabel.trim().take(20).ifBlank { null },
                displayNumber = displayNumber.trim().take(4).ifBlank { null },
                orderIndex = existing?.orderIndex ?: Int.MAX_VALUE,
                visible = visible,
                accentColorHex = accentColorHex
            )
            repository.saveButtonCustomizations(current)
        }
        if (syncToAtemHardware && (longLabel.isNotBlank() || shortLabel.isNotBlank())) {
            val orig = _switcherState.value.inputs[inputId]
            activeClient.renameInput(
                inputId = inputId,
                longName = longLabel.trim().ifBlank { orig?.longName ?: "Input $inputId" },
                shortName = shortLabel.trim().ifBlank { orig?.shortName ?: inputId.toString() }
            )
        }
    }

    fun moveButtonOrder(inputId: Int, direction: Int) {
        viewModelScope.launch {
            val list = allButtonsForCustomization.value.toMutableList()
            val idx = list.indexOfFirst { it.input.id == inputId }
            val target = idx + direction
            if (idx < 0 || target !in list.indices) return@launch
            val swapped = list.removeAt(idx)
            list.add(target, swapped)

            val current = buttonCustomizations.value.toMutableMap()
            list.forEachIndexed { index, item ->
                val existing = current[item.input.id] ?: ButtonCustomization(inputId = item.input.id)
                current[item.input.id] = existing.copy(orderIndex = index)
            }
            repository.saveButtonCustomizations(current)
        }
    }

    fun resetAllButtonCustomizations() {
        viewModelScope.launch {
            repository.saveButtonCustomizations(emptyMap())
        }
    }

    override fun onCleared() {
        super.onCleared()
        discoveryManager.stopDiscovery()
        udpClient.release()
    }
}
