package com.zipsync.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.zipsync.app.ui.build.InstallPrompt
import com.zipsync.app.ui.build.LogScreen
import com.zipsync.app.ui.history.CommitScreen
import com.zipsync.app.ui.build.BuildHistoryScreen
import com.zipsync.app.ui.build.RunsScreen
import com.zipsync.app.ui.release.ReleasesScreen
import com.zipsync.app.ui.storage.StorageScreen
import com.zipsync.app.ui.github.GitHubScreen
import com.zipsync.app.ui.release.ReleaseDialog
import com.zipsync.app.ui.settings.SettingsPageScreen
import com.zipsync.app.ui.importzip.DiffScreen
import com.zipsync.app.ui.importzip.PickProjectScreen
import com.zipsync.app.ui.lock.LockScreen
import com.zipsync.app.ui.projects.HomeScreen
import com.zipsync.app.ui.projects.ProjectFormScreen
import com.zipsync.app.ui.projects.ProjectsScreen
import com.zipsync.app.ui.settings.SettingsScreen
import com.zipsync.app.ui.setup.SetupScreen

@Composable
fun AppRoot(model: AppViewModel) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        model.refreshPermissions()
        model.builds.resumeInterrupted()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { model.lock.onStart() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        model.lock.onStop()
    }

    if (model.lock.locked) LockScreen(model.lock) else AppContent(model)
}

@Composable
private fun AppContent(model: AppViewModel) {
    val screen = model.screen
    BackHandler(enabled = screen != Screen.Home && screen != Screen.Setup) { model.back() }

    when (screen) {
        Screen.Setup -> SetupScreen(model)
        Screen.Home -> HomeScreen(model)
        Screen.Settings -> SettingsScreen(model)
        Screen.GitHub -> GitHubScreen(model)
        is Screen.Form -> ProjectFormScreen(model, isNew = screen.projectId == null)
        Screen.PickProject -> PickProjectScreen(model)
        is Screen.Diff -> DiffScreen(model, screen.projectId, screen.path)
        is Screen.Log -> LogScreen(model, screen.projectId)
        is Screen.Commit -> CommitScreen(model, screen.projectId, screen.commitId)
        is Screen.SettingsPage -> SettingsPageScreen(model, screen.page)
        is Screen.Builds -> BuildHistoryScreen(model, screen.projectId)
        is Screen.Runs -> RunsScreen(model, screen.projectId)
        is Screen.Releases -> ReleasesScreen(model, screen.projectId)
        Screen.Storage -> StorageScreen(model)
        Screen.Projects -> ProjectsScreen(model)
    }
    InstallPrompt(model)
    ReleaseDialog(model)
}
