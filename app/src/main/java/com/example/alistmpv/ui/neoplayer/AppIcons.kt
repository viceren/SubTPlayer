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
        // 先启用目标入口，再禁用其余入口，避免出现零启动入口的瞬间导致当前界面被系统关闭
        runCatching {
            pm.setComponentEnabledSetting(
                component(context, variant),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        for (v in variants) {
            if (v == variant) continue
            runCatching {
                pm.setComponentEnabledSetting(component(context, v), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            }
        }
        // 经新的启动入口重新进入应用（当前 MainActivity 组件可能已被禁用）
        runCatching {
            val intent = pm.getLaunchIntentForPackage(context.packageName)
            intent?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
            if (intent != null) context.startActivity(intent)
        }
    }
}
