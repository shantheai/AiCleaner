package com.example.scanner

import com.example.domain.model.HeavyForgottenApp
import com.example.domain.model.InstalledAppInfo

/**
 * Pure-JVM evaluator for the "Heavy + Forgotten" App Card.
 * Combines existing InstalledAppInfo storage size and UsageStats last-used timestamps
 * to surface user-installed apps untouched for 90+ days ranked by largest storage footprint.
 */
object HeavyForgottenAppEvaluator {

    const val FORGOTTEN_DAYS_THRESHOLD = 90
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun findHeavyForgottenApps(
        installedApps: List<InstalledAppInfo>,
        nowMs: Long = System.currentTimeMillis(),
        daysThreshold: Int = FORGOTTEN_DAYS_THRESHOLD
    ): List<HeavyForgottenApp> {
        if (installedApps.isEmpty()) return emptyList()
        return installedApps
            .asSequence()
            .filter { app ->
                !app.isSystemApp &&
                    app.lastUsedMs > 0L &&
                    app.totalReportedBytes > 0L &&
                    nowMs > app.lastUsedMs
            }
            .mapNotNull { app ->
                val daysUnused = ((nowMs - app.lastUsedMs) / DAY_MS).toInt()
                if (daysUnused >= daysThreshold) {
                    HeavyForgottenApp(app = app, daysUnused = daysUnused)
                } else {
                    null
                }
            }
            .sortedWith(
                compareByDescending<HeavyForgottenApp> { it.app.totalReportedBytes }
                    .thenByDescending { it.daysUnused }
            )
            .toList()
    }
}
