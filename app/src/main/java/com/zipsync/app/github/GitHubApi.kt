package com.zipsync.app.github

data class TokenInfo(val login: String, val id: Long, val expires: String?)

class GitHubApi(token: String) {
    private val http = GitHubHttp(token)

    fun tokenInfo(): TokenInfo {
        val response = http.get("/user")
        val account = GitHubParser.account(response.body)
        return TokenInfo(account.login, account.id, response.tokenExpires)
    }

    /** Throws a GitHubError with the HTTP status when the token cannot see the repository. */
    fun checkRepository(owner: String, repo: String) {
        http.get("/repos/$owner/$repo")
    }

    /** One repository, for its clone address and default branch. */
    fun repository(owner: String, repo: String): GitHubRepo =
        GitHubParser.repos("[" + http.get("/repos/$owner/$repo").body + "]").single()

    /** Makes [branch] the default branch. Needs a token with Administration: read and write. */
    fun setDefaultBranch(owner: String, repo: String, branch: String) {
        val name = branch.replace("\\", "\\\\").replace("\"", "\\\"")
        http.patchJson("/repos/$owner/$repo", "{\"default_branch\":\"$name\"}")
    }

    fun repositories(): List<GitHubRepo> {
        val all = mutableListOf<GitHubRepo>()
        for (page in 1..MAX_PAGES) {
            val batch = GitHubParser.repos(http.get("/user/repos?per_page=100&sort=updated&page=$page").body)
            all += batch
            if (batch.size < 100) break
        }
        return all
    }

    private companion object {
        const val MAX_PAGES = 10
    }
}
