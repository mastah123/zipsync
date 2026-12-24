package com.zipsync.app.model

/** One line of the Releases screen: a tag, the release made from it (if any) and when it was made. */
data class ReleaseRow(val tag: String, val releaseId: Long?, val createdAt: Long, val prerelease: Boolean, val draft: Boolean) {
    val hasRelease: Boolean get() = releaseId != null
}

object ReleaseRows {
    /** Releases newest first, then tags that have no release. A release without a tag (a draft) is kept too. */
    fun build(tags: List<String>, releases: List<ReleaseInfo>): List<ReleaseRow> {
        val withRelease = releases.sortedByDescending { it.createdAt }
            .map { ReleaseRow(it.tag, it.id, it.createdAt, it.prerelease, it.draft) }
        val known = releases.map { it.tag }.toSet()
        val bare = tags.filter { it !in known }.sortedDescending()
            .map { ReleaseRow(it, null, 0L, prerelease = false, draft = false) }
        return withRelease + bare
    }
}
