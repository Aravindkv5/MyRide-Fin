package com.myride.vehicletracker.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

data class SavedInvoice(
    val path: String,
    val displayName: String
)

object InvoiceStorage {
    private const val DIR_NAME = "invoices"

    fun exists(invoicePath: String): Boolean =
        invoicePath.isNotBlank() && File(invoicePath).exists()

    fun saveInvoice(context: Context, recordId: String, sourceUri: Uri): SavedInvoice? {
        return try {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val originalName = resolveDisplayName(context, sourceUri)
            val mime = context.contentResolver.getType(sourceUri)
            val extFromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
            val safeBase = originalName
                .replace(Regex("[^A-Za-z0-9._-]+"), "_")
                .trim('_')
                .ifBlank { "invoice" }
            val fileName = if (safeBase.contains('.')) {
                "${recordId}_${System.currentTimeMillis()}_$safeBase"
            } else {
                val ext = extFromMime ?: "pdf"
                "${recordId}_${System.currentTimeMillis()}_$safeBase.$ext"
            }

            val outFile = File(dir, fileName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            SavedInvoice(
                path = outFile.absolutePath,
                displayName = originalName.ifBlank { outFile.name }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun deleteInvoiceIfOwned(context: Context, invoicePath: String) {
        if (invoicePath.isBlank()) return
        try {
            val dir = File(context.filesDir, DIR_NAME).canonicalFile
            val target = File(invoicePath).canonicalFile
            if (target.parentFile == dir && target.exists()) {
                target.delete()
            }
        } catch (_: Exception) {
        }
    }

    fun openInvoice(context: Context, invoicePath: String): Boolean {
        if (invoicePath.isBlank()) return false
        val file = File(invoicePath)
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val ext = file.extension.lowercase()
            val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: if (ext == "pdf") "application/pdf" else "image/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open Invoice"))
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "invoice"
    }
}
