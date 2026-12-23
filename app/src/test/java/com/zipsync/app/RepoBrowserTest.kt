package com.zipsync.app

import com.zipsync.app.github.RepoBrowserParser
import com.zipsync.app.model.RepoRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class RepoBrowserTest {
    @Test fun listsFoldersFirstThenFiles() {
        val body = """[{"name":"b.txt","path":"b.txt","type":"file","size":3},
            {"name":"src","path":"src","type":"dir","size":0},
            {"name":"A.md","path":"A.md","type":"file","size":9},
            {"name":"docs","path":"docs","type":"dir","size":0}]"""
        assertEquals(listOf("docs", "src", "A.md", "b.txt"), RepoBrowserParser.entries(body).map { it.name })
        assertTrue(RepoBrowserParser.entries(body).first().isFolder)
    }

    @Test fun readsBranchNames() {
        assertEquals(listOf("main", "dev"), RepoBrowserParser.branches("""[{"name":"main"},{"name":"dev"}]"""))
    }

    private fun file(bytes: ByteArray, size: Long = bytes.size.toLong()) =
        """{"type":"file","size":$size,"content":"${Base64.getMimeEncoder().encodeToString(bytes).replace("\r\n", "\\n")}"}"""

    @Test fun decodesTextFiles() {
        assertEquals("hello\nworld", RepoBrowserParser.text(file("hello\nworld".toByteArray())))
    }

    @Test fun refusesBinaryBigAndNonFiles() {
        assertNull(RepoBrowserParser.text(file(byteArrayOf(65, 0, 66))))
        assertNull(RepoBrowserParser.text(file("x".toByteArray(), size = 2_000_000)))
        assertNull(RepoBrowserParser.text("""[{"name":"x"}]"""))
        assertNull(RepoBrowserParser.text("""{"type":"dir"}"""))
    }

    @Test fun readsRepositoriesTypedByHand() {
        listOf(
            "https://github.com/octo/cat", "github.com/octo/cat", "www.github.com/octo/cat/", "octo/cat", "octo/cat.git", " octo/cat ",
        ).forEach { assertEquals(it, "octo/cat", RepoRef.parse(it)?.let { r -> "${r.owner}/${r.repo}" }) }
        listOf("", "octo", "a/b/c", "octo/..", "https://example.com/octo/cat").forEach { assertNull(it, RepoRef.parse(it)) }
    }

    @Test fun zipNamesAreSafe() {
        assertEquals("octo-cat-main.zip", RepoRef.zipName("octo", "cat", "main"))
        assertEquals("octo-cat-feature-x-1.zip", RepoRef.zipName("octo", "cat", "feature/x//1"))
    }
}
