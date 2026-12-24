package com.zipsync.app.ui.settings

import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import com.zipsync.app.build.ArtifactMode
import com.zipsync.app.build.CleanupMode
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.SectionCard

@Composable
fun DownloadCard(model: AppViewModel) {
    SectionCard(null) {
        SettingRow(
            icon = Icons.Default.Refresh,
            title = "Download on mobile data",
            text = "Off waits for Wi-Fi.",
            modifier = Modifier.toggleable(model.downloadOnMobile, role = Role.Switch) { model.allowMobileDownloads(it) },
        ) { Switch(checked = model.downloadOnMobile, onCheckedChange = null) }
        SettingRow(
            icon = Icons.Default.Build,
            title = "Retry failed builds",
            text = "Up to 2 times, after a network failure or rate limit.",
            modifier = Modifier.toggleable(model.autoRerun, role = Role.Switch) { model.chooseAutoRerun(it) },
        ) { Switch(checked = model.autoRerun, onCheckedChange = null) }
        SettingRow(
            icon = Icons.Default.Refresh,
            title = "Recheck when back online",
            text = "Resumes builds, retries pushes, refreshes history.",
            modifier = Modifier.toggleable(model.autoRecheck, role = Role.Switch) { model.chooseAutoRecheck(it) },
        ) { Switch(checked = model.autoRecheck, onCheckedChange = null) }
        SettingRow(
            icon = Icons.Default.Delete,
            title = "Clean up GitHub after a build",
            text = "Deletes older runs or artifacts once a build passes. Permanent. Needs Actions read and write.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CleanupMode.entries.forEach { mode ->
                FilterChip(
                    selected = model.cleanupMode == mode,
                    onClick = { model.chooseCleanupMode(mode) },
                    label = { Text(mode.label) },
                )
            }
        }
        if (model.cleanupMode != CleanupMode.OFF) {
            SettingRow(icon = Icons.Default.Delete, title = "Builds to keep on GitHub", text = "The newest passing builds stay.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 3, 5, 10).forEach { count ->
                    FilterChip(
                        selected = model.cleanupKeep == count,
                        onClick = { model.chooseCleanupKeep(count) },
                        label = { Text("Latest $count") },
                    )
                }
            }
        }
        SettingRow(
            icon = Icons.Default.Info,
            title = "Alert to confirm updates",
            text = "When Android needs a tap to finish an automatic update.",
            modifier = Modifier.toggleable(model.confirmAlert, role = Role.Switch) { model.chooseConfirmAlert(it) },
        ) { Switch(checked = model.confirmAlert, onCheckedChange = null) }
        SettingRow(
            icon = Icons.Default.Info,
            title = "Vibration and sound",
            text = "Buzz when a push finishes; buzz and tone when a build finishes.",
            modifier = Modifier.toggleable(model.feedback, role = Role.Switch) { model.chooseFeedback(it) },
        ) { Switch(checked = model.feedback, onCheckedChange = null) }
        SettingRow(
            icon = Icons.Default.Build,
            title = "Artifacts to download",
            text = "Debug means the artifact name contains \"debug\".",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArtifactMode.entries.forEach { mode ->
                FilterChip(
                    selected = model.artifactMode == mode,
                    onClick = { model.chooseArtifactMode(mode) },
                    label = { Text(mode.label) },
                )
            }
        }
        SettingRow(
            icon = Icons.Default.Delete,
            title = "Keep recent builds",
            text = "Per project. Older ones are deleted.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 3, 5).forEach { count ->
                FilterChip(
                    selected = model.keepBuilds == count,
                    onClick = { model.chooseKeepBuilds(count) },
                    label = { Text(if (count == 1) "Latest only" else "Latest $count") },
                )
            }
        }
    }
}
