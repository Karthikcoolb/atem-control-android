package com.atemcontrol.android.ui.screens

import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.atemcontrol.android.atem.AtemSwitcherState
import com.atemcontrol.android.atem.ConnectionState
import com.atemcontrol.android.data.AppSettings
import com.atemcontrol.android.data.SwitcherButtonItem
import com.atemcontrol.android.ui.components.AtemActionButton
import com.atemcontrol.android.ui.theme.AtemColors

@Composable
fun MultiviewScreen(
    state: AtemSwitcherState,
    buttons: List<SwitcherButtonItem>,
    appSettings: AppSettings,
    onUpdateStreamUrl: (String) -> Unit,
    onPreviewSelect: (Int) -> Unit,
    onProgramSelect: (Int) -> Unit,
    onCut: () -> Unit,
    onAuto: () -> Unit
) {
    var showStreamDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live Video Feed Card (OBS RTSP / HLS / HTTP over Wi-Fi)
        item {
            if (appSettings.multiviewStreamUrl.isNotBlank()) {
                LiveStreamMonitorCard(
                    streamUrl = appSettings.multiviewStreamUrl,
                    onEditUrl = { showStreamDialog = true }
                )
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AtemColors.Surface),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AtemColors.ButtonBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LiveTv,
                                contentDescription = null,
                                tint = AtemColors.CyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Live Video Feed (from OBS / Wi-Fi)",
                                color = AtemColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Since your ATEM USB-C feed goes to OBS, you can stream OBS (e.g. via MediaMTX / OBS RTSP or HLS) over the same Wi-Fi and watch the live video feed right here.",
                            color = AtemColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        Button(
                            onClick = { showStreamDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AtemColors.CyanAccent)
                        ) {
                            Text(
                                text = "Set OBS Stream URL (RTSP / HLS)",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 2. ATEM Multiview Tally Grid
        item {
            if (state.connectionState != ConnectionState.CONNECTED) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AtemColors.Card),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AtemColors.ButtonBorder)
                ) {
                    Text(
                        text = "Connect to an ATEM switcher on the Devices tab to see live Program/Preview tally windows.",
                        color = AtemColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val activeMe = state.activeMe
                val pvwInput = state.inputs[activeMe.previewInput]
                val pgmInput = state.inputs[activeMe.programInput]

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ATEM MULTIVIEW TALLY",
                            color = AtemColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Tap = Preview • Hold = Cut to Program",
                            color = AtemColors.TextMuted,
                            fontSize = 10.sp
                        )
                    }

                    // Big Preview & Program Windows
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MultiviewMonitorTile(
                            badge = "PREVIEW",
                            title = pvwInput?.longName ?: "Input ${activeMe.previewInput}",
                            shortName = pvwInput?.shortName ?: activeMe.previewInput.toString(),
                            borderColor = AtemColors.PreviewGreenBright,
                            badgeColor = AtemColors.PreviewGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MultiviewMonitorTile(
                            badge = if (activeMe.fadeToBlackActive) "FTB ON" else "PROGRAM",
                            title = pgmInput?.longName ?: "Input ${activeMe.programInput}",
                            shortName = pgmInput?.shortName ?: activeMe.programInput.toString(),
                            borderColor = AtemColors.ProgramRedBright,
                            badgeColor = AtemColors.ProgramRed,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Quick CUT / AUTO strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AtemActionButton(
                            label = "CUT",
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
                    }

                    // 2-Column Input Tally Windows
                    val rows = buttons.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { btn ->
                                    val isPgm = btn.input.id == activeMe.programInput
                                    val isPvw = btn.input.id == activeMe.previewInput
                                    MultiviewSourceTile(
                                        button = btn,
                                        isProgram = isPgm,
                                        isPreview = isPvw,
                                        hapticsEnabled = appSettings.hapticsEnabled,
                                        onTap = { onPreviewSelect(btn.input.id) },
                                        onLongPress = { onProgramSelect(btn.input.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStreamDialog) {
        var urlInput by remember { mutableStateOf(appSettings.multiviewStreamUrl) }
        AlertDialog(
            onDismissRequest = { showStreamDialog = false },
            containerColor = AtemColors.Card,
            title = {
                Text(
                    text = "OBS / Network Stream URL",
                    color = AtemColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter an RTSP, HLS (.m3u8), or HTTP stream URL from OBS / MediaMTX on the same Wi-Fi:",
                        color = AtemColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("rtsp://192.168.1.x:8554/obs") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Tip: Run MediaMTX on your OBS PC and stream OBS Output to rtsp://localhost:8554/obs, then enter your PC's Wi-Fi IP here.",
                        color = AtemColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateStreamUrl(urlInput.trim())
                        showStreamDialog = false
                    }
                ) {
                    Text("Save", color = AtemColors.CyanAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    if (appSettings.multiviewStreamUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onUpdateStreamUrl("")
                                showStreamDialog = false
                            }
                        ) {
                            Text("Clear", color = AtemColors.ProgramRedBright)
                        }
                    }
                    TextButton(onClick = { showStreamDialog = false }) {
                        Text("Cancel", color = AtemColors.TextSecondary)
                    }
                }
            }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun LiveStreamMonitorCard(
    streamUrl: String,
    onEditUrl: () -> Unit
) {
    val context = LocalContext.current
    var muted by remember { mutableStateOf(true) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(streamUrl, reloadKey) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(streamUrl))
            volume = if (muted) 0f else 1f
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                errorMsg = error.localizedMessage ?: "Stream connection failed"
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    errorMsg = null
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AtemColors.ButtonBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        view.player = exoPlayer
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (errorMsg != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Stream Offline / Unreachable",
                                color = AtemColors.ProgramRedBright,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = streamUrl,
                                color = AtemColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AtemColors.Surface)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = streamUrl,
                    color = AtemColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    IconButton(
                        onClick = {
                            muted = !muted
                            exoPlayer.volume = if (muted) 0f else 1f
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = "Mute/Unmute",
                            tint = AtemColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            errorMsg = null
                            reloadKey++
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reconnect Stream",
                            tint = AtemColors.CyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onEditUrl,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Stream URL",
                            tint = AtemColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiviewMonitorTile(
    badge: String,
    title: String,
    shortName: String,
    borderColor: Color,
    badgeColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.aspectRatio(16f / 10f),
        color = Color(0xFF0E1014),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(2.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = badgeColor,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Column {
                Text(
                    text = shortName.uppercase(),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = title,
                    color = AtemColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MultiviewSourceTile(
    button: SwitcherButtonItem,
    isProgram: Boolean,
    isPreview: Boolean,
    hapticsEnabled: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val borderColor = when {
        isProgram -> AtemColors.ProgramRedBright
        isPreview -> AtemColors.PreviewGreenBright
        else -> AtemColors.ButtonBorder
    }

    Surface(
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = {
                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onTap()
                },
                onLongClick = {
                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onLongPress()
                }
            ),
        color = Color(0xFF171920),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(if (isProgram || isPreview) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = button.buttonNumber,
                    color = AtemColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isProgram || isPreview) {
                    Surface(
                        color = if (isProgram) AtemColors.ProgramRed else AtemColors.PreviewGreen,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (isProgram) "PGM" else "PVW",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = button.shortLabel.uppercase(),
                    color = AtemColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = button.longLabel,
                    color = AtemColors.TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
