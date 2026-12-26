package com.zipsync.app

import com.zipsync.app.github.StorageParser
import com.zipsync.app.model.RepoStorage
import com.zipsync.app.model.StorageRules
import com.zipsync.app.model.StoredArtifact
import com.zipsync.app.model.StoredCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageTest {
    private fun artifact(id: Long, run: Long, at: Long, size: Long = 10) = StoredArtifact(id, "apk", size, at, run)

    @Test fun parsesArtifactsAndSkipsExpired() {
        val body = """{"artifacts":[
          {"id":1,"name":"a","size_in_bytes":5,"expired":false,"created_at":"2026-12-01T00:00:00Z","workflow_run":{"id":77}},
          {"id":2,"name":"b","size_in_bytes":6,"expired":true,"created_at":"2026-12-01T00:00:00Z","workflow_run":{"id":78}},
          {"id":3,"name":"c","size_in_bytes":7,"expired":false,"created_at":"2026-12-02T00:00:00Z"}]}"""
        val list = StorageParser.artifacts(body)
        assertEquals(listOf(1L, 3L), list.map { it.id })
        assertEquals(77L, list[0].runId)
        assertEquals(0L, list[1].runId)
    }

    @Test fun parsesCaches() {
        val body = """{"total_count":1,"actions_caches":[{"id":9,"key":"gradle-1","size_in_bytes":1234,"created_at":"2026-12-01T00:00:00Z"}]}"""
        val cache = StorageParser.caches(body).single()
        assertEquals(9L, cache.id)
        assertEquals(1234L, cache.size)
    }

    @Test fun keepsNewestBuildsAndTheirArtifactsTogether() {
        val repo = RepoStorage(
            "me/app",
            artifacts = listOf(
                artifact(1, 1, 100), artifact(2, 2, 200), artifact(3, 2, 201), artifact(4, 3, 300), artifact(5, 4, 400),
            ),
        )
        val plan = StorageRules.plan(listOf(repo), keep = 2, deleteCaches = false)
        assertEquals(listOf(2L, 1L).sorted(), plan.artifacts.map { it.second.id }.filter { it <= 2 }.sorted())
        assertEquals(setOf(1L, 2L, 3L), plan.artifacts.map { it.second.id }.toSet())
        assertTrue(plan.caches.isEmpty())
    }

    @Test fun cachesGoOnlyWhenAsked() {
        val repo = RepoStorage("me/app", caches = listOf(StoredCache(1, "k", 100, 1)))
        assertTrue(StorageRules.plan(listOf(repo), 3, deleteCaches = false).isEmpty)
        assertEquals(100L, StorageRules.plan(listOf(repo), 3, deleteCaches = true).bytes)
    }

    @Test fun reposWithErrorsAreSkipped() {
        val repo = RepoStorage("me/app", artifacts = listOf(artifact(1, 1, 1), artifact(2, 2, 2)), error = "No access")
        assertTrue(StorageRules.plan(listOf(repo), 1, true).isEmpty)
    }

    @Test fun biggestRepoFirstAndWarning() {
        val small = RepoStorage("a/small", artifacts = listOf(artifact(1, 1, 1, 5)))
        val big = RepoStorage("b/big", artifacts = listOf(artifact(2, 2, 2, 50)), caches = listOf(StoredCache(1, "k", 10, 1)))
        assertEquals(listOf("b/big", "a/small"), StorageRules.sorted(listOf(small, big)).map { it.repo })
        assertTrue(StorageRules.overWarning(listOf(small, big), 55))
        assertFalse(StorageRules.overWarning(listOf(small, big), 56))
    }
}
