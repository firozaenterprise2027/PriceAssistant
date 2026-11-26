package com.dealer.stockhouse.util

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.dealer.stockhouse.data.Product
import com.dealer.stockhouse.data.StockMovement
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Backup / Restore (JSON) — Android-এর নিজের org.json, আলাদা লাইব্রেরি লাগে না।
 * ফরম্যাট: { "version": 2, "exportedAt": ..., "products": [...], "movements": [...] }
 * Restore: Barcode মিললে Update, না মিললে Insert — Excel Import-এর মতোই।
 */
object BackupUtil {

    fun backupToJson(context: Context, products: List<Product>, movements: List<StockMovement>): File {
        val root = JSONObject().apply {
            put("version", 2)
            put("exportedAt", System.currentTimeMillis())
            put("products", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("brand", p.brand); put("modelName", p.modelName); put("variant", p.variant)
                        put("color", p.color); put("barcode", p.barcode)
                        put("dp", p.dp); put("rp", p.rp); put("mrp", p.mrp)
                        put("stockQty", p.stockQty); put("minStockAlert", p.minStockAlert)
                        put("supplier", p.supplier); put("relatedUrl", p.relatedUrl); put("createdAt", p.createdAt)
                    })
                }
            })
            put("movements", JSONArray().apply {
                movements.forEach { m ->
                    put(JSONObject().apply {
                        put("productId", m.productId); put("productName", m.productName)
                        put("type", m.type); put("qty", m.qty)
                        put("previousQty", m.previousQty); put("newQty", m.newQty)
                        put("note", m.note); put("createdAt", m.createdAt)
                    })
                }
            })
        }
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val name = "DealerStock_Backup_" + SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) + ".json"
        val file = File(dir, name)
        FileOutputStream(file).use { it.write(root.toString(2).toByteArray()) }
        return file
    }

    data class ParsedBackup(val products: List<Product>, val movements: List<StockMovement>)

    fun parseBackup(context: Context, uri: Uri): ParsedBackup {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
        val root = JSONObject(text)
        val products = mutableListOf<Product>()
        val arr = root.optJSONArray("products") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            products.add(
                Product(
                    brand = o.optString("brand"), modelName = o.optString("modelName"),
                    variant = o.optString("variant"), color = o.optString("color"),
                    barcode = o.optString("barcode"), dp = o.optDouble("dp"), rp = o.optDouble("rp"),
                    mrp = o.optDouble("mrp"), stockQty = o.optInt("stockQty"),
                    minStockAlert = o.optInt("minStockAlert", 2), supplier = o.optString("supplier"),
                    relatedUrl = o.optString("relatedUrl"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        val movements = mutableListOf<StockMovement>()
        val marr = root.optJSONArray("movements") ?: JSONArray()
        for (i in 0 until marr.length()) {
            val o = marr.getJSONObject(i)
            movements.add(
                StockMovement(
                    productId = o.optInt("productId"), productName = o.optString("productName"),
                    type = o.optString("type"), qty = o.optInt("qty"),
                    previousQty = o.optInt("previousQty"), newQty = o.optInt("newQty"),
                    note = o.optString("note"), createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return ParsedBackup(products, movements)
    }
}
