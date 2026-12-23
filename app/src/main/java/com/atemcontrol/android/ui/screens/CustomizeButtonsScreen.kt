package com.atemcontrol.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atemcontrol.android.atem.ConnectionState
import com.atemcontrol.android.data.SwitcherButtonItem
import com.atemcontrol.android.ui.theme.AtemColors

private val ACCENT_PALETTE = listOf<Long?>(
    null,
    0xFF3B82F6, // Blue
    0xFF06B6D4, // Cyan
    0xFFF59E0B, // Amber
    0xFFA855F7, // Purple
    0xFF14B8A6  // Teal
)

@Composable
fun CustomizeButtonsScreen(
    connectionState: ConnectionState,
    buttons: List<SwitcherButtonItem>,
    onMoveButton: (Int, Int) -> Unit,
    onUpdateButton: (
        inputId: Int,
        displayNumber: String,
        shortLabel: String,
        longLabel: String,
        visible: Boolean,
        accentColorHex: Long?,
        syncToAtemHardware: Boolean
    ) -> Unit,
    onResetDefaults: () -> Unit
) {
    var editingButton by remember { mutableStateOf<SwitcherButtonItem?>(null) }

    if (connectionState != ConnectionState.CONNECTED) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Connect to an ATEM switcher to customize buttons and input labels.",
                color = AtemColors.TextSecondary,
                fontSize = 14.sp
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize Switcher Buttons",
                        color = AtemColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Reorder, rename, color-code, or hide buttons on Program & Preview.",
                        color = AtemColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = onResetDefaults,
                    border = BorderStroke(1.dp, AtemColors.ButtonBorder)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = AtemColors.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", color = AtemColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }

        itemsIndexed(buttons, key = { _, item -> item.input.id }) { index, item ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (item.visible) AtemColors.Card else AtemColors.Surface
                ),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (item.accentColorHex != null) Color(item.accentColorHex) else AtemColors.ButtonBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    item.accentColorHex?.let { Color(it).copy(alpha = 0.25f) }
                                        ?: AtemColors.Bezel
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.buttonNumber,
                                color = AtemColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${item.shortLabel} • ${item.longLabel}",
                                color = if (item.visible) AtemColors.TextPrimary else AtemColors.TextMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Input ID ${item.input.id} (${item.input.externalPortType.label})",
                                color = AtemColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onMoveButton(item.input.id, -1) },
                            enabled = index > 0
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "Move Up",
                                tint = if (index > 0) AtemColors.TextPrimary else AtemColors.TextMuted
                            )
                        }
                        IconButton(
                            onClick = { onMoveButton(item.input.id, 1) },
                            enabled = index < buttons.lastIndex
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = "Move Down",
                                tint = if (index < buttons.lastIndex) AtemColors.TextPrimary else AtemColors.TextMuted
                            )
                        }
                        IconButton(
                            onClick = {
                                onUpdateButton(
                                    item.input.id,
                                    item.buttonNumber,
                                    item.shortLabel,
                                    item.longLabel,
                                    !item.visible,
                                    item.accentColorHex,
                                    false
                                )
                            }
                        ) {
                            Icon(
                                imageVector = if (item.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle Visibility",
                                tint = if (item.visible) AtemColors.CyanAccent else AtemColors.TextMuted
                            )
                        }
                        IconButton(onClick = { editingButton = item }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Button",
                                tint = AtemColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    editingButton?.let { btn ->
        var num by remember(btn.input.id) { mutableStateOf(btn.buttonNumber) }
        var shortName by remember(btn.input.id) { mutableStateOf(btn.shortLabel) }
        var longName by remember(btn.input.id) { mutableStateOf(btn.longLabel) }
        var visible by remember(btn.input.id) { mutableStateOf(btn.visible) }
        var accent by remember(btn.input.id) { mutableStateOf(btn.accentColorHex) }
        var syncHardware by remember(btn.input.id) { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { editingButton = null },
            containerColor = AtemColors.Card,
            title = {
                Text(
                    text = "Edit Button (Input ${btn.input.id})",
                    color = AtemColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = num,
                        onValueChange = { num = it.take(4) },
                        label = { Text("Button Number / Badge (max 4)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = shortName,
                        onValueChange = { shortName = it.take(4) },
                        label = { Text("Short Label (max 4 chars)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = longName,
                        onValueChange = { longName = it.take(20) },
                        label = { Text("Long Name (max 20 chars)") },
                        singleLine = true
                    )
                    Text(
                        text = "Button Accent Color",
                        color = AtemColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ACCENT_PALETTE.forEach { hex ->
                            val selected = accent == hex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(hex?.let { Color(it) } ?: AtemColors.Bezel)
                                    .clickable { accent = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = visible, onCheckedChange = { visible = it })
                        Text("Show on Program / Preview bus", color = AtemColors.TextPrimary, fontSize = 13.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = syncHardware, onCheckedChange = { syncHardware = it })
                        Text("Sync label to ATEM hardware", color = AtemColors.TextPrimary, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateButton(
                            btn.input.id,
                            num,
                            shortName,
                            longName,
                            visible,
                            accent,
                            syncHardware
                        )
                        editingButton = null
                    }
                ) {
                    Text("Save", color = AtemColors.CyanAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingButton = null }) {
                    Text("Cancel", color = AtemColors.TextSecondary)
                }
            }
        )
    }
}
