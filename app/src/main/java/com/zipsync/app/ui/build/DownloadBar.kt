package com.zipsync.app.ui.build

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.model.ByteSize

/** Download progress with percent, size and a Cancel button. */
@Composable
fun DownloadBar(record: BuildRecord, onCancel: () -> Unit) {
    val fraction = (record.downloadedBytes.toFloat() / record.downloadTotal).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Downloading ${ByteSize.format(record.downloadedBytes)} of ${ByteSize.format(record.downloadTotal)} · ${(fraction * 100).toInt()}%",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(onClick = onCancel) { Text("Cancel") }
        }
    }
}
