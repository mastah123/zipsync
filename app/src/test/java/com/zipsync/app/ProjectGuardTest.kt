package com.zipsync.app

import com.zipsync.app.safety.GuardInput
import com.zipsync.app.safety.OtherProject
import com.zipsync.app.safety.ProjectGuard
import com.zipsync.app.safety.ProjectNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectGuardTest {
    private val tracked = (1..10).map { "src/f$it.kt" }.toSet()
    private val moon = OtherProject("2", "MoonNotes", "me/moonnotes", listOf("Add moon phase widget", "Fix notes sorting order"))

    private fun input(
        zipName: String = "zipsync.zip",
        zipPaths: Set<String> = tracked,
        zipDeclared: List<String> = emptyList(),
        projectDeclared: List<String> = emptyList(),
        message: String? = null,
        recent: List<String> = listOf("Add download progress bar", "Fix branch picker"),
    ) = GuardInput(
        zipName, zipPaths, tracked, "ZipSync", "me/zipsync", zipDeclared, projectDeclared, message, recent, listOf(moon),
    )

    @Test fun matchingZipIsFine() {
        assertNull(ProjectGuard.check(input()))
        assertNull(ProjectGuard.check(input(zipName = "download (3).zip")))
    }

    @Test fun fileNameOfAnotherProjectIsEnough() {
        val verdict = ProjectGuard.check(input(zipName = "moonnotes-0.4.2.zip"))!!
        assertEquals("MoonNotes", verdict.other?.name)
        assertTrue(verdict.reasons.single().contains("moonnotes-0.4.2.zip"))
    }

    @Test fun nameMentioningThisProjectToo() {
        assertNull(ProjectGuard.check(input(zipName = "zipsync-from-moonnotes.zip")))
    }

    @Test fun noOverlapAloneIsOnlyOnePoint() {
        assertNull(ProjectGuard.check(input(zipPaths = setOf("a.txt", "b.txt", "c.txt"))))
    }

    @Test fun noOverlapPlusForeignMessageRaisesTheAlarm() {
        val verdict = ProjectGuard.check(
            input(zipPaths = setOf("a.txt", "b.txt", "c.txt"), message = "Moon phase widget and notes sorting"),
        )!!
        assertEquals("MoonNotes", verdict.other?.name)
        assertEquals(2, verdict.reasons.size)
    }

    @Test fun nameInsideFilesMatchesAnotherProject() {
        val verdict = ProjectGuard.check(input(zipDeclared = listOf("moonnotes")))!!
        assertEquals("MoonNotes", verdict.other?.name)
    }

    @Test fun differentNameInsideFilesAloneIsOnePoint() {
        assertNull(ProjectGuard.check(input(zipDeclared = listOf("Other"), projectDeclared = listOf("zipsync"))))
        assertNotNull(
            ProjectGuard.check(input(zipDeclared = listOf("Other"), projectDeclared = listOf("zipsync"), zipPaths = setOf("x"))),
        )
    }

    @Test fun readsNamesFromBuildFiles() {
        val files = mapOf(
            "settings.gradle.kts" to "rootProject.name = \"ZipSync\"\ninclude(\":app\")",
            "package.json" to "{ \"name\": \"web-thing\", \"version\": \"1\" }",
            "Cargo.toml" to "[dependencies]\nname = \"nope\"\n[package]\nname = \"crate-one\"\n",
            "src-tauri/tauri.conf.json" to "{ \"productName\": \"Pocket Forge\" }",
        )
        assertEquals(listOf("ZipSync", "web-thing", "crate-one", "Pocket Forge"), ProjectNames.declared { files[it] })
        assertTrue(ProjectNames.declared { null }.isEmpty())
    }
}
