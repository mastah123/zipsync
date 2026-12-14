package com.zipsync.app.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zipsync.app.storage.FileAccess
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.SectionCard

/** All permissions in one place, each with its state and where to switch it on. */
@Composable
fun PermissionsCard(model: AppViewModel, titled: Boolean = false) {
    val context = LocalContext.current
    fun openNotificationSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
    fun openInstallSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
            )
        }
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        model.refreshPermissions()
        if (!granted) openNotificationSettings()
    }

    SectionCard(if (titled) "Permissions" else null) {
        PermissionRow(
            title = "All files access",
            allowed = model.fileAccess,
            hint = "Needed to clone and update project folders.",
            onClick = { FileAccess.openSettings(context) },
        )
        PermissionRow(
            title = "Install apps",
            allowed = model.installApps,
            hint = "Needed to open downloaded APKs in the installer.",
            onClick = ::openInstallSettings,
        )
        PermissionRow(
            title = "Notifications",
            allowed = model.notifications,
            hint = "Optional. Build results and install alerts.",
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    request.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openNotificationSettings()
                }
            },
        )
    }
}

@Composable
private fun PermissionRow(title: String, allowed: Boolean, hint: String, onClick: () -> Unit) {
    SettingRow(
        icon = if (allowed) Icons.Default.CheckCircle else Icons.Default.Warning,
        title = title,
        text = if (allowed) "Allowed" else hint,
        tint = if (allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        description = if (allowed) "Allowed" else "Not allowed",
    ) {
        if (allowed) TextButton(onClick = onClick) { Text("Manage") } else Button(onClick = onClick) { Text("Allow") }
    }
}
