package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AppDatabaseSnapshot
import com.example.security.BackupCrypto
import com.example.security.PinSecurityManager
import com.example.ui.components.FormDialogShell
import com.example.ui.theme.*
import com.example.update.GitHubReleaseClient
import com.example.update.UpdateInfo

@Composable
fun ChangePinDialog(
    onDismiss: () -> Unit,
    onChangePin: (currentPin: String, newPin: String, confirmPin: String) -> String?
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val formatError = remember(newPin, confirmPin) {
        when {
            newPin.isEmpty() -> null
            PinSecurityManager.validatePinFormat(newPin) != null -> PinSecurityManager.validatePinFormat(newPin)
            confirmPin.isNotEmpty() && newPin != confirmPin -> "New PIN confirmation does not match."
            else -> null
        }
    }

    val canSubmit = currentPin.length >= 4 &&
        newPin.length in 4..8 &&
        PinSecurityManager.validatePinFormat(newPin) == null &&
        newPin == confirmPin

    FormDialogShell(
        title = "Change Security PIN",
        confirmLabel = "Update PIN",
        confirmEnabled = canSubmit,
        onDismiss = onDismiss,
        onConfirm = {
            val resultError = onChangePin(currentPin, newPin, confirmPin)
            if (resultError == null) {
                onDismiss()
            } else {
                errorText = resultError
            }
        }
    ) {
        Text(
            "Enter your current PIN and choose a new 4–8 digit security PIN.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PinInputRow("Current PIN", currentPin, { currentPin = it; errorText = null }, "change_pin_current")
        PinInputRow("New PIN (4–8 digits)", newPin, { newPin = it; errorText = null }, "change_pin_new")
        PinInputRow("Confirm New PIN", confirmPin, { confirmPin = it; errorText = null }, "change_pin_confirm")

        val shownError = errorText ?: formatError
        if (shownError != null) {
            Text(shownError, style = MaterialTheme.typography.bodySmall, color = RoseDanger)
        }
    }
}

@Composable
private fun PinInputRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    tag: String
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onChange(raw.filter { it.isDigit() }.take(8)) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Hide" else "Show"
                )
            }
        },
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@Composable
fun BackupPassphraseDialog(
    isRestore: Boolean,
    externalError: String?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    val validationError = remember(passphrase, confirmPassphrase, isRestore) {
        when {
            passphrase.isEmpty() -> null
            !isRestore && BackupCrypto.validatePassphrase(passphrase) != null ->
                BackupCrypto.validatePassphrase(passphrase)
            !isRestore && confirmPassphrase.isNotEmpty() && passphrase != confirmPassphrase ->
                "Passphrases do not match."
            else -> null
        }
    }

    val canProceed = if (isRestore) {
        passphrase.isNotEmpty()
    } else {
        BackupCrypto.validatePassphrase(passphrase) == null && passphrase == confirmPassphrase
    }

    FormDialogShell(
        title = if (isRestore) "Decrypt Encrypted Backup" else "Protect Backup with Passphrase",
        confirmLabel = if (isRestore) "Decrypt & Preview" else "Choose Save Location",
        confirmEnabled = canProceed,
        onDismiss = onDismiss,
        onConfirm = { onSubmit(passphrase) }
    ) {
        Text(
            text = if (isRestore) {
                "Enter the passphrase used when creating this .pmbk encrypted backup file."
            } else {
                "Your backup is encrypted offline using PBKDF2 + AES-256-GCM before you choose where to save the file. Remember this passphrase — it is required to restore."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            label = { Text("Backup Passphrase (min 6 chars)") },
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (visible) "Hide passphrase" else "Show passphrase"
                    )
                }
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("backup_passphrase_input")
        )

        if (!isRestore) {
            OutlinedTextField(
                value = confirmPassphrase,
                onValueChange = { confirmPassphrase = it },
                label = { Text("Confirm Passphrase") },
                singleLine = true,
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("backup_passphrase_confirm_input")
            )
        }

        val err = externalError ?: validationError
        if (err != null) {
            Text(err, style = MaterialTheme.typography.bodySmall, color = RoseDanger)
        }
    }
}

@Composable
fun ConfirmRestoreBackupDialog(
    restoredSnapshot: AppDatabaseSnapshot,
    onDismiss: () -> Unit,
    onConfirmRestore: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore & Replace Local Data?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Restoring this encrypted backup will replace your current records with:",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = NavyPrimary.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.16f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "• Business: ${restoredSnapshot.settings.companyName}\n" +
                            "• Clients: ${restoredSnapshot.clients.size}  • Documents: ${restoredSnapshot.documents.size}\n" +
                            "• Tasks: ${restoredSnapshot.workTasks.size}  • Vouchers: ${restoredSnapshot.accountingEntries.size}\n" +
                            "• Invoices: ${restoredSnapshot.invoices.size}  • Payments: ${restoredSnapshot.payments.size}\n" +
                            "• Budgets: ${restoredSnapshot.monthlyBudgets.size + restoredSnapshot.annualBudgets.size}  • Investments: ${restoredSnapshot.investments.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    "Any unsaved changes made since this backup was created will be replaced.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseDanger
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_restore_backup_button")
            ) {
                Text("Confirm Restore", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun UpdateApprovalDialog(
    info: UpdateInfo,
    onDismiss: () -> Unit,
    onApproveDownload: (UpdateInfo) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = TealAccent)
        },
        title = { Text("Update Available: v${info.latestVersion}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Installed: v${info.installedVersion}  →  Latest: v${info.latestVersion}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = NavyPrimary
                )
                if (info.publishedDate.isNotBlank()) {
                    Text(
                        text = "Published: ${info.publishedDate} • ${info.releaseTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TealAccent
                    )
                }
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = info.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "Updates are never installed silently. Approving opens the official GitHub release download in your browser, keeping existing local data intact.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApproveDownload(info) },
                colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("approve_update_download_button")
            ) {
                Text("Approve & Download", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Later")
            }
        }
    )
}

fun openVerifiedGitHubRelease(context: Context, url: String): Boolean {
    if (!GitHubReleaseClient.isAllowedGitHubUrl(url)) return false
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}
