package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

object ExportManager {

    /**
     * Writes an Excel-compatible UTF-8 CSV (with BOM so Microsoft Excel renders ₹ correctly).
     */
    fun exportTransactionsCsv(
        context: Context,
        uri: Uri,
        transactions: List<TransactionEntity>,
        title: String
    ): Result<Int> = runCatching {
        val output = context.contentResolver.openOutputStream(uri)
            ?: error("Unable to open destination file")
        output.use { stream ->
            // UTF-8 BOM for proper Excel ₹ rendering
            stream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            OutputStreamWriter(stream, StandardCharsets.UTF_8).use { writer ->
                writer.appendLine("\"$title\"")
                writer.appendLine("Date,Type,Title,Category,Amount (INR),Payment Method,Family Member,Notes")
                var totalIncome = 0.0
                var totalExpense = 0.0
                transactions.forEach { tx ->
                    if (tx.type == TransactionType.INCOME) totalIncome += tx.amount else totalExpense += tx.amount
                    val row = listOf(
                        Formatters.formatDate(tx.dateMillis),
                        tx.type,
                        tx.title,
                        tx.categoryName,
                        String.format(java.util.Locale.ENGLISH, "%.2f", tx.amount),
                        tx.paymentMethod,
                        tx.memberName.orEmpty(),
                        tx.notes
                    ).joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
                    writer.appendLine(row)
                }
                writer.appendLine()
                writer.appendLine("\"Summary Total Income\",\"${String.format(java.util.Locale.ENGLISH, "%.2f", totalIncome)}\"")
                writer.appendLine("\"Summary Total Expense\",\"${String.format(java.util.Locale.ENGLISH, "%.2f", totalExpense)}\"")
                writer.appendLine("\"Net Balance\",\"${String.format(java.util.Locale.ENGLISH, "%.2f", totalIncome - totalExpense)}\"")
            }
        }
        transactions.size
    }

    /**
     * Generates a clean, multi-page PDF financial report using Android PdfDocument API.
     */
    fun exportTransactionsPdf(
        context: Context,
        uri: Uri,
        transactions: List<TransactionEntity>,
        reportTitle: String,
        periodLabel: String,
        totalSavings: Double
    ): Result<Int> = runCatching {
        val output = context.contentResolver.openOutputStream(uri)
            ?: error("Unable to open destination file")

        val pageWidth = 595 // A4 width in points (72 dpi)
        val pageHeight = 842 // A4 height
        val margin = 36f
        val doc = PdfDocument()

        val titlePaint = Paint().apply {
            color = Color.rgb(11, 110, 79)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(70, 85, 80)
            textSize = 11f
            isAntiAlias = true
        }
        val headerBgPaint = Paint().apply { color = Color.rgb(11, 110, 79) }
        val cardBgPaint = Paint().apply { color = Color.rgb(240, 247, 244) }
        val altRowPaint = Paint().apply { color = Color.rgb(247, 250, 249) }
        val linePaint = Paint().apply {
            color = Color.rgb(220, 229, 225)
            strokeWidth = 0.8f
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(80, 95, 90)
            textSize = 9.5f
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.rgb(20, 29, 26)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val tableHeaderPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val cellPaint = Paint().apply {
            color = Color.rgb(30, 40, 36)
            textSize = 8.8f
            isAntiAlias = true
        }
        val incomeCellPaint = Paint(cellPaint).apply { color = Color.rgb(5, 150, 105) }
        val expenseCellPaint = Paint(cellPaint).apply { color = Color.rgb(220, 38, 38) }

        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val balance = totalIncome - totalExpense

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 12f

        fun drawTableHeader(topY: Float): Float {
            canvas.drawRect(margin, topY, pageWidth - margin, topY + 22f, headerBgPaint)
            canvas.drawText("Date", margin + 6f, topY + 14.5f, tableHeaderPaint)
            canvas.drawText("Title", margin + 68f, topY + 14.5f, tableHeaderPaint)
            canvas.drawText("Category", margin + 218f, topY + 14.5f, tableHeaderPaint)
            canvas.drawText("Mode", margin + 335f, topY + 14.5f, tableHeaderPaint)
            canvas.drawText("Member", margin + 388f, topY + 14.5f, tableHeaderPaint)
            canvas.drawText("Amount", margin + 455f, topY + 14.5f, tableHeaderPaint)
            return topY + 24f
        }

        // First page header
        canvas.drawText("Home Money Manager", margin, y, titlePaint)
        y += 18f
        canvas.drawText("$reportTitle • $periodLabel", margin, y, subtitlePaint)
        canvas.drawText(
            "Generated: ${Formatters.formatDate(System.currentTimeMillis())}",
            pageWidth - margin - 125f,
            y,
            subtitlePaint
        )
        y += 18f

        // Summary boxes
        val boxGap = 10f
        val boxWidth = (pageWidth - 2 * margin - 3 * boxGap) / 4f
        val summaryItems = listOf(
            "Total Income" to Formatters.formatRupee(totalIncome),
            "Total Expenses" to Formatters.formatRupee(totalExpense),
            "Net Balance" to Formatters.formatRupee(balance),
            "Total Savings" to Formatters.formatRupee(totalSavings)
        )
        summaryItems.forEachIndexed { idx, (label, value) ->
            val left = margin + idx * (boxWidth + boxGap)
            canvas.drawRoundRect(left, y, left + boxWidth, y + 48f, 6f, 6f, cardBgPaint)
            canvas.drawText(label, left + 8f, y + 17f, labelPaint)
            canvas.drawText(value, left + 8f, y + 36f, valuePaint)
        }
        y += 66f

        y = drawTableHeader(y)

        if (transactions.isEmpty()) {
            canvas.drawText("No transactions recorded for this period.", margin + 8f, y + 20f, subtitlePaint)
        } else {
            transactions.forEachIndexed { idx, tx ->
                if (y > pageHeight - 52f) {
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = margin
                    canvas.drawText("$reportTitle — Page $pageNumber", margin, y + 10f, subtitlePaint)
                    y += 22f
                    y = drawTableHeader(y)
                }

                if (idx % 2 == 1) {
                    canvas.drawRect(margin, y, pageWidth - margin, y + 19f, altRowPaint)
                }

                val isIncome = tx.type == TransactionType.INCOME
                val amtStr = "${if (isIncome) "+" else "-"}${Formatters.formatRupee(tx.amount)}"
                canvas.drawText(Formatters.formatDate(tx.dateMillis), margin + 6f, y + 13f, cellPaint)
                canvas.drawText(tx.title.take(24), margin + 68f, y + 13f, cellPaint)
                canvas.drawText(tx.categoryName.take(19), margin + 218f, y + 13f, cellPaint)
                canvas.drawText(tx.paymentMethod.take(7), margin + 335f, y + 13f, cellPaint)
                canvas.drawText((tx.memberName ?: "-").take(10), margin + 388f, y + 13f, cellPaint)
                canvas.drawText(
                    amtStr,
                    margin + 455f,
                    y + 13f,
                    if (isIncome) incomeCellPaint else expenseCellPaint
                )
                y += 19f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            }
        }

        doc.finishPage(page)
        output.use { doc.writeTo(it) }
        doc.close()
        transactions.size
    }
}
