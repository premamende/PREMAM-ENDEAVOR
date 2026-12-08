package com.example.data

object DemoDataSeed {

    fun createSeed(): AppDatabaseSnapshot {
        val clients = listOf(
            ClientRecord(
                id = "cl_1",
                code = "PE-101",
                businessName = "Apex Precision Engineering Pvt Ltd",
                contactPerson = "Rajesh Kulkarni",
                phone = "+91 98201 44120",
                email = "finance@apexprecision.demo",
                gstinPan = "27AABCA4512D1Z8",
                serviceType = "GST, Statutory Audit & Bookkeeping",
                monthlyRetainer = 45000.0,
                status = "Retainer",
                address = "Plot C-14, MIDC Chakan, Pune 410501",
                notes = "Quarterly board pack & monthly GSTR-1/3B"
            ),
            ClientRecord(
                id = "cl_2",
                code = "PE-102",
                businessName = "Verdant Organics Agro LLP",
                contactPerson = "Meera Deshmukh",
                phone = "+91 98450 77891",
                email = "accounts@verdantagro.demo",
                gstinPan = "29AAEFV8821K1Z2",
                serviceType = "Monthly Accounting & TDS Compliance",
                monthlyRetainer = 28000.0,
                status = "Retainer",
                address = "42 Indiranagar 2nd Stage, Bengaluru 560038",
                notes = "Export LUT renewal due in Q4"
            ),
            ClientRecord(
                id = "cl_3",
                code = "PE-103",
                businessName = "Nautica Maritime Logistics Ltd",
                contactPerson = "Vikram Nair",
                phone = "+91 98192 55004",
                email = "treasury@nauticalogistics.demo",
                gstinPan = "27AAACN7732P1Z6",
                serviceType = "Virtual CFO & MIS Advisory",
                monthlyRetainer = 75000.0,
                status = "Active",
                address = "Ballard Estate, Fort, Mumbai 400001",
                notes = "Multi-branch consolidation & working capital MIS"
            ),
            ClientRecord(
                id = "cl_4",
                code = "PE-104",
                businessName = "Solstice Retail Concepts",
                contactPerson = "Ananya Verma",
                phone = "+91 99104 33812",
                email = "billing@solsticeretail.demo",
                gstinPan = "07AAJFS2190M1Z4",
                serviceType = "Payroll, GST & Inventory Reconciliation",
                monthlyRetainer = 32000.0,
                status = "Active",
                address = "Connaught Place Block B, New Delhi 110001",
                notes = "14 retail POS outlets reconciled monthly"
            ),
            ClientRecord(
                id = "cl_5",
                code = "PE-105",
                businessName = "Crestline Health Diagnostics",
                contactPerson = "Dr. Siddharth Rao",
                phone = "+91 98862 11907",
                email = "admin@crestlinediag.demo",
                gstinPan = "36AABCC6190R1Z1",
                serviceType = "Income Tax & Fixed Asset Register",
                monthlyRetainer = 24000.0,
                status = "Active",
                address = "Banjara Hills Road 12, Hyderabad 500034",
                notes = "Medical equipment depreciation schedule"
            ),
            ClientRecord(
                id = "cl_6",
                code = "PE-106",
                businessName = "Saffron Hospitality Ventures",
                contactPerson = "Kabir Malhotra",
                phone = "+91 97690 88210",
                email = "ops@saffronhospitality.demo",
                gstinPan = "27AADCS9032B1Z9",
                serviceType = "Internal Audit & Tax Advisory",
                monthlyRetainer = 0.0,
                status = "Inactive",
                address = "Juhu Tara Road, Mumbai 400049",
                notes = "Project engagement concluded; archival records retained"
            )
        )

        val documents = listOf(
            ClientDocument(
                id = "doc_1",
                clientId = "cl_1",
                title = "GSTR-3B Summary & Challan - Nov 2026",
                category = "GST Filing",
                period = "Nov 2026",
                fileName = "Apex_GSTR3B_Nov2026.pdf",
                mimeType = "application/pdf",
                fileSizeBytes = 428_510,
                referenceNo = "ARN-AA271126008921",
                uploadedDate = "2026-12-03",
                status = "Verified",
                notes = "ITC matched with GSTR-2B 100%"
            ),
            ClientDocument(
                id = "doc_2",
                clientId = "cl_1",
                title = "Certificate of Incorporation & PAN KYC",
                category = "KYC",
                period = "Permanent",
                fileName = "Apex_COI_PAN_KYC.pdf",
                mimeType = "application/pdf",
                fileSizeBytes = 1_240_880,
                referenceNo = "CIN-U29100MH2018PTC",
                uploadedDate = "2026-04-12",
                status = "Verified",
                notes = "Master KYC verified against MCA portal"
            ),
            ClientDocument(
                id = "doc_3",
                clientId = "cl_2",
                title = "TDS Form 26Q Quarterly Working Sheet",
                category = "Tax Return",
                period = "Q2 FY 2026-27",
                fileName = "Verdant_TDS_26Q_Q2.xlsx",
                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                fileSizeBytes = 184_320,
                referenceNo = "TDS-Q2-88412",
                uploadedDate = "2026-11-28",
                status = "Verified",
                notes = "194C & 194J deductions reconciled"
            ),
            ClientDocument(
                id = "doc_4",
                clientId = "cl_3",
                title = "Virtual CFO Retainer Engagement Letter",
                category = "Agreement",
                period = "FY 2026-27",
                fileName = "Nautica_vCFO_Agreement_2026.pdf",
                mimeType = "application/pdf",
                fileSizeBytes = 892_100,
                referenceNo = "AGR-PE-2026-03",
                uploadedDate = "2026-04-02",
                status = "Verified",
                notes = "Signed by Managing Director"
            ),
            ClientDocument(
                id = "doc_5",
                clientId = "cl_4",
                title = "POS Sales vs Bank Settlement Audit Trail",
                category = "Audit Working Paper",
                period = "Nov 2026",
                fileName = "Solstice_POS_Reconciliation.csv",
                mimeType = "text/csv",
                fileSizeBytes = 312_400,
                referenceNo = "AUD-SOL-1126",
                uploadedDate = "2026-12-05",
                status = "Pending Review",
                notes = "2 gateway batches pending T+2 settlement confirmation"
            ),
            ClientDocument(
                id = "doc_6",
                clientId = "cl_5",
                title = "Provisional Trial Balance & Depreciation Schedule",
                category = "Financial Statement",
                period = "H1 FY 2026-27",
                fileName = "Crestline_H1_TrialBalance.pdf",
                mimeType = "application/pdf",
                fileSizeBytes = 564_900,
                referenceNo = "FS-CR-2026H1",
                uploadedDate = "2026-11-18",
                status = "Verified",
                notes = "Reviewed with partner"
            )
        )

        val workTasks = listOf(
            WorkTask(
                id = "wt_1",
                clientId = "cl_1",
                month = "2026-12",
                title = "GSTR-1 & GSTR-3B Monthly Return Filing",
                serviceCategory = "GST Return",
                dueDate = "2026-12-11",
                assignedTo = "Priya Sharma",
                priority = "High",
                billingAmount = 15000.0,
                status = "Completed",
                notes = "B2B invoices reconciled with e-way bills"
            ),
            WorkTask(
                id = "wt_2",
                clientId = "cl_2",
                month = "2026-12",
                title = "Monthly Bookkeeping & Bank Reconciliation",
                serviceCategory = "Bookkeeping",
                dueDate = "2026-12-14",
                assignedTo = "Arjun Mehta",
                priority = "Medium",
                billingAmount = 18000.0,
                status = "In Progress",
                notes = "HDFC & ICICI statements imported"
            ),
            WorkTask(
                id = "wt_3",
                clientId = "cl_3",
                month = "2026-12",
                title = "Executive Cash Flow & Margin MIS Deck",
                serviceCategory = "MIS & Advisory",
                dueDate = "2026-12-15",
                assignedTo = "Premam Partner",
                priority = "High",
                billingAmount = 45000.0,
                status = "Under Review",
                notes = "Awaiting port demurrage variance note"
            ),
            WorkTask(
                id = "wt_4",
                clientId = "cl_4",
                month = "2026-12",
                title = "Staff Payroll, PF & ESIC Monthly Challans",
                serviceCategory = "Payroll",
                dueDate = "2026-12-15",
                assignedTo = "Neha Joshi",
                priority = "High",
                billingAmount = 12000.0,
                status = "Pending",
                notes = "48 employees across 14 stores"
            ),
            WorkTask(
                id = "wt_5",
                clientId = "cl_5",
                month = "2026-12",
                title = "Advance Tax Q3 Computation & Challan",
                serviceCategory = "Taxation",
                dueDate = "2026-12-15",
                assignedTo = "Priya Sharma",
                priority = "High",
                billingAmount = 16000.0,
                status = "Completed",
                notes = "75% cumulative liability computed"
            ),
            WorkTask(
                id = "wt_6",
                clientId = "cl_1",
                month = "2026-12",
                title = "TDS Monthly Payment u/s 194C & 194J",
                serviceCategory = "TDS Filing",
                dueDate = "2026-12-07",
                assignedTo = "Arjun Mehta",
                priority = "Medium",
                billingAmount = 8000.0,
                status = "Completed",
                notes = "Challan ITNS 281 deposited"
            ),
            WorkTask(
                id = "wt_7",
                clientId = "cl_3",
                month = "2026-11",
                title = "Nov 2026 Consolidated P&L & Variance Pack",
                serviceCategory = "MIS & Advisory",
                dueDate = "2026-11-20",
                assignedTo = "Premam Partner",
                priority = "High",
                billingAmount = 75000.0,
                status = "Completed",
                notes = "Delivered to board"
            ),
            WorkTask(
                id = "wt_8",
                clientId = "cl_4",
                month = "2026-11",
                title = "Nov 2026 GSTR-3B & ITC Match",
                serviceCategory = "GST Return",
                dueDate = "2026-11-20",
                assignedTo = "Neha Joshi",
                priority = "Medium",
                billingAmount = 20000.0,
                status = "Completed",
                notes = "Filed on time"
            )
        )

        val accountingEntries = listOf(
            // Dec 2026
            AccountingEntry("acc_1", "2026-12-02", "Income", "Retainer Fees", "Nautica Maritime Logistics Ltd", "cl_3", "NEFT/RTGS", 88500.0, "RV-2612-01", "Inv PE-2026-104 settlement"),
            AccountingEntry("acc_2", "2026-12-04", "Income", "Retainer Fees", "Apex Precision Engineering Pvt Ltd", "cl_1", "NEFT/RTGS", 53100.0, "RV-2612-02", "Inv PE-2026-105 full payment"),
            AccountingEntry("acc_3", "2026-12-05", "Income", "Tax & Audit Fees", "Verdant Organics Agro LLP", "cl_2", "UPI", 20000.0, "RV-2612-03", "Part payment on Inv PE-2026-106"),
            AccountingEntry("acc_4", "2026-12-01", "Expense", "Office Rent", "Meridian Corporate Premises", null, "NEFT/RTGS", 42000.0, "PV-2612-01", "Dec 2026 office lease"),
            AccountingEntry("acc_5", "2026-12-03", "Expense", "Staff Salaries", "Practice Staff Payroll", null, "NEFT/RTGS", 118000.0, "PV-2612-02", "4 team members Dec salary"),
            AccountingEntry("acc_6", "2026-12-05", "Expense", "Software & Cloud Tools", "Accounting & Compliance Suite", null, "Card", 9400.0, "PV-2612-03", "Tax utility & backup licenses"),
            AccountingEntry("acc_7", "2026-12-06", "Expense", "Utilities & Telecom", "Fiber Internet & Power", null, "UPI", 5200.0, "PV-2612-04", "Monthly utilities"),
            AccountingEntry("acc_8", "2026-12-07", "Expense", "Client Travel & Conveyance", "Pune MIDC Audit Visit", null, "Card", 4800.0, "PV-2612-05", "On-site inventory verification"),
            // Earlier months for trend chart
            AccountingEntry("acc_9", "2026-11-12", "Income", "Retainer Fees", "Nautica Maritime Logistics Ltd", "cl_3", "NEFT/RTGS", 145000.0, "RV-2611-01", "Nov retainers & advisory"),
            AccountingEntry("acc_10", "2026-11-18", "Income", "Tax & Audit Fees", "Solstice Retail Concepts", "cl_4", "NEFT/RTGS", 78000.0, "RV-2611-02", "Nov GST & payroll billing"),
            AccountingEntry("acc_11", "2026-11-05", "Expense", "Staff Salaries", "Practice Staff Payroll", null, "NEFT/RTGS", 118000.0, "PV-2611-01", "Nov payroll"),
            AccountingEntry("acc_12", "2026-11-10", "Expense", "Office Rent", "Meridian Corporate Premises", null, "NEFT/RTGS", 42000.0, "PV-2611-02", "Nov rent"),
            AccountingEntry("acc_13", "2026-10-15", "Income", "Retainer Fees", "Multiple Clients", null, "NEFT/RTGS", 210000.0, "RV-2610-01", "Oct collections"),
            AccountingEntry("acc_14", "2026-10-08", "Expense", "Operating Expenses", "Payroll, Rent & Ops", null, "NEFT/RTGS", 164000.0, "PV-2610-01", "Oct operating outgo"),
            AccountingEntry("acc_15", "2026-09-14", "Income", "Tax & Audit Fees", "Annual Tax Season Billing", null, "NEFT/RTGS", 248000.0, "RV-2609-01", "Tax filing season fees"),
            AccountingEntry("acc_16", "2026-09-10", "Expense", "Operating Expenses", "Payroll, Rent & Contractors", null, "NEFT/RTGS", 172000.0, "PV-2609-01", "Sep operating outgo"),
            AccountingEntry("acc_17", "2026-08-18", "Income", "Retainer Fees", "Monthly Retainer Batch", null, "NEFT/RTGS", 192000.0, "RV-2608-01", "Aug collections"),
            AccountingEntry("acc_18", "2026-08-06", "Expense", "Operating Expenses", "Payroll, Rent & Software", null, "NEFT/RTGS", 155000.0, "PV-2608-01", "Aug operating outgo"),
            AccountingEntry("acc_19", "2026-07-16", "Income", "Retainer Fees", "Q2 Kickoff Retainers", null, "NEFT/RTGS", 184000.0, "RV-2607-01", "Jul collections"),
            AccountingEntry("acc_20", "2026-07-05", "Expense", "Operating Expenses", "Payroll & Office", null, "NEFT/RTGS", 149000.0, "PV-2607-01", "Jul operating outgo")
        )

        val invoices = listOf(
            InvoiceRecord(
                id = "inv_1",
                invoiceNo = "PE-2026-104",
                clientId = "cl_3",
                issueDate = "2026-11-25",
                dueDate = "2026-12-05",
                items = listOf(
                    InvoiceItem("Virtual CFO & Treasury MIS Retainer (Nov 2026)", 1.0, 60000.0),
                    InvoiceItem("Multi-branch Cash Flow Consolidation", 1.0, 15000.0)
                ),
                taxPercent = 18.0,
                discount = 0.0,
                paidAmount = 88500.0,
                status = "Paid",
                notes = "Settled in full via NEFT"
            ),
            InvoiceRecord(
                id = "inv_2",
                invoiceNo = "PE-2026-105",
                clientId = "cl_1",
                issueDate = "2026-12-01",
                dueDate = "2026-12-10",
                items = listOf(
                    InvoiceItem("Monthly GST, Statutory & Bookkeeping Retainer", 1.0, 45000.0)
                ),
                taxPercent = 18.0,
                discount = 0.0,
                paidAmount = 53100.0,
                status = "Paid",
                notes = "Thank you for timely remittance"
            ),
            InvoiceRecord(
                id = "inv_3",
                invoiceNo = "PE-2026-106",
                clientId = "cl_2",
                issueDate = "2026-12-01",
                dueDate = "2026-12-15",
                items = listOf(
                    InvoiceItem("Monthly Accounting & TDS Retainer", 1.0, 28000.0),
                    InvoiceItem("Q2 Form 26Q Filing Support", 1.0, 5000.0)
                ),
                taxPercent = 18.0,
                discount = 1000.0,
                paidAmount = 20000.0,
                status = "Partial",
                notes = "Balance ₹17,760 scheduled on 15 Dec"
            ),
            InvoiceRecord(
                id = "inv_4",
                invoiceNo = "PE-2026-107",
                clientId = "cl_4",
                issueDate = "2026-12-02",
                dueDate = "2026-12-16",
                items = listOf(
                    InvoiceItem("Payroll & Compliance Retainer (48 staff)", 1.0, 22000.0),
                    InvoiceItem("14-Outlet POS Settlement Reconciliation", 1.0, 10000.0)
                ),
                taxPercent = 18.0,
                discount = 0.0,
                paidAmount = 0.0,
                status = "Sent",
                notes = "Invoice emailed to accounts@solstice"
            ),
            InvoiceRecord(
                id = "inv_5",
                invoiceNo = "PE-2026-102",
                clientId = "cl_5",
                issueDate = "2026-11-10",
                dueDate = "2026-11-25",
                items = listOf(
                    InvoiceItem("H1 Fixed Asset & Depreciation Schedule Review", 1.0, 24000.0)
                ),
                taxPercent = 18.0,
                discount = 0.0,
                paidAmount = 0.0,
                status = "Overdue",
                notes = "Follow-up reminder sent"
            )
        )

        val payments = listOf(
            PaymentRecord(
                id = "pay_1",
                receiptNo = "RCPT-2612-01",
                clientId = "cl_3",
                invoiceId = "inv_1",
                amount = 88500.0,
                paymentDate = "2026-12-02",
                mode = "NEFT/RTGS",
                referenceNo = "HDFCR5202612029941",
                notes = "Full settlement against PE-2026-104"
            ),
            PaymentRecord(
                id = "pay_2",
                receiptNo = "RCPT-2612-02",
                clientId = "cl_1",
                invoiceId = "inv_2",
                amount = 53100.0,
                paymentDate = "2026-12-04",
                mode = "NEFT/RTGS",
                referenceNo = "ICICR202612047120",
                notes = "Full settlement against PE-2026-105"
            ),
            PaymentRecord(
                id = "pay_3",
                receiptNo = "RCPT-2612-03",
                clientId = "cl_2",
                invoiceId = "inv_3",
                amount = 20000.0,
                paymentDate = "2026-12-05",
                mode = "UPI",
                referenceNo = "UPI-634011892201",
                notes = "Advance tranche on PE-2026-106"
            )
        )

        val monthlyBudgets = listOf(
            MonthlyBudgetItem("mb_1", "2026-12", "Staff Salaries", 120000.0, 118000.0, "4 core staff + internship stipend"),
            MonthlyBudgetItem("mb_2", "2026-12", "Office Rent", 42000.0, 42000.0, "Fixed corporate suite lease"),
            MonthlyBudgetItem("mb_3", "2026-12", "Software & Cloud Tools", 12000.0, 9400.0, "Tax software, e-sign & office suite"),
            MonthlyBudgetItem("mb_4", "2026-12", "Utilities & Telecom", 6500.0, 5200.0, "Electricity & leased internet"),
            MonthlyBudgetItem("mb_5", "2026-12", "Client Travel & Conveyance", 8000.0, 4800.0, "Audit site visits"),
            MonthlyBudgetItem("mb_6", "2026-12", "Marketing & Client Hospitality", 7500.0, 3200.0, "Year-end client reviews"),
            MonthlyBudgetItem("mb_7", "2026-11", "Staff Salaries", 120000.0, 118000.0, "Nov payroll"),
            MonthlyBudgetItem("mb_8", "2026-11", "Office Rent", 42000.0, 42000.0, "Nov lease"),
            MonthlyBudgetItem("mb_9", "2026-11", "Software & Cloud Tools", 12000.0, 13400.0, "Annual renewal spike")
        )

        val annualBudgets = listOf(
            AnnualBudgetItem("ab_1", "FY 2026-27", "Staff Salaries & Benefits", "Delivery & Compliance", 360000.0, 360000.0, 375000.0, 390000.0, 1065000.0, "Includes Q4 appraisal adjustment"),
            AnnualBudgetItem("ab_2", "FY 2026-27", "Office Premises & Facilities", "Administration", 126000.0, 126000.0, 126000.0, 132000.0, 378000.0, "Lease escalation 5% in Q4"),
            AnnualBudgetItem("ab_3", "FY 2026-27", "Technology & Practice Software", "IT & Operations", 36000.0, 36000.0, 42000.0, 36000.0, 104000.0, "GST/TDS compliance licenses"),
            AnnualBudgetItem("ab_4", "FY 2026-27", "Professional Development & Advisory", "Partner Office", 25000.0, 20000.0, 30000.0, 25000.0, 62000.0, "CPE seminars & audit standards"),
            AnnualBudgetItem("ab_5", "FY 2026-27", "Client Acquisition & Travel", "Business Dev", 30000.0, 35000.0, 40000.0, 35000.0, 91000.0, "Regional audit visits")
        )

        val investments = listOf(
            InvestmentRecord(
                id = "invst_1",
                instrumentName = "HDFC Corporate Term Deposit",
                assetClass = "Fixed Deposit",
                goal = "Working Capital Reserve",
                plannedAmount = 500000.0,
                actualInvested = 500000.0,
                currentValue = 532500.0,
                expectedReturnPct = 7.4,
                investmentDate = "2026-04-15",
                maturityDate = "2027-04-15",
                status = "Active",
                notes = "Auto-renewal with quarterly interest compounding"
            ),
            InvestmentRecord(
                id = "invst_2",
                instrumentName = "Nifty 50 Index Direct Growth",
                assetClass = "Mutual Fund",
                goal = "Long-Term Practice Corpus",
                plannedAmount = 300000.0,
                actualInvested = 260000.0,
                currentValue = 294800.0,
                expectedReturnPct = 12.5,
                investmentDate = "2026-05-01",
                maturityDate = "2031-05-01",
                status = "Active",
                notes = "Monthly SIP of ₹30,000"
            ),
            InvestmentRecord(
                id = "invst_3",
                instrumentName = "RBI Floating Rate Savings Bond",
                assetClass = "Government Bond",
                goal = "Tax & Statutory Contingency",
                plannedAmount = 250000.0,
                actualInvested = 250000.0,
                currentValue = 264100.0,
                expectedReturnPct = 8.05,
                investmentDate = "2026-06-10",
                maturityDate = "2033-06-10",
                status = "Active",
                notes = "Sovereign backed semi-annual payout"
            ),
            InvestmentRecord(
                id = "invst_4",
                instrumentName = "Practice Workstation & Server Upgrade",
                assetClass = "Business CapEx",
                goal = "Q4 Office Infrastructure",
                plannedAmount = 180000.0,
                actualInvested = 95000.0,
                currentValue = 95000.0,
                expectedReturnPct = 0.0,
                investmentDate = "2026-10-20",
                maturityDate = "2027-02-28",
                status = "Active",
                notes = "Phase 1 laptops procured; Phase 2 planned Jan 2027"
            ),
            InvestmentRecord(
                id = "invst_5",
                instrumentName = "Liquid Overnight Treasury Fund",
                assetClass = "Emergency Reserve",
                goal = "3-Month Payroll Buffer",
                plannedAmount = 400000.0,
                actualInvested = 0.0,
                currentValue = 0.0,
                expectedReturnPct = 6.6,
                investmentDate = "2027-01-10",
                maturityDate = "Open-ended",
                status = "Planned",
                notes = "Scheduled allocation from Q3 collections"
            )
        )

        return AppDatabaseSnapshot(
            schemaVersion = 1,
            isDemoData = true,
            lastUpdatedIso = "2026-12-07T23:40:00",
            settings = BusinessSettings(),
            clients = clients,
            documents = documents,
            workTasks = workTasks,
            accountingEntries = accountingEntries,
            invoices = invoices,
            payments = payments,
            monthlyBudgets = monthlyBudgets,
            annualBudgets = annualBudgets,
            investments = investments
        )
    }
}
