package com.zipsync.app.ui

import com.zipsync.app.model.CommitMode
import com.zipsync.app.model.ProjectKind
import com.zipsync.app.model.ProjectSettings

/** Project settings as edited text, before validation. */
data class SettingsDraft(
    val commitMode: CommitMode,
    val cleanExtract: Boolean,
    val keepList: String,
    val defaultMessage: String,
    val maxFiles: String,
    val maxPercent: String,
    val messageTemplate: String = "",
    val kind: ProjectKind = ProjectKind.AUTO,
    val askRelease: Boolean = true,
    val keepReleases: String = "10",
    val autoUpdate: Boolean = false,
    val checkProject: Boolean = true,
) {
    /** Returns null when a number is invalid. */
    fun parse(): ProjectSettings? {
        val files = maxFiles.trim().toIntOrNull()?.takeIf { it >= 0 } ?: return null
        val keep = keepReleases.trim().toIntOrNull()?.takeIf { it in 1..100 } ?: return null
        val percent = maxPercent.trim().toIntOrNull()?.takeIf { it in 0..100 } ?: return null
        return ProjectSettings(
            commitMode = commitMode,
            cleanExtract = cleanExtract,
            keepList = keepList.lines().map { it.trim() }.filter { it.isNotEmpty() },
            defaultMessage = defaultMessage.trim().ifEmpty { ProjectSettings().defaultMessage },
            maxDeletedFiles = files,
            maxDeletedPercent = percent,
            messageTemplate = messageTemplate.trim(),
            kind = kind,
            askRelease = askRelease,
            keepReleases = keep,
            autoUpdate = autoUpdate,
            checkProject = checkProject,
        )
    }

    companion object {
        fun from(s: ProjectSettings) = SettingsDraft(
            s.commitMode, s.cleanExtract, s.keepList.joinToString("\n"), s.defaultMessage,
            s.maxDeletedFiles.toString(), s.maxDeletedPercent.toString(), s.messageTemplate, s.kind, s.askRelease, s.keepReleases.toString(), s.autoUpdate, s.checkProject,
        )
    }
}
