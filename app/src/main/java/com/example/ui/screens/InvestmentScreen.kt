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
import com.example.data.InvestmentRecord
import com.example.security.InputValidators
import com.example.ui.Formatters
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun InvestmentScreen(
    snapshot: AppDatabaseSnapshot,
    onSaveInvestment: (InvestmentRecord) -> Unit,
    onDeleteInvestment: (String) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    var statusFilter by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<InvestmentRecord?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDeleteInvestment by remember { mutableStateOf<InvestmentRecord?>(null) }

    val totalPlanned = snapshot.investments.sumOf { it.plannedAmount }
    val totalInvested = snapshot.investments.sumOf { it.actualInvested }
    val totalCurrent = snapshot.investments.sumOf { it.currentValue }
    val netGain = totalCurrent - totalInvested
    val roiPct = if (totalInvested > 0) (netGain / totalInvested) * 100.0 else 0.0

    val assetSlices = remember(snapshot.investments) {
        val colors = listOf(NavyPrimary, TealAccent, InfoBlue, EmeraldSuccess, AmberWarning, NavySecondary)
        snapshot.investments
            .groupBy { it.assetClass }
            .entries
            .mapIndexed { idx, (cls, list) ->
                DonutSlice(
                    label = cls,
                    value = list.sumOf { if (it.actualInvested > 0) it.actualInvested else it.plannedAmount },
                    color = colors[idx % colors.size]
                )
            }
    }

    val filtered = remember(snapshot.investments, search, statusFilter) {
        snapshot.investments.filter { inv ->
            val matchesStatus = statusFilter == "All" || inv.status == statusFilter
            val q = search.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                inv.instrumentName.lowercase().contains(q) ||
                inv.assetClass.lowercase().contains(q) ||
                inv.goal.lowercase().contains(q)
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
                title = "Investment Planning",
                subtitle = "Compare planned allocations vs actual deployed corpus & returns",
                actionLabel = "Add Investment",
                actionTag = "add_investment_button",
                onActionClick = {
                    editingItem = null
                    showForm = true
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Planned Corpus",
                    value = Formatters.formatCompactCurrency(totalPlanned, sym),
                    subtitle = "${snapshot.investments.size} instruments",
                    icon = Icons.Default.TrackChanges,
                    accentColor = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Actual Invested",
                    value = Formatters.formatCompactCurrency(totalInvested, sym),
                    subtitle = "Deployed capital",
                    icon = Icons.Default.Savings,
                    accentColor = TealAccent,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Current Value",
                    value = Formatters.formatCompactCurrency(totalCurrent, sym),
                    subtitle = "ROI: ${String.format(Locale.US, "%+.1f%%", roiPct)}",
                    icon = Icons.Default.TrendingUp,
                    accentColor = if (netGain >= 0) EmeraldSuccess else RoseDanger,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (assetSlices.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Asset Class Allocation", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        DonutAllocationChart(
                            slices = assetSlices,
                            centerLabel = "Deployed",
                            centerValue = Formatters.formatCompactCurrency(totalInvested, sym)
                        )
                    }
                }
            }
        }

        item {
            SearchAndFilterBar(
                searchQuery = search,
                onSearchChange = { search = it },
                searchPlaceholder = "Search instrument, asset class, or goal...",
                filterOptions = listOf("All", "Active", "Planned", "Matured"),
                selectedFilter = statusFilter,
                onFilterSelected = { statusFilter = it },
                searchTag = "investment_search_input"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No investment records",
                    message = "Record planned treasury reserves, FDs, mutual funds, or CapEx.",
                    actionLabel = "Add Investment",
                    onAction = { showForm = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { inv ->
                val deployRatio = if (inv.plannedAmount > 0) (inv.actualInvested / inv.plannedAmount).toFloat().coerceIn(0f, 1f) else 0f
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
                                Text(inv.instrumentName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${inv.assetClass} • Goal: ${inv.goal}", style = MaterialTheme.typography.bodySmall, color = TealAccent)
                            }
                            StatusPill(inv.status)
                        }

                        LinearProgressIndicator(
                            progress = { deployRatio },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = TealAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column {
                                    Text("Planned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(Formatters.formatCompactCurrency(inv.plannedAmount, sym), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                                }
                                Column {
                                    Text("Actual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(Formatters.formatCompactCurrency(inv.actualInvested, sym), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                                }
                                Column {
                                    Text("Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        Formatters.formatCompactCurrency(inv.currentValue, sym),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        color = if (inv.unrealizedGain >= 0) EmeraldSuccess else RoseDanger
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingItem = inv
                                    showForm = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit investment", tint = TealAccent)
                                }
                                IconButton(onClick = { pendingDeleteInvestment = inv }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete investment", tint = RoseDanger)
                                }
                            }
                        }

                        Text(
                            "Expected Return: ${inv.expectedReturnPct}% • Date: ${inv.investmentDate} • Maturity: ${inv.maturityDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        InvestmentFormDialog(
            initial = editingItem,
            onDismiss = { showForm = false },
            onSave = {
                onSaveInvestment(it)
                showForm = false
            }
        )
    }

    pendingDeleteInvestment?.let { inv ->
        ConfirmDeleteDialog(
            title = "Delete Investment Record?",
            message = "Remove '${inv.instrumentName}' (${inv.assetClass}) from Investment Planning?",
            confirmLabel = "Delete Record",
            onDismiss = { pendingDeleteInvestment = null },
            onConfirm = {
                onDeleteInvestment(inv.id)
                pendingDeleteInvestment = null
            }
        )
    }
}

@Composable
private fun InvestmentFormDialog(
    initial: InvestmentRecord?,
    onDismiss: () -> Unit,
    onSave: (InvestmentRecord) -> Unit
) {
    var instrumentName by remember { mutableStateOf(initial?.instrumentName ?: "") }
    var assetClass by remember { mutableStateOf(initial?.assetClass ?: "Fixed Deposit") }
    var goal by remember { mutableStateOf(initial?.goal ?: "") }
    var plannedText by remember { mutableStateOf(initial?.plannedAmount?.toInt()?.toString() ?: "") }
    var actualText by remember { mutableStateOf(initial?.actualInvested?.toInt()?.toString() ?: "") }
    var currentValText by remember { mutableStateOf(initial?.currentValue?.toInt()?.toString() ?: "") }
    var returnPctText by remember { mutableStateOf(initial?.expectedReturnPct?.toString() ?: "") }
    var investDate by remember { mutableStateOf(initial?.investmentDate ?: Formatters.todayIso()) }
    var maturityDate by remember { mutableStateOf(initial?.maturityDate ?: "") }
    var status by remember { mutableStateOf(initial?.status ?: "Planned") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val plannedValid = InputValidators.isValidPositiveNumber(plannedText)
    val numbersValid = InputValidators.isValidNonNegativeNumber(actualText) &&
        InputValidators.isValidNonNegativeNumber(currentValText) &&
        InputValidators.isValidNonNegativeNumber(returnPctText)
    val datesValid = InputValidators.isValidOptionalIsoDate(investDate) &&
        InputValidators.isValidOptionalIsoDate(maturityDate)

    FormDialogShell(
        title = if (initial == null) "Record Planned / Actual Investment" else "Edit Investment",
        confirmLabel = "Save Investment",
        confirmEnabled = instrumentName.isNotBlank() && plannedValid && numbersValid && datesValid,
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                InvestmentRecord(
                    id = initial?.id ?: Formatters.newId("invst"),
                    instrumentName = instrumentName.trim(),
                    assetClass = assetClass,
                    goal = goal.trim(),
                    plannedAmount = plannedText.toDoubleOrNull() ?: 0.0,
                    actualInvested = actualText.toDoubleOrNull() ?: 0.0,
                    currentValue = currentValText.toDoubleOrNull() ?: (actualText.toDoubleOrNull() ?: 0.0),
                    expectedReturnPct = returnPctText.toDoubleOrNull() ?: 0.0,
                    investmentDate = investDate.trim(),
                    maturityDate = maturityDate.trim(),
                    status = status,
                    notes = notes.trim()
                )
            )
        }
    ) {
        LabeledTextField(instrumentName, { instrumentName = it }, "Instrument / Fund Name *", testTag = "investment_name_input")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DropdownSelectorField(
                label = "Asset Class",
                selectedValue = assetClass,
                options = listOf("Fixed Deposit", "Mutual Fund", "Government Bond", "Equity", "Business CapEx", "Emergency Reserve"),
                onOptionSelected = { assetClass = it },
                modifier = Modifier.weight(1f)
            )
            DropdownSelectorField(
                label = "Status",
                selectedValue = status,
                options = listOf("Planned", "Active", "Matured"),
                onOptionSelected = { status = it },
                modifier = Modifier.weight(0.8f)
            )
        }
        LabeledTextField(goal, { goal = it }, "Treasury Goal")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledTextField(plannedText, { plannedText = it }, "Planned Amt *", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), testTag = "investment_planned_input")
            LabeledTextField(actualText, { actualText = it }, "Actual Invested", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledTextField(currentValText, { currentValText = it }, "Current Value", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            LabeledTextField(returnPctText, { returnPctText = it }, "Exp. Return %", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledTextField(investDate, { investDate = it }, "Start Date", modifier = Modifier.weight(1f))
            LabeledTextField(maturityDate, { maturityDate = it }, "Maturity Date", modifier = Modifier.weight(1f))
        }
        LabeledTextField(notes, { notes = it }, "Notes", singleLine = false, maxLines = 2)
    }
}
