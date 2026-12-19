package com.zipsync.app

import com.zipsync.app.git.CloneProgress
import com.zipsync.app.git.RepoManager
import org.eclipse.jgit.api.Git
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FirstBranchTest {
    @get:Rule val temp = TemporaryFolder()
    private val manager = RepoManager(null)
    private fun monitor() = CloneProgress({ false }) {}

    private fun emptyRemote(): String {
        val dir = temp.newFolder("empty")
        Git.init().setBare(true).setDirectory(dir).call().close()
        return dir.toURI().toString()
    }

    @Test fun emptyRepositoryStartsOnMasterEvenIfToldMain() {
        val target = File(temp.root, "fresh")
        assertEquals("master", manager.prepare(emptyRemote(), "main", target, monitor()))
        assertEquals("master", manager.status(target).branch)
    }

    @Test fun anEmptyCloneOnMainMovesToMaster() {
        val url = emptyRemote()
        val target = File(temp.root, "old")
        Git.init().setDirectory(target).call().use {
            it.repository.updateRef("HEAD").link("refs/heads/main")
            it.remoteAdd().setName("origin").setUri(org.eclipse.jgit.transport.URIish(url)).call()
        }
        assertEquals("master", manager.prepare(url, "main", target, monitor()))
        assertEquals("master", manager.status(target).branch)
    }

    @Test fun repositoriesWithCommitsKeepTheirBranch() {
        val remote = temp.newFolder("full")
        Git.init().setDirectory(remote).call().use { git ->
            git.repository.updateRef("HEAD").link("refs/heads/main")
            File(remote, "a.txt").writeText("1")
            git.add().addFilepattern(".").call()
            git.commit().setMessage("a").setAuthor("t", "t@t").setCommitter("t", "t@t").setSign(false).call()
        }
        val target = File(temp.root, "clone")
        assertEquals("main", manager.prepare(remote.toURI().toString(), "main", target, monitor()))
    }
}
