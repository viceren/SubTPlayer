package com.example.alistmpv

import android.os.Bundle
import androidx.activity.ComponentActivity

/**
 * 桌面启动跳板：所有应用图标别名（见 AndroidManifest 的 activity-alias）都指向本类，
 * 随后转发到 MainActivity 并立即 finish。这样切换图标时只需开关别名组件，
 * 运行中的 MainActivity 不会被禁用/关闭。
 */
class LaunchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = android.content.Intent(this, MainActivity::class.java).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivity(intent)
        finish()
    }
}
