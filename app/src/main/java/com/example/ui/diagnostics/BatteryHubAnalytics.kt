package com.example.ui.diagnostics

import androidx.compose.runtime.Immutable
import com.example.data.database.BatteryTelemetryEntity
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.UserPreferences
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class BatteryHubSection(val titleEn: String, val titleHi: String) {
    OVERVIEW("Overview", "ओवरव्यू"),
    CHARGING("Charging", "चार्जिंग"),
    HEALTH("Health", "हेल्थ"),
    USAGE("Usage", "उपयोग"),
    THERMAL("Thermal", "थर्मल")
}

enum class BatteryTimeRange(val label: String, val windowMs: Long) {
    H6("6h", 6L * 60L * 60L * 1000L),
    H24("24h", 24L * 60L * 60L * 1000L),
    D7("7d", 7L * 24L * 60L * 60L * 1000L)
}

enum class DiagnosticStatus(val label: String) {
    AVAILABLE("Available"),
    ESTIMATED("Estimated"),
    UNSUPPORTED("Unsupported"),
    PERMISSION_REQUIRED("Permission required")
}

@Immutable
data class DiagnosticAvailabilityRow(
    val metricName: String,
    val valueText: String,
    val status: DiagnosticStatus
)

@Immutable
data class BatteryAdvisorGuidance(
    val title: String,
    val detail: String,
    val isWarning: Boolean
)

@Immutable
data class BatteryDrainSummary(
    val drainPercentPerHour: Float?,
    val measurementWindowLabel: String,
    val remainingEstimateLabel: String,
    val isLearning: Boolean
)

object BatteryHubAnalytics {

    fun isChargingState(report: DeviceHealthReport): Boolean {
        return report.batteryStatusLabel.equals("Charging", ignoreCase = true) ||
            report.batteryStatusLabel.equals("Full", ignoreCase = true)
    }

    fun formatSignedCurrent(report: DeviceHealthReport): String {
        val raw = report.batteryCurrentMa ?: return "Unavailable"
        val isCharging = report.batteryStatusLabel.equals("Charging", ignoreCase = true)
        val absMa = abs(raw)
        if (absMa < 1f) return "0 mA"
        val sign = when {
            isCharging -> "+"
            report.batteryStatusLabel.equals("Discharging", ignoreCase = true) -> "-"
            raw >= 0f -> "+"
            else -> "-"
        }
        return if (absMa >= 100f) {
            String.format(Locale.US, "%s%.0f mA", sign, absMa)
        } else {
            String.format(Locale.US, "%s%.1f mA", sign, absMa)
        }
    }

    fun formatPowerEstimate(report: DeviceHealthReport): String {
        val w = report.batteryWattageWatts ?: return "Unavailable"
        return String.format(Locale.US, "%.1f W", w)
    }

    fun formatVoltage(report: DeviceHealthReport): String {
        if (report.batteryVoltageMv <= 0) return "Unavailable"
        return String.format(Locale.US, "%.2f V", report.batteryVoltageMv / 1000f)
    }

    fun formatTemperature(tempC: Float): String {
        if (tempC <= 0f) return "Unavailable"
        return String.format(Locale.US, "%.1f°C", tempC)
    }

    fun formatCompactThermal(label: String): String {
        return when {
            label.contains("Nominal", ignoreCase = true) -> "Normal"
            label.contains("Light", ignoreCase = true) -> "Warm"
            label.contains("Moderate", ignoreCase = true) -> "Moderate"
            label.contains("Severe", ignoreCase = true) -> "High"
            label.contains("Critical", ignoreCase = true) -> "Critical"
            label.contains("Emergency", ignoreCase = true) -> "Emergency"
            label.isBlank() -> "Unavailable"
            else -> label.take(14)
        }
    }

    fun formatUpdatedAgo(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (timestampMs <= 0L) return "Live sensor"
        val diffSec = ((nowMs - timestampMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 45L -> "Updated just now"
            diffSec < 3600L -> "Updated ${diffSec / 60L}m ago"
            else -> "Updated ${diffSec / 3600L}h ago"
        }
    }

    fun formatDurationMinutes(minutes: Int): String {
        val safe = minutes.coerceAtLeast(1)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "about $h h $m min"
            h > 0 -> "about $h h"
            else -> "about $m min"
        }
    }

