package com.zipsync.app.git

import org.eclipse.jgit.api.CreateBranchCommand
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.MergeCommand
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.transport.RefSpec
import java.io.File

/** Lists GitHub's branches and moves the clone to another one. Nothing is merged or rewritten. */
class Branches(private val token: String?) {

    fun list(folder: File, url: String): List<String> = GitAccess.open(folder).use { git ->
        fetch(git, url)
        val prefix = "refs/remotes/origin/"
        git.repository.refDatabase.getRefsByPrefix(prefix)
            .map { it.name.removePrefix(prefix) }
            .filter { it != "HEAD" }
            .sorted()
    }

    /** Switches the clone to [branch]. Refuses while files are uncommitted or commits are unpushed. */
    fun switch(folder: File, url: String, branch: String) = GitAccess.open(folder).use { git ->
        val repository = git.repository
        if (repository.branch == branch) return@use
        val status = git.status().call()
        if (!status.isClean) {
            throw RepoException("Commit or discard the uncommitted files in this clone before switching branches.")
        }
        fetch(git, url)
        val remote = repository.resolve(Syncer.remoteRef(branch))
        val head = repository.resolve(Constants.HEAD)
        if (head == null && remote == null) {
            // Nothing committed anywhere yet: just point the empty clone at the branch.
            repository.updateRef(Constants.HEAD).link(Constants.R_HEADS + branch)
            return@use
        }
        if (remote == null) throw RepoException("GitHub has no \"$branch\" branch.")
        if (head != null) {
            val currentRemote = repository.resolve(Syncer.remoteRef(repository.branch))
            // Safe when every local commit is already on GitHub: on the old branch, or on the target (a renamed branch).
            val safe = listOfNotNull(currentRemote, remote).any { known ->
                known == head || RevWalk(repository).use { walk ->
                    walk.isMergedInto(walk.parseCommit(head), walk.parseCommit(known))
                }
            }
            if (!safe) throw RepoException("\"${repository.branch}\" has commits that GitHub doesn't have. Push them before switching.")
        }
        if (repository.findRef("refs/heads/$branch") == null) {
            git.checkout().setCreateBranch(true).setName(branch).setStartPoint(remote.name)
                .setUpstreamMode(CreateBranchCommand.SetupUpstreamMode.NOTRACK).call()
        } else {
            git.checkout().setName(branch).call()
            val local = repository.resolve(Constants.HEAD)
            if (local != remote && RevWalk(repository).use { it.isMergedInto(it.parseCommit(local), it.parseCommit(remote)) }) {
                git.merge().include(remote).setFastForward(MergeCommand.FastForwardMode.FF_ONLY).call()
            }
        }
    }

    private fun fetch(git: Git, url: String) {
        git.fetch()
            .setRemote(url)
            .setRefSpecs(RefSpec("+refs/heads/*:refs/remotes/origin/*"))
            .setRemoveDeletedRefs(true)
            .setCredentialsProvider(GitAccess.credentials(token))
            .call()
    }
}
