package com.example.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.AiCoreState
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val coreState: AiCoreState,
    val bullets: List<Pair<String, String>>
)

/**
 * Master Spec §6.2 — Refined 3-Page Editorial Onboarding:
 * Page 1: Understand Your Storage
 * Page 2: Review Before Deleting
 * Page 3: Core Analysis Stays On-Device
 *
 * Includes Skip & Continue controls and never implies permissions are already granted.
 */
@Composable
fun OnboardingScreen(
    onGrantFolderAndStart: () -> Unit,
    onRunFirstScan: () -> Unit,
    onSkipToHome: () -> Unit = onRunFirstScan
) {
    val palette = LocalGlassPalette.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 })

    val slides = listOf(
        OnboardingSlide(
            eyebrow = "STEP 1 OF 3 • SEE EVERY FILE BEFORE IT'S GONE",
            title = "Understand Your Storage",
            subtitle = "See every file before it's gone — backed by real Android APIs, with zero ads or subscriptions.",
            icon = Icons.Rounded.Storage,
            coreState = AiCoreState.IDLE,
            bullets = listOf(
                "Real storage telemetry" to "Every storage total and category count comes from real Android StatFs and accessible files.",
                "Free and ad-free forever" to "No VIP paywalls, no accounts, and no fake RAM boosters or battery repair claims.",
                "Calm editorial workspace" to "Organize large videos, downloads, archives, and duplicates at your own pace."
            )
        ),
        OnboardingSlide(
            eyebrow = "STEP 2 OF 3 • CONSENT BEFORE DELETION",
            title = "Review Before Deleting",
            subtitle = "See every file before it's gone. Every finding explains why it was flagged — personal media is never auto-deleted.",
            icon = Icons.Rounded.VerifiedUser,
            coreState = AiCoreState.FOUND,
            bullets = listOf(
                "Safe, Review & Protected tiers" to "Clear risk badges separate temporary clutter from personal media.",
                "Safe Trash Vault undo" to "Reversible cleanup keeps removed files recoverable until your chosen retention expires.",
                "Truthful cleanup reports" to "Verified deleted bytes and measured free-space change are reported separately."
            )
        ),
        OnboardingSlide(
            eyebrow = "STEP 3 OF 3 • 100% LOCAL & OFFLINE",
            title = "Core Analysis Stays On-Device",
            subtitle = "AI Cleaner declares zero INTERNET permission. Permissions are optional and only requested when you choose.",
            icon = Icons.Rounded.GppGood,
            coreState = AiCoreState.COMPLETE,
            bullets = listOf(
                "Zero network transmission" to "Duplicate hashing, on-device TensorFlow Lite tagging, and EXIF maps run offline.",
                "All Files Access or SAF" to "Grant All Files Access for deep junk, empty-folder & leftover sweeps, or stay in scoped SAF mode.",
                "No permissions assumed" to "Start exploring Home right now and grant storage access only when ready."
            )
        )
    )

    LiquidGlassBackground {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                // Top Brand & Skip Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(palette.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AI Cleaner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                    TextButton(
                        onClick = onSkipToHome,
                        modifier = Modifier.testTag("onboarding_skip_btn")
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textMuted
                        )
                    }
                }

                // 3-Page Editorial Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { pageIndex ->
                    val slide = slides[pageIndex]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp)
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    (if (pageIndex == 2) palette.success else palette.primary)
                                        .copy(alpha = if (palette.isDark) 0.16f else 0.11f)
                                )
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = slide.title,
                                tint = if (pageIndex == 2) palette.success else palette.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = slide.eyebrow,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = slide.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        LiquidGlassCard(
                            cornerRadius = 16.dp,
                            elevated = false,
                            accentBorder = null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            slide.bullets.forEachIndexed { idx, (head, desc) ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Glass3DIcon(
                                        icon = when (idx) {
                                            0 -> slide.icon
                                            1 -> Icons.Rounded.Lock
                                            else -> Icons.Rounded.CheckCircle
                                        },
                                        tint = when (idx) {
                                            0 -> palette.primary
                                            1 -> palette.secondary
                                            else -> palette.success
                                        },
                                        contentDescription = null,
                                        containerSize = 38.dp,
                                        iconSize = 18.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = head,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                                if (idx < slide.bullets.lastIndex) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }
                        }
                    }
                }

                // Editorial Pill Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    repeat(3) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (active) 26.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) palette.primary else palette.glassBorder.copy(alpha = 0.7f)
                                )
                        )
                    }
                }

                // Bottom Action Area
                if (pagerState.currentPage < 2) {
                    GlassCTA(
                        text = "Continue",
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        },
                        testTagName = "onboarding_continue_btn",
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    GlassCTA(
                        text = "Continue to Home (No Permissions Required)",
                        icon = Icons.Rounded.Home,
                        onClick = onSkipToHome,
                        testTagName = "onboarding_continue_home_btn",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val supportsAllFiles = com.example.utils.PermissionHelper.supportsAllFilesAccess()
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (supportsAllFiles) {
                            OutlinedButton(
                                onClick = onGrantFolderAndStart,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("onboarding_grant_all_files")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storage,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("All Files Access", color = palette.primary)
                            }
                        }
                        OutlinedButton(
                            onClick = onRunFirstScan,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_grant_folder")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (supportsAllFiles) "Pick Folder (SAF)" else "Pick Folder (SAF • Android 7–10)",
                                color = palette.secondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
