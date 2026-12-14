package com.zipsync.app.ui.common

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.withTimeoutOrNull

/** Shows [message] once in a snackbar, then calls [onShown] so the same text can appear again later. */
@Composable
fun ShowSnackbar(host: SnackbarHostState, message: String?, onShown: () -> Unit) {
    val done = rememberUpdatedState(onShown)
    LaunchedEffect(message) {
        if (message.isNullOrBlank()) return@LaunchedEffect
        // Messages never stay: two seconds, or sooner when the screen is left.
        withTimeoutOrNull(2_000) { host.showSnackbar(message, duration = SnackbarDuration.Indefinite) }
        done.value()
    }
}
