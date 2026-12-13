package com.zipsync.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.unit.dp

/** The current branch under the commit list. The arrow lists GitHub's branches to switch to. */
@Composable
fun BranchBar(
    branch: String,
    branches: List<String>?,
    enabled: Boolean,
    onOpen: () -> Unit,
    onPick: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "CURRENT BRANCH",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(branch, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
            Box {
                IconButton(enabled = enabled, onClick = { open = true; onOpen() }) {
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Switch branch")
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    if (branches == null) {
                        DropdownMenuItem(text = { Text("Loading branches…") }, enabled = false, onClick = {})
                    } else {
                        branches.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                leadingIcon = { if (name == branch) Icon(Icons.Default.Check, contentDescription = "Current") },
                                onClick = { open = false; if (name != branch) onPick(name) },
                            )
                        }
                    }
                }
            }
        }
    }
}
