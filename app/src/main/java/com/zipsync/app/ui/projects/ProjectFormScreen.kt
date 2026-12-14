package com.zipsync.app.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.zipsync.app.model.RepoUrl
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.LoadingBar
import com.zipsync.app.ui.common.ScreenScaffold
import com.zipsync.app.ui.settings.EditDialog
import com.zipsync.app.ui.settings.GroupDivider
import com.zipsync.app.ui.settings.NavRow
import com.zipsync.app.ui.settings.SettingNote
import com.zipsync.app.ui.settings.SettingsGroup

/** Add or edit a project: name and repository rows, the directory, import settings and a Save button. */
@Composable
fun ProjectFormScreen(model: AppViewModel, isNew: Boolean) {
    val form = model.form
    val draft = form.draft
    var pickingFolder by rememberSaveable { mutableStateOf(false) }
    var askLink by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var editingName by rememberSaveable { mutableStateOf(false) }

    if (showSettings) {
        BackHandler { showSettings = false }
        ScreenScaffold("Import settings", onBack = { showSettings = false }) {
            ProjectSettingsFields(form.settings, !form.busy) { form.settings = it }
        }
        return
    }

    ScreenScaffold(if (isNew) "Add project" else "Edit project", onBack = model::back) {
        val repo = RepoUrl.parse(draft.repoUrl)
        SettingsGroup {
            NavRow(
                Icons.Default.Edit, "Name",
                onClick = { if (!form.busy) editingName = true },
                value = draft.name.ifBlank { "Not set" },
            )
            GroupDivider()
            NavRow(
                Icons.Default.Search, "Repository",
                onClick = { if (!form.busy && !form.loadingRepos) form.loadRepos() },
                value = repo?.let { "${it.owner}/${it.repo}" } ?: "Not chosen",
            )
        }
        DirectoryField(
            folder = draft.folder,
            enabled = !form.busy && model.fileAccess,
            onChoose = { pickingFolder = true },
        )
        SettingsGroup {
            NavRow(Icons.Default.Settings, "Import settings", onClick = { showSettings = true })
        }
        if (!model.fileAccess) SettingNote("Allow All files access in Settings to choose a folder.")
        SettingNote("Pick an existing clone of the repository, or an empty folder to clone into. The branch is the repository's default; change it later under the commit list.")

        form.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (form.busy) {
            LoadingBar(form.progress.ifBlank { "Working…" })
            OutlinedButton(onClick = form::cancel) { Text("Cancel") }
        } else {
            Button(onClick = form::submit, modifier = Modifier.fillMaxWidth()) { Text("Save project") }
        }
    }

    if (pickingFolder) {
        FolderPickerDialog(
            start = draft.folder,
            onPick = { form.draft = form.draft.copy(folder = it); pickingFolder = false },
            onDismiss = { pickingFolder = false },
        )
    }
    if (form.loadingRepos || form.repos != null) {
        RepoPickerDialog(form.repos, onPick = form::choose, onLink = { form.closeRepos(); askLink = true }, onDismiss = form::closeRepos)
    }
    if (editingName) {
        EditDialog(
            title = "Project name",
            value = draft.name,
            onSave = { form.draft = form.draft.copy(name = it.trim()) },
            onDismiss = { editingName = false },
        )
    }
    if (askLink) {
        RepoLinkDialog(onDismiss = { askLink = false }, onConfirm = { askLink = false; form.chooseLink(it) })
    }
}

/** The folder in the same card as the Active tab's directory row, with a button to choose it. */
@Composable
private fun DirectoryField(folder: String, enabled: Boolean, onChoose: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("DIRECTORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(folder.ifBlank { "Not chosen" }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = onChoose, enabled = enabled) { Text("Choose") }
        }
    }
}
