package com.zipsync.app.ui.build

import com.zipsync.app.ui.common.DialogIcon
import com.zipsync.app.ui.common.DialogStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zipsync.app.build.BuildHub
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.install.InstallTracker
import com.zipsync.app.model.ProjectKind
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.ConfirmDialog
import com.zipsync.app.ui.common.InfoChip

/**
 * Pops up once when a downloaded build is ready, and offers to delete the APK afterwards: when the app is
 * seen installed (ZipSync itself), or when you come back from Android's installer.
 */
@Composable
fun InstallPrompt(model: AppViewModel) {
    val records by BuildHub.records.collectAsStateWithLifecycle()
    var returned by remember { mutableStateOf<String?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { InstallTracker.take()?.let { returned = it } }

    val ready = records.values.firstOrNull { it.apks.any { ProjectKind.isApk(it) } && !it.prompted && !it.state.active }
    // Back from the installer: the "Ready to install" pop-up has done its job.
    LaunchedEffect(returned, ready?.projectId) {
        if (ready != null && returned != null && returned in ready.apks) BuildHub.markPrompted(ready.projectId)
    }
    if (ready != null) {
        ReadyDialog(model, ready)
        return
    }
    records.values.filter { it.apks.any { ProjectKind.isApk(it) } && it.prompted && !it.state.active }
        .forEach { key(it.projectId) { InstalledDialog(model, it, returned in it.apks) { returned = null } } }
}

@Composable
private fun ReadyDialog(model: AppViewModel, ready: BuildRecord) {
    val dismiss = { BuildHub.markPrompted(ready.projectId) }
    val installed = rememberInstalled(ready.apks)
    var confirmDelete by remember { mutableStateOf(false) }
    // Already installed: skip straight to asking about deleting the APK.
    LaunchedEffect(installed) { if (installed) dismiss() }

    AlertDialog(
        icon = { DialogIcon(Icons.Default.CheckCircle) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        onDismissRequest = dismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ready to install", Modifier.weight(1f))
                IconButton(onClick = dismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }
        },
        text = {
            Column(
                Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("${ready.projectName} · commit ${ready.sha.take(7)}")
                ApkList(ready.apks)
            }
        },
        confirmButton = { TextButton(onClick = { confirmDelete = true }) { Text("Delete APK") } },
    )
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete the APK?",
            text = "Removes the APK. You can download it again.",
            action = "Delete",
            onConfirm = { confirmDelete = false; model.builds.deleteApk(ready); dismiss() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun InstalledDialog(model: AppViewModel, record: BuildRecord, fromInstaller: Boolean, onHandled: () -> Unit) {
    val seenInstalled = rememberInstalled(record.apks) && !record.deleteAsked
    if (!fromInstaller && !seenInstalled) return
    val keep = {
        if (fromInstaller) onHandled() else model.builds.keepApk(record.projectId)
    }
    AlertDialog(
        onDismissRequest = keep,
        icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        title = { Text(if (fromInstaller) "Back from the installer" else "App installed") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoChip("${record.projectName} · commit ${record.sha.take(7)}")
                Text(
                    if (fromInstaller) "Delete the APK to free space? Keep it if the install didn't finish."
                    else "Delete the APK to free space? You can download it again.",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { model.builds.deleteApk(record); onHandled() }) { Text("Delete APK") }
        },
        dismissButton = { TextButton(onClick = keep) { Text("Keep") } },
    )
}
