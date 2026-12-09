package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class AiCleanerWidgetType(val id: String) {
    STORAGE_CLEAN("storage_clean"),
    BATTERY_CHARGING("battery_charging"),
    QUICK_HUB("quick_hub")
}

enum class PinWidgetOutcome {
    REQUESTED,
    UNSUPPORTED_LAUNCHER,
    FAILED
}

data class ActiveWidgetCounts(
    val storageCount: Int = 0,
    val batteryCount: Int = 0,
    val quickHubCount: Int = 0
) {
    val total: Int get() = storageCount + batteryCount + quickHubCount
}

/**
 * Shared coordinator for the Aurora Liquid Glass multi-widget suite:
 * - Storage & Clean Widget
 * - Battery & Charging Monitor Widget
 * - Ai Cleaner Quick Hub Widget
 */
object WidgetSuiteManager {

    const val ACTION_REFRESH_ALL_WIDGETS = "com.aicleaner.shan.widget.ACTION_REFRESH_ALL_WIDGETS"

    private val suiteScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        suiteScope.launch {
            updateAllWidgetsSuspend(appContext)
        }
    }

    suspend fun updateAllWidgetsSuspend(context: Context) {
        val appContext = context.applicationContext
        try {
            val manager = AppWidgetManager.getInstance(appContext)
            StorageAppWidgetProvider.updateIdsSuspend(
                appContext,
                manager,
                manager.getAppWidgetIds(ComponentName(appContext, StorageAppWidgetProvider::class.java))
            )
            BatteryChargingWidgetProvider.updateIdsSuspend(
                appContext,
                manager,
                manager.getAppWidgetIds(ComponentName(appContext, BatteryChargingWidgetProvider::class.java))
            )
            QuickHubWidgetProvider.updateIdsSuspend(
                appContext,
                manager,
                manager.getAppWidgetIds(ComponentName(appContext, QuickHubWidgetProvider::class.java))
            )
        } catch (_: Exception) {
            // Never crash when launcher or widget service is unavailable
        }
    }

    fun getActiveWidgetCounts(context: Context): ActiveWidgetCounts {
        return try {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            ActiveWidgetCounts(
                storageCount = manager.getAppWidgetIds(
                    ComponentName(appContext, StorageAppWidgetProvider::class.java)
                ).size,
                batteryCount = manager.getAppWidgetIds(
                    ComponentName(appContext, BatteryChargingWidgetProvider::class.java)
                ).size,
                quickHubCount = manager.getAppWidgetIds(
                    ComponentName(appContext, QuickHubWidgetProvider::class.java)
                ).size
            )
        } catch (_: Exception) {
            ActiveWidgetCounts()
        }
    }

    fun isPinSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return try {
            AppWidgetManager.getInstance(context.applicationContext).isRequestPinAppWidgetSupported
        } catch (_: Exception) {
            false
        }
    }

    fun requestPinWidget(context: Context, type: AiCleanerWidgetType): PinWidgetOutcome {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return PinWidgetOutcome.UNSUPPORTED_LAUNCHER
        }
        return try {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            if (!manager.isRequestPinAppWidgetSupported) {
                return PinWidgetOutcome.UNSUPPORTED_LAUNCHER
            }
            val providerClass = when (type) {
                AiCleanerWidgetType.STORAGE_CLEAN -> StorageAppWidgetProvider::class.java
                AiCleanerWidgetType.BATTERY_CHARGING -> BatteryChargingWidgetProvider::class.java
                AiCleanerWidgetType.QUICK_HUB -> QuickHubWidgetProvider::class.java
            }
            val component = ComponentName(appContext, providerClass)
            val accepted = manager.requestPinAppWidget(component, null, null)
            if (accepted) PinWidgetOutcome.REQUESTED else PinWidgetOutcome.UNSUPPORTED_LAUNCHER
        } catch (_: Exception) {
            PinWidgetOutcome.FAILED
        }
    }

    fun buildRoutePendingIntent(
        context: Context,
        requestCode: Int,
        route: String? = null,
        startScan: Boolean = false
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (route != null) {
                putExtra(MainActivity.EXTRA_SHORTCUT_ROUTE, route)
            }
            if (startScan) {
                putExtra(StorageAppWidgetProvider.EXTRA_START_SCAN, true)
            }
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getActivity(context, requestCode, intent, flags)
    }

    fun buildRefreshBroadcastPendingIntent(
        context: Context,
        providerClass: Class<*>,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = ACTION_REFRESH_ALL_WIDGETS
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }
}
