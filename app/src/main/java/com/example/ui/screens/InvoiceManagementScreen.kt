package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppDatabaseSnapshot
import com.example.data.InvoiceItem
import com.example.data.InvoiceRecord
import com.example.security.InputValidators
import com.example.ui.Formatters
import com.example.ui.PrintHelper
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun InvoiceManagementScreen(
    snapshot: AppDatabaseSnapshot,
    onSaveInvoice: (InvoiceRecord) -> Unit,
    onDeleteInvoice: (String) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var editingInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var previewInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }
    var pendingDeleteInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }

    val totalInvoiced = snapshot.invoices.sumOf { it.grandTotal }
    val totalCollected = snapshot.invoices.sumOf { it.paidAmount }
    val totalBalance = snapshot.invoices.sumOf { it.balanceDue }

    val filtered = remember(snapshot.invoices, snapshot.clients, search, statusFilter) {
        snapshot.invoices.filter { inv ->
            val clientName = snapshot.clients.find { it.id == inv.clientId }?.businessName.orEmpty()
            val matchesStatus = statusFilter == "All" || inv.status == statusFilter
            val q = search.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                inv.invoiceNo.lowercase().contains(q) ||
                clientName.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Invoice Management",
                subtitle = "${snapshot.invoices.size} invoices • Tap print icon for printable tax invoice",
                actionLabel = "New Invoice",
                actionTag = "add_invoice_button",
                onActionClick = {
                    editingInvoice = null
                    showForm = true
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Billed",
                    value = Formatters.formatCompactCurrency(totalInvoiced, sym),
                    subtitle = "${snapshot.invoices.size} invoices",
                    icon = Icons.Default.ReceiptLong,
                    accentColor = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Collected",
                    value = Formatters.formatCompactCurrency(totalCollected, sym),
                    subtitle = "Settled amount",
                    icon = Icons.Default.CheckCircle,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Balance Due",
                    value = Formatters.formatCompactCurrency(totalBalance, sym),
                    subtitle = "Open receivables",
                    icon = Icons.Default.Schedule,
                    accentColor = RoseDanger,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SearchAndFilterBar(
                searchQuery = search,
                onSearchChange = { search = it },
                searchPlaceholder = "Search invoice # or client name...",
                filterOptions = listOf("All", "Paid", "Partial", "Sent", "Overdue", "Draft"),
                selectedFilter = statusFilter,
                onFilterSelected = { statusFilter = it },
                searchTag = "invoice_search_input"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching invoices",
                    message = "Create a new itemized client invoice with automatic tax calculation.",
                    actionLabel = "Create Invoice",
                    onAction = {
                        editingInvoice = null
                        showForm = true
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { inv ->
                val clientName = snapshot.clients.find { it.id == inv.clientId }?.businessName ?: "Client"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp),
                    onClick = { previewInvoice = inv }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "${inv.invoiceNo} • $clientName",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Issued: ${inv.issueDate} • Due: ${inv.dueDate} • ${inv.items.size} item(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(inv.status)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Column {
                                    Text("Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        Formatters.formatCurrency(inv.grandTotal, sym),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                                    )
                                }
                                Column {
                                    Text("Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        Formatters.formatCurrency(inv.paidAmount, sym),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        color = EmeraldSuccess
                                    )
                                }
                                Column {
                                    Text("Due", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        Formatters.formatCurrency(inv.balanceDue, sym),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        color = if (inv.balanceDue > 0) RoseDanger else EmeraldSuccess
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { previewInvoice = inv },
                                    modifier = Modifier.testTag("print_invoice_${inv.invoiceNo}")
                                ) {
                                    Icon(Icons.Default.Print, contentDescription = "Printable invoice layout", tint = NavyPrimary)
                                }
                                IconButton(onClick = {
                                    editingInvoice = inv
                                    showForm = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit invoice", tint = TealAccent)
                                }
                                IconButton(onClick = { pendingDeleteInvoice = inv }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete invoice", tint = RoseDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        InvoiceFormDialog(
            snapshot = snapshot,
            initial = editingInvoice,
            onDismiss = { showForm = false },
            onSave = {
                onSaveInvoice(it)
                showForm = false
            }
        )
    }

    previewInvoice?.let { inv ->
        PrintableInvoiceDialog(
            snapshot = snapshot,
            invoice = inv,
            onDismiss = { previewInvoice = null }
        )
    }

    pendingDeleteInvoice?.let { inv ->
        ConfirmDeleteDialog(
            title = "Delete Invoice?",
            message = "Delete ${inv.invoiceNo} (${Formatters.formatCurrency(inv.grandTotal, sym)})? This cannot be undone.",
            confirmLabel = "Delete Invoice",
            onDismiss = { pendingDeleteInvoice = null },
            onConfirm = {
                onDeleteInvoice(inv.id)
                pendingDeleteInvoice = null
            }
        )
    }
}

@Composable
private fun InvoiceFormDialog(
    snapshot: AppDatabaseSnapshot,
    initial: InvoiceRecord?,
    onDismiss: () -> Unit,
    onSave: (InvoiceRecord) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    val clientOptions = snapshot.clients.map { "${it.code} - ${it.businessName}" }
    val initialClientIdx = initial?.let { inv ->
        snapshot.clients.indexOfFirst { it.id == inv.clientId }.coerceAtLeast(0)
    } ?: 0

    var selectedClientIdx by remember { mutableStateOf(initialClientIdx) }
    var invoiceNo by remember { mutableStateOf(initial?.invoiceNo ?: "INV-${String.format("%03d", snapshot.invoices.size + 1)}") }
    var issueDate by remember { mutableStateOf(initial?.issueDate ?: Formatters.todayIso()) }
    var dueDate by remember { mutableStateOf(initial?.dueDate ?: Formatters.todayIso()) }
    var taxText by remember { mutableStateOf(initial?.taxPercent?.toString() ?: if (snapshot.settings.defaultTaxPercent > 0) snapshot.settings.defaultTaxPercent.toString() else "0") }
    var discountText by remember { mutableStateOf(initial?.discount?.toInt()?.toString() ?: "0") }
    var status by remember { mutableStateOf(initial?.status ?: "Sent") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    // User adds invoice line items
    var items by remember {
        mutableStateOf(initial?.items ?: emptyList())
    }
    var newDesc by remember { mutableStateOf("") }
    var newQty by remember { mutableStateOf("1") }
    var newRate by remember { mutableStateOf("") }

    val issueValid = InputValidators.isValidIsoDate(issueDate)
    val dueValid = InputValidators.isValidIsoDate(dueDate)
    val taxValid = InputValidators.isValidTaxPercent(taxText)
    val discountValid = InputValidators.isValidNonNegativeNumber(discountText)

    val subtotal = items.sumOf { it.lineTotal }
    val discount = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val taxPct = taxText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
    val grandTotal = ((subtotal - discount).coerceAtLeast(0.0)) * (1.0 + taxPct / 100.0)

    FormDialogShell(
        title = if (initial == null) "Create Tax Invoice" else "Edit Invoice",
        confirmLabel = "Save Invoice",
        confirmEnabled = snapshot.clients.isNotEmpty() &&
            invoiceNo.isNotBlank() &&
            items.isNotEmpty() &&
            issueValid &&
            dueValid &&
            taxValid &&
            discountValid,
        onDismiss = onDismiss,
        onConfirm = {
            val client = snapshot.clients.getOrNull(selectedClientIdx) ?: return@FormDialogShell
            onSave(
                InvoiceRecord(
                    id = initial?.id ?: Formatters.newId("inv"),
                    invoiceNo = invoiceNo.trim(),
                    clientId = client.id,
                    issueDate = issueDate.trim(),
                    dueDate = dueDate.trim(),
                    items = items,
                    taxPercent = taxPct,
                    discount = discount,
                    paidAmount = initial?.paidAmount ?: 0.0,
                    status = status,
                    notes = notes.trim()
                )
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
                }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(invoiceNo, { invoiceNo = it }, "Invoice No.", modifier = Modifier.weight(1f))
            DropdownSelectorField(
                label = "Status",
                selectedValue = status,
                options = listOf("Draft", "Sent", "Partial", "Paid", "Overdue"),
                onOptionSelected = { status = it },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(
                issueDate,
                { issueDate = it },
                "Issue Date",
                modifier = Modifier.weight(1f),
                isError = !issueValid,
                supportingText = if (!issueValid) "YYYY-MM-DD" else null
            )
            LabeledTextField(
                dueDate,
                { dueDate = it },
                "Due Date",
                modifier = Modifier.weight(1f),
                isError = !dueValid,
                supportingText = if (!dueValid) "YYYY-MM-DD" else null
            )
        }

        HorizontalDivider()
        Text("Line Items (${items.size})", style = MaterialTheme.typography.titleSmall)
        items.forEachIndexed { idx, item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.description, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text(
                        "${item.quantity} x ${Formatters.formatCurrency(item.rate, sym)} = ${Formatters.formatCurrency(item.lineTotal, sym)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { items = items.filterIndexed { i, _ -> i != idx } }) {
                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Remove line item", tint = RoseDanger)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LabeledTextField(newDesc, { newDesc = it }, "Add Item Description", modifier = Modifier.weight(1.4f))
            LabeledTextField(newQty, { newQty = it }, "Qty", modifier = Modifier.weight(0.5f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            LabeledTextField(newRate, { newRate = it }, "Rate", modifier = Modifier.weight(0.7f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        OutlinedButton(
            onClick = {
                val r = newRate.toDoubleOrNull() ?: 0.0
                val q = newQty.toDoubleOrNull() ?: 0.0
                if (newDesc.isNotBlank() && r > 0.0 && q > 0.0) {
                    items = items + InvoiceItem(newDesc.trim(), q, r)
                    newDesc = ""
                    newQty = "1"
                    newRate = ""
                }
            },
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Line Item")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(
                taxText,
                { taxText = it },
                "Tax % (0-100)",
                modifier = Modifier.weight(1f),
                isError = !taxValid,
                supportingText = if (!taxValid) "0–100" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            LabeledTextField(
                discountText,
                { discountText = it },
                "Discount",
                modifier = Modifier.weight(1f),
                isError = !discountValid,
                supportingText = if (!discountValid) "Must be ≥ 0" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        Text(
            "Estimated Grand Total: ${Formatters.formatCurrency(grandTotal, sym, 2)}",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
            color = NavyPrimary
        )
        LabeledTextField(notes, { notes = it }, "Payment Terms / Notes", singleLine = false, maxLines = 2)
    }
}

@Composable
fun PrintableInvoiceDialog(
    snapshot: AppDatabaseSnapshot,
    invoice: InvoiceRecord,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val client = snapshot.clients.find { it.id == invoice.clientId }
    val sym = snapshot.settings.currencySymbol
    val s = snapshot.settings

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyPrimary)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Printable Tax Invoice Preview",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                val html = PrintHelper.buildInvoiceHtml(snapshot, invoice, client)
                                PrintHelper.printHtmlDocument(context, "Invoice_${invoice.invoiceNo}", html)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp).testTag("trigger_print_invoice")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print / PDF")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color.White)
                        }
                    }
                }

                // Paper Sheet Preview
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.companyName, style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                            if (s.tagline.isNotBlank()) {
                                Text(s.tagline, style = MaterialTheme.typography.bodySmall, color = TealAccent)
                            }
                            if (s.address.isNotBlank()) {
                                Text(s.address, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            if (s.taxId.isNotBlank()) {
                                Text("GSTIN: ${s.taxId}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = TextSecondary)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("TAX INVOICE", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                            Text(invoice.invoiceNo, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = TextPrimary)
                            Text("Issue: ${invoice.issueDate}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("Due: ${invoice.dueDate}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPill(invoice.status)
                        }
                    }

                    HorizontalDivider(thickness = 2.dp, color = NavyPrimary)

                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("BILL TO", style = MaterialTheme.typography.labelSmall, color = NavyPrimary)
                            Text(client?.businessName ?: "Client", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Attn: ${client?.contactPerson ?: "-"} • ${client?.address ?: "-"}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("GSTIN/PAN: ${client?.gstinPan ?: "-"}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = TextSecondary)
                        }
                    }

                    // Line items table
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NavyPrimary)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("Description", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.weight(2f))
                            Text("Qty", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.weight(0.5f))
                            Text("Amount", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.weight(1f))
                        }
                        invoice.items.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(2f))
                                Text("${item.quantity}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = TextSecondary, modifier = Modifier.weight(0.5f))
                                Text(Formatters.formatCurrency(item.lineTotal, sym, 2), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = TextPrimary, modifier = Modifier.weight(1f))
                            }
                            HorizontalDivider(color = SlateBorder)
                        }
                    }

                    // Totals
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Subtotal: ${Formatters.formatCurrency(invoice.subtotal, sym, 2)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = TextSecondary)
                        if (invoice.discount > 0) {
                            Text("Discount: -${Formatters.formatCurrency(invoice.discount, sym, 2)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = TextSecondary)
                        }
                        Text("Tax (${invoice.taxPercent}%): ${Formatters.formatCurrency(invoice.taxAmount, sym, 2)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = TextSecondary)
                        Text("Grand Total: ${Formatters.formatCurrency(invoice.grandTotal, sym, 2)}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = NavyPrimary)
                        Text("Paid: ${Formatters.formatCurrency(invoice.paidAmount, sym, 2)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = EmeraldSuccess)
                        Text("Balance Due: ${Formatters.formatCurrency(invoice.balanceDue, sym, 2)}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = if (invoice.balanceDue > 0) RoseDanger else EmeraldSuccess)
                    }

                    HorizontalDivider(color = SlateBorder)
                    Text(
                        "Generated locally by ${s.companyName} BMS.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}
