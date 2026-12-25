package com.zipsync.app.model

/** One bar of the build chart. [ms] is how long the build took; 0 when that is unknown. */
data class BuildBar(val ms: Long, val passed: Boolean)

/** Numbers for the top of the build history. */
data class BuildStats(val total: Int, val passed: Int, val averageMs: Long?, val longestMs: Long, val bars: List<BuildBar>) {
    val failed: Int get() = total - passed
    val passRate: Int get() = if (total == 0) 0 else passed * 100 / total

    companion object {
        /** [entries] is newest first, as the history keeps it. The bars run oldest to newest. */
        fun of(entries: List<BuildLogEntry>): BuildStats {
            val bars = entries.reversed().map { BuildBar(it.durationMs ?: 0L, it.passed) }
            val times = entries.mapNotNull { it.durationMs }.filter { it > 0 }
            return BuildStats(
                total = entries.size,
                passed = entries.count { it.passed },
                averageMs = if (times.isEmpty()) null else times.sum() / times.size,
                longestMs = times.maxOrNull() ?: 0L,
                bars = bars,
            )
        }
    }
}
