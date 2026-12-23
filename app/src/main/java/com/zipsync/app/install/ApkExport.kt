package com.zipsync.app.install

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.zipsync.app.share.FileSharing
import java.io.File

/** Hands a downloaded APK to another app, or copies it to the phone's Downloads folder. */
object ApkExport {
    private fun mime(path: String) =
        when {
            path.endsWith(".apk", ignoreCase = true) -> "application/vnd.android.package-archive"
            path.endsWith(".zip", ignoreCase = true) -> "application/zip"
            else -> "application/octet-stream"
        }

    fun share(context: Context, path: String) {
        val file = File(path)
        if (!file.isFile) return toast(context, "The file is no longer available.")
        val uri = FileSharing.uri(context, file)
        val send = Intent(Intent.ACTION_SEND)
            .setType(mime(path))
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(file.name, uri)
        val chooser = Intent.createChooser(send, "Share file").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }.onFailure { toast(context, "No app could take the file.") }
    }

    fun saveToDownloads(context: Context, path: String) {
        val file = File(path)
        if (!file.isFile) return toast(context, "The file is no longer available.")
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime(path))
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val resolver = context.contentResolver
        val target = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return toast(context, "Couldn't create a file in Downloads.")
        try {
            val out = resolver.openOutputStream(target) ?: throw java.io.IOException("Couldn't open the new file.")
            out.use { stream -> file.inputStream().use { it.copyTo(stream) } }
            toast(context, "Saved ${file.name} to Downloads.")
        } catch (e: Exception) {
            resolver.delete(target, null, null)
            toast(context, "Couldn't save the file: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()
}
