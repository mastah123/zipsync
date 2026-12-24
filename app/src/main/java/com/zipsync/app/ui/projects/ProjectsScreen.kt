package com.zipsync.app.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zipsync.app.build.BuildHub
import com.zipsync.app.model.Checklist
import com.zipsync.app.model.Project
import com.zipsync.app.model.ProjectSort
import com.zipsync.app.model.RepoUrl
import com.zipsync.app.model.TokenExpiry
import androidx.compose.material3.OutlinedButton
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen
import com.zipsync.app.ui.build.ProjectStatus
import com.zipsync.app.ui.common.ConfirmDialog
import com.zipsync.app.ui.common.EmptyState
import com.zipsync.app.ui.common.InfoChip
import com.zipsync.app.ui.common.MainNavigation

/** Every saved project. Tapping one opens it as a tab. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(model: AppViewModel) {
    val library = model.library
    val records by BuildHub.records.collectAsStateWithLifecycle()
    var removing by remember { mutableStateOf<Project?>(null) }
    val projects = model.sortedProjects
    val showExpiry = model.tokens.saved && model.tokens.expiresAt > 0 &&
        TokenExpiry.isSoon(model.tokens.expiresAt, System.currentTimeMillis())

    val checklist = Checklist.items(
        tokenSaved = model.tokens.saved,
        fileAccess = model.fileAccess,
        installApps = model.installApps,
        hasProject = projects.isNotEmpty(),
        firstImportDone = model.firstImportDone,
    )
    val showChecklist = Checklist.visible(checklist, model.checklistHidden)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Projects") },
                actions = {
                    SortMenu(model.projectSort, model::chooseSort)
                    IconButton(onClick = { model.show(Screen.Form(null)) }) {
                        Icon(Icons.Default.Add, contentDescription = "Add project")
                    }
                },
            )
        },
        bottomBar = { MainNavigation(model) },
    ) { padding ->
            PullToRefreshBox(
                isRefreshing = model.refreshingProjects,
                onRefresh = model::refreshProjects,
                modifier = Modifier.padding(padding).fillMaxSize(),
            ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showExpiry) {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    TokenExpiry.describe(model.tokens.expiresAt, System.currentTimeMillis()),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Text("Create a new token in Settings.")
                                OutlinedButton(onClick = { model.show(Screen.Settings) }) { Text("Open Settings") }
                            }
                        }
                    }
                }
                if (showChecklist) item { ChecklistCard(model, checklist) }
                if (projects.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.AutoMirrored.Filled.List,
                            title = "No projects yet",
                            text = "Add a repository, then share zips from Claude.",
                            action = "Add project",
                            onAction = { model.show(Screen.Form(null)) },
                        )
                    }
                }
                items(projects, key = { it.id }) { project ->
                    ProjectRow(
                        project = project,
                        isOpen = project.id in library.openIds,
                        status = ProjectStatus.of(records[project.id], false),
                        busy = model.imports.session(project.id)?.busy == true,
                        onOpen = { model.openProject(project.id) },
                        onEdit = { model.show(Screen.Form(project.id)) },
                        onRemove = { removing = project },
                    )
                }
            }
            }
    }

    removing?.let { project ->
        ConfirmDialog(
            title = "Remove project?",
            text = "\"${project.name}\" is removed from ZipSync. Its folder and files stay on your phone.",
            action = "Remove",
            onConfirm = { removing = null; model.removeProject(project.id) },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun ProjectRow(
    project: Project,
    isOpen: Boolean,
    status: ProjectStatus?,
    busy: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val repo = RepoUrl.parse(project.repoUrl)?.let { "${it.owner}/${it.repo}" } ?: project.repoUrl
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(project.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$repo · ${project.branch}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isOpen) InfoChip("Open")
                    if (project.pinned) InfoChip("Pinned")
                    status?.let { InfoChip(it.label, it.icon, it.color) }
                }
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Project options") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Open") }, onClick = { menu = false; onOpen() })
                    DropdownMenuItem(text = { Text("Edit") }, enabled = !busy, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text("Remove") }, enabled = !busy, onClick = { menu = false; onRemove() })
                }
            }
        }
    }
}

/** The sort chooser beside the + button. */
@Composable
private fun SortMenu(current: ProjectSort, onChoose: (ProjectSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) {
            Text(current.label)
            Icon(Icons.Default.ArrowDropDown, contentDescription = "Sort projects")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ProjectSort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = { Text(sort.label) },
                    leadingIcon = { if (sort == current) Icon(Icons.Default.Check, contentDescription = "Selected") },
                    onClick = { open = false; onChoose(sort) },
                )
            }
        }
    }
}
