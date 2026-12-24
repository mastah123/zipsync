package com.zipsync.app.build

/** Tells network and service hiccups apart from real code errors, so only the first kind is re-run by itself. */
object TransientFailure {
    private val NETWORK = Regex(
        "could not resolve|could not get|could not download|connection reset|connection timed out|read timed out|" +
            "timed out|unable to access|network is unreachable|temporary failure in name resolution|" +
            "received status code 5\\d\\d|http(?: status code)? 5\\d\\d|service unavailable|bad gateway|" +
            "gateway time-?out|rate limit|too many requests|response code: ?429|status code:? ?429|failed to fetch maven artifact|the runner has received a shutdown signal|lost communication",
        RegexOption.IGNORE_CASE,
    )
    private val CODE = Regex("""^e: |unresolved reference|\.kt:\d+|compilation error|error: """, RegexOption.IGNORE_CASE)

    fun isTransient(failure: FailureInfo): Boolean {
        val lines = failure.errorLines
        if (lines.isEmpty()) return false
        // A line that names the network problem itself is never a code error, even if it starts with "ERROR:".
        if (lines.any { CODE.containsMatchIn(it) && !NETWORK.containsMatchIn(it) }) return false
        return lines.any { NETWORK.containsMatchIn(it) }
    }
}
