package com.zipsync.app.zip

import com.zipsync.app.git.IgnoreRules
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** What a copy did: files taken from the other repository, and how many of them replace a file of the project. */
data class CopyResult(val copied: Int, val replaced: Int)

/**
 * Builds a full-project zip from a project folder and some files of another repository.
 * The normal import then shows only what really changed, so nothing is deleted by accident.
 */
object RepoCopy {
    fun merge(project: File, source: File, selected: Set<String>, target: File): CopyResult {
        val mine = projectFiles(project)
        val overlay = overlayPaths(source, selected)
        target.parentFile?.mkdirs()
        ZipOutputStream(target.outputStream().buffered()).use { out ->
            mine.filterKeys { it !in overlay }.forEach { (path, file) -> file.inputStream().use { add(out, path, it) } }
            ZipInputStream(source.inputStream().buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val path = relative(entry)
                    if (path != null && path in overlay) add(out, path, zip)
                    entry = zip.nextEntry
                }
            }
        }
        return CopyResult(copied = overlay.size, replaced = overlay.count { it in mine })
    }

    /** Files of the project that Git would track: everything except .git and what .gitignore hides. */
    private fun projectFiles(project: File): Map<String, File> {
        val all = project.walkTopDown().onEnter { it != File(project, ".git") }
            .filter { it.isFile }
            .associateBy { it.relativeTo(project).invariantSeparatorsPath }
            .filterKeys { it != ".git" && !it.startsWith(".git/") }
        val ignores = all.filterKeys { it == ".gitignore" || it.endsWith("/.gitignore") }
            .map { (path, file) -> path.substringBeforeLast('/', "") to file.readBytes() }.toMap()
        val exclude = File(project, ".git/info/exclude").takeIf { it.isFile }?.readBytes()
        val rules = IgnoreRules(ignores, exclude)
        return all.filterKeys { !rules.isIgnored(it) }
    }

    private fun overlayPaths(source: File, selected: Set<String>): Set<String> {
        val found = linkedSetOf<String>()
        ZipInputStream(source.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val path = relative(entry)
                if (path != null && selected.any { path == it || path.startsWith("$it/") }) found += path
                entry = zip.nextEntry
            }
        }
        return found
    }

    /** The path without GitHub's top folder, or null for folders and unsafe names. */
    private fun relative(entry: ZipEntry): String? {
        if (entry.isDirectory) return null
        val path = entry.name.substringAfter('/', "")
        val parts = path.split('/')
        if (path.isEmpty() || path.startsWith("/") || parts.any { it == ".." || it.isEmpty() }) return null
        return path
    }

    private fun add(out: ZipOutputStream, path: String, input: java.io.InputStream) {
        out.putNextEntry(ZipEntry(path))
        input.copyTo(out)
        out.closeEntry()
    }
}
