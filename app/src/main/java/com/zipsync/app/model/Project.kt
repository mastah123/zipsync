package com.zipsync.app.model

enum class CommitMode { MANUAL, AUTO }

data class ProjectSettings(
    val commitMode: CommitMode = CommitMode.MANUAL,
    val cleanExtract: Boolean = true,
    val keepList: List<String> = listOf(".github/"),
    val defaultMessage: String = "Update from zip",
    val maxDeletedFiles: Int = 20,
    val maxDeletedPercent: Int = 25,
    /** Wraps the commit message, e.g. "feat: {message}". Empty means the message is used as written. */
    val messageTemplate: String = "",
    /** What the build produces; AUTO looks at the workflow files. */
    val kind: ProjectKind = ProjectKind.AUTO,
    /** Windows projects: ask about a release and tag after each push. */
    val askRelease: Boolean = true,
    /** How many version tags and releases to keep when pruning. */
    val keepReleases: Int = 10,
    /** Install the APK by itself after a passing build. */
    val autoUpdate: Boolean = false,
    /** Warn when a zip looks like it belongs to another project. */
    val checkProject: Boolean = true,
)

data class Project(
    val id: String,
    val name: String,
    val repoUrl: String,
    val branch: String,
    val folder: String,
    val settings: ProjectSettings = ProjectSettings(),
    val pinned: Boolean = false,
    /** No notification, sound or vibration when this project's builds finish. */
    val muted: Boolean = false,
)
