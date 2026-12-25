package com.zipsync.app.ui.release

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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.zipsync.app.model.ReleaseRow
import com.zipsync.app.model.RelativeTime
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.ConfirmDialog
import com.zipsync.app.ui.common.InfoChip
import com.zipsync.app.ui.common.ShowSnackbar

/** The releases and tags of the repository. Select some and delete them; it always asks first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleasesScreen(model: AppViewModel, projectId: String) {
    val releases = model.releases
    val project = model.library.find(projectId)
    val host = remember { SnackbarHostState() }
    var asking by remember { mutableStateOf(false) }
    LaunchedEffect(projectId) { releases.open(projectId) }
    ShowSnackbar(host, releases.message) { releases.consumeMessage() }
    val list = releases.rows

    Scaffold(
        snackbarHost = { SnackbarHost(host) },
        topBar = {
            TopAppBar(
                title = { Text("${project?.name ?: "Project"} releases", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = model::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { releases.load(projectId) }, enabled = !releases.working) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                releases.error != null && list == null -> Text(releases.error.orEmpty(), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
                list == null -> Text("Loading releases…", Modifier.padding(16.dp))
                list.isEmpty() -> Text("No releases or tags on GitHub.", Modifier.padding(16.dp))
                else -> Column(Modifier.fillMaxSize()) {
                    Text(
                        "${list.count { it.hasRelease }} releases · ${list.count { !it.hasRelease }} tags only",
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    PullToRefreshBox(
                        isRefreshing = releases.refreshing,
                        onRefresh = { releases.load(projectId) },
                        modifier = Modifier.weight(1f),
                    ) {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(list, key = { it.tag }) { row ->
                                ReleaseRowCard(row, row.tag in releases.selected) { releases.toggle(row.tag) }
                            }
                        }
                    }
                    Button(
                        onClick = { asking = true },
                        enabled = releases.selected.isNotEmpty() && !releases.working,
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                    ) { Text("Delete selected (${releases.selected.size})") }
                }
            }
        }
    }

    if (asking) {
        ConfirmDialog(
            title = "Delete ${releases.selected.size} selected?",
            text = "Each release and its tag are deleted from GitHub. This cannot be undone.",
            action = "Delete",
            onConfirm = { asking = false; releases.deleteSelected(projectId) },
            onDismiss = { asking = false },
        )
    }
}

@Composable
private fun ReleaseRowCard(row: ReleaseRow, selected: Boolean, onToggle: () -> Unit) {
    Card(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = selected, onCheckedChange = null)
            Icon(
                if (row.hasRelease) Icons.Default.CheckCircle else Icons.Default.Info,
                contentDescription = if (row.hasRelease) "Release" else "Tag only",
                tint = if (row.hasRelease) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(start = 8.dp),
            )
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(row.tag, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val subtitle = if (row.createdAt > 0) RelativeTime.format(row.createdAt, System.currentTimeMillis()) else "Tag only, no release"
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (row.prerelease) InfoChip("Pre-release")
            if (row.draft) InfoChip("Draft")
        }
    }
}
