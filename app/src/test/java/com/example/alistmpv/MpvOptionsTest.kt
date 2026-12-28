package com.example.alistmpv

import com.example.alistmpv.player.MpvConfig
import com.example.alistmpv.player.MpvOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MpvOptionsTest {

    @Test
    fun buildOmitsRemovedOrUnsupportedOptions() {
        val opts = MpvOptions.build(MpvConfig())
        listOf("vd-lavc-queue", "http-allow-redirect", "secondary-sub-speed").forEach {
            assertFalse("unexpected option $it", opts.containsKey(it))
            assertFalse("unexpected base option $it", MpvOptions.baseOptions().containsKey(it))
        }
        // 仅保留当前 libmpv 支持的 secondary-sub-* 字段
        val secondary = opts.keys.filter { it.startsWith("secondary-sub-") }.toSet()
        assertTrue(secondary.all { it in setOf("secondary-sub-delay", "secondary-sub-ass-override", "secondary-sub-scale", "secondary-sub-pos") })
    }

    @Test
    fun buildUsesValidMpvEnumAndBooleanValues() {
        val box = MpvOptions.build(MpvConfig(subtitleBackColor = 0xFF000000, audioPitchCorrection = true))
        assertEquals("background-box", box["sub-border-style"])
        assertEquals("yes", box["audio-pitch-correction"])

        val outline = MpvOptions.build(MpvConfig(subtitleBackColor = 0x00000000, audioPitchCorrection = false))
        assertEquals("outline-and-shadow", outline["sub-border-style"])
        assertEquals("no", outline["audio-pitch-correction"])
    }
}
