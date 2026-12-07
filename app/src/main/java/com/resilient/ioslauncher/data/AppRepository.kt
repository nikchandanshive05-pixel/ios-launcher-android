package com.resilient.ioslauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.resilient.ioslauncher.model.AppCategory
import com.resilient.ioslauncher.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    suspend fun loadLaunchableApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        resolveInfos
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val appInfo = info.activityInfo.applicationInfo
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    .ifEmpty { pkg }
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                AppInfo(
                    packageName = pkg,
                    label = label,
                    icon = icon,
                    category = categorize(pkg, appInfo),
                    isSystemApp = isSystem
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun categorize(pkg: String, appInfo: ApplicationInfo): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.ENTERTAINMENT
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.CREATIVITY
                ApplicationInfo.CATEGORY_MAPS,
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.UTILITIES
            }
        }
        val lower = pkg.lowercase()
        return when {
            lower.contains("whatsapp") || lower.contains("instagram") ||
                lower.contains("telegram") || lower.contains("snapchat") ||
                lower.contains("facebook") || lower.contains("discord") -> AppCategory.SOCIAL
            lower.contains("youtube") || lower.contains("spotify") ||
                lower.contains("netflix") || lower.contains("music") -> AppCategory.ENTERTAINMENT
            lower.contains("camera") || lower.contains("gallery") ||
                lower.contains("photos") -> AppCategory.CREATIVITY
            lower.contains("docs") || lower.contains("mail") ||
                lower.contains("calendar") || lower.contains("notes") ||
                lower.contains("bank") || lower.contains("pay") -> AppCategory.PRODUCTIVITY
            lower.contains("settings") || lower.contains("clock") ||
                lower.contains("calc") || lower.contains("files") -> AppCategory.UTILITIES
            else -> AppCategory.OTHER
        }
    }
}
