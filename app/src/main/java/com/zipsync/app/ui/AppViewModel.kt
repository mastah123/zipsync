package com.zipsync.app.ui

import com.zipsync.app.net.NetworkMonitor
import androidx.compose.runtime.mutableIntStateOf
import com.zipsync.app.git.GitIdentity
import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zipsync.app.build.BuildHub
import com.zipsync.app.data.AppStore
import com.zipsync.app.data.ProjectLibrary
import com.zipsync.app.data.TokenVault
import com.zipsync.app.data.HistoryStore
import com.zipsync.app.model.CommitMode
import com.zipsync.app.model.ProjectSort
import com.zipsync.app.model.ThemeMode
import com.zipsync.app.share.IncomingZip
import com.zipsync.app.share.Feedback
import com.zipsync.app.share.ShareTargets
import com.zipsync.app.ui.importzip.ImportController
import com.zipsync.app.ui.importzip.ImportStage
import com.zipsync.app.ui.importzip.IncomingController
import com.zipsync.app.storage.FileAccess
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Setup : Screen
    data object Home : Screen
    data object Settings : Screen
    data object GitHub : Screen
    data object PickProject : Screen
    data class Form(val projectId: String?) : Screen
    data class Diff(val projectId: String, val path: String) : Screen
    data class Log(val projectId: String) : Screen
    data class Commit(val projectId: String, val commitId: String) : Screen
    data class Builds(val projectId: String) : Screen
    data class Runs(val projectId: String) : Screen
    data class Releases(val projectId: String) : Screen
    data object Storage : Screen
    data class SettingsPage(val page: com.zipsync.app.ui.settings.SettingsPage) : Screen
    data object Projects : Screen
}

enum class SheetKind { DETAILS, BUILD, IMPORT }

