package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class BmsScreen(
    val route: String,
    val title: String,
    val shortTitle: String,
    val group: String
) {
    DASHBOARD("dashboard", "Dashboard", "Dashboard", "CORE"),
    CLIENT_MASTER("clients", "Client Master", "Clients", "CLIENTS & OPS"),
    CLIENT_DOCUMENTS("documents", "Client Document Register", "Documents", "CLIENTS & OPS"),
    MONTHLY_WORK_TRACKER("work_tracker", "Monthly Work Tracker", "Work Tracker", "CLIENTS & OPS"),
    ACCOUNTING("accounting", "Accounting Management", "Accounting", "FINANCE"),
    INVOICES("invoices", "Invoice Management", "Invoices", "FINANCE"),
    PAYMENTS("payments", "Payment Collection", "Payments", "FINANCE"),
    MONTHLY_BUDGET("monthly_budget", "Monthly Budget", "Mo. Budget", "PLANNING & MIS"),
    ANNUAL_BUDGET("annual_budget", "Annual Budget", "Annual Budget", "PLANNING & MIS"),
    INVESTMENTS("investments", "Investment Planning", "Investments", "PLANNING & MIS"),
    MIS_REPORTS("mis_reports", "MIS Reports", "MIS Reports", "PLANNING & MIS"),
    SETTINGS("settings", "Settings", "Settings", "SYSTEM")
}

class PremamViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LocalStoreRepository(application.applicationContext)

    private val _snapshot = MutableStateFlow(DemoDataSeed.createSeed())
    val snapshot: StateFlow<AppDatabaseSnapshot> = _snapshot.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _currentScreen = MutableStateFlow(BmsScreen.DASHBOARD)
    val currentScreen: StateFlow<BmsScreen> = _currentScreen.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            _snapshot.value = repository.loadSnapshot()
            _isLoaded.value = true
        }
    }

    fun navigateTo(screen: BmsScreen) {
        _currentScreen.value = screen
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun updateAndPersist(
        message: String? = null,
        transform: (AppDatabaseSnapshot) -> AppDatabaseSnapshot
    ) {
        val updated = transform(_snapshot.value).copy(lastUpdatedIso = Formatters.nowIso())
        _snapshot.value = updated
        if (message != null) {
            _statusMessage.value = message
        }
        viewModelScope.launch {
            repository.saveSnapshot(updated)
        }
    }

    // ---- Clients ----
    fun upsertClient(record: ClientRecord) {
        updateAndPersist("Client saved locally") { db ->
            val exists = db.clients.any { it.id == record.id }
            val next = if (exists) {
                db.clients.map { if (it.id == record.id) record else it }
            } else {
                listOf(record) + db.clients
            }
            db.copy(clients = next)
        }
    }

    fun deleteClient(clientId: String) {
        updateAndPersist("Client removed") { db ->
            db.copy(clients = db.clients.filterNot { it.id == clientId })
        }
    }

    // ---- Documents ----
    fun upsertDocument(doc: ClientDocument) {
        updateAndPersist("Document registered") { db ->
            val exists = db.documents.any { it.id == doc.id }
            val next = if (exists) {
                db.documents.map { if (it.id == doc.id) doc else it }
            } else {
                listOf(doc) + db.documents
            }
            db.copy(documents = next)
        }
    }

    fun cycleDocumentStatus(docId: String) {
        val order = listOf("Pending Review", "Verified", "Archived")
        updateAndPersist("Document status updated") { db ->
            db.copy(
                documents = db.documents.map { doc ->
                    if (doc.id == docId) {
                        val nextIdx = (order.indexOf(doc.status) + 1) % order.size
                        doc.copy(status = order[nextIdx])
                    } else doc
                }
            )
        }
    }

    fun deleteDocument(docId: String) {
        updateAndPersist("Document entry deleted") { db ->
            db.copy(documents = db.documents.filterNot { it.id == docId })
        }
    }

    // ---- Monthly Work Tracker ----
    fun upsertWorkTask(task: WorkTask) {
        updateAndPersist("Work task saved") { db ->
            val exists = db.workTasks.any { it.id == task.id }
            val next = if (exists) {
                db.workTasks.map { if (it.id == task.id) task else it }
            } else {
                listOf(task) + db.workTasks
            }
            db.copy(workTasks = next)
        }
    }

    fun updateWorkTaskStatus(taskId: String, newStatus: String) {
        updateAndPersist("Task marked $newStatus") { db ->
            db.copy(
                workTasks = db.workTasks.map {
                    if (it.id == taskId) it.copy(status = newStatus) else it
                }
            )
        }
    }

    fun deleteWorkTask(taskId: String) {
        updateAndPersist("Work task deleted") { db ->
            db.copy(workTasks = db.workTasks.filterNot { it.id == taskId })
        }
    }

    // ---- Accounting Management ----
    fun upsertAccountingEntry(entry: AccountingEntry) {
        updateAndPersist("Accounting entry recorded") { db ->
            val exists = db.accountingEntries.any { it.id == entry.id }
            val next = if (exists) {
                db.accountingEntries.map { if (it.id == entry.id) entry else it }
            } else {
                listOf(entry) + db.accountingEntries
            }
            db.copy(accountingEntries = next)
        }
    }

    fun deleteAccountingEntry(entryId: String) {
        updateAndPersist("Accounting entry deleted") { db ->
            db.copy(accountingEntries = db.accountingEntries.filterNot { it.id == entryId })
        }
    }

    // ---- Invoices ----
    fun upsertInvoice(invoice: InvoiceRecord) {
        updateAndPersist("Invoice saved") { db ->
            val recalcStatus = computeInvoiceStatus(invoice)
            val fixed = invoice.copy(status = recalcStatus)
            val exists = db.invoices.any { it.id == fixed.id }
            val next = if (exists) {
                db.invoices.map { if (it.id == fixed.id) fixed else it }
            } else {
                listOf(fixed) + db.invoices
            }
            db.copy(invoices = next)
        }
    }

    fun deleteInvoice(invoiceId: String) {
        updateAndPersist("Invoice deleted") { db ->
            db.copy(invoices = db.invoices.filterNot { it.id == invoiceId })
        }
    }

    private fun computeInvoiceStatus(inv: InvoiceRecord): String {
        if (inv.status == "Draft" && inv.paidAmount <= 0.0) return "Draft"
        return when {
            inv.paidAmount >= inv.grandTotal && inv.grandTotal > 0.0 -> "Paid"
            inv.paidAmount > 0.0 -> "Partial"
            inv.status == "Overdue" -> "Overdue"
            else -> if (inv.status == "Draft") "Draft" else "Sent"
        }
    }

    // ---- Payment Collection ----
    fun recordPayment(payment: PaymentRecord, alsoPostToAccounting: Boolean) {
        updateAndPersist("Payment ${payment.receiptNo} recorded") { db ->
            val nextPayments = listOf(payment) + db.payments
            val nextInvoices = if (payment.invoiceId != null) {
                db.invoices.map { inv ->
                    if (inv.id == payment.invoiceId) {
                        val newPaid = inv.paidAmount + payment.amount
                        val nextStatus = when {
                            newPaid >= inv.grandTotal -> "Paid"
                            newPaid > 0.0 -> "Partial"
                            else -> inv.status
                        }
                        inv.copy(paidAmount = newPaid, status = nextStatus)
                    } else inv
                }
            } else db.invoices

            val nextAccounting = if (alsoPostToAccounting) {
                val clientName = db.clients.find { it.id == payment.clientId }?.businessName ?: "Client Payment"
                val ledgerEntry = AccountingEntry(
                    id = Formatters.newId("acc"),
                    date = payment.paymentDate,
                    type = "Income",
                    category = "Invoice Collection",
                    partyName = clientName,
                    clientId = payment.clientId,
                    paymentMode = payment.mode,
                    amount = payment.amount,
                    voucherNo = payment.receiptNo,
                    notes = payment.notes.ifBlank { "Payment recorded via Payment Collection" }
                )
                listOf(ledgerEntry) + db.accountingEntries
            } else db.accountingEntries

            db.copy(
                payments = nextPayments,
                invoices = nextInvoices,
                accountingEntries = nextAccounting
            )
        }
    }

    fun deletePayment(paymentId: String) {
        updateAndPersist("Payment reversed & deleted") { db ->
            val target = db.payments.find { it.id == paymentId }
            val nextInvoices = if (target?.invoiceId != null) {
                db.invoices.map { inv ->
                    if (inv.id == target.invoiceId) {
                        val newPaid = (inv.paidAmount - target.amount).coerceAtLeast(0.0)
                        val nextStatus = when {
                            newPaid >= inv.grandTotal -> "Paid"
                            newPaid > 0.0 -> "Partial"
                            else -> "Sent"
                        }
                        inv.copy(paidAmount = newPaid, status = nextStatus)
                    } else inv
                }
            } else db.invoices
            db.copy(
                payments = db.payments.filterNot { it.id == paymentId },
                invoices = nextInvoices
            )
        }
    }

    // ---- Monthly Budget ----
    fun upsertMonthlyBudget(item: MonthlyBudgetItem) {
        updateAndPersist("Monthly budget line saved") { db ->
            val exists = db.monthlyBudgets.any { it.id == item.id }
            val next = if (exists) {
                db.monthlyBudgets.map { if (it.id == item.id) item else it }
            } else {
                listOf(item) + db.monthlyBudgets
            }
            db.copy(monthlyBudgets = next)
        }
    }

    fun deleteMonthlyBudget(id: String) {
        updateAndPersist("Monthly budget item deleted") { db ->
            db.copy(monthlyBudgets = db.monthlyBudgets.filterNot { it.id == id })
        }
    }

    fun syncMonthlyActualsFromAccounting(month: String) {
        updateAndPersist("Synced actuals from Accounting ledger for $month") { db ->
            val expensesForMonth = db.accountingEntries.filter { it.type == "Expense" && it.month == month }
            val updated = db.monthlyBudgets.map { item ->
                if (item.month == month) {
                    val matched = expensesForMonth
                        .filter { it.category.equals(item.category, ignoreCase = true) }
                        .sumOf { it.amount }
                    if (matched > 0.0) item.copy(actualAmount = matched) else item
                } else item
            }
            db.copy(monthlyBudgets = updated)
        }
    }

    // ---- Annual Budget ----
    fun upsertAnnualBudget(item: AnnualBudgetItem) {
        updateAndPersist("Annual budget saved") { db ->
            val exists = db.annualBudgets.any { it.id == item.id }
            val next = if (exists) {
                db.annualBudgets.map { if (it.id == item.id) item else it }
            } else {
                listOf(item) + db.annualBudgets
            }
            db.copy(annualBudgets = next)
        }
    }

    fun deleteAnnualBudget(id: String) {
        updateAndPersist("Annual budget item deleted") { db ->
            db.copy(annualBudgets = db.annualBudgets.filterNot { it.id == id })
        }
    }

    // ---- Investments ----
    fun upsertInvestment(record: InvestmentRecord) {
        updateAndPersist("Investment record saved") { db ->
            val exists = db.investments.any { it.id == record.id }
            val next = if (exists) {
                db.investments.map { if (it.id == record.id) record else it }
            } else {
                listOf(record) + db.investments
            }
            db.copy(investments = next)
        }
    }

    fun deleteInvestment(id: String) {
        updateAndPersist("Investment record deleted") { db ->
            db.copy(investments = db.investments.filterNot { it.id == id })
        }
    }

    // ---- Settings & Local Store Management ----
    fun updateSettings(settings: BusinessSettings) {
        updateAndPersist("Settings saved locally") { db ->
            db.copy(settings = settings)
        }
    }

    fun resetToDemoData() {
        updateAndPersist("Restored DEMO DATA seed") {
            DemoDataSeed.createSeed()
        }
    }

    fun clearAllRecords() {
        updateAndPersist("Cleared all records (Blank Slate)") { db ->
            AppDatabaseSnapshot(
                schemaVersion = 1,
                isDemoData = false,
                lastUpdatedIso = Formatters.nowIso(),
                settings = db.settings
            )
        }
    }

    fun exportSnapshotJson(): String {
        return repository.exportJsonString(_snapshot.value)
    }
}
