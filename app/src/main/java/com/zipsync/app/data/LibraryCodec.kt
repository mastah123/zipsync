package com.zipsync.app.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.zipsync.app.model.CommitMode
import com.zipsync.app.model.Project
import com.zipsync.app.model.ProjectKind
import com.zipsync.app.model.ProjectSettings

object LibraryCodec {
    fun encode(library: ProjectLibrary): String {
        val root = JsonObject()
        root.add("projects", JsonArray().apply { library.projects.forEach { add(encodeProject(it)) } })
        root.add("openIds", JsonArray().apply { library.openIds.forEach { add(it) } })
        library.activeId?.let { root.addProperty("activeId", it) }
        return root.toString()
    }

    /** Throws if the text is not a valid library. */
    fun decode(text: String): ProjectLibrary {
        val root = JsonParser.parseString(text).asJsonObject
        val projects = root.getAsJsonArray("projects").map { decodeProject(it.asJsonObject) }
        val known = projects.map { it.id }.toSet()
        val openIds = root.getAsJsonArray("openIds").map { it.asString }.filter { it in known }
        val activeId = root.get("activeId")?.asString?.takeIf { it in openIds } ?: openIds.firstOrNull()
        return ProjectLibrary(projects, openIds, activeId)
    }

    fun encodeProject(p: Project) = JsonObject().apply {
        addProperty("id", p.id)
        addProperty("name", p.name)
        addProperty("repoUrl", p.repoUrl)
        addProperty("branch", p.branch)
        addProperty("folder", p.folder)
        addProperty("pinned", p.pinned)
        addProperty("muted", p.muted)
        add("settings", encodeSettings(p.settings))
    }

    fun decodeProject(o: JsonObject): Project {
        fun field(name: String) = o.get(name).asString
        return Project(
            id = field("id"),
            name = field("name"),
            repoUrl = field("repoUrl"),
            branch = field("branch"),
            folder = field("folder"),
            settings = o.getAsJsonObject("settings")?.let(::decodeSettings) ?: ProjectSettings(),
            pinned = o.get("pinned")?.asBoolean ?: false,
            muted = o.get("muted")?.asBoolean ?: false,
        )
    }

    private fun encodeSettings(s: ProjectSettings) = JsonObject().apply {
        addProperty("commitMode", s.commitMode.name)
        addProperty("cleanExtract", s.cleanExtract)
        add("keepList", JsonArray().apply { s.keepList.forEach { add(it) } })
        addProperty("defaultMessage", s.defaultMessage)
        addProperty("maxDeletedFiles", s.maxDeletedFiles)
        addProperty("maxDeletedPercent", s.maxDeletedPercent)
        addProperty("messageTemplate", s.messageTemplate)
        addProperty("kind", s.kind.name)
        addProperty("askRelease", s.askRelease)
        addProperty("keepReleases", s.keepReleases)
        addProperty("autoUpdate", s.autoUpdate)
        addProperty("checkProject", s.checkProject)
    }

    private fun decodeSettings(o: JsonObject): ProjectSettings {
        val defaults = ProjectSettings()
        return ProjectSettings(
            commitMode = o.get("commitMode")?.asString
                ?.let { name -> CommitMode.entries.firstOrNull { it.name == name } } ?: defaults.commitMode,
            cleanExtract = o.get("cleanExtract")?.asBoolean ?: defaults.cleanExtract,
            keepList = o.getAsJsonArray("keepList")?.map { it.asString } ?: defaults.keepList,
            defaultMessage = o.get("defaultMessage")?.asString ?: defaults.defaultMessage,
            maxDeletedFiles = (o.get("maxDeletedFiles")?.asInt ?: defaults.maxDeletedFiles).coerceAtLeast(0),
            maxDeletedPercent = (o.get("maxDeletedPercent")?.asInt ?: defaults.maxDeletedPercent).coerceIn(0, 100),
            messageTemplate = o.get("messageTemplate")?.asString ?: defaults.messageTemplate,
            askRelease = o.get("askRelease")?.asBoolean ?: defaults.askRelease,
            keepReleases = (o.get("keepReleases")?.asInt ?: defaults.keepReleases).coerceIn(1, 100),
            checkProject = o.get("checkProject")?.asBoolean ?: defaults.checkProject,
            autoUpdate = o.get("autoUpdate")?.asBoolean ?: defaults.autoUpdate,
            kind = o.get("kind")?.asString?.let { name -> ProjectKind.entries.firstOrNull { it.name == name } } ?: defaults.kind,
        )
    }
}
