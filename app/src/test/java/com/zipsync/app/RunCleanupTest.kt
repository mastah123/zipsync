package com.zipsync.app

import com.zipsync.app.build.ArtifactInfo
import com.zipsync.app.build.CleanupMode
import com.zipsync.app.build.RepoRun
import com.zipsync.app.build.RunCleanup
import com.zipsync.app.build.RunsSource
import com.zipsync.app.github.ActionsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RunCleanupTest {
    private fun run(id: Long, ok: Boolean = true, status: String = "completed", mb: Long = 10) = RepoRun(
        id, "sha$id", "Build", status, if (status == "completed") (if (ok) "success" else "failure") else null, id * 1000, "",
        listOf(ArtifactInfo(id * 10, "app", mb * 1_000_000, false)),
    )

    private val runs = (1L..8L).map { run(it, ok = it != 6L) }

    @Test fun keepsTheNewestPassingBuildsAndLeavesFailures() {
        val plan = RunCleanup.plan(runs, 3, emptySet(), includeFailed = false)
        assertEquals(listOf(4L, 3L, 2L, 1L), plan.map { it.id })
    }

    @Test fun includingFailuresCountsThemToo() {
        assertEquals(listOf(3L, 2L, 1L), RunCleanup.plan(runs, 5, emptySet(), includeFailed = true).map { it.id })
    }

    @Test fun neverPicksProtectedOrRunningRuns() {
        val all = runs + run(9, status = "in_progress")
        val plan = RunCleanup.plan(all, 1, setOf(2L), includeFailed = true)
        assertTrue(plan.none { it.id == 2L || it.id == 9L || it.id == 8L })
    }

    private class Fake(val failOn: Long? = null) : RunsSource {
        val deletedRuns = mutableListOf<Long>()
        val deletedArtifacts = mutableListOf<Long>()
        override fun runs() = emptyList<RepoRun>()
        override fun deleteRun(id: Long) { if (id == failOn) throw IllegalStateException("denied"); deletedRuns += id }
        override fun deleteArtifact(id: Long) { deletedArtifacts += id }
    }

    @Test fun artifactsModeKeepsTheRuns() {
        val source = Fake()
        val result = RunCleanup.apply(source, runs.take(2), CleanupMode.ARTIFACTS) { it.message.orEmpty() }
        assertTrue(source.deletedRuns.isEmpty())
        assertEquals(listOf(10L, 20L), source.deletedArtifacts)
        assertEquals(20_000_000L, result.freedBytes)
    }

    @Test fun runsModeCarriesOnAfterAFailureAndReportsIt() {
        val source = Fake(failOn = 2)
        val result = RunCleanup.apply(source, runs.take(3), CleanupMode.RUNS) { it.message.orEmpty() }
        assertEquals(listOf(1L, 3L), source.deletedRuns)
        assertEquals("denied", result.error)
        assertEquals(2, result.runs)
        assertEquals(20_000_000L, result.freedBytes)
    }

    @Test fun parsesRunsAndGroupsArtifactsByRun() {
        val body = """{"workflow_runs":[{"id":5,"head_sha":"abcdef1234","display_title":"Add x","status":"completed","conclusion":"success","created_at":"2026-12-01T10:00:00Z","html_url":"u"}]}"""
        val run = ActionsParser.repoRuns(body).single()
        assertEquals("Add x", run.name)
        assertTrue(run.passed)
        val artifacts = """{"artifacts":[
            {"id":1,"name":"a","size_in_bytes":100,"expired":false,"workflow_run":{"id":5}},
            {"id":2,"name":"b","size_in_bytes":50,"expired":true,"workflow_run":{"id":5}},
            {"id":3,"name":"c","size_in_bytes":7,"expired":false,"workflow_run":{"id":6}}]}"""
        val grouped = ActionsParser.artifactsByRun(artifacts)
        assertEquals(listOf(1L), grouped[5]!!.map { it.id })
        assertEquals(setOf(5L, 6L), grouped.keys)
    }

    @Test fun cleanupModeFallsBackToOff() {
        assertEquals(CleanupMode.OFF, CleanupMode.of("garbage"))
        assertEquals(CleanupMode.RUNS, CleanupMode.of("runs"))
    }
}
