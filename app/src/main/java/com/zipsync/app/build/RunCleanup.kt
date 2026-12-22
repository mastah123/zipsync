package com.zipsync.app.build

/** A workflow run of the repository with the artifacts it still holds. */
data class RepoRun(
    val id: Long,
    val sha: String,
    val name: String,
    val status: String,
    val conclusion: String?,
    val createdMs: Long,
    val url: String,
    val artifacts: List<ArtifactInfo> = emptyList(),
) {
    val finished: Boolean get() = status == "completed"
    val passed: Boolean get() = finished && conclusion == "success"
    val artifactBytes: Long get() = artifacts.sumOf { it.size }
}

/** What to delete after a build. */
enum class CleanupMode(val id: String, val label: String) {
    OFF("off", "Off"),
    ARTIFACTS("artifacts", "Old artifacts"),
    RUNS("runs", "Old runs too");

    companion object {
        fun of(id: String?): CleanupMode = entries.firstOrNull { it.id == id } ?: OFF
    }
}

class CleanupResult(val runs: Int, val artifacts: Int, val freedBytes: Long, val error: String?)

/** Where the cleanup reads and deletes. */
interface RunsSource {
    fun runs(): List<RepoRun>
    fun deleteRun(id: Long)
    fun deleteArtifact(id: Long)
}

object RunCleanup {
    /**
     * The runs to clean up: finished runs older than the newest [keep] ones. Runs in [protectedIds] and runs still
     * going are never picked. Failed runs are only picked when [includeFailed] is set.
     */
    fun plan(runs: List<RepoRun>, keep: Int, protectedIds: Set<Long>, includeFailed: Boolean): List<RepoRun> {
        val counted = runs.filter { it.finished && (includeFailed || it.passed) }.sortedByDescending { it.createdMs }
        val kept = counted.take(keep.coerceAtLeast(1)).map { it.id }.toSet()
        return counted.filter { it.id !in kept && it.id !in protectedIds }
    }

    /** Applies [mode] to [targets]. Carries on after a failed delete and reports the first error. */
    fun apply(source: RunsSource, targets: List<RepoRun>, mode: CleanupMode, describe: (Exception) -> String): CleanupResult {
        var runs = 0
        var artifacts = 0
        var freed = 0L
        var error: String? = null
        targets.forEach { run ->
            try {
                when (mode) {
                    CleanupMode.RUNS -> {
                        source.deleteRun(run.id)
                        runs++
                        artifacts += run.artifacts.size
                        freed += run.artifactBytes
                    }
                    CleanupMode.ARTIFACTS -> run.artifacts.forEach {
                        source.deleteArtifact(it.id)
                        artifacts++
                        freed += it.size
                    }
                    CleanupMode.OFF -> Unit
                }
            } catch (e: Exception) {
                if (error == null) error = describe(e)
            }
        }
        return CleanupResult(runs, artifacts, freed, error)
    }

    /** Runs that still hold artifacts, for the artifacts-only mode. */
    fun withArtifacts(runs: List<RepoRun>) = runs.filter { it.artifacts.isNotEmpty() }
}
