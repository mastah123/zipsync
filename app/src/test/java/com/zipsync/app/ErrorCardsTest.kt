package com.zipsync.app

import com.zipsync.app.build.ErrorCards
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class ErrorCardsTest {
    private val lines = listOf(
        "java.io.IOException: Server returned HTTP response code: 429 for URL: https://x/y.jar",
        "> Task :core:data:testDebugUnitTest FAILED",
        "    ERROR: Failed to fetch maven artifact a:b:1",
        "    java.util.concurrent.ExecutionException: java.io.IOException: 429",
        "    Caused by: java.io.IOException: 429",
        "HistoryViewModelTest > classMethod FAILED",
        "java.util.concurrent.ExecutionException: java.io.IOException: 429",
        "> Task :core:data:testDebugUnitTest FAILED",
    )

    @Test fun groupsByTaskAndRemovesRepeats() {
        val cards = ErrorCards.group(lines)
        assertEquals(3, cards.size)
        assertEquals("> Task :core:data:testDebugUnitTest FAILED", cards[1].title)
        assertTrue(cards[1].details.any { it.startsWith("Caused by:") })
    }

    @Test fun emptyInputGivesNoCards() = assertEquals(0, ErrorCards.group(emptyList()).size)

    @Test fun wrappableKeepsText() =
        assertEquals("a/b.c", ErrorCards.wrappable("a/b.c").replace("\u200B", ""))
}
