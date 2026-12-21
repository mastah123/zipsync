package com.zipsync.app.ui.importzip

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zipsync.app.git.ChangePlan
import com.zipsync.app.git.SyncState
import com.zipsync.app.model.CommitMode
import com.zipsync.app.share.IncomingZip

sealed interface ImportStage {
    data class Working(val step: String) : ImportStage
    data class Review(val plan: ChangePlan, val warnings: List<String>) : ImportStage
    data class Blocked(val state: SyncState, val reason: String? = null) : ImportStage
    data class Failed(val message: String) : ImportStage
    data class Done(val message: String) : ImportStage
}

/** The import in progress for one project. */
class ImportSession(
    val projectId: String,
    val zip: IncomingZip,
    val mode: CommitMode,
    val dryRun: Boolean = false,
) {
    var stage by mutableStateOf<ImportStage>(ImportStage.Working("Starting…"))
    var message by mutableStateOf("")
    var acknowledged by mutableStateOf(false)

    /** True once this zip has been committed locally. */
    var committed = false

    /** True when the last push failed only because the connection dropped. */
    var waitingForNetwork = false

    val busy: Boolean get() = stage is ImportStage.Working
}
