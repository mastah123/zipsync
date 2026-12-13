package com.zipsync.app.build

import java.io.File
import java.io.IOException
import java.util.zip.ZipFile

object ArtifactUnpacker {
    private const val MAX_TOTAL = 1024L * 1024 * 1024

    /** Extracts an artifact and returns the files inside it that end with one of [extensions] (APKs by default). */
    fun unpack(zip: File, target: File, extensions: List<String> = listOf("apk")): List<File> {
        target.mkdirs()
        val root = target.canonicalPath + File.separator
        val apks = mutableListOf<File>()
        var total = 0L
        ZipFile(zip).use { archive ->
            archive.entries().asSequence().filterNot { it.isDirectory }.forEach { entry ->
                val file = File(target, entry.name)
                if (!file.canonicalPath.startsWith(root)) throw IOException("Unsafe path in artifact: ${entry.name}")
                file.parentFile?.mkdirs()
                archive.getInputStream(entry).use { input ->
                    file.outputStream().use { output -> total += input.copyTo(output) }
                }
                if (total > MAX_TOTAL) throw IOException("The artifact is too large.")
                if (extensions.any { file.name.endsWith(".$it", ignoreCase = true) }) apks += file
            }
        }
        return apks
    }
}
