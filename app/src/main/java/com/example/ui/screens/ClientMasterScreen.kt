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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppDatabaseSnapshot
import com.example.data.ClientRecord
import com.example.security.InputValidators
import com.example.ui.Formatters
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ClientMasterScreen(
    snapshot: AppDatabaseSnapshot,
    onSaveClient: (ClientRecord) -> Unit,
    onDeleteClient: (String) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var editingClient by remember { mutableStateOf<ClientRecord?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var viewingClient by remember { mutableStateOf<ClientRecord?>(null) }
    var pendingDeleteClient by remember { mutableStateOf<ClientRecord?>(null) }

    val filtered = remember(snapshot.clients, search, statusFilter) {
        snapshot.clients.filter { c ->
            val matchesStatus = statusFilter == "All" || c.status.equals(statusFilter, ignoreCase = true)
            val q = search.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                c.businessName.lowercase().contains(q) ||
                c.code.lowercase().contains(q) ||
                c.contactPerson.lowercase().contains(q) ||
                c.gstinPan.lowercase().contains(q) ||
                c.serviceType.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    val totalRetainers = snapshot.clients.filter { it.status != "Inactive" }.sumOf { it.monthlyRetainer }
    val totalOutstanding = snapshot.invoices.sumOf { it.balanceDue }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Client Master",
                subtitle = "${snapshot.clients.size} clients • Monthly Retainer Book: ${Formatters.formatCurrency(totalRetainers, sym)}",
                actionLabel = "Add Client",
                actionTag = "add_client_button",
                onActionClick = {
                    editingClient = null
                    showForm = true
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Active & Retainer",
                    value = "${snapshot.clients.count { it.status != "Inactive" }}",
                    subtitle = "of ${snapshot.clients.size} total records",
                    icon = Icons.Default.Business,
                    accentColor = TealAccent,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Total Receivable",
                    value = Formatters.formatCompactCurrency(totalOutstanding, sym),
                    subtitle = "Across all client invoices",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SearchAndFilterBar(
                searchQuery = search,
                onSearchChange = { search = it },
                searchPlaceholder = "Search client name, code, GSTIN, or contact...",
                filterOptions = listOf("All", "Retainer", "Active", "Inactive"),
                selectedFilter = statusFilter,
                onFilterSelected = { statusFilter = it },
                searchTag = "client_search_input"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching clients",
                    message = "Try adjusting your search filter or add a new client record.",
                    actionLabel = "Add Client",
                    onAction = {
                        editingClient = null
                        showForm = true
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { client ->
                val clientInvoices = snapshot.invoices.filter { it.clientId == client.id }
                val billed = clientInvoices.sumOf { it.grandTotal }
                val balance = clientInvoices.sumOf { it.balanceDue }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_card_${client.code}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp),
                    onClick = { viewingClient = client }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "${client.code} • ${client.businessName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${client.contactPerson} • ${client.phone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(client.status)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "GSTIN/PAN: ${client.gstinPan}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = client.serviceType,
                                style = MaterialTheme.typography.labelSmall,
                                color = TealAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Column {
                                    Text("Retainer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        Formatters.formatCurrency(client.monthlyRetainer, sym),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                                    )
                                }
                                Column {
                                    Text("Billed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        Formatters.formatCurrency(billed, sym),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                                    )
                                }
                                Column {
                                    Text("Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        Formatters.formatCurrency(balance, sym),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        color = if (balance > 0) RoseDanger else EmeraldSuccess
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { viewingClient = client }) {
                                    Icon(Icons.Default.Visibility, contentDescription = "View client", tint = NavyPrimary)
                                }
                                IconButton(onClick = {
                                    editingClient = client
                                    showForm = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit client", tint = TealAccent)
                                }
                                IconButton(onClick = { pendingDeleteClient = client }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete client", tint = RoseDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ClientFormDialog(
            initial = editingClient,
            nextCode = "CL-${String.format("%03d", snapshot.clients.size + 1)}",
            onDismiss = { showForm = false },
            onSave = {
                onSaveClient(it)
                showForm = false
            }
        )
    }

    viewingClient?.let { client ->
        ClientDetailDialog(
            client = client,
            snapshot = snapshot,
            onDismiss = { viewingClient = null },
            onEdit = {
                viewingClient = null
                editingClient = client
                showForm = true
            }
        )
    }

    pendingDeleteClient?.let { client ->
        ConfirmDeleteDialog(
            title = "Delete Client Record?",
            message = "Remove ${client.businessName} (${client.code}) from Client Master? Existing invoices and ledger history remain intact.",
            confirmLabel = "Delete Client",
            onDismiss = { pendingDeleteClient = null },
            onConfirm = {
                onDeleteClient(client.id)
                pendingDeleteClient = null
            }
        )
    }
}

@Composable
private fun ClientFormDialog(
    initial: ClientRecord?,
    nextCode: String,
    onDismiss: () -> Unit,
    onSave: (ClientRecord) -> Unit
) {
    var code by remember { mutableStateOf(initial?.code ?: nextCode) }
    var businessName by remember { mutableStateOf(initial?.businessName ?: "") }
    var contactPerson by remember { mutableStateOf(initial?.contactPerson ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var gstinPan by remember { mutableStateOf(initial?.gstinPan ?: "") }
    var serviceType by remember { mutableStateOf(initial?.serviceType ?: "") }
    var retainerText by remember { mutableStateOf(initial?.monthlyRetainer?.toInt()?.toString() ?: "") }
    var status by remember { mutableStateOf(initial?.status ?: "Active") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val phoneValid = InputValidators.isValidOptionalPhone(phone)
    val emailValid = InputValidators.isValidOptionalEmail(email)
    val retainerValid = InputValidators.isValidNonNegativeNumber(retainerText)

    FormDialogShell(
        title = if (initial == null) "Add New Client" else "Edit Client",
        confirmLabel = "Save Client",
        confirmEnabled = businessName.isNotBlank() &&
            contactPerson.isNotBlank() &&
            phoneValid &&
            emailValid &&
            retainerValid,
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                ClientRecord(
                    id = initial?.id ?: Formatters.newId("cl"),
                    code = code.ifBlank { nextCode },
                    businessName = businessName.trim(),
                    contactPerson = contactPerson.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    gstinPan = gstinPan.trim().uppercase(),
                    serviceType = serviceType.trim(),
                    monthlyRetainer = retainerText.toDoubleOrNull() ?: 0.0,
                    status = status,
                    address = address.trim(),
                    notes = notes.trim()
                )
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(code, { code = it }, "Client Code", modifier = Modifier.weight(0.4f))
            DropdownSelectorField(
                label = "Status",
                selectedValue = status,
                options = listOf("Retainer", "Active", "Inactive"),
                onOptionSelected = { status = it },
                modifier = Modifier.weight(0.6f)
            )
        }
        LabeledTextField(businessName, { businessName = it }, "Business / Legal Name *", testTag = "client_name_input")
        LabeledTextField(contactPerson, { contactPerson = it }, "Primary Contact Person *", testTag = "client_contact_input")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(
                phone,
                { phone = it },
                "Phone",
                modifier = Modifier.weight(1f),
                isError = !phoneValid,
                supportingText = if (!phoneValid) "Enter 7+ digits" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            LabeledTextField(
                email,
                { email = it },
                "Email",
                modifier = Modifier.weight(1f),
                isError = !emailValid,
                supportingText = if (!emailValid) "Invalid email" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(gstinPan, { gstinPan = it }, "GSTIN / PAN", modifier = Modifier.weight(1f))
            LabeledTextField(
                retainerText,
                { retainerText = it },
                "Monthly Retainer",
                modifier = Modifier.weight(1f),
                isError = !retainerValid,
                supportingText = if (!retainerValid) "Must be ≥ 0" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        LabeledTextField(serviceType, { serviceType = it }, "Engagement / Service Type")
        LabeledTextField(address, { address = it }, "Registered Address", singleLine = false, maxLines = 2)
        LabeledTextField(notes, { notes = it }, "Internal Notes", singleLine = false, maxLines = 2)
    }
}

@Composable
private fun ClientDetailDialog(
    client: ClientRecord,
    snapshot: AppDatabaseSnapshot,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    val docs = snapshot.documents.filter { it.clientId == client.id }
    val tasks = snapshot.workTasks.filter { it.clientId == client.id }
    val invoices = snapshot.invoices.filter { it.clientId == client.id }
    val billed = invoices.sumOf { it.grandTotal }
    val collected = invoices.sumOf { it.paidAmount }
    val balance = invoices.sumOf { it.balanceDue }

    FormDialogShell(
        title = "${client.code} • ${client.businessName}",
        confirmLabel = "Edit Client",
        onDismiss = onDismiss,
        onConfirm = onEdit
    ) {
        StatusPill(client.status)
        Text("Contact: ${client.contactPerson}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text("Phone: ${client.phone}  |  Email: ${client.email}", style = MaterialTheme.typography.bodySmall)
        Text("GSTIN / PAN: ${client.gstinPan}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
        Text("Service Scope: ${client.serviceType}", style = MaterialTheme.typography.bodySmall)
        Text("Address: ${client.address.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
        if (client.notes.isNotBlank()) {
            Text("Notes: ${client.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider()
        Text("Account & Engagement Summary", style = MaterialTheme.typography.titleSmall)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Monthly Retainer", style = MaterialTheme.typography.bodySmall)
            Text(Formatters.formatCurrency(client.monthlyRetainer, sym), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total Billed (${invoices.size} invoices)", style = MaterialTheme.typography.bodySmall)
            Text(Formatters.formatCurrency(billed, sym), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Collected", style = MaterialTheme.typography.bodySmall)
            Text(Formatters.formatCurrency(collected, sym), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = EmeraldSuccess)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Outstanding Balance", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Text(Formatters.formatCurrency(balance, sym), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = if (balance > 0) RoseDanger else EmeraldSuccess)
        }
        Text("Registered Documents: ${docs.size}  •  Work Tasks: ${tasks.size}", style = MaterialTheme.typography.labelMedium, color = TealAccent)
    }
}
