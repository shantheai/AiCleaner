package com.example.data.apps

import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.domain.model.InstalledAppInfo
import com.example.utils.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AppManagerRepository(private val context: Context) {

    private val iconCache = LruCache<String, ImageBitmap>(256)

    fun loadAppIconBitmap(packageName: String): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        return try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bmp = drawable.toBitmap(width = 96, height = 96).asImageBitmap()
            iconCache.put(packageName, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val hasUsageStats = PermissionHelper.hasUsageStatsAccess(context)
        val storageStatsManager = if (hasUsageStats && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        } else {
            null
        }

        val lastUsedByPackage = queryLastUsedMap(hasUsageStats)

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val seen = HashSet<String>()
        val result = mutableListOf<InstalledAppInfo>()

        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (!seen.add(pkg)) continue
            try {
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(pkg, 0)
                }
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }

                val label = pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                var apkSize = calculateApkBundleSize(appInfo)
                var dataBytes: Long? = null
                var cacheBytes: Long? = null

                if (storageStatsManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        val stats = storageStatsManager.queryStatsForPackage(
                            StorageManager.UUID_DEFAULT,
                            pkg,
                            Process.myUserHandle()
                        )
                        apkSize = stats.appBytes.coerceAtLeast(apkSize)
                        cacheBytes = stats.cacheBytes
                        dataBytes = (stats.dataBytes - stats.cacheBytes).coerceAtLeast(0L)
                    } catch (_: Exception) {
                        // Fall back cleanly to APK size
                    }
                }

                result.add(
                    InstalledAppInfo(
                        packageName = pkg,
                        appName = label,
                        versionName = pkgInfo.versionName ?: "1.0",
                        apkSizeBytes = apkSize,
                        appDataBytes = dataBytes,
                        cacheBytes = cacheBytes,
                        isSystemApp = isSystem,
                        lastUpdatedMs = pkgInfo.lastUpdateTime,
                        lastUsedMs = lastUsedByPackage[pkg] ?: 0L
                    )
                )
            } catch (_: Exception) {
                // Skip packages that cannot be queried
            }
        }
        result.sortedByDescending { it.totalReportedBytes }
    }

    private fun queryLastUsedMap(hasUsageStats: Boolean): Map<String, Long> {
        if (!hasUsageStats) return emptyMap()
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return emptyMap()
            val now = System.currentTimeMillis()
            val oneYearAgo = now - 365L * 24L * 60L * 60L * 1000L
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_YEARLY, oneYearAgo, now)
                ?: return emptyMap()
            val map = HashMap<String, Long>()
            for (s in stats) {
                val prev = map[s.packageName] ?: 0L
                if (s.lastTimeUsed > prev) {
                    map[s.packageName] = s.lastTimeUsed
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun calculateApkBundleSize(appInfo: ApplicationInfo): Long {
        var total = 0L
        appInfo.publicSourceDir?.let { path ->
            val file = File(path)
            if (file.exists()) total += file.length()
        }
        appInfo.splitPublicSourceDirs?.forEach { splitPath ->
            val file = File(splitPath)
            if (file.exists()) total += file.length()
        }
        if (total == 0L && appInfo.sourceDir != null) {
            val file = File(appInfo.sourceDir)
            if (file.exists()) total += file.length()
        }
        return total
    }

    fun loadAppIcon(packageName: String): Drawable? {
        return try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (_: Exception) {
            null
        }
    }

    fun createAppInfoIntent(packageName: String): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createUninstallIntent(packageName: String): Intent {
        return Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
