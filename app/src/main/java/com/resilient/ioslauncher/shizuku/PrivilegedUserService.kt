package com.resilient.ioslauncher.shizuku

import android.os.Process
import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's privileged process (shell UID 2000 or root UID 0).
 * Executes system-level commands and settings mutations without requiring full root.
 */
class PrivilegedUserService @Keep constructor() : IPrivilegedBridge.Stub() {

    override fun getUid(): Int = Process.myUid()

    override fun setWifiEnabled(enabled: Boolean): Boolean {
        val state = if (enabled) "enabled" else "disabled"
        return runShell("cmd wifi set-wifi-enabled $state")
    }

    override fun setMobileDataEnabled(enabled: Boolean): Boolean {
        val state = if (enabled) "enable" else "disable"
        return runShell("svc data $state")
    }

    override fun setBluetoothEnabled(enabled: Boolean): Boolean {
        val state = if (enabled) "enable" else "disable"
        return runShell("cmd bluetooth_manager $state")
    }

    override fun setAirplaneModeEnabled(enabled: Boolean): Boolean {
        val flag = if (enabled) "1" else "0"
        val putOk = runShell("settings put global airplane_mode_on $flag")
        val broadcastOk = runShell(
            "am broadcast -a android.intent.action.AIRPLANE_MODE --ez state $enabled"
        )
        return putOk && broadcastOk
    }

    override fun setDarkModeEnabled(enabled: Boolean): Boolean {
        val mode = if (enabled) "yes" else "no"
        return runShell("cmd uimode night $mode")
    }

    override fun setAutoRotateEnabled(enabled: Boolean): Boolean {
        val flag = if (enabled) "1" else "0"
        return runShell("settings put system accelerometer_rotation $flag")
    }

    override fun setDndEnabled(enabled: Boolean): Boolean {
        val mode = if (enabled) "on" else "off"
        return runShell("cmd notification set_dnd $mode")
    }

    override fun setLowPowerModeEnabled(enabled: Boolean): Boolean {
        val flag = if (enabled) "1" else "0"
        return runShell("settings put global low_power $flag")
    }

    override fun setScreenBrightness(value0To255: Int): Boolean {
        val clamped = value0To255.coerceIn(1, 255)
        runShell("settings put system screen_brightness_mode 0")
        return runShell("settings put system screen_brightness $clamped")
    }

    override fun expandStatusBarPanel(settingsPanel: Boolean): Boolean {
        val cmd = if (settingsPanel) "expand-settings" else "expand-notifications"
        return runShell("cmd statusbar $cmd")
    }

    override fun getQuickSystemState(): String {
        val wifi = runShellOutput("settings get global wifi_on") == "1"
        val data = runShellOutput("settings get global mobile_data") != "0"
        val bt = runShellOutput("settings get global bluetooth_on") == "1"
        val airplane = runShellOutput("settings get global airplane_mode_on") == "1"
        val dark = runShellOutput("cmd uimode night").contains("yes", ignoreCase = true)
        val rotate = runShellOutput("settings get system accelerometer_rotation") == "1"
        val dndRaw = runShellOutput("settings get global zen_mode")
        val dnd = dndRaw.toIntOrNull()?.let { it > 0 } ?: false
        val lowPower = runShellOutput("settings get global low_power") == "1"
        val brightness = runShellOutput("settings get system screen_brightness").toIntOrNull() ?: 160
        return listOf(wifi, data, bt, airplane, dark, rotate, dnd, lowPower, brightness)
            .joinToString(",")
    }

    override fun setStatusBarIconBlacklist(blacklistCsv: String): Boolean {
        val sanitized = blacklistCsv.replace("\"", "").trim()
        return if (sanitized.isEmpty()) {
            runShell("settings delete secure icon_blacklist")
        } else {
            runShell("settings put secure icon_blacklist \"$sanitized\"")
        }
    }

    override fun getStatusBarIconBlacklist(): String {
        return runShellOutput("settings get secure icon_blacklist")
            .takeIf { it != "null" }
            .orEmpty()
    }

    override fun lockScreenNow(): Boolean {
        return runShell("input keyevent 223") || runShell("input keyevent 26")
    }

    override fun uninstallPackageSilently(packageName: String): Boolean {
        if (!isValidPackageName(packageName)) return false
        return runShell("pm uninstall --user 0 $packageName")
    }

    override fun setAppHidden(packageName: String, hidden: Boolean): Boolean {
        if (!isValidPackageName(packageName)) return false
        val cmd = if (hidden) "disable-user --user 0" else "enable"
        return runShell("pm $cmd $packageName")
    }

    override fun grantRuntimePermission(packageName: String, permission: String): Boolean {
        if (!isValidPackageName(packageName)) return false
        if (!permission.matches(Regex("^[a-zA-Z0-9._]+$"))) return false
        return runShell("pm grant $packageName $permission")
    }

    override fun grantSpecialAppOp(packageName: String, appOp: String, mode: String): Boolean {
        if (!isValidPackageName(packageName)) return false
        if (!appOp.matches(Regex("^[A-Z0-9_]+$"))) return false
        if (mode !in setOf("allow", "ignore", "deny", "default")) return false
        return runShell("appops set $packageName $appOp $mode")
    }

    override fun allowNotificationListener(componentName: String): Boolean {
        if (!componentName.matches(Regex("^[a-zA-Z0-9._/]+$"))) return false
        return runShell("cmd notification allow_listener $componentName")
    }

    override fun destroy() {
        exitProcess(0)
    }

    private fun isValidPackageName(pkg: String): Boolean {
        return pkg.matches(Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$"))
    }

    private fun runShell(command: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }

    private fun runShellOutput(command: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val output = reader.readText().trim()
            process.waitFor()
            output
        } catch (_: Exception) {
            ""
        }
    }
}
