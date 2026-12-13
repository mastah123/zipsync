package com.zipsync.app.model

/** Plain-language lines describing a project's settings, for the Details tab. */
object SettingsSummary {
    fun lines(settings: ProjectSettings): List<Pair<String, String>> = listOf(
        "Project type" to settings.kind.label,
        "Commit mode" to if (settings.commitMode == CommitMode.AUTO) "Auto commit" else "Manual review",
        "Clean extract" to if (settings.cleanExtract) "On" else "Off",
        "Keep list" to settings.keepList.joinToString(", ").ifBlank { "Nothing" },
        "Default message" to settings.defaultMessage,
        "Deletion limit" to "${settings.maxDeletedFiles} files or ${settings.maxDeletedPercent}%",
    ) + if (settings.messageTemplate.isBlank()) emptyList() else listOf("Message template" to settings.messageTemplate)
}
