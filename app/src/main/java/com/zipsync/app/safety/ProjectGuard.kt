package com.zipsync.app.safety

/** Another saved project a zip might belong to, with its recent commit messages. */
class OtherProject(val id: String, val name: String, val repo: String, val messages: List<String> = emptyList())

class GuardInput(
    val zipName: String,
    val zipPaths: Set<String>,
    val trackedPaths: Set<String>,
    val projectName: String,
    val projectRepo: String,
    /** Project names found inside the zip's and the project's own build files. */
    val zipDeclared: List<String> = emptyList(),
    val projectDeclared: List<String> = emptyList(),
    val newMessage: String? = null,
    val recentMessages: List<String> = emptyList(),
    val others: List<OtherProject> = emptyList(),
)

class GuardVerdict(val reasons: List<String>, val other: OtherProject?)

/** Notices a zip that probably belongs to a different project. Each sign scores; two points raise the alarm. */
object ProjectGuard {
    const val THRESHOLD = 2
    private const val MIN_NAME = 3
    private const val MIN_TRACKED = 5
    private val STOP = setOf(
        "update", "updates", "updated", "with", "from", "this", "that", "files", "file", "commit", "change", "changes",
        "version", "release", "feature", "add", "added", "fixes", "fixed", "remove", "removed", "into", "when", "have",
    )

    fun check(input: GuardInput): GuardVerdict? {
        var points = 0
        val reasons = mutableListOf<String>()
        var other: OtherProject? = null
        val mine = names(input.projectName, input.projectRepo)

        // 1. The file name of the zip names another project and not this one.
        if (mine.none { mentions(input.zipName, it) }) {
            input.others.firstOrNull { o -> names(o.name, o.repo).any { mentions(input.zipName, it) } }?.let {
                points += 2
                other = it
                reasons += "The zip is named \"${input.zipName}\", which matches ${it.name}."
            }
        }

        // 2. Almost none of the zip's files exist in this project.
        if (input.trackedPaths.size >= MIN_TRACKED && input.zipPaths.isNotEmpty()) {
            val common = input.zipPaths.count { it in input.trackedPaths }
            if (common * 10 < input.zipPaths.size) {
                points += 1
                reasons += "Only $common of ${input.zipPaths.size} files in the zip exist in this project."
            }
        }

        // 3. The project name written inside the build files.
        if (input.zipDeclared.isNotEmpty()) {
            val fits = input.zipDeclared.any { d ->
                mine.any { related(d, it) } || input.projectDeclared.any { related(d, it) }
            }
            if (!fits) {
                val named = input.others.firstOrNull { o ->
                    names(o.name, o.repo).any { n -> input.zipDeclared.any { related(it, n) } }
                }
                if (named != null) {
                    points += 2
                    other = other ?: named
                    reasons += "Inside the files the project is called \"${input.zipDeclared.first()}\", which matches ${named.name}."
                } else if (input.projectDeclared.isNotEmpty()) {
                    points += 1
                    reasons += "The project name inside the files is \"${input.zipDeclared.first()}\", but this project uses \"${input.projectDeclared.first()}\"."
                }
            }
        }

        // 4. The commit message talks like another project's recent commits.
        val words = words(input.newMessage.orEmpty())
        if (words.size >= 3) {
            val mineWords = input.recentMessages.flatMap(::words).toSet()
            if (words.none { it in mineWords }) {
                val best = input.others
                    .map { o -> o to words.count { it in o.messages.flatMap(::words).toSet() } }
                    .maxByOrNull { it.second }
                if (best != null && best.second >= 2) {
                    points += 1
                    other = other ?: best.first
                    reasons += "The commit message sounds like recent commits of ${best.first.name}."
                }
            }
        }

        return if (points >= THRESHOLD) GuardVerdict(reasons, other) else null
    }

    private fun norm(text: String) = text.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }

    private fun names(name: String, repo: String) = listOf(name, repo.substringAfterLast('/')).map(::norm).filter { it.length >= MIN_NAME }.distinct()

    private fun mentions(text: String, name: String) = norm(text).contains(name)

    private fun related(a: String, b: String): Boolean {
        val x = norm(a)
        val y = norm(b)
        return x.length >= MIN_NAME && y.length >= MIN_NAME && (x.contains(y) || y.contains(x))
    }

    private fun words(text: String): Set<String> =
        Regex("[a-z]{4,}").findAll(text.lowercase()).map { it.value }.filterNot { it in STOP }.toSet()
}
