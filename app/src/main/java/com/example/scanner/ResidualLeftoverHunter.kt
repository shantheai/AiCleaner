package com.example.scanner

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import com.example.domain.model.ResidualFolderInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Residual App Leftover Hunter:
 * Scans Android/media/<package.name> and known app-named folders in shared storage,
 * cross-referencing against installed packages to highlight orphaned leftover folders
 * left behind by uninstalled apps (always requires manual user confirmation to clean).
 */
class ResidualLeftoverHunter(private val context: Context) {

    suspend fun findResidualFolders(): List<ResidualFolderInfo> = withContext(Dispatchers.IO) {
        val installedPkgs = getInstalledPackageNames()
        if (installedPkgs.isEmpty()) return@withContext emptyList()

        val root = Environment.getExternalStorageDirectory()
        val findings = mutableListOf<ResidualFolderInfo>()

        // 1. Check Android/media/<package.name> folders
        val mediaRoot = File(root, "Android/media")
        if (mediaRoot.exists() && mediaRoot.isDirectory) {
            mediaRoot.listFiles()?.forEach { child ->
                if (child.isDirectory && child.name.contains('.') && child.name !in installedPkgs) {
                    val (count, bytes) = measureFolder(child)
                    if (count > 0 || bytes > 0L) {
                        findings.add(
                            ResidualFolderInfo(
                                folderPath = child.absolutePath,
                                displayName = "Android/media/${child.name}",
                                suspectedPackage = child.name,
                                fileCount = count,
                                totalBytes = bytes
                            )
                        )
                    }
                }
            }
        }

        // 2. Check known third-party root app directories if corresponding package isn't installed
        val knownRootAppFolders = mapOf(
            "SHAREit" to "com.lenovo.anyshare.gps",
            "Xender" to "cn.xender",
            "VidMate" to "com.nemo.vidmate",
            "Snaptube" to "com.snaptube.premium",
            "UCBrowser" to "com.UCMobile.intl",
            "UCDownloads" to "com.UCMobile.intl",
            "MXShare" to "com.mxtech.videoplayer.ad",
            "InShot" to "com.camerasideas.instashot",
            "CapCut" to "com.lemon.lvoverseas",
            "PicsArt" to "com.picsart.studio"
        )

        for ((folderName, expectedPkg) in knownRootAppFolders) {
            if (expectedPkg in installedPkgs) continue
            val folder = File(root, folderName)
            if (folder.exists() && folder.isDirectory) {
                val (count, bytes) = measureFolder(folder)
                if (count > 0 && bytes > 0L) {
                    findings.add(
                        ResidualFolderInfo(
                            folderPath = folder.absolutePath,
                            displayName = folderName,
                            suspectedPackage = expectedPkg,
                            fileCount = count,
                            totalBytes = bytes
                        )
                    )
                }
            }
        }

        findings.sortedByDescending { it.totalBytes }
    }

    private fun getInstalledPackageNames(): Set<String> {
        return try {
            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
            resolveInfos.mapNotNull { it.activityInfo?.packageName }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun measureFolder(dir: File, maxDepth: Int = 4): Pair<Int, Long> {
        var count = 0
        var bytes = 0L
        fun walk(current: File, depth: Int) {
            if (depth > maxDepth) return
            val children = current.listFiles() ?: return
            for (c in children) {
                if (c.isFile) {
                    count++
                    bytes += c.length()
                } else if (c.isDirectory) {
                    walk(c, depth + 1)
                }
            }
        }
        walk(dir, 0)
        return count to bytes
    }

    companion object {
        suspend fun deleteResidualFolder(folderPath: String): Pair<Int, Long> = withContext(Dispatchers.IO) {
            val dir = File(folderPath)
            if (!dir.exists()) return@withContext 0 to 0L
            var removed = 0
            var freed = 0L
            dir.walkBottomUp().forEach { node ->
                if (node.isFile) {
                    val sz = node.length()
                    if (node.delete()) {
                        removed++
                        freed += sz
                    }
                } else if (node.isDirectory) {
                    node.delete()
                }
            }
            removed to freed
        }
    }
}
