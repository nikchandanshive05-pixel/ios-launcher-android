package com.resilient.ioslauncher.ui.screens

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resilient.ioslauncher.shizuku.QuickSystemState
import com.resilient.ioslauncher.shizuku.ShizukuStatus
import com.resilient.ioslauncher.ui.theme.IOSTokens

@Composable
fun ControlCenterOverlay(
    shizukuStatus: ShizukuStatus,
    initialSystemState: QuickSystemState?,
    onToggleWifi: (Boolean) -> Unit,
    onToggleMobileData: (Boolean) -> Unit,
    onToggleBluetooth: (Boolean) -> Unit,
    onToggleAirplane: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleAutoRotate: (Boolean) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onToggleLowPower: (Boolean) -> Unit,
    onSetBrightness: (Int) -> Unit,
    onLockScreen: () -> Unit,
    onOpenStandBy: () -> Unit,
    onOpenTweaks: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var wifiOn by remember(initialSystemState) { mutableStateOf(initialSystemState?.wifiEnabled ?: true) }
    var dataOn by remember(initialSystemState) { mutableStateOf(initialSystemState?.mobileDataEnabled ?: true) }
    var btOn by remember(initialSystemState) { mutableStateOf(initialSystemState?.bluetoothEnabled ?: false) }
    var airplaneOn by remember(initialSystemState) { mutableStateOf(initialSystemState?.airplaneModeEnabled ?: false) }
    var darkModeOn by remember(initialSystemState) { mutableStateOf(initialSystemState?.darkModeEnabled ?: true) }
    var autoRotateOn by remember(initialSystemState) { mutableStateOf(initialSystemState?.autoRotateEnabled ?: false) }
    var dndOn by remember(initialSystemState) { mutableStateOf(initialSystemState?.dndEnabled ?: false) }
    var lowPowerOn by remember(initialSystemState) { mutableStateOf(initialSystemState?.lowPowerEnabled ?: false) }
    var torchOn by remember { mutableStateOf(false) }

    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volumeLevel by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / maxVol.toFloat()
        )
    }
    var brightnessLevel by remember(initialSystemState) {
        mutableFloatStateOf(((initialSystemState?.brightness ?: 160) / 255f).coerceIn(0.05f, 1f))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IOSTokens.ControlCenterScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(top = 64.dp, start = 20.dp, end = 20.dp, bottom = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {},
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Control Center",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when (shizukuStatus) {
                        ShizukuStatus.CONNECTED_ROOT -> "Shizuku: Root"
                        ShizukuStatus.CONNECTED_ADB -> "Shizuku: ADB"
                        else -> "Limited (No Shizuku)"
                    },
                    color = Color(0xCCFFFFFF),
                    fontSize = 12.sp
                )
            }

            // Connectivity 2x2 Card + Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(IOSTokens.ControlTileShape)
                        .background(IOSTokens.ControlCardBg)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ControlRoundToggle(
                            icon = Icons.Filled.AirplanemodeActive,
                            active = airplaneOn,
                            activeColor = IOSTokens.IOSOrange
                        ) {
                            airplaneOn = !airplaneOn
                            onToggleAirplane(airplaneOn)
                        }
                        ControlRoundToggle(
                            icon = Icons.Filled.CellTower,
                            active = dataOn,
                            activeColor = IOSTokens.IOSGreen
                        ) {
                            dataOn = !dataOn
                            onToggleMobileData(dataOn)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ControlRoundToggle(
                            icon = Icons.Filled.Wifi,
                            active = wifiOn,
                            activeColor = IOSTokens.IOSBlue
                        ) {
                            wifiOn = !wifiOn
                            onToggleWifi(wifiOn)
                        }
                        ControlRoundToggle(
                            icon = Icons.Filled.Bluetooth,
                            active = btOn,
                            activeColor = IOSTokens.IOSBlue
                        ) {
                            btOn = !btOn
                            onToggleBluetooth(btOn)
                        }
                    }
                }

                // Flashlight, Lock, Tweaks Grid
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ControlSquareAction(
                            icon = Icons.Filled.FlashlightOn,
                            label = "Torch",
                            active = torchOn,
                            modifier = Modifier.weight(1f)
                        ) {
                            torchOn = !torchOn
                            toggleTorch(context, torchOn)
                        }
                        ControlSquareAction(
                            icon = Icons.Filled.Lock,
                            label = "Lock",
                            active = false,
                            modifier = Modifier.weight(1f)
                        ) {
                            onLockScreen()
                        }
                    }
                    ControlSquareAction(
                        icon = Icons.Filled.Settings,
                        label = "Good Lock & Shizuku Tweaks",
                        active = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        onDismiss()
                        onOpenTweaks()
                    }
                }
            }

            // Brightness & Volume Sliders
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(IOSTokens.ControlTileShape)
                    .background(IOSTokens.ControlCardBg)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.BrightnessHigh,
                        contentDescription = "Brightness",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Slider(
                        value = brightnessLevel,
                        onValueChange = { value ->
                            brightnessLevel = value
                            onSetBrightness((value * 255f).toInt().coerceIn(1, 255))
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color(0x44FFFFFF)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = "Volume",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Slider(
                        value = volumeLevel,
                        onValueChange = { value ->
                            volumeLevel = value
                            val target = (value * maxVol).toInt().coerceIn(0, maxVol)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color(0x44FFFFFF)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp)
                    )
                }
            }

            // Shizuku Extended System Toggles (Focus, Dark Mode, Rotation, Low Power, StandBy)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ControlSquareAction(
                    icon = Icons.Filled.DoNotDisturbOn,
                    label = "Focus",
                    active = dndOn,
                    modifier = Modifier.weight(1f)
                ) {
                    dndOn = !dndOn
                    onToggleDnd(dndOn)
                }
                ControlSquareAction(
                    icon = Icons.Filled.DarkMode,
                    label = "Dark",
                    active = darkModeOn,
                    modifier = Modifier.weight(1f)
                ) {
                    darkModeOn = !darkModeOn
                    onToggleDarkMode(darkModeOn)
                }
                ControlSquareAction(
                    icon = Icons.Filled.ScreenRotation,
                    label = "Rotate",
                    active = autoRotateOn,
                    modifier = Modifier.weight(1f)
                ) {
                    autoRotateOn = !autoRotateOn
                    onToggleAutoRotate(autoRotateOn)
                }
                ControlSquareAction(
                    icon = Icons.Filled.BatterySaver,
                    label = "Saver",
                    active = lowPowerOn,
                    modifier = Modifier.weight(1f)
                ) {
                    lowPowerOn = !lowPowerOn
                    onToggleLowPower(lowPowerOn)
                }
                ControlSquareAction(
                    icon = Icons.Filled.Bedtime,
                    label = "StandBy",
                    active = false,
                    modifier = Modifier.weight(1f)
                ) {
                    onDismiss()
                    onOpenStandBy()
                }
            }

            // iOS Now Playing Media Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(IOSTokens.ControlTileShape)
                    .background(IOSTokens.ControlCardBg)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = "Media",
                        tint = IOSTokens.IOSRed,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(
                        text = "Now Playing",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable { dispatchMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
                    )
                    Icon(
                        imageVector = if (audioManager.isMusicActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier
                            .size(30.dp)
                            .clickable { dispatchMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
                    )
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable { dispatchMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_NEXT) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlRoundToggle(
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color(0x44FFFFFF))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun ControlSquareAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(68.dp)
            .clip(IOSTokens.ControlTileShape)
            .background(if (active) Color.White else IOSTokens.ControlCardBg)
            .clickable { onClick() }
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (active) Color.Black else Color.White,
            fontSize = 10.5.sp,
            maxLines = 1
        )
    }
}

private fun dispatchMediaKey(audioManager: AudioManager, keyCode: Int) {
    runCatching {
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}

private fun toggleTorch(context: Context, enabled: Boolean) {
    runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val camId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        if (camId != null) {
            cm.setTorchMode(camId, enabled)
        }
    }
}
