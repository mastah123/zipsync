package com.zipsync.app.ui.storage

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zipsync.app.git.ErrorText
import com.zipsync.app.github.GitHubApi
import com.zipsync.app.github.StorageApi
import com.zipsync.app.model.ByteSize
import com.zipsync.app.model.RepoStorage
import com.zipsync.app.model.StoragePlan
import com.zipsync.app.model.StorageRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

/** Settings > Storage: what every repository holds on GitHub, and cleaning it up. */
class StorageController(
    private val scope: CoroutineScope,
    private val token: () -> String?,
) {
    var repos by mutableStateOf<List<RepoStorage>>(emptyList())
        private set
    var scanned by mutableStateOf(false)
        private set
    var done by mutableStateOf(0)
        private set
    var total by mutableStateOf(0)
        private set
    var cleaning by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    val scanning: Boolean get() = total > 0 && done < total

    fun consumeMessage() { message = null }

    /** A line for the Settings row, from the last scan. */
    fun summary(warnMb: Int): String? {
        if (!scanned) return null
        val bytes = StorageRules.artifactTotal(repos)
        val text = ByteSize.format(bytes)
        return if (StorageRules.overWarning(repos, warnMb * 1024L * 1024L)) "$text · over limit" else text
    }

    /** Looks at every repository the token can see. */
    fun scan() {
        val key = token()
        if (key == null) {
            error = "Add a token in Settings."
            return
        }
        if (scanning || cleaning) return
        error = null
        done = 0
        total = 1
        scope.launch {
            try {
                val names = withContext(Dispatchers.IO) { GitHubApi(key).repositories().map { it.fullName } }
                total = names.size.coerceAtLeast(1)
                if (names.isEmpty()) {
                    repos = emptyList()
                    scanned = true
                    done = total
                    return@launch
                }
                val counter = AtomicInteger(0)
                val gate = Semaphore(4)
                val results = coroutineScope {
                    names.map { name ->
                        async(Dispatchers.IO) {
                            gate.withPermit {
                                val found = look(key, name)
                                done = counter.incrementAndGet()
                                found
                            }
                        }
                    }.awaitAll()
                }
                repos = StorageRules.sorted(results)
                scanned = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = ErrorText.describe(e, key)
            } finally {
                done = total
            }
        }
    }

    private fun look(key: String, name: String): RepoStorage = try {
        val api = StorageApi(key, name)
        RepoStorage(name, api.artifacts(), api.caches())
    } catch (e: Exception) {
        RepoStorage(name, error = "No access")
    }

    fun plan(keep: Int, deleteCaches: Boolean): StoragePlan = StorageRules.plan(repos, keep, deleteCaches)

    /** Deletes what [plan] lists, then scans again. The screen asks first. */
    fun cleanUp(plan: StoragePlan) {
        val key = token() ?: return
        if (cleaning || plan.isEmpty) return
        cleaning = true
        scope.launch {
            val failed = withContext(Dispatchers.IO) {
                var count = 0
                val apis = HashMap<String, StorageApi>()
                fun api(repo: String) = apis.getOrPut(repo) { StorageApi(key, repo) }
                plan.artifacts.forEach { (repo, artifact) -> runCatching { api(repo).deleteArtifact(artifact.id) }.onFailure { count++ } }
                plan.caches.forEach { (repo, cache) -> runCatching { api(repo).deleteCache(cache.id) }.onFailure { count++ } }
                count
            }
            val all = plan.artifacts.size + plan.caches.size
            message = if (failed == 0) "Freed ${ByteSize.format(plan.bytes)}." else "Deleted ${all - failed} of $all. $failed failed."
            cleaning = false
            scan()
        }
    }
}
