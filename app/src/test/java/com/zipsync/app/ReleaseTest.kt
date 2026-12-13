package com.zipsync.app

import com.zipsync.app.git.ChangePlan
import com.zipsync.app.git.CommitEntry
import com.zipsync.app.model.Checklist
import com.zipsync.app.model.DiffNav
import com.zipsync.app.safety.FileChecks
import com.zipsync.app.zip.ZipItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseTest {
    private val entries = listOf(
        CommitEntry("abc1234ff", "Add login screen", 0L, true, "mastah"),
        CommitEntry("def5678aa", "Fix crash on start", 0L, false, "Claude", 3, 1),
    )

    private fun plan(writes: List<ZipItem>, tracked: Set<String> = emptySet()) = ChangePlan(
        null, "t", emptyList(), writes, emptyList(), 0, emptyList(), null, tracked,
    )

    @Test fun fileChecks() {
        val big = ZipItem("assets/video.mp4", "x", false, 30L * 1024 * 1024)
        val apk = ZipItem("libs/tool.JAR", "y", false, 10)
        val known = ZipItem("gradle/wrapper/gradle-wrapper.jar", "z", false, 10)
        val text = ZipItem("src/A.kt", "w", false, 10)
        val warnings = FileChecks.warnings(plan(listOf(big, apk, known, text), setOf(known.path)))
        assertEquals(2, warnings.size)
        assertTrue(warnings[0].contains("assets/video.mp4"))
        assertTrue(warnings[1].contains("libs/tool.JAR") && !warnings[1].contains("wrapper"))
        assertTrue(FileChecks.warnings(plan(listOf(text))).isEmpty())
    }

    @Test fun checklist() {
        val some = Checklist.items(true, false, true, false, false)
        assertEquals(listOf(true, false, true, false, false), some.map { it.done })
        assertTrue(Checklist.visible(some, hidden = false))
        assertFalse(Checklist.visible(some, hidden = true))
        assertFalse(Checklist.visible(Checklist.items(true, true, true, true, true), hidden = false))
    }

    @Test fun diffNavigation() {
        val lines = listOf("--- a", "+++ b", "@@ -1 +1 @@", " ctx", "-old", "+new", " ctx", " ctx", "+more")
        val starts = DiffNav.changeStarts(lines)
        assertEquals(listOf(4, 8), starts)
        assertEquals(4, DiffNav.next(starts, -1))
        assertEquals(8, DiffNav.next(starts, 4))
        assertEquals(4, DiffNav.next(starts, 8))
        assertEquals(-1, DiffNav.next(emptyList(), 0))
        assertEquals(listOf("@@ -1 +1 @@", "-old", "+new", "+more"), DiffNav.changesOnly(lines))
    }
}
