package com.example.alistmpv

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import com.example.alistmpv.database.RecentPlayedDao
import com.example.alistmpv.dlna.DlnaReceiverService
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.prefs.AppLocale
import com.example.alistmpv.prefs.ThemeMode
import com.example.alistmpv.prefs.UiPreferences
import com.example.alistmpv.ui.neoplayer.NeoHomeScreen
import com.example.alistmpv.ui.neoplayer.NeoLightColorScheme
import com.example.alistmpv.ui.player.AutoStartLastPlayed
import com.example.alistmpv.ui.player.PlayerActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * 主界面：对应原版 NeoPlayer 的 MainActivity —— 左侧导航栏（视频/音乐/网络/媒体库/我的）+ 各一级页。
 * 旧版调试控制台入口已迁移到「设置 → 高级（复刻版）」。
 */
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase, AppLocale.savedTag(newBase)))
    }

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
        // 原版「自动播放上次视频」：仅首次启动（非重建）且开关开启时拉起播放器
        if (savedInstanceState == null) {
            lifecycleScope.launch {
                runCatching {
                    if (!advanced.autoStartLastPlayed.first()) return@runCatching
                    val recent = koin.get<RecentPlayedDao>().recent(1).first().firstOrNull() ?: return@runCatching
                    if (AutoStartLastPlayed.shouldPlay(recent.uri) { java.io.File(it).exists() }) {
                        PlayerActivity.start(this@MainActivity, recent.uri)
                    }
                }
            }
        }
        setContent {
            val themeMode by advanced.theme.collectAsState(initial = ThemeMode.SYSTEM)
            val amoled by uiPrefs.amoledBlack.collectAsState(initial = false)
            val themeSeed by uiPrefs.themeSeed.collectAsState(initial = "lavender")
            val dark = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val scheme = com.example.alistmpv.ui.neoplayer.neoColorScheme(this, themeSeed, dark, amoled)
            com.example.alistmpv.ui.neoplayer.NeoAdaptiveDensityHost {
                MaterialTheme(colorScheme = scheme) {
                    NeoHomeScreen()
                }
            }
        }
    }
}
