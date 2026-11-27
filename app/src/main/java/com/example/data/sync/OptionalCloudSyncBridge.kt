package com.example.data.sync

import com.example.domain.model.RetentionStats

/**
 * Future-ready modular cloud integration boundary.
 *
 * AI Cleaner launches with a strict zero-network posture (no INTERNET permission in the manifest)
 * so Google Play Data Safety remains completely transparent ("No data collected or shared").
 * When optional cloud backup, cross-device streaks, or Firebase sync is enabled in a future release,
 * a Firebase-backed implementation can replace [LocalOnlyCloudSyncBridge] without changing UI or ViewModel flows.
 */
interface OptionalCloudSyncBridge {
    val isCloudSyncAvailable: Boolean
    val providerLabel: String

    suspend fun syncRetentionStats(stats: RetentionStats): Boolean
}

class LocalOnlyCloudSyncBridge : OptionalCloudSyncBridge {
    override val isCloudSyncAvailable: Boolean = false
    override val providerLabel: String = "Local-Only (Zero-Network Launch Mode)"

    override suspend fun syncRetentionStats(stats: RetentionStats): Boolean {
        // Intentionally no-op while operating in zero-network offline posture.
        return true
    }
}
