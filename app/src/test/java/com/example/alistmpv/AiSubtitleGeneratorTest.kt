package com.example.alistmpv

import com.example.alistmpv.repository.ai.AiSubtitleGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiSubtitleGeneratorTest {
    @Test
    fun buildSrtPreservesSegmentTimestampsAndText() {
        val srt = AiSubtitleGenerator.buildSrt(
            listOf(
                AiSubtitleGenerator.Segment(500, 2500, "Hello world"),
                AiSubtitleGenerator.Segment(3000, 5000, "  Bonjour le monde  ")
            ),
            "Hello world Bonjour le monde"
        )
        assertTrue(srt.contains("1\n00:00:00,500 --> 00:00:02,500\nHello world"))
        assertTrue(srt.contains("2\n00:00:03,000 --> 00:00:05,000\nBonjour le monde"))
    }

    @Test
    fun buildSrtFallsBackToSingleCueWhenNoSegments() {
        val srt = AiSubtitleGenerator.buildSrt(emptyList(), "  Hello world  ")
        assertEquals("1\n00:00:00,000 --> 00:00:10,000\nHello world\n\n", srt)
    }

    @Test
    fun buildSrtReturnsBlankWhenNoText() {
        assertEquals("", AiSubtitleGenerator.buildSrt(emptyList(), "   "))
        assertEquals("", AiSubtitleGenerator.buildSrt(listOf(AiSubtitleGenerator.Segment(0, 1000, " ")), ""))
    }

    @Test
    fun endpointForAvoidsDuplicatingSuffix() {
        assertEquals(
            "https://api.openai.com/v1/audio/transcriptions",
            AiSubtitleGenerator.endpointFor("https://api.openai.com/v1/", "/audio/transcriptions")
        )
        assertEquals(
            "http://127.0.0.1:18082/v1/audio/transcriptions",
            AiSubtitleGenerator.endpointFor("http://127.0.0.1:18082/v1/audio/transcriptions", "/audio/transcriptions")
        )
    }
}
