package com.zipsync.app.install

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Counts finished installs, so screens that show the installed version can check again at once. */
object InstallEvents {
    private val count = MutableStateFlow(0)
    val changes: StateFlow<Int> = count

    fun installed() {
        count.value += 1
    }
}
