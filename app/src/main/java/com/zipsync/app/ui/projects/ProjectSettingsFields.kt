package com.zipsync.app.ui.projects

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.zipsync.app.model.MessageTemplate
import com.zipsync.app.model.ProjectKind
import com.zipsync.app.model.WindowsWorkflow
import com.zipsync.app.ui.SettingsDraft
import com.zipsync.app.ui.common.CommitMessageNote
import com.zipsync.app.ui.common.ModeChips
import com.zipsync.app.ui.settings.EditDialog
import com.zipsync.app.ui.settings.GroupDivider
import com.zipsync.app.ui.settings.NavRow
import com.zipsync.app.ui.settings.SettingNote
import com.zipsync.app.ui.settings.SettingsGroup
import com.zipsync.app.ui.settings.ToggleRow

private enum class Editing { KEEP, MESSAGE, TEMPLATE, FILES, PERCENT, RELEASES }

/**
 * The import settings of a project in the app's card style: groups of rows,
 * where a row either switches something or opens a small dialog for its value.
 */
@Composable
fun ProjectSettingsFields(settings: SettingsDraft, enabled: Boolean, onChange: (SettingsDraft) -> Unit) {
    var editing by rememberSaveable { mutableStateOf<Editing?>(null) }

    Label("Project type")
    SettingsGroup {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProjectKind.entries.forEach { option ->
                    FilterChip(
                        selected = settings.kind == option,
                        onClick = { onChange(settings.copy(kind = option)) },
                        label = { Text(option.label) },
                        enabled = enabled,
                    )
                }
            }
            SettingNote("Auto reads .github/workflows. Windows builds keep .exe and .msi files.")
        }
    }

    Label("Import")
    SettingsGroup {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChips(settings.commitMode, enabled) { onChange(settings.copy(commitMode = it)) }
            CommitMessageNote()
        }
        GroupDivider()
        ToggleRow(
            Icons.Default.Delete, "Delete old files not in the zip", settings.cleanExtract,
            { onChange(settings.copy(cleanExtract = it)) }, enabled,
        )
        GroupDivider()
        ToggleRow(
            Icons.Default.Warning, "Warn if the zip is for another project", settings.checkProject,
            { onChange(settings.copy(checkProject = it)) }, enabled,
        )
        GroupDivider()
        NavRow(
            Icons.Default.Lock, "Never delete", { editing = Editing.KEEP }, enabled = enabled,
            value = settings.keepList.lines().count { it.isNotBlank() }.let { if (it == 0) "None" else "$it entries" },
        )
    }

    Label("Commit message")
    SettingsGroup {
        NavRow(
            Icons.Default.Edit, "Default message", { editing = Editing.MESSAGE }, enabled = enabled,
            value = settings.defaultMessage.ifBlank { "Not set" },
        )
        GroupDivider()
        NavRow(
            Icons.Default.Settings, "Template", { editing = Editing.TEMPLATE }, enabled = enabled,
            value = settings.messageTemplate.ifBlank { "None" },
        )
    }

    Label("Ask before deleting")
    SettingsGroup {
        NavRow(
            Icons.Default.Warning, "More than (files)", { editing = Editing.FILES }, enabled = enabled,
            value = settings.maxFiles,
        )
        GroupDivider()
        NavRow(
            Icons.Default.Warning, "Or more than (% of files)", { editing = Editing.PERCENT }, enabled = enabled,
            value = "${settings.maxPercent}%",
        )
    }

    if (settings.kind != ProjectKind.WINDOWS) {
        Label("Updates")
        SettingsGroup {
            ToggleRow(
                Icons.Default.Refresh, "Update automatically after a build", settings.autoUpdate,
                { onChange(settings.copy(autoUpdate = it)) }, enabled,
            )
        }
        SettingNote("Installs the APK when a build passes. No prompt for apps ZipSync installed on Android 12 or newer; otherwise Android asks you to confirm.")
    }

    if (settings.kind == ProjectKind.WINDOWS) {
        val clipboard = LocalClipboardManager.current
        var copied by rememberSaveable { mutableStateOf(false) }
        Label("Windows releases")
        SettingsGroup {
            NavRow(
                Icons.Default.Build, "Copy Tauri workflow",
                { clipboard.setText(AnnotatedString(WindowsWorkflow.TAURI)); copied = true },
                value = if (copied) "Copied" else null,
            )
            GroupDivider()
            ToggleRow(
                Icons.Default.Refresh, "Ask about a release after each push", settings.askRelease,
                { onChange(settings.copy(askRelease = it)) }, enabled,
            )
            GroupDivider()
            NavRow(
                Icons.Default.Info, "Keep newest releases and tags", { editing = Editing.RELEASES }, enabled = enabled,
                value = settings.keepReleases,
            )
        }
        SettingNote("Paste the workflow into ${WindowsWorkflow.PATH} in your zip. It builds on every push to master and on v* tags.")
    }

    when (editing) {
        Editing.KEEP -> EditDialog(
            "Never delete", settings.keepList, { onChange(settings.copy(keepList = it)) }, { editing = null },
            label = "One path per line", lines = 3,
        )
        Editing.MESSAGE -> EditDialog(
            "Default message", settings.defaultMessage, { onChange(settings.copy(defaultMessage = it)) }, { editing = null },
        )
        Editing.TEMPLATE -> EditDialog(
            "Message template", settings.messageTemplate, { onChange(settings.copy(messageTemplate = it)) }, { editing = null },
            help = "Use {message}, {project} and {date}. Not applied to a COMMIT_MESSAGE.txt message.",
            extra = { set ->
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MessageTemplate.presets.drop(1).forEach { preset ->
                        FilterChip(selected = false, onClick = { set(preset) }, label = { Text(preset) })
                    }
                }
            },
        )
        Editing.FILES -> EditDialog(
            "More than (files)", settings.maxFiles, { onChange(settings.copy(maxFiles = it)) }, { editing = null },
            numbers = true,
        )
        Editing.PERCENT -> EditDialog(
            "More than (% of files)", settings.maxPercent, { onChange(settings.copy(maxPercent = it)) }, { editing = null },
            numbers = true, help = "From 0 to 100. Applies when a project has 5 or more files.",
        )
        Editing.RELEASES -> EditDialog(
            "Keep newest releases and tags", settings.keepReleases, { onChange(settings.copy(keepReleases = it)) }, { editing = null },
            numbers = true, help = "From 1 to 100. Used when you choose to delete older versions.",
        )
        null -> Unit
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}
