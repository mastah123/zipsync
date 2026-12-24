package com.zipsync.app

import com.zipsync.app.git.BodyLine
import com.zipsync.app.git.CommitBody
import com.zipsync.app.git.CommitEntry
import com.zipsync.app.git.HistoryCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class CommitBodyTest {
    @Test fun restDropsFirstLine() =
        assertEquals("- a\n- b", CommitBody.rest("Subject\n\n- a\n- b\n"))

    @Test fun oneLineMessageHasNoBody() = assertEquals("", CommitBody.rest("Subject"))

    @Test fun handlesWindowsLineEnds() = assertEquals("- a", CommitBody.rest("S\r\n\r\n- a"))

    @Test fun bulletsAndPlainLines() = assertEquals(
        listOf(BodyLine("one", true), BodyLine("note", false), BodyLine("two", true)),
        CommitBody.lines("- one\n\nnote\n* two"),
    )

    @Test fun bodySurvivesSaving() {
        val saved = listOf(CommitEntry("abc1234def", "S", 1L, true, "me", 1, 0, "- a\n- b"))
        assertEquals(saved, HistoryCodec.decode(HistoryCodec.encode(saved)))
    }
}
