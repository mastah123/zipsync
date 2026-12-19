package com.zipsync.app

import com.zipsync.app.storage.Folders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FoldersTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun createsANewFolder() {
        assertNull(Folders.problem(temp.root, "app"))
        assertTrue(Folders.create(temp.root, " app ")!!.isDirectory)
    }

    @Test fun reportsAnExistingFolder() {
        temp.newFolder("app")
        assertEquals("Folder already exists.", Folders.problem(temp.root, "app"))
        assertNull(Folders.create(temp.root, "app"))
    }

    @Test fun reportsBadNames() {
        assertEquals("Enter a name.", Folders.problem(temp.root, "  "))
        assertNotNull(Folders.problem(temp.root, "a/b"))
        assertNotNull(Folders.problem(temp.root, ".."))
    }
}
