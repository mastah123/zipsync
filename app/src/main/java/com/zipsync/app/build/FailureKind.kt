package com.zipsync.app.build

/** What a failed build most likely needs. */
enum class Fix { NONE, FREE_SPACE, RERUN, SETTINGS }

/** A short title and a hint for the top of a failed build, and a button that fixes it when one exists. */
data class FailureKind(val title: String, val hint: String, val fix: Fix, val fixLabel: String?) {
    companion object {
        private val QUOTA = Regex("storage quota|artifact storage|quota has been hit", RegexOption.IGNORE_CASE)
        private val TOKEN = Regex("bad credentials|requires authentication|resource not accessible|401\\b", RegexOption.IGNORE_CASE)
        private val COMPILE = Regex("^e: |unresolved reference|compilation failed|\\.kt:\\d+", RegexOption.IGNORE_CASE)

        fun of(failure: FailureInfo): FailureKind {
            val lines = failure.errorLines
            return when {
                lines.any { QUOTA.containsMatchIn(it) } -> FailureKind(
                    "Artifact storage is full",
                    "GitHub counts old builds against a quota and recalculates it every 6 to 12 hours. Free space in Settings > Storage, then re-run.",
                    Fix.FREE_SPACE, "Free space",
                )
                TransientFailure.isTransient(failure) -> FailureKind(
                    "Network problem or rate limit",
                    "Nothing in your code failed. A re-run usually works.",
                    Fix.RERUN, "Re-run failed jobs",
                )
                lines.any { TOKEN.containsMatchIn(it) } -> FailureKind(
                    "GitHub refused the token",
                    "Check the token and its permissions in Settings.",
                    Fix.SETTINGS, "Open Settings",
                )
                lines.any { COMPILE.containsMatchIn(it) } -> FailureKind(
                    "The code did not compile",
                    "Copy the error for Claude and ask for a fix. A re-run will not help.",
                    Fix.NONE, null,
                )
                else -> FailureKind(
                    "The build failed",
                    "Open the full log, or copy the error for Claude.",
                    Fix.NONE, null,
                )
            }
        }
    }
}
