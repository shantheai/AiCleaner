package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppThemeMode
import com.example.domain.model.DuplicateWatchBaseline
import com.example.domain.model.RetentionStats
import com.example.domain.model.SwipeSessionSnapshot
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cleanerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ai_cleaner_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCED_TRANSPARENCY = booleanPreferencesKey("reduced_transparency")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val PERFORMANCE_MODE = booleanPreferencesKey("performance_mode")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val HINDI_ENABLED = booleanPreferencesKey("hindi_enabled")
        val ALERT_85 = booleanPreferencesKey("alert_85")
        val ALERT_95 = booleanPreferencesKey("alert_95")
        val WEEKLY_SUMMARY = booleanPreferencesKey("weekly_summary")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val CONFIRM_BEFORE_CLEAN = booleanPreferencesKey("confirm_before_clean")
        val USE_SAFE_TRASH = booleanPreferencesKey("use_safe_trash")
        val TRASH_RETENTION_DAYS = intPreferencesKey("trash_retention_days")
        val SCHEDULED_MONITOR = booleanPreferencesKey("scheduled_monitor")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SAF_ONLY_MODE = booleanPreferencesKey("saf_only_mode")
        val FLAG_SECURE = booleanPreferencesKey("flag_secure")
        val CLIPBOARD_AUTO_CLEAR_SEC = intPreferencesKey("clipboard_auto_clear_sec")
        val AUTO_LOCK_TIMEOUT_SEC = intPreferencesKey("auto_lock_timeout_sec")
        val DEAD_MAN_SWITCH_DAYS = intPreferencesKey("dead_man_switch_days")
        val INTRUDER_LOG_ENABLED = booleanPreferencesKey("intruder_log_enabled")
        // Kept under original DataStore key string ("battery_limit_80_alert") so upgrading users retain their saved reminder toggle
        val BATTERY_CHARGE_TARGET_REMINDER = booleanPreferencesKey("battery_limit_80_alert")
        val BATTERY_CHARGE_TARGET_PCT = intPreferencesKey("battery_charge_target_pct")
        val BATTERY_LOW_ALERT = booleanPreferencesKey("battery_low_alert")
        val BATTERY_LOW_THRESHOLD_PCT = intPreferencesKey("battery_low_threshold_pct")
        val BATTERY_HIGH_TEMP_ALERT = booleanPreferencesKey("battery_high_temp_alert")
        val BATTERY_HIGH_TEMP_THRESHOLD_C = intPreferencesKey("battery_high_temp_threshold_c")
        val BATTERY_TEMP_RECOVERY_ALERT = booleanPreferencesKey("battery_temp_recovery_alert")
        val BATTERY_UNUSUAL_DRAIN_ALERT = booleanPreferencesKey("battery_unusual_drain_alert")
        val BATTERY_SLOW_CHARGING_ALERT = booleanPreferencesKey("battery_slow_charging_alert")
        val BATTERY_HISTORY_RETENTION_DAYS = intPreferencesKey("battery_history_retention_days")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val CHARGING_ANIM_STYLE = stringPreferencesKey("charging_anim_style")
        val STORAGE_DISCLOSURE_ACCEPTED = booleanPreferencesKey("storage_disclosure_accepted")
        val NOTIFICATION_PROMPT_SHOWN = booleanPreferencesKey("notification_prompt_shown")
        val LIFETIME_BYTES_RECLAIMED = longPreferencesKey("lifetime_bytes_reclaimed")
        val CURRENT_WEEKLY_STREAK = intPreferencesKey("current_weekly_streak")
        val LONGEST_WEEKLY_STREAK = intPreferencesKey("longest_weekly_streak")
        val LAST_CLEAN_EPOCH_DAY = longPreferencesKey("last_clean_epoch_day")
        val TOTAL_CLEAN_SESSIONS = intPreferencesKey("total_clean_sessions")
        val DUPLICATE_WATCH_ENABLED = booleanPreferencesKey("duplicate_watch_enabled")
        val DUPLICATE_WATCH_BASELINE_HASHES = stringSetPreferencesKey("duplicate_watch_baseline_hashes")
        val DUPLICATE_WATCH_BASELINE_AT_MS = longPreferencesKey("duplicate_watch_baseline_at_ms")
        val DUPLICATE_WATCH_LAST_NOTIFIED_MS = longPreferencesKey("duplicate_watch_last_notified_ms")
        val SWIPE_FILTER = stringPreferencesKey("swipe_session_filter")
        val SWIPE_MONTH = stringPreferencesKey("swipe_session_month")
        val SWIPE_REVIEWED_IDS = stringSetPreferencesKey("swipe_session_reviewed_ids")
        val SWIPE_QUEUED_IDS = stringSetPreferencesKey("swipe_session_queued_ids")
        val SWIPE_VAULTED_COUNT = intPreferencesKey("swipe_session_vaulted_count")
    }

    val preferencesFlow: Flow<UserPreferences> = context.cleanerDataStore.data.map { prefs ->
        val themeId = prefs[Keys.THEME_MODE] ?: AppThemeMode.LIQUID_GLASS.id
        val theme = AppThemeMode.entries.find { it.id == themeId } ?: AppThemeMode.LIQUID_GLASS
        val hindiFlag = prefs[Keys.HINDI_ENABLED] ?: false
        val langCode = prefs[Keys.APP_LANGUAGE] ?: if (hindiFlag) com.example.domain.model.AppLanguage.HINDI.code else com.example.domain.model.AppLanguage.ENGLISH.code
        val language = com.example.domain.model.AppLanguage.entries.find { it.code == langCode }
            ?: com.example.domain.model.AppLanguage.ENGLISH
        val animStyleId = prefs[Keys.CHARGING_ANIM_STYLE] ?: com.example.domain.model.ChargingAnimStyle.LIQUID_WAVE.id
        val animStyle = com.example.domain.model.ChargingAnimStyle.entries.find { it.id == animStyleId }
            ?: com.example.domain.model.ChargingAnimStyle.LIQUID_WAVE
        UserPreferences(
            themeMode = theme,
            reducedTransparency = prefs[Keys.REDUCED_TRANSPARENCY] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            performanceMode = prefs[Keys.PERFORMANCE_MODE] ?: false,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            hindiEnabled = hindiFlag || language == com.example.domain.model.AppLanguage.HINDI,
            appLanguage = language,
            chargingAnimStyle = animStyle,
            alert85Enabled = prefs[Keys.ALERT_85] ?: true,
            alert95Enabled = prefs[Keys.ALERT_95] ?: true,
            weeklySummaryEnabled = prefs[Keys.WEEKLY_SUMMARY] ?: false,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            confirmBeforeClean = prefs[Keys.CONFIRM_BEFORE_CLEAN] ?: true,
            useSafeTrashVault = prefs[Keys.USE_SAFE_TRASH] ?: true,
            trashRetentionDays = prefs[Keys.TRASH_RETENTION_DAYS] ?: 15,
            scheduledMonitorEnabled = prefs[Keys.SCHEDULED_MONITOR] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            safOnlyMode = prefs[Keys.SAF_ONLY_MODE] ?: false,
            flagSecureEnabled = prefs[Keys.FLAG_SECURE] ?: false,
            duplicateWatchEnabled = prefs[Keys.DUPLICATE_WATCH_ENABLED] ?: true,
            clipboardAutoClearSec = prefs[Keys.CLIPBOARD_AUTO_CLEAR_SEC] ?: 20,
            autoLockTimeoutSec = prefs[Keys.AUTO_LOCK_TIMEOUT_SEC] ?: 60,
            deadManSwitchDays = prefs[Keys.DEAD_MAN_SWITCH_DAYS] ?: 0,
            intruderLogEnabled = prefs[Keys.INTRUDER_LOG_ENABLED] ?: true,
            batteryChargeTargetReminderEnabled = prefs[Keys.BATTERY_CHARGE_TARGET_REMINDER] ?: true,
            batteryChargeTargetPercent = (prefs[Keys.BATTERY_CHARGE_TARGET_PCT] ?: 80).coerceIn(80, 100),
            batteryLowAlertEnabled = prefs[Keys.BATTERY_LOW_ALERT] ?: true,
            batteryLowThresholdPercent = (prefs[Keys.BATTERY_LOW_THRESHOLD_PCT] ?: 20).coerceIn(10, 25),
            batteryHighTempAlertEnabled = prefs[Keys.BATTERY_HIGH_TEMP_ALERT] ?: true,
            batteryHighTempThresholdC = (prefs[Keys.BATTERY_HIGH_TEMP_THRESHOLD_C] ?: 42).coerceIn(38, 46),
            batteryTempRecoveryAlertEnabled = prefs[Keys.BATTERY_TEMP_RECOVERY_ALERT] ?: false,
            batteryUnusualDrainAlertEnabled = prefs[Keys.BATTERY_UNUSUAL_DRAIN_ALERT] ?: false,
            batterySlowChargingAlertEnabled = prefs[Keys.BATTERY_SLOW_CHARGING_ALERT] ?: true,
            batteryHistoryRetentionDays = (prefs[Keys.BATTERY_HISTORY_RETENTION_DAYS] ?: 14).coerceIn(7, 30),
            storageDisclosureAccepted = prefs[Keys.STORAGE_DISCLOSURE_ACCEPTED] ?: false,
            notificationPromptShown = prefs[Keys.NOTIFICATION_PROMPT_SHOWN] ?: false
        )
    }

    val retentionStatsFlow: Flow<RetentionStats> = context.cleanerDataStore.data.map { prefs ->
        RetentionStats(
            lifetimeBytesReclaimed = (prefs[Keys.LIFETIME_BYTES_RECLAIMED] ?: 0L).coerceAtLeast(0L),
            currentWeeklyStreak = (prefs[Keys.CURRENT_WEEKLY_STREAK] ?: 0).coerceAtLeast(0),
            longestWeeklyStreak = (prefs[Keys.LONGEST_WEEKLY_STREAK] ?: 0).coerceAtLeast(0),
            totalSessionsCompleted = (prefs[Keys.TOTAL_CLEAN_SESSIONS] ?: 0).coerceAtLeast(0),
            lastCleanEpochDay = prefs[Keys.LAST_CLEAN_EPOCH_DAY] ?: 0L
        )
    }

    val duplicateWatchBaselineFlow: Flow<DuplicateWatchBaseline> = context.cleanerDataStore.data.map { prefs ->
        DuplicateWatchBaseline(
            baselineHashes = prefs[Keys.DUPLICATE_WATCH_BASELINE_HASHES] ?: emptySet(),
            baselineCapturedAtMs = prefs[Keys.DUPLICATE_WATCH_BASELINE_AT_MS] ?: 0L,
            lastNotifiedAtMs = prefs[Keys.DUPLICATE_WATCH_LAST_NOTIFIED_MS] ?: 0L
        )
    }

    suspend fun getDuplicateWatchBaselineOnce(): DuplicateWatchBaseline = duplicateWatchBaselineFlow.first()

    suspend fun setDuplicateWatchEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.DUPLICATE_WATCH_ENABLED] = enabled }
    }

    suspend fun saveDuplicateWatchBaseline(cappedHashes: Set<String>, capturedAtMs: Long) {
        context.cleanerDataStore.edit { store ->
            store[Keys.DUPLICATE_WATCH_BASELINE_HASHES] = cappedHashes
            store[Keys.DUPLICATE_WATCH_BASELINE_AT_MS] = capturedAtMs
        }
    }

    suspend fun recordDuplicateWatchNotified(notifiedAtMs: Long) {
        context.cleanerDataStore.edit { store ->
            store[Keys.DUPLICATE_WATCH_LAST_NOTIFIED_MS] = notifiedAtMs
        }
    }

    val swipeSessionFlow: Flow<SwipeSessionSnapshot> = context.cleanerDataStore.data.map { prefs ->
        SwipeSessionSnapshot(
            activeFilterName = prefs[Keys.SWIPE_FILTER] ?: "SMART",
            selectedMonth = prefs[Keys.SWIPE_MONTH]?.takeIf { it.isNotBlank() },
            reviewedIds = prefs[Keys.SWIPE_REVIEWED_IDS] ?: emptySet(),
            queuedTrashIds = prefs[Keys.SWIPE_QUEUED_IDS] ?: emptySet(),
            vaultedCount = (prefs[Keys.SWIPE_VAULTED_COUNT] ?: 0).coerceAtLeast(0)
        )
    }

    suspend fun getSwipeSessionOnce(): SwipeSessionSnapshot = swipeSessionFlow.first()

    suspend fun saveSwipeSession(snapshot: SwipeSessionSnapshot) {
        context.cleanerDataStore.edit { store ->
            store[Keys.SWIPE_FILTER] = snapshot.activeFilterName
            if (snapshot.selectedMonth.isNullOrBlank()) {
                store.remove(Keys.SWIPE_MONTH)
            } else {
                store[Keys.SWIPE_MONTH] = snapshot.selectedMonth
            }
            store[Keys.SWIPE_REVIEWED_IDS] = snapshot.reviewedIds.take(500).toSet()
            store[Keys.SWIPE_QUEUED_IDS] = snapshot.queuedTrashIds.take(500).toSet()
            store[Keys.SWIPE_VAULTED_COUNT] = snapshot.vaultedCount.coerceAtLeast(0)
        }
    }

    suspend fun clearSwipeSession() {
        context.cleanerDataStore.edit { store ->
            store.remove(Keys.SWIPE_FILTER)
            store.remove(Keys.SWIPE_MONTH)
            store.remove(Keys.SWIPE_REVIEWED_IDS)
            store.remove(Keys.SWIPE_QUEUED_IDS)
            store.remove(Keys.SWIPE_VAULTED_COUNT)
        }
    }

    suspend fun getRetentionSnapshotOnce(): RetentionStats = retentionStatsFlow.first()

    suspend fun recordCleanupActivity(bytesFreed: Long): RetentionStats {
        val safeBytes = bytesFreed.coerceAtLeast(0L)
        val todayEpochDay = System.currentTimeMillis() / 86_400_000L
        val currentWeekBucket = todayEpochDay / 7L
        var updated = RetentionStats()
        context.cleanerDataStore.edit { store ->
            val prevBytes = (store[Keys.LIFETIME_BYTES_RECLAIMED] ?: 0L).coerceAtLeast(0L)
            val prevDay = store[Keys.LAST_CLEAN_EPOCH_DAY] ?: 0L
            val prevStreak = (store[Keys.CURRENT_WEEKLY_STREAK] ?: 0).coerceAtLeast(0)
            val prevLongest = (store[Keys.LONGEST_WEEKLY_STREAK] ?: 0).coerceAtLeast(0)
            val prevSessions = (store[Keys.TOTAL_CLEAN_SESSIONS] ?: 0).coerceAtLeast(0)

            val prevWeekBucket = if (prevDay > 0L) prevDay / 7L else -1L
            val nextStreak = when {
                prevWeekBucket < 0L -> 1
                currentWeekBucket == prevWeekBucket -> prevStreak.coerceAtLeast(1)
                currentWeekBucket == prevWeekBucket + 1L -> prevStreak + 1
                else -> 1
            }
            val nextLongest = maxOf(prevLongest, nextStreak)
            val nextBytes = prevBytes + safeBytes
            val nextSessions = prevSessions + 1

            store[Keys.LIFETIME_BYTES_RECLAIMED] = nextBytes
            store[Keys.CURRENT_WEEKLY_STREAK] = nextStreak
            store[Keys.LONGEST_WEEKLY_STREAK] = nextLongest
            store[Keys.LAST_CLEAN_EPOCH_DAY] = todayEpochDay
            store[Keys.TOTAL_CLEAN_SESSIONS] = nextSessions

            updated = RetentionStats(
                lifetimeBytesReclaimed = nextBytes,
                currentWeeklyStreak = nextStreak,
                longestWeeklyStreak = nextLongest,
                totalSessionsCompleted = nextSessions,
                lastCleanEpochDay = todayEpochDay
            )
        }
        return updated
    }

    suspend fun setStorageDisclosureAccepted(accepted: Boolean) {
        context.cleanerDataStore.edit { it[Keys.STORAGE_DISCLOSURE_ACCEPTED] = accepted }
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.cleanerDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setReducedTransparency(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.REDUCED_TRANSPARENCY] = enabled }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setPerformanceMode(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.PERFORMANCE_MODE] = enabled }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setHindiEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit {
            it[Keys.HINDI_ENABLED] = enabled
            it[Keys.APP_LANGUAGE] = if (enabled) com.example.domain.model.AppLanguage.HINDI.code
            else com.example.domain.model.AppLanguage.ENGLISH.code
        }
    }

    suspend fun setAppLanguage(language: com.example.domain.model.AppLanguage) {
        context.cleanerDataStore.edit {
            it[Keys.APP_LANGUAGE] = language.code
            it[Keys.HINDI_ENABLED] = language == com.example.domain.model.AppLanguage.HINDI
        }
    }

    suspend fun setChargingAnimStyle(style: com.example.domain.model.ChargingAnimStyle) {
        context.cleanerDataStore.edit { it[Keys.CHARGING_ANIM_STYLE] = style.id }
    }

    suspend fun setAlert85Enabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.ALERT_85] = enabled }
    }

    suspend fun setAlert95Enabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.ALERT_95] = enabled }
    }

    suspend fun setWeeklySummaryEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.WEEKLY_SUMMARY] = enabled }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setConfirmBeforeClean(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.CONFIRM_BEFORE_CLEAN] = enabled }
    }

    suspend fun setUseSafeTrashVault(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.USE_SAFE_TRASH] = enabled }
    }

    suspend fun setTrashRetentionDays(days: Int) {
        context.cleanerDataStore.edit { it[Keys.TRASH_RETENTION_DAYS] = days }
    }

    suspend fun setScheduledMonitorEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.SCHEDULED_MONITOR] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.cleanerDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setSafOnlyMode(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.SAF_ONLY_MODE] = enabled }
    }

    suspend fun setFlagSecureEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.FLAG_SECURE] = enabled }
    }

    suspend fun setClipboardAutoClearSec(sec: Int) {
        context.cleanerDataStore.edit { it[Keys.CLIPBOARD_AUTO_CLEAR_SEC] = sec }
    }

    suspend fun setAutoLockTimeoutSec(sec: Int) {
        context.cleanerDataStore.edit { it[Keys.AUTO_LOCK_TIMEOUT_SEC] = sec }
    }

    suspend fun setDeadManSwitchDays(days: Int) {
        context.cleanerDataStore.edit { it[Keys.DEAD_MAN_SWITCH_DAYS] = days }
    }

    suspend fun setIntruderLogEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.INTRUDER_LOG_ENABLED] = enabled }
    }

    suspend fun setBatteryChargeTargetReminderEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_CHARGE_TARGET_REMINDER] = enabled }
    }

    suspend fun setBatteryChargeTargetPercent(percent: Int) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_CHARGE_TARGET_PCT] = percent.coerceIn(80, 100) }
    }

    suspend fun setBatteryLowAlertEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_LOW_ALERT] = enabled }
    }

    suspend fun setBatteryLowThresholdPercent(percent: Int) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_LOW_THRESHOLD_PCT] = percent.coerceIn(10, 25) }
    }

    suspend fun setBatteryHighTempAlertEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_HIGH_TEMP_ALERT] = enabled }
    }

    suspend fun setBatteryHighTempThresholdC(tempC: Int) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_HIGH_TEMP_THRESHOLD_C] = tempC.coerceIn(38, 46) }
    }

    suspend fun setBatteryTempRecoveryAlertEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_TEMP_RECOVERY_ALERT] = enabled }
    }

    suspend fun setBatteryUnusualDrainAlertEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_UNUSUAL_DRAIN_ALERT] = enabled }
    }

    suspend fun setBatterySlowChargingAlertEnabled(enabled: Boolean) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_SLOW_CHARGING_ALERT] = enabled }
    }

    suspend fun setBatteryHistoryRetentionDays(days: Int) {
        context.cleanerDataStore.edit { it[Keys.BATTERY_HISTORY_RETENTION_DAYS] = days.coerceIn(7, 30) }
    }

    suspend fun setNotificationPromptShown(shown: Boolean) {
        context.cleanerDataStore.edit { it[Keys.NOTIFICATION_PROMPT_SHOWN] = shown }
    }

    suspend fun clearAllPreferences() {
        context.cleanerDataStore.edit { it.clear() }
    }

    suspend fun restorePreferences(
        prefs: UserPreferences,
        presentKeys: Set<String> = emptySet()
    ) {
        val writeAll = presentKeys.isEmpty()
        fun shouldWrite(jsonKey: String): Boolean = writeAll || jsonKey in presentKeys

        context.cleanerDataStore.edit { store ->
            if (shouldWrite("themeMode")) store[Keys.THEME_MODE] = prefs.themeMode.id
            if (shouldWrite("reducedTransparency")) store[Keys.REDUCED_TRANSPARENCY] = prefs.reducedTransparency
            if (shouldWrite("reducedMotion")) store[Keys.REDUCED_MOTION] = prefs.reducedMotion
            if (shouldWrite("performanceMode")) store[Keys.PERFORMANCE_MODE] = prefs.performanceMode
            if (shouldWrite("highContrast")) store[Keys.HIGH_CONTRAST] = prefs.highContrast
            if (shouldWrite("hindiEnabled") || shouldWrite("appLanguage")) {
                store[Keys.HINDI_ENABLED] = prefs.hindiEnabled
                store[Keys.APP_LANGUAGE] = prefs.appLanguage.code
            }
            if (shouldWrite("chargingAnimStyle")) store[Keys.CHARGING_ANIM_STYLE] = prefs.chargingAnimStyle.id
            if (shouldWrite("alert85Enabled")) store[Keys.ALERT_85] = prefs.alert85Enabled
            if (shouldWrite("alert95Enabled")) store[Keys.ALERT_95] = prefs.alert95Enabled
            if (shouldWrite("weeklySummaryEnabled")) store[Keys.WEEKLY_SUMMARY] = prefs.weeklySummaryEnabled
            if (shouldWrite("biometricLockEnabled")) store[Keys.BIOMETRIC_LOCK] = prefs.biometricLockEnabled
            if (shouldWrite("confirmBeforeClean")) store[Keys.CONFIRM_BEFORE_CLEAN] = prefs.confirmBeforeClean
            if (shouldWrite("useSafeTrashVault")) store[Keys.USE_SAFE_TRASH] = prefs.useSafeTrashVault
            if (shouldWrite("trashRetentionDays")) store[Keys.TRASH_RETENTION_DAYS] = prefs.trashRetentionDays
            if (shouldWrite("scheduledMonitorEnabled")) store[Keys.SCHEDULED_MONITOR] = prefs.scheduledMonitorEnabled
            if (shouldWrite("onboardingCompleted")) store[Keys.ONBOARDING_COMPLETED] = prefs.onboardingCompleted
            if (shouldWrite("safOnlyMode")) store[Keys.SAF_ONLY_MODE] = prefs.safOnlyMode
            if (shouldWrite("flagSecureEnabled")) store[Keys.FLAG_SECURE] = prefs.flagSecureEnabled
            if (shouldWrite("duplicateWatchEnabled")) store[Keys.DUPLICATE_WATCH_ENABLED] = prefs.duplicateWatchEnabled
            if (shouldWrite("clipboardAutoClearSec")) store[Keys.CLIPBOARD_AUTO_CLEAR_SEC] = prefs.clipboardAutoClearSec
            if (shouldWrite("autoLockTimeoutSec")) store[Keys.AUTO_LOCK_TIMEOUT_SEC] = prefs.autoLockTimeoutSec
            if (shouldWrite("deadManSwitchDays")) store[Keys.DEAD_MAN_SWITCH_DAYS] = prefs.deadManSwitchDays
            if (shouldWrite("intruderLogEnabled")) store[Keys.INTRUDER_LOG_ENABLED] = prefs.intruderLogEnabled
            if (shouldWrite("batteryChargeTargetReminderEnabled") || shouldWrite("batteryLimit80AlertEnabled")) {
                store[Keys.BATTERY_CHARGE_TARGET_REMINDER] = prefs.batteryChargeTargetReminderEnabled
            }
            if (shouldWrite("batteryChargeTargetPercent")) store[Keys.BATTERY_CHARGE_TARGET_PCT] = prefs.batteryChargeTargetPercent.coerceIn(80, 100)
            if (shouldWrite("batteryLowAlertEnabled")) store[Keys.BATTERY_LOW_ALERT] = prefs.batteryLowAlertEnabled
            if (shouldWrite("batteryLowThresholdPercent")) store[Keys.BATTERY_LOW_THRESHOLD_PCT] = prefs.batteryLowThresholdPercent.coerceIn(10, 25)
            if (shouldWrite("batteryHighTempAlertEnabled")) store[Keys.BATTERY_HIGH_TEMP_ALERT] = prefs.batteryHighTempAlertEnabled
            if (shouldWrite("batteryHighTempThresholdC")) store[Keys.BATTERY_HIGH_TEMP_THRESHOLD_C] = prefs.batteryHighTempThresholdC.coerceIn(38, 46)
            if (shouldWrite("batteryTempRecoveryAlertEnabled")) store[Keys.BATTERY_TEMP_RECOVERY_ALERT] = prefs.batteryTempRecoveryAlertEnabled
            if (shouldWrite("batteryUnusualDrainAlertEnabled")) store[Keys.BATTERY_UNUSUAL_DRAIN_ALERT] = prefs.batteryUnusualDrainAlertEnabled
            if (shouldWrite("batterySlowChargingAlertEnabled")) store[Keys.BATTERY_SLOW_CHARGING_ALERT] = prefs.batterySlowChargingAlertEnabled
            if (shouldWrite("batteryHistoryRetentionDays")) store[Keys.BATTERY_HISTORY_RETENTION_DAYS] = prefs.batteryHistoryRetentionDays.coerceIn(7, 30)
            if (shouldWrite("storageDisclosureAccepted")) store[Keys.STORAGE_DISCLOSURE_ACCEPTED] = prefs.storageDisclosureAccepted
        }
    }
}
