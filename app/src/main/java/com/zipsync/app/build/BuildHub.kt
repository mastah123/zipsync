package com.zipsync.app.build

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/** The single source of build records, shared by the screens and the watch service. */
object BuildHub {
    private val gson = Gson()
    private lateinit var directory: File
    private val state = MutableStateFlow<Map<String, BuildRecord>>(emptyMap())
    val records: StateFlow<Map<String, BuildRecord>> = state

    /** Project id -> commit id -> "passed" or "failed". */
    private val outcomes = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    val results: StateFlow<Map<String, Map<String, String>>> = outcomes
    private val outcomeType = object : TypeToken<Map<String, Map<String, String>>>() {}.type

    private val index get() = File(directory, "builds.json")

    fun init(context: Context) {
        directory = context.filesDir
        state.value = runCatching {
            gson.fromJson(index.readText(), Array<BuildRecord>::class.java).associateBy { it.projectId }
        }.getOrDefault(emptyMap())
        outcomes.value = runCatching {
            gson.fromJson<Map<String, Map<String, String>>>(File(directory, "results.json").readText(), outcomeType)
        }.getOrNull() ?: emptyMap()
    }

    fun record(projectId: String): BuildRecord? = state.value[projectId]

    private val cancels = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    /** Asks the watch of [projectId] to stop its download. */
    fun requestCancel(projectId: String) { cancels.add(projectId) }

    fun cancelRequested(projectId: String) = projectId in cancels

    fun clearCancel(projectId: String) { cancels.remove(projectId) }

    @Synchronized
    fun put(record: BuildRecord) {
        save(state.value + (record.projectId to record))
        recordOutcome(record)
    }

    /** Ignores updates from a watch that has since been replaced or removed. */
    @Synchronized
    fun update(record: BuildRecord) {
        if (record(record.projectId)?.sameWatch(record) == true) put(record)
    }

    @Synchronized
    fun markPrompted(projectId: String) {
        record(projectId)?.let { put(it.copy(prompted = true)) }
    }

    /** Changes a record the user acts on directly (not a watch update). */
    @Synchronized
    fun change(projectId: String, edit: (BuildRecord) -> BuildRecord) {
        record(projectId)?.let { put(edit(it)) }
    }

    @Synchronized
    fun remove(projectId: String) {
        save(state.value - projectId)
        saveOutcomes(outcomes.value - projectId)
        File(directory, "artifacts/$projectId").deleteRecursively()
        File(directory, "logs/$projectId.txt").delete()
    }

    private fun recordOutcome(record: BuildRecord) {
        val outcome = when (record.state) {
            BuildState.PASSED -> "passed"
            BuildState.FAILED -> "failed"
            else -> return
        }
        val mine = (outcomes.value[record.projectId].orEmpty() - record.sha) + (record.sha to outcome)
        val trimmed = mine.entries.toList().takeLast(MAX_OUTCOMES).associate { it.key to it.value }
        saveOutcomes(outcomes.value + (record.projectId to trimmed))
    }

    private fun saveOutcomes(next: Map<String, Map<String, String>>) {
        outcomes.value = next
        runCatching {
            val temporary = File(directory, "results.json.tmp")
            temporary.writeText(gson.toJson(next))
            temporary.renameTo(File(directory, "results.json"))
        }
    }

    private const val MAX_OUTCOMES = 200

    private fun save(next: Map<String, BuildRecord>) {
        state.value = next
        runCatching {
            val temporary = File(directory, "builds.json.tmp")
            temporary.writeText(gson.toJson(next.values.toTypedArray()))
            temporary.renameTo(index)
        }
    }
}
