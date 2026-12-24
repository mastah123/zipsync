package com.zipsync.app.ui.release

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zipsync.app.git.ErrorText
import com.zipsync.app.github.ReleasesApi
import com.zipsync.app.model.Project
import com.zipsync.app.model.ReleaseRow
import com.zipsync.app.model.ReleaseRows
import com.zipsync.app.model.RepoUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Releases screen: the releases and tags of a repository, to look at and delete. */
class ReleasesController(
    private val scope: CoroutineScope,
    private val token: () -> String?,
    private val project: (String) -> Project?,
) {
    var rows by mutableStateOf<List<ReleaseRow>?>(null)
        private set
    var selected by mutableStateOf<Set<String>>(emptySet())
        private set
    var working by mutableStateOf(false)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun consumeMessage() { message = null }

    fun open(projectId: String) {
        rows = null
        selected = emptySet()
        error = null
        load(projectId)
    }

    fun toggle(tag: String) {
        selected = if (tag in selected) selected - tag else selected + tag
    }

    private fun api(projectId: String): ReleasesApi? {
        val repo = project(projectId)?.repoUrl?.let(RepoUrl::parse)
        val key = token()
        if (repo == null || key == null) {
            error = "Add a token in Settings."
            return null
        }
        return ReleasesApi(key, repo.owner, repo.repo)
    }

    fun load(projectId: String) {
        val api = api(projectId) ?: return
        refreshing = true
        scope.launch {
            try {
                rows = withContext(Dispatchers.IO) { ReleaseRows.build(api.tags(), api.releases()) }
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = ErrorText.describe(e, token())
            } finally {
                refreshing = false
            }
        }
    }

    /** Deletes the selected releases and their tags. The screen asks first. */
    fun deleteSelected(projectId: String) {
        val api = api(projectId) ?: return
        val targets = rows.orEmpty().filter { it.tag in selected }
        if (targets.isEmpty()) return
        working = true
        scope.launch {
            val failed = withContext(Dispatchers.IO) {
                var count = 0
                targets.forEach { row ->
                    row.releaseId?.let { id -> runCatching { api.deleteRelease(id) }.onFailure { count++ } }
                    runCatching { api.deleteTag(row.tag) }.onFailure { if (row.releaseId == null) count++ }
                }
                count
            }
            working = false
            selected = emptySet()
            message = if (failed == 0) "Deleted ${targets.size}." else "Deleted ${targets.size - failed}, $failed failed."
            load(projectId)
        }
    }
}
