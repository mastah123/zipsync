package com.zipsync.app.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zipsync.app.model.Project
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.LoadingBar
import com.zipsync.app.ui.importzip.BlockedView
import com.zipsync.app.ui.importzip.ImportSession
import com.zipsync.app.ui.importzip.ImportStage
import com.zipsync.app.ui.importzip.ReviewActions
import com.zipsync.app.ui.importzip.ReviewBody
import com.zipsync.app.ui.importzip.ReviewTop
import com.zipsync.app.ui.importzip.StepTracker

/** A pop-up from the bottom with a title. Scrolls its content unless [scrollable] is false. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectSheet(
    title: String,
    sheetHost: SnackbarHostState,
    onDismiss: () -> Unit,
    scrollable: Boolean = true,
    titleLines: Int = 1,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.92f)) {
            Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        title,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = titleLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                    actions()
                }
                if (scrollable) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = content,
                    )
                } else {
                    content()
                }
            }
            SnackbarHost(sheetHost, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** What the Import pop-up shows for each stage of the zip. Review keeps its message and changes scrolling and its buttons fixed. */
@Composable
fun ColumnScope.ImportSheetContent(model: AppViewModel, project: Project, session: ImportSession?) {
    if (session == null) {
        Text("No zip yet. Share one from Claude, or tap Import.")
        return
    }
    when (val stage = session.stage) {
        is ImportStage.Review -> {
            ReviewTop(model, session, stage)
            Column(
                Modifier.weight(1f).fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { ReviewBody(model, session, stage) }
            ReviewActions(model, session, stage)
        }
        is ImportStage.Working -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StepTracker(com.zipsync.app.model.ImportSteps.forProgress(stage.step))
            LoadingBar(stage.step)
            Text("Keep the app open.")
        }
        is ImportStage.Blocked -> Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepTracker(1, problem = true)
            BlockedView(model.imports, session, stage)
        }
        is ImportStage.Failed -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stage.message, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = { model.imports.retry(session) }) { Text("Try again") }
            TextButton(onClick = { model.imports.dismiss(project.id) }) { Text("Cancel import") }
        }
        is ImportStage.Done -> Text(stage.message)
    }
}
