package com.zipsync.app.ui.importzip

import com.zipsync.app.ui.common.DialogIcon
import com.zipsync.app.ui.common.DialogStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zipsync.app.model.Project
import com.zipsync.app.ui.AppViewModel

/** Stops an import whose zip looks like it belongs to another project, in Manual and Auto alike. */
@Composable
fun WrongProjectDialog(model: AppViewModel, project: Project, session: ImportSession) {
    val verdict = session.mismatch ?: return
    if (session.mismatchAccepted || session.stage !is ImportStage.Review) return
    val other = verdict.other
    AlertDialog(
        icon = { DialogIcon(Icons.Default.Warning) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        onDismissRequest = {},
        title = { Text("This zip may be for another project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Importing here commits to ${project.name}" +
                        (other?.let { ", but it looks like ${it.name}." } ?: ", but it doesn't look like this project."),
                )
                verdict.reasons.forEach { Text("• $it") }
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.End) {
                if (other != null) {
                    TextButton(onClick = { model.moveImport(session, other.id) }) { Text("Open ${other.name} instead") }
                }
                TextButton(onClick = { model.imports.acceptMismatch(session) }) { Text("Import here anyway") }
                TextButton(onClick = { model.imports.dismiss(project.id) }) { Text("Cancel") }
            }
        },
    )
}
