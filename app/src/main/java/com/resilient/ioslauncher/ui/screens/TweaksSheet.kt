package com.resilient.ioslauncher.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resilient.ioslauncher.model.IconThemeMode
import com.resilient.ioslauncher.model.LauncherTweaks
import com.resilient.ioslauncher.shizuku.ShizukuStatus
import com.resilient.ioslauncher.ui.theme.IOSTokens

@Composable
fun TweaksSheet(
    tweaks: LauncherTweaks,
    shizukuStatus: ShizukuStatus,
    onUpdateTweaks: (LauncherTweaks) -> Unit,
    onRequestShizuku: () -> Unit,
    onGrantAllPrivileges: () -> Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var privilegeGrantMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF0121214))
            .padding(top = 56.dp, start = 18.dp, end = 18.dp, bottom = 24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "iOS & Good Lock Tweaks",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Done",
                color = IOSTokens.IOSBlue,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onDismiss() }
            )
        }

        // Shizuku Privilege Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1C1C1E))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Shizuku Privileged Bridge",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = when (shizukuStatus) {
                    ShizukuStatus.CONNECTED_ROOT -> "Connected as Root (UID 0). All system toggles & silent actions unlocked."
                    ShizukuStatus.CONNECTED_ADB -> "Connected via ADB (UID 2000). Control Center, Clean Status Bar, & Silent Uninstall unlocked."
                    ShizukuStatus.PERMISSION_REQUIRED -> "Shizuku is running! Tap below to grant permission."
                    ShizukuStatus.NOT_INSTALLED_OR_STOPPED -> "Start Shizuku via Wireless Debugging (ADB) for root-like control."
                },
                color = Color(0xAAFFFFFF),
                fontSize = 13.sp
            )
            if (shizukuStatus != ShizukuStatus.CONNECTED_ADB &&
                shizukuStatus != ShizukuStatus.CONNECTED_ROOT
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRequestShizuku,
                        colors = ButtonDefaults.buttonColors(containerColor = IOSTokens.IOSBlue)
                    ) {
                        Text("Connect / Grant Shizuku")
                    }
                    Button(
                        onClick = {
                            val launch = context.packageManager
                                .getLaunchIntentForPackage("moe.shizuku.privileged.api")
                            if (launch != null) {
                                context.startActivity(launch)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C2E))
                    ) {
                        Text("Open Shizuku App")
                    }
                }
            } else {
                Button(
                    onClick = {
                        val count = onGrantAllPrivileges()
                        privilegeGrantMessage = "Granted $count/4 privileged permissions via Shizuku (Overlay, Usage Stats, Secure Settings, Dynamic Island Listener)."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IOSTokens.IOSGreen)
                ) {
                    Text("Auto-Grant All Launcher Permissions")
                }
                privilegeGrantMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = IOSTokens.IOSGreen,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // QuickStar & Home Up inspired toggles
        TweakToggleRow(
            title = "Clean Status Bar (QuickStar style)",
            subtitle = "Hide Android system icons via Shizuku so iOS Island never overlaps",
            checked = tweaks.cleanStatusBarViaShizuku,
            onCheckedChange = {
                onUpdateTweaks(tweaks.copy(cleanStatusBarViaShizuku = it))
            }
        )

        TweakToggleRow(
            title = "Hide App Labels (Home Up style)",
            subtitle = "Minimal iOS icon-only grid look",
            checked = tweaks.hideLabels,
            onCheckedChange = {
                onUpdateTweaks(tweaks.copy(hideLabels = it))
            }
        )

        TweakToggleRow(
            title = "Dynamic Island",
            subtitle = "Live pill at top center for notifications & Shizuku status",
            checked = tweaks.showDynamicIsland,
            onCheckedChange = {
                onUpdateTweaks(tweaks.copy(showDynamicIsland = it))
            }
        )

        TweakToggleRow(
            title = "Double-Tap Home to Lock",
            subtitle = "Uses Shizuku PowerManager or Accessibility to preserve Biometrics",
            checked = tweaks.doubleTapToLock,
            onCheckedChange = {
                onUpdateTweaks(tweaks.copy(doubleTapToLock = it))
            }
        )

        // Theme Park inspired Icon Modes
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1C1C1E))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Icon Theme (Theme Park / iOS 18)",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconThemeMode.entries.forEach { mode ->
                    val selected = tweaks.iconThemeMode == mode
                    Text(
                        text = when (mode) {
                            IconThemeMode.DEFAULT -> "Default"
                            IconThemeMode.DARK_TINTED -> "Dark Tinted"
                            IconThemeMode.MONO_GLASS -> "Mono Glass"
                        },
                        color = if (selected) Color.White else Color(0xAAFFFFFF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) IOSTokens.IOSBlue else Color(0xFF2C2C2E))
                            .clickable { onUpdateTweaks(tweaks.copy(iconThemeMode = mode)) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // System Permissions Shortcuts
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1C1C1E))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Android Permissions",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C2E))
                ) {
                    Text("Notification Access", fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C2E))
                ) {
                    Text("Accessibility", fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                },
                colors = ButtonDefaults.buttonColors(containerColor = IOSTokens.IOSGreen)
            ) {
                Text("Set as Default Home Launcher", color = Color.Black, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TweakToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF1C1C1E))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = Color(0x88FFFFFF),
                fontSize = 12.sp
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
