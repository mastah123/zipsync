package com.zipsync.app.ui.settings

import com.zipsync.app.ui.common.LoadingBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import com.zipsync.app.model.TokenExpiry
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.ConfirmDialog
import com.zipsync.app.ui.common.SectionCard

@Composable
fun TokenCard(model: AppViewModel, titled: Boolean = false) {
    val tokens = model.tokens
    // Deliberately not saveable, so the token is never written to saved instance state.
    var input by remember { mutableStateOf("") }
    var confirmRemove by remember { mutableStateOf(false) }

    SectionCard(if (titled) "GitHub token" else null) {
        val expiresAt = tokens.expiresAt
        val now = System.currentTimeMillis()
        val soon = tokens.saved && expiresAt != 0L && TokenExpiry.isSoon(expiresAt, now)
        SettingRow(
            icon = if (tokens.saved) Icons.Default.CheckCircle else Icons.Default.Warning,
            title = if (tokens.saved) "Token saved" else "No token yet",
            text = when {
                !tokens.saved -> "Lets ZipSync push and read builds."
                expiresAt == 0L -> "Encrypted on this phone. No expiry date."
                else -> "Encrypted on this phone. " + TokenExpiry.describe(expiresAt, now)
            },
            tint = if (!tokens.saved || soon) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            description = if (tokens.saved) "Saved" else "Missing",
        ) {
            if (tokens.saved) TextButton(onClick = { confirmRemove = true }, enabled = !tokens.busy) { Text("Remove") }
        }
        TokenGuide(saved = tokens.saved)
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text(if (tokens.saved) "Replace token" else "Token") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth(),
        )
        if (tokens.busy) LoadingBar("Checking token…")
        tokens.message?.let { SettingNote(it) }
        tokens.identity?.let { SettingNote("Commits are made as ${it.name} <${it.email}>") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { tokens.save(input); input = "" }, enabled = !tokens.busy && input.isNotBlank()) {
                Text("Check and save")
            }
            if (tokens.saved) {
                OutlinedButton(onClick = model::checkSavedToken, enabled = !tokens.busy) { Text("Test") }
            }
        }
    }

    if (confirmRemove) {
        ConfirmDialog(
            title = "Remove token?",
            text = "Private repositories will be unavailable until you add a token again.",
            action = "Remove",
            onConfirm = { tokens.remove(); confirmRemove = false },
            onDismiss = { confirmRemove = false },
        )
    }
}
