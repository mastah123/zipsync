package com.zipsync.app.ui.settings

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.SectionCard

@Composable
fun LockCard(model: AppViewModel) {
    val context = LocalContext.current
    val lock = model.lock
    SectionCard("Security") {
        SettingRow(
            icon = Icons.Default.Lock,
            title = "App lock",
            text = "Fingerprint or screen lock after 30 seconds away.",
            modifier = Modifier.toggleable(lock.enabled, role = Role.Switch) { on ->
                if (on) lock.enable(context) else lock.disable(context)
            },
        ) { Switch(checked = lock.enabled, onCheckedChange = null) }
        lock.message?.let { SettingNote(it, MaterialTheme.colorScheme.error) }
    }
}
