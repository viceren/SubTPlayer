package com.example.alistmpv

import com.example.alistmpv.repository.ai.AsrWindow
import com.example.alistmpv.repository.ai.RealtimeAsrWindowPlanner
import org.junit.Assert.assertEquals
import org.junit.Test

class RealtimeAsrTest {
    @Test
    fun windowAlignsToStepAndOverlaps() {
        assertEquals(AsrWindow(0, 8_000), RealtimeAsrWindowPlanner.windowFor(0))
        assertEquals(AsrWindow(0, 8_000), RealtimeAsrWindowPlanner.windowFor(3_999))
        assertEquals(AsrWindow(4_000, 12_000), RealtimeAsrWindowPlanner.windowFor(4_000))
        assertEquals(AsrWindow(4_000, 12_000), RealtimeAsrWindowPlanner.windowFor(7_999))
        assertEquals(AsrWindow(8_000, 16_000), RealtimeAsrWindowPlanner.windowFor(9_000))
    }

    @Test
    fun negativePositionClampsToZero() {
        assertEquals(AsrWindow(0, 8_000), RealtimeAsrWindowPlanner.windowFor(-500))
    }

    @Test
    fun windowIsStableWithinSameStepAndAdvancesAfter() {
        val a = RealtimeAsrWindowPlanner.windowFor(8_000)
        val b = RealtimeAsrWindowPlanner.windowFor(11_500)
        val c = RealtimeAsrWindowPlanner.windowFor(12_100)
        assertEquals(a, b)
        assertEquals(a.startMs + 4_000, c.startMs)
    }

    @Test
    fun customWindowAndStepSupported() {
        assertEquals(AsrWindow(6_000, 16_000), RealtimeAsrWindowPlanner.windowFor(7_000, windowMs = 10_000, stepMs = 6_000))
        assertEquals(AsrWindow(12_000, 22_000), RealtimeAsrWindowPlanner.windowFor(12_000, windowMs = 10_000, stepMs = 6_000))
    }
}
