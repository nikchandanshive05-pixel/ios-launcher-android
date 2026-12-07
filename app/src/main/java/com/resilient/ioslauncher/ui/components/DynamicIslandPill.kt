package com.resilient.ioslauncher.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resilient.ioslauncher.service.IslandActivity
import com.resilient.ioslauncher.shizuku.ShizukuStatus
import com.resilient.ioslauncher.ui.theme.IOSTokens

@Composable
fun DynamicIslandPill(
    activity: IslandActivity?,
    shizukuStatus: ShizukuStatus,
    onOpenControlCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    val statusDotColor = when (shizukuStatus) {
        ShizukuStatus.CONNECTED_ROOT,
        ShizukuStatus.CONNECTED_ADB -> IOSTokens.IOSGreen
        ShizukuStatus.PERMISSION_REQUIRED -> IOSTokens.IOSOrange
        ShizukuStatus.NOT_INSTALLED_OR_STOPPED -> Color(0xFF3A3A3C)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        if (activity == null) {
            // Compact camera-cutout-sized capsule that never collides with status bar icons
            Row(
                modifier = Modifier
                    .width(92.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(IOSTokens.DynamicIslandBg)
                    .clickable { onOpenControlCenter() }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(IOSTokens.DynamicIslandBg)
                    .clickable { expanded = !expanded }
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .padding(
                        horizontal = if (expanded) 18.dp else 14.dp,
                        vertical = if (expanded) 12.dp else 7.dp
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = IOSTokens.IOSBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = activity.title,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(if (expanded) 190.dp else 120.dp)
                    )
                }

                if (expanded && activity.text.isNotBlank()) {
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = activity.text,
                        color = Color(0xCCFFFFFF),
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(230.dp)
                    )
                }
            }
        }
    }
}
