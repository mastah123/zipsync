package com.zipsync.app.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zipsync.app.BuildInfo
import com.zipsync.app.model.ThemeMode
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen
import com.zipsync.app.ui.common.ChevronUpDownIcon
import com.zipsync.app.ui.common.MainNavigation
import com.zipsync.app.ui.common.MoonIcon
import com.zipsync.app.ui.common.ScreenScaffold
import com.zipsync.app.ui.common.SunIcon
import com.zipsync.app.ui.theme.isDarkTheme

@Composable
fun SettingsScreen(model: AppViewModel) {
    ScreenScaffold(
        "Settings",
        onBack = if (model.incoming.pending != null) model::back else null,
        bottomBar = { MainNavigation(model) },
        actions = {
            // Tapping switches straight between light and dark.
            val dark = isDarkTheme(model.themeMode)
            IconButton(onClick = { model.chooseTheme(if (dark) ThemeMode.LIGHT else ThemeMode.DARK) }) {
                Icon(if (dark) SunIcon else MoonIcon, contentDescription = if (dark) "Switch to light theme" else "Switch to dark theme")
            }
        },
    ) {
        val open = { page: SettingsPage -> model.show(Screen.SettingsPage(page)) }
        val missing = listOf(model.fileAccess, model.installApps).count { !it }
        SettingsGroup {
            NavRow(
                Icons.Default.Info, "Permissions", { open(SettingsPage.PERMISSIONS) },
                value = if (missing == 0) "All set" else "$missing to allow",
            )
            GroupDivider()
            NavRow(
                Icons.Default.Lock, "GitHub token", { open(SettingsPage.TOKEN) },
                value = if (model.tokens.saved) "Saved" else "Missing",
            )
        }
        Text("Preferences", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
        SettingsGroup {
            NavRow(Icons.Default.Build, "Builds and downloads", { open(SettingsPage.BUILDS) })
            GroupDivider()
            ThemeRow(model)
        }
        LockCard(model)
        BackupCard(model)
        SettingNote("ZipSync ${BuildInfo.versionName()}")
    }
}

/** The theme row: shows System, Light or Dark and opens a small menu to change it. */
@Composable
private fun ThemeRow(model: AppViewModel) {
    var menu by remember { mutableStateOf(false) }
    Box {
        NavRow(
            icon = if (isDarkTheme(model.themeMode)) MoonIcon else SunIcon,
            title = "Theme",
            onClick = { menu = true },
            value = model.themeMode.label,
            end = ChevronUpDownIcon,
        )
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(mode.label) },
                    leadingIcon = { if (mode == model.themeMode) Icon(Icons.Default.Check, contentDescription = "Selected") },
                    onClick = { menu = false; model.chooseTheme(mode) },
                )
            }
        }
    }
}
