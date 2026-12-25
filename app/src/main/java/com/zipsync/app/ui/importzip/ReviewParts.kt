package com.zipsync.app.ui.importzip

import com.zipsync.app.ui.common.DialogIcon
import com.zipsync.app.ui.common.DialogStyle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zipsync.app.git.ChangeType
import com.zipsync.app.model.ImportSteps
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen
import com.zipsync.app.ui.common.InfoNote
import com.zipsync.app.ui.common.InfoChip

private const val PAGE = 100

/** The fixed top of the review: steps, summary and warnings. */
@Composable
fun ReviewTop(model: AppViewModel, session: ImportSession, review: ImportStage.Review) {
    val plan = review.plan
    val detected = plan.suggestedMessage?.takeIf { it.isNotBlank() }
    // Manual review only: with Auto the push starts at once. Warnings must still be checked by hand.
    var askCommit by rememberSaveable(session.projectId, plan.treeId) {
        mutableStateOf(detected != null && !session.dryRun && review.warnings.isEmpty())
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        StepTracker(ImportSteps.REVIEW)
        if (session.dryRun) Text("Preview only. Nothing was changed and nothing will be pushed.", style = MaterialTheme.typography.bodySmall)
        Text(plan.coloredSummary(), style = MaterialTheme.typography.bodyMedium)
        if (plan.skipped.isNotEmpty()) {
            Text(
                "Not overwritten (ignored files already on phone): ${plan.skipped.joinToString()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        review.warnings.forEach { Text("⚠ $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        if (!session.dryRun && review.warnings.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().toggleable(session.acknowledged, role = Role.Checkbox) { session.acknowledged = it },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Checkbox(checked = session.acknowledged, onCheckedChange = null)
                Text("I checked these warnings", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    if (askCommit && detected != null) {
        AlertDialog(
            icon = { DialogIcon(Icons.Default.Edit) },
            shape = DialogStyle.shape,
            containerColor = DialogStyle.container,
            onDismissRequest = { askCommit = false },
            title = { Text("Commit message detected") },
            text = { Text("COMMIT_MESSAGE.txt says:\n\n\"$detected\"\n\nCommit and push now with this message?") },
            confirmButton = {
                TextButton(onClick = { askCommit = false; model.imports.publish(session) }) { Text("Commit & push") }
            },
            dismissButton = { TextButton(onClick = { askCommit = false }) { Text("Review first") } },
        )
    }
}

/** The scrolling part of the review: the commit message and the changed files. */
@Composable
fun ReviewBody(model: AppViewModel, session: ImportSession, review: ImportStage.Review) {
    val plan = review.plan
    var shown by remember(plan) { mutableIntStateOf(PAGE) }
    val detected = plan.suggestedMessage?.takeIf { it.isNotBlank() }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!session.dryRun) {
            if (detected != null) InfoChip("Commit message detected", Icons.Default.Check)
            InfoNote(
                "COMMIT_MESSAGE.txt in the zip is used as the commit message and is never committed.",
                MaterialTheme.typography.labelMedium,
            )
            OutlinedTextField(
                value = session.message,
                onValueChange = { session.message = it },
                label = { Text("Commit message") },
                placeholder = { Text("Describe this update…") },
                supportingText = { Text("Blank uses the project's default message.", style = MaterialTheme.typography.labelSmall) },
                textStyle = MaterialTheme.typography.bodyMedium,
                minLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        plan.changes.take(shown).forEach { change ->
            ChangeRow(change) { model.show(Screen.Diff(session.projectId, change.path)) }
        }
        if (plan.changes.size > shown) {
            OutlinedButton(onClick = { shown += PAGE }) { Text("Show more (${plan.changes.size - shown})") }
        }
    }
}

/** The fixed bottom of the review: Close preview. Commit & Push sits beside the zip name. */
@Composable
fun ReviewActions(model: AppViewModel, session: ImportSession, review: ImportStage.Review) {
    if (!session.dryRun) return
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (session.dryRun) {
            Button(onClick = { model.imports.dismiss(session.projectId) }, modifier = Modifier.fillMaxWidth()) {
                Text("Close preview")
            }
        }
    }
}

/** Commit & Push for the review, shown at the right of the zip name. */
@Composable
fun CommitPushButton(model: AppViewModel, session: ImportSession, review: ImportStage.Review) {
    if (session.dryRun) return
    Button(
        onClick = { model.imports.publish(session) },
        enabled = review.warnings.isEmpty() || session.acknowledged,
        shape = MaterialTheme.shapes.medium,
    ) { Text("Commit & Push") }
}
