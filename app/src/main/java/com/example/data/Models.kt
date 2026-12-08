package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ClientRecord(
    val id: String,
    val code: String,
    val businessName: String,
    val contactPerson: String,
    val phone: String,
    val email: String,
    val gstinPan: String,
    val serviceType: String,
    val monthlyRetainer: Double,
    val status: String, // Active, Retainer, Inactive
    val address: String,
    val notes: String = ""
)

@JsonClass(generateAdapter = true)
data class ClientDocument(
    val id: String,
    val clientId: String,
    val title: String,
    val category: String, // KYC, GST Filing, Tax Return, Agreement, Audit Working Paper, Financial Statement, Other
    val period: String,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val localUri: String? = null,
    val referenceNo: String,
    val uploadedDate: String,
    val status: String, // Verified, Pending Review, Archived
    val notes: String = ""
)

@JsonClass(generateAdapter = true)
data class WorkTask(
    val id: String,
    val clientId: String,
    val month: String, // YYYY-MM
    val title: String,
    val serviceCategory: String,
    val dueDate: String,
    val assignedTo: String,
    val priority: String, // High, Medium, Low
    val billingAmount: Double,
    val status: String, // Pending, In Progress, Under Review, Completed
    val notes: String = ""
)

@JsonClass(generateAdapter = true)
data class AccountingEntry(
    val id: String,
    val date: String, // YYYY-MM-DD
    val type: String, // Income, Expense
    val category: String,
    val partyName: String,
    val clientId: String? = null,
    val paymentMode: String,
    val amount: Double,
    val voucherNo: String,
    val notes: String = ""
) {
    val month: String
        get() = if (date.length >= 7) date.substring(0, 7) else "2026-12"
}

@JsonClass(generateAdapter = true)
data class InvoiceItem(
    val description: String,
    val quantity: Double,
    val rate: Double
) {
    val lineTotal: Double get() = quantity * rate
}

@JsonClass(generateAdapter = true)
data class InvoiceRecord(
    val id: String,
    val invoiceNo: String,
    val clientId: String,
    val issueDate: String,
    val dueDate: String,
    val items: List<InvoiceItem>,
    val taxPercent: Double,
    val discount: Double,
    val paidAmount: Double,
    val status: String, // Draft, Sent, Partial, Paid, Overdue
    val notes: String = ""
) {
    val subtotal: Double get() = items.sumOf { it.lineTotal }
    val taxableAmount: Double get() = (subtotal - discount).coerceAtLeast(0.0)
    val taxAmount: Double get() = taxableAmount * (taxPercent / 100.0)
    val grandTotal: Double get() = taxableAmount + taxAmount
    val balanceDue: Double get() = (grandTotal - paidAmount).coerceAtLeast(0.0)
}

@JsonClass(generateAdapter = true)
data class PaymentRecord(
    val id: String,
    val receiptNo: String,
    val clientId: String,
    val invoiceId: String? = null,
    val amount: Double,
    val paymentDate: String,
    val mode: String, // NEFT/RTGS, UPI, Cheque, Card, Cash
    val referenceNo: String,
    val notes: String = ""
)

@JsonClass(generateAdapter = true)
data class MonthlyBudgetItem(
    val id: String,
    val month: String, // YYYY-MM
    val category: String,
    val plannedAmount: Double,
    val actualAmount: Double,
    val notes: String = ""
) {
    val variance: Double get() = plannedAmount - actualAmount
}

@JsonClass(generateAdapter = true)
data class AnnualBudgetItem(
    val id: String,
    val fiscalYear: String, // e.g., FY 2026-27
    val category: String,
    val department: String,
    val q1Planned: Double,
    val q2Planned: Double,
    val q3Planned: Double,
    val q4Planned: Double,
    val actualYtd: Double,
    val notes: String = ""
) {
    val annualPlanned: Double get() = q1Planned + q2Planned + q3Planned + q4Planned
    val remainingBudget: Double get() = annualPlanned - actualYtd
}

@JsonClass(generateAdapter = true)
data class InvestmentRecord(
    val id: String,
    val instrumentName: String,
    val assetClass: String, // Fixed Deposit, Mutual Fund, Government Bond, Equity, Business CapEx, Emergency Reserve
    val goal: String,
    val plannedAmount: Double,
    val actualInvested: Double,
    val currentValue: Double,
    val expectedReturnPct: Double,
    val investmentDate: String,
    val maturityDate: String,
    val status: String, // Planned, Active, Matured
    val notes: String = ""
) {
    val unrealizedGain: Double get() = currentValue - actualInvested
    val roiPercent: Double get() = if (actualInvested > 0.0) ((currentValue - actualInvested) / actualInvested) * 100.0 else 0.0
}

@JsonClass(generateAdapter = true)
data class BusinessSettings(
    val companyName: String = "PREMAM ENDEAVOR",
    val tagline: String = "Business Management & Accounting Practice",
    val address: String = "Suite 402, Meridian Corporate Hub, Nariman Point, Mumbai 400021",
    val phone: String = "+91 22 4890 3120",
    val email: String = "accounts@premamendeavor.demo",
    val taxId: String = "27AABCP4921M1Z5",
    val currencySymbol: String = "₹",
    val defaultTaxPercent: Double = 18.0,
    val darkMode: Boolean = false,
    val activeMonth: String = "2026-12",
    val activeFiscalYear: String = "FY 2026-27"
)

@JsonClass(generateAdapter = true)
data class AppDatabaseSnapshot(
    val schemaVersion: Int = 1,
    val isDemoData: Boolean = true,
    val lastUpdatedIso: String = "2026-12-07T23:40:00",
    val settings: BusinessSettings = BusinessSettings(),
    val clients: List<ClientRecord> = emptyList(),
    val documents: List<ClientDocument> = emptyList(),
    val workTasks: List<WorkTask> = emptyList(),
    val accountingEntries: List<AccountingEntry> = emptyList(),
    val invoices: List<InvoiceRecord> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val monthlyBudgets: List<MonthlyBudgetItem> = emptyList(),
    val annualBudgets: List<AnnualBudgetItem> = emptyList(),
    val investments: List<InvestmentRecord> = emptyList()
)
