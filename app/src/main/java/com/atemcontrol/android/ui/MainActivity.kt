package com.atemcontrol.android.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Output
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.atemcontrol.android.atem.ConnectionState
import com.atemcontrol.android.ui.screens.AboutScreen
import com.atemcontrol.android.ui.screens.CustomizeButtonsScreen
import com.atemcontrol.android.ui.screens.DevicesScreen
import com.atemcontrol.android.ui.screens.MediaPlayersScreen
import com.atemcontrol.android.ui.screens.MultiviewScreen
import com.atemcontrol.android.ui.screens.OutputsScreen
import com.atemcontrol.android.ui.screens.SettingsScreen
import com.atemcontrol.android.ui.screens.SwitcherScreen
import com.atemcontrol.android.ui.theme.AtemColors
import com.atemcontrol.android.ui.theme.AtemControlTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AtemControlTheme {
                AtemControlApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtemControlApp(viewModel: AtemViewModel = viewModel()) {
    val switcherState by viewModel.switcherState.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val overlayPage by viewModel.overlayPage.collectAsState()
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()
    val savedDevices by viewModel.savedDevices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val scanError by viewModel.scanError.collectAsState()
    val orderedButtons by viewModel.orderedButtons.collectAsState()
    val allButtons by viewModel.allButtonsForCustomization.collectAsState()
    val outputCustomizations by viewModel.outputCustomizations.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()

    val activity = LocalContext.current as? ComponentActivity
    val shouldKeepAwake = appSettings.keepScreenOn &&
        switcherState.connectionState == ConnectionState.CONNECTED

    DisposableEffect(activity, shouldKeepAwake) {
        if (shouldKeepAwake) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    when (overlayPage) {
        OverlayPage.SETTINGS -> {
            SettingsScreen(
                settings = appSettings,
                onUpdateSettings = viewModel::updateAppSettings,
                onResetCustomizations = viewModel::resetAllButtonCustomizations,
                onOpenAbout = { viewModel.openOverlay(OverlayPage.ABOUT) },
                onBack = { viewModel.openOverlay(OverlayPage.NONE) }
            )
            return
        }
        OverlayPage.ABOUT -> {
            AboutScreen(
                switcherState = switcherState,
                onBack = { viewModel.openOverlay(OverlayPage.NONE) }
            )
            return
        }
        OverlayPage.NONE -> Unit
    }

    Scaffold(
        containerColor = AtemColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AtemColors.Surface,
                    titleContentColor = AtemColors.TextPrimary
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val statusColor = when (switcherState.connectionState) {
                            ConnectionState.CONNECTED -> AtemColors.PreviewGreenBright
                            ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> AtemColors.Amber
                            ConnectionState.ERROR -> AtemColors.ProgramRedBright
                            ConnectionState.DISCONNECTED -> AtemColors.TextMuted
                        }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Column {
                            Text(
                                text = if (switcherState.connectionState == ConnectionState.CONNECTED) {
                                    switcherState.productName
                                } else {
                                    "ATEM Control"
                                },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (switcherState.connectionState) {
                                    ConnectionState.CONNECTED ->
                                        "${switcherState.connectedDevice?.hostAddress ?: ""} • v${switcherState.protocolMajor}.${switcherState.protocolMinor}"
                                    ConnectionState.CONNECTING -> "Connecting..."
                                    ConnectionState.ERROR -> "Connection Error"
                                    ConnectionState.DISCONNECTED -> "Not Connected"
                                    ConnectionState.RECONNECTING -> "Reconnecting..."
                                },
                                fontSize = 11.sp,
                                color = AtemColors.TextSecondary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.openOverlay(OverlayPage.ABOUT) }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "About",
                            tint = AtemColors.TextSecondary
                        )
                    }
                    IconButton(onClick = { viewModel.openOverlay(OverlayPage.SETTINGS) }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = AtemColors.TextPrimary
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = AtemColors.Surface) {
                PanelTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        PanelTab.SWITCHER -> Icons.Default.GridView
                        PanelTab.MULTIVIEW -> Icons.Default.LiveTv
                        PanelTab.MEDIA -> Icons.Default.PhotoLibrary
                        PanelTab.OUTPUTS -> Icons.Default.Output
                        PanelTab.CUSTOMIZE -> Icons.Default.Tune
                        PanelTab.DEVICES -> Icons.Default.Wifi
                    }
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 9.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AtemColors.CyanAccent,
                            selectedTextColor = AtemColors.CyanAccent,
                            indicatorColor = AtemColors.Bezel,
                            unselectedIconColor = AtemColors.TextSecondary,
                            unselectedTextColor = AtemColors.TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                PanelTab.SWITCHER -> SwitcherScreen(
                    state = switcherState,
                    buttons = orderedButtons,
                    outputCustomizations = outputCustomizations,
                    appSettings = appSettings,
                    onToggleBusLayout = {
                        viewModel.updateAppSettings(
                            appSettings.copy(compactHorizontalBus = !appSettings.compactHorizontalBus)
                        )
                    },
                    onSelectMe = viewModel::setActiveMe,
                    onProgramSelect = viewModel::switchProgram,
                    onPreviewSelect = viewModel::switchPreview,
                    onCut = viewModel::performCut,
                    onAuto = viewModel::performAuto,
                    onFadeToBlack = viewModel::toggleFadeToBlack,
                    onTransitionPosition = viewModel::setTransitionPosition,
                    onTransitionStyle = viewModel::setTransitionStyle,
                    onToggleNextTransition = viewModel::toggleNextTransitionFlag,
                    onToggleUpstreamKey = viewModel::toggleUpstreamKey,
                    onToggleDskOnAir = viewModel::toggleDownstreamKeyOnAir,
                    onAutoDsk = viewModel::autoDownstreamKey,
                    onToggleDskTie = viewModel::toggleDownstreamKeyTie,
                    onSetAuxSource = viewModel::setAuxOutputSource,
                    onLongPressButton = { viewModel.selectTab(PanelTab.CUSTOMIZE) },
                    onOpenMedia = { viewModel.selectTab(PanelTab.MEDIA) },
                    onGoToDevices = { viewModel.selectTab(PanelTab.DEVICES) }
                )

                PanelTab.MULTIVIEW -> MultiviewScreen(
                    state = switcherState,
                    buttons = orderedButtons,
                    appSettings = appSettings,
                    onUpdateStreamUrl = { url ->
                        viewModel.updateAppSettings(appSettings.copy(multiviewStreamUrl = url))
                    },
                    onPreviewSelect = viewModel::switchPreview,
                    onProgramSelect = viewModel::switchProgram,
                    onCut = viewModel::performCut,
                    onAuto = viewModel::performAuto
                )

                PanelTab.MEDIA -> MediaPlayersScreen(
                    state = switcherState,
                    hapticsEnabled = appSettings.hapticsEnabled,
                    onSelectMediaPlayerSource = viewModel::setMediaPlayerSource,
                    onPutOnProgram = viewModel::switchProgram,
                    onPutOnPreview = viewModel::switchPreview
                )

                PanelTab.OUTPUTS -> OutputsScreen(
                    state = switcherState,
                    outputCustomizations = outputCustomizations,
                    onSetAuxSource = viewModel::setAuxOutputSource,
                    onCustomizeOutput = viewModel::customizeOutput
                )

                PanelTab.CUSTOMIZE -> CustomizeButtonsScreen(
                    connectionState = switcherState.connectionState,
                    buttons = allButtons,
                    onMoveButton = viewModel::moveButtonOrder,
                    onUpdateButton = viewModel::updateButtonCustomization,
                    onResetDefaults = viewModel::resetAllButtonCustomizations
                )

                PanelTab.DEVICES -> DevicesScreen(
                    switcherState = switcherState,
                    discoveredDevices = discoveredDevices,
                    savedDevices = savedDevices,
                    demoDevices = viewModel.demoDevices,
                    isScanning = isScanning,
                    scanError = scanError,
                    onRefreshScan = viewModel::startWifiScan,
                    onConnectDevice = viewModel::connectToDevice,
                    onConnectManualIp = viewModel::connectByIp,
                    onDisconnect = viewModel::disconnect
                )
            }
        }
    }
}
