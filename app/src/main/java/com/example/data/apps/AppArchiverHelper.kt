package com.example.data.apps

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

sealed class AppArchiveOutcome {
    data object RequestedNativeArchive : AppArchiveOutcome()
    data class FallbackOpenedAppInfo(val message: String) : AppArchiveOutcome()
}

/**
 * Android 15+ (API 35+) OS-native App Archiver powered by [PackageInstaller.requestArchive].
 * Preserves user app data, credentials, and launcher icon while reclaiming APK/DEX/native-lib space.
 * Gracefully falls back to Android App Info on Android 7-14 (API 24-34) or when an app's installer
 * does not support archiving (e.g., sideloaded APKs).
 */
object AppArchiverHelper {

    private val requestCodeSeed = AtomicInteger(4200)
    private const val RECEIVER_TIMEOUT_MS = 120_000L

    fun canRequestNativeArchive(
        sdkInt: Int = Build.VERSION.SDK_INT,
        isSystemApp: Boolean,
        packageName: String,
        selfPackageName: String
    ): Boolean {
        if (sdkInt < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
        if (isSystemApp) return false
        if (packageName.isBlank() || packageName == selfPackageName) return false
        return true
    }

    fun requestArchiveOrFallback(
        context: Context,
        appManager: AppManagerRepository,
        packageName: String,
        appName: String,
        isSystemApp: Boolean,
        onStatusUpdate: (succeeded: Boolean, message: String) -> Unit
    ): AppArchiveOutcome {
        val appContext = context.applicationContext
        if (packageName == appContext.packageName) {
            return AppArchiveOutcome.FallbackOpenedAppInfo(
                "Ai Cleaner cannot archive itself."
            )
        }
        if (isSystemApp) {
            openAppInfoSafely(appContext, appManager, packageName)
            return AppArchiveOutcome.FallbackOpenedAppInfo(
                "System apps cannot be archived. Opened App Info for $appName."
            )
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            openAppInfoSafely(appContext, appManager, packageName)
            return AppArchiveOutcome.FallbackOpenedAppInfo(
                "OS-native App Archiving requires Android 15+. Opened App Info for $appName."
            )
        }

        val reqCode = requestCodeSeed.incrementAndGet()
        val action = "${appContext.packageName}.ACTION_APP_ARCHIVE_STATUS.$reqCode"
        val mainHandler = Handler(Looper.getMainLooper())
        val unregistered = AtomicBoolean(false)

        lateinit var receiver: BroadcastReceiver
        val cleanupReceiver = Runnable {
            if (unregistered.compareAndSet(false, true)) {
                try {
                    appContext.unregisterReceiver(receiver)
                } catch (_: Exception) {
                    // Already unregistered
                }
            }
        }

        receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val status = intent.getIntExtra(
                    PackageInstaller.EXTRA_STATUS,
                    PackageInstaller.STATUS_FAILURE
                )
                when (status) {
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        val confirmIntent = IntentCompat.getParcelableExtra(
                            intent,
                            Intent.EXTRA_INTENT,
                            Intent::class.java
                        )
                        if (confirmIntent != null) {
                            confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try {
                                appContext.startActivity(confirmIntent)
                            } catch (_: Exception) {
                                mainHandler.removeCallbacks(cleanupReceiver)
                                cleanupReceiver.run()
                                openAppInfoSafely(appContext, appManager, packageName)
                                onStatusUpdate(
                                    false,
                                    "Could not open Android archive prompt for $appName — opened App Info instead."
                                )
                            }
                        } else {
                            mainHandler.removeCallbacks(cleanupReceiver)
                            cleanupReceiver.run()
                            openAppInfoSafely(appContext, appManager, packageName)
                            onStatusUpdate(
                                false,
                                "Archive confirmation unavailable for $appName — opened App Info."
                            )
                        }
                    }

                    PackageInstaller.STATUS_SUCCESS -> {
                        mainHandler.removeCallbacks(cleanupReceiver)
                        cleanupReceiver.run()
                        onStatusUpdate(
                            true,
                            "Archived $appName — app data & icon preserved while freeing APK space."
                        )
                    }

                    PackageInstaller.STATUS_FAILURE_ABORTED -> {
                        mainHandler.removeCallbacks(cleanupReceiver)
                        cleanupReceiver.run()
                        onStatusUpdate(false, "Archiving canceled for $appName.")
                    }

                    else -> {
                        mainHandler.removeCallbacks(cleanupReceiver)
                        cleanupReceiver.run()
                        val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                        openAppInfoSafely(appContext, appManager, packageName)
                        val reason = if (!detail.isNullOrBlank()) {
                            "OS archiving unavailable for $appName ($detail) — opened App Info."
                        } else {
                            "OS archiving is not supported by $appName's installer — opened App Info."
                        }
                        onStatusUpdate(false, reason)
                    }
                }
            }
        }

        return try {
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                IntentFilter(action),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            mainHandler.postDelayed(cleanupReceiver, RECEIVER_TIMEOUT_MS)

            // Explicit intent targeting our own package is required for FLAG_MUTABLE on Android 14+
            val statusIntent = Intent(action).setPackage(appContext.packageName)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            val statusPendingIntent = PendingIntent.getBroadcast(
                appContext,
                reqCode,
                statusIntent,
                flags
            )
            appContext.packageManager.packageInstaller.requestArchive(
                packageName,
                statusPendingIntent.intentSender
            )
            AppArchiveOutcome.RequestedNativeArchive
        } catch (_: PackageManager.NameNotFoundException) {
            mainHandler.removeCallbacks(cleanupReceiver)
            cleanupReceiver.run()
            AppArchiveOutcome.FallbackOpenedAppInfo(
                "$appName is no longer installed."
            )
        } catch (_: Exception) {
            mainHandler.removeCallbacks(cleanupReceiver)
            cleanupReceiver.run()
            openAppInfoSafely(appContext, appManager, packageName)
            AppArchiveOutcome.FallbackOpenedAppInfo(
                "OS archiving unavailable for $appName — opened App Info instead."
            )
        }
    }

    private fun openAppInfoSafely(
        context: Context,
        appManager: AppManagerRepository,
        packageName: String
    ) {
        try {
            context.startActivity(appManager.createAppInfoIntent(packageName))
        } catch (_: Exception) {
            // Ignore if settings activity cannot be resolved
        }
    }
}
