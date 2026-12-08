package com.example.ui.screens

import android.content.Intent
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
import com.example.data.AppDatabaseSnapshot
import com.example.data.BusinessSettings
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.LabeledTextField
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@Composable
fun SettingsScreen(
    snapshot: AppDatabaseSnapshot,
    onSaveSettings: (BusinessSettings) -> Unit,
    onResetDemoData: () -> Unit,
    onClearAllRecords: () -> Unit,
    onExportJson: () -> String
) {
    val context = LocalContext.current
    val s = snapshot.settings

    var companyName by remember(s) { mutableStateOf(s.companyName) }
    var tagline by remember(s) { mutableStateOf(s.tagline) }
    var address by remember(s) { mutableStateOf(s.address) }
    var phone by remember(s) { mutableStateOf(s.phone) }
    var email by remember(s) { mutableStateOf(s.email) }
    var taxId by remember(s) { mutableStateOf(s.taxId) }
    var currencySymbol by remember(s) { mutableStateOf(s.currencySymbol) }
    var defaultTax by remember(s) { mutableStateOf(s.defaultTaxPercent.toString()) }
    var activeMonth by remember(s) { mutableStateOf(s.activeMonth) }
    var activeFiscalYear by remember(s) { mutableStateOf(s.activeFiscalYear) }
    var darkMode by remember(s) { mutableStateOf(s.darkMode) }

    var confirmResetDialog by remember { mutableStateOf(false) }
    var confirmClearDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Settings",
                subtitle = "Practice profile, preferences, and local prototype storage"
            )
        }

        // Prototype Limitation Disclaimer Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyPrimary.copy(alpha = 0.06f)),
                border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = TealAccent)
                        Text("Prototype Scope & Zero-Cost Notice", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    }
                    Text(
                        "All records are persisted locally on this device only. This initial prototype does NOT provide secure multi-user access, cloud document storage, external API integrations, or production-certified statutory accounting.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Practice Profile Form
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
                        LabeledTextField(phone, { phone = it }, "Phone", modifier = Modifier.weight(1f))
                        LabeledTextField(email, { email = it }, "Email", modifier = Modifier.weight(1f))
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
                        LabeledTextField(defaultTax, { defaultTax = it }, "Default Tax %", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        LabeledTextField(activeMonth, { activeMonth = it }, "Active Month", modifier = Modifier.weight(1f))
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
                                onSaveSettings(
                                    s.copy(darkMode = it)
                                )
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
                                    taxId = taxId.trim(),
                                    currencySymbol = currencySymbol,
                                    defaultTaxPercent = defaultTax.toDoubleOrNull() ?: 18.0,
                                    darkMode = darkMode,
                                    activeMonth = activeMonth.trim().ifBlank { "2026-12" },
                                    activeFiscalYear = activeFiscalYear.trim().ifBlank { "FY 2026-27" }
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("save_settings_button")
                    ) {
                        Text("Save Profile & Preferences")
                    }
                }
            }
        }

        // Local Storage & Demo Data Controls
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Local Device Storage & Demo Data", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Clients: ${snapshot.clients.size} • Docs: ${snapshot.documents.size} • Tasks: ${snapshot.workTasks.size} • Vouchers: ${snapshot.accountingEntries.size} • Invoices: ${snapshot.invoices.size} • Payments: ${snapshot.payments.size}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { confirmResetDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("reset_demo_button")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Demo Data")
                        }
                        OutlinedButton(
                            onClick = {
                                val json = onExportJson()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Premam_Endeavor_BMS_Backup.json")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Local JSON Snapshot"))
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
                    }
                    TextButton(
                        onClick = { confirmClearDialog = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = RoseDanger),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear All Records (Blank Slate)")
                    }
                }
            }
        }
    }

    if (confirmResetDialog) {
        AlertDialog(
            onDismissRequest = { confirmResetDialog = false },
            title = { Text("Restore Demo Data?") },
            text = { Text("This replaces current local records with the Premam Endeavor realistic DEMO DATA seed.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetDemoData()
                        confirmResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent)
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (confirmClearDialog) {
        AlertDialog(
            onDismissRequest = { confirmClearDialog = false },
            title = { Text("Clear All Records?") },
            text = { Text("All clients, invoices, tasks, and budgets stored locally will be cleared.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllRecords()
                        confirmClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) { Text("Clear All", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDialog = false }) { Text("Cancel") }
            }
        )
    }
}