    fun computeDrainAndRemaining(
        report: DeviceHealthReport,
        samples: List<BatteryTelemetryEntity>
    ): BatteryDrainSummary {
        val isCharging = report.batteryStatusLabel.equals("Charging", ignoreCase = true)
        val isFull = report.batteryStatusLabel.equals("Full", ignoreCase = true)

        if (isFull) {
            return BatteryDrainSummary(
                drainPercentPerHour = null,
                measurementWindowLabel = "Battery full",
                remainingEstimateLabel = "Fully charged",
                isLearning = false
            )
        }

        if (isCharging) {
            val eta = report.estimatedMinutesToFull?.let { "${formatDurationMinutes(it)} to 100%" }
                ?: "Calculating charge time…"
            return BatteryDrainSummary(
                drainPercentPerHour = null,
                measurementWindowLabel = "Charging now",
                remainingEstimateLabel = eta,
                isLearning = report.estimatedMinutesToFull == null
            )
        }

        // Compute honest local discharge slope from real non-charging samples in last 24h
        val now = System.currentTimeMillis()
        val recentDischarging = samples
            .filter { !it.isCharging && (now - it.timestampMs) <= 24L * 60L * 60L * 1000L }
            .sortedBy { it.timestampMs }

        var totalDropPct = 0
        var totalElapsedHours = 0.0
        for (i in 1 until recentDischarging.size) {
            val prev = recentDischarging[i - 1]
            val curr = recentDischarging[i]
            val dtHours = (curr.timestampMs - prev.timestampMs) / 3_600_000.0
            val drop = prev.levelPercent - curr.levelPercent
            if (dtHours in 0.05..6.0 && drop >= 0) {
                totalDropPct += drop
                totalElapsedHours += dtHours
            }
        }

        if (totalElapsedHours < 0.25 || totalDropPct <= 0) {
            return BatteryDrainSummary(
                drainPercentPerHour = null,
                measurementWindowLabel = "Collecting discharge history",
                remainingEstimateLabel = "Learning usage pattern",
                isLearning = true
            )
        }

        val ratePerHour = (totalDropPct / totalElapsedHours).toFloat().coerceIn(0.5f, 45f)
        val remainingMinutes = ((report.batteryLevelPercent / ratePerHour) * 60f).roundToInt()
        val windowStr = if (totalElapsedHours >= 1.0) {
            String.format(Locale.US, "Based on %.1fh local drain", totalElapsedHours)
        } else {
            "Based on ${(totalElapsedHours * 60).roundToInt()}m local drain"
        }

        return BatteryDrainSummary(
            drainPercentPerHour = ratePerHour,
            measurementWindowLabel = windowStr,
            remainingEstimateLabel = "${formatDurationMinutes(remainingMinutes)} left",
            isLearning = false
        )
    }

    fun estimateMinutesToTarget(report: DeviceHealthReport, targetPercent: Int): Int? {
        if (!report.batteryStatusLabel.equals("Charging", ignoreCase = true)) return null
        if (report.batteryLevelPercent >= targetPercent) return 0
        val toFull = report.estimatedMinutesToFull ?: return null
        val remainingToFull = (100 - report.batteryLevelPercent).coerceAtLeast(1)
        val remainingToTarget = (targetPercent - report.batteryLevelPercent).coerceAtLeast(0)
        return ((toFull.toDouble() * remainingToTarget.toDouble()) / remainingToFull.toDouble())
            .roundToInt()
            .coerceAtLeast(1)
    }

