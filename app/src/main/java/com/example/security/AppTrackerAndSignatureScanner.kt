package com.example.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.domain.model.ApkSignatureReport
import com.example.domain.model.ScannedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

/**
 * Purely offline Android APK Signing Certificate Verifier (Zero Internet):
 * Uses standard PackageManager signing metadata (GET_SIGNING_CERTIFICATES / GET_SIGNATURES)
 * to compute SHA-256 X.509 certificate fingerprints, highlight Android Debug keys, and flag
 * signature mismatches between scanned .apk files and currently installed versions.
 * Never opens or inspects other installed apps' DEX bytecode archives.
 */
class AppTrackerAndSignatureScanner(private val context: Context) {

    companion object {
        fun formatSha256ColonHex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString(":") { "%02X".format(it) }
        }
    }

    /**
     * Verifies signing certificates of downloaded/leftover .apk files AND checks installed user apps
     * via standard PackageManager signing APIs.
     */
    suspend fun verifyApkAndAppSignatures(
        scannedApkFiles: List<ScannedFile>,
        maxInstalledFallback: Int = 20
    ): List<ApkSignatureReport> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val results = mutableListOf<ApkSignatureReport>()

        // 1. Inspect every leftover .apk file found in user-granted folders
        for (apk in scannedApkFiles.take(30)) {
            currentCoroutineContext().ensureActive()
            val path = apk.absolutePath ?: continue
            val diskFile = File(path)
            if (!diskFile.exists() || !diskFile.canRead()) continue

            val archiveInfo = getArchiveSignaturePackageInfo(pm, path)
            val certBytes = extractFirstSignerBytes(archiveInfo)
            if (archiveInfo != null && certBytes != null) {
                val sha = formatSha256ColonHex(certBytes)
                val subject = parseX509Subject(certBytes)
                val isDebug = subject.contains("Android Debug", ignoreCase = true)

                val installedInfo = getInstalledSignaturePackageInfo(pm, archiveInfo.packageName)
                val installedBytes = extractFirstSignerBytes(installedInfo)
                val installedSha = installedBytes?.let { formatSha256ColonHex(it) }
                val mismatch = installedSha != null && installedSha != sha

                val statusNote = when {
                    mismatch -> "WARNING: Signature MISMATCH with installed app! Could be a modified/repacked APK."
                    isDebug -> "Signed with Android Debug test key — not an official Play Store release."
                    installedSha != null -> "Verified: Matches currently installed app certificate."
                    else -> "Valid X.509 signing certificate (not currently installed)."
                }

                results.add(
                    ApkSignatureReport(
                        label = apk.name,
                        packageName = archiveInfo.packageName,
                        sourcePath = path,
                        sha256Fingerprint = sha,
                        subjectDn = subject,
                        isDebugSigned = isDebug,
                        isInstalledMismatch = mismatch,
                        statusNote = statusNote
                    )
                )
            }
        }

        // 2. Audit installed user apps' signing certificates via PackageManager metadata
        val launchIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launchIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launchIntent, 0)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val installedPkgs = resolved.mapNotNull { it.activityInfo?.packageName }.distinct().take(maxInstalledFallback)
        for (pkg in installedPkgs) {
            currentCoroutineContext().ensureActive()
            val pkgInfo = getInstalledSignaturePackageInfo(pm, pkg) ?: continue
            val appInfo = pkgInfo.applicationInfo ?: continue
            if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 && pkg != context.packageName) continue
            val certBytes = extractFirstSignerBytes(pkgInfo) ?: continue
            val sha = formatSha256ColonHex(certBytes)
            val subject = parseX509Subject(certBytes)
            val isDebug = subject.contains("Android Debug", ignoreCase = true)
            val appName = pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }

            results.add(
                ApkSignatureReport(
                    label = "$appName (Installed)",
                    packageName = pkg,
                    sourcePath = "",
                    sha256Fingerprint = sha,
                    subjectDn = subject,
                    isDebugSigned = isDebug,
                    isInstalledMismatch = false,
                    statusNote = if (isDebug) "Debug-signed developer build." else "Signed release certificate verified."
                )
            )
        }

        results.sortedWith(
            compareByDescending<ApkSignatureReport> { it.isInstalledMismatch }
                .thenByDescending { it.isDebugSigned }
        )
    }

    @Suppress("DEPRECATION")
    private fun getArchiveSignaturePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkPath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledSignaturePackageInfo(pm: PackageManager, pkg: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    pkg,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun extractFirstSignerBytes(pkgInfo: PackageInfo?): ByteArray? {
        if (pkgInfo == null) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pkgInfo.signingInfo
                val signers = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                signers?.firstOrNull()?.toByteArray()
            } else {
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseX509Subject(certBytes: ByteArray): String {
        return try {
            val cf = CertificateFactory.getInstance("X.509")
            val cert = cf.generateCertificate(ByteArrayInputStream(certBytes)) as? X509Certificate
            cert?.subjectX500Principal?.name ?: "X.509 Certificate"
        } catch (_: Exception) {
            "X.509 Certificate"
        }
    }
}
