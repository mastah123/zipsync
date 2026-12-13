package com.zipsync.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zipsync.app.github.ReleasesApi
import com.zipsync.app.model.PrunePlan
import com.zipsync.app.model.Project
import com.zipsync.app.model.ProjectKind
import com.zipsync.app.model.ReleaseInfo
import com.zipsync.app.model.ReleaseVersion
import com.zipsync.app.model.RepoUrl
import com.zipsync.app.git.ErrorText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ReleaseStage {
    data object Loading : ReleaseStage
    data class Ready(val tags: List<String>, val releases: List<ReleaseInfo>, val suggested: String) : ReleaseStage
    data object Working : ReleaseStage
    data class Done(val text: String) : ReleaseStage
    data class Failed(val text: String) : ReleaseStage
}

data class ReleasePrompt(val project: Project, val sha: String, val stage: ReleaseStage)

/** After a push to a Windows project: offers to tag the commit, and optionally prunes older tags and releases. */
class ReleaseController(
    private val scope: CoroutineScope,
    private val token: () -> String?,
    private val onNever: (Project) -> Unit,
) {
    var prompt by mutableStateOf<ReleasePrompt?>(null)
        private set

    fun offer(project: Project, sha: String) {
        if (!project.settings.askRelease || prompt != null) return
        scope.launch {
            try {
                val kind = withContext(Dispatchers.IO) { ProjectKind.resolve(project.settings.kind, File(project.folder)) }
                if (kind != ProjectKind.WINDOWS) return@launch
                val api = api(project) ?: return@launch
                prompt = ReleasePrompt(project, sha, ReleaseStage.Loading)
                val (tags, releases) = withContext(Dispatchers.IO) { api.tags() to api.releases() }
                prompt = ReleasePrompt(project, sha, ReleaseStage.Ready(tags, releases, ReleaseVersion.next(tags)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (prompt != null) prompt = ReleasePrompt(project, sha, ReleaseStage.Failed(ErrorText.describe(e, token())))
            }
        }
    }

    /** What deleting older versions would remove, for the dialog to list before anything happens. */
    fun plan(ready: ReleaseStage.Ready, keep: Int, tag: String): PrunePlan =
        ReleaseVersion.prune(ready.tags, ready.releases, keep, tag)

    fun create(tag: String, prerelease: Boolean, prune: Boolean) {
        val current = prompt ?: return
        val ready = current.stage as? ReleaseStage.Ready ?: return
        val finalTag = ReleaseVersion.forPrerelease(tag.trim(), prerelease)
        if (!ReleaseVersion.valid(finalTag)) {
            prompt = current.copy(stage = ReleaseStage.Failed("Use a tag like v1.2.3 or v1.2.3-beta."))
            return
        }
        if (finalTag in ready.tags) {
            prompt = current.copy(stage = ReleaseStage.Failed("The tag $finalTag already exists. Existing tags are never moved."))
            return
        }
        val plan = if (prune) plan(ready, current.project.settings.keepReleases, finalTag) else PrunePlan(emptyList(), emptyList())
        prompt = current.copy(stage = ReleaseStage.Working)
        scope.launch {
            try {
                val api = api(current.project) ?: throw IllegalStateException("Add a GitHub token in Settings.")
                withContext(Dispatchers.IO) { api.createTag(finalTag, current.sha) }
                var failed = 0
                withContext(Dispatchers.IO) {
                    plan.releases.forEach { runCatching { api.deleteRelease(it.id) }.onFailure { failed++ } }
                    plan.tags.forEach { runCatching { api.deleteTag(it) }.onFailure { failed++ } }
                }
                val deleted = plan.releases.size + plan.tags.size - failed
                val extra = when {
                    !prune -> ""
                    failed > 0 -> " Deleted $deleted item(s); $failed could not be deleted."
                    deleted > 0 -> " Deleted ${plan.releases.size} release(s) and ${plan.tags.size} tag(s)."
                    else -> " Nothing older to delete."
                }
                prompt = current.copy(stage = ReleaseStage.Done("Tag $finalTag created. The workflow builds it and publishes the release.$extra"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                prompt = current.copy(stage = ReleaseStage.Failed(ErrorText.describe(e, token())))
            }
        }
    }

    fun never() {
        prompt?.project?.let(onNever)
        prompt = null
    }

    fun dismiss() {
        if (prompt?.stage !is ReleaseStage.Working) prompt = null
    }

    private fun api(project: Project): ReleasesApi? {
        val url = RepoUrl.parse(project.repoUrl) ?: return null
        return ReleasesApi(token() ?: return null, url.owner, url.repo)
    }
}
