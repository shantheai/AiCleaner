package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPermissionAuditInfo
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassProgress
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Offline App Permission & Privacy Audit Screen:
 * Inspects actually GRANTED sensitive Android permissions across installed apps
 * (Camera, Mic, Location, Contacts, SMS, Call Logs, Storage) and opens official
 * Android App Info so users can revoke unnecessary access with one tap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppPrivacyAuditScreen(
    auditList: List<AppPermissionAuditInfo>,
    isLoading: Boolean,
    hindi: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenAppPermissions: (String) -> Unit
) {
    val palette = LocalGlassPalette.current

    LaunchedEffect(Unit) {
        if (auditList.isEmpty()) onRefresh()
    }

    val highRiskCount = auditList.count { it.riskScore >= 60 }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                            testTagName = "privacy_audit_back_btn"
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = FormatUtils.bilingual("App Privacy Audit", "ऐप प्राइवेसी ऑडिट", hindi),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${auditList.size} apps with sensitive permissions • $highRiskCount high access",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (highRiskCount > 0) palette.warning else palette.success
                            )
                        }
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh audit",
                        onClick = onRefresh,
                        testTagName = "privacy_audit_refresh_btn"
                    )
                }
            }

            item {
                LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.primary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.AdminPanelSettings, tint = palette.primary, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Granted Sensitive Permissions", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = "Audits real Android runtime grants (Camera, Microphone, Precise Location, SMS, Contacts, Call Logs) offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)) {
                        CircularProgressIndicator(color = palette.primary)
                    }
                }
            } else if (auditList.isEmpty()) {
                item {
                    LiquidGlassCard(cornerRadius = 20.dp) {
                        Text(
                            text = "No apps with sensitive permissions detected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            } else {
                items(auditList, key = { it.packageName }) { info ->
                    val riskColor = when {
                        info.riskScore >= 60 -> palette.danger
                        info.riskScore >= 30 -> palette.warning
                        else -> palette.success
                    }
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp,
                        accentBorder = riskColor.copy(alpha = 0.55f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info.appName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${info.riskLabel} (${info.riskScore}/100) • ${if (info.isSystemApp) "System" else "User App"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = riskColor
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenAppPermissions(info.packageName) },
                                modifier = Modifier.testTag("audit_manage_${info.packageName}")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = palette.primary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Manage", color = palette.primary)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        GlassProgress(progress = info.riskScore / 100f, height = 6.dp)
                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            info.dangerousPermissions.forEach { perm ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(riskColor.copy(alpha = 0.14f))
                                        .border(0.8.dp, riskColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = perm,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = riskColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
