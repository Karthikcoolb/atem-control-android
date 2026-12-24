package com.atemcontrol.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.atemcontrol.android.atem.MediaPlayerSourceType
import com.atemcontrol.android.ui.components.AtemActionButton
import com.atemcontrol.android.ui.theme.AtemColors

@Composable
fun MediaPlayersScreen(
    state: AtemSwitcherState,
    hapticsEnabled: Boolean,
    onSelectMediaPlayerSource: (mpIndex: Int, type: MediaPlayerSourceType, slotIndex: Int) -> Unit,
    onPutOnProgram: (inputId: Int) -> Unit,
    onPutOnPreview: (inputId: Int) -> Unit
) {
    if (state.connectionState != ConnectionState.CONNECTED) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Connect to an ATEM switcher to view and control Media Players.",
                color = AtemColors.TextSecondary,
                fontSize = 14.sp
            )
        }
        return
    }

    var selectedMp by remember { mutableIntStateOf(0) }
    var selectedBank by remember { mutableIntStateOf(0) } // 0 = Stills, 1 = Clips
    val mpCount = state.topology.mediaPlayers.coerceAtLeast(state.mediaPlayers.size).coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    tint = AtemColors.Amber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Media Players & Pool",
                        color = AtemColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Select a Media Player, load Stills or Clips, and send to Program or Preview.",
                        color = AtemColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Active Media Players summary cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (mpIdx in 0 until mpCount) {
                    val mp = state.mediaPlayers[mpIdx]
                    val isSelected = selectedMp == mpIdx
                    val activeType = mp?.sourceType ?: MediaPlayerSourceType.STILL
                    val activeSlot = if (activeType == MediaPlayerSourceType.STILL) {
                        mp?.stillIndex ?: 0
                    } else {
                        mp?.clipIndex ?: 0
                    }
                    val slotName = if (activeType == MediaPlayerSourceType.STILL) {
                        state.mediaPoolStills[activeSlot]?.fileName ?: "Still ${activeSlot + 1}"
                    } else {
                        state.mediaPoolClips[activeSlot]?.fileName ?: "Clip ${activeSlot + 1}"
                    }
                    val mpInputId = 3010 + mpIdx * 10

                    Card(
                        onClick = { selectedMp = mpIdx },
                        colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) AtemColors.Amber else AtemColors.ButtonBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Media Player ${mpIdx + 1}",
                                        color = if (isSelected) AtemColors.Amber else AtemColors.TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${activeType.label} ${activeSlot + 1} • $slotName",
                                        color = AtemColors.CyanAccent,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AtemActionButton(
                                    label = "TO PVW",
                                    isActive = state.activeMe.previewInput == mpInputId,
                                    activeColor = AtemColors.PreviewGreen,
                                    hapticsEnabled = hapticsEnabled,
                                    onClick = { onPutOnPreview(mpInputId) },
                                    modifier = Modifier.weight(1f)
                                )
                                AtemActionButton(
                                    label = "TO PGM",
                                    isActive = state.activeMe.programInput == mpInputId,
                                    activeColor = AtemColors.ProgramRed,
                                    hapticsEnabled = hapticsEnabled,
                                    onClick = { onPutOnProgram(mpInputId) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bank selector: Stills vs Clips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedBank == 0,
                    onClick = { selectedBank = 0 },
                    label = { Text("Stills (${state.mediaPoolStills.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AtemColors.CyanAccent,
                        selectedLabelColor = Color.Black
                    )
                )
                FilterChip(
                    selected = selectedBank == 1,
                    onClick = { selectedBank = 1 },
                    label = { Text("Clips (${state.mediaPoolClips.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AtemColors.CyanAccent,
                        selectedLabelColor = Color.Black
                    )
                )
            }
        }

        val itemsList = if (selectedBank == 0) {
            state.mediaPoolStills.values.sortedBy { it.index }
        } else {
            state.mediaPoolClips.values.sortedBy { it.index }
        }

        if (itemsList.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
                    border = BorderStroke(1.dp, AtemColors.ButtonBorder)
                ) {
                    Text(
                        text = if (selectedBank == 0) {
                            "No Stills reported by this ATEM yet. You can still load MP1/MP2 from the Switcher."
                        } else {
                            "No Clips available on this ATEM model."
                        },
                        color = AtemColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(itemsList, key = { "${selectedBank}-${it.index}" }) { item ->
                val activeMp = state.mediaPlayers[selectedMp]
                val targetType = if (selectedBank == 0) MediaPlayerSourceType.STILL else MediaPlayerSourceType.CLIP
                val isLoaded = activeMp?.sourceType == targetType &&
                    ((targetType == MediaPlayerSourceType.STILL && activeMp.stillIndex == item.index) ||
                        (targetType == MediaPlayerSourceType.CLIP && activeMp.clipIndex == item.index))

                Surface(
                    onClick = {
                        onSelectMediaPlayerSource(selectedMp, targetType, item.index)
                    },
                    color = AtemColors.Card,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        width = if (isLoaded) 1.5.dp else 1.dp,
                        color = if (isLoaded) AtemColors.Amber else AtemColors.ButtonBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (selectedBank == 0) Icons.Default.Image else Icons.Default.Movie,
                                contentDescription = null,
                                tint = if (isLoaded) AtemColors.Amber else AtemColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${item.index + 1}. ${item.fileName}",
                                    color = if (item.isUsed) AtemColors.TextPrimary else AtemColors.TextMuted,
                                    fontSize = 13.sp,
                                    fontWeight = if (isLoaded) FontWeight.Bold else FontWeight.Medium
                                )
                                if (isLoaded) {
                                    Text(
                                        text = "Loaded in MP${selectedMp + 1}",
                                        color = AtemColors.Amber,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isLoaded) "ACTIVE" else "LOAD → MP${selectedMp + 1}",
                            color = if (isLoaded) AtemColors.Amber else AtemColors.CyanAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
