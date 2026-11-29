package com.example.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.data.storage.DeviceStorageProvider
import com.example.utils.FormatUtils

/**
 * Android Quick Settings Tile ("AI Cleaner Scan"):
 * Displays live device storage usage % directly in the notification shade
 * and launches a 1-tap Smart Scan when tapped.
 */
class QuickCleanTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_QUICK_SCAN
            putExtra(EXTRA_TRIGGER_SCAN, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pendingIntent = PendingIntent.getActivity(
                    this,
                    9012,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pendingIntent)
            } else {
                startActivityAndCollapseLegacy(intent)
            }
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun startActivityAndCollapseLegacy(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        try {
            val summary = DeviceStorageProvider(applicationContext).getDeviceStorageSummary()
            tile.label = "AI Cleaner"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "${summary.usedPercent}% used • ${FormatUtils.formatBytes(summary.freeBytes)} free"
            }
            tile.state = if (summary.usedPercent >= 85) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.updateTile()
        } catch (_: Exception) {
            tile.label = "AI Cleaner"
            tile.state = Tile.STATE_INACTIVE
            tile.updateTile()
        }
    }

    companion object {
        const val ACTION_QUICK_SCAN = "com.example.action.QUICK_SCAN_TILE"
        const val EXTRA_TRIGGER_SCAN = "extra_trigger_scan"
    }
}
