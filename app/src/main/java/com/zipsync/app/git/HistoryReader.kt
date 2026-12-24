package com.zipsync.app.git

import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.diff.DiffFormatter
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.revwalk.RevCommit
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.util.io.NullOutputStream
import java.io.File

data class CommitEntry(
    val id: String,
    val message: String,
    val time: Long,
    val pushed: Boolean,
    val author: String = "",
    /** Lines added and removed, or -1 when not counted. */
    val added: Int = -1,
    val removed: Int = -1,
    /** The rest of the commit message after the first line. */
    val body: String = "",
) {
    val shortId: String get() = id.take(7)
}

object HistoryReader {
    fun read(folder: File, branch: String, limit: Int = 30): List<CommitEntry> {
        GitAccess.open(folder).use { git ->
            val repository = git.repository
            if (repository.resolve(Constants.HEAD) == null) return emptyList()
            val remote = repository.resolve(Syncer.remoteRef(branch))
            RevWalk(repository).use { walk ->
                return git.log().setMaxCount(limit).call().map { commit ->
                    val pushed = remote != null &&
                        walk.isMergedInto(walk.parseCommit(commit), walk.parseCommit(remote))
                    val (added, removed) = lineCounts(repository, walk, commit)
                    CommitEntry(
                        commit.name, commit.shortMessage, commit.commitTime * 1000L, pushed,
                        commit.authorIdent?.name.orEmpty(), added, removed,
                        CommitBody.rest(commit.fullMessage),
                    )
                }
            }
        }
    }

    /** Lines added and removed by one commit compared with its first parent; -1 when it is too large to count. */
    private fun lineCounts(repository: Repository, walk: RevWalk, commit: RevCommit): Pair<Int, Int> = try {
        DiffFormatter(NullOutputStream.INSTANCE).use { formatter ->
            formatter.setRepository(repository)
            val parentTree = commit.parents.firstOrNull()?.let { walk.parseCommit(it.id).tree }
            val entries = formatter.scan(parentTree, commit.tree)
            if (entries.size > MAX_FILES) {
                -1 to -1
            } else {
                var added = 0
                var removed = 0
                entries.forEach { entry ->
                    formatter.toFileHeader(entry).toEditList().forEach { edit ->
                        added += edit.endB - edit.beginB
                        removed += edit.endA - edit.beginA
                    }
                }
                added to removed
            }
        }
    } catch (e: Exception) {
        -1 to -1
    }

    private const val MAX_FILES = 300
}
