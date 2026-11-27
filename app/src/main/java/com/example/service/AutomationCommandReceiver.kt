package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * NEW-39: Opt-in Tasker / Automation BroadcastReceiver.
 * Supports `com.aicleaner.action.SCAN` and `com.aicleaner.action.CLEAN_PROFILE`.
 * Strictly disabled by default — only responds when the user explicitly enables
 * "Automation Intents (Tasker)" in Privacy Center / Settings.
 *
 * Uses `goAsync()` on `Dispatchers.IO` so DataStore disk I/O never blocks the main thread (zero ANR risk).
 */
class AutomationCommandReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != ACTION_SCAN && action != ACTION_CLEAN_PROFILE) return

        val appContext = context.applicationContext
        val profileName = intent.getStringExtra(EXTRA_PROFILE_NAME) ?: "QUICK_DAILY"
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val enabled = try {
                    UserPreferencesRepository(appContext).getPreferencesOnce().taskerIntentsEnabled
                } catch (_: Exception) {
                    false
                }
                if (!enabled) return@launch

                val launch = Intent(appContext, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(QuickCleanTileService.EXTRA_TRIGGER_SCAN, true)
                    if (action == ACTION_CLEAN_PROFILE) {
                        putExtra(EXTRA_PROFILE_NAME, profileName)
                    }
                }
                try {
                    appContext.startActivity(launch)
                } catch (_: Exception) {
                    // Safe ignore on Android 10+ background activity launch restrictions
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SCAN = "com.aicleaner.action.SCAN"
        const val ACTION_CLEAN_PROFILE = "com.aicleaner.action.CLEAN_PROFILE"
        const val EXTRA_PROFILE_NAME = "profile_name"
    }
}
