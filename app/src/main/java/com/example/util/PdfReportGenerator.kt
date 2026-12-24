package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AppConstants
import com.example.data.BillEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595 // A4 width in pt
    private const val PAGE_HEIGHT = 842 // A4 height in pt
    private const val MARGIN = 26f

    data class ReportContent(
        val fileName: String,
        val title: String,
        val subtitle: String,
        val summaryPairs: List<Pair<String, String>>,
        val bills: List<BillEntity>,
        val isBengali: Boolean,
        val username: String = ""
    )

    fun generatePdfBytes(context: Context, report: ReportContent): File {
        val typeface: Typeface = try {
            ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
        val boldTypeface = Typeface.create(typeface, Typeface.BOLD)

        val pdf = PdfDocument()
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B2545") }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1D4ED8") }
        val bgLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFF6FF") }
        val rowAltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val whiteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            this.typeface = boldTypeface
        }
        val whiteSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 11f
            this.typeface = typeface
        }
        val textBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.5f
            this.typeface = boldTypeface
        }
        val summaryValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            this.typeface = boldTypeface
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 8f
            this.typeface = typeface
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8f
            this.typeface = typeface
        }
        val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16A34A")
            textSize = 7.8f
            this.typeface = boldTypeface
        }
        val orangePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EA580C")
            textSize = 7.8f
            this.typeface = boldTypeface
        }
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DC2626")
            textSize = 7.8f
            this.typeface = boldTypeface
        }

        fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
            if (paint.measureText(text) <= maxWidth) return text
            val suffix = "…"
            val target = maxWidth - paint.measureText(suffix)
            if (target <= 0f) return text.take(1)
            var end = text.length
            while (end > 1 && paint.measureText(text, 0, end) > target) {
                end--
            }
            return text.substring(0, end) + suffix
        }

        fun drawFooter(c: Canvas, pageNum: Int) {
            val fy = PAGE_HEIGHT - 24f
            c.drawLine(MARGIN, fy - 12f, PAGE_WIDTH - MARGIN, fy - 12f, borderPaint)
            c.drawText(
                "Developer By ${AppConstants.DEVELOPER_NAME}  |  Contact: ${AppConstants.DEVELOPER_CONTACT}",
                MARGIN,
                fy,
                mutedPaint
            )
            c.drawText("Page $pageNum", PAGE_WIDTH - MARGIN - 40f, fy, mutedPaint)
        }

        val userBadgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E3A5F") }
        val userBadgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            this.typeface = boldTypeface
        }

        fun drawHeader(c: Canvas): Float {
            c.drawRoundRect(
                RectF(MARGIN, 24f, PAGE_WIDTH - MARGIN, 92f),
                12f, 12f, headerPaint
            )
            c.drawText(AppConstants.APP_NAME, MARGIN + 16f, 52f, whiteTitlePaint)
            if (report.username.isNotBlank()) {
                val userLabel = if (report.isBengali) "ইউজার: ${report.username}" else "User: ${report.username}"
                val safeLabel = ellipsize(userLabel, userBadgeTextPaint, 220f)
                val textWidth = userBadgeTextPaint.measureText(safeLabel)
                val rightEdge = PAGE_WIDTH - MARGIN - 16f
                val badgeRect = RectF(rightEdge - textWidth - 18f, 34f, rightEdge, 58f)
                c.drawRoundRect(badgeRect, 12f, 12f, userBadgeBgPaint)
                c.drawText(safeLabel, badgeRect.left + 9f, 50f, userBadgeTextPaint)
            }
            c.drawText(report.title, MARGIN + 16f, 70f, whiteSubPaint)
            c.drawText(report.subtitle, MARGIN + 16f, 84f, whiteSubPaint)
            return 108f
        }

        // Column X offsets relative to MARGIN (usable width = 543pt)
        // Order: ID | Name | Payment | Address | Date | Amount | Handover
        val colId = MARGIN + 4f           // width ~48
        val colName = MARGIN + 54f        // width ~90
        val colPayment = MARGIN + 148f    // width ~94
        val colArea = MARGIN + 246f       // width ~88
        val colDate = MARGIN + 338f       // width ~58
        val colAmount = MARGIN + 400f     // width ~60
        val colHandover = MARGIN + 464f   // width ~75

        fun drawTableHeader(c: Canvas, y: Float): Float {
            c.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, accentPaint)
            val hp = Paint(whiteSubPaint).apply {
                color = Color.WHITE
                textSize = 8f
                this.typeface = boldTypeface
            }
            c.drawText("ID", colId, y + 14f, hp)
            c.drawText(if (report.isBengali) "নাম" else "Name", colName, y + 14f, hp)
            c.drawText(if (report.isBengali) "পেমেন্ট" else "Payment", colPayment, y + 14f, hp)
            c.drawText(if (report.isBengali) "এলাকা" else "Address", colArea, y + 14f, hp)
            c.drawText(if (report.isBengali) "তারিখ" else "Date", colDate, y + 14f, hp)
            c.drawText(if (report.isBengali) "বিল" else "Amount", colAmount, y + 14f, hp)
            c.drawText(if (report.isBengali) "অফিস জমা" else "Handover", colHandover, y + 14f, hp)
            return y + 22f
        }

        var y = drawHeader(canvas)

        // Summary boxes (balanced rows: e.g. 7 items -> 3 + 4)
        if (report.summaryPairs.isNotEmpty()) {
            val rows = if (report.summaryPairs.size == 7) {
                listOf(report.summaryPairs.take(3), report.summaryPairs.drop(3))
            } else {
                report.summaryPairs.chunked(3)
            }
            val gap = 6f
            rows.forEach { rowPairs ->
                val cols = rowPairs.size.coerceAtLeast(1)
                val colWidth = (PAGE_WIDTH - MARGIN * 2 - gap * (cols - 1)) / cols
                rowPairs.forEachIndexed { idx, pair ->
                    val x = MARGIN + idx * (colWidth + gap)
                    val rect = RectF(x, y, x + colWidth, y + 38f)
                    canvas.drawRoundRect(rect, 8f, 8f, bgLightPaint)
                    canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
                    canvas.drawText(ellipsize(pair.first, mutedPaint, colWidth - 14f), x + 7f, y + 14f, mutedPaint)
                    canvas.drawText(ellipsize(pair.second, summaryValuePaint, colWidth - 14f), x + 7f, y + 30f, summaryValuePaint)
                }
                y += 45f
            }
            y += 6f
        }

        y = drawTableHeader(canvas, y)

        report.bills.forEachIndexed { index, bill ->
            if (y > PAGE_HEIGHT - 64f) {
                drawFooter(canvas, pageNumber)
                pdf.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = drawHeader(canvas)
                y = drawTableHeader(canvas, y)
            }

            if (index % 2 == 1) {
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, rowAltPaint)
            }
            canvas.drawLine(MARGIN, y + 20f, PAGE_WIDTH - MARGIN, y + 20f, borderPaint)

            val amountStr = DateUtils.formatMoney(bill.billAmount, report.isBengali)
            val paymentStr = if (bill.isPaymentGiven) {
                if (report.isBengali) "পেমেন্ট হয়েছে" else "Paid"
            } else {
                if (report.isBengali) "পেমেন্ট দিতে হবে" else "Payment Required"
            }
            val handoverStr = if (bill.isHandedOver) {
                if (report.isBengali) "জমা হয়েছে" else "Handed Over"
            } else {
                if (report.isBengali) "জমা হয়নি" else "Pending"
            }

            canvas.drawText(ellipsize(bill.customerId, textBoldPaint, 48f), colId, y + 13f, textBoldPaint)
            canvas.drawText(ellipsize(bill.customerName, textPaint, 90f), colName, y + 13f, textPaint)
            canvas.drawText(
                ellipsize(paymentStr, if (bill.isPaymentGiven) greenPaint else redPaint, 94f),
                colPayment,
                y + 13f,
                if (bill.isPaymentGiven) greenPaint else redPaint
            )
            canvas.drawText(ellipsize(bill.address, textPaint, 88f), colArea, y + 13f, textPaint)
            canvas.drawText(ellipsize(bill.collectionDate, textPaint, 58f), colDate, y + 13f, textPaint)
            canvas.drawText(ellipsize(amountStr, textBoldPaint, 60f), colAmount, y + 13f, textBoldPaint)
            canvas.drawText(
                ellipsize(handoverStr, if (bill.isHandedOver) greenPaint else orangePaint, 75f),
                colHandover,
                y + 13f,
                if (bill.isHandedOver) greenPaint else orangePaint
            )

            y += 20f
        }

        // Grand total row
        if (y > PAGE_HEIGHT - 64f) {
            drawFooter(canvas, pageNumber)
            pdf.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
            y = drawHeader(canvas)
        }
        val totalAmount = report.bills.sumOf { it.billAmount }
        y += 8f
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 28f), 6f, 6f, bgLightPaint)
        canvas.drawText(
            if (report.isBengali) "মোট কালেকশন (${DateUtils.formatNumber(report.bills.size, true)} টি বিল)"
            else "Total Collection (${report.bills.size} bills)",
            MARGIN + 10f,
            y + 18f,
            summaryValuePaint
        )
        canvas.drawText(
            DateUtils.formatMoney(totalAmount, report.isBengali),
            PAGE_WIDTH - MARGIN - 110f,
            y + 18f,
            Paint(summaryValuePaint).apply {
                color = Color.parseColor("#0B2545")
                textSize = 11.5f
            }
        )

        drawFooter(canvas, pageNumber)
        pdf.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, report.fileName)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    suspend fun saveToUri(context: Context, report: ReportContent, uri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = generatePdfBytes(context, report)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                } ?: error("Cannot open output stream.")
                Unit
            }
        }

    suspend fun sharePdf(context: Context, report: ReportContent): Result<Intent> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = generatePdfBytes(context, report)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, report.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }

    suspend fun printPdf(context: Context, report: ReportContent): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = generatePdfBytes(context, report)
                withContext(Dispatchers.Main) {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                    val adapter = object : PrintDocumentAdapter() {
                        override fun onLayout(
                            oldAttributes: PrintAttributes?,
                            newAttributes: PrintAttributes?,
                            cancellationSignal: CancellationSignal?,
                            callback: LayoutResultCallback,
                            extras: Bundle?
                        ) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback.onLayoutCancelled()
                                return
                            }
                            val info = PrintDocumentInfo.Builder(report.fileName)
                                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                                .build()
                            callback.onLayoutFinished(info, true)
                        }

                        override fun onWrite(
                            pages: Array<out PageRange>?,
                            destination: ParcelFileDescriptor,
                            cancellationSignal: CancellationSignal?,
                            callback: WriteResultCallback
                        ) {
                            try {
                                FileInputStream(file).use { input ->
                                    FileOutputStream(destination.fileDescriptor).use { output ->
                                        input.copyTo(output)
                                    }
                                }
                                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                            } catch (e: Exception) {
                                callback.onWriteFailed(e.message)
                            }
                        }
                    }
                    printManager.print(report.title, adapter, PrintAttributes.Builder().build())
                }
                Unit
            }
        }
}
