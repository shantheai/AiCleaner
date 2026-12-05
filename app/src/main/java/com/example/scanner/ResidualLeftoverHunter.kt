package com.example.scanner

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import com.example.data.database.WhitelistEntity
import com.example.domain.model.ResidualFolderInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Residual App Leftover Hunter:
 * Scans Android/media/<package.name> and known app-named folders in shared storage,
 * cross-referencing against multi-signal package checks (launcher queries, getInstalledPackages,
 * direct getPackageInfo, and 90-day UsageStatsManager history) plus system package prefix guards.
 *
 * Visibility note: On Android 11+ without `QUERY_ALL_PACKAGES`, if Usage Access is not granted,
 * an installed non-launcher app invisible to `<queries>` and absent from usage stats can still
 * appear as a candidate. For that reason leftover cleanup is strictly manual-confirm and always
 * honors Protected Whitelist rules.
 */
class ResidualLeftoverHunter(private val context: Context) {

    suspend fun findResidualFolders(
        whitelistRules: List<WhitelistEntity> = emptyList()
    ): List<ResidualFolderInfo> = withContext(Dispatchers.IO) {
        val installedPkgs = getInstalledPackageNames()
        if (installedPkgs.isEmpty()) return@withContext emptyList()

        val root = Environment.getExternalStorageDirectory()
        val findings = mutableListOf<ResidualFolderInfo>()

        // 1. Check Android/media/<package.name> folders (strict multi-segment package pattern only)
        val mediaRoot = File(root, "Android/media")
        if (mediaRoot.exists() && mediaRoot.isDirectory) {
            mediaRoot.listFiles()?.forEach { child ->
                val pkgName = child.name
                if (child.isDirectory &&
                    isValidPackageFolderName(pkgName) &&
                    !isSystemPackageName(pkgName) &&
                    pkgName !in installedPkgs &&
                    !isPackageDirectlyInstalled(pkgName) &&
                    isSafeResidualTargetPath(child.absolutePath, storageRoot = root, whitelistRules = whitelistRules)
                ) {
                    val (count, bytes) = measureFolder(child)
                    if (count > 0 || bytes > 0L) {
                        findings.add(
                            ResidualFolderInfo(
                                folderPath = child.absolutePath,
                                displayName = "Android/media/$pkgName",
                                suspectedPackage = pkgName,
                                fileCount = count,
                                totalBytes = bytes
                            )
                        )
                    }
                }
            }
        }

        // 2. Secondary legacy root-folder hints (durable Android/media/<package> above is primary).
        //    Each hint is verified against installed packages, getPackageInfo, whitelist rules, and isSafeResidualTargetPath.
        val legacyRootAppHints = mapOf(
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

        for ((folderName, expectedPkg) in legacyRootAppHints) {
            if (isSystemPackageName(expectedPkg) ||
                expectedPkg in installedPkgs ||
                isPackageDirectlyInstalled(expectedPkg)
            ) continue
            val folder = File(root, folderName)
            if (folder.exists() &&
                folder.isDirectory &&
                isSafeResidualTargetPath(folder.absolutePath, storageRoot = root, whitelistRules = whitelistRules)
            ) {
                val (count, bytes) = measureFolder(folder)
                if (count > 0 && bytes > 0L) {
                    findings.add(
                        ResidualFolderInfo(
                            folderPath = folder.absolutePath,
                            displayName = "$folderName (legacy folder)",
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

    /**
     * Multi-signal installed package enumeration:
     * Combines launcher activities, PackageManager visible packages, and recent UsageStatsManager
     * packages (when Usage Access is granted) so active non-launcher apps and background services
     * are never falsely treated as uninstalled. Aborts (returns emptySet) if PackageManager fails.
     */
    private fun getInstalledPackageNames(): Set<String> {
        return try {
            val pm = context.packageManager
            val packages = HashSet<String>()
            packages.add(context.packageName)

            val launcherIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
            resolveInfos.mapNotNullTo(packages) { it.activityInfo?.packageName }

            // Also include any packages visible to getInstalledPackages (covers services/providers on API < 30 & visible pkgs on API 30+)
            try {
                val installed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledPackages(0)
                }
                installed.mapNotNullTo(packages) { it.packageName }
            } catch (_: Exception) {
                // Best-effort supplemental signal
            }

            // Also include any packages seen in UsageStatsManager over the last 90 days if granted
            try {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager
                if (usm != null) {
                    val now = System.currentTimeMillis()
                    val stats = usm.queryUsageStats(
                        android.app.usage.UsageStatsManager.INTERVAL_DAILY,
                        now - 90L * 24L * 60L * 60L * 1000L,
                        now
                    )
                    stats?.mapNotNullTo(packages) { it.packageName }
                }
            } catch (_: Exception) {
                // Usage Access not granted; skip safely
            }

            packages
        } catch (_: Exception) {
            emptySet()
        }
    }

    /**
     * Direct per-candidate PackageManager lookup so background-only or non-launcher packages
     * that respond to getPackageInfo / getApplicationInfo are never misflagged as uninstalled.
     */
    private fun isPackageDirectlyInstalled(packageName: String): Boolean {
        val pm = context.packageManager
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            // Fail-safe: treat uncertain lookup errors as installed to avoid false positives
            true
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
        // Requires at least 3 dot-separated Java/Android package segments (e.g. com.vendor.app)
        private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*){2,}$")

        private val PROTECTED_ROOT_DIRS = setOf(
            "dcim", "pictures", "movies", "music", "download", "downloads",
            "documents", "alarms", "notifications", "ringtones", "podcasts",
            "audiobooks", "recordings", "android", "ai_cleaner_trash", ".ai_cleaner_trash"
        )

        private val SYSTEM_PACKAGE_PREFIXES = listOf(
            "android.",
            "com.android.",
            "com.google.android.",
            "com.qualcomm.",
            "com.mediatek.",
            "com.samsung.android.",
            "com.sec.android."
        )

        fun isValidPackageFolderName(name: String): Boolean = PACKAGE_NAME_REGEX.matches(name)

        fun isSystemPackageName(packageName: String): Boolean {
            val lower = packageName.lowercase(Locale.US)
            return lower == "android" || SYSTEM_PACKAGE_PREFIXES.any { lower.startsWith(it) }
        }

        fun isSafeResidualTargetPath(
            folderPath: String,
            storageRoot: File? = try { Environment.getExternalStorageDirectory() } catch (_: Exception) { null },
            whitelistRules: List<WhitelistEntity> = emptyList()
        ): Boolean {
            if (folderPath.isBlank()) return false
            if (StorageScannerEngine.matchesWhitelistPath(folderPath, whitelistRules)) return false
            val target = File(folderPath)
            val canonicalTarget = try { target.canonicalFile } catch (_: Exception) { return false }
            val canonicalRoot = try { storageRoot?.canonicalFile } catch (_: Exception) { null } ?: return false
            val rootPath = canonicalRoot.path.trimEnd(File.separatorChar) + File.separatorChar
            if (!canonicalTarget.path.startsWith(rootPath)) return false

            val relative = canonicalTarget.path.removePrefix(rootPath).lowercase(Locale.US)
            if (relative.isBlank()) return false
            val firstSegment = relative.substringBefore(File.separatorChar)
            if (firstSegment in PROTECTED_ROOT_DIRS) {
                // Only allow Android/media/<valid.non-system.package.name> inside Android/
                if (firstSegment == "android") {
                    val mediaPrefix = "android${File.separatorChar}media${File.separatorChar}"
                    if (!relative.startsWith(mediaPrefix)) return false
                    val pkgSegment = relative.removePrefix(mediaPrefix).substringBefore(File.separatorChar)
                    return isValidPackageFolderName(pkgSegment) && !isSystemPackageName(pkgSegment)
                }
                return false
            }
            return true
        }

        suspend fun deleteResidualFolder(
            folderPath: String,
            whitelistRules: List<WhitelistEntity> = emptyList()
        ): Pair<Int, Long> = withContext(Dispatchers.IO) {
            if (!isSafeResidualTargetPath(folderPath, whitelistRules = whitelistRules)) {
                return@withContext 0 to 0L
            }
            val dir = File(folderPath)
            if (!dir.exists() || !dir.isDirectory) return@withContext 0 to 0L
            var removed = 0
            var freed = 0L
            dir.walkBottomUp().forEach { node ->
                if (StorageScannerEngine.matchesWhitelistPath(node.absolutePath, whitelistRules)) {
                    return@forEach
                }
                if (node.isFile) {
                    val sz = node.length()
                    if (node.delete()) {
                        removed++
                        freed += sz
                    }
                } else if (node.isDirectory) {
                    if (node.listFiles()?.isEmpty() == true) {
                        node.delete()
                    }
                }
            }
            removed to freed
        }
    }
}
