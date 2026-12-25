package com.zipsync.app

import com.zipsync.app.model.ApplicationId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ApplicationIdTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun gradle(path: String, text: String): File {
        File(tmp.root, path).apply { parentFile.mkdirs() }.writeText(text)
        return tmp.root
    }

    @Test fun readsKotlinScript() =
        assertEquals("com.zipsync.app", ApplicationId.find(gradle("app/build.gradle.kts", "defaultConfig {\n applicationId = \"com.zipsync.app\"\n}")))

    @Test fun readsGroovyAndFlutterLayout() =
        assertEquals("dev.mastah.triplay", ApplicationId.find(gradle("android/app/build.gradle", "applicationId 'dev.mastah.triplay'")))

    @Test fun missingOrComputedGivesNull() {
        gradle("app/build.gradle.kts", "applicationId = project.property(\"id\") as String")
        assertNull(ApplicationId.find(tmp.root))
    }
}
