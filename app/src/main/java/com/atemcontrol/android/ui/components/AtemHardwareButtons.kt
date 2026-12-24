package com.atemcontrol.android.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atemcontrol.android.data.SwitcherButtonItem
import com.atemcontrol.android.ui.theme.AtemColors

enum class BusType {
    PROGRAM,
    PREVIEW
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AtemSourceButton(
    item: SwitcherButtonItem,
    isActive: Boolean,
    busType: BusType,
    hapticsEnabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val activeColor = if (busType == BusType.PROGRAM) {
        AtemColors.ProgramRed
    } else {
        AtemColors.PreviewGreen
    }
    val activeGlow = if (busType == BusType.PROGRAM) {
        AtemColors.ProgramRedBright
    } else {
        AtemColors.PreviewGreenBright
    }

    val bgColor by animateColorAsState(
        targetValue = if (isActive) activeColor else AtemColors.ButtonIdle,
        label = "btnBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isActive -> activeGlow
            item.accentColorHex != null -> Color(item.accentColorHex)
            else -> AtemColors.ButtonBorder
        },
        label = "btnBorder"
    )

    Surface(
        modifier = modifier
            .width(72.dp)
            .height(62.dp)
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = {
                    if (hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    onClick()
                },
                onLongClick = onLongClick?.let { cb ->
                    {
                        if (hapticsEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                        cb()
                    }
                }
            ),
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
        shadowElevation = if (isActive) 8.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when {
                            isActive -> Color.White.copy(alpha = 0.92f)
                            item.accentColorHex != null -> Color(item.accentColorHex)
                            else -> Color(0xFF454B59)
                        }
                    )
            )

            Text(
                text = item.buttonNumber,
                color = if (isActive) Color.White else AtemColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )

            Text(
                text = item.shortLabel.uppercase(),
                color = if (isActive) Color.White.copy(alpha = 0.92f) else AtemColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AtemActionButton(
    label: String,
    isActive: Boolean = false,
    activeColor: Color = AtemColors.ProgramRed,
    idleColor: Color = AtemColors.ButtonIdle,
    hapticsEnabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val bg by animateColorAsState(
        targetValue = if (isActive) activeColor else idleColor,
        label = "actionBg"
    )
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = {
                    if (hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    onClick()
                }
            ),
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) activeColor.copy(alpha = 0.9f) else AtemColors.ButtonBorder
        ),
        shadowElevation = if (isActive) 6.dp else 1.dp
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Hardware-styled vertical ATEM T-Bar Fader with tactile haptic detents.
 */
@Composable
fun AtemHardwareTBar(
    position: Int, // 0..10000
    hapticsEnabled: Boolean,
    onPositionChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var lastDetent by remember { mutableIntStateOf(position / 500) }
    val pct = (position / 100).coerceIn(0, 100)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "T-BAR",
            color = AtemColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )

        Box(
            modifier = Modifier
                .width(72.dp)
                .height(172.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF14161B))
                .pointerInput(hapticsEnabled) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val pad = 22f
                        val usable = (h - pad * 2f).coerceAtLeast(1f)
                        val clampedY = (change.position.y - pad).coerceIn(0f, usable)
                        // Top = 0%, Bottom = 100% (or drag top-to-bottom like real T-Bar)
                        val newPos = ((clampedY / usable) * 10000f).toInt().coerceIn(0, 10000)
                        val newDetent = newPos / 500
                        if (hapticsEnabled && newDetent != lastDetent) {
                            lastDetent = newDetent
                            val feedback = if (newPos <= 200 || newPos >= 9800) {
                                HapticFeedbackConstants.LONG_PRESS
                            } else {
                                HapticFeedbackConstants.CLOCK_TICK
                            }
                            view.performHapticFeedback(feedback)
                        }
                        onPositionChange(newPos)
                    }
                }
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val pad = 22.dp.toPx()
                val trackTop = pad
                val trackBottom = h - pad
                val trackHeight = (trackBottom - trackTop).coerceAtLeast(1f)
                val centerX = w / 2f

                // Outer bezel border
                drawRoundRect(
                    color = Color(0xFF2D313B),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )

                // Calibrated tick marks
                for (i in 0..10) {
                    val y = trackTop + (trackHeight * i / 10f)
                    val tickLen = if (i % 5 == 0) 12.dp.toPx() else 7.dp.toPx()
                    val tickColor = if (i == 0 || i == 10) AtemColors.Amber else Color(0xFF4B5563)
                    drawLine(
                        color = tickColor,
                        start = Offset(8.dp.toPx(), y),
                        end = Offset(8.dp.toPx() + tickLen, y),
                        strokeWidth = if (i % 5 == 0) 2.dp.toPx() else 1.dp.toPx()
                    )
                    drawLine(
                        color = tickColor,
                        start = Offset(w - 8.dp.toPx() - tickLen, y),
                        end = Offset(w - 8.dp.toPx(), y),
                        strokeWidth = if (i % 5 == 0) 2.dp.toPx() else 1.dp.toPx()
                    )
                }

                // Recessed slot
                val slotWidth = 10.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF0A0B0D),
                    topLeft = Offset(centerX - slotWidth / 2f, trackTop - 4.dp.toPx()),
                    size = Size(slotWidth, trackHeight + 8.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )

                // Active LED progress along slot
                val frac = (position / 10000f).coerceIn(0f, 1f)
                val handleY = trackTop + trackHeight * frac
                if (frac > 0.01f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(AtemColors.Amber, AtemColors.ProgramRedBright)
                        ),
                        topLeft = Offset(centerX - 3.dp.toPx(), trackTop),
                        size = Size(6.dp.toPx(), (handleY - trackTop).coerceAtLeast(2f)),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                }

                // 3D Brushed Metallic T-Bar Handle
                val handleW = w - 12.dp.toPx()
                val handleH = 30.dp.toPx()
                val handleLeft = (w - handleW) / 2f
                val handleTop = handleY - handleH / 2f

                // Handle shadow
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(handleLeft, handleTop + 3.dp.toPx()),
                    size = Size(handleW, handleH),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )

                // Handle body
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF6B7280),
                            Color(0xFF374151),
                            Color(0xFF1F2937)
                        )
                    ),
                    topLeft = Offset(handleLeft, handleTop),
                    size = Size(handleW, handleH),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )

                // Grip ridges
                for (r in -1..1) {
                    val ry = handleY + r * 5.dp.toPx()
                    drawLine(
                        color = Color(0xFF9CA3AF).copy(alpha = 0.45f),
                        start = Offset(handleLeft + 8.dp.toPx(), ry),
                        end = Offset(handleLeft + handleW - 8.dp.toPx(), ry),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Center illuminated LED strip on handle
                drawLine(
                    color = if (position > 0) AtemColors.ProgramRedBright else AtemColors.Amber,
                    start = Offset(handleLeft + 6.dp.toPx(), handleY),
                    end = Offset(handleLeft + handleW - 6.dp.toPx(), handleY),
                    strokeWidth = 2.5.dp.toPx()
                )
            }
        }

        Text(
            text = "$pct%",
            color = if (pct > 0) AtemColors.ProgramRedBright else AtemColors.Amber,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
