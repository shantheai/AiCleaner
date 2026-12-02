package com.example.ui.clean

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.domain.model.FileCategory
import com.example.domain.model.ScannedFile
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SwipeDeckFilter(val label: String) {
    SMART("Smart Mix"),
    ALL("All Photos"),
    SCREENSHOTS("Screenshots"),
    BLURRY("Blurry / Dark"),
    LARGE("Large (>1 MB)")
}

private data class SwipeDecisionEntry(
    val file: ScannedFile,
    val trashed: Boolean
)

/**
 * Swipe-to-Clean Photo Studio:
 * - Category & Month filter bar (Smart Mix, All Photos, Screenshots, Blurry/Dark, Large, plus real Month chips)
 * - Stacked tactile card deck with spring physics (Swipe Left = Queue Trash, Swipe Right = Keep Safe)
 * - Instant Undo stack, live MB queued HUD, and safe Review & Confirm Trash tray
 * - Zero-permission Android Photo Picker fallback when storage access is not granted
 */
@Composable
fun SwipeReviewScreen(
    allFiles: List<ScannedFile>,
    hindi: Boolean,
    aiModelReady: Boolean = false,
    onClassifyPhoto: (ScannedFile) -> Unit = {},
    onPickPhotos: () -> Unit = {},
    onBack: () -> Unit,
    onCommitTrashQueue: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current
    val monthFormatter = remember { SimpleDateFormat("MMM yyyy", Locale.US) }

    val allPhotoCandidates = remember(allFiles) {
        allFiles
            .filter { it.category == FileCategory.IMAGES }
            .sortedByDescending { it.lastModifiedMs }
    }

    val availableMonths = remember(allPhotoCandidates) {
        allPhotoCandidates
            .filter { it.lastModifiedMs > 0L }
            .map { monthFormatter.format(Date(it.lastModifiedMs)) }
            .distinct()
            .take(8)
    }

    var activeFilter by rememberSaveable { mutableStateOf(SwipeDeckFilter.SMART) }
    var selectedMonth by rememberSaveable { mutableStateOf<String?>(null) }

    val reviewDeck = remember(allPhotoCandidates, activeFilter, selectedMonth) {
        val monthFiltered = if (selectedMonth != null) {
            allPhotoCandidates.filter {
                it.lastModifiedMs > 0L && monthFormatter.format(Date(it.lastModifiedMs)) == selectedMonth
            }
        } else {
            allPhotoCandidates
        }

        val categoryFiltered = when (activeFilter) {
            SwipeDeckFilter.SMART -> {
                val prioritized = monthFiltered.filter {
                    it.isScreenshot || it.isBlurryCandidate || it.isDarkOrOverexposed ||
                        it.messengerApp != null || it.sizeBytes > 1_000_000L
                }
                (if (prioritized.isNotEmpty()) prioritized else monthFiltered)
                    .sortedByDescending {
                        (if (it.isBlurryCandidate) 4 else 0) +
                            (if (it.isDarkOrOverexposed) 3 else 0) +
                            (if (it.isScreenshot) 2 else 0) +
                            (if (it.messengerApp != null) 1 else 0)
                    }
            }
            SwipeDeckFilter.ALL -> monthFiltered
            SwipeDeckFilter.SCREENSHOTS -> monthFiltered.filter { it.isScreenshot }
            SwipeDeckFilter.BLURRY -> monthFiltered.filter { it.isBlurryCandidate || it.isDarkOrOverexposed }
            SwipeDeckFilter.LARGE -> monthFiltered.filter { it.sizeBytes >= 1_000_000L }.sortedByDescending { it.sizeBytes }
        }
        categoryFiltered.take(120)
    }

    var currentIndex by rememberSaveable(activeFilter, selectedMonth, reviewDeck.size) { mutableIntStateOf(0) }
    var savedQueuedIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val queuedForTrash = remember(allPhotoCandidates) {
        mutableStateListOf<ScannedFile>().apply {
            val lookup = allPhotoCandidates.associateBy { it.id }
            savedQueuedIds.mapNotNullTo(this) { lookup[it] }
        }
    }
    val decisionHistory = remember { mutableStateListOf<SwipeDecisionEntry>() }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var showReviewSheet by remember { mutableStateOf(false) }

    val animatedOffset by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipe_offset"
    )

    fun decide(trash: Boolean) {
        if (currentIndex >= reviewDeck.size) return
        val item = reviewDeck[currentIndex]
        if (trash && queuedForTrash.none { it.id == item.id }) {
            queuedForTrash.add(item)
            savedQueuedIds = queuedForTrash.map { it.id }
        }
        decisionHistory.add(SwipeDecisionEntry(item, trash))
        currentIndex++
        dragOffsetX = 0f
    }

    fun undoLast() {
        if (currentIndex <= 0 || decisionHistory.isEmpty()) return
        val last = decisionHistory.removeAt(decisionHistory.lastIndex)
        currentIndex = (currentIndex - 1).coerceAtLeast(0)
        if (last.trashed) {
            queuedForTrash.removeAll { it.id == last.file.id }
            savedQueuedIds = queuedForTrash.map { it.id }
        }
        dragOffsetX = 0f
    }

    val queuedBytes = queuedForTrash.sumOf { it.sizeBytes }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top Bar
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    testTagName = "swipe_back_btn"
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = FormatUtils.bilingual("Swipe-to-Clean Studio", "स्वाइप-टू-क्लीन स्टूडियो", hindi),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Left = Queue Trash • Right = Keep Safe",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary
                    )
                }
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo last swipe",
                    onClick = { undoLast() },
                    testTagName = "swipe_undo_btn"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Deck Category Filter Bar
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(SwipeDeckFilter.entries) { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("swipe_filter_${filter.name.lowercase()}")
                    )
                }
            }

            // Optional Month Filter Row
            if (availableMonths.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedMonth == null,
                            onClick = { selectedMonth = null },
                            leadingIcon = {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            label = { Text("All Months", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("swipe_month_all")
                        )
                    }
                    items(availableMonths) { month ->
                        FilterChip(
                            selected = selectedMonth == month,
                            onClick = { selectedMonth = if (selectedMonth == month) null else month },
                            label = { Text(month, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("swipe_month_${month.replace(" ", "_")}")
                        )
                    }
                }
            }

            // Live Session HUD Pill
            if (reviewDeck.isNotEmpty() || queuedForTrash.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.glassElevated.copy(alpha = 0.8f))
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("swipe_session_hud")
                ) {
                    Text(
                        text = if (currentIndex < reviewDeck.size) {
                            "Card ${currentIndex + 1} of ${reviewDeck.size}"
                        } else {
                            "Reviewed ${reviewDeck.size} photos"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${queuedForTrash.size} queued • ${FormatUtils.formatBytes(queuedBytes)} to free",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (queuedForTrash.isNotEmpty()) palette.danger else palette.textMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (reviewDeck.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LiquidGlassCard(cornerRadius = 24.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.Swipe, tint = palette.primary, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (allPhotoCandidates.isEmpty()) "Ready to Triage Your Gallery" else "No Photos in This Filter",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (allPhotoCandidates.isEmpty()) {
                                "Run a Smart Scan or pick photos directly with zero-permission Android Photo Picker to start swiping left to trash or right to keep."
                            } else {
                                "Switch to \"All Photos\" or clear the month filter to review other images in your gallery."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        GlassCTA(
                            text = if (allPhotoCandidates.isEmpty()) "Pick Photos with Photo Picker" else "Show All Photos",
                            icon = Icons.Rounded.PhotoLibrary,
                            onClick = {
                                if (allPhotoCandidates.isEmpty()) {
                                    onPickPhotos()
                                } else {
                                    activeFilter = SwipeDeckFilter.ALL
                                    selectedMonth = null
                                }
                            },
                            testTagName = "swipe_empty_action_btn"
                        )
                    }
                }
            } else if (currentIndex >= reviewDeck.size) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.success) {
                        Text(
                            text = "Deck Complete!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.success
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You triaged all ${reviewDeck.size} photo(s) in this deck and staged ${queuedForTrash.size} item(s) (${FormatUtils.formatBytes(queuedBytes)}) for recoverable Safe Trash.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { currentIndex = 0 },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Review Deck Again", color = palette.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                val activePhoto = reviewDeck[currentIndex]
                val nextPhoto = reviewDeck.getOrNull(currentIndex + 1)

                LaunchedEffect(activePhoto.id, activePhoto.aiLabel) {
                    if (activePhoto.aiLabel.isNullOrBlank()) {
                        onClassifyPhoto(activePhoto)
                    }
                }

                val stampAlpha = (abs(animatedOffset) / 200f).coerceIn(0f, 1f)
                val isSwipingRight = animatedOffset > 20f
                val isSwipingLeft = animatedOffset < -20f

                // Stacked Deck Box (Next Card Peeking Behind Active Card)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (nextPhoto != null) {
                        val peekScale = (0.94f + 0.05f * stampAlpha).coerceAtMost(0.99f)
                        LiquidGlassCard(
                            cornerRadius = 28.dp,
                            contentPadding = 14.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = 10.dp)
                                .scale(peekScale)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(290.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(palette.glassElevated)
                            ) {
                                val context = LocalContext.current
                                AsyncImage(
                                    model = remember(nextPhoto.uri) {
                                        ImageRequest.Builder(context)
                                            .data(nextPhoto.uri)
                                            .size(600, 600)
                                            .crossfade(false)
                                            .build()
                                    },
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.height(52.dp))
                        }
                    }

                    LiquidGlassCard(
                        cornerRadius = 28.dp,
                        elevated = true,
                        accentBorder = when {
                            isSwipingRight -> palette.success
                            isSwipingLeft -> palette.danger
                            else -> palette.primary
                        },
                        contentPadding = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                            .rotate((animatedOffset / 28f).coerceIn(-14f, 14f))
                            .pointerInput(activePhoto.id) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragOffsetX += dragAmount
                                    },
                                    onDragEnd = {
                                        when {
                                            dragOffsetX > 165f -> decide(trash = false)
                                            dragOffsetX < -165f -> decide(trash = true)
                                            else -> dragOffsetX = 0f
                                        }
                                    },
                                    onDragCancel = { dragOffsetX = 0f }
                                )
                            }
                            .testTag("swipe_active_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(palette.glassElevated)
                        ) {
                            val context = LocalContext.current
                            AsyncImage(
                                model = remember(activePhoto.uri) {
                                    ImageRequest.Builder(context)
                                        .data(activePhoto.uri)
                                        .size(800, 800)
                                        .crossfade(true)
                                        .build()
                                },
                                contentDescription = activePhoto.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (isSwipingRight) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(16.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.success.copy(alpha = 0.88f * stampAlpha))
                                        .border(2.dp, Color.White, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("KEEP", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }
                            } else if (isSwipingLeft) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(16.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.danger.copy(alpha = 0.88f * stampAlpha))
                                        .border(2.dp, Color.White, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("TRASH", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = activePhoto.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = FormatUtils.formatBytes(activePhoto.sizeBytes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.primary
                            )
                        }
                        Text(
                            text = buildString {
                                append(activePhoto.folderLabel)
                                if (activePhoto.lastModifiedMs > 0L) {
                                    append(" • ")
                                    append(monthFormatter.format(Date(activePhoto.lastModifiedMs)))
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.secondary.copy(alpha = 0.14f))
                                .border(1.dp, palette.secondary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("swipe_ai_classification_badge")
                        ) {
                            if (activePhoto.aiLabel.isNullOrBlank()) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.8.dp,
                                    color = palette.primary
                                )
                                Text(
                                    text = if (aiModelReady) "On-device AI classifying..." else "Analyzing photo locally...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "AI classification",
                                    tint = palette.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                val tagLine = buildString {
                                    append("AI: ")
                                    append(activePhoto.aiCategory ?: activePhoto.aiLabel)
                                    if (!activePhoto.aiLabel.isNullOrBlank() && activePhoto.aiLabel != activePhoto.aiCategory) {
                                        append(" • ${activePhoto.aiLabel}")
                                    }
                                    activePhoto.aiConfidencePercent?.let { append(" ($it%)") }
                                }
                                Text(
                                    text = tagLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 1-Hand Accessible Action Bar (Trash / Undo / Keep)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { decide(trash = true) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("swipe_trash_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.danger)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Trash", color = palette.danger, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { decide(trash = false) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("swipe_keep_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.success)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Keep", color = palette.success, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (queuedForTrash.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                GlassCTA(
                    text = "Review & Clean ${queuedForTrash.size} Queued (${FormatUtils.formatBytes(queuedBytes)})",
                    icon = Icons.Rounded.DeleteOutline,
                    isDanger = true,
                    onClick = { showReviewSheet = true },
                    testTagName = "swipe_commit_queue_btn"
                )
            }
        }
    }

    // Safe Batch Review Confirmation Dialog before moving to Trash Vault
    if (showReviewSheet && queuedForTrash.isNotEmpty()) {
        val reviewBytes = queuedForTrash.sumOf { it.sizeBytes }
        AlertDialog(
            onDismissRequest = { showReviewSheet = false },
            title = {
                Text(
                    text = "Review ${queuedForTrash.size} Staged Photo(s)",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Uncheck any photo to keep it safe. Confirmed items move to your recoverable Trash Vault (${FormatUtils.formatBytes(reviewBytes)}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        items(queuedForTrash.toList(), key = { it.id }) { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.glassElevated.copy(alpha = 0.65f))
                                    .clickable { queuedForTrash.removeAll { it.id == item.id } }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                AsyncImage(
                                    model = item.uri,
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = FormatUtils.formatBytes(item.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                                Checkbox(
                                    checked = true,
                                    onCheckedChange = { checked ->
                                        if (!checked) queuedForTrash.removeAll { it.id == item.id }
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val idsToClean = queuedForTrash.map { it.id }.toSet()
                        showReviewSheet = false
                        queuedForTrash.clear()
                        onCommitTrashQueue(idsToClean)
                    },
                    modifier = Modifier.testTag("swipe_confirm_review_clean_btn")
                ) {
                    Text(
                        text = "Move to Trash (${FormatUtils.formatBytes(reviewBytes)})",
                        color = palette.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewSheet = false }) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Keep Swiping", color = palette.textMuted)
                }
            }
        )
    }
}
