package com.zipsync.app.ui.settings

import androidx.compose.runtime.Composable
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.common.ScreenScaffold

/** The settings that open on a page of their own. */
enum class SettingsPage(val title: String) {
    PERMISSIONS("Permissions"),
    TOKEN("GitHub token"),
    BUILDS("Builds and downloads"),
}

@Composable
fun SettingsPageScreen(model: AppViewModel, page: SettingsPage) {
    ScreenScaffold(page.title, onBack = model::back) {
        when (page) {
            SettingsPage.PERMISSIONS -> PermissionsCard(model)
            SettingsPage.TOKEN -> TokenCard(model)
            SettingsPage.BUILDS -> DownloadCard(model)
        }
    }
}
