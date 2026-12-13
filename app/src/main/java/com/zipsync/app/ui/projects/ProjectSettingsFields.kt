package com.zipsync.app.ui.projects

import com.zipsync.app.ui.common.CommitMessageNote
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.zipsync.app.model.ProjectKind
import com.zipsync.app.model.WindowsWorkflow
import com.zipsync.app.model.MessageTemplate
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zipsync.app.ui.SettingsDraft
import com.zipsync.app.ui.common.ModeChips

@Composable
fun ProjectSettingsFields(settings: SettingsDraft, enabled: Boolean, onChange: (SettingsDraft) -> Unit) {
    Text("Project type", style = MaterialTheme.typography.titleMedium)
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
    Text(
        "Auto reads .github/workflows. Windows builds keep .exe and .msi files, which you can share to a PC.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (settings.kind == ProjectKind.WINDOWS) {
        val clipboard = LocalClipboardManager.current
        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(WindowsWorkflow.TAURI)) }) {
            Text("Copy Tauri workflow")
        }
        Text(
            "Paste it into ${WindowsWorkflow.PATH} in your zip. It builds on every push to master and on v* tags.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier.fillMaxWidth().toggleable(settings.askRelease, enabled, Role.Switch) {
                onChange(settings.copy(askRelease = it))
            },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Ask about a release after each push", Modifier.weight(1f))
            Switch(checked = settings.askRelease, onCheckedChange = null, enabled = enabled)
        }
        NumberField("Keep the newest releases and tags (when deleting older)", settings.keepReleases, enabled) {
            onChange(settings.copy(keepReleases = it))
        }
    }
    Text("Import settings", style = MaterialTheme.typography.titleMedium)
    ModeChips(settings.commitMode, enabled) { onChange(settings.copy(commitMode = it)) }
    CommitMessageNote()
    Row(
        Modifier.fillMaxWidth().toggleable(settings.cleanExtract, enabled, Role.Switch) {
            onChange(settings.copy(cleanExtract = it))
        },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Delete old files that are not in the zip", Modifier.weight(1f))
        Switch(checked = settings.cleanExtract, onCheckedChange = null, enabled = enabled)
    }
    OutlinedTextField(
        value = settings.keepList,
        onValueChange = { onChange(settings.copy(keepList = it)) },
        label = { Text("Never delete (one per line)") },
        enabled = enabled,
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = settings.defaultMessage,
        onValueChange = { onChange(settings.copy(defaultMessage = it)) },
        label = { Text("Default commit message") },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = settings.messageTemplate,
        onValueChange = { onChange(settings.copy(messageTemplate = it)) },
        label = { Text("Message template (optional)") },
        supportingText = { Text("Use {message}, {project} and {date}. Not applied to a COMMIT_MESSAGE.txt message.") },
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MessageTemplate.presets.drop(1).forEach { preset ->
            FilterChip(
                selected = settings.messageTemplate == preset,
                onClick = { onChange(settings.copy(messageTemplate = if (settings.messageTemplate == preset) "" else preset)) },
                label = { Text(preset) },
                enabled = enabled,
            )
        }
    }
    NumberField("Ask when deleting more than (files)", settings.maxFiles, enabled) {
        onChange(settings.copy(maxFiles = it))
    }
    NumberField("Or more than (% of files, 5 or more)", settings.maxPercent, enabled) {
        onChange(settings.copy(maxPercent = it))
    }
}

@Composable
private fun NumberField(label: String, value: String, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}
