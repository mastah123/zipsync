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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zipsync.app.build.BuildHub
import com.zipsync.app.data.BuildLogStore
import com.zipsync.app.model.BuildLog
import com.zipsync.app.model.BuildLogEntry
import com.zipsync.app.model.BuildStats
import com.zipsync.app.model.ByteSize
import com.zipsync.app.model.DurationText
import com.zipsync.app.model.RelativeTime
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.EmptyState
import com.zipsync.app.ui.common.DiffColors

/** Every finished build of a project. The list is read from the phone, so it shows at once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildHistoryScreen(model: AppViewModel, projectId: String) {
    val context = LocalContext.current
    val store = remember { BuildLogStore(context) }
    val records by BuildHub.records.collectAsStateWithLifecycle()
    val project = model.library.find(projectId)
    // The saved list plus the build that is open right now, which may have just finished.
    val entries = records[projectId]?.let { BuildLog.from(it) }
        ?.let { BuildLog.add(store.load(projectId), it) } ?: store.load(projectId)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${project?.name ?: "Project"} builds", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = model::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        if (entries.isEmpty()) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Default.Build,
                    title = "No finished builds yet",
                    text = "Watched builds appear here once finished.",
                )
            }
        } else {
            LazyColumn(
                Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item(key = "chart") { BuildChart(remember(entries) { BuildStats.of(entries) }) }
                items(entries, key = { "${it.sha}-${it.startedAt}" }) { BuildRow(it) }
            }
        }
    }
}

@Composable
private fun BuildRow(entry: BuildLogEntry) {
    val ok = DiffColors.Added
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (entry.passed) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = if (entry.passed) "Passed" else "Failed",
                tint = if (entry.passed) ok else MaterialTheme.colorScheme.error,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${if (entry.passed) "Passed" else "Failed"} · ${entry.sha.take(7)}",
                    style = MaterialTheme.typography.titleMedium,
                )
                val parts = listOfNotNull(
                    RelativeTime.format(entry.finishedAt, System.currentTimeMillis()),
                    entry.durationMs?.let { "took ${DurationText.format(it)}" },
                    entry.sizeBytes.takeIf { it > 0 }?.let { ByteSize.format(it) },
                    entry.version,
                )
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                entry.error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
