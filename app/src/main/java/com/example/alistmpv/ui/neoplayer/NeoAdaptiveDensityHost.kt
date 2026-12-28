package com.example.alistmpv.ui.neoplayer

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import com.example.alistmpv.prefs.UiPreferences
import org.koin.core.context.GlobalContext
import kotlin.math.roundToInt

/**
 * 应用「界面缩放」统一入口：按比例调整 LocalDensity，同时把 LocalConfiguration 的屏幕尺寸
 * 换算为缩放后的有效 dp，使各页 `screenWidthDp` 紧凑阈值在放大后依然按真实可用宽度判断。
 */
@Composable
fun NeoAdaptiveDensityHost(content: @Composable () -> Unit) {
    val uiPrefs: UiPreferences = GlobalContext.get().get()
    val uiScale by uiPrefs.uiScalePercent.collectAsState(initial = 100)
    val configuration = LocalConfiguration.current
    val baseDensity = LocalDensity.current
    val scaled = remember(baseDensity, uiScale, configuration.screenWidthDp) {
        neoAdaptiveDensity(baseDensity, uiScale, configuration.screenWidthDp)
    }
    val factor = scaled.density / baseDensity.density
    val effectiveConfiguration = remember(configuration, factor) {
        Configuration(configuration).apply {
            screenWidthDp = (configuration.screenWidthDp / factor).roundToInt()
            screenHeightDp = (configuration.screenHeightDp / factor).roundToInt()
        }
    }
    CompositionLocalProvider(
        LocalDensity provides scaled,
        LocalConfiguration provides effectiveConfiguration
    ) {
        content()
    }
}
