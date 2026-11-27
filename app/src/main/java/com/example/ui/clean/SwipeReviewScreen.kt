package com.example.ui.clean

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import kotlin.math.roundToInt

/**
 * Interactive Tinder-style Swipe-to-Clean Media Triage screen.
 * Swipe Right (or tap Keep) to keep photo safe; Swipe Left (or tap Trash) to queue for Safe Trash.
 */
@Composable
fun SwipeReviewScreen(
    allFiles: List<ScannedFile>,
    hindi: Boolean,
    aiModelReady: Boolean = false,
    onClassifyPhoto: (ScannedFile) -> Unit = {},
    onBack: () -> Unit,
    onCommitTrashQueue: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current

    val reviewDeck = remember(allFiles) {
        allFiles
            .filter {
                it.category == FileCategory.IMAGES &&
                    it.canDeleteDirectly &&
                    (it.isScreenshot || it.isBlurryCandidate || it.isDarkOrOverexposed || it.messengerApp != null || it.sizeBytes > 1_000_000L)
            }
            .sortedByDescending {
                (if (it.isBlurryCandidate) 3 else 0) +
                    (if (it.isDarkOrOverexposed) 2 else 0) +
                    (if (it.isScreenshot) 1 else 0)
            }
            .take(60)
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    val queuedForTrash = remember { mutableStateListOf<ScannedFile>() }
    val decisionHistory = remember { mutableStateListOf<Boolean>() } // true = trashed, false = kept
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    val animatedOffset by animateFloatAsState(targetValue = dragOffsetX, label = "swipe_offset")

    fun decide(trash: Boolean) {
        if (currentIndex >= reviewDeck.size) return
        val item = reviewDeck[currentIndex]
        if (trash) queuedForTrash.add(item)
        decisionHistory.add(trash)
        currentIndex++
        dragOffsetX = 0f
    }

    fun undoLast() {
        if (currentIndex <= 0 || decisionHistory.isEmpty()) return
        val wasTrashed = decisionHistory.removeAt(decisionHistory.lastIndex)
        currentIndex--
        if (wasTrashed && queuedForTrash.isNotEmpty()) {
            queuedForTrash.removeAt(queuedForTrash.lastIndex)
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
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    testTagName = "swipe_back_btn"
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = FormatUtils.bilingual("Swipe-to-Clean Triage", "स्वाइप-टू-क्लीन समीक्षा", hindi),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Swipe Left = Queue Trash • Swipe Right = Keep Safe",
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

            Spacer(modifier = Modifier.height(14.dp))

            if (reviewDeck.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LiquidGlassCard(cornerRadius = 24.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.Swipe, tint = palette.primary, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("No Photos Queued for Triage", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Grant Full Device Storage Access and run Smart Scan so Swipe-to-Clean can load your screenshots, blurry shots, dark pocket shots, and large photos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            } else if (currentIndex >= reviewDeck.size) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.success) {
                        Text("Deck Reviewed!", style = MaterialTheme.typography.headlineMedium, color = palette.success)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You reviewed all ${reviewDeck.size} photos and queued ${queuedForTrash.size} item(s) (${FormatUtils.formatBytes(queuedBytes)}) for cleanup.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }
            } else {
                val activePhoto = reviewDeck[currentIndex]
                LaunchedEffect(activePhoto.id, activePhoto.aiLabel) {
                    if (activePhoto.aiLabel.isNullOrBlank()) {
                        onClassifyPhoto(activePhoto)
                    }
                }
                val stampAlpha = (kotlin.math.abs(animatedOffset) / 220f).coerceIn(0f, 1f)
                val isSwipingRight = animatedOffset > 20f
                val isSwipingLeft = animatedOffset < -20f

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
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
                                            dragOffsetX > 180f -> decide(trash = false)
                                            dragOffsetX < -180f -> decide(trash = true)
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
                                .height(310.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(palette.glassElevated)
                        ) {
                            val context = LocalContext.current
                            AsyncImage(
                                model = remember(activePhoto.uri) {
                                    ImageRequest.Builder(context)
                                        .data(activePhoto.uri)
                                        .size(800, 800) // Downsample to prevent OOM on 4K photos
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
                                        .background(palette.success.copy(alpha = 0.85f * stampAlpha))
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
                                        .background(palette.danger.copy(alpha = 0.85f * stampAlpha))
                                        .border(2.dp, Color.White, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("TRASH", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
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
                                text = "${currentIndex + 1} / ${reviewDeck.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primary
                            )
                        }
                        Text(
                            text = "${FormatUtils.formatBytes(activePhoto.sizeBytes)} • ${activePhoto.folderLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.secondary.copy(alpha = 0.14f))
                                .border(1.dp, palette.secondary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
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
                                    text = if (aiModelReady) "TFLite MobileNet V1 classifying..." else "Analyzing photo on-device...",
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
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activePhoto.reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.warning,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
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
                        Text("Keep Safe", color = palette.success, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (queuedForTrash.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                GlassCTA(
                    text = "Clean ${queuedForTrash.size} Queued (${FormatUtils.formatBytes(queuedBytes)})",
                    icon = Icons.Rounded.DeleteOutline,
                    isDanger = true,
                    onClick = { onCommitTrashQueue(queuedForTrash.map { it.id }.toSet()) },
                    testTagName = "swipe_commit_queue_btn"
                )
            }
        }
    }
}
