package com.zipsync.app.ui.projects

import com.zipsync.app.ui.build.tookLabel
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import com.zipsync.app.ui.build.sizeLabel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import com.zipsync.app.install.ApkVersion
import com.zipsync.app.install.VersionCompare
import com.zipsync.app.ui.build.rememberInstalledVersion
import java.text.DateFormat
import java.util.Date
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.git.ErrorText
import com.zipsync.app.git.RepoManager
import com.zipsync.app.git.RepoStatus
import com.zipsync.app.model.ApplicationId
import com.zipsync.app.model.Project
import com.zipsync.app.model.SettingsSummary
import com.zipsync.app.ui.build.ProjectStatus
import com.zipsync.app.ui.common.ArrowDownThick
import com.zipsync.app.ui.common.ArrowUpRightThick
import com.zipsync.app.ui.common.InfoChip
import com.zipsync.app.ui.common.SkeletonLines
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** The Details tab: clone state, project settings and the latest build. */
@Composable
fun DetailsSection(
    project: Project,
    fileAccess: Boolean,
    record: BuildRecord?,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onOpenBuild: () -> Unit,
    captureVersion: (BuildRecord) -> Unit,
    onPull: suspend () -> String,
    networkTick: Int = 0,
) {
    val scope = rememberCoroutineScope()
    var pulling by remember { mutableStateOf(false) }
    var pullResult by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(record?.sha, record?.apks) { record?.let(captureVersion) }
    val status by produceState<Result<RepoStatus>?>(null, project, fileAccess, refresh, networkTick, record?.sha, record?.state?.active) {
        value = null
        if (fileAccess) {
            // Branch and last commit show at once. Counting changed files can take long in a big folder.
            value = withContext(Dispatchers.IO) { runCatching { RepoManager(null).quickStatus(File(project.folder)) } }
            if (value?.isSuccess == true) value = withContext(Dispatchers.IO) { runCatching { RepoManager(null).status(File(project.folder)) } }
        }
    }
    val counted = status?.let { it.isFailure || it.getOrNull()?.changedFiles != -1 } == true
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val chip = ProjectStatus.of(record, false)
        DetailCard(
            title = "Latest build",
            icon = chip?.icon ?: Icons.Default.Build,
            iconTint = chip?.color ?: MaterialTheme.colorScheme.primary,
            actions = { CardAction(ArrowUpRightThick, "Open build", onClick = onOpenBuild) },
        ) {
            if (record == null) {
                Text("No build yet.")
            } else {
                if (chip != null) InfoChip(chip.label, chip.icon, chip.color)
                val date = remember(record.startedAt) {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(record.startedAt))
                }
                DetailRow("Commit", "${record.sha.take(7)} · $date")
                record.tookLabel()?.let { DetailRow("Build time", it) }
                record.sizeLabel()?.let { DetailRow("Size", it) }
                if (record.packageName != null) {
                    val version = ApkVersion(record.packageName, record.versionName, record.versionCode)
                    DetailRow("Latest version", version.label)
                    // Android only lets ZipSync see its own installation, not other apps.
                    val installed = rememberInstalledVersion(record.packageName)
                    if (installed != null) {
                        DetailRow("Installed", "${installed.label} · ${VersionCompare.relation(installed.code, record.versionCode)}")
                    }
                } else {
                    // The APK is gone, so the package name comes from the project's Gradle file instead.
                    val guess = remember(project.folder, fileAccess) { if (fileAccess) ApplicationId.find(File(project.folder)) else null }
                    val installed = rememberInstalledVersion(guess)
                    if (installed != null) DetailRow("Installed", installed.label)
                    Text(
                        if (guess != null) "Latest version shows after the next build is downloaded." else "Shown after the APK is downloaded.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        DetailCard(
            title = "Local clone",
            icon = Icons.Default.Info,
            actions = {
                CardAction(ArrowDownThick, "Pull latest", enabled = fileAccess && counted && !pulling) {
                    pulling = true
                    scope.launch {
                        pullResult = onPull()
                        pulling = false
                        refresh++
                    }
                }
                CardAction(Icons.Default.Refresh, "Refresh", enabled = fileAccess && counted) { refresh++ }
            },
        ) {
            if (pulling) Text("Pulling from GitHub…", style = MaterialTheme.typography.bodySmall)
            pullResult?.let { DetailRow("Pull", it) }
            DetailRow("Repository", project.repoUrl)
            DetailRow("Branch", project.branch)
            DetailRow("Folder", project.folder)
            val result = status
            when {
                !fileAccess -> Text("Allow file access in Settings.")
                result == null -> SkeletonLines(3)
                else -> result.fold(
                    onSuccess = {
                        DetailRow("Current branch", it.branch)
                        DetailRow("Last commit", it.lastCommit ?: "none yet")
                        DetailRow("Uncommitted files", if (it.changedFiles < 0) "Counting…" else it.changedFiles.toString())
                    },
                    onFailure = { Text(ErrorText.describe(it, null)) },
                )
            }
        }
        DetailCard(
            title = "Project settings",
            icon = Icons.Default.Settings,
            actions = { CardAction(Icons.Default.Edit, "Edit project", enabled = canEdit, onClick = onEdit) },
        ) {
            SettingsSummary.lines(project.settings).forEach { (label, value) -> DetailRow(label, value) }
        }
    }
}
