package com.zipsync.app.build

/** Picks the lines of a GitHub Actions log that most likely explain a failure. */
object LogParser {
    private const val LIMIT = 60
    private const val CONTEXT = 8
    private val timestamp = Regex("""^﻿?\d{4}-\d\d-\d\dT[\d:.]+Z ?""")
    private val colour = Regex("\u001B\\[[0-9;]*[A-Za-z]")
    private val error = Regex(
        """##\[error]|^e: |\berror:|\bERROR\b|FAILED$|^FAILURE:|Exception:|Unresolved reference""",
    )

    fun isError(line: String): Boolean = error.containsMatchIn(line)

    fun clean(line: String): String = line.replace(timestamp, "").replace(colour, "")

    fun errorLines(lines: Sequence<String>): List<String> {
        val found = mutableListOf<String>()
        val tail = ArrayDeque<String>()
        var following = 0
        for (raw in lines) {
            val line = clean(raw).take(500)
            tail.addLast(line)
            if (tail.size > 30) tail.removeFirst()
            if (line.startsWith("* What went wrong")) following = CONTEXT
            val wanted = following > 0 || error.containsMatchIn(line)
            if (following > 0) following--
            if (wanted && line.isNotBlank() && found.size < LIMIT) found += line.replace("##[error]", "")
        }
        return found.ifEmpty { tail.filter { it.isNotBlank() } }
    }
}
