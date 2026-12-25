package com.zipsync.app.ui.build

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import com.zipsync.app.build.FailureKind
import com.zipsync.app.build.Fix
import com.zipsync.app.ui.common.ButtonLabel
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
    val kind = remember(failure) { FailureKind.of(failure) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            listOfNotNull(failure.job, failure.step).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    kind.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(kind.hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
    if (kind.fix != Fix.NONE && kind.fixLabel != null) {
        Button(
            onClick = {
                when (kind.fix) {
                    Fix.FREE_SPACE -> model.show(Screen.Runs(record.projectId))
                    Fix.RERUN -> model.builds.rerun(record)
                    Fix.SETTINGS -> model.show(Screen.Settings)
                    Fix.NONE -> Unit
                }
            },
            enabled = !(kind.fix == Fix.RERUN && busy),
            modifier = Modifier.fillMaxWidth(),
        ) { ButtonLabel(if (kind.fix == Fix.RERUN) Icons.Default.Refresh else Icons.Default.Build, kind.fixLabel) }
    }
    ErrorCardList(ErrorCards.group(failure.errorLines))
    val copyButton: @Composable () -> Unit = {
        val onClick = { FileSharing.copy(context, ClaudePrompt.forFailure(record)) }
        if (kind.fix == Fix.NONE) {
            Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) { ButtonLabel(Icons.AutoMirrored.Filled.Send, "Copy error for Claude") }
        } else {
            OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { ButtonLabel(Icons.AutoMirrored.Filled.Send, "Copy error for Claude") }
        }
    }
    copyButton()
    val log = failure.logPath?.let(::File)
    if (log != null) {
        OutlinedButton(onClick = { model.show(Screen.Log(record.projectId)) }, Modifier.fillMaxWidth()) {
            ButtonLabel(Icons.AutoMirrored.Filled.List, "View full log")
        }
        OutlinedButton(onClick = { FileSharing.shareText(context, log) }, Modifier.fillMaxWidth()) {
            ButtonLabel(Icons.Default.Share, "Share log")
        }
    }
    if (kind.fix != Fix.RERUN) {
        OutlinedButton(onClick = { model.builds.rerun(record) }, Modifier.fillMaxWidth(), enabled = !busy) {
            ButtonLabel(Icons.Default.Refresh, "Re-run failed jobs")
        }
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
