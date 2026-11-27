package com.example.ui.security

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ApkSignatureReport
import com.example.domain.model.AppTrackerReport
import com.example.domain.model.SuspiciousPayloadFinding
import com.example.security.OfflinePrivacyAnalyzers
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private enum class ThreatLabTab(val label: String) {
    LINK_CLEANER("Link Cleaner"),
    APP_TRACKERS("App Trackers"),
    APK_CERTS("APK Certs"),
    POLYGLOT("Hidden Payloads")
}

/**
 * 100% Offline Privacy & Threat Inspection Lab (Zero Internet Permission):
 * 1. Offline Link Tracker Stripper (works via Android Share Sheet ACTION_SEND or paste)
 * 2. Exodus-Style Offline App Tracker & Ad SDK DEX Scanner
 * 3. APK Signing Certificate SHA-256 & Tamper Mismatch Verifier
 * 4. Hidden Payload / Polyglot & Extension-Spoof Binary Detector
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinkAndPayloadLabScreen(
    sharedLinkInitial: String,
    appTrackerReports: List<AppTrackerReport>,
    trackersBusy: Boolean,
    apkSignatureReports: List<ApkSignatureReport>,
    signaturesBusy: Boolean,
    payloadFindings: List<SuspiciousPayloadFinding>,
    payloadsBusy: Boolean,
    hindi: Boolean,
    onBack: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onRunTrackerScan: () -> Unit,
    onRunSignatureVerify: () -> Unit,
    onRunPayloadScan: () -> Unit,
    onClearSharedLink: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(ThreatLabTab.LINK_CLEANER) }
    var rawLinkInput by remember(sharedLinkInitial) { mutableStateOf(sharedLinkInitial) }

    val sanitized = remember(rawLinkInput) {
        if (rawLinkInput.isBlank()) null else OfflinePrivacyAnalyzers.sanitizeLink(rawLinkInput)
    }

    LaunchedEffect(activeTab) {
        when (activeTab) {
            ThreatLabTab.APP_TRACKERS -> if (appTrackerReports.isEmpty() && !trackersBusy) onRunTrackerScan()
            ThreatLabTab.APK_CERTS -> if (apkSignatureReports.isEmpty() && !signaturesBusy) onRunSignatureVerify()
            ThreatLabTab.POLYGLOT -> if (payloadFindings.isEmpty() && !payloadsBusy) onRunPayloadScan()
            ThreatLabTab.LINK_CLEANER -> Unit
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
                        onClick = {
                            onClearSharedLink()
                            onBack()
                        },
                        testTagName = "threat_lab_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Link, Trackers & APK Lab", "लिंक, ट्रैकर और APK लैब", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "100% Offline • Strip URL Trackers • App SDKs • APK Signatures • Polyglots",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.success
                        )
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    ThreatLabTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("threat_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            when (activeTab) {
                ThreatLabTab.LINK_CLEANER -> {
                    item {
                        LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.primary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.LinkOff, tint = palette.primary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Offline Link Tracker Stripper", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Strips utm_*, fbclid, gclid, igsh, si, Amazon /ref= & social redirectors. Share any link from Chrome/Instagram/WhatsApp directly to AI Cleaner!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = rawLinkInput,
                                onValueChange = { rawLinkInput = it },
                                placeholder = { Text("Paste any link (e.g. https://example.com/?utm_source=...&fbclid=...)") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("link_cleaner_input")
                            )

                            if (sanitized != null) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (sanitized.hadTrackers) {
                                        "Stripped ${sanitized.removedParams.size} tracker(s): ${sanitized.removedParams.joinToString(", ")}"
                                    } else {
                                        "Link is already clean — zero tracking parameters detected."
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (sanitized.hadTrackers) palette.success else palette.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = sanitized.cleanedUrl,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onCopyText("Cleaned Link", sanitized.cleanedUrl) },
                                        modifier = Modifier.weight(1f).testTag("link_copy_clean_btn")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy Clean", color = palette.primary)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, sanitized.cleanedUrl)
                                            }
                                            context.startActivity(Intent.createChooser(share, "Share Clean Link"))
                                        },
                                        modifier = Modifier.weight(1f).testTag("link_share_clean_btn")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.success, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share Clean", color = palette.success)
                                    }
                                }
                            }
                        }
                    }
                }

                ThreatLabTab.APP_TRACKERS -> {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.warning) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Glass3DIcon(icon = Icons.Rounded.Radar, tint = palette.warning, contentDescription = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Offline App Tracker & SDK Scanner", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text(
                                            text = "Exodus-style local DEX scan against 30+ ad, analytics & attribution SDK signatures.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                                GlassIconButton(
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = "Rescan Trackers",
                                    onClick = onRunTrackerScan,
                                    testTagName = "trackers_refresh_btn"
                                )
                            }
                            if (trackersBusy) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.warning)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Inspecting installed user APK DEX signatures offline...", style = MaterialTheme.typography.bodySmall, color = palette.warning)
                                }
                            }
                        }
                    }

                    if (!trackersBusy && appTrackerReports.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text("No user-installed APKs scanned yet. Tap Refresh above to inspect embedded trackers.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                    } else {
                        items(appTrackerReports, key = { "trk_${it.packageName}" }) { rep ->
                            val tint = when {
                                rep.detectedTrackers.size >= 4 -> palette.danger
                                rep.detectedTrackers.isNotEmpty() -> palette.warning
                                else -> palette.success
                            }
                            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, accentBorder = tint.copy(alpha = 0.55f)) {
                                Text(rep.appName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                Text(
                                    text = if (rep.detectedTrackers.isEmpty()) {
                                        "0 known trackers matched (${rep.scannedDexCount} DEX checked)"
                                    } else {
                                        "${rep.detectedTrackers.size} SDK(s) detected • ${rep.categories.joinToString(", ")}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint
                                )
                                if (rep.detectedTrackers.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        rep.detectedTrackers.forEach { t ->
                                            Text(
                                                text = "[$t]",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ThreatLabTab.APK_CERTS -> {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.primary) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Glass3DIcon(icon = Icons.Rounded.VerifiedUser, tint = palette.primary, contentDescription = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("APK Signing Certificate Verifier", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text(
                                            text = "Computes X.509 SHA-256 certificate fingerprints, flags Android Debug keys & detects sideloaded APK signature mismatches.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                                GlassIconButton(
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = "Re-verify APK Signatures",
                                    onClick = onRunSignatureVerify,
                                    testTagName = "certs_refresh_btn"
                                )
                            }
                            if (signaturesBusy) {
                                Spacer(modifier = Modifier.height(10.dp))
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.primary)
                            }
                        }
                    }

                    items(apkSignatureReports, key = { "cert_${it.packageName}_${it.label}" }) { cert ->
                        val accent = when {
                            cert.isInstalledMismatch -> palette.danger
                            cert.isDebugSigned -> palette.warning
                            else -> palette.success
                        }
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, accentBorder = accent.copy(alpha = 0.6f)) {
                            Text(cert.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(cert.statusNote, style = MaterialTheme.typography.labelSmall, color = accent)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Subject: ${cert.subjectDn}", style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("SHA-256: ${cert.sha256Fingerprint.take(47)}...", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                        }
                    }
                }

                ThreatLabTab.POLYGLOT -> {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.danger) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.BugReport, tint = palette.danger, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Hidden Payload & Polyglot Detector", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Inspects binary file magic bytes & image EOF trailers (JPEG FF D9 / PNG IEND) to flag spoofed extensions, double-extension lures & hidden appended archives.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            if (payloadsBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.danger)
                            } else {
                                GlassCTA(
                                    text = "Scan Scanned Files for Spoofing & Polyglots",
                                    icon = Icons.Rounded.WarningAmber,
                                    onClick = onRunPayloadScan,
                                    testTagName = "polyglot_scan_btn"
                                )
                            }
                        }
                    }

                    if (!payloadsBusy && payloadFindings.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp, accentBorder = palette.success) {
                                Text(
                                    text = "All inspected images & documents passed binary magic-byte and EOF integrity checks with zero hidden payloads found.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.success
                                )
                            }
                        }
                    } else {
                        items(payloadFindings, key = { "poly_${it.file.id}" }) { finding ->
                            val col = if (finding.severity == "HIGH") palette.danger else palette.warning
                            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, accentBorder = col) {
                                Text("${finding.findingType} • ${finding.severity}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = col)
                                Text(finding.file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(finding.detail, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
