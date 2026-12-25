package com.zipsync.app.ui

import com.zipsync.app.model.ProjectKind
import com.zipsync.app.build.SkippedBuild
import com.zipsync.app.build.ApkCleaner
import com.zipsync.app.install.ApkStatus
import com.zipsync.app.build.BuildReuse
import com.zipsync.app.build.ApkHistory
import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import com.zipsync.app.build.BuildEvaluator
import com.zipsync.app.build.BuildHub
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.build.BuildState
import com.zipsync.app.build.BuildWatchService
import com.zipsync.app.git.ErrorText
import com.zipsync.app.git.GitAccess
import com.zipsync.app.github.ActionsApi
import com.zipsync.app.model.Project
import com.zipsync.app.model.RepoUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** User actions on builds. */
class BuildController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val token: () -> String?,
) {
    val messages = mutableStateMapOf<String, String>()
    private val busy = mutableStateMapOf<String, Boolean>()

    fun consumeMessages(projectId: String) {
        messages.remove(projectId)
        infos.remove(projectId)
    }

    fun isBusy(projectId: String) = busy[projectId] == true

    val infos = mutableStateMapOf<String, String>()

    /** Starts following a commit's build from scratch. */
    fun watch(project: Project, sha: String) {
        val record = newRecord(project, sha) ?: return
        messages.remove(project.id)
        infos.remove(project.id)
        // A build that was downloaded but never installed is replaced by the newer one.
        val skipped = BuildHub.record(project.id)?.takeIf { SkippedBuild.skipped(it, sha) }
        if (skipped != null) scope.launch(Dispatchers.IO) { ApkCleaner.deleteFiles(skipped.apks) }
        BuildHub.put(if (skipped != null) record.copy(replacedNote = SkippedBuild.note(skipped)) else record)
        BuildWatchService.start(context, project.id)
    }

    /** Looks up a commit's build, without downloading again what is already on the phone. */
    fun check(project: Project, sha: String) {
        messages.remove(project.id)
        infos.remove(project.id)
        if (BuildReuse.reusable(BuildHub.record(project.id), sha) { File(it).isFile }) {
            infos[project.id] = "Build passed. APK already on this phone."
            return
        }
        val saved = BuildReuse.savedApks(ApkHistory.list(context.filesDir, project.id), sha)
        val passed = BuildHub.results.value[project.id]?.get(sha) == "passed"
        val record = newRecord(project, sha)
        if (record != null && saved.isNotEmpty() && passed) {
            BuildHub.put(record.copy(state = BuildState.PASSED, apks = saved, prompted = true))
            infos[project.id] = "Restored from this phone."
            return
        }
        watch(project, sha)
    }

    fun cancelDownload(projectId: String) = BuildHub.requestCancel(projectId)

    fun redownload(record: BuildRecord) =
        restart(record.copy(state = BuildState.WAITING, apks = emptyList(), downloadPending = false, note = null))

    private fun newRecord(project: Project, sha: String): BuildRecord? {
        val url = RepoUrl.parse(project.repoUrl) ?: return null
        return BuildRecord(project.id, project.name, url.owner, url.repo, sha, System.currentTimeMillis())
    }

    /** Follows whatever commit the clone currently points at. */
    fun checkLatest(project: Project) = act(project.id) {
        val sha = withContext(Dispatchers.IO) {
            GitAccess.open(File(project.folder)).use { it.repository.resolve("HEAD")?.name }
        }
        if (sha == null) messages[project.id] = "No commits yet." else check(project, sha)
    }

    fun resume(record: BuildRecord) =
        restart(record.copy(state = BuildState.WAITING, note = null))

    fun downloadNow(record: BuildRecord) =
        restart(record.copy(state = BuildState.WAITING, allowMetered = true, downloadPending = false, note = null))

    fun rerun(record: BuildRecord) = act(record.projectId) {
        val current = token() ?: run {
            messages[record.projectId] = "Add a token in Settings."
            return@act
        }
        val failed = record.runs.filter(BuildEvaluator::failed)
        withContext(Dispatchers.IO) {
            val api = ActionsApi(current, record.owner, record.repo)
            failed.forEach { api.rerunFailed(it.id) }
        }
        restart(
            record.copy(
                state = BuildState.WAITING,
                failure = null,
                note = null,
                requiredAttempts = failed.associate { it.id.toString() to it.attempt + 1 },
            ),
        )
    }

    /** Restarts watches that Android interrupted. */
    fun resumeInterrupted() {
        BuildHub.records.value.values.filter { it.state.active }
            .forEach { BuildWatchService.start(context, it.projectId) }
    }

    /** Remembers the version inside the downloaded APK, so it can still be shown after the APK is deleted. */
    fun captureVersion(record: BuildRecord) {
        if (record.packageName != null) return
        scope.launch { captureNow(record) }
    }

    private suspend fun captureNow(record: BuildRecord) {
        if (record.packageName != null) return
        val version = withContext(Dispatchers.IO) {
            // The build's own APK first, then a saved download of the same commit, in case the APK was deleted.
            val saved = ApkHistory.list(context.filesDir, record.projectId).filter { record.sha.startsWith(it.sha) }.map { it.path }
            (record.apks + saved).firstOrNull { ProjectKind.isApk(it) && File(it).isFile }?.let { ApkStatus.archive(context, it) }
        } ?: return
        BuildHub.change(record.projectId) {
            if (it.sha == record.sha) {
                it.copy(packageName = version.packageName, versionName = version.name, versionCode = version.code)
            } else {
                it
            }
        }
    }

    /** Deletes only the APK files of this build. The build result stays. */
    fun deleteApk(record: BuildRecord) = act(record.projectId) {
        captureNow(record)
        val result = withContext(Dispatchers.IO) { ApkCleaner.deleteFiles(record.apks) }
        BuildHub.change(record.projectId) { it.copy(apks = emptyList(), deleteAsked = true) }
        infos[record.projectId] = ApkCleaner.describe(result)
    }

    /** Deletes every downloaded APK of the project, including earlier builds. */
    fun clearDownloads(projectId: String) = act(projectId) {
        BuildHub.record(projectId)?.let { captureNow(it) }
        val result = withContext(Dispatchers.IO) { ApkCleaner.clearProject(context.filesDir, projectId) }
        BuildHub.change(projectId) { it.copy(apks = emptyList(), deleteAsked = true) }
        infos[projectId] = if (result.files == 0) "No downloads to clear." else ApkCleaner.describe(result)
    }

    fun keepApk(projectId: String) = BuildHub.change(projectId) { it.copy(deleteAsked = true) }

    private fun restart(record: BuildRecord) {
        messages.remove(record.projectId)
        infos.remove(record.projectId)
        BuildHub.put(record.copy(startedAt = System.currentTimeMillis(), deleteAsked = false))
        BuildWatchService.start(context, record.projectId)
    }

    private fun act(projectId: String, block: suspend () -> Unit) {
        if (isBusy(projectId)) return
        busy[projectId] = true
        messages.remove(projectId)
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                messages[projectId] = ErrorText.describe(e, token())
            } finally {
                busy[projectId] = false
            }
        }
    }
}
