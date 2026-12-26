package com.zipsync.app.ui.storage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zipsync.app.model.ByteSize
import com.zipsync.app.model.RelativeTime
import com.zipsync.app.model.RepoStorage
import com.zipsync.app.model.StorageRules
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.ButtonLabel
import com.zipsync.app.ui.common.ConfirmDialog
import com.zipsync.app.ui.common.InfoNote
import com.zipsync.app.ui.common.ScreenScaffold
import com.zipsync.app.ui.common.SectionCard
import com.zipsync.app.ui.common.ShowSnackbar
import com.zipsync.app.ui.settings.SettingRow

private val LIMITS = listOf(1, 3, 5, 10)
private val WARN_MB = listOf(500, 1024, 2048, 5120)

/** What every repository holds on GitHub, biggest first, with one limit and a clean-up for all of them. */
@Composable
fun StorageScreen(model: AppViewModel) {
    val storage = model.storage
    val host = remember { SnackbarHostState() }
    var asking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!storage.scanned) storage.scan() }
    ShowSnackbar(host, storage.message) { storage.consumeMessage() }

    val plan = remember(storage.repos, model.cleanupKeep, model.cleanCaches) { storage.plan(model.cleanupKeep, model.cleanCaches) }
    val over = storage.scanned && StorageRules.overWarning(storage.repos, model.storageWarnMb * 1024L * 1024L)

    ScreenScaffold("Storage", onBack = model::back, snackbarHost = { SnackbarHost(host) }, actions = {
        androidx.compose.material3.IconButton(onClick = storage::scan, enabled = !storage.scanning && !storage.cleaning) {
            Icon(Icons.Default.Refresh, contentDescription = "Scan again")
        }
    }) {
        storage.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (storage.scanning) {
            Text("Looking at ${storage.done} of ${storage.total} repositories…", style = MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(progress = { storage.done / storage.total.coerceAtLeast(1).toFloat() }, modifier = Modifier.fillMaxWidth())
        }
        if (storage.scanned) Totals(storage.repos, over, model.storageWarnMb)

        SectionCard("Limit per repository") {
            Text("The newest builds keep their artifacts. Older ones are deleted by Clean up and after a passing build.", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LIMITS.forEach { count ->
                    FilterChip(selected = model.cleanupKeep == count, onClick = { model.chooseCleanupKeep(count) }, label = { Text("Keep $count") })
                }
            }
            SettingRow(
                icon = Icons.Default.Delete,
                title = "Also delete caches",
                text = "In Clean up and after a passing build. The next build is slower once.",
                modifier = Modifier.toggleable(model.cleanCaches, role = Role.Switch) { model.chooseCleanCaches(it) },
            ) { Switch(checked = model.cleanCaches, onCheckedChange = null) }
            Text("Warn when artifacts reach", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WARN_MB.forEach { mb ->
                    FilterChip(selected = model.storageWarnMb == mb, onClick = { model.chooseStorageWarn(mb) }, label = { Text(ByteSize.format(mb * 1024L * 1024L)) })
                }
            }
        }

        if (storage.scanned) {
            Button(
                onClick = { asking = true },
                enabled = !plan.isEmpty && !storage.cleaning && !storage.scanning,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ButtonLabel(
                    Icons.Default.Delete,
                    if (plan.isEmpty) "Nothing to clean up" else "Clean up all · frees ${ByteSize.format(plan.bytes)}",
                )
            }
            if (storage.cleaning) {
                Text("Deleting…", style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            InfoNote("GitHub recalculates the quota every 6 to 12 hours, so uploads may stay blocked for a while after cleaning.")
            storage.repos.forEach { RepoCard(it) }
        }
    }

    if (asking) {
        ConfirmDialog(
            title = "Clean up ${plan.artifacts.size + plan.caches.size} items?",
            text = "Deletes ${plan.artifacts.size} older artifacts and ${plan.caches.size} caches in " +
                "${(plan.artifacts.map { it.first } + plan.caches.map { it.first }).toSet().size} repositories, " +
                "freeing ${ByteSize.format(plan.bytes)}. The newest ${model.cleanupKeep} builds of each repository stay. This cannot be undone.",
            action = "Delete",
            onConfirm = { asking = false; storage.cleanUp(plan) },
            onDismiss = { asking = false },
        )
    }
}

@Composable
private fun Totals(repos: List<RepoStorage>, over: Boolean, warnMb: Int) {
    val container = if (over) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = container)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (over) Icons.Default.Warning else Icons.Default.CheckCircle, contentDescription = null, tint = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                Text(
                    if (over) "Artifacts are over ${ByteSize.format(warnMb * 1024L * 1024L)}" else "Artifacts are within your limit",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                "Artifacts ${ByteSize.format(StorageRules.artifactTotal(repos))} · ${repos.sumOf { it.artifacts.size }} files",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Caches ${ByteSize.format(repos.sumOf { it.cacheBytes })} · ${repos.sumOf { it.caches.size }} entries (not part of the artifact quota)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RepoCard(repo: RepoStorage) {
    var open by remember { mutableStateOf(false) }
    Card(onClick = { open = !open }, enabled = repo.error == null, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(if (repo.error == null) Icons.Default.Info else Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text(repo.repo, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        repo.error ?: "${repo.artifacts.size} artifacts ${ByteSize.format(repo.artifactBytes)} · ${repo.caches.size} caches ${ByteSize.format(repo.cacheBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (open) {
                repo.artifacts.sortedByDescending { it.createdMs }.take(SHOWN).forEach {
                    Text(
                        "${it.name} · ${ByteSize.format(it.size)} · ${RelativeTime.format(it.createdMs, System.currentTimeMillis())}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                repo.caches.sortedByDescending { it.size }.take(SHOWN).forEach {
                    Text("Cache ${it.key.take(24)} · ${ByteSize.format(it.size)}", style = MaterialTheme.typography.bodySmall)
                }
                if (repo.artifacts.size > SHOWN || repo.caches.size > SHOWN) {
                    Text("Only the first $SHOWN of each are listed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private const val SHOWN = 10
