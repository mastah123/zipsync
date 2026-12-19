package com.zipsync.app.build

import java.io.File

/** Which artifacts of a build to download. An artifact counts as debug when its name says so. */
enum class ArtifactMode(val id: String, val label: String) {
    SIGNED("signed", "Signed only"),
    DEBUG("debug", "Debug only"),
    BOTH("both", "Both");

    class Selection(val artifacts: List<ArtifactInfo>, val note: String?)

    /** Picks the artifacts to download, signed first. Falls back to what exists when the choice matches nothing. */
    fun select(all: List<ArtifactInfo>): Selection {
        val debug = all.filter { isDebug(it.name) }
        val signed = all.filterNot { isDebug(it.name) }
        val wanted = when (this) {
            SIGNED -> signed
            DEBUG -> debug
            BOTH -> signed + debug
        }
        if (wanted.isNotEmpty() || all.isEmpty()) return Selection(wanted, null)
        val found = if (this == SIGNED) "debug" else "signed"
        val missing = if (this == SIGNED) "signed" else "debug"
        return Selection(signed + debug, "No $missing artifact in this build, so the $found one was downloaded.")
    }

    companion object {
        fun of(id: String?): ArtifactMode = entries.firstOrNull { it.id == id } ?: SIGNED

        fun isDebug(name: String) = name.contains("debug", ignoreCase = true)

        /** True for a file that came from a debug artifact. */
        fun isDebugPath(path: String): Boolean {
            val file = File(path)
            return file.parentFile?.name?.endsWith("-debug") == true || isDebug(file.name)
        }
    }
}
