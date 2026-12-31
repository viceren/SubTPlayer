package com.example.alistmpv

import com.example.alistmpv.ui.player.NotificationStyle
import com.example.alistmpv.ui.player.NotificationStyleHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationStyleTest {
    @Test
    fun parsesBothStyles() {
        assertEquals(NotificationStyle.MEDIA_CONTROLS, NotificationStyle.fromPref("media_controls"))
        assertEquals(NotificationStyle.PROGRESS_WITH_CHAPTERS, NotificationStyle.fromPref("progress_with_chapters"))
        assertEquals(NotificationStyle.MEDIA_CONTROLS, NotificationStyle.fromPref("unknown"))
        assertEquals("Media Controls", NotificationStyle.MEDIA_CONTROLS.label)
        assertEquals("Progress with Chapters", NotificationStyle.PROGRESS_WITH_CHAPTERS.label)
    }

    @Test
    fun formatsProgressAndChapter() {
        assertEquals("00:30 / 02:00", NotificationStyleHelper.formatProgressSubtitle(30_000, 120_000))
        val chapter = NotificationStyleHelper.formatProgressSubtitle(60_000, 120_000, 3L)
        assertTrue(
            "chapter=$chapter",
            chapter == "01:00 / 02:00 · 章节 2/3" || chapter == "01:00 / 02:00 · Chapter 2/3"
        )
        assertEquals("00:10", NotificationStyleHelper.formatProgressSubtitle(10_000, 0))
        assertTrue(NotificationStyleHelper.formatProgressSubtitle(3_661_000, 7_200_000).startsWith("1:01:01"))
    }
}
