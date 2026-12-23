package com.atemcontrol.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.atemcontrol.android.atem.AtemSwitcherState
import com.atemcontrol.android.atem.ConnectionState
import com.atemcontrol.android.data.OutputCustomization
import com.atemcontrol.android.ui.theme.AtemColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OutputsScreen(
    state: AtemSwitcherState,
    outputCustomizations: Map<Int, OutputCustomization>,
    onSetAuxSource: (Int, Int) -> Unit,
    onCustomizeOutput: (Int, String, Boolean) -> Unit
) {
    var editingAuxIndex by remember { mutableStateOf<Int?>(null) }

    if (state.connectionState != ConnectionState.CONNECTED) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Connect to an ATEM switcher to route and customize outputs.",
                color = AtemColors.TextSecondary,
                fontSize = 14.sp
            )
        }
        return
    }

    val auxList = state.auxOutputs.values.sortedBy { it.auxIndex }
    val allSources = state.inputs.values.sortedBy { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Output / Aux Routing",
                color = AtemColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Route any source to HDMI/SDI Aux outputs and customize output names.",
                color = AtemColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        if (auxList.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
                    border = BorderStroke(1.dp, AtemColors.ButtonBorder)
                ) {
                    Text(
                        text = "This ATEM model reported 0 Aux / Output buses.",
                        color = AtemColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(auxList, key = { it.auxIndex }) { aux ->
                val custom = outputCustomizations[aux.auxIndex]
                val displayName = custom?.customName ?: "Output ${aux.auxIndex + 1} (Aux ${aux.auxIndex + 1})"
                val currentSource = state.inputs[aux.sourceInputId]
                val isPinned = custom?.pinnedToQuickBar ?: true

                Card(
                    colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AtemColors.ButtonBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    color = AtemColors.TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Routed: ${currentSource?.longName ?: "Input ${aux.sourceInputId}"} (${currentSource?.shortName ?: aux.sourceInputId})",
                                    color = AtemColors.CyanAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isPinned) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = "Pinned to Switcher",
                                        tint = AtemColors.Amber,
                                        modifier = Modifier.padding(end = 4.dp)
                                    )
                                }
                                IconButton(onClick = { editingAuxIndex = aux.auxIndex }) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Customize Output",
                                        tint = AtemColors.TextPrimary
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allSources.forEach { src ->
                                val selected = src.id == aux.sourceInputId
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetAuxSource(aux.auxIndex, src.id) },
                                    label = {
                                        Text(
                                            text = src.shortName,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AtemColors.CyanAccent,
                                        selectedLabelColor = Color.Black,
                                        containerColor = AtemColors.Bezel,
                                        labelColor = AtemColors.TextPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingAuxIndex?.let { auxIdx ->
        val existing = outputCustomizations[auxIdx]
        var name by remember(auxIdx) { mutableStateOf(existing?.customName ?: "") }
        var pinned by remember(auxIdx) { mutableStateOf(existing?.pinnedToQuickBar ?: true) }

        AlertDialog(
            onDismissRequest = { editingAuxIndex = null },
            containerColor = AtemColors.Card,
            title = {
                Text(
                    text = "Customize Output ${auxIdx + 1}",
                    color = AtemColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Custom Output Label (e.g. Stage, Stream)") },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                        Text("Pin to Switcher Quick Bar", color = AtemColors.TextPrimary, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCustomizeOutput(auxIdx, name, pinned)
                        editingAuxIndex = null
                    }
                ) {
                    Text("Save", color = AtemColors.CyanAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingAuxIndex = null }) {
                    Text("Cancel", color = AtemColors.TextSecondary)
                }
            }
        )
    }
}
