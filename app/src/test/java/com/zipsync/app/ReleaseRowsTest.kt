package com.zipsync.app

import com.zipsync.app.model.ReleaseInfo
import com.zipsync.app.model.ReleaseRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseRowsTest {
    private val releases = listOf(
        ReleaseInfo(1, "v0.1.0", 100, prerelease = false, draft = false),
        ReleaseInfo(2, "v0.2.0", 200, prerelease = true, draft = false),
    )

    @Test fun newestReleaseFirstThenBareTags() {
        val rows = ReleaseRows.build(listOf("v0.1.0", "v0.2.0", "v0.0.1", "v0.0.2"), releases)
        assertEquals(listOf("v0.2.0", "v0.1.0", "v0.0.2", "v0.0.1"), rows.map { it.tag })
        assertNull(rows[2].releaseId)
    }

    @Test fun draftWithoutTagIsKept() {
        val rows = ReleaseRows.build(emptyList(), listOf(ReleaseInfo(9, "v1.0.0", 5, prerelease = false, draft = true)))
        assertEquals(1, rows.size)
        assertEquals(true, rows[0].draft)
    }
}
