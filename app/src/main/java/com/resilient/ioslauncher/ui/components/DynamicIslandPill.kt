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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(IOSTokens.DynamicIslandBg)
                .clickable {
                    if (activity != null) expanded = !expanded
                    else onOpenControlCenter()
                }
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
                val badgeColor = when (shizukuStatus) {
                    ShizukuStatus.CONNECTED_ROOT,
                    ShizukuStatus.CONNECTED_ADB -> IOSTokens.IOSGreen
                    ShizukuStatus.PERMISSION_REQUIRED -> IOSTokens.IOSOrange
                    ShizukuStatus.NOT_INSTALLED_OR_STOPPED -> Color(0xFF636366)
                }

                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )

                if (activity != null) {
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
                        modifier = Modifier.width(if (expanded) 180.dp else 110.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = when (shizukuStatus) {
                            ShizukuStatus.CONNECTED_ROOT -> "Shizuku Root"
                            ShizukuStatus.CONNECTED_ADB -> "Shizuku Active"
                            ShizukuStatus.PERMISSION_REQUIRED -> "Grant Shizuku"
                            ShizukuStatus.NOT_INSTALLED_OR_STOPPED -> "iOS Island"
                        },
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (expanded && activity != null && activity.text.isNotBlank()) {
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
