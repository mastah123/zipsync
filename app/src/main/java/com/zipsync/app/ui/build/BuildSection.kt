package com.zipsync.app.ui.build

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.build.BuildState
import com.zipsync.app.model.Project
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.ConfirmDialog
import com.zipsync.app.ui.common.EmptyState
import com.zipsync.app.ui.common.InfoChip
import com.zipsync.app.ui.common.LoadingBar
import com.zipsync.app.ui.common.SectionCard

/** The Build pop-up: banner, steps and APKs scroll; the actions are in the 3-dot menu on top. */
@Composable
fun ColumnScope.BuildSection(model: AppViewModel, project: Project, record: BuildRecord?) {
    val builds = model.builds
    val busy = builds.isBusy(project.id)
    val canCheck = model.fileAccess && !busy && record?.state?.active != true
    var confirmClear by rememberSaveable(project.id) { mutableStateOf(false) }
    var deleting by rememberSaveable(project.id) { mutableStateOf(false) }
    val installed = rememberInstalled(record?.apks.orEmpty())

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Latest build", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        BuildMenu(
            canRedownload = record?.state == BuildState.PASSED,
            canCheck = canCheck,
            canClear = !busy && record?.state?.active != true,
            runUrl = record?.runs?.firstOrNull { it.url.isNotBlank() }?.url,
            onRedownload = { record?.let(builds::redownload) },
            onCheck = { builds.checkLatest(project) },
            onClear = { confirmClear = true },
            onHistory = { model.show(com.zipsync.app.ui.Screen.Builds(project.id)) },
            onRuns = { model.show(com.zipsync.app.ui.Screen.Runs(project.id)) },
            onReleases = { model.show(com.zipsync.app.ui.Screen.Releases(project.id)) },
        )
    }

    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (record == null) {
            EmptyState(
                icon = Icons.Default.Build,
                title = "No build yet",
                text = "Push a zip, or check the latest commit.",
            )
        } else {
            BuildBanner(record)
            if (record.state == BuildState.DOWNLOADING && record.downloadTotal > 0) {
                DownloadBar(record) { builds.cancelDownload(project.id) }
            } else if (record.state.active) {
                LoadingBar(sentence(record.state) + "…")
            }
            record.note?.let { Text(it) }
            if (record.state == BuildState.FAILED) FailureView(model, record, busy)
            RunTimeline(record)
            record.apks.forEach { path -> ApkCard(record, path, installed, busy) { deleting = true } }
            if (record.downloadPending) {
                Button(onClick = { builds.downloadNow(record) }) { Text("Download now") }
            }
            if (record.state == BuildState.STOPPED || record.state == BuildState.NO_RUN) {
                Button(onClick = { builds.resume(record) }) { Text("Check again") }
            }
            ApkHistoryList(project.id, record.apks)
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Clear downloads?",
            text = "Deletes every downloaded APK of \"${project.name}\", including saved earlier builds. " +
                "Results and history are kept.",
            action = "Clear",
            onConfirm = { confirmClear = false; builds.clearDownloads(project.id) },
            onDismiss = { confirmClear = false },
        )
    }
    if (deleting && record != null) {
        ConfirmDialog(
            title = "Delete the APK?",
            text = "Removes the APK. Download again to get it back.",
            action = "Delete",
            onConfirm = { deleting = false; builds.deleteApk(record) },
            onDismiss = { deleting = false },
        )
    }
}

internal fun sentence(state: BuildState) = when (state) {
    BuildState.WAITING -> "Waiting for GitHub"
    BuildState.RUNNING -> "Building"
    BuildState.DOWNLOADING -> "Downloading"
    BuildState.PASSED -> "Build passed"
    BuildState.FAILED -> "Build failed"
    BuildState.NO_RUN -> "No build found"
    BuildState.STOPPED -> "Not watching"
}
