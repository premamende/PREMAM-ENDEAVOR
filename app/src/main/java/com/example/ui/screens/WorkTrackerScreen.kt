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
import com.example.data.WorkTask
import com.example.security.InputValidators
import com.example.ui.Formatters
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun WorkTrackerScreen(
    snapshot: AppDatabaseSnapshot,
    onSaveTask: (WorkTask) -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    val availableMonths = remember(snapshot.workTasks, snapshot.settings.activeMonth) {
        (snapshot.workTasks.map { it.month } + listOf(snapshot.settings.activeMonth, Formatters.currentMonthIso()))
            .distinct()
            .sortedDescending()
    }
    var selectedMonth by remember { mutableStateOf(snapshot.settings.activeMonth) }
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var editingTask by remember { mutableStateOf<WorkTask?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDeleteTask by remember { mutableStateOf<WorkTask?>(null) }

    val monthTasks = remember(snapshot.workTasks, selectedMonth) {
        snapshot.workTasks.filter { it.month == selectedMonth }
    }
    val completedCount = monthTasks.count { it.status == "Completed" }
    val completionPct = if (monthTasks.isNotEmpty()) (completedCount.toFloat() / monthTasks.size) else 0f

    val filtered = remember(monthTasks, snapshot.clients, search, statusFilter) {
        monthTasks.filter { task ->
            val clientName = snapshot.clients.find { it.id == task.clientId }?.businessName.orEmpty()
            val matchesStatus = statusFilter == "All" || task.status == statusFilter
            val q = search.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.serviceCategory.lowercase().contains(q) ||
                task.assignedTo.lowercase().contains(q) ||
                clientName.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    val statusCycle = listOf("Pending", "In Progress", "Under Review", "Completed")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Monthly Work Tracker",
                subtitle = "Assign deliverables & track compliance completion",
                actionLabel = "Add Task",
                actionTag = "add_work_task_button",
                onActionClick = {
                    editingTask = null
                    showForm = true
                }
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DropdownSelectorField(
                            label = "Work Month",
                            selectedValue = selectedMonth,
                            options = availableMonths,
                            onOptionSelected = { selectedMonth = it },
                            modifier = Modifier.width(170.dp)
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${(completionPct * 100).toInt()}% Complete",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TealAccent
                            )
                            Text(
                                text = "$completedCount of ${monthTasks.size} deliverables",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { completionPct },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = TealAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        item {
            SearchAndFilterBar(
                searchQuery = search,
                onSearchChange = { search = it },
                searchPlaceholder = "Search task, client, assignee, or service...",
                filterOptions = listOf("All", "Pending", "In Progress", "Under Review", "Completed"),
                selectedFilter = statusFilter,
                onFilterSelected = { statusFilter = it },
                searchTag = "work_search_input"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No tasks for $selectedMonth",
                    message = "Add monthly compliance, GST, payroll, or MIS deliverables for your clients.",
                    actionLabel = "Add Work Task",
                    onAction = {
                        editingTask = null
                        showForm = true
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                val clientName = snapshot.clients.find { it.id == task.clientId }?.businessName ?: "Client"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$clientName • ${task.serviceCategory}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TealAccent
                                )
                            }
                            StatusPill(task.priority)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Assignee: ${task.assignedTo} • Due: ${task.dueDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatCurrency(task.billingAmount, sym),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = NavyPrimary
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(task.status)
                                OutlinedButton(
                                    onClick = {
                                        val nextIdx = (statusCycle.indexOf(task.status) + 1) % statusCycle.size
                                        onUpdateStatus(task.id, statusCycle[nextIdx])
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                ) {
                                    Text("Advance Status", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingTask = task
                                    showForm = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit task", tint = TealAccent)
                                }
                                IconButton(onClick = { pendingDeleteTask = task }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete task", tint = RoseDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        WorkTaskDialog(
            snapshot = snapshot,
            defaultMonth = selectedMonth,
            initial = editingTask,
            onDismiss = { showForm = false },
            onSave = {
                onSaveTask(it)
                showForm = false
            }
        )
    }

    pendingDeleteTask?.let { task ->
        ConfirmDeleteDialog(
            title = "Delete Work Task?",
            message = "Delete '${task.title}' (${task.month}) from Monthly Work Tracker?",
            confirmLabel = "Delete Task",
            onDismiss = { pendingDeleteTask = null },
            onConfirm = {
                onDeleteTask(task.id)
                pendingDeleteTask = null
            }
        )
    }
}

@Composable
private fun WorkTaskDialog(
    snapshot: AppDatabaseSnapshot,
    defaultMonth: String,
    initial: WorkTask?,
    onDismiss: () -> Unit,
    onSave: (WorkTask) -> Unit
) {
    val clientOptions = snapshot.clients.map { "${it.code} - ${it.businessName}" }
    val initialClientIdx = initial?.let { t ->
        snapshot.clients.indexOfFirst { it.id == t.clientId }.coerceAtLeast(0)
    } ?: 0
    var selectedClientIdx by remember { mutableStateOf(initialClientIdx) }
    var month by remember { mutableStateOf(initial?.month ?: defaultMonth) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var serviceCategory by remember { mutableStateOf(initial?.serviceCategory ?: "GST Return") }
    var dueDate by remember { mutableStateOf(initial?.dueDate ?: Formatters.todayIso()) }
    var assignedTo by remember { mutableStateOf(initial?.assignedTo ?: "") }
    var priority by remember { mutableStateOf(initial?.priority ?: "Medium") }
    var billingText by remember { mutableStateOf(initial?.billingAmount?.toInt()?.toString() ?: "") }
    var status by remember { mutableStateOf(initial?.status ?: "Pending") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val monthValid = InputValidators.isValidMonth(month)
    val dueValid = InputValidators.isValidOptionalIsoDate(dueDate)
    val billingValid = InputValidators.isValidNonNegativeNumber(billingText)

    FormDialogShell(
        title = if (initial == null) "Add Monthly Work Task" else "Edit Work Task",
        confirmLabel = "Save Task",
        confirmEnabled = snapshot.clients.isNotEmpty() && title.isNotBlank() && monthValid && dueValid && billingValid,
        onDismiss = onDismiss,
        onConfirm = {
            val client = snapshot.clients.getOrNull(selectedClientIdx) ?: return@FormDialogShell
            onSave(
                WorkTask(
                    id = initial?.id ?: Formatters.newId("wt"),
                    clientId = client.id,
                    month = month.trim(),
                    title = title.trim(),
                    serviceCategory = serviceCategory,
                    dueDate = dueDate.trim(),
                    assignedTo = assignedTo.trim(),
                    priority = priority,
                    billingAmount = billingText.toDoubleOrNull() ?: 0.0,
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
        LabeledTextField(title, { title = it }, "Task Title *", testTag = "task_title_input")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(
                month,
                { month = it },
                "Month (YYYY-MM)",
                modifier = Modifier.weight(1f),
                isError = !monthValid,
                supportingText = if (!monthValid) "Use YYYY-MM" else null
            )
            LabeledTextField(
                dueDate,
                { dueDate = it },
                "Due Date (YYYY-MM-DD)",
                modifier = Modifier.weight(1f),
                isError = !dueValid,
                supportingText = if (!dueValid) "Use YYYY-MM-DD" else null
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DropdownSelectorField(
                label = "Service Category",
                selectedValue = serviceCategory,
                options = listOf("GST Return", "TDS Filing", "Bookkeeping", "Payroll", "Taxation", "MIS & Advisory", "Statutory Audit"),
                onOptionSelected = { serviceCategory = it },
                modifier = Modifier.weight(1f)
            )
            DropdownSelectorField(
                label = "Status",
                selectedValue = status,
                options = listOf("Pending", "In Progress", "Under Review", "Completed"),
                onOptionSelected = { status = it },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(assignedTo, { assignedTo = it }, "Assigned To", modifier = Modifier.weight(1f))
            DropdownSelectorField(
                label = "Priority",
                selectedValue = priority,
                options = listOf("High", "Medium", "Low"),
                onOptionSelected = { priority = it },
                modifier = Modifier.weight(0.7f)
            )
        }
        LabeledTextField(
            billingText,
            { billingText = it },
            "Billing Value",
            isError = !billingValid,
            supportingText = if (!billingValid) "Must be ≥ 0" else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        LabeledTextField(notes, { notes = it }, "Notes", singleLine = false, maxLines = 2)
    }
}