    fun buildSingleAdvisor(
        report: DeviceHealthReport,
        prefs: UserPreferences,
        drain: BatteryDrainSummary
    ): BatteryAdvisorGuidance {
        val isCharging = report.batteryStatusLabel.equals("Charging", ignoreCase = true)
        return when {
            report.batteryTempCelsius >= prefs.batteryHighTempThresholdC -> BatteryAdvisorGuidance(
                title = "Elevated battery temperature",
                detail = if (isCharging) {
                    "Battery is at ${formatTemperature(report.batteryTempCelsius)} while charging. Removing a thick case or pausing heavy tasks helps protect long-term cell longevity."
                } else {
                    "Battery is at ${formatTemperature(report.batteryTempCelsius)}. Giving the device a brief rest reduces thermal wear and throttling."
                },
                isWarning = true
            )
            isCharging && report.isSlowOrBadCableSuspected -> BatteryAdvisorGuidance(
                title = "Lower-than-expected charge power",
                detail = "Observed ${formatPowerEstimate(report)} via ${report.batteryPlugTypeLabel} below 85%. Try a different USB cable or wall adapter if charging feels unusually slow.",
                isWarning = true
            )
            isCharging && prefs.batteryChargeTargetReminderEnabled && report.batteryLevelPercent >= prefs.batteryChargeTargetPercent -> BatteryAdvisorGuidance(
                title = "Charge target reached (${prefs.batteryChargeTargetPercent}%)",
                detail = "Unplugging near ${prefs.batteryChargeTargetPercent}% reduces high-voltage stress on lithium-ion cells. Reminder only — Android apps cannot cut power hardware.",
                isWarning = false
            )
            !isCharging && drain.drainPercentPerHour != null && drain.drainPercentPerHour >= 14f -> BatteryAdvisorGuidance(
                title = "Brisk recent battery drain",
                detail = "Measured ${String.format(Locale.US, "%.1f%%/hr", drain.drainPercentPerHour)} (${drain.measurementWindowLabel}). Check Usage tab to see recently active foreground apps.",
                isWarning = true
            )
            else -> BatteryAdvisorGuidance(
                title = "Battery operating normally",
                detail = "Voltage (${formatVoltage(report)}), temperature (${formatTemperature(report.batteryTempCelsius)}), and thermal state (${formatCompactThermal(report.thermalStatusLabel)}) are within a healthy range.",
                isWarning = false
            )
        }
    }

    fun buildDiagnosticsAvailability(
        report: DeviceHealthReport,
        hasUsageAccess: Boolean
    ): List<DiagnosticAvailabilityRow> {
        return listOf(
            DiagnosticAvailabilityRow(
                metricName = "Battery Voltage",
                valueText = formatVoltage(report),
                status = if (report.batteryVoltageMv > 0) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED
            ),
            DiagnosticAvailabilityRow(
                metricName = "Live Current (mA)",
                valueText = formatSignedCurrent(report),
                status = if (report.batteryCurrentMa != null) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED
            ),
            DiagnosticAvailabilityRow(
                metricName = "Power Flow (V × I)",
                valueText = formatPowerEstimate(report),
                status = if (report.batteryWattageWatts != null) DiagnosticStatus.ESTIMATED else DiagnosticStatus.UNSUPPORTED
            ),
            DiagnosticAvailabilityRow(
                metricName = "Battery Temperature",
                valueText = formatTemperature(report.batteryTempCelsius),
                status = if (report.batteryTempCelsius > 0f) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED
            ),
            DiagnosticAvailabilityRow(
                metricName = "System Thermal Status",
                valueText = formatCompactThermal(report.thermalStatusLabel),
                status = if (report.thermalStatusLabel.isNotBlank()) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED
            ),
            DiagnosticAvailabilityRow(
                metricName = "Charge Cycle Count",
                valueText = report.batteryCycleCount?.let { "$it cycles" } ?: "Not supported",
                status = if (report.batteryCycleCount != null) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED
            ),
            DiagnosticAvailabilityRow(
                metricName = "Rated Design Capacity",
                valueText = report.batteryDesignCapacityMah?.let { "$it mAh" } ?: "Not exposed",
                status = if (report.batteryDesignCapacityMah != null) DiagnosticStatus.ESTIMATED else DiagnosticStatus.UNSUPPORTED
            ),
            DiagnosticAvailabilityRow(
                metricName = "Estimated Full Capacity",
                valueText = report.batteryEstimatedCapacityMah?.let { "~$it mAh" } ?: "Collecting",
                status = if (report.batteryEstimatedCapacityMah != null) DiagnosticStatus.ESTIMATED else DiagnosticStatus.UNSUPPORTED
            ),
            DiagnosticAvailabilityRow(
                metricName = "App Activity Insights",
                valueText = if (hasUsageAccess) "Granted" else "Needs access",
                status = if (hasUsageAccess) DiagnosticStatus.AVAILABLE else DiagnosticStatus.PERMISSION_REQUIRED
            )
        )
    }

    fun filterSamplesByRange(
        samples: List<BatteryTelemetryEntity>,
        range: BatteryTimeRange,
        nowMs: Long = System.currentTimeMillis()
    ): List<BatteryTelemetryEntity> {
        val cutoff = nowMs - range.windowMs
        return samples.filter { it.timestampMs >= cutoff }.sortedBy { it.timestampMs }
    }
}
