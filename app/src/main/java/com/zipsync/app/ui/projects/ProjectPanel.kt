package com.zipsync.app.ui.projects

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.model.Project
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen
import com.zipsync.app.ui.SheetKind
import com.zipsync.app.ui.build.BuildSection
import com.zipsync.app.ui.build.ProjectStatus
import com.zipsync.app.ui.common.ShowSnackbar
import com.zipsync.app.ui.history.CommitList
import com.zipsync.app.ui.importzip.CommitPushButton
import com.zipsync.app.ui.importzip.ImportStage
import com.zipsync.app.ui.importzip.WrongProjectDialog
import com.zipsync.app.ui.importzip.ZIP_TYPES

/**
 * One project: scrollable history on top, then Details and Build buttons, the Import row, the repository
 * and the folder. Details, Build and the review open as pop-ups.
 */
@Composable
fun ProjectPanel(
    model: AppViewModel,
    project: Project,
    status: ProjectStatus?,
    record: BuildRecord?,
    host: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val session = model.imports.session(project.id)
    val stage = session?.stage
    val done = stage is ImportStage.Done
    var mode by rememberSaveable(project.id, project.settings.commitMode) { mutableStateOf(project.settings.commitMode) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var askLink by rememberSaveable { mutableStateOf(false) }
    val sheet = model.openSheet?.takeIf { it.projectId == project.id }?.kind
    val sheetHost = remember { SnackbarHostState() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) model.pickZip(project.id, uri, mode, preview)
    }

    if (session != null) WrongProjectDialog(model, project, session)

    // The history is read once per project, then again only after an import finishes or on pull down.
    LaunchedEffect(project.id) { model.history.ensure(project.id) }
    LaunchedEffect(done) {
        if (done) {
            model.history.refresh(project.id)
            if (sheet == SheetKind.IMPORT) model.closeSheet()
        }
    }
    LaunchedEffect(sheet, session == null) { if (sheet == SheetKind.IMPORT && session == null) model.closeSheet() }

    ShowSnackbar(if (sheet != null) sheetHost else host, model.builds.messages[project.id] ?: model.builds.infos[project.id]) {
        model.builds.consumeMessages(project.id)
    }
    ShowSnackbar(host, model.incoming.error) { model.incoming.clearError() }
    ShowSnackbar(host, (stage as? ImportStage.Done)?.message) { model.imports.dismiss(project.id) }

    Column(modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CommitList(model, project, host, Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { model.showSheet(project.id, SheetKind.DETAILS) },
                modifier = Modifier.weight(1f).height(40.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Icon(Icons.Default.Info, contentDescription = null)
                Text("DETAILS", Modifier.padding(start = 8.dp))
            }
            FilledTonalButton(
                onClick = { model.showSheet(project.id, SheetKind.BUILD) },
                modifier = Modifier.weight(1f).height(40.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Icon(status?.icon ?: Icons.Default.Build, contentDescription = status?.description, tint = status?.color ?: androidx.compose.ui.graphics.Color.Unspecified)
                Text("BUILD", Modifier.padding(start = 8.dp))
            }
        }
        if (askLink) {
            LinkDialog(
                onDismiss = { askLink = false },
                onConfirm = { link -> askLink = false; model.pickLink(project.id, link, mode, preview) },
            )
        }
        ImportRow(
            session = session,
            reading = model.incoming.loading,
            mode = mode,
            preview = preview,
            enabled = model.fileAccess,
            onTap = { if (session == null) picker.launch(ZIP_TYPES) else model.showSheet(project.id, SheetKind.IMPORT) },
            onMode = {
                mode = it
                model.chooseCommitMode(project.id, it)
                if (it == com.zipsync.app.model.CommitMode.AUTO && session != null) model.imports.autoCommit(session)
            },
            onPreview = { preview = it },
            onChooseZip = { picker.launch(ZIP_TYPES) },
            onLink = { askLink = true },
        )
        RepoRow(model, project)
        DirectoryRow(project)
    }

    when (sheet) {
        SheetKind.DETAILS -> ProjectSheet("Details", sheetHost, model::closeSheet) {
            DetailsSection(
                project = project,
                fileAccess = model.fileAccess,
                record = record,
                canEdit = session?.busy != true,
                onEdit = { model.closeSheet(); model.show(Screen.Form(project.id)) },
                onOpenBuild = { model.showSheet(project.id, SheetKind.BUILD) },
                onPull = { model.history.pullNow(project.id) },
                networkTick = model.networkTick,
                captureVersion = model.builds::captureVersion,
            )
        }
        SheetKind.BUILD -> ProjectSheet("Build", sheetHost, model::closeSheet, scrollable = false) {
            BuildSection(model, project, record)
        }
        SheetKind.IMPORT -> ProjectSheet(
            title = session?.zip?.name ?: "Import",
            sheetHost = sheetHost,
            // Sliding the pop-up down while a zip is in review cancels that import.
            onDismiss = {
                if (session?.stage is ImportStage.Review) model.imports.dismiss(project.id)
                model.closeSheet()
            },
            scrollable = false,
            titleLines = 4,
            actions = {
                val stage = session?.stage
                if (session != null && stage is ImportStage.Review) CommitPushButton(model, session, stage)
            },
        ) {
            ImportSheetContent(model, project, session)
        }
        null -> Unit
    }
}
