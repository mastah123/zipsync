package com.zipsync.app.ui.github

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zipsync.app.git.CloneProgress
import com.zipsync.app.git.ErrorText
import com.zipsync.app.git.RepoManager
import com.zipsync.app.github.GitHubApi
import com.zipsync.app.github.GitHubRepo
import com.zipsync.app.github.RepoBrowserApi
import com.zipsync.app.github.RepoEntry
import com.zipsync.app.model.RepoRef
import com.zipsync.app.model.RepoUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

/** A repository that was just cloned. [mine] is true for the person's own repositories, which can be added as projects. */
class ClonedRepo(val name: String, val cloneUrl: String, val branch: String, val folder: String, val mine: Boolean)

/** The GitHub tab: your repositories, any other repository, its files and branches, zip download and clone. */
class GitHubController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val token: () -> String?,
    /** The branch a saved project of this repository uses, or null when none is saved. */
    private val projectBranch: (owner: String, repo: String) -> String? = { _, _ -> null },
) {
    var mine by mutableStateOf<List<GitHubRepo>?>(null)
        private set
    var repo by mutableStateOf<RepoUrl?>(null)
        private set
    var isPrivate by mutableStateOf(false)
        private set
    var ref by mutableStateOf("")
        private set
    var branches by mutableStateOf<List<String>>(emptyList())
        private set
    var path by mutableStateOf("")
        private set
    var entries by mutableStateOf<List<RepoEntry>?>(null)
        private set
    var viewing by mutableStateOf<String?>(null)
        private set
    var viewText by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    /** Bytes received so far while a zip downloads; null when nothing is downloading. */
    var zipBytes by mutableStateOf<Long?>(null)
        private set
    var zipFile by mutableStateOf<String?>(null)
        private set
    var cloneProgress by mutableStateOf<String?>(null)
        private set
    var cloned by mutableStateOf<ClonedRepo?>(null)
        private set

    private val stopZip = AtomicBoolean(false)
    private val stopClone = AtomicBoolean(false)
    private var job: Job? = null

    var refreshing by mutableStateOf(false)
        private set

    /** The branch GitHub opens by default. */
    var defaultBranch by mutableStateOf("")
        private set

    /** True for your own repository while a branch other than its default one is shown. */
    val canMakeDefault: Boolean get() {
        val current = repo ?: return false
        return ref.isNotEmpty() && ref != defaultBranch &&
            mine.orEmpty().any { it.fullName.equals("${current.owner}/${current.repo}", ignoreCase = true) }
    }

    /** True while you choose files to copy into a project. */
    var selecting by mutableStateOf(false)
        private set
    var picked by mutableStateOf<Set<String>>(emptySet())
        private set

    fun toggleSelecting() {
        selecting = !selecting
        picked = emptySet()
    }

    fun togglePick(path: String) {
        picked = if (path in picked) picked - path else picked + path
    }

    fun say(text: String) {
        message = text
    }

    val busy: Boolean get() = zipBytes != null || cloneProgress != null

    fun consumeMessage() { message = null }

    fun dismissCloned() { cloned = null }

    private fun api(): RepoBrowserApi? {
        val current = repo
        val key = token()
        if (current == null || key == null) {
            error = "Add a token in Settings."
            return null
        }
        return RepoBrowserApi(key, current.owner, current.repo)
    }

    private fun fail(e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        error = ErrorText.describe(e, token())
    }

    fun loadMine() {
        val key = token()
        if (key == null) {
            error = "Add a token in Settings."
            return
        }
        refreshing = true
        scope.launch {
            try {
                mine = withContext(Dispatchers.IO) { GitHubApi(key).repositories() }
                error = null
            } catch (e: Exception) {
                fail(e)
            } finally {
                refreshing = false
            }
        }
    }

    /** Opens a repository typed by hand: a link, github.com/owner/repo or owner/repo. */
    fun openText(text: String) {
        val parsed = RepoRef.parse(text)
        if (parsed == null) {
            message = "Not a GitHub repository."
            return
        }
        openRepo(parsed)
    }

    fun openRepo(target: RepoUrl) {
        val key = token()
        if (key == null) {
            error = "Add a token in Settings."
            return
        }
        repo = target
        entries = null
        viewing = null
        viewText = null
        path = ""
        error = null
        branches = emptyList()
        zipFile = null
        scope.launch {
            try {
                val info = withContext(Dispatchers.IO) { GitHubApi(key).repository(target.owner, target.repo) }
                isPrivate = info.isPrivate
                ref = info.defaultBranch
                defaultBranch = info.defaultBranch
                branches = withContext(Dispatchers.IO) { runCatching { RepoBrowserApi(key, target.owner, target.repo).branches() }.getOrDefault(listOf(ref)) }
                // Your project may push to another branch than GitHub's default one, so start on that.
                projectBranch(target.owner, target.repo)?.takeIf { it in branches }?.let { ref = it }
                list()
            } catch (e: Exception) {
                repo = null
                fail(e)
            }
        }
    }

    /** Reloads what is shown: your repository list, or the current folder when a repository is open. */
    fun refresh() {
        if (repo == null) loadMine() else list(keep = true)
    }

    private fun list(keep: Boolean = false) {
        val api = api() ?: return
        if (!keep) entries = null
        refreshing = true
        scope.launch {
            try {
                entries = withContext(Dispatchers.IO) { api.entries(ref, path) }
                error = null
            } catch (e: Exception) {
                if (!keep) entries = emptyList()
                fail(e)
            } finally {
                refreshing = false
            }
        }
    }

    fun chooseBranch(name: String) {
        if (name == ref) return
        ref = name
        path = ""
        viewing = null
        viewText = null
        zipFile = null
        list()
    }

    fun enter(entry: RepoEntry) {
        if (entry.isFolder) {
            path = entry.path
            list()
        } else {
            openFile(entry)
        }
    }

    private fun openFile(entry: RepoEntry) {
        val api = api() ?: return
        viewing = entry.path
        viewText = null
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) { api.text(ref, entry.path) }
                viewText = text ?: "This file is binary or too large to show here. Download the zip or clone the repository to open it."
            } catch (e: Exception) {
                viewing = null
                fail(e)
            }
        }
    }

    /** Goes one step back: out of a file, up a folder, or out of the repository. Returns false at the list of repositories. */
    fun up(): Boolean {
        when {
            busy -> return true
            viewing != null -> { viewing = null; viewText = null }
            path.isNotEmpty() -> { path = path.substringBeforeLast('/', ""); list() }
            repo != null -> { repo = null; entries = null; error = null; zipFile = null; selecting = false; picked = emptySet() }
            else -> return false
        }
        return true
    }

    fun downloadZip() {
        val current = repo ?: return
        val api = api() ?: return
        if (busy) return
        val target = File(context.filesDir, "repozips").apply { mkdirs() }.resolve(RepoRef.zipName(current.owner, current.repo, ref))
        stopZip.set(false)
        zipBytes = 0
        zipFile = null
        job = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    api.downloadZip(ref, target) { bytes ->
                        if (stopZip.get()) throw IOException("Download cancelled.")
                        zipBytes = bytes
                    }
                }
                zipFile = target.path
                message = "Downloaded ${target.name}."
            } catch (e: Exception) {
                fail(e)
            } finally {
                zipBytes = null
            }
        }
    }

    /** Downloads the shown branch as a zip for copying files out of it, then calls [onReady] with the file. */
    fun fetchSource(onReady: (File) -> Unit) {
        val current = repo ?: return
        val api = api() ?: return
        if (busy) return
        val target = File(context.cacheDir, "repocopy").apply { mkdirs() }.resolve(RepoRef.zipName(current.owner, current.repo, ref))
        stopZip.set(false)
        zipBytes = 0
        job = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    api.downloadZip(ref, target) { bytes ->
                        if (stopZip.get()) throw IOException("Download cancelled.")
                        zipBytes = bytes
                    }
                }
                zipBytes = null
                onReady(target)
            } catch (e: Exception) {
                zipBytes = null
                fail(e)
            }
        }
    }

    /** Makes the shown branch the repository's default branch on GitHub. */
    fun makeDefault() {
        val current = repo ?: return
        val key = token() ?: return
        val branch = ref
        scope.launch {
            try {
                withContext(Dispatchers.IO) { GitHubApi(key).setDefaultBranch(current.owner, current.repo, branch) }
                defaultBranch = branch
                message = "$branch is now the default branch."
                loadMine()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                message = ErrorText.describe(e, key) + " Changing the default branch needs Administration: read and write on the token."
            }
        }
    }

    fun cancelZip() { stopZip.set(true) }

    /** Clones the shown branch into a new folder inside [parent]. */
    fun clone(parent: String) {
        val current = repo ?: return
        val key = token()
        if (busy) return
        val folder = File(parent, current.repo)
        stopClone.set(false)
        cloneProgress = "Starting…"
        job = scope.launch {
            try {
                val branch = withContext(Dispatchers.IO) {
                    RepoManager(key).prepare(current.cloneUrl, ref, folder, CloneProgress(stopClone::get) { cloneProgress = it })
                }
                val own = mine.orEmpty().any { it.fullName.equals("${current.owner}/${current.repo}", ignoreCase = true) }
                cloned = ClonedRepo(current.repo, current.cloneUrl, branch, folder.path, own)
            } catch (e: Exception) {
                fail(e)
            } finally {
                cloneProgress = null
            }
        }
    }

    fun cancelClone() { stopClone.set(true) }
}
