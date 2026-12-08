package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppDatabaseSnapshot
import com.example.ui.BmsScreen
import com.example.ui.Formatters
import com.example.ui.UpdateUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.update.UpdateInfo

@Composable
fun DashboardScreen(
    snapshot: AppDatabaseSnapshot,
    isWide: Boolean,
    updateState: UpdateUiState = UpdateUiState.Idle,
    onReviewUpdate: (UpdateInfo) -> Unit = {},
    onNavigate: (BmsScreen) -> Unit
) {
    val sym = snapshot.settings.currencySymbol
    val activeMonth = snapshot.settings.activeMonth

    val totalIncome = remember(snapshot.accountingEntries) {
        snapshot.accountingEntries.filter { it.type == "Income" }.sumOf { it.amount }
    }
    val totalExpense = remember(snapshot.accountingEntries) {
        snapshot.accountingEntries.filter { it.type == "Expense" }.sumOf { it.amount }
    }
    val totalInvoiced = remember(snapshot.invoices) {
        snapshot.invoices.sumOf { it.grandTotal }
    }
    val totalCollected = remember(snapshot.invoices) {
        snapshot.invoices.sumOf { it.paidAmount }
    }
    val totalOutstanding = remember(snapshot.invoices) {
        snapshot.invoices.sumOf { it.balanceDue }
    }
    val activeClientsCount = remember(snapshot.clients) {
        snapshot.clients.count { it.status != "Inactive" }
    }
    val monthTasks = remember(snapshot.workTasks, activeMonth) {
        snapshot.workTasks.filter { it.month == activeMonth }
    }
    val completedTasks = monthTasks.count { it.status == "Completed" }

    val monthBudgets = remember(snapshot.monthlyBudgets, activeMonth) {
        snapshot.monthlyBudgets.filter { it.month == activeMonth }
    }
    val plannedMonthBudget = monthBudgets.sumOf { it.plannedAmount }
    val actualMonthBudget = monthBudgets.sumOf { it.actualAmount }

    val monthlyTrendData = remember(snapshot.accountingEntries) {
        val grouped = snapshot.accountingEntries.groupBy { it.month }
        grouped.keys.sorted().takeLast(6).map { ym ->
            val entries = grouped[ym].orEmpty()
            BarPairData(
                label = Formatters.formatMonthLabel(ym).substringBefore(" "),
                primaryValue = entries.filter { it.type == "Income" }.sumOf { it.amount },
                secondaryValue = entries.filter { it.type == "Expense" }.sumOf { it.amount }
            )
        }
    }

    val taskSlices = remember(monthTasks) {
        listOf(
            DonutSlice("Completed", monthTasks.count { it.status == "Completed" }.toDouble(), EmeraldSuccess),
            DonutSlice("In Progress", monthTasks.count { it.status == "In Progress" }.toDouble(), InfoBlue),
            DonutSlice("Under Review", monthTasks.count { it.status == "Under Review" }.toDouble(), TealAccent),
            DonutSlice("Pending", monthTasks.count { it.status == "Pending" }.toDouble(), AmberWarning)
        )
    }

    val overdueInvoices = remember(snapshot.invoices) {
        snapshot.invoices.filter { it.balanceDue > 0.0 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LocalStorageBanner()

        if (updateState is UpdateUiState.UpdateAvailable) {
            val info = updateState.info
            Card(
                colors = CardDefaults.cardColors(containerColor = TealContainer),
                border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_update_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "Update available",
                            tint = NavyPrimary
                        )
                        Column {
                            Text(
                                text = "Update v${info.latestVersion} Available",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = NavyPrimary
                            )
                            Text(
                                text = "${info.releaseTitle} • Installed: v${info.installedVersion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnTealContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = { onReviewUpdate(info) },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("dashboard_review_update_button")
                    ) {
                        Text("Update")
                    }
                }
            }
        }

        // Quick Module Shortcuts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickJumpChip("Clients (${snapshot.clients.size})", Icons.Default.Business, "quick_clients") {
                onNavigate(BmsScreen.CLIENT_MASTER)
            }
            QuickJumpChip("New Invoice", Icons.Default.ReceiptLong, "quick_invoices") {
                onNavigate(BmsScreen.INVOICES)
            }
            QuickJumpChip("Record Payment", Icons.Default.Payments, "quick_payments") {
                onNavigate(BmsScreen.PAYMENTS)
            }
            QuickJumpChip("Work Tracker", Icons.Default.Checklist, "quick_work") {
                onNavigate(BmsScreen.MONTHLY_WORK_TRACKER)
            }
            QuickJumpChip("MIS Reports", Icons.Default.Assessment, "quick_mis") {
                onNavigate(BmsScreen.MIS_REPORTS)
            }
        }

        // KPI Grid
        val kpis = listOf(
            Triple("Total Income", Formatters.formatCompactCurrency(totalIncome, sym), "Net Surplus: ${Formatters.formatCompactCurrency(totalIncome - totalExpense, sym)}") to (Icons.Default.AccountBalance to EmeraldSuccess to BmsScreen.ACCOUNTING),
            Triple("Total Invoiced", Formatters.formatCompactCurrency(totalInvoiced, sym), "Collected: ${Formatters.formatCompactCurrency(totalCollected, sym)}") to (Icons.Default.ReceiptLong to NavyPrimary to BmsScreen.INVOICES),
            Triple("Outstanding Due", Formatters.formatCompactCurrency(totalOutstanding, sym), "${overdueInvoices.size} open invoices") to (Icons.Default.Payments to AmberWarning to BmsScreen.PAYMENTS),
            Triple("Active Clients", "$activeClientsCount / ${snapshot.clients.size}", "${snapshot.documents.size} docs registered") to (Icons.Default.Business to TealAccent to BmsScreen.CLIENT_MASTER)
        )

        if (isWide) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                kpis.forEach { (textTriple, meta) ->
                    KpiMetricCard(
                        title = textTriple.first,
                        value = textTriple.second,
                        subtitle = textTriple.third,
                        icon = meta.first.first,
                        accentColor = meta.first.second,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(meta.second) }
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    kpis.take(2).forEach { (textTriple, meta) ->
                        KpiMetricCard(
                            title = textTriple.first,
                            value = textTriple.second,
                            subtitle = textTriple.third,
                            icon = meta.first.first,
                            accentColor = meta.first.second,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(meta.second) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    kpis.drop(2).forEach { (textTriple, meta) ->
                        KpiMetricCard(
                            title = textTriple.first,
                            value = textTriple.second,
                            subtitle = textTriple.third,
                            icon = meta.first.first,
                            accentColor = meta.first.second,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(meta.second) }
                        )
                    }
                }
            }
        }

        // Charts Row
        if (isWide) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IncomeExpenseChartCard(monthlyTrendData, sym, Modifier.weight(1.3f))
                TaskCompletionChartCard(activeMonth, completedTasks, monthTasks.size, taskSlices, Modifier.weight(1f), onNavigate)
            }
        } else {
            IncomeExpenseChartCard(monthlyTrendData, sym, Modifier.fillMaxWidth())
            TaskCompletionChartCard(activeMonth, completedTasks, monthTasks.size, taskSlices, Modifier.fillMaxWidth(), onNavigate)
        }

        // Budget vs Actual + Open Receivables
        if (isWide) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                BudgetSnapshotCard(activeMonth, plannedMonthBudget, actualMonthBudget, monthBudgets.take(4), sym, Modifier.weight(1f), onNavigate)
                OpenReceivablesCard(snapshot, overdueInvoices, sym, Modifier.weight(1f), onNavigate)
            }
        } else {
            BudgetSnapshotCard(activeMonth, plannedMonthBudget, actualMonthBudget, monthBudgets.take(4), sym, Modifier.fillMaxWidth(), onNavigate)
            OpenReceivablesCard(snapshot, overdueInvoices, sym, Modifier.fillMaxWidth(), onNavigate)
        }
    }
}

