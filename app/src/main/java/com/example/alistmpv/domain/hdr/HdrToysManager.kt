package com.example.alistmpv.domain.hdr

import android.content.Context
import `is`.xyz.mpv.MPVLib
import java.io.File

/**
 * HDR Toys 管理器（M9）：对应原版 live.alist.mpv.domain.hdr.HdrToysManager。
 * 从 assets/shaders/hdr-toys 递归复制到私有目录，按 profile 设置 mpv glsl-shaders。
 */
class HdrToysManager(private val context: Context) {

    enum class ToneMapping(val file: String) {
        NONE(""), BT2390("bt2390"), BT2446A("bt2446a"), BT2446B("bt2446b"),
        BT2446C("bt2446c"), REINHARD("reinhard"), ST2094_10("st2094-10"),
        ST2094_40("st2094-40"), ST2094_50("st2094-50"), ASTRA("astra")
    }

    enum class GamutMapping(val file: String) {
        CLIP("clip"), BOTTOSSON("bottosson"), JEDYPOD("jedypod"), TORU("toru")
    }

    data class Profile(val tone: ToneMapping = ToneMapping.BT2390, val gamut: GamutMapping = GamutMapping.JEDYPOD)

    private val assetDir = "shaders/hdr-toys"
    private val installDir: File get() = File(context.filesDir, assetDir)

    fun requiredShadersExist(): Boolean =
        File(installDir, "tone-mapping/${ToneMapping.BT2390.file}.glsl").exists() &&
            File(installDir, "gamut-mapping/${GamutMapping.JEDYPOD.file}.glsl").exists()

    fun initialize(): Boolean = runCatching {
        if (requiredShadersExist()) return true
        copyDir(assetDir, installDir)
        requiredShadersExist()
    }.getOrDefault(false)

    private fun copyDir(src: String, dst: File) {
        dst.mkdirs()
        val names = context.assets.list(src) ?: return
        for (name in names) {
            val child = "$src/$name"
            val target = File(dst, name)
            val sub = context.assets.list(child)
            if (sub.isNullOrEmpty()) {
                context.assets.open(child).use { input -> target.outputStream().use { input.copyTo(it) } }
            } else {
                copyDir(child, target)
            }
        }
    }

    /** 应用 HDR Toys profile，返回是否成功。 */
    fun apply(profile: Profile): Boolean {
        if (!MPVLib.isAvailable) return false
        val chain = shaderChain(profile)
        if (chain.isEmpty()) return false
        runCatching { MPVLib.setPropertyString("glsl-shaders", chain) }
            .getOrElse { return false }
        return true
    }

    /** 生成 mpv glsl-shaders 链字符串（供初始化 options 或运行时 setPropertyString 使用）。 */
    fun shaderChain(profile: Profile): String {
        if (!initialize()) return ""
        val shaders = ArrayList<String>()
        val tm = File(installDir, "tone-mapping/${profile.tone.file}.glsl")
        val gm = File(installDir, "gamut-mapping/${profile.gamut.file}.glsl")
        if (profile.tone.file.isNotBlank() && tm.exists()) shaders.add(tm.path)
        if (profile.gamut.file.isNotBlank() && gm.exists()) shaders.add(gm.path)
        return shaders.joinToString(":")
    }

    fun clear() {
        if (MPVLib.isAvailable) {
            runCatching { MPVLib.setPropertyString("glsl-shaders", "") }
        }
    }
}
