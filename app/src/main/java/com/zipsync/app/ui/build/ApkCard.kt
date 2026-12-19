package com.zipsync.app.ui.build

import androidx.compose.material3.Icon
import com.zipsync.app.install.ApkExport
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.foundation.layout.Box
import com.zipsync.app.model.ByteSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.model.ProjectKind
import com.zipsync.app.install.ApkInstaller
import com.zipsync.app.ui.common.ButtonLabel
import com.zipsync.app.ui.common.InfoChip
import java.io.File
import java.util.Locale

/** One downloaded file: an APK with Install, or a Windows file with Share. Both can be deleted. */
@Composable
fun ApkCard(record: BuildRecord, path: String, installed: Boolean, busy: Boolean, onDelete: () -> Unit) {
    val context = LocalContext.current
    val file = File(path)
    val size = ByteSize.format(file.length())
    val debug = if (com.zipsync.app.build.ArtifactMode.isDebugPath(path)) "Debug · " else ""
    val version = if (record.packageName != null && record.versionName != null) " · ${record.versionName} (code ${record.versionCode})" else ""
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column {
                Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "$debug$size$version",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val apk = ProjectKind.isApk(path)
                if (apk) {
                    Button(onClick = { ApkInstaller.install(context, path) }, modifier = Modifier.weight(1f)) { Text("Install") }
                } else {
                    Button(onClick = { ApkExport.share(context, path) }, modifier = Modifier.weight(1f)) { Text("Share") }
                }
                OutlinedButton(onClick = onDelete, enabled = !busy) { ButtonLabel(Icons.Default.Delete, if (apk) "Delete APK" else "Delete") }
                var menu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More file actions") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Share file") }, onClick = { menu = false; ApkExport.share(context, path) })
                        DropdownMenuItem(text = { Text("Save to Downloads") }, onClick = { menu = false; ApkExport.saveToDownloads(context, path) })
                    }
                }
            }
            if (installed && ProjectKind.isApk(path)) InfoChip("Already installed", Icons.Default.CheckCircle)
        }
    }
}
