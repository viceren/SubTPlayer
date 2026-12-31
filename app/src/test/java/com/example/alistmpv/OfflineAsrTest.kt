package com.example.alistmpv

import com.example.alistmpv.repository.ai.AiSubtitleGenerator
import com.example.alistmpv.repository.ai.AsrSegmentSplitter
import com.example.alistmpv.repository.ai.AudioChunk
import com.example.alistmpv.repository.ai.AudioPcmExtractor
import com.example.alistmpv.repository.ai.ChunkMerger
import com.example.alistmpv.repository.ai.ChunkPlanner
import com.example.alistmpv.repository.ai.OfflineAsrCatalog
import com.example.alistmpv.repository.ai.OfflineAsrEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

class OfflineAsrTest {
    @Test
    fun chunkPlannerCoversLongAudioWithOverlap() {
        val chunks = ChunkPlanner.plan(totalMs = 60_000, chunkMs = 25_000, overlapMs = 500)
        assertEquals(3, chunks.size)
        assertEquals(0L, chunks[0].startMs)
        assertEquals(25_000L, chunks[0].endMs)
        assertEquals(24_500L, chunks[1].startMs)
        assertEquals(49_500L, chunks[1].endMs)
        assertEquals(49_000L, chunks[2].startMs)
        assertEquals(60_000L, chunks[2].endMs)
        assertTrue(chunks.all { it.endMs > it.startMs })
        assertEquals(emptyList<AudioChunk>(), ChunkPlanner.plan(0))
        assertEquals(1, ChunkPlanner.plan(5_000).size)
    }

    @Test
    fun chunkMergerOffsetsTimestampsAndDropsOverlapDuplicates() {
        val c1 = AudioChunk(0, 0, 25_000)
        val c2 = AudioChunk(1, 24_500, 49_500)
        val merged = ChunkMerger.merge(
            listOf(
                c1 to listOf(
                    AiSubtitleGenerator.Segment(1_000, 3_000, "你好世界"),
                    AiSubtitleGenerator.Segment(24_000, 25_000, "重叠句子")
                ),
                c2 to listOf(
                    AiSubtitleGenerator.Segment(0, 1_000, "重叠句子"),
                    AiSubtitleGenerator.Segment(2_000, 4_000, "下一段")
                )
            )
        )
        assertEquals(3, merged.size)
        assertEquals(1_000L, merged[0].startMs)
        assertEquals("下一段", merged[2].text)
        assertEquals(26_500L, merged[2].startMs)
        assertTrue(merged.zipWithNext().all { (a, b) -> b.startMs >= a.startMs })
    }

    @Test
    fun segmentSplitterSplitsOnSentencePunctuation() {
        val segs = AsrSegmentSplitter.splitResult(
            text = "你好。世界！",
            tokens = arrayOf("你", "好", "。", "世", "界", "！"),
            timestamps = floatArrayOf(0.2f, 0.5f, 0.8f, 1.5f, 1.8f, 2.1f),
            fallbackEndMs = 5_000
        )
        assertEquals(2, segs.size)
        assertEquals("你好。", segs[0].text)
        assertEquals("世界！", segs[1].text)
        assertEquals(200L, segs[0].startMs)
        assertEquals(800L, segs[0].endMs)
        assertTrue(segs[1].startMs >= 1_500L)
    }

    @Test
    fun segmentSplitterFallsBackToSingleCueWithoutTokens() {
        val segs = AsrSegmentSplitter.splitResult("  Hello   world ", emptyArray(), FloatArray(0), 4_000)
        assertEquals(1, segs.size)
        assertEquals("Hello world", segs[0].text)
        assertEquals(0L, segs[0].startMs)
        assertEquals(4_000L, segs[0].endMs)
        assertTrue(AsrSegmentSplitter.splitResult("  ", emptyArray(), FloatArray(0), 1_000).isEmpty())
    }

    @Test
    fun streamingResamplerDownmixesStereoAndResamplesTo16k() {
        val srcRate = 48_000
        val frames = 48_000 // 1s
        val stereo = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val v = (sin(2.0 * PI * 440.0 * i / srcRate) * 16000.0).toInt().toShort()
            stereo[i * 2] = v
            stereo[i * 2 + 1] = v
        }
        val resampler = AudioPcmExtractor.StreamingMonoResampler(srcRate, 2)
        val out = ArrayList<Float>()
        // 分两块喂入，验证跨缓冲相位连续
        resampler.process(stereo.copyOfRange(0, 24000 * 2), 24000 * 2) { out.add(it) }
        resampler.process(stereo.copyOfRange(24000 * 2, frames * 2), 24000 * 2) { out.add(it) }
        resampler.flush { out.add(it) }
        assertTrue("resampled size=${out.size}", out.size in 15990..16010)
        val peak = out.maxOf { kotlin.math.abs(it) }
        assertTrue("peak=$peak", peak > 0.3f)
    }

    @Test
    fun catalogContainsSixModelsWithMainFiles() {
        assertEquals(6, OfflineAsrCatalog.MODELS.size)
        assertEquals(6, OfflineAsrCatalog.MODELS.map { it.id }.toSet().size)
        for (m in OfflineAsrCatalog.MODELS) {
            assertTrue(m.files.any { it.name == m.mainFile })
            assertTrue(m.files.any { it.name == "tokens.txt" })
            val urls = OfflineAsrCatalog.downloadUrls(m, m.mainFile)
            assertTrue(urls.isNotEmpty())
            assertTrue(urls.all { it.endsWith("/${m.mainFile}") })
        }
        assertNotNull(OfflineAsrCatalog.byId("sense-voice"))
        assertNotNull(OfflineAsrCatalog.byId("dolphin-base"))
        assertNotNull(OfflineAsrCatalog.byId("paraformer-zh"))
    }

    @Test
    fun recognizerConfigBuildsForEveryModelType() {
        val dir = File("build/fake-asr-model")
        for (m in OfflineAsrCatalog.MODELS) {
            val cfg = OfflineAsrEngine.buildConfig(m, dir)
            assertEquals(16000, cfg.featConfig.sampleRate)
            assertEquals("greedy_search", cfg.decodingMethod)
            assertTrue(cfg.modelConfig.tokens.endsWith("tokens.txt"))
            assertEquals(
                if (m.engineType == "nemo_transducer") "nemo_transducer" else m.engineType,
                cfg.modelConfig.modelType
            )
        }
    }
}
