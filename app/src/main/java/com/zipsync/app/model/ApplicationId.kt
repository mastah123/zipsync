package com.zipsync.app.model

import java.io.File

/** Finds an Android app's package name in its Gradle files, for projects whose APK is gone. */
object ApplicationId {
    private val files = listOf(
        "app/build.gradle.kts", "app/build.gradle",
        "android/app/build.gradle.kts", "android/app/build.gradle",
        "build.gradle.kts", "build.gradle",
    )
    private val pattern = Regex("""applicationId\s*=?\s*["']([A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+)["']""")

    fun find(project: File): String? = files.firstNotNullOfOrNull { name ->
        val file = File(project, name)
        if (file.isFile) runCatching { pattern.find(file.readText())?.groupValues?.get(1) }.getOrNull() else null
    }
}
