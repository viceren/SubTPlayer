package com.example.alistmpv

import com.example.alistmpv.domain.hdr.HdrToysManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
