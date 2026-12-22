package com.zipsync.app.github

import com.zipsync.app.build.RepoRun
import com.zipsync.app.build.RunsSource

/** Lists and deletes the workflow runs and artifacts of one repository. Needs Actions read and write access. */
class RunsApi(token: String, owner: String, repo: String) : RunsSource {
    private val http = GitHubHttp(token)
    private val base = "/repos/$owner/$repo/actions"

    override fun runs(): List<RepoRun> {
        val runs = ActionsParser.repoRuns(http.get("$base/runs?per_page=50").body)
        val artifacts = ActionsParser.artifactsByRun(http.get("$base/artifacts?per_page=100").body)
        return runs.map { it.copy(artifacts = artifacts[it.id].orEmpty()) }
    }

    override fun deleteRun(id: Long) { http.delete("$base/runs/$id") }

    override fun deleteArtifact(id: Long) { http.delete("$base/artifacts/$id") }
}
