package com.zipsync.app

import com.zipsync.app.data.LibraryCodec
import com.zipsync.app.github.ReleaseParser
import com.zipsync.app.model.Project
import com.zipsync.app.model.ProjectSettings
import com.zipsync.app.model.ReleaseInfo
import com.zipsync.app.model.ReleaseVersion
import com.zipsync.app.model.WindowsWorkflow
import com.zipsync.app.ui.SettingsDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Release26Test {
    private fun rel(tag: String, at: Long) = ReleaseInfo(at, tag, at, false, false)

    @Test fun suggestsNextVersion() {
        assertEquals("v0.1.0", ReleaseVersion.next(emptyList()))
        assertEquals("v1.2.4", ReleaseVersion.next(listOf("v1.2.3", "v1.0.9", "nightly", "v1.2.0")))
        assertEquals("v1.10.1", ReleaseVersion.next(listOf("v1.9.5", "v1.10.0")))
        assertTrue(ReleaseVersion.valid("v1.2.3") && ReleaseVersion.valid("v1.2.3-beta.1"))
        assertFalse(ReleaseVersion.valid("1.2.3") || ReleaseVersion.valid("v1.2") || ReleaseVersion.valid("v1.2.3 x"))
        assertEquals("v1.2.3-beta", ReleaseVersion.forPrerelease("v1.2.3", true))
        assertEquals("v1.2.3-rc1", ReleaseVersion.forPrerelease("v1.2.3-rc1", true))
        assertEquals("v1.2.3", ReleaseVersion.forPrerelease("v1.2.3", false))
    }

    @Test fun pruneKeepsNewestAndNewTag() {
        val tags = listOf("v1.0.0", "v1.0.1", "v1.0.2", "v1.1.0", "latest-notes")
        val releases = listOf(rel("v1.0.0", 1), rel("v1.0.2", 3), rel("v1.1.0", 4), rel("latest-notes", 5))
        val plan = ReleaseVersion.prune(tags, releases, keep = 3, newTag = "v1.1.1")
        assertEquals(listOf("v1.0.0", "v1.0.1"), plan.tags.sorted())
        assertEquals(listOf("v1.0.0"), plan.releases.map { it.tag })
        assertTrue(ReleaseVersion.prune(tags, releases, keep = 10, newTag = "v1.1.1").isEmpty)
        // The new tag is never deleted, and non-version tags are never touched.
        val lowNew = ReleaseVersion.prune(tags, releases, keep = 1, newTag = "v0.0.1")
        assertFalse("v0.0.1" in lowNew.tags)
        assertFalse("latest-notes" in lowNew.tags)
        assertTrue(lowNew.releases.none { it.tag == "latest-notes" })
    }

    @Test fun prereleaseRanksBelowRelease() {
        val plan = ReleaseVersion.prune(listOf("v1.0.0-beta", "v1.0.0"), emptyList(), keep = 2, newTag = "v1.0.1")
        assertEquals(listOf("v1.0.0-beta"), plan.tags)
    }

    @Test fun parsesGitHubLists() {
        assertEquals(listOf("v1", "v2"), ReleaseParser.tags("""[{"name":"v1"},{"name":"v2","commit":{}}]"""))
        val release = ReleaseParser.releases(
            """[{"id":7,"tag_name":"v1.0.0","created_at":"2026-12-01T10:00:00Z","prerelease":true,"draft":false}]""",
        ).single()
        assertEquals(ReleaseInfo(7, "v1.0.0", 1796119200000L, true, false), release)
    }

    @Test fun settingsSurviveSaving() {
        val settings = ProjectSettings(askRelease = false, keepReleases = 5)
        val p = Project("1", "n", "u", "master", "/f", settings)
        assertEquals(p, LibraryCodec.decodeProject(LibraryCodec.encodeProject(p)))
        assertNull(SettingsDraft.from(settings).copy(keepReleases = "0").parse())
        assertEquals(5, SettingsDraft.from(settings).parse()!!.keepReleases)
        assertTrue(WindowsWorkflow.TAURI.contains("prerelease: \${{ contains(github.ref_name, '-') }}"))
    }
}
