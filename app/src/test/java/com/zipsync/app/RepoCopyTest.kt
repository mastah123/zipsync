package com.zipsync.app

import com.zipsync.app.zip.RepoCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class RepoCopyTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun write(root: File, path: String, text: String) {
        File(root, path).apply { parentFile.mkdirs() }.writeText(text)
    }

    private fun sourceZip(vararg files: Pair<String, String>): File {
        val zip = tmp.newFile("source.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            files.forEach { (path, text) ->
                out.putNextEntry(ZipEntry("octo-cat-abc123/$path"))
                out.write(text.toByteArray())
                out.closeEntry()
            }
        }
        return zip
    }

    private fun entries(zip: File): Map<String, String> =
        ZipFile(zip).use { z -> z.entries().asSequence().associate { it.name to z.getInputStream(it).readBytes().decodeToString() } }

    @Test fun keepsProjectFilesAndOverlaysChosenOnes() {
        val project = tmp.newFolder("project")
        write(project, "a.txt", "mine")
        write(project, "src/keep.kt", "keep")
        write(project, ".git/config", "secret")
        write(project, ".gitignore", "build/\n")
        write(project, "build/out.bin", "junk")
        val source = sourceZip("a.txt" to "theirs", "src/new.kt" to "new", "other.txt" to "no")
        val target = File(tmp.root, "merged.zip")

        val result = RepoCopy.merge(project, source, setOf("a.txt", "src"), target)

        assertEquals(mapOf("a.txt" to "theirs", "src/keep.kt" to "keep", "src/new.kt" to "new", ".gitignore" to "build/\n"), entries(target))
        assertEquals(2, result.copied)
        assertEquals(1, result.replaced)
    }

    @Test fun neverCopiesUnsafeNames() {
        val project = tmp.newFolder("project")
        val zip = tmp.newFile("evil.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("top/../escape.txt")); out.write(1); out.closeEntry()
            out.putNextEntry(ZipEntry("top/ok.txt")); out.write(2); out.closeEntry()
        }
        val target = File(tmp.root, "merged.zip")
        RepoCopy.merge(project, zip, setOf("escape.txt", "ok.txt", ".."), target)
        val names = entries(target).keys
        assertTrue("ok.txt" in names)
        assertFalse(names.any { it.contains("..") })
    }

    @Test fun nothingChosenGivesTheProjectUnchanged() {
        val project = tmp.newFolder("project")
        write(project, "a.txt", "mine")
        val target = File(tmp.root, "merged.zip")
        val result = RepoCopy.merge(project, sourceZip("a.txt" to "theirs"), emptySet(), target)
        assertEquals(mapOf("a.txt" to "mine"), entries(target))
        assertEquals(0, result.copied)
    }
}
