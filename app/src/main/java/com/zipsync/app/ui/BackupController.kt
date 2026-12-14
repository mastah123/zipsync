package com.zipsync.app.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zipsync.app.data.BackupCodec
import com.zipsync.app.data.BackupMerger
import com.zipsync.app.data.ProjectLibrary
import com.zipsync.app.storage.FileAccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Saves and restores project settings. The GitHub token is never included. */
class BackupController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val library: () -> ProjectLibrary,
    private val downloadOnMobile: () -> Boolean,
    private val onMerged: (ProjectLibrary, Boolean) -> Unit,
) {
    var message by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    fun exportTo(uri: Uri) {
        val text = BackupCodec.encode(library(), downloadOnMobile())
        launch("Couldn't save the backup.") {
            withContext(Dispatchers.IO) {
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: throw IOException("Couldn't write the file.")
                stream.use { it.write(text.toByteArray()) }
            }
            "Backup saved. No token included."
        }
    }

    fun importFrom(uri: Uri) = launch("Couldn't read the backup.") {
        val text = withContext(Dispatchers.IO) { read(uri) }
        val backup = BackupCodec.decode(text)
        val result = BackupMerger.merge(library(), backup, FileAccess.root)
        onMerged(result.library, backup.downloadOnMobile)
        buildString {
            append("Added ${result.added}, updated ${result.updated}, skipped ${result.skipped.size}.")
            result.skipped.forEach { append("\n• $it") }
            append("\nOpen a project and tap Edit → Save to check its folder.")
        }
    }

    private fun launch(fallback: String, block: suspend () -> String) {
        busy = true
        message = null
        scope.launch {
            message = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: fallback
            }
            busy = false
        }
    }

    private fun read(uri: Uri): String {
        val stream = context.contentResolver.openInputStream(uri) ?: throw IOException("Couldn't open the file.")
        stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > MAX_BYTES) throw IOException("File too large for a backup.")
                out.write(buffer, 0, count)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

    private companion object {
        const val MAX_BYTES = 1024 * 1024
    }
}
