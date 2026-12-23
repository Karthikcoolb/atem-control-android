package com.atemcontrol.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atemcontrol.android.atem.AtemDeviceInfo
import com.atemcontrol.android.atem.AtemSwitcherState
import com.atemcontrol.android.atem.ConnectionState
import com.atemcontrol.android.ui.theme.AtemColors

@Composable
fun DevicesScreen(
    switcherState: AtemSwitcherState,
    discoveredDevices: List<AtemDeviceInfo>,
    savedDevices: List<AtemDeviceInfo>,
    demoDevices: List<AtemDeviceInfo>,
    isScanning: Boolean,
    scanError: String?,
    onRefreshScan: () -> Unit,
    onConnectDevice: (AtemDeviceInfo) -> Unit,
    onConnectManualIp: (String, String) -> Unit,
    onDisconnect: () -> Unit
) {
    var manualIp by remember { mutableStateOf("") }
    var manualLabel by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (switcherState.connectionState == ConnectionState.ERROR && switcherState.errorMessage != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AtemColors.ProgramRed.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, AtemColors.ProgramRedBright)
                ) {
                    Text(
                        text = switcherState.errorMessage,
                        color = Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Wi-Fi Discovery Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = null,
                        tint = AtemColors.CyanAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Wi-Fi ATEM Discovery",
                            color = AtemColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Scanning _blackmagic._tcp. on local Wi-Fi",
                            color = AtemColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = AtemColors.CyanAccent
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    IconButton(onClick = onRefreshScan) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Rescan Wi-Fi",
                            tint = AtemColors.TextPrimary
                        )
                    }
                }
            }
        }

        if (scanError != null) {
            item {
                Text(
                    text = scanError,
                    color = AtemColors.Amber,
                    fontSize = 12.sp
                )
            }
        }

        if (discoveredDevices.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AtemColors.ButtonBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (isScanning) {
                                "Looking for ATEM switchers on your Wi-Fi network..."
                            } else {
                                "No ATEM switchers found via mDNS yet."
                            },
                            color = AtemColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Ensure your Android device and ATEM switcher are on the same Wi-Fi/LAN subnet, or enter the ATEM IP address below.",
                            color = AtemColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(discoveredDevices, key = { it.id }) { device ->
                DeviceCard(
                    device = device,
                    isConnected = switcherState.connectedDevice?.hostAddress == device.hostAddress &&
                        switcherState.connectionState == ConnectionState.CONNECTED,
                    isConnecting = switcherState.connectedDevice?.hostAddress == device.hostAddress &&
                        switcherState.connectionState == ConnectionState.CONNECTING,
                    onConnect = { onConnectDevice(device) },
                    onDisconnect = onDisconnect
                )
            }
        }

        // Manual IP Connection
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AtemColors.ButtonBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Router,
                            contentDescription = null,
                            tint = AtemColors.Amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Connect by IP Address (UDP 9910)",
                            color = AtemColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = manualIp,
                        onValueChange = { manualIp = it },
                        label = { Text("ATEM IP Address (e.g. 192.168.1.240)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AtemColors.CyanAccent,
                            unfocusedBorderColor = AtemColors.ButtonBorder,
                            focusedTextColor = AtemColors.TextPrimary,
                            unfocusedTextColor = AtemColors.TextPrimary
                        )
                    )
                    OutlinedTextField(
                        value = manualLabel,
                        onValueChange = { manualLabel = it },
                        label = { Text("Optional Name (e.g. Studio A ATEM)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AtemColors.CyanAccent,
                            unfocusedBorderColor = AtemColors.ButtonBorder,
                            focusedTextColor = AtemColors.TextPrimary,
                            unfocusedTextColor = AtemColors.TextPrimary
                        )
                    )
                    Button(
                        onClick = { onConnectManualIp(manualIp, manualLabel) },
                        enabled = manualIp.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AtemColors.CyanAccent)
                    ) {
                        Text("Connect to ATEM", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Saved Devices
        if (savedDevices.isNotEmpty()) {
            item {
                Text(
                    text = "Recent ATEM Switchers",
                    color = AtemColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(savedDevices, key = { "saved-${it.hostAddress}" }) { device ->
                DeviceCard(
                    device = device,
                    isConnected = switcherState.connectedDevice?.hostAddress == device.hostAddress &&
                        switcherState.connectionState == ConnectionState.CONNECTED,
                    isConnecting = switcherState.connectedDevice?.hostAddress == device.hostAddress &&
                        switcherState.connectionState == ConnectionState.CONNECTING,
                    onConnect = { onConnectDevice(device) },
                    onDisconnect = onDisconnect
                )
            }
        }

        // Built-in Demo / Simulator ATEM Switchers
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Science,
                    contentDescription = null,
                    tint = AtemColors.PreviewGreenBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Built-in ATEM Simulator (Test Without Hardware)",
                    color = AtemColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        items(demoDevices, key = { it.id }) { device ->
            DeviceCard(
                device = device,
                isConnected = switcherState.connectedDevice?.id == device.id &&
                    switcherState.connectionState == ConnectionState.CONNECTED,
                isConnecting = false,
                onConnect = { onConnectDevice(device) },
                onDisconnect = onDisconnect
            )
        }
    }
}

@Composable
private fun DeviceCard(
    device: AtemDeviceInfo,
    isConnected: Boolean,
    isConnecting: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (isConnected) 1.5.dp else 1.dp,
            color = if (isConnected) AtemColors.PreviewGreenBright else AtemColors.ButtonBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.CastConnected,
                    contentDescription = null,
                    tint = if (isConnected) AtemColors.PreviewGreenBright else AtemColors.TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = device.name,
                        color = AtemColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${device.hostAddress}:${device.port} • ${device.modelName}",
                        color = AtemColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            if (isConnected) {
                OutlinedButton(
                    onClick = onDisconnect,
                    border = BorderStroke(1.dp, AtemColors.ProgramRedBright)
                ) {
                    Text("Disconnect", color = AtemColors.ProgramRedBright, fontSize = 12.sp)
                }
            } else {
                Button(
                    onClick = onConnect,
                    enabled = !isConnecting,
                    colors = ButtonDefaults.buttonColors(containerColor = AtemColors.Bezel)
                ) {
                    Text(
                        text = if (isConnecting) "Connecting..." else "Connect",
                        color = AtemColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
