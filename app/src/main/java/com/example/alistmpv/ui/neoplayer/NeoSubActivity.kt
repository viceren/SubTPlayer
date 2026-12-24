package com.example.alistmpv.ui.neoplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.prefs.ThemeMode
import com.example.alistmpv.prefs.UiPreferences
import org.koin.core.context.GlobalContext

/**
 * 二级功能页统一外壳：应用 NeoPlayer 主题、状态栏深色/浅色图标与 padding；
 * 所有设置子页（网络存储 / 弹幕 / 字幕 / AI / 下载 / 媒体信息 / 隐私 / 音乐 / DLNA）共用。
 */
open class NeoSubActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.example.alistmpv.prefs.AppLocale.wrap(newBase, com.example.alistmpv.prefs.AppLocale.savedTag(newBase)))
    }

    @Composable
    fun NeoContent(content: @Composable () -> Unit) {
        val advanced: AdvancedPreferences = GlobalContext.get().get()
        val uiPrefs: UiPreferences = GlobalContext.get().get()
        val themeMode by advanced.theme.collectAsState(initial = ThemeMode.SYSTEM)
        val amoled by uiPrefs.amoledBlack.collectAsState(initial = false)
        val uiScale by uiPrefs.uiScalePercent.collectAsState(initial = 100)
        val dark = when (themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !dark
        val scheme = if (dark) {
            darkColorScheme().copy(
                background = if (amoled) Color.Black else darkColorScheme().background,
                surface = if (amoled) Color.Black else darkColorScheme().surface
            )
        } else NeoLightColorScheme
        val density = androidx.compose.ui.platform.LocalDensity.current
        val scaled = androidx.compose.ui.unit.Density(
            density.density * (uiScale / 100f),
            density.fontScale * (uiScale / 100f)
        )
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides scaled
        ) {
        MaterialTheme(colorScheme = scheme) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = scheme.background,
                contentColor = scheme.onBackground
            ) {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
                    content()
                }
            }
        }
        }
    }
}
