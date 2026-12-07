package com.example.ui.clean

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.domain.model.FileCategory
import com.example.domain.model.ScannedFile
import com.example.domain.model.SwipeSessionSnapshot
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.deepLiquidGlassSurface
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassCheckbox
import com.example.ui.liquidglass.GlassChip
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoMediumStyle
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

private enum class SwipeOutcome {
    KEEP,
    TRASH,
    VAULT
}

private data class SwipeDecisionEntry(
    val file: ScannedFile,
    val outcome: SwipeOutcome
)

/**
 * 3-Way Swipe-to-Clean Photo Studio:
 * - Category & Month filter bar (Smart Mix, All Photos, Screenshots, Blurry/Dark, Large, plus real Month chips)
 * - Stacked tactile card deck with spring physics:
 *   Left = Queue Trash • Right = Keep Safe • Up = Encrypt into AES-256-GCM Private Vault
 * - DataStore-persisted session resume (reviewed IDs, queued trash IDs, vaulted count) across app restarts
 * - Instant Undo stack, live MB queued HUD, and safe Review & Confirm Trash tray
 * - Zero-permission Android Photo Picker fallback when storage access is not granted
 */
@Composable
fun SwipeReviewScreen(
    allFiles: List<ScannedFile>,
    hindi: Boolean,
    aiModelReady: Boolean = false,
    hasVaultPinConfigured: Boolean = false,
    savedSession: SwipeSessionSnapshot = SwipeSessionSnapshot(),
    onSaveSession: (SwipeSessionSnapshot) -> Unit = {},
    onClearSession: () -> Unit = {},
    onMoveToPrivateVault: (ScannedFile) -> Unit = {},
    onOpenPrivateVaultSetup: () -> Unit = {},
    onClassifyPhoto: (ScannedFile) -> Unit = {},
    onPickPhotos: () -> Unit = {},
    onBack: () -> Unit,
    onCommitTrashQueue: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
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

    var activeFilter by rememberSaveable {
        mutableStateOf(
            SwipeDeckFilter.entries.find { it.name == savedSession.activeFilterName } ?: SwipeDeckFilter.SMART
        )
    }
    var selectedMonth by rememberSaveable { mutableStateOf(savedSession.selectedMonth) }
    var reviewedIds by remember { mutableStateOf(savedSession.reviewedIds) }
    var vaultedCount by remember { mutableIntStateOf(savedSession.vaultedCount) }
    var hydratedFromStore by remember { mutableStateOf(false) }

    val queuedForTrash = remember(allPhotoCandidates) {
        mutableStateListOf<ScannedFile>().apply {
            val lookup = allPhotoCandidates.associateBy { it.id }
            savedSession.queuedTrashIds.mapNotNullTo(this) { lookup[it] }
        }
    }

    // Hydrate once when DataStore emits non-empty persisted session after initial composition
    LaunchedEffect(savedSession) {
        if (!hydratedFromStore && savedSession.hasSavedProgress) {
            hydratedFromStore = true
            SwipeDeckFilter.entries.find { it.name == savedSession.activeFilterName }?.let { activeFilter = it }
            selectedMonth = savedSession.selectedMonth
            reviewedIds = reviewedIds + savedSession.reviewedIds
            vaultedCount = maxOf(vaultedCount, savedSession.vaultedCount)
            val lookup = allPhotoCandidates.associateBy { it.id }
            savedSession.queuedTrashIds.forEach { id ->
                val f = lookup[id]
                if (f != null && queuedForTrash.none { it.id == id }) {
                    queuedForTrash.add(f)
                }
            }
        }
    }

    val reviewDeck = remember(allPhotoCandidates, activeFilter, selectedMonth, reviewedIds) {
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
        categoryFiltered.filterNot { it.id in reviewedIds }.take(120)
    }

    val decisionHistory = remember { mutableStateListOf<SwipeDecisionEntry>() }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var showVaultSetupPrompt by remember { mutableStateOf(false) }

    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipe_offset_x"
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipe_offset_y"
    )

    fun persistProgress(
        nextFilter: SwipeDeckFilter = activeFilter,
        nextMonth: String? = selectedMonth,
        nextReviewed: Set<String> = reviewedIds,
        nextVaulted: Int = vaultedCount
    ) {
        onSaveSession(
            SwipeSessionSnapshot(
                activeFilterName = nextFilter.name,
                selectedMonth = nextMonth,
                reviewedIds = nextReviewed,
                queuedTrashIds = queuedForTrash.map { it.id }.toSet(),
                vaultedCount = nextVaulted
            )
        )
    }

    fun decide(outcome: SwipeOutcome) {
        val item = reviewDeck.firstOrNull() ?: return
        if (outcome == SwipeOutcome.VAULT) {
            if (!hasVaultPinConfigured) {
                dragOffsetX = 0f
                dragOffsetY = 0f
                showVaultSetupPrompt = true
                return
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onMoveToPrivateVault(item)
            vaultedCount += 1
        } else if (outcome == SwipeOutcome.TRASH && queuedForTrash.none { it.id == item.id }) {
            queuedForTrash.add(item)
        }
        val nextReviewed = reviewedIds + item.id
        reviewedIds = nextReviewed
        decisionHistory.add(SwipeDecisionEntry(item, outcome))
        dragOffsetX = 0f
        dragOffsetY = 0f
        persistProgress(nextReviewed = nextReviewed, nextVaulted = vaultedCount)
    }

    fun undoLast() {
        val last = decisionHistory.lastOrNull() ?: return
        if (last.outcome == SwipeOutcome.VAULT) {
            // Encrypted vault ingestion already shredded original; cannot blindly un-encrypt from swipe undo
            return
        }
        decisionHistory.removeAt(decisionHistory.lastIndex)
        val nextReviewed = reviewedIds - last.file.id
        reviewedIds = nextReviewed
        if (last.outcome == SwipeOutcome.TRASH) {
            queuedForTrash.removeAll { it.id == last.file.id }
        }
        dragOffsetX = 0f
        dragOffsetY = 0f
        persistProgress(nextReviewed = nextReviewed)
    }

    fun resetSessionProgress() {
        reviewedIds = emptySet()
        queuedForTrash.clear()
        decisionHistory.clear()
        vaultedCount = 0
        dragOffsetX = 0f
        dragOffsetY = 0f
        onClearSession()
    }

    val queuedBytes = queuedForTrash.sumOf { it.sizeBytes }
    val reviewedBytes = remember(allPhotoCandidates, reviewedIds) {
        allPhotoCandidates.filter { it.id in reviewedIds }.sumOf { it.sizeBytes }
    }
    val totalInCurrentFilter = (reviewDeck.size + reviewedIds.size).coerceAtLeast(1)
    val pillShape = RoundedCornerShape(100.dp)

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Contextual Header: Back + Photo triage + mono progress + Undo frosted pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "swipe_back_btn"
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Photo triage", "फ़ोटो ट्राइएज", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${reviewedIds.size} of $totalInCurrentFilter · ${FormatUtils.bilingual("Resume saved", "प्रगति सुरक्षित", hindi)}",
                            style = MonoMediumStyle,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .deepLiquidGlassSurface(shape = pillShape, elevated = false)
                        .clickable { undoLast() }
                        .padding(horizontal = 14.dp)
                        .testTag("swipe_undo_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo last swipe",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = FormatUtils.bilingual("Undo", "पूर्ववत", hindi),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Deck Category Filter Bar
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(SwipeDeckFilter.entries) { filter ->
                    GlassChip(
                        label = filter.label,
                        selected = activeFilter == filter,
                        onClick = {
                            activeFilter = filter
                            persistProgress(nextFilter = filter)
                        },
                        testTagName = "swipe_filter_${filter.name.lowercase()}"
                    )
                }
            }

            // Optional Month Filter Row
            if (availableMonths.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        GlassChip(
                            label = "All Months",
                            selected = selectedMonth == null,
                            icon = Icons.Rounded.CalendarMonth,
                            onClick = {
                                selectedMonth = null
                                persistProgress(nextMonth = null)
                            },
                            testTagName = "swipe_month_all"
                        )
                    }
                    items(availableMonths) { month ->
                        GlassChip(
                            label = month,
                            selected = selectedMonth == month,
                            onClick = {
                                val next = if (selectedMonth == month) null else month
                                selectedMonth = next
                                persistProgress(nextMonth = next)
                            },
                            testTagName = "swipe_month_${month.replace(" ", "_")}"
                        )
                    }
                }
            }

            // Progress & Queued Savings Frosted Pill (matching photo_swiper.html)
            if (reviewDeck.isNotEmpty() || queuedForTrash.isNotEmpty() || reviewedIds.isNotEmpty() || vaultedCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .deepLiquidGlassSurface(shape = pillShape, elevated = false)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("swipe_session_hud")
                ) {
                    Text(
                        text = "${FormatUtils.formatBytes(reviewedBytes)} ${FormatUtils.bilingual("reviewed", "समीक्षित", hindi)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${FormatUtils.formatBytes(queuedBytes)} ${FormatUtils.bilingual("queued", "कतारबद्ध", hindi)}",
                            style = MonoMediumStyle,
                            color = palette.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (reviewedIds.isNotEmpty() || queuedForTrash.isNotEmpty() || vaultedCount > 0) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = FormatUtils.bilingual("Start fresh", "नया सत्र", hindi),
                                tint = palette.textMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { resetSessionProgress() }
                                    .testTag("swipe_reset_session_btn")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (reviewDeck.isEmpty() && reviewedIds.isEmpty()) {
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
                                "Run a Smart Scan or pick photos directly with zero-permission Android Photo Picker to start swiping left to trash, up to Private Vault, or right to keep."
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
                                    persistProgress(nextFilter = SwipeDeckFilter.ALL, nextMonth = null)
                                }
                            },
                            testTagName = "swipe_empty_action_btn"
                        )
                    }
                }
            } else if (reviewDeck.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.success) {
                        Text(
                            text = FormatUtils.bilingual("Deck Complete!", "डेक पूरा हुआ!", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.success
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You triaged ${reviewedIds.size} photo(s), staged ${queuedForTrash.size} item(s) (${FormatUtils.formatBytes(queuedBytes)}) for Safe Trash, and encrypted $vaultedCount into your Private Vault.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassButton(
                            text = "Review Deck Again",
                            contentColor = palette.primary,
                            height = 48.dp,
                            onClick = { resetSessionProgress() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                val activePhoto = reviewDeck[0]
                val nextPhoto = reviewDeck.getOrNull(1)

                LaunchedEffect(activePhoto.id, activePhoto.aiLabel) {
                    if (activePhoto.aiLabel.isNullOrBlank()) {
                        onClassifyPhoto(activePhoto)
                    }
                }

                val isSwipingUp = animatedOffsetY < -30f && abs(animatedOffsetY) > abs(animatedOffsetX)
                val isSwipingRight = !isSwipingUp && animatedOffsetX > 20f
                val isSwipingLeft = !isSwipingUp && animatedOffsetX < -20f
                val stampAlpha = when {
                    isSwipingUp -> (abs(animatedOffsetY) / 160f).coerceIn(0f, 1f)
                    else -> (abs(animatedOffsetX) / 200f).coerceIn(0f, 1f)
                }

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
                            cornerRadius = 24.dp,
                            contentPadding = 8.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = 10.dp)
                                .scale(peekScale)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp)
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
                        }
                    }

                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        elevated = true,
                        accentBorder = when {
                            isSwipingUp -> palette.primary
                            isSwipingRight -> palette.success
                            isSwipingLeft -> palette.danger
                            else -> null
                        },
                        contentPadding = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset {
                                IntOffset(
                                    x = animatedOffsetX.roundToInt(),
                                    y = animatedOffsetY.coerceAtMost(36f).roundToInt()
                                )
                            }
                            .rotate((animatedOffsetX / 28f).coerceIn(-14f, 14f))
                            .pointerInput(activePhoto.id, hasVaultPinConfigured) {
                                detectDragGestures(
                                    onDrag = { _, dragAmount ->
                                        dragOffsetX += dragAmount.x
                                        dragOffsetY += dragAmount.y
                                    },
                                    onDragEnd = {
                                        when {
                                            dragOffsetY < -145f && abs(dragOffsetY) > abs(dragOffsetX) -> decide(SwipeOutcome.VAULT)
                                            dragOffsetX > 165f -> decide(SwipeOutcome.KEEP)
                                            dragOffsetX < -165f -> decide(SwipeOutcome.TRASH)
                                            else -> {
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                    }
                                )
                            }
                            .testTag("swipe_active_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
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

                            // Top-right Quality / AI Classification Frosted Pill
                            val qualityPillText = when {
                                !activePhoto.aiLabel.isNullOrBlank() -> activePhoto.aiLabel
                                activePhoto.isBlurryCandidate -> "Blurry candidate"
                                activePhoto.isDarkOrOverexposed -> "Low light"
                                activePhoto.isScreenshot -> "Screenshot"
                                else -> "Sharp"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                                    .clip(pillShape)
                                    .background(Color(0xFF0C0E16).copy(alpha = 0.80f))
                                    .border(1.dp, palette.dividerColor, pillShape)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                    .testTag("swipe_ai_classification_badge")
                            ) {
                                if (activePhoto.aiLabel.isNullOrBlank() && aiModelReady) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(11.dp),
                                        strokeWidth = 1.6.dp,
                                        color = palette.primary
                                    )
                                }
                                Text(
                                    text = qualityPillText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE1E2ED),
                                    maxLines = 1
                                )
                            }

                            // Swipe Direction Stamps
                            if (isSwipingUp) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.primaryContainer.copy(alpha = 0.90f * stampAlpha))
                                        .border(2.dp, Color.White, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Text("PRIVATE VAULT", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }
                            } else if (isSwipingRight) {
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
                                        .align(Alignment.TopStart)
                                        .padding(16.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.danger.copy(alpha = 0.88f * stampAlpha))
                                        .border(2.dp, Color.White, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("TRASH", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            // Bottom Overlaid Frosted Metadata Pill (matching photo_swiper.html)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(12.dp)
                                    .deepLiquidGlassSurface(shape = RoundedCornerShape(20.dp), elevated = true)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activePhoto.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(FormatUtils.formatBytes(activePhoto.sizeBytes))
                                            append(" · ")
                                            append(activePhoto.folderLabel)
                                        },
                                        style = MonoMediumStyle,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3-Way Frosted Glass Action Dock: Left = Trash, Up = Vault, Right = Keep (matching photo_swiper.html)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PhotoTriageDockButton(
                        icon = Icons.Outlined.DeleteOutline,
                        iconTint = palette.danger,
                        label = FormatUtils.bilingual("Trash", "ट्रैश", hindi),
                        hint = FormatUtils.bilingual("Swipe left", "बाएं स्वाइप", hindi),
                        elevated = true,
                        onClick = { decide(SwipeOutcome.TRASH) },
                        testTagName = "swipe_trash_btn",
                        modifier = Modifier.weight(1f)
                    )
                    PhotoTriageDockButton(
                        icon = Icons.Outlined.Lock,
                        iconTint = palette.primary,
                        label = FormatUtils.bilingual("Vault", "वॉल्ट", hindi),
                        hint = FormatUtils.bilingual("Swipe up", "ऊपर स्वाइप", hindi),
                        elevated = false,
                        onClick = { decide(SwipeOutcome.VAULT) },
                        testTagName = "swipe_vault_btn",
                        modifier = Modifier.weight(1f)
                    )
                    PhotoTriageDockButton(
                        icon = Icons.Outlined.CheckCircle,
                        iconTint = palette.success,
                        label = FormatUtils.bilingual("Keep", "रखें", hindi),
                        hint = FormatUtils.bilingual("Swipe right", "दाएं स्वाइप", hindi),
                        elevated = true,
                        onClick = { decide(SwipeOutcome.KEEP) },
                        testTagName = "swipe_keep_btn",
                        modifier = Modifier.weight(1f)
                    )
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

    if (showVaultSetupPrompt) {
        GlassDialog(
            onDismissRequest = { showVaultSetupPrompt = false },
            title = FormatUtils.bilingual("Set Up Private Vault First", "पहले प्राइवेट वॉल्ट सेट करें", hindi),
            description = FormatUtils.bilingual(
                "Create a Primary Vault PIN to encrypt photos directly into your AES-256-GCM Private Vault on Swipe-Up. Your current photo stays right here.",
                "स्वाइप-अप पर फ़ोटो को AES-256-GCM प्राइवेट वॉल्ट में सुरक्षित करने के लिए पहले प्राइमरी पिन बनाएं। आपकी वर्तमान फ़ोटो सुरक्षित रहेगी।",
                hindi
            ),
            icon = Icons.Rounded.Lock,
            iconTint = palette.secondary,
            actions = {
                GlassDialogAction(
                    text = FormatUtils.bilingual("Cancel", "रद्द करें", hindi),
                    onClick = { showVaultSetupPrompt = false }
                )
                GlassDialogAction(
                    text = FormatUtils.bilingual("Open Vault Setup", "वॉल्ट सेटअप खोलें", hindi),
                    variant = GlassDialogActionVariant.SOLID,
                    onClick = {
                        showVaultSetupPrompt = false
                        onOpenPrivateVaultSetup()
                    },
                    testTagName = "swipe_setup_vault_confirm_btn"
                )
            }
        )
    }

    // Safe Batch Review Confirmation Dialog before moving to Trash Vault
    if (showReviewSheet && queuedForTrash.isNotEmpty()) {
        val reviewBytes = queuedForTrash.sumOf { it.sizeBytes }
        GlassDialog(
            onDismissRequest = { showReviewSheet = false },
            title = "Review ${queuedForTrash.size} Staged Photo(s)",
            alert = true,
            content = {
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
                                    .clickable {
                                        queuedForTrash.removeAll { it.id == item.id }
                                        persistProgress()
                                    }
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
                                GlassCheckbox(
                                    checked = true,
                                    onCheckedChange = { checked ->
                                        if (!checked) {
                                            queuedForTrash.removeAll { it.id == item.id }
                                            persistProgress()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            },
            actions = {
                GlassDialogAction(
                    text = "Keep Swiping",
                    onClick = { showReviewSheet = false }
                )
                GlassDialogAction(
                    text = "Trash (${FormatUtils.formatBytes(reviewBytes)})",
                    variant = GlassDialogActionVariant.DESTRUCTIVE,
                    onClick = {
                        val idsToClean = queuedForTrash.map { it.id }.toSet()
                        showReviewSheet = false
                        queuedForTrash.clear()
                        persistProgress()
                        onCommitTrashQueue(idsToClean)
                    },
                    testTagName = "swipe_confirm_review_clean_btn"
                )
            }
        )
    }
}

@Composable
private fun PhotoTriageDockButton(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    hint: String,
    elevated: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .deepLiquidGlassSurface(shape = shape, elevated = elevated)
            .clip(shape)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag(testTagName)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

