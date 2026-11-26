package com.dealer.stockhouse.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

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
}
