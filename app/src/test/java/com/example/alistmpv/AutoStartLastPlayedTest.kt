package com.example.alistmpv

import com.example.alistmpv.ui.player.AutoStartLastPlayed
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoStartLastPlayedTest {
    @Test
    fun localFileRequiresExistence() {
        assertTrue(AutoStartLastPlayed.shouldPlay("/storage/emulated/0/a.mp4") { it == "/storage/emulated/0/a.mp4" })
        assertFalse(AutoStartLastPlayed.shouldPlay("/storage/emulated/0/missing.mp4") { false })
    }

    @Test
    fun remoteSchemesArePlayableWithoutLocalFile() {
        assertTrue(AutoStartLastPlayed.shouldPlay("http://127.0.0.1:8080/a.mp4") { false })
        assertTrue(AutoStartLastPlayed.shouldPlay("smb://server/share/a.mp4") { false })
    }

    @Test
    fun blankPathIsRejected() {
        assertFalse(AutoStartLastPlayed.shouldPlay(null) { true })
        assertFalse(AutoStartLastPlayed.shouldPlay("   ") { true })
    }
}
