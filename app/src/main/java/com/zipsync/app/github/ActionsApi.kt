package com.zipsync.app.github

import com.zipsync.app.build.ArtifactInfo
import com.zipsync.app.build.JobInfo
import com.zipsync.app.build.RunInfo
import java.io.File

/** The GitHub Actions calls the build watcher needs. */
interface ActionsSource {
    fun runs(sha: String): List<RunInfo>
    fun jobs(runId: Long): List<JobInfo>
    fun artifacts(runId: Long): List<ArtifactInfo>
    fun downloadLog(jobId: Long, target: File)
    fun downloadArtifact(artifactId: Long, target: File)

    /** Same, reporting the bytes received so far. The callback may throw to stop the download. */
    fun downloadArtifact(artifactId: Long, target: File, onBytes: (Long) -> Unit) = downloadArtifact(artifactId, target)

    fun rerunFailed(runId: Long) {}
}

class ActionsApi(token: String, owner: String, repo: String) : ActionsSource {
    private val http = GitHubHttp(token)
    private val base = "/repos/$owner/$repo/actions"

    override fun runs(sha: String) = ActionsParser.runs(http.get("$base/runs?head_sha=$sha&per_page=50").body)

    override fun jobs(runId: Long) = ActionsParser.jobs(http.get("$base/runs/$runId/jobs?per_page=100").body)

    override fun artifacts(runId: Long) =
        ActionsParser.artifacts(http.get("$base/runs/$runId/artifacts?per_page=100").body)

    override fun downloadLog(jobId: Long, target: File) =
        http.download("$base/jobs/$jobId/logs", target, 30L * 1024 * 1024)

    override fun downloadArtifact(artifactId: Long, target: File) = downloadArtifact(artifactId, target) {}

    override fun downloadArtifact(artifactId: Long, target: File, onBytes: (Long) -> Unit) =
        http.download("$base/artifacts/$artifactId/zip", target, 1024L * 1024 * 1024, onBytes)

    override fun rerunFailed(runId: Long) { http.post("$base/runs/$runId/rerun-failed-jobs") }
}
