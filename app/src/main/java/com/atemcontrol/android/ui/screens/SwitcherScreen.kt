package com.atemcontrol.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import com.atemcontrol.android.atem.AtemSwitcherState
import com.atemcontrol.android.atem.ConnectionState
import com.atemcontrol.android.atem.TransitionStyle
import com.atemcontrol.android.data.OutputCustomization
import com.atemcontrol.android.data.SwitcherButtonItem
import com.atemcontrol.android.ui.components.AtemActionButton
import com.atemcontrol.android.ui.components.AtemSourceButton
import com.atemcontrol.android.ui.components.BusType
import com.atemcontrol.android.ui.theme.AtemColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwitcherScreen(
    state: AtemSwitcherState,
    buttons: List<SwitcherButtonItem>,
    outputCustomizations: Map<Int, OutputCustomization>,
    onSelectMe: (Int) -> Unit,
    onProgramSelect: (Int) -> Unit,
    onPreviewSelect: (Int) -> Unit,
    onCut: () -> Unit,
    onAuto: () -> Unit,
    onFadeToBlack: () -> Unit,
    onTransitionPosition: (Int) -> Unit,
    onTransitionStyle: (TransitionStyle) -> Unit,
    onToggleNextTransition: (Int) -> Unit,
    onToggleUpstreamKey: (Int) -> Unit,
    onToggleDskOnAir: (Int) -> Unit,
    onAutoDsk: (Int) -> Unit,
    onToggleDskTie: (Int) -> Unit,
    onSetAuxSource: (Int, Int) -> Unit,
    onGoToDevices: () -> Unit
) {
    if (state.connectionState != ConnectionState.CONNECTED) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Not Connected to an ATEM Switcher",
                    color = AtemColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Connect via Wi-Fi discovery, IP address, or try the built-in ATEM Simulator.",
                    color = AtemColors.TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))
                AtemActionButton(
                    label = "Open Devices",
                    isActive = true,
                    activeColor = AtemColors.CyanAccent,
                    onClick = onGoToDevices
                )
            }
        }
        return
    }

    val activeMe = state.activeMe

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // M/E Selector + Pinned Quick Outputs Bar
        if (state.topology.mixEffects > 1 || state.auxOutputs.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.topology.mixEffects > 1) {
                    for (meIdx in 0 until state.topology.mixEffects) {
                        val selected = state.activeMeIndex == meIdx
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectMe(meIdx) },
                            label = {
                                Text(
                                    text = "M/E ${meIdx + 1}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AtemColors.Amber,
                                selectedLabelColor = Color.Black,
                                containerColor = AtemColors.Card,
                                labelColor = AtemColors.TextPrimary
                            )
                        )
                    }
                }

                // Quick Aux Output selectors (pinned outputs)
                val pinnedAux = state.auxOutputs.values
                    .sortedBy { it.auxIndex }
                    .filter { outputCustomizations[it.auxIndex]?.pinnedToQuickBar ?: true }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(pinnedAux, key = { it.auxIndex }) { aux ->
                        QuickOutputPill(
                            auxIndex = aux.auxIndex,
                            customName = outputCustomizations[aux.auxIndex]?.customName,
                            currentSourceId = aux.sourceInputId,
                            state = state,
                            onSelectSource = { srcId -> onSetAuxSource(aux.auxIndex, srcId) }
                        )
                    }
                }
            }
        }

        // PROGRAM BUS
        BusSection(
            title = "PROGRAM",
            accentColor = AtemColors.ProgramRedBright,
            buttons = buttons,
            activeInputId = activeMe.programInput,
            busType = BusType.PROGRAM,
            onSelect = onProgramSelect
        )

        // PREVIEW BUS
        BusSection(
            title = "PREVIEW",
            accentColor = AtemColors.PreviewGreenBright,
            buttons = buttons,
            activeInputId = activeMe.previewInput,
            busType = BusType.PREVIEW,
            onSelect = onPreviewSelect
        )

        // TRANSITION & KEYERS PANEL
        Card(
            colors = CardDefaults.cardColors(containerColor = AtemColors.Surface),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AtemColors.ButtonBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Next Transition & Transition Style
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "NEXT TRANSITION",
                            color = AtemColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val nextSel = activeMe.nextTransitionSelection
                            AtemActionButton(
                                label = "BKGD",
                                isActive = (nextSel and 0x01) != 0,
                                activeColor = AtemColors.Amber,
                                onClick = { onToggleNextTransition(0x01) }
                            )
                            AtemActionButton(
                                label = "KEY 1",
                                isActive = (nextSel and 0x02) != 0,
                                activeColor = AtemColors.Amber,
                                onClick = { onToggleNextTransition(0x02) }
                            )
                            AtemActionButton(
                                label = "ON AIR",
                                isActive = activeMe.upstreamKeyersOnAir[0] == true,
                                activeColor = AtemColors.ProgramRed,
                                onClick = { onToggleUpstreamKey(0) }
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TRANSITION STYLE",
                            color = AtemColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TransitionStyle.entries.forEach { style ->
                                AtemActionButton(
                                    label = style.label,
                                    isActive = activeMe.transitionStyle == style,
                                    activeColor = AtemColors.Amber,
                                    onClick = { onTransitionStyle(style) }
                                )
                            }
                        }
                    }
                }

                // T-Bar Slider + CUT / AUTO / FTB
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AtemActionButton(
                        label = "CUT",
                        isActive = false,
                        idleColor = AtemColors.Bezel,
                        onClick = onCut,
                        modifier = Modifier.weight(1f)
                    )
                    AtemActionButton(
                        label = if (activeMe.inTransition) "AUTO •" else "AUTO",
                        isActive = activeMe.inTransition,
                        activeColor = AtemColors.ProgramRed,
                        idleColor = AtemColors.Bezel,
                        onClick = onAuto,
                        modifier = Modifier.weight(1f)
                    )
                    AtemActionButton(
                        label = if (activeMe.fadeToBlackActive) "FTB ON" else "FTB",
                        isActive = activeMe.fadeToBlackActive,
                        activeColor = AtemColors.ProgramRed,
                        idleColor = AtemColors.Bezel,
                        onClick = onFadeToBlack,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                // Manual T-Bar
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "T-BAR",
                            color = AtemColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${(activeMe.transitionPosition / 100)}%",
                            color = AtemColors.Amber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = activeMe.transitionPosition.toFloat(),
                        onValueChange = { onTransitionPosition(it.toInt()) },
                        valueRange = 0f..10000f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = AtemColors.ProgramRedBright,
                            inactiveTrackColor = AtemColors.Bezel
                        )
                    )
                }
            }
        }

        // DOWNSTREAM KEYERS (DSK 1..N)
        if (state.downstreamKeyers.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AtemColors.Surface),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AtemColors.ButtonBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "DOWNSTREAM KEYERS",
                        color = AtemColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.downstreamKeyers.values.sortedBy { it.index }.forEach { dsk ->
                            Surface(
                                color = AtemColors.Card,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, AtemColors.ButtonBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "DSK ${dsk.index + 1}",
                                        color = AtemColors.TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AtemActionButton(
                                            label = "TIE",
                                            isActive = dsk.tie,
                                            activeColor = AtemColors.Amber,
                                            onClick = { onToggleDskTie(dsk.index) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        AtemActionButton(
                                            label = "ON AIR",
                                            isActive = dsk.onAir,
                                            activeColor = AtemColors.ProgramRed,
                                            onClick = { onToggleDskOnAir(dsk.index) },
                                            modifier = Modifier.weight(1.3f)
                                        )
                                        AtemActionButton(
                                            label = "AUTO",
                                            isActive = false,
                                            onClick = { onAutoDsk(dsk.index) },
                                            modifier = Modifier.weight(1.1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusSection(
    title: String,
    accentColor: Color,
    buttons: List<SwitcherButtonItem>,
    activeInputId: Int,
    busType: BusType,
    onSelect: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AtemColors.Surface),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AtemColors.ButtonBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(10.dp)
                        .background(accentColor, RoundedCornerShape(5.dp))
                )
                Text(
                    text = title,
                    color = accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                buttons.forEach { item ->
                    AtemSourceButton(
                        item = item,
                        isActive = item.input.id == activeInputId,
                        busType = busType,
                        onClick = { onSelect(item.input.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickOutputPill(
    auxIndex: Int,
    customName: String?,
    currentSourceId: Int,
    state: AtemSwitcherState,
    onSelectSource: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val outLabel = customName ?: "OUT ${auxIndex + 1}"
    val srcLabel = state.inputs[currentSourceId]?.shortName ?: currentSourceId.toString()

    Box {
        Surface(
            onClick = { expanded = true },
            color = AtemColors.Card,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, AtemColors.ButtonBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = outLabel,
                    color = AtemColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "→ $srcLabel",
                    color = AtemColors.CyanAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = AtemColors.Card
        ) {
            state.inputs.values.sortedBy { it.id }.forEach { input ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${input.shortName} • ${input.longName}",
                            color = if (input.id == currentSourceId) AtemColors.CyanAccent else AtemColors.TextPrimary,
                            fontWeight = if (input.id == currentSourceId) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelectSource(input.id)
                        expanded = false
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
