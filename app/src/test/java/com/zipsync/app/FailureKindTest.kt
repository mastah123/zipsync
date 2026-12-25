package com.zipsync.app

import com.zipsync.app.build.FailureInfo
import com.zipsync.app.build.FailureKind
import com.zipsync.app.build.Fix
import org.junit.Assert.assertEquals
import org.junit.Test

class FailureKindTest {
    private fun of(vararg lines: String) = FailureKind.of(FailureInfo("build", null, lines.toList(), null))

    @Test fun storageQuotaOffersFreeSpace() {
        val kind = of("Failed to CreateArtifact: Artifact storage quota has been hit. Unable to upload any new artifacts.")
        assertEquals(Fix.FREE_SPACE, kind.fix)
        assertEquals("Free space", kind.fixLabel)
    }

    @Test fun rateLimitOffersRerun() =
        assertEquals(Fix.RERUN, of("java.io.IOException: Server returned HTTP response code: 429 for URL: https://x/y.jar").fix)

    @Test fun badTokenOffersSettings() = assertEquals(Fix.SETTINGS, of("Bad credentials").fix)

    @Test fun compileErrorsHaveNoFixButNameTheProblem() {
        val kind = of("e: file:///x/A.kt:12:3 Unresolved reference: foo")
        assertEquals(Fix.NONE, kind.fix)
        assertEquals("The code did not compile", kind.title)
    }

    @Test fun anythingElseIsGeneric() = assertEquals("The build failed", of("something odd").title)
}
