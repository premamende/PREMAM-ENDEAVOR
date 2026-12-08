package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppDatabaseSnapshot
import com.example.data.BusinessSettings
import com.example.security.BackupCryptoException
import com.example.security.BiometricHelper
import com.example.security.InputValidators
import com.example.ui.Formatters
import com.example.ui.UpdateUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.LabeledTextField
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.update.UpdateInfo

@Composable
fun SettingsScreen(
    snapshot: AppDatabaseSnapshot,
    biometricEnabled: Boolean,
    inactivityTimeoutSeconds: Int,
    updateState: UpdateUiState,
    onSaveSettings: (BusinessSettings) -> Unit,
    onClearAllRecords: (Boolean) -> Unit,
    onExportJson: () -> String,
    onChangePin: (String, String, String) -> String?,
    onToggleBiometric: (Boolean) -> Unit,
    onChangeTimeoutSeconds: (Int) -> Unit,
    onLockNow: () -> Unit,
    onPrepareBackupBytes: (String) -> ByteArray,
    onDecryptBackupBytes: (ByteArray, String) -> AppDatabaseSnapshot,
    onConfirmRestoreSnapshot: (AppDatabaseSnapshot) -> Unit,
    onCheckForUpdates: () -> Unit,
    onReviewUpdate: (UpdateInfo) -> Unit,
    onPostStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val s = snapshot.settings
    val biometricHardwareReady = remember { BiometricHelper.isBiometricAvailable(context) }

    var companyName by remember(s) { mutableStateOf(s.companyName) }
    var tagline by remember(s) { mutableStateOf(s.tagline) }
    var address by remember(s) { mutableStateOf(s.address) }
    var phone by remember(s) { mutableStateOf(s.phone) }
    var email by remember(s) { mutableStateOf(s.email) }
    var taxId by remember(s) { mutableStateOf(s.taxId) }
    var currencySymbol by remember(s) { mutableStateOf(s.currencySymbol) }
    var defaultTax by remember(s) { mutableStateOf(if (s.defaultTaxPercent > 0) s.defaultTaxPercent.toString() else "0") }
    var activeMonth by remember(s) { mutableStateOf(s.activeMonth) }
    var activeFiscalYear by remember(s) { mutableStateOf(s.activeFiscalYear) }
    var darkMode by remember(s) { mutableStateOf(s.darkMode) }
    var githubRepo by remember(s) { mutableStateOf(s.githubRepo) }
    var autoCheckUpdates by remember(s) { mutableStateOf(s.autoCheckUpdates) }

    var confirmClearDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }

    var showCreateBackupDialog by remember { mutableStateOf(false) }
    var pendingBackupBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingRestoreRawBytes by remember { mutableStateOf<ByteArray?>(null) }
    var showRestorePassphraseDialog by remember { mutableStateOf(false) }
    var restorePassphraseError by remember { mutableStateOf<String?>(null) }
    var pendingConfirmRestoreSnapshot by remember { mutableStateOf<AppDatabaseSnapshot?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val bytes = pendingBackupBytes
        pendingBackupBytes = null
        if (uri != null && bytes != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                onPostStatus("Encrypted backup saved to selected location")
            } catch (ex: Exception) {
                onPostStatus("Failed to write backup: ${ex.message}")
            }
        }
    }

    val openRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val readBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (readBytes == null || readBytes.isEmpty()) {
                    onPostStatus("Selected backup file is empty.")
                } else {
                    pendingRestoreRawBytes = readBytes
                    restorePassphraseError = null
                    showRestorePassphraseDialog = true
                }
            } catch (ex: Exception) {
                onPostStatus("Unable to open backup file: ${ex.message}")
            }
        }
    }

    val phoneValid = InputValidators.isValidOptionalPhone(phone)
    val emailValid = InputValidators.isValidOptionalEmail(email)
    val taxValid = InputValidators.isValidTaxPercent(defaultTax)
    val monthValid = InputValidators.isValidMonth(activeMonth)
    val repoValid = InputValidators.isValidOptionalGithubRepo(githubRepo)

    val timeoutOptions = listOf(
        30 to "30 seconds",
        60 to "1 minute",
        120 to "2 minutes",
        300 to "5 minutes",
        900 to "15 minutes"
    )
    val selectedTimeoutLabel = timeoutOptions.find { it.first == inactivityTimeoutSeconds }?.second
        ?: "${inactivityTimeoutSeconds}s"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Settings & Security",
                subtitle = "App lock, AES-GCM local storage, encrypted backups, and GitHub updates"
            )
        }

        // Security Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = TealAccent)
                        Text("App Security & Access Protection", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    }
                    Text(
                        "Local data is encrypted at rest using Android Keystore AES-256-GCM. Your PIN is protected with a salted PBKDF2 hash (never stored in plain text).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Fingerprint / Biometric Unlock", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (biometricHardwareReady) "Allow fingerprint authentication on lock screen"
                                else "No biometric hardware enrolled on this device",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = biometricEnabled && biometricHardwareReady,
                            enabled = biometricHardwareReady,
                            onCheckedChange = onToggleBiometric,
                            modifier = Modifier.testTag("biometric_toggle_switch")
                        )
                    }

                    DropdownSelectorField(
                        label = "Auto-Lock After Inactivity",
                        selectedValue = selectedTimeoutLabel,
                        options = timeoutOptions.map { it.second },
                        onOptionSelected = { label ->
                            val match = timeoutOptions.find { it.second == label }
                            if (match != null) onChangeTimeoutSeconds(match.first)
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showChangePinDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("change_pin_button")
                        ) {
                            Icon(Icons.Default.Password, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Change PIN")
                        }
                        Button(
                            onClick = onLockNow,
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("lock_now_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock Now", color = Color.White)
                        }
                    }
                }
            }
        }

        // Encrypted Backup & Restore Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.EnhancedEncryption, contentDescription = null, tint = TealAccent)
                        Text("Encrypted Backup & Restore", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Clients: ${snapshot.clients.size} • Docs: ${snapshot.documents.size} • Tasks: ${snapshot.workTasks.size} • Vouchers: ${snapshot.accountingEntries.size} • Invoices: ${snapshot.invoices.size} • Payments: ${snapshot.payments.size}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Save a passphrase-encrypted (.pmbk) backup to any device folder you pick, or restore an existing backup with confirmation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showCreateBackupDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("create_encrypted_backup_button")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Encrypted Backup", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { openRestoreLauncher.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("restore_encrypted_backup_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Backup")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val json = onExportJson()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Premam_Endeavor_BMS_Snapshot.json")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Plaintext JSON Snapshot"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { confirmClearDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseDanger),
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("clear_all_data_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Data")
                        }
                    }
                }
            }
        }

        // GitHub Releases Automatic Update Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = NavyPrimary)
                        Text("Automatic App Update (GitHub Releases)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Installed Version: v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE}) • Zero-cost GitHub API check; never installs silently and works offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LabeledTextField(
                        value = githubRepo,
                        onValueChange = { githubRepo = it },
                        label = "GitHub Repository (owner/repo)",
                        isError = !repoValid,
                        supportingText = if (!repoValid) "Format: owner/repository" else "e.g. your-org/premam-endeavor-bms",
                        testTag = "github_repo_input"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Check on Launch", style = MaterialTheme.typography.titleSmall)
                            Text("Check latest release when internet is available", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = autoCheckUpdates,
                            onCheckedChange = {
                                autoCheckUpdates = it
                                onSaveSettings(s.copy(githubRepo = githubRepo.trim(), autoCheckUpdates = it))
                            }
                        )
                    }

                    val isChecking = updateState is UpdateUiState.Checking
                    Button(
                        onClick = {
                            if (repoValid && githubRepo.trim() != s.githubRepo) {
                                onSaveSettings(s.copy(githubRepo = githubRepo.trim(), autoCheckUpdates = autoCheckUpdates))
                            }
                            onCheckForUpdates()
                        },
                        enabled = !isChecking && repoValid,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("check_updates_button")
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking GitHub Releases...", color = Color.White)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check for Updates", color = Color.White)
                        }
                    }

                    when (updateState) {
                        is UpdateUiState.UpdateAvailable -> {
                            Surface(
                                color = TealContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "New Version v${updateState.info.latestVersion} Ready",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NavyPrimary
                                    )
                                    Text(
                                        updateState.info.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnTealContainer
                                    )
                                    Button(
                                        onClick = { onReviewUpdate(updateState.info) },
                                        colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Text("Update (Approve Download)", color = Color.White)
                                    }
                                }
                            }
                        }
                        is UpdateUiState.UpToDate -> Text(
                            "Up to date (Latest GitHub Release: v${updateState.latestVersion}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSuccess
                        )
                        UpdateUiState.Offline -> Text(
                            "Device is offline. App continues running locally; check again when connected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarning
                        )
                        UpdateUiState.NotConfigured -> Text(
                            "Enter your public GitHub repository (owner/repo) above and save to enable update checks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        is UpdateUiState.Error -> Text(
                            updateState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = RoseDanger
                        )
                        UpdateUiState.Checking, UpdateUiState.Idle -> Unit
                    }
                }
            }
        }

        // Business Profile Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Business & Invoice Header Profile", style = MaterialTheme.typography.titleMedium)
                    LabeledTextField(companyName, { companyName = it }, "Business Name")
                    LabeledTextField(tagline, { tagline = it }, "Practice Tagline")
                    LabeledTextField(address, { address = it }, "Registered Office Address", singleLine = false, maxLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledTextField(
                            phone,
                            { phone = it },
                            "Phone",
                            modifier = Modifier.weight(1f),
                            isError = !phoneValid,
                            supportingText = if (!phoneValid) "Enter 7+ digits" else null
                        )
                        LabeledTextField(
                            email,
                            { email = it },
                            "Email",
                            modifier = Modifier.weight(1f),
                            isError = !emailValid,
                            supportingText = if (!emailValid) "Invalid email" else null
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledTextField(taxId, { taxId = it }, "GSTIN / Tax ID", modifier = Modifier.weight(1f))
                        DropdownSelectorField(
                            label = "Currency",
                            selectedValue = currencySymbol,
                            options = listOf("₹", "$", "€", "£"),
                            onOptionSelected = { currencySymbol = it },
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledTextField(
                            defaultTax,
                            { defaultTax = it },
                            "Default Tax %",
                            modifier = Modifier.weight(1f),
                            isError = !taxValid,
                            supportingText = if (!taxValid) "0–100" else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        LabeledTextField(
                            activeMonth,
                            { activeMonth = it },
                            "Active Month (YYYY-MM)",
                            modifier = Modifier.weight(1f),
                            isError = !monthValid,
                            supportingText = if (!monthValid) "Use YYYY-MM" else null
                        )
                    }
                    LabeledTextField(activeFiscalYear, { activeFiscalYear = it }, "Active Fiscal Year")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Dark Navy Theme", style = MaterialTheme.typography.titleSmall)
                            Text("Switch between crisp light and dark navy UI", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = darkMode,
                            onCheckedChange = {
                                darkMode = it
                                onSaveSettings(s.copy(darkMode = it))
                            }
                        )
                    }

                    Button(
                        onClick = {
                            onSaveSettings(
                                BusinessSettings(
                                    companyName = companyName.trim().ifBlank { "PREMAM ENDEAVOR" },
                                    tagline = tagline.trim(),
                                    address = address.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    taxId = taxId.trim().uppercase(),
                                    currencySymbol = currencySymbol,
                                    defaultTaxPercent = defaultTax.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0,
                                    darkMode = darkMode,
                                    activeMonth = activeMonth.trim().ifBlank { Formatters.currentMonthIso() },
                                    activeFiscalYear = activeFiscalYear.trim().ifBlank { Formatters.currentFiscalYear() },
                                    githubRepo = githubRepo.trim(),
                                    autoCheckUpdates = autoCheckUpdates
                                )
                            )
                        },
                        enabled = phoneValid && emailValid && taxValid && monthValid && repoValid,
                        colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("save_settings_button")
                    ) {
                        Text("Save Profile & Preferences", color = Color.White)
                    }
                }
            }
        }
    }

    if (confirmClearDialog) {
        ConfirmDeleteDialog(
            title = "Clear All Stored Data?",
            message = "This permanently deletes all clients, documents, tasks, accounting vouchers, invoices, payments, budgets, and investments from encrypted local storage. This action cannot be undone.",
            confirmLabel = "Confirm Clear",
            onDismiss = { confirmClearDialog = false },
            onConfirm = {
                onClearAllRecords(false)
                confirmClearDialog = false
            }
        )
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onChangePin = onChangePin
        )
    }

    if (showCreateBackupDialog) {
        BackupPassphraseDialog(
            isRestore = false,
            externalError = null,
            onDismiss = { showCreateBackupDialog = false },
            onSubmit = { passphrase ->
                try {
                    val bytes = onPrepareBackupBytes(passphrase)
                    pendingBackupBytes = bytes
                    showCreateBackupDialog = false
                    createBackupLauncher.launch("Premam_Endeavor_Backup_${Formatters.todayIso()}.pmbk")
                } catch (ex: BackupCryptoException) {
                    onPostStatus(ex.message ?: "Unable to encrypt backup")
                }
            }
        )
    }

    if (showRestorePassphraseDialog) {
        BackupPassphraseDialog(
            isRestore = true,
            externalError = restorePassphraseError,
            onDismiss = {
                showRestorePassphraseDialog = false
                pendingRestoreRawBytes = null
                restorePassphraseError = null
            },
            onSubmit = { passphrase ->
                val raw = pendingRestoreRawBytes ?: return@BackupPassphraseDialog
                try {
                    val parsed = onDecryptBackupBytes(raw, passphrase)
                    restorePassphraseError = null
                    showRestorePassphraseDialog = false
                    pendingRestoreRawBytes = null
                    pendingConfirmRestoreSnapshot = parsed
                } catch (ex: BackupCryptoException) {
                    restorePassphraseError = ex.message ?: "Decryption failed."
                }
            }
        )
    }

    pendingConfirmRestoreSnapshot?.let { restored ->
        ConfirmRestoreBackupDialog(
            restoredSnapshot = restored,
            onDismiss = { pendingConfirmRestoreSnapshot = null },
            onConfirmRestore = {
                onConfirmRestoreSnapshot(restored)
                pendingConfirmRestoreSnapshot = null
            }
        )
    }
}
