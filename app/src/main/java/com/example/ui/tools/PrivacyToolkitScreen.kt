package com.example.ui.tools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ExifMetadataSummary
import com.example.domain.model.FileCategory
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.domain.model.SensitiveDocCandidate
import com.example.domain.model.VcfAnalysisResult
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassStatusChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassCheckbox
import com.example.ui.liquidglass.GlassChip
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

import android.app.Activity
import android.view.WindowManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import com.example.domain.model.IcsAnalysisResult
import com.example.domain.model.OfflineMapArchiveState

private enum class PrivacyToolkitTab(val label: String) {
    SMART_DOCS("IDs & OTPs"),
    EXIF_SCRUBBER("EXIF Privacy"),
    FILE_SHREDDER("Overwrite"),
    CONTACTS_VCF("Contacts & .ics")
}

/**
 * Unified 100% Offline Privacy & Security Toolkit Screen:
 * 1. Smart Sensitive Docs / IDs / Financial / OTP Screenshots detector
 * 2. Lossless JPEG EXIF / GPS Privacy Scrubber
 * 3. 2-Pass File Overwrite (Best-Effort — honest flash storage limits per P0-5)
 * 4. Zero-Permission Contacts (.vcf) & Calendar (.ics) Deduplicator via Android SAF (NEW-26)
 * Protected by FLAG_SECURE when enabled (NEW-17).
 */
