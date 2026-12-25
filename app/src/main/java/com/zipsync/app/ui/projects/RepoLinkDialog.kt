package com.zipsync.app.ui.projects

import com.zipsync.app.ui.common.DialogIcon
import com.zipsync.app.ui.common.DialogStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.zipsync.app.ui.settings.FieldShape
import com.zipsync.app.model.RepoUrl

/** Asks for a GitHub repository link when the repository is not in the list. */
@Composable
fun RepoLinkDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        icon = { DialogIcon(Icons.Default.Edit) },
        shape = DialogStyle.shape,
        containerColor = DialogStyle.container,
        onDismissRequest = onDismiss,
        title = { Text("Repository link") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("https://github.com/owner/repo") },
                singleLine = true,
                shape = FieldShape,
                isError = text.isNotBlank() && RepoUrl.parse(text) == null,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(enabled = RepoUrl.parse(text) != null, onClick = { onConfirm(text.trim()) }) { Text("Use") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
