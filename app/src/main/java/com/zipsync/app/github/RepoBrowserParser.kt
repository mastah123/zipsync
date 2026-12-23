package com.zipsync.app.github

import com.google.gson.JsonParser
import java.util.Base64

data class RepoEntry(val name: String, val path: String, val isFolder: Boolean, val size: Long)

/** Reads the answers GitHub gives when browsing a repository. */
object RepoBrowserParser {
    const val MAX_TEXT = 1_000_000L

    /** Folders first, then files, each in alphabetical order. */
    fun entries(body: String): List<RepoEntry> =
        JsonParser.parseString(body).asJsonArray.map { it.asJsonObject }
            .filter { it.get("type").asString in setOf("dir", "file", "symlink", "submodule") }
            .map {
                RepoEntry(
                    it.get("name").asString, it.get("path").asString,
                    it.get("type").asString == "dir", it.get("size")?.asLong ?: 0,
                )
            }
            .sortedWith(compareBy({ !it.isFolder }, { it.name.lowercase() }))

    fun branches(body: String): List<String> =
        JsonParser.parseString(body).asJsonArray.map { it.asJsonObject.get("name").asString }

    /** The text of a file answer, or null when it is too big, not a file or not text. */
    fun text(body: String): String? {
        val json = JsonParser.parseString(body)
        if (!json.isJsonObject) return null
        val file = json.asJsonObject
        if (file.get("type")?.asString != "file") return null
        if ((file.get("size")?.asLong ?: 0) > MAX_TEXT) return null
        val encoded = file.get("content")?.takeUnless { it.isJsonNull }?.asString ?: return null
        val bytes = Base64.getMimeDecoder().decode(encoded)
        if (bytes.any { it.toInt() == 0 }) return null
        return bytes.decodeToString()
    }
}
