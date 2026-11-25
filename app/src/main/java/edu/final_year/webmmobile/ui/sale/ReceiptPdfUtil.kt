package edu.final_year.webmmobile.ui.sale

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Saves a copy of [file] to the device's public Downloads folder (API 29+, via MediaStore - no
 * permission needed) or, below that, opens the system share sheet so the user can pick where to
 * save it instead (writing to public storage pre-29 needs WRITE_EXTERNAL_STORAGE, which this app
 * doesn't otherwise need and isn't declared).
 */
suspend fun saveReceiptToDownloads(context: Context, file: File, displayName: String): Result<String> =
    withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create a download entry")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                } ?: error("Could not open the download for writing")
                "saved"
            } else {
                withContext(Dispatchers.Main) { shareReceipt(context, file) }
                "shared"
            }
        }
    }

private fun shareReceipt(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, "Save receipt"))
}
