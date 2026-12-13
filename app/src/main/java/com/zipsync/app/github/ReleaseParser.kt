package com.zipsync.app.github

import com.google.gson.JsonParser
import com.zipsync.app.model.ReleaseInfo

object ReleaseParser {
    fun tags(body: String): List<String> =
        JsonParser.parseString(body).asJsonArray.map { it.asJsonObject.get("name").asString }

    fun releases(body: String): List<ReleaseInfo> =
        JsonParser.parseString(body).asJsonArray.map { it.asJsonObject }.map {
            ReleaseInfo(
                id = it.get("id").asLong,
                tag = it.get("tag_name").asString,
                createdAt = runCatching { java.time.Instant.parse(it.get("created_at").asString).toEpochMilli() }.getOrDefault(0L),
                prerelease = it.get("prerelease")?.asBoolean ?: false,
                draft = it.get("draft")?.asBoolean ?: false,
            )
        }
}
