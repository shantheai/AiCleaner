package com.example.ui.vault

import android.app.Activity
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.IntruderLogEntity
import com.example.data.database.VaultItemEntity
import com.example.domain.model.DecryptedTotpEntry
import com.example.domain.model.DecryptedVaultNote
import com.example.domain.model.PinAuthOutcome
import com.example.security.BiometricLockHelper
import com.example.security.OfflineTotpGenerator
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassProgress
import com.example.ui.components.LiquidGlassCard
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassChip
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassInput
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import kotlinx.coroutines.delay

private enum class VaultTab(val label: String) {
    FILES("Files"),
    NOTES("Secure Notes"),
    TOTP("Offline 2FA"),
    SECURITY("PIN & Logs")
}

/**
 * Phase 12 Private Encrypted Vault:
 * - FLAG_SECURE screenshot & screen-recording protection (NEW-17)
 * - Primary PIN + Duress Decoy PIN unlock (NEW-13) + Biometric unlock
 * - Encrypted Files (AES-256-GCM in app-private storage, P1-8)
 * - Encrypted Secure Notes (NEW-19)
 * - Offline RFC 6238 TOTP 2FA with 20s Secure Clipboard copy (NEW-16 & NEW-20)
 * - Failed Unlock Attempt Log (NEW-18, log-only default)
 */
