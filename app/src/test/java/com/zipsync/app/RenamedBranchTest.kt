package com.zipsync.app

import com.zipsync.app.git.Branches
import com.zipsync.app.git.RepoException
import org.eclipse.jgit.api.Git
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RenamedBranchTest {
    @get:Rule val temp = TemporaryFolder()

    private fun commit(git: Git, file: String) {
        File(git.repository.workTree, file).writeText("x")
        git.add().addFilepattern(".").call()
        git.commit().setMessage("add $file").setAuthor("t", "t@t").setCommitter("t", "t@t").setSign(false).call()
    }

    @Test fun movesACloneWhenTheBranchWasRenamedOnGitHub() {
        val remote = temp.newFolder("remote")
        Git.init().setDirectory(remote).call().use { git ->
            git.repository.updateRef("HEAD").link("refs/heads/main")
            commit(git, "a.txt")
        }
        val url = remote.toURI().toString()
        val work = File(temp.root, "work")
        Git.cloneRepository().setURI(url).setDirectory(work).setBranch("main").call().close()
        Git.open(remote).use { it.branchRename().setOldName("main").setNewName("master").call() }
        Branches(null).switch(work, url, "master")
        Git.open(work).use { assertEquals("master", it.repository.branch) }
    }

    @Test fun pointsAnEmptyCloneAtTheBranch() {
        val remote = temp.newFolder("empty")
        Git.init().setDirectory(remote).setBare(true).call().close()
        val url = remote.toURI().toString()
        val work = File(temp.root, "emptywork")
        Git.init().setDirectory(work).call().use { it.repository.updateRef("HEAD").link("refs/heads/main") }
        Branches(null).switch(work, url, "master")
        Git.open(work).use { assertEquals("master", it.repository.branch) }
    }

    @Test fun stillRefusesWhenLocalCommitsAreNotOnGitHub() {
        val remote = temp.newFolder("remote3")
        Git.init().setDirectory(remote).call().use { git ->
            git.repository.updateRef("HEAD").link("refs/heads/main")
            commit(git, "a.txt")
        }
        val url = remote.toURI().toString()
        val work = File(temp.root, "work3")
        Git.cloneRepository().setURI(url).setDirectory(work).setBranch("main").call().close()
        Git.open(remote).use { it.branchRename().setOldName("main").setNewName("master").call() }
        Git.open(work).use { commit(it, "local.txt") }
        assertThrows(RepoException::class.java) { Branches(null).switch(work, url, "master") }
    }
}