@Composable
fun PrivacyToolkitScreen(
    sensitiveDocs: List<SensitiveDocCandidate>,
    allFiles: List<ScannedFile>,
    exifSummaries: Map<String, ExifMetadataSummary>,
    offlineMapState: OfflineMapArchiveState = OfflineMapArchiveState(),
    vcfAnalysis: VcfAnalysisResult?,
    icsAnalysis: IcsAnalysisResult?,
    shreddingBusy: Boolean,
    flagSecureEnabled: Boolean,
    hindi: Boolean,
    onBack: () -> Unit,
    onProtectDocRule: (ScannedFile) -> Unit,
    onMoveDocToPrivateVault: (ScannedFile) -> Unit,
    onCleanOtpOrReceipts: (Set<String>) -> Unit,
    onInspectJpegExif: (List<ScannedFile>) -> Unit,
    onScrubExif: (ScannedFile, Boolean) -> Unit,
    onImportOfflineMapArchive: () -> Unit = {},
    onShredFiles: (Set<String>) -> Unit,
    onImportVcf: () -> Unit,
    onExportCleanedVcf: () -> Unit,
    onImportIcs: () -> Unit,
    onExportCleanedIcs: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalGlassPalette.current
    // FLAG_SECURE is managed centrally by MainActivity based on user's Privacy Center preference.
    var activeTab by remember { mutableStateOf(PrivacyToolkitTab.SMART_DOCS) }
    var shredSelection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showShredConfirm by remember { mutableStateOf(false) }

    val jpegPhotos = remember(allFiles) {
        allFiles.filter {
            it.category == FileCategory.IMAGES &&
                it.extension in setOf("jpg", "jpeg") &&
                it.absolutePath != null
        }.take(25)
    }

    val shredCandidates = remember(allFiles) {
        allFiles.filter {
            it.absolutePath != null && it.riskLevel != RiskLevel.PROTECTED
        }.sortedByDescending { it.sizeBytes }.take(35)
    }

    LaunchedEffect(activeTab, jpegPhotos) {
        if (activeTab == PrivacyToolkitTab.EXIF_SCRUBBER && jpegPhotos.isNotEmpty()) {
            onInspectJpegExif(jpegPhotos)
        }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "privacy_toolkit_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Privacy & Security Lab", "प्राइवेसी और सुरक्षा लैब", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "100% offline • Zero cloud uploads • Zero contacts permission",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.success
                        )
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    PrivacyToolkitTab.entries.forEach { tab ->
                        GlassChip(
                            label = tab.label,
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            testTagName = "privacy_tab_${tab.name.lowercase()}"
                        )
                    }
                }
            }

            when (activeTab) {
                PrivacyToolkitTab.SMART_DOCS -> {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.primary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.Badge, tint = palette.primary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Sensitive IDs, Financial & OTP Detector", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "${sensitiveDocs.size} classified locally — protect IDs/bank files or clean temporary OTP screenshots.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            val cleanableOtpIds = sensitiveDocs.filter { !it.recommendedProtect && it.file.canDeleteDirectly }.map { it.file.id }.toSet()
                            if (cleanableOtpIds.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                GlassCTA(
                                    text = "Clean ${cleanableOtpIds.size} OTP / Receipt Item(s)",
                                    icon = Icons.Rounded.GppGood,
                                    onClick = { onCleanOtpOrReceipts(cleanableOtpIds) },
                                    testTagName = "clean_otp_receipts_btn"
                                )
                            }
                        }
                    }

                    if (sensitiveDocs.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text(
                                    text = "No ID cards, financial documents, receipts, or OTP screenshots matched yet. Run AI Smart Scan first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    } else {
                        items(sensitiveDocs, key = { it.file.id }) { item ->
                            LiquidGlassCard(
                                cornerRadius = 20.dp,
                                contentPadding = 14.dp,
                                accentBorder = if (item.recommendedProtect) palette.success else palette.warning
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.file.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.kind.label} • ${FormatUtils.formatBytes(item.file.sizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.recommendedProtect) palette.success else palette.warning
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(item.detectedHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    GlassButton(
                                        text = "Whitelist",
                                        icon = Icons.Rounded.Shield,
                                        material = GlassMaterial.TINTED,
                                        tintColor = palette.success,
                                        contentColor = palette.success,
                                        height = 44.dp,
                                        onClick = { onProtectDocRule(item.file) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassButton(
                                        text = "Lock Vault",
                                        icon = Icons.Rounded.Lock,
                                        contentColor = palette.primary,
                                        height = 44.dp,
                                        onClick = { onMoveDocToPrivateVault(item.file) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                PrivacyToolkitTab.EXIF_SCRUBBER -> {
                    item {
                        OfflineOsmExifMapCard(
                            photos = jpegPhotos,
                            exifSummaries = exifSummaries,
                            offlineMapState = offlineMapState,
                            onImportOfflineArchive = onImportOfflineMapArchive,
                            onScrubExif = onScrubExif
                        )
                    }

                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.secondary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.LocationOff, tint = palette.secondary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Lossless EXIF & GPS Privacy Scrubber", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Strips hidden GPS coordinates, phone model & timestamps directly from JPEG headers with ZERO pixel quality loss.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }
                    }

                    if (jpegPhotos.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text(
                                    text = "No accessible JPEG photos found yet. Grant storage access and run a Smart Scan to inspect EXIF/GPS metadata.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    } else {
                        items(jpegPhotos, key = { "exif_${it.id}" }) { photo ->
                            val exif = exifSummaries[photo.id]
                            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                                Text(photo.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = when {
                                        exif == null -> "Inspecting JPEG segments..."
                                        exif.hasGps && exif.latitude != null && exif.longitude != null ->
                                            "GPS: ${formatLatLng(exif.latitude, exif.longitude)} (${exif.exifBytesEstimate} B)"
                                        exif.hasGps -> "GPS Location + EXIF detected (${exif.exifBytesEstimate} B)"
                                        exif.hasExif -> {
                                            val cam = exif.cameraModel?.let { " • $it" }.orEmpty()
                                            "Camera/EXIF metadata detected (${exif.exifBytesEstimate} B)$cam"
                                        }
                                        else -> "Clean — no EXIF or GPS metadata present"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        exif?.hasGps == true -> palette.danger
                                        exif?.hasExif == true -> palette.warning
                                        else -> palette.success
                                    }
                                )
                                if (exif?.hasExif == true) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        GlassButton(
                                            text = "Save Clean Copy",
                                            contentColor = palette.primary,
                                            height = 44.dp,
                                            onClick = { onScrubExif(photo, false) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassButton(
                                            text = "Scrub In-Place",
                                            material = GlassMaterial.TINTED,
                                            tintColor = palette.warning,
                                            contentColor = palette.warning,
                                            height = 44.dp,
                                            onClick = { onScrubExif(photo, true) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PrivacyToolkitTab.FILE_SHREDDER -> {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.danger) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.DeleteForever, tint = palette.danger, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("2-Pass File Overwrite (Best-Effort)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Best-effort overwrite. Flash storage may retain residual traces until TRIM completes. No guarantee against forensic recovery.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            if (shreddingBusy) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.danger)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Overwriting & removing...", color = palette.danger)
                                }
                            } else {
                                GlassCTA(
                                    text = if (shredSelection.isEmpty()) "Select Files Below to Overwrite"
                                    else "Overwrite & Delete ${shredSelection.size} File(s)",
                                    icon = Icons.Rounded.DeleteForever,
                                    isDanger = true,
                                    enabled = shredSelection.isNotEmpty(),
                                    onClick = { showShredConfirm = true },
                                    testTagName = "shred_execute_btn"
                                )
                            }
                        }
                    }

                    if (shredCandidates.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text(
                                    text = "No accessible non-protected files scanned yet. Run a Smart Scan first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    } else {
                        items(shredCandidates, key = { "shred_${it.id}" }) { file ->
                            val checked = file.id in shredSelection
                            LiquidGlassCard(
                                cornerRadius = 18.dp,
                                contentPadding = 12.dp,
                                onClick = {
                                    shredSelection = if (checked) shredSelection - file.id else shredSelection + file.id
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GlassCheckbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            shredSelection = if (checked) shredSelection - file.id else shredSelection + file.id
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${FormatUtils.formatBytes(file.sizeBytes)} • ${file.folderLabel}", style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    GlassStatusChip(riskLevel = file.riskLevel)
                                }
                            }
                        }
                    }
                }

                PrivacyToolkitTab.CONTACTS_VCF -> {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, elevated = true, accentBorder = palette.success) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.Contacts, tint = palette.success, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Zero-Permission Contacts Cleaner (.vcf)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Export a .vcf file from your Contacts app and open it here to merge duplicate phone numbers, duplicate names & empty contacts — requires ZERO Contacts permission!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            GlassCTA(
                                text = "Import .vcf Contacts File",
                                icon = Icons.Rounded.UploadFile,
                                onClick = onImportVcf,
                                testTagName = "vcf_import_btn"
                            )

                            if (vcfAnalysis != null && vcfAnalysis.totalContacts > 0) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Analysed: ${vcfAnalysis.sourceLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("• Total contacts scanned: ${vcfAnalysis.totalContacts}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                Text("• Duplicate phone numbers removed: ${vcfAnalysis.duplicateNumberCount}", style = MaterialTheme.typography.bodySmall, color = palette.warning)
                                Text("• Duplicate names removed: ${vcfAnalysis.duplicateNameCount}", style = MaterialTheme.typography.bodySmall, color = palette.warning)
                                Text("• Empty contacts removed: ${vcfAnalysis.emptyContactCount}", style = MaterialTheme.typography.bodySmall, color = palette.danger)
                                Text("• Clean unique contacts ready: ${vcfAnalysis.uniqueMergedCount}", style = MaterialTheme.typography.titleSmall, color = palette.success)
                                Spacer(modifier = Modifier.height(12.dp))
                                GlassButton(
                                    text = "Export Cleaned Contacts (.vcf)",
                                    icon = Icons.Rounded.Download,
                                    material = GlassMaterial.TINTED,
                                    tintColor = palette.success,
                                    contentColor = palette.success,
                                    height = 48.dp,
                                    onClick = onExportCleanedVcf,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "vcf_export_btn"
                                )
                            }
                        }
                    }

                    // NEW-26: Zero-Permission Calendar (.ics) Duplicate Event Cleaner via SAF
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.primary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.UploadFile, tint = palette.primary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Zero-Permission Calendar Cleaner (.ics)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Import an exported .ics calendar file via SAF to remove duplicate events — requires ZERO Calendar permission.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            GlassButton(
                                text = "Import Calendar (.ics)",
                                icon = Icons.Rounded.UploadFile,
                                contentColor = palette.primary,
                                height = 46.dp,
                                onClick = onImportIcs,
                                modifier = Modifier.fillMaxWidth(),
                                testTagName = "ics_import_btn"
                            )
                            if (icsAnalysis != null && icsAnalysis.totalEvents > 0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Analysed: ${icsAnalysis.sourceLabel}", style = MaterialTheme.typography.titleSmall, color = palette.primary)
                                Text("• Total events: ${icsAnalysis.totalEvents} • Duplicate events removed: ${icsAnalysis.duplicateEventCount} • Unique kept: ${icsAnalysis.uniqueEventCount}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassButton(
                                    text = "Export Cleaned Calendar (.ics)",
                                    icon = Icons.Rounded.Download,
                                    material = GlassMaterial.TINTED,
                                    tintColor = palette.success,
                                    contentColor = palette.success,
                                    height = 48.dp,
                                    onClick = onExportCleanedIcs,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "ics_export_btn"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShredConfirm) {
        GlassDialog(
            onDismissRequest = { showShredConfirm = false },
            title = "Overwrite & Delete ${shredSelection.size} File(s)?",
            description = "Best-effort 2-pass overwrite bypasses Trash Vault and permanently deletes these files. Flash storage wear-leveling may retain residual traces until TRIM completes — no guarantee against forensic recovery.",
            icon = Icons.Rounded.DeleteForever,
            iconTint = palette.danger,
            alert = true,
            actions = {
                GlassDialogAction(
                    text = "Cancel",
                    onClick = { showShredConfirm = false }
                )
                GlassDialogAction(
                    text = "Overwrite & Delete",
                    variant = GlassDialogActionVariant.DESTRUCTIVE,
                    onClick = {
                        val ids = shredSelection
                        shredSelection = emptySet()
                        showShredConfirm = false
                        onShredFiles(ids)
                    }
                )
            }
        )
    }
}
