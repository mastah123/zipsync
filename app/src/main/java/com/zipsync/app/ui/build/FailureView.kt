package com.zipsync.app.ui.build

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.build.ClaudePrompt
import com.zipsync.app.build.ErrorCard
import com.zipsync.app.build.ErrorCards
import com.zipsync.app.share.FileSharing
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen
import java.io.File

private const val PREVIEW = 3

@Composable
fun FailureView(model: AppViewModel, record: BuildRecord, busy: Boolean) {
    val context = LocalContext.current
    val failure = record.failure ?: return
    Text("Job: ${failure.job}")
    failure.step?.let { Text("Failed step: $it") }
    ErrorCardList(ErrorCards.group(failure.errorLines))
    Button(
        onClick = { FileSharing.copy(context, ClaudePrompt.forFailure(record)) },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Copy error for Claude") }
    val log = failure.logPath?.let(::File)
    if (log != null) {
        OutlinedButton(onClick = { model.show(Screen.Log(record.projectId)) }, Modifier.fillMaxWidth()) {
            Text("View full log")
        }
        OutlinedButton(onClick = { FileSharing.shareText(context, log) }, Modifier.fillMaxWidth()) {
            Text("Share log")
        }
    }
    OutlinedButton(onClick = { model.builds.rerun(record) }, Modifier.fillMaxWidth(), enabled = !busy) {
        Text("Re-run failed jobs")
    }
}

/** Each error as its own card, so long lines wrap inside the screen. */
@Composable
private fun ErrorCardList(cards: List<ErrorCard>) {
    var all by remember { mutableStateOf(false) }
    val shown = if (all) cards else cards.take(PREVIEW)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shown.forEach { ErrorCardView(it) }
            }
        }
        if (cards.size > PREVIEW) {
            TextButton(onClick = { all = !all }) { Text(if (all) "Show fewer" else "Show all ${cards.size} errors") }
        }
    }
}

@Composable
private fun ErrorCardView(card: ErrorCard) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                ErrorCards.wrappable(card.title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            card.details.forEach {
                Text(
                    ErrorCards.wrappable(it),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}
