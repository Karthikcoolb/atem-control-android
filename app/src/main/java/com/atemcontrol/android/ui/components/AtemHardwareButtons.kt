package com.atemcontrol.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

@Composable
fun AtemSourceButton(
    item: SwitcherButtonItem,
    isActive: Boolean,
    busType: BusType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            .width(74.dp)
            .height(66.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
        shadowElevation = if (isActive) 6.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top tally/accent LED strip
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when {
                            isActive -> Color.White.copy(alpha = 0.9f)
                            item.accentColorHex != null -> Color(item.accentColorHex)
                            else -> Color(0xFF454B59)
                        }
                    )
            )

            Text(
                text = item.buttonNumber,
                color = if (isActive) Color.White else AtemColors.TextPrimary,
                fontSize = 17.sp,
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

@Composable
fun AtemActionButton(
    label: String,
    isActive: Boolean = false,
    activeColor: Color = AtemColors.ProgramRed,
    idleColor: Color = AtemColors.ButtonIdle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (isActive) activeColor else idleColor,
        label = "actionBg"
    )
    Surface(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) activeColor.copy(alpha = 0.85f) else AtemColors.ButtonBorder
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
