package com.zipsync.app.github

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.zipsync.app.build.ArtifactInfo
import com.zipsync.app.build.JobInfo
import com.zipsync.app.build.RepoRun
import com.zipsync.app.build.RunInfo

object ActionsParser {
    fun runs(body: String): List<RunInfo> = list(body, "workflow_runs") {
        RunInfo(
            id = it.get("id").asLong,
            name = it.text("name") ?: "Workflow",
            status = it.get("status").asString,
            conclusion = it.text("conclusion"),
            attempt = it.get("run_attempt")?.asInt ?: 1,
            url = it.text("html_url").orEmpty(),
            startedAtMs = it.time("run_started_at"),
            endedAtMs = it.time("updated_at"),
        )
    }

    fun jobs(body: String): List<JobInfo> = list(body, "jobs") { job ->
        val step = job.getAsJsonArray("steps")?.map { it.asJsonObject }
            ?.firstOrNull { it.text("conclusion") == "failure" }
        val conclusion = job.text("conclusion")
        JobInfo(
            id = job.get("id").asLong,
            name = job.get("name").asString,
            failed = conclusion == "failure" || conclusion == "timed_out" || conclusion == "cancelled",
            failedStep = step?.text("name"),
        )
    }

    fun artifacts(body: String): List<ArtifactInfo> = list(body, "artifacts") {
        ArtifactInfo(
            it.get("id").asLong, it.get("name").asString,
            it.get("size_in_bytes").asLong, it.get("expired").asBoolean,
        )
    }

    /** Runs of the whole repository, newest first. Artifacts are added by [withArtifacts]. */
    fun repoRuns(body: String): List<RepoRun> = list(body, "workflow_runs") {
        RepoRun(
            id = it.get("id").asLong,
            sha = it.text("head_sha").orEmpty(),
            name = it.text("display_title") ?: it.text("name") ?: "Workflow",
            status = it.text("status").orEmpty(),
            conclusion = it.text("conclusion"),
            createdMs = it.time("created_at"),
            url = it.text("html_url").orEmpty(),
        )
    }

    /** The live artifacts of a repository, grouped by the run that made them. */
    fun artifactsByRun(body: String): Map<Long, List<ArtifactInfo>> =
        JsonParser.parseString(body).asJsonObject.getAsJsonArray("artifacts").map { it.asJsonObject }
            .filter { !it.get("expired").asBoolean }
            .mapNotNull { a ->
                val run = a.getAsJsonObject("workflow_run")?.get("id")?.takeUnless { it.isJsonNull }?.asLong ?: return@mapNotNull null
                run to ArtifactInfo(a.get("id").asLong, a.get("name").asString, a.get("size_in_bytes").asLong, false)
            }
            .groupBy({ it.first }, { it.second })

    private fun <T> list(body: String, key: String, map: (JsonObject) -> T): List<T> =
        JsonParser.parseString(body).asJsonObject.getAsJsonArray(key).map { map(it.asJsonObject) }

    private fun JsonObject.time(name: String): Long =
        runCatching { java.time.Instant.parse(text(name)).toEpochMilli() }.getOrDefault(0L)

    private fun JsonObject.text(name: String): String? = get(name)?.takeUnless { it.isJsonNull }?.asString
}
