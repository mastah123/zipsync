package com.zipsync.app.github

import com.zipsync.app.model.ReleaseInfo

/** Tags and releases of one repository. Needs a token with Contents: read and write. */
class ReleasesApi(token: String, owner: String, repo: String) {
    private val http = GitHubHttp(token)
    private val base = "/repos/$owner/$repo"

    fun tags(): List<String> = pages { ReleaseParser.tags(http.get("$base/tags?per_page=100&page=$it").body) }

    fun releases(): List<ReleaseInfo> =
        pages { ReleaseParser.releases(http.get("$base/releases?per_page=100&page=$it").body) }

    /** Creates the tag on a commit. A tag push starts the workflow, which publishes the release. */
    fun createTag(tag: String, sha: String) {
        http.postJson("$base/git/refs", """{"ref":"refs/tags/$tag","sha":"$sha"}""")
    }

    fun deleteRelease(id: Long) = http.delete("$base/releases/$id")

    fun deleteTag(tag: String) = http.delete("$base/git/refs/tags/$tag")

    /** Up to five pages of 100, which is far more than a project needs. */
    private fun <T> pages(load: (Int) -> List<T>): List<T> {
        val all = mutableListOf<T>()
        for (page in 1..5) {
            val items = load(page)
            all += items
            if (items.size < 100) break
        }
        return all
    }
}
