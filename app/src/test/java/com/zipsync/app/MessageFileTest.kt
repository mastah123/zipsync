package com.zipsync.app

import com.zipsync.app.zip.ZipInspector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class MessageFileTest {
    @get:Rule val temp = TemporaryFolder()

    private fun zipWith(messageName: String): File {
        val file = temp.newFile()
        ZipOutputStream(file.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("app/a.txt")); out.write("1".toByteArray()); out.closeEntry()
            out.putNextEntry(ZipEntry("app/$messageName")); out.write("Add feature\n\n- detail".toByteArray()); out.closeEntry()
        }
        return file
    }

    @Test fun messageFileIsFoundInAnyCase() {
        listOf("COMMIT_MESSAGE.txt", "commit_message.txt", "Commit_Message.TXT").forEach { name ->
            val contents = ZipInspector.inspect(zipWith(name))
            assertEquals(name, "Add feature\n\n- detail", contents.commitMessage)
            assertEquals(name, listOf("a.txt"), contents.items.map { it.path })
        }
    }

    @Test fun recognisesOnlyTheMessageFile() {
        assertTrue(ZipInspector.isMessageFile("commit_message.txt"))
        assertFalse(ZipInspector.isMessageFile("docs/commit_message.txt"))
    }
}
