package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.domain.model.CacheClearSessionState
import com.example.domain.model.InstalledAppInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * P0-2 & NEW-27: Honest Guided Cache Clean Coordinator + Browser & Social Cache Shortcuts.
 *
 * Honesty & Platform Compliance:
 * - Stock Android does NOT provide any public API to clear another app's cache programmatically.
 * - ZERO AccessibilityService, ZERO root/su execution, ZERO deprecated/hidden cache-clearing APIs,
 *   and ZERO fake progress claims.
 * - Opens each app's official Android App Info screen (`ACTION_APPLICATION_DETAILS_SETTINGS`) so
 *   the user can tap "Storage & cache -> Clear cache" directly with full control.
 */
object CacheClearCoordinator {

    data class QueueEntry(
        val packageName: String,
        val appName: String,
        val expectedCacheBytes: Long
    )

    data class PopularAppShortcut(
        val displayName: String,
        val packageName: String,
        val category: String
    )

    /** NEW-27: Popular Browser & Social app shortcuts (only shown if actually installed on device). */
    val popularBrowserAndSocialApps: List<PopularAppShortcut> = listOf(
        PopularAppShortcut("Chrome", "com.android.chrome", "Browser"),
        PopularAppShortcut("Firefox", "org.mozilla.firefox", "Browser"),
        PopularAppShortcut("Edge", "com.microsoft.emmx", "Browser"),
        PopularAppShortcut("WhatsApp", "com.whatsapp", "Social"),
        PopularAppShortcut("Telegram", "org.telegram.messenger", "Social"),
        PopularAppShortcut("YouTube", "com.google.android.youtube", "Video"),
        PopularAppShortcut("Instagram", "com.instagram.android", "Social"),
        PopularAppShortcut("Facebook", "com.facebook.katana", "Social")
    )

    private val _sessionState = MutableStateFlow(CacheClearSessionState())
    val sessionState: StateFlow<CacheClearSessionState> = _sessionState.asStateFlow()

    private val queue: ArrayDeque<QueueEntry> = ArrayDeque()
    private var currentTarget: QueueEntry? = null

    /**
     * Opens official Android Storage Settings so the user can review cached space in system settings.
     */
    fun openAndroidStorageSettings(context: Context): String {
        return try {
            val intent = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened Android Storage Settings — review and clear app caches there."
        } catch (_: Exception) {
            "Could not open Android Storage Settings. Use Guided Cache Clean below."
        }
    }

    /**
     * Opens a specific app's official Android Settings page so the user can tap Clear Cache.
     */
    fun openAppSettingsForCache(context: Context, packageName: String, appName: String): String {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened Android Settings for $appName — tap Storage & cache → Clear cache."
        } catch (_: Exception) {
            "Could not open Android Settings for $appName."
        }
    }

    /**
     * Starts a user-paced Guided Cache Clean Queue for top cache-using apps.
     * Each step opens Android App Info and waits for the user to return and tap Next.
     */
    @Synchronized
    fun startGuidedQueue(context: Context, apps: List<InstalledAppInfo>): Boolean {
        val ownPkg = context.packageName
        val candidates = apps
            .filter { it.packageName != ownPkg }
            .let { list ->
                val withCache = list.filter { (it.cacheBytes ?: 0L) >= 256L * 1024L }
                if (withCache.isNotEmpty()) {
                    withCache.sortedByDescending { it.cacheBytes ?: 0L }.take(20)
                } else {
                    list.filter { !it.isSystemApp }.sortedByDescending { it.totalReportedBytes }.take(15)
                }
            }

        if (candidates.isEmpty()) {
            _sessionState.value = CacheClearSessionState(
                isRunning = false,
                lastSummaryMessage = "No installed user apps found for Guided Cache Clean."
            )
            return false
        }

        queue.clear()
        candidates.forEach {
            queue.addLast(
                QueueEntry(
                    packageName = it.packageName,
                    appName = it.appName,
                    expectedCacheBytes = it.cacheBytes ?: 0L
                )
            )
        }

        val first = queue.removeFirst()
        currentTarget = first
        _sessionState.value = CacheClearSessionState(
            isRunning = true,
            totalApps = candidates.size,
            processedApps = 0,
            clearedApps = 0,
            estimatedCacheFreedBytes = 0L,
            currentAppName = first.appName,
            currentPackageName = first.packageName,
            lastSummaryMessage = null
        )

        openAppDetails(context, first.packageName)
        return true
    }

    @Synchronized
    fun advanceGuidedQueue(context: Context, markedCleared: Boolean) {
        val prev = currentTarget
        if (prev != null) {
            _sessionState.update { state ->
                state.copy(
                    processedApps = (state.processedApps + 1).coerceAtMost(state.totalApps),
                    clearedApps = if (markedCleared) state.clearedApps + 1 else state.clearedApps,
                    estimatedCacheFreedBytes = if (markedCleared) {
                        state.estimatedCacheFreedBytes + prev.expectedCacheBytes
                    } else {
                        state.estimatedCacheFreedBytes
                    }
                )
            }
        }

        if (queue.isEmpty()) {
            finishQueue(stoppedByUser = false)
            return
        }

        val next = queue.removeFirst()
        currentTarget = next
        _sessionState.update {
            it.copy(
                currentAppName = next.appName,
                currentPackageName = next.packageName
            )
        }
        openAppDetails(context, next.packageName)
    }

    @Synchronized
    fun stopSession() {
        if (!_sessionState.value.isRunning) return
        finishQueue(stoppedByUser = true)
    }

    private fun finishQueue(stoppedByUser: Boolean) {
        queue.clear()
        currentTarget = null
        val current = _sessionState.value
        val msg = if (stoppedByUser) {
            "Guided Cache Clean paused after reviewing ${current.processedApps}/${current.totalApps} apps."
        } else {
            "Guided Cache Clean finished! Reviewed ${current.processedApps} apps (${current.clearedApps} marked cleared in Android Settings)."
        }
        _sessionState.value = current.copy(
            isRunning = false,
            currentAppName = "",
            currentPackageName = "",
            lastSummaryMessage = msg
        )
    }

    private fun openAppDetails(context: Context, packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Safe ignore
        }
    }
}
