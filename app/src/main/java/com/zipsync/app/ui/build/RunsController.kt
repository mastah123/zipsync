package com.zipsync.app.ui.build

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zipsync.app.build.BuildHub
import com.zipsync.app.build.CleanupMode
import com.zipsync.app.build.RepoRun
import com.zipsync.app.build.RunCleanup
import com.zipsync.app.git.ErrorText
import com.zipsync.app.github.RunsApi
import com.zipsync.app.model.ByteSize
import com.zipsync.app.model.Project
import com.zipsync.app.model.RepoUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Runs screen: the workflow runs of a repository and the space their artifacts take. */
class RunsController(
    private val scope: CoroutineScope,
    private val token: () -> String?,
    private val project: (String) -> Project?,
) {
    var runs by mutableStateOf<List<RepoRun>?>(null)
        private set
    var selected by mutableStateOf<Set<Long>>(emptySet())
        private set
    var working by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun consumeMessage() { message = null }

    /** Runs that must stay: the build the app is following right now. */
    fun protectedIds(projectId: String): Set<Long> = BuildHub.record(projectId)?.runs?.map { it.id }?.toSet().orEmpty()

    fun open(projectId: String) {
        runs = null
        selected = emptySet()
        error = null
        load(projectId)
    }

    fun toggle(id: Long) {
        selected = if (id in selected) selected - id else selected + id
    }

    fun clearSelection() { selected = emptySet() }

    private fun api(projectId: String): RunsApi? {
        val repo = project(projectId)?.repoUrl?.let(RepoUrl::parse)
        val token = token()
        if (repo == null || token == null) {
            error = "Add a token in Settings."
            return null
        }
        return RunsApi(token, repo.owner, repo.repo)
    }

    var refreshing by mutableStateOf(false)
        private set

    fun load(projectId: String) {
        val api = api(projectId) ?: return
        refreshing = true
        scope.launch {
            try {
                runs = withContext(Dispatchers.IO) { api.runs() }
                error = null
            } catch (e: Exception) {
                error = ErrorText.describe(e, token())
            } finally {
                refreshing = false
            }
        }
    }

    /** Deletes the selected runs (with their artifacts), or only their artifacts. */
    fun deleteSelected(projectId: String, mode: CleanupMode) {
        val targets = runs.orEmpty().filter { it.id in selected && it.id !in protectedIds(projectId) }
        apply(projectId, targets, mode)
    }

    /** Deletes every finished run except the newest [keep]. */
    fun keepLatest(projectId: String, keep: Int) {
        val targets = RunCleanup.plan(runs.orEmpty(), keep, protectedIds(projectId), includeFailed = true)
        apply(projectId, targets, CleanupMode.RUNS)
    }

    private fun apply(projectId: String, targets: List<RepoRun>, mode: CleanupMode) {
        val api = api(projectId) ?: return
        val usable = if (mode == CleanupMode.ARTIFACTS) RunCleanup.withArtifacts(targets) else targets
        if (usable.isEmpty()) {
            message = "Nothing to delete."
            return
        }
        working = true
        scope.launch {
            val done = withContext(Dispatchers.IO) { RunCleanup.apply(api, usable, mode) { ErrorText.describe(it, token()) } }
            working = false
            selected = emptySet()
            message = done.error ?: "Freed ${ByteSize.format(done.freedBytes)}."
            load(projectId)
        }
    }
}
