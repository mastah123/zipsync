package com.zipsync.app.ui.importzip

import com.zipsync.app.github.NetworkErrors
import com.zipsync.app.git.GitIdentity
import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import com.zipsync.app.git.ChangePlanner
import com.zipsync.app.git.ErrorText
import com.zipsync.app.git.PlanApplier
import com.zipsync.app.git.Publisher
import com.zipsync.app.git.SyncState
import com.zipsync.app.git.Syncer
import com.zipsync.app.model.CommitMode
import com.zipsync.app.model.MessageTemplate
import com.zipsync.app.model.Project
import com.zipsync.app.safety.RiskCheck
import com.zipsync.app.share.IncomingZip
import com.zipsync.app.share.IncomingZips
import com.zipsync.app.zip.ZipInspector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ImportController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val token: () -> String?,
    private val project: (String) -> Project?,
    private val onPushed: (Project, String) -> Unit,
    private val identity: () -> GitIdentity,
) {
    private val sessions = mutableStateMapOf<String, ImportSession>()

    fun session(projectId: String): ImportSession? = sessions[projectId]

    /** Returns false if this project is still working on another zip. */
    fun start(target: Project, zip: IncomingZip, mode: CommitMode, dryRun: Boolean = false): Boolean {
        if (sessions[target.id]?.busy == true) return false
        dismiss(target.id)
        val session = ImportSession(target.id, zip, mode, dryRun)
        sessions[target.id] = session
        prepare(session, mode)
        return true
    }

    fun dismiss(projectId: String) {
        val session = sessions[projectId] ?: return
        if (session.busy) return
        session.zip.file.delete()
        sessions.remove(projectId)
    }

    fun publish(session: ImportSession) {
        if (session.dryRun) return
        val review = session.stage as? ImportStage.Review ?: return
        if (review.warnings.isNotEmpty() && !session.acknowledged) return
        run(session, "Committing…") { target ->
            val typed = session.message.trim()
            val base = typed.ifEmpty { target.settings.defaultMessage }
            // A COMMIT_MESSAGE.txt message is used exactly as written.
            val message = if (typed.isNotEmpty() && typed == review.plan.suggestedMessage?.trim()) base else
                MessageTemplate.apply(target.settings.messageTemplate, base, target.name, java.time.LocalDate.now().toString())
            io { PlanApplier.commit(File(target.folder), session.zip.file, review.plan, message, identity()) { step(session, it) } }
            session.committed = true
            push(session, target)
        }
    }

    /** Pushes again the zips whose push failed only because the connection dropped. */
    fun retryAfterNetwork() = sessions.values.filter { it.waitingForNetwork && !it.busy }.forEach {
        it.waitingForNetwork = false
        retryPush(it)
    }

    fun retryPush(session: ImportSession) = run(session, "Pushing…") { push(session, it) }

    /** Destructive: only called after the user confirms. */
    fun discard(session: ImportSession) {
        val state = (session.stage as? ImportStage.Blocked)?.state ?: return
        run(session, "Discarding…") { target ->
            val folder = File(target.folder)
            io {
                when (state) {
                    is SyncState.Uncommitted -> Syncer(token()).discardUncommitted(folder)
                    is SyncState.Unpushed -> Syncer(token()).discardLocalCommits(folder, target.branch)
                    SyncState.Ready -> Unit
                }
            }
            session.committed = false
            scan(session, target, CommitMode.MANUAL)
        }
    }

    fun retry(session: ImportSession) = prepare(session, CommitMode.MANUAL)

    private fun prepare(session: ImportSession, mode: CommitMode) =
        run(session, "Checking zip…") { scan(session, it, mode) }

    private suspend fun scan(session: ImportSession, target: Project, mode: CommitMode) {
        val folder = File(target.folder)
        step(session, "Checking zip…")
        val contents = io { ZipInspector.inspect(session.zip.file) }
        step(session, "Syncing with GitHub…")
        val state = io { Syncer(token()).sync(folder, target.repoUrl, target.branch) }
        if (state != SyncState.Ready) {
            session.stage = ImportStage.Blocked(state)
            return
        }
        step(session, "Scanning for changes…")
        val plan = io { ChangePlanner.plan(folder, session.zip.file, contents, target.settings) }
        if (plan.changes.isEmpty()) {
            session.stage = ImportStage.Done("No changes. The project already matches this zip.")
            return
        }
        val warnings = RiskCheck.warnings(plan, target.settings)
        session.message = plan.suggestedMessage.orEmpty()
        session.acknowledged = false
        session.stage = ImportStage.Review(plan, warnings)
        if (mode == CommitMode.AUTO && warnings.isEmpty() && !session.dryRun) publishNow(session)
    }

    /** Switches a zip that is waiting for review to Auto: commits and pushes at once unless there are warnings. */
    fun autoCommit(session: ImportSession) {
        val review = session.stage as? ImportStage.Review ?: return
        if (review.warnings.isEmpty() && !session.dryRun) publishNow(session)
    }

    private fun publishNow(session: ImportSession) {
        scope.launch { publish(session) }
    }

    private suspend fun push(session: ImportSession, target: Project) {
        step(session, "Pushing…")
        val commit = try {
            io { Publisher(token()).push(File(target.folder), target.repoUrl, target.branch) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val network = NetworkErrors.isConnection(e)
            session.waitingForNetwork = network
            session.stage = ImportStage.Blocked(
                SyncState.Unpushed(false),
                ErrorText.describe(e, token()) + if (network) " ZipSync will push again when the network returns." else "",
            )
            return
        }
        onPushed(target, commit)
        if (!session.committed) {
            // Earlier commits are now on GitHub; carry on with the new zip.
            scan(session, target, CommitMode.MANUAL)
            return
        }
        session.zip.file.delete()
        val deleted = io { IncomingZips.deleteOriginal(context, session.zip) }
        val note = if (deleted) "The zip was deleted." else "Android didn't allow deleting the original zip."
        session.stage = ImportStage.Done("Pushed commit ${commit.take(7)}. $note")
    }

    private fun run(session: ImportSession, first: String, block: suspend (Project) -> Unit) {
        val target = project(session.projectId) ?: return
        step(session, first)
        scope.launch {
            try {
                block(target)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                session.stage = ImportStage.Failed(ErrorText.describe(e, token()))
            }
        }
    }

    private fun step(session: ImportSession, text: String) {
        session.stage = ImportStage.Working(text)
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private companion object {
    }
}
