package com.dealer.stockhouse.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import com.dealer.stockhouse.data.Product
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * PDF Report Export — Android-এর নিজের PdfDocument, কোনো লাইব্রেরি লাগে না।
 * A4 পেজ, হেডার + টেবিল, অনেক প্রোডাক্ট হলে অটো পেজ বাড়ে।
 */
object PdfUtil {

    fun exportToPdf(context: Context, products: List<Product>): File {
        val doc = PdfDocument()
        val pageWidth = 595; val pageHeight = 842
        val paint = Paint()
        val titlePaint = Paint().apply { textSize = 20f; isFakeBoldText = true }
        val headPaint = Paint().apply { textSize = 11f; isFakeBoldText = true }
        val bodyPaint = Paint().apply { textSize = 10f }
        val smallPaint = Paint().apply { textSize = 9f; color = android.graphics.Color.GRAY }

        var pageNo = 1
        var y = 60
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
        var canvas: Canvas = page.canvas

        fun newPage() {
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
            canvas = page.canvas
            y = 60
            drawHeader(canvas, titlePaint, smallPaint)
        }
        fun drawHeader(c: Canvas, t: Paint, s: Paint) {
            c.drawText("Dealer Stock House — Stock Report", 40f, 40f, t)
            c.drawText(SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date()), 40f, 58f, s)
            c.drawText("Brand / Model", 40f, 90f, headPaint)
            c.drawText("DP", 280f, 90f, headPaint)
            c.drawText("RP", 350f, 90f, headPaint)
            c.drawText("MRP", 420f, 90f, headPaint)
            c.drawText("Stock", 490f, 90f, headPaint)
            y = 110
        }
        drawHeader(canvas, titlePaint, smallPaint)

        products.forEach { p ->
            if (y > pageHeight - 60) newPage()
            canvas.drawText("${p.brand} ${p.modelName} (${p.variant})", 40f, y.toFloat(), bodyPaint)
            canvas.drawText("${p.dp.toLong()}", 280f, y.toFloat(), bodyPaint)
            canvas.drawText("${p.rp.toLong()}", 350f, y.toFloat(), bodyPaint)
            canvas.drawText("${p.mrp.toLong()}", 420f, y.toFloat(), bodyPaint)
            canvas.drawText("${p.stockQty}", 490f, y.toFloat(), bodyPaint)
            y += 18
        }
        if (y > pageHeight - 80) newPage()
        y += 10
        canvas.drawText("Total products: ${products.size}  |  Total stock: ${products.sumOf { it.stockQty }} pcs", 40f, y.toFloat(), headPaint)
        y += 18
        canvas.drawText("Total DP value: ${products.sumOf { it.dp * it.stockQty }.toLong()} Tk  |  Total MRP value: ${products.sumOf { it.mrp * it.stockQty }.toLong()} Tk", 40f, y.toFloat(), headPaint)

        doc.finishPage(page)
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val name = "DealerStock_" + SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) + ".pdf"
        val file = File(dir, name)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
