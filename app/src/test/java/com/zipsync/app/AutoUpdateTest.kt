package com.zipsync.app

import com.zipsync.app.install.InstallStatusText
import com.zipsync.app.model.ProjectSettings
import com.zipsync.app.ui.SettingsDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoUpdateTest {
    @Test fun offByDefaultAndKeptThroughTheDraft() {
        assertFalse(ProjectSettings().autoUpdate)
        val on = ProjectSettings(autoUpdate = true)
        assertTrue(SettingsDraft.from(on).parse()!!.autoUpdate)
        assertFalse(SettingsDraft.from(ProjectSettings()).parse()!!.autoUpdate)
    }

    @Test fun explainsFailures() {
        assertTrue(InstallStatusText.failure(5, null).contains("signing key"))
        assertEquals("Not enough storage space.", InstallStatusText.failure(6, null))
        assertEquals("Android could not install it. INSTALL_FAILED_X", InstallStatusText.failure(1, "INSTALL_FAILED_X"))
        assertEquals("The install failed.", InstallStatusText.failure(99, " "))
    }
}
