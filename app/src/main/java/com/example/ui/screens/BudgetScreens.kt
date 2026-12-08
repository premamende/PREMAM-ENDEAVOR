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
import com.example.data.AnnualBudgetItem
import com.example.data.AppDatabaseSnapshot
import com.example.data.MonthlyBudgetItem
import com.example.security.InputValidators
import com.example.ui.Formatters
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun MonthlyBudgetScreen(
    snapshot: AppDatabaseSnapshot,
    onSaveBudget: (MonthlyBudgetItem) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onSyncFromAccounting: (String) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    val months = remember(snapshot.monthlyBudgets, snapshot.settings.activeMonth) {
        (snapshot.monthlyBudgets.map { it.month } + listOf(snapshot.settings.activeMonth, Formatters.currentMonthIso()))
            .distinct()
            .sortedDescending()
    }
    var selectedMonth by remember { mutableStateOf(snapshot.settings.activeMonth) }
    var editingItem by remember { mutableStateOf<MonthlyBudgetItem?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDeleteBudget by remember { mutableStateOf<MonthlyBudgetItem?>(null) }

    val monthItems = remember(snapshot.monthlyBudgets, selectedMonth) {
        snapshot.monthlyBudgets.filter { it.month == selectedMonth }
    }
    val totalPlanned = monthItems.sumOf { it.plannedAmount }
    val totalActual = monthItems.sumOf { it.actualAmount }
    val variance = totalPlanned - totalActual

    val chartData = remember(monthItems) {
        monthItems.map {
            BarPairData(
                label = it.category.split(" ").first(),
                primaryValue = it.plannedAmount,
                secondaryValue = it.actualAmount
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Monthly Budget",
                subtitle = "Compare planned vs actual operating expenses",
                actionLabel = "Add Category",
                actionTag = "add_monthly_budget_button",
                onActionClick = {
                    editingItem = null
                    showForm = true
                }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DropdownSelectorField(
                    label = "Budget Month",
                    selectedValue = selectedMonth,
                    options = months,
                    onOptionSelected = { selectedMonth = it },
                    modifier = Modifier.width(170.dp)
                )
                OutlinedButton(
                    onClick = { onSyncFromAccounting(selectedMonth) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Ledger Actuals")
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Planned",
                    value = Formatters.formatCompactCurrency(totalPlanned, sym),
                    subtitle = Formatters.formatMonthLabel(selectedMonth),
                    icon = Icons.Default.CalendarMonth,
                    accentColor = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Actual Spent",
                    value = Formatters.formatCompactCurrency(totalActual, sym),
                    subtitle = if (totalPlanned > 0) "${((totalActual / totalPlanned) * 100).toInt()}% utilized" else "0%",
                    icon = Icons.Default.Receipt,
                    accentColor = TealAccent,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Variance",
                    value = Formatters.formatCompactCurrency(variance, sym),
                    subtitle = if (variance >= 0) "Under budget" else "Over budget",
                    icon = Icons.Default.Balance,
                    accentColor = if (variance >= 0) EmeraldSuccess else RoseDanger,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (chartData.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Planned vs Actual Expense Comparison", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        GroupedBarChart(
                            data = chartData,
                            primaryLabel = "Planned",
                            secondaryLabel = "Actual",
                            primaryColor = NavyPrimary,
                            secondaryColor = TealAccent,
                            valueFormatter = { Formatters.formatCompactCurrency(it, sym) }
                        )
                    }
                }
            }
        }

        if (monthItems.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No budget lines for $selectedMonth",
                    message = "Add expense categories with planned & actual limits.",
                    actionLabel = "Add Budget Line",
                    onAction = {
                        editingItem = null
                        showForm = true
                    }
                )
            }
        } else {
            items(monthItems, key = { it.id }) { item ->
                val over = item.actualAmount > item.plannedAmount
                val ratio = if (item.plannedAmount > 0) (item.actualAmount / item.plannedAmount).toFloat().coerceIn(0f, 1f) else 0f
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.category, style = MaterialTheme.typography.titleSmall)
                                if (item.notes.isNotBlank()) {
                                    Text(item.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingItem = item
                                    showForm = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit budget", tint = TealAccent)
                                }
                                IconButton(onClick = { pendingDeleteBudget = item }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete budget", tint = RoseDanger)
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(7.dp),
                            color = if (over) RoseDanger else TealAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Planned: ${Formatters.formatCurrency(item.plannedAmount, sym)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily)
                            )
                            Text(
                                "Actual: ${Formatters.formatCurrency(item.actualAmount, sym)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = if (over) RoseDanger else NavyPrimary
                            )
                            Text(
                                "Var: ${Formatters.formatCurrency(item.variance, sym)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = if (item.variance >= 0) EmeraldSuccess else RoseDanger
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        MonthlyBudgetDialog(
            defaultMonth = selectedMonth,
            initial = editingItem,
            onDismiss = { showForm = false },
            onSave = {
                onSaveBudget(it)
                showForm = false
            }
        )
    }

    pendingDeleteBudget?.let { item ->
        ConfirmDeleteDialog(
            title = "Delete Monthly Budget Line?",
            message = "Delete '${item.category}' for ${item.month}?",
            confirmLabel = "Delete Line",
            onDismiss = { pendingDeleteBudget = null },
            onConfirm = {
                onDeleteBudget(item.id)
                pendingDeleteBudget = null
            }
        )
    }
}

@Composable
private fun MonthlyBudgetDialog(
    defaultMonth: String,
    initial: MonthlyBudgetItem?,
    onDismiss: () -> Unit,
    onSave: (MonthlyBudgetItem) -> Unit
) {
    var month by remember { mutableStateOf(initial?.month ?: defaultMonth) }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var plannedText by remember { mutableStateOf(initial?.plannedAmount?.toInt()?.toString() ?: "") }
    var actualText by remember { mutableStateOf(initial?.actualAmount?.toInt()?.toString() ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val monthValid = InputValidators.isValidMonth(month)
    val plannedValid = InputValidators.isValidPositiveNumber(plannedText)
    val actualValid = InputValidators.isValidNonNegativeNumber(actualText)

    FormDialogShell(
        title = if (initial == null) "Add Monthly Budget Line" else "Edit Monthly Budget",
        confirmLabel = "Save Budget",
        confirmEnabled = category.isNotBlank() && monthValid && plannedValid && actualValid,
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                MonthlyBudgetItem(
                    id = initial?.id ?: Formatters.newId("mb"),
                    month = month.trim(),
                    category = category.trim(),
                    plannedAmount = plannedText.toDoubleOrNull() ?: 0.0,
                    actualAmount = actualText.toDoubleOrNull() ?: 0.0,
                    notes = notes.trim()
                )
            )
        }
    ) {
        LabeledTextField(
            month,
            { month = it },
            "Month (YYYY-MM)",
            isError = !monthValid,
            supportingText = if (!monthValid) "Use YYYY-MM" else null
        )
        LabeledTextField(category, { category = it }, "Expense Category *", testTag = "budget_category_input")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(
                plannedText,
                { plannedText = it },
                "Planned Limit *",
                modifier = Modifier.weight(1f),
                isError = plannedText.isNotBlank() && !plannedValid,
                supportingText = if (plannedText.isNotBlank() && !plannedValid) "Enter > 0" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                testTag = "budget_planned_input"
            )
            LabeledTextField(
                actualText,
                { actualText = it },
                "Actual Spent",
                modifier = Modifier.weight(1f),
                isError = !actualValid,
                supportingText = if (!actualValid) "Must be ≥ 0" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        LabeledTextField(notes, { notes = it }, "Notes", singleLine = false, maxLines = 2)
    }
}

@Composable
fun AnnualBudgetScreen(
    snapshot: AppDatabaseSnapshot,
    onSaveAnnualBudget: (AnnualBudgetItem) -> Unit,
    onDeleteAnnualBudget: (String) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    val years = remember(snapshot.annualBudgets, snapshot.settings.activeFiscalYear) {
        (snapshot.annualBudgets.map { it.fiscalYear } + listOf(snapshot.settings.activeFiscalYear, Formatters.currentFiscalYear()))
            .distinct()
    }
    var selectedYear by remember { mutableStateOf(snapshot.settings.activeFiscalYear) }
    var editingItem by remember { mutableStateOf<AnnualBudgetItem?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDeleteAnnual by remember { mutableStateOf<AnnualBudgetItem?>(null) }

    val yearItems = remember(snapshot.annualBudgets, selectedYear) {
        snapshot.annualBudgets.filter { it.fiscalYear == selectedYear }
    }
    val totalPlanned = yearItems.sumOf { it.annualPlanned }
    val totalActualYtd = yearItems.sumOf { it.actualYtd }
    val remaining = totalPlanned - totalActualYtd

    val chartData = remember(yearItems) {
        yearItems.map {
            BarPairData(
                label = it.category.split(" ").first(),
                primaryValue = it.annualPlanned,
                secondaryValue = it.actualYtd
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Annual Budget",
                subtitle = "Quarterly fiscal plan vs YTD actual spend",
                actionLabel = "Add Annual Line",
                actionTag = "add_annual_budget_button",
                onActionClick = {
                    editingItem = null
                    showForm = true
                }
            )
        }

        item {
            DropdownSelectorField(
                label = "Fiscal Year",
                selectedValue = selectedYear,
                options = years,
                onOptionSelected = { selectedYear = it },
                modifier = Modifier.width(200.dp)
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Annual Plan",
                    value = Formatters.formatCompactCurrency(totalPlanned, sym),
                    subtitle = selectedYear,
                    icon = Icons.Default.DateRange,
                    accentColor = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "YTD Actual",
                    value = Formatters.formatCompactCurrency(totalActualYtd, sym),
                    subtitle = if (totalPlanned > 0) "${((totalActualYtd / totalPlanned) * 100).toInt()}% burned" else "0%",
                    icon = Icons.Default.TrendingUp,
                    accentColor = TealAccent,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Remaining",
                    value = Formatters.formatCompactCurrency(remaining, sym),
                    subtitle = if (remaining >= 0) "Available headroom" else "Exceeded",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = if (remaining >= 0) EmeraldSuccess else RoseDanger,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (chartData.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Annual Planned vs YTD Actual", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        GroupedBarChart(
                            data = chartData,
                            primaryLabel = "Annual Plan",
                            secondaryLabel = "YTD Actual",
                            primaryColor = NavyPrimary,
                            secondaryColor = TealAccent,
                            valueFormatter = { Formatters.formatCompactCurrency(it, sym) }
                        )
                    }
                }
            }
        }

        if (yearItems.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No annual budget lines",
                    message = "Plan Q1–Q4 allocations across departments and expense streams.",
                    actionLabel = "Add Annual Line",
                    onAction = { showForm = true }
                )
            }
        } else {
            items(yearItems, key = { it.id }) { item ->
                val ratio = if (item.annualPlanned > 0) (item.actualYtd / item.annualPlanned).toFloat().coerceIn(0f, 1f) else 0f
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.category, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Dept: ${item.department}", style = MaterialTheme.typography.bodySmall, color = TealAccent)
                            }
                            Row {
                                IconButton(onClick = {
                                    editingItem = item
                                    showForm = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit annual budget", tint = TealAccent)
                                }
                                IconButton(onClick = { pendingDeleteAnnual = item }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete annual budget", tint = RoseDanger)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Q1: ${Formatters.formatCompactCurrency(item.q1Planned, sym)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                            Text("Q2: ${Formatters.formatCompactCurrency(item.q2Planned, sym)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                            Text("Q3: ${Formatters.formatCompactCurrency(item.q3Planned, sym)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                            Text("Q4: ${Formatters.formatCompactCurrency(item.q4Planned, sym)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                        }

                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(7.dp),
                            color = if (item.actualYtd > item.annualPlanned) RoseDanger else TealAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "Annual: ${Formatters.formatCurrency(item.annualPlanned, sym)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily)
                            )
                            Text(
                                "YTD: ${Formatters.formatCurrency(item.actualYtd, sym)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = NavyPrimary
                            )
                            Text(
                                "Rem: ${Formatters.formatCurrency(item.remainingBudget, sym)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = if (item.remainingBudget >= 0) EmeraldSuccess else RoseDanger
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AnnualBudgetDialog(
            defaultYear = selectedYear,
            initial = editingItem,
            onDismiss = { showForm = false },
            onSave = {
                onSaveAnnualBudget(it)
                showForm = false
            }
        )
    }

    pendingDeleteAnnual?.let { item ->
        ConfirmDeleteDialog(
            title = "Delete Annual Budget Line?",
            message = "Delete '${item.category}' (${item.fiscalYear})?",
            confirmLabel = "Delete Line",
            onDismiss = { pendingDeleteAnnual = null },
            onConfirm = {
                onDeleteAnnualBudget(item.id)
                pendingDeleteAnnual = null
            }
        )
    }
}

@Composable
private fun AnnualBudgetDialog(
    defaultYear: String,
    initial: AnnualBudgetItem?,
    onDismiss: () -> Unit,
    onSave: (AnnualBudgetItem) -> Unit
) {
    var fiscalYear by remember { mutableStateOf(initial?.fiscalYear ?: defaultYear) }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var department by remember { mutableStateOf(initial?.department ?: "") }
    var q1 by remember { mutableStateOf(initial?.q1Planned?.toInt()?.toString() ?: "") }
    var q2 by remember { mutableStateOf(initial?.q2Planned?.toInt()?.toString() ?: "") }
    var q3 by remember { mutableStateOf(initial?.q3Planned?.toInt()?.toString() ?: "") }
    var q4 by remember { mutableStateOf(initial?.q4Planned?.toInt()?.toString() ?: "") }
    var actualYtd by remember { mutableStateOf(initial?.actualYtd?.toInt()?.toString() ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val quartersValid = InputValidators.isValidNonNegativeNumber(q1) &&
        InputValidators.isValidNonNegativeNumber(q2) &&
        InputValidators.isValidNonNegativeNumber(q3) &&
        InputValidators.isValidNonNegativeNumber(q4) &&
        InputValidators.isValidNonNegativeNumber(actualYtd)

    FormDialogShell(
        title = if (initial == null) "Add Annual Budget Item" else "Edit Annual Budget Item",
        confirmLabel = "Save Annual Plan",
        confirmEnabled = category.isNotBlank() && fiscalYear.isNotBlank() && quartersValid,
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                AnnualBudgetItem(
                    id = initial?.id ?: Formatters.newId("ab"),
                    fiscalYear = fiscalYear.trim(),
                    category = category.trim(),
                    department = department.trim(),
                    q1Planned = q1.toDoubleOrNull() ?: 0.0,
                    q2Planned = q2.toDoubleOrNull() ?: 0.0,
                    q3Planned = q3.toDoubleOrNull() ?: 0.0,
                    q4Planned = q4.toDoubleOrNull() ?: 0.0,
                    actualYtd = actualYtd.toDoubleOrNull() ?: 0.0,
                    notes = notes.trim()
                )
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(fiscalYear, { fiscalYear = it }, "Fiscal Year", modifier = Modifier.weight(1f))
            LabeledTextField(department, { department = it }, "Department", modifier = Modifier.weight(1f))
        }
        LabeledTextField(category, { category = it }, "Budget Category *", testTag = "annual_category_input")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledTextField(q1, { q1 = it }, "Q1 Plan", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            LabeledTextField(q2, { q2 = it }, "Q2 Plan", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledTextField(q3, { q3 = it }, "Q3 Plan", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            LabeledTextField(q4, { q4 = it }, "Q4 Plan", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        LabeledTextField(actualYtd, { actualYtd = it }, "YTD Actual Spent", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        LabeledTextField(notes, { notes = it }, "Notes", singleLine = false, maxLines = 2)
    }
}
