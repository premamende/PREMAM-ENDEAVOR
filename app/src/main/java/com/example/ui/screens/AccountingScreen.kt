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
import com.example.data.AccountingEntry
import com.example.data.AppDatabaseSnapshot
import com.example.security.InputValidators
import com.example.ui.Formatters
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AccountingScreen(
    snapshot: AppDatabaseSnapshot,
    onSaveEntry: (AccountingEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    var search by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("All") }
    var editingEntry by remember { mutableStateOf<AccountingEntry?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDeleteEntry by remember { mutableStateOf<AccountingEntry?>(null) }

    val totalIncome = remember(snapshot.accountingEntries) {
        snapshot.accountingEntries.filter { it.type == "Income" }.sumOf { it.amount }
    }
    val totalExpense = remember(snapshot.accountingEntries) {
        snapshot.accountingEntries.filter { it.type == "Expense" }.sumOf { it.amount }
    }
    val netBalance = totalIncome - totalExpense

    val filtered = remember(snapshot.accountingEntries, search, typeFilter) {
        snapshot.accountingEntries.filter { e ->
            val matchesType = typeFilter == "All" || e.type == typeFilter
            val q = search.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                e.partyName.lowercase().contains(q) ||
                e.category.lowercase().contains(q) ||
                e.voucherNo.lowercase().contains(q) ||
                e.notes.lowercase().contains(q)
            matchesType && matchesQuery
        }.sortedByDescending { it.date }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Accounting Management",
                subtitle = "Income & expense ledger register (${snapshot.accountingEntries.size} vouchers)",
                actionLabel = "Add Voucher",
                actionTag = "add_accounting_button",
                onActionClick = {
                    editingEntry = null
                    showForm = true
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Total Income",
                    value = Formatters.formatCompactCurrency(totalIncome, sym),
                    subtitle = "${snapshot.accountingEntries.count { it.type == "Income" }} credits",
                    icon = Icons.Default.ArrowDownward,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Total Expense",
                    value = Formatters.formatCompactCurrency(totalExpense, sym),
                    subtitle = "${snapshot.accountingEntries.count { it.type == "Expense" }} debits",
                    icon = Icons.Default.ArrowUpward,
                    accentColor = RoseDanger,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Net Surplus",
                    value = Formatters.formatCompactCurrency(netBalance, sym),
                    subtitle = if (netBalance >= 0) "Positive margin" else "Deficit",
                    icon = Icons.Default.AccountBalance,
                    accentColor = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SearchAndFilterBar(
                searchQuery = search,
                onSearchChange = { search = it },
                searchPlaceholder = "Search party, ledger category, or voucher #...",
                filterOptions = listOf("All", "Income", "Expense"),
                selectedFilter = typeFilter,
                onFilterSelected = { typeFilter = it },
                searchTag = "accounting_search_input"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No accounting vouchers",
                    message = "Record an income receipt or operating expense voucher.",
                    actionLabel = "Record Entry",
                    onAction = {
                        editingEntry = null
                        showForm = true
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                val isIncome = entry.type == "Income"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = entry.partyName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${entry.category} • ${entry.voucherNo}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = (if (isIncome) "+" else "-") + Formatters.formatCurrency(entry.amount, sym),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isIncome) EmeraldSuccess else RoseDanger
                                )
                                StatusPill(entry.type)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${entry.date} • ${entry.paymentMode}" +
                                    if (entry.notes.isNotBlank()) " • ${entry.notes}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row {
                                IconButton(onClick = {
                                    editingEntry = entry
                                    showForm = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit voucher", tint = TealAccent)
                                }
                                IconButton(onClick = { pendingDeleteEntry = entry }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete voucher", tint = RoseDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AccountingFormDialog(
            snapshot = snapshot,
            initial = editingEntry,
            onDismiss = { showForm = false },
            onSave = {
                onSaveEntry(it)
                showForm = false
            }
        )
    }

    pendingDeleteEntry?.let { entry ->
        ConfirmDeleteDialog(
            title = "Delete Accounting Voucher?",
            message = "Delete ${entry.voucherNo} (${entry.partyName}) for ${Formatters.formatCurrency(entry.amount, sym)}?",
            confirmLabel = "Delete Voucher",
            onDismiss = { pendingDeleteEntry = null },
            onConfirm = {
                onDeleteEntry(entry.id)
                pendingDeleteEntry = null
            }
        )
    }
}

@Composable
private fun AccountingFormDialog(
    snapshot: AppDatabaseSnapshot,
    initial: AccountingEntry?,
    onDismiss: () -> Unit,
    onSave: (AccountingEntry) -> Unit
) {
    var type by remember { mutableStateOf(initial?.type ?: "Expense") }
    var date by remember { mutableStateOf(initial?.date ?: Formatters.todayIso()) }
    var category by remember {
        mutableStateOf(
            initial?.category ?: if (type == "Income") "Retainer Fees" else "Software & Cloud Tools"
        )
    }
    var partyName by remember { mutableStateOf(initial?.partyName ?: "") }
    var paymentMode by remember { mutableStateOf(initial?.paymentMode ?: "NEFT/RTGS") }
    var amountText by remember { mutableStateOf(initial?.amount?.toInt()?.toString() ?: "") }
    var voucherNo by remember {
        mutableStateOf(
            initial?.voucherNo ?: "VCH-${String.format("%03d", snapshot.accountingEntries.size + 1)}"
        )
    }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val incomeCategories = listOf("Retainer Fees", "Tax & Audit Fees", "Invoice Collection", "Advisory Fees", "Other Income")
    val expenseCategories = listOf("Staff Salaries", "Office Rent", "Software & Cloud Tools", "Utilities & Telecom", "Client Travel & Conveyance", "Marketing & Client Hospitality", "Operating Expenses")

    val dateValid = InputValidators.isValidIsoDate(date)
    val amountValid = InputValidators.isValidPositiveNumber(amountText)

    FormDialogShell(
        title = if (initial == null) "Record Accounting Voucher" else "Edit Voucher",
        confirmLabel = "Save Entry",
        confirmEnabled = partyName.isNotBlank() && dateValid && amountValid,
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                AccountingEntry(
                    id = initial?.id ?: Formatters.newId("acc"),
                    date = date.trim(),
                    type = type,
                    category = category,
                    partyName = partyName.trim(),
                    clientId = initial?.clientId,
                    paymentMode = paymentMode,
                    amount = amountText.toDoubleOrNull() ?: 0.0,
                    voucherNo = voucherNo.trim(),
                    notes = notes.trim()
                )
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DropdownSelectorField(
                label = "Entry Type",
                selectedValue = type,
                options = listOf("Income", "Expense"),
                onOptionSelected = {
                    type = it
                    category = if (it == "Income") incomeCategories.first() else expenseCategories.first()
                },
                modifier = Modifier.weight(1f)
            )
            LabeledTextField(
                date,
                { date = it },
                "Date (YYYY-MM-DD)",
                modifier = Modifier.weight(1f),
                isError = !dateValid,
                supportingText = if (!dateValid) "Use YYYY-MM-DD" else null
            )
        }
        DropdownSelectorField(
            label = "Ledger Category",
            selectedValue = category,
            options = if (type == "Income") incomeCategories else expenseCategories,
            onOptionSelected = { category = it }
        )
        LabeledTextField(partyName, { partyName = it }, "Party / Vendor / Client Name *", testTag = "acc_party_input")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(
                amountText,
                { amountText = it },
                "Amount *",
                modifier = Modifier.weight(1f),
                isError = amountText.isNotBlank() && !amountValid,
                supportingText = if (amountText.isNotBlank() && !amountValid) "Enter > 0" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                testTag = "acc_amount_input"
            )
            DropdownSelectorField(
                label = "Payment Mode",
                selectedValue = paymentMode,
                options = listOf("NEFT/RTGS", "UPI", "Card", "Cheque", "Cash"),
                onOptionSelected = { paymentMode = it },
                modifier = Modifier.weight(1f)
            )
        }
        LabeledTextField(voucherNo, { voucherNo = it }, "Voucher / Ref No.")
        LabeledTextField(notes, { notes = it }, "Narration / Notes", singleLine = false, maxLines = 2)
    }
}
