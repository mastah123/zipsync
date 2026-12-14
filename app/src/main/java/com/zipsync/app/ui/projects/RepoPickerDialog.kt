package com.zipsync.app.ui.projects

import com.zipsync.app.ui.common.SkeletonList
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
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

@Composable
fun RepoPickerDialog(repos: List<GitHubRepo>?, onPick: (GitHubRepo) -> Unit, onLink: () -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your repositories") },
        text = {
            if (repos == null) {
                SkeletonList(5)
            } else {
                Column {
                    OutlinedTextField(query, { query = it }, label = { Text("Search") }, singleLine = true)
                    val shown = repos.filter { it.fullName.contains(query.trim(), ignoreCase = true) }
                    if (shown.isEmpty()) Text("No repositories found.")
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(shown, key = { it.fullName }) { repo ->
                            TextButton(onClick = { onPick(repo) }, modifier = Modifier.fillMaxWidth()) {
                                Text(repo.fullName + if (repo.isPrivate) " (private)" else "")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onLink) { Text("Enter a link instead") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
