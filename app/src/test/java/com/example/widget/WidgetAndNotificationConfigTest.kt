package com.example.widget

import com.example.domain.model.UserPreferences
import com.example.navigation.CleanerRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetAndNotificationConfigTest {

    @Test
    fun defaultPreferences_enableStorageAndBatteryAlerts_andPromptNotYetShown() {
        val prefs = UserPreferences()
        assertTrue(prefs.alert85Enabled)
        assertTrue(prefs.alert95Enabled)
        assertTrue(prefs.batteryChargeTargetReminderEnabled)
        assertEquals(80, prefs.batteryChargeTargetPercent)
        assertTrue(prefs.batteryLowAlertEnabled)
        assertEquals(20, prefs.batteryLowThresholdPercent)
        assertTrue(prefs.batteryHighTempAlertEnabled)
        assertTrue(prefs.batterySlowChargingAlertEnabled)
        assertFalse(prefs.notificationPromptShown)
    }

    @Test
    fun externalWidgetRoutes_allowPublicTools_andRejectPrivateVault() {
        assertEquals(CleanerRoutes.CLEAN, CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.CLEAN))
        assertEquals(CleanerRoutes.CHARGING_STUDIO, CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.CHARGING_STUDIO))
        assertEquals(CleanerRoutes.DEVICE_HEALTH, CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.DEVICE_HEALTH))
        assertEquals(CleanerRoutes.TRASH_VAULT, CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.TRASH_VAULT))
        assertEquals(CleanerRoutes.SWIPE_REVIEW, CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.SWIPE_REVIEW))

        // Sensitive destinations must never be directly opened from external widget/shortcut extras
        assertNull(CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.PRIVATE_VAULT))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute("arbitrary/malicious_route"))
    }

    @Test
    fun activeWidgetCounts_sumsAllThreeWidgets() {
        val counts = ActiveWidgetCounts(storageCount = 1, batteryCount = 2, quickHubCount = 1)
        assertEquals(4, counts.total)
    }
}
