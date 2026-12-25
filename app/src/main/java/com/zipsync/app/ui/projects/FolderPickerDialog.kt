package com.zipsync.app.ui.projects

import com.zipsync.app.ui.common.DialogIcon
import com.zipsync.app.ui.common.DialogStyle
import com.zipsync.app.ui.settings.SettingsGroup
import com.zipsync.app.ui.settings.NavRow
import com.zipsync.app.ui.settings.GroupDivider
import com.zipsync.app.ui.settings.EditDialog
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.padding
import com.zipsync.app.ui.common.SkeletonLines
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zipsync.app.storage.FileAccess
import com.zipsync.app.storage.Folders
import java.io.File

@Composable
fun FolderPickerDialog(start: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val root = remember { File(FileAccess.root) }
    var current by remember { mutableStateOf(File(start).takeIf { start.isNotBlank() && it.isDirectory } ?: root) }
    var creating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val children by produceState<List<File>?>(null, current) {
        value = null
        value = withContext(Dispatchers.IO) { Folders.children(current) }
    }

    LaunchedEffect(current) { error = null }
    val inner = MaterialTheme.colorScheme.surfaceContainerHighest
    AlertDialog(
        icon = { DialogIcon(Icons.Default.Home) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        onDismissRequest = onDismiss,
        title = { Text("Choose folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = inner) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("DIRECTORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(current.path, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                SettingsGroup(color = inner) {
                    if (current != root) {
                        NavRow(Icons.AutoMirrored.Filled.ArrowBack, "Up one folder", { current = current.parentFile ?: root })
                        GroupDivider()
                    }
                    NavRow(Icons.Default.Add, "New folder here", { creating = true })
                }
                if (children == null) SkeletonLines(3)
                val list = children.orEmpty()
                if (children != null && list.isEmpty()) {
                    Text("No folders here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (list.isNotEmpty()) {
                    SettingsGroup(color = inner) {
                        LazyColumn(Modifier.heightIn(max = 240.dp)) {
                            itemsIndexed(list, key = { _, folder -> folder.path }) { index, folder ->
                                if (index > 0) GroupDivider()
                                NavRow(Icons.Default.Home, folder.name, { current = folder })
                            }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(current.path) }, enabled = current != root) { Text("Use this folder") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
    if (creating) {
        EditDialog(
            title = "New folder",
            value = "",
            onSave = { name ->
                val problem = Folders.problem(current, name)
                val created = if (problem == null) Folders.create(current, name) else null
                if (created == null) error = problem ?: "Couldn't create that folder." else { current = created; error = null }
            },
            onDismiss = { creating = false },
        )
    }
}
