package com.example.alistmpv

import com.example.alistmpv.ui.player.VideoSearchFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSearchFilterTest {
    private val video = VideoSearchFilter.VideoFields(
        name = "movie.mp4",
        folderName = "Camera",
        path = "/storage/emulated/0/DCIM/Camera/movie.mp4"
    )

    @Test
    fun filtersBySelectedField() {
        assertTrue(VideoSearchFilter.matches(video, "MOVIE", VideoSearchFilter.Field.NAME))
        assertFalse(VideoSearchFilter.matches(video, "Camera", VideoSearchFilter.Field.NAME))
        assertTrue(VideoSearchFilter.matches(video, "camera", VideoSearchFilter.Field.FOLDER))
        assertFalse(VideoSearchFilter.matches(video, "movie", VideoSearchFilter.Field.FOLDER))
        assertTrue(VideoSearchFilter.matches(video, "DCIM", VideoSearchFilter.Field.PATH))
        assertTrue(VideoSearchFilter.matches(video, "Camera", VideoSearchFilter.Field.ALL))
        assertTrue(VideoSearchFilter.matches(video, "", VideoSearchFilter.Field.NAME))
    }

    @Test
    fun historyDeduplicatesAndLimits() {
        val h = VideoSearchFilter.recordHistory(listOf("a", "b"), "B")
        assertEquals(listOf("B", "a"), h)
        assertEquals(listOf("a", "b"), VideoSearchFilter.recordHistory(listOf("a", "b"), "  "))
        val many = VideoSearchFilter.recordHistory((1..10).map { "k$it" }, "new", maxItems = 3)
        assertEquals(listOf("new", "k1", "k2"), many)
    }
}
