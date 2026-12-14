package com.zipsync.app.ui.setup

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.zipsync.app.ui.AppViewModel
import com.zipsync.app.ui.Screen
import com.zipsync.app.ui.common.ScreenScaffold
import com.zipsync.app.ui.common.SectionCard
import com.zipsync.app.ui.settings.PermissionsCard
import com.zipsync.app.ui.settings.TokenCard

@Composable
fun SetupScreen(model: AppViewModel) {
    ScreenScaffold("Set up ZipSync") {
        Text("Allow file access and Install apps, then add your GitHub token. Notifications are optional.")
        PermissionsCard(model, titled = true)
        TokenCard(model, titled = true)
        SectionCard("First repository") {
            Text("Add a repository and choose its folder.")
            Button(
                onClick = { model.show(Screen.Form(null)) },
                enabled = model.fileAccess && model.tokens.saved,
            ) { Text("Add repository") }
        }
        TextButton(onClick = model::finishSetup) { Text("Skip for now") }
    }
}
