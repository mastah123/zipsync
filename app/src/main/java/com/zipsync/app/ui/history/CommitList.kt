package com.zipsync.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zipsync.app.build.BuildHub
import com.zipsync.app.git.CommitEntry
import com.zipsync.app.model.Project
import com.zipsync.app.model.RelativeTime
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen
import com.zipsync.app.ui.common.ConfirmDialog
import com.zipsync.app.ui.common.EmptyState
import com.zipsync.app.ui.common.LoadingBar
import com.zipsync.app.ui.common.ShowSnackbar
import com.zipsync.app.ui.common.SkeletonList

private val Added = com.zipsync.app.ui.common.DiffColors.Added
private val Removed = com.zipsync.app.ui.common.DiffColors.Removed

/** The project's commits, newest first, in a list that scrolls on its own. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommitList(model: AppViewModel, project: Project, host: SnackbarHostState, modifier: Modifier = Modifier) {
    val history = model.history
    val results by BuildHub.results.collectAsStateWithLifecycle()
    var undoing by remember { mutableStateOf<CommitEntry?>(null) }
    val entries = history.entries(project.id)
    val listState = rememberLazyListState()
    val refreshing = history.isRefreshing(project.id)
    // Whenever the history has been updated, bring the latest commit back to the top.
    LaunchedEffect(refreshing, entries?.firstOrNull()?.id) {
        if (!refreshing && !entries.isNullOrEmpty()) listState.animateScrollToItem(0)
    }

    ShowSnackbar(host, history.message) { history.clearMessage() }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (history.busy) LoadingBar(history.step.ifBlank { "Working…" })
        when {
            entries == null -> SkeletonList(4)
            entries.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.AutoMirrored.Filled.List,
                    title = "No commits yet",
                    text = "Your pushed commits appear here.",
                )
            }
            else -> PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { history.refresh(project.id) },
                modifier = Modifier.weight(1f).fillMaxSize(),
            ) {
                LazyColumn(Modifier.fillMaxSize(), state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(entries, key = { _, entry -> entry.id }) { _, entry ->
                    CommitCard(
                        entry = entry,
                        isLatest = entry.id == entries.first().id,
                        result = results[project.id]?.get(entry.id),
                        busy = history.busy,
                        onUndo = { undoing = entry },
                        onPush = { history.push(project) },
                        onCheck = { history.check(project, entry.id) },
                        onDetails = { model.show(Screen.Commit(project.id, entry.id)) },
                    )
                }
                }
            }
        }
        BranchBar(
            branch = project.branch,
            branches = history.branches,
            enabled = !history.busy,
            onOpen = { history.loadBranches(project) },
            onPick = { history.switchBranch(project, it) },
        )
    }

    val pending = undoing
    if (pending != null) {
        ConfirmDialog(
            title = "Undo this commit?",
            text = "ZipSync adds a new commit that reverses \"${pending.message}\", updates the files and pushes it. " +
                "History is not rewritten.",
            action = "Undo",
            onConfirm = { undoing = null; history.undo(project) },
            onDismiss = { undoing = null },
        )
    }
}

@Composable
private fun CommitCard(
    entry: CommitEntry,
    isLatest: Boolean,
    result: String?,
    busy: Boolean,
    onUndo: () -> Unit,
    onPush: () -> Unit,
    onCheck: () -> Unit,
    onDetails: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val canPush = isLatest && !entry.pushed
    val canCheck = entry.pushed && result == null
    val ago = RelativeTime.format(entry.time, System.currentTimeMillis())
    val who = if (entry.author.isBlank()) "Committed" else "${entry.author} committed"
    val status = when {
        !entry.pushed -> " · Not pushed"
        result == "passed" -> " · Build passed"
        result == "failed" -> " · Build failed"
        else -> ""
    }
    val content: @Composable () -> Unit = {
        Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (entry.body.isNotBlank()) {
                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = if (expanded) "Hide message" else "Show message",
                        modifier = Modifier.rotate(if (expanded) 180f else 0f),
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(entry.message, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "$who $ago$status",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        entry.shortId.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (entry.added >= 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${entry.added} ++", style = MaterialTheme.typography.labelMedium, color = Added)
                        Text("${entry.removed} --", style = MaterialTheme.typography.labelMedium, color = Removed)
                    }
                }
            }
        }
        if (expanded) CommitBodyLines(entry.body, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp))
        }
    }
    Box {
        Card(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) { content() }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Details") }, onClick = { menu = false; onDetails() })
            if (canPush) DropdownMenuItem(text = { Text("Push") }, enabled = !busy, onClick = { menu = false; onPush() })
            if (canCheck) DropdownMenuItem(text = { Text("Check build") }, enabled = !busy, onClick = { menu = false; onCheck() })
            if (isLatest) DropdownMenuItem(text = { Text("Undo…") }, enabled = !busy, onClick = { menu = false; onUndo() })
        }
    }
}