data class OpenSheet(val projectId: String, val kind: SheetKind)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val store = AppStore(application)
    private val vault = TokenVault(application)

    var library by mutableStateOf(store.loadLibrary())
        private set
    var screen by mutableStateOf<Screen>(if (store.setupDone) Screen.Home else Screen.Setup)
        private set
    var openSheet by mutableStateOf<OpenSheet?>(null)
        private set
    var fileAccess by mutableStateOf(FileAccess.isGranted())
        private set
    var notifications by mutableStateOf(notificationsAllowed())
        private set
    var installApps by mutableStateOf(installAllowed())
        private set
    var projectSort by mutableStateOf(store.projectSort)
        private set
    private val openedAt = mutableStateMapOf<String, Long>().apply { putAll(store.openedAt) }
    val sortedProjects: List<com.zipsync.app.model.Project> get() = projectSort.apply(library.projects, openedAt)
    var themeMode by mutableStateOf(store.themeMode)
        private set
    var cleanupMode by mutableStateOf(com.zipsync.app.build.CleanupMode.of(store.cleanupMode))
        private set
    var cleanupKeep by mutableStateOf(store.cleanupKeep)
        private set
    var cleanCaches by mutableStateOf(store.cleanCaches)
        private set
    var storageWarnMb by mutableStateOf(store.storageWarnMb)
        private set
    var confirmAlert by mutableStateOf(store.confirmAlert)
        private set
    var autoRecheck by mutableStateOf(store.autoRecheck)
        private set
    /** Goes up each time the connection returns, so open screens can read their data again. */
    var networkTick by mutableIntStateOf(0)
        private set
    var feedback by mutableStateOf(store.feedback)
        private set
    var firstImportDone by mutableStateOf(store.firstImportDone)
        private set
    var checklistHidden by mutableStateOf(store.checklistHidden)
        private set
    var keepBuilds by mutableStateOf(store.keepBuilds)
        private set
    var artifactMode by mutableStateOf(com.zipsync.app.build.ArtifactMode.of(store.artifactMode))
        private set
    var autoRerun by mutableStateOf(store.autoRerun)
        private set
    var downloadOnMobile by mutableStateOf(store.downloadOnMobile)
        private set

    val github = com.zipsync.app.ui.github.GitHubController(application, viewModelScope, { vault.load() }, { owner, repo ->
        library.projects.firstOrNull { it.repoUrl.contains("$owner/$repo", ignoreCase = true) }?.branch
    })
    val storage = com.zipsync.app.ui.storage.StorageController(viewModelScope) { vault.load() }
    val releases = com.zipsync.app.ui.release.ReleasesController(viewModelScope, { vault.load() }, { library.find(it) })
    val runs = com.zipsync.app.ui.build.RunsController(viewModelScope, { vault.load() }, { library.find(it) })
    val builds = BuildController(application, viewModelScope) { vault.load() }
    val tokens = TokenController(vault, viewModelScope, store)
    val form = FormController(
        scope = viewModelScope,
        token = { vault.load() },
        library = { library },
        onSaved = { project ->
            imports.dismiss(project.id)
            history.forget(project.id)
            if (library.find(project.id)?.repoUrl.let { it != null && it != project.repoUrl }) {
                BuildHub.remove(project.id)
            }
            update(library.save(project))
            finishSetup()
        },
    )
    val release = ReleaseController(
        viewModelScope,
        { vault.load() },
        { project -> update(library.save(project.copy(settings = project.settings.copy(askRelease = false)))) },
    )

    val imports = ImportController(
        application, viewModelScope, { vault.load() }, { library.find(it) },
        { project, sha ->
            builds.watch(project, sha)
            if (!firstImportDone) {
                store.firstImportDone = true
                firstImportDone = true
            }
            pushed()
            release.offer(project, sha)
        },
        { store.identity },
        { library.projects },
    )
    val incoming = IncomingController(application, viewModelScope)
    val history = HistoryController(
        viewModelScope, { vault.load() }, { library.find(it) }, builds::check,
        { id -> imports.session(id)?.let { it.stage !is ImportStage.Done } == true },
        { store.identity },
        HistoryStore(application),
        { project, sha ->
            pushed()
            release.offer(project, sha)
        },
        { project -> update(library.save(project)) },
    )
    val lock = LockController(store)
    val backup = BackupController(application, viewModelScope, { library }, { downloadOnMobile }) { merged, mobile ->
        update(merged)
        allowMobileDownloads(mobile)
    }

    private val stopListening = NetworkMonitor.listen(application) { viewModelScope.launch { recheck() } }

    override fun onCleared() = stopListening()

    private fun recheck() {
        if (!autoRecheck) return
        networkTick++
        imports.retryAfterNetwork()
        history.retryPending()
        library.openProjects.forEach { history.refresh(it.id, silent = true) }
    }

    /** Reloads the history of every opened project. Used by pull to refresh on Projects. */
    fun refreshProjects() {
        library.openProjects.forEach { history.refresh(it.id) }
    }

    val refreshingProjects: Boolean get() = library.openProjects.any { history.isRefreshing(it.id) }

    private fun pushed() {
        if (feedback) Feedback.pushed(getApplication())
    }

    fun chooseFeedback(on: Boolean) {
        store.feedback = on
        feedback = on
        if (on) Feedback.pushed(getApplication())
    }

    fun hideChecklist() {
        store.checklistHidden = true
        checklistHidden = true
    }

    fun chooseAutoRecheck(on: Boolean) {
        store.autoRecheck = on
        autoRecheck = on
    }

    init {
        ShareTargets.publish(application, library)
        // People who already use ZipSync have done the first import.
        if (!store.firstImportDone && store.setupDone && library.projects.isNotEmpty()) {
            store.firstImportDone = true
            firstImportDone = true
        }
        if (vault.hasToken() && (!store.hasIdentity || !store.tokenExpiryKnown)) checkSavedToken()
    }

    fun receive(uri: Uri, projectId: String?) {
        val target = projectId?.let { library.find(it) }
        screen = if (target == null) Screen.PickProject else Screen.Home
        incoming.receive(uri) { zip ->
            if (target != null) {
                importInto(target.id, zip, null)
                // The project is still busy with an earlier zip, so let the user choose.
                if (incoming.pending != null) screen = Screen.PickProject
            }
        }
        if (target != null) update(library.open(target.id))
    }

    fun openProject(id: String) {
        if (library.find(id) == null) return
        update(library.open(id))
        screen = Screen.Home
    }

    /** Moves a zip that looks wrong for its project to the project it seems to belong to. */
    fun moveImport(session: com.zipsync.app.ui.importzip.ImportSession, otherId: String) {
        val other = library.find(otherId) ?: return
        if (imports.moveTo(session, other)) openProject(other.id)
    }

    /** Adds a repository cloned from the GitHub tab as a project. */
    fun addClonedProject(cloned: com.zipsync.app.ui.github.ClonedRepo) {
        github.dismissCloned()
        if (library.projects.any { it.folder == cloned.folder }) {
            github.consumeMessage()
            openProject(library.projects.first { it.folder == cloned.folder }.id)
            return
        }
        val project = com.zipsync.app.model.Project(java.util.UUID.randomUUID().toString(), cloned.name, cloned.cloneUrl, cloned.branch, cloned.folder)
        update(library.save(project))
        screen = Screen.Home
    }

    /** Copies the files chosen in the GitHub tab into a project, then opens the normal review. Always Manual. */
    fun copyFilesInto(projectId: String) {
        val project = library.find(projectId) ?: return
        val picked = github.picked
        if (picked.isEmpty()) return
        val name = github.repo?.repo ?: "repo"
        github.fetchSource { source ->
            viewModelScope.launch {
                try {
                    val target = java.io.File(getApplication<Application>().cacheDir, "incoming/${java.util.UUID.randomUUID()}.zip")
                    val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.zipsync.app.zip.RepoCopy.merge(java.io.File(project.folder), source, picked, target)
                    }
                    source.delete()
                    if (result.copied == 0) {
                        target.delete()
                        github.say("None of the chosen files were found.")
                        return@launch
                    }
                    github.toggleSelecting()
                    importInto(projectId, IncomingZip(target, "$name files.zip", Uri.fromFile(target)), CommitMode.MANUAL)
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    github.say(e.message ?: "Couldn't copy the files.")
                }
            }
        }
    }

    fun importInto(projectId: String, zip: IncomingZip, mode: CommitMode?, dryRun: Boolean = false) {
        val project = library.find(projectId) ?: return
        if (!imports.start(project, zip, mode ?: project.settings.commitMode, dryRun)) return
        incoming.taken(zip)
        update(library.open(projectId))
        screen = Screen.Home
    }

    fun pickLink(projectId: String, link: String, mode: CommitMode?, dryRun: Boolean = false) {
        incoming.receiveLink(link) { importInto(projectId, it, mode, dryRun) }
    }

    fun pickZip(projectId: String, uri: Uri, mode: CommitMode?, dryRun: Boolean = false) {
        incoming.receive(uri) { importInto(projectId, it, mode, dryRun) }
    }

    fun removeProject(id: String) {
        history.forget(id)
        imports.dismiss(id)
        BuildHub.remove(id)
        com.zipsync.app.data.BuildLogStore(getApplication()).delete(id)
        update(library.remove(id))
    }

    fun showSheet(projectId: String, kind: SheetKind) {
        openSheet = OpenSheet(projectId, kind)
    }

    fun closeSheet() {
        openSheet = null
    }

    fun loadToken(): String? = vault.load()

    fun refreshPermissions() {
        fileAccess = FileAccess.isGranted()
        notifications = notificationsAllowed()
        installApps = installAllowed()
    }

    private fun installAllowed() = getApplication<Application>().packageManager.canRequestPackageInstalls()

    fun chooseArtifactMode(mode: com.zipsync.app.build.ArtifactMode) {
        store.artifactMode = mode.id
        artifactMode = mode
    }

    fun chooseCleanupMode(mode: com.zipsync.app.build.CleanupMode) {
        store.cleanupMode = mode.id
        cleanupMode = mode
    }

    fun chooseCleanCaches(on: Boolean) {
        store.cleanCaches = on
        cleanCaches = on
    }

    fun chooseStorageWarn(mb: Int) {
        store.storageWarnMb = mb
        storageWarnMb = store.storageWarnMb
    }

    fun chooseCleanupKeep(count: Int) {
        store.cleanupKeep = count
        cleanupKeep = store.cleanupKeep
    }

    fun chooseConfirmAlert(on: Boolean) {
        store.confirmAlert = on
        confirmAlert = on
    }

    /** Saves Auto or Manual commit for the project, so it stays until you pick the other one. */
    fun chooseCommitMode(projectId: String, mode: com.zipsync.app.model.CommitMode) {
        val project = library.find(projectId) ?: return
        if (project.settings.commitMode == mode) return
        update(library.save(project.copy(settings = project.settings.copy(commitMode = mode))))
    }

    fun chooseKeepBuilds(count: Int) {
        store.keepBuilds = count
        keepBuilds = store.keepBuilds
    }

    fun chooseAutoRerun(on: Boolean) {
        store.autoRerun = on
        autoRerun = on
    }

    fun chooseSort(sort: ProjectSort) {
        store.projectSort = sort
        projectSort = sort
    }

    fun chooseTheme(mode: ThemeMode) {
        store.themeMode = mode
        themeMode = mode
    }

    fun allowMobileDownloads(allowed: Boolean) {
        store.downloadOnMobile = allowed
        downloadOnMobile = allowed
    }

    private fun notificationsAllowed() =
        NotificationManagerCompat.from(getApplication<Application>()).areNotificationsEnabled()

    fun update(next: ProjectLibrary) {
        next.activeId?.takeIf { it != library.activeId }?.let {
            openedAt[it] = System.currentTimeMillis()
            store.openedAt = openedAt.toMap()
        }
        library = next
        store.saveLibrary(next)
        ShareTargets.publish(getApplication(), next)
    }

    fun show(next: Screen) {
        if (next is Screen.Form) form.start(next.projectId)
        screen = next
    }

    fun finishSetup() {
        store.setupDone = true
        screen = if (incoming.pending != null) Screen.PickProject else Screen.Home
    }

    fun back() {
        if (form.busy) return
        screen = when {
            screen is Screen.SettingsPage || screen == Screen.Storage -> Screen.Settings
            screen is Screen.Log || screen is Screen.Commit || screen is Screen.Builds || screen is Screen.Runs || screen is Screen.Releases -> Screen.Home
            (screen is Screen.Form || screen == Screen.Settings) && incoming.pending != null -> Screen.PickProject
            store.setupDone -> {
                if (screen == Screen.PickProject) incoming.discard()
                Screen.Home
            }
            else -> {
                if (screen == Screen.PickProject) incoming.discard()
                Screen.Setup
            }
        }
    }

    fun checkSavedToken() {
        viewModelScope.launch { tokens.check() }
    }
}
