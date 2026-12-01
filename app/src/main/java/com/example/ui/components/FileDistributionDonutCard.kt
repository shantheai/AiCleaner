package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.FileCategory
import com.example.domain.model.ScanResultSummary
import com.example.ui.theme.ChartVioletDark
import com.example.ui.theme.ChartVioletLight
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

enum class DistributionBucketId {
    IMAGES,
    VIDEOS,
    DOCUMENTS,
    OTHER
}

@Immutable
private data class FileDistributionSlice(
    val id: DistributionBucketId,
    val label: String,
    val actionLabel: String,
    val bytes: Long,
    val fileCount: Int,
    val shareLabel: String,
    val color: Color,
    val icon: ImageVector,
    val testTag: String
)

@Immutable
private data class DonutArcGeometry(
    val slice: FileDistributionSlice,
    val startAngle: Float,
    val sweepAngle: Float
)

/**
 * Interactive frosted Deep Liquid Glass donut chart summarizing scanned file storage
 * across Images, Videos, Documents, and Other.
 *
 * Interaction model:
 * - Tap any ring slice or legend chip to inspect and highlight that category's stats.
 * - Tap the illuminated action label pill to navigate directly into that category.
 * - Tap the active slice/chip again (or the clear icon) to return to the total overview.
 */
@Composable
fun FileDistributionDonutCard(
    scanResult: ScanResultSummary,
    hindi: Boolean,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenVideoCleaner: () -> Unit,
    onOpenFolderExplorer: () -> Unit,
    onRunSmartScan: () -> Unit,
    cachedDistribution: com.example.data.database.FileDistributionCacheEntity? = null,
    isBackgroundRefreshing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current

    val imagesColor = palette.primary
    val videosColor = if (palette.isDark) ChartVioletDark else ChartVioletLight
    val documentsColor = palette.warning
    val otherColor = if (palette.primary == palette.success) palette.secondary else palette.success

    val usingCachedSnapshot = !scanResult.hasCompletedScan &&
        cachedDistribution != null &&
        cachedDistribution.updatedAtMs > 0L

    val slices = remember(
        scanResult.hasCompletedScan,
        scanResult.files,
        cachedDistribution,
        hindi,
        imagesColor,
        videosColor,
        documentsColor,
        otherColor
    ) {
        var imageBytes = 0L
        var imageCount = 0
        var videoBytes = 0L
        var videoCount = 0
        var docBytes = 0L
        var docCount = 0
        var otherBytes = 0L
        var otherCount = 0

        if (scanResult.hasCompletedScan) {
            scanResult.files.forEach { file ->
                when (file.category) {
                    FileCategory.IMAGES -> {
                        imageBytes += file.sizeBytes
                        imageCount++
                    }
                    FileCategory.VIDEOS -> {
                        videoBytes += file.sizeBytes
                        videoCount++
                    }
                    FileCategory.DOCUMENTS -> {
                        docBytes += file.sizeBytes
                        docCount++
                    }
                    else -> {
                        otherBytes += file.sizeBytes
                        otherCount++
                    }
                }
            }
        } else if (cachedDistribution != null && cachedDistribution.updatedAtMs > 0L) {
            imageBytes = cachedDistribution.imagesBytes
            imageCount = cachedDistribution.imagesCount
            videoBytes = cachedDistribution.videosBytes
            videoCount = cachedDistribution.videosCount
            docBytes = cachedDistribution.documentsBytes
            docCount = cachedDistribution.documentsCount
            otherBytes = cachedDistribution.audioBytes +
                cachedDistribution.archivesBytes +
                cachedDistribution.downloadsBytes +
                cachedDistribution.otherBytes
            otherCount = cachedDistribution.audioCount +
                cachedDistribution.archivesCount +
                cachedDistribution.downloadsCount +
                cachedDistribution.otherCount
        }

        val totalBytes = (imageBytes + videoBytes + docBytes + otherBytes).coerceAtLeast(1L)

        fun formatShare(bytes: Long): String {
            if (bytes <= 0L) return "0%"
            val pct = ((bytes.toDouble() / totalBytes.toDouble()) * 100.0).roundToInt()
            return if (pct == 0) "<1%" else "$pct%"
        }

        listOf(
            FileDistributionSlice(
                id = DistributionBucketId.IMAGES,
                label = FormatUtils.bilingual("Images", "इमेज", hindi),
                actionLabel = FormatUtils.bilingual("Open Images", "इमेज खोलें", hindi),
                bytes = imageBytes,
                fileCount = imageCount,
                shareLabel = formatShare(imageBytes),
                color = imagesColor,
                icon = Icons.Outlined.Image,
                testTag = "files_chart_legend_images"
            ),
            FileDistributionSlice(
                id = DistributionBucketId.VIDEOS,
                label = FormatUtils.bilingual("Videos", "वीडियो", hindi),
                actionLabel = FormatUtils.bilingual("Open Videos", "वीडियो खोलें", hindi),
                bytes = videoBytes,
                fileCount = videoCount,
                shareLabel = formatShare(videoBytes),
                color = videosColor,
                icon = Icons.Outlined.VideoLibrary,
                testTag = "files_chart_legend_videos"
            ),
            FileDistributionSlice(
                id = DistributionBucketId.DOCUMENTS,
                label = FormatUtils.bilingual("Documents", "डॉक्यूमेंट्स", hindi),
                actionLabel = FormatUtils.bilingual("Open Documents", "डॉक्यूमेंट्स खोलें", hindi),
                bytes = docBytes,
                fileCount = docCount,
                shareLabel = formatShare(docBytes),
                color = documentsColor,
                icon = Icons.Outlined.Description,
                testTag = "files_chart_legend_documents"
            ),
            FileDistributionSlice(
                id = DistributionBucketId.OTHER,
                label = FormatUtils.bilingual("Other", "अन्य", hindi),
                actionLabel = FormatUtils.bilingual("Explore Other", "अन्य फ़ाइलें देखें", hindi),
                bytes = otherBytes,
                fileCount = otherCount,
                shareLabel = formatShare(otherBytes),
                color = otherColor,
                icon = Icons.Outlined.FolderOpen,
                testTag = "files_chart_legend_other"
            )
        )
    }

    val totalScannedBytes = remember(slices) { slices.sumOf { it.bytes } }
    val totalScannedFiles = remember(slices) { slices.sumOf { it.fileCount } }
    val hasData = (scanResult.hasCompletedScan || usingCachedSnapshot) && totalScannedBytes > 0L

    var selectedBucketName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedSlice = remember(selectedBucketName, slices, hasData) {
        if (!hasData) null else slices.firstOrNull { it.id.name == selectedBucketName }
    }

    val openSliceDestination: (FileDistributionSlice) -> Unit = { slice ->
        when (slice.id) {
            DistributionBucketId.IMAGES -> onOpenCategory(FileCategory.IMAGES)
            DistributionBucketId.VIDEOS -> onOpenVideoCleaner()
            DistributionBucketId.DOCUMENTS -> onOpenCategory(FileCategory.DOCUMENTS)
            DistributionBucketId.OTHER -> onOpenFolderExplorer()
        }
    }

    val toggleSliceSelection: (DistributionBucketId?) -> Unit = { targetId ->
        val next = if (targetId == null || selectedBucketName == targetId.name) null else targetId.name
        if (next != selectedBucketName) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        selectedBucketName = next
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("files_distribution_donut_card"),
        cornerRadius = 22.dp,
        elevated = false,
        accentBorder = selectedSlice?.color,
        contentPadding = 18.dp
    ) {
        // Card Header Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FormatUtils.bilingual("File distribution", "फ़ाइल वितरण", hindi),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        isBackgroundRefreshing && hasData -> FormatUtils.bilingual(
                            "Updating in background…",
                            "बैकग्राउंड में अपडेट हो रहा है…",
                            hindi
                        )
                        hasData && selectedSlice != null -> FormatUtils.bilingual(
                            "Tap the action pill below to open ${selectedSlice.label}",
                            "${selectedSlice.label} खोलने के लिए नीचे टैप करें",
                            hindi
                        )
                        hasData && usingCachedSnapshot -> FormatUtils.bilingual(
                            "Last scan · Tap any slice to inspect",
                            "पिछला स्कैन · जांचने के लिए टैप करें",
                            hindi
                        )
                        hasData -> FormatUtils.bilingual(
                            "Tap any slice or category to inspect",
                            "जांचने के लिए किसी भी श्रेणी पर टैप करें",
                            hindi
                        )
                        isBackgroundRefreshing -> FormatUtils.bilingual(
                            "Refreshing device storage…",
                            "स्टोरेज रिफ़्रेश हो रहा है…",
                            hindi
                        )
                        else -> FormatUtils.bilingual(
                            "Scan device to visualize storage by file type",
                            "फ़ाइल प्रकार के अनुसार स्टोरेज देखने के लिए स्कैन करें",
                            hindi
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isBackgroundRefreshing) palette.primary else palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (hasData) {
                if (selectedSlice != null) {
                    IconButton(
                        onClick = { toggleSliceSelection(null) },
                        modifier = Modifier.testTag("files_chart_clear_selection_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = FormatUtils.bilingual("Clear selection", "चयन हटाएं", hindi),
                            tint = palette.textMuted
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (isBackgroundRefreshing) palette.primary.copy(alpha = 0.14f) else palette.glassElevated)
                            .border(
                                0.5.dp,
                                if (isBackgroundRefreshing) palette.primary.copy(alpha = 0.40f) else palette.glassBorder,
                                RoundedCornerShape(100.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isBackgroundRefreshing) {
                                FormatUtils.bilingual("Refreshing…", "रिफ़्रेश…", hindi)
                            } else {
                                "$totalScannedFiles ${FormatUtils.bilingual("files", "फ़ाइलें", hindi)}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isBackgroundRefreshing) palette.primary else palette.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!hasData) {
            EmptyDistributionState(
                hindi = hindi,
                onRunSmartScan = onRunSmartScan
            )
        } else {
            val activeSlices = remember(slices) { slices.filter { it.bytes > 0L } }
            val arcGeometries = remember(activeSlices, totalScannedBytes) {
                computeDonutGeometries(activeSlices, totalScannedBytes)
            }

            var appeared by remember { mutableStateOf(config.effectiveReducedMotion) }
            LaunchedEffect(Unit) { appeared = true }
            val sweepProgress by animateFloatAsState(
                targetValue = if (appeared || config.effectiveReducedMotion) 1f else 0f,
                animationSpec = tween(
                    durationMillis = if (config.effectiveReducedMotion) 0 else 700,
                    easing = FastOutSlowInEasing
                ),
                label = "files_donut_sweep"
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 500.dp

                if (isWide) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        InteractiveDonutRing(
                            arcGeometries = arcGeometries,
                            selectedSlice = selectedSlice,
                            totalScannedBytes = totalScannedBytes,
                            totalScannedFiles = totalScannedFiles,
                            sweepProgress = sweepProgress,
                            reducedMotion = config.effectiveReducedMotion,
                            hindi = hindi,
                            ringSize = 188.dp,
                            onSelectBucket = toggleSliceSelection
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SelectedSliceActionPill(
                                selectedSlice = selectedSlice,
                                reducedMotion = config.effectiveReducedMotion,
                                hindi = hindi,
                                onOpenSlice = openSliceDestination
                            )
                            LegendChipGrid(
                                slices = slices,
                                selectedId = selectedSlice?.id,
                                onToggleSlice = toggleSliceSelection
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        InteractiveDonutRing(
                            arcGeometries = arcGeometries,
                            selectedSlice = selectedSlice,
                            totalScannedBytes = totalScannedBytes,
                            totalScannedFiles = totalScannedFiles,
                            sweepProgress = sweepProgress,
                            reducedMotion = config.effectiveReducedMotion,
                            hindi = hindi,
                            ringSize = 188.dp,
                            onSelectBucket = toggleSliceSelection
                        )

                        SelectedSliceActionPill(
                            selectedSlice = selectedSlice,
                            reducedMotion = config.effectiveReducedMotion,
                            hindi = hindi,
                            onOpenSlice = openSliceDestination,
                            modifier = Modifier.padding(top = 12.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        LegendChipGrid(
                            slices = slices,
                            selectedId = selectedSlice?.id,
                            onToggleSlice = toggleSliceSelection
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDistributionState(
    hindi: Boolean,
    onRunSmartScan: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(116.dp)
                .semantics {
                    contentDescription = FormatUtils.bilingual(
                        "Empty file distribution chart. Run Smart Scan to inspect files.",
                        "खाली फ़ाइल वितरण चार्ट। फ़ाइलें जांचने के लिए स्मार्ट स्कैन चलाएं।",
                        hindi
                    )
                }
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokePx = 14.dp.toPx()
                val inset = strokePx / 2f + 4.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = palette.glassElevated,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = palette.glassBorder,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "0 B",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.textPrimary
                )
                Text(
                    text = FormatUtils.bilingual("Unscanned", "स्कैन नहीं", hindi),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = FormatUtils.bilingual(
                    "See how Images, Videos, Documents, and Other files share your storage.",
                    "देखें कि इमेज, वीडियो, डॉक्यूमेंट्स और अन्य फ़ाइलें आपका स्टोरेज कैसे उपयोग करती हैं।",
                    hindi
                ),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted
            )
            Button(
                onClick = onRunSmartScan,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimaryButton
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("files_chart_run_scan_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = FormatUtils.bilingual("Run Smart Scan", "स्मार्ट स्कैन चलाएं", hindi),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun InteractiveDonutRing(
    arcGeometries: List<DonutArcGeometry>,
    selectedSlice: FileDistributionSlice?,
    totalScannedBytes: Long,
    totalScannedFiles: Int,
    sweepProgress: Float,
    reducedMotion: Boolean,
    hindi: Boolean,
    ringSize: Dp,
    onSelectBucket: (DistributionBucketId?) -> Unit
) {
    val palette = LocalGlassPalette.current
    val highlightWeight by animateFloatAsState(
        targetValue = if (selectedSlice != null) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 240, easing = FastOutSlowInEasing),
        label = "slice_highlight_weight"
    )

    val ringDescription = remember(selectedSlice, totalScannedBytes, totalScannedFiles, hindi) {
        if (selectedSlice != null) {
            "${selectedSlice.label}: ${FormatUtils.formatBytes(selectedSlice.bytes)}, ${selectedSlice.shareLabel}, ${selectedSlice.fileCount} ${FormatUtils.bilingual("files", "फ़ाइलें", hindi)}"
        } else {
            "${FormatUtils.bilingual("File distribution chart", "फ़ाइल वितरण चार्ट", hindi)}: ${FormatUtils.formatBytes(totalScannedBytes)}, $totalScannedFiles ${FormatUtils.bilingual("files", "फ़ाइलें", hindi)}"
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(ringSize)
            .testTag("files_distribution_donut_canvas")
            .semantics { contentDescription = ringDescription }
            .pointerInput(arcGeometries, selectedSlice?.id) {
                detectTapGestures { tapOffset ->
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    val dx = tapOffset.x - centerX
                    val dy = tapOffset.y - centerY
                    val distance = hypot(dx, dy)

                    val outerPaddingPx = 16.dp.toPx()
                    val ringRadius = (min(size.width, size.height) - outerPaddingPx * 2f) / 2f
                    val innerHitBound = ringRadius - 26.dp.toPx()
                    val outerHitBound = ringRadius + 24.dp.toPx()

                    if (distance in innerHitBound..outerHitBound && arcGeometries.isNotEmpty()) {
                        val rawDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        val fromTopClockwise = ((rawDeg + 90f) + 360f) % 360f

                        val hit = arcGeometries.firstOrNull { arc ->
                            val arcStart = ((arc.startAngle + 90f) + 360f) % 360f
                            val arcEnd = arcStart + arc.sweepAngle
                            fromTopClockwise in arcStart..arcEnd ||
                                (arcEnd > 360f && fromTopClockwise <= (arcEnd - 360f))
                        } ?: arcGeometries.last()

                        onSelectBucket(hit.slice.id)
                    } else if (distance < innerHitBound && selectedSlice != null) {
                        onSelectBucket(null)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val baseStrokePx = 18.dp.toPx()
            val expandedStrokePx = baseStrokePx + (6.dp.toPx() * highlightWeight)
            val haloStrokePx = expandedStrokePx + 10.dp.toPx()
            val inset = 16.dp.toPx()
            val arcDiameter = min(size.width, size.height) - inset * 2f
            val topLeft = Offset(
                (size.width - arcDiameter) / 2f,
                (size.height - arcDiameter) / 2f
            )
            val arcSize = Size(arcDiameter, arcDiameter)

            // Frosted optical base track ring
            drawArc(
                color = palette.glassElevated,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = baseStrokePx, cap = StrokeCap.Butt)
            )

            // Draw each category arc
            val gapDegrees = if (arcGeometries.size > 1) 3.2f else 0f
            arcGeometries.forEach { arc ->
                val isSelected = selectedSlice?.id == arc.slice.id
                val visibleSweep = ((arc.sweepAngle - gapDegrees).coerceAtLeast(1.5f)) * sweepProgress
                val animatedStart = -90f + ((arc.startAngle + 90f) * sweepProgress)

                if (visibleSweep <= 0f) return@forEach

                val arcAlpha = when {
                    selectedSlice == null -> 0.96f
                    isSelected -> 1f
                    else -> 0.30f
                }

                // Soft luminous glass halo behind the selected slice
                if (isSelected) {
                    drawArc(
                        color = arc.slice.color.copy(alpha = 0.22f * highlightWeight),
                        startAngle = animatedStart,
                        sweepAngle = visibleSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = haloStrokePx, cap = StrokeCap.Butt)
                    )
                }

                drawArc(
                    color = arc.slice.color.copy(alpha = arcAlpha),
                    startAngle = animatedStart,
                    sweepAngle = visibleSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(
                        width = if (isSelected) expandedStrokePx else baseStrokePx,
                        cap = StrokeCap.Butt
                    )
                )
            }

            // Subtle inner specular hairline ring for optical glass depth
            val innerRingInset = inset + baseStrokePx / 2f + 2.dp.toPx()
            val innerDiameter = (min(size.width, size.height) - innerRingInset * 2f).coerceAtLeast(1f)
            drawArc(
                color = if (palette.isDark) Color.White.copy(alpha = 0.14f) else palette.glassBorder,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(
                    (size.width - innerDiameter) / 2f,
                    (size.height - innerDiameter) / 2f
                ),
                size = Size(innerDiameter, innerDiameter),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Dynamic Center Readout
        AnimatedContent(
            targetState = selectedSlice,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                }
            },
            label = "files_donut_center_readout"
        ) { active ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(ringSize - 58.dp)
                    .testTag("files_chart_center_readout")
            ) {
                if (active != null) {
                    Text(
                        text = active.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = active.color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = FormatUtils.formatBytes(active.bytes),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${active.shareLabel} · ${active.fileCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = FormatUtils.formatBytes(totalScannedBytes),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = FormatUtils.bilingual("Scanned", "स्कैन किया गया", hindi),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = FormatUtils.bilingual("Tap a slice", "स्लाइस टैप करें", hindi),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.primary,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedSliceActionPill(
    selectedSlice: FileDistributionSlice?,
    reducedMotion: Boolean,
    hindi: Boolean,
    onOpenSlice: (FileDistributionSlice) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    AnimatedVisibility(
        visible = selectedSlice != null,
        enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(200)) + expandVertically(tween(220)),
        exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(150)) + shrinkVertically(tween(180)),
        modifier = modifier.fillMaxWidth()
    ) {
        val slice = selectedSlice ?: return@AnimatedVisibility
        val pillShape = RoundedCornerShape(100.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(pillShape)
                .background(slice.color.copy(alpha = if (palette.isDark) 0.16f else 0.12f))
                .border(1.dp, slice.color.copy(alpha = 0.55f), pillShape)
                .clickable(
                    role = Role.Button,
                    onClick = { onOpenSlice(slice) }
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("files_chart_open_category_btn")
                .semantics(mergeDescendants = true) {
                    contentDescription = "${slice.actionLabel}, ${FormatUtils.formatBytes(slice.bytes)}, ${slice.fileCount} ${FormatUtils.bilingual("files", "फ़ाइलें", hindi)}"
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = slice.icon,
                    contentDescription = null,
                    tint = slice.color,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = slice.actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${FormatUtils.formatBytes(slice.bytes)} · ${slice.shareLabel} · ${slice.fileCount} ${FormatUtils.bilingual("files", "फ़ाइलें", hindi)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = slice.color,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun LegendChipGrid(
    slices: List<FileDistributionSlice>,
    selectedId: DistributionBucketId?,
    onToggleSlice: (DistributionBucketId) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        slices.chunked(2).forEach { rowSlices ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowSlices.forEach { slice ->
                    DistributionLegendChip(
                        slice = slice,
                        isSelected = slice.id == selectedId,
                        onClick = { onToggleSlice(slice.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowSlices.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DistributionLegendChip(
    slice: FileDistributionSlice,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val chipShape = RoundedCornerShape(14.dp)
    val bgColor = if (isSelected) {
        slice.color.copy(alpha = if (palette.isDark) 0.16f else 0.12f)
    } else {
        palette.glassElevated
    }
    val borderColor = if (isSelected) {
        slice.color.copy(alpha = 0.65f)
    } else {
        palette.glassBorder
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 52.dp)
            .clip(chipShape)
            .background(bgColor)
            .border(width = if (isSelected) 1.dp else 0.5.dp, color = borderColor, shape = chipShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(slice.testTag)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = "${slice.label}, ${FormatUtils.formatBytes(slice.bytes)}, ${slice.shareLabel}"
            }
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(slice.color)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = slice.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = slice.shareLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isSelected) slice.color else palette.textMuted,
                    maxLines = 1
                )
            }
            Text(
                text = FormatUtils.formatBytes(slice.bytes),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun computeDonutGeometries(
    activeSlices: List<FileDistributionSlice>,
    totalBytes: Long
): List<DonutArcGeometry> {
    if (activeSlices.isEmpty() || totalBytes <= 0L) return emptyList()
    if (activeSlices.size == 1) {
        return listOf(
            DonutArcGeometry(
                slice = activeSlices.first(),
                startAngle = -90f,
                sweepAngle = 360f
            )
        )
    }

    // Guarantee small non-zero buckets remain visually tappable (min 8 degrees),
    // then normalize so total sweep equals exactly 360 degrees.
    val minSweep = 8f
    val rawSweeps = activeSlices.map { slice ->
        ((slice.bytes.toDouble() / totalBytes.toDouble()) * 360.0).toFloat().coerceAtLeast(minSweep)
    }
    val rawSum = rawSweeps.sum().coerceAtLeast(1f)
    val scale = 360f / rawSum

    var cursor = -90f
    return activeSlices.mapIndexed { idx, slice ->
        val sweep = rawSweeps[idx] * scale
        val arc = DonutArcGeometry(
            slice = slice,
            startAngle = cursor,
            sweepAngle = sweep
        )
        cursor += sweep
        arc
    }
}
