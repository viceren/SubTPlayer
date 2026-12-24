package com.example.alistmpv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import com.example.alistmpv.dlna.DlnaReceiverService
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.prefs.ThemeMode
import com.example.alistmpv.prefs.UiPreferences
import com.example.alistmpv.ui.neoplayer.NeoHomeScreen
import com.example.alistmpv.ui.neoplayer.NeoLightColorScheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * 主界面：对应原版 NeoPlayer 的 MainActivity —— 左侧导航栏（视频/音乐/网络/媒体库/我的）+ 各一级页。
 * 旧版调试控制台入口已迁移到「设置 → 高级（复刻版）」。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
        val koin = GlobalContext.get()
        val advanced: AdvancedPreferences = koin.get()
        val uiPrefs: UiPreferences = koin.get()
        // 对应原版 MainActivity.onCreate：偏好开启时启动 DLNA 接收端
        lifecycleScope.launch {
            runCatching {
                if (advanced.enableDlnaReceiver.first()) {
                    DlnaReceiverService.start(this@MainActivity)
                }
            }
        }
        setContent {
            val themeMode by advanced.theme.collectAsState(initial = ThemeMode.SYSTEM)
            val amoled by uiPrefs.amoledBlack.collectAsState(initial = false)
            val uiScale by uiPrefs.uiScalePercent.collectAsState(initial = 100)
            val dark = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val scheme = if (dark) {
                darkColorScheme().copy(
                    background = if (amoled) androidx.compose.ui.graphics.Color.Black else darkColorScheme().background,
                    surface = if (amoled) androidx.compose.ui.graphics.Color.Black else darkColorScheme().surface
                )
            } else NeoLightColorScheme
            // CompositionLocalProvider 调整 density 实现应用界面缩放（80%–125%）
            val configuration = androidx.compose.ui.platform.LocalConfiguration.current
            val density = androidx.compose.ui.platform.LocalDensity.current
            val scaled = androidx.compose.ui.unit.Density(
                density.density * (uiScale / 100f),
                density.fontScale * (uiScale / 100f)
            )
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides scaled
            ) {
                MaterialTheme(colorScheme = scheme) {
                    NeoHomeScreen()
                }
            }
        }
    }
}
