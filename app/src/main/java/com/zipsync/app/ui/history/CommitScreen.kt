package com.zipsync.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zipsync.app.git.CommitChanges
import com.zipsync.app.git.ErrorText
import com.zipsync.app.git.FileChange
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.LoadingBar
import com.zipsync.app.ui.importzip.ChangeRow
import com.zipsync.app.ui.importzip.DiffLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_LINES = 400

/** One commit from the history: its message and files. Tap a file to open or close its diff. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommitScreen(model: AppViewModel, projectId: String, commitId: String) {
    val project = model.library.projects.firstOrNull { it.id == projectId }
    val entry = model.history.entries(projectId)?.firstOrNull { it.id == commitId }
    val result by produceState<Result<List<FileChange>>?>(null, projectId, commitId) {
        value = if (project == null) {
            Result.failure(IllegalStateException("This project was removed."))
        } else {
            withContext(Dispatchers.IO) { runCatching { CommitChanges.read(File(project.folder), commitId) } }
        }
    }
    var open by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Commit ${commitId.take(7)}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = model::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            entry?.let {
                Text(it.message, style = MaterialTheme.typography.titleSmall)
                if (it.body.isNotBlank()) CommitBodyLines(it.body)
            }
            val files = result
            when {
                files == null -> LoadingBar("Reading the commit…")
                files.isFailure -> Text(ErrorText.describe(files.exceptionOrNull()!!, null))
                else -> {
                    val changes = files.getOrThrow()
                    Text(
                        "${changes.size} file(s) · +${changes.sumOf { it.linesAdded }} −${changes.sumOf { it.linesRemoved }} lines",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(changes, key = { it.path }) { change ->
                            ChangeRow(change) { open = if (open == change.path) null else change.path }
                            if (open == change.path) {
                                val lines = change.patch.lines()
                                Column { lines.take(MAX_LINES).forEach { DiffLine(it) } }
                                if (lines.size > MAX_LINES) Text("Diff shortened.", Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
