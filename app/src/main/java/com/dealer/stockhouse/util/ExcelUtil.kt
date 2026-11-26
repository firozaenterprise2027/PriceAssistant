package com.dealer.stockhouse.util

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.dealer.stockhouse.data.Product
import org.apache.poi.ss.usermodel.*
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Excel Export / Import (.xlsx) — Apache POI
 * Export ফরম্যাট = Import ফরম্যাট — একই ফাইল দিয়ে আবার ইমপোর্ট করা যায়।
 * হেডার: Brand | Model | Variant | Color | Barcode | DP | RP | MRP | Stock | MinAlert | Supplier
 */
object ExcelUtil {

    val HEADERS = listOf("Brand", "Model", "Variant", "Color", "Barcode", "DP", "RP", "MRP", "Stock", "MinAlert", "Supplier")

    fun exportToExcel(context: Context, products: List<Product>): File {
        val wb = XSSFWorkbook()
        val sheet = wb.createSheet("Stock Report")
        val headerStyle = wb.createCellStyle().apply {
            fillForegroundColor = IndexedColors.DARK_BLUE.index
            fillPattern = FillPatternType.SOLID_FOREGROUND
            val f = wb.createFont().apply { bold = true; color = IndexedColors.WHITE.index }
            setFont(f)
        }
        val header = sheet.createRow(0)
        HEADERS.forEachIndexed { i, h ->
            header.createCell(i).apply { setCellValue(h); cellStyle = headerStyle }
        }
        products.forEachIndexed { r, p ->
            val row = sheet.createRow(r + 1)
            val values: List<Any> = listOf(p.brand, p.modelName, p.variant, p.color, p.barcode, p.dp, p.rp, p.mrp, p.stockQty, p.minStockAlert, p.supplier)
            values.forEachIndexed { c, v ->
                val cell = row.createCell(c)
                when (v) {
                    is String -> cell.setCellValue(v)
                    is Double -> cell.setCellValue(v)
                    is Int -> cell.setCellValue(v.toDouble())
                }
            }
        }
        // মোট সারি
        val totalRow = sheet.createRow(products.size + 2)
        totalRow.createCell(0).setCellValue("TOTAL")
        totalRow.createCell(5).setCellValue(products.sumOf { it.dp * it.stockQty })
        totalRow.createCell(7).setCellValue(products.sumOf { it.mrp * it.stockQty })
        totalRow.createCell(8).setCellValue(products.sumOf { it.stockQty }.toDouble())

        HEADERS.indices.forEach { sheet.setColumnWidth(it, 18 * 256) }
        sheet.createFreezePane(0, 1)

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val name = "DealerStock_" + SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) + ".xlsx"
        val file = File(dir, name)
        FileOutputStream(file).use { wb.write(it) }
        wb.close()
        return file
    }

    data class ImportResult(val inserted: Int, val updated: Int, val skipped: Int, val errors: List<String>)

    // Excel থেকে পড়া — Barcode থাকলে সেটা দিয়ে মেলানো হয়, না থাকলে Brand+Model+Variant দিয়ে
    fun parseExcel(context: Context, uri: Uri): List<Product> {
        val out = mutableListOf<Product>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            val wb = XSSFWorkbook(input)
            val sheet = wb.getSheetAt(0)
            // Row 0 = header, Row 1 থেকে ডেটা
            for (r in 1..sheet.lastRowNum) {
                val row = sheet.getRow(r) ?: continue
                fun s(i: Int): String {
                    val c = row.getCell(i) ?: return ""
                    return when (c.cellType) {
                        CellType.STRING -> c.stringCellValue.trim()
                        CellType.NUMERIC -> if (c.numericCellValue % 1.0 == 0.0) c.numericCellValue.toLong().toString() else c.numericCellValue.toString()
                        else -> ""
                    }
                }
                fun d(i: Int): Double = row.getCell(i)?.let {
                    when (it.cellType) {
                        CellType.NUMERIC -> it.numericCellValue
                        CellType.STRING -> it.stringCellValue.toDoubleOrNull() ?: 0.0
                        else -> 0.0
                    }
                } ?: 0.0
                fun n(i: Int): Int = d(i).toInt()
                val brand = s(0); val model = s(1)
                if (brand.isBlank() || model.isBlank()) continue
                out.add(
                    Product(
                        brand = brand, modelName = model, variant = s(2), color = s(3), barcode = s(4),
                        dp = d(5), rp = d(6), mrp = d(7), stockQty = n(8),
                        minStockAlert = n(9).takeIf { it > 0 } ?: 2, supplier = s(10)
                    )
                )
            }
            wb.close()
        }
        return out
    }

    fun templateFile(context: Context): File {
        // খালি টেমপ্লেট — শুধু হেডারসহ, ইউজার এতে ডেটা ভরে ইমপোর্ট করতে পারবে
        val wb = XSSFWorkbook()
        val sheet = wb.createSheet("Stock Report")
        val header = sheet.createRow(0)
        HEADERS.forEachIndexed { i, h -> header.createCell(i).setCellValue(h) }
        HEADERS.indices.forEach { sheet.setColumnWidth(it, 18 * 256) }
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val file = File(dir, "DealerStock_Template.xlsx")
        FileOutputStream(file).use { wb.write(it) }
        wb.close()
        return file
    }
}
