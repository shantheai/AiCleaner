package com.example.utils

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.database.CleanHistoryEntity
import com.example.data.database.ScanHistoryEntity
import com.example.domain.model.CleanResultSummary
import com.example.domain.model.DeviceStorageSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 100% Offline Native Android PdfDocument Exporter:
 * Generates crisp, editorial storage & cleanup PDF reports directly through Android's built-in
 * `android.graphics.pdf.PdfDocument` and saves via SAF `CreateDocument("application/pdf")`.
 */
object CleanupReportPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 @ 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 44f
    private const val MAX_Y = 786f

    suspend fun exportHistoryAndReportPdf(
        context: Context,
        targetUri: Uri,
        appVersionLabel: String,
        storageSummary: DeviceStorageSummary,
        lastCleanResult: CleanResultSummary?,
        cleanHistory: List<CleanHistoryEntity>,
        scanHistory: List<ScanHistoryEntity>,
        totalBytesFreed: Long,
        totalFilesRemoved: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            val dateFmt = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.US)
            val generatedAt = dateFmt.format(Date())

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#101827")
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#65748B")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B6E8A")
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#253247")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#253247")
                textSize = 9.5f
                typeface = Typeface.MONOSPACE
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D8E2EE")
                strokeWidth = 1f
            }

            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = 52f

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > MAX_Y) {
                    canvas.drawText(
                        "AI Cleaner • Page $pageNumber • Generated offline",
                        MARGIN_X,
                        PAGE_HEIGHT - 28f,
                        subtitlePaint
                    )
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = 52f
                }
            }

            fun drawDivider() {
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
                y += 14f
            }

            // Editorial Header
            canvas.drawText("AI Cleaner — Local Storage & Cleanup Report", MARGIN_X, y, titlePaint)
            y += 18f
            canvas.drawText(
                "Developed by Shahanur • $appVersionLabel • Generated $generatedAt (100% Offline)",
                MARGIN_X,
                y,
                subtitlePaint
            )
            y += 14f
            drawDivider()

            // Section 1: Storage Snapshot
            canvas.drawText("1. Device Storage Snapshot (Android StatFs)", MARGIN_X, y, sectionPaint)
            y += 18f
            canvas.drawText(
                "Total: ${FormatUtils.formatBytes(storageSummary.totalBytes)}   |   Used: ${FormatUtils.formatBytes(storageSummary.usedBytes)} (${storageSummary.usedPercent}%)   |   Free: ${FormatUtils.formatBytes(storageSummary.freeBytes)}",
                MARGIN_X,
                y,
                monoPaint
            )
            y += 16f
            canvas.drawText(
                "Cumulative verified cleanup recorded locally: ${FormatUtils.formatBytes(totalBytesFreed)} across $totalFilesRemoved item(s).",
                MARGIN_X,
                y,
                bodyPaint
            )
            y += 20f

            // Section 2: Latest Truthful Cleanup Report (if available)
            if (lastCleanResult != null) {
                ensureSpace(100f)
                canvas.drawText("2. Latest Cleanup Operation Outcome", MARGIN_X, y, sectionPaint)
                y += 18f
                val requested = if (lastCleanResult.requestedCount > 0) {
                    lastCleanResult.requestedCount
                } else {
                    lastCleanResult.filesRemoved + lastCleanResult.skippedCount + lastCleanResult.failedCount
                }
                canvas.drawText(
                    "Requested: $requested  |  Completed: ${lastCleanResult.filesRemoved}  |  Skipped: ${lastCleanResult.skippedCount}  |  Failed: ${lastCleanResult.failedCount}",
                    MARGIN_X,
                    y,
                    monoPaint
                )
                y += 16f
                val deltaLabel = lastCleanResult.measuredFreeSpaceDeltaBytes?.let { delta ->
                    if (delta >= 0L) "+${FormatUtils.formatBytes(delta)}" else "-${FormatUtils.formatBytes(-delta)}"
                } ?: "Not measured"
                canvas.drawText(
                    "Verified deleted/trashed bytes: ${FormatUtils.formatBytes(lastCleanResult.bytesFreed)}   |   Measured StatFs free-space change: $deltaLabel",
                    MARGIN_X,
                    y,
                    bodyPaint
                )
                y += 16f
                canvas.drawText(
                    "Note: Filesystem accounting, Safe Trash Vault retention, and concurrent OS activity can make these values differ.",
                    MARGIN_X,
                    y,
                    subtitlePaint
                )
                y += 20f
            }

            // Section 3: Recorded Cleaning History
            ensureSpace(70f)
            canvas.drawText("3. Local Cleaning History (${cleanHistory.size} entries)", MARGIN_X, y, sectionPaint)
            y += 18f
            if (cleanHistory.isEmpty()) {
                canvas.drawText("No cleanup operations have been recorded yet.", MARGIN_X, y, bodyPaint)
                y += 18f
            } else {
                cleanHistory.take(30).forEach { entry ->
                    ensureSpace(22f)
                    val stamp = dateFmt.format(Date(entry.timestampMs))
                    val line = "$stamp  •  ${entry.filesRemoved} item(s)  •  ${FormatUtils.formatBytes(entry.bytesFreed)}  •  Duplicates: ${entry.duplicatesReviewed}"
                    canvas.drawText(line, MARGIN_X, y, monoPaint)
                    y += 16f
                }
            }

            y += 10f
            ensureSpace(70f)
            canvas.drawText("4. Recent Storage Scans (${scanHistory.size} entries)", MARGIN_X, y, sectionPaint)
            y += 18f
            if (scanHistory.isEmpty()) {
                canvas.drawText("No scan sessions recorded yet.", MARGIN_X, y, bodyPaint)
                y += 18f
            } else {
                scanHistory.take(20).forEach { scan ->
                    ensureSpace(22f)
                    val stamp = dateFmt.format(Date(scan.timestampMs))
                    canvas.drawText(
                        "$stamp  •  [${scan.scanMode}]  ${scan.filesScanned} files  •  Safe: ${FormatUtils.formatBytes(scan.safeBytes)}  •  Dups: ${scan.duplicateGroups}",
                        MARGIN_X,
                        y,
                        monoPaint
                    )
                    y += 15f
                }
            }

            y += 12f
            ensureSpace(46f)
            drawDivider()
            canvas.drawText(
                "Privacy & Safety Notice: Permanent deletion cannot be guaranteed recoverable once overwritten.",
                MARGIN_X,
                y,
                subtitlePaint
            )
            y += 14f
            canvas.drawText(
                "This report was generated 100% locally on your Android device without network transmission.",
                MARGIN_X,
                y,
                subtitlePaint
            )

            canvas.drawText(
                "AI Cleaner • Page $pageNumber • Generated offline",
                MARGIN_X,
                PAGE_HEIGHT - 28f,
                subtitlePaint
            )
            document.finishPage(page)

            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                document.writeTo(out)
                true
            } ?: false
        } catch (_: Exception) {
            false
        } finally {
            document.close()
        }
    }
}
