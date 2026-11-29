package com.example.data.apps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.domain.model.AppPermissionAuditInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Offline App Permission & Privacy Audit:
 * Inspects launcher apps' actually GRANTED sensitive Android permissions
 * (Camera, Microphone, Location, Contacts, SMS, Call Log, Storage/Media)
 * and calculates a transparent privacy risk score so users can revoke unnecessary permissions.
 */
class AppPermissionAuditor(private val context: Context) {

    @SuppressLint("InlinedApi")
    private val trackedPermissions = mapOf(
        Manifest.permission.CAMERA to ("Camera" to 20),
        Manifest.permission.RECORD_AUDIO to ("Microphone" to 22),
        Manifest.permission.ACCESS_FINE_LOCATION to ("Precise Location" to 22),
        Manifest.permission.ACCESS_BACKGROUND_LOCATION to ("Background Location" to 28),
        Manifest.permission.READ_CONTACTS to ("Contacts" to 18),
        Manifest.permission.READ_SMS to ("SMS Messages" to 26),
        Manifest.permission.READ_CALL_LOG to ("Call Logs" to 24),
        Manifest.permission.READ_MEDIA_IMAGES to ("Photos" to 12),
        Manifest.permission.READ_EXTERNAL_STORAGE to ("Storage" to 14),
        Manifest.permission.POST_NOTIFICATIONS to ("Notifications" to 5)
    )

    suspend fun auditInstalledApps(): List<AppPermissionAuditInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val seen = HashSet<String>()
        val auditList = mutableListOf<AppPermissionAuditInfo>()

        for (resolve in resolveInfos) {
            val pkg = resolve.activityInfo?.packageName ?: continue
            if (!seen.add(pkg)) continue
            try {
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(
                        pkg,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
                }

                val appInfo = pkgInfo.applicationInfo ?: continue
                val label = pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

                val requested = pkgInfo.requestedPermissions ?: emptyArray()
                val flags = pkgInfo.requestedPermissionsFlags ?: IntArray(0)

                val grantedSensitive = mutableListOf<String>()
                var score = 0

                for (i in requested.indices) {
                    val perm = requested[i]
                    val isGranted = i < flags.size &&
                        (flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                    if (isGranted) {
                        trackedPermissions[perm]?.let { (friendlyName, weight) ->
                            if (friendlyName !in grantedSensitive) {
                                grantedSensitive.add(friendlyName)
                                score += weight
                            }
                        }
                    }
                }

                if (grantedSensitive.isNotEmpty()) {
                    val boundedScore = score.coerceIn(0, 100)
                    val riskLabel = when {
                        boundedScore >= 60 -> "High Access"
                        boundedScore >= 30 -> "Moderate Access"
                        else -> "Low Access"
                    }
                    auditList.add(
                        AppPermissionAuditInfo(
                            packageName = pkg,
                            appName = label,
                            isSystemApp = isSystem,
                            dangerousPermissions = grantedSensitive,
                            riskScore = boundedScore,
                            riskLabel = riskLabel
                        )
                    )
                }
            } catch (_: Exception) {
                // Skip packages we cannot inspect
            }
        }

        auditList.sortedWith(
            compareByDescending<AppPermissionAuditInfo> { !it.isSystemApp }
                .thenByDescending { it.riskScore }
        )
    }
}
