package com.dealer.stockhouse.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.dealer.stockhouse.data.Product
import java.io.File
import java.text.NumberFormat
import java.util.Locale

object ShareUtil {
    // AndroidManifest-এ FileProvider যোগ করা আছে: com.dealer.stockhouse.fileprovider
    // res/xml/file_paths.xml — getExternalFilesDir শেয়ার করা যায়
    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "com.dealer.stockhouse.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "শেয়ার করুন: ${file.name}"))
    }

    fun openRelatedUrl(context: Context, rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "লিংক খোলার অ্যাপ পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    fun gsmArenaSearchUrl(product: Product): String {
        val query = Uri.encode("${product.brand} ${product.modelName}".trim())
        return "https://www.gsmarena.com/results.php3?sQuickSearch=yes&sName=$query"
    }

    fun googleSearchUrl(queryText: String): String {
        return "https://www.google.com/search?q=${Uri.encode(queryText.trim())}"
    }

    fun shareProductText(context: Context, product: Product) {
        val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
        val details = buildString {
            append("${product.brand} ${product.modelName}")
            if (product.variant.isNotBlank()) append(" (${product.variant})")
            append("\nDP: ৳${nf.format(product.dp.toLong())}")
            append(" | RP: ৳${nf.format(product.rp.toLong())}")
            append(" | MRP: ৳${nf.format(product.mrp.toLong())}")
            append("\nস্টক: ${product.stockQty} পিস (${product.stockStatus})")
            if (product.barcode.isNotBlank()) append("\nBarcode/IMEI: ${product.barcode}")
            if (product.relatedUrl.isNotBlank()) append("\nলিংক: ${product.relatedUrl}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${product.brand} ${product.modelName}")
            putExtra(Intent.EXTRA_TEXT, details)
        }
        context.startActivity(Intent.createChooser(intent, "প্রোডাক্ট শেয়ার করুন"))
    }
}
