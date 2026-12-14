package com.zipsync.app.ui.importzip

import com.zipsync.app.ui.common.CommitMessageNote
import com.zipsync.app.ui.common.LoadingBar
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import com.zipsync.app.ui.common.ModeChips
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
            Text(zip.name, style = MaterialTheme.typography.titleMedium)
            Text("Commit mode for this import")
            FilterChip(selected = override == null, onClick = { override = null }, label = { Text("Project default") })
            ModeChips(override) { override = it }
            if (override == CommitMode.AUTO) CommitMessageNote()
            DryRunToggle(dryRun) { dryRun = it }
            if (!model.fileAccess) Text("Allow file access in Settings first.")

            when {
                scores == null && model.fileAccess -> LoadingBar("Comparing with your projects…")
                suggested != null ->
                    Text("Best match: ${projects.first { it.id == suggested }.name}. Tap it to confirm.")
                scores != null -> Text("No clear match. Choose the project.")
            }

            val ordered = projects.sortedWith(
                compareByDescending<Project> { it.id == suggested }.thenByDescending { it.pinned },
            )
            ordered.forEach { project ->
                val busy = model.imports.session(project.id)?.busy == true
                val percent = scores?.get(project.id)?.let { " · $it% match" }.orEmpty()
                val label = if (busy) "${project.name} (busy)" else project.name + percent
                val go = { model.importInto(project.id, zip, override, dryRun) }
                if (project.id == suggested) {
                    Button(onClick = go, enabled = model.fileAccess && !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(label)
                    }
                } else {
                    OutlinedButton(onClick = go, enabled = model.fileAccess && !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(label)
                    }
                }
            }
            OutlinedButton(onClick = { model.show(Screen.Form(null)) }) { Text("Add project") }
            if (!model.fileAccess) OutlinedButton(onClick = { model.show(Screen.Settings) }) { Text("Open Settings") }
        }
    }
}
