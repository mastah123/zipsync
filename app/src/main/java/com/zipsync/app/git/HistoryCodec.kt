package com.zipsync.app.git

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** Saves a project's commit list as text so it can be shown instantly after the app restarts. */
object HistoryCodec {
    fun encode(entries: List<CommitEntry>): String = JsonArray().apply {
        entries.forEach {
            add(JsonObject().apply {
                addProperty("id", it.id)
                addProperty("message", it.message)
                addProperty("time", it.time)
                addProperty("pushed", it.pushed)
                addProperty("author", it.author)
                addProperty("added", it.added)
                addProperty("removed", it.removed)
                addProperty("body", it.body)
            })
        }
    }.toString()

    /** The saved list, or null when the text is missing or damaged. */
    fun decode(text: String?): List<CommitEntry>? {
        if (text.isNullOrBlank()) return null
        return try {
            JsonParser.parseString(text).asJsonArray.map {
                val o = it.asJsonObject
                CommitEntry(
                    id = o.get("id").asString,
                    message = o.get("message").asString,
                    time = o.get("time").asLong,
                    pushed = o.get("pushed").asBoolean,
                    author = o.get("author")?.asString.orEmpty(),
                    added = o.get("added")?.asInt ?: -1,
                    removed = o.get("removed")?.asInt ?: -1,
                    body = o.get("body")?.asString.orEmpty(),
                )
            }
        } catch (e: Exception) {
            null
        }
    }
}
