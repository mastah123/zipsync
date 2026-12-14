package com.zipsync.app.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zipsync.app.build.BuildHub
import com.zipsync.app.git.RepoManager
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen
import com.zipsync.app.ui.build.ProjectStatus
import com.zipsync.app.ui.common.EmptyState
import com.zipsync.app.ui.common.MainNavigation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(model: AppViewModel) {
    val library = model.library
    val active = library.active
    val records by BuildHub.records.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    val stages = library.openProjects.map { model.imports.session(it.id)?.stage }
    val uncommitted by produceState(emptySet<String>(), library.openProjects, stages, model.fileAccess) {
        value = withContext(Dispatchers.IO) {
            library.openProjects
                .filter { runCatching { RepoManager(null).status(File(it.folder)).changedFiles > 0 }.getOrDefault(false) }
                .map { it.id }
                .toSet()
        }
    }
    LaunchedEffect(library.openIds, model.fileAccess) {
        if (model.fileAccess) library.openProjects.forEach { model.history.ensure(it.id) }
    }
    Scaffold(
        bottomBar = { MainNavigation(model) },
        snackbarHost = { SnackbarHost(host) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (library.openProjects.isNotEmpty()) {
                ProjectTabs(
                    library.openProjects,
                    library.activeId,
                    status = { ProjectStatus.of(records[it], it in uncommitted) },
                    canEdit = { model.imports.session(it)?.busy != true },
                    onSelect = { model.update(library.open(it)) },
                    onMove = { id, offset ->
                        val next = library.move(id, offset)
                        (next != library).also { if (it) model.update(next) }
                    },
                ) { project, action ->
                    when (action) {
                        TabAction.PIN -> model.update(library.togglePin(project.id))
                        TabAction.MUTE -> model.update(library.toggleMute(project.id))
                        TabAction.CLOSE -> model.update(library.close(project.id))
                        TabAction.EDIT -> model.show(Screen.Form(project.id))
                    }
                }
            }
            if (active != null) {
                key(active.id) {
                    ProjectPanel(
                        model = model,
                        project = active,
                        status = ProjectStatus.of(records[active.id], active.id in uncommitted),
                        record = records[active.id],
                        host = host,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                val none = library.projects.isEmpty()
                EmptyState(
                    icon = Icons.Default.Home,
                    title = if (none) "No projects yet" else "No open projects",
                    text = if (none) "Add a repository, then share zips from Claude."
                    else "Open a project from Projects.",
                    action = if (none) "Add project" else "Go to Projects",
                    onAction = { model.show(if (none) Screen.Form(null) else Screen.Projects) },
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}