@Composable
fun PrivateVaultScreen(
    vaultItems: List<VaultItemEntity>,
    decryptedNotes: List<DecryptedVaultNote>,
    decryptedTotps: List<DecryptedTotpEntry>,
    intruderLogs: List<IntruderLogEntity>,
    isUnlocked: Boolean,
    isDecoySession: Boolean,
    hasPrimaryPin: Boolean,
    hasDuressPin: Boolean,
    flagSecureEnabled: Boolean,
    clipboardAutoClearSec: Int,
    hindi: Boolean,
    onBack: () -> Unit,
    onUnlockViaBiometric: () -> Unit,
    onAuthenticatePin: suspend (String) -> PinAuthOutcome,
    onGetLockoutRemainingSec: () -> Int,
    onLockNow: () -> Unit,
    onSetPrimaryPin: (currentPin: String, newPin: String) -> Unit,
    onSetDuressPin: (currentPrimaryPin: String, duressPin: String) -> Unit,
    onClearDuressPin: (currentPrimaryPin: String) -> Unit,
    onAddMediaToVault: (Boolean) -> Unit,
    onAddDocumentToVault: (Boolean) -> Unit,
    onLoadPreview: suspend (VaultItemEntity) -> Bitmap?,
    onRestoreItem: (VaultItemEntity) -> Unit,
    onShredItem: (VaultItemEntity) -> Unit,
    onSaveNote: (String, String, Boolean) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onSaveTotp: (String, String, String, Boolean) -> Unit,
    onSaveTotpUri: (String, Boolean) -> Unit,
    onDeleteTotp: (Long) -> Unit,
    onCopySensitive: (String, String) -> Unit,
    onClearIntruderLogs: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalGlassPalette.current
    val scope = rememberCoroutineScope()
    val deviceSecurityAvailable = remember { BiometricLockHelper.isDeviceSecurityAvailable(context) }

    // FLAG_SECURE is managed centrally by MainActivity based on user's Privacy Center preference.

    var pinInput by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }
    var isVerifyingPin by remember { mutableStateOf(false) }
    var lockoutSecRemaining by remember { mutableStateOf(onGetLockoutRemainingSec()) }
    var activeTab by remember { mutableStateOf(VaultTab.FILES) }

    val legacyCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            authError = null
            onUnlockViaBiometric()
        } else {
            authError = "Device credential verification cancelled."
        }
    }

    LaunchedEffect(lockoutSecRemaining) {
        if (lockoutSecRemaining > 0) {
            delay(1_000L)
            lockoutSecRemaining = onGetLockoutRemainingSec()
        }
    }

    var previewItem by remember { mutableStateOf<VaultItemEntity?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var showAddNoteDialog by remember { mutableStateOf(false) }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    var showAddTotpDialog by remember { mutableStateOf(false) }
    var totpUriInput by remember { mutableStateOf("") }
    var totpIssuer by remember { mutableStateOf("") }
    var totpAccount by remember { mutableStateOf("") }
    var totpSecret by remember { mutableStateOf("") }

    var currentPrimaryPin by remember { mutableStateOf("") }
    var newPrimaryPin by remember { mutableStateOf("") }
    var newDuressPin by remember { mutableStateOf("") }

    // Live 1-second ticker for RFC 6238 TOTP countdown
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeTab, isUnlocked) {
        if (isUnlocked && activeTab == VaultTab.TOTP) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    LaunchedEffect(previewItem) {
        val item = previewItem
        previewBitmap = if (item != null) onLoadPreview(item) else null
    }

    val visibleItems = remember(vaultItems, isDecoySession) {
        vaultItems.filter { it.isDecoy == isDecoySession }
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
                        testTagName = "private_vault_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Private Encrypted Vault", "निजी एन्क्रिप्टेड वॉल्ट", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "AES-256-GCM Encrypted at Rest • ${if (flagSecureEnabled) "FLAG_SECURE Active" else "Screen Shield Off"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                    if (isUnlocked) {
                        GlassIconButton(
                            icon = Icons.Rounded.Lock,
                            contentDescription = "Lock Vault now",
                            tint = palette.warning,
                            onClick = onLockNow,
                            testTagName = "vault_lock_now_btn"
                        )
                    }
                }
            }

            if (!isUnlocked && (hasPrimaryPin || deviceSecurityAvailable)) {
                item {
                    LiquidGlassCard(cornerRadius = 26.dp, elevated = true, accentBorder = palette.primary) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Glass3DIcon(
                                icon = Icons.Rounded.Lock,
                                tint = palette.primary,
                                contentDescription = "Vault Locked",
                                containerSize = 64.dp,
                                iconSize = 32.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Private Vault is Locked", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Encrypted at rest in app-private storage (Android Keystore AES-256-GCM).",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )

                            if (hasPrimaryPin) {
                                Spacer(modifier = Modifier.height(14.dp))
                                GlassInput(
                                    value = pinInput,
                                    onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) pinInput = it },
                                    placeholder = "Enter Vault PIN",
                                    leadingIcon = Icons.Rounded.Key,
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    testTagName = "vault_pin_input"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassCTA(
                                    text = when {
                                        lockoutSecRemaining > 0 -> "Locked (${lockoutSecRemaining}s)"
                                        isVerifyingPin -> "Verifying PIN..."
                                        else -> "Unlock with PIN"
                                    },
                                    icon = Icons.Rounded.Key,
                                    enabled = !isVerifyingPin && lockoutSecRemaining == 0 && pinInput.length >= 4,
                                    onClick = {
                                        val attempt = pinInput
                                        pinInput = ""
                                        scope.launch {
                                            isVerifyingPin = true
                                            val outcome = onAuthenticatePin(attempt)
                                            isVerifyingPin = false
                                            when (outcome) {
                                                PinAuthOutcome.LOCKED_OUT -> {
                                                    val remaining = onGetLockoutRemainingSec().coerceAtLeast(1)
                                                    lockoutSecRemaining = remaining
                                                    authError = "Vault locked due to repeated failed PIN attempts. Wait ${remaining}s before trying again."
                                                }
                                                PinAuthOutcome.INVALID -> {
                                                    val remaining = onGetLockoutRemainingSec()
                                                    lockoutSecRemaining = remaining
                                                    authError = if (remaining > 0) {
                                                        "Too many failed attempts. Try again in ${remaining}s."
                                                    } else {
                                                        "Incorrect PIN. Attempt logged locally."
                                                    }
                                                }
                                                else -> {
                                                    authError = null
                                                    lockoutSecRemaining = 0
                                                }
                                            }
                                        }
                                    },
                                    testTagName = "vault_unlock_pin_btn"
                                )
                            }

                            authError?.let { err ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(err, style = MaterialTheme.typography.labelSmall, color = palette.danger)
                            }

                            // B3: Disable direct vault biometrics whenever a Duress PIN is configured
                            // so plausible deniability cannot be defeated by a forced biometric tap.
                            if (deviceSecurityAvailable && !hasDuressPin) {
                                Spacer(modifier = Modifier.height(12.dp))
                                GlassButton(
                                    text = "Unlock with Biometrics / Device PIN",
                                    icon = Icons.Rounded.Fingerprint,
                                    contentColor = palette.primary,
                                    onClick = {
                                        if (BiometricLockHelper.requiresLegacyCredentialFallback()) {
                                            val intent = BiometricLockHelper.createDeviceCredentialIntent(
                                                context = context,
                                                title = "Unlock Private Vault",
                                                subtitle = "Access your AES-256 encrypted local files, notes & 2FA"
                                            )
                                            if (intent != null) {
                                                legacyCredentialLauncher.launch(intent)
                                            } else {
                                                authError = "Device credential prompt unavailable."
                                            }
                                        } else {
                                            BiometricLockHelper.authenticate(
                                                context = context,
                                                title = "Unlock Private Vault",
                                                subtitle = "Access your AES-256 encrypted local files, notes & 2FA",
                                                onSuccess = {
                                                    authError = null
                                                    onUnlockViaBiometric()
                                                },
                                                onError = { msg -> authError = msg }
                                            )
                                        }
                                    },
                                    height = 48.dp,
                                    testTagName = "unlock_private_vault_btn",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (hasDuressPin) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Biometric unlock is disabled while a Duress PIN is configured to preserve plausible deniability.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }
            } else {
                // Vault Tab Bar
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        VaultTab.entries.forEach { tab ->
                            GlassChip(
                                label = tab.label,
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                testTagName = "vault_tab_${tab.name.lowercase()}"
                            )
                        }
                    }
                }

                when (activeTab) {
                    VaultTab.FILES -> {
                        item {
                            LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.success) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Glass3DIcon(icon = Icons.Rounded.Lock, tint = palette.success, contentDescription = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${visibleItems.size} Encrypted Item(s) • ${FormatUtils.formatBytes(visibleItems.sumOf { it.originalSizeBytes })}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Encrypted at rest in app-private storage (context.filesDir) with unique AES-256-GCM IV per file.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    GlassButton(
                                        text = "Lock Photo",
                                        icon = Icons.Rounded.AddPhotoAlternate,
                                        contentColor = palette.primary,
                                        onClick = { onAddMediaToVault(isDecoySession) },
                                        height = 46.dp,
                                        testTagName = "vault_add_photo_btn",
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassButton(
                                        text = "Lock File/PDF",
                                        icon = Icons.Rounded.Description,
                                        contentColor = palette.secondary,
                                        onClick = { onAddDocumentToVault(isDecoySession) },
                                        height = 46.dp,
                                        testTagName = "vault_add_doc_btn",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (visibleItems.isEmpty()) {
                            item {
                                LiquidGlassCard(cornerRadius = 22.dp) {
                                    Text("No encrypted files here yet", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Lock sensitive ID scans, private photos, or PDFs here. Encrypted at rest with hardware-backed Android Keystore.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        } else {
                            items(visibleItems, key = { it.id }) { item ->
                                LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Glass3DIcon(
                                            icon = if (item.mimeType.startsWith("image/")) Icons.Rounded.AddPhotoAlternate else Icons.Rounded.Description,
                                            tint = palette.primary,
                                            contentDescription = null,
                                            containerSize = 40.dp,
                                            iconSize = 20.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.displayName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "${FormatUtils.formatBytes(item.originalSizeBytes)} • Locked ${FormatUtils.formatTimestamp(item.lockedAtMs)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        if (item.mimeType.startsWith("image/")) {
                                            GlassButton(
                                                text = "View",
                                                icon = Icons.Rounded.Visibility,
                                                contentColor = palette.primary,
                                                onClick = { previewItem = item },
                                                height = 42.dp,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        GlassButton(
                                            text = "Restore",
                                            icon = Icons.Rounded.Restore,
                                            contentColor = palette.success,
                                            onClick = { onRestoreItem(item) },
                                            height = 42.dp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassButton(
                                            text = "Remove",
                                            icon = Icons.Rounded.DeleteForever,
                                            contentColor = palette.danger,
                                            onClick = { onShredItem(item) },
                                            height = 42.dp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // NEW-19: Encrypted Secure Notes
                    VaultTab.NOTES -> {
                        item {
                            LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.secondary) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Glass3DIcon(icon = Icons.Rounded.NoteAlt, tint = palette.secondary, contentDescription = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Encrypted Secure Notes", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text("Every note title and body is encrypted with AES-256-GCM at rest.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                GlassCTA(
                                    text = "New Encrypted Note",
                                    icon = Icons.Rounded.Add,
                                    onClick = {
                                        noteTitle = ""
                                        noteBody = ""
                                        showAddNoteDialog = true
                                    },
                                    testTagName = "vault_add_note_btn"
                                )
                            }
                        }
                        if (decryptedNotes.isEmpty()) {
                            item {
                                LiquidGlassCard(cornerRadius = 20.dp) {
                                    Text("No secure notes saved yet.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                }
                            }
                        } else {
                            items(decryptedNotes, key = { it.id }) { note ->
                                LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                                    Text(note.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(note.body, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        GlassButton(
                                            text = "Copy (${clipboardAutoClearSec}s)",
                                            icon = Icons.Rounded.ContentCopy,
                                            contentColor = palette.primary,
                                            onClick = { onCopySensitive(note.title, note.body) },
                                            height = 42.dp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassButton(
                                            text = "Delete",
                                            icon = Icons.Rounded.DeleteForever,
                                            contentColor = palette.danger,
                                            onClick = { onDeleteNote(note.id) },
                                            height = 42.dp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // NEW-20: Offline RFC 6238 TOTP 2FA
                    VaultTab.TOTP -> {
                        item {
                            LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.primary) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Glass3DIcon(icon = Icons.Rounded.Key, tint = palette.primary, contentDescription = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Offline 2FA Authenticator (RFC 6238)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text(
                                            text = "100% offline TOTP codes encrypted in Keystore. Keep backup recovery codes safely — uninstalling wipes local keys.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                GlassCTA(
                                    text = "Add TOTP Account / otpauth://",
                                    icon = Icons.Rounded.Add,
                                    onClick = {
                                        totpUriInput = ""
                                        totpIssuer = ""
                                        totpAccount = ""
                                        totpSecret = ""
                                        showAddTotpDialog = true
                                    },
                                    testTagName = "vault_add_totp_btn"
                                )
                            }
                        }

                        if (decryptedTotps.isEmpty()) {
                            item {
                                LiquidGlassCard(cornerRadius = 20.dp) {
                                    Text("No offline 2FA accounts configured yet.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                }
                            }
                        } else {
                            items(decryptedTotps, key = { it.id }) { entry ->
                                val code = OfflineTotpGenerator.generateCode(entry.secretBase32, nowMillis, entry.periodSec, entry.digits)
                                val remaining = OfflineTotpGenerator.secondsRemaining(nowMillis, entry.periodSec)
                                val formattedCode = if (code.length == 6) "${code.substring(0, 3)} ${code.substring(3)}" else code
                                LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, accentBorder = palette.primary) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.issuer, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                            Text(entry.accountLabel, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                        }
                                        Text(
                                            text = formattedCode,
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    GlassProgress(progress = remaining.toFloat() / entry.periodSec.coerceAtLeast(1).toFloat())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text("${remaining}s left", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                        Spacer(modifier = Modifier.weight(1f))
                                        GlassButton(
                                            text = "Copy",
                                            icon = Icons.Rounded.ContentCopy,
                                            contentColor = palette.primary,
                                            onClick = { onCopySensitive("${entry.issuer} 2FA", code) },
                                            height = 42.dp
                                        )
                                        GlassIconButton(
                                            icon = Icons.Rounded.DeleteForever,
                                            contentDescription = "Delete 2FA entry",
                                            tint = palette.danger,
                                            onClick = { onDeleteTotp(entry.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // NEW-13 & NEW-18: Duress PIN Setup + Failed Attempt Logs
                    VaultTab.SECURITY -> {
                        item {
                            LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.warning) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Glass3DIcon(icon = Icons.Rounded.Security, tint = palette.warning, contentDescription = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Primary PIN & Duress Decoy PIN", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text(
                                            text = "PBKDF2WithHmacSHA256 (100,000 iterations + unique salt). Entering Duress PIN opens an isolated Decoy Vault while your real vault stays encrypted.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                if (isDecoySession) {
                                    Text(
                                        text = "PIN configuration is restricted in this vault session.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                } else {
                                    if (hasPrimaryPin) {
                                        GlassInput(
                                            value = currentPrimaryPin,
                                            onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) currentPrimaryPin = it },
                                            placeholder = "Current Primary PIN",
                                            leadingIcon = Icons.Rounded.Key,
                                            singleLine = true,
                                            visualTransformation = PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                            testTagName = "vault_current_primary_pin_input"
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    GlassInput(
                                        value = newPrimaryPin,
                                        onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) newPrimaryPin = it },
                                        placeholder = if (hasPrimaryPin) "New Primary PIN (4-12 digits)" else "Set Primary PIN (4-12 digits)",
                                        leadingIcon = Icons.Rounded.Lock,
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        testTagName = "vault_set_primary_pin_input"
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    GlassButton(
                                        text = "Save Primary Vault PIN",
                                        contentColor = palette.primary,
                                        onClick = {
                                            onSetPrimaryPin(currentPrimaryPin, newPrimaryPin)
                                            currentPrimaryPin = ""
                                            newPrimaryPin = ""
                                        },
                                        height = 46.dp,
                                        testTagName = "vault_save_primary_pin_btn",
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))
                                    GlassInput(
                                        value = newDuressPin,
                                        onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) newDuressPin = it },
                                        placeholder = if (hasDuressPin) "Change Duress Decoy PIN" else "Set Duress Decoy PIN (optional)",
                                        leadingIcon = Icons.Rounded.Security,
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        testTagName = "vault_set_duress_pin_input"
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        GlassButton(
                                            text = "Save Duress PIN",
                                            contentColor = palette.warning,
                                            onClick = {
                                                onSetDuressPin(currentPrimaryPin, newDuressPin)
                                                currentPrimaryPin = ""
                                                newDuressPin = ""
                                            },
                                            height = 46.dp,
                                            testTagName = "vault_save_duress_pin_btn",
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hasDuressPin) {
                                            GlassButton(
                                                text = "Remove Duress",
                                                contentColor = palette.danger,
                                                onClick = {
                                                    onClearDuressPin(currentPrimaryPin)
                                                    currentPrimaryPin = ""
                                                },
                                                height = 46.dp,
                                                testTagName = "vault_clear_duress_pin_btn",
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Failed Attempt Audit Log (NEW-18 log-only)
                        item {
                            LiquidGlassCard(cornerRadius = 22.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Failed Unlock Audit Log (${intruderLogs.size})", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    if (intruderLogs.isNotEmpty()) {
                                        GlassButton(
                                            text = "Clear",
                                            contentColor = palette.danger,
                                            onClick = onClearIntruderLogs,
                                            height = 38.dp
                                        )
                                    }
                                }
                                if (intruderLogs.isEmpty()) {
                                    Text("No failed vault unlock attempts recorded.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                } else {
                                    intruderLogs.take(10).forEach { log ->
                                        Text(
                                            text = "• ${FormatUtils.formatTimestamp(log.timestampMs)} — ${log.reason}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.warning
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

    // Add Encrypted Note Dialog
    if (showAddNoteDialog) {
        GlassDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = "New Encrypted Note",
            icon = Icons.Rounded.NoteAlt,
            iconTint = palette.secondary,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassInput(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        placeholder = "Title",
                        singleLine = true
                    )
                    GlassInput(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        placeholder = "Secret note / checklist",
                        singleLine = false
                    )
                }
            }
        ) {
            GlassDialogAction(
                text = "Cancel",
                onClick = { showAddNoteDialog = false }
            )
            GlassDialogAction(
                text = "Encrypt & Save",
                variant = GlassDialogActionVariant.SOLID,
                onClick = {
                    if (noteTitle.isNotBlank() || noteBody.isNotBlank()) {
                        onSaveNote(noteTitle, noteBody, isDecoySession)
                    }
                    showAddNoteDialog = false
                }
            )
        }
    }

    // Add Offline TOTP Dialog
    if (showAddTotpDialog) {
        GlassDialog(
            onDismissRequest = { showAddTotpDialog = false },
            title = "Add Offline 2FA (TOTP)",
            icon = Icons.Rounded.Key,
            iconTint = palette.primary,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassInput(
                        value = totpUriInput,
                        onValueChange = { totpUriInput = it },
                        placeholder = "Paste otpauth://totp/... URI (optional)",
                        singleLine = true
                    )
                    Text(
                        "Or enter manually:",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                    GlassInput(
                        value = totpIssuer,
                        onValueChange = { totpIssuer = it },
                        placeholder = "Service / Issuer (e.g. GitHub)",
                        singleLine = true
                    )
                    GlassInput(
                        value = totpAccount,
                        onValueChange = { totpAccount = it },
                        placeholder = "Account (e.g. me@email.com)",
                        singleLine = true
                    )
                    GlassInput(
                        value = totpSecret,
                        onValueChange = { totpSecret = it },
                        placeholder = "Base32 Secret Key",
                        singleLine = true
                    )
                }
            }
        ) {
            GlassDialogAction(
                text = "Cancel",
                onClick = { showAddTotpDialog = false }
            )
            GlassDialogAction(
                text = "Encrypt & Add",
                variant = GlassDialogActionVariant.SOLID,
                onClick = {
                    if (totpUriInput.isNotBlank()) {
                        onSaveTotpUri(totpUriInput, isDecoySession)
                    } else if (totpSecret.isNotBlank()) {
                        onSaveTotp(totpIssuer, totpAccount, totpSecret, isDecoySession)
                    }
                    showAddTotpDialog = false
                }
            )
        }
    }

    previewItem?.let { current ->
        GlassDialog(
            onDismissRequest = { previewItem = null },
            title = current.displayName,
            content = {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Decrypted vault preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                } else {
                    Text(
                        "Decrypting in memory...",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }
        ) {
            GlassDialogAction(
                text = "Close",
                variant = GlassDialogActionVariant.SOLID,
                onClick = { previewItem = null }
            )
        }
    }
}
