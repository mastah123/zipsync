package com.zipsync.app.model

import java.io.File

/** What a project's Actions build produces. AUTO decides from the workflow files. */
enum class ProjectKind(val label: String, val extensions: List<String>) {
    AUTO("Auto", listOf("apk")),
    ANDROID("Android", listOf("apk")),
    WINDOWS("Windows", listOf("exe", "msi"));

    companion object {
        /** WINDOWS when the workflows build a desktop app (Tauri or a Windows runner) and nothing Android. */
        fun detect(workflows: List<String>): ProjectKind {
            val text = workflows.joinToString("\n").lowercase()
            val android = "gradlew" in text || "assemblerelease" in text || "assembledebug" in text
            val windows = "tauri" in text || "windows-latest" in text || "windows-20" in text
            return if (windows && !android) WINDOWS else ANDROID
        }

        /** The kind that is really used: the chosen one, or the detected one when it is AUTO. */
        fun resolve(chosen: ProjectKind, folder: File): ProjectKind {
            if (chosen != AUTO) return chosen
            val files = File(folder, ".github/workflows").listFiles { f -> f.extension in setOf("yml", "yaml") }.orEmpty()
            return detect(files.mapNotNull { runCatching { it.readText() }.getOrNull() })
        }

        fun isApk(path: String) = path.endsWith(".apk", ignoreCase = true)
    }
}
