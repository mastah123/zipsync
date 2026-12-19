package com.zipsync.app.storage

import java.io.File

object Folders {
    fun children(folder: File): List<File> =
        folder.listFiles { file -> file.isDirectory && file.name != ".git" }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()

    /** Why [name] can't be created inside [parent], or null when it can. */
    fun problem(parent: File, name: String): String? {
        val clean = name.trim()
        return when {
            clean.isEmpty() -> "Enter a name."
            clean == "." || clean == ".." || clean.any { it in "/\\:*?\"<>|" } -> "That name can't be used."
            File(parent, clean).exists() -> "Folder already exists."
            else -> null
        }
    }

    /** Returns the new folder, or null if the name is invalid, already exists or it could not be created. */
    fun create(parent: File, name: String): File? {
        if (problem(parent, name) != null) return null
        return File(parent, name.trim()).takeIf { it.mkdir() }
    }
}
