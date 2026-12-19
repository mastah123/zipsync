package com.zipsync.app.zip

import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/** Validates a zip completely before anything in a project is touched. */
object ZipInspector {
    const val MESSAGE_FILE = "COMMIT_MESSAGE.txt"

    /** The message file is recognised in any letter case, such as commit_message.txt. */
    fun isMessageFile(path: String) = path.equals(MESSAGE_FILE, ignoreCase = true)

    private const val MAX_ENTRIES = 20_000
    private const val MAX_FILE = 100L * 1024 * 1024
    private const val MAX_TOTAL = 600L * 1024 * 1024
    private const val TYPE_MASK = 0xF000
    private const val SYMLINK = 0xA000
    private const val EXECUTE_BITS = 0x49

    fun inspect(zip: File): ZipContents = try {
        ZipFile(zip).use { read(it, ZipEntryModes.read(zip)) }
    } catch (e: IOException) {
        throw ZipRejected("This is not a readable zip file.")
    }

    /** File paths only, as they would appear in the project. Used to guess which project a zip is for. */
    fun quickPaths(zip: File): Set<String> = runCatching {
        ZipFile(zip).use { archive ->
            val names = archive.entries().asSequence()
                .filterNot { it.isDirectory || isJunk(it.name) }
                .map { it.name }
                .toList()
            if (names.isEmpty()) {
                emptySet()
            } else {
                val wrapper = wrapperFolder(names)
                names.map { it.removePrefix(wrapper) }.filterNot(::isMessageFile).toSet()
            }
        }
    }.getOrDefault(emptySet())

    private fun read(zip: ZipFile, modes: Map<String, Int>): ZipContents {
        val entries = zip.entries().asSequence().toList()
        if (entries.size > MAX_ENTRIES) throw ZipRejected("The zip has too many files.")

        val files = entries.filterNot { it.isDirectory || isJunk(it.name) }
        entries.forEach { checkPath(it.name) }
        if (files.isEmpty()) throw ZipRejected("The zip contains no files.")

        val wrapper = wrapperFolder(files.map { it.name })
        var total = 0L
        val items = files.map { entry ->
            val size = measure(zip, entry)
            total += size
            if (total > MAX_TOTAL) throw ZipRejected("The zip is too large when extracted.")
            val mode = modes[entry.name] ?: 0
            if (mode and TYPE_MASK == SYMLINK) throw ZipRejected("Links are not supported: ${entry.name}")
            val path = entry.name.removePrefix(wrapper)
            val executable = mode and EXECUTE_BITS != 0 || path.substringAfterLast('/') == "gradlew"
            ZipItem(path, entry.name, executable, size)
        }
        checkClashes(items.map { it.path })

        val message = items.firstOrNull { isMessageFile(it.path) }?.let { item ->
            zip.getInputStream(zip.getEntry(item.entryName)).use { it.readBytes() }
                .decodeToString().trim().take(5_000).ifBlank { null }
        }
        val project = items.filterNot { isMessageFile(it.path) }
        if (project.isEmpty()) throw ZipRejected("The zip contains no project files.")
        return ZipContents(project, message)
    }

    private fun isJunk(name: String) =
        name.startsWith("__MACOSX/") || name.substringAfterLast('/') == ".DS_Store"

    private fun checkPath(name: String) {
        val parts = name.removeSuffix("/").split('/')
        val unsafe = name.startsWith("/") || '\\' in name || '\u0000' in name ||
            Regex("^[A-Za-z]:").containsMatchIn(name) ||
            parts.any { it.isEmpty() || it == "." || it == ".." }
        if (unsafe) throw ZipRejected("Unsafe path in zip: $name")
        if (parts.any { it.equals(".git", ignoreCase = true) }) {
            throw ZipRejected("The zip must not contain a .git folder: $name")
        }
    }

    /** Returns "name/" when every file sits inside one ordinary folder, otherwise "". */
    private fun wrapperFolder(names: List<String>): String {
        val first = names.first().substringBefore('/', "")
        if (first.isEmpty() || first.startsWith(".")) return ""
        return if (names.all { it.startsWith("$first/") }) "$first/" else ""
    }

    /** Reads the entry to check its real size and integrity. */
    private fun measure(zip: ZipFile, entry: ZipEntry): Long {
        val buffer = ByteArray(64 * 1024)
        var size = 0L
        zip.getInputStream(entry).use { input ->
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                size += count
                if (size > MAX_FILE) throw ZipRejected("File over 100 MB: ${entry.name}")
            }
        }
        return size
    }

    private fun checkClashes(paths: List<String>) {
        val seen = mutableSetOf<String>()
        paths.forEach {
            if (!seen.add(it.lowercase())) throw ZipRejected("Two files differ only by letter case or repeat: $it")
        }
        paths.forEach { path ->
            var parent = path.lowercase().substringBeforeLast('/', "")
            while (parent.isNotEmpty()) {
                if (parent in seen) throw ZipRejected("A file and a folder share a name: $parent")
                parent = parent.substringBeforeLast('/', "")
            }
        }
    }
}
