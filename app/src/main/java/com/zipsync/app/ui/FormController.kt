package com.zipsync.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zipsync.app.data.ProjectLibrary
import com.zipsync.app.git.CloneProgress
import com.zipsync.app.git.ErrorText
import com.zipsync.app.git.RepoManager
import com.zipsync.app.github.GitHubApi
import com.zipsync.app.github.GitHubRepo
import com.zipsync.app.model.Project
import com.zipsync.app.model.ProjectSettings
import com.zipsync.app.model.ProjectValidator
import com.zipsync.app.model.RepoUrl
import com.zipsync.app.storage.FileAccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class FormController(
    private val scope: CoroutineScope,
    private val token: () -> String?,
    private val library: () -> ProjectLibrary,
    private val onSaved: (Project) -> Unit,
) {
    var draft by mutableStateOf(blank())
    var settings by mutableStateOf(SettingsDraft.from(ProjectSettings()))
    var busy by mutableStateOf(false)
        private set
    var progress by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var repos by mutableStateOf<List<GitHubRepo>?>(null)
        private set
    var loadingRepos by mutableStateOf(false)
        private set

    private var cancelled = AtomicBoolean(false)
    private var repoJob: Job? = null

    fun start(projectId: String?) {
        draft = projectId?.let { library().find(it) } ?: blank()
        settings = SettingsDraft.from(draft.settings)
        error = null
        progress = ""
        closeRepos()
    }

    fun loadRepos() {
        val current = token()
        if (current == null) {
            error = "Add a GitHub token in Settings to list your repositories."
            return
        }
        error = null
        loadingRepos = true
        repoJob = scope.launch {
            try {
                repos = withContext(Dispatchers.IO) { GitHubApi(current).repositories() }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                error = ErrorText.describe(e, current)
            } finally {
                loadingRepos = false
            }
        }
    }

    fun closeRepos() {
        repoJob?.cancel()
        repos = null
        loadingRepos = false
    }

    private fun isNew() = library().find(draft.id) == null

    /** Looks the repository up by its link, to fill in the clone address and default branch. */
    fun chooseLink(link: String) {
        val url = RepoUrl.parse(link)
        val current = token()
        if (url == null) {
            error = "That is not a GitHub repository link."
            return
        }
        if (current == null) {
            error = "Add a GitHub token in Settings first."
            return
        }
        error = null
        loadingRepos = true
        repoJob = scope.launch {
            try {
                choose(withContext(Dispatchers.IO) { GitHubApi(current).repository(url.owner, url.repo) })
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                error = ErrorText.describe(e, current)
                loadingRepos = false
            }
        }
    }

    fun choose(repo: GitHubRepo) {
        draft = draft.copy(
            name = if (isNew()) repo.fullName.substringAfter('/') else draft.name,
            repoUrl = repo.cloneUrl,
            branch = repo.defaultBranch,
        )
        closeRepos()
    }

    fun submit() {
        if (busy) return
        if (RepoUrl.parse(draft.repoUrl) == null) {
            error = "Choose a repository."
            return
        }
        val project = draft.copy(
            name = draft.name.trim(),
            repoUrl = draft.repoUrl.trim(),
            branch = draft.branch.trim(),
        )
        val parsed = settings.parse()
        error = ProjectValidator.validate(project, library().projects, FileAccess.root)
            ?: if (parsed == null) "Deletion limits must be whole numbers (percent 0 to 100)." else null
        if (error != null || parsed == null) return
        if (!FileAccess.isGranted()) {
            error = "Allow All files access first (Settings)."
            return
        }

        val url = RepoUrl.parse(project.repoUrl)!!.cloneUrl
        val current = token()
        val flag = AtomicBoolean(false)
        cancelled = flag
        busy = true
        progress = "Checking repository…"
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val monitor = CloneProgress(flag::get) { progress = it }
                    RepoManager(current).prepare(url, project.branch, File(project.folder), monitor)
                }
                busy = false
                onSaved(project.copy(repoUrl = url, settings = parsed))
            } catch (e: Exception) {
                error = ErrorText.describe(e, current)
            } finally {
                busy = false
            }
        }
    }

    fun cancel() {
        cancelled.set(true)
        progress = "Cancelling…"
    }

    private fun blank() = Project(UUID.randomUUID().toString(), "", "", "master", "")
}
