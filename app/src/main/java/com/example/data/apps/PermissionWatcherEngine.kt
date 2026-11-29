package com.example.data.apps

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.view.accessibility.AccessibilityManager
import com.example.data.database.AppPermissionSnapshotEntity
import com.example.data.database.PermissionChangeLogEntity
import com.example.data.repository.CleanerHistoryRepository
import com.example.domain.model.HighPrivilegeAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * NEW-28 & NEW-29: Offline Permission Change Watcher & High-Privilege App Monitor.
 *
 * - Compares current installed apps' requested/granted sensitive permissions against stored Room
 *   snapshots on launch/refresh and flags newly added permissions (e.g. "App X gained READ_SMS").
 * - Audits apps holding high-privilege Android capabilities (`BIND_ACCESSIBILITY_SERVICE`,
 *   `SYSTEM_ALERT_WINDOW`, `BIND_NOTIFICATION_LISTENER_SERVICE`, `BIND_DEVICE_ADMIN`) using
 *   read-only PackageManager & AccessibilityManager queries — ZERO AccessibilityService of our own!
 */
class PermissionWatcherEngine(
    private val context: Context,
    private val historyRepository: CleanerHistoryRepository
) {

    suspend fun syncAndDetectChanges(): Int = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val previous = historyRepository.getPermissionSnapshotsOnce().associateBy { it.packageName }
        val installed = getInstalledPackagesSafe(pm)
        val now = System.currentTimeMillis()

        val currentSnapshots = mutableListOf<AppPermissionSnapshotEntity>()
        val detectedLogs = mutableListOf<PermissionChangeLogEntity>()

        for (pkgInfo in installed) {
            val appInfo = pkgInfo.applicationInfo ?: continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem || pkgInfo.packageName == context.packageName) continue

            val appName = try {
                pm.getApplicationLabel(appInfo).toString()
            } catch (_: Exception) {
                pkgInfo.packageName
            }

            val grantedSensitive = extractGrantedSensitivePermissions(pkgInfo)
            val prevSnapshot = previous[pkgInfo.packageName]
            if (prevSnapshot != null) {
                val prevSet = prevSnapshot.permissionsCsv.split(',').filter { it.isNotBlank() }.toSet()
                val added = diffAddedPermissions(prevSet, grantedSensitive)
                added.forEach { perm ->
                    detectedLogs.add(
                        PermissionChangeLogEntity(
                            packageName = pkgInfo.packageName,
                            appName = appName,
                            addedPermission = perm.substringAfterLast('.'),
                            detectedAtMs = now
                        )
                    )
                }
            }

            currentSnapshots.add(
                AppPermissionSnapshotEntity(
                    packageName = pkgInfo.packageName,
                    appName = appName,
                    permissionsCsv = grantedSensitive.sorted().joinToString(","),
                    updatedAtMs = now
                )
            )
        }

        if (currentSnapshots.isNotEmpty()) {
            historyRepository.savePermissionSnapshots(currentSnapshots)
        }
        if (detectedLogs.isNotEmpty()) {
            historyRepository.recordPermissionChanges(detectedLogs)
        }
        detectedLogs.size
    }

    /**
     * NEW-29: Read-only audit of user apps holding Accessibility, Screen Overlay, Notification Listener,
     * or Device Admin capabilities.
     */
    suspend fun auditHighPrivilegeApps(): List<HighPrivilegeAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val enabledAccessibilityPkgs = try {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                ?.mapNotNull { it.resolveInfo?.serviceInfo?.packageName }
                ?.toSet()
                ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }

        val results = mutableListOf<HighPrivilegeAppInfo>()
        for (pkgInfo in getInstalledPackagesSafe(pm)) {
            val appInfo = pkgInfo.applicationInfo ?: continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem || pkgInfo.packageName == context.packageName) continue

            val requested = pkgInfo.requestedPermissions?.toSet() ?: emptySet()
            val caps = mutableListOf<String>()
            if (pkgInfo.packageName in enabledAccessibilityPkgs) {
                caps.add("Active Accessibility Service")
            }
            if ("android.permission.SYSTEM_ALERT_WINDOW" in requested) {
                caps.add("Screen Overlay (Draw Over Apps)")
            }
            if ("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" in requested) {
                caps.add("Notification Listener")
            }
            if ("android.permission.BIND_DEVICE_ADMIN" in requested) {
                caps.add("Device Admin Capability")
            }

            if (caps.isNotEmpty()) {
                val appName = try {
                    pm.getApplicationLabel(appInfo).toString()
                } catch (_: Exception) {
                    pkgInfo.packageName
                }
                results.add(
                    HighPrivilegeAppInfo(
                        packageName = pkgInfo.packageName,
                        appName = appName,
                        capabilities = caps
                    )
                )
            }
        }
        results.sortedByDescending { it.capabilities.size }
    }

    private fun extractGrantedSensitivePermissions(pkgInfo: PackageInfo): Set<String> {
        val perms = pkgInfo.requestedPermissions ?: return emptySet()
        val flags = pkgInfo.requestedPermissionsFlags ?: return emptySet()
        val out = HashSet<String>()
        for (i in perms.indices) {
            val p = perms[i]
            val granted = i < flags.size && (flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            if (granted && p in WATCHED_PERMISSIONS) {
                out.add(p)
            }
        }
        return out
    }

    private fun getInstalledPackagesSafe(pm: PackageManager): List<PackageInfo> {
        return try {
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
            val seen = HashSet<String>()
            val packages = mutableListOf<PackageInfo>()
            for (resolve in resolveInfos) {
                val pkg = resolve.activityInfo?.packageName ?: continue
                if (!seen.add(pkg)) continue
                try {
                    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(
                            pkg,
                            PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
                    }
                    packages.add(info)
                } catch (_: Exception) {
                }
            }
            packages
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        val WATCHED_PERMISSIONS = setOf(
            "android.permission.READ_SMS",
            "android.permission.SEND_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.READ_CALL_LOG",
            "android.permission.READ_CONTACTS",
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.MANAGE_EXTERNAL_STORAGE"
        )

        /** Pure-JVM testable permission diff helper. */
        fun diffAddedPermissions(previous: Set<String>, current: Set<String>): Set<String> =
            current.filter { it !in previous }.toSet()
    }
}
