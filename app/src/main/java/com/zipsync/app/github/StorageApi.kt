package com.zipsync.app.github

import com.zipsync.app.model.StoredArtifact
import com.zipsync.app.model.StoredCache

/** Lists and deletes the artifacts and Actions caches of one repository. Needs Actions read and write access. */
class StorageApi(token: String, private val repo: String) {
    private val http = GitHubHttp(token)
    private val base = "/repos/$repo/actions"

    fun artifacts(): List<StoredArtifact> = pages { page -> StorageParser.artifacts(http.get("$base/artifacts?per_page=100&page=$page").body) }

    fun caches(): List<StoredCache> = pages { page -> StorageParser.caches(http.get("$base/caches?per_page=100&page=$page").body) }

    fun deleteArtifact(id: Long) { http.delete("$base/artifacts/$id") }

    fun deleteCache(id: Long) { http.delete("$base/caches/$id") }

    private fun <T> pages(load: (Int) -> List<T>): List<T> {
        val all = mutableListOf<T>()
        for (page in 1..MAX_PAGES) {
            val batch = load(page)
            all += batch
            if (batch.size < 100) break
        }
        return all
    }

    private companion object {
        const val MAX_PAGES = 5
    }
}
