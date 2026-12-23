package com.zipsync.app.github

import java.io.File
import java.net.URLEncoder

/** Browses and downloads any repository the token can see, including public ones that belong to others. */
class RepoBrowserApi(token: String, private val owner: String, private val repo: String) {
    private val http = GitHubHttp(token)
    private val base = "/repos/$owner/$repo"

    private fun enc(text: String) = URLEncoder.encode(text, "UTF-8").replace("+", "%20")

    private fun encPath(path: String) = path.split('/').joinToString("/") { enc(it) }

    fun branches(): List<String> {
        val all = mutableListOf<String>()
        for (page in 1..5) {
            val batch = RepoBrowserParser.branches(http.get("$base/branches?per_page=100&page=$page").body)
            all += batch
            if (batch.size < 100) break
        }
        return all
    }

    fun entries(ref: String, path: String): List<RepoEntry> =
        RepoBrowserParser.entries(http.get("$base/contents/${encPath(path)}?ref=${enc(ref)}").body)

    fun text(ref: String, path: String): String? =
        RepoBrowserParser.text(http.get("$base/contents/${encPath(path)}?ref=${enc(ref)}").body)

    /** GitHub's own archive of one branch. It has no .git history. */
    fun downloadZip(ref: String, target: File, onBytes: (Long) -> Unit) =
        http.download("$base/zipball/${encPath(ref)}", target, 1024L * 1024 * 1024, onBytes)
}
