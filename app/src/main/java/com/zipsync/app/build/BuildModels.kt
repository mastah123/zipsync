package com.zipsync.app.build

enum class BuildState { WAITING, RUNNING, DOWNLOADING, PASSED, FAILED, NO_RUN, STOPPED;
    val active: Boolean get() = this == WAITING || this == RUNNING || this == DOWNLOADING
}

data class RunInfo(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val attempt: Int,
    val url: String,
    /** When the run started and last changed, in epoch milliseconds. 0 when unknown. */
    val startedAtMs: Long = 0,
    val endedAtMs: Long = 0,
)

data class JobInfo(val id: Long, val name: String, val failed: Boolean, val failedStep: String?)

data class ArtifactInfo(val id: Long, val name: String, val size: Long, val expired: Boolean)

data class FailureInfo(val job: String, val step: String?, val errorLines: List<String>, val logPath: String?)

/** The build being followed for one project. [startedAt] tells attempts apart. */
data class BuildRecord(
    val projectId: String,
    val projectName: String,
    val owner: String,
    val repo: String,
    val sha: String,
    val startedAt: Long,
    val state: BuildState = BuildState.WAITING,
    val runs: List<RunInfo> = emptyList(),
    val failure: FailureInfo? = null,
    val apks: List<String> = emptyList(),
    val downloadPending: Boolean = false,
    val allowMetered: Boolean = false,
    val requiredAttempts: Map<String, Int> = emptyMap(),
    val note: String? = null,
    val prompted: Boolean = false,
    val deleteAsked: Boolean = false,
    val packageName: String? = null,
    val versionName: String? = null,
    val versionCode: Long = 0,
    /** What GitHub reports for the artifacts of the build, in bytes. 0 when not known yet. */
    val sizeBytes: Long = 0,
    /** Bytes received so far and in total while downloading. 0 when not downloading. */
    val downloadedBytes: Long = 0,
    val downloadTotal: Long = 0,
    /** True once ZipSync has re-run this build by itself, so it never does so twice. */
    val autoRetried: Boolean = false,
    /** How many times the failed jobs were re-run by themselves for this build. */
    val autoRetries: Int = 0,
    /** When ZipSync saw the build end, in epoch milliseconds. 0 while it is still going. */
    val finishedAt: Long = 0,
    /** True when the watch stopped because the connection failed, so it can resume when the network returns. */
    val networkStop: Boolean = false,
    /** True once the APK was handed to Android's installer. */
    val installRequested: Boolean = false,
    /** Set when this build replaced an earlier build that was never installed. */
    val replacedNote: String? = null,
) {
    fun sameWatch(other: BuildRecord) = sha == other.sha && startedAt == other.startedAt
}
