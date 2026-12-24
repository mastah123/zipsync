package com.zipsync.app.build

/** One step of a log: its [title] and its [lines]. [errors] counts the lines that look like errors. */
data class LogSection(val title: String, val lines: List<String>, val errors: Int)

object LogSections {
    private const val GROUP = "##[group]"
    private const val END = "##[endgroup]"

    /** Splits a log into its steps. A log without step markers becomes one section. */
    fun split(lines: List<String>): List<LogSection> {
        val sections = mutableListOf<LogSection>()
        var title = "Log"
        var current = mutableListOf<String>()
        fun close() {
            if (current.isNotEmpty()) sections += LogSection(title, current, current.count(LogParser::isError))
            current = mutableListOf()
        }
        for (line in lines) {
            when {
                line.startsWith(GROUP) -> { close(); title = line.removePrefix(GROUP).trim().ifEmpty { "Step" } }
                line.startsWith(END) -> Unit
                else -> current += line
            }
        }
        close()
        return sections
    }

    /** Sections that contain [query], each cut down to the matching lines. An empty query keeps everything. */
    fun search(sections: List<LogSection>, query: String): List<LogSection> {
        val text = query.trim()
        if (text.isEmpty()) return sections
        return sections.mapNotNull { section ->
            val hits = section.lines.filter { it.contains(text, ignoreCase = true) }
            if (hits.isEmpty()) null else section.copy(lines = hits, errors = hits.count(LogParser::isError))
        }
    }

    /** Index of the next section after [from] that has errors, or -1. */
    fun nextError(sections: List<LogSection>, from: Int): Int =
        sections.indices.firstOrNull { it > from && sections[it].errors > 0 } ?: sections.indices.firstOrNull { sections[it].errors > 0 && it <= from } ?: -1
}
