package com.zipsync.app.build

/** One error from a failed build: a short [title] and the lines that explain it. */
data class ErrorCard(val title: String, val details: List<String>)

/** Turns the raw error lines of a log into a few readable cards, with repeats removed. */
object ErrorCards {
    private val starts = Regex("""^> Task |^e: |^FAILURE:|^\* What went wrong|FAILED$|^Caused by:""")

    fun group(lines: List<String>): List<ErrorCard> {
        val cards = mutableListOf<Pair<String, MutableList<String>>>()
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            if (starts.containsMatchIn(line) && !line.startsWith("Caused by:") || cards.isEmpty()) {
                cards += line to mutableListOf()
            } else if (line != cards.last().first && line !in cards.last().second) {
                cards.last().second += line
            }
        }
        // The same task often fails again further down the log, so cards with one title are merged.
        val merged = LinkedHashMap<String, MutableList<String>>()
        for ((title, details) in cards) {
            val into = merged.getOrPut(title) { mutableListOf() }
            details.filter { it !in into }.forEach { into += it }
        }
        return merged.map { ErrorCard(it.key, it.value) }
    }

    /** Lets a long address or class name wrap at slashes and dots. Only for showing, never for copying. */
    fun wrappable(text: String): String = text.replace("/", "/\u200B").replace(".", ".\u200B")
}
