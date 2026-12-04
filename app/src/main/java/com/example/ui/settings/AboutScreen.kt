package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette

private data class OpenSourceNotice(
    val library: String,
    val license: String,
    val purpose: String
)

private val OPEN_SOURCE_NOTICES = listOf(
    OpenSourceNotice("Kotlin & Kotlinx Coroutines", "Apache License 2.0", "Language runtime & structured background concurrency"),
    OpenSourceNotice("Jetpack Compose & Material 3", "Apache License 2.0", "Declarative UI toolkit & adaptive Material 3 components"),
    OpenSourceNotice("AndroidX Room, DataStore & WorkManager", "Apache License 2.0", "Local SQLite metadata history, typed preferences & scheduled tasks"),
    OpenSourceNotice("AndroidX ExifInterface & Biometric", "Apache License 2.0", "Local EXIF GPS inspection/scrubbing & hardware-backed biometric lock"),
    OpenSourceNotice("Coil (Coroutine Image Loader)", "Apache License 2.0", "Memory-safe downsampled local photo & video thumbnail loading"),
    OpenSourceNotice("TensorFlow Lite Runtime (MobileNet V1)", "Apache License 2.0", "100% on-device photo classification with zero cloud upload"),
    OpenSourceNotice("OSMDroid", "Apache License 2.0", "100% offline EXIF GPS map rendering & local tile archive support")
)

/**
 * Dedicated "About AI Cleaner" Screen (Master Spec §6.24 & §20).
 * Keeps the public app title strictly "AI Cleaner" and displays creator credit separately as
 * "Developed by Shahanur" alongside the approved developer note, promise, and open-source notices.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    onOpenCleaningHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var showLicensesDialog by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "about_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "About Ai Cleaner",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Offline-only • Free • Ad-free",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
            }

            // Hero Editorial Identity Card (Clean Liquid Glass Emblem — no decorative wireframe orbs)
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_identity_card")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_logo_art),
                            contentDescription = "Ai Cleaner app icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(86.dp)
                                .shadow(
                                    elevation = 14.dp,
                                    shape = RoundedCornerShape(24.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.55f),
                                    spotColor = Color.Black.copy(alpha = 0.65f)
                                )
                                .clip(RoundedCornerShape(24.dp))
                                .border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.45f),
                                            Color.White.copy(alpha = 0.10f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                )
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Ai Cleaner",
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Developed by Shahanur",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = com.example.utils.HonestMotivationFormatter.TAGLINE_EN,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("about_transparent_tagline")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Section 1: About Ai Cleaner
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(
                            icon = Icons.Rounded.Info,
                            tint = palette.primary,
                            containerSize = 38.dp,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "About Ai Cleaner",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Ai Cleaner is built around a simple idea: your phone should feel easier to understand, manage and maintain — without confusing tools, intrusive advertisements or unnecessary subscriptions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }

            // Section 2: A note from the developer (Exact Approved Copy)
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_developer_note_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(
                            icon = Icons.Rounded.FavoriteBorder,
                            tint = palette.secondary,
                            containerSize = 38.dp,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "A note from the developer",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Shahanur",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "“Hello, I’m Shahanur, the developer behind Ai Cleaner. I wanted to create a cleaner and more thoughtful Android utility — one that gives people clear information about their storage, helps them manage files responsibly and respects their privacy. My goal is to make useful technology accessible to everyone, without advertisements or paid feature restrictions. Ai Cleaner is built with a focus on simplicity, transparency and user control. Thank you for being part of this journey.”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }

            // Section 3: Our promise (Exact Approved Copy)
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(
                            icon = Icons.Rounded.VerifiedUser,
                            tint = palette.success,
                            containerSize = 38.dp,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Our promise",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Ai Cleaner aims to explain what it finds, ask before destructive actions and be honest about what Android allows it to do. Your trust matters more than a flashy cleaning number.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }

            // Section 4: Transparency & Open-Source Links
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Transparency & Licenses",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onOpenPrivacyCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_privacy_center_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GppGood,
                            contentDescription = null,
                            tint = palette.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Privacy & Permission Centre", color = palette.textPrimary)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { showLicensesDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_oss_notices_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = palette.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open-Source Notices", color = palette.textPrimary)
                    }
                }
            }
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = {
                Text(
                    text = "Open-Source Notices",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OPEN_SOURCE_NOTICES.forEachIndexed { idx, notice ->
                        Column {
                            Text(
                                text = notice.library,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${notice.license} • ${notice.purpose}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                        if (idx < OPEN_SOURCE_NOTICES.lastIndex) {
                            HorizontalDivider(color = palette.glassBorder.copy(alpha = 0.45f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLicensesDialog = false },
                    modifier = Modifier.testTag("about_oss_close_btn")
                ) {
                    Text("Close")
                }
            }
        )
    }
}
