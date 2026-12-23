package com.zipsync.app.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen

/** The bottom bar: all projects, the open ones, and settings. */
@Composable
fun MainNavigation(model: AppViewModel) {
    val screen = model.screen
    NavigationBar {
        NavigationBarItem(
            selected = screen == Screen.Projects,
            onClick = { if (screen != Screen.Projects) model.show(Screen.Projects) },
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
            label = { Text("Projects") },
        )
        NavigationBarItem(
            selected = screen == Screen.Home,
            onClick = { if (screen != Screen.Home) model.show(Screen.Home) },
            icon = { Icon(Icons.Default.Home, contentDescription = null) },
            label = { Text("Active") },
        )
        NavigationBarItem(
            selected = screen == Screen.GitHub,
            onClick = { if (screen != Screen.GitHub) model.show(Screen.GitHub) },
            icon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text("GitHub") },
        )
        NavigationBarItem(
            selected = screen == Screen.Settings,
            onClick = { if (screen != Screen.Settings) model.show(Screen.Settings) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("Settings") },
        )
    }
}
