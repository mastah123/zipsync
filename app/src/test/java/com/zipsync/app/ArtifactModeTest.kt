package com.zipsync.app

import com.zipsync.app.build.ArtifactInfo
import com.zipsync.app.build.ArtifactMode
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.build.BuildState
import com.zipsync.app.build.BuildWatcher
import com.zipsync.app.build.JobInfo
import com.zipsync.app.build.RunInfo
import com.zipsync.app.github.ActionsSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArtifactModeTest {
    @get:Rule val temp = TemporaryFolder()

    private val signed = ArtifactInfo(1, "app-release", 100, false)
    private val debug = ArtifactInfo(2, "app-Debug", 50, false)

    @Test fun picksByName() {
        val all = listOf(debug, signed)
        assertEquals(listOf(signed), ArtifactMode.SIGNED.select(all).artifacts)
        assertEquals(listOf(debug), ArtifactMode.DEBUG.select(all).artifacts)
        assertEquals(listOf(signed, debug), ArtifactMode.BOTH.select(all).artifacts)
        assertNull(ArtifactMode.BOTH.select(all).note)
    }

    @Test fun fallsBackWhenNothingMatches() {
        val onlyDebug = ArtifactMode.SIGNED.select(listOf(debug))
        assertEquals(listOf(debug), onlyDebug.artifacts)
        assertTrue(onlyDebug.note!!.contains("No signed"))
        val onlySigned = ArtifactMode.DEBUG.select(listOf(signed))
        assertEquals(listOf(signed), onlySigned.artifacts)
        assertTrue(ArtifactMode.of("nonsense") == ArtifactMode.SIGNED)
    }

    @Test fun recognisesDebugFiles() {
        assertTrue(ArtifactMode.isDebugPath("/x/2-debug/app.apk"))
        assertFalse(ArtifactMode.isDebugPath("/x/1/app-release.apk"))
    }

    private fun zip(target: File, name: String) {
        ZipOutputStream(target.outputStream()).use {
            it.putNextEntry(ZipEntry(name)); it.write("x".repeat(3000).toByteArray()); it.closeEntry()
        }
    }

    private inner class Source(val artifacts: List<ArtifactInfo>) : ActionsSource {
        val downloaded = mutableListOf<Long>()
        override fun runs(sha: String) = listOf(RunInfo(1, "Build", "completed", "success", 1, ""))
        override fun jobs(runId: Long) = emptyList<JobInfo>()
        override fun artifacts(runId: Long) = artifacts
        override fun downloadLog(jobId: Long, target: File) {}
        override fun downloadArtifact(artifactId: Long, target: File) = zip(target, "app-$artifactId.apk")
        override fun downloadArtifact(artifactId: Long, target: File, onBytes: (Long) -> Unit) {
            downloaded += artifactId
            zip(target, "app-$artifactId.apk")
            onBytes(10); onBytes(20)
        }
    }

    private fun watch(source: Source, mode: ArtifactMode, cancelled: () -> Boolean = { false }, seen: MutableList<BuildRecord> = mutableListOf()): BuildRecord {
        var time = 0L
        val start = BuildRecord("p", "P", "me", "app", "abcdef123456", 5)
        return runBlocking {
            BuildWatcher(source, temp.root, { true }, { seen += it }, { time += it }, { time += 1000; time },
                artifactMode = { mode }, cancelled = cancelled).watch(start)
        }
    }

    @Test fun downloadsOnlyTheChosenArtifactsAndSortsSignedFirst() {
        val source = Source(listOf(debug, signed))
        val result = watch(source, ArtifactMode.BOTH)
        assertEquals(listOf(2L, 1L).sorted(), source.downloaded.sorted())
        assertEquals(2, result.apks.size)
        assertTrue(ArtifactMode.isDebugPath(result.apks.last()))
        val signedOnly = Source(listOf(debug, signed))
        assertEquals(1, watch(signedOnly, ArtifactMode.SIGNED).apks.size)
        assertEquals(listOf(1L), signedOnly.downloaded)
    }

    @Test fun reportsProgressWithATotal() {
        val seen = mutableListOf<BuildRecord>()
        watch(Source(listOf(signed)), ArtifactMode.SIGNED, seen = seen)
        val progress = seen.filter { it.state == BuildState.DOWNLOADING }
        assertTrue(progress.isNotEmpty())
        assertTrue(progress.all { it.downloadTotal == 100L })
        assertTrue(progress.any { it.downloadedBytes > 0 })
        assertEquals(0L, seen.last().downloadTotal)
    }

    @Test fun cancelKeepsTheBuildAndOffersDownloadNow() {
        val result = watch(Source(listOf(signed)), ArtifactMode.SIGNED, cancelled = { true })
        assertEquals(BuildState.PASSED, result.state)
        assertTrue(result.downloadPending)
        assertTrue(result.apks.isEmpty())
        assertEquals("Download cancelled.", result.note)
    }
}
