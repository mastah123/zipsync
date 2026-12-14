package com.zipsync.app.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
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
import com.zipsync.app.ui.settings.GroupDivider
import com.zipsync.app.ui.settings.NavRow
import com.zipsync.app.ui.settings.SettingNote
import com.zipsync.app.ui.settings.SettingsGroup

/** Add or edit a project: three rows that each open a choice, and a Save button. */
@Composable
fun ProjectFormScreen(model: AppViewModel, isNew: Boolean) {
    val form = model.form
    val draft = form.draft
    var pickingFolder by rememberSaveable { mutableStateOf(false) }
    var askLink by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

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
                Icons.Default.Search, "Repository",
                onClick = { if (!form.busy && !form.loadingRepos) form.loadRepos() },
                value = repo?.let { "${it.owner}/${it.repo}" } ?: "Not chosen",
            )
            GroupDivider()
            NavRow(
                Icons.Default.Home, "Folder",
                onClick = { if (!form.busy && model.fileAccess) pickingFolder = true },
                value = draft.folder.trimEnd('/').substringAfterLast('/').ifBlank { "Not chosen" },
            )
            GroupDivider()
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
    if (askLink) {
        RepoLinkDialog(onDismiss = { askLink = false }, onConfirm = { askLink = false; form.chooseLink(it) })
    }
}
