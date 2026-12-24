package com.atemcontrol.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atemcontrol.android.atem.AtemSwitcherState
import com.atemcontrol.android.atem.ConnectionState
import com.atemcontrol.android.atem.MediaPlayerSourceType
import com.atemcontrol.android.atem.TransitionStyle
import com.atemcontrol.android.data.AppSettings
import com.atemcontrol.android.data.OutputCustomization
import com.atemcontrol.android.data.SwitcherButtonItem
import com.atemcontrol.android.ui.components.AtemActionButton
import com.atemcontrol.android.ui.components.AtemHardwareTBar
import com.atemcontrol.android.ui.components.AtemSourceButton
import com.atemcontrol.android.ui.components.BusType
import com.atemcontrol.android.ui.theme.AtemColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwitcherScreen(
    state: AtemSwitcherState,
    buttons: List<SwitcherButtonItem>,
    outputCustomizations: Map<Int, OutputCustomization>,
    appSettings: AppSettings,
    onToggleBusLayout: () -> Unit,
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
    onLongPressButton: () -> Unit,
    onOpenMedia: () -> Unit,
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
                    hapticsEnabled = appSettings.hapticsEnabled,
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
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick Status Strip: M/E, Pinned Outputs, Media Players, and Bus Layout Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                fontSize = 11.sp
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

            val pinnedAux = state.auxOutputs.values
                .sortedBy { it.auxIndex }
                .filter { outputCustomizations[it.auxIndex]?.pinnedToQuickBar ?: true }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(pinnedAux, key = { "aux-${it.auxIndex}" }) { aux ->
                    QuickOutputPill(
                        auxIndex = aux.auxIndex,
                        customName = outputCustomizations[aux.auxIndex]?.customName,
                        currentSourceId = aux.sourceInputId,
                        state = state,
                        onSelectSource = { srcId -> onSetAuxSource(aux.auxIndex, srcId) }
                    )
                }

                items(state.mediaPlayers.values.sortedBy { it.index }, key = { "mp-${it.index}" }) { mp ->
                    val slotLabel = if (mp.sourceType == MediaPlayerSourceType.STILL) {
                        state.mediaPoolStills[mp.stillIndex]?.fileName ?: "Still ${mp.stillIndex + 1}"
                    } else {
                        state.mediaPoolClips[mp.clipIndex]?.fileName ?: "Clip ${mp.clipIndex + 1}"
                    }
                    Surface(
                        color = AtemColors.Card,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AtemColors.ButtonBorder),
                        modifier = Modifier.clickable(onClick = onOpenMedia)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = AtemColors.Amber,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "MP${mp.index + 1}: $slotLabel",
                                color = AtemColors.TextPrimary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onToggleBusLayout,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (appSettings.compactHorizontalBus) {
                        Icons.Default.ViewModule
                    } else {
                        Icons.Default.ViewAgenda
                    },
                    contentDescription = "Toggle Bus Layout",
                    tint = AtemColors.CyanAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // PROGRAM BUS
        BusSection(
            title = "PROGRAM",
            accentColor = AtemColors.ProgramRedBright,
            buttons = buttons,
            activeInputId = activeMe.programInput,
            busType = BusType.PROGRAM,
            compactHorizontal = appSettings.compactHorizontalBus,
            hapticsEnabled = appSettings.hapticsEnabled,
            onSelect = onProgramSelect,
            onLongPress = onLongPressButton
        )

        // PREVIEW BUS
        BusSection(
            title = "PREVIEW",
            accentColor = AtemColors.PreviewGreenBright,
            buttons = buttons,
            activeInputId = activeMe.previewInput,
            busType = BusType.PREVIEW,
            compactHorizontal = appSettings.compactHorizontalBus,
            hapticsEnabled = appSettings.hapticsEnabled,
            onSelect = onPreviewSelect,
            onLongPress = onLongPressButton
        )

        // TRANSITION & HARDWARE T-BAR DECK
        Card(
            colors = CardDefaults.cardColors(containerColor = AtemColors.Surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AtemColors.ButtonBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Side: Next Transition, Styles, CUT / AUTO / FTB
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "NEXT TRANSITION",
                        color = AtemColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val nextSel = activeMe.nextTransitionSelection
                        AtemActionButton(
                            label = "BKGD",
                            isActive = (nextSel and 0x01) != 0,
                            activeColor = AtemColors.Amber,
                            hapticsEnabled = appSettings.hapticsEnabled,
                            onClick = { onToggleNextTransition(0x01) },
                            modifier = Modifier.weight(1f)
                        )
                        AtemActionButton(
                            label = "KEY 1",
                            isActive = (nextSel and 0x02) != 0,
                            activeColor = AtemColors.Amber,
                            hapticsEnabled = appSettings.hapticsEnabled,
                            onClick = { onToggleNextTransition(0x02) },
                            modifier = Modifier.weight(1f)
                        )
                        AtemActionButton(
                            label = "KEY AIR",
                            isActive = activeMe.upstreamKeyersOnAir[0] == true,
                            activeColor = AtemColors.ProgramRed,
                            hapticsEnabled = appSettings.hapticsEnabled,
                            onClick = { onToggleUpstreamKey(0) },
                            modifier = Modifier.weight(1.1f)
                        )
                    }

                    Text(
                        text = "TRANSITION STYLE",
                        color = AtemColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TransitionStyle.entries.forEach { style ->
                            AtemActionButton(
                                label = style.label,
                                isActive = activeMe.transitionStyle == style,
                                activeColor = AtemColors.Amber,
                                hapticsEnabled = appSettings.hapticsEnabled,
                                onClick = { onTransitionStyle(style) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AtemActionButton(
                            label = "CUT",
                            isActive = false,
                            idleColor = AtemColors.Bezel,
                            hapticsEnabled = appSettings.hapticsEnabled,
                            onClick = onCut,
                            modifier = Modifier.weight(1f)
                        )
                        AtemActionButton(
                            label = if (activeMe.inTransition) "AUTO •" else "AUTO",
                            isActive = activeMe.inTransition,
                            activeColor = AtemColors.ProgramRed,
                            idleColor = AtemColors.Bezel,
                            hapticsEnabled = appSettings.hapticsEnabled,
                            onClick = onAuto,
                            modifier = Modifier.weight(1f)
                        )
                        AtemActionButton(
                            label = if (activeMe.fadeToBlackActive) "FTB ON" else "FTB",
                            isActive = activeMe.fadeToBlackActive,
                            activeColor = AtemColors.ProgramRed,
                            idleColor = AtemColors.Bezel,
                            hapticsEnabled = appSettings.hapticsEnabled,
                            onClick = onFadeToBlack,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }

                // Right Side: Real Haptic Hardware T-Bar Fader
                AtemHardwareTBar(
                    position = activeMe.transitionPosition,
                    hapticsEnabled = appSettings.hapticsEnabled,
                    onPositionChange = onTransitionPosition
                )
            }
        }

        // DOWNSTREAM KEYERS (DSK 1..N)
        if (state.downstreamKeyers.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AtemColors.Surface),
                shape = RoundedCornerShape(12.dp),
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
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    state.downstreamKeyers.values.sortedBy { it.index }.forEach { dsk ->
                        Surface(
                            color = AtemColors.Card,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, AtemColors.ButtonBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "DSK ${dsk.index + 1}",
                                    color = AtemColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(52.dp)
                                )
                                AtemActionButton(
                                    label = "TIE",
                                    isActive = dsk.tie,
                                    activeColor = AtemColors.Amber,
                                    hapticsEnabled = appSettings.hapticsEnabled,
                                    onClick = { onToggleDskTie(dsk.index) },
                                    modifier = Modifier.weight(1f)
                                )
                                AtemActionButton(
                                    label = "ON AIR",
                                    isActive = dsk.onAir,
                                    activeColor = AtemColors.ProgramRed,
                                    hapticsEnabled = appSettings.hapticsEnabled,
                                    onClick = { onToggleDskOnAir(dsk.index) },
                                    modifier = Modifier.weight(1.3f)
                                )
                                AtemActionButton(
                                    label = "AUTO",
                                    isActive = dsk.isAutoTransitioning,
                                    activeColor = AtemColors.Amber,
                                    hapticsEnabled = appSettings.hapticsEnabled,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusSection(
    title: String,
    accentColor: Color,
    buttons: List<SwitcherButtonItem>,
    activeInputId: Int,
    busType: BusType,
    compactHorizontal: Boolean,
    hapticsEnabled: Boolean,
    onSelect: (Int) -> Unit,
    onLongPress: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AtemColors.Surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AtemColors.ButtonBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(8.dp)
                            .background(accentColor, RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = title,
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = "Hold any button to customize",
                    color = AtemColors.TextMuted,
                    fontSize = 10.sp
                )
            }

            if (compactHorizontal) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(buttons, key = { "${busType.name}-${it.input.id}" }) { item ->
                        AtemSourceButton(
                            item = item,
                            isActive = item.input.id == activeInputId,
                            busType = busType,
                            hapticsEnabled = hapticsEnabled,
                            onClick = { onSelect(item.input.id) },
                            onLongClick = onLongPress
                        )
                    }
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    buttons.forEach { item ->
                        AtemSourceButton(
                            item = item,
                            isActive = item.input.id == activeInputId,
                            busType = busType,
                            hapticsEnabled = hapticsEnabled,
                            onClick = { onSelect(item.input.id) },
                            onLongClick = onLongPress
                        )
                    }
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
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                    fontSize = 11.sp,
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
