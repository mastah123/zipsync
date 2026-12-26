package com.zipsync.app.build

import com.zipsync.app.data.AppStore
import com.zipsync.app.git.ErrorText
import com.zipsync.app.github.RunsApi
import com.zipsync.app.github.StorageApi
import com.zipsync.app.install.ApkStatus
import com.zipsync.app.install.AutoInstaller
import com.zipsync.app.model.ByteSize
import com.zipsync.app.model.ProjectKind
import java.io.File
import com.zipsync.app.data.BuildLogStore
import com.zipsync.app.share.Feedback
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.zipsync.app.data.TokenVault
import com.zipsync.app.github.ActionsApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Keeps watching builds while the app is in the background. */
class BuildWatchService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val jobs = mutableMapOf<String, Pair<BuildRecord, Job>>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this, BuildNotifications.WATCH_ID,
            BuildNotifications.watching(this, jobs.size.coerceAtLeast(1)),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        intent?.getStringExtra(EXTRA_PROJECT)?.let(::watch)
        stopWhenIdle()
        return START_NOT_STICKY
    }

    private fun watch(projectId: String) {
        val record = BuildHub.record(projectId) ?: return
        if (!record.state.active) return
        BuildHub.clearCancel(projectId)
        val running = jobs[projectId]
        if (running != null && running.first.sameWatch(record) && running.second.isActive) return
        running?.second?.cancel()

        val token = TokenVault(this).load()
        if (token == null) {
            BuildHub.update(record.copy(state = BuildState.STOPPED, note = "Add a token in Settings."))
            return
        }
        val watcher = BuildWatcher(
            api = ActionsApi(token, record.owner, record.repo),
            filesDir = filesDir,
            canDownload = { NetworkPolicy.canDownload(this, it) },
            publish = { updated -> BuildHub.update(withoutPrompt(updated)); refresh(updated) },
            autoRerun = { AppStore(this).autoRerun },
            keepBuilds = { AppStore(this).keepBuilds },
            extensions = AppStore(this).loadLibrary().find(record.projectId)
                ?.let { ProjectKind.resolve(it.settings.kind, File(it.folder)).extensions } ?: listOf("apk"),
            artifactMode = { ArtifactMode.of(AppStore(this).artifactMode) },
            cancelled = { BuildHub.cancelRequested(projectId) },
        )
        val job = scope.launch(Dispatchers.IO) {
            val result = watcher.watch(record)
            if (BuildHub.record(projectId)?.sameWatch(result) == true) {
                val store = AppStore(this@BuildWatchService)
                BuildLogStore(this@BuildWatchService).record(result)
                val project = store.loadLibrary().find(projectId)
                val muted = project?.muted == true
                if (!muted) BuildNotifications.result(this@BuildWatchService, result)
                // Installs after the result notification, which it then replaces with its own progress.
                val apk = result.apks.firstOrNull { ProjectKind.isApk(it) }
                if (apk != null) rememberVersion(result, apk)
                if (project?.settings?.autoUpdate == true && result.state == BuildState.PASSED && apk != null) {
                    AutoInstaller.start(this@BuildWatchService, result, apk)
                }
                if (result.state == BuildState.PASSED) cleanUp(result, store)
                if (!muted && store.feedback) {
                    Feedback.buildFinished(this@BuildWatchService, result.state != BuildState.FAILED)
                }
            }
        }
        jobs[projectId] = record to job
        job.invokeOnCompletion {
            scope.launch {
                if (jobs[projectId]?.second == job) jobs.remove(projectId)
                stopWhenIdle()
            }
        }
    }

    /** Saves the version inside the APK now, because an automatic update deletes the file before anyone opens Details. */
    private fun rememberVersion(result: BuildRecord, apk: String) {
        val version = ApkStatus.archive(this, apk) ?: return
        BuildHub.change(result.projectId) {
            if (it.sha == result.sha && it.packageName == null) {
                it.copy(packageName = version.packageName, versionName = version.name, versionCode = version.code)
            } else {
                it
            }
        }
    }

    /** Deletes older runs or artifacts, and the Actions caches if asked, once a build has passed and been downloaded. */
    private fun cleanUp(result: BuildRecord, store: AppStore) {
        val mode = CleanupMode.of(store.cleanupMode)
        val token = TokenVault(this).load()
        if ((mode == CleanupMode.OFF && !store.cleanCaches) || token == null) return
        try {
            var freed = 0L
            var builds = 0
            var error: String? = null
            if (mode != CleanupMode.OFF) {
                val api = RunsApi(token, result.owner, result.repo)
                val targets = RunCleanup.plan(api.runs(), store.cleanupKeep, result.runs.map { it.id }.toSet(), includeFailed = false)
                    .let { if (mode == CleanupMode.ARTIFACTS) RunCleanup.withArtifacts(it) else it }
                if (targets.isNotEmpty()) {
                    val done = RunCleanup.apply(api, targets, mode) { ErrorText.describe(it, token) }
                    freed += done.freedBytes
                    builds = targets.size
                    error = done.error
                }
            }
            var caches = 0
            if (store.cleanCaches) {
                val storage = StorageApi(token, "${result.owner}/${result.repo}")
                storage.caches().forEach { cache ->
                    runCatching { storage.deleteCache(cache.id) }.onSuccess { caches++; freed += cache.size }
                }
            }
            if (builds == 0 && caches == 0 && error == null) return
            val text = when {
                error != null -> "Cleanup problem. $error"
                else -> "Freed ${ByteSize.format(freed)} on GitHub (${listOfNotNull(
                    "$builds old builds".takeIf { builds > 0 },
                    "$caches caches".takeIf { caches > 0 },
                ).joinToString(", ")})."
            }
            if (error != null) BuildNotifications.stage(this, result.projectId, result.projectName, text, ongoing = false, always = true)
            BuildHub.change(result.projectId) { it.copy(note = it.note ?: text) }
        } catch (e: Exception) {
            BuildNotifications.stage(this, result.projectId, result.projectName, "Cleanup problem. ${ErrorText.describe(e, token)}", ongoing = false, always = true)
        }
    }

    /** A build that updates the app by itself must not open the "Ready to install" pop-up first. */
    private fun withoutPrompt(record: BuildRecord): BuildRecord {
        val auto = record.state == BuildState.PASSED && record.apks.any { ProjectKind.isApk(it) } &&
            AppStore(this).loadLibrary().find(record.projectId)?.settings?.autoUpdate == true
        return if (auto) record.copy(prompted = true, deleteAsked = true) else record
    }

    /** Shows download progress in the ongoing notification, and puts the plain text back afterwards. */
    private fun refresh(record: BuildRecord) {
        if (jobs.isEmpty()) return
        val downloading = record.takeIf { it.state == BuildState.DOWNLOADING && it.downloadTotal > 0 }
        getSystemService(NotificationManager::class.java)
            .notify(BuildNotifications.WATCH_ID, BuildNotifications.watching(this, jobs.size, downloading))
    }

    private fun stopWhenIdle() {
        if (jobs.isEmpty()) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        } else {
            getSystemService(NotificationManager::class.java)
                .notify(BuildNotifications.WATCH_ID, BuildNotifications.watching(this, jobs.size))
        }
    }

    /** Android limits how long this kind of service may run. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        jobs.keys.mapNotNull(BuildHub::record).forEach {
            BuildHub.update(it.copy(state = BuildState.STOPPED, note = "Android stopped background watching."))
        }
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_PROJECT = "project"

        /** Android may refuse while the app is in the background; the watch then resumes on next open. */
        fun start(context: Context, projectId: String) {
            val intent = Intent(context, BuildWatchService::class.java).putExtra(EXTRA_PROJECT, projectId)
            runCatching { context.startForegroundService(intent) }
        }
    }
}
