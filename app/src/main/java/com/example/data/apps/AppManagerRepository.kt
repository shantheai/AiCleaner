package com.example.data.apps

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageEvents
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
import com.example.domain.model.AppUsageMetricItem
import com.example.domain.model.AppsUsageOverviewSnapshot
import com.example.domain.model.DailyScreenTimeBar
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.UsageTimeframe
import com.example.utils.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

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

    /**
     * Queries real Android UsageStatsManager + NetworkStatsManager telemetry for Apps Overview:
     * - 7-day daily screen-time bars (Mo..Su)
     * - Per-app foreground screen time
     * - Per-app launch count (Times opened via UsageEvents)
     * - Per-app Wi-Fi + Mobile data usage (when accessible via NetworkStatsManager)
     */
    suspend fun loadAppsUsageOverview(
        apps: List<InstalledAppInfo>,
        timeframe: UsageTimeframe = UsageTimeframe.LAST_7D
    ): AppsUsageOverviewSnapshot = withContext(Dispatchers.IO) {
        val hasUsage = PermissionHelper.hasUsageStatsAccess(context)
        val defaultBars = buildEmpty7DayBars()
        if (!hasUsage) {
            return@withContext AppsUsageOverviewSnapshot(
                timeframe = timeframe,
                dailyBars = defaultBars,
                maxDayHours = 1f,
                hasUsagePermission = false,
                hasDataStats = false
            )
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext AppsUsageOverviewSnapshot(
                timeframe = timeframe,
                dailyBars = defaultBars,
                maxDayHours = 1f,
                hasUsagePermission = false,
                hasDataStats = false
            )

        val now = System.currentTimeMillis()
        val windowStart = now - timeframe.days.toLong() * 24L * 60L * 60L * 1000L
        val appByPkg = apps.associateBy { it.packageName }

        // 1. Daily screen-time bars (always show 7 day columns Mo..Su ending today)
        val dailyBars = queryLast7DaysScreenTimeBars(usm, now)
        val peakMs = dailyBars.maxOfOrNull { it.durationMs } ?: 0L
        val maxHours = ceil((peakMs.toDouble() / (60.0 * 60.0 * 1000.0)).coerceAtLeast(1.0)).toFloat()

        // 2. Per-app foreground screen time in selected timeframe
        val screenTimeByPkg = HashMap<String, Long>()
        try {
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, windowStart, now)
                ?: emptyList()
            for (s in stats) {
                val fg = s.totalTimeInForeground
                if (fg > 0L) {
                    screenTimeByPkg[s.packageName] = (screenTimeByPkg[s.packageName] ?: 0L) + fg
                }
            }
        } catch (_: Exception) {
            // Graceful fallback
        }

        // 3. Per-app Times Opened (ACTIVITY_RESUMED / MOVE_TO_FOREGROUND events)
        val launchCountsByPkg = HashMap<String, Int>()
        try {
            // Cap event scan to 7 days max so queryEvents remains fast and lightweight
            val eventsStart = maxOf(windowStart, now - 7L * 24L * 60L * 60L * 1000L)
            val events = usm.queryEvents(eventsStart, now)
            val event = UsageEvents.Event()
            val resumedType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            while (events != null && events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == resumedType && !event.packageName.isNullOrBlank()) {
                    val pkg = event.packageName
                    if (pkg != context.packageName) {
                        launchCountsByPkg[pkg] = (launchCountsByPkg[pkg] ?: 0) + 1
                    }
                }
            }
        } catch (_: Exception) {
            // Graceful fallback
        }

        // 4. Per-app network data drain (Wi-Fi + Cellular via NetworkStatsManager)
        val dataByPkg = queryDataUsageByPackage(apps, windowStart, now)
        val totalData = dataByPkg.values.sum()

        val allMetricItems = apps.map { app ->
            AppUsageMetricItem(
                packageName = app.packageName,
                appName = app.appName,
                screenTimeMs = screenTimeByPkg[app.packageName] ?: 0L,
                launchCount = launchCountsByPkg[app.packageName] ?: 0,
                dataBytes = dataByPkg[app.packageName] ?: 0L,
                storageBytes = app.totalReportedBytes,
                lastUsedMs = app.lastUsedMs
            )
        }

        // Also include packages seen in UsageStats that match known installed apps
        val topByOpens = allMetricItems
            .filter { it.launchCount > 0 && it.packageName in appByPkg }
            .sortedByDescending { it.launchCount }
            .take(30)

        val topByScreenTime = allMetricItems
            .filter { it.screenTimeMs > 0L && it.packageName in appByPkg }
            .sortedByDescending { it.screenTimeMs }
            .take(30)

        val topByData = allMetricItems
            .filter { it.dataBytes > 0L }
            .sortedByDescending { it.dataBytes }
            .take(30)

        AppsUsageOverviewSnapshot(
            timeframe = timeframe,
            dailyBars = dailyBars,
            maxDayHours = maxHours,
            topByOpens = topByOpens,
            topByScreenTime = topByScreenTime,
            topByData = topByData,
            totalDataBytes = totalData,
            hasUsagePermission = true,
            hasDataStats = totalData > 0L
        )
    }

    private fun buildEmpty7DayBars(): List<DailyScreenTimeBar> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, -6)
        return (0 until 7).map {
            val start = cal.timeInMillis
            val label = shortTwoLetterDay(cal.get(Calendar.DAY_OF_WEEK))
            cal.add(Calendar.DAY_OF_YEAR, 1)
            DailyScreenTimeBar(dayLabel = label, durationMs = 0L, dayStartMs = start)
        }
    }

    private fun queryLast7DaysScreenTimeBars(
        usm: UsageStatsManager,
        nowMs: Long
    ): List<DailyScreenTimeBar> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        val dayMs = 24L * 60L * 60L * 1000L
        val bars = mutableListOf<DailyScreenTimeBar>()
        for (i in 0 until 7) {
            val dayStart = cal.timeInMillis
            val dayEnd = minOf(dayStart + dayMs, nowMs)
            val label = shortTwoLetterDay(cal.get(Calendar.DAY_OF_WEEK))
            var dayTotalMs = 0L
            try {
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, dayStart, dayEnd)
                    ?: emptyList()
                for (s in stats) {
                    if (s.lastTimeUsed in dayStart..dayEnd && s.totalTimeInForeground > 0L) {
                        dayTotalMs += s.totalTimeInForeground
                    }
                }
                // Cap impossible system clock spikes at 24h per day
                dayTotalMs = dayTotalMs.coerceAtMost(dayMs)
            } catch (_: Exception) {
                dayTotalMs = 0L
            }
            bars.add(DailyScreenTimeBar(dayLabel = label, durationMs = dayTotalMs, dayStartMs = dayStart))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return bars
    }

    private fun shortTwoLetterDay(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Mo"
        Calendar.TUESDAY -> "Tu"
        Calendar.WEDNESDAY -> "We"
        Calendar.THURSDAY -> "Th"
        Calendar.FRIDAY -> "Fr"
        Calendar.SATURDAY -> "Sa"
        Calendar.SUNDAY -> "Su"
        else -> Locale.getDefault().language.take(2)
    }

    private fun queryDataUsageByPackage(
        apps: List<InstalledAppInfo>,
        startMs: Long,
        endMs: Long
    ): Map<String, Long> {
        val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
            ?: return emptyMap()
        val pm = context.packageManager
        val uidToPkg = HashMap<Int, String>()
        for (app in apps) {
            try {
                val uid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(app.packageName, PackageManager.ApplicationInfoFlags.of(0L)).uid
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(app.packageName, 0).uid
                }
                uidToPkg.putIfAbsent(uid, app.packageName)
            } catch (_: Exception) {
                // Skip unavailable package
            }
        }
        if (uidToPkg.isEmpty()) return emptyMap()

        val totalsByPkg = HashMap<String, Long>()
        val bucket = NetworkStats.Bucket()

        fun accumulate(networkType: Int) {
            try {
                val stats = nsm.querySummary(networkType, null, startMs, endMs)
                stats?.use { ns ->
                    while (ns.hasNextBucket()) {
                        ns.getNextBucket(bucket)
                        val pkg = uidToPkg[bucket.uid] ?: continue
                        val bytes = (bucket.rxBytes + bucket.txBytes).coerceAtLeast(0L)
                        if (bytes > 0L) {
                            totalsByPkg[pkg] = (totalsByPkg[pkg] ?: 0L) + bytes
                        }
                    }
                }
            } catch (_: SecurityException) {
                // Some OEMs restrict mobile stats without READ_PHONE_STATE; Wi-Fi still succeeds
            } catch (_: Exception) {
                // Ignore unsupported network type
            }
        }

        // NetworkStatsManager expects ConnectivityManager.TYPE_WIFI (1) / TYPE_MOBILE (0)
        @Suppress("DEPRECATION")
        accumulate(android.net.ConnectivityManager.TYPE_WIFI)
        @Suppress("DEPRECATION")
        accumulate(android.net.ConnectivityManager.TYPE_MOBILE)

        return totalsByPkg
    }
}
