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
}
