package com.zipsync.app.ui.importzip

import com.zipsync.app.ui.common.CommitMessageNote
import com.zipsync.app.ui.common.LoadingBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zipsync.app.model.ByteSize
import com.zipsync.app.ui.common.ButtonLabel
import com.zipsync.app.ui.common.InfoNote
import com.zipsync.app.ui.common.SectionCard
import com.zipsync.app.ui.settings.SettingRow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.zipsync.app.git.ProjectScanner
import com.zipsync.app.model.CommitMode
import com.zipsync.app.model.Project
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen
import com.zipsync.app.ui.common.ScreenScaffold
import com.zipsync.app.zip.ProjectMatcher
import com.zipsync.app.zip.ZipInspector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PickProjectScreen(model: AppViewModel) {
    val zip = model.incoming.pending
    var override by rememberSaveable { mutableStateOf<CommitMode?>(null) }
    var dryRun by rememberSaveable { mutableStateOf(false) }
    val library = model.library
    val projects = (library.openProjects + library.projects).distinctBy { it.id }
    val scores by produceState<Map<String, Int>?>(null, zip, projects, model.fileAccess) {
        value = null
        if (zip != null && model.fileAccess) {
            value = withContext(Dispatchers.IO) { ProjectScanner.scores(ZipInspector.quickPaths(zip.file), projects) }
        }
    }
    val suggested = scores?.let { ProjectMatcher.suggest(it) }

    ScreenScaffold("Choose project", onBack = model::back) {
        if (model.incoming.loading) LoadingBar("Reading zip…")
        model.incoming.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (zip != null) {
            val fileCount by produceState<Int?>(null, zip) {
                value = withContext(Dispatchers.IO) { runCatching { ZipInspector.quickPaths(zip.file).size }.getOrNull() }
            }
            ZipInfoCard(zip.name, zip.file.length(), fileCount)
            SectionCard("Commit mode for this import") {
                ModeChoice(override) { override = it }
                if (override == CommitMode.AUTO) CommitMessageNote()
            }
            SectionCard(null) {
                SettingRow(
                    icon = Icons.Default.Search,
                    title = "Dry run",
                    text = "Preview only, change nothing.",
                    modifier = Modifier.toggleable(dryRun, role = Role.Switch) { dryRun = it },
                ) { Switch(checked = dryRun, onCheckedChange = null) }
            }
            if (!model.fileAccess) {
                InfoNote("Allow file access in Settings first.")
                OutlinedButton(onClick = { model.show(Screen.Settings) }) { ButtonLabel(Icons.Default.Settings, "Open Settings") }
            }

            when {
                scores == null && model.fileAccess -> LoadingBar("Comparing with your projects…")
                suggested != null ->
                    Text("Best match: ${projects.first { it.id == suggested }.name}. Tap it to confirm.", style = MaterialTheme.typography.bodyMedium)
                scores != null -> Text("No clear match. Choose the project.", style = MaterialTheme.typography.bodyMedium)
            }

            val ordered = projects.sortedWith(
                compareByDescending<Project> { it.id == suggested }.thenByDescending { scores?.get(it.id) ?: 0 }.thenByDescending { it.pinned },
            )
            ordered.forEach { project ->
                val busy = model.imports.session(project.id)?.busy == true
                ProjectCard(
                    project = project,
                    percent = scores?.get(project.id),
                    best = project.id == suggested,
                    busy = busy,
                    enabled = model.fileAccess && !busy,
                ) { model.importInto(project.id, zip, override, dryRun) }
            }
            OutlinedButton(onClick = { model.show(Screen.Form(null)) }) { ButtonLabel(Icons.Default.Add, "Add project") }
        }
    }
}

@Composable
private fun ZipInfoCard(name: String, bytes: Long, files: Int?) {
    SectionCard(null) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(ByteSize.format(bytes), files?.let { "$it files" }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Project default, Manual or Auto as one switch row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeChoice(selected: CommitMode?, onSelect: (CommitMode?) -> Unit) {
    val options = listOf<Triple<CommitMode?, String, ImageVector>>(
        Triple(null, "Default", Icons.Default.Settings),
        Triple(CommitMode.MANUAL, "Manual", Icons.Default.Search),
        Triple(CommitMode.AUTO, "Auto", Icons.Default.Refresh),
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (mode, label, icon) ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text(label) },
            )
        }
    }
}

/** One project: its icon and name, a bar for how well the zip matches it, and "Best match" for the top one. */
@Composable
private fun ProjectCard(project: Project, percent: Int?, best: Boolean, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val container = if (best) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    Card(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = container)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (best) Icons.Default.CheckCircle else Icons.Default.Home,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(Modifier.weight(1f)) {
                    Text(project.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val note = when {
                        busy -> "Busy with another import"
                        best -> "Best match"
                        else -> null
                    }
                    note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                percent?.let { Text("$it%", style = MaterialTheme.typography.titleMedium) }
            }
            percent?.let {
                LinearProgressIndicator(progress = { it / 100f }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
