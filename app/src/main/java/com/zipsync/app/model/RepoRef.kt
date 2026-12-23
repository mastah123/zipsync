package com.zipsync.app.model

/** Reads a repository typed by hand: a link, "github.com/owner/repo" or "owner/repo". */
object RepoRef {
    private val short = Regex("""^([A-Za-z0-9-]+)/([A-Za-z0-9._-]+?)(?:\.git)?$""")

    fun parse(text: String): RepoUrl? {
        val clean = text.trim().trimEnd('/')
        RepoUrl.parse(clean)?.let { return it }
        if (clean.startsWith("github.com/", ignoreCase = true) || clean.startsWith("www.github.com/", ignoreCase = true)) {
            return RepoUrl.parse("https://$clean")
        }
        val match = short.matchEntire(clean) ?: return null
        val (owner, repo) = match.destructured
        return if (repo == "." || repo == "..") null else RepoUrl(owner, repo)
    }

    /** A safe file name for a downloaded zip, such as "owner-repo-main.zip". */
    fun zipName(owner: String, repo: String, ref: String): String {
        val raw = "$owner-$repo-$ref".map { if (it.isLetterOrDigit() || it in "._-") it else '-' }.joinToString("")
        return raw.replace(Regex("-{2,}"), "-").trim('-') + ".zip"
    }
}
