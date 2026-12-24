package com.zipsync.app.git

/** One line of a commit message body. [bullet] is true for lines that started with "-" or "*". */
data class BodyLine(val text: String, val bullet: Boolean)

object CommitBody {
    /** Everything after the first line of [fullMessage], without blank lines at the ends. */
    fun rest(fullMessage: String): String =
        fullMessage.replace("\r\n", "\n").substringAfter('\n', "").trim()

    /** The body as lines to show: "- item" lines become bullets, blank lines are dropped. */
    fun lines(body: String): List<BodyLine> = body.lines().map { it.trim() }.filter { it.isNotEmpty() }.map {
        if (it.startsWith("- ") || it.startsWith("* ")) BodyLine(it.drop(2).trim(), true) else BodyLine(it, false)
    }
}
