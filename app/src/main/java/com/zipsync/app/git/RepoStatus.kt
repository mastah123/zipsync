package com.zipsync.app.git

data class RepoStatus(
    val branch: String,
    val lastCommit: String?,
    /** -1 while the files are still being counted. */
    val changedFiles: Int,
)
