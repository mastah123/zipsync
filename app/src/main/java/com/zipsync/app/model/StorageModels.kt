package com.zipsync.app.model

/** A workflow artifact stored on GitHub. [runId] is the run that made it, or 0 when GitHub does not say. */
data class StoredArtifact(val id: Long, val name: String, val size: Long, val createdMs: Long, val runId: Long)

/** A GitHub Actions cache entry. It does not count against the artifact quota. */
data class StoredCache(val id: Long, val key: String, val size: Long, val createdMs: Long)

/** What one repository holds. [error] is set when GitHub would not tell, for example without Actions access. */
data class RepoStorage(
    val repo: String,
    val artifacts: List<StoredArtifact> = emptyList(),
    val caches: List<StoredCache> = emptyList(),
    val error: String? = null,
) {
    val artifactBytes: Long get() = artifacts.sumOf { it.size }
    val cacheBytes: Long get() = caches.sumOf { it.size }
    val totalBytes: Long get() = artifactBytes + cacheBytes
}

/** What a clean-up would delete. Each entry carries its repository, as "owner/name". */
data class StoragePlan(
    val artifacts: List<Pair<String, StoredArtifact>>,
    val caches: List<Pair<String, StoredCache>>,
) {
    val bytes: Long get() = artifacts.sumOf { it.second.size } + caches.sumOf { it.second.size }
    val isEmpty: Boolean get() = artifacts.isEmpty() && caches.isEmpty()
}

object StorageRules {
    /** Biggest repositories first. */
    fun sorted(repos: List<RepoStorage>): List<RepoStorage> =
        repos.sortedWith(compareByDescending<RepoStorage> { it.totalBytes }.thenBy { it.repo.lowercase() })

    /**
     * Keeps the artifacts of the newest [keep] builds in every repository and picks the rest. Artifacts of one build
     * (signed and debug, say) stay together. Caches are all picked when [deleteCaches] is set.
     */
    fun plan(repos: List<RepoStorage>, keep: Int, deleteCaches: Boolean): StoragePlan {
        val artifacts = mutableListOf<Pair<String, StoredArtifact>>()
        val caches = mutableListOf<Pair<String, StoredCache>>()
        repos.filter { it.error == null }.forEach { repo ->
            val builds = repo.artifacts.groupBy { if (it.runId > 0) it.runId else -it.id }.values
                .sortedByDescending { group -> group.maxOf { it.createdMs } }
            builds.drop(keep.coerceAtLeast(1)).flatten().forEach { artifacts += repo.repo to it }
            if (deleteCaches) repo.caches.forEach { caches += repo.repo to it }
        }
        return StoragePlan(artifacts, caches)
    }

    fun artifactTotal(repos: List<RepoStorage>): Long = repos.sumOf { it.artifactBytes }

    fun overWarning(repos: List<RepoStorage>, warnBytes: Long): Boolean = artifactTotal(repos) >= warnBytes
}
