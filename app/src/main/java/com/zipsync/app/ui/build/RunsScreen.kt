package com.zipsync.app.ui.build

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zipsync.app.build.CleanupMode
import com.zipsync.app.build.RepoRun
import com.zipsync.app.model.ByteSize
import com.zipsync.app.model.RelativeTime
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.ConfirmDialog
import com.zipsync.app.ui.common.ShowSnackbar

private enum class Ask { RUNS, ARTIFACTS, KEEP }

/** Every workflow run of the repository, with the space its artifacts use, to delete what is not needed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunsScreen(model: AppViewModel, projectId: String) {
    val runs = model.runs
    val project = model.library.find(projectId)
    val host = remember { SnackbarHostState() }
    var ask by remember { mutableStateOf<Ask?>(null) }
    LaunchedEffect(projectId) { runs.open(projectId) }
    ShowSnackbar(host, runs.message) { runs.consumeMessage() }
    val list = runs.runs
    val protected = runs.protectedIds(projectId)

    Scaffold(
        snackbarHost = { SnackbarHost(host) },
        topBar = {
            TopAppBar(
                title = { Text("${project?.name ?: "Project"} runs", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = model::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { runs.load(projectId) }, enabled = !runs.working) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                runs.error != null && list == null -> Text(runs.error.orEmpty(), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
                list == null -> Text("Loading runs…", Modifier.padding(16.dp))
                list.isEmpty() -> Text("No runs on GitHub.", Modifier.padding(16.dp))
                else -> Column(Modifier.fillMaxSize()) {
                    Text(
                        "${list.size} runs · ${ByteSize.format(list.sumOf { it.artifactBytes })} in artifacts",
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    PullToRefreshBox(
                        isRefreshing = runs.refreshing,
                        onRefresh = { runs.load(projectId) },
                        modifier = Modifier.weight(1f),
                    ) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(list, key = { it.id }) { run ->
                            RunRow(run, run.id in runs.selected, run.id in protected) { runs.toggle(run.id) }
                        }
                    }
                    }
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { ask = Ask.KEEP }, enabled = !runs.working, modifier = Modifier.weight(1f)) {
                            Text("Keep latest 5")
                        }
                        OutlinedButton(onClick = { ask = Ask.ARTIFACTS }, enabled = runs.selected.isNotEmpty() && !runs.working, modifier = Modifier.weight(1f)) {
                            Text("Artifacts")
                        }
                        OutlinedButton(onClick = { ask = Ask.RUNS }, enabled = runs.selected.isNotEmpty() && !runs.working, modifier = Modifier.weight(1f)) {
                            Text("Runs")
                        }
                    }
                }
            }
        }
    }

    when (ask) {
        Ask.RUNS -> ConfirmDialog(
            "Delete ${runs.selected.size} runs?", "Their logs and artifacts are deleted from GitHub. This cannot be undone.", "Delete",
            { ask = null; runs.deleteSelected(projectId, CleanupMode.RUNS) }, { ask = null },
        )
        Ask.ARTIFACTS -> ConfirmDialog(
            "Delete artifacts?", "The selected runs stay, but their artifacts are deleted from GitHub. This cannot be undone.", "Delete",
            { ask = null; runs.deleteSelected(projectId, CleanupMode.ARTIFACTS) }, { ask = null },
        )
        Ask.KEEP -> ConfirmDialog(
            "Keep the latest 5?", "Every older finished run, failed ones too, is deleted with its artifacts. The current build stays. This cannot be undone.", "Delete",
            { ask = null; runs.keepLatest(projectId, 5) }, { ask = null },
        )
        null -> Unit
    }
}

@Composable
private fun RunRow(run: RepoRun, selected: Boolean, current: Boolean, onToggle: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = selected, onCheckedChange = { onToggle() }, enabled = !current && run.finished)
            Column(Modifier.weight(1f)) {
                Text(run.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val state = when {
                    !run.finished -> "Running"
                    run.passed -> "Passed"
                    else -> "Failed"
                }
                val parts = listOfNotNull(
                    state,
                    run.sha.take(7).takeIf { it.isNotEmpty() },
                    RelativeTime.format(run.createdMs, System.currentTimeMillis()),
                    run.artifactBytes.takeIf { it > 0 }?.let { ByteSize.format(it) },
                    "Current build".takeIf { current },
                )
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                when {
                    !run.finished -> Icons.Default.Refresh
                    run.passed -> Icons.Default.CheckCircle
                    else -> Icons.Default.Warning
                },
                contentDescription = null,
                tint = when {
                    !run.finished -> MaterialTheme.colorScheme.tertiary
                    run.passed -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.error
                },
            )
        }
    }
}
