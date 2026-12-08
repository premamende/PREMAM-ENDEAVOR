package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppDatabaseSnapshot
import com.example.ui.Formatters
import com.example.ui.PrintHelper
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun MisReportsScreen(snapshot: AppDatabaseSnapshot) {
    val sym = snapshot.settings.currencySymbol
    val activeMonth = snapshot.settings.activeMonth
    var selectedTab by remember { mutableStateOf(0) }
    var showPrintPreview by remember { mutableStateOf(false) }

    val reportTabs = listOf(
        "Executive Summary",
        "Client Receivables",
        "Budget Variance",
        "Work Compliance"
    )

    val totalIncome = snapshot.accountingEntries.filter { it.type == "Income" }.sumOf { it.amount }
    val totalExpense = snapshot.accountingEntries.filter { it.type == "Expense" }.sumOf { it.amount }
    val netSurplus = totalIncome - totalExpense
    val marginPct = if (totalIncome > 0) (netSurplus / totalIncome) * 100.0 else 0.0

    val totalBilled = snapshot.invoices.sumOf { it.grandTotal }
    val totalCollected = snapshot.invoices.sumOf { it.paidAmount }
    val totalOutstanding = snapshot.invoices.sumOf { it.balanceDue }

    val monthBudgets = snapshot.monthlyBudgets.filter { it.month == activeMonth }
    val plannedMonth = monthBudgets.sumOf { it.plannedAmount }
    val actualMonth = monthBudgets.sumOf { it.actualAmount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("MIS Reports", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Management Information System • ${Formatters.formatMonthLabel(activeMonth)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showPrintPreview = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("print_mis_report_button")
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Printable Report")
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reportTabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealAccent,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard(
                            title = "Net Margin",
                            value = "${marginPct.toInt()}%",
                            subtitle = "Surplus ${Formatters.formatCompactCurrency(netSurplus, sym)}",
                            icon = Icons.Default.Assessment,
                            accentColor = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = "Collection Ratio",
                            value = if (totalBilled > 0) "${((totalCollected / totalBilled) * 100).toInt()}%" else "0%",
                            subtitle = "Due: ${Formatters.formatCompactCurrency(totalOutstanding, sym)}",
                            icon = Icons.Default.Payments,
                            accentColor = NavyPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Practice Financial Highlights", style = MaterialTheme.typography.titleMedium)
                            MisRow("Cumulative Ledger Income", Formatters.formatCurrency(totalIncome, sym))
                            MisRow("Cumulative Ledger Expense", Formatters.formatCurrency(totalExpense, sym))
                            MisRow("Net Operating Surplus", Formatters.formatCurrency(netSurplus, sym), bold = true)
                            HorizontalDivider()
                            MisRow("Total Invoiced Value", Formatters.formatCurrency(totalBilled, sym))
                            MisRow("Total Payments Collected", Formatters.formatCurrency(totalCollected, sym))
                            MisRow("Outstanding Receivables", Formatters.formatCurrency(totalOutstanding, sym), bold = true)
                            HorizontalDivider()
                            MisRow("Monthly Budget Plan ($activeMonth)", Formatters.formatCurrency(plannedMonth, sym))
                            MisRow("Monthly Budget Actual ($activeMonth)", Formatters.formatCurrency(actualMonth, sym))
                            MisRow("Investment Portfolio Value", Formatters.formatCurrency(snapshot.investments.sumOf { it.currentValue }, sym))
                        }
                    }
                }
            }

            1 -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Client Billing & Receivables Matrix", style = MaterialTheme.typography.titleMedium)
                            if (snapshot.clients.isEmpty()) {
                                Text("No client records entered yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                snapshot.clients.forEach { client ->
                                    val invs = snapshot.invoices.filter { it.clientId == client.id }
                                    val billed = invs.sumOf { it.grandTotal }
                                    val paid = invs.sumOf { it.paidAmount }
                                    val due = (billed - paid).coerceAtLeast(0.0)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${client.code} • ${client.businessName}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            StatusPill(client.status)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Billed: ${Formatters.formatCurrency(billed, sym)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                                            Text("Paid: ${Formatters.formatCurrency(paid, sym)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = EmeraldSuccess)
                                            Text("Due: ${Formatters.formatCurrency(due, sym)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = if (due > 0) RoseDanger else EmeraldSuccess)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Monthly & Annual Budget Variance", style = MaterialTheme.typography.titleMedium)
                            Text("Monthly ($activeMonth)", style = MaterialTheme.typography.labelMedium, color = TealAccent)
                            if (monthBudgets.isEmpty()) {
                                Text("No monthly budget entries for $activeMonth.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                monthBudgets.forEach { b ->
                                    MisRow(
                                        b.category,
                                        "Plan ${Formatters.formatCompactCurrency(b.plannedAmount, sym)} | Act ${Formatters.formatCompactCurrency(b.actualAmount, sym)} | Var ${Formatters.formatCompactCurrency(b.variance, sym)}"
                                    )
                                }
                            }
                            HorizontalDivider()
                            Text("Annual (${snapshot.settings.activeFiscalYear})", style = MaterialTheme.typography.labelMedium, color = TealAccent)
                            if (snapshot.annualBudgets.isEmpty()) {
                                Text("No annual budget entries recorded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                snapshot.annualBudgets.forEach { ab ->
                                    MisRow(
                                        ab.category,
                                        "Plan ${Formatters.formatCompactCurrency(ab.annualPlanned, sym)} | YTD ${Formatters.formatCompactCurrency(ab.actualYtd, sym)}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Work Compliance Delivery by Service", style = MaterialTheme.typography.titleMedium)
                            val byCategory = snapshot.workTasks.groupBy { it.serviceCategory }
                            if (byCategory.isEmpty()) {
                                Text("No work tracker tasks recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                byCategory.forEach { (cat, tasks) ->
                                    val done = tasks.count { it.status == "Completed" }
                                    val value = tasks.sumOf { it.billingAmount }
                                    MisRow(
                                        "$cat ($done/${tasks.size} done)",
                                        Formatters.formatCurrency(value, sym)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrintPreview) {
        PrintableMisReportDialog(
            snapshot = snapshot,
            reportTitle = reportTabs[selectedTab],
            onDismiss = { showPrintPreview = false }
        )
    }
}

@Composable
private fun MisRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            ),
            color = NavyPrimary
        )
    }
}

@Composable
private fun PrintableMisReportDialog(
    snapshot: AppDatabaseSnapshot,
    reportTitle: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = snapshot.settings
    val sym = s.currencySymbol
    val totalIncome = snapshot.accountingEntries.filter { it.type == "Income" }.sumOf { it.amount }
    val totalExpense = snapshot.accountingEntries.filter { it.type == "Expense" }.sumOf { it.amount }
    val totalBilled = snapshot.invoices.sumOf { it.grandTotal }
    val totalCollected = snapshot.invoices.sumOf { it.paidAmount }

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyPrimary)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Printable MIS Report Preview", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val html = PrintHelper.buildMisReportHtml(snapshot, reportTitle)
                                PrintHelper.printHtmlDocument(context, "MIS_${reportTitle.replace(" ", "_")}", html)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp).testTag("trigger_print_mis")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print / PDF")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close report preview", tint = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${s.companyName} — $reportTitle", style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                    Text(
                        "${if (s.tagline.isNotBlank()) "${s.tagline} • " else ""}Generated ${Formatters.todayIso()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealAccent
                    )
                    HorizontalDivider(thickness = 2.dp, color = NavyPrimary)

                    MisRow("Ledger Total Income", Formatters.formatCurrency(totalIncome, sym), bold = true)
                    MisRow("Ledger Total Expense", Formatters.formatCurrency(totalExpense, sym))
                    MisRow("Net Operating Surplus", Formatters.formatCurrency(totalIncome - totalExpense, sym), bold = true)
                    HorizontalDivider(color = SlateBorder)
                    MisRow("Total Invoices Billed", Formatters.formatCurrency(totalBilled, sym))
                    MisRow("Total Payments Collected", Formatters.formatCurrency(totalCollected, sym))
                    MisRow("Total Outstanding", Formatters.formatCurrency((totalBilled - totalCollected).coerceAtLeast(0.0), sym), bold = true)

                    HorizontalDivider(color = SlateBorder)
                    Text("Client Summary", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    if (snapshot.clients.isEmpty()) {
                        Text("No client records entered yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        snapshot.clients.forEach { c ->
                            val billed = snapshot.invoices.filter { it.clientId == c.id }.sumOf { it.grandTotal }
                            val due = snapshot.invoices.filter { it.clientId == c.id }.sumOf { it.balanceDue }
                            MisRow("${c.code} ${c.businessName}", "Billed ${Formatters.formatCompactCurrency(billed, sym)} | Due ${Formatters.formatCompactCurrency(due, sym)}")
                        }
                    }
                    HorizontalDivider(color = SlateBorder)
                    Text(
                        "MIS report generated locally on device by ${s.companyName} BMS.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}
