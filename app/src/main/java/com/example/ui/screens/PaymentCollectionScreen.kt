package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppDatabaseSnapshot
import com.example.data.PaymentRecord
import com.example.security.InputValidators
import com.example.ui.Formatters
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun PaymentCollectionScreen(
    snapshot: AppDatabaseSnapshot,
    onRecordPayment: (PaymentRecord, Boolean) -> Unit,
    onDeletePayment: (String) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    var search by remember { mutableStateOf("") }
    var modeFilter by remember { mutableStateOf("All") }
    var showForm by remember { mutableStateOf(false) }
    var preselectedInvoiceId by remember { mutableStateOf<String?>(null) }
    var pendingDeletePayment by remember { mutableStateOf<PaymentRecord?>(null) }

    val totalCollected = snapshot.payments.sumOf { it.amount }
    val totalOutstanding = snapshot.invoices.sumOf { it.balanceDue }
    val openInvoices = snapshot.invoices.filter { it.balanceDue > 0.0 }

    val filtered = remember(snapshot.payments, snapshot.clients, search, modeFilter) {
        snapshot.payments.filter { p ->
            val clientName = snapshot.clients.find { it.id == p.clientId }?.businessName.orEmpty()
            val matchesMode = modeFilter == "All" || p.mode == modeFilter
            val q = search.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                p.receiptNo.lowercase().contains(q) ||
                p.referenceNo.lowercase().contains(q) ||
                clientName.lowercase().contains(q)
            matchesMode && matchesQuery
        }.sortedByDescending { it.paymentDate }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Payment Collection",
                subtitle = "Record customer receipts & auto-reconcile outstanding balances",
                actionLabel = "Record Payment",
                actionTag = "record_payment_button",
                onActionClick = {
                    preselectedInvoiceId = null
                    showForm = true
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Total Collected",
                    value = Formatters.formatCompactCurrency(totalCollected, sym),
                    subtitle = "${snapshot.payments.size} receipts logged",
                    icon = Icons.Default.Payments,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Outstanding Due",
                    value = Formatters.formatCompactCurrency(totalOutstanding, sym),
                    subtitle = "${openInvoices.size} pending invoices",
                    icon = Icons.Default.WarningAmber,
                    accentColor = AmberWarning,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Open Invoices Ready for Quick Collection
        if (openInvoices.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Outstanding Invoices — Quick Collect", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                        openInvoices.forEach { inv ->
                            val clientName = snapshot.clients.find { it.id == inv.clientId }?.businessName ?: "Client"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        "${inv.invoiceNo} • $clientName",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "Balance: ${Formatters.formatCurrency(inv.balanceDue, sym)} • Due ${inv.dueDate}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = RoseDanger
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        preselectedInvoiceId = inv.id
                                        showForm = true
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                ) {
                                    Text("Collect")
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        item {
            SearchAndFilterBar(
                searchQuery = search,
                onSearchChange = { search = it },
                searchPlaceholder = "Search receipt #, UTR ref, or client...",
                filterOptions = listOf("All", "NEFT/RTGS", "UPI", "Cheque", "Card", "Cash"),
                selectedFilter = modeFilter,
                onFilterSelected = { modeFilter = it },
                searchTag = "payment_search_input"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No payment receipts",
                    message = "Record a payment to automatically reduce invoice & client balances.",
                    actionLabel = "Record Payment",
                    onAction = { showForm = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { pay ->
                val clientName = snapshot.clients.find { it.id == pay.clientId }?.businessName ?: "Client"
                val invNo = snapshot.invoices.find { it.id == pay.invoiceId }?.invoiceNo ?: "On-Account"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "${pay.receiptNo} • $clientName",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Invoice: $invNo • Mode: ${pay.mode} • ${pay.paymentDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (pay.referenceNo.isNotBlank()) {
                                Text(
                                    "Ref: ${pay.referenceNo}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = TealAccent
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                Formatters.formatCurrency(pay.amount, sym),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldSuccess
                            )
                            IconButton(onClick = { pendingDeletePayment = pay }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Reverse payment", tint = RoseDanger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        RecordPaymentDialog(
            snapshot = snapshot,
            preselectedInvoiceId = preselectedInvoiceId,
            onDismiss = { showForm = false },
            onSave = { payment, postToAccounting ->
                onRecordPayment(payment, postToAccounting)
                showForm = false
            }
        )
    }

    pendingDeletePayment?.let { pay ->
        ConfirmDeleteDialog(
            title = "Reverse & Delete Payment?",
            message = "Reverse receipt ${pay.receiptNo} for ${Formatters.formatCurrency(pay.amount, sym)} and update linked invoice balance?",
            confirmLabel = "Reverse Payment",
            onDismiss = { pendingDeletePayment = null },
            onConfirm = {
                onDeletePayment(pay.id)
                pendingDeletePayment = null
            }
        )
    }
}

@Composable
private fun RecordPaymentDialog(
    snapshot: AppDatabaseSnapshot,
    preselectedInvoiceId: String?,
    onDismiss: () -> Unit,
    onSave: (PaymentRecord, Boolean) -> Unit
) {
    val openInvoices = snapshot.invoices.filter { it.balanceDue > 0.0 }
    val preInvoice = snapshot.invoices.find { it.id == preselectedInvoiceId }

    val initialClientIdx = preInvoice?.let { inv ->
        snapshot.clients.indexOfFirst { it.id == inv.clientId }.coerceAtLeast(0)
    } ?: 0

    var selectedClientIdx by remember { mutableStateOf(initialClientIdx) }
    var selectedInvoiceId by remember { mutableStateOf(preselectedInvoiceId) }
    var amountText by remember { mutableStateOf(preInvoice?.balanceDue?.toInt()?.toString() ?: "") }
    var paymentDate by remember { mutableStateOf(Formatters.todayIso()) }
    var mode by remember { mutableStateOf("NEFT/RTGS") }
    var referenceNo by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var postToAccounting by remember { mutableStateOf(true) }

    val clientOptions = snapshot.clients.map { "${it.code} - ${it.businessName}" }
    val selectedClient = snapshot.clients.getOrNull(selectedClientIdx)
    val clientOpenInvoices = openInvoices.filter { it.clientId == selectedClient?.id }
    val invoiceOptions = listOf("On-Account (No specific invoice)") + clientOpenInvoices.map {
        "${it.invoiceNo} (Due ${Formatters.formatCurrency(it.balanceDue, snapshot.settings.currencySymbol)})"
    }
    val currentInvDisplay = clientOpenInvoices.find { it.id == selectedInvoiceId }?.let {
        "${it.invoiceNo} (Due ${Formatters.formatCurrency(it.balanceDue, snapshot.settings.currencySymbol)})"
    } ?: invoiceOptions.first()

    val amountValid = InputValidators.isValidPositiveNumber(amountText)
    val dateValid = InputValidators.isValidIsoDate(paymentDate)

    FormDialogShell(
        title = "Record Payment Receipt",
        confirmLabel = "Post Payment",
        confirmEnabled = selectedClient != null && amountValid && dateValid,
        onDismiss = onDismiss,
        onConfirm = {
            val client = selectedClient ?: return@FormDialogShell
            val amt = amountText.toDoubleOrNull() ?: 0.0
            onSave(
                PaymentRecord(
                    id = Formatters.newId("pay"),
                    receiptNo = "RCPT-${String.format("%03d", snapshot.payments.size + 1)}",
                    clientId = client.id,
                    invoiceId = selectedInvoiceId,
                    amount = amt,
                    paymentDate = paymentDate.trim(),
                    mode = mode,
                    referenceNo = referenceNo.trim(),
                    notes = notes.trim()
                ),
                postToAccounting
            )
        }
    ) {
        if (clientOptions.isNotEmpty()) {
            DropdownSelectorField(
                label = "Client",
                selectedValue = clientOptions[selectedClientIdx],
                options = clientOptions,
                onOptionSelected = { chosen ->
                    selectedClientIdx = clientOptions.indexOf(chosen).coerceAtLeast(0)
                    selectedInvoiceId = null
                }
            )
        }
        DropdownSelectorField(
            label = "Link to Open Invoice",
            selectedValue = currentInvDisplay,
            options = invoiceOptions,
            onOptionSelected = { chosen ->
                val idx = invoiceOptions.indexOf(chosen)
                if (idx <= 0) {
                    selectedInvoiceId = null
                } else {
                    val inv = clientOpenInvoices[idx - 1]
                    selectedInvoiceId = inv.id
                    if (amountText.isBlank()) {
                        amountText = inv.balanceDue.toInt().toString()
                    }
                }
            }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(
                amountText,
                { amountText = it },
                "Amount Received *",
                modifier = Modifier.weight(1f),
                isError = amountText.isNotBlank() && !amountValid,
                supportingText = if (amountText.isNotBlank() && !amountValid) "Enter > 0" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                testTag = "payment_amount_input"
            )
            LabeledTextField(
                paymentDate,
                { paymentDate = it },
                "Date (YYYY-MM-DD)",
                modifier = Modifier.weight(1f),
                isError = !dateValid,
                supportingText = if (!dateValid) "Use YYYY-MM-DD" else null
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DropdownSelectorField(
                label = "Payment Mode",
                selectedValue = mode,
                options = listOf("NEFT/RTGS", "UPI", "Cheque", "Card", "Cash"),
                onOptionSelected = { mode = it },
                modifier = Modifier.weight(1f)
            )
            LabeledTextField(referenceNo, { referenceNo = it }, "UTR / Ref #", modifier = Modifier.weight(1f))
        }
        LabeledTextField(notes, { notes = it }, "Notes", singleLine = false, maxLines = 2)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(checked = postToAccounting, onCheckedChange = { postToAccounting = it })
            Text("Also record Income entry in Accounting ledger", style = MaterialTheme.typography.bodySmall)
        }
    }
}
