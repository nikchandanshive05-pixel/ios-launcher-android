package com.resilient.ioslauncher.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.resilient.ioslauncher.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

enum class ShizukuStatus {
    NOT_INSTALLED_OR_STOPPED,
    PERMISSION_REQUIRED,
    CONNECTED_ADB,
    CONNECTED_ROOT
}

data class QuickSystemState(
    val wifiEnabled: Boolean = true,
    val mobileDataEnabled: Boolean = true,
    val bluetoothEnabled: Boolean = false,
    val airplaneModeEnabled: Boolean = false,
    val darkModeEnabled: Boolean = true,
    val autoRotateEnabled: Boolean = false,
    val dndEnabled: Boolean = false,
    val lowPowerEnabled: Boolean = false,
    val brightness: Int = 160
)

class ShizukuManager(private val context: Context) {

    companion object {
        private const val REQUEST_CODE_SHIZUKU = 1001
    }

    private val _status = MutableStateFlow(ShizukuStatus.NOT_INSTALLED_OR_STOPPED)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private var bridge: IPrivilegedBridge? = null

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, PrivilegedUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("shizuku_bridge")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            bridge = IPrivilegedBridge.Stub.asInterface(service)
            val uid = try {
                bridge?.uid ?: 2000
            } catch (_: Exception) {
                2000
            }
            _status.value = if (uid == 0) {
                ShizukuStatus.CONNECTED_ROOT
            } else {
                ShizukuStatus.CONNECTED_ADB
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            bridge = null
            refreshStatus()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        bridge = null
        _status.value = ShizukuStatus.NOT_INSTALLED_OR_STOPPED
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU &&
                grantResult == PackageManager.PERMISSION_GRANTED
            ) {
                bindBridge()
            } else {
                refreshStatus()
            }
        }

    fun startListening() {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshStatus()
    }

    fun stopListening() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        unbindBridge()
    }

    fun refreshStatus() {
        if (!Shizuku.pingBinder()) {
            _status.value = ShizukuStatus.NOT_INSTALLED_OR_STOPPED
            return
        }
        val granted = try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) {
            false
        }
        if (!granted) {
            _status.value = ShizukuStatus.PERMISSION_REQUIRED
            return
        }
        if (bridge == null) {
            bindBridge()
        }
    }

    fun requestPermission() {
        if (!Shizuku.pingBinder()) return
        if (Shizuku.isPreV11()) return
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
        } else {
            bindBridge()
        }
    }

    private fun bindBridge() {
        try {
            Shizuku.bindUserService(userServiceArgs, userServiceConnection)
        } catch (_: Exception) {
            refreshStatus()
        }
    }

    private fun unbindBridge() {
        try {
            Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true)
        } catch (_: Exception) {
        }
        bridge = null
    }

    fun setWifiEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setWifiEnabled(enabled) == true }.getOrDefault(false)

    fun setMobileDataEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setMobileDataEnabled(enabled) == true }.getOrDefault(false)

    fun setBluetoothEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setBluetoothEnabled(enabled) == true }.getOrDefault(false)

    fun setAirplaneModeEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setAirplaneModeEnabled(enabled) == true }.getOrDefault(false)

    fun setCleanStatusBar(enabled: Boolean): Boolean {
        val blacklist = if (enabled) {
            "clock,wifi,mobile,bluetooth,battery,alarm_clock,volume,cast,hotspot"
        } else {
            ""
        }
        return runCatching { bridge?.setStatusBarIconBlacklist(blacklist) == true }
            .getOrDefault(false)
    }

    fun lockScreen(): Boolean =
        runCatching { bridge?.lockScreenNow() == true }.getOrDefault(false)

    fun uninstallSilently(packageName: String): Boolean =
        runCatching { bridge?.uninstallPackageSilently(packageName) == true }.getOrDefault(false)

    fun setAppHidden(packageName: String, hidden: Boolean): Boolean =
        runCatching { bridge?.setAppHidden(packageName, hidden) == true }.getOrDefault(false)

    fun setDarkModeEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setDarkModeEnabled(enabled) == true }.getOrDefault(false)

    fun setAutoRotateEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setAutoRotateEnabled(enabled) == true }.getOrDefault(false)

    fun setDndEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setDndEnabled(enabled) == true }.getOrDefault(false)

    fun setLowPowerModeEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setLowPowerModeEnabled(enabled) == true }.getOrDefault(false)

    fun setScreenBrightness(value0To255: Int): Boolean =
        runCatching { bridge?.setScreenBrightness(value0To255) == true }.getOrDefault(false)

    fun expandStatusBarPanel(settingsPanel: Boolean): Boolean =
        runCatching { bridge?.expandStatusBarPanel(settingsPanel) == true }.getOrDefault(false)

    fun getQuickSystemState(): QuickSystemState? {
        val raw = runCatching { bridge?.quickSystemState }.getOrNull().orEmpty()
        val parts = raw.split(",")
        if (parts.size < 9) return null
        return QuickSystemState(
            wifiEnabled = parts[0].toBoolean(),
            mobileDataEnabled = parts[1].toBoolean(),
            bluetoothEnabled = parts[2].toBoolean(),
            airplaneModeEnabled = parts[3].toBoolean(),
            darkModeEnabled = parts[4].toBoolean(),
            autoRotateEnabled = parts[5].toBoolean(),
            dndEnabled = parts[6].toBoolean(),
            lowPowerEnabled = parts[7].toBoolean(),
            brightness = parts[8].toIntOrNull()?.coerceIn(1, 255) ?: 160
        )
    }

    /**
     * Grants elevated launcher & Dynamic Island permissions in one shot via Shizuku:
     * Usage Stats, System Alert Window, Write Secure Settings, and Notification Listener.
     */
    fun grantAllLauncherPrivileges(): Int {
        val b = bridge ?: return 0
        var grantedCount = 0
        val pkg = context.packageName
        if (runCatching { b.grantRuntimePermission(pkg, "android.permission.WRITE_SECURE_SETTINGS") }.getOrDefault(false)) {
            grantedCount++
        }
        if (runCatching { b.grantSpecialAppOp(pkg, "GET_USAGE_STATS", "allow") }.getOrDefault(false)) {
            grantedCount++
        }
        if (runCatching { b.grantSpecialAppOp(pkg, "SYSTEM_ALERT_WINDOW", "allow") }.getOrDefault(false)) {
            grantedCount++
        }
        val listener = "$pkg/com.resilient.ioslauncher.service.DynamicIslandNotificationService"
        if (runCatching { b.allowNotificationListener(listener) }.getOrDefault(false)) {
            grantedCount++
        }
        return grantedCount
    }
}
