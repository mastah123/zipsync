package com.zipsync.app.ui.projects

import com.zipsync.app.ui.common.DialogIcon
import com.zipsync.app.ui.common.DialogStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zipsync.app.github.GitHubRepo
import com.zipsync.app.ui.common.SkeletonList
import com.zipsync.app.ui.settings.FieldShape
import com.zipsync.app.ui.settings.GroupDivider
import com.zipsync.app.ui.settings.NavRow
import com.zipsync.app.ui.settings.SettingsGroup

/** Your repositories as rows in the app's card style, with a search field and a row to enter a link instead. */
@Composable
fun RepoPickerDialog(repos: List<GitHubRepo>?, onPick: (GitHubRepo) -> Unit, onLink: () -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val inner = MaterialTheme.colorScheme.surfaceContainerHighest
    AlertDialog(
        icon = { DialogIcon(Icons.Default.Search) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        onDismissRequest = onDismiss,
        title = { Text("Choose repository") },
        text = {
            if (repos == null) {
                SkeletonList(5)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search repositories") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = FieldShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val shown = repos.filter { it.fullName.contains(query.trim(), ignoreCase = true) }
                    SettingsGroup(color = inner) {
                        NavRow(Icons.Default.Edit, "Enter a link instead", onLink)
                    }
                    if (shown.isEmpty()) {
                        Text("No repositories found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        SettingsGroup(color = inner) {
                            LazyColumn(Modifier.heightIn(max = 320.dp)) {
                                itemsIndexed(shown, key = { _, repo -> repo.fullName }) { index, repo ->
                                    if (index > 0) GroupDivider()
                                    NavRow(
                                        icon = if (repo.isPrivate) Icons.Default.Lock else Icons.Default.Search,
                                        title = repo.fullName,
                                        subtitle = "Branch ${repo.defaultBranch}" + if (repo.isPrivate) " · private" else "",
                                        onClick = { onPick(repo) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
