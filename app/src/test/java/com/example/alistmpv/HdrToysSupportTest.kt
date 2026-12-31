package com.example.alistmpv

import com.example.alistmpv.domain.hdr.HdrToysManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HdrToysSupportTest {
    @Test
    fun unsupportedTonesAreExcludedFromCyclingList() {
        val supported = HdrToysManager.supportedTones()
        assertTrue(HdrToysManager.ToneMapping.BT2390 in supported)
        assertTrue(HdrToysManager.ToneMapping.BT2446C in supported)
        assertTrue(HdrToysManager.ToneMapping.ST2094_50 in supported)
        assertFalse(HdrToysManager.ToneMapping.ST2094_10 in supported)
        assertFalse(HdrToysManager.ToneMapping.ST2094_40 in supported)
        assertFalse(HdrToysManager.ToneMapping.ASTRA in supported)
        assertEquals(HdrToysManager.ToneMapping.entries.size - 3, supported.size)
    }

    @Test
    fun unsupportedGamutsAreExcludedFromCyclingList() {
        val supported = HdrToysManager.supportedGamuts()
        assertEquals(listOf(HdrToysManager.GamutMapping.CLIP, HdrToysManager.GamutMapping.JEDYPOD), supported)
    }

    @Test
    fun resolveFallsBackToVerifiedDefaults() {
        assertEquals(HdrToysManager.ToneMapping.BT2390, HdrToysManager.resolveTone("ST2094_10"))
        assertEquals(HdrToysManager.ToneMapping.BT2390, HdrToysManager.resolveTone("ASTRA"))
        assertEquals(HdrToysManager.ToneMapping.BT2390, HdrToysManager.resolveTone("NOT_A_TONE"))
        assertEquals(HdrToysManager.ToneMapping.BT2446C, HdrToysManager.resolveTone("BT2446C"))

        assertEquals(HdrToysManager.GamutMapping.JEDYPOD, HdrToysManager.resolveGamut("BOTTOSSON"))
        assertEquals(HdrToysManager.GamutMapping.JEDYPOD, HdrToysManager.resolveGamut("TORU"))
        assertEquals(HdrToysManager.GamutMapping.JEDYPOD, HdrToysManager.resolveGamut("unknown"))
        assertEquals(HdrToysManager.GamutMapping.CLIP, HdrToysManager.resolveGamut("CLIP"))
    }

    @Test
    fun supportedEntriesPointAtBundledShaderFiles() {
        for (tone in HdrToysManager.supportedTones()) {
            if (tone == HdrToysManager.ToneMapping.NONE) {
                assertTrue(tone.file.isEmpty())
            } else {
                assertTrue(tone.name, tone.file.isNotBlank())
            }
        }
        for (gamut in HdrToysManager.supportedGamuts()) {
            assertTrue(gamut.name, gamut.file.isNotBlank())
        }
    }

    @Test
    fun onlyGpuVoSupportsGlslShaders() {
        assertTrue(HdrToysManager.supportsShaders("gpu"))
        assertFalse(HdrToysManager.supportsShaders("gpu-next"))
        assertFalse(HdrToysManager.supportsShaders("mediacodec_embed"))
        assertFalse(HdrToysManager.supportsShaders(""))
    }

    @Test
    fun everySupportedToneAndGamutCombinationHasBundledAssets() {
        val root = File("src/main/assets/shaders/hdr-toys")
        assertTrue("missing shader asset root ${root.absolutePath}", root.isDirectory)

        val tones = HdrToysManager.supportedTones()
        val gamuts = HdrToysManager.supportedGamuts()
        assertTrue("expected at least 6 supported tones", tones.size >= 6)
        assertTrue("expected 2 supported gamuts", gamuts.size == 2)

        for (tone in tones) {
            if (tone == HdrToysManager.ToneMapping.NONE) {
                assertEquals("", tone.file)
                continue
            }
            val f = File(root, "tone-mapping/${tone.file}.glsl")
            assertTrue("missing tone shader ${f.path}", f.isFile && f.length() > 0L)
        }
        for (gamut in gamuts) {
            val f = File(root, "gamut-mapping/${gamut.file}.glsl")
            assertTrue("missing gamut shader ${f.path}", f.isFile && f.length() > 0L)
        }
        // 每个受支持的组合都能解析回自身（resolve 只做 supported 过滤，不应回退到默认）
        for (tone in tones) {
            for (gamut in gamuts) {
                assertEquals(tone, HdrToysManager.resolveTone(tone.name))
                assertEquals(gamut, HdrToysManager.resolveGamut(gamut.name))
            }
        }
        // 已知不支持的组合必须在资产中存在但被标记为 supported=false，避免误开导致 GLSL 编译失败
        assertTrue(File(root, "tone-mapping/astra.glsl").isFile)
        assertTrue(File(root, "tone-mapping/st2094-10.glsl").isFile)
        assertTrue(File(root, "tone-mapping/st2094-40.glsl").isFile)
        assertTrue(File(root, "gamut-mapping/bottosson.glsl").isFile)
        assertTrue(File(root, "gamut-mapping/toru.glsl").isFile)
    }
}
