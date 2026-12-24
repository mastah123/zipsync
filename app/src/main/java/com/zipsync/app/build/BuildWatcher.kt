package com.zipsync.app.build

import com.zipsync.app.github.NetworkErrors
import com.zipsync.app.model.ByteSize
import com.zipsync.app.github.ActionsSource
import com.zipsync.app.github.GitHubError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException

private class DownloadCancelled : IOException("Download cancelled.")

/** Follows one commit's workflow runs, then collects either the error log or the artifacts. */
class BuildWatcher(
    private val api: ActionsSource,
    private val filesDir: File,
    private val canDownload: (BuildRecord) -> Boolean,
    private val publish: (BuildRecord) -> Unit,
    private val pause: suspend (Long) -> Unit = { delay(it) },
    private val now: () -> Long = System::currentTimeMillis,
    private val autoRerun: () -> Boolean = { false },
    private val keepBuilds: () -> Int = { ApkHistory.KEEP },
    /** The file types to keep from an artifact: "apk" for Android, "exe" and "msi" for Windows. */
    private val extensions: List<String> = listOf("apk"),
    private val artifactMode: () -> ArtifactMode = { ArtifactMode.SIGNED },
    /** True when the person asked to stop the download in progress. */
    private val cancelled: () -> Boolean = { false },
) {
    suspend fun watch(start: BuildRecord): BuildRecord {
        var record = start
        val began = now()
        var failures = 0
        var settled = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            try {
                val runs = api.runs(record.sha)
                val state = BuildEvaluator.state(runs, record.requiredAttempts)
                failures = 0
                val finished = state == BuildState.PASSED || state == BuildState.FAILED
                // Look twice before finishing, in case another workflow is still being created.
                settled = if (finished) settled + 1 else 0
                if (settled >= 2) {
                    record = record.copy(runs = runs, note = null)
                    if (state != BuildState.FAILED) return collect(record)
                    val failure = failureOf(record)
                    val retry = autoRetry(record, failure)
                    if (retry == null) return finish(record.copy(state = BuildState.FAILED, failure = failure, apks = emptyList()))
                    record = retry
                    publish(record)
                    settled = 0
                    pause(INTERVAL)
                    continue
                }
                record = record.copy(state = if (finished) BuildState.RUNNING else state, runs = runs, note = null)
                publish(record)
                if (runs.isEmpty() && now() - began > NO_RUN_AFTER) {
                    return finish(
                        record.copy(
                            state = BuildState.NO_RUN,
                            note = "No workflow started for this commit. Check the workflow's branch and path filters.",
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val permanent = e is GitHubError && e.code in listOf(401, 404)
                if (permanent || ++failures >= MAX_FAILURES) return stop(record, e)
                record = record.copy(note = "Connection problem, retrying…")
                publish(record)
            }
            if (now() - began > GIVE_UP_AFTER) return stop(record, IOException("Stopped watching after 60 minutes."))
            pause(INTERVAL)
        }
    }

    private fun failureOf(record: BuildRecord): FailureInfo = try {
        readFailure(record)
    } catch (e: Exception) {
        FailureInfo("unknown", null, listOf("Couldn't read the log: ${e.message}"), null)
    }

    /** Re-runs the failed jobs, up to [MAX_RETRIES] times, when the failure looks like a network hiccup or a rate limit. Null means: do not retry. */
    private fun autoRetry(record: BuildRecord, failure: FailureInfo): BuildRecord? {
        if (record.autoRetries >= MAX_RETRIES || !autoRerun() || !TransientFailure.isTransient(failure)) return null
        val failed = record.runs.filter(BuildEvaluator::failed)
        return try {
            failed.forEach { api.rerunFailed(it.id) }
            record.copy(
                state = BuildState.RUNNING,
                autoRetried = true,
                autoRetries = record.autoRetries + 1,
                failure = null,
                requiredAttempts = failed.associate { it.id.toString() to it.attempt + 1 },
                note = "The failure looked like a network problem or a rate limit, so the build was re-run (${record.autoRetries + 1} of $MAX_RETRIES).",
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun readFailure(record: BuildRecord): FailureInfo {
        val run = record.runs.first(BuildEvaluator::failed)
        val job = api.jobs(run.id).firstOrNull { it.failed }
            ?: return FailureInfo(run.name, null, listOf("The run ended as \"${run.conclusion}\" without a failed job."), null)
        val log = File(filesDir, "logs/${record.projectId}.txt")
        log.parentFile?.mkdirs()
        api.downloadLog(job.id, log)
        val lines = log.useLines { LogParser.errorLines(it) }
        return FailureInfo("${run.name} / ${job.name}", job.failedStep, lines, log.path)
    }

    private fun collect(record: BuildRecord): BuildRecord {
        return try {
            val all = record.runs.flatMap { api.artifacts(it.id) }.filterNot { it.expired }
            val selection = artifactMode().select(all)
            val artifacts = selection.artifacts
            val record = record.copy(sizeBytes = artifacts.sumOf { it.size })
            when {
                artifacts.isEmpty() -> finish(record.copy(state = BuildState.PASSED, note = "The build has no artifacts."))
                !canDownload(record) -> finish(
                    record.copy(
                        state = BuildState.PASSED,
                        downloadPending = true,
                        note = "Waiting for Wi-Fi (${ByteSize.format(artifacts.sumOf { it.size })}).",
                    ),
                )
                else -> download(record, artifacts, selection.note)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            stop(record, e)
        }
    }

    private fun download(record: BuildRecord, artifacts: List<ArtifactInfo>, selectionNote: String?): BuildRecord {
        val total = artifacts.sumOf { it.size }
        publish(record.copy(state = BuildState.DOWNLOADING, downloadPending = false, downloadedBytes = 0, downloadTotal = total))
        val home = File(filesDir, "artifacts/${record.projectId}")
        val target = File(home, "${record.sha.take(7)}-${record.startedAt}")
        target.deleteRecursively()
        target.mkdirs()
        var done = 0L
        var lastShown = 0L
        val apks = try {
            artifacts.flatMap { artifact ->
                val base = done
                val zip = File(target, "${artifact.id}.zip")
                api.downloadArtifact(artifact.id, zip) { bytes ->
                    if (cancelled()) throw DownloadCancelled()
                    done = base + bytes
                    val time = now()
                    if (time - lastShown >= PROGRESS_EVERY) {
                        lastShown = time
                        publish(record.copy(state = BuildState.DOWNLOADING, downloadedBytes = done, downloadTotal = total))
                    }
                }
                done = base + artifact.size
                val folder = if (ArtifactMode.isDebug(artifact.name)) "${artifact.id}-debug" else artifact.id.toString()
                ArtifactUnpacker.unpack(zip, File(target, folder), extensions).also { zip.delete() }
            }
        } catch (e: DownloadCancelled) {
            target.deleteRecursively()
            return finish(record.copy(state = BuildState.PASSED, downloadPending = true, downloadedBytes = 0, downloadTotal = 0, note = "Download cancelled."))
        } catch (e: Exception) {
            target.deleteRecursively()
            throw e
        }
        ApkHistory.prune(home, keepBuilds())
        return finish(
            record.copy(
                state = BuildState.PASSED,
                downloadPending = false,
                apks = apks.map { it.path },
                sizeBytes = apks.sumOf { it.length() }.takeIf { it > 0 } ?: record.sizeBytes,
                downloadedBytes = 0,
                downloadTotal = 0,
                note = if (apks.isEmpty()) "The artifacts contain no ${extensions.joinToString("/") { ".$it" }} file." else selectionNote,
                prompted = false,
            ),
        )
    }

    private fun stop(record: BuildRecord, error: Exception) =
        finish(
            record.copy(
                state = BuildState.STOPPED,
                networkStop = NetworkErrors.isConnection(error),
                note = error.message ?: error.javaClass.simpleName,
            ),
        )

    private fun finish(record: BuildRecord) = record.copy(finishedAt = now()).also(publish)

    private companion object {
        const val INTERVAL = 10_000L
        const val NO_RUN_AFTER = 180_000L
        const val GIVE_UP_AFTER = 3_600_000L
        const val MAX_FAILURES = 12
        const val PROGRESS_EVERY = 400L
        const val MAX_RETRIES = 2
    }
}
