package com.resilient.ioslauncher

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.resilient.ioslauncher.data.AppRepository
import com.resilient.ioslauncher.model.AppInfo
import com.resilient.ioslauncher.model.LauncherTweaks
import com.resilient.ioslauncher.service.DynamicIslandNotificationService
import com.resilient.ioslauncher.service.EdgeGestureAccessibilityService
import com.resilient.ioslauncher.shizuku.QuickSystemState
import com.resilient.ioslauncher.shizuku.ShizukuManager
import com.resilient.ioslauncher.ui.components.AppFolder
import com.resilient.ioslauncher.ui.components.DynamicIslandPill
import com.resilient.ioslauncher.ui.components.IOSFolderOverlay
import com.resilient.ioslauncher.ui.screens.ControlCenterOverlay
import com.resilient.ioslauncher.ui.screens.IOSHomeScreen
import com.resilient.ioslauncher.ui.screens.IOSLockScreenOverlay
import com.resilient.ioslauncher.ui.screens.IOSStandByOverlay
import com.resilient.ioslauncher.ui.screens.SpotlightOverlay
import com.resilient.ioslauncher.ui.screens.TweaksSheet

class MainActivity : ComponentActivity() {

    private lateinit var shizukuManager: ShizukuManager
    private lateinit var appRepository: AppRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        shizukuManager = ShizukuManager(this)
        appRepository = AppRepository(this)

        setContent {
            LauncherRoot(
                appRepository = appRepository,
                shizukuManager = shizukuManager,
                onLaunchApp = { launchApp(it) },
                onRemoveApp = { removeOrHideApp(it) },
                onFallbackSettings = { action -> startActivity(Intent(action)) }
            )
        }
    }

    private fun launchApp(app: AppInfo) {
        val intent = packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    private fun removeOrHideApp(app: AppInfo) {
        val handledByShizuku = if (app.isSystemApp) {
            shizukuManager.setAppHidden(app.packageName, true)
        } else {
            shizukuManager.uninstallSilently(app.packageName)
        }
        if (!handledByShizuku) {
            val uninstallIntent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:${app.packageName}")
            }
            startActivity(uninstallIntent)
        }
    }
}

