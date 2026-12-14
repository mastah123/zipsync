package com.zipsync.app.ui.projects

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zipsync.app.model.CommitMode
import com.zipsync.app.ui.importzip.ImportSession
import com.zipsync.app.ui.importzip.ImportStage

/**
 * The import row. The left icon is three bars when idle, a spinner while a zip is being processed and a
 * green check when it is ready to commit. The three dots switch Manual/Auto, preview, or pick another zip.
 */
@Composable
fun ImportRow(
    session: ImportSession?,
    reading: Boolean,
    mode: CommitMode,
    preview: Boolean,
    enabled: Boolean,
    onTap: () -> Unit,
    onMode: (CommitMode) -> Unit,
    onPreview: (Boolean) -> Unit,
    onChooseZip: () -> Unit,
    onLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    val stage = session?.stage
    val busy = stage is ImportStage.Working
    val subtitle = when {
        reading -> "Reading zip…"
        stage == null -> if (enabled) "Tap to choose a zip" else "Allow file access in Settings"
        stage is ImportStage.Working -> stage.step
        stage is ImportStage.Review -> when {
            session?.countdown != null -> "Auto commit in ${session?.countdown} s"
            session?.dryRun == true -> "Preview ready · ${stage.plan.summary}"
            else -> "Ready to commit · ${stage.plan.summary}"
        }
        stage is ImportStage.Blocked -> "Needs your attention"
        stage is ImportStage.Failed -> "Failed. Tap for details"
        else -> "Done"
    }
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f)
                    .clickable(enabled = enabled && !reading) { onTap() }
                    .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    when {
                        reading || busy -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        stage is ImportStage.Review -> Icon(Icons.Default.CheckCircle, "Ready to commit", tint = Color(0xFF2E9E44))
                        stage is ImportStage.Blocked || stage is ImportStage.Failed ->
                            Icon(Icons.Default.Warning, "Needs attention", tint = MaterialTheme.colorScheme.error)
                        else -> Icon(Icons.Default.Menu, contentDescription = null)
                    }
                }
                Column {
                    Text("IMPORT", style = MaterialTheme.typography.titleMedium)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Import options") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    CommitMode.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(if (option == CommitMode.AUTO) "Auto commit" else "Manual commit") },
                            leadingIcon = { if (option == mode) Icon(Icons.Default.Check, contentDescription = "Selected") },
                            onClick = { menu = false; onMode(option) },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Preview only") },
                        leadingIcon = { if (preview) Icon(Icons.Default.Check, contentDescription = "On") },
                        onClick = { menu = false; onPreview(!preview) },
                    )
                    DropdownMenuItem(
                        text = { Text("Choose another zip") },
                        enabled = enabled && !busy && !reading,
                        onClick = { menu = false; onChooseZip() },
                    )
                    DropdownMenuItem(
                        text = { Text("Import from link") },
                        enabled = enabled && !busy && !reading,
                        onClick = { menu = false; onLink() },
                    )
                }
            }
        }
    }
}
