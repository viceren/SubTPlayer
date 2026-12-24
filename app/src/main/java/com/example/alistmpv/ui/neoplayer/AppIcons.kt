package com.example.alistmpv.ui.neoplayer

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** 应用图标变体切换（activity-alias）：同一时刻仅启用一个桌面入口组件。 */
object AppIconManager {
    val variants = listOf("default", "ocean", "mint", "peach", "dark")

    fun labelOf(variant: String): String = when (variant) {
        "ocean" -> "海洋蓝"
        "mint" -> "薄荷绿"
        "peach" -> "蜜桃橙"
        "dark" -> "深灰"
        else -> "默认（淡紫）"
    }

    private fun component(context: Context, variant: String): ComponentName = when (variant) {
        "ocean" -> ComponentName(context, "com.example.alistmpv.MainActivityOcean")
        "mint" -> ComponentName(context, "com.example.alistmpv.MainActivityMint")
        "peach" -> ComponentName(context, "com.example.alistmpv.MainActivityPeach")
        "dark" -> ComponentName(context, "com.example.alistmpv.MainActivityDark")
        else -> ComponentName(context, "com.example.alistmpv.MainActivity")
    }

    fun applyVariant(context: Context, variant: String) {
        val pm = context.packageManager
        for (v in variants) {
            val state = if (v == variant) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                pm.setComponentEnabledSetting(component(context, v), state, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
