package com.zipsync.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zipsync.app.git.CommitBody

/** The commit message below its first line: "-" lines as bullets, other lines as plain text. */
@Composable
fun CommitBodyLines(body: String, modifier: Modifier = Modifier) {
    SelectionContainer {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            CommitBody.lines(body).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (line.bullet) Text("•", style = MaterialTheme.typography.bodyMedium)
                    Text(line.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
