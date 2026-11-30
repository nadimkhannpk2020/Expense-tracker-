package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.TransactionType
import java.io.File
import java.io.FileOutputStream

object ExportManager {

    private fun exportsDir(context: Context): File {
        return File(context.cacheDir, "exports").apply { mkdirs() }
    }

    fun generateCsvContent(
        transactions: List<TransactionEntity>,
        categoryMap: Map<Long, CategoryEntity>,
        accountMap: Map<Long, AccountEntity>,
        datePattern: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("ID,Date,Title,Type,Amount,Category,Subcategory,Account,ToAccount,PaymentMethod,Source,Reference,Tags,Tax,Notes")
        transactions.forEach { tx ->
            val cat = tx.categoryId?.let { categoryMap[it]?.name } ?: if (tx.type == TransactionType.TRANSFER.name) "Transfer" else "Uncategorized"
            val acc = accountMap[tx.accountId]?.name ?: "Account #${tx.accountId}"
            val toAcc = tx.toAccountId?.let { accountMap[it]?.name } ?: ""
            val row = listOf(
                tx.id.toString(),
                DateUtils.formatDate(tx.dateMillis, datePattern),
                tx.title,
                tx.type,
                String.format(java.util.Locale.US, "%.2f", tx.amount),
                cat,
                tx.subcategory,
                acc,
                toAcc,
                tx.paymentMethod,
                tx.source,
                tx.referenceNumber,
                tx.tags,
                String.format(java.util.Locale.US, "%.2f", tx.taxAmount),
                tx.notes
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    /**
     * Generates a valid Microsoft Excel SpreadsheetML (.xls) file with two sheets:
     * "Summary" and "Transactions", opening directly in Excel, Google Sheets, and LibreOffice.
     */
    fun generateExcelSpreadsheetXml(
        reportTitle: String,
        transactions: List<TransactionEntity>,
        categoryMap: Map<Long, CategoryEntity>,
        accountMap: Map<Long, AccountEntity>,
        currency: CurrencyOption,
        datePattern: String
    ): String {
        val totalIncome = transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val netSavings = totalIncome - totalExpense

        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        sb.appendLine("""<Worksheet ss:Name="Summary"><Table>""")
        sb.appendLine(xmlRow(listOf("Report", reportTitle)))
        sb.appendLine(xmlRow(listOf("Generated On", DateUtils.formatDateTime(System.currentTimeMillis(), datePattern))))
        sb.appendLine(xmlRow(listOf("Currency", currency.displayName)))
        sb.appendLine(xmlRow(listOf("Total Income", CurrencyFormatter.format(totalIncome, currency))))
        sb.appendLine(xmlRow(listOf("Total Expenses", CurrencyFormatter.format(totalExpense, currency))))
        sb.appendLine(xmlRow(listOf("Net Savings", CurrencyFormatter.format(netSavings, currency))))
        sb.appendLine(xmlRow(listOf("Total Records", transactions.size.toString())))
        sb.appendLine("""</Table></Worksheet>""")

        sb.appendLine("""<Worksheet ss:Name="Transactions"><Table>""")
        sb.appendLine(
            xmlRow(
                listOf("ID", "Date", "Title", "Type", "Amount", "Category", "Account", "Payment Method", "Notes")
            )
        )
        transactions.forEach { tx ->
            val cat = tx.categoryId?.let { categoryMap[it]?.name } ?: if (tx.type == TransactionType.TRANSFER.name) "Transfer" else "Uncategorized"
            val acc = accountMap[tx.accountId]?.name ?: "Account #${tx.accountId}"
            sb.appendLine(
                xmlRow(
                    listOf(
                        tx.id.toString(),
                        DateUtils.formatDate(tx.dateMillis, datePattern),
                        tx.title,
                        tx.type,
                        String.format(java.util.Locale.US, "%.2f", tx.amount),
                        cat,
                        acc,
                        tx.paymentMethod,
                        tx.notes
                    )
                )
            )
        }
        sb.appendLine("""</Table></Worksheet></Workbook>""")
        return sb.toString()
    }

    /**
     * Generates a clean, print-friendly A4 PDF financial report with header, KPI summary,
     * category totals, and paginated transaction table.
     */
    fun generatePdfReportFile(
        context: Context,
        reportTitle: String,
        periodLabel: String,
        transactions: List<TransactionEntity>,
        categoryMap: Map<Long, CategoryEntity>,
        accountMap: Map<Long, AccountEntity>,
        currency: CurrencyOption,
        datePattern: String
    ): File {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val headerBgPaint = Paint().apply { color = Color.parseColor("#006B3E") }
        val cardBgPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#D5F5E3")
            textSize = 10f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
            isAntiAlias = true
        }
        val boldBodyPaint = Paint(bodyPaint).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            isAntiAlias = true
        }

        val totalIncome = transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val netSavings = totalIncome - totalExpense

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas

        // Banner header
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 78f, headerBgPaint)
        canvas.drawText("Hisab Khata-AI Financial Report", margin, 34f, titlePaint)
        canvas.drawText("$reportTitle  •  $periodLabel", margin, 54f, subtitlePaint)
        canvas.drawText(
            "Generated: ${DateUtils.formatDateTime(System.currentTimeMillis(), datePattern)}",
            margin,
            68f,
            subtitlePaint
        )

        var y = 100f
        // KPI Summary Row
        val boxWidth = (pageWidth - margin * 2 - 20f) / 3f
        val kpis = listOf(
            "Total Income" to CurrencyFormatter.format(totalIncome, currency),
            "Total Expenses" to CurrencyFormatter.format(totalExpense, currency),
            "Net Savings" to CurrencyFormatter.format(netSavings, currency)
        )
        kpis.forEachIndexed { idx, (label, value) ->
            val left = margin + idx * (boxWidth + 10f)
            canvas.drawRoundRect(left, y, left + boxWidth, y + 52f, 8f, 8f, cardBgPaint)
            canvas.drawText(label, left + 10f, y + 18f, mutedPaint)
            canvas.drawText(value, left + 10f, y + 38f, sectionPaint)
        }
        y += 74f

        // Table Header
        canvas.drawText("Transaction Register (${transactions.size} entries)", margin, y, sectionPaint)
        y += 18f
        drawTableHeader(canvas, margin, y, pageWidth - margin, boldBodyPaint, linePaint)
        y += 18f

        transactions.forEach { tx ->
            if (y > pageHeight - 54f) {
                canvas.drawText("Page $pageNum", pageWidth - margin - 40f, pageHeight - 20f, mutedPaint)
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 44f
                drawTableHeader(canvas, margin, y, pageWidth - margin, boldBodyPaint, linePaint)
                y += 18f
            }

            val dateStr = DateUtils.formatDate(tx.dateMillis, datePattern)
            val catStr = (tx.categoryId?.let { categoryMap[it]?.name } ?: tx.type).take(16)
            val accStr = (accountMap[tx.accountId]?.name ?: "-").take(14)
            val amtPrefix = when (tx.type) {
                TransactionType.INCOME.name -> "+"
                TransactionType.EXPENSE.name -> "-"
                else -> "⇄ "
            }
            val amtStr = amtPrefix + CurrencyFormatter.format(tx.amount, currency)

            canvas.drawText(dateStr, margin, y, bodyPaint)
            canvas.drawText(tx.title.take(24), margin + 74f, y, bodyPaint)
            canvas.drawText(catStr, margin + 218f, y, bodyPaint)
            canvas.drawText(accStr, margin + 320f, y, bodyPaint)
            canvas.drawText(amtStr, margin + 422f, y, boldBodyPaint)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 13f
        }

        canvas.drawText("Created & Developed by Hamiflab", margin, pageHeight - 20f, mutedPaint)
        canvas.drawText("Page $pageNum", pageWidth - margin - 40f, pageHeight - 20f, mutedPaint)
        pdf.finishPage(page)

        val file = File(exportsDir(context), "HisabKhataAI_Report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    /**
     * Generates a clean tabular A4 PDF for Udhar Outstanding, Contact-wise Ledger,
     * Group Settlement, or Budget Utilization reports.
     */
    fun generateSummaryTablePdf(
        context: Context,
        reportTitle: String,
        periodLabel: String,
        kpis: List<Pair<String, String>>,
        headers: List<String>,
        rows: List<List<String>>,
        datePattern: String
    ): File {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val headerBgPaint = Paint().apply { color = Color.parseColor("#006B3E") }
        val cardBgPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val linePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }
        val titlePaint = Paint().apply {
            color = Color.WHITE; textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true
        }
        val subtitlePaint = Paint().apply { color = Color.parseColor("#D5F5E3"); textSize = 10f; isAntiAlias = true }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0F172A"); textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true
        }
        val bodyPaint = Paint().apply { color = Color.parseColor("#1E293B"); textSize = 9.5f; isAntiAlias = true }
        val boldBodyPaint = Paint(bodyPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val mutedPaint = Paint().apply { color = Color.parseColor("#64748B"); textSize = 8.5f; isAntiAlias = true }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 78f, headerBgPaint)
        canvas.drawText("Hisab Khata-AI — $reportTitle", margin, 34f, titlePaint)
        canvas.drawText(periodLabel, margin, 54f, subtitlePaint)
        canvas.drawText("Generated: ${DateUtils.formatDateTime(System.currentTimeMillis(), datePattern)}", margin, 68f, subtitlePaint)

        var y = 100f
        if (kpis.isNotEmpty()) {
            val boxWidth = (pageWidth - margin * 2 - (kpis.size - 1) * 10f) / kpis.size.toFloat()
            kpis.forEachIndexed { idx, (label, value) ->
                val left = margin + idx * (boxWidth + 10f)
                canvas.drawRoundRect(left, y, left + boxWidth, y + 50f, 8f, 8f, cardBgPaint)
                canvas.drawText(label, left + 10f, y + 18f, mutedPaint)
                canvas.drawText(value.take(18), left + 10f, y + 37f, sectionPaint)
            }
            y += 72f
        }

        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = (pageWidth - margin * 2) / colCount.toFloat()

        fun drawHdr() {
            headers.forEachIndexed { idx, h ->
                canvas.drawText(h.take(18), margin + idx * colWidth, y, boldBodyPaint)
            }
            canvas.drawLine(margin, y + 5f, pageWidth - margin, y + 5f, linePaint)
            y += 18f
        }

        drawHdr()
        rows.forEach { row ->
            if (y > pageHeight - 54f) {
                canvas.drawText("Page $pageNum", pageWidth - margin - 40f, pageHeight - 20f, mutedPaint)
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 44f
                drawHdr()
            }
            row.forEachIndexed { idx, cell ->
                canvas.drawText(cell.take(22), margin + idx * colWidth, y, bodyPaint)
            }
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 13f
        }

        canvas.drawText("Created & Developed by Hamiflab", margin, pageHeight - 20f, mutedPaint)
        canvas.drawText("Page $pageNum", pageWidth - margin - 40f, pageHeight - 20f, mutedPaint)
        pdf.finishPage(page)

        val file = File(exportsDir(context), "HisabKhataAI_${reportTitle.replace(" ", "_")}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun generateGenericExcelXml(
        sheetTitle: String,
        kpis: List<Pair<String, String>>,
        headers: List<String>,
        rows: List<List<String>>,
        datePattern: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        sb.appendLine("""<Worksheet ss:Name="Summary"><Table>""")
        sb.appendLine(xmlRow(listOf("Report", sheetTitle)))
        sb.appendLine(xmlRow(listOf("Generated On", DateUtils.formatDateTime(System.currentTimeMillis(), datePattern))))
        kpis.forEach { (k, v) -> sb.appendLine(xmlRow(listOf(k, v))) }
        sb.appendLine("""</Table></Worksheet>""")
        sb.appendLine("""<Worksheet ss:Name="Details"><Table>""")
        sb.appendLine(xmlRow(headers))
        rows.forEach { sb.appendLine(xmlRow(it)) }
        sb.appendLine("""</Table></Worksheet></Workbook>""")
        return sb.toString()
    }

    private fun drawTableHeader(
        canvas: Canvas,
        left: Float,
        y: Float,
        right: Float,
        paint: Paint,
        linePaint: Paint
    ) {
        canvas.drawText("Date", left, y, paint)
        canvas.drawText("Description", left + 74f, y, paint)
        canvas.drawText("Category", left + 218f, y, paint)
        canvas.drawText("Account", left + 320f, y, paint)
        canvas.drawText("Amount", left + 422f, y, paint)
        canvas.drawLine(left, y + 5f, right, y + 5f, linePaint)
    }

    fun writeTextExportFile(context: Context, fileName: String, content: String): File {
        val file = File(exportsDir(context), fileName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n")
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun xmlRow(cells: List<String>): String {
        val inner = cells.joinToString("") { cell ->
            val escaped = cell
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
            """<Cell><Data ss:Type="String">$escaped</Data></Cell>"""
        }
        return "<Row>$inner</Row>"
    }
}
