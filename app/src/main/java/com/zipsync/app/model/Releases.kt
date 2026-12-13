package com.zipsync.app.model

/** A GitHub release, reduced to what pruning needs. */
data class ReleaseInfo(val id: Long, val tag: String, val createdAt: Long, val prerelease: Boolean, val draft: Boolean)

/** What a prune would delete. */
data class PrunePlan(val releases: List<ReleaseInfo>, val tags: List<String>) {
    val isEmpty get() = releases.isEmpty() && tags.isEmpty()
}

/** Version tags like v1.2.3 or v1.2.3-beta: suggesting the next one and choosing what to prune. */
object ReleaseVersion {
    private val PATTERN = Regex("^v(\\d+)\\.(\\d+)\\.(\\d+)(-[0-9A-Za-z.]+)?$")

    fun valid(tag: String) = PATTERN.matches(tag)

    /** The next patch version after the highest existing version tag; v0.1.0 when there is none. */
    fun next(tags: List<String>): String {
        val top = tags.mapNotNull(::key).maxWithOrNull(KEY_ORDER) ?: return "v0.1.0"
        return "v${top.major}.${top.minor}.${top.patch + 1}"
    }

    /** A pre-release tag carries a suffix, which is what the workflow looks at. */
    fun forPrerelease(tag: String, prerelease: Boolean) = if (prerelease && '-' !in tag) "$tag-beta" else tag

    /** Keeps the newest [keep] version tags (always including [newTag]) and lists the rest with their releases. */
    fun prune(tags: List<String>, releases: List<ReleaseInfo>, keep: Int, newTag: String): PrunePlan {
        val ranked = (tags + newTag).distinct().mapNotNull { tag -> key(tag)?.let { tag to it } }
            .sortedWith(compareByDescending<Pair<String, VersionKey>, VersionKey>(KEY_ORDER) { it.second })
        val kept = ranked.take(keep.coerceAtLeast(1)).map { it.first }.toMutableSet().apply { add(newTag) }
        val doomed = ranked.map { it.first }.filter { it !in kept && it != newTag }
        return PrunePlan(
            releases = releases.filter { it.tag in doomed }.sortedByDescending { it.createdAt },
            tags = doomed.filter { it in tags },
        )
    }

    private data class VersionKey(val major: Int, val minor: Int, val patch: Int, val stable: Boolean)

    private val KEY_ORDER = compareBy<VersionKey>({ it.major }, { it.minor }, { it.patch }, { it.stable })

    private fun key(tag: String): VersionKey? = PATTERN.matchEntire(tag)?.let {
        VersionKey(
            it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toInt(),
            it.groupValues[4].isEmpty(),
        )
    }
}
