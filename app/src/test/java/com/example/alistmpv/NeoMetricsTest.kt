package com.example.alistmpv

import androidx.compose.ui.unit.Density
import com.example.alistmpv.ui.neoplayer.neoAdaptiveDensity
import com.example.alistmpv.ui.neoplayer.neoEffectiveWidthDp
import com.example.alistmpv.ui.neoplayer.neoScreenScale
import org.junit.Assert.assertEquals
import org.junit.Test

class NeoMetricsTest {
    @Test
    fun screenScaleIsCompactAcrossPhoneAndFoldWidths() {
        // 折叠内屏 724dp、外屏 360dp 都应使用紧凑基准 1.0（对齐原版实测）
        assertEquals(1.0f, neoScreenScale(360), 0.001f)
        assertEquals(1.0f, neoScreenScale(411), 0.001f)
        assertEquals(1.0f, neoScreenScale(724), 0.001f)
        assertEquals(1.0f, neoScreenScale(840), 0.001f)
    }

    @Test
    fun screenScaleShrinksOnNarrowAndGrowsOnTablet() {
        assertEquals(0.88f, neoScreenScale(320), 0.001f)
        val narrow = neoScreenScale(340)
        assertEquals(true, narrow > 0.88f && narrow < 1.0f)
        val tablet = neoScreenScale(1000)
        assertEquals(true, tablet > 1.0f && tablet <= 1.15f)
        assertEquals(1.15f, neoScreenScale(1600), 0.001f)
    }

    @Test
    fun adaptiveDensityMultipliesUserScaleAndScreenScale() {
        val base = Density(density = 3f, fontScale = 1f)
        val d = neoAdaptiveDensity(base, uiScalePercent = 100, widthDp = 724)
        assertEquals(3f, d.density, 0.001f)
        assertEquals(1f, d.fontScale, 0.001f)
        val half = neoAdaptiveDensity(base, uiScalePercent = 50, widthDp = 360)
        assertEquals(1.5f, half.density, 0.001f)
        assertEquals(1f, half.fontScale, 0.001f)
    }

    @Test
    fun adaptiveDensityScalesTextOnceAndKeepsSystemFontScale() {
        val base = Density(density = 3f, fontScale = 1.3f)
        val scaled = neoAdaptiveDensity(base, uiScalePercent = 125, widthDp = 360)
        assertEquals(3.75f, scaled.density, 0.001f)
        assertEquals(1.3f, scaled.fontScale, 0.001f)
    }

    @Test
    fun effectiveWidthReflectsScaledDensity() {
        assertEquals(360, neoEffectiveWidthDp(360, uiScalePercent = 100))
        assertEquals(288, neoEffectiveWidthDp(360, uiScalePercent = 125))
        assertEquals(579, neoEffectiveWidthDp(724, uiScalePercent = 125))
        assertEquals(364, neoEffectiveWidthDp(320, uiScalePercent = 100))
    }
}
