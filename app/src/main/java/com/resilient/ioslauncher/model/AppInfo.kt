package com.resilient.ioslauncher.model

import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable

enum class AppCategory(val title: String) {
    SUGGESTIONS("Suggestions"),
    SOCIAL("Social"),
    PRODUCTIVITY("Productivity & Finance"),
    ENTERTAINMENT("Entertainment"),
    CREATIVITY("Creativity & Photo"),
    UTILITIES("Utilities"),
    OTHER("Other")
}

@Immutable
data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val category: AppCategory,
    val isSystemApp: Boolean = false
)

enum class IconThemeMode {
    DEFAULT,
    DARK_TINTED,
    MONO_GLASS
}

data class LauncherTweaks(
    val gridColumns: Int = 4,
    val hideLabels: Boolean = false,
    val cleanStatusBarViaShizuku: Boolean = false,
    val showDynamicIsland: Boolean = true,
    val edgeGesturesEnabled: Boolean = true,
    val iconThemeMode: IconThemeMode = IconThemeMode.DEFAULT,
    val doubleTapToLock: Boolean = true
)
