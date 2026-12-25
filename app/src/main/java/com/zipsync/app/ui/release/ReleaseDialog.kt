package com.zipsync.app.ui.release

import com.zipsync.app.ui.common.DialogIcon
import com.zipsync.app.ui.common.DialogStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zipsync.app.model.ReleaseVersion
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.ReleaseStage
import com.zipsync.app.ui.common.LoadingBar
import com.zipsync.app.ui.settings.FieldShape
import com.zipsync.app.ui.settings.GroupDivider
import com.zipsync.app.ui.settings.SettingsGroup
import com.zipsync.app.ui.settings.ToggleRow

/** Asks whether to tag the pushed commit. Pruning is listed in full and only happens when it is switched on. */
@Composable
fun ReleaseDialog(model: AppViewModel) {
    val controller = model.release
    val prompt = controller.prompt ?: return
    when (val stage = prompt.stage) {
        ReleaseStage.Loading -> Simple("Release", onClose = controller::dismiss) { LoadingBar("Reading tags and releases…") }
        ReleaseStage.Working -> Simple("Release", onClose = {}) { LoadingBar("Working…") }
        is ReleaseStage.Done -> Simple("Release", onClose = controller::dismiss) { Text(stage.text) }
        is ReleaseStage.Failed -> Simple("Release", onClose = controller::dismiss) { Text(stage.text) }
        is ReleaseStage.Ready -> {
            var tag by remember(stage.suggested) { mutableStateOf(stage.suggested) }
            var prerelease by remember { mutableStateOf(false) }
            var prune by remember { mutableStateOf(false) }
            val finalTag = ReleaseVersion.forPrerelease(tag.trim(), prerelease)
            val plan = controller.plan(stage, prompt.project.settings.keepReleases, finalTag)
            val count = plan.releases.size + plan.tags.size
            AlertDialog(
                icon = { DialogIcon(Icons.Default.Add) },
                shape = DialogStyle.shape,
                containerColor = DialogStyle.container,
                onDismissRequest = controller::dismiss,
                title = { Text("Create a release?") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tags commit ${prompt.sha.take(7)}. The workflow builds and publishes the release.")
                        OutlinedTextField(
                            value = tag,
                            onValueChange = { tag = it },
                            label = { Text("Tag") },
                            singleLine = true,
                            supportingText = { Text(if (ReleaseVersion.valid(finalTag)) "Will create $finalTag" else "Use a tag like v1.2.3") },
                            isError = !ReleaseVersion.valid(finalTag),
                            shape = FieldShape,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SettingsGroup(color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                            ToggleRow(null, "Pre-release (adds -beta)", prerelease, { prerelease = it })
                            GroupDivider()
                            ToggleRow(
                                null, "Delete older versions", prune, { prune = it },
                                text = "Keep the newest ${prompt.project.settings.keepReleases}",
                            )
                        }
                        if (prune) {
                            Text(
                                if (count == 0) "Nothing older to delete."
                                else "This cannot be undone. Deletes ${plan.releases.size} release(s) and ${plan.tags.size} tag(s):\n" +
                                    (plan.tags.take(10).joinToString(", ") + if (plan.tags.size > 10) " and ${plan.tags.size - 10} more" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        TextButton(onClick = controller::never) { Text("Never ask for this project") }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = ReleaseVersion.valid(finalTag),
                        onClick = { controller.create(tag, prerelease, prune) },
                    ) { Text(if (prune && count > 0) "Create and delete $count" else "Create") }
                },
                dismissButton = { TextButton(onClick = controller::dismiss) { Text("Not now") } },
            )
        }
    }
}

@Composable
private fun Simple(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    AlertDialog(
        icon = { DialogIcon(Icons.Default.Info) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        onDismissRequest = onClose,
        title = { Text(title) },
        text = content,
        confirmButton = { TextButton(onClick = onClose) { Text("OK") } },
    )
}
