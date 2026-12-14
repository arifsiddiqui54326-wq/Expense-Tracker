package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object PdfExpenseExporter {

    private const val PAGE_WIDTH = 595 // A4 at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun exportToStream(
        outputStream: OutputStream,
        monthLabel: String,
        expenses: List<Expense>,
        monthlyBudget: Double,
        currencyCode: String
    ) {
        val document = PdfDocument()
        try {
            renderReport(document, monthLabel, expenses, monthlyBudget, currencyCode)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    fun exportToShareableUri(
        context: Context,
        monthLabel: String,
        fileName: String,
        expenses: List<Expense>,
        monthlyBudget: Double,
        currencyCode: String
    ): android.net.Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        FileOutputStream(file).use { out ->
            exportToStream(out, monthLabel, expenses, monthlyBudget, currencyCode)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun renderReport(
        document: PdfDocument,
        monthLabel: String,
        expenses: List<Expense>,
        monthlyBudget: Double,
        currencyCode: String
    ) {
        val totalSpent = expenses.sumOf { it.amount }
        val categoryTotals = ExpenseCategory.entries.map { cat ->
            cat to expenses.filter { it.category == cat }.sumOf { it.amount }
        }.filter { it.second > 0.0 }.sortedByDescending { it.second }

        val brandFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F6D5E") }
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F4F6F5") }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE3E1")
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8F3EC")
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F6D5E")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#546360")
            textSize = 10f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141E1C")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D2624")
            textSize = 10.5f
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141E1C")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        // Header banner
        canvas.drawRoundRect(
            RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 72f),
            12f,
            12f,
            brandFill
        )
        canvas.drawText("PocketLedger Expense Report", MARGIN + 18f, MARGIN + 32f, titlePaint)
        canvas.drawText(
            "$monthLabel  •  Generated ${DateTimeUtils.formatShortDate(System.currentTimeMillis())}",
            MARGIN + 18f,
            MARGIN + 54f,
            subtitlePaint
        )

        var y = MARGIN + 92f

        // Summary metrics card
        canvas.drawRoundRect(
            RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f),
            10f,
            10f,
            cardFill
        )
        val colWidth = (PAGE_WIDTH - MARGIN * 2) / 3f
        drawMetric(
            canvas,
            x = MARGIN + 16f,
            y = y + 24f,
            label = "Total Spent",
            value = DateTimeUtils.formatCurrency(totalSpent, currencyCode),
            labelPaint = labelPaint,
            valuePaint = valuePaint
        )
        drawMetric(
            canvas,
            x = MARGIN + colWidth + 16f,
            y = y + 24f,
            label = "Monthly Budget",
            value = DateTimeUtils.formatCurrency(monthlyBudget, currencyCode),
            labelPaint = labelPaint,
            valuePaint = valuePaint
        )
        val diff = monthlyBudget - totalSpent
        val statusLabel = if (diff >= 0) "Remaining" else "Over Budget"
        val statusValue = DateTimeUtils.formatCurrency(kotlin.math.abs(diff), currencyCode)
        drawMetric(
            canvas,
            x = MARGIN + colWidth * 2 + 16f,
            y = y + 24f,
            label = "$statusLabel (${expenses.size} items)",
            value = statusValue,
            labelPaint = labelPaint,
            valuePaint = valuePaint
        )

        y += 90f

        // Category breakdown
        canvas.drawText("Category Breakdown", MARGIN, y, sectionPaint)
        y += 16f
        if (categoryTotals.isEmpty()) {
            canvas.drawText("No expenses recorded for this month.", MARGIN, y + 6f, bodyPaint)
            y += 28f
        } else {
            categoryTotals.forEach { (category, amount) ->
                val pct = if (totalSpent > 0) ((amount / totalSpent) * 100).toInt() else 0
                canvas.drawText("${category.label} ($pct%)", MARGIN, y + 12f, bodyPaint)
                canvas.drawText(
                    DateTimeUtils.formatCurrency(amount, currencyCode),
                    PAGE_WIDTH - MARGIN,
                    y + 12f,
                    amountPaint
                )
                y += 20f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
                y += 4f
            }
            y += 12f
        }

        // Itemized transactions
        canvas.drawText("Itemized Expenses", MARGIN, y, sectionPaint)
        y += 18f

        fun drawTableHeader(c: Canvas, startY: Float): Float {
            c.drawText("Date", MARGIN, startY, labelPaint)
            c.drawText("Category", MARGIN + 92f, startY, labelPaint)
            c.drawText("Note", MARGIN + 178f, startY, labelPaint)
            val rightLabel = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
            c.drawText("Amount", PAGE_WIDTH - MARGIN, startY, rightLabel)
            c.drawLine(MARGIN, startY + 6f, PAGE_WIDTH - MARGIN, startY + 6f, dividerPaint)
            return startY + 20f
        }

        y = drawTableHeader(canvas, y)

        if (expenses.isEmpty()) {
            canvas.drawText("No entries found.", MARGIN, y, bodyPaint)
        } else {
            expenses.forEach { expense ->
                if (y > PAGE_HEIGHT - MARGIN - 24f) {
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(
                        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    )
                    canvas = page.canvas
                    y = MARGIN + 16f
                    canvas.drawText(
                        "PocketLedger — $monthLabel (Page $pageNumber)",
                        MARGIN,
                        y,
                        sectionPaint
                    )
                    y += 22f
                    y = drawTableHeader(canvas, y)
                }

                val dateText = DateTimeUtils.formatShortDate(expense.dateMillis)
                val noteText = expense.note.ifBlank { "—" }.let {
                    if (it.length > 36) it.take(35) + "…" else it
                }
                canvas.drawText(dateText, MARGIN, y, bodyPaint)
                canvas.drawText(expense.category.label, MARGIN + 92f, y, bodyPaint)
                canvas.drawText(noteText, MARGIN + 178f, y, bodyPaint)
                canvas.drawText(
                    DateTimeUtils.formatCurrency(expense.amount, currencyCode),
                    PAGE_WIDTH - MARGIN,
                    y,
                    amountPaint
                )
                y += 8f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
                y += 16f
            }
        }

        document.finishPage(page)
    }

    private fun drawMetric(
        canvas: Canvas,
        x: Float,
        y: Float,
        label: String,
        value: String,
        labelPaint: Paint,
        valuePaint: Paint
    ) {
        canvas.drawText(label, x, y, labelPaint)
        canvas.drawText(value, x, y + 22f, valuePaint)
    }
}
