package com.example.ui

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.AppDatabaseSnapshot
import com.example.data.ClientRecord
import com.example.data.InvoiceRecord

object PrintHelper {

    fun printHtmlDocument(context: Context, jobName: String, html: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    ?: return
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(
                    jobName,
                    adapter,
                    PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .build()
                )
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    fun buildInvoiceHtml(
        snapshot: AppDatabaseSnapshot,
        invoice: InvoiceRecord,
        client: ClientRecord?
    ): String {
        val s = snapshot.settings
        val sym = s.currencySymbol
        val itemRows = invoice.items.joinToString("\n") { item ->
            """
            <tr>
              <td>${escape(item.description)}</td>
              <td class="num">${item.quantity}</td>
              <td class="num">${Formatters.formatCurrency(item.rate, sym, 2)}</td>
              <td class="num">${Formatters.formatCurrency(item.lineTotal, sym, 2)}</td>
            </tr>
            """.trimIndent()
        }

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <style>
            body { font-family: sans-serif; color: #0F172A; margin: 28px; font-size: 12px; }
            .header { display: flex; justify-content: space-between; border-bottom: 3px solid #0B2943; padding-bottom: 14px; margin-bottom: 18px; }
            .brand { font-size: 20px; font-weight: bold; color: #0B2943; letter-spacing: 0.5px; }
            .sub { color: #0D9488; font-weight: 600; margin-top: 2px; }
            .meta { text-align: right; }
            .badge { display: inline-block; padding: 3px 8px; background: #CCFBF1; color: #042F2E; border-radius: 4px; font-weight: bold; font-size: 11px; }
            .grid { display: flex; justify-content: space-between; margin-bottom: 18px; }
            .box { width: 48%; background: #F8FAFC; border: 1px solid #E2E8F0; padding: 10px 12px; border-radius: 6px; }
            .box h4 { margin: 0 0 6px 0; color: #0B2943; font-size: 11px; text-transform: uppercase; }
            table { width: 100%; border-collapse: collapse; margin-top: 10px; }
            th { background: #0B2943; color: #FFFFFF; text-align: left; padding: 8px; font-size: 11px; }
            td { padding: 8px; border-bottom: 1px solid #E2E8F0; }
            .num { text-align: right; font-family: monospace; }
            .totals { width: 45%; margin-left: auto; margin-top: 14px; }
            .totals td { border-bottom: 1px solid #E2E8F0; padding: 5px 8px; }
            .grand { background: #0B2943; color: #FFF; font-weight: bold; }
            .footer { margin-top: 28px; border-top: 1px solid #CBD5E1; padding-top: 10px; font-size: 10px; color: #475569; display: flex; justify-content: space-between; }
          </style>
        </head>
        <body>
          <div class="header">
            <div>
              <div class="brand">${escape(s.companyName)}</div>
              ${if (s.tagline.isNotBlank()) "<div class=\"sub\">${escape(s.tagline)}</div>" else ""}
              ${if (s.address.isNotBlank()) "<div>${escape(s.address)}</div>" else ""}
              ${if (s.phone.isNotBlank() || s.email.isNotBlank()) "<div>${listOf(s.phone, s.email).filter { it.isNotBlank() }.joinToString(" | ") { escape(it) }}</div>" else ""}
              ${if (s.taxId.isNotBlank()) "<div>Tax ID / GSTIN: ${escape(s.taxId)}</div>" else ""}
            </div>
            <div class="meta">
              <div style="font-size:18px;font-weight:bold;color:#0B2943;">TAX INVOICE</div>
              <div style="margin:4px 0;"><strong>${escape(invoice.invoiceNo)}</strong></div>
              <div>Issue Date: ${escape(invoice.issueDate)}</div>
              <div>Due Date: ${escape(invoice.dueDate)}</div>
              <div style="margin-top:6px;"><span class="badge">${escape(invoice.status.uppercase())}</span></div>
            </div>
          </div>

          <div class="grid">
            <div class="box">
              <h4>Bill To</h4>
              <strong>${escape(client?.businessName ?: "Client")}</strong><br/>
              Attn: ${escape(client?.contactPerson ?: "-")}<br/>
              ${escape(client?.address?.ifBlank { "-" } ?: "-")}<br/>
              GSTIN/PAN: ${escape(client?.gstinPan?.ifBlank { "-" } ?: "-")}
            </div>
            <div class="box">
              <h4>Notes & Payment Terms</h4>
              ${escape(invoice.notes.ifBlank { "Payment due on or before due date." })}
            </div>
          </div>

          <table>
            <thead>
              <tr>
                <th>Description</th>
                <th class="num">Qty</th>
                <th class="num">Rate</th>
                <th class="num">Amount</th>
              </tr>
            </thead>
            <tbody>
              $itemRows
            </tbody>
          </table>

          <table class="totals">
            <tr><td>Subtotal</td><td class="num">${Formatters.formatCurrency(invoice.subtotal, sym, 2)}</td></tr>
            <tr><td>Discount</td><td class="num">-${Formatters.formatCurrency(invoice.discount, sym, 2)}</td></tr>
            <tr><td>Tax (${invoice.taxPercent}%)</td><td class="num">${Formatters.formatCurrency(invoice.taxAmount, sym, 2)}</td></tr>
            <tr class="grand"><td>Grand Total</td><td class="num">${Formatters.formatCurrency(invoice.grandTotal, sym, 2)}</td></tr>
            <tr><td>Paid Amount</td><td class="num">${Formatters.formatCurrency(invoice.paidAmount, sym, 2)}</td></tr>
            <tr><td><strong>Balance Due</strong></td><td class="num"><strong>${Formatters.formatCurrency(invoice.balanceDue, sym, 2)}</strong></td></tr>
          </table>

          <div class="footer">
            <div>Generated locally by ${escape(s.companyName)} BMS</div>
            <div>Authorized Signatory</div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun buildMisReportHtml(
        snapshot: AppDatabaseSnapshot,
        reportTitle: String
    ): String {
        val s = snapshot.settings
        val sym = s.currencySymbol
        val totalIncome = snapshot.accountingEntries.filter { it.type == "Income" }.sumOf { it.amount }
        val totalExpense = snapshot.accountingEntries.filter { it.type == "Expense" }.sumOf { it.amount }
        val totalInvoiced = snapshot.invoices.sumOf { it.grandTotal }
        val totalCollected = snapshot.invoices.sumOf { it.paidAmount }
        val totalOutstanding = snapshot.invoices.sumOf { it.balanceDue }

        val clientRows = if (snapshot.clients.isEmpty()) {
            """<tr><td colspan="6" style="text-align:center;color:#64748B;">No client records entered yet.</td></tr>"""
        } else {
            snapshot.clients.joinToString("\n") { c ->
                val billed = snapshot.invoices.filter { it.clientId == c.id }.sumOf { it.grandTotal }
                val paid = snapshot.invoices.filter { it.clientId == c.id }.sumOf { it.paidAmount }
                val due = (billed - paid).coerceAtLeast(0.0)
                val tasksDone = snapshot.workTasks.count { it.clientId == c.id && it.status == "Completed" }
                val tasksTotal = snapshot.workTasks.count { it.clientId == c.id }
                """
                <tr>
                  <td>${escape(c.code)} - ${escape(c.businessName)}</td>
                  <td>${escape(c.status)}</td>
                  <td class="num">$tasksDone / $tasksTotal</td>
                  <td class="num">${Formatters.formatCurrency(billed, sym)}</td>
                  <td class="num">${Formatters.formatCurrency(paid, sym)}</td>
                  <td class="num">${Formatters.formatCurrency(due, sym)}</td>
                </tr>
                """.trimIndent()
            }
        }

        val monthBudgets = snapshot.monthlyBudgets.filter { it.month == s.activeMonth }
        val budgetRows = if (monthBudgets.isEmpty()) {
            """<tr><td colspan="4" style="text-align:center;color:#64748B;">No monthly budget entries for ${escape(s.activeMonth)}.</td></tr>"""
        } else {
            monthBudgets.joinToString("\n") { b ->
                """
                <tr>
                  <td>${escape(b.category)}</td>
                  <td class="num">${Formatters.formatCurrency(b.plannedAmount, sym)}</td>
                  <td class="num">${Formatters.formatCurrency(b.actualAmount, sym)}</td>
                  <td class="num">${Formatters.formatCurrency(b.variance, sym)}</td>
                </tr>
                """.trimIndent()
            }
        }

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <style>
            body { font-family: sans-serif; color: #0F172A; margin: 26px; font-size: 12px; }
            .top { border-bottom: 3px solid #0B2943; padding-bottom: 10px; margin-bottom: 16px; display: flex; justify-content: space-between; }
            .title { font-size: 18px; font-weight: bold; color: #0B2943; }
            .sub { color: #0D9488; font-weight: 600; }
            .kpis { display: flex; gap: 10px; margin-bottom: 16px; }
            .kpi { flex: 1; border: 1px solid #CBD5E1; border-radius: 6px; padding: 8px 10px; background: #F8FAFC; }
            .kpi .lbl { font-size: 10px; color: #475569; text-transform: uppercase; }
            .kpi .val { font-size: 15px; font-weight: bold; color: #0B2943; margin-top: 3px; }
            h3 { color: #0B2943; border-left: 4px solid #0D9488; padding-left: 8px; margin: 18px 0 8px 0; }
            table { width: 100%; border-collapse: collapse; margin-bottom: 12px; }
            th { background: #0B2943; color: #FFF; padding: 7px 8px; text-align: left; font-size: 11px; }
            td { padding: 6px 8px; border-bottom: 1px solid #E2E8F0; }
            .num { text-align: right; font-family: monospace; }
            .note { margin-top: 20px; font-size: 10px; color: #64748B; }
          </style>
        </head>
        <body>
          <div class="top">
            <div>
              <div class="title">${escape(s.companyName)} — ${escape(reportTitle)}</div>
              <div class="sub">${if (s.tagline.isNotBlank()) "${escape(s.tagline)} | " else ""}Period: ${escape(s.activeMonth)} (${escape(s.activeFiscalYear)})</div>
            </div>
            <div style="text-align:right;">
              <div>Generated: ${Formatters.todayIso()}</div>
              <div><strong>LOCAL MIS REPORT</strong></div>
            </div>
          </div>

          <div class="kpis">
            <div class="kpi"><div class="lbl">Total Income</div><div class="val">${Formatters.formatCurrency(totalIncome, sym)}</div></div>
            <div class="kpi"><div class="lbl">Total Expenses</div><div class="val">${Formatters.formatCurrency(totalExpense, sym)}</div></div>
            <div class="kpi"><div class="lbl">Net Surplus</div><div class="val">${Formatters.formatCurrency(totalIncome - totalExpense, sym)}</div></div>
            <div class="kpi"><div class="lbl">Invoiced</div><div class="val">${Formatters.formatCurrency(totalInvoiced, sym)}</div></div>
            <div class="kpi"><div class="lbl">Collected</div><div class="val">${Formatters.formatCurrency(totalCollected, sym)}</div></div>
            <div class="kpi"><div class="lbl">Outstanding</div><div class="val">${Formatters.formatCurrency(totalOutstanding, sym)}</div></div>
          </div>

          <h3>Client Billing, Collections & Delivery</h3>
          <table>
            <thead>
              <tr>
                <th>Client</th>
                <th>Status</th>
                <th class="num">Tasks</th>
                <th class="num">Billed</th>
                <th class="num">Collected</th>
                <th class="num">Outstanding</th>
              </tr>
            </thead>
            <tbody>$clientRows</tbody>
          </table>

          <h3>Monthly Budget Variance (${escape(s.activeMonth)})</h3>
          <table>
            <thead>
              <tr>
                <th>Category</th>
                <th class="num">Planned</th>
                <th class="num">Actual</th>
                <th class="num">Variance</th>
              </tr>
            </thead>
            <tbody>$budgetRows</tbody>
          </table>

          <div class="note">
            MIS Report generated locally on device by ${escape(s.companyName)} BMS.
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    private fun escape(raw: String): String {
        return raw
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
