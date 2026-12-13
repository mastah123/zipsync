package com.zipsync.app.ui

import com.zipsync.app.github.NetworkErrors
import com.zipsync.app.git.GitIdentity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zipsync.app.data.HistoryStore
import com.zipsync.app.git.CommitEntry
import com.zipsync.app.git.ErrorText
import com.zipsync.app.git.HistoryReader
import com.zipsync.app.git.Publisher
import com.zipsync.app.git.Branches
import com.zipsync.app.git.Reverter
import com.zipsync.app.git.SyncState
import com.zipsync.app.git.Syncer
import com.zipsync.app.model.Project
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class HistoryController(
    private val scope: CoroutineScope,
    private val token: () -> String?,
    private val project: (String) -> Project?,
    private val watch: (Project, String) -> Unit,
    private val importActive: (String) -> Boolean,
    private val identity: () -> GitIdentity,
    private val store: HistoryStore,
    private val onPushed: (Project, String) -> Unit = { _, _ -> },
    private val onBranch: (Project) -> Unit = {},
) {
    private val cache = mutableStateMapOf<String, List<CommitEntry>>()

    /** The last list read for this project, or null before the first load. */
    fun entries(projectId: String): List<CommitEntry>? = cache[projectId]

    private val refreshingIds = mutableStateOf<Set<String>>(emptySet())
    private val started = HashSet<String>()
    private val pendingPush = LinkedHashSet<String>()

    /** True while this project's list is being read again. The old list stays visible. */
    fun isRefreshing(projectId: String) = projectId in refreshingIds.value
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var step by mutableStateOf("")
        private set

    /** GitHub's branches for the project whose menu was opened last; null while loading. */
    var branches by mutableStateOf<List<String>?>(null)
        private set

    fun loadBranches(target: Project) {
        branches = null
        scope.launch {
            try {
                branches = io { Branches(token()).list(File(target.folder), target.repoUrl) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                branches = listOf(target.branch)
                message = ErrorText.describe(e, token())
            }
        }
    }

    /** Moves the clone to another branch and shows that branch's history. */
    fun switchBranch(target: Project, branch: String) = act {
        if (branch == target.branch) return@act
        if (importActive(target.id)) {
            message = "Finish or cancel the current import first."
            return@act
        }
        step = "Switching to $branch…"
        io { Branches(token()).switch(File(target.folder), target.repoUrl, branch) }
        val updated = target.copy(branch = branch)
        onBranch(updated)
        setEntries(target.id, read(updated))
        message = "Switched to $branch."
    }

    fun clearMessage() {
        message = null
    }

    /**
     * Shows the list saved on the phone straight away, then reads the commits quietly once per app start.
     * Safe to call again; it does nothing after the first time.
     */
    fun ensure(projectId: String) {
        if (cache[projectId] == null) store.load(projectId)?.let { cache[projectId] = it }
        if (started.add(projectId)) refresh(projectId, silent = true)
    }

    /** Reads the commits again without clearing the list that is showing. */
    fun refresh(projectId: String, silent: Boolean = false) {
        if (isRefreshing(projectId)) return
        val target = project(projectId) ?: return
        refreshingIds.value = refreshingIds.value + projectId
        scope.launch {
            try {
                setEntries(projectId, read(target))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                started.remove(projectId)
                if (!silent) message = ErrorText.describe(e, token())
            } finally {
                refreshingIds.value = refreshingIds.value - projectId
            }
        }
    }

    fun forget(projectId: String) {
        cache.remove(projectId)
        started.remove(projectId)
        store.delete(projectId)
    }

    private fun setEntries(projectId: String, entries: List<CommitEntry>) {
        cache[projectId] = entries
        store.save(projectId, entries)
    }

    fun check(target: Project, sha: String) = watch(target, sha)

    fun push(target: Project) = act { pushAndWatch(target) }

    /** Pushes again the commits whose push failed only because the connection dropped. */
    fun retryPending() {
        val targets = pendingPush.mapNotNull(project)
        if (targets.isEmpty() || busy) return
        pendingPush.clear()
        act { targets.forEach { pushAndWatch(it) } }
    }

    /** Adds a commit that reverses the latest one, then pushes it. History is never rewritten. */
    fun undo(target: Project) = act {
        if (importActive(target.id)) {
            message = "Finish or cancel the current import first."
            return@act
        }
        val folder = File(target.folder)
        step = "Syncing with GitHub…"
        val state = io { Syncer(token()).sync(folder, target.repoUrl, target.branch) }
        if (state is SyncState.Uncommitted || (state is SyncState.Unpushed && state.diverged)) {
            message = "Resolve the folder first: it has uncommitted changes, or GitHub has newer commits."
            return@act
        }
        step = "Undoing…"
        io { Reverter.undoLatest(folder, identity()) }
        pushAndWatch(target)
    }

    private suspend fun pushAndWatch(target: Project) {
        step = "Pushing…"
        try {
            val sha = io { Publisher(token()).push(File(target.folder), target.repoUrl, target.branch) }
            watch(target, sha)
            onPushed(target, sha)
            message = "Pushed ${sha.take(7)}. Watching the build."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val network = NetworkErrors.isConnection(e)
            if (network) pendingPush += target.id
            message = "Saved on this phone but not pushed: ${ErrorText.describe(e, token())}" +
                if (network) " ZipSync will push again when the network returns." else ""
        }
        setEntries(target.id, read(target))
    }

    /** Fetches and fast-forwards the clone. Never merges; says plainly when it cannot pull. */
    suspend fun pullNow(projectId: String): String {
        val target = project(projectId) ?: return "Project not found."
        return try {
            val text = io {
                val folder = File(target.folder)
                val before = head(folder)
                when (val state = Syncer(token()).sync(folder, target.repoUrl, target.branch)) {
                    SyncState.Ready -> if (head(folder) == before) "Already up to date." else "Pulled the latest commits from GitHub."
                    is SyncState.Uncommitted -> "Not pulled: ${state.files.size} uncommitted file(s) in this clone."
                    is SyncState.Unpushed ->
                        if (state.diverged) "Not pulled: this phone and GitHub both have new commits."
                        else "Not pulled: this clone has commits that GitHub doesn't have. Push them first."
                }
            }
            refresh(projectId, silent = true)
            text
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ErrorText.describe(e, token())
        }
    }

    private fun head(folder: File): String? =
        com.zipsync.app.git.GitAccess.open(folder).use { it.repository.resolve("HEAD")?.name }

    private suspend fun read(target: Project) = io { HistoryReader.read(File(target.folder), target.branch) }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun act(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = ErrorText.describe(e, token())
            } finally {
                busy = false
            }
        }
    }
}
