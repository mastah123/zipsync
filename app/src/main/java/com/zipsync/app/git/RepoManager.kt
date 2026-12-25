package com.zipsync.app.git

import com.zipsync.app.model.RepoUrl
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ProgressMonitor
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.transport.URIish
import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

class RepoException(message: String) : Exception(message)

class RepoManager(private val token: String?) {
    companion object {
        const val FIRST_BRANCH = "master"
    }


    private fun credentials() = GitAccess.credentials(token)

    /**
     * Uses an existing clone as is, or clones into an empty folder. Returns the branch to use:
     * a repository with no commits yet starts on [FIRST_BRANCH], whatever GitHub's default says.
     */
    fun prepare(url: String, branch: String, folder: File, monitor: ProgressMonitor): String {
        return when {
            File(folder, Constants.DOT_GIT).isDirectory -> {
                val target = if (isUnborn(folder) && remoteBranches(url).isEmpty()) FIRST_BRANCH else branch
                verify(url, target, folder)
                target
            }
            !folder.exists() || isEmptyDirectory(folder) -> {
                val target = if (remoteBranches(url).isEmpty()) FIRST_BRANCH else branch
                cloneInto(url, target, folder, monitor)
                target
            }
            else -> throw RepoException("The folder is not empty and is not a Git clone. Choose another folder.")
        }
    }

    private fun isUnborn(folder: File): Boolean = GitAccess.open(folder).use { it.repository.resolve(Constants.HEAD) == null }

    private fun remoteBranches(url: String): List<String> = Git.lsRemoteRepository()
        .setRemote(url)
        .setHeads(true)
        .setCredentialsProvider(credentials())
        .call()
        .map { Repository.shortenRefName(it.name) }

    /** Branch and last commit only. Quick, because it does not look at the files. [RepoStatus.changedFiles] is -1. */
    fun quickStatus(folder: File): RepoStatus = GitAccess.open(folder).use { git ->
        val repository = git.repository
        val head = repository.resolve(Constants.HEAD)
        RepoStatus(repository.branch ?: "(unknown)", head?.let { repository.parseCommit(it).shortMessage }, -1)
    }

    fun status(folder: File): RepoStatus = GitAccess.open(folder).use { git ->
        val repository = git.repository
        val head = repository.resolve(Constants.HEAD)
        val lastCommit = head?.let { repository.parseCommit(it).shortMessage }
        val status = git.status().call()
        val changed = status.added + status.changed + status.removed + status.modified +
            status.missing + status.untracked + status.conflicting
        RepoStatus(repository.branch ?: "(unknown)", lastCommit, changed.size)
    }

    private fun verify(url: String, branch: String, folder: File) = GitAccess.open(folder).use { git ->
        val config = git.repository.config
        val origin = config.getString("remote", "origin", "url")
            ?: throw RepoException("This clone has no \"origin\" remote.")
        if (!sameRemote(origin, url)) {
            throw RepoException("This folder is a clone of a different repository.")
        }
        val current = git.repository.branch
        if (current != branch) {
            // A branch renamed on GitHub leaves old clones behind: move them over when nothing would be lost.
            try {
                Branches(token).switch(git.repository.directory.parentFile, url, branch)
            } catch (e: RepoException) {
                throw RepoException("This clone is on branch \"$current\", not \"$branch\". ${e.message}")
            }
        }
        adaptToPhoneStorage(git)
    }

    private fun sameRemote(first: String, second: String): Boolean = remoteKey(first) == remoteKey(second)

    /** Ignores scheme spelling, credentials, ".git" and trailing slashes. */
    private fun remoteKey(url: String): String {
        RepoUrl.parse(url)?.let { return "github.com/${it.owner}/${it.repo}".lowercase() }
        val uri = URIish(url)
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path.trim('/').removeSuffix(".git")
        return "$host/${if (host == "github.com") path.lowercase() else path}"
    }

    private fun cloneInto(url: String, branch: String, folder: File, monitor: ProgressMonitor) {
        val remoteBranches = remoteBranches(url)
        if (remoteBranches.isNotEmpty() && branch !in remoteBranches) {
            throw RepoException(
                "Branch \"$branch\" was not found. Available: ${remoteBranches.take(10).joinToString()}",
            )
        }

        val existed = folder.exists()
        if (!existed && !folder.mkdirs()) throw RepoException("Couldn't create the folder.")
        try {
            if (remoteBranches.isEmpty()) initEmpty(url, branch, folder) else clone(url, branch, folder, monitor)
            if (monitor.isCancelled) throw RepoException("Cloning was cancelled.")
        } catch (e: Throwable) {
            // The folder was empty before, so everything inside came from this attempt.
            deleteContents(folder)
            if (!existed) folder.delete()
            if (monitor.isCancelled) throw RepoException("Cloning was cancelled.")
            throw e
        }
    }

    private fun clone(url: String, branch: String, folder: File, monitor: ProgressMonitor) {
        Git.cloneRepository()
            .setURI(url)
            .setDirectory(folder)
            .setBranch(branch)
            .setCredentialsProvider(credentials())
            .setProgressMonitor(monitor)
            .call()
            .use { adaptToPhoneStorage(it) }
    }

    private fun initEmpty(url: String, branch: String, folder: File) {
        Git.init().setDirectory(folder).call().use { git ->
            git.repository.updateRef(Constants.HEAD).link(Constants.R_HEADS + branch)
            git.remoteAdd().setName("origin").setUri(URIish(url)).call()
            adaptToPhoneStorage(git)
        }
    }

    /** Shared storage cannot keep Unix permissions or links. */
    private fun adaptToPhoneStorage(git: Git) {
        git.repository.config.apply {
            setBoolean("core", null, "filemode", false)
            setBoolean("core", null, "symlinks", false)
            save()
        }
    }

    private fun isEmptyDirectory(folder: File): Boolean = folder.isDirectory && folder.list()?.isEmpty() == true

    private fun deleteContents(folder: File) {
        val root = folder.toPath()
        if (!Files.isDirectory(root)) return
        Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                Files.delete(file)
                return FileVisitResult.CONTINUE
            }

            override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
                if (dir != root) Files.delete(dir)
                return FileVisitResult.CONTINUE
            }
        })
    }
}