@Composable
private fun LauncherRoot(
    appRepository: AppRepository,
    shizukuManager: ShizukuManager,
    onLaunchApp: (AppInfo) -> Unit,
    onRemoveApp: (AppInfo) -> Unit,
    onFallbackSettings: (String) -> Unit
) {
    DisposableEffect(shizukuManager) {
        shizukuManager.startListening()
        onDispose { shizukuManager.stopListening() }
    }

    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var tweaks by remember { mutableStateOf(LauncherTweaks()) }
    var isJiggling by remember { mutableStateOf(false) }
    var showSpotlight by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showTweaks by remember { mutableStateOf(false) }
    var showLockScreen by remember { mutableStateOf(false) }
    var showStandBy by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<AppFolder?>(null) }
    var quickSystemState by remember { mutableStateOf<QuickSystemState?>(null) }

    val shizukuStatus by shizukuManager.status.collectAsState()
    val islandActivity by DynamicIslandNotificationService.latestActivity.collectAsState()

    LaunchedEffect(Unit) {
        apps = appRepository.loadLaunchableApps()
    }

    LaunchedEffect(showControlCenter, shizukuStatus) {
        if (showControlCenter) {
            quickSystemState = shizukuManager.getQuickSystemState()
        }
    }

    val dockApps = remember(apps) { selectDefaultDockApps(apps) }

    BackHandler(enabled = isJiggling || showSpotlight || showControlCenter || showTweaks || showLockScreen || showStandBy || openFolder != null) {
        when {
            showStandBy -> showStandBy = false
            showLockScreen -> showLockScreen = false
            openFolder != null -> openFolder = null
            showTweaks -> showTweaks = false
            showControlCenter -> showControlCenter = false
            showSpotlight -> showSpotlight = false
            isJiggling -> isJiggling = false
        }
    }

    val overlayOpen = showControlCenter || showSpotlight || showTweaks || showLockScreen || showStandBy || openFolder != null
    val backdropBlur by animateDpAsState(
        targetValue = if (overlayOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 24.dp else 0.dp,
        label = "ios_backdrop_blur"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(overlayOpen) {
                if (overlayOpen) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val startX = down.position.x
                    val startY = down.position.y
                    var triggered = false
                    while (!triggered) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dy = change.position.y - startY
                        val dx = kotlin.math.abs(change.position.x - startX)
                        if (dy > 75f && dy > dx * 1.4f) {
                            triggered = true
                            change.consume()
                            if (startX > size.width * 0.6f) {
                                showControlCenter = true
                            } else {
                                showSpotlight = true
                            }
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropBlur > 0.dp) {
                        Modifier.blur(backdropBlur)
                    } else {
                        Modifier
                    }
                )
        ) {
            IOSHomeScreen(
                apps = apps,
                dockApps = dockApps,
                tweaks = tweaks,
                isJiggling = isJiggling,
                onToggleJiggle = { isJiggling = it },
                onLaunchApp = onLaunchApp,
                onRemoveApp = onRemoveApp,
                onOpenSpotlight = { showSpotlight = true },
                onOpenControlCenter = { showControlCenter = true },
                onOpenTweaks = { showTweaks = true },
                onOpenStandBy = { showStandBy = true },
                onOpenFolder = { openFolder = it },
                onDoubleTapLock = {
                    if (!shizukuManager.lockScreen()) {
                        EdgeGestureAccessibilityService.instance?.triggerLockScreen()
                    }
                }
            )

            if (tweaks.showDynamicIsland) {
                DynamicIslandPill(
                    activity = islandActivity,
                    shizukuStatus = shizukuStatus,
                    onOpenControlCenter = { showControlCenter = true }
                )
            }
        }

        AnimatedVisibility(
            visible = showSpotlight,
            enter = fadeIn() + slideInVertically { -it / 4 },
            exit = fadeOut() + slideOutVertically { -it / 4 }
        ) {
            SpotlightOverlay(
                apps = apps,
                onLaunchApp = onLaunchApp,
                onDismiss = { showSpotlight = false }
            )
        }

        AnimatedVisibility(
            visible = showControlCenter,
            enter = fadeIn() + slideInVertically { -it / 3 },
            exit = fadeOut() + slideOutVertically { -it / 3 }
        ) {
            ControlCenterOverlay(
                shizukuStatus = shizukuStatus,
                initialSystemState = quickSystemState,
                onToggleWifi = { enabled ->
                    if (!shizukuManager.setWifiEnabled(enabled)) {
                        onFallbackSettings(Settings.ACTION_WIFI_SETTINGS)
                    }
                },
                onToggleMobileData = { enabled ->
                    if (!shizukuManager.setMobileDataEnabled(enabled)) {
                        onFallbackSettings(Settings.ACTION_DATA_ROAMING_SETTINGS)
                    }
                },
                onToggleBluetooth = { enabled ->
                    if (!shizukuManager.setBluetoothEnabled(enabled)) {
                        onFallbackSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
                    }
                },
                onToggleAirplane = { enabled ->
                    if (!shizukuManager.setAirplaneModeEnabled(enabled)) {
                        onFallbackSettings(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
                    }
                },
                onToggleDarkMode = { enabled ->
                    if (!shizukuManager.setDarkModeEnabled(enabled)) {
                        onFallbackSettings(Settings.ACTION_DISPLAY_SETTINGS)
                    }
                },
                onToggleAutoRotate = { enabled ->
                    if (!shizukuManager.setAutoRotateEnabled(enabled)) {
                        onFallbackSettings(Settings.ACTION_DISPLAY_SETTINGS)
                    }
                },
                onToggleDnd = { enabled ->
                    if (!shizukuManager.setDndEnabled(enabled)) {
                        onFallbackSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    }
                },
                onToggleLowPower = { enabled ->
                    if (!shizukuManager.setLowPowerModeEnabled(enabled)) {
                        onFallbackSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                    }
                },
                onSetBrightness = { level ->
                    shizukuManager.setScreenBrightness(level)
                },
                onLockScreen = {
                    showControlCenter = false
                    showLockScreen = true
                },
                onOpenStandBy = { showStandBy = true },
                onOpenTweaks = { showTweaks = true },
                onDismiss = { showControlCenter = false }
            )
        }

        AnimatedVisibility(
            visible = openFolder != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            openFolder?.let { folder ->
                IOSFolderOverlay(
                    folder = folder,
                    themeMode = tweaks.iconThemeMode,
                    onLaunchApp = onLaunchApp,
                    onDismiss = { openFolder = null }
                )
            }
        }

        AnimatedVisibility(
            visible = showLockScreen,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it }
        ) {
            IOSLockScreenOverlay(
                latestNotification = islandActivity,
                onUnlock = { showLockScreen = false }
            )
        }

        AnimatedVisibility(
            visible = showStandBy,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            IOSStandByOverlay(
                onDismiss = { showStandBy = false }
            )
        }

        AnimatedVisibility(
            visible = showTweaks,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            TweaksSheet(
                tweaks = tweaks,
                shizukuStatus = shizukuStatus,
                onUpdateTweaks = { updated ->
                    if (updated.cleanStatusBarViaShizuku != tweaks.cleanStatusBarViaShizuku) {
                        shizukuManager.setCleanStatusBar(updated.cleanStatusBarViaShizuku)
                    }
                    tweaks = updated
                },
                onRequestShizuku = { shizukuManager.requestPermission() },
                onGrantAllPrivileges = { shizukuManager.grantAllLauncherPrivileges() },
                onDismiss = { showTweaks = false }
            )
        }
    }
}

private fun selectDefaultDockApps(apps: List<AppInfo>): List<AppInfo> {
    if (apps.size <= 4) return apps
    val priorityGroups = listOf(
        listOf("dialer", "telecom", "phone", "contacts"),
        listOf("chrome", "sbrowser", "browser", "firefox"),
        listOf("messaging", "mms", "messages", "whatsapp", "telegram"),
        listOf("camera", "gallery", "photos", "spotify", "music")
    )
    val selected = mutableListOf<AppInfo>()
    val used = mutableSetOf<String>()
    for (keywords in priorityGroups) {
        val match = apps.firstOrNull { app ->
            app.packageName !in used && keywords.any { kw ->
                app.packageName.contains(kw, ignoreCase = true) ||
                    app.label.contains(kw, ignoreCase = true)
            }
        }
        if (match != null) {
            selected.add(match)
            used.add(match.packageName)
        }
    }
    for (app in apps) {
        if (selected.size >= 4) break
        if (app.packageName !in used) {
            selected.add(app)
            used.add(app.packageName)
        }
    }
    return selected
}
