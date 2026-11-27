package com.example.data.apps

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Local APK Extractor & Backup Engine:
 * Copies an installed app's public base APK to Download/AICleaner_APK_Backups/
 * so users can back up important apps before uninstalling them to free space.
 */
class ApkExtractorEngine(private val context: Context) {

    suspend fun extractApk(packageName: String, appName: String, versionName: String): Pair<Boolean, String> =
        withContext(Dispatchers.IO) {
            try {
                val pm = context.packageManager
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(packageName, 0)
                }

                val srcPath = appInfo.publicSourceDir ?: appInfo.sourceDir
                    ?: return@withContext false to "APK source path unavailable for $appName."
                val srcFile = File(srcPath)
                if (!srcFile.exists() || !srcFile.canRead()) {
                    return@withContext false to "Android restricts reading APK for $appName."
                }

                val safeName = appName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(36)
                val safeVer = versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(18)

                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val backupDir = File(downloadsDir, "AICleaner_APK_Backups").apply { mkdirs() }
                val destDir = if (backupDir.exists() && backupDir.canWrite()) {
                    backupDir
                } else {
                    File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "APK_Backups").apply { mkdirs() }
                }

                val destFile = File(destDir, "${safeName}_v${safeVer}.apk")
                srcFile.inputStream().use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
                true to "Backed up APK to ${destFile.parentFile?.name}/${destFile.name}"
            } catch (e: Exception) {
                false to "APK backup failed: ${e.localizedMessage ?: "Storage permission needed"}"
            }
        }
}
