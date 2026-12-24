package com.zipsync.app

import com.zipsync.app.build.LogSections
import org.junit.Assert.assertEquals
import org.junit.Test

class LogSectionsTest {
    private val log = listOf(
        "Set up job line",
        "##[group]Run actions/checkout",
        "Fetching",
        "##[endgroup]",
        "##[group]Build",
        "> Task :app:compile FAILED",
        "Server returned HTTP response code: 429",
        "##[endgroup]",
    )

    @Test fun splitsByStep() {
        val sections = LogSections.split(log)
        assertEquals(listOf("Log", "Run actions/checkout", "Build"), sections.map { it.title })
        assertEquals(listOf(0, 0, 1), sections.map { it.errors })
    }

    @Test fun logWithoutMarkersIsOneSection() =
        assertEquals(1, LogSections.split(listOf("a", "b")).size)

    @Test fun searchKeepsMatchingLinesOnly() {
        val found = LogSections.search(LogSections.split(log), "429")
        assertEquals(1, found.size)
        assertEquals(listOf("Server returned HTTP response code: 429"), found[0].lines)
    }

    @Test fun nextErrorWrapsAround() {
        val sections = LogSections.split(log)
        assertEquals(2, LogSections.nextError(sections, 0))
        assertEquals(2, LogSections.nextError(sections, 2))
        assertEquals(-1, LogSections.nextError(sections.take(2), 0))
    }
}
