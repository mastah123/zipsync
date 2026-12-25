package com.zipsync.app

import com.zipsync.app.model.BuildLogEntry
import com.zipsync.app.model.BuildStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BuildStatsTest {
    private fun entry(at: Long, passed: Boolean, ms: Long?) =
        BuildLogEntry("sha$at", at, at, passed, 0, null, ms, null)

    @Test fun countsAndAverages() {
        val stats = BuildStats.of(listOf(entry(3, true, 120_000), entry(2, false, 60_000), entry(1, true, null)))
        assertEquals(3, stats.total)
        assertEquals(2, stats.passed)
        assertEquals(1, stats.failed)
        assertEquals(66, stats.passRate)
        assertEquals(90_000L, stats.averageMs)
        assertEquals(120_000L, stats.longestMs)
    }

    @Test fun barsRunOldestToNewest() {
        val bars = BuildStats.of(listOf(entry(2, false, 5), entry(1, true, 9))).bars
        assertEquals(listOf(9L, 5L), bars.map { it.ms })
        assertEquals(listOf(true, false), bars.map { it.passed })
    }

    @Test fun emptyHistory() {
        val stats = BuildStats.of(emptyList())
        assertEquals(0, stats.passRate)
        assertNull(stats.averageMs)
    }
}
