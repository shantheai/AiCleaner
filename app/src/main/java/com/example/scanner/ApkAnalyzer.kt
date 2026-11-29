package com.example.scanner

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.domain.model.ApkInstallStatus

/**
 * Inspects local .apk installer files using PackageManager.getPackageArchiveInfo
 * and compares their package name & versionCode against currently installed apps.
 */
class ApkAnalyzer(private val context: Context) {

    data class ApkAnalysisInfo(
        val packageName: String,
        val versionName: String,
        val installStatus: ApkInstallStatus,
        val statusExplanation: String
    )

    fun analyzeApk(absolutePath: String?): ApkAnalysisInfo? {
        if (absolutePath.isNullOrBlank()) return null
        val pm = context.packageManager
        return try {
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(absolutePath, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(absolutePath, 0)
            } ?: return null

            val pkgName = archiveInfo.packageName.takeIf { it.isNotBlank() } ?: return null
            val apkVersionName = archiveInfo.versionName ?: "1.0"
            val apkVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.versionCode.toLong()
            }

            val installedInfo = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkgName, 0)
                }
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }

            if (installedInfo == null) {
                ApkAnalysisInfo(
                    packageName = pkgName,
                    versionName = apkVersionName,
                    installStatus = ApkInstallStatus.NOT_INSTALLED,
                    statusExplanation = "APK installer ($pkgName v$apkVersionName) is not currently installed"
                )
            } else {
                val installedCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    installedInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    installedInfo.versionCode.toLong()
                }
                when {
                    apkVersionCode == installedCode -> ApkAnalysisInfo(
                        packageName = pkgName,
                        versionName = apkVersionName,
                        installStatus = ApkInstallStatus.ALREADY_INSTALLED,
                        statusExplanation = "Already installed (v$apkVersionName) — safe to clean obsolete installer"
                    )
                    apkVersionCode < installedCode -> ApkAnalysisInfo(
                        packageName = pkgName,
                        versionName = apkVersionName,
                        installStatus = ApkInstallStatus.OLDER_VERSION,
                        statusExplanation = "Older installer (v$apkVersionName) — newer version already installed"
                    )
                    else -> ApkAnalysisInfo(
                        packageName = pkgName,
                        versionName = apkVersionName,
                        installStatus = ApkInstallStatus.UPDATE_AVAILABLE,
                        statusExplanation = "Newer APK update (v$apkVersionName) than currently installed version"
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
