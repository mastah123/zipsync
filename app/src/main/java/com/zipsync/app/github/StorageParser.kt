package com.zipsync.app.github

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.zipsync.app.model.StoredArtifact
import com.zipsync.app.model.StoredCache

object StorageParser {
    /** Live artifacts only. Expired ones are already gone. */
    fun artifacts(body: String): List<StoredArtifact> =
        JsonParser.parseString(body).asJsonObject.getAsJsonArray("artifacts").map { it.asJsonObject }
            .filter { !it.get("expired").asBoolean }
            .map {
                StoredArtifact(
                    id = it.get("id").asLong,
                    name = it.get("name").asString,
                    size = it.get("size_in_bytes").asLong,
                    createdMs = it.time("created_at"),
                    runId = it.getAsJsonObject("workflow_run")?.get("id")?.takeUnless { id -> id.isJsonNull }?.asLong ?: 0L,
                )
            }

    fun caches(body: String): List<StoredCache> =
        JsonParser.parseString(body).asJsonObject.getAsJsonArray("actions_caches").map { it.asJsonObject }
            .map {
                StoredCache(
                    id = it.get("id").asLong,
                    key = it.get("key")?.takeUnless { k -> k.isJsonNull }?.asString.orEmpty(),
                    size = it.get("size_in_bytes").asLong,
                    createdMs = it.time("created_at"),
                )
            }

    private fun JsonObject.time(name: String): Long =
        runCatching { java.time.Instant.parse(get(name).asString).toEpochMilli() }.getOrDefault(0L)
}
