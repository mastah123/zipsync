package com.zipsync.app.ui.github

import com.zipsync.app.ui.common.DialogIcon
import com.zipsync.app.ui.common.DialogStyle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zipsync.app.install.ApkExport
import com.zipsync.app.model.ByteSize
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.ConfirmDialog
import com.zipsync.app.ui.common.MainNavigation
import com.zipsync.app.ui.common.ShowSnackbar
import com.zipsync.app.ui.common.SkeletonList
import com.zipsync.app.ui.projects.FolderPickerDialog
import com.zipsync.app.ui.settings.EditDialog
import com.zipsync.app.ui.settings.FieldShape
import com.zipsync.app.ui.settings.GroupDivider
import com.zipsync.app.ui.settings.NavRow
import com.zipsync.app.ui.settings.SettingsGroup

/** The GitHub tab. Inside a repository, Back goes up a folder before it leaves. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubScreen(model: AppViewModel) {
    val github = model.github
    val host = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { if (github.mine == null) github.loadMine() }
    ShowSnackbar(host, github.message) { github.consumeMessage() }
    BackHandler(enabled = github.repo != null) { github.up() }

    Scaffold(
        bottomBar = { MainNavigation(model) },
        snackbarHost = { SnackbarHost(host) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        github.repo?.let { "${it.owner}/${it.repo}" } ?: "GitHub",
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (github.repo != null) {
                        IconButton(onClick = { github.up() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    }
                },
                actions = {
                    if (github.repo == null) {
                        IconButton(onClick = github::loadMine) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (github.repo == null) RepoList(model) else RepoView(model)
        }
    }
    ClonedDialog(model)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepoList(model: AppViewModel) {
    val github = model.github
    var query by remember { mutableStateOf("") }
    var typing by remember { mutableStateOf(false) }
    val inner = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGroup(color = inner) {
            NavRow(Icons.Default.Edit, "Open any repository", { typing = true }, subtitle = "A link or owner/repo. Public repositories of others too.")
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search your repositories") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = FieldShape,
            modifier = Modifier.fillMaxWidth(),
        )
        val repos = github.mine
        when {
            github.error != null && repos == null -> Text(github.error.orEmpty(), color = MaterialTheme.colorScheme.error)
            repos == null -> SkeletonList(5)
            else -> {
                val shown = repos.filter { it.fullName.contains(query.trim(), ignoreCase = true) }
                if (shown.isEmpty()) {
                    Text("No repositories found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    PullToRefreshBox(
                        isRefreshing = github.refreshing,
                        onRefresh = github::refresh,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                    SettingsGroup(color = inner) {
                        LazyColumn {
                            itemsIndexed(shown, key = { _, repo -> repo.fullName }) { index, repo ->
                                if (index > 0) GroupDivider()
                                NavRow(
                                    icon = if (repo.isPrivate) Icons.Default.Lock else Icons.Default.Search,
                                    title = repo.fullName,
                                    subtitle = "Branch ${repo.defaultBranch}" + if (repo.isPrivate) " · private" else "",
                                    onClick = { github.openText(repo.fullName) },
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
        if (github.error != null && github.mine != null) Text(github.error.orEmpty(), color = MaterialTheme.colorScheme.error)
    }
    if (typing) {
        EditDialog(
            title = "Open repository",
            value = "",
            label = "Link or owner/repo",
            onSave = { github.openText(it) },
            onDismiss = { typing = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepoView(model: AppViewModel) {
    val github = model.github
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var makingDefault by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    val inner = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(Modifier.fillMaxSize()) {
        BranchRow(github.ref, github.branches, github.isPrivate, github::chooseBranch)
        if (github.path.isNotEmpty()) {
            Text(
                "/${github.path}",
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (github.viewing == null && !github.entries.isNullOrEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                TextButton(onClick = github::toggleSelecting) { Text(if (github.selecting) "Cancel selecting" else "Select files") }
                if (github.selecting) Text("${github.picked.size} chosen", style = MaterialTheme.typography.bodySmall)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(12.dp)) {
            val text = github.viewText
            val entries = github.entries
            when {
                github.viewing != null -> Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(github.viewing.orEmpty(), style = MaterialTheme.typography.titleSmall)
                    if (text == null) SkeletonList(3) else SelectionContainer {
                        Text(text, Modifier.padding(top = 8.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
                github.error != null && entries.isNullOrEmpty() -> Text(github.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                entries == null -> SkeletonList(5)
                entries.isEmpty() -> Text("This folder is empty.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> PullToRefreshBox(isRefreshing = github.refreshing, onRefresh = github::refresh, modifier = Modifier.fillMaxSize()) {
                  SettingsGroup(color = inner) {
                    LazyColumn {
                        itemsIndexed(entries, key = { _, entry -> entry.path }) { index, entry ->
                            if (index > 0) GroupDivider()
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                if (github.selecting) {
                                    Checkbox(
                                        checked = entry.path in github.picked,
                                        onCheckedChange = { github.togglePick(entry.path) },
                                        modifier = Modifier.padding(start = 4.dp),
                                    )
                                }
                                Box(Modifier.weight(1f)) {
                                    NavRow(
                                        icon = if (entry.isFolder) Icons.Default.Home else Icons.Default.Info,
                                        title = entry.name,
                                        subtitle = if (entry.isFolder) null else ByteSize.format(entry.size),
                                        onClick = { github.enter(entry) },
                                    )
                                }
                            }
                        }
                    }
                  }
                }
            }
        }
        Actions(github, onClone = { picking = true }, onCopy = { choosing = true }, onDefault = { makingDefault = true }, onShare = { github.zipFile?.let { ApkExport.share(context, it) } }, onSave = { github.zipFile?.let { ApkExport.saveToDownloads(context, it) } })
    }
    if (choosing) {
        ProjectChoiceDialog(
            projects = model.library.projects,
            onPick = { choosing = false; model.copyFilesInto(it) },
            onDismiss = { choosing = false },
        )
    }
    if (makingDefault) {
        ConfirmDialog(
            title = "Make ${github.ref} the default?",
            text = "GitHub opens this branch first, and new clones and zips start from it. Other branches are not changed.",
            action = "Make default",
            onConfirm = { makingDefault = false; github.makeDefault() },
            onDismiss = { makingDefault = false },
        )
    }
    if (picking) {
        FolderPickerDialog(start = "", onPick = { picking = false; github.clone(it) }, onDismiss = { picking = false })
    }
}

@Composable
private fun BranchRow(current: String, branches: List<String>, isPrivate: Boolean, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Box {
            TextButton(onClick = { open = true }, enabled = branches.size > 1) {
                Text("Branch $current")
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                branches.forEach { name ->
                    DropdownMenuItem(text = { Text(name) }, onClick = { open = false; onPick(name) })
                }
            }
        }
        if (isPrivate) Text("private", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Actions(github: GitHubController, onClone: () -> Unit, onCopy: () -> Unit, onDefault: () -> Unit, onShare: () -> Unit, onSave: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val bytes = github.zipBytes
        val clone = github.cloneProgress
        if (bytes != null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Downloading ${ByteSize.format(bytes)}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = github::cancelZip) { Text("Cancel") }
            }
        } else if (clone != null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(clone, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = github::cancelClone) { Text("Cancel") }
            }
        } else if (github.zipFile != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSave, modifier = Modifier.weight(1f)) { Text("Save to Downloads") }
                OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) { Text("Share") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = github::downloadZip, enabled = !github.busy, modifier = Modifier.weight(1f)) { Text("Download zip of ${github.ref}") }
            OutlinedButton(onClick = onClone, enabled = !github.busy, modifier = Modifier.weight(1f)) { Text("Clone") }
        }
        if (github.selecting && github.picked.isNotEmpty() && bytes == null) {
            Button(onClick = onCopy, enabled = !github.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Copy ${github.picked.size} to a project")
            }
        }
        if (github.canMakeDefault) {
            OutlinedButton(onClick = onDefault, enabled = !github.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Make ${github.ref} the default branch")
            }
        }
    }
}

@Composable
private fun ClonedDialog(model: AppViewModel) {
    val cloned = model.github.cloned ?: return
    androidx.compose.material3.AlertDialog(
        icon = { DialogIcon(Icons.Default.CheckCircle) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        onDismissRequest = model.github::dismissCloned,
        title = { Text("Cloned ${cloned.name}") },
        text = {
            Text(
                "Saved in ${cloned.folder}" +
                    if (cloned.mine) "\n\nAdd it as a project to push zips to it." else "\n\nThis is not your repository, so it can't be added as a project.",
            )
        },
        confirmButton = {
            if (cloned.mine) TextButton(onClick = { model.addClonedProject(cloned) }) { Text("Add as project") }
            else TextButton(onClick = model.github::dismissCloned) { Text("Done") }
        },
        dismissButton = { if (cloned.mine) TextButton(onClick = model.github::dismissCloned) { Text("Not now") } },
    )
}

/** Asks which project the chosen files go into. They are copied, then reviewed like any import; nothing is committed yet. */
@Composable
private fun ProjectChoiceDialog(projects: List<com.zipsync.app.model.Project>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        icon = { DialogIcon(Icons.Default.Home) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        onDismissRequest = onDismiss,
        title = { Text("Copy into which project?") },
        text = {
            Column {
                Text(
                    "The files are added to the project, then you review them. Same paths are replaced. Nothing is committed until you confirm.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (projects.isEmpty()) Text("No projects yet.", Modifier.padding(top = 12.dp))
                projects.forEach { project ->
                    TextButton(onClick = { onPick(project.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(project.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
