package com.example.alistmpv.ui.neoplayer

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** 应用图标变体切换（activity-alias）：同一时刻仅启用一个桌面入口组件。 */
object AppIconManager {
    val variants = listOf("default", "ocean", "mint", "peach", "dark")

    fun labelOf(variant: String): String = when (variant) {
        "ocean" -> com.example.alistmpv.prefs.AppText.t("海洋蓝", "Ocean blue")
        "mint" -> com.example.alistmpv.prefs.AppText.t("薄荷绿", "Mint green")
        "peach" -> com.example.alistmpv.prefs.AppText.t("蜜桃橙", "Peach orange")
        "dark" -> com.example.alistmpv.prefs.AppText.t("深灰", "Dark gray")
        else -> com.example.alistmpv.prefs.AppText.t("默认（淡紫）", "Default (lavender)")
    }

    private fun component(context: Context, variant: String): ComponentName = when (variant) {
        "ocean" -> ComponentName(context, "com.example.alistmpv.MainActivityOcean")
        "mint" -> ComponentName(context, "com.example.alistmpv.MainActivityMint")
        "peach" -> ComponentName(context, "com.example.alistmpv.MainActivityPeach")
        "dark" -> ComponentName(context, "com.example.alistmpv.MainActivityDark")
        else -> ComponentName(context, "com.example.alistmpv.LaunchActivity")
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
        // 所有别名指向 LaunchActivity 跳板，运行中的 MainActivity 不受别名开关影响，无需重启应用
    }
}
