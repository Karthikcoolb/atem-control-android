package com.atemcontrol.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atemcontrol.android.atem.AtemSwitcherState
import com.atemcontrol.android.atem.ConnectionState
import com.atemcontrol.android.ui.theme.AtemColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    switcherState: AtemSwitcherState,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = AtemColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AtemColors.Surface,
                    titleContentColor = AtemColors.TextPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AtemColors.TextPrimary
                        )
                    }
                },
                title = {
                    Text("About", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AtemColors.ButtonBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ATEM Control for Android",
                            color = AtemColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Version 1.1.0",
                            color = AtemColors.CyanAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Developed by Karthik (@Karthikcoolb)",
                            color = AtemColors.Amber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Networked broadcast switcher control panel supporting Blackmagic Design ATEM Mini, Mini Pro, Mini Extreme, Television Studio, and Constellation switchers over Wi-Fi (mDNS _blackmagic._tcp. & UDP port 9910).",
                            color = AtemColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AtemColors.ButtonBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Connected Switcher Diagnostics",
                            color = AtemColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (switcherState.connectionState == ConnectionState.CONNECTED) {
                            DiagRow("Model", switcherState.productName)
                            DiagRow("IP Address", switcherState.connectedDevice?.hostAddress ?: "-")
                            DiagRow("Protocol", "v${switcherState.protocolMajor}.${switcherState.protocolMinor}")
                            DiagRow("M/E Buses", switcherState.topology.mixEffects.toString())
                            DiagRow("Inputs", switcherState.inputs.size.toString())
                            DiagRow("Aux / Outputs", switcherState.auxOutputs.size.toString())
                            DiagRow("DSK Keyers", switcherState.downstreamKeyers.size.toString())
                            DiagRow("Media Players", switcherState.topology.mediaPlayers.toString())
                        } else {
                            Text(
                                text = "Not currently connected to an ATEM switcher.",
                                color = AtemColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = AtemColors.TextSecondary, fontSize = 13.sp)
        Text(text = value, color = AtemColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
