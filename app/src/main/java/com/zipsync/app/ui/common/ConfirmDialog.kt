package com.zipsync.app.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

private val DELETING = listOf("delete", "remove", "clear", "discard")
private val RISKY = listOf("revert", "undo", "replace", "overwrite")

/** A yes or no pop-up. The icon follows the action word unless [icon] says otherwise. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    action: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: ImageVector? = null,
) {
    val word = action.lowercase()
    val shown = icon ?: when {
        DELETING.any { word.startsWith(it) } -> Icons.Default.Delete
        RISKY.any { word.startsWith(it) } -> Icons.Default.Warning
        else -> Icons.Default.Info
    }
    val danger = DELETING.any { word.startsWith(it) }
    AlertDialog(
        icon = { DialogIcon(shown, if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(action) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
