package com.zipsync.app

import com.zipsync.app.build.ArtifactUnpacker
import com.zipsync.app.data.LibraryCodec
import com.zipsync.app.model.Project
import com.zipsync.app.model.ProjectKind
import com.zipsync.app.model.ProjectSettings
import com.zipsync.app.model.WindowsWorkflow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class Release25Test {
    @get:Rule val temp = TemporaryFolder()

    @Test fun detectsKind() {
        assertEquals(ProjectKind.WINDOWS, ProjectKind.detect(listOf(WindowsWorkflow.TAURI)))
        assertEquals(ProjectKind.ANDROID, ProjectKind.detect(listOf("runs-on: ubuntu-latest\n- run: ./gradlew assembleRelease")))
        assertEquals(ProjectKind.ANDROID, ProjectKind.detect(listOf("runs-on: windows-latest\n- run: ./gradlew test")))
        assertEquals(ProjectKind.ANDROID, ProjectKind.detect(emptyList()))
    }

    @Test fun resolveReadsWorkflowFiles() {
        val folder = temp.newFolder("p")
        File(folder, ".github/workflows").mkdirs()
        File(folder, ".github/workflows/windows.yml").writeText(WindowsWorkflow.TAURI)
        assertEquals(ProjectKind.WINDOWS, ProjectKind.resolve(ProjectKind.AUTO, folder))
        assertEquals(ProjectKind.ANDROID, ProjectKind.resolve(ProjectKind.ANDROID, folder))
        assertEquals(ProjectKind.ANDROID, ProjectKind.resolve(ProjectKind.AUTO, temp.newFolder("empty")))
    }

    @Test fun unpacksOnlyWantedFiles() {
        val zip = temp.newFile("a.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            listOf("app-setup.exe", "app.msi", "readme.txt", "app.apk").forEach {
                out.putNextEntry(ZipEntry(it)); out.write(1); out.closeEntry()
            }
        }
        val windows = ArtifactUnpacker.unpack(zip, temp.newFolder("w"), ProjectKind.WINDOWS.extensions)
        assertEquals(listOf("app-setup.exe", "app.msi"), windows.map { it.name }.sorted())
        assertEquals(listOf("app.apk"), ArtifactUnpacker.unpack(zip, temp.newFolder("a")).map { it.name })
    }

    @Test fun kindSurvivesSaving() {
        val p = Project("1", "n", "u", "master", "/f", ProjectSettings(kind = ProjectKind.WINDOWS))
        assertEquals(p, LibraryCodec.decodeProject(LibraryCodec.encodeProject(p)))
        assertTrue(ProjectKind.isApk("x/App.APK"))
        assertFalse(ProjectKind.isApk("x/app.exe"))
    }
}
