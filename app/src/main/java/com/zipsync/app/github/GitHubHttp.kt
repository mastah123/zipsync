package com.zipsync.app.github

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

class GitHubError(val code: Int, message: String) : IOException(message)

class HttpText(val body: String, val tokenExpires: String?)

/** Minimal GitHub REST transport. The token is only ever sent to api.github.com. */
class GitHubHttp(private val token: String) {

    fun get(path: String): HttpText = request("GET", path) { connection ->
        HttpText(
            connection.inputStream.bufferedReader().use { it.readText() },
            connection.getHeaderField("github-authentication-token-expiration"),
        )
    }

    fun post(path: String) = request("POST", path) { }

    fun postJson(path: String, json: String) = request("POST", path, body = json) { }

    fun patchJson(path: String, json: String) = request("PATCH", path, body = json) { }

    fun delete(path: String) = request("DELETE", path) { }

    /** Downloads logs or artifacts. GitHub answers with a redirect to a signed storage address. */
    fun download(path: String, target: File, maxBytes: Long, onBytes: (Long) -> Unit = {}) {
        val location = request("GET", path, redirects = true) { it.getHeaderField("Location") }
            ?: throw IOException("GitHub did not provide a download address.")
        val connection = URI(location).toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            if (connection.responseCode != 200) throw IOException("Download failed (${connection.responseCode}).")
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        if (Thread.currentThread().isInterrupted) throw IOException("Download stopped.")
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > maxBytes) throw IOException("Download is too large.")
                        output.write(buffer, 0, count)
                        onBytes(total)
                    }
                }
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    private fun <T> request(
        method: String,
        path: String,
        redirects: Boolean = false,
        body: String? = null,
        read: (HttpURLConnection) -> T,
    ): T {
        val connection = URI("https://api.github.com$path").toURL().openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            if (method == "POST" || method == "PATCH") {
                connection.doOutput = true
                if (body == null) {
                    connection.outputStream.close()
                } else {
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.outputStream.use { it.write(body.toByteArray()) }
                }
            }
            val code = connection.responseCode
            val accepted = if (redirects) code in 300..399 else code in 200..299
            if (!accepted) throw GitHubError(code, describe(code))
            return read(connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun describe(code: Int) = when (code) {
        401 -> "GitHub rejected the token. It may be wrong or expired."
        403, 429 -> "GitHub denied the request. Check the token permissions (Contents and Workflows: read and write, Actions: read and write) or wait for the rate limit."
        404 -> "GitHub couldn't find it. Check that the token includes this repository."
        422 -> "GitHub refused it. The tag may already exist."
        410 -> "This item has expired on GitHub."
        else -> "GitHub returned error $code."
    }
}