@Composable
private fun QuickJumpChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    ElevatedAssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = TealAccent, modifier = Modifier.size(18.dp))
        },
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(tag),
        colors = AssistChipDefaults.elevatedAssistChipColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
private fun IncomeExpenseChartCard(
    data: List<BarPairData>,
    sym: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Income vs Expense Trend", style = MaterialTheme.typography.titleMedium)
            Text(
                "Tap bars to inspect monthly ledger totals",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            GroupedBarChart(
                data = data,
                primaryLabel = "Income",
                secondaryLabel = "Expense",
                primaryColor = NavyPrimary,
                secondaryColor = TealAccent,
                valueFormatter = { Formatters.formatCompactCurrency(it, sym) }
            )
        }
    }
}

@Composable
private fun TaskCompletionChartCard(
    activeMonth: String,
    completedTasks: Int,
    totalTasks: Int,
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    onNavigate: (BmsScreen) -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Monthly Work Status", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Period: ${Formatters.formatMonthLabel(activeMonth)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { onNavigate(BmsScreen.MONTHLY_WORK_TRACKER) }) {
                    Text("Open Tracker")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            DonutAllocationChart(
                slices = slices,
                centerLabel = "Done",
                centerValue = "$completedTasks/$totalTasks"
            )
        }
    }
}

@Composable
private fun BudgetSnapshotCard(
    activeMonth: String,
    planned: Double,
    actual: Double,
    items: List<com.example.data.MonthlyBudgetItem>,
    sym: String,
    modifier: Modifier = Modifier,
    onNavigate: (BmsScreen) -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Monthly Budget Utilization", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${Formatters.formatCurrency(actual, sym)} of ${Formatters.formatCurrency(planned, sym)} (${Formatters.formatMonthLabel(activeMonth)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { onNavigate(BmsScreen.MONTHLY_BUDGET) }) {
                    Text("Details")
                }
            }
            if (items.isEmpty()) {
                Text("No budget rows for $activeMonth", style = MaterialTheme.typography.bodySmall)
            } else {
                items.forEach { item ->
                    val ratio = if (item.plannedAmount > 0) (item.actualAmount / item.plannedAmount).toFloat().coerceIn(0f, 1.2f) else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.category, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${Formatters.formatCompactCurrency(item.actualAmount, sym)} / ${Formatters.formatCompactCurrency(item.plannedAmount, sym)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio.coerceAtMost(1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp),
                            color = if (item.actualAmount > item.plannedAmount) RoseDanger else TealAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenReceivablesCard(
    snapshot: AppDatabaseSnapshot,
    openInvoices: List<com.example.data.InvoiceRecord>,
    sym: String,
    modifier: Modifier = Modifier,
    onNavigate: (BmsScreen) -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Open Receivables", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Pending & overdue client invoices",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { onNavigate(BmsScreen.PAYMENTS) }) {
                    Text("Collect")
                }
            }
            if (openInvoices.isEmpty()) {
                Text(
                    text = if (snapshot.invoices.isEmpty()) "No invoices created yet." else "All invoices settled!",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (snapshot.invoices.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else EmeraldSuccess
                )
            } else {
                openInvoices.take(4).forEach { inv ->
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
                                "Due ${inv.dueDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                Formatters.formatCurrency(inv.balanceDue, sym),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = NavyPrimary
                            )
                            StatusPill(inv.status)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}
