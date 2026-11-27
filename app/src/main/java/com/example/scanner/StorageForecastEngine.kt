package com.example.scanner

import com.example.data.database.StorageSnapshotEntity
import com.example.domain.model.ForecastDataPoint
import com.example.domain.model.StorageForecastReport
import com.example.utils.FormatUtils
import kotlin.math.roundToInt

/**
 * Predictive Storage Forecast Engine (Linear Regression `y = m*x + c`).
 * Queries Room `StorageSnapshotEntity` history (timestamp & used/free bytes), computes the
 * ordinary least-squares consumption rate, estimates "Days until full", calculates a
 * recommended cleanup target for today, and emits chart coordinates for both
 * actual historical usage (solid cyan) and future projection (dotted red/violet).
 */
object StorageForecastEngine {

    private const val DAY_MS = 24.0 * 60.0 * 60.0 * 1000.0
    private const val MIN_MEANINGFUL_SLOPE_BYTES = 1024.0 * 1024.0 // 1 MB/day

    fun forecast(
        snapshots: List<StorageSnapshotEntity>,
        currentUsedBytes: Long,
        currentTotalBytes: Long,
        recoverableBytes: Long = 0L
    ): StorageForecastReport {
        val ordered = snapshots.sortedBy { it.timestampMs }
        val currentUsedPct = if (currentTotalBytes > 0L) {
            ((currentUsedBytes.toDouble() / currentTotalBytes.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
        } else 0f

        val baselineActual = listOf(
            ForecastDataPoint(dayOffset = 0f, usedPercent = currentUsedPct, usedBytes = currentUsedBytes)
        )

        if (ordered.size < 2 || currentTotalBytes <= 0L) {
            val cleanToday = computeRecommendedCleanBytes(
                dailyGrowthBytes = 0L,
                freeBytes = (currentTotalBytes - currentUsedBytes).coerceAtLeast(0L),
                totalBytes = currentTotalBytes,
                recoverableBytes = recoverableBytes
            )
            return StorageForecastReport(
                hasEnoughData = false,
                dailyGrowthBytes = 0L,
                slopeBytesPerDay = 0.0,
                interceptBytes = currentUsedBytes.toDouble(),
                estimatedDaysUntilFull = null,
                recommendedCleanTodayBytes = cleanToday,
                headline = "Baseline captured (${ordered.size} snapshot). Keep using AI Cleaner across 2+ days to unlock linear-regression forecasting.",
                isGrowing = false,
                actualPoints = baselineActual,
                projectedPoints = emptyList()
            )
        }

        val t0 = ordered.first().timestampMs
        val xs = ordered.map { (it.timestampMs - t0) / DAY_MS }
        // y = usedBytes (= totalBytes - freeBytes); linear regression y = m*x + c
        val ys = ordered.map { it.usedBytes.toDouble() }
        val spanDays = xs.last() - xs.first()

        val actualPoints = ordered.mapIndexed { idx, snap ->
            val pct = if (snap.totalBytes > 0L) {
                ((snap.usedBytes.toDouble() / snap.totalBytes.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
            } else currentUsedPct
            ForecastDataPoint(
                dayOffset = xs[idx].toFloat(),
                usedPercent = pct,
                usedBytes = snap.usedBytes
            )
        }

        if (spanDays < 0.01) {
            val cleanToday = computeRecommendedCleanBytes(
                dailyGrowthBytes = 0L,
                freeBytes = (currentTotalBytes - currentUsedBytes).coerceAtLeast(0L),
                totalBytes = currentTotalBytes,
                recoverableBytes = recoverableBytes
            )
            return StorageForecastReport(
                hasEnoughData = false,
                dailyGrowthBytes = 0L,
                slopeBytesPerDay = 0.0,
                interceptBytes = currentUsedBytes.toDouble(),
                estimatedDaysUntilFull = null,
                recommendedCleanTodayBytes = cleanToday,
                headline = "Snapshots are from the same session — check back tomorrow to calculate daily usage rate.",
                isGrowing = false,
                actualPoints = actualPoints,
                projectedPoints = emptyList()
            )
        }

        // Ordinary Least Squares Linear Regression: y = m*x + c
        val meanX = xs.average()
        val meanY = ys.average()
        var numerator = 0.0
        var denominator = 0.0
        for (i in xs.indices) {
            val dx = xs[i] - meanX
            numerator += dx * (ys[i] - meanY)
            denominator += dx * dx
        }

        val slopeBytesPerDay = if (denominator > 1e-9) numerator / denominator else 0.0
        val interceptBytes = meanY - slopeBytesPerDay * meanX
        val dailyGrowth = slopeBytesPerDay.toLong()
        val freeBytes = (currentTotalBytes - currentUsedBytes).coerceAtLeast(0L)

        // Project 14 days into the future (or until 100% full, whichever is clearer on the chart)
        val lastX = xs.last()
        val horizonDays = 14
        val projectedPoints = (0..horizonDays step 2).map { step ->
            val futureDay = lastX + step
            val projBytes = (currentUsedBytes + slopeBytesPerDay * step)
                .toLong()
                .coerceIn(0L, currentTotalBytes)
            val projPct = ((projBytes.toDouble() / currentTotalBytes.toDouble()) * 100.0)
                .toFloat()
                .coerceIn(0f, 100f)
            ForecastDataPoint(
                dayOffset = futureDay.toFloat(),
                usedPercent = projPct,
                usedBytes = projBytes
            )
        }

        val recommendedClean = computeRecommendedCleanBytes(
            dailyGrowthBytes = dailyGrowth.coerceAtLeast(0L),
            freeBytes = freeBytes,
            totalBytes = currentTotalBytes,
            recoverableBytes = recoverableBytes
        )

        return if (slopeBytesPerDay > MIN_MEANINGFUL_SLOPE_BYTES) {
            val daysUntilFull = (freeBytes / slopeBytesPerDay).roundToInt().coerceIn(0, 9999)
            StorageForecastReport(
                hasEnoughData = true,
                dailyGrowthBytes = dailyGrowth,
                slopeBytesPerDay = slopeBytesPerDay,
                interceptBytes = interceptBytes,
                estimatedDaysUntilFull = daysUntilFull,
                recommendedCleanTodayBytes = recommendedClean,
                headline = if (daysUntilFull <= 1) {
                    "At your current usage, your device will be full in 1 day. We recommend cleaning ${FormatUtils.formatBytes(recommendedClean)} today."
                } else {
                    "At your current usage, your device will be full in $daysUntilFull days. We recommend cleaning ${FormatUtils.formatBytes(recommendedClean)} today."
                },
                isGrowing = true,
                actualPoints = actualPoints,
                projectedPoints = projectedPoints
            )
        } else if (slopeBytesPerDay < -MIN_MEANINGFUL_SLOPE_BYTES) {
            StorageForecastReport(
                hasEnoughData = true,
                dailyGrowthBytes = dailyGrowth,
                slopeBytesPerDay = slopeBytesPerDay,
                interceptBytes = interceptBytes,
                estimatedDaysUntilFull = null,
                recommendedCleanTodayBytes = recommendedClean,
                headline = "Healthy trend: freeing ~${FormatUtils.formatBytes(-dailyGrowth)}/day on average.",
                isGrowing = false,
                actualPoints = actualPoints,
                projectedPoints = projectedPoints
            )
        } else {
            StorageForecastReport(
                hasEnoughData = true,
                dailyGrowthBytes = dailyGrowth,
                slopeBytesPerDay = slopeBytesPerDay,
                interceptBytes = interceptBytes,
                estimatedDaysUntilFull = null,
                recommendedCleanTodayBytes = recommendedClean,
                headline = "Storage usage is stable (< 1 MB/day net change).",
                isGrowing = false,
                actualPoints = actualPoints,
                projectedPoints = projectedPoints
            )
        }
    }

    private fun computeRecommendedCleanBytes(
        dailyGrowthBytes: Long,
        freeBytes: Long,
        totalBytes: Long,
        recoverableBytes: Long
    ): Long {
        if (recoverableBytes > 0L) return recoverableBytes
        if (dailyGrowthBytes > 0L) {
            // Suggest freeing roughly 7 days of growth buffer (clamped to realistic bounds)
            return (dailyGrowthBytes * 7L).coerceIn(256L * 1024L * 1024L, (totalBytes / 5L).coerceAtLeast(512L * 1024L * 1024L))
        }
        val targetFree = (totalBytes * 0.20).toLong()
        return (targetFree - freeBytes).coerceAtLeast(512L * 1024L * 1024L)
    }
}
